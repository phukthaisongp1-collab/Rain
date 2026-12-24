package com.rain.browser.engine.renderer.singto

import java.io.OutputStream

/**
 * RAIN-owned deterministic CPU rasterizer.
 *
 * The output byte order is premultiplied RGBA8888, sRGB channel space, tightly packed rows.
 * Alpha compositing uses integer arithmetic with round-to-nearest division by 255.
 */
class CpuSoftwareRasterizer : SingtoRasterizer {
    override fun rasterize(
        width: Int,
        height: Int,
        displayList: DisplayList
    ): RasterFrame {
        require(width in 1..MAX_DIMENSION) { "width must be between 1 and $MAX_DIMENSION" }
        require(height in 1..MAX_DIMENSION) { "height must be between 1 and $MAX_DIMENSION" }

        val strideBytes = Math.multiplyExact(width, BYTES_PER_PIXEL)
        val byteLength = Math.multiplyExact(strideBytes.toLong(), height.toLong())
        require(byteLength <= MAX_FRAME_BYTES) {
            "frame exceeds the $MAX_FRAME_BYTES byte limit"
        }

        val pixels = ByteArray(byteLength.toInt())
        val surfaceBounds = RasterRect(0, 0, width, height)
        var activeClip = surfaceBounds

        for (command in displayList.commands) {
            when (command) {
                is RasterCommand.SetClip -> {
                    activeClip = surfaceBounds.intersect(command.rect)
                }

                RasterCommand.ClearClip -> activeClip = surfaceBounds

                is RasterCommand.FillRect -> {
                    val drawBounds = command.rect.intersect(activeClip)
                    if (!drawBounds.isEmpty() && command.color.alpha > 0) {
                        fill(pixels, strideBytes, drawBounds, command.color)
                    }
                }
            }
        }

        return RasterFrame(
            width = width,
            height = height,
            strideBytes = strideBytes,
            pixelFormat = PIXEL_FORMAT_RGBA_8888_PREMULTIPLIED_SRGB,
            pixels = pixels
        )
    }

    private fun fill(
        target: ByteArray,
        strideBytes: Int,
        rect: RasterRect,
        color: RgbaColor
    ) {
        val sourceAlpha = color.alpha
        val inverseAlpha = 255 - sourceAlpha
        val sourceRed = multiplyAndRound(color.red, sourceAlpha)
        val sourceGreen = multiplyAndRound(color.green, sourceAlpha)
        val sourceBlue = multiplyAndRound(color.blue, sourceAlpha)

        for (y in rect.top until rect.bottom) {
            var offset = y * strideBytes + rect.left * BYTES_PER_PIXEL
            for (x in rect.left until rect.right) {
                if (sourceAlpha == 255) {
                    target[offset] = sourceRed.toByte()
                    target[offset + 1] = sourceGreen.toByte()
                    target[offset + 2] = sourceBlue.toByte()
                    target[offset + 3] = 0xff.toByte()
                } else {
                    val destinationRed = target[offset].toInt() and 0xff
                    val destinationGreen = target[offset + 1].toInt() and 0xff
                    val destinationBlue = target[offset + 2].toInt() and 0xff
                    val destinationAlpha = target[offset + 3].toInt() and 0xff

                    target[offset] = composite(sourceRed, destinationRed, inverseAlpha).toByte()
                    target[offset + 1] = composite(sourceGreen, destinationGreen, inverseAlpha).toByte()
                    target[offset + 2] = composite(sourceBlue, destinationBlue, inverseAlpha).toByte()
                    target[offset + 3] = composite(sourceAlpha, destinationAlpha, inverseAlpha).toByte()
                }
                offset += BYTES_PER_PIXEL
            }
        }
    }

    private fun multiplyAndRound(channel: Int, alpha: Int): Int =
        (channel * alpha + ROUNDING_BIAS) / CHANNEL_MAX

    private fun composite(source: Int, destination: Int, inverseSourceAlpha: Int): Int =
        (source * CHANNEL_MAX + destination * inverseSourceAlpha + ROUNDING_BIAS) / CHANNEL_MAX

    companion object {
        const val BYTES_PER_PIXEL = 4
        const val MAX_DIMENSION = 4096
        const val MAX_FRAME_BYTES = 32L * 1024L * 1024L
        const val PIXEL_FORMAT_RGBA_8888_PREMULTIPLIED_SRGB = 1

        private const val CHANNEL_MAX = 255
        private const val ROUNDING_BIAS = 127
    }
}

