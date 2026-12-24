package com.rain.browser.core.module

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import com.rain.browser.core.capability.CapabilityContract
import com.rain.browser.core.capability.CapabilityProvider
import com.rain.browser.core.capability.CapabilityRegistry
import com.rain.browser.core.capability.CapabilityCall
import com.rain.browser.core.serialization.ModulePayloadCodec
import java.io.ByteArrayInputStream
import java.io.OutputStream
import kotlin.reflect.KClass
import org.junit.Test

class ModuleRegistryTest {
    @Test
    fun registersModuleAndRunsRegistrationLifecycle() {
        val module = TestFeatureModule(id = "sample")
        val registry = ModuleRegistry(emptySet())

        assertEquals(ModuleRegistrationResult.Registered, registry.register(module))
        assertEquals(1, module.registerCalls)
        assertEquals(ModuleLifecycleState.REGISTERED, registry.get("sample")?.state)
    }

    @Test
    fun rejectsDuplicateModuleIdsWithoutReplacingOriginal() {
        val original = TestFeatureModule(id = "duplicate")
        val duplicate = TestFeatureModule(id = "duplicate")
        val registry = ModuleRegistry(emptySet())

        assertEquals(ModuleRegistrationResult.Registered, registry.register(original))
        assertEquals(ModuleRegistrationResult.DuplicateId, registry.register(duplicate))
        assertEquals(original, registry.get("duplicate")?.module)
        assertEquals(0, duplicate.registerCalls)
    }

    @Test
    fun snapshotsModuleIdentityAtRegistration() {
        var currentId = "stable-module-id"
        val module = object : FeatureModule {
            override val id: String
                get() = currentId
            override val nameResId = 0
            override val iconResId = 0
            override val entryPoints = emptyList<ModuleEntryPoint>()
            override val outgoingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val incomingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val requirements = ModuleRequirements()
        }
        val registry = ModuleRegistry(emptySet())

        assertEquals(ModuleRegistrationResult.Registered, registry.register(module))
        currentId = "spoofed-module-id"

        assertNotNull(registry.get("stable-module-id"))
        assertEquals(null, registry.get("spoofed-module-id"))
        assertEquals("stable-module-id", registry.get("stable-module-id")?.moduleId)
    }

    @Test
    fun disabledModuleDoesNotStartAndCanBeEnabledAgain() {
        val module = TestFeatureModule(id = "toggle")
        val registry = ModuleRegistry(emptySet())
        registry.register(module)

        assertTrue(registry.setEnabled("toggle", false))
        assertFalse(registry.start("toggle"))
        assertEquals(ModuleLifecycleState.DISABLED, registry.get("toggle")?.state)

        assertTrue(registry.setEnabled("toggle", true))
        assertTrue(registry.start("toggle"))
        assertEquals(1, module.startCalls)
        assertEquals(ModuleLifecycleState.RUNNING, registry.get("toggle")?.state)
    }

    @Test
    fun stoppingModuleRemovesItsCapabilityProviders() {
        val capabilityRegistry = CapabilityRegistry()
        val module = CapabilityTestModule()
        val registry = ModuleRegistry(emptySet(), capabilityRegistry)
        registry.register(module)

        assertTrue(registry.start(module.id))
        assertNotNull(capabilityRegistry.resolve("rain.test.module-owned", 1))
        assertTrue(registry.stop(module.id))
        assertEquals(null, capabilityRegistry.resolve("rain.test.module-owned", 1))
    }

