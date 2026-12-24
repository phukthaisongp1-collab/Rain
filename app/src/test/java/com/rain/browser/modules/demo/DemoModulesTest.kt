package com.rain.browser.modules.demo

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.rain.browser.core.message.MessagePublishResult
import com.rain.browser.core.message.ModuleMessageBus
import com.rain.browser.services.storage.database.ModuleDataStore
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.services.storage.settings.ModuleSettingsStore
import com.rain.browser.core.module.ModuleUiContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DemoModulesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun moduleAHasTwoEntryPointsAndModuleBDisplaysMessageSentBeforeItOpened() {
        val moduleA = DemoModuleA()
        val moduleB = DemoModuleB()
        assertEquals(2, moduleA.entryPoints.size)

        val registry = ModuleRegistry(setOf(moduleA, moduleB))
        assertEquals(true, registry.start(moduleA.id))
        assertEquals(true, registry.start(moduleB.id))

        val bus = ModuleMessageBus(registry)
        val senderEndpoint = bus.forModule(registry.requireCurrentEndpoint(moduleA.id))
        val receiverEndpoint = bus.forModule(registry.requireCurrentEndpoint(moduleB.id))
        val message = DemoMessage("queued before B opened")

        kotlinx.coroutines.runBlocking {
            assertEquals(MessagePublishResult.Published, senderEndpoint.publish(message))
        }

        composeRule.setContent {
            MaterialTheme {
                moduleB.Content(
                    entryPoint = moduleB.entryPoints.single(),
                    context = ModuleUiContext(
                        moduleId = moduleB.id,
                        messageBus = receiverEndpoint,
                        dataStore = TestModuleDataStore,
                        settingsStore = TestModuleSettingsStore,
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("demo-b-message")
            .assertTextEquals("Received: queued before B opened")
    }

    private object TestModuleDataStore : ModuleDataStore {
        override suspend fun get(key: String): String? = null
        override fun observe(key: String): Flow<String?> = emptyFlow()
        override suspend fun put(key: String, value: String) = Unit
        override suspend fun remove(key: String) = Unit
    }

    private object TestModuleSettingsStore : ModuleSettingsStore {
        override fun observeString(key: String): Flow<String?> = emptyFlow()
        override suspend fun getString(key: String): String? = null
        override suspend fun putString(key: String, value: String) = Unit
        override suspend fun getBoolean(key: String): Boolean? = null
        override suspend fun putBoolean(key: String, value: Boolean) = Unit
        override suspend fun getLong(key: String): Long? = null
        override suspend fun putLong(key: String, value: Long) = Unit
        override suspend fun remove(key: String) = Unit
    }
}
