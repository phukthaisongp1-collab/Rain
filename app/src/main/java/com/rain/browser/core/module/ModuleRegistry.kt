package com.rain.browser.core.module

import com.rain.browser.core.capability.CapabilityRegistry
import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.core.serialization.ModulePayloadCodec
import kotlinx.coroutines.isActive
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

enum class ModuleLifecycleState {
    REGISTERED,
    RUNNING,
    STOPPING,
    DISABLED,
    FAILED,
}

data class ModuleRegistration(
    val module: FeatureModule,
    internal val moduleId: String = module.id,
    val isEnabled: Boolean,
    val state: ModuleLifecycleState,
    val failureType: String? = null,
    internal val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet(),
    internal val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet(),
    internal val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract> = emptyMap(),
    internal val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>> = emptyMap(),
)

sealed interface ModuleRegistrationResult {
    data object Registered : ModuleRegistrationResult
    data object InvalidId : ModuleRegistrationResult
    data object DuplicateId : ModuleRegistrationResult
    data object InvalidMessageContract : ModuleRegistrationResult
    data object ContractConflict : ModuleRegistrationResult
    data class Failed(val failureType: String) : ModuleRegistrationResult
}

/**
 * Owns module registration and lifecycle isolation. Capability providers are scoped to one
 * module lifecycle and are canceled/removed when that lifecycle stops or fails.
 */
