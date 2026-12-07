package com.rain.browser.library

import com.rain.browser.R
import com.rain.browser.RainAlertDialogBuilder

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.os.Environment
import android.webkit.WebSettings
import android.provider.OpenableColumns
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.VideoStatus
import com.rain.browser.downloads.ManagedVideoPathPolicy
import com.rain.browser.downloads.VideoDownloadCoordinator
import com.rain.browser.downloads.DownloadQueueManager
import com.rain.browser.downloads.VideoContainerValidator
import com.rain.browser.downloads.HlsPackageDownloader
import com.rain.browser.downloads.HlsPackageValidator
import com.rain.browser.player.VideoPlayerActivity
import java.io.File
import java.net.URI
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/** Displays completed local videos and transfers managed by the RAIN queue and legacy DownloadManager. */
class VideoLibraryActivity : Activity() {
    private lateinit var repository: VideoRepository
    private lateinit var coordinator: VideoDownloadCoordinator
    private lateinit var content: LinearLayout
    private lateinit var searchInput: EditText
    private val worker = Executors.newSingleThreadExecutor()
    private val thumbnailWorker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var latestRecords: List<VideoRecord> = emptyList()
    private var searchQuery: String = ""
    private val thumbnailCache = object : LruCache<String, Bitmap>(MAX_THUMBNAIL_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val refreshTask = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            worker.execute {
                val initial = runCatching { repository.list() }.getOrDefault(emptyList())
                initial.filter { it.status in ACTIVE_STATUSES && it.mimeType != HLS_MEDIA_MIME_TYPE }
                    .forEach { record -> runCatching { coordinator.refresh(record.id) } }
                val visible = runCatching {
                    repository.list()
                        .filter { it.status in VISIBLE_STATUSES }
                        .sortedWith(compareByDescending<VideoRecord> {
                            if (it.downloadedAt > 0L) it.downloadedAt else it.createdAt
                        }.thenByDescending { it.createdAt })
                }.getOrDefault(emptyList())
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        latestRecords = visible
                        render()
                        handler.postDelayed(this, REFRESH_INTERVAL_MS)
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 11, 32)
        window.navigationBarColor = Color.rgb(7, 11, 32)

        val movies = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        if (movies == null) {
            showStorageUnavailable()
            return
        }
        val managedDirectory = File(movies, "RAIN")
        repository = VideoRepository(SqliteStorage(this), managedDirectory)
        coordinator = VideoDownloadCoordinator(this, repository, managedDirectory)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.rain_cyberpunk_background)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundResource(R.drawable.rain_toolbar_background)
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 32f
            minimumWidth = dp(48)
            minimumHeight = dp(48)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 0, dp(18), 0)
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = "คลังวิดีโอ"
            textSize = 20f
            setTextColor(Color.WHITE)
        }
        val openLocalVideo = Button(this).apply {
            styleNeonButton(this)
            text = getString(R.string.video_open_local_file)
            textSize = 11f
            setOnClickListener { openLocalVideoPicker() }
        }
        val openAudioLibrary = Button(this).apply {
            styleNeonButton(this)
            text = "คลังเสียง"
            textSize = 11f
            setOnClickListener { startActivity(Intent(this@VideoLibraryActivity, AudioLibraryActivity::class.java)) }
        }
        header.addView(back)
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(openAudioLibrary)
        header.addView(openLocalVideo)
        root.addView(header)

        searchInput = EditText(this).apply {
            hint = "ค้นหาชื่อวิดีโอ"
            setSingleLine(true)
            setTextColor(Color.rgb(236, 247, 255))
            background = getDrawable(R.drawable.rain_address_background)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    render()
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
        }
        root.addView(searchInput, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(12), dp(8), dp(12), dp(4)) })

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        worker.execute {
            runCatching { coordinator.reconcileAll() }
            cleanupExpiredVideos()
        }
        handler.post(refreshTask)
    }

    @Suppress("DEPRECATION")
    private fun openLocalVideoPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "video/*",
                    "application/octet-stream",
                    "application/x-matroska"
                )
            )
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        runCatching { startActivityForResult(intent, REQUEST_OPEN_LOCAL_VIDEO) }
            .onFailure {
                android.widget.Toast.makeText(
                    this,
                    getString(R.string.video_open_local_file_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_OPEN_LOCAL_VIDEO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (!uri.scheme.equals("content", true)) {
            android.widget.Toast.makeText(
                this,
                getString(R.string.video_local_file_unsupported),
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        if ((data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) == 0) {
            android.widget.Toast.makeText(
                this,
                getString(R.string.video_local_file_unsupported),
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val title = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                } else {
                    null
                }
            }
        }.getOrNull().orEmpty().ifBlank { "วิดีโอ" }
        val mimeType = runCatching { contentResolver.getType(uri) }.getOrNull().orEmpty()
        startActivity(Intent(this, VideoPlayerActivity::class.java).apply {
            putExtra(VideoPlayerActivity.EXTRA_CONTENT_URI, uri.toString())
            putExtra(VideoPlayerActivity.EXTRA_TITLE, title)
            putExtra(VideoPlayerActivity.EXTRA_MIME_TYPE, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    private fun cleanupExpiredVideos() {
        val now = System.currentTimeMillis()
        val movies = getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return
        val managedDirectory = File(movies, "RAIN")
        repository.list().asSequence()
            .filter {
                it.status == VideoStatus.READY &&
                    !it.isLiked &&
                    it.expiresAt != null &&
                    it.expiresAt <= now
            }
            .forEach { record ->
                runCatching {
                    if (record.filePath.isNotBlank()) {
                        val file = File(record.filePath)
                        if (file.exists()) {
                            if (!ManagedVideoPathPolicy.isManagedFile(managedDirectory, file)) {
                                return@forEach
                            }
                            val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
                            if (!deleted) return@forEach
                        }
                    }
                    repository.removeMetadata(record.id)
                }
            }
    }

    private fun render() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val totalLibraryBytes = latestRecords.asSequence()
            .filter { it.status == VideoStatus.READY }
            .sumOf { it.sizeBytes.coerceAtLeast(0L) }
        content.addView(TextView(this).apply {
            text = "พื้นที่วิดีโอที่ใช้: ${formatBytes(totalLibraryBytes)}"
            textSize = 13f
            setTextColor(Color.rgb(167, 184, 216))
            setPadding(0, 0, 0, dp(12))
        })
        val query = searchQuery.trim()
        val records = latestRecords.filter {
            query.isEmpty() || it.title.contains(query, ignoreCase = true)
        }
        if (records.isEmpty()) {
            content.addView(TextView(this).apply {
                text = if (query.isEmpty()) {
                    "ยังไม่มีวิดีโอออฟไลน์หรือรายการที่กำลังเก็บ"
                } else {
                    "ไม่พบวิดีโอที่ตรงกับคำค้นหา"
                }
                textSize = 15f
                setTextColor(Color.rgb(167, 184, 216))
                setPadding(0, dp(24), 0, dp(24))
            })
            return
        }
        records.forEach { record ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, dp(10))
            }
            val thumbnail = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(Color.rgb(24, 36, 73))
                contentDescription = "ภาพตัวอย่างวิดีโอจากไฟล์ในเครื่อง"
                layoutParams = LinearLayout.LayoutParams(dp(112), dp(72))
            }
            row.addView(thumbnail)
            if (record.status == VideoStatus.READY) loadLocalThumbnail(record, thumbnail)

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            details.addView(TextView(this).apply {
                text = record.title
                textSize = 15f
                setTextColor(Color.rgb(236, 247, 255))
                maxLines = 2
            })
            val downloaded = record.bytesDownloaded.coerceAtLeast(0L)
            val total = record.sizeBytes
            val percent = if (record.status == VideoStatus.READY) 100 else if (total > 0L) {
                ((downloaded * 100L) / total).coerceIn(0L, 100L).toInt()
            } else 0
            val status = statusLabel(record.status)
            details.addView(TextView(this).apply {
                text = if (record.status == VideoStatus.READY) {
                    "${formatDuration(record.durationMs)} · ${formatBytes(total)}"
                } else if (record.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                    "รอตรวจสอบการเล่นครั้งแรก · ${formatBytes(total)}"
                } else if (total > 0L) {
                    "$status · $percent% · ${formatBytes(downloaded)} / ${formatBytes(total)}"
                } else {
                    "$status · ${formatBytes(downloaded)}"
                }
                textSize = 12f
                setTextColor(Color.rgb(167, 184, 216))
            })
            if (record.status != VideoStatus.READY &&
                record.status != VideoStatus.PENDING_PLAYER_VALIDATION
            ) {
                details.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100
                    progress = percent
                    progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(73, 242, 255))
                    isIndeterminate = total <= 0L && record.status in ACTIVE_STATUSES
                })
            }
            val info = Button(this).apply {
                styleNeonButton(this)
                text = "รายละเอียด"
                textSize = 11f
                setOnClickListener { showDetails(record) }
            }
            row.addView(details)
            row.addView(info)
            if (record.url.contains("rain_source=") &&
                record.status in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING)
            ) {
                row.addView(Button(this).apply {
                    styleNeonButton(this)
                    text = "พักชั่วคราว"
                    textSize = 11f
                    setOnClickListener {
                        isEnabled = false
                        if (!DownloadQueueManager.pauseTask(this@VideoLibraryActivity, record.id)) {
                            isEnabled = true
                        }
                        handler.removeCallbacks(refreshTask)
                        handler.post(refreshTask)
                    }
                })
            }
            if (record.mimeType != HLS_MEDIA_MIME_TYPE &&
                record.url.contains("rain_source=") &&
                record.status in setOf(
                    VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.PAUSED,
                    VideoStatus.PAUSED_STORAGE, VideoStatus.NEEDS_AUTHORIZATION,
                    VideoStatus.SOURCE_EXPIRED
                )
            ) {
                row.addView(Button(this).apply {
                    styleNeonButton(this)
                    text = "ยกเลิก"
                    textSize = 11f
                    setOnClickListener {
                        isEnabled = false
                        if (!DownloadQueueManager.cancelTask(this@VideoLibraryActivity, record.id)) {
                            isEnabled = true
                        }
                        handler.removeCallbacks(refreshTask)
                        handler.post(refreshTask)
                    }
                })
            }
            if (record.url.contains("rain_source=") &&
                record.status in setOf(VideoStatus.PAUSED, VideoStatus.PAUSED_STORAGE)
            ) {
                row.addView(Button(this).apply {
                    styleNeonButton(this)
                    text = "ทำต่อ"
                    textSize = 11f
                    setOnClickListener {
                        isEnabled = false
                        if (!DownloadQueueManager.resumeTask(this@VideoLibraryActivity, record.id)) {
                            isEnabled = true
                            Toast.makeText(
                                this@VideoLibraryActivity,
                                "กรุณาเปิดหน้าเว็บต้นทางและยืนยันการดาวน์โหลดใหม่",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        handler.removeCallbacks(refreshTask)
                        handler.post(refreshTask)
                    }
                })
            }
            if (record.mimeType == HLS_MEDIA_MIME_TYPE &&
                record.status in setOf(
                    VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.PAUSED,
                    VideoStatus.PAUSED_STORAGE, VideoStatus.NEEDS_AUTHORIZATION,
                    VideoStatus.SOURCE_EXPIRED
                )
            ) {
                row.addView(Button(this).apply {
                styleNeonButton(this)
                    text = "ยกเลิก"
                    textSize = 11f
                    setOnClickListener {
                        isEnabled = false
                        DownloadQueueManager.cancelTask(this@VideoLibraryActivity, record.id)
                        handler.removeCallbacks(refreshTask)
                        handler.post(refreshTask)
                    }
                })
            }
            if (record.status in RETRY_STATUSES && !record.url.contains("rain_source=")) {
                row.addView(Button(this).apply {
                styleNeonButton(this)
                    text = "ลองอีกครั้ง"
                    textSize = 11f
                    setOnClickListener {
                        isEnabled = false
                        worker.execute {
                            val result = runCatching {
                                val sourceUrl = record.url
                                val sourceReference = repository.redactedSourceReference(sourceUrl)
                                val hlsSelection = if (record.mimeType == HLS_MEDIA_MIME_TYPE) {
                                    val movies = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                                        ?: throw IllegalStateException("พื้นที่เก็บวิดีโอไม่พร้อมใช้งาน")
                                    HlsPackageDownloader(File(movies, "RAIN"))
                                        .loadPersistedSelection(record.id)
                                        ?: throw IllegalStateException("กรุณาเปิดหน้าเว็บต้นทางและเลือกคุณภาพ HLS อีกครั้ง")
                                } else null
                                val queued = repository.resetForRetry(record.id)
                                    ?: throw IllegalStateException("ไม่สามารถเตรียมรายการสำหรับลองใหม่ได้")
                                val safeRecord = repository.updateSourceReference(queued.id, sourceReference)
                                    ?: throw IllegalStateException("ไม่สามารถปกป้อง URL ต้นทางก่อนเข้าคิวได้")
                                val queueStorage = SqliteStorage(applicationContext)
                                try {
                                    val queueManager = DownloadQueueManager(this@VideoLibraryActivity, queueStorage, repository)
                                    if (record.mimeType == HLS_MEDIA_MIME_TYPE) {
                                        queueManager.enqueueHls(safeRecord, sourceUrl, hlsSelection!!, null)
                                    } else {
                                        queueManager.enqueueDirect(
                                            safeRecord,
                                            sourceUrl,
                                            WebSettings.getDefaultUserAgent(this@VideoLibraryActivity),
                                            null
                                        )
                                    }
                                } finally {
                                    queueStorage.close()
                                }
                            }
                            runOnUiThread {
                                if (!isFinishing && !isDestroyed) {
                                    result.onFailure { isEnabled = true }
                                    handler.removeCallbacks(refreshTask)
                                    handler.post(refreshTask)
                                }
                            }
                        }
                    }
                })
            }
            if (record.status == VideoStatus.READY) {
                val heart = Button(this).apply {
                styleNeonButton(this)
                    text = if (record.isLiked) "♥" else "♡"
                    textSize = 20f
                    contentDescription = if (record.isLiked) "นำออกจากรายการถูกใจ" else "เพิ่มรายการถูกใจ"
                    setOnClickListener {
                        isEnabled = false
                        worker.execute {
                            val updated = runCatching {
                                if (record.isLiked) repository.unlike(record.id) else repository.like(record.id)
                            }.getOrNull()
                            runOnUiThread {
                                if (!isFinishing && !isDestroyed) {
                                    if (updated == null) isEnabled = true
                                    handler.removeCallbacks(refreshTask)
                                    handler.post(refreshTask)
                                }
                            }
                        }
                    }
                }
                row.addView(heart)
            }
            val deleteButton = Button(this).apply {
                styleNeonButton(this, Color.rgb(255, 89, 214))
                text = "ลบ"
                textSize = 11f
                setOnClickListener { confirmDelete(record) }
            }
            row.addView(deleteButton)
            if (record.status == VideoStatus.READY ||
                record.status == VideoStatus.PENDING_PLAYER_VALIDATION
            ) {
                row.isClickable = true
                row.setOnClickListener { openReadyVideo(record) }
            }
            content.addView(row)
            content.addView(View(this).apply {
                setBackgroundColor(Color.rgb(255, 89, 214))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
                )
            })
        }
    }

    private fun loadLocalThumbnail(record: VideoRecord, target: ImageView) {
        val file = File(record.filePath)
        if (!file.isFile || file.length() <= 0L) return
        val cacheKey = "${record.id}:${file.length()}:${file.lastModified()}"
        target.tag = cacheKey
        thumbnailCache.get(cacheKey)?.let {
            target.setImageBitmap(it)
            return
        }
        thumbnailWorker.execute {
            val bitmap = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val frame = retriever.getFrameAtTime(
                        1_000_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: retriever.getFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: return@runCatching null
                    val scaled = Bitmap.createScaledBitmap(frame, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT, true)
                    if (scaled !== frame) frame.recycle()
                    scaled
                } finally {
                    retriever.release()
                }
            }.getOrNull()
            if (bitmap != null && !isFinishing && !isDestroyed) {
                thumbnailCache.put(cacheKey, bitmap)
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && target.tag == cacheKey) {
                        target.setImageBitmap(bitmap)
                    }
                }
            }
        }
    }

    private fun openReadyVideo(record: VideoRecord) {
        val file = File(record.filePath)
        val isPendingPlayerValidation = record.status == VideoStatus.PENDING_PLAYER_VALIDATION
        val isPendingHlsValidation = record.mimeType == HLS_MEDIA_MIME_TYPE && isPendingPlayerValidation
        if (record.status != VideoStatus.READY && !isPendingPlayerValidation) return
        val valid = if (record.mimeType == HLS_MEDIA_MIME_TYPE && file.isDirectory) {
            runCatching {
                val validation = HlsPackageValidator.validate(file)
                validation.sizeBytes == record.sizeBytes &&
                    validation.checksumSha256 == record.checksumSha256
            }.getOrDefault(false)
        } else {
            val container = runCatching {
                file.inputStream().use { it.readNBytes(376) }
            }.getOrNull()?.let(VideoContainerValidator::detect)
                ?: VideoContainerValidator.Container.UNKNOWN
            val expectedMime = VideoContainerValidator.normalizeMimeType(record.mimeType)
                ?: if (record.status == VideoStatus.READY) {
                    VideoContainerValidator.mimeTypeForContainer(container)
                } else {
                    null
                }
            file.isFile && file.length() > 0L &&
                file.length() == record.sizeBytes &&
                expectedMime != null &&
                VideoContainerValidator.matchesMime(expectedMime, container)
        }
        if (!valid || !ManagedVideoPathPolicy.isManagedFile(managedDirectory(), file)) {
            if (isPendingPlayerValidation) {
                repository.markCorrupted(
                    record.id,
                    file,
                    if (isPendingHlsValidation) {
                        "HLS package is missing or failed integrity validation."
                    } else {
                        "Video file is missing or failed container validation."
                    }
                )
                handler.removeCallbacks(refreshTask)
                handler.post(refreshTask)
            }
            RainAlertDialogBuilder(this)
                .setTitle("ไฟล์วิดีโอเสียหายหรือไม่สมบูรณ์")
                .setMessage("ไม่สามารถเปิดวิดีโอนี้ได้ เนื่องจากไม่พบไฟล์หรือข้อมูลแพ็กเกจไม่ผ่านการตรวจสอบ")
                .setPositiveButton("ตกลง", null)
                .show()
            return
        }
        startActivity(Intent(this, VideoPlayerActivity::class.java).apply {
            putExtra(VideoPlayerActivity.EXTRA_PATH, file.absolutePath)
            putExtra(VideoPlayerActivity.EXTRA_TITLE, record.title)
            putExtra(VideoPlayerActivity.EXTRA_VIDEO_ID, record.id)
        })
    }

    private fun confirmDelete(record: VideoRecord) {
        RainAlertDialogBuilder(this)
            .setTitle("ลบวิดีโอ")
            .setMessage("ต้องการลบ \"${record.title}\" พร้อมไฟล์ที่จัดเก็บใน RAIN ใช่หรือไม่?")
            .setNegativeButton("ยกเลิก", null)
            .setPositiveButton("ลบ") { _, _ -> deleteVideo(record) }
            .show()
    }

    private fun deleteVideo(record: VideoRecord) {
        worker.execute {
            val result = runCatching {
                val current = repository.get(record.id)
                    ?: throw IllegalStateException("ไม่พบรายการวิดีโอ")
                if (current.url.contains("rain_source=") &&
                    current.status in setOf(
                        VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING,
                        VideoStatus.PENDING_PLAYER_VALIDATION, VideoStatus.PAUSED,
                        VideoStatus.PAUSED_STORAGE, VideoStatus.NEEDS_AUTHORIZATION,
                        VideoStatus.SOURCE_EXPIRED
                    )
                ) {
                    check(DownloadQueueManager.cancelTask(this@VideoLibraryActivity, current.id)) {
                        "ไม่พบรายการในคิวกลาง กรุณารีเฟรชแล้วลองอีกครั้ง"
                    }
                    for (attempt in 0 until CANCEL_WAIT_ATTEMPTS) {
                        val latest = repository.get(current.id) ?: break
                        if (latest.status !in ACTIVE_STATUSES) break
                        Thread.sleep(CANCEL_WAIT_INTERVAL_MS)
                    }
                    val latest = repository.get(current.id)
                        ?: throw IllegalStateException("ไม่พบรายการวิดีโอ")
                    check(latest.status !in ACTIVE_STATUSES) {
                        "การยกเลิกรายการดาวน์โหลดยังไม่เสร็จ กรุณาลองอีกครั้ง"
                    }
                } else if (current.status in ACTIVE_STATUSES) {
                    if (!coordinator.cancel(current.id)) {
                        throw IllegalStateException("ไม่สามารถยกเลิกการเก็บวิดีโอได้")
                    }
                    for (attempt in 0 until CANCEL_WAIT_ATTEMPTS) {
                        val latest = repository.get(current.id) ?: break
                        if (latest.status !in ACTIVE_STATUSES) break
                        Thread.sleep(CANCEL_WAIT_INTERVAL_MS)
                    }
                    val latest = repository.get(current.id)
                        ?: throw IllegalStateException("ไม่พบรายการวิดีโอ")
                    check(latest.status !in ACTIVE_STATUSES) {
                        "การยกเลิกการเก็บวิดีโอยังไม่เสร็จ กรุณาลองอีกครั้ง"
                    }
                }
                if (current.mimeType == HLS_MEDIA_MIME_TYPE) {
                    check(HlsPackageDownloader.deleteManagedPackageArtifacts(managedDirectory(), current.id)) {
                        "ไม่สามารถลบแพ็กเกจหรือไฟล์ชั่วคราว HLS ได้อย่างปลอดภัย"
                    }
                }
                val latest = repository.get(record.id)
                    ?: throw IllegalStateException("ไม่พบรายการวิดีโอ")
                if (latest.filePath.isNotBlank()) {
                    val file = File(latest.filePath)
                    if (file.exists()) {
                        val directory = managedDirectory()
                        check(ManagedVideoPathPolicy.isManagedFile(directory, file)) {
                            "ไฟล์อยู่นอกพื้นที่จัดเก็บของ RAIN จึงไม่ลบไฟล์นี้"
                        }
                        if (latest.url.contains("rain_source=")) {
                            check(com.rain.browser.downloads.ManagedVideoFileReplacement.deleteStagingFile(file, directory)) {
                                "ไม่สามารถลบไฟล์ชั่วคราววิดีโอได้"
                            }
                        }
                        val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
                        check(deleted) { "ไม่สามารถลบไฟล์วิดีโอได้" }
                    } else if (latest.url.contains("rain_source=")) {
                        val directory = managedDirectory()
                        check(com.rain.browser.downloads.ManagedVideoFileReplacement.deleteStagingFile(file, directory)) {
                            "ไม่สามารถลบไฟล์ชั่วคราววิดีโอได้"
                        }
                    }
                }
                check(repository.removeMetadata(latest.id)) { "ไม่สามารถลบข้อมูลวิดีโอได้" }
            }
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    result.onSuccess {
                        handler.removeCallbacks(refreshTask)
                        handler.post(refreshTask)
                    }.onFailure { error ->
                        RainAlertDialogBuilder(this)
                            .setTitle("ลบวิดีโอไม่สำเร็จ")
                            .setMessage(error.message ?: "เกิดข้อผิดพลาดระหว่างลบวิดีโอ")
                            .setPositiveButton("ตกลง", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun managedDirectory(): File {
        val movies = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: throw IllegalStateException("พื้นที่จัดเก็บวิดีโอไม่พร้อมใช้งาน")
        return File(movies, "RAIN")
    }

    private fun showDetails(record: VideoRecord) {
        val domain = runCatching { URI(record.url).host }.getOrNull().orEmpty().ifBlank { "ไม่ทราบโดเมน" }
        val downloadedAt = if (record.downloadedAt > 0L) formatDate(record.downloadedAt) else "ยังเก็บไม่เสร็จ"
        val expiresAt = record.expiresAt?.takeIf { it > 0L }?.let(::formatDate)
            ?: if (record.isLiked) "ไม่หมดอายุ (ถูกใจแล้ว)" else "ยังไม่กำหนด"
        val message = listOf(
            "ชื่อ: ${record.title}",
            "โดเมน: $domain",
            "ขนาด: ${formatBytes(record.sizeBytes)}",
            "ระยะเวลา: ${formatDuration(record.durationMs)}",
            "วันที่เก็บออฟไลน์: $downloadedAt",
            "วันหมดอายุ: $expiresAt",
            "สถานะ: ${statusLabel(record.status)}"
        ).joinToString("\n")
        RainAlertDialogBuilder(this)
            .setTitle("รายละเอียดวิดีโอ")
            .setMessage(message)
            .setPositiveButton("ปิด", null)
            .show()
    }

    private fun statusLabel(status: VideoStatus): String = when (status) {
        VideoStatus.READY -> "พร้อมใช้งาน"
        VideoStatus.QUEUED -> "รอเริ่มเก็บวิดีโอ"
        VideoStatus.DOWNLOADING -> "กำลังเก็บวิดีโอออฟไลน์"
        VideoStatus.VERIFYING -> "กำลังตรวจสอบไฟล์"
        VideoStatus.PENDING_PLAYER_VALIDATION -> "รอตรวจสอบการเล่นครั้งแรก"
        VideoStatus.FAILED -> "เก็บวิดีโอออฟไลน์ไม่สำเร็จ"
        VideoStatus.FAILED_CORRUPTED -> "ไฟล์เสียหาย"
        VideoStatus.CANCELED -> "ยกเลิกแล้ว"
        VideoStatus.MISSING -> "ไม่พบไฟล์ในเครื่อง"
        VideoStatus.PAUSED_STORAGE -> "หยุดชั่วคราว: พื้นที่ไม่เพียงพอ"
        VideoStatus.PAUSED -> "หยุดชั่วคราว: รอการยืนยันเพื่อเก็บต่อ"
        VideoStatus.NEEDS_AUTHORIZATION -> "ต้องยืนยันสิทธิ์แหล่งวิดีโออีกครั้ง"
        VideoStatus.SOURCE_EXPIRED -> "ลิงก์วิดีโอหมดอายุ"
        VideoStatus.REDIRECT_REJECTED -> "ปฏิเสธการเปลี่ยนเส้นทางที่ไม่ปลอดภัย"
    }

    private fun formatDate(timestamp: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
            .format(Date(timestamp))

    private fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "--:--"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        else String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        if (bytes < 1_048_576L) return "${bytes / 1024L} KB"
        if (bytes < 1_073_741_824L) return String.format(Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
        return String.format(Locale.ROOT, "%.2f GB", bytes / 1_073_741_824.0)
    }

    private fun showStorageUnavailable() {
        setContentView(TextView(this).apply {
            text = "พื้นที่จัดเก็บวิดีโอของแอปยังไม่พร้อมใช้งาน"
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        })
    }

    private fun styleNeonButton(button: Button, accentColor: Int = Color.rgb(73, 242, 255)) {
        button.background = GradientDrawable().apply {
            setColor(Color.rgb(17, 26, 56))
            setStroke(dp(1), accentColor)
            cornerRadius = dp(10).toFloat()
        }
        button.setTextColor(Color.rgb(236, 247, 255))
        button.isAllCaps = false
        button.minimumHeight = dp(44)
        button.setPadding(dp(10), dp(6), dp(10), dp(6))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(refreshTask)
        worker.shutdownNow()
        thumbnailWorker.shutdownNow()
        super.onDestroy()
    }

    private companion object {
        const val REQUEST_OPEN_LOCAL_VIDEO = 7314
        const val REFRESH_INTERVAL_MS = 1_500L
        const val THUMBNAIL_WIDTH = 320
        const val THUMBNAIL_HEIGHT = 180
        const val MAX_THUMBNAIL_CACHE_BYTES = 4 * 1024 * 1024
        val ACTIVE_STATUSES = setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        val RETRY_STATUSES = setOf(
            VideoStatus.FAILED,
            VideoStatus.FAILED_CORRUPTED,
            VideoStatus.CANCELED,
            VideoStatus.MISSING,
            VideoStatus.PAUSED_STORAGE,
            VideoStatus.PAUSED
        )
        val VISIBLE_STATUSES = ACTIVE_STATUSES + RETRY_STATUSES + setOf(
            VideoStatus.READY,
            VideoStatus.PENDING_PLAYER_VALIDATION,
            VideoStatus.MISSING,
            VideoStatus.NEEDS_AUTHORIZATION,
            VideoStatus.SOURCE_EXPIRED,
            VideoStatus.REDIRECT_REJECTED
        )
        const val CANCEL_WAIT_ATTEMPTS = 100
        const val CANCEL_WAIT_INTERVAL_MS = 100L
    }
}
