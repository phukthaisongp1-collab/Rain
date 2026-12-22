package com.rain.browser.services.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CoreLoggerTest {
    private class RecordingSink : CoreLogSink {
        val entries = mutableListOf<Triple<Int, String, String>>()

        override fun write(priority: Int, tag: String, event: String) {
            entries += Triple(priority, tag, event)
        }
    }

    @Test
    fun writesOnlyValidatedStructuredEvents() {
        val sink = RecordingSink()
        val logger = CoreLogger(sink)

        logger.log(CoreLogLevel.INFO, "module-registry", "module_started")

        assertEquals(1, sink.entries.size)
        assertEquals("RAIN.module-registry", sink.entries.single().second)
        assertEquals("module_started", sink.entries.single().third)
    }

    @Test
    fun rejectsSensitiveEventNamesBeforeWriting() {
        val sink = RecordingSink()
        val logger = CoreLogger(sink)

        assertThrows(IllegalArgumentException::class.java) {
            logger.log(CoreLogLevel.INFO, "auth", "access_token_received")
        }

        assertEquals(0, sink.entries.size)
    }

    @Test
    fun rejectsFreeFormPayloadsThatCouldContainSecrets() {
        val sink = RecordingSink()
        val logger = CoreLogger(sink)

        assertThrows(IllegalArgumentException::class.java) {
            logger.log(CoreLogLevel.ERROR, "core", "cookie=session-secret")
        }

        assertEquals(0, sink.entries.size)
    }
}
