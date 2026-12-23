package com.rain.browser.engine.webplatform

import java.net.URI
import java.util.ArrayDeque
import java.util.Locale

/** B4 bounded Web Platform primitives. This package deliberately performs no layout or I/O. */
sealed class HtmlToken {
    data class StartTag(val name: String, val attributes: Map<String, String>, val selfClosing: Boolean) : HtmlToken()
    data class EndTag(val name: String) : HtmlToken()
    data class Text(val value: String) : HtmlToken()
    data class Comment(val value: String) : HtmlToken()
    data class Doctype(val name: String) : HtmlToken()
}

class HtmlTokenizer(private val maxInputLength: Int = 1_048_576) {
    fun tokenize(input: String): List<HtmlToken> {
        require(input.length <= maxInputLength) { "HTML input exceeds configured limit" }
        val tokens = ArrayList<HtmlToken>()
        fun appendText(value: String) {
            if (value.isEmpty()) return
            val previous = tokens.lastOrNull()
            if (previous is HtmlToken.Text) {
                tokens[tokens.lastIndex] = HtmlToken.Text(previous.value + value)
            } else {
                tokens += HtmlToken.Text(value)
            }
        }
        var index = 0
        while (index < input.length) {
            if (input.startsWith("<!--", index)) {
                val end = input.indexOf("-->", index + 4)
                val stop = if (end < 0) input.length else end
                tokens += HtmlToken.Comment(input.substring(index + 4, stop))
                index = if (end < 0) input.length else end + 3
                continue
            }
            if (input.regionMatches(index, "<!doctype", 0, 9, ignoreCase = true)) {
                val end = input.indexOf('>', index + 9)
                val stop = if (end < 0) input.length else end
                val name = input.substring(index + 9, stop).trim().substringBefore(' ').ifBlank { "html" }
                tokens += HtmlToken.Doctype(name.lowercase(Locale.ROOT))
                index = if (end < 0) input.length else end + 1
                continue
            }
            if (input[index] == '<' && index + 1 < input.length &&
                (input[index + 1].isLetter() || input[index + 1] == '/' )
            ) {
                val end = findTagEnd(input, index + 1)
                if (end < 0) {
                    appendText(input.substring(index))
                    break
                }
                val raw = input.substring(index + 1, end)
                val closing = raw.startsWith("/")
                val body = raw.removePrefix("/").trim()
                val selfClosing = hasSelfClosingFlag(body)
                val content = if (selfClosing) body.dropLast(1).trimEnd() else body
                val name = content.takeWhile { !it.isWhitespace() && it != '/' }.lowercase(Locale.ROOT)
                if (name.isNotEmpty()) {
                    if (closing) tokens += HtmlToken.EndTag(name)
                    else {
                        tokens += HtmlToken.StartTag(name, parseAttributes(content.drop(name.length)), selfClosing)
                        if (name in setOf("script", "style", "title", "textarea")) {
                            val closeMatch = Regex("</" + name + "\\s*>", RegexOption.IGNORE_CASE).find(input, end + 1)
                            val rawText = if (closeMatch == null) input.substring(end + 1)
                                else input.substring(end + 1, closeMatch.range.first)
                            if (rawText.isNotEmpty()) {
                                val textValue = if (name == "title" || name == "textarea") decodeEntities(rawText) else rawText
                                appendText(textValue)
                            }
                            if (closeMatch == null) break
                            tokens += HtmlToken.EndTag(name)
                            index = closeMatch.range.last + 1
                            continue
                        }
                    }
                    index = end + 1
                    continue
                }
            }
            val next = input.indexOf('<', index + 1).let { if (it < 0) input.length else it }
            appendText(decodeEntities(input.substring(index, next)))
            index = next
        }
        return tokens
    }


    private enum class AttributeState {
        BEFORE_ATTRIBUTE_NAME,
        ATTRIBUTE_NAME,
        AFTER_ATTRIBUTE_NAME,
        BEFORE_ATTRIBUTE_VALUE,
        DOUBLE_QUOTED_VALUE,
        SINGLE_QUOTED_VALUE,
        UNQUOTED_VALUE,
        AFTER_QUOTED_VALUE
    }

