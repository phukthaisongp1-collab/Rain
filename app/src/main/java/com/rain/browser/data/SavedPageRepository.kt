package com.rain.browser.data

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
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

    fun archiveUrl(id: String): String? {
        if (get(id) == null) return null
        return "$ASSET_BASE_URL/$id$ARCHIVE_EXTENSION"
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
        const val ASSET_HOST = "appassets.androidplatform.net"
        const val ASSET_BASE_URL = "https://$ASSET_HOST/saved-pages"
        const val DIRECTORY_NAME = "saved_pages"
        const val ARCHIVE_EXTENSION = ".mht"
        const val TABLE = "saved_pages"
        const val MAX_TITLE_LENGTH = 512

        fun isSavedPageAssetOrigin(rawOrigin: String): Boolean = runCatching {
            val uri = Uri.parse(rawOrigin)
            uri.scheme.equals("https", true) &&
                uri.host.equals(ASSET_HOST, true) &&
                uri.port == -1 &&
                uri.userInfo == null
        }.getOrDefault(false)

        fun isSavedPageUrl(rawUrl: String): Boolean = runCatching {
            val uri = Uri.parse(rawUrl)
            uri.scheme.equals("https", true) &&
                uri.host.equals(ASSET_HOST, true) &&
                uri.port == -1 &&
                uri.userInfo == null &&
                uri.query == null &&
                uri.fragment == null &&
                Regex("^/saved-pages/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.mht$").matches(uri.path.orEmpty())
        }.getOrDefault(false)
    }
}

/**
 * Serves only registered, app-owned MHTML archives through the reserved app-assets origin.
 */
class SavedPageAssetLoader(repository: SavedPageRepository) {
    private val assetLoader = WebViewAssetLoader.Builder()
        .addPathHandler("/saved-pages/", object : WebViewAssetLoader.PathHandler {
            override fun handle(path: String): WebResourceResponse? {
                val archiveName = path.removePrefix("/")
                val match = Regex("^([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.mht$")
                    .matchEntire(archiveName) ?: return notFoundResponse()
                val id = match.groupValues[1]

                val file = repository.openArchiveFile(id) ?: return notFoundResponse()
                return runCatching {
                    WebResourceResponse(
                        "multipart/related",
                        null,
                        200,
                        "OK",
                        mapOf(
                            "Cache-Control" to "no-store",
                            "X-Content-Type-Options" to "nosniff"
                        ),
                        file.inputStream()
                    )
                }.getOrElse { notFoundResponse() }
            }
        })
        .build()

    fun shouldInterceptRequest(uri: Uri, isForMainFrame: Boolean): WebResourceResponse? {
        if (!uri.scheme.equals("https", true) ||
            !uri.host.equals(SavedPageRepository.ASSET_HOST, true) ||
            uri.port != -1 ||
            uri.userInfo != null ||
            uri.query != null ||
            uri.fragment != null ||
            !uri.path.orEmpty().startsWith("/saved-pages/")
        ) return null
        if (!isForMainFrame) return notFoundResponse()

        return assetLoader.shouldInterceptRequest(uri) ?: notFoundResponse()
    }

    private fun notFoundResponse() = WebResourceResponse(
        "text/plain",
        "utf-8",
        404,
        "Not Found",
        mapOf("Cache-Control" to "no-store"),
        ByteArray(0).inputStream()
    )
}
