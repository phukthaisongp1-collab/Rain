# RAIN Browser Engine — Architecture Draft

- Document: `docs/modules/browser/ARCHITECTURE.md`
- Status: DRAFT 0.3 — owner approved isolated-renderer direction; detailed implementation specification remains under B2 review
- Owner decision: 2026-12-09 — RAIN will build its own Browser Engine; Firefox is a reference for capabilities and behavior, not a source-code base.
- Related research: `ENGINE_RESEARCH.md`
- No engine code or dependency is approved by this draft.

## 1. Objective

Build a RAIN-owned, on-device web engine for Android. It must progressively support modern websites by implementing the web platform's core subsystems: networking, HTML, DOM, CSS, layout, JavaScript, rendering, storage, security and platform integration.

The Engine runs locally on the device. It does not require a RAIN-operated server. When a user opens an online website, the Engine connects directly to that website's origin servers to fetch documents and resources.

The long-term product target is broad Firefox-like capability and behavior, but no parity claim is valid until measured against documented feature and standards tests.

## 2. Non-negotiable boundaries

1. RAIN owns its implementation, architecture, APIs, UI and visual identity.
2. Do not copy, port, rename, translate or adapt decompiled Firefox/Mozilla implementation code or product assets.
3. Use Firefox source/docs to understand behavior and architecture; use public web standards to define interoperable behavior.
4. Do not embed GeckoView, Android WebView, SpiderMonkey, or another complete browser engine as the production rendering/runtime core under this own-engine direction. Any proposed exception must return to the owner before adoption.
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

The diagram is logical, not a final process/thread topology. The process model must be decided after security and Android lifecycle research.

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
- RAIN-owned runtime is the target; no embedded third-party browser JavaScript engine by default.
- Research lexer, parser, AST, bytecode representation, interpreter, runtime objects, closures, exceptions and modules.
- Design garbage collection and memory limits before broad page execution.
- Integrate timers, promises, microtasks, DOM events and Web APIs with the Engine event loop.
- JIT compilation and WebAssembly are later research/roadmap items, not assumptions for the first prototype.

### 4.9 Storage
- Define cookies, HTTP cache, local storage, session storage, IndexedDB and Cache API as separate concerns.
- Enforce origin partitioning, private-mode separation, quota and explicit user deletion.
- Keep page storage separate from RAIN's Offline module, which owns saved-page capture and retention.

### 4.10 Security and Isolation
- Treat every website and script as untrusted input.
- Research origin/principal model, process isolation, sandboxing, CORS, CSP, TLS, certificate errors, permission prompts and safe IPC.
- Determine whether renderer work must run in Android isolated processes/services and how memory pressure/process death is recovered.
- Do not expose filesystem, app secrets, credentials or privileged Android APIs to page scripts.
- Security architecture is a blocker before loading arbitrary public websites beyond controlled test fixtures.

### 4.11 Media, images, fonts and accessibility
- Define resource decoding and rendering boundaries.
- Browser detects media and publishes safe context events; Player owns playback lifecycle and UI.
- Downloader owns downloads; Offline owns saved content.
- Research image formats, font fallback, shaping, Unicode, Thai line breaking, bidirectional text, accessibility tree and Android accessibility integration.

## 5. RAIN-owned interfaces and module boundaries

The exact Kotlin/native API and event schema remain to be specified after the language and process-model research. The intended conceptual boundary is:

- Browser Product -> Engine API: create/close page, navigate, stop/reload, viewport updates, input dispatch, lifecycle changes and state snapshots.
- Engine -> Browser Product: navigation state, title, progress, document readiness, render surface/frame, permission requests, crash state and safe resource/media events.
- Browser -> Core Message Bus: publish minimal typed events only when a module capability is available or when the bus safely accepts events with no receiver.
- Engine internals never import Downloader, Player, Offline, Translate, TTS or future module implementation classes.

No raw HTTP headers, Cookie, Authorization, Token or Referer may be included in public inter-module messages.

## 6. Provisional package/component map

This is a logical map, not final source paths or language decisions.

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

The implementation language boundary (Kotlin, Rust, C++, or a mixed design) is intentionally undecided. B2 must compare performance, memory safety, Android NDK/JNI or FFI complexity, build/CI constraints, testability, maintainability and developer tooling before selecting it.

## 7. Proposed development sequence

No production engine code starts until full-system research (B1) and architecture review (B2) are accepted.

