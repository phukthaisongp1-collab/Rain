# RAIN Video Player — YouTube-like Experience and Playback Takeover Specification

- **Repository:** `phukthaisongp1-collab/Rain`
- **Platform:** Android
- **Target:** RAIN 0.1.8 Player follow-up
- **Status:** PR #87 and the follow-up PR #93 are merged into `main`. Android Build #1419 and Signed Release Verification #34 passed on exact merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57`. Website and physical-device acceptance remain pending; LGPL/source-relinking and codec-patent review remain open for public distribution.
- **Related plan:** [RAIN_OFFLINE_VIDEO_PLAN.md](RAIN_OFFLINE_VIDEO_PLAN.md)
- **Master tracker:** [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- **Physical-device acceptance:** [RAIN_PHASE_6_VERIFICATION_CHECKLIST.md](RAIN_PHASE_6_VERIFICATION_CHECKLIST.md)
- **Last updated:** 2026-12-04

## 1. Objective

Deliver an iPhone-like native-player experience **inside the RAIN app only**: websites provide video sources, while RAIN takes control of playback through its own shared Player wherever the source is technically supported. Preserve RAIN's Neon Cyberpunk Kawaii visual identity and existing Android architecture.

The target has two inseparable parts:

1. A polished, reliable shared RAIN Player for Online and Offline video.
2. A reliable in-app handoff that detects a supported website video, asks whether the user wants to **Save Offline / เก็บไว้ดูออฟไลน์**, and plays it through RAIN Player whether the user accepts or declines saving.

"YouTube-like" is a behavioral and usability reference only. Do not copy YouTube branding, logos, artwork, proprietary assets, or website UI.

## 2. Existing implementation baseline — source audit 2026-12-01

### 2.1 Shared Player already exists

- `RainPlayerView.kt` is the single shared Player UI for Online and Offline.
- `PlayerEngine` is the existing playback abstraction.
- `Media3PlayerEngine.kt` is the primary engine behind `PlayerEngine`; the legacy `MediaPlayerEngine.kt` remains in the source tree but is not the shared Player's active engine.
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

### 2.3 Current implementation boundaries after the integrated branch audit

- Playback takeover is limited to same-document HTML5 video whose exact `currentSrc/src` resolves to a supported public HTTP(S) direct-media container or supported HLS source. Cross-origin iframe DOM remains inaccessible and is not claimed as supported.
- Direct-source checks enforce public URL, MIME/container signature agreement, redirect, and network-safety rules for the implemented MP4/QuickTime/3GP-family, WebM/Matroska, AVI, FLV, MPEG-TS and MPEG-PS paths. This is source eligibility validation, not Save Offline consent or proof of permission.
- Local video selection uses Android Storage Access Framework and the same shared Player; unsupported containers, codecs, profiles, inaccessible URIs and protected media remain conditional or unsupported.
- Opaque `blob:`, `data:`, and `MediaStream` sources are not handed off. Page-wide PerformanceResourceTiming entries cannot prove which request belongs to one Blob-backed video, so the bridge no longer uses them to guess a source.
- HLS playback is routed through Media3 and supports compatible VOD/live playlists, variants, and engine-reported audio/subtitle tracks within the existing no-DRM/no-token security boundary.
- Historical gap statement superseded by Section 18: supported HLS Master audio/subtitle renditions and consent-based HLS Live capture are now implemented as managed HLS packages on PR #83. Unsupported constructs remain fail-closed; incomplete packages must never be marked READY.
- Finite direct MP4/WebM Save Offline uses Android DownloadManager to acquire the full source independently of the watched position. HLS VOD uses the existing foreground service and segment downloader.
- The shared Player now exposes actual buffered position, renders red played progress and gray buffered-ahead progress, and uses a bounded 120-second maximum ahead-buffer. Device behavior still requires physical-device acceptance.
- Exact-head Android Build #1034 passed on `cc2acfe04a0c52aecea7c77f6498d51362043f18`; no physical-device playback or visual acceptance has been performed.
## 3. Historical playback flow — superseded by Section 22

The five-second Save Offline prompt and Accept/Decline-gated takeover below are historical requirements. Section 22 is authoritative for the current immediate fullscreen takeover behavior.

1. **Online inline/small video:** leave playback in the website's player. Inline play/playing/metadata events only update the observed source; they do not trigger takeover or a Save Offline prompt.
2. **Website fullscreen:** when the active WebView enters native fullscreen, start a five-second timer. If fullscreen exits before the timer expires, cancel the pending prompt.
3. After five seconds in fullscreen, show one modal **Save Offline / เก็บไว้ดูออฟไลน์** prompt. The website video continues playing behind it.
4. Keep the prompt visible until explicit **Accept / ยอมรับ** or **Decline / ไม่ยอมรับ**. Back, outside taps, timeout, fullscreen exit, or source changes must not dismiss or stack the prompt.
5. Continue observing the active video source while the prompt is visible. If the source changes, apply the user's eventual choice to the latest source observed for that WebView.
6. **Accept:** start the existing explicit Save Offline eligibility/confirmation flow and attempt takeover through the shared `RainPlayerView`.
7. **Decline:** do not enqueue a Save Offline task, but still attempt takeover through the same shared `RainPlayerView`.
8. Apply the same fullscreen rule to all video types, including advertisements; do not classify ads separately from movies.
9. Pause the website element only after the user chooses and the current source passes exact-source validation. Hide/disable the website video only after successful handoff so only one player is audible/visible.
10. If the source is unsupported or cannot be resolved safely, leave website playback recoverable and report the limitation honestly.
11. Offline videos always use the existing shared `RainPlayerView` in compact and fullscreen layouts.

The Save Offline choice never decides which Player is used. Both choices attempt the same RAIN Player for supported sources. This takeover applies only inside RAIN and does not register RAIN as an Android-wide/system-wide player. Section 14 is the detailed authoritative acceptance specification.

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
- For native takeover, use the exact source exposed by the active HTML5 video element. Do not attribute page-wide resource timing entries to a particular video element. Separate manual page resource scanning must not be used as proof of ownership for native handoff.
- Keep request observation separate from download authorization.
- Never retain cookies, Authorization values, tokens, or other credentials in the detection registry.
- Keep WebView navigation/security policy unchanged.

### 4.3 Blob and protected sources

- A `blob:` URL is not itself a transferable network media URL. The current bridge does not safely associate page-wide resource candidates with one Blob-backed video, so Blob handoff remains unsupported until an exact, safe underlying source can be proven.
- Do not read arbitrary browser memory, extract protected media, decrypt DRM, or bypass access controls.
- Do not assume MediaStream, encrypted Media Extensions, DRM, DASH, or cross-origin iframe sources can be handed off.
- If the true source cannot be discovered without bypassing protections or forwarding credentials, classify it as unsupported and preserve website playback.

## 5. Supported playback and engine requirements

### 5.1 Global format compatibility target

The CEO requested the widest practical video-file compatibility. The target is broad, honest compatibility across common, legacy, specialist, and streaming formats—not a promise that every file can play on every Android device. A file extension/container alone does not establish support: the contained video/audio codec, profile, level, bit depth, subtitle type, encryption, extractor, Android decoder, and device capabilities must all be compatible.

**Current implementation baseline (PR #87):** the shared Media3 path now preflights MP4/QuickTime/3GP-family, WebM/Matroska, AVI, FLV, MPEG-TS and MPEG-PS containers; supported HLS remains on its dedicated path. The pinned FFmpeg extension adds audio-decoder fallback for AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD. These are capability paths, not universal codec/container guarantees. Remaining matrix entries are investigation backlog until representative samples and device evidence are recorded.

| Area | Formats / technologies surveyed | Compatibility target and current disposition |
|---|---|---|
| Common containers | MP4, M4V, M4A, fragmented MP4 (fMP4), WebM, Matroska (MKV), MPEG-TS, MPEG-PS, MP3, Ogg, WAV, ADTS AAC, FLAC, AMR, FLV | Prioritize formats with Media3 extractors. Actual playback remains conditional on the contained codecs and Android decoder. MP4/WebM/HLS are the current implementation focus. |
| Legacy / additional containers | MOV, AVI, 3GP, ASF/WMV, RM/RMVB, MXF, VOB, DV | Compatibility investigation backlog. Do not advertise support until an extractor path and representative files are verified. Some MPEG-PS/VOB variants may share demuxing paths but still require codec validation. |
| Common video codecs | H.264/AVC, H.265/HEVC, VP8, VP9, AV1 | Highest priority. Decoder/profile/level, resolution, bit depth, frame rate, and hardware availability are device-dependent. |
| Legacy / specialist video codecs | MPEG-1, MPEG-2, MPEG-4 Part 2, H.263, VC-1, MJPEG, Theora, ProRes, DNxHD/DNxHR, FFV1, raw video | Investigate in tiers according to demand, decoder availability, performance, licensing, and APK impact. No blanket support promise. |
| Common audio codecs | AAC, MP3, FLAC, Opus, Vorbis, AMR, PCM/WAV | Prioritize when carried by a supported container/stream and exposed by the Android decoder stack. |
| Additional audio codecs | AC-3, E-AC-3, DTS/DTS-HD, Dolby TrueHD, ALAC, WMA, IAMF, MPEG-H | Device/licensing/decoder dependent; investigate individually. Do not assume a codec is supported merely because a container is supported. |
| Subtitles | WebVTT, TTML/SMPTE-TT, SubRip (SRT), SSA/ASS, PGS, VobSub, DVB subtitles, CEA-608/708 | Media3's documented text subtitle paths are the initial target; bitmap/legacy subtitle support requires separate verification and UI integration. |
| Streaming | HLS (VOD/live), MPEG-DASH/MPD, SmoothStreaming, RTSP/RTP, HTTP progressive, legacy RTMP | HLS is in the current implementation scope. DASH, SmoothStreaming, and RTSP need explicit module, source-validation, security, and test decisions before implementation. RTMP is a separate legacy investigation. |
| HDR / advanced video | HDR10, HDR10+, HLG, Dolby Vision; 10-bit and high-resolution profiles | Conditional on the source profile, Media3 path, Android decoder, display, and device. Detect/report capability where possible; never infer HDR support from the file extension. |

**Compatibility tiers**

1. **Tier 1 — common everyday playback:** MP4/WebM with common AVC/HEVC/VP8/VP9/AV1 profiles when the device decodes them; common AAC/MP3/Opus/Vorbis/FLAC audio; supported HLS.
2. **Tier 2 — legacy and extended media:** additional containers/codecs, common external subtitle formats, and extra streaming protocols after per-format extractor/decoder verification.
3. **Tier 3 — specialist/professional media:** production/editing codecs, unusual profiles, high bit-depth/high-bitrate files, and specialized subtitle/HDR combinations only where a safe, maintainable decoder path is justified.

This matrix is a capability roadmap, not a guarantee that every item will be implemented. A format is considered supported only after the exact container/codec combination is tested with representative samples on the relevant Android runtime/device. Unsupported combinations must fail clearly and leave the user with a recoverable path.

### 5.2 Playback validation is not download authorization

- Resolve playback independently from Save Offline consent and authorization. The current resolver applies public URL, scheme, redirect, host, content-type, container, DNS, and socket-safety checks; it does not create or imply a Save Offline task.
- If a source fails those public-source checks, leave playback in the website player rather than weakening the security boundary.
- A source being playable does not imply permission to download it.
- The existing download confirmation, `VideoSourceValidator`, downloader policy, and all Offline Video restrictions remain in force for downloads.

### 5.3 Engine decision

**Historical baseline:** the original Media3-only dependency decision below is superseded by Sections 23–24, which record the later owner-approved FFmpeg audio extension. The existing shared Media3 architecture remains unchanged.

- **Engine decision — use AndroidX Media3/ExoPlayer 1.11.1 stable** (official stable release as of 2026-12-01). The current platform `MediaPlayer` implementation does not provide the required robust HLS rendition/track selection and unified playback-state model for the approved Player goal.
- Add only `androidx.media3:media3-exoplayer:1.11.1`, `androidx.media3:media3-exoplayer-hls:1.11.1`, and `androidx.media3:media3-datasource-okhttp:1.11.1`. The OkHttp data source reuses RAIN's existing credential-free HLS HTTP client, DNS/socket checks, redirect checks, and URL policy. Do not add `media3-ui` because RAIN retains its own native Neon Player UI.
- Implement the engine behind the existing `PlayerEngine` abstraction; keep one shared `RainPlayerView` and one engine contract for Online/Offline playback.
- Keep DASH module, MediaSession, Cast, OkHttp datasource integration, FFmpeg/decoder extensions, and all unrelated Media3 modules out of scope.
- Pin versions, document compatibility, and test debug/release compilation and target-device playback. Do not add a second Player UI or external playback app.
- Do not add a backend, API key, paid service, or cloud dependency.

### 5.4 Decoder and fallback policy

**Historical baseline:** the original prohibition on adding FFmpeg is superseded by Sections 23–24 and the explicit owner approval recorded there. The current approved implementation is limited to the pinned LGPL FFmpeg audio renderer; it is not a universal video decoder.

- Keep AndroidX Media3/ExoPlayer as the primary playback engine behind the existing `PlayerEngine` abstraction and shared `RainPlayerView`.
- Use Android platform decoders where available; codec support is device-, Android-version-, profile-, level-, and hardware-dependent. A Media3 extractor supporting a container does not guarantee that the contained audio/video streams can be decoded.
- Before adding an extractor, decoder extension, or native library, record the exact unsupported sample/format, the gap in the current Media3/platform path, expected user benefit, ABI coverage, APK-size impact, CPU/battery/thermal impact, security/maintenance burden, and regression tests.
- FFmpeg may be evaluated as a possible fallback only after a format gap is demonstrated and its build configuration, LGPL/GPL obligations, patent implications, binary size, supported ABIs, performance, and maintenance cost have been reviewed. Media3's FFmpeg audio extension must not be represented as universal video decoding.
- Do not add FFmpeg, GPL/nonfree components, a second playback engine, paid SDKs, API keys, cloud services, or unrelated Media3 modules as part of the format survey. Any such implementation choice requires a documented trade-off and explicit approval before code changes.
- Prefer free, on-device solutions. No backend or paid service is required or authorized by this compatibility survey.

### 5.5 Compatibility reporting and test evidence

- Maintain a format matrix with explicit states: **Verified**, **Conditional/device-dependent**, **Investigating**, and **Unsupported/out of scope**.
- Record container + video codec + audio codec + subtitle/encryption combination; include sample provenance/license, Android version, device/decoder details, playback result, and known limitations.
- Prioritize representative test samples for Tier 1 before expanding to Tier 2 and Tier 3. Add regression coverage for every format that RAIN advertises as supported.
- Detect available decoders/capabilities where practical, but treat runtime capability checks as hints; actual playback can still fail for malformed files, unsupported profiles, resource limits, or device bugs.
- Never claim universal support. DRM/Widevine/PlayReady decryption or bypass, protected/paywalled sources, authentication bypass, and credential forwarding remain prohibited.

## 6. Player experience requirements

Use RAIN's approved Neon Cyberpunk Kawaii visual system, with clean hierarchy and restrained neon accents. Do not use emoji as final icons.

### 6.1 Layout and controls

- Video occupies the main canvas; controls are overlays rather than a large opaque panel obscuring the video.
- Top overlay: close/back, sanitized title, and a contextual more/options action if it has real behavior.
- Center overlay: large Play/Pause control and visible buffering/loading state.
- Bottom overlay: a two-layer timeline/scrubber, current time, total duration, and playback controls. The played portion is **red**; the buffered-ahead portion is **gray**.
- Controls auto-hide during playback and return on tap; remain visible while paused or interacting.
- Portrait and landscape layouts must be responsive, with safe-area/system-bar handling and no clipped controls.
- Buttons need accessible labels, adequate touch targets, keyboard/TalkBack semantics, and Thai/English localization.

### 6.2 Interaction

Preserve and refine existing behavior:

- Tap to show/hide controls.
- Play/Pause.
- Show the classic two-color progress timeline: **red = position already played**; **gray = actual media buffered ahead and currently available for playback**. The gray layer must reflect the engine's real buffered position/ranges, not estimated Offline Save progress.
- Scrub timeline with accurate seek and elapsed/total time.
- When Pause is pressed, the red played position stops. Buffering/loading may continue and the gray layer may advance while the source and Media3 load-control policy permit it. Buffering is bounded by the configured buffer/load-control limits and source behavior; do not force unbounded full-movie RAM buffering or fake progress. If loading stops at its normal buffer target or the source cannot continue, the gray layer stops accurately.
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
- **VP-AC-03:** For supported sources, the Save Offline / Not now choice appears and both choices start playback through RAIN Player; only accepting Save Offline creates a persistent capture task.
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
- **VP-AC-15:** No regression to Save Offline consent/confirmation, URL deduplication, persistent background capture, storage, retry, retention, or Like/Unlike behavior.
- **VP-AC-16:** Automated tests, lint, build, Android 16 instrumentation, install/launch smoke, and exact-head CI pass.
- **VP-AC-17:** Physical-device acceptance is completed only after an authorized update is installed, and remains a separate workstream.
- **VP-AC-18:** Blob/opaque sources are not handed off based on page-wide PerformanceResourceTiming candidates; only an exact supported media URL associated with the active video element may be used. Cross-origin iframe resources are never attributed to the main-frame video.
- **VP-AC-19:** Media3 HTTP playback uses RAIN's credential-free checked transport for every media/playlist/key request; private destinations, sensitive tokenized URLs, DRM/session keys, and unsupported encryption fail without bypass. Redirects are limited to five validated hops and HTTPS cannot downgrade to HTTP.\n- **VP-AC-20:** The compatibility matrix classifies each claimed format as Verified, Conditional/device-dependent, Investigating, or Unsupported/out of scope; no format is advertised as supported without representative container/codec testing.\n- **VP-AC-21:** Unsupported format/codec combinations fail clearly and recoverably; runtime/device limitations are reported honestly, with no universal-support claim or DRM/access-control bypass.
- **VP-AC-35:** HLS playback follows only validated public redirects, limits redirect chains to five hops, rejects HTTPS downgrade, and re-applies URL/DNS/socket checks to every destination.
- **VP-AC-36:** Blob-backed media is never associated with a page-wide media request by guesswork; unsupported opaque sources remain on the website player.
- **VP-AC-37:** Direct MP4/WebM source validation applies the same sensitive-query rejection policy to the initial URL and every redirect destination, including signed/tokenized parameter aliases.

## 10. Implementation sequence

1. Record this specification and OV-20–OV-25 task breakdown in the master/offline trackers before source implementation.
2. Audit engine/format capability, maintain the compatibility matrix, and choose the minimum safe implementation path. Do not add decoder libraries until a demonstrated gap and documented trade-off are approved.
3. Implement source detection and playback-source resolution.
4. Implement a single, race-safe playback handoff and Save Offline / Not now choice flow.
5. Implement HLS playback/track selection only within the supported non-DRM boundary.
6. Refine the shared Player UI/controls and lifecycle for Online/Offline parity.
7. Add unit/instrumentation regression tests and run exact-head CI.
8. Update Phase 6 acceptance cases; physical-device tests remain deferred until the authorized app update is installed.

**End of RAIN Video Player Specification**

## 11. CEO clarification — complete Offline Save independent of viewing session (2026-12-01)

This section records the latest CEO clarification and takes precedence over any earlier wording that could be read as saving only the portion watched or tying capture lifetime to the Player.

### 11.1 Required product behavior

- RAIN's goal is to take over supported website video playback with the shared RAIN Player as often as safely and technically possible.
- When the user chooses **เก็บไว้ดูออฟไลน์ (Save Offline)**, RAIN must aim to preserve the **complete video**, not merely the bytes/segments consumed while the user watches.
- The save operation is a separate persistent task from the Player session. Closing the Player, closing the tab, navigating away, or leaving the app must not cancel an accepted save task.
- The save task continues in the background until the complete finite video is acquired and validated, subject to Android execution limits, network availability, source availability, storage capacity, and the existing security/authorization boundaries.
- The user-facing choice and confirmation should use the concept **Save Offline / เก็บไว้ดูออฟไลน์**, not present this as a generic file download. Android DownloadManager may remain an internal transport for direct MP4/WebM; that implementation detail does not change the product behavior.
- If the user declines Offline Save, playback takeover still proceeds through RAIN Player for supported sources. Declining save must not block playback.
- The existing explicit user choice/confirmation policy remains in force. This clarification does not authorize silent capture without the user's consent.
- For this version, retain the existing source eligibility, validation, and security gates. A broader permission/rights-determination workflow and enhanced user-facing authorization handling are deferred to a later version; this deferral does not permit bypassing existing protections.

### 11.2 Complete-source acquisition, not playback-cache-only

- Do not treat the Player's current buffer or the portion already watched as a complete offline copy.
- For finite MP4/WebM, use the existing direct transfer path to acquire the full source independently of the Player's current position. Keep Android DownloadManager and its platform-controlled retry behavior.
- For finite HLS VOD, acquire all required media segments from the complete VOD playlist, including the selected/appropriate video rendition and required alternate audio/subtitle renditions where supported. A partial watch must not result in a partial offline item being marked complete.
- HLS Master playlists without separate audio renditions can be handled by selecting a concrete media variant in the existing UI, then saving that finite media playlist. Master playlists with separate audio renditions and separate subtitle renditions remain an Offline parity gap; they must be reported as unsupported for Offline Save until complete track capture/finalization is implemented.
- Playback cache may help reduce duplicate network work only if integrity, completeness, source identity, and authorization are proven. It must never be treated as complete solely because playback reached or buffered a particular position.
- Historical limitation at the time of this section: Live HLS playback was supported where Media3/source rules permitted, while Live Offline capture had not yet been implemented. This statement is superseded by Section 18; the implemented capture still records only segments available after consent and finalizes on Stop/end.

### 11.3 Background execution and recovery

- Persist task identity, source identity, selected rendition/track metadata, progress, byte/segment completion, retry/recovery state, and final validation state using the existing repository/task architecture.
- Keep direct MP4/WebM transfer alive independently through Android DownloadManager. Keep HLS capture in an Android-appropriate persistent background execution path using the existing HLS service/coordinator architecture; assess foreground-service requirements and notification permission/behavior.
- App process death, Activity destruction, Player close, tab close, and ordinary navigation must not be interpreted as user cancellation.
- Reconcile task state when RAIN starts or returns to foreground. Resume/retry only under the existing policy and when the source remains valid and accessible.
- Preserve the existing post-reboot rule: do not silently auto-resume after reboot; show the pending task and offer explicit Resume when the user opens RAIN.
- Android Force Stop, OEM battery restrictions, revoked network/source access, expired source URLs, insufficient storage, and unavailable server range/segment data can prevent continuation. Report these honestly and preserve recoverable partial state where safe; never promise execution through every OS-enforced stop.
- Do not auto-delete older offline videos to make room. Keep existing storage, retention, Like/Unlike, app-private path validation, and 64-bit size rules.

### 11.4 Playback and Offline Save parity states

Track these as separate but linked outcomes for each supported source:
1. **Playback takeover:** source was safely resolved and played by RAIN Player.
2. **Offline Save:** user accepted and the complete finite source or defined live capture window was acquired.
3. **Offline verification:** saved media passed integrity/metadata checks and actually opens in the shared Offline Player.

A source must not be reported as fully Offline-supported merely because Online playback succeeded. If playback works but complete saving is unsupported, retain playback where allowed, clearly report that Offline Save is unavailable for that source, and record it as a parity gap. Do not silently mark a partial file complete.

### 11.5 Security boundary

- Keep the existing source eligibility and authorization checks for this version. A more extensive permission/rights workflow is deferred to a later version; no current security gate is removed. Offline Save is limited to sources that pass the existing policy.
- No DRM/Widevine/PlayReady decryption, paywall/authentication/token/Cloudflare bypass, credential forwarding, or protected-source extraction.
- A playback URL is not proof of save authorization. Keep playback validation and Offline Save authorization separate.
- Do not weaken WebView, DNS/socket, URL, private browsing, storage ownership, or other security controls.

### 11.6 New acceptance criteria

- **VP-AC-22:** Accepting Save Offline creates a task independent of the Player/Activity/WebView lifecycle; closing the Player, tab, or app normally does not cancel it.
- **VP-AC-23:** A finite MP4/WebM task acquires and validates the complete source even if the user watches only a short portion or never reaches the end.
- **VP-AC-24:** A finite HLS VOD task acquires all required segments and supported alternate tracks; incomplete segment sets are never marked Offline-ready.
- **VP-AC-25:** HLS Master playlists without separate audio renditions allow selection of a concrete media variant for Offline Save; Master playlists requiring separate audio/subtitle renditions are explicitly classified as a parity limitation, never falsely marked complete.
- **VP-AC-26:** Task progress and partial state survive Activity/process lifecycle changes where Android permits; app startup reconciles state, and post-reboot continuation requires the existing explicit user Resume action.
- **VP-AC-27:** Live HLS capture records the available window from accepted start until stop/end, finalizes safely, and does not claim pre-capture history.
- **VP-AC-28:** Offline readiness is set only after complete-source/integrity validation and successful opening in the shared Offline Player.
- **VP-AC-29:** Playback takeover, user consent, Offline Save authorization, and Offline verification are separately tracked; playback does not imply save permission.
- **VP-AC-30:** UI copy communicates Save Offline / เก็บไว้ดูออฟไลน์; the internal use of Android DownloadManager does not turn this into a generic file-download feature.
- **VP-AC-31:** Force Stop, reboot, battery restrictions, source expiry, network loss, and storage exhaustion produce truthful status and safe recovery without claiming guaranteed background execution.
- **VP-AC-32:** The shared Player timeline visibly distinguishes the red played position from the gray buffered-ahead position; both reflect actual engine playback/buffer state.
- **VP-AC-33:** On Pause, red played progress stops while gray buffered progress continues when the source and bounded Player load-control policy permit; it stops honestly at the buffer target, stream boundary, or source/network limitation.
- **VP-AC-34:** Buffer progress and persistent Save Offline progress/readiness are separate states. A full gray buffer does not mean the complete video is saved Offline; Offline-ready requires full-source/segment validation and successful opening in the Offline Player.

**Implementation note:** These criteria extend the existing OV-20–OV-26 workstream. They do not authorize a second Player, repository/database, or transfer manager, and do not authorize PR merge or Official APK publication.



## 12. Integrated implementation update — 2026-12-01

The following source changes are now present on PR #83's working branch. This records implementation evidence only; CI and physical-device acceptance are tracked separately.

- **Dual timeline:** `PlayerEngine.bufferedPosition()` exposes the engine's actual buffered position. `RainPlayerView` displays the played position in red and buffered-ahead position in gray using the SeekBar's secondary progress. Unknown/live durations do not display fabricated progress.
- **Pause buffering:** Media3 uses a bounded LoadControl configuration (30-second minimum buffer, 120-second maximum buffer, 1-second initial playback buffer, 5-second rebuffer threshold) while respecting Media3's track-based byte target. The engine may continue loading after Pause until the time target, memory target, source, or network limit is reached; high-bitrate media may stop before 120 seconds to protect memory.
- **Timeline math/tests:** progress calculations clamp values and avoid 64-bit multiplication overflow. Unit tests cover red/gray separation, clamping, unknown duration, and large values.
- **HLS playback redirects:** the Media3 OkHttp playback client follows at most five redirects through a dedicated policy. Every destination is revalidated; HTTPS downgrade, tokenized URLs, local/private destinations, and unsafe destinations are rejected. DNS and connected socket checks remain active for each network hop.
- **Exact-source handoff:** the native-player bridge no longer gathers page-wide PerformanceResourceTiming candidates for Blob resolution. The resolver accepts exact public MP4/WebM/HLS sources and fails closed for Blob/opaque sources whose underlying media cannot be safely associated with the active video element.
- **Save Offline product language:** player prompts, direct/HLS save confirmations, Video Library menu/status copy, reboot-resume strings, and HLS foreground notifications now use Save Offline / เก็บไว้ดูออฟไลน์ language. Generic browser file downloads remain unchanged.
- **Honest HLS Offline limitation:** HLS playback can include separate renditions, but Offline Save currently requires a concrete finite media playlist. HLS Master with separate audio/subtitle renditions and HLS Live capture are not yet supported for Offline Save; the app now explains these limitations rather than claiming capture success.

**Current implementation status:** source changes are committed on PR #83, including consistent Save Offline error wording and direct-media redirect token rejection. Android Build #1016 (run `46562496818`) passed all stages on exact PR #83 head `d8ab5410e3e08a7409cabd5eeb38a68c141576ac`: lint, debug APK build, unit tests, KVM, Android 16 instrumentation, install/launch smoke, and diagnostics upload. Physical-device playback, pause-buffering, full-source background completion, offline playback, and visual acceptance remain pending until an authorized 0.1.7 update is installed.


## 13. Latest implementation and verification update — 2026-12-01

- Android Build #1017 (run `46563631248`) passed on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`.
- The current branch additionally exposes Media3 live state/seekability, avoids persisting live/DVR positions as VOD resume state, restores website playback when handoff cleanup finds the source tab inactive, and avoids retaining tokenized HLS candidate URLs.
- These are Online Player improvements. They do not close VP-AC-27 (Live Offline capture).
- VP-AC-24/25 remain conditional: the current Offline HLS path handles a selected finite media playlist, but not separate alternate audio/subtitle rendition capture and offline track packaging.
- Physical-device acceptance remains pending until an authorized 0.1.7 update is installed; CI/emulator success is not a substitute.


### 11.7 Per-source playback-session detection

- Treat a playback session as the combination of the originating WebView, HTMLVideoElement identity, and the exact active media source URL. A website may reuse one video element for a pre-roll advertisement and then replace its source with the actual movie.
- Observe the media lifecycle events that expose a newly active source, including play, playing, loadedmetadata, loadstart, emptied, and ended; also re-check the active element's source during the existing geometry polling cycle so a source URL replacement is not missed solely because the element identity stayed the same.
- Send at most one handoff notification for the same element/source session. Pause/resume and duplicate media events for the same source must not repeatedly show the Save Offline prompt. A new source on the same element must be eligible for a new prompt. A completed/emptied/reloaded source may begin a new session.
- Native pending-handoff identity must include the source identity as well as the WebView and element identity. If the source changes while validation is in progress, the stale source must fail the exact-current-source pause check and must not be offered as the active video.
- Do not infer a transition when the underlying source identity remains opaque or unchanged (for example, a MediaSource/Blob stream that reuses one Blob URL while replacing buffered content). Keep existing fail-closed behavior for unsupported/ambiguous sources; do not guess which content is the movie.

**VP-AC-38:** On a page that plays a pre-roll ad and then changes the same HTMLVideoElement to a different supported movie source, RAIN detects the new source and presents exactly one new Save Offline choice for the movie. Repeated play/playing/loadedmetadata events, Pause/Play on the same source, and geometry polling must not create duplicate prompts. If a source changes during validation, the stale source must not be presented. Opaque/unchanged Blob or MediaSource identities remain unsupported rather than being guessed.


## 14. CEO decision — fullscreen-only takeover and persistent Save Offline prompt (2026-12-01)

This section supersedes earlier wording in this specification that could be interpreted as taking over a video as soon as it starts inline, or showing the Save Offline prompt before fullscreen.

### 14.1 Online playback behavior

- **Inline / small video:** keep playback in the website's own player. A play/playing/metadata event alone must never start RAIN Player takeover or show the Save Offline prompt.
- **Fullscreen video:** detect the website's native WebView fullscreen session. Every video that enters fullscreen is eligible for the same 5-second Save Offline prompt; do not classify advertisements separately from movies or other content.
- Keep the website video playing while the 5-second timer runs and while the prompt is visible. Do not pause it merely to display the prompt.
- If fullscreen ends before the 5-second timer expires, cancel that pending prompt attempt.
- If the active video source changes while fullscreen, restart the 5-second timer for the new source only when no prompt is already visible. The same HTMLVideoElement may be reused; exact source identity remains part of session identity.
- Once the prompt is visible, keep that one dialog open until the user explicitly chooses **ยอมรับ** or **ไม่ยอมรับ**. It must not time out, be dismissed by Back/outside tap, disappear because fullscreen ends, or be replaced/stacked when the source changes. Playback may continue behind it.
- If the source changes while the dialog is open, keep the existing dialog and associate the user's eventual choice with the latest active source observed for that fullscreen WebView. Do not show a second dialog on top.
- After the user chooses, attempt takeover of the current supported source using the shared RAIN Player. **ยอมรับ** additionally starts the existing Save Offline flow; **ไม่ยอมรับ** starts playback without creating a save task.
- If the current source cannot be safely resolved for RAIN Player, leave website playback recoverable and report the limitation honestly. The prompt still applies to fullscreen videos; a prompt is not a guarantee that every source can be played or saved by RAIN.

### 14.2 Offline playback behavior

- Offline videos always use the existing shared RAIN Player, both in compact/inline presentation and fullscreen.
- Online and Offline continue to share RainPlayerView and PlayerEngine; do not create a second player UI or engine.

### 14.3 Visual direction

- Keep the Player simple and familiar, inspired by the restrained interaction pattern of iPhone video playback; do not copy Apple's branding or artwork.
- Keep the video as the main canvas, a clear Play/Pause control, one readable timeline with elapsed/total time, and a small set of primary controls.
- Group secondary actions (speed, track/audio/subtitle selection, Fit/Crop, mute, PiP) under one **เพิ่มเติม / More** action instead of displaying every option at once.
- Preserve RAIN's approved theme through restrained accents. Do not add decorative effects or new features solely to make the Player look elaborate.

### 14.4 Acceptance criteria

- **VP-AC-39:** Inline website playback remains in the website player; inline play events do not create a RAIN Player or Save Offline prompt.
- **VP-AC-40:** Entering native WebView fullscreen starts one 5-second prompt timer for the active video source. Exiting fullscreen before expiry cancels the timer.
- **VP-AC-41:** The website video continues playing during the timer and while the Save Offline prompt is visible.
- **VP-AC-42:** The prompt is non-cancelable by timeout, Back, or outside tap and remains visible until an explicit Accept/Decline choice.
- **VP-AC-43:** Source changes while the prompt is open do not dismiss or stack dialogs; the final choice applies to the latest active source observed for that WebView.
- **VP-AC-44:** Accept starts the existing Save Offline flow and attempts RAIN Player takeover; Decline attempts RAIN Player takeover without creating a save task.
- **VP-AC-45:** All fullscreen video types use the same rule; no advertisement/content classification is introduced.
- **VP-AC-46:** Offline playback uses the shared RAIN Player for both compact and fullscreen layouts.
- **VP-AC-47:** Primary Player controls remain simple; secondary controls are grouped under More and all existing actions remain functional.
- **VP-AC-48:** Unsupported or unsafe sources remain recoverable in the website player; no source validation, DRM, authentication, paywall, token, or access-control safeguard is weakened.

These requirements apply to PR #83 / target 0.1.7. They do not authorize PR merge or Official APK/Release publication.


## 15. Historical exact-head CI verification snapshot — 2026-12-01 (superseded by Section 18)

- PR #83 head `cc2acfe04a0c52aecea7c77f6498d51362043f18` passed Android Build #1034 (run `46593455166`).
- All automated workflow stages passed: lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload.
- This historical CI result does not replace Phase 6 physical-device acceptance. The HLS implementation gaps recorded at that time are superseded by Section 18.


## 16. CEO-approved Offline HLS package format — 2026-12-01

- MP4/WebM remain single-file offline assets.
- HLS VOD and HLS Live are stored as managed local HLS packages rather than remuxed into one MP4. Packages contain a local playlist hierarchy and only the verified segments/maps/renditions referenced by those playlists.
- The local master playlist preserves supported quality variants, alternate audio renditions, and subtitle renditions so the existing shared Media3 Player can expose track selection offline.
- Live capture starts at the accepted capture point; only subsequently observed segments are included. Stop/end must write a finite, self-contained local playlist. No earlier live history may be implied.
- Offline READY is allowed only after package graph validation (all referenced files present, managed, non-empty and integrity-verified) and successful shared-player open validation.
- Package operations reuse the existing VideoRepository, HlsDownloadService, HlsSegmentDownloader, and shared Player architecture. No second repository/database, Player, or transfer manager.
- Unsupported DRM/SAMPLE-AES, authentication, paywall, tokenized/private sources, unsafe URLs, unsupported LL-HLS constructs, and any source requiring WebView credentials remain unsupported and recoverable through website playback.
- VP-AC-49: A VOD package preserves supported video variants and alternate audio/subtitle renditions, and every selectable track resolves entirely to managed local assets.
- VP-AC-50: Live capture includes only segments first observed after explicit acceptance, de-duplicates overlapping playlist windows, and finalizes a finite package on Stop or stream end.
- VP-AC-51: Interrupted package capture resumes only from validated manifest state and never marks incomplete packages READY.
- VP-AC-52: The shared RAIN Player opens a READY package offline and exposes only tracks actually present in the local package.
- VP-AC-53: Corrupt/missing package assets prevent READY/playback and produce a recoverable, sanitized error without damaging other saved videos.


## 17. HLS Package implementation — PR #83 update — 2026-12-01

The CEO-approved hybrid package architecture has source implementation on PR #83; final exact-head CI and physical-device acceptance remain pending:

- MP4/WebM remain single-file downloads.
- HLS VOD packages retain all parsed video variants and supported external audio/subtitle renditions. Each rendition has a local media playlist and verified local segments/maps; the local master playlist preserves rendition groups, language, default/autoselect, forced-subtitle, channels and variant metadata.
- HLS Live capture polls the accepted media playlists, de-duplicates by media sequence, stores only segments observed after consent, and finalizes finite local playlists when the user selects “หยุดและบันทึก” in the foreground notification or the source ends.
- Live capture resume reconstructs previously committed local segments from validated managed playlists. If the playlist window skips uncaptured sequence numbers, capture fails rather than presenting a misleading complete package.
- HlsPackageValidator checks package containment, every local playlist reference, completed media playlists, non-empty files, and package-tree SHA-256. VideoRepository.markReadyPackage is the only path that marks the package READY.
- VideoPlayerActivity validates the package and opens master.m3u8 through the existing shared RainPlayerView and Media3 engine. Legacy HLS MP4 entries remain supported.
- Current known unsupported HLS constructs remain fail-closed: DRM/SAMPLE-AES/session keys, token/private/authenticated sources, unsafe redirects/hosts, byte ranges, LL-HLS/delta playlists, and discontinuity tags. No access-control bypass or WebView credential forwarding is introduced.
- Historical implementation snapshot: source head `c7d0585244ed3df5c7adb7c6f3efb133b935b01e`; Build #1060 (run `46606689169`) is superseded and does not verify the current code.
- VP-AC-49–VP-AC-53 and Phase 6 HLS-P01–HLS-L06 are the acceptance targets. Physical-device acceptance remains deferred until the authorized 0.1.7 update is installed.


## 18. HLS Package source review and current implementation status — 2026-12-01

This section supersedes the older status in Sections 15 and 17 that described HLS Live Offline capture and separate HLS audio/subtitle Offline rendition parity as unimplemented. Those statements remain historical records from before the CEO-approved package architecture was implemented.

### Source implementation and review fixes

- HLS VOD packages preserve supported video variants and external AUDIO/SUBTITLES renditions, with local master/media playlists, verified segments and initialization maps.
- HLS Live capture starts after explicit consent, records per-rendition source fingerprints and sequence baselines, de-duplicates overlapping windows, resumes from committed local playlists, and finalizes on explicit Stop/end.
- Missing sequence windows, source changes, sequence regression/overflow, malformed playlists and incomplete renditions fail closed.
- Package asset, playlist and capture-state replacement uses same-directory temporary files and rename-based commits.
- Parser/validator review now rejects malformed or empty masters, dangling AUDIO/SUBTITLES groups, invalid rendition attribute combinations, missing subtitle playlist URIs, nested master renditions, unfinished/trailing media playlist entries, missing/unsafe references and invalid package graph states.
- Regression tests cover malformed master serialization, dangling groups, invalid rendition attributes, nested/unfinished playlists and missing subtitle URI cases.
- Existing `HlsHttpClient` DNS/socket/redirect screening, sensitive-query restrictions, no-WebView-credential-forwarding, DRM/SAMPLE-AES/authentication/paywall/private-network protections remain unchanged.
- Existing VideoRepository, HlsDownloadService, HlsSegmentDownloader, VideoLibraryActivity, VideoPlayerActivity, RainPlayerView and Media3 architecture are reused. MP4/WebM remain on DownloadManager; legacy HLS single-file MP4 records remain playable.

### Verification and remaining acceptance

- Source and documentation are synchronized on the current PR #83 branch. The latest exact-head Android Build must be green on the latest PR commit; check PR #83 for live status. Build #1069 on an older head is historical evidence only.
- Build #1069 (run `46608490324`) passed on an older implementation head and is historical evidence only.
- VP-AC-49–VP-AC-53 and Phase 6 HLS-P01–P05/HLS-L01–L08 remain required. Physical-device acceptance remains Not run until an authorized 0.1.7 update is installed and its version/build recorded.
- **Shared-player READY gate:** after structural validation, packages enter `PENDING_PLAYER_VALIDATION`. The user opens the package through the existing shared `RainPlayerView` / Media3 engine; only its successful `STATE_READY` callback allows `VideoRepository.markReadyPackage` to revalidate managed path, package size and SHA-256 and promote the record to READY. Prepare errors mark the pending package corrupted. This satisfies the approved order without creating a second Player/engine; runtime/device acceptance remains pending.
- PR #83 remains Draft/open/unmerged. No merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow or direct `main` change is authorized.


## 19. Shared-player READY validation gate correction — 2026-12-01

The shared-player open-validation requirement is implemented on PR #83. HLS package capture does not directly set READY. It stores a structurally validated package as `PENDING_PLAYER_VALIDATION`; first open is handled by the existing shared offline Player. Media3 `STATE_READY` triggers a callback from `RainPlayerView` to `VideoPlayerActivity`, which invokes `VideoRepository.markReadyPackage`. The repository rechecks managed-path containment, playlist graph, size and package SHA-256 before READY. Playback preparation errors keep the package out of READY and mark it corrupted. This does not instantiate a second player or transfer engine. The automated tests/CI and physical-device acceptance remain separate evidence gates.

## 19. HLS package recovery and reachability verification — 2026-12-01

- A recovered HLS Live rendition must have a valid local `#EXTM3U` playlist, one valid media-sequence baseline, contiguous sequence numbers encoded in its local segment filenames, and every referenced segment present and non-empty inside the package.
- Every referenced `EXT-X-MAP` initialization asset must exist and pass managed-path validation. Missing/out-of-order segments, sequence gaps, missing maps, invalid/corrupt capture baselines, malformed local playlists, or entries after ENDLIST fail closed.
- Recovery must not silently skip a missing segment and then generate a new finite playlist that makes later content appear contiguous. If a committed rendition playlist exists without a valid saved baseline, recovery fails instead of guessing.
- Package validation checks the full reachability graph: the local master references all rendition playlists, and each media playlist references all required segments/maps. Unreferenced files are rejected, except the known `capture.properties` Live metadata file.
- Regression tests cover physical missing segment files, out-of-order/gapped segment names, missing initialization maps, trailing ENDLIST entries and unreferenced assets.
- Source review commit before this documentation synchronization: `6d632b5e3930fde86505478f601fb7a0a244a67f`. Build #1123 (run `46623137885`) was queued on that source head; Build #1102's `Long.SIZE` compilation error was corrected to `Long.BYTES`. Final exact-head CI remains a required gate.
- The two-stage READY contract remains: package graph/integrity validation → `PENDING_PLAYER_VALIDATION` → successful prepare in the existing shared Media3 Player → second managed-path/size/SHA-256 validation → READY. No second Player/engine is permitted.
- These source and unit-test results do not substitute for HLS-P01–P11/HLS-L01–L10 or Phase 6 physical-device acceptance after an authorized 0.1.7 update.


### Exact-head CI correction — 2026-12-01

Build #1123 failed Kotlin compilation because the Live recovery baseline check referenced `existingPlaylist` outside its scope. The path is now declared inside the per-rendition polling loop in commit `be728e758714d222fe13b9954ea7ff4e2ef9251a`. Build #1129 (run `46623953842`) was queued on that corrected source head; final exact-head CI remains required.

## 20. Persisted HLS Live capture identity — 2026-12-01

- A Live capture must retain its original mode across service/process death. Persist `mode=live` atomically in the managed capture state before Live package preparation proceeds.
- On recovery, inspect the persisted mode before classifying the current remote playlist. A Live stream may have ended while RAIN was closed and now expose ENDLIST; this must not convert the original Live capture into a full VOD download.
- Resume only from the committed post-consent media-sequence baseline. Never add earlier VOD history to a Live capture.
- Corrupt/conflicting mode state fails closed; an existing Live task cannot switch to VOD mode.
- Unit regression coverage verifies the persisted marker and mode-change rejection. HLS-L11 covers the post-update physical-device scenario.
- Android Build #1140 (run `46625474649`) was running on source head `50cf1feb3d30ade5fd8589f3b9a2a8bd2cc5c8bc`; final exact-head CI remains required after documentation synchronization.

## 19. Fullscreen source-session timer restart — 2026-12-01

- The five-second delay belongs to the active fullscreen video source session, not merely to the WebView fullscreen container.
- If the active source changes before the prompt becomes visible, cancel the previous pending timer and start a fresh five-second interval for the new source.
- If the source changes after the prompt is visible, keep the same persistent dialog open without resetting or stacking it; Accept/Decline applies to the latest active source observed by the bridge.
- If fullscreen exits before the active source's timer expires, cancel the pending prompt.
- **VP-AC-54:** Change the active video source during the pre-prompt five-second interval. Confirm the previous timer is canceled, the new source receives a full five-second interval, and no early or duplicate prompt appears. Exiting fullscreen before the new interval expires must cancel it.

## 21. Offline Player Activity resume lifecycle — 2026-12-01

- Offline file/package validation and integrity checks remain on the existing persistence worker and must complete before the Player is started.
- If validation completes before VideoPlayerActivity.onResume(), defer the single validated Player-start request until onResume. Consume and clear the pending request before invoking the existing shared Player.
- If validation completes after the Activity is already resumed, start through the same existing shared Player path.
- If the Activity is destroyed before a deferred start is consumed, clear the pending request; never start Player UI against a destroyed/finishing Activity.
- Do not add another Player, engine, repository, database, transfer manager or alternate playback path. Preserve Media3 preparation callbacks and the HLS PENDING_PLAYER_VALIDATION → READY gate.
- Implemented in VideoPlayerActivity.kt, commit 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- Android Build #1161 (run 46628478957) passed on this exact source head after retrying a transient Maven Central HTTP 429 dependency-resolution failure. The successful latest-attempt job 142578135728 passed lint, debug build, unit tests, KVM, Android 16 instrumentation and install/launch smoke.
- VP-AC-55: Open an offline asset while validation is still pending and verify the Player starts once, only after the Activity is resumed. In a separate run, destroy/finish the Activity before validation completes and verify the deferred Player start is discarded. Execute only after the authorized 0.1.7 update is installed and its version/build recorded.


## 22. CEO-approved immediate Online fullscreen takeover correction — 2026-12-01

This section supersedes the five-second Save Offline prompt and Accept/Decline-gated takeover behavior in Sections 2, 14, and 19.

### Required Online behavior

- Inline/small website video remains in the website's own player.
- When the active WebView video enters native fullscreen, RAIN immediately attempts to hand off the active supported source to the existing shared RAIN Player. Do not wait five seconds and do not show a Save Offline consent dialog as a prerequisite to playback takeover.
- Also attempt takeover when the active source notification arrives after the WebView has already entered fullscreen. This covers either event ordering: video source notification before fullscreen, or fullscreen before the source notification.
- Keep the current exact-source validation, per-WebView/element/source handoff identity, pending-handoff de-duplication, and JavaScript pause confirmation. Do not pause or hide the website video until the RAIN handoff has validated and the page confirms that the exact active element/source was paused.
- If source validation or the exact-source pause confirmation fails, leave website playback recoverable and explain that the source is not supported. Never guess an alternate source.
- Save Offline remains a separate, explicit user action. Starting RAIN Player playback must not enqueue a download or HLS package.
- Exiting RAIN fullscreen returns to the website video at its preserved playback position, subject to the existing restore/resume safety checks.
- Offline video continues to use the same shared RainPlayerView / PlayerEngine / Media3 implementation.

### Security and compatibility

- Preserve all current public-source URL validation, DNS/redirect restrictions, no-WebView-credential-forwarding rules, DRM/SAMPLE-AES/authentication/paywall/token/private-source restrictions, and website fallback behavior.
- Do not broaden the supported format/decoder matrix without separate approval.
- Do not add a second Player, engine, repository, database, transfer manager, or parallel playback architecture.

### Acceptance criteria

- **VP-AC-56:** Inline playback remains in the website player; no takeover occurs until native fullscreen is entered.
- **VP-AC-57:** If the source notification arrives before fullscreen, entering fullscreen immediately attempts RAIN takeover without a timer or Save Offline dialog.
- **VP-AC-58:** If fullscreen is entered before the source notification, the later active-source notification immediately attempts RAIN takeover.
- **VP-AC-59:** The takeover path does not enqueue an offline save task or show a Save Offline prompt.
- **VP-AC-60:** Unsupported, opaque, DRM-protected, or otherwise unsafe sources remain playable/recoverable through the website player and produce a truthful limitation message.
- **VP-AC-61:** A successful takeover pauses the exact website video element/source before RAIN Player starts; a failed/stale pause confirmation does not hide or interrupt the website video.
- **VP-AC-62:** Closing RAIN Player restores the website video element and its prior playback position without duplicate players or repeated handoff loops.
- **VP-AC-63:** On a seekable non-Live video, horizontal swipe previews the target playback time and commits the seek on release; vertical swipes continue to control brightness/volume, and non-seekable/Live sources are not scrubbed.


## 23. CEO-approved broad media compatibility specification and plan — 2026-12-01

This section supersedes the earlier “keep FFmpeg/decoder extensions out of scope” wording in Sections 5.3 and 5.4. The CEO approved Option B (Media3 + FFmpeg Extension) with broad compatibility scope and subsequently authorized implementation of all related files on 2026-12-01. Section 24 records the implemented scope and remaining verification gates.

### 23.1 Objective and architecture boundary

- Expand RAIN Player to the widest practical range of local video/audio files and supported online media, with honest capability reporting rather than a universal-playback promise.
- Retain AndroidX Media3/ExoPlayer as the primary engine behind the existing `PlayerEngine`, `Media3PlayerEngine`, and shared `RainPlayerView`.
- Keep Online and Offline playback on the same engine and Player UI. No second Player, second engine, parallel repository, custom FFmpeg playback stack, backend, cloud service, paid SDK or API key.
- Integrate the Media3 FFmpeg **audio decoder extension** only after the source/toolchain/ABI/licensing gate. Platform decoders remain preferred; FFmpeg is a fallback for explicitly enabled audio codecs.
- Do not weaken existing source validation, DNS/socket/redirect checks, credential-free request policy, Offline consent, storage validation, HLS protections or website fallback.

### 23.2 Critical technical limitation

The official Media3 FFmpeg module supplies an `FfmpegAudioRenderer` for **audio decoding**. It is not a universal video decoder and does not automatically add FFmpeg demuxers for every container. Therefore:
- FFmpeg can expand audio codec support only for media that the existing Media3 extractor/source path can read.
- Video decoding remains dependent on Android platform decoders or separately evaluated Media3 decoder extensions (such as AV1/VP9 where supported).
- MKV, AVI, MOV, WMV, FLV and other containers are not guaranteed merely by adding FFmpeg audio decoding; each needs a verified Media3 extractor path and supported contained codecs.
- A full FFmpeg demuxer plus video-decoder fallback would be a different architecture/technical scope and is not included in this approval.

### 23.3 Compatibility matrix and priorities

Maintain four evidence states: **Verified**, **Conditional/device-dependent**, **Investigating**, and **Unsupported/out of scope**.

| Area | Priority formats / technologies | Required investigation |
|---|---|---|
| Containers P0 | MP4, M4V, fragmented MP4, WebM, MPEG-TS/HLS segments | Regression-test existing Media3 paths and common stream combinations. |
| Containers P1 | MKV/Matroska, MPEG-PS, MP3, Ogg, WAV, ADTS AAC, FLAC, AMR | Confirm Media3 extractor support and test real container + codec pairs. |
| Containers P2/P3 | MOV, 3GP, AVI, ASF/WMV, FLV, VOB, M2TS, RM/RMVB, MXF, DV | Investigate extractor availability, sample legality, maintenance and performance before committing. |
| Video P0 | H.264/AVC, H.265/HEVC, VP8, VP9, AV1 | Test profiles, levels, bit depth, resolution, frame rate, HDR and device hardware decoder support. |
| Video P1/P2 | MPEG-1/2, MPEG-4 Part 2, H.263, MJPEG, VC-1, Theora, ProRes, DNxHD/DNxHR, FFV1, raw video | Investigate per extractor/decoder path; do not attribute video decoding to the FFmpeg audio extension. |
| Audio P0 | AAC, MP3, PCM/WAV, FLAC, Opus, Vorbis, AMR | Platform first; evaluate FFmpeg fallback for exact gaps. |
| Audio P1 | AC-3, E-AC-3, DTS/DTS-HD, ALAC, WMA | Verify FFmpeg decoder availability, output behavior, licensing and sample support. |
| Audio P2 | TrueHD/MLP, IAMF, MPEG-H and specialist codecs | Individual technical and legal review; no blanket support claim. |
| Subtitles | WebVTT, TTML, SRT, ASS/SSA, PGS, VobSub, DVB, CEA-608/708 | Verify embedded and external flows separately; bitmap/legacy formats require renderer and UI validation. FFmpeg audio does not render subtitles. |
| Streaming | HLS VOD/Live, HTTP(S) progressive, MPEG-DASH/MPD, SmoothStreaming, RTSP/RTP, RTMP | HLS and HTTP retain current security path; evaluate DASH module, SmoothStreaming status and RTSP sample limits individually. RTMP is separate investigation. |
| HDR / advanced | HDR10, HDR10+, HLG, Dolby Vision, 10-bit/high-resolution profiles | Conditional on extractor, decoder, Android version, display and device thermal/performance limits. |

### 23.4 FFmpeg build and licensing gate

No FFmpeg binary may be distributed until all of the following are documented and reviewed. Integration into the development branch is permitted only after its exact provenance, checksum, decoder configuration and ABI evidence are pinned:
1. Pin exact Media3 source revision, FFmpeg revision, NDK, CMake, Ninja, compiler flags, enabled decoders and target ABIs.
2. Build reproducibly from source; do not rely on an unaudited third-party AAR or prebuilt binary.
3. Prefer an LGPL-compatible configuration. Do not enable `--enable-gpl`, `--enable-version3`, or `--enable-nonfree`, or include GPL-only external libraries, without a separate explicit owner/legal decision.
4. Audit every enabled FFmpeg component and external library because optional components can change the resulting license.
5. Review LGPL obligations for the exact Android package/linking arrangement, including corresponding source, build/configuration instructions, notices, modifications and whether users can replace/relink the LGPL library as required. If compliance cannot be demonstrated, do not ship.
6. Add required third-party notices and FFmpeg attribution/source location after review.
7. Assess codec patent/licensing questions separately from open-source copyright licenses. Patent exposure varies by codec, jurisdiction, distribution and commercial use; no blanket patent-free claim is allowed.
8. Record APK/native library size per ABI, 16 KB page-size compatibility, load behavior and crash/ABI coverage.

This is an engineering checklist, not legal advice. Any unresolved LGPL/GPL/nonfree or patent issue is a stop-ship gate.

### 23.5 Device, ABI and performance plan

- Inspect actual minSdk, ABI filters and NDK toolchain before choosing native build targets.
- Prioritize the owner's current phone ABI first; include other ABIs only when the app officially builds and tests them.
- Verify native library loading per ABI and graceful fallback if the optional renderer cannot load.
- Measure baseline vs extension APK size, startup, first-frame/first-audio time, seek latency, CPU, memory, battery and thermal behavior.
- Test long-duration, high-resolution and high-bitrate files. Software audio decoding must not be confused with software video decoding.
- Keep hardware video decoding preferred. Do not raise minSdk or change Application ID, version/signing metadata, Keystore, Signing Certificate or Release workflow under this task.

### 23.6 Test plan

**Phase A — inventory (no implementation):**
- Inventory current Media3 version, extractors, renderers, decoder modules, minSdk, ABI filters and APK size.
- Map each target format to an official extractor and decoder path.
- Identify concrete gaps using lawful redistributable, public-domain or self-generated samples.
- Record sample provenance/license, SHA-256, container, video/audio codecs, profiles, bit depth, resolution, frame rate, channels, subtitle and encryption status.

**Phase B — isolated FFmpeg audio proof of concept (only after review):**
- Use the pinned Media3 FFmpeg audio extension with only the approved audio decoders, after the provenance/toolchain gate.
- Integrate it into the existing `Media3PlayerEngine` renderer factory, with platform renderer preferred and FFmpeg fallback.
- Verify native library load and prove the intended FFmpeg renderer is selected for a known platform-unsupported audio sample.
- Verify ordinary platform playback remains functional if the extension is missing or fails to load.

**Phase C — automated regression:**
- Test extractor recognition, preparation, first video frame/first audible sample, A/V sync, play/pause/seek/duration/end, track/subtitle selection, malformed/truncated files, repeated open/close and lifecycle.
- Test Online/Offline parity through the same Player.
- Run regression coverage for HLS, downloads, storage validation, source security and website fallback.

**Phase D — physical-device acceptance:**
- Install only an owner-authorized update over the existing app; never uninstall or clear data.
- Record app version/build, Android version, device model, ABI and decoder names.
- Run P0 samples first, then P1/P2 samples; test long playback and thermal/performance.
- Mark a combination Verified only after automated and relevant physical-device evidence is recorded. Otherwise keep it Conditional or Investigating.

### 23.7 Acceptance criteria

- **FC-AC-01:** Existing shared Player architecture remains intact for Online and Offline.
- **FC-AC-02:** Platform decoders remain default/preferred.
- **FC-AC-03:** FFmpeg audio extension is built from pinned source with only approved audio decoders.
- **FC-AC-04:** A representative audio sample requiring FFmpeg plays through the existing Media3 engine and evidence confirms the renderer used.
- **FC-AC-05:** Missing/failed FFmpeg native loading does not crash ordinary platform-supported playback.
- **FC-AC-06:** No format is marked Verified without representative samples and recorded device/runtime evidence.
- **FC-AC-07:** Container, video/audio codec, profile, subtitle, encryption and device limitations are reported accurately.
- **FC-AC-08:** FFmpeg license, corresponding source, build and notice obligations are reviewed before distribution.
- **FC-AC-09:** No unapproved GPL/nonfree component, DRM/access-control bypass, credential forwarding, paid SDK or cloud dependency is introduced.
- **FC-AC-10:** Existing source validation, Offline consent, downloads, HLS security, storage controls and website fallback do not regress.
- **FC-AC-11:** APK size, ABI support, 16 KB page alignment, performance, memory, battery and thermal results are recorded.
- **FC-AC-12:** Exact-head CI passes; physical-device acceptance is tracked separately.
- **FC-AC-13:** No Keystore, Signing Certificate, Application ID, Release workflow, Official APK publication, GitHub Release or PR merge change occurs without separate owner approval.
- **FC-AC-14:** Local video selection uses Android Storage Access Framework `content://` grants, launches the existing shared Player, requests no broad storage permission, and preserves secure-screen behavior.
- **FC-AC-15:** A selected or downloaded direct video must pass bounded container/MIME agreement before Player preparation; unsupported or mismatched containers are rejected without weakening source-security checks.
- **FC-AC-16:** A direct Offline download remains `PENDING_PLAYER_VALIDATION` until the shared Media3 Player reaches `STATE_READY`, then the repository rechecks managed path, container, size and SHA-256 before READY.
- **FC-AC-17:** A codec/profile prepare failure does not falsely classify an otherwise integrity-valid direct file as corrupted; it remains pending and can be retried or removed.
- **FC-AC-18:** Exact latest-head CI passes lint, build, unit tests, FFmpeg native-load instrumentation, Android 16 instrumentation and install/launch smoke tests; physical-device evidence remains separate.

### 23.8 Work order

1. Record the compatibility inventory, exact pinned decoder list, ABI list, artifact size and licensing evidence.
2. Integrate the FFmpeg audio extension into the existing Media3 engine only after provenance/checksum and engineering review.
3. Expand extractors and local file access only for formats supported by Media3's documented extractors; keep uncertain formats Investigating.
4. Run exact-head CI and review the complete diff.
5. Consolidate approved Player work on the current Player PR for one review/merge decision. PR merge remains separately controlled by owner approval.


## 24. Owner authorization and implementation record — 2026-12-01

The owner explicitly authorized implementation and edits to every file related to this RAIN Player scope. This section supersedes any earlier “planning only / no dependency implementation” statements in Section 23 and the handoff documents. The authorization does not waive the license, source-security, CI or physical-device acceptance gates.

### 24.1 Implemented Media3 + FFmpeg integration

- Kept the existing `PlayerEngine`, `Media3PlayerEngine`, `RainPlayerView` and shared Online/Offline playback path.
- Added the pinned Media3 FFmpeg audio decoder AAR `flowvid-media3-ffmpeg-v1.11.1-1.aar` from the versioned FlowVid release.
- Pinned AAR SHA-256: `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c`.
- Pinned Media3 source commit: `8c6678b657ede1e7883fc164ef73ed483c7796c3` (1.11.1).
- Pinned FFmpeg source commit: `3f92512fd1fd6f5e6d6eb45a156c352835314d69` (release/6.0).
- Pinned NDK: `28.2.13676358`; ABIs: arm64-v8a, armeabi-v7a, x86 and x86_64.
- Approved FFmpeg audio decoders in this artifact: AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD. The build includes no FFmpeg video decoder, encoder, demuxer, GPL or nonfree component.
- Enabled Media3's extension renderer mode `ON`, which keeps Android platform renderers preferred and uses the FFmpeg renderer as fallback.
- Added a pre-build SHA-256 verification task so a changed or substituted AAR fails the build.
- Added an Android instrumentation test that loads the native library and verifies the approved audio decoder MIME types while confirming H.264 is not provided by this FFmpeg artifact.
- Added the LGPL 2.1, Apache 2.0, FlowVid NOTICE and MIT build-tooling license texts to app assets and an in-app Settings → Open-source licenses viewer.
- Public distribution remains blocked pending final legal review of LGPL Section 6 relinking/source obligations and codec patent exposure. The upstream AAR is pinned by source provenance and SHA-256 but has not been independently rebuilt by RAIN CI. The CI workflow does not upload the debug APK while this distribution gate remains open. No Official APK or GitHub Release is authorized.

### 24.2 Implemented container and local-file compatibility

The existing Media3 default extractors are used; no custom container parser or second player was added.

- Direct local/online containers now admitted after MIME and bounded signature agreement: MP4/QuickTime/3GP-family, WebM, Matroska (MKV), AVI, FLV, MPEG-TS and MPEG-PS.
- Media3's constant-bitrate seeking option is enabled for extractors that support approximate seeking. FLV and some CBR formats may still have limited or no precise seeking.
- ASF/WMV are not enabled because the current Media3 extractor set does not establish support for them. Keep them Investigating rather than advertising support.
- The Offline Videos library now provides a system document picker for user-selected local video files. It uses Storage Access Framework `content://` read grants and does not request broad storage permissions or copy user files into RAIN storage.
- Selected local files use the existing `VideoPlayerActivity`, `RainPlayerView` and `Media3PlayerEngine`. The file must pass a bounded container signature/MIME check; Media3 must then successfully prepare it.
- Online direct-source validation now recognizes the listed public container types only after existing HTTPS/public DNS, redirect, credential-query, MIME and signature checks. HLS keeps its existing dedicated security and package paths.
- Unsupported codecs/profiles, damaged files, inaccessible content URIs and protected sources remain unsupported with a truthful error; no DRM, authentication, token or paywall bypass is added.

### 24.3 Direct-download READY gate

- Direct file downloads now finish in `PENDING_PLAYER_VALIDATION`, not READY.
- The completed file is atomically promoted inside managed storage, and its container, MIME, size and SHA-256 are recorded.
- The first open must reach Media3 `STATE_READY` through the existing shared Player. The repository then rechecks the managed path, container, size and SHA-256 before promoting to READY.
- A direct-file Media3 prepare failure does not by itself mark the file corrupted, because the failure may be an unsupported codec rather than damaged bytes. The record remains pending and the UI reports that the file may be unsupported or damaged. Container/MIME/path/size/SHA-256 integrity failures still mark it corrupted. Existing HLS pending-package prepare-error handling is unchanged.
- Legacy READY records remain readable when their stored MIME is valid; a missing legacy MIME can be inferred from the detected container.
- HLS retains its existing package graph/integrity → pending → shared-player prepare → second integrity check → READY gate.

### 24.4 Remaining evidence gates

- Exact latest-head Android CI must pass, including the FFmpeg native-load instrumentation test, lint, unit tests, Android 16 instrumentation and install/launch smoke tests.
- Physical-device acceptance is separate and remains pending until an owner-authorized update is installed over the existing app. Record exact app build, device/Android version, ABI, selected decoder, representative sample hash and playback result.
- Verify each codec/container combination individually; a successful FFmpeg native load is not proof that every media sample plays.
- The current local picker is for video containers; standalone audio-only file families (MP3/Ogg/WAV/FLAC/AMR) and external subtitle-file import are not included in this implementation. Audio codecs are supported as tracks inside supported video containers where the platform or pinned FFmpeg audio renderer can decode them.
- Record APK size impact, native library ABI loading, 16 KB page alignment, CPU/memory/battery/thermal behavior and long-playback stability.
- Do not change Keystore, Signing Certificate, Application ID, version metadata or Release workflow. No PR merge, Official APK or GitHub Release occurs without separate owner approval.


## 25. PR #87 merge and current Player implementation status — 2026-12-02

This section supersedes earlier statements in this specification that PR #87 is open/unmerged or that its exact-head CI is pending. Historical source-review snapshots are retained.

- **PR:** #87 — `feat(player): expand shared RAIN Player compatibility and fullscreen handoff`.
- **Tested PR head:** `a4334cb0b7ae947b774698fb3d1524f31ae144b6`.
- **Merge:** squash merge commit and current main HEAD `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`.
- **Exact-head CI:** Android Build #1294 / run `46724898697` passed lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation and install/launch smoke.
- **Integrated behavior:** supported Online website fullscreen enters the existing shared RAIN Player immediately, regardless of whether the source bridge message arrives before or after fullscreen. The previous five-second Save Offline prompt is removed from takeover; Save Offline remains a separate explicit action. Exact-source validation and website pause confirmation remain required; unsupported sources stay on the website player.
- **Player controls:** horizontal swipe seeking is available only for seekable, non-live media. Existing double-tap seek, vertical brightness/volume gestures, PiP and shared Online/Offline engine remain.
- **Media compatibility:** platform decoders remain preferred. The pinned FFmpeg extension is an audio fallback for AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD only; it adds no FFmpeg video decoder or general container demuxer. Container preflight covers MP4/QuickTime/3GP, WebM/Matroska, AVI, FLV, MPEG-TS and MPEG-PS. ASF/WMV remain unsupported/unverified.
- **Local files and Offline readiness:** the SAF picker opens granted `content://` video sources through the existing shared Player. Direct downloads remain `PENDING_PLAYER_VALIDATION` until Media3 reaches `STATE_READY`, then path/container/size/SHA-256 are revalidated before READY. Codec prepare failure alone does not falsely mark an integrity-valid direct file corrupted.
- **Remaining evidence:** real-device codec/container matrix, takeover event-order/restore, seeking, local picker, ABI/native load, 16 KB alignment, APK size, performance, memory, battery, thermal and long-playback stability remain untested. Do not claim universal format support.
- **Distribution gate:** LGPL corresponding-source/relinking, same-location source offer, notices/terms and codec-patent review remain OPEN for public distribution. This is not legal clearance and is separate from GitHub merge status.
- No application ID, Keystore, Signing Certificate, version metadata or Release workflow change was made by PR #87. No Official APK/GitHub Release was created.


## 26. Current integrated Player status — 2026-12-04

- PR #87's shared Player/Media3/Offline validation work and PR #93's sequential eight-method online detection pipeline are both integrated in `main`.
- Android Build #1419 / run `47009008383` and Signed Release Verification #34 / run `47009008591` passed on exact merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57`.
- The FFmpeg extension remains an audio fallback for the documented codecs only; it does not add a universal video decoder or general demuxer. Codec/container/device combinations require actual evidence.
- All seven website playback cases, actual codec/container matrix, player handoff/restore, local picker, offline package, background/reboot/OEM behavior and Phase 6 remain Not run on the physical phone.
- The open LGPL corresponding-source/relinking, same-location source offer, notices/terms and codec-patent gates remain mandatory before any public Official APK/GitHub Release.
- The current signed artifact is 0.1.8 / versionCode 9, the same as the owner-confirmed installed version. The next planned candidate is 0.1.9 / code 10; do not change version metadata until the full pre-update audit is complete.
