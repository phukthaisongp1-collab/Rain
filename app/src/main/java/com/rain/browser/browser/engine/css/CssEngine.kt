package com.rain.browser.browser.engine.css

import com.rain.browser.browser.engine.html.HtmlElement
import com.rain.browser.browser.engine.html.HtmlNode
import java.util.IdentityHashMap

enum class CssTokenType {
    IDENT, FUNCTION, AT_KEYWORD, HASH, STRING, BAD_STRING, URL, BAD_URL,
    NUMBER, PERCENTAGE, DIMENSION, WHITESPACE,
    COLON, SEMICOLON, COMMA, OPEN_BRACE, CLOSE_BRACE,
    OPEN_BRACKET, CLOSE_BRACKET, OPEN_PAREN, CLOSE_PAREN,
    CDO, CDC, DELIM, EOF
}

data class CssToken(val type: CssTokenType, val value: String, val offset: Int)

class CssParseException(message: String) : IllegalArgumentException(message)

/**
 * Bounded CSS tokenizer implementing the core CSS Syntax tokenization rules
 * needed by the initial RAIN CSS profile.
 */
class CssTokenizer(
    source: String,
    private val maxInputChars: Int = 1_048_576,
    private val maxTokens: Int = 100_000
) {
    private val source: String

    init {
        require(maxInputChars > 0 && maxTokens > 0)
        if (source.length > maxInputChars) throw CssParseException("CSS input exceeds configured character limit.")
        this.source = preprocessCssInput(source)
    }

    internal fun normalizedInput(): String = source

    fun tokenize(): List<CssToken> {
        val result = mutableListOf<CssToken>()
        var index = 0
        while (index < source.length) {
            if (result.size >= maxTokens) throw CssParseException("CSS token count exceeds configured limit.")
            val start = index
            val ch = source[index]
            when {
                ch.isCssWhitespace() -> {
                    while (index < source.length && source[index].isCssWhitespace()) index++
                    result += CssToken(CssTokenType.WHITESPACE, source.substring(start, index), start)
                }
                source.startsWith("/*", index) -> {
                    val end = source.indexOf("*/", index + 2)
                    index = if (end < 0) source.length else end + 2
                }
                source.startsWith("<!--", index) -> {
                    index += 4
                    result += CssToken(CssTokenType.CDO, "<!--", start)
                }
                source.startsWith("-->", index) -> {
                    index += 3
                    result += CssToken(CssTokenType.CDC, "-->", start)
                }
                ch == '"' || ch == '\'' -> {
                    val parsed = consumeString(index)
                    index = parsed.second
                    result += CssToken(parsed.third, parsed.first, start)
                }
                ch == '@' && wouldStartIdentifier(index + 1) -> {
                    val parsed = consumeName(index + 1)
                    index = parsed.second
                    result += CssToken(CssTokenType.AT_KEYWORD, parsed.first, start)
                }
                ch == '#' && (isNameCodePoint(source.getOrNull(index + 1)) ||
                    isValidEscape(index + 1)) -> {
                    val parsed = consumeName(index + 1)
                    index = parsed.second
                    result += CssToken(CssTokenType.HASH, parsed.first, start)
                }
                wouldStartNumber(index) -> {
                    val number = consumeNumber(index)
                    index = number.second
                    when {
                        index < source.length && source[index] == '%' -> {
                            index++
                            result += CssToken(CssTokenType.PERCENTAGE, number.first + "%", start)
                        }
                        wouldStartIdentifier(index) -> {
                            val unit = consumeName(index)
                            index = unit.second
                            result += CssToken(CssTokenType.DIMENSION, number.first + unit.first, start)
                        }
                        else -> result += CssToken(CssTokenType.NUMBER, number.first, start)
                    }
                }
                wouldStartIdentifier(index) -> {
                    val name = consumeName(index)
                    index = name.second
                    if (index < source.length && source[index] == '(') {
                        index++
                        if (name.first.equals("url", ignoreCase = true) &&
                            !startsQuotedUrlArgument(index)) {
                            val url = consumeUrl(index)
                            index = url.second
                            result += CssToken(url.third, url.first, start)
                        } else {
                            result += CssToken(CssTokenType.FUNCTION, name.first, start)
                        }
                    } else {
                        result += CssToken(CssTokenType.IDENT, name.first, start)
                    }
                }
                else -> {
                    index++
                    val type = when (ch) {
                        ':' -> CssTokenType.COLON
                        ';' -> CssTokenType.SEMICOLON
                        ',' -> CssTokenType.COMMA
                        '{' -> CssTokenType.OPEN_BRACE
                        '}' -> CssTokenType.CLOSE_BRACE
                        '[' -> CssTokenType.OPEN_BRACKET
                        ']' -> CssTokenType.CLOSE_BRACKET
                        '(' -> CssTokenType.OPEN_PAREN
                        ')' -> CssTokenType.CLOSE_PAREN
                        else -> CssTokenType.DELIM
                    }
                    result += CssToken(type, ch.toString(), start)
                }
            }
        }
        if (result.size >= maxTokens) throw CssParseException("CSS token count exceeds configured limit.")
        result += CssToken(CssTokenType.EOF, "", source.length)
        return result
    }

    private fun startsQuotedUrlArgument(start: Int): Boolean {
        var index = start
        while (index < source.length && source[index].isCssWhitespace()) index++
        return source.getOrNull(index) == '"' || source.getOrNull(index) == '\''
    }

    private fun consumeUrl(start: Int): Triple<String, Int, CssTokenType> {
        val value = StringBuilder()
        var index = start
        while (index < source.length && source[index].isCssWhitespace()) index++
        while (index < source.length) {
            val ch = source[index]
            when {
                ch == ')' -> return Triple(value.toString(), index + 1, CssTokenType.URL)
                ch.isCssWhitespace() -> {
                    while (index < source.length && source[index].isCssWhitespace()) index++
                    if (index >= source.length) return Triple(value.toString(), index, CssTokenType.URL)
                    if (source[index] == ')') return Triple(value.toString(), index + 1, CssTokenType.URL)
                    return Triple("", consumeBadUrlRemnants(index), CssTokenType.BAD_URL)
                }
                ch == '"' || ch == '\'' || ch == '(' || ch.code <= 0x08 ||
                    ch in '\u000B'..'\u000D' || ch in '\u000E'..'\u001F' || ch.code == 0x7F ->
                    return Triple("", consumeBadUrlRemnants(index), CssTokenType.BAD_URL)
                ch == '\\' -> {
                    if (!isValidEscape(index)) {
                        return Triple("", consumeBadUrlRemnants(index), CssTokenType.BAD_URL)
                    }
                    val escaped = consumeEscape(index)
                    value.append(escaped.first)
                    index = escaped.second
                }
                else -> {
                    value.append(ch)
                    index++
                }
            }
        }
        return Triple(value.toString(), index, CssTokenType.URL)
    }

    private fun consumeBadUrlRemnants(start: Int): Int {
        var index = start
        while (index < source.length) {
            if (source[index] == ')') return index + 1
            if (isValidEscape(index)) index = consumeEscape(index).second else index++
        }
        return index
    }

    private fun consumeString(start: Int): Triple<String, Int, CssTokenType> {
        val quote = source[start]
        val value = StringBuilder()
        var index = start + 1
        while (index < source.length) {
            val ch = source[index]
            when {
                ch == quote -> return Triple(value.toString(), index + 1, CssTokenType.STRING)
                ch == '\n' || ch == '\r' || ch == '\u000C' ->
                    return Triple(value.toString(), index, CssTokenType.BAD_STRING)
                ch == '\\' -> {
                    if (index + 1 < source.length && source[index + 1] == '\n') {
                        index += 2
                    } else if (index + 1 < source.length && source[index + 1] == '\r') {
                        index += if (source.getOrNull(index + 2) == '\n') 3 else 2
                    } else if (index + 1 < source.length && source[index + 1] == '\u000C') {
                        index += 2
                    } else {
                        val escaped = consumeEscape(index)
                        value.append(escaped.first)
                        index = escaped.second
                    }
                }
                else -> {
                    value.append(ch)
                    index++
                }
            }
        }
        return Triple(value.toString(), index, CssTokenType.STRING)
    }

    private fun consumeName(start: Int): Pair<String, Int> {
        val value = StringBuilder()
        var index = start
        while (index < source.length) {
            val ch = source[index]
            when {
                isNameCodePoint(ch) -> {
                    value.append(ch)
                    index++
                }
                isValidEscape(index) -> {
                    val escaped = consumeEscape(index)
                    value.append(escaped.first)
                    index = escaped.second
                }
                else -> return value.toString() to index
            }
        }
        return value.toString() to index
    }

    private fun consumeEscape(start: Int): Pair<String, Int> {
        var index = start + 1
        if (index >= source.length) return "\uFFFD" to index
        if (source[index].isHexDigit()) {
            val digits = StringBuilder()
            while (index < source.length && digits.length < 6 && source[index].isHexDigit()) {
                digits.append(source[index++])
            }
            if (index < source.length && source[index].isCssWhitespace()) {
                if (source[index] == '\r' && source.getOrNull(index + 1) == '\n') index++
                index++
            }
            val codePoint = digits.toString().toIntOrNull(16) ?: 0xFFFD
            val safeCodePoint = if (codePoint == 0 || codePoint > 0x10FFFF ||
                codePoint in 0xD800..0xDFFF) 0xFFFD else codePoint
            return String(Character.toChars(safeCodePoint)) to index
        }
        val codePoint = source.codePointAt(index)
        return String(Character.toChars(codePoint)) to (index + Character.charCount(codePoint))
    }

    private fun consumeNumber(start: Int): Pair<String, Int> {
        var index = start
        if (source[index] == '+' || source[index] == '-') index++
        while (index < source.length && source[index].isCssDigit()) index++
        if (index + 1 < source.length && source[index] == '.' && source[index + 1].isCssDigit()) {
            index += 2
            while (index < source.length && source[index].isCssDigit()) index++
        }
        if (index < source.length && (source[index] == 'e' || source[index] == 'E')) {
            var exponent = index + 1
            if (exponent < source.length && (source[exponent] == '+' || source[exponent] == '-')) exponent++
            if (exponent < source.length && source[exponent].isCssDigit()) {
                index = exponent + 1
                while (index < source.length && source[index].isCssDigit()) index++
            }
        }
        return source.substring(start, index) to index
    }

    private fun wouldStartNumber(index: Int): Boolean {
        val first = source.getOrNull(index) ?: return false
        val second = source.getOrNull(index + 1)
        val third = source.getOrNull(index + 2)
        return when {
            first == '+' || first == '-' -> second?.isCssDigit() == true ||
                (second == '.' && third?.isCssDigit() == true)
            first == '.' -> second?.isCssDigit() == true
            else -> first.isCssDigit()
        }
    }

    private fun wouldStartIdentifier(index: Int): Boolean {
        val first = source.getOrNull(index) ?: return false
        val second = source.getOrNull(index + 1)
        return when (first) {
            '-' -> second == '-' || isNameStartCodePoint(second) || isValidEscape(index + 1)
            '\\' -> isValidEscape(index)
            else -> isNameStartCodePoint(first)
        }
    }

    private fun isValidEscape(index: Int): Boolean =
        source.getOrNull(index) == '\\' &&
            source.getOrNull(index + 1) !in listOf('\n', '\r', '\u000C')

    private fun isNameCodePoint(ch: Char?): Boolean =
        ch != null && (isNameStartCodePoint(ch) || ch.isCssDigit() || ch == '-')

    private fun isNameStartCodePoint(ch: Char?): Boolean =
        ch != null && (ch.isLetter() || ch == '_' || ch.code >= 0x80)

    private fun Char.isCssWhitespace(): Boolean = this == ' ' || this == '\n' ||
        this == '\t' || this == '\r' || this == '\u000C'

    private fun Char.isHexDigit(): Boolean = this in '0'..'9' ||
        this in 'a'..'f' || this in 'A'..'F'
}
/**
 * Parsed CSS component values. Functions and simple blocks retain their nested
 * structure; unmatched closing tokens remain ordinary token values.
 */
