package com.rain.browser.browser

import com.rain.browser.downloads.VideoSourceValidator
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WebMessagePayloadValidatorTest {
    @Test
    fun acceptsValidPlayAndGeometryCommands() {
        assertNotNull(WebMessagePayloadValidator.parse(validPayload("play"), VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
        assertNotNull(WebMessagePayloadValidator.parse(validPayload("geometry"), VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
    }

    @Test
    fun rejectsRawMessagesLargerThanSixteenKilobytes() {
        val oversized = " ".repeat(WebMessagePayloadValidator.MAX_RAW_MESSAGE_BYTES + 1)
        assertNull(WebMessagePayloadValidator.parse(oversized, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val oversizedUtf8 = "€".repeat(WebMessagePayloadValidator.MAX_RAW_MESSAGE_BYTES / 2)
        assertNull(WebMessagePayloadValidator.parse(oversizedUtf8, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
    }

    @Test
    fun rejectsUnknownCommandsAndUnknownFields() {
        assertNull(WebMessagePayloadValidator.parse(validPayload("execute"), VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
        val withUnknownField = validPayload("play").dropLast(1) + ",\"extra\":true}"
        assertNull(WebMessagePayloadValidator.parse(withUnknownField, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val withUnknownRectField = validPayload("geometry").replace(
            "\"height\":180.0",
            "\"height\":180.0,\"unexpected\":1"
        )
        assertNull(WebMessagePayloadValidator.parse(withUnknownRectField, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
    }

    @Test
    fun rejectsWrongFieldTypesAndOverlongStrings() {
        val wrongSourceType = validPayload("play").replace(
            "\"src\":\"https://example.com/video.mp4\"",
            "\"src\":42"
        )
        assertNull(WebMessagePayloadValidator.parse(wrongSourceType, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val tooLongId = "x".repeat(WebMessagePayloadValidator.MAX_ELEMENT_ID_LENGTH + 1)
        val overlongId = validPayload("play").replace(
            "\"id\":\"rain-video-1\"",
            "\"id\":\"$tooLongId\""
        )
        assertNull(WebMessagePayloadValidator.parse(overlongId, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val tooLongSource = "https://example.com/" + "x".repeat(WebMessagePayloadValidator.MAX_SOURCE_LENGTH)
        val overlongSource = validPayload("play").replace("https://example.com/video.mp4", tooLongSource)
        assertNull(WebMessagePayloadValidator.parse(overlongSource, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
    }

    @Test
    fun rejectsNonFiniteNegativeAndOutOfViewportGeometry() {
        val nonFinite = validPayload("geometry").replace("\"left\":10.0", "\"left\":1e309")
        assertNull(WebMessagePayloadValidator.parse(nonFinite, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val negative = validPayload("geometry").replace("\"left\":10.0", "\"left\":-1.0")
        assertNull(WebMessagePayloadValidator.parse(negative, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val tooWide = validPayload("geometry").replace("\"width\":320.0", "\"width\":2000.0")
        assertNull(WebMessagePayloadValidator.parse(tooWide, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val outsideViewport = validPayload("geometry").replace("\"left\":10.0", "\"left\":700.0")
        assertNull(WebMessagePayloadValidator.parse(outsideViewport, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val wrongGeometryType = validPayload("geometry").replace("\"top\":20.0", "\"top\":\"20\"")
        assertNull(WebMessagePayloadValidator.parse(wrongGeometryType, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
    }

    @Test
    fun rejectsWrongCurrentTimeAndVideoIndexTypes() {
        val wrongCurrentTime = validPayload("play").replace("\"currentTime\":12.5", "\"currentTime\":\"12.5\"")
        assertNull(WebMessagePayloadValidator.parse(wrongCurrentTime, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val fractionalIndex = validPayload("play").replace("\"videoIndex\":0", "\"videoIndex\":0.5")
        assertNull(WebMessagePayloadValidator.parse(fractionalIndex, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val negativeTime = validPayload("play").replace("\"currentTime\":12.5", "\"currentTime\":-1.0")
        assertNull(WebMessagePayloadValidator.parse(negativeTime, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))
    }

    @Test
    fun rejectsUnsupportedUrlSchemesAndVideoValidatorRejectsNonHttpSources() {
        val unsupported = validPayload("play").replace(
            "https://example.com/video.mp4",
            "ftp://example.com/video.mp4"
        )
        assertNull(WebMessagePayloadValidator.parse(unsupported, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val missingHost = validPayload("play").replace(
            "https://example.com/video.mp4",
            "https:/video.mp4"
        )
        assertNull(WebMessagePayloadValidator.parse(missingHost, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        val nonHttpsBlob = validPayload("play").replace(
            "https://example.com/video.mp4",
            "blob:http://example.com/opaque-id"
        )
        assertNull(WebMessagePayloadValidator.parse(nonHttpsBlob, VIEWPORT_WIDTH, VIEWPORT_HEIGHT))

        assertNull(runCatching { VideoSourceValidator.validate("javascript:alert(1)") }.getOrNull())
    }

    private fun validPayload(command: String): String =
        """{"type":"$command","id":"rain-video-1","src":"https://example.com/video.mp4","currentTime":12.5,"videoIndex":0,"rect":{"left":10.0,"top":20.0,"width":320.0,"height":180.0}}"""

    private companion object {
        const val VIEWPORT_WIDTH = 720.0
        const val VIEWPORT_HEIGHT = 1280.0
    }
}
