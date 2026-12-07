package com.rain.browser.library

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.rain.browser.R
import com.rain.browser.data.AudioRecord
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.SqliteStorage
import com.rain.browser.downloads.DownloadQueueManager
import com.rain.browser.downloads.ManagedVideoPathPolicy
import com.rain.browser.player.AudioPlayerActivity
import java.io.File
import java.util.concurrent.Executors

/** Audio-only Library backed by AudioRepository and the shared RAIN download queue. */
class AudioLibraryActivity : Activity() {
    private lateinit var storage: SqliteStorage
    private lateinit var repository: AudioRepository
    private lateinit var managedDirectory: File
    private lateinit var content: LinearLayout
    private val worker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var latestRecords: List<AudioRecord> = emptyList()
    private var searchQuery = ""

    private val refreshTask = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            worker.execute {
                val records = runCatching { repository.list() }.getOrDefault(emptyList())
                    .sortedByDescending { if (it.downloadedAt > 0L) it.downloadedAt else it.createdAt }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        latestRecords = records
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
        val music = getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        if (music == null) {
            Toast.makeText(this, "พื้นที่จัดเก็บเสียงของ RAIN ไม่พร้อมใช้งาน", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        managedDirectory = File(music, "RAIN")
        storage = SqliteStorage(this)
        repository = AudioRepository(storage, managedDirectory)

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
        header.addView(TextView(this).apply {
            text = "‹"
            textSize = 32f
            minimumWidth = dp(48)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setOnClickListener { finish() }
        })
        header.addView(TextView(this).apply {
            text = "คลังเสียง"
            textSize = 20f
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(header)

        val search = EditText(this).apply {
            hint = "ค้นหาชื่อเสียง"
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
        root.addView(search, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(12), dp(8), dp(12), dp(4))
        })
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        handler.post(refreshTask)
    }

    private fun render() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val totalBytes = latestRecords.filter { it.status == AudioStatus.READY }.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        content.addView(TextView(this).apply {
            text = "พื้นที่เสียงที่ใช้: " + formatBytes(totalBytes)
            textSize = 13f
            setTextColor(Color.rgb(167, 184, 216))
            setPadding(0, 0, 0, dp(12))
        })
        val records = latestRecords.filter { searchQuery.isBlank() || it.title.contains(searchQuery.trim(), true) }
        if (records.isEmpty()) {
            content.addView(TextView(this).apply {
                text = if (searchQuery.isBlank()) "ยังไม่มีเสียงออฟไลน์" else "ไม่พบเสียงที่ตรงกับคำค้นหา"
                textSize = 15f
                setTextColor(Color.rgb(167, 184, 216))
                setPadding(0, dp(24), 0, dp(24))
            })
            return
        }
        records.forEach { record ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(12), 0, dp(12))
            }
            row.addView(TextView(this).apply {
                text = record.title
                textSize = 15f
                setTextColor(Color.rgb(236, 247, 255))
                maxLines = 2
            })
            val percent = if (record.status == AudioStatus.READY) 100 else if (record.sizeBytes > 0L) {
                ((record.bytesDownloaded * 100L) / record.sizeBytes).coerceIn(0L, 100L).toInt()
            } else 0
            val state = statusLabel(record.status)
            val detail = when {
                record.status == AudioStatus.READY ->
                    formatDuration(record.durationMs) + " · " + formatBytes(record.sizeBytes)
                record.sizeBytes > 0L ->
                    state + " · " + percent + "% · " + formatBytes(record.bytesDownloaded) + " / " + formatBytes(record.sizeBytes)
                else -> state + " · " + formatBytes(record.bytesDownloaded)
            }
            row.addView(TextView(this).apply {
                text = detail
                textSize = 12f
                setTextColor(Color.rgb(167, 184, 216))
            })
            if (record.status in setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING)) {
                row.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100
                    progress = percent
                    progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(73, 242, 255))
                    isIndeterminate = record.sizeBytes <= 0L
                })
            }
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            if (record.status in setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING)) {
                actions.addView(actionButton("พักชั่วคราว") {
                    DownloadQueueManager.pauseTask(this@AudioLibraryActivity, record.id)
                    refreshNow()
                })
                actions.addView(actionButton("ยกเลิก") {
                    DownloadQueueManager.cancelTask(this@AudioLibraryActivity, record.id)
                    refreshNow()
                })
            } else if (record.status in setOf(AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE)) {
                actions.addView(actionButton("ทำต่อ") {
                    if (!DownloadQueueManager.resumeTask(this@AudioLibraryActivity, record.id)) {
                        Toast.makeText(this@AudioLibraryActivity,
                            "กรุณาเปิดหน้าเว็บต้นทางและยืนยันการดาวน์โหลดเสียงใหม่",
                            Toast.LENGTH_LONG).show()
                    }
                    refreshNow()
                })
            }
            if (record.status in setOf(AudioStatus.READY, AudioStatus.PENDING_PLAYER_VALIDATION)) {
                actions.addView(actionButton("เล่น") { openAudio(record) })
            }
            actions.addView(actionButton("ลบ") { confirmDelete(record) })
            row.addView(actions)
            if (record.status in setOf(AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED)) {
                row.addView(TextView(this).apply {
                    text = "กรุณาเปิดหน้าเว็บต้นทางและยืนยันแหล่งเสียงใหม่ก่อนดาวน์โหลดต่อ"
                    textSize = 11f
                    setTextColor(Color.rgb(255, 190, 90))
                })
            }
            content.addView(row)
            content.addView(View(this).apply {
                setBackgroundColor(Color.rgb(255, 89, 214))
                layoutParams = LinearLayout.LayoutParams(-1, dp(1))
            })
        }
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 11f
        setTextColor(Color.rgb(73, 242, 255))
        background = getDrawable(R.drawable.rain_address_background)
        setPadding(dp(8), 0, dp(8), 0)
        setOnClickListener { action() }
    }

    private fun openAudio(record: AudioRecord) {
        startActivity(Intent(this, AudioPlayerActivity::class.java).putExtra(AudioPlayerActivity.EXTRA_AUDIO_ID, record.id))
    }

    private fun confirmDelete(record: AudioRecord) {
        AlertDialog.Builder(this)
            .setTitle("ลบเสียงออฟไลน์")
            .setMessage("ต้องการลบไฟล์เสียงนี้ออกจากคลัง RAIN หรือไม่?")
            .setNegativeButton("ยกเลิก", null)
            .setPositiveButton("ลบ") { _, _ ->
                worker.execute {
                    runCatching {
                        val current = repository.get(record.id) ?: return@runCatching
                        if (current.status in setOf(AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING)) {
                            DownloadQueueManager.cancelTask(this, current.id)
                            runOnUiThread {
                                Toast.makeText(this, "ส่งคำสั่งยกเลิกแล้ว กรุณาลบรายการอีกครั้งเมื่อหยุดดาวน์โหลดแล้ว", Toast.LENGTH_LONG).show()
                            }
                            return@runCatching
                        }
                        if (current.status !in setOf(AudioStatus.READY, AudioStatus.MISSING)) {
                            DownloadQueueManager.cancelTask(this, current.id)
                        }
                        val file = current.filePath.takeIf { it.isNotBlank() }?.let(::File)
                        if (file != null && file.exists()) {
                            check(ManagedVideoPathPolicy.isManagedFile(managedDirectory, file))
                            check(if (file.isDirectory) file.deleteRecursively() else file.delete())
                        }
                        val staging = File(managedDirectory, "rain-audio-" + current.id + "." +
                            current.mimeType.let { com.rain.browser.downloads.AudioContainerValidator.extensionForMime(it) ?: "" } + ".part")
                        if (staging.exists() && ManagedVideoPathPolicy.isManagedFile(managedDirectory, staging)) staging.delete()
                        repository.removeMetadata(current.id)
                    }.onFailure { error ->
                        runOnUiThread { Toast.makeText(this, error.message ?: "ลบเสียงไม่สำเร็จ", Toast.LENGTH_LONG).show() }
                    }
                    refreshNow()
                }
            }
            .show()
    }

    private fun refreshNow() {
        handler.removeCallbacks(refreshTask)
        handler.post(refreshTask)
    }

    private fun statusLabel(status: AudioStatus): String = when (status) {
        AudioStatus.QUEUED -> "รอคิวดาวน์โหลด"
        AudioStatus.DOWNLOADING -> "กำลังดาวน์โหลด"
        AudioStatus.VERIFYING -> "กำลังตรวจสอบไฟล์"
        AudioStatus.PENDING_PLAYER_VALIDATION -> "รอตรวจสอบด้วย RAIN Player"
        AudioStatus.READY -> "พร้อมเล่นออฟไลน์"
        AudioStatus.PAUSED -> "หยุดชั่วคราว"
        AudioStatus.PAUSED_STORAGE -> "พื้นที่จัดเก็บไม่เพียงพอ"
        AudioStatus.NEEDS_AUTHORIZATION -> "ต้องยืนยันแหล่งเสียงใหม่"
        AudioStatus.SOURCE_EXPIRED -> "ลิงก์เสียงหมดอายุ"
        AudioStatus.FAILED -> "ดาวน์โหลดไม่สำเร็จ"
        AudioStatus.FAILED_CORRUPTED -> "ไฟล์เสียงไม่ผ่านการตรวจสอบ"
        AudioStatus.CANCELED -> "ยกเลิกแล้ว"
        AudioStatus.MISSING -> "ไม่พบไฟล์เสียง"
    }

    private fun formatDuration(durationMs: Long): String {
        val seconds = durationMs.coerceAtLeast(0L) / 1000L
        return (seconds / 60L).toString() + ":" + "%02d".format(seconds % 60L)
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1_048_576L -> (bytes.coerceAtLeast(0L) / 1024L).toString() + " KB"
        bytes < 1_073_741_824L -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
        else -> String.format(java.util.Locale.ROOT, "%.2f GB", bytes / 1_073_741_824.0)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        worker.shutdown()
        if (::storage.isInitialized) storage.close()
        super.onDestroy()
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 1_000L
    }
}