    private fun hasSelfClosingFlag(source: String): Boolean {
        var index = 0
        while (index < source.length && !source[index].isWhitespace() && source[index] != '/') index++
        var state = AttributeState.BEFORE_ATTRIBUTE_NAME

        while (index < source.length) {
            val character = source[index]
            when (state) {
                AttributeState.BEFORE_ATTRIBUTE_NAME -> when {
                    character.isWhitespace() -> index++
                    character == '/' -> {
                        if (index == source.lastIndex) return true
                        index++
                    }
                    else -> state = AttributeState.ATTRIBUTE_NAME
                }
                AttributeState.ATTRIBUTE_NAME -> when {
                    character.isWhitespace() -> {
                        state = AttributeState.AFTER_ATTRIBUTE_NAME
                        index++
                    }
                    character == '=' -> {
                        state = AttributeState.BEFORE_ATTRIBUTE_VALUE
                        index++
                    }
                    character == '/' -> {
                        if (index == source.lastIndex) return true
                        state = AttributeState.BEFORE_ATTRIBUTE_NAME
                        index++
                    }
                    else -> index++
                }
                AttributeState.AFTER_ATTRIBUTE_NAME -> when {
                    character.isWhitespace() -> index++
                    character == '=' -> {
                        state = AttributeState.BEFORE_ATTRIBUTE_VALUE
                        index++
                    }
                    character == '/' -> {
                        if (index == source.lastIndex) return true
                        state = AttributeState.BEFORE_ATTRIBUTE_NAME
                        index++
                    }
                    else -> state = AttributeState.ATTRIBUTE_NAME
                }
                AttributeState.BEFORE_ATTRIBUTE_VALUE -> when {
                    character.isWhitespace() -> index++
                    character == '"' -> {
                        state = AttributeState.DOUBLE_QUOTED_VALUE
                        index++
                    }
                    character == '\'' -> {
                        state = AttributeState.SINGLE_QUOTED_VALUE
                        index++
                    }
                    else -> state = AttributeState.UNQUOTED_VALUE
                }
                AttributeState.DOUBLE_QUOTED_VALUE -> {
                    if (character == '"') state = AttributeState.AFTER_QUOTED_VALUE
                    index++
                }
                AttributeState.SINGLE_QUOTED_VALUE -> {
                    if (character == '\'') state = AttributeState.AFTER_QUOTED_VALUE
                    index++
                }
                AttributeState.UNQUOTED_VALUE -> {
                    if (character.isWhitespace()) state = AttributeState.BEFORE_ATTRIBUTE_NAME
                    index++
                }
                AttributeState.AFTER_QUOTED_VALUE -> when {
                    character.isWhitespace() -> {
                        state = AttributeState.BEFORE_ATTRIBUTE_NAME
                        index++
                    }
                    character == '/' -> {
                        if (index == source.lastIndex) return true
                        state = AttributeState.BEFORE_ATTRIBUTE_NAME
                        index++
                    }
                    character == '=' -> {
                        state = AttributeState.BEFORE_ATTRIBUTE_VALUE
                        index++
                    }
                    else -> state = AttributeState.BEFORE_ATTRIBUTE_NAME
                }
            }
        }
        return false
    }

    private fun findTagEnd(input: String, start: Int): Int {
        var quote: Char? = null
        for (i in start until input.length) {
            val ch = input[i]
            if (quote != null) {
                if (ch == quote) quote = null
            } else if (ch == '"' || ch == '\'') quote = ch
            else if (ch == '>') return i
        }
        return -1
    }

    private fun parseAttributes(source: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        var i = 0
        while (i < source.length) {
            while (i < source.length && (source[i].isWhitespace() || source[i] == '/')) i++
            val start = i
            while (i < source.length && !source[i].isWhitespace() && source[i] !in "=/") i++
            if (start == i) { i++; continue }
            val name = source.substring(start, i).lowercase(Locale.ROOT)
            while (i < source.length && source[i].isWhitespace()) i++
            var value = ""
            if (i < source.length && source[i] == '=') {
                i++
                while (i < source.length && source[i].isWhitespace()) i++
                if (i < source.length && (source[i] == '"' || source[i] == '\'')) {
                    val quote = source[i++]
                    val valueStart = i
                    while (i < source.length && source[i] != quote) i++
                    value = source.substring(valueStart, i)
                    if (i < source.length) i++
                } else {
                    val valueStart = i
                    while (i < source.length && !source[i].isWhitespace()) i++
                    value = source.substring(valueStart, i)
                }
            }
            result.putIfAbsent(name, decodeEntities(value))
        }
        return result
    }

    private fun decodeEntities(value: String): String {
        val named = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'")
        return Regex("&(#x[0-9a-fA-F]+|#\\d+|[A-Za-z]+);").replace(value) { match ->
            val key = match.groupValues[1]
            when {
                key.startsWith("#x", true) -> key.drop(2).toIntOrNull(16)?.let(::validCodePoint)?.let { String(Character.toChars(it)) } ?: "\uFFFD"
                key.startsWith("#") -> key.drop(1).toIntOrNull()?.let(::validCodePoint)?.let { String(Character.toChars(it)) } ?: "\uFFFD"
                else -> named[key] ?: match.value
            }
        }
    }

    private fun validCodePoint(value: Int): Int? =
        value.takeIf { Character.isValidCodePoint(it) && it !in 0xD800..0xDFFF && it != 0 }
}

sealed class DomNode(val nodeName: String) : DomEventTarget() {
    var parent: DomNode? = null
        private set
    private val mutableChildNodes: MutableList<DomNode> = mutableListOf()
    val childNodes: List<DomNode> get() = mutableChildNodes.toList()
    val previousSibling: DomNode?
        get() = parent?.childNodes?.let { siblings -> siblings.getOrNull(siblings.indexOf(this) - 1) }
    val nextSibling: DomNode?
        get() = parent?.childNodes?.let { siblings -> siblings.getOrNull(siblings.indexOf(this) + 1) }

    fun appendChild(node: DomNode): DomNode {
        require(node !== this && !isAncestorOf(node)) { "DOM hierarchy request would create a cycle" }
        node.parent?.removeChild(node)
        mutableChildNodes += node
        node.parent = this
        return node
    }

    fun insertBefore(node: DomNode, reference: DomNode?): DomNode {
        if (reference == null) return appendChild(node)
        require(mutableChildNodes.contains(reference)) { "Reference node is not a child" }
        if (node === reference) return node
        require(node !== this && !isAncestorOf(node)) { "DOM hierarchy request would create a cycle" }
        node.parent?.removeChild(node)
        val insertionIndex = mutableChildNodes.indexOf(reference)
        check(insertionIndex >= 0) { "Reference node was detached during insertion" }
        mutableChildNodes.add(insertionIndex, node)
        node.parent = this
        return node
    }

