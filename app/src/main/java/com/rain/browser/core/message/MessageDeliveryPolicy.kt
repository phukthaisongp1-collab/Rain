package com.rain.browser.core.message

/**
 * Describes how a specific message type is retained and delivered by Core.
 * Policies are declared by message types, not imposed globally on every module message.
 * All instances of a given message class must expose the same policy.
 */
enum class MessageDeliveryMode {
    /** Preserve each pending event until acknowledged or expired. */
    RELIABLE,
    /** Keep only the newest pending state update for each receiver. */
    LATEST_ONLY,
}

data class MessageDeliveryPolicy(
    val mode: MessageDeliveryMode,
    val maxPendingMessagesPerReceiver: Int,
    val maxPendingBytesPerReceiver: Int,
    val maxPayloadBytes: Int,
    val ttlMillis: Long,
    val publishTimeoutMillis: Long,
) {
    init {
        require(maxPendingMessagesPerReceiver > 0)
        require(maxPendingBytesPerReceiver > 0)
        require(maxPayloadBytes > 0)
        require(maxPayloadBytes <= maxPendingBytesPerReceiver)
        require(ttlMillis > 0L)
        require(publishTimeoutMillis >= 0L)
        if (mode == MessageDeliveryMode.LATEST_ONLY) {
            require(maxPendingMessagesPerReceiver == 1)
        }
    }
}
