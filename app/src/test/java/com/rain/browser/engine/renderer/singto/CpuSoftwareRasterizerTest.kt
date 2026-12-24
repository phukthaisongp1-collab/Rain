package com.rain.browser.engine.renderer.singto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CpuSoftwareRasterizerTest {
    private val rasterizer = CpuSoftwareRasterizer()

    @Test
    fun solidRectangleProducesExactRgba8888Pixels() {
        val frame = rasterizer.rasterize(
            width = 3,
            height = 2,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(1, 0, 3, 2), RgbaColor(12, 34, 56))
                .build()
        )

        assertEquals(12, frame.pixelAt(1, 0)[0])
        assertEquals(34, frame.pixelAt(1, 0)[1])
        assertEquals(56, frame.pixelAt(1, 0)[2])
        assertEquals(255, frame.pixelAt(1, 0)[3])
        assertArrayEquals(intArrayOf(0, 0, 0, 0), frame.pixelAt(0, 0))
        assertArrayEquals(intArrayOf(12, 34, 56, 255), frame.pixelAt(2, 1))
        assertEquals(24L, frame.byteLength)
    }

    @Test
    fun clippingRestrictsDrawingToActiveClipRectangle() {
        val frame = rasterizer.rasterize(
            width = 4,
            height = 3,
            displayList = DisplayList.Builder()
                .setClip(RasterRect(1, 1, 3, 3))
                .fillRect(RasterRect(0, 0, 4, 3), RgbaColor(255, 0, 0))
                .build()
        )

        assertArrayEquals(intArrayOf(0, 0, 0, 0), frame.pixelAt(0, 1))
        assertArrayEquals(intArrayOf(255, 0, 0, 255), frame.pixelAt(1, 1))
        assertArrayEquals(intArrayOf(255, 0, 0, 255), frame.pixelAt(2, 2))
        assertArrayEquals(intArrayOf(0, 0, 0, 0), frame.pixelAt(3, 2))
    }

    @Test
    fun clearClipRestoresFullSurfaceBounds() {
        val frame = rasterizer.rasterize(
            width = 2,
            height = 1,
            displayList = DisplayList.Builder()
                .setClip(RasterRect(0, 0, 1, 1))
                .clearClip()
                .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(1, 2, 3))
                .build()
        )

        assertArrayEquals(intArrayOf(1, 2, 3, 255), frame.pixelAt(1, 0))
    }

    @Test
    fun alphaBlendingUsesDeterministicPremultipliedIntegerMath() {
        val frame = rasterizer.rasterize(
            width = 1,
            height = 1,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(0, 0, 255))
                .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(255, 0, 0, 128))
                .build()
        )

        assertArrayEquals(intArrayOf(128, 0, 127, 255), frame.pixelAt(0, 0))
    }

    @Test
    fun drawingOutsideSurfaceDoesNotWritePixels() {
        val frame = rasterizer.rasterize(
            width = 2,
            height = 2,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(-5, -5, -1, -1), RgbaColor(255, 255, 255))
                .build()
        )

        assertArrayEquals(intArrayOf(0, 0, 0, 0), frame.pixelAt(0, 0))
        assertArrayEquals(intArrayOf(0, 0, 0, 0), frame.pixelAt(1, 1))
    }

    @Test
    fun frameReturnsDefensivePixelCopies() {
        val frame = rasterizer.rasterize(
            width = 1,
            height = 1,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(10, 20, 30))
                .build()
        )
        val pixels = frame.copyPixels()
        pixels.fill(0)

        assertArrayEquals(intArrayOf(10, 20, 30, 255), frame.pixelAt(0, 0))
    }

    @Test
    fun invalidDimensionsAndOversizedFramesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            rasterizer.rasterize(0, 1, DisplayList.Builder().build())
        }
        assertThrows(IllegalArgumentException::class.java) {
            rasterizer.rasterize(4097, 1, DisplayList.Builder().build())
        }
        assertThrows(IllegalArgumentException::class.java) {
            rasterizer.rasterize(4096, 4096, DisplayList.Builder().build())
        }
    }

    @Test
    fun outputMatchesGoldenPixelBufferExactly() {
        val frame = rasterizer.rasterize(
            width = 2,
            height = 1,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(10, 20, 30))
                .fillRect(RasterRect(1, 0, 2, 1), RgbaColor(40, 50, 60))
                .build()
        )

        val golden = byteArrayOf(
            10, 20, 30, 0xff.toByte(),
            40, 50, 60, 0xff.toByte()
        )
        assertArrayEquals(golden, frame.copyPixels())
    }

    @Test
    fun displayListCommandsCannotBeMutatedAfterBuild() {
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(1, 2, 3))
            .build()

        assertThrows(UnsupportedOperationException::class.java) {
            (displayList.commands as MutableList<RasterCommand>).clear()
        }
    }

    @Test
    fun frameEqualityComparesPixelContent() {
        val displayList = DisplayList.Builder()
            .fillRect(RasterRect(0, 0, 1, 1), RgbaColor(5, 6, 7))
            .build()

        val first = rasterizer.rasterize(1, 1, displayList)
        val second = rasterizer.rasterize(1, 1, displayList)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, rasterizer.rasterize(1, 1, DisplayList.Builder().build()))
    }

    @Test
    fun argbOverlayCompositesIntoThePrivateFrameAndPreservesPixelsOutsideItsRegion() {
        val frame = rasterizer.rasterize(
            width = 2,
            height = 1,
            displayList = DisplayList.Builder()
                .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(0, 0, 255))
                .build()
        )

        frame.compositeArgbOverlay(
            left = 1,
            top = 0,
            overlayWidth = 1,
            overlayHeight = 1,
            overlayPixels = intArrayOf(0x80FF0000.toInt())
        )

        assertArrayEquals(intArrayOf(0, 0, 255, 255), frame.pixelAt(0, 0))
        assertArrayEquals(intArrayOf(128, 0, 127, 255), frame.pixelAt(1, 0))
    }

    @Test
    fun argbOverlayRejectsInvalidBoundsAndPixelCounts() {
        val frame = rasterizer.rasterize(
            width = 2,
            height = 1,
            displayList = DisplayList.Builder().build()
        )

        assertThrows(IllegalArgumentException::class.java) {
            frame.compositeArgbOverlay(
                left = 1,
                top = 0,
                overlayWidth = 2,
                overlayHeight = 1,
                overlayPixels = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            frame.compositeArgbOverlay(
                left = 0,
                top = 0,
                overlayWidth = 2,
                overlayHeight = 1,
                overlayPixels = intArrayOf(0xFFFFFFFF.toInt())
            )
        }
    }



    @Test
    fun argbOverlayAcceptsAReusableBufferWithUnusedTrailingPixels() {
        val frame = rasterizer.rasterize(
            width = 2,
            height = 1,
            displayList = DisplayList.Builder().build()
        )

        frame.compositeArgbOverlay(
            left = 0,
            top = 0,
            overlayWidth = 2,
            overlayHeight = 1,
            overlayPixels = intArrayOf(
                0xFFFF0000.toInt(),
                0xFF00FF00.toInt(),
                0xFF0000FF.toInt()
            )
        )

        assertArrayEquals(intArrayOf(255, 0, 0, 255), frame.pixelAt(0, 0))
        assertArrayEquals(intArrayOf(0, 255, 0, 255), frame.pixelAt(1, 0))
    }


}