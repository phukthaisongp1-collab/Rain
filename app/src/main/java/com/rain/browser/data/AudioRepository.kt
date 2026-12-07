package com.rain.browser.data

import com.rain.browser.downloads.AudioContainerValidator
import com.rain.browser.downloads.ManagedVideoPathPolicy
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.UUID

/** Independent persistence for audio-only media; no raw source URL or credentials are stored. */
class AudioRepository(
    private val storage: Storage,
    private val managedDirectory: File
) {
    fun enqueue(
        sourceUrl: String,
        title: String,
        mimeType: String,
        userConfirmedPermission: Boolean,
        now: Long = System.currentTimeMillis()
    ): AudioRecord {
        require(userConfirmedPermission) { "User authorization confirmation is required before downloading audio." }
        val safeReference = redactedSourceReference(sourceUrl)
        val normalizedMime = AudioContainerValidator.normalizeMimeType(mimeType)
            ?: throw IllegalArgumentException("Audio format is not supported.")
        require(now >= 0L)
        val record = AudioRecord(
            id = UUID.randomUUID().toString(),
            sourceReference = safeReference,
            title = sanitizeTitle(title),
            mimeType = normalizedMime,
            container = "",
            codec = "",
            durationMs = 0L,
            sizeBytes = 0L,
            bytesDownloaded = 0L,
            filePath = "",
            status = AudioStatus.QUEUED,
            downloadedAt = 0L,
            expiresAt = null,
            isLiked = false,
            lastError = "",
            etag = "",
            lastModified = "",
            checksumSha256 = "",
            authorizationConfirmed = true,
            playbackPositionMs = 0L,
            createdAt = now,
            updatedAt = now
        )
        persist(record)
        return record
    }

    fun get(id: String): AudioRecord? = storage.get(TABLE, id)?.toRecord()

    fun list(status: AudioStatus? = null): List<AudioRecord> =
        storage.query(TABLE, orderBy = "created_at DESC")
            .mapNotNull { it.toRecord() }
            .filter { status == null || it.status == status }

    fun findBySource(sourceUrl: String): List<AudioRecord> {
        val reference = runCatching { redactedSourceReference(sourceUrl) }.getOrNull() ?: return emptyList()
        return list().filter { it.sourceReference == reference }
    }

    fun redactedSourceReference(rawUrl: String): String {
        val uri = URI(rawUrl.trim())
        require((uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.rawFragment == null
        ) { "Audio source URL must be a valid HTTP(S) URL." }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(rawUrl.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return URI(
            uri.scheme.lowercase(),
            null,
            uri.host.lowercase(),
            uri.port,
            "/__rain_audio_source__",
            "rain_source=$digest",
            null
        ).toASCIIString()
    }

    fun markDownloading(id: String, now: Long = System.currentTimeMillis()): AudioRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING, AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE) ||
            now < 0L
        ) return null
        return current.copy(status = AudioStatus.DOWNLOADING, lastError = "", updatedAt = now)
            .also(::persist)
    }

    fun setDestination(id: String, file: File, now: Long = System.currentTimeMillis()): AudioRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(AudioStatus.QUEUED, AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE) ||
            now < 0L || !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file)
        ) return null
        return current.copy(filePath = file.canonicalPath, updatedAt = now).also(::persist)
    }

    fun updateProgress(
        id: String,
        bytesDownloaded: Long,
        totalBytes: Long,
        etag: String,
        lastModified: String,
        now: Long = System.currentTimeMillis()
    ): AudioRecord? {
        if (bytesDownloaded < 0L || totalBytes < -1L || etag.length > MAX_HEADER_LENGTH ||
            lastModified.length > MAX_HEADER_LENGTH || now < 0L
        ) return null
        val current = get(id) ?: return null
        if (current.status != AudioStatus.DOWNLOADING) return null
        return current.copy(
            bytesDownloaded = bytesDownloaded,
            sizeBytes = totalBytes.coerceAtLeast(0L),
            etag = etag,
            lastModified = lastModified,
            updatedAt = now
        ).also(::persist)
    }

    fun markVerifying(id: String, now: Long = System.currentTimeMillis()): AudioRecord? {
        val current = get(id) ?: return null
        if (current.status != AudioStatus.DOWNLOADING || now < 0L) return null
        return current.copy(status = AudioStatus.VERIFYING, updatedAt = now).also(::persist)
    }

    fun markPendingPlayerValidation(
        id: String,
        file: File,
        mimeType: String,
        now: Long = System.currentTimeMillis()
    ): AudioRecord? {
        val current = get(id) ?: return null
        if (current.status != AudioStatus.VERIFYING || now < 0L ||
            !file.isFile || file.length() <= 0L ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file) ||
            (current.filePath.isNotBlank() && !runCatching { File(current.filePath).canonicalFile == file.canonicalFile }.getOrDefault(false))
        ) return null
        val validation = runCatching { AudioContainerValidator.validate(file, mimeType) }
            .getOrElse { error ->
                return markCorrupted(id, error.message ?: "Audio validation failed.", now)
            }
        val checksum = runCatching { sha256(file) }.getOrElse {
            return markCorrupted(id, "Unable to verify audio SHA-256.", now)
        }
        return current.copy(
            mimeType = validation.mimeType,
            container = validation.container.name,
            codec = validation.codec,
            durationMs = validation.durationMs,
            sizeBytes = file.length(),
            bytesDownloaded = file.length(),
            filePath = file.canonicalPath,
            checksumSha256 = checksum,
            status = AudioStatus.PENDING_PLAYER_VALIDATION,
            downloadedAt = 0L,
            expiresAt = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    /** READY is only granted after the existing Media3 player has prepared the file. */
    fun markReady(
        id: String,
        file: File,
        preparedDurationMs: Long,
        now: Long = System.currentTimeMillis()
    ): AudioRecord? {
        val current = get(id) ?: return null
        if (current.status != AudioStatus.PENDING_PLAYER_VALIDATION ||
            preparedDurationMs < 0L || now < 0L ||
            !file.isFile || !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file) ||
            !runCatching { File(current.filePath).canonicalFile == file.canonicalFile }.getOrDefault(false) ||
            file.length() != current.sizeBytes ||
            !current.checksumSha256.matches(SHA256_PATTERN)
        ) return null
        val validation = runCatching { AudioContainerValidator.validate(file, current.mimeType) }
            .getOrElse { error ->
                return markCorrupted(id, error.message ?: "Audio validation failed after playback.", now)
            }
        val checksum = runCatching { sha256(file) }.getOrElse {
            return markCorrupted(id, "Unable to recheck audio SHA-256.", now)
        }
        if (!checksum.equals(current.checksumSha256, ignoreCase = true) ||
            validation.container.name != current.container || validation.codec != current.codec
        ) return markCorrupted(id, "Audio file changed before player validation.", now)
        return current.copy(
            durationMs = preparedDurationMs.takeIf { it > 0L } ?: validation.durationMs,
            status = AudioStatus.READY,
            downloadedAt = now,
            expiresAt = if (current.isLiked) null else now + AUDIO_RETENTION_MILLIS,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun markNeedsAuthorization(
        id: String,
        reason: String = "Audio source authorization must be refreshed.",
        now: Long = System.currentTimeMillis()
    ): AudioRecord? = updateStatus(
        id,
        setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING, AudioStatus.PAUSED),
        AudioStatus.NEEDS_AUTHORIZATION,
        reason,
        now
    )

    fun markSourceExpired(id: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(
            id,
            setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING),
            AudioStatus.SOURCE_EXPIRED,
            "Audio source has expired. Scan the source page again.",
            now
        )

    fun markPaused(id: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(
            id,
            setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING),
            AudioStatus.PAUSED,
            "Audio download paused.",
            now
        )

    fun markPausedStorage(id: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(
            id,
            setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING),
            AudioStatus.PAUSED_STORAGE,
            "Not enough storage space for audio download.",
            now
        )

    fun markCanceled(id: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(
            id,
            setOf(
                AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING,
                AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE, AudioStatus.NEEDS_AUTHORIZATION
            ),
            AudioStatus.CANCELED,
            "",
            now
        )

    fun markFailed(id: String, reason: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(
            id,
            setOf(
                AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING,
                AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE
            ),
            AudioStatus.FAILED,
            reason,
            now
        )

    fun markCorrupted(id: String, reason: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(
            id,
            setOf(AudioStatus.DOWNLOADING, AudioStatus.VERIFYING, AudioStatus.PENDING_PLAYER_VALIDATION, AudioStatus.READY),
            AudioStatus.FAILED_CORRUPTED,
            reason,
            now
        )

    fun markMissing(id: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updateStatus(id, setOf(AudioStatus.READY), AudioStatus.MISSING, "Audio file is missing.", now)

    fun updatePlaybackPosition(
        id: String,
        positionMs: Long,
        now: Long = System.currentTimeMillis()
    ): AudioRecord? {
        if (positionMs < 0L || now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != AudioStatus.READY) return null
        val safePosition = if (current.durationMs > 0L) positionMs.coerceAtMost(current.durationMs) else positionMs
        return current.copy(playbackPositionMs = safePosition, updatedAt = now).also(::persist)
    }

    fun markPlaybackCompleted(id: String, now: Long = System.currentTimeMillis()): AudioRecord? =
        updatePlaybackPosition(id, 0L, now)

    fun resetForRetry(id: String, now: Long = System.currentTimeMillis()): AudioRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(
                AudioStatus.FAILED, AudioStatus.FAILED_CORRUPTED, AudioStatus.CANCELED,
                AudioStatus.MISSING, AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE,
                AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED
            ) || now < 0L
        ) return null
        val finalFile = current.filePath.takeIf { it.isNotBlank() }?.let(::File)
        val staging = finalFile?.let { File(it.parentFile, it.name + ".part") }
        val safeResume = staging != null &&
            ManagedVideoPathPolicy.isManagedFile(managedDirectory, staging) &&
            staging.isFile && staging.length() == current.bytesDownloaded &&
            current.bytesDownloaded > 0L &&
            (current.etag.isNotBlank() || current.lastModified.isNotBlank())
        return current.copy(
            status = AudioStatus.QUEUED,
            bytesDownloaded = if (safeResume) current.bytesDownloaded else 0L,
            etag = if (safeResume) current.etag else "",
            lastModified = if (safeResume) current.lastModified else "",
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun removeMetadata(id: String): Boolean = storage.delete(TABLE, id) > 0

    private fun updateStatus(
        id: String,
        allowed: Set<AudioStatus>,
        next: AudioStatus,
        reason: String,
        now: Long
    ): AudioRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.status !in allowed) return null
        return current.copy(
            status = next,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    private fun persist(record: AudioRecord) {
        storage.set(TABLE, record.id, mapOf(
            "source_reference" to record.sourceReference,
            "title" to record.title,
            "mime_type" to record.mimeType,
            "container" to record.container,
            "codec" to record.codec,
            "duration_ms" to record.durationMs.toString(),
            "size_bytes" to record.sizeBytes.toString(),
            "bytes_downloaded" to record.bytesDownloaded.toString(),
            "file_path" to record.filePath,
            "status" to record.status.name,
            "downloaded_at" to record.downloadedAt.toString(),
            "expires_at" to record.expiresAt?.toString().orEmpty(),
            "is_liked" to if (record.isLiked) "1" else "0",
            "last_error" to record.lastError.take(MAX_ERROR_LENGTH),
            "etag" to record.etag.take(MAX_HEADER_LENGTH),
            "last_modified" to record.lastModified.take(MAX_HEADER_LENGTH),
            "checksum_sha256" to record.checksumSha256.take(64),
            "authorization_confirmed" to if (record.authorizationConfirmed) "1" else "0",
            "playback_position_ms" to record.playbackPositionMs.toString(),
            "created_at" to record.createdAt.toString(),
            "updated_at" to record.updatedAt.toString()
        ))
    }

    private fun Map<String, String>.toRecord(): AudioRecord? = runCatching {
        AudioRecord(
            id = getValue("id"),
            sourceReference = getValue("source_reference"),
            title = getValue("title"),
            mimeType = getValue("mime_type"),
            container = getValue("container"),
            codec = getValue("codec"),
            durationMs = getValue("duration_ms").toLong(),
            sizeBytes = getValue("size_bytes").toLong(),
            bytesDownloaded = getValue("bytes_downloaded").toLong(),
            filePath = getValue("file_path"),
            status = AudioStatus.valueOf(getValue("status")),
            downloadedAt = getValue("downloaded_at").toLong(),
            expiresAt = getValue("expires_at").toLongOrNull(),
            isLiked = getValue("is_liked") == "1",
            lastError = getValue("last_error"),
            etag = getValue("etag"),
            lastModified = getValue("last_modified"),
            checksumSha256 = getValue("checksum_sha256"),
            authorizationConfirmed = getValue("authorization_confirmed") == "1",
            playbackPositionMs = getValue("playback_position_ms").toLong(),
            createdAt = getValue("created_at").toLong(),
            updatedAt = getValue("updated_at").toLong()
        )
    }.getOrNull()

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0) digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeTitle(value: String): String {
        val trimmed = value.trim()
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) ||
            trimmed.contains("://")
        ) return DEFAULT_TITLE
        return trimmed.replace(Regex("[\\p{Cc}/\\\\:*?\"<>|]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim().take(MAX_TITLE_LENGTH).ifBlank { DEFAULT_TITLE }
    }

    private companion object {
        const val TABLE = "audio_records"
        const val DEFAULT_TITLE = "เสียงออฟไลน์"
        const val MAX_TITLE_LENGTH = 512
        const val MAX_ERROR_LENGTH = 512
        const val MAX_HEADER_LENGTH = 1024
        const val BUFFER_SIZE = 64 * 1024
        const val AUDIO_RETENTION_MILLIS = 7L * 24L * 60L * 60L * 1000L
        val SHA256_PATTERN = Regex("[a-fA-F0-9]{64}")
    }
}
