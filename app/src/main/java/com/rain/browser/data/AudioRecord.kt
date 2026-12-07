package com.rain.browser.data

enum class AudioStatus {
    QUEUED,
    DOWNLOADING,
    VERIFYING,
    PENDING_PLAYER_VALIDATION,
    READY,
    PAUSED,
    PAUSED_STORAGE,
    NEEDS_AUTHORIZATION,
    SOURCE_EXPIRED,
    FAILED,
    FAILED_CORRUPTED,
    CANCELED,
    MISSING
}

data class AudioRecord(
    val id: String,
    val sourceReference: String,
    val title: String,
    val mimeType: String,
    val container: String,
    val codec: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val bytesDownloaded: Long,
    val filePath: String,
    val status: AudioStatus,
    val downloadedAt: Long,
    val expiresAt: Long?,
    val isLiked: Boolean,
    val lastError: String,
    val etag: String,
    val lastModified: String,
    val checksumSha256: String,
    val authorizationConfirmed: Boolean,
    val playbackPositionMs: Long,
    val createdAt: Long,
    val updatedAt: Long
)