    fun removeChild(node: DomNode): DomNode {
        require(mutableChildNodes.remove(node)) { "Node is not a child" }
        node.parent = null
        return node
    }

    fun replaceChild(replacement: DomNode, old: DomNode): DomNode {
        require(mutableChildNodes.contains(old)) { "Node is not a child" }
        if (replacement === old) return old
        require(replacement !== this && !isAncestorOf(replacement)) { "DOM hierarchy request would create a cycle" }
        replacement.parent?.removeChild(replacement)
        val replacementIndex = mutableChildNodes.indexOf(old)
        check(replacementIndex >= 0) { "Original node was detached during replacement" }
        mutableChildNodes[replacementIndex] = replacement
        replacement.parent = this
        old.parent = null
        return old
    }

    var textContent: String
        get() = when (this) {
            is DomText -> data
            is DomComment -> ""
            else -> childNodes.joinToString("") { it.textContent }
        }
        set(value) {
            if (this is DomText) {
                data = value
            } else if (this !is DomComment) {
                childNodes.toList().forEach { removeChild(it) }
                if (value.isNotEmpty()) appendChild(DomText(value))
            }
        }

    fun isAncestorOf(candidate: DomNode): Boolean {
        var current = parent
        while (current != null) {
            if (current === candidate) return true
            current = current.parent
        }
        return false
    }

    fun descendants(): Sequence<DomNode> = sequence {
        for (child in mutableChildNodes) {
            yield(child)
            yieldAll(child.descendants())
        }
    }
}

class DomDocument : DomNode("#document") {
    val documentElement: DomElement? get() = childNodes.filterIsInstance<DomElement>().firstOrNull { it.tagName == "html" }
    val head: DomElement? get() = documentElement?.childNodes?.filterIsInstance<DomElement>()?.firstOrNull { it.tagName == "head" }
    val body: DomElement? get() = documentElement?.childNodes?.filterIsInstance<DomElement>()?.firstOrNull { it.tagName == "body" }

    fun createElement(tagName: String): DomElement = DomElement(tagName.lowercase(Locale.ROOT))
    fun createTextNode(value: String): DomText = DomText(value)
    fun createComment(value: String): DomComment = DomComment(value)
    fun getElementById(id: String): DomElement? = descendants().filterIsInstance<DomElement>().firstOrNull { it.getAttribute("id") == id }
    fun getElementsByTagName(tagName: String): List<DomElement> =
        descendants().filterIsInstance<DomElement>().filter { tagName == "*" || it.tagName.equals(tagName, true) }.toList()
    fun getElementsByClassName(className: String): List<DomElement> =
        descendants().filterIsInstance<DomElement>().filter { className in it.classList }.toList()
}

class DomElement(tag: String) : DomNode(tag) {
    val tagName: String = tag.lowercase(Locale.ROOT)
    private val attributes = LinkedHashMap<String, String>()
    val classList: Set<String> get() = getAttribute("class").orEmpty().split(Regex("\\s+")).filter(String::isNotBlank).toSet()
    fun getAttribute(name: String): String? = attributes[name.lowercase(Locale.ROOT)]
    fun hasAttribute(name: String): Boolean = attributes.containsKey(name.lowercase(Locale.ROOT))
    fun setAttribute(name: String, value: String) { require(name.isNotBlank()); attributes[name.lowercase(Locale.ROOT)] = value }
    fun removeAttribute(name: String) { attributes.remove(name.lowercase(Locale.ROOT)) }
    fun attributeSnapshot(): Map<String, String> = attributes.toMap()
}
class DomText(var data: String) : DomNode("#text")
class DomComment(val data: String) : DomNode("#comment")

class HtmlParser(
    private val tokenizer: HtmlTokenizer = HtmlTokenizer(),
    private val maxNodes: Int = 100_000
) {
    private val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")
    private val headTags = setOf("base", "link", "meta", "title", "style", "script")
    private val blockTags = setOf("address", "article", "aside", "blockquote", "div", "dl", "fieldset", "footer", "form", "h1", "h2", "h3", "h4", "h5", "h6", "header", "hr", "main", "nav", "ol", "p", "pre", "section", "table", "ul")

    init {
        require(maxNodes >= 3) { "HTML node limit must include the document, head and body nodes" }
    }

    fun parse(html: String): DomDocument {
        val document = DomDocument()
        val htmlElement = document.createElement("html")
        val head = document.createElement("head")
        val body = document.createElement("body")
        document.appendChild(htmlElement)
        htmlElement.appendChild(head)
        htmlElement.appendChild(body)
        val stack = ArrayDeque<DomElement>()
        stack.addLast(body)
        var inHead = true
        var nodeCount = 3

        fun current(): DomElement = stack.last()
        fun append(node: DomNode) {
            nodeCount++
            require(nodeCount <= maxNodes) { "HTML node limit exceeded" }
            current().appendChild(node)
        }
        fun appendHead(node: DomNode) {
            nodeCount++
            require(nodeCount <= maxNodes) { "HTML node limit exceeded" }
            head.appendChild(node)
        }
        fun close(tag: String) {
            val found = stack.indexOfLast { it.tagName == tag }
            if (found >= 0) repeat(stack.size - found) { stack.removeLast() }
        }

        for (token in tokenizer.tokenize(html)) {
            when (token) {
                is HtmlToken.Doctype -> Unit
                is HtmlToken.Comment -> append(document.createComment(token.value))
                is HtmlToken.Text -> if (token.value.isNotEmpty()) {
                    when {
                        inHead && current().tagName in headTags -> append(document.createTextNode(token.value))
                        inHead && token.value.isBlank() -> appendHead(document.createTextNode(token.value))
                        else -> {
                            inHead = false
                            append(document.createTextNode(token.value))
                        }
                    }
                }
                is HtmlToken.StartTag -> {
                    val tag = token.name
                    if (tag == "html" || tag == "head" || tag == "body") {
                        if (tag == "body") inHead = false
                        continue
                    }
                    if (inHead && tag in headTags) {
                        val element = document.createElement(tag)
                        token.attributes.forEach(element::setAttribute)
                        appendHead(element)
                        if (tag == "title" || tag == "style" || tag == "script") stack.addLast(element)
                        continue
                    }
                    inHead = false
                    if (tag in blockTags && stack.any { it.tagName == "p" }) close("p")
                    if (tag == "li") {
                        val listIndex = stack.indexOfLast { it.tagName == "ul" || it.tagName == "ol" }
                        val itemIndex = stack.indexOfLast { it.tagName == "li" }
                        if (itemIndex > listIndex) close("li")
                    }
                    if (tag == "tr") close("tr")
                    if (tag == "td" || tag == "th") { close("td"); close("th") }
                    val element = document.createElement(tag)
                    token.attributes.forEach(element::setAttribute)
                    append(element)
                    // In the HTML namespace, the self-closing flag is ignored for non-void elements.
                    if (tag !in voidTags) stack.addLast(element)
                }
                is HtmlToken.EndTag -> {
                    val tag = token.name
                    if (tag == "head") { inHead = false; stack.clear(); stack.addLast(body) }
                    else if (tag == "body" || tag == "html") stack.clear().also { stack.addLast(body) }
                    else if (tag !in voidTags) close(tag)
                }
            }
        }
        return document
    }
}

