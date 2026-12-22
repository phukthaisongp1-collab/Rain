package com.rain.browser.engine.webplatform

import org.junit.Assert.*
import org.junit.Test

class B4WebPlatformTest {
    @Test fun tokenizerHandlesTagsAttributesCommentsAndCharacterReferences() {
        val tokens = HtmlTokenizer().tokenize("""<p ID='x' title="a &amp; b">A &lt; B<!--note--></p>""")
        assertTrue(tokens.first() is HtmlToken.StartTag)
        val start = tokens.first() as HtmlToken.StartTag
        assertEquals("p", start.name)
        assertEquals("x", start.attributes["id"])
        assertEquals("a & b", start.attributes["title"])
        assertEquals("A < B", (tokens[1] as HtmlToken.Text).value)
        assertTrue(tokens[2] is HtmlToken.Comment)
    }

    @Test fun tokenizerRecoversFromUnterminatedTagAndEnforcesInputLimit() {
        assertEquals("plain <div", (HtmlTokenizer().tokenize("plain <div").single() as HtmlToken.Text).value)
        try {
            HtmlTokenizer(maxInputLength = 3).tokenize("1234")
            fail("Expected bounded-input rejection")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun parserBuildsImpliedDocumentAndRecoversBasicParagraphNesting() {
        val document = HtmlParser().parse("<title>Demo</title><p id='first'>A &amp; B<p class='second'>C")
        assertNotNull(document.documentElement)
        assertNotNull(document.head)
        assertNotNull(document.body)
        assertEquals("Demo", document.head!!.textContent)
        assertEquals("A & B", document.getElementById("first")!!.textContent)
        assertEquals("C", document.getElementsByClassName("second").single().textContent)
        assertEquals(2, document.getElementsByTagName("p").size)
    }

    @Test fun domMaintainsParentLinksAndRejectsCycles() {
        val document = DomDocument()
        val root = document.createElement("div")
        val child = document.createElement("span")
        document.appendChild(root)
        root.appendChild(child)
        assertSame(root, child.parent)
        try {
            child.appendChild(root)
            fail("Expected hierarchy rejection")
        } catch (_: IllegalArgumentException) { }
        root.removeChild(child)
        assertNull(child.parent)
    }

    @Test fun cssCascadeUsesSpecificityOrderAndInheritance() {
        val document = DomDocument()
        val parent = document.createElement("main")
        val element = document.createElement("p")
        element.setAttribute("id", "target")
        element.setAttribute("class", "note")
        document.appendChild(parent)
        parent.appendChild(element)
        val rules = CssParser().parse("p { color: red; display: block } .note { color: blue } #target { color: green }")
        val computed = CssStyleEngine().compute(element, rules, mapOf("font-size" to "16px"))
        assertEquals("green", computed["color"])
        assertEquals("block", computed["display"])
        assertEquals("16px", computed["font-size"])
    }

    @Test fun cssSelectorSupportsDescendantAndRejectsUnsupportedChildCombinator() {
        val document = DomDocument()
        val parent = document.createElement("main")
        val child = document.createElement("p")
        document.appendChild(parent)
        parent.appendChild(child)
        val engine = CssStyleEngine()
        assertEquals("red", engine.compute(child, CssParser().parse("main p { color: red }"))["color"])
        assertNull(engine.compute(child, CssParser().parse("main > p { color: blue }"))["color"])
    }

    @Test fun eventTargetSupportsOnceAndCancellation() {
        val target = DomEventTarget()
        var calls = 0
        target.addEventListener("submit", once = true) { calls++ }
        val event = DomEvent("submit", cancelable = true)
        target.addEventListener("submit") { it.preventDefault() }
        assertFalse(target.dispatchEvent(event))
        assertTrue(target.dispatchEvent(DomEvent("submit")))
        assertEquals(3, calls + 1) // first listener runs once; second listener runs on both dispatches
    }

    @Test fun eventLoopRunsTasksThenMicrotasksAndHonorsTimerCancellation() {
        val loop = WebEventLoop()
        val order = mutableListOf<String>()
        loop.queueTask {
            order += "task"
            loop.queueMicrotask { order += "microtask" }
        }
        val cancelled = loop.setTimeout(1) { order += "cancelled" }
        loop.clearTimeout(cancelled)
        loop.setTimeout(2) { order += "timer" }
        assertTrue(loop.runNextTask())
        assertEquals(listOf("task", "microtask"), order)
        loop.advanceTimeBy(2)
        assertTrue(loop.runNextTask())
        assertEquals(listOf("task", "microtask", "timer"), order)
        loop.close()
    }

    @Test fun resourceRequestsRejectUnsafeSchemesStaleGenerationsAndCredentials() {
        fun request(url: String, generation: Long = 7L) =
            ResourceRequest("r1", generation, url, ResourceKind.IMAGE)
        assertNull(ResourceRequestValidator.validate(request("https://example.com/a.png"), 7L))
        assertEquals(ResourceValidationError.UNSAFE_SCHEME,
            ResourceRequestValidator.validate(request("file:///etc/passwd"), 7L))
        assertEquals(ResourceValidationError.INVALID_GENERATION,
            ResourceRequestValidator.validate(request("https://example.com", 6L), 7L))
        assertEquals(ResourceValidationError.CREDENTIALS_FORBIDDEN,
            ResourceRequestValidator.validate(request("https://user:pass@example.com"), 7L))
    }
}
