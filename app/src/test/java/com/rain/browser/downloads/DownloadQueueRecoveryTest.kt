package com.rain.browser.downloads

import android.app.job.JobScheduler
import android.content.Context
import android.os.Environment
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadQueueRecoveryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var videoRepository: VideoRepository
    private lateinit var queueRepository: DownloadQueueRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DownloadQueueJobService.cancel(context)
        DownloadQueueRequestContextRegistry.clear()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        val moviesDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)!!
        videoRepository = VideoRepository(storage, File(moviesDirectory, "RAIN"))
        queueRepository = DownloadQueueRepository(storage)
    }

    @After
    fun tearDown() {
        DownloadQueueJobService.cancel(context)
        DownloadQueueRequestContextRegistry.clear()
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun processRestartRequiresFreshAuthorizationWithoutSchedulingUidt() {
        val directRecord = videoRepository.enqueue(
            url = "https://media.example/direct.mp4",
            title = "Interrupted Direct",
            mimeType = "video/mp4",
            userConfirmedPermission = true,
            now = NOW
        )
        val hlsRecord = videoRepository.enqueue(
            url = "https://media.example/master.m3u8",
            title = "Interrupted HLS",
            mimeType = com.rain.browser.data.HLS_MEDIA_MIME_TYPE,
            userConfirmedPermission = true,
            now = NOW
        )
        val directTask = enqueueTask(directRecord.id, QueueEngine.DIRECT)
        val hlsTask = enqueueTask(hlsRecord.id, QueueEngine.HLS)

        assertNotNull(queueRepository.claimNext("previous-process", LEASE_MS, NOW))

        DownloadQueueManager.reconcileInterruptedTasks(context)

        assertEquals(QueueTaskState.NEEDS_AUTHORIZATION, queueRepository.get(directTask.taskId)?.state)
        assertEquals(QueueTaskState.NEEDS_AUTHORIZATION, queueRepository.get(hlsTask.taskId)?.state)
        assertEquals(VideoStatus.NEEDS_AUTHORIZATION, videoRepository.get(directRecord.id)?.status)
        assertEquals(VideoStatus.NEEDS_AUTHORIZATION, videoRepository.get(hlsRecord.id)?.status)
        assertNull(context.getSystemService(JobScheduler::class.java)?.getPendingJob(DownloadQueueJobService.JOB_ID))
    }

    @Test
    fun hlsReauthorizationRetriesExistingQueueTask() {
        val sourceUrl = "https://media.example/retry-master.m3u8"
        val record = videoRepository.enqueue(
            url = videoRepository.redactedSourceReference(sourceUrl),
            title = "Retry HLS",
            mimeType = com.rain.browser.data.HLS_MEDIA_MIME_TYPE,
            userConfirmedPermission = true,
            now = NOW
        )
        val task = enqueueTask(record.id, QueueEngine.HLS)
        assertNotNull(videoRepository.markHlsNeedsAuthorization(record.id, now = NOW + 1L))
        assertEquals(
            true,
            queueRepository.transition(
                taskId = task.taskId,
                expectedState = QueueTaskState.QUEUED,
                nextState = QueueTaskState.NEEDS_AUTHORIZATION,
                expectedGeneration = task.generation,
                safeErrorCode = "AUTHORIZATION_REQUIRED",
                now = NOW + 1L
            )
        )
        val reauthorizedRecord = videoRepository.resetForRetry(record.id, now = NOW + 2L)
            ?: throw AssertionError("Expected HLS record to reset for a fresh authorization.")

        var scheduleRequests = 0
        DownloadQueueManager(
            context,
            storage,
            videoRepository,
            queueRepository,
            scheduleQueue = { scheduleRequests += 1 }
        ).enqueueHls(
            record = reauthorizedRecord,
            sourceUrl = sourceUrl,
            selection = null,
            requestContext = null
        )

        assertEquals(QueueTaskState.QUEUED, queueRepository.get(task.taskId)?.state)
        assertEquals(1, scheduleRequests)
        assertNull(context.getSystemService(JobScheduler::class.java)?.getPendingJob(DownloadQueueJobService.JOB_ID))
    }

    private fun enqueueTask(videoId: String, engine: QueueEngine) = queueRepository.enqueue(
        videoId = videoId,
        engine = engine,
        selectionFingerprint = DownloadQueueManager.sha256(if (engine == QueueEngine.HLS) "" else "direct-video-v1"),
        selectionData = "",
        sourceFingerprint = DownloadQueueManager.sha256(videoRepository.get(videoId)!!.url),
        stagingPath = "",
        finalPath = "",
        now = NOW
    )

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
        const val NOW = 2_000_000L
        const val LEASE_MS = 30_000L
    }
}
