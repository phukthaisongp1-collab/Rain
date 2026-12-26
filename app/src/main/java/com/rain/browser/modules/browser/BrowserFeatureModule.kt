package com.rain.browser.modules.browser

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import com.rain.browser.R
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRequirements
import com.rain.browser.core.module.ModuleRuntimeContext
import com.rain.browser.core.module.ModuleUiContext
import com.rain.browser.engine.browserhost.BrowserHost
import com.rain.browser.engine.browserhost.BrowserHostNavigationResult
import com.rain.browser.engine.browserhost.BrowserNavigationPhase
import com.rain.browser.engine.browserhost.BrowserNavigationSnapshot
import com.rain.browser.engine.browserhost.BrowserNetworkPolicy
import com.rain.browser.engine.browserhost.BrowserSiteCapability
import com.rain.browser.engine.browserhost.BrowserSitePermissionController
import com.rain.browser.engine.browserhost.BrowserSitePermissionDecision
import com.rain.browser.engine.renderer.singto.B5Viewport
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlin.math.roundToInt
import javax.inject.Inject
import kotlin.reflect.KClass

/**
 * RAIN-owned Browser feature module. Core only registers and hosts this feature entry point.
 * The Browser Host and its renderer resources are owned by this module lifecycle.
 */
class BrowserFeatureModule @Inject constructor(
    @ApplicationContext private val appContext: Context,
) : FeatureModule {
    @Volatile
    private var browserHost: BrowserHost? = null
    @Volatile
    private var lifecycleJob: Job? = null

    override val id: String = MODULE_ID
    override val nameResId: Int = R.string.browser_module_name
    override val iconResId: Int = R.drawable.core_module_test_icon
    override val entryPoints: List<ModuleEntryPoint> = listOf(
        ModuleEntryPoint(
            id = ENTRY_POINT_ID,
            labelResId = R.string.browser_open,
            route = "browser/home",
        ),
    )
    override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val requirements = ModuleRequirements(
        services = setOf("browser-host", "module-settings", "module-data"),
    )

    override fun onStart(context: ModuleRuntimeContext) {
        check(browserHost == null) { "Browser module is already running" }
        lifecycleJob = context.capabilities.ownerJob
        browserHost = hostFactoryForTests?.invoke(appContext) ?: BrowserHost(appContext)
    }

    override fun onStop() {
        browserHost?.close()
        browserHost = null
        lifecycleJob = null
    }

    @Composable
    override fun Content(entryPoint: ModuleEntryPoint, context: ModuleUiContext) {
        if (entryPoint.id != ENTRY_POINT_ID) {
            Text(text = stringResource(R.string.browser_unknown_entry))
            return
        }
        val host = browserHost
        if (host == null) {
            Text(text = stringResource(R.string.browser_host_unavailable))
            return
        }
        val activeLifecycleJob = lifecycleJob
        if (activeLifecycleJob == null || !activeLifecycleJob.isActive) {
            Text(text = stringResource(R.string.browser_host_unavailable))
            return
        }
        BrowserScreen(host = host, moduleContext = context, lifecycleJob = activeLifecycleJob)
    }

    companion object {
        const val MODULE_ID = "browser"
        const val ENTRY_POINT_ID = "browser-home"
        private const val MAX_PERSISTED_ITEMS = 100

        /**
         * Internal host seam for hermetic Android acceptance tests.
         * Production uses the real BrowserHost unless a same-process test explicitly installs a factory.
         */
        @Volatile
        internal var hostFactoryForTests: ((Context) -> BrowserHost)? = null

        @Volatile
        internal var clearPersistedDataForNextTest: Boolean = false

        @Volatile
        internal var navigationDiagnosticForTests: ((String) -> Unit)? = null
    }
}

@Module
@InstallIn(SingletonComponent::class)
object BrowserFeatureBindings {
    @Provides
    @IntoSet
    fun provideBrowserFeatureModule(
        @ApplicationContext context: Context,
    ): FeatureModule = BrowserFeatureModule(context)
}

