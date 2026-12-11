package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.common.ByteReadable
import nu.validator.htmlparser.common.XmlViolationPolicy
import nu.validator.htmlparser.impl.Tokenizer
import nu.validator.htmlparser.impl.UTF16Buffer
import nu.validator.htmlparser.io.Encoding
import nu.validator.htmlparser.io.MetaSniffer
import org.xml.sax.SAXException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Test-only wrapper for the pinned validator/htmlparser tokenizer, tree builder and
 * upstream HTML encoding-label/meta prescanner.
 */
internal object RainHtmlParser {
    private const val ENCODING_SNIFFING_LIMIT = 16 * 1024

    fun parse(input: ByteArray, scriptingEnabled: Boolean = false): HtmlDocument =
        parse(decodeHtmlBytes(input), scriptingEnabled)

    fun parse(input: String, scriptingEnabled: Boolean = false): HtmlDocument {
        val treeBuilder = RainHtmlTreeBuilder()
        treeBuilder.setScriptingEnabled(scriptingEnabled)
        treeBuilder.setNamePolicy(XmlViolationPolicy.ALLOW)
        tokenize(input, treeBuilder)
        return treeBuilder.document
    }

    fun parseFragment(
        input: ByteArray,
        contextTag: String,
        contextNamespace: String = HTML_NAMESPACE,
        quirks: Boolean = false,
        scriptingEnabled: Boolean = false,
    ): HtmlDocumentFragment = parseFragment(
        decodeHtmlBytes(input),
        contextTag,
        contextNamespace,
        quirks,
        scriptingEnabled,
    )

    fun parseFragment(
        input: String,
        contextTag: String,
        contextNamespace: String = HTML_NAMESPACE,
        quirks: Boolean = false,
        scriptingEnabled: Boolean = false,
    ): HtmlDocumentFragment {
        val treeBuilder = RainHtmlTreeBuilder()
        treeBuilder.setScriptingEnabled(scriptingEnabled)
        treeBuilder.setNamePolicy(XmlViolationPolicy.ALLOW)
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

    internal fun detectEncodingName(input: ByteArray): String {
        val (encoding, _) = sniffEncoding(input)
        return encoding.newDecoder().charset().name()
    }

    private fun decodeHtmlBytes(input: ByteArray): String {
        val (encoding, byteOrderMarkLength) = sniffEncoding(input)
        val decoder = encoding.newDecoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE)
        return decoder.decode(
            ByteBuffer.wrap(input, byteOrderMarkLength, input.size - byteOrderMarkLength),
        ).toString()
    }

    private fun sniffEncoding(input: ByteArray): Pair<Encoding, Int> {
        if (input.startsWithBytes(0xEF, 0xBB, 0xBF)) return Encoding.UTF8 to 3
        if (input.startsWithBytes(0xFF, 0xFE)) return Encoding.UTF16LE to 2
        if (input.startsWithBytes(0xFE, 0xFF)) return Encoding.UTF16BE to 2

        val sniffLength = minOf(input.size, ENCODING_SNIFFING_LIMIT)
        var offset = 0
        val readable = object : ByteReadable {
            override fun readByte(): Int =
                if (offset >= sniffLength) -1 else input[offset++].toInt() and 0xFF
        }

        val encoding = try {
            MetaSniffer(null, null).sniff(readable)
        } catch (error: SAXException) {
            throw IllegalArgumentException("HTML encoding prescan failed", error)
        } catch (error: java.io.IOException) {
            throw IllegalArgumentException("HTML encoding byte read failed", error)
        }

        // HTML's fallback encoding for this standalone parser profile is Windows-1252.
        return (encoding ?: Encoding.WINDOWS1252) to 0
    }

    private fun ByteArray.startsWithBytes(vararg values: Int): Boolean {
        if (size < values.size) return false
        return values.indices.all { (this[it].toInt() and 0xFF) == values[it] }
    }

    private fun tokenize(input: String, treeBuilder: RainHtmlTreeBuilder) {
        treeBuilder.setNamePolicy(nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW)
        val tokenizer = Tokenizer(treeBuilder, true)
        // A browser HTML parser must preserve WHATWG comment and name data.
        // The upstream tokenizer defaults to XML-safe ALTER_INFOSET rewriting.
        tokenizer.setCommentPolicy(nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW)
        tokenizer.setNamePolicy(nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW)
        tokenizer.setXmlnsPolicy(nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW)
        tokenizer.setContentNonXmlCharPolicy(nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW)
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
