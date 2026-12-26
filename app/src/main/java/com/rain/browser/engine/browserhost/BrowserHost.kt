package com.rain.browser.engine.browserhost

import android.content.Context
import com.rain.browser.engine.renderer.singto.B5LayoutEngine
import com.rain.browser.engine.renderer.singto.B5LayoutResult
import com.rain.browser.engine.renderer.singto.B5PageRenderer
import com.rain.browser.engine.renderer.singto.B5Viewport
import com.rain.browser.engine.renderer.singto.RasterFrame
import com.rain.browser.engine.webplatform.DomDocument
import com.rain.browser.engine.webplatform.ResourceKind as WebResourceKind
import com.rain.browser.engine.webplatform.ResourceRequest
import com.rain.browser.engine.webplatform.ResourceRequestValidator
import com.rain.browser.engine.webplatform.ResourceResponse
import com.rain.browser.engine.webplatform.ResourceResponseValidator
import com.rain.browser.engine.webplatform.ResourceValidationError
import com.rain.browser.engine.webplatform.WebPlatformSession
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

sealed class BrowserHostNavigationResult {
    data class Loaded(
        val snapshot: BrowserNavigationSnapshot,
        val response: BrowserNetworkResponse,
        val document: DomDocument
    ) : BrowserHostNavigationResult()

    data class Failed(
        val snapshot: BrowserNavigationSnapshot,
        val failure: BrowserNetworkFailure
    ) : BrowserHostNavigationResult()

    data class Stale(
        val tabId: String,
        val documentGeneration: Long
    ) : BrowserHostNavigationResult()
}

/**
 * B7 Browser Host composition point. Network authority remains in the Host; the B4 Web Platform
 * receives bounded response text and never receives a socket, request headers, or credentials.
 * JavaScript and active resource execution remain disabled.
 */
