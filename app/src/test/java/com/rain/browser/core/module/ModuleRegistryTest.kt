package com.rain.browser.core.module

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