@Composable
private fun BrowserScreen(
    host: BrowserHost,
    moduleContext: ModuleUiContext,
    lifecycleJob: Job,
) {
    val scope = rememberCoroutineScope()
    val pendingPermissionRequests by host.pendingSitePermissionRequests.collectAsState()
    val invalidBookmarkMessage = stringResource(R.string.browser_invalid_bookmark)
    val maxTabsMessage = stringResource(R.string.browser_max_tabs)
    val tabs = remember { mutableStateListOf<String>() }
    val privateTabIds = remember { mutableStateListOf<String>() }
    val history = remember { mutableStateListOf<String>() }
    val bookmarks = remember { mutableStateListOf<String>() }
    val sitePermissionPreferences = remember { mutableStateListOf<BrowserSitePermissionPreference>() }
    var activeTabId by remember { mutableStateOf<String?>(null) }
    var hostRevision by remember { mutableIntStateOf(0) }
    // B8_SINGLE_TEST: temporary CI selector marker; removed after targeted verification.
    var address by remember { mutableStateOf("") }
    var pageText by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf<BrowserDialog?>(null) }
    var searchProvider by remember { mutableStateOf("google") }
    var historyQuery by remember { mutableStateOf("") }
    var editingBookmark by remember { mutableStateOf<String?>(null) }
    var bookmarkEditValue by remember { mutableStateOf("") }

    DisposableEffect(scope, lifecycleJob) {
        val scopeJob = scope.coroutineContext[Job]
        val lifecycleCompletion = lifecycleJob.invokeOnCompletion {
            scopeJob?.cancel(CancellationException("Browser module lifecycle ended"))
        }
        onDispose { lifecycleCompletion.dispose() }
    }

    fun persistSession() {
        val regularTabs = tabs.filterNot { it in privateTabIds }
        val records = regularTabs.mapNotNull { id ->
            host.navigationState(id)?.let(::encodeSessionRecord)
        }
        val activeRegularIndex = activeTabId?.let(regularTabs::indexOf) ?: -1
        scope.launch {
            moduleContext.dataStore.put(SESSION_KEY, encodeItems(records))
            moduleContext.dataStore.put(SESSION_ACTIVE_KEY, activeRegularIndex.toString())
        }
    }

    suspend fun persistCurrentTabNavigation(tabId: String) {
        if (tabId !in privateTabIds) {
            persistNavigation(moduleContext, history, host.navigationState(tabId)?.currentUrl)
        }
    }

    fun updateSitePermission(
        origin: String,
        capability: BrowserSiteCapability,
        decision: BrowserSitePermissionDecision,
    ) {
        runCatching { host.setSitePermissionDecision(origin, capability, decision) }
            .onSuccess {
                sitePermissionPreferences.removeAll {
                    it.origin == origin && it.capability == capability
                }
                if (decision != BrowserSitePermissionDecision.ASK) {
                    sitePermissionPreferences += BrowserSitePermissionPreference(
                        origin, capability, decision
                    )
                }
                scope.launch {
                    moduleContext.dataStore.put(
                        SITE_PERMISSIONS_KEY,
                        encodeItems(sitePermissionPreferences.map(::encodeSitePermissionPreference)),
                    )
                }
            }
            .onFailure { status = it.message ?: "Unable to update site permission" }
    }

    fun createTab(initialUrl: String? = null, privateMode: Boolean = false) {
        if (tabs.size >= MAX_SESSION_TABS) {
            status = maxTabsMessage
            return
        }
        val tabId = UUID.randomUUID().toString()
        runCatching { host.createTab(tabId) }
            .onSuccess {
                tabs += tabId
                if (privateMode) privateTabIds += tabId
                activeTabId = tabId
                address = initialUrl.orEmpty()
                pageText = ""
                currentUrl = null
                persistSession()
                if (!initialUrl.isNullOrBlank()) {
                    scope.launch {
                        navigateInTab(host, tabId, initialUrl, searchProvider) { result, text, error ->
                            if (activeTabId == tabId) {
                                currentUrl = result
                                pageText = text
                                status = error
                                address = result ?: initialUrl
                                loading = false
                            }
                        }
                        persistCurrentTabNavigation(tabId)
                        persistSession()
                    }
                }
            }
            .onFailure { status = it.message ?: "Unable to create tab" }
    }

    fun navigateCurrentTab() {
        val tabId = activeTabId ?: return
        if (address.isBlank() || loading) return
        loading = true
        status = ""
        val navigationJob = scope.launch {
            try {
                navigateInTab(host, tabId, address, searchProvider) { result, text, error ->
                    val callbackSnapshot = host.navigationState(tabId)
                    Log.d(
                        "B8",
                        "callback host=${System.identityHashCode(host)} tab=$tabId " +
                            "phase=${callbackSnapshot?.phase} url=${callbackSnapshot?.currentUrl}",
                    )
                    BrowserFeatureModule.navigationDiagnosticForTests?.invoke(
                        "uiResultCallback=invoked,activeTabMatches=" + (activeTabId == tabId) +
                            ",resultUrl=" + result + ",error=" + error
                    )
                    if (activeTabId == tabId) {
                        hostRevision++
                        currentUrl = result
                        pageText = text
                        status = error
                        address = result ?: address
                        loading = false
                        BrowserFeatureModule.navigationDiagnosticForTests?.invoke(
                            "uiStateApplied=currentUrl=" + currentUrl + ",status=" + status
                        )
                    }
                }
                persistCurrentTabNavigation(tabId)
                persistSession()
            } finally {
                if (lifecycleJob.isActive && activeTabId == tabId) {
                    loading = false
                }
            }
        }
        navigationJob.invokeOnCompletion { cause ->
            BrowserFeatureModule.navigationDiagnosticForTests?.invoke(
                "navigationJobCompleted=" + (cause?.javaClass?.name ?: "success")
            )
        }
        if (navigationJob.isCancelled && lifecycleJob.isActive && activeTabId == tabId) {
            loading = false
            status = "Unable to start browser navigation"
        }
    }

    DisposableEffect(host) {
        onDispose {
            tabs.toList().forEach { tabId ->
                runCatching { host.closeTab(tabId) }
            }
        }
    }

    LaunchedEffect(moduleContext.moduleId, lifecycleJob) {
        val effectJob = currentCoroutineContext()[Job]
        val lifecycleCompletion = lifecycleJob.invokeOnCompletion {
            effectJob?.cancel(CancellationException("Browser module lifecycle ended"))
        }
        try {
            if (BrowserFeatureModule.clearPersistedDataForNextTest) {
                BrowserFeatureModule.clearPersistedDataForNextTest = false
                listOf(
                    SESSION_KEY, LEGACY_SESSION_KEY, SESSION_ACTIVE_KEY, HISTORY_KEY,
                    BOOKMARKS_KEY, SITE_PERMISSIONS_KEY,
                ).forEach { moduleContext.dataStore.remove(it) }
                moduleContext.settingsStore.remove(SEARCH_PROVIDER_KEY)
            }
            lifecycleJob.ensureActive()
            searchProvider = moduleContext.settingsStore.getString(SEARCH_PROVIDER_KEY)
            ?.takeIf { it == "google" || it == "duckduckgo" } ?: "google"
        decodeItems(moduleContext.dataStore.get(BOOKMARKS_KEY)).forEach { bookmarks.add(it) }
        decodeItems(moduleContext.dataStore.get(HISTORY_KEY)).forEach { history.add(it) }
        decodeItems(moduleContext.dataStore.get(SITE_PERMISSIONS_KEY))
            .mapNotNull(::decodeSitePermissionPreference)
            .forEach { preference ->
                runCatching {
                    host.setSitePermissionDecision(
                        preference.origin, preference.capability, preference.decision
                    )
                }.onSuccess { sitePermissionPreferences += preference }
            }
        val savedSession = moduleContext.dataStore.get(SESSION_KEY)
            ?: moduleContext.dataStore.get(LEGACY_SESSION_KEY)
        val restored = decodeItems(savedSession)
            .mapNotNull(::decodeSessionRecord)
            .take(MAX_SESSION_TABS)
        val restoredActiveIndex = moduleContext.dataStore.get(SESSION_ACTIVE_KEY)?.toIntOrNull() ?: -1
        if (restored.isEmpty()) {
            createTab()
        } else {
            restored.forEachIndexed { index, session ->
                val tabId = UUID.randomUUID().toString()
                runCatching { host.createTab(tabId) }.onSuccess {
                    tabs += tabId
                    if (index == restoredActiveIndex ||
                        (restoredActiveIndex !in restored.indices && index == restored.lastIndex)
                    ) activeTabId = tabId
                    if (session.history.isNotEmpty()) {
                        runCatching {
                            host.restoreTabHistory(tabId, session.history, session.historyIndex)
                        }.onSuccess { snapshot ->
                            if (activeTabId == tabId) {
                                currentUrl = snapshot.currentUrl
                                address = snapshot.currentUrl.orEmpty()
                            }
                            if (activeTabId == tabId) loading = true
                            scope.launch {
                                val result = host.reload(tabId)
                                applyNavigationResult(
                                    result, tabId, activeTabId,
                                    { currentUrl = it }, { pageText = it }, { status = it },
                                )
                                if (activeTabId == tabId) {
                                    loading = false
                                    currentUrl?.let { address = it }
                                }
                                persistCurrentTabNavigation(tabId)
                                persistSession()
                            }
                        }.onFailure {
                            host.closeTab(tabId)
                            tabs.remove(tabId)
                            if (activeTabId == tabId) {
                                activeTabId = tabs.lastOrNull()
                                val snapshot = activeTabId?.let(host::navigationState)
                                currentUrl = snapshot?.currentUrl
                                address = currentUrl.orEmpty()
                            }
                            status = "Unable to restore saved tab"
                            if (tabs.isEmpty()) createTab()
                            persistSession()
                        }
                    }
                }.onFailure {
                    status = "Unable to create restored tab"
                }
            }
        }
        } finally {
            lifecycleCompletion.dispose()
        }
    }

    val activeSnapshot = hostRevision.let { activeTabId?.let(host::navigationState) }
    SideEffect {
        val renderedSnapshot = activeSnapshot
        Log.d(
            "B8",
            "render host=${System.identityHashCode(host)} tab=$activeTabId " +
                "phase=${renderedSnapshot?.phase} url=${renderedSnapshot?.currentUrl}",
        )
    }
    val pendingPermission = pendingPermissionRequests.firstOrNull { it.tabId == activeTabId }
    LaunchedEffect(pendingPermission) {
        if (pendingPermission != null) dialog = null
    }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.browser_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (activeTabId?.let { it in privateTabIds } == true) {
                    Text(
                        stringResource(R.string.browser_private_mode),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.testTag("browser-private-indicator"),
                    )
                }
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.fillMaxWidth().testTag("browser-address"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateCurrentTab() }),
                label = { Text(stringResource(R.string.browser_address_search)) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { navigateCurrentTab() },
                    enabled = activeTabId != null && !loading && address.isNotBlank(),
                    modifier = Modifier.testTag("browser-go"),
                ) { Text(stringResource(R.string.browser_go)) }
                Button(
                    onClick = {
                        val tabId = activeTabId ?: return@Button
                        if (loading) {
                            host.stop(tabId)
                            loading = false
                        } else {
                            loading = true
                            scope.launch {
                                val result = host.reload(tabId)
                                applyNavigationResult(result, tabId, activeTabId, { currentUrl = it }, { pageText = it }, { status = it })
                                if (activeTabId == tabId) {
                                    loading = false
                                    currentUrl?.let { address = it }
                                }
                                persistSession()
                            }
                        }
                    },
                    enabled = activeTabId != null,
                    modifier = Modifier.testTag("browser-reload"),
                ) { Text(if (loading) stringResource(R.string.browser_stop) else stringResource(R.string.browser_reload)) }
                Button(
                    onClick = {
                        val tabId = activeTabId ?: return@Button
                        loading = true
                        scope.launch {
                            val result = host.goBack(tabId)
                            applyNavigationResult(result, tabId, activeTabId, { currentUrl = it }, { pageText = it }, { status = it })
                            if (activeTabId == tabId) {
                                loading = false
                                currentUrl?.let { address = it }
                            }
                            persistCurrentTabNavigation(tabId)
                            persistSession()
                        }
                    },
                    enabled = activeSnapshot?.canGoBack == true,
                    modifier = Modifier.testTag("browser-back"),
                ) { Text(stringResource(R.string.browser_back)) }
                Button(
                    onClick = {
                        val tabId = activeTabId ?: return@Button
                        loading = true
                        scope.launch {
                            val result = host.goForward(tabId)
                            applyNavigationResult(result, tabId, activeTabId, { currentUrl = it }, { pageText = it }, { status = it })
                            if (activeTabId == tabId) {
                                loading = false
                                currentUrl?.let { address = it }
                            }
                            persistCurrentTabNavigation(tabId)
                            persistSession()
                        }
                    },
                    enabled = activeSnapshot?.canGoForward == true,
                    modifier = Modifier.testTag("browser-forward"),
                ) { Text(stringResource(R.string.browser_forward)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { createTab() }, modifier = Modifier.testTag("browser-new-tab"), enabled = tabs.size < MAX_SESSION_TABS) {
                    Text(stringResource(R.string.browser_new_tab))
                }
                Button(
                    onClick = { createTab(privateMode = true) },
                    modifier = Modifier.testTag("browser-new-private-tab"),
                    enabled = tabs.size < MAX_SESSION_TABS,
                ) {
                    Text(stringResource(R.string.browser_new_private_tab))
                }
                Button(
                    onClick = {
                        val tabId = activeTabId ?: return@Button
                        host.closeTab(tabId)
                        tabs.remove(tabId)
                        privateTabIds.remove(tabId)
                        loading = false
                        if (tabs.isEmpty()) {
                            activeTabId = null
                            currentUrl = null
                            address = ""
                            pageText = ""
                            createTab()
                        } else {
                            activeTabId = tabs.last()
                            val snapshot = host.navigationState(activeTabId!!)
                            currentUrl = snapshot?.currentUrl
                            address = currentUrl.orEmpty()
                            loading = snapshot?.phase == BrowserNavigationPhase.LOADING
                        }
                        persistSession()
                    },
                    enabled = activeTabId != null,
                    modifier = Modifier.testTag("browser-close-tab"),
                ) { Text(stringResource(R.string.browser_close_tab)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        val url = currentUrl ?: return@Button
                        if (url !in bookmarks) {
                            bookmarks.add(0, url)
                            while (bookmarks.size > MAX_BOOKMARKS) bookmarks.removeAt(bookmarks.lastIndex)
                            scope.launch { moduleContext.dataStore.put(BOOKMARKS_KEY, encodeItems(bookmarks)) }
                        }
                    },
                    enabled = activeSnapshot?.phase == BrowserNavigationPhase.COMMITTED &&
                        activeTabId?.let { it !in privateTabIds } == true,
                    modifier = Modifier.testTag("browser-bookmark"),
                ) { Text(stringResource(R.string.browser_bookmark)) }
                Button(onClick = { dialog = BrowserDialog.MENU }, modifier = Modifier.testTag("browser-menu")) {
                    Text(stringResource(R.string.browser_menu))
                }
                Button(onClick = { dialog = BrowserDialog.DOWNLOAD }, modifier = Modifier.testTag("browser-download")) {
                    Text(stringResource(R.string.browser_download))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { index, tabId ->
                    Row(
                        modifier = Modifier.testTag("browser-tab"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                if (index > 0) {
                                    tabs.removeAt(index)
                                    tabs.add(index - 1, tabId)
                                    persistSession()
                                }
                            },
                            enabled = index > 0,
                            modifier = Modifier.testTag("browser-tab-move-left-$index"),
                        ) { Text("←") }
                        Text(
                            text = stringResource(R.string.browser_tab_label, index + 1),
                            modifier = Modifier
                                .clickable {
                                    activeTabId = tabId
                                    val snapshot = host.navigationState(tabId)
                                    currentUrl = snapshot?.currentUrl
                                    address = snapshot?.currentUrl.orEmpty()
                                    loading = snapshot?.phase == BrowserNavigationPhase.LOADING
                                    status = ""
                                    persistSession()
                                }
                                .semantics {
                                    role = Role.Tab
                                    selected = tabId == activeTabId
                                }
                                .padding(8.dp)
                                .testTag("browser-tab-$index"),
                            color = if (tabId == activeTabId) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(
                            onClick = {
                                if (index < tabs.lastIndex) {
                                    tabs.removeAt(index)
                                    tabs.add(index + 1, tabId)
                                    persistSession()
                                }
                            },
                            enabled = index < tabs.lastIndex,
                            modifier = Modifier.testTag("browser-tab-move-right-$index"),
                        ) { Text("→") }
                    }
                }
            }
            if (loading) Text(
                stringResource(R.string.browser_loading),
                modifier = Modifier.testTag("browser-loading"),
            )
            if (status.isNotBlank()) {
                Text(
                    status,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("browser-status"),
                )
            }
            val committedUrl = activeSnapshot
                ?.takeIf { it.phase == BrowserNavigationPhase.COMMITTED }
                ?.currentUrl
            val committedHost = committedUrl?.let { Uri.parse(it).host.orEmpty() }
            Text(
                text = when {
                    committedUrl == null -> stringResource(R.string.browser_origin_none)
                    Uri.parse(committedUrl).scheme.equals("https", true) ->
                        stringResource(R.string.browser_origin_secure, committedHost.orEmpty())
                    else -> stringResource(R.string.browser_origin_insecure, committedHost.orEmpty())
                },
                color = if (committedUrl != null && Uri.parse(committedUrl).scheme.equals("https", true)) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier.testTag("browser-origin-indicator"),
            )
            Text(
                text = currentUrl ?: stringResource(R.string.browser_homepage),
                style = MaterialTheme.typography.titleMedium,
            )
            val selectedTab = activeTabId
            if (selectedTab == null || activeSnapshot?.currentUrl == null) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.browser_homepage_brand),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.browser_homepage_hint),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { navigateCurrentTab() }),
                        label = { Text(stringResource(R.string.browser_home_search)) },
                        modifier = Modifier.fillMaxWidth().testTag("browser-home-search"),
                    )
                    Button(
                        onClick = { navigateCurrentTab() },
                        enabled = address.isNotBlank() && !loading && activeTabId != null,
                        modifier = Modifier.testTag("browser-home-search-submit"),
                    ) {
                        Text(stringResource(R.string.browser_go))
                    }
                }
            } else {
                BrowserPageSurface(
                    host = host,
                    tabId = selectedTab,
                    snapshot = activeSnapshot,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }

    when (dialog) {
        BrowserDialog.MENU -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.browser_menu)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { dialog = null; createTab() },
                        modifier = Modifier.testTag("browser-menu-new-tab"),
                    ) { Text(stringResource(R.string.browser_new_tab)) }
                    TextButton(
                        onClick = { dialog = null; createTab(privateMode = true) },
                        modifier = Modifier.testTag("browser-menu-new-private-tab"),
                    ) { Text(stringResource(R.string.browser_new_private_tab)) }
                    TextButton(
                        onClick = { historyQuery = ""; dialog = BrowserDialog.HISTORY },
                        modifier = Modifier.testTag("browser-menu-history"),
                    ) { Text(stringResource(R.string.browser_history)) }
                    TextButton(onClick = { dialog = BrowserDialog.BOOKMARKS }, modifier = Modifier.testTag("browser-menu-bookmarks")) { Text(stringResource(R.string.browser_bookmarks)) }
                    TextButton(onClick = { dialog = BrowserDialog.SETTINGS }, modifier = Modifier.testTag("browser-menu-settings")) { Text(stringResource(R.string.browser_settings)) }
                    TextButton(
                        onClick = { dialog = BrowserDialog.DOWNLOAD },
                        modifier = Modifier.testTag("browser-menu-download"),
                    ) { Text(stringResource(R.string.browser_download)) }
                    TextButton(onClick = { dialog = BrowserDialog.PERMISSIONS }, modifier = Modifier.testTag("browser-menu-permissions")) { Text(stringResource(R.string.browser_site_permissions)) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dialog = null },
                    modifier = Modifier.testTag("browser-close"),
                ) { Text(stringResource(R.string.browser_close)) }
            },
        )
        BrowserDialog.HISTORY -> ItemDialog(
            title = stringResource(R.string.browser_history),
            values = history.filter { it.contains(historyQuery, ignoreCase = true) },
            searchLabel = stringResource(R.string.browser_history_search),
            searchValue = historyQuery,
            onSearchChange = { historyQuery = it },
            onSelect = { url -> address = url; dialog = null; activeTabId?.let { id ->
                loading = true
                scope.launch {
                    navigateInTab(host, id, url, searchProvider) { result, text, error ->
                        if (activeTabId == id) {
                            currentUrl = result; pageText = text; status = error; address = result ?: url
                            loading = false
                        }
                    }
                    persistCurrentTabNavigation(id)
                    persistSession()
                }
            } },
            onRemove = { url ->
                history.remove(url)
                scope.launch { moduleContext.dataStore.put(HISTORY_KEY, encodeItems(history)) }
            },
            onClear = {
                history.clear()
                scope.launch { moduleContext.dataStore.put(HISTORY_KEY, "") }
                dialog = null
            },
            onClose = { dialog = null },
        )
        BrowserDialog.BOOKMARKS -> ItemDialog(
            title = stringResource(R.string.browser_bookmarks),
            values = bookmarks,
            onSelect = { url -> address = url; dialog = null; activeTabId?.let { id ->
                loading = true
                scope.launch {
                    navigateInTab(host, id, url, searchProvider) { result, text, error ->
                        if (activeTabId == id) {
                            currentUrl = result; pageText = text; status = error; address = result ?: url
                            loading = false
                        }
                    }
                    persistCurrentTabNavigation(id)
                    persistSession()
                }
            } },
            onRemove = { url ->
                bookmarks.remove(url)
                scope.launch { moduleContext.dataStore.put(BOOKMARKS_KEY, encodeItems(bookmarks)) }
            },
            onEdit = { url ->
                editingBookmark = url
                bookmarkEditValue = url
            },
            onClose = { dialog = null },
        )
        BrowserDialog.SETTINGS -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.browser_settings)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.browser_search_provider))
                    TextButton(
                        onClick = {
                            searchProvider = "google"
                            scope.launch { moduleContext.settingsStore.putString(SEARCH_PROVIDER_KEY, searchProvider) }
                        },
                        modifier = Modifier.testTag("browser-settings-google"),
                    ) { Text(stringResource(R.string.browser_google_default) + if (searchProvider == "google") " ✓" else "") }
                    TextButton(
                        onClick = {
                            searchProvider = "duckduckgo"
                            scope.launch { moduleContext.settingsStore.putString(SEARCH_PROVIDER_KEY, searchProvider) }
                        },
                        modifier = Modifier.testTag("browser-settings-duckduckgo"),
                    ) { Text("DuckDuckGo" + if (searchProvider == "duckduckgo") " ✓" else "") }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dialog = null },
                    modifier = Modifier.testTag("browser-close"),
                ) { Text(stringResource(R.string.browser_close)) }
            },
        )
        BrowserDialog.PERMISSIONS -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.browser_site_permissions)) },
            text = {
                val permissionOrigin = activeSnapshot
                    ?.takeIf { it.phase == BrowserNavigationPhase.COMMITTED }
                    ?.currentUrl
                    ?.let {
                        runCatching { BrowserSitePermissionController.normalizeOrigin(it) }.getOrNull()
                    }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.browser_permissions_site,
                            permissionOrigin ?: stringResource(R.string.browser_permission_no_site),
                        ),
                        modifier = Modifier.testTag("browser-permissions-origin"),
                    )
                    Text(
                        stringResource(R.string.browser_permission_preference_only),
                        modifier = Modifier.testTag("browser-permissions-blocked"),
                    )
                    listOf(
                        BrowserSiteCapability.LOCATION to R.string.browser_permission_location,
                        BrowserSiteCapability.CAMERA to R.string.browser_permission_camera,
                        BrowserSiteCapability.MICROPHONE to R.string.browser_permission_microphone,
                        BrowserSiteCapability.NOTIFICATIONS to R.string.browser_permission_notifications,
                    ).forEachIndexed { index, (capability, labelRes) ->
                        val decision = sitePermissionPreferences.firstOrNull {
                            it.origin == permissionOrigin && it.capability == capability
                        }?.decision ?: BrowserSitePermissionDecision.ASK
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(labelRes) + " — " + stringResource(
                                    when (decision) {
                                        BrowserSitePermissionDecision.ASK -> R.string.browser_permission_decision_ask
                                        BrowserSitePermissionDecision.ALLOW -> R.string.browser_permission_decision_allow
                                        BrowserSitePermissionDecision.BLOCK -> R.string.browser_permission_decision_block
                                    },
                                ),
                                modifier = Modifier.testTag("browser-permission-capability-$index"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        permissionOrigin?.let {
                                            updateSitePermission(it, capability, BrowserSitePermissionDecision.ALLOW)
                                        }
                                    },
                                    enabled = permissionOrigin != null,
                                    modifier = Modifier.testTag("browser-permission-allow-$index"),
                                ) { Text(stringResource(R.string.browser_permission_allow)) }
                                TextButton(
                                    onClick = {
                                        permissionOrigin?.let {
                                            updateSitePermission(it, capability, BrowserSitePermissionDecision.BLOCK)
                                        }
                                    },
                                    enabled = permissionOrigin != null,
                                    modifier = Modifier.testTag("browser-permission-block-$index"),
                                ) { Text(stringResource(R.string.browser_permission_block)) }
                                TextButton(
                                    onClick = {
                                        permissionOrigin?.let {
                                            updateSitePermission(it, capability, BrowserSitePermissionDecision.ASK)
                                        }
                                    },
                                    enabled = permissionOrigin != null,
                                    modifier = Modifier.testTag("browser-permission-reset-$index"),
                                ) { Text(stringResource(R.string.browser_permission_reset)) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dialog = null },
                    modifier = Modifier.testTag("browser-close"),
                ) { Text(stringResource(R.string.browser_close)) }
            },
        )
        BrowserDialog.DOWNLOAD -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.browser_download)) },
            text = {
                Text(
                    stringResource(R.string.browser_download_unavailable),
                    modifier = Modifier.testTag("browser-download-unavailable"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { dialog = null },
                    modifier = Modifier.testTag("browser-close"),
                ) { Text(stringResource(R.string.browser_close)) }
            },
        )
        null -> Unit
    }

    if (pendingPermission != null) {
        val capabilityLabel = stringResource(
            when (pendingPermission.capability) {
                BrowserSiteCapability.LOCATION -> R.string.browser_permission_location
                BrowserSiteCapability.CAMERA -> R.string.browser_permission_camera
                BrowserSiteCapability.MICROPHONE -> R.string.browser_permission_microphone
                BrowserSiteCapability.NOTIFICATIONS -> R.string.browser_permission_notifications
            },
        )
        AlertDialog(
            onDismissRequest = {
                host.decideSitePermission(
                    pendingPermission.requestId,
                    BrowserSitePermissionDecision.BLOCK,
                )?.let {
                    updateSitePermission(
                        it.origin, it.capability, BrowserSitePermissionDecision.BLOCK
                    )
                }
            },
            title = { Text(stringResource(R.string.browser_permission_prompt_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.browser_permission_prompt,
                        capabilityLabel,
                        pendingPermission.origin,
                    ),
                    modifier = Modifier.testTag("browser-permission-prompt"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        host.decideSitePermission(
                            pendingPermission.requestId,
                            BrowserSitePermissionDecision.ALLOW,
                        )?.let {
                            updateSitePermission(
                                it.origin, it.capability, BrowserSitePermissionDecision.ALLOW
                            )
                        }
                    },
                    modifier = Modifier.testTag("browser-permission-prompt-allow"),
                ) { Text(stringResource(R.string.browser_permission_allow)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        host.decideSitePermission(
                            pendingPermission.requestId,
                            BrowserSitePermissionDecision.BLOCK,
                        )?.let {
                            updateSitePermission(
                                it.origin, it.capability, BrowserSitePermissionDecision.BLOCK
                            )
                        }
                    },
                    modifier = Modifier.testTag("browser-permission-prompt-block"),
                ) { Text(stringResource(R.string.browser_permission_block)) }
            },
        )
    }

    val bookmarkBeingEdited = editingBookmark
    if (bookmarkBeingEdited != null) {
        AlertDialog(
            onDismissRequest = { editingBookmark = null },
            title = { Text(stringResource(R.string.browser_edit_bookmark)) },
            text = {
                OutlinedTextField(
                    value = bookmarkEditValue,
                    onValueChange = { bookmarkEditValue = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.browser_address_search)) },
                    modifier = Modifier.testTag("browser-bookmark-edit-address"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val value = bookmarkEditValue.trim()
                        if (BrowserNetworkPolicy.parseAndValidateUrl(value).isSuccess) {
                            val index = bookmarks.indexOf(bookmarkBeingEdited)
                            if (index >= 0 && value !in bookmarks) bookmarks[index] = value
                            scope.launch {
                                moduleContext.dataStore.put(BOOKMARKS_KEY, encodeItems(bookmarks))
                            }
                            editingBookmark = null
                        } else {
                            status = invalidBookmarkMessage
                        }
                    },
                    modifier = Modifier.testTag("browser-bookmark-edit-save"),
                ) { Text(stringResource(R.string.browser_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingBookmark = null }) {
                    Text(stringResource(R.string.browser_cancel))
                }
            },
        )
    }
}


