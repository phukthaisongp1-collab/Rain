package com.rain.browser.browser.engine.renderer

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.RendererFrameHeader
import com.rain.browser.browser.engine.layout.LayoutViewport
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Validates and presents pixel frames received from one isolated Renderer session.
 *
 * The callback performs no blocking pixel reads on a Binder thread. At most one frame
 * is decoded at a time; additional frames are rejected and their descriptors are closed.
 */
class RendererFramePresenter(
    initialGeneration: Long,
    initialViewportRevision: Long,
    initialWidthPx: Int,
    initialHeightPx: Int,
) : AutoCloseable {
    private val lock = Any()
    private var expectedGeneration = initialGeneration
    private var expectedViewportRevision = initialViewportRevision
    private var expectedWidthPx = initialWidthPx
    private var expectedHeightPx = initialHeightPx
    private var lastFrameSequence = 0L
    private var processingFrame = false
    private var closed = false
    private var activeReadTimeout: ScheduledFuture<*>? = null

    private val activeDescriptor = AtomicReference<ParcelFileDescriptor?>()
    private val readTimeoutExecutor = ScheduledThreadPoolExecutor(1) { runnable ->
        Thread(runnable, "RainHostFrameDeadline").apply { isDaemon = true }
    }.apply { removeOnCancelPolicy = true }
    private val frameExecutor = ThreadPoolExecutor(
        1,
        1,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(1),
        ThreadFactory { runnable ->
            Thread(runnable, "RainHostFrameReceiver").apply { isDaemon = true }
        },
        ThreadPoolExecutor.AbortPolicy(),
    )

    private val mutableFrame = MutableStateFlow<Bitmap?>(null)
    val frame: StateFlow<Bitmap?> = mutableFrame.asStateFlow()

    private val mutableFrameError = MutableStateFlow<String?>(null)
    val frameError: StateFlow<String?> = mutableFrameError.asStateFlow()

    init {
        require(initialGeneration >= 0L)
        require(initialViewportRevision > 0L)
        require(initialWidthPx in 1..LayoutViewport.MAX_DIMENSION_PX)
        require(initialHeightPx in 1..LayoutViewport.MAX_DIMENSION_PX)
        require(
            Math.multiplyExact(
                Math.multiplyExact(initialWidthPx.toLong(), initialHeightPx.toLong()),
                4L,
            ) <= LayoutViewport.MAX_FRAME_BYTES,
        )
    }

    val callback: IRendererFrameCallback = object : IRendererFrameCallback.Stub() {
        override fun onFrameReady(
            header: RendererFrameHeader,
            pixelStream: ParcelFileDescriptor,
        ) {
            receiveFrame(header, pixelStream)
        }
    }

    /**
     * Updates the exact viewport contract. A new document generation resets frame ordering.
     */
    fun updateViewport(
        generation: Long,
        viewportRevision: Long,
        widthPx: Int,
        heightPx: Int,
    ) {
        require(generation >= 0L)
        require(viewportRevision > 0L)
        require(widthPx in 1..LayoutViewport.MAX_DIMENSION_PX)
        require(heightPx in 1..LayoutViewport.MAX_DIMENSION_PX)
        require(
            Math.multiplyExact(Math.multiplyExact(widthPx.toLong(), heightPx.toLong()), 4L) <=
                LayoutViewport.MAX_FRAME_BYTES,
        )

        synchronized(lock) {
            check(!closed) { "Renderer frame presenter is closed." }
            require(generation >= expectedGeneration) { "Document generation cannot move backwards." }
            if (generation == expectedGeneration) {
                require(viewportRevision > expectedViewportRevision) {
                    "Viewport revision must increase within a document generation."
                }
            } else {
                lastFrameSequence = 0L
            }
            expectedGeneration = generation
            expectedViewportRevision = viewportRevision
            expectedWidthPx = widthPx
            expectedHeightPx = heightPx
            mutableFrameError.value = null
            mutableFrame.value = null
            activeReadTimeout?.cancel(false)
            activeReadTimeout = null
            activeDescriptor.getAndSet(null)?.let { runCatching { it.close() } }
        }
    }

    /**
     * Releases a bitmap after the Compose presentation has stopped referencing it.
     */
    fun releaseFrame(bitmap: Bitmap) {
        synchronized(lock) {
            if (mutableFrame.value === bitmap) {
                mutableFrame.value = null
            }
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            mutableFrame.value = null
            activeReadTimeout?.cancel(false)
            activeReadTimeout = null
            activeDescriptor.getAndSet(null)?.let { runCatching { it.close() } }
        }
        frameExecutor.shutdownNow()
        readTimeoutExecutor.shutdownNow()
    }

    private companion object {
        const val FRAME_READ_TIMEOUT_MILLIS = 5_000L
    }

    private data class FrameExpectation(
        val generation: Long,
        val viewportRevision: Long,
        val widthPx: Int,
        val heightPx: Int,
    )

    private fun receiveFrame(
        header: RendererFrameHeader,
        pixelStream: ParcelFileDescriptor,
    ) {
        val expectation = synchronized(lock) {
            if (closed || processingFrame ||
                header.documentGeneration != expectedGeneration ||
                header.viewportRevision != expectedViewportRevision ||
                header.frameSequence <= lastFrameSequence ||
                header.width != expectedWidthPx ||
                header.height != expectedHeightPx
            ) {
                null
            } else {
                runCatching {
                    header.validate(
                        expectedGeneration = expectedGeneration,
                        maxWidth = expectedWidthPx,
                        maxHeight = expectedHeightPx,
                        maxBytes = LayoutViewport.MAX_FRAME_BYTES,
                        expectedFrameSequence = header.frameSequence,
                        expectedViewportRevision = expectedViewportRevision,
                    )
                }.getOrNull()?.let {
                    processingFrame = true
                    activeDescriptor.set(pixelStream)
                    FrameExpectation(
                        generation = expectedGeneration,
                        viewportRevision = expectedViewportRevision,
                        widthPx = expectedWidthPx,
                        heightPx = expectedHeightPx,
                    )
                }
            }
        }

        if (expectation == null) {
            runCatching { pixelStream.close() }
            return
        }

        try {
            synchronized(lock) {
                if (closed || activeDescriptor.get() !== pixelStream) {
                    throw java.util.concurrent.RejectedExecutionException(
                        "Frame read was cancelled before scheduling.",
                    )
                }
                activeReadTimeout = readTimeoutExecutor.schedule(
                    {
                        if (activeDescriptor.compareAndSet(pixelStream, null)) {
                            runCatching { pixelStream.close() }
                            synchronized(lock) {
                                if (!closed && expectation.generation == expectedGeneration &&
                                    expectation.viewportRevision == expectedViewportRevision
                                ) {
                                    mutableFrameError.value = "FrameReadTimeout"
                                }
                            }
                        }
                    },
                    FRAME_READ_TIMEOUT_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
            }
            frameExecutor.execute {

                var decoded: Bitmap? = null
                try {
                    decoded = RendererFrameTransport.readFrame(
                        header = header,
                        pixelStream = pixelStream,
                        expectedGeneration = expectation.generation,
                        maxWidth = expectation.widthPx,
                        maxHeight = expectation.heightPx,
                        expectedFrameSequence = header.frameSequence,
                        expectedViewportRevision = header.viewportRevision,
                    )
                    activeDescriptor.compareAndSet(pixelStream, null)
                    synchronized(lock) {
                        activeReadTimeout?.cancel(false)
                        activeReadTimeout = null
                        if (!closed &&
                            expectation.generation == expectedGeneration &&
                            expectation.viewportRevision == expectedViewportRevision &&
                            expectation.widthPx == expectedWidthPx &&
                            expectation.heightPx == expectedHeightPx &&
                            header.frameSequence > lastFrameSequence
                        ) {
                            lastFrameSequence = header.frameSequence
                            mutableFrameError.value = null
                            mutableFrame.value = decoded
                            decoded = null
                        }
                    }
                } catch (failure: Exception) {
                    val ownsFailure = activeDescriptor.compareAndSet(pixelStream, null)
                    synchronized(lock) {
                        if (!closed && ownsFailure &&
                            expectation.generation == expectedGeneration &&
                            expectation.viewportRevision == expectedViewportRevision
                        ) {
                            mutableFrameError.value = failure::class.simpleName ?: "FrameReadError"
                        }
                    }
                } finally {
                    decoded?.let { if (!it.isRecycled) it.recycle() }
                    activeDescriptor.compareAndSet(pixelStream, null)
                    synchronized(lock) {
                        activeReadTimeout?.cancel(false)
                        activeReadTimeout = null
                        processingFrame = false
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            activeDescriptor.compareAndSet(pixelStream, null)
            runCatching { pixelStream.close() }
            synchronized(lock) {
                activeReadTimeout?.cancel(false)
                activeReadTimeout = null
                processingFrame = false
                if (!closed) mutableFrameError.value = "FrameReceiverBusy"
            }
        }
    }
}

/**
 * Compose presentation adapter for the latest host-owned Renderer bitmap.
 */
@Composable
fun RendererFrameView(
    presenter: RendererFramePresenter,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillBounds,
) {
    val bitmap by presenter.frame.collectAsState()
    val currentBitmap = bitmap
    if (currentBitmap != null) {
        DisposableEffect(presenter, currentBitmap) {
            onDispose { presenter.releaseFrame(currentBitmap) }
        }
        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.testTag("renderer-frame"),
            contentScale = contentScale,
        )
    }
}
