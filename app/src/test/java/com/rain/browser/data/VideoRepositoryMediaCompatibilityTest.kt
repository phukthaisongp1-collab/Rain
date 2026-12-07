package com.rain.browser.data

import com.rain.browser.downloads.VideoChecksum
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VideoRepositoryMediaCompatibilityTest {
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
    fun directFileMustPassSharedPlayerValidationBeforeReady() {
        val directory = Files.createTempDirectory("rain-media-validation").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = createVerifyingRecord(repository, directory)
            val file = File(directory, "movie.mkv").apply { writeBytes(ebmlSample()) }
            val checksum = VideoChecksum.sha256(file)

            val pending = repository.markFilePendingPlaybackValidation(
                id = record.id,
                file = file,
                mimeType = "video/x-matroska",
                checksumSha256 = checksum,
                now = 4L
            )

            assertNotNull(pending)
            assertEquals(VideoStatus.PENDING_PLAYER_VALIDATION, pending?.status)
            assertNull(repository.like(record.id))

            val ready = repository.markReadyFile(record.id, file, durationMs = 12_000L, now = 5L)

            assertEquals(VideoStatus.READY, ready?.status)
            assertEquals(12_000L, ready?.durationMs)
            assertEquals(checksum, ready?.checksumSha256)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun directFileCannotBecomeReadyIfItsBytesChangeAfterPrepare() {
        val directory = Files.createTempDirectory("rain-media-tamper").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = createVerifyingRecord(repository, directory)
            val file = File(directory, "movie.mkv").apply { writeBytes(ebmlSample()) }
            val checksum = VideoChecksum.sha256(file)

            assertNotNull(
                repository.markFilePendingPlaybackValidation(
                    id = record.id,
                    file = file,
                    mimeType = "video/x-matroska",
                    checksumSha256 = checksum,
                    now = 4L
                )
            )
            file.appendBytes(byteArrayOf(0x01))

            val result = repository.markReadyFile(record.id, file, durationMs = 12_000L, now = 5L)

            assertEquals(VideoStatus.FAILED_CORRUPTED, result?.status)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun containerMimeMismatchIsRejectedBeforePendingState() {
        val directory = Files.createTempDirectory("rain-media-mime").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = createVerifyingRecord(repository, directory)
            val file = File(directory, "movie.mkv").apply { writeBytes(ebmlSample()) }

            val result = repository.markFilePendingPlaybackValidation(
                id = record.id,
                file = file,
                mimeType = "video/mp4",
                checksumSha256 = VideoChecksum.sha256(file),
                now = 4L
            )

            assertEquals(VideoStatus.FAILED_CORRUPTED, result?.status)
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun directSourceReferenceNeverPersistsSignedQueryValues() {
        val directory = Files.createTempDirectory("rain-source-redaction").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val signedUrl = "https://media.example/movie.mp4?token=top-secret&expires=123"
            val reference = repository.redactedSourceReference(signedUrl)

            assertEquals(false, reference.contains("top-secret"))
            assertEquals(false, reference.contains("expires=123"))
            assertEquals(true, reference.contains("rain_source="))
            assertEquals(true, reference.startsWith("https://media.example/movie.mp4?"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun legacyHlsSourceIsRedactedAndInterruptedTaskRequiresFreshAuthorization() {
        val directory = Files.createTempDirectory("rain-hls-legacy-redaction").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val signedUrl = "https://media.example/master.m3u8?token=private-value&expires=456"
            val record = repository.enqueue(
                url = signedUrl,
                title = "Legacy HLS",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )

            assertEquals(1, repository.redactLegacyHlsSourceUrls())
            val migrated = repository.get(record.id)!!

            assertEquals(VideoStatus.NEEDS_AUTHORIZATION, migrated.status)
            assertEquals(false, migrated.url.contains("private-value"))
            assertEquals(false, migrated.url.contains("expires=456"))
            assertEquals(record.id, repository.findByUrl(signedUrl).single().id)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun directTransferCanResumeOnlyAfterReauthorizationWithMatchingCheckpoint() {
        val directory = Files.createTempDirectory("rain-direct-resume-state").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://media.example/movie.mp4?rain_source=opaque-fingerprint",
                title = "Resume sample",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 1L
            )
            val destination = File(directory, "movie.mp4")
            val staging = com.rain.browser.downloads.ManagedVideoFileReplacement.stagingFile(destination)
            staging.writeBytes(ByteArray(8) { it.toByte() })

            assertNotNull(repository.startDirectTransfer(
                id = record.id,
                destination = destination,
                resumeOffset = 8L,
                etag = "\"v1\"",
                now = 2L
            ))
            assertNotNull(repository.updateDirectProgress(
                id = record.id,
                bytesDownloaded = 8L,
                totalBytes = 32L,
                etag = "\"v1\"",
                now = 3L
            ))
            assertEquals(VideoStatus.NEEDS_AUTHORIZATION, repository.markNeedsAuthorization(record.id)?.status)

            val queued = repository.resetForRetry(record.id, now = 4L)

            assertEquals(VideoStatus.QUEUED, queued?.status)
            assertEquals(8L, queued?.bytesDownloaded)
            assertEquals("\"v1\"", queued?.etag)
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun directPausePreservesManagedCheckpointForReauthorizedResume() {
        val directory = Files.createTempDirectory("rain-direct-pause-state").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://media.example/movie.mp4?rain_source=pause-fingerprint",
                title = "Pause sample",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 1L
            )
            val destination = File(directory, "movie.mp4")
            val staging = com.rain.browser.downloads.ManagedVideoFileReplacement.stagingFile(destination)
            staging.writeBytes(ByteArray(8) { it.toByte() })
            assertNotNull(repository.startDirectTransfer(
                id = record.id,
                destination = destination,
                resumeOffset = 8L,
                etag = "\"v1\"",
                now = 2L
            ))
            assertNotNull(repository.updateDirectProgress(
                id = record.id,
                bytesDownloaded = 8L,
                totalBytes = 32L,
                etag = "\"v1\"",
                now = 3L
            ))

            assertEquals(VideoStatus.PAUSED, repository.markDirectPaused(record.id)?.status)
            val queued = repository.resetForRetry(record.id, now = 4L)
            assertEquals(VideoStatus.QUEUED, queued?.status)
            assertEquals(8L, queued?.bytesDownloaded)
            assertEquals("\"v1\"", queued?.etag)
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun createVerifyingRecord(
        repository: VideoRepository,
        directory: File
    ): VideoRecord {
        val record = repository.enqueue(
            url = "https://media.example/movie.mkv",
            title = "MKV sample",
            mimeType = "application/octet-stream",
            userConfirmedPermission = true,
            now = 1L
        )
        val destination = File(directory, "movie.mkv")
        assertNotNull(repository.setDestination(record.id, destination, now = 2L))
        val transfer = repository.updateTransfer(
            id = record.id,
            downloadId = 1L,
            bytesDownloaded = 32L,
            totalBytes = 32L,
            now = 3L,
            mimeType = "video/x-matroska"
        )
        assertEquals("video/x-matroska", transfer?.mimeType)
        assertNotNull(repository.markVerifying(record.id, now = 4L))
        return record
    }

    private fun ebmlSample(): ByteArray =
        byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()) + ByteArray(28) { it.toByte() }
}
