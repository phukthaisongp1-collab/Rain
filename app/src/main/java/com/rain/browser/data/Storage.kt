package com.rain.browser.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Application-owned persistent storage. Private WebView sessions must never use this store. */
interface Storage {
    fun get(table: String, id: String): Map<String, String>?
    fun set(table: String, id: String, values: Map<String, String>)
    fun query(table: String, selection: String? = null, selectionArgs: Array<String> = emptyArray(), orderBy: String? = null, limit: Int? = null): List<Map<String, String>>
    fun delete(table: String, id: String? = null): Int
}

class SqliteStorage(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION), Storage {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE bookmarks (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, folder TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE history (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, visited_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX history_visited_at_idx ON history(visited_at DESC)")
        db.execSQL("CREATE TABLE resume (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, position_ms INTEGER NOT NULL, updated_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE settings (id TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        createVideosTable(db)
        createAudioTable(db)
        createBookmarkFoldersTable(db)
        createSavedPagesTable(db)
        createRecentlyClosedTable(db)
        createTabSessionTable(db)
        createDismissedDownloadsTable(db)
        createTabGroupsTable(db)
        createQueueTasksTable(db)
        createQueueMediaColumns(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema migrations must be additive; existing user data is never dropped.
        if (oldVersion < 2) {
            db.execSQL("CREATE INDEX IF NOT EXISTS history_visited_at_idx ON history(visited_at DESC)")
        }
        if (oldVersion < 3) {
            createVideosTable(db)
        }
        if (oldVersion < 4) {
            createBookmarkFoldersTable(db)
        }
        if (oldVersion < 5) {
            createSavedPagesTable(db)
        }
        if (oldVersion < 6) {
            createRecentlyClosedTable(db)
        }
        if (oldVersion < 7) {
            createTabSessionTable(db)
        }
        if (oldVersion < 8) {
            createDismissedDownloadsTable(db)
        }
        if (oldVersion < 9) {
            createTabGroupsTable(db)
        }
        if (oldVersion < 10) {
            createQueueTasksTable(db)
        }
        if (oldVersion < 11) {
            createAudioTable(db)
            createQueueMediaColumns(db)
        }
    }

    private fun createSavedPagesTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS saved_pages (id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, source_url TEXT NOT NULL, saved_at INTEGER NOT NULL)")
    }

    private fun createRecentlyClosedTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS recently_closed (id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, closed_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS recently_closed_closed_at_idx ON recently_closed(closed_at DESC)")
    }

    private fun createTabSessionTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS tab_session (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL, updated_at INTEGER NOT NULL)")
    }

    private fun createDismissedDownloadsTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS dismissed_downloads (id TEXT PRIMARY KEY NOT NULL, dismissed_at INTEGER NOT NULL)")
    }

    private fun createTabGroupsTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS tab_groups (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }

