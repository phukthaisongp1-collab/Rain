package com.rain.browser.downloads

import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Verifies a public, directly accessible video response without site cookies
 * or credentials. Redirects and every resolved address are checked natively.
 */
object VideoSourceValidator {
    internal fun validateExternalSourceUrl(
        rawUrl: String,
        cancellation: MediaRequestCancellation? = null
    ): String {
        cancellation?.throwIfCancelled()
        val response = HlsHttpClient.getPrefix(
            rawUrl = rawUrl,
            maximumBytes = EXTERNAL_SOURCE_PREFIX_BYTES,
            accept = "*/*",
            cancellation = cancellation
        )
        require(isExternalContentTypeAllowed(response.contentType)) {
            "External player source is not a supported direct-media response."
        }
        require(isExternalPlaylistPrefixAllowed(response.body)) {
            "External HLS handoff is not enabled until its complete resource graph can be validated."
        }
        require(isExternalResponsePrefixAllowed(response.body)) {
            "External player source returned a web document or non-media text payload."
        }
        return response.finalUrl
    }

    internal fun isExternalContentTypeAllowed(contentType: String): Boolean {
        val normalized = contentType.substringBefore(';').trim().lowercase(Locale.ROOT)
        return !normalized.startsWith("text/") &&
            normalized !in BLOCKED_EXTERNAL_CONTENT_TYPES
    }

    internal fun isExternalPlaylistPrefixAllowed(prefix: ByteArray): Boolean {
        val text = prefix.toString(StandardCharsets.UTF_8).removePrefix("\uFEFF").trimStart()
        return !text.startsWith("#EXTM3U", ignoreCase = true)
    }

    /**
     * Rejects HTML/XML/JSON-style text bodies even when a server mislabels them
     * as application/octet-stream. Binary media signatures remain eligible.
     */
    internal fun isExternalResponsePrefixAllowed(prefix: ByteArray): Boolean {
        val text = prefix.toString(StandardCharsets.UTF_8)
            .removePrefix("\uFEFF")
            .trimStart()
        if (text.isEmpty()) return false
        return !text.startsWith("<") &&
            !text.startsWith("{") &&
            !text.startsWith("[")
    }

    data class ValidatedSource(
        val finalUrl: String,
        val mimeType: String,
        val contentLength: Long,
        val etag: String,
        val lastModified: String,
        val container: VideoContainerValidator.Container
    )

