# RAIN Browser Engine — Architecture Draft

- Document: `docs/modules/browser/ARCHITECTURE.md`
- Status: DRAFT 0.1 — research-led proposal; not an implementation specification yet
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
