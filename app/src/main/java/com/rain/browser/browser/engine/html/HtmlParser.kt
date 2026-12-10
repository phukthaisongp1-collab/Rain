package com.rain.browser.browser.engine.html

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

data class HtmlParserLimits(
    val maxInputBytes: Int = 1_048_576,
    val maxTokens: Int = 100_000,
    val maxNodes: Int = 100_000,
    val maxDepth: Int = 256,
    val maxAttributesPerElement: Int = 128,
    val maxNameLength: Int = 256,
    val maxAttributeValueLength: Int = 16_384,
) {
    init {
        require(maxInputBytes > 0)
        require(maxTokens > 0)
        require(maxNodes > 0)
        require(maxDepth > 0)
        require(maxAttributesPerElement > 0)
        require(maxNameLength > 0)
        require(maxAttributeValueLength > 0)
    }
}

class HtmlParseException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

class HtmlParser(
    private val limits: HtmlParserLimits = HtmlParserLimits(),
) {
    fun parse(input: ByteArray): HtmlDocument {
        if (input.size > limits.maxInputBytes) {
            throw HtmlParseException("HTML input exceeds configured byte limit.")
        }

        val decoded = decodeHtmlBytes(input)
        val tokenizer = HtmlTokenizer(decoded, limits)
        val builder = HtmlTreeBuilder(limits)

        while (true) {
            val token = tokenizer.nextToken()
            builder.accept(token)
            if (token === HtmlToken.Eof) break
        }
        return builder.build()
    }

    private fun decodeHtmlBytes(bytes: ByteArray): String {
        val (charset, offset) = when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> StandardCharsets.UTF_8 to 3
            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() -> StandardCharsets.UTF_16LE to 2
            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() -> StandardCharsets.UTF_16BE to 2
            else -> StandardCharsets.UTF_8 to 0
        }

        val decoder = charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString()
        } catch (error: CharacterCodingException) {
            throw HtmlParseException("Unable to decode HTML input.", error)
        }
    }
}

