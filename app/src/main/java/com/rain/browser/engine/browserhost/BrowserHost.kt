package com.rain.browser.engine.browserhost

import com.rain.browser.engine.webplatform.DomDocument
import com.rain.browser.engine.webplatform.WebPlatformSession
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
class BrowserHost(
    private val networkClient: BrowserNetworkClient = BrowserNetworkClient(),
    private val navigationController: BrowserNavigationController = BrowserNavigationController()
) : AutoCloseable {
    private val lock = Any()
    private val platformSessions = mutableMapOf<String, WebPlatformSession>()
    private var closed = false

    fun createTab(tabId: String): BrowserNavigationSnapshot = synchronized(lock) {
        check(!closed) { "Browser Host is closed" }
        navigationController.createTab(tabId)
    }

    suspend fun navigate(tabId: String, url: String): BrowserHostNavigationResult {
        checkOpen()
        val previous = navigationController.get(tabId)
        val command = navigationController.beginNavigation(tabId, url)
        if (previous != null && previous.documentGeneration > 0L) {
            networkClient.cancelDocument(tabId, previous.documentGeneration)
        }
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    suspend fun goBack(tabId: String): BrowserHostNavigationResult? {
        checkOpen()
        val command = navigationController.beginBack(tabId) ?: return null
        cancelPreviousDocument(command)
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    suspend fun goForward(tabId: String): BrowserHostNavigationResult? {
        checkOpen()
        val command = navigationController.beginForward(tabId) ?: return null
        cancelPreviousDocument(command)
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    suspend fun reload(tabId: String): BrowserHostNavigationResult? {
        checkOpen()
        val command = navigationController.beginReload(tabId) ?: return null
        cancelPreviousDocument(command)
        closePlatformSession(tabId)
        return loadDocument(command)
    }

    fun stop(tabId: String): Boolean {
        checkOpen()
        val cancelledGeneration = navigationController.stop(tabId) ?: return false
        networkClient.cancelDocument(tabId, cancelledGeneration)
        closePlatformSession(tabId)
        return true
    }

    suspend fun loadSubresource(
        tabId: String,
        requestId: String,
        url: String,
        kind: BrowserResourceKind
    ): BrowserNetworkResponse {
        checkOpen()
        val snapshot = navigationController.get(tabId)
            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        if (snapshot.phase != BrowserNavigationPhase.COMMITTED || snapshot.currentUrl == null) {
            throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        }
        return networkClient.fetch(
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
    }

    fun navigationState(tabId: String): BrowserNavigationSnapshot? =
        navigationController.get(tabId)

    fun closeTab(tabId: String): Boolean {
        checkOpen()
        networkClient.cancelTab(tabId)
        closePlatformSession(tabId)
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

        return try {
            val response = networkClient.fetch(request)
            val html = decodeUtf8(response.body)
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
                synchronized(lock) {
                    if (closed) {
                        session.close()
                        return BrowserHostNavigationResult.Stale(
                            command.tabId,
                            command.documentGeneration
                        )
                    }
                    platformSessions.put(command.tabId, session)?.close()
                }
                BrowserHostNavigationResult.Loaded(
                    snapshot = navigationController.get(command.tabId)
                        ?: return BrowserHostNavigationResult.Stale(
                            command.tabId,
                            command.documentGeneration
                        ),
                    response = response,
                    document = document
                )
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: BrowserNetworkException) {
            navigationController.fail(
                command.tabId,
                command.documentGeneration,
                error.failure
            )
            BrowserHostNavigationResult.Failed(
                snapshot = navigationController.get(command.tabId)
                    ?: return BrowserHostNavigationResult.Stale(
                        command.tabId,
                        command.documentGeneration
                    ),
                failure = error.failure
            )
        } catch (_: Exception) {
            navigationController.fail(
                command.tabId,
                command.documentGeneration,
                BrowserNetworkFailure.NETWORK_FAILURE
            )
            BrowserHostNavigationResult.Failed(
                snapshot = navigationController.get(command.tabId)
                    ?: return BrowserHostNavigationResult.Stale(
                        command.tabId,
                        command.documentGeneration
                    ),
                failure = BrowserNetworkFailure.NETWORK_FAILURE
            )
        }
    }

    private fun cancelPreviousDocument(command: BrowserNavigationCommand) {
        val previousGeneration = command.documentGeneration - 1L
        if (previousGeneration > 0L) {
            networkClient.cancelDocument(command.tabId, previousGeneration)
        }
    }

    private fun decodeUtf8(bytes: ByteArray): String = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: Exception) {
        throw BrowserNetworkException(BrowserNetworkFailure.NETWORK_FAILURE)
    }

    private fun closePlatformSession(tabId: String) {
        synchronized(lock) {
            platformSessions.remove(tabId)?.close()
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
            platformSessions.values.toList().also { platformSessions.clear() }
        }
        sessions.forEach { it.close() }
        networkClient.cancelAll()
    }
}
