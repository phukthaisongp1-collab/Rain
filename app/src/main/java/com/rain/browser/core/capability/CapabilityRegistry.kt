package com.rain.browser.core.capability

import com.rain.browser.core.serialization.CorePayloadSerializer
import com.rain.browser.core.serialization.ModulePayloadCodec
import com.rain.browser.core.serialization.PayloadSerializationResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeout
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

/**
 * A feature-owned typed contract. Core uses only stable identity, version and type metadata.
 * It does not interpret feature payloads or operation semantics.
 */
interface CapabilityContract<Request : Any, Response : Any> {
    val contractId: String
    val contractVersion: Int
    val requestType: KClass<Request>
    val responseType: KClass<Response>
    val requestCodec: ModulePayloadCodec<Request>
    val responseCodec: ModulePayloadCodec<Response>
    val maxRequestPayloadBytes: Int
    val maxResponsePayloadBytes: Int
    val supportedOperations: Set<String>
}

data class CapabilityCall<Request : Any>(
    val contractId: String,
    val contractVersion: Int,
    val operationId: String,
    val correlationId: String,
    val cancellationId: String,
    val deadlineAtElapsedRealtimeMs: Long,
    val idempotencyKey: String?,
    val payload: Request,
    val cancellation: CapabilityCancellation = CapabilityCancellation(),
)

/** Idempotent cancellation signal shared with the provider invocation. */
class CapabilityCancellation {
    private val cancelled = AtomicBoolean(false)
    private val nextListenerId = AtomicLong(0L)
    private val listeners = ConcurrentHashMap<Long, () -> Unit>()

    val isCancelled: Boolean
        get() = cancelled.get()

    fun cancel() {
        if (!cancelled.compareAndSet(false, true)) return
        val callbacks = listeners.values.toList()
        listeners.clear()
        callbacks.forEach { callback -> runCatching(callback) }
    }

    internal fun invokeOnCancel(callback: () -> Unit): AutoCloseable {
        if (isCancelled) {
            runCatching(callback)
            return AutoCloseable { }
        }
        val id = nextListenerId.incrementAndGet()
        listeners[id] = callback
        if (isCancelled && listeners.remove(id) != null) runCatching(callback)
        return AutoCloseable { listeners.remove(id) }
    }
}

enum class CapabilityErrorCode {
    CONTRACT_VERSION_UNSUPPORTED,
    OPERATION_UNSUPPORTED,
    PROVIDER_UNAVAILABLE,
    PROVIDER_REPLACED,
    PERMISSION_DENIED,
    INVALID_REQUEST,
    TIMEOUT,
    CANCELED,
    INTERNAL_FAILURE,
}

enum class CapabilityRetryDisposition {
    NEVER,
    AFTER_CONDITION,
    EXPLICIT_RETRY,
}

data class CapabilityError(
    val code: CapabilityErrorCode,
    val retryDisposition: CapabilityRetryDisposition,
    val safeMessageKey: String,
    val operationId: String,
    val correlationId: String,
    val retryAfterMillis: Long? = null,
    val safeDiagnosticId: String? = null,
)

sealed interface CapabilityResult<out Response : Any> {
    data class Success<Response : Any>(
        val correlationId: String,
        val providerGeneration: Long,
        val payload: Response,
    ) : CapabilityResult<Response>

    data class Failure(
        val correlationId: String,
        val providerGeneration: Long?,
        val error: CapabilityError,
    ) : CapabilityResult<Nothing>
}

/** Implemented and owned by the feature that provides the capability. */
interface CapabilityProvider<Request : Any, Response : Any> {
    val contract: CapabilityContract<Request, Response>

    /** Provider-owned authorization; Core supplies a trusted caller identity. */
    fun authorizeCaller(callerModuleId: String): Boolean = false

    suspend fun invoke(
        callerModuleId: String,
        call: CapabilityCall<Request>,
    ): Response
}

data class CapabilityDescriptor(
    val contractId: String,
    val contractVersion: Int,
    val providerGeneration: Long,
    val supportedOperations: Set<String>,
)

sealed interface CapabilityRegistrationResult {
    data object Registered : CapabilityRegistrationResult
    data object Replaced : CapabilityRegistrationResult
    data object Unregistered : CapabilityRegistrationResult
    data object InvalidContract : CapabilityRegistrationResult
    data object Duplicate : CapabilityRegistrationResult
    data object NotFound : CapabilityRegistrationResult
    data object GenerationMismatch : CapabilityRegistrationResult
    data object OwnerUnavailable : CapabilityRegistrationResult
}

