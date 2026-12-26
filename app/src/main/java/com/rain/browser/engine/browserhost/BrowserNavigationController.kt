package com.rain.browser.engine.browserhost

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class BrowserNavigationPhase {
    IDLE,
    LOADING,
    COMMITTED,
    FAILED,
    STOPPED
}

data class BrowserNavigationSnapshot(
    val tabId: String,
    val documentGeneration: Long,
    val currentUrl: String?,
    val pendingUrl: String?,
    val history: List<String>,
    val historyIndex: Int,
    val phase: BrowserNavigationPhase,
    val error: BrowserNetworkFailure?
) {
    val canGoBack: Boolean get() = historyIndex > 0
    val canGoForward: Boolean get() = historyIndex in 0 until history.lastIndex
}

data class BrowserNavigationCommand(
    val tabId: String,
    val documentGeneration: Long,
    val url: String,
    internal val historyIndexOnCommit: Int? = null,
    internal val replaceCurrentOnCommit: Boolean = false
)

/**
 * Per-tab navigation state. Generation changes invalidate every callback and resource request
 * belonging to the previous document. Persistence and product UI are intentionally B8 concerns.
 */
class BrowserNavigationController {
    private data class MutableTab(
        val tabId: String,
        var generation: Long = 0L,
        var currentUrl: String? = null,
        var pendingUrl: String? = null,
        val history: MutableList<String> = mutableListOf(),
        var historyIndex: Int = -1,
        var phase: BrowserNavigationPhase = BrowserNavigationPhase.IDLE,
        var error: BrowserNetworkFailure? = null,
        var pendingHistoryIndex: Int? = null,
        var replaceCurrentOnCommit: Boolean = false
    )

    private val tabs = linkedMapOf<String, MutableTab>()
    private val mutableStates = MutableStateFlow<Map<String, BrowserNavigationSnapshot>>(emptyMap())

    val states: StateFlow<Map<String, BrowserNavigationSnapshot>> = mutableStates

    private fun publishStates() {
        mutableStates.value = tabs.mapValues { (_, tab) -> snapshot(tab) }
    }

    @Synchronized
    fun createTab(tabId: String): BrowserNavigationSnapshot {
        require(tabId.isNotBlank() && tabId.length <= MAX_TAB_ID_LENGTH)
        check(tabId !in tabs) { "Tab already exists" }
        val created = snapshot(MutableTab(tabId).also { tabs[tabId] = it })
        publishStates()
        return created
    }

    @Synchronized
    fun beginNavigation(tabId: String, url: String): BrowserNavigationCommand {
        val command = begin(tab(tabId), url, historyIndex = null, replaceCurrent = false)
        publishStates()
        return command
    }

    @Synchronized
    fun restoreHistory(tabId: String, history: List<String>, historyIndex: Int): BrowserNavigationSnapshot {
        val tab = tab(tabId)
        require(history.size <= MAX_HISTORY_ENTRIES) { "Restored history exceeds the limit" }
        require(history.isNotEmpty() && historyIndex in history.indices) {
            "Restored history index is invalid"
        }
        val validated = history.map { url ->
            BrowserNetworkPolicy.parseAndValidateUrl(url).getOrThrow().toString()
        }
        tab.history.clear()
        tab.history.addAll(validated)
        tab.historyIndex = historyIndex
        tab.currentUrl = validated[historyIndex]
        tab.pendingUrl = null
        tab.pendingHistoryIndex = null
        tab.replaceCurrentOnCommit = false
        tab.phase = BrowserNavigationPhase.IDLE
        tab.error = null
        val restored = snapshot(tab)
        publishStates()
        return restored
    }


    @Synchronized
    fun beginBack(tabId: String): BrowserNavigationCommand? {
        val tab = tab(tabId)
        if (tab.historyIndex <= 0) return null
        val targetIndex = tab.historyIndex - 1
        return begin(tab, tab.history[targetIndex], targetIndex, replaceCurrent = false).also { publishStates() }
    }

    @Synchronized
    fun beginForward(tabId: String): BrowserNavigationCommand? {
        val tab = tab(tabId)
        if (tab.historyIndex !in 0 until tab.history.lastIndex) return null
        val targetIndex = tab.historyIndex + 1
        return begin(tab, tab.history[targetIndex], targetIndex, replaceCurrent = false).also { publishStates() }
    }

    @Synchronized
    fun beginReload(tabId: String): BrowserNavigationCommand? {
        val tab = tab(tabId)
        val url = tab.currentUrl ?: return null
        return begin(tab, url, historyIndex = null, replaceCurrent = true).also { publishStates() }
    }

