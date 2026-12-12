# RAIN Browser — Documentation Index and Status Authority

- Status: ACTIVE DOCUMENTATION INDEX
- Last reconciled: 2026-12-12
- Documentation branch: `docs/browser-documentation-realignment-20261212`
- Work/evidence branch: `feature/browser-native-feasibility`
- Implementation baseline: `feature/browser-layout-renderer` at the accepted B5 code HEAD recorded in `BROWSER_PLAN.md`
- Scope: Browser module and its Browser-specific native feasibility harness documentation only.

## 1. Binding project direction

RAIN is building a **RAIN-owned Browser Engine** for on-device Android execution. Firefox for Android is the reference used to study browser behavior, UI/UX, feature organization, architecture, subsystem boundaries, source families and test strategy.

The supplied `Firefox-Research-Full.zip` is a Firefox Android APK/decompilation snapshot. It is not a complete Mozilla native-engine source checkout. Its compiled native libraries do not become readable source by decompiling the APK, and decompiled output may be incomplete or inaccurate.

The active direction is therefore:

- Implement RAIN's own Browser product layer and Engine interfaces.
- Study Firefox behavior and architecture; cross-check native engine concepts against pinned official Mozilla source and public web standards.
- Do not embed GeckoView, complete Gecko/libxul, Fenix, Android WebView or another complete browser engine.
- Do not copy decompiled APK code, Firefox product assets, branding, icons, strings or layouts.
- An official Mozilla source component may be considered only as a separately reviewed candidate. A candidate, build artifact or source audit is **not** approval to import, ship or redistribute it. Require file-level provenance, license/notice, generator, dependency, security and integration review plus explicit owner approval before adoption.
- INSEE is the JavaScript Engine workstream. SINGTO is the Rendering Engine/backend workstream. WebRender is not a layout engine; SpiderMonkey is not a complete browser engine.
- RAIN owns the HTML/DOM, CSS/style, layout, browser event loop, Web APIs, networking/resource policy, origin/security integration and Android lifecycle contracts unless a later approved specification assigns a bounded component differently.

RAIN does not need to operate its own web server. Online pages connect to their normal origin servers through the Engine's controlled networking path.

## 2. Document authority and conflict rules

This index defines where each kind of Browser information belongs; it does not replace evidence.

1. **Latest explicit owner decision** controls product direction and approval boundaries.
2. **Exact repository commit, source diff, CI run/artifact and device logs** control what code exists and what has actually passed. A documentation statement cannot turn a failed or unrun test into a pass.
3. `BROWSER_PLAN.md` is the canonical Browser phase tracker and work-order history.
4. `ARCHITECTURE.md` is the canonical Engine architecture specification.
5. `ENGINE_RESEARCH.md` records Firefox archive research, source-family research and subsystem findings.
6. `SOURCE_REUSE_MANIFEST.md` records per-source provenance, license/notice and reuse disposition.
7. `docs/PROJECT_HANDOFF.md` is a continuation snapshot. Its Browser tables must agree with this index and `BROWSER_PLAN.md`; older dated logs remain historical evidence.
8. `RESEARCH.md` is historical GeckoView research only. It is not an active implementation specification.
9. Native harness README files explain how to reproduce bounded feasibility tests; they do not authorize production integration.

When an older dated section says DOING/TODO but a later closeout section records a verified result, the older statement remains as a historical checkpoint. The current tracker and its exact evidence reference govern the current status. If exact evidence contradicts the tracker, stop and reconcile; do not silently choose the more optimistic status.

## 3. Current Browser status — 2026-12-12

### Main phases

| Phase | Current status | Meaning / evidence boundary |
|---|---|---|
| B0 | DONE | Direction, project boundaries and work gate recorded. |
| B1 | DONE — research/disposition only | Firefox archive and representative subsystem research completed to the documented scope; candidate source families and residuals have explicit dispositions. No source import or production dependency is approved. See `ENGINE_RESEARCH.md` §49 and `BROWSER_PLAN.md` §106. |
| B2 | DONE — architecture specification only | Architecture and implementation/verification specification reviewed and recorded. This is a design closeout, not runtime proof or permission to begin production integration. See `ARCHITECTURE.md` §57 and `BROWSER_PLAN.md` §107. |
| B3 | DONE — prototype only | Isolated Renderer bootstrap/AIDL IPC and E0 parser/DOM proof of concept. Not a standards-complete HTML/DOM implementation. |
| B4 | DONE — prototype only | Initial RAIN CSS profile and test harness. Not Stylo or Firefox CSS parity. |
| B5 | DONE — first static-renderer prototype only | Bounded static HTML/CSS layout, software RGBA raster, PFD frame transport and Host Compose presentation. Not arbitrary-web rendering, complete CSS layout, WebRender integration or Firefox parity. Full acceptance belongs to exact B5 code HEAD/CI in `BROWSER_PLAN.md` §4/§66; subsequent N7 DOM-model changes have JVM/test-source evidence but no later Android 16 instrumentation rerun. Latest-branch Android regression is NOT VERIFIED. |
| B6 | BLOCKED | Production INSEE/DOM/event-loop integration waits for N4, N6 and N9 acceptance plus explicit owner authorization. |
| B7 | TODO | Networking, resource loader and web-platform APIs. |
| B8 | TODO | Storage, cookies, permissions and private-profile boundaries. |
| B9 | TODO | Process/Android integration, media and accessibility. |
| B10 | TODO | Standards compatibility, security, performance and product acceptance. |

