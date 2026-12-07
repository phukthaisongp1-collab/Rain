package com.rain.browser.downloads

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Environment
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File

/**
 * Stops persisted RAIN video transfers after a device reboot.
 * The user is offered an explicit resume action when RAIN is opened.
 */
class VideoDownloadBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        Thread {
            try {
                val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: run {
                        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                            .edit()
                            .putStringSet(PENDING_RESUME_IDS, emptySet())
                            .commit()
                        return@Thread
                    }
                val managedDirectory = File(moviesDirectory, "RAIN")
                val storage = SqliteStorage(context)
                try {
                    val repository = VideoRepository(storage, managedDirectory)
                    val coordinator = VideoDownloadCoordinator(context, repository, managedDirectory)
                    val interruptedIds = mutableSetOf<String>()

                    repository.list().filter { it.status in ACTIVE_STATUSES }.forEach { record ->
                        val stopped = when {
                            record.mimeType == HLS_MEDIA_MIME_TYPE ->
                                repository.markHlsNeedsAuthorization(record.id)
                            record.downloadId == null ->
                                repository.markNeedsAuthorization(record.id)
                            else -> {
                                coordinator.cancel(record.id)
                                repository.get(record.id)?.takeIf { it.status == VideoStatus.CANCELED }
                            }
                        }
                        if (stopped?.status in setOf(VideoStatus.CANCELED, VideoStatus.NEEDS_AUTHORIZATION)) {
                            interruptedIds += record.id
                        }
                    }

                    val queueRepository = DownloadQueueRepository(storage)
                    queueRepository.list(
                        setOf(
                            QueueTaskState.QUEUED,
                            QueueTaskState.SCHEDULED,
                            QueueTaskState.RUNNING,
                            QueueTaskState.PAUSING,
                            QueueTaskState.RETRY_WAIT,
                            QueueTaskState.WAITING_FOR_NETWORK,
                            QueueTaskState.VERIFYING
                        )
                    ).forEach { task ->
                        val current = queueRepository.get(task.taskId) ?: return@forEach
                        val video = repository.get(task.videoId)
                        if (video != null &&
                            video.status !in setOf(VideoStatus.PENDING_PLAYER_VALIDATION, VideoStatus.READY)
                        ) {
                            if (task.engine == com.rain.browser.data.QueueEngine.HLS) {
                                repository.markHlsNeedsAuthorization(video.id)
                            } else {
                                repository.markNeedsAuthorization(video.id)
                            }
                            queueRepository.transition(
                                taskId = task.taskId,
                                expectedState = current.state,
                                nextState = QueueTaskState.NEEDS_AUTHORIZATION,
                                expectedGeneration = current.generation,
                                safeErrorCode = "REBOOT_AUTH_REQUIRED"
                            )
                            interruptedIds += task.videoId
                        }
                    }

                    val persisted = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                        .edit()
                        .putStringSet(PENDING_RESUME_IDS, interruptedIds)
                        .commit()
                    check(persisted) { "Unable to persist reboot recovery state." }
                } finally {
                    storage.close()
                }
            } catch (_: Exception) {
                // Boot reconciliation must not interrupt Android startup.
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        const val PREFERENCES = "rain_offline_video_boot_state"
        const val PENDING_RESUME_IDS = "pending_resume_ids"
        val ACTIVE_STATUSES = setOf(
            VideoStatus.QUEUED,
            VideoStatus.DOWNLOADING,
            VideoStatus.VERIFYING
        )
    }
}