sealed interface CssComponentValue

data class CssTokenValue(val token: CssToken) : CssComponentValue

data class CssFunctionValue(
    val name: String,
    val values: List<CssComponentValue>,
    val closed: Boolean
) : CssComponentValue

data class CssSimpleBlockValue(
    val opener: CssTokenType,
    val values: List<CssComponentValue>,
    val closed: Boolean
) : CssComponentValue

/**
 * Consumes component values using the CSS Syntax nesting model. Unterminated
 * functions/blocks are represented with closed=false after EOF recovery.
 */
class CssComponentValueParser(
    source: String,
    private val maxDepth: Int = 128,
    private val maxComponents: Int = 100_000,
    private val maxInputChars: Int = 1_048_576
) {
    private val tokens: List<CssToken>

    init {
        require(maxDepth > 0 && maxComponents > 0 && maxInputChars > 0)
        tokens = CssTokenizer(source, maxInputChars, maxComponents + 1).tokenize()
    }

    private var index = 0
    private var componentCount = 0

    fun parse(): List<CssComponentValue> = consumeList(null, 0).values

    private data class ParsedList(
        val values: List<CssComponentValue>,
        val closed: Boolean
    )

    private fun consumeList(expectedCloser: CssTokenType?, depth: Int): ParsedList {
        if (depth > maxDepth) {
            throw CssParseException("CSS component-value nesting exceeds configured limit.")
        }
        val values = mutableListOf<CssComponentValue>()
        while (index < tokens.lastIndex) {
            val token = tokens[index]
            if (expectedCloser != null && token.type == expectedCloser) {
                index++
                return ParsedList(values, true)
            }
            index++
            val value = when (token.type) {
                CssTokenType.FUNCTION -> {
                    val nested = consumeList(CssTokenType.CLOSE_PAREN, depth + 1)
                    CssFunctionValue(token.value, nested.values, nested.closed)
                }
                CssTokenType.OPEN_PAREN,
                CssTokenType.OPEN_BRACKET,
                CssTokenType.OPEN_BRACE -> {
                    val closer = when (token.type) {
                        CssTokenType.OPEN_PAREN -> CssTokenType.CLOSE_PAREN
                        CssTokenType.OPEN_BRACKET -> CssTokenType.CLOSE_BRACKET
                        else -> CssTokenType.CLOSE_BRACE
                    }
                    val nested = consumeList(closer, depth + 1)
                    CssSimpleBlockValue(token.type, nested.values, nested.closed)
                }
                else -> CssTokenValue(token)
            }
            componentCount++
            if (componentCount > maxComponents) {
                throw CssParseException("CSS component count exceeds configured limit.")
            }
            values += value
        }
        return ParsedList(values, expectedCloser == null)
    }
}

