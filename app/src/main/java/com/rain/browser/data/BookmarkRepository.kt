package com.rain.browser.data

import java.net.URI
import java.util.Locale
import java.util.UUID

data class Bookmark(val id: String, val url: String, val title: String, val folder: String, val createdAt: Long)

class BookmarkRepository(private val storage: Storage) {
    fun add(url: String, title: String, folder: String = DEFAULT_FOLDER, now: Long = System.currentTimeMillis()): Bookmark {
        require(isWebUrl(url))
        val safeFolder = normalizeFolder(folder)
        val bookmark = Bookmark(UUID.randomUUID().toString(), url, normalizeTitle(title, url), safeFolder, now)
        storage.set(TABLE, bookmark.id, bookmark.toStorageValues())
        return bookmark
    }

    fun get(id: String): Bookmark? = storage.get(TABLE, id)?.toBookmark()

    fun search(query: String = "", folder: String? = null): List<Bookmark> {
        val term = query.trim()
        val rows = storage.query(TABLE, orderBy = "created_at DESC")
        return rows.mapNotNull { it.toBookmark() }.filter {
            (term.isBlank() || it.title.contains(term, true) || it.url.contains(term, true)) &&
                (folder.isNullOrBlank() || it.folder == folder)
        }
    }

    fun folders(): List<String> {
        val stored = storage.query(FOLDER_TABLE, orderBy = "name ASC").mapNotNull { it["name"] }
        val legacy = storage.query(TABLE).mapNotNull { it["folder"] }
        return (listOf(DEFAULT_FOLDER) + stored + legacy)
            .map { normalizeFolder(it) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedWith(compareBy<String> { it != DEFAULT_FOLDER }.thenBy { it.lowercase(Locale.ROOT) })
    }

    fun createFolder(name: String): String {
        val safeName = normalizeFolder(name)
        require(safeName != DEFAULT_FOLDER) { "The default folder already exists" }
        require(folders().none { it.equals(safeName, true) }) { "A folder with this name already exists" }
        storage.set(FOLDER_TABLE, safeName.lowercase(Locale.ROOT), mapOf("name" to safeName))
        return safeName
    }

    fun renameFolder(oldName: String, newName: String): Boolean {
        val oldFolder = folders().firstOrNull { it.equals(oldName.trim(), true) } ?: return false
        require(oldFolder != DEFAULT_FOLDER) { "The default folder cannot be renamed" }
        val safeName = normalizeFolder(newName)
        require(safeName != DEFAULT_FOLDER) { "The default folder name is reserved" }
        require(folders().none { it.equals(safeName, true) && !it.equals(oldFolder, true) }) {
            "A folder with this name already exists"
        }

        storage.query(TABLE).mapNotNull { it.toBookmark() }
            .filter { it.folder.equals(oldFolder, true) }
            .forEach { bookmark ->
                storage.set(TABLE, bookmark.id, bookmark.copy(folder = safeName).toStorageValues())
            }
        storage.delete(FOLDER_TABLE, oldFolder.lowercase(Locale.ROOT))
        storage.set(FOLDER_TABLE, safeName.lowercase(Locale.ROOT), mapOf("name" to safeName))
        return true
    }

    fun update(id: String, url: String, title: String, folder: String): Bookmark? {
        val existing = get(id) ?: return null
        require(isWebUrl(url))
        val safeFolder = normalizeFolder(folder)
        val updated = existing.copy(
            url = url.trim(),
            title = normalizeTitle(title, url),
            folder = safeFolder
        )
        storage.set(TABLE, id, updated.toStorageValues())
        return updated
    }

    fun delete(id: String): Boolean = storage.delete(TABLE, id) > 0
    fun deleteAll(): Int = storage.delete(TABLE)

    private fun Bookmark.toStorageValues(): Map<String, String> = mapOf(
        "url" to url,
        "title" to title,
        "folder" to folder,
        "created_at" to createdAt.toString()
    )

    private fun Map<String, String>.toBookmark(): Bookmark? = runCatching {
        Bookmark(getValue("id"), getValue("url"), getValue("title"), getValue("folder"), getValue("created_at").toLong())
    }.getOrNull()

    private fun isWebUrl(value: String): Boolean = runCatching {
        val uri = URI(value.trim())
        (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)

    private fun normalizeTitle(title: String, url: String): String =
        title.trim().take(MAX_TITLE_LENGTH).ifBlank { url.trim() }

    private fun normalizeFolder(folder: String): String =
        folder.trim().take(MAX_FOLDER_LENGTH).ifBlank { DEFAULT_FOLDER }

    private companion object {
        const val TABLE = "bookmarks"
        const val FOLDER_TABLE = "bookmark_folders"
        const val DEFAULT_FOLDER = "Bookmarks"
        const val MAX_TITLE_LENGTH = 512
        const val MAX_FOLDER_LENGTH = 80
    }
}
