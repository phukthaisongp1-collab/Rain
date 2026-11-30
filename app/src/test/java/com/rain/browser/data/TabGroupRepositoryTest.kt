package com.rain.browser.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TabGroupRepositoryTest {
    private lateinit var context: Context
    private lateinit var storage: SqliteStorage
    private lateinit var repository: TabGroupRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
        storage = SqliteStorage(context)
        repository = TabGroupRepository(storage)
    }

    @After
    fun tearDown() {
        storage.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun createsListsRenamesAndDeletesGroup() {
        val group = repository.create("  Work  ", createdAt = 123L)

        assertEquals("Work", repository.list().single().name)
        assertTrue(repository.rename(group.id, "Research"))
        assertEquals("Research", repository.list().single().name)
        assertTrue(repository.delete(group.id))
        assertTrue(repository.list().isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateNamesIgnoringCase() {
        repository.create("Work")
        repository.create("work")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankNames() {
        repository.create("   ")
    }

    @Test
    fun pruneRemovesOnlyGroupsWithoutOpenTabs() {
        val retained = repository.create("Retained")
        val empty = repository.create("Empty")

        assertEquals(1, repository.prune(setOf(retained.id)))
        assertEquals(listOf(retained.id), repository.list().map { it.id })
        assertFalse(repository.delete(empty.id))
    }

    @Test
    fun missingGroupCannotBeRenamedOrDeleted() {
        assertFalse(repository.rename("missing", "New name"))
        assertFalse(repository.delete("missing"))
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