### Native feasibility gates

| Gate | Current status | Verified boundary |
|---|---|---|
| N1 | DONE | Separate non-release native feasibility workflow design. |
| N2 | DONE | Toolchain pin/research recorded; reproducibility limitations remain explicit. |
| N3 — INSEE | DONE — build/compile only | SpiderMonkey Android ARM64 build and RAIN JSAPI embedder compile/link passed on Run `48902929671`, artifact `16585726688`, tested commit `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`. This is not Android runtime acceptance. |
| N4 — INSEE runtime | DOING — initial Termux smoke failed | The Termux execution of that artifact terminated with SIGSEGV (exit 139) while creating the first JS global/realm. No successful runtime result exists. Root cause remains under investigation; do not claim a pass or repeat the same unmodified artifact as a successful test. See `BROWSER_PLAN.md` §109 and the INSEE harness README. |
| N5 — SINGTO build | DONE — build/feature closure only | WebRender/SWGL ARM64 build and bounded feature/license graph passed on Run `48867354212`, artifact `16567210247`. No real frame render/readback acceptance. |
| N6 — SINGTO runtime | TODO | Android ARM64 display-list render, normalized RGBA readback and existing PFD round-trip have not passed. |
| N7 — HTML parser | DONE — test-only validation | Audited parser subset and adapter differential suite: 8,896 passed, 0 failed, 0 skipped on Run `48874151382`, artifact `16569467984`. Not production parser integration. |
| N8 | DONE — documentation gate | B3/B4/B5 prototype disposition documented; preserve accepted code and regression tests. |
| N9 | BLOCKED | Combined evidence review waits for N4 and N6, then explicit acceptance. |

## 4. B3–B5 prototype preservation rules

- Preserve the accepted B3 bootstrap/AIDL and its tests as a regression baseline.
- Preserve the accepted B4 CSS prototype and its tests as a scoped compatibility baseline.
- Preserve the accepted B5 layout/raster/PFD/Host Presenter implementation and all acceptance tests.
- The B5 repair/audit work documented in `BROWSER_PLAN.md` §§52–71 is part of the accepted prototype history; it does not authorize expansion into flex/grid/positioning, arbitrary web rendering or a production engine rewrite.
- Do not delete, silently replace or mislabel these prototypes. Any future KEEP/ADJUST/REPLACE decision must identify exact files, evidence, compatibility impact and tests.
- WebRender/SWGL may be evaluated as a rendering backend only after N6 proof; it does not replace the layout engine.
- No B6 production integration begins merely because B1/B2 or an individual native build gate is DONE.

## 4A. B0–B5 source audit snapshot — 2026-12-12

Comparison of the exact accepted B5 code HEAD `3856245f434e4e08d34bbd5bf5d9f5e4cbf02517` with `feature/browser-native-feasibility` records 273 commits ahead, 0 behind and 32 changed paths. The application-source/test delta after B5 acceptance is limited to:

The current native branch comparison against `integration/core-s1-s9` is 549 commits ahead, 0 behind, merge base `1c8115651981df68c10b7d2bb68b36bea884c8cd`, and 71 changed paths. `BROWSER_PLAN.md` §69 is the historical 45-path snapshot of the earlier `feature/browser-layout-renderer` branch; §112 is the current native-branch inventory.

- `HtmlNode.kt` and `HtmlParserTest.kt`: additive namespace/template/document-mode model support and matching DOM tests for N7 adapter readiness. The E0 `HtmlParser.kt` / `HtmlTokenizer.kt` implementation remains a bounded prototype.
- `SingtoPfdIntegrationTest.kt`: a new N6 instrumentation harness; it is not evidence of a completed N6 run.

The separate audit branch `audit/browser-b0-b5-20261212` adds one test-only correction in `CssEngineTest.kt`: malformed CSS may still be rejected with `CssParseException`, but unexpected exceptions are no longer swallowed by `runCatching`. `CssEngine.kt` production behavior is unchanged. This correction has not yet been run through CI.