1. Engine shell and test harness: deterministic runtime lifecycle and fake platform.
2. HTML tokenizer/tree builder and minimal DOM for static fixtures.
3. CSS tokenizer/parser, selector matching and computed style.
4. Basic layout and text rendering for a constrained subset.
5. Display list, raster and Android presentation surface.
6. JavaScript interpreter and the first DOM/event-loop integration.
7. Networking, HTTP(S), resource loader and web security boundaries.
8. Storage, cookies, permissions and private-mode separation.
9. Compatibility expansion, performance, accessibility, media and module events.
10. Standards tests, fuzzing, security tests, real-site compatibility and acceptance.

The final order may change only after B2 documents dependencies and critical-path evidence. Each phase must define its own measurable acceptance criteria.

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

1. Implementation language(s) and native boundary.
2. Renderer process isolation model on Android.
3. Initial supported HTML/CSS/JavaScript/Web API compatibility profile.
4. Network stack protocol scope and TLS integration.
5. Rendering strategy and GPU/platform surface.
6. Memory, CPU, APK-size and build-time budgets.
7. Test harness and standards-test subset.
8. Which optional web capabilities are deferred and why.

## 10. Current status

- This is an architecture draft, not an approved detailed implementation spec.
- No GeckoView or other browser engine dependency has been added.
- No RAIN Engine code has been written.
- Firefox archive audit and source research are tracked in `ENGINE_RESEARCH.md`.


## 11. B2 implementation baseline (verified against the current repository)

The following are repository facts, not new approvals:

- Gradle includes only `:app`; the current project is a single Gradle application module.
- The current Android build uses Kotlin 2.2.10, JVM toolchain 17, AGP 9.5.2, compileSdk/targetSdk/minSdk 36.
- The fixed Core technology baseline is Kotlin, Jetpack Compose, Gradle, Hilt, Coroutines/Flow, Room, DataStore, JUnit, AndroidX Test and GitHub Actions.
- The current manifest declares the existing launcher/update activities and INTERNET permission. It does not declare a renderer service.
- The current project already contains dependencies such as AndroidX WebKit, OkHttp and Media3. Their presence in the app does not approve using them as the RAIN Engine, nor does it approve new versions or new dependencies.
- Existing ABI constraint remains arm64-v8a. Do not change it in Browser work.

No Gradle, manifest, dependency, source-code or workflow changes are made by this architecture document.

## 12. Language and toolchain decision proposal

### 12.1 Options considered

| Option | Benefits | Costs / risks | B2 disposition |
|---|---|---|---|
| Kotlin/JVM + Android SDK | Matches the fixed Core stack; memory-safe managed runtime; easiest integration and test reuse; no native ABI packaging | GC pauses and allocation pressure need measurement; lower control over low-level memory and SIMD; a complete browser engine remains a very large implementation | Recommended baseline for the first Engine milestones |
| C/C++ through Android NDK/JNI | Mature native graphics/parser ecosystem; low-level performance and memory control | Adds NDK/CMake/native build and JNI boundary; memory-corruption risk; extra ABI/native packaging and CI complexity; outside the currently fixed Core stack | Not approved; requires a separate owner decision |
| Rust through Android native integration | Strong memory-safety properties for many classes of native bugs; suitable for systems components | Adds Rust toolchain, Cargo/Gradle integration, JNI/FFI, cross-compilation and license/dependency review; outside the fixed Core stack | Not approved; requires a separate owner decision |
| Mixed Kotlin + native | Can isolate platform/product code from performance-critical engine code | Highest interface, debugging, build, packaging and security-review complexity | Not for the initial implementation |

### 12.2 Proposed baseline

- Use Kotlin 2.2.x/JVM 17 and Android SDK APIs for the first RAIN-owned Engine implementation.
- Keep engine logic independent of Compose and Android UI classes. Android APIs are accessed only through a narrow platform adapter.
- Use the existing Gradle/AGP toolchain; do not add NDK, Rust, CMake, code generators or new third-party runtime dependencies in B2.
- Use Coroutines/Flow only at product/platform boundaries. The web event loop and each document's ordered task/microtask queues must be explicit Engine-owned schedulers; they must not be delegated to unconstrained coroutine scheduling.
- Keep one authoritative state owner per page/document. Cross-thread messages are immutable, typed commands/results with sequence IDs and cancellation.
- Profile parsing, style, layout, raster, GC and memory before considering native acceleration. Any native transition is a separate proposal with benchmarks and security/license review.

Owner decision recorded 2026-12-09: Kotlin/JVM 17 + Android SDK is the selected initial implementation direction. This does not authorize new dependencies or native toolchains.

## 13. Process, thread and content-isolation model

### 13.1 Existing constraint conflict

