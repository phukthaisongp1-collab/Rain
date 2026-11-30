# RAIN Video Player — YouTube-like Experience and Playback Takeover Specification

- **Repository:** `phukthaisongp1-collab/Rain`
- **Platform:** Android
- **Target:** RAIN 0.1.7 follow-up
- **Status:** CEO-approved scope; specification/tracker baseline committed; source implementation in progress on PR #83.
- **Related plan:** [RAIN_OFFLINE_VIDEO_PLAN.md](RAIN_OFFLINE_VIDEO_PLAN.md)
- **Master tracker:** [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- **Physical-device acceptance:** [RAIN_PHASE_6_VERIFICATION_CHECKLIST.md](RAIN_PHASE_6_VERIFICATION_CHECKLIST.md)
- **Last updated:** 2026-12-01

## 1. Objective

Deliver a RAIN-owned video playback experience comparable in usability to YouTube's mobile player, while preserving RAIN's Neon Cyberpunk Kawaii visual identity and existing Android architecture.

The target has two inseparable parts:

1. A polished, reliable shared RAIN Player for Online and Offline video.
2. A reliable handoff that detects a supported website video, asks whether the user wants to download it, and plays it through RAIN Player regardless of the download choice.

"YouTube-like" is a behavioral and usability reference only. Do not copy YouTube branding, logos, artwork, proprietary assets, or website UI.

## 2. Existing implementation baseline — source audit 2026-12-01

### 2.1 Shared Player already exists

- `RainPlayerView.kt` is the single shared Player UI for Online and Offline.
- `PlayerEngine` is the existing playback abstraction.
- `MediaPlayerEngine.kt` currently implements the engine using Android `MediaPlayer` and `Surface`.
- `VideoPlayerActivity.kt` hosts Offline playback and enforces `FLAG_KEEP_SCREEN_ON` and `FLAG_SECURE`.
- `MainActivity.kt` hosts Online playback in the browser container and manages fullscreen/PiP/resume state.

Do not create a second Player UI, duplicate Video Library, new repository/database, or parallel download manager. Keep `RainPlayerView` and `PlayerEngine` as the shared integration boundary.

### 2.2 Existing Player capabilities to preserve

Source inspection found these existing behaviors:

- Play/Pause and seek timeline with elapsed/total time.
- Double-tap left/right to seek in 10-second increments.
- Long-press temporary 2x playback.
- Vertical swipe on left half adjusts screen brightness; right half adjusts media volume.
- Playback speed choices from 0.5x through 2x.
- Audio/video/subtitle track selection when exposed by the engine.
- Fit/Crop display modes.
- Mute/unmute.
- Fullscreen callback and Android Picture-in-Picture integration.
- Buffering/error callbacks, audio focus handling, headset-unplug pause, and playback-position persistence.

These are existing source-level capabilities, not physical-device verified claims. Preserve them unless a defect is demonstrated and a replacement behavior is documented.

### 2.3 Confirmed gaps

- The current engine is Android `MediaPlayer`; the repository has no Media3/ExoPlayer dependency.
- The current download validator only accepts directly accessible public MP4/WebM responses. It is download-security validation, not a general playback-source resolver.
- The current JavaScript bridge listens for HTML5 video play events and hides/restores the corresponding same-document video element.
- The bridge is injected from `onPageFinished`; it does not inspect cross-origin iframe DOM.
- `blob:`, `data:`, and `MediaStream` sources are not resolved into a native playback URL.
- Network observation currently records HLS `.m3u8` candidates for the download flow; it does not hand HLS playback to RAIN Player.
- When a source is blank/non-HTTP or MP4/WebM validation fails, the current path can show an HLS download prompt or leave playback in the website instead of completing a RAIN Player handoff.
- Online seek-thumbnail preview currently returns without loading a preview for HTTP(S) sources.
- The current controls are functional but use a full-surface control layout and text buttons; visual hierarchy, responsive layout, and touch ergonomics need refinement.

## 3. Required playback flow

1. User taps Play on a website video.
2. RAIN detects a candidate source and checks whether it is supported for native playback.
3. For a supported source, pause the website video immediately to prevent overlapping playback.
4. Show the RAIN download-choice popup:
   - **Download:** start the existing explicit download-confirmation/validation flow; do not delay or cancel native playback while the user confirms the download.
   - **Do not download:** do not enqueue a download.
5. In either choice, start the same shared `RainPlayerView` with the supported source.
6. Hide/disable the website video only after the RAIN handoff has been accepted; ensure only one player is audible/visible.
7. If the user closes RAIN Player, restore the website element and resume it only when that is the intended close behavior. Never resume the site player after a successful handoff while RAIN Player is still active.
8. If the source is unsupported or cannot be resolved safely, do not claim that takeover succeeded. Leave the website playback recoverable and show a clear, non-misleading limitation state where appropriate.

The download choice must never decide which Player is used. Both choices use RAIN Player for supported sources.

## 4. Source detection and handoff requirements

### 4.1 HTML5 detection

- Detect supported `HTMLVideoElement` playback from `currentSrc`, `src`, and child `source` elements.
- Handle dynamically inserted/replaced video elements and single-page navigation without installing duplicate bridge listeners.
- Track source identity and the originating WebView/video element safely.
- Avoid duplicate prompts or duplicate Player instances for one active playback session.
- Preserve tab ownership: only the active tab may initiate the visible Online Player.
- Do not inspect or inject into cross-origin iframe documents unless a separately approved, WebView-supported security model makes that possible. Do not claim coverage for inaccessible frames.

### 4.2 Network observation

- Observe relevant media requests without consuming, rewriting, or blocking the website's network responses.
- Identify direct MP4/WebM and HLS playlist candidates using URL, response MIME, and safe metadata where available.
- Keep request observation separate from download authorization.
- Never retain cookies, Authorization values, tokens, or other credentials in the detection registry.
- Keep WebView navigation/security policy unchanged.

### 4.3 Blob and protected sources

- A `blob:` URL is not itself a transferable network media URL. Resolve it only if an underlying public source can be discovered legitimately and safely.
- Do not read arbitrary browser memory, extract protected media, decrypt DRM, or bypass access controls.
- Do not assume MediaStream, encrypted Media Extensions, DRM, DASH, or cross-origin iframe sources can be handed off.
- If the true source cannot be discovered without bypassing protections or forwarding credentials, classify it as unsupported and preserve website playback.

## 5. Supported playback and engine requirements

### 5.1 Target formats

- Public, directly accessible MP4.
- Public, directly accessible WebM.
- HLS VOD and live playlists when the selected engine/device supports the playlist, codec, and encryption profile. Offline HLS download remains VOD-only under the existing downloader policy.
- DASH/MPD, DRM/Widevine/PlayReady, protected/paywalled streams, and credential-dependent sources are out of scope.

### 5.2 Playback validation is not download authorization

- Do not reuse a download-only validator as the sole gate for playback if it rejects a safe playback source for download-specific reasons.
- Define a dedicated playback-source validation/resolution path with explicit URL, scheme, redirect, host, content-type, and network-safety rules.
- A source being playable does not imply permission to download it.
- The existing download confirmation, `VideoSourceValidator`, downloader policy, and all Offline Video restrictions remain in force for downloads.

### 5.3 Engine decision

- **Engine decision — use AndroidX Media3/ExoPlayer 1.11.1 stable** (official stable release as of 2026-12-01). The current platform `MediaPlayer` implementation does not provide the required robust HLS rendition/track selection and unified playback-state model for the approved Player goal.
- Add only `androidx.media3:media3-exoplayer:1.11.1`, `androidx.media3:media3-exoplayer-hls:1.11.1`, and `androidx.media3:media3-datasource-okhttp:1.11.1`. The OkHttp data source reuses RAIN's existing credential-free HLS HTTP client, DNS/socket checks, redirect checks, and URL policy. Do not add `media3-ui` because RAIN retains its own native Neon Player UI.
- Implement the engine behind the existing `PlayerEngine` abstraction; keep one shared `RainPlayerView` and one engine contract for Online/Offline playback.
- Keep DASH module, MediaSession, Cast, OkHttp datasource integration, FFmpeg/decoder extensions, and all unrelated Media3 modules out of scope.
- Pin versions, document compatibility, and test debug/release compilation and target-device playback. Do not add a second Player UI or external playback app.
- Do not add a backend, API key, paid service, or cloud dependency.

## 6. Player experience requirements

Use RAIN's approved Neon Cyberpunk Kawaii visual system, with clean hierarchy and restrained neon accents. Do not use emoji as final icons.

### 6.1 Layout and controls

- Video occupies the main canvas; controls are overlays rather than a large opaque panel obscuring the video.
- Top overlay: close/back, sanitized title, and a contextual more/options action if it has real behavior.
- Center overlay: large Play/Pause control and visible buffering/loading state.
- Bottom overlay: timeline/scrubber, current time, total duration, and playback controls.
- Controls auto-hide during playback and return on tap; remain visible while paused or interacting.
- Portrait and landscape layouts must be responsive, with safe-area/system-bar handling and no clipped controls.
- Buttons need accessible labels, adequate touch targets, keyboard/TalkBack semantics, and Thai/English localization.

### 6.2 Interaction

Preserve and refine existing behavior:

- Tap to show/hide controls.
- Play/Pause.
- Scrub timeline with accurate seek and elapsed/total time.
- Double-tap left/right seek; retain clear seek feedback.
- Long-press temporary 2x playback; restore the previous speed on release/cancel.
- Vertical swipe brightness/volume with clear on-screen feedback and safe clamping.
- Playback speed menu.
- Audio and subtitle track selection, including explicit subtitles-off state.
- Fit/Crop or equivalent aspect-ratio behavior.
- Fullscreen/exit-fullscreen.
- Picture-in-Picture where Android/device support permits.
- Mute/unmute only if it does not conflict with the device's expected volume controls.

### 6.3 Stream-specific enhancements

- HLS: expose Auto and available quality/rendition choices when the engine reports them; never invent unavailable resolutions.
- Audio/subtitles: show only tracks actually reported by the source/engine; do not display inert controls.
- Seek preview: show thumbnails only when valid preview data can be obtained safely; otherwise show time/seek feedback without a broken blank preview.
- Loading/buffering/error: show clear states, preserve the current position where safe, and offer retry only when retry is meaningful.
- Do not promise all websites, codecs, HLS variants, or subtitle formats.

## 7. Online/Offline parity and lifecycle

- Online and Offline must use the same `RainPlayerView` and `PlayerEngine` contract.
- Keep offline playback-position persistence, completed-state behavior, app-private managed-path validation, and `FLAG_SECURE`.
- Keep Online resume position behavior and ensure it does not leak across different source URLs.
- Keep audio focus and audio-becoming-noisy handling.
- Fullscreen and PiP must not leave the website player active underneath.
- Closing, changing tabs, navigating, Activity recreation, and PiP transitions must release/restore the correct player and WebView state without duplicate audio or leaked surfaces.
- Do not introduce background audio playback as a new feature in this task; existing PiP behavior is the supported compact playback path unless separately approved.

## 8. Security and compatibility constraints

- Never bypass DRM, authentication, paywalls, tokens, Cloudflare, or website access controls.
- Never forward WebView cookies, Authorization headers, or credentials to the downloader. This task does not authorize credential forwarding to the playback engine either.
- Do not use playback URL discovery as proof of download permission.
- Do not weaken `BrowserSecurityPolicy`, `WebMessageOriginPolicy`, navigation guards, private browsing, Safe Browsing, or Saved Pages isolation.
- Keep HLS and direct-download retry/storage/retention policies unchanged.
- Preserve package identity, existing Keystore, Signing Certificate, Release workflow, and user data.
- Do not modify website-rendered UI beyond the minimum pause/hide/restore action required for a supported handoff.

## 9. Acceptance criteria

- **VP-AC-01:** A supported HTML5 MP4/WebM play event is detected once and associated with the correct active WebView/video element.
- **VP-AC-02:** Dynamically inserted/replaced supported video elements are detected without duplicate bridge listeners.
- **VP-AC-03:** For supported sources, the download-choice popup appears and both choices start playback through RAIN Player.
- **VP-AC-04:** Website playback is paused during handoff; there is no simultaneous audio/video playback.
- **VP-AC-05:** Closing RAIN Player restores the original website video state according to the defined close/resume behavior.
- **VP-AC-06:** Public MP4/WebM playback works through the shared RAIN Player without requiring download authorization.
- **VP-AC-07:** Supported HLS VOD/live playback works through the shared RAIN Player; unavailable/unsupported codecs or encryption fail clearly without claiming success. Offline HLS downloads remain VOD-only.
- **VP-AC-08:** HLS quality selection lists only actual available renditions and supports Auto where available.
- **VP-AC-09:** Audio/subtitle selection reflects actual engine/source tracks; subtitles can be turned off when supported.
- **VP-AC-10:** Existing gestures, seek, speed, fit/crop, mute, fullscreen, PiP, audio focus, and resume behavior remain functional.
- **VP-AC-11:** Player overlays are responsive, accessible, localized, Neon-consistent, and do not obscure the video unnecessarily.
- **VP-AC-12:** Buffering, playback errors, unsupported sources, and retry states are clear and recoverable.
- **VP-AC-13:** Blob/MediaStream/iframe/DRM/DASH limitations are handled honestly; no protected-source bypass is introduced.
- **VP-AC-14:** Online and Offline use one shared Player UI and engine abstraction; Offline `FLAG_SECURE` and managed storage checks remain intact.
- **VP-AC-15:** No regression to download prompt, explicit download confirmation, URL deduplication, background download, storage, retry, retention, or Like/Unlike behavior.
- **VP-AC-16:** Automated tests, lint, build, Android 16 instrumentation, install/launch smoke, and exact-head CI pass.
- **VP-AC-17:** Physical-device acceptance is completed only after an authorized update is installed, and remains a separate workstream.
- **VP-AC-18:** Opaque-source candidates are collected from the active document's own PerformanceResourceTiming entries; no inaccessible cross-origin iframe resources are attributed to the main-frame video, and ambiguous candidate sets fail closed.
- **VP-AC-19:** Media3 HTTP playback uses RAIN's credential-free checked transport for every media/playlist/key request; private destinations, sensitive tokenized URLs, DRM/session keys, and unsupported encryption fail without bypass.

## 10. Implementation sequence

1. Record this specification and OV-20–OV-25 task breakdown in the master/offline trackers before source implementation.
2. Audit engine/format capability and choose the minimum safe implementation path.
3. Implement source detection and playback-source resolution.
4. Implement a single, race-safe playback handoff and download-choice flow.
5. Implement HLS playback/track selection only within the supported non-DRM boundary.
6. Refine the shared Player UI/controls and lifecycle for Online/Offline parity.
7. Add unit/instrumentation regression tests and run exact-head CI.
8. Update Phase 6 acceptance cases; physical-device tests remain deferred until the authorized app update is installed.

**End of RAIN Video Player Specification**
