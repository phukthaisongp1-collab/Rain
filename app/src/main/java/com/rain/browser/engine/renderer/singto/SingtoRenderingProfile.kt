package com.rain.browser.engine.renderer.singto

import com.rain.browser.BuildConfig
import com.rain.browser.engine.renderer.RendererFrameEnvelope
import com.rain.browser.engine.renderer.RendererProtocol

/**
 * Versioned contract for the first production SINGTO rendering profile.
 *
 * Geometry is rasterized by RAIN's C++17 CPU backend. Text shaping and glyph painting stay on
 * Android Canvas/Paint. The profile deliberately excludes image resources, gradients, shadows,
 * arbitrary paths, and GPU acceleration until separately implemented and validated.
 */
object SingtoRenderingProfile {
    const val ID = "rain.singto.cpu-v1"
    const val VERSION = 1

    const val GEOMETRY_BACKEND = "C++17 CPU"
    const val TEXT_BACKEND = "Android Canvas/Paint"
    const val PIXEL_FORMAT = "RGBA8888_PREMULTIPLIED_SRGB"
    const val COLOR_SPACE = "sRGB"
    const val COMPOSITING = "source-over"

    const val MAX_FRAME_DIMENSION = RendererFrameEnvelope.MAX_FRAME_DIMENSION
    const val MAX_FRAME_BYTES = RendererFrameEnvelope.MAX_FRAME_BYTES
    const val MAX_DISPLAY_LIST_COMMANDS = DisplayList.MAX_COMMANDS
    const val MAX_DISPLAY_LIST_PAYLOAD_BYTES = RendererProtocol.MAX_PAYLOAD_BYTES

    val supportedGeometryOperations: Set<String> = setOf(
        "solid-rectangle",
        "rectangular-clipping",
        "source-over-alpha-compositing"
    )

    val unsupportedOperations: Set<String> = setOf(
        "image-resources",
        "gradients",
        "shadows",
        "arbitrary-paths",
        "gpu-acceleration"
    )
}

/**
 * Selects the native profile only in build variants that package its JNI library.
 * Release remains on the bounded B5 reference backend until native release packaging is separately
 * approved; this factory does not enable or package native binaries by itself.
 */
internal object SingtoRasterizerFactory {
    fun create(): SingtoRasterizer =
        if (BuildConfig.RAIN_SINGTO_NATIVE_ENABLED) {
            NativeSingtoRasterizer()
        } else {
            CpuSoftwareRasterizer()
        }
}