data class CssDeclaration(val property: String, val value: String, val important: Boolean)
data class CssRule(val selectors: List<String>, val declarations: List<CssDeclaration>, val order: Int)
data class CssSpecificity(val ids: Int, val classes: Int, val types: Int) : Comparable<CssSpecificity> {
    override fun compareTo(other: CssSpecificity): Int =
        compareValuesBy(this, other, CssSpecificity::ids, CssSpecificity::classes, CssSpecificity::types)
}

class CssParser {
    private fun splitSelectorList(source: String): List<String>? {
        val selectors = mutableListOf<String>()
        val current = StringBuilder()
        var inAttribute = false
        var quote: Char? = null

        for (character in source) {
            if (quote != null) {
                current.append(character)
                if (character == quote) quote = null
                continue
            }
            if (inAttribute && (character == '"' || character == '\'')) {
                quote = character
                current.append(character)
                continue
            }
            when (character) {
                '[' -> {
                    if (inAttribute) return null
                    inAttribute = true
                    current.append(character)
                }
                ']' -> {
                    if (!inAttribute) return null
                    inAttribute = false
                    current.append(character)
                }
                ',' -> if (!inAttribute) {
                    val selector = current.toString().trim()
                    if (selector.isEmpty()) return null
                    selectors += selector
                    current.setLength(0)
                } else current.append(character)
                else -> current.append(character)
            }
        }
        if (inAttribute || quote != null) return null
        val last = current.toString().trim()
        if (last.isEmpty()) return null
        selectors += last
        return selectors
    }

    fun parse(css: String): List<CssRule> {
        require(css.length <= 262_144) { "Stylesheet exceeds configured limit" }
        val cleaned = css.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        // Nested/unsupported at-rules must not leak their inner declarations into the flat rule set.
        if (Regex("(?m)(?:^|[{};])\\s*@").containsMatchIn(cleaned)) return emptyList()
        val rules = mutableListOf<CssRule>()
        var declarationCount = 0
        var cursor = 0
        Regex("([^{}]+)\\{([^{}]*)\\}").findAll(cleaned).forEach { match ->
            if (match.range.first < cursor) return@forEach
            cursor = match.range.last + 1
            val selectors = splitSelectorList(match.groupValues[1]) ?: return@forEach
            require(selectors.size <= MAX_SELECTORS_PER_RULE) {
                "CSS rule exceeds the configured selector limit"
            }
            val declarations = match.groupValues[2].split(';').mapNotNull { raw ->
                val colon = raw.indexOf(':')
                if (colon <= 0) null else {
                    val property = raw.substring(0, colon).trim().lowercase(Locale.ROOT)
                    var value = raw.substring(colon + 1).trim()
                    val important = value.endsWith("!important", true)
                    if (important) value = value.dropLast(10).trim()
                    if (property.matches(Regex("[a-z-]{1,64}")) && value.length <= 512)
                        CssDeclaration(property, value, important) else null
                }
            }
            if (selectors.isNotEmpty() && declarations.isNotEmpty()) {
                declarationCount += declarations.size
                require(declarationCount <= MAX_DECLARATIONS) {
                    "Stylesheet exceeds the configured CSS declaration limit"
                }
                require(rules.size < MAX_RULES) { "Stylesheet exceeds the configured CSS rule limit" }
                rules += CssRule(selectors, declarations, rules.size)
            }
        }
        return rules
    }

    companion object {
        const val MAX_RULES = 4096
        const val MAX_DECLARATIONS = 16_384
        const val MAX_SELECTORS_PER_RULE = 256
    }
}

