package com.rain.browser.downloads

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Environment
import android.os.IBinder
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import com.rain.browser.library.VideoLibraryActivity
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Owns user-authorized HLS transfers independently of an Activity lifecycle.
 * HLS requests may use an ephemeral, origin-bound authorization context captured after confirmation.
 */
class HlsDownloadService : Service() {
    private val worker = Executors.newSingleThreadExecutor()
    private val cancellations = ConcurrentHashMap<String, HlsDownloadCancellation>()
    private lateinit var repository: VideoRepository
    private lateinit var storage: SqliteStorage
    @Volatile private var shuttingDown = false
    private lateinit var managedDirectory: File
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        val movies = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: throw IllegalStateException("พื้นที่จัดเก็บวิดีโอของแอปยังไม่พร้อมใช้งาน")
        managedDirectory = File(movies, "RAIN")
        storage = SqliteStorage(this)
        repository = VideoRepository(storage, managedDirectory)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
        serviceRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            FOREGROUND_NOTIFICATION_ID,
            buildProgressNotification(null, null),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )

        when (intent?.action) {
            ACTION_CANCEL -> {
                val recordId = intent.getStringExtra(EXTRA_RECORD_ID).orEmpty()
                if (recordId.isNotBlank()) {
                    cancellations[recordId]?.cancel()
                        ?: repository.markHlsCanceled(recordId)
                    publishRecordState(recordId)
                }
                worker.execute { stopWhenIdle(startId) }
            }

            ACTION_STOP_LIVE -> {
                val recordId = intent.getStringExtra(EXTRA_RECORD_ID).orEmpty()
                cancellations[recordId]?.requestStop()
            }

            ACTION_CANCEL_ALL -> {
                repository.list()
                    .filter { it.mimeType == HLS_MEDIA_MIME_TYPE && it.status in ACTIVE_STATUSES }
                    .forEach { record ->
                        cancellations[record.id]?.cancel() ?: repository.markHlsCanceled(record.id)
                        publishRecordState(record.id)
                    }
                worker.execute { stopWhenIdle(startId) }
            }

            ACTION_START -> {
                val recordId = intent.getStringExtra(EXTRA_RECORD_ID).orEmpty()
                if (recordId.isNotBlank()) worker.execute {
                    val selection = intent.toHlsStreamSelection()
                    processRecord(recordId, selection)
                    stopWhenIdle(startId)
                }
            }

            ACTION_RECOVER, null -> worker.execute {
                repository.list()
                    .filter {
                        it.mimeType == HLS_MEDIA_MIME_TYPE &&
                            it.status in ACTIVE_STATUSES
                    }
                    .forEach { processRecord(it.id) }
                stopWhenIdle(startId)
            }

            else -> worker.execute { stopWhenIdle(startId) }
        }
        return START_STICKY
    }

    private fun processRecord(recordId: String, requestedSelection: HlsStreamSelection? = null) {
        if (shuttingDown) {
            requestContexts.remove(recordId)
            return
        }
        val initial = repository.get(recordId) ?: run {
            requestContexts.remove(recordId)
            return
        }
        if (initial.mimeType != HLS_MEDIA_MIME_TYPE ||
            initial.status !in setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        ) {
            requestContexts.remove(recordId)
            return
        }

        val packageDirectory = File(managedDirectory, "rain-hls-$recordId")
        if (initial.status == VideoStatus.VERIFYING && packageDirectory.isDirectory) {
            val recovered = runCatching { HlsPackageValidator.validate(packageDirectory) }
            if (recovered.isSuccess) {
                val pending = repository.markPackagePendingPlaybackValidation(recordId, packageDirectory)
                if (pending?.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                    publishRecordState(recordId)
                    requestContexts.remove(recordId)
                    return
                }
            }
        }

        val cancellation = HlsDownloadCancellation()
        cancellations[recordId] = cancellation
        val record = repository.startHlsTransfer(recordId)
        if (record == null) {
            cancellations.remove(recordId, cancellation)
            requestContexts.remove(recordId)
            return
        }
        try {
            cancellation.throwIfCancelled()
            publishProgress(record, record.bytesDownloaded, 0, 0)
            val packageDownloader = HlsPackageDownloader(managedDirectory)
            val requestContext = requestContexts[recordId]
            val requestHeadersFor: (String) -> Map<String, String> = { targetUrl ->
                requestContext?.headersFor(targetUrl).orEmpty()
            }
            if (requestedSelection != null) {
                packageDownloader.persistSelection(recordId, requestedSelection)
            }
            val selectedStreams = requestedSelection ?: packageDownloader.loadPersistedSelection(recordId)
            val persistedLiveCapture = packageDownloader.hasPersistedLiveCapture(recordId)
            val live = persistedLiveCapture || isLiveSource(record.url, cancellation, selectedStreams, requestHeadersFor).also { detectedLive ->
                if (detectedLive) packageDownloader.markLiveCaptureIntent(recordId)
            }
            val result = if (live) {
                publishProgress(record, record.bytesDownloaded, 0, 0, liveCapture = true)
                packageDownloader.captureLive(
                    recordId, record.url, cancellation,
                    selection = selectedStreams, requestHeadersFor = requestHeadersFor
                ) { progress ->
                    cancellation.throwIfCancelled()
                    repository.updateHlsProgress(recordId, progress.bytesDownloaded)
                    publishProgress(
                        record, progress.bytesDownloaded, progress.completedSegments,
                        progress.totalSegments, liveCapture = true
                    )
                }
            } else {
                packageDownloader.downloadVod(
                    recordId, record.url, cancellation,
                    selection = selectedStreams, requestHeadersFor = requestHeadersFor
                ) { progress ->
                    cancellation.throwIfCancelled()
                    repository.updateHlsProgress(recordId, progress.bytesDownloaded)
                    publishProgress(
                        record, progress.bytesDownloaded, progress.completedSegments,
                        progress.totalSegments
                    )
                }
            }
            cancellation.throwIfCancelled()
            repository.markVerifying(recordId)
            publishProgress(record, result.sizeBytes, result.totalSegments, result.totalSegments)
            val pending = repository.markPackagePendingPlaybackValidation(recordId, result.directory)
                ?: throw IllegalStateException("Unable to save the structurally validated HLS package.")
            check(pending.status == VideoStatus.PENDING_PLAYER_VALIDATION) {
                pending.lastError.ifBlank { "HLS package validation failed." }
            }
            val legacyFile = File(managedDirectory, "rain-video-$recordId.mp4")
            if (legacyFile.exists() && ManagedVideoPathPolicy.isManagedFile(managedDirectory, legacyFile)) {
                check(legacyFile.delete()) { "Unable to remove the replaced legacy HLS MP4 file." }
            }
            publishRecordState(recordId)
        } catch (error: Exception) {
            if (cancellation.isTimeoutRequested() || error is HlsServiceTimeoutException) {
                Thread.interrupted()
                repository.markFailed(
                    recordId,
                    "Android stopped the HLS foreground service. Verified segment checkpoints were retained; retry the task to resume."
                )
            } else if (cancellation.isCancelled()) {
                repository.markHlsCanceled(recordId)
            } else if (isInsufficientVideoStorage(error)) {
                repository.markPausedForStorage(recordId, safeError(error))
            } else if (repository.get(recordId)?.status != VideoStatus.FAILED_CORRUPTED) {
                repository.markFailed(recordId, safeError(error))
            }
            publishRecordState(recordId)
        } finally {
            cancellations.remove(recordId, cancellation)
            requestContexts.remove(recordId)
        }
    }

    private fun isLiveSource(
        sourceUrl: String,
        cancellation: HlsDownloadCancellation,
        selection: HlsStreamSelection?,
        requestHeadersFor: (String) -> Map<String, String>
    ): Boolean {
        cancellation.throwIfCancelled()
        val fetched = retryHlsNetworkOperation(cancellation) {
            HlsPlaylistFetcher.fetch(sourceUrl, requestHeadersFor = requestHeadersFor)
        }
        val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content, allowLive = true)
        val mediaUrls = when (parsed) {
            is HlsParsedPlaylist.Media -> return !parsed.endList
            is HlsParsedPlaylist.Master -> {
                val requested = selection
                    ?: throw IllegalArgumentException("Select a video quality and supported tracks before downloading.")
                val selected = resolveHlsStreamSelection(parsed, requested)
                listOfNotNull(
                    selected.variant.url,
                    selected.audio?.url,
                    selected.subtitles?.url
                ).distinct()
            }
        }
        require(mediaUrls.isNotEmpty()) { "Selected HLS variant has no downloadable media streams." }
        var hasLiveStream = false
        mediaUrls.forEach { mediaUrl ->
            cancellation.throwIfCancelled()
            val child = retryHlsNetworkOperation(cancellation) {
                HlsPlaylistFetcher.fetch(mediaUrl, requestHeadersFor = requestHeadersFor)
            }
            val media = HlsPlaylistParser.parse(child.finalUrl, child.content, allowLive = true)
            require(media is HlsParsedPlaylist.Media) { "Nested HLS master playlists are not supported." }
            if (!media.endList) hasLiveStream = true
        }
        return hasLiveStream
    }

    private fun publishProgress(
        record: VideoRecord,
        bytes: Long,
        completedSegments: Int,
        totalSegments: Int,
        liveCapture: Boolean = false
    ) {
        val percent = if (totalSegments > 0) {
            (completedSegments * 100 / totalSegments).coerceIn(0, 100)
        } else 0
        val notification = buildProgressNotification(record.title, percent, bytes, completedSegments, totalSegments, liveCapture, record.id)
        notificationManager.notify(FOREGROUND_NOTIFICATION_ID, notification)
    }

    private fun buildProgressNotification(
        title: String?,
        percent: Int? = null,
        bytes: Long = 0L,
        completedSegments: Int = 0,
        totalSegments: Int = 0,
        liveCapture: Boolean = false,
        activeRecordId: String? = null
    ): Notification {
        val libraryIntent = Intent(this, VideoLibraryActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            this,
            FOREGROUND_NOTIFICATION_ID,
            libraryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this,
            FOREGROUND_NOTIFICATION_ID + 1,
            Intent(this, HlsDownloadService::class.java)
                .setAction(ACTION_CANCEL_ALL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopLiveIntent = PendingIntent.getService(
            this,
            FOREGROUND_NOTIFICATION_ID + 2,
            Intent(this, HlsDownloadService::class.java)
                .setAction(ACTION_STOP_LIVE)
                .putExtra(EXTRA_RECORD_ID, activeRecordId.orEmpty()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title?.take(120) ?: "RAIN กำลังเก็บวิดีโอออฟไลน์")
            .setContentText(
                if (totalSegments > 0) {
                    "$completedSegments/$totalSegments segments · ${formatBytes(bytes)}"
                } else "กำลังเตรียมการเก็บวิดีโอออฟไลน์"
            )
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, percent ?: 0, percent == null)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "ยกเลิกทั้งหมด",
                    cancelIntent
                ).build()
            )
            .apply {
                if (liveCapture && !activeRecordId.isNullOrBlank()) {
                    addAction(
                        Notification.Action.Builder(
                            android.R.drawable.ic_media_pause,
                            "หยุดและบันทึก",
                            stopLiveIntent
                        ).build()
                    )
                }
            }
            .build()
    }

    private fun publishRecordState(recordId: String) {
        val record = repository.get(recordId) ?: return
        if (record.status !in FINAL_STATUSES) return
        val contentIntent = PendingIntent.getActivity(
            this,
            record.id.hashCode(),
            Intent(this, VideoLibraryActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val succeeded = record.status == VideoStatus.READY
        val pendingPlayerValidation = record.status == VideoStatus.PENDING_PLAYER_VALIDATION
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(
                if (succeeded || pendingPlayerValidation) android.R.drawable.stat_sys_download_done
                else android.R.drawable.stat_notify_error
            )
            .setContentTitle(
                when {
                    succeeded -> "เก็บวิดีโอออฟไลน์พร้อมใช้งานแล้ว"
                    pendingPlayerValidation -> "เก็บแพ็กเกจแล้ว · รอตรวจสอบการเล่น"
                    record.status == VideoStatus.CANCELED -> "ยกเลิกการเก็บวิดีโอแล้ว"
                    record.status == VideoStatus.PAUSED_STORAGE -> "หยุดเก็บวิดีโอชั่วคราว: พื้นที่ไม่เพียงพอ"
                    else -> "เก็บวิดีโอออฟไลน์ไม่สำเร็จ"
                }
            )
            .setContentText(
                when {
                    succeeded -> record.title.take(120)
                    pendingPlayerValidation -> "เปิดวิดีโอใน RAIN Player เพื่อตรวจสอบครั้งแรก"
                    else -> record.lastError.ifBlank { record.title }.take(160)
                }
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        runCatching { notificationManager.notify(record.id.hashCode(), notification) }
    }

    private fun stopWhenIdle(startId: Int) {
        if (cancellations.isEmpty()) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
        }
    }

    private fun createNotificationChannel() {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "RAIN Offline Videos",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progress and completion of user-authorized offline video saves"
            }
        )
    }

    private fun safeError(error: Throwable): String {
        val message = error.message ?: error.javaClass.simpleName
        return if (message.contains("401") || message.contains("403")) {
            "แหล่งวิดีโอนี้จำกัดการเก็บออฟไลน์ RAIN ไม่สามารถข้ามข้อจำกัดได้"
        } else {
            VideoDownloadErrorSanitizer.sanitize(message, 512)
        }
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1_048_576L -> "${bytes.coerceAtLeast(0L) / 1024L} KB"
        bytes < 1_073_741_824L -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
        else -> String.format(java.util.Locale.ROOT, "%.2f GB", bytes / 1_073_741_824.0)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTimeout(startId: Int, fgsType: Int) {
        shuttingDown = true
        cancellations.values.forEach(HlsDownloadCancellation::requestTimeout)
        worker.shutdownNow()
        stopSelf(startId)
        super.onTimeout(startId, fgsType)
    }

    override fun onDestroy() {
        shuttingDown = true
        cancellations.values.forEach(HlsDownloadCancellation::cancel)
        worker.shutdownNow()
        if (::storage.isInitialized) {
            val storageToClose = storage
            Thread({
                var interrupted = false
                while (!worker.isTerminated) {
                    try {
                        worker.awaitTermination(1L, TimeUnit.SECONDS)
                    } catch (_: InterruptedException) {
                        interrupted = true
                    }
                }
                runCatching { storageToClose.close() }
                if (interrupted) Thread.currentThread().interrupt()
            }, "rain-hls-storage-close").start()
        }
        requestContexts.clear()
        serviceRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var serviceRunning = false
        private val requestContexts = ConcurrentHashMap<String, AuthorizedMediaRequestContext>()

        fun isRunning(): Boolean = serviceRunning

        private const val CHANNEL_ID = "rain_hls_downloads"
        private const val FOREGROUND_NOTIFICATION_ID = 3701
        private const val ACTION_START = "com.rain.browser.action.HLS_START"
        private const val ACTION_CANCEL = "com.rain.browser.action.HLS_CANCEL"
        private const val ACTION_CANCEL_ALL = "com.rain.browser.action.HLS_CANCEL_ALL"
        private const val ACTION_STOP_LIVE = "com.rain.browser.action.HLS_STOP_LIVE"
        private const val ACTION_RECOVER = "com.rain.browser.action.HLS_RECOVER"
        private const val EXTRA_RECORD_ID = "rain_extra_hls_record_id"
        private const val EXTRA_VARIANT_ID = "rain_extra_hls_variant_id"
        private const val EXTRA_AUDIO_RENDITION_ID = "rain_extra_hls_audio_rendition_id"
        private const val EXTRA_SUBTITLE_RENDITION_ID = "rain_extra_hls_subtitle_rendition_id"
        private val ACTIVE_STATUSES = setOf(VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING)
        private val FINAL_STATUSES = setOf(
            VideoStatus.READY,
            VideoStatus.PENDING_PLAYER_VALIDATION,
            VideoStatus.FAILED,
            VideoStatus.FAILED_CORRUPTED,
            VideoStatus.CANCELED,
            VideoStatus.PAUSED_STORAGE
        )

        fun start(
            context: Context,
            recordId: String,
            selection: HlsStreamSelection? = null
        ) {
            startInternal(context, recordId, selection, null)
        }

        internal fun startAuthorized(
            context: Context,
            recordId: String,
            selection: HlsStreamSelection?,
            requestContext: AuthorizedMediaRequestContext?
        ) {
            startInternal(context, recordId, selection, requestContext)
        }

        private fun startInternal(
            context: Context,
            recordId: String,
            selection: HlsStreamSelection?,
            requestContext: AuthorizedMediaRequestContext?
        ) {
            requestContexts.remove(recordId)
            requestContext?.let { requestContexts[recordId] = it }
            val intent = Intent(context, HlsDownloadService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RECORD_ID, recordId)
            selection?.let {
                intent.putExtra(EXTRA_VARIANT_ID, it.variantId)
                intent.putExtra(EXTRA_AUDIO_RENDITION_ID, it.audioRenditionId)
                intent.putExtra(EXTRA_SUBTITLE_RENDITION_ID, it.subtitleRenditionId)
            }
            try {
                context.startForegroundService(intent)
            } catch (error: Exception) {
                requestContexts.remove(recordId)
                throw error
            }
        }

        private fun Intent.toHlsStreamSelection(): HlsStreamSelection? {
            val variantId = getStringExtra(EXTRA_VARIANT_ID) ?: return null
            return HlsStreamSelection(
                variantId = variantId,
                audioRenditionId = getStringExtra(EXTRA_AUDIO_RENDITION_ID),
                subtitleRenditionId = getStringExtra(EXTRA_SUBTITLE_RENDITION_ID)
            )
        }

        fun stopLive(context: Context, recordId: String) {
            val intent = Intent(context, HlsDownloadService::class.java)
                .setAction(ACTION_STOP_LIVE)
                .putExtra(EXTRA_RECORD_ID, recordId)
            context.startForegroundService(intent)
        }

        fun cancel(context: Context, recordId: String) {
            val intent = Intent(context, HlsDownloadService::class.java)
                .setAction(ACTION_CANCEL)
                .putExtra(EXTRA_RECORD_ID, recordId)
            context.startForegroundService(intent)
        }

        fun cancelAll(context: Context) {
            context.startForegroundService(
                Intent(context, HlsDownloadService::class.java).setAction(ACTION_CANCEL_ALL)
            )
        }

        fun recover(context: Context) {
            context.startForegroundService(
                Intent(context, HlsDownloadService::class.java).setAction(ACTION_RECOVER)
            )
        }
    }
}
