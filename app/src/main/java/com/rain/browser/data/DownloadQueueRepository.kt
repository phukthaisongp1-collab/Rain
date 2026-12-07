package com.rain.browser.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import java.util.UUID

enum class QueueEngine { DIRECT, HLS, AUDIO, DASH }

enum class QueueMediaType { VIDEO, AUDIO }

enum class QueueTaskState {
    QUEUED, SCHEDULED, RUNNING, PAUSING, PAUSED,
    WAITING_FOR_NETWORK, NEEDS_AUTHORIZATION, RETRY_WAIT,
    VERIFYING, PENDING_PLAYER_VALIDATION, READY,
    FAILED, FAILED_CORRUPTED, CANCELED, PAUSED_STORAGE
}

data class QueueTask(
    val taskId: String,
    val videoId: String,
    val engine: QueueEngine,
    val state: QueueTaskState,
    val selectionFingerprint: String,
    val selectionData: String,
    val sourceFingerprint: String,
    val stagingPath: String,
    val finalPath: String,
    val bytesCheckpoint: Long,
    val segmentCheckpoint: Long,
    val etag: String,
    val lastModified: String,
    val safeErrorCode: String,
    val generation: Long,
    val version: Long,
    val leaseOwner: String,
    val leaseExpiresAt: Long,
    val userInitiated: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val mediaType: QueueMediaType = QueueMediaType.VIDEO,
    val mediaId: String = videoId
)

/**
 * Transactional persistence and lifecycle guard for the shared media queue.
 * Authentication headers, cookies and signed source URLs are deliberately not stored here.
 */
class DownloadQueueRepository(private val storage: SqliteStorage) {

    fun enqueue(
        videoId: String,
        engine: QueueEngine,
        selectionFingerprint: String,
        selectionData: String,
        sourceFingerprint: String,
        stagingPath: String,
        finalPath: String,
        mediaType: QueueMediaType = QueueMediaType.VIDEO,
        mediaId: String = videoId,
        now: Long = System.currentTimeMillis()
    ): QueueTask {
        require(videoId.isNotBlank() && mediaId.isNotBlank())
        requireFingerprint(selectionFingerprint)
        requireFingerprint(sourceFingerprint)
        require(now >= 0L)
        require(selectionData.length <= MAX_SELECTION_DATA_LENGTH)
        require(stagingPath.length <= MAX_PATH_LENGTH && finalPath.length <= MAX_PATH_LENGTH)

        return storage.runInTransaction { db ->
            findActiveTaskByMediaId(db, mediaType, mediaId)?.let { active ->
                if (active.engine == engine &&
                    active.mediaType == mediaType && active.mediaId == mediaId &&
                    active.sourceFingerprint == sourceFingerprint &&
                    active.selectionFingerprint == selectionFingerprint
                ) return@runInTransaction active
                throw IllegalStateException(
                    "This video already has an active queue task. Cancel it before changing the selected stream."
                )
            }
            findActiveDuplicate(db, engine, sourceFingerprint, selectionFingerprint)?.let { duplicate ->
                if (duplicate.mediaType == mediaType && duplicate.mediaId == mediaId) return@runInTransaction duplicate
                throw IllegalStateException(
                    "This media source is already queued under another library record."
                )
            }
            val task = QueueTask(
                taskId = UUID.randomUUID().toString(),
                videoId = videoId,
                engine = engine,
                state = QueueTaskState.QUEUED,
                selectionFingerprint = selectionFingerprint,
                selectionData = selectionData,
                sourceFingerprint = sourceFingerprint,
                stagingPath = stagingPath,
                finalPath = finalPath,
                bytesCheckpoint = 0L,
                segmentCheckpoint = 0L,
                etag = "",
                lastModified = "",
                safeErrorCode = "",
                generation = 0L,
                version = 0L,
                leaseOwner = "",
                leaseExpiresAt = 0L,
                userInitiated = true,
                createdAt = now,
                updatedAt = now,
                mediaType = mediaType,
                mediaId = mediaId
            )
            try {
                db.insertOrThrow(TABLE, null, task.toContentValues())
            } catch (_: SQLiteConstraintException) {
                findActiveTaskByMediaId(db, mediaType, mediaId)?.takeIf {
                    it.engine == engine && it.mediaType == mediaType && it.mediaId == mediaId &&
                        it.sourceFingerprint == sourceFingerprint &&
                        it.selectionFingerprint == selectionFingerprint
                } ?: findActiveDuplicate(db, engine, sourceFingerprint, selectionFingerprint)
                    ?.takeIf { it.mediaType == mediaType && it.mediaId == mediaId }
                    ?: throw IllegalStateException("Queue task could not be inserted.")
            }
            task
        }
    }

