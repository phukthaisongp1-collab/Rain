package com.rain.browser.engine.renderer.singto

import android.text.TextPaint
import com.rain.browser.engine.webplatform.HtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class B5LayoutEngineTest {
    private val engine = B5LayoutEngine(textPaintFactory = { TextPaint() })

    @Test
    fun blockElementsProduceNestedGeometryAndPreserveDocumentOrder() {
        val document = HtmlParser().parse(
            "<html><body><div >" +
                "<p>First block</p><p>Second block</p></div></body></html>"
        )

        val result = engine.layout(document, stylesheet = "div { padding: 4px; background-color: #eeeeee; }", viewport = B5Viewport(320, 480))
        val div = result.root.children.single()

        assertEquals("div", div.tagName)
        assertEquals(4, div.contentRect.left)
        assertEquals(2, div.children.size)
        assertTrue(div.children[1].rect.top >= div.children[0].rect.bottom)
        assertEquals(RgbaColor(238, 238, 238), div.backgroundColor)
    }

    @Test
    fun displayNoneSubtreeDoesNotProduceLayoutOrText() {
        val document = HtmlParser().parse(
            "<html><body><div >hidden text</div><p>visible text</p></body></html>"
        )

        val result = engine.layout(document, stylesheet = "div { display: none; }", viewport = B5Viewport(240, 320))

        assertEquals(1, result.root.children.size)
        assertEquals("visible text", result.textLines.joinToString("") { it.text }.trim())
    }

    @Test
    fun stylesheetCascadeAppliesToNestedElements() {
        val document = HtmlParser().parse(
            "<html><body><main><p>Styled content</p></main></body></html>"
        )

        val result = engine.layout(
            document,
            stylesheet = "main { padding: 8px; } p { background-color: #123456; color: #ffffff; }",
            viewport = B5Viewport(300, 400)
        )

        val main = result.root.children.single()
        val paragraph = main.children.single()
        assertEquals(8, main.contentRect.left)
        assertEquals(RgbaColor(0x12, 0x34, 0x56), paragraph.backgroundColor)
        assertEquals(RgbaColor(255, 255, 255), result.textLines.single().color)
    }

    @Test
    fun layoutPreservesThaiAndMixedUnicodeText() {
        val text = "ภาษาไทยทดสอบการตัดบรรทัด English 123 漢字"
        val document = HtmlParser().parse("<html><body><p>$text</p></body></html>")

        val result = engine.layout(document, viewport = B5Viewport(90, 400))

        val laidOutText = result.textLines.joinToString("") { it.text }
            .filterNot(Char::isWhitespace)
        val expectedText = text.filterNot(Char::isWhitespace)
        assertEquals(expectedText, laidOutText)
        assertTrue(result.textLines.isNotEmpty())
        assertTrue(result.textLines.all { it.height > 0 && it.width >= 0 })
    }

    @Test
    fun displayListContainsBackgroundPaintCommands() {
        val document = HtmlParser().parse(
            "<html><body><div ></div></body></html>"
        )

        val displayList = engine.layout(document, stylesheet = "div { background-color: #ff0000; width: 80px; height: 30px; }", viewport = B5Viewport(100, 100)).toDisplayList()

        assertTrue(displayList.commands.any { it is RasterCommand.FillRect })
    }

    @Test
    fun pageRendererComposesBackgroundAndTextIntoImmutableFrame() {
        val document = HtmlParser().parse(
            "<html><body><p>RAIN ภาษาไทย</p></body></html>"
        )
        val layout = engine.layout(
            document,
            stylesheet = "p { background-color: #ffffff; color: #000000; padding: 4px; }",
            viewport = B5Viewport(240, 80)
        )
        val renderer = B5PageRenderer()

        val first = renderer.render(layout)
        val second = renderer.render(layout)

        assertEquals(240, first.width)
        assertEquals(80, first.height)
        assertEquals(first, second)
        assertTrue(first.copyPixels().any { (it.toInt() and 0xff) != 0 })
        assertTrue(first.pixelAt(2, 2).contentEquals(intArrayOf(255, 255, 255, 255)))
        assertTrue(first.pixelAt(5, 5).contentEquals(intArrayOf(255, 255, 255, 255)))
    }

    @Test
    fun borderShorthandProducesBorderPaintCommands() {
        val document = HtmlParser().parse("<html><body><div></div></body></html>")
        val result = engine.layout(
            document,
            stylesheet = "div { border: 2px solid #123456; height: 20px; }",
            viewport = B5Viewport(120, 80)
        )
        val box = result.root.children.single()

        assertEquals(2, box.borderWidth)
        assertEquals(RgbaColor(0x12, 0x34, 0x56), box.borderColor)
        assertTrue(result.toDisplayList().commands.size >= 4)
    }

    @Test
    fun scrollOffsetMovesBackgroundAndTextWithoutChangingDocumentGeometry() {
        val document = HtmlParser().parse("<html><body><p>Scroll target</p></body></html>")
        val unscrolled = engine.layout(
            document,
            stylesheet = "p { background-color: #ffffff; }",
            viewport = B5Viewport(180, 100)
        )
        val scrolled = engine.layout(
            document,
            stylesheet = "p { background-color: #ffffff; }",
            viewport = B5Viewport(180, 100, scrollY = 12)
        )

        assertEquals(unscrolled.root.rect, scrolled.root.rect)
        assertEquals(unscrolled.textLines.single().baseline, scrolled.textLines.single().baseline)
        val unscrolledRect = (unscrolled.toDisplayList().commands.first() as RasterCommand.FillRect).rect
        val scrolledRect = (scrolled.toDisplayList().commands.first() as RasterCommand.FillRect).rect
        assertEquals(unscrolledRect.top - 12, scrolledRect.top)
    }

    @Test
    fun blockMarginsStayOutsideBorderBoxAndSeparateSiblings() {
        val document = HtmlParser().parse(
            "<html><body><p></p><p></p></body></html>"
        )
        val result = engine.layout(
            document,
            stylesheet = "p { margin: 10px 0 6px 0; height: 10px; }",
            viewport = B5Viewport(240, 1)
        )

        val first = result.root.children[0]
        val second = result.root.children[1]
        assertEquals(10, first.rect.top)
        assertEquals(20, first.rect.bottom)
        assertEquals(36, second.rect.top)
        assertEquals(52, result.contentHeight)
    }

    @Test
    fun layoutRejectsDocumentsExceedingNodeLimit() {
        val markup = buildString {
            append("<html><body>")
            repeat(10_001) { append("<span>x</span>") }
            append("</body></html>")
        }
        val document = HtmlParser().parse(markup)

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, viewport = B5Viewport(240, 320))
        }
    }

    @Test
    fun layoutRejectsTextExceedingCharacterLimit() {
        val text = "a".repeat(65_537)
        val document = HtmlParser().parse("<html><body><p>$text</p></body></html>")

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, viewport = B5Viewport(240, 320))
        }
    }

    @Test
    fun layoutRejectsCssLengthsBeyondCoordinateLimit() {
        val document = HtmlParser().parse("<html><body><p>bounded</p></body></html>")

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(
                document,
                stylesheet = "p { height: 1000001px; }",
                viewport = B5Viewport(240, 320)
            )
        }
    }

    @Test
    fun layoutRejectsStylesheetsExceedingCssRuleLimit() {
        val document = HtmlParser().parse("<html><body><p>bounded</p></body></html>")
        val stylesheet = buildString {
            repeat(4097) { append("p { color: red; }") }
        }

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, stylesheet = stylesheet, viewport = B5Viewport(240, 320))
        }
    }

    @Test
    fun layoutPreservesCombiningAndSupplementaryUnicodeCharacters() {
        val text = "Cafe\u0301 😀 𐐷 ภาษาไทย"
        val document = HtmlParser().parse("<html><body><p>$text</p></body></html>")

        val result = engine.layout(document, viewport = B5Viewport(320, 120))

        assertEquals(text, result.textLines.joinToString("") { it.text }.trimEnd())
    }

    @Test
    fun childWidthUsesParentContentBoxAsContainingBlock() {
        val document = HtmlParser().parse("<html><body><main><p>child</p></main></body></html>")
        val result = engine.layout(
            document,
            stylesheet = "main { width: 120px; padding: 10px; } p { height: 10px; }",
            viewport = B5Viewport(300, 200)
        )
        val main = result.root.children.single()
        val paragraph = main.children.single()

        assertEquals(140, main.rect.right - main.rect.left)
        assertEquals(120, paragraph.rect.right - paragraph.rect.left)
        assertEquals(main.contentRect.left, paragraph.rect.left)
    }

    @Test
    fun deviceScaleFactorConvertsCssPixelsToOutputPixels() {
        val document = HtmlParser().parse("<html><body><p>scaled</p></body></html>")
        val layout = engine.layout(
            document,
            stylesheet = "p { width: 40px; height: 10px; background-color: #ff0000; }",
            viewport = B5Viewport(200, 100, deviceScaleFactor = 2.0f)
        )
        val fill = layout.toDisplayList().commands.single() as RasterCommand.FillRect

        assertEquals(80, fill.rect.right)
        assertEquals(20, fill.rect.bottom)
        assertEquals(16.0f, layout.textLines.single().textSizePx, 0.01f)
        assertEquals(200, B5PageRenderer().render(layout).width)
    }

    @Test
    fun displayListRejectsMoreThanCodecCommandLimit() {
        val markup = buildString {
            append("<html><body>")
            repeat(257) { append("<div></div>") }
            append("</body></html>")
        }
        val document = HtmlParser().parse(markup)
        val layout = engine.layout(
            document,
            stylesheet = "div { background-color: #ff0000; width: 1px; height: 1px; }",
            viewport = B5Viewport(320, 480)
        )

        assertThrows(IllegalArgumentException::class.java) {
            layout.toDisplayList()
        }
    }

    @Test
    fun overflowHiddenClipsDescendantBackgroundAndText() {
        val document = HtmlParser().parse(
            "<html><body><div><p>Text beyond the clipping edge</p></div></body></html>"
        )
        val layout = engine.layout(
            document,
            stylesheet = "div { width: 50px; height: 10px; overflow: hidden; } p { height: 40px; background-color: #ff0000; }",
            viewport = B5Viewport(100, 80)
        )
        val fill = layout.toDisplayList().commands.single() as RasterCommand.FillRect

        assertEquals(10, fill.rect.bottom)
        assertEquals(10, layout.textLines.single().clipRect?.bottom)
    }

    @Test
    fun overflowVisibleDoesNotClipDescendants() {
        val document = HtmlParser().parse(
            "<html><body><div><p>Visible overflow</p></div></body></html>"
        )
        val layout = engine.layout(
            document,
            stylesheet = "div { width: 50px; height: 10px; overflow: visible; } p { height: 40px; background-color: #ff0000; }",
            viewport = B5Viewport(100, 80)
        )
        val fill = layout.toDisplayList().commands.single() as RasterCommand.FillRect

        assertEquals(40, fill.rect.bottom)
        assertEquals(null, layout.textLines.single().clipRect)
    }

    @Test
    fun unsupportedOverflowModesFailClosed() {
        val document = HtmlParser().parse("<html><body><div>content</div></body></html>")

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(
                document,
                stylesheet = "div { overflow: auto; }",
                viewport = B5Viewport(100, 80)
            )
        }
    }

    @Test
    fun layoutResultIsDetachedFromLaterDomMutations() {
        val document = HtmlParser().parse("<html><body><p>original snapshot</p></body></html>")
        val layout = engine.layout(document, viewport = B5Viewport(240, 120))

        document.body!!.textContent = "mutated after layout"

        assertEquals("original snapshot", layout.textLines.joinToString("") { it.text }.trim())
    }

    @Test
    fun viewportRejectsInvalidDeviceScaleFactors() {
        assertThrows(IllegalArgumentException::class.java) {
            B5Viewport(100, 100, deviceScaleFactor = Float.NaN)
        }
        assertThrows(IllegalArgumentException::class.java) {
            B5Viewport(100, 100, deviceScaleFactor = 4.1f)
        }
    }

    @Test
    fun layoutRejectsDomMetadataBeyondSnapshotBounds() {
        val document = com.rain.browser.engine.webplatform.DomDocument()
        val html = document.createElement("html")
        val body = document.createElement("body")
        val element = document.createElement("div")
        repeat(129) { element.setAttribute("data-$it", "value") }
        body.appendChild(element)
        html.appendChild(body)
        document.appendChild(html)

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, viewport = B5Viewport(240, 320))
        }
    }

    @Test
    fun viewportRejectsFramesBeyondRendererByteLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            B5Viewport(4096, 4096)
        }
    }

    @Test
    fun layoutRejectsExcessiveCssDeclarationsAndSelectors() {
        val document = HtmlParser().parse("<html><body><p>bounded</p></body></html>")
        val declarationStylesheet = "p {" + "color: red;".repeat(16_385) + "}"
        val selectorStylesheet = "p,".repeat(256) + "p { color: red; }"

        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, stylesheet = declarationStylesheet, viewport = B5Viewport(240, 320))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, stylesheet = selectorStylesheet, viewport = B5Viewport(240, 320))
        }
    }

    @Test
    fun viewportAndLayoutDepthAreBounded() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            B5Viewport(0, 100)
        }
        val deepMarkup = buildString {
            repeat(258) { append("<div>") }
            append("depth")
            repeat(258) { append("</div>") }
        }
        val document = HtmlParser().parse("<html><body>$deepMarkup</body></html>")
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            engine.layout(document, viewport = B5Viewport(200, 200))
        }
    }

    @Test
    fun pageRendererTilesTallTextOverlaysAcrossTheTileBoundary() {
        val viewport = B5Viewport(width = 320, height = 512)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 320, 512),
            contentRect = RasterRect(0, 0, 320, 512),
            backgroundColor = RgbaColor(255, 255, 255),
            borderColor = null,
            borderWidth = 0
        )
        val textLines = (0 until 40).map { index ->
            B5TextLine(
                text = "Tile line $index",
                left = 8,
                baseline = 16 + index * 12,
                width = 120,
                height = 12,
                color = RgbaColor(0, 0, 0),
                textSizePx = 12f,
                typefaceName = "sans-serif",
                bold = false
            )
        }
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = textLines,
            contentHeight = 512
        )

        val frame = B5PageRenderer().render(layout)
        val pixels = frame.copyPixels()

        fun hasDarkPixelInRows(startY: Int, endY: Int): Boolean {
            for (y in startY until endY) {
                for (x in 0 until frame.width) {
                    val offset = y * frame.strideBytes + x * CpuSoftwareRasterizer.BYTES_PER_PIXEL
                    if ((pixels[offset].toInt() and 0xFF) < 220) return true
                }
            }
            return false
        }

        assertTrue("Text was not painted in the upper tile", hasDarkPixelInRows(0, 256))
        assertTrue("Text was not painted in the lower tile", hasDarkPixelInRows(256, 512))
    }



    @Test
    fun pageRendererRejectsBaseFramesWithMismatchedViewportDimensions() {
        val viewport = B5Viewport(width = 320, height = 512)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 320, 512),
            contentRect = RasterRect(0, 0, 320, 512),
            backgroundColor = null,
            borderColor = null,
            borderWidth = 0
        )
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = emptyList(),
            contentHeight = 512
        )
        val wrongFrame = CpuSoftwareRasterizer().rasterize(
            width = 16,
            height = 16,
            displayList = DisplayList.Builder().build()
        )

        assertThrows(IllegalArgumentException::class.java) {
            B5PageRenderer().compositeTextOverlay(layout, wrongFrame)
        }
    }


}
