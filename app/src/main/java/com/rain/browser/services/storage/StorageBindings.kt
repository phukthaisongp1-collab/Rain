package com.rain.browser.services.storage

import android.content.Context
import androidx.room.Room
import com.rain.browser.services.storage.database.MIGRATION_1_2
import com.rain.browser.services.storage.database.RainDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object StorageBindings {
    @Provides
    @Singleton
    fun provideRainDatabase(
        @ApplicationContext context: Context,
    ): RainDatabase = Room.databaseBuilder(
        context,
        RainDatabase::class.java,
        "rain-core.db",
    )
        .addMigrations(MIGRATION_1_2)
        .build()
}
