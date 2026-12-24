package com.rain.browser.services.storage.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRequirements
import com.rain.browser.core.module.ModuleRuntimeContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import kotlinx.coroutines.flow.collect
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.reflect.KClass

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModuleSettingsServiceTest {
    @Test
    fun preferencesAreStoredInSeparateModuleFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val registry = ModuleRegistry(emptySet())
        val service = ModuleSettingsService(context, registry)
        val browser = service.forModule(startModule(registry, "browser-settings-test"))
        val downloads = service.forModule(startModule(registry, "downloads-settings-test"))

        kotlinx.coroutines.runBlocking {
            browser.putString("homepage", "rain://home")
            browser.putBoolean("privateMode", true)
            downloads.putString("homepage", "https://example.com")

            assertEquals("rain://home", browser.getString("homepage"))
            assertEquals(true, browser.getBoolean("privateMode"))
            assertNull(downloads.getBoolean("privateMode"))
            assertEquals("https://example.com", downloads.getString("homepage"))
        }
    }

    @Test
    fun removingSettingDoesNotChangeAnotherModule() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val registry = ModuleRegistry(emptySet())
        val service = ModuleSettingsService(context, registry)
        val browser = service.forModule(startModule(registry, "browser-remove-test"))
        val downloads = service.forModule(startModule(registry, "downloads-remove-test"))

        kotlinx.coroutines.runBlocking {
            browser.putLong("lastVisit", 123L)
            downloads.putLong("lastVisit", 456L)
            browser.remove("lastVisit")

            assertNull(browser.getLong("lastVisit"))
            assertEquals(456L, downloads.getLong("lastVisit"))
        }
    }

    @Test
    fun rejectsExistingAndNewSettingsAccessAfterOwningModuleStops() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val registry = ModuleRegistry(emptySet())
        val service = ModuleSettingsService(context, registry)
        val endpoint = startModule(registry, "stopped-settings-module")
        val store = service.forModule(endpoint)
        assertTrue(registry.stop("stopped-settings-module"))

        assertThrows(IllegalStateException::class.java) {
            service.forModule(endpoint)
        }
        kotlinx.coroutines.runBlocking {
            assertThrows(IllegalStateException::class.java) {
                kotlinx.coroutines.runBlocking { store.getString("homepage") }
            }
            assertThrows(IllegalStateException::class.java) {
                kotlinx.coroutines.runBlocking { store.observeString("homepage").collect { } }
            }
        }
    }

    private fun startModule(
        registry: ModuleRegistry,
        moduleId: String,
    ): ModuleCapabilityEndpoint {
        val module = EndpointCapturingModule(moduleId)
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.Registered,
            registry.register(module),
        )
        assertTrue(registry.start(moduleId))
        return requireNotNull(module.endpoint)
    }

    private class EndpointCapturingModule(
        override val id: String,
    ) : FeatureModule {
        var endpoint: ModuleCapabilityEndpoint? = null
            private set

        override val nameResId = 0
        override val iconResId = 0
        override val entryPoints = emptyList<ModuleEntryPoint>()
        override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
        override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
        override val requirements = ModuleRequirements()

        override fun onStart(context: ModuleRuntimeContext) {
            endpoint = context.capabilities
        }
    }
}