data class CssDeclaration(val property: String, val value: String, val important: Boolean)

data class CssStylesheet(val rules: List<CssRule>)

data class CssRule(
    val selectors: List<CssSelector>,
    val declarations: List<CssDeclaration>,
    val sourceOrder: Int
)

data class CssSpecificity(
    val inline: Int = 0,
    val ids: Int = 0,
    val classes: Int = 0,
    val types: Int = 0
) : Comparable<CssSpecificity> {
    override fun compareTo(other: CssSpecificity): Int =
        compareValuesBy(this, other, CssSpecificity::inline, CssSpecificity::ids,
            CssSpecificity::classes, CssSpecificity::types)

    operator fun plus(other: CssSpecificity) = CssSpecificity(
        inline + other.inline, ids + other.ids, classes + other.classes, types + other.types
    )
}

enum class CssCombinator { DESCENDANT, CHILD, ADJACENT_SIBLING, GENERAL_SIBLING }

sealed interface CssSimpleSelector {
    data class Type(val name: String) : CssSimpleSelector
    data object Universal : CssSimpleSelector
    data class Id(val value: String) : CssSimpleSelector
    data class ClassName(val value: String) : CssSimpleSelector
    data class Attribute(
        val name: String,
        val operator: String?,
        val value: String?,
        val insensitive: Boolean
    ) : CssSimpleSelector
}

data class CssCompoundSelector(val selectors: List<CssSimpleSelector>)
data class CssSelector(
    val compounds: List<CssCompoundSelector>,
    val combinators: List<CssCombinator>,
    val specificity: CssSpecificity
)

class CssSelectorParser(source: String) {
    private val source = preprocessCssInput(source)
    private var index = 0

    fun parseSelectorList(): List<CssSelector> {
        val result = mutableListOf<CssSelector>()
        while (true) {
            skipWhitespace()
            if (index >= source.length) break
            result += parseSelector()
            skipWhitespace()
            if (index >= source.length) break
            expect(',')
            if (index >= source.length) throw CssParseException("Selector list cannot end with a comma.")
        }
        if (result.isEmpty()) throw CssParseException("Selector list is empty.")
        return result
    }

    private fun parseSelector(): CssSelector {
        val compounds = mutableListOf<CssCompoundSelector>()
        val combinators = mutableListOf<CssCombinator>()
        var specificity = CssSpecificity()
        compounds += parseCompound().also { specificity += specificityOf(it) }

        while (true) {
            val hadWhitespace = skipWhitespace()
            if (index >= source.length || source[index] == ',') break
            val combinator = when (source[index]) {
                '>' -> CssCombinator.CHILD.also { index++ }
                '+' -> CssCombinator.ADJACENT_SIBLING.also { index++ }
                '~' -> CssCombinator.GENERAL_SIBLING.also { index++ }
                else -> if (hadWhitespace) CssCombinator.DESCENDANT
                    else throw CssParseException("Expected a selector combinator at $index.")
            }
            skipWhitespace()
            combinators += combinator
            val compound = parseCompound()
            compounds += compound
            specificity += specificityOf(compound)
        }
        return CssSelector(compounds, combinators, specificity)
    }

    private fun parseCompound(): CssCompoundSelector {
        val parts = mutableListOf<CssSimpleSelector>()
        if (index < source.length && source[index] == '*') {
            parts += CssSimpleSelector.Universal
            index++
        } else if (index < source.length && wouldStartIdentifier(index)) {
            parts += CssSimpleSelector.Type(readIdentifier().lowercase())
        }
        while (index < source.length) {
            when (source[index]) {
                '#' -> {
                    index++
                    parts += CssSimpleSelector.Id(readIdentifier())
                }
                '.' -> {
                    index++
                    parts += CssSimpleSelector.ClassName(readIdentifier())
                }
                '[' -> parts += parseAttribute()
                ':' -> throw CssParseException("Pseudo-classes and pseudo-elements are outside the B4 initial selector profile.")
                else -> break
            }
        }
        if (parts.isEmpty()) throw CssParseException("Expected a simple selector at $index.")
        return CssCompoundSelector(parts)
    }

