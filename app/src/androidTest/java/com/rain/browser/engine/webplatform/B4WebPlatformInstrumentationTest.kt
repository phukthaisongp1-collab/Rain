package com.rain.browser.engine.webplatform

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class B4WebPlatformInstrumentationTest {
    @Test fun androidRuntimeDispatchesDomCaptureAndBubbleEvents() {
        val root = DomElement("root")
        val child = DomElement("child")
        root.appendChild(child)
        val order = mutableListOf<String>()

        root.addEventListener("rain-test", capture = true) { order += "capture" }
        child.addEventListener("rain-test") { order += "target" }
        root.addEventListener("rain-test") { order += "bubble" }

        child.dispatchEvent(DomEvent("rain-test", bubbles = true))
        assertEquals(listOf("capture", "target", "bubble"), order)
    }

    @Test fun androidRuntimeExecutesDeclaredWebPlatformFoundation() {
        val session = WebPlatformSession(1L)
        val document = session.parseDocument(
            "<title>Emulator</title><meta charset='utf-8'><main><p id='status' data-state='ready now'>ready</p></main>"
        )
        assertNotNull(document.documentElement)
        assertEquals("Emulator", document.head?.childNodes
            ?.filterIsInstance<DomElement>()?.first { it.tagName == "title" }?.textContent)
        assertNotNull(document.head?.childNodes
            ?.filterIsInstance<DomElement>()?.firstOrNull { it.tagName == "meta" })
        assertEquals("ready", document.getElementById("status")?.textContent)

        val rules = session.parseStylesheet(
            "main p { color: green } #status { display: block } [data-state='ready now'] { text-align: center }"
        )
        val style = session.computeStyle(document.getElementById("status")!!, rules)
        assertEquals("green", style["color"])
        assertEquals("block", style["display"])
        assertEquals("center", style["text-align"])

        val order = mutableListOf<String>()
        val loop = WebEventLoop()
        loop.queueTask {
            order += "task"
            loop.queueMicrotask { order += "microtask" }
        }
        loop.runNextTask()
        assertEquals(listOf("task", "microtask"), order)
        loop.close()
        session.close()
    }
}
