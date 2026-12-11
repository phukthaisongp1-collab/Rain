package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.impl.Driver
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
}
