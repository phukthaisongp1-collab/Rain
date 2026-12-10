package com.rain.browser.browser.engine.layout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.rain.browser.browser.engine.css.CssComputedStyle
import com.rain.browser.browser.engine.css.CssStyleEngine
import com.rain.browser.browser.engine.html.HtmlDocument
import com.rain.browser.browser.engine.html.HtmlElement
import com.rain.browser.browser.engine.html.HtmlText
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.max

data class LayoutViewport(
    val widthPx: Int,
    val heightPx: Int,
    val deviceScale: Float = 1f,
) {
    init {
        require(widthPx in 1..MAX_DIMENSION_PX)
        require(heightPx in 1..MAX_DIMENSION_PX)
        require(Math.multiplyExact(Math.multiplyExact(widthPx.toLong(), heightPx.toLong()), 4L) <= MAX_FRAME_BYTES) {
            "Viewport pixel buffer exceeds the configured frame byte budget."
        }
        require(deviceScale.isFinite() && deviceScale in 0.25f..8f)
    }

    companion object {
        const val MAX_DIMENSION_PX = 4096
        const val MAX_FRAME_BYTES = 32L * 1024L * 1024L
    }
}

data class LayoutRect(val x: Float, val y: Float, val width: Float, val height: Float) {
    init {
        require(listOf(x, y, width, height).all(Float::isFinite))
        require(width >= 0f && height >= 0f)
    }

    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

data class TextRun(
    val text: String,
    val x: Float,
    val baseline: Float,
    val color: Int,
    val textSizePx: Float,
    val typefaceStyle: Int,
    val fontFamily: String,
)

sealed interface DisplayCommand {
    data class FillRect(val rect: LayoutRect, val color: Int) : DisplayCommand
    data class DrawText(val run: TextRun) : DisplayCommand
}

data class LayoutResult(
    val viewport: LayoutViewport,
    val commands: List<DisplayCommand>,
    val documentBounds: LayoutRect,
)

class LayoutException(message: String) : IllegalArgumentException(message)

/**
 * Initial deterministic layout profile. RAIN owns box geometry and line breaking;
 * Android Paint is used only for font metrics and glyph measurement.
 */
class LayoutEngine(
    private val styleEngine: CssStyleEngine,
    private val maxNodes: Int = 100_000,
    private val maxTextChars: Int = 1_048_576,
) {
    init {
        require(maxNodes > 0 && maxTextChars > 0)
    }

    private val commands = mutableListOf<DisplayCommand>()
    private var visitedNodes = 0
    private var visitedTextChars = 0
    private lateinit var viewport: LayoutViewport

    fun layout(document: HtmlDocument, viewport: LayoutViewport): LayoutResult {
        this.viewport = viewport
        commands.clear()
        visitedNodes = 0
        visitedTextChars = 0
        val root = document.documentElement ?: return LayoutResult(
            viewport, emptyList(), LayoutRect(0f, 0f, viewport.widthPx.toFloat(), 0f)
        )
        val rootStyle = styleEngine.computeStyle(root)
        val rootBox = layoutBlock(root, rootStyle, 0f, 0f, viewport.widthPx.toFloat())
        return LayoutResult(
            viewport = viewport,
            commands = commands.toList(),
            documentBounds = LayoutRect(0f, 0f, viewport.widthPx.toFloat(), rootBox.height),
        )
    }

    private data class BoxResult(val height: Float)

    private fun layoutBlock(
        element: HtmlElement,
        style: CssComputedStyle,
        x: Float,
        y: Float,
        availableWidth: Float,
    ): BoxResult {
        countNode()
        if (element.tagName.lowercase() in NON_RENDERED_TAGS || style["display"] == "none") {
            return BoxResult(0f)
        }

        val margin = parseBox(style["margin"], availableWidth)
        val padding = parseBox(style["padding"], availableWidth)
        val left = x + margin[3]
        val top = y + margin[0]
        val contentX = left + padding[3]
        val contentY = top + padding[0]
        val contentWidth = max(0f, availableWidth - margin[1] - margin[3] - padding[1] - padding[3])

        val backgroundColor = if (style["visibility"] == "hidden") null else parseColor(style["background-color"])
        val backgroundCommandIndex = if (backgroundColor != null) {
            commands.size.also { index ->
                commands.add(
                    DisplayCommand.FillRect(
                        LayoutRect(left, top, max(0f, availableWidth - margin[1] - margin[3]), 0f),
                        backgroundColor,
                    )
                )
            }
        } else {
            -1
        }

        var cursorY = contentY
        val inline = mutableListOf<InlineItem>()

        fun flushInline() {
            if (inline.isEmpty()) return
            cursorY += layoutInline(inline, contentX, cursorY, contentWidth, style)
            inline.clear()
        }

        for (child in element.children) {
            when (child) {
                is HtmlText -> {
                    countNode()
                    appendText(child, style, inline)
                }
                is HtmlElement -> {
                    val childStyle = styleEngine.computeStyle(child, style)
                    val childDisplay = displayFor(child, childStyle)
                    if (childDisplay == "none") continue
                    if (childDisplay == "block") {
                        flushInline()
                        val childResult = layoutBlock(child, childStyle, contentX, cursorY, contentWidth)
                        cursorY += childResult.height
                    } else {
                        countNode()
                        appendInlineContent(child, childStyle, inline)
                    }
                }
                else -> Unit
            }
        }
        flushInline()

        val contentHeight = max(0f, cursorY - contentY)
        val height = parseLength(style["height"], contentHeight, style, null) ?: contentHeight
        val totalHeight = margin[0] + padding[0] + height + padding[2] + margin[2]

        // Background is emitted after measuring children so the box has its final geometry.
        if (backgroundCommandIndex >= 0) {
            if (height + padding[0] + padding[2] > 0f) {
                val rect = LayoutRect(
                    left,
                    top,
                    max(0f, availableWidth - margin[1] - margin[3]),
                    height + padding[0] + padding[2],
                )
                commands[backgroundCommandIndex] = DisplayCommand.FillRect(rect, backgroundColor!!)
            } else {
                commands.removeAt(backgroundCommandIndex)
            }
        }
        return BoxResult(totalHeight)
    }

    private data class InlineItem(val text: String, val style: CssComputedStyle, val visible: Boolean)

    private fun appendText(node: HtmlText, style: CssComputedStyle, target: MutableList<InlineItem>) {
        visitedTextChars += node.textContent.length
        if (visitedTextChars > maxTextChars) {
            throw LayoutException("Text content exceeds the layout character budget.")
        }
        if (node.textContent.isNotEmpty()) {
            target += InlineItem(node.textContent, style, style["visibility"] != "hidden")
        }
    }

    private fun appendInlineContent(
        element: HtmlElement,
        style: CssComputedStyle,
        target: MutableList<InlineItem>,
    ) {
        if (element.tagName.lowercase() in NON_RENDERED_TAGS || displayFor(element, style) == "none") return
        for (child in element.children) {
            when (child) {
                is HtmlText -> {
                    countNode()
                    appendText(child, style, target)
                }
                is HtmlElement -> {
                    countNode()
                    val childStyle = styleEngine.computeStyle(child, style)
                    if (displayFor(child, childStyle) != "none" &&
                        child.tagName.lowercase() !in NON_RENDERED_TAGS
                    ) {
                        appendInlineContent(child, childStyle, target)
                    }
                }
                else -> Unit
            }
        }
    }

    private fun layoutInline(
        items: List<InlineItem>,
        x: Float,
        y: Float,
        width: Float,
        parentStyle: CssComputedStyle,
    ): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var cursorX = x
        var lineHeight = defaultLineHeight(parentStyle, paint)
        var lineTop = y
        var usedHeight = 0f

        for (item in items) {
            val text = item.text.replace('\r', ' ').replace('\n', ' ')
            if (text.isEmpty()) continue
            val size = parseFontSize(item.style["font-size"], parentStyle)
            paint.textSize = size
            paint.typeface = android.graphics.Typeface.create(
                item.style["font-family"]?.trim(' ', '\"', '\'') ?: "sans-serif",
                typefaceStyle(item.style),
            )
            val color = parseColor(item.style["color"]) ?: android.graphics.Color.BLACK
            val metrics = paint.fontMetrics
            val itemLineHeight = parseLineHeight(item.style["line-height"], size, metrics)
            lineHeight = max(lineHeight, itemLineHeight)
            val containsThai = text.any { it in '\u0E00'..'\u0E7F' }
            val locale = if (containsThai) Locale.forLanguageTag("th") else Locale.ROOT
            val lineIterator = BreakIterator.getLineInstance(locale)
            lineIterator.setText(text)
            var start = lineIterator.first()
            var end = lineIterator.next()
            while (end != BreakIterator.DONE) {
                val segment = text.substring(start, end)
                val segmentWidth = paint.measureText(segment)
                val fragments = if (containsThai || (segmentWidth > width && segment.length > 1)) {
                    graphemeClusters(segment)
                } else {
                    listOf(segment)
                }
                for (fragment in fragments) {
                    val fragmentWidth = measuredFragmentWidth(paint, fragment, size, containsThai)
                    if (cursorX > x && cursorX + fragmentWidth > x + width) {
                        usedHeight += lineHeight
                        lineTop += lineHeight
                        cursorX = x
                        lineHeight = itemLineHeight
                    }
                    if (item.visible && fragment.isNotEmpty() && !fragment.all(Char::isWhitespace)) {
                        commands += DisplayCommand.DrawText(
                            TextRun(fragment, cursorX, lineTop + lineHeight - metrics.descent, color, size, typefaceStyle(item.style),
                                item.style["font-family"]?.trim(' ', '"', '\'') ?: "sans-serif")
                        )
                    }
                    cursorX += fragmentWidth
                }
                start = end
                end = lineIterator.next()
            }
        }
        if (cursorX > x || usedHeight == 0f) usedHeight += lineHeight
        return usedHeight
    }

