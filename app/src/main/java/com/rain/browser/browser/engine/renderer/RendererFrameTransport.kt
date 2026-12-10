package com.rain.browser.browser.engine.renderer

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.RendererFrameHeader
import com.rain.browser.browser.engine.ipc.RendererPixelFormat
import com.rain.browser.browser.engine.layout.LayoutViewport
import java.io.EOFException
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Transfers software-rendered pixels through a bounded PFD pipe.
 * Pixel bytes are explicitly encoded as RGBA_8888, independent of native int byte order.
 */
class RendererFrameTransfer internal constructor(
    val completion: CompletableFuture<Unit>,
    private val writerDescriptor: ParcelFileDescriptor?,
) {
    private val cancelled = AtomicBoolean(false)

    fun cancel() {
        if (cancelled.compareAndSet(false, true)) {
            runCatching { writerDescriptor?.close() }
            completion.cancel(true)
        }
    }
}

object RendererFrameTransport {

    fun dispatchFrame(
        bitmap: Bitmap,
        documentGeneration: Long,
        frameSequence: Long,
        viewportRevision: Long,
        callback: IRendererFrameCallback,
        writerExecutor: Executor,
    ): RendererFrameTransfer {
        require(!bitmap.isRecycled) { "Cannot transfer a recycled frame bitmap." }
        require(bitmap.config == Bitmap.Config.ARGB_8888) {
            "Only software ARGB_8888 frames can be transferred."
        }
        require(documentGeneration >= 0L) { "Document generation cannot be negative." }

        val width = bitmap.width
        val height = bitmap.height
        val stride = Math.multiplyExact(width, 4)
        val byteCount = Math.multiplyExact(stride.toLong(), height.toLong())
        val header = RendererFrameHeader(
            documentGeneration = documentGeneration,
            frameSequence = frameSequence,
            viewportRevision = viewportRevision,
            width = width,
            height = height,
            strideBytes = stride,
            pixelFormat = RendererPixelFormat.RGBA_8888,
            byteCount = byteCount,
        )
        header.validate(
            expectedGeneration = documentGeneration,
            maxWidth = LayoutViewport.MAX_DIMENSION_PX,
            maxHeight = LayoutViewport.MAX_DIMENSION_PX,
            maxBytes = LayoutViewport.MAX_FRAME_BYTES,
            expectedFrameSequence = frameSequence,
            expectedViewportRevision = viewportRevision,
        )

        val pipe = ParcelFileDescriptor.createPipe()
        val result = CompletableFuture<Unit>()
        val isLocalCallback = callback.asBinder().queryLocalInterface(
            "com.rain.browser.browser.engine.ipc.IRendererFrameCallback"
        ) != null
        try {
            // Local Stub calls transfer the original descriptor by reference.
            // Remote Binder calls parcel the descriptor, so the sender closes its copy
            // after the one-way transaction has accepted the handoff.
            callback.onFrameReady(header, pipe[0])
            if (!isLocalCallback) {
                pipe[0].close()
            }
        } catch (failure: Exception) {
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            result.completeExceptionally(failure)
            return RendererFrameTransfer(result, null)
        }

        try {
            writerExecutor.execute {
                try {
                    ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                        val pixels = IntArray(width)
                        val row = ByteArray(stride)
                        for (y in 0 until height) {
                            bitmap.getPixels(pixels, 0, width, 0, y, width, 1)
                            var offset = 0
                            for (pixel in pixels) {
                                row[offset++] = ((pixel ushr 16) and 0xFF).toByte()
                                row[offset++] = ((pixel ushr 8) and 0xFF).toByte()
                                row[offset++] = (pixel and 0xFF).toByte()
                                row[offset++] = ((pixel ushr 24) and 0xFF).toByte()
                            }
                            output.write(row)
                        }
                    }
                    result.complete(Unit)
                } catch (failure: Exception) {
                    runCatching { pipe[1].close() }
                    result.completeExceptionally(failure)
                }
            }
        } catch (failure: Exception) {
            runCatching { pipe[1].close() }
            result.completeExceptionally(failure)
            return RendererFrameTransfer(result, null)
        }
        return RendererFrameTransfer(result, pipe[1])
    }

    fun readFrame(
        header: RendererFrameHeader,
        pixelStream: ParcelFileDescriptor,
        expectedGeneration: Long,
        maxWidth: Int,
        maxHeight: Int,
        maxBytes: Long = LayoutViewport.MAX_FRAME_BYTES,
        expectedFrameSequence: Long? = null,
        expectedViewportRevision: Long? = null,
    ): Bitmap {
        try {
            header.validate(
                expectedGeneration,
                maxWidth,
                maxHeight,
                maxBytes,
                expectedFrameSequence,
                expectedViewportRevision,
            )
            require(header.pixelFormat == RendererPixelFormat.RGBA_8888) {
                "Unsupported pixel format for the RGBA frame receiver."
            }
            require(header.strideBytes == Math.multiplyExact(header.width, 4)) {
                "RGBA frame stride must be tightly packed."
            }

            val bitmap = Bitmap.createBitmap(header.width, header.height, Bitmap.Config.ARGB_8888)
            try {
                ParcelFileDescriptor.AutoCloseInputStream(pixelStream).use { input ->
                    val row = ByteArray(header.strideBytes)
                    val pixels = IntArray(header.width)
                    for (y in 0 until header.height) {
                        readFully(input, row)
                        var offset = 0
                        for (x in pixels.indices) {
                            val red = row[offset++].toInt() and 0xFF
                            val green = row[offset++].toInt() and 0xFF
                            val blue = row[offset++].toInt() and 0xFF
                            val alpha = row[offset++].toInt() and 0xFF
                            pixels[x] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
                        }
                        bitmap.setPixels(pixels, 0, header.width, 0, y, header.width, 1)
                    }
                    if (input.read() != -1) {
                        throw IOException("Renderer frame stream contains trailing bytes.")
                    }
                }
                return bitmap
            } catch (failure: Exception) {
                bitmap.recycle()
                throw failure
            }
        } catch (failure: Exception) {
            runCatching { pixelStream.close() }
            throw failure
        }
    }

    private fun readFully(input: java.io.InputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size) {
            val count = input.read(buffer, offset, buffer.size - offset)
            if (count < 0) throw EOFException("Renderer frame stream ended before the declared byte count.")
            if (count == 0) continue
            offset += count
        }
    }
}