class BrowserHost internal constructor(
    private val networkClient: BrowserNetworkClient = BrowserNetworkClient(),
    private val navigationController: BrowserNavigationController = BrowserNavigationController(),
    private val sitePermissionController: BrowserSitePermissionController = BrowserSitePermissionController(),
    private val rendererClient: BrowserRendererBridge? = null
) : AutoCloseable {
    constructor(context: Context) : this(
        rendererClient = BrowserRendererBridge(context.applicationContext)
    )

    private data class PlatformSessionEntry(
        val documentGeneration: Long,
        val session: WebPlatformSession
    )

    private val pageRenderer = B5PageRenderer()
    private val lock = Any()
    private val platformSessions = mutableMapOf<String, PlatformSessionEntry>()
    private val externalStylesheets = mutableMapOf<String, MutableList<String>>()
    private val stoppedResourceGenerations = mutableSetOf<Pair<String, Long>>()
    private val usedTabIds = mutableSetOf<String>()
    private var closed = false

    fun createTab(tabId: String): BrowserNavigationSnapshot = synchronized(lock) {
        check(!closed) { "Browser Host is closed" }
        require(tabId !in usedTabIds) { "Tab ids must be unique for the Browser Host lifetime" }
        val snapshot = navigationController.createTab(tabId)
        networkClient.activateTab(tabId)
        usedTabIds += tabId
        snapshot
    }

    fun restoreTabHistory(
        tabId: String,
        history: List<String>,
        historyIndex: Int
    ): BrowserNavigationSnapshot {
        checkOpen()
        return navigationController.restoreHistory(tabId, history, historyIndex)
    }

    suspend fun navigate(tabId: String, url: String): BrowserHostNavigationResult {
        checkOpen()
        val previous = navigationController.get(tabId)
        val command = navigationController.beginNavigation(tabId, url)
        sitePermissionController.cancelPendingForTab(tabId)
        clearOldResourceStops(tabId, command.documentGeneration)
        if (previous != null && previous.documentGeneration > 0L) {
            networkClient.cancelDocument(tabId, previous.documentGeneration)
        }
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    suspend fun goBack(tabId: String): BrowserHostNavigationResult? {
        checkOpen()
        val command = navigationController.beginBack(tabId) ?: return null
        sitePermissionController.cancelPendingForTab(tabId)
        clearOldResourceStops(tabId, command.documentGeneration)
        cancelPreviousDocument(command)
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    suspend fun goForward(tabId: String): BrowserHostNavigationResult? {
        checkOpen()
        val command = navigationController.beginForward(tabId) ?: return null
        sitePermissionController.cancelPendingForTab(tabId)
        clearOldResourceStops(tabId, command.documentGeneration)
        cancelPreviousDocument(command)
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    suspend fun reload(tabId: String): BrowserHostNavigationResult? {
        checkOpen()
        val command = navigationController.beginReload(tabId) ?: return null
        sitePermissionController.cancelPendingForTab(tabId)
        clearOldResourceStops(tabId, command.documentGeneration)
        cancelPreviousDocument(command)
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    fun stop(tabId: String): Boolean {
        checkOpen()
        val current = navigationController.get(tabId) ?: return false
        sitePermissionController.cancelPendingForTab(tabId)
        val cancelledGeneration = navigationController.stop(tabId)
        if (cancelledGeneration != null) {
            networkClient.cancelDocument(tabId, cancelledGeneration)
            closePlatformSession(tabId)
            return true
        }
        // A committed document may still be loading permitted subresources.
        if (current.phase != BrowserNavigationPhase.COMMITTED) return false
        synchronized(lock) {
            stoppedResourceGenerations += tabId to current.documentGeneration
        }
        networkClient.cancelDocument(tabId, current.documentGeneration)
        return true
    }

    suspend fun loadSubresource(
        tabId: String,
        requestId: String,
        url: String,
        kind: BrowserResourceKind,
        expectedGeneration: Long? = null
    ): BrowserNetworkResponse {
        checkOpen()
        val snapshot = navigationController.get(tabId)
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        if (snapshot.phase != BrowserNavigationPhase.COMMITTED || snapshot.currentUrl == null) {
            throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        }
        if (expectedGeneration != null && snapshot.documentGeneration != expectedGeneration) {
            throw BrowserNetworkException(BrowserNetworkFailure.CANCELLED)
        }
        if (isResourceGenerationStopped(tabId, snapshot.documentGeneration)) {
            throw BrowserNetworkException(BrowserNetworkFailure.CANCELLED)
        }
        if (kind == BrowserResourceKind.DOCUMENT ||
            kind == BrowserResourceKind.SCRIPT ||
            kind == BrowserResourceKind.OTHER
        ) {
            throw BrowserNetworkException(BrowserNetworkFailure.UNSUPPORTED_RESOURCE)
        }

        val (contractKind, accept) = when (kind) {
            BrowserResourceKind.STYLESHEET -> WebResourceKind.STYLESHEET to "text/css"
            BrowserResourceKind.IMAGE ->
                WebResourceKind.IMAGE to "image/avif,image/webp,image/png,image/svg+xml,image/*;q=0.8"
            BrowserResourceKind.FONT ->
                WebResourceKind.FONT to "font/woff2,font/woff,font/ttf,application/font-woff;q=0.9"
            BrowserResourceKind.MEDIA -> WebResourceKind.MEDIA to "audio/*,video/*;q=0.8"
            else -> throw BrowserNetworkException(BrowserNetworkFailure.UNSUPPORTED_RESOURCE)
        }
        val contractRequest = ResourceRequest(
            requestId = requestId,
            documentGeneration = snapshot.documentGeneration,
            destination = url,
            kind = contractKind,
            accept = accept
        )
        val requestError = ResourceRequestValidator.validate(
            contractRequest,
            snapshot.documentGeneration
        )
        if (requestError != null) {
            val failure = when (requestError) {
                ResourceValidationError.INVALID_URL,
                ResourceValidationError.UNSAFE_SCHEME,
                ResourceValidationError.URL_TOO_LONG,
                ResourceValidationError.CREDENTIALS_FORBIDDEN ->
                    BrowserNetworkFailure.INVALID_URL
                else -> BrowserNetworkFailure.INVALID_PROVENANCE
            }
            throw BrowserNetworkException(failure)
        }

        val response = networkClient.fetch(
            BrowserNetworkRequest(
                provenance = BrowserRequestProvenance(
                    tabId = tabId,
                    documentGeneration = snapshot.documentGeneration,
                    requestId = requestId,
                    resourceKind = kind
                ),
                url = url,
                documentUrl = snapshot.currentUrl
            )
        )
        val contractResponse = ResourceResponse(
            requestId = requestId,
            documentGeneration = snapshot.documentGeneration,
            statusCode = response.statusCode,
            mimeType = normalizeMimeType(response.mimeType),
            contentLength = response.body.size.toLong()
        )
        if (ResourceResponseValidator.validate(
                contractRequest,
                contractResponse,
                snapshot.documentGeneration
            ) != null
        ) {
            throw BrowserNetworkException(BrowserNetworkFailure.NETWORK_FAILURE)
        }
        if (!isSupportedSubresourceMimeType(kind, contractResponse.mimeType)) {
            throw BrowserNetworkException(BrowserNetworkFailure.UNSUPPORTED_RESOURCE)
        }

        val latest = navigationController.get(tabId)
        if (latest == null ||
            latest.phase != BrowserNavigationPhase.COMMITTED ||
            latest.documentGeneration != snapshot.documentGeneration ||
            isResourceGenerationStopped(tabId, snapshot.documentGeneration)
        ) {
            throw BrowserNetworkException(BrowserNetworkFailure.CANCELLED)
        }
        return response
    }

    fun navigationState(tabId: String): BrowserNavigationSnapshot? =
        navigationController.get(tabId)

    val navigationStates: kotlinx.coroutines.flow.StateFlow<Map<String, BrowserNavigationSnapshot>>
        get() = navigationController.states

    val pendingSitePermissionRequests: kotlinx.coroutines.flow.StateFlow<List<BrowserSitePermissionRequest>>
        get() = sitePermissionController.pending

    fun requestSitePermission(
        tabId: String,
        documentGeneration: Long,
        capability: BrowserSiteCapability
    ): BrowserSitePermissionResult {
        checkOpen()
        val snapshot = navigationController.get(tabId)
            ?: throw IllegalArgumentException("Unknown browser tab")
        require(snapshot.phase == BrowserNavigationPhase.COMMITTED)
        require(snapshot.documentGeneration == documentGeneration)
        val documentUrl = snapshot.currentUrl
            ?: throw IllegalStateException("Committed document has no URL")
        return sitePermissionController.request(
            tabId, documentGeneration, documentUrl, capability
        )
    }

    fun decideSitePermission(
        requestId: String,
        decision: BrowserSitePermissionDecision
    ): BrowserSitePermissionRequest? {
        checkOpen()
        val request = sitePermissionController.decide(requestId, decision) ?: return null
        val current = navigationController.get(request.tabId)
        if (current == null || current.documentGeneration != request.documentGeneration) {
            sitePermissionController.revoke(request.origin, request.capability)
            return null
        }
        return request
    }

    fun setSitePermissionDecision(
        originOrUrl: String,
        capability: BrowserSiteCapability,
        decision: BrowserSitePermissionDecision
    ) {
        checkOpen()
        sitePermissionController.setDecision(originOrUrl, capability, decision)
    }

    fun sitePermissionDecision(
        originOrUrl: String,
        capability: BrowserSiteCapability
    ): BrowserSitePermissionDecision {
        checkOpen()
        return sitePermissionController.decision(originOrUrl, capability)
    }

    fun revokeSitePermission(originOrUrl: String, capability: BrowserSiteCapability): Boolean {
        checkOpen()
        return sitePermissionController.revoke(originOrUrl, capability)
    }

    fun clearSitePermissions(originOrUrl: String) {
        checkOpen()
        sitePermissionController.clearOrigin(originOrUrl)
    }

    /**
     * Fetches same-origin linked stylesheets through the Host broker. Failed or disallowed
     * stylesheets are omitted; script resources are never requested in this profile.
     */
    suspend fun loadStylesheets(
        tabId: String,
        expectedGeneration: Long? = null
    ): Int {
        checkOpen()
        val snapshot = navigationController.get(tabId)
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        if (snapshot.phase != BrowserNavigationPhase.COMMITTED ||
            (expectedGeneration != null && snapshot.documentGeneration != expectedGeneration)
        ) return 0
        val documentUrl = snapshot.currentUrl?.toHttpUrlOrNull()
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        if (isResourceGenerationStopped(tabId, snapshot.documentGeneration)) return 0
        val sessionEntry = synchronized(lock) { platformSessions[tabId] } ?: return 0
        if (sessionEntry.documentGeneration != snapshot.documentGeneration) return 0
        val document = sessionEntry.session.document
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)

        val links = document.getElementsByTagName("link")
            .filter { element ->
                element.getAttribute("rel").orEmpty()
                    .split(Regex("\\s+"))
                    .any { it.equals("stylesheet", ignoreCase = true) }
            }
            .take(MAX_STYLESHEETS_PER_DOCUMENT)

        val loaded = mutableListOf<String>()
        links.forEachIndexed { index, element ->
            if (isResourceGenerationStopped(tabId, snapshot.documentGeneration)) return loaded.size
            val href = element.getAttribute("href") ?: return@forEachIndexed
            val resolved = documentUrl.resolve(href) ?: return@forEachIndexed
            val requestId = "css-" + snapshot.documentGeneration + "-" + index
            val contractRequest = ResourceRequest(
                requestId = requestId,
                documentGeneration = snapshot.documentGeneration,
                destination = resolved.toString(),
                kind = WebResourceKind.STYLESHEET,
                accept = "text/css"
            )
            if (ResourceRequestValidator.validate(contractRequest, snapshot.documentGeneration) != null) {
                return@forEachIndexed
            }
            val response = try {
                loadSubresource(
                    tabId = tabId,
                    requestId = requestId,
                    url = resolved.toString(),
                    kind = BrowserResourceKind.STYLESHEET,
                    expectedGeneration = snapshot.documentGeneration
                )
            } catch (error: BrowserNetworkException) {
                if (error.failure == BrowserNetworkFailure.CANCELLED ||
                    isResourceGenerationStopped(tabId, snapshot.documentGeneration)
                ) return loaded.size
                return@forEachIndexed
            }
            val contractResponse = ResourceResponse(
                requestId = requestId,
                documentGeneration = snapshot.documentGeneration,
                statusCode = response.statusCode,
                mimeType = normalizeMimeType(response.mimeType),
                contentLength = response.body.size.toLong()
            )
            if (ResourceResponseValidator.validate(
                    contractRequest,
                    contractResponse,
                    snapshot.documentGeneration
                ) != null ||
                !response.mimeType.startsWith("text/css", ignoreCase = true)
            ) {
                return@forEachIndexed
            }
            val source = try {
                decodeText(response.body, response.mimeType)
            } catch (_: BrowserNetworkException) {
                return@forEachIndexed
            }
            try {
                synchronized(lock) {
                    if (closed || navigationController.get(tabId)?.documentGeneration != snapshot.documentGeneration) {
                        return@forEachIndexed
                    }
                    platformSessions[tabId]
                        ?.takeIf { it.documentGeneration == snapshot.documentGeneration }
                        ?.session
                        ?.parseStylesheet(source) ?: return@forEachIndexed
                    loaded += source
                    externalStylesheets[tabId] = loaded.toMutableList()
                }
            } catch (_: Exception) {
                // Invalid stylesheet is ignored; it cannot prevent the document from loading.
            }
        }
        return loaded.size
    }

    fun layoutDocument(tabId: String, viewport: B5Viewport): B5LayoutResult {
        checkOpen()
        val snapshot = navigationController.get(tabId)
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        if (snapshot.phase != BrowserNavigationPhase.COMMITTED) {
            throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        }
        val sessionEntry = synchronized(lock) { platformSessions[tabId] }
            ?.takeIf { it.documentGeneration == snapshot.documentGeneration }
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        val document = sessionEntry.session.document
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        val inlineStyles = document.getElementsByTagName("style")
            .joinToString("\\n") { it.textContent }
        val linkedStyles = synchronized(lock) {
            externalStylesheets[tabId].orEmpty().joinToString("\\n")
        }
        return B5LayoutEngine().layout(
            document = document,
            stylesheet = listOf(inlineStyles, linkedStyles)
                .filter(String::isNotBlank)
                .joinToString("\\n"),
            viewport = viewport
        )
    }

    /**
     * Sends the B5 display list to the isolated SINGTO Renderer and composites the Android text
     * overlay only after the validated RGBA frame has returned through the PFD transport.
     */
    suspend fun renderDocument(tabId: String, viewport: B5Viewport): RasterFrame {
        checkOpen()
        val renderer = rendererClient
            ?: throw IllegalStateException("Browser Host requires a BrowserRendererBridge to render frames")
        val initial = navigationController.get(tabId)
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        if (initial.phase != BrowserNavigationPhase.COMMITTED) {
            throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        }
        val layout = layoutDocument(tabId, viewport)
        val baseFrame = renderer.render(
            width = viewport.width,
            height = viewport.height,
            displayList = layout.toDisplayList()
        )
        val latest = navigationController.get(tabId)
        if (latest == null ||
            latest.documentGeneration != initial.documentGeneration ||
            latest.phase != BrowserNavigationPhase.COMMITTED
        ) {
            throw BrowserNetworkException(BrowserNetworkFailure.CANCELLED)
        }
        return pageRenderer.compositeTextOverlay(layout, baseFrame)
    }

    companion object {
        const val MAX_STYLESHEETS_PER_DOCUMENT = 32
    }

    fun closeTab(tabId: String): Boolean {
        checkOpen()
        sitePermissionController.cancelPendingForTab(tabId)
        networkClient.cancelTab(tabId)
        closePlatformSession(tabId)
        synchronized(lock) { stoppedResourceGenerations.removeAll { it.first == tabId } }
        return navigationController.closeTab(tabId)
    }

    private suspend fun loadDocument(
        command: BrowserNavigationCommand
    ): BrowserHostNavigationResult {
        val request = BrowserNetworkRequest(
            provenance = BrowserRequestProvenance(
                tabId = command.tabId,
                documentGeneration = command.documentGeneration,
                requestId = "document-" + command.documentGeneration,
                resourceKind = BrowserResourceKind.DOCUMENT
            ),
            url = command.url
        )

        val contractRequest = ResourceRequest(
            requestId = request.provenance.requestId,
            documentGeneration = command.documentGeneration,
            destination = command.url,
            kind = WebResourceKind.DOCUMENT,
            accept = "text/html,application/xhtml+xml;q=0.9"
        )
        if (ResourceRequestValidator.validate(contractRequest, command.documentGeneration) != null) {
            return failOrStale(command, BrowserNetworkFailure.INVALID_URL)
        }

        return try {
            val response = networkClient.fetch(request)
            val contractResponse = ResourceResponse(
                requestId = request.provenance.requestId,
                documentGeneration = command.documentGeneration,
                statusCode = response.statusCode,
                mimeType = normalizeMimeType(response.mimeType),
                contentLength = response.body.size.toLong()
            )
            if (ResourceResponseValidator.validate(
                    contractRequest,
                    contractResponse,
                    command.documentGeneration
                ) != null
            ) {
                throw BrowserNetworkException(BrowserNetworkFailure.NETWORK_FAILURE)
            }
            if (!isSupportedHtmlMimeType(response.mimeType)) {
                throw BrowserNetworkException(BrowserNetworkFailure.UNSUPPORTED_RESOURCE)
            }
            val html = decodeText(response.body, response.mimeType)
            val session = WebPlatformSession(command.documentGeneration)
            val document = try {
                session.parseDocument(html)
            } catch (_: Exception) {
                session.close()
                throw BrowserNetworkException(BrowserNetworkFailure.NETWORK_FAILURE)
            }

            if (!navigationController.commit(
                    command.tabId,
                    command.documentGeneration,
                    response.finalUrl
                )
            ) {
                session.close()
                BrowserHostNavigationResult.Stale(
                    command.tabId,
                    command.documentGeneration
                )
            } else {
                val installed = synchronized(lock) {
                    val current = navigationController.get(command.tabId)
                    if (closed || current == null ||
                        current.documentGeneration != command.documentGeneration ||
                        current.phase != BrowserNavigationPhase.COMMITTED
                    ) {
                        false
                    } else {
                        platformSessions.put(
                            command.tabId,
                            PlatformSessionEntry(command.documentGeneration, session)
                        )?.session?.close()
                        externalStylesheets.remove(command.tabId)
                        true
                    }
                }
                if (!installed) {
                    session.close()
                    BrowserHostNavigationResult.Stale(
                        command.tabId,
                        command.documentGeneration
                    )
                } else {
                    loadStylesheets(command.tabId, command.documentGeneration)
                    val current = navigationController.get(command.tabId)
                    if (current == null ||
                        current.documentGeneration != command.documentGeneration ||
                        current.phase != BrowserNavigationPhase.COMMITTED
                    ) {
                        BrowserHostNavigationResult.Stale(
                            command.tabId,
                            command.documentGeneration
                        )
                    } else {
                        BrowserHostNavigationResult.Loaded(
                            snapshot = current,
                            response = response,
                            document = document
                        )
                    }
                }
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: BrowserNetworkException) {
            failOrStale(command, error.failure)
        } catch (_: Exception) {
            failOrStale(command, BrowserNetworkFailure.NETWORK_FAILURE)
        }
    }

    private fun failOrStale(
        command: BrowserNavigationCommand,
        failure: BrowserNetworkFailure
    ): BrowserHostNavigationResult {
        val failed = navigationController.fail(
            command.tabId,
            command.documentGeneration,
            failure
        )
        val snapshot = navigationController.get(command.tabId)
        if (!failed || snapshot == null ||
            snapshot.documentGeneration != command.documentGeneration
        ) {
            return BrowserHostNavigationResult.Stale(
                command.tabId,
                command.documentGeneration
            )
        }
        return BrowserHostNavigationResult.Failed(snapshot, failure)
    }

    private fun cancelPreviousDocument(command: BrowserNavigationCommand) {
        val previousGeneration = command.documentGeneration - 1L
        if (previousGeneration > 0L) {
            networkClient.cancelDocument(command.tabId, previousGeneration)
        }
    }

    private fun isSupportedSubresourceMimeType(
        kind: BrowserResourceKind,
        mimeType: String
    ): Boolean = when (kind) {
        BrowserResourceKind.STYLESHEET -> mimeType.equals("text/css", ignoreCase = true)
        BrowserResourceKind.IMAGE -> mimeType.startsWith("image/", ignoreCase = true)
        BrowserResourceKind.FONT ->
            mimeType.startsWith("font/", ignoreCase = true) ||
                mimeType.equals("application/font-woff", ignoreCase = true) ||
                mimeType.equals("application/x-font-ttf", ignoreCase = true) ||
                mimeType.equals("application/vnd.ms-fontobject", ignoreCase = true)
        BrowserResourceKind.MEDIA ->
            mimeType.startsWith("audio/", ignoreCase = true) ||
                mimeType.startsWith("video/", ignoreCase = true)
        BrowserResourceKind.DOCUMENT,
        BrowserResourceKind.SCRIPT,
        BrowserResourceKind.OTHER -> false
    }

    private fun normalizeMimeType(contentType: String): String {
        val mediaType = contentType.toMediaTypeOrNull() ?: return ""
        return mediaType.type + "/" + mediaType.subtype
    }

    private fun isSupportedHtmlMimeType(value: String): Boolean {
        val mediaType = value.toMediaTypeOrNull() ?: return false
        return (mediaType.type.equals("text", ignoreCase = true) &&
            mediaType.subtype.equals("html", ignoreCase = true)) ||
            (mediaType.type.equals("application", ignoreCase = true) &&
                mediaType.subtype.equals("xhtml+xml", ignoreCase = true))
    }

    private fun decodeText(bytes: ByteArray, contentType: String): String = try {
        val charset = contentType.toMediaTypeOrNull()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
        charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: Exception) {
        throw BrowserNetworkException(BrowserNetworkFailure.NETWORK_FAILURE)
    }

    private fun isResourceGenerationStopped(tabId: String, generation: Long): Boolean =
        synchronized(lock) { (tabId to generation) in stoppedResourceGenerations }

    private fun clearOldResourceStops(tabId: String, activeGeneration: Long) {
        synchronized(lock) {
            stoppedResourceGenerations.removeAll { it.first == tabId && it.second != activeGeneration }
        }
    }

    private fun closePlatformSession(tabId: String) {
        synchronized(lock) {
            platformSessions.remove(tabId)?.session?.close()
            externalStylesheets.remove(tabId)
        }
    }

    private fun checkOpen() {
        synchronized(lock) {
            check(!closed) { "Browser Host is closed" }
        }
    }

    override fun close() {
        val sessions = synchronized(lock) {
            if (closed) return
            closed = true
            platformSessions.values.map { it.session }.also {
                platformSessions.clear()
                externalStylesheets.clear()
                stoppedResourceGenerations.clear()
            }
        }
        sessions.forEach { it.close() }
        sitePermissionController.clearAll()
        networkClient.cancelAll()
        rendererClient?.close()
        pageRenderer.close()
    }
}
