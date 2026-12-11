package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.common.ByteReadable
import nu.validator.htmlparser.impl.Tokenizer
import nu.validator.htmlparser.impl.UTF16Buffer
import nu.validator.htmlparser.io.Encoding
import nu.validator.htmlparser.io.MetaSniffer
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import org.xml.sax.SAXException

/**
 * Test-only wrapper for the pinned validator/htmlparser core tokenizer and tree builder.
 *
 * Inputs are decoded as UTF-8 for this tree-construction adapter. Byte-stream encoding
 * sniffing is a separate acceptance item and is not silently delegated to optional
 * ICU/Chardet integrations.
 */
internal object RainHtmlParser {
    fun parse(input: ByteArray): HtmlDocument = parse(input.toString(Charsets.UTF_8))

    fun parse(input: String): HtmlDocument {
        val treeBuilder = RainHtmlTreeBuilder()
        treeBuilder.setScriptingEnabled(false)
        tokenize(input, treeBuilder)
        return treeBuilder.document
    }

    fun parseFragment(
        input: ByteArray,
        contextTag: String,
        contextNamespace: String = HTML_NAMESPACE,
        quirks: Boolean = false,
    ): HtmlDocumentFragment = parseFragment(
        input.toString(Charsets.UTF_8),
        contextTag,
        contextNamespace,
        quirks,
    )

    fun parseFragment(
        input: String,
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
        tokenize(input, treeBuilder)

        val sourceContainer = contextElement.templateContent ?: contextElement
        val fragment = HtmlDocumentFragment()
        sourceContainer.children.toList().forEach { child ->
            sourceContainer.removeChild(child)
            fragment.appendChild(child)
        }
        return fragment
    }

    private fun tokenize(input: String, treeBuilder: RainHtmlTreeBuilder) {
        val tokenizer = Tokenizer(treeBuilder, true)
        tokenizer.start()
        try {
            val normalizedInput = input.removePrefix("\uFEFF")
            val characters = normalizedInput.toCharArray()
            val buffer = UTF16Buffer(characters, 0, characters.size)
            var lastWasCarriageReturn = false

            while (buffer.hasMore()) {
                buffer.adjust(lastWasCarriageReturn)
                if (buffer.hasMore()) {
                    lastWasCarriageReturn = tokenizer.tokenizeBuffer(buffer)
                }
            }

            tokenizer.eof()
        } catch (error: SAXException) {
            throw IllegalArgumentException("Pinned HTML parser tokenization failed", error)
        } finally {
            tokenizer.end()
        }
    }
}
