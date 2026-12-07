package com.rain.browser.downloads

import android.app.job.JobScheduler
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Environment
import java.io.File
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRepository

/** Applies queue-wide notification actions before stopping the active UIDT batch. */
class DownloadQueueNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in setOf(
                ACTION_PAUSE_QUEUE, ACTION_CANCEL_QUEUE, ACTION_PAUSE_TASK, ACTION_CANCEL_TASK
            )
        ) return

        val taskId = intent.getStringExtra(EXTRA_TASK_ID)
        val pendingResult = goAsync()
        Thread {
            val storage = SqliteStorage(context.applicationContext)
            try {
                val repository = DownloadQueueRepository(storage)
                val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                val videoRepository = moviesDirectory?.let {
                    VideoRepository(storage, File(it, "RAIN"))
                }
                val cancel = action == ACTION_CANCEL_QUEUE || action == ACTION_CANCEL_TASK
                val targets = repository.list().filter { taskId == null || it.taskId == taskId }
                targets.forEach { task ->
                    val latest = repository.get(task.taskId) ?: return@forEach
                    val next = when (latest.state) {
                        QueueTaskState.QUEUED,
                        QueueTaskState.SCHEDULED,
                        QueueTaskState.WAITING_FOR_NETWORK,
                        QueueTaskState.NEEDS_AUTHORIZATION,
                        QueueTaskState.RETRY_WAIT,
                        QueueTaskState.PAUSED_STORAGE -> if (cancel) QueueTaskState.CANCELED else QueueTaskState.PAUSED
                        QueueTaskState.RUNNING -> if (cancel) QueueTaskState.CANCELED else QueueTaskState.PAUSING
                        QueueTaskState.PAUSING -> if (cancel) QueueTaskState.CANCELED else null
                        QueueTaskState.VERIFYING -> if (cancel) QueueTaskState.CANCELED else QueueTaskState.PAUSED
                        QueueTaskState.PENDING_PLAYER_VALIDATION -> if (cancel) QueueTaskState.CANCELED else null
                        else -> null
                    } ?: return@forEach
                    repository.transition(
                        taskId = latest.taskId,
                        expectedState = latest.state,
                        nextState = next,
                        expectedGeneration = latest.generation,
                        safeErrorCode = if (cancel) "USER_CANCELED" else ""
                    )
                    if (cancel) {
                        videoRepository?.markQueueCanceled(task.videoId)
                        DownloadQueueRequestContextRegistry.remove(task.videoId)
                    } else if (latest.state != QueueTaskState.RUNNING) {
                        videoRepository?.markQueuePaused(task.videoId)
                    }
                    val activeTransferStopped = DownloadQueueJobService.stopActiveTransfer(task.videoId)
                    if (!cancel && latest.state == QueueTaskState.RUNNING && !activeTransferStopped) {
                        val current = repository.get(task.taskId)
                        if (current?.state == QueueTaskState.PAUSING &&
                            repository.transition(
                                task.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED,
                                current.generation
                            )
                        ) {
                            videoRepository?.markQueuePaused(task.videoId)
                        }
                    }
                }
            } catch (_: Exception) {
                // A notification action must not crash the Android system process.
            } finally {
                if (taskId == null) {
                    runCatching {
                        context.getSystemService(JobScheduler::class.java)
                            ?.cancel(DownloadQueueJobService.JOB_ID)
                    }
                }
                storage.close()
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        const val ACTION_PAUSE_QUEUE = "com.rain.browser.action.PAUSE_DOWNLOAD_QUEUE"
        const val ACTION_CANCEL_QUEUE = "com.rain.browser.action.CANCEL_DOWNLOAD_QUEUE"
        const val ACTION_PAUSE_TASK = "com.rain.browser.action.PAUSE_DOWNLOAD_TASK"
        const val ACTION_CANCEL_TASK = "com.rain.browser.action.CANCEL_DOWNLOAD_TASK"
        const val EXTRA_TASK_ID = "extra_download_queue_task_id"
    }
}
