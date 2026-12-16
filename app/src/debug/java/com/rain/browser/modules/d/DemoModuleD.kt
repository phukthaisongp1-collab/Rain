package com.rain.browser.modules.d

import com.rain.browser.R
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRequirements
import kotlin.reflect.KClass

/**
 * Debug-only module used to verify that new modules can be added independently.
 */
internal class DemoModuleD : FeatureModule {
    override val id: String = "demo-d"
    override val nameResId: Int = R.string.demo_d_name
    override val iconResId: Int = R.drawable.core_module_test_icon
    override val entryPoints = listOf(
        ModuleEntryPoint(
            id = "overview",
            labelResId = R.string.demo_d_entry_overview,
            route = "demo-d/overview",
        ),
    )
    override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val requirements = ModuleRequirements()
}
