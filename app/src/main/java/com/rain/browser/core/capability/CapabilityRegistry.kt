package com.rain.browser.core.capability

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
    suspend fun invoke(call: CapabilityCall<Request>): Response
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
}

/**
 * Generic capability lookup and request routing. Providers remain feature-owned.
 * Core contains no feature-name routing, business logic, storage ownership or byte-stream handling.
 */
@Singleton
class CapabilityRegistry @Inject constructor() {
    private val lock = Any()
    private val registrations = mutableMapOf<ContractKey, RegisteredCapability>()
    private val nextGeneration = AtomicLong(0L)

    /** Monotonic process clock; internal visibility supports deterministic deadline tests. */
    internal var clockMillis: () -> Long = { System.nanoTime() / 1_000_000L }

    fun register(provider: CapabilityProvider<*, *>): CapabilityRegistrationResult {
        val contract = provider.contract
        if (!isValid(contract)) return CapabilityRegistrationResult.InvalidContract
        val key = ContractKey(contract.contractId, contract.contractVersion)
        synchronized(lock) {
            if (registrations.containsKey(key)) return CapabilityRegistrationResult.Duplicate
            registrations[key] = newRegistration(provider)
        }
        return CapabilityRegistrationResult.Registered
    }

    fun replace(
        provider: CapabilityProvider<*, *>,
        expectedGeneration: Long,
    ): CapabilityRegistrationResult {
        val contract = provider.contract
        if (!isValid(contract)) return CapabilityRegistrationResult.InvalidContract
        val key = ContractKey(contract.contractId, contract.contractVersion)
        val previous = synchronized(lock) {
            val current = registrations[key] ?: return CapabilityRegistrationResult.NotFound
            if (current.generation != expectedGeneration) {
                return CapabilityRegistrationResult.GenerationMismatch
            }
            registrations[key] = newRegistration(provider)
            current
        }
        previous.ownerJob.cancel()
        return CapabilityRegistrationResult.Replaced
    }

    fun unregister(
        contractId: String,
        contractVersion: Int,
        expectedGeneration: Long,
    ): CapabilityRegistrationResult {
        val key = ContractKey(contractId, contractVersion)
        val removed = synchronized(lock) {
            val current = registrations[key] ?: return CapabilityRegistrationResult.NotFound
            if (current.generation != expectedGeneration) {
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
                    supportedOperations = registration.provider.contract.supportedOperations.toSet(),
                )
            }
        }
    }

    suspend fun <Request : Any, Response : Any> invoke(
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
        if (call.operationId !in contract.supportedOperations) {
            return failure(call, null, CapabilityErrorCode.OPERATION_UNSUPPORTED,
                CapabilityRetryDisposition.NEVER, "core.capability.operation_unsupported")
        }
        if (call.cancellation.isCancelled) {
            return failure(call, null, CapabilityErrorCode.CANCELED,
                CapabilityRetryDisposition.NEVER, "core.capability.canceled")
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

        val remainingMillis = call.deadlineAtElapsedRealtimeMs - clockMillis()
        if (remainingMillis <= 0L) {
            return failure(call, registration.generation, CapabilityErrorCode.TIMEOUT,
                CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.timeout")
        }

        @Suppress("UNCHECKED_CAST")
        val provider = registration.provider as CapabilityProvider<Request, Response>
        val operation: Deferred<Response> = CoroutineScope(registration.ownerJob).async {
            provider.invoke(call)
        }
        val cancellationRegistration = call.cancellation.invokeOnCancel {
            operation.cancel(CancellationException("Capability call canceled"))
        }

        return try {
            val response = withTimeout(remainingMillis) { operation.await() }
            val currentGeneration = synchronized(lock) { registrations[key]?.generation }
            if (currentGeneration != registration.generation) {
                failure(call, registration.generation, CapabilityErrorCode.PROVIDER_REPLACED,
                    CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.provider_replaced")
            } else if (!contract.responseType.isInstance(response)) {
                failure(call, registration.generation, CapabilityErrorCode.INTERNAL_FAILURE,
                    CapabilityRetryDisposition.NEVER, "core.capability.invalid_provider_response")
            } else {
                CapabilityResult.Success(
                    correlationId = call.correlationId,
                    providerGeneration = registration.generation,
                    payload = contract.responseType.java.cast(response),
                )
            }
        } catch (timeout: TimeoutCancellationException) {
            operation.cancel()
            failure(call, registration.generation, CapabilityErrorCode.TIMEOUT,
                CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.timeout")
        } catch (cancellation: CancellationException) {
            operation.cancel()
            if (!currentCoroutineContext().isActive) throw cancellation
            if (call.cancellation.isCancelled) {
                failure(call, registration.generation, CapabilityErrorCode.CANCELED,
                    CapabilityRetryDisposition.NEVER, "core.capability.canceled")
            } else {
                failure(call, registration.generation, CapabilityErrorCode.PROVIDER_REPLACED,
                    CapabilityRetryDisposition.AFTER_CONDITION, "core.capability.provider_replaced")
            }
        } catch (exception: Exception) {
            failure(call, registration.generation, CapabilityErrorCode.INTERNAL_FAILURE,
                CapabilityRetryDisposition.NEVER, "core.capability.internal_failure")
        } finally {
            cancellationRegistration.close()
            if (!operation.isCompleted) operation.cancel()
        }
    }

    private fun isValid(contract: CapabilityContract<*, *>): Boolean =
        contract.contractId.isNotBlank() &&
            contract.contractVersion > 0 &&
            contract.supportedOperations.isNotEmpty() &&
            contract.supportedOperations.none(String::isBlank)

    private fun newRegistration(provider: CapabilityProvider<*, *>) = RegisteredCapability(
        provider = provider,
        generation = nextGeneration.incrementAndGet(),
        ownerJob = SupervisorJob(),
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

    private data class RegisteredCapability(
        val provider: CapabilityProvider<*, *>,
        val generation: Long,
        val ownerJob: Job,
    )
}