    internal fun validate(
        rawUrl: String,
        allowLoopbackForTests: Boolean = false,
        requestHeaders: Map<String, String> = emptyMap(),
        cancellation: MediaRequestCancellation? = null
    ): ValidatedSource {
        if (!allowLoopbackForTests) {
            return validateWithSecureTransport(rawUrl, requestHeaders, cancellation)
        }
        var current = validatePublicUrl(rawUrl, allowLoopbackForTests)
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            cancellation?.throwIfCancelled()
            val connection = (current.toURL().openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = if (cancellation == null) CONNECT_TIMEOUT_MILLIS else ONLINE_CONNECT_TIMEOUT_MILLIS
                readTimeout = if (cancellation == null) READ_TIMEOUT_MILLIS else ONLINE_READ_TIMEOUT_MILLIS
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Range", "bytes=0-${CONTAINER_PREFIX_BYTES - 1}")
                setRequestProperty("Accept", "video/*")
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Connection", "close")
                SafeMediaRequestHeaders.forTarget(requestHeaders, current.toString())
                    .forEach { (name, value) -> setRequestProperty(name, value) }
            }
            cancellation?.register(connection)

            try {
                cancellation?.throwIfCancelled()
                val responseCode = connection.responseCode
                if (responseCode in REDIRECT_CODES) {
                    require(redirectCount < MAX_REDIRECTS) { "Video source exceeded the redirect limit." }
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalArgumentException("Video source redirect has no destination.")
                    val redirected = validatePublicUrl(current.resolve(location).toString(), allowLoopbackForTests)
                    require(!current.scheme.equals("https", true) || redirected.scheme.equals("https", true)) {
                        "Video source redirects cannot downgrade HTTPS to HTTP."
                    }
                    current = redirected
                    return@repeat
                }

                require(responseCode == HttpURLConnection.HTTP_OK ||
                    responseCode == HttpURLConnection.HTTP_PARTIAL
                ) { "Video source is not publicly accessible (HTTP $responseCode)." }

                if (responseCode == HttpURLConnection.HTTP_PARTIAL) {
                    val contentRange = connection.getHeaderField("Content-Range").orEmpty()
                    val match = CONTENT_RANGE.matchEntire(contentRange)
                        ?: throw IllegalArgumentException("Video source returned an invalid byte range.")
                    val endOffset = match.groupValues[1].toLong()
                    val totalValue = match.groupValues[2]
                    require(totalValue == "*" || endOffset < totalValue.toLong()) {
                        "Video source returned an inconsistent byte range."
                    }
                    val responseLength = connection.contentLengthLong
                    require(responseLength < 0L || responseLength == endOffset + 1L) {
                        "Video source byte range length does not match its response body."
                    }
                }

                val rawMimeType = connection.contentType.orEmpty()
                    .substringBefore(';').trim().lowercase(Locale.ROOT)
                val normalizedMime = VideoContainerValidator.normalizeMimeType(rawMimeType)
                val genericMime = rawMimeType.isBlank() ||
                    rawMimeType == "application/octet-stream" ||
                    rawMimeType == "binary/octet-stream"
                require(normalizedMime != null || genericMime) {
                    "Only recognized video media content types are supported."
                }

                val contentLength = if (responseCode == HttpURLConnection.HTTP_PARTIAL) {
                    connection.getHeaderField("Content-Range")
                        ?.substringAfterLast('/')
                        ?.toLongOrNull() ?: -1L
                } else {
                    connection.contentLengthLong
                }
                require(contentLength < 0L || contentLength >= MIN_CONTAINER_BYTES) {
                    "Video source is too small to contain a supported video container."
                }

                val prefix = connection.inputStream.use { input ->
                    val buffer = ByteArray(CONTAINER_PREFIX_BYTES)
                    var total = 0
                    while (total < buffer.size) {
                        cancellation?.throwIfCancelled()
                        val count = input.read(buffer, total, buffer.size - total)
                        if (count < 0) break
                        total += count
                    }
                    buffer.copyOf(total)
                }
                val container = VideoContainerValidator.detect(prefix)
                val mimeType = normalizedMime
                    ?: VideoContainerValidator.mimeTypeForPath(current.path)
                    ?: VideoContainerValidator.mimeTypeForContainer(container)
                    ?: throw IllegalArgumentException("Video source container is not supported.")
                require(VideoContainerValidator.matchesMime(mimeType, container)) {
                    "Video response content does not match its declared container type."
                }

                return ValidatedSource(
                    finalUrl = current.toString(),
                    mimeType = mimeType,
                    contentLength = contentLength,
                    etag = connection.getHeaderField("ETag").orEmpty().take(MAX_HEADER_LENGTH),
                    lastModified = connection.getHeaderField("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH),
                    container = container
                )
            } finally {
                cancellation?.clear(connection)
                connection.disconnect()
            }
        }
        throw IllegalArgumentException("Unable to validate the video source redirect chain.")
    }

    private fun validateWithSecureTransport(
        rawUrl: String,
        requestHeaders: Map<String, String>,
        cancellation: MediaRequestCancellation?
    ): ValidatedSource {
        val source = validatePublicUrl(rawUrl, allowLoopbackForTests = false)
        cancellation?.throwIfCancelled()
        val response = HlsHttpClient.getPrefix(
            rawUrl = source.toString(),
            maximumBytes = CONTAINER_PREFIX_BYTES,
            accept = "video/*",
            requestHeaders = requestHeaders,
            cancellation = cancellation
        )
        require(response.statusCode == HttpURLConnection.HTTP_OK ||
            response.statusCode == HttpURLConnection.HTTP_PARTIAL
        ) { "Video source returned an unsupported HTTP response." }

        if (response.statusCode == HttpURLConnection.HTTP_PARTIAL) {
            val match = CONTENT_RANGE.matchEntire(response.contentRange)
                ?: throw IllegalArgumentException("Video source returned an invalid byte range.")
            val endOffset = match.groupValues[1].toLong()
            val totalValue = match.groupValues[2]
            require(totalValue == "*" || endOffset < totalValue.toLong()) {
                "Video source returned an inconsistent byte range."
            }
            require(response.body.size.toLong() == endOffset + 1L) {
                "Video source byte range length does not match its response body."
            }
        }

        val rawMimeType = response.contentType
            .substringBefore(';').trim().lowercase(Locale.ROOT)
        val normalizedMime = VideoContainerValidator.normalizeMimeType(rawMimeType)
        val genericMime = rawMimeType.isBlank() ||
            rawMimeType == "application/octet-stream" ||
            rawMimeType == "binary/octet-stream"
        require(normalizedMime != null || genericMime) {
            "Only recognized video media content types are supported."
        }

        val contentLength = response.contentLength
        require(contentLength < 0L || contentLength >= MIN_CONTAINER_BYTES) {
            "Video source is too small to contain a supported video container."
        }
        val container = VideoContainerValidator.detect(response.body)
        val mimeType = normalizedMime
            ?: VideoContainerValidator.mimeTypeForPath(URI(response.finalUrl).path)
            ?: VideoContainerValidator.mimeTypeForContainer(container)
            ?: throw IllegalArgumentException("Video source container is not supported.")
        require(VideoContainerValidator.matchesMime(mimeType, container)) {
            "Video response content does not match its declared container type."
        }

        return ValidatedSource(
            finalUrl = response.finalUrl,
            mimeType = mimeType,
            contentLength = contentLength,
            etag = response.etag,
            lastModified = response.lastModified,
            container = container
        )
    }

