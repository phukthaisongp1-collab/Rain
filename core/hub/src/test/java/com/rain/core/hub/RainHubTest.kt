package com.rain.core.hub

import com.rain.core.contracts.ModuleContext
import com.rain.core.contracts.ModuleDescriptor
import com.rain.core.contracts.ModuleId
import com.rain.core.contracts.RainModule
import com.rain.core.contracts.serviceKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RainHubTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun startsModulesInDependencyOrderAndStopsInReverseOrder() {
        val calls = mutableListOf<String>()
        val provider = TestModule("provider", calls)
        val consumer = TestModule(
            id = "consumer",
            calls = calls,
            dependencies = setOf(ModuleId("provider"))
        )
        val hub = RainHub(context)

        hub.register(consumer)
        hub.register(provider)
        hub.start()

        assertEquals(
            listOf("provider:create", "consumer:create", "provider:start", "consumer:start"),
            calls
        )

        hub.stop()

        assertEquals(
            listOf(
                "provider:create",
                "consumer:create",
                "provider:start",
                "consumer:start",
                "consumer:stop",
                "provider:stop"
            ),
            calls
        )
        assertEquals(RainHub.State.STOPPED, hub.state)
    }

    @Test
    fun serviceIsAvailableOnlyToOwnerAndAllowedConsumers() {
        val key = serviceKey<String>("shared.test")
        var resolved: String? = null
        val provider = object : RainModule {
            override val descriptor = ModuleDescriptor(ModuleId("provider"), "1.0.0")

            override fun onCreate(context: ModuleContext) {
                context.serviceRegistrar.register(
                    key = key,
                    service = "ready",
                    allowedConsumers = setOf(ModuleId("consumer"))
                )
            }

            override fun onStart() = Unit
            override fun onStop() = Unit
        }
        val consumer = object : RainModule {
            override val descriptor = ModuleDescriptor(
                ModuleId("consumer"),
                "1.0.0",
                setOf(ModuleId("provider"))
            )

            override fun onCreate(context: ModuleContext) {
                resolved = context.services.require(key)
            }

            override fun onStart() = Unit
            override fun onStop() = Unit
        }
        val hub = RainHub(context)
        hub.register(provider)
        hub.register(consumer)
        hub.start()

        assertEquals("ready", resolved)
        hub.stop()
    }

    @Test
    fun deniesServiceAccessWhenConsumerIsNotGranted() {
        val key = serviceKey<String>("private.test")
        val provider = object : RainModule {
            override val descriptor = ModuleDescriptor(ModuleId("provider"), "1.0.0")

            override fun onCreate(context: ModuleContext) {
                context.serviceRegistrar.register(key, "private")
            }

            override fun onStart() = Unit
            override fun onStop() = Unit
        }
        val unauthorized = object : RainModule {
            override val descriptor = ModuleDescriptor(ModuleId("unauthorized"), "1.0.0")

            override fun onCreate(context: ModuleContext) {
                context.services.get(key)
            }

            override fun onStart() = Unit
            override fun onStop() = Unit
        }
        val hub = RainHub(context)
        hub.register(provider)
        hub.register(unauthorized)

        assertThrows(IllegalStateException::class.java) {
            hub.start()
        }
        assertEquals(RainHub.State.STOPPED, hub.state)
    }

    @Test
    fun rejectsMissingDependenciesBeforeStartingAnyModule() {
        val calls = mutableListOf<String>()
        val module = TestModule(
            id = "consumer",
            calls = calls,
            dependencies = setOf(ModuleId("missing"))
        )
        val hub = RainHub(context)
        hub.register(module)

        assertThrows(IllegalArgumentException::class.java) {
            hub.start()
        }
        assertEquals(emptyList<String>(), calls)
        assertEquals(RainHub.State.STOPPED, hub.state)
    }

    @Test
    fun rejectsDependencyCycles() {
        val hub = RainHub(context)
        hub.register(
            TestModule("alpha", mutableListOf(), setOf(ModuleId("beta")))
        )
        hub.register(
            TestModule("beta", mutableListOf(), setOf(ModuleId("alpha")))
        )

        assertThrows(IllegalStateException::class.java) {
            hub.start()
        }
        assertEquals(RainHub.State.STOPPED, hub.state)
    }

    @Test
    fun rollsBackInitializedModulesWhenStartupFails() {
        val calls = mutableListOf<String>()
        val first = TestModule("first", calls)
        val failing = object : RainModule {
            override val descriptor = ModuleDescriptor(
                ModuleId("failing"),
                "1.0.0",
                setOf(ModuleId("first"))
            )

            override fun onCreate(context: ModuleContext) {
                calls += "failing:create"
            }

            override fun onStart() {
                calls += "failing:start"
                error("startup failure")
            }

            override fun onStop() {
                calls += "failing:stop"
            }
        }
        val hub = RainHub(context)
        hub.register(first)
        hub.register(failing)

        assertThrows(IllegalStateException::class.java) {
            hub.start()
        }

        assertEquals(
            listOf(
                "first:create",
                "failing:create",
                "first:start",
                "failing:start",
                "failing:stop",
                "first:stop"
            ),
            calls
        )
        assertEquals(RainHub.State.STOPPED, hub.state)
    }

    private class TestModule(
        id: String,
        private val calls: MutableList<String>,
        dependencies: Set<ModuleId> = emptySet()
    ) : RainModule {
        override val descriptor = ModuleDescriptor(
            id = ModuleId(id),
            version = "1.0.0",
            dependencies = dependencies
        )

        override fun onCreate(context: ModuleContext) {
            calls += descriptor.id.value + ":create"
        }

        override fun onStart() {
            calls += descriptor.id.value + ":start"
        }

        override fun onStop() {
            calls += descriptor.id.value + ":stop"
        }
    }
}
