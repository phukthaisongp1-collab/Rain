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
        val tokenizer = HtmlTokenizer()
        assertEquals("plain <div", (tokenizer.tokenize("plain <div").single() as HtmlToken.Text).value)
        assertEquals("</section", (tokenizer.tokenize("</section").single() as HtmlToken.Text).value)
        try {
            HtmlTokenizer(maxInputLength = 3).tokenize("1234")
            fail("Expected bounded-input rejection")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun tokenizerKeepsFirstDuplicateAttributeAndDecodesUnquotedAndNumericValues() {
        val tokens = HtmlTokenizer().tokenize("<DIV ID='first' id='second' data=plain face='&#x1F600;'><!--unfinished")
        val start = tokens.first() as HtmlToken.StartTag

        assertEquals("div", start.name)
        assertEquals("first", start.attributes["id"])
        assertEquals("plain", start.attributes["data"])
        assertEquals("😀", start.attributes["face"])
        assertEquals("unfinished", (tokens.last() as HtmlToken.Comment).value)
    }

    @Test fun tokenizerKeepsRawTextWhenNonVoidTagUsesSelfClosingSyntax() {
        val tokens = HtmlTokenizer().tokenize("<script/>if (a < b) run()</script><p>after</p>")

        assertEquals(true, (tokens[0] as HtmlToken.StartTag).selfClosing)
        assertEquals("if (a < b) run()", (tokens[1] as HtmlToken.Text).value)
        assertEquals("script", (tokens[2] as HtmlToken.EndTag).name)
        assertEquals("p", (tokens[3] as HtmlToken.StartTag).name)
    }

    @Test fun parserIgnoresSelfClosingFlagOnNonVoidElementsAndKeepsVoidElementsClosed() {
        val document = HtmlParser().parse(
            "<div id='container'/>before<span>inside</span><br id='break'/>after"
        )
        val container = document.getElementById("container")!!
        val span = document.getElementsByTagName("span").single()
        val lineBreak = document.getElementById("break")!!

        assertEquals("beforeinsideafter", container.textContent)
        assertSame(container, span.parent)
        assertSame(container, lineBreak.parent)
        assertTrue(lineBreak.childNodes.isEmpty())
        assertEquals("after", container.childNodes.last().textContent)
    }

    @Test fun tokenizerPreservesSlashInUnquotedAttributeValuesAndRecognizesSelfClosingAfterQuotedValues() {
        val unquoted = HtmlTokenizer().tokenize("<img src=https://rain.test/image/>")
            .first() as HtmlToken.StartTag
        val quoted = HtmlTokenizer().tokenize("<img src='https://rain.test/image/'/>")
            .first() as HtmlToken.StartTag
        val separated = HtmlTokenizer().tokenize("<img src=https://rain.test/image/ />")
            .first() as HtmlToken.StartTag

        assertEquals("https://rain.test/image/", unquoted.attributes["src"])
        assertFalse(unquoted.selfClosing)
        assertEquals("https://rain.test/image/", quoted.attributes["src"])
        assertTrue(quoted.selfClosing)
        assertEquals("https://rain.test/image/", separated.attributes["src"])
        assertTrue(separated.selfClosing)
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

    @Test fun parserKeepsHeadElementsAfterTitleAndClosesNestedParagraphBeforeBlock() {
        val document = HtmlParser().parse(
            "<title>Demo</title><meta charset='utf-8'><style>p { color: red }</style><p><span>one<div>two</div>"
        )

        assertEquals(listOf("title", "meta", "style"), document.head!!.childNodes
            .filterIsInstance<DomElement>().map { it.tagName })
        assertEquals("p { color: red }", document.head!!.childNodes
            .filterIsInstance<DomElement>().first { it.tagName == "style" }.textContent)
        val paragraph = document.getElementsByTagName("p").single()
        val block = document.getElementsByTagName("div").single()
        assertEquals("one", paragraph.textContent)
        assertEquals("two", block.textContent)
        assertSame(document.body, block.parent)
    }

    @Test fun parserPreservesNestedListsAndClosesSiblingListItems() {
        val document = HtmlParser().parse(
            "<ul><li id='outer'>outer<ul><li id='inner'>inner</li></ul><li id='second'>second</ul>"
        )
        val outer = document.getElementById("outer")!!
        val inner = document.getElementById("inner")!!
        val second = document.getElementById("second")!!
        val outerList = document.getElementsByTagName("ul").first()!!
        val nestedList = document.getElementsByTagName("ul").last()!!

        assertSame(outerList, outer.parent)
        assertSame(nestedList, inner.parent)
        assertSame(outerList, second.parent)
        assertEquals("outerinner", outer.textContent)
        assertEquals("second", second.textContent)
    }

    @Test fun parserTreatsTitleAndTextareaAsRcdata() {
        val document = HtmlParser().parse(
            "<title>First &amp; <b>second</b></title><textarea>1 &lt; 2</textarea>"
        )
        val title = document.head!!.childNodes.filterIsInstance<DomElement>().first { it.tagName == "title" }
        val textarea = document.getElementsByTagName("textarea").single()

        assertEquals("First & <b>second</b>", title.textContent)
        assertEquals("1 < 2", textarea.textContent)
        assertTrue(document.getElementsByTagName("b").isEmpty())
    }

    @Test fun parserMalformedInputCorpusRecoversAndHonorsNodeBudget() {
        val corpus = listOf(
            "<p id='first'>one<p id='second'>two",
            "<ul><li>one<li>two</ul>",
            "<table><tr><td>one<td>two</table>",
            "<div title='unterminated>text",
            "<!--unterminated",
            "<p>1 &amp; 2</p><img src=x>"
        )
        corpus.forEach { html ->
            val document = HtmlParser().parse(html)
            assertNotNull(document.documentElement)
            assertNotNull(document.head)
            assertNotNull(document.body)
        }

        try {
            HtmlParser(maxNodes = 3).parse("<p>node</p>")
            fail("Expected parser node-budget rejection")
        } catch (_: IllegalArgumentException) { }

        try {
            HtmlParser(maxNodes = 2)
            fail("Expected invalid parser node-budget rejection")
        } catch (_: IllegalArgumentException) { }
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

    @Test fun domChildNodeSnapshotsCannotMutateParentChildInvariants() {
        val root = DomElement("root")
        val child = DomElement("child")
        root.appendChild(child)

        runCatching { (root.childNodes as MutableList<DomNode>).clear() }

        assertEquals(listOf(child), root.childNodes)
        assertSame(root, child.parent)
    }

    @Test fun domInsertBeforeAndReplaceChildRemainCorrectWhenMovingSiblings() {
        val root = DomElement("root")
        val first = DomElement("first")
        val second = DomElement("second")
        val third = DomElement("third")
        root.appendChild(first)
        root.appendChild(second)
        root.appendChild(third)

        root.insertBefore(first, third)
        assertEquals(listOf(second, first, third), root.childNodes)
        assertSame(root, first.parent)

        root.insertBefore(third, third)
        assertEquals(listOf(second, first, third), root.childNodes)

        val removed = root.replaceChild(second, third)
        assertSame(third, removed)
        assertNull(third.parent)
        assertEquals(listOf(first, second), root.childNodes)

        root.replaceChild(first, first)
        assertEquals(listOf(first, second), root.childNodes)
        assertSame(root, first.parent)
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

    @Test fun cssSupportedPropertyAndInheritanceMatricesMatchTheProfile() {
        val document = DomDocument()
        val element = document.createElement("p")
        document.appendChild(element)

        val declarations = listOf(
            "color" to "red", "background-color" to "blue", "opacity" to "0.5",
            "display" to "block", "visibility" to "visible", "position" to "relative",
            "top" to "1px", "right" to "2px", "bottom" to "3px", "left" to "4px",
            "width" to "100px", "height" to "50px", "min-width" to "10px", "min-height" to "11px",
            "max-width" to "200px", "max-height" to "201px", "margin" to "1px",
            "margin-top" to "2px", "margin-right" to "3px", "margin-bottom" to "4px", "margin-left" to "5px",
            "padding" to "1px", "padding-top" to "2px", "padding-right" to "3px",
            "padding-bottom" to "4px", "padding-left" to "5px", "border" to "1px solid red",
            "border-color" to "red", "border-width" to "1px", "border-style" to "solid",
            "border-top" to "1px solid red", "border-right" to "1px solid red",
            "border-bottom" to "1px solid red", "border-left" to "1px solid red",
            "border-top-color" to "red", "border-right-color" to "red",
            "border-bottom-color" to "red", "border-left-color" to "red",
            "border-top-width" to "1px", "border-right-width" to "1px",
            "border-bottom-width" to "1px", "border-left-width" to "1px",
            "border-top-style" to "solid", "border-right-style" to "solid",
            "border-bottom-style" to "solid", "border-left-style" to "solid",
            "font-family" to "sans-serif", "font-size" to "16px", "font-style" to "italic",
            "font-weight" to "bold", "line-height" to "1.5", "text-align" to "center",
            "text-decoration" to "underline", "white-space" to "pre", "overflow" to "auto",
            "z-index" to "2"
        )
        val css = "p { " + declarations.joinToString("; ") { "${it.first}: ${it.second}" } + " }"
        val computed = CssStyleEngine().compute(element, CssParser().parse(css))
        declarations.forEach { (property, value) -> assertEquals(property, value, computed[property]) }
        assertNull(computed["animation"])

        val inherited = mapOf(
            "color" to "red", "font-family" to "serif", "font-size" to "18px",
            "font-style" to "italic", "font-weight" to "bold", "line-height" to "1.4",
            "text-align" to "center", "visibility" to "hidden", "background-color" to "black"
        )
        val childStyle = CssStyleEngine().compute(element, emptyList(), inherited)
        inherited.filterKeys { it != "background-color" }.forEach { (property, value) ->
            assertEquals(property, value, childStyle[property])
        }
        assertFalse("background-color" in childStyle)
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

    @Test fun cssSelectorsSupportQuotedAttributeValuesAndRejectUnsupportedOperators() {
        val document = DomDocument()
        val element = document.createElement("p")
        element.setAttribute("data-state", "ready now")
        element.setAttribute("data-label", "red, blue")
        element.setAttribute("data-empty", "")
        element.setAttribute("data-token", "#foo.bar")
        document.appendChild(element)

        val rules = CssParser().parse(
            """[data-state="ready now"] { color: red } [data-state^="ready"] { color: blue } [data-label="red, blue"] { text-decoration: underline } [data-empty=""] { border-style: solid } [data-state] { visibility: visible } [data-token="#foo.bar"] { z-index: 2; outline: solid } p, .target { display: block }"""
        )
        val style = CssStyleEngine().compute(element, rules)

        assertEquals("red", style["color"])
        assertEquals("underline", style["text-decoration"])
        assertEquals("solid", style["border-style"])
        assertEquals("visible", style["visibility"])
        assertEquals("2", style["z-index"])
        assertNull("outline is outside the B4 supported property profile", style["outline"])
        assertEquals("block", style["display"])

        val nonEmptyAttributeElement = document.createElement("p")
        nonEmptyAttributeElement.setAttribute("data-empty", "not-empty")
        document.appendChild(nonEmptyAttributeElement)
        val nonEmptyStyle = CssStyleEngine().compute(nonEmptyAttributeElement, rules)
        assertNull("[data-empty=\"\"] must not match a non-empty attribute value", nonEmptyStyle["border-style"])
    }

    @Test fun cssImportantDeclarationsOutrankSpecificityAndLaterRulesWinTies() {
        val document = DomDocument()
        val element = document.createElement("p")
        element.setAttribute("id", "target")
        document.appendChild(element)

        val rules = CssParser().parse(
            "p { color: red } #target { color: green } p { color: blue !important } p { display: block } p { display: inline }"
        )
        val style = CssStyleEngine().compute(element, rules)

        assertEquals("blue", style["color"])
        assertEquals("inline", style["display"])
    }

    @Test fun cssUnsupportedAtRulesRemainInertInsteadOfLeakingNestedRules() {
        val document = DomDocument()
        val element = document.createElement("p")
        document.appendChild(element)

        val rules = CssParser().parse("@media screen { p { color: red } }")
        assertTrue(rules.isEmpty())
        assertNull(CssStyleEngine().compute(element, rules)["color"])
    }

    @Test fun eventTargetSupportsOnceAndCancellation() {
        val target = DomEventTarget()
        var calls = 0
        target.addEventListener("submit", once = true) { calls++ }
        val event = DomEvent("submit", cancelable = true)
        target.addEventListener("submit") { it.preventDefault() }
        assertFalse(target.dispatchEvent(event))
        assertTrue(target.dispatchEvent(DomEvent("submit")))
        assertEquals(1, calls) // once listener runs only on the first dispatch
    }

    @Test fun domEventsRunCaptureAtTargetAndBubbleInDomOrder() {
        val root = DomElement("root")
        val parent = DomElement("parent")
        val target = DomElement("target")
        root.appendChild(parent)
        parent.appendChild(target)

        val order = mutableListOf<String>()
        root.addEventListener("click", capture = true) { order += "root-capture" }
        parent.addEventListener("click", capture = true) { order += "parent-capture" }
        target.addEventListener("click", capture = true) { order += "target-capture" }
        target.addEventListener("click") { order += "target-bubble" }
        parent.addEventListener("click") { order += "parent-bubble" }
        root.addEventListener("click") { order += "root-bubble" }

        val event = DomEvent("click", bubbles = true)
        assertTrue(target.dispatchEvent(event))
        assertEquals(
            listOf("root-capture", "parent-capture", "target-capture", "target-bubble",
                "parent-bubble", "root-bubble"),
            order
        )
        assertSame(target, event.target)
        assertNull(event.currentTarget)
        assertEquals(DomEvent.NONE, event.eventPhase)
    }

    @Test fun domEventsAtTargetRunWithoutBubblingWhenBubblesIsFalse() {
        val parent = DomElement("parent")
        val target = DomElement("target")
        parent.appendChild(target)
        val order = mutableListOf<String>()
        parent.addEventListener("focus", capture = true) { order += "parent-capture" }
        target.addEventListener("focus", capture = true) { order += "target-capture" }
        target.addEventListener("focus") { order += "target-bubble" }
        parent.addEventListener("focus") { order += "parent-bubble" }

        target.dispatchEvent(DomEvent("focus", bubbles = false))
        assertEquals(listOf("parent-capture", "target-capture", "target-bubble"), order)
    }

    @Test fun stopPropagationKeepsOtherListenersOnCurrentTargetButStopsLaterTargets() {
        val parent = DomElement("parent")
        val target = DomElement("target")
        parent.appendChild(target)
        val order = mutableListOf<String>()
        parent.addEventListener("click", capture = true) {
            order += "parent-capture-first"
            it.stopPropagation()
        }
        parent.addEventListener("click", capture = true) { order += "parent-capture-second" }
        target.addEventListener("click") { order += "target" }

        target.dispatchEvent(DomEvent("click", bubbles = true))
        assertEquals(listOf("parent-capture-first", "parent-capture-second"), order)
    }

    @Test fun stopImmediatePropagationStopsRemainingListenersOnCurrentTarget() {
        val target = DomElement("target")
        val order = mutableListOf<String>()
        target.addEventListener("click") {
            order += "first"
            it.stopImmediatePropagation()
        }
        target.addEventListener("click") { order += "second" }

        target.dispatchEvent(DomEvent("click"))
        assertEquals(listOf("first"), order)
    }

    @Test fun stopImmediatePropagationAtTargetCaptureSuppressesTargetBubbleListeners() {
        val target = DomElement("target")
        val order = mutableListOf<String>()
        target.addEventListener("click", capture = true) {
            order += "target-capture"
            it.stopImmediatePropagation()
        }
        target.addEventListener("click") { order += "target-bubble" }

        target.dispatchEvent(DomEvent("click", bubbles = true))

        assertEquals(listOf("target-capture"), order)
    }

    @Test fun listenerRemovalAndAdditionDuringDispatchUseCurrentInvocationSnapshot() {
        val target = DomElement("target")
        val order = mutableListOf<String>()
        lateinit var second: (DomEvent) -> Unit
        val late: (DomEvent) -> Unit = { order += "late" }
        val first: (DomEvent) -> Unit = {
            order += "first"
            target.removeEventListener("custom", second)
            target.addEventListener("custom", callback = late)
        }
        second = { order += "second" }
        target.addEventListener("custom", callback = first)
        target.addEventListener("custom", callback = second)

        target.dispatchEvent(DomEvent("custom"))
        assertEquals(listOf("first"), order)

        target.dispatchEvent(DomEvent("custom"))
        assertEquals(listOf("first", "first", "late"), order)
    }

    @Test fun preventDefaultOnlyAffectsCancelableEvents() {
        val target = DomElement("target")
        target.addEventListener("submit") { it.preventDefault() }

        assertTrue(target.dispatchEvent(DomEvent("submit", cancelable = false)))
        val cancelable = DomEvent("submit", cancelable = true)
        assertFalse(target.dispatchEvent(cancelable))
        assertTrue(cancelable.defaultPrevented)
    }

    @Test fun eventPropagationUsesTheParentPathCapturedBeforeDispatch() {
        val root = DomElement("root")
        val replacementRoot = DomElement("replacement-root")
        val parent = DomElement("parent")
        val target = DomElement("target")
        root.appendChild(parent)
        parent.appendChild(target)
        val order = mutableListOf<String>()

        root.addEventListener("move", capture = true) {
            order += "root-capture"
            root.removeChild(parent)
            replacementRoot.appendChild(parent)
        }
        parent.addEventListener("move", capture = true) { order += "parent-capture" }
        target.addEventListener("move") { order += "target" }
        parent.addEventListener("move") { order += "parent-bubble" }
        root.addEventListener("move") { order += "root-bubble" }
        replacementRoot.addEventListener("move") { order += "replacement-root" }

        target.dispatchEvent(DomEvent("move", bubbles = true))

        assertEquals(
            listOf("root-capture", "parent-capture", "target", "parent-bubble", "root-bubble"),
            order
        )
    }

    @Test fun duplicateEventListenersAreIgnoredPerTypeCallbackAndCaptureFlag() {
        val target = DomElement("target")
        var calls = 0
        val callback: (DomEvent) -> Unit = { calls++ }

        target.addEventListener("same", callback = callback)
        target.addEventListener("same", callback = callback)
        target.addEventListener("same", capture = true, callback = callback)
        target.dispatchEvent(DomEvent("same"))
        assertEquals(2, calls)

        target.removeEventListener("same", callback, capture = true)
        target.dispatchEvent(DomEvent("same"))
        assertEquals(3, calls)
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

    @Test fun scriptAndStyleContentsAreKeptAsInertRawText() {
        val tokens = HtmlTokenizer().tokenize("<script>if (a < b) x()</script><style>.x { color: red }</style>")
        assertEquals("if (a < b) x()", (tokens[1] as HtmlToken.Text).value)
        assertTrue(tokens[2] is HtmlToken.EndTag)
        assertEquals(".x { color: red }", (tokens[4] as HtmlToken.Text).value)
    }

    @Test fun domTextContentCanBeReplacedAndSiblingTraversalIsStable() {
        val root = DomElement("div")
        val first = DomElement("span")
        val second = DomElement("b")
        root.appendChild(first)
        root.appendChild(second)
        assertSame(first, second.previousSibling)
        assertSame(second, first.nextSibling)
        root.textContent = "replacement"
        assertEquals("replacement", root.textContent)
        assertTrue(root.childNodes.single() is DomText)
    }

    @Test fun eventLoopOrdersTimersByDueTimeAndInsertionOrder() {
        val loop = WebEventLoop()
        val order = mutableListOf<String>()
        loop.queueTask { order += "queued-task" }
        loop.setTimeout(10) { order += "late-timer" }
        loop.setTimeout(5) { order += "first-due-timer" }
        loop.setTimeout(5) { order += "second-due-timer" }

        loop.advanceTimeBy(10)
        while (loop.runNextTask()) { }

        assertEquals(
            listOf("queued-task", "first-due-timer", "second-due-timer", "late-timer"),
            order
        )
        loop.close()
    }

    @Test fun eventLoopTeardownDropsPendingWorkAndRejectsNewTasks() {
        val loop = WebEventLoop()
        loop.queueTask { fail("Closed event loop must not execute queued tasks") }
        loop.queueMicrotask { fail("Closed event loop must not execute queued microtasks") }
        loop.setTimeout(1) { fail("Closed event loop must not execute timers") }
        loop.close()

        assertFalse(loop.runNextTask())
        try {
            loop.queueTask { }
            fail("Expected closed event loop rejection")
        } catch (_: IllegalStateException) { }
    }

    @Test fun eventLoopEnforcesMicrotaskCheckpointLimit() {
        val loop = WebEventLoop(maxMicrotasksPerCheckpoint = 2)
        loop.queueTask {
            loop.queueMicrotask { }
            loop.queueMicrotask { }
            loop.queueMicrotask { }
        }
        try {
            loop.runNextTask()
            fail("Expected microtask checkpoint limit")
        } catch (_: IllegalStateException) { }
        loop.close()
    }

    @Test fun resourceRequestsRequireAnAbsoluteNetworkHost() {
        val invalid = ResourceRequest("r2", 7L, "https:/missing-host", ResourceKind.IMAGE)
        assertEquals(ResourceValidationError.INVALID_URL, ResourceRequestValidator.validate(invalid, 7L))
    }

    @Test fun resourceResponsesAreBoundToRequestAndGeneration() {
        val request = ResourceRequest("request-1", 9L, "https://example.com/image.png", ResourceKind.IMAGE)
        val valid = ResourceResponse("request-1", 9L, 200, "image/png", 1024L, "opaque-1")
        assertNull(ResourceResponseValidator.validate(request, valid, 9L))
        assertEquals(ResourceResponseValidationError.REQUEST_MISMATCH,
            ResourceResponseValidator.validate(request, valid.copy(requestId = "other"), 9L))
        assertEquals(ResourceResponseValidationError.INVALID_GENERATION,
            ResourceResponseValidator.validate(request, valid.copy(documentGeneration = 8L), 9L))
        assertEquals(ResourceResponseValidationError.INVALID_MIME_TYPE,
            ResourceResponseValidator.validate(request, valid.copy(mimeType = "text/html\\nInjected"), 9L))
    }

    @Test fun webPlatformSessionOwnsDocumentAndTearsDownScheduler() {
        val session = WebPlatformSession(11L)
        val document = session.parseDocument("<main><p id='x'>ok</p></main>")
        val rules = session.parseStylesheet("p { color: blue }")
        assertEquals("blue", session.computeStyle(document.getElementById("x")!!, rules)["color"])
        assertNotNull(session.document)
        session.close()
        assertNull(session.document)
        try {
            session.parseDocument("<p>closed</p>")
            fail("Expected closed session rejection")
        } catch (_: IllegalStateException) { }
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

    @Test fun resourceContractsRejectOversizedAndMalformedMetadata() {
        val sensitiveNames = listOf("header", "cookie", "authorization", "token", "referer", "credential")
        listOf(ResourceRequest::class.java, ResourceResponse::class.java).forEach { contractType ->
            assertTrue(contractType.declaredFields.none { field ->
                sensitiveNames.any { sensitiveName -> field.name.contains(sensitiveName, ignoreCase = true) }
            })
            assertTrue(contractType.methods.none { method ->
                sensitiveNames.any { sensitiveName -> method.name.contains(sensitiveName, ignoreCase = true) }
            })
        }

        val oversizedUrl = "https://example.com/" + "a".repeat(4_100)
        assertEquals(
            ResourceValidationError.URL_TOO_LONG,
            ResourceRequestValidator.validate(
                ResourceRequest("r1", 7L, oversizedUrl, ResourceKind.IMAGE), 7L
            )
        )
        assertEquals(
            ResourceValidationError.INVALID_ACCEPT,
            ResourceRequestValidator.validate(
                ResourceRequest("r1", 7L, "https://example.com", ResourceKind.IMAGE, "image/png\nInjected"), 7L
            )
        )
        assertEquals(
            ResourceValidationError.INVALID_ID,
            ResourceRequestValidator.validate(
                ResourceRequest(" ", 7L, "https://example.com", ResourceKind.IMAGE), 7L
            )
        )
        assertEquals(
            ResourceValidationError.INVALID_ID,
            ResourceRequestValidator.validate(
                ResourceRequest("r\n1", 7L, "https://example.com", ResourceKind.IMAGE), 7L
            )
        )
        assertEquals(
            ResourceValidationError.INVALID_URL,
            ResourceRequestValidator.validate(
                ResourceRequest("r1", 7L, "https://example.com:70000", ResourceKind.IMAGE), 7L
            )
        )

        val request = ResourceRequest("r1", 7L, "https://example.com", ResourceKind.IMAGE)
        val invalidResponse = ResourceResponse("r1", 7L, 200, "image/png", -1L)
        assertEquals(
            ResourceResponseValidationError.INVALID_CONTENT_LENGTH,
            ResourceResponseValidator.validate(request, invalidResponse, 7L)
        )
    }

    @Test fun parserClosesTableRowsAndCellsWithinTheDeclaredSubset() {
        val document = HtmlParser().parse(
            "<table><tr><td>one<td>two<tr><th>three</table>"
        )
        val table = document.getElementsByTagName("table").single()
        val rows = table.descendants().filterIsInstance<DomElement>()
            .filter { it.tagName == "tr" }.toList()

        assertEquals(2, rows.size)
        assertEquals(listOf("td", "td"), rows[0].childNodes
            .filterIsInstance<DomElement>().map { it.tagName })
        assertEquals(listOf("one", "two"), rows[0].childNodes
            .filterIsInstance<DomElement>().map { it.textContent })
        assertEquals(listOf("th"), rows[1].childNodes
            .filterIsInstance<DomElement>().map { it.tagName })
        assertEquals("three", rows[1].textContent)
    }

    @Test fun domAttributeMutationAndQueryOperationsRemainConsistent() {
        val document = DomDocument()
        val root = document.createElement("main")
        val child = document.createElement("DIV")
        child.setAttribute("id", "target")
        child.setAttribute("class", "alpha beta")
        child.setAttribute("data-state", "ready")
        document.appendChild(root)
        root.appendChild(child)

        assertSame(child, document.getElementById("target"))
        assertEquals(listOf(child), document.getElementsByTagName("div"))
        assertEquals(listOf(root, child), document.getElementsByTagName("*"))
        assertEquals(listOf(child), document.getElementsByClassName("beta"))
        assertEquals("ready", child.getAttribute("data-state"))
        assertTrue(child.hasAttribute("data-state"))

        child.removeAttribute("data-state")
        assertFalse(child.hasAttribute("data-state"))
        assertNull(child.getAttribute("data-state"))
        assertEquals(mapOf("id" to "target", "class" to "alpha beta"), child.attributeSnapshot())
    }

    @Test fun cssParserHandlesCommentsAndAttributePresenceSelectors() {
        val document = HtmlParser().parse("<main><p id='target' data-ready class='entry'>ok</p></main>")
        val element = document.getElementById("target")!!
        val rules = CssParser().parse(
            "/* profile comment */ p[data-ready] { color: teal; } #target.entry { display: block; }"
        )

        val style = CssStyleEngine().compute(element, rules)
        assertEquals("teal", style["color"])
        assertEquals("block", style["display"])
    }

    @Test fun eventLoopDrainsNestedMicrotasksToQuiescenceInFifoOrder() {
        val loop = WebEventLoop()
        val order = mutableListOf<String>()
        loop.queueTask {
            order += "task"
            loop.queueMicrotask {
                order += "microtask-1"
                loop.queueMicrotask { order += "nested-microtask" }
            }
            loop.queueMicrotask { order += "microtask-2" }
        }

        assertTrue(loop.runNextTask())
        assertEquals(
            listOf("task", "microtask-1", "microtask-2", "nested-microtask"),
            order
        )
        assertEquals(0, loop.pendingMicrotaskCount())
        loop.close()
    }

    @Test fun windowFacadeDelegatesTimersMicrotasksAndConsoleSafely() {
        val loop = WebEventLoop()
        val messages = mutableListOf<Pair<String, String>>()
        val console = WebConsole { level, message -> messages += level to message }
        val window = WebWindow(DomDocument(), loop, console)
        val order = mutableListOf<String>()

        val cancelledTimer = window.setTimeout(1) { order += "cancelled" }
        window.clearTimeout(cancelledTimer)
        window.queueMicrotask { order += "microtask" }
        loop.queueTask { order += "task" }

        assertTrue(loop.runNextTask())
        assertEquals(listOf("task", "microtask"), order)

        window.setTimeout(2) { order += "timer" }
        loop.advanceTimeBy(2)
        assertTrue(loop.runNextTask())
        assertEquals(listOf("task", "microtask", "timer"), order)

        window.console.log("info")
        window.console.warn("warning")
        window.console.error("failure")
        window.console.log("x".repeat(4_097))
        assertEquals(listOf("log", "warn", "error", "log"), messages.map { it.first })
        assertEquals("info", messages[0].second)
        assertEquals("warning", messages[1].second)
        assertEquals("failure", messages[2].second)
        assertEquals(4_096, messages[3].second.length)
        loop.close()
    }

    @Test fun resourceResponsesRejectInvalidStatusAndUnsafeOpaqueHandles() {
        val request = ResourceRequest("request-2", 12L, "https://example.com/data", ResourceKind.DOCUMENT)
        val response = ResourceResponse("request-2", 12L, 200, "text/html", 0L, "body-2")

        assertEquals(
            ResourceResponseValidationError.INVALID_STATUS,
            ResourceResponseValidator.validate(request, response.copy(statusCode = 99), 12L)
        )
        assertEquals(
            ResourceResponseValidationError.INVALID_BODY_HANDLE,
            ResourceResponseValidator.validate(request, response.copy(opaqueBodyHandle = "body\n2"), 12L)
        )
        assertEquals(
            ResourceResponseValidationError.INVALID_BODY_HANDLE,
            ResourceResponseValidator.validate(request, response.copy(opaqueBodyHandle = "x".repeat(129)), 12L)
        )
    }
}
