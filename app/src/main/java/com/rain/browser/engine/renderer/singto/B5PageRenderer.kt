package com.rain.browser.engine.renderer.singto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Produces a complete CPU frame from B5 layout output.
 *
 * Box backgrounds and borders use RAIN's deterministic software rasterizer. Text is shaped and
 * painted by Android's system text stack, including platform font fallback for Thai and Unicode.
 * Text is rendered to a transparent overlay and composited only over the text bounds, avoiding
 * full-frame ARGB conversion and duplicate full-frame IntArray allocations.
 */
class B5PageRenderer(
    private val rasterizer: SingtoRasterizer = CpuSoftwareRasterizer()
) {
    fun render(layout: B5LayoutResult): RasterFrame {
        val width = layout.viewport.width
        val height = layout.viewport.height
        val baseFrame = rasterizer.rasterize(width, height, layout.toDisplayList())
        if (layout.textLines.isEmpty()) return baseFrame

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.TRANSPARENT)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                style = Paint.Style.FILL
                textAlign = Paint.Align.LEFT
            }
            var textRegion: Rect? = null
            val scale = layout.viewport.deviceScaleFactor
            val scrollX = layout.viewport.scrollX
            val scrollY = layout.viewport.scrollY

            layout.textLines.forEach { line ->
                paint.color = Color.argb(
                    line.color.alpha,
                    line.color.red,
                    line.color.green,
                    line.color.blue
                )
                paint.textSize = line.textSizePx * scale
                val typefaceStyle = if (line.bold) Typeface.BOLD else Typeface.NORMAL
                val family = line.typefaceName.substringBefore(',').trim().trim('"', '\'')
                paint.typeface = if (family.isBlank() || family.equals("sans-serif", true)) {
                    Typeface.create(Typeface.DEFAULT, typefaceStyle)
                } else {
                    Typeface.create(family, typefaceStyle)
                }

                val originX = (line.left - scrollX) * scale
                val baseline = (line.baseline - scrollY) * scale
                val saveCount = canvas.save()
                line.clipRect?.let { clip ->
                    canvas.clipRect(
                        (clip.left - scrollX) * scale,
                        (clip.top - scrollY) * scale,
                        (clip.right - scrollX) * scale,
                        (clip.bottom - scrollY) * scale
                    )
                }
                canvas.drawText(line.text, originX, baseline, paint)
                canvas.restoreToCount(saveCount)

                val glyphBounds = Rect()
                paint.getTextBounds(line.text, 0, line.text.length, glyphBounds)
                if (glyphBounds.isEmpty) return@forEach

                val bounds = Rect(
                    floor((originX + glyphBounds.left).toDouble()).toInt() - ANTIALIAS_MARGIN_PX,
                    floor((baseline + glyphBounds.top).toDouble()).toInt() - ANTIALIAS_MARGIN_PX,
                    ceil((originX + glyphBounds.right).toDouble()).toInt() + ANTIALIAS_MARGIN_PX,
                    ceil((baseline + glyphBounds.bottom).toDouble()).toInt() + ANTIALIAS_MARGIN_PX
                )
                if (!bounds.intersect(0, 0, width, height)) return@forEach

                line.clipRect?.let { clip ->
                    val clipBounds = Rect(
                        floor(((clip.left - scrollX) * scale).toDouble()).toInt(),
                        floor(((clip.top - scrollY) * scale).toDouble()).toInt(),
                        ceil(((clip.right - scrollX) * scale).toDouble()).toInt(),
                        ceil(((clip.bottom - scrollY) * scale).toDouble()).toInt()
                    )
                    if (!bounds.intersect(clipBounds)) return@forEach
                }

                val currentRegion = textRegion
                if (currentRegion == null) {
                    textRegion = Rect(bounds)
                } else {
                    currentRegion.union(bounds)
                }
            }

            val region = textRegion
            if (region == null || region.isEmpty) return baseFrame

            val overlayPixels = IntArray(region.width() * region.height())
            bitmap.getPixels(
                overlayPixels,
                0,
                region.width(),
                region.left,
                region.top,
                region.width(),
                region.height()
            )

            val outputPixels = baseFrame.copyPixels()
            compositeOverlay(
                target = outputPixels,
                strideBytes = baseFrame.strideBytes,
                region = region,
                overlayPixels = overlayPixels
            )
            return RasterFrame(
                width = width,
                height = height,
                strideBytes = baseFrame.strideBytes,
                pixelFormat = baseFrame.pixelFormat,
                pixels = outputPixels,
                copyPixelData = false
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun compositeOverlay(
        target: ByteArray,
        strideBytes: Int,
        region: Rect,
        overlayPixels: IntArray
    ) {
        var sourceIndex = 0
        for (y in region.top until region.bottom) {
            var targetOffset = y * strideBytes + region.left * CpuSoftwareRasterizer.BYTES_PER_PIXEL
            for (x in region.left until region.right) {
                val argb = overlayPixels[sourceIndex++]
                val sourceAlpha = Color.alpha(argb)
                if (sourceAlpha > 0) {
                    val inverseSourceAlpha = CHANNEL_MAX - sourceAlpha
                    val sourceRed = premultiply(Color.red(argb), sourceAlpha)
                    val sourceGreen = premultiply(Color.green(argb), sourceAlpha)
                    val sourceBlue = premultiply(Color.blue(argb), sourceAlpha)
                    val destinationRed = target[targetOffset].toInt() and CHANNEL_MAX
                    val destinationGreen = target[targetOffset + 1].toInt() and CHANNEL_MAX
                    val destinationBlue = target[targetOffset + 2].toInt() and CHANNEL_MAX
                    val destinationAlpha = target[targetOffset + 3].toInt() and CHANNEL_MAX

                    target[targetOffset] = composite(sourceRed, destinationRed, inverseSourceAlpha).toByte()
                    target[targetOffset + 1] = composite(sourceGreen, destinationGreen, inverseSourceAlpha).toByte()
                    target[targetOffset + 2] = composite(sourceBlue, destinationBlue, inverseSourceAlpha).toByte()
                    target[targetOffset + 3] = composite(sourceAlpha, destinationAlpha, inverseSourceAlpha).toByte()
                }
                targetOffset += CpuSoftwareRasterizer.BYTES_PER_PIXEL
            }
        }
    }

    private fun premultiply(channel: Int, alpha: Int): Int =
        (channel * alpha + ROUNDING_BIAS) / CHANNEL_MAX

    private fun composite(source: Int, destination: Int, inverseSourceAlpha: Int): Int =
        (source * CHANNEL_MAX + destination * inverseSourceAlpha + ROUNDING_BIAS) / CHANNEL_MAX

    companion object {
        private const val CHANNEL_MAX = 255
        private const val ROUNDING_BIAS = 127
        private const val ANTIALIAS_MARGIN_PX = 1
    }
}
