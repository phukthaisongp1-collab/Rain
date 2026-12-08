package com.rain.core.contracts

data class ServiceKey<T : Any>(
    val name: String,
    val type: Class<T>
) {
    init {
        require(name.isNotBlank()) { "Service key name must not be blank." }
    }
}

inline fun <reified T : Any> serviceKey(name: String): ServiceKey<T> =
    ServiceKey(name, T::class.java)

interface ServiceResolver {
    fun <T : Any> get(key: ServiceKey<T>): T?

    fun <T : Any> require(key: ServiceKey<T>): T =
        get(key) ?: error("Service '" + key.name + "' is unavailable to this module.")
}

interface ServiceRegistrar {
    fun <T : Any> register(
        key: ServiceKey<T>,
        service: T,
        allowedConsumers: Set<ModuleId> = emptySet()
    )
}
