# RAIN Player — Eight-Method Sequential Detection & Playback Pipeline

- **Repository:** `phukthaisongp1-collab/Rain`
- **Platform:** Android / Android WebView
- **Status:** Owner-approved implementation is merged through PR #93 to `main`; exact-merge Android Build #1419 and Signed Release Verification #34 passed. Seven-site and physical-device acceptance remain pending.
- **Related specification:** [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md)
- **Master tracker:** [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- **Last updated:** 2026-12-04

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
- `USER_ACTION_REQUIRED`: a user decision is required (notably an external-player launch); the result carries a separately validated external candidate and never represents native RAIN playback. Never silently launch another app.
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

- Continue passive observation of WebView GET requests without consuming, rewriting, blocking or replacing responses. Store only validated public HTTP(S) URLs in a bounded, short-lived registry; do not retain request headers or bodies.
- A candidate is eligible only when the exact URL returned by the active video-element query equals an observed request URL in the current session. The registry alone is never a source of playback candidates.
- This exact-element-plus-exact-URL match supports direct media sources even when the initial bridge payload is late. It does not infer ownership from filenames, timing, page-wide resource lists or unrelated requests.
- Do not buffer full responses, intercept credentials, or weaken WebView navigation/security policy. If exact attribution is absent, record no match and continue.

### Method 4 — HTTP Headers / Referer / Cookies

- Method 4 runs only after methods 1–3 fail. It evaluates a narrowly scoped, non-secret Referer fallback; methods 1–3 and 6–8 do not attach page-derived headers.
- The only currently allowed header is an HTTPS same-origin Referer reduced to the origin root (scheme, host and effective port). Page paths, query strings, fragments, user-info and credentials are never forwarded. Cross-origin redirects remove Referer before the next request.
- The policy is covered by unit tests for same-origin reduction, HTTP/cross-origin rejection, secret-header stripping and redirect stripping. The header is passed through the existing validator and Media3 data-source factory.
- **Never forward WebView cookies, Authorization headers, bearer tokens, signed credentials, session identifiers or other secrets.** No cookie scraping or persistence is permitted.
- If the source requires cookies, authentication or protected access, classify it as unsupported and keep website playback. Do not bypass authentication, paywalls, anti-bot controls or DRM.

### Method 5 — External Players

- Evaluate installed compatible external players and test explicit URL handoff as a user-selected alternative.
- This method is **not** a successful RAIN Player handoff and must never be reported as native RAIN playback.
- Android external-app launch requires a clear user action/consent. No silent launch, no repeated chooser, and no automatic app switching.
- Method 5 may offer the active video's exact public direct-media HTTP(S) source even when Media3 rejects its container/codec. It validates a bounded response prefix and redirect chain through RAIN's screened DNS/socket transport, without cookies, Referer, Authorization or other page-derived headers.
- HTML/login pages, DASH, and HLS manifests are not offered externally in this pass. HLS may reference many segment/key/variant hosts whose full redirect/DNS/socket graph cannot be guaranteed by a one-URL external handoff; HLS stays on the native validated method-2 path. Re-enable external HLS only after a separately reviewed complete resource-graph validation design exists.
- If the URL is credential-bearing, resolves to a private/reserved address, redirects to a blocked destination, or requires protected access, do not offer it externally. If no compatible app exists, the user declines, or the external handoff is cancelled/fails, resume the same pipeline at method 6 without duplicating the active website session.
- If the user launches an external player, suspend the in-app pipeline for that session; do not claim that methods 6–8 were executed during external playback. On return, require a fresh valid session check before any retry.
- Preserve the website player as the recoverable fallback.

### Method 6 — Iframe Video Detection

- Detect and query video elements in same-origin iframe documents through the existing read-only top-document enhancement script. Preserve exact element ID, source and revision checks.
- Cross-origin iframe content is explicitly identified as blocked where the browser exposes the frame boundary, but its DOM/source is not read and no control message is sent into it.
- Do not loosen `WebMessageOriginPolicy`, expose a broadly callable native bridge, or use `addJavascriptInterface` as a shortcut.
- Same-origin iframe candidates still pass the shared URL/source resolver. Cross-origin or unattributable cases continue to method 7 and ultimately preserve website playback.

### Method 7 — Browser Extensions / Userscripts Techniques

- Android WebView is not a desktop extension host. Tampermonkey, 1DM browser extensions and desktop extensions are not installed or executed as extensions inside RAIN.
- The reviewed RAIN-owned read-only adapter currently recognizes public APIs for Video.js, JW Player, hls.js and Shaka Player, and accepts a source only when the adapter can prove it belongs to the exact active HTMLVideoElement.
- JW Player variant arrays are not guessed: when the active file is absent, a source is accepted only if exactly one valid URL is present. hls.js must expose the exact bound `media` element and manifest `url`; Shaka must expose the exact `getMediaElement()` and a supported public asset/manifest URL.
- The adapter executes no arbitrary downloaded code, does not inject into cross-origin frames and does not inspect undocumented global objects. Unknown frameworks, ambiguous variants, DASH manifests and protected sources remain unsupported by design.
- Public API references: [hls.js API](https://github.com/video-dev/hls.js/blob/master/docs/API.md) and [Shaka Player](https://github.com/shaka-project/shaka-player).

### Method 8 — Blob / Media Source Extensions (MSE)

- Inspect only metadata and lifecycle signals safely available for the active video element.
- The bridge maps a Blob to its exact originating public URL only when the page calls `fetch(...).blob()` or an XHR with `responseType = "blob"`, then binds that exact Blob to the exact object URL. Object-URL mappings are bounded and removed when `URL.revokeObjectURL` is called.
- A `blob:` URL remains opaque unless that exact mapping exists. MSE-only sources are identified as MSE but are not reconstructed; a manifest exposed through a reviewed hls.js/Shaka adapter is handled by method 7 instead.
- Do not read browser memory, dump MediaSource buffers, guess from unrelated PerformanceResourceTiming entries, reconstruct encrypted streams, extract DRM-protected content or bypass site access controls.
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
- **PIPE-14:** Unit tests cover strategy order, each native strategy's successful candidate path through an injectable resolver, every result type, retryable failure, early success, error/timeout, user cancellation, duplicate bridge callbacks, duplicate candidate suppression, safe-header variants and stale sessions.
- **PIPE-15:** WebView instrumentation tests cover dynamic HTML5/source changes, passive network observation, same-origin/cross-origin iframe boundaries, Video.js/JW Player/hls.js/Shaka adapters, fetch/XHR Blob mapping, object-URL revocation and MSE fail-closed behavior.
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

Earlier Android Build #1346 / run `46769826582` passed on a prior head, but subsequent regression coverage, stale-fullscreen-callback hardening and documentation synchronization advanced the branch. Android Build Run #1388 passed on exact PR head `3da8318ec3e05f408d4a83107dc99d3809ea76d1`, including lint, debug build, unit tests, Android 16 instrumentation and install/launch smoke.

This is not universal video extraction. Methods 3, 4, 6, 7 and 8 remain explicit no-match/unsupported paths under current source-attribution and security constraints. Physical-device acceptance and website-by-website compatibility remain separate.


## 10. PR #93 implementation audit and current disposition — 2026-12-03

The following is the current source-level classification. "Implemented" means the code path and focused tests exist; it does not mean exact-head CI, website acceptance or physical-device acceptance has passed.

| Method | Current implementation | Boundary / remaining proof |
|---|---|---|
| 1 — HTML5 | Existing active-video bridge, dynamic insertion and source mutation; exact source goes through the shared resolver | Exact-head CI and website/device coverage |
| 2 — HLS | Exact active .m3u8 source, existing playlist fetch/validation, secure transport and Media3 HLS playback | Only public, validator-approved HLS; no DRM, tokenized URLs or DASH |
| 3 — Network | Bounded passive GET registry plus exact equality with the active video's current source | No filename/timing inference; no attribution when the active element does not expose the same URL |
| 4 — Headers | Dedicated later fallback with same-origin HTTPS origin-only Referer | No cookies, Authorization, tokens or cross-origin Referer; methods 1–3 and 6–8 send no page-derived headers |
| 5 — External | Explicit confirmation, Android chooser, suspend/resume; screened direct-media URL/redirect validation works outside Media3's native container set | HLS/DASH/HTML are not externally offered; external playback is never native success |
| 6 — Iframe | Read-only same-origin iframe discovery | Cross-origin DOM/source access remains blocked by design |
| 7 — In-app adapters | Video.js, JW Player, hls.js and Shaka public-API adapters tied to the exact active media element | Unknown/ambiguous frameworks and DASH/DRM remain unsupported by design |
| 8 — Blob/MSE | Exact fetch/XHR Blob-to-object-URL mapping with bounded storage and revoke cleanup | Opaque Blob and MSE-only buffer reconstruction remain unsupported by design |

### Current code and verification state

- The coordinator runs strategies sequentially in the required 1–8 order and stops only after Media3 playback evidence (video first frame or audio-only position progression).
- Strategy timeouts are method-specific (8–12 seconds); startup evidence is method-specific (8–12 seconds); the coordinator retains a 14-second upper handoff guard. The external-player decision is user-driven and suspends the pipeline.
- Duplicate candidate handoffs are suppressed by source identity plus the safe-header fingerprint; method 4 can still retry the same URL once with its distinct origin-only Referer policy.
- Focused unit and instrumentation coverage has been added for successful candidate resolution per native strategy, safe-header boundaries, duplicate bridge callbacks, duplicate candidates, iframe boundaries, four public player adapters, Blob/XHR mapping and MSE fail-closed behavior.
- Android Build #1355 failed on earlier commit 3188720b4b2c89ba7e67a5a0b213b398808e7486 because WebViewFactory.kt lacked the HlsPlaylistUrlPolicy import. That import was added in a subsequent commit. Further source/test changes followed; exact-head CI for the current PR head remains pending and must be run before this work is complete.
- Physical-device and website-specific acceptance remain separate and Not run until the authorized app update is installed.
- PR #93 remains open/unmerged. No merge, Official APK, Keystore, Signing Certificate, Application ID or Release workflow change is authorized.


## 12. PR #93 source audit continuation — 2026-12-03

This entry records source-level corrections made after the Section 10 audit. It does not claim exact-head CI or website/device acceptance.

- **Latest application-source commit before this documentation synchronization:** `c15638e716944f74bc0fa38625197816cb54a002`.
- **Latest source/test commit at this checkpoint:** `57b32077f321174b762dc1b8aca41ca6161a0c41`.
- **Method 5 external fallback:** now validates a bounded response prefix and redirect chain with the existing HlsHttpClient screened DNS/socket path. This is independent of Media3 container/codec support, so a safe direct-media source that RAIN cannot decode can still be offered to VLC/MX Player/1DM+ after explicit consent. HTML/login pages, DASH and HLS manifests are blocked; HLS remains on the native method-2 path because the full segment/key/variant redirect graph is not yet validated for external handoff.
- **External privacy/security:** no WebView cookies, Referer, Authorization, bearer token, signed query or other page-derived headers are sent externally. Credential-bearing URLs, private/reserved destinations and blocked redirects are rejected before the chooser. Preflight rejects HTML/XML/JSON-style response prefixes even when a server mislabels them as generic binary content, and rejects all `text/*` content types.
- **Security outcome propagation:** URL, DNS/socket and redirect policy failures use a typed `MediaSourceSecurityException`; the coordinator records source identities and will not offer a rejected original element URL or its redirected final URL to the external-player method or retry it through another native strategy.
- **Candidate de-duplication:** source identity, sanitized header fingerprint and MIME interpretation are included, so a genuine HLS-vs-direct media interpretation can be retried while identical handoffs remain suppressed.
- **Iframe Referer:** method 4 can use the origin-root Referer for confirmed same-origin iframe media; cross-origin iframe Referer remains blocked.
- **External HLS restriction:** method 5 rejects HLS manifests, including extensionless manifests identified by MIME type or the `#EXTM3U` prefix. This avoids handing an HLS resource graph to another app before every segment/key/variant redirect and DNS/socket destination can be screened.
- **Lifecycle:** the coordinator uses the Activity-owned timeout executor, which is shut down with the Activity.
- **Regression tests added:** external fallback for a Media3-unsupported container, active-video lookup when the fullscreen payload has no source, credential/private-address rejection, resolver security rejection propagation, external re-prompt prevention and distinct MIME candidate handling.
- **Verification:** Android Build Run #1388 passed on exact PR head `3da8318ec3e05f408d4a83107dc99d3809ea76d1`, including lint, debug build, unit tests, Android 16 instrumentation and install/launch smoke. Earlier successful/failed runs are not substitutes.
- **Physical-device and website acceptance:** Not run; remain separate until the authorized update is installed and its build/version recorded.
- **PR #93:** Draft/open/unmerged. No merge, Official APK, app identity, signing or Release workflow change is authorized.


### 11.4 Latest exact-head verification — 2026-12-03

- **Source head:** `0772dd79e708c11e5efb840e22b2544eec17cbad`.
- **Android Build Run #1391:** passed on this exact PR head. Lint, debug APK build, unit tests, Android 16 instrumentation and install/launch smoke all succeeded.
- **Method 5 hardening included in this head:** external-player preflight rejects `text/*` responses and HTML/XML/JSON-style response prefixes even when the server labels the body as generic binary data. Regression fixtures also verify malformed/mislabeled web payloads, valid binary prefixes and empty response prefixes.
- **PR #93:** remains open and unmerged. This CI result does not authorize merging, publishing an Official APK or changing signing/release configuration.
- **Remaining acceptance:** website-specific compatibility and physical-device testing have not been performed; keep them separate from GitHub CI and perform device testing only after an authorized update is installed.


## 13. Integrated implementation and verification status — 2026-12-04

- PR #93 is merged to `main` at `f9491d79df3d462db8becd4bef59e9aa2004ca57`.
- Android Build #1419 / run `47009008383` passed lint, debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload on the exact merge commit.
- The eight strategies are integrated in the approved order. Method 3 remains exact-active-source correlation only; method 4 remains same-origin HTTPS origin-root Referer only; method 5 is consent-based external fallback and is not native RAIN playback; method 6 is same-origin iframe only; method 7 is limited to reviewed RAIN-owned Video.js/JW Player/hls.js/Shaka adapters; method 8 maps only exact GET fetch/XHR Blob sources. Cross-origin iframe, opaque Blob/MSE reconstruction, DASH/DRM and arbitrary extensions/userscripts remain unsupported by design.
- Pipeline cancellation, stale callback protection, bounded timeouts, actual playback evidence gate and matching website restoration are covered by the merged implementation and automated test suite. CI passing is not a substitute for actual website playback.
- Seven selected websites remain Not run in RAIN Browser. Physical-device acceptance remains Not run until one higher-version update is installed and its build is recorded.
- The signed Actions artifact from the merge workflow is 0.1.8 / code 9; the owner already has 0.1.8 installed. Next candidate target 0.1.9 / code 10 is planned but must not be set until the pre-update audit is complete.
