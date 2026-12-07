package com.rain.browser.downloads

import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File

/**
 * Executes one already-confirmed HLS queue task without owning an Android Service or FGS.
 * The UIDT JobService supplies cancellation and notification callbacks.
 */
class HlsDownloadEngine(
    private val repository: VideoRepository,
    private val managedDirectory: File
) {
    data class Progress(
        val record: VideoRecord,
        val bytes: Long,
        val completedSegments: Int,
        val totalSegments: Int,
        val liveCapture: Boolean
    )

    fun validateRecoveredPackage(recordId: String): VideoRecord? {
        val current = repository.get(recordId) ?: return null
        if (current.mimeType != HLS_MEDIA_MIME_TYPE || current.status != VideoStatus.VERIFYING) {
            return null
        }
        val packageDirectory = File(managedDirectory, "rain-hls-$recordId")
        if (!packageDirectory.isDirectory ||
            runCatching { HlsPackageValidator.validate(packageDirectory) }.isFailure
        ) return null
        return repository.markPackagePendingPlaybackValidation(recordId, packageDirectory)
    }

    internal fun execute(
        recordId: String,
        sourceUrl: String,
        requestedSelection: HlsStreamSelection?,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: HlsDownloadCancellation,
        onProgress: (Progress) -> Unit,
        onStateChanged: (VideoRecord) -> Unit
    ): VideoRecord? {
        val initial = repository.get(recordId) ?: return null
        if (initial.mimeType != HLS_MEDIA_MIME_TYPE ||
            initial.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) return initial

        val packageDirectory = File(managedDirectory, "rain-hls-$recordId")
        if (initial.status == VideoStatus.VERIFYING && packageDirectory.isDirectory) {
            val recovered = runCatching { HlsPackageValidator.validate(packageDirectory) }
            if (recovered.isSuccess) {
                val pending = repository.markPackagePendingPlaybackValidation(recordId, packageDirectory)
                if (pending?.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                    onStateChanged(pending)
                    return pending
                }
            }
        }

        val record = repository.startHlsTransfer(recordId) ?: return repository.get(recordId)
        try {
            cancellation.throwIfCancelled()
            onProgress(Progress(record, record.bytesDownloaded, 0, 0, false))
            val packageDownloader = HlsPackageDownloader(managedDirectory)
            val requestHeadersFor: (String) -> Map<String, String> = { targetUrl ->
                requestContext?.headersFor(targetUrl).orEmpty()
            }
            if (requestedSelection != null) {
                packageDownloader.persistSelection(recordId, requestedSelection)
            }
            val selectedStreams = requestedSelection ?: packageDownloader.loadPersistedSelection(recordId)
            val persistedLiveCapture = packageDownloader.hasPersistedLiveCapture(recordId)
            val live = persistedLiveCapture || isLiveSource(
                sourceUrl, cancellation, selectedStreams, requestHeadersFor
            ).also { detectedLive ->
                if (detectedLive) packageDownloader.markLiveCaptureIntent(recordId)
            }

            val result = if (live) {
                onProgress(Progress(record, record.bytesDownloaded, 0, 0, true))
                packageDownloader.captureLive(
                    recordId, sourceUrl, cancellation,
                    selection = selectedStreams, requestHeadersFor = requestHeadersFor
                ) { progress ->
                    cancellation.throwIfCancelled()
                    repository.updateHlsProgress(recordId, progress.bytesDownloaded)
                    onProgress(
                        Progress(record, progress.bytesDownloaded, progress.completedSegments,
                            progress.totalSegments, true)
                    )
                }
            } else {
                packageDownloader.downloadVod(
                    recordId, sourceUrl, cancellation,
                    selection = selectedStreams, requestHeadersFor = requestHeadersFor
                ) { progress ->
                    cancellation.throwIfCancelled()
                    repository.updateHlsProgress(recordId, progress.bytesDownloaded)
                    onProgress(
                        Progress(record, progress.bytesDownloaded, progress.completedSegments,
                            progress.totalSegments, false)
                    )
                }
            }

            cancellation.throwIfCancelled()
            repository.markVerifying(recordId)
            onProgress(Progress(record, result.sizeBytes, result.totalSegments, result.totalSegments, false))
            val pending = repository.markPackagePendingPlaybackValidation(recordId, result.directory)
                ?: throw IllegalStateException("Unable to save the structurally validated HLS package.")
            check(pending.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                pending.lastError.ifBlank { "HLS package validation failed." }
            }
            val legacyFile = File(managedDirectory, "rain-video-$recordId.mp4")
            if (legacyFile.exists() && ManagedVideoPathPolicy.isManagedFile(managedDirectory, legacyFile)) {
                check(legacyFile.delete()) { "Unable to remove the replaced legacy HLS MP4 file." }
            }
            onStateChanged(pending)
            return pending
        } catch (error: Exception) {
            when {
                cancellation.isTimeoutRequested() || error is HlsServiceTimeoutException -> {
                    Thread.interrupted()
                    repository.markFailed(
                        recordId,
                        "Transfer interrupted by Android. Verified HLS segment checkpoints were retained."
                    )
                }
                cancellation.isCancelled() -> repository.markHlsCanceled(recordId)
                error is AuthorizationRequiredException ||
                    error.message.orEmpty().contains("401") ||
                    error.message.orEmpty().contains("403") ->
                    repository.markHlsNeedsAuthorization(recordId)
                isInsufficientVideoStorage(error) ->
                    repository.markPausedForStorage(recordId, safeError(error))
                repository.get(recordId)?.status != VideoStatus.FAILED_CORRUPTED ->
                    repository.markFailed(recordId, safeError(error))
            }
            repository.get(recordId)?.let(onStateChanged)
            throw error
        }
    }

    private fun isLiveSource(
        sourceUrl: String,
        cancellation: HlsDownloadCancellation,
        selection: HlsStreamSelection?,
        requestHeadersFor: (String) -> Map<String, String>
    ): Boolean {
        cancellation.throwIfCancelled()
        val fetched = retryHlsNetworkOperation(cancellation) {
            HlsPlaylistFetcher.fetch(sourceUrl, requestHeadersFor = requestHeadersFor)
        }
        val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content, allowLive = true)
        val mediaUrls = when (parsed) {
            is HlsParsedPlaylist.Media -> return !parsed.endList
            is HlsParsedPlaylist.Master -> {
                val requested = selection
                    ?: throw IllegalArgumentException("Select a video quality and supported tracks before downloading.")
                val selected = resolveHlsStreamSelection(parsed, requested)
                listOfNotNull(selected.variant.url, selected.audio?.url, selected.subtitles?.url).distinct()
            }
        }
        require(mediaUrls.isNotEmpty()) { "Selected HLS variant has no downloadable media streams." }
        var hasLiveStream = false
        mediaUrls.forEach { mediaUrl ->
            cancellation.throwIfCancelled()
            val child = retryHlsNetworkOperation(cancellation) {
                HlsPlaylistFetcher.fetch(mediaUrl, requestHeadersFor = requestHeadersFor)
            }
            val media = HlsPlaylistParser.parse(child.finalUrl, child.content, allowLive = true)
            require(media is HlsParsedPlaylist.Media) { "Nested HLS master playlists are not supported." }
            if (!media.endList) hasLiveStream = true
        }
        return hasLiveStream
    }

    private fun safeError(error: Throwable): String {
        val message = error.message ?: error.javaClass.simpleName
        return if (message.contains("401") || message.contains("403")) {
            "แหล่งวิดีโอนี้จำกัดการเก็บออฟไลน์ RAIN ไม่สามารถข้ามข้อจำกัดได้"
        } else {
            VideoDownloadErrorSanitizer.sanitize(message, 512)
        }
    }
}
