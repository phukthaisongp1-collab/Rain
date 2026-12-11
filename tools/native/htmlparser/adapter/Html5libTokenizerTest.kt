package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.common.TokenHandler
import nu.validator.htmlparser.common.XmlViolationPolicy
import nu.validator.htmlparser.impl.ElementName
import nu.validator.htmlparser.impl.ErrorReportingTokenizer
import nu.validator.htmlparser.impl.HtmlAttributes
import nu.validator.htmlparser.impl.Tokenizer
import nu.validator.htmlparser.impl.UTF16Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xml.sax.ErrorHandler
import org.xml.sax.SAXException
import org.xml.sax.SAXParseException

class Html5libTokenizerTest {
    @Test
    fun matchesPinnedTokenizerCorpus() {
        val paths = resourceText("/html5lib-tests/index.txt")
            .lineSequence()
            .filter { it.startsWith("tokenizer/") }
            .toList()
        assertEquals("Unexpected pinned tokenizer corpus file count", 14, paths.size)

        var passed = 0
        var skipped = 0
        val failures = mutableListOf<String>()

        for (path in paths) {
            val source = resourceText("/html5lib-tests/" + path)
                .replace("\\\\u", "\\u")
            val root = JsonReader(source).parse() as? Map<*, *>
                ?: error("Invalid tokenizer JSON root in " + path)
            val tests = (root["tests"] ?: root["xmlViolationTests"]) as? List<*>
                ?: error("Tokenizer test array missing in " + path)
            val xmlViolationMode = root["tests"] == null

            for ((caseIndex, rawCase) in tests.withIndex()) {
                val testCase = rawCase as? Map<*, *>
                    ?: error("Invalid tokenizer case in " + path)
                val description = testCase["description"] as? String ?: "case " + caseIndex
                val input = testCase["input"] as? String ?: ""
                val expected = testCase["output"] as? List<*>
                    ?: error("Expected token array missing: " + description)
                val initialStates = testCase["initialStates"] as? List<*>
                val stateRuns = initialStates ?: listOf(null)
                var lastStartTag = testCase["lastStartTag"] as? String

                for (rawState in stateRuns) {
                    try {
                        val contentModel = contentModel(rawState as? String, lastStartTag)
                        if (contentModel != null && lastStartTag == null) {
                            lastStartTag = contentModel.endTag
                        }
                        val actual = tokenize(input, contentModel, xmlViolationMode)
                        if (actual == expected) {
                            passed++
                        } else if (failures.size < MAX_FAILURES) {
                            failures += path + " case " + caseIndex + " (" + description +
                                "): expected=" + expected + " actual=" + actual
                        }
                    } catch (error: Throwable) {
                        if (failures.size < MAX_FAILURES) {
                            failures += path + " case " + caseIndex + " (" + description +
                                ") threw " + error.javaClass.simpleName + ": " + error.message
                        }
                    }
                }
            }
        }

        val summary = "html5lib tokenizer: passed=" + passed +
            " failed=" + failures.size + " skipped=" + skipped + " files=" + paths.size
        println(summary)
        assertTrue(summary + "\n" + failures.joinToString("\n"), failures.isEmpty() && passed > 0)
    }

    private data class ContentModel(val flag: Int, val endTag: String)

    private fun contentModel(state: String?, lastStartTag: String?): ContentModel? {
        if (state == null) return null
        val tag = lastStartTag ?: when (state) {
            "PLAINTEXT state" -> "plaintext"
            "Script data state" -> "script"
            else -> "xmp"
        }
        val flag = when (state) {
            "Data state" -> Tokenizer.DATA
            "RCDATA state" -> Tokenizer.RCDATA
            "RAWTEXT state" -> Tokenizer.RAWTEXT
            "Script data state" -> Tokenizer.SCRIPT_DATA
            "PLAINTEXT state" -> Tokenizer.PLAINTEXT
            "CDATA section state" -> Tokenizer.CDATA_SECTION
            else -> error("Unsupported html5lib tokenizer initial state: " + state)
        }
        return ContentModel(flag, tag)
    }

    private fun tokenize(
        input: String,
        contentModel: ContentModel?,
        xmlViolationMode: Boolean,
    ): List<Any?> {
        val handler = JsonTokenHandler(contentModel)
        val tokenizer = ErrorReportingTokenizer(handler)
        val policy = if (xmlViolationMode) {
            XmlViolationPolicy.ALTER_INFOSET
        } else {
            XmlViolationPolicy.ALLOW
        }
        tokenizer.setCommentPolicy(policy)
        tokenizer.setContentNonXmlCharPolicy(policy)
        tokenizer.setContentSpacePolicy(XmlViolationPolicy.ALLOW)
        tokenizer.setNamePolicy(policy)
        tokenizer.setXmlnsPolicy(policy)
        tokenizer.setErrorHandler(handler)

        tokenizer.start()
        try {
            val characters = input.toCharArray()
            val buffer = UTF16Buffer(characters, 0, characters.size)
            var lastWasCarriageReturn = false
            while (buffer.hasMore()) {
                buffer.adjust(lastWasCarriageReturn)
                if (buffer.hasMore()) {
                    lastWasCarriageReturn = tokenizer.tokenizeBuffer(buffer)
                }
            }
            tokenizer.eof()
        } finally {
            tokenizer.end()
        }
        return handler.tokens
    }

