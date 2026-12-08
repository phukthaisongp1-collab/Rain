package com.rain.browser.player

/**
 * Passive same-origin iframe, player-adapter and Blob-source bridge extensions.
 *
 * The script never reads cross-origin documents, injects into cross-origin
 * frames, reads cookies/headers, or extracts MediaSource buffers.
 */
internal object OnlineVideoBridgeEnhancementScript {
    val SCRIPT = """
        (function () {
            'use strict';
            if (window.__rainVideoBridgeEnhancementInstalled) return;
            if (location.protocol !== 'https:' || !window.RainNativeBridge ||
                !window.RainNativeBridge.postMessage) return;

            window.__rainVideoBridgeEnhancementInstalled = true;

            var videoById = new Map();
            var observedDocuments = new WeakSet();
            var observedBlobViews = new WeakSet();
            var observedFrames = new WeakSet();
            var previousStyles = new WeakMap();
            var activeIframeVideo = null;
            var blobSourceByBlob = new WeakMap();
            var blobSourceByUrl = new Map();
            var mediaSourceByUrl = new Map();
            var MAX_TRACKED_OBJECT_URLS = 128;
            var sequence = 0;

            function isHttpUrl(value, baseUrl) {
                if (typeof value !== 'string' || !value.trim()) return false;
                try {
                    var parsed = new URL(value, baseUrl || document.baseURI);
                    return (parsed.protocol === 'http:' || parsed.protocol === 'https:') &&
                        !!parsed.hostname && !parsed.username && !parsed.password;
                } catch (error) {
                    return false;
                }
            }

            function currentSource(video) {
                return video ? (video.currentSrc || video.src || '') : '';
            }

            function revision(video) {
                return Number(video && video.dataset && video.dataset.rainPlayerRevision) || 0;
            }

            function bumpRevision(video) {
                if (video && video.dataset) {
                    video.dataset.rainPlayerRevision = String(revision(video) + 1);
                }
            }

            function setBoundedUrlMapping(map, key, value) {
                if (!map.has(key) && map.size >= MAX_TRACKED_OBJECT_URLS) {
                    var oldest = map.keys().next();
                    if (!oldest.done) map.delete(oldest.value);
                }
                map.set(key, value);
            }

            function pruneDetachedVideos() {
                videoById.forEach(function (video, id) {
                    if (!video || !video.isConnected) videoById.delete(id);
                });
                if (activeIframeVideo && !activeIframeVideo.isConnected) activeIframeVideo = null;
            }

            function videoId(video) {
                if (!video.dataset.rainPlayerId) {
                    sequence += 1;
                    video.dataset.rainPlayerId = 'rain-video-frame-' + sequence + '-' +
                        Math.random().toString(36).slice(2, 8);
                }
                if (!video.dataset.rainPlayerRevision) video.dataset.rainPlayerRevision = '0';
                videoById.set(video.dataset.rainPlayerId, video);
                return video.dataset.rainPlayerId;
            }

            function mimeType(video) {
                var activeSource = video.currentSrc || video.src || '';
                var sources = video.querySelectorAll('source[src]');
                for (var i = 0; i < sources.length; i++) {
                    var source = sources[i];
                    if (activeSource && source.src === activeSource) {
                        return source.getAttribute('type') || video.getAttribute('type') || '';
                    }
                }
                if (sources.length === 1) {
                    return sources[0].getAttribute('type') || video.getAttribute('type') || '';
                }
                return video.getAttribute('type') || '';
            }

            function isSameOriginDocument(doc) {
                try {
                    var childWindow = doc && doc.defaultView;
                    var childOrigin = childWindow && childWindow.origin;
                    var parentOrigin = window.origin;
                    return typeof childOrigin === 'string' &&
                        childOrigin !== 'null' &&
                        typeof parentOrigin === 'string' &&
                        parentOrigin !== 'null' &&
                        childOrigin === parentOrigin;
                } catch (error) {
                    return false;
                }
            }

            function isIframeDocument(doc) {
                return !!doc && doc !== document;
            }

            function findVideo(id) {
                if (id && videoById.has(id)) {
                    var known = videoById.get(id);
                    if (known && known.isConnected) return known;
                    videoById.delete(id);
                }
                if (id) {
                    var topVideo = Array.prototype.find.call(
                        document.querySelectorAll('video'),
                        function (item) { return item.dataset.rainPlayerId === id; }
                    );
                    if (topVideo) return topVideo;
                }
                if (activeIframeVideo && activeIframeVideo.isConnected &&
                    (!id || activeIframeVideo.dataset.rainPlayerId === id)) {
                    return activeIframeVideo;
                }
                return null;
            }

            function findActiveVideo(doc) {
                if (!doc) return null;
                var videos = Array.prototype.slice.call(doc.querySelectorAll('video'));
                return videos.find(function (video) {
                    return !video.paused && !video.ended && !!currentSource(video);
                }) || videos.find(function (video) {
                    return !video.paused && !video.ended;
                }) || null;
            }

            function sendIframeActive(video) {
                if (!video || !video.ownerDocument ||
                    !isIframeDocument(video.ownerDocument) ||
                    !isSameOriginDocument(video.ownerDocument)) return;
                activeIframeVideo = video;
                var id = videoId(video);
                window.RainNativeBridge.postMessage(JSON.stringify({
                    type: 'iframe-active',
                    id: id,
                    src: '',
                    mimeType: mimeType(video),
                    currentTime: Number(video.currentTime) || 0,
                    sourceRevision: revision(video),
                    isIframe: true,
                    frameOrigin: video.ownerDocument.location.origin
                }));
            }

            function sendSourceEmptyActive(video) {
                if (!video || video.ownerDocument !== document || currentSource(video)) return;
                window.RainNativeBridge.postMessage(JSON.stringify({
                    type: 'active',
                    id: videoId(video),
                    src: '',
                    mimeType: mimeType(video),
                    currentTime: Number(video.currentTime) || 0,
                    sourceRevision: revision(video),
                    isIframe: false
                }));
            }

            function observeVideo(video, isIframe) {
                if (!video || String(video.tagName).toLowerCase() !== 'video') return;
                videoId(video);
                if (isIframe && !video.paused) sendIframeActive(video);
                if (!isIframe && !currentSource(video) && !video.paused) {
                    sendSourceEmptyActive(video);
                }
            }

            function attachFrame(frame) {
                if (!frame || observedFrames.has(frame)) return;
                observedFrames.add(frame);
                frame.addEventListener('load', function () {
                    attachFrameDocument(frame);
                }, true);
                attachFrameDocument(frame);
            }

            function attachFrameDocument(frame) {
                try {
                    var child = frame.contentDocument;
                    if (!isSameOriginDocument(child)) return;
                    attachDocument(child, true);
                } catch (error) {
                    // Cross-origin frame documents remain inaccessible by design.
                }
            }

            function inspectAddedNode(node, isIframe) {
                if (!node || node.nodeType !== 1) return;
                if (String(node.tagName).toLowerCase() === 'video') observeVideo(node, isIframe);
                if (node.querySelectorAll) {
                    node.querySelectorAll('video').forEach(function (video) {
                        observeVideo(video, isIframe);
                    });
                    node.querySelectorAll('iframe').forEach(attachFrame);
                }
                if (String(node.tagName).toLowerCase() === 'iframe') attachFrame(node);
            }

            function attachDocument(doc, isIframe) {
                if (!doc || observedDocuments.has(doc) || !isSameOriginDocument(doc)) return;
                observedDocuments.add(doc);
                if (doc.defaultView) installBlobTracking(doc.defaultView);

                function onMediaEvent(event) {
                    var video = event.target;
                    if (!video || String(video.tagName).toLowerCase() !== 'video') return;
                    if (event.type === 'loadstart' || event.type === 'emptied' ||
                        event.type === 'ended') bumpRevision(video);
                    if (isIframe) {
                        if (!video.paused || event.type === 'play' || event.type === 'playing') {
                            sendIframeActive(video);
                        }
                    } else if (!currentSource(video) && !video.paused) {
                        sendSourceEmptyActive(video);
                    }
                }

                ['play', 'playing', 'loadedmetadata', 'loadstart', 'emptied', 'ended']
                    .forEach(function (name) {
                        doc.addEventListener(name, onMediaEvent, true);
                    });

                var observer = new MutationObserver(function (records) {
                    pruneDetachedVideos();
                    records.forEach(function (record) {
                        if (record.type === 'childList') {
                            record.addedNodes.forEach(function (node) {
                                inspectAddedNode(node, isIframe);
                            });
                            var childListTarget = record.target;
                            if (childListTarget && String(childListTarget.tagName).toLowerCase() === 'video') {
                                var changedSourceNode = Array.prototype.some.call(
                                    record.addedNodes,
                                    function (node) {
                                        return node && node.nodeType === 1 &&
                                            (String(node.tagName).toLowerCase() === 'source' ||
                                                (node.querySelector && node.querySelector('source')));
                                    }
                                ) || Array.prototype.some.call(
                                    record.removedNodes,
                                    function (node) {
                                        return node && node.nodeType === 1 &&
                                            (String(node.tagName).toLowerCase() === 'source' ||
                                                (node.querySelector && node.querySelector('source')));
                                    }
                                );
                                if (changedSourceNode) bumpRevision(childListTarget);
                            }
                            return;
                        }
                        var target = record.target;
                        if (target && String(target.tagName).toLowerCase() === 'video') {
                            bumpRevision(target);
                            if (isIframe) sendIframeActive(target);
                            else sendSourceEmptyActive(target);
                        } else if (target && String(target.tagName).toLowerCase() === 'source') {
                            var owningVideo = target.parentElement && target.parentElement.closest('video');
                            if (owningVideo) bumpRevision(owningVideo);
                        } else if (target && String(target.tagName).toLowerCase() === 'iframe') {
                            attachFrame(target);
                        }
                    });
                });
                observer.observe(doc.documentElement || doc, {
                    childList: true,
                    subtree: true,
                    attributes: true,
                    attributeFilter: ['src']
                });

                doc.querySelectorAll('video').forEach(function (video) {
                    observeVideo(video, isIframe);
                });
                doc.querySelectorAll('iframe').forEach(attachFrame);
            }

            function frameAdjustedRect(video) {
                var rect = video.getBoundingClientRect();
                var left = rect.left;
                var top = rect.top;
                var view = video.ownerDocument.defaultView;
                while (view && view !== window) {
                    var frame = view.frameElement;
                    if (!frame) break;
                    var frameRect = frame.getBoundingClientRect();
                    left += frameRect.left;
                    top += frameRect.top;
                    view = view.parent;
                }
                return { left: left, top: top, width: rect.width, height: rect.height };
            }

            window.__rainNativePlayerPause = function (id, expectedSource, expectedRevision) {
                var video = findVideo(id);
                if (!video) return false;
                var current = currentSource(video);
                if (expectedSource && current !== expectedSource) return false;
                if (expectedRevision !== undefined && expectedRevision !== null &&
                    String(revision(video)) !== String(expectedRevision)) return false;
                video.pause();
                return true;
            };

            window.__rainNativePlayerResume = function (id, expectedSource, expectedRevision) {
                var video = findVideo(id);
                if (!video) return;
                var current = currentSource(video);
                if (expectedSource && current !== expectedSource) return;
                if (expectedRevision !== undefined && expectedRevision !== null &&
                    String(revision(video)) !== String(expectedRevision)) return;
                video.play().catch(function () {});
            };

            window.__rainNativePlayerHide = function (id) {
                var video = findVideo(id);
                if (!video) return;
                if (!previousStyles.has(video)) {
                    previousStyles.set(video, {
                        visibility: video.style.visibility || '',
                        pointerEvents: video.style.pointerEvents || ''
                    });
                }
                video.pause();
                video.style.visibility = 'hidden';
                video.style.pointerEvents = 'none';
            };

            window.__rainNativePlayerRestore = function (
                id, resume, expectedSource, expectedRevision
            ) {
                var video = findVideo(id);
                if (!video) return;
                var styles = previousStyles.get(video);
                if (styles) {
                    video.style.visibility = styles.visibility;
                    video.style.pointerEvents = styles.pointerEvents;
                    previousStyles.delete(video);
                } else {
                    video.style.visibility = '';
                    video.style.pointerEvents = '';
                }
                var current = currentSource(video);
                var sameSource = !expectedSource || current === expectedSource;
                var sameRevision = expectedRevision === undefined || expectedRevision === null ||
                    String(revision(video)) === String(expectedRevision);
                if (resume && sameSource && sameRevision) video.play().catch(function () {});
            };

            window.__rainQueryActiveVideoSource = function (id) {
                var video = findVideo(id);
                if (!video) return null;
                return JSON.stringify({
                    source: currentSource(video),
                    elementSource: currentSource(video),
                    mimeType: mimeType(video),
                    sourceKind: 'html5',
                    elementId: videoId(video),
                    sourceRevision: String(revision(video))
                });
            };

            window.__rainFindIframeVideoSource = function (id) {
                var video = findVideo(id);
                if (!video || !isIframeDocument(video.ownerDocument) ||
                    !isSameOriginDocument(video.ownerDocument)) return null;
                return JSON.stringify({
                    source: currentSource(video),
                    elementSource: currentSource(video),
                    mimeType: mimeType(video),
                    sourceKind: 'same-origin-iframe',
                    elementId: videoId(video),
                    sourceRevision: String(revision(video))
                });
            };

            window.__rainFindActiveIframeVideoSource = function (id) {
                if (activeIframeVideo && activeIframeVideo.isConnected &&
                    isSameOriginDocument(activeIframeVideo.ownerDocument) &&
                    (!id || activeIframeVideo.dataset.rainPlayerId === id)) {
                    return window.__rainFindIframeVideoSource(activeIframeVideo.dataset.rainPlayerId);
                }
                var frames = Array.prototype.slice.call(document.querySelectorAll('iframe'));
                var crossOriginFrameCandidate = false;
                for (var i = 0; i < frames.length; i++) {
                    try {
                        var child = frames[i].contentDocument;
                        if (!isSameOriginDocument(child)) {
                            var frameAllowsFullscreen = frames[i].hasAttribute('allowfullscreen') ||
                                /(?:^|;\s*)fullscreen(?:\s|;|$)/i.test(
                                    frames[i].getAttribute('allow') || ''
                                );
                            if (document.fullscreenElement === frames[i] || (!id && frameAllowsFullscreen)) {
                                crossOriginFrameCandidate = true;
                            }
                            continue;
                        }
                        var video = findActiveVideo(child);
                        if (video && (!id || videoId(video) === id)) {
                            activeIframeVideo = video;
                            return window.__rainFindIframeVideoSource(videoId(video));
                        }
                    } catch (error) {
                        // Cross-origin frame documents remain inaccessible by design.
                    }
                }
                if (crossOriginFrameCandidate) {
                    return JSON.stringify({
                        source: '',
                        elementSource: '',
                        mimeType: '',
                        sourceKind: 'cross-origin-blocked',
                        elementId: '',
                        sourceRevision: ''
                    });
                }
                return null;
            };

            function normalizeAdapterSource(value, baseUrl) {
                var raw = '';
                if (typeof value === 'string') raw = value;
                else if (value && typeof value.src === 'string') raw = value.src;
                else if (value && typeof value.url === 'string') raw = value.url;
                if (!raw) return '';
                try {
                    return new URL(raw, baseUrl || document.baseURI).toString();
                } catch (error) {
                    return '';
                }
            }

            function queryHlsJsAdapter(video, view) {
                var candidates = [
                    video.hls,
                    video.hlsPlayer,
                    view.hls,
                    view.hlsPlayer,
                    view.hlsInstance,
                    view.player && view.player.hls
                ];
                for (var i = 0; i < candidates.length; i++) {
                    try {
                        var instance = candidates[i];
                        if (!instance || instance.media !== video) continue;
                        var source = normalizeAdapterSource(instance.url, video.ownerDocument.baseURI);
                        if (isHttpUrl(source, video.ownerDocument.baseURI)) {
                            return { source: source, framework: 'hlsjs', mimeType: 'application/vnd.apple.mpegurl' };
                        }
                    } catch (error) {}
                }
                return null;
            }

            function queryShakaAdapter(video, view) {
                var candidates = [
                    video.shakaPlayer,
                    view.shakaPlayer,
                    view.shakaPlayerInstance,
                    view.player
                ];
                for (var i = 0; i < candidates.length; i++) {
                    try {
                        var instance = candidates[i];
                        if (!instance || typeof instance.getMediaElement !== 'function' ||
                            instance.getMediaElement() !== video) continue;
                        var source = '';
                        if (typeof instance.getManifestUri === 'function') {
                            source = normalizeAdapterSource(instance.getManifestUri(), video.ownerDocument.baseURI);
                        }
                        if (!source && typeof instance.getAssetUri === 'function') {
                            source = normalizeAdapterSource(instance.getAssetUri(), video.ownerDocument.baseURI);
                        }
                        if (isHttpUrl(source) && !/\.mpd(?:$|[?#])/i.test(source)) {
                            return { source: source, framework: 'shaka' };
                        }
                    } catch (error) {}
                }
                return null;
            }

            function queryFrameworkAdapter(video) {
                var doc = video.ownerDocument;
                var view = doc && doc.defaultView;
                if (!view) return null;

                try {
                    if (view.videojs && typeof view.videojs.getPlayers === 'function') {
                        var players = view.videojs.getPlayers();
                        var keys = Object.keys(players || {});
                        for (var i = 0; i < keys.length; i++) {
                            var player = players[keys[i]];
                            if (!player || typeof player.el !== 'function' ||
                                typeof player.currentSrc !== 'function') continue;
                            var container = player.el();
                            if (!(container === video || (container && container.contains(video)))) continue;
                            if (typeof player.paused === 'function' && player.paused()) continue;
                            var source = normalizeAdapterSource(player.currentSrc(), doc.baseURI);
                            if (isHttpUrl(source, doc.baseURI)) return { source: source, framework: 'videojs' };
                        }
                    }
                } catch (error) {}

                try {
                    if (typeof view.jwplayer === 'function') {
                        var containers = doc.querySelectorAll('.jwplayer');
                        for (var j = 0; j < containers.length; j++) {
                            var container = containers[j];
                            if (!container.contains(video)) continue;
                            var player = view.jwplayer(container);
                            if (!player || typeof player.getPlaylistItem !== 'function') continue;
                            if (typeof player.getState === 'function' &&
                                player.getState() !== 'playing') continue;
                            var item = player.getPlaylistItem() || {};
                            var source = normalizeAdapterSource(item.file, doc.baseURI);
                            if (!source && Array.isArray(item.sources)) {
                                var validSources = item.sources.map(function (entry) {
                                    return entry ? normalizeAdapterSource(entry.file, doc.baseURI) : '';
                                }).filter(function (value) { return isHttpUrl(value, doc.baseURI); });
                                if (validSources.length === 1) source = validSources[0];
                            }
                            if (isHttpUrl(source, doc.baseURI)) return { source: source, framework: 'jwplayer' };
                        }
                    }
                } catch (error) {}

                var hlsAdapter = queryHlsJsAdapter(video, view);
                if (hlsAdapter) return hlsAdapter;

                var shakaAdapter = queryShakaAdapter(video, view);
                if (shakaAdapter) return shakaAdapter;

                return null;
            }

            window.__rainQueryPlayerAdapterSource = function (id) {
                var video = findVideo(id);
                if (!video) return null;
                var adapter = queryFrameworkAdapter(video);
                if (!adapter) return null;
                return JSON.stringify({
                    source: adapter.source,
                    elementSource: currentSource(video),
                    mimeType: adapter.mimeType || mimeType(video),
                    framework: adapter.framework,
                    sourceKind: 'player-api',
                    elementId: videoId(video),
                    sourceRevision: String(revision(video))
                });
            };

            function rememberBlobSource(blob, url, baseUrl) {
                var absoluteUrl = '';
                try {
                    absoluteUrl = new URL(url, baseUrl || document.baseURI).toString();
                } catch (error) {
                    return;
                }
                if (!blob || !isHttpUrl(absoluteUrl)) return;
                var isVideoMime = /^video\//i.test(blob.type || '');
                var isVideoPath = /\.(mp4|m4v|webm|mov|mkv|avi|flv|mpg|mpeg|m3u8)(?:$|[?#])/i.test(absoluteUrl);
                if (isVideoMime || isVideoPath) blobSourceByBlob.set(blob, absoluteUrl);
            }

            function rememberXhrBlobSource(blob, responseUrl, view) {
                if (!blob || typeof responseUrl !== 'string' || !responseUrl ||
                    typeof view.Blob !== 'function' || !(blob instanceof view.Blob) ||
                    blobSourceByBlob.has(blob)) return;

                var parsedResponseUrl;
                try {
                    parsedResponseUrl = new view.URL(responseUrl);
                } catch (error) {
                    return;
                }
                if (parsedResponseUrl.href !== responseUrl || !isHttpUrl(responseUrl)) return;

                var isVideoMime = /^video\//i.test(blob.type || '');
                var isVideoPath = /\.(mp4|m4v|webm|mov|mkv|avi|flv|mpg|mpeg|m3u8)(?:$|[?#])/i.test(responseUrl);
                if (isVideoMime || isVideoPath) {
                    blobSourceByBlob.set(blob, responseUrl);
                }
            }

            function installBlobTracking(view) {
                if (!view || observedBlobViews.has(view)) return;
                observedBlobViews.add(view);

                if (typeof view.fetch === 'function') {
                    try {
                        var originalFetch = view.fetch;
                        var wrappedFetch = function () {
                            var input = arguments[0];
                            var requestedUrl = typeof input === 'string' ? input :
                                (input && typeof input.url === 'string' ? input.url : '');
                            var init = arguments[1] || {};
                            var requestMethod = String(init.method || (input && input.method) || 'GET').toUpperCase();
                            try {
                                requestedUrl = requestedUrl
                                    ? new view.URL(requestedUrl, view.document.baseURI).toString()
                                    : '';
                            } catch (error) {
                                requestedUrl = '';
                            }
                            return originalFetch.apply(this, arguments).then(function (response) {
                                if (requestMethod !== 'GET') return response;
                                var responseUrl = response.url || requestedUrl;
                                if (!isHttpUrl(responseUrl, view.document.baseURI)) return response;
                                try {
                                    var originalBlob = response.blob.bind(response);
                                    Object.defineProperty(response, 'blob', {
                                        configurable: true,
                                        value: function () {
                                            return originalBlob().then(function (blob) {
                                                rememberBlobSource(blob, responseUrl, view.document.baseURI);
                                                return blob;
                                            });
                                        }
                                    });
                                } catch (error) {}
                                return response;
                            });
                        };
                        wrappedFetch.__rainBlobObserver = true;
                        view.fetch = wrappedFetch;
                    } catch (error) {}
                }

                try {
                    var xhrPrototype = view.XMLHttpRequest && view.XMLHttpRequest.prototype;
                    if (xhrPrototype && !xhrPrototype.__rainBlobObserver) {
                        var originalXhrOpen = xhrPrototype.open;
                        xhrPrototype.open = function (method) {
                            this.__rainRequestMethod = String(method || 'GET').toUpperCase();
                            return originalXhrOpen.apply(this, arguments);
                        };

                        var responseDescriptor = Object.getOwnPropertyDescriptor(xhrPrototype, 'response');
                        if (responseDescriptor &&
                            typeof responseDescriptor.get === 'function' &&
                            responseDescriptor.configurable) {
                            var originalResponseGetter = responseDescriptor.get;
                            var wrappedResponseDescriptor = {
                                configurable: responseDescriptor.configurable,
                                enumerable: responseDescriptor.enumerable,
                                get: function () {
                                    var response = originalResponseGetter.call(this);
                                    if (this.__rainRequestMethod !== 'GET' ||
                                        this.readyState !== 4 ||
                                        this.responseType !== 'blob' ||
                                        !response ||
                                        typeof view.Blob !== 'function' ||
                                        !(response instanceof view.Blob) ||
                                        blobSourceByBlob.has(response)) {
                                        return response;
                                    }

                                    var responseUrl = '';
                                    try {
                                        responseUrl = this.responseURL || '';
                                    } catch (error) {
                                        return response;
                                    }
                                    rememberXhrBlobSource(response, responseUrl, view);
                                    return response;
                                }
                            };
                            if (typeof responseDescriptor.set === 'function') {
                                wrappedResponseDescriptor.set = responseDescriptor.set;
                            }
                            Object.defineProperty(xhrPrototype, 'response', wrappedResponseDescriptor);
                        }
                        xhrPrototype.__rainBlobObserver = true;
                    }
                } catch (error) {}

                try {
                    var urlConstructor = view.URL;
                    if (urlConstructor && !urlConstructor.__rainBlobObserver) {
                        var originalCreateObjectUrl = urlConstructor.createObjectURL;
                        var originalRevokeObjectUrl = urlConstructor.revokeObjectURL;
                        urlConstructor.createObjectURL = function (object) {
                            var objectUrl = originalCreateObjectUrl.call(this, object);
                            if (object && blobSourceByBlob.has(object)) {
                                setBoundedUrlMapping(blobSourceByUrl, objectUrl, blobSourceByBlob.get(object));
                            } else if (view.MediaSource && object instanceof view.MediaSource) {
                                setBoundedUrlMapping(mediaSourceByUrl, objectUrl, object);
                            }
                            return objectUrl;
                        };
                        if (typeof originalRevokeObjectUrl === 'function') {
                            urlConstructor.revokeObjectURL = function (objectUrl) {
                                blobSourceByUrl.delete(objectUrl);
                                mediaSourceByUrl.delete(objectUrl);
                                return originalRevokeObjectUrl.call(this, objectUrl);
                            };
                        }
                        urlConstructor.__rainBlobObserver = true;
                    }
                } catch (error) {}
            }

            window.__rainResolveBlobSource = function (id) {
                var video = findVideo(id);
                if (!video) return null;
                var elementSource = currentSource(video);
                var elementId = videoId(video);
                var sourceRevision = String(revision(video));
                if (video.srcObject && window.MediaSource &&
                    video.srcObject instanceof window.MediaSource) {
                    return JSON.stringify({
                        source: '',
                        elementSource: 'mse:srcObject',
                        mimeType: mimeType(video),
                        sourceKind: 'mse',
                        elementId: elementId,
                        sourceRevision: sourceRevision
                    });
                }
                var resolved = blobSourceByUrl.get(elementSource);
                if (resolved && isHttpUrl(resolved)) {
                    return JSON.stringify({
                        source: resolved,
                        elementSource: elementSource,
                        mimeType: mimeType(video),
                        sourceKind: 'blob-fetch',
                        elementId: elementId,
                        sourceRevision: sourceRevision
                    });
                }
                if (mediaSourceByUrl.has(elementSource)) {
                    return JSON.stringify({
                        source: '',
                        elementSource: elementSource,
                        mimeType: mimeType(video),
                        sourceKind: 'mse',
                        elementId: elementId,
                        sourceRevision: sourceRevision
                    });
                }
                return JSON.stringify({
                    source: '',
                    elementSource: elementSource,
                    mimeType: mimeType(video),
                    sourceKind: elementSource.indexOf('blob:') === 0 ? 'opaque-blob' : 'not-blob',
                    elementId: elementId,
                    sourceRevision: sourceRevision
                });
            };

            attachDocument(document, false);
            document.querySelectorAll('iframe').forEach(attachFrame);
        })();
    """.trimIndent()
}
