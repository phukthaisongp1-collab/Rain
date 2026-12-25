package com.rain.browser.engine.renderer

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import com.rain.browser.BuildConfig
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.RasterFrame
import java.io.Closeable
import java.io.IOException
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Transfers immutable SINGTO CPU frames through a bounded Android PFD pipe.
 *
 * The returned envelope owns the read end. A dedicated writer thread owns the write end.
 * Callers must close each FrameTransfer after the receiving process has consumed the frame.
 */
class RasterFramePfdTransport(
    private val maximumConcurrentTransfers: Int = DEFAULT_MAX_CONCURRENT_TRANSFERS
) : Closeable {
    private val lock = Any()
    private val activeTransfers = Collections.newSetFromMap(
        java.util.IdentityHashMap<FrameTransfer, Boolean>()
    )
    private var closed = false

    init {
        require(maximumConcurrentTransfers in 1..MAX_ALLOWED_CONCURRENT_TRANSFERS)
    }

    @Throws(IOException::class)
    fun createTransfer(
        frame: RasterFrame,
        sequence: Long,
        rendererGeneration: Long,
        requestId: String = "unknown",
        onWriterFinishing: () -> Unit = {}
    ): FrameTransfer {
        require(sequence > 0L) { "sequence must be positive" }
        require(rendererGeneration > 0L) { "rendererGeneration must be positive" }
        require(frame.pixelFormat == CpuSoftwareRasterizer.PIXEL_FORMAT_RGBA_8888_PREMULTIPLIED_SRGB) {
            "Unsupported SINGTO pixel format"
        }
        require(frame.width in 1..RendererFrameEnvelope.MAX_FRAME_DIMENSION)
        require(frame.height in 1..RendererFrameEnvelope.MAX_FRAME_DIMENSION)
        require(frame.strideBytes == frame.width * CpuSoftwareRasterizer.BYTES_PER_PIXEL)
        require(frame.byteLength in 1L..RendererFrameEnvelope.MAX_FRAME_BYTES)

        synchronized(lock) {
            check(!closed) { "PFD transport is closed" }
            check(activeTransfers.size < maximumConcurrentTransfers) {
                "Maximum concurrent frame transfers reached"
            }
        }

        val pipe = ParcelFileDescriptor.createPipe()
        val envelope = try {
            RendererFrameEnvelope(
                byteLength = frame.byteLength,
                width = frame.width,
                height = frame.height,
                strideBytes = frame.strideBytes,
                pixelFormat = RendererFrameEnvelope.PIXEL_FORMAT_RGBA_8888,
                sequence = sequence,
                rendererGeneration = rendererGeneration,
                descriptorLease = RendererDescriptorLease(pipe[0])
            )
        } catch (error: Throwable) {
            pipe[0].close()
            pipe[1].close()
            throw error
        }

        val transfer = FrameTransfer(
            envelope = envelope,
            writeDescriptor = pipe[1],
            frame = frame,
            requestId = requestId,
            onWriterFinishing = onWriterFinishing
        ) { completed ->
            synchronized(lock) {
                activeTransfers.remove(completed)
            }
        }

        synchronized(lock) {
            if (closed) {
                transfer.close()
                throw IllegalStateException("PFD transport closed while creating a transfer")
            }
            if (activeTransfers.size >= maximumConcurrentTransfers) {
                transfer.close()
                throw IllegalStateException("Maximum concurrent frame transfers reached")
            }
            activeTransfers += transfer
            try {
                transfer.start()
            } catch (error: Throwable) {
                activeTransfers.remove(transfer)
                transfer.close()
                throw error
            }
        }
        return transfer
    }

    override fun close() {
        val transfers = synchronized(lock) {
            if (closed) return
            closed = true
            activeTransfers.toList().also { activeTransfers.clear() }
        }
        transfers.forEach { transfer ->
            try {
                transfer.close()
            } catch (_: IOException) {
                // Continue closing the remaining transfers even if one descriptor close fails.
            }
        }
    }

    companion object {
        // Conservative provisional cap; revisit only after device memory/throughput measurements.
        const val DEFAULT_MAX_CONCURRENT_TRANSFERS = 1
        const val MAX_ALLOWED_CONCURRENT_TRANSFERS = 1
    }
}

