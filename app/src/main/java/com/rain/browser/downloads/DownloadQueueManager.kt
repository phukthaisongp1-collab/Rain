package com.rain.browser.downloads

import android.content.Context
import android.content.Intent
import android.os.Environment
import java.io.File
import android.util.Base64
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueEngine
import com.rain.browser.data.QueueTask
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Enqueues user-confirmed Direct and HLS selections into the shared persistent queue.
 * Raw URLs, user agents and authorization context are kept only in this process.
 */
class DownloadQueueManager(
    private val context: Context,
    private val storage: SqliteStorage,
    private val videoRepository: VideoRepository,
    private val queueRepository: DownloadQueueRepository = DownloadQueueRepository(storage),
    private val scheduleQueue: (Context) -> Unit = { DownloadQueueJobService.schedule(it) }
) {
    internal fun enqueueDirect(
        record: VideoRecord,
        sourceUrl: String,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?
    ): QueueTask {
        require(record.authorizationConfirmed)
        require(record.mimeType != com.rain.browser.data.HLS_MEDIA_MIME_TYPE)
        require(record.url == videoRepository.redactedSourceReference(sourceUrl))
        val selectionFingerprint = sha256("direct-video-v1")
        val task = queueRepository.enqueue(
            videoId = record.id,
            engine = QueueEngine.DIRECT,
            selectionFingerprint = selectionFingerprint,
            selectionData = "",
            sourceFingerprint = sha256(record.url),
            stagingPath = "",
            finalPath = ""
        )
        if (task.state in RESUMABLE_QUEUE_STATES &&
            task.state != com.rain.browser.data.QueueTaskState.QUEUED
        ) {
            check(queueRepository.retry(task.taskId)) { "Unable to resume the paused queue task." }
        }
        DownloadQueueRequestContextRegistry.putDirect(
            record.id,
            DirectQueueRequest(sourceUrl, userAgent, requestContext)
        )
        scheduleQueue(context)
        return task
    }

    internal fun enqueueHls(
        record: VideoRecord,
        sourceUrl: String,
        selection: HlsStreamSelection?,
        requestContext: AuthorizedMediaRequestContext?
    ): QueueTask {
        require(record.authorizationConfirmed)
        require(record.mimeType == com.rain.browser.data.HLS_MEDIA_MIME_TYPE)
        require(record.url == videoRepository.redactedSourceReference(sourceUrl))
        val encodedSelection = encodeSelection(selection)
        val task = queueRepository.enqueue(
            videoId = record.id,
            engine = QueueEngine.HLS,
            selectionFingerprint = sha256(encodedSelection),
            selectionData = encodedSelection,
            sourceFingerprint = sha256(record.url),
            stagingPath = "",
            finalPath = ""
        )
        if (task.state in RESUMABLE_QUEUE_STATES &&
            task.state != com.rain.browser.data.QueueTaskState.QUEUED
        ) {
            check(queueRepository.retry(task.taskId)) { "Unable to resume the HLS queue task." }
        }
        DownloadQueueRequestContextRegistry.putHls(
            record.id,
            HlsQueueRequest(sourceUrl, selection, requestContext)
        )
        DownloadQueueJobService.schedule(context)
        return task
    }

    private fun encodeSelection(selection: HlsStreamSelection?): String {
        if (selection == null) return ""
        val fields = listOf(
            selection.variantId,
            selection.audioRenditionId.orEmpty(),
            selection.subtitleRenditionId.orEmpty()
        )
        require(fields.all { it.length <= MAX_SELECTION_ID_LENGTH && '\n' !in it && '\r' !in it })
        return fields.joinToString("\n") {
            Base64.encodeToString(it.toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)
        }
    }

    companion object {
        private const val MAX_SELECTION_ID_LENGTH = 512
        private val RESUMABLE_QUEUE_STATES = setOf(
            com.rain.browser.data.QueueTaskState.QUEUED,
            com.rain.browser.data.QueueTaskState.PAUSED,
            com.rain.browser.data.QueueTaskState.WAITING_FOR_NETWORK,
            com.rain.browser.data.QueueTaskState.NEEDS_AUTHORIZATION,
            com.rain.browser.data.QueueTaskState.RETRY_WAIT,
            com.rain.browser.data.QueueTaskState.PAUSED_STORAGE
        )

        fun sha256(value: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }

        fun resumeTask(context: Context, videoId: String): Boolean {
            val directRequest = DownloadQueueRequestContextRegistry.direct(videoId)
            val hlsRequest = DownloadQueueRequestContextRegistry.hls(videoId)
            if (directRequest == null && hlsRequest == null) return false

            val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return false
            val storage = SqliteStorage(context.applicationContext)
            try {
                val videoRepository = VideoRepository(storage, File(moviesDirectory, "RAIN"))
                val queueRepository = DownloadQueueRepository(storage)
                val task = queueRepository.list().firstOrNull {
                    it.videoId == videoId && it.state in RESUMABLE_QUEUE_STATES
                } ?: return false
                val record = videoRepository.get(videoId) ?: return false
                if (record.status in setOf(
                        com.rain.browser.data.VideoStatus.PAUSED,
                        com.rain.browser.data.VideoStatus.PAUSED_STORAGE,
                        com.rain.browser.data.VideoStatus.CANCELED,
                        com.rain.browser.data.VideoStatus.FAILED,
                        com.rain.browser.data.VideoStatus.NEEDS_AUTHORIZATION,
                        com.rain.browser.data.VideoStatus.SOURCE_EXPIRED
                    )
                ) {
                    if (videoRepository.resetForRetry(videoId) == null) return false
                }
                if (task.state != com.rain.browser.data.QueueTaskState.QUEUED &&
                    !queueRepository.retry(task.taskId)
                ) return false
                return runCatching {
                    DownloadQueueJobService.schedule(context)
                    true
                }.getOrDefault(false)
            } finally {
                storage.close()
            }
        }

        fun pauseTask(context: Context, videoId: String): Boolean =
            sendTaskAction(context, videoId, DownloadQueueNotificationReceiver.ACTION_PAUSE_TASK)

        fun cancelTask(context: Context, videoId: String): Boolean =
            sendTaskAction(context, videoId, DownloadQueueNotificationReceiver.ACTION_CANCEL_TASK)

        private fun sendTaskAction(context: Context, videoId: String, action: String): Boolean {
            val storage = SqliteStorage(context.applicationContext)
            return try {
                val task = DownloadQueueRepository(storage).list().firstOrNull {
                    it.videoId == videoId && it.state !in setOf(
                        com.rain.browser.data.QueueTaskState.READY,
                        com.rain.browser.data.QueueTaskState.FAILED,
                        com.rain.browser.data.QueueTaskState.FAILED_CORRUPTED,
                        com.rain.browser.data.QueueTaskState.CANCELED
                    )
                } ?: return false
                context.applicationContext.sendBroadcast(
                    Intent(context, DownloadQueueNotificationReceiver::class.java)
                        .setAction(action)
                        .putExtra(DownloadQueueNotificationReceiver.EXTRA_TASK_ID, task.taskId)
                )
                true
            } finally {
                storage.close()
            }
        }

        fun markPlayerReady(context: Context, videoId: String) {
            val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return
            val storage = SqliteStorage(context.applicationContext)
            try {
                val videoRepository = VideoRepository(storage, File(moviesDirectory, "RAIN"))
                if (videoRepository.get(videoId)?.status != com.rain.browser.data.VideoStatus.READY) return
                val queueRepository = DownloadQueueRepository(storage)
                queueRepository.list().filter { it.videoId == videoId }.forEach { task ->
                    queueRepository.markReadyAfterPlayerValidation(task.taskId, task.generation)
                }
            } finally {
                storage.close()
            }
        }

        fun reconcilePlayerReady(context: Context) {
            val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return
            val storage = SqliteStorage(context.applicationContext)
            try {
                val videoRepository = VideoRepository(storage, File(moviesDirectory, "RAIN"))
                val pendingIds = videoRepository.list(com.rain.browser.data.VideoStatus.PENDING_PLAYER_VALIDATION)
                    .mapTo(mutableSetOf()) { it.id }
                val readyIds = videoRepository.list(com.rain.browser.data.VideoStatus.READY)
                    .mapTo(mutableSetOf()) { it.id }
                if (pendingIds.isEmpty() && readyIds.isEmpty()) return
                val queueRepository = DownloadQueueRepository(storage)
                queueRepository.list().forEach { task ->
                    when (task.videoId) {
                        in pendingIds -> queueRepository.markPendingPlayerValidation(task.taskId, task.generation)
                        in readyIds -> queueRepository.markReadyAfterPlayerValidation(task.taskId, task.generation)
                    }
                }
            } finally {
                storage.close()
            }
        }

        /**
         * Reconciles queue work left active after process death without scheduling a new UIDT job.
         * Request authorization is intentionally ephemeral, so tasks without a live request handle
         * must wait for the user to authorize the source again.
         */
        fun reconcileInterruptedTasks(context: Context) {
            val appContext = context.applicationContext
            if (DownloadQueueJobService.hasActiveOrPendingJob(appContext)) return
            val moviesDirectory = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return
            val storage = SqliteStorage(appContext)
            try {
                val videoRepository = VideoRepository(storage, File(moviesDirectory, "RAIN"))
                val queueRepository = DownloadQueueRepository(storage)
                val interruptedStates = setOf(
                    com.rain.browser.data.QueueTaskState.QUEUED,
                    com.rain.browser.data.QueueTaskState.SCHEDULED,
                    com.rain.browser.data.QueueTaskState.RUNNING,
                    com.rain.browser.data.QueueTaskState.PAUSING,
                    com.rain.browser.data.QueueTaskState.RETRY_WAIT,
                    com.rain.browser.data.QueueTaskState.WAITING_FOR_NETWORK,
                    com.rain.browser.data.QueueTaskState.VERIFYING
                )

                queueRepository.list(interruptedStates).forEach { task ->
                    val hasRequestContext = when (task.engine) {
                        QueueEngine.DIRECT -> DownloadQueueRequestContextRegistry.direct(task.videoId) != null
                        QueueEngine.HLS -> DownloadQueueRequestContextRegistry.hls(task.videoId) != null
                    }
                    if (hasRequestContext) return@forEach

                    val current = queueRepository.get(task.taskId) ?: return@forEach
                    val record = videoRepository.get(task.videoId) ?: return@forEach
                    when (record.status) {
                        com.rain.browser.data.VideoStatus.READY -> {
                            queueRepository.markReadyAfterPlayerValidation(task.taskId, current.generation)
                            return@forEach
                        }
                        com.rain.browser.data.VideoStatus.PENDING_PLAYER_VALIDATION -> {
                            queueRepository.markPendingPlayerValidation(task.taskId, current.generation)
                            return@forEach
                        }
                        com.rain.browser.data.VideoStatus.NEEDS_AUTHORIZATION,
                        com.rain.browser.data.VideoStatus.SOURCE_EXPIRED -> Unit
                        com.rain.browser.data.VideoStatus.QUEUED,
                        com.rain.browser.data.VideoStatus.DOWNLOADING,
                        com.rain.browser.data.VideoStatus.VERIFYING -> when (task.engine) {
                            QueueEngine.HLS -> videoRepository.markHlsNeedsAuthorization(record.id)
                            QueueEngine.DIRECT -> videoRepository.markNeedsAuthorization(record.id)
                        }
                        else -> return@forEach
                    }

                    val latest = queueRepository.get(task.taskId) ?: return@forEach
                    if (latest.state != com.rain.browser.data.QueueTaskState.NEEDS_AUTHORIZATION) {
                        queueRepository.transition(
                            taskId = latest.taskId,
                            expectedState = latest.state,
                            nextState = com.rain.browser.data.QueueTaskState.NEEDS_AUTHORIZATION,
                            expectedGeneration = latest.generation,
                            safeErrorCode = "PROCESS_RESTART_AUTH_REQUIRED"
                        )
                    }
                }
            } finally {
                storage.close()
            }
        }


        fun decodeSelection(encoded: String): HlsStreamSelection? {
            if (encoded.isBlank()) return null
            val fields = encoded.split("\n")
            require(fields.size == 3)
            val decoded = fields.map {
                String(Base64.decode(it, Base64.NO_WRAP or Base64.URL_SAFE), Charsets.UTF_8)
            }
            require(decoded.all { it.length <= MAX_SELECTION_ID_LENGTH })
            return HlsStreamSelection(
                variantId = decoded[0],
                audioRenditionId = decoded[1].ifBlank { null },
                subtitleRenditionId = decoded[2].ifBlank { null }
            )
        }
    }
}

