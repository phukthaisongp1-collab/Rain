# RAIN Browser Engine — Architecture Specification

- Document: `docs/modules/browser/ARCHITECTURE.md`
- Status: B2 architecture specification DONE as recorded in §57 (2026-12-12). This closes design only. N3 is build/compile-only DONE; N4 is DOING after the initial Termux smoke failed with SIGSEGV (see `BROWSER_PLAN.md` §109); N5 is build-only DONE; N6 remains TODO; N9 and B6 remain BLOCKED. B3/B4/B5 remain scoped prototypes.
- Owner decision: 2026-12-10 — RAIN will build its own Browser Engine. Individually reviewed official Mozilla source components may be evaluated as candidates, but no blanket source import or production dependency is approved; no GeckoView or whole-Gecko embedding.
- Documentation index/status authority: `README.md`.
- Related research: `ENGINE_RESEARCH.md` and `SOURCE_REUSE_MANIFEST.md`.
- Current B3–B5 code is limited to the accepted bootstrap, custom E0/CSS profiles and first static-renderer prototype. No Mozilla source has been imported; these are not claims of Firefox parity.

Current-status note (2026-12-12): B2 current architecture decisions and closure are governed by §57, which supersedes open-gate/status wording in §§18, 30 and 56A.5–56A.7. N4/N6/N9 are downstream feasibility/acceptance gates, not reasons to keep the architecture specification in DOING. The first N4 Termux smoke failed at global/realm creation; see `BROWSER_PLAN.md` §109. No native source import, production dependency, JNI/FFI integration or build configuration change is authorized by B2 closure. The document index at `README.md` defines the current Browser document map and conflict rules.

## 1. Objective

Build a RAIN-owned, on-device web engine for Android. It must progressively support modern websites by implementing the web platform's core subsystems: networking, HTML, DOM, CSS, layout, JavaScript, rendering, storage, security and platform integration.

The Engine runs locally on the device. It does not require a RAIN-operated server. When a user opens an online website, the Engine connects directly to that website's origin servers to fetch documents and resources.

The long-term product target is broad Firefox-like capability and behavior, but no parity claim is valid until measured against documented feature and standards tests.

## 2. Non-negotiable boundaries

1. RAIN owns its implementation, architecture, APIs, UI and visual identity.
2. Do not use decompiled APK code or copy Firefox product/UI assets, branding, icons, strings or other product assets. Under the owner's decision recorded in §51, official Mozilla source files/components may be evaluated as individual candidates. Copying/adapting any candidate requires completed source-level technical, provenance, license, dependency and security review plus explicit approval for that component; B1/B2 closeout alone is not source-import approval.
3. Use Firefox source and documentation as implementation evidence and public web standards as interoperability requirements. Record source pins, file-level licenses, generators, dependency closure and required notices for every reused component.
4. Do not embed GeckoView, complete Gecko/libxul, the complete Fenix application, Android WebView or another complete browser engine. SpiderMonkey is a JavaScript engine component, not a complete browser; it is an INSEE feasibility candidate under §51, not an approved production dependency. WebRender/SWGL are SINGTO backend candidates, not a complete layout engine.
5. Do not add external engine-defining libraries without a documented technical/license/security review and explicit owner approval.
6. Keep the Browser Engine behind RAIN-owned interfaces so the Browser UI and other modules do not depend on internal engine classes.
7. Core remains unchanged. Browser integrates only through existing Core Contracts and Message Bus.
8. No telemetry, analytics, Glean, Nimbus, Adjust, Sentry, advertising ID, or user browsing-data exfiltration.
9. Do not pass Cookie, Authorization, Token, Referer, request headers or credentials through Core messages.
10. Preserve all project constraints: no updater, Keystore, signing certificate, Application ID, Release Workflow, workflow/script, versionCode or main-branch changes without explicit owner approval; no PR merge, tag, Release or candidate APK without approval.

## 3. High-level layers

```text
RAIN Android App
└── Browser Product Layer
    ├── Browser UI / UX
    ├── Tabs, navigation, history, bookmarks, settings
    ├── Browser State / actions / reducers
    └── Browser-to-Engine Adapter (RAIN-owned API)
        └── RAIN Browser Engine
            ├── Engine Runtime / Scheduler
            ├── Networking and Resource Loader
            ├── HTML Parser
            ├── DOM and Web Platform APIs
            ├── CSS Parser / Cascade / Style Resolver
            ├── Layout Engine
            ├── Paint / Raster / Compositor
            ├── JavaScript Runtime
            ├── Storage and Cache
            ├── Security / Origin / Isolation
            ├── Media and Image Integration
            └── Platform Adapter (Android)
    
Core Contracts / Message Bus
└── Typed, minimal, credential-free events to optional RAIN modules
    ├── Downloader
    ├── Player
    ├── Offline
    ├── Translate
    ├── TTS
    └── Future modules
```

The logical layers are split across two Android process domains as specified in §§13 and 20–30: Browser Host/Core in the primary app process and one isolated Renderer process per live top-level tab.

## 4. Engine subsystem responsibilities

### 4.1 Engine Runtime and Scheduler
- Own page/document lifecycle, task scheduling and coordination between subsystems.
- Define the event loop and task/microtask ordering required by web behavior.
- Coordinate cancellation, navigation replacement, timeouts and resource cleanup.
- Avoid blocking Android's UI thread.
- Define deterministic shutdown and crash recovery behavior.

### 4.2 Networking and Resource Loader
- Parse and normalize URLs.
- Resolve and fetch HTTP(S) resources, redirects and response metadata.
- Define DNS, TLS certificate validation, HTTP protocol support, cache, connection reuse and request scheduling.
- Enforce same-origin/CORS/CSP-related boundaries at the correct layers.
- Separate ordinary page subresources from user-initiated download handoff.
- Do not route ordinary web traffic through a RAIN server.

### 4.3 HTML Parser
- Implement encoding detection and byte-to-character handling.
- Tokenize markup and construct the DOM tree using defined parsing rules.
- Support streaming/incremental input and malformed-markup recovery.
- Provide parser tests and fuzzing before broad website claims.

### 4.4 DOM and Web Platform API layer
- Own Document, Node, Element, Text, attributes, tree mutation and event dispatch.
- Define object lifetime, references, mutation observation and script-visible behavior.
- Implement WebIDL-like bindings or a documented equivalent for exposed web APIs.
- Avoid exposing Android internals directly to web content.

### 4.5 CSS and Style System
- Tokenize and parse stylesheets and inline declarations.
- Implement selector matching, cascade order, inheritance, computed values and invalidation.
- Support media queries and viewport-dependent style changes.
- Keep parsing, style resolution and layout as separate testable stages.

### 4.6 Layout Engine
- Transform DOM plus computed styles into a layout tree.
- Start with a deliberately scoped set of formatting behaviors, then expand from compatibility evidence.
- Research block/inline formatting, replaced elements, tables, flexbox, grid, positioned elements, fragmentation, text shaping and reflow.
- Handle viewport changes, zoom, scrollable overflow and dynamic DOM changes.

### 4.7 Paint, Raster and Compositor
- Convert layout output into a display list or equivalent retained representation.
- Paint backgrounds, borders, text, images, transforms, clipping and stacking contexts.
- Define invalidation, partial repaint, layers, GPU integration and frame scheduling.
- Use Android surfaces only through a platform adapter; do not let Android UI types leak into engine core.

### 4.8 JavaScript Runtime
- INSEE is the RAIN-owned JavaScript Engine component. SpiderMonkey public JSAPI is the first evaluated INSEE feasibility candidate under §51; it is not an approved production dependency or source import.
- RAIN owns the embedder adapter, DOM/WebIDL bindings, browser host hooks, HTML event loop, Web APIs, origin/security integration and page lifecycle.
- B1 must audit the complete selected SpiderMonkey source/build/dependency/license closure. B2 must accept Android aarch64 toolchain, JNI boundary, runtime/thread ownership, GC limits, microtask integration, memory/CPU/APK budgets and telemetry-free configuration.
- JIT and WebAssembly remain capability choices to be proven against the selected source build and resource budgets; do not assume they are either included or excluded before B2 acceptance.

### 4.9 Storage
- Define cookies, HTTP cache, local storage, session storage, IndexedDB and Cache API as separate concerns.
- Enforce origin partitioning, private-mode separation, quota and explicit user deletion.
- Keep page storage separate from RAIN's Offline module, which owns saved-page capture and retention.

### 4.10 Security and Isolation
- Treat every website and script as untrusted input.
- Research origin/principal model, process isolation, sandboxing, CORS, CSP, TLS, certificate errors, permission prompts and safe IPC.
- Renderer runs in an Android isolated service process per live top-level tab; lifecycle, resource pressure and process-death recovery are specified in §§20–30.
- Do not expose filesystem, app secrets, credentials or privileged Android APIs to page scripts.
- Security architecture is a blocker before loading arbitrary public websites beyond controlled test fixtures.

### 4.11 Media, images, fonts and accessibility
- Define resource decoding and rendering boundaries.
- Browser detects media and publishes safe context events; Player owns playback lifecycle and UI.
- Downloader owns downloads; Offline owns saved content.
- Research image formats, font fallback, shaping, Unicode, Thai line breaking, bidirectional text, accessibility tree and Android accessibility integration.

## 5. RAIN-owned interfaces and module boundaries

The stable Kotlin-facing API and versioned IPC schema are specified in §§20–23. The intended product boundary is:

- Browser Product -> Engine API: create/close page, navigate, stop/reload, viewport updates, input dispatch, lifecycle changes and state snapshots.
- Engine -> Browser Product: navigation state, title, progress, document readiness, render surface/frame, permission requests, crash state and safe resource/media events.
- Browser -> Core Message Bus: publish minimal typed events only when a module capability is available or when the bus safely accepts events with no receiver.
- Engine internals never import Downloader, Player, Offline, Translate, TTS or future module implementation classes.

No raw HTTP headers, Cookie, Authorization, Token or Referer may be included in public inter-module messages.

## 6. Provisional package/component map

This is a logical package map. It does not authorize new Gradle modules or source files; the current repository remains a single Gradle :app module.

```text
browser/
  product/
    ui/
    tabs/
    navigation/
    history/
    bookmarks/
    settings/
    state/
  engine-api/
  engine-runtime/
  engine-network/
  engine-html/
  engine-dom/
  engine-css/
  engine-layout/
  engine-graphics/
  engine-script/
  engine-storage/
  engine-security/
  engine-media/
  platform-android/
  integration-core/
  test/
    unit/
    parser/
    layout/
    web-platform/
    security/
    compatibility/
```

Kotlin/JVM 17 + Android SDK remains the established Host/Product/Core baseline. It is no longer a universal Engine implementation-language decision: SpiderMonkey (C/C++) and WebRender/SWGL (Rust/C/C++) are source candidates under §51. Their NDK/Rust/Cargo/JNI/FFI toolchains and dependencies are not yet approved; B1/B2 must complete the source audit and revised architecture, followed by explicit owner acceptance before any build/configuration or source import.

## 7. Current development sequence after the selective-source decision

The original B3–B5 Kotlin implementations are accepted as scoped prototypes. The current critical path is:

1. Complete the pinned Mozilla source-family, generator, license and dependency audit in `SOURCE_REUSE_MANIFEST.md`.
2. Finalize the B2 Host/Renderer/native architecture proposal, including SpiderMonkey lifecycle, WebRender/SWGL render/readback and the unchanged PFD boundary.
3. Obtain owner acceptance for any NDK, Rust/Cargo, JNI/FFI, native dependencies or source imports before changing build configuration.
4. Run a reproducible Android arm64 feasibility build for the selected candidate(s), then prove pixel readback and PFD compatibility.
5. Record B3/B4/B5 prototype dispositions with differential/regression evidence: retain, adapt, replace or defer. Do not delete accepted prototypes.
6. Only after B1/B2 are closed and accepted may B6 production INSEE/DOM/event-loop integration begin.

No source import, native dependency, build workflow or IPC/PFD contract change is implied by this sequence.


## 8. Test strategy

- Unit tests for tokenizers, parsers, selectors, style cascade, DOM, URL parsing and state transitions.
- Golden/reference tests for layout and rendering.
- Web-platform tests where licensing and harness requirements are satisfied.
- Differential behavior tests against documented standards and controlled Firefox observations; do not use Firefox source code as expected-output implementation.
- Fuzzing for HTML/CSS/URL parsers and script/runtime boundaries.
- Security tests for origin isolation, CORS, CSP, permission denial, navigation and process separation.
- Performance and memory benchmarks on the target Android device class.
- Regression tests for crashes, cancellation, navigation races, lifecycle and process death.
- CI must remain on the project's approved free-only configuration; no workflow/script edits without owner approval.

## 9. Open decisions for B2

Historical B2 revision 1.0 decisions: Kotlin/JVM 17 + Android SDK as the initial universal Engine baseline and independently authored E0–E4 components. The owner-approved selective-source decision in §51 supersedes those assumptions for Engine subsystems. The following boundaries remain active unless separately amended: isolated service per top-level tab; host-brokered privileged access; platform TLS validation; bounded PFD raw-pixel frames; no renderer-owned Surface/GPU handles; measurement-based budgets; layered unit/property/fuzz/golden/WPT/security/device testing. Exact source components, native toolchains and feature deferrals remain open B1/B2 decisions.

## 10. Current status

- Historical snapshot (2026-12-11): the original B2 baseline was accepted and the source-reuse revision was then reopened. Superseded by the B2 closure in §57.
- No GeckoView, complete Gecko/libxul or complete browser-engine dependency has been added. SpiderMonkey and WebRender/SWGL remain source candidates; no Mozilla source has been imported.
- B3–B5 prototypes exist and passed their scoped CI gates; they are not the final Firefox-aligned Engine implementation.
- Historical snapshot (2026-12-11): B1/B2 were still DOING at that checkpoint. Current B1/B2 status is governed by §57; production source integration remains blocked by N4/N6/N9 and separate authorization.
- Firefox archive and pinned-source research are tracked in `ENGINE_RESEARCH.md`.


## 11. B2 implementation baseline (verified against the current repository)

The following are repository facts, not new approvals:

- Gradle includes only `:app`; the current project is a single Gradle application module.
- The current Android build uses Kotlin 2.2.10, JVM toolchain 17, AGP 9.5.2, compileSdk/targetSdk/minSdk 36.
- The fixed Core technology baseline is Kotlin, Jetpack Compose, Gradle, Hilt, Coroutines/Flow, Room, DataStore, JUnit, AndroidX Test and GitHub Actions.
- The current manifest declares `.browser.engine.renderer.RendererService` with `android:process=":renderer"`, `android:isolatedProcess="true"` and `android:exported="false"`. The service is bound through `Context.bindIsolatedService` using a unique instance name for each Renderer session.
- The current project already contains dependencies such as AndroidX WebKit, OkHttp and Media3. Their presence in the app does not approve using them as the RAIN Engine, nor does it approve new versions or new dependencies.
- Existing ABI constraint remains arm64-v8a. Do not change it in Browser work.

No Gradle, manifest, dependency, source-code or workflow changes are made by this architecture document.

## 12. Historical language/toolchain proposal — superseded by the selective-source decision

The 2026-12-09 Kotlin-only Engine proposal is retained as historical decision evidence. It remains valid for the Browser Host, Product, Core integration and current B3–B5 Kotlin prototypes, but it is not the final Engine implementation-language decision after the owner's 2026-12-10 selective Mozilla source-reuse approval.

Current candidate architecture is recorded in §56:
- SpiderMonkey is the preferred INSEE source candidate and requires a reviewed C/C++ + Mozilla build-system/Rust support closure.
- WebRender + SWGL is the preferred SINGTO backend candidate and requires a reviewed Rust/Cargo + C/C++ shader-build closure.
- The current app remains a single Gradle `:app` module with Kotlin/JVM 17 for Host/Product/Core. No NDK, Rust/Cargo, JNI/FFI, native dependency or source import has been added.
- This supersession is not permission to modify Gradle, native build files, CI workflows or ABI. The owner must accept the completed B1/B2 specification before those changes.