class CssStyleEngine(private val inheritedProperties: Set<String> = setOf(
    "color", "font-family", "font-size", "font-style", "font-weight", "line-height", "text-align", "visibility"
)) {
    private val supported = setOf(
        "color", "background-color", "opacity", "display", "visibility", "position", "top", "right", "bottom", "left",
        "width", "height", "min-width", "min-height", "max-width", "max-height", "margin", "margin-top", "margin-right",
        "margin-bottom", "margin-left", "padding", "padding-top", "padding-right", "padding-bottom", "padding-left",
        "border", "border-color", "border-width", "border-style",
        "border-top", "border-right", "border-bottom", "border-left",
        "border-top-color", "border-right-color", "border-bottom-color", "border-left-color",
        "border-top-width", "border-right-width", "border-bottom-width", "border-left-width",
        "border-top-style", "border-right-style", "border-bottom-style", "border-left-style",
        "font-family", "font-size", "font-style", "font-weight",
        "line-height", "text-align", "text-decoration", "white-space", "overflow", "z-index"
    )

    fun compute(element: DomElement, rules: List<CssRule>, parentStyle: Map<String, String> = emptyMap()): Map<String, String> {
        val winners = LinkedHashMap<String, Triple<Boolean, Pair<CssSpecificity, Int>, String>>()
        for (rule in rules) {
            val specificity = rule.selectors.mapNotNull { selector -> specificityIfMatches(element, selector) }.maxOrNull() ?: continue
            for (declaration in rule.declarations) {
                if (declaration.property !in supported) continue
                val rank = declaration.important to (specificity to rule.order)
                val old = winners[declaration.property]
                if (old == null || compareRank(rank, old.first to old.second) >= 0)
                    winners[declaration.property] = Triple(declaration.important, specificity to rule.order, declaration.value)
            }
        }
        val result = LinkedHashMap<String, String>()
        parentStyle.filterKeys { it in inheritedProperties }.forEach(result::put)
        winners.forEach { (key, value) -> result[key] = value.third }
        return result
    }

    private fun compareRank(a: Pair<Boolean, Pair<CssSpecificity, Int>>, b: Pair<Boolean, Pair<CssSpecificity, Int>>): Int {
        if (a.first != b.first) return if (a.first) 1 else -1
        val spec = a.second.first.compareTo(b.second.first)
        return if (spec != 0) spec else a.second.second.compareTo(b.second.second)
    }

    private fun specificityIfMatches(element: DomElement, selector: String): CssSpecificity? {
        val parts = splitSelectorParts(selector) ?: return null
        if (parts.isEmpty() || parts.any { !isValidCompoundSelector(it) }) return null
        if (!matchesCompound(element, parts.last())) return null
        var ancestor = element.parent as? DomElement
        for (i in parts.size - 2 downTo 0) {
            while (ancestor != null && !matchesCompound(ancestor, parts[i])) ancestor = ancestor.parent as? DomElement
            if (ancestor == null) return null
            ancestor = ancestor.parent as? DomElement
        }
        return parts.fold(CssSpecificity(0, 0, 0)) { total, part ->
            val simpleSelector = stripAttributeSelectors(part)
            val ids = Regex("#[\\w-]+").findAll(simpleSelector).count()
            val classes = Regex("\\.[\\w-]+").findAll(simpleSelector).count() + part.count { it == '[' }
            val typeSelector = simpleSelector.substringBefore('#').substringBefore('.')
            val types = if (typeSelector.isNotBlank() && typeSelector != "*") 1 else 0
            CssSpecificity(total.ids + ids, total.classes + classes, total.types + types)
        }
    }

    private fun splitSelectorParts(selector: String): List<String>? {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var inAttribute = false
        var quote: Char? = null

        for (character in selector.trim()) {
            if (quote != null) {
                current.append(character)
                if (character == quote) quote = null
                continue
            }
            if (inAttribute && (character == '"' || character == '\'')) {
                quote = character
                current.append(character)
                continue
            }
            when (character) {
                '[' -> {
                    if (inAttribute) return null
                    inAttribute = true
                    current.append(character)
                }
                ']' -> {
                    if (!inAttribute) return null
                    inAttribute = false
                    current.append(character)
                }
                else -> if (character.isWhitespace() && !inAttribute) {
                    if (current.isNotEmpty()) {
                        parts += current.toString()
                        current.setLength(0)
                    }
                } else {
                    current.append(character)
                }
            }
        }
        if (inAttribute || quote != null) return null
        if (current.isNotEmpty()) parts += current.toString()
        return parts
    }

    private fun isValidCompoundSelector(selector: String): Boolean {
        var index = 0
        var hasSimpleSelector = false

        fun isIdentifierStart(character: Char): Boolean =
            character == '_' || character.isLetter()

        fun isIdentifierCharacter(character: Char): Boolean =
            character == '_' || character == '-' || character.isLetterOrDigit()

        fun consumeIdentifier(): Boolean {
            if (index >= selector.length || !isIdentifierStart(selector[index])) return false
            index++
            while (index < selector.length && isIdentifierCharacter(selector[index])) index++
            return true
        }

        if (index < selector.length && selector[index] == '*') {
            index++
            hasSimpleSelector = true
        } else if (consumeIdentifier()) {
            hasSimpleSelector = true
        }

        while (index < selector.length) {
            when (selector[index]) {
                '#', '.' -> {
                    index++
                    if (!consumeIdentifier()) return false
                    hasSimpleSelector = true
                }
                '[' -> {
                    index++
                    if (!consumeIdentifier()) return false
                    while (index < selector.length && selector[index].isWhitespace()) index++
                    if (index < selector.length && selector[index] == '=') {
                        index++
                        while (index < selector.length && selector[index].isWhitespace()) index++
                        if (index >= selector.length) return false
                        val quote = selector[index].takeIf { it == '"' || it == '\'' }
                        if (quote != null) {
                            index++
                            val valueStart = index
                            while (index < selector.length && selector[index] != quote) index++
                            if (index == selector.length) return false
                            if (index == valueStart) {
                                // Empty attribute values are valid.
                            }
                            index++
                        } else {
                            val valueStart = index
                            while (index < selector.length &&
                                !selector[index].isWhitespace() && selector[index] != ']'
                            ) index++
                            if (index == valueStart) return false
                        }
                        while (index < selector.length && selector[index].isWhitespace()) index++
                    }
                    if (index >= selector.length || selector[index] != ']') return false
                    index++
                    hasSimpleSelector = true
                }
                else -> return false
            }
        }
        return hasSimpleSelector
    }

    private fun stripAttributeSelectors(selector: String): String {
        val result = StringBuilder()
        var inAttribute = false
        var quote: Char? = null
        for (character in selector) {
            if (inAttribute) {
                if (quote != null) {
                    if (character == quote) quote = null
                } else when (character) {
                    '"', '\'' -> quote = character
                    ']' -> inAttribute = false
                }
            } else if (character == '[') {
                inAttribute = true
            } else {
                result.append(character)
            }
        }
        return result.toString()
    }

    private fun matchesCompound(element: DomElement, selector: String): Boolean {
        val simpleSelector = stripAttributeSelectors(selector)
        val type = simpleSelector.substringBefore('#').substringBefore('.')
        if (type.isNotBlank() && type != "*" && !element.tagName.equals(type, true)) return false
        Regex("#([\\w-]+)").findAll(simpleSelector).forEach {
            if (element.getAttribute("id") != it.groupValues[1]) return false
        }
        Regex("\\.([\\w-]+)").findAll(simpleSelector).forEach {
            if (it.groupValues[1] !in element.classList) return false
        }
        Regex("""\[([\w-]+)(?:\s*(=)\s*(?:"([^"]*)"|'([^']*)'|([^\s\]]+)))?\]""")
            .findAll(selector).forEach {
                val value = element.getAttribute(it.groupValues[1]) ?: return false
                val expected = when {
                    it.groups[2] == null -> null
                    it.groups[3] != null -> it.groups[3]!!.value
                    it.groups[4] != null -> it.groups[4]!!.value
                    it.groups[5] != null -> it.groups[5]!!.value
                    else -> null
                }
                if (expected != null && value != expected) return false
            }
        return true
    }
}

