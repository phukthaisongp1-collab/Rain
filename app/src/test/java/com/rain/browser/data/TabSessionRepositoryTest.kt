package com.rain.browser.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TabSessionRepositoryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: TabSessionRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        repository = TabSessionRepository(storage)
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun restoresExactOpenTabSetAndActiveTab() {
        repository.save(
            listOf(
                TabSessionEntry("https://one.example", "One", false),
                TabSessionEntry("https://two.example/path", "Two", true, "encoded-webview-state", "group-work"),
                TabSessionEntry("", "New Tab", false)
            ),
            activeIndex = 1
        )

        val snapshot = repository.restore()

        assertEquals(3, snapshot.tabs.size)
        assertEquals(1, snapshot.activeIndex)
        assertEquals("https://one.example", snapshot.tabs[0].url)
        assertEquals("https://two.example/path", snapshot.tabs[1].url)
        assertTrue(snapshot.tabs[1].isDesktopMode)
        assertEquals("encoded-webview-state", snapshot.tabs[1].webViewState)
        assertEquals("group-work", snapshot.tabs[1].groupId)
        assertEquals("", snapshot.tabs[2].url)
    }

    @Test
    fun savingAgainReplacesOldSessionInsteadOfAppending() {
        repository.save(
            listOf(
                TabSessionEntry("https://old-one.example", "Old one", false),
                TabSessionEntry("https://old-two.example", "Old two", false)
            ),
            activeIndex = 0
        )

        repository.save(
            listOf(TabSessionEntry("https://kept.example", "Kept", false)),
            activeIndex = 0
        )

        val snapshot = repository.restore()

        assertEquals(listOf("https://kept.example"), snapshot.tabs.map { it.url })
        assertEquals(0, snapshot.activeIndex)
    }

    @Test
    fun emptySessionClearsPreviouslyPersistedTabs() {
        repository.save(listOf(TabSessionEntry("https://old.example", "Old", false)), 0)

        repository.save(emptyList(), -1)

        assertTrue(repository.restore().tabs.isEmpty())
    }

    @Test
    fun excludesNonWebAndCredentialUrls() {
        repository.save(
            listOf(
                TabSessionEntry("https://valid.example", "Valid", false),
                TabSessionEntry("file:///private/page", "Private", false),
                TabSessionEntry("https://user:pass@example.com", "Credentials", false),
                TabSessionEntry("content://com.rain.browser.savedpages/123.mht", "Saved", false)
            ),
            activeIndex = 0
        )

        assertEquals(listOf("https://valid.example"), repository.restore().tabs.map { it.url })
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