## 13. Process, thread and content-isolation model

### 13.1 Resolved Core constraint

The original Core baseline is one app process. The owner approved a narrow exception for Browser Renderer only: Browser Host/Core remain in the primary process and each live top-level tab receives its own Android isolated service process. This is not a general multi-process Core framework. Android documents that an isolated service runs in a special process with no permissions of its own; a renderer thread or coroutine is not a substitute for this OS process boundary.

### 13.2 Approved target topology

```text
RAIN app / Browser host process (privileged app process)
  Browser UI + tabs + navigation state
  Engine Broker / lifecycle coordinator
  Network Broker (DNS/TLS/HTTP, redirects, policy, credentials)
  Profile & Storage Broker (origin-scoped persistence, private profile)
  Permission broker + download/media/offline module adapters
                |
       narrow, versioned IPC
       bounded messages + streamed payload handles
                |
Android isolated renderer service process (untrusted-content side)
  RAIN Engine Runtime / per-page scheduler
  HTML + DOM + CSS + layout
  JavaScript runtime (when implemented)
  Paint/raster command generation
  no direct filesystem, app-secret, credential or unrestricted network access
```

Owner decision recorded 2026-12-09: use an Android isolated renderer service for untrusted web content, with Browser Host/Core in the primary app process. This is a narrow Browser-only exception to the original one-process baseline, not a general multi-process Core framework. The approved isolation granularity and service binding model are specified in §20.

### 13.3 Responsibilities and security boundary

- Browser host is the privileged broker. It owns app permissions, navigation authority, profile selection, persistent storage, network sockets and user prompts.
- Renderer receives only the document/resource bytes and capability-scoped inputs required to render. It does not receive cookies, Authorization values, tokens, raw request headers, app secrets, filesystem paths or direct access to privileged Android APIs.
- Renderer requests a resource by a typed request intent (URL, resource category, initiator origin, request mode and a navigation/document sequence). The broker independently validates policy and attaches eligible credentials internally. Renderer never chooses or receives credential values.
- The broker enforces redirect policy, TLS certificate validation, origin checks, CORS/CSP enforcement points and permission policy. The exact split of standards enforcement must be specified and tested before public-site support.
- IPC messages are versioned, size-bounded, validated as untrusted input and reject unknown enum values, stale document IDs, replayed sequence IDs and invalid state transitions.
- Large HTML/media/image payloads must use bounded streaming or OS-managed file-descriptor/shared-memory handles rather than unbounded Binder transaction bodies. The renderer cannot turn a handle into arbitrary filesystem access.
- Renderer crash/restart must invalidate the old document generation and discard late messages; the Browser host must remain alive and recover the tab to a safe error/reload state.
- Private browsing uses a separate ephemeral profile context and must not write persistent website state. The owner-approved Offline retention policy remains separate and unchanged.

### 13.4 Thread model inside each process

- Android main thread: Browser UI only; never parse, execute scripts, perform network I/O or run layout.
- Engine coordinator: owns page lifecycle and document-generation changes.
- Per-document event loop: deterministic task queue and microtask checkpoints; single-writer access to DOM/document state.
- Worker pool: bounded CPU tasks such as decoding and independent parsing work; workers return immutable results and cannot mutate DOM directly.
- Network I/O: broker-owned asynchronous operations with cancellation tied to navigation/document generation.
- Raster/composition: off-main-thread work; presentation is handed to the Android surface adapter.
- Shutdown: stop accepting work, cancel network/worker jobs, drain or reject queued IPC, release surfaces and per-document resources deterministically.

### 13.5 Required gate

The owner has approved the isolated-renderer direction. The detailed contracts and implementation sequence are now specified in §§20–30. Production implementation remains gated on owner acceptance of this specification and a separately scoped implementation task. Do not claim that a thread, coroutine or Kotlin object boundary is a security sandbox. Do not expose arbitrary public websites as a production feature until the relevant compatibility and security gates pass.

## 14. Engine subsystem contracts and data flow

1. Browser Product calls a stable RAIN-owned Engine API: create page, navigate, stop, reload, close, resize viewport, dispatch user input, visibility/lifecycle update and request a safe state snapshot.
2. Engine emits typed events: navigation committed/failed, title, progress, document lifecycle, visual frame available, permission request, crash and safe resource/media discovery.
3. Each event includes page ID, document generation and monotonic sequence. Stale generations are ignored.
4. Engine internals do not import Browser UI, Compose, Downloader, Player, Offline, Translate, TTS or Core implementation classes.
5. Browser-to-module integration remains through existing Core Contracts/Message Bus only. Optional receivers may be absent or disabled without crashing Browser.
6. Inter-module events contain only the minimum safe context. Cookie, Authorization, Token, Referer, raw request headers and credentials are prohibited.
7. Downloader owns file transfer initiated by a user action; Player owns playback; Offline owns saved-page capture and retention; Translate and TTS own their respective operations. Engine only detects and emits safe capability intents.

## 15. Initial compatibility profile and delivery gates

The long-term objective remains broad web compatibility, but implementation and claims must be incremental. E0 is a local-fixture-only parser milestone; it does not enable network navigation, script execution or persistent website storage.

| Profile | Scope | Explicit exclusions | Acceptance evidence |
|---|---|---|---|
| E0 — parser fixtures | Deterministic HTML byte decoding, tokenizer/tree-builder subset, DOM tree operations on local fixtures | No arbitrary network pages, no JavaScript, no persistent website storage | Parser/unit/property/fuzz tests and DOM invariants |
| E1 — static document | Basic semantic HTML, links, headings, paragraphs, lists, images from controlled fixtures; limited block/inline CSS and text layout | No script execution, no forms with side effects, no cross-origin subresources, no claim of modern-site compatibility | DOM/style/layout golden tests; malformed-input and lifecycle tests |
| E2 — controlled network documents | HTTP(S) navigation and brokered subresources under explicit origin/TLS policy | No unrestricted active content until isolation and script security gates pass | TLS/redirect/origin tests, network cancellation tests, security tests |
| E3 — active content | RAIN-owned JavaScript interpreter, DOM events, timers/promises/microtasks and selected Web APIs | JIT/WASM and unsupported APIs remain deferred unless separately justified | Runtime conformance subset, fuzzing, security and resource-limit tests |
| E4 — compatibility expansion | CSS/layout/media/storage/accessibility and broader standards support | No parity claim without feature-level evidence | Selected WPT/reftest/golden suites, device benchmarks and regression evidence |

E0/E1 are engineering milestones, not a claim that RAIN is ready to browse arbitrary public websites. The order may be adjusted only with documented dependency and security evidence.

E0 implementation boundary for B3 (first proof-of-concept slice):
- Byte decoding: UTF-8 by default, UTF-8 BOM, UTF-16LE BOM and UTF-16BE BOM; malformed byte sequences use replacement characters. HTML meta-charset sniffing and legacy encodings are deferred.
- Token subset: doctype, comments, start/end tags, text, quoted/unquoted attributes, duplicate-attribute first-wins behavior, common named references plus decimal/hex numeric references, and raw-text/RCDATA handling for script/style/title/textarea. This is a deliberately bounded subset, not the complete WHATWG tokenizer state machine.
- Tree-builder subset: implicit html/head/body, void elements, basic p/li/dt/dd/option/heading closure and malformed end-tag recovery. Table foster parenting, adoption-agency formatting recovery, templates, foreign SVG/MathML, scripting-enabled parser behavior and full insertion-mode conformance are deferred.
- DOM proof: document/element/text/comment/doctype nodes, parent/child relationships, append/remove, cycle prevention, attributes and textContent. It is not a complete WHATWG DOM or WebIDL implementation.
- Initial defensive limits: 1 MiB input, 100,000 tokens, 100,000 DOM nodes, depth 256, 128 attributes per element, 256-character names and 16,384-character attribute values. These are provisional engineering caps, not measured device budgets.
- Tests include deterministic unit fixtures and a seeded malformed-input corpus. Passing source tests still requires an actual Gradle test run before the E0 gate can be closed.



## 16. Networking, storage, rendering and script boundaries

### Networking
- Network access is brokered by the privileged host. The renderer cannot open arbitrary sockets.
- Initial network adapter should use Android platform networking APIs and platform TLS validation while the transport abstraction remains replaceable.
- HTTP protocol negotiation, cache semantics, cookie policy, redirects, proxy behavior, certificate errors, DNS policy and request prioritization remain explicit conformance items; do not claim HTTP/2 or HTTP/3 until verified.
- Cleartext HTTP remains disabled by the current manifest policy unless a separately reviewed exception is approved.
- No RAIN-operated server is required; page origins are contacted directly by the device's network broker.

### Storage
- Browser product history/bookmarks and settings remain separate from website-origin storage.
- Room is the candidate for structured Browser product records; DataStore is the candidate for Browser preferences. Actual schemas and ownership must be designed in the relevant implementation phase.
- Cookies, localStorage, sessionStorage, IndexedDB and Cache API are distinct web-platform stores partitioned by profile and origin. Do not collapse them into history/bookmarks or the Offline module.
- Private profile data is ephemeral and must be destroyed when the private session ends, subject to a verified deletion contract.
- Website data deletion must report completion only after relevant stores and in-flight operations have completed.
- No automatic deletion of Offline downloads/saved pages; the existing owner-approved explicit-delete policy remains in force.

### Rendering and fonts
- Engine owns DOM-to-style-to-layout-to-display-list semantics. Android platform graphics are an output adapter, not the layout engine.
- Start with deterministic software/reference rendering for tests; later select the Android presentation/raster path using measured performance and correctness.
- Keep layout coordinates, CSS pixels, device scale, viewport and zoom transformations explicit.
- Thai shaping, line breaking, fallback fonts, bidirectional text, emoji and accessibility semantics require dedicated tests before broad support claims.

### JavaScript
- INSEE's first source candidate is SpiderMonkey public JSAPI under the selective-source approval in §51; it is not yet imported or build-approved.
- Do not build a second independent interpreter in parallel unless B2 evidence demonstrates a requirement that SpiderMonkey cannot meet.
- RAIN must implement and test its own DOM/WebIDL/browser bindings, event loop, Web APIs, security principals and lifecycle adapter around the selected runtime.
- Define execution limits, cancellation, exception propagation, GC/memory ceilings, microtask ordering and JIT/WASM policy in the revised B2 specification.
- Active content remains gated on an approved renderer isolation model and demonstrated resource limits.

## 17. Performance, memory and size budgets

Numeric budgets are not invented before a reproducible native feasibility build and target-device baseline exist.

B2 measurement contract:
- Measure the current Kotlin prototype separately from each native candidate.
- Record baseline app idle memory, isolated Renderer idle memory, one static page, multiple tabs, image-heavy page, script-heavy fixture, navigation churn and background/foreground transitions.
- Record P50/P95 parse/style/layout/raster durations, frame time, JS execution and GC pause, CPU time, peak/steady memory, crash rate, APK delta, native-library delta and clean build duration.
- For WebRender/SWGL, separately measure scene-build, render-thread, software raster and framebuffer readback cost.
- Every budget must identify device model, Android build/API, page fixture, warm/cold state, sample count and measurement method.
- Measure on the owner's target arm64 Android device and a reproducible emulator/CI environment where possible.
- The earlier Kotlin-only expectation of zero native-library delta is historical and is no longer an applicable assumption for the selective-source proposal. No native size or performance claim exists until measured.


## 18. Test strategy, dependencies and current B2 acceptance

### Test layers
- Unit/property tests: URL normalization, encoding, tokenizer, tree builder, DOM mutation, selector matching, cascade, event ordering, cancellation and state transitions.
- Fuzz tests: malformed HTML/CSS/URL, deeply nested structures, huge attributes, invalid encodings, IPC payloads and parser/runtime resource exhaustion.
- Golden tests: DOM snapshots, computed styles, layout geometry, Thai text wrapping, display lists and rendered pixels.
- Standards tests: selected public Web Platform Tests and ECMAScript conformance cases after reviewing harness/license compatibility. Report pass/fail/skip separately.
- Security tests: origin separation, redirect downgrade, CORS/CSP, credential non-disclosure, IPC validation, private profile separation, renderer death and stale-message rejection.
- Android integration tests: service lifecycle, rotation/background/foreground, memory pressure, process death and recovery.
- Native feasibility tests: SpiderMonkey init/context/thread lifecycle; JS cancellation/microtasks; WebRender/SWGL software frame readback; pixel orientation/channel/alpha/stride; PFD generation/sequence/viewport validation.
- Performance tests: repeatable target-device benchmarks with the measurements in §17.

### Dependency and license policy
- Kotlin/JVM 17 + Android SDK remains the Host/Product/Core baseline.
- Native Engine candidates are not automatically approved dependencies. SpiderMonkey and WebRender/SWGL remain source candidates only until their full source/build/license/security closure is accepted.
- WebRender's `gecko` feature and Glean integrations are excluded from the RAIN candidate configuration. SpiderMonkey's standalone Glean build path requires explicit telemetry-free verification; no browsing-data telemetry is allowed.
- Every future dependency proposal must include official source pin, exact version, license, full transitive dependency tree, generator/build requirements, security posture, maintenance status, ABI/APK size, build impact and an explicit owner decision.
- No new production dependency, native library, generated-code tool or runtime is added by this document.

### B2 architecture-specification acceptance checklist

- [x] Host/isolated Renderer boundary, one-session-per-renderer lifecycle, privilege ownership and fail-closed process policy specified.
- [x] AIDL v1 envelope, typed message families, 16 KiB control-message ceiling, bounded PFD streams, descriptor ownership and RGBA frame validation specified; existing implementation remains unchanged.
- [x] INSEE SpiderMonkey candidate, JSRuntime/JSContext ownership, dedicated JS thread, document realm lifecycle, event-loop/microtask responsibilities, GC/cancellation/shutdown and JNI boundary specified.
- [x] SINGTO WebRender/SWGL candidate, display-list producer responsibility, render-thread ownership, readback normalization and existing PFD adapter specified.
- [x] HTML parser, DOM/WebIDL, CSS, layout/text and graphics decisions explicit; B3/B4/B5 prototypes retained as regression baselines.
- [x] Host-only network/TLS/origin policy, initial HTTP(S) GET/HEAD profile, storage/permission ownership and module boundaries specified.
- [x] Native feasibility toolchain pins, source revision and reproducibility limitations recorded.
- [x] Performance/size measurement methodology and no-invented-budget rule specified; numeric budgets deferred to target-device evidence.
- [x] Unit/property, html5lib differential, golden, standards, fuzz, security, lifecycle, device and performance test strategy mapped to later gates.
- [x] Critical risks, unsupported capabilities and downstream gates explicit. Owner requested B2 completion/review in this task.

**B2 status: DONE — architecture specification only.** N4 (INSEE Android runtime), N6 (SINGTO render/readback/PFD) and N9 (combined evidence review) remain separate. N5 standalone Android ARM64 build is DONE at build-only scope. B6 remains BLOCKED.

## 19. Owner decision record — 2026-12-09

