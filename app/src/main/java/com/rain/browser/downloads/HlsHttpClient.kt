package com.rain.browser.downloads

import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.Locale

class RetryableHlsHttpException(val statusCode: Int) :
    IOException("HLS server returned a temporary HTTP error ($statusCode).")

/**
 * Credential-free HLS transport. DNS answers are screened before connect and
 * the actual connected socket address is screened again before each request.
 */
object HlsHttpClient {
    data class FetchedResponse(
        val finalUrl: String,
        val statusCode: Int,
        val contentType: String,
        val body: ByteArray,
        val contentLength: Long = -1L,
        val contentRange: String = "",
        val etag: String = "",
        val lastModified: String = ""
    )

    private val client: OkHttpClient by lazy {
        secureClientBuilder()
            .retryOnConnectionFailure(false)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private val playbackClient: OkHttpClient by lazy {
        secureClientBuilder()
            .addInterceptor(SafePlaybackRedirectInterceptor())
            .retryOnConnectionFailure(true)
            .build()
    }

    private val onlineValidationClient: OkHttpClient by lazy {
        secureClientBuilder(ONLINE_CONNECT_TIMEOUT_SECONDS, ONLINE_READ_TIMEOUT_SECONDS)
            .retryOnConnectionFailure(false)
            .callTimeout(ONLINE_VALIDATION_CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private class SafePlaybackRedirectInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
            var request = chain.request()
            repeat(HlsHttpClient.MAX_REDIRECTS + 1) { redirectCount ->
                val response = chain.proceed(request)
                if (response.code !in HlsHttpClient.REDIRECT_CODES) return response
                if (redirectCount >= HlsHttpClient.MAX_REDIRECTS) {
                    response.close()
                    throw IOException("Media source exceeded the safe redirect limit.")
                }
                val location = response.header("Location")
                if (location.isNullOrBlank()) {
                    response.close()
                    throw IOException("Media source redirect has no destination.")
                }
                val nextUrl = runCatching {
                    HlsPlaybackRedirectPolicy.resolve(request.url.toString(), location)
                }.getOrElse { error ->
                    response.close()
                    throw error
                }
                response.close()
                val nextRequest = request.newBuilder().url(nextUrl)
                val referer = request.header("Referer")
                if (referer != null &&
                    SafeMediaRequestHeaders.forTarget(mapOf("Referer" to referer), nextUrl).isEmpty()
                ) nextRequest.removeHeader("Referer")
                request = nextRequest.build()
            }
            throw IOException("Unable to resolve the media redirect chain.")
        }
    }

    private fun secureClientBuilder(
        connectTimeoutSeconds: Long = CONNECT_TIMEOUT_SECONDS,
        readTimeoutSeconds: Long = READ_TIMEOUT_SECONDS
    ): OkHttpClient.Builder =
        OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    return Dns.SYSTEM.lookup(hostname).also { addresses ->
                        require(addresses.isNotEmpty()) {
                            "ไม่สามารถค้นหา IP ของ HLS Host ได้"
                        }
                        addresses.forEach(::requirePublicAddress)
                    }
                }
            })
            .addNetworkInterceptor { chain ->
                HlsPlaylistUrlPolicy.validateHttpUrl(chain.request().url.toString())
                val connection = chain.connection()
                    ?: throw IllegalStateException("ไม่พบการเชื่อมต่อเครือข่าย HLS")
                val connectedAddress = connection.socket().inetAddress
                    ?: throw IllegalStateException("ไม่สามารถตรวจสอบ IP ปลายทาง HLS ได้")
                requirePublicAddress(connectedAddress)
                chain.proceed(chain.request())
            }
            .connectionPool(ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)


    /**
     * Media3 upstream using the same credential-free DNS/socket/redirect URL
     * screening as the existing HLS downloader.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun media3DataSourceFactory(requestHeaders: Map<String, String> = emptyMap()): DataSource.Factory {
        val upstreamFactory = OkHttpDataSource.Factory(playbackClient).setUserAgent(USER_AGENT)
        val safeHeaders = SafeMediaRequestHeaders.sanitize(requestHeaders)
        return ResolvingDataSource.Factory(
            upstreamFactory,
            ResolvingDataSource.Resolver { dataSpec ->
                applyPlaybackRequestHeaders(dataSpec, safeHeaders)
            }
        )
    }

    /** Apply the page-origin Referer only to requests that remain on that exact HTTPS origin. */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    internal fun applyPlaybackRequestHeaders(
        dataSpec: DataSpec,
        requestHeaders: Map<String, String>
    ): DataSpec {
        val retainedHeaders = dataSpec.httpRequestHeaders.filterKeys { name ->
            name.lowercase(Locale.ROOT) in ALLOWED_PLAYBACK_HEADERS
        }
        val targetHeaders = SafeMediaRequestHeaders.forTarget(
            requestHeaders,
            dataSpec.uri.toString()
        )
        return dataSpec.withRequestHeaders(retainedHeaders + targetHeaders)
    }

    internal fun get(
        rawUrl: String,
        maximumBytes: Int,
        accept: String = "*/*",
        requestHeaders: Map<String, String> = emptyMap(),
        cancellation: MediaRequestCancellation? = null,
        requestHeadersFor: ((String) -> Map<String, String>)? = null
    ): FetchedResponse {
        require(maximumBytes > 0)
        var currentUrl = HlsPlaylistUrlPolicy.validateHttpUrl(rawUrl)

        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            cancellation?.throwIfCancelled()
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", USER_AGENT)
                .header("Accept", accept)
                .header("Accept-Encoding", "identity")
                .header("Connection", "close")
                .apply {
                    val targetHeaders = requestHeadersFor?.invoke(currentUrl) ?: run {
                        if (sameHttpOrigin(rawUrl, currentUrl)) requestHeaders else emptyMap()
                    }
                    HlsAuthorizedRequestHeaders.sanitize(targetHeaders)
                        .forEach { (name, value) -> header(name, value) }
                }
                .build()

            val call = client.newCall(request)
            if (cancellation != null) call.timeout().timeout(ONLINE_VALIDATION_CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            cancellation?.register(call)
            try {
                call.execute().use { response ->
                if (response.code == 401 || response.code == 403) {
                    throw IllegalArgumentException("แหล่งนี้จำกัดการเก็บวิดีโอออฟไลน์ RAIN ไม่สามารถข้ามข้อจำกัดได้")
                }

                if (response.code in REDIRECT_CODES) {
                    require(redirectCount < MAX_REDIRECTS) {
                        "HLS URL เปลี่ยนเส้นทางเกิน 5 ครั้ง"
                    }
                    val location = response.header("Location")
                        ?: throw IllegalArgumentException("HLS Redirect ไม่มี URL ปลายทาง")
                    val redirected = URI(currentUrl).resolve(URI(location)).toString()
                    val nextUrl = HlsPlaylistUrlPolicy.validateHttpUrl(redirected)
                    require(
                        !currentUrl.startsWith("https://", ignoreCase = true) ||
                            nextUrl.startsWith("https://", ignoreCase = true)
                    ) { "ไม่อนุญาตให้ HLS Redirect ลดระดับจาก HTTPS เป็น HTTP" }
                    currentUrl = nextUrl
                } else {
                    if (response.code != 200) {
                        if (response.code in RETRYABLE_HTTP_CODES) {
                            throw RetryableHlsHttpException(response.code)
                        }
                        throw IllegalArgumentException(
                            "ไม่สามารถดึง HLS resource ได้ (HTTP ${response.code})"
                        )
                    }
                    val body = response.body
                        ?: throw IllegalArgumentException("HLS response ไม่มีข้อมูล")
                    val declaredLength = body.contentLength()
                    require(declaredLength < 0L || declaredLength <= maximumBytes.toLong()) {
                        "HLS resource มีขนาดเกินขีดจำกัดที่รองรับ"
                    }
                    val bytes = body.byteStream().use { input ->
                        val output = ByteArrayOutputStream(minOf(maximumBytes, 64 * 1024))
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0
                        while (true) {
                            cancellation?.throwIfCancelled()
                            val count = input.read(buffer)
                            if (count < 0) break
                            require(count <= maximumBytes - total) {
                                "HLS resource มีขนาดเกินขีดจำกัดที่รองรับ"
                            }
                            total += count
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    return FetchedResponse(
                        finalUrl = currentUrl,
                        statusCode = response.code,
                        contentType = body.contentType()?.toString().orEmpty(),
                        body = bytes
                    )
                }
                }
            } finally {
                cancellation?.clear(call)
            }
        }
        throw IllegalArgumentException("ไม่สามารถตรวจสอบ HLS Redirect ได้")
    }


    /** Fetch only a bounded media prefix using the same DNS and connected-socket checks as playback. */
    internal fun getPrefix(
        rawUrl: String,
        maximumBytes: Int,
        accept: String = "video/*",
        requestHeaders: Map<String, String> = emptyMap(),
        cancellation: MediaRequestCancellation? = null
    ): FetchedResponse {
        require(maximumBytes > 0)
        var currentUrl = HlsPlaylistUrlPolicy.validateHttpUrl(rawUrl)
        val requestClient = if (cancellation == null) client else onlineValidationClient

        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            cancellation?.throwIfCancelled()
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", USER_AGENT)
                .header("Accept", accept)
                .header("Accept-Encoding", "identity")
                .header("Connection", "close")
                .header("Range", "bytes=0-${maximumBytes - 1}")
                .apply {
                    SafeMediaRequestHeaders.forTarget(requestHeaders, currentUrl)
                        .forEach { (name, value) -> header(name, value) }
                }
                .build()

            val call = requestClient.newCall(request)
            if (cancellation != null) {
                call.timeout().timeout(ONLINE_VALIDATION_CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            }
            cancellation?.register(call)
            try {
                call.execute().use { response ->
                    if (response.code == 401 || response.code == 403) {
                        throw IllegalArgumentException("Media source requires credentials or protected access.")
                    }
                    if (response.code in REDIRECT_CODES) {
                        require(redirectCount < MAX_REDIRECTS) {
                            "Media source exceeded the safe redirect limit."
                        }
                        val location = response.header("Location")
                            ?: throw IllegalArgumentException("Media source redirect has no destination.")
                        currentUrl = HlsPlaybackRedirectPolicy.resolve(currentUrl, location)
                        return@repeat
                    }
                    if (response.code !in setOf(200, 206)) {
                        if (response.code in RETRYABLE_HTTP_CODES) {
                            throw RetryableHlsHttpException(response.code)
                        }
                        throw IllegalArgumentException("Media source returned HTTP ${response.code}.")
                    }

                    val body = response.body
                        ?: throw IllegalArgumentException("Media source response has no body.")
                    val bytes = body.byteStream().use { input ->
                        val output = ByteArrayOutputStream(minOf(maximumBytes, 64 * 1024))
                        val buffer = ByteArray(minOf(maximumBytes, DEFAULT_BUFFER_SIZE))
                        var total = 0
                        while (total < maximumBytes) {
                            cancellation?.throwIfCancelled()
                            val count = input.read(buffer, 0, minOf(buffer.size, maximumBytes - total))
                            if (count < 0) break
                            if (count == 0) continue
                            total += count
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    val contentRange = response.header("Content-Range").orEmpty()
                    val contentLength = if (response.code == 206) {
                        CONTENT_RANGE_TOTAL.matchEntire(contentRange)
                            ?.groupValues?.get(1)?.toLongOrNull() ?: -1L
                    } else {
                        body.contentLength()
                    }
                    return FetchedResponse(
                        finalUrl = currentUrl,
                        statusCode = response.code,
                        contentType = body.contentType()?.toString().orEmpty(),
                        body = bytes,
                        contentLength = contentLength,
                        contentRange = contentRange,
                        etag = response.header("ETag").orEmpty().take(MAX_HEADER_LENGTH),
                        lastModified = response.header("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH)
                    )
                }
            } finally {
                cancellation?.clear(call)
            }
        }
        throw IllegalArgumentException("Unable to validate the media source redirect chain.")
    }

    data class StreamedResponse(
        val finalUrl: String,
        val statusCode: Int,
        val contentType: String,
        val bytesWritten: Long
    )

    /**
     * Streams one checked HLS resource to a managed temporary file without
     * buffering the media body in memory. onBytesRead may reject a transfer.
     */
    fun downloadToFile(
        rawUrl: String,
        destination: File,
        maximumBytes: Long,
        requestHeadersFor: (String) -> Map<String, String> = { emptyMap() },
        onBytesRead: (Long) -> Unit = {}
    ): StreamedResponse {
        require(maximumBytes > 0L)
        var currentUrl = HlsPlaylistUrlPolicy.validateHttpUrl(rawUrl)
        destination.parentFile?.let { parent ->
            require(parent.isDirectory || parent.mkdirs()) {
                "ไม่สามารถสร้างโฟลเดอร์ชั่วคราวสำหรับ HLS ได้"
            }
        }

        try {
            repeat(MAX_REDIRECTS + 1) { redirectCount ->
                val request = Request.Builder()
                    .url(currentUrl)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "*/*")
                    .header("Accept-Encoding", "identity")
                    .header("Connection", "close")
                    .apply {
                        HlsAuthorizedRequestHeaders.sanitize(requestHeadersFor(currentUrl))
                            .forEach { (name, value) -> header(name, value) }
                    }
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.code == 401 || response.code == 403) {
                        throw IllegalArgumentException("แหล่งนี้จำกัดการเก็บวิดีโอออฟไลน์ RAIN ไม่สามารถข้ามข้อจำกัดได้")
                    }

                    if (response.code in REDIRECT_CODES) {
                        require(redirectCount < MAX_REDIRECTS) {
                            "HLS URL เปลี่ยนเส้นทางเกิน 5 ครั้ง"
                        }
                        val location = response.header("Location")
                            ?: throw IllegalArgumentException("HLS Redirect ไม่มี URL ปลายทาง")
                        val redirected = URI(currentUrl).resolve(URI(location)).toString()
                        val nextUrl = HlsPlaylistUrlPolicy.validateHttpUrl(redirected)
                        require(
                            !currentUrl.startsWith("https://", ignoreCase = true) ||
                                nextUrl.startsWith("https://", ignoreCase = true)
                        ) { "ไม่อนุญาตให้ HLS Redirect ลดระดับจาก HTTPS เป็น HTTP" }
                        currentUrl = nextUrl
                    } else {
                        if (response.code != 200) {
                            if (response.code in RETRYABLE_HTTP_CODES) {
                                throw RetryableHlsHttpException(response.code)
                            }
                            throw IllegalArgumentException(
                                "ไม่สามารถดึง HLS resource ได้ (HTTP ${response.code})"
                            )
                        }
                        val body = response.body
                            ?: throw IllegalArgumentException("HLS response ไม่มีข้อมูล")
                        val declaredLength = body.contentLength()
                        require(declaredLength < 0L || declaredLength <= maximumBytes) {
                            "HLS resource exceeds the supported 64-bit size range."
                        }
                        var total = 0L
                        FileOutputStream(destination, false).use { output ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    require(count.toLong() <= maximumBytes - total) {
                                        "HLS resource exceeds the supported 64-bit size range."
                                    }
                                    onBytesRead(count.toLong())
                                    output.write(buffer, 0, count)
                                    total += count
                                }
                            }
                            output.fd.sync()
                        }
                        return StreamedResponse(
                            finalUrl = currentUrl,
                            statusCode = response.code,
                            contentType = body.contentType()?.toString().orEmpty(),
                            bytesWritten = total
                        )
                    }
                }
            }
            throw IllegalArgumentException("ไม่สามารถตรวจสอบ HLS Redirect ได้")
        } catch (error: Exception) {
            runCatching { destination.delete() }
            throw error
        }
    }

    private fun sameHttpOrigin(firstUrl: String, secondUrl: String): Boolean {
        val first = runCatching { URI(firstUrl) }.getOrNull() ?: return false
        val second = runCatching { URI(secondUrl) }.getOrNull() ?: return false
        fun port(uri: URI): Int = when {
            uri.port >= 0 -> uri.port
            uri.scheme.equals("https", true) -> 443
            else -> 80
        }
        return first.scheme.equals(second.scheme, true) &&
            first.host.equals(second.host, true) && port(first) == port(second)
    }

    private fun requirePublicAddress(address: InetAddress) {
        requireMediaSourceSecurity(
            isPublicAddress(address),
            "HLS Host เชื่อมต่อไปยังเครือข่ายภายในหรือ IP ที่ไม่ปลอดภัย"
        )
    }

    internal fun isPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress ||
            address.isLinkLocalAddress || address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) return false

        val bytes = address.address
        if (address is Inet4Address || bytes.size == 4) {
            val a = bytes[0].toInt() and 0xff
            val b = bytes[1].toInt() and 0xff
            val c = bytes[2].toInt() and 0xff
            return when {
                a == 0 || a == 10 || a == 127 || a >= 224 -> false
                a == 100 && b in 64..127 -> false
                a == 169 && b == 254 -> false
                a == 172 && b in 16..31 -> false
                a == 192 && b == 168 -> false
                a == 192 && b == 0 && (c == 0 || c == 2) -> false
                a == 192 && b == 88 && c == 99 -> false
                a == 198 && b in 18..19 -> false
                a == 198 && b == 51 && c == 100 -> false
                a == 203 && b == 0 && c == 113 -> false
                else -> true
            }
        }

        if (address !is Inet6Address || bytes.size != 16) return false
        val first = bytes[0].toInt() and 0xff
        val second = bytes[1].toInt() and 0xff
        val third = bytes[2].toInt() and 0xff
        val fourth = bytes[3].toInt() and 0xff
        val isGlobalUnicast = first and 0xe0 == 0x20
        val isDocumentation = first == 0x20 && second == 0x01 &&
            third == 0x0d && fourth == 0xb8
        val isSpecial2001 = first == 0x20 && second == 0x01 &&
            (third == 0x00 || third == 0x01)
        val isSixToFour = first == 0x20 && second == 0x02
        return isGlobalUnicast && !isDocumentation && !isSpecial2001 && !isSixToFour
    }

    private const val CONNECT_TIMEOUT_SECONDS = 8L
    private const val READ_TIMEOUT_SECONDS = 15L
    private const val ONLINE_CONNECT_TIMEOUT_SECONDS = 3L
    private const val ONLINE_READ_TIMEOUT_SECONDS = 3L
    private const val MAX_HEADER_LENGTH = 1_024
    private const val CALL_TIMEOUT_SECONDS = 30L
    private const val ONLINE_VALIDATION_CALL_TIMEOUT_SECONDS = 10L
    private const val MAX_REDIRECTS = 5
    private const val USER_AGENT = "RAIN Browser HLS"
    private val ALLOWED_PLAYBACK_HEADERS = setOf(
        "accept",
        "accept-encoding",
        "user-agent",
        "range",
        "if-range",
        "if-none-match",
        "if-modified-since",
        "cache-control"
    )
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    private val RETRYABLE_HTTP_CODES = setOf(408, 425, 429) + (500..599)
    private val CONTENT_RANGE_TOTAL = Regex("bytes 0-[0-9]+/([0-9]+|\\*)", RegexOption.IGNORE_CASE)
}

internal object HlsPlaybackRedirectPolicy {
    fun resolve(currentUrl: String, location: String): String {
        val current = URI(currentUrl)
        val destination = current.resolve(URI(location))
        val nextUrl = HlsPlaylistUrlPolicy.validateHttpUrl(destination.toString())
        requireMediaSourceSecurity(
            !current.scheme.equals("https", true) ||
                URI(nextUrl).scheme.equals("https", true),
            "Media redirects cannot downgrade HTTPS to HTTP."
        )
        return nextUrl
    }
}
