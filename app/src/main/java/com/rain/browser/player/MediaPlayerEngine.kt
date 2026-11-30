package com.rain.browser.player

import android.media.MediaPlayer
import android.view.Surface

/** Shared native engine for RAIN-managed local files and public online media URLs. */
@androidx.media3.common.util.UnstableApi
class MediaPlayerEngine(
    surface: Surface,
    source: String,
    private val onPrepared: () -> Unit,
    private val onCompleted: () -> Unit,
    private val onFailure: (String) -> Unit,
    private val onBuffering: (Boolean) -> Unit = {}
) : PlayerEngine {
    private var mediaPlayer: MediaPlayer? = MediaPlayer().apply {
        setAudioAttributes(android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE).build())
        setSurface(surface)
        setOnPreparedListener { onPrepared() }
        setOnCompletionListener { onCompleted() }
        setOnInfoListener { _, what, _ ->
            when (what) {
                MediaPlayer.MEDIA_INFO_BUFFERING_START -> onBuffering(true)
                MediaPlayer.MEDIA_INFO_BUFFERING_END -> onBuffering(false)
            }
            true
        }
        setOnErrorListener { _, what, extra ->
            onFailure("MediaPlayer error ($what/$extra)")
            true
        }
        setDataSource(source)
        prepareAsync()
    }

    override fun play() { mediaPlayer?.let { if (!it.isPlaying) it.start() } }
    override fun pause() { mediaPlayer?.let { if (it.isPlaying) it.pause() } }
    override fun seekTo(positionMs: Long) {
        mediaPlayer?.let { it.seekTo(positionMs.coerceIn(0L, it.duration.toLong()), MediaPlayer.SEEK_CLOSEST) }
    }
    override fun setSpeed(speed: Float) {
        mediaPlayer?.let { it.playbackParams = it.playbackParams.setSpeed(speed) }
    }
    override fun setVideoScalingMode(mode: Int) { mediaPlayer?.setVideoScalingMode(mode) }
    override fun tracks(): List<PlayerTrack> = runCatching {
        mediaPlayer?.trackInfo.orEmpty().mapIndexed { index, info ->
            val language = info.language.orEmpty().ifBlank { "und" }
            val videoDimensions = if (info.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_VIDEO) {
                runCatching {
                    val format = info.format
                    val width = format.getInteger(android.media.MediaFormat.KEY_WIDTH)
                    val height = format.getInteger(android.media.MediaFormat.KEY_HEIGHT)
                    if (width > 0 && height > 0) "${width}×${height}" else null
                }.getOrNull()
            } else null
            val label = when (info.trackType) {
                MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_VIDEO ->
                    "วิดีโอ · ${videoDimensions ?: language}"
                MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO -> "เสียง · $language"
                MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE,
                MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_TIMEDTEXT -> "คำบรรยาย · $language"
                else -> "แทร็ก · $language"
            }
            PlayerTrack(index, info.trackType, language, label)
        }
    }.getOrDefault(emptyList())
    override fun selectTrack(index: Int) { mediaPlayer?.selectTrack(index) }
    override fun deselectTrack(index: Int) { mediaPlayer?.deselectTrack(index) }
    override fun selectedTrack(type: Int): Int? =
        mediaPlayer?.getSelectedTrack(type)?.takeIf { it >= 0 }
    override fun position(): Long = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
    override fun duration(): Long = runCatching { mediaPlayer?.duration?.toLong() ?: 0L }.getOrDefault(0L)
    override fun isPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
    override fun release() {
        mediaPlayer?.runCatching {
            setOnPreparedListener(null)
            setOnCompletionListener(null)
            setOnInfoListener(null)
            setOnErrorListener(null)
            release()
        }
        mediaPlayer = null
    }
}