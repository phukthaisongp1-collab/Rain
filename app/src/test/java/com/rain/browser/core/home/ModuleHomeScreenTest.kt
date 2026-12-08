package com.rain.browser.core.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.rain.browser.R
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRegistration
import com.rain.browser.core.module.ModuleRequirements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModuleHomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun menuUpdatesWhenRegistryReceivesAnotherModule() {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("module-a"))
        val registrations = mutableStateOf(registry.all())

        composeRule.setContent {
            MaterialTheme {
                ModuleHomeScreen(
                    registrations = registrations.value,
                    onOpenEntryPoint = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("module-card-module-a").assertExists()
        composeRule.onNodeWithTag("module-card-module-b").assertDoesNotExist()

        composeRule.runOnIdle {
            registry.register(TestFeatureModule("module-b"))
            registrations.value = registry.all()
        }

        composeRule.onNodeWithTag("module-card-module-b").assertExists()
    }

    @Test
    fun clickingEntryPointDispatchesTheRegisteredModuleAndEntryPoint() {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("module-a"))
        val registrations = registry.all()
        var openedDestination: Pair<String, String>? = null

        composeRule.setContent {
            MaterialTheme {
                ModuleHomeScreen(
                    registrations = registrations,
                    onOpenEntryPoint = { registration, entryPoint ->
                        openedDestination = registration.module.id to entryPoint.id
                    },
                )
            }
        }

        composeRule.onNodeWithTag("entry-point-module-a-home").performClick()
        composeRule.runOnIdle {
            assertEquals("module-a" to "home", openedDestination)
        }
    }

    @Test
    fun failedModuleRemainsVisibleButItsEntryPointIsDisabled() {
        val registry = ModuleRegistry(emptySet())
        registry.register(
            TestFeatureModule(
                id = "module-failed",
                startFailure = IllegalStateException("expected test failure"),
            ),
        )
        assertFalse(registry.start("module-failed"))
        val registrations: List<ModuleRegistration> = registry.all()

        composeRule.setContent {
            MaterialTheme {
                ModuleHomeScreen(
                    registrations = registrations,
                    onOpenEntryPoint = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("module-card-module-failed").assertExists()
        composeRule.onNodeWithTag("entry-point-module-failed-home").assertIsNotEnabled()
    }

    private class TestFeatureModule(
        override val id: String,
        private val startFailure: Exception? = null,
    ) : FeatureModule {
        override val nameResId: Int = R.string.app_name
        override val iconResId: Int = R.mipmap.ic_launcher
        override val entryPoints = listOf(
            ModuleEntryPoint(
                id = "home",
                labelResId = R.string.app_name,
                route = "module/$id/home",
                parameters = mapOf("source" to "test"),
            ),
        )
        override val outgoingMessageTypes = emptySet<kotlin.reflect.KClass<out ModuleMessage>>()
        override val incomingMessageTypes = emptySet<kotlin.reflect.KClass<out ModuleMessage>>()
        override val requirements = ModuleRequirements()

        override fun onStart() {
            startFailure?.let { throw it }
        }
    }
}
