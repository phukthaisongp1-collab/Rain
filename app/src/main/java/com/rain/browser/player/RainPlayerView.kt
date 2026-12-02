package com.rain.browser.player

import android.app.Activity
import com.rain.browser.RainAlertDialogBuilder
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.os.Handler
import android.os.Build
import android.os.Looper
import android.util.AttributeSet
import android.util.LruCache
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ProgressBar
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import androidx.media3.common.C
import kotlin.math.abs

internal fun normalizePersistedPlaybackPosition(positionMs: Long, durationMs: Long): Long {
    val safePosition = positionMs.coerceAtLeast(0L)
    return if (durationMs > 0L && safePosition >= durationMs) 0L else safePosition
}


/** One reusable RAIN player UI for both website playback and offline library videos. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class RainPlayerView(
    private val host: Activity,
    private val source: String,
    private val mimeType: String? = null,
    title: String,
    private val startPositionMs: Long = 0L,
    private val onClose: () -> Unit,
    private val onPositionChanged: (Long) -> Unit = {},
    private val onCompleted: () -> Unit = {},
    private val onFullscreenChanged: (Boolean) -> Unit = {},
    private val onPipRequested: () -> Unit = {},
    private val onPlaybackError: (String) -> Unit = {},
    private val onPlaybackPrepared: () -> Unit = {},
    private val onPlaybackStarted: () -> Unit = {},
    private val requestHeaders: Map<String, String> = emptyMap()
) : FrameLayout(host), SurfaceHolder.Callback {

    private val handler = Handler(Looper.getMainLooper())
    private val previewExecutor = Executors.newSingleThreadExecutor()
    private val previewToken = AtomicInteger()
    private val previewCache = object : LruCache<Long, android.graphics.Bitmap>(2 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: android.graphics.Bitmap) = value.byteCount
    }
    private val audio = host.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var engine: PlayerEngine? = null
    private var engineGeneration = 0
    private var pendingPositionMs = startPositionMs
    private var shouldPlayWhenReady = true
    private lateinit var surface: SurfaceView
    private lateinit var controls: FrameLayout
    private lateinit var seek: SeekBar
    private lateinit var elapsed: TextView
    private lateinit var total: TextView
    private lateinit var preview: ImageView
    private lateinit var previewTime: TextView
    private lateinit var message: TextView
    private lateinit var seekIndicator: TextView
    private lateinit var bufferingIndicator: ProgressBar
    private var ready = false
    private var playbackPreparedCallbackDelivered = false
    private var released = false
    private var seeking = false
    private var controlsVisible = true
    private var holding = false
    private var speed = 1f
    private var restoreSpeed = 1f
    private var fill = false
    private var fullscreen = false
    private var volumeBeforeMute = -1
    private var noisyReceiverRegistered = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pausePlayback()
        }
    }
    private var downX = 0f
    private var downY = 0f
    private var verticalGesture = false
    private var horizontalGesture = false
    private var gestureStartPositionMs = 0L
    private var gestureTargetPositionMs = 0L
    private var lastSeekTapAt = 0L
    private var lastSeekSide = 0
    private var lastSeekDelta = 0L
    private val hideTask = Runnable { showControls(false) }
    private val messageTask = Runnable { message.visibility = View.GONE }
    private val ticker = object : Runnable {
        override fun run() {
            if (!released && ready && !seeking) {
                val duration = engine?.duration() ?: 0L
                val position = engine?.position() ?: 0L
                val bufferedPosition = engine?.bufferedPosition() ?: position
                if (duration > 0L && engine?.isSeekable() == true) {
                    seek.isEnabled = true
                    seek.progress = playerTimelineProgress(position, duration)
                    seek.secondaryProgress = playerBufferedTimelineProgress(
                        position,
                        bufferedPosition,
                        duration
                    )
                    elapsed.text = timeText(position)
                    total.text = timeText(duration)
                } else {
                    seek.isEnabled = false
                    seek.progress = 0
                    seek.secondaryProgress = 0
                    elapsed.text = "LIVE"
                    total.text = "LIVE"
                }
            }
            if (!released) handler.postDelayed(this, 500L)
        }
    }
    private val persistTask = object : Runnable {
        override fun run() {
            if (!released && ready) {
                if (engine?.isLiveStream() == true) {
                    onPositionChanged(0L)
                } else {
                    val position = engine?.position() ?: 0L
                    val duration = engine?.duration() ?: 0L
                    onPositionChanged(normalizePersistedPlaybackPosition(position, duration))
                }
            }
            if (!released) handler.postDelayed(this, 5_000L)
        }
    }

    init {
        setBackgroundColor(Color.BLACK)
        buildUi(title)
        surface.holder.addCallback(this)
        requestAudioFocus()
        val noisyFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= 33) {
            host.registerReceiver(noisyReceiver, noisyFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            host.registerReceiver(noisyReceiver, noisyFilter)
        }
        noisyReceiverRegistered = true
        handler.post(ticker)
        handler.postDelayed(persistTask, 5_000L)
    }

    private fun buildUi(title: String) {
        surface = SurfaceView(host)
        addView(surface, LayoutParams(-1, -1))

        controls = FrameLayout(host).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val center = FrameLayout(host)
        val play = imageButton(android.R.drawable.ic_media_play, "เล่นหรือหยุด") { togglePlayback() }
        play.tag = PLAY_TAG
        center.addView(play, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER))
        controls.addView(
            center,
            FrameLayout.LayoutParams(-1, -1).apply {
                topMargin = dp(40)
                bottomMargin = dp(116)
            }
        )

        val top = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xF211142F.toInt(), 0xF2161740.toInt(), 0xF2091028.toInt())
            ).apply {
                setStroke(dp(1), Color.rgb(255, 89, 214))
                cornerRadius = dp(12).toFloat()
            }
        }
        top.addView(
            imageButton(android.R.drawable.ic_menu_close_clear_cancel, "ปิดเครื่องเล่น") { closePlayer() },
            LinearLayout.LayoutParams(dp(48), dp(48))
        )
        top.addView(TextView(host).apply {
            text = title
            textSize = 14f
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = title
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        })
        top.addView(textButton("เต็มจอ") {
            fullscreen = !fullscreen
            onFullscreenChanged(fullscreen)
        }, LinearLayout.LayoutParams(dp(72), dp(48)))
        controls.addView(top, FrameLayout.LayoutParams(-1, dp(56), Gravity.TOP).apply {
            leftMargin = dp(8)
            rightMargin = dp(8)
            topMargin = dp(8)
        })

        val bottom = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xF2161740.toInt(), 0xF2091028.toInt())
            ).apply {
                setStroke(dp(1), Color.rgb(73, 242, 255))
                cornerRadius = dp(12).toFloat()
            }
        }

        val timeline = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        elapsed = timeLabel("00:00")
        total = timeLabel("00:00")
        seek = SeekBar(host).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(244, 63, 94))
            secondaryProgressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(145, 151, 166))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(58, 65, 82))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.rgb(255, 89, 214))
            contentDescription = "แถบเลื่อนตำแหน่งวิดีโอ"
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar?) {
                    seeking = true
                    preview.visibility = View.VISIBLE
                    previewTime.visibility = View.VISIBLE
                }

                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser && ready) {
                        val target = (engine?.duration() ?: 0L) * value / 1000L
                        elapsed.text = timeText(target)
                        previewTime.text = timeText(target)
                        loadPreview(target)
                    }
                }

                override fun onStopTrackingTouch(bar: SeekBar?) {
                    val target = (engine?.duration() ?: 0L) * (bar?.progress ?: 0) / 1000L
                    engine?.seekTo(target)
                    onPositionChanged(if (engine?.isLiveStream() == true) 0L else target)
                    seeking = false
                    preview.visibility = View.GONE
                    previewTime.visibility = View.GONE
                }
            })
        }
        timeline.addView(elapsed)
        timeline.addView(seek)
        timeline.addView(total)
        bottom.addView(timeline, LinearLayout.LayoutParams(-1, dp(48)))

        val actionsScroll = HorizontalScrollView(host).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        val actions = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val actionItems = listOf(
            textButton("−10") { seekBy(-10_000L) },
            textButton("+10") { seekBy(10_000L) },
            textButton("เพิ่มเติม") { showMoreOptions() }
        )
        actionItems.forEach { button ->
            actions.addView(button, LinearLayout.LayoutParams(dp(88), dp(48)).apply {
                marginEnd = dp(6)
            })
        }
        actionsScroll.addView(actions)
        bottom.addView(actionsScroll, LinearLayout.LayoutParams(-1, dp(50)))
        controls.addView(
            bottom,
            FrameLayout.LayoutParams(-1, dp(116), Gravity.BOTTOM).apply {
                leftMargin = dp(8)
                rightMargin = dp(8)
                bottomMargin = dp(8)
            }
        )

        addView(controls, LayoutParams(-1, -1))

        bufferingIndicator = ProgressBar(host).apply {
            isIndeterminate = true
            indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.rgb(73, 242, 255))
            visibility = View.GONE
            contentDescription = "กำลังโหลดวิดีโอ"
        }
        addView(bufferingIndicator, LayoutParams(dp(48), dp(48), Gravity.CENTER))

        preview = ImageView(host).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        addView(
            preview,
            LayoutParams(dp(144), dp(82), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(138)
            }
        )
        previewTime = timeLabel("").apply {
            visibility = View.GONE
            gravity = Gravity.CENTER
            setBackgroundColor(0xEE182449.toInt())
        }
        addView(
            previewTime,
            LayoutParams(dp(144), dp(24), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(78)
            }
        )
        message = timeLabel("").apply {
            visibility = View.GONE
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(9), dp(16), dp(9))
            setBackgroundColor(0xCC202020.toInt())
        }
        addView(message, LayoutParams(-2, -2, Gravity.CENTER))
        seekIndicator = timeLabel("").apply {
            visibility = View.GONE
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(0xEE101A38.toInt())
        }
        addView(seekIndicator, LayoutParams(dp(150), dp(48), Gravity.CENTER))
        attachGestures()
        seek.isEnabled = false
    }

    private fun attachGestures() {
        val detector = GestureDetector(host, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (!verticalGesture) showControls(!controlsVisible)
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (!ready) return true
                val now = System.currentTimeMillis()
                val left = e.x < surface.width / 2f
                val side = if (left) -1 else 1
                lastSeekDelta = if (side == lastSeekSide && now - lastSeekTapAt <= 700L) {
                    lastSeekDelta + 10_000L
                } else {
                    10_000L
                }
                lastSeekSide = side
                lastSeekTapAt = now
                val delta = lastSeekDelta
                seekBy(if (left) -delta else delta)
                animateSeekIndicator(left, delta)
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                if (ready && !holding) {
                    holding = true
                    restoreSpeed = speed
                    runCatching { engine?.setSpeed(2f) }
                    showMessage("⏩ 2x")
                }
            }
        })
        surface.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    verticalGesture = false
                    horizontalGesture = false
                    gestureStartPositionMs = engine?.position() ?: 0L
                    gestureTargetPositionMs = gestureStartPositionMs
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (!verticalGesture && abs(dx) > dp(18) && abs(dx) > abs(dy) &&
                        ready && engine?.isSeekable() == true && engine?.isLiveStream() != true
                    ) {
                        val duration = engine?.duration() ?: 0L
                        if (duration > 0L) {
                            horizontalGesture = true
                            val delta = (dx / surface.width.coerceAtLeast(1).toFloat() * duration).toLong()
                            gestureTargetPositionMs =
                                (gestureStartPositionMs + delta).coerceIn(0L, duration)
                            seekIndicator.text = "${timeText(gestureTargetPositionMs)} / ${timeText(duration)}"
                            seekIndicator.visibility = View.VISIBLE
                        }
                    } else if (!horizontalGesture && abs(dy) > dp(18) && abs(dy) > abs(dx)) {
                        verticalGesture = true
                        val change = (-dy / surface.height.coerceAtLeast(1).toFloat()).coerceIn(-1f, 1f)
                        if (downX < surface.width / 2f) {
                            val attrs = host.window.attributes
                            val current = if (attrs.screenBrightness < 0f) 0.5f else attrs.screenBrightness
                            attrs.screenBrightness = (current + change * 0.7f).coerceIn(0.05f, 1f)
                            host.window.attributes = attrs
                            showMessage("☀ ${(attrs.screenBrightness * 100).toInt()}%")
                        } else {
                            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val value = (audio.getStreamVolume(AudioManager.STREAM_MUSIC) + (change * max).toInt()).coerceIn(0, max)
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0)
                            showMessage("🔊 ${value * 100 / max}%")
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (holding) {
                        holding = false
                        runCatching { engine?.setSpeed(restoreSpeed) }
                        showMessage("ความเร็ว ${restoreSpeed}x")
                    }
                    if (horizontalGesture) {
                        if (event.actionMasked == MotionEvent.ACTION_UP) {
                            engine?.seekTo(gestureTargetPositionMs)
                            onPositionChanged(gestureTargetPositionMs)
                        }
                        seekIndicator.visibility = View.GONE
                        horizontalGesture = false
                    }
                    if (verticalGesture) handler.postDelayed({ verticalGesture = false }, 250L)
                }
            }
            true
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (released || engine != null) return
        val generation = ++engineGeneration
        runCatching {
            engine = Media3PlayerEngine(
                context = host,
                surface = holder.surface,
                source = source,
                mimeType = mimeType,
                requestHeaders = requestHeaders,
                onPrepared = {
                    host.runOnUiThread {
                        if (released || generation != engineGeneration) return@runOnUiThread
                        bufferingIndicator.visibility = View.GONE
                        ready = true
                        if (!playbackPreparedCallbackDelivered) {
                            playbackPreparedCallbackDelivered = true
                            runCatching { onPlaybackPrepared() }
                        }
                        seek.isEnabled = engine?.isSeekable() == true && (engine?.duration() ?: 0L) > 0L
                        val duration = engine?.duration() ?: 0L
                        total.text = timeText(duration)
                        if (engine?.isLiveStream() != true && pendingPositionMs in 1 until duration) {
                            engine?.seekTo(pendingPositionMs)
                        }
                        applyScalingMode()
                        if (shouldPlayWhenReady) {
                            engine?.play()
                            updatePlayIcon(true)
                            scheduleHide()
                        } else {
                            engine?.pause()
                            updatePlayIcon(false)
                        }
                    }
                },
                onCompleted = {
                    host.runOnUiThread {
                        shouldPlayWhenReady = false
                        pendingPositionMs = 0L
                        updatePlayIcon(false)
                        onPositionChanged(0L)
                        onCompleted()
                        showMessage("เล่นจบแล้ว")
                        showControls(true)
                    }
                },
                onFailure = { reason ->
                    host.runOnUiThread {
                        if (!released && generation == engineGeneration) {
                            bufferingIndicator.visibility = View.GONE
                            onPlaybackError(reason)
                        }
                    }
                },
                onBuffering = { buffering ->
                    host.runOnUiThread {
                        if (!released && generation == engineGeneration) {
                            bufferingIndicator.visibility = if (buffering) View.VISIBLE else View.GONE
                        }
                    }
                },
                onPlaybackStarted = {
                    host.runOnUiThread {
                        if (!released && generation == engineGeneration) {
                            runCatching { onPlaybackStarted() }
                        }
                    }
                }
            )
        }.onFailure { onPlaybackError(it.message ?: "ไม่สามารถเริ่มเครื่องเล่นได้") }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        if (ready) {
            pendingPositionMs = engine?.position() ?: pendingPositionMs
            shouldPlayWhenReady = engine?.isPlaying() == true
        }
        engineGeneration += 1
        engine?.release()
        engine = null
        ready = false
        if (!released) seek.isEnabled = false
    }

    private fun togglePlayback() {
        if (!ready) return
        if (engine?.isPlaying() == true) {
            shouldPlayWhenReady = false
            engine?.pause(); updatePlayIcon(false)
        } else {
            shouldPlayWhenReady = true
            requestAudioFocus(); engine?.play(); updatePlayIcon(true)
        }
        scheduleHide()
    }

    private fun seekBy(delta: Long) {
        if (engine?.isSeekable() != true) {
            showMessage("วิดีโอนี้ไม่รองรับการกรอ")
            return
        }
        val position = engine?.position() ?: return
        val duration = engine?.duration() ?: Long.MAX_VALUE
        val target = (position + delta).coerceIn(0L, duration)
        engine?.seekTo(target)
        onPositionChanged(if (engine?.isLiveStream() == true) 0L else target)
    }

    private fun showMoreOptions() {
        val options = arrayOf(
            "ความเร็วในการเล่น",
            "เสียงและคำบรรยาย",
            "ปรับขนาดภาพ Fit / Crop",
            "ปิดเสียง / เปิดเสียง",
            "เล่นแบบหน้าต่างลอย"
        )
        RainAlertDialogBuilder(host)
            .setTitle("ตัวเลือกเครื่องเล่น")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> chooseSpeed()
                    1 -> chooseTracks()
                    2 -> toggleFitFill()
                    3 -> toggleMute()
                    4 -> onPipRequested()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun chooseSpeed() {
        val labels = arrayOf("0.5x", "0.75x", "1x", "1.25x", "1.5x", "2x")
        val values = floatArrayOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
        RainAlertDialogBuilder(host).setTitle("ความเร็วในการเล่น")
            .setItems(labels) { _, index ->
                runCatching { engine?.setSpeed(values[index]) }
                    .onSuccess { speed = values[index]; showMessage("ความเร็ว ${labels[index]}") }
                    .onFailure { showMessage("อุปกรณ์ไม่รองรับความเร็วนี้") }
            }.setNegativeButton("ยกเลิก", null).show()
    }

    private fun chooseTracks() {
        val tracks = engine?.tracks().orEmpty()
        if (tracks.isEmpty()) {
            showMessage("แหล่งวิดีโอนี้ไม่มีแทร็กให้เลือก")
            return
        }

        val videoTracks = tracks.filter { it.type == PlayerEngine.TRACK_TYPE_VIDEO }
        val audioTracks = tracks.filter { it.type == PlayerEngine.TRACK_TYPE_AUDIO }
        val subtitleTracks = tracks.filter { it.type == PlayerEngine.TRACK_TYPE_TEXT }
        val labels = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()

        if (videoTracks.size > 1) {
            labels += (if (engine?.isAutoVideoQuality() == true) "✓ " else "") + "คุณภาพ · อัตโนมัติ"
            actions += {
                engine?.setAutoVideoQuality()
                showMessage("เลือกคุณภาพอัตโนมัติ")
            }
        }
        videoTracks.forEach { track ->
            labels += (if (track.selected) "✓ " else "") + "วิดีโอ · " + track.label
            actions += { engine?.selectTrack(track.index) }
        }
        audioTracks.forEach { track ->
            labels += (if (track.selected) "✓ " else "") + track.label
            actions += { engine?.selectTrack(track.index) }
        }
        subtitleTracks.forEach { track ->
            labels += (if (track.selected) "✓ " else "") + track.label
            actions += { engine?.selectTrack(track.index) }
        }
        if (subtitleTracks.isNotEmpty()) {
            labels += "ปิดคำบรรยาย"
            actions += {
                subtitleTracks.forEach { engine?.deselectTrack(it.index) }
                showMessage("ปิดคำบรรยายแล้ว")
            }
        }

        RainAlertDialogBuilder(host).setTitle("คุณภาพ เสียง และคำบรรยาย")
            .setItems(labels.toTypedArray()) { _, index ->
                actions.getOrNull(index)?.invoke()
            }.setNegativeButton("ปิด", null).show()
    }

    private fun toggleFitFill() {
        if (host.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            fill = false
            showMessage("แนวตั้งใช้ Fit เท่านั้น")
            return
        }
        fill = !fill
        applyScalingMode()
        showMessage(if (fill) "Fill" else "Fit")
    }

    private fun applyScalingMode() {
        if (host.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE) fill = false
        val mode = if (fill) C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            else C.VIDEO_SCALING_MODE_SCALE_TO_FIT
        runCatching { engine?.setVideoScalingMode(mode) }
    }

    private fun loadPreview(position: Long) {
        if (source.startsWith("http://", true) || source.startsWith("https://", true)) return
        val key = position / 2_000L
        previewCache.get(key)?.let { preview.setImageBitmap(it); return }
        val token = previewToken.incrementAndGet()
        previewExecutor.execute {
            val bitmap = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(source)
                    retriever.getFrameAtTime(position * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally { retriever.release() }
            }.getOrNull()
            if (bitmap != null && token == previewToken.get() && !released) {
                previewCache.put(key, bitmap)
                host.runOnUiThread { if (token == previewToken.get() && seeking && !released) preview.setImageBitmap(bitmap) }
            }
        }
    }

    private fun animateSeekIndicator(left: Boolean, delta: Long) {
        seekIndicator.animate().cancel()
        seekIndicator.text = if (left) "↶ ${delta / 1000}s" else "${delta / 1000}s ↷"
        seekIndicator.gravity = if (left) Gravity.CENTER_VERTICAL or Gravity.LEFT
            else Gravity.CENTER_VERTICAL or Gravity.RIGHT
        seekIndicator.translationX = if (left) -dp(54).toFloat() else dp(54).toFloat()
        seekIndicator.alpha = 1f
        seekIndicator.scaleX = 0.8f
        seekIndicator.scaleY = 0.8f
        seekIndicator.visibility = View.VISIBLE
        seekIndicator.animate().alpha(0f).scaleX(1.15f).scaleY(1.15f)
            .setDuration(450L).withEndAction { seekIndicator.visibility = View.GONE }.start()
    }

    private fun toggleMute() {
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (current > 0) {
            volumeBeforeMute = current
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            showMessage("ปิดเสียง")
        } else {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            audio.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                volumeBeforeMute.takeIf { it > 0 }?.coerceAtMost(max) ?: max,
                0
            )
            showMessage("เปิดเสียง")
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyScalingMode()
    }

    private fun requestAudioFocus() {
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            if (change <= AudioManager.AUDIOFOCUS_LOSS) {
                shouldPlayWhenReady = false
                engine?.pause()
                updatePlayIcon(false)
            }
        }
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE).build())
            .setOnAudioFocusChangeListener(listener).build()
        focusRequest = request
        audio.requestAudioFocus(request)
    }

    private fun updatePlayIcon(playing: Boolean) {
        findViewWithTag<View>(PLAY_TAG)?.let { (it as? ImageButton)?.setImageResource(
            if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        ) }
    }

    private fun showControls(show: Boolean) {
        controlsVisible = show
        controls.visibility = if (show) View.VISIBLE else View.GONE
        handler.removeCallbacks(hideTask)
        if (show) scheduleHide()
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideTask)
        if (engine?.isPlaying() == true) handler.postDelayed(hideTask, 3_000L)
    }

    private fun showMessage(value: String) {
        message.text = value
        message.visibility = View.VISIBLE
        handler.removeCallbacks(messageTask)
        handler.postDelayed(messageTask, 900L)
    }

    fun setPictureInPicture(inPip: Boolean) {
        controls.visibility = if (inPip) View.GONE else View.VISIBLE
        if (!inPip) scheduleHide()
    }

    fun pausePlayback() {
        pendingPositionMs = engine?.position() ?: pendingPositionMs
        shouldPlayWhenReady = false
        onPositionChanged(pendingPositionMs)
        engine?.pause()
        updatePlayIcon(false)
    }

    fun isPlaying(): Boolean = engine?.isPlaying() == true
    fun duration(): Long = engine?.duration() ?: 0L
    fun shouldResumePlayback(): Boolean = shouldPlayWhenReady

    fun setPlaybackFromPip(playing: Boolean) {
        if (playing) resumePlayback() else pausePlayback()
    }

    fun resumePlayback() {
        if (!released) {
            shouldPlayWhenReady = true
            if (ready) {
                requestAudioFocus()
                engine?.play()
                updatePlayIcon(true)
            }
        }
    }

    fun release() {
        if (released) return
        released = true
        pendingPositionMs = engine?.position() ?: pendingPositionMs
        onPositionChanged(pendingPositionMs)
        engineGeneration += 1
        handler.removeCallbacksAndMessages(null)
        previewToken.incrementAndGet()
        previewExecutor.shutdownNow()
        engine?.release()
        engine = null
        if (noisyReceiverRegistered) runCatching { host.unregisterReceiver(noisyReceiver) }
        noisyReceiverRegistered = false
        focusRequest?.let { audio.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun closePlayer() {
        pausePlayback()
        onClose()
    }

    private fun imageButton(icon: Int, description: String, action: () -> Unit) = ImageButton(host).apply {
        setImageResource(icon); contentDescription = description; setBackgroundColor(Color.TRANSPARENT)
        setColorFilter(Color.rgb(73, 242, 255)); setOnClickListener { action() }
    }

    private fun textButton(label: String, action: () -> Unit) = TextView(host).apply {
        text = label; gravity = Gravity.CENTER; textSize = 12f; contentDescription = label; setTextColor(Color.rgb(236, 247, 255))
        background = GradientDrawable().apply {
            setColor(Color.rgb(24, 36, 73))
            setStroke(dp(1), Color.rgb(255, 89, 214))
            cornerRadius = dp(10).toFloat()
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun timeLabel(value: String) = TextView(host).apply {
        text = value; textSize = 11f; setTextColor(Color.WHITE)
    }

    private fun timeText(ms: Long): String {
        val seconds = ms.coerceAtLeast(0L) / 1000L
        val hours = seconds / 3600L
        val minutes = seconds % 3600L / 60L
        val remainder = seconds % 60L
        return if (hours > 0) String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
            else String.format(Locale.ROOT, "%02d:%02d", minutes, remainder)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object { private const val PLAY_TAG = "rain_shared_player_play" }
}