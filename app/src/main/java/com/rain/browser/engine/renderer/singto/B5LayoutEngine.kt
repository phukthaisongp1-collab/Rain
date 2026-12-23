package com.rain.browser.engine.renderer.singto

import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.rain.browser.engine.renderer.RendererFrameEnvelope
import com.rain.browser.engine.webplatform.CssParser
import com.rain.browser.engine.webplatform.CssStyleEngine
import com.rain.browser.engine.webplatform.DomComment
import com.rain.browser.engine.webplatform.DomDocument
import com.rain.browser.engine.webplatform.DomElement
import com.rain.browser.engine.webplatform.DomNode
import com.rain.browser.engine.webplatform.DomText
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Output dimensions are device pixels; scroll offsets and CSS layout coordinates are CSS pixels.
 * deviceScaleFactor converts CSS coordinates and text metrics into output pixels.
 */
data class B5Viewport(
    val width: Int,
    val height: Int,
    val scrollX: Int = 0,
    val scrollY: Int = 0,
    val deviceScaleFactor: Float = 1.0f
) {
    init {
        require(width in 1..MAX_DIMENSION) { "Viewport width is outside the supported range" }
        require(height in 1..MAX_DIMENSION) { "Viewport height is outside the supported range" }
        require(width.toLong() * height.toLong() * 4L <= RendererFrameEnvelope.MAX_FRAME_BYTES) {
            "Viewport exceeds the Renderer frame byte limit"
        }
        require(scrollX in 0..MAX_SCROLL_OFFSET) { "Viewport scrollX is outside the supported range" }
        require(scrollY in 0..MAX_SCROLL_OFFSET) { "Viewport scrollY is outside the supported range" }
        require(deviceScaleFactor.isFinite() && deviceScaleFactor in MIN_DEVICE_SCALE..MAX_DEVICE_SCALE) {
            "Viewport deviceScaleFactor is outside the supported range"
        }
    }

    companion object {
        const val MAX_DIMENSION = 4096
        const val MAX_SCROLL_OFFSET = 1_000_000
        const val MIN_DEVICE_SCALE = 0.5f
        const val MAX_DEVICE_SCALE = 4.0f
    }
}

data class B5Box(
    val tagName: String,
    val rect: RasterRect,
    val contentRect: RasterRect,
    val backgroundColor: RgbaColor?,
    val borderColor: RgbaColor?,
    val borderWidth: Int,
    val marginBottom: Int = 0,
    val children: List<B5Box> = emptyList(),
    val overflowHidden: Boolean = false
)

data class B5TextLine(
    val text: String,
    val left: Int,
    val baseline: Int,
    val width: Int,
    val height: Int,
    val color: RgbaColor,
    val textSizePx: Float, // CSS pixels; B5PageRenderer applies deviceScaleFactor.
    val typefaceName: String,
    val bold: Boolean,
    val clipRect: RasterRect? = null
)

