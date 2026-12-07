package com.rain.browser

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.app.PendingIntent
import android.app.RemoteAction
import android.content.pm.ActivityInfo
import android.app.AlertDialog
import android.app.DownloadManager
import android.app.LocaleManager
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.Parcel
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.LocaleList
import android.os.Environment
import android.provider.Settings
import android.print.PrintManager
import android.print.PrintAttributes
import android.view.KeyEvent
import android.util.Rational
import android.util.Base64
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.content.ClipData
import android.provider.MediaStore
import androidx.core.content.FileProvider
import android.speech.RecognizerIntent
import android.widget.LinearLayout
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import android.content.Intent
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import com.rain.browser.browser.BrowserTab
import com.rain.browser.browser.NavigationGuardPolicy
import com.rain.browser.browser.BrowserUrlResolver
import com.rain.browser.browser.DesktopModeManager
import com.rain.browser.browser.SearchEngine
import com.rain.browser.browser.TabManager
import com.rain.browser.browser.WebViewCallbacks
import com.rain.browser.browser.WebViewFactory
import com.rain.browser.downloads.DownloadPolicy
import com.rain.browser.network.WebProtectionManager
import com.rain.browser.network.WebProtectionPresentation
import com.rain.browser.permissions.PermissionManager
import com.rain.browser.data.BookmarkRepository
import com.rain.browser.data.DownloadRepository
import com.rain.browser.data.DownloadEntry
import com.rain.browser.data.HistoryRepository
import com.rain.browser.data.SettingsRepository
import com.rain.browser.data.ResumeRepository
import com.rain.browser.data.RecentlyClosedRepository
import com.rain.browser.data.TabSessionRepository
import com.rain.browser.data.TabGroupRepository
import com.rain.browser.data.TabGroup
import com.rain.browser.data.TabSessionEntry
import com.rain.browser.data.SavedPageRepository
import com.rain.browser.data.AudioRepository
import com.rain.browser.data.AudioStatus
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.SqliteStorage
import com.rain.browser.player.VideoPlayerActivity
import com.rain.browser.downloads.VideoDownloadErrorSanitizer
import com.rain.browser.downloads.DownloadQueueManager
import com.rain.browser.downloads.VideoDownloadBootReceiver
import com.rain.browser.downloads.VideoContainerValidator
import com.rain.browser.downloads.ManagedVideoPathPolicy
import com.rain.browser.data.VideoStatus
import com.rain.browser.data.VideoRecord
import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.DASH_MEDIA_MIME_TYPE
import com.rain.browser.library.VideoLibraryActivity
import com.rain.browser.player.RainPlayerView
import com.rain.browser.player.VideoDetectionPipeline
import com.rain.browser.player.DefaultVideoDetectionStrategies
import com.rain.browser.downloads.VideoSourceValidator
import com.rain.browser.downloads.VideoPlaybackSourceResolver
import com.rain.browser.downloads.VideoPlaybackFormat
import com.rain.browser.downloads.HlsPlaylistUrlPolicy
import com.rain.browser.downloads.VideoDownloadCoordinator
import com.rain.browser.downloads.AuthorizedMediaRequestContext
import com.rain.browser.downloads.MediaCandidateAggregator
import com.rain.browser.downloads.HlsPlaylistRegistry
import com.rain.browser.downloads.MediaNetworkObservationRegistry
import com.rain.browser.player.VideoDetectionSourceProvider
import com.rain.browser.player.OnlineVideoBridgeEnhancementScript
import com.rain.browser.downloads.HlsPlaylistFetcher
import com.rain.browser.downloads.DashManifestParser
import com.rain.browser.downloads.DashManifest
import com.rain.browser.downloads.DashRepresentation
import com.rain.browser.downloads.DashRepresentationSelection
import com.rain.browser.downloads.DashSegmentDownloader
import com.rain.browser.downloads.MediaRequestCancellation
import com.rain.browser.downloads.HlsPlaylistParser
import com.rain.browser.downloads.HlsParsedPlaylist
import com.rain.browser.downloads.HlsVariant
import com.rain.browser.downloads.HlsStreamSelection
import com.rain.browser.downloads.resolveHlsStreamSelection
import java.util.concurrent.ConcurrentHashMap
import java.util.WeakHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.security.MessageDigest
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : Activity(), WebViewCallbacks {
    private lateinit var tabManager: TabManager
    private lateinit var desktopModeManager: DesktopModeManager
    private lateinit var webViewFactory: WebViewFactory
    private lateinit var webViewContainer: FrameLayout
    private lateinit var addressInput: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var modeText: TextView
    private lateinit var tabsButton: Button
    private lateinit var topTabsButton: TextView
    private lateinit var reloadButton: Button
    private lateinit var searchEngineButton: Button
    private lateinit var permissionManager: PermissionManager
    private lateinit var bookmarkRepository: BookmarkRepository
    private lateinit var historyRepository: HistoryRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var resumeRepository: ResumeRepository
    private lateinit var tabSessionRepository: TabSessionRepository
    private lateinit var recentlyClosedRepository: RecentlyClosedRepository
    private lateinit var downloadRepository: DownloadRepository
    private lateinit var tabGroupRepository: TabGroupRepository
    private lateinit var savedPageRepository: SavedPageRepository
    private var videoRepository: VideoRepository? = null
    private var audioRepository: AudioRepository? = null
    private var pendingAudioDownload: PendingAudioDownload? = null
    private var pendingDashDownload: PendingDashDownload? = null
    private var videoDownloadCoordinator: VideoDownloadCoordinator? = null
    private var pendingVideoDownload: PendingVideoDownload? = null
    private val storageExecutor = Executors.newSingleThreadExecutor()
    private val hlsExecutor = Executors.newSingleThreadExecutor()
    private val hlsPlaylistRegistries = ConcurrentHashMap<WebView, HlsPlaylistRegistry>()
    private val downloadMediaCandidates = ConcurrentHashMap<WebView, MediaCandidateAggregator>()
    private val networkObservationRegistries = ConcurrentHashMap<WebView, MediaNetworkObservationRegistry>()
    private val pendingAllowedNavigationUrls = WeakHashMap<WebView, String>()
    private val systemBackCallback = OnBackInvokedCallback { handleSystemBack() }
    private var fullscreenCustomView: View? = null
    private var fullscreenCustomViewCallback: WebChromeClient.CustomViewCallback? = null
    private var fullscreenOwner: WebView? = null
    private var previousRequestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    private data class PendingWebPermission(
        val request: PermissionRequest,
        val origin: String,
        val resources: Array<String>,
        val sitePermissions: List<PermissionManager.SitePermission>,
        val androidPermissions: Array<String>
    )

    private data class PendingGeoPermission(
        val origin: String,
        val callback: GeolocationPermissions.Callback
    )

    private var pendingWebPermission: PendingWebPermission? = null
    private var pendingGeoPermission: PendingGeoPermission? = null
    private var lastWebProtectionUrl: String? = null
    private var lastWebProtectionPageUrl: String? = null
    private var lastWebProtectionView: WebView? = null
    private var lastWebProtectionDecision: WebProtectionManager.Decision? = null
    private var searchEngine = SearchEngine.GOOGLE

    private data class HomeShortcut(val name: String, val url: String)

    private data class PendingVideoDownload(
        val url: String,
        val title: String,
        val mimeType: String,
        val userAgent: String,
        val selection: MediaCandidateSelection? = null
    )

    private data class PendingAudioDownload(
        val url: String,
        val title: String,
        val mimeType: String,
        val userAgent: String,
        val selection: MediaCandidateSelection? = null
    )

    private data class PendingDashManifest(
        val source: DetectedMediaSource,
        val userAgent: String,
        val candidateSelection: MediaCandidateSelection?,
        val requestContext: AuthorizedMediaRequestContext?,
        val manifest: DashManifest
    )

    private data class PendingDashDownload(
        val source: DetectedMediaSource,
        val userAgent: String,
        val candidateSelection: MediaCandidateSelection?,
        val requestContext: AuthorizedMediaRequestContext?,
        val representationSelection: DashRepresentationSelection
    )

    private data class MediaCandidateSelection(
        val webView: WebView,
        val candidateId: String,
        val pageUrl: String
    )

    private data class DetectedMediaSource(
        val url: String,
        val title: String,
        val mimeType: String,
        val videoIndex: Int,
        val width: Int,
        val height: Int,
        val qualityLabel: String,
        val mediaTag: String = "video",
        val elementId: String = "",
        val sourceRevision: String = "",
        val candidateId: String = "",
        val pageUrl: String = ""
    )

    private data class DetectedMediaOption(
        val label: String,
        val directSource: DetectedMediaSource? = null,
        val hlsUrl: String? = null,
        val dashSource: DetectedMediaSource? = null,
        val unavailableReason: String? = null,
        val candidateId: String? = null
    )

    private enum class VideoFitMode { FIT, CROP }

    private var videoFitMode = VideoFitMode.FIT
    private var pendingCameraImageUri: Uri? = null
    private var pendingCameraImageFile: File? = null
    private val playerValidationExecutor = Executors.newCachedThreadPool()
    private val pipelineTimeoutExecutor = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "rain-player-pipeline-timeouts").apply { isDaemon = true }
    }
    private val onlinePlayerHandler = Handler(Looper.getMainLooper())
    private var onlinePlayerStartupTimeout: Runnable? = null
    private lateinit var onlineVideoDetectionPipeline: VideoDetectionPipeline
    private data class PendingOnlinePipelineSession(
        val webView: WebView,
        val elementId: String,
        val rawSource: String,
        val sourceRevision: String,
        val isIframe: Boolean,
        val pageUrl: String,
        val payload: JSONObject,
        val handoffKey: String
    )
    private data class ExternalPauseTarget(
        val webView: WebView,
        val elementId: String,
        val elementSource: String,
        val sourceRevision: String
    )
    private val onlinePipelineSessions = ConcurrentHashMap<String, PendingOnlinePipelineSession>()
    @Volatile
    private var onlinePipelineGeneration = 0L
    private var pendingExternalPlayerSessionId: String? = null
    private val externalPlayerRequestCode = 9021
    private val websiteFallbackHandoffKeys = ConcurrentHashMap.newKeySet<String>()
    private val externalPauseTargets = ConcurrentHashMap<String, ExternalPauseTarget>()
    private var onlineFullscreenSequence = 0L
    private val pendingOnlineHandoffs = ConcurrentHashMap.newKeySet<String>()
    private val fullscreenVideoPayloads = ConcurrentHashMap<WebView, JSONObject>()
    private var onlinePlayerView: RainPlayerView? = null
    private var onlinePlayerHandoffKey: String? = null
    private var onlinePlayerWebView: WebView? = null
    private var onlinePlayerElementId: String? = null
    private var onlinePlayerSource: String? = null
    private var onlinePlayerRawSource: String? = null
    private var onlinePlayerElementSource: String? = null
    private var onlinePlayerSourceRevision: String? = null
    private var onlinePlayerFullscreen = false
    private var onlinePlayerPip = false
    private var onlinePlayerPlaybackConfirmed = false
    private var onlinePlayerLastGeometry: JSONObject? = null
    private var resumeOnlinePlayerOnReturn = false


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 11, 32)
        window.navigationBarColor = Color.rgb(7, 11, 32)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContentView(R.layout.activity_main)
        applyImmersiveFullscreen()
        configureTopToolbar()

        tabManager = TabManager()
        desktopModeManager = DesktopModeManager(this)
        permissionManager = PermissionManager(this)
        val storage = SqliteStorage(this)
        savedPageRepository = SavedPageRepository(this, storage)
        webViewFactory = WebViewFactory(this)
        initializeOnlineVideoDetectionPipeline()
        bookmarkRepository = BookmarkRepository(storage)
        historyRepository = HistoryRepository(storage)
        settingsRepository = SettingsRepository(storage)
        resumeRepository = ResumeRepository(storage)
        tabSessionRepository = TabSessionRepository(storage)
        recentlyClosedRepository = RecentlyClosedRepository(storage)
        downloadRepository = DownloadRepository(storage, contentResolver)
        tabGroupRepository = TabGroupRepository(storage)
        getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.let { musicDirectory ->
            audioRepository = AudioRepository(storage, File(musicDirectory, "RAIN"))
        }
        getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.let { moviesDirectory ->
            val managedVideoDirectory = File(moviesDirectory, "RAIN")
            videoRepository = VideoRepository(storage, managedVideoDirectory)
            videoDownloadCoordinator = VideoDownloadCoordinator(
                this,
                videoRepository!!,
                managedVideoDirectory
            )
        }
        val bootPreferences = getSharedPreferences(
            VideoDownloadBootReceiver.PREFERENCES,
            MODE_PRIVATE
        )
        val pendingRebootResumeIds = bootPreferences
            .getStringSet(VideoDownloadBootReceiver.PENDING_RESUME_IDS, emptySet())
            .orEmpty()
            .toList()
        videoDownloadCoordinator?.let { coordinator ->
            storageExecutor.execute {
                // Redact legacy HLS URLs before any queue or library recovery.
                runCatching { videoRepository?.redactLegacyHlsSourceUrls() }
                // Reconcile legacy DownloadManager requests on every startup.
                runCatching { coordinator.reconcileAll() }
                runCatching { DownloadQueueManager.reconcilePlayerReady(applicationContext) }
                runCatching { DownloadQueueManager.reconcileInterruptedTasks(applicationContext) }

                val bootInterruptedRecords = pendingRebootResumeIds.mapNotNull { id ->
                    videoRepository?.get(id)?.takeIf {
                        it.status in setOf(VideoStatus.CANCELED, VideoStatus.NEEDS_AUTHORIZATION)
                    }
                }
                val interruptedRecords = bootInterruptedRecords.distinctBy { it.id }

                if (interruptedRecords.isNotEmpty()) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            showRebootResumePrompt(interruptedRecords)
                        }
                    }
                } else {
                    bootPreferences.edit()
                        .remove(VideoDownloadBootReceiver.PENDING_RESUME_IDS)
                        .apply()
                }
            }
        }
        videoFitMode = runCatching {
            VideoFitMode.valueOf(
                getSharedPreferences(VIDEO_DISPLAY_PREFS, MODE_PRIVATE)
                    .getString(VIDEO_DISPLAY_KEY, VideoFitMode.FIT.name)
                    .orEmpty()
            )
        }.getOrDefault(VideoFitMode.FIT)
        searchEngine = runCatching { SearchEngine.valueOf(settingsRepository.searchEngine) }.getOrDefault(SearchEngine.GOOGLE)
        pendingCameraImageUri = savedInstanceState?.getString(STATE_PENDING_CAMERA_URI)?.let(Uri::parse)
        pendingCameraImageFile = savedInstanceState?.getString(STATE_PENDING_CAMERA_FILE)?.let(::File)
        applyAutomaticHistoryRetention()
        cleanupExpiredResumeEntries()
        bindViews()
        bindActions()
        restoreTabs()
        handleVideoNotificationIntent(intent)
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            systemBackCallback
        )
    }

    private fun showRebootResumePrompt(records: List<VideoRecord>) {
        getSharedPreferences(VideoDownloadBootReceiver.PREFERENCES, MODE_PRIVATE)
            .edit()
            .remove(VideoDownloadBootReceiver.PENDING_RESUME_IDS)
            .apply()
        if (records.isEmpty()) return
        RainAlertDialogBuilder(this)
            .setTitle("ดาวน์โหลดหยุดหลังรีสตาร์ต")
            .setMessage(
                "มีรายการดาวน์โหลด ${records.size} รายการที่ต้องยืนยันแหล่งสื่ออีกครั้ง " +
                    "เพื่อป้องกันการใช้ลิงก์หรือข้อมูลเข้าสู่ระบบที่หมดอายุ กรุณาเปิดหน้าเว็บต้นทางและเริ่มดาวน์โหลดใหม่"
            )
            .setNegativeButton(R.string.dialog_close, null)
            .setPositiveButton("เปิดคลังวิดีโอ") { _, _ -> launchVideoLibrary() }
            .show()
    }

    private fun bindViews() {
        webViewContainer = findViewById(R.id.webview_container)
        addressInput = findViewById(R.id.address_input)
        progressBar = findViewById(R.id.page_progress)
        statusText = findViewById(R.id.status_text)
        modeText = findViewById(R.id.mode_text)
        tabsButton = findViewById(R.id.tabs_button)
        topTabsButton = findViewById(R.id.top_tabs_button)
        reloadButton = findViewById(R.id.reload_button)
        searchEngineButton = findViewById(R.id.search_engine_button)
        updateSearchEngineButton()
    }

    private fun bindActions() {
        findViewById<View>(R.id.menu_button).setOnClickListener { showBrowserMenu() }
        findViewById<View>(R.id.rain_logo).setOnClickListener { loadHome() }
        findViewById<View>(R.id.top_new_tab_button).setOnClickListener { createTab() }
        topTabsButton.setOnClickListener { showTabsDialog() }
        findViewById<Button>(R.id.back_button).setOnClickListener {
            tabManager.activeTab?.webView?.let { if (it.canGoBack()) it.goBack() }
            updateBrowserControls()
        }
        findViewById<Button>(R.id.forward_button).setOnClickListener {
            tabManager.activeTab?.webView?.let { if (it.canGoForward()) it.goForward() }
            updateBrowserControls()
        }
        reloadButton.setOnClickListener {
            val webView = tabManager.activeTab?.webView ?: return@setOnClickListener
            if (tabManager.activeTab?.isLoading == true) webView.stopLoading() else webView.reload()
            updateBrowserControls()
        }
        findViewById<Button>(R.id.home_button).setOnClickListener { loadHome() }
        findViewById<Button>(R.id.new_tab_button).setOnClickListener { createTab() }
        tabsButton.setOnClickListener { showTabsDialog() }
        searchEngineButton.setOnClickListener { toggleSearchEngine() }
        findViewById<Button>(R.id.desktop_button).setOnClickListener { toggleDesktopMode() }
        findViewById<Button>(R.id.zoom_out_button).setOnClickListener {
            tabManager.activeTab?.webView?.zoomOut()
        }
        findViewById<Button>(R.id.zoom_in_button).setOnClickListener {
            tabManager.activeTab?.webView?.zoomIn()
        }
        findViewById<Button>(R.id.text_out_button).setOnClickListener { changeTextZoom(-10) }
        findViewById<Button>(R.id.text_in_button).setOnClickListener { changeTextZoom(10) }
        findViewById<Button>(R.id.private_button).setOnClickListener {
            startActivity(Intent(this, com.rain.browser.privacy.PrivateBrowsingActivity::class.java))
        }
        findViewById<Button>(R.id.protection_button).setOnClickListener { showProtectionDialog() }
        findViewById<Button>(R.id.permissions_button).setOnClickListener { showSitePermissionManager() }
        findViewById<Button>(R.id.bookmarks_button).setOnClickListener { showBookmarksDialog() }
        findViewById<Button>(R.id.history_button).setOnClickListener { showHistoryDialog() }
        findViewById<Button>(R.id.resume_button).setOnClickListener { showResumeDialog() }
        findViewById<Button>(R.id.settings_button).setOnClickListener { showSettingsDialog() }

        addressInput.setOnEditorActionListener { _, actionId, event ->
            val isGo = actionId == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isGo) {
                openAddress()
                true
            } else {
                false
            }
        }
    }

    private fun configureTopToolbar() {
        val root = findViewById<View>(R.id.root_container)
        val toolbar = findViewById<View>(R.id.top_toolbar)
        val density = resources.displayMetrics.density
        val minimumHeight = (48 * density).toInt()
        val targetHeight = (resources.displayMetrics.heightPixels * 0.08f)
            .toInt()
            .coerceAtLeast(minimumHeight)
        toolbar.layoutParams = toolbar.layoutParams.apply { height = targetHeight }

        val startPadding = (8 * density).toInt()
        val endPadding = (6 * density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val statusTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            val cutoutTop = insets.getInsets(WindowInsetsCompat.Type.displayCutout()).top
            view.setPadding(view.paddingLeft, maxOf(statusTop, cutoutTop), view.paddingRight, view.paddingBottom)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(toolbar) { view, insets ->
            val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            view.setPadding(startPadding + cutout.left, 0, endPadding + cutout.right, 0)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun detectVideosOnCurrentPage() {
        val tab = tabManager.activeTab ?: return
        val webView = tab.webView
        val pageTitle = tab.title.ifBlank { tab.url }
        val pageUrlAtScan = webView.url.orEmpty()
        webView.evaluateJavascript(VIDEO_SOURCE_SCAN_SCRIPT) { encodedResult ->
            if (isFinishing || isDestroyed) return@evaluateJavascript
            if (tabManager.findByWebView(webView) == null || webView.url.orEmpty() != pageUrlAtScan) {
                Toast.makeText(this, "หน้าเว็บเปลี่ยนไปแล้ว กรุณาตรวจจับสื่ออีกครั้ง", Toast.LENGTH_SHORT).show()
                return@evaluateJavascript
            }
            val sources = runCatching {
                val decoded = JSONTokener(encodedResult).nextValue() as? String
                    ?: throw IllegalArgumentException("Invalid media detection response.")
                val payload = JSONArray(decoded)
                buildList {
                    for (index in 0 until payload.length()) {
                        val item = payload.optJSONObject(index) ?: continue
                        val url = item.optString("src").trim()
                        val declaredMime = item.optString("type")
                            .substringBefore(';')
                            .trim()
                            .lowercase()
                        val detectedMime = directMediaMime(url, declaredMime) ?: continue
                        val mediaIndex = item.optInt("videoIndex", -1)
                        if (mediaIndex < 0) continue
                        add(
                            DetectedMediaSource(
                                url = url,
                                title = item.optString("title").trim().ifBlank { pageTitle },
                                mimeType = detectedMime,
                                videoIndex = mediaIndex,
                                width = item.optString("width").toIntOrNull()?.takeIf { it > 0 } ?: 0,
                                height = item.optString("height").toIntOrNull()?.takeIf { it > 0 } ?: 0,
                                qualityLabel = item.optString("quality").trim().take(80),
                                mediaTag = item.optString("mediaTag").ifBlank { "video" },
                                elementId = item.optString("elementId"),
                                sourceRevision = item.optString("sourceRevision")
                            )
                        )
                    }
                }.distinctBy { it.url }
            }.getOrElse {
                Toast.makeText(this, "ไม่สามารถอ่านข้อมูลสื่อจากหน้านี้ได้", Toast.LENGTH_SHORT).show()
                return@evaluateJavascript
            }

            val tabKey = System.identityHashCode(webView).toString()
            val aggregator = downloadMediaCandidates.computeIfAbsent(webView) {
                MediaCandidateAggregator()
            }
            sources.forEach { source ->
                aggregator.upsert(
                    MediaCandidateAggregator.Observation(
                        url = source.url,
                        tabId = tabKey,
                        pageUrl = pageUrlAtScan,
                        method = "MANUAL_DOM",
                        mimeType = source.mimeType,
                        title = source.title,
                        width = source.width,
                        height = source.height,
                        sourceKind = source.mediaTag,
                        elementId = source.elementId,
                        sourceRevision = source.sourceRevision
                    )
                )
            }
            val hlsUrls = hlsPlaylistRegistries[webView]?.snapshot().orEmpty()
            hlsUrls.forEach { url ->
                aggregator.upsert(
                    MediaCandidateAggregator.Observation(
                        url = url,
                        tabId = tabKey,
                        pageUrl = pageUrlAtScan,
                        method = "HLS_REGISTRY",
                        mimeType = "application/vnd.apple.mpegurl",
                        title = pageTitle,
                        sourceKind = "hls"
                    )
                )
            }

            val candidates = aggregator.snapshot(tabKey)
            if (candidates.isEmpty()) {
                Toast.makeText(
                    this,
                    "ไม่พบสื่อที่รองรับในหน้านี้",
                    Toast.LENGTH_LONG
                ).show()
                return@evaluateJavascript
            }

            val options = candidates.map { candidate ->
                when (candidate.mediaKind) {
                    MediaCandidateAggregator.MediaKind.DIRECT_VIDEO -> {
                        val source = DetectedMediaSource(
                            url = candidate.rawUrl,
                            title = candidate.title,
                            mimeType = candidate.mimeType.orEmpty(),
                            videoIndex = -1,
                            width = candidate.width ?: 0,
                            height = candidate.height ?: 0,
                            qualityLabel = "",
                            mediaTag = "video",
                            elementId = candidate.elementId.orEmpty(),
                            sourceRevision = candidate.sourceRevision.orEmpty(),
                            candidateId = candidate.id,
                            pageUrl = candidate.pageUrl
                        )
                        val quality = if (source.width > 0 && source.height > 0) {
                            source.width.toString() + "×" + source.height
                        } else {
                            "ไม่ทราบความละเอียด"
                        }
                        DetectedMediaOption(
                            label = "Video · " + candidate.title + " · " + quality + "\n" + candidate.safeSourceLabel,
                            directSource = source,
                            candidateId = candidate.id
                        )
                    }
                    MediaCandidateAggregator.MediaKind.DIRECT_AUDIO -> {
                        val audioMime = supportedAudioMime(candidate.rawUrl, candidate.mimeType.orEmpty())
                        val source = DetectedMediaSource(
                            url = candidate.rawUrl,
                            title = candidate.title,
                            mimeType = audioMime.orEmpty(),
                            videoIndex = -1,
                            width = 0,
                            height = 0,
                            qualityLabel = "",
                            mediaTag = "audio",
                            elementId = candidate.elementId.orEmpty(),
                            sourceRevision = candidate.sourceRevision.orEmpty(),
                            candidateId = candidate.id,
                            pageUrl = candidate.pageUrl
                        )
                        DetectedMediaOption(
                            label = "Audio · " + candidate.title + "\n" + candidate.safeSourceLabel,
                            directSource = source.takeIf { audioMime != null },
                            unavailableReason = if (audioMime == null) {
                                "RAIN รองรับเฉพาะ MP3, AAC-LC (ADTS) และ M4A (AAC-LC) ในขณะนี้"
                            } else null,
                            candidateId = candidate.id
                        )
                    }
                    MediaCandidateAggregator.MediaKind.HLS_MASTER,
                    MediaCandidateAggregator.MediaKind.HLS_MEDIA,
                    MediaCandidateAggregator.MediaKind.HLS_UNKNOWN -> DetectedMediaOption(
                        label = "HLS · " + candidate.safeSourceLabel,
                        hlsUrl = candidate.rawUrl,
                        candidateId = candidate.id
                    )
                    MediaCandidateAggregator.MediaKind.DASH_MANIFEST -> {
                        val source = DetectedMediaSource(
                            url = candidate.rawUrl,
                            title = candidate.title,
                            mimeType = "application/dash+xml",
                            videoIndex = -1,
                            width = 0,
                            height = 0,
                            qualityLabel = "",
                            mediaTag = "dash",
                            elementId = candidate.elementId.orEmpty(),
                            sourceRevision = candidate.sourceRevision.orEmpty(),
                            candidateId = candidate.id,
                            pageUrl = candidate.pageUrl
                        )
                        DetectedMediaOption(
                            label = "DASH · " + candidate.safeSourceLabel,
                            dashSource = source,
                            candidateId = candidate.id
                        )
                    }
                    MediaCandidateAggregator.MediaKind.UNSUPPORTED -> DetectedMediaOption(
                        label = "Unsupported · " + candidate.safeSourceLabel,
                        unavailableReason = "รูปแบบสื่อนี้ยังไม่รองรับ หรือถูกระบุว่าเป็น Protected Source",
                        candidateId = candidate.id
                    )
                }
            }

            RainAlertDialogBuilder(this)
                .setTitle("เลือกสื่อที่ตรวจพบ")
                .setItems(options.map { it.label }.toTypedArray()) { _, which ->
                    if (tabManager.findByWebView(webView) == null || webView.url.orEmpty() != pageUrlAtScan) {
                        Toast.makeText(this, "รายการสื่อนี้หมดอายุแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }
                    options.getOrNull(which)?.let { selected ->
                        if (selected.candidateId?.let(aggregator::find) == null) {
                            Toast.makeText(this, "รายการสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                            return@setItems
                        }
                        when {
                            selected.unavailableReason != null ->
                                Toast.makeText(this, selected.unavailableReason, Toast.LENGTH_LONG).show()
                            selected.directSource != null -> {
                                if (selected.directSource.mediaTag == "audio") {
                                    showAudioDownloadConfirmation(selected.directSource, webView)
                                } else {
                                    showVideoDownloadConfirmation(selected.directSource, webView)
                                }
                            }
                            selected.dashSource != null -> showDashDownloadConfirmation(selected.dashSource, webView)
                            selected.hlsUrl != null -> showHlsDownloadConfirmation(
                                selected.hlsUrl,
                                pageTitle,
                                selected.candidateId?.let {
                                    MediaCandidateSelection(webView, it, pageUrlAtScan)
                                }
                            )
                        }
                    }
                }
                .setNegativeButton(R.string.dialog_cancel, null)
                .show()
        }
    }

    private fun isMediaCandidateCurrent(selection: MediaCandidateSelection): Boolean {
        return !isFinishing && !isDestroyed &&
            tabManager.findByWebView(selection.webView) != null &&
            selection.webView.url.orEmpty() == selection.pageUrl &&
            downloadMediaCandidates[selection.webView]?.find(selection.candidateId) != null
    }

    private fun showHlsDownloadConfirmation(
        url: String,
        pageTitle: String,
        selection: MediaCandidateSelection? = null
    ) {
        RainAlertDialogBuilder(this)
            .setTitle("ยืนยันสิทธิ์ในการเก็บ HLS ไว้ดูออฟไลน์")
            .setMessage(
                "โปรดยืนยันว่าคุณมีสิทธิ์เก็บวิดีโอนี้ไว้ดูออฟไลน์ RAIN จะใช้ข้อมูลคำขอที่จำเป็นเฉพาะตามขอบเขต Origin " +
                    "และจะไม่ส่งข้อมูลเข้าสู่ระบบไปยังโดเมนอื่น"
            )
            .setPositiveButton("ยืนยันและตรวจสอบ Playlist") { _, _ ->
                if (selection != null && !isMediaCandidateCurrent(selection)) {
                    Toast.makeText(this, "แหล่งสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val requestContext = selection?.let { selected ->
                    val candidate = downloadMediaCandidates[selected.webView]?.find(selected.candidateId)
                        ?: run {
                            Toast.makeText(this, "แหล่งสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                    val tab = tabManager.findByWebView(selected.webView)
                        ?: run {
                            Toast.makeText(this, "แท็บต้นทางถูกปิดแล้ว กรุณาตรวจจับสื่อใหม่", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                    if (candidate.tabId != tab.id.toString()) {
                        Toast.makeText(this, "แท็บต้นทางเปลี่ยนแปลงแล้ว กรุณาตรวจจับสื่อใหม่", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    val observedAuthorization =
                        networkObservationRegistries[selected.webView]?.authorizationForExact(url)
                    AuthorizedMediaRequestContext.fromWebView(
                        webView = selected.webView,
                        mediaUrl = url,
                        candidateFingerprint = candidate.sourceFingerprint,
                        tabId = tab.id.toString(),
                        userConfirmed = true,
                        observedRequestUrl = url.takeIf { observedAuthorization != null },
                        observedAuthorization = observedAuthorization
                    )
                }
                fetchAndParseHlsPlaylist(url, pageTitle, selection, requestContext)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun fetchAndParseHlsPlaylist(
        url: String,
        pageTitle: String,
        selection: MediaCandidateSelection? = null,
        requestContext: AuthorizedMediaRequestContext? = null
    ) {
        val progress = RainAlertDialogBuilder(this)
            .setTitle("กำลังตรวจสอบ HLS Playlist")
            .setMessage("กำลังตรวจสอบ Playlist ด้วยคำขอที่จำกัดตาม Origin")
            .setCancelable(false)
            .create()
        progress.show()
        hlsExecutor.execute {
            val result = runCatching {
                val playlist = HlsPlaylistFetcher.fetch(url, requestHeadersFor = { targetUrl -> requestContext?.headersFor(targetUrl).orEmpty() })
                playlist to HlsPlaylistParser.parse(playlist.finalUrl, playlist.content, allowLive = true)
            }
            runOnUiThread {
                progress.dismiss()
                if (isFinishing || isDestroyed) return@runOnUiThread
                result.onSuccess { (playlist, parsed) ->
                    when (parsed) {
                        is HlsParsedPlaylist.Master -> showHlsMasterPlaylistSummary(
                            playlist.finalUrl,
                            pageTitle,
                            parsed,
                            selection,
                            requestContext
                        )
                        is HlsParsedPlaylist.Media -> showHlsMediaPlaylistSummary(
                            playlist.finalUrl,
                            pageTitle,
                            parsed,
                            selection,
                            requestContext
                        )
                    }
                }.onFailure { error ->
                    val reason = error.message.orEmpty()
                    val message = when {
                        reason.contains("Live Playlist", ignoreCase = true) ->
                            "RAIN Player สามารถเล่น Live นี้ได้ แต่การเก็บ Live ไว้ดูออฟไลน์ยังไม่รองรับในรุ่นนี้"
                        reason.contains("rendition", ignoreCase = true) ->
                            "RAIN Player สามารถเล่นแหล่งนี้ได้ แต่ Offline Save ยังไม่รองรับ HLS ที่แยกแทร็กเสียงหรือคำบรรยายออกจากวิดีโอ"
                        else -> reason.ifBlank { "ไม่สามารถตรวจสอบ Playlist นี้ได้" }
                    }
                    RainAlertDialogBuilder(this)
                        .setTitle("ไม่สามารถเก็บ HLS นี้ไว้ออฟไลน์ได้")
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_close, null)
                        .show()
                }
            }
        }
    }

    private fun showHlsMasterPlaylistSummary(
        playlistUrl: String,
        pageTitle: String,
        playlist: HlsParsedPlaylist.Master,
        selection: MediaCandidateSelection? = null,
        requestContext: AuthorizedMediaRequestContext? = null
    ) {
        if (playlist.variants.isEmpty()) {
            showHlsSelectionError("Master Playlist ไม่มี Video Variant ที่รองรับ")
            return
        }
        val labels = playlist.variants.map { variant ->
            buildString {
                append(variant.label)
                if (variant.codecs.isNotBlank()) append(" · ${variant.codecs}")
            }
        }.toTypedArray()
        RainAlertDialogBuilder(this)
            .setTitle("เลือกคุณภาพวิดีโอ")
            .setMessage("เลือก Video Variant ที่ต้องการเก็บไว้ดูออฟไลน์")
            .setItems(labels) { _, index ->
                val variant = playlist.variants.getOrNull(index) ?: return@setItems
                chooseHlsAudioRendition(playlistUrl, pageTitle, playlist, variant, selection, requestContext)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun chooseHlsAudioRendition(
        playlistUrl: String,
        pageTitle: String,
        playlist: HlsParsedPlaylist.Master,
        variant: HlsVariant,
        candidateSelection: MediaCandidateSelection?,
        requestContext: AuthorizedMediaRequestContext?
    ) {
        val groupId = variant.audioGroup
        if (groupId == null) {
            chooseHlsSubtitleRendition(
                playlistUrl, pageTitle, playlist, variant, null, candidateSelection, requestContext
            )
            return
        }
        val audio = playlist.renditions.filter { it.type == "AUDIO" && it.groupId == groupId }
        if (audio.isEmpty()) {
            showHlsSelectionError("Video Variant นี้อ้างถึง Audio Group ที่ไม่มี Rendition รองรับ")
            return
        }
        val labels = audio.map { rendition ->
            buildString {
                append(rendition.name)
                rendition.language?.let { append(" · ").append(it) }
                if (rendition.isDefault) append(" · ค่าเริ่มต้น")
                if (rendition.url == null) append(" · เสียงรวมในวิดีโอ")
            }
        }.toTypedArray()
        RainAlertDialogBuilder(this)
            .setTitle("เลือกแทร็กเสียง")
            .setMessage("เลือกแทร็กเสียงหนึ่งรายการ รวมถึงค่าเริ่มต้นที่ระบุใน Manifest")
            .setItems(labels) { _, index ->
                val selected = audio.getOrNull(index) ?: return@setItems
                chooseHlsSubtitleRendition(
                    playlistUrl, pageTitle, playlist, variant, selected, candidateSelection, requestContext
                )
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun chooseHlsSubtitleRendition(
        playlistUrl: String,
        pageTitle: String,
        playlist: HlsParsedPlaylist.Master,
        variant: HlsVariant,
        audio: com.rain.browser.downloads.HlsRendition?,
        candidateSelection: MediaCandidateSelection?,
        requestContext: AuthorizedMediaRequestContext?
    ) {
        val groupId = variant.subtitleGroup
        val subtitles = if (groupId == null) emptyList() else {
            playlist.renditions.filter { it.type == "SUBTITLES" && it.groupId == groupId }
        }
        if (groupId != null && subtitles.isEmpty()) {
            showHlsSelectionError("Video Variant นี้อ้างถึง Subtitle Group ที่ไม่มี Rendition รองรับ")
            return
        }
        val labels = (listOf("ไม่ใช้คำบรรยาย") + subtitles.map { rendition ->
            buildString {
                append(rendition.name)
                rendition.language?.let { append(" · ").append(it) }
                if (rendition.isDefault) append(" · ค่าเริ่มต้น")
            }
        }).toTypedArray()
        RainAlertDialogBuilder(this)
            .setTitle("เลือกคำบรรยาย")
            .setMessage("คำบรรยายเป็นตัวเลือกเสริม")
            .setItems(labels) { _, index ->
                val subtitle = subtitles.getOrNull(index - 1)
                val streamSelection = HlsStreamSelection(
                    variantId = variant.stableId,
                    audioRenditionId = audio?.stableId,
                    subtitleRenditionId = subtitle?.stableId
                )
                val validation = runCatching { resolveHlsStreamSelection(playlist, streamSelection) }
                if (validation.isFailure) {
                    showHlsSelectionError(validation.exceptionOrNull()?.message ?: "การเลือก HLS ไม่ถูกต้อง")
                    return@setItems
                }
                val details = buildString {
                    appendLine("หน้า: $pageTitle")
                    appendLine("คุณภาพวิดีโอ: ${variant.label}")
                    appendLine("เสียง: ${audio?.name ?: "เสียงรวมในวิดีโอ"}")
                    appendLine("คำบรรยาย: ${subtitle?.name ?: "ไม่ใช้"}")
                    appendLine()
                    append("RAIN จะเก็บเฉพาะ Variant และ Rendition ที่เลือก")
                }
                showHlsPackageConfirmation(
                    playlistUrl, pageTitle, details, candidateSelection, streamSelection, requestContext
                )
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showHlsSelectionError(message: String) {
        RainAlertDialogBuilder(this)
            .setTitle("ไม่สามารถเลือก HLS ได้")
            .setMessage(message)
            .setPositiveButton(R.string.dialog_close, null)
            .show()
    }

    private fun showHlsMediaPlaylistSummary(
        playlistUrl: String,
        pageTitle: String,
        playlist: HlsParsedPlaylist.Media,
        selection: MediaCandidateSelection? = null,
        requestContext: AuthorizedMediaRequestContext? = null
    ) {
        val totalDuration = playlist.segments.sumOf { it.durationSeconds }
        val encryptedSegments = playlist.segments.count { it.key?.method == "AES-128" }
        val initializationSegments = playlist.segments.count { it.initializationMap != null }
        val details = buildString {
            appendLine("หน้า: $pageTitle")
            appendLine(if (playlist.endList) "ประเภท: HLS VOD" else "ประเภท: HLS Live")
            appendLine("Segments ใน Playlist: ${playlist.segments.size}")
            appendLine("ระยะเวลาใน Playlist: ${String.format(java.util.Locale.ROOT, "%.1f", totalDuration)} วินาที")
            appendLine("AES-128: $encryptedSegments segments")
            appendLine("fMP4 initialization map: $initializationSegments segments")
            appendLine()
            if (playlist.endList) {
                append("RAIN จะจัดเก็บ HLS เป็นแพ็กเกจสำหรับดูออฟไลน์")
            } else {
                append("RAIN จะเริ่มเก็บ Live หลังจากคุณยืนยัน และสามารถกด “หยุดและบันทึก” จากการแจ้งเตือนได้")
            }
        }
        showHlsPackageConfirmation(playlistUrl, pageTitle, details, selection, requestContext = requestContext)
    }

    private fun showHlsPackageConfirmation(
        playlistUrl: String,
        pageTitle: String,
        details: String,
        selection: MediaCandidateSelection? = null,
        streamSelection: HlsStreamSelection? = null,
        requestContext: AuthorizedMediaRequestContext? = null
    ) {
        RainAlertDialogBuilder(this)
            .setTitle("HLS พร้อมเก็บไว้ดูออฟไลน์")
            .setMessage(details)
            .setPositiveButton("ยืนยันและเก็บไว้ออฟไลน์") { _, _ ->
                if (selection != null && !isMediaCandidateCurrent(selection)) {
                    Toast.makeText(this, "แหล่งสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val repository = videoRepository
                if (repository == null) {
                    Toast.makeText(this, "พื้นที่จัดเก็บวิดีโอของแอปยังไม่พร้อมใช้งาน", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val sourceReference = repository.redactedSourceReference(playlistUrl)
                storageExecutor.execute {
                    val created = runCatching {
                        val existing = findExistingVideo(repository, playlistUrl)
                        if (existing != null) {
                            val safeExisting = repository.updateSourceReference(existing.id, sourceReference) ?: existing
                            Triple(safeExisting, false, false)
                        } else {
                            val retryable = repository.findByUrl(playlistUrl).firstOrNull {
                                it.status in RETRYABLE_VIDEO_STATUSES
                            }
                            if (retryable != null) {
                                val queued = repository.resetForRetry(retryable.id)
                                    ?: throw IllegalStateException("ไม่สามารถเตรียม HLS Package เดิมสำหรับเก็บใหม่ได้")
                                val safeQueued = repository.updateSourceReference(queued.id, sourceReference) ?: queued
                                Triple(safeQueued, true, true)
                            } else {
                                val queued = repository.enqueue(
                                    url = sourceReference,
                                    title = pageTitle.ifBlank { "HLS Video" },
                                    mimeType = HLS_MEDIA_MIME_TYPE,
                                    userConfirmedPermission = true
                                )
                                Triple(queued, true, false)
                            }
                        }
                    }
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        created.onSuccess { (record, shouldStart, isReplacement) ->
                            if (!shouldStart) {
                                showExistingVideoStatus(record)
                                return@onSuccess
                            }
                            runCatching {
                                val queueStorage = SqliteStorage(applicationContext)
                                try {
                                    DownloadQueueManager(this, queueStorage, repository).enqueueHls(
                                        record = record,
                                        sourceUrl = playlistUrl,
                                        selection = streamSelection,
                                        requestContext = requestContext
                                    )
                                } finally {
                                    queueStorage.close()
                                }
                            }
                                .onSuccess {
                                    Toast.makeText(
                                        this,
                                        if (isReplacement) "เริ่มเก็บ HLS Package ใหม่เพื่อแทนที่รายการเดิมแล้ว"
                                        else "เพิ่ม HLS Package ลงในรายการเก็บออฟไลน์แล้ว",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    launchVideoLibrary()
                                }
                                .onFailure { error ->
                                    Toast.makeText(
                                        this,
                                        error.message ?: "เริ่มเก็บ HLS ไม่สำเร็จ",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        }.onFailure { error ->
                            Toast.makeText(
                                this,
                                error.message ?: "ไม่สามารถเพิ่ม HLS ลงในรายการเก็บออฟไลน์ได้",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showVideoSourceOptions(
        candidates: List<DetectedMediaSource>,
        webView: WebView
    ) {
        val sources = candidates.distinctBy { it.url }
        if (sources.size == 1) {
            showVideoDownloadConfirmation(sources.first(), webView)
            return
        }

        val hasDistinctQualityVariants =
            sources.map { it.qualityLabel.lowercase() }.filter { it.isNotBlank() }.distinct().size > 1 ||
                sources.map { it.width to it.height }.filter { it.first > 0 && it.second > 0 }.distinct().size > 1
        val labels = sources.mapIndexed { index, source ->
            val dimensions = if (source.width > 0 && source.height > 0) {
                "${source.width}×${source.height}"
            } else {
                "ไม่ทราบความละเอียด"
            }
            val quality = source.qualityLabel.ifBlank { dimensions }
            "${index + 1}. ${quality} · ${source.mimeType.removePrefix("video/")}\n${source.url}"
        }.toTypedArray()

        RainAlertDialogBuilder(this)
            .setTitle(
                if (hasDistinctQualityVariants) "เลือกคุณภาพวิดีโอ"
                else "เลือกแหล่งวิดีโอ"
            )
            .setItems(labels) { _, which ->
                sources.getOrNull(which)?.let {
                    showVideoDownloadConfirmation(it, webView)
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun supportedAudioMime(rawUrl: String, declaredMime: String): String? {
        val uri = Uri.parse(rawUrl)
        if (!uri.scheme.equals("http", true) && !uri.scheme.equals("https", true)) return null
        if (uri.host.isNullOrBlank() || uri.userInfo != null || uri.fragment != null) return null

        val declared = declaredMime.substringBefore(';').trim().lowercase()
        val declaredAudio = when (declared) {
            "audio/mpeg", "audio/mp3", "audio/x-mp3" -> "audio/mpeg"
            "audio/aac", "audio/x-aac", "audio/aacp" -> "audio/aac"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "audio/mp4"
            else -> null
        }
        if (declared.startsWith("audio/") && declaredAudio == null) return null
        if (declared.isNotBlank() && !declared.startsWith("audio/") &&
            declared !in setOf("application/octet-stream", "binary/octet-stream")
        ) return null

        val pathAudio = when (uri.path.orEmpty().substringAfterLast('.', "").lowercase()) {
            "mp3" -> "audio/mpeg"
            "aac" -> "audio/aac"
            "m4a" -> "audio/mp4"
            else -> null
        }
        if (declaredAudio != null && pathAudio != null && declaredAudio != pathAudio) return null
        return declaredAudio ?: pathAudio
    }

    private fun directMediaMime(rawUrl: String, declaredMime: String): String? {
        val uri = Uri.parse(rawUrl)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank() || uri.userInfo != null || uri.fragment != null) return null

        val path = uri.path.orEmpty().lowercase()
        return when {
            path.endsWith(".mp4") || declaredMime == "video/mp4" -> "video/mp4"
            path.endsWith(".webm") || declaredMime == "video/webm" -> "video/webm"
            path.endsWith(".mp3") || declaredMime in setOf("audio/mpeg", "audio/mp3") -> "audio/mpeg"
            path.endsWith(".aac") || declaredMime in setOf("audio/aac", "audio/x-aac") -> "audio/aac"
            path.endsWith(".m4a") || declaredMime in setOf("audio/mp4", "audio/x-m4a", "audio/m4a") -> "audio/mp4"
            else -> null
        }
    }

    private fun showAudioDownloadConfirmation(
        source: DetectedMediaSource,
        webView: WebView
    ) {
        RainAlertDialogBuilder(this)
            .setTitle("ยืนยันสิทธิ์ในการเก็บเสียงไว้ฟังออฟไลน์")
            .setMessage(
                "โปรดยืนยันว่าคุณมีสิทธิ์เก็บไฟล์เสียงนี้ไว้ฟังออฟไลน์ RAIN จะตรวจสอบชนิดไฟล์และ codec ก่อนนำเข้า Player " +
                    "และจะไม่ส่ง Cookie หรือ Authorization ไปยัง Origin อื่น"
            )
            .setPositiveButton("ยืนยันและเก็บเสียงออฟไลน์") { _, _ ->
                if (source.candidateId.isNotBlank() && (
                        webView.url.orEmpty() != source.pageUrl ||
                            downloadMediaCandidates[webView]?.find(source.candidateId) == null
                    )
                ) {
                    Toast.makeText(this, "แหล่งเสียงเปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (audioRepository == null || videoRepository == null) {
                    Toast.makeText(this, "พื้นที่จัดเก็บเสียงของ RAIN ยังไม่พร้อมใช้งาน", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val pending = PendingAudioDownload(
                    url = source.url,
                    title = source.title,
                    mimeType = source.mimeType,
                    userAgent = runCatching { webView.settings.userAgentString }.getOrDefault(""),
                    selection = source.candidateId.takeIf { it.isNotBlank() }?.let {
                        MediaCandidateSelection(webView, it, source.pageUrl)
                    }
                )
                val permissionAsked = getSharedPreferences(VIDEO_NOTIFICATION_PREFS, MODE_PRIVATE)
                    .getBoolean(VIDEO_NOTIFICATION_PERMISSION_ASKED, false)
                if (!isRuntimePermissionGranted(Manifest.permission.POST_NOTIFICATIONS) && !permissionAsked) {
                    pendingAudioDownload = pending
                    getSharedPreferences(VIDEO_NOTIFICATION_PREFS, MODE_PRIVATE)
                        .edit().putBoolean(VIDEO_NOTIFICATION_PERMISSION_ASKED, true).apply()
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_AUDIO_NOTIFICATION)
                } else {
                    startConfirmedAudioDownload(pending)
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun startConfirmedAudioDownload(pending: PendingAudioDownload) {
        if (pending.selection?.let(::isMediaCandidateCurrent) == false) {
            Toast.makeText(this, "แหล่งเสียงเปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        val repository = audioRepository ?: return
        val videoRepo = videoRepository ?: return
        val selection = pending.selection
        val candidate = selection?.let { downloadMediaCandidates[it.webView]?.find(it.candidateId) }
        if (selection != null && candidate == null) {
            Toast.makeText(this, "แหล่งเสียงเปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        val requestContext = if (selection != null && candidate != null) {
            val tab = tabManager.findByWebView(selection.webView)
                ?: run {
                    Toast.makeText(this, "แท็บต้นทางถูกปิดแล้ว กรุณาตรวจจับเสียงใหม่", Toast.LENGTH_SHORT).show()
                    return
                }
            if (candidate.tabId != tab.id.toString()) {
                Toast.makeText(this, "แท็บต้นทางเปลี่ยนแปลงแล้ว กรุณาตรวจจับเสียงใหม่", Toast.LENGTH_SHORT).show()
                return
            }
            val observedAuthorization =
                networkObservationRegistries[selection.webView]?.authorizationForExact(pending.url)
            AuthorizedMediaRequestContext.fromWebView(
                webView = selection.webView,
                mediaUrl = pending.url,
                candidateFingerprint = candidate.sourceFingerprint,
                tabId = tab.id.toString(),
                userConfirmed = true,
                observedRequestUrl = pending.url.takeIf { observedAuthorization != null },
                observedAuthorization = observedAuthorization
            )
        } else null

        storageExecutor.execute {
            try {
                val existing = repository.findBySource(pending.url).firstOrNull {
                    it.status in setOf(
                        AudioStatus.QUEUED, AudioStatus.DOWNLOADING, AudioStatus.VERIFYING,
                        AudioStatus.PENDING_PLAYER_VALIDATION, AudioStatus.READY
                    )
                }
                if (existing != null) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(this, "พบรายการเสียงนี้อยู่ในคลังหรือกำลังดาวน์โหลดแล้ว", Toast.LENGTH_LONG).show()
                        }
                    }
                    return@execute
                }
                val retryable = repository.findBySource(pending.url).firstOrNull {
                    it.status in setOf(
                        AudioStatus.FAILED, AudioStatus.FAILED_CORRUPTED, AudioStatus.CANCELED,
                        AudioStatus.MISSING, AudioStatus.PAUSED, AudioStatus.PAUSED_STORAGE,
                        AudioStatus.NEEDS_AUTHORIZATION, AudioStatus.SOURCE_EXPIRED
                    )
                }
                val record = if (retryable != null) {
                    repository.resetForRetry(retryable.id)
                        ?: throw IllegalStateException("ไม่สามารถเตรียมรายการเสียงเดิมสำหรับดาวน์โหลดใหม่ได้")
                } else {
                    repository.enqueue(
                        sourceUrl = pending.url,
                        title = pending.title,
                        mimeType = pending.mimeType,
                        userConfirmedPermission = true
                    )
                }
                val queueStorage = SqliteStorage(applicationContext)
                try {
                    DownloadQueueManager(this, queueStorage, videoRepo).enqueueAudio(
                        record = record,
                        sourceUrl = pending.url,
                        userAgent = pending.userAgent,
                        requestContext = requestContext
                    )
                } finally {
                    queueStorage.close()
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(this, "เพิ่มเสียงลงในคิวดาวน์โหลดออฟไลน์แล้ว", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        RainAlertDialogBuilder(this)
                            .setTitle("ไม่สามารถเริ่มเก็บเสียงออฟไลน์ได้")
                            .setMessage(VideoDownloadErrorSanitizer.sanitize(error))
                            .setPositiveButton(R.string.dialog_close, null)
                            .show()
                    }
                }
            }
        }
    }

    private fun showDashDownloadConfirmation(
        source: DetectedMediaSource,
        webView: WebView
    ) {
        RainAlertDialogBuilder(this)
            .setTitle("ยืนยันสิทธิ์เก็บวิดีโอ DASH ไว้ดูออฟไลน์")
            .setMessage(
                "RAIN จะตรวจสอบ MPD และดาวน์โหลดเฉพาะวิดีโอ H.264 กับเสียง AAC-LC แบบ clear VOD ที่รองรับ " +
                    "กรุณายืนยันว่าคุณมีสิทธิ์เก็บสื่อนี้ไว้ใช้งานออฟไลน์ ระบบจะไม่ข้าม DRM หรือข้อจำกัดการเข้าถึง"
            )
            .setPositiveButton("ยืนยันและตรวจสอบ DASH") { _, _ ->
                val candidateSelection = source.candidateId.takeIf { it.isNotBlank() }?.let {
                    MediaCandidateSelection(webView, it, source.pageUrl)
                }
                if (candidateSelection?.let(::isMediaCandidateCurrent) == false) {
                    Toast.makeText(this, "แหล่ง DASH เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val candidate = candidateSelection?.let {
                    downloadMediaCandidates[it.webView]?.find(it.candidateId)
                }
                val tab = tabManager.findByWebView(webView)
                if (candidateSelection != null && (candidate == null || tab == null ||
                        candidate.tabId != tab.id.toString())
                ) {
                    Toast.makeText(this, "แท็บต้นทางเปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val requestContext = if (candidate != null && tab != null) {
                    val observedAuthorization =
                        networkObservationRegistries[webView]?.authorizationForExact(source.url)
                    AuthorizedMediaRequestContext.fromWebView(
                        webView = webView,
                        mediaUrl = source.url,
                        candidateFingerprint = candidate.sourceFingerprint,
                        tabId = tab.id.toString(),
                        userConfirmed = true,
                        observedRequestUrl = source.url.takeIf { observedAuthorization != null },
                        observedAuthorization = observedAuthorization
                    )
                } else null
                val userAgent = runCatching { webView.settings.userAgentString }.getOrDefault("")
                storageExecutor.execute {
                    try {
                        val response = DashSegmentDownloader().fetchManifest(
                            sourceUrl = source.url,
                            userAgent = userAgent,
                            requestContext = requestContext,
                            cancellation = MediaRequestCancellation()
                        )
                        val manifest = DashManifestParser().parse(response.bytes, response.finalUrl)
                        runOnUiThread {
                            if (isFinishing || isDestroyed) return@runOnUiThread
                            val pending = PendingDashManifest(
                                source, userAgent, candidateSelection, requestContext, manifest
                            )
                            if (pending.candidateSelection?.let(::isMediaCandidateCurrent) == false) {
                                Toast.makeText(this, "แหล่ง DASH หมดอายุแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                            } else {
                                showDashVideoRepresentationSelection(pending)
                            }
                        }
                    } catch (error: Exception) {
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                RainAlertDialogBuilder(this)
                                    .setTitle("ไม่สามารถอ่าน DASH Manifest ได้")
                                    .setMessage(VideoDownloadErrorSanitizer.sanitize(error))
                                    .setPositiveButton(R.string.dialog_close, null)
                                    .show()
                            }
                        }
                    }
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showDashVideoRepresentationSelection(pending: PendingDashManifest) {
        val choices = pending.manifest.videoRepresentations
        RainAlertDialogBuilder(this)
            .setTitle("เลือกคุณภาพวิดีโอ DASH")
            .setItems(choices.map { it.safeLabel.ifBlank { it.id } }.toTypedArray()) { _, index ->
                val video = choices.getOrNull(index) ?: return@setItems
                showDashAudioRepresentationSelection(pending, video)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showDashAudioRepresentationSelection(
        pending: PendingDashManifest,
        video: DashRepresentation
    ) {
        val choices = pending.manifest.audioRepresentations
        RainAlertDialogBuilder(this)
            .setTitle("เลือกคุณภาพเสียง DASH")
            .setItems(choices.map { it.safeLabel.ifBlank { it.id } }.toTypedArray()) { _, index ->
                val audio = choices.getOrNull(index) ?: return@setItems
                showDashRepresentationPairConfirmation(pending, video, audio)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showDashRepresentationPairConfirmation(
        pending: PendingDashManifest,
        video: DashRepresentation,
        audio: DashRepresentation
    ) {
        if (pending.candidateSelection?.let(::isMediaCandidateCurrent) == false) {
            Toast.makeText(this, "แหล่ง DASH เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        val selection = DashRepresentationSelection(video.id, audio.id)
        RainAlertDialogBuilder(this)
            .setTitle("ยืนยันชุดวิดีโอและเสียง")
            .setMessage(
                "วิดีโอ: " + video.safeLabel + "\n" +
                    "เสียง: " + audio.safeLabel + "\n\n" +
                    "RAIN จะเก็บเป็นแพ็กเกจ DASH สำหรับเล่นออฟไลน์ ไม่แปลงเป็น MP4 ไฟล์เดียว"
            )
            .setPositiveButton("ยืนยันและเพิ่มเข้าคิว") { _, _ ->
                val download = PendingDashDownload(
                    pending.source,
                    pending.userAgent,
                    pending.candidateSelection,
                    pending.requestContext,
                    selection
                )
                val permissionAsked = getSharedPreferences(VIDEO_NOTIFICATION_PREFS, MODE_PRIVATE)
                    .getBoolean(VIDEO_NOTIFICATION_PERMISSION_ASKED, false)
                if (!isRuntimePermissionGranted(Manifest.permission.POST_NOTIFICATIONS) && !permissionAsked) {
                    pendingDashDownload = download
                    getSharedPreferences(VIDEO_NOTIFICATION_PREFS, MODE_PRIVATE)
                        .edit().putBoolean(VIDEO_NOTIFICATION_PERMISSION_ASKED, true).apply()
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_DASH_NOTIFICATION)
                } else {
                    startConfirmedDashDownload(download)
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun startConfirmedDashDownload(pending: PendingDashDownload) {
        if (pending.candidateSelection?.let(::isMediaCandidateCurrent) == false) {
            Toast.makeText(this, "แหล่ง DASH เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        val repository = videoRepository ?: return
        val selection = pending.candidateSelection
        val candidate = selection?.let { downloadMediaCandidates[it.webView]?.find(it.candidateId) }
        if (selection != null && candidate == null) {
            Toast.makeText(this, "แหล่ง DASH หมดอายุแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        if (selection != null) {
            val tab = tabManager.findByWebView(selection.webView)
            if (tab == null || candidate?.tabId != tab.id.toString()) {
                Toast.makeText(this, "แท็บ DASH ต้นทางเปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                return
            }
        }
        storageExecutor.execute {
            try {
                val existing = repository.findByUrl(pending.source.url)
                if (existing.any { it.status in setOf(
                        VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING,
                        VideoStatus.PENDING_PLAYER_VALIDATION, VideoStatus.READY
                    )
                }) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(this, "พบรายการ DASH นี้อยู่ในคลังหรือกำลังดาวน์โหลดแล้ว", Toast.LENGTH_LONG).show()
                        }
                    }
                    return@execute
                }
                val retryable = existing.firstOrNull {
                    it.status in setOf(
                        VideoStatus.FAILED, VideoStatus.FAILED_CORRUPTED, VideoStatus.CANCELED,
                        VideoStatus.MISSING, VideoStatus.PAUSED, VideoStatus.PAUSED_STORAGE,
                        VideoStatus.NEEDS_AUTHORIZATION, VideoStatus.SOURCE_EXPIRED
                    )
                }
                val record = if (retryable != null) {
                    repository.resetForRetry(retryable.id)
                        ?: throw IllegalStateException("Unable to prepare the existing DASH record for retry.")
                } else {
                    repository.enqueue(
                        url = repository.redactedSourceReference(pending.source.url),
                        title = pending.source.title,
                        mimeType = DASH_MEDIA_MIME_TYPE,
                        userConfirmedPermission = true
                    )
                }
                val queueStorage = SqliteStorage(applicationContext)
                try {
                    DownloadQueueManager(this, queueStorage, repository).enqueueDash(
                        record = record,
                        sourceUrl = pending.source.url,
                        userAgent = pending.userAgent,
                        selection = pending.representationSelection,
                        requestContext = pending.requestContext
                    )
                } finally {
                    queueStorage.close()
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(this, "เพิ่มแพ็กเกจ DASH ลงในคิวดาวน์โหลดแล้ว", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        RainAlertDialogBuilder(this)
                            .setTitle("ไม่สามารถเพิ่ม DASH ลงในคิวได้")
                            .setMessage(VideoDownloadErrorSanitizer.sanitize(error))
                            .setPositiveButton(R.string.dialog_close, null)
                            .show()
                    }
                }
            }
        }
    }

    private fun showVideoDownloadConfirmation(
        source: DetectedMediaSource,
        webView: WebView
    ) {
        RainAlertDialogBuilder(this)
            .setTitle("ยืนยันสิทธิ์ในการเก็บวิดีโอไว้ดูออฟไลน์")
            .setMessage(
                "โปรดยืนยันว่าคุณมีสิทธิ์เก็บวิดีโอนี้ไว้ดูออฟไลน์ " +
                    "RAIN จะตรวจสอบแหล่ง MP4/WebM โดยตรงก่อนเริ่มเก็บ และจะไม่ใช้ Cookie หรือข้อมูลเข้าสู่ระบบจากเว็บไซต์"
            )
            .setPositiveButton("ยืนยันและเก็บไว้ออฟไลน์") { _, _ ->
                if (source.candidateId.isNotBlank() && (
                        webView.url.orEmpty() != source.pageUrl ||
                            downloadMediaCandidates[webView]?.find(source.candidateId) == null
                    )
                ) {
                    Toast.makeText(this, "แหล่งสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val repository = videoRepository
                val coordinator = videoDownloadCoordinator
                if (repository == null || coordinator == null) {
                    Toast.makeText(
                        this,
                        "พื้นที่จัดเก็บวิดีโอของแอปยังไม่พร้อมใช้งาน",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setPositiveButton
                }

                val userAgent = runCatching { webView.settings.userAgentString }.getOrDefault("")
                val pending = PendingVideoDownload(
                    url = source.url,
                    title = source.title,
                    mimeType = source.mimeType,
                    userAgent = userAgent,
                    selection = source.candidateId.takeIf { it.isNotBlank() }?.let {
                        MediaCandidateSelection(webView, it, source.pageUrl)
                    }
                )
                val notificationPermissionAsked = getSharedPreferences(
                    VIDEO_NOTIFICATION_PREFS,
                    MODE_PRIVATE
                ).getBoolean(VIDEO_NOTIFICATION_PERMISSION_ASKED, false)
                if (!isRuntimePermissionGranted(Manifest.permission.POST_NOTIFICATIONS) &&
                    !notificationPermissionAsked
                ) {
                    pendingVideoDownload = pending
                    getSharedPreferences(VIDEO_NOTIFICATION_PREFS, MODE_PRIVATE)
                        .edit()
                        .putBoolean(VIDEO_NOTIFICATION_PERMISSION_ASKED, true)
                        .apply()
                    requestPermissions(
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        REQUEST_VIDEO_NOTIFICATION
                    )
                } else {
                    startConfirmedVideoDownload(pending)
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showExistingVideoOrContinue(sourceUrl: String, onNoExisting: () -> Unit) {
        val repository = videoRepository
        if (repository == null) {
            onNoExisting()
            return
        }
        storageExecutor.execute {
            val lookup = runCatching { findExistingVideo(repository, sourceUrl) }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                lookup.onSuccess { existing ->
                    if (existing == null) onNoExisting() else showExistingVideoStatus(existing)
                }.onFailure { error ->
                    RainAlertDialogBuilder(this)
                        .setTitle("ตรวจสอบรายการวิดีโอไม่สำเร็จ")
                        .setMessage(error.message ?: "ไม่สามารถตรวจสอบรายการวิดีโอออฟไลน์เดิมได้")
                        .setPositiveButton(R.string.dialog_close, null)
                        .show()
                }
            }
        }
    }

    /** Must run on storageExecutor so the final duplicate check and enqueue stay serialized. */
    private fun findExistingVideo(repository: VideoRepository, sourceUrl: String): VideoRecord? {
        val matches = repository.findByUrl(sourceUrl)
        val active = matches.firstOrNull {
            it.status in setOf(
                VideoStatus.QUEUED, VideoStatus.DOWNLOADING, VideoStatus.VERIFYING,
                VideoStatus.PENDING_PLAYER_VALIDATION
            )
        }
        if (active != null) return active

        val managedDirectory = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?.let { File(it, "RAIN") }
            ?: throw IllegalStateException("RAIN video storage is unavailable.")

        matches.filter { it.status == VideoStatus.READY }.forEach { record ->
            val file = File(record.filePath)
            val pathIsManaged = ManagedVideoPathPolicy.isManagedFile(managedDirectory, file)
            val fileIsPresent = file.isFile && file.length() > 0L
            val sizeMatches = fileIsPresent && file.length() == record.sizeBytes
            val containerIsValid = if (sizeMatches && pathIsManaged) {
                runCatching {
                    file.inputStream().use {
                        VideoContainerValidator.detect(it.readNBytes(32)) !=
                            VideoContainerValidator.Container.UNKNOWN
                    }
                }.getOrDefault(false)
            } else {
                false
            }

            if (pathIsManaged && sizeMatches && containerIsValid) return record
            if (!file.exists()) {
                repository.markMissing(record.id, "ไม่พบไฟล์วิดีโอในพื้นที่จัดเก็บของ RAIN")
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            "ไม่พบไฟล์ออฟไลน์เดิม สามารถเก็บวิดีโอนี้ใหม่ได้",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } else {
                repository.markReadyCorrupted(
                    record.id,
                    "ไฟล์วิดีโอไม่ผ่านการตรวจสอบความสมบูรณ์เบื้องต้น"
                )
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            "พบไฟล์ออฟไลน์เดิมที่เสียหาย จะเก็บไฟล์ใหม่และแทนที่เมื่อผ่านการตรวจสอบ",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        return null
    }

    private fun showExistingVideoStatus(record: VideoRecord) {
        val active = record.status in setOf(
            VideoStatus.QUEUED,
            VideoStatus.DOWNLOADING,
            VideoStatus.VERIFYING
        )
        if (active) {
            val downloaded = android.text.format.Formatter.formatShortFileSize(
                this,
                record.bytesDownloaded.coerceAtLeast(0L)
            )
            val total = if (record.sizeBytes > 0L) {
                android.text.format.Formatter.formatShortFileSize(this, record.sizeBytes)
            } else {
                "ยังไม่ทราบขนาดทั้งหมด"
            }
            val state = when (record.status) {
                VideoStatus.QUEUED -> "กำลังรอเริ่มเก็บวิดีโอ"
                VideoStatus.VERIFYING -> "กำลังตรวจสอบไฟล์ออฟไลน์"
                else -> "กำลังเก็บวิดีโอออฟไลน์"
            }
            RainAlertDialogBuilder(this)
                .setTitle("วิดีโอนี้กำลังถูกเก็บไว้ออฟไลน์แล้ว")
                .setMessage("$state\nความคืบหน้า: $downloaded / $total")
                .setPositiveButton("ดูความคืบหน้า") { _, _ -> launchVideoLibrary() }
                .setNegativeButton(R.string.dialog_close, null)
                .show()
            return
        }

        RainAlertDialogBuilder(this)
            .setTitle("มีวิดีโอนี้แบบออฟไลน์แล้ว")
            .setMessage("พบวิดีโอออฟไลน์ที่เก็บครบและผ่านการตรวจสอบแล้ว ต้องการเปิดไฟล์เดิมหรือไม่?")
            .setPositiveButton("เปิดวิดีโอออฟไลน์") { _, _ -> openExistingOfflineVideo(record) }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun openExistingOfflineVideo(record: VideoRecord) {
        val file = File(record.filePath)
        if (!file.isFile || file.length() <= 0L || file.length() != record.sizeBytes) {
            videoRepository?.markMissing(record.id, "ไม่พบไฟล์วิดีโอหรือขนาดไฟล์ไม่ตรงกับข้อมูลที่บันทึกไว้")
            RainAlertDialogBuilder(this)
                .setTitle("ไม่พบไฟล์วิดีโอ")
                .setMessage("ไฟล์เดิมไม่พร้อมใช้งานแล้ว กรุณาเริ่มเล่นวิดีโอต้นฉบับอีกครั้งเพื่อเก็บออฟไลน์ใหม่")
                .setPositiveButton(R.string.dialog_close, null)
                .show()
            return
        }
        startActivity(Intent(this, VideoPlayerActivity::class.java).apply {
            putExtra(VideoPlayerActivity.EXTRA_PATH, file.absolutePath)
            putExtra(VideoPlayerActivity.EXTRA_TITLE, record.title)
            putExtra(VideoPlayerActivity.EXTRA_VIDEO_ID, record.id)
        })
    }

    private fun startConfirmedVideoDownload(pending: PendingVideoDownload) {
        if (pending.selection?.let(::isMediaCandidateCurrent) == false) {
            Toast.makeText(this, "แหล่งสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        val repository = videoRepository ?: return
        val selection = pending.selection
        val selectedCandidate = selection?.let { selected ->
            downloadMediaCandidates[selected.webView]?.find(selected.candidateId)
        }
        if (selection != null && selectedCandidate == null) {
            Toast.makeText(this, "แหล่งสื่อนี้เปลี่ยนแปลงแล้ว กรุณาตรวจจับใหม่", Toast.LENGTH_SHORT).show()
            return
        }
        val observedAuthorization = selection?.let {
            networkObservationRegistries[it.webView]?.authorizationForExact(pending.url)
        }
        val requestContext = if (selection != null && selectedCandidate != null) {
            val tab = tabManager.findByWebView(selection.webView)
                ?: run {
                    Toast.makeText(this, "แท็บต้นทางถูกปิดแล้ว กรุณาตรวจจับสื่อใหม่", Toast.LENGTH_SHORT).show()
                    return
                }
            if (selectedCandidate.tabId != tab.id.toString()) {
                Toast.makeText(this, "แท็บต้นทางเปลี่ยนแปลงแล้ว กรุณาตรวจจับสื่อใหม่", Toast.LENGTH_SHORT).show()
                return
            }
            AuthorizedMediaRequestContext.fromWebView(
                webView = selection.webView,
                mediaUrl = pending.url,
                candidateFingerprint = selectedCandidate.sourceFingerprint,
                tabId = tab.id.toString(),
                userConfirmed = true,
                observedRequestUrl = pending.url.takeIf { observedAuthorization != null },
                observedAuthorization = observedAuthorization
            )
        } else null
        val sourceReference = repository.redactedSourceReference(pending.url)
        storageExecutor.execute {
            try {
                val existing = findExistingVideo(repository, pending.url)
                if (existing != null) {
                    val safeExisting = repository.updateSourceReference(existing.id, sourceReference) ?: existing
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) showExistingVideoStatus(safeExisting)
                    }
                    return@execute
                }
                val retryableRecord = repository.findByUrl(pending.url).firstOrNull {
                    it.status in RETRYABLE_VIDEO_STATUSES
                }
                val record = if (retryableRecord != null) {
                    repository.resetForRetry(retryableRecord.id)
                        ?: throw IllegalStateException("ไม่สามารถเตรียมไฟล์เดิมสำหรับเก็บออฟไลน์ทดแทนได้")
                } else {
                    repository.enqueue(
                        url = sourceReference,
                        title = pending.title,
                        mimeType = pending.mimeType,
                        userConfirmedPermission = true
                    )
                }
                val safeRecord = repository.updateSourceReference(record.id, sourceReference) ?: record
                val queueStorage = SqliteStorage(applicationContext)
                try {
                    DownloadQueueManager(this, queueStorage, repository).enqueueDirect(
                        record = safeRecord,
                        sourceUrl = pending.url,
                        userAgent = pending.userAgent,
                        requestContext = requestContext
                    )
                } finally {
                    queueStorage.close()
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            if (retryableRecord != null) {
                                "เริ่มเก็บวิดีโอใหม่เพื่อแทนที่ไฟล์เดิมแล้ว"
                            } else {
                                "เพิ่มวิดีโอลงในรายการเก็บออฟไลน์แล้ว"
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        RainAlertDialogBuilder(this)
                            .setTitle("ไม่สามารถเริ่มเก็บวิดีโอออฟไลน์ได้")
                            .setMessage(VideoDownloadErrorSanitizer.sanitize(error))
                            .setPositiveButton(R.string.dialog_close, null)
                            .show()
                    }
                }
            }
        }
    }

    private fun handleVideoNotificationIntent(source: Intent?) {
        if (source?.getBooleanExtra(EXTRA_SHOW_VIDEO_DOWNLOADS, false) != true) return
        source.removeExtra(EXTRA_SHOW_VIDEO_DOWNLOADS)
        if (this::tabManager.isInitialized && !isFinishing && !isDestroyed) {
            launchVideoLibrary()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        when (intent.action) {
            ACTION_PLAY_ONLINE_PLAYER -> onlinePlayerView?.setPlaybackFromPip(true)
            ACTION_PAUSE_ONLINE_PLAYER -> onlinePlayerView?.setPlaybackFromPip(false)
        }
        updateOnlinePlayerPipActions()
        handleVideoNotificationIntent(intent)
    }

    private fun launchVideoLibrary() {
        startActivity(Intent(this, VideoLibraryActivity::class.java))
    }

    private fun showBrowserMenu() {
        val activeTab = tabManager.activeTab
        val quickActions = listOf(
            BrowserMenuSheet.QuickAction(
                id = R.id.back_button.toString(),
                label = getString(R.string.action_back),
                iconRes = R.drawable.ic_menu_back,
                enabled = activeTab?.webView?.canGoBack() == true
            ),
            BrowserMenuSheet.QuickAction(
                id = R.id.forward_button.toString(),
                label = getString(R.string.action_forward),
                iconRes = R.drawable.ic_menu_forward,
                enabled = activeTab?.webView?.canGoForward() == true
            ),
            BrowserMenuSheet.QuickAction(
                id = "share",
                label = getString(R.string.menu_quick_share),
                iconRes = R.drawable.ic_menu_share,
                enabled = activeTab != null && !activeTab.webView.url.isNullOrBlank()
            ),
            BrowserMenuSheet.QuickAction(
                id = "bookmark",
                label = getString(R.string.menu_quick_bookmark),
                iconRes = R.drawable.ic_menu_bookmark,
                enabled = activeTab != null && !activeTab.webView.url.isNullOrBlank()
            )
        )

        val sections = listOf(
            BrowserMenuSheet.Section(
                getString(R.string.menu_section_tabs),
                listOf(
                    BrowserMenuSheet.MenuItem(R.id.new_tab_button.toString(), getString(R.string.action_new_tab)),
                    BrowserMenuSheet.MenuItem(R.id.private_button.toString(), getString(R.string.action_private)),
                    BrowserMenuSheet.MenuItem(R.id.tabs_button.toString(), getString(R.string.tabs_count, tabManager.tabs.size)),
                    BrowserMenuSheet.MenuItem("recently_closed", getString(R.string.menu_recently_closed)),
                    BrowserMenuSheet.MenuItem("tab_groups", getString(R.string.menu_tab_groups))
                )
            ),
            BrowserMenuSheet.Section(
                getString(R.string.menu_section_browser),
                listOf(
                    BrowserMenuSheet.MenuItem(R.id.bookmarks_button.toString(), getString(R.string.action_bookmarks)),
                    BrowserMenuSheet.MenuItem(R.id.history_button.toString(), getString(R.string.action_history)),
                    BrowserMenuSheet.MenuItem("downloads", getString(R.string.menu_downloads)),
                    BrowserMenuSheet.MenuItem(R.id.resume_button.toString(), getString(R.string.action_resume)),
                    BrowserMenuSheet.MenuItem("saved_pages", getString(R.string.menu_saved_pages))
                )
            ),
            BrowserMenuSheet.Section(
                getString(R.string.menu_section_page_tools),
                listOf(
                    BrowserMenuSheet.MenuItem(
                        R.id.reload_button.toString(),
                        if (activeTab?.isLoading == true) getString(R.string.status_stop) else getString(R.string.action_reload)
                    ),
                    BrowserMenuSheet.MenuItem("find_in_page", getString(R.string.menu_find_in_page)),
                    BrowserMenuSheet.MenuItem(R.id.desktop_button.toString(), getString(R.string.action_display_mode)),
                    BrowserMenuSheet.MenuItem(R.id.zoom_out_button.toString(), getString(R.string.action_zoom_out)),
                    BrowserMenuSheet.MenuItem(R.id.zoom_in_button.toString(), getString(R.string.action_zoom_in)),
                    BrowserMenuSheet.MenuItem(R.id.text_out_button.toString(), getString(R.string.action_text_out)),
                    BrowserMenuSheet.MenuItem(R.id.text_in_button.toString(), getString(R.string.action_text_in)),
                    BrowserMenuSheet.MenuItem("save_page", getString(R.string.menu_save_page)),
                    BrowserMenuSheet.MenuItem("print_page", getString(R.string.menu_print_page)),
                    BrowserMenuSheet.MenuItem("share", getString(R.string.menu_quick_share)),
                    BrowserMenuSheet.MenuItem(R.id.home_button.toString(), getString(R.string.action_home))
                )
            ),
            BrowserMenuSheet.Section(
                getString(R.string.menu_section_site_privacy),
                listOf(
                    BrowserMenuSheet.MenuItem("site_info", getString(R.string.menu_site_information)),
                    BrowserMenuSheet.MenuItem("site_permissions", getString(R.string.action_permissions)),
                    BrowserMenuSheet.MenuItem("clear_data", getString(R.string.menu_clear_browsing_data)),
                    BrowserMenuSheet.MenuItem(R.id.protection_button.toString(), getString(R.string.action_protection))
                )
            ),
            BrowserMenuSheet.Section(
                getString(R.string.menu_section_rain),
                listOf(
                    BrowserMenuSheet.MenuItem("video_detect", getString(R.string.menu_detect_video)),
                    BrowserMenuSheet.MenuItem("video_downloads", getString(R.string.menu_video_downloads)),
                    BrowserMenuSheet.MenuItem(R.id.search_engine_button.toString(), getString(R.string.search_button, searchEngineLabel())),
                    BrowserMenuSheet.MenuItem(R.id.settings_button.toString(), getString(R.string.action_settings))
                )
            )
        )

        BrowserMenuSheet(
            context = this,
            title = getString(R.string.menu_title),
            quickActions = quickActions,
            sections = sections
        ) { actionId ->
            when (actionId) {
                "site_permissions" -> showCurrentSitePermissions()
                "clear_data" -> showClearBrowsingDataDialog()
                "save_page" -> saveCurrentPage()
                "saved_pages" -> showSavedPagesDialog()
                "downloads" -> showDownloadsDialog()
                "recently_closed" -> showRecentlyClosedDialog()
                "tab_groups" -> showTabGroupsDialog()
                "print_page" -> printCurrentPage()
                "find_in_page" -> showFindInPageDialog()
                "site_info" -> showSiteInformationDialog()
                "share" -> shareCurrentPage()
                "bookmark" -> addCurrentBookmark()
                "video_detect" -> detectVideosOnCurrentPage()
                "video_downloads" -> launchVideoLibrary()
                else -> actionId.toIntOrNull()?.let { viewId ->
                    findViewById<View>(viewId)?.performClick()
                }
            }
        }.show()
    }

    private fun showDownloadsDialog() {
        val manager = getSystemService(DOWNLOAD_SERVICE) as? DownloadManager
        if (manager == null) {
            RainAlertDialogBuilder(this)
                .setTitle(R.string.menu_downloads)
                .setMessage(R.string.download_service_unavailable)
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
            return
        }

        val entries = downloadRepository.list(manager)
        val builder = RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_downloads)
            .setNegativeButton(R.string.dialog_close, null)

        if (entries.isEmpty()) {
            builder.setMessage(R.string.downloads_empty)
        } else {
            builder.setItems(entries.map { entry ->
                val progress = if (entry.totalBytes > 0L) {
                    "${android.text.format.Formatter.formatFileSize(this, entry.bytesDownloaded)} / ${android.text.format.Formatter.formatFileSize(this, entry.totalBytes)}"
                } else {
                    android.text.format.Formatter.formatFileSize(this, entry.bytesDownloaded)
                }
                "${entry.title.ifBlank { getString(R.string.download_unknown_file) }}\n${downloadStatusLabel(entry.status, entry.fileAvailable)} · $progress"
            }.toTypedArray()) { _, index ->
                showDownloadActions(entries[index], manager)
            }
        }
        builder.show()
    }

    private fun showDownloadActions(entry: DownloadEntry, manager: DownloadManager) {
        val actions = buildList {
            if (entry.status == DownloadManager.STATUS_SUCCESSFUL && entry.fileAvailable) {
                add(getString(R.string.downloads_action_open))
            }
            add(getString(R.string.downloads_action_details))
            if (entry.status == DownloadManager.STATUS_RUNNING ||
                entry.status == DownloadManager.STATUS_PENDING ||
                entry.status == DownloadManager.STATUS_PAUSED
            ) {
                add(getString(R.string.downloads_action_cancel))
            }
            add(getString(R.string.downloads_action_remove_entry))
            if (entry.status == DownloadManager.STATUS_SUCCESSFUL && entry.fileAvailable) {
                add(getString(R.string.downloads_action_delete_file))
            }
        }
        RainAlertDialogBuilder(this)
            .setTitle(entry.title.ifBlank { getString(R.string.download_unknown_file) })
            .setItems(actions.toTypedArray()) { _, index ->
                when (actions[index]) {
                    getString(R.string.downloads_action_open) -> openDownloadedFile(entry, manager)
                    getString(R.string.downloads_action_details) -> showDownloadDetails(entry)
                    getString(R.string.downloads_action_cancel) -> confirmCancelDownload(entry, manager)
                    getString(R.string.downloads_action_remove_entry) -> {
                        if (downloadRepository.dismiss(entry.id)) {
                            Handler(Looper.getMainLooper()).post { showDownloadsDialog() }
                        } else {
                            Toast.makeText(this, R.string.downloads_action_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                    getString(R.string.downloads_action_delete_file) -> confirmDeleteDownloadedFile(entry, manager)
                }
            }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun showDownloadDetails(entry: DownloadEntry) {
        val downloaded = android.text.format.Formatter.formatFileSize(this, entry.bytesDownloaded)
        val total = if (entry.totalBytes > 0L) {
            android.text.format.Formatter.formatFileSize(this, entry.totalBytes)
        } else {
            getString(R.string.download_unknown_size)
        }
        val details = buildString {
            appendLine(getString(R.string.downloads_details_status, downloadStatusLabel(entry.status, entry.fileAvailable)))
            appendLine(getString(R.string.downloads_details_source, entry.sourceUrl))
            appendLine(getString(R.string.downloads_details_type, entry.mimeType ?: getString(R.string.download_unknown_type)))
            appendLine(getString(R.string.downloads_details_progress, downloaded, total))
            if (entry.reason != 0) appendLine(getString(R.string.downloads_details_reason, entry.reason))
            if (entry.lastModified > 0L) {
                append(getString(R.string.downloads_details_date, android.text.format.DateFormat.format("yyyy-MM-dd HH:mm", entry.lastModified)))
            }
        }
        RainAlertDialogBuilder(this)
            .setTitle(R.string.downloads_action_details)
            .setMessage(details)
            .setPositiveButton(R.string.dialog_ok, null)
            .show()
    }

    private fun confirmCancelDownload(entry: DownloadEntry, manager: DownloadManager) {
        RainAlertDialogBuilder(this)
            .setTitle(R.string.downloads_action_cancel)
            .setMessage(R.string.downloads_cancel_confirm)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.downloads_action_cancel) { _, _ ->
                val removed: Int = runCatching { manager.remove(entry.id) }.getOrDefault(0)
                if (removed > 0) {
                    Toast.makeText(this, R.string.downloads_cancelled, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.downloads_action_failed, Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun confirmDeleteDownloadedFile(entry: DownloadEntry, manager: DownloadManager) {
        RainAlertDialogBuilder(this)
            .setTitle(R.string.downloads_action_delete_file)
            .setMessage(getString(R.string.downloads_delete_file_confirm, entry.title))
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.downloads_action_delete_file) { _, _ ->
                if (downloadRepository.deleteFile(manager, entry.id)) {
                    Toast.makeText(this, R.string.downloads_file_deleted, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.downloads_action_failed, Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun openDownloadedFile(entry: DownloadEntry, manager: DownloadManager) {
        if (!entry.fileAvailable) {
            Toast.makeText(this, R.string.downloads_file_missing, Toast.LENGTH_LONG).show()
            return
        }
        val uri = runCatching { manager.getUriForDownloadedFile(entry.id) }.getOrNull()
        if (uri == null) {
            Toast.makeText(this, R.string.downloads_open_failed, Toast.LENGTH_LONG).show()
            return
        }
        val mimeType = runCatching { manager.getMimeTypeForDownloadedFile(entry.id) }.getOrNull()
            ?: entry.mimeType
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }.onFailure {
            Toast.makeText(this, R.string.downloads_open_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun downloadStatusLabel(status: Int, fileAvailable: Boolean = true): String = when {
        status == DownloadManager.STATUS_SUCCESSFUL && !fileAvailable -> getString(R.string.downloads_status_missing)
        status == DownloadManager.STATUS_PENDING -> getString(R.string.downloads_status_pending)
        status == DownloadManager.STATUS_RUNNING -> getString(R.string.downloads_status_running)
        status == DownloadManager.STATUS_PAUSED -> getString(R.string.downloads_status_paused)
        status == DownloadManager.STATUS_SUCCESSFUL -> getString(R.string.downloads_status_successful)
        status == DownloadManager.STATUS_FAILED -> getString(R.string.downloads_status_failed)
        else -> getString(R.string.downloads_status_unknown)
    }

    private fun showClearBrowsingDataDialog() {
        val categories = arrayOf(
            getString(R.string.menu_clear_history),
            getString(R.string.menu_clear_cache),
            getString(R.string.menu_clear_cookies),
            getString(R.string.menu_clear_website_storage)
        )
        val selected = booleanArrayOf(false, false, false, false)
        RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_clear_browsing_data)
            .setMultiChoiceItems(categories, selected) { _, which, isChecked ->
                selected[which] = isChecked
            }
            .setMessage(R.string.menu_clear_data_warning)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.menu_clear_action) { _, _ ->
                if (selected.none { it }) {
                    Toast.makeText(this, R.string.menu_clear_nothing_selected, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val completed = mutableListOf<String>()
                val failures = mutableListOf<String>()
                if (selected[0]) {
                    runCatching { historyRepository.clear() }
                        .onSuccess { completed.add(categories[0]) }
                        .onFailure { failures.add(categories[0]) }
                }
                if (selected[1]) {
                    runCatching {
                        tabManager.tabs.forEach { it.webView.clearCache(true) }
                    }.onSuccess { completed.add(categories[1]) }
                        .onFailure { failures.add(categories[1]) }
                }
                if (selected[2]) {
                    runCatching {
                        CookieManager.getInstance().removeAllCookies {
                            completed.add(categories[2])
                            if (!isFinishing && !isDestroyed) {
                                showClearBrowsingDataResult(completed, failures)
                            }
                        }
                    }.onFailure { failures.add(categories[2]) }
                }
                if (selected[3]) {
                    runCatching { WebStorage.getInstance().deleteAllData() }
                        .onSuccess { completed.add(categories[3]) }
                        .onFailure { failures.add(categories[3]) }
                }

                if (!selected[2] || categories[2] in failures) {
                    showClearBrowsingDataResult(completed, failures)
                }
            }
            .show()
    }

    private fun showClearBrowsingDataResult(
        completed: List<String>,
        failures: List<String>
    ) {
        val message = buildList {
            if (completed.isNotEmpty()) {
                add(getString(R.string.menu_clear_completed, completed.joinToString(", ")))
            }
            if (failures.isNotEmpty()) {
                add(getString(R.string.menu_clear_failed, failures.joinToString(", ")))
            }
        }.joinToString("\n")
        RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_clear_result_title)
            .setMessage(message.ifBlank { getString(R.string.menu_clear_no_result) })
            .setPositiveButton(R.string.dialog_close, null)
            .show()
    }

    private fun printCurrentPage() {
        val tab = tabManager.activeTab
        val webView = tab?.webView
        if (webView == null || webView.url.isNullOrBlank()) {
            Toast.makeText(this, R.string.menu_print_unavailable, Toast.LENGTH_SHORT).show()
            return
        }

        val printManager = getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(this, R.string.menu_print_service_unavailable, Toast.LENGTH_LONG).show()
            return
        }

        runCatching {
            val jobName = getString(
                R.string.menu_print_job_name,
                tab.title.ifBlank { getString(R.string.app_name) }.take(64)
            )
            val adapter = webView.createPrintDocumentAdapter(jobName)
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        }.onFailure {
            Toast.makeText(this, R.string.menu_print_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun showFindInPageDialog() {
        val webView = tabManager.activeTab?.webView ?: return
        val density = resources.displayMetrics.density
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((20 * density).toInt(), (8 * density).toInt(), (20 * density).toInt(), 0)
        }
        val queryInput = EditText(this).apply {
            hint = getString(R.string.menu_find_in_page_hint)
            isSingleLine = true
            isSingleLine = true
        }
        val matchCount = TextView(this).apply {
            text = getString(R.string.menu_find_in_page_count, 0, 0)
            setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
        }
        val navigationRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val previousButton = Button(this).apply { text = getString(R.string.menu_find_previous) }
        val nextButton = Button(this).apply { text = getString(R.string.menu_find_next) }
        navigationRow.addView(previousButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        navigationRow.addView(nextButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        container.addView(queryInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        container.addView(matchCount, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        container.addView(navigationRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val dialog = RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_find_in_page)
            .setView(container)
            .setNegativeButton(R.string.dialog_close, null)
            .create()

        webView.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting && !isFinishing && !isDestroyed) {
                matchCount.text = getString(
                    R.string.menu_find_in_page_count,
                    if (numberOfMatches == 0) 0 else activeMatchOrdinal + 1,
                    numberOfMatches
                )
                val hasMatches = numberOfMatches > 0
                previousButton.isEnabled = hasMatches
                nextButton.isEnabled = hasMatches
            }
        }
        queryInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString().orEmpty()
                if (query.isBlank()) {
                    webView.clearMatches()
                    matchCount.text = getString(R.string.menu_find_in_page_count, 0, 0)
                    previousButton.isEnabled = false
                    nextButton.isEnabled = false
                } else {
                    webView.findAllAsync(query)
                }
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
        previousButton.isEnabled = false
        nextButton.isEnabled = false
        previousButton.setOnClickListener { webView.findNext(false) }
        nextButton.setOnClickListener { webView.findNext(true) }
        dialog.setOnDismissListener {
            webView.setFindListener(null)
            webView.clearMatches()
        }
        dialog.show()
    }

    private fun showSiteInformationDialog() {
        val webView = tabManager.activeTab?.webView
        val pageUrl = webView?.url.orEmpty().ifBlank { tabManager.activeTab?.url.orEmpty() }
        if (pageUrl.isBlank()) {
            Toast.makeText(this, R.string.menu_site_information_unavailable, Toast.LENGTH_SHORT).show()
            return
        }

        val uri = Uri.parse(pageUrl)
        val isHttps = uri.scheme.equals("https", ignoreCase = true)
        val certificate = webView?.certificate
        val connectionLabel = if (isHttps) {
            getString(R.string.menu_site_connection_https)
        } else {
            getString(R.string.menu_site_connection_not_https)
        }
        val certificateDetails = certificate?.let {
            getString(
                R.string.menu_site_certificate_details,
                it.issuedTo.cName.orEmpty().ifBlank { getString(R.string.menu_site_unknown) },
                it.issuedBy.cName.orEmpty().ifBlank { getString(R.string.menu_site_unknown) }
            )
        } ?: getString(R.string.menu_site_certificate_unavailable)

        RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_site_information)
            .setMessage(
                getString(R.string.menu_site_url, pageUrl) +
                    "\n\n" + connectionLabel +
                    "\n\n" + certificateDetails +
                    "\n\n" + getString(R.string.menu_site_security_note)
            )
            .setPositiveButton(R.string.dialog_close, null)
            .show()
    }

    private fun shareCurrentPage() {
        val tab = tabManager.activeTab
        val webView = tab?.webView
        val pageUrl = webView?.url.orEmpty().ifBlank { tab?.url.orEmpty() }
        if (pageUrl.isBlank()) {
            Toast.makeText(this, R.string.menu_share_unavailable, Toast.LENGTH_SHORT).show()
            return
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, pageUrl)
            putExtra(Intent.EXTRA_SUBJECT, tab?.title.orEmpty().ifBlank { pageUrl })
        }
        runCatching {
            startActivity(Intent.createChooser(shareIntent, getString(R.string.menu_share_title)))
        }.onFailure {
            Toast.makeText(this, R.string.menu_share_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun restoreTabs() {
        // The persisted session is the source of truth. Bundle snapshots can be stale
        // after tabs are closed while the Activity remains in the background.
        restorePersistedTabs()
    }

    private fun restorePersistedTabs() {
        val snapshot = tabSessionRepository.restore()
        if (snapshot.tabs.isEmpty()) {
            createTab()
            return
        }
        snapshot.tabs.forEach { entry ->
            val webView = createTrackedWebView()
            val tab = tabManager.add(webView)
            tab.title = entry.title.ifBlank { entry.url.ifBlank { "New Tab" } }
            tab.url = entry.url
            tab.isDesktopMode = entry.isDesktopMode
            tab.groupId = entry.groupId
            applyDesktopSettings(webView, entry.isDesktopMode)
            if (entry.url.isBlank() ||
                !com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(entry.url)
            ) {
                loadGoogleHomePage(webView)
            } else {
                val restoredState = entry.webViewState?.let(::decodeWebViewState)
                    ?.let { state -> runCatching { webView.restoreState(state) }.getOrNull() }
                if (restoredState == null) loadUrlInTab(tab, entry.url)
            }
        }
        tabManager.selectAt(snapshot.activeIndex)
        showActiveTab()
    }

    private fun createTrackedWebView(): WebView {
        val webView = webViewFactory.create(this)
        hlsPlaylistRegistries[webView] = HlsPlaylistRegistry()
        networkObservationRegistries[webView] = MediaNetworkObservationRegistry()
        return webView
    }

    private fun createTab() {
        val webView = createTrackedWebView()
        val tab = tabManager.add(webView)
        showActiveTab()
        loadGoogleHomePage(tab.webView)
        updateBrowserControls()
        saveTabSession()
    }

    private fun loadGoogleHomePage(webView: WebView) {
        tabManager.findByWebView(webView)?.apply {
            url = GOOGLE_HOME_URL
            title = "Google"
        }
        webView.loadUrl(GOOGLE_HOME_URL)
        updateBrowserControls()
    }

    private fun escapeHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun loadHome() {
        val tab = tabManager.activeTab ?: return
        loadGoogleHomePage(tab.webView)
    }

    private fun openAddress() {
        val resolvedUrl = BrowserUrlResolver.resolve(addressInput.text.toString(), searchEngine)
        if (resolvedUrl.isBlank()) {
            loadHome()
            return
        }
        val tab = tabManager.activeTab ?: return
        applyDesktopSettings(tab.webView, isDesktopForUrl(resolvedUrl))
        tab.url = resolvedUrl
        tab.webView.loadUrl(resolvedUrl)
        hideKeyboard()
        addressInput.clearFocus()
    }

    private fun loadUrlInTab(tab: BrowserTab, url: String) {
        if (url.isBlank()) {
            loadGoogleHomePage(tab.webView)
            return
        }
        if (!com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(url)) {
            loadGoogleHomePage(tab.webView)
            return
        }
        applyDesktopSettings(tab.webView, isDesktopForUrl(url))
        tab.webView.loadUrl(url)
    }

    private fun showActiveTab() {
        val tab = tabManager.activeTab ?: return
        cancelOnlinePipelinesExcept(tab.webView)
        if (onlinePlayerWebView !== tab.webView) closeOnlinePlayer(restoreWebVideo = true)
        (tab.webView.parent as? android.view.ViewGroup)?.removeView(tab.webView)
        webViewContainer.removeAllViews()
        webViewContainer.addView(
            tab.webView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        updateBrowserControls()
    }

    private fun showTabsDialog() {
        if (tabManager.tabs.isEmpty()) return
        TabOverviewDialog(
            context = this,
            tabsProvider = { tabManager.tabs },
            activeTabIdProvider = { tabManager.activeTab?.id },
            onSelectTab = { tab ->
                tabManager.select(tab.id)
                showActiveTab()
                saveTabSession()
            },
            onCloseTab = { tab -> closeTabById(tab.id) },
            onNewTab = { createTab() }
        ).show()
    }

    private fun closeTabById(tabId: Long) {
        val wasActive = tabManager.activeTab?.id == tabId
        val removed = tabManager.close(tabId) ?: return
        recordRecentlyClosed(removed)
        destroyWebView(removed.webView)
        if (wasActive) {
            if (tabManager.activeTab == null) createTab() else showActiveTab()
        } else {
            updateBrowserControls()
        }
        saveTabSession()
    }

    private fun closeCurrentTab() {
        val removed = tabManager.closeActive() ?: return
        recordRecentlyClosed(removed)
        destroyWebView(removed.webView)
        if (tabManager.activeTab == null) {
            createTab()
        } else {
            showActiveTab()
        }
        saveTabSession()
    }

    private fun openHomeSearch(query: String) {
        if (query.isBlank()) {
            Toast.makeText(this, "Enter a search or website address", Toast.LENGTH_SHORT).show()
            return
        }
        addressInput.setText(query)
        openAddress()
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            startActivityForResult(intent, REQUEST_VOICE_SEARCH)
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "No speech recognition service is available on this device", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Speech recognition is not permitted on this device", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchVisualSearch() {
        val options = arrayOf("Take a photo", "Choose from gallery")
        RainAlertDialogBuilder(this)
            .setTitle("Search by image")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchCameraCapture()
                    1 -> launchImagePicker()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun launchImagePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        try {
            startActivityForResult(Intent.createChooser(intent, "Choose an image"), REQUEST_IMAGE_PICKER)
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "No image picker is available on this device", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Image access is unavailable on this device", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchCameraCapture() {
        val imageDirectory = File(cacheDir, VISUAL_SEARCH_CACHE_DIRECTORY)
        if (!imageDirectory.exists() && !imageDirectory.mkdirs()) {
            Toast.makeText(this, "Could not prepare camera storage", Toast.LENGTH_LONG).show()
            return
        }
        imageDirectory.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > VISUAL_SEARCH_CACHE_MAX_AGE_MS }
            ?.forEach { it.delete() }

        val imageFile = runCatching {
            File.createTempFile("rain_image_", ".jpg", imageDirectory)
        }.getOrElse {
            Toast.makeText(this, "Could not prepare a temporary image file", Toast.LENGTH_LONG).show()
            return
        }
        val imageUri = runCatching {
            FileProvider.getUriForFile(this, "$packageName.fileprovider", imageFile)
        }.getOrElse {
            imageFile.delete()
            Toast.makeText(this, "Could not prepare secure camera access", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, imageUri)
            clipData = ClipData.newUri(contentResolver, "RAIN camera image", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        pendingCameraImageUri = imageUri
        pendingCameraImageFile = imageFile
        try {
            startActivityForResult(intent, REQUEST_CAMERA_CAPTURE)
        } catch (_: android.content.ActivityNotFoundException) {
            clearPendingCameraImage(deleteFile = true)
            Toast.makeText(this, "No camera app is available on this device", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            clearPendingCameraImage(deleteFile = true)
            Toast.makeText(this, "Camera access was denied by the system", Toast.LENGTH_LONG).show()
        }
    }

    private fun clearPendingCameraImage(deleteFile: Boolean) {
        if (deleteFile) pendingCameraImageFile?.delete()
        pendingCameraImageUri = null
        pendingCameraImageFile = null
    }

    private fun shareImageForVisualSearch(imageUri: Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            clipData = ClipData.newUri(contentResolver, "Selected image", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(Intent.createChooser(shareIntent, "Search image with Google Lens or another app"))
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "No app can receive the selected image", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "The selected image cannot be shared", Toast.LENGTH_LONG).show()
        }
    }

    private fun showAddShortcutDialog() {
        val nameInput = EditText(this).apply {
            hint = "Website name"
            setSingleLine(true)
        }
        val urlInput = EditText(this).apply {
            hint = "https://example.com"
            setSingleLine(true)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val horizontalPadding = (20 * resources.displayMetrics.density).toInt()
            setPadding(horizontalPadding, 8, horizontalPadding, 0)
            addView(nameInput)
            addView(urlInput)
        }
        RainAlertDialogBuilder(this)
            .setTitle("Add website shortcut")
            .setView(content)
            .setPositiveButton("Save") { _, _ ->
                val name = nameInput.text.toString().trim()
                val rawUrl = urlInput.text.toString().trim()
                val resolvedUrl = BrowserUrlResolver.resolveWebsiteShortcut(rawUrl)
                if (name.isBlank() || resolvedUrl == null ||
                    !com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(resolvedUrl)
                ) {
                    Toast.makeText(this, "Enter a name and a valid website address", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val shortcuts = readHomeShortcuts().toMutableList()
                if (shortcuts.any { it.url.equals(resolvedUrl, ignoreCase = true) }) {
                    Toast.makeText(this, "This website is already a shortcut", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                shortcuts.add(HomeShortcut(name, resolvedUrl))
                saveHomeShortcuts(shortcuts)
                tabManager.activeTab?.webView?.let(::loadGoogleHomePage)
                Toast.makeText(this, "Shortcut added", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun readHomeShortcuts(): List<HomeShortcut> {
        val raw = getSharedPreferences(HOME_SHORTCUTS_PREFS, MODE_PRIVATE)
            .getString(HOME_SHORTCUTS_KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val name = item.optString("name").trim()
                    val url = item.optString("url").trim()
                    if (name.isNotBlank() && com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(url)) {
                        add(HomeShortcut(name, url))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveHomeShortcuts(shortcuts: List<HomeShortcut>) {
        val array = JSONArray()
        shortcuts.forEach { shortcut ->
            array.put(JSONObject().put("name", shortcut.name).put("url", shortcut.url))
        }
        getSharedPreferences(HOME_SHORTCUTS_PREFS, MODE_PRIVATE)
            .edit()
            .putString(HOME_SHORTCUTS_KEY, array.toString())
            .apply()
    }

    private fun buildHomeShortcutMarkup(): String =
        readHomeShortcuts().joinToString("") { shortcut ->
            "<a class=\"shortcut custom-shortcut\" href=\"" + escapeHtml(shortcut.url) + "\">" +
                "<span class=\"shortcut-icon\">↗</span><span>" +
                escapeHtml(shortcut.name) + "</span></a>"
        }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_VOICE_SEARCH -> {
                if (resultCode != RESULT_OK || data == null) return
                val spokenText = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull().orEmpty()
                if (spokenText.isBlank()) {
                    Toast.makeText(this, "No speech was recognized", Toast.LENGTH_SHORT).show()
                } else {
                    openHomeSearch(spokenText)
                }
            }
            REQUEST_IMAGE_PICKER -> {
                if (resultCode == RESULT_OK) {
                    data?.data?.let(::shareImageForVisualSearch)
                        ?: Toast.makeText(this, "No image was selected", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_CAMERA_CAPTURE -> {
                val imageUri = pendingCameraImageUri
                val imageFile = pendingCameraImageFile
                clearPendingCameraImage(deleteFile = resultCode != RESULT_OK)
                if (resultCode == RESULT_OK && imageUri != null && imageFile?.isFile == true && imageFile.length() > 0L) {
                    shareImageForVisualSearch(imageUri)
                } else if (resultCode == RESULT_OK) {
                    Toast.makeText(this, "The camera did not return an image", Toast.LENGTH_LONG).show()
                }
            }
            externalPlayerRequestCode -> {
                val sessionId = pendingExternalPlayerSessionId
                pendingExternalPlayerSessionId = null
                if (sessionId != null) {
                    val pending = onlinePipelineSessions[sessionId]
                    val latest = pending?.let { fullscreenVideoPayloads[it.webView] }
                    val stillCurrent = pending != null &&
                        isPendingPayloadCurrent(pending, latest) &&
                        tabManager.activeTab?.webView === pending.webView &&
                        pending.webView.url.orEmpty() == pending.pageUrl &&
                        !isFinishing && !isDestroyed
                    if (stillCurrent) {
                        onlineVideoDetectionPipeline.resume(sessionId)
                    } else {
                        onlineVideoDetectionPipeline.cancel(sessionId)
                        if (pending != null) {
                            onlinePipelineSessions.remove(sessionId)
                            pendingOnlineHandoffs.remove(pending.handoffKey)
                        }
                        externalPauseTargets.remove(sessionId)?.let { target ->
                            val shouldResume = tabManager.activeTab?.webView === target.webView
                            restoreWebsiteElement(target, resume = shouldResume)
                        }
                        if (pending != null && latest != null &&
                            tabManager.activeTab?.webView === pending.webView &&
                            pending.webView.url.orEmpty() == pending.pageUrl
                        ) {
                            validateAndStartOnlinePlayer(pending.webView, latest)
                        }
                    }
                }
            }
        }
    }

    private fun toggleSearchEngine() {
        searchEngine = if (searchEngine == SearchEngine.DUCKDUCKGO) {
            SearchEngine.GOOGLE
        } else {
            SearchEngine.DUCKDUCKGO
        }
        settingsRepository.searchEngine = searchEngine.name
        updateSearchEngineButton()
        Toast.makeText(this, "Search: ${searchEngineLabel()}", Toast.LENGTH_SHORT).show()
    }

    private fun searchEngineLabel(): String =
        if (searchEngine == SearchEngine.DUCKDUCKGO) "DuckDuckGo" else "Google"

    private fun updateSearchEngineButton() {
        searchEngineButton.text = getString(R.string.search_button, searchEngineLabel())
    }

    private fun toggleDesktopMode() {
        val tab = tabManager.activeTab ?: return
        val url = tab.webView.url.orEmpty().ifBlank { tab.url }
        if (!desktopModeManager.setDesktopFor(url, !isDesktopForUrl(url))) {
            Toast.makeText(this, "Open a website before changing display mode", Toast.LENGTH_SHORT).show()
            return
        }
        val enabled = isDesktopForUrl(url)
        applyDesktopSettings(tab.webView, enabled)
        tab.isDesktopMode = enabled
        tab.webView.reload()
        updateBrowserControls()
    }

    private fun isDesktopForUrl(url: String): Boolean =
        if (desktopModeManager.hasPreferenceFor(url)) desktopModeManager.isDesktopFor(url)
        else settingsRepository.defaultDisplayMode == SettingsRepository.DefaultDisplayMode.DESKTOP

    private fun applyDesktopSettings(webView: WebView, enabled: Boolean) {
        val defaultAgent = WebSettings.getDefaultUserAgent(this)
        val desktopAgent = defaultAgent
            .replace(Regex("\\(Linux; Android [^)]+\\)"), "(X11; Linux x86_64)")
            .replace("; wv", "")
            .replace(" Mobile", "")
            .replace(" Version/4.0", "")
        webView.settings.apply {
            userAgentString = if (enabled) desktopAgent else defaultAgent
            useWideViewPort = enabled
            loadWithOverviewMode = enabled
        }
    }

    private fun changeTextZoom(delta: Int) {
        val settings = tabManager.activeTab?.webView?.settings ?: return
        settings.textZoom = (settings.textZoom + delta).coerceIn(50, 200)
    }

    private fun hideKeyboard() {
        val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        manager?.hideSoftInputFromWindow(addressInput.windowToken, 0)
    }

    private fun updateBrowserControls() {
        val tab = tabManager.activeTab
        val topToolbar = findViewById<View>(R.id.top_toolbar)
        topToolbar.visibility = View.VISIBLE

        if (tab == null) {
            statusText.visibility = View.VISIBLE
            statusText.text = getString(R.string.status_no_tab)
            modeText.text = getString(R.string.mode_mobile)
            tabsButton.text = getString(R.string.tabs_count, 0)
            topTabsButton.text = "0"
            topTabsButton.contentDescription = getString(R.string.tabs_count, 0)
            progressBar.visibility = View.GONE
            addressInput.text.clear()
            return
        }

        // tab.url is the last committed page URL; WebView.url may expose a pending navigation.
        val isGoogleHome = BrowserUrlResolver.isGoogleHomePage(tab.url)
        statusText.visibility = if (isGoogleHome) View.GONE else View.VISIBLE

        if (!addressInput.hasFocus()) {
            val address = if (isGoogleHome) "" else {
                tab.url.takeIf { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
            }
            addressInput.setText(address)
        }
        statusText.text = tab.title.ifBlank { getString(R.string.status_ready) }
        modeText.text = if (tab.isDesktopMode) getString(R.string.mode_desktop) else getString(R.string.mode_mobile)
        tabsButton.text = getString(R.string.tabs_count, tabManager.tabs.size)
        topTabsButton.text = tabManager.tabs.size.toString()
        topTabsButton.contentDescription = getString(R.string.tabs_count, tabManager.tabs.size)
        reloadButton.text = if (tab.isLoading) getString(R.string.status_stop) else getString(R.string.action_reload)
        progressBar.progress = tab.progress
        progressBar.visibility = if (!isGoogleHome && tab.isLoading) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.back_button).isEnabled = tab.webView.canGoBack()
        findViewById<Button>(R.id.forward_button).isEnabled = tab.webView.canGoForward()
    }


    private fun cleanupExpiredResumeEntries() {
        storageExecutor.execute {
            runCatching { resumeRepository.clearExpired() }
            runCatching { recentlyClosedRepository.clearExpired() }
        }
    }

    private fun recordRecentlyClosed(tab: BrowserTab) {
        val url = tab.webView.url.orEmpty().ifBlank { tab.url }
        val title = tab.webView.title.orEmpty().ifBlank { tab.title }
        storageExecutor.execute {
            runCatching { recentlyClosedRepository.record(url, title) }
        }
    }

    private fun encodeWebViewState(webView: WebView): String? {
        val state = Bundle()
        if (runCatching { webView.saveState(state) }.getOrNull() == null) return null
        val parcel = Parcel.obtain()
        return try {
            state.writeToParcel(parcel, 0)
            val bytes = parcel.marshall()
            if (bytes.isEmpty() || bytes.size > MAX_WEBVIEW_STATE_BYTES) null
            else Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: RuntimeException) {
            null
        } finally {
            parcel.recycle()
        }
    }

    private fun decodeWebViewState(encoded: String): Bundle? {
        val bytes = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: return null
        if (bytes.isEmpty() || bytes.size > MAX_WEBVIEW_STATE_BYTES) return null
        val parcel = Parcel.obtain()
        return try {
            parcel.unmarshall(bytes, 0, bytes.size)
            parcel.setDataPosition(0)
            Bundle.CREATOR.createFromParcel(parcel).apply {
                classLoader = WebView::class.java.classLoader
            }
        } catch (_: RuntimeException) {
            null
        } finally {
            parcel.recycle()
        }
    }

    private fun saveTabSession() {
        val browserTabs = tabManager.tabs
        val activeTab = tabManager.activeTab
        val baseTimestamp = System.currentTimeMillis()
        val tabs = browserTabs.map { tab ->
            // Persist only the last committed page URL. WebView.url can expose a
            // pending redirect/navigation that the security guard has not allowed.
            val committedUrl = tab.url
            val webViewUrl = tab.webView.url.orEmpty()
            val webViewState = if (
                webViewUrl == committedUrl &&
                (committedUrl.startsWith("https://") || committedUrl.startsWith("http://")) &&
                !SavedPageRepository.isSavedPageUrl(committedUrl)
            ) {
                encodeWebViewState(tab.webView)
            } else null
            TabSessionEntry(
                url = committedUrl,
                title = tab.title.ifBlank { tab.webView.title.orEmpty() },
                isDesktopMode = tab.isDesktopMode,
                webViewState = webViewState,
                groupId = tab.groupId
            )
        }
        val resumeEntries = browserTabs.mapIndexedNotNull { index, tab ->
            val committedUrl = tab.url
            if ((committedUrl.startsWith("https://") || committedUrl.startsWith("http://")) &&
                !SavedPageRepository.isSavedPageUrl(committedUrl)
            ) {
                val priority = if (tab == activeTab) browserTabs.size + 1L else (browserTabs.size - index).toLong()
                Triple(committedUrl, tab.title.ifBlank { tab.webView.title.orEmpty() }, baseTimestamp + priority)
            } else null
        }
        val activeIndex = tabManager.activeIndex
        val activeGroupIds = tabs.mapNotNull { it.groupId }.toSet()
        // Persist the exact open-tab set before returning so a later process
        // recreation cannot resurrect an older Bundle snapshot.
        runCatching { tabSessionRepository.save(tabs, activeIndex) }
        storageExecutor.execute {
            runCatching { tabGroupRepository.prune(activeGroupIds) }
            resumeEntries.forEach { (url, title, updatedAt) ->
                runCatching { resumeRepository.save(url, title, 0L, updatedAt) }
            }
        }
    }

    private fun saveCurrentPage() {
        val tab = tabManager.activeTab
        val webView = tab?.webView
        val sourceUrl = webView?.url.orEmpty().ifBlank { tab?.url.orEmpty() }
        if (webView == null || !com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(sourceUrl) ||
            SavedPageRepository.isSavedPageUrl(sourceUrl)
        ) {
            Toast.makeText(this, R.string.saved_page_open_web_first, Toast.LENGTH_SHORT).show()
            return
        }

        val target = runCatching { savedPageRepository.createArchiveTarget() }.getOrElse {
            Toast.makeText(this, R.string.saved_page_save_failed, Toast.LENGTH_LONG).show()
            return
        }
        val pageTitle = tab.title.ifBlank { sourceUrl }
        runCatching {
            webView.saveWebArchive(target.file.absolutePath, false) { savedPath ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) {
                        target.file.delete()
                        return@runOnUiThread
                    }
                    if (savedPath.isNullOrBlank()) {
                        target.file.delete()
                        Toast.makeText(this, R.string.saved_page_save_failed, Toast.LENGTH_LONG).show()
                        return@runOnUiThread
                    }
                    storageExecutor.execute {
                        val result = runCatching {
                            savedPageRepository.registerArchive(
                                target.id,
                                pageTitle,
                                sourceUrl,
                                savedPath
                            )
                        }
                        if (result.isFailure) target.file.delete()
                        runOnUiThread {
                            if (isFinishing || isDestroyed) return@runOnUiThread
                            result.onSuccess {
                                Toast.makeText(this, R.string.saved_page_saved, Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(this, R.string.saved_page_save_failed, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }
        }.onFailure {
            target.file.delete()
            Toast.makeText(this, R.string.saved_page_save_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun showSavedPagesDialog() {
        val pages = savedPageRepository.list()
        val labels = pages.map { "${it.title}\n${it.sourceUrl}" }.toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_saved_pages)
            .setItems(labels) { _, which ->
                pages.getOrNull(which)?.let { page ->
                    RainAlertDialogBuilder(this)
                        .setTitle(page.title)
                        .setItems(arrayOf(
                            getString(R.string.saved_page_open),
                            getString(R.string.saved_page_delete)
                        )) { _, action ->
                            when (action) {
                                0 -> openSavedPage(page.id)
                                1 -> RainAlertDialogBuilder(this)
                                    .setTitle(R.string.saved_page_delete)
                                    .setMessage(R.string.saved_page_delete_confirm)
                                    .setPositiveButton(R.string.dialog_ok) { _, _ ->
                                        savedPageRepository.delete(page.id)
                                        showSavedPagesDialog()
                                    }
                                    .setNegativeButton(R.string.dialog_cancel, null)
                                    .show()
                            }
                        }
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .show()
                }
            }
            .setNegativeButton(R.string.dialog_close, null)
        if (pages.isEmpty()) builder.setMessage(R.string.saved_page_empty)
        builder.show()
    }

    private fun openSavedPage(id: String) {
        val page = savedPageRepository.get(id)
        val archiveUri = savedPageRepository.contentUri(id)
        if (page == null || archiveUri == null) {
            Toast.makeText(this, R.string.saved_page_missing, Toast.LENGTH_LONG).show()
            return
        }
        startActivity(
            Intent(this, com.rain.browser.library.SavedPageViewerActivity::class.java)
                .putExtra(com.rain.browser.library.SavedPageViewerActivity.EXTRA_SAVED_PAGE_ID, id)
        )
    }

    private fun showResumeDialog() {
        val entries = resumeRepository.list()
        val labels = entries.map { it.title.ifBlank { it.url } + "\n" + it.url }.toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(R.string.resume_title)
            .setItems(labels) { _, which -> entries.getOrNull(which)?.let { openSavedUrl(it.url) } }
            .setNegativeButton("Close", null)
        if (entries.isEmpty()) builder.setMessage(R.string.resume_empty)
        builder.show()
    }


    private fun showRecentlyClosedDialog() {
        val entries = recentlyClosedRepository.list()
        val labels = entries.map { it.title.ifBlank { it.url } + "\n" + it.url }.toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_recently_closed)
            .setItems(labels) { _, which ->
                entries.getOrNull(which)?.let { entry ->
                    openSavedUrl(entry.url)
                    recentlyClosedRepository.delete(entry.id)
                }
            }
            .setNegativeButton(R.string.dialog_close, null)
        if (entries.isEmpty()) {
            builder.setMessage(R.string.menu_recently_closed_empty)
        } else {
            builder.setNeutralButton(R.string.menu_recently_closed_clear) { _, _ ->
                recentlyClosedRepository.clearAll()
            }
        }
        builder.show()
    }


    private fun showTabGroupsDialog() {
        val groups = tabGroupRepository.list()
        val labels = groups.map { group ->
            val count = tabManager.tabs.count { it.groupId == group.id }
            getString(R.string.tab_group_label, group.name, count)
        }.toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(R.string.menu_tab_groups)
            .setPositiveButton(R.string.tab_group_create) { _, _ -> promptCreateTabGroup() }
            .setNegativeButton(R.string.dialog_close, null)
        if (groups.isEmpty()) {
            builder.setMessage(R.string.tab_groups_empty)
        } else {
            builder.setItems(labels) { _, which ->
                groups.getOrNull(which)?.let { group ->
                    Handler(Looper.getMainLooper()).post { showTabGroupActions(group) }
                }
            }
        }
        builder.show()
    }

    private fun promptCreateTabGroup() {
        val nameInput = EditText(this).apply {
            hint = getString(R.string.tab_group_name_hint)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            isSingleLine = true
        }
        RainAlertDialogBuilder(this)
            .setTitle(R.string.tab_group_create)
            .setView(nameInput)
            .setPositiveButton(R.string.dialog_continue) { _, _ ->
                val name = nameInput.text.toString().trim()
                if (name.isBlank()) {
                    Toast.makeText(this, R.string.tab_group_name_required, Toast.LENGTH_SHORT).show()
                } else {
                    Handler(Looper.getMainLooper()).post { showTabGroupMemberPicker(name, null) }
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showTabGroupMemberPicker(groupName: String, existingGroup: TabGroup?) {
        val candidates = tabManager.tabs.filter { it.groupId != existingGroup?.id }
        if (candidates.isEmpty()) {
            Toast.makeText(this, R.string.tab_group_no_tabs_available, Toast.LENGTH_SHORT).show()
            return
        }
        val selected = BooleanArray(candidates.size)
        if (existingGroup == null) {
            candidates.indexOfFirst { it == tabManager.activeTab }.takeIf { it >= 0 }?.let { selected[it] = true }
        }
        val labels = candidates.map { tab ->
            tab.title.ifBlank { tab.url.ifBlank { getString(R.string.tab_group_new_tab) } }
        }.toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(if (existingGroup == null) R.string.tab_group_select_tabs else R.string.tab_group_add_tabs)
            .setMultiChoiceItems(labels, selected) { _, which, checked ->
                selected[which] = checked
            }
            .setPositiveButton(R.string.dialog_save) { _, _ ->
                val chosenTabs = candidates.filterIndexed { index, _ -> selected[index] }
                if (chosenTabs.isEmpty()) {
                    Toast.makeText(this, R.string.tab_group_select_at_least_one, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val group = if (existingGroup == null) {
                    runCatching { tabGroupRepository.create(groupName) }.getOrElse {
                        Toast.makeText(this, R.string.tab_group_save_failed, Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                } else {
                    existingGroup
                }
                chosenTabs.forEach { it.groupId = group.id }
                saveTabSession()
                Handler(Looper.getMainLooper()).post { showTabGroupsDialog() }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
        builder.show()
    }

    private fun showTabGroupActions(group: TabGroup) {
        val actions = arrayOf(
            getString(R.string.tab_group_view_tabs),
            getString(R.string.tab_group_add_tabs),
            getString(R.string.tab_group_rename),
            getString(R.string.tab_group_ungroup),
            getString(R.string.tab_group_close)
        )
        RainAlertDialogBuilder(this)
            .setTitle(group.name)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> Handler(Looper.getMainLooper()).post { showTabGroupTabs(group) }
                    1 -> Handler(Looper.getMainLooper()).post { showTabGroupMemberPicker(group.name, group) }
                    2 -> Handler(Looper.getMainLooper()).post { promptRenameTabGroup(group) }
                    3 -> Handler(Looper.getMainLooper()).post { confirmUngroupTabs(group) }
                    4 -> Handler(Looper.getMainLooper()).post { confirmCloseTabGroup(group) }
                }
            }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun showTabGroupTabs(group: TabGroup) {
        val tabs = tabManager.tabs.filter { it.groupId == group.id }
        val labels = tabs.map { it.title.ifBlank { it.url.ifBlank { getString(R.string.tab_group_new_tab) } } }
            .toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(group.name)
            .setItems(labels) { _, which ->
                tabs.getOrNull(which)?.let { tab ->
                    Handler(Looper.getMainLooper()).post { showTabGroupMemberActions(group, tab) }
                }
            }
            .setNegativeButton(R.string.dialog_close, null)
        if (tabs.isEmpty()) builder.setMessage(R.string.tab_group_no_tabs_available)
        builder.show()
    }

    private fun showTabGroupMemberActions(group: TabGroup, tab: BrowserTab) {
        val actions = arrayOf(
            getString(R.string.tab_group_open_tab),
            getString(R.string.tab_group_remove_tab)
        )
        RainAlertDialogBuilder(this)
            .setTitle(tab.title.ifBlank { tab.url.ifBlank { getString(R.string.tab_group_new_tab) } })
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> {
                        tabManager.select(tab.id)
                        showActiveTab()
                        saveTabSession()
                    }
                    1 -> {
                        tab.groupId = null
                        saveTabSession()
                        Handler(Looper.getMainLooper()).post { showTabGroupTabs(group) }
                    }
                }
            }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun confirmCloseTabGroup(group: TabGroup) {
        val members = tabManager.tabs.filter { it.groupId == group.id }
        if (members.isEmpty()) {
            tabGroupRepository.delete(group.id)
            Handler(Looper.getMainLooper()).post { showTabGroupsDialog() }
            return
        }
        RainAlertDialogBuilder(this)
            .setTitle(R.string.tab_group_close)
            .setMessage(getString(R.string.tab_group_close_confirm, group.name, members.size))
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.tab_group_close) { _, _ ->
                members.forEach { tab -> closeTabById(tab.id) }
                tabGroupRepository.delete(group.id)
                Handler(Looper.getMainLooper()).post { showTabGroupsDialog() }
            }
            .show()
    }

    private fun promptRenameTabGroup(group: TabGroup) {
        val nameInput = EditText(this).apply {
            setText(group.name)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            isSingleLine = true
        }
        RainAlertDialogBuilder(this)
            .setTitle(R.string.tab_group_rename)
            .setView(nameInput)
            .setPositiveButton(R.string.dialog_save) { _, _ ->
                val renamed = runCatching { tabGroupRepository.rename(group.id, nameInput.text.toString()) }
                    .getOrDefault(false)
                if (renamed) Handler(Looper.getMainLooper()).post { showTabGroupsDialog() }
                else Toast.makeText(this, R.string.tab_group_save_failed, Toast.LENGTH_LONG).show()
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun confirmUngroupTabs(group: TabGroup) {
        RainAlertDialogBuilder(this)
            .setTitle(R.string.tab_group_ungroup)
            .setMessage(getString(R.string.tab_group_ungroup_confirm, group.name))
            .setPositiveButton(R.string.tab_group_ungroup) { _, _ ->
                tabManager.tabs.filter { it.groupId == group.id }.forEach { it.groupId = null }
                tabGroupRepository.delete(group.id)
                saveTabSession()
                Handler(Looper.getMainLooper()).post { showTabGroupsDialog() }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showSettingsDialog() {
        val options = arrayOf(
            getString(R.string.settings_language, settingsRepository.language.name),
            getString(R.string.settings_search_engine, settingsRepository.searchEngine),
            getString(R.string.settings_default_display, settingsRepository.defaultDisplayMode.name),
            getString(R.string.settings_history_retention, settingsRepository.autoClearHistoryDays),
            getString(R.string.settings_video_display, getString(if (videoFitMode == VideoFitMode.FIT) R.string.video_fit else R.string.video_crop)),
            getString(R.string.settings_open_source_licenses)
        )
        RainAlertDialogBuilder(this).setTitle(R.string.settings_title).setItems(options) { _, which ->
            when (which) {
                0 -> chooseLanguage()
                1 -> chooseSearchEngine()
                2 -> chooseDefaultDisplayMode()
                3 -> chooseHistoryRetention()
                4 -> chooseVideoFitMode()
                5 -> showOpenSourceLicensesDialog()
            }
        }.setNegativeButton(R.string.dialog_close, null).show()
    }

    private fun showOpenSourceLicensesDialog() {
        val labels = arrayOf(
            "FFmpeg · GNU LGPL 2.1",
            "AndroidX Media · Apache 2.0",
            "FlowVid build notice",
            "FlowVid build tooling · MIT",
            "FFmpeg attribution · LGPL"
        )
        val assetNames = arrayOf(
            "FFmpeg-COPYING.LGPLv2.1.txt",
            "AndroidX-Media-Apache-2.0.txt",
            "FlowVid-NOTICE.txt",
            "FlowVid-MIT-LICENSE.txt",
            "FFmpeg-NOTICE.txt"
        )
        RainAlertDialogBuilder(this)
            .setTitle(R.string.settings_open_source_licenses)
            .setItems(labels) { _, index ->
                showLicenseDocument(labels[index], assetNames[index])
            }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun showLicenseDocument(title: String, assetName: String) {
        val licenseText = runCatching {
            assets.open("licenses/$assetName").bufferedReader().use { it.readText() }
        }.getOrElse {
            "The license text could not be loaded. See docs/THIRD_PARTY_LICENSES.md in the RAIN source repository."
        }
        val scroll = android.widget.ScrollView(this)
        val content = android.widget.TextView(this).apply {
            text = licenseText
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(236, 247, 255))
            setTextIsSelectable(true)
            setPadding(20, 16, 20, 16)
        }
        scroll.addView(content)
        RainAlertDialogBuilder(this)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(R.string.dialog_close, null)
            .show()
    }

    private fun chooseVideoFitMode() {
        val options = arrayOf(
            getString(R.string.video_fit_description),
            getString(R.string.video_crop_description)
        )
        RainAlertDialogBuilder(this)
            .setTitle(R.string.settings_video_display_title)
            .setSingleChoiceItems(options, videoFitMode.ordinal) { dialog, which ->
                videoFitMode = if (which == 0) VideoFitMode.FIT else VideoFitMode.CROP
                getSharedPreferences(VIDEO_DISPLAY_PREFS, MODE_PRIVATE)
                    .edit()
                    .putString(VIDEO_DISPLAY_KEY, videoFitMode.name)
                    .apply()
                tabManager.tabs.forEach { applyVideoFitMode(it.webView) }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun applyVideoFitMode(webView: WebView) {
        val objectFit = if (videoFitMode == VideoFitMode.FIT) "contain" else "cover"
        val script = """
            (function() {
                var style = document.getElementById('rain-video-fit-style');
                if (!style) {
                    style = document.createElement('style');
                    style.id = 'rain-video-fit-style';
                    (document.head || document.documentElement).appendChild(style);
                }
                style.textContent = 'video:fullscreen, video:-webkit-full-screen {' +
                    'object-fit: ${objectFit} !important;' +
                    'width: 100vw !important; height: 100vh !important;' +
                    'object-position: center center !important; }';
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    private fun chooseLanguage() {
        val values = SettingsRepository.Language.values()
        RainAlertDialogBuilder(this).setTitle(R.string.language_title)
            .setItems(arrayOf(getString(R.string.language_system), getString(R.string.language_thai), getString(R.string.language_english))) { _, which ->
                val selected = values[which]
                settingsRepository.language = selected
                val tags = when (selected) {
                    SettingsRepository.Language.SYSTEM -> ""
                    SettingsRepository.Language.THAI -> "th"
                    SettingsRepository.Language.ENGLISH -> "en"
                }
                getSystemService(LocaleManager::class.java).applicationLocales =
                    if (tags.isBlank()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tags)
                recreate()
            }.setNegativeButton(R.string.dialog_cancel, null).show()
    }

    private fun chooseSearchEngine() {
        RainAlertDialogBuilder(this).setTitle(R.string.search_engine_title)
            .setItems(arrayOf("DuckDuckGo", "Google")) { _, which ->
                settingsRepository.searchEngine = if (which == 0) "DUCKDUCKGO" else "GOOGLE"
                searchEngine = if (which == 0) SearchEngine.DUCKDUCKGO else SearchEngine.GOOGLE
                updateSearchEngineButton()
            }.setNegativeButton(R.string.dialog_cancel, null).show()
    }

    private fun chooseDefaultDisplayMode() {
        RainAlertDialogBuilder(this).setTitle(R.string.display_mode_title)
            .setItems(arrayOf(getString(R.string.mode_mobile), getString(R.string.mode_desktop))) { _, which ->
                settingsRepository.defaultDisplayMode = if (which == 0) {
                    SettingsRepository.DefaultDisplayMode.MOBILE
                } else SettingsRepository.DefaultDisplayMode.DESKTOP
            }.setNegativeButton(R.string.dialog_cancel, null).show()
    }

    private fun chooseHistoryRetention() {
        val days = intArrayOf(0, 1, 7, 30, 90)
        val labels = arrayOf(
            getString(R.string.retention_never), getString(R.string.retention_one_day),
            getString(R.string.retention_seven_days), getString(R.string.retention_thirty_days),
            getString(R.string.retention_ninety_days)
        )
        RainAlertDialogBuilder(this).setTitle(R.string.history_retention_title)
            .setItems(labels) { _, which ->
                settingsRepository.autoClearHistoryDays = days[which]
                applyAutomaticHistoryRetention()
            }.setNegativeButton(R.string.dialog_cancel, null).show()
    }

    private fun applyAutomaticHistoryRetention() {
        val days = settingsRepository.autoClearHistoryDays
        if (days > 0) {
            val cutoff = System.currentTimeMillis() - days.toLong() * HISTORY_DAY_MILLIS
            historyRepository.clearOlderThan(cutoff)
        }
    }

    private fun showBookmarksDialog(query: String = "", folder: String? = null) {
        val bookmarks = bookmarkRepository.search(query, folder)
        val labels = bookmarks.map { "${it.title}\n${it.url}" }.toTypedArray()
        val title = if (folder == null) getString(R.string.action_bookmarks) else getString(R.string.bookmark_folder_title, folder)
        val builder = RainAlertDialogBuilder(this)
            .setTitle(title)
            .setItems(labels) { _, which ->
                bookmarks.getOrNull(which)?.let { bookmark ->
                    RainAlertDialogBuilder(this)
                        .setTitle(bookmark.title)
                        .setItems(arrayOf(
                            getString(R.string.bookmark_open),
                            getString(R.string.bookmark_edit),
                            getString(R.string.bookmark_delete)
                        )) { _, action ->
                            when (action) {
                                0 -> openSavedUrl(bookmark.url)
                                1 -> showBookmarkEditor(bookmark)
                                2 -> {
                                    bookmarkRepository.delete(bookmark.id)
                                    showBookmarksDialog(query, folder)
                                }
                            }
                        }
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .show()
                }
            }
            .setPositiveButton(R.string.bookmark_add_current) { _, _ -> addCurrentBookmark() }
            .setNeutralButton(R.string.bookmark_folders) { _, _ -> showBookmarkFoldersDialog(query) }
            .setNegativeButton(R.string.dialog_close, null)
        if (bookmarks.isEmpty()) builder.setMessage(R.string.bookmark_empty)
        builder.show()
    }

    private fun addCurrentBookmark() {
        val tab = tabManager.activeTab ?: return
        val url = tab.webView.url.orEmpty().ifBlank { tab.url }
        if (url.isBlank()) {
            Toast.makeText(this, R.string.bookmark_open_page_first, Toast.LENGTH_SHORT).show()
            return
        }
        showBookmarkEditor(null, url, tab.title)
    }

    private fun showBookmarkEditor(bookmark: com.rain.browser.data.Bookmark?, initialUrl: String = "", initialTitle: String = "") {
        val titleInput = EditText(this).apply {
            hint = getString(R.string.bookmark_title_hint)
            setText(bookmark?.title ?: initialTitle)
            isSingleLine = true
        }
        val urlInput = EditText(this).apply {
            hint = getString(R.string.bookmark_url_hint)
            setText(bookmark?.url ?: initialUrl)
            isSingleLine = true
        }
        val folderInput = EditText(this).apply {
            hint = getString(R.string.bookmark_folder_hint)
            setText(bookmark?.folder ?: "Bookmarks")
            isSingleLine = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val horizontalPadding = (20 * resources.displayMetrics.density).toInt()
            setPadding(horizontalPadding, 0, horizontalPadding, 0)
            addView(titleInput)
            addView(urlInput)
            addView(folderInput)
        }
        val dialog = RainAlertDialogBuilder(this)
            .setTitle(if (bookmark == null) R.string.bookmark_add_title else R.string.bookmark_edit_title)
            .setView(content)
            .setPositiveButton(R.string.dialog_ok, null)
            .setNegativeButton(R.string.dialog_cancel, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val titleValue = titleInput.text.toString()
                val urlValue = urlInput.text.toString().trim()
                val folderValue = folderInput.text.toString().trim().ifBlank { "Bookmarks" }
                runCatching {
                    if (bookmark == null) {
                        bookmarkRepository.add(urlValue, titleValue, folderValue)
                    } else {
                        bookmarkRepository.update(bookmark.id, urlValue, titleValue, folderValue)
                            ?: error("Bookmark no longer exists")
                    }
                }.onSuccess {
                    dialog.dismiss()
                    Toast.makeText(this, R.string.bookmark_saved, Toast.LENGTH_SHORT).show()
                    showBookmarksDialog()
                }.onFailure {
                    Toast.makeText(this, R.string.bookmark_save_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }

    private fun showBookmarkFoldersDialog(query: String = "") {
        val folders = bookmarkRepository.folders()
        val labels = (listOf(getString(R.string.bookmark_all_folders)) + folders).toTypedArray()
        RainAlertDialogBuilder(this)
            .setTitle(R.string.bookmark_folders)
            .setItems(labels) { _, which ->
                if (which == 0) showBookmarksDialog(query)
                else folders.getOrNull(which - 1)?.let { folder ->
                    RainAlertDialogBuilder(this)
                        .setTitle(folder)
                        .setItems(arrayOf(
                            getString(R.string.bookmark_open_folder),
                            getString(R.string.bookmark_rename_folder)
                        )) { _, action ->
                            when (action) {
                                0 -> showBookmarksDialog(query, folder)
                                1 -> promptBookmarkFolderRename(folder, query)
                            }
                        }
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .show()
                }
            }
            .setPositiveButton(R.string.bookmark_create_folder) { _, _ -> promptBookmarkFolderCreate(query) }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun promptBookmarkFolderCreate(query: String) {
        val input = EditText(this).apply { hint = getString(R.string.bookmark_folder_hint) }
        RainAlertDialogBuilder(this)
            .setTitle(R.string.bookmark_create_folder)
            .setView(input)
            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                runCatching { bookmarkRepository.createFolder(input.text.toString()) }
                    .onSuccess { showBookmarkFoldersDialog(query) }
                    .onFailure { Toast.makeText(this, R.string.bookmark_folder_save_failed, Toast.LENGTH_LONG).show() }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun promptBookmarkFolderRename(folder: String, query: String) {
        val input = EditText(this).apply {
            hint = getString(R.string.bookmark_folder_hint)
            setText(folder)
        }
        RainAlertDialogBuilder(this)
            .setTitle(R.string.bookmark_rename_folder)
            .setView(input)
            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                runCatching { bookmarkRepository.renameFolder(folder, input.text.toString()) }
                    .onSuccess { showBookmarkFoldersDialog(query) }
                    .onFailure { Toast.makeText(this, R.string.bookmark_folder_save_failed, Toast.LENGTH_LONG).show() }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showHistoryDialog(query: String = "") {
        val entries = historyRepository.search(query)
        val labels = entries.map { "${it.title.ifBlank { it.url }}\n${it.url}" }.toTypedArray()
        val builder = RainAlertDialogBuilder(this)
            .setTitle(if (query.isBlank()) "History" else "History: $query")
            .setItems(labels) { _, which ->
                entries.getOrNull(which)?.let { entry ->
                    RainAlertDialogBuilder(this)
                        .setTitle(entry.title.ifBlank { entry.url })
                        .setItems(arrayOf("Open", "Delete")) { _, action ->
                            when (action) {
                                0 -> openSavedUrl(entry.url)
                                1 -> {
                                    historyRepository.delete(entry.id)
                                    showHistoryDialog(query)
                                }
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            .setPositiveButton("Clear all") { _, _ ->
                RainAlertDialogBuilder(this)
                    .setTitle("Clear browsing history?")
                    .setMessage("This removes normal browsing history from this device. Private Browsing data is stored separately.")
                    .setPositiveButton("Clear") { _, _ ->
                        historyRepository.clear()
                        Toast.makeText(this, "Browsing history cleared", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNeutralButton("Search") { _, _ -> promptDataSearch("Search history") { showHistoryDialog(it) } }
            .setNegativeButton("Close", null)
        if (entries.isEmpty()) builder.setMessage("No browsing history found.")
        builder.show()
    }

    private fun promptDataSearch(title: String, onSearch: (String) -> Unit) {
        val input = EditText(this).apply {
            hint = "Enter search text"
            setSingleLine(true)
        }
        RainAlertDialogBuilder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Search") { _, _ -> onSearch(input.text.toString().trim()) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openSavedUrl(url: String) {
        if (!com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(url)) {
            Toast.makeText(this, "This saved address is not allowed", Toast.LENGTH_LONG).show()
            return
        }
        val tab = tabManager.activeTab ?: return
        tab.url = url
        applyDesktopSettings(tab.webView, isDesktopForUrl(url))
        tab.webView.loadUrl(url)
    }

    private fun showProtectionDialog() {
        val activeWebView = tabManager.activeTab?.webView
        val currentUrl = activeWebView?.url.orEmpty()
        val hasMatchingThreat = activeWebView != null &&
            activeWebView === lastWebProtectionView &&
            currentUrl == lastWebProtectionPageUrl
        val reportUrl = if (hasMatchingThreat) lastWebProtectionUrl.orEmpty() else currentUrl
        val decision = if (hasMatchingThreat) {
            lastWebProtectionDecision
        } else {
            null
        } ?: WebProtectionManager.Decision(
            action = WebProtectionManager.Action.ALLOW,
            reason = getString(R.string.protection_default_reason)
        )
        val message = if (reportUrl.isBlank()) {
            getString(R.string.protection_open_site)
        } else {
            localizedProtectionMessage(reportUrl, decision) +
                "\n\nFalse-positive reports are shared through Android's share sheet. RAIN does not upload reports automatically."
        }
        RainAlertDialogBuilder(this)
            .setTitle(localizedProtectionTitle(decision))
            .setMessage(message)
            .setPositiveButton(R.string.protection_report) { _, _ ->
                if (reportUrl.isNotBlank()) shareFalsePositiveReport(reportUrl, decision)
            }
            .setNegativeButton(R.string.dialog_close, null)
            .show()
    }

    private fun localizedProtectionTitle(decision: WebProtectionManager.Decision): String = when (decision.action) {
        WebProtectionManager.Action.ALLOW -> getString(R.string.protection_allow_title)
        WebProtectionManager.Action.WARN -> getString(R.string.protection_warn_title)
        WebProtectionManager.Action.BLOCK -> getString(R.string.protection_block_title)
    }

    private fun localizedProtectionMessage(url: String, decision: WebProtectionManager.Decision): String = buildList {
        add(getString(R.string.protection_website, url))
        decision.category?.let { add(getString(R.string.protection_category, it.name.lowercase().replace('_', ' '))) }
        decision.sourceName?.let { add(getString(R.string.protection_source, it)) }
        if (decision.reason.isNotBlank()) add(getString(R.string.protection_reason, decision.reason))
        decision.sourceReference?.takeIf { it.isNotBlank() }?.let { add(getString(R.string.protection_reference, it)) }
    }.joinToString("\n")

    private fun shareFalsePositiveReport(
        url: String,
        decision: WebProtectionManager.Decision?
    ) {
        val safeReportUrl = safeReportOrigin(url)
        val safeDecision = decision?.copy(
            sourceReference = decision.sourceReference?.let(::safeReportOrigin)
        )
        val report = WebProtectionPresentation.falsePositiveReport(
            safeReportUrl,
            safeDecision,
            System.currentTimeMillis()
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "RAIN Browser false-positive report")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(shareIntent, "Share false-positive report"))
    }

    private fun safeReportOrigin(rawUrl: String): String {
        val parsed = Uri.parse(rawUrl)
        val host = parsed.host ?: return rawUrl.substringBefore('?').substringBefore('#').take(256)
        val scheme = parsed.scheme?.takeIf { it == "https" || it == "http" } ?: "https"
        val port = parsed.port.takeIf { it > 0 }?.let { ":$it" }.orEmpty()
        return "$scheme://$host$port"
    }

    private fun showCurrentSitePermissions() {
        val pageUrl = tabManager.activeTab?.webView?.url.orEmpty()
            .ifBlank { tabManager.activeTab?.url.orEmpty() }
        val pageUri = Uri.parse(pageUrl)
        val pageHost = pageUri.host?.takeIf { it.isNotBlank() }
        val pagePort = pageUri.port.takeIf { it != -1 && it != 443 }?.let { ":$it" }.orEmpty()
        val origin = if (
            pageUri.scheme.equals("https", ignoreCase = true) &&
            pageUri.encodedAuthority?.contains("@") != true &&
            pageHost != null
        ) {
            PermissionManager.normalizeOrigin("https://$pageHost$pagePort")
        } else {
            null
        }
        if (origin == null) {
            RainAlertDialogBuilder(this)
                .setTitle(R.string.action_permissions)
                .setMessage(R.string.menu_site_permissions_https_only)
                .setPositiveButton(R.string.dialog_close, null)
                .show()
            return
        }

        val grants = permissionManager.getSiteGrants()[origin].orEmpty()
        if (grants.isEmpty()) {
            RainAlertDialogBuilder(this)
                .setTitle(R.string.action_permissions)
                .setMessage(R.string.menu_site_permissions_empty)
                .setPositiveButton(R.string.dialog_close, null)
                .setNeutralButton(R.string.menu_site_permissions_manage_all) { _, _ ->
                    showSitePermissionManager()
                }
                .show()
            return
        }
        showSitePermissionActions(origin)
    }

    private fun showSitePermissionManager() {
        val grants = permissionManager.getSiteGrants()
        val origins = grants.keys.toList()
        val builder = RainAlertDialogBuilder(this)
            .setTitle("Site permissions")
            .setPositiveButton("App notifications") { _, _ -> showAppNotificationPermission() }
            .setNegativeButton("Close", null)

        if (origins.isEmpty()) {
            builder.setMessage(
                "No site permissions have been granted. Camera, microphone, and location requests require your approval for each HTTPS origin. Website notifications are not supported by the current Android WebView; the separate button manages RAIN app notifications only."
            )
        } else {
            builder.setMessage(
                "Select an origin to review or revoke its saved permissions. Website Notification.requestPermission is not supported by the current Android WebView."
            )
            builder.setItems(origins.map { origin ->
                val labels = grants[origin].orEmpty().map { it.label }.joinToString(", ")
                "$origin\n$labels"
            }.toTypedArray()) { _, which ->
                origins.getOrNull(which)?.let { showSitePermissionActions(it) }
            }
        }
        builder.show()
    }

    private fun showSitePermissionActions(origin: String) {
        val grants = permissionManager.getSiteGrants()[origin].orEmpty().toList()
        if (grants.isEmpty()) {
            showSitePermissionManager()
            return
        }
        val labels = grants.map { "Revoke ${it.label}" }.toTypedArray()
        RainAlertDialogBuilder(this)
            .setTitle(origin)
            .setItems(labels) { _, which ->
                grants.getOrNull(which)?.let { permission ->
                    permissionManager.revoke(origin, permission)
                    recreateTabsAfterPermissionRevocation()
                    Toast.makeText(this, "${permission.label} permission revoked", Toast.LENGTH_SHORT).show()
                    showSitePermissionManager()
                }
            }
            .setNeutralButton("Revoke all") { _, _ ->
                permissionManager.revokeAll(origin)
                recreateTabsAfterPermissionRevocation()
                Toast.makeText(this, "All site permissions revoked", Toast.LENGTH_SHORT).show()
                showSitePermissionManager()
            }
            .setNegativeButton("Close", null)
            .show()
    }


    private fun recreateTabsAfterPermissionRevocation() {
        val activeIndex = tabManager.activeIndex
        val snapshots = tabManager.tabs.map { tab ->
            val state = Bundle()
            runCatching { tab.webView.saveState(state) }
            state.putString(STATE_TITLE, tab.title)
            state.putString(STATE_URL, tab.url)
            state.putBoolean(STATE_DESKTOP, tab.isDesktopMode)
            state.putString(STATE_GROUP_ID, tab.groupId)
            state
        }
        tabManager.clear().forEach { destroyWebView(it.webView) }
        lastWebProtectionView = null
        lastWebProtectionUrl = null
        lastWebProtectionPageUrl = null
        lastWebProtectionDecision = null
        snapshots.forEach { state ->
            val webView = webViewFactory.create(this)
            val tab = tabManager.add(webView)
            tab.title = state.getString(STATE_TITLE).orEmpty().ifBlank { "New Tab" }
            tab.url = state.getString(STATE_URL).orEmpty()
            tab.isDesktopMode = state.getBoolean(STATE_DESKTOP, false)
            tab.groupId = state.getString(STATE_GROUP_ID)
            if (tab.url.isBlank() ||
                !com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(tab.url)
            ) {
                loadGoogleHomePage(webView)
            } else {
                val restored = runCatching { webView.restoreState(state) }.getOrNull()
                if (restored == null) loadUrlInTab(tab, tab.url)
                else applyDesktopSettings(webView, isDesktopForUrl(tab.url))
            }
        }
        if (tabManager.tabs.isEmpty()) {
            createTab()
        } else {
            tabManager.selectAt(activeIndex)
            showActiveTab()
        }
        saveTabSession()
    }

    private fun showAppNotificationPermission() {
        val appNotificationsAllowed =
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val status = if (appNotificationsAllowed) "allowed" else "not allowed"
        RainAlertDialogBuilder(this)
            .setTitle("Notification permissions")
            .setMessage(
                "Website Notification.requestPermission is not supported by the current Android WebView, so RAIN cannot grant website notifications per origin. RAIN app notifications are currently $status; this is a separate Android app-level setting."
            )
            .setPositiveButton("Open Android settings") { _, _ -> openAppNotificationSettings() }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        runCatching { startActivity(intent) }
            .onFailure {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$packageName")
                    )
                )
            }
    }

    override fun onWebPermissionRequested(view: WebView, request: PermissionRequest) {
        if (SavedPageRepository.isSavedPageAssetOrigin(request.origin.toString())) {
            request.deny()
            return
        }
        val origin = PermissionManager.normalizeOrigin(request.origin.toString())
        if (origin == null) {
            request.deny()
            return
        }

        val resources = request.resources?.toList().orEmpty()
        if (resources.isEmpty()) {
            request.deny()
            return
        }

        val mapped = resources.mapNotNull { resource ->
            when (resource) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE -> PermissionManager.SitePermission.CAMERA
                PermissionRequest.RESOURCE_AUDIO_CAPTURE -> PermissionManager.SitePermission.MICROPHONE
                else -> null
            }
        }
        if (mapped.size != resources.size) {
            request.deny()
            return
        }

        val androidPermissions = buildList {
            if (PermissionManager.SitePermission.CAMERA in mapped) add(Manifest.permission.CAMERA)
            if (PermissionManager.SitePermission.MICROPHONE in mapped) add(Manifest.permission.RECORD_AUDIO)
        }.distinct().toTypedArray()

        if (pendingWebPermission != null) {
            request.deny()
            return
        }

        if (mapped.all { permissionManager.isGranted(origin, it) } &&
            androidPermissions.all(::isRuntimePermissionGranted)
        ) {
            runCatching { request.grant(resources.toTypedArray()) }
            return
        }

        val labels = mapped.map { it.label }.distinct().joinToString(" and ")
        RainAlertDialogBuilder(this)
            .setTitle("Website permission")
            .setMessage("$origin requests access to $labels. Allow this origin to use these device features?")
            .setPositiveButton("Allow") { _, _ ->
                pendingWebPermission = PendingWebPermission(
                    request, origin, resources.toTypedArray(), mapped, androidPermissions
                )
                val missing = androidPermissions.filterNot(::isRuntimePermissionGranted).toTypedArray()
                if (missing.isEmpty()) {
                    completeWebPermissionRequest(true)
                } else {
                    requestPermissions(missing, REQUEST_SITE_PERMISSION)
                }
            }
            .setNegativeButton("Deny") { _, _ -> runCatching { request.deny() } }
            .setOnCancelListener { runCatching { request.deny() } }
            .show()
    }

    override fun onWebPermissionRequestCanceled(request: PermissionRequest) {
        if (pendingWebPermission?.request == request) pendingWebPermission = null
    }

    override fun onGeolocationPermissionRequested(
        origin: String,
        callback: GeolocationPermissions.Callback
    ) {
        if (SavedPageRepository.isSavedPageAssetOrigin(origin)) {
            callback.invoke(origin, false, false)
            return
        }
        val normalizedOrigin = PermissionManager.normalizeOrigin(origin)
        if (normalizedOrigin == null) {
            callback.invoke(origin, false, false)
            return
        }

        if (permissionManager.isGranted(
                normalizedOrigin,
                PermissionManager.SitePermission.LOCATION
            ) && hasRuntimeLocationPermission()
        ) {
            callback.invoke(origin, true, false)
            return
        }

        RainAlertDialogBuilder(this)
            .setTitle("Location permission")
            .setMessage("$normalizedOrigin wants to access your device location. Allow this site?")
            .setPositiveButton("Allow") { _, _ ->
                pendingGeoPermission = PendingGeoPermission(origin, callback)
                if (hasRuntimeLocationPermission()) {
                    completeGeoPermissionRequest(true)
                } else {
                    requestPermissions(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ),
                        REQUEST_GEOLOCATION
                    )
                }
            }
            .setNegativeButton("Deny") { _, _ -> callback.invoke(origin, false, false) }
            .setOnCancelListener { callback.invoke(origin, false, false) }
            .show()
    }

    private fun completeWebPermissionRequest(granted: Boolean) {
        val pending = pendingWebPermission ?: return
        pendingWebPermission = null
        if (!granted || !pending.androidPermissions.all(::isRuntimePermissionGranted)) {
            runCatching { pending.request.deny() }
            return
        }
        pending.sitePermissions.forEach { permission ->
            permissionManager.grant(pending.origin, permission)
        }
        runCatching { pending.request.grant(pending.resources) }
    }

    private fun completeGeoPermissionRequest(granted: Boolean) {
        val pending = pendingGeoPermission ?: return
        pendingGeoPermission = null
        val allowed = granted && hasRuntimeLocationPermission()
        if (allowed) {
            permissionManager.grant(
                pending.origin,
                PermissionManager.SitePermission.LOCATION
            )
        }
        pending.callback.invoke(pending.origin, allowed, false)
    }

    private fun isRuntimePermissionGranted(permission: String): Boolean =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun hasRuntimeLocationPermission(): Boolean =
        isRuntimePermissionGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
            isRuntimePermissionGranted(Manifest.permission.ACCESS_COARSE_LOCATION)

    override fun onDownloadRequested(
        view: WebView,
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
        contentLength: Long
    ) {
        runOnUiThread {
            val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val decision = DownloadPolicy.evaluate(url, guessedName, mimeType)
            if (decision.action == DownloadPolicy.Action.BLOCK) {
                RainAlertDialogBuilder(this)
                    .setTitle(R.string.download_blocked)
                    .setMessage(decision.fileName + "\n\n" + localizedDownloadReason(decision.reason))
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@runOnUiThread
            }

            val message = buildString {
                appendLine(getString(R.string.download_file, decision.fileName))
                appendLine(getString(R.string.download_source, decision.sourceHost ?: "Unknown"))
                appendLine(getString(R.string.download_type, decision.mimeType.ifBlank { "Unknown" }))
                appendLine(getString(R.string.download_size, if (contentLength > 0) android.text.format.Formatter.formatFileSize(this@MainActivity, contentLength) else "Unknown"))
                appendLine()
                append(localizedDownloadReason(decision.reason))
            }
            RainAlertDialogBuilder(this)
                .setTitle(if (decision.isApk) R.string.download_apk_confirm else R.string.download_confirm)
                .setMessage(message)
                .setPositiveButton(R.string.download_action) { _, _ ->
                    enqueueDownload(decision, url, userAgent)
                }
                .setNegativeButton(R.string.dialog_cancel, null)
                .show()
        }
    }

    private fun localizedDownloadReason(reason: String): String = when (reason) {
        "The download URL is invalid or uses an unsupported source." -> getString(R.string.download_reason_invalid)
        "The server did not provide a safe file name." -> getString(R.string.download_reason_filename)
        "This executable or script file type is blocked by RAIN." -> getString(R.string.download_reason_executable)
        "The file extension does not match the server's HTML content type." -> getString(R.string.download_reason_html)
        "The APK extension conflicts with the reported content type." -> getString(R.string.download_reason_apk)
        "The file extension and reported content type do not match." -> getString(R.string.download_reason_mismatch)
        "APK files can install applications. RAIN will only save this file and will never install it automatically. Verify the publisher before opening it." -> getString(R.string.download_reason_apk_confirm)
        "This download uses an unencrypted HTTP connection. Confirm only if you trust the source." -> getString(R.string.download_reason_http)
        "RAIN cannot confidently identify this file type. Review the source and file name before downloading." -> getString(R.string.download_reason_unknown)
        "Review the source and file details before confirming the download." -> getString(R.string.download_reason_review)
        else -> reason
    }

    private fun enqueueDownload(
        decision: DownloadPolicy.Decision,
        url: String,
        userAgent: String
    ) {
        val manager = getSystemService(DOWNLOAD_SERVICE) as? DownloadManager
        if (manager == null) {
            Toast.makeText(this, R.string.download_service_unavailable, Toast.LENGTH_LONG).show()
            return
        }

        val request = runCatching {
            DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(decision.fileName)
                setDescription(getString(R.string.download_description, decision.sourceHost ?: "website"))
                if (decision.mimeType.isNotBlank()) setMimeType(decision.mimeType)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, decision.fileName)
                setAllowedOverRoaming(false)
                if (userAgent.isNotBlank() && userAgent.length <= 512) {
                    addRequestHeader("User-Agent", userAgent)
                }
            }
        }.getOrElse {
            Toast.makeText(this, R.string.download_prepare_failed, Toast.LENGTH_LONG).show()
            return
        }

        runCatching { manager.enqueue(request) }
            .onSuccess {
                Toast.makeText(this, R.string.download_added, Toast.LENGTH_LONG).show()
            }
            .onFailure {
                Toast.makeText(this, getString(R.string.download_start_failed, it.message.orEmpty()), Toast.LENGTH_LONG).show()
            }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_VIDEO_NOTIFICATION -> {
                val pending = pendingVideoDownload
                pendingVideoDownload = null
                pending?.let(::startConfirmedVideoDownload)
            }
            REQUEST_AUDIO_NOTIFICATION -> {
                val pending = pendingAudioDownload
                pendingAudioDownload = null
                pending?.let(::startConfirmedAudioDownload)
            }
            REQUEST_DASH_NOTIFICATION -> {
                val pending = pendingDashDownload
                pendingDashDownload = null
                pending?.let(::startConfirmedDashDownload)
            }
            REQUEST_SITE_PERMISSION -> completeWebPermissionRequest(
                permissions.isNotEmpty() && permissions.all(::isRuntimePermissionGranted)
            )
            REQUEST_GEOLOCATION -> completeGeoPermissionRequest(
                permissions.isNotEmpty() && hasRuntimeLocationPermission()
            )
        }
    }

    override fun onSafeBrowsingThreat(view: WebView, url: String, threatType: Int) {
        val category = when (threatType) {
            WebViewClient.SAFE_BROWSING_THREAT_MALWARE ->
                WebProtectionManager.ThreatCategory.MALWARE
            WebViewClient.SAFE_BROWSING_THREAT_PHISHING ->
                WebProtectionManager.ThreatCategory.PHISHING
            else -> null
        }
        val reason = when (threatType) {
            WebViewClient.SAFE_BROWSING_THREAT_MALWARE ->
                "Android Safe Browsing identified a malware threat."
            WebViewClient.SAFE_BROWSING_THREAT_PHISHING ->
                "Android Safe Browsing identified a phishing threat."
            WebViewClient.SAFE_BROWSING_THREAT_UNWANTED_SOFTWARE ->
                "Android Safe Browsing identified potentially unwanted software."
            WebViewClient.SAFE_BROWSING_THREAT_BILLING ->
                "Android Safe Browsing identified a billing-related threat."
            else -> "Android Safe Browsing identified a threat (type $threatType)."
        }
        lastWebProtectionUrl = url
        lastWebProtectionPageUrl = view.url.orEmpty()
        lastWebProtectionView = view
        lastWebProtectionDecision = WebProtectionManager.Decision(
            action = WebProtectionManager.Action.BLOCK,
            category = category,
            reason = reason,
            sourceName = "Android WebView Safe Browsing",
            sourceReference = url
        )
    }

    override fun onNavigationRequested(view: WebView, url: String) {
        if (url.startsWith("rain://", ignoreCase = true)) {
            val currentTab = tabManager.findByWebView(view) ?: return
            if (currentTab.url.isNotBlank()) return
            val uri = Uri.parse(url)
            when (uri.host) {
                "search" -> openHomeSearch(uri.getQueryParameter("q").orEmpty())
                "voice" -> launchVoiceSearch()
                "visual-search" -> launchVisualSearch()
                "add-shortcut" -> showAddShortcutDialog()
            }
            return
        }
        val tab = tabManager.findByWebView(view) ?: return
        pendingAllowedNavigationUrls[view] = url
        val desktop = isDesktopForUrl(url)
        applyDesktopSettings(view, desktop)
        tab.isDesktopMode = desktop
    }

    override fun onCrossSiteNavigationRequested(view: WebView, url: String) {
        if (tabManager.findByWebView(view) == null ||
            !com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(url)
        ) return

        val destinationHost = Uri.parse(url).host ?: "another website"
        RainAlertDialogBuilder(this)
            .setTitle(R.string.navigation_leave_title)
            .setMessage(getString(R.string.navigation_leave_message, destinationHost))
            .setPositiveButton(R.string.navigation_continue) { _, _ ->
                if (tabManager.findByWebView(view) != null &&
                    com.rain.browser.network.NetworkPolicyManager.isAllowedWebUrl(url)
                ) {
                    pendingAllowedNavigationUrls[view] = url
                    view.loadUrl(url)
                }
            }
            .setNegativeButton(R.string.navigation_stay, null)
            .setOnCancelListener { }
            .show()
    }

    override fun onExternalNavigationRequested(view: WebView, url: String) {
        if (tabManager.findByWebView(view) == null ||
            !NavigationGuardPolicy.isAllowedExternalUrl(url)
        ) return

        val uri = Uri.parse(url)
        val scheme = uri.scheme.orEmpty().lowercase()
        val externalIntent = Intent(Intent.ACTION_VIEW, uri)
        RainAlertDialogBuilder(this)
            .setTitle(R.string.external_open_title)
            .setMessage(getString(R.string.external_open_message, scheme))
            .setPositiveButton(R.string.navigation_open) { _, _ ->
                if (tabManager.findByWebView(view) != null) {
                    runCatching { startActivity(externalIntent) }
                        .onFailure {
                            Toast.makeText(
                                this,
                                getString(R.string.external_no_app),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onVideoPlayerMessage(view: WebView, payload: JSONObject) {
        when (payload.optString("type")) {
            "play", "active", "iframe-active" -> {
                val snapshot = JSONObject(payload.toString())
                if (snapshot.optString("sourceRevision").isBlank()) {
                    snapshot.put("sourceRevision", "0")
                }
                fullscreenVideoPayloads[view] = snapshot
                // An external player owns the foreground until its Activity result returns.
                if (pendingExternalPlayerSessionId != null) return
                val hasActivePipeline = onlinePipelineSessions.values.any { it.webView === view }
                if (tabManager.activeTab?.webView === view &&
                    (fullscreenOwner === view || hasActivePipeline || onlinePlayerWebView === view)
                ) {
                    validateAndStartOnlinePlayer(view, snapshot)
                }
            }
            "geometry" -> {
                if (onlinePlayerWebView === view &&
                    onlinePlayerElementId == payload.optString("id") &&
                    !onlinePlayerFullscreen
                ) updateOnlinePlayerBounds(view, payload)
            }
        }
    }

    private fun onlineHandoffKey(
        view: WebView,
        elementId: String,
        rawSource: String,
        sourceRevision: String,
        isIframe: Boolean
    ): String =
        "${System.identityHashCode(view)}:$elementId:${onlineResumeKey(rawSource)}:$sourceRevision:${if (isIframe) "iframe" else "document"}"

    private fun createVideoDetectionSourceProvider(): VideoDetectionSourceProvider =
        object : VideoDetectionSourceProvider {
            override fun observedNetworkCandidates(
                session: VideoDetectionPipeline.Session
            ): Set<String> {
                val pending = onlinePipelineSessions[session.id] ?: return emptySet()
                return networkObservationRegistries[pending.webView]
                    ?.mediaCandidateUrls()
                    .orEmpty()
            }

            override fun query(
                session: VideoDetectionPipeline.Session,
                query: VideoDetectionSourceProvider.Query,
                callback: (VideoDetectionSourceProvider.Observation?) -> Unit
            ): VideoDetectionPipeline.Cancellation {
                val pending = onlinePipelineSessions[session.id]
                if (pending == null) {
                    callback(null)
                    return VideoDetectionPipeline.Cancellation { }
                }

                val elementId = JSONObject.quote(session.elementId)
                val expression = when (query) {
                    VideoDetectionSourceProvider.Query.ACTIVE_VIDEO ->
                        "window.__rainQueryActiveVideoSource && window.__rainQueryActiveVideoSource($elementId)"
                    VideoDetectionSourceProvider.Query.SAME_ORIGIN_IFRAME ->
                        "(window.__rainFindIframeVideoSource && window.__rainFindIframeVideoSource($elementId)) || " +
                            "(window.__rainFindActiveIframeVideoSource && window.__rainFindActiveIframeVideoSource($elementId))"
                    VideoDetectionSourceProvider.Query.PLAYER_ADAPTER ->
                        "window.__rainQueryPlayerAdapterSource && window.__rainQueryPlayerAdapterSource($elementId)"
                    VideoDetectionSourceProvider.Query.BLOB_SOURCE ->
                        "window.__rainResolveBlobSource && window.__rainResolveBlobSource($elementId)"
                }
                val script = "(function(){try{return $expression || null;}catch(error){return null;}})();"
                val cancelled = AtomicBoolean(false)

                runOnUiThread {
                    if (cancelled.get()) return@runOnUiThread
                    if (isFinishing || isDestroyed ||
                        tabManager.findByWebView(pending.webView) == null
                    ) {
                        callback(null)
                        return@runOnUiThread
                    }
                    runCatching {
                        pending.webView.evaluateJavascript(script) { encoded ->
                            if (cancelled.get()) return@evaluateJavascript
                            val observation = runCatching {
                                val jsonText = JSONTokener(encoded ?: "null").nextValue() as? String
                                    ?: return@runCatching null
                                val json = JSONObject(jsonText)
                                VideoDetectionSourceProvider.Observation(
                                    sourceUrl = json.optString("source").trim(),
                                    elementSource = json.optString("elementSource").trim(),
                                    mimeType = json.optString("mimeType").takeIf { it.isNotBlank() },
                                    framework = json.optString("framework").takeIf { it.isNotBlank() },
                                    sourceKind = json.optString("sourceKind").takeIf { it.isNotBlank() },
                                    elementId = json.optString("elementId").trim(),
                                    sourceRevision = json.optString("sourceRevision").trim()
                                )
                            }.getOrNull()
                            if (!cancelled.get()) callback(observation)
                        }
                    }.onFailure {
                        if (!cancelled.get()) callback(null)
                    }
                }
                return VideoDetectionPipeline.Cancellation { cancelled.set(true) }
            }
        }

    private fun initializeOnlineVideoDetectionPipeline() {
        onlineVideoDetectionPipeline = VideoDetectionPipeline(
            strategies = DefaultVideoDetectionStrategies.create(
                playerValidationExecutor,
                createVideoDetectionSourceProvider()
            ),
            isSessionCurrent = { session ->
                session.generation == onlinePipelineGeneration &&
                    isOnlinePipelineSessionCurrent(session.id)
            },
            listener = object : VideoDetectionPipeline.Listener {
                override fun onPlayableSource(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate,
                    complete: (Boolean) -> Unit
                ): VideoDetectionPipeline.Cancellation {
                    val cancelled = AtomicBoolean(false)
                    val nativeCancellation = AtomicReference<VideoDetectionPipeline.Cancellation?>(null)
                    runOnUiThread {
                        if (cancelled.get()) return@runOnUiThread
                        val pending = onlinePipelineSessions[session.id]
                        if (pending == null) {
                            complete(false)
                            return@runOnUiThread
                        }
                        val targetElementId = candidate.elementId.ifBlank { pending.elementId }
                        val targetRevision = candidate.elementRevision.ifBlank { pending.sourceRevision }
                        val cancellation = handoffFullscreenVideoToRainPlayer(
                            view = pending.webView,
                            elementId = targetElementId,
                            rawSource = pending.rawSource,
                            source = candidate.url,
                            mimeType = candidate.mimeType ?: "video/*",
                            requestHeaders = candidate.requestHeaders,
                            elementSource = candidate.elementSource.ifBlank { pending.rawSource },
                            elementRevision = targetRevision,
                            payload = pending.payload,
                            handoffKey = pending.handoffKey,
                            startupTimeoutMs = onlinePlaybackEvidenceTimeoutMs(method, candidate)
                        ) { started ->
                            if (!cancelled.get()) complete(started)
                            if (started && !cancelled.get()) {
                                onlinePipelineSessions.remove(session.id)
                                pendingOnlineHandoffs.remove(pending.handoffKey)
                                externalPauseTargets.remove(session.id)
                            }
                        }
                        nativeCancellation.set(cancellation)
                        if (cancelled.get()) nativeCancellation.getAndSet(null)?.cancel()
                    }
                    return VideoDetectionPipeline.Cancellation {
                        if (cancelled.compareAndSet(false, true)) {
                            nativeCancellation.getAndSet(null)?.cancel()
                        }
                    }
                }

                override fun onDownloadCandidate(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate
                ) {
                    val pending = onlinePipelineSessions[session.id] ?: return
                    val webView = pending.webView
                    val aggregator = downloadMediaCandidates.computeIfAbsent(webView) {
                        MediaCandidateAggregator()
                    }
                    aggregator.upsert(
                        MediaCandidateAggregator.Observation(
                            url = candidate.url,
                            tabId = System.identityHashCode(webView).toString(),
                            pageUrl = pending.pageUrl,
                            method = method.name,
                            mimeType = candidate.mimeType,
                            title = pending.payload.optString("title").ifBlank { "วิดีโอออนไลน์" },
                            sourceKind = candidate.sourceKind,
                            elementId = candidate.elementId.ifBlank { pending.elementId },
                            sourceRevision = candidate.elementRevision.ifBlank { pending.sourceRevision }
                        )
                    )
                }

                override fun onUserActionRequired(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate,
                    complete: (VideoDetectionPipeline.UserActionDecision) -> Unit
                ) {
                    runOnUiThread {
                        val pending = onlinePipelineSessions[session.id]
                        if (pending == null || isFinishing || isDestroyed ||
                            !isOnlinePipelineSessionCurrent(session.id)
                        ) {
                            complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
                            return@runOnUiThread
                        }
                        val target = ExternalPauseTarget(
                            webView = pending.webView,
                            elementId = candidate.elementId.ifBlank { pending.elementId },
                            elementSource = candidate.elementSource.ifBlank { pending.rawSource },
                            sourceRevision = candidate.elementRevision.ifBlank { pending.sourceRevision }
                        )
                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(
                                Uri.parse(candidate.url),
                                candidate.mimeType?.takeIf { it.isNotBlank() } ?: "video/*"
                            )
                        }
                        RainAlertDialogBuilder(this@MainActivity)
                            .setTitle("เปิดวิดีโอด้วยแอปภายนอก")
                            .setMessage("RAIN Player เล่นแหล่งนี้ไม่ได้ ต้องการลองเปิดด้วยแอปเล่นวิดีโอที่ติดตั้งไว้หรือไม่?")
                            .setNegativeButton("ยกเลิก") { _, _ ->
                                complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
                            }
                            .setOnCancelListener {
                                complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
                            }
                            .setPositiveButton("เลือกแอป") { _, _ ->
                                val pauseScript = buildWebsitePauseScript(target)
                                target.webView.evaluateJavascript(pauseScript) { pauseResult ->
                                    if (pauseResult != "true" || !isOnlinePipelineSessionCurrent(session.id)) {
                                        if (pauseResult == "true") {
                                            restoreWebsiteElement(
                                                target,
                                                resume = tabManager.activeTab?.webView === target.webView
                                            )
                                        }
                                        complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
                                        return@evaluateJavascript
                                    }
                                    try {
                                        externalPauseTargets[session.id] = target
                                        pendingExternalPlayerSessionId = session.id
                                        startActivityForResult(
                                            Intent.createChooser(viewIntent, "เลือกแอปเล่นวิดีโอ"),
                                            externalPlayerRequestCode
                                        )
                                        complete(VideoDetectionPipeline.UserActionDecision.SUSPEND_PIPELINE)
                                    } catch (error: Exception) {
                                        pendingExternalPlayerSessionId = null
                                        externalPauseTargets.remove(session.id)
                                        restoreWebsiteElement(
                                            target,
                                            resume = tabManager.activeTab?.webView === target.webView
                                        )
                                        complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
                                    }
                                }
                            }
                            .show()
                    }
                }

                override fun onExhausted(session: VideoDetectionPipeline.Session) {
                    runOnUiThread {
                        websiteFallbackHandoffKeys.add(session.id)
                        val pending = onlinePipelineSessions.remove(session.id)
                        if (pending != null) pendingOnlineHandoffs.remove(pending.handoffKey)
                        if (pendingExternalPlayerSessionId == session.id) {
                            pendingExternalPlayerSessionId = null
                        }
                        externalPauseTargets.remove(session.id)?.let { target ->
                            val shouldResume = tabManager.activeTab?.webView === target.webView
                            restoreWebsiteElement(target, resume = shouldResume)
                        }
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(
                                this@MainActivity,
                                "RAIN Player ยังไม่สามารถเล่นแหล่งนี้ได้ จึงคงเครื่องเล่นของเว็บไซต์ไว้",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                override fun onDiagnostic(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    outcome: String,
                    elapsedMs: Long,
                    reasonCode: String?
                ) {
                    android.util.Log.d(
                        "RAIN_VIDEO_PIPELINE",
                        "generation=${session.generation} method=${method.order} outcome=$outcome elapsedMs=$elapsedMs reason=${reasonCode.orEmpty()}"
                    )
                }
            },
            timeoutExecutor = pipelineTimeoutExecutor
        )
    }

    private fun onlinePlaybackEvidenceTimeoutMs(
        method: VideoDetectionPipeline.Method,
        candidate: VideoDetectionPipeline.Candidate
    ): Long = when {
        method == VideoDetectionPipeline.Method.HLS_STREAMING -> 12_000L
        candidate.sourceKind == "blob-fetch" -> 10_000L
        method == VideoDetectionPipeline.Method.REQUEST_HEADERS -> 9_000L
        method == VideoDetectionPipeline.Method.IN_APP_SCRIPT -> 8_000L
        else -> 8_000L
    }

    private fun buildWebsitePauseScript(target: ExternalPauseTarget): String =
        "window.__rainNativePlayerPause ? window.__rainNativePlayerPause(" +
            JSONObject.quote(target.elementId) + "," +
            JSONObject.quote(target.elementSource) + "," +
            JSONObject.quote(target.sourceRevision) + ") : false;"

    private fun restoreWebsiteElement(target: ExternalPauseTarget, resume: Boolean) {
        if (target.elementId.isBlank()) return
        val script = "window.__rainNativePlayerRestore && window.__rainNativePlayerRestore(" +
            JSONObject.quote(target.elementId) + "," +
            (if (resume) "true" else "false") + "," +
            JSONObject.quote(target.elementSource) + "," +
            JSONObject.quote(target.sourceRevision) + ");"
        runCatching { target.webView.evaluateJavascript(script, null) }
    }

    private fun isPendingPayloadCurrent(
        pending: PendingOnlinePipelineSession,
        latest: JSONObject?
    ): Boolean = latest != null &&
        latest.optString("id") == pending.elementId &&
        latest.optString("src").trim() == pending.rawSource &&
        latest.optString("sourceRevision").ifBlank { "0" } == pending.sourceRevision &&
        latest.optBoolean("isIframe") == pending.isIframe

    private fun isOnlinePipelineSessionCurrent(sessionId: String): Boolean {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return isOnlinePipelineSessionCurrentOnMainThread(sessionId)
        }

        val result = AtomicBoolean(false)
        val completed = CountDownLatch(1)
        runOnUiThread {
            try {
                result.set(isOnlinePipelineSessionCurrentOnMainThread(sessionId))
            } finally {
                completed.countDown()
            }
        }
        return try {
            completed.await(2, TimeUnit.SECONDS) && result.get()
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
    }

    private fun isOnlinePipelineSessionCurrentOnMainThread(sessionId: String): Boolean {
        val pending = onlinePipelineSessions[sessionId] ?: return false
        return tabManager.findByWebView(pending.webView) != null &&
            tabManager.activeTab?.webView === pending.webView &&
            isPendingPayloadCurrent(pending, fullscreenVideoPayloads[pending.webView]) &&
            pending.webView.url.orEmpty() == pending.pageUrl
    }

    private fun cancelOnlinePipelineForWebView(view: WebView) {
        onlinePipelineSessions.entries
            .filter { it.value.webView === view }
            .forEach { entry ->
                onlineVideoDetectionPipeline.cancel(entry.key)
                onlinePipelineSessions.remove(entry.key)
                pendingOnlineHandoffs.remove(entry.value.handoffKey)
                val externalTarget = externalPauseTargets.remove(entry.key)
                if (pendingExternalPlayerSessionId == entry.key) {
                    pendingExternalPlayerSessionId = null
                } else {
                    externalTarget?.let { restoreWebsiteElement(it, resume = false) }
                }
            }
    }

    private fun cancelOnlinePipelinesExcept(activeView: WebView) {
        onlinePipelineSessions.entries
            .filter { it.value.webView !== activeView }
            .map { it.value.webView }
            .distinct()
            .forEach(::cancelOnlinePipelineForWebView)
    }

    private fun validateAndStartOnlinePlayer(
        view: WebView,
        payload: JSONObject
    ) {
        val rawSource = payload.optString("src").trim()
        val elementId = payload.optString("id").trim()
        val sourceRevision = payload.optString("sourceRevision").ifBlank { "0" }
        val isIframe = payload.optBoolean("isIframe")
        if (elementId.isBlank() || tabManager.findByWebView(view) == null) return
        if (pendingExternalPlayerSessionId != null) return

        val handoffKey = onlineHandoffKey(view, elementId, rawSource, sourceRevision, isIframe)
        if (handoffKey in websiteFallbackHandoffKeys) return

        if (onlinePlayerWebView === view && onlinePlayerElementId != elementId) {
            closeOnlinePlayer(restoreWebVideo = true, resumeWebsiteVideo = false)
        }
        if (onlinePlayerWebView === view && onlinePlayerElementId == elementId) {
            if (onlinePlayerRawSource == rawSource &&
                onlinePlayerSourceRevision == sourceRevision
            ) return
            closeOnlinePlayer(restoreWebVideo = true, resumeWebsiteVideo = true)
        }
        if (!pendingOnlineHandoffs.add(handoffKey)) return

        onlinePipelineSessions.entries.toList().forEach { entry ->
            onlineVideoDetectionPipeline.cancel(entry.key)
            pendingOnlineHandoffs.remove(entry.value.handoffKey)
            if (pendingExternalPlayerSessionId != entry.key) {
                externalPauseTargets.remove(entry.key)?.let { restoreWebsiteElement(it, resume = false) }
            }
        }
        onlinePipelineSessions.clear()
        val generation = ++onlinePipelineGeneration
        val pageUrl = view.url.orEmpty()
        val pending = PendingOnlinePipelineSession(
            webView = view,
            elementId = elementId,
            rawSource = rawSource,
            sourceRevision = sourceRevision,
            isIframe = isIframe,
            pageUrl = pageUrl,
            payload = JSONObject(payload.toString()),
            handoffKey = handoffKey
        )
        onlinePipelineSessions[handoffKey] = pending
        onlineVideoDetectionPipeline.start(
            VideoDetectionPipeline.Session(
                id = handoffKey,
                generation = generation,
                rawSource = rawSource,
                elementId = elementId,
                pageUrl = pageUrl,
                sourceRevision = sourceRevision,
                isIframe = isIframe,
                mimeType = payload.optString("mimeType")
            )
        )
    }

    private fun handoffFullscreenVideoToRainPlayer(
        view: WebView,
        elementId: String,
        rawSource: String,
        source: String,
        mimeType: String,
        requestHeaders: Map<String, String>,
        elementSource: String,
        elementRevision: String,
        payload: JSONObject,
        handoffKey: String,
        startupTimeoutMs: Long,
        complete: (Boolean) -> Unit
    ): VideoDetectionPipeline.Cancellation {
        val cancelled = AtomicBoolean(false)
        val expectedSource = elementSource.ifBlank { rawSource }
        val pauseTarget = ExternalPauseTarget(view, elementId, expectedSource, elementRevision)
        fun shouldResumeWebsite(): Boolean =
            !isFinishing && !isDestroyed &&
                tabManager.activeTab?.webView === view &&
                isOnlinePipelineSessionCurrent(handoffKey)

        val cancellation = VideoDetectionPipeline.Cancellation {
            if (cancelled.compareAndSet(false, true)) {
                val cleanupFailure = AtomicReference<Throwable?>(null)
                val cleanup = {
                    val resumeWebsite = runCatching { shouldResumeWebsite() }.getOrElse {
                        cleanupFailure.compareAndSet(null, it)
                        false
                    }
                    if (onlinePlayerHandoffKey == handoffKey) {
                        runCatching {
                            closeOnlinePlayer(restoreWebVideo = false)
                        }.onFailure { cleanupFailure.compareAndSet(null, it) }
                    }
                    // Restore after the already-enqueued pause script, even if its callback is pending.
                    runCatching {
                        restoreWebsiteElement(pauseTarget, resume = resumeWebsite)
                    }.onFailure { cleanupFailure.compareAndSet(null, it) }
                    pendingOnlineHandoffs.remove(handoffKey)
                }
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    cleanup()
                } else {
                    val completed = CountDownLatch(1)
                    runOnUiThread {
                        try {
                            cleanup()
                        } finally {
                            completed.countDown()
                        }
                    }
                    var interrupted = false
                    while (true) {
                        try {
                            completed.await()
                            break
                        } catch (error: InterruptedException) {
                            interrupted = true
                        }
                    }
                    if (interrupted) Thread.currentThread().interrupt()
                }
                cleanupFailure.get()?.let {
                    throw IllegalStateException("Native player handoff cleanup failed.", it)
                }
            }
        }

        if (!isOnlinePipelineSessionCurrent(handoffKey)) {
            complete(false)
            return cancellation
        }
        val pauseScript = "window.__rainNativePlayerPause ? window.__rainNativePlayerPause(" +
            JSONObject.quote(elementId) + "," + JSONObject.quote(expectedSource) + "," +
            JSONObject.quote(elementRevision) + ") : false;"
        view.evaluateJavascript(pauseScript) { result ->
            if (cancelled.get()) {
                if (result == "true") {
                    restoreWebsiteElement(pauseTarget, resume = shouldResumeWebsite())
                }
                return@evaluateJavascript
            }
            if (result != "true") {
                pendingOnlineHandoffs.remove(handoffKey)
                complete(false)
                return@evaluateJavascript
            }
            if (isFinishing || isDestroyed || !isOnlinePipelineSessionCurrent(handoffKey)) {
                restoreWebsiteElement(
                    pauseTarget,
                    resume = shouldResumeWebsite()
                )
                pendingOnlineHandoffs.remove(handoffKey)
                complete(false)
                return@evaluateJavascript
            }
            if (fullscreenOwner === view) exitVideoFullscreen(notifyWebView = false)
            if (cancelled.get()) {
                restoreWebsiteElement(pauseTarget, resume = shouldResumeWebsite())
                return@evaluateJavascript
            }
            startOnlinePlayer(
                webView = view,
                elementId = elementId,
                source = source,
                mimeType = mimeType,
                payload = payload,
                requestHeaders = requestHeaders,
                elementSource = expectedSource,
                sourceRevision = elementRevision,
                startupTimeoutMs = startupTimeoutMs,
                handoffKey = handoffKey,
                onPlaybackResult = { started ->
                    if (!cancelled.get()) complete(started)
                }
            )
        }
        return cancellation
    }

    private fun startOfflineSaveForOnlineSource(
        webView: WebView,
        payload: JSONObject,
        source: String,
        knownFormat: VideoPlaybackFormat? = null,
        pageTitle: String? = null,
        resolvedMimeType: String? = null
    ) {
        val tab = tabManager.findByWebView(webView) ?: return
        val title = pageTitle ?: tab.title.ifBlank { "วิดีโอออนไลน์" }
        val format = knownFormat ?: VideoPlaybackSourceResolver.resolve(source)?.format ?: return
        showExistingVideoOrContinue(source) {
            if (format == VideoPlaybackFormat.HLS) {
                showHlsDownloadConfirmation(source, title)
            } else {
                val detected = DetectedMediaSource(
                    url = source,
                    title = title,
                    mimeType = resolvedMimeType
                        ?: payload.optString("mimeType").ifBlank {
                            if (source.substringBefore('?').endsWith(".webm", true)) "video/webm"
                            else "video/mp4"
                        },
                    videoIndex = payload.optInt("videoIndex", 0).coerceAtLeast(0),
                    width = payload.optJSONObject("rect")?.optInt("width", 0) ?: 0,
                    height = payload.optJSONObject("rect")?.optInt("height", 0) ?: 0,
                    qualityLabel = ""
                )
                showVideoDownloadConfirmation(detected, webView)
            }
        }
    }

    private fun startOnlinePlayer(
        webView: WebView,
        elementId: String,
        source: String,
        mimeType: String,
        payload: JSONObject,
        requestHeaders: Map<String, String>,
        elementSource: String,
        sourceRevision: String,
        startupTimeoutMs: Long,
        handoffKey: String,
        onPlaybackResult: (Boolean) -> Unit = {}
    ) {
        val rawSource = payload.optString("src").trim()
        if (onlinePlayerWebView === webView && onlinePlayerElementId == elementId &&
            onlinePlayerRawSource == rawSource &&
            onlinePlayerSourceRevision == sourceRevision &&
            onlinePlayerSource == source
        ) {
            onPlaybackResult(onlinePlayerPlaybackConfirmed)
            return
        }
        closeOnlinePlayer(restoreWebVideo = true)
        val tab = tabManager.findByWebView(webView) ?: run {
            onPlaybackResult(false)
            return
        }
        val resumeKey = onlineResumeKey(source)
        val resumePrefs = getSharedPreferences(ONLINE_PLAYER_PREFS, MODE_PRIVATE)
        val savedPosition = resumePrefs.getLong(resumeKey, 0L)
        val pagePosition = (payload.optDouble("currentTime", 0.0) * 1000.0).toLong().coerceAtLeast(0L)
        val resumePosition = if (savedPosition > 0L) savedPosition else pagePosition
        onlinePlayerPlaybackConfirmed = false
        val player = RainPlayerView(
            host = this,
            source = source,
            mimeType = mimeType,
            title = tab.title.ifBlank { "วิดีโอออนไลน์" },
            startPositionMs = resumePosition,
            onClose = {
                if (onlinePlayerHandoffKey == handoffKey) {
                    closeOnlinePlayer(restoreWebVideo = true)
                    cancelOnlinePipelineForWebView(webView)
                }
            },
            onPositionChanged = { position ->
                if (position > 0L) resumePrefs.edit().putLong(resumeKey, position).apply()
                else resumePrefs.edit().remove(resumeKey).apply()
            },
            onCompleted = { resumePrefs.edit().remove(resumeKey).apply() },
            onFullscreenChanged = { setOnlinePlayerFullscreen(it) },
            onPipRequested = { enterOnlinePlayerPip() },
            onPlaybackError = { _ ->
                if (onlinePlayerHandoffKey == handoffKey) {
                    onlinePlayerStartupTimeout?.let(onlinePlayerHandler::removeCallbacks)
                    onlinePlayerStartupTimeout = null
                    onlinePlayerPlaybackConfirmed = false
                    websiteFallbackHandoffKeys.add(handoffKey)
                    externalPauseTargets.remove(handoffKey)
                    closeOnlinePlayer(restoreWebVideo = true, resumeWebsiteVideo = true)
                    onPlaybackResult(false)
                    Toast.makeText(
                        this,
                        "RAIN Player เล่นแหล่งนี้ไม่ได้ จึงกลับไปใช้เครื่องเล่นเว็บไซต์",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onPlaybackStarted = {
                if (onlinePlayerHandoffKey == handoffKey &&
                    onlinePlayerWebView === webView &&
                    onlinePlayerElementId == elementId &&
                    onlinePlayerSourceRevision == sourceRevision
                ) {
                    onlinePlayerPlaybackConfirmed = true
                    onlinePlayerStartupTimeout?.let(onlinePlayerHandler::removeCallbacks)
                    onlinePlayerStartupTimeout = null
                    onPlaybackResult(true)
                }
            },
            requestHeaders = requestHeaders
        )
        onlinePlayerView = player
        onlinePlayerHandoffKey = handoffKey
        onlinePlayerWebView = webView
        onlinePlayerElementId = elementId
        onlinePlayerSource = source
        onlinePlayerRawSource = rawSource
        onlinePlayerElementSource = elementSource
        onlinePlayerSourceRevision = sourceRevision
        webViewContainer.addView(
            player,
            FrameLayout.LayoutParams(dp(320), dp(180), android.view.Gravity.TOP or android.view.Gravity.LEFT)
        )

        if (!onlinePlayerPlaybackConfirmed) {
            val startupTimeout = Runnable {
                if (onlinePlayerView === player && !onlinePlayerPlaybackConfirmed) {
                    onlinePlayerStartupTimeout = null
                    websiteFallbackHandoffKeys.add(handoffKey)
                    externalPauseTargets.remove(handoffKey)
                    closeOnlinePlayer(restoreWebVideo = true, resumeWebsiteVideo = true)
                    onPlaybackResult(false)
                }
            }
            onlinePlayerStartupTimeout = startupTimeout
            onlinePlayerHandler.postDelayed(startupTimeout, startupTimeoutMs)
        }
        webView.evaluateJavascript(
            "window.__rainNativePlayerHide && window.__rainNativePlayerHide(" +
                JSONObject.quote(elementId) + ");",
            null
        )
        setOnlinePlayerFullscreen(true)
    }

    private fun updateOnlinePlayerBounds(webView: WebView, payload: JSONObject) {
        val player = onlinePlayerView ?: return
        if (onlinePlayerFullscreen || onlinePlayerWebView !== webView) return
        val rect = payload.optJSONObject("rect") ?: return
        onlinePlayerLastGeometry = JSONObject().put("rect", JSONObject(rect.toString()))
        val scale = resources.displayMetrics.density * webView.scale
        val left = (rect.optDouble("left", 0.0) * scale).toInt()
        val top = (rect.optDouble("top", 0.0) * scale).toInt()
        val width = (rect.optDouble("width", 0.0) * scale).toInt()
        val height = (rect.optDouble("height", 0.0) * scale).toInt()
        if (width <= 0 || height <= 0 || top + height <= 0 || left + width <= 0 ||
            top >= webView.height || left >= webView.width
        ) {
            player.visibility = View.GONE
            return
        }
        player.visibility = View.VISIBLE
        val params = FrameLayout.LayoutParams(width.coerceAtLeast(dp(160)), height.coerceAtLeast(dp(90)))
        params.leftMargin = left.coerceAtLeast(0)
        params.topMargin = top.coerceAtLeast(0)
        player.layoutParams = params
    }

    private fun onlineResumeKey(source: String): String =
        MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun closeOnlinePlayer(
        restoreWebVideo: Boolean,
        resumeWebsiteVideo: Boolean = false
    ) {
        val webView = onlinePlayerWebView
        val elementId = onlinePlayerElementId
        val elementSource = onlinePlayerElementSource.orEmpty()
        val sourceRevision = onlinePlayerSourceRevision.orEmpty()
        val player = onlinePlayerView
        onlinePlayerView = null
        onlinePlayerHandoffKey = null
        onlinePlayerWebView = null
        onlinePlayerElementId = null
        onlinePlayerSource = null
        onlinePlayerRawSource = null
        onlinePlayerElementSource = null
        onlinePlayerSourceRevision = null
        onlinePlayerLastGeometry = null
        onlinePlayerStartupTimeout?.let(onlinePlayerHandler::removeCallbacks)
        onlinePlayerStartupTimeout = null
        onlinePlayerPlaybackConfirmed = false
        if (player != null) {
            (player.parent as? ViewGroup)?.removeView(player)
            player.release()
        }
        if (restoreWebVideo && webView != null && !elementId.isNullOrBlank()) {
            val resume = if (resumeWebsiteVideo) "true" else "false"
            runCatching {
                webView.evaluateJavascript(
                    "window.__rainNativePlayerRestore && window.__rainNativePlayerRestore(" +
                        JSONObject.quote(elementId) + ", $resume," +
                        JSONObject.quote(elementSource) + "," +
                        JSONObject.quote(sourceRevision) + ");",
                    null
                )
            }
        }
        if (onlinePlayerFullscreen) setOnlinePlayerFullscreen(false)
    }

    private fun setOnlinePlayerFullscreen(fullscreen: Boolean) {
        onlinePlayerFullscreen = fullscreen
        findViewById<View>(R.id.top_toolbar).visibility = if (fullscreen) View.GONE else View.VISIBLE
        findViewById<View>(R.id.status_text).visibility = if (fullscreen) View.GONE else View.VISIBLE
        progressBar.visibility = if (fullscreen) View.GONE else View.VISIBLE
        val player = onlinePlayerView
        if (player != null) {
            if (fullscreen) {
                player.layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                player.bringToFront()
            } else {
                onlinePlayerWebView?.let { view ->
                    onlinePlayerLastGeometry?.let { updateOnlinePlayerBounds(view, it) }
                }
            }
        }
        applyImmersiveFullscreen()
        if (!fullscreen && !onlinePlayerPip) updateBrowserControls()
    }

    private fun enterOnlinePlayerPip() {
        if (Build.VERSION.SDK_INT < 26 ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            Toast.makeText(this, "อุปกรณ์ไม่รองรับหน้าต่างลอย", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .setActions(onlinePlayerPipActions())
                    .build()
            )
        }.onFailure { Toast.makeText(this, "เปิดหน้าต่างลอยไม่ได้", Toast.LENGTH_SHORT).show() }
    }

    private fun onlinePlayerPipActions(): List<RemoteAction> {
        val playing = onlinePlayerView?.isPlaying() == true
        val action = if (playing) ACTION_PAUSE_ONLINE_PLAYER else ACTION_PLAY_ONLINE_PLAYER
        val icon = if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val intent = Intent(this, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            2202,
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

    private fun updateOnlinePlayerPipActions() {
        if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode) {
            setPictureInPictureParams(
                PictureInPictureParams.Builder().setActions(onlinePlayerPipActions()).build()
            )
        }
    }

    private fun promptHlsDownloadForPlayback(view: WebView) {
        val candidates = hlsPlaylistRegistries[view]?.snapshot()
            ?.filter { it.contains(".m3u8", ignoreCase = true) }
            ?.distinct()
            ?.takeLast(10)
            .orEmpty()
        if (candidates.isEmpty()) return
        val pageTitle = tabManager.findByWebView(view)?.title.orEmpty().ifBlank { "วิดีโอออนไลน์" }
        if (candidates.size == 1) {
            showAutoHlsDownloadPrompt(candidates.single(), pageTitle)
            return
        }
        val labels = candidates.mapIndexed { index, url ->
            val uri = Uri.parse(url)
            (index + 1).toString() + ". " + uri.host.orEmpty() + uri.path.orEmpty()
        }.toTypedArray()
        RainAlertDialogBuilder(this)
            .setTitle("เลือกแหล่งวิดีโอ HLS")
            .setItems(labels) { _, index ->
                showAutoHlsDownloadPrompt(candidates[index], pageTitle)
            }
            .setNegativeButton("ยกเลิก", null)
            .show()
    }

    private fun showAutoHlsDownloadPrompt(playlistUrl: String, pageTitle: String) {
        showExistingVideoOrContinue(playlistUrl) {
            val uri = Uri.parse(playlistUrl)
            RainAlertDialogBuilder(this)
                .setTitle("ต้องการเก็บวิดีโอนี้ไว้ดูออฟไลน์หรือไม่")
                .setMessage(
                    "แหล่งวิดีโอ: " + uri.host.orEmpty() + uri.path.orEmpty() +
                        "\nหากเลือกเก็บออฟไลน์ ระบบจะตรวจสอบ Playlist และขอการยืนยันก่อนเริ่มเก็บวิดีโอ"
                )
                .setPositiveButton("เก็บไว้ดูออฟไลน์") { _, _ -> showHlsDownloadConfirmation(playlistUrl, pageTitle) }
                .setNegativeButton("ไม่บันทึกตอนนี้", null)
                .show()
        }
    }

    override fun onHlsPlaylistCandidate(view: WebView, url: String) {
        hlsPlaylistRegistries[view]?.add(url)
    }

    override fun onMediaNetworkRequest(
        view: WebView,
        url: String,
        method: String,
        isMainFrame: Boolean,
        requestHeaders: Map<String, String>
    ) {
        networkObservationRegistries[view]?.observe(url, method, isMainFrame, requestHeaders)
    }

    override fun onPageStarted(view: WebView, url: String) {
        cancelOnlinePipelineForWebView(view)
        if (onlinePlayerWebView === view) closeOnlinePlayer(restoreWebVideo = false)
        hlsPlaylistRegistries[view]?.clear()
        downloadMediaCandidates[view]?.clear()
        networkObservationRegistries[view]?.clear()
        fullscreenVideoPayloads.remove(view)
        val pendingPrefix = "${System.identityHashCode(view)}:"
        pendingOnlineHandoffs.filter { it.startsWith(pendingPrefix) }
            .forEach { pendingOnlineHandoffs.remove(it) }
        websiteFallbackHandoffKeys.removeIf { it.startsWith(pendingPrefix) }
        runOnUiThread {
            val tab = tabManager.findByWebView(view) ?: return@runOnUiThread
            tab.isLoading = true
            tab.progress = 0
            // Do not replace the committed address while a navigation is only starting.
            // onPageFinished commits the URL after WebView completes the navigation.
            tab.isDesktopMode = isDesktopForUrl(url)
            saveTabSession()
            if (tab == tabManager.activeTab) updateBrowserControls()
        }
    }

    override fun onPageFinished(view: WebView, url: String) {
        runOnUiThread {
            val isSavedPage = SavedPageRepository.isSavedPageUrl(url)
            if (!isSavedPage) {
                view.evaluateJavascript(ONLINE_PLAYER_BRIDGE_SCRIPT, null)
                view.evaluateJavascript(OnlineVideoBridgeEnhancementScript.SCRIPT, null)
                applyVideoFitMode(view)
            }
            val tab = tabManager.findByWebView(view) ?: return@runOnUiThread
            tab.isLoading = false
            tab.progress = 100
            val requestedUrl = pendingAllowedNavigationUrls.remove(view)
            val guardDecision = NavigationGuardPolicy.evaluate(
                currentUrl = tab.url,
                destinationUrl = url,
                isMainFrame = true,
                hasGesture = false
            )
            val navigationWasAllowed = url == tab.url ||
                requestedUrl == url ||
                (requestedUrl != null && NavigationGuardPolicy.isSameSite(requestedUrl, url)) ||
                guardDecision == NavigationGuardPolicy.Decision.ALLOW_WEB
            val webViewStillDisplaysFinishedUrl = view.url == url
            if ((url.startsWith("http://") || url.startsWith("https://")) &&
                navigationWasAllowed && webViewStillDisplaysFinishedUrl
            ) {
                tab.url = url
                tab.isDesktopMode = isDesktopForUrl(url)
                if (!isSavedPage) historyRepository.record(url, tab.title)
            } else if (!url.startsWith("http://") && !url.startsWith("https://") &&
                webViewStillDisplaysFinishedUrl
            ) {
                tab.url = ""
            }
            saveTabSession()
            if (tab == tabManager.activeTab) updateBrowserControls()
        }
    }

    override fun onProgressChanged(view: WebView, progress: Int) {
        runOnUiThread {
            val tab = tabManager.findByWebView(view) ?: return@runOnUiThread
            tab.progress = progress
            tab.isLoading = progress < 100
            if (tab == tabManager.activeTab) updateBrowserControls()
        }
    }

    override fun onTitleChanged(view: WebView, title: String) {
        runOnUiThread {
            val tab = tabManager.findByWebView(view) ?: return@runOnUiThread
            if (title.isNotBlank()) tab.title = title
            saveTabSession()
            if (tab == tabManager.activeTab) updateBrowserControls()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_SEARCH_ENGINE, searchEngine.name)
        outState.putString(STATE_PENDING_CAMERA_URI, pendingCameraImageUri?.toString())
        outState.putString(STATE_PENDING_CAMERA_FILE, pendingCameraImageFile?.absolutePath)
        super.onSaveInstanceState(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        searchEngine = runCatching {
            SearchEngine.valueOf(savedInstanceState.getString(STATE_SEARCH_ENGINE).orEmpty())
        }.getOrDefault(SearchEngine.GOOGLE)
        updateSearchEngineButton()
    }

    override fun onPause() {
        saveTabSession()
        if (!isInPictureInPictureMode) {
            resumeOnlinePlayerOnReturn = onlinePlayerView?.shouldResumePlayback() == true
            onlinePlayerView?.pausePlayback()
        }
        tabManager.tabs.forEach { it.webView.onPause() }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveFullscreen()
        tabManager.tabs.forEach { it.webView.onResume() }
        if (!isInPictureInPictureMode && resumeOnlinePlayerOnReturn) {
            onlinePlayerView?.resumePlayback()
        }
        resumeOnlinePlayerOnReturn = false
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= 26 && onlinePlayerView?.isPlaying() == true) {
            enterOnlinePlayerPip()
        }
    }

    override fun onPictureInPictureModeChanged(
        inPip: Boolean,
        config: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(inPip, config)
        onlinePlayerPip = inPip
        if (inPip) {
            onlinePlayerWebView?.visibility = View.GONE
            findViewById<View>(R.id.top_toolbar).visibility = View.GONE
            findViewById<View>(R.id.status_text).visibility = View.GONE
            progressBar.visibility = View.GONE
            onlinePlayerView?.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            onlinePlayerView?.bringToFront()
        } else {
            onlinePlayerWebView?.visibility = View.VISIBLE
            if (!onlinePlayerFullscreen) {
                findViewById<View>(R.id.top_toolbar).visibility = View.VISIBLE
                findViewById<View>(R.id.status_text).visibility = View.VISIBLE
                updateBrowserControls()
                onlinePlayerWebView?.let { webView ->
                    onlinePlayerLastGeometry?.let { updateOnlinePlayerBounds(webView, it) }
                }
            }
        }
        onlinePlayerView?.setPictureInPicture(inPip)
        updateOnlinePlayerPipActions()
        applyImmersiveFullscreen()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveFullscreen()
    }

    private fun applyImmersiveFullscreen() {
        window.insetsController?.let { controller ->
            controller.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (fullscreenCustomView != null || onlinePlayerFullscreen) {
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            } else {
                controller.show(WindowInsets.Type.statusBars())
                controller.hide(WindowInsets.Type.navigationBars())
            }
        }
    }

    override fun onShowCustomView(
        view: WebView,
        customView: View,
        callback: WebChromeClient.CustomViewCallback
    ) {
        if (fullscreenCustomView != null || tabManager.activeTab?.webView !== view) {
            callback.onCustomViewHidden()
            return
        }

        applyVideoFitMode(view)
        fullscreenCustomView = customView
        fullscreenCustomViewCallback = callback
        fullscreenOwner = view
        previousRequestedOrientation = requestedOrientation
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR

        (customView.parent as? ViewGroup)?.removeView(customView)
        (window.decorView as? ViewGroup)?.addView(
            customView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        findViewById<View>(R.id.top_toolbar).visibility = View.GONE
        findViewById<View>(R.id.actions_toolbar).visibility = View.GONE
        progressBar.visibility = View.GONE
        statusText.visibility = View.GONE
        applyImmersiveFullscreen()
        view.evaluateJavascript(ONLINE_PLAYER_BRIDGE_SCRIPT, null)
        view.evaluateJavascript(OnlineVideoBridgeEnhancementScript.SCRIPT, null)
        val payload = fullscreenVideoPayloads[view] ?: JSONObject().apply {
            onlineFullscreenSequence += 1L
            put("type", "active")
            put("id", "rain-fullscreen-${System.identityHashCode(view)}-$onlineFullscreenSequence")
            put("src", "")
            put("sourceRevision", onlineFullscreenSequence.toString())
            put("isIframe", false)
        }
        fullscreenVideoPayloads[view] = payload
        validateAndStartOnlinePlayer(view, payload)
    }

    override fun onHideCustomView(view: WebView) {
        // Ignore delayed site callbacks after RAIN has already taken ownership.
        if (fullscreenOwner === view) {
            cancelOnlinePipelineForWebView(view)
            exitVideoFullscreen(notifyWebView = false)
        }
    }

    private fun exitVideoFullscreen(notifyWebView: Boolean) {
        val customView = fullscreenCustomView ?: return
        (customView.parent as? ViewGroup)?.removeView(customView)

        val callback = fullscreenCustomViewCallback
        fullscreenCustomView = null
        fullscreenCustomViewCallback = null
        fullscreenOwner = null
        requestedOrientation = previousRequestedOrientation

        if (notifyWebView) callback?.onCustomViewHidden()
        applyImmersiveFullscreen()
        if (::tabManager.isInitialized && ::topTabsButton.isInitialized) {
            updateBrowserControls()
        }
    }

    private fun handleSystemBack() {
        if (onlinePlayerFullscreen) {
            setOnlinePlayerFullscreen(false)
            return
        }
        if (onlinePlayerView != null) {
            closeOnlinePlayer(restoreWebVideo = true)
            return
        }
        if (fullscreenCustomView != null) {
            fullscreenOwner?.let(::cancelOnlinePipelineForWebView)
            exitVideoFullscreen(notifyWebView = true)
            return
        }
        val webView = tabManager.activeTab?.webView
        if (webView?.canGoBack() == true) {
            webView.goBack()
            updateBrowserControls()
        } else {
            finish()
        }
    }

    override fun onDestroy() {
        if (::onlineVideoDetectionPipeline.isInitialized) onlineVideoDetectionPipeline.cancelAll()
        onlinePipelineSessions.clear()
        closeOnlinePlayer(restoreWebVideo = false)
        pendingOnlineHandoffs.clear()
        playerValidationExecutor.shutdownNow()
        pipelineTimeoutExecutor.shutdownNow()
        externalPauseTargets.clear()
        fullscreenVideoPayloads.clear()
        networkObservationRegistries.values.forEach(MediaNetworkObservationRegistry::clear)
        networkObservationRegistries.clear()
        exitVideoFullscreen(notifyWebView = true)
        onBackInvokedDispatcher.unregisterOnBackInvokedCallback(systemBackCallback)
        tabManager.clear().forEach { destroyWebView(it.webView) }
        hlsPlaylistRegistries.values.forEach(HlsPlaylistRegistry::clear)
        hlsPlaylistRegistries.clear()
        hlsExecutor.shutdownNow()
        storageExecutor.shutdown()
        super.onDestroy()
    }

    private fun destroyWebView(webView: WebView) {
        if (::onlineVideoDetectionPipeline.isInitialized) cancelOnlinePipelineForWebView(webView)
        hlsPlaylistRegistries.remove(webView)?.clear()
        downloadMediaCandidates.remove(webView)?.clear()
        networkObservationRegistries.remove(webView)?.clear()
        fullscreenVideoPayloads.remove(webView)
        (webView.parent as? android.view.ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.webChromeClient = null
        webView.webViewClient = android.webkit.WebViewClient()
        webView.removeAllViews()
        webView.destroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val RETRYABLE_VIDEO_STATUSES = setOf(
            VideoStatus.FAILED,
            VideoStatus.FAILED_CORRUPTED,
            VideoStatus.CANCELED,
            VideoStatus.MISSING,
            VideoStatus.PAUSED_STORAGE,
            VideoStatus.PAUSED,
            VideoStatus.NEEDS_AUTHORIZATION,
            VideoStatus.SOURCE_EXPIRED,
            VideoStatus.REDIRECT_REJECTED
        )

        const val GOOGLE_HOME_URL = "https://www.google.com/"
        const val MAX_WEBVIEW_STATE_BYTES = 512 * 1024
        const val STATE_TABS = "rain_state_tabs"
        const val STATE_ACTIVE_INDEX = "rain_state_active_index"
        const val STATE_SEARCH_ENGINE = "rain_state_search_engine"
        const val STATE_PENDING_CAMERA_URI = "rain_state_pending_camera_uri"
        const val STATE_PENDING_CAMERA_FILE = "rain_state_pending_camera_file"
        const val STATE_TITLE = "rain_state_title"
        const val STATE_URL = "rain_state_url"
        const val STATE_DESKTOP = "rain_state_desktop"
        const val STATE_GROUP_ID = "rain_state_group_id"
        const val REQUEST_SITE_PERMISSION = 4101
        const val REQUEST_GEOLOCATION = 4102
        const val REQUEST_VOICE_SEARCH = 4103
        const val REQUEST_IMAGE_PICKER = 4104
        const val REQUEST_VIDEO_NOTIFICATION = 4105
        const val REQUEST_AUDIO_NOTIFICATION = 4106
        const val REQUEST_DASH_NOTIFICATION = 4107
        const val REQUEST_CAMERA_CAPTURE = 4106
        const val EXTRA_SHOW_VIDEO_DOWNLOADS = "rain_extra_show_video_downloads"
        const val HISTORY_DAY_MILLIS = 24L * 60 * 60 * 1000
        const val VISUAL_SEARCH_CACHE_DIRECTORY = "rain_visual_search"
        const val VISUAL_SEARCH_CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
        const val HOME_SHORTCUTS_PREFS = "rain_home_shortcuts"
        const val VIDEO_DISPLAY_PREFS = "rain_video_display_preferences"
        const val ACTION_PLAY_ONLINE_PLAYER = "com.rain.browser.player.ONLINE_PIP_PLAY"
        const val ACTION_PAUSE_ONLINE_PLAYER = "com.rain.browser.player.ONLINE_PIP_PAUSE"
        const val ONLINE_PLAYER_PREFS = "rain_online_player_resume"
        const val VIDEO_NOTIFICATION_PREFS = "rain_video_notification_preferences"
        const val VIDEO_NOTIFICATION_PERMISSION_ASKED = "permission_asked"
        const val VIDEO_DISPLAY_KEY = "video_fit_mode"
        const val HOME_SHORTCUTS_KEY = "items"
        const val MENU_DETECT_VIDEO = 5_201
        const val MENU_VIDEO_DOWNLOADS = 5_202
        const val VIDEO_DOWNLOAD_REFRESH_INTERVAL_MS = 1_500L

        val ONLINE_PLAYER_BRIDGE_SCRIPT = """
            (function () {
                if (window.__rainPlayerBridgeInstalled) return;
                window.__rainPlayerBridgeInstalled = true;
                var activeVideo = null;
                var sequence = 0;

                function videoId(video) {
                    if (!video.dataset.rainPlayerId) {
                        sequence += 1;
                        video.dataset.rainPlayerId = 'rain-video-' + sequence + '-' + Math.random().toString(36).slice(2, 8);
                    }
                    if (!video.dataset.rainPlayerRevision) video.dataset.rainPlayerRevision = '0';
                    return video.dataset.rainPlayerId;
                }


                function send(type, video) {
                    if (!video || !window.RainNativeBridge || !window.RainNativeBridge.postMessage) return;
                    var rect = video.getBoundingClientRect();
                    var source = video.currentSrc || video.src || '';
                    var sourceElement = video.querySelector('source[src]');
                    var mimeType = (sourceElement && sourceElement.getAttribute('type')) ||
                        video.getAttribute('type') || '';
                    window.RainNativeBridge.postMessage(JSON.stringify({
                        type: type,
                        id: videoId(video),
                        src: source,
                        mimeType: mimeType,
                        currentTime: Number(video.currentTime) || 0,
                        sourceRevision: String(Number(video.dataset.rainPlayerRevision) || 0),
                        isIframe: false,
                        videoIndex: Array.prototype.indexOf.call(document.querySelectorAll('video'), video),
                        rect: { left: rect.left, top: rect.top, width: rect.width, height: rect.height }
                    }));
                }

                // Track one prompt per actual source session. Ad-to-movie transitions often
                // reuse the same HTMLVideoElement, so element identity alone is insufficient.
                var notifiedSourceByVideo = new WeakMap();

                function notifyActiveSource(video, allowPausedActiveSource) {
                    if (!(video instanceof HTMLVideoElement)) return;
                    var isTrackedActiveVideo = activeVideo === video;
                    if (video.paused && !allowPausedActiveSource && !isTrackedActiveVideo) return;
                    var source = video.currentSrc || video.src || '';
                    if (!source) return;
                    if (notifiedSourceByVideo.get(video) === source) return;
                    notifiedSourceByVideo.set(video, source);
                    if (!video.paused) activeVideo = video;
                    send('play', video);
                }

                function resetSourceSession(event) {
                    var video = event.target;
                    if (video instanceof HTMLVideoElement) {
                        notifiedSourceByVideo.delete(video);
                        video.dataset.rainPlayerRevision = String(
                            (Number(video.dataset.rainPlayerRevision) || 0) + 1
                        );
                    }
                }

                document.addEventListener('play', function (event) {
                    notifyActiveSource(event.target);
                }, true);
                document.addEventListener('playing', function (event) {
                    notifyActiveSource(event.target);
                }, true);
                document.addEventListener('loadedmetadata', function (event) {
                    // A reused fullscreen video element can switch from an ad to the movie
                    // while paused behind the persistent prompt. Keep the latest URL observed.
                    notifyActiveSource(event.target, activeVideo === event.target);
                }, true);
                document.addEventListener('loadstart', resetSourceSession, true);
                document.addEventListener('emptied', resetSourceSession, true);
                document.addEventListener('ended', resetSourceSession, true);

                window.__rainNativePlayerPause = function (id, expectedSource) {
                    var video = Array.prototype.find.call(document.querySelectorAll('video'), function (item) {
                        return item.dataset.rainPlayerId === id;
                    });
                    if (!video) return false;
                    var currentSource = video.currentSrc || video.src || '';
                    if (expectedSource && currentSource !== expectedSource) return false;
                    video.pause();
                    return true;
                };

                window.__rainNativePlayerResume = function (id) {
                    var video = Array.prototype.find.call(document.querySelectorAll('video'), function (item) {
                        return item.dataset.rainPlayerId === id;
                    });
                    if (video) video.play().catch(function () {});
                };

                window.__rainNativePlayerHide = function (id) {
                    var video = Array.prototype.find.call(document.querySelectorAll('video'), function (item) {
                        return item.dataset.rainPlayerId === id;
                    });
                    if (!video) return;
                    video.pause();
                    if (video.dataset.rainPreviousVisibility === undefined) {
                        video.dataset.rainPreviousVisibility = video.style.visibility || '';
                        video.dataset.rainPreviousPointerEvents = video.style.pointerEvents || '';
                    }
                    video.style.visibility = 'hidden';
                    video.style.pointerEvents = 'none';
                };

                window.__rainNativePlayerRestore = function (id, resume) {
                    var video = Array.prototype.find.call(document.querySelectorAll('video'), function (item) {
                        return item.dataset.rainPlayerId === id;
                    });
                    if (!video) return;
                    video.style.visibility = video.dataset.rainPreviousVisibility || '';
                    video.style.pointerEvents = video.dataset.rainPreviousPointerEvents || '';
                    delete video.dataset.rainPreviousVisibility;
                    delete video.dataset.rainPreviousPointerEvents;
                    if (resume) video.play().catch(function () {});
                };

                function observeVideo(video) {
                    if (!(video instanceof HTMLVideoElement)) return;
                    if (!video.paused) notifyActiveSource(video);
                }

                function inspectAddedNode(node) {
                    if (!node || node.nodeType !== Node.ELEMENT_NODE) return;
                    if (node instanceof HTMLVideoElement) observeVideo(node);
                    if (node.querySelectorAll) {
                        node.querySelectorAll('video').forEach(observeVideo);
                    }
                }

                // Dynamic players often create or replace their <video> element only
                // after a user presses Play. Observe DOM/source changes without polling
                // the whole document or attempting to enter iframe documents.
                var videoMutationObserver = new MutationObserver(function (records) {
                    records.forEach(function (record) {
                        if (record.type === 'childList') {
                            record.addedNodes.forEach(inspectAddedNode);
                            return;
                        }
                        var target = record.target;
                        if (!(target instanceof HTMLVideoElement)) return;
                        notifiedSourceByVideo.delete(target);
                        notifyActiveSource(target, activeVideo === target);
                    });
                });
                videoMutationObserver.observe(document.documentElement || document, {
                    childList: true,
                    subtree: true,
                    attributes: true,
                    attributeFilter: ['src']
                });

                document.querySelectorAll('video').forEach(observeVideo);

                window.setInterval(function () {
                    if (activeVideo && activeVideo.isConnected) {
                        // Also catches currentSrc changes made without a src attribute mutation.
                        notifyActiveSource(activeVideo, true);
                        send('geometry', activeVideo);
                    } else {
                        activeVideo = null;
                    }
                }, 250);
            })();
        """.trimIndent()

        val VIDEO_SOURCE_SCAN_SCRIPT = """
            (function () {
                function isResolvedHttpUrl(value) {
                    if (typeof value !== 'string' || !value.trim()) return false;
                    var candidate = value.trim();
                    if (/^(blob:|data:|mediastream:)/i.test(candidate)) return false;
                    try {
                        var parsed = new URL(candidate, document.baseURI);
                        return (parsed.protocol === 'http:' || parsed.protocol === 'https:') &&
                            !!parsed.hostname && !parsed.username && !parsed.password;
                    } catch (error) {
                        return false;
                    }
                }

                return JSON.stringify(Array.from(document.querySelectorAll('video,audio')).flatMap(function (media, mediaIndex) {
                    if (media.srcObject) return [];
                    var mediaTag = media.tagName.toLowerCase();
                    if (mediaTag === 'video') {
                        var rect = media.getBoundingClientRect();
                        var style = window.getComputedStyle(media);
                        var visible = !!(rect.width && rect.height) &&
                            style.display !== 'none' && style.visibility !== 'hidden';
                        if (!visible) return [];
                    }

                    var sources = [];
                    function addSource(url, type, width, height, quality) {
                        if (!isResolvedHttpUrl(url)) return;
                        sources.push({
                            src: url.trim(),
                            type: type || '',
                            width: width || '',
                            height: height || '',
                            quality: quality || ''
                        });
                    }

                    var width = mediaTag === 'video'
                        ? String(media.videoWidth || media.getAttribute('width') || '')
                        : '';
                    var height = mediaTag === 'video'
                        ? String(media.videoHeight || media.getAttribute('height') || '')
                        : '';
                    addSource(media.currentSrc, media.getAttribute('type'), width, height,
                        media.getAttribute('data-quality') || '');
                    addSource(media.src, media.getAttribute('type'), width, height,
                        media.getAttribute('data-quality') || '');
                    media.querySelectorAll('source[src]').forEach(function (source) {
                        addSource(
                            source.src,
                            source.getAttribute('type'),
                            source.getAttribute('data-width') || source.getAttribute('width') || '',
                            source.getAttribute('data-height') || source.getAttribute('height') || '',
                            source.getAttribute('label') || source.getAttribute('data-quality') || ''
                        );
                    });

                    return sources.map(function (source) {
                        return {
                            src: source.src,
                            type: source.type,
                            title: document.title || '',
                            videoIndex: mediaIndex,
                            mediaTag: mediaTag,
                            elementId: media.id || (mediaTag + "-" + mediaIndex),
                            sourceRevision: media.currentSrc || media.src || sources.map(function (item) { return item.src; }).join("|"),
                            width: source.width,
                            height: source.height,
                            quality: source.quality
                        };
                    });
                }));
            })();
        """

        const val WELCOME_PAGE = """
            <!doctype html>
            <html lang="en">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
                <meta name="theme-color" content="#070b1c">
                <title>RAIN Search</title>
                <style>
                    * { box-sizing: border-box; }
                    html, body { width: 100%; min-height: 100%; margin: 0; }
                    body {
                        min-height: 100vh;
                        overflow-x: hidden;
                        color: #eef8ff;
                        font-family: Roboto, "Arial", sans-serif;
                        background:
                            radial-gradient(ellipse at 50% 38%, rgba(17, 63, 103, .42), transparent 58%),
                            radial-gradient(ellipse at 12% 12%, rgba(0, 226, 255, .09), transparent 34%),
                            radial-gradient(ellipse at 90% 85%, rgba(255, 0, 170, .10), transparent 38%),
                            #070b1c;
                    }
                    .scene { min-height: 100vh; padding: 12vh 18px 24px; position: relative; isolation: isolate; }
                    .scene:before {
                        content: ""; position: fixed; inset: 0; z-index: -1; pointer-events: none;
                        opacity: .22;
                        background-image: linear-gradient(rgba(40, 211, 255, .07) 1px, transparent 1px),
                            linear-gradient(90deg, rgba(40, 211, 255, .07) 1px, transparent 1px);
                        background-size: 34px 34px;
                        mask-image: linear-gradient(to bottom, black, transparent 85%);
                    }
                    main { width: min(100%, 820px); margin: 0 auto; }
                    .search-frame {
                        position: relative; padding: 2px; border-radius: 19px;
                        background: linear-gradient(110deg, #00eaff, #466bff 48%, #ff38c7);
                        box-shadow: 0 0 9px rgba(0, 234, 255, .75), 0 0 24px rgba(0, 234, 255, .28),
                            0 0 38px rgba(255, 56, 199, .20);
                    }
                    .search {
                        display: flex; align-items: center; gap: 9px; min-height: 62px; width: 100%;
                        padding: 7px 9px 7px 18px; border-radius: 17px;
                        background: linear-gradient(110deg, rgba(8, 17, 39, .99), rgba(15, 18, 47, .99));
                    }
                    .search-icon { flex: 0 0 auto; color: #39eaff; font-size: 26px; line-height: 1; }
                    .search input {
                        flex: 1; min-width: 0; height: 44px; border: 0; outline: 0;
                        background: transparent; color: #f4fbff; font-size: 17px;
                    }
                    .search input::placeholder { color: #8b9cb8; opacity: 1; }
                    .tool {
                        display: grid; place-items: center; flex: 0 0 38px; width: 38px; height: 42px;
                        border: 0; border-radius: 12px; background: transparent; color: #45eaff;
                        text-decoration: none; font-size: 21px; cursor: pointer;
                    }
                    .tool:focus-visible, .search-submit:focus-visible, .search input:focus-visible {
                        outline: 2px solid #ff55cf; outline-offset: 2px;
                    }
                    .tool:hover { background: rgba(0, 234, 255, .12); }
                    .search-submit {
                        display: grid; place-items: center; flex: 0 0 44px; width: 44px; height: 44px;
                        border: 1px solid rgba(0, 234, 255, .8); border-radius: 13px;
                        background: linear-gradient(135deg, #0aa9d4, #6848c9); color: white;
                        font-size: 22px; cursor: pointer; box-shadow: 0 0 12px rgba(0, 234, 255, .25);
                    }
                    .reserved { min-height: 48vh; }
                    @media (max-width: 480px) {
                        .scene { padding: 15vh 13px 20px; }
                        .search { min-height: 56px; gap: 4px; padding: 6px 7px 6px 12px; }
                        .search input { font-size: 15px; }
                        .tool { flex-basis: 34px; width: 34px; font-size: 19px; }
                        .search-submit { flex-basis: 40px; width: 40px; height: 40px; }
                    }
                    @media (orientation: landscape) and (max-height: 520px) {
                        .scene { padding-top: 8vh; }
                        .reserved { min-height: 35vh; }
                    }
                </style>
            </head>
            <body>
                <div class="scene">
                    <main>
                        <div class="search-frame">
                            <form class="search" action="rain://search" method="get" role="search">
                                <span class="search-icon" aria-hidden="true">⌕</span>
                                <input name="q" type="search" autocomplete="off" enterkeyhint="search"
                                    placeholder="Search or enter website" aria-label="Search or enter website">
                                <a class="tool" href="rain://voice" aria-label="Voice search" title="Voice search">🎙</a>
                                <a class="tool" href="rain://visual-search" aria-label="Search by image" title="Search by image">▧</a>
                                <button class="search-submit" type="submit" aria-label="Search" title="Search">⌕</button>
                            </form>
                        </div>
                    </main>
                    <div class="reserved" aria-hidden="true"></div>
                </div>
            </body>
            </html>
        """"
    }
}
