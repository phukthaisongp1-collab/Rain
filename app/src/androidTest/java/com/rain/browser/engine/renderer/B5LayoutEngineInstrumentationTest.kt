package com.rain.browser.engine.renderer

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rain.browser.engine.renderer.singto.B5LayoutEngine
import com.rain.browser.engine.renderer.singto.B5PageRenderer
import com.rain.browser.engine.renderer.singto.B5Viewport
import com.rain.browser.engine.webplatform.HtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class B5LayoutEngineInstrumentationTest {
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

        val frame = B5PageRenderer().render(layout)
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