    @Synchronized
    fun commit(
        tabId: String,
        documentGeneration: Long,
        finalUrl: String
    ): Boolean {
        val tab = tabs[tabId] ?: return false
        if (tab.generation != documentGeneration ||
            tab.phase != BrowserNavigationPhase.LOADING ||
            tab.pendingUrl == null
        ) return false

        when {
            tab.pendingHistoryIndex != null -> {
                tab.historyIndex = tab.pendingHistoryIndex!!
                tab.history[tab.historyIndex] = finalUrl
            }
            tab.replaceCurrentOnCommit && tab.historyIndex >= 0 -> {
                tab.history[tab.historyIndex] = finalUrl
            }
            else -> {
                while (tab.history.lastIndex > tab.historyIndex) {
                    tab.history.removeAt(tab.history.lastIndex)
                }
                tab.history += finalUrl
                tab.historyIndex = tab.history.lastIndex
                if (tab.history.size > MAX_HISTORY_ENTRIES) {
                    val overflow = tab.history.size - MAX_HISTORY_ENTRIES
                    repeat(overflow) { tab.history.removeAt(0) }
                    tab.historyIndex = (tab.historyIndex - overflow).coerceAtLeast(0)
                }
            }
        }

        tab.currentUrl = finalUrl
        tab.pendingUrl = null
        tab.pendingHistoryIndex = null
        tab.replaceCurrentOnCommit = false
        tab.phase = BrowserNavigationPhase.COMMITTED
        tab.error = null
        publishStates()
        return true
    }

    @Synchronized
    fun fail(
        tabId: String,
        documentGeneration: Long,
        failure: BrowserNetworkFailure
    ): Boolean {
        val tab = tabs[tabId] ?: return false
        if (tab.generation != documentGeneration ||
            tab.phase != BrowserNavigationPhase.LOADING
        ) return false
        tab.pendingUrl = null
        tab.pendingHistoryIndex = null
        tab.replaceCurrentOnCommit = false
        tab.phase = BrowserNavigationPhase.FAILED
        tab.error = failure
        publishStates()
        return true
    }

    @Synchronized
    fun stop(tabId: String): Long? {
        val tab = tabs[tabId] ?: return null
        if (tab.phase != BrowserNavigationPhase.LOADING) return null
        val cancelledGeneration = tab.generation
        tab.generation = Math.addExact(tab.generation, 1L)
        tab.pendingUrl = null
        tab.pendingHistoryIndex = null
        tab.replaceCurrentOnCommit = false
        tab.phase = BrowserNavigationPhase.STOPPED
        tab.error = null
        publishStates()
        return cancelledGeneration
    }

    @Synchronized
    fun get(tabId: String): BrowserNavigationSnapshot? =
        tabs[tabId]?.let(::snapshot)

    @Synchronized
    fun closeTab(tabId: String): Boolean {
        val removed = tabs.remove(tabId) != null
        if (removed) publishStates()
        return removed
    }

    private fun begin(
        tab: MutableTab,
        url: String,
        historyIndex: Int?,
        replaceCurrent: Boolean
    ): BrowserNavigationCommand {
        require(url.isNotBlank() && url.length <= BrowserNetworkPolicy.MAX_URL_LENGTH)
        tab.generation = Math.addExact(tab.generation, 1L)
        tab.pendingUrl = url
        tab.pendingHistoryIndex = historyIndex
        tab.replaceCurrentOnCommit = replaceCurrent
        tab.phase = BrowserNavigationPhase.LOADING
        tab.error = null
        return BrowserNavigationCommand(
            tabId = tab.tabId,
            documentGeneration = tab.generation,
            url = url,
            historyIndexOnCommit = historyIndex,
            replaceCurrentOnCommit = replaceCurrent
        )
    }

    private fun tab(tabId: String): MutableTab =
        tabs[tabId] ?: throw IllegalArgumentException("Unknown browser tab")

    private fun snapshot(tab: MutableTab): BrowserNavigationSnapshot =
        BrowserNavigationSnapshot(
            tabId = tab.tabId,
            documentGeneration = tab.generation,
            currentUrl = tab.currentUrl,
            pendingUrl = tab.pendingUrl,
            history = tab.history.toList(),
            historyIndex = tab.historyIndex,
            phase = tab.phase,
            error = tab.error
        )

    companion object {
        const val MAX_TAB_ID_LENGTH = 128
        const val MAX_HISTORY_ENTRIES = 100
    }
}