- Decision: APPROVED direction A — Android Isolated Process for the untrusted Browser Renderer; Browser Host and Core remain in the primary application process.
- Scope: Browser Renderer only. This is a narrow exception to the Core one-process baseline, not a general Core multi-process framework.
- Historical language/toolchain decision at 2026-12-09: Kotlin/JVM 17 + Android SDK for the initial Engine baseline; no native toolchain was then approved. The later selective-source decision in §51 supersedes Kotlin-only as a universal Engine assumption, but does not itself approve NDK, Rust/Cargo, JNI/FFI, dependencies or workflow changes.
- Authorized now: architecture design and documentation updates, including recording the bounded exception in CORE_PLAN.md.
- Not authorized by this decision: production Engine implementation, AndroidManifest/service/IPC changes, Core contract changes, Gradle/dependency changes, workflow/scripts, updater/signing/release changes, PR merge or APK publication.
- Required before implementation: detailed IPC schema/versioning and validation; capability and credential boundary; Binder size limits and streaming/FD handle design; service binding/reconnection and renderer crash recovery; lifecycle, cancellation and stale-generation rules; memory/CPU limits; permission/network/storage broker contract; security, integration, lifecycle and adversarial IPC tests; exact Core and manifest impact diff.
- Security invariants: renderer is untrusted; no direct privileged network/filesystem access; no Cookie, Authorization, Token, Referer or raw credentials cross IPC; Browser Host validates every request; all IPC inputs are bounded and hostile by default.
- Approval does not claim that Android sandboxing has been implemented or tested.


## 20. Final process and renderer-instance decision

### 20.1 Process topology

```text
Primary app process (trusted application boundary)
  MainActivity / Browser UI
  Browser Product state, tabs and navigation authority
  BrowserEngineHost facade
  RendererProcessManager
  NetworkBroker (all DNS / sockets / HTTP(S) / TLS)
  ProfileStorageBroker (cookies / origin stores / cache)
  PermissionBroker
  Android presentation adapter (receives validated pixel frames)
  Core Contracts + process-local ModuleMessageBus
          |
          | explicit, private, versioned Binder IPC
          | no app data paths, no credentials, no raw headers
          v
One Android isolated service process per live top-level tab
  RendererService
  RAIN Engine Runtime + per-document scheduler
  HTML / DOM / CSS / layout
  RAIN JavaScript runtime (only after E3 gate)
  image/font decoding and software raster
  bounded frame and resource streams
  no direct network, app storage, Core bus or privileged UI access
```

### 20.2 Isolation granularity

- Initial production granularity: one isolated service process per live top-level tab. A renderer process must never host two unrelated top-level tabs.
- Use Android's `bindIsolatedService(..., instanceName, ...)` with a unique, opaque instance name for each live tab. The service declaration uses `android:isolatedProcess="true"`, `android:exported="false"`, and no intent filter. The exact manifest declaration is an implementation detail to be reviewed in the later scoped code task.
- Do not use shared-isolated-process binding flags. Do not reuse an instance name across unrelated tabs. Do not silently fall back to the app process if isolated binding fails.
- Current repository minSdk is 36; Android documents `bindIsolatedService` from API 29, so the API is available across the current declared minimum. This must still be verified in build and device tests at implementation time.
- This per-tab boundary isolates tabs from one another at the OS process/UID boundary. It does not yet provide separate processes for cross-origin iframes within one tab. Cross-origin frames, workers shared across documents and service workers remain disabled/deferred until a separate origin/site-isolation design is specified and tested.
- A compromised renderer can still attack the Android kernel and platform graphics/parser attack surface; process isolation reduces authority and cross-tab exposure but is not a perfect security guarantee.

### 20.3 Resource-pressure policy

- Renderer count is finite and governed by a host-side admission controller. The initial numeric live-process limit is set only after measuring the target device; it must never be unlimited.
- When capacity is reached, the host may suspend/evict an inactive renderer and preserve only safe Browser-owned navigation/session metadata. It must not move the tab into the privileged app process as a fallback.
- A tab whose renderer cannot be started remains in a recoverable suspended/error state; the user may retry after capacity becomes available.
- Background renderer processes are not guaranteed to survive Android memory pressure. The host must tolerate process death at any time.
- No foreground service is required merely to keep inactive tabs alive. Any future foreground-service use for a distinct user-visible task requires separate policy and approval.

## 21. RAIN Engine API and IPC protocol v1

### 21.1 API layers

- Browser Product calls a process-local `BrowserEngineHost` facade. The facade owns tab/page IDs, navigation authority, renderer allocation and state reconciliation.
- `RendererProcessManager` owns service binding, per-tab instance names, protocol handshake, binder death, reconnection and shutdown.
- The renderer exposes only a narrow `RendererService` protocol. It never implements or receives Core's `FeatureModule`, `ModuleUiContext` or `ModuleMessageBus`.
- Use Android AIDL with explicit Parcelable request/response types for the cross-process contract. AIDL is part of the Android SDK/Gradle toolchain, not a third-party runtime dependency. Enable/configure its build feature only in a separately approved implementation task.
- Do not use generic `Bundle`, Java serialization, arbitrary class names, reflection-based payloads or unbounded maps as the protocol format.

### 21.2 Protocol envelope

B3 implementation note (2026-12-09): the initial code now defines the v1 envelope, closed message registry and isolated-service HELLO handshake. The envelope validates fixed-size identifiers, protocol major, generation and sequence values, and rejects Parcels over 16 KiB before reading its string fields. Session/page/generation/sequence and message-direction validation is wired into the isolated service's envelope-validation endpoint. It validates envelopes only; message-specific payload handlers and the general command dispatcher are not implemented in B3.

B3 verification note (2026-12-10): the isolated service accepts one HELLO at sequence 1 for the host-supplied document generation. RendererProcessManager creates a fresh random session ID and unique isolated instance name per tab; reconnect creates a new session/instance and increments document generation. Instrumentation verifies replay, duplicate sequence, wrong session/page, stale generation and wrong direction rejection. The envelope endpoint remains a protocol skeleton; message-specific page handlers and the general command dispatcher are not implemented in B3.

Every command, event and asynchronous result carries:

| Field | Type / rule |
|---|---|
| protocolMajor | Integer; incompatible major version fails closed |
| protocolMinor | Integer; negotiated additive capabilities only |
| sessionId | Random 128-bit identifier for one service binding lifetime |
| pageId | Random 128-bit Browser-owned tab/page identifier |
| documentGeneration | Monotonic generation incremented on each navigation/restart |
| sequenceNumber | Strictly increasing per direction and session |
| requestId | Random/monotonic unique ID for request-response operations |
| messageType | Closed enum; unknown values rejected |

The host is authoritative for page IDs, generations, navigation and allowed capabilities. The renderer cannot create an arbitrary host page or change its profile.

### 21.3 Renderer-to-host command/event contract

| Message | Required fields | Host behavior |
|---|---|---|
| Hello / ProtocolInfo | protocol versions, supported feature bits | Validate exact major version; negotiate only known minor features |
| NavigationRequested | pageId, generation, canonical URL, navigation kind | Validate scheme, URL and user/navigation policy; host owns the actual request |
| ResourceRequested | requestId, generation, URL, resource type, structured initiator origin, request mode, credentials mode | Validate origin, scheme, resource policy and quotas; fetch only through NetworkBroker |
| StorageOperationRequested | requestId, generation, structured origin, store enum, operation enum, bounded key/value or stream handle | Enforce profile/origin quota and operation allowlist; reject paths and arbitrary SQL |
| PermissionRequested | requestId, generation, structured origin, permission enum, reason enum | Browser UI prompts user; renderer never invokes Android permission APIs |
| FrameReady | generation, frame sequence, viewport dimensions, pixel format, PFD stream | Validate dimensions, stride, byte count and generation before copying/presenting |
| PageTitle / Progress / Lifecycle | generation and bounded value | Update Browser state after validation; never trust renderer as navigation authority |
| SafeMediaOrDownloadIntent | generation, resource descriptor and user-gesture evidence | Browser Host validates and decides whether to publish a safe module event |
| RendererError | generation, closed error enum, diagnostic code | Record non-sensitive diagnostics; do not accept renderer-provided file paths or secrets |

### 21.4 Host-to-renderer command/response contract

- `CreatePage`: host-issued page ID, profile class (normal/private), viewport, supported feature profile and initial resource limits.
- `LoadDocument`: host-issued navigation ID, final URL, sanitized response policy metadata and a read-only `ParcelFileDescriptor` stream for document bytes.
- `DeliverResourceResponse`: request ID, generation, allow/deny/error result, sanitized response policy metadata and optional read-only PFD stream.
- `DeliverStorageResult`: request ID, generation, bounded result or read-only stream; never a filesystem path.
- `DeliverPermissionResult`: request ID, generation, granted/denied/ask-again result.
- `UpdateViewport` / `DispatchInput` / `SetVisibility`: bounded typed values; coalesce obsolete viewport/input updates where semantics permit.
- `CancelRequest`: request ID and generation; cancellation is idempotent.
- `ClosePage` / `Shutdown`: stop new work, cancel streams and release document resources.

### 21.5 Transport, payload and backpressure rules

- Binder carries only small control messages and file-descriptor handles. Do not send HTML documents, media, image blobs, bitmaps or large display lists as inline Parcel data.
- Hard initial inline control-message cap: 16 KiB serialized per transaction, additionally bounded by `IBinder.getSuggestedMaxIpcSizeBytes()` where available. The 1 MiB Binder buffer is shared by transactions in progress and is not a usable per-message allowance.
- URL fields are capped at 8 KiB UTF-8; IDs and enum values have fixed maximum lengths; collection counts and nesting depth are explicitly bounded. Invalid or oversized input is rejected before allocation-heavy parsing.
- Document/resource bytes use host-created `ParcelFileDescriptor` pipes. Renderer receives only the read end; host retains the write end. Pixel/frame output uses renderer-created pipe output; host receives only the read end. No raw filesystem path is ever transferred.
- Every stream has a request ID, document generation, byte budget, cancellation path, EOF/error result and strict descriptor-close ownership. Both sides close descriptors on success, error, cancellation, timeout or process death.
- Frame output is software-raster pixel data with declared width, height, stride and format. Host validates arithmetic overflow, viewport bounds, pixel budget and exact stream length before allocating/copying. No renderer-owned `Surface`, `SurfaceControl` or direct host GPU surface is exposed in the initial architecture.
- At most one frame per page is in presentation at a time; stale frames are discarded. Resource request concurrency, stream count and per-document byte budgets are finite configuration values with target-device measurements recorded before release.
- Binder callbacks are asynchronous/one-way where appropriate. Never perform network, parsing, disk I/O or wait for another Binder callback on a Binder thread or Android main thread.

B3 implementation note (2026-12-10): RendererService consumes host-provided PFD read ends on a bounded executor (two workers, queue capacity eight). The B3 fixture enforces a 1 MiB maximum per stream and a 60-second maximum timeout, reports EOF byte count/IO error/cancel/timeout/over-budget/invalid-request outcomes, and closes the descriptor on all terminal paths. Tests verify cancellation, timeout, I/O failure and OS descriptor release when the isolated process dies. These are bootstrap guardrails, not final production throughput or resource budgets; re-measure and review before product release.

## 22. Network, credentials and origin broker contract

### 22.1 Renderer request intent

A resource request may contain only:
- Canonical absolute URL (scheme, host, port, path and query as required by the resource).
- Resource category enum (document, stylesheet, script, image, font, media, fetch/xhr or other explicitly supported category).
- Structured initiator origin tuple (scheme, host, effective port), not a free-form header.
- Request mode and credentials mode enums.
- Document generation and unique request ID.
- A bounded body stream only for a later explicitly enabled request method.

It must not contain arbitrary request headers, Cookie, Set-Cookie, Authorization, Proxy-Authorization, Token, raw Referer, client certificates, app secrets or filesystem paths.

### 22.2 Host broker authority

- Browser Host is the only component with INTERNET permission and socket access.
- Host re-parses and canonicalizes every URL; blocks unsupported schemes, user-info credentials, invalid ports, malformed hosts and forbidden local/file/content targets.
- Host enforces navigation, redirect, TLS, certificate, mixed-content and downgrade policy. HTTPS certificate failures are errors; there is no user bypass in the initial profile.
- Host computes Referer from host-held navigation context and the applicable referrer policy. The raw value is never sent to the renderer or Core.
- Host owns cookies and authentication. It may attach eligible credentials to an outbound request and process Set-Cookie internally, but credential values never cross IPC.
- Host applies request quotas, cancellation, redirect limits, response-size limits and resource-type policy. Redirects are resolved by the host; renderer cannot override a redirect decision.
- Renderer receives only the response bytes and a sanitized response-policy object containing the fields needed for standards enforcement (e.g. parsed CSP/CORS/CORP/COEP decisions, MIME, charset, status and TLS outcome). Raw response headers are not forwarded wholesale.
- Initial controlled-network profile supports HTTP(S) GET/HEAD only, same-origin document subresources by default. Cross-origin fetch/XHR, credentialed cross-origin requests, form POST and arbitrary methods remain disabled until their standards/security contracts are implemented and tested.
- Platform TLS validation is mandatory. No custom trust-all manager, certificate bypass, cleartext exception or external proxy is allowed by this architecture.

## 23. Storage, permission, module and rendering ownership

### 23.1 Storage broker

- Browser Host owns the profile registry and all persistent storage. Renderer asks for typed origin-scoped operations only.
- Cookie jar, HTTP cache, localStorage, sessionStorage, IndexedDB and Cache API remain separate stores with explicit profile/origin partitioning; each API is enabled only after its own implementation and test gate.
- Normal and private profile contexts are separate. Private context is ephemeral and is never merged with normal browsing data.
- Renderer has no direct Room, DataStore, SQLite, app files, shared preferences or filesystem access.
- History/bookmarks/browser settings are Browser product data, not website-origin storage.
- The Offline module retains ownership of saved pages and downloads; the approved explicit-delete retention policy remains unchanged.

### 23.2 Permissions and module integration

- Renderer may request a typed web permission; Browser Host maps it to a user-visible prompt and stores the decision in the correct profile/origin scope.
- Android runtime permissions and Activity launches remain in the primary app process.
- Renderer does not call Core or any feature module. Browser Host validates a safe intent and publishes a typed event through the existing process-local Core Message Bus.
- Repository inspection confirms `ModuleMessageBus` is an in-memory `StateFlow` queue in the primary process. It is not an IPC transport and must not be used from the renderer process.
- Downloader, Player, Offline, Translate and TTS remain optional receivers. Missing/disabled receivers cannot crash Browser.
- Module events carry minimal non-sensitive metadata or an opaque host-managed capability. They never carry credentials, raw headers, cookies, tokens, raw Referer or sensitive signed URLs. A future transfer of protected resources must use a host-mediated grant contract reviewed separately.

### 23.3 Rendering path

- Renderer performs HTML/CSS/layout, text shaping and initial software raster inside the isolated process.
- Renderer emits bounded pixel-frame streams through PFD pipes. Browser Host validates the frame header and copies pixel data into a host-owned bitmap/surface for Compose presentation.
- Initial renderer has no direct access to the app's UI hierarchy, Activity, Window, Surface, SurfaceControl or host GPU context.
- GPU acceleration, direct Surface handoff, hardware video overlays and shared GPU buffers are deferred until a separate attack-surface/performance review and explicit approval.
- Frame dimensions, stride, pixel format, scale and generation are explicit. Invalid dimensions, overflow, stale frames and excessive allocation are rejected.

## 24. Lifecycle, cancellation and crash recovery

### 24.1 Page state machine

```text
UNBOUND
  -> BINDING
  -> HANDSHAKING
  -> READY
  -> LOADING
  -> ACTIVE
  -> SUSPENDING -> SUSPENDED
  -> CLOSING -> CLOSED

Any live state -> PROCESS_DIED -> RECOVERABLE
Any protocol/security violation -> TERMINATING -> FAILED
```