    private class JsonTokenHandler(
        private val contentModel: ContentModel?,
    ) : TokenHandler, ErrorHandler {
        private val characters = StringBuilder()
        val tokens = mutableListOf<Any?>()

        override fun startTokenization(self: Tokenizer) {
            if (contentModel != null) {
                self.setStateAndEndTagExpectation(contentModel.flag, contentModel.endTag)
            }
        }

        override fun wantsComments(): Boolean = true

        override fun doctype(
            name: String?,
            publicIdentifier: String?,
            systemIdentifier: String?,
            forceQuirks: Boolean,
        ) {
            flushCharacters()
            tokens.add(listOf(
                "DOCTYPE",
                name,
                publicIdentifier,
                systemIdentifier,
                !forceQuirks,
            ))
        }

        override fun startTag(
            eltName: ElementName,
            attributes: HtmlAttributes,
            selfClosing: Boolean,
        ) {
            flushCharacters()
            val values = linkedMapOf<String, Any?>()
            for (index in 0 until attributes.length) {
                values[attributes.getQNameNoBoundsCheck(index)] =
                    attributes.getValueNoBoundsCheck(index)
            }
            val token = mutableListOf<Any?>("StartTag", eltName.name, values)
            if (selfClosing) token += true
            tokens.add(token)
        }

        override fun endTag(eltName: ElementName) {
            flushCharacters()
            tokens.add(listOf("EndTag", eltName.name))
        }

        override fun comment(buf: CharArray, start: Int, length: Int) {
            flushCharacters()
            tokens.add(listOf("Comment", String(buf, start, length)))
        }

        override fun processingInstruction(
            target: String,
            buf: CharArray,
            start: Int,
            length: Int,
        ) {
            flushCharacters()
            tokens.add(listOf("ProcessingInstruction", target, String(buf, start, length)))
        }

        override fun characters(buf: CharArray, start: Int, length: Int) {
            characters.append(buf, start, length)
        }

        override fun zeroOriginatingReplacementCharacter() {
            characters.append('\uFFFD')
        }

        override fun zeroOrReplacementCharacter() {
            characters.append('\u0000')
        }

        override fun eof() {
            flushCharacters()
        }

        override fun endTokenization() = Unit

        override fun cdataSectionAllowed(): Boolean = false

        override fun ensureBufferSpace(inputLength: Int) = Unit

        override fun error(exception: SAXParseException) = Unit

        override fun fatalError(exception: SAXParseException) {
            throw SAXException(exception)
        }

        override fun warning(exception: SAXParseException) = Unit

        private fun flushCharacters() {
            if (characters.isNotEmpty()) {
                tokens.add(listOf("Character", characters.toString()))
                characters.setLength(0)
            }
        }
    }

    private class JsonReader(private val source: String) {
        private var offset = 0

        fun parse(): Any? {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            require(offset == source.length) { "Trailing JSON content at offset " + offset }
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            require(offset < source.length) { "Unexpected end of JSON" }
            return when (source[offset]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val result = linkedMapOf<String, Any?>()
            if (consume('}')) return result
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                result[key] = parseValue()
                skipWhitespace()
                if (consume('}')) return result
                expect(',')
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val result = mutableListOf<Any?>()
            if (consume(']')) return result
            while (true) {
                result += parseValue()
                skipWhitespace()
                if (consume(']')) return result
                expect(',')
            }
        }

        private fun parseString(): String {
            expect('"')
            val result = StringBuilder()
            while (offset < source.length) {
                val current = source[offset++]
                when (current) {
                    '"' -> return result.toString()
                    '\\' -> {
                        require(offset < source.length) { "Incomplete JSON escape" }
                        when (val escaped = source[offset++]) {
                            '"' -> result.append('"')
                            '\\' -> result.append('\\')
                            '/' -> result.append('/')
                            'b' -> result.append('\b')
                            'f' -> result.append('\u000C')
                            'n' -> result.append('\n')
                            'r' -> result.append('\r')
                            't' -> result.append('\t')
                            'u' -> {
                                require(offset + 4 <= source.length) { "Incomplete Unicode escape" }
                                val codeUnit = source.substring(offset, offset + 4).toInt(16)
                                result.append(codeUnit.toChar())
                                offset += 4
                            }
                            else -> error("Invalid JSON escape: " + escaped)
                        }
                    }
                    else -> result.append(current)
                }
            }
            error("Unterminated JSON string")
        }

        private fun parseNumber(): Number {
            val start = offset
            while (offset < source.length && source[offset] in "-+0123456789.eE") {
                offset++
            }
            require(offset > start) { "Invalid JSON value at offset " + offset }
            val token = source.substring(start, offset)
            return if (token.contains('.') || token.contains('e', true)) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun <T> parseLiteral(literal: String, value: T): T {
            require(source.startsWith(literal, offset)) { "Invalid JSON literal at offset " + offset }
            offset += literal.length
            return value
        }

        private fun skipWhitespace() {
            while (offset < source.length && source[offset].isWhitespace()) offset++
        }

        private fun expect(character: Char) {
            require(offset < source.length && source[offset] == character) {
                "Expected '" + character + "' at offset " + offset
            }
            offset++
        }

        private fun consume(character: Char): Boolean {
            if (offset < source.length && source[offset] == character) {
                offset++
                return true
            }
            return false
        }
    }

    private fun resourceText(path: String): String {
        val stream = javaClass.getResourceAsStream(path)
            ?: error("Missing pinned html5lib tokenizer resource: " + path)
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private companion object {
        const val MAX_FAILURES = 30
    }
}
