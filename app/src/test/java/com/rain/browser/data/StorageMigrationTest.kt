package com.rain.browser.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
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
class StorageMigrationTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun upgradingVersion2PreservesExistingRowsAndCreatesVideosTable() {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        databaseFile.parentFile?.mkdirs()

        val version2Database = SQLiteDatabase.openOrCreateDatabase(databaseFile.absolutePath, null)
        try {
            version2Database.execSQL(
                "CREATE TABLE bookmarks (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, folder TEXT NOT NULL, created_at INTEGER NOT NULL)"
            )
            version2Database.execSQL(
                "CREATE TABLE history (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, visited_at INTEGER NOT NULL)"
            )
            version2Database.execSQL(
                "CREATE INDEX history_visited_at_idx ON history(visited_at DESC)"
            )
            version2Database.execSQL(
                "CREATE TABLE resume (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, position_ms INTEGER NOT NULL, updated_at INTEGER NOT NULL)"
            )
            version2Database.execSQL(
                "CREATE TABLE settings (id TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)"
            )
            version2Database.execSQL(
                "INSERT INTO bookmarks VALUES ('bookmark-1', 'https://example.com', 'Example', 'Work', 101)"
            )
            version2Database.execSQL(
                "INSERT INTO history VALUES ('history-1', 'https://example.org', 'History', 202)"
            )
            version2Database.execSQL(
                "INSERT INTO resume VALUES ('resume-1', 'https://example.net', 'Resume', 303, 404)"
            )
            version2Database.execSQL(
                "INSERT INTO settings VALUES ('setting-1', 'dark')"
            )
            version2Database.version = 2
        } finally {
            version2Database.close()
        }

