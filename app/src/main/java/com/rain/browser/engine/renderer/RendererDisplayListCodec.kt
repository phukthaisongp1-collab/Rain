package com.rain.browser.engine.renderer

import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterCommand
import com.rain.browser.engine.renderer.singto.RasterRect
import com.rain.browser.engine.renderer.singto.RgbaColor
import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class RendererDisplayListRequest(
    val width: Int,
    val height: Int,
    val displayList: DisplayList
)

/**
 * Small, versioned-by-RendererProtocol binary codec for bounded SINGTO display-list requests.
 * Large pixel data is never placed in the Messenger payload.
 */
object RendererDisplayListCodec {
    const val MAX_COMMANDS = DisplayList.MAX_COMMANDS

    private const val HEADER_BYTES = 12
    private const val COMMAND_FILL_RECT = 1
    private const val COMMAND_SET_CLIP = 2
    private const val COMMAND_CLEAR_CLIP = 3
    private const val RECT_BYTES = 16
    private const val COLOR_BYTES = 16

    fun encode(width: Int, height: Int, displayList: DisplayList): ByteArray {
        validateDimensions(width, height)
        require(displayList.commands.size <= MAX_COMMANDS) {
            "Display list exceeds the command limit"
        }

        var size = HEADER_BYTES
        displayList.commands.forEach { command ->
            size = Math.addExact(
                size,
                when (command) {
                    is RasterCommand.FillRect -> 4 + RECT_BYTES + COLOR_BYTES
                    is RasterCommand.SetClip -> 4 + RECT_BYTES
                    RasterCommand.ClearClip -> 4
                }
            )
        }
        require(size <= RendererProtocol.MAX_PAYLOAD_BYTES) {
            "Display list payload exceeds the Renderer protocol limit"
        }

        val buffer = ByteBuffer.allocate(size).order(ByteOrder.BIG_ENDIAN)
        buffer.putInt(width)
        buffer.putInt(height)
        buffer.putInt(displayList.commands.size)
        displayList.commands.forEach { command ->
            when (command) {
                is RasterCommand.FillRect -> {
                    buffer.putInt(COMMAND_FILL_RECT)
                    putRect(buffer, command.rect)
                    buffer.putInt(command.color.red)
                    buffer.putInt(command.color.green)
                    buffer.putInt(command.color.blue)
                    buffer.putInt(command.color.alpha)
                }
                is RasterCommand.SetClip -> {
                    buffer.putInt(COMMAND_SET_CLIP)
                    putRect(buffer, command.rect)
                }
                RasterCommand.ClearClip -> buffer.putInt(COMMAND_CLEAR_CLIP)
            }
        }
        return buffer.array()
    }

    fun decode(payload: ByteArray): RendererDisplayListRequest {
        require(payload.size in HEADER_BYTES..RendererProtocol.MAX_PAYLOAD_BYTES) {
            "Invalid Renderer display-list payload length"
        }
        val buffer = ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN)
        try {
            val width = buffer.int
            val height = buffer.int
            validateDimensions(width, height)

            val commandCount = buffer.int
            require(commandCount in 0..MAX_COMMANDS) {
                "Display list exceeds the command limit"
            }

            val builder = DisplayList.Builder()
            repeat(commandCount) {
                require(buffer.remaining() >= 4) { "Truncated display-list command" }
                when (val commandType = buffer.int) {
                    COMMAND_FILL_RECT -> {
                        require(buffer.remaining() >= RECT_BYTES + COLOR_BYTES) {
                            "Truncated fill-rectangle command"
                        }
                        val rect = readRect(buffer)
                        val color = RgbaColor(
                            red = buffer.int,
                            green = buffer.int,
                            blue = buffer.int,
                            alpha = buffer.int
                        )
                        builder.fillRect(rect, color)
                    }
                    COMMAND_SET_CLIP -> {
                        require(buffer.remaining() >= RECT_BYTES) {
                            "Truncated clip command"
                        }
                        builder.setClip(readRect(buffer))
                    }
                    COMMAND_CLEAR_CLIP -> builder.clearClip()
                    else -> throw IllegalArgumentException(
                        "Unknown display-list command: $commandType"
                    )
                }
            }
            require(!buffer.hasRemaining()) { "Trailing bytes in display-list payload" }
            return RendererDisplayListRequest(width, height, builder.build())
        } catch (error: BufferUnderflowException) {
            throw IllegalArgumentException("Truncated Renderer display-list payload", error)
        }
    }

    private fun validateDimensions(width: Int, height: Int) {
        require(width in 1..RendererFrameEnvelope.MAX_FRAME_DIMENSION) {
            "Invalid frame width"
        }
        require(height in 1..RendererFrameEnvelope.MAX_FRAME_DIMENSION) {
            "Invalid frame height"
        }
        val byteLength = width.toLong() * height.toLong() * 4L
        require(byteLength <= RendererFrameEnvelope.MAX_FRAME_BYTES) {
            "Requested frame exceeds the frame byte limit"
        }
    }

    private fun putRect(buffer: ByteBuffer, rect: RasterRect) {
        buffer.putInt(rect.left)
        buffer.putInt(rect.top)
        buffer.putInt(rect.right)
        buffer.putInt(rect.bottom)
    }

    private fun readRect(buffer: ByteBuffer): RasterRect =
        RasterRect(buffer.int, buffer.int, buffer.int, buffer.int)
}