package com.rain.browser.data

import java.net.URI
import java.util.UUID

data class RecentlyClosedEntry(
    val id: String,
    val url: String,
    val title: String,
    val closedAt: Long
)

/**
 * Stores only normal browser tabs explicitly closed by the user.
 * Private browsing sessions must never write to this repository.
 */
class RecentlyClosedRepository(private val storage: Storage) {
    fun record(
        url: String,
        title: String,
        closedAt: Long = System.currentTimeMillis()
    ): RecentlyClosedEntry? {
        val safeUrl = url.trim()
        if (!isWebUrl(safeUrl) || closedAt < 0L) return null

        val entry = RecentlyClosedEntry(
            id = UUID.randomUUID().toString(),
            url = safeUrl,
            title = title.trim().take(MAX_TITLE_LENGTH).ifBlank { safeUrl },
            closedAt = closedAt
        )
        storage.set(
            TABLE,
            entry.id,
            mapOf(
                "url" to entry.url,
                "title" to entry.title,
                "closed_at" to entry.closedAt.toString()
            )
        )
        prune(closedAt)
        return entry
    }

    fun list(now: Long = System.currentTimeMillis()): List<RecentlyClosedEntry> {
        clearExpired(now)
        return storage.query(TABLE, orderBy = "closed_at DESC", limit = MAX_ENTRIES)
            .mapNotNull { row ->
                runCatching {
                    RecentlyClosedEntry(
                        id = row.getValue("id"),
                        url = row.getValue("url"),
                        title = row.getValue("title"),
                        closedAt = row.getValue("closed_at").toLong()
                    )
                }.getOrNull()
            }
            .filter { isWebUrl(it.url) }
    }

    fun delete(id: String): Boolean = storage.delete(TABLE, id) > 0

    fun clearAll(): Int = storage.delete(TABLE)

    fun clearExpired(now: Long = System.currentTimeMillis()): Int {
        val cutoff = (now - MAX_AGE_MILLIS).coerceAtLeast(0L)
        val expired = storage.query(TABLE).filter {
            (it["closed_at"]?.toLongOrNull() ?: Long.MIN_VALUE) < cutoff
        }
        return expired.sumOf { storage.delete(TABLE, it["id"]) }
    }

    private fun prune(now: Long) {
        clearExpired(now)
        storage.query(TABLE, orderBy = "closed_at DESC", limit = MAX_ENTRIES + 1)
            .drop(MAX_ENTRIES)
            .forEach { storage.delete(TABLE, it["id"]) }
    }

    private fun isWebUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)

    private companion object {
        const val TABLE = "recently_closed"
        const val MAX_ENTRIES = 10
        const val MAX_AGE_MILLIS = 30L * 24 * 60 * 60 * 1000
        const val MAX_TITLE_LENGTH = 512
    }
}
