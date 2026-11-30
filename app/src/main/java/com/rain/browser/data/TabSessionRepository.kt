package com.rain.browser.data

import java.net.URI
import java.util.Base64

data class TabSessionEntry(
    val url: String,
    val title: String,
    val isDesktopMode: Boolean,
    val webViewState: String? = null,
    val groupId: String? = null
)

data class TabSessionSnapshot(
    val tabs: List<TabSessionEntry>,
    val activeIndex: Int
)

/**
 * Persists the exact set of normal tabs that remain open across app restarts.
 * This is intentionally separate from ResumeRepository and RecentlyClosedRepository.
 */
class TabSessionRepository(private val storage: Storage) {
    fun save(tabs: List<TabSessionEntry>, activeIndex: Int) {
        val safeTabs = tabs.mapIndexedNotNull { index, tab ->
            if (isRestorableUrl(tab.url)) index to tab else null
        }
        val safeActiveIndex = safeTabs.indexOfFirst { it.first == activeIndex }
        val payload = safeTabs.mapIndexed { index, indexedTab ->
            val tab = indexedTab.second
            listOf(
                index.toString(),
                (index == safeActiveIndex).toString(),
                tab.isDesktopMode.toString(),
                encode(tab.url),
                encode(tab.title.take(MAX_TITLE_LENGTH)),
                encode(tab.webViewState.orEmpty()),
                encode(tab.groupId.orEmpty())
            ).joinToString("|")
        }.joinToString("\n")
        storage.set(TABLE, SESSION_ID, mapOf(
            "payload" to payload,
            "updated_at" to System.currentTimeMillis().toString()
        ))
    }

    fun restore(): TabSessionSnapshot {
        val payload = storage.get(TABLE, SESSION_ID)?.get("payload").orEmpty()
        val tabs = mutableListOf<TabSessionEntry>()
        var activeIndex = 0
        payload.lineSequence().filter { it.isNotBlank() }.forEach { line ->
            val fields = line.split("|")
            if (fields.size !in 6..7) return@forEach
            val url = decode(fields[3]) ?: return@forEach
            val title = decode(fields[4]) ?: return@forEach
            val webViewState = decode(fields[5]) ?: return@forEach
            val groupId = if (fields.size == 7) decode(fields[6]) else null
            if (fields.size == 7 && groupId == null) return@forEach
            if (!isRestorableUrl(url)) return@forEach
            if (fields[1].toBoolean()) activeIndex = tabs.size
            tabs += TabSessionEntry(
                url,
                title.take(MAX_TITLE_LENGTH),
                fields[2].toBoolean(),
                webViewState.takeIf { it.isNotEmpty() },
                groupId?.takeIf { it.isNotEmpty() }
            )
        }
        return TabSessionSnapshot(tabs, if (tabs.isEmpty()) -1 else activeIndex.coerceIn(0, tabs.lastIndex))
    }

    fun clear() {
        storage.delete(TABLE, SESSION_ID)
    }

    private fun isRestorableUrl(value: String): Boolean {
        if (value.isBlank()) return true
        return runCatching {
            val uri = URI(value)
            (uri.scheme == "http" || uri.scheme == "https") &&
                !uri.host.isNullOrBlank() && uri.rawUserInfo == null
        }.getOrDefault(false)
    }

    private fun encode(value: String): String =
        if (value.isEmpty()) EMPTY_VALUE else Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun decode(value: String): String? {
        if (value == EMPTY_VALUE) return ""
        return runCatching {
            String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
        }.getOrNull()
    }

    private companion object {
        const val TABLE = "tab_session"
        const val SESSION_ID = "current"
        const val MAX_TITLE_LENGTH = 512
        const val EMPTY_VALUE = "-"
    }
}
