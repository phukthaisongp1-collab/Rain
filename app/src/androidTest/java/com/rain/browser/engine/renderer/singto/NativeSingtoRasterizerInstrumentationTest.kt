package com.rain.browser.engine.renderer.singto

import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeSingtoRasterizerInstrumentationTest {
    private val nativeRasterizer = NativeSingtoRasterizer()
    private val referenceRasterizer = CpuSoftwareRasterizer()

    @Test
    fun nativePixelsMatchReferenceForClipAndAlphaComposition() {
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 8, 8), RgbaColor(0, 0, 255))
            .setClip(RasterRect(2, 1, 7, 7))
            .fillRect(RasterRect(-3, -2, 9, 8), RgbaColor(255, 0, 0, 128))
            .clearClip()
            .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(0, 255, 0, 0))
            .build()

        val nativeFrame = nativeRasterizer.rasterize(8, 8, displayList)
        val referenceFrame = referenceRasterizer.rasterize(8, 8, displayList)

        assertEquals(referenceFrame, nativeFrame)
        assertArrayEquals(referenceFrame.copyPixels(), nativeFrame.copyPixels())
    }

    @Test
    fun androidTextBackendCompositesTextOverNativeGeometry() {
        val viewport = B5Viewport(width = 48, height = 32)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 48, 32),
            contentRect = RasterRect(0, 0, 48, 32),
            backgroundColor = RgbaColor(255, 255, 255),
            borderColor = null,
            borderWidth = 0
        )
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = listOf(
                B5TextLine(
                    text = "RAIN",
                    left = 3,
                    baseline = 22,
                    width = 40,
                    height = 18,
                    color = RgbaColor(0, 0, 0),
                    textSizePx = 18f,
                    typefaceName = "sans-serif",
                    bold = true
                )
            ),
            contentHeight = 32
        )

        val frame = B5PageRenderer(nativeRasterizer).use { it.render(layout) }
        assertArrayEquals(intArrayOf(255, 255, 255, 255), frame.pixelAt(47, 31))
        val hasTextPixels = (0 until frame.height).any { y ->
            (0 until frame.width).any { x ->
                val pixel = frame.pixelAt(x, y)
                pixel[0] < 220 || pixel[1] < 220 || pixel[2] < 220
            }
        }
        assertTrue("Android text backend did not paint glyph pixels", hasTextPixels)
    }

    @Test
    fun b5TextLineClippingDoesNotLeakIntoFollowingLines() {
        val viewport = B5Viewport(width = 128, height = 96)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 128, 96),
            contentRect = RasterRect(0, 0, 128, 96),
            backgroundColor = RgbaColor(255, 255, 255),
            borderColor = null,
            borderWidth = 0
        )
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = listOf(
                B5TextLine(
                    text = "CLIP",
                    left = 4,
                    baseline = 28,
                    width = 80,
                    height = 22,
                    color = RgbaColor(0, 0, 0),
                    textSizePx = 18f,
                    typefaceName = "sans-serif",
                    bold = false,
                    clipRect = RasterRect(4, 10, 25, 30)
                ),
                B5TextLine(
                    text = "RAIN",
                    left = 8,
                    baseline = 72,
                    width = 80,
                    height = 22,
                    color = RgbaColor(0, 0, 0),
                    textSizePx = 18f,
                    typefaceName = "sans-serif",
                    bold = false
                )
            ),
            contentHeight = 96
        )

        val frame = B5PageRenderer(nativeRasterizer).use { it.render(layout) }
        val followingLineIsVisible = (50 until 82).any { y ->
            (8 until 100).any { x ->
                val pixel = frame.pixelAt(x, y)
                pixel[0] < 220 || pixel[1] < 220 || pixel[2] < 220
            }
        }
        assertTrue("The first line clip leaked into the following text line", followingLineIsVisible)
    }

    @Test
    fun nativeRuntimeRejectsTruncatedAndUnknownCommands() {
        val runtime = NativeSingtoRuntime.create()
        assertThrows(IllegalArgumentException::class.java) {
            runtime.nativeRasterize(byteArrayOf(0, 0, 0, 1))
        }

        val unknownCommand = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
            .putInt(1).putInt(1).putInt(1).putInt(99).array()
        assertThrows(IllegalArgumentException::class.java) {
            runtime.nativeRasterize(unknownCommand)
        }
    }

    @Test
    fun nativeRuntimeRejectsOutOfRangeHeadersAndMalformedRectangles() {
        val runtime = NativeSingtoRuntime.create()
        val invalidHeaders = listOf(
            intHeader(0, 1, 0),
            intHeader(1, 0, 0),
            intHeader(4097, 1, 0),
            intHeader(1, -1, 0),
            intHeader(1, 1, -1),
            intHeader(1, 1, 257)
        )
        invalidHeaders.forEach { payload ->
            assertThrows(IllegalArgumentException::class.java) {
                runtime.nativeRasterize(payload)
            }
        }

        val invertedRectangle = ByteBuffer.allocate(48).order(ByteOrder.BIG_ENDIAN)
            .putInt(1).putInt(1).putInt(1)
            .putInt(1)
            .putInt(2).putInt(0).putInt(1).putInt(1)
            .putInt(0).putInt(0).putInt(0).putInt(255)
            .array()
        assertThrows(IllegalArgumentException::class.java) {
            runtime.nativeRasterize(invertedRectangle)
        }
        assertThrows(IllegalArgumentException::class.java) {
            runtime.nativeRasterize(ByteArray(64 * 1024 + 1))
        }
    }

    @Test
    fun nativeRuntimeRejectsFramesAboveThirtyTwoMiB() {
        val oversizedFrame = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
            .putInt(4096).putInt(4096).putInt(0).array()

        assertThrows(IllegalArgumentException::class.java) {
            NativeSingtoRuntime.create().nativeRasterize(oversizedFrame)
        }
    }

    @Test
    fun nativeRuntimeAcceptsExactlyThirtyTwoMiBFrame() {
        var frame: RasterFrame? = null
        val startedAt = SystemClock.elapsedRealtimeNanos()
        val cpuStartedAt = SystemClock.currentThreadTimeMillis()
        val memory = samplePeakMemory {
            val fullFrameRect = RasterRect(0, 0, 4096, 2048)
            val fullFrameDisplayList = DisplayList.Builder()
                .fillRect(fullFrameRect, RgbaColor(20, 40, 60, 255))
                .fillRect(fullFrameRect, RgbaColor(100, 120, 140, 128))
                .build()
            frame = nativeRasterizer.rasterize(
                width = 4096,
                height = 2048,
                displayList = fullFrameDisplayList
            )
        }
        val elapsedNanos = SystemClock.elapsedRealtimeNanos() - startedAt
        val cpuMillis = SystemClock.currentThreadTimeMillis() - cpuStartedAt
        val renderedFrame = frame ?: throw AssertionError("SINGTO did not return the maximum frame")

        assertEquals(32L * 1024L * 1024L, renderedFrame.byteLength)
        val expectedPixel = intArrayOf(60, 80, 100, 255)
        assertArrayEquals(expectedPixel, renderedFrame.pixelAt(0, 0))
        assertArrayEquals(expectedPixel, renderedFrame.pixelAt(2048, 1024))
        assertArrayEquals(expectedPixel, renderedFrame.pixelAt(4095, 2047))
        Log.i(
            "SingtoNativePerf",
            "size=4096x2048;path=native-max-frame;bytes=${renderedFrame.byteLength};elapsed_ns=$elapsedNanos;cpu_ms=$cpuMillis;java_heap_before_bytes=${memory.javaHeapBeforeBytes};sampled_peak_java_heap_bytes=${memory.sampledPeakJavaHeapBytes};native_heap_before_bytes=${memory.nativeHeapBeforeBytes};sampled_peak_native_heap_bytes=${memory.sampledPeakNativeHeapBytes}"
        )
    }

    @Test
    fun native512PixelGeometryLatencyStaysWithinSmokeBudget() {
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 512, 512), RgbaColor(20, 40, 60))
            .fillRect(RasterRect(32, 32, 480, 480), RgbaColor(90, 100, 110, 128))
            .setClip(RasterRect(64, 64, 448, 448))
            .fillRect(RasterRect(0, 0, 512, 512), RgbaColor(180, 90, 30, 96))
            .clearClip()
            .build()

        repeat(10) {
            nativeRasterizer.rasterize(512, 512, displayList)
        }

        val cpuStartedAt = SystemClock.currentThreadTimeMillis()
        val samples = LongArray(50) {
            val startedAt = SystemClock.elapsedRealtimeNanos()
            nativeRasterizer.rasterize(512, 512, displayList)
            SystemClock.elapsedRealtimeNanos() - startedAt
        }.sorted()
        val cpuTotalMillis = SystemClock.currentThreadTimeMillis() - cpuStartedAt
        val totalElapsedNanos = samples.sum()
        val throughputFps = samples.size.toDouble() * 1_000_000_000.0 / totalElapsedNanos
        val throughputLabel = String.format(Locale.US, "%.2f", throughputFps)

        val p50Nanos = samples[24]
        val p95Nanos = samples[47]
        Log.i(
            "SingtoNativePerf",
            "size=512x512;commands=5;iterations=50;p50_ns=$p50Nanos;p95_ns=$p95Nanos;throughput_fps=$throughputLabel;cpu_total_ms=$cpuTotalMillis;budget_p95_ns=50000000"
        )
        assertTrue(
            "512x512 native geometry p95 exceeded 50 ms: $p95Nanos ns",
            p95Nanos <= 50_000_000L
        )
    }

    @Test
    fun b5AndroidTextBackendReportsFullViewportLatencyAndMemory() {
        val viewport = B5Viewport(width = 1080, height = 1920)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 1080, 1920),
            contentRect = RasterRect(0, 0, 1080, 1920),
            backgroundColor = RgbaColor(255, 255, 255),
            borderColor = null,
            borderWidth = 0
        )
        val textLines = (0 until 16).map { index ->
            B5TextLine(
                text = if (index % 2 == 0) "RAIN Browser - ภาษาไทย 123" else "Web Rendering Test $index",
                left = 32,
                baseline = 80 + index * 48,
                width = 960,
                height = 36,
                color = RgbaColor(0, 0, 0),
                textSizePx = 28f,
                typefaceName = "sans-serif",
                bold = index % 4 == 0
            )
        }
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = textLines,
            contentHeight = 1920
        )
        val pageRenderer = B5PageRenderer(nativeRasterizer)
        try {
            var firstFrame: RasterFrame? = null
        val memory = samplePeakMemory {
            firstFrame = pageRenderer.render(layout)
        }
        val renderedFrame = firstFrame ?: throw AssertionError("B5 page renderer returned no frame")
        assertEquals(1080L * 1920L * 4L, renderedFrame.byteLength)
        assertArrayEquals(intArrayOf(255, 255, 255, 255), renderedFrame.pixelAt(1079, 1919))
        var hasTextPixels = false
        for (y in 40..120 step 4) {
            for (x in 32..700 step 4) {
                val pixel = renderedFrame.pixelAt(x, y)
                if (pixel[0] < 220 || pixel[1] < 220 || pixel[2] < 220) {
                    hasTextPixels = true
                    break
                }
            }
            if (hasTextPixels) break
        }
        assertTrue("Android text backend did not paint full-viewport text", hasTextPixels)

        val cpuStartedAt = SystemClock.currentThreadTimeMillis()
        val samples = LongArray(50) {
            val startedAt = SystemClock.elapsedRealtimeNanos()
            pageRenderer.render(layout)
            SystemClock.elapsedRealtimeNanos() - startedAt
        }.sorted()
        val cpuTotalMillis = SystemClock.currentThreadTimeMillis() - cpuStartedAt
        val totalElapsedNanos = samples.sum()
        val throughputFps = samples.size.toDouble() * 1_000_000_000.0 / totalElapsedNanos
        val throughputLabel = String.format(Locale.US, "%.2f", throughputFps)
        Log.i(
            "SingtoNativePerf",
            "size=1080x1920;path=b5-android-text;commands=1;text_lines=16;iterations=50;p50_ns=${samples[24]};p95_ns=${samples[47]};throughput_fps=$throughputLabel;cpu_total_ms=$cpuTotalMillis;java_heap_before_bytes=${memory.javaHeapBeforeBytes};sampled_peak_java_heap_bytes=${memory.sampledPeakJavaHeapBytes};native_heap_before_bytes=${memory.nativeHeapBeforeBytes};sampled_peak_native_heap_bytes=${memory.sampledPeakNativeHeapBytes}"
        )

        // Diagnostic-only stage timings isolate display-list creation, native geometry and text composition.
        val displayListSamples = LongArray(50) {
            val startedAt = SystemClock.elapsedRealtimeNanos()
            layout.toDisplayList()
            SystemClock.elapsedRealtimeNanos() - startedAt
        }.sorted()
        val displayListP95 = displayListSamples[47]

        val displayList = layout.toDisplayList()
        repeat(5) {
            nativeRasterizer.rasterize(viewport.width, viewport.height, displayList)
        }
        val geometrySamples = LongArray(20) {
            val startedAt = SystemClock.elapsedRealtimeNanos()
            nativeRasterizer.rasterize(viewport.width, viewport.height, displayList)
            SystemClock.elapsedRealtimeNanos() - startedAt
        }.sorted()

        val overlayBaseFrame = nativeRasterizer.rasterize(viewport.width, viewport.height, displayList)
        repeat(5) {
            pageRenderer.compositeTextOverlay(layout, overlayBaseFrame)
        }
        val overlaySamples = LongArray(20) {
            val startedAt = SystemClock.elapsedRealtimeNanos()
            pageRenderer.compositeTextOverlay(layout, overlayBaseFrame)
            SystemClock.elapsedRealtimeNanos() - startedAt
        }.sorted()

        Log.i(
            "SingtoNativePerf",
            "size=1080x1920;path=b5-stage-display-list;iterations=50;p50_ns=${displayListSamples[24]};p95_ns=$displayListP95"
        )
        Log.i(
            "SingtoNativePerf",
            "size=1080x1920;path=b5-stage-native-geometry;iterations=20;p50_ns=${geometrySamples[10]};p95_ns=${geometrySamples[18]}"
        )
        Log.i(
            "SingtoNativePerf",
            "size=1080x1920;path=b5-stage-text-overlay;iterations=20;p50_ns=${overlaySamples[10]};p95_ns=${overlaySamples[18]}"
        )
        } finally {
            pageRenderer.close()
        }
    }



    @Test
    fun b5TextOverlayTilesPaintAcrossTheTileBoundary() {
        val viewport = B5Viewport(width = 320, height = 512)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 320, 512),
            contentRect = RasterRect(0, 0, 320, 512),
            backgroundColor = RgbaColor(255, 255, 255),
            borderColor = null,
            borderWidth = 0
        )
        val textLines = (0 until 40).map { index ->
            B5TextLine(
                text = "Tile line $index",
                left = 8,
                baseline = 16 + index * 12,
                width = 120,
                height = 12,
                color = RgbaColor(0, 0, 0),
                textSizePx = 12f,
                typefaceName = "sans-serif",
                bold = false
            )
        }
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = textLines,
            contentHeight = 512
        )

        val frame = B5PageRenderer(nativeRasterizer).use { it.render(layout) }
        val pixels = frame.copyPixels()

        fun hasDarkPixelInRows(startY: Int, endY: Int): Boolean {
            for (y in startY until endY) {
                for (x in 0 until frame.width) {
                    val offset = y * frame.strideBytes + x * CpuSoftwareRasterizer.BYTES_PER_PIXEL
                    if ((pixels[offset].toInt() and 0xFF) < 220) return true
                }
            }
            return false
        }

        assertTrue("Text was not painted in the upper tile", hasDarkPixelInRows(0, 256))
        assertTrue("Text was not painted in the lower tile", hasDarkPixelInRows(256, 512))
    }

    @Test
    fun b5TextOverlayTilesStayWithinMemoryBudgetsAtMaximumFrameSize() {
        val viewport = B5Viewport(width = 4096, height = 2048)
        val root = B5Box(
            tagName = "body",
            rect = RasterRect(0, 0, 4096, 2048),
            contentRect = RasterRect(0, 0, 4096, 2048),
            backgroundColor = null,
            borderColor = null,
            borderWidth = 0
        )
        val longText = "M".repeat(512)
        val textLines = (0 until 128).map { index ->
            B5TextLine(
                text = longText,
                left = 0,
                baseline = 16 + index * 16,
                width = 4096,
                height = 16,
                color = RgbaColor(0, 0, 0),
                textSizePx = 16f,
                typefaceName = "sans-serif",
                bold = false
            )
        }
        val layout = B5LayoutResult(
            viewport = viewport,
            root = root,
            textLines = textLines,
            contentHeight = 2048
        )
        var firstFrame: RasterFrame? = null
        val memory = samplePeakMemory {
            firstFrame = B5PageRenderer(nativeRasterizer).use { it.render(layout) }
        }
        val frame = firstFrame ?: throw AssertionError("Maximum-size B5 render returned no frame")
        val javaHeapDeltaBytes =
            memory.sampledPeakJavaHeapBytes - memory.javaHeapBeforeBytes
        val nativeHeapDeltaBytes =
            memory.sampledPeakNativeHeapBytes - memory.nativeHeapBeforeBytes

        assertEquals(32L * 1024L * 1024L, frame.byteLength)
        Log.i(
            "SingtoNativePerf",
            "size=4096x2048;path=b5-text-tiled-memory;lines=128;chars=65536;tile_height_px=256;java_heap_delta_bytes=$javaHeapDeltaBytes;native_heap_delta_bytes=$nativeHeapDeltaBytes;java_budget_bytes=41943040;native_budget_bytes=16777216"
        )
        assertTrue(
            "Maximum-frame B5 Java heap delta exceeded 40 MiB: $javaHeapDeltaBytes",
            javaHeapDeltaBytes <= 40L * 1024L * 1024L
        )
        assertTrue(
            "Maximum-frame B5 native heap delta exceeded 16 MiB: $nativeHeapDeltaBytes",
            nativeHeapDeltaBytes <= 16L * 1024L * 1024L
        )
    }

    @Test
    fun repeatedNativeRendersAreDeterministic() {
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 64, 64), RgbaColor(18, 36, 54))
            .fillRect(RasterRect(8, 8, 56, 56), RgbaColor(200, 100, 50, 127))
            .build()
        val expected = nativeRasterizer.rasterize(64, 64, displayList).copyPixels()

        repeat(20) {
            assertArrayEquals(expected, nativeRasterizer.rasterize(64, 64, displayList).copyPixels())
        }
    }

    private fun intHeader(width: Int, height: Int, commandCount: Int): ByteArray =
        ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
            .putInt(width).putInt(height).putInt(commandCount).array()

    private fun samplePeakMemory(block: () -> Unit): MemorySnapshot {
        val runtime = Runtime.getRuntime()
        val javaHeapBeforeBytes = runtime.totalMemory() - runtime.freeMemory()
        val nativeHeapBeforeBytes = Debug.getNativeHeapAllocatedSize()
        val sampledPeakJavaHeapBytes = AtomicLong(javaHeapBeforeBytes)
        val sampledPeakNativeHeapBytes = AtomicLong(nativeHeapBeforeBytes)
        val sampling = AtomicBoolean(true)
        val sampler = Thread({
            while (sampling.get()) {
                sampledPeakJavaHeapBytes.updateAndGet {
                    current -> maxOf(current, runtime.totalMemory() - runtime.freeMemory())
                }
                sampledPeakNativeHeapBytes.updateAndGet {
                    current -> maxOf(current, Debug.getNativeHeapAllocatedSize())
                }
                try {
                    Thread.sleep(10L)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }, "singto-memory-sampler")
        sampler.isDaemon = true
        sampler.start()
        try {
            block()
        } finally {
            sampling.set(false)
            sampler.interrupt()
            sampler.join(500L)
        }
        if (!sampler.isAlive) {
            sampledPeakJavaHeapBytes.updateAndGet {
                current -> maxOf(current, runtime.totalMemory() - runtime.freeMemory())
            }
            sampledPeakNativeHeapBytes.updateAndGet {
                current -> maxOf(current, Debug.getNativeHeapAllocatedSize())
            }
        }
        return MemorySnapshot(
            javaHeapBeforeBytes = javaHeapBeforeBytes,
            sampledPeakJavaHeapBytes = sampledPeakJavaHeapBytes.get(),
            nativeHeapBeforeBytes = nativeHeapBeforeBytes,
            sampledPeakNativeHeapBytes = sampledPeakNativeHeapBytes.get()
        )
    }

    private data class MemorySnapshot(
        val javaHeapBeforeBytes: Long,
        val sampledPeakJavaHeapBytes: Long,
        val nativeHeapBeforeBytes: Long,
        val sampledPeakNativeHeapBytes: Long
    )

}
