package com.rain.browser.player

import androidx.media3.common.C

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
    fun isPlaying(): Boolean
    fun release()

    companion object {
        const val TRACK_TYPE_AUDIO = C.TRACK_TYPE_AUDIO
        const val TRACK_TYPE_VIDEO = C.TRACK_TYPE_VIDEO
        const val TRACK_TYPE_TEXT = C.TRACK_TYPE_TEXT
    }
}