class DomEvent(val type: String, val bubbles: Boolean = false, val cancelable: Boolean = false) {
    init {
        require(type.isNotBlank()) { "Event type must not be blank" }
    }

    var target: DomEventTarget? = null
        internal set
    var currentTarget: DomEventTarget? = null
        internal set
    var eventPhase: Int = NONE
        private set
    var defaultPrevented: Boolean = false
        private set
    var propagationStopped: Boolean = false
        private set
    private var immediatePropagationStopped: Boolean = false
    internal var dispatching: Boolean = false
        private set

    fun preventDefault() {
        if (cancelable) defaultPrevented = true
    }

    fun stopPropagation() {
        propagationStopped = true
    }

    fun stopImmediatePropagation() {
        propagationStopped = true
        immediatePropagationStopped = true
    }

    internal fun beginDispatch(dispatchTarget: DomEventTarget) {
        check(!dispatching) { "Event is already being dispatched" }
        dispatching = true
        target = dispatchTarget
        currentTarget = null
        eventPhase = NONE
        propagationStopped = false
        immediatePropagationStopped = false
    }

    internal fun setCurrentTarget(dispatchTarget: DomEventTarget?, phase: Int) {
        currentTarget = dispatchTarget
        eventPhase = phase
    }

    internal fun resetImmediatePropagation() {
        immediatePropagationStopped = false
    }

    internal fun isImmediatePropagationStopped(): Boolean = immediatePropagationStopped

    internal fun finishDispatch() {
        currentTarget = null
        eventPhase = NONE
        dispatching = false
        immediatePropagationStopped = false
    }

    companion object {
        const val NONE = 0
        const val CAPTURING_PHASE = 1
        const val AT_TARGET = 2
        const val BUBBLING_PHASE = 3
    }
}

open class DomEventTarget {
    internal class Listener(
        val callback: (DomEvent) -> Unit,
        val once: Boolean,
        val capture: Boolean,
        var removed: Boolean = false
    )

    private val listeners = LinkedHashMap<String, MutableList<Listener>>()

    fun addEventListener(
        type: String,
        once: Boolean = false,
        capture: Boolean = false,
        callback: (DomEvent) -> Unit
    ) {
        require(type.isNotBlank()) { "Event type must not be blank" }
        val entries = listeners.getOrPut(type) { mutableListOf() }
        if (entries.any { !it.removed && it.callback === callback && it.capture == capture }) return
        entries += Listener(callback, once, capture)
    }

    fun removeEventListener(type: String, callback: (DomEvent) -> Unit, capture: Boolean = false) {
        listeners[type]?.removeAll { listener ->
            val matches = listener.callback === callback && listener.capture == capture
            if (matches) listener.removed = true
            matches
        }
    }

