package com.rain.browser.engine.renderer

import android.os.BadParcelableException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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
    fun parcelRejectsOversizedIdentifierBeforeAllocatingString() {
        val parcel = android.os.Parcel.obtain()
        try {
            parcel.writeInt(RendererProtocol.CURRENT_MAJOR)
            parcel.writeInt(RendererProtocol.CURRENT_MINOR)
            parcel.writeInt(RendererMessageType.PING.wireValue)
            parcel.writeInt(RendererProtocol.MAX_IDENTIFIER_LENGTH * 4 + 1)
            parcel.setDataPosition(0)
            try {
                RendererEnvelope.CREATOR.createFromParcel(parcel)
                throw AssertionError("Expected oversized identifier to be rejected")
            } catch (_: BadParcelableException) {
                // Expected: reject the declared length before allocating identifier bytes.
            }
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun protocolFactoryRejectsOversizedIdentifiers() {
        try {
            RendererProtocol.create(
                RendererMessageType.PING,
                "s".repeat(RendererProtocol.MAX_IDENTIFIER_LENGTH + 1),
                1L,
                "request-1",
                1L
            )
            throw AssertionError("Expected oversized identifier to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: validate identifier bounds before creating the envelope.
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
    fun unsupportedFutureMinorVersionIsRejected() {
        val envelope = RendererEnvelope(
            protocolMajor = RendererProtocol.CURRENT_MAJOR,
            protocolMinor = RendererProtocol.CURRENT_MINOR + 1,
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
    fun descriptorLeaseClosesExactlyOnceAndTransferOwnsDuplicate() {
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        val source = RendererDescriptorLease(pipe[0])
        val transferred = source.duplicateForTransfer()
        try {
            source.close()
            source.close()
            assertTrue(source.isClosed)
            assertFalse(transferred.isClosed)
        } finally {
            transferred.close()
            pipe[1].close()
        }
        assertTrue(transferred.isClosed)
    }

    @Test
    fun frameEnvelopeValidatesMetadataAndIndependentDescriptorOwnership() {
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        val frame = RendererFrameEnvelope(
            byteLength = 64L * 64L * 4L,
            width = 64,
            height = 64,
            strideBytes = 64 * 4,
            pixelFormat = RendererFrameEnvelope.PIXEL_FORMAT_RGBA_8888,
            sequence = 1L,
            rendererGeneration = 3L,
            descriptorLease = RendererDescriptorLease(pipe[0])
        )
        val transferred = frame.duplicateForTransfer()
        try {
            assertNull(frame.validate())
            assertNull(transferred.validate())
            frame.close()
            assertTrue(frame.validate() == RendererFrameError.DESCRIPTOR_CLOSED)
            assertNull(transferred.validate())
        } finally {
            transferred.close()
            pipe[1].close()
        }
    }

    @Test
    fun frameEnvelopeRejectsInvalidStrideAndOversizedFrame() {
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        val invalidStride = RendererFrameEnvelope(
            byteLength = 64L * 64L * 4L,
            width = 64,
            height = 64,
            strideBytes = 64,
            pixelFormat = RendererFrameEnvelope.PIXEL_FORMAT_RGBA_8888,
            sequence = 1L,
            rendererGeneration = 1L,
            descriptorLease = RendererDescriptorLease(pipe[0])
        )
        try {
            assertEquals(RendererFrameError.INVALID_STRIDE, invalidStride.validate())
        } finally {
            invalidStride.close()
            pipe[1].close()
        }

        val secondPipe = android.os.ParcelFileDescriptor.createPipe()
        val oversized = RendererFrameEnvelope(
            byteLength = RendererFrameEnvelope.MAX_FRAME_BYTES + 1L,
            width = 4096,
            height = 4096,
            strideBytes = 4096 * 4,
            pixelFormat = RendererFrameEnvelope.PIXEL_FORMAT_RGBA_8888,
            sequence = 2L,
            rendererGeneration = 1L,
            descriptorLease = RendererDescriptorLease(secondPipe[0])
        )
        try {
            assertEquals(RendererFrameError.INVALID_LENGTH, oversized.validate())
        } finally {
            oversized.close()
            secondPipe[1].close()
        }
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
        val envelope = RendererEnvelope(
            protocolMajor = RendererProtocol.CURRENT_MAJOR,
            protocolMinor = RendererProtocol.CURRENT_MINOR,
            messageType = RendererMessageType.PING.wireValue,
            sessionId = "session-1",
            rendererGeneration = 1L,
            correlationId = "request-1",
            sequence = 1L,
            payload = ByteArray(RendererProtocol.MAX_PAYLOAD_BYTES + 1)
        )

        assertEquals(
            RendererProtocolError.PAYLOAD_TOO_LARGE,
            RendererProtocol.validate(envelope)
        )
    }

    @Test
    fun protocolFactoryRejectsOversizedPayloadBeforeCopy() {
        try {
            RendererProtocol.create(
                RendererMessageType.PING,
                "session-1",
                1L,
                "request-1",
                1L,
                ByteArray(RendererProtocol.MAX_PAYLOAD_BYTES + 1)
            )
            throw AssertionError("Expected oversized payload to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: reject before creating the envelope copy.
        }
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
