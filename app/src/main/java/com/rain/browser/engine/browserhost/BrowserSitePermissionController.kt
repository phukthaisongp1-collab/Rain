package com.rain.browser.engine.browserhost

import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BrowserSiteCapability {
    LOCATION,
    CAMERA,
    MICROPHONE,
    NOTIFICATIONS
}

enum class BrowserSitePermissionDecision {
    ASK,
    ALLOW,
    BLOCK
}

enum class BrowserSitePermissionOutcome {
    ALLOWED,
    BLOCKED,
    PROMPT_REQUIRED
}

data class BrowserSitePermissionRequest(
    val requestId: String,
    val tabId: String,
    val documentGeneration: Long,
    val origin: String,
    val capability: BrowserSiteCapability
)

data class BrowserSitePermissionResult(
    val outcome: BrowserSitePermissionOutcome,
    val request: BrowserSitePermissionRequest? = null
)

/**
 * Host-owned site permission decisions. The controller never grants Android runtime
 * permissions; it records the origin-scoped browser decision and returns a prompt request
 * when the decision is ASK. Unsupported Web APIs remain unavailable in the current profile.
 */
class BrowserSitePermissionController {
    private data class PermissionKey(
        val origin: String,
        val capability: BrowserSiteCapability
    )

    private val lock = Any()
    private val decisions = mutableMapOf<PermissionKey, BrowserSitePermissionDecision>()
    private val pendingRequests = mutableMapOf<String, BrowserSitePermissionRequest>()
    private val pendingState = MutableStateFlow<List<BrowserSitePermissionRequest>>(emptyList())
    val pending: StateFlow<List<BrowserSitePermissionRequest>> = pendingState.asStateFlow()

    private fun publishPending() {
        pendingState.value = pendingRequests.values.toList()
    }

    fun request(
        tabId: String,
        documentGeneration: Long,
        documentUrl: String,
        capability: BrowserSiteCapability
    ): BrowserSitePermissionResult {
        require(tabId.isNotBlank())
        require(documentGeneration >= 0L)
        val origin = normalizeOrigin(documentUrl)
        return synchronized(lock) {
            when (decisions[PermissionKey(origin, capability)] ?: BrowserSitePermissionDecision.ASK) {
                BrowserSitePermissionDecision.ALLOW ->
                    BrowserSitePermissionResult(BrowserSitePermissionOutcome.ALLOWED)
                BrowserSitePermissionDecision.BLOCK ->
                    BrowserSitePermissionResult(BrowserSitePermissionOutcome.BLOCKED)
                BrowserSitePermissionDecision.ASK -> {
                    val existing = pendingRequests.values.firstOrNull {
                        it.tabId == tabId &&
                            it.documentGeneration == documentGeneration &&
                            it.origin == origin &&
                            it.capability == capability
                    }
                    if (existing != null) {
                        BrowserSitePermissionResult(
                            BrowserSitePermissionOutcome.PROMPT_REQUIRED,
                            existing
                        )
                    } else {
                        val request = BrowserSitePermissionRequest(
                            requestId = UUID.randomUUID().toString(),
                            tabId = tabId,
                            documentGeneration = documentGeneration,
                            origin = origin,
                            capability = capability
                        )
                        pendingRequests[request.requestId] = request
                        publishPending()
                        BrowserSitePermissionResult(
                            BrowserSitePermissionOutcome.PROMPT_REQUIRED,
                            request
                        )
                    }
                }
            }
        }
    }

    fun decide(
        requestId: String,
        decision: BrowserSitePermissionDecision
    ): BrowserSitePermissionRequest? {
        require(decision != BrowserSitePermissionDecision.ASK) {
            "A permission prompt must be answered with ALLOW or BLOCK"
        }
        return synchronized(lock) {
            val request = pendingRequests.remove(requestId) ?: return@synchronized null
            decisions[PermissionKey(request.origin, request.capability)] = decision
            publishPending()
            request
        }
    }

    fun setDecision(
        originOrUrl: String,
        capability: BrowserSiteCapability,
        decision: BrowserSitePermissionDecision
    ) {
        val origin = normalizeOrigin(originOrUrl)
        synchronized(lock) {
            val key = PermissionKey(origin, capability)
            if (decision == BrowserSitePermissionDecision.ASK) {
                decisions.remove(key)
            } else {
                decisions[key] = decision
                pendingRequests.entries.removeAll {
                    it.value.origin == origin && it.value.capability == capability
                }
            }
            publishPending()
        }
    }

    fun decision(
        originOrUrl: String,
        capability: BrowserSiteCapability
    ): BrowserSitePermissionDecision {
        val origin = normalizeOrigin(originOrUrl)
        return synchronized(lock) {
            decisions[PermissionKey(origin, capability)] ?: BrowserSitePermissionDecision.ASK
        }
    }

    fun revoke(originOrUrl: String, capability: BrowserSiteCapability): Boolean {
        val origin = normalizeOrigin(originOrUrl)
        return synchronized(lock) {
            decisions.remove(PermissionKey(origin, capability)) != null
        }
    }

    fun clearOrigin(originOrUrl: String) {
        val origin = normalizeOrigin(originOrUrl)
        synchronized(lock) {
            decisions.keys.removeAll { it.origin == origin }
            pendingRequests.entries.removeAll { it.value.origin == origin }
            publishPending()
        }
    }

    fun clearAll() {
        synchronized(lock) {
            decisions.clear()
            pendingRequests.clear()
            publishPending()
        }
    }

    fun cancelPendingForTab(tabId: String) {
        synchronized(lock) {
            pendingRequests.entries.removeAll { it.value.tabId == tabId }
            publishPending()
        }
    }

    fun cancelStaleRequests(tabId: String, activeGeneration: Long) {
        synchronized(lock) {
            pendingRequests.entries.removeAll {
                it.value.tabId == tabId && it.value.documentGeneration != activeGeneration
            }
            publishPending()
        }
    }

    companion object {
        fun normalizeOrigin(originOrUrl: String): String {
            val url = BrowserNetworkPolicy.parseAndValidateUrl(originOrUrl).getOrThrow()
            return "${url.scheme}://${url.host}:${url.port}"
        }
    }
}