- Host owns state transitions; renderer events are inputs, not authoritative state changes.
- A protocol major mismatch, invalid sequence, wrong page/session/generation, oversized payload or illegal state transition terminates the renderer session.
- Every navigation increments documentGeneration. All pending work from an older generation is cancelled and all late responses/events are discarded.
- Closing a tab cancels network/storage operations, closes PFD streams, sends ClosePage best-effort, unbinds the service and drops the session.
- Renderer crash, binder death, service disconnection or Android process reclaim transitions the page to RECOVERABLE. Host keeps Browser chrome and other tabs alive.
- Host may restore a safe GET navigation after a fresh renderer handshake. It must never automatically replay POST, form submission, payment, upload, authentication or other non-idempotent actions.
- If safe restoration is unavailable, show an explicit crashed/reload state and let the user retry.
- Process restart always receives a new sessionId and renderer instance; old Binder objects, PFDs and request IDs are invalid.
- Shutdown order: reject new commands; increment generation; cancel outstanding requests; close streams; release page/document resources; unbind; clear in-memory private context when its session ends.

B3 implementation note (2026-12-10): RendererProcessManager uses bindIsolatedService with a unique opaque instance name for each top-level tab and registers a Binder death recipient. A dead session is never rebound in the app process. Explicit recovery unbinds the old instance, creates a new isolated instance/session, and advances document generation; instrumentation kills a Renderer process with a debug-only test hook and verifies PFD release and successful fresh-session reconnect.

### 24.2 Thread ownership

- Android main thread: Browser UI only.
- Host broker executor: network policy, storage, permission and IPC orchestration; no blocking UI work.
- Renderer Binder entrypoints: validate envelope and enqueue only; never parse HTML or execute script on Binder threads.
- Per-page Engine scheduler: single-writer DOM/document state, ordered task and microtask queues.
- Bounded worker pool: independent decoding/parsing tasks with immutable results; workers cannot mutate DOM directly.
- Renderer raster worker: software frame generation with cancellation and frame backpressure.
- All asynchronous callbacks carry generation and request IDs; stale callbacks are ignored.
- No unbounded coroutine launch or unbounded queue is permitted inside Engine or Host.

## 25. Threat model and mandatory security invariants

### Assets to protect
- App identity/signing material, updater state, private files and databases.
- Cookies, authentication, browsing profiles and private-mode data.
- Other tabs' DOM, storage and navigation state.
- User-granted permissions, downloads and module capabilities.
- Host process availability and Android UI responsiveness.

### Threat actors and failures
- Malicious or compromised website content, script and media/parser inputs.
- A memory-safety or logic bug in the RAIN Renderer or Android decoding/raster stack.
- Malformed or replayed IPC from a compromised renderer.
- Renderer crash, OOM, process reclaim, binder death and navigation races.
- Cross-origin confusion, redirect downgrade, credential leakage and private-profile mix-up.

### Invariants
1. Renderer is untrusted even though it is RAIN-owned code.
2. Renderer has no direct network/socket access, app data files, Core bus, runtime permission APIs, app secrets or privileged Android UI access.
3. Browser Host is the policy enforcement point for network, credentials, storage, permissions and module handoff.
4. No Cookie, Set-Cookie, Authorization, Proxy-Authorization, Token, raw Referer, arbitrary request headers or raw credentials cross IPC or Core messages.
5. Every IPC field is bounded, validated and tied to the active session/page/document generation.
6. Origin is a structured tuple; security decisions never rely on string suffix checks or untrusted renderer claims.
7. Cross-origin frames and shared workers remain blocked until a separate process/origin isolation model exists.
8. TLS certificate validation cannot be bypassed; HTTPS-to-HTTP downgrade is rejected by default.
9. Private profile data cannot be read by normal profile APIs and is cleared on private-session termination according to an explicit completion contract.
10. No renderer output can allocate unbounded host memory or issue arbitrary host drawing/API calls.
11. Failure is closed: invalid protocol, unavailable broker, quota exhaustion or uncertain navigation state returns a bounded error, not privileged fallback.
12. Process isolation is defense in depth, not a guarantee against kernel, driver or platform vulnerabilities.

## 26. Performance and resource-budget policy

No target-device numeric performance budget is claimed yet. The following resource controls are mandatory design requirements:
- Finite maximum live renderer process count, outstanding resource requests, open PFD streams, queued IPC messages, DOM nodes, parser depth, CSS rule count, image dimensions, decoded pixel bytes, script execution work and frame bytes.
- Limits are configurable and enforced before expensive allocation or execution. Exceeding a limit yields a deterministic resource error and safe cancellation.
- Script execution (E3+) must have cooperative interruption checkpoints, per-task work budgets and a watchdog. Do not attempt unsafe thread termination.
- Raster output uses viewport-bounded tiles/frames and backpressure; stale frames are dropped.
- Background tabs may be suspended and re-created from host-owned safe state; no process-sharing fallback is permitted to save memory.
- Measure: app/host/renderer PSS and RSS; peak and steady memory; per-tab incremental memory; process startup and bind latency; parse/style/layout/raster durations; P50/P95 navigation milestones; frame time/jank; CPU; GC pauses; IPC bytes/latency; pipe throughput; crash/OOM rate; APK and native-library delta; clean build time.
- Benchmark fixtures: small static page, malformed/deep DOM, long Thai text, image-heavy page, many-resource page, multi-tab workload, navigation churn, background/foreground, renderer death and private-session close.
- Every numeric budget must cite target device model, Android build/API, fixture hash, warm/cold state, sample count and measurement method. Do not invent budgets before the baseline run; do not weaken correctness/security to meet them.

## 27. Test and verification matrix

| Layer | Required cases | Evidence required |
|---|---|---|
| Protocol unit tests | Version negotiation, closed enums, field bounds, IDs, sequence ordering, stale generation, unknown fields | Deterministic JUnit results |
| IPC integration | Bind isolated service, unique process per tab, no shared instance, service reconnect, binder death, descriptor closure | Android instrumentation logs and process/UID observations |
| Adversarial IPC | Oversized Parcel, invalid Parcelable, replay, duplicate sequence, wrong page/session, malformed stream, invalid frame header | Rejection without host crash or privilege escalation |
| Network security | Scheme validation, redirect loops/limit, HTTPS downgrade, TLS failure, origin mismatch, request cancellation, credential non-disclosure | Broker tests and controlled local test server |
| Storage/privacy | Origin/profile partitioning, private vs normal, quota, clear-data completion, renderer cannot access app files | Integration tests and storage audit |
| Parser/runtime | Malformed HTML/CSS/URL, deep nesting, invalid encoding, parser fuzz corpus, execution limits | Unit/property/fuzz results with corpus hashes |
| Rendering | Pixel golden tests, frame overflow, stale frame, Thai shaping/line breaks, viewport/zoom, large image limits | Golden image diff and geometry assertions |
| Lifecycle | Rotate, background/foreground, low-memory reclaim, close during stream, rapid navigation, renderer crash/reload, app process death | Instrumentation traces and state assertions |
| Compatibility | Selected WPT/reftest/ECMAScript tests per enabled feature | Separate pass/fail/skip counts and pinned test revision |
| Performance | Single tab, multi-tab, resource-heavy pages, process startup and background reclaim | Reproducible device benchmark report |

Test policy:
- Never report a skipped test as passed.
- Fuzzing must be time-bounded in CI and have a reproducible seed/corpus for failures.
- Golden changes require a reviewed expected-output reason; do not regenerate snapshots just to silence a failure.
- Security and process tests are blocking gates before enabling the relevant feature profile.
- Real-device testing is a separate acceptance record and must not be misreported as GitHub CI evidence.

B3 CI evidence (2026-12-10): Run `48418280171` on commit `6fe5bbd8afb402073fc04bff705dd6205eb4e877` passed. It reports 68/68 JVM unit tests and 26/26 Android 16 instrumentation tests (including all 11 RendererIsolatedServiceTest cases), KVM usable, and SMOKE_RESULT=PASS with stable app PID for 30 seconds. Artifact ID: `16341014468`. The instrumentation suite is reached through the existing Html5VideoDetectionProbeTest class selector; no workflow or script change was made.

## 28. Compatibility and implementation sequence

| Step | Scope | Must pass before next step |
|---|---|---|
| B2-A | Owner accepts this architecture and IPC/security contract | Signed-off spec revision and scope boundaries |
| B3 | Engine shell, isolated-service bootstrap test fixture, IPC protocol v1 skeleton and HTML tokenizer/tree-builder + minimal DOM proof of concept | Service is confirmed isolated; IPC adversarial tests; parser unit/property/fuzz baseline |
| B4 | CSS parser, selectors, cascade and computed style | CSS unit/property tests and style invalidation tests |
| B5 | Layout, Thai text metrics, software raster and host frame presentation | Geometry assertions, pixel goldens, frame IPC bounds, target-device baseline |
| B6 | RAIN-owned JavaScript interpreter, DOM/events and event loop | ECMAScript subset tests, execution quotas, cancellation and security gates |
| B7 | Host network broker, HTTP(S), redirects, resource loading and web security | TLS/origin/CORS/CSP/redirect tests and no-credential IPC audit |
| B8 | Cookies and origin storage, permissions, private mode and deletion | Partitioning, quota, private-profile and clear-data tests |
| B9 | Media/accessibility integration, module intents, process/lifecycle hardening and broader APIs | Module-absence tests, lifecycle/crash/permission/accessibility evidence |
| B10 | Standards compatibility, security, performance and product acceptance | Per-feature evidence, target-device benchmark and owner product acceptance |

B3 closeout: the B3 row above is accepted for its scoped proof-of-concept deliverables. See §32 for the verified implementation, CI evidence and explicit limitations.

The sequence intentionally brings the isolated-service and IPC test fixture forward into B3 so no parser or page implementation is treated as a production renderer before the proposed process boundary is proven. This does not authorize B3 implementation; it defines its acceptance criteria.

## 29. Risk register and mitigations

| Risk | Severity | Mitigation / stop condition |
|---|---|---|
| Kotlin/JVM performance and GC under large pages | High | Measure early; bound allocations; do not add native runtime without separate evidence and approval |
| One isolated process per tab memory overhead | High | Admission control, background suspension, target-device PSS benchmarks; never fallback to privileged process |
| AIDL/IPC protocol attack surface | High | Closed schemas, small Parcel cap, strict validation, sequence/generation checks, adversarial instrumentation |
| Android platform graphics attack surface | High | Software raster inside isolated process; no renderer Surface/GPU handle in initial design; host validates raw frames |
| Cross-origin iframe isolation absent | High | Disable/defer frames and shared workers until site/origin process architecture and tests exist |
| Network broker correctness and web compatibility | High | Start same-origin GET/HEAD only; explicit redirect/TLS/origin policy; expand only with tests |
| Storage deletion and private-mode leaks | High | Host-owned profile stores, separate APIs, explicit completion tests and private teardown |
| Incomplete standards support | Medium/High | E0–E4 profiles; feature-level claims only; selected WPT/reftest evidence |
| APK size and build-time growth | Medium | Kotlin-only initial path, no native runtime, record artifact deltas each milestone |
| Renderer process termination by Android | Medium/High | Host-owned tab state, generation invalidation, safe GET recovery, user retry for non-idempotent work |

## 30. B2 closure record — historical revision 1.0 and current status

### Historical owner acceptance — 2026-12-09
The owner accepted Architecture Specification revision 1.0 as the initial RAIN Host/Engine baseline. That decision established:
- Product, Engine, Core and optional-module boundaries.
- Kotlin/JVM 17 + Android SDK 36 as the Host/Product/Core baseline.
- A Browser-only isolated Renderer process boundary, one isolated Renderer instance per live top-level tab.
- Versioned AIDL IPC, bounded control messages, PFD stream ownership and Host-side validation.
- Host-only ownership of network, credentials, storage and permissions.
- Renderer lifecycle, crash recovery, cancellation, resource-control and test strategy.

The 2026-12-10 selective Mozilla source-reuse decision superseded the Kotlin-only Engine assumption and reopened B1/B2. The 2026-12-09 acceptance is historical baseline evidence, not acceptance of the current native/source integration architecture.

### Implemented and verified after the baseline
- [x] Isolated Renderer service declared with `isolatedProcess=true` and `exported=false`.
- [x] One unique isolated service instance name per Renderer session using `bindIsolatedService`.
- [x] One negotiated Renderer session per isolated service instance and process-isolation assertion.
- [x] AIDL v1 protocol, bounded PFD RGBA frame transport and Host-side frame presentation path.
- [x] B3/B4/B5 Kotlin prototypes passed their scoped CI gates; see §§32, 45 and 54.

### Current B2 gates — still open
- [ ] Complete SpiderMonkey source/build/dependency/license closure and prove telemetry-free Android configuration.
- [ ] Complete WebRender/SWGL Cargo, shader-generator, FreeType and transitive license closure.
- [ ] Reproducible Android arm64 native feasibility builds.
- [ ] Finalize JNI/FFI, JSContext/thread ownership, event-loop/microtask lifecycle and cancellation.
- [ ] Prove SWGL final-target readback, pixel normalization and compatibility with the unchanged PFD frame contract.
- [ ] Set measured memory, CPU, frame-time, APK/native-size and build-time budgets.
- [ ] Record retain/adapt/replace/defer decisions for B3/B4/B5 prototypes.
- [ ] Owner acceptance of the revised B1/B2 source-integration architecture.

**Historical status:** B1 research/disposition and B2 architecture specification are DONE at their documented scopes. N4/N6/N9 remain open and B6 remains BLOCKED. No native source import, production native dependency, JNI/FFI code, ABI expansion, workflow change or IPC/PFD contract change is authorized by this closure record.


## 31. Repository and Android platform evidence

### Repository evidence checked on 2026-12-09

- `app/src/main/AndroidManifest.xml`: at the B2 baseline before B3, the manifest declared INTERNET and REQUEST_INSTALL_PACKAGES and had no Renderer service; B3 subsequently added the non-exported isolated Renderer service while preserving `usesCleartextTraffic="false"`, launcher `.update.UpdateGateActivity` and non-exported MainActivity.
- `app/build.gradle.kts`: namespace/applicationId remains `com.rain.browser`; minSdk/targetSdk/compileSdk remain 36; Kotlin JVM toolchain remains 17; repository remains a single `:app` application module. B3 enables AIDL compilation only in this application module.
- `gradle/libs.versions.toml`: Kotlin 2.2.10 and AGP 9.5.2 are current pins. Existing AndroidX WebKit, OkHttp and Media3 artifacts are not approved as the RAIN Engine or its network stack by their mere presence.
- `core/module/ModuleContract.kt`: feature modules expose declared entry points, requirements and typed module message classes.
- `core/message/ModuleMessageBus.kt`: Core Message Bus is a process-local in-memory StateFlow queue; its own source documentation prohibits credentials and request headers. It is not a cross-process transport.
- These observations are source facts, not permission to modify those files. No app source, manifest, Gradle, dependency or workflow file was changed in B2.

### Official Android platform references reviewed

- Android manifest `<service>` reference — `android:isolatedProcess="true"` runs the service in a special isolated process with no permissions of its own: https://developer.android.com/guide/topics/manifest/service-element
- Android `Context.bindIsolatedService` reference — permits multiple concurrent instances of an isolated service using a distinct instance name; API 29+: https://developer.android.com/reference/android/content/Context#bindIsolatedService(android.content.Intent,int,java.lang.String,java.util.concurrent.Executor,android.content.ServiceConnection)
- Android `TransactionTooLargeException` reference — Binder transaction buffer is currently 1 MiB and shared among in-flight transactions; keep Parcel payloads small: https://developer.android.com/reference/android/os/TransactionTooLargeException
- Android `IBinder.getSuggestedMaxIpcSizeBytes()` reference — provides a suggested safe IPC payload ceiling: https://developer.android.com/reference/android/os/IBinder#getSuggestedMaxIpcSizeBytes()
- Android processes and threads guide — Android may terminate processes under resource pressure; component process placement is configured through manifest/service binding: https://developer.android.com/guide/components/activities/process-lifecycle

### Evidence limitations