internal data class DirectQueueRequest(
    val sourceUrl: String,
    val userAgent: String,
    val requestContext: AuthorizedMediaRequestContext?
)

internal data class HlsQueueRequest(
    val sourceUrl: String,
    val selection: HlsStreamSelection?,
    val requestContext: AuthorizedMediaRequestContext?
)

/** Ephemeral request handles are intentionally lost on process death and never written to SQLite. */
internal object DownloadQueueRequestContextRegistry {
    private val directRequests = ConcurrentHashMap<String, DirectQueueRequest>()
    private val hlsRequests = ConcurrentHashMap<String, HlsQueueRequest>()

    fun putDirect(videoId: String, request: DirectQueueRequest) {
        hlsRequests.remove(videoId)
        directRequests[videoId] = request
    }

    fun putHls(videoId: String, request: HlsQueueRequest) {
        directRequests.remove(videoId)
        hlsRequests[videoId] = request
    }

    fun direct(videoId: String): DirectQueueRequest? = directRequests[videoId]
    fun hls(videoId: String): HlsQueueRequest? = hlsRequests[videoId]

    fun remove(videoId: String) {
        directRequests.remove(videoId)
        hlsRequests.remove(videoId)
    }

    fun clear() {
        directRequests.clear()
        hlsRequests.clear()
    }
}