Within the native-branch post-B5 comparison, `CssEngine.kt`, `LayoutEngine.kt`, `RendererService.kt`, `RendererProcessManager.kt`, `RendererFrameTransport.kt`, `RendererFramePresenter.kt`, the AIDL v1 contracts and their B5 regression tests are unchanged. This is a source-diff statement, not a new runtime acceptance claim.

B3/B4/B5 acceptance remains scoped to their exact successful commits and test runs. The later N7 DOM-model update has JVM and Android test-source compilation evidence, but the recorded N7 workflow does not execute Android 16 instrumentation or install/launch smoke. Do not describe the later integrated branch as having a fresh full B5 Android regression pass.

The five out-of-phase change groups itemized in `BROWSER_PLAN.md` §112.3 (Android Build workflow allow-list, Core Message Bus/test, debug demo/resources, `CORE_PLAN.md` and existing video probe test) remain excluded from B0–B5 Browser acceptance and are not changed by this audit.

## 5. Fixed Browser boundaries

- Keep Core thin and unchanged; Browser communicates with optional modules only through existing Core Contracts/Message Bus.
- Browser must not directly depend on Downloader, Player, Offline, Translate, TTS or future module implementations.
- Never send Cookie, Authorization, Token, Referer, request headers or credentials through Core messages.
- No telemetry, analytics, Glean, Nimbus, Adjust, Sentry, advertising ID or browsing-data exfiltration.
- No DRM bypass.
- Keep `arm64-v8a` as the current ABI constraint unless the owner changes it.
- Do not change updater, Keystore, signing certificate, Application ID, versionCode, Release Workflow, workflows or scripts without explicit approval.
- Do not change `main`, force-update/reset branches, merge PRs, create tags/releases, or publish APKs without explicit approval.
- No unreviewed source import or new production dependency. No Firefox ZIP/APK/decompiled source/product assets in the repository.

## 6. Browser document map

| Document | Role | Current treatment |
|---|---|---|
| [BROWSER_PLAN.md](../BROWSER_PLAN.md) | Canonical phase tracker, acceptance evidence and chronological work log | Active; current status in §4 and latest closeouts/gates. |
| [ARCHITECTURE.md](ARCHITECTURE.md) | RAIN Engine architecture specification | Active; B2 closeout in §57. |
| [ENGINE_RESEARCH.md](ENGINE_RESEARCH.md) | Firefox ZIP audit, subsystem research and source-family findings | Active; B1 scope and limitations explicit. |
| [SOURCE_REUSE_MANIFEST.md](SOURCE_REUSE_MANIFEST.md) | Source pin, provenance, licenses/notices and reuse decisions | Active; no source import/redistribution approval. |
| [RESEARCH.md](RESEARCH.md) | Earlier GeckoView option and historical Firefox feature inventory | Historical / superseded; do not use as current architecture. |
| [INSEE harness README](../../../tools/native/insee-jsapi-smoke/README.md) | INSEE build/device/Termux feasibility instructions and N4 result | Active test-harness documentation only. |
| [Project handoff](../../PROJECT_HANDOFF.md) | Repository continuation snapshot with Browser status | Snapshot; reconcile with this index before resuming. |

## 7. Required update procedure

After every Browser task:

1. Verify the exact branch and HEAD before editing.
2. Update the relevant technical document and `BROWSER_PLAN.md` current tracker/attempt log.
3. Update this index and the Browser section of `docs/PROJECT_HANDOFF.md` when status/evidence changes.
4. Record exact tested commit, workflow run ID, artifact, passed/failed/skipped counts and device logs. Keep build, compile, runtime and production acceptance distinct.
5. Re-fetch changed files from GitHub and verify their contents and commit SHA.
6. Do not update unrelated Core, Downloader, Player, release or global project documents as part of a Browser-only task.

## 8. Current immediate blockers

1. Investigate the N4 Termux SIGSEGV at the first SpiderMonkey global/realm creation. The suspected missing initialization call is a hypothesis only until checked against the exact pinned headers/source and verified by a new build/run.
2. Complete N4 Android runtime acceptance only after the entry smoke is corrected; then add thread, realm/document-generation, task/microtask, GC, cancellation, exception recovery and shutdown/recovery coverage.
3. Complete N6 Android render/readback/PFD proof with explicit row orientation, channel order, alpha, stride, viewport and frame-sequence checks.
4. Reconcile N4/N6 artifacts and the current source/license manifest before N9.
5. Keep B6 blocked until N9 passes and the owner explicitly authorizes production integration.
6. N6 has a prepared Android instrumentation harness, but its input-path handoff is incomplete: the Rust smoke defaults to `/data/local/tmp/singto-frame.rgba`, while `SingtoPfdIntegrationTest` reads `singto-frame.rgba` from the app external-files directory. The current SINGTO workflow only builds/uploads the executable; it does not run it on Android, stage the file, or execute that instrumentation test. N6 remains TODO.
