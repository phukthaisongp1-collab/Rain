package com.rain.browser.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.FileNotFoundException

/**
 * Read-only access to registered Saved Page archives.
 * Only this application can resolve the provider authority.
 */
class SavedPageContentProvider : ContentProvider() {
    private lateinit var repository: SavedPageRepository

    override fun onCreate(): Boolean {
        val appContext = context?.applicationContext ?: return false
        repository = SavedPageRepository(appContext, SqliteStorage(appContext))
        return true
    }

    override fun getType(uri: Uri): String? {
        return if (resolveArchive(uri) != null) MHTML_MIME_TYPE else null
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Saved Pages are read-only")
        val file = resolveArchive(uri) ?: throw FileNotFoundException("Saved Page not found")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        throw UnsupportedOperationException("Directory queries are not supported")
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        throw UnsupportedOperationException("Saved Pages are read-only")
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        throw UnsupportedOperationException("Saved Pages are read-only")
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        throw UnsupportedOperationException("Saved Pages are read-only")
    }

    private fun resolveArchive(uri: Uri) = runCatching {
        if (uri.scheme != "content" ||
            uri.authority != SavedPageRepository.CONTENT_AUTHORITY ||
            uri.query != null ||
            uri.fragment != null ||
            uri.userInfo != null
        ) return@runCatching null

        val segments = uri.pathSegments
        if (segments.size != 2 || segments[0] != "archive") return@runCatching null
        val filename = segments[1]
        if (!filename.endsWith(SavedPageRepository.ARCHIVE_EXTENSION)) return@runCatching null
        val id = filename.removeSuffix(SavedPageRepository.ARCHIVE_EXTENSION)
        repository.openArchiveFile(id)
    }.getOrNull()

    private companion object {
        const val MHTML_MIME_TYPE = "multipart/related"
    }
}