    private fun validatePublicUrl(rawUrl: String, allowLoopbackForTests: Boolean): URI {
        val uri = URI(rawUrl.trim())
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        requireMediaSourceSecurity(scheme == "http" || scheme == "https", "Only HTTP(S) video sources are supported.")
        requireMediaSourceSecurity(uri.rawUserInfo == null && uri.rawFragment == null,
            "Video source URL must not contain embedded credentials or fragments.")
        val host = uri.host?.lowercase(Locale.ROOT)
            ?: throw MediaSourceSecurityException("Video source URL has no valid host.")
        requireMediaSourceSecurity(!containsSensitiveQueryParameter(uri),
            "Tokenized or credential-bearing media URLs are not supported.")
        requireMediaSourceSecurity(
            host != "localhost" && !host.endsWith(".localhost") && !host.endsWith(".local") ||
                allowLoopbackForTests && host == "localhost",
            "Local network video sources are not supported."
        )

        val addresses = InetAddress.getAllByName(host.trim('[', ']'))
        requireMediaSourceSecurity(addresses.isNotEmpty(), "Video source host did not resolve.")
        addresses.forEach { address ->
            val testLoopback = allowLoopbackForTests && address.isLoopbackAddress
            requireMediaSourceSecurity(
                testLoopback || HlsHttpClient.isPublicAddress(address),
                "Video source resolves to a private or local network address."
            )
        }
        return uri
    }

    private fun containsSensitiveQueryParameter(uri: URI): Boolean {
        val blocked = setOf(
            "token", "access_token", "auth", "authorization", "key",
            "signature", "sig", "policy", "credential", "session", "cookie",
            "jwt", "api_key", "apikey", "hdnea", "hdnts", "sessionid",
            "password", "pass", "key_pair_id", "x_amz_signature",
            "x_amz_credential", "x_amz_security_token"
        )
        return uri.rawQuery.orEmpty().split('&').any { component ->
            val rawName = component.substringBefore('=')
            val decodedName = runCatching {
                URLDecoder.decode(rawName, StandardCharsets.UTF_8.name())
            }.getOrDefault(rawName)
            val normalizedName = decodedName.lowercase(Locale.ROOT).replace('-', '_')
            normalizedName in blocked || normalizedName.endsWith("_token") ||
                normalizedName.endsWith("token") || normalizedName.contains("signature")
        }
    }

    private val BLOCKED_EXTERNAL_CONTENT_TYPES = setOf(
        "text/html",
        "application/xhtml+xml",
        "application/dash+xml",
        "application/xml",
        "text/xml",
        "application/json",
        "text/javascript",
        "application/javascript",
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "application/mpegurl",
        "audio/mpegurl",
        "audio/x-mpegurl"
    )
    private const val EXTERNAL_SOURCE_PREFIX_BYTES = 16
    private const val CONNECT_TIMEOUT_MILLIS = 8_000
    private const val READ_TIMEOUT_MILLIS = 8_000
    private const val ONLINE_CONNECT_TIMEOUT_MILLIS = 3_000
    private const val ONLINE_READ_TIMEOUT_MILLIS = 3_000
    private const val MAX_REDIRECTS = 5
    private const val CONTAINER_PREFIX_BYTES = 376
    private const val MIN_CONTAINER_BYTES = 8L
    private const val MAX_HEADER_LENGTH = 1_024
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    private val CONTENT_RANGE = Regex("bytes 0-([0-9]+)/([0-9]+|\\*)", RegexOption.IGNORE_CASE)
}
