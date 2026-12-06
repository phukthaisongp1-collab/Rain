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
import java.util.Locale
import java.util.concurrent.TimeUnit

internal class AuthorizationRequiredException :
    IOException("The media source requires renewed authorization.")

internal class SourceExpiredException :
    IOException("The signed media source has expired.")

internal class ResumeRejectedException :
    IOException("The server could not validate the existing partial transfer.")

internal class RedirectRejectedException :
    IOException("The media redirect destination was rejected by security policy.")

internal class RetryableDirectTransferException(val statusCode: Int) :
    IOException("The media server returned a temporary HTTP error ($statusCode).")

/**
 * OkHttp transport for RAIN-managed direct video files.
 * It never writes to the final library path and never logs source URLs or headers.
 */
internal class DirectVideoTransferEngine(
    private val allowLoopbackForTests: Boolean = false
) {
    data class Result(
        val mimeType: String,
        val bytesWritten: Long,
        val totalBytes: Long,
        val etag: String,
        val lastModified: String
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    val addresses = Dns.SYSTEM.lookup(hostname)
                    require(addresses.isNotEmpty()) { "Media source host did not resolve." }
                    addresses.forEach(::requireAllowedAddress)
                    return addresses
                }
            })
            .addNetworkInterceptor { chain ->
                val address = chain.connection()?.socket()?.inetAddress
                    ?: throw IOException("Unable to verify the connected media host.")
                requireAllowedAddress(address)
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

    data class Metadata(
        val mimeType: String,
        val contentLength: Long,
        val etag: String,
        val lastModified: String
    )

    /** Performs a bounded, origin-scoped metadata probe before choosing the output extension. */
    fun probe(
        sourceUrl: String,
        userAgent: String = DEFAULT_USER_AGENT,
        requestContext: AuthorizedMediaRequestContext? = null,
        cancellation: MediaRequestCancellation = MediaRequestCancellation()
    ): Metadata {
        var currentUrl = validateUrl(sourceUrl)
        val probeDeadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(PROBE_TIMEOUT_SECONDS)
        var redirectCount = 0
        var allowOriginBoundHeaders = true
        while (true) {
            cancellation.throwIfCancelled()
            val headers = requestContext?.headersFor(
                currentUrl,
                allowOriginBoundHeaders = allowOriginBoundHeaders
            ).orEmpty()
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", safeUserAgent(userAgent))
                .header("Accept", "video/*,application/octet-stream;q=0.9,*/*;q=0.1")
                .header("Accept-Encoding", "identity")
                .header("Range", "bytes=0-${CONTAINER_PREFIX_BYTES - 1}")
                .header("Connection", "close")
                .apply {
                    headers.forEach { (name, value) ->
                        if (name.equals("Cookie", true) ||
                            name.equals("Authorization", true) ||
                            name.equals("Referer", true) ||
                            name.equals("User-Agent", true)
                        ) header(name, value)
                    }
                }
                .build()
            val call = client.newCall(request)
            call.timeout().deadlineNanoTime(probeDeadlineNanos)
            cancellation.register(call)
            try {
                call.execute().use { response ->
                    cancellation.throwIfCancelled()
                    if (response.code in REDIRECT_CODES) {
                        if (redirectCount >= MAX_REDIRECTS) throw IOException("Media source exceeded the redirect limit.")
                        val location = response.header("Location")
                            ?: throw IOException("Media source redirect has no destination.")
                        val nextUrl = resolveRedirect(currentUrl, location)
                        if (!sameOrigin(currentUrl, nextUrl)) allowOriginBoundHeaders = false
                        currentUrl = nextUrl
                        redirectCount += 1
                        return@use
                    }
                    when (response.code) {
                        401, 403 -> throw AuthorizationRequiredException()
                        404, 410 -> throw SourceExpiredException()
                        in RETRYABLE_HTTP_CODES -> throw RetryableDirectTransferException(response.code)
                        200, 206 -> Unit
                        else -> throw IOException("Media source returned HTTP ${response.code}.")
                    }
                    val body = response.body ?: throw IOException("Media source response has no body.")
                    val expectedRangeBytes = if (response.code == 206) {
                        val range = parseContentRange(response.header("Content-Range").orEmpty())
                            ?: throw IOException("Media source returned an invalid Content-Range.")
                        val rangeBytes = range.endInclusive - range.start + 1L
                        if (range.start != 0L || range.total < 0L ||
                            rangeBytes > CONTAINER_PREFIX_BYTES ||
                            (body.contentLength() >= 0L && rangeBytes != body.contentLength())
                        ) throw IOException("Media source returned an incomplete metadata range.")
                        rangeBytes
                    } else null
                    val prefix = body.byteStream().use { readPrefix(it, CONTAINER_PREFIX_BYTES) }
                    if (prefix.size < MINIMUM_VIDEO_BYTES ||
                        (expectedRangeBytes != null && prefix.size.toLong() != expectedRangeBytes)
                    ) {
                        throw IOException("Media source returned too few bytes to identify a video container.")
                    }
                    val rawMime = body.contentType()?.let { it.toString().substringBefore(';') }
                        .orEmpty().trim().lowercase(Locale.ROOT)
                    val normalizedMime = VideoContainerValidator.normalizeMimeType(rawMime)
                    val genericMime = rawMime.isBlank() ||
                        rawMime == "application/octet-stream" ||
                        rawMime == "binary/octet-stream"
                    if (normalizedMime == null && !genericMime) {
                        throw IOException("The direct video response MIME type is not supported.")
                    }
                    val container = VideoContainerValidator.detect(prefix)
                    val mimeType = normalizedMime
                        ?: VideoContainerValidator.mimeTypeForContainer(container)
                        ?: VideoContainerValidator.mimeTypeForPath(URI(currentUrl).path)
                        ?: throw IOException("Video container is not supported.")
                    if (!VideoContainerValidator.matchesMime(mimeType, container)) {
                        throw IOException("Video response content does not match its declared container type.")
                    }
                    val totalBytes = if (response.code == 206) {
                        parseContentRange(response.header("Content-Range").orEmpty())?.total ?: -1L
                    } else body.contentLength()
                    if (totalBytes >= 0L && totalBytes < MINIMUM_VIDEO_BYTES) {
                        throw IOException("Video response is too small to contain a supported container.")
                    }
                    return Metadata(
                        mimeType = mimeType,
                        contentLength = totalBytes,
                        etag = response.header("ETag").orEmpty().take(MAX_HEADER_LENGTH),
                        lastModified = response.header("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH)
                    )
                }
            } finally {
                cancellation.clear(call)
            }
        }
    }

    private fun sameOrigin(firstUrl: String, secondUrl: String): Boolean {
        val firstOrigin = AuthorizedMediaRequestContext.parseOrigin(firstUrl) ?: return false
        val secondOrigin = AuthorizedMediaRequestContext.parseOrigin(secondUrl) ?: return false
        return firstOrigin.matches(secondOrigin)
    }

    private fun readPrefix(input: java.io.InputStream, maximumBytes: Int): ByteArray {
        val buffer = ByteArray(maximumBytes)
        var offset = 0
        while (offset < maximumBytes) {
            val count = input.read(buffer, offset, maximumBytes - offset)
            if (count < 0) break
            if (count == 0) continue
            offset += count
        }
        return buffer.copyOf(offset)
    }

    private fun safeUserAgent(value: String): String =
        value.take(MAX_HEADER_LENGTH).takeIf {
            it.isNotBlank() && it.none { character ->
                character == '\r' || character == '\n' || character == '\u0000'
            }
        } ?: DEFAULT_USER_AGENT

    fun transfer(
        sourceUrl: String,
        stagingFile: File,
        managedDirectory: File,
        expectedMimeType: String,
        userAgent: String = DEFAULT_USER_AGENT,
        requestContext: AuthorizedMediaRequestContext? = null,
        safeRequestHeaders: Map<String, String> = emptyMap(),
        resumeOffset: Long = 0L,
        previousEtag: String = "",
        previousLastModified: String = "",
        cancellation: MediaRequestCancellation,
        onProgress: (
            bytesWritten: Long,
            totalBytes: Long,
            etag: String,
            lastModified: String
        ) -> Unit = { _, _, _, _ -> }
    ): Result {
        require(resumeOffset >= 0L) { "Resume offset must not be negative." }
        require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingFile)) {
            "Video staging path is outside RAIN-managed storage."
        }
        require(stagingFile.isFile || resumeOffset == 0L) {
            "The partial video file required for resume is missing."
        }
        if (resumeOffset > 0L) {
            require(stagingFile.length() == resumeOffset) {
                "The partial video size does not match the saved transfer offset."
            }
            require(previousEtag.isNotBlank() || previousLastModified.isNotBlank()) {
                "Resume requires a previously validated ETag or Last-Modified value."
            }
        }

        var currentUrl = validateUrl(sourceUrl)
        var redirectCount = 0
        var requestedOffset = resumeOffset
        var allowOriginBoundHeaders = true

        while (true) {
            cancellation.throwIfCancelled()
            val requestHeaders = requestContext?.headersFor(
                currentUrl,
                allowOriginBoundHeaders = allowOriginBoundHeaders
            ) ?: if (allowOriginBoundHeaders) {
                SafeMediaRequestHeaders.forTarget(safeRequestHeaders, currentUrl)
            } else {
                emptyMap()
            }
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", safeUserAgent(userAgent))
                .header("Accept", "video/*,application/octet-stream;q=0.9,*/*;q=0.1")
                .header("Accept-Encoding", "identity")
                .header("Connection", "close")
                .apply {
                    requestHeaders.forEach { (name, value) ->
                        if (name.equals("Cookie", true) ||
                            name.equals("Authorization", true) ||
                            name.equals("Referer", true) ||
                            name.equals("User-Agent", true)
                        ) header(name, value)
                    }
                    if (requestedOffset > 0L) {
                        header("Range", "bytes=$requestedOffset-")
                        val validator = previousEtag.ifBlank { previousLastModified }
                        header("If-Range", validator)
                    }
                }
                .build()

            val call = client.newCall(request)
            cancellation.register(call)
            try {
                call.execute().use { response ->
                    cancellation.throwIfCancelled()
                    if (response.code in REDIRECT_CODES) {
                        if (redirectCount >= MAX_REDIRECTS) {
                            throw IOException("Media source exceeded the redirect limit.")
                        }
                        val location = response.header("Location")
                            ?: throw IOException("Media source redirect has no destination.")
                        val nextUrl = resolveRedirect(currentUrl, location)
                        if (!sameOrigin(currentUrl, nextUrl)) allowOriginBoundHeaders = false
                        currentUrl = nextUrl
                        redirectCount += 1
                        return@use
                    }

                    if (response.code == 416) {
                        val totalBytes = parseUnsatisfiedContentRange(
                            response.header("Content-Range").orEmpty()
                        ) ?: throw ResumeRejectedException()
                        if (requestedOffset <= 0L || totalBytes != requestedOffset ||
                            !stagingFile.isFile || stagingFile.length() != totalBytes ||
                            !matchesPreviousValidator(
                                response.header("ETag").orEmpty(),
                                response.header("Last-Modified").orEmpty(),
                                previousEtag,
                                previousLastModified
                            )
                        ) throw ResumeRejectedException()

                        val prefix = stagingFile.inputStream().use {
                            readPrefix(it, CONTAINER_PREFIX_BYTES)
                        }
                        val container = VideoContainerValidator.detect(prefix)
                        val expectedMime = VideoContainerValidator.normalizeMimeType(expectedMimeType)
                            ?: throw IOException("The expected video MIME type is not supported.")
                        val responseMime = response.header("Content-Type")
                            ?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
                        val normalizedResponseMime = VideoContainerValidator.normalizeMimeType(responseMime)
                        if (responseMime.isNotBlank() &&
                            normalizedResponseMime == null &&
                            responseMime != "application/octet-stream" &&
                            responseMime != "binary/octet-stream"
                        ) throw IOException("The resumed video response MIME type is not supported.")
                        if (normalizedResponseMime != null && normalizedResponseMime != expectedMime) {
                            throw ResumeRejectedException()
                        }
                        if (prefix.size < MINIMUM_VIDEO_BYTES ||
                            !VideoContainerValidator.matchesMime(expectedMime, container)
                        ) throw ResumeRejectedException()

                        return Result(
                            mimeType = expectedMime,
                            bytesWritten = totalBytes,
                            totalBytes = totalBytes,
                            etag = response.header("ETag").orEmpty().take(MAX_HEADER_LENGTH),
                            lastModified = response.header("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH)
                        )
                    }

                    when (response.code) {
                        401, 403 -> throw AuthorizationRequiredException()
                        404, 410 -> throw SourceExpiredException()
                        416 -> throw ResumeRejectedException()
                        in RETRYABLE_HTTP_CODES -> throw RetryableDirectTransferException(response.code)
                        200, 206 -> Unit
                        else -> throw IOException("Media source returned HTTP ${response.code}.")
                    }

                    val body = response.body ?: throw IOException("Media source response has no body.")
                    val isPartial = response.code == 206
                    if (isPartial) {
                        val range = parseContentRange(response.header("Content-Range").orEmpty())
                            ?: throw IOException("Media source returned an invalid Content-Range.")
                        if (range.total < 0L) {
                            throw IOException("Media source did not declare the complete range size.")
                        }
                        if (range.start != requestedOffset || range.endInclusive < range.start) {
                            throw ResumeRejectedException()
                        }
                        val expectedBodyBytes = range.endInclusive - range.start + 1L
                        if (body.contentLength() >= 0L && body.contentLength() != expectedBodyBytes) {
                            throw IOException("Media range length does not match its response body.")
                        }
                        if (requestedOffset > 0L && !matchesPreviousValidator(
                                response.header("ETag").orEmpty(),
                                response.header("Last-Modified").orEmpty(),
                                previousEtag,
                                previousLastModified
                            )
                        ) throw ResumeRejectedException()
                    } else if (requestedOffset > 0L) {
                        // A 200 response to Range means the server ignored If-Range: restart, never append.
                        requestedOffset = 0L
                    }

                    val responseMime = body.contentType()?.let { it.toString().substringBefore(';') }
                        .orEmpty().trim().lowercase(Locale.ROOT)
                    val normalizedResponseMime = VideoContainerValidator.normalizeMimeType(responseMime)
                    val normalizedExpectedMime = VideoContainerValidator.normalizeMimeType(expectedMimeType)
                    require(normalizedResponseMime != null || responseMime.isBlank() ||
                        responseMime == "application/octet-stream" || responseMime == "binary/octet-stream"
                    ) { "The direct video response MIME type is not supported." }
                    if (normalizedResponseMime != null && normalizedExpectedMime != null) {
                        require(normalizedResponseMime == normalizedExpectedMime) {
                            "Video response MIME type changed during transfer."
                        }
                    }

                    val totalBytes = if (isPartial) {
                        parseContentRange(response.header("Content-Range").orEmpty())?.total ?: -1L
                    } else {
                        body.contentLength()
                    }
                    if (totalBytes >= 0L && totalBytes < MINIMUM_VIDEO_BYTES) {
                        throw IOException("Video response is too small to contain a supported container.")
                    }

                    val append = isPartial && requestedOffset > 0L
                    if (!append) {
                        stagingFile.parentFile?.let { parent ->
                            if (!parent.isDirectory && !parent.mkdirs()) {
                                throw IOException("Unable to create the video staging directory.")
                            }
                        }
                    }
                    var written = requestedOffset
                    FileOutputStream(stagingFile, append).use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var responseBytes = 0L
                            while (true) {
                                cancellation.throwIfCancelled()
                                val count = input.read(buffer)
                                if (count < 0) break
                                if (count == 0) continue
                                val nextResponseBytes = responseBytes + count
                                if (isPartial) {
                                    val range = parseContentRange(response.header("Content-Range").orEmpty())
                                        ?: throw IOException("Media source returned an invalid Content-Range.")
                                    val expected = range.endInclusive - range.start + 1L
                                    require(nextResponseBytes <= expected) {
                                        "Media server sent more bytes than declared by Content-Range."
                                    }
                                }
                                cancellation.runIfActive {
                                    output.write(buffer, 0, count)
                                }
                                responseBytes = nextResponseBytes
                                written += count
                                onProgress(
                                    written,
                                    totalBytes,
                                    response.header("ETag").orEmpty().take(MAX_HEADER_LENGTH),
                                    response.header("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH)
                                )
                            }
                            cancellation.throwIfCancelled()
                            output.fd.sync()
                            if (isPartial) {
                                val range = parseContentRange(response.header("Content-Range").orEmpty())
                                    ?: throw IOException("Media source returned an invalid Content-Range.")
                                require(responseBytes == range.endInclusive - range.start + 1L) {
                                    "Media response ended before the declared byte range was complete."
                                }
                            } else if (body.contentLength() >= 0L) {
                                require(responseBytes == body.contentLength()) {
                                    "Media response ended before Content-Length was received."
                                }
                            }
                        }
                    }

                    if (totalBytes >= 0L && stagingFile.length() != totalBytes) {
                        throw IOException("Downloaded video size does not match the server's declared total.")
                    }
                    val prefix = stagingFile.inputStream().use { readPrefix(it, CONTAINER_PREFIX_BYTES) }
                    val container = VideoContainerValidator.detect(prefix)
                    val mimeType = normalizedResponseMime
                        ?: normalizedExpectedMime
                        ?: VideoContainerValidator.mimeTypeForContainer(container)
                        ?: VideoContainerValidator.mimeTypeForPath(currentUrl.substringBefore('?'))
                        ?: throw IOException("Video container is not supported.")
                    if (!VideoContainerValidator.matchesMime(mimeType, container)) {
                        throw IOException("Video response content does not match its declared container type.")
                    }
                    return Result(
                        mimeType = mimeType,
                        bytesWritten = stagingFile.length(),
                        totalBytes = totalBytes,
                        etag = response.header("ETag").orEmpty().take(MAX_HEADER_LENGTH),
                        lastModified = response.header("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH)
                    )
                }
            } finally {
                cancellation.clear(call)
            }
        }
    }

    private fun validateUrl(rawUrl: String): String {
        val uri = URI(rawUrl.trim())
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "http" || scheme == "https") { "Only HTTP(S) media sources are supported." }
        require(uri.host.isNullOrBlank().not() && uri.rawUserInfo == null && uri.rawFragment == null) {
            "Media source URL is invalid or contains embedded credentials."
        }
        val host = uri.host.lowercase(Locale.ROOT)
        require(host != "localhost" && !host.endsWith(".localhost") && !host.endsWith(".local") ||
            allowLoopbackForTests && host == "localhost"
        ) { "Local network media sources are not supported." }
        val addresses = InetAddress.getAllByName(host.trim('[', ']'))
        require(addresses.isNotEmpty()) { "Media source host did not resolve." }
        addresses.forEach(::requireAllowedAddress)
        return uri.toString()
    }

    internal fun resolveRedirect(currentUrl: String, location: String): String {
        val current = URI(currentUrl)
        val next = current.resolve(URI(location))
        val nextUrl = try {
            validateUrl(next.toString())
        } catch (error: IllegalArgumentException) {
            throw RedirectRejectedException()
        }
        if (current.scheme.equals("https", true) && !URI(nextUrl).scheme.equals("https", true)) {
            throw RedirectRejectedException()
        }
        return nextUrl
    }

    private fun requireAllowedAddress(address: InetAddress) {
        val allowed = allowLoopbackForTests && address.isLoopbackAddress ||
            HlsHttpClient.isPublicAddress(address)
        require(allowed) { "Media source resolves to a private or reserved network address." }
    }

    private fun matchesPreviousValidator(
        responseEtag: String,
        responseLastModified: String,
        previousEtag: String,
        previousLastModified: String
    ): Boolean = when {
        previousEtag.isNotBlank() -> responseEtag.isNotBlank() && responseEtag == previousEtag
        previousLastModified.isNotBlank() ->
            responseLastModified.isNotBlank() && responseLastModified == previousLastModified
        else -> false
    }

    private data class ContentRange(
        val start: Long,
        val endInclusive: Long,
        val total: Long
    )

    private fun parseUnsatisfiedContentRange(value: String): Long? {
        val match = UNSATISFIED_CONTENT_RANGE.matchEntire(value.trim()) ?: return null
        return match.groupValues[1].toLongOrNull()
    }

    private fun parseContentRange(value: String): ContentRange? {
        val match = CONTENT_RANGE.matchEntire(value.trim()) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        val total = match.groupValues[3].takeIf { it != "*" }?.toLongOrNull() ?: -1L
        if (end < start || (total >= 0L && end >= total)) return null
        return ContentRange(start, end, total)
    }

    private companion object {
        const val CONNECT_TIMEOUT_SECONDS = 15L
        const val READ_TIMEOUT_SECONDS = 30L
        const val CALL_TIMEOUT_SECONDS = 0L
        const val PROBE_TIMEOUT_SECONDS = 30L
        const val MAX_REDIRECTS = 5
        const val MAX_HEADER_LENGTH = 1_024
        const val MINIMUM_VIDEO_BYTES = 8L
        const val CONTAINER_PREFIX_BYTES = 376
        const val DEFAULT_USER_AGENT = "RAIN Browser Direct Video"
        val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        val RETRYABLE_HTTP_CODES = setOf(408, 425, 429) + (500..599)
        val CONTENT_RANGE = Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+|\\*)", RegexOption.IGNORE_CASE)
        val UNSATISFIED_CONTENT_RANGE = Regex("bytes \\*/([0-9]+)", RegexOption.IGNORE_CASE)
    }
}
