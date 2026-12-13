package com.rain.browser.engine.renderer

import android.os.BadParcelableException
import android.os.Parcel
import android.os.Parcelable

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
        sessionId = parcel.readString().orEmpty(),
        rendererGeneration = parcel.readLong(),
        correlationId = parcel.readString().orEmpty(),
        sequence = parcel.readLong(),
        payload = readBoundedPayload(parcel)
    )

    override fun writeToParcel(destination: Parcel, flags: Int) {
        destination.writeInt(protocolMajor)
        destination.writeInt(protocolMinor)
        destination.writeInt(messageType)
        destination.writeString(sessionId)
        destination.writeLong(rendererGeneration)
        destination.writeString(correlationId)
        destination.writeLong(sequence)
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

        private fun readBoundedPayload(parcel: Parcel): ByteArray {
            val declaredLength = parcel.readInt()
            if (declaredLength !in 0..RendererProtocol.MAX_PAYLOAD_BYTES) {
                throw BadParcelableException("Renderer payload length exceeds protocol limit")
            }
            return ByteArray(declaredLength).also(parcel::readByteArray)
        }
    }
}
