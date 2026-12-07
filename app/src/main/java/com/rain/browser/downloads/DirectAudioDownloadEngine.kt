package com.rain.browser.downloads

import com.rain.browser.data.AudioRecord
import com.rain.browser.data.AudioRepository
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

/** Direct HTTP(S) Audio transfer with origin-scoped credentials and validator-bound resume. */
internal class DirectAudioDownloadEngine(
    private val repository: AudioRepository,
    private val managedDirectory: File
) {
    data class Progress(val record: AudioRecord, val bytes: Long, val totalBytes: Long)
    data class Result(val record: AudioRecord, val file: File, val bytes: Long, val totalBytes: Long)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    val addresses = Dns.SYSTEM.lookup(hostname)
                    require(addresses.isNotEmpty()) { "Audio source host did not resolve." }
                    addresses.forEach(::requirePublicAddress)
                    return addresses
                }
            })
            .addNetworkInterceptor { chain ->
                val address = chain.connection()?.socket()?.inetAddress
                    ?: throw IOException("Unable to verify the connected audio host.")
                requirePublicAddress(address)
                chain.proceed(chain.request())
            }
            .connectionPool(ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_MINUTES, TimeUnit.MINUTES)
            .build()
    }

    fun execute(
        recordId: String,
        sourceUrl: String,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: MediaRequestCancellation,
        onProgress: (Progress) -> Unit = {}
    ): Result {
        val initial = repository.get(recordId)
            ?: throw IllegalArgumentException("Audio record does not exist.")
        require(initial.authorizationConfirmed) { "Audio download requires explicit user confirmation." }
        require(initial.sourceReference == repository.redactedSourceReference(sourceUrl)) {
            "Audio source does not match the confirmed record."
        }
        require(managedDirectory.exists() || managedDirectory.mkdirs()) {
            "RAIN audio storage is unavailable."
        }
        require(managedDirectory.isDirectory) { "RAIN audio storage path is not a directory." }

        val extension = AudioContainerValidator.extensionForMime(initial.mimeType)
            ?: throw IllegalArgumentException("Audio format is not supported.")
        val finalFile = File(managedDirectory, "rain-audio-$recordId.$extension")
        val stagingFile = File(managedDirectory, "rain-audio-$recordId.$extension.part")
        require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalFile) &&
            ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingFile)
        ) { "Audio destination is outside RAIN-managed storage." }

        repository.setDestination(recordId, finalFile)
            ?: throw IllegalStateException("Audio destination could not be prepared.")
        var record = repository.markDownloading(recordId)
            ?: throw IllegalStateException("Audio record is not ready for transfer.")
        var offset = stagingFile.takeIf { it.isFile && it.length() == record.bytesDownloaded }
            ?.length() ?: 0L
        var etag = record.etag
        var lastModified = record.lastModified
        if (offset > 0L && etag.isBlank() && lastModified.isBlank()) {
            stagingFile.delete()
            offset = 0L
        }

        try {
            val transfer = try {
                transfer(
                    sourceUrl, initial.mimeType, stagingFile, userAgent, requestContext,
                    cancellation, offset, etag, lastModified
                ) { bytes, total, responseEtag, responseModified ->
                    record = repository.updateProgress(
                        recordId, bytes, total, responseEtag, responseModified
                    ) ?: record
                    onProgress(Progress(record, bytes, total))
                }
            } catch (_: ResumeRejectedException) {
                if (stagingFile.exists() && !stagingFile.delete()) {
                    throw IOException("Unable to restart the partial audio transfer.")
                }
                offset = 0L
                etag = ""
                lastModified = ""
                record = repository.updateProgress(recordId, 0L, -1L, "", "") ?: record
                transfer(
                    sourceUrl, initial.mimeType, stagingFile, userAgent, requestContext,
                    cancellation, 0L, "", ""
                ) { bytes, total, responseEtag, responseModified ->
                    record = repository.updateProgress(
                        recordId, bytes, total, responseEtag, responseModified
                    ) ?: record
                    onProgress(Progress(record, bytes, total))
                }
            }

            cancellation.throwIfCancelled()
            if (transfer.totalBytes >= 0L && stagingFile.length() != transfer.totalBytes) {
                throw IOException("Downloaded audio size does not match the server response.")
            }
            if (stagingFile.length() <= 0L || stagingFile.length() > MAX_AUDIO_BYTES) {
                throw IOException("Downloaded audio size is outside the supported limit.")
            }
            repository.markVerifying(recordId)
                ?: throw IllegalStateException("Audio record could not enter verification.")
            val validation = try {
                AudioContainerValidator.validate(stagingFile, transfer.mimeType)
            } catch (error: Exception) {
                repository.markCorrupted(recordId, "Audio container or codec validation failed.")
                throw error
            }
            require(validation.mimeType == initial.mimeType) {
                "Downloaded audio format differs from the confirmed format."
            }

            if (finalFile.exists()) {
                require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalFile) && finalFile.delete()) {
                    "Unable to replace the previous incomplete audio file."
                }
            }
            check(stagingFile.renameTo(finalFile)) { "Unable to finalize the verified audio file." }
            val pending = repository.markPendingPlayerValidation(
                recordId, finalFile, validation.mimeType
            ) ?: throw IOException("Audio package failed structural validation.")
            return Result(pending, finalFile, finalFile.length(), transfer.totalBytes)
        } catch (error: Exception) {
            when (error) {
                is AuthorizationRequiredException -> repository.markNeedsAuthorization(recordId)
                is SourceExpiredException -> repository.markSourceExpired(recordId)
                is AudioStorageException -> repository.markPausedStorage(recordId)
                is InterruptedException, is java.io.InterruptedIOException -> repository.markPaused(recordId)
                is RedirectRejectedException -> repository.markFailed(recordId, "Audio redirect rejected by security policy.")
                else -> repository.markFailed(recordId, safeError(error))
            }
            throw error
        }
    }

    private data class TransferResult(
        val mimeType: String,
        val totalBytes: Long,
        val etag: String,
        val lastModified: String
    )

    private fun transfer(
        rawUrl: String,
        expectedMime: String,
        stagingFile: File,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: MediaRequestCancellation,
        resumeOffset: Long,
        previousEtag: String,
        previousLastModified: String,
        onProgress: (Long, Long, String, String) -> Unit
    ): TransferResult {
        var currentUrl = validateUrl(rawUrl)
        var redirectCount = 0
        var requestedOffset = resumeOffset
        var allowOriginBoundHeaders = true
        while (true) {
            cancellation.throwIfCancelled()
            val contextualHeaders = requestContext?.headersFor(
                currentUrl,
                allowOriginBoundHeaders = allowOriginBoundHeaders
            ).orEmpty()
            val safeAgent = safeHeader(userAgent).ifBlank { DEFAULT_USER_AGENT }
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", contextualHeaders["User-Agent"] ?: safeAgent)
                .header("Accept", "audio/*, application/octet-stream;q=0.8, */*;q=0.1")
                .header("Accept-Encoding", "identity")
                .header("Connection", "close")
                .apply {
                    contextualHeaders.forEach { (name, value) ->
                        if (name.equals("Cookie", true) || name.equals("Authorization", true) ||
                            name.equals("Referer", true)
                        ) header(name, value)
                    }
                    if (requestedOffset > 0L) {
                        header("Range", "bytes=$requestedOffset-")
                        header("If-Range", previousEtag.ifBlank { previousLastModified })
                    }
                }
                .build()
            val call = client.newCall(request)
            cancellation.register(call)
            try {
                call.execute().use { response ->
                    cancellation.throwIfCancelled()
                    if (response.code in REDIRECT_CODES) {
                        if (redirectCount >= MAX_REDIRECTS) throw RedirectRejectedException()
                        val location = response.header("Location") ?: throw RedirectRejectedException()
                        val nextUrl = resolveRedirect(currentUrl, location)
                        if (currentUrl.startsWith("https://", true) &&
                            nextUrl.startsWith("http://", true)
                        ) throw RedirectRejectedException()
                        if (!sameOrigin(currentUrl, nextUrl)) allowOriginBoundHeaders = false
                        currentUrl = nextUrl
                        redirectCount++
                        return@use
                    }
                    when (response.code) {
                        401, 403 -> throw AuthorizationRequiredException()
                        404, 410 -> throw SourceExpiredException()
                        416 -> throw ResumeRejectedException()
                        in RETRYABLE_HTTP_CODES -> throw RetryableDirectTransferException(response.code)
                        200, 206 -> Unit
                        else -> throw IOException("Audio source returned HTTP " + response.code + ".")
                    }
                    val body = response.body ?: throw IOException("Audio response has no body.")
                    val partial = response.code == 206
                    var append = partial && requestedOffset > 0L
                    if (partial) {
                        val range = parseContentRange(response.header("Content-Range").orEmpty())
                            ?: throw IOException("Audio source returned an invalid byte range.")
                        if (range.start != requestedOffset || range.total < 0L ||
                            range.endInclusive < range.start
                        ) throw ResumeRejectedException()
                        val rangeLength = range.endInclusive - range.start + 1L
                        if (body.contentLength() >= 0L && body.contentLength() != rangeLength) {
                            throw IOException("Audio byte range length is inconsistent.")
                        }
                        if (requestedOffset > 0L && !matchesValidator(
                                response.header("ETag").orEmpty(),
                                response.header("Last-Modified").orEmpty(),
                                previousEtag,
                                previousLastModified
                            )
                        ) throw ResumeRejectedException()
                    } else if (requestedOffset > 0L) {
                        requestedOffset = 0L
                        append = false
                    }

                    val rawMime = body.contentType()?.toString()?.substringBefore(';')
                        ?.trim()?.lowercase(Locale.ROOT).orEmpty()
                    val responseMime = AudioContainerValidator.normalizeMimeType(rawMime)
                    val genericMime = rawMime.isBlank() || rawMime == "application/octet-stream" ||
                        rawMime == "binary/octet-stream"
                    if (!genericMime && responseMime == null) {
                        throw IOException("Audio response MIME type is not supported.")
                    }
                    val expected = AudioContainerValidator.normalizeMimeType(expectedMime)
                        ?: throw IOException("Confirmed audio MIME type is not supported.")
                    if (responseMime != null && responseMime != expected) {
                        throw IOException("Audio response MIME type changed during transfer.")
                    }

                    val totalBytes = if (partial) {
                        parseContentRange(response.header("Content-Range").orEmpty())?.total ?: -1L
                    } else body.contentLength()
                    if (totalBytes > MAX_AUDIO_BYTES) throw AudioStorageException()
                    if (totalBytes > 0L && totalBytes > stagingFile.parentFile!!.usableSpace) {
                        throw AudioStorageException()
                    }
                    stagingFile.parentFile?.let { parent ->
                        if (!parent.isDirectory && !parent.mkdirs()) {
                            throw IOException("Unable to create RAIN audio storage.")
                        }
                    }

                    var written = requestedOffset
                    var responseBytes = 0L
                    FileOutputStream(stagingFile, append).use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(BUFFER_SIZE)
                            while (true) {
                                cancellation.throwIfCancelled()
                                val count = input.read(buffer)
                                if (count < 0) break
                                if (count == 0) continue
                                responseBytes += count
                                written += count
                                if (written > MAX_AUDIO_BYTES ||
                                    stagingFile.parentFile?.usableSpace?.let { it < count.toLong() } == true
                                ) throw AudioStorageException()
                                cancellation.runIfActive { output.write(buffer, 0, count) }
                                val etag = response.header("ETag").orEmpty().take(MAX_HEADER_LENGTH)
                                val modified = response.header("Last-Modified").orEmpty().take(MAX_HEADER_LENGTH)
                                onProgress(written, totalBytes, etag, modified)
                            }
                            output.fd.sync()
                        }
                    }
                    if (partial) {
                        val range = parseContentRange(response.header("Content-Range").orEmpty())
                            ?: throw IOException("Audio source returned an invalid byte range.")
                        if (responseBytes != range.endInclusive - range.start + 1L) {
                            throw IOException("Audio response ended before the declared byte range was complete.")
                        }
                    } else if (body.contentLength() >= 0L && responseBytes != body.contentLength()) {
                        throw IOException("Audio response ended before Content-Length was received.")
                    }
                    if (totalBytes >= 0L && stagingFile.length() != totalBytes) {
                        throw IOException("Audio size does not match the declared total.")
                    }
                    val prefix = stagingFile.inputStream().use { it.readNBytes(MAX_PREFIX_BYTES) }
                    val container = AudioContainerValidator.detect(prefix)
                    if (!AudioContainerValidator.matchesMime(expected, container)) {
                        throw IOException("Audio content does not match the confirmed container.")
                    }
                    return TransferResult(
                        mimeType = responseMime ?: expected,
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

    private data class ContentRange(val start: Long, val endInclusive: Long, val total: Long)

    private fun parseContentRange(value: String): ContentRange? {
        val match = CONTENT_RANGE.matchEntire(value.trim()) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        val total = match.groupValues[3].toLongOrNull() ?: return null
        return ContentRange(start, end, total).takeIf { start >= 0L && end >= start && total > end }
    }

    private fun matchesValidator(etag: String, modified: String, oldEtag: String, oldModified: String): Boolean =
        (oldEtag.isNotBlank() && etag == oldEtag) ||
            (oldEtag.isBlank() && oldModified.isNotBlank() && modified == oldModified)

    private fun resolveRedirect(base: String, location: String): String = try {
        val resolved = URI(base).resolve(location.trim())
        validateUrl(resolved.toASCIIString())
    } catch (_: Exception) {
        throw RedirectRejectedException()
    }

    private fun validateUrl(raw: String): String {
        val uri = URI(raw.trim())
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "http" || scheme == "https") { "Only HTTP(S) audio sources are supported." }
        require(!uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.rawFragment == null) {
            "Audio source URL is invalid or contains embedded credentials."
        }
        val host = uri.host
        if (host.matches(Regex("[0-9.]+")) || host.contains(":")) {
            val literalAddress = runCatching { InetAddress.getByName(host) }.getOrElse {
                throw IllegalArgumentException("Audio source address is invalid.")
            }
            requirePublicAddress(literalAddress)
        }
        return uri.toASCIIString()
    }

    private fun sameOrigin(first: String, second: String): Boolean {
        val a = AuthorizedMediaRequestContext.parseOrigin(first) ?: return false
        val b = AuthorizedMediaRequestContext.parseOrigin(second) ?: return false
        return a.matches(b)
    }

    private fun requirePublicAddress(address: InetAddress) {
        val bytes = address.address
        val uniqueLocalIpv6 = bytes.size == 16 && (bytes[0].toInt() and 0xfe) == 0xfc
        require(!address.isAnyLocalAddress && !address.isLoopbackAddress &&
            !address.isLinkLocalAddress && !address.isSiteLocalAddress &&
            !address.isMulticastAddress && !uniqueLocalIpv6
        ) { "Audio source resolved to a non-public network address." }
    }

    private fun safeHeader(value: String): String = value.take(MAX_HEADER_LENGTH).takeIf {
        it.isNotBlank() && it.none { character ->
            character == '\r' || character == '\n' || character == '\u0000'
        }
    }.orEmpty()

    private fun safeError(error: Throwable): String = when (error) {
        is RetryableDirectTransferException -> "Temporary audio server error."
        is ResumeRejectedException -> "Audio resume validation failed."
        is RedirectRejectedException -> "Audio redirect rejected by security policy."
        else -> error.message.orEmpty()
            .take(MAX_ERROR_LENGTH)
            .replace(Regex("https?://\\S+"), "[source]")
            .ifBlank { "Audio transfer failed." }
    }

    private class AudioStorageException : IOException("RAIN audio storage is full or unavailable.")

    private companion object {
        const val MAX_AUDIO_BYTES = 1_073_741_824L
        const val MAX_PREFIX_BYTES = 64 * 1024
        const val MAX_HEADER_LENGTH = 1024
        const val MAX_ERROR_LENGTH = 512
        const val BUFFER_SIZE = 64 * 1024
        const val CONNECT_TIMEOUT_SECONDS = 15L
        const val READ_TIMEOUT_SECONDS = 30L
        const val CALL_TIMEOUT_MINUTES = 30L
        const val MAX_REDIRECTS = 8
        const val DEFAULT_USER_AGENT = "RAIN Browser"
        val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        val RETRYABLE_HTTP_CODES = setOf(408, 425, 429, 500, 502, 503, 504)
        val CONTENT_RANGE = Regex("bytes (\\d+)-(\\d+)/(\\d+)")
    }
}
