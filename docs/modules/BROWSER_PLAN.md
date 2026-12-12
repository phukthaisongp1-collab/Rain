# RAIN Browser — Project Plan and Work Tracking (SPEC-01)

- Repository: `phukthaisongp1-collab/Rain`
- Active implementation branch: `feature/browser-layout-renderer`
- Native feasibility branch: `feature/browser-native-feasibility` (based on the Browser implementation snapshot)
- Documentation alignment branch: `docs/browser-documentation-realignment-20261212`
- Product owner: project owner
- Current direction: RAIN-owned Browser Engine informed by Firefox research. Official Mozilla source components are candidates for individual review only; no source import or production dependency is approved. No GeckoView or whole-engine embedding.
- Related documents: [ARCHITECTURE.md](browser/ARCHITECTURE.md), [ENGINE_RESEARCH.md](browser/ENGINE_RESEARCH.md), [RESEARCH.md](browser/RESEARCH.md) (historical GeckoView study only).

**Current status authority (2026-12-12):** The Browser document index is `browser/README.md`; this file remains the canonical phase tracker. B1 and B2 are DONE at their documented research/specification scopes; N3 and N5 are build-only passes; N4 is DOING after a Termux runtime smoke failure (see §109); N6 is TODO; N7/N8 are DONE at their narrow test/documentation scopes; N9 and B6 are BLOCKED. Older dated entries are historical checkpoints, not current status.

## 0. Source of truth and working rules

1. `browser/README.md` is the Browser documentation index and status-authority map; this file is the canonical phase tracker and work log.
2. `browser/ARCHITECTURE.md` defines the RAIN Engine specification; `browser/ENGINE_RESEARCH.md` records Firefox research; `browser/SOURCE_REUSE_MANIFEST.md` records provenance and reuse disposition.
3. Use the existing Browser branch prefix and keep Browser work isolated from Core and other modules.
4. Do not merge PR #106, do not open or merge a new PR unless explicitly instructed, and do not change `main`.
5. Conflict rules: latest explicit owner decision controls product direction; exact source commits, CI artifacts and device logs control implementation/test facts; this plan controls phase tracking. No document can override a failed or missing test result.
6. Do not claim a task is DONE without its stated evidence. For documentation-only research, record the commit and concrete audit evidence; CI is not required unless a workflow actually runs.
7. Separate facts, hypotheses and unknowns. Do not guess source behavior from class names or decompiler output.
8. Do not begin production Engine implementation until B1 research and B2 architecture are accepted.

## 1. Owner-approved target

Owner-approved direction (latest reaffirmed 2026-12-10):
- Study Firefox deeply across UI/UX, features, behavior, application architecture and engine internals.
- Build RAIN's own Browser Engine. Official Mozilla source components may be evaluated individually, but adoption requires a separate technical, provenance, license, dependency, security and integration review plus explicit approval; no blanket source reuse is authorized.
- Do not copy decompiled APK code, Firefox UI/product assets, branding, icons or strings.
- Firefox is a reference for capability, behavior, system boundaries and test ideas. The supplied APK/decompilation ZIP is study material, not a source repository; source-candidate dispositions are recorded in `browser/SOURCE_REUSE_MANIFEST.md`.
- The Engine runs on the Android device. RAIN does not need to operate its own server; online pages still connect to their origin servers.
- The long-term target is broad Firefox-like capability, but parity must be demonstrated feature-by-feature with tests and evidence.

## 2. Fixed project boundaries

- Core S1–S9 is consumed through existing Core Contracts and Message Bus only; do not modify Core code or contracts in Browser work without a separate owner decision.
- Browser must not directly depend on Downloader, Player, Offline, Translate, TTS or future module implementations.
- Missing, disabled or unavailable module receivers must not crash Browser.
- Never send Cookie, Authorization, Token, Referer, request headers or credentials through Core messages.
- Do not change app updater, Keystore, signing certificate, Application ID, versionCode, Release Workflow, workflows or scripts without explicit owner approval.
- Do not merge PR #105 or PR #106; preserve existing PR states and branches.
- No tag, Release, Official APK or candidate APK without explicit approval.
- Do not commit the Firefox research ZIP, APKs, decompiled source, Firefox resources, icons, strings or other product assets.
- No telemetry, analytics, Glean, Nimbus, Adjust, Sentry, advertising ID or browsing-data exfiltration.
- No DRM bypass.
- Keep arm64-v8a as the current project ABI constraint unless the owner changes it.
- Use free CI only; do not reduce security or skip tests.
- Any external library or runtime must undergo technical, security and license review and receive explicit approval before adoption. The active target is a RAIN-owned Engine, not an embedded third-party browser engine.

## 3. Work method

1. Work one phase at a time; do not skip gates.
2. Status values: TODO, DOING, REVIEW, BLOCKED, DONE.
3. Record each failed attempt with cause hypothesis, evidence and what changed. Maximum three attempts for the same problem; after the third failure mark BLOCKED and stop.
4. Do not weaken acceptance criteria, remove tests, skip tests, or add retries/timeouts to hide failures.
5. Do not reopen DONE work without owner approval.
6. Stop and report if a task requires Core changes, updater/signing/release changes, workflow/script changes, unapproved dependencies, or conflicts with fixed boundaries.
7. Every new dependency/version must be verified from an official source and recorded with date, license, transitive dependencies, security impact and measured size/build impact.
8. Research and documentation may proceed without changing application code or build configuration.

## 4. Main work tracker