- Historical evidence snapshot as of 2026-12-09: no isolated service had yet been declared, built, launched or inspected and no AIDL contract had yet been compiled or exercised. These statements were superseded by B3 implementation and CI evidence in §32 and current repository evidence in §11.
- No target-device process count, PSS/RSS, frame throughput, IPC latency or memory budget has been measured.
- No WPT, fuzz, security, rendering or real-device Engine test has been run; this is an architecture specification, not implementation/test evidence.

## 32. B3 implementation and verification closeout — 2026-12-10

### Implemented scope

- Android isolated Renderer service declared private/non-exported; service refuses to operate outside an isolated process.
- AIDL protocol v1 skeleton with bounded Parcelable envelope, closed message types, HELLO negotiation, session/page/document-generation binding and monotonic sequence validation.
- Host-side RendererProcessManager creates one unique isolated service instance per top-level tab, links Binder death, exposes death notification, and performs explicit reconnect with a new session/instance and incremented document generation. There is no app-process fallback.
- Bounded PFD stream fixture with explicit cancellation, EOF, I/O error, timeout, over-budget and invalid-request outcomes; descriptor cleanup verified on normal completion, failure, cancellation, timeout and process death.
- Bounded frame-header Parcelable with format, dimensions, stride, generation, exact byte-count, viewport and overflow validation.
- E0 HTML tokenizer/tree-builder and minimal DOM proof of concept. It remains a deliberately incomplete standards subset.

### Verified CI evidence

| Evidence | Result |
|---|---|
| CI run | `48418280171` — Success |
| Tested commit | `6fe5bbd8afb402073fc04bff705dd6205eb4e877` |
| Lint + Debug APK assembly | Passed |
| JVM unit tests | 68 passed, 0 failed, 0 skipped |
| Android 16 instrumentation | 26 passed, 0 failed, 0 skipped |
| Renderer instrumentation subset | 11 passed, including per-tab isolated PIDs, malformed/oversized Binder Parcels, replay/session/page/generation/direction checks, Binder death/reconnect, PFD EOF/I/O error/cancel/timeout/size rejection/process-death cleanup |
| KVM | Version 12 installed and usable |
| Android 16 install/launch smoke | Passed; 30-second process observation with stable PID `4948` |
| Artifact | `rain-android-build`, ID `16341014468` |

### Limits and next gate

- This is an Engine foundation and E0 parser/DOM proof of concept, not a production browser, complete HTML5 parser, CSS engine, layout engine, JavaScript runtime, network stack or Firefox parity implementation.
- The 1 MiB stream cap, 60-second timeout and bounded executor are B3 fixture guardrails only. Production budgets require target-device measurement and owner review.
- Real-device testing is tracked separately and must occur after the planned app update. Emulator CI evidence is not phone evidence.
- B4 remains TODO. Do not begin B4 without the owner's next-phase authorization.
- No Core, updater, Keystore, signing certificate, Application ID, version, Release workflow, workflow/script, PR metadata or main branch change was made for this B3 closeout.



## 33. B4 initial CSS implementation slice — 2026-12-10

The owner approved the B4 initial implementation scope on 2026-12-10. The first source slice is recorded on branch `feature/browser-css-engine`; it is work in progress, not an acceptance claim.

### Implemented in the initial slice

- A standalone CSS tokenizer and stylesheet/declaration parser with configurable character, token, rule, declaration, selector and value limits.
- Selector model and matching for type, universal, ID, class and attribute selectors (`=`, `~=`, `|=`, `^=`, `$=`, `*=`) plus descendant, child, adjacent-sibling and general-sibling combinators.
- Specificity tuples, author stylesheet ordering, inline style declarations and `!important` priority.
- A computed-style map with a limited inherited-property set and initial values for selected common properties.
- Explicit element/subtree invalidation entry points for attribute and child-list mutations.

### Current limitations and required completion work

- This is an initial parser slice, not a claim of complete CSS Syntax Module Level 3 tokenizer/parser conformance. Escape processing, token coverage, malformed-input recovery and standards edge cases still require implementation and tests.
- Pseudo-classes/elements, namespace selectors, selector lists beyond the implemented grammar, media/conditional rule evaluation, custom properties and cascade layers are not implemented.
- At-rules are skipped; they are not evaluated.
- Property values are retained as declaration strings. Complete per-property grammar validation, shorthand expansion, variable substitution, used/computed value resolution and serialization are not implemented.
- Inheritance and initial-value behavior is currently represented by a limited property table and is not a complete CSS property database.
- The current HTML DOM has no mutation observer. Browser/DOM integration must call the explicit invalidation methods; automatic invalidation is not yet connected.
- No layout, text shaping, display list, paint or renderer integration is part of B4; those belong to B5.
- The supplied Firefox research archive does not include readable Stylo engine source. Its Reader Mode/WebCompat CSS examples are behavioral references only; RAIN implementation remains independently authored.

B4 remains DOING until the complete approved parser/selector/cascade/invalidation acceptance criteria are implemented, tests are executed, and CI evidence is recorded. No dependency, build configuration, manifest, Core contract, workflow/script or release configuration change is authorized by this section.


## 34. B4 CSS tokenizer hardening — 2026-12-10

The initial B4 tokenizer has been extended to cover additional CSS Syntax tokenization behavior:

- Token categories now distinguish identifiers, functions, at-keywords, hashes, strings/bad strings, URLs/bad URLs, numbers, percentages, dimensions, whitespace, CDO/CDC, punctuation and EOF.
- Number consumption handles optional signs, fractional components and valid exponent components.
- Name and string consumption decodes CSS escapes, including hexadecimal escapes with up to six digits and optional following whitespace.
- Unquoted URL tokens distinguish valid URL content from bad-URL recovery; quoted url() remains a function followed by normal argument tokens.
- Unterminated comments are consumed through EOF; unterminated strings produce BAD_STRING rather than aborting tokenization.
- Token and input character limits remain enforced.

This is incremental standards-oriented coverage, not a declaration of full CSS Syntax Module Level 3 conformance. The stylesheet parser still scans source text independently rather than consuming the token stream, and complete tokenizer edge cases (including Unicode ranges and a broad standards corpus), parser recovery, and conformance validation remain open. The B4 acceptance gate therefore remains DOING.


## 35. B4 selector grammar, parser recovery and cascade hardening — 2026-12-10

The B4 implementation received another standards-oriented correction pass:

- Selector identifiers now validate CSS identifier starts. Unescaped leading ASCII digits, lone hyphens and hyphen-digit starts are rejected; escaped digits and double-hyphen identifiers are accepted.
- CSS selector strings reject raw newline characters and consume escaped LF, CRLF/CR and form-feed line continuations.
- Selector and parser whitespace handling is restricted to the CSS whitespace set (space, tab, LF, CR and form feed). Class-token and attribute `~=` matching use the same set rather than general Unicode whitespace.
- CSS comments are removed without injecting whitespace between adjacent tokens. An unterminated comment at EOF is consumed to EOF by the stylesheet/declaration parser.
- CSS input preprocessing replaces NULL with U+FFFD and normalizes CRLF/CR to LF. Number token recognition uses ASCII digits only.
- In the limited single-author-origin cascade model, `revert` now follows the inherited-or-initial fallback path instead of being treated unconditionally as `initial`. User/UA origins and a full cascade-origin stack remain unimplemented.
- The CSS test file now contains 39 test methods. New coverage includes invalid/escaped identifier starts, selector string line continuation, CSS whitespace, comment token adjacency and EOF recovery, input preprocessing, Unicode numeral handling, every supported attribute operator, universal selectors, specificity/source order, important-vs-inline priority and sibling-dependent invalidation.

Latest source commit: `6eb78e88d05e4517d682e70266dccf21972e4e28`.
Latest test commit: `729ec0a9403534e7b2f6fd6bc8a06a384e83b93f`.
CI Run `48455587768` is the validation run for the latest test commit; its result is pending at the time of this record.

These changes do not establish full CSS Syntax Module Level 3 conformance. The stylesheet parser still has a hand-written source scanner and does not consume the tokenizer stream as its sole input. Full tokenizer edge coverage, broad WPT/CSS Syntax corpus validation, complete selector grammar, property grammar/validation, shorthand expansion, custom properties, complete computed-value resolution, automatic DOM mutation observation and renderer integration remain open. B4 remains DOING; B5 layout/rendering remains out of scope until B4 acceptance.


## 36. B4 CI validation snapshot — 2026-12-10

The B4 test-fixture correction at commit `07fc127e6f54814c67e958eca5aace564eeb2c04` was validated by CI Run `48458166187` (Success).

- Build, lint and Debug APK assembly: passed.
- JVM unit-test task: passed on attempt 1.
- KVM: version 12 installed and usable.
- Android API 36 instrumentation task: completed successfully.
- Install/launch smoke: passed; process PID `4927` remained stable for the 30-second observation.
- Artifact: `rain-android-build`, ID `16359149504`.

The test correction fixes a mismatched fixture only: the double-hyphen identifier is now tested as a class selector against a matching class token. No production selector logic was changed in this commit.

This CI result validates the tested branch snapshot, not complete CSS Syntax Level 3 conformance. The stylesheet parser still uses a separate source scanner rather than consuming the tokenizer token stream as its sole parser input. Full standards conformance, complete parser recovery, complete property grammar/computed-value resolution, automatic DOM mutation observation and renderer integration remain unverified or out of scope. B4 remains DOING; B5 layout/rendering must not begin until B4 acceptance is complete.


## 37. B4 token-stream parser progress — 2026-12-10

- Stylesheet qualified-rule boundaries, matching rule blocks and at-rule skipping now use the CSS tokenizer's token stream.
- Declaration boundaries and property-colon detection now use token types plus nested function/parenthesis/bracket/brace depth. Function tokens are treated as opening parentheses because the tokenizer consumes the opening `(` as part of the function token.
- Escaped EOF is accepted as a valid escape and decoded to U+FFFD in tokenizer names and selector identifiers, aligned with CSS Syntax Level 3 behavior.
- Added tests for quoted/escaped braces, semicolons within function tokens and escaped EOF cases. CSS test file contains 43 authored test methods.
- References: https://www.w3.org/TR/css-syntax-3/ and WPT escaped-EOF case https://github.com/web-platform-tests/wpt/blob/master/css/css-syntax/escaped-eof.html.
- Source commit: `fe6c0065e2b5dc5e1fc53d4f28fd6cd3910dd230`; test commit: `e25e3533835443e9d91c2175e85098f0537493e9`.
- CI Run `48459955494` is pending validation; no pass is claimed for this snapshot yet.
- This is not complete CSS Syntax Level 3 conformance. Unicode-range tokenization (where enabled), full component-value parsing and error recovery, broad conformance corpus testing and complete selector/property behavior remain open. B4 remains DOING; B5 must wait for B4 acceptance.


## 38. B4 CSS string-token EOF recovery — 2026-12-10

- The CSS tokenizer now returns a STRING token when an input string reaches EOF without a closing quote. An unescaped newline still terminates the token as BAD_STRING and is left for subsequent tokenization.
- A backslash at EOF inside a string is consumed using CSS escaped-code-point handling and contributes U+FFFD to the token value.
- Regression coverage distinguishes ordinary unterminated strings, escaped EOF, and BAD_STRING newline recovery. The CSS test file contains 44 authored test methods.
- Source commit: `2deb9b79c0d066f8434424a60470c22e30d05d24`; final test commit: `2f019ac9e186caf189f63e76e37907c3d0387aea`.
- Prior snapshot CI Run `48460060497` passed build/lint, JVM unit-test task, Android 16 instrumentation and 30-second install/launch smoke (PID `5142`; artifact ID `16360889192`). It predates this correction.
- CI Run `48461560112` is the validation run for the corrected snapshot and was still in progress when this section was recorded. No result is inferred.
- B4 remains DOING. Full CSS Syntax Level 3 conformance, component-value/block parsing and complete error recovery, broad WPT-derived coverage, complete selector/property semantics and integration are still open. B5 layout/rendering remains out of scope until B4 acceptance.


## 39. B4 CI validation snapshot — 2026-12-10

CI Run `48466236457` completed successfully for commit `f192f3def60d652b9a1a58e9a4999f7e4ee3a810`. Its single workflow job completed lint and Debug APK assembly, JVM unit tests, KVM verification, Android 16 instrumentation, and install/launch smoke. Artifact: `rain-android-build`, ID `16363368994`.

This confirms the tested snapshot passes the repository workflow gates. It does not prove complete CSS Syntax Module Level 3 conformance or close B4. B4 remains DOING pending completion and review of component-value/block parsing and malformed-input recovery, supported selector/cascade edge cases, supported-property inheritance/computed-style semantics, and DOM-change style invalidation coverage. The explicitly excluded B4 features and all B5 layout/rendering work remain outside this acceptance gate. B5 must not begin until B4 acceptance is recorded.


## 40. B4 component-value parser update — 2026-12-10

The B4 CSS implementation now includes a bounded component-value parser over the existing tokenizer output. It preserves nested functions and simple blocks, treats mismatched closing tokens as ordinary component values until the expected closer is encountered, and records EOF-terminated functions/blocks as not closed. Input length, nesting depth, token count and component count are bounded. Regression tests cover nested function/block structure, EOF recovery, stray closing tokens and resource limits.

Implementation commits: source `43a54e2341861bfb650c396f45874c8ce8bce1ab`; tests `74eb11a40a0528b31683bb0b5fa88b8a5a599282`.

This is a scoped parser primitive, not a claim of full CSS Syntax Level 3 conformance. B4 still requires completed CI evidence and acceptance review of supported selector/cascade behavior, computed-style semantics and style invalidation. Pseudo-selectors, namespaces, conditional at-rule evaluation, custom properties/cascade layers, full property grammar and B5 layout/rendering remain excluded from this initial profile.


## 41. B4 failed CI diagnosis — 2026-12-10

Run `48481173715` failed at the JVM unit-test gate: two assertions had incorrect expected values. CSS string declaration values retain their quotes, and a selector that no longer matches exposes the supported initial `color: black` value. Both expectations were corrected in test-only commit `b54cb7ef4a6360d226962e15fccf1ff369db7269`. No production CSS code was changed for these failures. The corrected snapshot still requires a fresh CI run and the remaining B4 acceptance review; B4 is not closed.


## 42. B4 CI verification — 2026-12-10

The corrected test snapshot `b54cb7ef4a6360d226962e15fccf1ff369db7269` passed CI Run `48497547054` (attempt 2). Lint/Debug APK assembly and JVM unit tests passed; KVM version 12 was usable; Android API 36 instrumentation and install/launch smoke passed. Smoke observation reported a stable process for 30 seconds (PID `4906`). Artifact ID: `16377687408`.

This validates the CI workflow gates for this snapshot, not full CSS Syntax Level 3 conformance. B4 still requires code-level acceptance review; B5 must remain unstarted until that review is complete.


## 44. B4 child-list invalidation correction — 2026-12-10

A detached element is no longer reachable by traversing the former parent's subtree. Clearing only that subtree can leave the detached element's cached style based on selectors that depended on its former ancestor or sibling context. `invalidateAfterChildListChange(parent)` therefore clears the complete style cache. This is a conservative correctness choice for the current API, which receives the parent but not a snapshot of removed children. The regression test removes a `span` that matched `div > span` and verifies that its style is recomputed to the initial value.

Source commit: `f2dd7304db2892c60e18d5d97132bbb7c01fbe7c`; test commit: `4c6281388a3d18db9b7129889adb8e5bde430c46`; CI Run `48501216073` is pending. The change does not add automatic DOM mutation observation: the Browser/DOM integration must continue to call explicit invalidation methods. B4 remains DOING until the current CI result and the remaining approved acceptance review are complete. No B5 work is authorized by this correction.


## 45. B4 CSS Engine acceptance closeout — 2026-12-10

