package com.rain.browser.downloads

import android.Manifest
import android.app.job.JobInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.Storage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HlsDownloadServiceInstrumentedTest {

    @Test
    fun uidtQueueJobServiceIsRegisteredWithSystemBindingPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val serviceInfo = context.packageManager.getServiceInfo(
            ComponentName(context, DownloadQueueJobService::class.java),
            PackageManager.GET_META_DATA
        )

        assertEquals("android.permission.BIND_JOB_SERVICE", serviceInfo.permission)
    }

    @Test
    fun uidtPermissionIsDeclaredByInstalledPackage() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals(
            PackageManager.PERMISSION_GRANTED,
            context.packageManager.checkPermission(
                Manifest.permission.RUN_USER_INITIATED_JOBS,
                context.packageName
            )
        )
    }

    @Test
    fun uidtQueueJobInfoIsUserInitiatedOnAndroidRuntime() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val job = DownloadQueueJobService.buildJobInfo(context)

        assertTrue(job.isUserInitiated)
        assertEquals(JobInfo.NETWORK_TYPE_ANY, job.networkType)
        assertEquals(
            ComponentName(context, DownloadQueueJobService::class.java),
            job.service
        )
    }

    @Test
    fun foregroundServiceTimeoutIsNotReportedAsUserCancellation() {
        val cancellation = HlsDownloadCancellation()

        cancellation.requestTimeout()

        assertTrue(cancellation.isTimeoutRequested())
        assertFalse(cancellation.isCancelled())
        org.junit.Assert.assertThrows(HlsServiceTimeoutException::class.java) {
            cancellation.throwIfCancelled()
        }
    }

    @Test
    fun validatedHlsPackageWaitsForPlayerReadinessBeforeBecomingReady() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val managedDirectory = File(context.cacheDir, "rain-hls-player-gate-${UUID.randomUUID()}")
        assertTrue(managedDirectory.mkdirs())
        try {
            val repository = VideoRepository(MemoryStorage(), managedDirectory)
            val record = repository.enqueue(
                url = "https://media.example/master.m3u8",
                title = "HLS player gate",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )
            assertEquals(VideoStatus.DOWNLOADING, repository.startHlsTransfer(record.id, now = 2L)?.status)

            val packageDirectory = File(managedDirectory, "rain-hls-${record.id}")
            val videoDirectory = File(packageDirectory, "video-v0")
            assertTrue(videoDirectory.mkdirs())
            File(videoDirectory, "segment-00000.bin").writeBytes(byteArrayOf(1, 2, 3))
            File(packageDirectory, "master.m3u8").writeText(
                """
                #EXTM3U
                #EXT-X-VERSION:7
                #EXT-X-STREAM-INF:BANDWIDTH=1000000
                video-v0/index.m3u8
                """.trimIndent()
            )
            File(videoDirectory, "index.m3u8").writeText(
                """
                #EXTM3U
                #EXT-X-VERSION:7
                #EXT-X-TARGETDURATION:4
                #EXT-X-MEDIA-SEQUENCE:0
                #EXT-X-PLAYLIST-TYPE:VOD
                #EXTINF:4,
                segment-00000.bin
                #EXT-X-ENDLIST
                """.trimIndent()
            )

            val pending = repository.markPackagePendingPlaybackValidation(
                record.id, packageDirectory, now = 3L
            )

            assertEquals(VideoStatus.PENDING_PLAYER_VALIDATION, pending?.status)
            assertFalse(pending?.status == VideoStatus.READY)
        } finally {
            managedDirectory.deleteRecursively()
        }
    }

    private class MemoryStorage : Storage {
        private val tables = mutableMapOf<String, MutableMap<String, Map<String, String>>>()

        override fun get(table: String, id: String): Map<String, String>? =
            tables[table]?.get(id)

        override fun set(table: String, id: String, values: Map<String, String>) {
            tables.getOrPut(table) { mutableMapOf() }[id] = values.toMap() + ("id" to id)
        }

        override fun query(
            table: String,
            selection: String?,
            selectionArgs: Array<String>,
            orderBy: String?,
            limit: Int?
        ): List<Map<String, String>> = tables[table]?.values?.toList().orEmpty()

        override fun delete(table: String, id: String?): Int {
            val rows = tables[table] ?: return 0
            return if (id == null) {
                val count = rows.size
                rows.clear()
                count
            } else {
                if (rows.remove(id) == null) 0 else 1
            }
        }
    }

}
