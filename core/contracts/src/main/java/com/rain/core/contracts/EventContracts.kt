package com.rain.core.contracts

interface RainEvent

fun interface EventSubscription : AutoCloseable {
    override fun close()
}

interface RainEventBus {
    fun publish(event: RainEvent)

    fun <T : RainEvent> subscribe(
        eventType: Class<T>,
        listener: (T) -> Unit
    ): EventSubscription
}
