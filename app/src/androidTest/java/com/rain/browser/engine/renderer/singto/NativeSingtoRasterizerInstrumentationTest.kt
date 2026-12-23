package com.rain.browser.engine.renderer.singto

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.nio.ByteBuffer
import java.nio.ByteOrder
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

        val frame = B5PageRenderer(nativeRasterizer).render(layout)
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
    fun nativeRuntimeRejectsFramesAboveThirtyTwoMiB() {
        val oversizedFrame = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
            .putInt(4096).putInt(4096).putInt(0).array()

        assertThrows(IllegalArgumentException::class.java) {
            NativeSingtoRuntime.create().nativeRasterize(oversizedFrame)
        }
    }

    @Test
    fun nativeRuntimeAcceptsExactlyThirtyTwoMiBFrame() {
        val frame = nativeRasterizer.rasterize(
            width = 4096,
            height = 2048,
            displayList = DisplayList.Builder().build()
        )

        assertEquals(32L * 1024L * 1024L, frame.byteLength)
        assertArrayEquals(intArrayOf(0, 0, 0, 0), frame.pixelAt(4095, 2047))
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

        val samples = LongArray(50) {
            val startedAt = SystemClock.elapsedRealtimeNanos()
            nativeRasterizer.rasterize(512, 512, displayList)
            SystemClock.elapsedRealtimeNanos() - startedAt
        }.sorted()

        val p50Nanos = samples[24]
        val p95Nanos = samples[47]
        Log.i(
            "SingtoNativePerf",
            "size=512x512;commands=5;iterations=50;p50_ns=$p50Nanos;p95_ns=$p95Nanos;budget_p95_ns=50000000"
        )
        assertTrue(
            "512x512 native geometry p95 exceeded 50 ms: $p95Nanos ns",
            p95Nanos <= 50_000_000L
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
}
