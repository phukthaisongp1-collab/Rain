package com.rain.core.contracts

import android.content.Context

data class ModuleContext(
    val applicationContext: Context,
    val moduleId: ModuleId,
    val services: ServiceResolver,
    val serviceRegistrar: ServiceRegistrar,
    val events: RainEventBus
)
