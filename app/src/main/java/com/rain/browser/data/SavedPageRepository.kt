package com.rain.browser.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.URI
import java.util.UUID

data class SavedPage(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val savedAt: Long
)

data class SavedPageArchiveTarget(val id: String, val file: File)

class SavedPageRepository(
    context: Context,
    private val storage: Storage
) {
    private val appFilesDirectory = context.filesDir.canonicalFile
    private val savedPagesDirectory = File(context.filesDir, DIRECTORY_NAME)

    fun createArchiveTarget(): SavedPageArchiveTarget {
        val directory = ensureSavedPagesDirectory()
        repeat(5) {
            val id = UUID.randomUUID().toString()
            val file = File(directory, "$id$ARCHIVE_EXTENSION")
            if (!file.exists()) return SavedPageArchiveTarget(id, file)
        }
        error("Could not allocate a Saved Page file")
    }

    fun registerArchive(
        id: String,
        title: String,
        sourceUrl: String,
        savedPath: String,
        now: Long = System.currentTimeMillis()
    ): SavedPage {
        require(isValidId(id)) { "Invalid Saved Page identifier" }
        require(isAllowedSourceUrl(sourceUrl)) { "Invalid Saved Page source URL" }

        val expectedFile = archiveFile(id)
        val returnedFile = File(savedPath).canonicalFile
        require(returnedFile == expectedFile.canonicalFile) { "Saved archive path does not match its target" }
        require(expectedFile.isFile && expectedFile.length() > 0L) { "Saved archive is missing or empty" }

        val page = SavedPage(
            id = id,
            title = title.trim().take(MAX_TITLE_LENGTH).ifBlank { sourceUrl.trim() },
            sourceUrl = sourceUrl.trim(),
            savedAt = now
        )
        storage.set(
            TABLE,
            id,
            mapOf(
                "title" to page.title,
                "source_url" to page.sourceUrl,
                "saved_at" to page.savedAt.toString()
            )
        )
        return page
    }

    fun list(): List<SavedPage> = storage.query(TABLE, orderBy = "saved_at DESC")
        .mapNotNull { it.toSavedPage() }
        .filter { openArchiveFile(it.id) != null }

    fun get(id: String): SavedPage? {
        if (!isValidId(id)) return null
        return storage.get(TABLE, id)?.toSavedPage()?.takeIf { openArchiveFile(id) != null }
    }

    fun openArchiveFile(id: String): File? {
        if (!isValidId(id) || storage.get(TABLE, id) == null) return null
        return runCatching {
            val directory = ensureSavedPagesDirectory()
            val file = File(directory, "$id$ARCHIVE_EXTENSION").canonicalFile
            if (file.parentFile == directory.canonicalFile && file.isFile && file.length() > 0L) file else null
        }.getOrNull()
    }

    fun contentUri(id: String): Uri? {
        if (get(id) == null) return null
        return Uri.Builder()
            .scheme("content")
            .authority(CONTENT_AUTHORITY)
            .appendPath("archive")
            .appendPath("$id$ARCHIVE_EXTENSION")
            .build()
    }

    fun delete(id: String): Boolean {
        if (!isValidId(id)) return false
        val fileDeleted = runCatching { archiveFile(id).delete() }.getOrDefault(false)
        val rowDeleted = storage.delete(TABLE, id) > 0
        return fileDeleted || rowDeleted
    }

    private fun ensureSavedPagesDirectory(): File {
        val directory = savedPagesDirectory.canonicalFile
        require(directory.parentFile == appFilesDirectory) { "Saved Pages directory escaped app storage" }
        if (!directory.exists()) check(directory.mkdirs()) { "Could not create Saved Pages storage" }
        check(directory.isDirectory) { "Saved Pages storage is unavailable" }
        return directory
    }

    private fun archiveFile(id: String): File {
        require(isValidId(id)) { "Invalid Saved Page identifier" }
        val directory = ensureSavedPagesDirectory()
        val file = File(directory, "$id$ARCHIVE_EXTENSION").canonicalFile
        require(file.parentFile == directory.canonicalFile) { "Saved archive path escaped its directory" }
        return file
    }

    private fun Map<String, String>.toSavedPage(): SavedPage? = runCatching {
        val id = getValue("id")
        require(isValidId(id))
        SavedPage(
            id = id,
            title = getValue("title"),
            sourceUrl = getValue("source_url"),
            savedAt = getValue("saved_at").toLong()
        ).also { require(isAllowedSourceUrl(it.sourceUrl)) }
    }.getOrNull()

    private fun isAllowedSourceUrl(value: String): Boolean = runCatching {
        val uri = URI(value.trim())
        (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)

    private fun isValidId(value: String): Boolean = runCatching {
        UUID.fromString(value).toString() == value
    }.getOrDefault(false)

    companion object {
        const val CONTENT_AUTHORITY = "com.rain.browser.savedpages"
        const val ASSET_HOST = "appassets.androidplatform.net"
        const val DIRECTORY_NAME = "saved_pages"
        const val ARCHIVE_EXTENSION = ".mht"
        const val TABLE = "saved_pages"
        const val MAX_TITLE_LENGTH = 512

        fun isSavedPageAssetOrigin(rawOrigin: String): Boolean = runCatching {
            val uri = Uri.parse(rawOrigin)
            uri.scheme.equals("https", true) &&
                uri.host.equals(ASSET_HOST, true)
        }.getOrDefault(false)

        fun isSavedPageUrl(rawUrl: String): Boolean = runCatching {
            val uri = Uri.parse(rawUrl)
            uri.scheme.equals("content", true) &&
                uri.authority == CONTENT_AUTHORITY &&
                uri.userInfo == null &&
                uri.query == null &&
                uri.fragment == null &&
                uri.pathSegments.size == 2 &&
                uri.pathSegments[0] == "archive" &&
                Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.mht$")
                    .matches(uri.pathSegments[1])

        }.getOrDefault(false)
    }
}

