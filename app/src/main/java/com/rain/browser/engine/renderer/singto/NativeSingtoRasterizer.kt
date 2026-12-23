package com.rain.browser.engine.renderer.singto

import com.rain.browser.engine.renderer.RendererDisplayListCodec

/**
 * Production-profile SINGTO geometry rasterizer.
 *
 * The native backend accepts only the existing bounded display-list wire format and returns
 * tightly packed premultiplied RGBA8888 pixels. Android text shaping remains in B5PageRenderer.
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
