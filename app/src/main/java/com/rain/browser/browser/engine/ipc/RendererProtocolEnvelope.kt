package com.rain.browser.browser.engine.ipc

import android.os.Parcel
import android.os.Parcelable

/**
 * Bounded v1 control-message envelope.
 *
 * Payload-specific data is deliberately carried by separate typed AIDL
 * structures or read-only file-descriptor streams, never by an unbounded map.
 */
data class RendererProtocolEnvelope(
    val protocolMajor: Int,
    val protocolMinor: Int,
    val sessionId: String,
    val pageId: String,
    val documentGeneration: Long,
    val sequenceNumber: Long,
    val requestId: String,
    val messageType: RendererMessageType,
) : Parcelable {

    init {
        if (protocolMajor != PROTOCOL_MAJOR) {
            throw RendererProtocolViolation("Unsupported Renderer protocol major version.")
        }
        if (protocolMinor < 0) {
            throw RendererProtocolViolation("Protocol minor version cannot be negative.")
        }
        requireIdentifier(sessionId, "sessionId")
        requireIdentifier(pageId, "pageId")
        requireIdentifier(requestId, "requestId")
        if (documentGeneration < 0L) {
            throw RendererProtocolViolation("Document generation cannot be negative.")
        }
        if (sequenceNumber <= 0L) {
            throw RendererProtocolViolation("Sequence number must be positive.")
        }
    }

    private constructor(parcel: Parcel) : this(
        protocolMajor = parcel.readInt(),
        protocolMinor = parcel.readInt(),
        sessionId = requireNotNull(parcel.readString()) { "Missing sessionId." },
        pageId = requireNotNull(parcel.readString()) { "Missing pageId." },
        documentGeneration = parcel.readLong(),
        sequenceNumber = parcel.readLong(),
        requestId = requireNotNull(parcel.readString()) { "Missing requestId." },
        messageType = RendererMessageType.fromWireCode(parcel.readInt()),
    )

    override fun writeToParcel(destination: Parcel, flags: Int) {
        destination.writeInt(protocolMajor)
        destination.writeInt(protocolMinor)
        destination.writeString(sessionId)
        destination.writeString(pageId)
        destination.writeLong(documentGeneration)
        destination.writeLong(sequenceNumber)
        destination.writeString(requestId)
        destination.writeInt(messageType.wireCode)
    }

    override fun describeContents(): Int = 0

    fun validateForSession(
        expectedSessionId: String,
        expectedPageId: String,
        expectedGeneration: Long,
        lastAcceptedSequence: Long,
    ) {
        if (sessionId != expectedSessionId) {
            throw RendererProtocolViolation("Renderer message belongs to another session.")
        }
        if (pageId != expectedPageId) {
            throw RendererProtocolViolation("Renderer message belongs to another page.")
        }
        if (documentGeneration != expectedGeneration) {
            throw RendererProtocolViolation("Renderer message has a stale or unexpected generation.")
        }
        if (sequenceNumber <= lastAcceptedSequence) {
            throw RendererProtocolViolation("Renderer message sequence is duplicated or out of order.")
        }
    }

    companion object {
        const val PROTOCOL_MAJOR = 1
        const val PROTOCOL_MINOR = 1
        const val MAX_IDENTIFIER_LENGTH = 32
        const val MAX_INLINE_CONTROL_BYTES = 16 * 1024

        private val IDENTIFIER_PATTERN = Regex("^[0-9a-f]{32}$")

        private fun requireIdentifier(value: String, fieldName: String) {
            if (value.length != MAX_IDENTIFIER_LENGTH ||
                !IDENTIFIER_PATTERN.matches(value)
            ) {
                throw RendererProtocolViolation("$fieldName must be a 128-bit lowercase hexadecimal identifier.")
            }
        }

        @JvmField
        val CREATOR: Parcelable.Creator<RendererProtocolEnvelope> =
            object : Parcelable.Creator<RendererProtocolEnvelope> {
                override fun createFromParcel(source: Parcel): RendererProtocolEnvelope {
                    if (source.dataAvail() > MAX_INLINE_CONTROL_BYTES) {
                        throw RendererProtocolViolation("Renderer control message exceeds the 16 KiB limit.")
                    }
                    return try {
                        RendererProtocolEnvelope(source)
                    } catch (failure: RendererProtocolViolation) {
                        throw failure
                    } catch (failure: RuntimeException) {
                        throw RendererProtocolViolation("Malformed Renderer protocol Parcel.")
                    }
                }

                override fun newArray(size: Int): Array<RendererProtocolEnvelope?> =
                    arrayOfNulls(size)
            }
    }
}
