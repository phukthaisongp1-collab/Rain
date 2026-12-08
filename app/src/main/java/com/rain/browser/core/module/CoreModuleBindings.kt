package com.rain.browser.core.module

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

/**
 * Declares the empty-by-default multibinding set. Feature modules contribute with @IntoSet.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class CoreModuleBindings {
    @Multibinds
    abstract fun featureModules(): Set<FeatureModule>
}
