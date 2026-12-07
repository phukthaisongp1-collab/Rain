package com.rain.browser.downloads

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueEngine
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadQueueNotificationReceiverTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var videoRepository: VideoRepository
    private lateinit var queueRepository: DownloadQueueRepository
    private lateinit var receiver: DownloadQueueNotificationReceiver

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        val movies = context.getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES)!!
        videoRepository = VideoRepository(storage, File(movies, "RAIN"))
        queueRepository = DownloadQueueRepository(storage)
        receiver = DownloadQueueNotificationReceiver()
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun pauseNotificationPersistsPausedQueueAndLibraryState() {
        val record = createRecord("pause-video")
        val task = createTask(record.id)

        receiver.onReceive(
            context,
            Intent(context, DownloadQueueNotificationReceiver::class.java)
                .setAction(DownloadQueueNotificationReceiver.ACTION_PAUSE_QUEUE)
        )

        awaitState(task.taskId, QueueTaskState.PAUSED)
        assertEquals(VideoStatus.PAUSED, videoRepository.get(record.id)?.status)
    }

    @Test
    fun taskScopedPauseLeavesOtherQueueItemsRunning() {
        val first = createRecord("task-pause-one")
        val second = createRecord("task-pause-two")
        val firstTask = createTask(first.id)
        val secondTask = createTask(second.id)

        assertEquals(true, DownloadQueueManager.pauseTask(context, first.id))

        awaitState(firstTask.taskId, QueueTaskState.PAUSED)
        assertEquals(QueueTaskState.QUEUED, queueRepository.get(secondTask.taskId)?.state)
        assertEquals(VideoStatus.PAUSED, videoRepository.get(first.id)?.status)
        assertEquals(VideoStatus.QUEUED, videoRepository.get(second.id)?.status)
    }

    @Test
    fun taskScopedCancelLeavesOtherQueueItemsQueued() {
        val first = createRecord("task-cancel-one")
        val second = createRecord("task-cancel-two")
        val firstTask = createTask(first.id)
        val secondTask = createTask(second.id)

        assertEquals(true, DownloadQueueManager.cancelTask(context, first.id))

        awaitState(firstTask.taskId, QueueTaskState.CANCELED)
        assertEquals(QueueTaskState.QUEUED, queueRepository.get(secondTask.taskId)?.state)
        assertEquals(VideoStatus.CANCELED, videoRepository.get(first.id)?.status)
        assertEquals(VideoStatus.QUEUED, videoRepository.get(second.id)?.status)
    }

    @Test
    fun cancelNotificationWinsForRunningTaskAndUpdatesLibraryState() {
        val record = createRecord("cancel-video")
        val task = createTask(record.id)
        assertNotNull(queueRepository.claimNext("worker-1", LEASE_MS, NOW))

        receiver.onReceive(
            context,
            Intent(context, DownloadQueueNotificationReceiver::class.java)
                .setAction(DownloadQueueNotificationReceiver.ACTION_CANCEL_QUEUE)
        )

        awaitState(task.taskId, QueueTaskState.CANCELED)
        assertEquals(VideoStatus.CANCELED, videoRepository.get(record.id)?.status)
    }

    private fun createRecord(idHint: String) = videoRepository.enqueue(
        url = "https://media.example/$idHint.mp4?rain_source=${idHint.hashCode().toString().padStart(64, '0')}",
        title = idHint,
        mimeType = "video/mp4",
        userConfirmedPermission = true,
        now = NOW
    )

    private fun createTask(videoId: String) = queueRepository.enqueue(
        videoId = videoId,
        engine = QueueEngine.DIRECT,
        selectionFingerprint = DownloadQueueManager.sha256("direct"),
        selectionData = "",
        sourceFingerprint = DownloadQueueManager.sha256(videoId),
        stagingPath = "",
        finalPath = "",
        now = NOW
    )

    private fun awaitState(taskId: String, expected: QueueTaskState) {
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline) {
            if (queueRepository.get(taskId)?.state == expected) return
            Thread.sleep(10L)
        }
        assertEquals(expected, queueRepository.get(taskId)?.state)
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
        const val NOW = 1_000_000L
        const val LEASE_MS = 30_000L
    }
}
