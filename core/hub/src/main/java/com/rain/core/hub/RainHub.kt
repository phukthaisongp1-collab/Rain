package com.rain.core.hub

import android.content.Context
import com.rain.core.contracts.ModuleContext
import com.rain.core.contracts.ModuleId
import com.rain.core.contracts.RainModule

class RainHub(context: Context) {
    enum class State {
        STOPPED,
        STARTING,
        RUNNING,
        STOPPING
    }

    private val applicationContext = context.applicationContext
    private val modules = linkedMapOf<ModuleId, RainModule>()
    private val services = DefaultServiceRegistry()
    private val eventBus = DefaultRainEventBus()
    private var startOrder: List<RainModule> = emptyList()

    @Volatile
    var state: State = State.STOPPED
        private set

    @Synchronized
    fun register(module: RainModule) {
        check(state == State.STOPPED) { "Modules can only be registered while the HUB is stopped." }
        val id = module.descriptor.id
        check(id !in modules) { "Module '" + id + "' is already registered." }
        modules[id] = module
    }

    @Synchronized
    fun registeredModuleIds(): Set<ModuleId> = modules.keys.toSet()

    @Synchronized
    fun start() {
        if (state == State.RUNNING) return
        check(state == State.STOPPED) { "HUB cannot start while in state '" + state + "'." }
        state = State.STARTING
        services.clear()
        eventBus.clear()

        val orderedModules = try {
            resolveStartOrder()
        } catch (error: Exception) {
            state = State.STOPPED
            throw error
        }

        val initialized = mutableListOf<RainModule>()
        try {
            orderedModules.forEach { module ->
                val id = module.descriptor.id
                module.onCreate(
                    ModuleContext(
                        applicationContext = applicationContext,
                        moduleId = id,
                        services = services.resolver(id),
                        serviceRegistrar = services.registrar(id),
                        events = eventBus
                    )
                )
                initialized += module
            }

            orderedModules.forEach { module ->
                module.onStart()
            }

            startOrder = orderedModules
            state = State.RUNNING
        } catch (error: Exception) {
            initialized.asReversed().forEach { module ->
                runCatching { module.onStop() }
            }
            services.clear()
            eventBus.clear()
            startOrder = emptyList()
            state = State.STOPPED
            throw IllegalStateException("RAIN HUB failed to start a module.", error)
        }
    }

    @Synchronized
    fun stop() {
        if (state == State.STOPPED) return
        check(state == State.RUNNING) { "HUB cannot stop while in state '" + state + "'." }
        state = State.STOPPING

        var firstError: Exception? = null
        startOrder.asReversed().forEach { module ->
            try {
                module.onStop()
            } catch (error: Exception) {
                if (firstError == null) firstError = error
            }
        }

        services.clear()
        eventBus.clear()
        startOrder = emptyList()
        state = State.STOPPED

        firstError?.let {
            throw IllegalStateException("One or more RAIN modules failed to stop.", it)
        }
    }

    private fun resolveStartOrder(): List<RainModule> {
        modules.values.forEach { module ->
            module.descriptor.dependencies.forEach { dependency ->
                require(dependency in modules) {
                    "Module '" + module.descriptor.id + "' requires missing module '" + dependency + "'."
                }
            }
        }

        val ordered = mutableListOf<RainModule>()
        val visiting = mutableSetOf<ModuleId>()
        val visited = mutableSetOf<ModuleId>()

        fun visit(id: ModuleId) {
            if (id in visited) return
            check(visiting.add(id)) { "Module dependency cycle detected at '" + id + "'." }

            val module = checkNotNull(modules[id])
            module.descriptor.dependencies.forEach(::visit)

            visiting.remove(id)
            visited += id
            ordered += module
        }

        modules.keys.forEach(::visit)
        return ordered
    }
}
