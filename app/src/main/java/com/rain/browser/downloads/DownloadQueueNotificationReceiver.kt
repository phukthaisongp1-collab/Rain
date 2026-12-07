package com.rain.browser.downloads

import android.app.JobScheduler
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage

/** Applies queue-wide notification actions before stopping the active UIDT batch. */
class DownloadQueueNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != ACTION_PAUSE_QUEUE && action != ACTION_CANCEL_QUEUE) return

        val pendingResult = goAsync()
        Thread {
            val storage = SqliteStorage(context.applicationContext)
            try {
                val repository = DownloadQueueRepository(storage)
                val cancel = action == ACTION_CANCEL_QUEUE
                repository.list().forEach { task ->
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
                        QueueTaskState.VERIFYING -> if (cancel) QueueTaskState.CANCELED else null
                        else -> null
                    } ?: return@forEach
                    repository.transition(
                        taskId = latest.taskId,
                        expectedState = latest.state,
                        nextState = next,
                        expectedGeneration = latest.generation,
                        safeErrorCode = if (cancel) "USER_CANCELED" else ""
                    )
                    if (cancel) DownloadQueueRequestContextRegistry.remove(task.videoId)
                }
            } catch (_: Exception) {
                // A notification action must not crash the Android system process.
            } finally {
                runCatching {
                    context.getSystemService(JobScheduler::class.java)
                        ?.cancel(DownloadQueueJobService.JOB_ID)
                }
                storage.close()
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        const val ACTION_PAUSE_QUEUE = "com.rain.browser.action.PAUSE_DOWNLOAD_QUEUE"
        const val ACTION_CANCEL_QUEUE = "com.rain.browser.action.CANCEL_DOWNLOAD_QUEUE"
    }
}
