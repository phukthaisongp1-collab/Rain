package com.rain.browser.modules.c

import com.rain.browser.R
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRequirements
import kotlin.reflect.KClass

/**
 * Debug-only module used to verify startup failure isolation.
 */
internal class DemoModuleC : FeatureModule {
    override val id: String = "demo-c"
    override val nameResId: Int = R.string.demo_c_name
    override val iconResId: Int = R.drawable.core_module_test_icon
    override val entryPoints = listOf(
        ModuleEntryPoint(
            id = "start-failure",
            labelResId = R.string.demo_c_entry_start,
            route = "demo-c/start-failure",
        ),
    )
    override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val requirements = ModuleRequirements()

    override fun onStart() {
        throw IllegalStateException("Intentional demo failure from module C")
    }
}
