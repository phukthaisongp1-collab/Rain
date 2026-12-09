package com.rain.browser.modules.d

import com.rain.browser.core.module.FeatureModule
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * Contributes Demo Module D without changing Core registration code.
 */
@Module
@InstallIn(SingletonComponent::class)
object DemoModuleDBindings {
    @Provides
    @IntoSet
    fun provideDemoModuleD(): FeatureModule = DemoModuleD()
}
