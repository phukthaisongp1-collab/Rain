package com.rain.browser.engine.browserhost

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class BrowserRequestProvenance(
    val tabId: String,
    val documentGeneration: Long,
    val requestId: String,
    val resourceKind: BrowserResourceKind
)

data class BrowserNetworkRequest(
    val provenance: BrowserRequestProvenance,
    val url: String,
    val documentUrl: String? = null
)

data class BrowserNetworkResponse(
    val provenance: BrowserRequestProvenance,
    val requestedUrl: String,
    val finalUrl: String,
    val statusCode: Int,
    val mimeType: String,
    val body: ByteArray,
    val redirectChain: List<String>
)

enum class BrowserNetworkFailure {
    INVALID_PROVENANCE,
    INVALID_URL,
    ORIGIN_POLICY,
    UNSUPPORTED_RESOURCE,
    REDIRECT_LIMIT,
    RESPONSE_TOO_LARGE,
    TLS_FAILURE,
    NETWORK_FAILURE,
    CANCELLED
}

class BrowserNetworkException(
    val failure: BrowserNetworkFailure
) : IOException(failure.name)

/**
 * Host-owned HTTP(S) broker. It is the only component in this package that owns network calls.
 * Redirects are handled manually so every hop is revalidated. No page-controlled headers,
 * cookies, authorization, or referrer values are forwarded.
 */