private class HtmlTreeBuilder(
    private val limits: HtmlParserLimits,
) {
    private val document = HtmlDocument()
    private val openElements = mutableListOf<HtmlElement>()
    private var html: HtmlElement? = null
    private var head: HtmlElement? = null
    private var body: HtmlElement? = null
    private var inHead = true
    private var nodeCount = 0

    fun accept(token: HtmlToken) {
        when (token) {
            is HtmlToken.Doctype -> {
                if (document.documentElement == null) append(document, HtmlDoctype(token.name))
            }
            is HtmlToken.Comment -> append(currentParentOrDocument(), HtmlComment(token.data))
            is HtmlToken.Text -> insertText(token.data)
            is HtmlToken.StartTag -> insertStartTag(token)
            is HtmlToken.EndTag -> insertEndTag(token.name)
            HtmlToken.Eof -> {
                ensureBody()
                openElements.clear()
            }
        }
    }

    fun build(): HtmlDocument = document

    private fun insertText(data: String) {
        if (data.isEmpty()) return
        if (openElements.isNotEmpty()) {
            appendOrMergeText(openElements.last(), data)
            return
        }
        if (inHead && data.any { !it.isWhitespace() }) {
            inHead = false
            ensureBody()
        }
        val parent = if (inHead) ensureHead() else ensureBody()
        appendOrMergeText(parent, data)
    }

    private fun appendOrMergeText(parent: HtmlNode, data: String) {
        val last = parent.children.lastOrNull()
        if (last is HtmlText) {
            last.textContent += data
        } else {
            append(parent, HtmlText(data))
        }
    }

    private fun insertStartTag(token: HtmlToken.StartTag) {
        val attributes = linkedMapOf<String, String>()
        token.attributes.forEach { (name, value) -> attributes.putIfAbsent(name, value) }

        when (token.name) {
            "html" -> {
                val element = ensureHtml()
                attributes.forEach { (name, value) -> if (!element.hasAttribute(name)) element.setAttribute(name, value) }
                return
            }
            "head" -> {
                if (body == null) {
                    val element = ensureHead()
                    attributes.forEach { (name, value) -> if (!element.hasAttribute(name)) element.setAttribute(name, value) }
                    inHead = true
                }
                return
            }
            "body" -> {
                val element = ensureBody()
                attributes.forEach { (name, value) -> if (!element.hasAttribute(name)) element.setAttribute(name, value) }
                inHead = false
                return
            }
        }

        if (inHead && token.name !in HEAD_CONTENT_TAGS) {
            inHead = false
            ensureBody()
        }

        applyImpliedEndTags(token.name)
        val parent = if (openElements.isNotEmpty()) {
            openElements.last()
        } else if (inHead) {
            ensureHead()
        } else {
            ensureBody()
        }
        val element = HtmlElement(token.name, attributes)
        append(parent, element)

        // In HTML syntax the self-closing flag is ignored for non-void HTML elements.
        if (token.name !in VOID_ELEMENTS) {
            if (openElements.size + 1 > limits.maxDepth) {
                throw HtmlParseException("HTML element nesting exceeds configured depth.")
            }
            openElements.add(element)
        }
    }

    private fun insertEndTag(name: String) {
        if (name == "head") {
            inHead = false
            openElements.clear()
            ensureBody()
            return
        }
        if (name == "body" || name == "html") {
            inHead = false
            ensureBody()
            openElements.clear()
            return
        }

        val matchingIndex = openElements.indexOfLast { it.tagName == name }
        if (matchingIndex >= 0) {
            while (openElements.size > matchingIndex) openElements.removeAt(openElements.lastIndex)
        }
    }

    private fun applyImpliedEndTags(incomingTag: String) {
        val closeCurrent = when (incomingTag) {
            "li" -> setOf("li")
            "dt", "dd" -> setOf("dt", "dd")
            "p" -> setOf("p")
            "option" -> setOf("option")
            "h1", "h2", "h3", "h4", "h5", "h6" ->
                setOf("h1", "h2", "h3", "h4", "h5", "h6")
            else -> emptySet()
        }
        val effectiveClose = if (incomingTag in BLOCK_TAGS) {
            closeCurrent + "p"
        } else {
            closeCurrent
        }
        if (effectiveClose.isEmpty()) return
        val index = openElements.indexOfLast { it.tagName in effectiveClose }
        if (index >= 0) {
            while (openElements.size > index) openElements.removeAt(openElements.lastIndex)
        }
    }

    private fun ensureHtml(): HtmlElement {
        html?.let { return it }
        val element = HtmlElement("html")
        append(document, element)
        html = element
        return element
    }

    private fun ensureHead(): HtmlElement {
        head?.let { return it }
        val element = HtmlElement("head")
        append(ensureHtml(), element)
        head = element
        return element
    }

    private fun ensureBody(): HtmlElement {
        body?.let { return it }
        val element = HtmlElement("body")
        append(ensureHead().parent ?: ensureHtml(), element)
        body = element
        inHead = false
        return element
    }

    private fun currentParentOrBody(): HtmlNode {
        if (openElements.isNotEmpty()) return openElements.last()
        return ensureBody()
    }

    private fun currentParentOrDocument(): HtmlNode =
        openElements.lastOrNull() ?: if (inHead) ensureHead() else ensureBody()

    private fun append(parent: HtmlNode, child: HtmlNode) {
        nodeCount++
        if (nodeCount > limits.maxNodes) {
            throw HtmlParseException("HTML DOM node count exceeds configured limit.")
        }
        parent.appendChild(child)
    }

    companion object {
        private val VOID_ELEMENTS = setOf(
            "area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr",
        )
        private val HEAD_CONTENT_TAGS = setOf(
            "base", "link", "meta", "title", "style", "script", "noscript",
        )
        private val BLOCK_TAGS = setOf(
            "address", "article", "aside", "blockquote", "div", "dl", "fieldset",
            "footer", "form", "h1", "h2", "h3", "h4", "h5", "h6", "header",
            "hr", "main", "nav", "ol", "p", "pre", "section", "table", "ul",
        )
    }
}
