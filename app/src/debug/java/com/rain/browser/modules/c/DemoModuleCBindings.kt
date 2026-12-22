package com.rain.browser.modules.c

import com.rain.browser.core.module.FeatureModule
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * Contributes the failing demonstration module only to debug builds.
 */
@Module
@InstallIn(SingletonComponent::class)
object DemoModuleCBindings {
    @Provides
    @IntoSet
    fun provideDemoModuleC(): FeatureModule = DemoModuleC()
}
