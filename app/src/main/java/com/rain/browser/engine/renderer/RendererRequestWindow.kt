package com.rain.browser.engine.renderer

/**
 * Bounds outstanding Host requests and records their monotonic deadlines.
 * Only opaque correlation IDs and deadlines are retained; payloads and credentials are not.
 */
class RendererRequestWindow(
    private val maximumOutstanding: Int = MAX_OUTSTANDING
) {
    private val activeRequests = LinkedHashMap<String, Long>()

    init {
        require(maximumOutstanding > 0)
    }

    @Synchronized
    fun register(correlationId: String, deadlineElapsedRealtimeMs: Long): Boolean {
        if (correlationId.isBlank() ||
            correlationId.length > RendererProtocol.MAX_IDENTIFIER_LENGTH ||
            deadlineElapsedRealtimeMs <= 0L ||
            correlationId in activeRequests ||
            activeRequests.size >= maximumOutstanding
        ) return false
        activeRequests[correlationId] = deadlineElapsedRealtimeMs
        return true
    }

    @Synchronized
    fun complete(correlationId: String): Boolean = activeRequests.remove(correlationId) != null

    @Synchronized
    fun cancel(correlationId: String): Boolean = activeRequests.remove(correlationId) != null

    @Synchronized
    fun expire(correlationId: String, nowElapsedRealtimeMs: Long): Boolean {
        val deadline = activeRequests[correlationId] ?: return false
        if (nowElapsedRealtimeMs < deadline) return false
        activeRequests.remove(correlationId)
        return true
    }

    @Synchronized
    fun clear() {
        activeRequests.clear()
    }

    @Synchronized
    fun outstandingCount(): Int = activeRequests.size

    companion object {
        const val MAX_OUTSTANDING = 16
    }
}
