package com.rain.browser.engine.renderer.singto

import java.util.Collections

/**
 * Backend-neutral drawing instructions. Coordinates are integer device pixels and rectangles
 * use exclusive right/bottom edges.
 */
sealed interface RasterCommand {
    data class FillRect(
        val rect: RasterRect,
        val color: RgbaColor
    ) : RasterCommand

    /** Replaces the active clip; the supplied rectangle is intersected with the surface bounds. */
    data class SetClip(val rect: RasterRect) : RasterCommand

    /** Restores clipping to the full surface. */
    data object ClearClip : RasterCommand
}

class DisplayList private constructor(
    commands: List<RasterCommand>
) {
    val commands: List<RasterCommand> = Collections.unmodifiableList(commands.toList())

    class Builder {
        private val commands = mutableListOf<RasterCommand>()

        fun fillRect(rect: RasterRect, color: RgbaColor): Builder = apply {
            commands += RasterCommand.FillRect(rect, color)
        }

        fun setClip(rect: RasterRect): Builder = apply {
            commands += RasterCommand.SetClip(rect)
        }

        fun clearClip(): Builder = apply {
            commands += RasterCommand.ClearClip
        }

        fun build(): DisplayList = DisplayList(commands)
    }
}
