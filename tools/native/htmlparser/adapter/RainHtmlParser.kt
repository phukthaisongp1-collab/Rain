package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.io.Driver
import nu.validator.htmlparser.impl.Tokenizer
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream

/**
 * Test-only wrapper for the pinned validator/htmlparser runtime.
 */
internal object RainHtmlParser {
    fun parse(input: ByteArray): HtmlDocument {
        val treeBuilder = RainHtmlTreeBuilder()
        treeBuilder.setScriptingEnabled(false)
        val tokenizer = Tokenizer(treeBuilder, true)
        val driver = Driver(tokenizer)
        driver.tokenize(InputSource(ByteArrayInputStream(input)))
        return treeBuilder.document
    }

    fun parse(input: String): HtmlDocument = parse(input.toByteArray(Charsets.UTF_8))

    fun parseFragment(
        input: ByteArray,
        contextTag: String,
        contextNamespace: String = HTML_NAMESPACE,
        quirks: Boolean = false,
    ): HtmlDocumentFragment {
        val treeBuilder = RainHtmlTreeBuilder()
        treeBuilder.setScriptingEnabled(false)
        val contextName = contextTag.intern()
        val namespace = contextNamespace.intern()
        val contextElement = HtmlElement(contextName, namespaceUri = namespace)
        treeBuilder.setFragmentContext(contextName, namespace, contextElement, quirks)

        val tokenizer = Tokenizer(treeBuilder, true)
        val driver = Driver(tokenizer)
        driver.tokenize(InputSource(ByteArrayInputStream(input)))

        val sourceContainer = contextElement.templateContent ?: contextElement
        val fragment = HtmlDocumentFragment()
        sourceContainer.children.forEach { child ->
            sourceContainer.removeChild(child)
            fragment.appendChild(child)
        }
        return fragment
    }

    fun parseFragment(
        input: String,
        contextTag: String,
        contextNamespace: String = HTML_NAMESPACE,
        quirks: Boolean = false,
    ): HtmlDocumentFragment =
        parseFragment(input.toByteArray(Charsets.UTF_8), contextTag, contextNamespace, quirks)
}
