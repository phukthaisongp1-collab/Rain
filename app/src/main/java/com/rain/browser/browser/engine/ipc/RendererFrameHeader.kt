package com.rain.browser.browser.engine.ipc

import android.os.Parcel
import android.os.Parcelable

/**
 * Host-validated metadata for a software-raster frame.
 *
 * Limits are supplied by the trusted host viewport/resource policy rather than
 * being inferred from renderer-controlled values.
 */
data class RendererFrameHeader(
    val documentGeneration: Long,
    val frameSequence: Long,
    val viewportRevision: Long,
    val width: Int,
    val height: Int,
    val strideBytes: Int,
    val pixelFormat: RendererPixelFormat,
    val byteCount: Long,
) : Parcelable {

    fun validate(
        expectedGeneration: Long,
        maxWidth: Int,
        maxHeight: Int,
        maxBytes: Long,
        expectedFrameSequence: Long? = null,
        expectedViewportRevision: Long? = null,
    ) {
        require(expectedGeneration >= 0L && documentGeneration == expectedGeneration) {
            "Frame belongs to a stale document generation."
        }
        require(frameSequence > 0L) { "Frame sequence must be positive." }
        require(viewportRevision >= 0L) { "Viewport revision cannot be negative." }
        if (expectedFrameSequence != null) {
            require(frameSequence == expectedFrameSequence) { "Frame sequence is stale or unexpected." }
        }
        if (expectedViewportRevision != null) {
            require(viewportRevision == expectedViewportRevision) { "Frame belongs to a stale viewport revision." }
        }
        require(maxWidth > 0 && maxHeight > 0 && maxBytes > 0L) {
            "Host frame limits must be positive."
        }
        require(width in 1..maxWidth && height in 1..maxHeight) {
            "Frame dimensions exceed the host viewport."
        }
        val minimumStride = Math.multiplyExact(width, pixelFormat.bytesPerPixel)
        require(strideBytes >= minimumStride) {
            "Frame stride is smaller than one pixel row."
        }
        val expectedBytes = Math.multiplyExact(strideBytes.toLong(), height.toLong())
        require(byteCount == expectedBytes && byteCount <= maxBytes) {
            "Frame byte count does not match its dimensions or host budget."
        }
    }

    private constructor(
        parcel: Parcel,
        objectEnd: Int,
    ) : this(
        documentGeneration = parcel.readLong(),
        frameSequence = parcel.readLong(),
        viewportRevision = parcel.readLong(),
        width = parcel.readInt(),
        height = parcel.readInt(),
        strideBytes = parcel.readInt(),
        pixelFormat = RendererPixelFormat.fromWireCode(parcel.readInt()),
        byteCount = parcel.readLong(),
    ) {
        require(parcel.dataPosition() <= objectEnd) {
            "Frame header fields exceed the declared Parcel size."
        }
    }

    override fun writeToParcel(destination: Parcel, flags: Int) {
        val sizePosition = destination.dataPosition()
        destination.writeInt(0)
        destination.writeLong(documentGeneration)
        destination.writeLong(frameSequence)
        destination.writeLong(viewportRevision)
        destination.writeInt(width)
        destination.writeInt(height)
        destination.writeInt(strideBytes)
        destination.writeInt(pixelFormat.wireCode)
        destination.writeLong(byteCount)
        val endPosition = destination.dataPosition()
        destination.setDataPosition(sizePosition)
        destination.writeInt(endPosition - sizePosition)
        destination.setDataPosition(endPosition)
    }

    override fun describeContents(): Int = 0

    companion object {
        private const val MIN_PARCEL_SIZE = 52
        private const val MAX_PARCEL_SIZE = 64
        private const val PARCEL_ALIGNMENT_BYTES = 4

        @JvmField
        val CREATOR: Parcelable.Creator<RendererFrameHeader> =
            object : Parcelable.Creator<RendererFrameHeader> {
                override fun createFromParcel(source: Parcel): RendererFrameHeader {
                    val startPosition = source.dataPosition()
                    return try {
                        val parcelableSize = source.readInt()
                        if (parcelableSize < MIN_PARCEL_SIZE ||
                            parcelableSize > MAX_PARCEL_SIZE ||
                            parcelableSize % PARCEL_ALIGNMENT_BYTES != 0
                        ) {
                            throw RendererProtocolViolation("Frame header Parcel size is outside the allowed range.")
                        }
                        val objectEnd = Math.addExact(startPosition, parcelableSize)
                        if (objectEnd > source.dataSize()) {
                            throw RendererProtocolViolation("Frame header Parcel is truncated.")
                        }
                        RendererFrameHeader(source, objectEnd).also {
                            if (source.dataPosition() > objectEnd) {
                                throw RendererProtocolViolation("Frame header fields exceed the declared Parcel size.")
                            }
                            source.setDataPosition(objectEnd)
                        }
                    } catch (failure: RendererProtocolViolation) {
                        throw failure
                    } catch (failure: RuntimeException) {
                        throw RendererProtocolViolation("Malformed frame header Parcel.")
                    }
                }

                override fun newArray(size: Int): Array<RendererFrameHeader?> =
                    arrayOfNulls(size)
            }
    }
}

enum class RendererPixelFormat(val wireCode: Int, val bytesPerPixel: Int) {
    RGBA_8888(1, 4),
    RGB_565(2, 2);

    companion object {
        fun fromWireCode(code: Int): RendererPixelFormat =
            entries.firstOrNull { it.wireCode == code }
                ?: throw RendererProtocolViolation("Unknown Renderer pixel format.")
    }
}