    /**
     * Splits Thai text at Unicode grapheme boundaries so wrapping does not depend
     * on the platform's optional Thai dictionary data.
     */
    private fun graphemeClusters(value: String): List<String> {
        if (value.isEmpty()) return emptyList()
        val clusters = mutableListOf<String>()
        var clusterStart = 0
        var offset = 0
        var joinNext = false
        while (offset < value.length) {
            val codePoint = value.codePointAt(offset)
            val nextOffset = offset + Character.charCount(codePoint)
            val type = Character.getType(codePoint)
            val isMark = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            val isVariationSelector = codePoint in 0xFE00..0xFE0F || codePoint in 0xE0100..0xE01EF
            val isJoiner = codePoint == 0x200D
            if (offset > clusterStart && !isMark && !isVariationSelector && !joinNext && !isJoiner) {
                clusters += value.substring(clusterStart, offset)
                clusterStart = offset
            }
            joinNext = isJoiner
            offset = nextOffset
        }
        clusters += value.substring(clusterStart)
        return clusters
    }

    private fun measuredFragmentWidth(
        paint: Paint,
        fragment: String,
        textSize: Float,
        allowDeterministicFallback: Boolean,
    ): Float {
        val measured = paint.measureText(fragment)
        if (!allowDeterministicFallback) {
            return if (measured.isFinite() && measured > 0f) measured else 0f
        }

        // A finite positive platform measurement may still be implausibly small
        // for Thai text in deterministic test environments. Preserve larger
        // platform measurements while enforcing a conservative lower bound.
        val codePoints = fragment.codePoints().toArray()
        val baseCount = codePoints.count { codePoint ->
            val type = Character.getType(codePoint)
            type != Character.NON_SPACING_MARK.toInt() &&
                type != Character.COMBINING_SPACING_MARK.toInt() &&
                type != Character.ENCLOSING_MARK.toInt() &&
                codePoint != 0x200D
        }.coerceAtLeast(1)
        val minimumAdvance = textSize * 0.5f * baseCount
        val platformAdvance = if (measured.isFinite() && measured > 0f) measured else 0f
        return max(platformAdvance, minimumAdvance)
    }