data class B5LayoutResult(
    val viewport: B5Viewport,
    val root: B5Box,
    val textLines: List<B5TextLine>,
    val contentHeight: Int
) {
    fun toDisplayList(): DisplayList {
        val builder = DisplayList.Builder()
        fun toDevice(value: Int): Int = (value * viewport.deviceScaleFactor).roundToInt()
        fun offset(rect: RasterRect) = RasterRect(
            toDevice(rect.left - viewport.scrollX),
            toDevice(rect.top - viewport.scrollY),
            toDevice(rect.right - viewport.scrollX),
            toDevice(rect.bottom - viewport.scrollY)
        )
        fun intersect(first: RasterRect, second: RasterRect?): RasterRect {
            if (second == null) return first
            val left = maxOf(first.left, second.left)
            val top = maxOf(first.top, second.top)
            val right = minOf(first.right, second.right)
            val bottom = minOf(first.bottom, second.bottom)
            return if (right <= left || bottom <= top) RasterRect(0, 0, 0, 0)
            else RasterRect(left, top, right, bottom)
        }
        fun appendPaint(rect: RasterRect, color: RgbaColor, clip: RasterRect?) {
            val visible = intersect(rect, clip)
            if (visible.right <= visible.left || visible.bottom <= visible.top) return
            builder.fillRect(offset(visible), color)
        }
        fun append(box: B5Box, inheritedClip: RasterRect? = null) {
            box.backgroundColor?.let { color ->
                val border = box.borderWidth.coerceAtLeast(0)
                val backgroundLeft = minOf(box.rect.right, box.rect.left + border)
                val backgroundTop = minOf(box.rect.bottom, box.rect.top + border)
                val backgroundRect = RasterRect(
                    backgroundLeft,
                    backgroundTop,
                    maxOf(backgroundLeft, box.rect.right - border),
                    maxOf(backgroundTop, box.rect.bottom - border)
                )
                appendPaint(backgroundRect, color, inheritedClip)
            }
            box.borderColor?.let { color ->
                val width = box.borderWidth.coerceAtLeast(0)
                if (width > 0) {
                    appendPaint(
                        RasterRect(box.rect.left, box.rect.top, box.rect.right, minOf(box.rect.bottom, box.rect.top + width)),
                        color, inheritedClip
                    )
                    appendPaint(
                        RasterRect(box.rect.left, maxOf(box.rect.top, box.rect.bottom - width), box.rect.right, box.rect.bottom),
                        color, inheritedClip
                    )
                    appendPaint(
                        RasterRect(box.rect.left, box.rect.top, minOf(box.rect.right, box.rect.left + width), box.rect.bottom),
                        color, inheritedClip
                    )
                    appendPaint(
                        RasterRect(maxOf(box.rect.left, box.rect.right - width), box.rect.top, box.rect.right, box.rect.bottom),
                        color, inheritedClip
                    )
                }
            }
            val childClip = if (box.overflowHidden) {
                intersect(
                    run {
                        val left = minOf(box.rect.right, box.rect.left + box.borderWidth)
                        val top = minOf(box.rect.bottom, box.rect.top + box.borderWidth)
                        RasterRect(
                            left,
                            top,
                            maxOf(left, box.rect.right - box.borderWidth),
                            maxOf(top, box.rect.bottom - box.borderWidth)
                        )
                    },
                    inheritedClip
                )
            } else inheritedClip
            box.children.forEach { append(it, childClip) }
        }
        append(root)
        return builder.build()
    }
}

/**
 * Deterministic, bounded first-pass CSS layout.
 *
 * Supported display modes are none, block and inline. Inline descendants are collected into a
 * text flow and shaped/wrapped by Android StaticLayout. Unsupported layout modes fall back to
 * inline text or block flow; they are not advertised as CSS compatibility.
 */
