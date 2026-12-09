package com.rain.browser.modules.demo

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.rain.browser.core.message.MessagePublishResult
import com.rain.browser.core.message.ModuleMessageBus
import com.rain.browser.core.module.ModuleUiContext
import com.rain.browser.core.module.ModuleRegistry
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
        val bus = ModuleMessageBus(registry)
        val message = DemoMessage("queued before B opened")

        kotlinx.coroutines.runBlocking {
            assertEquals(
                MessagePublishResult.Published,
                bus.publish(moduleA.id, message),
            )
        }

        composeRule.setContent {
            MaterialTheme {
                moduleB.Content(
                    entryPoint = moduleB.entryPoints.single(),
                    context = ModuleUiContext(moduleB.id, bus),
                )
            }
        }

        composeRule.onNodeWithTag("demo-b-message")
            .assertTextEquals("Received: queued before B opened")
    }
}