    private fun displayFor(element: HtmlElement, style: CssComputedStyle): String {
        if (element.tagName.lowercase() in NON_RENDERED_TAGS) return "none"
        val specified = style["display"] ?: "inline"
        if (specified != "inline") return specified
        return if (element.tagName.lowercase() in BLOCK_TAGS) "block" else "inline"
    }

    private fun defaultLineHeight(style: CssComputedStyle, paint: Paint): Float {
        val size = parseFontSize(style["font-size"], null)
        paint.textSize = size
        return parseLineHeight(style["line-height"], size, paint.fontMetrics)
    }

    private fun parseLineHeight(value: String?, size: Float, metrics: Paint.FontMetrics): Float {
        if (value == null || value == "normal") return max(size * 1.2f, metrics.descent - metrics.ascent)
        val number = value.toFloatOrNull()
        if (number != null) return max(size, number * size)
        return parseLength(value, size, null, null) ?: max(size * 1.2f, metrics.descent - metrics.ascent)
    }

    private fun parseFontSize(value: String?, parent: CssComputedStyle?): Float {
        val raw = value ?: "16px"
        val parsed = parseLength(raw, 16f, null, parent) ?: 16f
        return parsed.coerceIn(1f, 256f)
    }

    private fun parseBox(value: String?, basis: Float): FloatArray {
        val parts = (value ?: "0").trim().split(Regex("\\s+")).filter(String::isNotEmpty)
        val values = parts.map { parseLength(it, basis, null, null) ?: 0f }
        val expanded = when (values.size) {
            1 -> listOf(values[0], values[0], values[0], values[0])
            2 -> listOf(values[0], values[1], values[0], values[1])
            3 -> listOf(values[0], values[1], values[2], values[1])
            else -> listOf(values.getOrElse(0) { 0f }, values.getOrElse(1) { 0f }, values.getOrElse(2) { 0f }, values.getOrElse(3) { 0f })
        }
        return expanded.map { it.coerceIn(-basis, basis) }.toFloatArray()
    }

