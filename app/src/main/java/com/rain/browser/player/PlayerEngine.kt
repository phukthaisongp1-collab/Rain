package com.rain.browser.player

data class PlayerTrack(val index: Int, val type: Int, val language: String, val label: String)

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
    fun position(): Long
    fun duration(): Long
    fun isPlaying(): Boolean
    fun release()
}