/** Immutable frame result; pixel access returns a defensive copy. */
class RasterFrame internal constructor(
    val width: Int,
    val height: Int,
    val strideBytes: Int,
    val pixelFormat: Int,
    pixels: ByteArray,
    copyPixelData: Boolean = true
) {
    private val pixelData = if (copyPixelData) pixels.copyOf() else pixels

    val byteLength: Long
        get() = pixelData.size.toLong()

    fun copyPixels(): ByteArray = pixelData.copyOf()

    /**
     * Composites a temporary Bitmap.getPixels() ARGB overlay before this frame is published.
     * This avoids allocating a second full-frame byte array for text composition.
     */
    internal fun compositeArgbOverlay(
        left: Int,
        top: Int,
        overlayWidth: Int,
        overlayHeight: Int,
        overlayPixels: IntArray,
    ) {
        require(left >= 0 && top >= 0) { "Overlay origin must not be negative" }
        require(overlayWidth > 0 && overlayHeight > 0) { "Overlay dimensions must be positive" }
        require(left.toLong() + overlayWidth <= width.toLong()) { "Overlay exceeds frame width" }
        require(top.toLong() + overlayHeight <= height.toLong()) { "Overlay exceeds frame height" }
        val requiredPixelCount = Math.multiplyExact(overlayWidth, overlayHeight)
        require(overlayPixels.size >= requiredPixelCount) {
            "Overlay pixel buffer is smaller than its dimensions"
        }

        var sourceIndex = 0
        for (y in top until top + overlayHeight) {
            var targetOffset = y * strideBytes + left * CpuSoftwareRasterizer.BYTES_PER_PIXEL
            repeat(overlayWidth) {
                val argb = overlayPixels[sourceIndex++]
                val sourceAlpha = (argb ushr 24) and CHANNEL_MAX
                if (sourceAlpha > 0) {
                    val inverseSourceAlpha = CHANNEL_MAX - sourceAlpha
                    val sourceRed = premultiply((argb ushr 16) and CHANNEL_MAX, sourceAlpha)
                    val sourceGreen = premultiply((argb ushr 8) and CHANNEL_MAX, sourceAlpha)
                    val sourceBlue = premultiply(argb and CHANNEL_MAX, sourceAlpha)
                    val destinationRed = pixelData[targetOffset].toInt() and CHANNEL_MAX
                    val destinationGreen = pixelData[targetOffset + 1].toInt() and CHANNEL_MAX
                    val destinationBlue = pixelData[targetOffset + 2].toInt() and CHANNEL_MAX
                    val destinationAlpha = pixelData[targetOffset + 3].toInt() and CHANNEL_MAX

                    pixelData[targetOffset] = composite(sourceRed, destinationRed, inverseSourceAlpha).toByte()
                    pixelData[targetOffset + 1] = composite(sourceGreen, destinationGreen, inverseSourceAlpha).toByte()
                    pixelData[targetOffset + 2] = composite(sourceBlue, destinationBlue, inverseSourceAlpha).toByte()
                    pixelData[targetOffset + 3] = composite(sourceAlpha, destinationAlpha, inverseSourceAlpha).toByte()
                }
                targetOffset += CpuSoftwareRasterizer.BYTES_PER_PIXEL
            }
        }
    }

    private fun premultiply(channel: Int, alpha: Int): Int =
        (channel * alpha + ROUNDING_BIAS) / CHANNEL_MAX

    private fun composite(source: Int, destination: Int, inverseSourceAlpha: Int): Int =
        (source * CHANNEL_MAX + destination * inverseSourceAlpha + ROUNDING_BIAS) / CHANNEL_MAX

    /** Writes immutable framebuffer bytes without allocating another full-frame copy. */
    fun writePixelsTo(output: OutputStream) {
        output.write(pixelData)
    }

    fun pixelAt(x: Int, y: Int): IntArray {
        require(x in 0 until width) { "x is outside the frame" }
        require(y in 0 until height) { "y is outside the frame" }
        val offset = y * strideBytes + x * CpuSoftwareRasterizer.BYTES_PER_PIXEL
        return intArrayOf(
            pixelData[offset].toInt() and 0xff,
            pixelData[offset + 1].toInt() and 0xff,
            pixelData[offset + 2].toInt() and 0xff,
            pixelData[offset + 3].toInt() and 0xff
        )
    }

    override fun equals(other: Any?): Boolean =
        other is RasterFrame &&
            width == other.width &&
            height == other.height &&
            strideBytes == other.strideBytes &&
            pixelFormat == other.pixelFormat &&
            pixelData.contentEquals(other.pixelData)

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + strideBytes
        result = 31 * result + pixelFormat
        result = 31 * result + pixelData.contentHashCode()
        return result
    }

    private companion object {
        const val CHANNEL_MAX = 255
        const val ROUNDING_BIAS = 127
    }
}