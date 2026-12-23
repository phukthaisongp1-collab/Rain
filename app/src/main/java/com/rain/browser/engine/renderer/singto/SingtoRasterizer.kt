package com.rain.browser.engine.renderer.singto

/** Backend contract shared by the deterministic reference rasterizer and production native path. */
fun interface SingtoRasterizer {
    fun rasterize(width: Int, height: Int, displayList: DisplayList): RasterFrame
}
