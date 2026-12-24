package com.rain.browser.core.capability

import com.rain.browser.core.serialization.ModulePayloadCodec
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.reflect.KClass

class CapabilityRegistryTest {
    private val contract = TestContract()

    @Test
    fun resolvesAndInvokesProviderWithCorrelationAndGeneration() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        val provider = TestProvider(contract) { call -> "response:" + call.payload }

        assertEquals(CapabilityRegistrationResult.Registered, owner.register(provider))
        val descriptor = registry.resolve(contract.contractId, contract.contractVersion)
        assertNotNull(descriptor)

        val result = owner.invoke(contract, call("request"))
        assertTrue(result is CapabilityResult.Success)
        result as CapabilityResult.Success
        assertEquals("response:request", result.payload)
        assertEquals("correlation-1", result.correlationId)
        assertEquals(descriptor!!.providerGeneration, result.providerGeneration)
    }

    @Test
    fun rejectsUnsupportedContractVersionBeforeProviderInvocation() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })
        val versionTwo = TestContract(contractVersion = 2)
        val result = owner.invoke(
            versionTwo,
            call("request").copy(contractVersion = 2),
        )
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.CONTRACT_VERSION_UNSUPPORTED, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun rejectsRequestTypeMismatchAgainstRegisteredProviderContract() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })
        val incompatible = object : CapabilityContract<Int, String> {
            override val contractId = contract.contractId
            override val contractVersion = contract.contractVersion
            override val requestType: KClass<Int> = Int::class
            override val responseType: KClass<String> = String::class
            override val requestCodec = IntCodec
            override val responseCodec = StringCodec
            override val maxRequestPayloadBytes = 1024
            override val maxResponsePayloadBytes = 1024
            override val supportedOperations = setOf("inspect")
        }
        val call = CapabilityCall(
            contractId = incompatible.contractId,
            contractVersion = incompatible.contractVersion,
            operationId = "inspect",
            correlationId = "correlation-type-mismatch",
            cancellationId = "cancel-type-mismatch",
            deadlineAtElapsedRealtimeMs = System.nanoTime() / 1_000_000L + 5_000L,
            idempotencyKey = null,
            payload = 7,
        )

        val result = owner.invoke(incompatible, call)
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.INVALID_REQUEST, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun rejectsResponseTypeMismatchAgainstRegisteredProviderContract() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })
        val incompatible = object : CapabilityContract<String, Int> {
            override val contractId = contract.contractId
            override val contractVersion = contract.contractVersion
            override val requestType: KClass<String> = String::class
            override val responseType: KClass<Int> = Int::class
            override val requestCodec = StringCodec
            override val responseCodec = IntCodec
            override val maxRequestPayloadBytes = 1024
            override val maxResponsePayloadBytes = 1024
            override val supportedOperations = setOf("inspect")
        }

        val result = owner.invoke(incompatible, call("request"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.INVALID_REQUEST, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun rejectsOperationSetMismatchAgainstRegisteredProviderContract() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })
        val incompatible = object : CapabilityContract<String, String> {
            override val contractId = contract.contractId
            override val contractVersion = contract.contractVersion
            override val requestType: KClass<String> = String::class
            override val responseType: KClass<String> = String::class
            override val requestCodec = StringCodec
            override val responseCodec = StringCodec
            override val maxRequestPayloadBytes = 1024
            override val maxResponsePayloadBytes = 1024
            override val supportedOperations = setOf("different-operation")
        }

        val result = owner.invoke(incompatible, call("request").copy(operationId = "different-operation"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.INVALID_REQUEST, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun rejectsOversizedSerializedRequestBeforeProviderInvocation() = runBlocking {
        val registry = CapabilityRegistry()
        val boundedContract = TestContract(maxRequestPayloadBytes = 2)
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(boundedContract) {
            invoked = true
            "unexpected"
        })

        val result = owner.invoke(boundedContract, call("request-too-large"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.INVALID_REQUEST, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun rejectsOversizedSerializedProviderResponse() = runBlocking {
        val registry = CapabilityRegistry()
        val boundedContract = TestContract(maxResponsePayloadBytes = 2)
        val owner = registry.beginOwnerLifecycle("test-owner")
        owner.register(TestProvider(boundedContract) { "response-too-large" })

        val result = owner.invoke(boundedContract, call("request"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.INTERNAL_FAILURE, result.error.code)
    }

    @Test
    fun rejectsExpiredDeadlineWithoutInvokingProvider() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })
        val result = owner.invoke(
            contract,
            call("request").copy(deadlineAtElapsedRealtimeMs = 0L),
        )
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.TIMEOUT, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun explicitCancellationStopsInFlightProvider() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        val started = CompletableDeferred<Unit>()
        val cancellation = CapabilityCancellation()
        owner.register(TestProvider(contract) {
            started.complete(Unit)
            awaitCancellation()
        })
        val invocation = async {
            owner.invoke(contract, call("request").copy(cancellation = cancellation))
        }
        started.await()
        cancellation.cancel()
        val result = invocation.await()
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.CANCELED, result.error.code)
    }

    @Test
    fun rejectsIncompatibleProviderReplacementForExistingContractVersion() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        owner.register(TestProvider(contract) { "original" })
        val generation = registry.resolve(contract.contractId, contract.contractVersion)!!.providerGeneration
        val incompatible = object : CapabilityProvider<Int, String> {
            override val contract = object : CapabilityContract<Int, String> {
                override val contractId = this@CapabilityRegistryTest.contract.contractId
                override val contractVersion = this@CapabilityRegistryTest.contract.contractVersion
                override val requestType: KClass<Int> = Int::class
                override val responseType: KClass<String> = String::class
                override val requestCodec = IntCodec
                override val responseCodec = StringCodec
                override val maxRequestPayloadBytes = 1024
                override val maxResponsePayloadBytes = 1024
                override val supportedOperations = setOf("inspect")
            }
            override fun authorizeCaller(callerModuleId: String): Boolean = callerModuleId == "test-owner"
            override suspend fun invoke(
                callerModuleId: String,
                call: CapabilityCall<Int>,
            ): String = "incompatible"
        }

        assertEquals(
            CapabilityRegistrationResult.InvalidContract,
            owner.replace(incompatible, generation),
        )
        assertEquals(generation, registry.resolve(contract.contractId, contract.contractVersion)!!.providerGeneration)
        assertEquals("original", (owner.invoke(contract, call("request")) as CapabilityResult.Success).payload)
    }

    @Test
    fun providerReplacementCancelsOldGeneration() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        val oldStarted = CompletableDeferred<Unit>()
        owner.register(TestProvider(contract) {
            oldStarted.complete(Unit)
            awaitCancellation()
        })
        val generation = registry.resolve(contract.contractId, contract.contractVersion)!!.providerGeneration
        val invocation = async { owner.invoke(contract, call("request")) }
        oldStarted.await()
        assertEquals(
            CapabilityRegistrationResult.Replaced,
            owner.replace(TestProvider(contract) { "new-response" }, generation),
        )
        val result = invocation.await()
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.PROVIDER_REPLACED, result.error.code)
    }

    @Test
    fun endingOwnerLifecycleRemovesProvidersAndRejectsStaleEndpoint() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        owner.register(TestProvider(contract) { "ready" })
        val generation = registry.resolve(contract.contractId, contract.contractVersion)!!.providerGeneration

        registry.endOwnerLifecycle(owner)

        assertEquals(null, registry.resolve(contract.contractId, contract.contractVersion))
        assertEquals(
            CapabilityRegistrationResult.OwnerUnavailable,
            owner.register(TestProvider(contract) { "stale" }),
        )
        assertEquals(
            CapabilityRegistrationResult.OwnerUnavailable,
            owner.unregister(contract.contractId, contract.contractVersion, generation),
        )
    }

    @Test
    fun providerLifecycleCancellationReturnsUnavailable() = runBlocking {
        val registry = CapabilityRegistry()
        val providerOwner = registry.beginOwnerLifecycle("test-owner")
        val caller = registry.beginOwnerLifecycle("caller")
        val started = CompletableDeferred<Unit>()
        providerOwner.register(object : CapabilityProvider<String, String> {
            override val contract = this@CapabilityRegistryTest.contract
            override fun authorizeCaller(callerModuleId: String): Boolean = callerModuleId == "caller"
            override suspend fun invoke(
                callerModuleId: String,
                call: CapabilityCall<String>,
            ): String {
                started.complete(Unit)
                awaitCancellation()
            }
        })
        val invocation = async { caller.invoke(contract, call("request")) }
        started.await()
        registry.endOwnerLifecycle(providerOwner)

        val result = invocation.await()
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.PROVIDER_UNAVAILABLE, result.error.code)
    }

    @Test
    fun callerLifecycleCancellationStopsInFlightProvider() = runBlocking {
        val registry = CapabilityRegistry()
        val providerOwner = registry.beginOwnerLifecycle("test-owner")
        val callerOwner = registry.beginOwnerLifecycle("caller")
        val started = CompletableDeferred<Unit>()
        providerOwner.register(object : CapabilityProvider<String, String> {
            override val contract = this@CapabilityRegistryTest.contract
            override fun authorizeCaller(callerModuleId: String): Boolean = callerModuleId == "caller"
            override suspend fun invoke(
                callerModuleId: String,
                call: CapabilityCall<String>,
            ): String {
                started.complete(Unit)
                awaitCancellation()
            }
        })
        val invocation = async { callerOwner.invoke(contract, call("request")) }
        started.await()
        registry.endOwnerLifecycle(callerOwner)

        val result = invocation.await()
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.PROVIDER_UNAVAILABLE, result.error.code)
    }

    @Test
    fun providerExceptionsAreSanitized() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        owner.register(TestProvider(contract) {
            throw IllegalStateException("secret server response")
        })
        val result = owner.invoke(contract, call("request"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.INTERNAL_FAILURE, result.error.code)
        assertFalse(result.error.safeMessageKey.contains("secret server response"))
    }

    @Test
    fun rejectsCallerThatProviderDoesNotAuthorize() = runBlocking {
        val registry = CapabilityRegistry()
        val providerOwner = registry.beginOwnerLifecycle("test-owner")
        val unauthorizedCaller = registry.beginOwnerLifecycle("other-module")
        var invoked = false
        providerOwner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })

        val result = unauthorizedCaller.invoke(contract, call("request"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.PERMISSION_DENIED, result.error.code)
        assertFalse(invoked)
    }

    @Test
    fun rejectsUnsupportedOperation() = runBlocking {
        val registry = CapabilityRegistry()
        val owner = registry.beginOwnerLifecycle("test-owner")
        var invoked = false
        owner.register(TestProvider(contract) {
            invoked = true
            "unexpected"
        })
        val result = owner.invoke(contract, call("request").copy(operationId = "unknown"))
        assertTrue(result is CapabilityResult.Failure)
        result as CapabilityResult.Failure
        assertEquals(CapabilityErrorCode.OPERATION_UNSUPPORTED, result.error.code)
        assertFalse(invoked)
    }

    private fun call(payload: String) = CapabilityCall(
        contractId = contract.contractId,
        contractVersion = contract.contractVersion,
        operationId = "inspect",
        correlationId = "correlation-1",
        cancellationId = "cancel-1",
        deadlineAtElapsedRealtimeMs = System.nanoTime() / 1_000_000L + 5_000L,
        idempotencyKey = null,
        payload = payload,
    )

    private class TestContract(
        override val contractVersion: Int = 1,
        override val maxRequestPayloadBytes: Int = 1024,
        override val maxResponsePayloadBytes: Int = 1024,
    ) : CapabilityContract<String, String> {
        override val contractId = "rain.test.echo"
        override val requestType: KClass<String> = String::class
        override val responseType: KClass<String> = String::class
        override val requestCodec = StringCodec
        override val responseCodec = StringCodec
        override val supportedOperations = setOf("inspect")
    }

    private object StringCodec : ModulePayloadCodec<String> {
        override val payloadType = String::class
        override fun encode(value: String, output: OutputStream) {
            output.write(value.toByteArray(Charsets.UTF_8))
        }
        override fun decode(input: ByteArrayInputStream): String =
            input.readBytes().toString(Charsets.UTF_8)
    }

    private object IntCodec : ModulePayloadCodec<Int> {
        override val payloadType = Int::class
        override fun encode(value: Int, output: OutputStream) {
            DataOutputStream(output).writeInt(value)
        }
        override fun decode(input: ByteArrayInputStream): Int =
            DataInputStream(input).readInt()
    }

    private class TestProvider(
        override val contract: CapabilityContract<String, String>,
        private val handler: suspend (CapabilityCall<String>) -> String,
    ) : CapabilityProvider<String, String> {
        override fun authorizeCaller(callerModuleId: String): Boolean =
            callerModuleId == "test-owner"

        override suspend fun invoke(
            callerModuleId: String,
            call: CapabilityCall<String>,
        ): String = handler(call)
    }
}
