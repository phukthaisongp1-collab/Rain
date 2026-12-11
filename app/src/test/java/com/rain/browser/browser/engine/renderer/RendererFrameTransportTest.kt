package com.rain.browser.browser.engine.renderer

import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.RendererFrameHeader
import com.rain.browser.browser.engine.ipc.RendererPixelFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.EOFException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
class RendererFrameTransportTest {

    @Test
    fun transfersRgbaPixelsAndPreservesGenerationAndDimensions() {
        val source = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        source.setPixels(
            intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE),
            0, 2, 0, 0, 2, 2,
        )
        val receivedHeader = AtomicReference<RendererFrameHeader>()
        val receivedPipe = AtomicReference<ParcelFileDescriptor>()
        val callback = object : IRendererFrameCallback.Stub() {
            override fun onFrameReady(header: RendererFrameHeader, pixelStream: ParcelFileDescriptor) {
                receivedHeader.set(header)
                receivedPipe.set(pixelStream)
            }
        }
        val executor = Executors.newSingleThreadExecutor()
        try {
            val transfer = RendererFrameTransport.dispatchFrame(source, 7L, 1L, 3L, callback, executor)
            val header = checkNotNull(receivedHeader.get())
            assertEquals(7L, header.documentGeneration)
            assertEquals(1L, header.frameSequence)
            assertEquals(3L, header.viewportRevision)
            assertEquals(2, header.width)
            assertEquals(2, header.height)
            assertEquals(RendererPixelFormat.RGBA_8888, header.pixelFormat)

            // The fixture is smaller than the pipe capacity, so wait for the writer
            // to finish before reading and surface any writer-side failure directly.
            transfer.completion.get(5, TimeUnit.SECONDS)

            val received = RendererFrameTransport.readFrame(
                header = header,
                pixelStream = checkNotNull(receivedPipe.get()),
                expectedGeneration = 7L,
                maxWidth = 2,
                maxHeight = 2,
                expectedFrameSequence = 1L,
                expectedViewportRevision = 3L,
            )
            try {
                assertEquals(Color.RED, received.getPixel(0, 0))
                assertEquals(Color.GREEN, received.getPixel(1, 0))
                assertEquals(Color.BLUE, received.getPixel(0, 1))
                assertEquals(Color.WHITE, received.getPixel(1, 1))
            } finally {
                received.recycle()
            }
        } finally {
            source.recycle()
            executor.shutdownNow()
            receivedPipe.get()?.let { runCatching { it.close() } }
        }
    }

    @Test
    fun cancellingFrameTransferClosesThePipeAndCancelsWriterCompletion() {
        val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val receivedPipe = AtomicReference<ParcelFileDescriptor>()
        val callback = object : IRendererFrameCallback.Stub() {
            override fun onFrameReady(header: RendererFrameHeader, pixelStream: ParcelFileDescriptor) {
                receivedPipe.set(pixelStream)
            }
        }
        try {
            val transfer = RendererFrameTransport.dispatchFrame(
                bitmap = source,
                documentGeneration = 1L,
                frameSequence = 1L,
                viewportRevision = 1L,
                callback = callback,
                writerExecutor = java.util.concurrent.Executor { },
            )
            transfer.cancel()

            assertTrue(transfer.completion.isCancelled)
            val readEnd = checkNotNull(receivedPipe.get())
            ParcelFileDescriptor.AutoCloseInputStream(readEnd).use { input ->
                assertEquals(-1, input.read())
            }
        } finally {
            source.recycle()
            receivedPipe.get()?.let { runCatching { it.close() } }
        }
    }

    @Test
    fun rejectsStaleGenerationBeforeReadingFrameBytes() {
        val pipe = ParcelFileDescriptor.createPipe()
        pipe[1].close()
        val header = RendererFrameHeader(
            documentGeneration = 3L,
            frameSequence = 1L,
            viewportRevision = 1L,
            width = 1,
            height = 1,
            strideBytes = 4,
            pixelFormat = RendererPixelFormat.RGBA_8888,
            byteCount = 4L,
        )
        assertThrows(IllegalArgumentException::class.java) {
            RendererFrameTransport.readFrame(
                header, pipe[0], expectedGeneration = 4L,
                maxWidth = 1, maxHeight = 1,
            )
        }
    }

    @Test
    fun rejectsTruncatedFrameStream() {
        val pipe = ParcelFileDescriptor.createPipe()
        ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { it.write(byteArrayOf(1, 2, 3, 4)) }
        val header = RendererFrameHeader(
            documentGeneration = 1L,
            frameSequence = 1L,
            viewportRevision = 1L,
            width = 2,
            height = 1,
            strideBytes = 8,
            pixelFormat = RendererPixelFormat.RGBA_8888,
            byteCount = 8L,
        )
        assertThrows(EOFException::class.java) {
            RendererFrameTransport.readFrame(
                header, pipe[0], expectedGeneration = 1L,
                maxWidth = 2, maxHeight = 1,
            )
        }
    }
}
