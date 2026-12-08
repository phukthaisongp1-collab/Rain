package com.rain.browser.downloads

import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal class DashSegmentDownloader(
    private val maxSegmentBytes: Long = MAX_SEGMENT_BYTES
) {
    data class DownloadedSegment(val file: File, val bytes: Long, val sha256: String)
    internal data class RedirectTarget(val url: String, val allowOriginCredentials: Boolean)

    private val client by lazy {
        OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> =
                    Dns.SYSTEM.lookup(hostname).also { addresses ->
                        require(addresses.isNotEmpty())
                        addresses.forEach(::requirePublicAddress)
                    }
            })
            .addNetworkInterceptor { chain ->
                val address = chain.connection()?.socket()?.inetAddress
                    ?: throw IOException("Unable to verify DASH segment host.")
                requirePublicAddress(address)
                chain.proceed(chain.request())
            }
            .connectionPool(ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    data class ManifestResponse(val finalUrl: String, val bytes: ByteArray)

    fun fetchManifest(
        sourceUrl: String,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: MediaRequestCancellation
    ): ManifestResponse {
        var currentUrl = validateUrl(sourceUrl)
        var allowOriginCredentials = true
        var redirects = 0
        while (true) {
            cancellation.throwIfCancelled()
            val headers = requestContext?.headersFor(
                currentUrl,
                allowOriginBoundHeaders = allowOriginCredentials
            ).orEmpty()
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", safeHeader(userAgent).ifBlank { DEFAULT_USER_AGENT })
                .header("Accept", "application/dash+xml, application/xml;q=0.9, */*;q=0.1")
                .header("Accept-Encoding", "identity")
                .header("Connection", "close")
                .apply {
                    headers.forEach { (name, value) ->
                        if (name.equals("Cookie", true) || name.equals("Authorization", true) ||
                            name.equals("Referer", true)
                        ) header(name, value)
                    }
                }
                .build()
            val call = client.newCall(request)
            cancellation.register(call)
            try {
                call.execute().use { response ->
                    cancellation.throwIfCancelled()
                    if (response.code in REDIRECT_CODES) {
                        if (redirects++ >= MAX_REDIRECTS) throw IOException("DASH manifest exceeded redirect limit.")
                        val location = response.header("Location")
                            ?: throw IOException("DASH manifest redirect has no destination.")
                        val target = resolveRedirectTarget(currentUrl, location)
                        allowOriginCredentials = allowOriginCredentials && target.allowOriginCredentials
                        currentUrl = target.url
                        return@use
                    }
                    if (response.code == 401 || response.code == 403) throw AuthorizationRequiredException()
                    if (response.code in RETRYABLE_CODES) throw RetryableDirectTransferException(response.code)
                    require(response.code == 200) { "DASH manifest returned an unexpected HTTP status." }
                    val body = response.body ?: throw IOException("DASH manifest response has no body.")
                    require(body.contentLength() in -1L..DashManifestParser.MAX_MANIFEST_BYTES.toLong()) {
                        "DASH manifest exceeds the size limit."
                    }
                    val output = java.io.ByteArrayOutputStream()
                    body.byteStream().use { input ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            cancellation.throwIfCancelled()
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (count == 0) continue
                            require(output.size().toLong() + count <= DashManifestParser.MAX_MANIFEST_BYTES) {
                                "DASH manifest exceeds the size limit."
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                    return ManifestResponse(currentUrl, output.toByteArray())
                }
            } finally {
                cancellation.clear(call)
            }
        }
    }

    internal fun resolveRedirectTarget(currentUrl: String, location: String): RedirectTarget {
        val nextUrl = validateUrl(URI(currentUrl).resolve(location).toASCIIString())
        if (currentUrl.startsWith("https://", true) && !nextUrl.startsWith("https://", true)) {
            throw IOException("DASH HTTPS downgrade was rejected.")
        }
        return RedirectTarget(nextUrl, sameOrigin(currentUrl, nextUrl))
    }

    internal fun validateByteRangeResponse(
        statusCode: Int,
        contentRangeHeader: String,
        expectedRange: DashByteRange
    ): Long {
        require(statusCode == 206) { "DASH byte-range request was not honored." }
        val range = parseContentRange(contentRangeHeader)
            ?: throw IOException("DASH segment Content-Range is invalid.")
        require(range.first == expectedRange.start && range.second == expectedRange.endInclusive) {
            "DASH segment byte range does not match the manifest."
        }
        return range.second - range.first + 1L
    }

    private fun sameOrigin(first: String, second: String): Boolean {
        val a = AuthorizedMediaRequestContext.parseOrigin(first) ?: return false
        val b = AuthorizedMediaRequestContext.parseOrigin(second) ?: return false
        return a.matches(b)
    }

    fun download(
        segment: DashSegment,
        destination: File,
        managedRoot: File,
        manifestUrl: String,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: MediaRequestCancellation
    ): DownloadedSegment {
        require(ManagedVideoPathPolicy.isManagedFile(managedRoot, destination))
        require(destination.parentFile?.let { ManagedVideoPathPolicy.isManagedFile(managedRoot, it) } == true)
        var currentUrl = validateUrl(segment.url)
        var allowOriginCredentials = true
        var redirects = 0
        while (true) {
            cancellation.throwIfCancelled()
            val headers = requestContext?.headersFor(
                currentUrl,
                allowOriginBoundHeaders = allowOriginCredentials
            ).orEmpty()
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", safeHeader(userAgent).ifBlank { DEFAULT_USER_AGENT })
                .header("Accept", "video/mp4, audio/mp4, application/octet-stream;q=0.9, */*;q=0.1")
                .header("Accept-Encoding", "identity")
                .header("Connection", "close")
                .apply {
                    if (segment.range != null) {
                        header("Range", "bytes=" + segment.range.start + "-" + segment.range.endInclusive)
                    }
                    headers.forEach { (name, value) ->
                        if (name.equals("Cookie", true) || name.equals("Authorization", true) ||
                            name.equals("Referer", true)
                        ) header(name, value)
                    }
                }
                .build()
            val call = client.newCall(request)
            cancellation.register(call)
            try {
                call.execute().use { response ->
                    cancellation.throwIfCancelled()
                    if (response.code in REDIRECT_CODES) {
                        if (redirects++ >= MAX_REDIRECTS) throw IOException("DASH segment exceeded redirect limit.")
                        val location = response.header("Location")
                            ?: throw IOException("DASH redirect has no destination.")
                        val target = resolveRedirectTarget(currentUrl, location)
                        allowOriginCredentials = allowOriginCredentials && target.allowOriginCredentials
                        currentUrl = target.url
                        return@use
                    }
                    if (response.code == 401 || response.code == 403) throw AuthorizationRequiredException()
                    if (response.code in RETRYABLE_CODES) throw RetryableDirectTransferException(response.code)
                    val body = response.body ?: throw IOException("DASH segment response has no body.")
                    val expectedRangeBytes = segment.range?.let {
                        validateByteRangeResponse(response.code, response.header("Content-Range").orEmpty(), it)
                    }
                    if (segment.range == null) {
                        require(response.code == 200) { "DASH segment returned an unexpected partial response." }
                    }
                    val declaredLength = body.contentLength()
                    require(declaredLength <= maxSegmentBytes) { "DASH segment exceeds size limit." }
                    destination.parentFile?.let { require(it.exists() || it.mkdirs()) }
                    if (destination.exists()) require(destination.delete()) { "Unable to replace DASH staging file." }
                    val digest = MessageDigest.getInstance("SHA-256")
                    var written = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(destination).use { output ->
                            val buffer = ByteArray(BUFFER_SIZE)
                            while (true) {
                                cancellation.throwIfCancelled()
                                val count = input.read(buffer)
                                if (count < 0) break
                                if (count == 0) continue
                                written = Math.addExact(written, count.toLong())
                                require(written <= maxSegmentBytes) { "DASH segment exceeds size limit." }
                                cancellation.runIfActive {
                                    output.write(buffer, 0, count)
                                    digest.update(buffer, 0, count)
                                }
                            }
                            output.fd.sync()
                        }
                    }
                    require(written > 0L && (declaredLength < 0L || written == declaredLength)) {
                        "DASH segment is empty or incomplete."
                    }
                    if (expectedRangeBytes != null) {
                        require(written == expectedRangeBytes) { "DASH segment byte count does not match the requested range." }
                    }
                    return DownloadedSegment(
                        destination,
                        written,
                        digest.digest().joinToString("") { "%02x".format(it) }
                    )
                }
            } finally {
                cancellation.clear(call)
            }
        }
    }

    internal fun validateUrl(raw: String): String {
        val uri = URI(raw.trim())
        require((uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.rawFragment == null) {
            "DASH URL is invalid."
        }
        if (uri.host.matches(Regex("[0-9.]+")) || uri.host.contains(":")) {
            val literalHost = uri.host.removePrefix("[").removeSuffix("]")
            val address = InetAddress.getByName(literalHost)
            requirePublicAddress(address)
        }
        return uri.toASCIIString()
    }

    private fun requirePublicAddress(address: InetAddress) {
        val bytes = address.address
        val uniqueLocalIpv6 = bytes.size == 16 && (bytes[0].toInt() and 0xfe) == 0xfc
        require(!address.isAnyLocalAddress && !address.isLoopbackAddress &&
            !address.isLinkLocalAddress && !address.isSiteLocalAddress &&
            !address.isMulticastAddress && !uniqueLocalIpv6
        ) { "DASH URL resolved to a non-public network address." }
    }

    private fun safeHeader(value: String): String = value.take(MAX_HEADER_LENGTH).takeIf {
        it.none { ch -> ch == '\r' || ch == '\n' || ch == '\u0000' }
    }.orEmpty()

    private fun parseContentRange(value: String): Pair<Long, Long>? {
        val match = CONTENT_RANGE.matchEntire(value.trim()) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        val totalValue = match.groupValues[3]
        val total = if (totalValue == "*") null else totalValue.toLongOrNull() ?: return null
        if (start < 0L || end < start || (total != null && total <= end)) return null
        val rangeLength = runCatching { Math.addExact(Math.subtractExact(end, start), 1L) }.getOrNull()
            ?: return null
        if (rangeLength <= 0L) return null
        return start to end
    }

    companion object {
        const val MAX_SEGMENT_BYTES = 512L * 1024L * 1024L
        private const val BUFFER_SIZE = 64 * 1024
        private const val MAX_HEADER_LENGTH = 1024
        private const val CONNECT_TIMEOUT_SECONDS = 15L
        private const val READ_TIMEOUT_SECONDS = 45L
        private const val CALL_TIMEOUT_SECONDS = 120L
        private const val MAX_REDIRECTS = 8
        private const val DEFAULT_USER_AGENT = "RAIN Browser"
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private val RETRYABLE_CODES = setOf(408, 425, 429, 500, 502, 503, 504)
        private val CONTENT_RANGE = Regex("bytes (\\d+)-(\\d+)/(?:\\d+|\\*)")
    }
}
