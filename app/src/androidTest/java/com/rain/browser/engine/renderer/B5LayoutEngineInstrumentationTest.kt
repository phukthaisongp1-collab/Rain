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
    fun android16ShapesThaiAndMixedUnicodeIntoAViewportFrame() {
        val markup = """
            <html><body>
              <main><h1>RAIN Browser</h1>
              <p>ภาษาไทยทดสอบการจัดบรรทัด English 123 漢字</p></main>
            </body></html>
        """.trimIndent()
        val document = HtmlParser().parse(markup)
        val layout = B5LayoutEngine().layout(
            document = document,
            stylesheet = "main { padding: 8px; } h1 { font-size: 24px; } p { font-size: 16px; color: #202020; }",
            viewport = B5Viewport(320, 480)
        )

        val frame = B5PageRenderer().render(layout)

        assertEquals(320, frame.width)
        assertEquals(480, frame.height)
        assertTrue(layout.textLines.size >= 2)
        assertTrue(layout.textLines.joinToString(" ") { it.text }.contains("ภาษา"))
        assertTrue(frame.copyPixels().any { (it.toInt() and 0xff) != 0 })
    }
}
