package com.rain.browser.engine.renderer

import android.os.Handler
import android.os.SystemClock
import android.os.Looper
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.BuildConfig
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.B5Box
import com.rain.browser.engine.renderer.singto.B5LayoutResult
import com.rain.browser.engine.renderer.singto.B5PageRenderer
import com.rain.browser.engine.renderer.singto.B5TextLine
import com.rain.browser.engine.renderer.singto.B5Viewport
import com.rain.browser.engine.renderer.singto.RasterFrame
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.ThreadPoolExecutor
import java.util.Locale
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererFrameIpcInstrumentationTest {
    @Test
    fun isolatedRendererReturnsNativeRasterizedPixelsThroughMessengerAndPfd() {
        assertTrue("Native SINGTO must be enabled for this IPC test", BuildConfig.RAIN_SINGTO_NATIVE_ENABLED)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = CountDownLatch(1)
        val frameReady = CountDownLatch(1)
        val frameBytes = LinkedBlockingQueue<ByteArray>()
        val failures = LinkedBlockingQueue<String>()

        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(12, 34, 56))
            .build()
        val expected = CpuSoftwareRasterizer().rasterize(2, 1, displayList).copyPixels()

        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    Thread({
                        try {
                            val bytes = frame.openInputStream().use { input ->
                                ByteArrayOutputStream().use { output ->
                                    input.copyTo(output)
                                    output.toByteArray()
                                }
                            }
                            Log.d(DIAGNOSTIC_TAG, "client_pfd_read_complete requestId=$requestId sequence=${frame.sequence} generation=${frame.rendererGeneration} byteLength=${bytes.size}")
                            frameBytes.offer(bytes)
                        } catch (error: Exception) {
                            failures.offer(error.javaClass.simpleName + ":" + error.message)
                        } finally {
                            frame.close()
                            frameReady.countDown()
                        }
                    }, "singto-frame-ipc-test-reader").apply {
                        isDaemon = true
                        start()
                    }
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertTrue(supervisor.renderFrame(2, 1, displayList))
            }
            assertTrue("Renderer frame response timed out", frameReady.await(15, TimeUnit.SECONDS))
            assertArrayEquals(expected, frameBytes.poll(1, TimeUnit.SECONDS))
            assertTrue("Unexpected Renderer failure: ${failures.peek()}", failures.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    @Test
    fun isolatedNativeGeometryFrameAcceptsAndroidTextOverlayAfterPfdTransfer() {
        assertTrue("Native SINGTO must be enabled for this IPC test", BuildConfig.RAIN_SINGTO_NATIVE_ENABLED)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = CountDownLatch(1)
        val frameReady = CountDownLatch(1)
        val frames = LinkedBlockingQueue<RasterFrame>()
        val failures = LinkedBlockingQueue<String>()
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 320, 512), RgbaColor(255, 255, 255))
            .build()
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    Thread({
                        try {
                            val bytes = frame.openInputStream().use { input -> input.readBytes() }
                            check(bytes.size.toLong() == frame.byteLength) {
                                "PFD frame length mismatch: expected=${frame.byteLength} actual=${bytes.size}"
                            }
                            frames.offer(
                                RasterFrame(
                                    width = frame.width,
                                    height = frame.height,
                                    strideBytes = frame.strideBytes,
                                    pixelFormat = frame.pixelFormat,
                                    pixels = bytes,
                                    copyPixelData = false
                                )
                            )
                        } catch (error: Exception) {
                            failures.offer(error.javaClass.simpleName + ":" + error.message)
                        } finally {
                            frame.close()
                            frameReady.countDown()
                        }
                    }, "singto-b5-text-overlay-ipc-test").apply {
                        isDaemon = true
                        start()
                    }
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertTrue(supervisor.renderFrame(320, 512, displayList))
            }
            assertTrue("Renderer frame response timed out", frameReady.await(15, TimeUnit.SECONDS))
            val baseFrame = frames.poll(1, TimeUnit.SECONDS)
                ?: throw AssertionError("Missing native frame after PFD transfer")
            assertTrue("Unexpected Renderer failure: ${failures.peek()}", failures.isEmpty())

            val viewport = B5Viewport(width = 320, height = 512)
            val root = B5Box(
                tagName = "body",
                rect = RasterRect(0, 0, 320, 512),
                contentRect = RasterRect(0, 0, 320, 512),
                backgroundColor = null,
                borderColor = null,
                borderWidth = 0
            )
            val layout = B5LayoutResult(
                viewport = viewport,
                root = root,
                textLines = listOf(
                    B5TextLine(
                        text = "RAIN",
                        left = 8,
                        baseline = 40,
                        width = 120,
                        height = 24,
                        color = RgbaColor(0, 0, 0),
                        textSizePx = 24f,
                        typefaceName = "sans-serif",
                        bold = false
                    )
                ),
                contentHeight = 512
            )

            val composed = B5PageRenderer().use { renderer ->
                renderer.compositeTextOverlay(layout, baseFrame)
            }
            assertArrayEquals(intArrayOf(255, 255, 255, 255), composed.pixelAt(300, 500))
            val pixels = composed.copyPixels()
            val hasDarkTextPixel = (10 until 50).any { y ->
                (0 until 120).any { x ->
                    val offset = y * composed.strideBytes + x * CpuSoftwareRasterizer.BYTES_PER_PIXEL
                    (pixels[offset].toInt() and 0xFF) < 128
                }
            }
            assertTrue("Android text overlay was not applied to the PFD frame", hasDarkTextPixel)
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    @Test
    fun isolatedRendererReturnsNative512FrameThroughMessengerAndPfd() {
        assertTrue("Native SINGTO must be enabled for this IPC test", BuildConfig.RAIN_SINGTO_NATIVE_ENABLED)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = CountDownLatch(1)
        val frameBytes = LinkedBlockingQueue<ByteArray>()
        val readTimings = LinkedBlockingQueue<PfdReadTiming>()
        val failures = LinkedBlockingQueue<String>()
        val readerExecutor = ThreadPoolExecutor(
            1,
            1,
            0L,
            TimeUnit.MILLISECONDS,
            LinkedBlockingQueue<Runnable>()
        ) { task ->
            Thread(task, "singto-native-512-pfd-reader").apply {
                isDaemon = true
            }
        }.apply {
            prestartCoreThread()
        }
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 512, 512), RgbaColor(20, 40, 60))
            .fillRect(RasterRect(32, 32, 480, 480), RgbaColor(90, 100, 110, 128))
            .setClip(RasterRect(64, 64, 448, 448))
            .fillRect(RasterRect(0, 0, 512, 512), RgbaColor(180, 90, 30, 96))
            .clearClip()
            .build()
        val expected = CpuSoftwareRasterizer().rasterize(512, 512, displayList).copyPixels()
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    val callbackAt = SystemClock.elapsedRealtimeNanos()
                    readerExecutor.execute {
                        val readStartedAt = SystemClock.elapsedRealtimeNanos()
                        var readCompletedAt = readStartedAt
                        var readCalls = 0
                        var payload: ByteArray? = null
                        try {
                            val bytes = ByteArray(frame.byteLength.toInt())
                            frame.openInputStream().use { input ->
                                var offset = 0
                                while (offset < bytes.size) {
                                    val count = input.read(
                                        bytes,
                                        offset,
                                        minOf(PFD_READ_BUFFER_BYTES, bytes.size - offset)
                                    )
                                    readCalls += 1
                                    if (count < 0) break
                                    offset += count
                                }
                                check(offset == bytes.size) {
                                    "PFD frame truncated: expected=${bytes.size} actual=$offset"
                                }
                                check(input.read() == -1) {
                                    "PFD frame exceeded its declared byte length"
                                }
                                readCalls += 1
                            }
                            readCompletedAt = SystemClock.elapsedRealtimeNanos()
                            payload = bytes
                        } catch (error: Exception) {
                            readCompletedAt = SystemClock.elapsedRealtimeNanos()
                            failures.offer(error.javaClass.simpleName + ":" + error.message)
                        } finally {
                            frame.close()
                        }
                        readTimings.offer(
                            PfdReadTiming(
                                callbackDelayNanos = readStartedAt - callbackAt,
                                readElapsedNanos = readCompletedAt - readStartedAt,
                                readCalls = readCalls
                            )
                        )
                        payload?.let(frameBytes::offer)
                    }
                }
            }
        )

        try {
            instrumentation.runOnMainSync {
                assertTrue(supervisor.bind())
            }
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))
            val timingSamples = ArrayList<PfdReadTiming>(PFD_BENCHMARK_ITERATIONS)
            val samples = LongArray(PFD_BENCHMARK_ITERATIONS) {
                val startedAt = SystemClock.elapsedRealtimeNanos()
                instrumentation.runOnMainSync {
                    assertTrue(supervisor.renderFrame(512, 512, displayList))
                }
                val actual = frameBytes.poll(15, TimeUnit.SECONDS)
                    ?: throw AssertionError("Native 512x512 PFD frame timed out")
                val elapsedNanos = SystemClock.elapsedRealtimeNanos() - startedAt
                val readTiming = readTimings.poll(5, TimeUnit.SECONDS)
                    ?: throw AssertionError("PFD reader timing was not recorded")
                timingSamples += readTiming
                assertArrayEquals(expected, actual)
                elapsedNanos
            }.sorted()
            assertTrue("Unexpected Renderer failure: ${failures.peek()}", failures.isEmpty())

            val totalElapsedNanos = samples.sum()
            val throughputFps = samples.size.toDouble() * 1_000_000_000.0 / totalElapsedNanos
            val throughputLabel = String.format(Locale.US, "%.2f", throughputFps)
            Log.i(
                "SingtoNativePerf",
                "size=512x512;path=messenger-pfd;commands=5;iterations=${samples.size};p50_ns=${samples[24]};p95_ns=${samples[47]};throughput_fps=$throughputLabel;read_buffer_bytes=$PFD_READ_BUFFER_BYTES"
            )
            val callbackDelaySamples = timingSamples.map { it.callbackDelayNanos }.sorted()
            val readElapsedSamples = timingSamples.map { it.readElapsedNanos }.sorted()
            val readCallSamples = timingSamples.map { it.readCalls }.sorted()
            val p50Index = PFD_BENCHMARK_ITERATIONS / 2 - 1
            val p95Index = PFD_BENCHMARK_ITERATIONS * 95 / 100 - 1
            Log.i(
                "SingtoNativePerf",
                "size=512x512;path=messenger-pfd-reader;iterations=${timingSamples.size};callback_delay_p50_ns=${callbackDelaySamples[p50Index]};callback_delay_p95_ns=${callbackDelaySamples[p95Index]};read_elapsed_p50_ns=${readElapsedSamples[p50Index]};read_elapsed_p95_ns=${readElapsedSamples[p95Index]};read_calls_p50=${readCallSamples[p50Index]};read_calls_p95=${readCallSamples[p95Index]}"
            )
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
            readerExecutor.shutdownNow()
            try {
                readerExecutor.awaitTermination(5, TimeUnit.SECONDS)
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    @Test
    fun isolatedRendererReturnsCorrectFramesAcrossViewportResize() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = CountDownLatch(1)
        val frames = LinkedBlockingQueue<FrameSnapshot>()
        val failures = LinkedBlockingQueue<String>()

        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    failures.offer(reason)
                }

                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    Log.d(DIAGNOSTIC_TAG, "client_pfd_read_start requestId=$requestId sequence=${frame.sequence} generation=${frame.rendererGeneration}")
                    try {
                        val bytes = frame.openInputStream().use { input ->
                            ByteArrayOutputStream().use { output ->
                                input.copyTo(output)
                                output.toByteArray()
                            }
                        }
                        Log.d(DIAGNOSTIC_TAG, "client_pfd_read_complete requestId=$requestId sequence=${frame.sequence} generation=${frame.rendererGeneration} byteLength=${bytes.size}")
                        frames.offer(
                            FrameSnapshot(
                                width = frame.width,
                                height = frame.height,
                                strideBytes = frame.strideBytes,
                                byteLength = frame.byteLength,
                                sequence = frame.sequence,
                                rendererGeneration = frame.rendererGeneration,
                                pixels = bytes
                            )
                        )
                    } catch (error: Exception) {
                        failures.offer(error.javaClass.simpleName + ":" + error.message)
                    } finally {
                        frame.close()
                    }
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))

            val viewportCases = listOf(
                Triple(3, 2, RgbaColor(21, 43, 65)),
                Triple(2, 3, RgbaColor(87, 65, 43))
            )
            var previousSequence = 0L
            repeat(30) { iteration ->
                viewportCases.forEach { (width, height, color) ->
                val displayList = DisplayList.Builder()
                    .fillRect(RasterRect(0, 0, width, height), color)
                    .build()
                val expected = CpuSoftwareRasterizer()
                    .rasterize(width, height, displayList)
                    .copyPixels()

                instrumentation.runOnMainSync {
                    assertTrue(
                        "Renderer rejected viewport " + width + "x" + height,
                        supervisor.renderFrame(width, height, displayList)
                    )
                }

                val actual = awaitFrameOrFailure(frames, failures, 15_000L)
                assertTrue("Renderer frame response timed out; iteration=${iteration + 1}; failures=${failures.toList()}", actual != null)
                actual ?: throw AssertionError("Missing Renderer frame")
                assertEquals(width, actual.width)
                assertEquals(height, actual.height)
                assertEquals(width * CpuSoftwareRasterizer.BYTES_PER_PIXEL, actual.strideBytes)
                assertEquals((width * height * CpuSoftwareRasterizer.BYTES_PER_PIXEL).toLong(), actual.byteLength)
                assertTrue("Renderer sequence must increase", actual.sequence > previousSequence)
                assertTrue("Renderer generation must be positive", actual.rendererGeneration > 0L)
                assertArrayEquals(expected, actual.pixels)
                previousSequence = actual.sequence
                }
            }
            assertTrue("Unexpected Renderer failure: " + failures.toList(), failures.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }


    @Test
    fun delayedRenderReleaseProducesFrameBusyDiagnostic() {
        assumeTrue("Requires diagnostic build with 500ms release delay",
            BuildConfig.RAIN_IPC_DIAGNOSTICS && BuildConfig.RAIN_IPC_RELEASE_DELAY_MS == 500L)
        repeat(30) { iteration ->
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val ready = CountDownLatch(1)
            val frameRead = CountDownLatch(1)
            val failures = LinkedBlockingQueue<String>()
            val list = DisplayList.Builder().fillRect(RasterRect(0, 0, 3, 2), RgbaColor(31, 63, 95)).build()
            val supervisor = RendererSupervisor(instrumentation.targetContext, object : RendererListener {
                override fun onReady(generation: Long) { ready.countDown() }
                override fun onPong(generation: Long) = Unit
                override fun onUnavailable(generation: Long, reason: String) {
                    Log.d(DIAGNOSTIC_TAG, "client_unavailable reason=$reason")
                    failures.offer(reason)
                }
                override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                    Log.d(DIAGNOSTIC_TAG, "client_pfd_read_start requestId=$requestId sequence=${frame.sequence} generation=${frame.rendererGeneration}")
                    try {
                        val byteCount = frame.openInputStream().use { input ->
                            ByteArrayOutputStream().use { output -> input.copyTo(output); output.size() }
                        }
                        Log.d(DIAGNOSTIC_TAG, "client_pfd_read_complete requestId=$requestId sequence=${frame.sequence} generation=${frame.rendererGeneration} byteLength=$byteCount")
                    } catch (error: Exception) {
                        failures.offer(error.javaClass.simpleName + ":" + error.message)
                    } finally {
                        frame.close()
                        frameRead.countDown()
                    }
                }
            })
            instrumentation.runOnMainSync { assertTrue(supervisor.bind()) }
            try {
                assertTrue("Renderer handshake timed out", ready.await(10, TimeUnit.SECONDS))
                instrumentation.runOnMainSync { assertTrue(supervisor.renderFrame(3, 2, list)) }
                assertTrue("First frame timed out; failures=${failures.toList()}", frameRead.await(15, TimeUnit.SECONDS))
                instrumentation.runOnMainSync {
                    assertTrue("Second request was rejected by client", supervisor.renderFrame(3, 2, list))
                }
                val rendererError = failures.poll(5, TimeUnit.SECONDS)
                assertEquals("Expected FRAME_BUSY on forced-delay iteration ${iteration + 1}; failures=${failures.toList()}",
                    "FRAME_BUSY", rendererError)
                val releaseWindowElapsed = CountDownLatch(1)
                Handler(Looper.getMainLooper()).postDelayed(
                    { releaseWindowElapsed.countDown() },
                    650L
                )
                assertTrue(
                    "Timed out waiting for the delayed renderInFlight release window",
                    releaseWindowElapsed.await(1, TimeUnit.SECONDS)
                )
            } finally {
                instrumentation.runOnMainSync { supervisor.close() }
            }
        }
    }

    private fun awaitFrameOrFailure(
        frames: LinkedBlockingQueue<FrameSnapshot>,
        failures: LinkedBlockingQueue<String>,
        timeoutMs: Long
    ): FrameSnapshot? {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (System.nanoTime() < deadline) {
            frames.poll(100, TimeUnit.MILLISECONDS)?.let { return it }
            if (failures.isNotEmpty()) return null
        }
        return frames.poll()
    }

    private data class PfdReadTiming(
        val callbackDelayNanos: Long,
        val readElapsedNanos: Long,
        val readCalls: Int
    )

    private data class FrameSnapshot(
        val width: Int,
        val height: Int,
        val strideBytes: Int,
        val byteLength: Long,
        val sequence: Long,
        val rendererGeneration: Long,
        val pixels: ByteArray
    )

    companion object {
        private const val PFD_READ_BUFFER_BYTES = 64 * 1024
        private const val PFD_BENCHMARK_ITERATIONS = 50
        private const val DIAGNOSTIC_TAG = "RainIpcDiag"
    }
}