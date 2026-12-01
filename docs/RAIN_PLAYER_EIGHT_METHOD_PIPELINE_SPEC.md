# RAIN Player — Eight-Method Sequential Detection & Playback Pipeline

- **Repository:** `phukthaisongp1-collab/Rain`
- **Platform:** Android / Android WebView
- **Status:** Owner-approved architecture direction; technical specification for review. No application code changed by this document.
- **Related specification:** [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md)
- **Master tracker:** [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- **Last updated:** 2026-12-02

## 1. Owner-approved objective

RAIN must evaluate all eight advisor-recommended methods through one coordinated pipeline, in this exact order:

1. HTML5 Video Detection
2. HLS Streaming Support
3. Network Video Detection
4. HTTP Headers / Referer / Cookies
5. External Players
6. Iframe Video Detection
7. Browser Extensions / Userscripts techniques
8. Blob / Media Source Extensions (MSE)

The user must not have to choose or manually run each detection method. The pipeline starts at method 1 and advances to the next method when the current method cannot provide a safe, usable playback handoff.

The target is still the existing **single shared RAIN Player** inside RAIN Browser. This specification does not authorize a second Player, a second playback engine, or an Android-wide player takeover.

## 2. Existing architecture to preserve

The implementation must extend the current architecture and confirm exact integration points before coding:

- `MainActivity.kt` owns browser lifecycle, active WebView/tab, fullscreen state and Online Player handoff.
- `WebViewFactory.kt` owns WebView setup and passive resource-request observation.
- `VideoPlaybackSourceResolver.kt`, `VideoSourceValidator.kt`, HLS validators/fetchers and existing URL/network policies decide whether a source is eligible.
- `HlsPlaylistRegistry.kt` records observed HLS candidates under the existing policy.
- `RainPlayerView.kt` is the shared Online/Offline Player UI.
- `PlayerEngine` and `Media3PlayerEngine.kt` are the existing playback abstraction and primary engine.

Do not create another Player UI, engine, repository/database, download manager, or parallel playback architecture. Reuse existing classes and policies wherever possible. Do not modify unrelated browser behavior.

## 3. Pipeline architecture

Introduce one coordinator conceptually named `VideoDetectionPipeline` (final class/file naming must be reconciled with the actual source tree before implementation). Each method is a strategy adapter behind one common contract. The coordinator owns ordering, session identity, cancellation, duplicate prevention, result recording and final fallback.

Conceptual flow:

```text
Active fullscreen video session
            |
            v
    Pipeline Coordinator
            |
            v
  1 HTML5 source detection
            | no safe playable source
            v
  2 HLS source handling
            | no safe playable source
            v
  3 Network observation
            | no attributable safe source
            v
  4 Request-header evaluation
            | cannot safely satisfy request
            v
  5 External-player alternative
            | unavailable / declined / cancelled
            v
  6 Iframe detection
            | no supported safe route
            v
  7 In-app userscript technique adapter
            | no supported safe route
            v
  8 Blob / MSE feasibility adapter
            |
            +---- supported exact source -> shared RAIN Player
            |
            +---- exhausted -> restore / retain website player
```

The coordinator must be asynchronous and lifecycle-aware. It must not block the UI thread. Every attempt is associated with a stable playback-session identity containing, at minimum, the originating WebView/tab, active video identity when available, exact source identity when available, and a generation/token that invalidates stale asynchronous results.

### 3.1 Common strategy result

Use a typed result rather than Boolean success/failure. The final Kotlin names may follow existing project conventions, but the semantics must cover:

- `PLAYABLE_SOURCE`: a candidate passed the existing source resolver/security checks and can be attempted by the shared RAIN Player.
- `NO_MATCH`: this strategy found no relevant source.
- `UNSUPPORTED`: the media/site/runtime feature is outside the strategy's safe capability.
- `RETRYABLE_FAILURE`: transient observation or request failure; continue according to the bounded retry policy.
- `USER_ACTION_REQUIRED`: a user decision is required (notably an external-player launch); never silently launch another app.
- `SECURITY_REJECTED`: the candidate violates an existing security rule. Never weaken the rule or retry that rejected candidate through another strategy.

The coordinator advances in the specified order for `NO_MATCH`, `UNSUPPORTED`, and exhausted `RETRYABLE_FAILURE`. It pauses for explicit user action when required. A `SECURITY_REJECTED` candidate is discarded; later strategies may inspect independent candidates only if doing so does not bypass the same rejected source or policy.

A strategy finding a URL is not success. Only a validated source that is successfully handed to the existing shared Player can stop the pipeline.

### 3.2 Playback success gate

Do not stop the pipeline merely because a URL was found, a Media3 item was created, or the Player entered buffering.

A native handoff is successful only after:
1. the candidate passes the existing resolver and security validators;
2. the active source/session is rechecked to reject stale candidates;
3. the website element is paused successfully under the existing handoff policy;
4. the shared Player reaches a valid prepared/ready state; and
5. actual playback is evidenced (video first-frame/render evidence, or audio playback progression where no video frame is expected).

If the Player reports a preparation/playback error or fails to produce playback evidence within a bounded start policy, release the failed attempt, restore website playback safely, record the reason, and continue to the next eligible strategy. The timeout and retry limits must be explicit constants with unit tests; their values must be chosen from current Media3 behavior and test evidence, not guessed.

Never allow two players to remain audible or visibly active for the same session. A successful RAIN Player handoff ends the pipeline immediately.

## 4. Eight strategies and their exact responsibilities

### Method 1 — HTML5 Video Detection

- Inspect the active same-document `HTMLVideoElement` and its exact `currentSrc`, `src`, and child `source` elements.
- Preserve the existing event listeners, source-change tracking, fullscreen gating, active-tab ownership and duplicate suppression.
- Improve dynamic element/source observation only where tests demonstrate a gap; avoid duplicate bridge installation.
- Submit only exact, current source candidates to the existing resolver.
- This method is the first attempt and must remain the preferred path.

### Method 2 — HLS Streaming Support

- Reuse the existing HLS candidate registry, playlist fetcher/validator, secure HTTP client and Media3 HLS playback path.
- Support only HLS forms that pass the existing validators and Media3/device capability checks.
- Do not treat every observed `.m3u8` request as playable; validate the playlist and its referenced resources under current URL/DNS/socket/redirect rules.
- Do not add DASH, DRM, token extraction or new streaming protocols through this task.

### Method 3 — Network Video Detection

- Continue passive observation of media request URLs such as MP4, WebM and HLS without consuming, rewriting, blocking or replacing WebView responses.
- A network candidate may be used for native handoff only when it can be safely and deterministically attributed to the active playback session. An unrelated page request or page-wide resource-timing entry is not proof of ownership.
- Do not buffer full responses, intercept credentials, infer a source from filename alone, or weaken WebView navigation/security policy.
- If ownership cannot be established, record the observation as diagnostic-only and continue.

### Method 4 — HTTP Headers / Referer / Cookies

- Diagnose whether a validated source fails because Media3's request differs from the website's request.
- Reuse the existing HTTP client and request validation. Add only explicitly allow-listed, non-secret headers when a documented source/test proves they are required and safe.
- **Do not forward WebView cookies, Authorization headers, bearer tokens, signed credentials, session identifiers or other secrets into Media3.** Do not scrape or persist them.
- Referer forwarding is not automatic. It requires a separate narrowly scoped policy, privacy/security review and tests before implementation.
- If a source requires credentials or protected access that the existing policy does not permit, classify it as unsupported and keep website playback. Do not bypass authentication, paywalls, anti-bot controls or DRM.

### Method 5 — External Players

- Evaluate installed compatible external players and test explicit URL handoff as a user-selected alternative.
- This method is **not** a successful RAIN Player handoff and must never be reported as native RAIN playback.
- Android external-app launch requires a clear user action/consent. No silent launch, no repeated chooser, and no automatic app switching.
- If no compatible app exists, the user declines, or the external handoff is cancelled/fails, resume the same pipeline at method 6 without duplicating the active website session.
- If the user launches an external player, suspend the in-app pipeline for that session; do not claim that methods 6–8 were executed during external playback. On return, require a fresh valid session check before any retry.
- Preserve the website player as the recoverable fallback.

### Method 6 — Iframe Video Detection

- Determine whether a relevant video is inside a same-origin or cross-origin iframe and record the distinction.
- Same-origin access may be considered only through a narrowly scoped, origin-validated mechanism supported by the current WebView design.
- Cross-origin iframe DOM access is not assumed. Do not loosen `WebMessageOriginPolicy`, inject a broadly callable native bridge, or use `addJavascriptInterface` as a shortcut; Android's bridge is exposed to frames and has caller-origin limitations.
- Passive network observation may provide diagnostic evidence, but it does not grant permission to control an iframe player.
- Unsupported/cross-origin cases continue to method 7 and ultimately preserve website playback.

### Method 7 — Browser Extensions / Userscripts Techniques

- Android WebView is not a desktop extension host. Do not claim that Tampermonkey, 128 Player or desktop extensions can be installed or run directly inside RAIN.
- Study their public, lawful detection/DOM-integration techniques and evaluate whether a small, reviewed **RAIN-owned in-app script adapter** can safely apply a technique to a supported page.
- Any site-specific script must be narrowly scoped, origin-restricted, versioned, testable, and disabled by default until its behavior and security are reviewed.
- Do not execute arbitrary downloaded scripts, inject scripts into protected/cross-origin frames, or imitate extension APIs that Android WebView does not provide.
- If no safe compatible in-app adaptation exists, return `UNSUPPORTED` and continue to method 8.

### Method 8 — Blob / Media Source Extensions (MSE)

- Inspect only metadata and lifecycle signals that are safely available for the active video element.
- A `blob:` URL is an opaque object URL, not a transferable network media URL. MSE may consist of appended media segments and does not necessarily expose one complete source URL.
- Explore a handoff only if an exact underlying public source can be proven to belong to the active video session through a documented, safe interface.
- Do not read arbitrary browser memory, dump MediaSource buffers, guess using unrelated PerformanceResourceTiming entries, reconstruct encrypted streams, extract DRM-protected content, or bypass site access controls.
- If exact source ownership cannot be proven, return `UNSUPPORTED`. The website player remains the final fallback.

## 5. Session lifecycle, ordering and recovery

- Start the chain only for the existing approved takeover trigger (currently native WebView fullscreen); do not change inline playback behavior in this task.
- Execute strategies sequentially, not concurrently, so ordering and evidence remain deterministic.
- Cancel outstanding work when the user exits fullscreen, changes tab, navigates away, closes the tab, changes the active source, or destroys the WebView/Activity.
- Ignore late callbacks from stale session generations.
- Do not restart from method 1 repeatedly for the same unchanged source after all methods have been exhausted. A genuinely new source/session may start a new chain.
- Keep the website player playing until a validated native handoff is ready to commit, then pause it using the existing exact-source check. If the native attempt fails, restore website playback only if the same source/session is still active.
- Ensure all cleanup paths release Player/Media3 resources and restore UI/fullscreen state.
- A failed method must not corrupt tab ownership, navigation state, the website URL, or the current video source.

## 6. Diagnostics and evidence

For each session, record a privacy-safe diagnostic trace:

- session generation and strategy number/name;
- strategy outcome and sanitized reason code;
- candidate media type/format (not credentials or full signed URLs);
- resolver/security decision category;
- Player preparation/playback result;
- elapsed attempt time and whether website playback was restored.

Never log full query strings, cookies, authorization values, signed URLs, tokens, or personal page data. Diagnostics must be bounded and must not persist secrets.

The project tracker must report each method independently as Not started / In progress / Passed / Partial / Unsupported by design / Blocked, and report end-to-end pipeline acceptance separately.

## 7. Acceptance criteria

- **PIPE-01:** All eight strategies are registered in the exact owner-approved order 1–8.
- **PIPE-02:** One coordinator controls strategy progression; the UI does not ask the user to select detection methods.
- **PIPE-03:** A strategy cannot claim success solely from detecting a URL.
- **PIPE-04:** Only the existing shared `RainPlayerView` / `PlayerEngine` / Media3 path is used for native playback.
- **PIPE-05:** A validated source that successfully starts in RAIN Player stops the pipeline immediately.
- **PIPE-06:** An unsupported, no-match or exhausted transient attempt advances to the next strategy without duplicate handoff or stale callbacks.
- **PIPE-07:** Security-rejected sources are not retried through another strategy to bypass policy.
- **PIPE-08:** Website playback remains recoverable after all methods fail or a native Player attempt fails.
- **PIPE-09:** External-player launch is explicit user consent, is reported as external playback, and does not count as RAIN Player success.
- **PIPE-10:** Desktop extensions are not represented as Android WebView capabilities; only reviewed in-app adaptations may be attempted.
- **PIPE-11:** Cross-origin iframe and Blob/MSE limitations remain fail-closed unless exact safe source ownership is demonstrated.
- **PIPE-12:** No WebView Cookie/Authorization/token forwarding, DRM bypass, paywall bypass, or protected-source extraction is introduced.
- **PIPE-13:** Source/session changes, tab changes, navigation, fullscreen exit and Activity destruction cancel or invalidate stale work.
- **PIPE-14:** Unit tests cover strategy order, each result type, fallback progression, early success, error/timeout, user cancellation, stale sessions, duplicate suppression and website restoration.
- **PIPE-15:** WebView instrumentation tests cover supported HTML5/HLS fixtures, dynamic source changes, request observation, iframe boundaries and Blob/MSE fail-closed behavior.
- **PIPE-16:** Exact-head CI passes before GitHub implementation is considered complete. Physical-device acceptance remains a separate post-update workstream.

## 8. Implementation phases

1. **Phase A — Baseline and contract:** re-audit current main source and tests; map each existing capability to the eight strategies; finalize coordinator/result/session interfaces without changing behavior.
2. **Phase B — Coordinator and tests:** add the sequential coordinator and deterministic unit tests, initially routing existing HTML5/HLS paths through it without regressions.
3. **Phase C — Network and request diagnostics:** improve safe candidate attribution and request-difference diagnostics; preserve passive WebView observation and credential restrictions.
4. **Phase D — Iframe and in-app script feasibility:** implement only safe, origin-limited adaptations supported by WebView; classify unsupported cases explicitly.
5. **Phase E — Blob/MSE feasibility:** prototype only exact-source association; otherwise record a tested unsupported disposition.
6. **Phase F — External player alternative:** add explicit, user-controlled external handoff as a separate outcome and verify return/cancel recovery.
7. **Phase G — Integrated verification:** run unit/instrumentation tests, lint, build and exact-head CI; update the project tracker and handoff. Device acceptance starts only after an authorized update is installed.

The phase order is an implementation work plan. The runtime strategy order remains the exact 1–8 order in Section 1.

## 9. Scope and protected boundaries

This is a Player-only task. Preserve current RAIN app identity, visual theme, browser security, download consent, existing Player controls, tab behavior and fullscreen trigger. No new backend, paid service, API key, cloud dependency, or new general-purpose browser extension platform.

This specification does not authorize:
- changing Android Keystore, Signing Certificate, application ID, version metadata or Release workflow;
- publishing an Official APK/GitHub Release or pushing a tag;
- DRM decryption, credential/token extraction or forwarding, paywall/anti-bot/access-control bypass;
- weakening URL, DNS, socket, WebMessage origin or WebView security policies;
- silently launching external apps;
- changing inline-video behavior or unrelated browser functionality;
- merging a PR without the required owner approval.

## 10. Open implementation decisions to resolve from source/tests

Before source-code changes, the Developer must document:
1. The exact existing handoff entry point and which current HTML5/HLS code paths can be wrapped without changing behavior.
2. The safest existing Media3 signal for first-frame/audio-progress evidence and the integration cost of adding it.
3. A defensible bounded start timeout and retry count, supported by tests.
4. Whether network-observed candidates can be deterministically associated with an active video element in current WebView callbacks.
5. Which, if any, non-secret request headers can be supported without forwarding WebView credentials.
6. Whether same-origin iframe support is possible under the existing origin policy.
7. Whether a RAIN-owned script adapter has a real use case that cannot be covered by the current bridge.
8. The exact UX for explicit external-player consent and return/cancel recovery.

If any decision conflicts with the current approved security model or cannot be resolved from source and tests, stop and ask the owner/PM before implementation. Do not invent a capability or weaken an existing control.


## 11. Implementation status — 2026-12-02

This section records the first integrated implementation pass. It does not override the acceptance criteria in Section 7 or claim physical-device acceptance.

| Method | Current implementation status | Safe capability / limitation |
|---|---|---|
| 1. HTML5 Video Detection | Implemented | Main-document active video source, dynamic element/source mutation observation, exact-source resolver handoff |
| 2. HLS Streaming Support | Implemented | Active video's exact HLS URL is fetched and validated through the existing resolver and Media3 HLS path; unrelated registry entries are not used |
| 3. Network Video Detection | Diagnostic-only / no-match | Passive WebView requests are not reliably attributable to the active video, so no request is promoted to playback |
| 4. HTTP Headers / Referer / Cookies | Unsupported by current policy | No WebView cookies, Authorization, bearer tokens, signed credentials or session IDs are forwarded; Referer needs separate review |
| 5. External Players | Implemented as explicit alternative | Consent prompt, Android chooser, cancel/no-app continuation, suspend while external app is active, resume at method 6 on return |
| 6. Iframe Video Detection | Unsupported by current frame policy | No generic bridge, cross-origin DOM access or relaxation of WebMessageOriginPolicy |
| 7. Browser Extensions / Userscripts | Unsupported pending reviewed adapter | Desktop extensions are not Android WebView features; no arbitrary downloaded scripts |
| 8. Blob / MSE | Unsupported pending exact source proof | Blob URLs remain opaque; no memory inspection, guessing, DRM extraction or protected-source bypass |

### 11.1 Coordinator and playback evidence

- The integrated coordinator enforces the exact method order and one active session per current fullscreen takeover.
- Typed outcomes cover playable source, no match, unsupported, retryable failure, user action required and security rejection.
- Strategy callbacks are de-duplicated; cancellation and session-generation checks reject stale callbacks.
- The existing shared RainPlayerView / Media3 engine is the only native playback path.
- Media3 playback success is reported on rendered video first frame, or audio-only position progression. STATE_READY alone is not treated as success.
- The native startup evidence window is bounded to 6 seconds for this implementation pass. On failure, the website element is restored/resumed and the pipeline advances.
- External-player selection is never counted as RAIN Player success. A launched external player suspends the pipeline until the activity result returns.

### 11.2 Remaining acceptance gates

- Exact-head lint, unit tests, Android 16 instrumentation and install/launch smoke tests must pass.
- The coordinator unit tests do not replace end-to-end website fixtures for HLS, network attribution, iframe, external-player cancellation/return or Blob/MSE boundaries.
- Methods 3, 4, 6, 7 and 8 are intentionally fail-closed/unsupported adapters in this pass. A future capability requires a separate source-backed design and tests; do not weaken security to make these report success.
- Physical-device validation remains separate and has not been performed by this implementation pass.


### 11.3 Verification and remaining acceptance gates — 2026-12-02

The implementation is integrated into the existing fullscreen takeover path and has coordinator regression tests for ordered execution, early native success, failed native handoff, external-player cancellation/suspension/resume, and stale callback cancellation. The HTML5 mutation instrumentation probe covers dynamic main-document video insertion and source changes.

Android Build #1346 / run `46769826582` passed lint, unit tests, Android 16 instrumentation and install/launch smoke tests for commit `65c27fef81adb3587ed29233930f598f2afb0b10`. A subsequent regression test and this documentation synchronization advance the branch; final completion requires a fresh exact-head CI success on the resulting PR head.

This is not universal video extraction. Methods 3, 4, 6, 7 and 8 remain explicit no-match/unsupported paths under current source-attribution and security constraints. Physical-device acceptance and website-by-website compatibility remain separate.
