package com.rain.browser.browser.engine.html

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RainHtmlParserTest {
    @Test
    fun parsesDocumentAndCreatesImpliedStructure() {
        val document = RainHtmlParser.parse("<!doctype html><p id='main'>Hello</p>")

        assertEquals(HtmlDocumentMode.NO_QUIRKS, document.documentMode)
        assertEquals("html", document.documentElement?.tagName)
        val paragraph = findElement(document, "p")
        assertNotNull(paragraph)
        assertEquals("Hello", paragraph?.textContent)
        assertEquals("main", paragraph?.getAttribute("id"))
        assertEquals("html", document.children.filterIsInstance<HtmlDoctype>().single().name)
    }

    @Test
    fun preservesSvgNamespaceAndForeignAttributeCase() {
        val document = RainHtmlParser.parse(
            "<!doctype html><svg viewBox='0 0 10 10'><path d='M0 0'></path></svg>"
        )
        val svg = findElement(document, "svg")

        assertNotNull(svg)
        assertEquals(SVG_NAMESPACE, svg?.namespaceUri)
        assertEquals("0 0 10 10", svg?.getAttribute("viewBox"))
        assertEquals(null, svg?.getAttribute("viewbox"))
        assertEquals(SVG_NAMESPACE, findElement(document, "path")?.namespaceUri)
    }

    @Test
    fun storesTemplateDescendantsInTemplateContentFragment() {
        val document = RainHtmlParser.parse(
            "<!doctype html><template><p>inside</p></template>"
        )
        val template = findElement(document, "template")

        assertNotNull(template)
        val content = template?.templateContent
        assertNotNull(content)
        assertTrue(template?.children?.isEmpty() == true)
        assertEquals("inside", content?.textContent)
    }

    @Test
    fun parsesDocumentFragmentUsingSuppliedContext() {
        val fragment = RainHtmlParser.parseFragment("<p>fragment</p><span>tail</span>", "div")

        assertEquals(listOf("p", "span"), fragment.children.filterIsInstance<HtmlElement>().map { it.tagName })
        assertEquals("fragment", fragment.children.filterIsInstance<HtmlElement>().first().textContent)
    }

    @Test
    fun detectsWindows1252FromMetaCharset() {
        val input = "<!doctype html><meta charset='windows-1252'><p>café</p>"
            .toByteArray(Charsets.ISO_8859_1)
        val document = RainHtmlParser.parse(input)

        assertEquals("café", findElement(document, "p")?.textContent)
    }

    private fun findElement(root: HtmlNode, name: String): HtmlElement? {
        if (root is HtmlElement && root.tagName.equals(name, ignoreCase = true)) {
            return root
        }
        for (child in root.children) {
            val found = findElement(child, name)
            if (found != null) return found
        }
        if (root is HtmlElement) {
            val content = root.templateContent
            if (content != null) {
                val found = findElement(content, name)
                if (found != null) return found
            }
        }
        return null
    }
}
