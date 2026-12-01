package com.rain.browser.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerTimelineProgressTest {

    @Test
    fun playedProgressUsesTheCurrentPlaybackPosition() {
        assertEquals(250, playerTimelineProgress(25_000L, 100_000L))
    }

    @Test
    fun bufferedProgressCanAdvanceBeyondPlayedPosition() {
        assertEquals(
            700,
            playerBufferedTimelineProgress(
                positionMs = 25_000L,
                bufferedPositionMs = 70_000L,
                durationMs = 100_000L
            )
        )
    }

    @Test
    fun bufferedProgressNeverMovesBehindPlayedPosition() {
        assertEquals(
            450,
            playerBufferedTimelineProgress(
                positionMs = 45_000L,
                bufferedPositionMs = 20_000L,
                durationMs = 100_000L
            )
        )
    }

    @Test
    fun timelineProgressIsClampedToTheDuration() {
        assertEquals(1000, playerTimelineProgress(150_000L, 100_000L))
        assertEquals(
            1000,
            playerBufferedTimelineProgress(90_000L, 150_000L, 100_000L)
        )
    }

    @Test
    fun largeLongDurationsDoNotOverflowProgressMath() {
        assertEquals(
            500,
            playerTimelineProgress(Long.MAX_VALUE / 2L, Long.MAX_VALUE)
        )
        assertEquals(
            750,
            playerBufferedTimelineProgress(
                Long.MAX_VALUE / 2L,
                Long.MAX_VALUE - Long.MAX_VALUE / 4L,
                Long.MAX_VALUE
            )
        )
    }

    @Test
    fun unknownDurationDoesNotShowInventedProgress() {
        assertEquals(0, playerTimelineProgress(10_000L, 0L))
        assertEquals(0, playerBufferedTimelineProgress(10_000L, 20_000L, 0L))
    }
}
