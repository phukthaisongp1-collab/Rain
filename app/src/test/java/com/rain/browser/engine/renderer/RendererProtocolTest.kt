package com.rain.browser.engine.renderer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererProtocolTest {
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