    fun dispatchEvent(event: DomEvent): Boolean {
        event.beginDispatch(this)
        val ancestors = mutableListOf<DomNode>()
        if (this is DomNode) {
            var ancestor = parent
            while (ancestor != null) {
                ancestors += ancestor
                ancestor = ancestor.parent
            }
        }

        try {
            // Capture travels from the outermost ancestor toward the target.
            for (ancestor in ancestors.asReversed()) {
                if (event.propagationStopped) break
                invokeListeners(ancestor, event, capture = true, phase = DomEvent.CAPTURING_PHASE)
            }

            // Both listener groups run at target; stopPropagation does not suppress
            // other listeners on the same target, while stopImmediatePropagation does.
            if (!event.propagationStopped) {
                event.setCurrentTarget(this, DomEvent.AT_TARGET)
                event.resetImmediatePropagation()
                invokeListenerSnapshot(this, event, capture = true)
                if (!event.isImmediatePropagationStopped()) {
                    invokeListenerSnapshot(this, event, capture = false)
                }
            }

            // Bubble only when requested by the event.
            if (event.bubbles && !event.propagationStopped) {
                for (ancestor in ancestors) {
                    if (event.propagationStopped) break
                    invokeListeners(ancestor, event, capture = false, phase = DomEvent.BUBBLING_PHASE)
                }
            }
        } finally {
            event.finishDispatch()
        }

        return !event.defaultPrevented
    }

    private fun invokeListeners(target: DomEventTarget, event: DomEvent, capture: Boolean, phase: Int) {
        val enteringNewTarget = event.currentTarget !== target
        event.setCurrentTarget(target, phase)
        if (enteringNewTarget) event.resetImmediatePropagation()
        invokeListenerSnapshot(target, event, capture)
    }

    private fun invokeListenerSnapshot(target: DomEventTarget, event: DomEvent, capture: Boolean) {
        val snapshot = target.listeners[event.type]?.toList().orEmpty()
        for (listener in snapshot) {
            if (event.isImmediatePropagationStopped()) break
            if (listener.removed || listener.capture != capture) continue
            if (listener.once) target.removeListener(listener)
            listener.callback(event)
        }
    }

    private fun removeListener(listener: Listener) {
        listener.removed = true
        listeners.values.forEach { entries -> entries.remove(listener) }
    }
}

class WebEventLoop(
    private val maxMicrotasksPerCheckpoint: Int = 10_000,
    private val maxQueuedTasks: Int = 10_000,
    private val ownerThread: Thread = Thread.currentThread()
) {
    private data class Timer(val id: Long, val dueAt: Long, val order: Long, val callback: () -> Unit)
    private val tasks = ArrayDeque<() -> Unit>()
    private val microtasks = ArrayDeque<() -> Unit>()
    private val timers = mutableListOf<Timer>()
    private var nowMs = 0L
    private var nextId = 1L
    private var order = 0L
    private var closed = false

    init {
        require(maxMicrotasksPerCheckpoint > 0)
        require(maxQueuedTasks > 0)
    }

    @Synchronized fun queueTask(task: () -> Unit) {
        check(!closed)
        check(tasks.size + microtasks.size + timers.size < maxQueuedTasks) { "Task queue limit exceeded" }
        tasks.addLast(task)
    }
    @Synchronized fun queueMicrotask(task: () -> Unit) {
        check(!closed)
        check(tasks.size + microtasks.size + timers.size < maxQueuedTasks) { "Microtask queue limit exceeded" }
        microtasks.addLast(task)
    }
    @Synchronized fun setTimeout(delayMs: Long, callback: () -> Unit): Long {
        check(!closed); require(delayMs >= 0)
        check(tasks.size + microtasks.size + timers.size < maxQueuedTasks) { "Timer queue limit exceeded" }
        val dueAt = Math.addExact(nowMs, delayMs)
        val id = nextId++
        timers += Timer(id, dueAt, order++, callback)
        return id
    }
    @Synchronized fun clearTimeout(id: Long) { timers.removeAll { it.id == id } }
    fun runNextTask(): Boolean {
        check(Thread.currentThread() === ownerThread) { "Event loop must run on its owner thread" }
        val task = synchronized(this) { if (closed || tasks.isEmpty()) null else tasks.removeFirst() } ?: return false
        task()
        drainMicrotasks()
        return true
    }
    fun advanceTimeBy(deltaMs: Long) {
        check(Thread.currentThread() === ownerThread) { "Event loop time must advance on its owner thread" }
        require(deltaMs >= 0)
        synchronized(this) {
            check(!closed)
            nowMs = Math.addExact(nowMs, deltaMs)
            val dueTimers = timers.filter { it.dueAt <= nowMs }
                .sortedWith(compareBy<Timer> { it.dueAt }.thenBy { it.order })
            dueTimers.forEach { tasks.addLast(it.callback) }
            timers.removeAll { it.dueAt <= nowMs }
        }
    }
    private fun drainMicrotasks() {
        var count = 0
        while (true) {
            val task = synchronized(this) { if (closed || microtasks.isEmpty()) null else microtasks.removeFirst() } ?: break
            check(++count <= maxMicrotasksPerCheckpoint) { "Microtask checkpoint limit exceeded" }
            task()
        }
    }
    @Synchronized fun close() { closed = true; tasks.clear(); microtasks.clear(); timers.clear() }
    @Synchronized fun pendingTaskCount(): Int = tasks.size
    @Synchronized fun pendingMicrotaskCount(): Int = microtasks.size
}