The Core plan fixes the application to one Android process. Strong renderer isolation for untrusted web content normally requires a separate isolated process. Android documents isolated services as a distinct process with no permissions of its own, communicating through service binding; Android's WebView architecture also documents a sandboxed renderer process. These are materially different security models.

Therefore the current one-process rule and a production-grade isolated renderer cannot both be claimed as satisfied by a renderer thread alone.

### 13.2 Proposed target topology (requires an explicit owner decision)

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

Owner decision recorded 2026-12-09: use an Android isolated renderer service for untrusted web content, with Browser Host/Core in the primary app process. This is a narrow Browser-only exception to the original one-process baseline, not a general multi-process Core framework. The decision authorizes architecture/documentation work only; no manifest, service or IPC implementation is added by this document.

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

The owner has resolved the architectural direction in favor of an isolated renderer. Production implementation remains gated until detailed IPC/security/lifecycle contracts, Core impact review and implementation scope are completed and approved. Do not claim that a thread, coroutine or Kotlin object boundary is a security sandbox. Do not expose arbitrary public websites to an untrusted renderer as a production feature without an approved and tested isolation model.

## 14. Engine subsystem contracts and data flow

1. Browser Product calls a stable RAIN-owned Engine API: create page, navigate, stop, reload, close, resize viewport, dispatch user input, visibility/lifecycle update and request a safe state snapshot.
2. Engine emits typed events: navigation committed/failed, title, progress, document lifecycle, visual frame available, permission request, crash and safe resource/media discovery.
3. Each event includes page ID, document generation and monotonic sequence. Stale generations are ignored.
4. Engine internals do not import Browser UI, Compose, Downloader, Player, Offline, Translate, TTS or Core implementation classes.
5. Browser-to-module integration remains through existing Core Contracts/Message Bus only. Optional receivers may be absent or disabled without crashing Browser.
6. Inter-module events contain only the minimum safe context. Cookie, Authorization, Token, Referer, raw request headers and credentials are prohibited.
7. Downloader owns file transfer initiated by a user action; Player owns playback; Offline owns saved-page capture and retention; Translate and TTS own their respective operations. Engine only detects and emits safe capability intents.

## 15. Initial compatibility profile and delivery gates

The long-term objective remains broad web compatibility, but implementation and claims must be incremental.

| Profile | Scope | Explicit exclusions | Acceptance evidence |
|---|---|---|---|
| E0 — parser fixtures | Deterministic HTML byte decoding, tokenizer/tree-builder subset, DOM tree operations on local fixtures | No arbitrary network pages, no JavaScript, no persistent website storage | Parser/unit/property/fuzz tests and DOM invariants |
| E1 — static document | Basic semantic HTML, links, headings, paragraphs, lists, images from controlled fixtures; limited block/inline CSS and text layout | No script execution, no forms with side effects, no cross-origin subresources, no claim of modern-site compatibility | DOM/style/layout golden tests; malformed-input and lifecycle tests |
| E2 — controlled network documents | HTTP(S) navigation and brokered subresources under explicit origin/TLS policy | No unrestricted active content until isolation and script security gates pass | TLS/redirect/origin tests, network cancellation tests, security tests |
| E3 — active content | RAIN-owned JavaScript interpreter, DOM events, timers/promises/microtasks and selected Web APIs | JIT/WASM and unsupported APIs remain deferred unless separately justified | Runtime conformance subset, fuzzing, security and resource-limit tests |
| E4 — compatibility expansion | CSS/layout/media/storage/accessibility and broader standards support | No parity claim without feature-level evidence | Selected WPT/reftest/golden suites, device benchmarks and regression evidence |

E0/E1 are engineering milestones, not a claim that RAIN is ready to browse arbitrary public websites. The order may be adjusted only with documented dependency and security evidence.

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
- The target is a RAIN-owned interpreter. No SpiderMonkey, V8, JavaScriptCore or other embedded browser JS runtime is approved.
- Implement language parsing/runtime independently against public ECMAScript specifications and tests; do not port Mozilla implementation code.
- Start with a bounded interpreter and explicit execution limits, cancellation, exception propagation and GC design. JIT and WebAssembly are deferred.
- Active content remains gated on an approved renderer isolation model and demonstrated resource limits.

## 17. Performance, memory and size budgets

No numeric budget is invented in this draft because target-device measurements and an agreed tab workload have not yet been recorded.

