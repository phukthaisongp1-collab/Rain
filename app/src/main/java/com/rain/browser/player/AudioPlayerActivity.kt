package com.rain.browser.player

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import android.view.WindowManager
import android.widget.Toast
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.SqliteStorage
import com.rain.browser.downloads.AudioContainerValidator
import com.rain.browser.downloads.DownloadQueueManager
import com.rain.browser.downloads.ManagedVideoPathPolicy
import com.rain.browser.downloads.VideoChecksum
import java.io.File
import java.util.concurrent.Executors

/** Offline Audio host using the existing RainPlayerView and Media3 player engine. */
class AudioPlayerActivity : Activity() {
    private var storage: SqliteStorage? = null
    private var repository: AudioRepository? = null
    private var playerView: RainPlayerView? = null
    private val persistenceWorker = Executors.newSingleThreadExecutor()
    private var audioId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 11, 32)
        window.navigationBarColor = Color.rgb(7, 11, 32)
        audioId = intent.getStringExtra(EXTRA_AUDIO_ID).orEmpty()
        val music = getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        if (audioId.isBlank() || music == null) {
            showError("ไม่พบไฟล์เสียงหรือข้อมูลเสียงที่ตรวจสอบได้")
            return
        }
        val managed = File(music, "RAIN")
        val database = SqliteStorage(this)
        storage = database
        repository = AudioRepository(database, managed)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        persistenceWorker.execute {
            val record = runCatching { repository?.get(audioId) }.getOrNull()
            val file = record?.filePath?.takeIf { it.isNotBlank() }?.let(::File)
            val validStatus = record?.status in setOf(
                AudioStatus.READY,
                AudioStatus.PENDING_PLAYER_VALIDATION
            )
            val pathValid = record != null && file != null &&
                ManagedVideoPathPolicy.isManagedFile(managed, file) &&
                runCatching { File(record.filePath).canonicalFile == file.canonicalFile }.getOrDefault(false)
            val integrityValid = if (record != null && file != null && pathValid && validStatus && file.isFile) {
                runCatching {
                    val validation = AudioContainerValidator.validate(file, record.mimeType)
                    val checksum = VideoChecksum.sha256(file)
                    file.length() == record.sizeBytes &&
                        validation.container.name == record.container &&
                        validation.codec == record.codec &&
                        record.checksumSha256.matches(Regex("[a-fA-F0-9]{64}")) &&
                        checksum.equals(record.checksumSha256, ignoreCase = true)
                }.getOrDefault(false)
            } else false

            if (!integrityValid || record == null || file == null) {
                if (record?.status == AudioStatus.READY && file?.exists() != true) {
                    repository?.markMissing(audioId)
                } else if (record?.status == AudioStatus.PENDING_PLAYER_VALIDATION) {
                    repository?.markCorrupted(audioId, "Audio file failed integrity validation.")
                }
                runOnUiThread { showError("ไฟล์เสียงหายไปหรือไม่ผ่านการตรวจสอบความสมบูรณ์") }
                return@execute
            }
            runOnUiThread {
                if (!isFinishing && !isDestroyed) startPlayer(record, file)
            }
        }
    }

    private fun startPlayer(record: com.rain.browser.data.AudioRecord, file: File) {
        playerView = RainPlayerView(
            host = this,
            source = file.absolutePath,
            mimeType = record.mimeType,
            title = record.title,
            startPositionMs = record.playbackPositionMs,
            onClose = { finish() },
            onPositionChanged = { position ->
                persistenceWorker.execute { repository?.updatePlaybackPosition(audioId, position) }
            },
            onCompleted = {
                persistenceWorker.execute { repository?.markPlaybackCompleted(audioId) }
            },
            onPlaybackPrepared = {
                if (record.status == AudioStatus.PENDING_PLAYER_VALIDATION) {
                    val duration = (playerView?.duration() ?: 0L).coerceAtLeast(0L)
                    persistenceWorker.execute {
                        val ready = repository?.markReady(audioId, file, duration)
                        if (ready?.status == AudioStatus.READY) {
                            runCatching { DownloadQueueManager.markAudioPlayerReady(applicationContext, audioId) }
                        } else {
                            runOnUiThread {
                                if (!isFinishing && !isDestroyed) {
                                    Toast.makeText(
                                        this,
                                        "RAIN Player ยังยืนยันความพร้อมของไฟล์เสียงไม่ได้",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                }
            },
            onPlaybackError = { reason ->
                Toast.makeText(this, "เล่นเสียงนี้ไม่ได้: " + reason, Toast.LENGTH_LONG).show()
                finish()
            }
        )
        setContentView(playerView)
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onPause() {
        playerView?.pausePlayback()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        playerView?.resumePlayback()
    }

    override fun onDestroy() {
        playerView?.release()
        playerView = null
        persistenceWorker.shutdown()
        storage?.close()
        storage = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_AUDIO_ID = "com.rain.browser.player.AUDIO_ID"
    }
}
