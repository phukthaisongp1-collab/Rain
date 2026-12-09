package com.rain.browser.browser.engine.html

internal sealed interface HtmlToken {
    data class Doctype(val name: String) : HtmlToken
    data class StartTag(
        val name: String,
        val attributes: List<Pair<String, String>>,
        val selfClosing: Boolean,
    ) : HtmlToken
    data class EndTag(val name: String) : HtmlToken
    data class Text(val data: String) : HtmlToken
    data class Comment(val data: String) : HtmlToken
    data object Eof : HtmlToken
}

internal class HtmlTokenizer(
    private val input: String,
    private val limits: HtmlParserLimits,
) {
    private var position = 0
    private var emittedTokens = 0
    private var rawTextTag: String? = null

    fun nextToken(): HtmlToken {
        if (position >= input.length) return counted(HtmlToken.Eof)

        rawTextTag?.let { tag ->
            val closing = findRawTextClosing(tag)
            if (closing < 0) {
                val text = input.substring(position)
                position = input.length
                rawTextTag = null
                val decoded = if (tag == "title" || tag == "textarea") {
                    decodeCharacterReferences(text)
                } else {
                    text
                }
                return counted(HtmlToken.Text(decoded))
            }
            if (closing > position) {
                val text = input.substring(position, closing)
                position = closing
                val decoded = if (tag == "title" || tag == "textarea") {
                    decodeCharacterReferences(text)
                } else {
                    text
                }
                return counted(HtmlToken.Text(decoded))
            }
            rawTextTag = null
        }

        if (input[position] != '<') {
            val start = position
            while (position < input.length && input[position] != '<') position++
            return counted(HtmlToken.Text(decodeCharacterReferences(input.substring(start, position))))
        }

        if (input.startsWith("<!--", position)) return readComment()
        if (input.regionMatches(position, "<!doctype", 0, 9, ignoreCase = true)) return readDoctype()
        if (input.startsWith("</", position)) return readEndTag()
        if (position + 1 < input.length && input[position + 1].isAsciiLetter()) {
            return readStartTag()
        }

        position++
        return counted(HtmlToken.Text("<"))
    }

    private fun findRawTextClosing(tag: String): Int {
        var candidate = input.indexOf("</$tag", startIndex = position, ignoreCase = true)
        while (candidate >= 0) {
            val afterName = candidate + tag.length + 2
            if (afterName >= input.length ||
                input[afterName].isWhitespace() ||
                input[afterName] == '>' ||
                input[afterName] == '/'
            ) {
                return candidate
            }
            candidate = input.indexOf("</$tag", startIndex = afterName, ignoreCase = true)
        }
        return -1
    }

    private fun readComment(): HtmlToken {
        position += 4
        val end = input.indexOf("-->", position)
        val data = if (end < 0) {
            input.substring(position).also { position = input.length }
        } else {
            input.substring(position, end).also { position = end + 3 }
        }
        return counted(HtmlToken.Comment(data))
    }

    private fun readDoctype(): HtmlToken {
        position += 9
        skipWhitespace()
        val start = position
        while (position < input.length && !input[position].isWhitespace() && input[position] != '>') {
            position++
        }
        val name = input.substring(start, position).ifEmpty { "html" }.lowercase()
        if (name.length > limits.maxNameLength) {
            throw HtmlParseException("Doctype name exceeds configured limit.")
        }
        skipUntilTagEnd()
        return counted(HtmlToken.Doctype(name))
    }

    private fun readEndTag(): HtmlToken {
        position += 2
        skipWhitespace()
        val start = position
        while (position < input.length && input[position].isTagNameCharacter()) position++
        val name = input.substring(start, position).lowercase()
        if (name.length > limits.maxNameLength) {
            throw HtmlParseException("Tag name exceeds configured limit.")
        }
        skipUntilTagEnd()
        return if (name.isEmpty()) counted(HtmlToken.Text("</"))
        else counted(HtmlToken.EndTag(name))
    }

    private fun readStartTag(): HtmlToken {
        position++
        val nameStart = position
        while (position < input.length && input[position].isTagNameCharacter()) position++
        val name = input.substring(nameStart, position).lowercase()
        if (name.length > limits.maxNameLength) {
            throw HtmlParseException("Tag name exceeds configured limit.")
        }
        val attributes = linkedMapOf<String, String>()
        var selfClosing = false

        while (position < input.length) {
            skipWhitespace()
            if (position >= input.length) break
            when (input[position]) {
                '>' -> {
                    position++
                    break
                }
                '/' -> {
                    position++
                    skipWhitespace()
                    if (position < input.length && input[position] == '>') {
                        position++
                        selfClosing = true
                        break
                    }
                }
                else -> {
                    val attrStart = position
                    while (position < input.length &&
                        !input[position].isWhitespace() &&
                        input[position] !in charArrayOf('=', '>', '/')
                    ) {
                        position++
                    }
                    if (position == attrStart) {
                        position++
                        continue
                    }
                    val attrName = input.substring(attrStart, position).lowercase()
                    skipWhitespace()
                    var value = ""
                    if (position < input.length && input[position] == '=') {
                        position++
                        skipWhitespace()
                        value = readAttributeValue()
                    }
                    if (attrName.length > limits.maxNameLength) {
                        throw HtmlParseException("Attribute name exceeds configured limit.")
                    }
                    if (value.length > limits.maxAttributeValueLength) {
                        throw HtmlParseException("Attribute value exceeds configured limit.")
                    }
                    if (attributes.size < limits.maxAttributesPerElement) {
                        attributes.putIfAbsent(attrName, decodeCharacterReferences(value))
                    } else {
                        throw HtmlParseException("Element exceeds configured attribute count.")
                    }
                }
            }
        }

        if (name in RAW_TEXT_TAGS && !selfClosing) rawTextTag = name
        return counted(
            HtmlToken.StartTag(name, attributes.entries.map { it.key to it.value }, selfClosing)
        )
    }

    private fun readAttributeValue(): String {
        if (position >= input.length) return ""
        val quote = input[position]
        if (quote == '"' || quote == '\'') {
            position++
            val start = position
            while (position < input.length && input[position] != quote) position++
            val value = input.substring(start, position)
            if (position < input.length) position++
            return value
        }

        val start = position
        while (position < input.length && !input[position].isWhitespace() && input[position] != '>') {
            position++
        }
        return input.substring(start, position)
    }

    private fun skipWhitespace() {
        while (position < input.length && input[position].isWhitespace()) position++
    }

    private fun skipUntilTagEnd() {
        while (position < input.length && input[position] != '>') position++
        if (position < input.length) position++
    }

    private fun counted(token: HtmlToken): HtmlToken {
        emittedTokens++
        if (emittedTokens > limits.maxTokens) {
            throw HtmlParseException("HTML token count exceeds configured limit.")
        }
        return token
    }

    private fun decodeCharacterReferences(value: String): String {
        if (!value.contains('&')) return value
        val output = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            if (value[index] != '&') {
                output.append(value[index++])
                continue
            }
            val semicolon = value.indexOf(';', index + 1)
            if (semicolon < 0 || semicolon - index > 32) {
                output.append(value[index++])
                continue
            }
            val entity = value.substring(index + 1, semicolon)
            val decoded = decodeEntity(entity)
            if (decoded == null) {
                output.append(value[index++])
            } else {
                output.append(decoded)
                index = semicolon + 1
            }
        }
        return output.toString()
    }

    private fun decodeEntity(entity: String): String? {
        if (entity.startsWith("#x", ignoreCase = true)) {
            val codePoint = entity.drop(2).toIntOrNull(16) ?: return null
            return codePointToString(codePoint)
        }
        if (entity.startsWith('#')) {
            val codePoint = entity.drop(1).toIntOrNull() ?: return null
            return codePointToString(codePoint)
        }
        return NAMED_ENTITIES[entity]
    }

    private fun codePointToString(codePoint: Int): String {
        val safe = if (
            codePoint <= 0 ||
            codePoint > Character.MAX_CODE_POINT ||
            codePoint in 0xD800..0xDFFF
        ) 0xFFFD else codePoint
        return String(Character.toChars(safe))
    }

    private fun Char.isAsciiLetter(): Boolean =
        this in 'A'..'Z' || this in 'a'..'z'

    private fun Char.isTagNameCharacter(): Boolean =
        isLetterOrDigit() || this in charArrayOf('-', ':', '_')

    companion object {
        private val RAW_TEXT_TAGS = setOf("script", "style", "title", "textarea")
        private val NAMED_ENTITIES = mapOf(
            "amp" to "&",
            "lt" to "<",
            "gt" to ">",
            "quot" to "\"",
            "apos" to "'",
            "nbsp" to "\u00A0",
            "copy" to "\u00A9",
            "reg" to "\u00AE",
        )
    }
}
