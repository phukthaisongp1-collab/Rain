package com.rain.browser.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns isolated Renderer binding, one-session handshake and explicit recovery.
 *
 * A dead renderer is never rebound in the app process. Recovery always creates
 * a new isolated instance, session identifier and document generation.
 */
class RendererProcessManager(
    context: Context,
    private val callbackExecutor: Executor = context.mainExecutor,
) {
    private val appContext = context.applicationContext

    private companion object {
        const val BIND_TIMEOUT_MILLIS = 15_000L
        val BIND_TIMEOUT_EXECUTOR = Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "RainRendererBindTimeout").apply { isDaemon = true }
        }
    }

    fun bind(pageId: String, documentGeneration: Long = 0L): CompletableFuture<RendererSession> {
        requireIdentifier(pageId, "pageId")
        require(documentGeneration >= 0L) { "Document generation cannot be negative." }

        val result = CompletableFuture<RendererSession>()
        val instanceName = newInstanceName()
        val sessionId = newIdentifier()
        val deathSignal = CompletableFuture<Unit>()
        val bound = AtomicBoolean(false)
        val completed = AtomicBoolean(false)

        fun failBeforeConnected(failure: Throwable) {
            if (completed.compareAndSet(false, true)) {
                result.completeExceptionally(failure)
            }
            deathSignal.complete(Unit)
        }

        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, serviceBinder: IBinder?) {
                if (serviceBinder == null) {
                    failBeforeConnected(IllegalStateException("Renderer service returned a null binder."))
                    return
                }
                if (result.isDone) return
                try {
                    val service = IRainRendererService.Stub.asInterface(serviceBinder)
                    val deathRecipient = IBinder.DeathRecipient {
                        deathSignal.complete(Unit)
                    }
                    serviceBinder.linkToDeath(deathRecipient, 0)
                    val info = service.negotiateSession(
                        RendererProtocolEnvelope(
                            protocolMajor = RendererProtocolEnvelope.PROTOCOL_MAJOR,
                            protocolMinor = RendererProtocolEnvelope.PROTOCOL_MINOR,
                            sessionId = sessionId,
                            pageId = pageId,
                            documentGeneration = documentGeneration,
                            sequenceNumber = 1L,
                            requestId = newIdentifier(),
                            messageType = RendererMessageType.HELLO,
                        )
                    )
                    check(info.protocolMajor == RendererProtocolInfo.PROTOCOL_MAJOR) {
                        "Renderer protocol major version mismatch."
                    }
                    check(info.protocolMinor <= RendererProtocolInfo.PROTOCOL_MINOR) {
                        "Renderer requires an unsupported protocol minor version."
                    }

                    val session = RendererSession(
                        pageId = pageId,
                        sessionId = sessionId,
                        instanceName = instanceName,
                        documentGeneration = documentGeneration,
                        processId = service.processId,
                        service = service,
                        binder = serviceBinder,
                        deathSignal = deathSignal,
                        connection = this,
                        deathRecipient = deathRecipient,
                        bound = bound,
                        appContext = appContext,
                    )
                    if (completed.compareAndSet(false, true)) {
                        result.complete(session)
                    } else {
                        close(session)
                    }
                } catch (failure: Exception) {
                    failBeforeConnected(failure)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                failBeforeConnected(IllegalStateException("Renderer service disconnected before binding completed."))
            }

            override fun onBindingDied(name: ComponentName?) {
                failBeforeConnected(IllegalStateException("Renderer service binding died before completion."))
            }

            override fun onNullBinding(name: ComponentName?) {
                failBeforeConnected(IllegalStateException("Renderer service returned a null binding."))
            }
        }

        val bindTimeout: ScheduledFuture<*> = BIND_TIMEOUT_EXECUTOR.schedule(
            { failBeforeConnected(TimeoutException("Timed out while binding the isolated Renderer service.")) },
            BIND_TIMEOUT_MILLIS,
            TimeUnit.MILLISECONDS,
        )

        result.whenComplete { _, failure ->
            bindTimeout.cancel(false)
            if (failure != null && bound.compareAndSet(true, false)) {
                runCatching { appContext.unbindService(connection) }
            }
        }

        bound.set(true)
        try {
            val accepted = appContext.bindIsolatedService(
                Intent(appContext, RendererService::class.java),
                Context.BIND_AUTO_CREATE,
                instanceName,
                callbackExecutor,
                connection,
            )
            if (!accepted) {
                failBeforeConnected(IllegalStateException("Android rejected isolated Renderer binding."))
            }
        } catch (failure: Exception) {
            failBeforeConnected(failure)
        }

        return result
    }

    fun updateViewport(
        session: RendererSession,
        message: RendererProtocolEnvelope,
        widthPx: Int,
        heightPx: Int,
        deviceScale: Float,
    ): Long {
        check(!session.closed.get()) { "Renderer session is already closed." }
        return session.applyViewportUpdate {
            session.service.updateViewport(message, widthPx, heightPx, deviceScale)
        }
    }

    fun setFrameCallback(session: RendererSession, callback: IRendererFrameCallback) {
        check(!session.closed.get()) { "Renderer session is already closed." }
        session.service.setFrameCallback(callback)
    }

    fun reconnect(previous: RendererSession): CompletableFuture<RendererSession> {
        val nextGeneration = Math.addExact(previous.documentGeneration, 1L)
        close(previous)
        return bind(previous.pageId, nextGeneration)
    }

    fun close(session: RendererSession) {
        if (!session.closed.compareAndSet(false, true)) return
        runCatching { session.binder.unlinkToDeath(session.deathRecipient, 0) }
        if (session.bound.compareAndSet(true, false)) {
            runCatching { session.appContext.unbindService(session.connection) }
        }
    }

    private fun newInstanceName(): String =
        "rain_renderer_" + UUID.randomUUID().toString().replace("-", "")

    private fun newIdentifier(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun requireIdentifier(value: String, field: String) {
        require(value.matches(Regex("^[0-9a-f]{32}$"))) {
            "$field must be a 128-bit lowercase hexadecimal identifier."
        }
    }
}

class RendererSession internal constructor(
    val pageId: String,
    val sessionId: String,
    val instanceName: String,
    val documentGeneration: Long,
    val processId: Int,
    internal val service: IRainRendererService,
    internal val binder: IBinder,
    val deathSignal: CompletableFuture<Unit>,
    internal val connection: ServiceConnection,
    internal val deathRecipient: IBinder.DeathRecipient,
    internal val bound: AtomicBoolean,
    internal val appContext: Context,
) {
    private val viewportLock = Any()
    private var currentViewportRevision = 0L

    val viewportRevision: Long
        get() = synchronized(viewportLock) { currentViewportRevision }

    internal fun applyViewportUpdate(update: () -> Unit): Long = synchronized(viewportLock) {
        check(!closed.get()) { "Renderer session is already closed." }
        val nextRevision = Math.addExact(currentViewportRevision, 1L)
        update()
        currentViewportRevision = nextRevision
        nextRevision
    }

    internal val closed = AtomicBoolean(false)
}
