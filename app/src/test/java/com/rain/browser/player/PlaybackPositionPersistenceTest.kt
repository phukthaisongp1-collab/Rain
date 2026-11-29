package com.rain.browser.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackPositionPersistenceTest {
    @Test
    fun keepsPositionWhilePlaybackIsNotComplete() {
        assertEquals(12_500L, normalizePersistedPlaybackPosition(12_500L, 60_000L))
    }

    @Test
    fun resetsPositionWhenPlaybackReachesDuration() {
        assertEquals(0L, normalizePersistedPlaybackPosition(60_000L, 60_000L))
    }

    @Test
    fun resetsPositionWhenPlaybackMovesPastDuration() {
        assertEquals(0L, normalizePersistedPlaybackPosition(60_500L, 60_000L))
    }

    @Test
    fun preservesPositionWhenDurationIsUnavailable() {
        assertEquals(12_500L, normalizePersistedPlaybackPosition(12_500L, 0L))
    }

    @Test
    fun clampsNegativePositionToZero() {
        assertEquals(0L, normalizePersistedPlaybackPosition(-1L, 60_000L))
    }
}
