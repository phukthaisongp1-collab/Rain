package com.rain.browser.downloads

import android.content.Context
import android.content.Intent
import android.os.Environment
import java.io.File
import android.util.Base64
import com.rain.browser.data.AudioRecord
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.QueueMediaType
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
        scheduleQueue(context)
        return task
    }

    internal fun enqueueAudio(
        record: AudioRecord,
        sourceUrl: String,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?
    ): QueueTask {
        require(record.authorizationConfirmed)
        require(record.sourceReference == AudioRepository(storage, File(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: throw IllegalStateException("RAIN audio storage is unavailable."),
            "RAIN"
        )).redactedSourceReference(sourceUrl))
        val task = queueRepository.enqueue(
            videoId = record.id,
            engine = QueueEngine.AUDIO,
            selectionFingerprint = sha256("direct-audio-v1"),
            selectionData = "",
            sourceFingerprint = sha256(record.sourceReference),
            stagingPath = "",
            finalPath = "",
            mediaType = QueueMediaType.AUDIO,
            mediaId = record.id
        )
        if (task.state in RESUMABLE_QUEUE_STATES &&
            task.state != com.rain.browser.data.QueueTaskState.QUEUED
        ) {
            check(queueRepository.retry(task.taskId)) { "Unable to resume the Audio queue task." }
        }
        DownloadQueueRequestContextRegistry.putAudio(
            record.id,
            AudioQueueRequest(sourceUrl, userAgent, requestContext)
        )
        scheduleQueue(context)
        return task
    }

    internal fun enqueueDash(
        record: VideoRecord,
        sourceUrl: String,
        userAgent: String,
        selection: DashRepresentationSelection,
        requestContext: AuthorizedMediaRequestContext?
    ): QueueTask {
        require(record.authorizationConfirmed)
        require(record.mimeType == com.rain.browser.data.DASH_MEDIA_MIME_TYPE)
        require(record.url == videoRepository.redactedSourceReference(sourceUrl))
        val encodedSelection = selection.encode()
        require(encodedSelection.length <= MAX_DASH_SELECTION_LENGTH)
        val task = queueRepository.enqueue(
            videoId = record.id,
            engine = QueueEngine.DASH,
            selectionFingerprint = sha256(encodedSelection),
            selectionData = encodedSelection,
            sourceFingerprint = sha256(record.url),
            stagingPath = "",
            finalPath = ""
        )
        if (task.state in RESUMABLE_QUEUE_STATES &&
            task.state != com.rain.browser.data.QueueTaskState.QUEUED
        ) {
            check(queueRepository.retry(task.taskId)) { "Unable to resume the DASH queue task." }
        }
        DownloadQueueRequestContextRegistry.putDash(
            record.id,
            DashQueueRequest(sourceUrl, userAgent, selection, requestContext)
        )
        scheduleQueue(context)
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
        private const val MAX_DASH_SELECTION_LENGTH = DashRepresentationSelection.MAX_ENCODED_LENGTH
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
            val audioRequest = DownloadQueueRequestContextRegistry.audio(videoId)
            val dashRequest = DownloadQueueRequestContextRegistry.dash(videoId)
            if (directRequest == null && hlsRequest == null && audioRequest == null && dashRequest == null) return false

            val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return false
            val storage = SqliteStorage(context.applicationContext)
            try {
                val videoRepository = VideoRepository(storage, File(moviesDirectory, "RAIN"))
                val queueRepository = DownloadQueueRepository(storage)
                val task = queueRepository.list().firstOrNull {
                    it.mediaId == videoId && it.state in RESUMABLE_QUEUE_STATES
                } ?: return false
                if (task.mediaType == QueueMediaType.AUDIO) {
                    val music = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: return false
                    val audioRepository = AudioRepository(storage, File(music, "RAIN"))
                    val audioRecord = audioRepository.get(videoId) ?: return false
                    if (audioRecord.status in setOf(AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE, AudioStatus.CANCELED, AudioStatus.FAILED, AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED)) {
                        if (audioRepository.resetForRetry(videoId) == null) return false
                    }
                    if (task.state != com.rain.browser.data.QueueTaskState.QUEUED && !queueRepository.retry(task.taskId)) return false
                    return runCatching { DownloadQueueJobService.schedule(context); true }.getOrDefault(false)
                }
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

        fun markAudioPlayerReady(context: Context, audioId: String) {
            val musicDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: return
            val storage = SqliteStorage(context.applicationContext)
            try {
                val audioRepository = AudioRepository(storage, File(musicDirectory, "RAIN"))
                if (audioRepository.get(audioId)?.status != AudioStatus.READY) return
                DownloadQueueRepository(storage).list().filter {
                    it.mediaType == QueueMediaType.AUDIO && it.mediaId == audioId
                }.forEach { task ->
                    DownloadQueueRepository(storage).markReadyAfterPlayerValidation(task.taskId, task.generation)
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
                val musicDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                val audioRepository = musicDirectory?.let { AudioRepository(storage, File(it, "RAIN")) }
                val pendingAudioIds = audioRepository?.list(AudioStatus.PENDING_PLAYER_VALIDATION)?.mapTo(mutableSetOf()) { it.id }.orEmpty()
                val readyAudioIds = audioRepository?.list(AudioStatus.READY)?.mapTo(mutableSetOf()) { it.id }.orEmpty()
                val pendingIds = videoRepository.list(com.rain.browser.data.VideoStatus.PENDING_PLAYER_VALIDATION)
                    .mapTo(mutableSetOf()) { it.id }
                val readyIds = videoRepository.list(com.rain.browser.data.VideoStatus.READY)
                    .mapTo(mutableSetOf()) { it.id }
                if (pendingIds.isEmpty() && readyIds.isEmpty() && pendingAudioIds.isEmpty() && readyAudioIds.isEmpty()) return
                val queueRepository = DownloadQueueRepository(storage)
                queueRepository.list().forEach { task ->
                    if (task.mediaType == QueueMediaType.AUDIO) {
                        when (task.mediaId) {
                            in pendingAudioIds -> queueRepository.markPendingPlayerValidation(task.taskId, task.generation)
                            in readyAudioIds -> queueRepository.markReadyAfterPlayerValidation(task.taskId, task.generation)
                        }
                    } else {
                        when (task.mediaId) {
                            in pendingIds -> queueRepository.markPendingPlayerValidation(task.taskId, task.generation)
                            in readyIds -> queueRepository.markReadyAfterPlayerValidation(task.taskId, task.generation)
                        }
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
                val musicDirectory = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                val audioRepository = musicDirectory?.let { AudioRepository(storage, File(it, "RAIN")) }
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
                    val hasRequestContext = if (task.mediaType == QueueMediaType.AUDIO) {
                        DownloadQueueRequestContextRegistry.audio(task.mediaId) != null
                    } else when (task.engine) {
                        QueueEngine.DIRECT -> DownloadQueueRequestContextRegistry.direct(task.mediaId) != null
                        QueueEngine.HLS -> DownloadQueueRequestContextRegistry.hls(task.mediaId) != null
                        QueueEngine.DASH -> DownloadQueueRequestContextRegistry.dash(task.mediaId) != null
                        QueueEngine.AUDIO -> false
                    }
                    if (hasRequestContext) return@forEach

                    val current = queueRepository.get(task.taskId) ?: return@forEach
                    if (task.mediaType == QueueMediaType.AUDIO) {
                        val audio = audioRepository?.get(task.mediaId) ?: run {
                            queueRepository.transition(current.taskId, current.state, com.rain.browser.data.QueueTaskState.FAILED, current.generation, safeErrorCode = "AUDIO_RECORD_MISSING")
                            return@forEach
                        }
                        when (audio.status) {
                            AudioStatus.READY -> { queueRepository.markReadyAfterPlayerValidation(task.taskId, current.generation); return@forEach }
                            AudioStatus.PENDING_PLAYER_VALIDATION -> { queueRepository.markPendingPlayerValidation(task.taskId, current.generation); return@forEach }
                            AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED -> Unit
                            else -> audioRepository.markNeedsAuthorization(audio.id)
                        }
                        val latest = queueRepository.get(task.taskId) ?: return@forEach
                        if (latest.state != com.rain.browser.data.QueueTaskState.NEEDS_AUTHORIZATION) {
                            queueRepository.transition(latest.taskId, latest.state, com.rain.browser.data.QueueTaskState.NEEDS_AUTHORIZATION, latest.generation, safeErrorCode = "PROCESS_RESTART_AUTH_REQUIRED")
                        }
                        return@forEach
                    }
                    val record = videoRepository.get(task.mediaId) ?: return@forEach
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
                            QueueEngine.DIRECT, QueueEngine.DASH -> videoRepository.markNeedsAuthorization(record.id)
                            QueueEngine.AUDIO -> Unit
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

internal data class AudioQueueRequest(
    val sourceUrl: String,
    val userAgent: String,
    val requestContext: AuthorizedMediaRequestContext?
)

internal data class DashQueueRequest(
    val sourceUrl: String,
    val userAgent: String,
    val selection: DashRepresentationSelection,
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
    private val audioRequests = ConcurrentHashMap<String, AudioQueueRequest>()
    private val dashRequests = ConcurrentHashMap<String, DashQueueRequest>()

    fun putDirect(videoId: String, request: DirectQueueRequest) {
        hlsRequests.remove(videoId)
        audioRequests.remove(videoId)
        dashRequests.remove(videoId)
        directRequests[videoId] = request
    }

    fun putHls(videoId: String, request: HlsQueueRequest) {
        directRequests.remove(videoId)
        audioRequests.remove(videoId)
        dashRequests.remove(videoId)
        hlsRequests[videoId] = request
    }

    fun putAudio(audioId: String, request: AudioQueueRequest) {
        directRequests.remove(audioId)
        hlsRequests.remove(audioId)
        dashRequests.remove(audioId)
        audioRequests[audioId] = request
    }

    fun putDash(mediaId: String, request: DashQueueRequest) {
        directRequests.remove(mediaId)
        hlsRequests.remove(mediaId)
        audioRequests.remove(mediaId)
        dashRequests[mediaId] = request
    }

    fun dash(mediaId: String): DashQueueRequest? = dashRequests[mediaId]
    fun audio(audioId: String): AudioQueueRequest? = audioRequests[audioId]
    fun direct(videoId: String): DirectQueueRequest? = directRequests[videoId]
    fun hls(videoId: String): HlsQueueRequest? = hlsRequests[videoId]

    fun remove(videoId: String) {
        directRequests.remove(videoId)
        hlsRequests.remove(videoId)
        audioRequests.remove(videoId)
        dashRequests.remove(videoId)
    }

    fun clear() {
        directRequests.clear()
        hlsRequests.clear()
        audioRequests.clear()
        dashRequests.clear()
    }
}
