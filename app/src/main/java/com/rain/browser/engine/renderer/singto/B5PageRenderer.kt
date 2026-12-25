package com.rain.browser.engine.renderer.singto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import java.io.Closeable
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Produces a complete CPU frame from B5 layout output.
 *
 * Box backgrounds and borders use RAIN's deterministic software rasterizer. Text is shaped and
 * painted by Android's system text stack, including platform font fallback for Thai and Unicode.
 * The transparent text overlay is restricted to visible glyph bounds and composited in bounded
 * horizontal tiles, keeping temporary bitmap and pixel-buffer memory independent of page height.
 *
 * The renderer retains one bounded scratch bitmap and pixel array between frames. Call close()
 * when the renderer is no longer needed to release the native bitmap allocation.
 */
class B5PageRenderer(
    private val rasterizer: SingtoRasterizer = CpuSoftwareRasterizer()
) : Closeable {
    private var scratchBitmap: Bitmap? = null
    private var scratchCanvas: Canvas? = null
    private var scratchPixels = IntArray(0)
    private var scratchWidth = 0
    private var scratchHeight = 0
    private var closed = false

    @Synchronized
    fun render(layout: B5LayoutResult): RasterFrame {
        check(!closed) { "B5 page renderer is closed" }
        val baseFrame = rasterizer.rasterize(
            layout.viewport.width,
            layout.viewport.height,
            layout.toDisplayList()
        )
        return compositeTextOverlay(layout, baseFrame)
    }

    @Synchronized
    internal fun compositeTextOverlay(
        layout: B5LayoutResult,
        baseFrame: RasterFrame
    ): RasterFrame {
        check(!closed) { "B5 page renderer is closed" }
        require(
            baseFrame.width == layout.viewport.width &&
                baseFrame.height == layout.viewport.height
        ) {
            "Base frame dimensions must match the B5 viewport"
        }
        val width = baseFrame.width
        val height = baseFrame.height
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
                glyphBounds = Rect(bounds),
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

        val tileBufferHeight = minOf(TEXT_TILE_HEIGHT_PX, region.height())
        ensureScratchWorkspace(region.width(), tileBufferHeight)
        val bitmap = checkNotNull(scratchBitmap)
        val canvas = checkNotNull(scratchCanvas)
        val overlayPixels = scratchPixels
        var tileTop = region.top
        while (tileTop < region.bottom) {
            val tileHeight = minOf(tileBufferHeight, region.bottom - tileTop)
            val tileBottom = tileTop + tileHeight

            val tileSaveCount = canvas.save()
            try {
                canvas.clipRect(
                    0f,
                    0f,
                    region.width().toFloat(),
                    tileHeight.toFloat()
                )
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                preparedLines.forEach { prepared ->
                    if (
                        prepared.glyphBounds.bottom <= tileTop ||
                        prepared.glyphBounds.top >= tileBottom
                    ) {
                        return@forEach
                    }

                    val saveCount = canvas.save()
                    try {
                        prepared.clipRect?.let { clip ->
                            canvas.clipRect(
                                clip.left - region.left,
                                clip.top - tileTop,
                                clip.right - region.left,
                                clip.bottom - tileTop
                            )
                        }
                        canvas.drawText(
                            prepared.paintText,
                            prepared.originX - region.left,
                            prepared.baseline - tileTop,
                            prepared.paint
                        )
                    } finally {
                        canvas.restoreToCount(saveCount)
                    }
                }
            } finally {
                canvas.restoreToCount(tileSaveCount)
            }

            bitmap.getPixels(
                overlayPixels,
                0,
                region.width(),
                0,
                0,
                region.width(),
                tileHeight
            )
            baseFrame.compositeArgbOverlay(
                left = region.left,
                top = tileTop,
                overlayWidth = region.width(),
                overlayHeight = tileHeight,
                overlayPixels = overlayPixels
            )
            tileTop = tileBottom
        }
        return baseFrame
    }

    private fun ensureScratchWorkspace(requiredWidth: Int, requiredHeight: Int) {
        if (requiredWidth > scratchWidth || requiredHeight > scratchHeight) {
            val nextWidth = maxOf(requiredWidth, scratchWidth)
            val nextHeight = maxOf(requiredHeight, scratchHeight)
            val replacement = Bitmap.createBitmap(
                nextWidth,
                nextHeight,
                Bitmap.Config.ARGB_8888
            )
            scratchBitmap?.recycle()
            scratchBitmap = replacement
            scratchCanvas = Canvas(replacement)
            scratchWidth = nextWidth
            scratchHeight = nextHeight
        }

        val requiredPixels = Math.multiplyExact(requiredWidth, requiredHeight)
        if (scratchPixels.size < requiredPixels) {
            scratchPixels = IntArray(requiredPixels)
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

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        val bitmap = scratchBitmap
        scratchBitmap = null
        scratchCanvas = null
        scratchPixels = IntArray(0)
        scratchWidth = 0
        scratchHeight = 0
        bitmap?.recycle()
    }

    private data class PreparedTextLine(
        val paint: Paint,
        val paintText: String,
        val originX: Float,
        val baseline: Float,
        val glyphBounds: Rect,
        val clipRect: RectF?
    )

    companion object {
        private const val ANTIALIAS_MARGIN_PX = 1
        private const val TEXT_TILE_HEIGHT_PX = 256
    }
}