    private fun parseAttribute(): CssSimpleSelector.Attribute {
        expect('[')
        skipWhitespace()
        val name = readIdentifier().lowercase()
        skipWhitespace()
        var operator: String? = null
        var value: String? = null
        var insensitive = false
        if (index < source.length && source[index] != ']') {
            operator = listOf("~=", "|=", "^=", "$=", "*=", "=")
                .firstOrNull { source.startsWith(it, index) }
                ?: throw CssParseException("Unsupported attribute selector operator at $index.")
            index += operator.length
            skipWhitespace()
            value = if (index < source.length && (source[index] == '"' || source[index] == '\'')) {
                readString()
            } else {
                readIdentifier()
            }
            skipWhitespace()
            if (index < source.length && (source[index] == 'i' || source[index] == 'I' ||
                    source[index] == 's' || source[index] == 'S')) {
                insensitive = source[index].equals('i', true)
                index++
                skipWhitespace()
            }
        }
        expect(']')
        return CssSimpleSelector.Attribute(name, operator, value, insensitive)
    }

    private fun readString(): String {
        val quote = source[index++]
        val result = StringBuilder()
        while (index < source.length) {
            when (val ch = source[index]) {
                quote -> {
                    index++
                    return result.toString()
                }
                '\\' -> {
                    if (index + 1 >= source.length) {
                        throw CssParseException("Invalid escape at end of attribute selector string.")
                    }
                    when (source[index + 1]) {
                        '\n' -> index += 2
                        '\r' -> index += if (source.getOrNull(index + 2) == '\n') 3 else 2
                        '\u000C' -> index += 2
                        else -> {
                            val escaped = decodeSelectorEscape(source, index)
                            result.append(escaped.first)
                            index = escaped.second
                        }
                    }
                }
                '\n', '\r', '\u000C' ->
                    throw CssParseException("Unescaped newline in attribute selector string.")
                else -> {
                    result.append(ch)
                    index++
                }
            }
        }
        throw CssParseException("Unterminated attribute selector string.")
    }

    private fun readIdentifier(): String {
        val start = index
        if (!wouldStartIdentifier(index)) {
            throw CssParseException("Expected an identifier at $start.")
        }
        val result = StringBuilder()
        while (index < source.length) {
            val ch = source[index]
            when {
                ch == '\\' && isValidSelectorEscape(index) -> {
                    val escaped = decodeSelectorEscape(source, index)
                    result.append(escaped.first)
                    index = escaped.second
                }
                ch.isLetter() || ch in '0'..'9' || ch == '-' || ch == '_' || ch.code >= 0x80 -> {
                    result.append(ch)
                    index++
                }
                else -> break
            }
        }
        if (result.isEmpty()) throw CssParseException("Expected an identifier at $start.")
        return result.toString()
    }

    private fun isValidSelectorEscape(offset: Int): Boolean =
        source.getOrNull(offset) == '\\' &&
            source.getOrNull(offset + 1) !in listOf('\n', '\r', '\u000C')

    private fun wouldStartIdentifier(offset: Int): Boolean {
        val first = source.getOrNull(offset) ?: return false
        val second = source.getOrNull(offset + 1)
        return when (first) {
            '-' -> second == '-' || isNameStartCodePoint(second) || isValidSelectorEscape(offset + 1)
            '\\' -> isValidSelectorEscape(offset)
            else -> isNameStartCodePoint(first)
        }
    }

    private fun isNameStartCodePoint(ch: Char?): Boolean =
        ch != null && (ch.isLetter() || ch == '_' || ch.code >= 0x80)

    private fun skipWhitespace(): Boolean {
        val start = index
        while (index < source.length && source[index].isCssWhitespaceChar()) index++
        return index > start
    }

    private fun expect(ch: Char) {
        if (index >= source.length || source[index] != ch) {
            throw CssParseException("Expected '$ch' at $index.")
        }
        index++
    }

    private fun specificityOf(compound: CssCompoundSelector): CssSpecificity =
        compound.selectors.fold(CssSpecificity()) { total, selector ->
            total + when (selector) {
                is CssSimpleSelector.Id -> CssSpecificity(ids = 1)
                is CssSimpleSelector.ClassName, is CssSimpleSelector.Attribute -> CssSpecificity(classes = 1)
                is CssSimpleSelector.Type -> CssSpecificity(types = 1)
                CssSimpleSelector.Universal -> CssSpecificity()
            }
        }
}

data class CssParserLimits(
    val maxInputChars: Int = 1_048_576,
    val maxRules: Int = 10_000,
    val maxDeclarations: Int = 50_000,
    val maxSelectorChars: Int = 4_096,
    val maxValueChars: Int = 16_384
) {
    init {
        require(maxInputChars > 0 && maxRules > 0 && maxDeclarations > 0)
        require(maxSelectorChars > 0 && maxValueChars > 0)
    }
}

class CssParser(private val limits: CssParserLimits = CssParserLimits()) {
    fun parseStylesheet(source: String): CssStylesheet {
        if (source.length > limits.maxInputChars) {
            throw CssParseException("CSS input exceeds configured character limit.")
        }
        val tokenizer = CssTokenizer(source, limits.maxInputChars)
        val tokens = tokenizer.tokenize()
        val normalizedSource = tokenizer.normalizedInput()
        val rules = mutableListOf<CssRule>()
        var tokenIndex = 0
        var order = 0

        while (tokenIndex < tokens.lastIndex) {
            tokenIndex = skipIgnorableTokens(tokens, tokenIndex)
            if (tokenIndex >= tokens.lastIndex) break
            if (tokens[tokenIndex].type == CssTokenType.AT_KEYWORD) {
                tokenIndex = skipAtRuleTokens(tokens, tokenIndex)
                continue
            }

            val openIndex = findQualifiedRuleOpenBrace(tokens, tokenIndex)
            if (openIndex < 0) {
                val recoveryBoundary = findTopLevelRecoveryBoundary(tokens, tokenIndex)
                if (recoveryBoundary >= 0) {
                    tokenIndex = recoveryBoundary + 1
                    continue
                }
                break
            }
            val closeIndex = findMatchingBlockToken(tokens, openIndex)
            val hasExplicitClose = closeIndex >= 0
            val effectiveCloseIndex = if (hasExplicitClose) closeIndex else tokens.lastIndex

            val selectorStart = tokens[tokenIndex].offset
            val openOffset = tokens[openIndex].offset
            val closeOffset = if (hasExplicitClose) {
                tokens[effectiveCloseIndex].offset
            } else {
                normalizedSource.length
            }
            val selectorText = stripComments(
                normalizedSource.substring(selectorStart, openOffset)
            ).trimCssWhitespace()
            if (selectorText.length > limits.maxSelectorChars) {
                throw CssParseException("CSS selector exceeds configured character limit.")
            }

            val declarations = parseDeclarations(
                normalizedSource.substring(openOffset + 1, closeOffset)
            )
            if (selectorText.isNotEmpty() && declarations.isNotEmpty()) {
                val selectors = try {
                    CssSelectorParser(selectorText).parseSelectorList()
                } catch (_: CssParseException) {
                    emptyList()
                }
                if (selectors.isNotEmpty()) {
                    if (rules.size >= limits.maxRules) {
                        throw CssParseException("CSS rule count exceeds configured limit.")
                    }
                    rules += CssRule(selectors, declarations, order++)
                }
            }
            tokenIndex = if (hasExplicitClose) effectiveCloseIndex + 1 else tokens.lastIndex
        }
        return CssStylesheet(rules)
    }

