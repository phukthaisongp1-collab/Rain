package com.rain.browser.downloads

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.SqliteStorage
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DirectAudioDownloadEngineTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: AudioRepository
    private lateinit var managedDirectory: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        managedDirectory = File(context.cacheDir, "rain-direct-audio-test").apply { mkdirs() }
        repository = AudioRepository(storage, managedDirectory)
    }

    @After
    fun tearDown() {
        storage.close()
        managedDirectory.deleteRecursively()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun rejectsLoopbackSourceBeforeNetworkTransferAndPersistsNoSecret() {
        val source = "http://127.0.0.1/audio.mp3?token=do-not-persist"
        val record = repository.enqueue(source, "Test audio", "audio/mpeg", true)
        val engine = DirectAudioDownloadEngine(repository, managedDirectory)

        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            engine.execute(
                recordId = record.id,
                sourceUrl = source,
                userAgent = "RAIN test",
                requestContext = null,
                cancellation = MediaRequestCancellation()
            )
        }

        val stored = repository.get(record.id)!!
        assertEquals(AudioStatus.FAILED, stored.status)
        assertFalse(stored.sourceReference.contains("do-not-persist"))
        assertFalse(stored.lastError.contains("127.0.0.1"))
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
