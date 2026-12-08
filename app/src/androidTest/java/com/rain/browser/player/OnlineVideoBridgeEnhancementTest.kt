package com.rain.browser.player

import android.os.Handler
import android.os.Looper
import android.util.Log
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
    fun preservesConfigurableNativeXhrResponseGetterDescriptor() {
        val result = runFixture(
            html = "<!doctype html><html><body></body></html>",
            setupScript = """
                (function () {
                    var descriptor = Object.getOwnPropertyDescriptor(
                        XMLHttpRequest.prototype,
                        'response'
                    );
                    window.__rainTestResult = JSON.stringify({
                        hasGetter: !!descriptor && typeof descriptor.get === 'function',
                        configurable: !!descriptor && descriptor.configurable
                    });
                })();
            """.trimIndent()
        )

        assertTrue(result.getBoolean("hasGetter"))
        assertTrue(result.getBoolean("configurable"))
    }

    @Test
    fun resolvesXhrBlobWhenLoadListenerIsRegisteredBeforeSend() {
        val mediaUrl = "${BASE_URL}xhr-video.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var xhr = new XMLHttpRequest();
                    xhr.open('GET', '/xhr-video.mp4');
                    xhr.responseType = 'blob';
                    xhr.addEventListener('load', function () {
                        video.src = URL.createObjectURL(xhr.response);
                        window.__rainTestResult = window.__rainResolveBlobSource(
                            video.dataset.rainPlayerId
                        );
                    });
                    xhr.send();
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals(mediaUrl, result.getString("source"))
        assertEquals("blob-fetch", result.getString("sourceKind"))
    }

    @Test
    fun associatesEachXhrBlobOnlyWithItsOwnResponseUrl() {
        val firstUrl = "${BASE_URL}xhr-first.mp4"
        val secondUrl = "${BASE_URL}xhr-second.mp4"
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <video id="first" controls></video>
                  <video id="second" controls></video>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var firstVideo = document.getElementById('first');
                    var secondVideo = document.getElementById('second');
                    var firstXhr = new XMLHttpRequest();
                    firstXhr.open('GET', '/xhr-first.mp4');
                    firstXhr.responseType = 'blob';
                    firstXhr.onload = function () {
                        var firstBlob = firstXhr.response;
                        firstVideo.src = URL.createObjectURL(firstBlob);
                        var secondXhr = new XMLHttpRequest();
                        secondXhr.open('GET', '/xhr-second.mp4');
                        secondXhr.responseType = 'blob';
                        secondXhr.onload = function () {
                            var secondBlob = secondXhr.response;
                            secondVideo.src = URL.createObjectURL(secondBlob);
                            window.__rainTestResult = JSON.stringify({
                                first: JSON.parse(window.__rainResolveBlobSource(firstVideo.dataset.rainPlayerId)),
                                second: JSON.parse(window.__rainResolveBlobSource(secondVideo.dataset.rainPlayerId)),
                                distinctBlobs: firstBlob !== secondBlob
                            });
                        };
                        secondXhr.send();
                    };
                    firstXhr.send();
                })();
            """.trimIndent(),
            interceptedMediaUrls = setOf(firstUrl, secondUrl)
        )

        assertTrue(result.getBoolean("distinctBlobs"))
        assertEquals(firstUrl, result.getJSONObject("first").getString("source"))
        assertEquals(secondUrl, result.getJSONObject("second").getString("source"))
    }

    @Test
    fun doesNotFallbackToRequestUrlWhenXhrResponseUrlIsEmptyOrNonHttp() {
        val mediaUrl = "${BASE_URL}xhr-video.mp4"
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <video id="empty-url" controls></video>
                  <video id="non-http-url" controls></video>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var emptyVideo = document.getElementById('empty-url');
                    var emptyXhr = new XMLHttpRequest();
                    emptyXhr.open('GET', '/xhr-video.mp4');
                    emptyXhr.responseType = 'blob';
                    Object.defineProperty(emptyXhr, 'responseURL', {
                        configurable: true,
                        get: function () { return ''; }
                    });
                    emptyXhr.onload = function () {
                        emptyVideo.src = URL.createObjectURL(emptyXhr.response);
                        var emptyResult = JSON.parse(window.__rainResolveBlobSource(emptyVideo.dataset.rainPlayerId));
                        var nonHttpVideo = document.getElementById('non-http-url');
                        var nonHttpXhr = new XMLHttpRequest();
                        nonHttpXhr.open('GET', '/xhr-video.mp4');
                        nonHttpXhr.responseType = 'blob';
                        Object.defineProperty(nonHttpXhr, 'responseURL', {
                            configurable: true,
                            get: function () { return 'data:text/plain,not-an-http-response'; }
                        });
                        nonHttpXhr.onload = function () {
                            nonHttpVideo.src = URL.createObjectURL(nonHttpXhr.response);
                            var nonHttpResult = JSON.parse(window.__rainResolveBlobSource(nonHttpVideo.dataset.rainPlayerId));
                            window.__rainTestResult = JSON.stringify({
                                empty: emptyResult,
                                nonHttp: nonHttpResult
                            });
                        };
                        nonHttpXhr.send();
                    };
                    emptyXhr.send();
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals("", result.getJSONObject("empty").getString("source"))
        assertEquals("opaque-blob", result.getJSONObject("empty").getString("sourceKind"))
        assertEquals("", result.getJSONObject("nonHttp").getString("source"))
        assertEquals("opaque-blob", result.getJSONObject("nonHttp").getString("sourceKind"))
    }

    @Test
    fun doesNotAssociatePageCreatedBlobWithAnXhrResponseUrl() {
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var pageBlob = new Blob(
                        [new Uint8Array([0, 0, 0, 0, 0, 0, 0, 0])],
                        { type: 'video/mp4' }
                    );
                    video.src = URL.createObjectURL(pageBlob);
                    window.__rainTestResult = window.__rainResolveBlobSource(video.dataset.rainPlayerId);
                })();
            """.trimIndent()
        )

        assertEquals("", result.getString("source"))
        assertEquals("opaque-blob", result.getString("sourceKind"))
    }

    @Test
    fun doesNotAssociateNonBlobXhrResponseType() {
        val mediaUrl = "${BASE_URL}xhr-arraybuffer.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var xhr = new XMLHttpRequest();
                    xhr.open('GET', '/xhr-arraybuffer.mp4');
                    xhr.responseType = 'arraybuffer';
                    xhr.onload = function () {
                        var blob = new Blob([xhr.response], { type: 'video/mp4' });
                        video.src = URL.createObjectURL(blob);
                        window.__rainTestResult = window.__rainResolveBlobSource(video.dataset.rainPlayerId);
                    };
                    xhr.send();
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals("", result.getString("source"))
        assertEquals("opaque-blob", result.getString("sourceKind"))
    }

    @Test
    fun doesNotAssociateNativePostXhrBlobResponse() {
        val mediaUrl = "${BASE_URL}xhr-post-blob.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var xhr = new XMLHttpRequest();
                    xhr.open('POST', '/xhr-post-blob.mp4');
                    xhr.responseType = 'blob';
                    xhr.onload = function () {
                        video.src = URL.createObjectURL(xhr.response);
                        window.__rainTestResult = window.__rainResolveBlobSource(video.dataset.rainPlayerId);
                    };
                    xhr.send('request-body');
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertEquals("", result.getString("source"))
        assertEquals("opaque-blob", result.getString("sourceKind"))
    }

    @Test
    fun preservesXhrResponseIdentityAcrossRepeatedGetterReads() {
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
                        var firstRead = xhr.response;
                        var secondRead = xhr.response;
                        video.src = URL.createObjectURL(secondRead);
                        window.__rainTestResult = JSON.stringify({
                            sameBlob: firstRead === secondRead,
                            resolved: JSON.parse(window.__rainResolveBlobSource(video.dataset.rainPlayerId))
                        });
                    };
                    xhr.send();
                })();
            """.trimIndent(),
            interceptedMediaUrl = mediaUrl
        )

        assertTrue(result.getBoolean("sameBlob"))
        assertEquals(mediaUrl, result.getJSONObject("resolved").getString("source"))
    }

    @Test
    fun resolvesXhrBlobWhenLoadListenerIsRegisteredAfterSend() {
        val mediaUrl = "${BASE_URL}xhr-video.mp4"
        val result = runFixture(
            html = "<!doctype html><html><body><video id='video' controls></video></body></html>",
            setupScript = """
                (function () {
                    var video = document.getElementById('video');
                    var xhr = new XMLHttpRequest();
                    xhr.open('GET', '/xhr-video.mp4');
                    xhr.responseType = 'blob';
                    xhr.send();
                    xhr.addEventListener('load', function () {
                        video.src = URL.createObjectURL(xhr.response);
                        window.__rainTestResult = window.__rainResolveBlobSource(
                            video.dataset.rainPlayerId
                        );
                    });
                    xhr.addEventListener('error', function () {
                        window.__rainTestResult = JSON.stringify({ error: 'xhr_failed' });
                    });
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

    @Test
    fun detectsVideoInInheritedSameOriginAboutBlankIframe() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="about-blank"></iframe>
                  <script>
                    (function () {
                        var frame = document.getElementById('about-blank');
                        var video = frame.contentDocument.createElement('video');
                        video.id = 'about-blank-video';
                        video.src = 'https://media.example.invalid/about-blank.mp4';
                        frame.contentDocument.body.appendChild(video);
                    })();
                  </script>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var frame = document.getElementById('about-blank');
                    function inspect() {
                        var doc = frame && frame.contentDocument;
                        var video = doc && doc.getElementById('about-blank-video');
                        if (!video || !video.dataset.rainPlayerId) {
                            setTimeout(inspect, 30);
                            return;
                        }
                        var encoded = window.__rainFindIframeVideoSource(video.dataset.rainPlayerId);
                        window.__rainTestResult = JSON.stringify({
                            source: encoded ? JSON.parse(encoded).source : '',
                            childOrigin: frame.contentWindow.origin,
                            parentOrigin: window.origin
                        });
                    }
                    inspect();
                })();
            """.trimIndent()
        )

        assertEquals("https://media.example.invalid/about-blank.mp4", result.getString("source"))
        assertEquals(result.getString("parentOrigin"), result.getString("childOrigin"))
        assertTrue(result.getString("childOrigin") != "null")
    }

    @Test
    fun rejectsSandboxedSrcdocIframeWithoutAllowSameOrigin() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="sandboxed" sandbox="allow-scripts"
                    srcdoc="<video id='sandboxed-video' controls
                      src='https://media.example.invalid/sandboxed.mp4'></video>
                      <script>
                        setTimeout(function () {
                          var video = document.getElementById('sandboxed-video');
                          parent.postMessage({
                            type: 'sandboxed-srcdoc-result',
                            origin: window.origin,
                            playerId: video ? (video.dataset.rainPlayerId || '') : ''
                          }, '*');
                        }, 150);
                      </script>"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    window.addEventListener('message', function (event) {
                        if (event.data && event.data.type === 'sandboxed-srcdoc-result') {
                            window.__rainTestResult = JSON.stringify(event.data);
                        }
                    });
                })();
            """.trimIndent()
        )

        assertEquals("null", result.getString("origin"))
        assertEquals("", result.getString("playerId"))
    }

    @Test
    fun rejectsCrossOriginSrcIframeWithoutBridgeMessages() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="cross-origin" allowfullscreen
                    src="https://cross-origin.example.invalid/player.html"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    setTimeout(function () {
                        var encoded = window.__rainFindActiveIframeVideoSource();
                        window.__rainTestResult = JSON.stringify({
                            value: encoded ? JSON.parse(encoded) : null,
                            messages: window.__rainTestMessages
                        });
                    }, 250);
                })();
            """.trimIndent()
        )

        assertEquals("cross-origin-blocked", result.getJSONObject("value").getString("sourceKind"))
        assertEquals("", result.getJSONObject("value").getString("source"))
        assertEquals(0, result.getJSONArray("messages").length())
    }

    @Test
    fun rejectsDataIframeWithoutBridgeMessages() {
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="data-frame" allowfullscreen
                    src="data:text/html,%3Cvideo%20controls%20src%3D%27https%3A%2F%2Fmedia.example.invalid%2Fdata.mp4%27%3E%3C%2Fvideo%3E"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    setTimeout(function () {
                        var encoded = window.__rainFindActiveIframeVideoSource();
                        window.__rainTestResult = JSON.stringify({
                            value: encoded ? JSON.parse(encoded) : null,
                            messages: window.__rainTestMessages
                        });
                    }, 250);
                })();
            """.trimIndent()
        )

        assertEquals("cross-origin-blocked", result.getJSONObject("value").getString("sourceKind"))
        assertEquals("", result.getJSONObject("value").getString("source"))
        assertEquals(0, result.getJSONArray("messages").length())
    }

    @Test
    fun rejectsOpaqueParentOriginEvenWhenNestedFrameOriginIsAlsoOpaque() {
        val opaqueFrameUrl = "${BASE_URL}opaque-parent.html"
        val opaqueFrameHtml = """
            <!doctype html><html><body>
              <iframe id="nested" srcdoc="<video id='nested-video' controls
                src='https://media.example.invalid/nested.mp4'></video>"></iframe>
              <script>
                window.__rainOpaqueBridgeMessages = [];
                window.RainNativeBridge = {
                    postMessage: function (value) {
                        window.__rainOpaqueBridgeMessages.push(JSON.parse(value));
                    }
                };
              </script>
              <script>${OnlineVideoBridgeEnhancementScript.SCRIPT}</script>
              <script>
                setTimeout(function () {
                    var nested = document.getElementById('nested');
                    var child = nested && nested.contentDocument;
                    var video = child && child.getElementById('nested-video');
                    if (video) video.dispatchEvent(new Event('play'));
                    setTimeout(function () {
                        parent.postMessage({
                            type: 'opaque-parent-result',
                            parentOrigin: window.origin,
                            childOrigin: nested && nested.contentWindow
                                ? nested.contentWindow.origin : '',
                            playerId: video ? (video.dataset.rainPlayerId || '') : '',
                            messages: window.__rainOpaqueBridgeMessages
                        }, '*');
                    }, 50);
                }, 150);
              </script>
            </body></html>
        """.trimIndent()
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="opaque-parent" sandbox="allow-scripts"
                    src="opaque-parent.html"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    window.addEventListener('message', function (event) {
                        if (event.data && event.data.type === 'opaque-parent-result') {
                            window.__rainTestResult = JSON.stringify(event.data);
                        }
                    });
                })();
            """.trimIndent(),
            interceptedOpaqueFrameUrl = opaqueFrameUrl,
            opaqueFrameHtml = opaqueFrameHtml
        )

        assertEquals("null", result.getString("parentOrigin"))
        assertEquals("null", result.getString("childOrigin"))
        assertEquals("", result.getString("playerId"))
        assertEquals(0, result.getJSONArray("messages").length())
    }

    @Test
    fun detectsVideoInSameOriginSrcIframe() {
        val frameUrl = "${BASE_URL}same-origin-frame.html"
        val result = runFixture(
            html = """
                <!doctype html><html><body>
                  <iframe id="same-src" src="same-origin-frame.html"></iframe>
                </body></html>
            """.trimIndent(),
            setupScript = """
                (function () {
                    var frame = document.getElementById('same-src');
                    function inspect() {
                        try {
                            var child = frame.contentDocument;
                            var video = child && child.getElementById('frame-video');
                            if (!video || !video.dataset.rainPlayerId) {
                                setTimeout(inspect, 50);
                                return;
                            }
                            var encoded = window.__rainQueryActiveVideoSource(video.dataset.rainPlayerId);
                            window.__rainTestResult = JSON.stringify({
                                playerId: video.dataset.rainPlayerId,
                                source: encoded ? JSON.parse(encoded).source : null
                            });
                        } catch (error) {
                            window.__rainTestResult = JSON.stringify({ error: String(error) });
                        }
                    }
                    inspect();
                })();
            """.trimIndent(),
            interceptedFrameUrl = frameUrl
        )
        assertTrue(result.getString("playerId").isNotBlank())
        assertEquals("https://media.example.invalid/src-frame.mp4", result.getString("source"))
    }

    private fun runFixture(
        html: String,
        setupScript: String,
        interceptedMediaUrl: String? = null,
        interceptedMediaUrls: Set<String> = emptySet(),
        interceptedFrameUrl: String? = null,
        interceptedOpaqueFrameUrl: String? = null,
        opaqueFrameHtml: String? = null,
        beforeBridgeScript: String? = null
    ): JSONObject {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val result = AtomicReference<String>()
        val completed = CountDownLatch(1)
        val webViewRef = AtomicReference<WebView>()
        val fixtureStarted = AtomicBoolean(false)
        val consoleMessages = CopyOnWriteArrayList<String>()
        val diagnosticEvents = CopyOnWriteArrayList<String>()
        val latestFixtureSnapshot = AtomicReference<String>()
        val fixtureReady = AtomicBoolean(false)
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
                    val entry =
                        "${message.message()} (${message.sourceId()}:${message.lineNumber()})"
                    consoleMessages.add(entry)
                    if (message.message().startsWith("[RAIN_FIXTURE]")) {
                        diagnosticEvents.add("console: $entry")
                    }
                    return true
                }
            }
            webView.webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    val event = "page-started url=$url"
                    diagnosticEvents.add(event)
                    Log.i(DIAGNOSTIC_TAG, event)
                }

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (request.url.toString() == interceptedMediaUrl ||
                        request.url.toString() in interceptedMediaUrls
                    ) {
                        return WebResourceResponse(
                            "video/mp4",
                            "binary",
                            ByteArrayInputStream(byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0))
                        )
                    }
                    if (request.url.toString() == interceptedFrameUrl) {
                        return WebResourceResponse(
                            "text/html",
                            "UTF-8",
                            ByteArrayInputStream(SAME_ORIGIN_FRAME_HTML.toByteArray(Charsets.UTF_8))
                        )
                    }
                    if (request.url.toString() == interceptedOpaqueFrameUrl && opaqueFrameHtml != null) {
                        return WebResourceResponse(
                            "text/html",
                            "UTF-8",
                            ByteArrayInputStream(opaqueFrameHtml.toByteArray(Charsets.UTF_8))
                        )
                    }
                    return null
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: android.webkit.WebResourceError
                ) {
                    val event =
                        "resource-error url=${request.url} code=${error.errorCode} description=${error.description}"
                    diagnosticEvents.add(event)
                    Log.w(DIAGNOSTIC_TAG, event)
                }

                override fun onReceivedHttpError(
                    view: WebView,
                    request: WebResourceRequest,
                    errorResponse: WebResourceResponse
                ) {
                    val event =
                        "http-error url=${request.url} status=${errorResponse.statusCode} reason=${errorResponse.reasonPhrase}"
                    diagnosticEvents.add(event)
                    Log.w(DIAGNOSTIC_TAG, event)
                }

                override fun onRenderProcessGone(
                    view: WebView,
                    detail: android.webkit.RenderProcessGoneDetail
                ): Boolean {
                    val event =
                        "render-process-gone didCrash=${detail.didCrash()} priority=${detail.rendererPriorityAtExit()}"
                    diagnosticEvents.add(event)
                    Log.e(DIAGNOSTIC_TAG, event)
                    return false
                }

                override fun onPageFinished(view: WebView, url: String) {
                    if (!fixtureStarted.compareAndSet(false, true)) return
                    val pageEvent = "page-finished url=$url"
                    diagnosticEvents.add(pageEvent)
                    Log.i(DIAGNOSTIC_TAG, pageEvent)
                    view.evaluateJavascript(FIXTURE_DIAGNOSTICS_SCRIPT) { snapshot ->
                        latestFixtureSnapshot.set(snapshot)
                        fixtureReady.set(snapshot != null && snapshot != "null")
                        val event = "fixture-ready=${fixtureReady.get()} snapshot=$snapshot"
                        diagnosticEvents.add(event)
                        Log.i(DIAGNOSTIC_TAG, event)
                        view.evaluateJavascript(
                            "window.__rainTestMessages = []; " +
                                "window.RainNativeBridge = { postMessage: function(value) { " +
                                "window.__rainTestMessages.push(JSON.parse(value)); } };"
                        ) {
                            view.evaluateJavascript(beforeBridgeScript ?: "void 0;") {
                                view.evaluateJavascript(OnlineVideoBridgeEnhancementScript.SCRIPT) {
                                    view.evaluateJavascript(setupScript) {
                                        handler.postDelayed(poll, 40L)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            webViewRef.set(webView)
            val instrumentedHtml = html.replaceFirst(
                Regex("(?i)<body[^>]*>"),
                "$0" + IFRAME_CAPTURE_SCRIPT
            )
            webView.loadDataWithBaseURL(BASE_URL, instrumentedHtml, "text/html", "UTF-8", null)
        }

        try {
            val didComplete = completed.await(10, TimeUnit.SECONDS)
            if (!didComplete) {
                throw AssertionError(
                    "Production video bridge fixture did not complete. " +
                        "fixtureReady=${fixtureReady.get()}, " +
                        "snapshot=${latestFixtureSnapshot.get() ?: "<none>"}, " +
                        "JS console=${consoleMessages.joinToString(" | ")}, " +
                        "events=${diagnosticEvents.joinToString(" || ")}"
                )
            }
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
        const val DIAGNOSTIC_TAG = "RainVideoBridgeTest"
        const val SAME_ORIGIN_FRAME_HTML =
            "<!doctype html><html><body><video id='frame-video' controls " +
                "src='https://media.example.invalid/src-frame.mp4'></video></body></html>"

        val IFRAME_CAPTURE_SCRIPT = """
            <script>
                (function () {
                    document.addEventListener('load', function (event) {
                        var target = event.target;
                        if (target && String(target.tagName).toLowerCase() === 'iframe') {
                            console.info('[RAIN_FIXTURE] early-iframe-load id=' +
                                String(target.id || '') + ' src=' +
                                String(target.getAttribute('src') || '') +
                                ' parentOrigin=' + String(window.origin));
                        }
                    }, true);
                    window.addEventListener('error', function (event) {
                        console.error('[RAIN_FIXTURE] early-window-error ' + String(event.message || 'unknown'));
                    });
                    window.addEventListener('unhandledrejection', function (event) {
                        console.error('[RAIN_FIXTURE] early-unhandled-rejection ' + String(event.reason || 'unknown'));
                    });
                })();
            </script>
        """.trimIndent()

        val FIXTURE_DIAGNOSTICS_SCRIPT = """
            (function () {
                function snapshot() {
                    var frames = Array.prototype.map.call(
                        document.querySelectorAll('iframe'),
                        function (frame) {
                            var item = {
                                id: frame.id || '',
                                src: frame.getAttribute('src') || '',
                                sandbox: frame.getAttribute('sandbox') || '',
                                contentDocumentAccessible: false,
                                documentReadyState: null,
                                documentOrigin: null,
                                defaultViewOrigin: null,
                                parentWindowOrigin: window.origin,
                                parentLocationOrigin: window.location.origin,
                                prodPredicate: false,
                                playerCount: 0,
                                playerIds: [],
                                childWindowOrigin: null
                            };
                            try {
                                var child = frame.contentDocument;
                                var childWindow = frame.contentWindow;
                                item.contentDocumentAccessible = !!child;
                                item.documentReadyState = child ? child.readyState : null;
                                item.documentOrigin = child ? child.location.origin : null;
                                item.defaultViewOrigin = child && child.defaultView ? child.defaultView.origin : null;
                                item.childWindowOrigin = childWindow ? childWindow.origin : null;
                                item.prodPredicate = !!child && child.location.origin === window.location.origin;
                                var videos = child ? child.querySelectorAll('video') : [];
                                item.playerCount = videos.length;
                                item.playerIds = Array.prototype.map.call(videos, function (video) {
                                    return video.dataset.rainPlayerId || '';
                                });
                            } catch (error) {
                                item.accessError = String(error);
                            }
                            return item;
                        }
                    );
                    return JSON.stringify({
                        readyState: document.readyState,
                        origin: location.origin,
                        href: location.href,
                        iframeCount: frames.length,
                        iframes: frames
                    });
                }

                Array.prototype.forEach.call(
                    document.querySelectorAll('iframe'),
                    function (frame) {
                        frame.addEventListener('load', function () {
                            console.info('[RAIN_FIXTURE] iframe-load ' + snapshot());
                        });
                    }
                );

                window.addEventListener('error', function (event) {
                    console.error('[RAIN_FIXTURE] window-error ' + String(event.message || event.error || 'unknown'));
                });
                window.addEventListener('unhandledrejection', function (event) {
                    console.error('[RAIN_FIXTURE] unhandled-rejection ' + String(event.reason || 'unknown'));
                });
                var sampleCount = 0;
                var sampler = window.setInterval(function () {
                    sampleCount += 1;
                    console.info('[RAIN_FIXTURE] iframe-sample-' + sampleCount + ' ' + snapshot());
                    if (sampleCount >= 40) window.clearInterval(sampler);
                }, 250);
                console.info('[RAIN_FIXTURE] ready ' + snapshot());
                return snapshot();
            })();
        """.trimIndent()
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
