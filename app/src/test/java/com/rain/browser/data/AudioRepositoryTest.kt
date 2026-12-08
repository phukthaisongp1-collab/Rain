package com.rain.browser.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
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
class AudioRepositoryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: AudioRepository
    private lateinit var managedDirectory: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        managedDirectory = File(context.cacheDir, "rain-audio-test").apply { mkdirs() }
        repository = AudioRepository(storage, managedDirectory)
    }

    @After
    fun tearDown() {
        storage.close()
        managedDirectory.deleteRecursively()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun enqueuePersistsOnlyRedactedSourceReferenceAndExplicitAuthorization() {
        val source = "https://cdn.example/private-path-secret/audio/track.mp3?token=private-signed-value&session=secret"
        val record = repository.enqueue(
            sourceUrl = source,
            title = "Sample audio",
            mimeType = "audio/mpeg",
            userConfirmedPermission = true,
            now = 100L
        )

        assertEquals(AudioStatus.QUEUED, record.status)
        assertTrue(record.authorizationConfirmed)
        assertTrue(record.sourceReference.contains("rain_source="))
        assertFalse(record.sourceReference.contains("private-signed-value"))
        assertFalse(record.sourceReference.contains("session=secret"))
        assertFalse(record.sourceReference.contains("private-path-secret"))
        assertTrue(record.sourceReference.contains("/__rain_audio_source__"))
        assertEquals(record.id, repository.findBySource(source).single().id)
        assertEquals(1, repository.list().size)
    }

    @Test
    fun enqueueRejectsUnsupportedMimeAndMissingUserConfirmation() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            repository.enqueue(
                "https://cdn.example/track.ogg",
                "Track",
                "audio/ogg",
                true
            )
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            repository.enqueue(
                "https://cdn.example/track.mp3",
                "Track",
                "audio/mpeg",
                false
            )
        }
        assertTrue(repository.list().isEmpty())
    }

    @Test
    fun readyCannotBeGrantedBeforePlayerPreparationValidation() {
        val record = repository.enqueue(
            sourceUrl = "https://cdn.example/track.mp3",
            title = "Not prepared",
            mimeType = "audio/mpeg",
            userConfirmedPermission = true,
            now = 100L
        )
        val file = File(managedDirectory, "not-prepared.mp3").apply {
            writeBytes(byteArrayOf(0xff.toByte(), 0xfb.toByte(), 0x90.toByte(), 0x64, 1, 2, 3, 4))
        }

        assertNull(repository.markReady(record.id, file, preparedDurationMs = 1_000L, now = 101L))
        assertEquals(AudioStatus.QUEUED, repository.get(record.id)?.status)
    }

    @Test
    fun audioFileTamperedAfterPlayerPreparationCannotBecomeReady() {
        val record = repository.enqueue(
            sourceUrl = "https://cdn.example/revalidation.mp3",
            title = "Revalidation",
            mimeType = "audio/mpeg",
            userConfirmedPermission = true,
            now = 300L
        )
        val file = File(managedDirectory, "revalidation.mp3").apply {
            writeBytes(byteArrayOf(0xff.toByte(), 0xfb.toByte(), 0x90.toByte(), 0x64, 1, 2, 3, 4))
        }
        val pendingValues = storage.get("audio_records", record.id)!!.toMutableMap().apply {
            remove("id")
            put("status", AudioStatus.PENDING_PLAYER_VALIDATION.name)
            put("file_path", file.canonicalPath)
            put("container", "MP3")
            put("codec", "MPEG_AUDIO_LAYER_III")
            put("size_bytes", file.length().toString())
            put("bytes_downloaded", file.length().toString())
            put("checksum_sha256", "a".repeat(64))
        }
        storage.set("audio_records", record.id, pendingValues)

        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))

        val result = repository.markReady(record.id, file, preparedDurationMs = 1_000L, now = 301L)

        assertEquals(AudioStatus.FAILED_CORRUPTED, result?.status)
        assertEquals(AudioStatus.FAILED_CORRUPTED, repository.get(record.id)?.status)
    }

    @Test
    fun queueProgressAndAuthorizationTransitionsArePersisted() {
        val record = repository.enqueue(
            "https://cdn.example/track.mp3?sig=secret",
            "Track",
            "audio/mpeg",
            true,
            now = 200L
        )
        assertNotNull(repository.markDownloading(record.id, 201L))
        val progress = repository.updateProgress(
            record.id,
            bytesDownloaded = 4096L,
            totalBytes = 8192L,
            etag = "\"audio-v1\"",
            lastModified = "Mon, 01 Jan 2024 00:00:00 GMT",
            now = 202L
        )
        assertEquals(4096L, progress?.bytesDownloaded)
        assertEquals(8192L, progress?.sizeBytes)
        assertEquals(AudioStatus.NEEDS_AUTHORIZATION, repository.markNeedsAuthorization(record.id, now = 203L)?.status)
        assertEquals(AudioStatus.NEEDS_AUTHORIZATION, repository.get(record.id)?.status)
    }
    
    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