    fun parseDeclarations(source: String): List<CssDeclaration> {
        if (source.length > limits.maxInputChars) {
            throw CssParseException("CSS declaration input exceeds configured character limit.")
        }
        val tokenizer = CssTokenizer(source, limits.maxInputChars)
        val input = tokenizer.normalizedInput()
        val tokens = tokenizer.tokenize()
        val result = mutableListOf<CssDeclaration>()

        for (segment in splitDeclarationSegments(input, tokens)) {
            val colon = findDeclarationColon(segment)
            if (colon <= 0) continue
            val rawProperty = stripComments(segment.substring(0, colon)).trimCssWhitespace()
            val propertyTokens = CssTokenizer(rawProperty, limits.maxInputChars).tokenize()
                .filter { it.type != CssTokenType.WHITESPACE && it.type != CssTokenType.EOF }
            if (propertyTokens.size != 1 || propertyTokens.single().type != CssTokenType.IDENT) continue
            val property = propertyTokens.single().value.asciiLowercase()
            if (property.isEmpty() || property.startsWith("--")) continue

            val rawValue = stripComments(segment.substring(colon + 1)).trimCssWhitespace()
            if (rawValue.isEmpty()) continue
            val (valueWithoutPriority, important) = removeImportantSuffix(rawValue)
            val value = valueWithoutPriority.trimCssWhitespace()
            if (value.isEmpty()) continue
            if (value.length > limits.maxValueChars) {
                throw CssParseException("CSS declaration value exceeds configured character limit.")
            }
            if (result.size >= limits.maxDeclarations) {
                throw CssParseException("CSS declaration count exceeds configured limit.")
            }
            result += CssDeclaration(property, value, important)
        }
        return result
    }

    private fun removeImportantSuffix(value: String): Pair<String, Boolean> {
        val tokens = CssTokenizer(value, limits.maxInputChars).tokenize()
        val significant = tokens.filter {
            it.type != CssTokenType.WHITESPACE && it.type != CssTokenType.EOF
        }
        if (significant.size < 2) return value to false

        val priority = significant.takeLast(2)
        if (priority[0].type != CssTokenType.DELIM || priority[0].value != "!" ||
            priority[1].type != CssTokenType.IDENT ||
            !priority[1].value.equals("important", ignoreCase = true)
        ) {
            return value to false
        }

        val bangIndex = tokens.indexOf(priority[0])
        if (!isTopLevelToken(tokens, bangIndex)) return value to false
        return value.substring(0, priority[0].offset) to true
    }

