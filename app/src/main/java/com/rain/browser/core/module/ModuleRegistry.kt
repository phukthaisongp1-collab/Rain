package com.rain.browser.core.module

import dagger.hilt.android.scopes.SingletonScoped
import javax.inject.Inject
import javax.inject.Singleton

enum class ModuleLifecycleState {
    REGISTERED,
    RUNNING,
    DISABLED,
    FAILED,
}

data class ModuleRegistration(
    val module: FeatureModule,
    val isEnabled: Boolean,
    val state: ModuleLifecycleState,
    val failureType: String? = null,
)

sealed interface ModuleRegistrationResult {
    data object Registered : ModuleRegistrationResult
    data object InvalidId : ModuleRegistrationResult
    data object DuplicateId : ModuleRegistrationResult
    data class Failed(val failureType: String) : ModuleRegistrationResult
}

/**
 * Owns module registration and lifecycle isolation. A failed module is retained as FAILED
 * for visibility but cannot prevent other modules from being started.
 */
@Singleton
class ModuleRegistry @Inject constructor(
    modules: Set<@JvmSuppressWildcards FeatureModule>,
) {
    private val registrations = linkedMapOf<String, ModuleRegistration>()

    init {
        modules.sortedBy { it.id }.forEach(::register)
    }

    @Synchronized
    fun register(module: FeatureModule): ModuleRegistrationResult {
        if (module.id.isBlank()) return ModuleRegistrationResult.InvalidId
        if (registrations.containsKey(module.id)) return ModuleRegistrationResult.DuplicateId

        registrations[module.id] = ModuleRegistration(
            module = module,
            isEnabled = true,
            state = ModuleLifecycleState.REGISTERED,
        )

        return try {
            module.onRegister()
            ModuleRegistrationResult.Registered
        } catch (exception: Exception) {
            val failureType = exception::class.qualifiedName ?: exception::class.simpleName.orEmpty()
            registrations[module.id] = registrations.getValue(module.id).copy(
                isEnabled = false,
                state = ModuleLifecycleState.FAILED,
                failureType = failureType,
            )
            ModuleRegistrationResult.Failed(failureType)
        }
    }

    @Synchronized
    fun setEnabled(moduleId: String, enabled: Boolean): Boolean {
        val current = registrations[moduleId] ?: return false
        if (current.state == ModuleLifecycleState.FAILED) return false
        if (current.isEnabled == enabled) return true

        if (!enabled && current.state == ModuleLifecycleState.RUNNING) {
            try {
                current.module.onStop()
            } catch (exception: Exception) {
                markFailed(moduleId, exception)
                return false
            }
        }

        registrations[moduleId] = current.copy(
            isEnabled = enabled,
            state = if (enabled) ModuleLifecycleState.REGISTERED else ModuleLifecycleState.DISABLED,
        )
        return true
    }

    @Synchronized
    fun start(moduleId: String): Boolean {
        val current = registrations[moduleId] ?: return false
        if (!current.isEnabled || current.state == ModuleLifecycleState.FAILED) return false
        if (current.state == ModuleLifecycleState.RUNNING) return true

        return try {
            current.module.onStart()
            registrations[moduleId] = current.copy(state = ModuleLifecycleState.RUNNING)
            true
        } catch (exception: Exception) {
            markFailed(moduleId, exception)
            false
        }
    }

    @Synchronized
    fun stop(moduleId: String): Boolean {
        val current = registrations[moduleId] ?: return false
        if (current.state != ModuleLifecycleState.RUNNING) return true

        return try {
            current.module.onStop()
            registrations[moduleId] = current.copy(state = ModuleLifecycleState.REGISTERED)
            true
        } catch (exception: Exception) {
            markFailed(moduleId, exception)
            false
        }
    }

    @Synchronized
    fun get(moduleId: String): ModuleRegistration? = registrations[moduleId]

    @Synchronized
    fun all(): List<ModuleRegistration> = registrations.values.toList()

    private fun markFailed(moduleId: String, exception: Exception) {
        val current = registrations[moduleId] ?: return
        val failureType = exception::class.qualifiedName ?: exception::class.simpleName.orEmpty()
        registrations[moduleId] = current.copy(
            isEnabled = false,
            state = ModuleLifecycleState.FAILED,
            failureType = failureType,
        )
    }
}
