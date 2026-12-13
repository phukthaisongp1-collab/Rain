package com.rain.browser.engine.renderer

import android.os.Parcel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RasterFramePfdTransportInstrumentationTest {
    @Test
    fun rasterFrameBytesSurvivePfdParcelTransferWithIndependentOwnership() {
        val frame = CpuSoftwareRasterizer().rasterize(
            width = 2,
            height = 2,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(10, 20, 30))
                .fillRect(RasterRect(0, 1, 2, 2), RgbaColor(40, 50, 60, 128))
                .build()
        )
        val expected = frame.copyPixels()
        val transport = RasterFramePfdTransport()
        val transfer = transport.createTransfer(frame, sequence = 7L, rendererGeneration = 3L)
        val parcel = Parcel.obtain()
        var received: RendererFrameEnvelope? = null

        try {
            assertNull(transfer.envelope.validate())
            transfer.envelope.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            received = RendererFrameEnvelope.CREATOR.createFromParcel(parcel)

            transfer.envelope.close()
            assertNull(received.validate())
            assertTrue(transfer.awaitWrite(5, TimeUnit.SECONDS))

            val actual = received.openInputStream().use { input ->
                ByteArrayOutputStream().use { output ->
                    input.copyTo(output)
                    output.toByteArray()
                }
            }
            assertArrayEquals(expected, actual)
            assertEquals(16L, received.byteLength)
            assertEquals(8, received.strideBytes)
            assertEquals(7L, received.sequence)
            assertEquals(3L, received.rendererGeneration)
        } finally {
            received?.close()
            transfer.close()
            transport.close()
            parcel.recycle()
        }
        assertEquals(RendererFrameError.DESCRIPTOR_CLOSED, transfer.envelope.validate())
    }

    @Test
    fun closingTransportClosesOutstandingFrameDescriptorsAndWriter() {
        val frame = CpuSoftwareRasterizer().rasterize(
            width = 1024,
            height = 1024,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 1024, 1024), RgbaColor(1, 2, 3))
                .build()
        )
        val released = AtomicBoolean(false)
        val transport = RasterFramePfdTransport()
        val transfer = transport.createTransfer(
            frame = frame,
            sequence = 1L,
            rendererGeneration = 1L,
            onWriterFinishing = { released.set(true) }
        )

        transport.close()

        assertTrue("Render slot must be released when transport is cancelled", released.get())
        assertEquals(RendererFrameError.DESCRIPTOR_CLOSED, transfer.envelope.validate())
        assertThrows(IOException::class.java) {
            transfer.awaitWrite(5, TimeUnit.SECONDS)
        }
        transfer.close()
    }

    @Test
    fun transportRejectsInvalidFrameSequenceAndGeneration() {
        val frame = CpuSoftwareRasterizer().rasterize(
            width = 1,
            height = 1,
            displayList = DisplayList.Builder().build()
        )
        val transport = RasterFramePfdTransport()
        try {
            assertThrows(IllegalArgumentException::class.java) {
                transport.createTransfer(frame, sequence = 0L, rendererGeneration = 1L)
            }
            assertThrows(IllegalArgumentException::class.java) {
                transport.createTransfer(frame, sequence = 1L, rendererGeneration = 0L)
            }
        } finally {
            transport.close()
        }
    }

    @Test
    fun writerReleasesRenderSlotBeforeReceiverObservesEof() {
        val frame = CpuSoftwareRasterizer().rasterize(
            width = 2,
            height = 1,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(7, 11, 13))
                .build()
        )
        val released = AtomicBoolean(false)
        val transport = RasterFramePfdTransport()
        val transfer = transport.createTransfer(
            frame = frame,
            sequence = 1L,
            rendererGeneration = 1L,
            onWriterFinishing = { released.set(true) }
        )

        try {
            val actual = transfer.envelope.openInputStream().use { input ->
                ByteArrayOutputStream().use { output ->
                    input.copyTo(output)
                    output.toByteArray()
                }
            }

            assertArrayEquals(frame.copyPixels(), actual)
            assertTrue("Render slot must be released before pipe EOF", released.get())
            assertTrue(transfer.awaitWrite(5, TimeUnit.SECONDS))
        } finally {
            transfer.close()
            transport.close()
        }
    }

    @Test
    fun concurrentTransferLimitIsEnforced() {
        val frame = CpuSoftwareRasterizer().rasterize(
            width = 1,
            height = 1,
            displayList = DisplayList.Builder().build()
        )
        val transport = RasterFramePfdTransport(maximumConcurrentTransfers = 1)
        val first = transport.createTransfer(frame, sequence = 1L, rendererGeneration = 1L)
        try {
            assertThrows(IllegalStateException::class.java) {
                transport.createTransfer(frame, sequence = 2L, rendererGeneration = 1L)
            }
        } finally {
            first.close()
            transport.close()
        }
    }
}