/**
 * Generic capability lookup and request routing. Providers remain feature-owned.
 * Core contains no feature-name routing, business logic, storage ownership or byte-stream handling.
 */
@Singleton
class CapabilityRegistry @Inject constructor(
    private val serializer: CorePayloadSerializer,
) {
    constructor() : this(CorePayloadSerializer())

    private val lock = Any()
    private val registrations = mutableMapOf<ContractKey, RegisteredCapability>()
    private val ownerLifecycleJobs = mutableMapOf<String, Job>()
    private val nextGeneration = AtomicLong(0L)

    /** Monotonic process clock; internal visibility supports deterministic deadline tests. */
    internal var clockMillis: () -> Long = { System.nanoTime() / 1_000_000L }

    internal fun beginOwnerLifecycle(ownerModuleId: String): ModuleCapabilityEndpoint {
        require(ownerModuleId.isNotBlank()) { "Owner module ID must not be blank." }
        val ownerJob = SupervisorJob()
        val cleanup = synchronized(lock) {
            val previous = ownerLifecycleJobs.put(ownerModuleId, ownerJob)
            val keys = if (previous == null) {
                emptyList()
            } else {
                registrations.filterValues {
                    it.ownerModuleId == ownerModuleId && it.ownerLifecycleJob === previous
                }.keys.toList()
            }
            previous to keys.mapNotNull(registrations::remove)
        }
        cleanup.first?.cancel()
        cleanup.second.forEach { it.ownerJob.cancel() }
        return ModuleCapabilityEndpoint(this, ownerModuleId, ownerJob)
    }

    internal fun endOwnerLifecycle(endpoint: ModuleCapabilityEndpoint) {
        val removed = synchronized(lock) {
            if (ownerLifecycleJobs[endpoint.ownerModuleId] !== endpoint.ownerJob) return
            ownerLifecycleJobs.remove(endpoint.ownerModuleId)
            val keys = registrations.filterValues {
                it.ownerModuleId == endpoint.ownerModuleId &&
                    it.ownerLifecycleJob === endpoint.ownerJob
            }.keys.toList()
            keys.mapNotNull(registrations::remove)
        }
        endpoint.ownerJob.cancel()
        removed.forEach { it.ownerJob.cancel() }
    }

    internal fun register(
        ownerModuleId: String,
        ownerLifecycleJob: Job,
        provider: CapabilityProvider<*, *>,
    ): CapabilityRegistrationResult {
        val contract = provider.contract
        if (!isValid(contract)) return CapabilityRegistrationResult.InvalidContract
        val key = ContractKey(contract.contractId, contract.contractVersion)
        synchronized(lock) {
            if (ownerLifecycleJobs[ownerModuleId] !== ownerLifecycleJob) {
                return CapabilityRegistrationResult.OwnerUnavailable
            }
            if (registrations.containsKey(key)) return CapabilityRegistrationResult.Duplicate
            registrations[key] = newRegistration(ownerModuleId, ownerLifecycleJob, provider, contract)
        }
        return CapabilityRegistrationResult.Registered
    }

    internal fun replace(
        ownerModuleId: String,
        ownerLifecycleJob: Job,
        provider: CapabilityProvider<*, *>,
        expectedGeneration: Long,
    ): CapabilityRegistrationResult {
        val contract = provider.contract
        if (!isValid(contract)) return CapabilityRegistrationResult.InvalidContract
        val key = ContractKey(contract.contractId, contract.contractVersion)
        val previous = synchronized(lock) {
            if (ownerLifecycleJobs[ownerModuleId] !== ownerLifecycleJob) {
                return CapabilityRegistrationResult.OwnerUnavailable
            }
            val current = registrations[key] ?: return CapabilityRegistrationResult.NotFound
            if (
                current.ownerModuleId != ownerModuleId ||
                current.ownerLifecycleJob !== ownerLifecycleJob ||
                current.generation != expectedGeneration
            ) {
                return CapabilityRegistrationResult.GenerationMismatch
            }
            if (!current.contract.matches(contract)) return CapabilityRegistrationResult.InvalidContract
            registrations[key] = newRegistration(ownerModuleId, ownerLifecycleJob, provider, contract)
            current
        }
        previous.ownerJob.cancel()
        return CapabilityRegistrationResult.Replaced
    }

    internal fun unregister(
        ownerModuleId: String,
        ownerLifecycleJob: Job,
        contractId: String,
        contractVersion: Int,
        expectedGeneration: Long,
    ): CapabilityRegistrationResult {
        val key = ContractKey(contractId, contractVersion)
        val removed = synchronized(lock) {
            if (ownerLifecycleJobs[ownerModuleId] !== ownerLifecycleJob) {
                return CapabilityRegistrationResult.OwnerUnavailable
            }
            val current = registrations[key] ?: return CapabilityRegistrationResult.NotFound
            if (
                current.ownerModuleId != ownerModuleId ||
                current.ownerLifecycleJob !== ownerLifecycleJob ||
                current.generation != expectedGeneration
            ) {
                return CapabilityRegistrationResult.GenerationMismatch
            }
            registrations.remove(key)
        }
        removed?.ownerJob?.cancel()
        return CapabilityRegistrationResult.Unregistered
    }

    fun resolve(contractId: String, contractVersion: Int): CapabilityDescriptor? {
        val key = ContractKey(contractId, contractVersion)
        return synchronized(lock) {
            registrations[key]?.let { registration ->
                CapabilityDescriptor(
                    contractId = key.contractId,
                    contractVersion = key.contractVersion,
                    providerGeneration = registration.generation,
                    supportedOperations = registration.contract.supportedOperations,
                )
            }
        }
    }

    internal suspend fun <Request : Any, Response : Any> invoke(
        callerModuleId: String,
        callerLifecycleJob: Job,
        contract: CapabilityContract<Request, Response>,
        call: CapabilityCall<Request>,
    ): CapabilityResult<Response> {
        if (
            !isValid(contract) ||
            call.contractId != contract.contractId ||
            call.contractVersion != contract.contractVersion ||
            call.correlationId.isBlank() ||
            call.cancellationId.isBlank() ||
            call.operationId.isBlank() ||
            !contract.requestType.isInstance(call.payload)
        ) {
            return failure(call, null, CapabilityErrorCode.INVALID_REQUEST,
                CapabilityRetryDisposition.NEVER, "core.capability.invalid_request")
        }
        if (call.cancellation.isCancelled) {
            return failure(call, null, CapabilityErrorCode.CANCELED,
                CapabilityRetryDisposition.NEVER, "core.capability.canceled")
        }
        val callerIsActive = synchronized(lock) {
            ownerLifecycleJobs[callerModuleId] === callerLifecycleJob
        }
        if (!callerIsActive || !callerLifecycleJob.isActive) {
            return failure(call, null, CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.caller_unavailable")
        }

        val key = ContractKey(contract.contractId, contract.contractVersion)
        val registration = synchronized(lock) { registrations[key] }
        if (registration == null) {
            val sameIdExists = synchronized(lock) {
                registrations.keys.any { it.contractId == contract.contractId }
            }
            return failure(
                call,
                null,
                if (sameIdExists) CapabilityErrorCode.CONTRACT_VERSION_UNSUPPORTED
                else CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                CapabilityRetryDisposition.AFTER_CONDITION,
                if (sameIdExists) "core.capability.version_unsupported"
                else "core.capability.provider_unavailable",
            )
        }

        if (!registration.contract.matches(contract)) {
            return failure(call, registration.generation, CapabilityErrorCode.INVALID_REQUEST,
                CapabilityRetryDisposition.NEVER, "core.capability.contract_mismatch")
        }
        if (call.operationId !in registration.contract.supportedOperations) {
            return failure(call, registration.generation, CapabilityErrorCode.OPERATION_UNSUPPORTED,
                CapabilityRetryDisposition.NEVER, "core.capability.operation_unsupported")
        }

        val remainingMillis = call.deadlineAtElapsedRealtimeMs - clockMillis()
        if (remainingMillis <= 0L) {
            return failure(call, registration.generation, CapabilityErrorCode.TIMEOUT,
                CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.timeout")
        }

        @Suppress("UNCHECKED_CAST")
        val provider = registration.provider as CapabilityProvider<Request, Response>
        val authorized = runCatching { provider.authorizeCaller(callerModuleId) }.getOrDefault(false)
        if (!authorized) {
            return failure(call, registration.generation, CapabilityErrorCode.PERMISSION_DENIED,
                CapabilityRetryDisposition.NEVER, "core.capability.permission_denied")
        }
        val serializedRequest = when (
            val encoded = serializer.serialize(
                contractId = contract.contractId,
                contractVersion = contract.contractVersion,
                value = call.payload,
                codec = contract.requestCodec,
                maxPayloadBytes = contract.maxRequestPayloadBytes,
            )
        ) {
            is PayloadSerializationResult.Success -> encoded.value
            is PayloadSerializationResult.Failure -> return failure(
                call,
                registration.generation,
                CapabilityErrorCode.INVALID_REQUEST,
                CapabilityRetryDisposition.NEVER,
                "core.capability.invalid_request",
            )
        }
        @Suppress("UNCHECKED_CAST")
        val providerRequestCodec = registration.contract.requestCodec as ModulePayloadCodec<Request>
        val providerRequest = when (
            val decoded = serializer.deserialize(
                payload = serializedRequest,
                expectedContractId = registration.contract.contractId,
                expectedContractVersion = registration.contract.contractVersion,
                codec = providerRequestCodec,
                maxPayloadBytes = registration.contract.maxRequestPayloadBytes,
            )
        ) {
            is PayloadSerializationResult.Success -> decoded.value
            is PayloadSerializationResult.Failure -> return failure(
                call,
                registration.generation,
                CapabilityErrorCode.INVALID_REQUEST,
                CapabilityRetryDisposition.NEVER,
                "core.capability.invalid_request",
            )
        }
        val providerCall = call.copy(payload = providerRequest)
        if (call.cancellation.isCancelled) {
            return failure(
                call,
                registration.generation,
                CapabilityErrorCode.CANCELED,
                CapabilityRetryDisposition.NEVER,
                "core.capability.canceled",
            )
        }
        if (!callerLifecycleJob.isActive || !registration.ownerLifecycleJob.isActive) {
            return failure(
                call,
                registration.generation,
                CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                CapabilityRetryDisposition.AFTER_CONDITION,
                "core.capability.provider_unavailable",
            )
        }
        val operationTimeoutMillis = call.deadlineAtElapsedRealtimeMs - clockMillis()
        if (operationTimeoutMillis <= 0L) {
            return failure(
                call,
                registration.generation,
                CapabilityErrorCode.TIMEOUT,
                CapabilityRetryDisposition.AFTER_CONDITION,
                "core.capability.timeout",
            )
        }
        val operation: Deferred<Response> = CoroutineScope(registration.ownerJob).async {
            provider.invoke(callerModuleId, providerCall)
        }
        val cancellationRegistration = call.cancellation.invokeOnCancel {
            operation.cancel(CancellationException("Capability call canceled"))
        }
        val callerLifecycleRegistration = callerLifecycleJob.invokeOnCompletion {
            operation.cancel(CancellationException("Caller module lifecycle ended"))
        }

        return try {
            val response = withTimeout(operationTimeoutMillis) { operation.await() }
            val currentGeneration = synchronized(lock) { registrations[key]?.generation }
            when {
                !callerLifecycleJob.isActive -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                    CapabilityRetryDisposition.AFTER_CONDITION,
                    "core.capability.caller_unavailable",
                )
                currentGeneration == null -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                    CapabilityRetryDisposition.AFTER_CONDITION,
                    "core.capability.provider_unavailable",
                )
                currentGeneration != registration.generation -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.PROVIDER_REPLACED,
                    CapabilityRetryDisposition.AFTER_CONDITION,
                    "core.capability.provider_replaced",
                )
                !registration.contract.responseType.isInstance(response) -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.INTERNAL_FAILURE,
                    CapabilityRetryDisposition.NEVER,
                    "core.capability.invalid_provider_response",
                )
                else -> {
                    @Suppress("UNCHECKED_CAST")
                    val providerResponseCodec =
                        registration.contract.responseCodec as ModulePayloadCodec<Response>
                    when (
                        val encodedResponse = serializer.serialize(
                            contractId = registration.contract.contractId,
                            contractVersion = registration.contract.contractVersion,
                            value = response,
                            codec = providerResponseCodec,
                            maxPayloadBytes = registration.contract.maxResponsePayloadBytes,
                        )
                    ) {
                        is PayloadSerializationResult.Failure -> failure(
                            call,
                            registration.generation,
                            CapabilityErrorCode.INTERNAL_FAILURE,
                            CapabilityRetryDisposition.NEVER,
                            "core.capability.invalid_provider_response",
                        )
                        is PayloadSerializationResult.Success -> when (
                            val decodedResponse = serializer.deserialize(
                                payload = encodedResponse.value,
                                expectedContractId = contract.contractId,
                                expectedContractVersion = contract.contractVersion,
                                codec = contract.responseCodec,
                                maxPayloadBytes = contract.maxResponsePayloadBytes,
                            )
                        ) {
                            is PayloadSerializationResult.Failure -> failure(
                                call,
                                registration.generation,
                                CapabilityErrorCode.INTERNAL_FAILURE,
                                CapabilityRetryDisposition.NEVER,
                                "core.capability.invalid_provider_response",
                            )
                            is PayloadSerializationResult.Success -> {
                                val finalGeneration = synchronized(lock) { registrations[key]?.generation }
                                when {
                                    call.cancellation.isCancelled -> failure(
                                        call,
                                        registration.generation,
                                        CapabilityErrorCode.CANCELED,
                                        CapabilityRetryDisposition.NEVER,
                                        "core.capability.canceled",
                                    )
                                    call.deadlineAtElapsedRealtimeMs - clockMillis() <= 0L -> failure(
                                        call,
                                        registration.generation,
                                        CapabilityErrorCode.TIMEOUT,
                                        CapabilityRetryDisposition.AFTER_CONDITION,
                                        "core.capability.timeout",
                                    )
                                    !callerLifecycleJob.isActive -> failure(
                                        call,
                                        registration.generation,
                                        CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                                        CapabilityRetryDisposition.AFTER_CONDITION,
                                        "core.capability.caller_unavailable",
                                    )
                                    finalGeneration == null -> failure(
                                        call,
                                        registration.generation,
                                        CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                                        CapabilityRetryDisposition.AFTER_CONDITION,
                                        "core.capability.provider_unavailable",
                                    )
                                    finalGeneration != registration.generation -> failure(
                                        call,
                                        registration.generation,
                                        CapabilityErrorCode.PROVIDER_REPLACED,
                                        CapabilityRetryDisposition.AFTER_CONDITION,
                                        "core.capability.provider_replaced",
                                    )
                                    else -> CapabilityResult.Success(
                                        correlationId = call.correlationId,
                                        providerGeneration = registration.generation,
                                        payload = decodedResponse.value,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            operation.cancel()
            failure(call, registration.generation, CapabilityErrorCode.TIMEOUT,
                CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.timeout")
        } catch (cancellation: CancellationException) {
            operation.cancel()
            if (!currentCoroutineContext().isActive) throw cancellation
            when {
                call.cancellation.isCancelled -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.CANCELED,
                    CapabilityRetryDisposition.NEVER,
                    "core.capability.canceled",
                )
                !callerLifecycleJob.isActive || !registration.ownerLifecycleJob.isActive -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.PROVIDER_UNAVAILABLE,
                    CapabilityRetryDisposition.AFTER_CONDITION,
                    if (!callerLifecycleJob.isActive) {
                        "core.capability.caller_unavailable"
                    } else {
                        "core.capability.provider_unavailable"
                    },
                )
                else -> failure(
                    call,
                    registration.generation,
                    CapabilityErrorCode.PROVIDER_REPLACED,
                    CapabilityRetryDisposition.AFTER_CONDITION,
                    "core.capability.provider_replaced",
                )
            }
        } catch (exception: Exception) {
            failure(call, registration.generation, CapabilityErrorCode.INTERNAL_FAILURE,
                CapabilityRetryDisposition.NEVER, "core.capability.internal_failure")
        } finally {
            cancellationRegistration.close()
            callerLifecycleRegistration.dispose()
            if (!operation.isCompleted) operation.cancel()
        }
    }

    private fun isValid(contract: CapabilityContract<*, *>): Boolean =
        contract.contractId.isNotBlank() &&
            contract.contractVersion > 0 &&
            contract.requestCodec.payloadType == contract.requestType &&
            contract.responseCodec.payloadType == contract.responseType &&
            contract.maxRequestPayloadBytes > 0 &&
            contract.maxResponsePayloadBytes > 0 &&
            contract.supportedOperations.isNotEmpty() &&
            contract.supportedOperations.none(String::isBlank)

    private fun newRegistration(
        ownerModuleId: String,
        ownerLifecycleJob: Job,
        provider: CapabilityProvider<*, *>,
        contract: CapabilityContract<*, *>,
    ) = RegisteredCapability(
        provider = provider,
        ownerModuleId = ownerModuleId,
        ownerLifecycleJob = ownerLifecycleJob,
        contract = ContractSnapshot(
            contractId = contract.contractId,
            contractVersion = contract.contractVersion,
            requestType = contract.requestType,
            responseType = contract.responseType,
            requestCodec = contract.requestCodec,
            responseCodec = contract.responseCodec,
            maxRequestPayloadBytes = contract.maxRequestPayloadBytes,
            maxResponsePayloadBytes = contract.maxResponsePayloadBytes,
            supportedOperations = Collections.unmodifiableSet(LinkedHashSet(contract.supportedOperations)),
        ),
        generation = nextGeneration.incrementAndGet(),
        ownerJob = SupervisorJob(ownerLifecycleJob),
    )

    private fun <Request : Any> failure(
        call: CapabilityCall<Request>,
        generation: Long?,
        code: CapabilityErrorCode,
        retryDisposition: CapabilityRetryDisposition,
        safeMessageKey: String,
    ) = CapabilityResult.Failure(
        correlationId = call.correlationId,
        providerGeneration = generation,
        error = CapabilityError(
            code = code,
            retryDisposition = retryDisposition,
            safeMessageKey = safeMessageKey,
            operationId = call.operationId,
            correlationId = call.correlationId,
        ),
    )

    private data class ContractKey(val contractId: String, val contractVersion: Int)

    private data class ContractSnapshot(
        val contractId: String,
        val contractVersion: Int,
        val requestType: KClass<*>,
        val responseType: KClass<*>,
        val requestCodec: ModulePayloadCodec<*>,
        val responseCodec: ModulePayloadCodec<*>,
        val maxRequestPayloadBytes: Int,
        val maxResponsePayloadBytes: Int,
        val supportedOperations: Set<String>,
    ) {
        fun matches(contract: CapabilityContract<*, *>): Boolean =
            contractId == contract.contractId &&
                contractVersion == contract.contractVersion &&
                requestType == contract.requestType &&
                responseType == contract.responseType &&
                requestCodec.payloadType == contract.requestCodec.payloadType &&
                responseCodec.payloadType == contract.responseCodec.payloadType &&
                maxRequestPayloadBytes == contract.maxRequestPayloadBytes &&
                maxResponsePayloadBytes == contract.maxResponsePayloadBytes &&
                supportedOperations == contract.supportedOperations
    }

    private data class RegisteredCapability(
        val provider: CapabilityProvider<*, *>,
        val ownerModuleId: String,
        val ownerLifecycleJob: Job,
        val contract: ContractSnapshot,
        val generation: Long,
        val ownerJob: Job,
    )
}

/** Provider-registration surface bound to one module identity and lifecycle job. */
class ModuleCapabilityEndpoint internal constructor(
    private val registry: CapabilityRegistry,
    internal val ownerModuleId: String,
    internal val ownerJob: Job,
) {
    fun register(provider: CapabilityProvider<*, *>): CapabilityRegistrationResult =
        registry.register(ownerModuleId, ownerJob, provider)

    fun replace(
        provider: CapabilityProvider<*, *>,
        expectedProviderGeneration: Long,
    ): CapabilityRegistrationResult =
        registry.replace(ownerModuleId, ownerJob, provider, expectedProviderGeneration)

    fun unregister(
        contractId: String,
        contractVersion: Int,
        expectedProviderGeneration: Long,
    ): CapabilityRegistrationResult =
        registry.unregister(
            ownerModuleId,
            ownerJob,
            contractId,
            contractVersion,
            expectedProviderGeneration,
        )

    suspend fun <Request : Any, Response : Any> invoke(
        contract: CapabilityContract<Request, Response>,
        call: CapabilityCall<Request>,
    ): CapabilityResult<Response> = registry.invoke(ownerModuleId, ownerJob, contract, call)
}