        val storage = SqliteStorage(context)
        try {
            val bookmarks = storage.query("bookmarks")
            val history = storage.query("history")
            val resume = storage.query("resume")
            val settings = storage.query("settings")

            assertEquals(1, bookmarks.size)
            assertEquals("bookmark-1", bookmarks.single()["id"])
            assertEquals("https://example.com", bookmarks.single()["url"])
            assertEquals("Example", bookmarks.single()["title"])
            assertEquals("Work", bookmarks.single()["folder"])
            assertEquals("101", bookmarks.single()["created_at"])

            assertEquals(1, history.size)
            assertEquals("history-1", history.single()["id"])
            assertEquals("https://example.org", history.single()["url"])
            assertEquals("History", history.single()["title"])
            assertEquals("202", history.single()["visited_at"])

            assertEquals(1, resume.size)
            assertEquals("resume-1", resume.single()["id"])
            assertEquals("https://example.net", resume.single()["url"])
            assertEquals("Resume", resume.single()["title"])
            assertEquals("303", resume.single()["position_ms"])
            assertEquals("404", resume.single()["updated_at"])

            assertEquals(1, settings.size)
            assertEquals("setting-1", settings.single()["id"])
            assertEquals("dark", settings.single()["value"])

            assertTrue("videos table must exist after migration", storage.query("videos").isEmpty())
            assertTrue("bookmark_folders table must exist after migration", storage.query("bookmark_folders").isEmpty())
            assertTrue("saved_pages table must exist after migration", storage.query("saved_pages").isEmpty())
            assertTrue("recently_closed table must exist after migration", storage.query("recently_closed").isEmpty())
            assertTrue("tab_session table must exist after migration", storage.query("tab_session").isEmpty())
            assertTrue("dismissed_downloads table must exist after migration", storage.query("dismissed_downloads").isEmpty())
            assertTrue("tab_groups table must exist after migration", storage.query("tab_groups").isEmpty())
            assertTrue("queue_tasks table must exist after migration", storage.query("queue_tasks").isEmpty())
        } finally {
            storage.close()
        }
    }

    @Test
    fun upgradingVersion9AddsQueueWithoutChangingLegacyDownloadOrLibraryRows() {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        databaseFile.parentFile?.mkdirs()
        val version9Database = SQLiteDatabase.openOrCreateDatabase(databaseFile.absolutePath, null)
        try {
            version9Database.execSQL(
                """
                CREATE TABLE videos (
                    id TEXT PRIMARY KEY NOT NULL,
                    url TEXT NOT NULL,
                    title TEXT NOT NULL,
                    thumbnail_url TEXT NOT NULL DEFAULT '',
                    mime_type TEXT NOT NULL DEFAULT '',
                    duration_ms INTEGER NOT NULL DEFAULT 0,
                    size_bytes INTEGER NOT NULL DEFAULT 0,
                    bytes_downloaded INTEGER NOT NULL DEFAULT 0,
                    download_id INTEGER,
                    file_path TEXT NOT NULL DEFAULT '',
                    status TEXT NOT NULL,
                    downloaded_at INTEGER NOT NULL DEFAULT 0,
                    expires_at INTEGER,
                    is_liked INTEGER NOT NULL DEFAULT 0,
                    unliked_at INTEGER,
                    last_error TEXT NOT NULL DEFAULT '',
                    etag TEXT NOT NULL DEFAULT '',
                    last_modified TEXT NOT NULL DEFAULT '',
                    checksum_sha256 TEXT NOT NULL DEFAULT '',
                    authorization_confirmed INTEGER NOT NULL DEFAULT 0,
                    last_opened_at INTEGER,
                    playback_position_ms INTEGER NOT NULL DEFAULT 0,
                    created_at INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            version9Database.execSQL(
                """
                INSERT INTO videos (
                    id, url, title, thumbnail_url, mime_type, duration_ms, size_bytes,
                    bytes_downloaded, download_id, file_path, status, downloaded_at,
                    expires_at, is_liked, unliked_at, last_error, etag, last_modified,
                    checksum_sha256, authorization_confirmed, last_opened_at,
                    playback_position_ms, created_at, updated_at
                ) VALUES (
                    'legacy-video', 'https://cdn.example/video.mp4?rain_source=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa',
                    'Saved video', 'https://cdn.example/thumb.jpg', 'video/mp4', 12345, 67890,
                    67890, 987654, '/managed/legacy-video.mp4', 'READY', 111,
                    222, 1, NULL, '', 'etag-v1', 'Mon, 01 Jan 2024 00:00:00 GMT',
                    'bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb',
                    1, 333, 444, 555, 666
                )
                """.trimIndent()
            )
            version9Database.version = 9
        } finally {
            version9Database.close()
        }

        val storage = SqliteStorage(context)
        try {
            val legacyVideo = storage.query("videos").single()
            assertEquals("legacy-video", legacyVideo["id"])
            assertEquals("987654", legacyVideo["download_id"])
            assertEquals("READY", legacyVideo["status"])
            assertEquals("Saved video", legacyVideo["title"])
            assertEquals("https://cdn.example/video.mp4?rain_source=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", legacyVideo["url"])
            assertEquals("https://cdn.example/thumb.jpg", legacyVideo["thumbnail_url"])
            assertEquals("video/mp4", legacyVideo["mime_type"])
            assertEquals("12345", legacyVideo["duration_ms"])
            assertEquals("67890", legacyVideo["size_bytes"])
            assertEquals("67890", legacyVideo["bytes_downloaded"])
            assertEquals("/managed/legacy-video.mp4", legacyVideo["file_path"])
            assertEquals("111", legacyVideo["downloaded_at"])
            assertEquals("222", legacyVideo["expires_at"])
            assertEquals("1", legacyVideo["is_liked"])
            assertEquals("etag-v1", legacyVideo["etag"])
            assertEquals("Mon, 01 Jan 2024 00:00:00 GMT", legacyVideo["last_modified"])
            assertEquals("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", legacyVideo["checksum_sha256"])
            assertEquals("1", legacyVideo["authorization_confirmed"])
            assertEquals("333", legacyVideo["last_opened_at"])
            assertEquals("444", legacyVideo["playback_position_ms"])
            assertEquals("555", legacyVideo["created_at"])
            assertEquals("666", legacyVideo["updated_at"])
            assertTrue("queue_tasks table must be added during version 9 migration", storage.query("queue_tasks").isEmpty())
        } finally {
            storage.close()
        }
    }


    @Test
    fun upgradingVersion10AddsAudioAndTypedQueueOwnerColumnsWithoutChangingExistingRows() {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        databaseFile.parentFile?.mkdirs()
        val version10Database = SQLiteDatabase.openOrCreateDatabase(databaseFile.absolutePath, null)
        try {
            version10Database.execSQL(
                "CREATE TABLE bookmarks (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, folder TEXT NOT NULL, created_at INTEGER NOT NULL)"
            )
            version10Database.execSQL(
                "INSERT INTO bookmarks VALUES ('keep-bookmark', 'https://example.com', 'Keep', 'Default', 11)"
            )
            version10Database.execSQL(
                "CREATE TABLE videos (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, status TEXT NOT NULL)"
            )
            version10Database.execSQL(
                "INSERT INTO videos VALUES ('keep-video', 'https://example.com/video.mp4', 'Keep video', 'READY')"
            )
            version10Database.execSQL(
                "CREATE TABLE queue_tasks (task_id TEXT PRIMARY KEY NOT NULL, video_id TEXT NOT NULL, state TEXT NOT NULL)"
            )
            version10Database.execSQL(
                "INSERT INTO queue_tasks VALUES ('keep-task', 'keep-video', 'QUEUED')"
            )
            version10Database.version = 10
        } finally {
            version10Database.close()
        }

        val upgraded = SqliteStorage(context)
        try {
            val bookmark = upgraded.query("bookmarks").single()
            assertEquals("keep-bookmark", bookmark["id"])
            assertEquals("https://example.com", bookmark["url"])
            assertEquals("Keep", bookmark["title"])

            val video = upgraded.query("videos").single()
            assertEquals("keep-video", video["id"])
            assertEquals("READY", video["status"])

            val queueTask = upgraded.query("queue_tasks").single()
            assertEquals("keep-task", queueTask["task_id"])
            assertEquals("keep-video", queueTask["video_id"])
            assertEquals("VIDEO", queueTask["media_type"])
            assertEquals("keep-video", queueTask["media_id"])
            assertTrue("audio_records table must be created", upgraded.query("audio_records").isEmpty())
            assertEquals(11, upgraded.readableDatabase.version)
        } finally {
            upgraded.close()
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
