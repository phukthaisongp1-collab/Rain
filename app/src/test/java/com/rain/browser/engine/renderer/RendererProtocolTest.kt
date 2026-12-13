package com.rain.browser.engine.renderer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererProtocolTest {
    @Test
    fun parcelRoundTripPreservesEnvelopeAndPayload() {
        val original = RendererProtocol.create(
            RendererMessageType.PING,
            "session-parcel",
            4L,
            "correlation-parcel",
            9L,
            byteArrayOf(1, 2, 3, 4)
        )
        val parcel = android.os.Parcel.obtain()
        try {
            original.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            val restored = RendererEnvelope.CREATOR.createFromParcel(parcel)
            assertEquals(original, restored)
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun unsupportedProtocolMajorIsRejected() {
        val envelope = RendererEnvelope(
            protocolMajor = RendererProtocol.CURRENT_MAJOR + 1,
            protocolMinor = 0,
            messageType = RendererMessageType.PING.wireValue,
            sessionId = "session-1",
            rendererGeneration = 1L,
            correlationId = "request-1",
            sequence = 1L,
            payload = byteArrayOf()
        )
        assertEquals(
            RendererProtocolError.INVALID_VERSION,
            RendererProtocol.validate(envelope)
        )
    }

    @Test
    fun requestWindowEnforcesOutstandingLimitAndIdempotentCompletion() {
        val window = RendererRequestWindow(maximumOutstanding = 2)
        assertTrue(window.register("request-1", 100L))
        assertTrue(window.register("request-2", 100L))
        assertFalse(window.register("request-3", 100L))
        assertFalse(window.register("request-2", 100L))
        assertEquals(2, window.outstandingCount())
        assertTrue(window.complete("request-1"))
        assertFalse(window.complete("request-1"))
        assertTrue(window.register("request-3", 100L))
        assertTrue(window.cancel("request-2"))
        assertFalse(window.cancel("request-2"))
        assertEquals(1, window.outstandingCount())
        window.clear()
        assertEquals(0, window.outstandingCount())
    }

    @Test
    fun requestWindowExpiresOnlyAtOrAfterMonotonicDeadline() {
        val window = RendererRequestWindow(maximumOutstanding = 1)
        assertTrue(window.register("request-timeout", 500L))
        assertFalse(window.expire("request-timeout", 499L))
        assertEquals(1, window.outstandingCount())
        assertTrue(window.expire("request-timeout", 500L))
        assertFalse(window.expire("request-timeout", 501L))
        assertEquals(0, window.outstandingCount())
    }

    @Test
    fun validEnvelopePassesStructuralValidation() {
        val envelope = RendererProtocol.create(
            RendererMessageType.PING,
            "session-1",
            1L,
            "request-1",
            1L
        )

        assertNull(RendererProtocol.validate(envelope))
    }

    @Test
    fun oversizedPayloadIsRejected() {
        val envelope = RendererProtocol.create(
            RendererMessageType.PING,
            "session-1",
            1L,
            "request-1",
            1L,
            ByteArray(RendererProtocol.MAX_PAYLOAD_BYTES + 1)
        )

        assertEquals(
            RendererProtocolError.PAYLOAD_TOO_LARGE,
            RendererProtocol.validate(envelope)
        )
    }

    @Test
    fun unknownMessageTypeIsRejected() {
        val envelope = RendererEnvelope(
            RendererProtocol.CURRENT_MAJOR,
            RendererProtocol.CURRENT_MINOR,
            999,
            "session-1",
            1L,
            "request-1",
            1L,
            byteArrayOf()
        )

        assertEquals(
            RendererProtocolError.UNKNOWN_MESSAGE_TYPE,
            RendererProtocol.validate(envelope)
        )
    }

    @Test
    fun sessionGuardRejectsWrongSessionGenerationAndReplay() {
        val guard = RendererSessionGuard()
        assertTrue(guard.begin("session-1", 7L))

        val first = RendererProtocol.create(
            RendererMessageType.PING, "session-1", 7L, "r1", 1L
        )
        assertNull(guard.validate(first))
        assertEquals(
            RendererProtocolError.REPLAYED_OR_OUT_OF_ORDER,
            guard.validate(first)
        )

        val wrongSession = RendererProtocol.create(
            RendererMessageType.PING, "session-2", 7L, "r2", 2L
        )
        assertEquals(
            RendererProtocolError.SESSION_MISMATCH,
            guard.validate(wrongSession)
        )

        val staleGeneration = RendererProtocol.create(
            RendererMessageType.PING, "session-1", 6L, "r3", 3L
        )
        assertEquals(
            RendererProtocolError.GENERATION_MISMATCH,
            guard.validate(staleGeneration)
        )
    }

    @Test
    fun guardRejectsOutOfOrderSequence() {
        val guard = RendererSessionGuard()
        guard.begin("session-1", 1L)
        assertNull(guard.validate(
            RendererProtocol.create(RendererMessageType.PING, "session-1", 1L, "r1", 3L)
        ))
        assertEquals(
            RendererProtocolError.REPLAYED_OR_OUT_OF_ORDER,
            guard.validate(
                RendererProtocol.create(RendererMessageType.PING, "session-1", 1L, "r2", 2L)
            )
        )
    }

    @Test
    fun maximumPayloadBoundaryIsAccepted() {
        val envelope = RendererProtocol.create(
            RendererMessageType.PING,
            "session-1",
            1L,
            "request-1",
            1L,
            ByteArray(RendererProtocol.MAX_PAYLOAD_BYTES)
        )
        assertNull(RendererProtocol.validate(envelope))
        assertEquals(1, RendererProtocol.MAX_RESTART_ATTEMPTS)
    }
}
