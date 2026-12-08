package com.rain.browser.downloads

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Environment
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.QueueMediaType
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueEngine
import com.rain.browser.data.QueueTask
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import com.rain.browser.library.VideoLibraryActivity
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

internal enum class QueueTaskDispatchTarget { AUDIO, DIRECT, HLS, DASH, INVALID }

internal fun queueTaskDispatchTarget(
    mediaType: QueueMediaType,
    engine: QueueEngine
): QueueTaskDispatchTarget = when {
    mediaType == QueueMediaType.AUDIO && engine == QueueEngine.AUDIO -> QueueTaskDispatchTarget.AUDIO
    mediaType == QueueMediaType.VIDEO && engine == QueueEngine.DIRECT -> QueueTaskDispatchTarget.DIRECT
    mediaType == QueueMediaType.VIDEO && engine == QueueEngine.HLS -> QueueTaskDispatchTarget.HLS
    mediaType == QueueMediaType.VIDEO && engine == QueueEngine.DASH -> QueueTaskDispatchTarget.DASH
    else -> QueueTaskDispatchTarget.INVALID
}

/**
 * Runs the shared Direct + HLS queue as one user-initiated data transfer job.
 * This service deliberately does not start a dataSync foreground service.
 */
class DownloadQueueJobService : JobService() {
    private val queueController = Executors.newSingleThreadExecutor()
    private val transferWorkers = Executors.newFixedThreadPool(DownloadQueueRepository.GLOBAL_CONCURRENCY_LIMIT)
    private val hlsCancellations = ConcurrentHashMap<String, HlsDownloadCancellation>()
    private val audioCancellations = ConcurrentHashMap<String, MediaRequestCancellation>()
    private val activeAudioIds = ConcurrentHashMap.newKeySet<String>()
    private val dashCancellations = ConcurrentHashMap<String, MediaRequestCancellation>()
    private val activeDashIds = ConcurrentHashMap.newKeySet<String>()
    private val activeDirectIds = ConcurrentHashMap.newKeySet<String>()

    private lateinit var storage: SqliteStorage
    private lateinit var videoRepository: VideoRepository
    private lateinit var queueRepository: DownloadQueueRepository
    private lateinit var managedDirectory: File
    private lateinit var notificationManager: NotificationManager
    private lateinit var directCoordinator: VideoDownloadCoordinator
    private lateinit var hlsEngine: HlsDownloadEngine
    private var audioRepository: AudioRepository? = null
    private var audioEngine: DirectAudioDownloadEngine? = null
    private var audioManagedDirectory: File? = null
    private lateinit var dashEngine: DashDownloadEngine

    @Volatile private var shuttingDown = false
    @Volatile private var activeParameters: JobParameters? = null
    @Volatile private var lastNotificationUpdateAt = 0L

    override fun onCreate() {
        super.onCreate()
        val moviesDirectory = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: throw IllegalStateException("RAIN video storage is unavailable.")
        managedDirectory = File(moviesDirectory, "RAIN")
        storage = SqliteStorage(this)
        videoRepository = VideoRepository(storage, managedDirectory)
        queueRepository = DownloadQueueRepository(storage)
        directCoordinator = VideoDownloadCoordinator(this, videoRepository, managedDirectory)
        hlsEngine = HlsDownloadEngine(videoRepository, managedDirectory)
        dashEngine = DashDownloadEngine(videoRepository, managedDirectory)
        getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.let { musicDirectory ->
            audioManagedDirectory = File(musicDirectory, "RAIN")
            audioRepository = AudioRepository(storage, audioManagedDirectory!!)
            audioEngine = DirectAudioDownloadEngine(audioRepository!!, audioManagedDirectory!!)
        }
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
        activeService = this
    }

    override fun onStartJob(params: JobParameters): Boolean {
        synchronized(SCHEDULER_LOCK) {
            jobRunning = true
            scheduleRequested = false
        }
        shuttingDown = false
        activeParameters = params
        queueRepository.recoverInterruptedTasks()
        setNotification(
            params,
            NOTIFICATION_ID,
            buildNotification("กำลังเตรียมรายการดาวน์โหลด", null),
            JOB_END_NOTIFICATION_POLICY_REMOVE
        )
        queueController.execute { runQueueBatch(params) }
        return true
    }

