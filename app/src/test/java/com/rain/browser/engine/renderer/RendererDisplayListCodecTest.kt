package com.rain.browser.engine.renderer

import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RendererDisplayListCodecTest {
    @Test
    fun encodeDecodePreservesDisplayListAndRenderedPixels() {
        val displayList = DisplayList.Builder()
            .setClip(RasterRect(0, 0, 2, 2))
            .fillRect(RasterRect(0, 0, 2, 1), RgbaColor(20, 40, 60))
            .fillRect(RasterRect(0, 1, 2, 2), RgbaColor(100, 120, 140, 128))
            .clearClip()
            .build()

        val payload = RendererDisplayListCodec.encode(2, 2, displayList)
        val decoded = RendererDisplayListCodec.decode(payload)
        val rasterizer = CpuSoftwareRasterizer()

        assertEquals(2, decoded.width)
        assertEquals(2, decoded.height)
        assertEquals(
            rasterizer.rasterize(2, 2, displayList),
            rasterizer.rasterize(decoded.width, decoded.height, decoded.displayList)
        )
    }

    @Test
    fun decoderRejectsTruncatedAndTrailingPayloads() {
        assertThrows(IllegalArgumentException::class.java) {
            RendererDisplayListCodec.decode(byteArrayOf(0, 0, 0))
        }

        val validEmpty = RendererDisplayListCodec.encode(
            1,
            1,
            DisplayList.Builder().build()
        )
        assertThrows(IllegalArgumentException::class.java) {
            RendererDisplayListCodec.decode(validEmpty + byteArrayOf(1))
        }
    }

    @Test
    fun decoderRejectsUnknownCommandsAndOversizedCommandCount() {
        val unknownCommand = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
            .putInt(1).putInt(1).putInt(1).putInt(99).array()
        assertThrows(IllegalArgumentException::class.java) {
            RendererDisplayListCodec.decode(unknownCommand)
        }

        val excessiveCommands = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
            .putInt(1).putInt(1).putInt(RendererDisplayListCodec.MAX_COMMANDS + 1).array()
        assertThrows(IllegalArgumentException::class.java) {
            RendererDisplayListCodec.decode(excessiveCommands)
        }
    }

    @Test
    fun encoderRejectsFrameAndCommandBounds() {
        assertThrows(IllegalArgumentException::class.java) {
            RendererDisplayListCodec.encode(0, 1, DisplayList.Builder().build())
        }
        assertThrows(IllegalArgumentException::class.java) {
            RendererDisplayListCodec.encode(4096, 4096, DisplayList.Builder().build())
        }

        assertThrows(IllegalArgumentException::class.java) {
            val builder = DisplayList.Builder()
            repeat(RendererDisplayListCodec.MAX_COMMANDS + 1) {
                builder.clearClip()
            }
            RendererDisplayListCodec.encode(1, 1, builder.build())
        }
    }
}