    private fun createAudioTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS audio_records (
                id TEXT PRIMARY KEY NOT NULL,
                source_reference TEXT NOT NULL,
                title TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                container TEXT NOT NULL DEFAULT '',
                codec TEXT NOT NULL DEFAULT '',
                duration_ms INTEGER NOT NULL DEFAULT 0,
                size_bytes INTEGER NOT NULL DEFAULT 0,
                bytes_downloaded INTEGER NOT NULL DEFAULT 0,
                file_path TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL,
                downloaded_at INTEGER NOT NULL DEFAULT 0,
                expires_at INTEGER,
                is_liked INTEGER NOT NULL DEFAULT 0,
                last_error TEXT NOT NULL DEFAULT '',
                etag TEXT NOT NULL DEFAULT '',
                last_modified TEXT NOT NULL DEFAULT '',
                checksum_sha256 TEXT NOT NULL DEFAULT '',
                authorization_confirmed INTEGER NOT NULL DEFAULT 0,
                playback_position_ms INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS audio_records_status_created_idx ON audio_records(status, created_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS audio_records_expiry_idx ON audio_records(is_liked, expires_at)")
    }

    private fun createQueueMediaColumns(db: SQLiteDatabase) {
        if (!hasColumn(db, "queue_tasks", "media_type")) {
            db.execSQL("ALTER TABLE queue_tasks ADD COLUMN media_type TEXT NOT NULL DEFAULT 'VIDEO'")
        }
        if (!hasColumn(db, "queue_tasks", "media_id")) {
            db.execSQL("ALTER TABLE queue_tasks ADD COLUMN media_id TEXT NOT NULL DEFAULT ''")
        }
        db.execSQL("UPDATE queue_tasks SET media_type = 'VIDEO', media_id = video_id WHERE media_id = ''")
        db.execSQL(
            """CREATE UNIQUE INDEX IF NOT EXISTS queue_tasks_active_media_idx
                ON queue_tasks(media_type, media_id)
                WHERE state IN ('QUEUED', 'SCHEDULED', 'RUNNING', 'PAUSING', 'PAUSED',
                    'WAITING_FOR_NETWORK', 'NEEDS_AUTHORIZATION', 'RETRY_WAIT',
                    'VERIFYING', 'PENDING_PLAYER_VALIDATION', 'PAUSED_STORAGE')""".trimIndent()
        )
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean =
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == column) return@use true
            }
            false
        }

    private fun createQueueTasksTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS queue_tasks (
                task_id TEXT PRIMARY KEY NOT NULL,
                video_id TEXT NOT NULL,
                media_type TEXT NOT NULL DEFAULT 'VIDEO',
                media_id TEXT NOT NULL DEFAULT '',
                engine TEXT NOT NULL,
                state TEXT NOT NULL,
                selection_fingerprint TEXT NOT NULL,
                selection_data TEXT NOT NULL DEFAULT '',
                source_fingerprint TEXT NOT NULL,
                staging_path TEXT NOT NULL DEFAULT '',
                final_path TEXT NOT NULL DEFAULT '',
                bytes_checkpoint INTEGER NOT NULL DEFAULT 0,
                segment_checkpoint INTEGER NOT NULL DEFAULT 0,
                etag TEXT NOT NULL DEFAULT '',
                last_modified TEXT NOT NULL DEFAULT '',
                safe_error_code TEXT NOT NULL DEFAULT '',
                generation INTEGER NOT NULL DEFAULT 0,
                version INTEGER NOT NULL DEFAULT 0,
                lease_owner TEXT NOT NULL DEFAULT '',
                lease_expires_at INTEGER NOT NULL DEFAULT 0,
                user_initiated INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS queue_tasks_schedule_idx ON queue_tasks(state, created_at ASC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS queue_tasks_video_idx ON queue_tasks(video_id)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS queue_tasks_active_media_idx ON queue_tasks(media_type, media_id) WHERE state IN ('QUEUED', 'SCHEDULED', 'RUNNING', 'PAUSING', 'PAUSED', 'WAITING_FOR_NETWORK', 'NEEDS_AUTHORIZATION', 'RETRY_WAIT', 'VERIFYING', 'PENDING_PLAYER_VALIDATION', 'PAUSED_STORAGE')")
        db.execSQL(
            """CREATE UNIQUE INDEX IF NOT EXISTS queue_tasks_active_video_idx
                ON queue_tasks(video_id)
                WHERE state IN ('QUEUED', 'SCHEDULED', 'RUNNING', 'PAUSING', 'PAUSED',
                    'WAITING_FOR_NETWORK', 'NEEDS_AUTHORIZATION', 'RETRY_WAIT',
                    'VERIFYING', 'PENDING_PLAYER_VALIDATION', 'PAUSED_STORAGE')""".trimIndent()
        )
        db.execSQL(
            """CREATE UNIQUE INDEX IF NOT EXISTS queue_tasks_active_fingerprint_idx
                ON queue_tasks(engine, source_fingerprint, selection_fingerprint)
                WHERE state IN ('QUEUED', 'SCHEDULED', 'RUNNING', 'PAUSING', 'PAUSED',
                    'WAITING_FOR_NETWORK', 'NEEDS_AUTHORIZATION', 'RETRY_WAIT',
                    'VERIFYING', 'PENDING_PLAYER_VALIDATION', 'PAUSED_STORAGE')""".trimIndent()
        )
    }

    private fun createBookmarkFoldersTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS bookmark_folders (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL)")
    }

    private fun createVideosTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS videos (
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
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS videos_status_created_idx ON videos(status, created_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS videos_expiry_idx ON videos(is_liked, expires_at)")
    }

    /** Runs queue mutations under one SQLite transaction. The callback must not retain the database. */
    internal fun <T> runInTransaction(block: (SQLiteDatabase) -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            block(db).also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    override fun get(table: String, id: String): Map<String, String>? {
        val safeTable = requireTable(table)
        return readableDatabase.query(safeTable, null, "id = ?", arrayOf(id), null, null, null, "1")
            .use { cursor -> if (cursor.moveToFirst()) cursor.toStringMap() else null }
    }

    override fun set(table: String, id: String, values: Map<String, String>) {
        val safeTable = requireTable(table)
        require(values.keys.all { it.matches(Regex("[a-z][a-z0-9_]*")) && it != "id" })
        val content = ContentValues().apply {
            put("id", id)
            values.forEach { (key, value) -> put(key, value) }
        }
        writableDatabase.insertWithOnConflict(safeTable, null, content, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun query(table: String, selection: String?, selectionArgs: Array<String>, orderBy: String?, limit: Int?): List<Map<String, String>> {
        val safeTable = requireTable(table)
        require(limit == null || limit in 1..10000)
        require(orderBy == null || orderBy.matches(Regex("[a-z_]+( ASC| DESC)?(, [a-z_]+( ASC| DESC)?)*", RegexOption.IGNORE_CASE)))
        return readableDatabase.query(safeTable, null, selection, selectionArgs, null, null, orderBy, limit?.toString())
            .use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toStringMap()) } }
    }

    override fun delete(table: String, id: String?): Int {
        val safeTable = requireTable(table)
        return if (id == null) writableDatabase.delete(safeTable, null, null)
        else writableDatabase.delete(safeTable, "id = ?", arrayOf(id))
    }

    private fun requireTable(table: String): String {
        require(table in ALLOWED_TABLES) { "Unsupported storage table" }
        return table
    }

    private fun Cursor.toStringMap(): Map<String, String> = buildMap {
        for (index in 0 until columnCount) {
            if (!isNull(index)) put(getColumnName(index), getString(index))
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
        const val DATABASE_VERSION = 11
        val ALLOWED_TABLES = setOf("bookmarks", "bookmark_folders", "history", "resume", "settings", "videos", "saved_pages", "recently_closed", "tab_session", "dismissed_downloads", "tab_groups", "queue_tasks", "audio_records")
    }
}
