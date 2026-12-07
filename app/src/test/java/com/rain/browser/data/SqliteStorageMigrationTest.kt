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
    @Test
    fun versionTenUpgradeBackfillsTypedQueueOwnerWithoutChangingExistingTaskState() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "rain_browser.db"
        context.deleteDatabase(databaseName)
        val legacyDatabase = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null)
        legacyDatabase.execSQL(
            """CREATE TABLE bookmarks (
                id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL,
                folder TEXT NOT NULL, created_at INTEGER NOT NULL
            )"""
        )
        legacyDatabase.execSQL(
            """INSERT INTO bookmarks (id, url, title, folder, created_at)
                VALUES ('bookmark-v10', 'https://example.com/', 'V10 bookmark', 'root', 321)"""
        )
        legacyDatabase.execSQL(
            """CREATE TABLE videos (
                id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL,
                thumbnail_url TEXT NOT NULL DEFAULT '', mime_type TEXT NOT NULL DEFAULT '',
                duration_ms INTEGER NOT NULL DEFAULT 0, size_bytes INTEGER NOT NULL DEFAULT 0,
                bytes_downloaded INTEGER NOT NULL DEFAULT 0, download_id INTEGER,
                file_path TEXT NOT NULL DEFAULT '', status TEXT NOT NULL,
                downloaded_at INTEGER NOT NULL DEFAULT 0, expires_at INTEGER,
                is_liked INTEGER NOT NULL DEFAULT 0, unliked_at INTEGER,
                last_error TEXT NOT NULL DEFAULT '', etag TEXT NOT NULL DEFAULT '',
                last_modified TEXT NOT NULL DEFAULT '', checksum_sha256 TEXT NOT NULL DEFAULT '',
                authorization_confirmed INTEGER NOT NULL DEFAULT 0, last_opened_at INTEGER,
                playback_position_ms INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL
            )"""
        )
        legacyDatabase.execSQL(
            """INSERT INTO videos (id, url, title, status, created_at, updated_at)
                VALUES ('video-v10', 'https://example.com/video.mp4', 'V10 video', 'DOWNLOADING', 100, 200)"""
        )
        legacyDatabase.execSQL(
            """CREATE TABLE queue_tasks (
                task_id TEXT PRIMARY KEY NOT NULL, video_id TEXT NOT NULL,
                engine TEXT NOT NULL, state TEXT NOT NULL,
                selection_fingerprint TEXT NOT NULL, selection_data TEXT NOT NULL DEFAULT '',
                source_fingerprint TEXT NOT NULL, staging_path TEXT NOT NULL DEFAULT '',
                final_path TEXT NOT NULL DEFAULT '', bytes_checkpoint INTEGER NOT NULL DEFAULT 0,
                segment_checkpoint INTEGER NOT NULL DEFAULT 0, etag TEXT NOT NULL DEFAULT '',
                last_modified TEXT NOT NULL DEFAULT '', safe_error_code TEXT NOT NULL DEFAULT '',
                generation INTEGER NOT NULL DEFAULT 0, version INTEGER NOT NULL DEFAULT 0,
                lease_owner TEXT NOT NULL DEFAULT '', lease_expires_at INTEGER NOT NULL DEFAULT 0,
                user_initiated INTEGER NOT NULL DEFAULT 1, created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )"""
        )
        legacyDatabase.execSQL(
            """CREATE UNIQUE INDEX queue_tasks_active_video_idx ON queue_tasks(video_id)
                WHERE state IN ('QUEUED', 'SCHEDULED', 'RUNNING', 'PAUSING', 'PAUSED',
                'WAITING_FOR_NETWORK', 'NEEDS_AUTHORIZATION', 'RETRY_WAIT', 'VERIFYING',
                'PENDING_PLAYER_VALIDATION', 'PAUSED_STORAGE')"""
        )
        legacyDatabase.execSQL(
            """INSERT INTO queue_tasks (
                task_id, video_id, engine, state, selection_fingerprint, selection_data,
                source_fingerprint, staging_path, final_path, bytes_checkpoint, segment_checkpoint,
                etag, last_modified, safe_error_code, generation, version, lease_owner,
                lease_expires_at, user_initiated, created_at, updated_at
            ) VALUES (
                'task-v10', 'video-v10', 'HLS', 'RUNNING', 'selection-fingerprint',
                'variant-selection', 'source-fingerprint', '/staging/file.part', '/final/file',
                4096, 7, 'etag-v10', 'modified-v10', 'NETWORK_RETRY', 8, 12,
                'uidt-worker-v10', 987654, 1, 111, 222
            )"""
        )
        legacyDatabase.version = 10
        legacyDatabase.close()

        val storage = SqliteStorage(context)
        try {
            val database = storage.readableDatabase
            assertEquals(11, database.version)
            database.query(
                "bookmarks", arrayOf("title", "created_at"), "id = ?",
                arrayOf("bookmark-v10"), null, null, null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("V10 bookmark", cursor.getString(0))
                assertEquals(321L, cursor.getLong(1))
            }
            database.query(
                "videos", arrayOf("title", "status", "created_at", "updated_at"),
                "id = ?", arrayOf("video-v10"), null, null, null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("V10 video", cursor.getString(0))
                assertEquals("DOWNLOADING", cursor.getString(1))
                assertEquals(100L, cursor.getLong(2))
                assertEquals(200L, cursor.getLong(3))
            }
            database.query(
                "queue_tasks",
                arrayOf(
                    "video_id", "media_type", "media_id", "engine", "state",
                    "selection_fingerprint", "selection_data", "source_fingerprint",
                    "staging_path", "final_path", "bytes_checkpoint", "segment_checkpoint",
                    "etag", "last_modified", "safe_error_code", "generation", "version",
                    "lease_owner", "lease_expires_at", "created_at", "updated_at"
                ),
                "task_id = ?", arrayOf("task-v10"), null, null, null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("video-v10", cursor.getString(0))
                assertEquals("VIDEO", cursor.getString(1))
                assertEquals("video-v10", cursor.getString(2))
                assertEquals("HLS", cursor.getString(3))
                assertEquals("RUNNING", cursor.getString(4))
                assertEquals("selection-fingerprint", cursor.getString(5))
                assertEquals("variant-selection", cursor.getString(6))
                assertEquals("source-fingerprint", cursor.getString(7))
                assertEquals("/staging/file.part", cursor.getString(8))
                assertEquals("/final/file", cursor.getString(9))
                assertEquals(4096L, cursor.getLong(10))
                assertEquals(7L, cursor.getLong(11))
                assertEquals("etag-v10", cursor.getString(12))
                assertEquals("modified-v10", cursor.getString(13))
                assertEquals("NETWORK_RETRY", cursor.getString(14))
                assertEquals(8L, cursor.getLong(15))
                assertEquals(12L, cursor.getLong(16))
                assertEquals("uidt-worker-v10", cursor.getString(17))
                assertEquals(987654L, cursor.getLong(18))
                assertEquals(111L, cursor.getLong(19))
                assertEquals(222L, cursor.getLong(20))
            }
            database.query(
                "sqlite_master", arrayOf("name"), "type = ? AND name = ?",
                arrayOf("table", "audio_records"), null, null, null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
            }
        } finally {
            storage.close()
            context.deleteDatabase(databaseName)
        }
    }

}
