package com.rain.browser.engine.renderer.singto

import com.rain.browser.BuildConfig

/**
 * Thin JNI boundary for the RAIN-owned SINGTO native renderer.
 *
 * Instances are created only in variants that package the native library. The release variant
 * deliberately excludes that library until a separate Owner approval is granted.
 */
class NativeSingtoRuntime private constructor() {
    external fun nativeRasterize(payload: ByteArray): ByteArray

    companion object {
        @Volatile
        private var libraryLoaded = false

        @Synchronized
        fun create(): NativeSingtoRuntime {
            check(BuildConfig.RAIN_SINGTO_NATIVE_ENABLED) {
                "SINGTO native runtime is disabled in this build"
            }
            if (!libraryLoaded) {
                try {
                    System.loadLibrary("singto_native")
                    libraryLoaded = true
                } catch (error: UnsatisfiedLinkError) {
                    throw IllegalStateException("SINGTO native runtime is unavailable in this build", error)
                }
            }
            return NativeSingtoRuntime()
        }
    }
}
