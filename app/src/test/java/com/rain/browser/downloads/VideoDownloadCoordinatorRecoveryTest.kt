package com.rain.browser.downloads

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.data.Storage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoDownloadCoordinatorRecoveryTest {
    private class NoSpaceDirectory(path: String) : File(path) {
        override fun getUsableSpace(): Long = 0L
    }

    private class MemoryStorage : Storage {
        private val rows = mutableMapOf<String, LinkedHashMap<String, Map<String, String>>>()

        override fun get(table: String, id: String): Map<String, String>? =
            rows[table]?.get(id)?.plus("id" to id)

        override fun set(table: String, id: String, values: Map<String, String>) {
            rows.getOrPut(table) { linkedMapOf() }[id] = values
        }

        override fun query(
            table: String,
            selection: String?,
            selectionArgs: Array<String>,
            orderBy: String?,
            limit: Int?
        ): List<Map<String, String>> =
            rows[table].orEmpty().map { (id, values) -> values + ("id" to id) }
                .take(limit ?: Int.MAX_VALUE)

        override fun delete(table: String, id: String?): Int {
            val tableRows = rows[table] ?: return 0
            if (id == null) {
                val count = tableRows.size
                tableRows.clear()
                return count
            }
            return if (tableRows.remove(id) != null) 1 else 0
        }
    }

    @Test
    fun interruptedDirectTransferRequiresReauthorizationAfterCoordinatorRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = Files.createTempDirectory("rain-direct-process-restart").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val signedUrl = "https://media.example/video.mp4?token=must-not-persist"
            val record = repository.enqueue(
                url = repository.redactedSourceReference(signedUrl),
                title = "Restart recovery",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 1L
            )
            val destination = File(directory, "rain-video-${record.id}.mp4")
            val staging = ManagedVideoFileReplacement.stagingFile(destination).apply {
                writeBytes(ByteArray(8) { it.toByte() })
            }

            assertNotNull(
                repository.startDirectTransfer(
                    id = record.id,
                    destination = destination,
                    totalBytes = 32L,
                    resumeOffset = 8L,
                    etag = "\"v1\"",
                    mimeType = "video/mp4",
                    now = 2L
                )
            )
            assertNotNull(
                repository.updateDirectProgress(
                    id = record.id,
                    bytesDownloaded = 8L,
                    totalBytes = 32L,
                    etag = "\"v1\"",
                    now = 3L
                )
            )

            // A newly constructed coordinator has no in-memory request context or active job.
            val recreatedCoordinator = VideoDownloadCoordinator(context, repository, directory)
            val result = recreatedCoordinator.reconcileAll().single()

            assertEquals(VideoStatus.NEEDS_AUTHORIZATION, result.status)
            assertEquals(8L, result.bytesDownloaded)
            assertEquals(VideoStatus.NEEDS_AUTHORIZATION, repository.get(record.id)?.status)
            assertEquals(8L, repository.get(record.id)?.bytesDownloaded)
            assertFalse(repository.get(record.id)?.url.orEmpty().contains("must-not-persist"))
            assertTrue(staging.isFile)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun directVideoRetryCannotFallBackToLegacyDownloadManager() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = Files.createTempDirectory("rain-direct-retry-guard").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val signedUrl = "https://media.example/video.mp4?token=do-not-reuse"
            val record = repository.enqueue(
                url = repository.redactedSourceReference(signedUrl),
                title = "Direct retry guard",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 25L
            )
            assertNotNull(repository.markFailed(record.id, "Previous direct transfer failed."))
            val coordinator = VideoDownloadCoordinator(context, repository, directory)

            assertThrows(IllegalArgumentException::class.java) {
                coordinator.retry(record.id)
            }

            val unchanged = repository.get(record.id)
            assertEquals(VideoStatus.FAILED, unchanged?.status)
            assertEquals(null, unchanged?.downloadId)
            assertFalse(unchanged?.url.orEmpty().contains("do-not-reuse"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun directTransferMovesToPausedStorageWhenPreflightSpaceIsInsufficient() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val baseDirectory = Files.createTempDirectory("rain-direct-low-storage").toFile()
        val directory = NoSpaceDirectory(baseDirectory.absolutePath)
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val payload = ByteArray(32).also { "ftyp".toByteArray().copyInto(it, 4) }
        val serverThread = Thread {
            runCatching {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = socket.getInputStream().bufferedReader()
                    while (reader.readLine().orEmpty().isNotEmpty()) Unit
                    val headers = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: video/mp4\r\n" +
                        "Content-Length: ${payload.size}\r\n" +
                        "Connection: close\r\n\r\n"
                    socket.getOutputStream().apply {
                        write(headers.toByteArray())
                        write(payload)
                        flush()
                    }
                }
            }
        }.apply { isDaemon = true; start() }
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val sourceUrl = "http://127.0.0.1:${server.localPort}/video.mp4"
            val record = repository.enqueue(
                url = repository.redactedSourceReference(sourceUrl),
                title = "Low storage",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 30L
            )
            val coordinator = VideoDownloadCoordinator(
                context,
                repository,
                directory,
                allowLoopbackForTests = true
            )

            assertThrows(IllegalStateException::class.java) {
                coordinator.enqueueDirect(record, sourceUrl)
            }
            assertEquals(VideoStatus.PAUSED_STORAGE, repository.get(record.id)?.status)
        } finally {
            server.close()
            serverThread.join(1_000L)
            baseDirectory.deleteRecursively()
        }
    }

    @Test
    fun reconciliationKeepsAnActiveLegacyDownloadManagerRequestRunning() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = Files.createTempDirectory("rain-legacy-download-active").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://media.example/legacy-active.mp4",
                title = "Active Legacy Download",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 20L
            )
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val requestId = manager.enqueue(
                DownloadManager.Request(Uri.parse("https://media.example/legacy-active.mp4"))
                    .setDestinationInExternalFilesDir(
                        context,
                        Environment.DIRECTORY_MOVIES,
                        "RAIN/legacy-active.part"
                    )
            )
            assertTrue(requestId >= 0L)
            assertNotNull(
                repository.updateTransfer(
                    id = record.id,
                    downloadId = requestId,
                    bytesDownloaded = 0L,
                    totalBytes = -1L,
                    mimeType = "video/mp4",
                    now = 21L
                )
            )

            val coordinator = VideoDownloadCoordinator(context, repository, directory)
            val result = coordinator.reconcileAll().single()

            assertEquals(VideoStatus.DOWNLOADING, result.status)
            assertEquals(VideoStatus.DOWNLOADING, repository.get(record.id)?.status)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun reconciliationMarksMissingLegacyDownloadManagerRequestAsFailed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directory = Files.createTempDirectory("rain-legacy-download-reconcile").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://media.example/legacy-video.mp4",
                title = "Legacy Download",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 10L
            )
            assertNotNull(
                repository.updateTransfer(
                    id = record.id,
                    downloadId = 987654321L,
                    bytesDownloaded = 12L,
                    totalBytes = 64L,
                    mimeType = "video/mp4",
                    now = 11L
                )
            )

            val coordinator = VideoDownloadCoordinator(context, repository, directory)
            val result = coordinator.reconcileAll().single()

            assertEquals(VideoStatus.FAILED, result.status)
            assertEquals(VideoStatus.FAILED, repository.get(record.id)?.status)
            assertTrue(repository.get(record.id)?.lastError.orEmpty()
                .contains("DownloadManager no longer has this request"))
        } finally {
            directory.deleteRecursively()
        }
    }

}
