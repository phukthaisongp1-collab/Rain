package com.rain.browser.browser.engine.html

import java.nio.charset.StandardCharsets
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlParserTest {

    private val parser = HtmlParser()

    @Test
    fun buildsDocumentWithImplicitHtmlHeadAndBody() {
        val document = parse("<h1>Hello</h1><p>World</p>")

        val html = document.documentElement
        assertNotNull(html)
        assertEquals("html", html?.tagName)
        assertEquals("head", html?.children?.get(0)?.let { (it as HtmlElement).tagName })
        assertEquals("body", html?.children?.get(1)?.let { (it as HtmlElement).tagName })
        assertEquals("HelloWorld", html?.textContent?.replace("\n", ""))
    }

    @Test
    fun parsesAttributesAndKeepsFirstDuplicate() {
        val document = parse("<div ID='main' data-x=one id=second title=\"a &amp; b\">x</div>")
        val div = document.getElementById("main")

        assertNotNull(div)
        assertEquals("one", div?.getAttribute("data-x"))
        assertEquals("a & b", div?.getAttribute("title"))
        assertEquals("main", div?.getAttribute("id"))
    }

    @Test
    fun decodesCommonAndNumericCharacterReferences() {
        val document = parse("<p>&lt;RAIN&gt; &amp; &#65; &#x1F600; &nbsp;</p>")
        val text = document.getElementById("missing")
        assertNull(text)
        assertTrue(document.documentElement?.textContent?.contains("<RAIN> & A 😀") == true)
    }

    @Test
    fun recognizesCommentsDoctypeAndVoidElements() {
        val document = parse("<!doctype html><body><!--note--><img src='x'><br>")
        assertTrue(document.children.first() is HtmlDoctype)
        val body = findFirst(document, "body")
        assertTrue(body?.children?.any { it is HtmlComment } == true)
        assertTrue(body?.children?.filterIsInstance<HtmlElement>()?.any { it.tagName == "img" } == true)
        assertTrue(body?.children?.filterIsInstance<HtmlElement>()?.any { it.tagName == "br" } == true)
    }

    @Test
    fun closesParagraphAndListItemsImplicitly() {
        val document = parse("<p>one<p>two<ul><li>a<li>b</ul>")
        val body = findFirst(document, "body")
        val paragraphs = findAll(body, "p")
        val items = findAll(body, "li")

        assertEquals(2, paragraphs.size)
        assertEquals(2, items.size)
        assertEquals("one", paragraphs[0].textContent)
        assertEquals("two", paragraphs[1].textContent)
        assertEquals("a", items[0].textContent)
        assertEquals("b", items[1].textContent)
    }

    @Test
    fun preservesTitleAndStyleContentInsideHead() {
        val document = parse("<title>RAIN &amp; Browser</title><style>.x { color: red; }</style><p>body</p>")

        assertEquals("RAIN & Browser", findFirst(document, "title")?.textContent)
        assertTrue(findFirst(document, "style")?.textContent?.contains("color: red") == true)
        assertEquals("body", findFirst(document, "p")?.textContent)
    }

    @Test
    fun handlesRawTextWithoutParsingEmbeddedMarkup() {
        val document = parse("<script>if (a < b) { x = '<p>'; }</script><p>after</p>")
        val script = findFirst(document, "script")
        assertNotNull(script)
        assertTrue(script?.textContent?.contains("<p>") == true)
        assertEquals("after", findFirst(document, "p")?.textContent)
    }

    @Test
    fun supportsUtf8AndUtf16BomDecoding() {
        val utf8 = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "<p>ไทย</p>".toByteArray(StandardCharsets.UTF_8)
        val utf16 = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            "<p>ไทย</p>".toByteArray(StandardCharsets.UTF_16LE)

        assertTrue(HtmlParser().parse(utf8).documentElement?.textContent?.contains("ไทย") == true)
        assertTrue(HtmlParser().parse(utf16).documentElement?.textContent?.contains("ไทย") == true)
    }

    @Test
    fun domOperationsMaintainParentAndRejectCycles() {
        val parent = HtmlElement("div")
        val child = HtmlElement("span")
        parent.appendChild(child)

        assertEquals(parent, child.parent)

        // The ancestor relationship must be rejected while the nodes are connected.
        assertThrows(IllegalArgumentException::class.java) {
            child.appendChild(parent)
        }

        // Once detached, appending the former parent is valid and must update both links.
        parent.removeChild(child)
        assertNull(child.parent)
        assertEquals(parent, child.appendChild(parent))
        assertEquals(child, parent.parent)
        assertEquals(parent, child.children.single())
    }

    @Test
    fun ignoresSelfClosingFlagOnNonVoidHtmlElements() {
        val document = parse("<div/>inside<span/>nested</div>after")
        val div = findFirst(document, "div")
        val span = findFirst(document, "span")
        assertEquals("insidenested", div?.textContent)
        assertEquals("nested", span?.textContent)
        assertEquals("insidenestedafter", findFirst(document, "body")?.textContent)
    }

    @Test
    fun insertChildBeforeRecalculatesIndexAfterMovingSibling() {
        val parent = HtmlElement("div")
        val first = HtmlElement("first")
        val middle = HtmlElement("middle")
        val last = HtmlElement("last")
        parent.appendChild(first)
        parent.appendChild(middle)
        parent.appendChild(last)

        parent.insertChildBefore(first, last)
        assertEquals(listOf(middle, first, last), parent.children)
        parent.insertChildBefore(last, last)
        assertEquals(listOf(middle, first, last), parent.children)
    }

    @Test
    fun insertChildBeforePreservesSingleDocumentElementInvariant() {
        val document = HtmlDocument()
        val first = HtmlElement("html")
        document.appendChild(first)
        assertThrows(IllegalArgumentException::class.java) {
            document.insertChildBefore(HtmlElement("other"), first)
        }
    }

    @Test
    fun preservesForeignElementAndNamespacedAttributeNames() {
        val svg = HtmlElement("svg", namespaceUri = SVG_NAMESPACE)
        svg.setAttribute("viewBox", "0 0 10 10")
        svg.setAttributeNS(XLINK_NAMESPACE, "xlink:href", "href", "#icon")

        assertEquals("viewBox", svg.attributesWithNamespaceSnapshot().first().qualifiedName)
        assertEquals("0 0 10 10", svg.getAttribute("viewBox"))
        assertEquals("#icon", svg.getAttribute("xlink:href"))
        assertEquals("#icon", svg.getAttributeNS(XLINK_NAMESPACE, "href"))
        assertNull(svg.getAttribute("viewbox"))
    }

    @Test
    fun keepsTemplateContentInItsOwnDocumentFragment() {
        val template = HtmlElement("template")
        val paragraph = HtmlElement("p")
        paragraph.appendChild(HtmlText("template text"))

        val content = template.templateContent
        assertNotNull(content)
        content?.appendChild(paragraph)

        assertTrue(template.children.isEmpty())
        assertEquals(content, paragraph.parent)
        assertEquals("template text", content?.textContent)
    }

    @Test
    fun storesDocumentModeAndDoctypeIdentifiers() {
        val document = HtmlDocument()
        document.documentMode = HtmlDocumentMode.LIMITED_QUIRKS
        val doctype = HtmlDoctype("html", "public-id", "system-id")

        document.appendChild(doctype)

        assertEquals(HtmlDocumentMode.LIMITED_QUIRKS, document.documentMode)
        assertEquals("public-id", (document.children.single() as HtmlDoctype).publicIdentifier)
        assertEquals("system-id", (document.children.single() as HtmlDoctype).systemIdentifier)
    }

    @Test
    fun rejectsOversizedInputAndExcessiveNesting() {
        val inputLimited = HtmlParser(HtmlParserLimits(maxInputBytes = 4))
        assertThrows(HtmlParseException::class.java) {
            inputLimited.parse("<p>hello</p>".toByteArray())
        }

        val depthLimited = HtmlParser(HtmlParserLimits(maxDepth = 2))
        assertThrows(HtmlParseException::class.java) {
            depthLimited.parse("<div><span><b>x</b></span></div>".toByteArray())
        }
    }

    @Test
    fun rejectsTokenNodeAttributeAndNameResourceLimits() {
        assertThrows(HtmlParseException::class.java) {
            HtmlParser(HtmlParserLimits(maxTokens = 2))
                .parse("<p>x</p>".toByteArray(StandardCharsets.UTF_8))
        }
        assertThrows(HtmlParseException::class.java) {
            HtmlParser(HtmlParserLimits(maxNodes = 3))
                .parse("<p>x</p>".toByteArray(StandardCharsets.UTF_8))
        }
        assertThrows(HtmlParseException::class.java) {
            HtmlParser(HtmlParserLimits(maxAttributesPerElement = 1))
                .parse("<p a=1 b=2></p>".toByteArray(StandardCharsets.UTF_8))
        }
        assertThrows(HtmlParseException::class.java) {
            HtmlParser(HtmlParserLimits(maxNameLength = 3))
                .parse("<long></long>".toByteArray(StandardCharsets.UTF_8))
        }
        assertThrows(HtmlParseException::class.java) {
            HtmlParser(HtmlParserLimits(maxAttributeValueLength = 3))
                .parse("<p a=long></p>".toByteArray(StandardCharsets.UTF_8))
        }
    }

    @Test
    fun deterministicMalformedInputFuzzNeverProducesBrokenParentLinks() {
        val random = Random(0x5241494E)
        val alphabet = charArrayOf('<', '>', '/', '=', '\"', '\'', '&', ';', ' ', 'a', 'b', 'p', 'i', 'm', 'g', '0', '1', '\n')

        repeat(500) {
            val length = random.nextInt(256)
            val source = buildString(length) {
                repeat(length) { append(alphabet[random.nextInt(alphabet.size)]) }
            }

            try {
                val document = HtmlParser(
                    HtmlParserLimits(
                        maxInputBytes = 4_096,
                        maxTokens = 2_000,
                        maxNodes = 2_000,
                        maxDepth = 64,
                    )
                ).parse(source.toByteArray(StandardCharsets.UTF_8))
                assertTreeInvariants(document)
            } catch (expectedLimit: HtmlParseException) {
                // Deterministic resource-limit rejection is an allowed parser outcome.
            }
        }
    }

    @Test
    fun htmlAttributeLookupRemainsCaseInsensitive() {
        val element = HtmlElement("div")
        element.setAttribute("DATA-X", "one")

        assertEquals("one", element.getAttribute("data-x"))
        assertEquals("one", element.getAttribute("DATA-X"))
    }

    private fun parse(source: String): HtmlDocument =
        parser.parse(source.toByteArray(StandardCharsets.UTF_8))

    private fun findFirst(node: HtmlNode?, tag: String): HtmlElement? =
        findAll(node, tag).firstOrNull()

    private fun findAll(node: HtmlNode?, tag: String): List<HtmlElement> {
        if (node == null) return emptyList()
        val result = mutableListOf<HtmlElement>()
        fun visit(current: HtmlNode) {
            if (current is HtmlElement && current.tagName == tag) result.add(current)
            current.children.forEach(::visit)
        }
        visit(node)
        return result
    }

    private fun assertTreeInvariants(root: HtmlNode) {
        fun visit(node: HtmlNode, ancestors: Set<HtmlNode>) {
            assertFalse("DOM cycle detected.", ancestors.contains(node))
            node.children.forEach { child ->
                assertEquals(node, child.parent)
                visit(child, ancestors + node)
            }
        }
        visit(root, emptySet())
    }
}
