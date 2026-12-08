package com.rain.browser.data

import com.rain.browser.downloads.DashPackageValidator
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoRepositoryDashPackageTest {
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
        ): List<Map<String, String>> {
            val values = rows[table].orEmpty().map { (id, record) -> record + ("id" to id) }
            return values.take(limit ?: values.size)
        }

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
    fun dashPackageMustPassPendingValidationAndPlayerIntegrityGateBeforeReady() {
        val managed = Files.createTempDirectory("rain-dash-repository-ready").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), managed)
            val record = createRecord(repository)
            val packageDirectory = File(managed, "dash-${record.id}")
            createPackage(packageDirectory, record.id)

            assertEquals(
                VideoStatus.DOWNLOADING,
                repository.startDashTransfer(record.id, packageDirectory, now = 2L)?.status
            )

            val pending = repository.markDashPackagePendingPlaybackValidation(
                record.id,
                packageDirectory,
                now = 3L
            )
            assertEquals(VideoStatus.PENDING_PLAYER_VALIDATION, pending?.status)
            assertEquals(0L, pending?.downloadedAt)
            assertNotNull(pending?.checksumSha256?.takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) })

            val ready = repository.markReadyDashPackage(record.id, packageDirectory, now = 4L)

            assertEquals(VideoStatus.READY, ready?.status)
            assertEquals(packageDirectory.canonicalPath, ready?.filePath)
            assertEquals(pending?.sizeBytes, ready?.sizeBytes)
            assertEquals(4L, ready?.downloadedAt)
        } finally {
            managed.deleteRecursively()
        }
    }

    @Test
    fun dashPackageCannotBecomeReadyBeforePendingPlayerValidation() {
        val managed = Files.createTempDirectory("rain-dash-repository-player-gate").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), managed)
            val record = createRecord(repository)
            val packageDirectory = File(managed, "dash-${record.id}")
            createPackage(packageDirectory, record.id)
            assertEquals(
                VideoStatus.DOWNLOADING,
                repository.startDashTransfer(record.id, packageDirectory, now = 2L)?.status
            )

            val result = repository.markReadyDashPackage(record.id, packageDirectory, now = 3L)

            assertNull(result)
            assertEquals(VideoStatus.DOWNLOADING, repository.get(record.id)?.status)
        } finally {
            managed.deleteRecursively()
        }
    }

    @Test
    fun dashPackageCannotBecomeReadyIfAnySegmentChangesAfterPendingValidation() {
        val managed = Files.createTempDirectory("rain-dash-repository-tamper").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), managed)
            val record = createRecord(repository)
            val packageDirectory = File(managed, "dash-${record.id}")
            createPackage(packageDirectory, record.id)
            assertNotNull(repository.startDashTransfer(record.id, packageDirectory, now = 2L))
            assertEquals(
                VideoStatus.PENDING_PLAYER_VALIDATION,
                repository.markDashPackagePendingPlaybackValidation(record.id, packageDirectory, now = 3L)?.status
            )

            File(packageDirectory, "video/segment-000001.m4s").appendBytes(byteArrayOf(9, 9))

            val result = repository.markReadyDashPackage(record.id, packageDirectory, now = 4L)

            assertEquals(VideoStatus.FAILED_CORRUPTED, result?.status)
        } finally {
            managed.deleteRecursively()
        }
    }

    @Test
    fun dashPackageRecordIdentityMustMatchTheVideoRecord() {
        val managed = Files.createTempDirectory("rain-dash-repository-identity").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), managed)
            val record = createRecord(repository)
            val packageDirectory = File(managed, "dash-${record.id}")
            createPackage(packageDirectory, "different-record-id")
            assertNotNull(repository.startDashTransfer(record.id, packageDirectory, now = 2L))

            val result = repository.markDashPackagePendingPlaybackValidation(
                record.id,
                packageDirectory,
                now = 3L
            )

            assertEquals(VideoStatus.FAILED_CORRUPTED, result?.status)
            assertNull(repository.markReadyDashPackage(record.id, packageDirectory, now = 4L))
        } finally {
            managed.deleteRecursively()
        }
    }

    @Test
    fun dashPackageOutsideManagedStorageCannotEnterPendingValidation() {
        val managed = Files.createTempDirectory("rain-dash-managed-root").toFile()
        val outside = Files.createTempDirectory("rain-dash-outside-root").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), managed)
            val record = createRecord(repository)
            val managedPackage = File(managed, "dash-${record.id}").apply { mkdirs() }
            assertNotNull(repository.startDashTransfer(record.id, managedPackage, now = 2L))
            createPackage(outside, record.id)

            val result = repository.markDashPackagePendingPlaybackValidation(
                record.id,
                outside,
                now = 3L
            )

            assertNull(result)
            assertEquals(VideoStatus.DOWNLOADING, repository.get(record.id)?.status)
        } finally {
            managed.deleteRecursively()
            outside.deleteRecursively()
        }
    }

    private fun createRecord(repository: VideoRepository): VideoRecord {
        val rawSourceUrl = "https://media.example/manifest.mpd?token=private-value"
        val record = repository.enqueue(
            url = repository.redactedSourceReference(rawSourceUrl),
            title = "DASH repository test",
            mimeType = DASH_MEDIA_MIME_TYPE,
            userConfirmedPermission = true,
            now = 1L
        )
        assertEquals(false, record.url.contains("private-value"))
        assertEquals(record.url, repository.get(record.id)?.url)
        return record
    }

    private fun createPackage(root: File, recordId: String) {
        check(root.mkdirs() || root.isDirectory)
        val videoDirectory = File(root, "video")
        check(videoDirectory.mkdirs() || videoDirectory.isDirectory)
        File(videoDirectory, "init.mp4").writeBytes(byteArrayOf(1, 2, 3, 4))
        File(videoDirectory, "segment-000001.m4s").writeBytes(byteArrayOf(5, 6, 7, 8))
        File(root, DashPackageValidator.MANIFEST_FILE).writeText(
            """<MPD><Period><AdaptationSet><SegmentList><Initialization sourceURL="video/init.mp4"/><SegmentURL media="video/segment-000001.m4s"/></SegmentList></AdaptationSet></Period></MPD>"""
        )

        val paths = listOf(
            DashPackageValidator.MANIFEST_FILE,
            "video/init.mp4",
            "video/segment-000001.m4s"
        )
        val entries = JSONArray()
        var totalBytes = 0L
        paths.forEach { relative ->
            val file = File(root, relative)
            val bytes = file.readBytes()
            totalBytes += bytes.size
            entries.put(JSONObject().apply {
                put("path", relative)
                put("bytes", bytes.size)
                put("sha256", sha256(bytes))
            })
        }
        File(root, DashPackageValidator.PACKAGE_METADATA_FILE).writeText(
            JSONObject().apply {
                put("schemaVersion", DashPackageValidator.PACKAGE_SCHEMA_VERSION)
                put("recordId", recordId)
                put("manifest", DashPackageValidator.MANIFEST_FILE)
                put("files", entries)
                put("totalBytes", totalBytes)
            }.toString()
        )
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
