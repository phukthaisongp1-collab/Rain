package com.rain.browser.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.RendererFrameHeader
import com.rain.browser.browser.engine.ipc.RendererPixelFormat
import com.rain.browser.browser.engine.ipc.IRendererStreamCallback
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import com.rain.browser.browser.engine.ipc.RendererStreamStatus
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererIsolatedServiceTest {

    @Test
    fun rendersStaticHtmlInIsolatedProcessAndStreamsPixelsToHost() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val streamCompleted = CompletableFuture<StreamResult>()
        val frameReceived = CompletableFuture<Boolean>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            manager.updateViewport(
                session,
                createControlEnvelope(
                    page = TEST_PAGE_ID,
                    generation = session.documentGeneration,
                    sequence = 2L,
                    type = RendererMessageType.UPDATE_VIEWPORT,
                    session = session.sessionId,
                ),
                widthPx = 160,
                heightPx = 120,
                deviceScale = 1f,
            )
            manager.setFrameCallback(session, object : IRendererFrameCallback.Stub() {
                override fun onFrameReady(header: RendererFrameHeader, pixelStream: ParcelFileDescriptor) {
                    try {
                        assertEquals(1L, header.frameSequence)
                        assertEquals(1L, header.viewportRevision)
                        val bitmap = RendererFrameTransport.readFrame(
                            header = header,
                            pixelStream = pixelStream,
                            expectedGeneration = session.documentGeneration,
                            maxWidth = 160,
                            maxHeight = 120,
                            expectedFrameSequence = 1L,
                            expectedViewportRevision = 1L,
                        )
                        try {
                            var foundRedPixel = false
                            for (y in 0 until bitmap.height) {
                                for (x in 0 until bitmap.width) {
                                    val pixel = bitmap.getPixel(x, y)
                                    if (android.graphics.Color.red(pixel) > 150 &&
                                        android.graphics.Color.green(pixel) < 100 &&
                                        android.graphics.Color.blue(pixel) < 100
                                    ) {
                                        foundRedPixel = true
                                        break
                                    }
                                }
                                if (foundRedPixel) break
                            }
                            frameReceived.complete(foundRedPixel)
                        } finally {
                            bitmap.recycle()
                        }
                    } catch (failure: Exception) {
                        frameReceived.completeExceptionally(failure)
                    }
                }
            })

            session.service.receiveStream(
                streamEnvelope(
                    sequence = 3L,
                    requestId = "99999999999999999999999999999999",
                    sessionId = session.sessionId,
                    generation = session.documentGeneration,
                ),
                pipe[0],
                1_048_576,
                30_000L,
                streamCallback(streamCompleted),
            )
            pipe[0].close()
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                output.write(
                    """<html><head><style>p { color: #ff0000; font-size: 20px; }</style></head><body><p>RAIN static render</p></body></html>"""
                        .toByteArray(Charsets.UTF_8)
                )
            }

            val streamResult = streamCompleted.get(40, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.COMPLETE, streamResult.status)
            assertTrue("Host did not receive a rendered red text pixel.", frameReceived.get(10, TimeUnit.SECONDS))
        } finally {
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    @Test
    fun hostPresenterDisplaysFrameFromTheIsolatedRendererProcess() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val presenter = RendererFramePresenter(
            initialGeneration = session.documentGeneration,
            initialViewportRevision = 1L,
            initialWidthPx = 160,
            initialHeightPx = 120,
        )
        val streamCompleted = CompletableFuture<StreamResult>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            manager.updateViewport(
                session,
                createControlEnvelope(
                    page = TEST_PAGE_ID,
                    generation = session.documentGeneration,
                    sequence = 2L,
                    type = RendererMessageType.UPDATE_VIEWPORT,
                    session = session.sessionId,
                ),
                widthPx = 160,
                heightPx = 120,
                deviceScale = 1f,
            )
            manager.setFrameCallback(session, presenter.callback)
            session.service.receiveStream(
                streamEnvelope(
                    sequence = 3L,
                    requestId = "abababababababababababababababab",
                    sessionId = session.sessionId,
                    generation = session.documentGeneration,
                ),
                pipe[0],
                1_048_576,
                30_000L,
                streamCallback(streamCompleted),
            )
            pipe[0].close()
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                output.write(
                    """<html><head><style>p { color: #ff0000; font-size: 20px; }</style></head><body><p>RAIN host presenter</p></body></html>"""
                        .toByteArray(Charsets.UTF_8)
                )
            }

            val streamResult = streamCompleted.get(40, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.COMPLETE, streamResult.status)
            val bitmap = withTimeout(10_000L) {
                presenter.frame.first { it != null }
            } ?: error("Host presenter did not publish a validated frame.")
            try {
                var foundRedPixel = false
                for (y in 0 until bitmap.height) {
                    for (x in 0 until bitmap.width) {
                        val pixel = bitmap.getPixel(x, y)
                        if (android.graphics.Color.red(pixel) > 150 &&
                            android.graphics.Color.green(pixel) < 100 &&
                            android.graphics.Color.blue(pixel) < 100
                        ) {
                            foundRedPixel = true
                            break
                        }
                    }
                    if (foundRedPixel) break
                }
                assertTrue("Host presenter did not display the Renderer pixel output.", foundRedPixel)
            } finally {
                presenter.releaseFrame(bitmap)
            }
        } finally {
            presenter.close()
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    @Test
    fun hostPresenterClosesAStalledFrameReadAtTheDeadline() = runBlocking {
        val presenter = RendererFramePresenter(
            initialGeneration = 3L,
            initialViewportRevision = 1L,
            initialWidthPx = 1,
            initialHeightPx = 1,
        )
        val pipe = ParcelFileDescriptor.createPipe()
        val rejectedPipe = ParcelFileDescriptor.createPipe()
        try {
            // Keep the writer descriptor open without sending bytes. On Android this
            // leaves the host-side PFD read blocked until the presenter's deadline closes it.
            presenter.callback.onFrameReady(
                RendererFrameHeader(
                    documentGeneration = 3L,
                    frameSequence = 1L,
                    viewportRevision = 1L,
                    width = 1,
                    height = 1,
                    strideBytes = 4,
                    pixelFormat = RendererPixelFormat.RGBA_8888,
                    byteCount = 4L,
                ),
                pipe[0],
            )

            // A second frame must be rejected immediately while one PFD read is active.
            presenter.callback.onFrameReady(
                RendererFrameHeader(
                    documentGeneration = 3L,
                    frameSequence = 2L,
                    viewportRevision = 1L,
                    width = 1,
                    height = 1,
                    strideBytes = 4,
                    pixelFormat = RendererPixelFormat.RGBA_8888,
                    byteCount = 4L,
                ),
                rejectedPipe[0],
            )
            assertFalse("Backpressure did not close the rejected frame descriptor.", rejectedPipe[0].fileDescriptor.valid())

            val timeoutError = withTimeout(7_000L) {
                presenter.frameError.first { it == "FrameReadTimeout" }
            }
            assertEquals("FrameReadTimeout", timeoutError)
        } finally {
            presenter.close()
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            runCatching { rejectedPipe[0].close() }
            runCatching { rejectedPipe[1].close() }
        }
    }

    @Test
    fun hostReceivesMonotonicViewportRevisionsFromRendererSession() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        try {
            val firstRevision = manager.updateViewport(
                session,
                createControlEnvelope(
                    page = TEST_PAGE_ID,
                    generation = session.documentGeneration,
                    sequence = 2L,
                    type = RendererMessageType.UPDATE_VIEWPORT,
                    session = session.sessionId,
                ),
                widthPx = 100,
                heightPx = 80,
                deviceScale = 1f,
            )
            val secondRevision = manager.updateViewport(
                session,
                createControlEnvelope(
                    page = TEST_PAGE_ID,
                    generation = session.documentGeneration,
                    sequence = 3L,
                    type = RendererMessageType.UPDATE_VIEWPORT,
                    session = session.sessionId,
                ),
                widthPx = 120,
                heightPx = 90,
                deviceScale = 1f,
            )

            assertEquals(1L, firstRevision)
            assertEquals(2L, secondRevision)
            assertEquals(2L, session.viewportRevision)
        } finally {
            manager.close(session)
        }
    }

    @Test
    fun rejectsUnsupportedResourceResponseInsteadOfReportingSuccess() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            session.service.receiveStream(
                streamEnvelope(
                    sequence = 2L,
                    requestId = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                    sessionId = session.sessionId,
                    generation = session.documentGeneration,
                ).copy(messageType = RendererMessageType.DELIVER_RESOURCE_RESPONSE),
                pipe[0],
                1024,
                5_000L,
                streamCallback(completed),
            )
            pipe[0].close()
            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.INVALID_REQUEST, result.status)
        } finally {
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    @Test
    fun documentWithoutViewportOrFrameCallbackCannotReportComplete() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            session.service.receiveStream(
                streamEnvelope(
                    sequence = 2L,
                    requestId = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                    sessionId = session.sessionId,
                    generation = session.documentGeneration,
                ),
                pipe[0],
                1024,
                5_000L,
                streamCallback(completed),
            )
            pipe[0].close()
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use {
                it.write("<html><body>not ready</body></html>".toByteArray(Charsets.UTF_8))
            }
            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.RENDER_ERROR, result.status)
        } finally {
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    @Test
    fun rejectsReplayedAndCrossPageEnvelopesOverBinder() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connected = CountDownLatch(1)
        val binderReference = AtomicReference<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binderReference.set(service)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        val instanceName = newInstanceName()
        assertTrue(
            context.bindIsolatedService(
                Intent(context, RendererService::class.java),
                Context.BIND_AUTO_CREATE,
                instanceName,
                context.mainExecutor,
                connection,
            )
        )

        try {
            assertTrue(connected.await(10, TimeUnit.SECONDS))
            val renderer = IRainRendererService.Stub.asInterface(requireNotNull(binderReference.get()))
            renderer.negotiateSession(createHelloEnvelope())

            val validMessage = createControlEnvelope(page = TEST_PAGE_ID, sequence = 2L)
            renderer.validateEnvelope(validMessage)

            assertThrowsRemote { renderer.validateEnvelope(validMessage) }
            assertThrowsRemote {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = "ffffffffffffffffffffffffffffffff",
                        sequence = 3L,
                    )
                )
            }
            assertThrowsRemote {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = TEST_PAGE_ID,
                        session = "ffffffffffffffffffffffffffffffff",
                        sequence = 3L,
                    )
                )
            }
            assertThrowsRemote {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = TEST_PAGE_ID,
                        generation = 1L,
                        sequence = 3L,
                    )
                )
            }
            assertThrowsRemote {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = TEST_PAGE_ID,
                        sequence = 3L,
                        type = RendererMessageType.PAGE_TITLE,
                    )
                )
            }

            renderer.validateEnvelope(createControlEnvelope(page = TEST_PAGE_ID, sequence = 3L))
        } finally {
            context.unbindService(connection)
        }
    }

    @Test
    fun bindsUniqueIsolatedInstanceAndNegotiatesProtocolV1() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connected = CountDownLatch(1)
        val binderReference = AtomicReference<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binderReference.set(service)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        val instanceName = newInstanceName()
        val bound = context.bindIsolatedService(
            Intent(context, RendererService::class.java),
            Context.BIND_AUTO_CREATE,
            instanceName,
            context.mainExecutor,
            connection,
        )

        assertTrue("Android rejected isolated Renderer binding.", bound)
        try {
            assertTrue("Isolated Renderer did not connect within the test deadline.", connected.await(10, TimeUnit.SECONDS))
            val remoteBinder = binderReference.get()
            assertNotNull("Renderer connected without an AIDL Binder.", remoteBinder)

            val renderer = IRainRendererService.Stub.asInterface(requireNotNull(remoteBinder))
            val protocolInfo = renderer.negotiateSession(createHelloEnvelope())

            assertEquals(RendererProtocolInfo.PROTOCOL_MAJOR, protocolInfo.protocolMajor)
            assertEquals(RendererProtocolInfo.PROTOCOL_MINOR, protocolInfo.protocolMinor)
            assertEquals(0L, protocolInfo.supportedFeatureBits)
            assertNotEquals(Process.myPid(), renderer.processId)
        } finally {
            context.unbindService(connection)
        }
    }

    @Test
    fun separateTopLevelTabsReceiveSeparateIsolatedProcesses() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val first = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val second = manager.bind("fedcba9876543210fedcba9876543210").get(15, TimeUnit.SECONDS)

        try {
            assertNotEquals(first.instanceName, second.instanceName)
            assertNotEquals(first.processId, second.processId)
            assertNotEquals(Process.myPid(), first.processId)
            assertNotEquals(Process.myPid(), second.processId)
        } finally {
            manager.close(second)
            manager.close(first)
        }
    }

    @Test
    fun malformedAndOversizedRawBinderParcelsAreRejectedWithoutKillingRenderer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connected = CountDownLatch(1)
        val binderReference = AtomicReference<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binderReference.set(service)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        assertTrue(
            context.bindIsolatedService(
                Intent(context, RendererService::class.java),
                Context.BIND_AUTO_CREATE,
                newInstanceName(),
                context.mainExecutor,
                connection,
            )
        )

        try {
            assertTrue(connected.await(10, TimeUnit.SECONDS))
            val binder = requireNotNull(binderReference.get())
            val renderer = IRainRendererService.Stub.asInterface(binder)
            renderer.negotiateSession(createHelloEnvelope())

            transactMalformedEnvelope(binder, oversized = false)
            transactMalformedEnvelope(binder, oversized = true)

            renderer.validateEnvelope(createControlEnvelope(page = TEST_PAGE_ID, sequence = 2L))
            assertNotEquals(Process.myPid(), renderer.processId)
        } finally {
            context.unbindService(connection)
        }
    }

    @Test
    fun binderDeathClosesPfdAndReconnectsWithNewSessionAndGeneration() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val first = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val streamStarted = CountDownLatch(1)
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            first.service.receiveStream(
                streamEnvelope(sequence = 2L, requestId = "77777777777777777777777777777777", sessionId = first.sessionId, generation = first.documentGeneration),
                pipe[0],
                64,
                30_000L,
                streamCallback(CompletableFuture(), streamStarted),
            )
            pipe[0].close()
            assertTrue("Renderer did not acquire the PFD stream.", streamStarted.await(10, TimeUnit.SECONDS))

            assertNotEquals(Process.myPid(), first.processId)
            runCatching { first.service.terminateForTesting() }
            first.deathSignal.get(10, TimeUnit.SECONDS)

            val output = ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])
            assertThrows(IOException::class.java) {
                output.write(byteArrayOf(9))
            }
            runCatching { output.close() }

            val recovered = manager.reconnect(first).get(15, TimeUnit.SECONDS)
            try {
                assertNotEquals(first.instanceName, recovered.instanceName)
                assertNotEquals(first.sessionId, recovered.sessionId)
                assertEquals(first.pageId, recovered.pageId)
                assertEquals(first.documentGeneration + 1L, recovered.documentGeneration)
                assertNotEquals(Process.myPid(), recovered.processId)
                assertTrue(recovered.processId > 0)
            } finally {
                manager.close(recovered)
            }
        } finally {
            runCatching { pipe[0].close() }
            runCatching { pipe[1].close() }
            manager.close(first)
        }
    }

    @Test
    fun pfdStreamCompletesAtEofAndReportsExactByteCount() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val frameReceived = CompletableFuture<Boolean>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            manager.updateViewport(
                session,
                createControlEnvelope(
                    page = TEST_PAGE_ID,
                    generation = session.documentGeneration,
                    sequence = 2L,
                    type = RendererMessageType.UPDATE_VIEWPORT,
                    session = session.sessionId,
                ),
                widthPx = 64,
                heightPx = 64,
                deviceScale = 1f,
            )
            manager.setFrameCallback(session, object : IRendererFrameCallback.Stub() {
                override fun onFrameReady(header: RendererFrameHeader, pixelStream: ParcelFileDescriptor) {
                    try {
                        val bitmap = RendererFrameTransport.readFrame(
                            header = header,
                            pixelStream = pixelStream,
                            expectedGeneration = session.documentGeneration,
                            maxWidth = 64,
                            maxHeight = 64,
                            expectedFrameSequence = 1L,
                            expectedViewportRevision = 1L,
                        )
                        bitmap.recycle()
                        frameReceived.complete(true)
                    } catch (failure: Exception) {
                        frameReceived.completeExceptionally(failure)
                    }
                }
            })
            session.service.receiveStream(
                streamEnvelope(sequence = 3L, requestId = "22222222222222222222222222222222", sessionId = session.sessionId, generation = session.documentGeneration),
                pipe[0],
                64,
                5_000L,
                streamCallback(completed),
            )
            pipe[0].close()
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use {
                it.write(byteArrayOf(1, 2, 3, 4, 5, 6))
            }

            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(6L, result.bytesRead)
            assertEquals(RendererStreamStatus.COMPLETE, result.status)
            assertTrue(frameReceived.get(10, TimeUnit.SECONDS))
        } finally {
            manager.close(session)
        }
    }

    @Test
    fun pfdStreamCancellationClosesReadDescriptorAndReportsCancelled() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val requestId = "33333333333333333333333333333333"
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            session.service.receiveStream(
                streamEnvelope(sequence = 2L, requestId = requestId, sessionId = session.sessionId, generation = session.documentGeneration),
                pipe[0],
                64,
                5_000L,
                streamCallback(completed),
            )
            pipe[0].close()
            session.service.cancelStream(
                createControlEnvelope(
                    page = TEST_PAGE_ID,
                    sequence = 3L,
                    requestId = requestId,
                    type = RendererMessageType.CANCEL_REQUEST,
                    session = session.sessionId,
                    generation = session.documentGeneration,
                )
            )

            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.CANCELLED, result.status)
            assertTrue(!pipe[0].fileDescriptor.valid())
        } finally {
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    @Test
    fun pfdStreamTimeoutClosesReadDescriptorAndReportsTimeout() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            session.service.receiveStream(
                streamEnvelope(sequence = 2L, requestId = "55555555555555555555555555555555", sessionId = session.sessionId, generation = session.documentGeneration),
                pipe[0],
                64,
                100L,
                streamCallback(completed),
            )
            pipe[0].close()
            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.TIMEOUT, result.status)
            assertTrue(!pipe[0].fileDescriptor.valid())
        } finally {
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    @Test
    fun pfdStreamExceedingByteBudgetReportsTooLarge() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            session.service.receiveStream(
                streamEnvelope(sequence = 2L, requestId = "66666666666666666666666666666666", sessionId = session.sessionId, generation = session.documentGeneration),
                pipe[0],
                4,
                5_000L,
                streamCallback(completed),
            )
            pipe[0].close()
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use {
                it.write(byteArrayOf(1, 2, 3, 4, 5))
            }
            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.TOO_LARGE, result.status)
        } finally {
            manager.close(session)
        }
    }

    @Test
    fun pfdReadFailureReportsIoErrorAndClosesDescriptor() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val temporaryFile = java.io.File.createTempFile("renderer-stream", ".tmp", context.cacheDir)
        val writeOnlyDescriptor = ParcelFileDescriptor.open(
            temporaryFile,
            ParcelFileDescriptor.MODE_WRITE_ONLY,
        )

        try {
            session.service.receiveStream(
                streamEnvelope(sequence = 2L, requestId = "88888888888888888888888888888888", sessionId = session.sessionId, generation = session.documentGeneration),
                writeOnlyDescriptor,
                64,
                5_000L,
                streamCallback(completed),
            )
            writeOnlyDescriptor.close()

            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.IO_ERROR, result.status)
            assertTrue(!writeOnlyDescriptor.fileDescriptor.valid())
        } finally {
            runCatching { writeOnlyDescriptor.close() }
            temporaryFile.delete()
            manager.close(session)
        }
    }

    @Test
    fun oversizedPfdStreamBudgetIsRejectedAndDescriptorIsClosed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = RendererProcessManager(context)
        val session = manager.bind(TEST_PAGE_ID).get(15, TimeUnit.SECONDS)
        val completed = CompletableFuture<StreamResult>()
        val pipe = ParcelFileDescriptor.createPipe()

        try {
            session.service.receiveStream(
                streamEnvelope(sequence = 2L, requestId = "44444444444444444444444444444444", sessionId = session.sessionId, generation = session.documentGeneration),
                pipe[0],
                RendererStreamStatus.MAX_STREAM_BYTES + 1,
                5_000L,
                streamCallback(completed),
            )
            pipe[0].close()
            val result = completed.get(10, TimeUnit.SECONDS)
            assertEquals(RendererStreamStatus.INVALID_REQUEST, result.status)
            assertTrue(!pipe[0].fileDescriptor.valid())
        } finally {
            runCatching { pipe[1].close() }
            manager.close(session)
        }
    }

    private fun transactMalformedEnvelope(binder: IBinder, oversized: Boolean) {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken("com.rain.browser.browser.engine.ipc.IRainRendererService")
            data.writeInt(1)
            data.writeInt(RendererProtocolEnvelope.PROTOCOL_MAJOR)
            if (oversized) {
                data.writeByteArray(ByteArray(RendererProtocolEnvelope.MAX_INLINE_CONTROL_BYTES + 1))
            }
            assertTrue(binder.transact(IBinder.FIRST_CALL_TRANSACTION + 1, data, reply, 0))
            try {
                reply.readException()
            } catch (_: Exception) {
                // Malformed input must be rejected by Binder, not crash the caller.
            }
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    private fun streamEnvelope(
        sequence: Long,
        requestId: String,
        sessionId: String,
        generation: Long,
    ) = createControlEnvelope(
        page = TEST_PAGE_ID,
        generation = generation,
        sequence = sequence,
        requestId = requestId,
        type = RendererMessageType.LOAD_DOCUMENT,
        session = sessionId,
    )

    private fun streamCallback(
        result: CompletableFuture<StreamResult>,
        started: CountDownLatch? = null,
    ) = object : IRendererStreamCallback.Stub() {
        override fun onStreamStarted(requestId: String?) {
            started?.countDown()
        }

        override fun onStreamComplete(requestId: String?, bytesRead: Long, status: Int) {
            result.complete(StreamResult(bytesRead, status))
        }
    }

    private fun assertThrowsRemote(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Expected remote protocol rejection.")
        } catch (_: android.os.RemoteException) {
            // Expected: the remote service rejects the invalid Binder transaction.
        } catch (_: IllegalArgumentException) {
            // Expected when the framework propagates service-side validation errors.
        }
    }

    private fun createHelloEnvelope(
        session: String = TEST_SESSION_ID,
        generation: Long = 0L,
    ) = RendererProtocolEnvelope(
        protocolMajor = RendererProtocolEnvelope.PROTOCOL_MAJOR,
        protocolMinor = RendererProtocolEnvelope.PROTOCOL_MINOR,
        sessionId = session,
        pageId = TEST_PAGE_ID,
        documentGeneration = generation,
        sequenceNumber = 1L,
        requestId = "11111111111111111111111111111111",
        messageType = RendererMessageType.HELLO,
    )

    private fun createControlEnvelope(
        page: String,
        generation: Long = 0L,
        sequence: Long,
        type: RendererMessageType = RendererMessageType.UPDATE_VIEWPORT,
        session: String = TEST_SESSION_ID,
        requestId: String = sequence.toString().padStart(32, '0'),
    ) = RendererProtocolEnvelope(
        protocolMajor = RendererProtocolEnvelope.PROTOCOL_MAJOR,
        protocolMinor = RendererProtocolEnvelope.PROTOCOL_MINOR,
        sessionId = session,
        pageId = page,
        documentGeneration = generation,
        sequenceNumber = sequence,
        requestId = requestId,
        messageType = type,
    )

    private fun newInstanceName() =
        "renderer_test_" + UUID.randomUUID().toString().replace("-", "")

    private data class StreamResult(val bytesRead: Long, val status: Int)

    private companion object {
        const val TEST_SESSION_ID = "0123456789abcdef0123456789abcdef"
        const val TEST_PAGE_ID = "abcdef0123456789abcdef0123456789"
    }
}