@Singleton
class ModuleRegistry @Inject constructor(
    modules: Set<@JvmSuppressWildcards FeatureModule>,
    private val capabilityRegistry: CapabilityRegistry,
) {
    constructor(modules: Set<FeatureModule>) : this(modules, CapabilityRegistry())

    private val registrations = linkedMapOf<String, ModuleRegistration>()
    private val capabilityEndpoints = mutableMapOf<String, ModuleCapabilityEndpoint>()
    private val moduleStopListeners = mutableSetOf<(String) -> Unit>()
    private val messageContractTypes = mutableMapOf<MessageContractKey, KClass<out ModuleMessage>>()
    private val messageTypeContracts = mutableMapOf<KClass<out ModuleMessage>, MessageContractKey>()

    init {
        modules.sortedBy { it.id }.forEach(::register)
    }

    @Synchronized
    fun register(module: FeatureModule): ModuleRegistrationResult {
        val moduleId = module.id
        if (moduleId.isBlank()) return ModuleRegistrationResult.InvalidId
        if (registrations.containsKey(moduleId)) return ModuleRegistrationResult.DuplicateId

        val outgoingTypes = immutableSet(module.outgoingMessageTypes)
        val incomingTypes = immutableSet(module.incomingMessageTypes)
        val declaredMessageTypes = outgoingTypes + incomingTypes
        val contracts = immutableMap(module.messageContracts)
        val codecs = immutableMap(module.messageCodecs)
        if (declaredMessageTypes != contracts.keys || declaredMessageTypes != codecs.keys) {
            return ModuleRegistrationResult.InvalidMessageContract
        }
        if (contracts.values.any { contract ->
                contract.contractId.isBlank() || contract.contractVersion <= 0
            }
        ) {
            return ModuleRegistrationResult.InvalidMessageContract
        }
        if (codecs.any { (type, codec) -> codec.payloadType != type }) {
            return ModuleRegistrationResult.InvalidMessageContract
        }

        val localContractTypes = mutableMapOf<MessageContractKey, KClass<out ModuleMessage>>()
        val localTypeContracts = mutableMapOf<KClass<out ModuleMessage>, MessageContractKey>()
        contracts.forEach { (type, contract) ->
            val key = MessageContractKey(contract.contractId, contract.contractVersion)
            val localType = localContractTypes.putIfAbsent(key, type)
            val registeredType = messageContractTypes[key]
            val localKey = localTypeContracts.putIfAbsent(type, key)
            val registeredKey = messageTypeContracts[type]
            if (
                (localType != null && localType != type) ||
                (registeredType != null && registeredType != type) ||
                (localKey != null && localKey != key) ||
                (registeredKey != null && registeredKey != key)
            ) {
                return ModuleRegistrationResult.ContractConflict
            }
        }

        registrations[moduleId] = ModuleRegistration(
            module = module,
            moduleId = moduleId,
            isEnabled = true,
            state = ModuleLifecycleState.REGISTERED,
            outgoingMessageTypes = outgoingTypes,
            incomingMessageTypes = incomingTypes,
            messageContracts = contracts,
            messageCodecs = codecs,
        )
        messageContractTypes.putAll(localContractTypes)
        messageTypeContracts.putAll(localTypeContracts)

        return try {
            module.onRegister()
            ModuleRegistrationResult.Registered
        } catch (exception: Exception) {
            val cleanupFailure = runCatching { module.onStop() }.exceptionOrNull() as? Exception
            markFailed(moduleId, exception, cleanupFailure)
            ModuleRegistrationResult.Failed(registrations.getValue(moduleId).failureType.orEmpty())
        }
    }

    fun setEnabled(moduleId: String, enabled: Boolean): Boolean {
        val current = synchronized(this) {
            val registration = registrations[moduleId] ?: return false
            if (
                registration.state == ModuleLifecycleState.FAILED ||
                registration.state == ModuleLifecycleState.STOPPING
            ) return false
            if (registration.isEnabled == enabled) return true
            registration
        }

        if (!enabled && current.state == ModuleLifecycleState.RUNNING && !stop(moduleId)) {
            return false
        }

        return synchronized(this) {
            val refreshed = registrations[moduleId] ?: return@synchronized false
            if (
                refreshed.state == ModuleLifecycleState.STOPPING ||
                refreshed.state == ModuleLifecycleState.FAILED
            ) return@synchronized false
            registrations[moduleId] = refreshed.copy(
                isEnabled = enabled,
                state = if (enabled) ModuleLifecycleState.REGISTERED else ModuleLifecycleState.DISABLED,
            )
            true
        }
    }

    @Synchronized
    fun start(moduleId: String): Boolean {
        val current = registrations[moduleId] ?: return false
        if (!current.isEnabled || current.state == ModuleLifecycleState.FAILED ||
            current.state == ModuleLifecycleState.STOPPING
        ) return false
        if (current.state == ModuleLifecycleState.RUNNING) return true

        val endpoint = capabilityRegistry.beginOwnerLifecycle(moduleId)
        return try {
            current.module.onStart(ModuleRuntimeContext(endpoint))
            capabilityEndpoints[moduleId] = endpoint
            registrations[moduleId] = current.copy(state = ModuleLifecycleState.RUNNING)
            true
        } catch (exception: Exception) {
            capabilityRegistry.endOwnerLifecycle(endpoint)
            val cleanupFailure = runCatching { current.module.onStop() }.exceptionOrNull() as? Exception
            markFailed(moduleId, exception, cleanupFailure)
            false
        }
    }

    fun stop(moduleId: String): Boolean {
        val stopContext = synchronized(this) {
            val current = registrations[moduleId] ?: return false
            if (current.state != ModuleLifecycleState.RUNNING) return true

            registrations[moduleId] = current.copy(state = ModuleLifecycleState.STOPPING)
            capabilityEndpoints.remove(moduleId)?.let(capabilityRegistry::endOwnerLifecycle)
            current to moduleStopListeners.toList()
        }
        val (current, listeners) = stopContext

        listeners.forEach { listener ->
            runCatching { listener(moduleId) }
        }

        return try {
            current.module.onStop()
            synchronized(this) {
                val latest = registrations[moduleId] ?: return false
                if (latest.state != ModuleLifecycleState.STOPPING) return false
                registrations[moduleId] = latest.copy(state = ModuleLifecycleState.REGISTERED)
            }
            true
        } catch (exception: Exception) {
            synchronized(this) { markFailed(moduleId, exception) }
            false
        }
    }

    @Synchronized
    internal fun addModuleStopListener(listener: (String) -> Unit) {
        moduleStopListeners += listener
    }

    @Synchronized
    internal fun requireCurrentEndpoint(moduleId: String): ModuleCapabilityEndpoint {
        val endpoint = capabilityEndpoints[moduleId]
            ?: throw IllegalStateException("Module runtime capability is not active.")
        requireCurrentModuleId(endpoint)
        return endpoint
    }

    @Synchronized
    internal fun requireCurrentModuleId(endpoint: ModuleCapabilityEndpoint): String {
        val moduleId = endpoint.ownerModuleId
        val registration = registrations[moduleId]
        check(
            capabilityEndpoints[moduleId] === endpoint &&
                endpoint.ownerJob.isActive &&
                registration?.state == ModuleLifecycleState.RUNNING,
        ) { "Module runtime capability is not active." }
        return moduleId
    }

    @Synchronized
    fun get(moduleId: String): ModuleRegistration? = registrations[moduleId]

    @Synchronized
    fun all(): List<ModuleRegistration> = registrations.values.toList()

    private fun <T> immutableSet(values: Set<T>): Set<T> =
        Collections.unmodifiableSet(LinkedHashSet(values))

    private fun <K, V> immutableMap(values: Map<K, V>): Map<K, V> =
        Collections.unmodifiableMap(LinkedHashMap(values))

    private data class MessageContractKey(
        val contractId: String,
        val contractVersion: Int,
    )

    private fun markFailed(
        moduleId: String,
        exception: Exception,
        cleanupFailure: Exception? = null,
    ) {
        val current = registrations[moduleId] ?: return
        val primaryFailure = exception::class.qualifiedName ?: exception::class.simpleName.orEmpty()
        val cleanupType = cleanupFailure?.let {
            it::class.qualifiedName ?: it::class.simpleName.orEmpty()
        }
        val failureType = if (cleanupType == null) primaryFailure else "$primaryFailure|cleanup:$cleanupType"
        registrations[moduleId] = current.copy(
            isEnabled = false,
            state = ModuleLifecycleState.FAILED,
            failureType = failureType,
        )
    }
}
