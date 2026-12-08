package com.rain.browser.player

import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONTokener
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class OnlineVideoBridgeEnhancementTest {

    @Test
    fun detectsAndControlsVideoInSameOriginIframe() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="same" srcdoc="&lt;video id='frame-video' controls
                    src='https://media.example.invalid/frame.mp4'&gt;&lt;/video&gt;"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var frame = document.getElementById('same');
                    function inspect() {
                        var doc = frame && frame.contentDocument;
                        var video = doc && doc.querySelector('video');
                        if (!video || !video.dataset.rainPlayerId) {
                            setTimeout(inspect, 30);
                            return;
                        }
                        video.dispatchEvent(new Event('play'));
                        var id = video.dataset.rainPlayerId;
                        var encodedSource = window.__rainFindIframeVideoSource(id);
                        var source = encodedSource ? JSON.parse(encodedSource) : null;
                        var revision = String(Number(video.dataset.rainPlayerRevision) || 0);
                        var elementSource = video.currentSrc || video.src;
                        var paused = window.__rainNativePlayerPause(id, elementSource, revision);
                        window.__rainNativePlayerHide(id);
                        var hiddenVisibility = video.style.visibility;
                        window.__rainNativePlayerRestore(id, false, elementSource, revision);
                        window.__rainTestResult = JSON.stringify({
                            source: source,
                            paused: paused,
                            hiddenVisibility: hiddenVisibility,
                            restoredVisibility: video.style.visibility,
                            messages: window.__rainTestMessages
                        });
                    }
                    inspect();
                })();
            """.trimIndent()
        )

        val source = result.getJSONObject("source")
        assertEquals("https://media.example.invalid/frame.mp4", source.getString("source"))
        assertEquals("same-origin-iframe", source.getString("sourceKind"))
        assertTrue(result.getBoolean("paused"))
        assertEquals("hidden", result.getString("hiddenVisibility"))
        assertEquals("", result.getString("restoredVisibility"))
        val messages = result.getJSONArray("messages")
        assertTrue(messages.length() > 0)
        val active = messages.getJSONObject(0)
        assertEquals("iframe-active", active.getString("type"))
        assertEquals("", active.getString("src"))
        assertTrue(active.getBoolean("isIframe"))
    }

    @Test
    fun identifiesOpaqueCrossOriginIframeAsBlockedWithoutReadingItsContent() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="opaque" sandbox="allow-scripts" allowfullscreen
                    srcdoc="&lt;video controls src='https://media.example.invalid/cross.mp4'&gt;&lt;/video&gt;"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    function inspect() {
                        var encoded = window.__rainFindActiveIframeVideoSource();
                        if (!encoded) {
                            setTimeout(inspect, 30);
                            return;
                        }
                        var value = JSON.parse(encoded);
                        value.messages = window.__rainTestMessages;
                        window.__rainTestResult = JSON.stringify(value);
                    }
                    inspect();
                })();
            """.trimIndent()
        )

        assertEquals("cross-origin-blocked", result.getString("sourceKind"))
        assertEquals("", result.getString("source"))
        assertEquals(0, result.getJSONArray("messages").length())
    }

    @Test
    fun extractsOnlyKnownVideoJsPublicApiSource() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <div id="player" class="jwplayer">
                    <video id="video" controls src="blob:https://fixture.example.invalid/opaque"></video>
                  </div>
                  <script>
                    window.videojs = {
                      getPlayers: function () {
                        return {
                          fixture: {
                            el: function () { return document.getElementById('player'); },
                            currentSrc: function () { return 'https://media.example.invalid/adapter.mp4'; },
                            paused: function () { return false; }
                          }
                        };
                      }
                    };
                  </script>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    window.__rainTestResult = window.__rainQueryPlayerAdapterSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("https://media.example.invalid/adapter.mp4", result.getString("source"))
        assertEquals("videojs", result.getString("framework"))
        assertEquals("player-api", result.getString("sourceKind"))
    }

    @Test
    fun resolvesBlobOnlyWhenTiedToAnExactFetchResponseUrl() {
        val mediaUrl = "${BASE_URL}blob-video.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    fetch('/blob-video.mp4').then(function (response) {
                        return response.blob();
                    }).then(function (blob) {
                        video.src = URL.createObjectURL(blob);
                        window.__rainTestResult = window.__rainResolveBlobSource(
                            video.dataset.rainPlayerId
                        );
                    }).catch(function (error) {
                        window.__rainTestResult = JSON.stringify({ error: String(error) });
                    });
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals(mediaUrl, result.getString("source"))
        assertEquals("blob-fetch", result.getString("sourceKind"))
        assertTrue(result.getString("elementSource").startsWith("blob:"))
    }

    @Test
    fun doesNotMapFetchBlobResponsesFromPostRequests() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    fetch('/blob-post-response', { method: 'POST' }).then(function (response) {
                        return response.blob();
                    }).then(function (blob) {
                        video.src = URL.createObjectURL(blob);
                        window.__rainTestResult = window.__rainResolveBlobSource(video.dataset.rainPlayerId);
                    }).catch(function (error) {
                        window.__rainTestResult = JSON.stringify({ error: String(error) });
                    });
                })();
            """.trimIndent(),
            beforeBridgeScript = """
                window.fetch = function () {
                    return Promise.resolve(new Response(
                        new Blob([new Uint8Array([0, 0, 0, 0, 0, 0, 0, 0])], { type: 'video/mp4' }),
                        { status: 200 }
                    ));
                };
            """.trimIndent()
        )

        assertEquals("", result.getString("source"))
        assertEquals("opaque-blob", result.getString("sourceKind"))
    }

    @Test
    fun doesNotMapXhrBlobResponsesFromPostRequests() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var xhr = new XMLHttpRequest();
                    xhr.open('POST', '/xhr-post-response');
                    xhr.responseType = 'blob';
                    xhr.onload = function () {
                        video.src = URL.createObjectURL(xhr.response);
                        window.__rainTestResult = window.__rainResolveBlobSource(video.dataset.rainPlayerId);
                    };
                    xhr.onerror = function () {
                        window.__rainTestResult = JSON.stringify({ error: 'xhr_failed' });
                    };
                    xhr.send('request-body');
                })();
            """.trimIndent(),
            beforeBridgeScript = """
                window.XMLHttpRequest = class extends EventTarget {
                    constructor() {
                        super();
                        this.responseType = '';
                        this.response = null;
                        this.responseURL = '';
                        this.status = 0;
                        this.readyState = 0;
                        this.onload = null;
                        this.onerror = null;
                    }
                    open(method, url) {
                        this.__fixtureUrl = new URL(url, document.baseURI).toString();
                    }
                    send() {
                        var xhr = this;
                        setTimeout(function () {
                            xhr.status = 200;
                            xhr.readyState = 4;
                            xhr.responseURL = xhr.__fixtureUrl;
                            xhr.response = new Blob(
                                [new Uint8Array([0, 0, 0, 0, 0, 0, 0, 0])],
                                { type: 'video/mp4' }
                            );
                            xhr.dispatchEvent(new Event('load'));
                            if (typeof xhr.onload === 'function') xhr.onload();
                        }, 0);
                    }
                };
            """.trimIndent()
        )

        assertEquals("", result.getString("source"))
        assertEquals("opaque-blob", result.getString("sourceKind"))
    }

    @Test
    fun identifiesMediaSourceWithoutInventingAPlayableDirectUrl() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    if (!window.MediaSource) {
                        window.__rainTestResult = JSON.stringify({ available: false });
                        return;
                    }
                    var mediaSource = new MediaSource();
                    video.src = URL.createObjectURL(mediaSource);
                    window.__rainTestResult = window.__rainResolveBlobSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("mse", result.getString("sourceKind"))
        assertEquals("", result.getString("source"))
        assertFalse(result.getString("elementSource").isBlank())
    }

    @Test
    fun extractsOnlyKnownJwPlayerPublicApiSource() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <div id="player" class="jwplayer">
                    <video id="video" controls></video>
                  </div>
                  <script>
                    window.jwplayer = function () {
                      return {
                        getState: function () { return 'playing'; },
                        getPlaylistItem: function () {
                          return { file: 'https://media.example.invalid/jwplayer.mp4' };
                        }
                      };
                    };
                  </script>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    window.__rainTestResult = window.__rainQueryPlayerAdapterSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("https://media.example.invalid/jwplayer.mp4", result.getString("source"))
        assertEquals("jwplayer", result.getString("framework"))
        assertEquals("player-api", result.getString("sourceKind"))
    }

    @Test
    fun resolvesXhrBlobOnlyWhenTiedToItsExactResponseUrl() {
        val mediaUrl = "${BASE_URL}xhr-video.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var xhr = new XMLHttpRequest();
                    xhr.open('GET', '/xhr-video.mp4');
                    xhr.responseType = 'blob';
                    xhr.onload = function () {
                        video.src = URL.createObjectURL(xhr.response);
                        window.__rainTestResult = window.__rainResolveBlobSource(
                            video.dataset.rainPlayerId
                        );
                    };
                    xhr.onerror = function () {
                        window.__rainTestResult = JSON.stringify({ error: 'xhr_failed' });
                    };
                    xhr.send();
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals(mediaUrl, result.getString("source"))
        assertEquals("blob-fetch", result.getString("sourceKind"))
    }

    @Test
    fun extractsHlsJsManifestOnlyFromTheInstanceBoundToTheActiveVideo() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    window.hls = {
                        media: video,
                        url: 'https://media.example.invalid/live/master.m3u8'
                    };
                    window.__rainTestResult = window.__rainQueryPlayerAdapterSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("https://media.example.invalid/live/master.m3u8", result.getString("source"))
        assertEquals("hlsjs", result.getString("framework"))
        assertEquals("application/vnd.apple.mpegurl", result.getString("mimeType"))
        assertEquals("player-api", result.getString("sourceKind"))
    }

    @Test
    fun extractsShakaManifestOnlyWhenItsPublicMediaElementMatches() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    window.shakaPlayer = {
                        getMediaElement: function () { return video; },
                        getManifestUri: function () {
                            return 'https://media.example.invalid/shaka/master.m3u8';
                        }
                    };
                    window.__rainTestResult = window.__rainQueryPlayerAdapterSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("https://media.example.invalid/shaka/master.m3u8", result.getString("source"))
        assertEquals("shaka", result.getString("framework"))
        assertEquals("player-api", result.getString("sourceKind"))
    }

    @Test
    fun rejectsJwPlayerAmbiguousVariantListWithoutAnActiveFile() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <div class="jwplayer" id="player"><video id="video" controls></video></div>
                  <script>
                    window.jwplayer = function () {
                      return {
                        getState: function () { return 'playing'; },
                        getPlaylistItem: function () {
                          return { sources: [
                            { file: 'https://media.example.invalid/low.mp4' },
                            { file: 'https://media.example.invalid/high.mp4' }
                          ] };
                        }
                      };
                    };
                  </script>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    window.__rainTestResult = JSON.stringify({
                        value: window.__rainQueryPlayerAdapterSource(video.dataset.rainPlayerId)
                    });
                })();
            """.trimIndent()
        )

        assertEquals("null", result.getString("value"))
    }

    @Test
    fun revokingBlobObjectUrlRemovesItsSourceAssociation() {
        val mediaUrl = "${BASE_URL}blob-video.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    fetch('/blob-video.mp4').then(function (response) {
                        return response.blob();
                    }).then(function (blob) {
                        var objectUrl = URL.createObjectURL(blob);
                        video.src = objectUrl;
                        URL.revokeObjectURL(objectUrl);
                        window.__rainTestResult = window.__rainResolveBlobSource(
                            video.dataset.rainPlayerId
                        );
                    }).catch(function (error) {
                        window.__rainTestResult = JSON.stringify({ error: String(error) });
                    });
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals("", result.getString("source"))
        assertEquals("opaque-blob", result.getString("sourceKind"))
    }

    @Test
    fun mapsRelativeFetchBlobSourceInsideSameOriginIframe() {
        val mediaUrl = "${BASE_URL}iframe-blob-video.mp4"
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="player-frame" srcdoc="<video id='video' controls></video>"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var frame = document.getElementById('player-frame');
                    var frameWindow = frame.contentWindow;
                    var frameVideo = frame.contentDocument.getElementById('video');
                    frameWindow.fetch('iframe-blob-video.mp4').then(function (response) {
                        return response.blob();
                    }).then(function (blob) {
                        var objectUrl = frameWindow.URL.createObjectURL(blob);
                        frameVideo.src = objectUrl;
                        window.__rainTestResult = window.__rainResolveBlobSource(
                            frameVideo.dataset.rainPlayerId
                        );
                    }).catch(function (error) {
                        window.__rainTestResult = JSON.stringify({ error: String(error) });
                    });
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals(mediaUrl, result.getString("source"))
        assertEquals("blob-fetch", result.getString("sourceKind"))
    }

    @Test
    fun bridgeQueriesNeverFallBackToAnotherActiveVideoElement() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <video id="top-video" controls src="blob:https://fixture.example.invalid/top"></video>
                  <iframe id="same" srcdoc="&lt;video id='frame-video' controls src='https://media.example.invalid/frame.mp4'&gt;&lt;/video&gt;"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var topVideo = document.getElementById('top-video');
                    Object.defineProperty(topVideo, 'paused', { configurable: true, get: function () { return false; } });
                    window.videojs = {
                        getPlayers: function () {
                            return {
                                fixture: {
                                    el: function () { return topVideo; },
                                    currentSrc: function () { return 'https://media.example.invalid/adapter.mp4'; },
                                    paused: function () { return false; }
                                }
                            };
                        }
                    };
                    function inspectFrame() {
                        var frame = document.getElementById('same');
                        var frameVideo = frame && frame.contentDocument && frame.contentDocument.querySelector('video');
                        if (!frameVideo || !frameVideo.dataset.rainPlayerId) {
                            setTimeout(inspectFrame, 20);
                            return;
                        }
                        frameVideo.dispatchEvent(new Event('play'));
                        window.__rainTestResult = JSON.stringify({
                            active: window.__rainQueryActiveVideoSource('missing-video'),
                            adapter: window.__rainQueryPlayerAdapterSource('missing-video'),
                            blob: window.__rainResolveBlobSource('missing-video'),
                            iframe: window.__rainFindIframeVideoSource('missing-video'),
                            activeIframe: window.__rainFindActiveIframeVideoSource('missing-video')
                        });
                    }
                    inspectFrame();
                })();
            """.trimIndent()
        )

        assertTrue(result.isNull("active"))
        assertTrue(result.isNull("adapter"))
        assertTrue(result.isNull("blob"))
        assertTrue(result.isNull("iframe"))
        assertTrue(result.isNull("activeIframe"))
    }

    @Test
    fun incrementsMainDocumentVideoRevisionWhenVideoSrcAttributeChanges() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls src='initial.mp4'></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var before = Number(video.dataset.rainPlayerRevision) || 0;
                    video.setAttribute('src', 'changed.mp4');
                    video.load();
                    setTimeout(function () {
                        var encoded = window.__rainQueryActiveVideoSource(video.dataset.rainPlayerId);
                        var observation = encoded ? JSON.parse(encoded) : null;
                        window.__rainTestResult = JSON.stringify({
                            before: before,
                            after: observation ? Number(observation.sourceRevision) : before
                        });
                    }, 100);
                })();
            """.trimIndent()
        )

        assertTrue(result.getInt("after") > result.getInt("before"))
    }

    @Test
    fun incrementsMainDocumentVideoRevisionWhenChildSourceChanges() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <video id="video" controls>
                    <source id="source" src="initial.mp4" type="video/mp4">
                  </video>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var source = document.getElementById('source');
                    var before = Number(video.dataset.rainPlayerRevision) || 0;
                    source.setAttribute('src', 'changed.mp4');
                    setTimeout(function () {
                        var encoded = window.__rainQueryActiveVideoSource(video.dataset.rainPlayerId);
                        var observation = encoded ? JSON.parse(encoded) : null;
                        window.__rainTestResult = JSON.stringify({
                            before: before,
                            after: observation ? Number(observation.sourceRevision) : before
                        });
                    }, 100);
                })();
            """.trimIndent()
        )

        assertTrue(result.getInt("after") > result.getInt("before"))
    }

    private fun runFixture(
        html: String,
        setupScript: String,
        interceptedMediaUrl: String? = null,
        beforeBridgeScript: String? = null
    ): JSONObject {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val result = AtomicReference<String>()
        val completed = CountDownLatch(1)
        val webViewRef = AtomicReference<WebView>()
        val fixtureStarted = AtomicBoolean(false)
        val consoleMessages = CopyOnWriteArrayList<String>()
        val handler = Handler(Looper.getMainLooper())
        val poll = object : Runnable {
            override fun run() {
                val webView = webViewRef.get() ?: return
                webView.evaluateJavascript("window.__rainTestResult || null") { encoded ->
                    if (encoded != null && encoded != "null") {
                        result.set(encoded)
                        completed.countDown()
                    } else {
                        handler.postDelayed(this, 40L)
                    }
                }
            }
        }

        instrumentation.runOnMainSync {
            val webView = WebView(instrumentation.targetContext)
            webView.settings.javaScriptEnabled = true
            webView.settings.mediaPlaybackRequiresUserGesture = false
            webView.webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                    consoleMessages.add(
                        "${message.message()} (${message.sourceId()}:${message.lineNumber()})"
                    )
                    return true
                }
            }
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (request.url.toString() == interceptedMediaUrl) {
                        return WebResourceResponse(
                            "video/mp4",
                            "binary",
                            ByteArrayInputStream(byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0))
                        )
                    }
                    return null
                }

                override fun onPageFinished(view: WebView, url: String) {
                    if (!fixtureStarted.compareAndSet(false, true)) return
                    view.evaluateJavascript(
                        "window.__rainTestMessages = []; " +
                            "window.RainNativeBridge = { postMessage: function(value) { " +
                            "window.__rainTestMessages.push(JSON.parse(value)); } };",
                        null
                    ) {
                        view.evaluateJavascript(beforeBridgeScript ?: "void 0;", null) {
                            view.evaluateJavascript(OnlineVideoBridgeEnhancementScript.SCRIPT, null) {
                                view.evaluateJavascript(setupScript, null) {
                                    handler.postDelayed(poll, 40L)
                                }
                            }
                        }
                    }
                }
            }
            webViewRef.set(webView)
            webView.loadDataWithBaseURL(BASE_URL, html, "text/html", "UTF-8", null)
        }

        try {
            assertTrue(
                "Production video bridge fixture did not complete. JS console: " +
                    consoleMessages.joinToString(" | "),
                completed.await(10, TimeUnit.SECONDS)
            )
            val encoded = result.get() ?: throw AssertionError("No bridge result returned.")
            val decoded = JSONTokener(encoded).nextValue() as? String
                ?: throw AssertionError("Bridge returned an invalid JSON string.")
            return JSONObject(decoded)
        } finally {
            instrumentation.runOnMainSync {
                handler.removeCallbacks(poll)
                webViewRef.getAndSet(null)?.apply {
                    stopLoading()
                    webChromeClient = null
                    webViewClient = WebViewClient()
                    destroy()
                }
            }
        }
    }

    private companion object {
        const val BASE_URL = "https://fixture.example.invalid/"
    }

    @Test
    fun resolvesRelativeHlsJsManifestAgainstItsOwningIframeDocument() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="player-frame" srcdoc="<video id='video' controls></video>"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var frame = document.getElementById('player-frame');
                    function queryWhenReady() {
                        var frameWindow = frame.contentWindow;
                        var frameDocument = frame.contentDocument;
                        var video = frameDocument && frameDocument.getElementById('video');
                        if (!video || !video.dataset.rainPlayerId) {
                            setTimeout(queryWhenReady, 20);
                            return;
                        }
                        frameWindow.hls = {
                            media: video,
                            url: 'streams/master.m3u8'
                        };
                        window.__rainTestResult = window.__rainQueryPlayerAdapterSource(
                            video.dataset.rainPlayerId
                        );
                    }
                    queryWhenReady();
                })();
            """.trimIndent()
        )

        assertEquals("${BASE_URL}streams/master.m3u8", result.getString("source"))
        assertEquals("hlsjs", result.getString("framework"))
    }



    @Test
    fun detectsExtensionlessHlsSourceFromTheSelectedHtml5SourceType() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <video id="video" controls>
                    <source src="streams/live" type="application/vnd.apple.mpegurl">
                  </video>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    Object.defineProperty(video, 'currentSrc', {
                        configurable: true,
                        get: function () { return '$BASE_URL' + 'streams/live'; }
                    });
                    window.__rainTestResult = window.__rainQueryActiveVideoSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("${BASE_URL}streams/live", result.getString("source"))
        assertEquals("application/vnd.apple.mpegurl", result.getString("mimeType"))
        assertEquals("html5", result.getString("sourceKind"))
    }

    @Test
    fun reportsMimeTypeForTheActuallySelectedSourceNotTheFirstSource() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <video id="video" controls>
                    <source src="https://fixture.example.invalid/hls/stream" type="application/vnd.apple.mpegurl">
                    <source src="https://fixture.example.invalid/video.mp4" type="video/mp4">
                  </video>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    Object.defineProperty(video, 'currentSrc', {
                        configurable: true,
                        get: function () { return 'https://fixture.example.invalid/video.mp4'; }
                    });
                    window.__rainTestResult = window.__rainQueryActiveVideoSource(
                        video.dataset.rainPlayerId
                    );
                })();
            """.trimIndent()
        )

        assertEquals("video/mp4", result.getString("mimeType"))
        assertEquals("https://fixture.example.invalid/video.mp4", result.getString("source"))
    }


}
