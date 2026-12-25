package com.rain.browser.engine.renderer

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rain.browser.engine.renderer.singto.B5LayoutEngine
import com.rain.browser.engine.renderer.singto.B5PageRenderer
import com.rain.browser.engine.renderer.singto.B5Viewport
import com.rain.browser.engine.webplatform.HtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class B5LayoutEngineInstrumentationTest {
    @Test
    fun android16ViewportResizeReflowsThaiAndMixedUnicodeText() {
        val text = "ภาษาไทยทดสอบการจัดบรรทัด English 123 漢字"
        val document = HtmlParser().parse("<html><body><p>$text</p></body></html>")
        val engine = B5LayoutEngine()
        val wide = engine.layout(document, viewport = B5Viewport(180, 480))
        val narrow = engine.layout(document, viewport = B5Viewport(96, 480))

        val (wideFrame, narrowFrame) = B5PageRenderer().use { renderer ->
            renderer.render(wide) to renderer.render(narrow)
        }
        val expectedText = text.filterNot(Char::isWhitespace)

        assertTrue("Narrow viewport should produce more lines", narrow.textLines.size > wide.textLines.size)
        assertEquals(expectedText, wide.textLines.joinToString("") { it.text }.filterNot(Char::isWhitespace))
        assertEquals(expectedText, narrow.textLines.joinToString("") { it.text }.filterNot(Char::isWhitespace))
        assertEquals(180, wideFrame.width)
        assertEquals(96, narrowFrame.width)
        assertEquals(480, wideFrame.height)
        assertEquals(480, narrowFrame.height)
        assertTrue(narrowFrame.copyPixels().any { (it.toInt() and 0xff) != 0 })
    }

    @Test
    fun android16ScrollMovesRenderedContentWithoutChangingDocumentGeometry() {
        val document = HtmlParser().parse(
            "<html><body><p>Scroll target ภาษาไทย</p></body></html>"
        )
        val engine = B5LayoutEngine()
        val stylesheet = "p { background-color: #ffffff; padding: 8px; }"
        val initial = engine.layout(document, stylesheet, B5Viewport(160, 120))
        val scrolled = engine.layout(document, stylesheet, B5Viewport(160, 120, scrollY = 12))

        val (initialFrame, scrolledFrame) = B5PageRenderer().use { renderer ->
            renderer.render(initial) to renderer.render(scrolled)
        }
        val initialRect = (initial.toDisplayList().commands.first() as com.rain.browser.engine.renderer.singto.RasterCommand.FillRect).rect
        val scrolledRect = (scrolled.toDisplayList().commands.first() as com.rain.browser.engine.renderer.singto.RasterCommand.FillRect).rect

        assertEquals(initial.root.rect, scrolled.root.rect)
        assertEquals(initialRect.top - 12, scrolledRect.top)
        assertFalse("Scroll offset should change the rendered frame", initialFrame == scrolledFrame)
    }

    @Test
    fun android16ScalesCssPixelsIntoDevicePixelFrames() {
        val document = HtmlParser().parse("<html><body><p>Scale ภาษาไทย 😀</p></body></html>")
        val layout = B5LayoutEngine().layout(
            document,
            stylesheet = "p { width: 40px; height: 10px; background-color: #ff0000; }",
            viewport = B5Viewport(200, 100, deviceScaleFactor = 2.0f)
        )
        val frame = B5PageRenderer().use { it.render(layout) }

        assertEquals(200, frame.width)
        assertEquals(100, frame.height)
        assertTrue(frame.pixelAt(79, 19).contentEquals(intArrayOf(255, 0, 0, 255)))
        assertTrue(frame.pixelAt(80, 20).contentEquals(intArrayOf(0, 0, 0, 0)))
        assertEquals("Scaleภาษาไทย😀", layout.textLines.joinToString("") { it.text }.replace(" ", ""))
    }

    @Test
    fun android16OverflowHiddenClipsTextAndDescendantPaint() {
        val document = HtmlParser().parse(
            "<html><body><div><p>Clipped content</p></div></body></html>"
        )
        val layout = B5LayoutEngine().layout(
            document,
            stylesheet = "div { width: 50px; height: 10px; overflow: hidden; } p { height: 40px; background-color: #ff0000; }",
            viewport = B5Viewport(100, 80)
        )
        val frame = B5PageRenderer().use { it.render(layout) }

        assertTrue(frame.pixelAt(5, 9).contentEquals(intArrayOf(255, 0, 0, 255)))
        assertTrue(frame.pixelAt(5, 10).contentEquals(intArrayOf(0, 0, 0, 0)))
        assertTrue(layout.textLines.isNotEmpty())
        assertTrue(layout.textLines.all { it.clipRect?.bottom == 10 })
    }

    @Test
    fun android16PreservesCombiningAndSupplementaryUnicodeCharacters() {
        val text = "Cafe\u0301 😀 𐐷 ภาษาไทย"
        val document = HtmlParser().parse("<html><body><p>$text</p></body></html>")
        val layout = B5LayoutEngine().layout(document, viewport = B5Viewport(320, 120))
        val frame = B5PageRenderer().use { it.render(layout) }

        assertEquals(text, layout.textLines.joinToString("") { it.text }.trimEnd())
        assertEquals(320, frame.width)
        assertEquals(120, frame.height)
        assertTrue(frame.copyPixels().any { (it.toInt() and 0xff) != 0 })
    }

    @Test
    fun android16WrapsAndPreservesThaiAndMixedUnicodeText() {
        val text = "ภาษาไทยทดสอบการจัดบรรทัด English 123 漢字"
        val markup = "<html><body><main><p>$text</p></main></body></html>"
        val document = HtmlParser().parse(markup)
        val layout = B5LayoutEngine().layout(
            document = document,
            stylesheet = "main { padding: 8px; } p { font-size: 16px; color: #202020; }",
            viewport = B5Viewport(120, 480)
        )

        val frame = B5PageRenderer().use { it.render(layout) }
        val laidOutText = layout.textLines.joinToString("") { it.text }
            .filterNot(Char::isWhitespace)
        val expectedText = text.filterNot(Char::isWhitespace)

        assertEquals(120, frame.width)
        assertEquals(480, frame.height)
        assertTrue("Expected narrow Android viewport to wrap the paragraph", layout.textLines.size > 1)
        assertEquals(expectedText, laidOutText)
        assertTrue("Expected every line to fit 104px; actual=${layout.textLines.map { line -> "text=${line.text}, width=${line.width}, height=${line.height}, left=${line.left}" }}", layout.textLines.all { it.width <= 104 && it.height > 0 })
        assertTrue(frame.copyPixels().any { (it.toInt() and 0xff) != 0 })
    }
}
