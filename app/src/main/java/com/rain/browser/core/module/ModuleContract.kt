package com.rain.browser.core.module

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.rain.browser.core.message.MessageDeliveryPolicy
import com.rain.browser.core.message.ModuleMessageEndpoint
import com.rain.browser.core.serialization.ModulePayloadCodec
import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.services.storage.database.ModuleDataStore
import com.rain.browser.services.storage.settings.ModuleSettingsStore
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
 * Immutable identity declared by a module for one message type.
 *
 * The declaration is the authority for the supported contract version; message instances
 * cannot negotiate or override it at publish time.
 */
data class ModuleMessageContract(
    val contractId: String,
    val contractVersion: Int,
)

/**
 * Marker for message types declared by modules. Each type supplies a conservative payload size
 * and its own delivery policy so Core can enforce bounded retention without knowing module types.
 */
interface ModuleMessage {
    /** Stable message contract identity; never derived from a feature/module name. */
    val contractId: String

    /** Positive contract version; incompatible changes require a new major contract version. */
    val contractVersion: Int

    val payloadSizeBytes: Int

    /**
     * The same delivery policy must be returned by every instance of a message type.
     */
    val deliveryPolicy: MessageDeliveryPolicy
}

/**
 * Core services exposed to a module while its own entry-point UI is rendered.
 *
 * The context identifies only the current module. It does not expose receiver identities.
 */
data class ModuleRuntimeContext(
    val capabilities: ModuleCapabilityEndpoint,
)

data class ModuleUiContext(
    val moduleId: String,
    val messageBus: ModuleMessageEndpoint,
    val dataStore: ModuleDataStore,
    val settingsStore: ModuleSettingsStore,
)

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

    /**
     * Canonical contract identity for every declared incoming/outgoing message type.
     * The default keeps message-free modules source-compatible.
     */
    val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract>
        get() = emptyMap()

    /**
     * Feature-owned codecs for every declared message type. Core only invokes the bounded
     * serialization mechanism and never interprets feature payload schemas.
     */
    val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>>
        get() = emptyMap()

    val requirements: ModuleRequirements

    /**
     * Renders this module's own UI for the selected entry point.
     * Core owns navigation and invokes this slot without knowing module-specific UI details.
     */
    @Composable
    fun Content(
        entryPoint: ModuleEntryPoint,
        context: ModuleUiContext,
    ) = Unit

    fun onRegister() = Unit

    fun onStart() = Unit

    /** Starts this module with a capability endpoint bound to its lifecycle. */
    fun onStart(context: ModuleRuntimeContext) {
        onStart()
    }

    fun onStop() = Unit
}
