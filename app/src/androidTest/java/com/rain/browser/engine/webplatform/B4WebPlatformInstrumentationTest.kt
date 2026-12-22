package com.rain.browser.engine.webplatform

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class B4WebPlatformInstrumentationTest {
    @Test fun androidRuntimeExecutesDeclaredWebPlatformFoundation() {
        val session = WebPlatformSession(1L)
        val document = session.parseDocument("<title>Emulator</title><main><p id='status'>ready</p></main>")
        assertNotNull(document.documentElement)
        assertEquals("Emulator", document.head?.textContent)
        assertEquals("ready", document.getElementById("status")?.textContent)

        val rules = session.parseStylesheet("main p { color: green } #status { display: block }")
        val style = session.computeStyle(document.getElementById("status")!!, rules)
        assertEquals("green", style["color"])
        assertEquals("block", style["display"])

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
