package com.rain.browser.engine.renderer.singto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Produces a complete CPU frame from B5 layout output.
 *
 * Box backgrounds and borders use RAIN's deterministic software rasterizer. Text is shaped and
 * painted by Android's system text stack, including platform font fallback for Thai and Unicode.
 * The transparent text overlay is restricted to the union of visible glyph bounds to avoid
 * allocating and clearing a second full-viewport bitmap.
 */
class B5PageRenderer(
    private val rasterizer: SingtoRasterizer = CpuSoftwareRasterizer()
) {
    fun render(layout: B5LayoutResult): RasterFrame {
        val width = layout.viewport.width
        val height = layout.viewport.height
        val baseFrame = rasterizer.rasterize(width, height, layout.toDisplayList())
        if (layout.textLines.isEmpty()) return baseFrame

        val scale = layout.viewport.deviceScaleFactor
        val scrollX = layout.viewport.scrollX
        val scrollY = layout.viewport.scrollY
        val preparedLines = ArrayList<PreparedTextLine>(layout.textLines.size)
        var textRegion: Rect? = null

        layout.textLines.forEach { line ->
            val paint = createPaint(line, scale)
            val originX = (line.left - scrollX) * scale
            val baseline = (line.baseline - scrollY) * scale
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

            val clipRect = line.clipRect?.let { clip ->
                RectF(
                    (clip.left - scrollX) * scale,
                    (clip.top - scrollY) * scale,
                    (clip.right - scrollX) * scale,
                    (clip.bottom - scrollY) * scale
                )
            }
            clipRect?.let { clip ->
                val clipBounds = Rect(
                    floor(clip.left.toDouble()).toInt(),
                    floor(clip.top.toDouble()).toInt(),
                    ceil(clip.right.toDouble()).toInt(),
                    ceil(clip.bottom.toDouble()).toInt()
                )
                if (!bounds.intersect(clipBounds)) return@forEach
            }

            preparedLines += PreparedTextLine(
                paint = paint,
                paintText = line.text,
                originX = originX,
                baseline = baseline,
                clipRect = clipRect
            )
            val currentRegion = textRegion
            if (currentRegion == null) {
                textRegion = Rect(bounds)
            } else {
                currentRegion.union(bounds)
            }
        }

        val region = textRegion
        if (region == null || region.isEmpty) return baseFrame

        val bitmap = Bitmap.createBitmap(region.width(), region.height(), Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.TRANSPARENT)
            val canvas = Canvas(bitmap)
            preparedLines.forEach { prepared ->
                val saveCount = canvas.save()
                try {
                    prepared.clipRect?.let { clip ->
                        canvas.clipRect(
                            clip.left - region.left,
                            clip.top - region.top,
                            clip.right - region.left,
                            clip.bottom - region.top
                        )
                    }
                    canvas.drawText(
                        prepared.paintText,
                        prepared.originX - region.left,
                        prepared.baseline - region.top,
                        prepared.paint
                    )
                } finally {
                    canvas.restoreToCount(saveCount)
                }
            }

            val overlayPixels = IntArray(region.width() * region.height())
            bitmap.getPixels(
                overlayPixels,
                0,
                region.width(),
                0,
                0,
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

    private fun createPaint(line: B5TextLine, scale: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            style = Paint.Style.FILL
            textAlign = Paint.Align.LEFT
            color = Color.argb(
                line.color.alpha,
                line.color.red,
                line.color.green,
                line.color.blue
            )
            textSize = line.textSizePx * scale
            val typefaceStyle = if (line.bold) Typeface.BOLD else Typeface.NORMAL
            val family = line.typefaceName.substringBefore(',').trim().trim('"', '\'')
            typeface = if (family.isBlank() || family.equals("sans-serif", true)) {
                Typeface.create(Typeface.DEFAULT, typefaceStyle)
            } else {
                Typeface.create(family, typefaceStyle)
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

    private data class PreparedTextLine(
        val paint: Paint,
        val paintText: String,
        val originX: Float,
        val baseline: Float,
        val clipRect: RectF?
    )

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