    private fun isTopLevelToken(tokens: List<CssToken>, targetIndex: Int): Boolean {
        var parentheses = 0
        var brackets = 0
        var braces = 0
        for (index in 0 until targetIndex) {
            when (tokens[index].type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN -> parentheses++
                CssTokenType.CLOSE_PAREN -> parentheses = (parentheses - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACKET -> brackets++
                CssTokenType.CLOSE_BRACKET -> brackets = (brackets - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACE -> braces++
                CssTokenType.CLOSE_BRACE -> braces = (braces - 1).coerceAtLeast(0)
                else -> Unit
            }
        }
        return parentheses == 0 && brackets == 0 && braces == 0
    }

    private fun skipIgnorableTokens(tokens: List<CssToken>, start: Int): Int {
        var index = start
        while (index < tokens.lastIndex && tokens[index].type in setOf(
                CssTokenType.WHITESPACE, CssTokenType.CDO, CssTokenType.CDC
            )
        ) index++
        return index
    }

    private fun findTopLevelRecoveryBoundary(tokens: List<CssToken>, start: Int): Int {
        var parentheses = 0
        var brackets = 0
        for (index in start until tokens.lastIndex) {
            when (tokens[index].type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN -> parentheses++
                CssTokenType.CLOSE_PAREN -> parentheses = (parentheses - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACKET -> brackets++
                CssTokenType.CLOSE_BRACKET -> brackets = (brackets - 1).coerceAtLeast(0)
                CssTokenType.SEMICOLON, CssTokenType.CLOSE_BRACE ->
                    if (parentheses == 0 && brackets == 0) return index
                else -> Unit
            }
        }
        return -1
    }

    private fun findQualifiedRuleOpenBrace(tokens: List<CssToken>, start: Int): Int {
        var parentheses = 0
        var brackets = 0
        for (index in start until tokens.lastIndex) {
            when (tokens[index].type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN -> parentheses++
                CssTokenType.CLOSE_PAREN -> parentheses = (parentheses - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACKET -> brackets++
                CssTokenType.CLOSE_BRACKET -> brackets = (brackets - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACE -> if (parentheses == 0 && brackets == 0) return index
                CssTokenType.SEMICOLON, CssTokenType.CLOSE_BRACE ->
                    if (parentheses == 0 && brackets == 0) return -1
                else -> Unit
            }
        }
        return -1
    }

    private fun findMatchingBlockToken(tokens: List<CssToken>, openIndex: Int): Int {
        if (tokens.getOrNull(openIndex)?.type != CssTokenType.OPEN_BRACE) return -1
        val expectedClosers = mutableListOf(CssTokenType.CLOSE_BRACE)
        for (index in openIndex + 1 until tokens.lastIndex) {
            when (tokens[index].type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN ->
                    expectedClosers += CssTokenType.CLOSE_PAREN
                CssTokenType.OPEN_BRACKET -> expectedClosers += CssTokenType.CLOSE_BRACKET
                CssTokenType.OPEN_BRACE -> expectedClosers += CssTokenType.CLOSE_BRACE
                CssTokenType.CLOSE_PAREN, CssTokenType.CLOSE_BRACKET, CssTokenType.CLOSE_BRACE -> {
                    if (expectedClosers.lastOrNull() == tokens[index].type) {
                        expectedClosers.removeAt(expectedClosers.lastIndex)
                        if (expectedClosers.isEmpty()) return index
                    }
                }
                else -> Unit
            }
        }
        return -1
    }

    private fun skipAtRuleTokens(tokens: List<CssToken>, start: Int): Int {
        var parentheses = 0
        var brackets = 0
        for (index in start + 1 until tokens.lastIndex) {
            when (tokens[index].type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN -> parentheses++
                CssTokenType.CLOSE_PAREN -> parentheses = (parentheses - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACKET -> brackets++
                CssTokenType.CLOSE_BRACKET -> brackets = (brackets - 1).coerceAtLeast(0)
                CssTokenType.SEMICOLON ->
                    if (parentheses == 0 && brackets == 0) return index + 1
                CssTokenType.OPEN_BRACE -> if (parentheses == 0 && brackets == 0) {
                    val close = findMatchingBlockToken(tokens, index)
                    return if (close < 0) tokens.lastIndex else close + 1
                }
                CssTokenType.CLOSE_BRACE ->
                    if (parentheses == 0 && brackets == 0) return index + 1
                else -> Unit
            }
        }
        return tokens.lastIndex
    }

    private fun splitDeclarationSegments(source: String, tokens: List<CssToken>): List<String> {
        val segments = mutableListOf<String>()
        var segmentStart = 0
        var parentheses = 0
        var brackets = 0
        var braces = 0
        for (token in tokens) {
            when (token.type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN -> parentheses++
                CssTokenType.CLOSE_PAREN -> parentheses = (parentheses - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACKET -> brackets++
                CssTokenType.CLOSE_BRACKET -> brackets = (brackets - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACE -> braces++
                CssTokenType.CLOSE_BRACE -> braces = (braces - 1).coerceAtLeast(0)
                CssTokenType.SEMICOLON ->
                    if (parentheses == 0 && brackets == 0 && braces == 0) {
                        segments += source.substring(segmentStart, token.offset)
                        segmentStart = token.offset + token.value.length
                    }
                CssTokenType.EOF -> break
                else -> Unit
            }
        }
        segments += source.substring(segmentStart)
        return segments
    }

    private fun findDeclarationColon(segment: String): Int {
        val tokens = CssTokenizer(segment, limits.maxInputChars).tokenize()
        var parentheses = 0
        var brackets = 0
        var braces = 0
        for (token in tokens) {
            when (token.type) {
                CssTokenType.FUNCTION, CssTokenType.OPEN_PAREN -> parentheses++
                CssTokenType.CLOSE_PAREN -> parentheses = (parentheses - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACKET -> brackets++
                CssTokenType.CLOSE_BRACKET -> brackets = (brackets - 1).coerceAtLeast(0)
                CssTokenType.OPEN_BRACE -> braces++
                CssTokenType.CLOSE_BRACE -> braces = (braces - 1).coerceAtLeast(0)
                CssTokenType.COLON ->
                    if (parentheses == 0 && brackets == 0 && braces == 0) return token.offset
                CssTokenType.EOF -> break
                else -> Unit
            }
        }
        return -1
    }

    private fun consumeEscapeEnd(text: String, start: Int): Int {
        var index = start + 1
        if (index >= text.length) return index
        if (text[index].isCssHexDigit()) {
            var digits = 0
            while (index < text.length && digits < 6 && text[index].isCssHexDigit()) {
                index++
                digits++
            }
            if (index < text.length && text[index].isCssWhitespaceChar()) {
                if (text[index] == '\r' && text.getOrNull(index + 1) == '\n') index++
                index++
            }
            return index
        }
        if (text[index] == '\r' && text.getOrNull(index + 1) == '\n') return index + 2
        return index + 1
    }

    private fun skipTrivia(text: String, start: Int): Int {
        var index = start
        while (index < text.length) {
            if (text[index].isCssWhitespaceChar()) index++
            else if (text.startsWith("/*", index)) {
                val end = text.indexOf("*/", index + 2)
                if (end < 0) return text.length
                index = end + 2
            } else break
        }
        return index
    }

    private fun skipAtRule(text: String, start: Int): Int {
        var index = start
        var quote: Char? = null
        var depth = 0
        while (index < text.length) {
            val ch = text[index]
            if (quote != null) {
                if (ch == '\\') index++
                else if (ch == quote) quote = null
            } else if (ch == '\\') {
                index = consumeEscapeEnd(text, index) - 1
            } else when {
                ch == '"' || ch == '\'' -> quote = ch
                text.startsWith("/*", index) -> {
                    val end = text.indexOf("*/", index + 2)
                    if (end < 0) return text.length
                    index = end + 1
                }
                ch == '{' -> depth++
                ch == '}' -> {
                    depth--
                    if (depth <= 0) return index + 1
                }
                ch == ';' && depth == 0 -> return index + 1
            }
            index++
        }
        return index
    }

    private fun findTopLevel(text: String, start: Int, target: Char): Int {
        var quote: Char? = null
        var parens = 0
        var brackets = 0
        var index = start
        while (index < text.length) {
            val ch = text[index]
            if (quote != null) {
                if (ch == '\\') index++
                else if (ch == quote) quote = null
            } else if (ch == '\\') {
                index = consumeEscapeEnd(text, index) - 1
            } else when {
                text.startsWith("/*", index) -> {
                    val end = text.indexOf("*/", index + 2)
                    if (end < 0) return -1
                    index = end + 1
                }
                ch == '"' || ch == '\'' -> quote = ch
                ch == '(' -> parens++
                ch == ')' -> parens = (parens - 1).coerceAtLeast(0)
                ch == '[' -> brackets++
                ch == ']' -> brackets = (brackets - 1).coerceAtLeast(0)
                ch == target && parens == 0 && brackets == 0 -> return index
            }
            index++
        }
        return -1
    }

    private fun findMatchingBrace(text: String, open: Int): Int {
        var depth = 1
        var quote: Char? = null
        var index = open + 1
        while (index < text.length) {
            val ch = text[index]
            if (quote != null) {
                if (ch == '\\') index++
                else if (ch == quote) quote = null
            } else if (ch == '\\') {
                index = consumeEscapeEnd(text, index) - 1
            } else when {
                text.startsWith("/*", index) -> {
                    val end = text.indexOf("*/", index + 2)
                    if (end < 0) return -1
                    index = end + 1
                }
                ch == '"' || ch == '\'' -> quote = ch
                ch == '{' -> depth++
                ch == '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
            index++
        }
        return -1
    }

    private fun splitTopLevel(text: String, delimiter: Char): List<String> {
        val parts = mutableListOf<String>()
        var start = 0
        var quote: Char? = null
        var parens = 0
        var brackets = 0
        var index = 0
        while (index < text.length) {
            val ch = text[index]
            if (quote != null) {
                if (ch == '\\') index++
                else if (ch == quote) quote = null
            } else if (ch == '\\') {
                index = consumeEscapeEnd(text, index) - 1
            } else when {
                text.startsWith("/*", index) -> {
                    val end = text.indexOf("*/", index + 2)
                    if (end < 0) {
                        index = text.length
                        break
                    }
                    index = end + 1
                }
                ch == '"' || ch == '\'' -> quote = ch
                ch == '(' -> parens++
                ch == ')' -> parens = (parens - 1).coerceAtLeast(0)
                ch == '[' -> brackets++
                ch == ']' -> brackets = (brackets - 1).coerceAtLeast(0)
                ch == delimiter && parens == 0 && brackets == 0 -> {
                    parts += text.substring(start, index)
                    start = index + 1
                }
            }
            index++
        }
        parts += text.substring(start)
        return parts
    }

    private fun stripComments(value: String): String {
        val output = StringBuilder()
        var quote: Char? = null
        var index = 0
        while (index < value.length) {
            val ch = value[index]
            if (quote != null) {
                output.append(ch)
                if (ch == '\\' && index + 1 < value.length) output.append(value[++index])
                else if (ch == quote) quote = null
            } else if (ch == '"' || ch == '\'') {
                quote = ch
                output.append(ch)
            } else if (ch == '\\') {
                output.append(ch)
                if (index + 1 < value.length) output.append(value[++index])
            } else if (value.startsWith("/*", index)) {
                val end = value.indexOf("*/", index + 2)
                if (end < 0) break
                index = end + 1
            } else output.append(ch)
            index++
        }
        return output.toString()
    }

}

private fun decodeSelectorEscape(source: String, start: Int): Pair<String, Int> {
    var index = start + 1
    if (index >= source.length) return "\uFFFD" to index
    if (source[index].isCssHexDigit()) {
        val digits = StringBuilder()
        while (index < source.length && digits.length < 6 && source[index].isCssHexDigit()) {
            digits.append(source[index++])
        }
        if (index < source.length && source[index].isCssWhitespaceChar()) {
            if (source[index] == '\r' && source.getOrNull(index + 1) == '\n') index++
            index++
        }
        val codePoint = digits.toString().toIntOrNull(16) ?: 0xFFFD
        val safeCodePoint = if (codePoint == 0 || codePoint > 0x10FFFF ||
            codePoint in 0xD800..0xDFFF) 0xFFFD else codePoint
        return String(Character.toChars(safeCodePoint)) to index
    }
    val codePoint = source.codePointAt(index)
    return String(Character.toChars(codePoint)) to (index + Character.charCount(codePoint))
}

private fun Char.isCssHexDigit(): Boolean =
    this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

private fun preprocessCssInput(input: String): String = buildString(input.length) {
    var index = 0
    while (index < input.length) {
        when (input[index]) {
            '\u0000' -> {
                append('\uFFFD')
                index++
            }
            '\r' -> {
                append('\n')
                index += if (input.getOrNull(index + 1) == '\n') 2 else 1
            }
            '\u000C' -> {
                append('\n')
                index++
            }
            else -> append(input[index++])
        }
    }
}

private fun Char.isCssWhitespaceChar(): Boolean =
    this == ' ' || this == '\n' || this == '\t' || this == '\r' || this == '\u000C'

private fun Char.isCssDigit(): Boolean = this in '0'..'9'

private fun String.trimCssWhitespace(): String = trim { it.isCssWhitespaceChar() }

private fun String.asciiLowercase(): String = buildString(length) {
    for (ch in this@asciiLowercase) {
        append(if (ch in 'A'..'Z') ch + ('a' - 'A') else ch)
    }
}

private data class Candidate(
    val declaration: CssDeclaration,
    val specificity: CssSpecificity,
    val order: Int
)

data class CssComputedStyle(
    val properties: Map<String, String>,
    val specifiedProperties: Set<String> = emptySet(),
) {
    operator fun get(property: String): String? = properties[property.lowercase()]

    fun isSpecified(property: String): Boolean = property.lowercase() in specifiedProperties
}

class CssStyleEngine(private val stylesheets: List<CssStylesheet>) {
    private data class CacheEntry(val parentProperties: Map<String, String>, val style: CssComputedStyle)

    private val cache = IdentityHashMap<HtmlElement, CacheEntry>()
    var invalidationCount: Long = 0
        private set

    fun computeStyle(element: HtmlElement, parentStyle: CssComputedStyle? = null): CssComputedStyle {
        val parentProperties = parentStyle?.properties.orEmpty()
        cache[element]?.let { if (it.parentProperties == parentProperties) return it.style }

        val winners = linkedMapOf<String, Candidate>()
        val resetToInitial = mutableSetOf<String>()
        var order = 0
        for (sheet in stylesheets) {
            for (rule in sheet.rules) {
                val matchingSpecificity = rule.selectors.asSequence()
                    .filter { matchesSelector(it, element) }
                    .maxOfOrNull { it.specificity }
                if (matchingSpecificity != null) {
                    for (declaration in rule.declarations) {
                        if (declaration.property in SUPPORTED_PROPERTIES) {
                            applyCandidate(winners, declaration, matchingSpecificity, order++)
                        }
                    }
                }
            }
        }
        parseInlineStyle(element.getAttribute("style")).forEach { declaration ->
            if (declaration.property in SUPPORTED_PROPERTIES) {
                applyCandidate(winners, declaration, CssSpecificity(inline = 1), order++)
            }
        }

        val properties = linkedMapOf<String, String>()
        for ((name, candidate) in winners) {
            val value = candidate.declaration.value
            when (value.lowercase()) {
                "inherit" -> {
                    resetToInitial.remove(name)
                    parentProperties[name]?.let { properties[name] = it }
                }
                "initial" -> {
                    resetToInitial.add(name)
                    INITIAL_VALUES[name]?.let { properties[name] = it }
                }
                "revert", "unset" -> {
                    if (name in INHERITED_PROPERTIES) {
                        resetToInitial.remove(name)
                        parentProperties[name]?.let { properties[name] = it }
                    } else {
                        resetToInitial.add(name)
                        INITIAL_VALUES[name]?.let { properties[name] = it }
                    }
                }
                else -> {
                    resetToInitial.remove(name)
                    properties[name] = value
                }
            }
        }
        for (name in SUPPORTED_PROPERTIES) {
            if (name !in properties && name in INHERITED_PROPERTIES && name !in resetToInitial) {
                parentProperties[name]?.let { properties[name] = it }
            }
            if (name !in properties) {
                INITIAL_VALUES[name]?.let { properties[name] = it }
            }
        }
        return CssComputedStyle(properties.toMap(), winners.keys.toSet()).also {
            cache[element] = CacheEntry(parentProperties.toMap(), it)
        }
    }

    fun invalidateElement(element: HtmlElement) {
        cache.remove(element)
        invalidationCount++
    }

    fun invalidateSubtree(root: HtmlNode) {
        fun visit(node: HtmlNode) {
            if (node is HtmlElement) cache.remove(node)
            node.children.forEach(::visit)
        }
        visit(root)
        invalidationCount++
    }

    fun invalidateAfterAttributeChange(element: HtmlElement) {
        invalidateSubtree(element.parent ?: element)
    }

    fun invalidateAfterChildListChange(parent: HtmlNode) {
        // A removed child is no longer reachable from parent, but may still have a cached style.
        // Clear the cache so detached nodes cannot retain styles from their former selector context.
        invalidateAll()
    }

    fun invalidateAll() {
        cache.clear()
        invalidationCount++
    }

    private fun parseInlineStyle(value: String?): List<CssDeclaration> {
        if (value == null) return emptyList()
        return try {
            CssParser().parseDeclarations(value)
        } catch (_: CssParseException) {
            emptyList()
        }
    }

    private fun applyCandidate(
        winners: MutableMap<String, Candidate>,
        declaration: CssDeclaration,
        specificity: CssSpecificity,
        order: Int
    ) {
        val candidate = Candidate(declaration, specificity, order)
        val previous = winners[declaration.property]
        val wins = previous == null ||
            (declaration.important && !previous.declaration.important) ||
            (declaration.important == previous.declaration.important &&
                (specificity > previous.specificity ||
                    (specificity == previous.specificity && order >= previous.order)))
        if (wins) winners[declaration.property] = candidate
    }

    internal fun matchesSelector(selector: CssSelector, element: HtmlElement): Boolean {
        fun matchAt(partIndex: Int, current: HtmlElement): Boolean {
            if (!matchesCompound(selector.compounds[partIndex], current)) return false
            if (partIndex == 0) return true
            return when (selector.combinators[partIndex - 1]) {
                CssCombinator.CHILD -> (current.parent as? HtmlElement)?.let {
                    matchAt(partIndex - 1, it)
                } == true
                CssCombinator.DESCENDANT -> {
                    var ancestor = current.parent as? HtmlElement
                    var found = false
                    while (ancestor != null && !found) {
                        found = matchAt(partIndex - 1, ancestor)
                        ancestor = ancestor.parent as? HtmlElement
                    }
                    found
                }
                CssCombinator.ADJACENT_SIBLING -> previousElementSibling(current)?.let {
                    matchAt(partIndex - 1, it)
                } == true
                CssCombinator.GENERAL_SIBLING -> {
                    var sibling = previousElementSibling(current)
                    var found = false
                    while (sibling != null && !found) {
                        found = matchAt(partIndex - 1, sibling)
                        sibling = previousElementSibling(sibling)
                    }
                    found
                }
            }
        }
        return matchAt(selector.compounds.lastIndex, element)
    }

    private fun matchesCompound(compound: CssCompoundSelector, element: HtmlElement): Boolean =
        compound.selectors.all { selector ->
            when (selector) {
                CssSimpleSelector.Universal -> true
                is CssSimpleSelector.Type -> element.tagName.equals(selector.name, true)
                is CssSimpleSelector.Id -> element.getAttribute("id") == selector.value
                is CssSimpleSelector.ClassName ->
                    element.getAttribute("class")?.split(Regex("[ \t\n\r\u000C]+"))?.contains(selector.value) == true
                is CssSimpleSelector.Attribute -> {
                    val actual = element.getAttribute(selector.name) ?: return@all false
                    val expected = selector.value
                    if (selector.operator == null) true
                    else {
                        val left = if (selector.insensitive) actual.asciiLowercase() else actual
                        val right = if (selector.insensitive) expected.orEmpty().asciiLowercase() else expected.orEmpty()
                        when (selector.operator) {
                            "=" -> left == right
                            "~=" -> right.isNotEmpty() && left.split(Regex("[ \t\n\r\u000C]+")).contains(right)
                            "|=" -> left == right || left.startsWith("$right-")
                            "^=" -> right.isNotEmpty() && left.startsWith(right)
                            "$=" -> right.isNotEmpty() && left.endsWith(right)
                            "*=" -> right.isNotEmpty() && left.contains(right)
                            else -> false
                        }
                    }
                }
            }
        }

    private fun previousElementSibling(element: HtmlElement): HtmlElement? {
        val siblings = element.parent?.children ?: return null
        val index = siblings.indexOf(element)
        if (index <= 0) return null
        return siblings.subList(0, index).asReversed().firstOrNull { it is HtmlElement } as? HtmlElement
    }

    companion object {
        private val INITIAL_VALUES = mapOf(
            "color" to "black",
            "background-color" to "transparent",
            "display" to "inline",
            "position" to "static",
            "font-size" to "medium",
            "font-weight" to "normal",
            "font-style" to "normal",
            "line-height" to "normal",
            "text-align" to "start",
            "visibility" to "visible",
            "white-space" to "normal",
            "margin" to "0",
            "padding" to "0",
            "border-width" to "medium",
            "border-style" to "none",
            "cursor" to "auto",
            "direction" to "ltr",
            "font" to "normal",
            "font-family" to "serif",
            "font-variant" to "normal",
            "letter-spacing" to "normal",
            "list-style" to "disc outside none",
            "list-style-image" to "none",
            "list-style-position" to "outside",
            "list-style-type" to "disc",
            "text-indent" to "0",
            "text-transform" to "none",
            "word-spacing" to "normal",
            "writing-mode" to "horizontal-tb"
        )

        private val INHERITED_PROPERTIES = setOf(
            "color", "cursor", "direction", "font", "font-family", "font-size",
            "font-style", "font-variant", "font-weight", "letter-spacing",
            "line-height", "list-style", "list-style-image", "list-style-position",
            "list-style-type", "text-align", "text-indent", "text-transform",
            "visibility", "white-space", "word-spacing", "writing-mode"
        )

        private val SUPPORTED_PROPERTIES = INITIAL_VALUES.keys
    }
}
