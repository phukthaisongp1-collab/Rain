package com.rain.browser.core.module

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import kotlin.reflect.KClass

/**
 * Declares the resource-backed identity and entry points exposed by a feature module.
 */
data class ModuleEntryPoint(
    val id: String,
    @StringRes val labelResId: Int,
    val route: String,
    val parameters: Map<String, String> = emptyMap(),
)

/**
 * Names permissions and shared services without coupling a module to their implementations.
 */
data class ModuleRequirements(
    val permissions: Set<String> = emptySet(),
    val services: Set<String> = emptySet(),
)

/**
 * Marker for message types declared by modules. Payload and transport are defined by Core.
 */
interface ModuleMessage

/**
 * Contract implemented by each independently registered RAIN feature module.
 */
interface FeatureModule {
    val id: String

    @get:StringRes
    val nameResId: Int

    @get:DrawableRes
    val iconResId: Int

    val entryPoints: List<ModuleEntryPoint>
    val outgoingMessageTypes: Set<KClass<out ModuleMessage>>
    val incomingMessageTypes: Set<KClass<out ModuleMessage>>
    val requirements: ModuleRequirements

    fun onRegister() = Unit

    fun onStart() = Unit

    fun onStop() = Unit
}
