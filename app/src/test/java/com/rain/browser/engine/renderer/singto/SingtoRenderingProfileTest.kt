package com.rain.browser.engine.renderer.singto

import com.rain.browser.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SingtoRenderingProfileTest {
    @Test
    fun productionProfileDeclaresVersionedSupportedAndUnsupportedOperations() {
        assertEquals("rain.singto.cpu-v1", SingtoRenderingProfile.ID)
        assertEquals(1, SingtoRenderingProfile.VERSION)
        assertEquals("C++17 CPU", SingtoRenderingProfile.GEOMETRY_BACKEND)
        assertEquals("Android Canvas/Paint", SingtoRenderingProfile.TEXT_BACKEND)
        assertEquals("RGBA8888_PREMULTIPLIED_SRGB", SingtoRenderingProfile.PIXEL_FORMAT)
        assertEquals("sRGB", SingtoRenderingProfile.COLOR_SPACE)
        assertEquals("source-over", SingtoRenderingProfile.COMPOSITING)

        assertEquals(
            setOf(
                "solid-rectangle",
                "rectangular-clipping",
                "source-over-alpha-compositing"
            ),
            SingtoRenderingProfile.supportedGeometryOperations
        )
        assertTrue(SingtoRenderingProfile.unsupportedOperations.contains("gpu-acceleration"))
        assertTrue(SingtoRenderingProfile.unsupportedOperations.contains("image-resources"))
        assertEquals(256, SingtoRenderingProfile.MAX_DISPLAY_LIST_COMMANDS)
        assertEquals(64 * 1024, SingtoRenderingProfile.MAX_DISPLAY_LIST_PAYLOAD_BYTES)
        assertEquals(4096, SingtoRenderingProfile.MAX_FRAME_DIMENSION)
        assertEquals(32L * 1024L * 1024L, SingtoRenderingProfile.MAX_FRAME_BYTES)
    }

    @Test
    fun rasterizerFactoryOnlySelectsNativeBackendForEnabledVariants() {
        val rasterizer = SingtoRasterizerFactory.create()

        if (BuildConfig.RAIN_SINGTO_NATIVE_ENABLED) {
            assertTrue(rasterizer is NativeSingtoRasterizer)
            assertFalse(rasterizer is CpuSoftwareRasterizer)
        } else {
            assertTrue(rasterizer is CpuSoftwareRasterizer)
            assertFalse(rasterizer is NativeSingtoRasterizer)
        }
    }
}
