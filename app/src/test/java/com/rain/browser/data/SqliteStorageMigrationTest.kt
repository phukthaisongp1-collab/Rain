package com.rain.browser.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SqliteStorageMigrationTest {

    @Test
    fun versionNineUpgradeAddsQueueAndAudioSchemaWithoutDroppingExistingBookmarks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "rain_browser.db"
        context.deleteDatabase(databaseName)

        val legacyDatabase = context.openOrCreateDatabase(
            databaseName,
            Context.MODE_PRIVATE,
            null
        )
        legacyDatabase.execSQL(
            """
            CREATE TABLE bookmarks (
                id TEXT PRIMARY KEY NOT NULL,
                url TEXT NOT NULL,
                title TEXT NOT NULL,
                folder TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacyDatabase.execSQL(
            """
            INSERT INTO bookmarks (id, url, title, folder, created_at)
            VALUES ('legacy-bookmark', 'https://example.com/', 'Legacy bookmark', 'root', 123)
            """.trimIndent()
        )
        legacyDatabase.version = 9
        legacyDatabase.close()

        val storage = SqliteStorage(context)
        try {
            val database = storage.readableDatabase
            assertEquals(11, database.version)

            database.query(
                "bookmarks",
                arrayOf("url", "title"),
                "id = ?",
                arrayOf("legacy-bookmark"),
                null,
                null,
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("https://example.com/", cursor.getString(0))
                assertEquals("Legacy bookmark", cursor.getString(1))
            }

            database.query(
                "sqlite_master",
                arrayOf("name"),
                "type = ? AND name = ?",
                arrayOf("table", "queue_tasks"),
                null,
                null,
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("queue_tasks", cursor.getString(0))
            }

            database.query(
                "sqlite_master",
                arrayOf("name"),
                "type = ? AND name = ?",
                arrayOf("table", "audio_records"),
                null,
                null,
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("audio_records", cursor.getString(0))
            }
        } finally {
            storage.close()
            context.deleteDatabase(databaseName)
        }
    }
}
