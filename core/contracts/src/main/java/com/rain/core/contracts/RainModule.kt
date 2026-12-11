package com.rain.core.contracts

interface RainModule {
    val descriptor: ModuleDescriptor

    /** Called for every module before any module receives onStart(). */
    fun onCreate(context: ModuleContext)

    fun onStart()

    fun onStop()
}
