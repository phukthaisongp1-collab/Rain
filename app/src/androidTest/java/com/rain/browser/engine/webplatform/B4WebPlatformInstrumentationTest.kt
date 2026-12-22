package com.rain.browser.engine.webplatform

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONTokener
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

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

    @Test @SuppressLint("SetJavaScriptEnabled") fun htmlParserMatchesPlatformParserForDeclaredSubset() {
        val html = "<title>Alpha &amp; Beta</title><meta charset='utf-8'><p>First &amp; one<p>Second" +
            "<div id='slash'/>before<span id='slash-child'>inside</span><br id='slash-break'/>after"
        val rainDocument = HtmlParser().parse(html)
        val title = rainDocument.head!!.childNodes.filterIsInstance<DomElement>()
            .first { it.tagName == "title" }.textContent
        val hasMeta = rainDocument.head!!.childNodes.filterIsInstance<DomElement>()
            .any { it.tagName == "meta" && it.hasAttribute("charset") }
        val paragraphs = rainDocument.getElementsByTagName("p").map { it.textContent }
        val slashContainer = rainDocument.getElementById("slash")!!
        val slashChild = rainDocument.getElementById("slash-child")!!
        val slashBreak = rainDocument.getElementById("slash-break")!!
        val expected = listOf(
            title,
            hasMeta.toString(),
            paragraphs.size.toString(),
            paragraphs.joinToString(","),
            slashContainer.textContent,
            (slashChild.parent === slashContainer).toString(),
            slashBreak.childNodes.size.toString()
        ).joinToString("|")

        assertMatchesPlatformParser(
            html,
            expected,
            "(function(){var p=Array.prototype.map.call(document.querySelectorAll('p'),function(e){return e.textContent;});" +
                "var d=document.getElementById('slash');return document.title+'|'+(document.head.querySelector('meta[charset]')!==null)+'|'+" +
                "p.length+'|'+p.join(',')+'|'+d.textContent+'|'+(document.getElementById('slash-child').parentElement===d)+'|'+" +
                "document.getElementById('slash-break').childNodes.length;})()"
        )
    }

    @Test @SuppressLint("SetJavaScriptEnabled") fun htmlParserMatchesPlatformListAndTableRecovery() {
        val html = "<ul><li id='one'>One<li id='two'>Two<ul><li id='nested'>Nested</ul>" +
            "<li id='three'>Three</ul><table><tr><td>A<td>B<tr><td>C</table>"
        val document = HtmlParser().parse(html)
        val listText = document.getElementsByTagName("li").joinToString(",") { it.textContent }
        val rowText = document.getElementsByTagName("tr").joinToString(",") { it.textContent }
        val cellCount = document.getElementsByTagName("td").size
        val expected = listOf(listText, rowText, cellCount.toString()).joinToString("|")

        assertMatchesPlatformParser(
            html,
            expected,
            "(function(){var l=Array.prototype.map.call(document.querySelectorAll('li'),function(e){return e.textContent;});" +
                "var r=Array.prototype.map.call(document.querySelectorAll('table tr'),function(e){return e.textContent;});" +
                "return l.join(',')+'|'+r.join(',')+'|'+document.querySelectorAll('table td').length;})()"
        )
    }

    @Test @SuppressLint("SetJavaScriptEnabled") fun htmlParserMatchesPlatformMalformedParagraphAndCommentRecovery() {
        val html = "<p id='first'>one<p id='second'>two<div id='block'>three</div><!--unfinished"
        val document = HtmlParser().parse(html)
        val paragraphs = document.getElementsByTagName("p").joinToString(",") { it.textContent }
        val blockText = document.getElementById("block")!!.textContent
        val commentText = document.descendants().filterIsInstance<DomComment>().single().data
        val expected = listOf(paragraphs, blockText, commentText).joinToString("|")

        assertMatchesPlatformParser(
            html,
            expected,
            "(function(){var p=Array.prototype.map.call(document.querySelectorAll('p'),function(e){return e.textContent;});" +
                "var w=document.createTreeWalker(document,NodeFilter.SHOW_COMMENT);var c=w.nextNode();" +
                "return p.join(',')+'|'+document.getElementById('block').textContent+'|'+(c?c.data:'');})()"
        )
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

    @SuppressLint("SetJavaScriptEnabled")
    private fun assertMatchesPlatformParser(html: String, expected: String, script: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val latch = CountDownLatch(1)
        val actual = AtomicReference<String?>()
        lateinit var webView: WebView

        instrumentation.runOnMainSync {
            webView = WebView(instrumentation.targetContext)
            webView.settings.javaScriptEnabled = true
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    view?.evaluateJavascript(script) { value ->
                        actual.set(value?.let { JSONTokener(it).nextValue() as? String })
                        latch.countDown()
                    } ?: latch.countDown()
                }
            }
            webView.loadDataWithBaseURL("https://rain.test/", html, "text/html", "UTF-8", null)
        }

        try {
            assertTrue("Platform HTML parser did not complete", latch.await(15, TimeUnit.SECONDS))
            assertEquals(expected, actual.get())
        } finally {
            instrumentation.runOnMainSync { webView.destroy() }
        }
    }
}
