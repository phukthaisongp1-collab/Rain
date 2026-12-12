package com.rain.browser.browser.engine.css

import com.rain.browser.browser.engine.html.HtmlElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class CssEngineTest {
    private val parser = CssParser()

    @Test
    fun tokenizerRecognizesCoreCssSyntaxTokensAndSkipsComments() {
        val tokens = CssTokenizer("h1 /* note */ #title { color: red; width: 12px }").tokenize()
        assertTrue(tokens.any { it.type == CssTokenType.IDENT && it.value == "h1" })
        assertTrue(tokens.any { it.type == CssTokenType.HASH && it.value == "title" })
        assertTrue(tokens.any { it.type == CssTokenType.OPEN_BRACE })
        assertTrue(tokens.any { it.type == CssTokenType.DIMENSION && it.value == "12px" })
        assertFalse(tokens.any { it.value.contains("note") })
        assertEquals(CssTokenType.EOF, tokens.last().type)
    }


    @Test
    fun tokenizerRecognizesFunctionsPercentagesExponentNumbersAndEscapedNames() {
        val tokens = CssTokenizer("width: 1.25e2px; opacity: .5; color: #\\72 ed;").tokenize()
        assertTrue(tokens.any { it.type == CssTokenType.DIMENSION && it.value == "1.25e2px" })
        assertTrue(tokens.any { it.type == CssTokenType.NUMBER && it.value == ".5" })
        assertTrue(tokens.any { it.type == CssTokenType.HASH && it.value == "red" })
    }

    @Test
    fun tokenizerPreprocessesNullAndCarriageReturnsPerCssSyntax() {
        val nullToken = CssTokenizer("\u0000").tokenize().first()
        assertEquals(CssTokenType.IDENT, nullToken.type)
        assertEquals("\uFFFD", nullToken.value)

        val whitespace = CssTokenizer("\r\n").tokenize().first()
        assertEquals(CssTokenType.WHITESPACE, whitespace.type)
        assertEquals("\n", whitespace.value)
        assertEquals("\n", CssTokenizer("\u000C").normalizedInput())
    }

    @Test
    fun tokenizerTreatsNonAsciiDigitsAsNameCharactersNotNumberSyntax() {
        val token = CssTokenizer("\u0661").tokenize().first()
        assertEquals(CssTokenType.IDENT, token.type)
    }

    @Test
    fun tokenizerRecognizesEscapedIdentifierAfterLeadingHyphen() {
        val tokens = CssTokenizer("-\\31 foo -").tokenize()
        assertEquals(CssTokenType.IDENT, tokens[0].type)
        assertEquals("-1foo", tokens[0].value)
        assertEquals(CssTokenType.WHITESPACE, tokens[1].type)
        assertEquals(CssTokenType.DELIM, tokens[2].type)
    }

    @Test
    fun tokenizerDistinguishesFunctionsAndBadStrings() {
        val tokens = CssTokenizer("calc(100% - 2px) 'unterminated\n").tokenize()
        assertTrue(tokens.any { it.type == CssTokenType.FUNCTION && it.value == "calc" })
        assertTrue(tokens.any { it.type == CssTokenType.PERCENTAGE && it.value == "100%" })
        assertTrue(tokens.any { it.type == CssTokenType.BAD_STRING })
    }

    @Test
    fun tokenizerRecognizesUrlAndBadUrlTokens() {
        val tokens = CssTokenizer("a { background: url(image.png); mask: url(bad url); }").tokenize()
        assertTrue(tokens.any { it.type == CssTokenType.URL && it.value == "image.png" })
        assertTrue(tokens.any { it.type == CssTokenType.BAD_URL })
        val quoted = CssTokenizer("background: url( \"image file.png\" );").tokenize()
        assertTrue(quoted.any { it.type == CssTokenType.FUNCTION && it.value == "url" })
        assertTrue(quoted.any { it.type == CssTokenType.STRING && it.value == "image file.png" })
    }

    @Test
    fun tokenizerEmitsBadStringAndRecoversFromUnterminatedComment() {
        val badString = CssTokenizer("a { content: 'x\n").tokenize()
        assertTrue(badString.any { it.type == CssTokenType.BAD_STRING })
        val commentAtEof = CssTokenizer("/* missing").tokenize()
        assertEquals(CssTokenType.EOF, commentAtEof.single().type)
    }

    @Test
    fun tokenizerConsumesEscapedFormFeedAsStringLineContinuation() {
        val token = CssTokenizer("'one\\\u000Ctwo'").tokenize().first()
        assertEquals(CssTokenType.STRING, token.type)
        assertEquals("onetwo", token.value)
    }

    @Test
    fun tokenizerReturnsStringAtEofAndReplacesEscapedEof() {
        val unterminated = CssTokenizer("'unfinished").tokenize().first()
        assertEquals(CssTokenType.STRING, unterminated.type)
        assertEquals("unfinished", unterminated.value)

        val escapedEof = CssTokenizer("'value\\").tokenize().first()
        assertEquals(CssTokenType.STRING, escapedEof.type)
        assertEquals("value\uFFFD", escapedEof.value)
    }

    @Test
    fun parsesRulesDeclarationsAndImportantWithoutSplittingFunctionValues() {
        val sheet = parser.parseStylesheet(
            """p, .note { color: red !important; background: url("data:image/svg+xml;a;b"); margin: 1px 2px; }"""
        )
        assertEquals(1, sheet.rules.size)
        assertEquals(2, sheet.rules.single().selectors.size)
        assertEquals("red", sheet.rules.single().declarations[0].value)
        assertTrue(sheet.rules.single().declarations[0].important)
        assertEquals("""url("data:image/svg+xml;a;b")""", sheet.rules.single().declarations[1].value)
    }

    @Test
    fun declarationParserRecognizesImportantOnlyAsTrailingTopLevelTokens() {
        val declarations = parser.parseDeclarations(
            """content: "!important"; color: red !important; background: image-set(url("x") !important)"""
        )
        assertEquals(3, declarations.size)
        assertFalse(declarations[0].important)
        assertTrue(declarations[1].important)
        assertFalse(declarations[2].important)
        assertEquals("\"!important\"", declarations[0].value)
        assertEquals("red", declarations[1].value)
    }

    @Test
    fun declarationParserDecodesEscapedPropertyNamesAndRejectsMalformedNames() {
        val declarations = parser.parseDeclarations(
            """c\6flor: red; co lor: blue; color!bad: green"""
        )
        assertEquals(1, declarations.size)
        assertEquals("color", declarations.single().property)
        assertEquals("red", declarations.single().value)
    }

    @Test
    fun skipsUnsupportedAtRulesWithoutTreatingNestedRulesAsTopLevel() {
        val sheet = parser.parseStylesheet("@media screen { p { color: red } } div { color: blue }")
        assertEquals(1, sheet.rules.size)
        assertEquals("div", (sheet.rules.single().selectors.single().compounds.single().selectors.single()
            as CssSimpleSelector.Type).name)
    }

    @Test
    fun parsesSelectorSpecificityAndAllInitialCombinators() {
        val selectors = CssSelectorParser("article#main.note[data-x~=yes] > p + a ~ span, body p").parseSelectorList()
        assertEquals(2, selectors.size)
        assertEquals(CssSpecificity(ids = 1, classes = 2, types = 4), selectors[0].specificity)
        assertEquals(
            listOf(CssCombinator.CHILD, CssCombinator.ADJACENT_SIBLING, CssCombinator.GENERAL_SIBLING),
            selectors[0].combinators
        )
    }

    @Test
    fun rejectsPseudoSelectorsOutsideInitialProfile() {
        assertThrows(CssParseException::class.java) { CssSelectorParser("a:hover").parseSelectorList() }
    }

    @Test
    fun decodesCssEscapesInTypeIdClassAndAttributeSelectors() {
        val element = HtmlElement(
            "div",
            mapOf("id" to "a:b", "class" to "café", "data-label" to "a b", "data-name" to "Ä")
        )
        val engine = CssStyleEngine(emptyList())
        fun matches(selector: String) =
            engine.matchesSelector(CssSelectorParser(selector).parseSelectorList().single(), element)

        assertTrue(matches("div"))
        assertTrue(matches("#a\\:b"))
        assertTrue(matches(".caf\\e9 "))
        assertTrue(matches("[data-label='a\\20 b']"))
        assertTrue(matches("[data-name='Ä' i]"))
        assertFalse(matches("[data-name='ä' i]"))
    }


    @Test
    fun rejectsSelectorIdentifiersWithInvalidUnescapedStarts() {
        listOf("123", "-1item", ".123", "#123", "[123=value]", "-").forEach { selector ->
            assertThrows(CssParseException::class.java) {
                CssSelectorParser(selector).parseSelectorList()
            }
        }
    }

    @Test
    fun acceptsEscapedDigitAndDoubleHyphenIdentifiers() {
        val element = HtmlElement("custom-tag", mapOf("id" to "123", "class" to "123 --custom-tag"))
        val engine = CssStyleEngine(emptyList())
        fun matches(selector: String) =
            engine.matchesSelector(CssSelectorParser(selector).parseSelectorList().single(), element)

        assertTrue(matches(".--custom-tag"))
        assertTrue(matches("#\\31 23"))
        assertTrue(matches(".\\31 23"))
    }

    @Test
    fun selectorStringsRejectRawNewlinesAndConsumeEscapedLineContinuations() {
        assertThrows(CssParseException::class.java) {
            CssSelectorParser("[data-value='line\nbreak']").parseSelectorList()
        }
        val selector = CssSelectorParser("[data-value='line\\\nbreak']").parseSelectorList().single()
        val element = HtmlElement("div", mapOf("data-value" to "linebreak"))
        assertTrue(CssStyleEngine(emptyList()).matchesSelector(selector, element))
    }

    @Test
    fun stylesheetParserRecoversFromInvalidSelectorsAndUnclosedFinalBlocks() {
        val sheet = parser.parseStylesheet("div > { color: red } p { color: blue")
        assertEquals(1, sheet.rules.size)
        assertEquals("blue", CssStyleEngine(listOf(sheet)).computeStyle(HtmlElement("p"))["color"])
    }

    @Test
    fun stylesheetParserSkipsStrayTopLevelDelimitersAndContinues() {
        val sheet = parser.parseStylesheet("; } p { color: blue }")
        assertEquals(1, sheet.rules.size)
        assertEquals("blue", CssStyleEngine(listOf(sheet)).computeStyle(HtmlElement("p"))["color"])
    }

    @Test
    fun parserConsumesUnterminatedTrailingCommentsAtEof() {
        assertTrue(parser.parseStylesheet("/* trailing comment").rules.isEmpty())
        assertEquals("red", parser.parseDeclarations("color: red; /* trailing comment").single().value)
        assertEquals(1, parser.parseStylesheet("p { color: red } /* trailing comment").rules.size)
    }

    @Test
    fun selectorCommentsAreRemovedWithoutAddingWhitespace() {
        val sheet = parser.parseStylesheet("div/**/span { color: red }")
        val selector = sheet.rules.single().selectors.single()
        assertEquals(1, selector.compounds.size)
        assertEquals(
            "divspan",
            (selector.compounds.single().selectors.single() as CssSimpleSelector.Type).name
        )
    }

    @Test
    fun selectorWhitespaceUsesTheCssWhitespaceSet() {
        assertThrows(CssParseException::class.java) {
            CssSelectorParser("div\u000Bspan").parseSelectorList()
        }
        val selectors = CssSelectorParser("div\nspan").parseSelectorList()
        assertEquals(2, selectors.single().compounds.size)
    }

    @Test
    fun stylesheetScannerDoesNotTreatEscapedBracesAsRuleBoundaries() {
        val sheet = parser.parseStylesheet("#a\\{b { color: red }")
        assertEquals(1, sheet.rules.size)
        val element = HtmlElement("div", mapOf("id" to "a{b"))
        assertEquals("red", CssStyleEngine(listOf(sheet)).computeStyle(element)["color"])
    }

    @Test
    fun stylesheetParserUsesTokenBoundariesForQuotedAndEscapedBraces() {
        val sheet = parser.parseStylesheet(
            """p { content: "};{"; color: red } #a\{b { color: blue }"""
        )
        assertEquals(2, sheet.rules.size)

        val content = sheet.rules[0].declarations.first { it.property == "content" }
        assertEquals(""""};{"""", content.value)

        val element = HtmlElement("div", mapOf("id" to "a{b"))
        assertEquals("blue", CssStyleEngine(listOf(sheet)).computeStyle(element)["color"])
    }

    @Test
    fun stylesheetParserDoesNotCloseOuterRuleForMismatchedNestedBlockCloser() {
        val sheet = parser.parseStylesheet("p { content: [ } ]; color: red }")
        val declarations = sheet.rules.single().declarations
        assertEquals(2, declarations.size)
        assertEquals("[ } ]", declarations[0].value)
        assertEquals("red", declarations[1].value)
    }

    @Test
    fun declarationParserUsesTokenNestingForFunctionAndBlockDelimiters() {
        val declarations = parser.parseDeclarations(
            """content: "left;middle:right}"; background: image-set(url("a;b:c}") 1x, url("d") 2x); color: green"""
        )
        assertEquals(3, declarations.size)
        assertEquals("green", declarations.last().value)
        assertTrue(declarations[1].value.contains("a;b:c}"))
    }

    @Test
    fun declarationParserDoesNotSplitSemicolonsInsideFunctionTokens() {
        val declarations = parser.parseDeclarations(
            "background: var(--image, fallback; alternate); color: green"
        )
        assertEquals(2, declarations.size)
        assertEquals("var(--image, fallback; alternate)", declarations[0].value)
        assertEquals("green", declarations[1].value)
    }

    @Test
    fun tokenizerAndSelectorsReplaceEscapedEofWithReplacementCharacter() {
        assertEquals("\uFFFD", CssTokenizer("\\").tokenize().first().value)
        assertEquals("foo\uFFFD", CssTokenizer("foo\\").tokenize().first().value)
        assertEquals("1foo\uFFFD", CssTokenizer("1foo\\").tokenize().first().value)
        assertEquals("foo\uFFFD", CssTokenizer("url(foo\\").tokenize().first().value)

        val selector = CssSelectorParser("#foo\\").parseSelectorList().single()
        val element = HtmlElement("div", mapOf("id" to "foo\uFFFD"))
        assertTrue(CssStyleEngine(emptyList()).matchesSelector(selector, element))
    }

    @Test
    fun tokenizerIncludesEofInConfiguredTokenLimit() {
        assertThrows(CssParseException::class.java) {
            CssTokenizer("a", maxTokens = 1).tokenize()
        }
        assertEquals(CssTokenType.EOF, CssTokenizer("", maxTokens = 1).tokenize().single().type)
    }

    @Test
    fun matchesTypeIdClassAndAttributeSelectors() {
        val root = HtmlElement("section", mapOf("id" to "root"))
        val element = HtmlElement("a", mapOf("class" to "link active", "href" to "/docs", "lang" to "en-US"))
        root.appendChild(element)
        val selectors = CssSelectorParser("a.link.active[href^='/'][lang|=en]").parseSelectorList()
        val engine = CssStyleEngine(listOf(CssStylesheet(emptyList())))
        assertTrue(engine.matchesSelector(selectors.single(), element))
    }

    @Test
    fun matchesDescendantChildAndSiblingCombinators() {
        val root = HtmlElement("div")
        val first = HtmlElement("p", mapOf("class" to "first"))
        val second = HtmlElement("p", mapOf("class" to "second"))
        val nested = HtmlElement("b")
        root.appendChild(first)
        root.appendChild(second)
        second.appendChild(nested)
        val engine = CssStyleEngine(emptyList())
        fun matches(selector: String, target: HtmlElement) =
            engine.matchesSelector(CssSelectorParser(selector).parseSelectorList().single(), target)
        assertTrue(matches("div b", nested))
        assertTrue(matches("p > b", nested))
        assertTrue(matches(".first + .second", second))
        assertTrue(matches(".first ~ .second", second))
    }

    @Test
    fun cssRevertFallsBackToInheritedOrInitialValueInSingleAuthorOriginProfile() {
        val parent = HtmlElement("div")
        val child = HtmlElement("p", mapOf("style" to "color: revert; margin: revert"))
        val sheet = parser.parseStylesheet("div { color: purple }")
        val engine = CssStyleEngine(listOf(sheet))
        val parentStyle = engine.computeStyle(parent)
        val childStyle = engine.computeStyle(child, parentStyle)
        assertEquals("purple", childStyle["color"])
        assertEquals("0", childStyle["margin"])
    }

    @Test
    fun classAndAttributeWordMatchingUseCssWhitespaceOnly() {
        val element = HtmlElement("div", mapOf(
            "class" to "one\\u00A0two",
            "data-words" to "one\\u00A0two"
        ))
        val engine = CssStyleEngine(emptyList())
        fun matches(selector: String) =
            engine.matchesSelector(CssSelectorParser(selector).parseSelectorList().single(), element)

        assertFalse(matches(".two"))
        assertFalse(matches("[data-words~=two]"))
    }

    @Test
    fun cascadeResolvesSpecificityAndEqualSpecificitySourceOrder() {
        val element = HtmlElement("p", mapOf("id" to "target", "class" to "item"))
        val specificitySheet = parser.parseStylesheet(
            "p { color: black } .item { color: blue } #target { color: green }"
        )
        assertEquals("green", CssStyleEngine(listOf(specificitySheet)).computeStyle(element)["color"])

        val orderSheet = parser.parseStylesheet(
            ".item { color: blue } .item { color: red }"
        )
        assertEquals("red", CssStyleEngine(listOf(orderSheet)).computeStyle(element)["color"])
    }

    @Test
    fun importantStylesheetDeclarationOutranksNonImportantInlineStyle() {
        val element = HtmlElement("p", mapOf("style" to "color: orange"))
        val sheet = parser.parseStylesheet("p { color: blue !important }")
        assertEquals("blue", CssStyleEngine(listOf(sheet)).computeStyle(element)["color"])
    }

    @Test
    fun matchesAllSupportedAttributeOperatorsAndUniversalSelector() {
        val element = HtmlElement("div", mapOf(
            "data-words" to "one two three",
            "data-lang" to "en-US",
            "data-prefix" to "prefix-value",
            "data-suffix" to "value-suffix",
            "data-substring" to "x-value-y"
        ))
        val engine = CssStyleEngine(emptyList())
        listOf(
            "*",
            "[data-words~=two]",
            "[data-lang|=en]",
            "[data-prefix^=prefix]",
            "[data-suffix$=suffix]",
            "[data-substring*=value]"
        ).forEach { selector ->
            assertTrue(selector, engine.matchesSelector(
                CssSelectorParser(selector).parseSelectorList().single(),
                element
            ))
        }
    }

    @Test
    fun attributeInvalidationRecomputesFollowingSiblingSelectors() {
        val root = HtmlElement("div")
        val previous = HtmlElement("p", mapOf("class" to "before"))
        val target = HtmlElement("p", mapOf("class" to "target"))
        root.appendChild(previous)
        root.appendChild(target)
        val engine = CssStyleEngine(listOf(parser.parseStylesheet(".before + .target { color: red }")))

        assertEquals("red", engine.computeStyle(target)["color"])
        previous.setAttribute("class", "after")
        engine.invalidateAfterAttributeChange(previous)
        assertEquals("black", engine.computeStyle(target)["color"])
    }

    @Test
    fun childListInvalidationRecomputesSiblingDependentStyles() {
        val root = HtmlElement("div")
        val previous = HtmlElement("p", mapOf("class" to "before"))
        val target = HtmlElement("p", mapOf("class" to "target"))
        root.appendChild(previous)
        root.appendChild(target)
        val engine = CssStyleEngine(listOf(parser.parseStylesheet(".before + .target { color: red }")))

        assertEquals("red", engine.computeStyle(target)["color"])
        root.removeChild(previous)
        engine.invalidateAfterChildListChange(root)
        assertEquals("black", engine.computeStyle(target)["color"])
    }

    @Test
    fun cascadeUsesImportanceSpecificityAndSourceOrder() {
        val root = HtmlElement("div", mapOf("id" to "target", "class" to "item"))
        val sheet = parser.parseStylesheet(
            """div { color: black } .item { color: blue } #target { color: green } div { color: red !important }"""
        )
        assertEquals("red", CssStyleEngine(listOf(sheet)).computeStyle(root)["color"])
    }

    @Test
    fun inlineImportantDeclarationWinsOverStylesheetImportantDeclaration() {
        val element = HtmlElement("p", mapOf("style" to "color: orange !important"))
        val sheet = parser.parseStylesheet("p { color: blue !important }")
        assertEquals("orange", CssStyleEngine(listOf(sheet)).computeStyle(element)["color"])
    }

    @Test
    fun resolvesInheritanceAndCssWideKeywordsForInheritedProperties() {
        val parent = HtmlElement("div")
        val child = HtmlElement("p", mapOf("style" to "font-size: inherit; color: initial; margin: unset"))
        val sheet = parser.parseStylesheet("div { color: red; font-size: 18px }")
        val engine = CssStyleEngine(listOf(sheet))
        val parentStyle = engine.computeStyle(parent)
        val childStyle = engine.computeStyle(child, parentStyle)
        assertEquals("18px", childStyle["font-size"])
        assertEquals("black", childStyle["color"])
        assertEquals("0", childStyle["margin"])
    }

    @Test
    fun inheritsDefaultInheritedPropertiesWhenNoDeclarationExists() {
        val parent = HtmlElement("div")
        val child = HtmlElement("span")
        val engine = CssStyleEngine(listOf(parser.parseStylesheet("div { color: navy; font-family: sans-serif }")))
        val parentStyle = engine.computeStyle(parent)
        assertEquals("navy", engine.computeStyle(child, parentStyle)["color"])
        assertEquals("sans-serif", engine.computeStyle(child, parentStyle)["font-family"])
    }

    @Test
    fun computedStyleProvidesInitialValuesAndIgnoresUnsupportedProperties() {
        val sheet = parser.parseStylesheet(
            "p { color: navy; width: 100px; unknown-property: value }"
        )
        val style = CssStyleEngine(listOf(sheet)).computeStyle(HtmlElement("p"))
        assertEquals("navy", style["color"])
        assertEquals("inline", style["display"])
        assertEquals("transparent", style["background-color"])
        assertEquals("serif", style["font-family"])
        assertEquals(null, style["width"])
        assertEquals(null, style["unknown-property"])
    }

    @Test
    fun computedStyleDistinguishesInitialDisplayFromExplicitDisplay() {
        val element = HtmlElement("div")
        val defaultStyle = CssStyleEngine(emptyList()).computeStyle(element)
        assertEquals("inline", defaultStyle["display"])
        assertFalse(defaultStyle.isSpecified("display"))

        val explicitStyle = CssStyleEngine(
            listOf(parser.parseStylesheet("div { display: inline; }"))
        ).computeStyle(element)
        assertEquals("inline", explicitStyle["display"])
        assertTrue(explicitStyle.isSpecified("display"))
    }

    @Test
    fun inlineStyleParticipatesInCascade() {
        val element = HtmlElement("p", mapOf("style" to "color: orange; margin: 2px"))
        val sheet = parser.parseStylesheet("p { color: blue; margin: 4px }")
        val style = CssStyleEngine(listOf(sheet)).computeStyle(element)
        assertEquals("orange", style["color"])
        assertEquals("2px", style["margin"])
    }

    @Test
    fun invalidationClearsCachedSubtreeAndRecomputesChangedAttributes() {
        val root = HtmlElement("div")
        val child = HtmlElement("p", mapOf("class" to "before"))
        root.appendChild(child)
        val engine = CssStyleEngine(listOf(parser.parseStylesheet(".before { color: red } .after { color: blue }")))
        assertEquals("red", engine.computeStyle(child)["color"])
        child.setAttribute("class", "after")
        engine.invalidateAfterAttributeChange(child)
        assertEquals("blue", engine.computeStyle(child)["color"])
        assertTrue(engine.invalidationCount > 0)
    }

    @Test
    fun childListInvalidationClearsCacheForRemovedNodes() {
        val parent = HtmlElement("div")
        val child = HtmlElement("span")
        parent.appendChild(child)
        val engine = CssStyleEngine(listOf(parser.parseStylesheet("div > span { color: red }")))

        assertEquals("red", engine.computeStyle(child)["color"])
        parent.removeChild(child)
        engine.invalidateAfterChildListChange(parent)
        assertEquals("black", engine.computeStyle(child)["color"])
    }

    @Test
    fun childListInvalidationClearsDescendantCache() {
        val root = HtmlElement("div")
        val child = HtmlElement("p")
        root.appendChild(child)
        val engine = CssStyleEngine(listOf(parser.parseStylesheet("p { color: red }")))
        engine.computeStyle(child)
        engine.invalidateAfterChildListChange(root)
        assertEquals("red", engine.computeStyle(child)["color"])
        assertTrue(engine.invalidationCount > 0)
    }

    @Test
    fun malformedSelectorsFailClosedWhenParsedDirectlyButStylesheetParsingRecovers() {
        assertThrows(CssParseException::class.java) { CssSelectorParser("div >").parseSelectorList() }
        assertThrows(CssParseException::class.java) { CssSelectorParser("div,").parseSelectorList() }
        val recovered = parser.parseStylesheet("div { color: red")
        assertEquals(1, recovered.rules.size)
        assertEquals("red", CssStyleEngine(listOf(recovered)).computeStyle(HtmlElement("div"))["color"])
    }


    @Test
    fun enforcesCssInputTokenRuleDeclarationSelectorAndValueLimits() {
        assertThrows(CssParseException::class.java) {
            CssTokenizer("a b", maxTokens = 1).tokenize()
        }
        assertThrows(CssParseException::class.java) {
            CssParser(CssParserLimits(maxInputChars = 4)).parseStylesheet("div { color:red }")
        }
        assertThrows(CssParseException::class.java) {
            CssParser(CssParserLimits(maxRules = 1)).parseStylesheet("a { color:red } b { color:blue }")
        }
        assertThrows(CssParseException::class.java) {
            CssParser(CssParserLimits(maxDeclarations = 1)).parseDeclarations("color:red; margin:0")
        }
        assertThrows(CssParseException::class.java) {
            CssParser(CssParserLimits(maxValueChars = 3)).parseDeclarations("color:abcdef")
        }
        assertThrows(CssParseException::class.java) {
            CssParser(CssParserLimits(maxSelectorChars = 2)).parseStylesheet("div { color:red }")
        }
    }

    @Test
    fun deterministicMalformedCssInputsDoNotHangOrEscapeAsUnexpectedErrors() {
        val samples = listOf(
            "/*", "a { color", "a { color: red; }", "[x=", "a,,b { color: red }",
            "a { background: url('x;y'); }", "@supports (x:y) { a { color:red } }"
        )
        samples.forEach { sample ->
            try {
                parser.parseStylesheet(sample)
            } catch (_: CssParseException) {
                // A bounded parser rejection is allowed for malformed CSS samples.
            }
        }
    }


    @Test
    fun componentValueParserPreservesNestedFunctionsAndSimpleBlocks() {
        val values = CssComponentValueParser("calc(1px + fn([x] { y })) tail").parse()
        val function = values.first() as CssFunctionValue
        assertEquals("calc", function.name)
        assertTrue(function.closed)
        val nestedFunction = function.values.filterIsInstance<CssFunctionValue>().single()
        assertEquals("fn", nestedFunction.name)
        assertTrue(nestedFunction.closed)
        val bracket = nestedFunction.values.filterIsInstance<CssSimpleBlockValue>().first()
        assertEquals(CssTokenType.OPEN_BRACKET, bracket.opener)
        assertTrue(bracket.closed)
        assertTrue(values.last() is CssTokenValue)
    }

    @Test
    fun componentValueParserRecoversUnterminatedBlocksAtEofAndKeepsStrayClosers() {
        val values = CssComponentValueParser("fn([value").parse()
        val function = values.single() as CssFunctionValue
        assertFalse(function.closed)
        val block = function.values.single() as CssSimpleBlockValue
        assertFalse(block.closed)

        val stray = CssComponentValueParser("value)").parse().last() as CssTokenValue
        assertEquals(CssTokenType.CLOSE_PAREN, stray.token.type)
    }

    @Test
    fun componentValueParserEnforcesNestingAndComponentBudgets() {
        assertThrows(CssParseException::class.java) {
            CssComponentValueParser("f(g(x))", maxDepth = 1).parse()
        }
        assertThrows(CssParseException::class.java) {
            CssComponentValueParser("a b", maxComponents = 1).parse()
        }
    }

}