    private fun runQueueBatch(params: JobParameters) {
        try {
            while (!shuttingDown && !Thread.currentThread().isInterrupted) {
                val batch = buildList {
                    repeat(DownloadQueueRepository.GLOBAL_CONCURRENCY_LIMIT) {
                        val task = queueRepository.claimNext(
                            workerId = "uidt-${params.jobId}",
                            leaseDurationMs = TASK_LEASE_MILLIS
                        ) ?: return@repeat
                        add(task)
                    }
                }
                if (batch.isNotEmpty()) {
                    val futures = batch.map { task ->
                        transferWorkers.submit { processTask(task) }
                    }
                    futures.forEach { future -> runCatching { future.get() } }
                    continue
                }

                val continueBatch = synchronized(SCHEDULER_LOCK) {
                    if (scheduleRequested) {
                        scheduleRequested = false
                        true
                    } else {
                        jobRunning = false
                        activeParameters = null
                        jobFinished(params, false)
                        false
                    }
                }
                if (!continueBatch) return
            }
        } finally {
            if (activeParameters === params && !shuttingDown) {
                synchronized(SCHEDULER_LOCK) {
                    jobRunning = false
                    activeParameters = null
                    jobFinished(params, false)
                }
            }
        }
    }

    private fun processTask(task: QueueTask) {
        if (shuttingDown) return
        when (queueTaskDispatchTarget(task.mediaType, task.engine)) {
            QueueTaskDispatchTarget.AUDIO -> {
                processAudioTask(task)
                return
            }
            QueueTaskDispatchTarget.INVALID -> {
                finishQueueTask(task, QueueTaskState.FAILED, "QUEUE_ENGINE_MEDIA_TYPE_MISMATCH")
                return
            }
            else -> Unit
        }
        val currentTask = queueRepository.get(task.taskId) ?: return
        if (currentTask.state != QueueTaskState.RUNNING) return

        var record = videoRepository.get(task.mediaId)
        if (record == null) {
            finishQueueTask(task, QueueTaskState.FAILED, "VIDEO_RECORD_MISSING")
            return
        }
        if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) return
        if (record.status == VideoStatus.VERIFYING && task.engine == QueueEngine.HLS) {
            val recoveredPackage = hlsEngine.validateRecoveredPackage(record.id)
            if (recoveredPackage?.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                finishQueueTaskFromVideo(task, recoveredPackage)
                return
            }
            if (DownloadQueueRequestContextRegistry.hls(record.id) == null) {
                videoRepository.markHlsNeedsAuthorization(record.id)
                finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_CONTEXT_LOST")
                return
            }
            videoRepository.markFailed(record.id, "HLS_VERIFICATION_INTERRUPTED")
            record = videoRepository.resetForRetry(record.id) ?: record
        }
        if (record.status in RETRYABLE_VIDEO_STATES) {
            record = videoRepository.resetForRetry(record.id) ?: record
        }
        if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) {
            videoRepository.markQueuePaused(record.id, "Download queue interrupted.")
            return
        }
        if (record.status in setOf(VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)) {
            val requestAvailable = when (task.engine) {
                QueueEngine.DIRECT -> DownloadQueueRequestContextRegistry.direct(record.id) != null
                QueueEngine.HLS -> DownloadQueueRequestContextRegistry.hls(record.id) != null
                QueueEngine.DASH -> DownloadQueueRequestContextRegistry.dash(record.id) != null
                QueueEngine.AUDIO -> false
            }
            if (!requestAvailable) {
                if (task.engine == QueueEngine.HLS) {
                    videoRepository.markHlsNeedsAuthorization(record.id)
                } else {
                    videoRepository.markNeedsAuthorization(record.id)
                }
                record = videoRepository.get(record.id) ?: record
            } else {
                videoRepository.markFailed(record.id, "TRANSFER_INTERRUPTED")
                record = videoRepository.resetForRetry(record.id) ?: record
            }
        }
        when (record.status) {
            VideoStatus.NEEDS_AUTHORIZATION, VideoStatus.SOURCE_EXPIRED -> {
                finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_REQUIRED")
                return
            }
            VideoStatus.PAUSED_STORAGE -> {
                finishQueueTask(task, QueueTaskState.PAUSED_STORAGE, "STORAGE_LOW")
                return
            }
            VideoStatus.FAILED_CORRUPTED -> {
                finishQueueTask(task, QueueTaskState.FAILED_CORRUPTED, "OUTPUT_CORRUPTED")
                return
            }
            VideoStatus.MISSING, VideoStatus.REDIRECT_REJECTED -> {
                finishQueueTask(task, QueueTaskState.FAILED, "TRANSFER_FAILED")
                return
            }
            else -> Unit
        }
        if (record.status in setOf(VideoStatus.PENDING_PLAYER_VALIDATION, VideoStatus.READY)) {
            finishQueueTaskFromVideo(task, record)
            return
        }
        if (record.status != VideoStatus.QUEUED) {
            finishQueueTask(task, QueueTaskState.FAILED, "VIDEO_NOT_QUEUED")
            return
        }

        when (task.engine) {
            QueueEngine.DIRECT -> processDirectTask(task, record)
            QueueEngine.HLS -> processHlsTask(task, record)
            QueueEngine.DASH -> processDashTask(task, record)
            QueueEngine.AUDIO -> finishQueueTask(task, QueueTaskState.FAILED, "AUDIO_MEDIA_TYPE_INVALID")
        }
    }

    private fun processAudioTask(task: QueueTask) {
        val repository = audioRepository
        val engine = audioEngine
        if (repository == null || engine == null) {
            finishQueueTask(task, QueueTaskState.PAUSED_STORAGE, "AUDIO_STORAGE_UNAVAILABLE")
            return
        }
        val currentTask = queueRepository.get(task.taskId) ?: return
        if (currentTask.state != QueueTaskState.RUNNING) return
        val record = repository.get(task.mediaId)
        if (record == null) {
            finishQueueTask(task, QueueTaskState.FAILED, "AUDIO_RECORD_MISSING")
            return
        }
        when (record.status) {
            AudioStatus.READY -> {
                queueRepository.markReadyAfterPlayerValidation(task.taskId, currentTask.generation)
                return
            }
            AudioStatus.PENDING_PLAYER_VALIDATION -> {
                queueRepository.markPendingPlayerValidation(task.taskId, currentTask.generation)
                return
            }
            AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED -> {
                finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_REQUIRED")
                return
            }
            AudioStatus.PAUSED_STORAGE -> {
                finishQueueTask(task, QueueTaskState.PAUSED_STORAGE, "STORAGE_LOW")
                return
            }
            AudioStatus.FAILED_CORRUPTED -> {
                finishQueueTask(task, QueueTaskState.FAILED_CORRUPTED, "OUTPUT_CORRUPTED")
                return
            }
            AudioStatus.FAILED, AudioStatus.MISSING, AudioStatus.CANCELED -> {
                finishQueueTask(task, if (record.status == AudioStatus.CANCELED) QueueTaskState.CANCELED else QueueTaskState.FAILED, "AUDIO_TRANSFER_FAILED")
                return
            }
            else -> Unit
        }
        val request = DownloadQueueRequestContextRegistry.audio(record.id)
        if (request == null) {
            repository.markNeedsAuthorization(record.id)
            finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_CONTEXT_LOST")
            return
        }
        val cancellation = MediaRequestCancellation()
        audioCancellations[record.id] = cancellation
        activeAudioIds.add(record.id)
        if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) {
            cancellation.cancel()
        }
        try {
            val audioDirectory = audioManagedDirectory ?: return
            val extension = AudioContainerValidator.extensionForMime(record.mimeType)
                ?: throw IllegalArgumentException("Audio format is not supported.")
            val expectedPath = File(audioDirectory, "rain-audio-" + record.id + "." + extension)
            queueRepository.updatePaths(
                task.taskId, task.leaseOwner, task.generation,
                expectedPath.absolutePath + ".part", expectedPath.absolutePath
            )
            engine.execute(
                recordId = record.id,
                sourceUrl = request.sourceUrl,
                userAgent = request.userAgent,
                requestContext = request.requestContext,
                cancellation = cancellation
            ) { progress ->
                queueRepository.checkpoint(
                    task.taskId, task.leaseOwner, task.generation,
                    progress.bytes, 0L
                )
                updateNotification(progress.record.title, progress.bytes, progress.totalBytes)
            }
        } catch (_: Exception) {
            // The engine persists a sanitized AudioStatus; no raw URL or header is logged.
        } finally {
            activeAudioIds.remove(record.id)
            audioCancellations.remove(record.id, cancellation)
            if (!retainRequestContext(task)) DownloadQueueRequestContextRegistry.remove(record.id)
        }
        finishQueueTaskFromAudio(task, repository.get(record.id) ?: return)
    }

    private fun finishQueueTaskFromAudio(task: QueueTask, record: com.rain.browser.data.AudioRecord) {
        val current = queueRepository.get(task.taskId) ?: return
        if (current.state == QueueTaskState.PAUSING) {
            if (queueRepository.transition(
                    task.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED,
                    current.generation
                )
            ) repositoryMarkPaused(record.id)
            return
        }
        if (current.state != QueueTaskState.RUNNING) return
        when (record.status) {
            AudioStatus.PENDING_PLAYER_VALIDATION ->
                queueRepository.markPendingPlayerValidation(task.taskId, task.generation)
            AudioStatus.READY ->
                queueRepository.markReadyAfterPlayerValidation(task.taskId, task.generation)
            AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED ->
                finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_REQUIRED")
            AudioStatus.PAUSED_STORAGE ->
                finishQueueTask(task, QueueTaskState.PAUSED_STORAGE, "STORAGE_LOW")
            AudioStatus.PAUSED ->
                finishQueueTask(task, QueueTaskState.PAUSED, "")
            AudioStatus.CANCELED ->
                finishQueueTask(task, QueueTaskState.CANCELED, "")
            AudioStatus.FAILED_CORRUPTED ->
                finishQueueTask(task, QueueTaskState.FAILED_CORRUPTED, "OUTPUT_CORRUPTED")
            AudioStatus.FAILED, AudioStatus.MISSING ->
                finishQueueTask(task, QueueTaskState.FAILED, "AUDIO_TRANSFER_FAILED")
            else -> Unit
        }
    }

    private fun repositoryMarkPaused(audioId: String) {
        audioRepository?.markPaused(audioId)
    }

    private fun retainRequestContext(task: QueueTask): Boolean {
        val state = queueRepository.get(task.taskId)?.state
        if (task.mediaType == QueueMediaType.AUDIO) {
            val audioStatus = audioRepository?.get(task.mediaId)?.status
            return shuttingDown || state in setOf(
                QueueTaskState.PAUSING, QueueTaskState.PAUSED, QueueTaskState.PAUSED_STORAGE, QueueTaskState.QUEUED
            ) || audioStatus in setOf(AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE)
        }
        val videoStatus = videoRepository.get(task.mediaId)?.status
        return shuttingDown ||
            state in setOf(
                QueueTaskState.PAUSING,
                QueueTaskState.PAUSED,
                QueueTaskState.PAUSED_STORAGE,
                QueueTaskState.QUEUED
            ) ||
            videoStatus in setOf(VideoStatus.PAUSED, VideoStatus.PAUSED_STORAGE)
    }

    private fun processDashTask(task: QueueTask, record: VideoRecord) {
        if (record.mimeType != com.rain.browser.data.DASH_MEDIA_MIME_TYPE) {
            finishQueueTask(task, QueueTaskState.FAILED, "DASH_MEDIA_TYPE_INVALID")
            return
        }
        val request = DownloadQueueRequestContextRegistry.dash(record.id)
        if (request == null) {
            videoRepository.markNeedsAuthorization(record.id)
            finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_CONTEXT_LOST")
            return
        }
        val cancellation = MediaRequestCancellation()
        dashCancellations[record.id] = cancellation
        activeDashIds.add(record.id)
        if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) {
            cancellation.cancel()
        }
        try {
            val staging = File(managedDirectory, "rain-dash-" + record.id + ".staging")
            val final = File(managedDirectory, "rain-dash-" + record.id)
            queueRepository.updatePaths(
                task.taskId, task.leaseOwner, task.generation,
                staging.absolutePath, final.absolutePath
            )
            dashEngine.execute(
                recordId = record.id,
                sourceUrl = request.sourceUrl,
                userAgent = request.userAgent,
                selection = request.selection,
                requestContext = request.requestContext,
                cancellation = cancellation
            ) { progress ->
                queueRepository.checkpoint(
                    task.taskId, task.leaseOwner, task.generation,
                    progress.bytesDownloaded, progress.completedSegments
                )
                updateNotification(
                    record.title,
                    progress.bytesDownloaded,
                    null,
                    progress.completedSegments.toInt(),
                    progress.totalSegments.toInt()
                )
            }
        } catch (_: Exception) {
            // The DASH engine stores a sanitized VideoStatus; raw URLs and headers are never logged.
        } finally {
            activeDashIds.remove(record.id)
            dashCancellations.remove(record.id, cancellation)
            if (!retainRequestContext(task)) DownloadQueueRequestContextRegistry.remove(record.id)
        }
        videoRepository.get(record.id)?.let { finishQueueTaskFromVideo(task, it) }
    }

    private fun processDirectTask(task: QueueTask, record: VideoRecord) {
        val request = DownloadQueueRequestContextRegistry.direct(record.id)
        if (request == null) {
            videoRepository.markNeedsAuthorization(record.id)
            finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_CONTEXT_LOST")
            return
        }

        if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) return
        activeDirectIds.add(record.id)
        try {
            if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) return
            directCoordinator.enqueueDirect(
                record = record,
                sourceUrl = request.sourceUrl,
                userAgent = request.userAgent,
                requestContext = request.requestContext
            )
            if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) {
                directCoordinator.cancel(record.id)
            }
            videoRepository.get(record.id)?.filePath?.takeIf { it.isNotBlank() }?.let { finalPath ->
                val stagingPath = ManagedVideoFileReplacement.stagingFile(File(finalPath)).canonicalPath
                queueRepository.updatePaths(
                    task.taskId, task.leaseOwner, task.generation, stagingPath, File(finalPath).canonicalPath
                )
            }
            while (!shuttingDown && !Thread.currentThread().isInterrupted) {
                val snapshot = directCoordinator.refresh(record.id)
                val latest = videoRepository.get(record.id) ?: break
                queueRepository.checkpoint(
                    task.taskId, task.leaseOwner, task.generation,
                    latest.bytesDownloaded, 0L, latest.etag, latest.lastModified
                )
                updateNotification(latest.title, snapshot?.bytesDownloaded, snapshot?.totalBytes)
                if (latest.status !in ACTIVE_VIDEO_STATES) break
                Thread.sleep(DIRECT_POLL_INTERVAL_MILLIS)
            }
        } catch (error: Exception) {
            if (!shuttingDown) {
                videoRepository.get(record.id)?.takeIf { it.status in ACTIVE_VIDEO_STATES }?.let {
                    videoRepository.markFailed(record.id, VideoDownloadErrorSanitizer.sanitize(error))
                }
            }
        } finally {
            activeDirectIds.remove(record.id)
            if (!retainRequestContext(task)) DownloadQueueRequestContextRegistry.remove(record.id)
        }
        videoRepository.get(record.id)?.let { finishQueueTaskFromVideo(task, it) }
    }

    private fun processHlsTask(task: QueueTask, record: VideoRecord) {
        val request = DownloadQueueRequestContextRegistry.hls(record.id)
        if (request == null) {
            videoRepository.markHlsNeedsAuthorization(record.id)
            finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_CONTEXT_LOST")
            return
        }

        val cancellation = HlsDownloadCancellation()
        hlsCancellations[record.id] = cancellation
        if (shuttingDown || queueRepository.get(task.taskId)?.state != QueueTaskState.RUNNING) {
            cancellation.cancel()
        }
        val packagePath = File(managedDirectory, "rain-hls-${record.id}").canonicalPath
        queueRepository.updatePaths(
            task.taskId, task.leaseOwner, task.generation, packagePath, packagePath
        )
        try {
            val selection = request.selection ?: DownloadQueueManager.decodeSelection(task.selectionData)
            hlsEngine.execute(
                recordId = record.id,
                sourceUrl = request.sourceUrl,
                requestedSelection = selection,
                requestContext = request.requestContext,
                cancellation = cancellation,
                onProgress = { progress ->
                    queueRepository.checkpoint(
                        task.taskId, task.leaseOwner, task.generation,
                        progress.bytes, progress.completedSegments.toLong()
                    )
                    updateNotification(
                        progress.record.title,
                        progress.bytes,
                        null,
                        progress.completedSegments,
                        progress.totalSegments
                    )
                },
                onStateChanged = { updated -> publishRecordState(updated) }
            )
        } catch (_: Exception) {
            // The engine persists a sanitized VideoStatus and verified HLS checkpoints.
        } finally {
            hlsCancellations.remove(record.id, cancellation)
            if (!retainRequestContext(task)) DownloadQueueRequestContextRegistry.remove(record.id)
        }
        videoRepository.get(record.id)?.let { finishQueueTaskFromVideo(task, it) }
    }

    private fun finishQueueTaskFromVideo(task: QueueTask, record: VideoRecord) {
        val current = queueRepository.get(task.taskId) ?: return
        if (current.state == QueueTaskState.PAUSING) {
            if (queueRepository.transition(
                    task.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED,
                    current.generation
                )
            ) {
                videoRepository.markQueuePaused(record.id, "Download paused by the user.")
            }
            return
        }
        if (current.state != QueueTaskState.RUNNING) return
        when (record.status) {
            VideoStatus.PENDING_PLAYER_VALIDATION -> {
                val verifying = queueRepository.transition(
                    task.taskId, QueueTaskState.RUNNING, QueueTaskState.VERIFYING,
                    task.generation, workerId = "uidt-${activeParameters?.jobId ?: -1}"
                )
                if (verifying) {
                    queueRepository.transition(
                        task.taskId, QueueTaskState.VERIFYING, QueueTaskState.PENDING_PLAYER_VALIDATION,
                        task.generation
                    )
                }
            }
            VideoStatus.READY -> {
                val verifying = queueRepository.transition(
                    task.taskId, QueueTaskState.RUNNING, QueueTaskState.VERIFYING,
                    task.generation, workerId = "uidt-${activeParameters?.jobId ?: -1}"
                )
                if (verifying && queueRepository.transition(
                    task.taskId, QueueTaskState.VERIFYING, QueueTaskState.PENDING_PLAYER_VALIDATION,
                    task.generation
                )) {
                    queueRepository.transition(
                        task.taskId, QueueTaskState.PENDING_PLAYER_VALIDATION, QueueTaskState.READY,
                        task.generation
                    )
                }
            }
            VideoStatus.NEEDS_AUTHORIZATION, VideoStatus.SOURCE_EXPIRED ->
                finishQueueTask(task, QueueTaskState.NEEDS_AUTHORIZATION, "AUTHORIZATION_REQUIRED")
            VideoStatus.PAUSED_STORAGE ->
                finishQueueTask(task, QueueTaskState.PAUSED_STORAGE, "STORAGE_LOW")
            VideoStatus.PAUSED ->
                finishQueueTask(task, QueueTaskState.PAUSED, "")
            VideoStatus.CANCELED ->
                finishQueueTask(task, QueueTaskState.CANCELED, "")
            VideoStatus.FAILED_CORRUPTED ->
                finishQueueTask(task, QueueTaskState.FAILED_CORRUPTED, "OUTPUT_CORRUPTED")
            VideoStatus.FAILED, VideoStatus.MISSING, VideoStatus.REDIRECT_REJECTED ->
                finishQueueTask(task, QueueTaskState.FAILED, "TRANSFER_FAILED")
            else -> Unit
        }
    }

    private fun finishQueueTask(task: QueueTask, state: QueueTaskState, errorCode: String) {
        val current = queueRepository.get(task.taskId) ?: return
        if (current.state != QueueTaskState.RUNNING) return
        queueRepository.transition(
            taskId = task.taskId,
            expectedState = QueueTaskState.RUNNING,
            nextState = state,
            expectedGeneration = current.generation,
            safeErrorCode = errorCode,
            workerId = current.leaseOwner
        )
    }

    private fun stopActiveTransferInternal(videoId: String): Boolean {
        var stopped = false
        if (videoId in activeAudioIds) {
            audioCancellations[videoId]?.cancel()
            stopped = true
        }
        if (videoId in activeDirectIds) {
            runCatching { directCoordinator.cancel(videoId) }
            stopped = true
        }
        dashCancellations[videoId]?.let {
            it.cancel()
            stopped = true
        }
        hlsCancellations[videoId]?.let {
            it.cancel()
            stopped = true
        }
        return stopped
    }

    private fun updateNotification(
        title: String,
        bytes: Long?,
        totalBytes: Long?,
        completedSegments: Int = 0,
        totalSegments: Int = 0
    ) {
        val now = System.currentTimeMillis()
        if (now - lastNotificationUpdateAt < NOTIFICATION_UPDATE_INTERVAL_MILLIS) return
        lastNotificationUpdateAt = now
        val params = activeParameters ?: return
        val progress = when {
            totalSegments > 0 -> "$completedSegments/$totalSegments segments"
            bytes != null -> "${formatBytes(bytes)} / ${totalBytes?.takeIf { it >= 0L }?.let(::formatBytes) ?: "—"}"
            else -> "กำลังเก็บวิดีโอออฟไลน์"
        }
        setNotification(
            params,
            NOTIFICATION_ID,
            buildNotification(title, progress),
            JOB_END_NOTIFICATION_POLICY_DETACH
        )
    }

    private fun publishRecordState(record: VideoRecord) {
        notificationManager.notify(
            record.id.hashCode(),
            Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("RAIN: บันทึกแพ็กเกจแล้ว")
                .setContentText(record.title.take(120))
                .setAutoCancel(true)
                .build()
        )
    }

    internal fun buildNotification(title: String, progress: String?): Notification {
        val openLibrary = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            Intent(this, VideoLibraryActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pauseQueue = PendingIntent.getBroadcast(
            this,
            NOTIFICATION_ID + 1,
            Intent(this, DownloadQueueNotificationReceiver::class.java)
                .setAction(DownloadQueueNotificationReceiver.ACTION_PAUSE_QUEUE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelQueue = PendingIntent.getBroadcast(
            this,
            NOTIFICATION_ID + 2,
            Intent(this, DownloadQueueNotificationReceiver::class.java)
                .setAction(DownloadQueueNotificationReceiver.ACTION_CANCEL_QUEUE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title.take(120))
            .setContentText(progress ?: "กำลังประมวลผลรายการดาวน์โหลด")
            .setContentIntent(openLibrary)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_view,
                    "เปิดคลังวิดีโอ",
                    openLibrary
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_pause,
                    "หยุดชั่วคราว",
                    pauseQueue
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "ยกเลิกทั้งหมด",
                    cancelQueue
                ).build()
            )
            .build()
    }

    private fun createNotificationChannel() {
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "RAIN Download Queue", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Progress and controls for user-initiated offline downloads" }
        )
    }

    override fun onStopJob(params: JobParameters): Boolean {
        shuttingDown = true
        val shouldReschedule = DownloadQueueStopPolicy.shouldReschedule(params.stopReason)
        val userStopped = !shouldReschedule
        activeDirectIds.forEach { recordId -> runCatching { directCoordinator.cancel(recordId) } }
        audioCancellations.values.forEach(MediaRequestCancellation::cancel)
        dashCancellations.values.forEach(MediaRequestCancellation::cancel)
        hlsCancellations.forEach { (recordId, cancellation) ->
            val taskState = queueRepository.list().firstOrNull { it.videoId == recordId }?.state
            if (userStopped || taskState in setOf(QueueTaskState.PAUSING, QueueTaskState.CANCELED)) {
                cancellation.cancel()
            } else {
                cancellation.requestTimeout()
            }
        }

        queueRepository.list(setOf(
            QueueTaskState.RUNNING, QueueTaskState.PAUSING, QueueTaskState.VERIFYING
        )).forEach { task ->
            val latest = queueRepository.get(task.taskId) ?: return@forEach
            if (latest.mediaType == QueueMediaType.AUDIO) {
                val audio = audioRepository?.get(latest.mediaId)
                if (latest.state == QueueTaskState.VERIFYING && audio != null) {
                    when (audio.status) {
                        AudioStatus.PENDING_PLAYER_VALIDATION -> { queueRepository.markPendingPlayerValidation(latest.taskId, latest.generation); return@forEach }
                        AudioStatus.READY -> { queueRepository.markReadyAfterPlayerValidation(latest.taskId, latest.generation); return@forEach }
                        AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED -> {
                            queueRepository.transition(latest.taskId, QueueTaskState.VERIFYING, QueueTaskState.NEEDS_AUTHORIZATION, latest.generation, safeErrorCode = "AUTHORIZATION_REQUIRED")
                            return@forEach
                        }
                        else -> Unit
                    }
                }
                val pausedAudio = when (latest.state) {
                    QueueTaskState.RUNNING -> queueRepository.transition(latest.taskId, QueueTaskState.RUNNING, QueueTaskState.PAUSED, latest.generation, workerId = latest.leaseOwner)
                    QueueTaskState.PAUSING -> queueRepository.transition(latest.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED, latest.generation)
                    QueueTaskState.VERIFYING -> queueRepository.transition(latest.taskId, QueueTaskState.VERIFYING, QueueTaskState.PAUSED, latest.generation)
                    else -> false
                }
                if (pausedAudio) {
                    audioRepository?.markPaused(latest.mediaId)
                    if (!userStopped && latest.state != QueueTaskState.PAUSING) queueRepository.retry(latest.taskId)
                }
                return@forEach
            }
            val video = videoRepository.get(latest.mediaId)
            if (latest.state == QueueTaskState.VERIFYING && video != null) {
                when (video.status) {
                    VideoStatus.PENDING_PLAYER_VALIDATION -> {
                        queueRepository.markPendingPlayerValidation(latest.taskId, latest.generation)
                        return@forEach
                    }
                    VideoStatus.READY -> {
                        queueRepository.markReadyAfterPlayerValidation(latest.taskId, latest.generation)
                        return@forEach
                    }
                    VideoStatus.NEEDS_AUTHORIZATION, VideoStatus.SOURCE_EXPIRED -> {
                        queueRepository.transition(
                            latest.taskId, QueueTaskState.VERIFYING,
                            QueueTaskState.NEEDS_AUTHORIZATION, latest.generation,
                            safeErrorCode = "AUTHORIZATION_REQUIRED"
                        )
                        return@forEach
                    }
                    else -> Unit
                }
            }
            val paused = when (latest.state) {
                QueueTaskState.RUNNING -> queueRepository.transition(
                    latest.taskId, QueueTaskState.RUNNING, QueueTaskState.PAUSED,
                    latest.generation, workerId = latest.leaseOwner
                )
                QueueTaskState.PAUSING -> queueRepository.transition(
                    latest.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED,
                    latest.generation
                )
                QueueTaskState.VERIFYING -> queueRepository.transition(
                    latest.taskId, QueueTaskState.VERIFYING, QueueTaskState.PAUSED,
                    latest.generation
                )
                else -> false
            }
            if (paused) {
                videoRepository.markQueuePaused(latest.videoId, "Download queue interrupted.")
                if (!userStopped && latest.state != QueueTaskState.PAUSING) {
                    queueRepository.retry(latest.taskId)
                }
            }
        }
        synchronized(SCHEDULER_LOCK) {
            jobRunning = false
            scheduleRequested = false
        }
        return shouldReschedule
    }

    override fun onDestroy() {
        shuttingDown = true
        hlsCancellations.values.forEach(HlsDownloadCancellation::cancel)
        audioCancellations.values.forEach(MediaRequestCancellation::cancel)
        activeDirectIds.forEach { runCatching { directCoordinator.cancel(it) } }
        queueController.shutdownNow()
        transferWorkers.shutdownNow()
        Thread({
            runCatching { queueController.awaitTermination(5L, TimeUnit.SECONDS) }
            runCatching { transferWorkers.awaitTermination(5L, TimeUnit.SECONDS) }
            runCatching { storage.close() }
        }, "rain-queue-storage-close").start()
        synchronized(SCHEDULER_LOCK) {
            if (activeService === this) {
                activeService = null
                jobRunning = false
                scheduleRequested = false
            }
        }
        super.onDestroy()
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1_048_576L -> "${bytes.coerceAtLeast(0L) / 1024L} KB"
        bytes < 1_073_741_824L -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
        else -> String.format(java.util.Locale.ROOT, "%.2f GB", bytes / 1_073_741_824.0)
    }

    companion object {
        const val JOB_ID = 3702
        private const val CHANNEL_ID = "rain_download_queue"
        private const val NOTIFICATION_ID = 3702
        private const val TASK_LEASE_MILLIS = 10L * 60L * 1000L
        private const val DIRECT_POLL_INTERVAL_MILLIS = 750L
        private const val NOTIFICATION_UPDATE_INTERVAL_MILLIS = 1_000L
        private val ACTIVE_VIDEO_STATES = setOf(
            VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING
        )
        private val RETRYABLE_VIDEO_STATES = setOf(
            VideoStatus.FAILED, VideoStatus.CANCELED, VideoStatus.PAUSED
        )

        @Volatile private var activeService: DownloadQueueJobService? = null
        private val SCHEDULER_LOCK = Any()

        fun stopActiveTransfer(videoId: String): Boolean =
            activeService?.stopActiveTransferInternal(videoId) ?: false

        internal fun hasActiveOrPendingJob(context: Context): Boolean {
            val active = synchronized(SCHEDULER_LOCK) {
                jobRunning || activeService != null
            }
            if (active) return true
            return context.getSystemService(JobScheduler::class.java)
                ?.getPendingJob(JOB_ID) != null
        }

        @Volatile private var jobRunning = false
        @Volatile private var scheduleRequested = false

        fun schedule(context: Context): Int = synchronized(SCHEDULER_LOCK) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
                ?: throw IllegalStateException("Android JobScheduler is unavailable.")
            if (jobRunning) {
                scheduleRequested = true
                return@synchronized JobScheduler.RESULT_SUCCESS
            }
            if (scheduler.getPendingJob(JOB_ID) != null) return@synchronized JobScheduler.RESULT_SUCCESS
            val result = scheduler.schedule(buildJobInfo(context))
            check(result == JobScheduler.RESULT_SUCCESS) {
                "Android rejected the user-initiated download job. Keep RAIN visible and try again."
            }
            result
        }

        internal fun buildJobInfo(context: Context): JobInfo =
            JobInfo.Builder(
                JOB_ID,
                ComponentName(context, DownloadQueueJobService::class.java)
            )
                .setUserInitiated(true)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .build()

        fun cancel(context: Context) {
            context.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
        }
    }
}


internal object DownloadQueueStopPolicy {
    fun shouldReschedule(stopReason: Int): Boolean =
        stopReason != JobParameters.STOP_REASON_USER
}
