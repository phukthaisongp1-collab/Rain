package com.rain.browser.engine.renderer.singto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

/**
 * Produces a complete CPU frame from B5 layout output.
 *
 * Box backgrounds and borders use RAIN's deterministic software rasterizer. Text is shaped and
 * painted by Android's system text stack, including platform font fallback for Thai and Unicode.
 */
class B5PageRenderer(
    private val rasterizer: CpuSoftwareRasterizer = CpuSoftwareRasterizer()
) {
    fun render(layout: B5LayoutResult): RasterFrame {
        val width = layout.viewport.width
        val height = layout.viewport.height
        val baseFrame = rasterizer.rasterize(width, height, layout.toDisplayList())
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            bitmap.setPixels(toArgbPixels(baseFrame), 0, width, 0, 0, width, height)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                style = Paint.Style.FILL
                textAlign = Paint.Align.LEFT
            }
            layout.textLines.forEach { line ->
                paint.color = Color.rgb(line.color.red, line.color.green, line.color.blue)
                paint.textSize = line.textSizePx * layout.viewport.deviceScaleFactor
                val typefaceStyle = if (line.bold) Typeface.BOLD else Typeface.NORMAL
                val family = line.typefaceName.substringBefore(',').trim().trim('"', '\'')
                paint.typeface = if (family.isBlank() || family.equals("sans-serif", true)) {
                    Typeface.create(Typeface.DEFAULT, typefaceStyle)
                } else {
                    Typeface.create(family, typefaceStyle)
                }
                val clip = line.clipRect
                if (clip != null) {
                    val saveCount = canvas.save()
                    val scale = layout.viewport.deviceScaleFactor
                    canvas.clipRect(
                        (clip.left - layout.viewport.scrollX) * scale,
                        (clip.top - layout.viewport.scrollY) * scale,
                        (clip.right - layout.viewport.scrollX) * scale,
                        (clip.bottom - layout.viewport.scrollY) * scale
                    )
                    canvas.drawText(
                        line.text,
                        ((line.left - layout.viewport.scrollX) * scale),
                        ((line.baseline - layout.viewport.scrollY) * scale),
                        paint
                    )
                    canvas.restoreToCount(saveCount)
                } else {
                    canvas.drawText(
                        line.text,
                        ((line.left - layout.viewport.scrollX) * layout.viewport.deviceScaleFactor),
                        ((line.baseline - layout.viewport.scrollY) * layout.viewport.deviceScaleFactor),
                        paint
                    )
                }
            }
            return RasterFrame(
                width = width,
                height = height,
                strideBytes = width * CpuSoftwareRasterizer.BYTES_PER_PIXEL,
                pixelFormat = CpuSoftwareRasterizer.PIXEL_FORMAT_RGBA_8888_PREMULTIPLIED_SRGB,
                pixels = toPremultipliedRgba(bitmap)
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun toArgbPixels(frame: RasterFrame): IntArray {
        val source = frame.copyPixels()
        val result = IntArray(frame.width * frame.height)
        var sourceOffset = 0
        for (index in result.indices) {
            val red = source[sourceOffset++].toInt() and 0xff
            val green = source[sourceOffset++].toInt() and 0xff
            val blue = source[sourceOffset++].toInt() and 0xff
            val alpha = source[sourceOffset++].toInt() and 0xff
            result[index] = Color.argb(
                alpha,
                unpremultiply(red, alpha),
                unpremultiply(green, alpha),
                unpremultiply(blue, alpha)
            )
        }
        return result
    }

    private fun toPremultipliedRgba(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val result = ByteArray(argb.size * CpuSoftwareRasterizer.BYTES_PER_PIXEL)
        var offset = 0
        argb.forEach { pixel ->
            val alpha = Color.alpha(pixel)
            result[offset++] = premultiply(Color.red(pixel), alpha).toByte()
            result[offset++] = premultiply(Color.green(pixel), alpha).toByte()
            result[offset++] = premultiply(Color.blue(pixel), alpha).toByte()
            result[offset++] = alpha.toByte()
        }
        return result
    }

    private fun premultiply(channel: Int, alpha: Int): Int =
        (channel * alpha + 127) / 255

    private fun unpremultiply(channel: Int, alpha: Int): Int =
        if (alpha == 0) 0 else ((channel * 255 + alpha / 2) / alpha).coerceIn(0, 255)
}
