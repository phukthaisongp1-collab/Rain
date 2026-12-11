package com.rain.browser.browser.engine.html

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

class Html5libTreeConstructionTest {
    @Test
    fun matchesPinnedNonScriptedTreeConstructionCorpus() {
        val index = resourceText("/html5lib-tests/index.txt")
        val paths = index.lineSequence()
            .filter { it.startsWith("tree-construction/") }
            .toList()

        var passed = 0
        var skipped = 0
        val failures = mutableListOf<String>()

        for (path in paths) {
            val content = resourceText("/html5lib-tests/$path")
            val cases = parseCases(content)
            for ((caseIndex, testCase) in cases.withIndex()) {
                val reason = skipReason(testCase)
                if (reason != null) {
                    skipped++
                    continue
                }

                try {
                    val actual = if (testCase.fragmentContext == null) {
                        dumpDocument(RainHtmlParser.parse(testCase.input))
                    } else {
                        val (contextTag, contextNamespace) = parseContext(testCase.fragmentContext)
                        dumpFragment(
                            RainHtmlParser.parseFragment(
                                testCase.input,
                                contextTag,
                                contextNamespace,
                            )
                        )
                    }

                    if (actual == testCase.expectedTree) {
                        passed++
                    } else if (failures.size < MAX_FAILURES) {
                        failures += buildString {
                            append(path)
                            append(" case ")
                            append(caseIndex)
                            append(": tree mismatch\nEXPECTED:\n")
                            append(testCase.expectedTree.take(MAX_DIFF_CHARS))
                            append("\nACTUAL:\n")
                            append(actual.take(MAX_DIFF_CHARS))
                        }
                    }
                } catch (error: Throwable) {
                    if (failures.size < MAX_FAILURES) {
                        failures += "$path case $caseIndex threw ${error::class.java.simpleName}: ${error.message}"
                    }
                }
            }
        }

        val summary = "html5lib tree-construction: passed=$passed failed=${failures.size} skipped=$skipped files=${paths.size}"
        assertTrue(
            "$summary\n${failures.joinToString(separator = "\n\n")}",
            failures.isEmpty() && passed > 0,
        )
    }

    private data class TreeCase(
        val input: String,
        val expectedTree: String,
        val fragmentContext: String?,
        val scriptEnabled: Boolean,
    )

    private fun parseCases(source: String): List<TreeCase> {
        val lines = source.replace("\r\n", "\n").split("\n")
        val result = mutableListOf<TreeCase>()
        val metadataMarkers = setOf(
            "#new-errors",
            "#document-fragment",
            "#script-on",
            "#script-off",
            "#document",
        )
        var index = 0

        while (index < lines.size) {
            if (lines[index] != "#data") {
                index++
                continue
            }
            index++

            val dataLines = mutableListOf<String>()
            while (index < lines.size && lines[index] != "#errors") {
                dataLines += lines[index++]
            }
            if (index >= lines.size) break
            index++ // #errors

            while (index < lines.size && lines[index] !in metadataMarkers) {
                index++
            }

            if (index < lines.size && lines[index] == "#new-errors") {
                index++
                while (index < lines.size && lines[index] !in metadataMarkers) {
                    index++
                }
            }

            var fragmentContext: String? = null
            if (index < lines.size && lines[index] == "#document-fragment") {
                index++
                fragmentContext = lines.getOrNull(index)
                index++
            }

            var scriptEnabled = false
            if (index < lines.size && lines[index] == "#script-on") {
                scriptEnabled = true
                index++
            } else if (index < lines.size && lines[index] == "#script-off") {
                scriptEnabled = false
                index++
            }

            if (index >= lines.size || lines[index] != "#document") {
                continue
            }
            index++

            val expectedLines = mutableListOf<String>()
            while (index < lines.size && lines[index] != "#data") {
                expectedLines += lines[index++]
            }

            result += TreeCase(
                input = normalizeInputSection(dataLines),
                expectedTree = normalizeSection(expectedLines),
                fragmentContext = fragmentContext,
                scriptEnabled = scriptEnabled,
            )
        }
        return result
    }

    private fun normalizeInputSection(lines: List<String>): String {\n        val hasExplicitTrailingNewline = lines.lastOrNull() == ""\n        val normalized = lines.toMutableList()\n        if (hasExplicitTrailingNewline) normalized.removeAt(normalized.lastIndex)\n        val content = normalized.joinToString(separator = "\\n")\n        return if (hasExplicitTrailingNewline) "$content\\n" else content\n    }\n\n    private fun normalizeSection(lines: List<String>): String {
        val normalized = lines.toMutableList()
        if (normalized.lastOrNull() == "") normalized.removeAt(normalized.lastIndex)
        if (normalized.isEmpty()) return ""
        return normalized.joinToString(separator = "\n", postfix = "\n")
    }

