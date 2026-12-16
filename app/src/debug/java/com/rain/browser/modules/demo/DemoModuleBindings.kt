package com.rain.browser.modules.demo

import com.rain.browser.core.module.FeatureModule
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * Demo modules are contributed only to the debug variant.
 */
@Module
@InstallIn(SingletonComponent::class)
object DemoModuleBindings {
    @Provides
    @IntoSet
    fun provideDemoModuleA(): FeatureModule = DemoModuleA()

    @Provides
    @IntoSet
    fun provideDemoModuleB(): FeatureModule = DemoModuleB()
}
