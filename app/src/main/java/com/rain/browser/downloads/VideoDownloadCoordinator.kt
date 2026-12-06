package com.rain.browser.downloads

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.database.Cursor
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File
import java.net.InetAddress
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns RAIN-managed Direct Video transfers and legacy DownloadManager reconciliation.
 *
 * New transfers use an ephemeral, origin-scoped request context only after explicit
 * user confirmation. The browser's generic file/APK download path remains unchanged.
 */
class VideoDownloadCoordinator(
    context: Context,
    private val repository: VideoRepository,
    private val managedDirectory: File,
    private val allowLoopbackForTests: Boolean = false
) {
    private val appContext = context.applicationContext
    private val downloadManager: DownloadManager =
        appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val directExecutor = DIRECT_EXECUTOR
    private val directEngine = DirectVideoTransferEngine(allowLoopbackForTests)
    private val directJobs = ACTIVE_DIRECT_JOBS

    private class DirectJob(val cancellation: MediaRequestCancellation) {
        val pauseRequested = AtomicBoolean(false)
        @Volatile var snapshot = TransferSnapshot(VideoStatus.QUEUED, 0L, -1L)
    }

    data class TransferSnapshot(
        val status: VideoStatus,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val reason: String = ""
    )

    /**
     * Starts the new OkHttp Direct Video path. The raw source URL and request context
     * remain in memory only; the repository record contains a redacted source reference.
     */
    internal fun enqueueDirect(
        record: VideoRecord,
        sourceUrl: String,
        userAgent: String = "",
        requestContext: AuthorizedMediaRequestContext? = null
    ) {
        require(record.status == VideoStatus.QUEUED) { "Only queued video records can be started." }
        require(record.authorizationConfirmed) { "User authorization confirmation is required before downloading media." }
        require(sourceUrl.isNotBlank()) { "A confirmed direct video source is required." }
        require(record.url == repository.redactedSourceReference(sourceUrl)) {
            "Persisted source reference does not match the confirmed media URL."
        }
        require(requestContext == null ||
            requestContext.candidateFingerprint.isNotBlank() &&
            requestContext.tabId.isNotBlank()
        ) { "Authorized media context is invalid." }

        val job = DirectJob(MediaRequestCancellation())
        check(directJobs.putIfAbsent(record.id, job) == null) {
            "A Direct Video transfer is already active for this record."
        }
        var destination: File? = null
        var stagingFile: File? = null

        try {
            val metadata = try {
                directEngine.probe(
                    sourceUrl = sourceUrl,
                    userAgent = userAgent,
                    requestContext = requestContext,
                    cancellation = job.cancellation
                ).also { job.cancellation.throwIfCancelled() }
            } catch (error: Exception) {
                when {
                    job.cancellation.isCancelled -> {
                        repository.markCanceled(record.id)
                        job.snapshot = TransferSnapshot(VideoStatus.CANCELED, 0L, -1L)
                    }
                    error is AuthorizationRequiredException -> {
                        repository.markNeedsAuthorization(record.id)
                        job.snapshot = TransferSnapshot(VideoStatus.NEEDS_AUTHORIZATION, 0L, -1L, "ต้องยืนยันสิทธิ์การเข้าถึงแหล่งวิดีโออีกครั้ง")
                    }
                    error is SourceExpiredException -> {
                        repository.markSourceExpired(record.id)
                        job.snapshot = TransferSnapshot(VideoStatus.SOURCE_EXPIRED, 0L, -1L, "ลิงก์วิดีโอหมดอายุ กรุณาตรวจจับแหล่งสื่อใหม่")
                    }
                    error is RedirectRejectedException -> {
                        repository.markRedirectRejected(record.id)
                        job.snapshot = TransferSnapshot(VideoStatus.REDIRECT_REJECTED, 0L, -1L, "ปฏิเสธการเปลี่ยนเส้นทางที่ไม่ปลอดภัย")
                    }
                    else -> {
                        repository.markFailed(record.id, safeError(error))
                        job.snapshot = TransferSnapshot(VideoStatus.FAILED, 0L, -1L, safeError(error))
                    }
                }
                throw error
            }

            val mime = metadata.mimeType
            val extension = VideoContainerValidator.extensionForMime(mime)
                ?: throw IllegalArgumentException("The validated video MIME type has no supported file extension.")
            if (!managedDirectory.exists() && !managedDirectory.mkdirs()) {
                throw IllegalStateException("Unable to create RAIN video storage.")
            }
            check(managedDirectory.isDirectory) { "RAIN video storage is not a directory." }
            val expectedDirectory = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                ?.let { File(it, "RAIN").canonicalFile }
                ?: throw IllegalStateException("RAIN video storage is unavailable.")
            if (!allowLoopbackForTests && managedDirectory.canonicalFile != expectedDirectory) {
                throw IllegalStateException("Video storage does not match RAIN-managed Movies storage.")
            }

            val targetFile = File(managedDirectory, "rain-video-\${record.id}.$extension")
            destination = targetFile
            val targetStaging = ManagedVideoFileReplacement.stagingFile(targetFile)
            stagingFile = targetStaging
            check(ManagedVideoPathPolicy.isManagedFile(managedDirectory, targetFile) &&
                ManagedVideoPathPolicy.isManagedFile(managedDirectory, targetStaging)
            ) { "Video destination is outside RAIN-managed storage." }
            check(ManagedVideoFileReplacement.restoreBackupIfNeeded(targetFile, managedDirectory)) {
                throw IllegalStateException("Unable to recover the previous managed video file.")
            }

            val canResume = record.bytesDownloaded > 0L &&
                record.filePath.isNotBlank() &&
                runCatching { File(record.filePath).canonicalFile == targetFile.canonicalFile }.getOrDefault(false) &&
                targetStaging.isFile &&
                targetStaging.length() == record.bytesDownloaded &&
                (record.sizeBytes <= 0L || metadata.contentLength <= 0L ||
                    record.sizeBytes == metadata.contentLength) &&
                (record.etag.isNotBlank() || record.lastModified.isNotBlank())
            if (!canResume) {
                check(ManagedVideoFileReplacement.deleteStagingFile(targetFile, managedDirectory)) {
                    throw IllegalStateException("Unable to remove an incomplete temporary video file.")
                }
            }
            val resumeOffset = if (canResume) record.bytesDownloaded else 0L
            val requiredStorageBytes = if (metadata.contentLength >= 0L) {
                if (metadata.contentLength > Long.MAX_VALUE - STORAGE_SAFETY_MARGIN_BYTES) {
                    Long.MAX_VALUE
                } else metadata.contentLength + STORAGE_SAFETY_MARGIN_BYTES
            } else UNKNOWN_SIZE_MINIMUM_FREE_BYTES
            if (managedDirectory.usableSpace < requiredStorageBytes) {
                repository.markPausedForStorage(
                    record.id,
                    "พื้นที่จัดเก็บไม่เพียงพอ กรุณาเพิ่มพื้นที่ว่างแล้วลองอีกครั้ง"
                )
                job.snapshot = TransferSnapshot(VideoStatus.PAUSED_STORAGE, 0L, metadata.contentLength)
                throw IllegalStateException("พื้นที่จัดเก็บไม่เพียงพอ")
            }
            if (record.filePath.isNotBlank() &&
                runCatching { File(record.filePath).canonicalFile != targetFile.canonicalFile }.getOrDefault(true)
            ) {
                runCatching {
                    ManagedVideoFileReplacement.deleteStagingFile(File(record.filePath), managedDirectory)
                }
            }
            job.cancellation.throwIfCancelled()
            if (repository.startDirectTransfer(
                    id = record.id,
                    destination = targetFile,
                    totalBytes = metadata.contentLength,
                    resumeOffset = resumeOffset,
                    etag = if (canResume) record.etag else metadata.etag,
                    lastModified = if (canResume) record.lastModified else metadata.lastModified,
                    mimeType = mime
                ) == null
            ) throw IllegalStateException("Unable to persist the Direct Video transfer state.")

            job.snapshot = TransferSnapshot(VideoStatus.DOWNLOADING, resumeOffset, metadata.contentLength)
            directExecutor.execute {
                try {
                    fun transfer(offset: Long): DirectVideoTransferEngine.Result =
                        directEngine.transfer(
                            sourceUrl = sourceUrl,
                            stagingFile = targetStaging,
                            managedDirectory = managedDirectory,
                            expectedMimeType = mime,
                            userAgent = userAgent,
                            requestContext = requestContext,
                            resumeOffset = offset,
                            previousEtag = if (offset > 0L) record.etag else "",
                            previousLastModified = if (offset > 0L) record.lastModified else "",
                            cancellation = job.cancellation
                        ) { bytes, total, etag, lastModified ->
                            job.cancellation.throwIfCancelled()
                            if (managedDirectory.usableSpace < LOW_STORAGE_RESERVE_BYTES) {
                                throw DirectTransferStorageException()
                            }
                            repository.updateDirectProgress(
                                id = record.id,
                                bytesDownloaded = bytes,
                                totalBytes = total,
                                etag = etag,
                                lastModified = lastModified
                            )
                            job.snapshot = TransferSnapshot(VideoStatus.DOWNLOADING, bytes, total)
                        }

                    val result = try {
                        transfer(resumeOffset)
                    } catch (_: ResumeRejectedException) {
                        if (resumeOffset <= 0L) throw ResumeRejectedException()
                        check(ManagedVideoFileReplacement.deleteStagingFile(targetFile, managedDirectory)) {
                            throw IllegalStateException("Unable to safely restart the video transfer.")
                        }
                        transfer(0L)
                    }

                    repository.updateDirectProgress(
                        id = record.id,
                        bytesDownloaded = result.bytesWritten,
                        totalBytes = result.totalBytes,
                        etag = result.etag,
                        lastModified = result.lastModified
                    )
                    check(repository.markVerifying(record.id) != null) {
                        "Unable to enter video verification state."
                    }
                    val durationMs = if (allowLoopbackForTests) 0L else
                        VideoMediaInspector.inspect(targetStaging).durationMs
                    val checksum = VideoChecksum.sha256(targetStaging)
                    val pending = synchronized(job) {
                        // Cancellation must win before the atomic promotion boundary.
                        job.cancellation.throwIfCancelled()
                        ManagedVideoFileReplacement.promote(targetStaging, targetFile, managedDirectory)
                        repository.markFilePendingPlaybackValidation(
                            id = record.id,
                            file = targetFile,
                            mimeType = result.mimeType,
                            checksumSha256 = checksum,
                            durationMs = durationMs
                        ) ?: throw IllegalStateException("Unable to persist the validated video file.")
                    }
                    job.snapshot = TransferSnapshot(
                        pending.status,
                        result.bytesWritten,
                        result.totalBytes,
                        "Waiting for the shared RAIN Player to validate playback."
                    )
                } catch (_: AuthorizationRequiredException) {
                    repository.markNeedsAuthorization(record.id)
                    job.snapshot = TransferSnapshot(
                        VideoStatus.NEEDS_AUTHORIZATION,
                        repository.get(record.id)?.bytesDownloaded ?: 0L,
                        repository.get(record.id)?.sizeBytes ?: -1L,
                        "ต้องยืนยันสิทธิ์การเข้าถึงแหล่งวิดีโออีกครั้ง"
                    )
                } catch (_: SourceExpiredException) {
                    repository.markSourceExpired(record.id)
                    job.snapshot = TransferSnapshot(
                        VideoStatus.SOURCE_EXPIRED,
                        repository.get(record.id)?.bytesDownloaded ?: 0L,
                        repository.get(record.id)?.sizeBytes ?: -1L,
                        "ลิงก์วิดีโอหมดอายุ กรุณาตรวจจับแหล่งสื่อใหม่"
                    )
                } catch (_: RedirectRejectedException) {
                    repository.markRedirectRejected(record.id)
                    job.snapshot = TransferSnapshot(
                        VideoStatus.REDIRECT_REJECTED,
                        repository.get(record.id)?.bytesDownloaded ?: 0L,
                        repository.get(record.id)?.sizeBytes ?: -1L,
                        "ปฏิเสธการเปลี่ยนเส้นทางที่ไม่ปลอดภัย"
                    )
                } catch (_: DirectTransferStorageException) {
                    repository.markPausedForStorage(
                        record.id,
                        "พื้นที่จัดเก็บเหลือน้อย ระบบหยุดการเก็บวิดีโอเพื่อป้องกันไฟล์เสียหาย"
                    )
                    job.snapshot = TransferSnapshot(
                        VideoStatus.PAUSED_STORAGE,
                        repository.get(record.id)?.bytesDownloaded ?: 0L,
                        repository.get(record.id)?.sizeBytes ?: -1L
                    )
                } catch (error: java.io.InterruptedIOException) {
                    if (job.cancellation.isCancelled && job.pauseRequested.get()) {
                        repository.markDirectPaused(record.id)
                        job.snapshot = TransferSnapshot(
                            VideoStatus.PAUSED,
                            repository.get(record.id)?.bytesDownloaded ?: 0L,
                            repository.get(record.id)?.sizeBytes ?: -1L
                        )
                    } else if (job.cancellation.isCancelled) {
                        repository.markCanceled(record.id)
                        ManagedVideoFileReplacement.deleteStagingFile(targetFile, managedDirectory)
                        job.snapshot = TransferSnapshot(VideoStatus.CANCELED, 0L, -1L)
                    } else {
                        repository.markFailed(record.id, safeError(error))
                        job.snapshot = TransferSnapshot(
                            VideoStatus.FAILED,
                            repository.get(record.id)?.bytesDownloaded ?: 0L,
                            repository.get(record.id)?.sizeBytes ?: -1L,
                            safeError(error)
                        )
                    }
                } catch (error: Exception) {
                    if (job.cancellation.isCancelled && job.pauseRequested.get()) {
                        repository.markDirectPaused(record.id)
                        job.snapshot = TransferSnapshot(
                            VideoStatus.PAUSED,
                            repository.get(record.id)?.bytesDownloaded ?: 0L,
                            repository.get(record.id)?.sizeBytes ?: -1L
                        )
                    } else if (job.cancellation.isCancelled) {
                        repository.markCanceled(record.id)
                        ManagedVideoFileReplacement.deleteStagingFile(targetFile, managedDirectory)
                        job.snapshot = TransferSnapshot(VideoStatus.CANCELED, 0L, -1L)
                    } else {
                        repository.markFailed(record.id, safeError(error))
                        job.snapshot = TransferSnapshot(
                            VideoStatus.FAILED,
                            repository.get(record.id)?.bytesDownloaded ?: 0L,
                            repository.get(record.id)?.sizeBytes ?: -1L,
                            safeError(error)
                        )
                    }
                } finally {
                    directJobs.remove(record.id, job)
                }
            }
        } catch (error: Exception) {
            directJobs.remove(record.id, job)
            if (job.cancellation.isCancelled) {
                repository.markCanceled(record.id)
                destination?.let { ManagedVideoFileReplacement.deleteStagingFile(it, managedDirectory) }
                job.snapshot = TransferSnapshot(VideoStatus.CANCELED, 0L, -1L)
            } else {
                val latest = repository.get(record.id)
                if (latest != null && latest.status in ACTIVE_STATUSES) {
                    repository.markFailed(record.id, safeError(error))
                    destination?.let { ManagedVideoFileReplacement.deleteStagingFile(it, managedDirectory) }
                }
            }
            throw error
        }
    }

    private class DirectTransferStorageException : java.io.IOException(
        "Insufficient storage for Direct Video transfer."
    )

    @Synchronized
    fun enqueue(record: VideoRecord, userAgent: String = ""): Long {
        require(record.status == VideoStatus.QUEUED) { "Only queued video records can be started." }
        require(record.authorizationConfirmed) { "User authorization confirmation is required before downloading media." }
        val validatedSource = try {
            if (allowLoopbackForTests) null else VideoSourceValidator.validate(record.url)
        } catch (error: Exception) {
            repository.markFailed(record.id, safeError(error))
            throw error
        }
        val sourceAndMime = try {
            validateSource(validatedSource?.finalUrl ?: record.url) to
                (validatedSource?.mimeType ?: normalizeVideoMime(record.mimeType))
        } catch (error: Exception) {
            repository.markFailed(record.id, safeError(error))
            throw error
        }
        val source = sourceAndMime.first
        val mime = sourceAndMime.second
        val preflightSize = validatedSource?.contentLength ?: -1L
        val extension = VideoContainerValidator.extensionForMime(mime)
            ?: throw IllegalArgumentException("The validated video MIME type has no supported file extension.")
        val fileName = "rain-video-${record.id}.$extension"

        if (!managedDirectory.exists() && !managedDirectory.mkdirs()) {
            repository.markFailed(record.id, "Unable to create RAIN video storage.")
            throw IllegalStateException("Unable to create RAIN video storage.")
        }
        check(managedDirectory.isDirectory) { "RAIN video storage is not a directory." }
        val requiredStorageBytes = if (preflightSize >= 0L) {
            if (preflightSize > Long.MAX_VALUE - STORAGE_SAFETY_MARGIN_BYTES) {
                Long.MAX_VALUE
            } else {
                preflightSize + STORAGE_SAFETY_MARGIN_BYTES
            }
        } else {
            UNKNOWN_SIZE_MINIMUM_FREE_BYTES
        }
        if (managedDirectory.usableSpace < requiredStorageBytes) {
            val message = if (preflightSize >= 0L) {
                "พื้นที่จัดเก็บไม่เพียงพอ ต้องมีพื้นที่ว่างมากกว่าขนาดวิดีโออย่างน้อย 100 MiB"
            } else {
                "พื้นที่จัดเก็บไม่เพียงพอ ต้องมีพื้นที่ว่างอย่างน้อย 500 MiB"
            }
            repository.markFailed(record.id, message)
            throw IllegalStateException(message)
        }

        val externalMoviesDirectory = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: run {
                repository.markFailed(record.id, "Android DownloadManager requires app-specific external Movies storage.")
                throw IllegalStateException("Android DownloadManager requires app-specific external Movies storage.")
            }
        val expectedManagedDirectory = File(externalMoviesDirectory, "RAIN").canonicalFile
        if (managedDirectory.canonicalFile != expectedManagedDirectory) {
            repository.markFailed(record.id, "Video storage does not match the Android DownloadManager destination.")
            throw IllegalStateException("Video storage does not match the Android DownloadManager destination.")
        }

        val destination = File(managedDirectory, fileName)
        val stagingFile = ManagedVideoFileReplacement.stagingFile(destination)
        check(ManagedVideoPathPolicy.isManagedFile(managedDirectory, destination) &&
            ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingFile)
        ) {
            "Video destination is outside RAIN-managed storage."
        }
        check(ManagedVideoFileReplacement.restoreBackupIfNeeded(destination, managedDirectory)) {
            "Unable to recover the previous managed video file."
        }
        check(ManagedVideoFileReplacement.deleteStagingFile(destination, managedDirectory)) {
            "Unable to remove an incomplete temporary video file."
        }
        if (repository.setDestination(record.id, destination) == null) {
            repository.markFailed(record.id, "Unable to persist the video destination.")
            throw IllegalStateException("Unable to persist the video destination.")
        }

        val request = DownloadManager.Request(Uri.parse(source.toString())).apply {
            setTitle(record.title.take(120))
            setDescription("RAIN offline video")
            setMimeType(mime)
            // DownloadManager shows transfer progress; RAIN posts the single completion/failure notification.
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            setAllowedOverRoaming(false)
            setAllowedOverMetered(true)
            setDestinationInExternalFilesDir(
                appContext,
                Environment.DIRECTORY_MOVIES,
                "RAIN/${stagingFile.name}"
            )
            if (userAgent.isNotBlank() && userAgent.length <= MAX_USER_AGENT_LENGTH &&
                userAgent.none { it == '\r' || it == '\n' }
            ) {
                addRequestHeader("User-Agent", userAgent)
            }
            validatedSource?.etag?.takeIf {
                it.isNotBlank() && it.length <= MAX_VALIDATOR_HEADER_LENGTH &&
                    it.none { character -> character == '\r' || character == '\n' }
            }?.let { addRequestHeader("If-Match", it) }
            if (validatedSource?.etag.isNullOrBlank()) {
                validatedSource?.lastModified?.takeIf {
                    it.isNotBlank() && it.length <= MAX_VALIDATOR_HEADER_LENGTH &&
                        it.none { character -> character == '\r' || character == '\n' }
                }?.let { addRequestHeader("If-Unmodified-Since", it) }
            }
        }

        val requestId = try {
            downloadManager.enqueue(request)
        } catch (error: Exception) {
            repository.markFailed(record.id, safeError(error))
            throw IllegalStateException("Unable to enqueue video transfer.", error)
        }

        val persisted = repository.updateTransfer(
            id = record.id,
            downloadId = requestId,
            bytesDownloaded = 0L,
            totalBytes = validatedSource?.contentLength ?: -1L,
            etag = validatedSource?.etag.orEmpty(),
            lastModified = validatedSource?.lastModified.orEmpty(),
            mimeType = mime
        )
        if (persisted == null) {
            downloadManager.remove(requestId)
            repository.markFailed(record.id, "Unable to persist the system download request.")
            throw IllegalStateException("Unable to persist the system download request.")
        }
        return requestId
    }

    @Synchronized
    fun refresh(recordId: String): TransferSnapshot? {
        val record = repository.get(recordId) ?: return null
        directJobs[recordId]?.let { return it.snapshot }
        val requestId = record.downloadId ?: run {
            if (record.status in ACTIVE_STATUSES) {
                repository.markNeedsAuthorization(recordId)
            }
            return null
        }
        val snapshot = query(requestId) ?: run {
            if (record.status in ACTIVE_STATUSES) {
                val staleFile = record.filePath.takeIf { it.isNotBlank() }?.let(::File)
                if (staleFile != null) {
                    runCatching {
                        ManagedVideoFileReplacement.deleteStagingFile(staleFile, managedDirectory)
                    }
                }
                repository.markFailed(recordId, "Android DownloadManager no longer has this request.")
            }
            return null
        }

        when (snapshot.status) {
            DownloadManager.STATUS_PENDING,
            DownloadManager.STATUS_RUNNING,
            DownloadManager.STATUS_PAUSED -> {
                val downloadedBytes = snapshot.bytesDownloaded.coerceAtLeast(0L)
                val reportedTotal = snapshot.totalBytes
                if (managedDirectory.usableSpace < LOW_STORAGE_RESERVE_BYTES) {
                    val message = "พื้นที่จัดเก็บเหลือน้อย ระบบหยุดเก็บวิดีโอเพื่อป้องกันไฟล์เสียหาย กรุณาเพิ่มพื้นที่ว่างแล้วลองอีกครั้ง"
                    downloadManager.remove(requestId)
                    deleteManagedPartial(record.filePath)
                    repository.markPausedForStorage(recordId, message)
                    return TransferSnapshot(
                        VideoStatus.PAUSED_STORAGE,
                        downloadedBytes,
                        reportedTotal,
                        message
                    )
                }
                repository.updateTransfer(
                    id = recordId,
                    downloadId = requestId,
                    bytesDownloaded = snapshot.bytesDownloaded.coerceAtLeast(0L),
                    totalBytes = snapshot.totalBytes,
                    now = System.currentTimeMillis()
                )
                val waitingForNetwork = snapshot.status == DownloadManager.STATUS_PAUSED &&
                    snapshot.reason in setOf(
                        DownloadManager.PAUSED_WAITING_FOR_NETWORK,
                        DownloadManager.PAUSED_QUEUED_FOR_WIFI
                    )
                return TransferSnapshot(
                    VideoStatus.DOWNLOADING,
                    snapshot.bytesDownloaded,
                    snapshot.totalBytes,
                    if (waitingForNetwork) WAITING_FOR_NETWORK
                    else "Android DownloadManager paused or running (reason: ${snapshot.reason})."
                )
            }

            DownloadManager.STATUS_FAILED -> {
                val insufficientSpace = snapshot.reason == DownloadManager.ERROR_INSUFFICIENT_SPACE
                val failureMessage = if (insufficientSpace) {
                    "พื้นที่จัดเก็บไม่เพียงพอ กรุณาเพิ่มพื้นที่ว่างแล้วลองเก็บวิดีโออีกครั้ง"
                } else {
                    "เก็บวิดีโอไม่สำเร็จ (รหัสข้อผิดพลาด: ${snapshot.reason})"
                }
                if (insufficientSpace) {
                    downloadManager.remove(requestId)
                    deleteManagedPartial(record.filePath)
                }
                if (insufficientSpace) {
                    repository.markPausedForStorage(recordId, failureMessage)
                } else {
                    repository.markFailed(recordId, failureMessage)
                }
                return TransferSnapshot(
                    if (insufficientSpace) VideoStatus.PAUSED_STORAGE else VideoStatus.FAILED,
                    snapshot.bytesDownloaded,
                    snapshot.totalBytes,
                    failureMessage
                )
            }

            DownloadManager.STATUS_SUCCESSFUL -> {
                repository.updateTransfer(
                    id = recordId,
                    downloadId = requestId,
                    bytesDownloaded = snapshot.bytesDownloaded.coerceAtLeast(0L),
                    totalBytes = snapshot.totalBytes,
                    now = System.currentTimeMillis()
                )
                repository.markVerifying(recordId)
                val finalFile = File(record.filePath)
                val stagingFile = ManagedVideoFileReplacement.stagingFile(finalFile)
                val durationMs = if (allowLoopbackForTests) {
                    0L
                } else {
                    runCatching { VideoMediaInspector.inspect(stagingFile).durationMs }
                        .getOrElse { error ->
                            val corrupted = repository.markCorrupted(
                                recordId,
                                finalFile,
                                safeError(error)
                            )
                            ManagedVideoFileReplacement.deleteStagingFile(finalFile, managedDirectory)
                            return TransferSnapshot(
                                VideoStatus.FAILED_CORRUPTED,
                                snapshot.bytesDownloaded,
                                snapshot.totalBytes,
                                corrupted?.lastError ?: "Video decoder verification failed."
                            )
                        }
                }
                val checksum = runCatching { VideoChecksum.sha256(stagingFile) }.getOrElse { error ->
                    val corrupted = repository.markCorrupted(
                        recordId,
                        finalFile,
                        "Unable to calculate video SHA-256: ${safeError(error)}"
                    )
                    ManagedVideoFileReplacement.deleteStagingFile(finalFile, managedDirectory)
                    return TransferSnapshot(
                        VideoStatus.FAILED_CORRUPTED,
                        snapshot.bytesDownloaded,
                        snapshot.totalBytes,
                        corrupted?.lastError ?: "Unable to calculate video SHA-256."
                    )
                }
                try {
                    ManagedVideoFileReplacement.promote(stagingFile, finalFile, managedDirectory)
                } catch (error: Exception) {
                    repository.markFailed(recordId, safeError(error))
                    ManagedVideoFileReplacement.deleteStagingFile(finalFile, managedDirectory)
                    return TransferSnapshot(
                        VideoStatus.FAILED,
                        snapshot.bytesDownloaded,
                        snapshot.totalBytes,
                        safeError(error)
                    )
                }
                val pending = repository.markFilePendingPlaybackValidation(
                    id = recordId,
                    file = finalFile,
                    mimeType = record.mimeType,
                    checksumSha256 = checksum,
                    durationMs = durationMs
                )
                if (pending == null) {
                    val corrupted = repository.markCorrupted(
                        recordId,
                        finalFile,
                        "Unable to persist the pending player-validation record."
                    )
                    if (corrupted == null) {
                        repository.markFailed(recordId, "Unable to persist the pending player-validation record.")
                    }
                    return TransferSnapshot(
                        corrupted?.status ?: VideoStatus.FAILED,
                        snapshot.bytesDownloaded,
                        snapshot.totalBytes,
                        corrupted?.lastError ?: "Unable to persist the pending player-validation record."
                    )
                }
                if (pending.status != VideoStatus.PENDING_PLAYER_VALIDATION) {
                    return TransferSnapshot(
                        VideoStatus.FAILED_CORRUPTED,
                        snapshot.bytesDownloaded,
                        snapshot.totalBytes,
                        pending.lastError.ifBlank { "Video container validation failed." }
                    )
                }
                return TransferSnapshot(
                    VideoStatus.PENDING_PLAYER_VALIDATION,
                    snapshot.bytesDownloaded,
                    snapshot.totalBytes,
                    "Waiting for the shared RAIN Player to validate playback."
                )
            }

            else -> return TransferSnapshot(
                record.status,
                snapshot.bytesDownloaded,
                snapshot.totalBytes,
                "Unknown DownloadManager status."
            )
        }
    }

    @Synchronized
    fun pause(recordId: String): Boolean {
        val job = directJobs[recordId] ?: return false
        synchronized(job) {
            val record = repository.get(recordId) ?: return false
            if (record.status != VideoStatus.DOWNLOADING) return false
            if (!job.pauseRequested.compareAndSet(false, true)) return false
            job.cancellation.cancel()
        }
        return true
    }

    @Synchronized
    fun cancel(recordId: String): Boolean {
        val record = repository.get(recordId) ?: return false
        if (record.status !in ACTIVE_STATUSES) return false
        directJobs[recordId]?.let { job ->
            synchronized(job) {
                val latest = repository.get(recordId) ?: return false
                if (latest.status !in ACTIVE_STATUSES) return false
                job.cancellation.cancel()
            }
            return true
        }
        val requestId = record.downloadId
        if (requestId != null && downloadManager.remove(requestId) == 0) {
            val stillPresent = query(requestId) != null
            if (stillPresent) return false
        }
        return repository.markCanceled(recordId) != null
    }

    @Synchronized
    fun retry(recordId: String, userAgent: String = ""): Long {
        val record = repository.get(recordId) ?: throw IllegalArgumentException("Video record not found.")
        require(record.status in setOf(VideoStatus.FAILED, VideoStatus.FAILED_CORRUPTED, VideoStatus.CANCELED, VideoStatus.MISSING)) {
            "Only failed or canceled videos can be retried."
        }
        require(!(record.downloadId == null && record.url.contains("rain_source="))) {
            "Direct Video retry requires fresh source detection and renewed authorization."
        }
        if (record.filePath.isNotBlank()) {
            val finalFile = File(record.filePath)
            check(ManagedVideoFileReplacement.deleteStagingFile(finalFile, managedDirectory)) {
                "Unable to safely remove the previous temporary video file."
            }
        }
        val queued = repository.resetForRetry(recordId)
            ?: throw IllegalStateException("Unable to reset the video record for retry.")
        return enqueue(queued, userAgent)
    }

    /** Reconciles persisted records with Android's durable DownloadManager queue. */
    @Synchronized
    fun reconcileAll(): List<TransferSnapshot> {
        val initialRecords = repository.list()
        val results = mutableListOf<TransferSnapshot>()
        initialRecords.filter { it.status == VideoStatus.READY }.forEach { record ->
            val file = record.filePath.takeIf { it.isNotBlank() }?.let(::File)
            if (file == null || !file.isFile) {
                repository.markMissing(record.id, "ไม่พบไฟล์วิดีโอในพื้นที่จัดเก็บของ RAIN")
            } else if (!ManagedVideoPathPolicy.isManagedFile(managedDirectory, file)) {
                repository.markMissing(record.id, "ตำแหน่งไฟล์วิดีโอไม่อยู่ในพื้นที่จัดเก็บของ RAIN")
            }
        }

        val records = repository.list()
        val knownRequestIds = records.mapNotNull { it.downloadId }.toSet()
        records.filter { it.status in ACTIVE_STATUSES && it.mimeType != HLS_MEDIA_MIME_TYPE }.forEach { record ->
            val result = if (record.downloadId == null) {
                val activeJob = directJobs[record.id]
                if (activeJob != null) {
                    activeJob.snapshot
                } else {
                    repository.markNeedsAuthorization(record.id)
                    TransferSnapshot(
                        VideoStatus.NEEDS_AUTHORIZATION,
                        record.bytesDownloaded,
                        record.sizeBytes,
                        "ต้องยืนยันสิทธิ์การเข้าถึงแหล่งวิดีโออีกครั้ง"
                    )
                }
            } else {
                refresh(record.id) ?: TransferSnapshot(
                    VideoStatus.FAILED,
                    record.bytesDownloaded,
                    record.sizeBytes,
                    "Unable to reconcile system download."
                )
            }
            results += result
        }
        val unresolvedOrphanRequest = removeOrphanedManagedRequests(knownRequestIds)
        if (!unresolvedOrphanRequest) removeOrphanedManagedFiles()
        return results
    }

    private fun removeOrphanedManagedFiles() {
        val records = repository.list()
        val knownPaths = records
            .flatMap { record ->
                record.filePath.takeIf { it.isNotBlank() }?.let { path ->
                    val finalFile = File(path)
                    listOf(finalFile, ManagedVideoFileReplacement.stagingFile(finalFile),
                        ManagedVideoFileReplacement.backupFile(finalFile))
                }.orEmpty()
            }
            .mapNotNull { file -> runCatching { file.canonicalPath }.getOrNull() }
            .toMutableSet()
        records.filter {
            it.mimeType == HLS_MEDIA_MIME_TYPE && it.status in ACTIVE_STATUSES
        }.forEach { record ->
            runCatching {
                knownPaths += File(managedDirectory, "rain-video-${record.id}.mp4").canonicalPath
            }
        }
        val children = managedDirectory.listFiles() ?: return
        children.filter { it.isFile }.forEach { candidate ->
            if (!ManagedVideoPathPolicy.isManagedFile(managedDirectory, candidate)) return@forEach
            val canonicalPath = runCatching { candidate.canonicalPath }.getOrNull() ?: return@forEach
            if (canonicalPath in knownPaths) return@forEach
            runCatching { candidate.delete() }
        }
    }

    private fun deleteManagedPartial(path: String) {
        if (path.isBlank()) return
        val finalFile = runCatching { File(path) }.getOrNull() ?: return
        runCatching {
            ManagedVideoFileReplacement.deleteStagingFile(finalFile, managedDirectory)
        }
    }

    /**
     * Removes only app-owned DownloadManager requests whose resolved local file
     * is proven to be inside RAIN storage. Unknown locations are left untouched.
     */
    private fun removeOrphanedManagedRequests(knownRequestIds: Set<Long>): Boolean {
        val cursor = runCatching { downloadManager.query(DownloadManager.Query()) }.getOrNull()
            ?: return true
        var unresolvedOrphanRequest = false
        cursor.use {
            val idColumn = it.getColumnIndex(DownloadManager.COLUMN_ID)
            val fileColumn = it.getColumnIndex(DownloadManager.COLUMN_LOCAL_FILENAME)
            val uriColumn = it.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
            if (idColumn < 0) return true
            while (it.moveToNext()) {
                val requestId = it.getLong(idColumn)
                if (requestId in knownRequestIds) continue
                val localPath = if (fileColumn >= 0 && !it.isNull(fileColumn)) {
                    it.getString(fileColumn)
                } else if (uriColumn >= 0 && !it.isNull(uriColumn)) {
                    val localUri = Uri.parse(it.getString(uriColumn))
                    localUri.path.takeIf { localUri.scheme.equals("file", true) }
                } else {
                    null
                }
                if (localPath.isNullOrBlank()) {
                    unresolvedOrphanRequest = true
                    continue
                }
                val candidate = File(localPath)
                val managed = runCatching {
                    ManagedVideoPathPolicy.isManagedFile(managedDirectory, candidate)
                }.getOrDefault(false)
                if (managed) {
                    downloadManager.remove(requestId)
                }
            }
        }
        return unresolvedOrphanRequest
    }

    private fun query(requestId: Long): DownloadSnapshot? {
        if (requestId < 0L) return null
        val cursor = try {
            downloadManager.query(DownloadManager.Query().setFilterById(requestId))
        } catch (_: Exception) {
            return null
        }
        cursor.use {
            if (!it.moveToFirst()) return null
            return DownloadSnapshot(
                status = it.intOrDefault(DownloadManager.COLUMN_STATUS, -1),
                reason = it.intOrDefault(DownloadManager.COLUMN_REASON, 0),
                bytesDownloaded = it.longOrDefault(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR, 0L),
                totalBytes = it.longOrDefault(DownloadManager.COLUMN_TOTAL_SIZE_BYTES, -1L)
            )
        }
    }

    private fun validateSource(rawUrl: String): URI {
        val uri = URI(rawUrl.trim())
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "https" || scheme == "http") { "Only HTTP(S) video sources are supported." }
        val host = uri.host?.lowercase(Locale.ROOT)
        require(!host.isNullOrBlank() && uri.rawUserInfo == null) {
            "Video source URL must have a host and must not contain embedded credentials."
        }
        val localName = host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")
        require(!localName || allowLoopbackForTests && host == "localhost") {
            "Local network video sources are not supported."
        }
        if (host.matches(IPV4_LITERAL) || host.startsWith("[") || host.contains(":")) {
            val address = runCatching { InetAddress.getByName(host.trim('[', ']')) }.getOrNull()
            val testLoopback = allowLoopbackForTests && address?.isLoopbackAddress == true
            require(address != null && (testLoopback || (
                !address.isAnyLocalAddress && !address.isLoopbackAddress &&
                    !address.isLinkLocalAddress && !address.isSiteLocalAddress &&
                    !address.isMulticastAddress
                ))
            ) { "Private or local IP video sources are not supported." }
        }
        return uri
    }

    private fun normalizeVideoMime(rawMime: String): String {
        val mime = rawMime.substringBefore(';').trim().lowercase(Locale.ROOT)
        return VideoContainerValidator.normalizeMimeType(mime)
            ?: if (mime.isBlank()) "video/mp4"
            else throw IllegalArgumentException("The direct video MIME type is not supported by RAIN.")
    }

    private fun safeError(error: Throwable): String =
        VideoDownloadErrorSanitizer.sanitize(error, 256)

    private fun Cursor.intOrDefault(column: String, fallback: Int): Int =
        getColumnIndex(column).takeIf { it >= 0 }?.let(::getInt) ?: fallback

    private fun Cursor.longOrDefault(column: String, fallback: Long): Long =
        getColumnIndex(column).takeIf { it >= 0 }?.let(::getLong) ?: fallback

    private data class DownloadSnapshot(
        val status: Int,
        val reason: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long
    )

    companion object {
        const val STORAGE_SAFETY_MARGIN_BYTES = 100L * 1024L * 1024L
        const val LOW_STORAGE_RESERVE_BYTES = 100L * 1024L * 1024L
        const val UNKNOWN_SIZE_MINIMUM_FREE_BYTES = 500L * 1024L * 1024L
        private const val WAITING_FOR_NETWORK = "WAITING_FOR_NETWORK"
        const val MAX_USER_AGENT_LENGTH = 512
        const val MAX_VALIDATOR_HEADER_LENGTH = 1_024
        private val DIRECT_EXECUTOR = Executors.newCachedThreadPool()
        private val ACTIVE_DIRECT_JOBS = ConcurrentHashMap<String, DirectJob>()
        val ACTIVE_STATUSES = setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        val IPV4_LITERAL = Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$")
    }
}
