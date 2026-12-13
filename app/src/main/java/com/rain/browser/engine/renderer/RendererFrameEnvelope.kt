package com.rain.browser.engine.renderer

import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.os.Parcelable
import java.io.Closeable
import java.io.InputStream

/**
 * Bounded metadata for a frame carried out-of-band through a PFD.
 * Pixel bytes are read through an independently owned stream; the control Messenger stays small.
 */
class RendererFrameEnvelope(
    val byteLength: Long,
    val width: Int,
    val height: Int,
    val strideBytes: Int,
    val pixelFormat: Int,
    val sequence: Long,
    val rendererGeneration: Long,
    private val descriptorLease: RendererDescriptorLease
) : Parcelable, Closeable {

    private constructor(parcel: Parcel) : this(
        byteLength = parcel.readLong(),
        width = parcel.readInt(),
        height = parcel.readInt(),
        strideBytes = parcel.readInt(),
        pixelFormat = parcel.readInt(),
        sequence = parcel.readLong(),
        rendererGeneration = parcel.readLong(),
        descriptorLease = RendererDescriptorLease(
            requireNotNull(
                parcel.readParcelable(
                    ParcelFileDescriptor::class.java.classLoader,
                    ParcelFileDescriptor::class.java
                )
            )
        )
    )

    fun validate(): RendererFrameError? {
        if (width !in 1..MAX_FRAME_DIMENSION || height !in 1..MAX_FRAME_DIMENSION) {
            return RendererFrameError.INVALID_DIMENSIONS
        }
        if (pixelFormat != PIXEL_FORMAT_RGBA_8888) {
            return RendererFrameError.UNSUPPORTED_PIXEL_FORMAT
        }
        val minimumStride = width.toLong() * BYTES_PER_PIXEL
        if (strideBytes.toLong() < minimumStride) {
            return RendererFrameError.INVALID_STRIDE
        }
        val expectedLength = strideBytes.toLong() * height.toLong()
        if (expectedLength <= 0L ||
            expectedLength > MAX_FRAME_BYTES ||
            byteLength != expectedLength
        ) return RendererFrameError.INVALID_LENGTH
        if (sequence <= 0L) return RendererFrameError.INVALID_SEQUENCE
        if (rendererGeneration <= 0L) return RendererFrameError.INVALID_GENERATION
        if (descriptorLease.isClosed) return RendererFrameError.DESCRIPTOR_CLOSED
        return null
    }

    /** Opens a read stream with independent close ownership. The caller must close the stream. */
    fun openInputStream(): InputStream {
        check(validate() == null) { "Cannot read an invalid or closed frame envelope" }
        return descriptorLease.openInputStream()
    }

    fun duplicateForTransfer(): RendererFrameEnvelope =
        RendererFrameEnvelope(
            byteLength = byteLength,
            width = width,
            height = height,
            strideBytes = strideBytes,
            pixelFormat = pixelFormat,
            sequence = sequence,
            rendererGeneration = rendererGeneration,
            descriptorLease = descriptorLease.duplicateForTransfer()
        )

    override fun writeToParcel(destination: Parcel, flags: Int) {
        destination.writeLong(byteLength)
        destination.writeInt(width)
        destination.writeInt(height)
        destination.writeInt(strideBytes)
        destination.writeInt(pixelFormat)
        destination.writeLong(sequence)
        destination.writeLong(rendererGeneration)
        descriptorLease.writeToParcel(destination, flags)
    }

    override fun describeContents(): Int = Parcelable.CONTENTS_FILE_DESCRIPTOR

    override fun close() = descriptorLease.close()

    companion object CREATOR : Parcelable.Creator<RendererFrameEnvelope> {
        const val PIXEL_FORMAT_RGBA_8888 = 1
        const val MAX_FRAME_DIMENSION = 4096
        const val MAX_FRAME_BYTES = 32L * 1024L * 1024L
        private const val BYTES_PER_PIXEL = 4L

        override fun createFromParcel(parcel: Parcel): RendererFrameEnvelope =
            RendererFrameEnvelope(parcel)

        override fun newArray(size: Int): Array<RendererFrameEnvelope?> = arrayOfNulls(size)
    }
}

enum class RendererFrameError {
    INVALID_DIMENSIONS,
    UNSUPPORTED_PIXEL_FORMAT,
    INVALID_STRIDE,
    INVALID_LENGTH,
    INVALID_SEQUENCE,
    INVALID_GENERATION,
    DESCRIPTOR_CLOSED
}