internal class BrowserNetworkClient private constructor(
    private val client: OkHttpClient
) {
    constructor() : this(createSecureClient())

    internal constructor(
        client: OkHttpClient,
        allowTestTransport: Boolean
    ) : this(client) {
        require(allowTestTransport) { "Injected transports are test-only" }
    }
    private data class CallKey(
        val tabId: String,
        val generation: Long,
        val requestId: String
    )

    private data class ActiveResponse(
        val response: Response,
        val call: Call,
        val key: CallKey
    )

    private val activeLock = Any()
    private val activeCalls = ConcurrentHashMap<CallKey, Call>()
    private val cancelledThroughGeneration = mutableMapOf<String, Long>()
    private val activeTabs = mutableSetOf<String>()
    private var closed = false

    suspend fun fetch(request: BrowserNetworkRequest): BrowserNetworkResponse {
        validateProvenance(request.provenance)
        val initialUrl = BrowserNetworkPolicy.parseAndValidateUrl(request.url)
            .getOrElse { throw BrowserNetworkException(BrowserNetworkFailure.INVALID_URL) }

        if (request.provenance.resourceKind != BrowserResourceKind.DOCUMENT) {
            val documentUrl = request.documentUrl?.let {
                BrowserNetworkPolicy.parseAndValidateUrl(it).getOrNull()
            } ?: throw BrowserNetworkException(BrowserNetworkFailure.ORIGIN_POLICY)
            val policyError = BrowserNetworkPolicy.validateSubresource(
                documentUrl,
                initialUrl,
                request.provenance.resourceKind
            )
            if (policyError != null) {
                throw BrowserNetworkException(
                    if (policyError == BrowserUrlError.UNSUPPORTED_RESOURCE) {
                        BrowserNetworkFailure.UNSUPPORTED_RESOURCE
                    } else {
                        BrowserNetworkFailure.ORIGIN_POLICY
                    }
                )
            }
        } else if (request.documentUrl != null) {
            throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
        }

        var currentUrl = initialUrl
        val redirectChain = mutableListOf<String>()
        repeat(MAX_REDIRECTS + 1) { hop ->
            val exchange = executeHop(request, currentUrl)
            try {
                exchange.response.use { received ->
                    val location = received.header("Location")
                    if (received.code in REDIRECT_CODES && !location.isNullOrBlank()) {
                        if (hop >= MAX_REDIRECTS) {
                            throw BrowserNetworkException(BrowserNetworkFailure.REDIRECT_LIMIT)
                        }
                        val nextUrl = currentUrl.resolve(location)
                            ?: throw BrowserNetworkException(BrowserNetworkFailure.INVALID_URL)
                        if (BrowserNetworkPolicy.validateRedirect(currentUrl, nextUrl) != null) {
                            throw BrowserNetworkException(BrowserNetworkFailure.ORIGIN_POLICY)
                        }
                        redirectChain += currentUrl.toString()
                        currentUrl = nextUrl
                        return@use
                    }

                    val body = received.body?.let { responseBody ->
                        try {
                            readBounded(responseBody, maximumBytes(request.provenance.resourceKind))
                        } catch (error: BrowserNetworkException) {
                            throw error
                        } catch (error: IOException) {
                            throw BrowserNetworkException(
                                classifyFailure(error, exchange.call)
                            )
                        }
                    } ?: byteArrayOf()
                    return BrowserNetworkResponse(
                        provenance = request.provenance,
                        requestedUrl = initialUrl.toString(),
                        finalUrl = currentUrl.toString(),
                        statusCode = received.code,
                        mimeType = received.body?.contentType()?.toString().orEmpty(),
                        body = body,
                        redirectChain = redirectChain.toList()
                    )
                }
            } finally {
                // Keep the call registered until the response body has been consumed or closed.
                removeActiveCall(exchange.key, exchange.call)
            }
        }
        throw BrowserNetworkException(BrowserNetworkFailure.REDIRECT_LIMIT)
    }

    fun activateTab(tabId: String) {
        require(tabId.isNotBlank() && tabId.length <= 128)
        synchronized(activeLock) {
            check(!closed) { "Browser network client is closed" }
            activeTabs += tabId
            cancelledThroughGeneration.remove(tabId)
        }
    }

    fun cancelDocument(tabId: String, documentGeneration: Long): Boolean {
        val calls = synchronized(activeLock) {
            cancelledThroughGeneration[tabId] = maxOf(
                cancelledThroughGeneration[tabId] ?: 0L,
                documentGeneration
            )
            activeCalls.entries
                .filter { it.key.tabId == tabId && it.key.generation == documentGeneration }
                .mapNotNull { entry ->
                    if (activeCalls.remove(entry.key, entry.value)) entry.value else null
                }
        }
        calls.forEach { it.cancel() }
        return calls.isNotEmpty()
    }

    fun cancelTab(tabId: String) {
        val calls = synchronized(activeLock) {
            activeTabs.remove(tabId)
            cancelledThroughGeneration.remove(tabId)
            activeCalls.entries
                .filter { it.key.tabId == tabId }
                .mapNotNull { entry ->
                    if (activeCalls.remove(entry.key, entry.value)) entry.value else null
                }
        }
        calls.forEach { it.cancel() }
    }

    fun cancelAll() {
        val calls = synchronized(activeLock) {
            closed = true
            activeCalls.values.toList().also {
                activeCalls.clear()
                activeTabs.clear()
                cancelledThroughGeneration.clear()
            }
        }
        calls.forEach { it.cancel() }
    }

    private suspend fun executeHop(
        request: BrowserNetworkRequest,
        url: HttpUrl
    ): ActiveResponse {
        val provenance = request.provenance
        val key = CallKey(provenance.tabId, provenance.documentGeneration, provenance.requestId)
        val call = client.newCall(
            Request.Builder()
                .url(url)
                .get()
                .header("Accept", acceptHeader(provenance.resourceKind))
                .build()
        )
        synchronized(activeLock) {
            val cancelledThrough = cancelledThroughGeneration[provenance.tabId] ?: 0L
            if (closed || provenance.tabId !in activeTabs ||
                provenance.documentGeneration <= cancelledThrough
            ) {
                throw BrowserNetworkException(BrowserNetworkFailure.CANCELLED)
            }
            if (activeCalls.putIfAbsent(key, call) != null) {
                throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
            }
        }

        return try {
            val response = suspendCancellableCoroutine { continuation ->
                val responseRef = AtomicReference<Response?>()
                continuation.invokeOnCancellation {
                    call.cancel()
                    responseRef.getAndSet(null)?.close()
                    removeActiveCall(key, call)
                }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, error: IOException) {
                        removeActiveCall(key, call)
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                BrowserNetworkException(classifyFailure(error, call))
                            )
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        responseRef.set(response)
                        if (continuation.isActive) {
                            try {
                                continuation.resume(response)
                            } catch (_: IllegalStateException) {
                                responseRef.getAndSet(null)?.close()
                            }
                        } else {
                            responseRef.getAndSet(null)?.close()
                        }
                    }
                })
            }
            ActiveResponse(response, call, key)
        } catch (error: CancellationException) {
            removeActiveCall(key, call)
            throw error
        } catch (error: BrowserNetworkException) {
            removeActiveCall(key, call)
            throw error
        } catch (_: Exception) {
            removeActiveCall(key, call)
            throw BrowserNetworkException(BrowserNetworkFailure.NETWORK_FAILURE)
        }
    }

    private fun classifyFailure(error: IOException, call: Call): BrowserNetworkFailure {
        if (call.isCanceled()) return BrowserNetworkFailure.CANCELLED
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is SSLHandshakeException || cause is SSLPeerUnverifiedException) {
                return BrowserNetworkFailure.TLS_FAILURE
            }
            cause = cause.cause
        }
        return BrowserNetworkFailure.NETWORK_FAILURE
    }

    private fun removeActiveCall(key: CallKey, call: Call) {
        synchronized(activeLock) {
            activeCalls.remove(key, call)
        }
    }

    private fun validateProvenance(provenance: BrowserRequestProvenance) {
        if (provenance.tabId.isBlank() || provenance.tabId.length > 128 ||
            provenance.documentGeneration <= 0L ||
            provenance.requestId.isBlank() || provenance.requestId.length > 128
        ) throw BrowserNetworkException(BrowserNetworkFailure.INVALID_PROVENANCE)
    }

    private fun readBounded(body: okhttp3.ResponseBody, maximumBytes: Int): ByteArray {
        if (body.contentLength() > maximumBytes) {
            throw BrowserNetworkException(BrowserNetworkFailure.RESPONSE_TOO_LARGE)
        }
        val output = ByteArrayOutputStream(minOf(maximumBytes, 16 * 1024))
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        body.byteStream().use { input ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() > maximumBytes - count) {
                    throw BrowserNetworkException(BrowserNetworkFailure.RESPONSE_TOO_LARGE)
                }
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray()
    }

    private fun maximumBytes(kind: BrowserResourceKind): Int = when (kind) {
        BrowserResourceKind.DOCUMENT -> MAX_DOCUMENT_BYTES
        BrowserResourceKind.STYLESHEET -> MAX_STYLESHEET_BYTES
        BrowserResourceKind.IMAGE, BrowserResourceKind.FONT -> MAX_ASSET_BYTES
        BrowserResourceKind.MEDIA -> MAX_MEDIA_BYTES
        BrowserResourceKind.SCRIPT, BrowserResourceKind.OTHER -> 0
    }

    private fun acceptHeader(kind: BrowserResourceKind): String = when (kind) {
        BrowserResourceKind.DOCUMENT -> "text/html,application/xhtml+xml;q=0.9"
        BrowserResourceKind.STYLESHEET -> "text/css"
        BrowserResourceKind.IMAGE -> "image/avif,image/webp,image/png,image/svg+xml,image/*;q=0.8"
        BrowserResourceKind.FONT -> "font/woff2,font/woff,font/ttf,application/font-woff;q=0.9"
        BrowserResourceKind.MEDIA -> "audio/*,video/*;q=0.8"
        BrowserResourceKind.SCRIPT, BrowserResourceKind.OTHER -> throw BrowserNetworkException(
            BrowserNetworkFailure.UNSUPPORTED_RESOURCE
        )
    }

    companion object {
        const val MAX_REDIRECTS = 8
        const val MAX_DOCUMENT_BYTES = 1_048_576
        const val MAX_STYLESHEET_BYTES = 524_288
        const val MAX_ASSET_BYTES = 2_097_152
        const val MAX_MEDIA_BYTES = 2_097_152

        private val REDIRECT_CODES = setOf(300, 301, 302, 303, 307, 308)

        internal fun createSafeDns(
            resolver: (String) -> List<InetAddress>
        ): Dns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val addresses = try {
                    resolver(hostname)
                } catch (_: Exception) {
                    throw UnknownHostException("Host resolution failed")
                }
                if (addresses.isEmpty() ||
                    addresses.any { !BrowserNetworkPolicy.isPubliclyRoutable(it) }
                ) {
                    throw UnknownHostException("Destination address is not permitted")
                }
                return addresses
            }
        }

        private fun createSecureClient(): OkHttpClient {
            val safeDns = createSafeDns { hostname ->
                InetAddress.getAllByName(hostname).toList()
            }

            return OkHttpClient.Builder()
                .dns(safeDns)
                .proxy(Proxy.NO_PROXY)
                .cookieJar(okhttp3.CookieJar.NO_COOKIES)
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .build()
        }
    }
}
