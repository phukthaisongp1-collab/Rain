package com.rain.browser.browser.engine.layout

import android.graphics.Color
import com.rain.browser.browser.engine.css.CssParser
import com.rain.browser.browser.engine.css.CssStyleEngine
import com.rain.browser.browser.engine.html.HtmlDocument
import com.rain.browser.browser.engine.html.HtmlElement
import com.rain.browser.browser.engine.html.HtmlText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LayoutEngineTest {

    @Test
    fun laysOutBlockContentAndProducesTextDisplayCommands() {
        val document = documentWithText("A simple RAIN page")
        val css = CssParser().parseStylesheet("div { display: block; font-size: 18px; color: #123456; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(
            document,
            LayoutViewport(widthPx = 320, heightPx = 240),
        )

        assertTrue(result.documentBounds.height > 0f)
        val text = result.commands.filterIsInstance<DisplayCommand.DrawText>()
        assertTrue(text.isNotEmpty())
        assertEquals("#123456", String.format("#%06X", 0xFFFFFF and text.first().run.color))
    }

    @Test
    fun wrapsThaiTextAtGraphemeBoundariesWithoutDroppingCharacters() {
        val thai = "ภาษาไทยทดสอบการตัดบรรทัด"
        val document = documentWithText(thai)
        val css = CssParser().parseStylesheet("div { display: block; font-size: 20px; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(
            document,
            LayoutViewport(widthPx = 58, heightPx = 400),
        )
        val runs = result.commands.filterIsInstance<DisplayCommand.DrawText>().map { it.run }
        assertTrue(runs.isNotEmpty())
        assertEquals(thai, runs.joinToString(separator = "") { it.text })
        assertTrue(runs.map { it.baseline }.distinct().size > 1)
    }

    @Test
    fun softwareRasterizerProducesViewportSizedArgbBitmap() {
        val document = documentWithText("RAIN")
        val css = CssParser().parseStylesheet("div { display: block; color: red; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(
            document,
            LayoutViewport(widthPx = 160, heightPx = 90),
        )
        val bitmap = SoftwareRasterizer().rasterize(result)
        try {
            assertEquals(160, bitmap.width)
            assertEquals(90, bitmap.height)
            assertEquals(Color.WHITE, bitmap.getPixel(159, 89))
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun rejectsViewportAndRasterBudgetsBeforeLargeAllocation() {
        assertThrows(IllegalArgumentException::class.java) {
            LayoutViewport(widthPx = 5000, heightPx = 100)
        }
        val document = documentWithText("Budget")
        val css = CssParser().parseStylesheet("")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(
            document,
            LayoutViewport(widthPx = 100, heightPx = 100),
        )
        val rasterizer = SoftwareRasterizer(maxFrameBytes = 1024)
        assertThrows(LayoutException::class.java) { rasterizer.rasterize(result) }
    }

    @Test
    fun rejectsDomNodeBudgetOverflow() {
        val document = documentWithText("one")
        val body = document.documentElement!!
        body.appendChild(HtmlElement("span").apply { appendChild(HtmlText("two")) })
        val engine = LayoutEngine(CssStyleEngine(emptyList()), maxNodes = 2)
        assertThrows(LayoutException::class.java) {
            engine.layout(document, LayoutViewport(100, 100))
        }
    }

    @Test
    fun rejectsViewportWhosePixelBufferExceedsFrameBudget() {
        assertThrows(IllegalArgumentException::class.java) {
            LayoutViewport(widthPx = 4096, heightPx = 4096)
        }
    }

    @Test
    fun countsEachDomNodeOnlyOnce() {
        val document = documentWithText("one")
        val body = document.documentElement!!
        body.appendChild(HtmlElement("span").apply { appendChild(HtmlText("two")) })
        val result = LayoutEngine(CssStyleEngine(emptyList()), maxNodes = 5).layout(
            document,
            LayoutViewport(100, 100),
        )
        assertTrue(result.commands.isNotEmpty())
    }

    @Test
    fun preservesNestedInlineStylesAndSkipsNonRenderedDescendants() {
        val document = documentWithText("")
        val div = document.documentElement!!.children.single() as HtmlElement
        val span = HtmlElement("span")
        val strong = HtmlElement("strong")
        strong.appendChild(HtmlText("visible"))
        span.appendChild(strong)
        span.appendChild(HtmlElement("script").apply { appendChild(HtmlText("must-not-render")) })
        div.appendChild(span)
        val css = CssParser().parseStylesheet("strong { color: red; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(document, LayoutViewport(200, 100))
        val runs = result.commands.filterIsInstance<DisplayCommand.DrawText>().map { it.run }
        assertEquals("visible", runs.joinToString("") { it.text })
        assertEquals(Color.RED, runs.single().color)
    }

    @Test
    fun explicitInlineDisplayOverridesSemanticBlockDefault() {
        val document = documentWithText("inline block")
        val css = CssParser().parseStylesheet("div { display: inline; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(document, LayoutViewport(200, 100))
        val runs = result.commands.filterIsInstance<DisplayCommand.DrawText>()
        assertEquals("inline block", runs.joinToString("") { it.run.text })
    }

    @Test
    fun visibilityHiddenPreservesLayoutGeometryButSuppressesTextPainting() {
        val document = documentWithText("hidden")
        val css = CssParser().parseStylesheet("div { visibility: hidden; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(document, LayoutViewport(200, 100))
        assertTrue(result.documentBounds.height > 0f)
        assertTrue(result.commands.none { it is DisplayCommand.DrawText })
    }

    @Test
    fun pixelGoldenPreservesSolidBackgroundAndCanvasPixels() {
        val document = documentWithText("GOLDEN")
        val css = CssParser().parseStylesheet("div { background-color: #FF0000; }")
        val result = LayoutEngine(CssStyleEngine(listOf(css))).layout(
            document,
            LayoutViewport(widthPx = 64, heightPx = 48),
        )
        val bitmap = SoftwareRasterizer().rasterize(result)
        try {
            assertEquals(Color.RED, bitmap.getPixel(0, 0))
            assertEquals(Color.WHITE, bitmap.getPixel(63, 47))
            assertEquals(64, bitmap.width)
            assertEquals(48, bitmap.height)
        } finally {
            bitmap.recycle()
        }
    }

    private fun documentWithText(value: String): HtmlDocument {
        val document = HtmlDocument()
        val html = HtmlElement("html")
        val div = HtmlElement("div")
        div.appendChild(HtmlText(value))
        html.appendChild(div)
        document.appendChild(html)
        return document
    }
}