class B5LayoutEngine(
    private val styleEngine: CssStyleEngine = CssStyleEngine(),
    private val textPaintFactory: () -> TextPaint = { TextPaint(Paint.ANTI_ALIAS_FLAG) }
) {
    fun layout(
        document: DomDocument,
        stylesheet: String = "",
        viewport: B5Viewport
    ): B5LayoutResult {
        val rules = CssParser().parse(stylesheet)
        val sourceRoot = document.body ?: document.documentElement
            ?: throw IllegalArgumentException("Document has no root element")
        validateDocumentBounds(sourceRoot)
        // Layout consumes a detached immutable-by-convention snapshot, never the live B4 DOM.
        val body = snapshotElement(sourceRoot)
        val textLines = mutableListOf<B5TextLine>()
        val rootStyle = styleEngine.compute(body, rules)
        val root = layoutElement(
            element = body,
            style = rootStyle,
            x = 0,
            y = 0,
            availableWidth = (viewport.width / viewport.deviceScaleFactor).toInt().coerceAtLeast(1),
            textLines = textLines,
            depth = 0,
            rules = rules
        )
        return B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = textLines.toList(),
            contentHeight = max(
                (viewport.height / viewport.deviceScaleFactor).toInt().coerceAtLeast(1),
                checkedDocumentExtent(root.rect.bottom.toLong() + root.marginBottom)
            )
        )
    }

    private fun layoutElement(
        element: DomElement,
        style: Map<String, String>,
        x: Int,
        y: Int,
        availableWidth: Int,
        textLines: MutableList<B5TextLine>,
        depth: Int,
        rules: List<com.rain.browser.engine.webplatform.CssRule>
    ): B5Box {
        require(depth <= MAX_DEPTH) { "DOM layout depth exceeds the configured limit" }
        val textStartIndex = textLines.size
        val overflowMode = style["overflow"]?.lowercase(Locale.ROOT) ?: "visible"
        val display = style["display"]?.lowercase(Locale.ROOT)
            ?: if (element.tagName in INLINE_TAGS) "inline" else "block"
        if (display == "none") {
            return B5Box(element.tagName, RasterRect(x, y, x, y), RasterRect(x, y, x, y), null, null, 0)
        }
        require(overflowMode == "visible" || overflowMode == "hidden") {
            "B5 supports only overflow: visible and overflow: hidden"
        }

        val margin = edges(style, "margin")
        val padding = edges(style, "padding")
        val borderWidth = parseLength(style["border-width"])
            ?: style["border"]?.split(Regex("\\s+"))?.firstNotNullOfOrNull(::parseLength)
            ?: 0
        val outerX = checkedCoordinate(x.toLong() + margin.left)
        val outerY = checkedCoordinate(y.toLong() + margin.top)
        val horizontalExtras = margin.left + margin.right + padding.left + padding.right + borderWidth * 2
        val specifiedWidth = parseLength(style["width"])
        val contentWidth = (specifiedWidth ?: (availableWidth - horizontalExtras))
            .coerceIn(0, B5Viewport.MAX_DIMENSION)
        val contentX = checkedCoordinate(outerX.toLong() + padding.left + borderWidth)
        var cursorY = checkedCoordinate(outerY.toLong() + padding.top + borderWidth)
        val contentStartY = cursorY
        val childBoxes = mutableListOf<B5Box>()

        val inlineNodes = mutableListOf<DomNode>()
        fun flushInline() {
            if (inlineNodes.isEmpty()) return
            val text = inlineNodes.joinToString("") { it.textContent }
            if (text.isNotEmpty()) {
                val fontSize = (parseLength(style["font-size"]) ?: DEFAULT_FONT_SIZE).toFloat()
                    .coerceIn(MIN_FONT_SIZE.toFloat(), MAX_FONT_SIZE.toFloat())
                val paint = textPaintFactory().apply {
                    textSize = fontSize
                    isFakeBoldText = style["font-weight"]?.let { it == "bold" || (it.toIntOrNull() ?: 400) >= 600 } ?: false
                    style["font-family"]?.substringBefore(',')?.trim()?.trim('"', '\'')?.takeIf(String::isNotBlank)?.let {
                        typeface = android.graphics.Typeface.create(it, if (isFakeBoldText) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                    }
                }
                val staticLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, max(1, contentWidth))
                    .setAlignment(alignment(style["text-align"]))
                    .setIncludePad(false)
                    .setLineSpacing(0f, 1f)
                    .build()
                require(staticLayout.lineCount <= MAX_TEXT_LINES - textLines.size) {
                    "Layout text line limit exceeded"
                }
                for (lineIndex in 0 until staticLayout.lineCount) {
                    val lineTop = staticLayout.getLineTop(lineIndex)
                    val baseline = staticLayout.getLineBaseline(lineIndex)
                    val lineLeft = checkedCoordinate(contentX.toLong() + staticLayout.getLineLeft(lineIndex).toLong())
                    val lineText = text.substring(
                        staticLayout.getLineStart(lineIndex),
                        staticLayout.getLineEnd(lineIndex)
                    ).trimEnd('\n', '\r')
                    textLines += B5TextLine(
                        text = lineText,
                        left = lineLeft,
                        baseline = checkedCoordinate(cursorY.toLong() + baseline),
                        width = ceil(staticLayout.getLineMax(lineIndex).toDouble()).toInt(),
                        height = staticLayout.getLineBottom(lineIndex) - lineTop,
                        color = parseColor(style["color"]) ?: DEFAULT_TEXT_COLOR,
                        textSizePx = fontSize,
                        typefaceName = style["font-family"].orEmpty(),
                        bold = paint.isFakeBoldText
                    )
                }
                cursorY = checkedCoordinate(cursorY.toLong() + staticLayout.height)
            }
            inlineNodes.clear()
        }

        for (child in element.childNodes) {
            when (child) {
                is DomComment -> Unit
                is DomText -> inlineNodes += child
                is DomElement -> {
                    val childStyle = styleEngine.compute(child, rules, style)
                    val childDisplay = childStyle["display"]?.lowercase(Locale.ROOT)
                        ?: if (child.tagName in INLINE_TAGS) "inline" else "block"
                    if (childDisplay == "none") continue
                    if (childDisplay == "inline") {
                        inlineNodes += child
                    } else {
                        flushInline()
                        val childBox = layoutElement(
                            child, childStyle, contentX, cursorY, contentWidth, textLines, depth + 1, rules
                        )
                        childBoxes += childBox
                        cursorY = checkedCoordinate(childBox.rect.bottom.toLong() + childBox.marginBottom)
                    }
                }
                else -> Unit
            }
        }
        flushInline()

        val contentHeight = (parseLength(style["height"])
            ?: checkedCoordinate(cursorY.toLong() - contentStartY)).coerceAtLeast(0)
        val boxHeight = checkedCoordinate(
            padding.top.toLong() + borderWidth + contentHeight + padding.bottom + borderWidth
        )
        val rect = RasterRect(
            outerX,
            outerY,
            checkedCoordinate(outerX.toLong() + padding.left + borderWidth + contentWidth + padding.right + borderWidth),
            checkedCoordinate(outerY.toLong() + boxHeight)
        )
        val contentRect = RasterRect(
            contentX,
            contentStartY,
            checkedCoordinate(contentX.toLong() + contentWidth),
            checkedCoordinate(contentStartY.toLong() + contentHeight)
        )
        val overflowClip = if (overflowMode == "hidden") {
            val left = minOf(rect.right, rect.left + borderWidth)
            val top = minOf(rect.bottom, rect.top + borderWidth)
            RasterRect(
                left,
                top,
                maxOf(left, rect.right - borderWidth),
                maxOf(top, rect.bottom - borderWidth)
            )
        } else null
        if (overflowClip != null) {
            for (index in textStartIndex until textLines.size) {
                val previous = textLines[index].clipRect
                val clip = if (previous == null) {
                    overflowClip
                } else {
                    val left = maxOf(previous.left, overflowClip.left)
                    val top = maxOf(previous.top, overflowClip.top)
                    val right = minOf(previous.right, overflowClip.right)
                    val bottom = minOf(previous.bottom, overflowClip.bottom)
                    if (right <= left || bottom <= top) RasterRect(0, 0, 0, 0)
                    else RasterRect(left, top, right, bottom)
                }
                textLines[index] = textLines[index].copy(clipRect = clip)
            }
        }
        return B5Box(
            tagName = element.tagName,
            rect = rect,
            contentRect = contentRect,
            backgroundColor = parseColor(style["background-color"]),
            borderColor = parseColor(style["border-color"] ?: style["border"]),
            borderWidth = borderWidth,
            marginBottom = margin.bottom,
            children = childBoxes.toList(),
            overflowHidden = overflowMode == "hidden"
        )
    }

    private fun snapshotElement(source: DomElement): DomElement {
        val snapshot = DomElement(source.tagName)
        source.attributeSnapshot().forEach { (name, value) -> snapshot.setAttribute(name, value) }
        source.childNodes.forEach { child ->
            val copied = when (child) {
                is DomElement -> snapshotElement(child)
                is DomText -> DomText(child.data)
                is DomComment -> DomComment(child.data)
                else -> throw IllegalArgumentException("Unsupported DOM node in B5 snapshot")
            }
            snapshot.appendChild(copied)
        }
        return snapshot
    }

    private fun validateDocumentBounds(root: DomNode) {
        val pending = ArrayDeque<Pair<DomNode, Int>>()
        pending.addLast(root to 0)
        var nodeCount = 0
        var textCharacterCount = 0
        var attributeCharacterCount = 0L

        while (pending.isNotEmpty()) {
            val (node, depth) = pending.removeLast()
            require(depth <= MAX_DEPTH) { "DOM layout depth exceeds the configured limit" }
            nodeCount++
            require(nodeCount <= MAX_LAYOUT_NODES) { "DOM layout node limit exceeded" }

            if (node is DomText) {
                textCharacterCount += node.data.length
                require(textCharacterCount <= MAX_TEXT_CHARS) {
                    "Layout text character limit exceeded"
                }
            }
            if (node is DomComment) {
                textCharacterCount += node.data.length
                require(textCharacterCount <= MAX_TEXT_CHARS) {
                    "Layout comment character limit exceeded"
                }
            }
            if (node is DomElement) {
                require(node.tagName.length <= MAX_TAG_NAME_LENGTH) {
                    "DOM tag name exceeds the configured limit"
                }
                val attributes = node.attributeSnapshot()
                require(attributes.size <= MAX_ATTRIBUTES_PER_NODE) {
                    "DOM attribute count exceeds the configured limit"
                }
                attributes.forEach { (name, value) ->
                    require(name.length in 1..MAX_ATTRIBUTE_NAME_LENGTH &&
                        value.length <= MAX_ATTRIBUTE_VALUE_LENGTH
                    ) { "DOM attribute exceeds the configured length limit" }
                    attributeCharacterCount += name.length.toLong() + value.length.toLong()
                    require(attributeCharacterCount <= MAX_ATTRIBUTE_CHARS) {
                        "DOM attribute character limit exceeded"
                    }
                }
            }

            node.childNodes.asReversed().forEach { child ->
                pending.addLast(child to depth + 1)
            }
        }
    }

    private fun checkedDocumentExtent(value: Long): Int {
        require(value in 0L..MAX_LAYOUT_COORDINATE.toLong()) {
            "Document layout extent exceeds the configured limit"
        }
        return value.toInt()
    }

    private fun checkedCoordinate(value: Long): Int {
        require(value in -MAX_LAYOUT_COORDINATE.toLong()..MAX_LAYOUT_COORDINATE.toLong()) {
            "Layout coordinate exceeds the configured limit"
        }
        return value.toInt()
    }

    private fun edges(style: Map<String, String>, property: String): Edges {
        val values = style[property]?.trim()?.split(Regex("\\s+")).orEmpty()
        val top = parseLength(style["$property-top"]) ?: parseLength(values.getOrNull(0)) ?: 0
        val right = parseLength(style["$property-right"]) ?: parseLength(values.getOrNull(1)) ?: top
        val bottom = parseLength(style["$property-bottom"]) ?: parseLength(values.getOrNull(2)) ?: top
        val left = parseLength(style["$property-left"]) ?: parseLength(values.getOrNull(3)) ?: right
        return Edges(top, right, bottom, left)
    }

    private fun parseLength(value: String?): Int? {
        val normalized = value?.trim()?.lowercase(Locale.ROOT) ?: return null
        if (normalized == "auto" || normalized == "none" || normalized == "normal") return null
        val match = Regex("^(-?(?:[0-9]+(?:\\.[0-9]+)?|\\.[0-9]+))(px)?$").matchEntire(normalized) ?: return null
        val numericValue = match.groupValues[1].toDoubleOrNull() ?: return null
        require(numericValue.isFinite() && kotlin.math.abs(numericValue) <= MAX_LAYOUT_COORDINATE) {
            "CSS length exceeds the configured layout limit"
        }
        return numericValue.toInt()
    }

    private fun parseColor(value: String?): RgbaColor? {
        val rawValue = value?.trim()?.lowercase(Locale.ROOT) ?: return null
        val raw = rawValue.split(Regex("\\s+")).firstOrNull { colorPart ->
            colorPart.startsWith("#") || colorPart in setOf("black", "white", "red", "green", "blue", "transparent")
        } ?: rawValue
        return when (raw) {
            "transparent" -> RgbaColor.TRANSPARENT
            "black" -> RgbaColor(0, 0, 0)
            "white" -> RgbaColor(255, 255, 255)
            "red" -> RgbaColor(255, 0, 0)
            "green" -> RgbaColor(0, 128, 0)
            "blue" -> RgbaColor(0, 0, 255)
            else -> {
                val hex = raw.removePrefix("#")
                if (!hex.matches(Regex("^(?:[0-9a-f]{3}|[0-9a-f]{6})$"))) return null
                val expanded = if (hex.length == 3) hex.map { "$it$it" }.joinToString("") else hex
                RgbaColor(
                    expanded.substring(0, 2).toInt(16),
                    expanded.substring(2, 4).toInt(16),
                    expanded.substring(4, 6).toInt(16)
                )
            }
        }
    }

    private fun alignment(value: String?): Layout.Alignment = when (value?.lowercase(Locale.ROOT)) {
        "center" -> Layout.Alignment.ALIGN_CENTER
        "right", "end" -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_NORMAL
    }

    private data class Edges(val top: Int, val right: Int, val bottom: Int, val left: Int)

    companion object {
        private const val MAX_DEPTH = 256
        private const val MAX_LAYOUT_NODES = 10_000
        private const val MAX_TEXT_CHARS = 65_536
        private const val MAX_TAG_NAME_LENGTH = 128
        private const val MAX_ATTRIBUTES_PER_NODE = 128
        private const val MAX_ATTRIBUTE_NAME_LENGTH = 128
        private const val MAX_ATTRIBUTE_VALUE_LENGTH = 4_096
        private const val MAX_ATTRIBUTE_CHARS = 65_536L
        private const val MAX_TEXT_LINES = 8_192
        private const val MAX_LAYOUT_COORDINATE = 1_000_000
        private const val DEFAULT_FONT_SIZE = 16
        private const val MIN_FONT_SIZE = 6
        private const val MAX_FONT_SIZE = 96
        private val INLINE_TAGS = setOf("a", "abbr", "b", "em", "i", "label", "small", "span", "strong", "sub", "sup")
        private val DEFAULT_TEXT_COLOR = RgbaColor(0, 0, 0)
    }
}
