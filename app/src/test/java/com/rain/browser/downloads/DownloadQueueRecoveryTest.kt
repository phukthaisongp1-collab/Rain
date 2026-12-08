package com.rain.browser.downloads

import android.app.job.JobScheduler
import android.content.Context
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.DownloadQueueRepository
import com.rain.browser.data.QueueMediaType
import com.rain.browser.data.QueueEngine
import com.rain.browser.data.QueueTaskState
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private lateinit var audioRepository: AudioRepository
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
        val musicDirectory = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)!!
        audioRepository = AudioRepository(storage, File(musicDirectory, "RAIN"))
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
    fun processRestartRequiresFreshAuthorizationForAudioAndDash() {
        val audioRecord = audioRepository.enqueue(
            sourceUrl = "https://media.example/audio.mp3?token=audio-private",
            title = "Interrupted Audio",
            mimeType = "audio/mpeg",
            userConfirmedPermission = true,
            now = NOW
        )
        val dashUrl = "https://media.example/manifest.mpd?token=dash-private"
        val dashRecord = videoRepository.enqueue(
            url = videoRepository.redactedSourceReference(dashUrl),
            title = "Interrupted DASH",
            mimeType = com.rain.browser.data.DASH_MEDIA_MIME_TYPE,
            userConfirmedPermission = true,
            now = NOW
        )
        val audioTask = queueRepository.enqueue(
            videoId = audioRecord.id,
            engine = QueueEngine.AUDIO,
            selectionFingerprint = DownloadQueueManager.sha256("direct-audio-v1"),
            selectionData = "",
            sourceFingerprint = DownloadQueueManager.sha256(audioRecord.sourceReference),
            stagingPath = "",
            finalPath = "",
            mediaType = QueueMediaType.AUDIO,
            mediaId = audioRecord.id,
            now = NOW
        )
        val dashTask = enqueueTask(dashRecord.id, QueueEngine.DASH)

        assertNotNull(queueRepository.claimNext("previous-process", LEASE_MS, NOW))
        assertNotNull(queueRepository.claimNext("previous-process", LEASE_MS, NOW))

        DownloadQueueManager.reconcileInterruptedTasks(context)

        assertEquals(QueueTaskState.NEEDS_AUTHORIZATION, queueRepository.get(audioTask.taskId)?.state)
        assertEquals(QueueTaskState.NEEDS_AUTHORIZATION, queueRepository.get(dashTask.taskId)?.state)
        assertEquals(AudioStatus.NEEDS_AUTHORIZATION, audioRepository.get(audioRecord.id)?.status)
        assertEquals(VideoStatus.NEEDS_AUTHORIZATION, videoRepository.get(dashRecord.id)?.status)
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

    @Test
    fun directAndHlsKeepRawUrlsAndCredentialsOutOfPersistentQueueDatabase() {
        val directUrl = "https://media.example/direct.mp4?token=direct-db-secret&expires=111"
        val hlsUrl = "https://media.example/master.m3u8?token=hls-db-secret&expires=222"
        val directCookie = "session=direct-cookie-secret"
        val hlsCookie = "session=hls-cookie-secret"
        val directAuthorization = "Bearer direct-auth-secret"
        val hlsAuthorization = "Bearer hls-auth-secret"

        val directRecord = videoRepository.enqueue(
            url = videoRepository.redactedSourceReference(directUrl),
            title = "Direct security audit",
            mimeType = "video/mp4",
            userConfirmedPermission = true,
            now = NOW
        )
        val hlsRecord = videoRepository.enqueue(
            url = videoRepository.redactedSourceReference(hlsUrl),
            title = "HLS security audit",
            mimeType = com.rain.browser.data.HLS_MEDIA_MIME_TYPE,
            userConfirmedPermission = true,
            now = NOW
        )
        val directContext = AuthorizedMediaRequestContext.create(
            pageUrl = "https://page.example/watch",
            mediaUrl = directUrl,
            candidateFingerprint = "direct-candidate",
            tabId = "direct-tab",
            cookieHeader = directCookie,
            observedRequestUrl = directUrl,
            observedAuthorization = directAuthorization,
            nowMillis = NOW
        )
        val hlsContext = AuthorizedMediaRequestContext.create(
            pageUrl = "https://page.example/watch",
            mediaUrl = hlsUrl,
            candidateFingerprint = "hls-candidate",
            tabId = "hls-tab",
            cookieHeader = hlsCookie,
            observedRequestUrl = hlsUrl,
            observedAuthorization = hlsAuthorization,
            nowMillis = NOW
        )

        var scheduleRequests = 0
        val manager = DownloadQueueManager(
            context,
            storage,
            videoRepository,
            queueRepository,
            scheduleQueue = { scheduleRequests += 1 }
        )
        manager.enqueueDirect(directRecord, directUrl, "RAIN-Test-Agent", directContext)
        manager.enqueueHls(hlsRecord, hlsUrl, null, hlsContext)

        val tasks = queueRepository.list()
        assertEquals(setOf(QueueEngine.DIRECT, QueueEngine.HLS), tasks.map { it.engine }.toSet())
        assertEquals(2, tasks.size)
        assertEquals(2, scheduleRequests)

        val persistedRows = storage.query("videos") + storage.query("queue_tasks")
        val secretValues = listOf(
            "direct-db-secret",
            "hls-db-secret",
            "direct-cookie-secret",
            "hls-cookie-secret",
            "direct-auth-secret",
            "hls-auth-secret",
            "token=",
            "expires="
        )
        assertFalse(
            "Raw signed URLs, cookies and authorization values must not be persisted",
            persistedRows.flatMap { it.values }.any { value ->
                secretValues.any(value::contains)
            }
        )
        assertEquals(
            "https://media.example/direct.mp4?rain_source=" +
                DownloadQueueManager.sha256(directUrl),
            videoRepository.get(directRecord.id)?.url
        )
        assertEquals(
            "https://media.example/master.m3u8?rain_source=" +
                DownloadQueueManager.sha256(hlsUrl),
            videoRepository.get(hlsRecord.id)?.url
        )

        assertEquals(directUrl, DownloadQueueRequestContextRegistry.direct(directRecord.id)?.sourceUrl)
        assertEquals(hlsUrl, DownloadQueueRequestContextRegistry.hls(hlsRecord.id)?.sourceUrl)
        assertEquals(directCookie, directContext.headersFor(directUrl, nowMillis = NOW)["Cookie"])
        assertEquals(directAuthorization, directContext.headersFor(directUrl, nowMillis = NOW)["Authorization"])
        assertEquals(hlsCookie, hlsContext.headersFor(hlsUrl, nowMillis = NOW)["Cookie"])
        assertEquals(hlsAuthorization, hlsContext.headersFor(hlsUrl, nowMillis = NOW)["Authorization"])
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
