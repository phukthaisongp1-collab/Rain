package com.rain.browser.data

import android.app.DownloadManager
import android.database.Cursor
import android.content.ContentResolver

data class DownloadEntry(
    val id: Long,
    val title: String,
    val sourceUrl: String,
    val localUri: String?,
    val mimeType: String?,
    val status: Int,
    val reason: Int,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val lastModified: Long,
    val fileAvailable: Boolean
)

class DownloadRepository(
    private val storage: Storage,
    private val contentResolver: ContentResolver? = null
) {

    fun list(manager: DownloadManager): List<DownloadEntry> {
        val hiddenIds = storage.query("dismissed_downloads").mapNotNull { it["id"]?.toLongOrNull() }.toSet()
        val cursor = runCatching { manager.query(DownloadManager.Query()) }.getOrNull() ?: return emptyList()
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getLongColumn(DownloadManager.COLUMN_ID) ?: continue
                    if (id in hiddenIds) continue
                    val status = it.getLongColumn(DownloadManager.COLUMN_STATUS)?.toInt()
                        ?: DownloadManager.STATUS_FAILED
                    add(
                        DownloadEntry(
                            id = id,
                            title = it.getStringColumn(DownloadManager.COLUMN_TITLE).orEmpty(),
                            sourceUrl = it.getStringColumn(DownloadManager.COLUMN_URI).orEmpty(),
                            localUri = it.getStringColumn(DownloadManager.COLUMN_LOCAL_URI),
                            mimeType = it.getStringColumn(DownloadManager.COLUMN_MEDIA_TYPE),
                            status = status,
                            reason = it.getLongColumn(DownloadManager.COLUMN_REASON)?.toInt() ?: 0,
                            bytesDownloaded = it.getLongColumn(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR) ?: 0L,
                            totalBytes = it.getLongColumn(DownloadManager.COLUMN_TOTAL_SIZE_BYTES) ?: -1L,
                            lastModified = it.getLongColumn(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP) ?: 0L,
                            fileAvailable = status != DownloadManager.STATUS_SUCCESSFUL || isFileAvailable(manager, id)
                        )
                    )
                }
            }.sortedByDescending { entry -> entry.lastModified }
        }
    }

    fun dismiss(id: Long): Boolean {
        require(id > 0)
        return runCatching {
            storage.set("dismissed_downloads", id.toString(), mapOf("dismissed_at" to System.currentTimeMillis().toString()))
            true
        }.getOrDefault(false)
    }

    fun deleteFile(manager: DownloadManager, id: Long): Boolean {
        require(id > 0)
        val removed: Int = runCatching { manager.remove(id) }.getOrDefault(0)
        return removed > 0
    }

    private fun isFileAvailable(manager: DownloadManager, id: Long): Boolean {
        val resolver = contentResolver ?: return false
        val uri = runCatching { manager.getUriForDownloadedFile(id) }.getOrNull() ?: return false
        return runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    private fun Cursor.getStringColumn(name: String): String? {
        val index = getColumnIndex(name)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun Cursor.getLongColumn(name: String): Long? {
        val index = getColumnIndex(name)
        return if (index >= 0 && !isNull(index)) getLong(index) else null
    }
}