B4 is accepted as DONE for the owner-approved initial CSS Engine scope. The accepted branch snapshot is source commit `f2dd7304db2892c60e18d5d97132bbb7c01fbe7c` plus test commit `4c6281388a3d18db9b7129889adb8e5bde430c46` on `feature/browser-css-engine`.

CI Run `48501216073` completed successfully for the exact test commit. The workflow job completed lint, Debug APK assembly, JVM unit tests, KVM verification, Android 16 instrumentation, install/launch smoke and diagnostics artifact upload. The CSS test file contains 56 authored test cases.

Acceptance review:
- Tokenization and preprocessing cover the implemented CSS Syntax profile, including comments, CSS escapes, strings and EOF recovery, numeric/dimension/percentage tokens, URL tokens, CDO/CDC, and bounded token/input handling.
- Stylesheet/declaration parsing uses token boundaries and nesting-aware delimiter handling. The bounded component-value parser represents nested functions/simple blocks and malformed EOF closure state.
- Selector matching covers the approved type, universal, ID, class and attribute selectors and the four approved combinators. Specificity, attribute operators, malformed selectors and unsupported pseudo-selectors are tested.
- Cascade coverage includes specificity, source order, importance, inline style and the implemented CSS-wide keyword behavior within the single author-origin model.
- Computed-style coverage is intentionally limited to the explicit supported-property table and its initial/inherited values.
- Invalidation coverage includes attribute changes, sibling-dependent effects, child-list changes and detached-node cache clearing.

This closeout does not assert complete CSS Syntax Module Level 3 conformance or complete browser CSS support. Deferred/excluded capabilities remain: optional Unicode-range tokenization and broad WPT conformance coverage; pseudo-classes/elements; namespaces; conditional at-rule evaluation; custom properties and cascade layers; complete property grammar, shorthand expansion and variable substitution; full computed-value resolution and multi-origin cascade; automatic DOM mutation observation; and integration with layout/renderer. At-rules are currently skipped. Callers must explicitly invoke the style invalidation APIs after DOM mutations.

B5 remains the next phase and is not included in this B4 acceptance. No PR was opened or merged; no main-branch, dependency, build/workflow, release, signing, updater or APK distribution changes were made. Physical-device testing remains a separate post-update record.


## 46. B5 implementation note — initial layout and software raster slice (2026-12-10)

Owner-approved adapter decision: Android SDK `Paint` and `Canvas` may be used for text measurement/font metrics and software pixel rasterization. They do not own CSS layout, box geometry, line breaking or display-list semantics.

The first implementation slice on `feature/browser-layout-renderer` adds:
- A bounded viewport and document traversal profile.
- Initial block/inline DOM traversal using B4 computed styles.
- A basic box geometry result and display commands for fills and text runs.
- Grapheme-boundary text segmentation for line wrapping, with glyph measurement from Android `Paint`.
- Software ARGB_8888 bitmap output through Android `Canvas` and `Paint`, capped at 32 MiB per frame and 4096 pixels per viewport dimension.
- Initial unit tests for geometry/text commands, Thai line wrapping, raster output and budget rejection.

This is an implementation slice, not B5 acceptance. It does not implement full CSS formatting contexts, nested inline style preservation, word-break/white-space behavior, bidi, vertical writing, replaced elements, tables, floats, flex/grid, intrinsic sizing, images or accessibility geometry. It also does not yet connect document loading to RendererService or deliver pixel frames over PFD IPC to Browser Host. Pixel golden baselines and target-device measurements remain required. No new dependency or architecture/process privilege was added.


## 47. B5 implementation note — bounded pixel-frame IPC (2026-12-10)

The initial pixel-frame path now has a typed AIDL callback from the isolated Renderer to Browser Host. The Host registers its callback through the session manager. The Renderer publication entry point requires an initialized session and the active document generation. Pixel bytes travel over a PFD pipe and use explicit RGBA_8888 row encoding rather than relying on platform-native integer byte order.

The Host receive utility validates the existing frame header against the expected generation, viewport dimensions and byte budget before allocating a bitmap. It requires tightly packed RGBA rows, reads the declared bytes exactly, rejects truncated and trailing data, and closes the received descriptor on both success and failure.

Current caps: 4096 pixels per dimension and 32 MiB per frame. These are implementation safety caps, not device-derived performance budgets. The callback/transport is not yet connected to a completed document-render loop or Browser UI presentation. Timeout/cancellation/backpressure integration, pixel golden baselines, adversarial tests and target-device measurements remain outstanding. The Android Build workflow was not modified; this branch is not included in its push-trigger branch list, so CI has not run for this B5 snapshot.


## 48. B5 implementation note — first isolated static-document render path (2026-12-10)

The isolated Renderer now accepts a typed viewport update bound to the active protocol session and document generation. For a bounded `LOAD_DOCUMENT` stream, it parses local HTML with the existing E0 parser, collects inline `style` blocks, computes styles with the B4 CSS engine, creates the initial B5 layout/display list, rasterizes an ARGB_8888 bitmap and sends RGBA_8888 rows to the Host over the registered PFD callback.

The initial visual profile hides document metadata and script/style nodes. It does not execute script, access the network, load external resources, handle forms or claim arbitrary website compatibility. Existing E0 parser and B4 CSS scope limitations apply.

Frame output uses a bounded writer executor and cancellable transfer handle. The active stream can cancel a frame transfer; renderer shutdown closes active streams and the frame writer executor. The host must still implement a real UI presentation adapter, and golden pixel baselines, adversarial lifecycle coverage and target-device measurements remain outstanding. The current Android Build workflow does not trigger on this feature branch, and it was not changed without separate approval.


## 49. B5 implementation note — static document path and cancellable frame transfer (2026-12-10)

The Renderer-side static document path is now connected: Host viewport updates are validated through the session envelope; bounded `LOAD_DOCUMENT` bytes are parsed with E0; inline style blocks feed B4; B5 layout/display commands feed software rasterization; and RGBA_8888 frame rows return through the AIDL PFD callback. The Host frame receiver validates the generation, geometry, stride, format and byte count before creating its bitmap.

Frame delivery uses a bounded writer executor and a cancellable transfer handle. Stream cancellation and Renderer shutdown close the writer descriptor; frame transfer has a bounded deadline. This remains an initial local static-document implementation, not arbitrary web browsing. Host UI presentation, external resource loading, script execution, full CSS layout conformance, complete Thai shaping/line breaking, pixel goldens, adversarial cancellation tests and target-device measurements remain deferred.


## 50. Historical B5 implementation and Firefox-reference audit — 2026-12-10 (pre-closeout checkpoint)

At this historical checkpoint B5 remained DOING. This audit snapshot was superseded by the scoped B5 acceptance in §54; its findings and failed CI evidence remain preserved as history, not current status.

### CI evidence