    private fun skipReason(testCase: TreeCase): String? {
        if (testCase.scriptEnabled) return "script-enabled test"
        if (testCase.expectedTree.contains("<keygen>")) return "legacy keygen test"
        if (testCase.input.contains("<noscript", ignoreCase = true)) return "scripting-mode-dependent noscript test"
        return null
    }

    private fun parseContext(value: String): Pair<String, String> {
        val normalized = value.trim()
        return when {
            normalized.startsWith("svg ") ->
                normalized.removePrefix("svg ") to SVG_NAMESPACE
            normalized.startsWith("math ") ->
                normalized.removePrefix("math ") to MATHML_NAMESPACE
            else -> normalized to HTML_NAMESPACE
        }
    }

    private fun dumpDocument(document: HtmlDocument): String = buildString {
        document.children.forEach { appendNode(it, 0) }
    }

    private fun dumpFragment(fragment: HtmlDocumentFragment): String = buildString {
        fragment.children.forEach { appendNode(it, 0) }
    }

    private fun StringBuilder.appendNode(node: HtmlNode, level: Int) {
        when (node) {
            is HtmlDoctype -> {
                appendLead(level)
                append("<!DOCTYPE ")
                append(node.name)
                val publicId = node.publicIdentifier.orEmpty()
                val systemId = node.systemIdentifier.orEmpty()
                if (publicId.isNotEmpty() || systemId.isNotEmpty()) {
                    append(" \"")
                    append(publicId)
                    append("\" \"")
                    append(systemId)
                    append("\"")
                }
                append(">\n")
            }
            is HtmlComment -> {
                appendLead(level)
                append("<!-- ")
                append(node.data)
                append(" -->\n")
            }
            is HtmlText -> {
                appendLead(level)
                append('"')
                append(node.textContent)
                append("\"\n")
            }
            is HtmlElement -> {
                appendLead(level)
                append('<')
                append(elementNamespacePrefix(node.namespaceUri))
                append(node.tagName)
                append(">\n")

                node.attributesWithNamespaceSnapshot()
                    .map { attribute -> attributeDumpName(node.namespaceUri, attribute) to attribute.value }
                    .sortedBy { it.first }
                    .forEach { (name, value) ->
                        appendLead(level + 1)
                        append(name)
                        append("=\"")
                        append(value)
                        append("\"\n")
                    }

                val templateContent = node.templateContent
                if (templateContent != null) {
                    appendLead(level + 1)
                    append("content\n")
                    templateContent.children.forEach { appendNode(it, level + 2) }
                } else {
                    node.children.forEach { appendNode(it, level + 1) }
                }
            }
            is HtmlDocumentFragment -> node.children.forEach { appendNode(it, level) }
            is HtmlDocument -> node.children.forEach { appendNode(it, level) }
        }
    }

    private fun StringBuilder.appendLead(level: Int) {
        append("| ")
        repeat(level) { append("  ") }
    }

    private fun elementNamespacePrefix(namespaceUri: String): String = when (namespaceUri) {
        HTML_NAMESPACE -> ""
        SVG_NAMESPACE -> "svg "
        MATHML_NAMESPACE -> "math "
        else -> "otherns "
    }

    private fun attributeDumpName(elementNamespace: String, attribute: HtmlAttribute): String =
        when (attribute.namespaceUri) {
            XLINK_NAMESPACE -> "xlink ${attribute.localName}"
            XML_NAMESPACE -> "xml ${attribute.localName}"
            XMLNS_NAMESPACE -> "xmlns ${attribute.localName}"
            else -> if (
                elementNamespace == HTML_NAMESPACE ||
                elementNamespace == SVG_NAMESPACE ||
                elementNamespace == MATHML_NAMESPACE
            ) {
                attribute.localName
            } else {
                "otherns ${attribute.localName}"
            }
        }

    private fun resourceText(path: String): String {
        val stream = javaClass.getResourceAsStream(path)
            ?: error("Missing pinned html5lib resource: $path")
        return stream.use { input ->
            BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).readText()
        }
    }

    private companion object {
        const val MAX_FAILURES = 20
        const val MAX_DIFF_CHARS = 1800
    }
}
