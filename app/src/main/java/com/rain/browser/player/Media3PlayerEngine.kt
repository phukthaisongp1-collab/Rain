package com.rain.browser.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import java.io.File
import java.util.Locale
import com.rain.browser.downloads.HlsHttpClient

/**
 * Media3 playback engine behind RAIN's existing PlayerEngine abstraction.
 * It is shared by online and offline playback through RainPlayerView.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class Media3PlayerEngine(
    context: Context,
    surface: Surface,
    source: String,
    mimeType: String? = null,
    private val onPrepared: () -> Unit,
    private val onCompleted: () -> Unit,
    private val onFailure: (String) -> Unit,
    private val onBuffering: (Boolean) -> Unit = {},
    private val onPlaybackStarted: () -> Unit = {},
    requestHeaders: Map<String, String> = emptyMap()
) : PlayerEngine {
    private data class TrackSelectionEntry(
        val groupIndex: Int,
        val trackIndex: Int,
        val type: Int
    )

    private val trackSelector = DefaultTrackSelector(context.applicationContext)
    private val renderersFactory = DefaultRenderersFactory(context.applicationContext)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
    private val loadControl = DefaultLoadControl.Builder()
        // Allow useful ahead-buffering while respecting Media3's track-based memory target.
        .setBufferDurationsMs(
            MIN_BUFFER_DURATION_MS,
            MAX_BUFFER_DURATION_MS,
            BUFFER_FOR_PLAYBACK_MS,
            BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
        )
        .setPrioritizeTimeOverSizeThresholds(false)
        .build()
    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext, renderersFactory)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(
                DefaultDataSource.Factory(
                    context.applicationContext,
                    HlsHttpClient.media3DataSourceFactory(requestHeaders)
                ),
                DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
            )
        )
        .build()
    private val trackEntries = mutableMapOf<Int, TrackSelectionEntry>()
    private var prepared = false
    private var failed = false
    private var released = false
    private var selectedVideoOverride: TrackSelectionEntry? = null
    private var playbackEvidenceDelivered = false
    private val evidenceHandler = Handler(Looper.getMainLooper())
    private val audioProgressEvidence = object : Runnable {
        override fun run() {
            if (released || failed || playbackEvidenceDelivered || !player.isPlaying) return
            if (player.currentTracks.groups.none { it.type == C.TRACK_TYPE_VIDEO }) {
                if (player.currentPosition > 0L) {
                    deliverPlaybackEvidence()
                } else {
                    evidenceHandler.postDelayed(this, AUDIO_PROGRESS_EVIDENCE_POLL_MS)
                }
            }
        }
    }

    init {
        player.setVideoSurface(surface)
        player.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (!released && !failed) deliverPlaybackEvidence()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (released || failed || playbackEvidenceDelivered) return
                evidenceHandler.removeCallbacks(audioProgressEvidence)
                if (isPlaying && player.currentTracks.groups.none { it.type == C.TRACK_TYPE_VIDEO }) {
                    evidenceHandler.postDelayed(audioProgressEvidence, AUDIO_PROGRESS_EVIDENCE_DELAY_MS)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (released || failed) return
                when (playbackState) {
                    Player.STATE_BUFFERING -> onBuffering(true)
                    Player.STATE_READY -> {
                        onBuffering(false)
                        if (!prepared) {
                            prepared = true
                            onPrepared()
                        }
                    }
                    Player.STATE_ENDED -> onCompleted()
                    Player.STATE_IDLE -> onBuffering(false)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (released || failed) return
                failed = true
                evidenceHandler.removeCallbacks(audioProgressEvidence)
                onBuffering(false)
                onFailure(error.errorCodeName.ifBlank { error.message ?: "Playback failed." })
            }
        })

        val uri = source.toMediaUri()
        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .apply {
                if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
            }
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
    }

    private fun deliverPlaybackEvidence() {
        if (playbackEvidenceDelivered || released || failed) return
        playbackEvidenceDelivered = true
        evidenceHandler.removeCallbacks(audioProgressEvidence)
        onPlaybackStarted()
    }

    override fun play() {
        if (!released && !failed) player.play()
    }

    override fun pause() {
        if (!released) player.pause()
    }

    override fun seekTo(positionMs: Long) {
        if (released || failed) return
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it >= 0L } ?: Long.MAX_VALUE
        player.seekTo(positionMs.coerceIn(0L, duration))
    }

    override fun setSpeed(speed: Float) {
        require(speed.isFinite() && speed in 0.25f..4f) { "Unsupported playback speed." }
        if (!released && !failed) player.setPlaybackSpeed(speed)
    }

    override fun setVideoScalingMode(mode: Int) {
        if (!released && !failed) player.setVideoScalingMode(mode)
    }

    override fun tracks(): List<PlayerTrack> {
        if (released || failed) return emptyList()
        trackEntries.clear()
        val result = mutableListOf<PlayerTrack>()
        var id = 0
        player.currentTracks.groups.forEachIndexed { groupIndex, group ->
            val type = group.type
            if (type != C.TRACK_TYPE_VIDEO && type != C.TRACK_TYPE_AUDIO && type != C.TRACK_TYPE_TEXT) {
                return@forEachIndexed
            }
            for (trackIndex in 0 until group.length) {
                if (!group.isTrackSupported(trackIndex)) continue
                val format = group.getTrackFormat(trackIndex)
                val language = format.language?.takeIf { it.isNotBlank() } ?: "und"
                val label = when (type) {
                    C.TRACK_TYPE_VIDEO -> {
                        val resolution = if (format.height > 0) "${format.height}p" else "Video"
                        val bitrate = format.bitrate.takeIf { it > 0 }?.let { " · ${it / 1_000} kbps" }.orEmpty()
                        "$resolution$bitrate"
                    }
                    C.TRACK_TYPE_AUDIO -> "เสียง · ${languageLabel(language)}"
                    C.TRACK_TYPE_TEXT -> "คำบรรยาย · ${languageLabel(language)}"
                    else -> "Track · ${languageLabel(language)}"
                }
                val entry = TrackSelectionEntry(groupIndex, trackIndex, type)
                val selected = if (type == C.TRACK_TYPE_VIDEO) {
                    selectedVideoOverride == entry
                } else {
                    group.isTrackSelected(trackIndex)
                }
                trackEntries[id] = entry
                result += PlayerTrack(
                    index = id,
                    type = type,
                    language = language,
                    label = label,
                    selected = selected,
                    groupIndex = groupIndex,
                    trackIndex = trackIndex
                )
                id += 1
            }
        }
        return result
    }

    override fun selectTrack(index: Int) {
        if (released || failed) return
        val entry = trackEntries[index] ?: return
        val group = player.currentTracks.groups.getOrNull(entry.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, entry.trackIndex)
        if (entry.type == C.TRACK_TYPE_VIDEO) selectedVideoOverride = entry
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(entry.type)
            .setTrackTypeDisabled(entry.type, false)
            .addOverride(override)
            .build()
    }

    override fun deselectTrack(index: Int) {
        if (released || failed) return
        val entry = trackEntries[index] ?: return
        if (entry.type == C.TRACK_TYPE_TEXT) {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
        } else if (entry.type == C.TRACK_TYPE_VIDEO) {
            setAutoVideoQuality()
        }
    }

    override fun selectedTrack(type: Int): Int? =
        tracks().firstOrNull { it.type == type && it.selected }?.index

    override fun setAutoVideoQuality() {
        if (released || failed) return
        selectedVideoOverride = null
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .build()
    }

    override fun isAutoVideoQuality(): Boolean = selectedVideoOverride == null

    override fun isSeekable(): Boolean = !released && !failed && player.isCurrentMediaItemSeekable

    override fun isLiveStream(): Boolean = !released && !failed && player.isCurrentMediaItemLive

    override fun position(): Long =
        if (released || player.currentPosition == C.TIME_UNSET) 0L else player.currentPosition.coerceAtLeast(0L)

    override fun duration(): Long =
        if (released || player.duration == C.TIME_UNSET) 0L else player.duration.coerceAtLeast(0L)

    override fun bufferedPosition(): Long =
        if (released || failed || player.bufferedPosition == C.TIME_UNSET) {
            position()
        } else {
            player.bufferedPosition.coerceAtLeast(position())
        }

    override fun isPlaying(): Boolean = !released && player.isPlaying

    override fun release() {
        if (released) return
        released = true
        evidenceHandler.removeCallbacksAndMessages(null)
        trackEntries.clear()
        player.clearVideoSurface()
        player.release()
    }

    private fun languageLabel(language: String): String =
        if (language == "und") "ไม่ระบุภาษา"
        else Locale.forLanguageTag(language).getDisplayLanguage(Locale.forLanguageTag("th"))
            .ifBlank { language }

    companion object {
        private const val MIN_BUFFER_DURATION_MS = 30_000
        private const val MAX_BUFFER_DURATION_MS = 120_000
        private const val BUFFER_FOR_PLAYBACK_MS = 1_000
        private const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 5_000
        private const val AUDIO_PROGRESS_EVIDENCE_DELAY_MS = 300L
        private const val AUDIO_PROGRESS_EVIDENCE_POLL_MS = 250L
    }

    private fun String.toMediaUri(): Uri {
        val parsed = Uri.parse(this)
        return if (parsed.scheme.isNullOrBlank()) Uri.fromFile(File(this)) else parsed
    }
}
