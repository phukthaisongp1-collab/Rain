package com.rain.browser.engine.renderer.singto

/**
 * Thin JNI boundary for the RAIN-owned SINGTO native renderer.
 *
 * Instances are created only in variants that package the native library. The release variant
 * deliberately excludes that library until a separate release authorization is granted.
 */
class NativeSingtoRuntime private constructor() {
    external fun nativeRasterize(payload: ByteArray): ByteArray

    companion object {
        @Volatile
        private var libraryLoaded = false

        @Synchronized
        fun create(): NativeSingtoRuntime {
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
