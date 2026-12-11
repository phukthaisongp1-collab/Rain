package com.rain.core.hub

import com.rain.core.contracts.ModuleId
import com.rain.core.contracts.ServiceKey
import com.rain.core.contracts.ServiceRegistrar
import com.rain.core.contracts.ServiceResolver

internal class DefaultServiceRegistry {
    private data class Entry(
        val owner: ModuleId,
        val service: Any,
        val serviceType: Class<*>,
        val allowedConsumers: Set<ModuleId>
    )

    private val entries = linkedMapOf<String, Entry>()

    fun registrar(owner: ModuleId): ServiceRegistrar = object : ServiceRegistrar {
        override fun <T : Any> register(
            key: ServiceKey<T>,
            service: T,
            allowedConsumers: Set<ModuleId>
        ) {
            registerEntry(owner, key, service, allowedConsumers)
        }
    }

    fun resolver(consumer: ModuleId): ServiceResolver = object : ServiceResolver {
        override fun <T : Any> get(key: ServiceKey<T>): T? =
            resolveEntry(consumer, key)
    }

    @Synchronized
    private fun <T : Any> registerEntry(
        owner: ModuleId,
        key: ServiceKey<T>,
        service: T,
        allowedConsumers: Set<ModuleId>
    ) {
        require(key.type.isInstance(service)) {
            "Service '" + key.name + "' does not match its declared type."
        }
        check(key.name !in entries) {
            "Service '" + key.name + "' has already been registered."
        }
        entries[key.name] = Entry(owner, service, key.type, allowedConsumers.toSet())
    }

    @Synchronized
    private fun <T : Any> resolveEntry(
        consumer: ModuleId,
        key: ServiceKey<T>
    ): T? {
        val entry = entries[key.name] ?: return null
        check(entry.serviceType == key.type) {
            "Service '" + key.name + "' was requested with an incompatible type."
        }
        check(entry.owner == consumer || consumer in entry.allowedConsumers) {
            "Module '" + consumer + "' is not authorized to access service '" + key.name + "'."
        }
        @Suppress("UNCHECKED_CAST")
        return entry.service as T
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }
}