    private fun parseLength(
        value: String?,
        basis: Float,
        style: CssComputedStyle?,
        parent: CssComputedStyle?,
    ): Float? {
        if (value == null) return null
        val raw = value.trim().lowercase()
        val number = Regex("^([+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+))(px|dp|sp|pt|em|rem|%)?$").matchEntire(raw)
            ?: return null
        val amount = number.groupValues[1].toFloatOrNull()?.takeIf(Float::isFinite) ?: return null
        return when (number.groupValues[2]) {
            "px", "" -> amount
            "dp" -> amount * viewport.deviceScale
            "sp" -> amount * viewport.deviceScale
            "pt" -> amount * (viewport.deviceScale * 96f / 72f)
            "em" -> amount * parseFontSize(style?.get("font-size") ?: parent?.get("font-size"), null)
            "rem" -> amount * 16f
            "%" -> amount * basis / 100f
            else -> null
        }
    }

    private fun typefaceStyle(style: CssComputedStyle): Int {
        val bold = style["font-weight"]?.let { it == "bold" || (it.toIntOrNull() ?: 400) >= 600 } == true
        val italic = style["font-style"] == "italic"
        return (if (bold) android.graphics.Typeface.BOLD else 0) or
            (if (italic) android.graphics.Typeface.ITALIC else 0)
    }

    private fun parseColor(value: String?): Int? {
        if (value == null || value == "transparent") return null
        return when (value.lowercase()) {
            "black" -> android.graphics.Color.BLACK
            "white" -> android.graphics.Color.WHITE
            "red" -> android.graphics.Color.RED
            "green" -> android.graphics.Color.GREEN
            "blue" -> android.graphics.Color.BLUE
            else -> runCatching { android.graphics.Color.parseColor(value) }.getOrNull()
        }
    }

    private fun countNode() {
        visitedNodes++
        if (visitedNodes > maxNodes) throw LayoutException("DOM node count exceeds the layout node budget.")
    }

    companion object {
        private val NON_RENDERED_TAGS = setOf("head", "style", "script", "title", "meta", "link", "base")
        private val BLOCK_TAGS = setOf(
            "html", "body", "div", "p", "section", "article", "header", "footer",
            "main", "nav", "aside", "ul", "ol", "li", "pre", "blockquote",
            "h1", "h2", "h3", "h4", "h5", "h6", "form"
        )
    }
}

/**
 * Software-only output adapter. It does not own layout or line-breaking decisions.
 */
class SoftwareRasterizer(
    private val maxFrameBytes: Long = LayoutViewport.MAX_FRAME_BYTES,
) {
    init {
        require(maxFrameBytes in 4L..LayoutViewport.MAX_FRAME_BYTES)
    }

    fun rasterize(result: LayoutResult, backgroundColor: Int = android.graphics.Color.WHITE): Bitmap {
        val width = result.viewport.widthPx
        val height = result.viewport.heightPx
        val bytes = Math.multiplyExact(Math.multiplyExact(width.toLong(), height.toLong()), 4L)
        if (bytes > maxFrameBytes) throw LayoutException("Raster frame exceeds the configured byte budget.")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(backgroundColor)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (command in result.commands) {
            when (command) {
                is DisplayCommand.FillRect -> {
                    paint.color = command.color
                    paint.style = Paint.Style.FILL
                    canvas.drawRect(
                        command.rect.x, command.rect.y,
                        command.rect.right, command.rect.bottom, paint
                    )
                }
                is DisplayCommand.DrawText -> {
                    paint.color = command.run.color
                    paint.textSize = command.run.textSizePx
                    paint.typeface = android.graphics.Typeface.create(
                        command.run.fontFamily, command.run.typefaceStyle
                    )
                    canvas.drawText(command.run.text, command.run.x, command.run.baseline, paint)
                }
            }
        }
        return bitmap
    }
}