    @Test
    fun stopCancelsProvidersAndMarksModuleStoppingBeforeCallback() {
        val capabilityRegistry = CapabilityRegistry()
        lateinit var registry: ModuleRegistry
        var observedStopBoundary = false
        val module = object : FeatureModule {
            override val id = "stop-order"
            override val nameResId = 0
            override val iconResId = 0
            override val entryPoints = emptyList<ModuleEntryPoint>()
            override val outgoingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val incomingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val requirements = ModuleRequirements()

            override fun onStart(context: ModuleRuntimeContext) {
                context.capabilities.register(object : CapabilityProvider<String, String> {
                    override val contract = object : CapabilityContract<String, String> {
                        override val contractId = "rain.test.stop-order"
                        override val contractVersion = 1
                        override val requestType: KClass<String> = String::class
                        override val responseType: KClass<String> = String::class
                        override val requestCodec = StringCodec
                        override val responseCodec = StringCodec
                        override val maxRequestPayloadBytes = 1024
                        override val maxResponsePayloadBytes = 1024
                        override val supportedOperations = setOf("inspect")
                    }
                    override suspend fun invoke(
                        callerModuleId: String,
                        call: CapabilityCall<String>,
                    ): String = call.payload
                })
            }

            override fun onStop() {
                assertEquals(ModuleLifecycleState.STOPPING, registry.get(id)?.state)
                assertEquals(null, capabilityRegistry.resolve("rain.test.stop-order", 1))
                observedStopBoundary = true
            }
        }
        registry = ModuleRegistry(emptySet(), capabilityRegistry)
        registry.register(module)

        assertTrue(registry.start(module.id))
        assertTrue(registry.stop(module.id))
        assertTrue(observedStopBoundary)
        assertEquals(ModuleLifecycleState.REGISTERED, registry.get(module.id)?.state)
    }

    @Test
    fun startFailureIsIsolatedFromOtherModules() {
        val failingModule = TestFeatureModule(
            id = "failing",
            startFailure = IllegalStateException("expected test failure"),
        )
        val healthyModule = TestFeatureModule(id = "healthy")
        val registry = ModuleRegistry(emptySet())

        assertEquals(ModuleRegistrationResult.Registered, registry.register(failingModule))
        assertEquals(ModuleRegistrationResult.Registered, registry.register(healthyModule))

        assertFalse(registry.start("failing"))
        assertEquals(ModuleLifecycleState.FAILED, registry.get("failing")?.state)
        assertNotNull(registry.get("failing")?.failureType)

        assertTrue(registry.start("healthy"))
        assertEquals(ModuleLifecycleState.RUNNING, registry.get("healthy")?.state)
    }

    private object StringCodec : ModulePayloadCodec<String> {
        override val payloadType = String::class

        override fun encode(value: String, output: OutputStream) {
            output.write(value.toByteArray(Charsets.UTF_8))
        }

        override fun decode(input: ByteArrayInputStream): String =
            input.readBytes().toString(Charsets.UTF_8)
    }

    private class CapabilityTestModule : FeatureModule {
        override val id = "capability-module"
        override val nameResId = 0
        override val iconResId = 0
        override val entryPoints = emptyList<ModuleEntryPoint>()
        override val outgoingMessageTypes = emptySet<kotlin.reflect.KClass<out ModuleMessage>>()
        override val incomingMessageTypes = emptySet<kotlin.reflect.KClass<out ModuleMessage>>()
        override val requirements = ModuleRequirements()

        override fun onStart(context: ModuleRuntimeContext) {
            context.capabilities.register(object : CapabilityProvider<String, String> {
                override val contract = object : CapabilityContract<String, String> {
                    override val contractId = "rain.test.module-owned"
                    override val contractVersion = 1
                    override val requestType: KClass<String> = String::class
                    override val responseType: KClass<String> = String::class
                    override val requestCodec = StringCodec
                    override val responseCodec = StringCodec
                    override val maxRequestPayloadBytes = 1024
                    override val maxResponsePayloadBytes = 1024
                    override val supportedOperations = setOf("execute")
                }
                override suspend fun invoke(callerModuleId: String, call: CapabilityCall<String>): String = call.payload
            })
        }
    }

    private class TestFeatureModule(
        override val id: String,
        private val startFailure: Exception? = null,
    ) : FeatureModule {
        override val nameResId: Int = 0
        override val iconResId: Int = 0
        override val entryPoints: List<ModuleEntryPoint> = emptyList()
        override val outgoingMessageTypes = emptySet<kotlin.reflect.KClass<out ModuleMessage>>()
        override val incomingMessageTypes = emptySet<kotlin.reflect.KClass<out ModuleMessage>>()
        override val requirements = ModuleRequirements()

        var registerCalls = 0
            private set
        var startCalls = 0
            private set

        override fun onRegister() {
            registerCalls += 1
        }

        override fun onStart() {
            startCalls += 1
            startFailure?.let { throw it }
        }
    }
}
