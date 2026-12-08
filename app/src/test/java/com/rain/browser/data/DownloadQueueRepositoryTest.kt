package com.rain.browser.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadQueueRepositoryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: DownloadQueueRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        repository = DownloadQueueRepository(storage)
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun enqueueDeduplicatesSameActiveCandidateAndSelection() {
        val first = enqueue("video-1", "a")
        val duplicate = enqueue("video-1", "a")

        assertEquals(first.taskId, duplicate.taskId)
        assertEquals(1, repository.list().size)
    }

    @Test
    fun oneVideoCannotHaveTwoActiveTasksWithDifferentSelections() {
        enqueue("video-1", "a")

        org.junit.Assert.assertThrows(IllegalStateException::class.java) {
            enqueue("video-1", "b", QueueEngine.HLS)
        }
        assertEquals(1, repository.list().size)
    }

    @Test
    fun queueEnforcesTwoGlobalActiveLeasesAcrossEngines() {
        enqueue("direct-1", "a", QueueEngine.DIRECT)
        enqueue("hls-1", "b", QueueEngine.HLS)
        enqueue("direct-2", "c", QueueEngine.DIRECT)

        val first = repository.claimNext("worker-1", LEASE_MS, NOW)
        val second = repository.claimNext("worker-2", LEASE_MS, NOW)
        val third = repository.claimNext("worker-3", LEASE_MS, NOW)

        assertNotNull(first)
        assertNotNull(second)
        assertNull(third)
        assertEquals(2, repository.list(setOf(QueueTaskState.RUNNING)).size)
    }

    @Test
    fun concurrentWorkersCannotExceedTwoGlobalActiveLeases() {
        repeat(8) { index ->
            enqueue(
                "concurrent-video-$index",
                index.toString(16),
                if (index % 2 == 0) QueueEngine.DIRECT else QueueEngine.HLS
            )
        }

        val workerCount = 8
        val startGate = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(workerCount)
        try {
            val claims = (1..workerCount).map { index ->
                executor.submit<QueueTask?> {
                    startGate.await()
                    repository.claimNext("concurrent-worker-$index", LEASE_MS, NOW)
                }
            }
            startGate.countDown()

            val claimed = claims.map { it.get(10, TimeUnit.SECONDS) }.filterNotNull()

            assertEquals(2, claimed.size)
            assertEquals(2, repository.list(setOf(QueueTaskState.RUNNING)).size)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun claimNextPreservesInsertionOrderWhenCreatedAtTimestampsMatch() {
        val first = enqueue("direct-first", "a", QueueEngine.DIRECT)
        val second = enqueue("hls-second", "b", QueueEngine.HLS)
        val third = enqueue("direct-third", "c", QueueEngine.DIRECT)

        assertEquals(
            listOf(first.taskId, second.taskId, third.taskId),
            repository.list().map { it.taskId }
        )

        val firstLease = repository.claimNext("worker-1", LEASE_MS, NOW)
        val secondLease = repository.claimNext("worker-2", LEASE_MS, NOW)

        assertEquals(first.taskId, firstLease?.taskId)
        assertEquals(second.taskId, secondLease?.taskId)
        assertNull(repository.claimNext("worker-3", LEASE_MS, NOW))

        assertTrue(repository.transition(
            first.taskId, QueueTaskState.RUNNING, QueueTaskState.PAUSED,
            firstLease!!.generation, workerId = "worker-1", now = NOW + 1
        ))
        assertEquals(third.taskId, repository.claimNext("worker-3", LEASE_MS, NOW + 2)?.taskId)
    }

    @Test
    fun compareAndSetRejectsLateProgressAfterCancellation() {
        val task = enqueue("video-1", "a")
        val claimed = repository.claimNext("worker-1", LEASE_MS, NOW)!!

        assertTrue(repository.checkpoint(task.taskId, "worker-1", claimed.generation, 128, 2, now = NOW + 1))
        assertTrue(
            repository.transition(
                task.taskId,
                QueueTaskState.RUNNING,
                QueueTaskState.CANCELED,
                claimed.generation,
                now = NOW + 2
            )
        )
        assertFalse(repository.checkpoint(task.taskId, "worker-1", claimed.generation, 256, 3, now = NOW + 3))
        assertEquals(128L, repository.get(task.taskId)?.bytesCheckpoint)
    }

    @Test
    fun explicitRetryIncrementsGenerationAndRejectsOldWorkerCallbacks() {
        val task = enqueue("video-1", "a")
        val firstLease = repository.claimNext("worker-1", LEASE_MS, NOW)!!
        assertTrue(
            repository.transition(
                task.taskId,
                QueueTaskState.RUNNING,
                QueueTaskState.FAILED,
                firstLease.generation,
                safeErrorCode = "NETWORK_ERROR",
                workerId = "worker-1",
                now = NOW + 1
            )
        )

        assertTrue(repository.retry(task.taskId, NOW + 2))
        val secondLease = repository.claimNext("worker-2", LEASE_MS, NOW + 3)!!

        assertEquals(firstLease.generation + 1, secondLease.generation)
        assertFalse(repository.checkpoint(task.taskId, "worker-2", firstLease.generation, 512, 4, now = NOW + 4))
        assertTrue(repository.checkpoint(task.taskId, "worker-2", secondLease.generation, 256, 2, now = NOW + 5))
    }

    @Test
    fun expiredLeaseRejectsTransitionsFromPreviousWorker() {
        val task = enqueue("video-1", "a")
        val firstLease = repository.claimNext("worker-1", LEASE_MS, NOW)!!
        val secondLease = repository.claimNext("worker-2", LEASE_MS, NOW + LEASE_MS + 1)!!

        assertEquals(task.taskId, secondLease.taskId)
        assertFalse(
            repository.transition(
                task.taskId,
                QueueTaskState.RUNNING,
                QueueTaskState.FAILED,
                firstLease.generation,
                safeErrorCode = "STALE_CALLBACK",
                workerId = "worker-1",
                now = NOW + LEASE_MS + 2
            )
        )
        assertEquals(QueueTaskState.RUNNING, repository.get(task.taskId)?.state)
    }

    @Test
    fun pauseIsIdempotentAndRejectsLateProgressBeforeExplicitResume() {
        val task = enqueue("video-1", "a")
        val lease = repository.claimNext("worker-1", LEASE_MS, NOW)!!

        assertTrue(repository.transition(
            task.taskId, QueueTaskState.RUNNING, QueueTaskState.PAUSING,
            lease.generation, workerId = "worker-1", now = NOW + 1
        ))
        assertFalse(repository.checkpoint(
            task.taskId, "worker-1", lease.generation, 100, 1, now = NOW + 2
        ))
        assertTrue(repository.transition(
            task.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED,
            lease.generation, now = NOW + 3
        ))
        assertFalse(repository.transition(
            task.taskId, QueueTaskState.PAUSING, QueueTaskState.PAUSED,
            lease.generation, now = NOW + 4
        ))
        assertTrue(repository.retry(task.taskId, NOW + 5))
        assertEquals(QueueTaskState.QUEUED, repository.get(task.taskId)?.state)
    }

    @Test
    fun cancelWinsOverLateCompletionAndIsIdempotent() {
        val task = enqueue("video-1", "a")
        val lease = repository.claimNext("worker-1", LEASE_MS, NOW)!!

        assertTrue(repository.transition(
            task.taskId, QueueTaskState.RUNNING, QueueTaskState.CANCELED,
            lease.generation, safeErrorCode = "USER_CANCELED",
            workerId = "worker-1", now = NOW + 1
        ))
        assertFalse(repository.transition(
            task.taskId, QueueTaskState.RUNNING, QueueTaskState.FAILED,
            lease.generation, safeErrorCode = "LATE_FAILURE",
            workerId = "worker-1", now = NOW + 2
        ))
        assertFalse(repository.checkpoint(
            task.taskId, "worker-1", lease.generation, 100, 1, now = NOW + 3
        ))
        assertEquals(QueueTaskState.CANCELED, repository.get(task.taskId)?.state)
    }

    @Test
    fun queueCannotBecomeReadyBeforePlayerValidationGate() {
        val task = enqueue("video-1", "a")
        val lease = repository.claimNext("worker-1", LEASE_MS, NOW)!!

        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            repository.transition(
                task.taskId,
                QueueTaskState.RUNNING,
                QueueTaskState.READY,
                lease.generation,
                workerId = "worker-1",
                now = NOW + 1
            )
        }
        assertTrue(repository.transition(
            task.taskId,
            QueueTaskState.RUNNING,
            QueueTaskState.VERIFYING,
            lease.generation,
            workerId = "worker-1",
            now = NOW + 2
        ))
        assertTrue(repository.markPendingPlayerValidation(task.taskId, lease.generation, NOW + 3))
        assertEquals(QueueTaskState.PENDING_PLAYER_VALIDATION, repository.get(task.taskId)?.state)
        assertTrue(repository.markReadyAfterPlayerValidation(task.taskId, lease.generation, NOW + 4))
        assertEquals(QueueTaskState.READY, repository.get(task.taskId)?.state)
    }

    @Test
    fun freshUidtBatchRecoversInterruptedLeaseAndInvalidatesOldGeneration() {
        val task = enqueue("video-1", "a")
        val firstLease = repository.claimNext("worker-1", LEASE_MS, NOW)!!

        assertEquals(1, repository.recoverInterruptedTasks(NOW + 1))
        val recovered = repository.get(task.taskId)!!
        assertEquals(QueueTaskState.QUEUED, recovered.state)
        assertEquals(firstLease.generation + 1, recovered.generation)
        assertTrue(recovered.leaseOwner.isEmpty())

        val secondLease = repository.claimNext("worker-2", LEASE_MS, NOW + 2)!!
        assertFalse(repository.checkpoint(
            task.taskId, "worker-1", firstLease.generation, 100, 1, now = NOW + 3
        ))
        assertTrue(repository.checkpoint(
            task.taskId, "worker-2", secondLease.generation, 200, 2, now = NOW + 4
        ))
    }

    @Test
    fun expiredLeaseReturnsTaskToFifoQueueForRecovery() {
        val task = enqueue("video-1", "a")
        val firstGeneration = repository.claimNext("worker-1", LEASE_MS, NOW)!!.generation

        val recovered = repository.claimNext("worker-2", LEASE_MS, NOW + LEASE_MS + 1)

        assertNotNull(recovered)
        assertEquals(task.taskId, recovered?.taskId)
        assertEquals("worker-2", recovered?.leaseOwner)
        assertEquals(firstGeneration + 1L, recovered?.generation)
    }


    @Test
    fun audioAndVideoShareTheSameTwoWorkerLimitWithTypedOwnerKeys() {
        val video = enqueue("video-typed-1", "a", QueueEngine.DIRECT)
        val audio = repository.enqueue(
            videoId = "audio-typed-1",
            engine = QueueEngine.AUDIO,
            selectionFingerprint = "b".repeat(64),
            selectionData = "",
            sourceFingerprint = "c".repeat(64),
            stagingPath = "",
            finalPath = "",
            mediaType = QueueMediaType.AUDIO,
            mediaId = "audio-typed-1",
            now = NOW
        )
        enqueue("video-typed-2", "d", QueueEngine.HLS)
        enqueue("dash-typed-1", "e", QueueEngine.DASH)

        assertEquals(QueueMediaType.VIDEO, video.mediaType)
        assertEquals(QueueMediaType.AUDIO, audio.mediaType)
        assertEquals("audio-typed-1", audio.mediaId)
        assertEquals(
            setOf(QueueEngine.DIRECT, QueueEngine.AUDIO, QueueEngine.HLS, QueueEngine.DASH),
            repository.list().map { it.engine }.toSet()
        )
        assertEquals(2, listOf(
            repository.claimNext("mixed-worker-1", LEASE_MS, NOW),
            repository.claimNext("mixed-worker-2", LEASE_MS, NOW)
        ).filterNotNull().size)
        assertNull(repository.claimNext("mixed-worker-3", LEASE_MS, NOW))
        assertEquals(2, repository.list(setOf(QueueTaskState.RUNNING)).size)
    }

    private fun enqueue(
        videoId: String,
        fingerprint: String,
        engine: QueueEngine = QueueEngine.DIRECT
    ) = repository.enqueue(
        videoId = videoId,
        engine = engine,
        selectionFingerprint = fingerprint.repeat(64),
        selectionData = "",
        sourceFingerprint = fingerprint.reversed().repeat(64),
        stagingPath = "",
        finalPath = "",
        now = NOW
    )

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
        const val NOW = 1_000_000L
        const val LEASE_MS = 30_000L
    }
}