    fun get(taskId: String): QueueTask? =
        storage.readableDatabase.query(TABLE, null, "task_id = ?", arrayOf(taskId), null, null, null, "1")
            .use { cursor -> if (cursor.moveToFirst()) cursor.toQueueTask() else null }

    fun list(states: Set<QueueTaskState>? = null): List<QueueTask> {
        val selection = states?.takeIf { it.isNotEmpty() }?.let {
            "state IN (${it.joinToString(",") { "?" }})"
        }
        val args = states?.map { it.name }?.toTypedArray() ?: emptyArray()
        return storage.readableDatabase.query(TABLE, null, selection, args, null, null, "created_at ASC, rowid ASC")
            .use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toQueueTask()) } }
    }

    /** Called only when Android starts a fresh UIDT batch after an interrupted prior process. */
    fun recoverInterruptedTasks(now: Long = System.currentTimeMillis()): Int {
        require(now >= 0L)
        return storage.runInTransaction { db ->
            val runningValues = ContentValues().apply {
                put("state", QueueTaskState.QUEUED.name)
                put("generation", 1L)
                put("version", 1L)
                put("lease_owner", "")
                put("lease_expires_at", 0L)
                put("updated_at", now)
            }
            val runningCount = db.rawQuery(
                "SELECT task_id, generation, version FROM $TABLE WHERE state IN (?, ?)",
                arrayOf(QueueTaskState.RUNNING.name, QueueTaskState.VERIFYING.name)
            ).use { cursor ->
                val rows = mutableListOf<Triple<String, Long, Long>>()
                while (cursor.moveToNext()) {
                    rows += Triple(cursor.getString(0), cursor.getLong(1), cursor.getLong(2))
                }
                rows
            }.count { (taskId, generation, version) ->
                val values = ContentValues(runningValues).apply {
                    put("generation", generation + 1L)
                    put("version", version + 1L)
                }
                db.update(
                    TABLE, values, "task_id = ? AND state IN (?, ?) AND generation = ? AND version = ?",
                    arrayOf(taskId, QueueTaskState.RUNNING.name, QueueTaskState.VERIFYING.name, generation.toString(), version.toString())
                ) == 1
            }
            db.execSQL(
                """UPDATE $TABLE SET state = ?, lease_owner = '', lease_expires_at = 0,
                    version = version + 1, updated_at = ? WHERE state = ?""",
                arrayOf(QueueTaskState.PAUSED.name, now, QueueTaskState.PAUSING.name)
            )
            runningCount
        }
    }

    /** Claims the oldest queued task while enforcing the global Direct + HLS concurrency limit. */
    fun claimNext(workerId: String, leaseDurationMs: Long, now: Long = System.currentTimeMillis()): QueueTask? {
        require(workerId.isNotBlank() && workerId.length <= MAX_WORKER_ID_LENGTH)
        require(leaseDurationMs in 1L..MAX_LEASE_DURATION_MS && now >= 0L)
        return storage.runInTransaction { db ->
            db.execSQL(
                """UPDATE $TABLE SET state = ?, lease_owner = '', lease_expires_at = 0,
                    generation = generation + 1, version = version + 1, updated_at = ?
                    WHERE state = ? AND lease_expires_at > 0 AND lease_expires_at <= ?""",
                arrayOf(QueueTaskState.QUEUED.name, now, QueueTaskState.RUNNING.name, now)
            )
            val activeCount = db.rawQuery(
                "SELECT COUNT(*) FROM $TABLE WHERE state IN (?, ?)",
                arrayOf(QueueTaskState.RUNNING.name, QueueTaskState.PAUSING.name)
            ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            if (activeCount >= GLOBAL_CONCURRENCY_LIMIT) return@runInTransaction null

            val candidate = db.query(
                TABLE, null, "state = ?", arrayOf(QueueTaskState.QUEUED.name),
                null, null, "created_at ASC, rowid ASC", "1"
            ).use { if (it.moveToFirst()) it.toQueueTask() else null } ?: return@runInTransaction null

            val values = ContentValues().apply {
                put("state", QueueTaskState.RUNNING.name)
                put("lease_owner", workerId)
                put("lease_expires_at", now + leaseDurationMs)
                put("version", candidate.version + 1L)
                put("updated_at", now)
            }
            val changed = db.update(
                TABLE, values, "task_id = ? AND state = ? AND version = ?",
                arrayOf(candidate.taskId, QueueTaskState.QUEUED.name, candidate.version.toString())
            )
            if (changed != 1) null else candidate.copy(
                state = QueueTaskState.RUNNING,
                leaseOwner = workerId,
                leaseExpiresAt = now + leaseDurationMs,
                version = candidate.version + 1L,
                updatedAt = now
            )
        }
    }

    /** Compare-and-set transition; callbacks from an older execution generation are rejected. */
    fun transition(
        taskId: String,
        expectedState: QueueTaskState,
        nextState: QueueTaskState,
        expectedGeneration: Long,
        safeErrorCode: String = "",
        workerId: String? = null,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        require(now >= 0L)
        require(safeErrorCode.matches(SAFE_ERROR_PATTERN))
        require(nextState in ALLOWED_TRANSITIONS[expectedState].orEmpty()) {
            "Invalid queue state transition: ${expectedState.name} -> ${nextState.name}"
        }
        return storage.runInTransaction { db ->
            val current = getInTransaction(db, taskId) ?: return@runInTransaction false
            if (current.state != expectedState || current.generation != expectedGeneration ||
                (workerId != null && current.leaseOwner != workerId)
            ) {
                return@runInTransaction false
            }
            val values = ContentValues().apply {
                put("state", nextState.name)
                put("safe_error_code", safeErrorCode)
                put("version", current.version + 1L)
                put("updated_at", now)
                if (nextState != QueueTaskState.RUNNING && nextState != QueueTaskState.PAUSING) {
                    put("lease_owner", "")
                    put("lease_expires_at", 0L)
                }
            }
            db.update(
                TABLE, values,
                "task_id = ? AND state = ? AND generation = ? AND version = ?",
                arrayOf(taskId, expectedState.name, expectedGeneration.toString(), current.version.toString())
            ) == 1
        }
    }

    /** Progress is accepted only from the current RUNNING generation and current lease owner. */
    fun checkpoint(
        taskId: String,
        workerId: String,
        generation: Long,
        bytes: Long,
        segment: Long,
        etag: String = "",
        lastModified: String = "",
        now: Long = System.currentTimeMillis()
    ): Boolean {
        require(bytes >= 0L && segment >= 0L && now >= 0L)
        require(etag.length <= MAX_VALIDATOR_LENGTH && lastModified.length <= MAX_VALIDATOR_LENGTH)
        return storage.runInTransaction { db ->
            val current = getInTransaction(db, taskId) ?: return@runInTransaction false
            if (current.state != QueueTaskState.RUNNING || current.generation != generation ||
                current.leaseOwner != workerId
            ) return@runInTransaction false
            val values = ContentValues().apply {
                put("bytes_checkpoint", bytes)
                put("segment_checkpoint", segment)
                if (etag.isNotBlank()) put("etag", etag)
                if (lastModified.isNotBlank()) put("last_modified", lastModified)
                put("version", current.version + 1L)
                put("updated_at", now)
            }
            db.update(
                TABLE, values,
                "task_id = ? AND state = ? AND generation = ? AND lease_owner = ? AND version = ?",
                arrayOf(taskId, QueueTaskState.RUNNING.name, generation.toString(), workerId, current.version.toString())
            ) == 1
        }
    }

    fun updatePaths(
        taskId: String,
        workerId: String,
        generation: Long,
        stagingPath: String,
        finalPath: String,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        require(workerId.isNotBlank())
        require(stagingPath.length <= MAX_PATH_LENGTH && finalPath.length <= MAX_PATH_LENGTH)
        require(now >= 0L)
        return storage.runInTransaction { db ->
            val current = getInTransaction(db, taskId) ?: return@runInTransaction false
            if (current.state != QueueTaskState.RUNNING || current.generation != generation ||
                current.leaseOwner != workerId
            ) return@runInTransaction false
            val values = ContentValues().apply {
                put("staging_path", stagingPath)
                put("final_path", finalPath)
                put("version", current.version + 1L)
                put("updated_at", now)
            }
            db.update(
                TABLE, values,
                "task_id = ? AND state = ? AND generation = ? AND lease_owner = ? AND version = ?",
                arrayOf(taskId, QueueTaskState.RUNNING.name, generation.toString(), workerId, current.version.toString())
            ) == 1
        }
    }

    /** Syncs an already validated package into the queue's separate Player-validation gate. */
    fun markPendingPlayerValidation(
        taskId: String,
        expectedGeneration: Long,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        require(now >= 0L)
        return storage.runInTransaction { db ->
            val current = getInTransaction(db, taskId) ?: return@runInTransaction false
            if (current.generation != expectedGeneration || current.state !in setOf(
                    QueueTaskState.RUNNING,
                    QueueTaskState.VERIFYING,
                    QueueTaskState.QUEUED,
                    QueueTaskState.SCHEDULED,
                    QueueTaskState.PAUSED
                )
            ) return@runInTransaction false
            val values = ContentValues().apply {
                put("state", QueueTaskState.PENDING_PLAYER_VALIDATION.name)
                put("lease_owner", "")
                put("lease_expires_at", 0L)
                put("version", current.version + 1L)
                put("updated_at", now)
            }
            db.update(
                TABLE, values, "task_id = ? AND generation = ? AND version = ?",
                arrayOf(taskId, expectedGeneration.toString(), current.version.toString())
            ) == 1
        }
    }

    /** Only the caller that has verified VideoRepository is READY may close this queue task. */
    fun markReadyAfterPlayerValidation(
        taskId: String,
        expectedGeneration: Long,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        require(now >= 0L)
        return storage.runInTransaction { db ->
            val current = getInTransaction(db, taskId) ?: return@runInTransaction false
            if (current.generation != expectedGeneration || current.state !in setOf(
                    QueueTaskState.RUNNING,
                    QueueTaskState.VERIFYING,
                    QueueTaskState.PENDING_PLAYER_VALIDATION,
                    QueueTaskState.PAUSED,
                    QueueTaskState.QUEUED,
                    QueueTaskState.SCHEDULED
                )
            ) return@runInTransaction false
            val values = ContentValues().apply {
                put("state", QueueTaskState.READY.name)
                put("lease_owner", "")
                put("lease_expires_at", 0L)
                put("safe_error_code", "")
                put("version", current.version + 1L)
                put("updated_at", now)
            }
            db.update(
                TABLE, values, "task_id = ? AND generation = ? AND version = ?",
                arrayOf(taskId, expectedGeneration.toString(), current.version.toString())
            ) == 1
        }
    }

    /** Explicit retry creates a new generation so late callbacks from the old worker cannot win. */
    fun retry(taskId: String, now: Long = System.currentTimeMillis()): Boolean {
        require(now >= 0L)
        return storage.runInTransaction { db ->
            val current = getInTransaction(db, taskId) ?: return@runInTransaction false
            if (current.state !in RETRIABLE_STATES) return@runInTransaction false
            val values = ContentValues().apply {
                put("state", QueueTaskState.QUEUED.name)
                put("generation", current.generation + 1L)
                put("version", current.version + 1L)
                put("lease_owner", "")
                put("lease_expires_at", 0L)
                put("safe_error_code", "")
                put("updated_at", now)
            }
            db.update(
                TABLE, values, "task_id = ? AND state = ? AND version = ?",
                arrayOf(taskId, current.state.name, current.version.toString())
            ) == 1
        }
    }

    private fun findActiveTaskByMediaId(
        db: SQLiteDatabase,
        mediaType: QueueMediaType,
        mediaId: String
    ): QueueTask? = db.query(
            TABLE, null,
            "media_type = ? AND media_id = ? AND state NOT IN (?, ?, ?, ?)",
            arrayOf(
                mediaType.name, mediaId, QueueTaskState.READY.name, QueueTaskState.FAILED.name,
                QueueTaskState.FAILED_CORRUPTED.name, QueueTaskState.CANCELED.name
            ),
            null, null, null, "1"
        ).use { if (it.moveToFirst()) it.toQueueTask() else null }

    private fun findActiveDuplicate(
        db: SQLiteDatabase,
        engine: QueueEngine,
        sourceFingerprint: String,
        selectionFingerprint: String
    ): QueueTask? = db.query(
        TABLE, null,
        "engine = ? AND source_fingerprint = ? AND selection_fingerprint = ? AND state NOT IN (?, ?, ?, ?)",
        arrayOf(
            engine.name, sourceFingerprint, selectionFingerprint,
            QueueTaskState.READY.name, QueueTaskState.FAILED.name,
            QueueTaskState.FAILED_CORRUPTED.name, QueueTaskState.CANCELED.name
        ),
        null, null, null, "1"
    ).use { if (it.moveToFirst()) it.toQueueTask() else null }

    private fun getInTransaction(db: SQLiteDatabase, taskId: String): QueueTask? =
        db.query(TABLE, null, "task_id = ?", arrayOf(taskId), null, null, null, "1")
            .use { if (it.moveToFirst()) it.toQueueTask() else null }

    private fun QueueTask.toContentValues() = ContentValues().apply {
        put("task_id", taskId)
        put("video_id", videoId)
        put("media_type", mediaType.name)
        put("media_id", mediaId)
        put("engine", engine.name)
        put("state", state.name)
        put("selection_fingerprint", selectionFingerprint)
        put("selection_data", selectionData)
        put("source_fingerprint", sourceFingerprint)
        put("staging_path", stagingPath)
        put("final_path", finalPath)
        put("bytes_checkpoint", bytesCheckpoint)
        put("segment_checkpoint", segmentCheckpoint)
        put("etag", etag)
        put("last_modified", lastModified)
        put("safe_error_code", safeErrorCode)
        put("generation", generation)
        put("version", version)
        put("lease_owner", leaseOwner)
        put("lease_expires_at", leaseExpiresAt)
        put("user_initiated", if (userInitiated) 1 else 0)
        put("created_at", createdAt)
        put("updated_at", updatedAt)
    }

    private fun Cursor.toQueueTask() = QueueTask(
        taskId = getString(getColumnIndexOrThrow("task_id")),
        videoId = getString(getColumnIndexOrThrow("video_id")),
        engine = QueueEngine.valueOf(getString(getColumnIndexOrThrow("engine"))),
        state = QueueTaskState.valueOf(getString(getColumnIndexOrThrow("state"))),
        selectionFingerprint = getString(getColumnIndexOrThrow("selection_fingerprint")),
        selectionData = getString(getColumnIndexOrThrow("selection_data")),
        sourceFingerprint = getString(getColumnIndexOrThrow("source_fingerprint")),
        stagingPath = getString(getColumnIndexOrThrow("staging_path")),
        finalPath = getString(getColumnIndexOrThrow("final_path")),
        bytesCheckpoint = getLong(getColumnIndexOrThrow("bytes_checkpoint")),
        segmentCheckpoint = getLong(getColumnIndexOrThrow("segment_checkpoint")),
        etag = getString(getColumnIndexOrThrow("etag")),
        lastModified = getString(getColumnIndexOrThrow("last_modified")),
        safeErrorCode = getString(getColumnIndexOrThrow("safe_error_code")),
        generation = getLong(getColumnIndexOrThrow("generation")),
        version = getLong(getColumnIndexOrThrow("version")),
        leaseOwner = getString(getColumnIndexOrThrow("lease_owner")),
        leaseExpiresAt = getLong(getColumnIndexOrThrow("lease_expires_at")),
        userInitiated = getInt(getColumnIndexOrThrow("user_initiated")) == 1,
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at")),
        mediaType = QueueMediaType.valueOf(getString(getColumnIndexOrThrow("media_type"))),
        mediaId = getString(getColumnIndexOrThrow("media_id"))
    )

    private fun requireFingerprint(value: String) {
        require(value.matches(FINGERPRINT_PATTERN)) { "Fingerprints must be lowercase SHA-256 hex values." }
    }

    companion object {
        const val GLOBAL_CONCURRENCY_LIMIT = 2
        private const val TABLE = "queue_tasks"
        private const val MAX_SELECTION_DATA_LENGTH = 8192
        private const val MAX_PATH_LENGTH = 4096
        private const val MAX_WORKER_ID_LENGTH = 128
        private const val MAX_VALIDATOR_LENGTH = 1024
        private const val MAX_LEASE_DURATION_MS = 24L * 60L * 60L * 1000L
        private val FINGERPRINT_PATTERN = Regex("[a-f0-9]{64}")
        private val SAFE_ERROR_PATTERN = Regex("[A-Z0-9_]{0,64}")
        private val RETRIABLE_STATES = setOf(
            QueueTaskState.FAILED, QueueTaskState.FAILED_CORRUPTED,
            QueueTaskState.CANCELED, QueueTaskState.PAUSED,
            QueueTaskState.PAUSED_STORAGE, QueueTaskState.NEEDS_AUTHORIZATION,
            QueueTaskState.WAITING_FOR_NETWORK
        )
        private val ALLOWED_TRANSITIONS = mapOf(
            QueueTaskState.QUEUED to setOf(QueueTaskState.SCHEDULED, QueueTaskState.RUNNING, QueueTaskState.PAUSED, QueueTaskState.CANCELED, QueueTaskState.WAITING_FOR_NETWORK, QueueTaskState.NEEDS_AUTHORIZATION),
            QueueTaskState.SCHEDULED to setOf(QueueTaskState.RUNNING, QueueTaskState.PAUSED, QueueTaskState.CANCELED, QueueTaskState.WAITING_FOR_NETWORK, QueueTaskState.NEEDS_AUTHORIZATION),
            QueueTaskState.RUNNING to setOf(QueueTaskState.PAUSING, QueueTaskState.PAUSED, QueueTaskState.WAITING_FOR_NETWORK, QueueTaskState.NEEDS_AUTHORIZATION, QueueTaskState.RETRY_WAIT, QueueTaskState.VERIFYING, QueueTaskState.FAILED, QueueTaskState.FAILED_CORRUPTED, QueueTaskState.CANCELED, QueueTaskState.PAUSED_STORAGE),
            QueueTaskState.PAUSING to setOf(QueueTaskState.PAUSED, QueueTaskState.CANCELED, QueueTaskState.FAILED, QueueTaskState.NEEDS_AUTHORIZATION),
            QueueTaskState.PAUSED to setOf(QueueTaskState.QUEUED, QueueTaskState.CANCELED),
            QueueTaskState.WAITING_FOR_NETWORK to setOf(QueueTaskState.QUEUED, QueueTaskState.PAUSED, QueueTaskState.CANCELED, QueueTaskState.NEEDS_AUTHORIZATION),
            QueueTaskState.NEEDS_AUTHORIZATION to setOf(QueueTaskState.QUEUED, QueueTaskState.PAUSED, QueueTaskState.CANCELED),
            QueueTaskState.RETRY_WAIT to setOf(QueueTaskState.QUEUED, QueueTaskState.FAILED, QueueTaskState.CANCELED, QueueTaskState.NEEDS_AUTHORIZATION),
            QueueTaskState.VERIFYING to setOf(QueueTaskState.PENDING_PLAYER_VALIDATION, QueueTaskState.PAUSED, QueueTaskState.FAILED, QueueTaskState.FAILED_CORRUPTED, QueueTaskState.CANCELED, QueueTaskState.NEEDS_AUTHORIZATION),
            QueueTaskState.PENDING_PLAYER_VALIDATION to setOf(QueueTaskState.READY, QueueTaskState.FAILED, QueueTaskState.FAILED_CORRUPTED, QueueTaskState.CANCELED),
            QueueTaskState.PAUSED_STORAGE to setOf(QueueTaskState.QUEUED, QueueTaskState.CANCELED)
        )
    }
}
