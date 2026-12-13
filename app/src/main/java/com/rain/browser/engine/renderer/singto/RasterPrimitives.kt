package com.rain.browser.engine.renderer.singto

/**
 * Pixel colors use sRGB channel values with straight (un-premultiplied) alpha at the API boundary.
 * Raster output is stored as premultiplied RGBA8888 in sRGB channel space.
 */
data class RgbaColor(
    val red: Int,
    val green: Int,
    val blue: Int,
    val alpha: Int = 255
) {
    init {
        require(red in CHANNEL_RANGE)
        require(green in CHANNEL_RANGE)
        require(blue in CHANNEL_RANGE)
        require(alpha in CHANNEL_RANGE)
    }

    companion object {
        private val CHANNEL_RANGE = 0..255
        val TRANSPARENT = RgbaColor(0, 0, 0, 0)
    }
}

/** Integer rectangle with exclusive right and bottom edges. */
data class RasterRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    init {
        require(right >= left) { "right must be greater than or equal to left" }
        require(bottom >= top) { "bottom must be greater than or equal to top" }
    }

    internal fun intersect(other: RasterRect): RasterRect = RasterRect(
        left = maxOf(left, other.left),
        top = maxOf(top, other.top),
        right = minOf(right, other.right).coerceAtLeast(maxOf(left, other.left)),
        bottom = minOf(bottom, other.bottom).coerceAtLeast(maxOf(top, other.top))
    )

    internal fun isEmpty(): Boolean = left >= right || top >= bottom
}
