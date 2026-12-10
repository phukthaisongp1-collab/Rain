package com.rain.browser.browser.engine.ipc

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RendererFrameHeaderTest {

    @Test
    fun acceptsFrameWithinHostViewportAndByteBudget() {
        header().validate(
            expectedGeneration = 4L,
            maxWidth = 100,
            maxHeight = 100,
            maxBytes = 40_000L,
        )
    }

    @Test
    fun rejectsStaleGenerationAndInvalidDimensions() {
        assertThrows(IllegalArgumentException::class.java) {
            header().validate(5L, 100, 100, 40_000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            header(width = 101).validate(4L, 100, 100, 40_000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            header(height = 0).validate(4L, 100, 100, 40_000L)
        }
    }

    @Test
    fun rejectsShortStrideAndIncorrectByteCount() {
        assertThrows(IllegalArgumentException::class.java) {
            header(stride = 399).validate(4L, 100, 100, 40_000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            header(bytes = 39_999L).validate(4L, 100, 100, 40_000L)
        }
    }

    @Test
    fun rejectsFrameAboveHostByteBudget() {
        assertThrows(IllegalArgumentException::class.java) {
            header().validate(4L, 100, 100, 39_999L)
        }
    }

    @Test
    fun rejectsArithmeticOverflowBeforeAllocation() {
        assertThrows(ArithmeticException::class.java) {
            RendererFrameHeader(
                documentGeneration = 4L,
                frameSequence = 7L,
                viewportRevision = 2L,
                width = Int.MAX_VALUE,
                height = Int.MAX_VALUE,
                strideBytes = Int.MAX_VALUE,
                pixelFormat = RendererPixelFormat.RGBA_8888,
                byteCount = Long.MAX_VALUE,
            ).validate(4L, Int.MAX_VALUE, Int.MAX_VALUE, Long.MAX_VALUE)
        }
    }

    @Test
    fun parcelRoundTripPreservesFrameHeader() {
        val expected = header()
        val parcel = Parcel.obtain()
        try {
            expected.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            assertEquals(expected, RendererFrameHeader.CREATOR.createFromParcel(parcel))
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun rejectsMisalignedParcelableSize() {
        val parcel = Parcel.obtain()
        try {
            parcel.writeInt(53)
            parcel.writeLong(4L)
            parcel.writeLong(7L)
            parcel.writeLong(2L)
            parcel.writeInt(100)
            parcel.writeInt(100)
            parcel.writeInt(400)
            parcel.writeInt(1)
            parcel.writeLong(40_000L)
            parcel.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererFrameHeader.CREATOR.createFromParcel(parcel)
            }
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun rejectsStaleFrameSequenceAndViewportRevision() {
        assertThrows(IllegalArgumentException::class.java) {
            header().validate(4L, 100, 100, 40_000L, expectedFrameSequence = 8L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            header().validate(4L, 100, 100, 40_000L, expectedViewportRevision = 3L)
        }
    }

    @Test
    fun rejectsUnknownPixelFormatAndMalformedParcel() {
        val unknown = Parcel.obtain()
        try {
            unknown.writeInt(52)
            unknown.writeLong(4L)
            unknown.writeLong(7L)
            unknown.writeLong(2L)
            unknown.writeInt(100)
            unknown.writeInt(100)
            unknown.writeInt(400)
            unknown.writeInt(999)
            unknown.writeLong(40_000L)
            unknown.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererFrameHeader.CREATOR.createFromParcel(unknown)
            }
        } finally {
            unknown.recycle()
        }

        val malformed = Parcel.obtain()
        try {
            malformed.writeInt(4)
            malformed.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererFrameHeader.CREATOR.createFromParcel(malformed)
            }
        } finally {
            malformed.recycle()
        }

        val truncated = Parcel.obtain()
        try {
            truncated.writeInt(52)
            truncated.writeLong(4L)
            truncated.setDataPosition(0)
            assertThrows(RendererProtocolViolation::class.java) {
                RendererFrameHeader.CREATOR.createFromParcel(truncated)
            }
        } finally {
            truncated.recycle()
        }
    }

    @Test
    fun parcelRoundTripPreservesFollowingAidlArgument() {
        val expected = header()
        val followingArgument = 0x5241494E
        val parcel = Parcel.obtain()
        try {
            expected.writeToParcel(parcel, 0)
            parcel.writeInt(followingArgument)
            parcel.setDataPosition(0)

            assertEquals(expected, RendererFrameHeader.CREATOR.createFromParcel(parcel))
            assertEquals(followingArgument, parcel.readInt())
        } finally {
            parcel.recycle()
        }
    }

    private fun header(
        width: Int = 100,
        height: Int = 100,
        stride: Int = 400,
        bytes: Long = 40_000L,
    ) = RendererFrameHeader(
        documentGeneration = 4L,
        frameSequence = 7L,
        viewportRevision = 2L,
        width = width,
        height = height,
        strideBytes = stride,
        pixelFormat = RendererPixelFormat.RGBA_8888,
        byteCount = bytes,
    )
}
