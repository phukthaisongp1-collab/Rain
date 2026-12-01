package com.rain.browser.player

import androidx.media3.common.C

internal fun playerTimelineProgress(positionMs: Long, durationMs: Long, max: Int = 1000): Int {
    if (durationMs <= 0L || max <= 0) return 0
    return (positionMs.coerceIn(0L, durationMs).toDouble() * max / durationMs).toInt()
}

internal fun playerBufferedTimelineProgress(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    max: Int = 1000
): Int {
    if (durationMs <= 0L || max <= 0) return 0
    val position = positionMs.coerceIn(0L, durationMs)
    val buffered = bufferedPositionMs.coerceIn(position, durationMs)
    return (buffered.toDouble() * max / durationMs).toInt()
}

data class PlayerTrack(
    val index: Int,
    val type: Int,
    val language: String,
    val label: String,
    val selected: Boolean = false,
    val groupIndex: Int = -1,
    val trackIndex: Int = -1
)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
interface PlayerEngine {
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setSpeed(speed: Float)
    fun setVideoScalingMode(mode: Int)
    fun tracks(): List<PlayerTrack>
    fun selectTrack(index: Int)
    fun deselectTrack(index: Int)
    fun selectedTrack(type: Int): Int?
    fun setAutoVideoQuality() = Unit
    fun isAutoVideoQuality(): Boolean = true
    fun isSeekable(): Boolean = true
    fun isLiveStream(): Boolean = false
    fun position(): Long
    fun duration(): Long
    /** Furthest media position currently buffered by the engine, in milliseconds. */
    fun bufferedPosition(): Long = position()
    fun isPlaying(): Boolean
    fun release()

    companion object {
        const val TRACK_TYPE_AUDIO = C.TRACK_TYPE_AUDIO
        const val TRACK_TYPE_VIDEO = C.TRACK_TYPE_VIDEO
        const val TRACK_TYPE_TEXT = C.TRACK_TYPE_TEXT
    }
}
