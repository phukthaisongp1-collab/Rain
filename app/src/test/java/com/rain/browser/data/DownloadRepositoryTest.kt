package com.rain.browser.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRepositoryTest {

    @Test
    fun dismissPersistsEntryWithoutInvokingDownloadManagerRemoval() {
        val storage = InMemoryStorage()
        val repository = DownloadRepository(storage)

        assertTrue(repository.dismiss(42L))

        val dismissed = storage.get("dismissed_downloads", "42")
        assertNotNull(dismissed)
        assertEquals("42", dismissed?.get("id"))
        assertNotNull(dismissed?.get("dismissed_at"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun dismissRejectsNonPositiveDownloadIds() {
        DownloadRepository(InMemoryStorage()).dismiss(0L)
    }

    private class InMemoryStorage : Storage {
        private val tables = mutableMapOf<String, MutableMap<String, Map<String, String>>>()

        override fun get(table: String, id: String): Map<String, String>? = tables[table]?.get(id)

        override fun set(table: String, id: String, values: Map<String, String>) {
            tables.getOrPut(table) { mutableMapOf() }[id] = values + ("id" to id)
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
            if (id == null) {
                val count = rows.size
                rows.clear()
                return count
            }
            return if (rows.remove(id) != null) 1 else 0
        }
    }
}