@Composable
private fun BrowserPageSurface(
    host: BrowserHost,
    tabId: String,
    snapshot: BrowserNavigationSnapshot?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var bitmap by remember(tabId) { mutableStateOf<Bitmap?>(null) }
    var renderError by remember(tabId) { mutableStateOf("") }

    BoxWithConstraints(modifier = modifier.testTag("browser-page-content")) {
        val widthPx = (maxWidth.value * density.density).roundToInt().coerceIn(1, B5Viewport.MAX_DIMENSION)
        val heightPx = (maxHeight.value * density.density).roundToInt().coerceIn(1, B5Viewport.MAX_DIMENSION)
        LaunchedEffect(tabId, snapshot?.documentGeneration, snapshot?.phase, widthPx, heightPx) {
            if (snapshot?.phase != BrowserNavigationPhase.COMMITTED) {
                bitmap = null
                return@LaunchedEffect
            }
            runCatching {
                val frame = host.renderDocument(
                    tabId,
                    B5Viewport(width = widthPx, height = heightPx, deviceScaleFactor = density.density),
                )
                val source = frame.copyPixels()
                val colors = IntArray(widthPx * heightPx)
                var offset = 0
                for (index in colors.indices) {
                    val red = source[offset].toInt() and 0xff
                    val green = source[offset + 1].toInt() and 0xff
                    val blue = source[offset + 2].toInt() and 0xff
                    val alpha = source[offset + 3].toInt() and 0xff
                    val straightRed = if (alpha == 0) 0 else (red * 255 + alpha / 2) / alpha
                    val straightGreen = if (alpha == 0) 0 else (green * 255 + alpha / 2) / alpha
                    val straightBlue = if (alpha == 0) 0 else (blue * 255 + alpha / 2) / alpha
                    colors[index] = (alpha shl 24) or
                        (straightRed.coerceIn(0, 255) shl 16) or
                        (straightGreen.coerceIn(0, 255) shl 8) or
                        straightBlue.coerceIn(0, 255)
                    offset += 4
                }
                Bitmap.createBitmap(colors, widthPx, heightPx, Bitmap.Config.ARGB_8888)
            }.onSuccess {
                bitmap = it
                renderError = ""
            }.onFailure {
                bitmap = null
                renderError = it.message ?: "Page rendering failed"
            }
        }
        DisposableEffect(bitmap) {
            val owned = bitmap
            onDispose { owned?.recycle() }
        }
        val current = bitmap
        if (current != null && !current.isRecycled) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = stringResource(R.string.browser_page_content_description),
                modifier = Modifier.fillMaxSize(),
            )
        } else if (renderError.isNotBlank()) {
            Text(text = renderError, modifier = Modifier.align(Alignment.Center).testTag("browser-render-error"))
        } else {
            Text(
                text = stringResource(R.string.browser_homepage_hint),
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}


private data class BrowserSitePermissionPreference(
    val origin: String,
    val capability: BrowserSiteCapability,
    val decision: BrowserSitePermissionDecision,
)

private fun encodeSitePermissionPreference(
    preference: BrowserSitePermissionPreference,
): String = "${preference.origin}|${preference.capability.name}|${preference.decision.name}"

private fun decodeSitePermissionPreference(value: String): BrowserSitePermissionPreference? {
    val parts = value.split('|', limit = 3)
    if (parts.size != 3) return null
    return runCatching {
        BrowserSitePermissionPreference(
            origin = BrowserSitePermissionController.normalizeOrigin(parts[0]),
            capability = BrowserSiteCapability.valueOf(parts[1]),
            decision = BrowserSitePermissionDecision.valueOf(parts[2]),
        ).takeIf { it.decision != BrowserSitePermissionDecision.ASK }
    }.getOrNull()
}

private data class PersistedTabSession(
    val history: List<String>,
    val historyIndex: Int,
)

private fun encodeSessionRecord(snapshot: BrowserNavigationSnapshot): String {
    val urls = snapshot.history.joinToString(",") { url ->
        Base64.encodeToString(url.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
    }
    return "${snapshot.historyIndex}|$urls"
}

private fun decodeSessionRecord(value: String): PersistedTabSession? {
    val separator = value.indexOf('|')
    if (separator < 0) {
        val legacyUrl = value.trim()
        val uri = Uri.parse(legacyUrl)
        return if ((uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank()
        ) PersistedTabSession(listOf(legacyUrl), 0) else PersistedTabSession(emptyList(), -1)
    }
    val historyIndex = value.substring(0, separator).toIntOrNull() ?: return null
    val encodedUrls = value.substring(separator + 1)
    val urls = if (encodedUrls.isBlank()) emptyList() else encodedUrls.split(',').mapNotNull { encoded ->
        runCatching {
            String(Base64.decode(encoded, Base64.NO_WRAP), StandardCharsets.UTF_8)
        }.getOrNull()
    }
    if (urls.isEmpty()) return if (historyIndex == -1) PersistedTabSession(emptyList(), -1) else null
    if (historyIndex !in urls.indices || urls.size > MAX_PERSISTED_ITEMS) return null
    return PersistedTabSession(urls, historyIndex)
}

private enum class BrowserDialog { MENU, HISTORY, BOOKMARKS, SETTINGS, PERMISSIONS, DOWNLOAD }

@Composable
private fun ItemDialog(
    title: String,
    values: List<String>,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
    searchLabel: String? = null,
    searchValue: String = "",
    onSearchChange: (String) -> Unit = {},
    onRemove: ((String) -> Unit)? = null,
    onEdit: ((String) -> Unit)? = null,
    onClear: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                title,
                modifier = Modifier.testTag(
                    if (searchLabel != null) "browser-history-title" else "browser-bookmarks-title",
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (searchLabel != null) {
                    OutlinedTextField(
                        value = searchValue,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        label = { Text(searchLabel) },
                        modifier = Modifier.fillMaxWidth().testTag("browser-history-search"),
                    )
                }
                if (values.isEmpty()) {
                    Text(
                        text = stringResource(
                            if (searchLabel != null) R.string.browser_no_history else R.string.browser_no_bookmarks,
                        ),
                        modifier = Modifier.testTag(
                            if (searchLabel != null) "browser-no-history" else "browser-no-bookmarks",
                        ),
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        itemsIndexed(values.take(MAX_DIALOG_ITEMS)) { index, value ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TextButton(
                                    onClick = { onSelect(value) },
                                    modifier = Modifier.weight(1f).testTag("browser-item-open-$index"),
                                ) { Text(value, maxLines = 2) }
                                if (onEdit != null) {
                                    TextButton(
                                        onClick = { onEdit(value) },
                                        modifier = Modifier.testTag("browser-item-edit-$index"),
                                    ) { Text(stringResource(R.string.browser_edit)) }
                                }
                                if (onRemove != null) {
                                    TextButton(
                                        onClick = { onRemove(value) },
                                        modifier = Modifier.testTag("browser-item-remove-$index"),
                                    ) { Text(stringResource(R.string.browser_remove)) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (onClear != null) {
                    TextButton(onClick = onClear, modifier = Modifier.testTag("browser-history-clear")) {
                        Text(stringResource(R.string.browser_clear_history))
                    }
                }
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("browser-close"),
                ) { Text(stringResource(R.string.browser_close)) }
            }
        },
    )
}

private suspend fun navigateInTab(
    host: BrowserHost,
    tabId: String,
    input: String,
    searchProvider: String,
    onResult: (String?, String, String) -> Unit,
) {
    val target = try {
        normalizeAddress(input, searchProvider)
    } catch (error: IllegalArgumentException) {
        onResult(null, "", error.message ?: "Invalid address")
        return
    }

    try {
        when (val result = host.navigate(tabId, target).also { navigationResult ->
            BrowserFeatureModule.navigationDiagnosticForTests?.invoke(
                "hostResult=" + navigationResult::class.simpleName
            )
        }) {
            is BrowserHostNavigationResult.Loaded -> onResult(
                result.snapshot.currentUrl,
                result.document.body?.textContent.orEmpty(),
                "",
            )
            is BrowserHostNavigationResult.Failed -> onResult(
                result.snapshot.currentUrl,
                "",
                result.failure.name,
            )
            is BrowserHostNavigationResult.Stale -> onResult(
                null, "", "Navigation was superseded"
            )
        }
    } catch (cancelled: CancellationException) {
        BrowserFeatureModule.navigationDiagnosticForTests?.invoke(
            "hostNavigationCancelled=" + cancelled::class.qualifiedName + ":" + cancelled.message
        )
        throw cancelled
    } catch (error: Exception) {
        onResult(null, "", error.message ?: "Navigation failed")
    }
}

private suspend fun applyNavigationResult(
    result: BrowserHostNavigationResult?,
    tabId: String,
    activeTabId: String?,
    setUrl: (String?) -> Unit,
    setText: (String) -> Unit,
    setStatus: (String) -> Unit,
) {
    if (tabId != activeTabId) return
    when (result) {
        is BrowserHostNavigationResult.Loaded -> {
            setUrl(result.snapshot.currentUrl)
            setText(result.document.body?.textContent.orEmpty())
            setStatus("")
        }
        is BrowserHostNavigationResult.Failed -> {
            setUrl(result.snapshot.currentUrl)
            setText("")
            setStatus(result.failure.name)
        }
        is BrowserHostNavigationResult.Stale -> setStatus("Navigation was superseded")
        null -> Unit
    }
}

private fun normalizeAddress(input: String, searchProvider: String): String =
    BrowserAddressResolver.resolve(
        input,
        if (searchProvider == "duckduckgo") BrowserSearchProvider.DUCKDUCKGO
        else BrowserSearchProvider.GOOGLE,
    )


private suspend fun persistNavigation(
    moduleContext: ModuleUiContext,
    history: MutableList<String>,
    url: String?,
) {
    if (url.isNullOrBlank()) return
    history.remove(url)
    history.add(0, url)
    while (history.size > MAX_PERSISTED_ITEMS) history.removeAt(history.lastIndex)
    moduleContext.dataStore.put(HISTORY_KEY, encodeItems(history))
}

private fun encodeItems(values: List<String>): String =
    values.take(MAX_PERSISTED_ITEMS).joinToString("\n") { value ->
        Base64.encodeToString((if (value.isEmpty()) " " else value).toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
    }

private fun decodeItems(value: String?): List<String> =
    value.orEmpty().lineSequence().filter(String::isNotBlank).take(MAX_PERSISTED_ITEMS).mapNotNull {
        runCatching {
            String(Base64.decode(it, Base64.NO_WRAP), StandardCharsets.UTF_8).let { decoded ->
                if (decoded == " ") "" else decoded
            }
        }.getOrNull()
    }.toList()

private const val SESSION_KEY = "browser.session.v2"
private const val LEGACY_SESSION_KEY = "browser.session.v1"
private const val SESSION_ACTIVE_KEY = "browser.session.active.v1"
private const val HISTORY_KEY = "browser.history.v1"
private const val BOOKMARKS_KEY = "browser.bookmarks.v1"
private const val SITE_PERMISSIONS_KEY = "browser.site-permissions.v1"
private const val SEARCH_PROVIDER_KEY = "browser.search-provider"
private const val MAX_PERSISTED_ITEMS = 100
private const val MAX_SESSION_TABS = 10
private const val MAX_BOOKMARKS = 100
private const val MAX_DIALOG_ITEMS = 100