class WebConsole(private val sink: (String, String) -> Unit) {
    fun log(message: String) = sink("log", message.take(4096))
    fun warn(message: String) = sink("warn", message.take(4096))
    fun error(message: String) = sink("error", message.take(4096))
}
class WebWindow(val document: DomDocument, val eventLoop: WebEventLoop, val console: WebConsole) {
    fun setTimeout(delayMs: Long, callback: () -> Unit): Long = eventLoop.setTimeout(delayMs, callback)
    fun clearTimeout(id: Long) = eventLoop.clearTimeout(id)
    fun queueMicrotask(callback: () -> Unit) = eventLoop.queueMicrotask(callback)
}

enum class ResourceKind { DOCUMENT, STYLESHEET, IMAGE, MEDIA, FONT, SCRIPT, OTHER }
data class ResourceRequest(
    val requestId: String,
    val documentGeneration: Long,
    val destination: String,
    val kind: ResourceKind,
    val accept: String = ""
)
enum class ResourceValidationError { INVALID_ID, INVALID_GENERATION, INVALID_URL, UNSAFE_SCHEME, URL_TOO_LONG, INVALID_ACCEPT, CREDENTIALS_FORBIDDEN }
object ResourceRequestValidator {
    fun validate(request: ResourceRequest, currentGeneration: Long): ResourceValidationError? {
        if (request.requestId.isBlank() || request.requestId.length > 128 ||
            request.requestId.any { it.isISOControl() }
        ) return ResourceValidationError.INVALID_ID
        if (request.documentGeneration <= 0 || request.documentGeneration != currentGeneration) return ResourceValidationError.INVALID_GENERATION
        if (request.destination.length > 4096) return ResourceValidationError.URL_TOO_LONG
        if (request.accept.length > 256 || request.accept.any { it.isISOControl() }) return ResourceValidationError.INVALID_ACCEPT
        val uri = try { URI(request.destination) } catch (_: Exception) { return ResourceValidationError.INVALID_URL }
        if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https")) return ResourceValidationError.UNSAFE_SCHEME
        if (uri.host.isNullOrBlank() || uri.port !in -1..65_535) return ResourceValidationError.INVALID_URL
        if (uri.rawUserInfo != null) return ResourceValidationError.CREDENTIALS_FORBIDDEN
        return null
    }
}

data class ResourceResponse(
    val requestId: String,
    val documentGeneration: Long,
    val statusCode: Int,
    val mimeType: String,
    val contentLength: Long,
    val opaqueBodyHandle: String? = null
)
enum class ResourceResponseValidationError {
    REQUEST_MISMATCH, INVALID_GENERATION, INVALID_STATUS, INVALID_MIME_TYPE,
    INVALID_CONTENT_LENGTH, INVALID_BODY_HANDLE
}
object ResourceResponseValidator {
    const val MAX_CONTENT_LENGTH = 1_073_741_824L

    fun validate(
        request: ResourceRequest,
        response: ResourceResponse,
        currentGeneration: Long
    ): ResourceResponseValidationError? {
        if (response.requestId != request.requestId) return ResourceResponseValidationError.REQUEST_MISMATCH
        if (response.documentGeneration <= 0 ||
            response.documentGeneration != request.documentGeneration ||
            response.documentGeneration != currentGeneration
        ) return ResourceResponseValidationError.INVALID_GENERATION
        if (response.statusCode !in 100..599) return ResourceResponseValidationError.INVALID_STATUS
        if (response.mimeType.length !in 1..128 ||
            !response.mimeType.matches(Regex("[A-Za-z0-9!#$&^_.+-]+/[A-Za-z0-9!#$&^_.+-]+"))
        ) return ResourceResponseValidationError.INVALID_MIME_TYPE
        if (response.contentLength !in 0..MAX_CONTENT_LENGTH) {
            return ResourceResponseValidationError.INVALID_CONTENT_LENGTH
        }
        val handle = response.opaqueBodyHandle
        if (handle != null && (handle.isBlank() || handle.length > 128 || handle.any { it.isISOControl() })) {
            return ResourceResponseValidationError.INVALID_BODY_HANDLE
        }
        return null
    }
}

class WebPlatformSession(
    val documentGeneration: Long,
    private val htmlParser: HtmlParser = HtmlParser(),
    private val cssParser: CssParser = CssParser(),
    private val styleEngine: CssStyleEngine = CssStyleEngine()
) : AutoCloseable {
    private var closed = false
    var document: DomDocument? = null
        private set
    val eventLoop = WebEventLoop()

    init { require(documentGeneration > 0) }

    fun parseDocument(markup: String): DomDocument {
        check(!closed) { "Web Platform session is closed" }
        return htmlParser.parse(markup).also { document = it }
    }

    fun parseStylesheet(source: String): List<CssRule> {
        check(!closed) { "Web Platform session is closed" }
        return cssParser.parse(source)
    }

    fun computeStyle(
        element: DomElement,
        rules: List<CssRule>,
        parentStyle: Map<String, String> = emptyMap()
    ): Map<String, String> {
        check(!closed) { "Web Platform session is closed" }
        return styleEngine.compute(element, rules, parentStyle)
    }

    fun validateResourceRequest(request: ResourceRequest): ResourceValidationError? {
        check(!closed) { "Web Platform session is closed" }
        return ResourceRequestValidator.validate(request, documentGeneration)
    }

    fun validateResourceResponse(
        request: ResourceRequest,
        response: ResourceResponse
    ): ResourceResponseValidationError? {
        check(!closed) { "Web Platform session is closed" }
        return ResourceResponseValidator.validate(request, response, documentGeneration)
    }

    override fun close() {
        if (!closed) {
            closed = true
            eventLoop.close()
            document = null
        }
    }
}
