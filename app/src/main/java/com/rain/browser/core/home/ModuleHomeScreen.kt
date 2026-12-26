package com.rain.browser.core.home

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.rain.browser.R
import com.rain.browser.core.message.ModuleMessageBus
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleLifecycleState
import com.rain.browser.core.module.ModuleRegistration
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleUiContext
import com.rain.browser.services.storage.database.ModuleDataService
import com.rain.browser.services.storage.settings.ModuleSettingsService

@Composable
fun ModuleHomeScreen(
    registrations: List<ModuleRegistration>,
    onOpenEntryPoint: (ModuleRegistration, ModuleEntryPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
        )

        if (registrations.isEmpty()) {
            Text(
                text = stringResource(R.string.module_home_empty),
                modifier = Modifier.testTag("module-home-empty"),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(registrations, key = { it.moduleId }) { registration ->
                    ModuleCard(
                        registration = registration,
                        onOpenEntryPoint = onOpenEntryPoint,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(
    registration: ModuleRegistration,
    onOpenEntryPoint: (ModuleRegistration, ModuleEntryPoint) -> Unit,
) {
    val module = registration.module
    val canOpen = registration.isEnabled &&
        registration.state != ModuleLifecycleState.STOPPING &&
        registration.state != ModuleLifecycleState.DISABLED &&
        registration.state != ModuleLifecycleState.FAILED

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("module-card-${registration.moduleId}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(module.iconResId),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                )
                Column {
                    Text(
                        text = stringResource(module.nameResId),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(statusLabel(registration.state)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (module.entryPoints.isEmpty()) {
                Text(text = stringResource(R.string.module_no_entry_points))
            } else {
                module.entryPoints.forEach { entryPoint ->
                    Button(
                        onClick = { onOpenEntryPoint(registration, entryPoint) },
                        enabled = canOpen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("entry-point-${registration.moduleId}-${entryPoint.id}"),
                    ) {
                        Text(text = stringResource(entryPoint.labelResId))
                    }
                }
            }
        }
    }
}

@StringRes
private fun statusLabel(state: ModuleLifecycleState): Int = when (state) {
    ModuleLifecycleState.REGISTERED -> R.string.module_status_available
    ModuleLifecycleState.RUNNING -> R.string.module_status_running
    ModuleLifecycleState.STOPPING -> R.string.module_status_stopping
    ModuleLifecycleState.DISABLED -> R.string.module_status_disabled
    ModuleLifecycleState.FAILED -> R.string.module_status_failed
}

data class ModuleDestination(
    val moduleId: String,
    val entryPoint: ModuleEntryPoint,
)

@Composable
fun ModuleEntryPointHost(
    registration: ModuleRegistration,
    entryPoint: ModuleEntryPoint,
    messageBus: ModuleMessageBus,
    moduleRegistry: ModuleRegistry,
    moduleDataService: ModuleDataService,
    moduleSettingsService: ModuleSettingsService,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            val endpoint = moduleRegistry.requireCurrentEndpoint(registration.moduleId)
            registration.module.Content(
                entryPoint = entryPoint,
                context = ModuleUiContext(
                    moduleId = registration.moduleId,
                    messageBus = messageBus.forModule(endpoint),
                    dataStore = moduleDataService.forModule(endpoint),
                    settingsStore = moduleSettingsService.forModule(endpoint),
                ),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.testTag("module-navigation-back"),
        ) {
            Text(text = stringResource(R.string.module_navigation_back))
        }
    }
}

@Composable
fun ModuleEntryPointScreen(
    destination: ModuleDestination,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.module_entry_point_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(text = destination.moduleId)
        Text(text = destination.entryPoint.route)
        destination.entryPoint.parameters.forEach { (key, value) ->
            Text(text = "$key: $value")
        }
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onBack) {
            Text(text = stringResource(R.string.module_navigation_back))
        }
    }
}
