package com.rain.browser.data

import com.rain.browser.downloads.ManagedVideoPathPolicy
import com.rain.browser.downloads.ManagedVideoFileReplacement
import com.rain.browser.downloads.HlsPackageValidator
import com.rain.browser.downloads.DashPackageValidator
import com.rain.browser.downloads.VideoChecksum
import com.rain.browser.downloads.VideoContainerValidator
import java.io.File
import java.net.URI
import java.util.UUID

const val HLS_MEDIA_MIME_TYPE = "application/vnd.apple.mpegurl"
const val DASH_MEDIA_MIME_TYPE = "application/dash+xml"

enum class VideoStatus {
    QUEUED,
    DOWNLOADING,
    VERIFYING,
    PENDING_PLAYER_VALIDATION,
    READY,
    FAILED,
    FAILED_CORRUPTED,
    CANCELED,
    MISSING,
    PAUSED_STORAGE,
    PAUSED,
    NEEDS_AUTHORIZATION,
    SOURCE_EXPIRED,
    REDIRECT_REJECTED
}

data class VideoRecord(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val bytesDownloaded: Long,
    val downloadId: Long?,
    val filePath: String,
    val status: VideoStatus,
    val downloadedAt: Long,
    val expiresAt: Long?,
    val isLiked: Boolean,
    val unlikedAt: Long?,
    val lastError: String,
    val etag: String,
    val lastModified: String,
    val checksumSha256: String,
    val authorizationConfirmed: Boolean,
    val lastOpenedAt: Long?,
    val playbackPositionMs: Long,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Persists RAIN-managed video metadata in the existing application database.
 * File transfer and file deletion remain owned by their dedicated components.
 */
class VideoRepository(
    private val storage: Storage,
    private val managedDirectory: File
) {
    fun enqueue(
        url: String,
        title: String,
        thumbnailUrl: String = "",
        mimeType: String = "",
        userConfirmedPermission: Boolean = false,
        now: Long = System.currentTimeMillis()
    ): VideoRecord {
        require(userConfirmedPermission) { "User authorization confirmation is required before downloading media." }
        require(isSafeWebUrl(url)) { "Video source URL must be a valid HTTP(S) URL." }
        require(thumbnailUrl.isBlank() || isSafeWebUrl(thumbnailUrl)) {
            "Thumbnail URL must be blank or a valid HTTP(S) URL."
        }
        require(now >= 0L) { "Timestamp must not be negative." }
        val safeTitle = sanitizeDisplayTitle(title)
        val record = VideoRecord(
            id = UUID.randomUUID().toString(),
            url = url,
            title = safeTitle,
            thumbnailUrl = thumbnailUrl,
            mimeType = mimeType.trim().take(MAX_MIME_LENGTH),
            durationMs = 0L,
            sizeBytes = 0L,
            bytesDownloaded = 0L,
            downloadId = null,
            filePath = "",
            status = VideoStatus.QUEUED,
            downloadedAt = 0L,
            expiresAt = null,
            isLiked = false,
            unlikedAt = null,
            lastError = "",
            etag = "",
            lastModified = "",
            checksumSha256 = "",
            authorizationConfirmed = true,
            lastOpenedAt = null,
            playbackPositionMs = 0L,
            createdAt = now,
            updatedAt = now
        )
        persist(record)
        return record
    }

    fun get(id: String): VideoRecord? = storage.get(TABLE, id)?.toRecord()

    fun list(status: VideoStatus? = null): List<VideoRecord> =
        storage.query(TABLE, orderBy = "created_at DESC")
            .mapNotNull { it.toRecord() }
            .filter { status == null || it.status == status }

    /** Matches both current redacted references and legacy records written with the raw source URL. */
    fun findByUrl(url: String): List<VideoRecord> {
        val redacted = runCatching { redactedSourceReference(url) }.getOrNull()
        return list().filter { it.url == url || (redacted != null && it.url == redacted) }
    }

    fun updateSourceReference(id: String, redactedUrl: String): VideoRecord? {
        if (!isRedactedSourceReference(redactedUrl)) return null
        val current = get(id) ?: return null
        if (current.url == redactedUrl) return current
        return current.copy(url = redactedUrl, updatedAt = System.currentTimeMillis()).also(::persist)
    }

    /** One-time additive cleanup for HLS records created by older builds with raw query strings. */
    fun redactLegacyHlsSourceUrls(): Int {
        var updated = 0
        list().filter { it.mimeType == HLS_MEDIA_MIME_TYPE && !isRedactedSourceReference(it.url) }
            .forEach { record ->
                val redacted = runCatching { redactedSourceReference(record.url) }.getOrNull() ?: return@forEach
                val requiresAuthorization = record.status in setOf(
                    VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING
                )
                val migrated = record.copy(
                    url = redacted,
                    status = if (requiresAuthorization) VideoStatus.NEEDS_AUTHORIZATION else record.status,
                    downloadId = if (requiresAuthorization) null else record.downloadId,
                    lastError = if (requiresAuthorization) {
                        "HLS source authorization must be refreshed before resuming."
                    } else record.lastError,
                    updatedAt = System.currentTimeMillis()
                )
                persist(migrated)
                updated++
            }
        return updated
    }

    private fun isRedactedSourceReference(url: String): Boolean = runCatching {
        val uri = URI(url)
        uri.rawUserInfo == null &&
            uri.rawQuery?.matches(Regex("rain_source=[a-f0-9]{64}")) == true &&
            uri.rawFragment == null
    }.getOrDefault(false)

    fun updateTransfer(
        id: String,
        downloadId: Long,
        bytesDownloaded: Long,
        totalBytes: Long,
        etag: String = "",
        lastModified: String = "",
        now: Long = System.currentTimeMillis(),
        mimeType: String? = null
    ): VideoRecord? {
        if (downloadId < 0L || bytesDownloaded < 0L || totalBytes < -1L || now < 0L) return null
        val normalizedMimeType = mimeType?.let(VideoContainerValidator::normalizeMimeType)
        if (mimeType != null && normalizedMimeType == null) return null
        val current = get(id) ?: return null
        if (current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING)) return null
        val updated = current.copy(
            mimeType = normalizedMimeType ?: current.mimeType,
            downloadId = downloadId,
            bytesDownloaded = bytesDownloaded,
            sizeBytes = if (totalBytes >= 0L) totalBytes else current.sizeBytes,
            status = VideoStatus.DOWNLOADING,
            etag = etag.take(MAX_HEADER_LENGTH).ifBlank { current.etag },
            lastModified = lastModified.take(MAX_HEADER_LENGTH).ifBlank { current.lastModified },
            updatedAt = now
        )
        persist(updated)
        return updated
    }

    /** Starts or resumes a persisted HLS transfer without a DownloadManager request ID. */
    fun startHlsTransfer(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) return null
        return current.copy(
            downloadId = null,
            status = VideoStatus.DOWNLOADING,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    /** Persists HLS progress while keeping the byte total unknown until remux completes. */
    @Synchronized
    fun updateHlsProgress(
        id: String,
        bytesDownloaded: Long,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (bytesDownloaded < 0L || now < 0L) return null
        val current = get(id) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE || current.status != VideoStatus.DOWNLOADING) return null
        return current.copy(
            bytesDownloaded = maxOf(current.bytesDownloaded, bytesDownloaded),
            updatedAt = now
        ).also(::persist)
    }

    /** Starts a new in-memory Direct Video transfer without persisting its ephemeral request ID. */
    fun startDirectTransfer(
        id: String,
        destination: File,
        totalBytes: Long = -1L,
        resumeOffset: Long = 0L,
        etag: String = "",
        lastModified: String = "",
        mimeType: String? = null,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (totalBytes < -1L || resumeOffset < 0L || now < 0L) return null
        val normalizedMime = mimeType?.let(VideoContainerValidator::normalizeMimeType)
        if (mimeType != null && normalizedMime == null) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.QUEUED ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, destination)
        ) return null
        return current.copy(
            filePath = destination.canonicalPath,
            mimeType = normalizedMime ?: current.mimeType,
            bytesDownloaded = resumeOffset,
            sizeBytes = when {
                totalBytes >= 0L -> totalBytes
                resumeOffset > 0L -> current.sizeBytes
                else -> 0L
            },
            downloadId = null,
            status = VideoStatus.DOWNLOADING,
            etag = etag.take(MAX_HEADER_LENGTH),
            lastModified = lastModified.take(MAX_HEADER_LENGTH),
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    /** Stores only transfer counters and safe HTTP validators; request credentials are never persisted. */
    fun updateDirectProgress(
        id: String,
        bytesDownloaded: Long,
        totalBytes: Long,
        etag: String = "",
        lastModified: String = "",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (bytesDownloaded < 0L || totalBytes < -1L || now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.DOWNLOADING || current.downloadId != null) return null
        return current.copy(
            bytesDownloaded = bytesDownloaded,
            sizeBytes = if (totalBytes >= 0L) totalBytes else current.sizeBytes,
            etag = etag.take(MAX_HEADER_LENGTH).ifBlank { current.etag },
            lastModified = lastModified.take(MAX_HEADER_LENGTH).ifBlank { current.lastModified },
            updatedAt = now
        ).also(::persist)
    }

    fun markDirectPaused(
        id: String,
        reason: String = "หยุดการเก็บวิดีโอชั่วคราว",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.mimeType == HLS_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) return null
        return current.copy(
            status = VideoStatus.PAUSED,
            downloadId = null,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun markNeedsAuthorization(
        id: String,
        reason: String = "ต้องยืนยันสิทธิ์การเข้าถึงแหล่งวิดีโออีกครั้ง",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? = markDirectFailureState(id, VideoStatus.NEEDS_AUTHORIZATION, reason, now)

    fun markSourceExpired(
        id: String,
        reason: String = "ลิงก์วิดีโอหมดอายุ กรุณาตรวจจับแหล่งสื่อใหม่",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? = markDirectFailureState(id, VideoStatus.SOURCE_EXPIRED, reason, now)

    fun markRedirectRejected(
        id: String,
        reason: String = "แหล่งวิดีโอเปลี่ยนเส้นทางไปยังปลายทางที่ไม่อนุญาต",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? = markDirectFailureState(id, VideoStatus.REDIRECT_REJECTED, reason, now)

    private fun markDirectFailureState(
        id: String,
        status: VideoStatus,
        reason: String,
        now: Long
    ): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.mimeType == HLS_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) return null
        return current.copy(
            status = status,
            downloadId = null,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun redactedSourceReference(rawUrl: String): String {
        val uri = URI(rawUrl.trim())
        require((uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
        ) { "Video source URL must be a valid HTTP(S) URL." }
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(rawUrl.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return URI(uri.scheme.lowercase(), null, uri.host.lowercase(), uri.port, uri.path, "rain_source=$digest", null)
            .toASCIIString()
    }

    fun markVerifying(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status != VideoStatus.DOWNLOADING || now < 0L) return null
        return current.copy(status = VideoStatus.VERIFYING, updatedAt = now).also(::persist)
    }

    /**
     * Legacy direct-file promotion retained for migration/test compatibility.
     * New downloads must use markFilePendingPlaybackValidation() followed by
     * markReadyFile() after successful preparation in the shared Media3 Player.
     */
    @Deprecated("Use markFilePendingPlaybackValidation() and markReadyFile() for direct downloads.")
    fun markReady(
        id: String,
        file: File,
        durationMs: Long = 0L,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)) return null
        if (durationMs < 0L || now < 0L) return null
        if (!file.isFile || !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file)) {
            return failCorrupted(current, "Video file is missing or outside RAIN storage.", now, file)
        }

        val prefix = runCatching { file.inputStream().use { it.readNBytes(CONTAINER_PREFIX_BYTES) } }
            .getOrElse { return failCorrupted(current, "Unable to read video container.", now, file) }
        if (VideoContainerValidator.detect(prefix) == VideoContainerValidator.Container.UNKNOWN) {
            return failCorrupted(current, "Unrecognized or corrupted video container.", now, file)
        }

        val updated = current.copy(
            filePath = file.canonicalPath,
            durationMs = durationMs,
            sizeBytes = file.length(),
            bytesDownloaded = file.length(),
            status = VideoStatus.READY,
            downloadedAt = now,
            expiresAt = if (current.isLiked) null else now + VIDEO_RETENTION_MILLIS,
            lastError = "",
            updatedAt = now
        )
        persist(updated)
        return updated
    }

    /**
     * Stores a structurally validated direct video file as pending. The shared
     * Media3 Player must successfully prepare it before the record becomes READY.
     */
    fun markFilePendingPlaybackValidation(
        id: String,
        file: File,
        mimeType: String,
        checksumSha256: String,
        durationMs: Long = 0L,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        val normalizedMime = VideoContainerValidator.normalizeMimeType(mimeType) ?: return null
        if (current.mimeType == HLS_MEDIA_MIME_TYPE ||
            current.status != VideoStatus.VERIFYING ||
            durationMs < 0L ||
            now < 0L ||
            !checksumSha256.matches(SHA256_PATTERN)
        ) return null
        if (!file.isFile || file.length() <= 0L ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file) ||
            !runCatching { File(current.filePath).canonicalFile == file.canonicalFile }.getOrDefault(false)
        ) {
            return failCorrupted(current, "Video file is missing or outside RAIN storage.", now, file)
        }
        val container = runCatching {
            file.inputStream().use { it.readNBytes(CONTAINER_PREFIX_BYTES) }
        }.getOrElse {
            return failCorrupted(current, "Unable to read the video container signature.", now, file)
        }.let(VideoContainerValidator::detect)
        if (!VideoContainerValidator.matchesMime(normalizedMime, container)) {
            return failCorrupted(
                current,
                "Video container signature does not match the declared media type.",
                now,
                file
            )
        }
        return current.copy(
            mimeType = normalizedMime,
            filePath = file.canonicalPath,
            durationMs = durationMs,
            sizeBytes = file.length(),
            bytesDownloaded = file.length(),
            checksumSha256 = checksumSha256.lowercase(),
            status = VideoStatus.PENDING_PLAYER_VALIDATION,
            downloadedAt = 0L,
            expiresAt = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    /**
     * Promotes a direct file to READY only after the shared Media3 Player reaches
     * STATE_READY and the managed path, container and SHA-256 are revalidated.
     */
    fun markReadyFile(
        id: String,
        file: File,
        durationMs: Long,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType == HLS_MEDIA_MIME_TYPE ||
            current.status != VideoStatus.PENDING_PLAYER_VALIDATION ||
            durationMs < 0L ||
            now < 0L ||
            !file.isFile ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file) ||
            !runCatching { File(current.filePath).canonicalFile == file.canonicalFile }.getOrDefault(false)
        ) return null
        val prefix = runCatching {
            file.inputStream().use { it.readNBytes(CONTAINER_PREFIX_BYTES) }
        }.getOrElse {
            return failCorrupted(current, "Unable to re-read the video container signature.", now, file)
        }
        val container = VideoContainerValidator.detect(prefix)
        if (!VideoContainerValidator.matchesMime(current.mimeType, container) ||
            file.length() != current.sizeBytes ||
            !current.checksumSha256.matches(SHA256_PATTERN)
        ) {
            return failCorrupted(current, "Video container or size changed before player validation.", now, file)
        }
        val checksum = runCatching { VideoChecksum.sha256(file) }.getOrElse {
            return failCorrupted(current, "Unable to verify video SHA-256 after playback preparation.", now, file)
        }
        if (!checksum.equals(current.checksumSha256, ignoreCase = true)) {
            return failCorrupted(current, "Video SHA-256 changed before player validation.", now, file)
        }
        return current.copy(
            durationMs = durationMs,
            status = VideoStatus.READY,
            downloadedAt = now,
            expiresAt = if (current.isLiked) null else now + VIDEO_RETENTION_MILLIS,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    /**
     * Stores a structurally validated HLS package but keeps it non-READY until
     * the existing shared RAIN Player successfully prepares the local master.
     */
    fun markPackagePendingPlaybackValidation(
        id: String,
        directory: File,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.DOWNLOADING, VideoStatus.VERIFYING) ||
            now < 0L
        ) return null
        if (!directory.isDirectory || !ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory)) {
            return failCorrupted(current, "HLS package is missing or outside RAIN storage.", now, directory)
        }
        val validation = runCatching { HlsPackageValidator.validate(directory) }
            .getOrElse { error ->
                return failCorrupted(
                    current,
                    error.message?.take(MAX_ERROR_LENGTH) ?: "HLS package validation failed.",
                    now,
                    directory
                )
            }
        return current.copy(
            filePath = directory.canonicalPath,
            durationMs = validation.durationMs,
            sizeBytes = validation.sizeBytes,
            bytesDownloaded = validation.sizeBytes,
            checksumSha256 = validation.checksumSha256,
            status = VideoStatus.PENDING_PLAYER_VALIDATION,
            downloadedAt = 0L,
            expiresAt = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    /**
     * Marks an HLS package READY only after its local graph/integrity is checked
     * again from the shared Player's successful Media3 prepare callback.
     */
    fun markReadyPackage(
        id: String,
        directory: File,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE ||
            current.status != VideoStatus.PENDING_PLAYER_VALIDATION ||
            now < 0L ||
            !directory.isDirectory ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory) ||
            !runCatching { File(current.filePath).canonicalFile == directory.canonicalFile }.getOrDefault(false)
        ) return null
        val validation = runCatching { HlsPackageValidator.validate(directory) }
            .getOrElse { error ->
                return failCorrupted(
                    current,
                    error.message?.take(MAX_ERROR_LENGTH) ?: "HLS package validation failed.",
                    now,
                    directory
                )
            }
        if (validation.sizeBytes != current.sizeBytes ||
            validation.checksumSha256 != current.checksumSha256
        ) {
            return failCorrupted(current, "HLS package changed before shared-player validation.", now, directory)
        }
        return current.copy(
            durationMs = validation.durationMs,
            status = VideoStatus.READY,
            downloadedAt = now,
            expiresAt = if (current.isLiked) null else now + VIDEO_RETENTION_MILLIS,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun startDashTransfer(
        id: String,
        finalDirectory: File,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType != DASH_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING) ||
            now < 0L || !ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalDirectory)
        ) return null
        return current.copy(
            filePath = finalDirectory.canonicalPath,
            downloadId = null,
            status = VideoStatus.DOWNLOADING,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun markDashPackagePendingPlaybackValidation(
        id: String,
        directory: File,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType != DASH_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.DOWNLOADING, VideoStatus.VERIFYING) ||
            now < 0L || !directory.isDirectory ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory)
        ) return null
        val validation = runCatching { DashPackageValidator().validate(directory) }.getOrElse {
            return failCorrupted(current, "DASH package failed integrity validation.", now, directory)
        }
        if (validation.packageMetadata.optString("recordId") != id) {
            return failCorrupted(current, "DASH package record identity does not match.", now, directory)
        }
        val metadataFile = File(directory, DashPackageValidator.PACKAGE_METADATA_FILE)
        val packageDigest = runCatching { VideoChecksum.sha256(metadataFile) }.getOrElse {
            return failCorrupted(current, "DASH package metadata checksum failed.", now, directory)
        }
        return current.copy(
            filePath = directory.canonicalPath,
            sizeBytes = validation.totalBytes,
            bytesDownloaded = validation.totalBytes,
            checksumSha256 = packageDigest,
            status = VideoStatus.PENDING_PLAYER_VALIDATION,
            downloadedAt = 0L,
            expiresAt = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun markReadyDashPackage(
        id: String,
        directory: File,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType != DASH_MEDIA_MIME_TYPE ||
            current.status != VideoStatus.PENDING_PLAYER_VALIDATION ||
            now < 0L || !directory.isDirectory ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory) ||
            !runCatching { File(current.filePath).canonicalFile == directory.canonicalFile }.getOrDefault(false)
        ) return null
        val validation = runCatching { DashPackageValidator().validate(directory) }.getOrElse {
            return failCorrupted(current, "DASH package changed before Player validation.", now, directory)
        }
        if (validation.packageMetadata.optString("recordId") != id) {
            return failCorrupted(current, "DASH package record identity changed.", now, directory)
        }
        val digest = runCatching {
            VideoChecksum.sha256(File(directory, DashPackageValidator.PACKAGE_METADATA_FILE))
        }.getOrNull()
        if (validation.totalBytes != current.sizeBytes || digest.isNullOrBlank() ||
            !digest.equals(current.checksumSha256, true)
        ) return failCorrupted(current, "DASH package integrity changed before Player validation.", now, directory)
        return current.copy(
            status = VideoStatus.READY,
            downloadedAt = now,
            expiresAt = if (current.isLiked) null else now + VIDEO_RETENTION_MILLIS,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun markDashMissing(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        val current = get(id) ?: return null
        if (current.mimeType != DASH_MEDIA_MIME_TYPE || current.status != VideoStatus.READY || now < 0L) return null
        return current.copy(status = VideoStatus.MISSING, lastError = "DASH package is missing.", updatedAt = now)
            .also(::persist)
    }

    fun like(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY) return null
        return current.copy(
            isLiked = true,
            unlikedAt = null,
            expiresAt = null,
            updatedAt = now
        ).also(::persist)
    }

    fun unlike(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY || !current.isLiked) return null
        return current.copy(
            isLiked = false,
            unlikedAt = now,
            expiresAt = now + VIDEO_RETENTION_MILLIS,
            updatedAt = now
        ).also(::persist)
    }

    fun updatePlaybackState(
        id: String,
        positionMs: Long,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (positionMs < 0L || now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY) return null
        val safePosition = if (current.durationMs > 0L) {
            positionMs.coerceAtMost(current.durationMs)
        } else {
            positionMs
        }
        return current.copy(
            playbackPositionMs = safePosition,
            lastOpenedAt = now,
            updatedAt = now
        ).also(::persist)
    }

    fun markPlaybackCompleted(
        id: String,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY) return null
        return current.copy(
            playbackPositionMs = 0L,
            lastOpenedAt = now,
            updatedAt = now
        ).also(::persist)
    }

    fun updateChecksumSha256(
        id: String,
        checksumSha256: String,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (now < 0L || !checksumSha256.matches(SHA256_PATTERN)) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY) return null
        return current.copy(
            checksumSha256 = checksumSha256.lowercase(),
            updatedAt = now
        ).also(::persist)
    }

    fun markReadyCorrupted(
        id: String,
        reason: String,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY) return null
        return current.copy(
            status = VideoStatus.FAILED_CORRUPTED,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun markCorrupted(
        id: String,
        file: File,
        reason: String,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(
                VideoStatus.DOWNLOADING,
                VideoStatus.VERIFYING,
                VideoStatus.PENDING_PLAYER_VALIDATION, VideoStatus.SOURCE_EXPIRED
            ) || now < 0L
        ) return null
        return failCorrupted(current, reason.trim().take(MAX_ERROR_LENGTH), now, file)
    }

    fun markMissing(
        id: String,
        reason: String = "Video file is missing from RAIN storage.",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.status != VideoStatus.READY) return null
        return current.copy(
            status = VideoStatus.MISSING,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun markPausedForStorage(
        id: String,
        reason: String,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(
                VideoStatus.QUEUED,
                VideoStatus.DOWNLOADING,
                VideoStatus.VERIFYING
            ) || now < 0L
        ) return null
        return current.copy(
            status = VideoStatus.PAUSED_STORAGE,
            downloadId = null,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun markFailed(id: String, reason: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status == VideoStatus.READY || now < 0L) return null
        return current.copy(
            status = VideoStatus.FAILED,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun setDestination(id: String, file: File, now: Long = System.currentTimeMillis()): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status != VideoStatus.QUEUED || now < 0L ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, file)
        ) return null
        return current.copy(
            filePath = file.canonicalPath,
            updatedAt = now
        ).also(::persist)
    }

    fun markCanceled(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING) || now < 0L) return null
        return current.copy(
            status = VideoStatus.CANCELED,
            downloadId = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    @Synchronized
    fun markHlsCanceled(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) return null
        return current.copy(
            status = VideoStatus.CANCELED,
            downloadId = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    @Synchronized
    fun markHlsNeedsAuthorization(
        id: String,
        reason: String = "HLS source authorization must be refreshed before resuming.",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        if (now < 0L) return null
        val current = get(id) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE ||
            current.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) return null
        return current.copy(
            status = VideoStatus.NEEDS_AUTHORIZATION,
            downloadId = null,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun markQueuePaused(
        id: String,
        reason: String = "Download queue paused by the user.",
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(
                VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING,
                VideoStatus.CANCELED
            ) || now < 0L
        ) return null
        return current.copy(
            status = VideoStatus.PAUSED,
            downloadId = null,
            lastError = reason.trim().take(MAX_ERROR_LENGTH),
            updatedAt = now
        ).also(::persist)
    }

    fun markQueueCanceled(
        id: String,
        now: Long = System.currentTimeMillis()
    ): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(
                VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING,
                VideoStatus.PAUSED, VideoStatus.PAUSED_STORAGE, VideoStatus.NEEDS_AUTHORIZATION,
                VideoStatus.PENDING_PLAYER_VALIDATION
            ) || now < 0L
        ) return null
        return current.copy(
            status = VideoStatus.CANCELED,
            downloadId = null,
            lastError = "",
            updatedAt = now
        ).also(::persist)
    }

    fun resetForRetry(id: String, now: Long = System.currentTimeMillis()): VideoRecord? {
        val current = get(id) ?: return null
        if (current.status !in setOf(
                VideoStatus.FAILED,
                VideoStatus.FAILED_CORRUPTED,
                VideoStatus.CANCELED,
                VideoStatus.MISSING,
                VideoStatus.PAUSED_STORAGE,
                VideoStatus.PAUSED,
                VideoStatus.NEEDS_AUTHORIZATION,
                VideoStatus.SOURCE_EXPIRED,
                VideoStatus.REDIRECT_REJECTED
            ) || now < 0L
        ) return null
        val stagingFile = current.filePath.takeIf { it.isNotBlank() }
            ?.let { ManagedVideoFileReplacement.stagingFile(File(it)) }
        val preserveAuthorizedResume = current.url.contains("rain_source=") &&
            current.status in setOf(VideoStatus.NEEDS_AUTHORIZATION, VideoStatus.FAILED, VideoStatus.PAUSED_STORAGE, VideoStatus.PAUSED) &&
            current.bytesDownloaded > 0L &&
            (current.etag.isNotBlank() || current.lastModified.isNotBlank()) &&
            stagingFile != null &&
            ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingFile) &&
            stagingFile.isFile &&
            stagingFile.length() == current.bytesDownloaded
        return current.copy(
            bytesDownloaded = if (preserveAuthorizedResume) current.bytesDownloaded else 0L,
            downloadId = null,
            // Keep the final managed path so a validated replacement can atomically replace it.
            filePath = current.filePath,
            status = VideoStatus.QUEUED,
            lastError = "",
            etag = if (preserveAuthorizedResume) current.etag else "",
            lastModified = if (preserveAuthorizedResume) current.lastModified else "",
            updatedAt = now
        ).also(::persist)
    }

    /** Removes metadata only. The managed file must be deleted by a path-validated owner. */
    fun removeMetadata(id: String): Boolean = storage.delete(TABLE, id) > 0

    private fun failCorrupted(
        current: VideoRecord,
        reason: String,
        now: Long,
        candidateFile: File? = null
    ): VideoRecord {
        val currentFile = current.filePath.takeIf { it.isNotBlank() }?.let(::File)
        val safeManagedPath = sequenceOf(currentFile, candidateFile).filterNotNull().firstNotNullOfOrNull { file ->
            file.takeIf { ManagedVideoPathPolicy.isManagedFile(managedDirectory, it) }
                ?.canonicalPath
        }.orEmpty()
        return current.copy(
            status = VideoStatus.FAILED_CORRUPTED,
            filePath = safeManagedPath,
            lastError = reason,
            updatedAt = now
        ).also(::persist)
    }

    private fun persist(record: VideoRecord) {
        storage.set(TABLE, record.id, mapOf(
            "url" to record.url,
            "title" to record.title,
            "thumbnail_url" to record.thumbnailUrl,
            "mime_type" to record.mimeType,
            "duration_ms" to record.durationMs.toString(),
            "size_bytes" to record.sizeBytes.toString(),
            "bytes_downloaded" to record.bytesDownloaded.toString(),
            "download_id" to record.downloadId?.toString().orEmpty(),
            "file_path" to record.filePath,
            "status" to record.status.name,
            "downloaded_at" to record.downloadedAt.toString(),
            "expires_at" to record.expiresAt?.toString().orEmpty(),
            "is_liked" to if (record.isLiked) "1" else "0",
            "unliked_at" to record.unlikedAt?.toString().orEmpty(),
            "last_error" to record.lastError,
            "etag" to record.etag,
            "last_modified" to record.lastModified,
            "checksum_sha256" to record.checksumSha256.take(64),
            "authorization_confirmed" to if (record.authorizationConfirmed) "1" else "0",
            "last_opened_at" to record.lastOpenedAt?.toString().orEmpty(),
            "playback_position_ms" to record.playbackPositionMs.toString(),
            "created_at" to record.createdAt.toString(),
            "updated_at" to record.updatedAt.toString()
        ))
    }

    private fun Map<String, String>.toRecord(): VideoRecord? = runCatching {
        VideoRecord(
            id = getValue("id"),
            url = getValue("url"),
            title = getValue("title"),
            thumbnailUrl = getValue("thumbnail_url"),
            mimeType = getValue("mime_type"),
            durationMs = getValue("duration_ms").toLong(),
            sizeBytes = getValue("size_bytes").toLong(),
            bytesDownloaded = getValue("bytes_downloaded").toLong(),
            downloadId = getValue("download_id").toLongOrNull(),
            filePath = getValue("file_path"),
            status = VideoStatus.valueOf(getValue("status")),
            downloadedAt = getValue("downloaded_at").toLong(),
            expiresAt = getValue("expires_at").toLongOrNull(),
            isLiked = getValue("is_liked") == "1",
            unlikedAt = getValue("unliked_at").toLongOrNull(),
            lastError = getValue("last_error"),
            etag = getValue("etag"),
            lastModified = getValue("last_modified"),
            checksumSha256 = getValue("checksum_sha256"),
            authorizationConfirmed = getValue("authorization_confirmed") == "1",
            lastOpenedAt = get("last_opened_at")?.toLongOrNull(),
            playbackPositionMs = getValue("playback_position_ms").toLong(),
            createdAt = getValue("created_at").toLong(),
            updatedAt = getValue("updated_at").toLong()
        )
    }.getOrNull()

    private fun sanitizeDisplayTitle(value: String): String {
        val trimmed = value.trim()
        val isSourceUrl = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("www.", ignoreCase = true) ||
            trimmed.contains("://")
        if (isSourceUrl) return DEFAULT_VIDEO_TITLE

        val sanitized = trimmed
            .replace(DISALLOWED_TITLE_CHARACTERS, " ")
            .replace(EXCESS_WHITESPACE, " ")
            .trim()
            .take(MAX_TITLE_LENGTH)
        return sanitized.ifBlank { DEFAULT_VIDEO_TITLE }
    }

    private fun isSafeWebUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        (uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)

    private companion object {
        const val TABLE = "videos"
        const val DEFAULT_VIDEO_TITLE = "วิดีโอออนไลน์"
        const val MAX_TITLE_LENGTH = 512
        val DISALLOWED_TITLE_CHARACTERS = Regex("[\\p{Cc}/\\\\:*?\"<>|]")
        val EXCESS_WHITESPACE = Regex("\\s+")
        const val MAX_MIME_LENGTH = 128
        const val MAX_HEADER_LENGTH = 1024
        const val MAX_ERROR_LENGTH = 512
        const val CONTAINER_PREFIX_BYTES = 376
        const val VIDEO_RETENTION_MILLIS = 7L * 24L * 60L * 60L * 1000L
        val SHA256_PATTERN = Regex("^[a-fA-F0-9]{64}$")
    }
}
