package com.rain.core.hub

import com.rain.core.contracts.EventSubscription
import com.rain.core.contracts.RainEvent
import com.rain.core.contracts.RainEventBus
import java.util.concurrent.CopyOnWriteArrayList

internal class DefaultRainEventBus : RainEventBus {
    private data class Listener(
        val eventType: Class<out RainEvent>,
        val callback: (RainEvent) -> Unit
    )

    private val listeners = CopyOnWriteArrayList<Listener>()

    override fun publish(event: RainEvent) {
        listeners.forEach { listener ->
            if (listener.eventType.isInstance(event)) {
                listener.callback(event)
            }
        }
    }

    override fun <T : RainEvent> subscribe(
        eventType: Class<T>,
        listener: (T) -> Unit
    ): EventSubscription {
        val entry = Listener(eventType) { event ->
            listener(eventType.cast(event))
        }
        listeners += entry
        return EventSubscription { listeners.remove(entry) }
    }

    fun clear() {
        listeners.clear()
    }
}
