package com.rain.browser.player

import android.app.Activity
import android.app.PendingIntent
import android.app.RemoteAction
import android.app.PictureInPictureParams
import android.content.Intent
import android.net.Uri
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Rational
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.rain.browser.R
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.DASH_MEDIA_MIME_TYPE
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import com.rain.browser.downloads.HlsPackageValidator
import com.rain.browser.downloads.DashPackageValidator
import com.rain.browser.downloads.DownloadQueueManager
import com.rain.browser.downloads.ManagedVideoPathPolicy
import com.rain.browser.downloads.VideoChecksum
import com.rain.browser.downloads.VideoContainerValidator
import java.io.File
import java.util.concurrent.Executors

/** Offline library host for the shared RAIN player component. */
class VideoPlayerActivity : Activity() {
    private var playerView: RainPlayerView? = null
    private var videoId = ""
    private var repository: VideoRepository? = null
    private var storage: SqliteStorage? = null
    private var resumeOnReturn = false
    private var activityResumed = false
    private var pendingPlayerStart: (() -> Unit)? = null
    private val persistenceWorker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 11, 32)
        window.navigationBarColor = Color.rgb(7, 11, 32)

        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "วิดีโอ" }
        val selectedUri = intent.getStringExtra(EXTRA_CONTENT_URI)
        if (!selectedUri.isNullOrBlank()) {
            startSelectedMedia(selectedUri, title, intent.getStringExtra(EXTRA_MIME_TYPE).orEmpty())
            return
        }
        val path = intent.getStringExtra(EXTRA_PATH).orEmpty()
        videoId = intent.getStringExtra(EXTRA_VIDEO_ID).orEmpty()
        val asset = File(path)
        val movies = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        if (!asset.exists() || videoId.isBlank() || movies == null) {
            Toast.makeText(this, "ไม่พบไฟล์หรือข้อมูลวิดีโอที่ตรวจสอบได้", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val managed = File(movies, "RAIN")
        val videoStorage = SqliteStorage(this)
        storage = videoStorage
        repository = VideoRepository(videoStorage, managed)
        showValidationLoading()

        // Package validation hashes every managed asset and can take time for large videos.
        // Keep all database and package I/O off the Activity's main thread.
        persistenceWorker.execute {
            val record = runCatching { repository?.get(videoId) }.getOrNull()
            val isHlsRecord = record?.mimeType == HLS_MEDIA_MIME_TYPE
            val isDashRecord = record?.mimeType == DASH_MEDIA_MIME_TYPE
            val isHlsPackage = isHlsRecord && asset.isDirectory
            val isDashPackage = isDashRecord && asset.isDirectory
            val isSegmentedPackage = isHlsPackage || isDashPackage
            val isPendingFileValidation = !isHlsRecord && !isDashRecord &&
                record?.status == VideoStatus.PENDING_PLAYER_VALIDATION
            val pathIsManaged = ManagedVideoPathPolicy.isManagedFile(managed, asset)
            val recordPathMatches = record != null &&
                runCatching { File(record.filePath).canonicalFile == asset.canonicalFile }.getOrDefault(false)
            val statusAllowed = record?.status == VideoStatus.READY ||
                (record?.status == VideoStatus.PENDING_PLAYER_VALIDATION &&
                    (isSegmentedPackage || isPendingFileValidation))
            val hlsValidation = if (pathIsManaged && recordPathMatches && statusAllowed && isHlsPackage) {
                runCatching { HlsPackageValidator.validate(asset) }.getOrNull()
            } else null
            val dashValidation = if (pathIsManaged && recordPathMatches && statusAllowed && isDashPackage) {
                runCatching { DashPackageValidator().validate(asset) }.getOrNull()
            } else null
            val playbackSource = when {
                isHlsPackage -> File(asset, "master.m3u8")
                isDashPackage -> File(asset, DashPackageValidator.MANIFEST_FILE)
                else -> asset
            }
            val directFileValid = if (record != null && asset.isFile) {
                val prefix = runCatching {
                    asset.inputStream().use { it.readNBytes(376) }
                }.getOrNull()
                val container = prefix?.let(VideoContainerValidator::detect)
                    ?: VideoContainerValidator.Container.UNKNOWN
                val expectedMime = VideoContainerValidator.normalizeMimeType(record.mimeType)
                    ?: if (record.status == VideoStatus.READY) {
                        VideoContainerValidator.mimeTypeForContainer(container)
                    } else {
                        null
                    }
                val checksumValid = if (record.checksumSha256.isBlank()) {
                    record.status == VideoStatus.READY
                } else {
                    runCatching {
                        VideoChecksum.sha256(asset).equals(record.checksumSha256, ignoreCase = true)
                    }.getOrDefault(false)
                }
                asset.length() > 0L &&
                    record.sizeBytes == asset.length() &&
                    expectedMime != null &&
                    VideoContainerValidator.matchesMime(expectedMime, container) &&
                    checksumValid
            } else {
                false
            }
            val dashMetadataDigest = if (isDashPackage) runCatching {
                VideoChecksum.sha256(File(asset, DashPackageValidator.PACKAGE_METADATA_FILE))
            }.getOrNull() else null
            val valid = pathIsManaged && record != null && statusAllowed && recordPathMatches &&
                when {
                    isHlsPackage -> hlsValidation != null &&
                        hlsValidation.sizeBytes == record.sizeBytes &&
                        hlsValidation.checksumSha256 == record.checksumSha256 && playbackSource.isFile
                    isDashPackage -> dashValidation != null &&
                        dashValidation.totalBytes == record.sizeBytes &&
                        dashMetadataDigest.equals(record.checksumSha256, true) && playbackSource.isFile
                    else -> directFileValid
                }

            if (!valid) {
                when (record?.status) {
                    VideoStatus.PENDING_PLAYER_VALIDATION ->
                        repository?.markCorrupted(
                            videoId,
                            asset,
                            if (isHlsPackage) {
                                "HLS package is missing or failed integrity validation."
                            } else {
                                "Video file is missing or failed container/checksum validation."
                            }
                        )
                    VideoStatus.READY ->
                        repository?.markReadyCorrupted(
                            videoId,
                            "Offline asset is missing or failed package integrity validation."
                        )
                    else -> Unit
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            "ไฟล์สื่อออฟไลน์เสียหายหรือข้อมูลไฟล์ไม่ตรงกัน",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                }
                return@execute
            }

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                startPlayerWhenResumed(asset, playbackSource, title, record, isHlsPackage, isDashPackage)
            }
        }
    }

    private fun startSelectedMedia(rawUri: String, title: String, declaredMimeType: String) {
        val uri = runCatching { Uri.parse(rawUri) }.getOrNull()
        if (uri == null || !uri.scheme.equals("content", true)) {
            showSelectedMediaError()
            return
        }
        val prefix = runCatching {
            contentResolver.openInputStream(uri)?.use { it.readNBytes(376) }
        }.getOrNull()
        if (prefix == null) {
            showSelectedMediaError()
            return
        }
        val container = VideoContainerValidator.detect(prefix)
        val providerMime = runCatching { contentResolver.getType(uri).orEmpty() }.getOrDefault("")
        val mimeType = VideoContainerValidator.normalizeMimeType(declaredMimeType)
            ?: VideoContainerValidator.normalizeMimeType(providerMime)
            ?: VideoContainerValidator.mimeTypeForPath(title)
            ?: VideoContainerValidator.mimeTypeForContainer(container)
        if (container == VideoContainerValidator.Container.UNKNOWN ||
            mimeType == null ||
            !VideoContainerValidator.matchesMime(mimeType, container)
        ) {
            showSelectedMediaError()
            return
        }

        val start = {
            if (!isFinishing && !isDestroyed) {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_SECURE
                )
                hideSystemBars()
                playerView = RainPlayerView(
                    host = this,
                    source = uri.toString(),
                    mimeType = mimeType,
                    title = title,
                    onClose = { finish() },
                    onPlaybackError = { reason ->
                        Toast.makeText(this, "เล่นไฟล์นี้ไม่ได้: $reason", Toast.LENGTH_LONG).show()
                        finish()
                    }
                )
                setContentView(playerView)
            }
        }
        if (activityResumed) start() else pendingPlayerStart = start
    }

    private fun showSelectedMediaError() {
        Toast.makeText(
            this,
            getString(R.string.video_local_file_unsupported),
            Toast.LENGTH_LONG
        ).show()
        finish()
    }

    private fun showValidationLoading() {
        val root = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.rain_cyberpunk_background)
            contentDescription = "กำลังตรวจสอบไฟล์วิดีโอออฟไลน์"
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        val progress = ProgressBar(this).apply {
            isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(Color.rgb(73, 242, 255))
        }
        content.addView(
            progress,
            LinearLayout.LayoutParams(dp(48), dp(48))
        )
        content.addView(TextView(this).apply {
            text = "กำลังตรวจสอบไฟล์วิดีโอ..."
            textSize = 15f
            setTextColor(Color.rgb(236, 247, 255))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(18)
        })
        root.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        setContentView(root)
    }

    private fun startPlayerWhenResumed(
        asset: File,
        playbackSource: File,
        title: String,
        record: VideoRecord,
        isHlsPackage: Boolean,
        isDashPackage: Boolean
    ) {
        val start = {
            if (!isFinishing && !isDestroyed) {
                startPlayer(asset, playbackSource, title, record, isHlsPackage, isDashPackage)
            }
        }
        if (activityResumed) {
            start()
        } else {
            pendingPlayerStart = start
        }
    }

    private fun startPlayer(
        asset: File,
        playbackSource: File,
        title: String,
        record: VideoRecord,
        isHlsPackage: Boolean,
        isDashPackage: Boolean
    ) {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SECURE
        )
        hideSystemBars()
        playerView = RainPlayerView(
            host = this,
            source = playbackSource.absolutePath,
            mimeType = when {
                isHlsPackage -> HLS_MEDIA_MIME_TYPE
                isDashPackage -> DASH_MEDIA_MIME_TYPE
                else -> null
            },
            title = title,
            startPositionMs = record.playbackPositionMs,
            onClose = { finish() },
            onPositionChanged = { position ->
                persistenceWorker.execute { repository?.updatePlaybackState(videoId, position) }
            },
            onPlaybackPrepared = {
                if (record.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                    val preparedDurationMs = (playerView?.duration() ?: 0L).coerceAtLeast(0L)
                    persistenceWorker.execute {
                        val ready = when {
                            isHlsPackage -> repository?.markReadyPackage(videoId, asset)
                            isDashPackage -> repository?.markReadyDashPackage(videoId, asset)
                            else -> repository?.markReadyFile(videoId, asset, preparedDurationMs)
                        }
                        if (ready?.status == VideoStatus.READY) {
                            runCatching { DownloadQueueManager.markPlayerReady(applicationContext, videoId) }
                        } else {
                            runOnUiThread {
                                if (!isFinishing && !isDestroyed) {
                                    Toast.makeText(
                                        this,
                                        "ตรวจสอบไฟล์ด้วย RAIN Player ไม่สำเร็จ จึงยังไม่ทำเครื่องหมายพร้อมใช้งาน",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                }
            },
            onCompleted = {
                persistenceWorker.execute { repository?.markPlaybackCompleted(videoId) }
            },
            onPipRequested = { enterPlayerPip() },
            onPlaybackError = { reason ->
                persistenceWorker.execute {
                    val current = repository?.get(videoId)
                    if (current?.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                        if (isHlsPackage || isDashPackage) {
                            repository?.markCorrupted(videoId, asset, reason)
                        }
                        // A direct file prepare error can mean an unsupported codec, not corruption.
                        // Keep it pending so the user can retry or remove it without a false corruption claim.
                    } else if (current?.status == VideoStatus.READY) {
                        repository?.markReadyCorrupted(videoId, reason)
                    }
                }
                val message = if (
                    record.status == VideoStatus.PENDING_PLAYER_VALIDATION && !isHlsPackage && !isDashPackage
                ) {
                    "RAIN Player เปิดไฟล์นี้ไม่ได้ อาจเป็น codec ที่อุปกรณ์ไม่รองรับหรือไฟล์เสียหาย ไฟล์ยังคงอยู่ในคลัง"
                } else {
                    "เล่นวิดีโอไม่ได้: $reason"
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                finish()
            }
        )
        setContentView(playerView)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.hide(android.view.WindowInsets.Type.systemBars())
            window.insetsController?.systemBarsBehavior =
                android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
    }

    private fun enterPlayerPip() {
        if (Build.VERSION.SDK_INT < 26 ||
            !packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            Toast.makeText(this, "อุปกรณ์ไม่รองรับหน้าต่างลอย", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .setActions(pipActions())
                    .build()
            )
        }.onFailure { Toast.makeText(this, "เปิดหน้าต่างลอยไม่ได้", Toast.LENGTH_SHORT).show() }
    }

    private fun pipActions(): List<RemoteAction> {
        val playing = playerView?.isPlaying() == true
        val action = if (playing) ACTION_PAUSE else ACTION_PLAY
        val icon = if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val intent = Intent(this, VideoPlayerActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            2201,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return listOf(
            RemoteAction(
                Icon.createWithResource(this, icon),
                if (playing) "หยุดชั่วคราว" else "เล่น",
                action,
                pending
            )
        )
    }

    private fun updatePipActions() {
        if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode) {
            setPictureInPictureParams(
                PictureInPictureParams.Builder().setActions(pipActions()).build()
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        when (intent.action) {
            ACTION_PLAY -> playerView?.setPlaybackFromPip(true)
            ACTION_PAUSE -> playerView?.setPlaybackFromPip(false)
        }
        updatePipActions()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= 26 && playerView?.isPlaying() == true) enterPlayerPip()
    }

    override fun onPictureInPictureModeChanged(inPip: Boolean, config: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(inPip, config)
        playerView?.setPictureInPicture(inPip)
        updatePipActions()
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true
        pendingPlayerStart?.let { start ->
            pendingPlayerStart = null
            start()
        }
        if (!isInPictureInPictureMode && resumeOnReturn) playerView?.resumePlayback()
        resumeOnReturn = false
    }

    override fun onPause() {
        activityResumed = false
        if (!isInPictureInPictureMode) {
            resumeOnReturn = playerView?.shouldResumePlayback() == true
            playerView?.pausePlayback()
        }
        super.onPause()
    }

    override fun onDestroy() {
        pendingPlayerStart = null
        playerView?.release()
        playerView = null
        persistenceWorker.execute { storage?.close() }
        persistenceWorker.shutdown()
        window.clearFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SECURE
        )
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PATH = "com.rain.browser.player.FILE_PATH"
        const val EXTRA_TITLE = "com.rain.browser.player.TITLE"
        const val EXTRA_VIDEO_ID = "com.rain.browser.player.VIDEO_ID"
        const val EXTRA_CONTENT_URI = "com.rain.browser.player.CONTENT_URI"
        const val EXTRA_MIME_TYPE = "com.rain.browser.player.MIME_TYPE"
        private const val ACTION_PLAY = "com.rain.browser.player.PIP_PLAY"
        private const val ACTION_PAUSE = "com.rain.browser.player.PIP_PAUSE"
    }
}
