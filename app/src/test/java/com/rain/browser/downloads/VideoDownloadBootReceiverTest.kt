package com.rain.browser.downloads

import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.QueueEngine
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoDownloadBootReceiverTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var videoRepository: VideoRepository
    private lateinit var queueRepository: DownloadQueueRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        val movies = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)!!
        videoRepository = VideoRepository(storage, File(movies, "RAIN"))
        queueRepository = DownloadQueueRepository(storage)
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun rebootRequiresFreshAuthorizationAndDoesNotScheduleUidtAutomatically() {
        val record = videoRepository.enqueue(
            url = "https://media.example/master.m3u8",
            title = "Interrupted HLS",
            mimeType = HLS_MEDIA_MIME_TYPE,
            userConfirmedPermission = true,
            now = NOW
        )
        val task = queueRepository.enqueue(
            videoId = record.id,
            engine = QueueEngine.HLS,
            selectionFingerprint = DownloadQueueManager.sha256("selection"),
            selectionData = "safe-selection",
            sourceFingerprint = DownloadQueueManager.sha256("source"),
            stagingPath = "",
            finalPath = "",
            now = NOW
        )

        context.sendBroadcast(
            Intent(context, VideoDownloadBootReceiver::class.java)
                .setAction(Intent.ACTION_BOOT_COMPLETED)
        )

        awaitState(task.taskId, QueueTaskState.NEEDS_AUTHORIZATION)
        assertEquals(VideoStatus.NEEDS_AUTHORIZATION, videoRepository.get(record.id)?.status)
        val pendingJob = context.getSystemService(JobScheduler::class.java)
            ?.getPendingJob(DownloadQueueJobService.JOB_ID)
        assertEquals(null, pendingJob)
        val preferences = context.getSharedPreferences(
            VideoDownloadBootReceiver.PREFERENCES,
            Context.MODE_PRIVATE
        )
        val deadline = System.currentTimeMillis() + 3_000L
        var interruptedIds = emptySet<String>()
        while (System.currentTimeMillis() < deadline) {
            interruptedIds = preferences.getStringSet(
                VideoDownloadBootReceiver.PENDING_RESUME_IDS, emptySet()
            ).orEmpty()
            if (record.id in interruptedIds) break
            Thread.sleep(10L)
        }
        assertTrue(record.id in interruptedIds)
    }

    private fun awaitState(taskId: String, expected: QueueTaskState) {
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).runOneTask()
            if (queueRepository.get(taskId)?.state == expected) {
                shadowOf(Looper.getMainLooper()).runOneTask()
                return
            }
            Thread.sleep(10L)
        }
        shadowOf(Looper.getMainLooper()).runOneTask()
        assertEquals(expected, queueRepository.get(taskId)?.state)
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
        const val NOW = 1_000_000L
    }
}
