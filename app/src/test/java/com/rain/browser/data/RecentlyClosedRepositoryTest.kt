package com.rain.browser.data

import android.content.Context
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecentlyClosedRepositoryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: RecentlyClosedRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        repository = RecentlyClosedRepository(storage)
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun recordAcceptsOnlyHttpAndHttpsUrls() {
        assertNotNull(repository.record("https://example.com", "Example", NOW))
        assertNotNull(repository.record("http://example.org", "Example", NOW))
        assertNull(repository.record("file:///private/page", "Private", NOW))
        assertNull(repository.record("javascript:alert(1)", "Script", NOW))
        assertNull(repository.record("https://user:password@example.net", "Credentials", NOW))
        assertEquals(2, repository.list(NOW).size)
    }

    @Test
    fun keepsOnlyTenMostRecentlyClosedEntries() {
        repeat(11) { index ->
            repository.record("https://example$index.com", "Example $index", NOW + index)
        }

        val entries = repository.list(NOW + 10)

        assertEquals(10, entries.size)
        assertEquals("https://example10.com", entries.first().url)
        assertFalse(entries.any { it.url == "https://example0.com" })
    }

    @Test
    fun entriesExpireAfterThirtyDays() {
        repository.record("https://old.example", "Old", NOW)
        repository.record("https://new.example", "New", NOW + MAX_AGE_MILLIS + 1)

        val entries = repository.list(NOW + MAX_AGE_MILLIS + 1)

        assertEquals(listOf("https://new.example"), entries.map { it.url })
    }

    @Test
    fun deleteAndClearAllRemoveEntries() {
        val first = repository.record("https://one.example", "One", NOW)!!
        repository.record("https://two.example", "Two", NOW + 1)

        assertTrue(repository.delete(first.id))
        assertFalse(repository.delete(first.id))
        assertEquals(1, repository.clearAll())
        assertTrue(repository.list(NOW + 1).isEmpty())
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
        const val NOW = 1_800_000_000_000L
        const val MAX_AGE_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}