| Phase | Work | Status | Evidence / notes |
|---|---|---|---|
| B0 | Gate, Core status, owner direction and branch base | DONE | Owner acknowledged; base is `integration/core-s1-s9`; PR #106 remains unmerged |
| B1 | Firefox full-system research, archive audit and selective source-reuse/license review | DONE — research and source disposition closed; no source adoption approved | B1 completion criteria are met: all 14 subsystem areas have representative source/test references, official documentation, RAIN ownership decisions and explicit residuals; archive/frontend research is complete to the documented scope. N3 SpiderMonkey ARM64 build + RAIN JSAPI compile passed (Run #64 `48902929671`, artifact `16585726688`); 2,764 compile entries, zero unknown source classifications, 131 Unity units mapped to 713 underlying sources with zero unresolved includes; 67 Cargo dependencies with no undeclared license metadata. Generated Intl per-input audit: 16 hashed records; all non-excluded generated outputs reproduce exactly. SIX ISO-4217 data is explicitly rejected for production reuse/redistribution pending written permission or an approved replacement; the feasibility binary/artifact containing it is not distributable. N5 WebRender/SWGL build and N7 parser audit (8,896/8,896) remain evidence-only. N4/N6 runtime and N9 review remain separate gates; B1 DONE does not authorize B6 or production source adoption. See §106 and `browser/ENGINE_RESEARCH.md` §49. |
| B2 | RAIN Engine architecture, source-component integration, native toolchain, process/security model and test strategy | DONE — architecture specification only | Final decisions, subsystem contracts, evidenced native pins, compatibility profile, source dispositions, security model, measurement policy, verification map and residual risks are recorded in browser/ARCHITECTURE.md §57. N3/N5 are build-only feasibility passes; N4 runtime and N6 render/readback/PFD remain open; N9 remains blocked. No production source import or build/protocol/release change. |
| B3 | Engine shell, isolated-service bootstrap fixture, AIDL IPC v1, E0 HTML tokenizer/tree builder and minimal DOM proof of concept | DONE (bootstrap prototype only) | CI Run 48418280171 passed at commit 6fe5bbd8afb402073fc04bff705dd6205eb4e877: 68/68 JVM and 26/26 Android 16 instrumentation tests, KVM and install/launch smoke passed. This proves the isolated-process/IPC bootstrap and current E0 proof-of-concept, not Firefox/WHATWG parser equivalence. Keep the tested bootstrap as a prototype; reassess E0 against the official Mozilla HTML parser source family before treating it as the final Engine parser. Artifact 16341014468. |
| B4 | CSS parser, selectors, cascade, inheritance/computed style and style invalidation | DONE (initial RAIN CSS prototype only) | CI Run 48501216073 passed for source f2dd7304db2892c60e18d5d97132bbb7c01fbe7c and tests 4c6281388a3d18db9b7129889adb8e5bde430c46 (56 authored CSS tests). Acceptance remains valid for the initial scoped CSS profile only; it does not represent Stylo or Firefox CSS parity. Preserve as a working prototype/test harness. Stylo/Servo source-family review and compatibility/replace/augment decision remain open in B1/B2. See session report #45 and ARCHITECTURE.md §45. |
| B5 | Layout, text shaping, display list and first renderer | DONE (first static-renderer prototype only) | Exact accepted code HEAD `3856245f434e4e08d34bbd5bf5d9f5e4cbf02517`; CI Run #1791 (`48702682748`) passed: 151/151 JVM, 32/32 Android 16 instrumentation, KVM, Lint/Debug build and install/launch smoke; artifact `16480714740`. This proves the bounded local static HTML/CSS prototype, PFD RGBA frame transport and Host Compose presentation tests. It is not Gecko layout, WebRender/SWGL, arbitrary-web rendering or Firefox parity. Subsequent N7 DOM support changed `HtmlNode.kt` and `HtmlParserTest.kt`; Run `48874151382` passed JVM tests and Android test-source compilation, but did not rerun Android 16 instrumentation/install-launch after those changes. Therefore B5 remains DONE for the exact accepted snapshot; full Android 16 regression on the later integrated branch is NOT VERIFIED. Preserve the prototype and tests. See session report #66, §82 and `ARCHITECTURE.md` §54. |
| B6 | RAIN JavaScript runtime and DOM/event-loop integration | BLOCKED | Production INSEE/DOM/event-loop integration remains blocked pending N4/N6 runtime proof, N9 combined acceptance and explicit production-integration authorization. B1 research/disposition and B2 architecture specification are DONE at their documented scopes; neither approves source import or production dependency adoption. |
| B7 | Networking, resource loader and web-platform APIs | TODO | TLS, origin, CORS/CSP and safe resource lifecycle required |
| B8 | Storage, cookies, permissions and private-mode boundaries | TODO | Privacy/security tests required |
| B9 | Process isolation, Android integration, media/accessibility and module events | TODO | Must not expose privileged APIs or credentials |
| B10 | Standards compatibility, security, performance and product acceptance | TODO | No parity claim without measured evidence |

B2 architecture is closed in browser/ARCHITECTURE.md §57. Continue with N4 (INSEE Android runtime), then N6 (SINGTO render/readback/PFD; N5 is already DONE for standalone build/feature closure), then N9. No code work is authorized by a TODO row alone; B6 remains blocked until N9 and owner acceptance.

## 5. B1 — Firefox full-system research

### Scope
- Audit the supplied `Firefox-Research-Full.zip` in full at archive/container level.
- Study the Android frontend separately from Gecko's native engine.
- Read relevant decompiled files by subsystem and cross-check findings against official Mozilla source documentation and source files.
- Map HTML, DOM, CSS, layout, graphics, JavaScript, networking, storage, security, media, fonts/i18n, accessibility, browser UI and tests.
- Build a Firefox capability inventory and classify ownership for RAIN Browser, RAIN Engine, Core, other modules, optional services or deferred items.
- Identify security, performance, Android process and memory implications.
- Record source paths, representative files, tests, facts, assumptions and unknowns.

### Archive audit results (2026-12-09)
- Archive: `Firefox-Research-Full.zip`, 179,759,155 bytes, Firefox for Android 161.0.1.
- 30,447 ZIP entries including directory entries; all entry payloads were streamed through SHA-256.
- 24,268 Java decompilation outputs; 3,515 XML files; 233 JavaScript files; 103 CSS files.
- 167,256,298 text-like bytes scanned; 164,496,752 decoded characters; 3,001,998 lines; zero UTF-8 decoding errors.
- 2,207 binary/non-text entries; JADX reports 358 decompilation errors.
- APK splits include 20 ARM64 native libraries; `libxul.so` is 154,849,240 bytes. Native engine implementation is present as compiled binary, not readable C++/Rust source.
- The archive's 300-row feature-class candidate inventory is a navigation aid only, not a complete feature list or runtime proof.

### B1 completion gate
B1 is DONE only after the full research matrix in `ENGINE_RESEARCH.md` has been covered with official source references and representative implementation/test review, the feature inventory is classified, and remaining unknowns are explicit. Archive scanning alone is not sufficient.

## 6. B2 — RAIN Engine architecture

Must document and review:
- Engine/product/Core/module boundaries.
- Engine subsystem responsibilities and interfaces.
- Implementation language(s), native boundary and build toolchain.
- Android process/thread/lifecycle model and content isolation.
- HTML/CSS/DOM/JS/layout/graphics/network/storage/security/media architecture.
- Initial web compatibility profile and feature priorities.
- Memory, CPU, APK size and build-time budgets.
- Unit, parser, layout, rendering, standards, fuzz, security and device test strategy.
- Dependency and license policy.

B2 is DONE only after the architecture is internally consistent, its critical risks and unknowns are explicit, and the owner has reviewed the implementation specification. No production Engine code before then.

## 7. Browser-to-module contract principles

Potential events are examples only and do not authorize contract changes:
- Browser -> Downloader: safe user-initiated external-resource/download intent.
- Browser -> Player: media detection and page/media context.
- Browser -> Offline: save-page request.
- Browser -> Translate: page/selection context.
- Browser -> TTS: page/selection text context.
- Future modules: capability-oriented typed events.

Browser must not know receiver implementation classes. Messages must be minimal, typed/versioned and safe when there is no receiver. Never include credentials, cookies or request headers.

## 8. Acceptance principles

- Feature behavior must be tied to a documented requirement and a reproducible test.
- Parser and URL boundaries require fuzzing and malformed-input tests.
- Layout and rendering require reference/golden tests.
- Web APIs require conformance tests, not only happy-path samples.
- Security requires origin, permission, sandbox, process-isolation and data-separation tests.
- Performance requires measurements on target Android hardware.
- APK size, native library size, memory and build duration must be reported with measured values.
- Test counts must report passed/failed/skipped separately.
- CI success must be tied to an actual workflow run ID; absence of a run is not a pass.

## 9. Historical decision record

- 2026-12-08: owner initially selected a RAIN-owned thin browser layer over GeckoView and rejected wholesale Mozilla Android Components adoption.
- 2026-12-09: owner expanded the product target to broad Firefox capability/behavior parity through RAIN-owned implementation.
- 2026-12-09 (latest decision): owner changed the engine direction to a RAIN-owned Engine built independently after deep Firefox study. This latest decision supersedes the earlier GeckoView engine choice. The old GeckoView research is retained only as historical research; GeckoView is not the active Engine target.
- 2026-12-09: owner selected `integration/core-s1-s9` as the Browser base; branch `feature/browser-firefox-parity` exists; PR #106 remains open and unmerged.
- 2026-12-09: owner authorized the full Firefox study and RAIN Engine architecture work before writing production Engine code.

## 10. Attempt Log

Historical session reports and attempt entries below preserve the status and evidence as they were recorded at that time. They are not current status declarations. The current phase status is the tracker in §4 and the B0–B5 impact audit in §67.


| Date | Phase | Problem | Cause hypothesis / evidence | Change from previous attempt | Result | Attempt |
|---|---|---|---|---|---|---|
| 2026-12-09 | B3 | `HtmlParserTest.domOperationsMaintainParentAndRejectCycles` fails at line 111 | CI Run `48309427468` executed 59 tests; the same assertion failed on attempts 1–3. Inspection shows the test removes `child` from `parent` before expecting `child.appendChild(parent)` to reject a cycle; after removal they are detached, so the expected cycle is no longer present. This is a test-expectation defect, not evidence of a production DOM cycle. | No source change; diagnosis only | BLOCKED after 3/3 attempts per §3; stop further retries until the block is explicitly resumed | 3/3 CI attempts |
| 2026-12-10 | B5 | First B5 CI run fails three JVM tests: Thai line wrapping, raster background pixel, and RGBA PFD round-trip | Run `48507258795` (artifact `16383993658`) reports 132 tests with 3 failures. XML pinpoints Thai test line 46 (no second baseline), raster line 61 (transparent pixel `0` instead of white `-1`), and frame transport EOF at `RendererFrameTransport.kt:163`. Evidence supports: Thai fallback uses locale-specific character iterator that may not split Thai line-break segment as intended; raster background initialization relies only on Canvas drawColor under Robolectric; local Binder callback test duplicates a descriptor that dispatch closes immediately, exposing direct-stub ownership mismatch. These are cause hypotheses pending corrective verification. | Before corrective attempt 1: inspect exact XML/logs; switch grapheme fallback to locale-neutral character segmentation, explicitly initialize bitmap background, make callback receive an independently duplicated read descriptor and align local callback ownership in test. Preserve strict byte-count/EOF validation. | Diagnosis complete; corrective attempt 1 authorized by owner request to fix B5. Do not skip tests or weaken assertions. | Corrective attempt 1 (CI Run `48507258795`, initial CI attempt 1–3 exhausted for this same snapshot) |
| 2026-12-10 | B5 | Corrective CI Run `48524936008` still fails Thai wrapping and PFD RGBA transfer | Exact artifact `16397815010` confirms 132 tests completed, 2 failed. `LayoutEngineTest.kt:46` fails only the distinct-baseline assertion; concatenated text equality passes, so no characters are lost but the current Robolectric measurement/line-wrap path produces one line. `RendererFrameTransportTest.kt:46` receives EOF before the 16 declared RGBA bytes; independent `dup()` descriptor handoff did not resolve the Robolectric pipe behavior. `softwareRasterizerProducesViewportSizedArgbBitmap` now PASSES, confirming the explicit bitmap background fix. CI job repeats the same two failures on attempts 1–3; this is one corrective code snapshot, not three separate source changes. | No further code change in this report. Preserve both assertions and strict frame byte-count validation; next diagnosis must inspect Thai Paint measurement/line-break boundaries and PFD pipe descriptor lifecycle under Robolectric versus Android Binder instrumentation. | PARTIAL: raster test fixed; Thai wrapping and PFD round-trip remain failing. Build/Lint passed; KVM and Android 16 instrumentation skipped because unit tests failed. | Corrective attempt 1 result (Run `48524936008`, 3 CI executions) |
| 2026-12-10 | B5 | Corrective attempt 3 planned for Thai line wrapping | Run `48551333048` (#1739) on the docs-updated branch completed FAILURE: lint/Debug APK passed; 132 JVM tests, 1 failed at `LayoutEngineTest.kt:46`; KVM and Android 16 instrumentation skipped. Repeated log attempts 1–3 show the same assertion. Source review confirms the current code accepts any finite positive `Paint.measureText` result, so a tiny positive Robolectric width can bypass fallback. This remains a leading hypothesis until the new test run validates the correction. | Before source change: use a deterministic minimum advance for Thai grapheme fragments, independent of a possibly implausibly small positive platform measurement; retain measured width when it is larger. Keep the existing text-preservation and multi-baseline assertions unchanged. Add a focused unit assertion for the minimum advance if it can be tested without mocking Android internals. | PLANNED; no source change or CI success claimed. If this third correction fails, mark the Thai issue BLOCKED and stop under §3. | Corrective attempt 3 (planned) |
| 2026-12-09 | B3 (reopened by owner) | Correct the DOM cycle test expectation | Owner explicitly instructed to resume B3 after BLOCKED. Root cause is confirmed as test ordering, not production DOM behavior. | Assert cycle rejection before detaching the child; then assert that reparenting is valid after detachment and both parent/child links are consistent. | Source correction committed; awaiting fresh CI evidence. This is a new owner-authorized corrective cycle, not a silent fourth retry of the unchanged failure. | Reopened / corrective attempt 1 |
| 2026-12-10 | B3 | Android 16 workflow did not execute the new Renderer instrumentation class | Run `48415692889` passed, but its artifact contained only the 15 pre-existing instrumentation tests; `RendererIsolatedServiceTest` was absent because the existing class selector named only the legacy WebView probe class and Media3 class. | Wrapped the existing WebView probe tests and `RendererIsolatedServiceTest` in the already-selected `Html5VideoDetectionProbeTest` JUnit Suite entry point. No workflow or script was changed; the existing tests remain included. | Corrected coverage verified by Run `48418280171`: all 26 instrumentation tests ran, including all 11 Renderer tests, with zero failures. | Coverage correction 1 |
| 2026-12-10 | B3 | PFD lifecycle instrumentation rejected stream requests | Run `48417053668`: 26 instrumentation tests ran; 6 PFD/Binder-lifecycle cases failed with `INVALID_REQUEST`. The manager correctly generated a random session ID, while the test helper incorrectly sent a fixed session ID; the service correctly rejected the mismatch. | Updated stream and cancellation test envelopes to use the negotiated `RendererSession.sessionId` and `documentGeneration`. Production validation was not weakened or changed. | Corrected by Run `48418280171`: 26/26 instrumentation tests passed, including EOF, I/O error, cancellation, timeout, byte-budget rejection, process-death descriptor closure and reconnect. | 1/3 for this test-fixture issue |

## 11. Session report template

1. Phase and status.
2. Files changed and commit.
3. Evidence (audit results, test counts, CI run ID if one exists).
4. Facts / assumptions / unknowns.
5. Problems and attempt count.
6. Next phase and any required owner decision.


## 12. Session report — 2026-12-09 (continued research)

- Phase: B1 — Firefox full-system research.
- Status: DOING; not complete.
- Reviewed additional archive source families: BrowserState, TabListReducer, SessionStorage, SitePermissionsFeature, DownloadsFeature, FindInPageFeature, ReaderViewFeature and ContextMenuFeature.
- Added a source-grounded research pass covering tab state transitions, recoverable session persistence, permission workflows, download ownership, lifecycle-aware page features, and layout/render invalidation.
- Official Mozilla documentation reviewed for Gecko architecture, DOM design topics, layout/reflow and rendering pipeline.
- No application source, build configuration, dependency, Core contract, workflow, signing or release files changed.
- No CI run is expected for this documentation-only update unless GitHub starts one.
- Remaining work: history/bookmarks/search/address bar/extensions/content blocking/storage/cookies/media/accessibility, deeper native implementation and test review, and feature-to-RAIN ownership matrix.
- No failed implementation attempts recorded.


## 13. Session report — 2026-12-09 (Firefox research pass 5)

- Phase: B1 — Firefox full-system research.
- Status: DOING; no B1 completion claim.
- Additional archive source families reviewed: PlacesHistoryStorage, PlacesBookmarksStorage, SearchMiddleware/provider families, GeckoTrackingProtectionExceptionStorage, GeckoMediaSessionDelegate, CrashMiddleware and WebExtensionMiddleware.
- Added findings on structured history/bookmark models, search intent and suggestion boundaries, content-blocking enforcement, media-session integration, per-tab crash suspension and WebExtension lifecycle.
- Updated `ENGINE_RESEARCH.md` with source paths, limitations, RAIN design implications and remaining research areas.
- No application source, build files, dependencies, Core contracts, workflow/scripts, signing or release configuration changed.
- No CI run is expected for this documentation-only commit unless GitHub starts one.
- Next: cookies/storage partitioning/private mode, deeper native source and tests, media/font/Thai shaping/accessibility, and feature-to-RAIN compatibility matrix.


## 14. Session report — 2026-12-09 (Firefox research pass 6)

- Phase: B1 — Firefox full-system research.
- Status: DOING; no B1 completion claim.
- Reviewed archive Android frontend paths for browsing-data deletion, per-site data clearing, private-mode switching/locking, session-state persistence and Engine clear-data delegation.
- Reviewed official Mozilla documentation for OriginAttributes, private/container/cache isolation, state partitioning, storage inventory, cookie purging and storage subsystem ownership.
- Updated `ENGINE_RESEARCH.md` with pass 6 findings, RAIN design implications, limitations and official source URLs.
- Important limitation: this ZIP exposes decompiled Android frontend code plus compiled Gecko native libraries; it does not contain the complete readable native storage-engine source. Exact native cookie, quota, IndexedDB and DOM storage behavior remains pending.
- Facts and unknowns are separated; numeric decompiler bitmasks were not guessed or translated into data-category claims.
- No application source, build files, dependencies, Core contracts, workflow/scripts, signing or release configuration changed.
- No CI run is required for this docs-only research update unless GitHub starts one.
- Next: inspect official native source and tests for cookies/OriginAttributes, QuotaManager, IndexedDB, DOM storage and cache; then continue HTML/DOM/CSS/layout/script/network/media/font/accessibility source-and-test passes.
- No failed implementation attempts recorded.


## 15. Session report — 2026-12-09 (Firefox research pass 7)

- Phase: B1 — Firefox full-system research.
- Status: DOING; no B1 completion claim.
- Reviewed official Firefox documentation for Fission-aware storage actor ownership, IndexedDB lifecycle/deletion, LocalStorage versus IndexedDB responsiveness, and IndexedDB performance testing.
- Added process-boundary, asynchronous operation, blocked deletion and test-strategy findings to `ENGINE_RESEARCH.md`.
- Clarified that DevTools watcher placement is evidence about inspection architecture only; it is not treated as a complete runtime ownership map.
- No application source, build files, dependencies, Core contracts, workflow/scripts, signing or release configuration changed.
- No CI run is required for this docs-only research update unless GitHub starts one.
- Next: inspect native source and tests for DOM Storage, QuotaManager, IndexedDB transaction/actor behavior, cookies and Necko cache context; then continue rendering, JS, networking, media, fonts/Thai and accessibility.
- No failed implementation attempts recorded.


## 16. Session report — 2026-12-09 (Firefox research pass 8)

- Phase: B1 — Firefox full-system research.
- Status: DOING; no B1 completion claim.
- Re-materialized and re-inspected the supplied Firefox Android archive. Reviewed exact browsing-data controller, cookie/site-data cleanup, cached-files cleanup, third-party-cookie configuration and Engine clear-data delegation classes.
- Confirmed the archive does not contain readable native QuotaManager, CookieService, OriginAttributes, DOM Storage, IndexedDB or Necko implementation source paths; native source conclusions were therefore taken only from official Mozilla documentation.
- Reviewed Mozilla source ownership maps, Necko security review guidance, IPDL actor model, QuotaManager startup profiling and shutdown phases.
- Added RAIN implications for trusted request context, parent-side IPC validation, cookie/network isolation, quota accounting, storage shutdown and precise clear-data completion.
- No application source, build files, dependencies, Core contracts, workflows/scripts, signing or release configuration changed.
- No CI run is required for this documentation-only update unless GitHub starts one; no CI success is claimed.
- Next: move to HTML parser and DOM research with official implementation/test paths; then CSS/style invalidation, layout/reflow, JS runtime, Necko and graphics. B1 remains open until the full matrix and feature ownership mapping are complete.
- No failed implementation attempts recorded.


## 17. Session report — 2026-12-09 (Firefox research pass 9)

- Phase: B1 — Firefox full-system research.
- Status: DOING; no B1 completion claim.
- Reviewed Mozilla's layout, dynamic-change, rendering, reftest, layout-debugger and frontend performance documentation; cross-referenced the representative parser/DOM/layout native paths previously inspected in the supplied archive.
- Added findings on DOM/content tree versus frame tree, frame construction, incremental reflow, invalidation, synchronous flushes, GPU-oriented scene preparation and reference-image testing.
- No claim is made that the APK archive contains complete native layout source or Gecko layout test suites.
- No application source, build files, dependencies, Core contracts, workflows/scripts, signing or release configuration changed.
- No CI run is required for this documentation-only update unless GitHub starts one; no CI success is claimed.
- Next: inspect HTML parser/tree-builder and DOM/event/mutation source documentation and test organization; then CSS cascade/style system, JavaScript runtime and networking. The B1 matrix remains open.
- No failed implementation attempts recorded.


## 18. Session report — 2026-12-09 (B1 consolidated closeout)

- Phase: B1 — Firefox full-system research and supplied archive audit.
- Status: DONE at research-phase scope; see explicit residual limits in ENGINE_RESEARCH.md §31.16. This is not a claim that every Mozilla source line was read or that Firefox parity exists.
- Consolidated the prior nine passes into a subsystem-by-subsystem review covering HTML parsing, DOM/WebIDL/events, CSS/Stylo, layout, graphics/APZ, JavaScript/GC, networking/TLS, cookies/storage, security/process isolation, media/download handoff, fonts/Thai/i18n, accessibility, Android frontend and test strategy.
- Added source ownership areas, representative inspected paths, official implementation documentation, test-family references, RAIN ownership classification and a cross-cutting test strategy.
- Archive limitations remain explicit: native engine sources/test suites are not fully contained in the supplied APK; 358 JADX errors; no independent Firefox build/test run; no RAIN device measurements.
- B1 tracker changed from DOING to DONE. B2 remains TODO and is the next mandatory architecture gate. No production Engine implementation started.
- No app source, Gradle, manifest, dependency, Core contract, workflow/script, signing, updater, Application ID, release or main-branch file changed.
- Latest docs-only commit has no associated workflow run; no CI success is claimed.
- No failed implementation attempts recorded.


## 19. Work tracker refresh — 2026-12-09

- Refreshed the main work tracker after B1 closeout so the next phase is unambiguous.
- B1 remains DONE with both closeout commit references and the native-source limitation stated in the evidence cell.
- B2 remains TODO / not started; it is the next phase, with architecture documentation and review as its deliverable. Production Engine code remains gated.
- B3–B10 remain TODO and are not authorized to start ahead of the B2 gate.
- No source code, build configuration, dependency, Core contract, workflow/script, signing, updater or release configuration changed.


## 20. Session report — 2026-12-09 (B2 architecture proposal)

- Phase: B2 — RAIN Engine architecture, language/toolchain, process/security model and test strategy.
- Status: DOING; architecture proposal drafted, awaiting owner review. B2 is not DONE.
- Updated `docs/modules/browser/ARCHITECTURE.md` with verified repository baseline, Kotlin/toolchain comparison, proposed subsystem/process/thread model, IPC and credential boundary, compatibility profiles E0–E4, network/storage/rendering/JavaScript boundaries, performance measurement protocol, test strategy, dependency/license policy and acceptance checklist.
- Updated this tracker to point to the proposal and identify the unresolved single-process versus isolated-renderer decision.
- Repository facts verified: single Gradle module `:app`; Kotlin 2.2.10/JVM 17; AGP 9.5.2; API 36; fixed Core stack; current manifest has no renderer service. Existing AndroidX WebKit/OkHttp/Media3 dependencies are not treated as approval to use them as the RAIN Engine.
- Proposed baseline for review: Kotlin/JVM 17 and Android SDK APIs first; no new dependency, NDK, Rust or native library. Native acceleration is deferred pending measured evidence and separate approval.
- Critical conflict: `docs/CORE_PLAN.md` fixes one Android process, while a production isolated renderer requires a separate Android isolated process and IPC. A renderer thread is not a security sandbox. This conflict must be resolved by the owner before public-site active content or production Engine code.
- No source code, Gradle, manifest, dependency, Core contract, workflow/script, updater, signing, version, release or main-branch files changed.
- No CI run was triggered or claimed; this is a documentation-only architecture proposal.
- No failed implementation attempts recorded.
- Next: owner reviews ARCHITECTURE.md §§11–18 and decides the process-isolation conflict; then close remaining B2 review items. Production Engine code remains gated.


## 21. Session report — 2026-12-09 (B2 owner decision: isolated renderer)

- Owner decision: approved direction A — untrusted Browser Renderer runs in an Android Isolated Process; Browser Host/Core remains in the primary app process.
- Scope is Browser Renderer only. This is a narrow, explicit exception to the original single-process Core baseline, not permission to create a general multi-process Core framework or let other modules create processes.
- Recorded the decision in CORE_PLAN.md and expanded ARCHITECTURE.md §§13 and 19.
- Kotlin/JVM 17 + Android SDK is the selected initial implementation direction. No native toolchain, new dependency or runtime is approved.
- Approval covers architecture/documentation only. It does not authorize production Engine code, manifest/service/IPC implementation, Core contract, Gradle/dependency, workflow/script, updater/signing/release changes, PR merge or APK publication.
- Required before implementation: complete IPC schema and validation, capability/credential boundary, Binder payload and FD/streaming design, lifecycle/reconnect/crash recovery, cancellation/stale-generation rules, resource limits, broker contracts, security/integration/adversarial IPC tests, and exact Core/manifest impact review.
- Security invariants: renderer is untrusted; no direct privileged network/filesystem access; no Cookie, Authorization, Token, Referer or raw credentials across IPC; host validates every request; all IPC inputs are bounded and hostile by default.
- No application source, AndroidManifest, Gradle, dependency, workflow or script changed. No CI run was triggered or claimed.
- B2 remains DOING. The architecture direction is approved, but detailed implementation specification and remaining acceptance checks are not complete.
- Next: complete the IPC and renderer lifecycle/security specification and verify exact Core integration points before asking for implementation authorization.


## 22. Session report — 2026-12-09 (B2 architecture specification complete)

- Phase: B2 — RAIN Engine architecture, language/toolchain, process/security model and test strategy.
- Status: REVIEW — complete specification draft is ready for owner acceptance; not marked DONE before owner acceptance.
- Main deliverable: `docs/modules/browser/ARCHITECTURE.md`, revision 1.0 draft, §§20–31 added and earlier contradictory draft statements reconciled.
- Specified process topology: Browser Host/Core remains in the primary app process; proposed initial isolation granularity is one Android isolated service process per live top-level tab. The owner-approved Browser-only isolated-process exception is recorded in `docs/CORE_PLAN.md`.
- Specified IPC v1: AIDL interfaces with explicit Parcelable schemas, protocol major/minor negotiation, session/page/document-generation IDs, strict sequencing, bounded 16 KiB control payloads, PFD streaming, cancellation, descriptor ownership and backpressure. This is a design proposal; no AIDL has been compiled.
- Specified trust boundaries: host-only network/TLS/cookie/authentication/storage/permission authority; renderer receives no raw credentials, headers, cookies, tokens or Referer; renderer cannot access Core Message Bus, app files or privileged Android APIs.
- Specified rendering: isolated-process software raster to bounded pixel streams; host validates and presents; no renderer Surface/SurfaceControl/GPU capability in initial architecture.
- Specified lifecycle and failure behavior: service binding/handshake, process reclaim, binder death, stale generation rejection, cancellation, safe GET restoration only, no automatic replay of non-idempotent requests.
- Specified compatibility profiles E0–E4, feature exclusions (including cross-origin frames and service workers until their isolation model exists), B3–B10 implementation order, threat model, risk register, test matrix and target-device resource-measurement protocol.
- Repository evidence reviewed: current manifest has no renderer service; minSdk/targetSdk/compileSdk are 36; Kotlin 2.2.10/JVM 17; one Gradle `:app` module; Core MessageBus is process-local StateFlow and is not IPC.
- Official Android references recorded in ARCHITECTURE.md §31: isolated service permissions, bindIsolatedService API 29+, Binder transaction buffer constraints and suggested IPC size.
- Kotlin/JVM 17 + Android SDK 36 is recommended as the initial toolchain, but this is not recorded as an explicit owner approval. Owner acceptance is still required.
- No application source, AndroidManifest, Gradle, dependency, Core runtime contract, workflow, script, updater, signing, version, release or PR state changed.
- No AIDL build, Android instrumentation, CI, WPT, fuzz, rendering or target-device benchmark was run. No implementation or test pass is claimed.
- B2 design work is complete; status REVIEW pending owner acceptance of the complete specification. B3 implementation is not authorized by this report.


## 23. Session report — 2026-12-09 (B2 accepted; B3 isolated Renderer bootstrap)

- Phase: B3 — Engine shell and isolated Renderer bootstrap.
- Status: DOING; this commit implements the isolated-service/AIDL bootstrap slice only. B3 is not complete.
- Owner decision: Architecture Specification revision 1.0 and its Kotlin/JVM 17 + Android SDK 36 toolchain baseline accepted; the scoped B3 implementation was explicitly authorized.
- Added an Android isolated Renderer service declaration with a private, non-exported component and a dedicated process name. The service fails closed unless Android reports that it is running in an isolated sandbox.
- Enabled the Android AIDL build feature and added the initial protocol-v1 handshake interface plus a bounded Parcelable protocol-info value. No page, navigation, network, storage, DOM or rendering capability is exposed.
- Added a unit test for Parcelable round-trip/validation and an Android instrumentation test that binds a uniquely named isolated service instance and negotiates protocol v1.
- Updated the B2 acceptance record and B3 tracker. The HTML tokenizer/tree-builder/minimal DOM proof of concept and adversarial IPC test matrix remain outstanding.
- Commits: `17f6d79b770b40626bec910e0ee5ee977fa8f861` (B3 isolated Renderer/AIDL implementation and tracker) and `6e4a587ae2664c83914135ba310a914c13e5835d` (Robolectric runner for Parcelable unit tests).
- Tests: source added but not executed in this environment. No Gradle build, instrumentation run, CI workflow run or real-device test is claimed.
- No Core code/contracts, updater, Keystore, signing certificate, Application ID, version, release workflow, scripts, PR metadata or main branch changed. PR #105 and PR #106 remain open drafts and unmerged.
- No dependencies were added. No Firefox/Mozilla code or assets were copied.

## 24. Session report — 2026-12-09 (B3 E0 HTML parser and DOM proof of concept)

- Phase: B3 — Engine shell, isolated Renderer bootstrap, AIDL v1 and E0 parser/DOM.
- Status: DOING. The E0 parser/DOM source and deterministic test suite have been added; B3 is not complete because tests have not been executed and IPC adversarial verification remains outstanding.
- Added a bounded byte decoder (UTF-8 default, UTF-8/UTF-16 BOM handling), HTML tokenizer subset, tree-builder subset and small mutable DOM model.
- Token coverage: doctype, comments, start/end tags, text, attributes, duplicate-attribute first-wins, common named and numeric character references, and raw-text/RCDATA handling for script/style/title/textarea.
- Tree-builder coverage: implicit html/head/body, void elements, basic implied closure for paragraphs/list items/definition items/options/headings and bounded malformed-input recovery.
- DOM operations: document element lookup, getElementById, attributes, textContent, append/remove child, parent tracking and cycle prevention.
- Defensive defaults: 1 MiB input, 100,000 tokens, 100,000 nodes, depth 256, 128 attributes per element, 256-character names and 16,384-character attribute values.
- Added 12 deterministic unit/property-style tests, including a seeded 500-input malformed HTML corpus. This corpus is a deterministic smoke-fuzz baseline, not a replacement for coverage-guided fuzzing or WHATWG conformance suites.
- Explicit exclusions: no network, JavaScript execution, storage, meta-charset sniffing/legacy encodings, full WHATWG tokenizer/insertion modes, table foster parenting, adoption-agency algorithm, templates, SVG/MathML or WebIDL.
- Tests: source has not been executed. No Gradle build, unit-test result, Android instrumentation run, CI run or real-device test is claimed.
- No new dependency, Core contract, workflow/script, updater, signing, version, release or main-branch change. PR #105 and PR #106 remain Draft/Open/Not merged.
- No Firefox/Mozilla source or assets were copied.



## 25. Session report — 2026-12-09 (B3 IPC v1 envelope and HELLO handshake)

- Phase: B3 — isolated Renderer bootstrap, IPC protocol v1 and E0 parser/DOM proof of concept.
- Status: DOING. The protocol envelope and handshake source are committed; no test execution or end-to-end acceptance is claimed.
- Added a closed Renderer message-type registry and an AIDL Parcelable declaration for RendererProtocolEnvelope.
- Envelope fields: protocol major/minor, 128-bit lowercase-hex session/page/request IDs, document generation, monotonic sequence number and closed message type.
- Structural validation rejects unsupported major versions, negative minor/generation, non-positive sequence numbers, malformed IDs and unknown message codes.
- Added host-side validation helper for exact session/page/generation matching and strictly increasing sequence numbers.
- Enforced a 16 KiB remaining-Parcel limit before decoding envelope fields; the envelope itself contains no variable-size page payload, URL, header or credential.
- Changed the isolated Renderer AIDL endpoint to accept one HELLO envelope per isolated service instance; the first message must use generation zero and sequence one. The service still exposes no network, storage, Core or page-rendering capability.
- Extended the isolated-service instrumentation fixture to send the HELLO envelope through Binder and receive protocol v1 metadata.
- Added IPC unit tests for Parcel round-trip, unknown wire type, malformed IDs/version/generation/sequence, wrong session/page, stale/replayed sequence, serialized-size bound and oversized Parcel rejection. Added a Binder instrumentation path that accepts a valid next sequence and rejects replay, cross-page, stale-generation and wrong-direction messages.
- Tests: source is authored but has not been executed. No Gradle build, JUnit result, Android instrumentation, Binder-death/reconnect test, CI run or real-device test is claimed.
- Remaining B3 work includes binder-death/reconnect and descriptor lifecycle tests, broader transport-level adversarial cases, and running the parser/IPC/instrumentation suites in a supported Android build environment.
- No new dependency, Core contract, workflow/script, updater, signing, version, release, PR metadata or main-branch change. PR #105 and PR #106 remain Draft/Open/Not merged.


## 26. Session report — 2026-12-09 (B3 workflow trigger verification and owner authorization)

- Phase: B3 — Engine Foundation.
- Status: DOING; this report corrects the previous session's CI-trigger assumption. It does not close B3.
- Owner explicitly authorized changes to the GitHub Actions workflow if needed to complete B3.
- Re-inspected `.github/workflows/android-build.yml` on `feature/browser-firefox-parity`. The workflow already has a `push` trigger for this exact branch and also declares `workflow_dispatch`. Therefore no workflow edit is required to run the existing Android validation; a new commit pushed to this branch should trigger the configured build. The previous statement that the workflow did not trigger on this branch was incorrect and is withdrawn.
- The available GitHub integration in this session exposes workflow-run inspection and rerun operations but no workflow-dispatch operation. Use the already configured push trigger; do not change workflow semantics unnecessarily.
- Existing workflow runs for the prior B3 implementation commit were not present in the inspected result. A docs-only commit is being used to verify the configured push trigger; it is not a substitute for the required application-source validation.
- No application source, Gradle configuration, manifest, dependencies, Core contracts, updater, signing, version, release configuration, PR metadata or main branch changed in this report.
- PR #105 and PR #106 remain Draft/Open/Not merged.
- Next: inspect the resulting workflow run and logs, fix any demonstrated failures within B3 scope, then implement and verify Binder death/reconnect and PFD stream lifecycle. Do not mark B3 DONE until all B3 acceptance evidence is available.


## 27. Session report — 2026-12-09 (B3 CI result and test failure)

- Phase: B3 — Engine shell and E0 parser/DOM proof of concept.
- Status: BLOCKED. CI Run `48309427468` on commit `ec4d69bb0bb0c467168f493a19e38f1271ca7816` completed with failure.
- Evidence: lint and `assembleDebug` passed. Unit test task ran 59 tests; 1 failed (`HtmlParserTest.domOperationsMaintainParentAndRejectCycles`, `HtmlParserTest.kt:111`), so 58 passed by difference. The workflow repeated the same failing test across its initial attempt and two retries (3/3). KVM and Android 16 instrumentation/install-launch smoke were skipped because the unit-test step failed. Diagnostics artifact `rain-android-build`, ID `16287213675`, uploaded successfully.
- Failure diagnosis: the test calls `parent.removeChild(child)` and then expects `child.appendChild(parent)` to throw for a cycle. Once detached, `parent` is no longer an ancestor of `child`; the assertion is therefore invalid for the intended cycle check. This is a test defect identified by source inspection; no source fix has been applied in this report.
- Per §3, the same problem reached the three-attempt limit. B3 is marked BLOCKED and no further retry/fix attempt is started in this session.
- Not complete: Binder death/reconnection, PFD stream and descriptor lifecycle, full adversarial transport coverage, and Android 16 instrumentation/smoke evidence.
- No Core, updater, Keystore, signing certificate, Application ID, release workflow, PR state or `main` branch changes. PR #105 and #106 remain Draft/Open/Not merged.
- Next action: report the exact blocker and await an explicit instruction to resume the blocked B3 issue; do not begin B4.


## 28. Session report — 2026-12-09 (B3 owner-authorized reopening and DOM test correction)

- Phase: B3 — Engine shell and E0 parser/DOM proof of concept.
- Status: DOING; owner explicitly instructed the team to resume the previously BLOCKED B3 work.
- Reopened work under the owner instruction; this does not erase the historical 3/3 failure record in session report #27.
- Corrected `HtmlParserTest.domOperationsMaintainParentAndRejectCycles`: the cycle-rejection assertion now runs while the ancestor relationship still exists. After detaching the child, the test verifies that reparenting the former parent is valid and that both parent/child links are updated.
- No production DOM behavior was changed. The failure was an invalid test expectation, not demonstrated production-code failure.
- A fresh CI run is required before claiming the Unit Test suite passes. Binder death/reconnection, PFD stream/descriptor lifecycle, additional adversarial transport tests and Android 16 instrumentation/smoke remain outstanding.
- No Core, updater, Keystore, signing certificate, Application ID, version, Release workflow, scripts, PR metadata or main branch changes. PR #105 and #106 remain Draft/Open/Not merged.

## 29. Session report — 2026-12-10 (B3 implementation and CI acceptance complete)

- Phase: B3 — Engine shell, isolated Renderer process, IPC v1, E0 parser/DOM and lifecycle/adversarial verification.
- Status: DONE for the B3 acceptance scope. B3 remains an E0 proof of concept, not a production web renderer or full HTML5/WHATWG implementation.
- Final code/test commit: `6fe5bbd8afb402073fc04bff705dd6205eb4e877` on `feature/browser-firefox-parity`.
- Final CI: Run `48418280171` — Success. Build/Lint/Debug APK succeeded; 68/68 JVM unit tests passed on attempt 1; KVM version 12 was usable; Android 16 instrumentation completed 26/26 tests with zero failures; install/launch smoke passed with stable app PID `4948` throughout a 30-second observation.
- Test breakdown: 12 HTML parser/DOM tests including the deterministic 500-input malformed-HTML corpus; 7 frame-header tests; 10 protocol-envelope tests; 3 protocol-info tests; 11 Android Renderer lifecycle/adversarial tests. Existing WebView probe and Media3 instrumentation tests remain included. Artifact `rain-android-build`, ID `16341014468`.
- Implemented RendererProcessManager: unique isolated instance name per top-level tab, host-generated opaque session IDs, protocol HELLO handshake, Binder death signal, explicit reconnect with a new instance/session and incremented document generation, and no app-process fallback.
- Implemented/verified per-tab isolation: two concurrently bound top-level tabs receive distinct isolated process IDs; the service checks Process.isIsolated().
- Implemented/verified PFD stream lifecycle: bounded byte budget (1 MiB maximum), bounded timeout (60 seconds maximum), bounded executor (two workers and eight queued tasks), EOF byte count, I/O error, cancellation, timeout, over-budget rejection, invalid-budget rejection, and descriptor release on Renderer process death.
- Implemented/verified adversarial protocol cases: malformed and oversized raw Binder Parcels, malformed Parcelable, replay/duplicate sequence, wrong page/session, stale document generation, wrong message direction, invalid frame-header bounds/overflow and oversized frame declarations. Rejections do not crash the host instrumentation process.
- Added a debug-build-only Renderer termination hook solely for deterministic Binder-death instrumentation. It is guarded by ApplicationInfo.FLAG_DEBUGGABLE; it does not enable release-process termination.
- The existing Android 16 class selector was preserved. A JUnit Suite wrapper makes the selected WebView probe entry point include all 11 RendererIsolatedServiceTest cases; no GitHub workflow or script change was required.
- The final test fixture uses the actual negotiated session ID and document generation from RendererSession; the service's session validation remains strict.
- The B3 transport caps are bootstrap safety limits for this proof of concept, not final product resource budgets. Production values still require target-device measurement and later owner review.
- No new dependency was added. No Core code/contracts, updater, Keystore, signing certificate, Application ID, version, Release workflow, workflow/script, PR metadata or main branch was changed. PR #105 and PR #106 remain Draft/Open/Not merged.
- No Official APK, candidate APK, tag, Release or merge was created.
- Real-device testing remains a separate record to be performed after the planned app update; CI Emulator evidence is not represented as phone evidence.
- B4 has not started. Do not begin B4 until the owner reviews the B3 closeout and authorizes the next phase.



## 30. Owner clarification — 2026-12-10 (B3 acceptance status)

- Owner confirmed that acceptance evidence which passes the defined criteria is accepted as passed; do not keep a completed phase pending or downgrade it without a concrete failed acceptance result.
- B3 remains **DONE** based on CI Run `48418280171` and the evidence recorded in session report #29 and ARCHITECTURE.md §32.
- Physical-device testing remains a separate post-update activity. It is not a prerequisite for B3's GitHub/CI acceptance and must not be represented as completed phone testing.
- B4 remains TODO and has not started. The existing phase gate still requires the owner to review the B3 closeout and explicitly authorize B4 before implementation.
- No application source, tests, build configuration, dependency, workflow/script, Core contract, updater, signing, Application ID, version, Release configuration, PR state or main branch changed in this tracker update.


## 31. Session report — 2026-12-10 (B4 initial CSS engine slice)

- Phase: B4 — CSS Engine.
- Status: DOING; implementation has started but B4 is not accepted or complete.
- Owner approved the initial B4 scope on 2026-12-10: CSS syntax/tokenization and parsing, basic selectors, cascade/specificity/importance, inheritance/computed-style representation, and style invalidation. B5 layout/rendering remains out of scope.
- Created isolated branch `feature/browser-css-engine` from B3 tracker commit `2c4900eb9c69468aebab276eaa73771af676c7d7`; no main-branch or existing-PR changes.
- Added `app/src/main/java/com/rain/browser/browser/engine/css/CssEngine.kt`: bounded CSS tokenization, stylesheet/declaration parsing, selector parsing/matching (type, universal, ID, class, attribute operators and descendant/child/adjacent/general sibling combinators), specificity, author-rule/inline cascade, important handling, a limited inherited-property model, and explicit subtree invalidation APIs.
- Added `app/src/test/java/com/rain/browser/browser/engine/css/CssEngineTest.kt` with 18 unit tests covering tokenization, parser behavior, selectors, specificity, cascade, inheritance, invalidation and configured resource limits.
- Latest verified B4 branch commit: `b07280b6335c2307de6484ee46157bdb810bff2a` (CSS parser, selector matcher, style engine and 18 authored tests are present on the branch).
- Scope limitations still open: the current tokenizer/parser is an initial subset, not yet proven conformant to the complete CSS Syntax Module Level 3; pseudo-classes/elements, namespace selectors, media/conditional rule evaluation, custom properties, complete CSS property grammar/validation, full computed-value resolution and integration with the HTML style element/renderer are not implemented. At-rules are skipped rather than evaluated. DOM mutation notifications are not automatic; the caller must invoke the invalidation API. The initial-value and inherited-property tables are deliberately limited and require standards review.
- The supplied Firefox archive was already audited: its readable CSS files are Android Reader Mode/WebCompat examples, not the native Stylo implementation. They are behavior/examples only; no Firefox code or assets were copied.
- No dependency, Gradle/build configuration, manifest, Core contract, workflow/script, updater, Keystore, signing, Application ID, version, Release configuration, PR state, main branch or APK was changed.
- Tests have not been executed in this session. GitHub Actions lookup for the latest commit returned no push run, no pull-request run and no commit status checks; no local Gradle result or CI pass is claimed. No PR was opened because that action was not authorized. Do not mark B4 DONE until source compilation, unit tests, required CI evidence and documented acceptance review pass.
- Next: complete CSS Syntax Level 3 tokenization/error recovery to the approved subset, strengthen parser/selector/cascade adversarial coverage, run the existing build/test workflow through an authorized path, then update this tracker with evidence.


## 32. Session report — 2026-12-10 (B4 CSS tokenizer hardening)

- Phase: B4 — CSS Engine.
- Status: DOING; the approved B4 acceptance gate is not yet complete.
- Extended CssTokenizer with CSS-oriented token classes for functions, hashes, at-keywords, numbers, percentages, dimensions, quoted strings, bad strings, unquoted URLs, bad URLs, CDO/CDC and delimiters.
- Added signed/decimal/exponent number consumption, CSS name escapes including hexadecimal escapes and optional trailing whitespace, escaped string/name handling, URL token handling and EOF recovery for unterminated comments/strings.
- Corrected URL token classification when whitespace precedes a quoted url() argument; quoted URL arguments remain FUNCTION + STRING tokens, while unquoted URL arguments use URL/BAD_URL tokens.
- Expanded CssEngineTest.kt to 21 test methods. New coverage includes dimension and exponent numbers, percentages, escaped hash names, functions, bad-string recovery, unterminated-comment recovery, URL and bad-URL tokens.
- Source commits: f8b97040df4676c4f4261a249c0a712bff14c72b, f7c7234fa7f9e5edad10b16a162718894661ad42, de0ae94b3c38da3a705f83273de38b4b2e81386d, 90120806b87df443b83601ee4f653f525eb364c1.
- Test commits: 67e8c3c7f1a627a519094f11be3b6fb9a3c6661d, 93c327c0ad274f14c53209581f269226ce954c7f, bf3b871ea2f54e36111e836f904ed168e2ab114c, a155c609d8cf32347c68a8dca2ad6ce10818527e.
- CI run 48432077634 passed on the initial CSS implementation commit 50db47701057dcfb164d93ec67686cf808b1f3eb; it predates the tokenizer hardening in this report and does not validate these changes. CI run 48439336545 was cancelled by a subsequent push. No pass is claimed for the latest source.
- The tokenizer now covers more of the CSS Syntax tokenization model, but complete CSS Syntax Level 3 conformance is still unproven. Unicode-range tokens, full URL/token edge cases, a standards-complete parser/error-recovery model and a broad CSS conformance corpus remain open. The stylesheet parser still has a separate hand-written source scanner; the tokenizer is not yet the parser's sole input.
- Existing limitations remain: at-rules are skipped, selector grammar is limited to the approved basic selector profile, custom properties and cascade layers are not implemented, property grammar/validation and full computed-value resolution are incomplete, and DOM invalidation remains caller-driven.
- No dependency, build configuration, manifest, Core contract, workflow/script, updater, Keystore, signing certificate, Application ID, version, Release configuration, PR metadata, main branch or APK was changed.
- Next: run the full Android build/test workflow against the latest tokenizer changes; fix any compile/test failures without weakening tests; then continue standards-driven parser, selector, cascade and invalidation coverage. B4 remains DOING.


## 33. Session report — 2026-12-10 (B4 selector, parser recovery and cascade hardening)

- Phase: B4 — CSS Engine.
- Status: DOING; no B4 acceptance or completion claim.
- Corrected CSS selector identifier-start validation: unescaped leading digits, lone hyphens and hyphen-digit starts are rejected; double-hyphen and escaped-digit identifiers are accepted. CSS escapes following a leading hyphen are recognized by the tokenizer.
- Selector string parsing now rejects unescaped newlines and consumes valid escaped line continuations. Selector whitespace and stylesheet trivia use only CSS whitespace code points.
- CSS comments are removed without introducing a synthetic whitespace token. Unterminated trailing comments are consumed through EOF by the stylesheet/declaration parser.
- CSS input preprocessing replaces NULL with U+FFFD and normalizes CRLF/CR to LF. Numeric token syntax is restricted to ASCII digits; non-ASCII numerals remain name characters.
- CSS class and `~=` word matching use CSS whitespace only. The limited single-author-origin cascade model resolves `revert` through the inherited-or-initial fallback path; this is not a complete multi-origin cascade implementation.
- Expanded tests to 39 `@Test` methods, including selector grammar/escapes, string line continuation, comment removal and EOF recovery, input preprocessing, ASCII numeric syntax, all supported attribute operators, universal selector, specificity/source order, important-vs-inline priority, and sibling-dependent style invalidation.
- Latest source commit: `6eb78e88d05e4517d682e70266dccf21972e4e28`. Latest test commit: `729ec0a9403534e7b2f6fd6bc8a06a384e83b93f`.
- CI Run `48455587768` targets the latest test commit. At the time of this report it is queued/in progress; Build, Unit Tests, KVM, Android 16 instrumentation and smoke-test results are not yet available. Earlier runs cancelled by newer pushes are superseded runs, not recorded test failures.
- No dependency, Gradle configuration, manifest, Core contract, workflow/script, updater, Keystore, signing certificate, Application ID, version, Release configuration, PR metadata or main branch was changed. No PR, APK, tag or Release was created.
- Remaining: inspect the latest CI result, continue standards-oriented CSS parser/tokenizer and cascade/invalidation review, then update this tracker with final evidence. B5 remains TODO and must not start until B4 passes its acceptance gate.


## 34. Session report — 2026-12-10 (B4 CSS CI validation and selector fixture correction)

- Phase: B4 — CSS Engine.
- Status: DOING; CI acceptance for the current implementation snapshot passed, but the approved standards/implementation scope is not yet complete.
- Corrected the test fixture in `acceptsEscapedDigitAndDoubleHyphenIdentifiers`: the prior test incorrectly tried to match the type selector `--custom-tag` against an element named `custom-tag`. The fixture now places `--custom-tag` in the element's class attribute and tests `.--custom-tag`. Escaped numeric ID/class assertions remain unchanged. No production CSS behavior was changed by this correction.
- Test commit: `07fc127e6f54814c67e958eca5aace564eeb2c04`.
- CI Run `48458166187` — Success for the exact test commit above. Build/Lint/Debug APK assembly passed; JVM unit-test task passed on attempt 1; KVM version 12 was usable; Android API 36 instrumentation task completed successfully; install/launch smoke passed with stable app PID `4927` throughout a 30-second observation. Artifact: `rain-android-build`, ID `16359149504`.
- The successful run supersedes the earlier cancelled/failed validation attempts. The earlier failed run exposed the invalid test fixture; it did not establish a production CSS assertion failure.
- The CSS test file contains 39 authored `@Test` methods. The CI result validates the branch snapshot at this commit, not complete CSS Syntax Level 3 conformance or browser integration.
- Remaining B4 work: the stylesheet parser still has a separate hand-written source scanner rather than consuming the CSS tokenizer's token stream as its parser input; full tokenizer/parser recovery and CSS Syntax Level 3 conformance are not demonstrated; pseudo-classes/elements, namespaces, at-rule evaluation, custom properties, complete property grammar/computed-value resolution, and automatic DOM mutation observation remain outside the current implementation. The approved selector profile and cascade behavior still require standards-oriented edge-case review.
- B5 remains TODO and must not start until B4's approved acceptance criteria are completed and recorded.
- No dependency, Core contract, updater, Keystore, signing certificate, Application ID, version, Release workflow, PR metadata or main branch was changed. No PR was merged and no Official APK, tag or Release was created.
- Real-device testing remains a separate post-update activity; Android Emulator CI evidence is not phone evidence.


## 35. Session report — 2026-12-10 (B4 token-stream parser and escaped-EOF correction)

- Phase: B4 — CSS Engine.
- Status: DOING; the parser architecture has been advanced and new conformance-oriented cases added, but the latest code snapshot is awaiting CI validation and B4 is not closed.
- Refactored stylesheet rule-boundary parsing to consume `CssTokenizer` tokens. Qualified-rule opening braces, matching block braces and at-rule skipping are now determined from token types rather than independent raw-character scanning.
- Refactored declaration segmentation and colon detection to use token boundaries and nested component depth. Function tokens count as an opening parenthesis so semicolons/colons inside functions do not split declarations.
- Corrected escaped-EOF handling: a trailing backslash is a valid CSS escape and produces U+FFFD in names/identifiers. The selector escape path now follows the same behavior.
- Added coverage for quoted/escaped braces, semicolons inside function tokens and escaped EOF in identifiers, dimensions, URLs and selectors. The CSS test file now contains 43 authored `@Test` methods.
- Relevant normative reference: CSS Syntax Module Level 3, tokenization and parsing algorithms: https://www.w3.org/TR/css-syntax-3/
- Relevant upstream behavioral reference: WPT `css/css-syntax/escaped-eof.html`: https://github.com/web-platform-tests/wpt/blob/master/css/css-syntax/escaped-eof.html. The RAIN test is independently authored; no WPT test harness or third-party code was copied.
- Latest source commit: `fe6c0065e2b5dc5e1fc53d4f28fd6cd3910dd230`. Latest test commit: `e25e3533835443e9d91c2175e85098f0537493e9`.
- CI Run `48459955494` was started for the latest test commit. Its result is not yet available at this report's preparation; do not claim this snapshot passed until a completed CI result is inspected.
- Remaining standards work includes full tokenizer edge coverage (including optional Unicode-range tokenization and complete token metadata), CSS Syntax component-value/block parsing and error recovery, broader WPT-derived coverage, and review of selector/cascade/property semantics. Property grammar, shorthand expansion, custom properties, full computed-value resolution, automatic DOM mutation observation and renderer integration remain incomplete or out of B4's approved initial profile.
- B5 remains TODO and must not start until B4 acceptance is complete.
- No dependency, Core contract, updater, Keystore, signing certificate, Application ID, version, Release workflow, PR metadata or main branch was changed. No PR was merged and no Official APK, tag or Release was created.
- Real-device testing remains a separate post-update activity; CI Emulator evidence is not phone evidence.


## 37. Session report — 2026-12-10 (B4 CSS string-token EOF recovery)

- Phase: B4 — CSS Engine.
- Status: DOING; the correction is committed and the latest CI validation is in progress. B4 is not closed.
- Corrected CSS string token EOF behavior: reaching EOF without a closing quote now returns a STRING token; a trailing backslash is consumed as an escaped code point and contributes U+FFFD. BAD_STRING remains reserved for an unescaped newline encountered before the closing quote.
- Added a regression test for ordinary unterminated strings and escaped EOF. The existing bad-string test now uses an unescaped newline. The CSS test file contains 44 authored `@Test` methods.
- Source commit: `2deb9b79c0d066f8434424a60470c22e30d05d24`.
- Test commits: `78c12ac8131b6a21d83eac97ecbf7c009ccebf1f` and `2f019ac9e186caf189f63e76e37907c3d0387aea` (final expected-value correction).
- Prior snapshot CI Run `48460060497` — Success: Build/Lint/Debug APK assembly and JVM unit-test task passed; Android API 36 instrumentation completed; install/launch smoke passed with stable PID `5142` over 30 seconds. Artifact `rain-android-build`, ID `16360889192`. This run predates the EOF string-token correction.
- Latest CI Run `48461560112` is in progress against the corrected source/test snapshot. No pass is claimed until its completed result and job steps are inspected.
- Remaining B4 work: full CSS Syntax Level 3 tokenizer/parser conformance is not demonstrated; component-value/block parsing and complete error recovery, broad WPT-derived coverage, selector/cascade edge cases, supported-property grammar/computed values and integration remain open. The initial profile's explicitly unsupported pseudo-selectors, namespaces, at-rule evaluation, custom properties and cascade layers remain limitations.
- B5 remains TODO and must not begin until B4's approved acceptance criteria are complete.
- No dependencies, build configuration, workflow/scripts, Core contracts, updater, Keystore, signing certificate, Application ID, version, Release workflow, PR metadata or main branch were changed. No PR was merged and no APK, tag or Release was published.
- Real-device testing remains separate and is not represented by Emulator CI evidence.


## 39. Session report — 2026-12-10 (B4 CI validation and remaining acceptance work)

- Phase: B4 — CSS Engine; status remains DOING.
- Latest snapshot commit: `f192f3def60d652b9a1a58e9a4999f7e4ee3a810`.
- CI Run `48466236457` completed with conclusion SUCCESS for that exact commit. The single workflow job completed all listed steps successfully: lint and Debug APK assembly, JVM unit tests, KVM verification, Android 16 instrumentation and install/launch smoke. Artifact: `rain-android-build`, ID `16363368994`.
- The CI result closes the pending validation for the corrected bad-string newline fixtures. It does not establish complete CSS Syntax Level 3 conformance and does not close B4 by itself.
- The current CSS implementation has 44 authored CSS test methods. Remaining B4 acceptance work is to complete and validate the approved parser/tokenizer behavior (including component values, nested blocks and malformed-input recovery), review supported selector/cascade edge cases, verify inheritance/computed-style semantics for the supported property profile, and ensure style invalidation tests cover DOM changes and affected subtrees.
- Pseudo-classes/elements, namespace selectors, conditional at-rule evaluation, custom properties/cascade layers, full property grammar/shorthand expansion, full computed-value resolution and automatic DOM mutation observation remain explicitly unsupported/out of the initial B4 profile unless the owner-approved specification is amended. Layout/rendering remains B5 scope.
- B5 remains TODO and must not start until B4 acceptance is completed and documented.
- No PR merge, main-branch update, dependency/build/workflow change, Core/updater/signing/Keystore/Application ID/version/release change, APK publication, tag or Release was made. Physical-device testing remains separate from CI evidence.


## 40. Session report — 2026-12-10 (B4 nested component-value parser)

- Phase: B4 — CSS Engine; status remains DOING.
- Added `CssComponentValueParser`, which consumes the existing CSS token stream into nested function and simple-block values, preserves unmatched closing tokens, and represents EOF-terminated functions/blocks with `closed=false`.
- Added configurable input, nesting-depth and component-count bounds. The parser does not add a dependency and does not change the Android Core, IPC, build configuration or release path.
- Added three regression tests for nested functions/blocks, EOF recovery/unmatched closers, and parser resource budgets. CSS test file now contains 47 authored test methods.
- Source commit: `43a54e2341861bfb650c396f45874c8ce8bce1ab`; test commit: `74eb11a40a0528b31683bb0b5fa88b8a5a599282`.
- CI Run `48481173715` was queued for the exact test commit when this report was written. Do not claim it passed until its completed result and job steps are inspected.
- This addition advances component-value/block parsing but is not by itself proof of full CSS Syntax Level 3 conformance or complete B4 acceptance. Remaining acceptance review includes parser/tokenizer recovery edges, supported selector/cascade cases, computed-style semantics for the approved property set, and invalidation after attribute/child-list changes.
- B5 remains TODO and must not start until B4 acceptance is complete. No PR was merged, no main branch update, no Official APK, tag or Release was created; no signing, Keystore, Application ID, version, updater or Release workflow change was made. Physical-device testing remains separate.


## 41. Session report — 2026-12-10 (B4 failed CI diagnosis and test expectation correction)

- CI Run `48481173715`, attempt 2, completed with FAILURE for test commit `74eb11a40a0528b31683bb0b5fa88b8a5a599282`.
- Lint and Debug APK assembly passed. JVM unit tests ran 123 tests and reported two failures; KVM verification and Android 16 instrumentation were skipped by the workflow after the unit-test gate failed.
- Failure 1: `declarationParserRecognizesImportantOnlyAsTrailingTopLevelTokens` expected the CSS string declaration value without its surrounding quotes. The parser preserves the quoted CSS string token in the declaration source value; corrected the expected value to include quotes.
- Failure 2: `childListInvalidationRecomputesSiblingDependentStyles` expected a missing `color` value after the sibling selector stopped matching. The style engine correctly supplies the supported initial value `color: black`; corrected the assertion to verify that initial value.
- Test-only correction commit: `b54cb7ef4a6360d226962e15fccf1ff369db7269`. No production CSS implementation was changed for these two failures.
- This is a new test-failure diagnosis and correction; rerun CI against the corrected test commit before treating the workflow gates as passed. Do not bypass, skip or weaken tests.
- B4 remains DOING. A passing CI run alone will not establish full CSS Syntax Level 3 conformance or close B4; the remaining parser/tokenizer recovery, selector/cascade, computed-style and invalidation acceptance review is still required. B5 remains TODO.
- No PR was merged, no main-branch update, Official APK, tag or Release was created. No Keystore, signing certificate, Application ID, version, updater or Release workflow change was made. Physical-device testing remains separate.


## 42. Session report — 2026-12-10 (B4 corrected CI gates passed)

- Corrected test commit: `b54cb7ef4a6360d226962e15fccf1ff369db7269`.
- CI Run `48497547054`, attempt 2, completed with SUCCESS: https://github.com/phukthaisongp1-collab/Rain/actions/runs/48497547054
- Confirmed successful steps: lint and Debug APK assembly; JVM unit tests (passed on test attempt 1); KVM version 12 installed and usable; Android API 36 instrumentation; install/launch smoke test; diagnostics artifact upload.
- Android 16 smoke evidence: `SMOKE_RESULT=PASS`; process remained stable for 30 seconds with PID `4906`.
- Artifact: `rain-android-build`, ID `16377687408`.
- This CI result validates the workflow gates for the exact corrected snapshot only. It does not establish full CSS Syntax Level 3 conformance or close B4 by itself.
- B4 remains DOING pending code-level acceptance review of tokenizer/parser recovery, selector/cascade supported-profile behavior, computed-style semantics and style invalidation. B5 remains TODO and must not start before B4 acceptance.
- No PR merge, main update, Official APK, tag, Release, signing/Keystore, Application ID, version, updater or Release workflow changes were made. Physical-device testing remains separate.


## 43. Session report — 2026-12-10 (B4 detached-node style invalidation)

- Phase: B4 — CSS Engine; status remains DOING.
- Code review found that `invalidateAfterChildListChange(parent)` only cleared the still-attached subtree. A removed element could therefore retain a cached style based on its former ancestor/sibling selector context.
- Changed child-list invalidation to clear the style cache globally. This is deliberately conservative because the current API receives only the parent and cannot identify children already detached from it.
- Added regression test `childListInvalidationClearsCacheForRemovedNodes`, covering a removed `span` that previously matched `div > span` and must return to the initial style after invalidation.
- Source commit: `f2dd7304db2892c60e18d5d97132bbb7c01fbe7c`; test commit: `4c6281388a3d18db9b7129889adb8e5bde430c46`. CSS test file now contains 56 authored `@Test` methods.
- CI Run `48501216073` (push event) is pending for the exact test commit. No pass is claimed for this correction until the run completes.
- This correction does not provide automatic DOM mutation observation; callers must still invoke the invalidation API after mutations. B4 remains DOING, B5 remains TODO, and full CSS Syntax Level 3 conformance is not claimed.
- No dependency, build/workflow script, Core contract, PR metadata, main branch, updater, signing, version, tag, Release or APK distribution changes were made.


## 45. B4 acceptance closeout — 2026-12-10

- Phase: B4 — CSS Engine; status: DONE for the owner-approved initial B4 scope.
- Accepted implementation/test snapshot: source commit `f2dd7304db2892c60e18d5d97132bbb7c01fbe7c`; test commit `4c6281388a3d18db9b7129889adb8e5bde430c46`; branch `feature/browser-css-engine`.
- CI Run `48501216073` completed with SUCCESS for the exact test commit. The workflow job completed lint and Debug APK assembly, JVM unit tests, KVM verification, Android 16 instrumentation, install/launch smoke and diagnostics artifact upload.
- CSS test file contains 56 authored `@Test` cases. Code-level acceptance review covered:
  - CSS input preprocessing, bounded tokenization, escapes, comments, strings/EOF recovery, numbers, dimensions, percentages, URL/BAD_URL, CDO/CDC and token budgets.
  - Token-based qualified-rule/block boundaries and declaration splitting; bounded nested component-value parsing; malformed selector/declaration recovery and input/rule/declaration/value limits.
  - The approved selector profile: type, universal, ID, class and attribute selectors; supported attribute operators; descendant, child, adjacent-sibling and general-sibling combinators; specificity and invalid-selector rejection.
  - Author-origin cascade behavior for specificity, source order, `!important`, inline declarations and the implemented CSS-wide keyword subset.
  - Initial/inherited/computed style representation for the explicitly supported property set; unsupported properties are ignored rather than represented as fully computed.
  - Explicit style invalidation after attribute and child-list mutations, including detached-node cache invalidation.
- B4 acceptance is scoped to the approved initial implementation profile. It does not claim complete CSS Syntax Module Level 3 conformance or complete browser CSS behavior.
- Explicit limitations/deferred work: optional Unicode-range tokenization and broad WPT conformance corpus; pseudo-classes/elements and namespace selectors; conditional at-rule evaluation (at-rules are skipped); custom properties and cascade layers; complete property grammar, shorthand expansion and variable substitution; full computed-value resolution and multi-origin cascade; automatic DOM mutation observation; CSS-to-layout/renderer integration. Layout, text shaping, display-list generation and painting remain B5.
- Integration contract: callers must invoke the CSS invalidation APIs after DOM mutations; this phase does not add mutation observers or renderer wiring.
- B5 remains TODO and may be started as the next phase only under its own approved scope. No PR was opened or merged, no main-branch change, dependency, build/workflow script, Keystore, signing certificate, Application ID, version, updater, tag, Release or APK distribution change was made. Physical-device testing remains separate.


## 46. Session report — 2026-12-10 (B5 initial layout and software raster slice)

- Phase: B5 — Layout, text shaping, display list and first Renderer.
- Status: DOING; the first implementation slice is committed, but B5 acceptance is not complete.
- Owner explicitly approved Android SDK `Paint` and `Canvas` as a software output adapter. RAIN retains ownership of layout geometry, text-run placement, line breaking and display-list commands.
- Created branch `feature/browser-layout-renderer` from the accepted B4 implementation branch; no existing PR branch or main branch was changed.
- Added `LayoutEngine.kt` with bounded viewport/node/text budgets, initial block/inline traversal, CSS computed-style consumption, basic box geometry, grapheme-boundary text segmentation and text metrics measured with Android `Paint`.
- Added a display-command model for fill rectangles and text runs, plus `SoftwareRasterizer` that renders to a bounded ARGB_8888 Bitmap using Android `Canvas`/ `Paint`.
- Added `LayoutEngineTest.kt` with geometry/text output, Thai grapheme wrapping, software raster output and resource-budget cases. The tests are authored but have not yet been validated by CI.
- Latest layout source commit: `6642d3b9c104a3a1f7ff5be9ebb39b15463ba0a2`; renderer service integration commit: `4e57ba0805d570eeaec9f7e7549a5295d5a7c317`; frame transport commit: `4b7cde786ed0a7edb6544d3c49323079af71df6e`; latest unit-test commit: `9fdf46db8b894c9be520f9e42806f0524457e811`; isolated end-to-end instrumentation test commit: `3931171ffb5bb6feb6feb4c01288c5bfc5572a1c`.
- Explicit current limitations: this is a first scoped layout profile, not CSS layout conformance. Inline descendants are currently flattened to text content; CSS box model, display semantics, intrinsic sizing, word-break/white-space, bidi, vertical writing, replaced elements, images, tables, floats, flex/grid, pagination and accessibility geometry are not implemented. The current grapheme-aware segmentation uses Android Paint metrics and Android text drawing; dedicated target-device Thai shaping evidence is still required.
- Not yet implemented: Browser UI presentation of the received frame, deterministic pixel golden baselines and target-device baseline measurements.
- No dependency, build configuration, workflow/script, Core contract, updater, Keystore, signing certificate, Application ID, version, release workflow, PR metadata or main branch was changed. No PR was opened or merged, no tag/Release/Official APK was created. Physical-device testing remains separate from GitHub/CI acceptance.


## 47. Session report — 2026-12-10 (B5 bounded pixel-frame IPC)

- Phase: B5 — Layout, text shaping, display list and first Renderer.
- Status: DOING; the frame-transfer contract and host-side receive utility are implemented, but no end-to-end webpage rendering is claimed.
- Added the AIDL `IRendererFrameCallback` callback carrying a validated `RendererFrameHeader` and a `ParcelFileDescriptor` pixel stream. `IRainRendererService` now allows the Browser Host to register the callback; `RendererProcessManager` exposes registration for a live isolated session.
- Added `RendererFrameTransport`: renderer-side dispatch emits explicitly encoded RGBA_8888 rows through a PFD pipe on a caller-supplied executor; host-side receive validates generation, dimensions, stride, format and byte budget before allocating a Bitmap, rejects truncated/trailing data and closes descriptors.
- Added an isolated-service publication entry point that checks active session initialization and document generation before dispatching a frame.
- Added three Robolectric tests for RGBA pixel round-trip, stale-generation rejection and truncated-stream rejection. Combined with the five initial layout tests, eight B5 tests are authored; none are yet verified by CI.
- Frame limits are currently 4096 pixels per dimension and 32 MiB per frame. These are conservative implementation caps, not measured target-device budgets.
- CI did not run for this branch: the existing `.github/workflows/android-build.yml` push branch list does not include `feature/browser-layout-renderer`. The workflow was intentionally left unchanged because no B5 workflow modification was approved. Do not claim build, lint or test success.
- Remaining B5 work: connect the document stream to parser/style/layout/raster execution inside RendererService; register a real Host callback and present received frames in the Browser UI; add deterministic geometry/pixel golden baselines, adversarial frame-stream tests, cancellation/backpressure/timeout handling and target-device measurements.
- No dependency, build configuration, workflow/script, Core contract, updater, Keystore, signing certificate, Application ID, version, release workflow, PR metadata or main branch was changed. No PR was opened or merged, no tag/Release/Official APK was created. Physical-device testing remains separate.


## 48. Session report — 2026-12-10 (B5 isolated static-document render path)

- Phase: B5 — Layout, text shaping, display list and first Renderer.
- Status: DOING; a first isolated static-document render path and an end-to-end instrumentation test have been authored. CI validation is still pending.
- Added a typed viewport update to the Renderer AIDL contract. Browser Host supplies viewport width, height and device scale through a session-bound `UPDATE_VIEWPORT` envelope; the isolated process validates the envelope and applies the bounded viewport limits.
- `RendererService` now collects bounded `LOAD_DOCUMENT` bytes, parses them with the existing E0 HTML parser, extracts inline `style` elements, computes B4 styles, invokes B5 layout and software rasterization, then publishes the frame through the registered PFD callback. Script/style/head metadata nodes are excluded from the initial visual layout.
- Added a separate bounded frame-writer executor and cancellable frame-transfer handle. Stream cancellation, service shutdown and frame-transfer timeout close the PFD writer; document cancellation is checked before parsing, layout, raster and frame dispatch.
- Added instrumentation test `rendersStaticHtmlInIsolatedProcessAndStreamsPixelsToHost`: it binds an isolated Renderer, sends a viewport update, submits a static HTML document with inline CSS, receives RGBA pixels through the callback and checks for rendered red text. This test is authored but has not run.
- B5 authored test inventory: five layout tests, three frame-transport Robolectric tests and one isolated static-render instrumentation test. These are test source counts, not pass counts.
- Current profile remains local static HTML/CSS only. No navigation/network broker, external stylesheet/image loading, JavaScript, form actions, or arbitrary public-web compatibility is enabled. The E0 parser and B4 CSS limitations remain in force.
- Current limitations include partial block/inline layout, incomplete CSS box/formatting contexts, incomplete Thai word/line-break and shaping conformance, no full bidi/vertical writing, no replaced elements, and no UI presentation adapter yet. Frame timeout/cancellation is bounded but still requires adversarial instrumentation coverage and review.
- CI remains unrun because `feature/browser-layout-renderer` is not in the current Android Build workflow's push-trigger branch list. The workflow was not modified without B5-specific approval. No Build/Lint/JVM/Instrumentation pass is claimed.
- No dependency, Core contract, workflow/script, updater, Keystore, signing certificate, Application ID, version, release workflow, PR metadata or main branch was changed. No PR was opened or merged, no tag/Release/Official APK was created. Physical-device testing remains separate.


## 49. Session report — 2026-12-10 (B5 static render integration and cancellable frame delivery)

- Phase: B5 — Layout, text shaping, display list and first Renderer.
- Status: DOING; static local-document rendering now has a complete initial Renderer-side path and Host callback transport, but acceptance gates remain open.
- The Browser Host can send a session- and generation-validated `UPDATE_VIEWPORT` envelope with width, height and device scale. The isolated service stores the bounded viewport and requires both viewport and frame callback before attempting a rendered output.
- `LOAD_DOCUMENT` input is bounded before parsing. The Renderer reuses the existing E0 HTML parser, extracts inline `style` elements, uses the B4 computed-style engine, runs the initial B5 layout/display-list path, rasterizes to software ARGB_8888 and sends explicit RGBA_8888 rows over PFD.
- The frame transport validates generation, dimensions, stride, pixel format and byte budget on the Host side. The frame writer is bounded and cancellable; the active stream can cancel an in-progress frame transfer, and the Renderer applies a bounded transfer deadline.
- The isolated instrumentation case `rendersStaticHtmlInIsolatedProcessAndStreamsPixelsToHost` covers viewport setup, HTML/CSS input, Renderer-side raster, frame callback and pixel receipt. It remains authored-only until CI executes.
- The current B5 test inventory is nine authored tests: five layout tests, three frame transport tests and one end-to-end isolated-render instrumentation test. No pass count is claimed.
- Important limitations: the visual profile is static local HTML/CSS only; no network resources, JavaScript, form submission, image/replaced-element decoding, full CSS formatting contexts, full Thai shaping/line-breaking conformance, bidi/vertical writing, or Browser UI presentation. Inline descendants are still flattened in the initial layout profile. Pixel goldens, adversarial cancellation/backpressure tests and device measurements remain required.
- CI has not run because `feature/browser-layout-renderer` is absent from the existing Android Build workflow push branch list. The workflow has not been modified. A B5-specific owner approval is required before adding this branch to that build/test trigger; this is not a Release workflow change.
- No dependencies, Core contracts, build scripts, workflows, updater, Keystore, signing certificate, Application ID, version, Release workflow, PR metadata or main branch were changed. No PR was opened or merged, no tag/Release/Official APK was created. Physical-device testing remains separate.


## 50. Session report — 2026-12-10 (B5 detailed implementation and Firefox-reference audit)

- Phase: B5 — Layout, text shaping, display list and first Renderer; status remains DOING.
- Audited the current `feature/browser-layout-renderer` snapshot at `fdb58fc2049ba7008088d5458508fb583419838f`, the current B5 tracker/architecture requirements, the exact CI XML artifact, and the supplied `Firefox-Research-Full.zip`.
- CI Run `48541078536` (#1728) completed FAILURE for the exact branch HEAD. Lint and Debug APK assembly passed. JVM tests: 132 completed, 1 failed (`LayoutEngineTest.wrapsThaiTextAtGraphemeBoundariesWithoutDroppingCharacters` at line 46). The text-concatenation assertion passes, but the distinct-baseline assertion fails: text is retained, yet the layout produced one line. `RendererFrameTransportTest` passed 3/3, confirming the local/remote PFD ownership correction. KVM and Android 16 instrumentation were skipped by the workflow after the JVM gate failed. Artifact: `16404540446`.
- Thai failure diagnosis: `measuredFragmentWidth` accepts every finite positive `Paint.measureText` value; the deterministic fallback only runs for zero/non-finite measurements. A small positive Robolectric measurement could therefore bypass the fallback and prevent wrapping. This is the leading code-level hypothesis; the artifact does not contain numeric Paint measurements, so it is not yet proven. The current `graphemeClusters` implementation is a simplified code-point/combining-mark splitter, not a full Unicode grapheme algorithm or Thai dictionary line-break implementation. It separates Thai spacing leading vowels from following consonants, so it cannot claim correct Thai word/syllable line breaking. Drawing each fragment as a separate `DrawText` command also requires shaping validation; current tests do not prove complete Thai shaping.
- Additional confirmed code-level findings:
  1. `displayFor` cannot distinguish the CSS initial `display:inline` value from an explicitly declared `display:inline`. Semantic block elements therefore remain block even when CSS explicitly asks for inline.
  2. `layoutBlock` returns zero height for `visibility:hidden`. CSS visibility should suppress painting while preserving layout; descendants may also override visibility.
  3. Inline descendants are flattened to `child.textContent`, losing nested element boundaries and their individual computed styles.
  4. Background placeholder commands are matched only by identical x/y and zero height. Nested boxes sharing an origin can replace the wrong placeholder; fallback insertion at command index zero can also disturb intended stacking order.
  5. `RendererFrameHeader` contains document generation, dimensions, stride, format and byte count, but no frame sequence or viewport revision. Architecture §21.3 requires a frame sequence; §26 requires stale frames to be dropped. A same-document frame produced for an old viewport cannot currently be distinguished by generation alone, and receiver limits are maxima rather than an exact current viewport match.
  6. The real Browser Host UI presentation adapter is not implemented. The instrumentation test receives pixels and checks for a red pixel, but production Browser UI does not yet present the frame. Architecture §23.3 explicitly requires host-owned bitmap/surface presentation.
  7. Pixel golden baselines, adversarial cancellation/backpressure coverage and target-device performance/memory measurements remain outstanding under B5 acceptance.
- Firefox reference audit: the nested ARM64 APK contains 20 native libraries, including `libxul.so` (154,849,240 bytes). The supplied archive has no readable Gecko native layout/text-shaping source; those internals cannot be audited from this APK. Decompiled Android Java classes show Firefox's platform graphics bridge: `SurfaceAllocator` / `RemoteSurfaceAllocator` acquire and release per-client surface handles, register Binder death cleanup, and manage `GeckoSurfaceTexture` use counts; `GeckoSurface` parcels Android `Surface` objects; the GPU process owns compositor surfaces. This is evidence about Android surface lifecycle, not Gecko's internal layout algorithm. RAIN's PFD raw-pixel design differs intentionally and matches its own approved architecture §§21.5 and 23.3; do not replace it with Firefox's Surface design.
- No application source was changed during this audit. No tests were removed/weakened, no workflow was bypassed, and no main/Release/Keystore/signing/App ID/version/PR state was changed. B5 remains DOING. The Thai wrapping issue is now at corrective attempt 2; the next source correction is attempt 3 and must address the measured-width/line-buffer problem without weakening the assertion. If that attempt fails, mark the issue BLOCKED under §3.


## Owner decision — selective Mozilla source reuse (2026-12-10)

The owner explicitly approved changing the prior source policy: RAIN may now **copy and adapt selected source code from the official Mozilla Firefox source repository** to build RAIN Engine components. This supersedes the earlier blanket prohibition on copying, porting or adapting Mozilla source code in §1 and the earlier independent-reimplementation-only direction. The pinned per-file source evidence and current dispositions are maintained in `browser/SOURCE_REUSE_MANIFEST.md`.

The approved scope is selective source reuse, not embedding GeckoView, Gecko as a complete engine, or importing the complete Firefox application:
- INSEE remains the RAIN JavaScript Engine component name. SpiderMonkey is an initial source candidate for review and possible integration; this is not yet a dependency or implementation approval.
- SINGTO remains the RAIN Rendering Engine component name. WebRender is an initial rendering-backend candidate for review; it is not by itself a complete layout engine.
- HTML parsing, CSS/style, layout, line breaking, graphics and other subsystems must be evaluated independently. No component is selected merely because it exists in Firefox.
- Keep RAIN-owned APIs, Browser Host, process/security boundaries and module contracts. The existing PFD pixel-frame contract remains in force unless the owner separately approves a documented architecture change.
- Do not copy decompiled APK code, Firefox UI/product assets, branding, icons or strings.
- Audit every copied file's actual license header, adjacent license files, generated-source origin and dependency tree. Preserve notices and record source path, exact source commit, local modifications and required source availability. Do not assume the whole repository is uniformly MPL-2.0.
- Exclude Glean, Nimbus, Adjust, Sentry, analytics and all browsing-data telemetry. Optional Mozilla features and transitive dependencies must be checked before adoption.
- No Mozilla source has been copied into RAIN by this decision or by the initial source audit below.

### Source baseline pinned for reproducible research

- Official repository: https://github.com/mozilla-firefox/firefox
- Audit baseline commit: `931381b1133c7a436c9a9c63fb8d6fd100f65b51` (2026-12-10)
- This SHA pins the source snapshot used for the current study only. It does not mean every file at that revision is approved for reuse.

### Phase impact

- B1 and B2 are reopened as DOING for a focused source-reuse, per-file license, dependency, Android build and architecture compatibility review.
- B3 and B4 retain their recorded acceptance evidence; do not silently rewrite or erase their history. Any later source substitution requires a separately documented impact/acceptance decision.
- At the time of this 2026-12-10 decision B5 was DOING; it was later accepted as DONE for the first static-renderer prototype only (see §66 and the current tracker §4). This historical status does not imply Gecko/WebRender parity.
- B6 is currently blocked by the reopened B1/B2 source-reuse and architecture gates, even though the scoped B5 prototype is accepted.
- No PR is opened or merged. No main-branch, workflow, script, dependency, updater, signing, version, release, tag or APK distribution changes are authorized by this decision alone.


## 51. Session report — 2026-12-10 (B5 Thai wrapping corrective attempt 3 plan)

- Phase: B5 — Layout, text shaping, display list and first Renderer; status remains DOING.
- Rechecked the latest CI Run `48551333048` (#1739) and its job logs. Lint and Debug APK assembly passed; 132 JVM tests completed with one failure in `LayoutEngineTest.wrapsThaiTextAtGraphemeBoundariesWithoutDroppingCharacters` at line 46. The workflow retried the same source snapshot three times; the assertion remained failing. KVM and Android 16 instrumentation were skipped by the unit-test gate.
- Re-read the exact current `LayoutEngine.kt` and test. The test confirms text concatenation is preserved but all emitted runs share one baseline. The implementation returns any finite positive `Paint.measureText` width unchanged; therefore an implausibly small positive measurement can bypass the existing zero/non-finite fallback. This is a leading hypothesis, not a measured fact from the logs.
- Corrective attempt 3 plan: for Thai fragments, calculate a deterministic lower-bound advance from font size and grapheme content, then use the greater of the platform measurement and this lower bound. Keep platform measurements when they are larger. Preserve the existing assertions and add a direct regression test for the lower-bound behavior where feasible. Do not claim Thai dictionary line breaking or complete shaping conformance from this scoped fix.
- Attempt policy: this is the third and final source correction for this Thai wrapping failure. If the next CI run still fails, mark the Thai issue BLOCKED and stop further retries unless the owner explicitly authorizes a new approach.
- No source code, tests, Gradle, dependency, workflow, IPC, PFD contract, Core, updater, signing, version, Release, PR metadata or main-branch files changed in this planning step. No CI success is claimed.


## 52. Session report — 2026-12-11 (B5 Android 16 Renderer failure diagnosis)

- Phase: B5 — Layout, text shaping, display list and first Renderer; status remains DOING.
- CI Run #1741 (`48560124928`) completed FAILURE for source commit `18fe2272c81cc1378ec74c5a7cb261e69d35ce3c`. Lint/Debug APK, JVM tests, KVM verification and artifact upload passed. Android 16 instrumentation ran 27 tests: 26 passed and one failed.
- The only failure is `RendererIsolatedServiceTest.rendersStaticHtmlInIsolatedProcessAndStreamsPixelsToHost` at line 117. The stream completion status was expected to be `COMPLETE (0)` but was `RENDER_ERROR (7)`. Other Renderer isolation, Binder lifecycle, PFD stream validation/cancellation/timeout, and separate-process tests passed.
- Artifact `16412939065` was downloaded and inspected. Its XML confirms the exact failure. The captured logcat does not contain a Renderer-side exception because `consumeStream` currently catches all render exceptions and converts them to `RENDER_ERROR` without logging the cause.
- The next diagnostic change is limited to emitting a bounded Android error log containing the exception class, message and stack trace at the existing render-error catch. It must not log HTML/CSS content, request payloads, URLs, cookies or other browsing data. No status mapping or test assertion will be changed.
- After the exception is exposed, fix only the proven cause within B5 scope, retain isolated-process execution and the existing PFD pixel-frame contract, then rerun the complete CI workflow.
- Thai wrapping corrective attempt 3 is complete for its original unit-test failure: the Thai wrap test now passes in the 132-test JVM suite. This does not establish full Thai line-breaking/shaping conformance.
- No Mozilla source, dependency, Gradle/NDK/Rust/Cargo/JNI configuration, IPC contract, workflow, updater, signing, version, Release, PR metadata or main-branch file is changed by this diagnosis. B5 remains DOING; B6 remains blocked until B5 acceptance is complete.


## 53. B5 session report — AIDL frame-header parcel boundary diagnosis (2026-12-11)

- CI Run #1743 (`48655783022`) failed Android 16 instrumentation at `RendererIsolatedServiceTest.rendersStaticHtmlInIsolatedProcessAndStreamsPixelsToHost`; JVM tests, lint, Debug APK and KVM passed.
- Artifact `16462096101` Logcat establishes the failure chain: the Host-side Binder callback throws `RendererProtocolViolation: Frame header contains trailing data` from `RendererFrameHeader.CREATOR`; the rejected callback closes the receiving PFD; Renderer frame writer then fails with `EPIPE`; stream completion reports `RENDER_ERROR (7)`.
- Root cause: `RendererFrameHeader.CREATOR` incorrectly treats `Parcel.dataAvail()` as the remaining byte count of the Parcelable itself. In the AIDL transaction, the same Parcel also contains the subsequent `ParcelFileDescriptor`, so the strict zero-trailing-data check rejects a valid frame callback.
- Planned correction: make `RendererFrameHeader` self-delimiting with a bounded size prefix, validate the declared object length and required fields, and advance to the declared end so following AIDL arguments remain available. Preserve strict size/truncation/unknown-format validation. Add regression coverage simulating a following field in the same Parcel and malformed/truncated sizes.
- Do not alter AIDL method signatures, PFD ownership/lifecycle, pixel payload format, frame limits, process isolation, test assertions, or error status mapping.
- After correction, run the full CI workflow and inspect Android 16 instrumentation plus artifact/logcat. No B5 closure until all remaining acceptance gates pass.


## 54. Owner-authorized full code audit and corrective work — 2026-12-11

- The owner approved correcting the defects found during the full repository code audit. Work is limited to confirmed defects and missing safeguards in the existing approved implementation; no unrelated features or architecture replacement.
- Baseline reviewed: branch `feature/browser-layout-renderer`, commit `350b6c25f1722b35149ec166b07102b877b23e5c`. CI Run #1746 (`48661923211`) passed Lint, Debug APK, JVM tests, KVM, Android 16 instrumentation and install/launch smoke. CI success does not close B5 or waive the additional code-review findings.
- Prioritized repair order: (1) IPC frame header validation, stream EOF/read deadline, per-session frame serialization, cancellation and explicit unsupported-command handling; (2) Renderer process bind/lifecycle failure completion; (3) Layout viewport/frame budget consistency, DOM traversal/node counting, inline descendant semantics, visibility/display and background ordering; (4) bounded Core message delivery and acknowledgement correctness; (5) updater lifecycle, Android Back handling, module UI failure isolation, Room schema and build/ABI configuration where confirmed against current project constraints.
- Preserve the existing isolated Renderer, PFD raw-pixel transfer, AIDL method signatures unless a documented approved architecture requirement proves a compatible additive change is needed, no privileged renderer APIs, and all existing security boundaries. Frame sequence and viewport revision are required by Architecture §§21.3/26; implement them only with coordinated versioned protocol changes and regression coverage, without weakening existing validation.
- Do not alter Core public contracts or module message semantics without an approved compatible fix; do not change updater/signing/version/App ID/Release workflow. No PR merge, main-branch update, dependency addition, ABI expansion or workflow/script modification is authorized by this repair approval.
- Every repair must include a regression test. Run lint, all JVM tests, KVM, Android 16 instrumentation and install/launch smoke on the exact branch HEAD. Inspect failures; never weaken assertions or skip gates. Update this report and Attempt Log with evidence.
- This session begins with audit findings only; no application source changes are included in this planning record. B5 remains DOING; B6 remains blocked until B5 acceptance is complete.


## 55. Renderer, DOM and CSS correctness repairs — 2026-12-11

- Owner-approved repair work is in progress on `feature/browser-layout-renderer`; B5 remains DOING and B6 remains blocked.
- Renderer frame metadata now carries a monotonic per-session frame sequence and viewport revision. Protocol minor version is advanced to 1; AIDL method signatures and the PFD raw-pixel transport remain unchanged.
- Renderer viewport updates are serialized with protocol validation. Frames from an obsolete viewport revision are rejected before dispatch. Stream timeout/cancel/completion transitions are synchronized so a completed request cannot later be changed to TIMEOUT.
- Renderer binding now has a finite 15-second connection deadline and completes exceptionally on null binding, pre-connect disconnect or binding death; it never falls back into the app process.
- LOAD_DOCUMENT is the only stream type accepted by this Renderer profile. Unsupported DELIVER_RESOURCE_RESPONSE is rejected rather than consumed and falsely reported as successful. Missing viewport/callback is a render error, not a successful empty render.
- Layout viewport allocation is checked against the 32 MiB frame budget. DOM node counting is no longer double-counted; nested inline styles and non-rendered descendants are handled; hidden content retains layout geometry without painting; background command ordering is stable by command index.
- CSS computed style now records which properties were explicitly specified, allowing an explicit `display:inline` to override the HTML semantic block default. CSS form-feed preprocessing is normalized to LF.
- HTML DOM insertion now recalculates the reference index after moving a sibling and preserves the single-document-element invariant. HTML non-void elements ignore the self-closing flag as required by HTML parsing behavior.
- Regression coverage added for frame sequence/revision validation, DOM insertion and self-closing behavior, CSS display metadata/form-feed normalization, nested inline styles, visibility painting and viewport frame budgets. Android instrumentation also covers unsupported resource response and rendering before viewport/callback setup.
- CI Run `48666159985` for `59f1737fe8764b6cc1f9215c11a9db3191ecd610`: Lint/Debug APK, Unit Tests and KVM passed; Android 16 instrumentation failed 1/27. Root cause was the existing EOF byte-count test expecting RENDER_COMPLETE while it intentionally omitted the now-required viewport and frame callback. The regression test is being corrected to configure a viewport, consume the pixel PFD and assert the expected frame metadata; no production-code rollback or weakened assertion is appropriate. The next exact-HEAD CI must re-run Android 16.
- This batch does not modify Release workflow, signing, keystore, App ID, app version, updater, main branch, PR metadata, dependencies, or NDK/Cargo configuration. B5 acceptance remains open pending exact-HEAD CI, Host presentation integration, golden/adversarial tests and target-device measurements.


## 56. Android 16 EOF-test correction — 2026-12-11

- CI Run `48666159985` confirmed 26/27 Android 16 instrumentation tests passed. The single failure was `pfdStreamCompletesAtEofAndReportsExactByteCount`: it supplied a valid LOAD_DOCUMENT stream but no viewport or frame callback, then expected COMPLETE. The new production behavior correctly returns RENDER_ERROR because no frame can be rendered. The test is corrected to configure viewport revision 1, consume the PFD frame, assert frame sequence 1/revision 1, and then verify EOF byte count and COMPLETE. This preserves the intended successful-render assertion.
- No production source was changed to satisfy the test. Exact-HEAD CI is required before considering the correction verified.


## 57. Renderer service protocol integration correction — 2026-12-11

- A post-commit source audit found the RendererService call site had not yet been wired to the new frame metadata contract. The Parcelable and transport APIs were updated, but the service still called the previous dispatch signature. This was corrected before accepting the new CI result.
- RendererService now snapshots viewport and revision together, serializes viewport validation/update, increments a per-session frame sequence, rejects publication if the viewport revision changed during rendering, and passes sequence/revision to the PFD transport.
- StreamTask timeout, cancellation and completion transitions now share a synchronized terminal-state decision. A timeout cannot overwrite a completed request, and a late completion reports the terminal status that actually won.
- The current exact-HEAD CI must verify this correction. No AIDL method signature, PFD pixel format, process isolation or privileged-access boundary was changed.


## 58. Frame header regression-test constructor update — 2026-12-11

- CI Run `48667656515` passed Lint and Debug APK Build but failed Unit Test compilation. The test helper and arithmetic-overflow fixture still constructed `RendererFrameHeader` with the pre-v1 metadata constructor, omitting required `frameSequence` and `viewportRevision`. The production Parcelable and transport compiled successfully; this is a test-fixture migration error.
- Both test constructors now supply deterministic sequence/revision values. Assertions and production validation remain unchanged. Re-run exact-HEAD CI before accepting.


## 59. CI #486684 — DOM insertion and frame-pipe regression diagnosis — 2026-12-11

- Exact tested source is the latest branch snapshot ending at commit `84ae38067e4d7fd113ae6ebad15a58339386fdcd`. Lint and Debug APK passed; 144 JVM tests ran and three failed. KVM and Android 16 instrumentation were correctly gated off because the JVM suite failed.
- `HtmlParserTest.insertChildBeforeRecalculatesIndexAfterMovingSibling` fails because `HtmlNode.insertChildBefore` captures the reference index before detaching a same-parent child. The index is therefore stale after the list shrinks. The production method also omits the single-document-element invariant already enforced by `appendChild`.
- `HtmlParserTest.insertChildBeforePreservesSingleDocumentElementInvariant` confirms the second defect: inserting another `HtmlElement` into `HtmlDocument` through `insertChildBefore` bypasses the one-root rule.
- Corrective implementation: treat insertion before the same reference node as a no-op; validate reference membership and cycles; reject a second document element while allowing the existing document element to be moved; detach the child; then recalculate the reference index from the updated child list before insertion. Keep failure atomic so an invalid document insertion does not detach the child from its old parent.
- `RendererFrameTransportTest.transfersRgbaPixelsAndPreservesGenerationAndDimensions` fails with `EOFException` while reading the PFD. The current test waits for writer completion only after reading, so it does not expose whether the asynchronous writer failed or whether the callback's local PFD ownership is wrong. Next diagnostic: assert writer completion before reading this small 16-byte fixture (well below pipe capacity), preserving the exact pixel/header assertions. If writer completion succeeds but the read still reaches EOF, inspect/repair the local Stub descriptor handoff; do not weaken the pixel test.
- No KVM or instrumentation result can be inferred from this run because those gates were skipped. No tests are removed or weakened. Re-run full exact-HEAD CI after the evidence-based corrections.


## 60. B5 audit repair CI verification — 2026-12-11

- Exact branch HEAD tested: `b9ec97539ff3ad502e13ed24ab29a713ac97d85e`.
- CI Run #1757, ID `48673269187`, completed SUCCESS: lint and Debug APK build passed; unit tests passed on attempt 1 (144 tests); KVM acceleration verification passed; Android 16 connected instrumentation passed; Debug APK installed and launched successfully; the process remained alive with a stable PID during the 30-second smoke observation; diagnostics artifact `16467293786` uploaded.
- The two DOM insertion regressions are fixed in `HtmlNode.insertChildBefore`: same-parent moves recalculate the reference index after detachment, inserting the same node before itself is a no-op, and the one-document-element rule is enforced without detaching a rejected child from its old parent.
- The frame transport unit fixture now waits for its 16-byte writer task to complete before reading. This exposes writer failures directly and avoids relying on scheduling order in the Robolectric PFD pipe; the pixel/header assertions are unchanged. Production PFD transport code and ownership semantics were not weakened or altered in this correction.
- This CI verifies the current repair batch only. It does not complete the broader code audit or B5 acceptance: Browser Host pixel presentation, pixel golden baselines, adversarial cancellation/backpressure coverage and target-device performance/memory measurements remain open. Real-device owner testing remains separate from CI.
- No Release workflow, main branch, PR merge/state, Keystore, signing certificate, App ID, app version, updater behavior, dependency, ABI, or APK publication was changed.


## 61. Core message-bus bounded-memory audit — 2026-12-11

- Code review found the process-local Core message bus retains pending messages until all eligible receivers consume them, but the queue has no capacity limit. A receiver that never subscribes can therefore cause unbounded memory growth. Each long-lived subscription also retains every delivered message ID even after the corresponding pending message has been acknowledged.
- Corrective approach: cap pending messages at 512; return an explicit `QueueFull` publish result rather than silently dropping or falsely reporting a message as published; prune acknowledged IDs from each subscription's local delivered-ID set when the StateFlow emits the updated pending queue. Preserve per-receiver broadcast acknowledgements, ordering, declared message type validation and the existing payload privacy rules.
- Update the debug demo's exhaustive result handling and Thai/English labels, and add tests for the capacity boundary and queue-full result. This is a compatible additive result case; no existing result meaning or message payload schema changes.
- No change to Renderer IPC, process boundaries, module identity, persistence, or release behavior is part of this repair.


## 62. Core queue fix — lint correction from CI #1764 — 2026-12-11

- CI #1764 (run `48674611453`) failed at `lintDebug` before unit tests because the debug English locale is explicitly stored in `app/src/debug/res/values-en/strings.xml`; adding the new queue-full message only to the unqualified `values/strings.xml` did not satisfy the explicit `en` locale. This is a localization resource omission, not a Kotlin or queue implementation failure.
- Corrective action: add the same English message to `values-en/strings.xml`, retain the Thai translation in `values-th/strings.xml`, and keep the default fallback string. Do not suppress MissingTranslation or change lint policy.
- Re-run the full Android Build workflow on the corrected branch head; no tests are skipped.


## 63. Host frame presenter CI compile correction — 2026-12-11

- CI Run #1772, ID `48677319896`, exact tested commit `bd1d6d16917e41f92f9d06f720fbcba765a371e8`: Lint and Debug APK Build passed. Unit tests stopped at Kotlin test-source compilation and were retried twice by the configured workflow; all three attempts reported the same missing import, so KVM and Android 16 gates were correctly skipped.
- Exact compiler error: `RendererFrameTransportTest.kt:96:13 Unresolved reference: assertTrue`. The new frame-cancellation regression test uses `assertTrue` but the test file imports only `assertEquals` and `assertThrows`.
- Corrective action: add the missing JUnit static import only. No assertion, test, production code, or workflow gate is weakened or removed. Run the complete exact-HEAD CI after this correction.
- Host presentation work added in this batch: bounded asynchronous `RendererFramePresenter`, exact generation/viewport/dimension validation, monotonic frame sequence rejection, one-frame-at-a-time backpressure, descriptor cleanup, Compose `RendererFrameView`, unit coverage and a real isolated-process instrumentation case. The run did not reach tests, so none of these are yet verified by CI.
- A deterministic solid-background pixel golden assertion and a PFD frame-cancellation test were also added; they remain unverified until the next successful run.


## 64. Host frame presenter timeout diagnosis — CI #1774 — 2026-12-11

- CI Run #1774, ID `48678051177`, exact tested commit `c3b82703ed06402307428c06db95c1ddd778c4b0`: Lint and Debug APK Build passed; 150 unit tests ran, with one failure. KVM and Android 16 instrumentation were correctly gated off because the unit suite failed.
- Failure: `RendererFramePresenterTest.receivesAndPresentsOnlyValidatedHostOwnedPixels` timed out after five seconds waiting for a non-null `presenter.frame`. The other two Presenter tests passed. The exact XML shows the timeout at `RendererFramePresenterTest.kt:53`; it does not expose the presenter's internal `frameError` value.
- Current hypothesis is limited to the new Host callback path: either the callback is rejected before queueing or asynchronous PFD decoding fails before publishing. This is not yet proven. The direct transport round-trip test passes, so do not modify the underlying RGBA/PFD format based on this symptom alone.
- Diagnostic correction before the next attempt: make the Presenter test report the frameError value, assert the local callback binding contract, and distinguish callback rejection from decode failure. Then correct the Presenter implementation only after the evidence identifies the failing stage. Preserve pixel assertions and timeout bounds; do not skip the test.
- Attempt count for this new Presenter failure: attempt 1. No retries of the same source snapshot are useful. The next CI must test the corrected exact branch HEAD.


## 65. Presenter diagnostic result — Robolectric Binder locality assumption — 2026-12-11

- CI Run #1776, ID `48679149371`, tested the diagnostic commit `13b2741426896354e095baeaa8b66e23b7d70a5e`. Lint and Debug APK Build passed; 150 unit tests ran and the Presenter test failed at its new `queryLocalInterface` assertion.
- Evidence: in this Robolectric runtime, `presenter.callback.asBinder().queryLocalInterface("com.rain.browser.browser.engine.ipc.IRendererFrameCallback")` returns null. Therefore the test cannot assume that the callback is exposed as a local Binder interface. This is a test-environment assumption failure, not yet evidence of a production Binder or PFD defect.
- Next diagnostic correction: remove the local-interface assertion and isolate the Presenter callback from `RendererFrameTransport.dispatchFrame`'s local/remote handoff heuristic. Create a PFD pipe, start a writer thread first, and invoke the Presenter Stub callback directly with the read descriptor. Keep the production asynchronous receiver executor and exact RGBA pixel assertions. This distinguishes Binder locality from background PFD read behavior.
- This is still attempt 2 for the original Presenter receive/publish issue. No test is skipped or weakened; the end-to-end real isolated-process instrumentation test remains required.


## 66. B5 acceptance closeout — 2026-12-11

- Phase: B5 — Layout, text shaping, display list and first Renderer.
- Status: **DONE for the approved first static-renderer scope**. This does not claim a complete web browser, Firefox parity, or arbitrary public-web compatibility.
- Exact tested branch HEAD: 3856245f434e4e08d34bbd5bf5d9f5e4cbf02517.
- CI Run #1791, ID 48702682748, completed SUCCESS:
  - Lint and Debug APK build passed.
  - 151/151 JVM unit tests passed on attempt 1.
  - KVM acceleration verification passed.
  - 32/32 Android 16 instrumentation tests passed.
  - Debug APK install/launch smoke passed; process remained alive with a stable PID for 30 seconds.
  - Diagnostics artifact: 16480714740.
- B5 acceptance coverage includes layout geometry and viewport/frame budgets; Thai grapheme fallback tests; deterministic pixel assertions; RGBA_8888 frame transport and strict PFD bounds; Parcelable frame metadata; isolated Renderer static-document rendering; Host Presenter pixel decode and Compose RendererFrameView presentation; exact document-generation/viewport-revision/frame-sequence checks; monotonic viewport revisions returned by RendererProcessManager; bounded 5-second Host frame-read deadline; stale-frame rejection; descriptor cleanup; PFD cancellation; one-frame-at-a-time backpressure; and Android 16 end-to-end Presenter/Renderer tests.
- The final Android 16 backpressure/deadline test holds one PFD read open, verifies a second frame descriptor is rejected and closed, then verifies the active read reaches FrameReadTimeout. The viewport revision instrumentation verifies successive accepted viewport updates return revisions 1 then 2.
- Scope limitations remain explicit: the Renderer accepts bounded local static HTML/CSS only. It does not yet implement JavaScript, networking, external resources/images, form actions, complete CSS formatting contexts, Thai dictionary line breaking/full shaping, bidi/vertical writing, replaced elements or accessibility geometry. The Compose frame surface is reusable and tested; the full Browser chrome/navigation and Browser feature-module wiring are not part of B5.
- Physical-device performance/memory measurements are tracked separately for the owner's post-update device QA and do not block GitHub/CI task completion. No claim is made that target-phone performance has been measured.
- B6 remains BLOCKED by the still-open B1/B2 source-reuse, license/dependency and architecture gates in §§0 and 11. B5 completion alone does not authorize SpiderMonkey/native/JIT/WASM implementation.
- No PR was merged or opened; no main branch, Release workflow, Keystore, signing certificate, Application ID, version, updater, dependency, ABI or APK publication was changed.


## 67. B0–B5 owner-direction impact audit — 2026-12-11

This audit reconciles work before and after the owner's 2026-12-10 decision to evaluate selected official Mozilla source components for possible reuse. The later clarification is that RAIN must own its Browser Engine implementation and Firefox is primarily a study/reference source; there is no blanket source-copy or production-import approval. It does not erase previous test evidence or authorize a dependency/toolchain/release change.

### 67.1 B0 — project gate and branch lineage

- Browser branch: feature/browser-layout-renderer; the latest branch HEAD is recorded in the current audit commit.
- Its merge base with integration/core-s1-s9 is exactly 1c8115651981df68c10b7d2bb68b36bea884c8cd; at the earlier 04:05 UTC snapshot the branch was 292 commits ahead and zero behind, with 44 changed paths. The latest comparison is recorded in §69.
- PR #106 remains OPEN/DRAFT/UNMERGED; it has head integration/core-s1-s9 and base main. PR #105 remains OPEN/DRAFT/UNMERGED; its head is feature/core-build and base is main. Neither PR was modified or merged.
- Therefore B0's Browser branch-base selection is verified, but the Core integration branch itself is still a draft PR and must not be described as merged into main.

### 67.2 Owner instruction that changes the interpretation of B1–B5

At that checkpoint, the owner authorized evaluating selective source reuse from the official Mozilla Firefox source repository. The later clarification establishes RAIN-owned implementation as the primary requirement: Firefox ZIP/source is used to study behavior, architecture and subsystem design, not as a codebase to copy wholesale. No source import is currently approved. Any individual official-source component proposed for reuse requires its own technical, provenance, license, dependency and security review plus explicit approval. Decompiled APK code, Firefox product assets, GeckoView, complete Gecko/libxul and complete Fenix remain prohibited. The official source audit pin remains `931381b1133c7a436c9a9c63fb8d6fd100f65b51`.

### 67.3 Phase-by-phase impact

| Phase | What is actually proven | Required correction / disposition |
|---|---|---|
| B0 | Browser branch descends directly from the selected Core integration base; PR #106 is still draft and unmerged. | Keep B0 DONE for branch/gate setup only. Do not imply Core is merged into main. |
| B1 | Supplied APK archive/container audit and 14-area Firefox capability/research baseline exist. Initial official-source inspection covers SpiderMonkey, WebRender/SWGL and selected HTML parser/build files. | B1 remains DOING. Full source-family, generator, per-file license and transitive dependency closure is incomplete; §31 is a research baseline, not final B1 completion. |
| B2 | Architecture revision 1.0 established the RAIN-owned Host/isolated Renderer, IPC and PFD security baseline. | B2 remains DOING. Its original Kotlin-only/independent-reimplementation assumptions conflict with the later source-reuse decision. Reconcile every affected section and obtain owner acceptance of the revised architecture before native integration. |
| B3 | Isolated Renderer bootstrap, IPC v1 skeleton and custom E0 parser/DOM proof-of-concept passed the recorded CI gate. | Keep DONE as a bootstrap prototype only. It is not the final Firefox-aligned HTML parser. Compare the official generated parser, generator, tree builder and dependency closure before deciding replacement/adaptation. |
| B4 | Custom scoped CSS tokenizer/parser/cascade/invalidation profile passed its recorded acceptance gate. | Keep DONE as an initial RAIN CSS prototype only. It is not Stylo and does not establish Firefox CSS parity. Complete Stylo/Servo source-family audit before deciding replacement/augmentation. |
| B5 | Custom bounded block/inline static renderer, software raster, PFD transport and Host Compose presentation passed Run #1791. | Keep DONE as the first static-renderer prototype only. It is not Gecko layout or WebRender/SWGL. Complete Gecko layout/text and WebRender/SWGL source audits, then document which prototype parts remain, are adapted or are replaced. |

### 67.4 Code and evidence preservation

- Do not delete or silently rewrite the accepted B3–B5 prototype code or its historical CI records.
- Do not claim those prototypes satisfy the final Firefox-aligned Engine target. Their current scope and limitations remain explicit.
- No Mozilla source has been imported into the current Browser branch as of this audit.
- No new Gradle/NDK/Rust/Cargo/JNI dependency or configuration, ABI expansion, IPC/PFD contract change, workflow/script change, Core change, PR merge, release, APK publication, updater/signing/Keystore change is authorized by this audit.
- Existing PFD raw-pixel transport, isolated Renderer security boundary, host-brokered privileged access, arm64-v8a constraint and no-telemetry rules remain active unless a separate architecture decision is accepted.

### 67.5 Required order before B6

1. Complete B1 source-family inventory and file-level license/dependency/generator audit for SpiderMonkey, WebRender/SWGL, HTML parser, Stylo/Servo, Gecko layout/text/line breaking and any additional selected subsystem.
2. Reconcile the entire architecture document with the selective-source decision; distinguish Host Kotlin code from native Engine candidates and preserve current security/IPC constraints.
3. Produce an explicit B3/B4/B5 prototype disposition matrix: retain, adapt, replace or defer, with evidence and tests for each decision.
4. Complete and review B2's native toolchain, source pins, JNI/FFI, process/thread/event-loop lifecycle, SWGL readback-to-PFD proof, resource budgets, license notices and compatibility plan.
5. Obtain owner acceptance of revised B1/B2 gates before starting B6 production JavaScript/runtime integration.

B6 remains BLOCKED. Physical-device QA remains separate and is scheduled after the app update; it does not replace source review or CI evidence.

## 68. B0–B5 source-level impact audit — evidence pass 2 (initial snapshot, 2026-12-11)

### 68.1 Branch and code-change boundary

- Initial evidence-pass snapshot HEAD: `151f9d8e7ab0f1dc51a835e82cb02e07144e673d`; the later full branch snapshot is recorded in §69.
- Compared against B5's exact accepted code HEAD `3856245f434e4e08d34bbd5bf5d9f5e4cbf02517`: exactly 8 commits ahead, 0 behind. The comparison reports changes only in the three project documents: `BROWSER_PLAN.md`, `ARCHITECTURE.md`, and `ENGINE_RESEARCH.md`. No application source, test, AIDL, Gradle, ABI, or workflow file changed after B5 acceptance.
- Browser branch merge-base remains `integration/core-s1-s9` at `1c8115651981df68c10b7d2bb68b36bea884c8cd`; it is 278 commits ahead and 0 behind that base at audit time.
- PR #106 remains Draft/Open/Unmerged (integration branch to main); PR #105 remains Draft/Open/Unmerged (Core feature branch to main). The Core integration branch is not merged into `main`.

### 68.2 Code impact findings

| Existing phase | Source-level observation | Disposition |
|---|---|---|
| B0 | Branch lineage and protected PR/release state are consistent with the approved integration path. | No code change required. Keep the unmerged Core integration boundary explicit. |
| B3 HTML | `HtmlParser`/`HtmlTokenizer` are bounded RAIN Kotlin implementations with a simplified insertion-mode/tree-construction profile. They are not the full WHATWG tokenizer/tree builder and are not Mozilla's generated parser. | Preserve as bootstrap/test prototype. No claim of standards parity. Evaluate the Java source snapshot under `parser/html/javasrc` as a possible parser source, but do not import until its full Java support-class and generation closure is established. |
| B4 CSS | `CssEngine` is a custom supported-property/selector/cascade profile. Pseudo-classes/elements, namespaces, conditional rules, custom properties/layers and full CSS value resolution remain outside its profile. | Preserve as prototype. Do not call it Stylo or Firefox CSS. Gecko Stylo is not a drop-in replacement; see ENGINE_RESEARCH.md §37. |
| B5 Layout | `LayoutEngine` currently implements only bounded block/inline flow, uses Android `Paint` measurement/drawing and grapheme fallback for Thai. It does not implement full CSS formatting contexts, font shaping, bidi, dictionary line breaking or a standards-complete display list. | Preserve as a verified first-renderer prototype. These are explicit compatibility limits, not CI regressions. Do not expand into flex/grid/positioning as part of this audit. |
| B5 Raster/transport | `SoftwareRasterizer` generates bounded software RGBA pixels; PFD transport validates frame dimensions, byte budget, generation, viewport revision, sequence, truncation and trailing bytes. | Preserve this Host/Renderer transport contract. No direct Surface/GPU handle path is introduced. |
| B5 Host presenter | Host presenter owns descriptor read/cleanup, timeout and bounded backpressure; Compose view presents the latest bitmap. | Preserve as tested Host integration prototype. Full Browser navigation/resource loading is not part of this phase. |

### 68.3 No unapproved source or runtime changes

No Mozilla source has been copied into the RAIN branch. No new Gradle/NDK/Rust/Cargo/JNI/FFI dependency or build configuration has been added. No code change is made by this audit because the source review has identified compatibility boundaries and integration gates, not a proven regression that can safely be patched without changing the approved subsystem contract. Historical passing CI evidence remains attached to the exact tested commits, not retroactively attributed to the current documentation HEAD.

B1/B2 remain DOING. B6 remains BLOCKED until the source/dependency/build gates and revised architecture are completed and accepted.



## 69. Full branch scope and out-of-phase change audit — 2026-12-11

**Historical snapshot clarification (2026-12-12):** the 45-path comparison in this section is the earlier `feature/browser-layout-renderer` snapshot at HEAD `add8520efa40d80819f269dcbe4c36e3eb0c23ef`. It is not the current full-branch inventory for `feature/browser-native-feasibility`. The current native-branch comparison is recorded in §112.

The latest branch comparison against `integration/core-s1-s9` reports 302 commits ahead, 0 behind, merge base `1c8115651981df68c10b7d2bb68b36bea884c8cd`, and 45 changed paths (HEAD `add8520efa40d80819f269dcbe4c36e3eb0c23ef`, 2026-12-11). The 45-path comparison is not a claim that every changed path belongs to B0–B5. Compared with the prior audit snapshot `c866b354dfff19b74b24e482e373d82c41519d0b`, the subsequent commits added only research-document updates; no application, test, AIDL, Gradle or workflow path changed in that interval.

### In-scope Browser implementation

- The AIDL build feature in `app/build.gradle.kts`, the isolated Renderer declaration in `AndroidManifest.xml`, AIDL contracts, Engine prototypes and their scoped tests are the implementation set for B3–B5.
- The current Renderer binding uses `bindIsolatedService` with a unique instance name, negotiates one session per isolated service, and validates `Process.isIsolated()`. This supports the documented one-renderer-instance-per-tab model.
- Current B3/B4/B5 code remains prototype-level and must not be described as Firefox parity. The source-reuse disposition is recorded in `browser/SOURCE_REUSE_MANIFEST.md`.

### Changes detected outside the Browser phase boundary

These paths differ from the selected Core integration base. They are not accepted as B0–B5 deliverables and must not be merged as Browser work without explicit owner disposition:

1. `.github/workflows/android-build.yml` — the push branch allow-list was expanded to include Browser branches. This is the Android Build workflow, not the Release workflow, but it is still a workflow modification.
2. `app/src/main/java/com/rain/browser/core/message/ModuleMessageBus.kt` and `app/src/test/java/com/rain/browser/core/message/ModuleMessageBusTest.kt` — Core message bus behavior and its tests were changed to add a 512-item pending queue limit, a `QueueFull` result and delivered-ID pruning.
3. `app/src/debug/java/com/rain/browser/modules/demo/DemoModules.kt` and three debug string resources — debug demo modules were updated to display the Core queue-full result.
4. `docs/CORE_PLAN.md` — Core architecture documentation was modified.
5. `app/src/androidTest/java/com/rain/browser/browser/Html5VideoDetectionProbeTest.kt` — an existing Android instrumentation test outside B3–B5 was modified (14 additions, 1 deletion).

The owner previously required Browser work to stop and report when Core code/contracts, workflow/scripts, CORE_PLAN.md or existing tests outside the approved phase scope would need changes. Therefore this audit **does not alter or revert these paths**. They are explicitly excluded from Browser acceptance pending the owner's instruction. Do not treat the presence of a successful CI run as approval of these scope changes.

### Other boundaries checked

- `app/build.gradle.kts` adds the AIDL build feature needed by the approved B3 IPC work; no new production dependency was added by this change.
- The current ABI remains arm64-v8a.
- PR #105 and PR #106 remain Draft/Open/Unmerged; no merge, tag, Release, Official APK, updater, Keystore or signing change is part of this audit.
- Physical-device QA remains scheduled after the app update and is separate from GitHub/CI acceptance.

**Required owner disposition:** decide whether the five out-of-phase change groups above should be restored to the Core integration base or retained under a separately approved scope. Until then, B0–B5 Browser acceptance excludes them.


## 70. B1 source/build closure progress — 2026-12-11

### Work completed in this pass

- Extended `ENGINE_RESEARCH.md` with §45: SpiderMonkey generated build graph and feature boundaries; WebRender/SWGL Android-target FreeType and shader build requirements; complete upstream HTML parser repository inventory and source-family split.
- Extended `SOURCE_REUSE_MANIFEST.md` §10 with the same evidence and explicit unresolved gates.
- Rechecked the current architecture proposal in `ARCHITECTURE.md` §56 against the new source findings. The Host/isolated Renderer model, one JSContext owner thread, RAIN-owned event loop/DOM, WebRender render-thread ownership and existing bounded PFD boundary remain internally consistent. The proposal remains unaccepted for native implementation until the hard gates below are proven.
- HTML parser upstream inventory is now pinned and counted: 244 tree entries, 193 blobs, 151 Java files, with test submodule `e4463205ac3c4500e1379103daadfdcfe5e33af5`. The files divide into runtime candidates, optional adapters, translator/generator, test code and separate SAX tree implementation; they are not one runtime dependency closure.
- SpiderMonkey build graph review identified generated frontend/GC/JIT/Wasm/preferences/Intl inputs and the distinction between the JS library and standalone shell. WebRender review identified the Android FreeType target dependency, shader generation/compiler chain and single-threaded SWGL constraint.

### Current phase status

| Phase | Status | Evidence / remaining gate |
|---|---|---|
| B0 | DONE | Branch lineage and scope boundary recorded; PR #105/#106 remain draft and unmerged. |
| B1 | DOING | Source/build families reviewed further. Still needs configured target dependency closure, exhaustive license notices, telemetry-free link proof, reproducible Android ARM64 build and parser differential/compile evidence. |
| B2 | DOING | Revised proposal exists in `ARCHITECTURE.md` §56. Exact toolchain, JNI/FFI contract, budgets and SINGTO PFD proof remain open. |
| B3 | DONE — prototype | Preserve E0 parser/DOM bootstrap; final parser disposition awaits source feasibility tests. |
| B4 | DONE — prototype | Preserve scoped CSS prototype; Stylo remains deferred pending full closure. |
| B5 | DONE — first static renderer | Preserve tested renderer/PFD baseline; not Firefox parity or complete web compatibility. |
| B6 | BLOCKED | Do not start production INSEE integration before B1/B2 gates are complete and accepted. |

### Exact remaining hard gates

1. **INSEE:** configure and build the pinned SpiderMonkey target for Android aarch64; produce feature-filtered native/Cargo closure, full third-party notices, generated-input manifest, telemetry-free symbol/config proof, JSAPI embedding harness, Test262/JIT and Android execution evidence.
2. **SINGTO:** resolve exact Android Cargo feature graph including FreeType, shader generator and native compiler; scan resolved/vendor licenses; build and run SWGL on Android aarch64; render a real display list; prove RGBA readback and existing PFD transfer with pixel, stride, orientation, alpha, synchronization and memory-bound tests.
3. **HTML parser:** define exact runtime Java subset; complete per-file notice scan; build on Android; implement the RAIN DOM/tree adapter and stream/encoding/script-pause lifecycle; run pinned html5lib tokenizer/tree-construction differential tests.
4. **Cross-subsystem:** finish the selected-source disposition matrix for B3/B4/B5 and keep Stylo/Gecko Layout/Necko as deferred/reference-only unless their full dependency/security closure justifies a specific component.
5. **B2:** turn the §56 proposal into a reproducible implementation specification with pinned toolchains, thread/process ownership, error/shutdown behavior, resource budgets and explicit test acceptance criteria.

### Branch snapshot and boundaries

- Branch: `feature/browser-layout-renderer`
- HEAD after this research batch: `392933c3d9b05ef2a37a1d59573f24839148fd17`
- Compared with `integration/core-s1-s9`: 307 ahead, 0 behind; merge base `1c8115651981df68c10b7d2bb68b36bea884c8cd`; 45 changed paths.
- PR #105 and PR #106 remain OPEN/DRAFT/UNMERGED.
- No application source, tests, AIDL, Gradle, NDK/Rust/Cargo/JNI configuration, ABI, workflow, Core contract, Keystore, signing or Release workflow was changed in this research batch.
- The five out-of-phase change groups listed in §69 remain untouched and excluded from Browser acceptance pending owner disposition.

**Conclusion:** B1/B2 are not closed. Source understanding is materially more complete, but build and runtime evidence cannot be replaced by documentation. B6 remains BLOCKED until the remaining hard gates are proven; do not mark a phase DONE based only on source inspection.


## 71. B3–B5 prototype disposition and parser license evidence — 2026-12-11

- Added `SOURCE_REUSE_MANIFEST.md` §11 with a code-path-level disposition matrix:
  - B3 RAIN DOM: RETAIN as RAIN-owned bootstrap; Gecko DOM/WebIDL is not an isolated reuse candidate.
  - B3 parser: RETAIN temporarily; direct Java parser is the first source feasibility candidate, subject to compile, adapter and differential gates.
  - B4 CSS: RETAIN as a scoped prototype; Stylo remains deferred pending full Rust/build/DOM/threading closure.
  - B5 layout: RETAIN as first static-layout baseline; Gecko frame/reflow files are not portable cherry-picks.
  - B5 raster: RETAIN until Android SWGL readback proof; WebRender/SWGL may replace the backend only, not layout.
  - B5 PFD transport and Host/isolated process lifecycle: RETAIN unchanged.
- Added `SOURCE_REUSE_MANIFEST.md` §12 and `ENGINE_RESEARCH.md` §46: individually inspected the leading license headers of 56 Java files in the pinned HTML parser core/support families. Result: 52 MIT-style, 2 WHATWG/spec-derived notice files and 2 BSD-style rewindable-stream files. This is not a complete inventory of all 151 Java files or the test/generator tree.
- No source file was imported and no existing RAIN prototype was changed.

**Gate effect:** the prototype disposition decision is now documented. The HTML parser license evidence is improved but remains incomplete outside the 56-file candidate set. B1 and B2 remain DOING; B6 remains BLOCKED pending Android build/runtime evidence and full dependency/license closure.


## 72. Firefox adjacent platform subsystem survey — 2026-12-11

- Added `ENGINE_RESEARCH.md` §47 and `SOURCE_REUSE_MANIFEST.md` §13 covering build ownership of media/WebRTC, image decode, accessibility, font/text/2D graphics, Canvas/WebGL, WebGPU, workers/service workers, storage/IndexedDB/Cache API and DOM security.
- The inspected build manifests show these subsystems are integrated with Gecko's `xul` target and generated DOM/XPIDL/IPDL/platform services. They are not independent drop-in libraries.
- RAIN disposition: keep Player/Downloader as separate modules; preserve Host storage/network/security authority; treat accessibility, workers, Canvas/WebGL, WebGPU and image formats as future browser capabilities requiring their own standards/security work. Do not cherry-pick Gecko subsystem files based only on a source directory or license header.
- This pass broadens the Firefox system survey but is not a complete per-file audit of these large subsystems. It does not close the selected candidates' build/license/runtime gates.

B1/B2 remain DOING; B6 remains BLOCKED. No application or build configuration changed.


## 73. Current branch and CI verification — 2026-12-11

This is a factual status refresh after the source-research entries in §§70–72. It does not close any research or implementation gate.

### Verified repository state

- Active branch: `feature/browser-layout-renderer`.
- Verified HEAD: `b98a4efa79db48788478818082d5626227577abe`.
- Compared with `integration/core-s1-s9`: 315 commits ahead, 0 behind; merge base `1c8115651981df68c10b7d2bb68b36bea884c8cd`; 45 changed paths.
- Latest workflow run for this exact HEAD: Android Build run #1830, ID `48763576942`, conclusion **SUCCESS**. Its single job passed lint, Debug APK assembly, JVM unit tests, KVM verification, Android 16 instrumentation, and install/launch smoke tests.
- This workflow is the existing Android app build/test workflow. It does **not** establish an Android ARM64 SpiderMonkey build, a WebRender/SWGL native build or PFD readback proof, HTML parser source-subset compilation, or html5lib differential-test results.
- PR #105 and #106 remain open Draft PRs and unmerged. No PR state was changed.

### Gate status remains unchanged

| Phase | Status | Reason |
|---|---|---|
| B1 | DOING | Official source review is broader, but selected candidates still lack reproducible Android ARM64 build/runtime evidence and complete source/dependency/license closure. |
| B2 | DOING | The architecture proposal exists, but native toolchain/FFI lifecycle, resource budgets and SINGTO-to-PFD proof are not yet accepted and demonstrated. |
| B3 | DONE — prototype | Existing isolated-service/parser bootstrap retained. |
| B4 | DONE — prototype | Existing scoped CSS prototype retained. |
| B5 | DONE — first static renderer | Existing static-renderer/PFD baseline retained. |
| B6 | BLOCKED | Production INSEE integration remains behind the B1/B2 gates. |

### Scope and safety

- This refresh changed documentation only.
- It did not modify application source, tests, AIDL, Gradle, NDK/Rust/Cargo/JNI configuration, ABI, workflows, Core contracts, signing, Keystore, updater or Release Workflow.
- The five out-of-phase change groups recorded in §69 remain excluded from Browser acceptance pending owner disposition.
- No source was imported; no prototype was removed or replaced.

**Conclusion:** The current branch has a passing app CI run, but that result is not evidence that the native Engine candidates are buildable or that B1/B2 are complete. B6 must remain BLOCKED until those specific gates have real build, runtime and acceptance evidence.

## 74. Owner authorization and execution tracker — 2026-12-11

The owner explicitly approved proceeding with changes to the Android Build workflow and the Native Build/Test configuration required to establish INSEE and SINGTO feasibility on Android ARM64. This authorization is limited to the active Browser branch and the scope below. **No implementation changes have been made under this authorization yet; this section updates the work tracker before implementation.**

### Authorized work packages

| ID | Work item | Status | Required evidence / acceptance |
|---|---|---|---|
| N1 | Inspect current Android Build workflow and define a non-release native CI path | DONE — design | Existing Android Build remains the app regression workflow. Native feasibility will run in a separate, read-only-permission workflow so it cannot change the existing app build/release behavior. See §75. |
| N2 | Pin and document Android ARM64 native toolchain inputs | DONE — pins verified against upstream | Exact Mozilla-pinned NDK/SDK/JDK and RAIN Rust/Cargo pin, target, compiler/linker and cache policy are recorded in §76. Native build success remains N3–N6 evidence, not an N2 claim. |
| N3 | INSEE SpiderMonkey source/build closure | DOING — SpiderMonkey ARM64 build passed; JSAPI embedder compile is under correction/verification | Build pinned SpiderMonkey for Android ARM64, derive exact source/dependency/license closure, and create a RAIN-owned minimal JSAPI embedder smoke harness. No production integration. |
| N4 | INSEE Android runtime and safety harness | TODO | Run JSAPI harness on Android ARM64; prove JSContext single-thread ownership, task/microtask checkpoints, exception/shutdown behavior, memory/GC bounds and selected Test262/JIT coverage. No production DOM/Web APIs integration yet. |
| N5 | SINGTO WebRender/SWGL source/build closure | DONE — standalone Android ARM64 build and active graph/license metadata audit passed | Run #4 `48867354212` built WebRender 0.62.0, SWGL Rust and SWGL C++ archive for `aarch64-linux-android` with `sw_compositor,static_freetype`; active Cargo graph contains SWGL, no Gecko features, no Glean packages and no undeclared package licenses. Artifact and exact pins are recorded in §98. |
| N6 | SINGTO Android render/readback feasibility | TODO | Build and run on Android ARM64; render a real display list; prove RGBA channel/alpha, stride, orientation, synchronization, viewport bounds and memory limits. Transfer through the existing PFD contract without changing AIDL/IPC/PFD protocol. |
| N7 | HTML parser direct-source feasibility | DOING — 52-file reviewed source set and corrected notices; differential/Android validation running | Android compile, RAIN DOM adapter and pinned html5lib differential results remain open. See SOURCE_REUSE_MANIFEST.md §14. |
| N8 | B3–B5 prototype disposition and preservation map | DONE — documentation gate | Exact KEEP / ADJUST / REPLACE decisions, source paths, CI evidence and preservation rules are recorded in §96. No prototype, AIDL contract or test is deleted. Revised B2 implementation-spec details remain part of the N9 evidence review. |
| N9 | B1/B2 evidence review and gate recommendation | BLOCKED | Review all N3–N8 evidence, prototype disposition and complete license/dependency manifests. Only after every acceptance criterion passes may B1/B2 be submitted for owner acceptance and B6 be considered unblocked. |

### Explicit exclusions

- No PR merge, branch reset/force update, main update, tag, Release, Official APK or Candidate APK.
- No changes to Keystore, signing certificate, Application ID, versioning, updater or Release Workflow.
- No Core contracts/message bus or feature-to-feature dependency changes.
- No AIDL, Binder protocol, PFD framing/descriptor contract or Host/Renderer security-boundary changes.
- No source import until exact file subset, notices, generated inputs, dependency closure and technical compatibility are recorded.
- No production B6 SpiderMonkey/DOM/Web API integration before B1/B2 acceptance.
- Preserve B3/B4/B5 prototypes and all existing acceptance tests as regression baselines.

### Current execution snapshot

- Branch: feature/browser-layout-renderer
- Tracker update parent HEAD: a96f7cfba35c7467ed09823a7218f4a40e18d2f3
- CI Run #1831 (48767244492) was running on that parent HEAD at the time this tracker was prepared; its result must be checked before claiming a pass.
- Previous CI Run #1830 (48763576942) passed on the previous source HEAD b98a4efa79db48788478818082d5626227577abe; it does not prove any N1–N8 native acceptance criterion.
- Current gate: B1 DOING, B2 DOING, B6 BLOCKED. Approval authorizes the listed feasibility work; it does not itself satisfy any gate.

**Next action:** finish the active N3, N5 and N7 runs; then execute N4 runtime and N6 render/readback validation. Keep this table current with exact commits, CI runs, artifacts, test counts and failures; do not mark any item DONE without its acceptance evidence.


## 75. Native feasibility CI design and toolchain reconnaissance — 2026-12-11

### 75.1 N1 — existing Android Build inspection (DONE)

Inspected `.github/workflows/android-build.yml` at the Browser branch baseline `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc`.

Verified existing workflow behavior:
- Triggered on the existing allowlisted app branches, pull requests targeting its configured branches, and manual dispatch.
- Uses Ubuntu 24.04 and Temurin JDK 17.
- Installs Android platform 36 / Build Tools 36.0.0 and an Android 16 x86_64 emulator image.
- Runs Gradle wrapper validation, lint + Debug APK assembly, JVM unit tests, KVM verification, Android 16 instrumentation and install/launch smoke tests.
- Uploads app build/test/emulator diagnostics only.
- It contains no NDK installation, Rust/Cargo toolchain, Mozilla source checkout, SpiderMonkey build, WebRender/SWGL build, parser-source compile or native runtime test.

**N1 decision:** preserve this workflow's existing app regression contract. Do not overload it with Mozilla's long native builds. Add a separate `native-engine-feasibility.yml` workflow after N2 pins and the N3/N5/N7 build recipes are verified. That workflow must:
1. Run only on the Browser native-feasibility branch, matching pull requests, and manual dispatch.
2. Use `contents: read` and no signing, package publishing, release, tag, deployment or write permissions.
3. Separate INSEE, SINGTO and HTML parser feasibility jobs so failures are attributable.
4. Pin every source revision, toolchain, build input and generated source; emit source/license/dependency manifests and build logs as artifacts.
5. Keep all outputs as unsigned native feasibility artifacts; do not package or publish an APK.
6. Preserve the existing Android Build workflow unchanged and require its app regression checks separately when application code is touched.

N1 is complete as a workflow inspection/design task. It does not claim any native build has passed.

### 75.2 N2 — preliminary official toolchain evidence (DOING)

- Android NDK official release information identifies NDK r30 / `30.0.16248370` as the 2026 LTS release. Its Linux x86_64 archive SHA-1 is `5107f898313790e449e87eee2183d9a20602dee9`; upstream reports LLVM clang revision `r574158c`. NDK r31 was Beta 1 on the audit date and is not selected as a stable build pin.
- Rust official release announcements identify Rust `1.100.1` as the latest stable point release found on 2026-12-11.
- Rust's official target availability history lists `aarch64-linux-android` as Tier 2.5, with `rust-std` available on 2026-12-10. This is an availability fact, not a guarantee that every Mozilla crate/build script supports this target.
- The pinned Mozilla SpiderMonkey Android instructions require `mach bootstrap`, select the GeckoView/Firefox for Android toolchain setup, and set `--target=aarch64-linux-android`. Therefore the RAIN workflow must inspect the exact NDK/toolchain version expected by the pinned Mozilla source before overriding Mozilla's bootstrap-managed toolchain.
- The current app workflow's Android platform/build-tools versions (API 36 / 36.0.0) are separate from the native Engine toolchain and must not be conflated.

Official references reviewed:
- Android NDK releases: https://github.com/android/ndk/releases
- Android NDK revision history: https://developer.android.com/ndk/downloads/revision_history
- Rust release announcements: https://blog.rust-lang.org/releases/
- Rust Android target availability: https://rust-lang.github.io/rustup-components-history/aarch64-linux-android.html
- Mozilla SpiderMonkey Android build instructions: https://github.com/mozilla-firefox/firefox/blob/931381b1133c7a436c9a9c63fb8d6fd100f65b51/js/src/doc/build.md

**N2 remains DOING:** final NDK/Rust/Clang/CMake/Ninja/Python/SDK pins, Mozilla bootstrap compatibility, Cargo feature graph and reproducibility/cache policy are not yet proven. Do not create a native workflow with guessed pins.

### 75.3 Current verified gate

- Work branch created from Browser baseline: `feature/browser-native-feasibility`.
- Parent baseline: `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc`.
- Baseline Android Build run #1832 (`48768964740`) completed SUCCESS on that exact baseline commit. It is app-level CI only.
- N1: DONE — workflow design.
- N2: DOING — toolchain reconnaissance.
- N3–N8: TODO.
- N9: BLOCKED until N3–N8 evidence is complete.
- B1/B2: DOING. B6: BLOCKED.

**Next action:** inspect the exact Android toolchain/bootstrap configuration and native build requirements at the pinned Mozilla commit, then finalize N2 before authoring the native workflow or attempting a build.


## 76. N2 — upstream-pinned Android toolchain and reproducibility policy — 2026-12-11

### 76.1 Exact upstream requirements verified at Mozilla commit

Mozilla source was inspected at the pinned audit commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. The Android bootstrap values are not guesses; they are defined in the pinned source:

| Component | Exact value | Source evidence |
|---|---|---|
| Android NDK | r30 / `30.0.16248370` | `python/mozboot/mozboot/android.py` and `build/moz.configure/android-ndk.configure` |
| NDK Linux x86_64 archive SHA-1 | `5107f898313790e449e87eee2183d9a20602dee9` | Official Android NDK release record |
| NDK Clang/LLVM revision | `clang-r574158c` | Official NDK r30 release notes |
| C/C++ linker | NDK r30 LLVM toolchain linker (LLD) | Android NDK toolchain; compiler must pass Mozilla's Clang >= 19.0 configure check |
| Android command-line tools | Version `24.0`, build `17093898` | `android.py` |
| Android SDK packages | `platform-tools`, `emulator`, `build-tools;37.0.0`, `platforms;android-37.2` | `android-packages.txt` |
| Android native minimum API | API 26 | `build/moz.configure/android-ndk.configure` |
| Native target | `aarch64-linux-android` / Android ABI `arm64-v8a` | SpiderMonkey Android build guide and Mozilla target configuration |
| Java | Eclipse Temurin `25.0.5.1+2` | `android.py` |
| Bundletool | `1.18.3` | `android.py` |
| Mozilla minimum Rust | `1.95.0` | root `Cargo.toml` and `python/mozboot/mozboot/util.py` |
| RAIN pinned Rust/Cargo | `1.100.1` stable | Official Rust release; selected as a deterministic version above Mozilla's minimum |
| Rust target component | `aarch64-linux-android` `rust-std` | Official rustup target availability, present on 2026-12-10 |
| WebRender workspace lock | `gfx/wr/Cargo.lock`, lock format v4 | Pinned Mozilla source |

The pinned Android bootstrap also specifies Android emulator package `system-images;android-34;google_apis;arm64-v8a` in its ARM64 AVD manifest. The standard Linux bootstrap selects the x86_64 AVD; native ARM64 runtime jobs must explicitly install/use the ARM64 image rather than silently testing the x86_64 emulator.

### 76.2 Build configuration decisions

- Use the pinned Mozilla revision above; do not build from `main` or a moving branch.
- Bootstrap the full Android native toolchain from that source revision, then use a SpiderMonkey-only `mozconfig` with `--enable-project=js`, `--target=aarch64-linux-android`, and Android API 26. Do not build or embed GeckoView, Fenix or `libxul`.
- Pin Rust and Cargo to `1.100.1`; install `rust-std` for `aarch64-linux-android`. Mozilla's source minimum is `1.95.0`; the newer pin is a RAIN reproducibility choice and must be validated by N3.
- Use the NDK-bundled Clang/LLD only. Do not mix host Clang, system linker or another NDK into the Android target build.
- Use the pinned WebRender `gfx/wr/Cargo.lock` with `--locked`. The eventual SINGTO feature invocation must explicitly enable `sw_compositor` and the selected font backend while excluding `gecko`, `glean` and `firefox-on-glean`; N5 must prove the resolved active feature graph rather than infer it from Cargo.toml declarations.
- Preserve the existing RAIN app workflow's JDK 17 and Android API 36 setup. JDK 25 / SDK 37.2 are isolated to the Mozilla native feasibility workflow and must not modify the app or Release workflow.

### 76.3 Reproducibility and cache policy

- Native CI host: `ubuntu-24.04`.
- Cache identity must include the exact Mozilla source SHA, NDK r30 archive SHA-1, Rust/Cargo `1.100.1`, Rust target, SDK command-line tools revision, SDK package versions and the SHA-256 of the relevant Cargo.lock.
- Keep downloaded source/toolchain caches separate from generated object directories. Never reuse an object cache across source SHAs, targets, NDK versions or feature sets.
- Emit a machine-readable toolchain manifest from every native job containing `uname`, Java, Python, Rust, Cargo, NDK source.properties, Clang, LLD, SDK package list, Mozilla SHA, Cargo.lock SHA-256 and configure summary.
- Pin all Git checkouts by immutable commit SHA. Keep `mach bootstrap` and `mach build` as the authoritative Mozilla build entry points; do not replace upstream dependency selection with unverified system packages.
- Retain source/license/dependency manifests and complete build logs as workflow artifacts. A cache hit is never accepted as build evidence; every job must verify the toolchain manifest and output binaries.

### 76.4 B3/B4/B5 documented disposition

The required keep/adapt/replace decision is already recorded in `browser/ARCHITECTURE.md` §56.4 and `SOURCE_REUSE_MANIFEST.md` §11:
- B3 parser/DOM bootstrap: KEEP as verified prototype and regression fixture; replace/adapt only after N7 parser closure and differential acceptance.
- B4 CSS: KEEP as scoped prototype; do not claim full CSS conformance or import Stylo before its own dependency/build review.
- B5 layout/software raster: KEEP as static-renderer baseline; SINGTO may replace only the raster/backend after N5/N6 proof. Layout remains RAIN-owned.
- Existing AIDL/Binder/PFD transport and B3–B5 acceptance tests remain unchanged.

This closes the documentation/disposition requirement only. It does not authorize deletion or replacement of any prototype and does not claim production rendering.

### 76.5 N2 gate result and next work

- N1: DONE — workflow separation/design.
- N2: DONE — upstream Android toolchain values and RAIN Rust/Cargo pin selected and recorded. Runtime compatibility is validated in N3–N6.
- N3: DOING — INSEE SpiderMonkey source/build closure and JSAPI embedder.
- N4–N8: TODO pending their dependency gates.
- N9: BLOCKED pending N3–N8 evidence.
- B1/B2: DOING; B6: BLOCKED.

**Next action:** create the non-release native feasibility workflow and the isolated INSEE JSAPI smoke harness, then run the pinned Android ARM64 build. Do not connect the harness to production DOM/Event Loop or modify existing IPC/PFD contracts.


## 77. Native feasibility execution — INSEE harness and SINGTO source survey — 2026-12-11

### 77.1 N3 implementation started (not yet passed)

Added a RAIN-owned, isolated JSAPI smoke harness and a reproducible build script:
- `tools/native/insee-jsapi-smoke/main.cpp`: calls `JS_Init`, creates a context and global realm on the same thread, initializes standard classes, evaluates a small JavaScript expression through `JS::Evaluate`, destroys the context on its owning thread, and calls `JS_ShutDown`.
- `tools/native/insee-jsapi-smoke/build.sh`: links the harness against the Android ARM64 `libmozjs-*.so` from the pinned SpiderMonkey build, using only NDK r30 Clang/LLD; verifies the produced executable is AArch64.
- `tools/native/insee-jsapi-smoke/generate_manifest.py`: records source files from Mozilla's CompileDB backend and the reachable `jsrust` Cargo dependency closure, including hashes and license metadata. Unknown/generated license headers remain explicit review items; the script does not claim legal clearance.

No production Browser code, Core contract, AIDL, Binder, PFD transport, Gradle, App ID, signing or Release configuration was changed.

### 77.2 Non-release native CI added

Added `.github/workflows/native-engine-feasibility.yml`:
- read-only repository permissions;
- only the isolated native feasibility branch, matching pull requests and manual dispatch;
- immutable Mozilla source SHA `931381b1133c7a436c9a9c63fb8d6fd100f65b51`;
- verifies the exact NDK r30 archive SHA-1 before extraction;
- pins Rust/Cargo `1.100.1` and Android target `aarch64-linux-android`;
- builds only `--enable-project=js` for Android ARM64; no GeckoView, Fenix, `libxul`, APK signing, release, tag or deployment;
- uploads native binaries, configure/build logs, toolchain manifest, compile-source manifest and Rust dependency/license manifest.

Initial workflow run #2, ID `48794586736`, was observed **IN_PROGRESS** at the Mozilla source checkout step. No build or test result is available yet. Do not call N3 DONE until the job finishes and the artifact is inspected.

### 77.3 Preliminary N5 source findings (research only; N5 remains TODO)

At the same pinned Mozilla revision:
- WebRender crate is `0.62.0`, MPL-2.0.
- SWGL crate is MPL-2.0; its Cargo build script generates shader C/C++ headers and compiles `swgl/src/gl.cc` as C++20 through the `cc` crate. The NDK r30 Clang toolchain therefore supplies the Android C++20 compiler/linker for this path.
- WebRender feature declarations: `sw_compositor` enables `swgl`; default feature is `static_freetype`; `gecko` explicitly enables `firefox-on-glean`, `glean` and glyph-rasterizer Gecko integration.
- Candidate standalone SINGTO feature set is `--no-default-features --features sw_compositor,static_freetype`. This is a candidate only; N5 must prove the resolved target-specific Cargo feature graph contains neither `glean` nor `firefox-on-glean`, then compile it with `--locked`.
- `gleam` is the OpenGL API abstraction used by WebRender/SWGL; it is not the Glean telemetry crate.
- `swgl::Context` exposes `create`, `make_current`, `init_default_framebuffer`, `get_color_buffer` and implements `gleam::gl::Gl`. WebRender's `GlBackendConfig` accepts that GL trait object and `Renderer::read_pixels_rgba8` provides a readback API. This establishes an inspectable integration path, not a working Android render/readback proof.

### 77.4 Current gate snapshot

- N1: DONE — workflow separation design.
- N2: DONE — exact upstream Android toolchain values and RAIN Rust/Cargo pin documented in §76.
- N3: DOING — isolated harness/workflow added; run #2 pending.
- N4: TODO — requires a passing N3 Android ARM64 build and runtime execution on ARM64.
- N5: TODO — feature graph/source closure research only; no SINGTO build.
- N6: TODO — no display-list render, RGBA validation or PFD readback evidence yet.
- N7: TODO — parser build/differential evidence remains open.
- N8: TODO — final B2 spec depends on N3–N7 evidence.
- N9: BLOCKED — cannot review B1/B2 gate until N3–N8 evidence is complete.
- B1/B2: DOING; B6: BLOCKED.

**Next action:** finish the INSEE workflow run, inspect every artifact and fix any build/harness failures before starting N4. Then continue N5/N6 and N7 in the documented dependency order.


## 78. Native CI execution record and trigger correction — 2026-12-11

The first CI trigger policy caused documentation commits to launch duplicate native builds while the full Mozilla source checkout was still running. This was an orchestration issue, not a build result.

| Run | ID | Trigger commit | Last verified state | Result/evidence |
|---|---:|---|---|---|
| #2 | `48794586736` | `ae4b75ffc4bb1e03fc1643b884728db3509c4d1e` | completed | CANCELLED during pinned Mozilla source checkout; no bootstrap/build/test evidence |
| #3 | `48794906096` | `24a4ac6fe1302eef3264d5991d1b62360d66417a` | CANCELLED | Cancelled during job setup by the then-active same-branch concurrency rule; no build evidence |
| #4 | `48794929437` | `8ce67102c247005a9da08887602bdde7d883cde3` | FAILURE | Mozilla checkout and NDK SHA-1 verification passed; bootstrap failed because `--no-interactive` was placed after the `bootstrap` subcommand |
| #5 | `48794966348` | `c907ce5df0ab13b009e86f9a173e6c1a0bfb1d09` | FAILURE | Mozilla checkout and NDK SHA-1 verification passed; same bootstrap flag-position failure |
| #6 | `48795010728` | `c256c30741f58226edd7724d40004e931a16c9bf` | FAILURE | Mozilla checkout and NDK SHA-1 verification passed; same bootstrap flag-position failure |

Run #2 was cancelled after new commits arrived while its concurrency group used `cancel-in-progress: true`. Runs #3–#6 were observed in parallel after the group was changed to include each commit SHA. They are redundant builds of the same pinned Mozilla source and should not be counted as four separate passes.

**Required workflow correction after these in-flight runs finish:** use one concurrency group per branch/ref with `cancel-in-progress: false` so new pushes queue instead of running several full Mozilla builds concurrently. Restrict automatic push/PR triggers to `tools/native/**`; documentation-only updates must not launch native builds. Manual dispatch remains available. Keep all runs and outcomes in the ledger; do not discard cancelled/failed evidence.

**Current N3 status remains DOING.** No Android NDK download, Mozilla bootstrap, SpiderMonkey compilation, JSAPI link, ARM64 runtime, or test result has yet been observed in the recorded run steps.


## 79. N3 bootstrap failure diagnosis and corrected validation run — 2026-12-11

### 79.1 Verified failure cause

Workflow runs #4 (`48794929437`), #5 (`48794966348`) and #6 (`48795010728`) all:
- checked out the exact Mozilla commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`;
- downloaded the 704 MB NDK r30 archive and verified its SHA-1 `5107f898313790e449e87eee2183d9a20602dee9`;
- verified `Pkg.Revision = 30.0.16248370`;
- failed before toolchain bootstrap because the workflow passed `--no-interactive` after the `bootstrap` subcommand. The pinned `mach` parser defines this as a global option, not a bootstrap subcommand option.

The pinned source `python/mach/mach/main.py` defines the global `--no-interactive` flag. The invocation has been corrected to:

```bash
MOZ_AUTOMATION=1 ./mach --no-interactive bootstrap \
  --application-choice="GeckoView/Firefox for Android"
```

The workflow also now:
- serializes native jobs by branch/ref with `cancel-in-progress: false`;
- triggers only for changes under `tools/native/**` (documentation-only changes no longer start a full Mozilla build);
- caches the full `~/.mozbuild` bootstrap/toolchain directory, Cargo downloads and Rust toolchains;
- reuses NDK r30 only after verifying the cached `source.properties` revision.

### 79.2 Corrected workflow validation

- Temporary Draft PR #107: `ci/native-feasibility-validation` → `feature/browser-native-feasibility`.
- PR exists only to exercise the corrected pull-request workflow; do not merge it. Close it after the workflow result is recorded.
- Run #9: `48795696202`, triggered by PR head `8c70ea831460a1237183d0148b5109bef70a010e`.
- Last observed state: **IN_PROGRESS** at pinned Mozilla source checkout. No corrected bootstrap/build result is available yet.

### 79.3 N3 gate

N3 remains DOING. NDK download/checksum and source checkout are proven; Mozilla bootstrap, SpiderMonkey compilation, JSAPI link, dependency/license manifest and ARM64 runtime are not yet proven. The three failed runs are retained as failure evidence, not counted as passes.


## 80. N7 — HTML parser source and corpus freeze — 2026-12-11

### 80.1 Source selection and notices (DONE)

- Frozen source repository: `validator/htmlparser`.
- Exact source SHA: `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`.
- Frozen runtime subset: 56 Java files, exactly listed in `tools/native/htmlparser/source-files.txt`.
- Per-file license header review: 48 MIT, 2 WHATWG entity-table permission notices, 2 BSD 3-Clause (Thai Open Source Software Center Ltd). Full notice handling is recorded in `tools/native/htmlparser/NOTICE.md`; the 56 upstream headers remain intact when fetched for compilation.
- Static runtime dependency inventory is limited to Java/Android platform APIs, including `org.xml.sax`; optional POM dependencies ICU4J, XOM, jchardet and test-only jsontools are excluded.
- No parser code has been added to production source sets.

### 80.2 Differential corpus freeze (DONE)

- Exact `html5lib/html5lib-tests` SHA: `e4463205ac3c4500e1379103daadfdcfe5e33af5`.
- Corpus license: MIT; preserve root `LICENSE`.
- Corpus inventory: 59 tree-construction `.dat` files (3 scripted), 14 tokenizer `.test` files, 4 encoding `.dat` files.
- Initial acceptance scope: 56 non-scripted tree-construction files, 14 tokenizer files and 3 encoding files. Scripted tests remain separately gated until script pause/resume can be tested deterministically.

### 80.3 Adapter and test implementation (DOING)

- Use the parser's `CoalescingTreeBuilder` contract to minimize adapter methods while retaining the WHATWG tree construction algorithm.
- The current RAIN `HtmlNode` model lacks namespace-aware element/attribute storage, doctype public/system identifiers and template content representation. These are concrete adapter blockers; do not silently flatten SVG/MathML or namespaced attributes into ordinary HTML attributes.
- Implement the adapter in test/feasibility scope first. Any production DOM model changes must be separately documented with regression tests.
- Compile the exact 56-file subset against Android SDK APIs and run the pinned differential corpus with explicit pass/fail/skip counts.
- Retain the current Kotlin parser and B3 tests as regression baselines; no replacement decision is made here.

**N7 remains DOING.** Source and corpus are frozen and license notices are inventoried; Android compilation, dependency verification from actual compiler output, RAIN adapter correctness and differential test results are not yet proven.


## 81. N3 bootstrap cache-root correction — 2026-12-11

### 81.1 Run #9 failure evidence

Run #9 (`48795696202`) checked out the pinned Mozilla source and verified the NDK r30 archive SHA-1, but failed before bootstrap completed. The log showed:
- Mozilla's `mach.util.get_state_dir()` sets `MOZBUILD_PATH` to the dedicated `$HOME/.mozbuild/mozboot` directory.
- The workflow had pre-extracted NDK r30 to `$HOME/.mozbuild/android-ndk-r30`, which is not the `NDK_PATH` selected by the pinned `android.py`.
- Bootstrap therefore attempted to download/unpack NDK again into `$HOME/.mozbuild/mozboot`; a partially restored cache caused an interactive unzip overwrite prompt and the command exited non-zero.

This is a CI path/cache configuration failure, not an NDK checksum failure and not a SpiderMonkey build result.

### 81.2 Corrective change

- NDK is now installed at `$HOME/.mozbuild/mozboot/android-ndk-r30`, exactly matching `MOZBUILD_PATH/android-ndk-r30`.
- SDK path is `$HOME/.mozbuild/mozboot/android-sdk-linux`; JDK path is `$HOME/.mozbuild/mozboot/jdk/jdk-25.0.5.1+2`.
- The workflow exports `ANDROID_NDK_HOME` and `ANDROID_SDK_HOME` before `mach bootstrap`.
- If cached NDK metadata is absent or incorrect, the workflow removes the incomplete NDK directory before extracting the checksum-verified archive.
- Cache scope is narrowed to `~/.mozbuild/mozboot` and the cache key is versioned `mozboot-root-v2` to avoid restoring the earlier wrong-root cache.
- The JSAPI build script and README defaults now point to the exact Mozilla bootstrap NDK location.

### 81.3 Retry state

- Workflow correction commit: `67e436c67cce9c1d21aae43ac72d873e7b10adfd`.
- JSAPI script path correction: `0bf522127ca8cd010e1c30651553e0f1007b404d`.
- Harness README path correction: `d225b2edfc3fb3acf6b4200b33034bb62ef8f2b5`.
- Temporary Draft PR #107 head was updated to `ee8bd73adf57a5d1091d022ec61289f127ae0605` to request another pull-request validation run. No new run ID was visible at the last query.
- Do not close PR #107 until the corrected bootstrap and build result have been recorded.

**N3 remains DOING.** No SpiderMonkey compile, JSAPI link or Android ARM64 runtime result exists yet.


## 82. RAIN DOM namespace/template model and validation workflow — 2026-12-11

### 82.1 DOM model changes made for N7 adapter readiness

Updated `HtmlNode.kt` to represent parser concepts that must not be flattened:
- HTML, SVG and MathML namespace constants.
- Namespace-aware `HtmlAttribute` values with qualified/local names and namespace URI; HTML attribute lookup remains case-insensitive while foreign-content names preserve case.
- `HtmlElement.namespaceUri` and a separate `templateContent` document fragment for HTML template elements.
- `HtmlDocument.documentMode` with no-quirks/quirks/limited-quirks states.
- `HtmlDoctype` now retains public and system identifiers.
- Added DOM unit tests for foreign attribute case/namespaces, template content isolation and doctype/document-mode storage; also added HTML case-insensitive attribute lookup regression.

Changed files:
- `app/src/main/java/com/rain/browser/browser/engine/html/HtmlNode.kt`
- `app/src/test/java/com/rain/browser/browser/engine/html/HtmlParserTest.kt`

These changes expand the prototype data model only. They do not make the Kotlin parser standards-complete and do not constitute the upstream parser adapter.

### 82.2 Separate DOM validation workflow

Added `.github/workflows/rain-dom-validation.yml` to run JDK 17 JVM tests and compile Android test sources without launching the long Mozilla native build. The first run (#3, `48797443969`) failed in `android-actions/setup-android@v3` because that action requested the removed SDK package `tools`. It failed before Gradle or tests.

Corrected the workflow to use the runner's preinstalled Android SDK at `/usr/local/lib/android/sdk`, locate `sdkmanager`, accept licenses, and install platform 36/build-tools 36.0.0 directly.

- Corrected DOM validation run #4: `48797549402`, last observed IN_PROGRESS at Android SDK setup.
- Native feasibility run #18: `48797405905`, direct push on the corrected base branch, last observed IN_PROGRESS at pinned Mozilla source checkout.
- Duplicate native PR runs #15 (`48796712167`) and #17 (`48797353418`) were still IN_PROGRESS at last query. Temporary PRs #107 and #108 have been closed without merge; these runs may still finish and must be recorded.

### 82.3 Gate effect

- The RAIN DOM model now has the minimum explicit representation needed to write a namespace/template-aware adapter.
- N7 still requires the actual `CoalescingTreeBuilder` adapter, Android compile of the 56 frozen Java sources, and html5lib differential results.
- DOM tests have not yet passed on the corrected workflow.
- N3 remains DOING; no SpiderMonkey compile or JSAPI runtime evidence yet.


## 83. N3 bootstrap compatibility patch and current validation state — 2026-12-11

### 83.1 Run #23 failure diagnosis

Native feasibility run #23 (48798274779, tested SHA fa49482ea7414dd7b13121a3e95e8644fa208894) completed with FAILURE during Mozilla Android bootstrap, before Rust setup or SpiderMonkey configuration/build.

The pinned Mozilla android.py still invokes the removed legacy executable:
$ANDROID_SDK_HOME/cmdline-tools/24.0/bin/android.
The pinned command-line-tools archive provides sdkmanager, not that legacy android executable. The failure is therefore an upstream bootstrap compatibility mismatch; NDK r30 download and SHA-1 verification both succeeded. No native library or JSAPI result exists.

### 83.2 Corrective CI-only patch

The native workflow now applies a narrowly scoped, exact-match patch to the ephemeral pinned Mozilla checkout:
- Replaces only the obsolete android update and legacy android sdk install/list invocations in python/mozboot/mozboot/android.py.
- Uses the SDK's pinned cmdline-tools/24.0/bin/sdkmanager for package installation and listing.
- Fails closed if the exact upstream block changes, so the patch cannot silently modify a different Mozilla revision/API.
- Preserves the immutable Mozilla checkout SHA; the patch is applied only in the CI workspace and its diff is uploaded as an artifact.
- Adds the workflow file itself to the path filters so a workflow-only correction triggers validation.

This is a CI bootstrap compatibility patch only. It does not modify or vendor Mozilla source into the RAIN application and does not change production source.

### 83.3 Validation evidence and current state

- Native run #23 (48798274779): FAILED at bootstrap because the legacy android executable was missing. No artifact was produced.
- DOM run #5 (48797782972, SHA b80133af72a09309789ac39e758c8a87d56c4a41): SUCCESS for the then-current DOM JVM tests and Android test-source compilation. It predates the latest staged html5lib differential suite and therefore is not N7 acceptance evidence.
- DOM run #9 (48798519684): was observed IN_PROGRESS at parser/DOM Gradle tests after pinned parser source staging; must inspect its final result and reports.
- DOM run #14 (48798949082, SHA 535f3d2423274b065c605324594cca8be07d59a6): pending at the last query.
- Native run triggered by the bootstrap compatibility workflow correction: pending observation; inspect it against its exact tested SHA.

### 83.4 Gate status

- N1: DONE.
- N2: DONE.
- N3: DOING — native build remains unproven until the corrected bootstrap, SpiderMonkey ARM64 library, JSAPI link and Android ARM64 runtime all pass.
- N4: TODO.
- N5: TODO — WebRender/SWGL source/feature findings are preliminary only.
- N6: TODO.
- N7: DOING — source and corpus are frozen; RAIN DOM model is extended; parser adapter/differential acceptance remains incomplete.
- N8: TODO.
- N9: BLOCKED.
- B1/B2: DOING; B6: BLOCKED.

**Next action:** inspect the new native workflow run and the latest parser validation run. Fix only evidence-backed failures, update this record immediately, and continue through N3–N8. No B6 work is authorized until N9 passes.


## 84. N7 compile and corpus inventory corrections — 2026-12-11

### 84.1 Run #9 compile failure

DOM validation run #9 (48798519684, SHA 845c8a9b42ddcaf9bc8428af388d2091a48f288f) completed with FAILURE during Android test-source compilation. The 56-file source set included optional I/O entry points:
- io/Driver.java references extra/NormalizationChecker, which requires ICU4J.
- io/HtmlInputStreamReader.java references extra/ChardetSniffer and extra/IcuDetectorSniffer, which require optional Chardet/ICU integrations.

Those optional libraries were intentionally excluded from the dependency closure, so including their consumers was inconsistent. This was a source-set closure defect, not a failure of the upstream tokenizer/tree-construction implementation.

### 84.2 Core source-set correction

- Narrowed the frozen compile subset from 56 to 50 files by excluding the six optional io/ classes.
- Updated the audited per-file license counts from 52 MIT + 2 WHATWG + 2 BSD-3-Clause to 46 MIT + 2 WHATWG + 2 BSD-3-Clause.
- Replaced the test adapter's Driver/InputSource byte-stream path with the upstream Tokenizer + UTF16Buffer API. The adapter feeds decoded UTF-8 text and retains the upstream tokenizer/tree-builder implementation.
- Byte-stream encoding sniffing is explicitly separate and remains unproven; it is not silently replaced with a stub or a false claim of full encoding support.

### 84.3 Corpus inventory correction

DOM validation run #14 (48798949082, SHA 535f3d2423274b065c605324594cca8be07d59a6) successfully checked out both pinned upstream repositories and prepared the pinned parser sources; corpus staging then failed because the script expected four encoding .dat files while the pinned html5lib tree contains three. Corrected the expected count to three, matching the immutable corpus SHA e4463205ac3c4500e1379103daadfdcfe5e33af5.

### 84.4 Current N7 gate

The source-set and corpus preparation defects are corrected in code, but no rerun has yet proven:
- Java/Kotlin test-source compilation with the 50-file core subset;
- RAIN tree adapter correctness;
- tokenizer differential tests (14 files);
- tree-construction differential tests (56 non-scripted files);
- encoding differential tests (3 files) and byte-stream behavior.

N7 remains DOING. The latest correction commits are:
- Core source list: d63d3c25951762b4a4c0dd7666a2448cc08070b9.
- Source/license count correction: b1e248e3948200dd758f7f3036e22876804f78da.
- html5lib inventory correction: b15d3bbe5bebc7e6b06db939664ccfbde101da7e.
- Direct Tokenizer adapter: 63f50f6f1a67e98548e72a2514983ff31f27b6a1.
- Source reuse audit: 43c9eb0e1a80f330a05906c342fb755b2958ee52.

**Next action:** inspect the validation run triggered by these source changes. Fix compile or differential failures from the exact logs and artifacts. Keep B6 blocked until N7 and the other gates are actually accepted.


## 85. N3 SDK/JDK root correction — 2026-12-11

### 85.1 Run #26 failure evidence

Native run #26 (48799838195, tested SHA 48e887409770212fc011dff3c0c577813d19eb91) passed the NDK archive checksum verification and applied the compatibility patch, but failed before Android package installation because sdkmanager was not found at the overridden ANDROID_SDK_HOME path.

Pinned Mozilla android.py uses two different path rules:
- Android SDK download/extraction uses MOZBUILD_PATH/android-sdk-linux.
- SDK package lookup uses ANDROID_SDK_HOME when it is explicitly set.

The workflow had set ANDROID_SDK_HOME to MOZBUILD_PATH/mozboot/android-sdk-linux, creating a split path: the SDK was unpacked under MOZBUILD_PATH/android-sdk-linux while the patched package installer looked under MOZBUILD_PATH/mozboot/android-sdk-linux.

The JDK bootstrap path also follows MOZBUILD_PATH/jdk, not the NDK's custom subdirectory.

### 85.2 Corrective change

- Removed the ANDROID_SDK_HOME override; the pinned bootstrap now uses its default MOZBUILD_PATH/android-sdk-linux consistently for download and package lookup.
- Corrected the exported SDK path to $HOME/.mozbuild/android-sdk-linux.
- Corrected the exported JDK path to $HOME/.mozbuild/jdk/jdk-25.0.5.1+2.
- Kept NDK r30 at $HOME/.mozbuild/mozboot/android-ndk-r30 because ANDROID_NDK_HOME is explicitly supported by the pinned upstream source.
- Expanded cache paths to cover the SDK, JDK and bundletool under their actual Mozilla bootstrap locations.

Workflow correction commit: 3c839084a494370e7ac6ea61d7efd4df913c13fe.

### 85.3 Gate state

N3 remains DOING. No Rust install, SpiderMonkey compile, JSAPI link, or ARM64 runtime evidence exists. The next native run must prove the corrected SDK/JDK locations, then continue to the actual build.

**Next action:** inspect the new native workflow run, then address any further bootstrap/build failures from its logs. N7's corrected 50-file core source set, direct Tokenizer adapter and three-file encoding inventory are also awaiting the next DOM validation result.


## 86. N7 tree-input normalization and upstream encoding prescanner — 2026-12-11

### 86.1 Run #18 differential evidence

DOM validation run #18 (48800570424, tested SHA 28df54f01cdb554768f5ff1be0db1f001b5615d4) successfully:
- checked out the pinned parser and html5lib corpus revisions;
- staged the 50-file core source set and prepared the pinned corpus;
- compiled Java/Kotlin test sources, including the parser adapter;
- completed 161 JVM tests, with 2 failures.

The tree-construction differential test reported passed=43, failed=20 (the harness caps printed failures at 20), skipped=40 across 56 files. Inspection of the report showed a systematic extra trailing LF in actual trees. The test parser had unconditionally appended a newline to every #data section; the format delimiter newline is not part of the input. Input normalization now preserves only an explicitly represented trailing blank line and no longer appends an implicit LF.

The second failure was the existing Windows-1252 meta-charset test. The temporary direct-UTF-8 adapter had deliberately removed byte-stream decoding, so this failure confirmed that encoding support must be restored rather than excluded from the final parser scope.

### 86.2 Encoding source and adapter correction

- Added the pinned upstream Encoding.java and MetaSniffer.java sources to the selected source set.
- The selected source set is now 52 Java files: 48 MIT, 2 WHATWG notices and 2 BSD-3-Clause notices.
- The RAIN test adapter detects UTF-8/UTF-16 BOMs, uses the upstream MetaSniffer for the HTML meta-charset prescan, resolves labels through the upstream Encoding table, decodes with replacement behavior, then feeds UTF-16 input to the upstream Tokenizer.
- Fallback encoding for this standalone parser profile is Windows-1252.
- Added Html5libEncodingTest for the three pinned non-scripted encoding files: tests1.dat, tests2.dat and test-yahoo-jp.dat.
- This does not include optional ICU/Chardet autodetection. Those classes remain excluded and must not be represented as supported. The three upstream encoding corpus tests will determine whether the included BOM/meta prescan path is sufficient for the frozen acceptance scope.

### 86.3 Current validation state

The code changes are committed but their next CI result has not yet been inspected:
- tree input normalization: 1a314dbd260336b6f8a806bb7c88a07f0ca86a1a;
- encoding source additions: 93ec8944add816b178c15dab29c009d006d154cc;
- source/license count update: 5b94f95915c85f4db4bbe887d81b811de259e1f1;
- upstream encoding adapter: 7ce964e88e7a2d7b1fad4a1012144abb45b0a856;
- encoding differential test: 9603680f35967de92ce04fe880d4c4cadad75856;
- source reuse audit: be4dc538561ac9c9480acce9a07ebbc135b2deca.

N7 remains DOING. No tokenizer differential suite has been implemented yet. Tree construction and encoding results must pass before N7 can close; tokenizer coverage also remains part of the planned acceptance scope.

**Next action:** inspect the latest DOM run on the current adapter and corpus. Fix any compile, tree or encoding failures from the exact test reports, then implement the tokenizer differential suite. B6 remains BLOCKED.


## 87. N3 host-toolchain failure and pinned host compiler correction — 2026-12-11

### 87.1 Native run #28 evidence

Native run #28 (48802702230, tested SHA 818c34dc0f5ee467aa4ca01016fe6e9d862ad7be) passed:
- pinned Mozilla source checkout;
- exact NDK r30 archive SHA-1 verification;
- sdkmanager compatibility patch;
- Mozilla Android bootstrap, including SDK/JDK/NDK setup;
- exported SDK/JDK/NDK path checks;
- Rust/Cargo 1.100.1 installation and aarch64-linux-android rust-std target verification.

It failed at SpiderMonkey configure/build before compiling SpiderMonkey. Mozilla's bootstrap.configure attempted to acquire host toolchain artifact toolchain-linux64-clang from Taskcluster. The pinned GitHub mirror source SHA had no matching indexed toolchain artifact; the log explicitly reports that the artifact could not be found and recommends --enable-bootstrap=no-update. This is a host build-toolchain acquisition failure, not an Android NDK or SpiderMonkey source compile result. No libmozjs or JSAPI binary was produced.

### 87.2 Host compiler correction

- Pin Ubuntu 24.04 host Clang/LLVM 19.1.1 packages at package version 1:19.1.1-1ubuntu1~24.04.2.
- Install clang-19, clang-tools-19, lld-19, llvm-19 and llvm-19-tools.
- Expose their tools through the expected $HOME/.mozbuild/clang/bin bootstrap path.
- Add --enable-bootstrap=no-update so Mozilla does not try to download the unavailable Taskcluster host artifact when the pinned local host compiler is present.
- Keep NDK r30 Clang/LLD as the Android target compiler/linker. Ubuntu Clang 19 is only the host compiler for build tools.

The Ubuntu package version is listed for Ubuntu 24.04 in the official Ubuntu package index. The workflow checks that exact version is available before installation. Workflow commits: fa302589d7b9bb33fc8e385a8a5f388d4d7e9c89 and b2415d3aafb9c75f5ee6b59a02392534ce7f8301.

### 87.3 N7 run #25 evidence

DOM run #25 (48803407966, tested SHA 8af9b88c699c9d6db7fc1e55ca1c99f331e175a4) compiled test sources and completed 162 JVM tests, with one failing test:
- Html5libEncodingTest: PASS (the three-file non-scripted encoding corpus passed).
- RainHtmlParserTest: PASS (5 tests).
- Html5libTreeConstructionTest: 1,633 passed, 20 failed (the report caps failure details at 20), 40 skipped across 56 files.

The remaining tree failures are concentrated in missing comments/processing instructions and two malformed-name cases. The upstream CoalescingTreeBuilder defaults wantsComments to false; the RAIN adapter had not enabled comments and discarded processing-instruction callbacks. The adapter now enables comments and maps processing instructions to comment nodes. This correction is in commit 2fcdd99c0eb3ec21836850e874bad582a1f03c05 and awaits validation.

### 87.4 Current run snapshot

- Native run #29 (48804339804, SHA fa302589d7b9bb33fc8e385a8a5f388d4d7e9c89): IN_PROGRESS at last query; it contains the initial host Clang package-name attempt.
- Native run #30 (48804361308, SHA b2415d3aafb9c75f5ee6b59a02392534ce7f8301): PENDING at last query; corrected package name.
- DOM run #27 (48803652299, SHA 681e80467278d9d17fea21caec914b4a5a9cbf3b): IN_PROGRESS at last query; includes the tokenizer harness but predates the comment/PI fix.
- The next DOM run must validate both tokenizer harness compilation and the comment/PI correction.

N3 remains DOING; N7 remains DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.


## 88. N7 tokenizer harness and comment-preservation follow-up — 2026-12-11

### 88.1 Tree and encoding results

Run #25 (48803407966) confirms the encoding differential adapter is working for the pinned three-file corpus:
- Html5libEncodingTest: PASS.
- RainHtmlParserTest: 5/5 PASS.
- Tree-construction: 1,633 passed, 20 failed (failure report capped at 20), 40 skipped.

The tree failures showed comments being dropped because CoalescingTreeBuilder's default wantsComments() is false, and processing-instruction callbacks being discarded by the RAIN adapter. Commit 2fcdd99c0eb3ec21836850e874bad582a1f03c05 enables comment callbacks and maps processing instructions to comment nodes. This fix is not yet validated.

Two malformed tag-name cases remain after the comment fixes. The report showed parser-produced names containing the sequence U00003C where the pinned html5lib expected a literal less-than sign. This discrepancy needs a source-level trace through the tokenizer/tree adapter before any decoding workaround is accepted.

### 88.2 Tokenizer differential suite

Added a test-only Html5libTokenizerTest:
- Loads all 14 pinned non-scripted tokenizer .test files from the manifest.
- Parses the JSON corpus with a local test-only JSON reader, avoiding a new runtime or test dependency.
- Runs the pinned ErrorReportingTokenizer with the same ALLOW / ALTER_INFOSET policy split used by upstream TokenizerTester.
- Captures DOCTYPE, StartTag, EndTag, Comment, ProcessingInstruction and Character tokens.
- Exercises initial tokenizer content-model states and preserves BOM input for tokenizer tests.
- Ignores parse-error diagnostics for token comparison, matching the upstream JSONArrayTokenHandler behavior.

The test source is staged by prepare_sources.py. A follow-up corrected the way default lastStartTag is carried across multiple initial states, matching the upstream test harness. Commits: a74485678e4030e932f4f8e939961b8775fdb832, 681e80467278d9d17fea21caec914b4a5a9cbf3b, 5f9d9320961d7eb69a20eab1d593987317019f24.

### 88.3 Current validation

- DOM run #27 (48803652299, SHA 681e80467278d9d17fea21caec914b4a5a9cbf3b) was IN_PROGRESS at last query; it predates the comment/PI fix and tokenizer initial-state follow-up.
- A new DOM run is triggered by commit 5f9d9320961d7eb69a20eab1d593987317019f24; inspect its compilation, tokenizer results, tree results and encoding results separately.
- Native run #29 (48804339804) was IN_PROGRESS; run #30 (48804361308) was PENDING with the corrected Ubuntu package name. Neither has yet provided a successful SpiderMonkey build.

N7 remains DOING until tokenizer, tree and encoding suites pass with all exclusions explained. N3 remains DOING until the native library and JSAPI embedder build and runtime evidence exist. N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.


## 89. Tokenizer harness compile correction — 2026-12-11

### 89.1 Run #27 failure

DOM run #27 (48803652299, tested SHA 681e80467278d9d17fea21caec914b4a5a9cbf3b) failed during Kotlin test compilation before any tokenizer or tree differential tests ran. The compiler rejected several expressions of the form tokens += listOf(...): Kotlin resolved the expression as a list reassignment, which was incompatible with the val mutable token collection. The same expression shape was used for DOCTYPE, EndTag, Comment, ProcessingInstruction and Character tokens.

### 89.2 Correction

Replaced list additions with explicit tokens.add(listOf(...)) / tokens.add(token) calls and corrected the closing delimiters. Commits:
- 0cfad172249ac5971073aabdf15b67cc9ca8462b
- 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036

This is a test harness compile fix only. It does not change the upstream parser or production DOM.

### 89.3 Next validation

A new DOM validation run is triggered by the corrected harness. It must prove:
- tokenizer test source compiles and all 14 files execute;
- tree tests execute with the comment/PI preservation fix;
- encoding tests remain passing;
- Android test sources compile.

No tokenizer result is available yet. N7 remains DOING. N3 remains DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.


## 90. N5 SINGTO WebRender/SWGL build and feature-closure execution — 2026-12-11

### 90.1 Pinned source findings

At Mozilla revision 931381b1133c7a436c9a9c63fb8d6fd100f65b51:
- WebRender crate is 0.62.0, MPL-2.0.
- SWGL crate is 0.1.0, MPL-2.0.
- WebRender feature sw_compositor enables the optional swgl crate.
- WebRender default feature is static_freetype. The gecko feature explicitly enables firefox-on-glean, glean and glyph_rasterizer/gecko.
- The standalone candidate feature set is --no-default-features --features sw_compositor,static_freetype. It explicitly enables SWGL/static FreeType without enabling the Gecko feature.
- gleam is the OpenGL API abstraction crate; it is not the Glean telemetry SDK.
- SWGL build.rs preprocesses generated GLSL and compiles swgl/src/gl.cc as C++20 using the cc crate.
- The NDK r30 Clang/LLD toolchain is used for Android target C/C++ compilation; Ubuntu Clang 19 is reserved for host build tools.
- The WebRender backend accepts GpuBackendConfig::Gl(GlBackendConfig) with an Rc<dyn gleam::gl::Gl>. SWGL Context exposes create/make_current/init_default_framebuffer/get_color_buffer; WebRender Renderer exposes read_pixels_rgba8. These are source-level integration points only, not an Android render/readback proof.

### 90.2 SINGTO native workflow added

Added:
- tools/native/singto-webrender/audit_features.py — resolves Cargo metadata for aarch64-linux-android with the selected feature set, traverses the active dependency graph, requires SWGL, and rejects Glean/Gecko packages/features. It emits package/version/license/source/features and Cargo.lock SHA-256.
- .github/workflows/singto-native-feasibility.yml — separate non-release workflow pinned to the same immutable Mozilla SHA, NDK r30, Rust/Cargo 1.100.1 and Ubuntu host Clang 19. It runs cargo tree feature audit, Cargo metadata audit, and an Android ARM64 release build of WebRender/SWGL; it verifies WebRender and SWGL rlibs and AArch64 SWGL object files, then uploads logs/manifests/artifacts.

Commits: d8f430fcc42da367151f6de480ddf1f1fdf12c2e, b506989d1ebf89883771bbeab5f90b654043f71a, 6c5406f9f8fe1485389e928b70c4a3943bd6400f, 67b64a3e9ca02dca778786115acdd14f360ddd41.

### 90.3 Acceptance boundary

N5 is still DOING. The feature graph and native build must complete successfully on Android ARM64, and the uploaded manifest must show:
- WebRender and SWGL present in the active target graph;
- glean, firefox-on-glean and all Gecko features absent;
- no unresolved license/dependency issue in the selected active closure;
- AArch64 WebRender/SWGL build artifacts actually produced.

This workflow does not yet prove a SINGTO frame rendered or pixels read back. That is N6, which must use the existing RAIN PFD transport and prove pixel correctness on ARM64.

**Next action:** inspect the SINGTO workflow run and fix any target-specific compiler/dependency failures from its logs. N5 cannot close from metadata alone.


## 91. Native build execution status update — 2026-12-11

### 91.1 INSEE run #30

Native Engine Feasibility run #30 (48804361308, tested SHA b2415d3aafb9c75f5ee6b59a02392534ce7f8301) has now passed:
- pinned Mozilla source checkout;
- exact Android NDK r30 archive checksum and revision checks;
- sdkmanager compatibility patch and Mozilla Android bootstrap;
- host Ubuntu Clang 19 installation;
- exported SDK/JDK/NDK path checks;
- Rust/Cargo 1.100.1 and aarch64-linux-android rust-std target installation.

At the latest query, the job was actively executing “Configure and build SpiderMonkey only for Android ARM64”. No completion result or build artifact has been observed yet. N3 remains DOING.

### 91.2 SINGTO run #2

SINGTO WebRender ARM64 feasibility run #2 (48805726424, tested SHA 67b64a3e9ca02dca778786115acdd14f360ddd41) is IN_PROGRESS at the pinned Mozilla source checkout. It has not reached NDK installation, Cargo feature audit or WebRender/SWGL compilation yet. N5 remains DOING.

### 91.3 HTML parser run #31

DOM validation run #31 (48805039150, tested SHA 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036) is IN_PROGRESS at JVM test execution after all source/corpus preparation steps completed. This tested SHA includes the tokenizer token-collector syntax correction and the comment/PI preservation fix. No final test report has been observed yet.

**Next action:** inspect run #30, SINGTO run #2 and DOM run #31 by exact tested SHA and artifacts. N3/N5/N7 remain open until their required outputs and tests pass.


## 92. INSEE Android linker runtime correction — 2026-12-11

### 92.1 Native run #30 failure evidence

INSEE run #30 (48804361308, tested SHA b2415d3aafb9c75f5ee6b59a02392534ce7f8301) passed bootstrap, NDK r30 checksum, SDK/JDK/NDK paths, host Clang 19 and Rust/Cargo 1.100.1 target installation. It then failed during configure's compiler/linker capability checks, before SpiderMonkey source compilation.

The exact linker command used the host bootstrap compiler at $HOME/.mozbuild/clang/bin/clang with --target=aarch64-linux-android26 and the NDK sysroot/toolchain. LLD failed twice with "unable to find library -lgcc". The NDK does not provide GCC's libgcc runtime; Android target builds must use the NDK's target-specific Clang wrapper/compiler-rt rather than the host Clang binary forced into cross-target mode.

### 92.2 Corrective compiler selection

The workflow now explicitly separates compilers:
- Target CC: NDK r30 aarch64-linux-android26-clang.
- Target CXX: NDK r30 aarch64-linux-android26-clang++.
- Target AR: NDK r30 llvm-ar.
- Host CC/CXX: pinned Ubuntu Clang 19 at $HOME/.mozbuild/clang/bin.
- The mozconfig exports those explicit compiler paths, preserving host tools on host Clang and Android target compilation on NDK Clang.
- Before Mozilla configure/build, the workflow links a minimal Android ARM64 C executable with NDK Clang/LLD and checks its ELF machine is AArch64.

Correction commit: 7b2bf614e2541539d23ad6cd0448af12797bc2a2. The new native run triggered by this commit has not yet reached the build step.

### 92.3 Current run snapshot

- INSEE run #31 (48805263862, SHA c544e51c3242e9cea6514ae9749f8f18e8139ad2): IN_PROGRESS at Mozilla source checkout at last query; it predates the explicit NDK CC/CXX selection.
- INSEE run triggered by commit 7b2bf614e2541539d23ad6cd0448af12797bc2a2: pending/queued at last query.
- SINGTO run #2 (48805726424): IN_PROGRESS; source checkout complete, NDK r30 installation in progress.
- DOM run #31 (48805039150): IN_PROGRESS; source/corpus preparation complete, JVM tests in progress.

N3 remains DOING. The minimal NDK compiler link smoke and SpiderMonkey ARM64 build must pass before JSAPI linking and runtime tests can start.


## 93. SINGTO workflow path-expression correction — 2026-12-11

### 93.1 Run #2 failure

SINGTO run #2 (48805726424, tested SHA 67b64a3e9ca02dca778786115acdd14f360ddd41) passed:
- Mozilla source checkout;
- NDK r30 archive checksum and revision checks;
- Ubuntu host Clang 19 installation;
- Rust/Cargo 1.100.1 and Android ARM64 target installation;
- Android cross-compiler environment setup.

It failed at the Cargo feature audit because MOZ_SRC contained an invalid path prefix. The workflow had been authored through a raw-string template and retained a backslash before GitHub expression markers; the resulting path did not resolve to the checked-out .cache/mozilla directory. No Cargo metadata audit or WebRender build was attempted.

### 93.2 Correction

Commit 39ea250d7b3ab700bc93a87352956cc90ad78117 removes the unintended backslashes from GitHub expressions and shell array-length expressions in the SINGTO workflow. This restores the correct absolute MOZ_SRC and ARTIFACT_DIR paths and ensures the artifact globs are evaluated by Bash.

SINGTO run #3 (48806651724, tested SHA 39ea250d7b3ab700bc93a87352956cc90ad78117) is IN_PROGRESS at Mozilla source checkout. It has not yet reached the feature audit.

N5 remains DOING; no WebRender/SWGL feature closure or build result is accepted yet.


## 94. Native workflow queue and current run synchronization — 2026-12-11

### 94.1 INSEE run scheduling

INSEE run #31 (48805263862) uses the pre-correction compiler selection and is expected to reproduce the already documented libgcc linker failure. Run #32 (48806169114) was queued behind it with the NDK target compiler selection. The workflow concurrency policy is now cancel-in-progress=true so an obsolete in-progress native build cannot block the latest compiler correction indefinitely.

Commit 84b3b1add80956a884d3ce55de1e1d8185608639 updates this policy and preserves the NDK ARM64 link-smoke executable as an artifact. The next native run must prove the NDK compiler link smoke, then configure/build SpiderMonkey.

### 94.2 SINGTO run scheduling

SINGTO run #2 failed only at the Cargo manifest path because of the workflow expression escaping issue recorded in §93. Run #3 (48806651724, SHA 39ea250d7b3ab700bc93a87352956cc90ad78117) is now checking out the pinned source with the corrected path expressions. It must still complete Cargo feature audit and the Android ARM64 build.

### 94.3 DOM run

DOM run #31 (48805039150, SHA 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036) has completed parser/corpus preparation and remains in the JVM test step. It includes the tokenizer test syntax correction and comment/PI callback correction. No final test report has been observed at the latest query.

N3/N5/N7 remain DOING; no gate is accepted from an in-progress run.


## 95. N6 existing PFD transport audit — 2026-12-11

The existing RAIN frame transport was inspected without modifying its contracts or implementation:

- RendererFrameTransport.dispatchFrame validates ARGB_8888 input, builds RendererFrameHeader with RGBA_8888 format, width/height/stride/byteCount and generation/sequence/viewport revision, then transfers pixels through ParcelFileDescriptor.createPipe().
- RendererFrameTransport.readFrame validates the header against host-owned dimensions/byte budget, reads exact row bytes, rejects truncated/trailing data and converts RGBA_8888 into a host Bitmap.
- RendererFramePresenter accepts frames on the Binder callback, validates generation/viewport/sequence/dimensions, bounds work to a single active read, applies a read timeout, closes stale descriptors and publishes the decoded Bitmap.
- Existing RendererFrameTransportTest covers RGBA pixel round-trip, cancellation/descriptor close, stale-generation rejection and truncated stream rejection.
- Existing RendererFramePresenterTest covers callback decode, pixel correctness, Compose presentation, stale viewport rejection and viewport revision reset.

This is strong existing PFD transport evidence, but the tests currently use Robolectric/JVM fixtures. They do not yet prove that SINGTO's actual WebRender/SWGL Android ARM64 readback buffer traverses the existing Binder/PFD path correctly on an Android ARM64 runtime.

N6 remains TODO until an actual SINGTO-rendered frame is read back, converted to the existing RGBA_8888 frame contract, sent through the unchanged PFD transport, and verified on the receiving side on Android ARM64. No PFD/AIDL/Core contract changes are authorized or needed by this audit.

### Post-audit N6 instrumentation path check — 2026-12-12

- Added `app/src/androidTest/java/com/rain/browser/browser/engine/renderer/SingtoPfdIntegrationTest.kt`. It expects `singto-frame.rgba` under `targetContext.getExternalFilesDir(null)`, decodes the RGBA quadrants, then exercises the existing `RendererFrameTransport` and `RendererFramePresenter`.
- The RAIN-owned Rust smoke executable defaults to writing `/data/local/tmp/singto-frame.rgba`. The current `.github/workflows/singto-native-feasibility.yml` builds and uploads the executable but does not execute it on Android, stage the frame into the app external-files directory, or run this instrumentation test.
- Therefore the instrumentation test is a prepared harness, not N6 pass evidence. The path handoff and Android ARM64 execution remain outstanding; N6 stays TODO.



## 96. B3–B5 prototype disposition — 2026-12-12

This section records the required keep / adjust / replace decisions before B6. It is a preservation plan, not authorization to delete or rewrite the tested prototypes. All listed source files and tests remain in the repository.

| Phase | Keep unchanged as verified baseline | Adjust / augment in the RAIN Engine path | Replace only after the new implementation passes its gate |
|---|---|---|---|
| B3 — isolated renderer and IPC | Keep `RendererService.kt`, `RendererProcessManager.kt`, the AIDL v1 contracts under `app/src/main/aidl/com/rain/browser/browser/engine/ipc/`, protocol/header models under `app/src/main/java/com/rain/browser/browser/engine/ipc/`, and the existing lifecycle/transport tests. CI Run `48418280171` remains the evidence for the isolated-process bootstrap and adversarial IPC/PFD fixture. | Keep the existing E0 parser/DOM files `HtmlTokenizer.kt`, `HtmlParser.kt`, and `HtmlNode.kt` as the baseline/reference. Validate the selected WHATWG parser source subset and RAIN DOM adapter through N7 differential tests; document any semantic gaps before changing the production parser entry point. | Replace the E0 tokenizer/tree-builder implementation as the authoritative production HTML parser only after N7 source/license/dependency review and tokenizer/tree/encoding differential tests pass, and after B2 specifies the adapter boundary. Do not remove the E0 implementation or its tests during this transition. |
| B4 — CSS prototype | Keep `CssEngine.kt` and `CssEngineTest.kt` as the tested initial CSS profile. CI Run `48501216073` is evidence for that bounded profile only. | Retain the supported tokenizer/parser/selector/cascade/inheritance/invalidation behavior and its authored tests. Compare the implementation against the selected Mozilla CSS source family and record unsupported CSS features as explicit compatibility gaps; preserve the current profile as a fallback/reference while integrating the chosen path. | Replace or augment the CSS parser/style implementation with a selected Mozilla source family only after B1/B2 source, license, dependency, Android ARM64 build and compatibility decisions are complete. No Stylo/Servo parity is claimed by the current prototype. |
| B5 — static layout and frame presentation | Keep `LayoutEngine.kt`, `RendererFrameTransport.kt`, `RendererFramePresenter.kt`, `RendererFrameHeader.kt`, and the associated layout/frame transport/presenter tests. CI Run `48702682748` is evidence for the bounded static renderer, PFD RGBA contract and Compose presentation tests. | Keep the existing RGBA_8888 frame header, byte/stride validation, generation/sequence/viewport checks, descriptor lifecycle and Host Compose presentation as the compatibility baseline. N6 must connect actual SINGTO readback to this unchanged transport and prove it on Android ARM64. | Replace the prototype's layout, text shaping, display-list and software-rasterization backend with SINGTO/WebRender/SWGL only after N5 proves the selected ARM64 dependency closure/build and N6 proves correct render/readback plus end-to-end PFD pixel transport. Keep the current renderer and transport tests as regression coverage; do not change AIDL/PFD contracts without a separate approved spec. |

### 96.1 Preservation and acceptance rules

- No B3, B4 or B5 prototype source, AIDL contract, test or historical CI evidence is deleted as part of N8.
- The current prototypes are not production Firefox-equivalent components. Their DONE labels remain scoped to their recorded acceptance profiles.
- Any future replacement must be introduced alongside the prototype until the replacement has its own passing tests and a reviewed migration record.
- N8 is complete as a documentation/disposition gate. Actual replacement work remains blocked by N3–N7 evidence and the B1/B2 acceptance gates.
- B6 remains BLOCKED. This disposition does not authorize production JavaScript/DOM/event-loop integration.


## 97. Latest evidence reconciliation — 2026-12-12

### 97.1 INSEE N3 — SpiderMonkey ARM64 library succeeded; JSAPI embedder correction is under test

- Native Engine Feasibility run #35: `48856423944`, tested SHA `427be983c7c43094e3ceb369e21fee54157b0e6d`.
- The Mozilla configure/build completed sufficiently to produce `libmozjs-164a1.so` and the `js` shell. The artifact's ELF header identifies ELF64 AArch64; `mozinfo.json` identifies `os=android`, `processor=aarch64`, `telemetry=false`. The library's dynamic dependency list includes `libmozglue.so` and Android system libraries.
- The RAIN JSAPI embedder compile then failed because the external NDK compile invocation did not define Mozilla's `XP_UNIX` platform macro; `mozilla/UniquePtrExtensions.h` therefore did not expose `FileHandleType`.
- The build script now adds `-DXP_UNIX=1` (commit `adad82ffdd0ecae4f18bb4a93ebcb7e1afb92c5d`). Native run #41 `48867342576` tests the corrected harness and is currently in progress at Mozilla Android bootstrap. No JSAPI embedder pass is recorded yet.
- N3 remains DOING. N4 thread/GC/JIT/runtime/shutdown tests have not started. The runtime artifact must also package and resolve `libmozglue.so`; do not treat the executable compile as runtime proof.

### 97.2 SINGTO N5 — active feature audit passed; build artifact verification is being corrected

- SINGTO run #3: `48806651724`, tested SHA `39ea250d7b3ab700bc93a87352956cc90ad78117`.
- The resolved Cargo feature/dependency audit passed and the standalone Android ARM64 WebRender/SWGL Cargo build completed successfully. The run failed only in the subsequent artifact verification because the workflow looked under `target/.../release/deps`, while this pinned workspace emits `gfx/wr/target/.../release/libwebrender.rlib` and SWGL outputs below `gfx/wr/target/.../release/build/swgl/<hash>/out`.
- The SINGTO workflow was corrected to validate and preserve those actual paths, including the SWGL native `libgl_cc.a` output (commit `e450b6364db9d2a316c6681d6acb110aec941331`). Run #4 `48867354212` completed SUCCESS with all steps passing and the expected ARM64 artifacts.
- Artifact `16567210247` was inspected: WebRender, SWGL Rust and SWGL C++ archive contain AArch64 ELF objects; the 226-package active dependency inventory contains no Glean package, no Gecko feature and no undeclared license metadata. N5 is DONE for the standalone build/feature-closure gate. This is build evidence only; no WebRender frame has yet been rendered/read back on Android (N6).

### 97.3 HTML Parser N7 — tokenizer and encoding passed; tree-construction failures traced and corrected

- DOM run #31: `48805039150`, tested SHA `263c5ed90bb6c4e4959b8e4f515fe2e313c3f036`.
- Pinned source preparation and Android test-source compilation succeeded. The selected parser subset contains 52 Java files: 48 MIT, 2 WHATWG entity-table notices and 2 BSD-3-Clause files. Per-file SHA-256/license manifest and upstream notice are produced.
- The html5lib tokenizer corpus test passed; encoding corpus test passed. Tree-construction reported 1,700 passed, 20 failed and 40 skipped across 56 corpus files. The failures were concentrated in XML-safe `ALTER_INFOSET` defaults that rewrote HTML comments containing `--` and encoded invalid tag-name characters (for example `<div<div>`) rather than preserving WHATWG HTML parser data.
- RAIN's parser adapter now explicitly selects `XmlViolationPolicy.ALLOW` for comments, names, xmlns and non-XML content (commit `9844fce9d37ef901ec348de790da8da99fd2f8e5`). DOM run #34 `48867537001` is queued for this exact change; run #32 is still executing an earlier snapshot. No all-green tree-construction result is recorded yet.
- N7 remains DOING. After the corrected differential run, add a dependency-import manifest so the exact 52-file closure is independently auditable; do not infer a clean dependency audit from source compilation alone.

### 97.4 B3–B5, N6 and overall gate

- §96 now records explicit keep/adapt/replace decisions for B3 isolated Renderer/IPC/E0 parser, B4 CSS prototype and B5 layout/software raster/PFD presenter. It explicitly forbids deleting prototypes or their tests during migration. N8's documentation/disposition deliverable is complete; it does not complete the actual renderer migration.
- §95 remains the current N6 PFD audit. It confirms the existing transport's RGBA_8888, stride, sequence, generation, viewport, descriptor and truncation checks, but there is still no actual SINGTO render/readback buffer passed through that transport on Android ARM64.
- Current gate status: N1 DONE (design); N2 DONE (pinned toolchain baseline); N3 DOING; N4 TODO; N5 DOING; N6 TODO; N7 DONE (full source/dependency audit and 8,896 differential cases); N8 DONE (prototype disposition documentation); N9 BLOCKED; B1/B2 DOING; B6 BLOCKED.
- No main update, PR merge, signing, Keystore, Release workflow, App ID/versioning, Core contract, AIDL protocol or PFD contract change was made.

**Next actions:** finish and inspect INSEE run #41, SINGTO run #4 and DOM run #34; then continue Android ARM64 runtime tests, SINGTO render/readback and PFD end-to-end tests, parser dependency audit, architecture closure and N9 review.


## 98. N5 accepted — standalone WebRender/SWGL Android ARM64 build — 2026-12-12

### 98.1 Exact successful run

- Workflow: **SINGTO WebRender ARM64 Feasibility**, run #4, ID `48867354212`.
- Tested RAIN commit: `e450b6364db9d2a316c6681d6acb110aec941331`.
- Result: **SUCCESS** — source checkout, NDK checksum/revision, host/target compiler setup, Rust target, Cargo graph audit, WebRender/SWGL build, ELF verification and artifact upload all passed.
- Artifact: `rain-singto-webrender-arm64`, ID `16567210247`, size 68,704,072 bytes, SHA-256 `85714a3e091a31515d6e25b10368b14d9f19bcdfd818917826b45115e49d88ed`.
- Mozilla source: `931381b1133c7a436c9a9c63fb8d6fd100f65b51`.
- Target: `aarch64-linux-android`.
- Toolchain: NDK `30.0.16248370` (archive SHA-1 `5107f898313790e449e87eee2183d9a20602dee9`), Rust/Cargo `1.100.1`, Android Clang/LLD 21.0.0, host Clang 19.1.1.
- Cargo lock SHA-256: `63ea64ca4d48722b1fe75f3b62a378fab24c8b07c8e0b2f90c21b141e5aad576`.

### 98.2 Active feature/dependency/license evidence

The workflow ran both `cargo tree --locked --target aarch64-linux-android --no-default-features --features sw_compositor,static_freetype --edges features` and the target-filtered Cargo metadata audit.

- WebRender `0.62.0` and SWGL are present in the active target dependency graph.
- Required WebRender features `sw_compositor` and `static_freetype` are selected.
- The active graph has 226 packages.
- No `glean` or `firefox-on-glean` package is present.
- No `gecko` or `gecko_nightly` feature is enabled.
- No active package has undeclared Cargo license metadata.
- The generated dependency manifest and feature tree are preserved in the workflow artifact. WebRender/SWGL generated shader/build outputs and the native archive are also preserved.

### 98.3 ARM64 output verification

The inspected artifact contains:
- `libwebrender.rlib` — ELF64 AArch64.
- `libswgl-9cd395c3cc1525fe.rlib` — ELF64 AArch64 Rust and native object members.
- `libgl_cc.a` — ELF64 AArch64 SWGL C++ object.
- Generated SWGL shader source/header outputs from the pinned build script.

**N5 is DONE** for the requested standalone WebRender/SWGL build and Gecko/Glean exclusion gate. This does not prove runtime initialization, rendering, readback, row orientation or PFD delivery. Those remain N6 and require Android ARM64 runtime evidence. No Mozilla source was imported into production RAIN code by this build.



## 97A. Native feasibility live evidence — 2026-12-12

This is a live CI snapshot. A step marked running is not a pass, and an earlier cancelled/failed run is not superseded until the newer run finishes.

| Gate | Current run / tested revision | Verified evidence so far | Remaining proof |
|---|---|---|---|
| N3 — INSEE ARM64 native build + JSAPI embedder | Run 48869430898, revision 4cb929c2 | Mozilla checkout, sdkmanager compatibility patch, exact NDK r30 verification, Mozilla Android bootstrap, host Clang 19 and Rust/Android target setup passed. SpiderMonkey Android ARM64 configure/build is running. The JSAPI harness includes -DXP_UNIX=1 after the earlier external compile failed because the platform define was missing. | Complete SpiderMonkey build, link the RAIN JSAPI smoke executable, inspect ELF/needed-library evidence and preserve artifacts. This is still not an Android runtime pass. |
| N5 — SINGTO WebRender/SWGL ARM64 | Run 48870115386, revision 9d95d1cd | NDK r30 cache install, Clang 19, Rust/Cargo and Android cross-compiler setup passed. The corrected package-specific Cargo audit passed: it derives the active closure from the WebRender cargo tree rather than workspace-wide metadata feature unification, requires SWGL, rejects Gecko/Glean, and rejects missing SPDX license metadata. WebRender/SWGL ARM64 build passed. The RAIN-owned render/readback smoke executable is being built. | Finish the RAIN smoke executable build, inspect the exact active package/license manifest and run the executable on Android ARM64. Do not mark N5 complete based only on the library build. |
| N7 — HTML Parser source and differential tests | Run 48870296791, revision 205373dc | Pinned parser/corpus checkout, 52-file source staging, corrected notices and corpus preparation passed. Earlier evidence: tokenizer/encoding suites passed; tree construction first reported 20 mismatches, then 19 after Tokenizer policy changes, then 4 after setting the separate TreeBuilder name policy. The remaining four were selectedcontent cases. The current source implements the upstream optionElementPopped hook, copies the selected option's children into selectedcontent, tracks default/explicit selection and skips multiple-select controls. | Current full DOM/differential run is executing. Require zero unexplained failures, preserve intentional keygen/script-mode exclusions with reasons, and pass Android test-source compilation. |
| N8 — B3/B4/B5 prototype disposition | BROWSER_PLAN.md §96 | DONE as a documentation gate. KEEP / ADJUST / REPLACE map and no-deletion rules are recorded with source paths and prior CI evidence. | No prototype replacement is authorized by N8 alone. |
| N4 / N6 / N9 | Not started / blocked | No Android ARM64 INSEE runtime test yet; no SINGTO render/readback through the existing PFD contract yet; no final cross-gate review. | N4 Thread/GC/JIT/Shutdown on Android ARM64; N6 real frame render/readback plus PFD transport; N9 final evidence review and B1/B2 closure. B6 remains BLOCKED. |

### 97A.1 Evidence interpretation

- The prior SINGTO Cargo metadata manifest contained 226 workspace-unified packages. Inspection of the exact cargo-feature-tree.txt showed 96 packages in the WebRender package-specific Android ARM64 build graph. The audit script was corrected to use that graph and the package metadata only as a license catalog; the corrected audit step passed in run 48870115386.
- The 96-package inventory derived from the previous successful tree contained declared SPDX license metadata for every active package; the active closure included SWGL and no Glean/Gecko packages. The latest run regenerates and uploads the authoritative corrected manifest.
- The first parser failures were not removed or skipped. They exposed separate Tokenizer and TreeBuilder name policies and the upstream selectedcontent adapter hook. The latest run is the first one containing all three corrections.
- N5 build success does not establish N6 rendering. N3 JSAPI link success does not establish N4 runtime. B6 stays blocked until N9 accepts all required evidence.



## 98A. Native feasibility evidence update — 2026-12-12

| Gate | Latest evidence | Status |
|---|---|---|
| N3 — INSEE | Run 48869430898 / job 150284763611 remains in SpiderMonkey Android ARM64 build. Bootstrap, SDK compatibility patch, NDK r30, host Clang and Rust target setup passed. | DOING |
| N5 — SINGTO build/audit | Run 48870115386 / artifact 16567397006 proves WebRender 0.62.0 and SWGL build for aarch64-linux-android. Corrected audit manifest has 96 active package/version entries, SWGL present, no Gecko/Glean package or feature, and zero undeclared license metadata. The license expressions are recorded in the artifact. | DOING — RAIN smoke executable link did not finish |
| N5 smoke failure and correction | The RAIN smoke executable failed in the mozangle bindgen build because host glibc development headers were missing (bits/libc-header-start.h). Workflow commit c434a0bb adds libc6-dev and libstdc++-12-dev to the pinned host toolchain setup. Run 48871891928 is testing this correction. | RETESTING |
| N7 — HTML Parser | Run 48870296791 passed the tokenizer, encoding, tree-construction and app unit-test tasks, plus Android test-source compilation. The tree corpus still skipped 40 cases tied to script-enabled/noscript/keygen modes. RainHtmlParser now accepts an explicit scriptingEnabled flag, and the differential test now passes each corpus case's own script mode without those skip rules. | RETESTING full corpus |
| N8 — B3/B4/B5 disposition | BROWSER_PLAN.md §96 documents KEEP / ADJUST / REPLACE and preservation of tested prototypes. | DONE |

### 98A.1 New run identifiers

- N5: run 48871891928 is active on the host-header correction; the earlier run 48870115386 remains a failed smoke-link attempt, despite its successful WebRender/SWGL build and audit artifacts.
- N7: run 48871724574 is the latest queued full-corpus run after the scripting-mode and failure-count reporting changes. Run 48871665265 was superseded/cancelled by the newer commit; run 48870296791 remains the successful baseline for the non-scripted subset.
- N3: run 48869430898 remains active. No N4 runtime claim is permitted until the JSAPI harness executes on Android ARM64.

Do not mark N5 complete until the RAIN-owned render/readback smoke executable builds and runs on Android ARM64. Do not mark N7 complete until the full corpus has zero unexplained failures and all exclusions are explicit. N6 and N9 remain outstanding; B6 remains BLOCKED.



## 99. Differential corpus and license-evidence corrections — 2026-12-12

### 99.1 HTML Parser full corpus result

Run 48872270063 completed all Gradle test tasks successfully; the only workflow failure was the post-test summary script unpacking five regex groups into four variables. The JUnit XML artifact 16568266820 records the exact full-corpus results:

| Suite | Cases passed | Failed | Skipped | Files |
|---|---:|---:|---:|---:|
| Tree construction, scripting on/off | 1,778 | 0 | 0 | 56 |
| Tokenizer | 7,036 | 0 | 0 | 14 |
| Encoding | 82 | 0 | 0 | 3 |
| **Total** | **8,896** | **0** | **0** | **73** |

The failure was in tools/native/htmlparser/summarize_results.py, not in the parser or tests. Commit 47890232 fixes the five-group unpacking; run 48874151382 is the verification rerun. N7 remains RETESTING until the workflow summary and source/license/dependency audit steps complete successfully.

### 99.2 SINGTO bindgen correction

Run 48871891928 showed that installing host libc development headers alone did not fix mozangle's bindgen invocation: it still selected the host /usr/include/stdint.h while targeting Android, then failed to resolve glibc's bits/libc-header-start.h. Commit fa075554 sets target-specific BINDGEN_EXTRA_CLANG_ARGS to the Android NDK sysroot and ARM64 Android include directories. Run 48874276030 is testing this correction. The WebRender/SWGL library build and 96-package dependency/license audit from run 48870115386 remain valid; the RAIN smoke executable is still unproven.

### 99.3 INSEE artifact and license-manifest corrections

The N3 JSAPI build from run 48869430898 compiled and linked successfully, but its artifact's dynamic section showed that the executable requires libmozjs, libmozglue and libc++_shared.so. The earlier artifact only carried libmozjs. The build script now copies libmozglue.so and the NDK's ARM64 libc++_shared.so into the runtime artifact and records both dynamic sections; run 48873988533 is testing the updated artifact.

The same artifact's source/dependency report exposed two classifier limitations:
- zerofrom-derive 0.1.3 declares license-file = LICENSE rather than a Cargo SPDX license expression. Its pinned upstream Cargo.toml and LICENSE identify Unicode License V3 (Unicode-3.0); this is not an unlicensed crate. The manifest generator now reads and hashes Cargo license_file metadata.
- Mozilla MPL headers split “Mozilla Public” and “License, v. 2.0” across lines, which the old classifier failed to normalize. The source classifier now normalizes whitespace, recognizes MPL-2.0 and other explicit license text, records nearby third-party LICENSE files, and labels generated object files separately. The new N3 run must confirm the remaining unknown source count and license distribution before N9 can accept the audit.

### 99.4 Gate status

- N3: JSAPI compile/link has passed once; runtime dependency packaging and corrected source/license manifest are being verified in run 48873988533.
- N4: not started; still requires Android ARM64 Thread/GC/JIT/Shutdown runtime evidence.
- N5: WebRender/SWGL build and 96-package audit passed; RAIN smoke executable still requires successful bindgen/build and Android execution.
- N6: not started; requires Android render/readback and PFD transport integration.
- N7: all 8,896 html5lib cases passed with zero skipped in JUnit evidence; post-test summary script verification is running in 48874151382.
- N8: DONE in §96.
- N9 and B1/B2 closure: blocked until the remaining evidence and audits are verified. B6 remains BLOCKED.



## 100. N7 HTML Parser gate complete — 2026-12-12

Run 48874151382 completed successfully and uploaded artifact 16569467984.

### Source, license and dependency audit

- Pinned validator/htmlparser revision: 67d4c9b2e1e149a24d7fdd561a9072cb418c6377.
- Reviewed/staged source subset: 52 Java files; license inventory: 48 MIT, 2 WHATWG, 2 BSD-3-Clause.
- Import audit: 136 import edges, 74 parser-internal, 62 JDK/SAX, zero unreviewed external imports.
- No separate validator/htmlparser Gradle runtime artifact; the reviewed sources are staged only into test and androidTest source sets.
- Pinned html5lib corpus revision: e4463205ac3c4500e1379103daadfdcfe5e33af5.

### Differential results

| Suite | Passed | Failed | Skipped | Corpus files |
|---|---:|---:|---:|---:|
| Tree construction, scripting enabled and disabled | 1,778 | 0 | 0 | 56 |
| Tokenizer | 7,036 | 0 | 0 | 14 |
| Encoding | 82 | 0 | 0 | 3 |
| **Total** | **8,896** | **0** | **0** | **73** |

Android test-source compilation and the application JVM unit-test task also passed. The summary script was corrected to parse all five report fields and produced html5lib-results.txt in the uploaded artifact.

**N7: DONE**

N7 completion is limited to the audited test-only parser source subset and RAIN adapter differential behavior. It does not claim production Browser integration, script execution, JavaScript/DOM integration or B6 readiness. B6 remains BLOCKED until N3/N4/N5/N6/N9 are accepted.


## 101. B1 final evidence reconciliation — 2026-12-12

### 101.1 Candidate evidence now available

| Candidate | Exact evidence | Result | Boundary |
|---|---|---|---|
| INSEE / SpiderMonkey | Native Engine Feasibility Run 48873988533, RAIN commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`, artifact 16569532821 | Android ARM64 SpiderMonkey build and RAIN JSAPI embedder compile/link passed; AArch64 ELF and runtime library dependencies recorded. | Not Android runtime/GC/thread/shutdown proof (N4). Source/license manifest still has unresolved rows described below. |
| SINGTO / WebRender + SWGL | Run 48867354212, RAIN commit `e450b6364db9d2a316c6681d6acb110aec941331`, artifact 16567210247 | WebRender 0.62.0 + SWGL Android ARM64 build passed; active target graph has 96 packages, SWGL present, no Gecko/Glean, no undeclared Cargo license metadata. | Build/feature/dependency gate only; real Android frame/readback/PFD remains N6. |
| HTML parser | RAIN DOM Validation Run 48874151382, RAIN commit `4789023268d0f9ad891d6afdf8957772df745341`, artifact 16569467984 | 52 source files; 48 MIT, 2 WHATWG and 2 BSD-3-Clause notices; 136 import edges with zero unreviewed external imports; 8,896/8,896 html5lib cases passed, 0 failed, 0 skipped. | Test-only parser source subset and adapter differential behavior; not production Browser/DOM/JS integration. |

### 101.2 INSEE artifact source/license audit — residual items

The latest N3 artifact (Run #63, artifact 16584082416) reports 2,764 compile-database source entries, zero unknown source classifications, 131 generated Unity amalgamation translation units, 67 Rust dependencies, zero undeclared Cargo license expressions, zero Cargo license-file review entries and one declared Cargo `license_file`. The Rust closure has no Glean/Gecko crates. The artifact explicitly warns that this is technical evidence, not a legal conclusion.

The 131 generated/review entries are Unity amalgamation translation units, not unexplained source files. Their underlying source closure is separately mapped to 713 unique Mozilla source files with SHA-256 values and zero unresolved includes. The two NSPR configuration headers previously counted as generated were confirmed to be checked-in Mozilla source stubs. The generated Intl outputs now have a 16-row per-input hash/license/notice manifest. One generated currency output remains an explicitly identified ISO-4217 rights-review item and is excluded from RAIN production source reuse; the feasibility build artifact is not approved for distribution.

The earlier 76 UNKNOWN/REVIEW count is superseded by Run #63. Its prior triage is retained below as historical context only:

| Source family | Count | Preliminary provenance / disposition |
|---|---:|---|
| `modules/zlib/src` | 26 | zlib license notice is present in the source family; retain the complete notice. |
| `js/src/irregexp/imported` and `js/src/irregexp/util` | 20 | Imported V8 regexp code; source headers identify the V8 BSD-style license. Preserve the V8 license and attribution. |
| `js/src/gdb` | 14 | Test-only source files without an explicit header in the inspected examples. Apply Mozilla's conservative default (MPL-2.0) unless public-domain test-code provenance is demonstrated. |
| `js/src/jsapi-tests` | 9 | Test-only source files without an explicit header in the inspected examples. Apply Mozilla's conservative default (MPL-2.0) unless public-domain test-code provenance is demonstrated. |
| Generated Intl data | 5 | Generator/input provenance still requires per-file mapping; CLDR-derived output must retain Unicode License V3 obligations where applicable. |
| `js/src/util/Unicode.cpp` | 1 | Explicit public-domain dedication in the generated source header. |
| `mfbt/ThreadSafety.h` | 1 | Imported WebRTC source; header points to the WebRTC BSD-style license and PATENTS notice. |
| **Total** | **76** | Preliminary triage only; not yet a closed source/license manifest. |

### 101.3 B1 decision

- B1's Firefox archive, Android frontend, engine subsystem, source-family, feature ownership and prototype-disposition research is complete to the documented representative-source scope.
- The HTML parser, WebRender/SWGL and SpiderMonkey target build evidence now exists on their exact tested commits.
- B1 is **not yet DONE** because the INSEE artifact still contains generated unity-source provenance and generated Intl input-license rows that have not been closed to the underlying source files. The current evidence must not be described as a complete legal/source-license closure.
- No Mozilla source has been imported into production RAIN code, and no third-party dependency adoption is approved by these research results.
- N4 (INSEE Android runtime) and N6 (SINGTO render/readback/PFD) remain later runtime feasibility gates. They must not be falsely recorded as B1 source-research failures or as passing because the build succeeded.

**Next B1 action:** produce an underlying-source license manifest for the 131 unity translation units, resolve the five generated Intl data inputs/generators, and re-run the N3 source/license audit so no unexplained source remains. Only then update B1 to DONE and submit the combined B1/B2 package for N9 review.


## 102. INSEE source provenance audit correction — 2026-12-12

### 102.1 Unity amalgamation source mapping

- RAIN audit-generator repair and Unity include resolver changes are on `feature/browser-native-feasibility`, commit `84cd48f3e896f9758e8f01f8f6350dbc74bc8c4d`.
- Native Engine Feasibility Run #53 succeeded; artifact 16579208450 was downloaded and inspected.
- The artifact maps 131 Unity translation units to 713 included Mozilla source files (713 unique source paths), with zero unresolved includes. Both Unity and source SHA-256 values are recorded in `insee-unity-source-provenance.tsv`.
- This closes the mechanical Unity-to-source mapping for the pinned Mozilla revision. License classification is still subject to the per-file evidence and generated-data residuals below.

### 102.2 NSPR build headers — corrected classification

`config/external/nspr/_pl_bld.h` and `_pr_bld.h` are checked-in Mozilla source stubs, not generated files in this build. Their comments explain that they replace headers formerly generated at build time. They are listed by `config/external/nspr/moz.build` as source headers and are classified as MPL-2.0 under Mozilla's source licensing policy. Remove the former assumption that two generated NSPR headers require generator provenance.

### 102.3 Generated Intl source provenance

Five generated Intl files are mapped to `make_intl_data.py`, their input sources and the applicable license evidence:
- `LocaleGenerated.cpp`: CLDR 48.2 / Unicode-3.0.
- `MeasureUnitGenerated.h`: Mozilla-sanctioned unit YAML / MPL-2.0.
- `NumberingSystemsGenerated.h`: ICU numbering-system resource and CLDR data / Unicode-3.0.
- `TimeZoneDataGenerated.h`: IANA tzdata 2026f and ICU / Unicode-3.0, with the TZ database public-domain notice also preserved.
- `CurrencyDataGenerated.h`: SIX Group ISO 4217 List One; redistribution license remains unresolved and is explicitly marked `ISO-4217-DATA/REVIEW`.

The manifest generator now writes `insee-generated-intl-provenance.tsv`, including generated-file hashes, generator path/hash, input references and license-file hashes. The latest audit build for commit `74b1889b47cfcaabdd273818f3c263f496e02afe` is Native Engine Feasibility Run #57 and remains in progress at the time of this entry.

### 102.4 Test and imported-source classification

- Test source classification now checks explicit source headers and ancestor license files first. Mozilla's conservative MPL-2.0 test-code default is applied only where no explicit license evidence exists and public-domain test provenance has not been demonstrated.
- The license parser recognizes the public-domain dedication used by `js/src/util/Unicode.cpp`.
- The inspected zlib family is covered by `modules/zlib/LICENSE`; imported V8 regexp sources by `js/src/irregexp/LICENSE.v8`; and WebRTC `mfbt/ThreadSafety.h` by the upstream BSD-style `LICENSE` plus `PATENTS` notice.

### 102.5 Current decision

- Unity include provenance: mechanically complete; Run #53 SUCCESS.
- NSPR source classification: corrected; no generator is required.
- Generated Intl: four source/license paths are identified; ISO 4217 currency data remains unresolved.
- Test/imported-source classification: corrected in the audit generator; Run #57 completed SUCCESS and its artifact was inspected (see §103).
- B1 remains DOING. Run #57 passed, but do not mark B1 DONE while ISO 4217 redistribution rights and complete per-input Intl provenance remain unresolved.
- N4 Android runtime, N6 render/readback/PFD and N9 final B1/B2 review remain separate gates.
- No Mozilla source was imported into production RAIN code. No changes were made to `main`, signing, updater or release workflows.


## 103. INSEE provenance CI result and B1 residual — 2026-12-12

- Native Engine Feasibility Run #57 (48895895629) completed SUCCESS on commit 74b1889b47cfcaabdd273818f3c263f496e02afe; artifact 16581141709 was inspected.
- Unity provenance: 131 translation units, 713 unique included sources, zero unresolved includes. The 131 generated wrappers remain marked GENERATED/REVIEW in the aggregate compile inventory, while their constituent sources are individually classified in the separate manifest.
- Generated Intl: five output rows are present; one SIX Group ISO 4217 currency-data row remains ISO-4217-DATA/REVIEW. The other four rows still need stronger per-input hash/license evidence because the generator consumes multiple inputs and some downloaded data inputs are not hashed in the artifact.
- NSPR headers are checked-in source stubs, not generated outputs. No NSPR generator task remains.
- B1 is still DOING. Run #57 success proves the audit pipeline ran successfully; it does not resolve the SIX redistribution question or establish complete license closure for every generated Intl input. The broader B1 full-system research acceptance also remains limited to the documented representative-source scope. Do not mark B1 DONE or start B6 based only on this CI result.


## 104. Generated Intl per-input provenance audit — 2026-12-12

- Added `tools/native/insee-jsapi-smoke/audit_generated_intl.py` to capture a SHA-256 and license/notice evidence row for each generated Intl input, including the pinned CLDR 48.2 and IANA tzdata 2026f archives and the downloaded SIX ISO 4217 XML.
- The audit regenerates Locale, Currency, TimeZone, MeasureUnit and NumberingSystems outputs from those exact inputs and compares output hashes. For the two generator modes that write fixed source paths, the script restores the original pinned generated file after comparison.
- Output-level classification for MeasureUnit, NumberingSystems and TimeZone is now `MULTI-SOURCE/NOTICE`; the per-input manifest is authoritative for their mixed origins. Currency remains `ISO-4217-DATA/REVIEW`.
- SIX data is excluded from RAIN source reuse and redistribution pending written permission. This is a conservative engineering disposition; it does not assert that SIX has granted a license.
- The workflow is configured to run this audit before the compile/dependency manifest is written.

**Gate status:** B1 remains DOING until the new Native Engine Feasibility run completes, its per-input artifact is inspected, all non-excluded generated outputs reproduce exactly, and the source/license inventory is reconciled. No B6 start is authorized by this documentation update. N4, N6 and N9 remain separate gates.


## 105. Run #63 artifact review and Intl reproduction correction — 2026-12-12

- Run #63 (`48900659012`) succeeded on `c0db9fe9fe33aa6221666e98828e37cfbd5e1fa3`; artifact `16584082416` was downloaded and inspected.
- ARM64 SpiderMonkey build and RAIN JSAPI embedder compile passed. Source inventory: 2,764 compiled entries, zero unknown source classifications, 131 generated wrappers in review; Cargo closure 67 dependencies with zero undeclared license entries; Unity mapping 713 unique sources and zero unresolved includes.
- Per-input Intl provenance produced 16 hashed records. MeasureUnit, NumberingSystems and TimeZoneData reproduced exactly.
- Locale initially mismatched because the script inferred CLDR 48 from ICU's major-version marker while the pinned output explicitly uses CLDR 48.2. The audit now passes CLDR version 48.2 explicitly.
- SIX currency XML remains excluded from source reuse and redistribution pending written rights; its generated output is marked excluded and is no longer falsely treated as a successful reproduction.
- Run #64 must verify the corrected audit. The compiled inventory still has one ISO-4217-DATA/REVIEW source entry, so B1 cannot be marked DONE until the binary redistribution impact has a defensible, tested disposition.

**B1 status: DOING. B6 remains blocked.**


## 106. B1 closure — Run #64 and final source disposition (2026-12-12)

**B1 status: DONE — research and source-reuse disposition closed.** This closes the B1 research phase only; it does not approve source import, binary distribution, production engine adoption, B2 architecture acceptance, N4/N6 runtime acceptance, N9 review or B6 implementation.

### Run #64 evidence

- Native Engine Feasibility Run `48902929671` completed SUCCESS on `feature/browser-native-feasibility`, tested commit `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`; artifact `16585726688` was downloaded and inspected.
- Android ARM64 SpiderMonkey build and RAIN-owned JSAPI embedder compile passed. This is build/compile evidence, not on-device runtime evidence.
- Compile inventory: 2,764 entries; zero unknown source classifications. The 131 generated Unity wrappers are build amalgamations, mapped to 713 unique underlying source files with SHA-256 provenance and zero unresolved includes. Their separate source-license distribution is 638 MPL-2.0, 40 Apache-2.0, 30 BSD, 1 BSL-1.0, 1 MIT, 2 Public-Domain and 1 Unicode-3.0.
- Cargo closure: 67 Rust dependencies; zero undeclared license expressions, zero license-file review entries, one declared license_file; no Glean/Gecko crates in the jsrust closure.
- Generated Intl provenance: 16 per-input records with hashes and license/notice evidence. The corrected CLDR 48.2 Locale output and IANA tzdata output reproduce exactly; the audit workflow enforces exact reproduction for every non-excluded generated output. Run #64 success confirms the corrected audit passed. The SIX currency input is explicitly excluded and is not counted as a successful reproduction.

### Final SIX ISO-4217 disposition

- `external/six-iso4217-list-one.xml` is classified `UNRESOLVED/REVIEW`; the audit records SHA-256 `33139b438657d1cee116ba737807ea71d19d6de4b90f799a09c56f0cc6a1b0ff` and the absence of a confirmed redistribution grant.
- Project decision: reject this dataset and its generated currency output for RAIN production source reuse and redistribution unless written permission is obtained or a separately researched, licensed replacement is approved. No silent substitution or currency-semantics change is authorized.
- The Run #64 feasibility artifact and its SpiderMonkey binary contain the upstream generated currency data and are evidence-only; do not ship, publish or redistribute them. A future production candidate must remove/replace the restricted data through an independently reviewed change and rerun build, functional and license checks.

### B1 completion checklist

- [x] Firefox archive/container inventory and Android frontend separation documented.
- [x] All 14 research-matrix subsystem areas covered with representative source/test references and official documentation.
- [x] Firefox capability ownership classified for RAIN and remaining unknowns explicitly recorded.
- [x] Candidate source families, dependency/build graphs and license/notice evidence reviewed to the selected representative scope.
- [x] Unity amalgamations traced to their underlying source files; generated Intl inputs hashed and audited.
- [x] Every remaining source-reuse issue has an explicit disposition; SIX ISO-4217 is rejected/excluded, not treated as licensed.
- [x] No decompiled Firefox source or product assets copied into RAIN; no production source import or dependency adoption approved.

### Gates that remain separate from B1

N4 (INSEE Android runtime/thread/GC/shutdown), N6 (SINGTO render/readback/PFD) and N9 (combined evidence review) remain separate gates. B2 architecture specification is DONE in §107; B1/B2 DONE do not mean the browser engine is production-ready and do not authorize B6.


## 107. B2 architecture specification closeout — 2026-12-12

**B2: DONE — architecture specification only.** Owner requested completion/review of B2. The final implementation specification and decision record are in docs/modules/browser/ARCHITECTURE.md §57.

### Deliverables completed

- Host/Product/Core/Renderer ownership and one isolated Renderer process per live top-level tab, including fail-closed process admission and recovery.
- Existing AIDL v1 and bounded PFD contract, message families, payload ceilings, descriptor lifecycle and frame validation rules. No protocol change.
- INSEE SpiderMonkey candidate architecture: process/runtime initialization, JS owner thread, JSContext/document realm lifecycle, RAIN task/microtask ownership, GC, cancellation, JNI boundary and shutdown sequence.
- SINGTO WebRender/SWGL architecture: RAIN-owned display-list producer, isolated render-thread ownership, software readback normalization and unchanged PFD delivery.
- HTML parser, DOM/WebIDL, CSS, layout/text and graphics source decisions with explicit KEEP/DEFER/REPLACE boundaries for B3/B4/B5 prototypes.
- Host-only network/TLS/credential broker, initial HTTP(S) GET/HEAD profile, origin policy, storage/private-profile and permission boundaries, credential-free Core module events.
- Native source/toolchain pins, current workflow evidence and remaining SDK/action reproducibility limitation.
- Compatibility profile, dependency/license policy, test matrix, performance measurement contract and explicit unmeasured budget status.
- Risks, unsupported capabilities and downstream verification gates are explicit; no numeric budget or runtime result was invented.

### Evidence and remaining gates

| Gate | Status | Evidence / remaining work |
|---|---|---|
| B1 research/source disposition | DONE | ENGINE_RESEARCH §49; Native Feasibility Run 48902929671; SIX ISO-4217 excluded from production reuse/distribution. |
| N3 INSEE ARM64 build + JSAPI compile | DONE — feasibility only | Run 48902929671, artifact 16585726688; no Android runtime pass. |
| N4 INSEE Android runtime | DOING — initial Termux smoke failed | Run #64 artifact `16585726688` was executed in Termux on the user's ARM64 Android device and terminated with SIGSEGV (exit 139) at first global/realm creation. No runtime pass. See §109; root-cause hypothesis remains unverified. Full thread/realm/task/GC/cancellation/shutdown/recovery acceptance remains open. |
| N5 SINGTO ARM64 build/feature closure | DONE — build only | Run 48867354212, artifact 16567210247; no final pixel/PFD proof. |
| N6 SINGTO render/readback/PFD | TODO | Render a real display list on Android ARM64 and pass normalized RGBA pixels through the existing PFD contract. |
| N7 HTML parser differential | DONE — test-only scope | Run 48874151382, artifact 16569467984; 8,896/8,896, zero failures/skips. |
| N8 B3/B4/B5 disposition | DONE — documentation gate | §96 KEEP/ADJUST/DEFER decisions; preserve all prototypes/tests. |
| N9 combined evidence review | BLOCKED | Wait for N4 and N6, then reconcile all evidence and submit final acceptance recommendation. |

### Scope and safety

- Documentation-only change on feature/browser-native-feasibility.
- No production code, source import, new dependency, Gradle/manifest/AIDL/PFD, Core contract, workflow/script, ABI, signing, updater, Release Workflow or APK change.
- main unchanged; existing PRs left open and untouched; no new PR opened; no merge, tag, Release or publication.
- B2 DONE does not authorize B6. Continue in dependency order: N4, then N6 (N5 already passed its build-only gate), then N9. Production B6 remains BLOCKED until N9 and explicit owner authorization.


## 108. N4 Android runtime — execution preparation (2026-12-12)

**N4 is DOING; the first Termux runtime smoke failed and no runtime pass is claimed.**

- Inspected the current N3 harness: it initializes SpiderMonkey, creates one JSContext, creates a global realm, initializes standard classes, evaluates a deterministic JavaScript expression, destroys the context and calls JS_ShutDown. The existing CI workflow compiles and packages this ARM64 executable but does not execute it on Android.
- Added `tools/native/insee-jsapi-smoke/run_on_device.sh` to validate one authorized `arm64-v8a` device (API 26+), transfer the executable and runtime libraries using ADB, execute the entry smoke and write a local device-result manifest.
- Added the exact invocation, device prerequisites and evidence boundary to `tools/native/insee-jsapi-smoke/README.md`.
- The ADB runner was not executed in the cloud session because no physical Android ARM64 ADB device was attached. A separate Termux execution was subsequently attempted by the owner and failed; see §109. A successful cross-compile is not substituted for runtime evidence.

### Remaining N4 acceptance

1. Run the entry smoke on a physical Android ARM64 device and preserve device/API/output evidence.
2. Extend and execute tests for JS owner-thread affinity, document-generation/realm replacement, task and Promise/microtask scheduling, GC pressure, cancellation/stale-callback rejection, exception recovery and orderly shutdown.
3. Verify isolated renderer process death/restart and ensure no partially destroyed JS runtime is reused.
4. Record target-device memory/CPU measurements and all pass/fail/skipped results. Do not claim numeric budgets until measured.

### Safety boundary

The current feasibility artifact contains excluded SIX ISO-4217 generated data and remains non-distributable test material. The runner does not install an APK, modify the RAIN app, import Mozilla source into production, change JNI/Gradle/manifest/AIDL/PFD, or alter any Release/Signing/Updater configuration. B6 remains BLOCKED pending N4/N6/N9 and separate authorization.


## 109. N4 Termux runtime smoke — failure recorded (2026-12-12)

**Status: DOING — entry smoke failed; no N4 runtime acceptance.**

### Exact test target

- Native Engine Feasibility Run: `48902929671` (Run #64).
- Artifact: `16585726688` (`rain-insee-arm64-feasibility.zip`).
- Tested RAIN commit: `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`.
- Device: physical Android 16, `arm64-v8a`, executed from Termux (not inside the RAIN app or isolated Renderer Service).
- Command: `bash ~/insee-n4/run_termux.sh ~/insee-n4/Rain/Rain/artifacts/insee-jsapi-smoke`.

### Observed failure

- Process terminated with `Segmentation fault`, exit code `139`; the harness log was empty.
- Logcat tombstone: `SIGSEGV / SEGV_MAPERR`, fault address `0x0`; top frames were `libmozjs-164a1.so + 0x16beba4`, `insee-jsapi-smoke + 0xe38`, then Android `libc (__libc_init+120)`.
- Address resolution maps the SpiderMonkey frame to `MOZ_CrashSequence` in `Assertions.h:266`, inlined from `JS_NewGlobalObject` at `jsapi.cpp:1878`.
- The exact harness source at the tested commit calls `JS_Init()`, creates `JSContext`, and proceeds to `JS_NewGlobalObject` without an intervening `JS::InitSelfHostedCode(cx)` call.

### Root-cause status and next action

- Missing `JS::InitSelfHostedCode(cx)` is a **hypothesis**, not a confirmed root cause or an approved patch.
- Before changing code, verify the required initialization sequence against the exact pinned Mozilla headers/source and inspect the harness's failure path. Then make the smallest evidence-backed correction on the authorized Browser work branch and rerun the same artifact-generation/build/runtime sequence.
- Do not claim N4 passed until the entry smoke succeeds and the broader owner-thread, realm/document-generation, task/microtask, GC, cancellation, exception-recovery, shutdown and process-recovery tests pass.
- This failure does not change B1/B2 closeout, N3 build-only status, N5 build-only status, N6 TODO, N9 BLOCKED or B6 BLOCKED.
- No code, Gradle, manifest, workflow, AIDL/PFD, Core, updater, signing, version, Release or main-branch change is made by this record.

## 112. Current native Browser branch scope audit — 2026-12-12

### 112.1 Branch lineage and complete path comparison

The current Browser work branch is `feature/browser-native-feasibility`. Compared with `integration/core-s1-s9`, GitHub reports:

- Status: ahead; 549 commits ahead, 0 behind.
- Merge base: `1c8115651981df68c10b7d2bb68b36bea884c8cd` (the selected Core integration base).
- Changed paths: 71.
- This comparison is the current native-branch inventory. The older 45-path `feature/browser-layout-renderer` snapshot is historical (§69).

### 112.2 Browser and native feasibility paths

The 71-path comparison contains the Browser implementation and its supporting evidence:

- B3–B5 production prototype paths: AIDL v1 contracts, isolated Renderer manifest/build configuration, HTML/DOM, CSS, layout/raster, IPC/session/frame transport, Host presenter and their tests.
- B1/N7 research-validation paths: pinned parser source preparation, test-only parser adapter, html5lib differential tests, source notices and dependency/license evidence.
- N3/N4/N5/N6 feasibility paths: native workflows, INSEE JSAPI harness and device runners, SINGTO WebRender/SWGL feature audit and smoke source, plus the SINGTO PFD instrumentation harness.
- Browser plan, architecture, research, source-reuse manifest and Browser handoff documentation.

### 112.3 Five out-of-phase change groups remain excluded

The current comparison still contains the five groups identified in §69. They are not accepted B0–B5 Browser deliverables and are deliberately not modified by this audit:

1. `.github/workflows/android-build.yml` — Android Build push-branch allow-list change.
2. `ModuleMessageBus.kt` and `ModuleMessageBusTest.kt` — Core queue limit/result/pruning behavior.
3. `DemoModules.kt` and three debug string resources — debug demo response for Core queue-full.
4. `docs/CORE_PLAN.md` — Core plan update.
5. `Html5VideoDetectionProbeTest.kt` — existing Android instrumentation test outside B3–B5.

Do not merge or accept these as Browser phase work without the separate owner disposition required by §69. This audit does not restore or retain them on the owner's behalf.

### 112.4 B0–B5 source-delta result

Compared with the exact accepted B5 code HEAD `3856245f434e4e08d34bbd5bf5d9f5e4cbf02517`, the native branch is 273 commits ahead, 0 behind, with 32 changed paths. The native-branch application source/test delta after B5 acceptance is limited to:

- `HtmlNode.kt` and `HtmlParserTest.kt`: additive namespace/template/document-mode model support and corresponding N7 DOM tests. The E0 `HtmlParser.kt` and `HtmlTokenizer.kt` remain the bounded B3 prototype.
- `SingtoPfdIntegrationTest.kt`: a new N6 test harness, not a passing N6 result.

The B4 exact acceptance test commit `4c6281388a3d18db9b7129889adb8e5bde430c46` contains 56 CSS `@Test` methods; the accepted B5 snapshot contains 57. The historical B4 count of 56 is correct for its own tested commit.

The separate audit branch `audit/browser-b0-b5-20261212` adds one test-only correction to `CssEngineTest.kt`: the malformed-CSS robustness test previously used `runCatching`, which swallowed every `Throwable` and could let unexpected programming errors pass. The audit branch now catches only the expected `CssParseException`; unexpected exceptions fail the test. `CssEngine.kt` production behavior is unchanged. This correction has not yet been run through CI.

Within the native-branch comparison, B4 `CssEngine.kt`, B5 `LayoutEngine.kt`, `RendererService.kt`, `RendererProcessManager.kt`, `RendererFrameTransport.kt`, `RendererFramePresenter.kt`, AIDL v1 contracts and existing B5 regression tests are unchanged.

### 112.5 Acceptance and change boundary

- B0 remains DONE for branch/gate setup and lineage only.
- B1 remains DONE for research and source disposition only; no source import or production dependency is approved.
- B2 remains DONE for architecture specification only.
- B3/B4/B5 remain DONE only for their exact accepted prototype commits and evidence.
- The later N7 DOM-model update has JVM and Android test-source compilation evidence, but no subsequent Android 16 instrumentation/install-launch rerun is recorded. Full Android regression of the later integrated branch is NOT VERIFIED.
- N4 remains DOING after the Termux SIGSEGV; N6 remains TODO; N9 and B6 remain BLOCKED.
- No Core, workflow, signing, updater, Release, APK publication, PR merge, tag, force-update or main-branch change is authorized by this audit.

