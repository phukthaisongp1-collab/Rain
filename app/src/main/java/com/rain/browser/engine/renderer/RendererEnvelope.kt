package com.rain.browser.engine.renderer

import android.os.BadParcelableException
import android.os.Parcel
import android.os.Parcelable
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Bounded control-plane envelope exchanged between Browser Host and the isolated Renderer.
 * Large frame/resource data is intentionally excluded from this B3 control protocol.
 */
data class RendererEnvelope(
    val protocolMajor: Int,
    val protocolMinor: Int,
    val messageType: Int,
    val sessionId: String,
    val rendererGeneration: Long,
    val correlationId: String,
    val sequence: Long,
    val payload: ByteArray
) : Parcelable {

    private constructor(parcel: Parcel) : this(
        protocolMajor = parcel.readInt(),
        protocolMinor = parcel.readInt(),
        messageType = parcel.readInt(),
        sessionId = readBoundedIdentifier(parcel),
        rendererGeneration = parcel.readLong(),
        correlationId = readBoundedIdentifier(parcel),
        sequence = parcel.readLong(),
        payload = readBoundedPayload(parcel)
    )

    override fun writeToParcel(destination: Parcel, flags: Int) {
        destination.writeInt(protocolMajor)
        destination.writeInt(protocolMinor)
        destination.writeInt(messageType)
        writeBoundedIdentifier(destination, sessionId)
        destination.writeLong(rendererGeneration)
        writeBoundedIdentifier(destination, correlationId)
        destination.writeLong(sequence)
        if (payload.size > RendererProtocol.MAX_PAYLOAD_BYTES) {
            throw BadParcelableException("Renderer payload length exceeds protocol limit")
        }
        destination.writeInt(payload.size)
        destination.writeByteArray(payload)
    }

    override fun describeContents(): Int = 0

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RendererEnvelope) return false
        return protocolMajor == other.protocolMajor &&
            protocolMinor == other.protocolMinor &&
            messageType == other.messageType &&
            sessionId == other.sessionId &&
            rendererGeneration == other.rendererGeneration &&
            correlationId == other.correlationId &&
            sequence == other.sequence &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = protocolMajor
        result = 31 * result + protocolMinor
        result = 31 * result + messageType
        result = 31 * result + sessionId.hashCode()
        result = 31 * result + rendererGeneration.hashCode()
        result = 31 * result + correlationId.hashCode()
        result = 31 * result + sequence.hashCode()
        result = 31 * result + payload.contentHashCode()
        return result
    }

    companion object CREATOR : Parcelable.Creator<RendererEnvelope> {
        override fun createFromParcel(parcel: Parcel): RendererEnvelope = RendererEnvelope(parcel)
        override fun newArray(size: Int): Array<RendererEnvelope?> = arrayOfNulls(size)

        private const val MAX_IDENTIFIER_UTF8_BYTES =
            RendererProtocol.MAX_IDENTIFIER_LENGTH * 4

        private fun writeBoundedIdentifier(parcel: Parcel, value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            if (value.isBlank() ||
                value.length > RendererProtocol.MAX_IDENTIFIER_LENGTH ||
                bytes.isEmpty() ||
                bytes.size > MAX_IDENTIFIER_UTF8_BYTES
            ) {
                throw BadParcelableException("Renderer identifier length exceeds protocol limit")
            }
            parcel.writeInt(bytes.size)
            parcel.writeByteArray(bytes)
        }

        private fun readBoundedIdentifier(parcel: Parcel): String {
            val declaredLength = parcel.readInt()
            if (declaredLength !in 1..MAX_IDENTIFIER_UTF8_BYTES) {
                throw BadParcelableException("Renderer identifier length exceeds protocol limit")
            }
            val bytes = ByteArray(declaredLength)
            try {
                parcel.readByteArray(bytes)
            } catch (error: RuntimeException) {
                throw BadParcelableException("Malformed Renderer identifier").apply {
                    initCause(error)
                }
            }
            return try {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
                    .also { value ->
                        if (value.isBlank() ||
                            value.length > RendererProtocol.MAX_IDENTIFIER_LENGTH
                        ) {
                            throw BadParcelableException(
                                "Renderer identifier exceeds protocol limit"
                            )
                        }
                    }
            } catch (error: CharacterCodingException) {
                throw BadParcelableException("Malformed Renderer identifier encoding").apply {
                    initCause(error)
                }
            }
        }

        private fun readBoundedPayload(parcel: Parcel): ByteArray {
            val declaredLength = parcel.readInt()
            if (declaredLength !in 0..RendererProtocol.MAX_PAYLOAD_BYTES) {
                throw BadParcelableException("Renderer payload length exceeds protocol limit")
            }
            return ByteArray(declaredLength).also(parcel::readByteArray)
        }
    }
}