/** Owns one PFD frame transfer and its writer thread. */
class FrameTransfer internal constructor(
    val envelope: RendererFrameEnvelope,
    private val writeDescriptor: ParcelFileDescriptor,
    private val frame: RasterFrame,
    private val requestId: String,
    private val onWriterFinishing: () -> Unit,
    private val onClosed: (FrameTransfer) -> Unit
) : Closeable {
    private val closed = AtomicBoolean(false)
    private val finished = CountDownLatch(1)
    private val failure = AtomicReference<IOException?>(null)

    private fun diag(message: String) {
        if (BuildConfig.RAIN_IPC_DIAGNOSTICS) Log.d(DIAGNOSTIC_TAG, message)
    }

    private val writer = Thread({
        val writerStartedAt = SystemClock.elapsedRealtimeNanos()
        var writeCompletedAt = writerStartedAt
        var closeStartedAt = writerStartedAt
        diag("writer_start requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} bytes=${frame.byteLength}")
        var output: ParcelFileDescriptor.AutoCloseOutputStream? = null
        try {
            val writerOutput = ParcelFileDescriptor.AutoCloseOutputStream(writeDescriptor)
            output = writerOutput
            frame.writePixelsTo(writerOutput)
            writerOutput.flush()
            writeCompletedAt = SystemClock.elapsedRealtimeNanos()
            diag("writer_write_complete requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} elapsed_ns=${writeCompletedAt - writerStartedAt} bytes=${frame.byteLength}")
        } catch (error: Exception) {
            writeCompletedAt = SystemClock.elapsedRealtimeNanos()
            val ioError = error as? IOException ?: IOException("Frame writer failed", error)
            failure.compareAndSet(null, ioError)
            diag("writer_error requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} error=${error.javaClass.simpleName}:${error.message}")
        } finally {
            try {
                // Release renderer admission before closing the pipe, so EOF means the next
                // render request can already be accepted.
                onWriterFinishing()
            } catch (error: Exception) {
                diag("writer_release_callback_error requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} error=${error.javaClass.simpleName}")
            } finally {
                closeStartedAt = SystemClock.elapsedRealtimeNanos()
                try {
                    if (output != null) {
                        output.close()
                    } else {
                        writeDescriptor.close()
                    }
                } catch (error: Exception) {
                    val ioError = error as? IOException ?: IOException("Frame writer close failed", error)
                    failure.compareAndSet(null, ioError)
                    diag("writer_close_error requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} error=${error.javaClass.simpleName}:${error.message}")
                }
                val writerFinishedAt = SystemClock.elapsedRealtimeNanos()
                diag("writer_close_complete requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} elapsed_ns=${writerFinishedAt - closeStartedAt}")
                diag("writer_pipe_closed requestId=$requestId sequence=${envelope.sequence} generation=${envelope.rendererGeneration} total_ns=${writerFinishedAt - writerStartedAt} write_ns=${writeCompletedAt - writerStartedAt} bytes=${frame.byteLength}")
                finished.countDown()
            }
        }
    }, "singto-frame-pfd-writer").apply {
        isDaemon = true
    }

    internal fun start() {
        writer.start()
    }

    /** Waits for the pipe writer to close its end; throws if the write failed. */
    @Throws(IOException::class, InterruptedException::class)
    fun awaitWrite(timeout: Long, unit: TimeUnit): Boolean {
        require(timeout >= 0L)
        val completed = finished.await(timeout, unit)
        if (completed) failure.get()?.let { throw it }
        return completed
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        try {
            envelope.close()
        } finally {
            try {
                writeDescriptor.close()
            } catch (_: IOException) {
                // The writer may already have closed its descriptor.
            }
            writer.interrupt()
            if (writer.isAlive && Thread.currentThread() !== writer) {
                try {
                    writer.join(CLOSE_JOIN_TIMEOUT_MS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            }
            onClosed(this)
        }
    }

    companion object {
        private const val CLOSE_JOIN_TIMEOUT_MS = 2_000L
        private const val DIAGNOSTIC_TAG = "RainIpcDiag"
    }
}