package com.rain.browser.services.storage.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRequirements
import com.rain.browser.core.module.ModuleRuntimeContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.reflect.KClass

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModuleDataServiceTest {
    private lateinit var database: RainDatabase
    private lateinit var registry: ModuleRegistry
    private lateinit var service: ModuleDataService

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RainDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        registry = ModuleRegistry(emptySet())
        service = ModuleDataService(database, registry)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun recordsAreIsolatedByModuleId() = runBlocking {
        val browser = service.forModule(startModule("browser"))
        val downloads = service.forModule(startModule("downloads"))

        browser.put("theme", "dark")

        assertEquals("dark", browser.get("theme"))
        assertNull(downloads.get("theme"))
    }

    @Test
    fun removingRecordOnlyAffectsOwningModule() = runBlocking {
        val browser = service.forModule(startModule("browser-remove"))
        val downloads = service.forModule(startModule("downloads-remove"))
        browser.put("state", "active")
        downloads.put("state", "queued")

        browser.remove("state")

        assertNull(browser.get("state"))
        assertEquals("queued", downloads.get("state"))
    }

    @Test
    fun rejectsExistingAndNewDataAccessAfterOwningModuleStops() = runBlocking {
        val endpoint = startModule("stopped-module")
        val store = service.forModule(endpoint)
        assertTrue(registry.stop("stopped-module"))

        assertThrows(IllegalStateException::class.java) {
            service.forModule(endpoint)
        }
        assertThrows(IllegalStateException::class.java) {
            runBlocking { store.get("record") }
        }
        assertThrows(IllegalStateException::class.java) {
            runBlocking { store.observe("record").collect { } }
        }
        Unit
    }

    private fun startModule(moduleId: String): ModuleCapabilityEndpoint {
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