B2 establishes the measurement contract:
- Record baseline app idle memory, Engine idle memory, one static page, multiple tabs, image-heavy page, script-heavy fixture, navigation churn and background/foreground transitions.
- Record P50/P95 navigation milestones, parse/style/layout/raster durations, frame time, GC pause, CPU time, peak/steady memory, crash rate, APK delta, native-library delta (expected zero for Kotlin-only baseline) and clean build duration.
- Measure on the owner's target arm64 Android device and a reproducible emulator/CI environment where possible.
- Every budget must identify device model, Android build/API, page fixture, warm/cold state, sample count and measurement method.
- Set numeric limits only after baseline runs; do not optimize by dropping correctness/security tests.

## 18. Test strategy, dependencies and B2 acceptance

### Test layers
- Unit/property tests: URL normalization, encoding, tokenizer, tree builder, DOM mutation, selector matching, cascade, event ordering, cancellation and state transitions.
- Fuzz tests: malformed HTML/CSS/URL, deeply nested structures, huge attributes, invalid encodings, IPC payloads and parser/runtime resource exhaustion.
- Golden tests: DOM snapshots, computed styles, layout geometry, Thai text wrapping, display lists and rendered pixels.
- Standards tests: selected public Web Platform Tests and ECMAScript conformance cases after reviewing harness/license compatibility. Report pass/fail/skip separately.
- Security tests: origin separation, redirect downgrade, CORS/CSP, credential non-disclosure, IPC validation, private profile separation, renderer death and stale-message rejection.
- Android integration tests: service lifecycle (after approval), surface lifecycle, rotation/background/foreground, memory pressure, process death and recovery.
- Performance tests: repeatable target-device benchmarks with the measurements in §17.

### Dependency and license policy
- Initial recommendation: Kotlin standard library + Android SDK APIs + already-approved Core stack only.
- Existing libraries in the repository are not automatically approved for Engine use. In particular, do not use Android WebView as the renderer, OkHttp as the network stack or Media3 as an Engine runtime without a separate scoped review and owner approval.
- No new production dependency, native library, generated code tool or runtime is added during B2.
- Every future dependency proposal must include official source, exact version, license, transitive dependency tree, security posture, maintenance status, ABI/APK size, build impact and an explicit owner decision.

### B2 acceptance checklist
- [ ] Product / Engine / Core / module boundaries and public Engine API are stable.
- [x] Language/toolchain direction reviewed: Kotlin/JVM 17 + Android SDK; implementation remains subject to B2 detailed-design and scope gates.
- [x] Owner resolved the conflict on 2026-12-09: isolated Android Renderer Process, with a Browser-only exception; recorded in CORE_PLAN.md.
- [ ] Process, IPC, thread, lifecycle, crash and content-isolation contracts are specified.
- [ ] Initial compatibility profiles and excluded capabilities are accepted.
- [ ] Network, storage, rendering and JavaScript security boundaries are internally consistent.
- [ ] Performance/memory/APK/build measurement protocol is accepted.
- [ ] Test strategy, dependency policy, licensing and risks are accepted.
- [ ] No unresolved critical contradiction remains between BROWSER_PLAN.md, ARCHITECTURE.md and CORE_PLAN.md.

B2 remains DOING/REVIEW until the remaining architecture checklist is satisfied and the owner accepts the complete implementation specification. The isolated-renderer direction is approved, but no production Engine code is authorized by this draft.


## 19. Owner decision record — 2026-12-09

- Decision: APPROVED direction A — Android Isolated Process for the untrusted Browser Renderer; Browser Host and Core remain in the primary application process.
- Scope: Browser Renderer only. This is a narrow exception to the Core one-process baseline, not a general Core multi-process framework.
- Language/toolchain direction: Kotlin/JVM 17 + Android SDK for the initial Engine baseline; no native toolchain or new dependency approved.
- Authorized now: architecture design and documentation updates, including recording the bounded exception in CORE_PLAN.md.
- Not authorized by this decision: production Engine implementation, AndroidManifest/service/IPC changes, Core contract changes, Gradle/dependency changes, workflow/scripts, updater/signing/release changes, PR merge or APK publication.
- Required before implementation: detailed IPC schema/versioning and validation; capability and credential boundary; Binder size limits and streaming/FD handle design; service binding/reconnection and renderer crash recovery; lifecycle, cancellation and stale-generation rules; memory/CPU limits; permission/network/storage broker contract; security, integration, lifecycle and adversarial IPC tests; exact Core and manifest impact diff.
- Security invariants: renderer is untrusted; no direct privileged network/filesystem access; no Cookie, Authorization, Token, Referer or raw credentials cross IPC; Browser Host validates every request; all IPC inputs are bounded and hostile by default.
- Approval does not claim that Android sandboxing has been implemented or tested.
