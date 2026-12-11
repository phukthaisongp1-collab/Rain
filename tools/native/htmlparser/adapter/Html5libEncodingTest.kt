package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.io.Encoding
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class Html5libEncodingTest {
    @Test
    fun matchesPinnedNonScriptedEncodingCorpus() {
        val files = listOf(
            "tests1.dat",
            "tests2.dat",
            "test-yahoo-jp.dat",
        )
        var passed = 0
        val failures = mutableListOf<String>()

        for (file in files) {
            val bytes = resourceBytes("/html5lib-tests/encoding/$file")
            val cases = parseCases(bytes)
            for ((index, testCase) in cases.withIndex()) {
                try {
                    val actual = RainHtmlParser.detectEncodingName(testCase.input)
                    val expected = Encoding.forName(testCase.expectedLabel)
                        .newDecoder()
                        .charset()
                        .name()
                    if (actual.equals(expected, ignoreCase = true)) {
                        passed++
                    } else if (failures.size < MAX_FAILURES) {
                        failures += "$file case $index: expected=$expected actual=$actual"
                    }
                } catch (error: Throwable) {
                    if (failures.size < MAX_FAILURES) {
                        failures += "$file case $index threw ${error::class.java.simpleName}: ${error.message}"
                    }
                }
            }
        }

        val summary = "html5lib encoding: passed=$passed failed=${failures.size} skipped=0 files=${files.size}"
        println(summary)
        assertTrue(
            "$summary\n${failures.joinToString("\n")}",
            failures.isEmpty() && passed > 0,
        )
    }

    private data class EncodingCase(
        val input: ByteArray,
        val expectedLabel: String,
    )

    private fun parseCases(bytes: ByteArray): List<EncodingCase> {
        val result = mutableListOf<EncodingCase>()
        val dataHeader = "#data\n".toByteArray(Charsets.US_ASCII)
        val encodingMarker = "\n#encoding\n".toByteArray(Charsets.US_ASCII)
        var offset = 0

        while (offset < bytes.size) {
            offset = skipBlankLines(bytes, offset)
            if (!bytes.startsWithAt(dataHeader, offset)) break
            offset += dataHeader.size

            val markerIndex = bytes.indexOfBytes(encodingMarker, offset)
            if (markerIndex < 0) break

            val input = bytes.copyOfRange(offset, markerIndex)
            val labelStart = markerIndex + encodingMarker.size
            val (label, nextOffset) = readAsciiLine(bytes, labelStart)
            if (label.isNotBlank()) {
                result += EncodingCase(input, label.trim())
            }
            offset = nextOffset
        }

        return result
    }

    private fun skipBlankLines(bytes: ByteArray, start: Int): Int {
        var offset = start
        while (offset < bytes.size && (bytes[offset] == 0x0A.toByte() || bytes[offset] == 0x0D.toByte())) {
            offset++
        }
        return offset
    }

    private fun readAsciiLine(bytes: ByteArray, start: Int): Pair<String, Int> {
        var end = start
        while (end < bytes.size && bytes[end] != 0x0A.toByte()) end++
        val lineEnd = if (end > start && bytes[end - 1] == 0x0D.toByte()) end - 1 else end
        val value = bytes.copyOfRange(start, lineEnd).toString(Charsets.US_ASCII)
        return value to minOf(end + 1, bytes.size)
    }

    private fun ByteArray.startsWithAt(value: ByteArray, offset: Int): Boolean {
        if (offset < 0 || offset + value.size > size) return false
        return value.indices.all { this[offset + it] == value[it] }
    }

    private fun ByteArray.indexOfBytes(value: ByteArray, start: Int): Int {
        if (value.isEmpty()) return start
        for (index in start..(size - value.size)) {
            if (startsWithAt(value, index)) return index
        }
        return -1
    }

    private fun resourceBytes(path: String): ByteArray {
        val stream = javaClass.getResourceAsStream(path)
            ?: error("Missing pinned html5lib encoding resource: $path")
        return stream.use { input ->
            val output = ByteArrayOutputStream()
            input.copyTo(output)
            output.toByteArray()
        }
    }

    private companion object {
        const val MAX_FAILURES = 30
    }
}
