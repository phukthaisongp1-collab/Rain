package com.rain.browser.engine.renderer

/**
 * Bounds the number of host requests awaiting a Renderer response.
 * All entries are opaque correlation IDs; payloads and credentials are never retained here.
 */
class RendererRequestWindow(
    private val maximumOutstanding: Int = MAX_OUTSTANDING
) {
    private val activeRequests = LinkedHashSet<String>()

    init {
        require(maximumOutstanding > 0)
    }

    @Synchronized
    fun register(correlationId: String): Boolean {
        if (correlationId.isBlank() ||
            correlationId.length > RendererProtocol.MAX_IDENTIFIER_LENGTH ||
            correlationId in activeRequests ||
            activeRequests.size >= maximumOutstanding
        ) return false
        activeRequests += correlationId
        return true
    }

    @Synchronized
    fun complete(correlationId: String): Boolean = activeRequests.remove(correlationId)

    @Synchronized
    fun cancel(correlationId: String): Boolean = activeRequests.remove(correlationId)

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
