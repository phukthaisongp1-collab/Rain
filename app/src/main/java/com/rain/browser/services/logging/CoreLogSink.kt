package com.rain.browser.services.logging

import android.util.Log
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

interface CoreLogSink {
    fun write(priority: Int, tag: String, event: String)
}

@Singleton
class AndroidCoreLogSink @Inject constructor() : CoreLogSink {
    override fun write(priority: Int, tag: String, event: String) {
        Log.println(priority, tag, event)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreLoggingBindings {
    @Binds
    @Singleton
    abstract fun bindCoreLogSink(sink: AndroidCoreLogSink): CoreLogSink
}
