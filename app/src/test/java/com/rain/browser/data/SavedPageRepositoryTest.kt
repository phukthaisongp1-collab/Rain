package com.rain.browser.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavedPageRepositoryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: SavedPageRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        File(context.filesDir, SavedPageRepository.DIRECTORY_NAME).deleteRecursively()
        storage = SqliteStorage(context)
        repository = SavedPageRepository(context, storage)
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
        File(context.filesDir, SavedPageRepository.DIRECTORY_NAME).deleteRecursively()
    }

    @Test
    fun registeredArchiveIsListedAndServedFromAppOwnedStorage() {
        val target = repository.createArchiveTarget()
        target.file.writeText("From: <Saved by Blink>\r\nContent-Type: multipart/related\r\n")
        val page = repository.registerArchive(
            target.id,
            "Example page",
            "https://example.com/article",
            target.file.absolutePath,
            now = 123L
        )

        assertEquals("Example page", page.title)
        assertEquals("https://example.com/article", page.sourceUrl)
        assertEquals(123L, page.savedAt)
        assertEquals(page, repository.get(target.id))
        assertEquals(listOf(page), repository.list())
        assertEquals(
            "${SavedPageRepository.ASSET_BASE_URL}/${target.id}.mht",
            repository.archiveUrl(target.id)
        )
        assertEquals(target.file.canonicalFile, repository.openArchiveFile(target.id)?.canonicalFile)

        val response = SavedPageAssetLoader(repository).shouldInterceptRequest(
            Uri.parse(repository.archiveUrl(target.id)),
            isForMainFrame = true
        )
        assertNotNull(response)
        assertEquals("multipart/related", response?.mimeType)
        assertTrue(response?.data?.readBytes()?.isNotEmpty() == true)
        val embeddedRequest = SavedPageAssetLoader(repository).shouldInterceptRequest(
            Uri.parse(repository.archiveUrl(target.id)),
            isForMainFrame = false
        )
        assertEquals(404, embeddedRequest?.statusCode)
    }

    @Test
    fun archiveRegistrationRejectsUnexpectedPathAndNonWebSource() {
        val target = repository.createArchiveTarget()
        target.file.writeText("archive")
        val outsidePath = File(target.file.parentFile, "../outside.mht").absolutePath

        assertFalse(SavedPageRepository.isSavedPageUrl("file:///data/local/tmp/archive.mht"))
        assertTrue(SavedPageRepository.isSavedPageAssetOrigin("https://appassets.androidplatform.net"))
        assertFalse(SavedPageRepository.isSavedPageAssetOrigin("https://example.com"))
        assertFalse(SavedPageRepository.isSavedPageUrl("https://example.com/saved-pages/${target.id}.mht"))
        val traversalResponse = SavedPageAssetLoader(repository).shouldInterceptRequest(
            Uri.parse("https://${SavedPageRepository.ASSET_HOST}/saved-pages/../../outside.mht"),
            isForMainFrame = true
        )
        assertEquals(404, traversalResponse?.statusCode)
        assertTrue(
            runCatching {
                repository.registerArchive(
                    target.id,
                    "Invalid",
                    "file:///etc/passwd",
                    target.file.absolutePath
                )
            }.isFailure
        )
        assertTrue(
            runCatching {
                repository.registerArchive(
                    target.id,
                    "Invalid",
                    "https://example.com",
                    outsidePath
                )
            }.isFailure
        )
    }

    @Test
    fun deletingSavedPageRemovesMetadataAndArchive() {
        val target = repository.createArchiveTarget()
        target.file.writeText("archive")
        repository.registerArchive(
            target.id,
            "Delete me",
            "https://example.org",
            target.file.absolutePath
        )

        assertTrue(repository.delete(target.id))
        assertFalse(target.file.exists())
        assertNull(repository.get(target.id))
        assertTrue(repository.list().isEmpty())
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
