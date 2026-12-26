package com.rain.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.rain.browser.core.home.ModuleDestination
import com.rain.browser.core.home.ModuleEntryPointHost
import com.rain.browser.core.home.ModuleEntryPointScreen
import com.rain.browser.core.home.ModuleHomeScreen
import com.rain.browser.modules.browser.BrowserFeatureModule
import com.rain.browser.core.message.ModuleMessageBus
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleLifecycleState
import com.rain.browser.services.storage.database.ModuleDataService
import com.rain.browser.services.storage.settings.ModuleSettingsService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Compose launch target retained for UpdateGateActivity compatibility.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var moduleRegistry: ModuleRegistry

    @Inject
    lateinit var moduleMessageBus: ModuleMessageBus

    @Inject
    lateinit var moduleDataService: ModuleDataService

    @Inject
    lateinit var moduleSettingsService: ModuleSettingsService

    override fun onDestroy() {
        if (isFinishing) {
            val browser = moduleRegistry.get(BrowserFeatureModule.MODULE_ID)
            if (browser?.state == ModuleLifecycleState.RUNNING) {
                moduleRegistry.stop(browser.moduleId)
            }
        }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val browserRegistration = moduleRegistry.get(BrowserFeatureModule.MODULE_ID)
        val initialDestination = browserRegistration
            ?.takeIf { it.module.entryPoints.isNotEmpty() && moduleRegistry.start(it.moduleId) }
            ?.let { ModuleDestination(it.moduleId, it.module.entryPoints.first()) }

        setContent {
            MaterialTheme(colorScheme = RainColorScheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var registrations by remember { mutableStateOf(moduleRegistry.all()) }
                    var destination by remember { mutableStateOf(initialDestination) }

                    val selectedDestination = destination
                    if (selectedDestination == null) {
                        ModuleHomeScreen(
                            registrations = registrations,
                            onOpenEntryPoint = { registration, entryPoint ->
                                if (moduleRegistry.start(registration.moduleId)) {
                                    registrations = moduleRegistry.all()
                                    destination = ModuleDestination(
                                        moduleId = registration.moduleId,
                                        entryPoint = entryPoint,
                                    )
                                } else {
                                    registrations = moduleRegistry.all()
                                }
                            },
                        )
                    } else {
                        val registration = moduleRegistry.get(selectedDestination.moduleId)
                        if (registration == null) {
                            ModuleEntryPointScreen(
                                destination = selectedDestination,
                                onBack = {
                                    moduleRegistry.stop(selectedDestination.moduleId)
                                    registrations = moduleRegistry.all()
                                    destination = null
                                },
                            )
                        } else {
                            ModuleEntryPointHost(
                                registration = registration,
                                entryPoint = selectedDestination.entryPoint,
                                messageBus = moduleMessageBus,
                                moduleRegistry = moduleRegistry,
                                moduleDataService = moduleDataService,
                                moduleSettingsService = moduleSettingsService,
                                onBack = {
                                    moduleRegistry.stop(selectedDestination.moduleId)
                                    registrations = moduleRegistry.all()
                                    destination = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val RainColorScheme = darkColorScheme(
    primary = Color(0xFF49F2FF),
    onPrimary = Color(0xFF00151A),
    secondary = Color(0xFFFF4FD8),
    onSecondary = Color(0xFF250018),
    background = Color(0xFF070B20),
    onBackground = Color(0xFFECF7FF),
    surface = Color(0xFF101A36),
    onSurface = Color(0xFFECF7FF),
    error = Color(0xFFFF6B8A),
    onError = Color(0xFF26000B),
)
