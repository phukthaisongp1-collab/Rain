package com.rain.browser.engine.renderer.singto

import com.rain.browser.engine.renderer.RendererDisplayListCodec

/**
 * RAIN-owned native SINGTO geometry rasterizer for the approved C++17 CPU backend.
 *
 * This path is exercised by Debug/N6 instrumentation. Release packaging remains disabled until
 * a separate Owner approval. The bounded display-list wire format and Android text shaping
 * boundary remain unchanged.
 */
class NativeSingtoRasterizer internal constructor(
    private val runtime: NativeSingtoRuntime = NativeSingtoRuntime.create()
) : SingtoRasterizer {
    override fun rasterize(
        width: Int,
        height: Int,
        displayList: DisplayList
    ): RasterFrame {
        val payload = RendererDisplayListCodec.encode(width, height, displayList)
        val pixels = runtime.nativeRasterize(payload)
        val expectedLength = Math.multiplyExact(
            Math.multiplyExact(width.toLong(), height.toLong()),
            CpuSoftwareRasterizer.BYTES_PER_PIXEL.toLong()
        )
        check(pixels.size.toLong() == expectedLength) {
            "SINGTO native backend returned an invalid frame length"
        }
        return RasterFrame(
            width = width,
            height = height,
            strideBytes = Math.multiplyExact(width, CpuSoftwareRasterizer.BYTES_PER_PIXEL),
            pixelFormat = CpuSoftwareRasterizer.PIXEL_FORMAT_RGBA_8888_PREMULTIPLIED_SRGB,
            pixels = pixels,
            copyPixelData = false
        )
    }
}
