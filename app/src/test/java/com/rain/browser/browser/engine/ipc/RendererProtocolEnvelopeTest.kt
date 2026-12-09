package com.rain.browser.browser.engine.ipc

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RendererProtocolEnvelopeTest {

    private val sessionId = "0123456789abcdef0123456789abcdef"
    private val pageId = "abcdef0123456789abcdef0123456789"
    private val requestId = "11111111111111111111111111111111"

    @Test
    fun parcelRoundTripPreservesEnvelope() {
        val expected = envelope()
        val parcel = Parcel.obtain()
        try {
            expected.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            assertEquals(expected, RendererProtocolEnvelope.CREATOR.createFromParcel(parcel))
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun rejectsUnknownMessageTypeWhenReadingParcel() {
        val parcel = Parcel.obtain()
        try {
            parcel.writeInt(RendererProtocolEnvelope.PROTOCOL_MAJOR)
            parcel.writeInt(RendererProtocolEnvelope.PROTOCOL_MINOR)
            parcel.writeString(sessionId)
            parcel.writeString(pageId)
            parcel.writeLong(4L)
            parcel.writeLong(7L)
            parcel.writeString(requestId)
            parcel.writeInt(999)
            parcel.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererProtocolEnvelope.CREATOR.createFromParcel(parcel)
            }
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun rejectsOversizedParcelBeforeReadingStringFields() {
        val parcel = Parcel.obtain()
        try {
            parcel.writeInt(RendererProtocolEnvelope.PROTOCOL_MAJOR)
            parcel.writeByteArray(ByteArray(RendererProtocolEnvelope.MAX_INLINE_CONTROL_BYTES + 1))
            parcel.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererProtocolEnvelope.CREATOR.createFromParcel(parcel)
            }
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun rejectsTruncatedMalformedParcelable() {
        val parcel = Parcel.obtain()
        try {
            parcel.writeInt(RendererProtocolEnvelope.PROTOCOL_MAJOR)
            parcel.writeInt(RendererProtocolEnvelope.PROTOCOL_MINOR)
            parcel.writeString(sessionId)
            parcel.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererProtocolEnvelope.CREATOR.createFromParcel(parcel)
            }
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun serializedEnvelopeRemainsBelowInlineControlLimit() {
        val parcel = Parcel.obtain()
        try {
            envelope().writeToParcel(parcel, 0)
            assertTrue(parcel.dataSize() <= RendererProtocolEnvelope.MAX_INLINE_CONTROL_BYTES)
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun acceptsOnlyKnownMessageTypeCodes() {
        assertEquals(RendererMessageType.RESOURCE_REQUESTED, RendererMessageType.fromWireCode(3))
        assertThrows(RendererProtocolViolation::class.java) {
            RendererMessageType.fromWireCode(999)
        }
    }

    @Test
    fun rejectsInvalidIdentifiersAndProtocolVersions() {
        assertThrows(RendererProtocolViolation::class.java) {
            envelope(session = "not-a-128-bit-id")
        }
        assertThrows(RendererProtocolViolation::class.java) {
            envelope(major = 2)
        }
        assertThrows(RendererProtocolViolation::class.java) {
            envelope(minor = -1)
        }
    }

    @Test
    fun rejectsNegativeGenerationAndNonPositiveSequence() {
        assertThrows(RendererProtocolViolation::class.java) {
            envelope(generation = -1)
        }
        assertThrows(RendererProtocolViolation::class.java) {
            envelope(sequence = 0)
        }
    }

    @Test
    fun acceptsReconnectHelloWithAdvancedDocumentGeneration() {
        val hello = envelope(generation = 7L, sequence = 1L, type = RendererMessageType.HELLO)
        assertEquals(7L, hello.documentGeneration)
        assertEquals(1L, hello.sequenceNumber)
    }

    @Test
    fun rejectsWrongSessionPageStaleGenerationAndReplayedSequence() {
        val message = envelope(sequence = 7)
        assertThrows(RendererProtocolViolation::class.java) {
            message.validateForSession("ffffffffffffffffffffffffffffffff", pageId, 4, 6)
        }
        assertThrows(RendererProtocolViolation::class.java) {
            message.validateForSession(sessionId, "ffffffffffffffffffffffffffffffff", 4, 6)
        }
        assertThrows(RendererProtocolViolation::class.java) {
            message.validateForSession(sessionId, pageId, 5, 6)
        }
        assertThrows(RendererProtocolViolation::class.java) {
            message.validateForSession(sessionId, pageId, 4, 7)
        }
        message.validateForSession(sessionId, pageId, 4, 6)
    }

    private fun envelope(
        session: String = sessionId,
        major: Int = RendererProtocolEnvelope.PROTOCOL_MAJOR,
        minor: Int = RendererProtocolEnvelope.PROTOCOL_MINOR,
        generation: Long = 4,
        sequence: Long = 7,
        type: RendererMessageType = RendererMessageType.RESOURCE_REQUESTED,
    ) = RendererProtocolEnvelope(
        protocolMajor = major,
        protocolMinor = minor,
        sessionId = session,
        pageId = pageId,
        documentGeneration = generation,
        sequenceNumber = sequence,
        requestId = requestId,
        messageType = type,
    )
}