- Exact tested HEAD: fdb58fc2049ba7008088d5458508fb583419838f.
- CI Run 48541078536 (#1728) completed FAILURE. Lint and Debug APK assembly passed; 132 JVM tests completed with one failure: LayoutEngineTest.wrapsThaiTextAtGraphemeBoundariesWithoutDroppingCharacters at line 46.
- Test XML shows text concatenation equality passes, but distinct text baselines remain one: the layout emits one line. RendererFrameTransportTest passed all 3 tests, so the latest PFD descriptor ownership correction is verified at unit-test level.
- KVM and Android 16 instrumentation were skipped after the JVM gate failed. Artifact 16404540446.

### Confirmed implementation gaps and defects

1. **Thai line breaking:** the current fallback is not a Thai dictionary line-break algorithm or a complete Unicode grapheme implementation. It groups code points with combining marks but separates Thai spacing leading vowels from following consonants. measuredFragmentWidth accepts any positive Paint width, so a very small positive measurement can bypass the fallback; this is the leading hypothesis for the Robolectric one-line failure, not proven without numeric measurement diagnostics. The current per-fragment draw commands also lack evidence of correct full-run shaping.
2. **CSS display override:** CssStyleEngine supplies initial display:inline; LayoutEngine.displayFor treats inline as “not explicitly set” and applies semantic tag defaults. An explicit display:inline on a semantic block element therefore cannot override the default.
3. **Visibility semantics:** layoutBlock drops visibility:hidden nodes from layout entirely. Visibility should suppress painting while retaining geometry; descendants may override inherited visibility.
4. **Nested inline content:** inline descendants are flattened to textContent, losing nested DOM boundaries and per-element computed styles.
5. **Background stacking:** placeholder fill commands are matched by x/y and zero height only. Nested boxes sharing an origin can replace the wrong background command; fallback insertion at index zero can change stacking order.
6. **Frame freshness:** RendererFrameHeader has document generation but no frame sequence or viewport revision. This does not satisfy §21.3's frame-sequence contract or §26's stale-frame dropping rule. The Host receiver currently validates maximum dimensions, not an exact current viewport, so a frame from an older viewport in the same document generation cannot be distinguished reliably.
7. **Host presentation:** the real Browser Host UI adapter is not implemented. The instrumentation test reads the PFD and checks for a red pixel, but the Browser UI does not yet present the frame. This leaves the host-owned bitmap/surface presentation requirement in §23.3 incomplete.
8. Pixel golden baselines, adversarial cancellation/backpressure coverage and target-device performance/memory measurements remain open B5 acceptance items.

### Firefox Android reference findings

- The supplied ZIP's nested ARM64 split contains 20 native libraries, including libxul.so (154,849,240 bytes). The archive does not provide readable Gecko native layout or text-shaping source; Gecko's internal line-breaking and shaping algorithms cannot be audited from this APK.
- Decompiled Android Java classes show the platform graphics bridge: SurfaceAllocator and RemoteSurfaceAllocator manage per-client surface handles and Binder death cleanup; GeckoSurface parcels Android Surface objects; GeckoSurfaceTexture tracks use counts and GL-context attachment; the GPU process owns compositor surfaces.
- These classes document Android surface lifecycle and process handoff, not Gecko's internal layout algorithm. RAIN's PFD raw-pixel frame path is intentionally different and matches the RAIN-specific contracts in §§21.5 and 23.3. Do not replace it with Firefox's Surface path without a new owner-approved architecture decision.

At this 2026-12-10 checkpoint no source changes were made during the diagnosis and B5 remained DOING. The Thai wrapping issue was subsequently corrected and the scoped B5 gate passed in CI Run #1791, as recorded in §54. The historical attempt limit was not bypassed and no assertion was weakened.


## 51. Owner-approved selective Mozilla source reuse (2026-12-10)

This section records the owner's latest decision and supersedes conflicting earlier statements in this document that prohibited all copying/adaptation of Mozilla source code or prohibited SpiderMonkey as an Engine component.

### 51.1 Approved direction

- RAIN may copy and adapt selected source files/components from the official Mozilla Firefox source repository after source-level technical, license, dependency and security review.
- This is selective source reuse. It is not permission to embed GeckoView, the complete Gecko engine/libxul, the complete Fenix app, or unreviewed third-party code.
- RAIN retains its own Browser Product, Engine API, process model, security boundary, integration contracts and product identity.
- Do not use decompiled APK source or Mozilla product/UI assets.
- Source audit baseline: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. Each imported file must be pinned to a source path and commit.

### 51.2 Named RAIN components

- **INSEE — JavaScript Engine:** SpiderMonkey is the first Mozilla source candidate. The RAIN-facing adapter and lifecycle remain RAIN-owned. Public JSAPI, Android aarch64 build, per-thread JSContext ownership, GC limits, JNI and dependency closure must be reviewed before adoption.
- **SINGTO — Rendering Engine:** WebRender is a candidate rendering backend, not a complete layout engine. Its Rust/Cargo build, graphics backend, software compositor, font dependencies and Android integration must be reviewed. The name SINGTO remains the RAIN component name; it does not imply that all layout/CSS/text shaping is supplied by WebRender.
- HTML parser, Stylo/CSS, Gecko layout, text shaping/line breaking and networking are separate source-family decisions. No source family is approved by association with SpiderMonkey or WebRender.

### 51.3 Existing architecture contracts remain active

Unless separately amended and approved:
- Browser Host/Core remain in the primary app process.
- One isolated Renderer process remains assigned per live top-level tab.
- Renderer remains untrusted and receives no privileged filesystem, network, permission or credential access.
- Host-brokered networking/storage/permissions and the existing versioned IPC contract remain in force.
- The Renderer-to-Host pixel-frame transport remains bounded PFD streaming with host-side validation and host-owned presentation. Do not replace it with WebRender's direct GPU/Surface path without a separate documented owner decision.
- Do not send Cookie, Authorization, Token, Referer, request headers or credentials over Core messages or Renderer IPC.
- No telemetry, Glean, Nimbus, Adjust, Sentry, analytics or browsing-data exfiltration. Any optional feature or transitive dependency that introduces these must be excluded.
- The existing arm64-v8a ABI constraint remains.

### 51.4 Toolchain and implementation gate

The previous Kotlin/JVM-only baseline is no longer sufficient to assume for every Engine subsystem. SpiderMonkey and WebRender introduce native C++ and Rust build surfaces. However, the source-reuse decision does not by itself approve a particular NDK, Rust/Cargo/JNI configuration, new Gradle dependency, workflow/script change or ABI expansion.

B1 must complete source-family and per-file license/dependency review. B2 must then specify and receive owner acceptance for:
- the exact SpiderMonkey/WebRender source components and pinned revisions;
- native build toolchains, versions and host/target configurations;
- JNI/FFI boundaries and Renderer lifecycle/thread ownership;
- telemetry-free feature configuration;
- license notices, source availability and third-party inventory;
- APK/native size, memory, performance and CI/build budgets;
- the compatibility strategy for the existing E0 parser, B4 CSS and B5 layout/render path.

No imported source, new dependency, native build configuration or production code is authorized by this addendum alone. The next permitted work is the source and architecture audit described in ENGINE_RESEARCH.md §33.



## 52. Source-derived runtime integration constraints (2026-12-10)

This section supplements §51 with constraints found by inspecting the pinned Mozilla source. It does not authorize production code or change the existing IPC contract.

### 52.1 INSEE / SpiderMonkey lifecycle

- SpiderMonkey's source build defines a separate `js` library target and exports a public JSAPI surface.
- The runtime must be initialized once per isolated Renderer process. The inspected source states that SpiderMonkey cannot currently be initialized, shut down and initialized again within the same process.
- Every JS/Wasm execution thread requires its own JSContext. A context must be destroyed on its creating thread; initial library/context initialization must be single-threaded.
- Promise/microtask processing must be integrated with the RAIN HTML event loop. The embedder must install async task callbacks or use the internal job queue and call its job-drain API at the correct event-loop points. Async tasks must be cancelled/shut down before context/process teardown.
- INSEE must not treat SpiderMonkey as a complete browser runtime: RAIN still owns DOM/WebIDL bindings, host hooks, web APIs, origin/security integration and the HTML event loop.
- The JSAPI revision is pinned with the source revision; do not assume older embedding examples match the current API.

### 52.2 SINGTO / WebRender and SWGL

- WebRender consumes a display list and performs rendering/compositing; it does not provide HTML parsing, CSS cascade or layout.
- SWGL is a software rasterizer/fallback backend for WebRender. Its source has a separate Rust/C++ build surface.
- The optional WebRender `gecko` feature brings Glean-related dependencies and is prohibited for RAIN.
- Before adoption, prove an Android arm64 software output/readback path that fits the existing bounded PFD frame contract. Until then, the existing host-validated PFD transport and no-Surface rule remain unchanged.
- SINGTO therefore comprises a RAIN-owned layout/display-list boundary plus any approved WebRender/SWGL backend; it is not synonymous with WebRender alone.

### 52.3 Gate

Historical B2/B1 open-gate note from the source-reuse review checkpoint. Superseded by B1 closure in ENGINE_RESEARCH.md §49 and B2 architecture closure in §57. Runtime N4/N6/N9 and production-source authorization remain separate.



## 53. SINGTO candidate readback path (2026-12-10)

The pinned WebRender source exposes a renderer-thread pixel readback API, and Mozilla's binding calls it after rendering on the render thread. The Gecko integration can configure a native `SwCompositor` using SWGL when its software option is enabled.

A candidate RAIN integration is therefore:
1. Run one WebRender instance and its render thread inside the isolated Renderer process.
2. Configure a software GL/SWGL backend, if Android arm64 support is proven.
3. After the render call, read RGBA pixels on the required render thread into a bounded RAIN-owned buffer.
4. Pass the pixels through the existing validated PFD frame transport.

This does not yet prove that SWGL's final composed target is readable in the Android configuration or that it can run without a hardware surface. The next research/build spike must verify final-target readback, orientation/stride/alpha, deterministic golden output, thread/memory/performance budgets and multi-tab behavior. The Gecko `gfx/webrender_bindings` layer must not be copied wholesale; RAIN needs its own minimal FFI adapter.

Until that proof and owner acceptance, the existing software raster/PFD implementation and no-Surface security boundary remain unchanged.


## 54. B5 acceptance closeout — 2026-12-11

B5 is accepted as DONE for the first bounded static-renderer implementation. This acceptance is limited to the architecture's B5 deliverables (layout, text metrics, software raster, PFD frame transfer and Host Compose presentation); it is not a claim of full browser capability, web-platform conformance or Firefox parity.

### 54.1 Verified implementation

- Exact tested branch HEAD: 3856245f434e4e08d34bbd5bf5d9f5e4cbf02517.
- CI Run #1791 (ID 48702682748) completed SUCCESS: Lint and Debug APK build; 151/151 JVM tests; KVM acceleration; 32/32 Android 16 instrumentation tests; install/launch smoke with stable PID for 30 seconds. Diagnostics artifact: 16480714740.
- The isolated Renderer consumes bounded local LOAD_DOCUMENT HTML, reuses the accepted E0 parser and B4 CSS profile, runs the initial B5 layout/display-list and software raster path, and returns explicit RGBA_8888 pixels through the existing PFD IPC contract.
- RendererFrameHeader carries document generation, frame sequence and viewport revision. The Host Presenter validates exact expected generation/revision/dimensions, rejects non-monotonic frames, decodes off the Binder thread, bounds one in-flight frame, and closes rejected/stale descriptors.
- Host frame reads have a 5-second deadline. A viewport change or Presenter close closes the active descriptor. Android 16 instrumentation proves a stalled read times out and a second frame is rejected/closed while the first frame is in flight.
- RendererProcessManager now returns the authoritative monotonic viewport revision after a successful service update; the session stores the matching revision. Android 16 instrumentation verifies revisions 1 then 2.
- RendererFrameView is the Host-owned Compose presentation surface. A Compose UI test confirms a validated Host bitmap is actually presented by that composable; the isolated-process instrumentation also verifies that the Renderer sends pixels into the Presenter.
- Pixel coverage includes exact RGBA primary-color round-trip, deterministic layout/raster pixel assertions, and cancellation/backpressure/deadline tests.

### 54.2 Scope limits and separate QA

- The accepted Renderer profile is static local HTML/CSS only. JavaScript, network/resource loading, external stylesheets/images, form actions, complete CSS formatting contexts, full Thai shaping/dictionary line breaking, bidi/vertical writing, replaced elements and accessibility geometry remain future work.
- The reusable Compose frame surface is verified. The full Browser chrome/navigation and Browser feature-module wiring are not part of B5 and must be implemented in the appropriate Browser product phase; do not describe the app as a complete browser.
- Target-phone performance/memory measurements remain separate post-update device QA under the owner's direction. They do not hold GitHub/CI completion, and no physical-device benchmark is claimed here.

### 54.3 Next-phase gate

B5 completion does not bypass the still-open B1/B2 gates. B1 must complete source-family, file-level license and dependency-closure review; B2 must accept the native/runtime/toolchain/process architecture before production JavaScript Engine work begins. B6 remains blocked until those gates are accepted. No SpiderMonkey/WebRender source import, native dependency, JNI/FFI or toolchain change is authorized by this B5 closeout.


## 55. B0–B5 impact audit and architecture reconciliation — 2026-12-11

### 55.1 Current decision hierarchy

The owner's 2026-12-10 decision allowed selected official Mozilla source components to be evaluated for possible reuse. The later clarification establishes RAIN-owned Browser Engine implementation as the primary requirement: Firefox is a study/reference source, not a codebase to copy wholesale. No source import or production dependency is currently approved. Any individual component proposed for reuse requires separate technical, provenance, license, dependency, security and integration review plus explicit approval. This does not authorize GeckoView, complete Gecko/libxul, Fenix or Android WebView embedding.

- Do not use decompiled APK code or Firefox product/UI assets.
- SpiderMonkey is the INSEE source candidate; WebRender + SWGL are SINGTO backend candidates. Neither is imported or build-approved yet.
- HTML parser, Stylo/CSS, Gecko layout/text, line breaking and networking each require separate source-family and dependency review.
- Kotlin remains the Host/Product/Core baseline. Native Engine toolchains require B1/B2 completion and explicit owner acceptance.
- Existing isolated Renderer process, Host-brokered privileged access, PFD raw-pixel frame transport, arm64-v8a ABI and no-telemetry/security boundaries remain active.

### 55.2 Phase impact and disposition

| Phase | Verified result | Current interpretation |
|---|---|---|
| B0 | Browser branch merge-base is integration/core-s1-s9 at 1c8115651981df68c10b7d2bb68b36bea884c8cd; Browser branch is 292 commits ahead, 0 behind at the 2026-12-11 comparison snapshot. PR #106 is still Draft/Open/Unmerged with integration/core-s1-s9 as head and main as base. PR #105 is also Draft/Open/Unmerged. | B0 DONE for branch/gate setup only. Core is not merged into main. |
| B1 | Full archive/14-area research baseline exists; source audit currently covers initial SpiderMonkey, WebRender/SWGL and selected HTML parser files. | DOING. Per-file source/license/generator/transitive dependency closure and source-family review are incomplete. |
| B2 | Architecture revision 1.0 established the RAIN Host/isolated Renderer/IPC/PFD baseline. | Historical checkpoint: DOING. Current revised architecture specification is DONE in §57; N4/N6/N9 remain separate gates. |
| B3 | Isolated Renderer bootstrap, IPC v1 skeleton and custom E0 parser/DOM proof-of-concept passed CI. | DONE as bootstrap prototype only; not final Firefox-aligned HTML parser. |
| B4 | Custom scoped CSS profile passed its CI acceptance gate. | DONE as initial CSS prototype only; not Stylo or Firefox CSS parity. |
| B5 | Custom bounded static renderer, software raster, PFD transport and Host Compose presentation passed CI Run #1791. | DONE as first static-renderer prototype only; not Gecko layout or WebRender/SWGL. |

### 55.3 Required compatibility work

Before B6, B1/B2 must explicitly decide whether each current prototype is retained, adapted, replaced or deferred. No code is to be silently discarded. Any imported source must have a pinned source SHA/path, exact license and notice obligations, generator/build requirements, full dependency closure, security review, local patch record and reproducible test evidence.

B6 remains blocked until the revised B1/B2 gates are complete and accepted. This audit does not authorize source imports, toolchain/dependency/JNI/FFI changes, IPC/PFD changes, workflow edits, Core changes, PR merges or releases.

## 56A. B1/B2 source-level decisions and integration gates — 2026-12-11

### 56A.1 Host and process ownership

- Keep Kotlin/Android as the Host/Product/Core implementation baseline. Host remains the authority for network access, permissions, application storage, download/media services and other privileged capabilities.
- Keep untrusted page parsing, DOM, script execution, style/layout and rendering inside the isolated Renderer process. Native runtime libraries, if later approved, load only in that process; no JSContext, DOM pointer, native pointer or renderer-owned descriptor is shared as an unvalidated object across Binder.
- A JSContext and its GC/runtime state must be owned by one explicit renderer runtime thread. All JSAPI entry, GC-sensitive operations, Promise job scheduling and shutdown must obey SpiderMonkey's thread/GC contracts. JS values never cross Binder; messages cross only as bounded serialized data.
- Promise jobs/microtasks must be connected to a RAIN-owned event loop. SpiderMonkey's embedding hooks do not replace RAIN's DOM event loop, timers, task sources, navigation lifecycle, WebIDL or origin policy.
- Do not change AIDL, PFD frame format, process manifest, Gradle/NDK/Rust/Cargo/JNI configuration or ABI in this audit. Any later integration must preserve arm64-v8a only and the existing 32 MiB frame/viewport bounds unless a separate owner-approved spec changes them.

### 56A.2 INSEE — SpiderMonkey source candidate

- Candidate source pin: Mozilla Firefox commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`; representative files include `js/src/moz.build` (`d03a55327d189fbe8d54db33ab92fbc6f7ac9cdf`), `js/public/Initialization.h` (`26578b6efd93302376c40430d01646e694880e5e`), `js/public/Context.h` (`2f2f0f202bea2ea0475ac0c8550fd89c4d95dda6`) and `js/public/Promise.h` (`564dee8caebec4a42f2d510c1e08aa8c822a23e3`). These files carry MPL-2.0 notices.
- The public API exposes initialization/shutdown, contexts and Promise job/event-loop hooks; it is a C++ embedding API, not a Java/Kotlin library.
- `js/src/moz.build` includes GC, JIT and WASM source directories and Mozilla platform integration (including Intl and zlib configuration); it also contains Glean-related build references. A RAIN build must explicitly exclude telemetry/Glean and audit the complete native dependency/build closure.
- Upstream documents an Android aarch64 target, but the documented path uses Mozilla `mach bootstrap`, Mozilla's Android NDK/toolchain setup and `--target=aarch64-linux-android`. This is not evidence of a standalone Gradle/NDK drop-in library.
- Decision: retain SpiderMonkey as the preferred INSEE source candidate, but mark build integration NOT ACCEPTED until a minimal telemetry-free arm64 build, exact link closure, JNI boundary, runtime-thread ownership, GC/memory limits and reproducible test suite are demonstrated. No import or build-system change is authorized yet.

### 56A.3 SINGTO — WebRender/SWGL source candidate

- Candidate source pin is the same Mozilla commit. `gfx/wr/Cargo.toml` is a workspace containing WebRender, API and developer/test members; `gfx/wr/webrender/Cargo.toml` has its own Rust dependencies and build script. `gfx/wr/swgl/Cargo.toml` builds SWGL through `build.rs`, `cc`, `glsl-to-cxx` and `webrender_build`; shader generation is part of the build.
- Gecko's `gfx/webrender_bindings/RenderThread.cpp` and `WebRenderAPI.cpp` are not standalone bindings: they depend on Gecko `nsIThread`, compositor/layers, SharedSurfaces, GLContext, Gecko profiler/crash reporting and Android surface integrations. They must not be copied as the RAIN adapter.
- SWGL is a software OpenGL implementation used by WebRender; it is not a DOM/layout engine. The pinned WebRender `Renderer` exposes `read_pixels_into` and `read_pixels_rgba8` against `ReadTarget::Default` in RGBA8, but this API alone does not prove that Android SWGL can initialize and read the final composed target without a hardware Surface.
- Decision: retain WebRender/SWGL as a SINGTO backend candidate only. Before adoption, isolate the minimum Cargo workspace, build scripts/shader generator and transitive licenses, then prove Android arm64 SWGL initialization and final-target readback, stride/orientation/channel order/alpha and bounded RGBA transfer into the existing PFD contract without Gecko Surface bindings. The renderer-thread readback API is confirmed in source; the Android SWGL-to-PFD proof is still open. No import or dependency change is authorized yet.

### 56A.4 HTML parser source candidate

- Mozilla's `parser/html/javasrc` contains a snapshot of Java sources for the HTML parser. Its README explicitly says the snapshot was produced by Mozilla's Java-to-C++ translator and points to `parser/html/java/README.txt` for generation.
- The tokenizer/tree-builder Java source headers use the MIT license notice. The generated C++ build target in `parser/html/moz.build` is compiled into Gecko's `xul` library and uses Gecko DOM/atom/tree-operation glue; generated C++ is therefore not a standalone parser drop-in.
- The generation instructions fetch upstream validator/htmlparser and javaparser sources, run a Java-to-C++ translator, and generate named-character tables. The generator, fetched source revisions, all Java support classes and exact license closure are not pinned by the snapshot alone.
- Decision: investigate direct use/adaptation of the Java source snapshot as the most plausible standalone HTML parser reuse candidate. Do not import yet: first enumerate all required Java classes/resources, pin upstream source and generator revisions, confirm Android API compatibility, verify licenses for every fetched/generated file, and run HTML5 tree-construction differential tests against the existing RAIN parser.

### 56A.5 CSS, layout and text source families

- Stylo's `servo/components/style/Cargo.toml` is MPL-2.0 and uses Rust edition 2024. Its build script runs Python property generation. The crate depends on Mozilla DOM Rust, static preferences, Servo support crates and, for Gecko mode, XPCOM/nsstring, mozbuild, bindgen and Gecko profiler. `servo/ports/geckolib/Cargo.toml` confirms additional DOM, IPDL, XPCOM and profiler dependencies.
- Gecko layout build files place layout sources in `xul` and include DOM, XUL and style internals. This is not a small independent layout library that can be copied into the current Kotlin Renderer.
- Gecko line-breaking sources are C++/ICU/Intl-integrated. The current B5 Android `BreakIterator`/grapheme fallback is not equivalent to Gecko line breaking; any reuse needs separate ICU/data/build/license review and Thai differential tests.
- Decision: do not import Stylo, Gecko layout or Gecko line-breaking files as isolated components. Keep B4/B5 prototypes while evaluating either a much larger native dependency closure or smaller standards-focused components. No source import/toolchain change is authorized.

### 56A.6 Networking

- Firefox's Necko is integrated with Gecko/XPCOM and NSS/NSPR. RAIN's accepted architecture keeps privileged HTTP(S), TLS validation and network permission decisions in the Host.
- Decision: do not port Necko as part of B1/B2. Preserve host-brokered networking and define a bounded resource request/response protocol in a future approved integration spec. No network capability is added to the isolated Renderer by this audit.

### 56A.7 B2 acceptance gates

B2 cannot close until all of the following are evidenced and owner-reviewed:

1. A source manifest with pinned repository commit, exact paths and blob SHAs for every imported file.
2. Per-file license and copyright audit, including transitive source, generator, generated output and third-party crate notices.
3. Reproducible arm64-v8a build plan and telemetry-free configuration; exact NDK/Rust/Cargo/compiler/linker versions and native library outputs.
4. Runtime-thread, event-loop, GC, shutdown, cancellation, process death/restart and memory-budget design for INSEE.
5. SINGTO display-list producer and SWGL readback-to-PFD proof with strict byte/stride/orientation/alpha validation.
6. Explicit retain/adapt/replace/defer disposition for B3 E0, B4 CSS, B5 Layout and B5 software raster, with regression/differential tests.
7. Owner acceptance before any native dependency, build workflow, JNI/FFI, source import or IPC contract change.

B6 remains BLOCKED. The current B3–B5 prototypes remain preserved and accepted only within their documented scopes.



## 56. Revised B2 source-reuse architecture proposal — 2026-12-11

This is the current architecture proposal derived from the pinned source audit. It supersedes the Kotlin-only Engine assumption in §12 but does not authorize source import or native build changes.

### 56.1 Host and Renderer ownership

- Browser UI, tab/navigation state, Core contracts, network/credential broker, profile/storage broker and permission prompts remain in the primary app process and Kotlin/JVM 17.
- Each live top-level tab receives one Android isolated Renderer service instance. The current implementation declares the service as isolated and uses `bindIsolatedService` with a unique instance name; the Renderer accepts one negotiated session.
- Renderer receives bounded document/resource data and capability-scoped inputs only. It does not receive credentials, filesystem paths, app secrets or unrestricted network access.
- Keep arm64-v8a, no telemetry, no GeckoView/whole Gecko, no Firefox UI assets and no changes to the existing IPC/PFD contract.

### 56.2 INSEE — provisional SpiderMonkey embedding model

- Preferred source candidate: SpiderMonkey public JSAPI at the pinned Mozilla revision.
- Initialize SpiderMonkey once in each isolated Renderer process. Create the page's JSContext on one dedicated JS thread after process initialization; destroy it on that same thread. Do not attempt to initialize/shut down/reinitialize SpiderMonkey multiple times inside one process.
- RAIN owns the document event loop, task sources, microtask checkpoints, DOM/WebIDL bindings, Web APIs, origin/security hooks, page lifecycle, cancellation and error reporting.
- Do not pass JSContext, JSObject or rooted JS values through Binder or across arbitrary worker threads. Native callbacks must be marshalled onto the owning JS thread.
- Candidate build requires C/C++ and Mozilla's generated build system, Rust support for `jsrust`, zlib and other dependencies. Exact Android NDK/Rust versions, minimal build closure, Glean exclusion and JNI adapter are still open B1/B2 gates.

### 56.3 SINGTO — provisional WebRender + SWGL backend

- Preferred rendering-backend candidate: WebRender with the `sw_compositor` feature and SWGL, without the `gecko` feature or Gecko bindings.
- RAIN still owns HTML/DOM/CSS/layout and must produce a compatible WebRender display list. WebRender does not replace the layout engine.
- WebRender's source exposes default-framebuffer readback as RGBA8. Its coordinate documentation notes the OpenGL framebuffer Y flip. The RAIN adapter must explicitly normalize row orientation, channel order, alpha semantics, stride and viewport before writing the existing PFD frame stream.
- Run WebRender render/backend/worker threads only inside the isolated Renderer process. Keep SWGL's single-threaded raster execution on the render thread; all GL/SWGL calls must obey its context/thread ownership.
- Exclude WebRender's `gecko` feature, Glean and Firefox-specific bindings. The `gleam` GL abstraction is not Glean telemetry.
- The Android arm64 SWGL initialization and actual PFD readback are unproven. No native dependency or source import is authorized until the feasibility test passes and the owner accepts the toolchain.

### 56.4 B3/B4/B5 compatibility disposition

| Existing prototype | Current disposition | Later integration rule |
|---|---|---|
| B3 E0 parser/DOM | Retain as verified bootstrap/test fixture. | Do not claim HTML5 parity. Replace/adapt only after a reproducible parser source/generator/license chain and RAIN DOM adapter are accepted. |
| B4 CSS | Retain as initial scoped CSS prototype. | Stylo remains deferred; no full crate import until the Servo/Gecko dependency and generated-property closure is reviewed. |
| B5 layout/software raster | Retain as first static-renderer prototype and regression baseline. | WebRender may replace only the raster/backend portion after display-list and PFD proof; it does not supply layout. Gecko layout files are not portable as isolated cherry-picks. |

### 56.5 Approval and implementation gates

1. Complete B1 dependency/license/source closure for the preferred candidates and publish the exact source manifest.
2. Complete B2 toolchain versions, JNI/FFI boundary, runtime/thread lifecycle, build configuration, telemetry exclusions and resource budgets.
3. Build and test the candidate libraries for Android arm64 with reproducible artifacts and no change to the existing app ABI or release workflow.
4. Prove WebRender/SWGL output can be read into the existing PFD contract with correct pixels and bounded memory.
5. Obtain owner acceptance before adding NDK/Rust/Cargo/JNI/FFI configuration, new native dependencies or Mozilla source files.

This §56.5 gate list is superseded by §57. B1 and B2 are DONE at their documented scopes; N4/N6/N9 remain open. B6 remains BLOCKED.


## 57. B2 architecture specification — final decisions and closure (2026-12-12)

**Status: B2 DONE — architecture specification and implementation plan closed.** This is not a production-readiness declaration, source-import approval, native runtime pass or B6 authorization. This section supersedes conflicting open-gate/status wording in §§18, 30 and 56A.5–56A.7.

### 57.1 Product and process architecture

- RAIN owns Browser product, Engine API, DOM/Web APIs, page lifecycle, event loop, layout and integration adapters. Firefox is a behavioral/source reference; no GeckoView, complete Gecko/libxul, Fenix, Android WebView or whole-engine embedding.
- Browser UI/state, tabs/navigation authority, Core integration, NetworkBroker, ProfileStorageBroker and PermissionBroker remain in the primary app process (Kotlin/JVM 17).
- One isolated Android Renderer service instance per live top-level tab; exactly one negotiated page/session per renderer process. Unique opaque isolated-service instance names; no shared isolated binding and no fallback to the privileged app process.
- Renderer receives bounded document/resource streams and capability-scoped inputs only. It has no direct network/socket, app filesystem, persistent profile store, Core bus, credentials, raw headers, app secrets or privileged Android UI/permission access.
- Cross-origin iframe/site isolation, workers and service workers are deferred until a separate origin/process model and acceptance tests exist.

### 57.2 Stable host/renderer contract

- Keep existing AIDL v1 and PFD frame protocol. No message schema, protocol version, Binder limit, stream framing or descriptor ownership change is part of B2.
- Binder carries typed bounded control messages and PFD handles only. Control ceiling 16 KiB; URL ceiling 8 KiB UTF-8. Large document/resource/frame payloads use bounded PFD streams, never inline Parcels or filesystem paths.
- Host is authoritative for IDs, navigation, URL canonicalization, origin policy, redirects, TLS, cookies, authentication, storage, permissions and optional module events.
- No arbitrary headers, Cookie, Authorization, Proxy-Authorization, Token, raw Referer or client secrets cross IPC/Core.
- Frame handoff remains software pixel data through PFD. Host validates generation, viewport, dimensions, stride, overflow, pixel budget and exact byte count. No renderer-owned Surface/SurfaceControl/GPU handle in the initial design.

### 57.3 INSEE — JavaScript runtime

- Preferred source candidate: SpiderMonkey public JSAPI at Mozilla revision 931381b1133c7a436c9a9c63fb8d6fd100f65b51. This is build-feasibility evidence, not permission to import or redistribute the current binary.
- Initialize one SpiderMonkey process runtime inside each isolated Renderer process. Bind one JSContext to one dedicated JS owner thread for that renderer session. All JSAPI calls, roots/handles and native callbacks stay on that thread; no JS values or contexts cross Binder or arbitrary worker threads.
- Each document generation gets a fresh document global/realm under the session context. Navigation replacement invalidates the old generation, cancels its task sources and rejects stale callbacks. Workers and cross-origin execution contexts are deferred.
- RAIN owns task-source scheduling, microtask checkpoints, DOM/WebIDL bindings, Web APIs, timers, navigation cancellation, permission/origin hooks and exception reporting. SpiderMonkey does not own the browser event loop or Android lifecycle.
- GC is requested/scheduled through the JS owner thread and bounded by measured memory pressure. Shutdown: stop accepting work; cancel tasks/host requests; invalidate generation; drain bounded callbacks; release roots/realm/context on the JS thread; destroy runtime and perform process-level shutdown exactly once. If orderly shutdown fails, terminate the isolated process and let Host recover the tab; never reuse a partially torn-down runtime.
- JNI/FFI is a narrow Renderer-local adapter only. No Android Context, Binder object, host capability or Java/Kotlin object graph is exposed to page scripts. Exact JNI implementation remains N4/B6 work.
- No JIT, WebAssembly, workers, service workers or full Web API conformance claim until N4 and conformance tests prove each capability. The build harness optimization flag is not proof that these capabilities are enabled or safe in the app.

### 57.4 SINGTO — rendering architecture

- Preferred backend candidate: WebRender 0.62.0 with SWGL, sw_compositor and static_freetype, without Gecko bindings or Glean.
- RAIN HTML/DOM/CSS/layout remains the display-list producer. WebRender is a rendering backend, not parser, CSS engine, DOM or layout engine. Do not replace B5 layout with WebRender or cherry-pick Gecko layout.
- WebRender/SWGL runs only inside the isolated Renderer process. SWGL/context-sensitive operations stay on the designated render thread.
- Readback adapter normalizes RGBA channel order, alpha semantics, row orientation/framebuffer Y flip, stride and viewport; validates byte limits and writes the existing PFD RGBA stream. No Android Surface/GPU handle crosses the boundary.
- N5 proves standalone Android ARM64 build and feature/license closure only. Android initialization, actual display-list rendering, final-target pixel readback and end-to-end PFD delivery remain N6.

### 57.5 Parser, CSS, layout and source dispositions

| Subsystem | B2 decision | Evidence boundary / next gate |
|---|---|---|
| HTML parser | Retain RAIN E0/B3 as bootstrap only. The 52-file validator/htmlparser subset is test/feasibility reference, not production-import approval. | N7 passed 8,896/8,896 (0 failed, 0 skipped); production adapter/import remains separate. |
| DOM/WebIDL | RAIN-owned object model, bindings and lifecycle. Do not cherry-pick Gecko DOM/WebIDL generated files. | B6 requires a separately accepted DOM/API spec and security tests. |
| CSS/style | Retain B4 RAIN CSS as scoped baseline. Defer Stylo/Servo integration due generated property tables, Rust/DOM adapter and Gecko coupling. | Expand only by explicit compatibility profile and conformance tests. |
| Layout/text | Retain B5 block/inline static layout and Thai tests as regression baseline. Do not cherry-pick Gecko layout/line-breaking files. | Broader formatting, shaping, bidi and Thai line breaking need standards/golden tests and reviewed dependencies. |
| Graphics | Keep B5 software raster/PFD presenter as baseline; WebRender may replace only raster/backend after N6. | No prototype/test deletion before replacement passes equivalent regression/golden coverage. |

### 57.6 Network, storage, permissions and module boundaries

- NetworkBroker in Host is the only network-capable component. Initial profile permits HTTP(S) navigation and same-origin document subresources with GET/HEAD only; TLS is strict and certificate errors fail closed. Cross-origin fetch/XHR, credentialed cross-origin requests, form POST, arbitrary methods, custom schemes and local/file access stay disabled until origin/CORS/CSP/credential contracts and tests exist.
- Host computes Referer internally from navigation context/referrer policy. Credentials and raw Referer remain host-only. No trust-all TLS, certificate bypass or RAIN proxy.
- ProfileStorageBroker owns normal/private profile partitioning and origin-scoped persistence. Cookies, HTTP cache, localStorage, sessionStorage, IndexedDB and Cache API are separate capabilities, each disabled until implemented/tested. Renderer has no direct Room/DataStore/SQLite/filesystem access. Private state is ephemeral and never merged with normal data.
- PermissionBroker presents prompts in Host. Renderer sends typed permission intents only; Android runtime permissions and Activity launches remain host-side.
- Browser emits minimal typed credential-free Core events. It never depends on Downloader, Player, Offline, Translate, TTS or future receiver implementations; absent receivers are safe.

### 57.7 Pinned feasibility toolchain and reproducibility limits

| Input | Pinned value evidenced by current native workflows | Scope |
|---|---|---|
| Mozilla source | 931381b1133c7a436c9a9c63fb8d6fd100f65b51 | SpiderMonkey and WebRender candidate snapshot |
| Android NDK | 30.0.16248370; archive SHA-1 5107f898313790e449e87eee2183d9a20602dee9 | arm64 Android cross compiler, API 26 target |
| Rust/Cargo | 1.100.1; target aarch64-linux-android | SpiderMonkey jsrust and WebRender/SWGL |
| Host OS/compiler | Ubuntu 24.04; Clang/LLVM package 1:19.1.1-1ubuntu1~24.04.2 | Host build tools |
| Android target compiler | NDK Clang/LLD 21.0.0 as recorded by N5 | Android arm64 build |
| JDK | Mozilla bootstrap path jdk-25.0.5.1+2 | Mozilla build bootstrap |
| Native profile | SpiderMonkey JS-only, Android API 26, optimized, no bootstrap update; WebRender no-default-features with sw_compositor,static_freetype | Feasibility build only |
| RAIN app baseline | Single Gradle :app, Kotlin/JVM 17, arm64-v8a constraint; no app NDK/Rust/JNI/FFI integration | Existing app architecture |

The workflows bootstrap Android SDK command-line/build/platform packages rather than pinning every SDK package revision in a checked-in lock manifest. GitHub Actions action references (checkout@v4, cache@v4, upload-artifact@v4) are tags, not immutable SHAs. This reproducibility limitation must be resolved before production native integration. No workflow edit is part of B2.

### 57.8 Performance, memory, APK and build budgets

No numeric limit is invented without target-device measurements. Measure device/API/ABI, fixture, warm/cold state, sample count and method; host and renderer idle, static/image-heavy/script-heavy pages, multiple tabs, navigation churn and lifecycle recovery; P50/P95 parse/style/layout/raster/JS/GC/frame durations, CPU, peak/steady memory, crash/recovery rate, native/APK delta and clean build duration. Measure scene construction, SWGL raster and framebuffer readback separately. Establish numeric budgets after N4/N6 target-device measurements and before B6. Missing measurement is NOT MEASURED, never zero or pass.

### 57.9 Verification map and remaining gates

| Gate | Current state | Required proof |
|---|---|---|
| N1 architecture | DONE | Host/Renderer and process model documented. |
| N2 toolchain baseline | DONE | Native pins recorded; SDK/action immutability limitation explicit. |
| N3 INSEE build + JSAPI compile | DONE — feasibility only | Run 48902929671, artifact 16585726688, tested commit a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1. No Android runtime proof. Artifact contains excluded SIX currency data and is not distributable. |
| N4 INSEE Android runtime | DOING — initial Termux smoke failed | Run #64 artifact `16585726688` terminated with SIGSEGV/exit 139 at first global/realm creation; no runtime pass. See `BROWSER_PLAN.md` §109. Full thread/realm/task/GC/cancellation/shutdown/recovery acceptance remains open. |
| N5 SINGTO standalone build | DONE — build/feature closure only | Run 48867354212, artifact 16567210247; WebRender 0.62.0 + SWGL ARM64, sw_compositor/static_freetype, no Gecko/Glean in active graph. No Android render/readback proof. |
| N6 SINGTO render/readback/PFD | TODO | Android ARM64 display-list render, RGBA normalization and transfer through unchanged PFD protocol. |
| N7 HTML parser differential | DONE — test-only scope | Run 48874151382, artifact 16569467984; 8,896/8,896, 0 failed, 0 skipped. Not production parser integration. |
| N8 B3/B4/B5 disposition | DONE — documentation gate | Keep/adapt/defer decisions and prototype preservation rules recorded in BROWSER_PLAN §96. |
| N9 combined acceptance review | BLOCKED pending N4/N6 | Reconcile N3–N8 artifacts, excluded data, SDK reproducibility issue, measured budgets and security/compatibility risks; then submit final recommendation for owner acceptance. |

### 57.10 B2 completion and authorization boundary

B2 is DONE because the implementation specification defines subsystem ownership, interfaces, runtime/thread lifecycle, native candidates/toolchain, compatibility profile, security boundaries, source dispositions, test strategy, resource-measurement policy and residual risks. The owner requested completion/review of this specification in the current task.

This approval is limited to architecture documentation. It does NOT authorize production source import, adding NDK/Rust/Cargo/JNI/FFI to the app, changing Gradle/manifest/AIDL/PFD, adding dependencies, editing workflows, changing ABI/Core, beginning B6, merging PRs, changing main, touching signing/updater/Release Workflow or publishing an APK. Continue in order with N4; N5 is already DONE at build-only scope; then complete N6 and N9. B6 remains BLOCKED until N9 and explicit production-integration authorization.
