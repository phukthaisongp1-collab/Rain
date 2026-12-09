package com.rain.browser.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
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

    fun bind(pageId: String, documentGeneration: Long = 0L): CompletableFuture<RendererSession> {
        requireIdentifier(pageId, "pageId")
        require(documentGeneration >= 0L) { "Document generation cannot be negative." }

        val result = CompletableFuture<RendererSession>()
        val instanceName = newInstanceName()
        val sessionId = newIdentifier()
        val deathSignal = CompletableFuture<Unit>()
        val bound = AtomicBoolean(false)
        val completed = AtomicBoolean(false)
        val connectionRef = arrayOfNulls<ServiceConnection>(1)
        val binderRef = arrayOfNulls<IBinder>(1)
        val deathRecipientRef = arrayOfNulls<IBinder.DeathRecipient>(1)

        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, serviceBinder: IBinder?) {
                if (serviceBinder == null || result.isDone) {
                    return
                }
                try {
                    val service = IRainRendererService.Stub.asInterface(serviceBinder)
                    val deathRecipient = IBinder.DeathRecipient {
                        deathSignal.complete(Unit)
                    }
                    serviceBinder.linkToDeath(deathRecipient, 0)
                    binderRef[0] = serviceBinder
                    deathRecipientRef[0] = deathRecipient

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
                } catch (failure: Throwable) {
                    if (completed.compareAndSet(false, true)) {
                        result.completeExceptionally(failure)
                    }
                    deathSignal.complete(Unit)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                deathSignal.complete(Unit)
            }

            override fun onBindingDied(name: ComponentName?) {
                deathSignal.complete(Unit)
            }

            override fun onNullBinding(name: ComponentName?) {
                deathSignal.complete(Unit)
                if (completed.compareAndSet(false, true)) {
                    result.completeExceptionally(
                        IllegalStateException("Renderer service returned a null binding.")
                    )
                }
            }
        }
        connectionRef[0] = connection

        try {
            val accepted = appContext.bindIsolatedService(
                Intent(appContext, RendererService::class.java),
                Context.BIND_AUTO_CREATE,
                instanceName,
                callbackExecutor,
                connection,
            )
            if (!accepted) {
                result.completeExceptionally(
                    IllegalStateException("Android rejected isolated Renderer binding.")
                )
            } else {
                bound.set(true)
            }
        } catch (failure: Throwable) {
            result.completeExceptionally(failure)
        }

        result.whenComplete { _, failure ->
            if (failure != null && bound.compareAndSet(true, false)) {
                runCatching { appContext.unbindService(connection) }
            }
        }
        return result
    }

    fun reconnect(previous: RendererSession): CompletableFuture<RendererSession> {
        val nextGeneration = Math.addExact(previous.documentGeneration, 1L)
        close(previous)
        return bind(previous.pageId, nextGeneration)
    }

    fun close(session: RendererSession) {
        if (!session.closed.compareAndSet(false, true)) {
            return
        }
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
    internal val closed = AtomicBoolean(false)
}
