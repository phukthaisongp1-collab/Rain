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
    ) {
        require(expectedGeneration >= 0L && documentGeneration == expectedGeneration) {
            "Frame belongs to a stale document generation."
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

    private constructor(parcel: Parcel) : this(
        documentGeneration = parcel.readLong(),
        width = parcel.readInt(),
        height = parcel.readInt(),
        strideBytes = parcel.readInt(),
        pixelFormat = RendererPixelFormat.fromWireCode(parcel.readInt()),
        byteCount = parcel.readLong(),
    )

    override fun writeToParcel(destination: Parcel, flags: Int) {
        destination.writeLong(documentGeneration)
        destination.writeInt(width)
        destination.writeInt(height)
        destination.writeInt(strideBytes)
        destination.writeInt(pixelFormat.wireCode)
        destination.writeLong(byteCount)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<RendererFrameHeader> =
            object : Parcelable.Creator<RendererFrameHeader> {
                override fun createFromParcel(source: Parcel): RendererFrameHeader {
                    if (source.dataAvail() > 64) {
                        throw RendererProtocolViolation("Frame header exceeds its fixed Parcel limit.")
                    }
                    return try {
                        RendererFrameHeader(source).also {
                            if (source.dataAvail() != 0) {
                                throw RendererProtocolViolation("Frame header contains trailing data.")
                            }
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
