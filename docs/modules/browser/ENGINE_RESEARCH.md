# RAIN Browser Engine — Firefox Full-System Research

- Project: RAIN Browser
- Documentation index/status authority: `README.md`
- Research evidence branch: `feature/browser-native-feasibility` (older research sessions may reference the historical `feature/browser-firefox-parity` branch)
- Status: B1 DONE — representative research matrix and source-reuse disposition closed; this does not mean every ZIP entry or every Mozilla native source file was semantically reviewed. Implementation/runtime gates remain separate.
- Owner direction (2026-12-10): build a RAIN-owned Browser Engine informed by Firefox behavior and architecture. Official Mozilla source components are candidates for individual review only; no source import or production dependency is approved by this research. Do not embed GeckoView or the complete Gecko engine.
- Runtime target: on-device Android execution. RAIN does not require its own server; online pages still communicate with their origin servers.
- No application code, Gradle files, manifest, workflows, scripts, signing, updater, or release configuration changed by this research.

## 1. Research rules

1. Study Firefox's product behavior, architecture, interfaces, source organization, tests, and relevant standards.
2. The owner approved considering selective source reuse from the official Mozilla repository (2026-12-10), not blanket reuse. Every proposed component still requires its own file-level provenance, license/notice, generator, dependency, security and integration review plus explicit adoption approval. Decompiled APK code and Mozilla product/UI assets remain prohibited.
3. Treat the supplied archive as a static, decompiled APK snapshot. It is not the original Mozilla source checkout and does not prove runtime behavior.
4. Use official Mozilla source documentation and the corresponding public source tree to understand native engine internals that are absent from the APK decompilation.
5. Record facts, hypotheses, and unknowns separately. Do not claim complete understanding or Firefox parity without evidence.
6. Do not add an engine dependency or third-party implementation library without an explicit research, license, security, and owner review.

## 2. Supplied archive — complete container audit

Library file: `Firefox-Research-Full.zip`  
Archive size: 179,759,155 bytes  
Snapshot: Firefox for Android 161.0.1, package `org.mozilla.firefox`, versionCode `2016199487`.

The archive was enumerated and every ZIP entry payload was streamed through SHA-256 hashing. All text-like entries were decoded as UTF-8 and scanned for size/line metrics.

| Audit item | Result |
|---|---:|
| ZIP entries, including directory entries | 30,447 |
| Total uncompressed payload | 463,794,919 bytes |
| Java decompilation outputs | 24,268 |
| XML files | 3,515 |
| JavaScript files | 233 |
| CSS files | 103 |
| Text-like bytes scanned | 167,256,298 |
| Decoded characters scanned | 164,496,752 |
| Lines scanned | 3,001,998 |
| UTF-8 decoding errors | 0 |
| Binary / non-text entries | 2,207 |
| JADX decompilation errors reported by archive | 358 |

The archive contains 4,149 resource files according to its own research status, in addition to source outputs, inventories, metadata and APKs. ZIP directory entries are included in the 30,447 total.

### APK and native payload observations

The archive includes:
- base APK: 71,192,322 bytes
- arm64-v8a split APK: 206,177,927 bytes
- xxhdpi split APK: 99,572 bytes

The arm64 split contains 20 native shared libraries. The largest is `libxul.so` at 154,849,240 bytes; `libmegazord.so` is 22,666,384 bytes. These are compiled native binaries, not readable C++/Rust source files.

### Feature-class inventory supplied in the archive

The supplied 300-row RAIN feature-class candidate list is distributed approximately as follows:
- downloads: 92
- search: 84
- media: 39
- tab: 19
- tab groups: 14
- tabs: 14
- browser/engine: 13
- reader view: 12
- tab data: 9
- toolbar: 4

These counts describe candidate decompiled classes, not the complete Firefox feature set and not proof that a class is used at runtime.

### Critical limitation

The ZIP is useful for mapping the Android application/frontend and some Android Components integration. It does **not** provide the source implementation of Gecko's native HTML/CSS/layout/graphics/networking engine or SpiderMonkey. Those internals are mainly represented in the APK by compiled native libraries such as `libxul.so`. JADX also reports 358 errors, so decompiled output can be incomplete or inaccurate.

Therefore, the ZIP audit is complete at the archive-container and text-scan level, but semantic study of every source file is not yet complete. The next research passes must examine relevant files by subsystem and cross-check them against official Mozilla source documentation/source files. This distinction prevents a false claim that every internal engine implementation has already been read.

A local, generated per-entry TSV inventory with path, byte size, compressed size, extension, and SHA-256 was produced during the audit. It is a working audit artifact and is not committed to the RAIN repository. The ZIP and APKs are not to be committed.

## 3. Firefox architecture — initial verified model

Mozilla documents Firefox for Android as three broad layers:
1. GeckoView: Android-facing library exposing Gecko capabilities.
2. Android Components: reusable browser building blocks.
3. Fenix: Firefox for Android product frontend.

The Gecko engine itself is substantially larger than the Android frontend. Mozilla's engine documentation identifies areas including HTML parsing, DOM/WebIDL, CSS style resolution, layout, graphics, networking (Necko), JavaScript (SpiderMonkey), IPC/process separation, and platform abstractions.

Important architectural observations:
- Gecko is a web platform engine, not merely an HTML-to-image renderer.
- HTML parsing builds the DOM; CSS style resolution computes styles; layout creates visual frames; graphics turns those results into screen output.
- SpiderMonkey includes parsing, bytecode generation, interpretation, JIT compilation, garbage collection, and WebAssembly support.
- Necko handles URL/network transfers and protocol functionality.
- Firefox uses multiple processes and asynchronous IPC to isolate web content and other work.
- Fenix/Android Components are browser-product layers; they are not the native rendering engine itself.

These observations are a map for further study, not a proposal to reproduce Mozilla's internal implementation line-for-line.

## 4. Required subsystem research matrix

Each row must receive source references, behavior notes, dependencies, security implications, test references, and a RAIN implementation decision before the architecture is frozen.

| Subsystem | Firefox areas to study | RAIN research questions |
|---|---|---|
| HTML parsing | `parser/html`, parser tests | Tokenization, tree construction, error recovery, streaming, encoding |
| DOM / Web APIs | `dom/`, WebIDL, bindings | Node model, events, mutation, lifecycle, API exposure |
| CSS | `layout/style`, Servo/Stylo, CSSOM | Tokenizer/parser, selectors, cascade, inheritance, computed values |
| Layout | `layout/` | Formatting contexts, block/inline, flex/grid, tables, text, reflow |
| Graphics | `gfx/`, WebRender, compositor | Display lists, rasterization, GPU, invalidation, compositing |
| JavaScript | `js/src` / SpiderMonkey | Lexer/parser, AST, bytecode, interpreter, GC, event loop, Web APIs |
| Networking | `netwerk/`, Necko docs | URL parsing, DNS, HTTP, TLS, redirects, cache, CORS, fetch |
| Storage | cookies, quota, IndexedDB, Cache API, local storage | Origin partitioning, quotas, persistence, clear-data semantics |
| Security | principals, sandbox, CSP, CORS, process model | Origin model, renderer isolation, permission boundary, attack surface |
| Media | image/audio/video, codecs, MediaSource, WebAudio | Decode boundaries, rendering surfaces, Player module handoff |
| Fonts / i18n | `gfx/thebes`, `intl/`, shaping | Font fallback, shaping, Unicode, Thai line breaking and bidi |
| Accessibility | accessibility tree and platform bridge | Semantics, focus, Android accessibility integration |
| Browser integration | Fenix, Android Components, GeckoView | UI behavior, tab lifecycle, permissions, downloads and module boundaries |
| Testing | WPT, mochitest, reftest, xpcshell, Android tests | Conformance strategy, deterministic tests, fuzzing and regression gates |

## 5. RAIN ownership boundaries

RAIN Browser owns:
- Browser UI/UX, tabs, navigation state, address/search interface, history/bookmarks and browser settings.
- Engine lifecycle and the interface between browser product code and the RAIN Engine.
- Page-level browser actions and safe discovery of media/external resources.

The RAIN Engine owns:
- Web document parsing and DOM.
- CSS processing and style computation.
- Layout, paint, rendering and compositing.
- JavaScript execution and web event loop.
- Resource loading and web-platform networking.
- Web storage primitives, origin/security enforcement, and browser-facing engine events.

Other RAIN modules own their own work:
- Downloader owns download queues, transfer management, storage and notifications.
- Player owns playback UI and playback lifecycle.
- Offline owns saved-page capture/storage/indexing/retention.
- Translate and TTS own their respective processing and UI.
- Future modules remain possible; this is not a closed list.

Cross-module communication must use Core Contracts and Message Bus only. Browser/Engine must not import another module's implementation. Missing, disabled or unavailable receivers must not crash the Browser. Never send Cookie, Authorization, Token, Referer, request headers or credentials through Core messages.

## 6. Initial RAIN Engine capability inventory

The architecture must account for these areas even if implementation is staged:
- HTML tokenizer and tree builder
- DOM tree, mutation, events and WebIDL-like API surface
- CSS tokenizer/parser, selector matching, cascade and computed style
- Layout tree, text shaping, line breaking and viewport geometry
- Display list, paint, rasterization and compositor
- JavaScript lexer/parser, AST, bytecode/interpreter, runtime, garbage collection and event loop
- Web APIs required by real websites (initial list to be derived from compatibility research)
- URL handling, HTTP(S), DNS, TLS, redirects, cache and resource scheduling
- Origin/security model, CORS, CSP, permissions and content isolation
- Cookies and web storage with clear/private-mode boundaries
- Image/font/media resource decoding and platform integration
- Accessibility, localization, Unicode and Thai text behavior
- Diagnostics and test instrumentation that remain local and do not collect telemetry

No claim is made that this list is complete. The feature inventory will expand as the source and standards research proceeds.

## 7. Known risks and unknowns

- A production-compatible browser engine is a very large project; Firefox's compiled native payload demonstrates the scale but does not set RAIN's size target.
- Modern websites depend on a broad set of interoperating web standards; implementing only a parser and drawing text is not sufficient.
- JavaScript runtime compatibility, DOM/Web APIs, CSS/layout, security isolation and networking are major independent workstreams.
- Android process isolation, memory pressure, thermal limits and lifecycle behavior must be designed before loading untrusted pages.
- The implementation language and native boundary are not selected yet. Do not choose Kotlin, Rust or C++ solely by preference; compare Android integration, performance, memory safety, tooling, testing and maintainability.
- External libraries are not automatically forbidden, but none may be adopted without checking the owner's "our own Engine" requirement, source/license obligations, security posture, offline behavior and dependency size. Any engine-defining third-party runtime requires explicit owner review.
- A fully standards-compatible JavaScript engine and web platform cannot be promised on a short schedule.

## 8. Research completion criteria

B1 cannot be marked DONE until:
1. The archive's inventories, source outputs, resources, APK metadata and native-library contents have been mapped.
2. Firefox's Android product/frontend architecture has been studied separately from Gecko's engine internals.
3. Each subsystem in Section 4 has documented official source references and representative source/test files reviewed.
4. The Firefox feature inventory has been classified into Browser, Engine, Core, other RAIN modules, optional/service-backed, and not planned with reasons.
5. Facts, assumptions and unknowns are explicitly recorded.
6. No decompiled source or asset has been copied into RAIN.

B2 cannot be marked DONE until the RAIN Engine architecture, language/toolchain proposal, process/security model, interfaces, data flow, testing strategy, resource budgets and staged roadmap are documented and reviewed. No production engine code begins before B1 and B2 are accepted.

## 9. Official references

- Firefox for Android layers: https://source.firefox.dev/docs/mobile/android/index.html
- Gecko architecture overview: https://firefox-source-docs.mozilla.org/overview/gecko.html
- Firefox source directory structure: https://firefox-source-docs.mozilla.org/contributing/directory_structure.html
- GeckoView architecture and process model: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/contributor/geckoview-architecture.html
- Rendering pipeline overview: https://firefox-source-docs.mozilla.org/gfx/RenderingOverview.html
- SpiderMonkey architecture: https://firefox-source-docs.mozilla.org/js/
- SpiderMonkey optimization and execution tiers: https://firefox-source-docs.mozilla.org/js/how-we-optimize.html
- CSS style system: https://firefox-source-docs.mozilla.org/layout/StyleSystemOverview.html
- Networking / Necko: https://firefox-source-docs.mozilla.org/networking/
- Style system and layout documentation: https://firefox-source-docs.mozilla.org/layout/
- Mozilla Firefox source tree: https://searchfox.org/mozilla-central/source/

## 10. Current session result

- Archive container audit: COMPLETE.
- Full semantic review of all 24,268 decompiled Java outputs: NOT COMPLETE.
- Native Gecko source review: NOT COMPLETE; the supplied APK archive contains native binaries rather than their source.
- Firefox subsystem research: IN PROGRESS.
- RAIN Engine architecture: DRAFT to be developed in `ARCHITECTURE.md`.
- Application implementation: NOT STARTED.


## 11. Android frontend semantic review — pass 1 (2026-12-09)

The following representative decompiled files were opened and reviewed for their class responsibilities and control-flow surfaces. These are observations from a decompiler output and must be cross-checked before being treated as exact runtime behavior.

### Engine adapter boundary

- `mozilla/components/browser/engine/gecko/GeckoEngine.java` is a large engine adapter (109,703 bytes / 1,628 lines in this archive). Its imports and class responsibilities span Gecko runtime/session integration, preferences, service workers, web extensions, push/web notifications, translations, AI accessors, IP-protection integration, browser state, and product feature code. This is evidence that the Firefox Android engine adapter is not a minimal rendering wrapper.
- `GeckoEngineSession.java` is 119,536 bytes / 1,931 lines. It adapts Gecko session callbacks into the generic EngineSession observer surface. The reviewed method map includes navigation requests/location, page start/stop/progress, security state, session-state updates, new-window requests, context menus, crash/kill, external responses, fullscreen, title/manifest, content blocking, Android and web-content permissions, history, scroll, PDF actions, find-in-page, translation, back/forward, load/reload/stop and desktop mode.
- Delegate registration in this adapter covers navigation, progress, content, content blocking, permission, prompt, history, media, media session, scroll and translation. This is a useful behavior inventory for RAIN's future Engine API, not a list to copy verbatim.
- The adapter imports Mozilla product/feature classes and optional services. RAIN must not inherit those direct dependencies; it must define its own internal interfaces and keep external RAIN modules behind Core contracts.

### Browser state and lifecycle

- `BrowserStore.java` extends a generic Store over `BrowserState` and `BrowserAction`, initializes a reducer, and dispatches an initialization action. Its annotation explicitly discourages mocking the store because doing so hides state transitions; tests should assert dispatched actions and resulting state.
- `BrowserState.java` contains more than a tab list: normal tabs, custom tabs, closed/recoverable tabs, selected tab, containers, extensions, pending extension updates/prompts, downloads, search state, undo history, restore status, locale, desktop mode, translations state, and recently killed tabs.
- `TabListReducer.java` handles tab add/select/remove/restore operations, including selection fallback, parent-tab relationships and separate private/normal tab removal. This confirms tab lifecycle is state-transition logic rather than only a UI list operation.
- `SessionStorage.java` serializes recoverable BrowserState, filters a crash-parent placeholder, validates the selected-tab reference and handles the empty-normal-tab case by deleting the saved session file. The exact persistence policy for private data requires further review.

### Product frontend and module separation

- `BrowserFragment.java` composes multiple independent feature integrations: window handling, reader mode, translation, listen-to-page, QR scan, voice search, Lens/camera, context menus, tab collections and toolbar integrations. Firefox's Browser screen is therefore a coordinator for many capabilities, not a single screen class.
- `DownloadsFeature.java` and the separate download manager/storage classes show that the download user flow and transfer lifecycle are modeled as a feature outside the EngineSession adapter. This supports RAIN's decision to hand downloads to the Downloader module instead of embedding the transfer manager in Browser Engine.
- `GeckoPromptDelegate.java` maps many distinct web-originated prompt types (alert/confirm/text/choice, authentication, file/folder selection, date/time, popup, redirect, repost, certificate and credential-related prompts) into product callbacks. RAIN's prompt inventory must be derived from web standards and security review, not copied from this decompiled class.

### Initial RAIN implications

1. RAIN needs a typed, asynchronous Engine event model that covers navigation, progress, security, permissions, prompts, lifecycle/crashes, resource handoff, media and viewport/rendering events.
2. Browser State must own browser concepts such as tabs, selection, closed tabs, private-mode boundaries and restore state; the Engine should own page/document/runtime state.
3. UI, Engine and module responsibilities must remain distinct. In particular, downloads, playback and saved-page retention stay with their respective RAIN modules.
4. Engine callbacks can arrive asynchronously and may race with navigation, tab closure or process death. RAIN needs explicit session identity, cancellation and stale-event rejection.
5. The decompiled sources contain synthetic lambda classes and obfuscated Kotlin compiler output; method signatures and control flow must be validated against official source when exact behavior matters.

### Official native-source spot checks

The public Mozilla source documentation and source tree confirm the native Engine is a collection of cooperating subsystems, not a single parser or renderer:
- Gecko architecture documentation identifies HTML, DOM/WebIDL, CSS, layout, graphics, Necko networking, SpiderMonkey, IPC and process separation.
- The current `layout/base/PresShell.cpp` source includes frame construction, style, DOM, graphics, event/input, scrolling, refresh scheduling and process/browser context interfaces. It demonstrates cross-subsystem coupling in the presentation shell.
- The current `js/src/vm/Interpreter.cpp` source is explicitly the JavaScript bytecode interpreter and depends on runtime objects, bytecode, promises, garbage collection and JIT subsystems.
- The current `netwerk/protocol/http/HttpChannelParent.cpp` source coordinates HTTP channel lifecycle, redirects, load information, cache, CORS, cookies, service workers, IPC streams and content-process communication.
- The initial attempt to retrieve `parser/html/nsHtml5TreeOpExecutor.cpp` through the raw source endpoint was unavailable in this session; the HTML parser path is documented in Mozilla's source-tree directory documentation and remains to be inspected from another official source view.

These source files are inspected only to understand subsystem boundaries and complexity. No Mozilla source code has been copied into RAIN.

## 12. Next research pass

- Continue Android product/UI review: address bar/search, menus, tab tray, home, settings, history/bookmarks, permissions, privacy and private browsing.
- Review state/reducer/middleware and persistence classes by feature, including history, downloads, media and extensions.
- Review native engine source/test directories in a subsystem sequence: HTML parser -> DOM/WebIDL -> CSS/Stylo -> layout -> graphics/WebRender -> SpiderMonkey -> networking -> storage/security/process isolation -> media/i18n/accessibility.
- For each subsystem, record representative source files and test suites reviewed, behavior, dependencies, standards, risks and unresolved questions.


## 13. Android UI/UX semantic review — pass 2 (2026-12-09)

Representative files reviewed from the supplied Firefox 161.0.1 decompilation:

### Browser menu

- `BrowserMenuConfiguration.java` defines menu sections and presentation modes rather than one fixed list. The inspected default groups include navigation actions, reader mode, page actions (bookmark, find, desktop site, extensions and an overflow group), browser library destinations (history, bookmarks, downloads, passwords), account/settings and quit.
- The overflow group includes additional page actions such as translation, page summary, moving between normal/private tabs, broken-site reporting, shortcuts, add-to-home, collections, open-in-app, save-as-PDF and print.
- Menu sections have IDs and can be reordered/hidden through customized menu information; a required section is retained. This shows the menu is configuration/state-driven and page/context-dependent.
- Some entries depend on Mozilla accounts, IP protection, remote services, telemetry or other optional integrations. Their appearance in Firefox is not approval to include them in RAIN.

### Toolbar and page controls

- `BrowserToolbarComposable.java` exposes toolbar scrolling behavior and toolbar-position behavior; the actual toolbar is integrated through middleware and a toolbar state/store layer.
- `BrowserToolbarStore.java` and related action/state classes indicate that toolbar state and interactions are represented separately from the composable UI.
- `HomeFragment.java` contains separate top and bottom toolbar/navigation compositions, tab-strip integration, toolbar swipe-to-switch behavior, navigation actions and lifecycle handling. RAIN's UI plan must account for toolbar placement and state transitions, not just draw a row of buttons.

### Home and tab tray

- `HomepageKt.java` contains independent homepage sections for bookmarks, collections, recent tabs, recently visited items and top sites, with other optional setup/onboarding content.
- `TabLayoutKt.java` is a very large composable source output (6,710 lines in this decompilation), with list/grid layout helpers, responsive column calculations, padding/thumbnail sizing and scroll helpers. The tab tray is a substantial UI subsystem.
- `TabSearchMiddleware.java` filters tabs based on the selected normal/private page, searches both URL and title, flattens grouped tabs for matching, sorts results, and prioritizes a homepage tab item. The exact ranking logic must be reviewed further against the source because the decompiled output can be imperfect.
- `TabSearchScreenKt.java` separates empty results, individual tab search results, result lists and the overall search screen.

### Settings and private browsing

- `SettingsFragment.java` is a large settings coordinator with preference tree creation, preference click/change handling, authentication/account callbacks and lifecycle observers. It should be decomposed into RAIN-owned settings sections rather than copied as one large class.
- `PrivateBrowsingFragment.java` has dedicated preference behavior and screenshot-preference handling. Private mode therefore has product settings and OS privacy implications beyond simply using a different tab color.

### Initial RAIN UI implications

1. The Browser menu should be represented as typed sections/actions with context-aware availability, not a hard-coded unstructured list.
2. Toolbar layout and placement need explicit state, including scrolling and gesture behavior.
3. The tab tray requires distinct normal/private states, list/grid presentation, grouping, inactive/recent tabs, search and lifecycle handling.
4. Homepage sections are independent capabilities and should remain configurable; RAIN's current homepage product decisions still take precedence over Firefox's default sections.
5. Settings, privacy and private-mode controls need their own requirements and security review.
6. Optional Firefox services (account, IP protection, AI summaries, telemetry, remote recommendations, etc.) are not automatically part of RAIN.

These observations extend the feature inventory only. They do not authorize implementing Firefox's menu contents, copying its visual assets, or adopting its service integrations.


## 14. Native Gecko source review — pass 3 (2026-12-09)

The official `mozilla-firefox/firefox` source tree was accessed through its public repository. Representative current source files were reviewed for subsystem boundaries and dependency relationships:

- `parser/html/nsHtml5TreeOpExecutor.cpp`: the HTML tree-operation executor coordinates the HTML5 parser, stream parser, tokenizer and tree builder with document updates, CSS loading, script loading, CSP, docshell and asynchronous scheduling. The parser pipeline is not simply "split tags and build nodes".
- `dom/base/Document.cpp`: the document implementation is connected to principals/security, storage access, CSS state, script context, events, anti-tracking, content blocking, viewport management and other DOM/platform services. A real DOM implementation is a broad web-platform object model.
- `layout/style/ServoStyleSet.cpp`: the style set integrates Servo-based style data with CSSOM rule types, document/style roots, fonts, animation, restyle management and layout frame construction. CSS parsing and computed-style resolution must integrate with DOM mutation and layout invalidation.
- `layout/base/PresShell.cpp`: the presentation shell connects frame construction/reflow, style, DOM, graphics, scrolling, input, refresh scheduling and browser/content-process context.
- `js/src/frontend/Parser.cpp`: SpiderMonkey's JavaScript parser is documented in the source as a recursive-descent parser for ECMAScript with lexical/semantic feedback; it constructs parse-node trees and performs later tree rewriting/constant folding. This is distinct from bytecode generation and runtime execution.
- `js/src/vm/Interpreter.cpp`: the interpreter executes bytecode and is coupled to runtime objects, promises, garbage collection and JIT components.
- `netwerk/protocol/http/nsHttpChannel.cpp`: an HTTP channel participates in cache, cookies, load context, principals, CORS, CSP, service workers, referrer policy, anti-tracking, security and protocol handling.
- `netwerk/protocol/http/HttpChannelParent.cpp`: parent-side HTTP channel handling also coordinates process IPC, content process context, cache, cookies, redirects, streams and flow control.

### Engineering conclusions from this pass

1. A browser engine is not a linear HTML parser -> renderer pipeline. DOM, CSS, scripts, networking, security, process isolation, storage, events and rendering form a tightly coupled system.
2. Parser output must be coordinated with script execution and incremental document updates. The order of script execution, style loading and parsing affects visible page behavior.
3. CSS changes can trigger style invalidation and layout/reflow; rendering is a pipeline with scheduling and partial updates, not a one-time bitmap operation.
4. JavaScript compatibility requires both a language runtime and host Web APIs/DOM integration. A parser alone is not a JavaScript engine.
5. Network requests carry security context (origin/principal, cookies, referrer policy, CORS/CSP and service-worker state). A generic HTTP client without browser security semantics is insufficient.
6. RAIN must design explicit boundaries and asynchronous contracts between these subsystems before choosing implementation language or splitting threads/processes.

These files were reviewed for architecture and subsystem responsibility only. Their implementation code is not copied, translated or adapted into RAIN.

## 15. Archive provenance

- SHA-256 of the supplied ZIP: `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`
- SHA-256 of the generated per-entry inventory TSV: `dc88b475d53534e6820f4d951d547534054424ba47789c6167464fddc1f8c295`
- The inventory TSV is kept as a local working artifact and is not committed to the project.


## 16. Android frontend semantic review — pass 4 (2026-12-09)

This pass focused on state transitions, session persistence, permissions, downloads and page interaction features. The reviewed paths are from the supplied Firefox 161.0.1 decompiled archive.

### Browser state and tab reducer

- `mozilla/components/browser/state/state/BrowserState.java` is an immutable-style state container with separate collections/references for normal tabs, custom tabs, recently closed tabs, selected tab, containers, extensions, pending extension prompts/updates, downloads, search state, undo history, locale, desktop mode, translation state and recently killed tabs.
- `TabListReducer.reduce()` handles tab actions as explicit state transitions. The reviewed AddTab branch validates unique tab identity, resolves a parent tab when present, inserts a child tab relative to its parent, and changes selection according to the action's select flag or the absence of an existing selected tab.
- The reducer also contains distinct action handling for selection, removal, restore and related tab-list transitions. Decompiler warnings occur in this file; exact branch details must be cross-checked against the public Kotlin source before using them as a precise behavioral specification.
- Architectural implication: RAIN should separate Browser-level tab state from Engine-level page/session state. Tab identity, parent-child relation, selected tab, private/normal classification, recently closed and restoration are product concerns; the document/runtime lifecycle is an Engine concern.

### Session persistence

- `SessionStorage.java` coordinates persistence of recoverable browser state through a serializer/writer and coroutine scope, rather than synchronously writing the full UI state on every view callback.
- The related serializer classes (`BrowserStateWriter`, `BrowserStateReader`, and recoverable tab/session models) are a separate persistence subsystem.
- RAIN must define which data is persisted, how often writes are coalesced, how interrupted writes are recovered, how selected-tab references are validated, and how private browsing data is excluded or securely discarded. These are requirements to investigate, not assumptions about Firefox's exact policy.

### Site permissions and security prompts

- `SitePermissionsFeature.java` coordinates web-originated permission requests with Android runtime permission results, stored per-site permissions, UI prompts and fullscreen exit behavior.
- The reviewed class imports the Engine permission abstractions and a Gecko-specific permission storage adapter. This is a clear separation between a browser-facing permission workflow and engine-specific permission state.
- Permission requests are asynchronous and can involve both website-level consent and Android OS permission. A user granting one layer does not automatically imply the other layer is granted.
- RAIN must distinguish at least: request origin, permission type, current persisted decision, OS permission state, one-time/session/site scope, denial, cancellation, and whether the request is still valid for the currently active tab.
- RAIN permission UI must be its own design. The Firefox prompt visuals and implementation are not to be copied.

### Downloads and external handoff

- `DownloadsFeature.java` is a product feature coordinator connected to BrowserStore, content/download state, a DownloadManager, a fetch manager, OS intents, available external apps and permission handling.
- The feature includes decision points for insufficient storage, denied permissions, app chooser/external open, and download lifecycle integration. It is not merely a callback that writes a URL to disk.
- This supports the RAIN ownership rule: Browser/Engine detects a user-relevant download request and publishes a safe typed event; Downloader owns the transfer queue, persistence, progress, retries, destination and notification behavior.
- The Browser-to-Downloader contract must be reviewed separately. Do not pass cookies, authorization headers, tokens, referrers or raw request headers through Core messages. If authenticated or protected downloads are later required, design a narrowly scoped secure handoff without exposing credentials in the general Message Bus.

### Find-in-page, reader mode and context menus

- `FindInPageFeature.java` follows a lifecycle-aware Presenter/Interactor/View split. It binds to the current EngineSession, clears matches when unbound, and removes its UI listener and coroutine scope when stopped.
- `ReaderViewFeature.java` uses BrowserStore state, EngineSession and a WebExtension message handler/controller to coordinate reader availability, reader controls and content messages. It is a product feature layered over the engine, not a core HTML rendering primitive.
- `ContextMenuFeature.java` observes BrowserState and delegates user-selected context actions through use cases. Context menu candidates are therefore based on current page/selection/link/image/media context, not a single static menu.
- RAIN should model these as independent Browser features with lifecycle-aware bindings and explicit Engine capabilities. They must not be embedded as hard-coded responsibilities inside the parser or renderer.

### RAIN design conclusions

1. Use explicit tab/session IDs and reject stale asynchronous callbacks after navigation, tab closure or process restart.
2. Keep Browser state, Engine state and persistent session state separate, with documented serialization boundaries.
3. Treat site permissions as security-sensitive asynchronous workflows involving both origin and Android OS permission state.
4. Keep download transfer ownership in Downloader; Browser only detects and routes the user's intent through Core.
5. Find-in-page, reader mode and context menus should be Browser features consuming narrow Engine APIs/events.
6. Lifecycle stop/close must cancel observers, listeners, jobs and session references to avoid leaks and callbacks into destroyed UI.
7. The supplied decompilation has synthetic/obfuscated Kotlin artifacts and explicit JADX warnings; it is a navigation/research aid. Do not treat it as authoritative exact source where control flow is ambiguous.

## 17. Additional official source documentation reviewed

- Gecko architecture documentation describes Gecko as an integrated platform including HTML parsing/rendering, networking, JavaScript, IPC, DOM, OS widget abstractions and graphics. It explicitly identifies Necko, SpiderMonkey, WebIDL, CSS style resolution, layout and graphics as connected subsystems.
- Firefox's layout overview documents a distinct frame tree rather than treating the DOM itself as the final render tree. A DOM node may create zero, one or multiple frames; frames are created/recreated as style and content change.
- Layout reflow is incremental: dirty-frame flags and reflow roots allow changes to be coalesced and recomputed without always laying out the entire page.
- Gecko's rendering overview describes a pipeline from DOM plus CSS through layout/frame tree and graphics commands toward GPU presentation.
- The DOM documentation index points to separate design topics including DOM IPC, navigation, script security, workers/storage and WebIDL bindings.

### Implications for RAIN

- DOM tree and layout tree must be distinct structures.
- Layout must support invalidation/reflow and partial recomputation; a one-shot full-page layout will not scale to dynamic sites.
- Rendering must be designed as a pipeline with frame scheduling and invalidation rather than repeatedly repainting the entire page.
- DOM/Web API exposure must be mediated by a defined binding layer and security model.
- Process/thread ownership for DOM and layout structures must be explicit; do not share mutable tree nodes across threads without a proven synchronization/ownership model.

## 18. Current research coverage update

| Area | Status | Evidence |
|---|---|---|
| Archive integrity and text inventory | COMPLETE at container/scan level | Section 2 and archive SHA-256 |
| Android browser/engine adapter | INITIAL REVIEW | Sections 11 and earlier source review |
| Browser state and tab lifecycle | INITIAL REVIEW | Section 16 |
| Session persistence | INITIAL REVIEW | Section 16 |
| Browser menu, toolbar, homepage and tab tray | INITIAL REVIEW | Section 13 |
| Site permissions and prompts | INITIAL REVIEW | Section 16 |
| Downloads and module boundary | INITIAL REVIEW | Section 16 |
| Find-in-page, reader mode and context menus | INITIAL REVIEW | Section 16 |
| Native HTML parser | DOCUMENTATION + representative source path mapped; detailed implementation review pending | Sections 14 and 17 |
| DOM/WebIDL | DOCUMENTATION + representative source spot check | Sections 14 and 17 |
| CSS/Stylo | DOCUMENTATION + representative source spot check | Sections 14 and 17 |
| Layout/reflow | DOCUMENTATION REVIEWED; representative native source review | Sections 14 and 17 |
| Graphics/WebRender | DOCUMENTATION REVIEWED; detailed source review pending | Sections 14 and 17 |
| SpiderMonkey | DOCUMENTATION + representative parser/interpreter source review | Section 14 |
| Networking/Necko | DOCUMENTATION + representative HTTP source review | Section 14 |
| Storage, cookie partitioning and cache | INITIAL REVIEW (official architecture/docs + Android frontend controls); native implementation/tests pending | Sections 23–24; official docs on OriginAttributes, cache context and storage partitioning |
| Content process isolation / Fission | ARCHITECTURE DOCUMENTATION REVIEWED; implementation and Android mapping pending | Sections 3 and 17 |
| Media, fonts, Thai shaping, accessibility | NOT YET DEEP REVIEWED | Pending |
| Firefox full feature inventory and standards test mapping | NOT COMPLETE | Pending |

The word "complete" in the first row refers only to archive enumeration and text scanning, not semantic understanding of every entry. No subsystem in this table is claimed to be fully reimplemented or completely understood.

## 19. Next research pass

1. Inspect the remaining browser frontend feature families: history/Places, bookmarks, search/address bar, WebExtensions, downloads manager/storage, media session, content blocking/tracking protection, cookie/storage controls, private browsing and crash/session restore.
2. Study official native source and tests in more depth for HTML tokenizer/tree builder, DOM event and mutation handling, CSS parsing/cascade, layout invalidation/reflow, WebRender, SpiderMonkey runtime/GC, Necko/cache/TLS and process isolation.
3. Build a Firefox feature-to-RAIN ownership matrix: Browser UI, Engine primitive, Core contract, Downloader, Player, Offline, Translate, TTS, optional remote service, or deferred/not planned.
4. Keep B1 DOING until representative implementation and test coverage is recorded for every required research area.


## 20. Android frontend semantic review — pass 5 (2026-12-09)

This pass examined history/bookmark storage abstractions, search providers, tracking-protection state, media-session delegation, crash handling and WebExtension lifecycle.

### History and bookmarks

- `PlacesHistoryStorage.java` implements Firefox Android's history and history-metadata storage abstractions and uses Mozilla App Services Places reader/writer connections. The class surface includes visit observation, paginated history retrieval, history metadata, deletion and autocomplete-related operations.
- `PlacesBookmarksStorage.java` implements bookmark storage and autocomplete-provider interfaces. Its reviewed public operations include add item/folder, delete/update node, retrieve a bookmark, retrieve bookmarks by URL, recent bookmarks, tree retrieval, search and autocomplete suggestions.
- Firefox therefore treats history and bookmarks as structured storage domains, not merely flat URL lists. Bookmarks have a tree/folder model; history includes visit and metadata concepts.
- RAIN must decide its own data model, database schema, indexing, pagination, deletion semantics and backup/restore behavior. Mozilla's App Services/Rust storage is a reference to responsibilities, not a dependency or implementation to transplant.

### Search and address suggestions

- The archive contains separate search-engine models/providers, search middleware and Awesome Bar suggestion providers. Search-engine selection and suggestion generation are not the same responsibility.
- The search middleware family includes loading available engines, user-selected default engine, private-search selection, custom/additional engines and hidden/disabled engines.
- Bookmark/history storage also participates in autocomplete provider behavior, so a suggestion surface can aggregate different result sources (for example, search engines, history and bookmarks) without merging their underlying storage responsibilities.
- RAIN should keep URL navigation parsing separate from search query submission and from suggestion aggregation. The user's selected search engine must be persisted as product preference, while private-mode search behavior must be explicitly defined.
- Exact suggestion ranking and matching semantics remain pending a deeper review of provider implementations and source tests.

### Tracking protection and content blocking

- Gecko-specific tracking-protection exception storage is separated from the generic Engine content-blocking concepts and events. The adapter translates engine-originated block events into browser-facing state and allows site-specific exceptions.
- This reinforces the need for RAIN to distinguish the Engine's enforcement decision from the Browser's user-facing explanation and exception controls.
- RAIN must not claim protection merely because a UI toggle exists. The Engine must enforce the selected policy at request/resource level, with testable categories, exception scope and observable results.
- No Firefox blocklists, remote services or telemetry integrations are approved for RAIN by this research.

### Media session

- `GeckoMediaSessionDelegate.java` translates engine media-session callbacks (activation/deactivation, metadata, play/pause/stop, position, supported features and fullscreen) into generic EngineSession observer events.
- The separate media-session controller exposes control operations back to the active media session.
- This supports the RAIN module boundary: Engine detects and reports page media-session state; Browser forwards safe media context/events to Player through Core; Player owns playback UI and lifecycle.
- Media metadata and artwork should be treated as untrusted page-provided data. The Core event should carry only the minimum fields Player needs and must not include request credentials or raw headers.

### Crash and WebExtension lifecycle

- `CrashMiddleware.java` reacts to a crashed session by dispatching an engine-session suspension action for the affected tab. This is evidence that a crashed tab/session must be moved into a controlled suspended state rather than leaving a live-looking stale session reference.
- `WebExtensionMiddleware.java` tracks which tab is active for extension interaction and deactivates the prior tab's extension session when selection or session linkage changes.
- These patterns expose two independent concerns for RAIN: recovery from a renderer/engine failure, and lifecycle scoping for privileged page extensions.
- WebExtensions are a large compatibility and security surface. RAIN must not promise Firefox add-on parity until API coverage, extension process isolation, permission review, signing/trust policy and resource budgets are designed and tested.

### RAIN design conclusions

1. History and bookmarks require separate but interoperable data models; bookmarks need hierarchy and history needs visit metadata and efficient time-based queries.
2. Search input must distinguish URL intent from search intent; suggestion providers should be pluggable and independently testable.
3. Private browsing needs separate search selection and storage isolation rules; it must not accidentally reuse normal history/bookmark persistence.
4. Content blocking must be enforced inside the Engine/network pipeline, not implemented as a cosmetic browser preference.
5. Media-session callbacks are an integration surface for Player, not a reason for Browser to own playback.
6. Engine crash recovery requires explicit per-tab suspended/crashed states, session disposal and safe restore decisions.
7. Extension compatibility is a separate security-heavy workstream; do not treat the existence of WebExtension classes in Firefox as proof that a small first implementation can support arbitrary extensions.

## 21. Research coverage update — pass 5

| Area | Status | Evidence |
|---|---|---|
| History storage and visit model | INITIAL REVIEW | PlacesHistoryStorage and related concept abstractions |
| Bookmark hierarchy and CRUD | INITIAL REVIEW | PlacesBookmarksStorage and bookmark storage abstractions |
| Search engine selection/providers | INITIAL REVIEW | SearchMiddleware and AwesomeBar provider family |
| Tracking protection exceptions | INITIAL REVIEW | GeckoTrackingProtectionExceptionStorage and generic content-blocking concepts |
| Media session | INITIAL REVIEW | GeckoMediaSessionDelegate and generic observer/controller concepts |
| Engine crash lifecycle | INITIAL REVIEW | CrashMiddleware and EngineAction suspension path |
| WebExtension lifecycle | INITIAL REVIEW | WebExtensionMiddleware and extension state/action family |

These are initial semantic reviews of decompiled Android frontend code. They do not establish full Firefox behavior, complete native engine implementation knowledge, or standards conformance.

## 22. Next research pass

- Deepen Engine research: HTML tokenizer/tree builder tests, DOM event/mutation algorithms, CSS cascade/invalidation, layout/reflow tests, WebRender/compositor, SpiderMonkey runtime/GC, Necko TLS/cache/CORS and Fission process architecture.
- Review media decoding, image/font loading, text shaping/Thai line breaking, accessibility and Android integration.
- Continue native storage implementation/tests: cookie jar, OriginAttributes propagation, QuotaManager, IndexedDB, DOM storage, Cache API and private browsing cleanup.
- Build the complete feature-to-RAIN ownership and compatibility matrix after the subsystem passes above.


## 23. Storage and privacy review — pass 6 (2026-12-09)

This pass combined targeted inspection of the supplied Firefox Android archive with current official Firefox source documentation. The archive is an Android application package with decompiled frontend code and compiled Gecko native libraries; it does not expose the complete native C++/Rust storage implementation as readable source.

### Android frontend findings from the supplied archive

Reviewed paths:

- `org/mozilla/fenix/settings/deletebrowsingdata/DefaultDeleteBrowsingDataController.java`
- `org/mozilla/fenix/home/privatebrowsing/controller/DefaultPrivateBrowsingController.java`
- `org/mozilla/fenix/components/appstate/privatebrowsinglock/PrivateBrowsingLockReducer.java`
- `org/mozilla/fenix/bookmarks/PrivateBrowsingLockMiddleware.java`
- `org/mozilla/fenix/settings/trustpanel/middleware/TrustPanelMiddleware$clearSiteData$1.java`
- `org/mozilla/fenix/settings/trustpanel/ui/ClearSiteDataDialogKt.java`
- `mozilla/components/browser/session/storage/SessionStorage.java`
- `mozilla/components/browser/state/engine/middleware/EngineDelegateMiddleware.java`

Observed behavior and boundaries:

- The browsing-data controller is a Browser/product coordinator. Its dependencies include an Engine abstraction, HistoryStorage, PermissionStorage, BrowserStore/AppStore, tab-removal and download-removal use cases, and Settings. This indicates that “clear browsing data” spans multiple owners rather than being one database deletion.
- The controller exposes separate operations for clearing data on quit, deleting site permissions, and invoking engine data-cleanup behavior. Some cleanup paths launch coroutine jobs; ordering/completion semantics must be checked against original Kotlin source before RAIN adopts any exact workflow.
- The site trust-panel clear action passes a site/base-domain value to Engine data cleanup and then dismisses the UI. The decompiled bitmask used to select data categories is not decoded here; do not infer its exact category list from the numeric value.
- The private-mode controller switches the active BrowsingMode through a manager and may create a new home tab depending on the homepage-as-new-tab setting. This is product-level mode selection, not proof of how the Engine isolates cookies or storage.
- The private-browsing lock middleware intercepts actions that open bookmarks in private tabs. If the private screen is locked, it stores the pending action, requests authentication, and replays the action after an authorization action. This is an app privacy gate around UI access, separate from web-origin storage isolation.
- The private-browsing lock reducer updates app state for the lock status. The decompiled reducer is small, but the full lock/unlock lifecycle, Android authentication policy and process-death behavior still need source/test verification.
- SessionStorage serializes recoverable BrowserState through a writer under a file lock. It filters a crashed-parent placeholder and validates the selected-tab reference before writing. The inspected implementation does not establish the complete private-tab exclusion policy; that remains an explicit unknown.
- EngineDelegateMiddleware routes a ClearData action to an asynchronous Engine delegate path. Browser state/action handling and actual engine storage deletion therefore have distinct responsibilities.

### Official Mozilla documentation findings

- Gecko `OriginAttributes` distinguish security contexts that would otherwise share a principal identity. The documented attributes include `PrivateBrowsingId`, `UserContextId`, `FirstPartyDomain` and `PartitionKey`; these attributes participate in private-mode isolation, container identity, first-party isolation and cache isolation.
- Firefox HTTP cache scope is not keyed by URL alone. Its load-context information includes private-browsing state, anonymous-load state and origin attributes; differing context arguments create distinct cache storage objects.
- Firefox state partitioning double-keys client-side state by the resource origin and top-level site. Documented storage APIs include localStorage, sessionStorage, Cache API, IndexedDB, Broadcast Channel, Shared Workers and Service Workers; the HTTP cache is also network-partitioned.
- Firefox's storage tooling exposes cookies, local/session storage, IndexedDB and Cache Storage as separate stores, organized by origin (with cookies using host-oriented grouping). This is useful as a capability inventory, not evidence that the Android archive contains the native storage implementation.
- Firefox cookie-purging documentation lists multiple coordinated data categories, including cookies, network/image cache, DOM quota storage (including IndexedDB, localStorage, Service Workers and DOM Cache), permissions and authentication-related state. The documented purge operation may span origin-attribute contexts; this is a special anti-tracking cleanup policy and must not be confused with a user's ordinary per-site clear action.
- Mozilla's storage and privacy documentation demonstrates that private browsing, containers, first-party isolation and network partitioning are not merely UI labels. They affect principal identity and the storage/network context used by the Engine.

### RAIN architecture implications

1. Introduce a single, immutable security/storage context for every navigation and resource request. At minimum it must carry the effective origin, top-level site, normal/private mode and any future container identity. Every storage and network subsystem must receive the same context rather than independently guessing it.
2. Do not model cookies, HTTP cache, localStorage, sessionStorage, IndexedDB, Cache API, service-worker data, permissions and browser history as one undifferentiated “site data” store. They have different keys, lifetimes, APIs and clearing semantics.
3. Private browsing must be an Engine-enforced storage/network context, not only a private tab list or locked screen. Define memory/disk persistence, process lifetime, last-private-tab closure, crash recovery and cleanup guarantees before implementation.
4. Define clear-data operations as explicit typed scopes (selected origin/site, selected data categories, normal/private/container context, and all-data scope). Make completion observable and testable; avoid fire-and-forget UI dismissal that can falsely imply deletion completed.
5. Keep Browser product history/bookmarks and Engine web-origin storage separate. A site-data clear should not silently erase user downloads, saved pages, bookmarks or unrelated app data.
6. Do not persist private tab URLs, page titles, form state or session snapshots into normal session restore. The exact retention/cleanup policy must be an explicit RAIN decision and covered by crash/process-death tests.
7. Partitioning is a security boundary. Test cross-top-level-site iframe access, same-origin behavior, scheme/port separation, private-vs-normal state, container separation if supported, and cache reuse across contexts.
8. Never pass cookies, authentication values or raw request headers through the Core Message Bus to Downloader, Player, Offline, Translate or TTS.

### Facts, limitations and unknowns

- Fact: the archive's Android frontend coordinates data deletion across Engine, history, permissions, tabs and downloads.
- Fact: the private browsing lock middleware protects access to private-tab bookmark actions at the product/UI layer.
- Fact: official Firefox documentation describes origin attributes and partitioned storage/cache contexts as Engine-level security mechanisms.
- Limitation: the supplied archive contains compiled Gecko native libraries (including libxul) rather than readable native source for the storage engine; JADX output is decompiled Android frontend code and has known decompilation errors.
- Unknown: exact native cookie jar, QuotaManager, IndexedDB, DOM storage and Cache API algorithms and their corresponding test suites.
- Unknown: exact Firefox Android private-session persistence/cleanup behavior from the inspected archive; SessionStorage alone is insufficient to establish it.
- Unknown: exact numeric data-category mapping passed by the decompiled clear-site-data call.
- No Firefox source, binary, resource or asset has been copied into RAIN.

## 24. Official sources reviewed in pass 6

- Gecko security checks / OriginAttributes: https://firefox-source-docs.mozilla.org/content-security/index.html
- HTTP cache architecture and load-context isolation: https://firefox-source-docs.mozilla.org/networking/cache2/doc.html
- Firefox state partitioning overview: https://developer.mozilla.org/en-US/docs/Web/Privacy/Guides/State_Partitioning
- Firefox Storage Inspector storage inventory: https://firefox-source-docs.mozilla.org/devtools-user/storage_inspector/index.html
- Cookie purging and coordinated site-data categories: https://firefox-source-docs.mozilla.org/toolkit/components/antitracking/anti-tracking/cookie-purging/index.html
- Mozilla DOM workers/storage source directory overview: https://firefox-source-docs.mozilla.org/dom/workersAndStorage/CodeStyle.html


## 25. Storage process ownership and API behavior — pass 7 (2026-12-09)

This pass deepened the official-source review of how Firefox divides storage work across processes and how storage APIs affect responsiveness and lifecycle.

### Storage ownership across process boundaries

- Firefox's Storage Panel architecture documentation states that the newer Fission-aware design does not rely on one global Storage actor. Storage-type-specific actors are created by watchers.
- The documented ownership split is not uniform: Cookies and IndexedDB watchers are parent-process responsibilities, while LocalStorage, SessionStorage and Cache watchers can run in the content process. This is a DevTools observation architecture, not a complete statement of every storage API's runtime implementation; it is still useful evidence that storage visibility and ownership cross process boundaries.
- Firefox's general Gecko architecture describes a multi-process application with asynchronous IPC abstractions. Browser-side storage management must therefore tolerate process creation/destruction and asynchronous state changes.
- IndexedDB deletion can fail when active connections remain open. The official Storage Inspector documentation describes this as a common reason a database cannot be deleted and warns the user. RAIN must account for blocked deletion and connection lifecycle rather than assuming filesystem removal is immediate.

### API responsiveness and data model

- Mozilla performance guidance warns that LocalStorage is synchronous and can block the main thread; IndexedDB is asynchronous and performs disk operations off the main thread.
- IndexedDB exposes structured-clone semantics and supports data beyond JSON strings (for example, structured values and binary objects). A JSON-file key/value store is not a drop-in replacement for IndexedDB.
- The official Storage Inspector surfaces distinct data models: cookies have attributes such as domain, path, expiry, HttpOnly, Secure and SameSite; IndexedDB is organized as database -> object store -> records/indexes; Cache Storage is organized by origin -> named cache; local/session storage are origin-scoped key/value items.
- Firefox's documented IndexedDB performance testing uses dedicated Browsertime/Raptor workloads and CI test selection. This is evidence that storage correctness and storage performance need separate measurements.

### RAIN implications added by this pass

1. Keep synchronous Web Storage operations tightly bounded and model their blocking semantics accurately; do not implement them as arbitrary asynchronous calls that change observable web behavior. At the same time, prevent unbounded storage work from blocking Android UI.
2. IndexedDB needs transaction scheduling, structured-clone support, version upgrades, active-connection tracking, blocked/versionchange events, quota integration and crash-safe persistence. These are separate implementation requirements, not a simple database wrapper.
3. Storage subsystem interfaces need explicit process/thread ownership and asynchronous IPC rules. A storage operation must not hold mutable DOM objects or privileged Android references across process boundaries.
4. Define deletion results with states such as completed, blocked-by-open-connection, denied, cancelled and failed; the UI must not report success before the storage owner confirms completion.
5. Test storage semantics separately from performance: API conformance, origin/partition boundaries, transaction ordering, blocked upgrades/deletes, process termination and quota failure all need deterministic tests.

### Facts, limitations and unknowns

- Fact: official Firefox documentation describes different process-side watchers for different storage categories in its Fission-aware Storage Panel architecture.
- Fact: Mozilla documentation distinguishes synchronous LocalStorage from asynchronous IndexedDB disk operations.
- Fact: open IndexedDB connections can block database deletion.
- Limitation: the Storage Panel architecture describes DevTools watchers, not a complete implementation blueprint for RAIN or a complete map of all runtime actors.
- Unknown: exact Gecko parent/content process ownership for every storage API operation and all Android-specific process constraints; requires direct native source and test review.
- Unknown: exact current Gecko quota and eviction algorithms and the full IndexedDB transaction/actor implementation.

## 26. Official sources reviewed in pass 7

- Fission-aware Storage Panel actor ownership: https://firefox-source-docs.mozilla.org/devtools/tools/storage.html
- IndexedDB storage inspection, object stores and blocked deletion: https://firefox-source-docs.mozilla.org/devtools-user/storage_inspector/indexeddb/index.html
- Mozilla performance guidance for LocalStorage and IndexedDB: https://firefox-source-docs.mozilla.org/performance/bestpractices.html
- IndexedDB performance testing and Raptor/Browsertime: https://firefox-source-docs.mozilla.org/testing/perfdocs/IndexedDB.html
- Gecko multi-process architecture and asynchronous IPC: https://firefox-source-docs.mozilla.org/overview/gecko.html
- Storage API implementation areas and DOM storage ownership: https://firefox-source-docs.mozilla.org/dom/workersAndStorage/index.html


## 27. Storage implementation boundaries and security review — pass 8 (2026-12-09)

This pass re-audited the supplied Android archive for storage-related implementation evidence and cross-checked Mozilla's current source-tree ownership, networking review guidance, IPC model and performance documentation. It does not claim to inspect Gecko native source from the APK: the archive contains compiled native libraries, and the targeted native source paths are absent.

### Archive evidence and limits

Reviewed exact archive paths:

- `org/mozilla/fenix/settings/deletebrowsingdata/DefaultDeleteBrowsingDataController.java`
- `org/mozilla/fenix/settings/deletebrowsingdata/DefaultDeleteBrowsingDataController$deleteCookiesAndSiteData$2.java`
- `org/mozilla/fenix/settings/deletebrowsingdata/DefaultDeleteBrowsingDataController$deleteCachedFiles$2.java`
- `org/mozilla/fenix/nimbus/ThirdPartyCookieBlocking.java`
- `mozilla/components/browser/state/engine/middleware/EngineDelegateMiddleware$clearData$1.java`
- `org/mozilla/fenix/settings/trustpanel/middleware/TrustPanelMiddleware$clearSiteData$1.java`

Observed:

- The Android browsing-data controller delegates cleanup through the generic Engine/DataCleanable abstraction. Its cookie/site-data and cached-file coroutine wrappers invoke separate Engine clear-data calls. The integer bitmasks in decompiled output are deliberately not decoded into category names because the matching enum/constants were not established from authoritative source in this pass.
- The cached-files path also requests deletion of the translation language-model cache through a separate Engine translation-model API. This demonstrates that the product-level “clear cached files” action may coordinate more than one Engine-owned cache, but does not prove the exact user-visible category mapping.
- The third-party-cookie configuration object exposes separate enabled, enabled-normal and enabled-private values. Its decompiled defaults report overall=false, normal=false and private=true. Treat this strictly as the archive's captured configuration defaults, not a permanent Firefox policy or a recommendation for RAIN.
- The site trust-panel clear action supplies a base-domain string to Engine cleanup, then proceeds with UI dismissal. Decompiled coroutine flow is insufficient to prove that every native deletion is complete before the dialog closes.
- The archive contains no readable `QuotaManager`, `ActorsParent.cpp`, `CookieService.cpp`, `CookieJarSettings`, `DOMStorage`, `OriginAttributes` or `HttpChannelChild.cpp` source paths. It also contains no IndexedDB implementation source tree. This is consistent with the archive being an Android APK/decompilation bundle, not a Gecko source checkout.

### Official Mozilla source-tree and security findings

- Mozilla's ownership directory identifies Quota Manager as the centralized quota-tracked storage manager and StorageManager implementation, with source under `dom/quota/**` and `dom/simpledb/**`. The local/session storage implementation is separately identified under `dom/localstorage/**` and `dom/storage/**`. These are useful source-navigation boundaries, not a substitute for reading those files and tests.
- Mozilla's DOM Workers & Storage code-style page lists distinct implementation areas for `dom/indexedDB`, `dom/localstorage`, `dom/quota`, `dom/serviceworkers` and `dom/workers`. This confirms that storage is spread across coordinated subsystems rather than one monolithic database layer.
- Necko review guidance explicitly treats the content process as untrusted: values arriving from child processes must be validated/recomputed in the parent; security-sensitive keys must include OriginAttributes; principals should be used for security checks rather than trusting a URI string; anonymous requests must not reuse connections that carry cookies.
- IPDL defines typed parent/child actor endpoints bound to specific threads/processes and predeclared messages. This reinforces that process boundaries are explicit contracts, not ordinary in-process method calls.
- Mozilla's Android simpleperf example shows QuotaManager initialization walking per-origin storage metadata on a dedicated QuotaManager IO thread. The example also demonstrates that profile growth can make startup work scale with the number of stored origins. This is a measured case study, not a universal performance guarantee.
- Mozilla's IPC documentation describes shutdown as phased; QuotaManager shutdown is a distinct late phase and may be IO-heavy/hang-prone. RAIN must therefore design deterministic storage shutdown and not rely on abrupt process termination as normal cleanup.

### RAIN design implications

1. Separate the storage facade from concrete stores: Cookie Jar, HTTP Cache, Web Storage, IndexedDB, Cache Storage, Service Worker storage and Quota Manager need explicit ownership and interfaces.
2. A shared immutable request/security context must be created by trusted navigation code and propagated to network/storage owners. Content-controlled messages cannot choose arbitrary origin, partition or storage identity.
3. Parent/privileged code must validate every security-relevant identity and operation received from a content process. Never trust a child-provided origin string or origin identifier without binding it to the sender's principal/context.
4. Cookie handling must be request-context aware. Anonymous/no-cookie requests must not be allowed to ride a connection that carries authenticated cookie state; cookie policy must be enforced in the network owner, not only in UI preferences.
5. Quota accounting and eviction need explicit budgets, per-origin usage accounting, safe locking, cancellation and observable failure. Avoid a startup design that scans every origin synchronously on the UI or Engine main thread.
6. Storage shutdown needs an ordered lifecycle: stop new work, settle/cancel transactions, flush durable state, close databases and actors, then release profile resources. Crash recovery must handle incomplete writes.
7. Cache deletion, cookie deletion, site storage deletion and translation-model cache deletion are separate operations. RAIN's clear-data UI must name scopes precisely and report success only after the owning subsystem confirms completion.
8. The captured Firefox third-party-cookie defaults must not be copied as a RAIN policy. RAIN's cookie policy needs a separate product/security decision and standards review.

### Facts, limitations and unknowns

- Fact: the supplied APK archive exposes Android-level clear-data coordination and a feature-flag object for third-party-cookie modes.
- Fact: official Mozilla documentation assigns Quota Manager, DOM storage and IndexedDB to distinct source areas and documents defensive parent-side validation for Necko IPC.
- Fact: Mozilla documents QuotaManager IO and profile shutdown as lifecycle/performance concerns.
- Limitation: no native Gecko source or native test files were present in the supplied archive; the above native findings come from official documentation, not from decompiling native code.
- Unknown: exact cookie acceptance/sending algorithm, SameSite/prefix enforcement, connection-pool partitioning, quota eviction rules, IndexedDB transaction locking and recovery, DOM Storage journal format, and Android process ownership. These require a pinned Mozilla source checkout and direct source/test review.
- No Mozilla code, binaries, resources or product assets have been copied into RAIN.

## 28. Official sources reviewed in pass 8

- Mozilla source ownership map — Quota Manager and local/session storage: https://firefox-source-docs.mozilla.org/mots/index.html
- DOM Workers & Storage implementation areas: https://firefox-source-docs.mozilla.org/dom/workersAndStorage/CodeStyle.html
- Necko patch review security guidance: https://firefox-source-docs.mozilla.org/ai-agent-tools/skills/necko-review/SKILL.html
- IPDL actor/process/thread model: https://firefox-source-docs.mozilla.org/ipc/ipdl.html
- Android simpleperf example — QuotaManager IO and profile startup: https://firefox-source-docs.mozilla.org/ai-agent-tools/skills/profiler-analysis/references/simpleperf-non-rooted-firefox-startup.html
- Gecko shutdown phases and QuotaManager shutdown: https://firefox-source-docs.mozilla.org/ipc/proc_shutdown.html
- Necko networking source/docs map: https://firefox-source-docs.mozilla.org/networking/index.html


## 29. Rendering pipeline and incremental layout research — pass 9 (2026-12-09)

This pass moved from storage to the document-to-screen pipeline, using Mozilla's layout/rendering design documentation and the previously inspected representative native source files in the archive. The APK archive still does not contain the complete Gecko C++/Rust source or its test tree, so this pass is a design-document review rather than a full source/test audit.

### Rendering and layout model

- Gecko distinguishes the DOM/content tree from the frame tree used for visual layout. They are related but not one-to-one: some DOM nodes have no frame, some produce multiple frames, and fragmentation/bidi can split visual representation.
- Frame construction is a distinct operation from reflow. Frame construction establishes the visual tree shape; reflow computes frame geometry under layout constraints.
- Frame lifetime is managed by the presentation/layout owner; frames are not general-purpose reference-counted objects and must not be retained as stable DOM identities. Frame access is main-thread constrained within the owning process.
- Reflow is incremental. Dirty-frame and dirty-descendant state allows coalescing updates; intrinsic inline-size invalidation is a separate concern. A small DOM change should avoid recomputing unrelated document regions where dependencies allow it.
- Style, frame construction, layout and painting can be buffered. Script-visible reads that require current geometry/style can force synchronous flushes, exposing a performance cliff and potentially causing repeated layout work.
- Gecko's dynamic-change documentation describes propagation from content mutations through style, frame tree, geometry and screen updates. It explicitly relies on batching and flush boundaries so script sees the required synchronous semantics without forcing every internal update to happen immediately.
- Rendering documentation describes the broad pipeline as DOM + JS + CSS -> frame tree/style data -> display/scene construction -> GPU-oriented rendering. Glyph rasterization and SVG have distinct preparation paths; not all content is simply sent directly to the GPU.

### Test and diagnostic implications

- Reftests compare rendered output against reference images and can exercise asynchronous readiness, invalidation, display-list behavior and WebRender rasterization.
- Layout debugger outputs can expose matched CSS rules, stylesheets, DOM/content tree, text runs, frames and retained display lists. These are useful debugging artifacts but do not replace automated conformance tests.
- Performance tests must detect forced synchronous style/layout flushes as well as total frame time. A page that looks correct after a full-document reflow may still have unacceptable incremental-update performance.
- Geometry tests need to cover fragmentation, inline wrapping, bidi text, overflow, dynamic insertion/removal, style changes and font metric changes. The exact supported subset must be stated for each RAIN milestone.

### RAIN design implications

1. Keep DOM identity and visual-layout objects separate. DOM nodes must not be represented by a single permanent layout rectangle or frame pointer.
2. Introduce explicit invalidation categories for style, frame construction, intrinsic sizing, layout geometry, paint and compositing. Changes should propagate only to dependent stages.
3. Define safe flush points for script-observable APIs such as geometry/style reads. Batch mutations and avoid accidental repeated synchronous layout.
4. Make layout and rendering incremental by design; do not start with a renderer that rebuilds the entire page for every DOM mutation and then assume it can scale to modern sites.
5. Keep layout-thread ownership explicit. DOM/layout object access must follow a documented thread/process rule; cross-process rendering inputs should be immutable snapshots or validated messages.
6. Build deterministic reftests and pixel/golden tests early, including font/Thai text cases, but also measure invalidation area, layout work and frame latency separately from pixel correctness.
7. Treat the frame tree/display list as derived state that can be rebuilt after invalidation or process recovery; persistent browser session state should store document/navigation state, not raw layout pointers.

### Facts, limitations and unknowns

- Fact: Mozilla's layout documentation describes a frame tree distinct from the DOM/content tree, main-thread frame ownership, separate frame construction and reflow, and incremental dirty-state propagation.
- Fact: Mozilla documents dynamic-change batching/flushes and the cost of synchronous style/layout reads.
- Fact: Firefox reftests and layout-debugger tools provide reference-image and structural diagnostics.
- Limitation: the archive's native files are representative decompilation outputs and compiled binaries; the full layout implementation and test suites were not available in the ZIP.
- Unknown: exact RAIN layout object model, supported CSS formatting contexts, invalidation graph, text shaping backend, GPU API, tile strategy and Android surface lifecycle. These are B2 architecture decisions, not conclusions to invent during research.
- No Mozilla implementation code, test files, binaries or assets have been copied into RAIN.

## 30. Official sources reviewed in pass 9

- Gecko Layout Overview — frame tree, frame construction, reflow and frame lifetime: https://firefox-source-docs.mozilla.org/layout/LayoutOverview.html
- Dynamic change handling across DOM/style/layout/paint: https://firefox-source-docs.mozilla.org/layout/DynamicChangeHandling.html
- Firefox rendering pipeline overview: https://firefox-source-docs.mozilla.org/gfx/RenderingOverview.html
- Layout visual tests and invalidation/reftest behavior: https://firefox-source-docs.mozilla.org/layout/Reftest.html
- Layout debugger and structural dumps: https://firefox-source-docs.mozilla.org/layout/LayoutDebugger.html
- Frontend performance guidance for style flushes and synchronous reflow: https://firefox-source-docs.mozilla.org/performance/bestpractices.html


## 31. Cross-subsystem research baseline — 2026-12-09

This section consolidates the nine subsystem passes and records the initial Firefox research inventory at the documented research/architecture-input level. It was previously treated as a B1 closeout, but the owner's 2026-12-10 decision to evaluate selected official Mozilla source components reopened B1 for source-family, generator, file-level license and transitive dependency review. Section 31 is therefore a research baseline, not final B1 completion. It does NOT mean every line of Mozilla's source tree has been read, that the supplied APK contains Gecko source, or that RAIN has Firefox parity.

### 31.1 HTML parsing and encoding

- Firefox source ownership: `parser/html/**`; legacy XML/HTML parser paths are separate. Mozilla source-tree documentation identifies this as the HTML parser implementation area.
- Representative RAIN-relevant archive/native source previously inspected: `parser/html/nsHtml5TreeOpExecutor.cpp` (tree-operation execution); archive also contains compiled `libxul.so`, not a full native source checkout.
- Required behavior to account for: byte-stream encoding decisions, tokenization, insertion modes/tree construction, malformed markup recovery, parser pause/resume around scripts, streaming input, and fragment parsing.
- Test references: Web Platform Tests HTML parsing/tree-construction suites; parser-specific Gecko tests under parser/html test directories; broader WPT harness.
- RAIN owner: Engine. Browser owns navigation/document lifecycle, not parsing algorithms.
- Unknowns: exact current Gecko tokenizer/tree-builder source behavior and full test manifests were not available in the supplied APK; a pinned source checkout is needed for line-by-line implementation comparison.

### 31.2 DOM, WebIDL, events and workers

- Source areas: `dom/base/**`, `dom/events/**`, `dom/bindings/**`, `dom/workers/**`; Mozilla DOM documentation covers navigation, IPC, script security, WebIDL, workers/storage and microtask ordering.
- Representative archive/native source previously inspected: `dom/base/Document.cpp`; Android-facing source families include EngineSession and page feature delegates. Mozilla Inspector architecture documents mutation notifications and DOM tree actor behavior.
- Required behavior: node/document lifetime, tree mutation, event capture/target/bubble, default actions, shadow DOM boundaries, MutationObserver delivery, microtask checkpoints, WebIDL conversion/brand checks, workers and cross-process DOM constraints.
- Test references: WPT DOM/events/MutationObserver/WebIDL/workers; Gecko mochitests and WebIDL parser tests.
- RAIN owner: Engine. Browser only consumes safe page/navigation events through its adapter.
- Unknowns: exact supported DOM/API subset and process ownership must be decided in B2; do not claim full DOM coverage.

### 31.3 CSS parser, cascade and style system

- Source areas: `layout/style/**`, Servo/Stylo Rust style implementation, CSS loader/scanner/parser and CSSOM.
- Representative archive/native source previously inspected: `layout/style/ServoStyleSet.cpp`.
- Findings: stylesheet source data and computed style are distinct; rule matching/cascade produces computed values; style data is structured for sharing/optimization; dynamic changes require invalidation and flush discipline. Current Firefox uses the parallel Rust Stylo style system; older Gecko style documentation is explicitly historical and must not be mistaken for the current implementation.
- Test references: WPT CSS test suites, style-system unit tests, mochitests and layout reftests for observable rendering/cascade outcomes.
- RAIN owner: Engine.
- Unknowns: exact CSS module compatibility profile, selector invalidation algorithms, cascade layers/container queries and implementation-language boundary require B2 decisions.

### 31.4 Layout, text and viewport geometry

- Source areas: `layout/base/**`, `layout/generic/**`, `layout/forms/**`, `layout/tables/**`, `layout/svg/**` and text/font subsystems.
- Representative archive/native source previously inspected: `layout/base/PresShell.cpp`; additional layout and frame-tree behavior cross-checked against Mozilla layout documentation.
- Findings: DOM tree and frame tree are distinct; frame construction and reflow are separate; incremental dirty-state propagation is required; script-visible geometry/style reads can force synchronous flushes; layout is not equivalent to assigning one rectangle per DOM node.
- Test references: layout reftests, WPT CSS layout tests, dynamic-change/invalidation tests and performance suites.
- RAIN owner: Engine.
- Unknowns: initial formatting-context scope, fragmentation, flex/grid/tables, writing modes, zoom and mobile viewport behavior are not yet a RAIN implementation spec.

### 31.5 Graphics, rasterization, compositor and input scrolling

- Source areas: `gfx/**`, `gfx/wr/**`, compositor and APZ modules.
- Findings: display-list/scene construction is distinct from layout; WebRender has standalone Rust tests, raw tests and reftests; APZ uses input intent and transforms to support responsive pan/zoom while rendering proceeds asynchronously; vsync aligns compositor, refresh/painting and input.
- Test references: WebRender wrench tests, graphics reftests, APZ tests, pixel/reference tests and Android surface/device tests.
- RAIN owner: Engine plus Android Platform Adapter; Browser owns user-facing controls and gestures policy.
- Unknowns: RAIN GPU API, software fallback, tile/cache strategy, surface lifecycle and device matrix require B2 and measured prototypes.

### 31.6 JavaScript runtime and garbage collection

- Source areas: `js/src/**` (SpiderMonkey), bytecode/interpreter/JIT/GC/WASM.
- Representative archive/native source previously inspected: `js/src/frontend/Parser.cpp` and `js/src/vm/Interpreter.cpp`.
- Findings: a modern engine includes parser, bytecode, interpreter, tiered JIT, runtime objects, garbage collection and WebAssembly; GC rooting and exception/OOM discipline are security-critical. JIT is not a free add-on and must be justified by profiling.
- Test references: Test262 via `mach jstests`, SpiderMonkey `mach jit-test`, GC stress/compacting modes, JSAPI tests and WPT JavaScript/Web API tests.
- RAIN owner: Engine. The initial RAIN prototype must define an explicit compatibility subset and must not promise full modern-JS compatibility without evidence.
- Unknowns: RAIN runtime language, GC design, bytecode, JIT/WASM feasibility and memory ceilings remain B2 decisions.

### 31.7 Networking, TLS, HTTP and resource loading

- Source areas: `netwerk/**`, NSS, URL/URI handling, HTTP channel/cache, socket and DNS services.
- Representative archive/native source previously inspected: `netwerk/protocol/http/nsHttpChannel.cpp` and `netwerk/protocol/http/HttpChannelParent.cpp`.
- Findings: Necko owns URL/network transfers and supports protocol-level behavior beyond a simple HTTP GET; TLS is provided through NSS; content processes are untrusted and parent-side IPC validation is mandatory; anonymous requests must not reuse authenticated cookie-bearing connections; security keys require origin attributes/principal context.
- Test references: Necko xpcshell unit tests, browser/chrome tests, mochitests for WebIDL-triggered APIs, WPT Fetch/XHR/WebSocket and HTTP protocol test servers.
- RAIN owner: Engine. Downloader receives only explicit user-initiated download intents; it is not the page resource loader.
- Unknowns: HTTP/2 and HTTP/3 support strategy, certificate UI, proxy/DNS behavior, connection pooling, service workers, CSP/CORS completeness and cache semantics require scoped compatibility decisions.

### 31.8 Cookies, storage and profile lifecycle

- Source areas: `netwerk/cookie/**`, `dom/quota/**`, `dom/indexedDB/**`, `dom/localstorage/**`, `dom/storage/**`, Cache API/service workers and profile storage.
- Representative Android archive source reviewed in passes 6–8: browsing-data deletion controller, Engine clear-data middleware, per-site clear action and third-party-cookie configuration. Native storage source is not present in the APK archive.
- Findings: storage types have distinct data models, API semantics and lifecycles; LocalStorage is synchronous while IndexedDB is asynchronous; open IndexedDB connections can block deletion; quota/profile startup and shutdown require dedicated IO/lifecycle design; private/partition context is an Engine security boundary.
- Test references: WPT IndexedDB/Web Storage/Cache API/cookies, Gecko xpcshell storage tests, quota tests, crash/recovery tests and performance suites.
- RAIN owner: Engine; Browser owns history/bookmarks; Offline owns saved-page content and retention; Downloader owns download queue/files.
- Unknowns: exact quota/eviction policy, cookie algorithms, IDB transaction recovery and Android process ownership require native-source/test inspection before those components are implemented.

### 31.9 Security, origin and process isolation

- Source areas: content-security, principals, `dom/ipc/**`, IPDL, Fission/site isolation, sandbox, permissions and Necko security boundaries.
- Findings: origin identity is richer than a URL string; security checks should use principals/context; child processes are untrusted; messages are typed and asynchronous; process/site isolation reduces cross-site compromise impact. Private mode and storage partitioning must be enforced below the UI.
- Test references: WPT security/CORS/CSP/SOP suites, mochitests, IPDL tests, browser integration tests, fuzzing and Android process-death tests.
- RAIN owner: Engine security boundary and Android process adapter; Browser presents permission prompts but cannot grant page code privileged access.
- Unknowns: whether RAIN's first renderer runs in an isolated Android process, sandbox profile, IPC protocol and recovery model are blocking B2 decisions.

### 31.10 Media, image and download discovery

- Source evidence: archive Android feature classes for media-session delegates, download detection and Engine session events; Mozilla Gecko architecture and Android Components documentation.
- Findings: web media decoding/playback state belongs to Engine/platform integration; RAIN Player owns playback UX/session. Browser detects safe user-initiated download intent and hands it to Downloader; ordinary subresource loading remains Engine-owned. No DRM bypass.
- Test references: WPT media, media playback integration tests, codec/device matrix, lifecycle/audio-focus tests and Android intent/download tests.
- RAIN owner: Engine (resource/decode integration), Player (playback product), Downloader (transfers), Browser (handoff and controls).
- Unknowns: supported codecs, MSE/EME policy, hardware decode, surface transfer and Player handoff protocol require separate product and technical decisions.

### 31.11 Fonts, Unicode, Thai shaping and localization

- Source areas: `gfx/thebes/**`, `gfx/graphite2/**` where applicable, `intl/**`, font fallback/shaping and line-break code.
- Findings: text correctness requires shaping, fallback, bidi, grapheme/cluster handling, script-specific line breaking and font metrics; rendering tests can vary by platform/font rasterizer. Thai text must be a first-class test corpus, not a late UI polish item.
- Test references: WPT CSS text/writing-mode tests, shaping/font tests, layout reftests, Unicode/bidi tests and Android device golden tests using known fonts.
- RAIN owner: Engine text pipeline plus Android font/platform adapter; Browser localization is separate from page text shaping.
- Unknowns: selected shaping stack, font licensing/fallback, Thai line-break data, emoji/color-font support and cross-device determinism require B2 evaluation.

### 31.12 Accessibility

- Source areas: `accessible/**`, DOM accessibility tree, platform bridges and Android accessibility integration.
- Findings: Firefox maintains accessibility trees across processes; parent-side accessibility clients may consume cached remote trees. Accessibility semantics and focus cannot be reconstructed reliably from screenshots alone.
- Test references: accessibility tree/unit tests, WPT accessibility-related behavior where available, Android TalkBack manual/automated checks, focus order and announcement tests.
- RAIN owner: Engine produces semantic/accessibility tree; Android adapter exposes it; Browser UI must remain independently accessible.
- Unknowns: remote tree protocol, Android node mapping, dynamic updates and performance under large documents require a prototype and device validation.

### 31.13 Android frontend and Browser product architecture

- Source evidence reviewed in archive: Fenix BrowserState/reducers, session storage, BrowserFragment/menu/toolbar/home/tab tray/search/settings, permissions, downloads, history/bookmarks, crash and WebExtension middleware, media session delegate.
- Official architecture: Fenix product -> Android Components -> GeckoView -> Gecko; these layers are separate. RAIN does not adopt GeckoView/Android Components as its engine under the current owner decision.
- RAIN ownership: Browser product owns tabs/navigation/history/bookmarks/search/settings/UI; Engine owns page execution and web platform; Core is only the module message bus/contracts; Downloader/Player/Offline/Translate/TTS own their separate work.
- Test references: Fenix/Android Components/GeckoView unit and integration tests; Browser UI state/reducer tests; Android instrumentation and device lifecycle tests.
- Unknowns: exact RAIN Browser state model, process adapter and event contracts are to be finalized in B2 without changing Core contracts.

### 31.14 Cross-cutting test and quality strategy

Use a layered test strategy rather than one end-to-end “website opens” test:

1. Unit/property tests for parsers, URL/origin normalization, reducers, state machines and storage keys.
2. Fuzzing for HTML/CSS/JS/URL/HTTP parsing, binary decoders and IPC validation.
3. WPT for standards-observable HTML, DOM, CSS, JS and web APIs; pin a revision and record imported test licensing/metadata.
4. Reftest/golden tests for CSS/layout/text/graphics, with explicit device/font/scale baselines.
5. Security tests for SOP, CORS, CSP, cookie partitioning, private isolation, permissions, sandbox and hostile IPC.
6. Lifecycle tests for navigation cancellation, process death, renderer crash, memory pressure, background/foreground and storage shutdown.
7. Performance tests on target ARM64 Android hardware for startup, page load, script, layout, scroll, memory, thermal behavior and storage growth.
8. Browser UI and module integration tests, including absent/disabled module receivers and credential-free Core messages.
9. Report pass/fail/skip separately; no claim of CI success without a real run ID.

### 31.15 Firefox capability-to-RAIN ownership classification

| Capability | RAIN owner | Boundary / note |
|---|---|---|
| Tabs, navigation, address/search, history, bookmarks, settings | Browser | Product state/UI, not Engine parser internals |
| HTML/CSS/DOM/JS/layout/graphics | Engine | Runs locally on Android; RAIN-owned implementation |
| URL/HTTP/TLS/resource loading, cookies, web storage | Engine | Must enforce origin and private/partition contexts |
| Permissions and site security UI | Browser + Engine | Engine enforces; Browser explains/prompts |
| Media decoding/session integration | Engine + Player | Engine discovers/decodes; Player owns playback UX |
| Download queue and file transfer | Downloader | Browser/Engine only emits safe intent/metadata |
| Saved page capture and retention | Offline | Explicitly distinct from Engine caches and web storage |
| Translation | Translate | Browser provides safe page/selection context |
| Text-to-speech | TTS | Browser provides safe page/selection context |
| Module messaging | Core Contracts/Message Bus | Typed, minimal, no credentials/cookies/headers |
| Android surfaces, fonts, lifecycle, accessibility | Engine Platform Adapter + Browser UI | No Android UI types leak into engine core |
| Telemetry, analytics, user-data exfiltration | Prohibited | Local diagnostics only |
| DRM circumvention | Prohibited | No bypass |
| WebExtensions | Deferred/optional | Large privileged API/security project; no parity promise |

### 31.16 B1 completion statement and residual limits

B1 research coverage is now complete for the phase gate: archive/container inventory; Android product/frontend separation; all 14 subsystem areas in the research matrix; representative archive/native source paths; official Mozilla architecture/implementation documentation; test-family references; RAIN ownership mapping; security/performance/lifecycle implications; and explicit unknowns have been recorded.

Residual limitations are intentionally retained rather than hidden:
- The supplied APK is not a full Mozilla source checkout. Native C++/Rust implementation and test files are not all present in the ZIP; compiled libraries cannot be semantically read as source.
- 358 JADX decompilation errors mean some Android decompilation outputs may be incomplete or inaccurate.
- No independent Firefox build/test run was performed; test references are documented, not claimed as executed.
- No RAIN implementation or device performance measurements exist yet.
- The complete native source tree has not been read line-by-line; that is neither possible from this APK artifact nor required to establish the research map. Targeted native source/test inspection will continue as B2 risk resolution and later subsystem implementation preparation.

At the 2026-12-09 checkpoint, the initial Firefox research inventory was considered sufficient for the then-current B1 research gate and B2 was the next gate. The 2026-12-10 owner decision authorizing selective official-source reuse expanded the gate and reopened B1/B2. Current status is DOING for both phases; see §§33–36.

## 32. Consolidated official source and test index

- Gecko architecture, process model, Necko, SpiderMonkey, DOM, CSS, layout, graphics, profiles and principals: https://firefox-source-docs.mozilla.org/overview/gecko.html
- Source directory structure: https://firefox-source-docs.mozilla.org/contributing/directory_structure.html
- DOM design and WebIDL: https://firefox-source-docs.mozilla.org/dom/index.html and https://firefox-source-docs.mozilla.org/dom/bindings/webidl/index.html
- CSS/Stylo: https://firefox-source-docs.mozilla.org/layout/StyleSystemOverview.html
- Layout and dynamic changes: https://firefox-source-docs.mozilla.org/layout/LayoutOverview.html and https://firefox-source-docs.mozilla.org/layout/DynamicChangeHandling.html
- Graphics/WebRender/APZ: https://firefox-source-docs.mozilla.org/gfx/RenderingOverview.html and https://firefox-source-docs.mozilla.org/gfx/AsyncPanZoom.html
- WebRender standalone tests: https://firefox-source-docs.mozilla.org/testing/webrender/index.html
- SpiderMonkey and JS tests: https://firefox-source-docs.mozilla.org/js/ and https://firefox-source-docs.mozilla.org/js/test.html
- SpiderMonkey GC: https://firefox-source-docs.mozilla.org/js/gc.html
- Necko test strategy: https://firefox-source-docs.mozilla.org/networking/network_test_guidelines.html
- Automated test taxonomy: https://firefox-source-docs.mozilla.org/testing/automated-testing/index.html
- Accessibility architecture: https://firefox-source-docs.mozilla.org/accessible/Architecture.html
- Android product/build/testing: https://firefox-source-docs.mozilla.org/mobile/android/fenix.html and https://firefox-source-docs.mozilla.org/contributing/build/building_mobile_firefox.html
- Android accessibility guidance: https://firefox-source-docs.mozilla.org/mobile/android/shared/android/accessibility_guide.html


## 33. Owner-approved selective source reuse — pinned source audit (2026-12-10)

### Decision and scope

The owner has superseded the prior prohibition on copying Mozilla source. RAIN may copy and adapt selected source components from the official Firefox source tree. This does not authorize GeckoView, complete Gecko/libxul embedding, the complete Fenix application, unreviewed dependencies, or use of decompiled APK source/assets.

- Official source repository: https://github.com/mozilla-firefox/firefox
- Pinned audit commit: `931381b1133c7a436c9a9c63fb8d6fd100f65b51`
- The pin is a reproducible research baseline, not a blanket approval of all source files at that revision.
- No source code has yet been copied into the RAIN repository.

### Source files inspected at the pinned revision

| Candidate / file | Observed facts | Initial RAIN assessment |
|---|---|---|
| `js/src/moz.build` | MPL-2.0 header; exports a broad public JSAPI header surface from `js/public`; SpiderMonkey is built as a dedicated JS subsystem with its own tests and Rust subdirectory. | Strong initial candidate for INSEE integration study. Must audit the complete JSAPI, build flags, runtime dependencies, memory/thread model, Android ABI and JNI boundary. |
| `js/public/Initialization.h` | MPL-2.0; exposes initialization/shutdown APIs. | Candidate public embedding API; exact lifecycle and process/thread ownership need an integration design. |
| `js/public/Context.h` | MPL-2.0; documents one JSContext per JS/Wasm thread, JSContext/JSRuntime ownership and thread-affine destruction; first initialization/context creation must be single-threaded. | Important constraint for INSEE scheduling and isolated Renderer lifecycle. |
| `gfx/wr/webrender/Cargo.toml` | WebRender 0.62.0, Rust 2018, MPL-2.0; default feature is `static_freetype`; optional `gecko` feature enables `firefox-on-glean` and `glean`; `sw_compositor` enables `swgl`. | Candidate backend for SINGTO, not a full layout engine. Glean-related feature must not be enabled. Software output, Android GPU requirements, native packaging and transitive licenses need verification. |
| `gfx/wr/Cargo.toml` | WebRender is part of a Cargo workspace with examples, API, wrench and shell members; workspace patches and dependencies are declared at the root. | Not a standalone source folder that can simply be copied. Need a minimal, audited build graph and exact feature set. |
| `parser/html/nsHtml5Tokenizer.cpp` | File header is MIT, not MPL-2.0; file says it is generated and directs maintainers to edit `Tokenizer.java` and regenerate. | Potential HTML parser source family, but this generated file cannot be treated as a self-contained parser. Must inspect generator, tree builder, generated tables, paired classes and full MIT notice before reuse. |
| `parser/html/moz.build` | MPL-2.0 build file lists tokenizer, tree-builder, stream-parser and supporting sources; final target is `xul`; includes DOM-related local headers. | Parser is coupled to Gecko build/DOM infrastructure. A minimal source subset and replacement adapter would require a separate dependency and behavior audit. |
| `intl/lwbrk/LineBreaker.cpp` | MPL-2.0; uses ICU4X line-break iterators plus Mozilla types such as `nsTArray`, `nsThreadUtils`, `CheckedInt` and `ClearOnShutdown`. | Useful algorithm/integration reference; not directly portable as one file. Audit ICU4X version/license and remove Gecko-only lifecycle/types if adapting. |
| `layout/moz.build` | MPL-2.0; includes style, base, generic, forms, tables, SVG, IPC, MathML, painting and printing subdirectories; final target is `xul`. | Gecko layout is deeply integrated. Do not cherry-pick isolated layout files without tracing frame, DOM, style, IPC and graphics dependencies. |

### Verified build and architecture facts

- Mozilla's official SpiderMonkey build guide documents an Android `aarch64-linux-android` target and an Android NDK-based build path. This establishes upstream build-target support, not yet a successful RAIN/JNI integration.
- Mozilla's Rendering Overview describes a pipeline from DOM/style to Gecko frame tree and display list, then a serialized WebRender display list and GPU rendering path. WebRender therefore supplies a rendering backend, not the entire HTML/CSS/layout pipeline.
- The WebRender source README describes it as a Rust GPU-based 2D renderer and identifies OpenGL use. Its software compositor feature is visible in the pinned Cargo manifest, but Android software-frame output compatible with RAIN's existing PFD contract has not yet been demonstrated.
- Mozilla's source tree uses file-level licensing. The top-level `LICENSE` points to `toolkit/content/license.html`; individual source headers can carry different terms. The inspected HTML tokenizer is MIT while the inspected JSAPI, WebRender, layout build and line-break files carry MPL-2.0 headers. These examples are not a complete license inventory.

### Preliminary component map

| RAIN component | Firefox candidate | Status |
|---|---|---|
| INSEE — JavaScript Engine | SpiderMonkey public JSAPI + required runtime/build sources | Candidate; no import approved yet |
| SINGTO — Rendering Engine | WebRender backend, with RAIN-owned integration and the existing layout/paint contracts reviewed separately | Candidate; no import approved yet |
| HTML parser | Gecko HTML5 parser source family | Candidate for source-family study; generated MIT file and Gecko coupling require further review |
| CSS/style | Stylo/Servo style sources and Gecko integration | Not yet assessed at source-file/dependency level |
| Layout | Gecko `layout/` | High coupling to `xul`; no port decision |
| Thai line breaking | Gecko `intl/lwbrk` and ICU4X | Algorithm candidate; wrapper is not standalone |
| Networking | Necko `netwerk/` | No port decision; security and Gecko coupling require separate audit |

### Facts, hypotheses and unknowns

**Facts**
- The official source snapshot is pinned to `931381b1133c7a436c9a9c63fb8d6fd100f65b51`.
- SpiderMonkey has public C/C++ embedding headers and an upstream Android aarch64 build guide.
- WebRender is Rust-based, has an MPL-2.0 manifest, an optional Glean-related feature and a software-compositor feature.
- The inspected HTML tokenizer source is generated and carries an MIT notice.
- The inspected parser, layout and line-break build units are integrated into Gecko's `xul` target.

**Hypotheses**
- SpiderMonkey is likely the most direct Mozilla source candidate for INSEE because it exposes an embedding API and upstream Android aarch64 build instructions. Actual suitability depends on the full dependency/build graph, runtime behavior, JNI and resource measurements.
- WebRender may be usable as a SINGTO backend if its API can be integrated without violating RAIN's process isolation and PFD frame contract. This has not been proven.

**Unknown / not yet verified**
- Exact minimum native toolchain and Android API requirements for a RAIN-specific SpiderMonkey build.
- Whether SpiderMonkey can be built reproducibly with the current free CI runner and packaged within the app's resource limits.
- Exact JNI bridge design, JSContext lifecycle per Renderer, GC pressure, thread scheduling and security behavior.
- Whether WebRender's software compositor can produce a deterministic, bounded pixel stream compatible with RAIN's current PFD contract on Android arm64.
- Full transitive dependency licenses, binary sizes, build times, CVE posture and telemetry-free feature configuration for either candidate.
- Complete source-family dependency graphs and generator requirements for HTML parser, Stylo, layout and ICU4X.
- Whether any candidate requires changes to the existing architecture contracts. Such changes must be explicitly documented and approved before implementation.

### Immediate next research steps

1. Complete SpiderMonkey public API and Android aarch64 build/dependency audit.
2. Complete WebRender API, backend, software compositor and Android integration audit.
3. Trace the HTML parser generator and dependency closure; compare source family behavior with the existing E0 parser.
4. Study Stylo, layout and line breaking source families and classify which pieces can be separated from Gecko.
5. Produce a per-file reuse manifest with license, source SHA, dependencies, build method, security review, local modifications and NOTICE/source-distribution obligations.
6. Revise B2 architecture for the selected source components and native toolchain before changing application code.



## 34. SpiderMonkey embedding and SWGL integration review — pass 1 (2026-12-10)

### INSEE / SpiderMonkey — verified API and lifecycle constraints

Source files inspected at `931381b1133c7a436c9a9c63fb8d6fd100f65b51`:
- `js/src/moz.build` (blob `d03a55327d189fbe8d54db33ab92fbc6f7ac9cdf`)
- `js/public/Initialization.h` (blob `26578b6efd93302376c40430d01646e694880e5e`)
- `js/public/Context.h` (blob `2f2f0f202bea2ea0475ac0c8550fd89c4d95dda6`)
- `js/public/Promise.h` (blob `564dee8caebec4a42f2d510c1e08aa8c822a23e3`)
- `js/src/vm/JSContext.cpp` (blob `3da05465510b6e0ab8cfeaa11a7827dd958b1f7f`)

Verified observations:
1. `js/src/moz.build` declares `FINAL_LIBRARY = "js"`, distinct from Gecko's `xul` target. It exports the public JSAPI headers from `js/public`. This supports treating SpiderMonkey as a separable source subsystem, rather than copying isolated interpreter files.
2. `JS_Init` must be called before any JSAPI use. The inspected header states that the library cannot currently be initialized, shut down and initialized again in the same process.
3. `JS_NewContext` creates a context/runtime for a thread; the header states there must be exactly one JSContext per JS/Wasm thread. `JS_DestroyContext` must run on the thread that created it. The first context must be created single-threaded.
4. Promise/microtask integration is an embedder responsibility. The current public header requires either async task callbacks or SpiderMonkey's internal job queue; if using internal queues, the embedder must call `js::RunJobs` on the JavaScript thread at appropriate times. Async tasks have explicit cancellation/shutdown APIs.
5. SpiderMonkey is a JavaScript/WebAssembly engine, not a complete browser host. RAIN still owns DOM objects, WebIDL/browser bindings, HTML event loop integration, permissions, networking and web APIs not supplied by the JS engine itself.

Implications for INSEE:
- Initialize SpiderMonkey once in the isolated Renderer process, with a controlled startup path. Do not assume it can be restarted in-process after `JS_ShutDown`.
- Define an explicit JS thread and create/destroy each JSContext on its owning thread. Tie context shutdown to page/process lifecycle and outstanding async-task cancellation.
- Integrate Promise jobs with the RAIN HTML event loop. Do not drain microtasks at arbitrary coroutine or Binder callback boundaries.
- The exact job-queue API is evolving; pin the source revision and test against that revision. Do not code against old examples without checking the current header.
- JNI is a possible boundary between Kotlin Host/Renderer control and native INSEE, but no JNI ABI or implementation is approved yet.

### SINGTO / WebRender + SWGL — verified source facts

Additional source file inspected:
- `gfx/wr/swgl/Cargo.toml` (blob `0455372e1fb136478e7c49d34fa0b3e8a16fac0c`).

Verified observations:
- Mozilla's governance documentation identifies SWGL as a software rasterizer used as a fallback backend for WebRender.
- The SWGL crate manifest is MPL-2.0 and builds with a C/C++ build dependency plus generated GLSL-to-C++ and WebRender build support.
- WebRender's `sw_compositor` feature enables `swgl`; WebRender's `gecko` feature enables Glean-related dependencies and must not be selected for RAIN.
- WebRender's rendering pipeline consumes a display list and performs scene/frame preparation and raster/compositing. It does not replace HTML parsing, DOM, CSS cascade or CSS layout.
- A software fallback exists upstream, but no evidence yet proves it can produce a host-readable bounded RGBA pixel stream on Android arm64 without a GPU Surface or other architecture change.

Implications for SINGTO:
- Study WebRender and SWGL together, not WebRender alone.
- Keep the current RAIN PFD pixel-frame contract until an end-to-end Android proof demonstrates compatibility. Do not expose Android Surface/SurfaceControl or host GPU handles to the isolated Renderer without a separate owner decision.
- Audit all Cargo workspace crates, build scripts, generated shader code, native C/C++ dependencies and license metadata. Avoid the `gecko` feature and any telemetry-bearing dependency path.
- Treat WebRender as a candidate backend only. SINGTO still needs a compatible layout/display-list producer and RAIN-owned Android frame transport.

### Evidence and unknowns

**Verified facts**
- SpiderMonkey's build metadata creates a distinct `js` library target and exports public JSAPI headers.
- Its current public API imposes process initialization, thread-affine context lifecycle and explicit Promise job/microtask integration requirements.
- SWGL is Mozilla's software rasterizer fallback for WebRender.
- WebRender and SWGL are Rust/C++ build surfaces, not Kotlin-only modules.

**Unknowns**
- The exact SpiderMonkey shared/static library artifact and link configuration produced by the selected Android build profile.
- The smallest supported SpiderMonkey source/build subset and its transitive third-party license inventory.
- Whether SpiderMonkey's upstream Android aarch64 build can be reproduced with RAIN's available free CI runner and resource budget.
- Whether a single SpiderMonkey runtime per isolated Renderer can support the intended per-page isolation and memory budgets without cross-page state leakage.
- Whether WebRender+SWGL can be integrated as a Rust library and export deterministic bounded pixels compatible with the existing PFD contract.
- Whether the WebRender crate's software path can avoid all direct GPU/surface ownership in the Renderer process.
- Full Stylo/Servo and Gecko layout dependencies remain unreviewed.

### Next pass

1. Inspect SpiderMonkey Android build configuration, library outputs, public API examples, GC/memory controls, principals/realms and security-sensitive embedding hooks.
2. Build a source-level inventory for WebRender/SWGL, including renderer creation, display-list serialization, render target/readback, threading and shutdown.
3. Compare the WebRender/SWGL output path to RAIN architecture §§21.3, 21.5 and 23.3.
4. Continue Stylo/Servo source-family review before deciding whether SINGTO needs source-derived layout/style components or retains RAIN layout.
5. Produce an integration spike only after B2's exact source/toolchain/IPC contract is accepted. No application source or build configuration changed in this research pass.



## 35. WebRender render-thread and pixel-readback audit (2026-12-10)

Source files inspected at `931381b1133c7a436c9a9c63fb8d6fd100f65b51`:
- `gfx/wr/webrender/src/renderer/mod.rs` (blob `88cecb36ee9a8ae89d6dca485c8b429255c9a310`)
- `gfx/webrender_bindings/src/bindings.rs` (blob `01d61ece7e20711f23264345f6cc850bbb4104c4`)
- `gfx/wr/wrench/src/wrench.rs` (pinned source revision)
- `gfx/wr/swgl/src/lib.rs` (blob `e8fc030e0c91c74e82564352121e06501b4ab582`)

### Verified facts

1. WebRender has a dedicated `Renderer` that submits work prepared by the RenderBackend. Its source comments state there is a Renderer instance per WebRender instance/window and that instances share the render thread.
2. The renderer exposes `read_pixels_into` and `read_pixels_rgba8` methods that read from the default render target.
3. Mozilla's Rust/C++ binding layer exposes `wr_renderer_readback`; it must be called after `wr_renderer_render` and asserts that the caller is on the render thread.
4. The Gecko binding chooses `CompositorConfig::Native` with `SwCompositor` when its `software` option is enabled, passing a SWGL context. The Wrench test application also constructs `SwCompositor` when its software GL context is available and software compositor is requested.
5. The inspected Gecko binding layer depends on many Gecko-specific Rust/C++ types and callbacks. It is not a suitable RAIN binding to copy wholesale.

### RAIN implication

There is a plausible architecture path for SINGTO to retain RAIN's PFD contract:
- SINGTO owns a WebRender instance and its render thread inside the isolated Renderer process.
- An approved software GL/SWGL configuration renders the frame.
- On the render thread, after the render call, a RAIN-owned FFI adapter reads back RGBA pixels into a bounded buffer.
- The existing frame transport validates and streams those bytes over PFD to Browser Host.

This is a **candidate design only**, not a proven Android implementation. The source confirms readback APIs and a SWGL compositor construction path, but does not yet prove that the Android arm64 configuration can initialize this software path without a hardware surface, that readback returns the intended final composed pixels, or that its performance/memory are acceptable.

### Remaining proof required

- Trace the exact WebRender device initialization path when `software=true`, including GL context creation and SWGL ownership.
- Confirm that the readback target contains the final composed frame when using SWGL, not an intermediate or empty target.
- Verify orientation, stride, pixel format, alpha handling, viewport clipping and deterministic output.
- Build and run a minimal pinned WebRender+SWGL test on Android arm64; read pixels and compare against a golden image.
- Measure per-renderer thread count, CPU, memory, frame latency and process startup for multiple isolated tabs.
- Implement no Gecko-specific `gfx/webrender_bindings` layer; create a minimal RAIN-owned FFI boundary only after B2 acceptance.

No RAIN application source, Gradle configuration, native build configuration or IPC contract changed during this audit.


## 36. B0–B5 impact audit after the selective-source instruction — 2026-12-11

### Owner instruction and precedence

The owner explicitly changed the source strategy on 2026-12-10: RAIN may copy and adapt selected source code from the official Mozilla Firefox source repository. This supersedes the earlier independent-reimplementation-only rule. The permission is selective and conditional; it does not authorize decompiled APK source, Firefox product assets, GeckoView, complete Gecko/libxul, Fenix, unreviewed dependencies or automatic import of an entire source family.

Pinned official source baseline: mozilla-firefox/firefox commit 931381b1133c7a436c9a9c63fb8d6fd100f65b51. No Mozilla source file has been imported into the RAIN Browser branch at this audit.

### B1 source-family completion status

| Source family | Evidence currently recorded | Missing gate evidence | Status |
|---|---|---|---|
| SpiderMonkey / INSEE | js/src/moz.build, public Initialization/Context/Promise headers and JSContext implementation inspected; Android aarch64 upstream build path and lifecycle constraints recorded. | Minimal build closure, exact library output/linking, all transitive licenses, Android reproducibility, JSAPI examples/security hooks, memory/GC budgets, JNI boundary and telemetry-free configuration. | PARTIAL |
| WebRender + SWGL / SINGTO | WebRender Cargo manifests, SWGL manifest, renderer/readback APIs and Gecko binding readback call inspected. | Minimal Cargo workspace closure, generated shader/build tools, Android arm64 software output proof, final target readback/stride/orientation/alpha, no-Surface proof, full licenses, binary size/performance/memory. | PARTIAL |
| HTML parser | Generated parser/html/nsHtml5Tokenizer.cpp, parser build metadata and MIT/Mozilla notices inspected. | Generator source, generated tables, tree builder, stream parser, parser support files, exact Gecko DOM coupling, generator reproducibility and full license/dependency closure. | PARTIAL |
| CSS / Stylo | Source-family identified in layout/style/**; archive does not contain readable Stylo source. | Servo/Stylo source review, build graph, bindings, dependencies, license closure, Android compatibility and compatibility mapping to B4. | NOT STARTED |
| Gecko layout / text | Source areas and high coupling to xul identified; WebRender is confirmed not to provide layout. | Frame construction, reflow, formatting contexts, text shaping, fonts, bidi, line breaking, dependency/build closure and mapping to B5. | NOT STARTED |
| Networking / Necko | High-level ownership and security requirements documented from archive/docs. | Native source paths, security actors, protocol support, TLS/NSS dependencies, process boundaries, licenses and integration feasibility. | NOT STARTED |
| Other platform subsystems | 14-area archive/Firefox feature research baseline exists. | Source-by-source selection, ownership and dependency/license audit only for components actually proposed for reuse. | PARTIAL |

B1 remains DOING. The 14-area capability inventory and archive hash scan are useful research evidence, but they do not satisfy the newly expanded official-source reuse gate.

### B2 and current prototype impact

- Architecture revision 1.0 remains historical evidence for the RAIN-owned Host, isolated Renderer, security and IPC baseline. It is not the final native/source integration architecture.
- B3 E0, B4 CSS and B5 static renderer are RAIN-authored prototypes with their own passing scoped CI evidence. They are not Gecko HTML parser, Stylo, Gecko layout or WebRender/SWGL implementations.
- Preserve the code and test history. B2 must decide per subsystem whether the prototype is retained, adapted around an imported component, replaced after equivalence tests, or deferred.
- The existing PFD raw-pixel frame path remains the integration boundary. WebRender/SWGL must prove deterministic Android arm64 software readback into this contract before any adoption. Do not copy Gecko Surface bindings wholesale.
- INSEE remains RAIN's named JavaScript Engine component; SpiderMonkey is its first source candidate. RAIN still owns DOM/WebIDL bindings, HTML event loop, web APIs, origin/security hooks and Browser integration.
- SINGTO remains RAIN's named Rendering Engine component; WebRender/SWGL is only a candidate backend. RAIN still needs a layout/display-list producer and a compatible host-validated frame path.

### Required B1/B2 completion evidence

1. A source manifest listing every candidate file/path and pinned blob SHA.
2. Per-file SPDX/license determination, copyright headers, NOTICE obligations and source-distribution obligations.
3. Complete dependency closure, including Cargo/build scripts, code generators, generated sources and native toolchain requirements.
4. Security review covering unsafe code, process/thread ownership, untrusted input, telemetry and excluded features.
5. Reproducible Android arm64 build/readback evidence and measured APK/native size, memory, CPU, build time and CI resource use.
6. Compatibility disposition for current B3/B4/B5 prototypes with regression and differential tests.
7. Revised B2 architecture accepted by the owner before production B6 integration.

No source import, dependency/toolchain/JNI/FFI change, ABI expansion, IPC/PFD contract change, workflow/script edit, Core change, PR merge or release is authorized by this audit. B6 remains blocked.

## 37. Pinned Mozilla source-family audit — evidence pass 2 (2026-12-11)

Source pin audited: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. The review used the repository Git tree and exact source/manifests at that commit. This is a source-level architecture/build audit, not a successful native build or a legal opinion.

### 37.1 SpiderMonkey / INSEE

Representative files and blob identities:
- `js/src/moz.build`: `d03a55327d189fbe8d54db33ab92fbc6f7ac9cdf`
- `js/public/Initialization.h`: `26578b6efd93302376c40430d01646e694880e5e`
- `js/public/Context.h`: `2f2f0f202bea2ea0475ac0c8550fd89c4d95dda6`
- `js/public/Promise.h`: `564dee8caebec4a42f2d510c1e08aa8c822a23e3`

All inspected headers/build files carry MPL-2.0 notices. The public embedding surface is C++ and exposes process-wide initialization/shutdown, contexts, GC-related behavior and Promise/event-loop dispatch hooks. The build manifest includes internal GC/JIT/WASM directories, Intl linkage and zlib configuration; Glean-related build references exist. Therefore source-file copying alone is not a complete integration. A telemetry-free Android arm64 build must prove the exact Mozilla build closure and exported native library. Status: **candidate retained; build/dependency/license closure incomplete**.

### 37.2 WebRender and SWGL / SINGTO

Representative source facts:
- `gfx/wr/Cargo.toml` declares a workspace with WebRender, API and developer/test members.
- `gfx/wr/webrender/Cargo.toml` includes build-time shader support, glyph rasterizer, rayon, WebRender API and optional SWGL.
- `gfx/wr/swgl/Cargo.toml` declares MPL-2.0 and a build script using `cc`, `glsl-to-cxx` and `webrender_build`; the build script generates C/C++ shader inputs.
- `gfx/webrender_bindings/RenderThread.cpp` and `WebRenderAPI.cpp` depend on Gecko thread, compositor/layers, GL, SharedSurfaces, profiler/crash reporter and Android surface integrations.

The Rust renderer and software backend are not the same thing as a browser layout engine. The Gecko C++ bindings are not reusable as a standalone RAIN adapter. The pinned WebRender Renderer exposes `read_pixels_into` and `read_pixels_rgba8` against the default render target; the source documents OpenGL Y-flipped coordinates. However, Android SWGL initialization, final composed target readback, exact pixel semantics and compatibility with RAIN's PFD frame contract are not yet proven. Status: **backend candidate retained; minimum build closure/Android readback proof incomplete**.

### 37.3 HTML parser

The `parser/html/javasrc` snapshot contains:
- `AttributeName.java` — blob `4e80385b8c7ef0f8f71eb3bf41048710892d7d51`
- `ElementName.java` — blob `60f6164d22ff294a7604bb614735297a6ae42d2b`
- `Portability.java` — blob `0117e65cb69cc7a5288f1c0bbc194c56513e0876`
- `StackNode.java` — blob `cfd570724e1cb0219257c09fdbab052707795eff`
- `StateSnapshot.java` — blob `cba711f7149bd7155354b949968117a09444c267`
- `Tokenizer.java` — blob `2132d38a1a1581fd0f1b1c6f1b7520659e44321d`
- `TreeBuilder.java` — blob `b591a8c3eede02afbd33d951a48bc43202f75919`
- `UTF16Buffer.java` — blob `ec79185ec20efd99b6fd9f213ac4458c4074fc79`

The inspected Java sources have MIT license headers. `javasrc/README.txt` (blob `4555969cadfc66f100d3b1b0ae8e2e37a92521f7`) says these files are a snapshot placed by Mozilla's Java-to-C++ translator. `java/README.txt` explains that `make sync` fetches remote validator/htmlparser and javaparser sources, `make translate` runs the translator, and named-character tables are separately generated. The Gecko C++ build target is linked into `xul` and uses DOM-specific glue.

This is the most promising parser-reuse candidate identified so far, but it is not a standalone/import-ready source package: the 8-file snapshot is not a complete source closure. Required common/support Java classes, exact remote source revisions, translator sources and generated named-character data still need pinning and license review. Status: **candidate retained for direct Java adaptation study; not yet import-ready**.

### 37.4 Stylo / CSS

`servo/components/style/Cargo.toml` is MPL-2.0, Rust edition 2024, runs Python property generation and depends on Mozilla DOM Rust, static preferences and Servo crates. Gecko mode adds XPCOM/nsstring, mozbuild, bindgen and profiler dependencies. `servo/ports/geckolib/Cargo.toml` confirms dependencies on DOM, IPDL, XPCOM, profiler and Stylo. Status: **not a drop-in CSS parser; source closure too coupled for isolated import at this stage**.

### 37.5 Gecko layout and text

`layout/generic/moz.build` and `layout/base/moz.build` compile into Gecko's `xul` library and include DOM, XUL and style internals. WebRender does not replace the layout tree/reflow producer. `intl/lwbrk` line-breaking code is C++/Intl integrated and requires ICU/data/build review. Status: **not suitable for isolated file copy into current Kotlin B5 prototype**.

### 37.6 Networking

Necko is part of Gecko's native platform/network architecture and is coupled to NSS/NSPR/XPCOM. Since RAIN's current security architecture assigns privileged networking to the Host, Necko is not selected for reuse in this scope. Status: **defer; retain Host-brokered networking**.

### 37.7 Consolidated B1 disposition

| Component | Decision now | Evidence still required |
|---|---|---|
| SpiderMonkey / INSEE | Keep as preferred source candidate | Exact native build closure, telemetry-free config, JNI/runtime proof, licenses and arm64 tests |
| WebRender/SWGL / SINGTO backend | Keep as candidate only | Minimal Cargo/shader closure, standalone adapter and PFD readback proof |
| HTML parser Java snapshot | Advance to direct-Java feasibility study | All support classes, source/generator pins, licenses, Android compatibility, HTML5 differential tests |
| Stylo | Do not import as a standalone module | Reconsider only with full Servo/Gecko dependency and generator closure |
| Gecko layout | Do not copy isolated files | Would require a much larger Gecko platform integration; preserve RAIN prototype meanwhile |
| Gecko line breaking | Defer | ICU/data/source closure and Thai behavior tests |
| Necko | Do not reuse in current Host-brokered network architecture | Revisit only if Host network design changes under owner approval |

B1 remains DOING because no candidate yet has a complete source/license/generator/transitive-dependency closure and no native Android build/readback evidence has been produced. B2 remains DOING because the architecture decisions and acceptance gates in ARCHITECTURE.md §56 are not yet owner-accepted. B6 remains BLOCKED.



## 38. Cross-check against the source manifest — 2026-12-11

This reconciliation records implementation details verified after the second source-family pass. The full file/blob/license table is in `SOURCE_REUSE_MANIFEST.md`.

### SpiderMonkey lifecycle and telemetry

- `JS_Init` is process-global. The pinned API documentation states that SpiderMonkey cannot currently be initialized, shut down and initialized again in the same process.
- Exactly one `JSContext` represents each thread running JS/Wasm. The first context must be created single-threaded, and `JS_DestroyContext` must run on the creating thread.
- The standalone build path links `jsrust` and zlib. `JS_STANDALONE` also activates Glean metadata generation in `js/src/moz.build`; `jsglean.cpp` provides no-op standalone metric methods, but the full linked runtime still needs an explicit no-telemetry verification.
- Architecture consequence: one JS-owning thread and one context per Renderer process is the simplest initial RAIN mapping. Binder and render callbacks must marshal work to that thread; JS objects/contexts must never cross process or thread boundaries.

### WebRender/SWGL readback

- Pinned `Renderer::read_pixels_into` calls `device.read_pixels_into(ReadTarget::Default, ...)`; `read_pixels_rgba8` requests RGBA8. The API comment identifies the path as used by Gecko's WebRender bindings, so RAIN still needs a supported adapter.
- WebRender's own coordinate documentation states that the OpenGL framebuffer is Y-flipped. A PFD adapter must explicitly normalize row orientation and validate channel order, alpha semantics and stride.
- SWGL's build script generates C/C++ shader sources and headers from GLSL using `cc`, `glsl-to-cxx` and `webrender_build`. This generated-code chain belongs in the source/dependency/license manifest.
- The `gecko` Cargo feature enables Glean integration; it must remain disabled. The non-`gecko` WebRender telemetry implementation is no-op, but the final RAIN dependency graph still needs inspection.

### HTML parser reproducibility

- The Mozilla `javasrc` directory is a generated snapshot, not the canonical upstream source location. Its README says it is emitted by the Java-to-C++ translator.
- The Mozilla Makefile fetches `validator/htmlparser` from the mutable `master` branch and JavaParser 1.0.6. The upstream branch head observed during this pass is `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`, but it has not been proven to match the exact source snapshot used by the pinned Mozilla commit.
- The snapshot references support packages not included in that small directory. It is not import-ready as a standalone Java parser.

### Stylo, layout and platform coupling

- Stylo's style crate uses Rust edition 2024, a Python/Mako property generator, and path dependencies including Gecko DOM Rust, selectors, style_traits, static preferences and shared-memory crates. The `servo` feature is not a minimal standalone CSS parser.
- Gecko's layout, DOM/WebIDL, Necko HTTP and line-breaking build units remain integrated into XUL and Gecko-specific object/lifecycle infrastructure. They are not candidates for individual-file cherry-picking in the current RAIN architecture.

**Updated disposition:** SpiderMonkey remains the preferred INSEE candidate and WebRender/SWGL the preferred SINGTO backend candidate, both pending full closure and Android feasibility proof. HTML parser reuse remains deferred pending a reproducible source/generator pin. Stylo, Gecko layout, DOM/WebIDL, Necko and Gecko line breaking remain reference-only/deferred. B1/B2 remain DOING; B6 remains BLOCKED.


## 39. Stylo / Servo adapter and build-closure audit — 2026-12-11

Source pin: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. This pass inspected the exact source paths listed below. It is a source/build-architecture review only; no Stylo build was run and no source was imported.

### Files inspected and verified facts

| Source path | Evidence from pinned source | Implication |
|---|---|---|
| `servo/components/style/Cargo.toml` | Declares package `style`, description “The Stylo CSS engine”, MPL-2.0, Rust edition 2024 and `build = "build.rs"`. Its `servo` and `gecko` feature sets select distinct support layers. | The CSS engine is a Rust crate with generated build inputs, not a standalone parser library or Android artifact. |
| `servo/components/style/build.rs` | Requires exactly one of the `servo` or `gecko` feature flags. It invokes Python to run `properties/build.py` and calls the Gecko binding generator only in Gecko mode. | A RAIN build must choose and pin one feature profile and reproduce the property-generation step. |
| `servo/components/style/properties/build.py` | Has an MPL-2.0 header; imports Mako `TemplateLookup` / `Template` and local `data.py`; generates Rust property definitions and, for Servo mode, CSS property metadata in HTML/JSON. | Mako, Python, templates, property data and generated outputs belong in the build and license closure. |
| `servo/components/style/lib.rs` | Has an MPL-2.0 header. The crate exposes parsing, selectors, style matching, invalidation, traversal, properties, computed values, media queries, font-face and style resolution modules. | Stylo is a complete style calculation system, not only CSS syntax parsing. |
| `servo/components/style/dom.rs` | Has an MPL-2.0 header and defines generic `TDocument`, `TNode` and `TElement` interfaces over a concrete DOM. `TElement` also implements the selectors crate's `Element` contract and `ElementContext`. | A RAIN DOM adapter is conceptually possible, but must implement a broad, stable tree/style/selector contract; this is not a drop-in integration. |
| `servo/components/style/traversal.rs` | Defines generic DOM traversal and style invalidation over `TElement`; traversal can run sequentially or through a worker pool. | Integration must align DOM mutation, invalidation, restyle scheduling and document lifecycle. |
| `servo/components/style/driver.rs` and `parallel.rs` | Use Rayon traversal, thread-local style contexts and explicit work distribution. DOM node wrappers are deliberately not `Send`; a dedicated `SendNode` wrapper uses an explicit unsafe `Send` implementation for narrowly controlled parallel traversal. | Thread-safety assumptions and unsafe DOM handoff are critical integration risks. RAIN cannot simply pass its DOM nodes to the style worker pool without proving equivalent synchronization and lifetime rules. |
| `servo/ports/geckolib/Cargo.toml` | Declares the Gecko adapter crate `geckoservo` (MPL-2.0) and depends on Gecko DOM Rust, IPDL utilities, profiler, XPCOM `nsstring`, static preferences, and Stylo with the `gecko` feature. | The Gecko adapter is not a portable RAIN adapter and must not be copied wholesale. |
| `servo/components/style_traits/Cargo.toml`, `selectors/Cargo.toml`, `style_derive/Cargo.toml`, `to_shmem/Cargo.toml` | These are separate MPL-2.0 workspace crates with their own direct dependencies and feature gates. | The source closure extends beyond the `style` crate and includes selector, derive/proc-macro, shared-memory and trait crates. |
| `dom/base/rust/Cargo.toml` | Declares a separate MPL-2.0 `dom` crate; Stylo's manifest references it by a relative path even in the general dependency list. | The Servo feature does not by itself prove a self-contained CSS crate; the DOM support crate remains part of the source tree/dependency graph. |

### Feature and dependency findings

- The `servo` feature enables Servo-oriented atoms, URL/encoding support, Servo configuration, style traits and shared-memory features. The manifest also declares `static_prefs`, `malloc_size_of`, `malloc_size_of_derive`, `style_derive`, `style_traits`, `selectors`, `servo_arc`, `to_shmem`, `to_shmem_derive`, `rayon`, `rayon-core` and `icu_segmenter` dependencies.
- The `gecko` feature additionally enables `bindgen`, `mozbuild`, `nsstring`, regex, TOML and Gecko-specific support. The inspected `build_gecko.rs` reads `layout/style/ServoBindings.toml`, resolves generated headers under the Mozilla object `dist/include` directories, imports NSPR/ICU compiler flags and invokes bindgen. This is direct evidence of Gecko build-tree coupling.
- The inspected manifests identify MPL-2.0 for the Stylo/Servo crates and the inspected Rust/Python source files carry MPL-2.0 headers. This is not a complete third-party dependency license audit; every transitive crate, Python package, generated file and notice obligation remains to be enumerated.
- No evidence in this pass establishes a reproducible standalone Android arm64 build, APK/native size, memory cost, or RAIN DOM adapter correctness.

### RAIN disposition

**Keep Stylo/Servo deferred as a direct integration candidate; retain the B4 RAIN CSS prototype.** The generic DOM traits make a RAIN adapter a technically plausible research path, but the build generators, workspace crates, DOM contracts, shared-memory types, ICU segmentation, Rayon threading and unsafe node handoff must be audited and proven first. Do not import Stylo, add Cargo/Rust/NDK configuration, or alter B4 code under this research result.

B1 remains DOING. B2 remains DOING. B6 remains BLOCKED. The next B1 pass must continue with Gecko layout/text and Necko source-level ownership/build/security review, then close remaining source-family and license/dependency evidence across the selected candidate set.


## 40. Gecko layout and text pipeline audit — 2026-12-11

Source pin: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. This pass inspected the source/build files below to trace the layout-to-text responsibilities. It is not a complete per-file audit of the entire Gecko layout tree, and no RAIN code or native dependency was changed.

### Layout and frame construction

| Source path | Verified source evidence | RAIN implication |
|---|---|---|
| `layout/base/moz.build` | MPL-2.0 build file exports frame-construction, frame-manager, layout utility, presentation-context and bidi support headers; its final library is `xul`. | Layout base is part of Gecko's integrated platform library, not a standalone layout SDK. |
| `layout/generic/moz.build` | MPL-2.0 build file groups block/inline, columns, text/font, MathML and other frame families; it ends with `FINAL_LIBRARY = "xul"`. | The layout implementation is a large family of frame types built as part of Gecko's XUL target. |
| `layout/base/nsCSSFrameConstructor.cpp` | The frame constructor consumes content and computed style, selects frame-construction data, creates frames and builds child frame lists. | The layout tree is not a direct DOM-to-pixel pass; it has a frame-construction layer between styled DOM and reflow/painting. |
| `layout/generic/nsBlockFrame.cpp` | Implements block, inline-block and list-item frame behavior. `nsBlockFrame::Reflow` consumes `ReflowInput`; block reflow uses line boxes, float/clear handling, continuation and overflow logic. `BuildDisplayList` emits display items after layout. | The current RAIN B5 block/inline layout is only a prototype. Gecko block layout depends on frame state, reflow inputs, line layout, floats, continuations and display-list infrastructure. |
| `layout/generic/nsFlexContainerFrame.cpp` | Separate large implementation for `display:flex`, using ReflowInput and shared frame/layout helpers. | Flexbox is a distinct formatting-context implementation, not a small extension to the block-flow routine. |
| `layout/generic/nsGridContainerFrame.cpp` | Separate large implementation for `display:grid`, with track sizing, intrinsic sizing and baseline logic. | Grid layout likewise depends on Gecko frame/reflow abstractions and cannot be copied as one isolated file. |

The inspected implementation files are substantial (approximately 10,175 lines for `nsBlockFrame.cpp`, 6,814 for `nsFlexContainerFrame.cpp`, 11,147 for `nsGridContainerFrame.cpp` and 11,628 for `nsCSSFrameConstructor.cpp` at the pinned revision). These counts are navigation evidence, not a substitute for complete implementation and test review.

### Text shaping, fonts and Thai behavior

| Source path | Verified source evidence | RAIN implication |
|---|---|---|
| `gfx/thebes/gfxTextRun.cpp` | MPL-2.0 text-run implementation integrates font platform lists, user fonts, glyph extents, HarfBuzz shaper, Unicode properties and 2D drawing. | Font fallback, shaping, glyph metrics and text-run lifecycle are integrated with Gecko's font system. |
| `gfx/thebes/gfxHarfBuzzShaper.cpp` | MPL-2.0 adapter builds HarfBuzz buffers/features, calls `hb_shape`, then maps the shaped glyph run into Gecko's shaped-text representation. | HarfBuzz performs shaping, but Gecko still owns font selection, feature setup, glyph mapping and text-run integration. |
| `gfx/harfbuzz/src/hb-ot-shaper-thai.cc` | Contains a separate permissive HarfBuzz license notice (not the Mozilla MPL header) and implements Thai/Lao OpenType shaping, including legacy PUA mappings for shifted marks and descender handling. | Any source reuse must preserve the HarfBuzz-specific license notice. Thai shaping is font/OpenType-feature aware; it is not equivalent to splitting text into grapheme clusters. |
| `intl/lwbrk/LineBreaker.cpp` | MPL-2.0 wrapper calls ICU4X `LineSegmenter`, uses an automatic segmenter for the default strict/auto path and an LSTM segmenter with options for other settings; it caches likely Scriptio Continua results. | Thai line breaking is a separate segmentation stage from glyph shaping and line layout. |
| `intl/lwbrk/moz.build` | Builds LineBreaker, Segmenter, WordBreaker and LineBreakCache into `xul`, with ICU C API generated C++ headers in the include path. | The Gecko line-break wrapper is tied to ICU4X C bindings and Gecko lifecycle/cache types. |
| `intl/icu_segmenter_data/Cargo.toml` | Declares ICU4X baked data package version 2.1.1, Rust 1.83 minimum and MPL-2.0; its comment says data is generated by `/intl/update-icu4x.sh`. | The segmenter model/data package and its generation process must be part of any dependency/license/build review. |

### Cross-pipeline conclusion

The source evidence establishes distinct cooperating stages:

1. DOM + computed style feed Gecko frame construction.
2. Frame types implement formatting contexts and reflow/layout.
3. Text runs resolve fonts and call HarfBuzz for script shaping and glyph output.
4. Line breaking uses ICU4X segmentation and Gecko caching.
5. Frames build display lists for downstream painting/compositing.

Therefore, B5's current Android Paint/grapheme fallback is not equivalent to Gecko layout or full Thai typography. A complete RAIN text result requires compatible font fallback, shaping, glyph metrics, bidi/writing-mode behavior, line breaking, line layout and paint integration. Neither HarfBuzz's Thai shaper nor ICU4X alone supplies that complete pipeline.

**Disposition:** Do not cherry-pick Gecko frame/layout files into the current Kotlin renderer. Preserve B5 as the accepted prototype and regression baseline. Treat HarfBuzz and ICU4X as separate source/dependency candidates for later feasibility and license review; no adoption is approved by this audit. B1 remains DOING because the broader layout/test/dependency closure is not complete.

## 41. Necko process and security boundary audit — 2026-12-11

Source pin: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. This pass inspected Necko build manifests, HTTP channel IPC definitions, child/parent implementations, DNS build ownership and NSS initialization/configuration. It is a source-level architecture review, not a complete protocol, TLS or security audit.

### Process and IPC structure

| Source path | Verified source evidence | RAIN implication |
|---|---|---|
| `netwerk/base/moz.build` | Declares a large XPIDL interface set for channels, streams, DNS, auth, parent/child channels, SSL token cache and network services; compiles into `xul`. | Necko's networking API and implementation are deeply integrated with XPCOM and Gecko build generation. |
| `netwerk/protocol/http/moz.build` | Declares HTTP channel/auth/CORS interfaces and child/parent channel, background channel, cache and cookie support sources. | HTTP is not just a socket wrapper; it coordinates cache, cookie, redirects, request policy and process messaging. |
| `netwerk/ipc/PNecko.ipdl` | Defines a parent-managed IPC protocol which manages HTTP channels, cookie service, DNS requests, WebSockets and other network actors. | Gecko has an explicit network IPC service boundary, not a generic unrestricted socket exposed to every content process. |
| `netwerk/protocol/http/PHttpChannel.ipdl` | Defines child/parent HTTP-channel messages for suspend/resume/cancel, redirects, CORS preflight cache updates, channel cleanup and byte-count flow control. It documents ordering coordination between cookie-service IPC and response-start notifications. | A RAIN resource protocol must define cancellation, redirects, CORS/security metadata, backpressure, lifecycle and ordering explicitly. |
| `netwerk/protocol/http/HttpChannelChild.cpp` | Runs a content-side security check before opening. When response data arrives, it asserts that Cookie request headers and Set-Cookie response headers are not visible to the child process. | Cookie handling and network privilege boundaries must be deliberate; raw headers must not be exposed to untrusted renderer code. |
| `netwerk/protocol/http/HttpChannelParent.cpp` | Parent channel includes ContentParent, principal/load-info, cookie service, cache and Necko parent services; it receives the structured request/load context and coordinates the actual channel lifecycle. | The parent side is security- and profile-aware; a RAIN Host broker is conceptually closer to this privileged role than the isolated Renderer. |
| `netwerk/ipc/NeckoParent.cpp` and `NeckoChild.cpp` | Implement the two sides of the Necko actor tree; the child side exposes channel/DNS/cookie actor interfaces while the parent side owns the corresponding actors and services. | Copying Necko files without XPCOM/IPDL/content-process infrastructure would be incomplete. |
| `netwerk/dns/moz.build` | DNS interfaces, child/parent DNS requests and DNS service sources are compiled into `xul`. | DNS is part of the broader Necko service graph, not a self-contained HTTP helper. |
| `security/manager/ssl/moz.build` and `nsNSSComponent.cpp` | NSS component builds certificate, trust, PKCS#11, TLS socket and verification services; initialization configures TLS versions, session identifiers, safe negotiation, renegotiation, extended master secret and other security options. | TLS/certificate behavior and profile/security configuration must be treated as a first-class security subsystem, not delegated to an unreviewed socket library. |

### Verified security and lifecycle observations

- The child-side HTTP channel calls `nsContentSecurityManager::doContentSecurityCheck` before proceeding with asynchronous open.
- The child-side response path explicitly asserts that Cookie and Set-Cookie headers are not visible in the content process.
- The PHttpChannel protocol includes cancellation, suspension/resumption, redirect verification, CORS preflight-cache coordination and byte-count feedback for backpressure.
- NSS initialization is tied to Gecko profile/directory services and applies explicit TLS/security options. This pass did not validate every certificate-verification path, root-store update, OCSP/CRLite behavior or Android platform keystore interaction.
- Necko and its DNS/HTTP/SSL pieces are compiled into Gecko's `xul` target and depend on XPCOM, IPDL, principals, cache, cookie and security services. No standalone subset has been proven suitable for direct RAIN reuse.

### RAIN disposition

**Do not copy Necko as isolated files for the current RAIN architecture.** Preserve the planned Host-brokered networking boundary and keep untrusted page content in the isolated Renderer. A future RAIN-owned resource protocol must explicitly specify URL/origin context, redirect policy, CORS/CSP enforcement location, certificate errors, cookie isolation, request/response header filtering, cancellation, bounded streaming/backpressure and process-death cleanup. This is an architecture study only; it does not authorize network code, IPC changes, dependencies or Core contract changes.

B1 remains DOING: full Necko security/test coverage, NSS dependency closure and Android-specific certificate behavior remain unreviewed. B2 remains DOING. B6 remains BLOCKED.


## 42. SpiderMonkey Android build, JIT/Wasm, runtime and test audit — 2026-12-11

Source pin: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. This pass inspected the build guide, Android aarch64 configuration, SpiderMonkey configure/build files, Rust manifests, public JSAPI headers, GC controls and official test guide. No source was imported and no Android build/test was executed in this research pass.

### Android aarch64 support is source-documented

- `js/src/doc/build.md` has a dedicated “SpiderMonkey on Android aarch64” section. It instructs using Mozilla bootstrap with the GeckoView/Firefox for Android toolchain, setting `--target=aarch64-linux-android`, building with `mach build`, installing the shell to `/data/local/tmp`, and running `mach jit-test --remote` on a connected Android device.
- `mobile/android/config/mozconfigs/android-aarch64/nightly` independently uses `--target=aarch64-linux-android`.
- `python/mozboot/mozboot/android.py` pins the Android NDK bootstrap version to `r30` at this source revision.
- `js/moz.configure` enables JIT by default for `aarch64` unless portable baseline interpretation is requested; it maps `aarch64` to `JS_CODEGEN_ARM64`. The JIT source is separately grouped in `js/src/jit/moz.build`, and WebAssembly sources are separately grouped in `js/src/wasm/moz.build`.
- This proves Mozilla documents and configures an Android ARM64 SpiderMonkey build path. It does **not** prove a standalone `libmozjs` integration into RAIN, a small APK-ready shared library, or compatibility with RAIN's existing Android Gradle/NDK setup. Mozilla's documented route bootstraps the full Firefox Android build toolchain.

### Build and native dependency closure

- `js/src/moz.build` builds the engine as `FINAL_LIBRARY = "js"` and pulls frontend, GC, JIT, threading, VM, Wasm, Intl glue, normalizer glue and other source directories into the library. Generated `PrefsGenerated.h` comes from `modules/libpref/init/StaticPrefList.yaml`.
- `js/src/js-standalone.mozbuild` explicitly links `jsrust` and `zlib`; the standalone path is therefore not a one-file C++ or simple `libmozjs` copy.
- `js/src/rust/Cargo.toml` builds `jsrust` as a static library. It depends on local `jsrust_shared`, local `mozglue-static`, `wast` and optional Mozilla workspace-hack metadata.
- `js/src/rust/shared/Cargo.toml` adds `encoding_c`, `encoding_c_mem`, `mozglue-static`, `normalizer_glue` and optional ICU4X, bidi, collation, locale and fuzzing glue. `normalizer_glue` adds ICU normalizer compiled data, `write16`, `smallvec` and `encoding_rs`.
- `mozglue/static/rust/Cargo.toml` adds `arrayvec` and build dependencies `mozbuild`, `cc` and `rustc_version`. Rust build integration is configured in `build/moz.configure/rust.configure`.
- Mozilla's repository-root `Cargo.lock` is a broad Firefox workspace lock (904 package records at this pin), not a SpiderMonkey-only lock. A correct RAIN dependency closure must be generated from the exact configured SpiderMonkey target/features, not inferred by treating every package in that lock as required.
- `js/src/rust/lib.rs` has an Apache-2.0 license header, while the `jsrust`, `jsrust_shared`, `mozglue-static` and `normalizer_glue` manifests declare MPL-2.0. This demonstrates why per-file and per-dependency license collection is required; the JS engine's top-level MPL header is not a complete license inventory.
- `JS_STANDALONE` causes the build file to include Glean metric-generation metadata and generate `JsSrcMetrics.h`; `jsglean.cpp` contains no-op standalone metric methods, and the source comment says XUL Glean symbols take precedence in the full browser. This is useful evidence but is not, by itself, a proof that an arbitrary RAIN build has no telemetry/reporting symbols. RAIN must explicitly select and verify a telemetry-free configuration.

### Embedding/runtime constraints reaffirmed

- `JS_Init` / `JS_ShutDown` are process-level lifecycle operations; the pinned public initialization header documents restrictions on repeated initialization.
- `JSContext` represents a JS/Wasm thread; `JS_NewContext` and `JS_DestroyContext` must be paired on the creating thread.
- `JS::JobQueue` / `SetJobQueue`, dispatch-to-event-loop callbacks, and `CancelAsyncTasks` / `ShutdownAsyncTasks` expose the responsibilities needed to integrate Promise jobs and async work with RAIN's event loop and process shutdown.
- `JS::Realm` and `JSPrincipals` APIs provide the hooks needed for per-origin execution context and trusted-principal policy. These APIs do not implement RAIN's origin model automatically; the embedder must map navigation, document and origin lifecycles correctly.
- `GCAPI.h` exposes memory-related controls including `JSGC_MAX_BYTES`, `JSGC_MAX_NURSERY_BYTES`, allocation thresholds and incremental/compacting-GC settings. RAIN still needs device measurements and an accepted memory budget before setting values.
- JS values, JSContext, GC roots and Realm objects must never cross Binder. Native callbacks and Promise jobs must be marshalled to the owning JS thread.

### Test strategy evidence

- Mozilla's `js/src/doc/test.md` identifies Test262 via `mach jstests` and SpiderMonkey internal/JIT tests via `mach jit-test`.
- The Android build guide documents remote execution of `mach jit-test --remote` against an Android aarch64 device.
- `js/src/moz.build` includes JSAPI tests, shell tests, frontend/GC/JIT/Wasm tests and optional fuzz tests in the build graph.
- No test suite was run in this pass. RAIN acceptance must include the selected Test262 profile, JSAPI lifecycle/rooting/GC tests, JIT/Wasm feature tests, OOM/GC stress and Android ARM64 execution; source documentation is not test evidence.

### SpiderMonkey disposition

**Keep SpiderMonkey as the preferred INSEE source candidate.** Android ARM64 support is documented upstream, and the public JSAPI supports the required runtime lifecycle/event-loop/security hooks. B1 is not yet closed: the configured feature-specific native/Cargo dependency closure, complete third-party and per-file license notices, generated build inputs, telemetry-free final link proof and reproducible RAIN-compatible Android artifact remain outstanding. B2 remains open for exact toolchain selection, JNI/FFI adapter, thread/event-loop lifecycle, GC/resource budgets and owner acceptance.

## 43. WebRender/SWGL workspace, Android shader path and readback audit — 2026-12-11

Source pin: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. This pass inspected the canonical Firefox `gfx/wr` workspace, its own Cargo lock, manifests, build scripts, SWGL documentation/source and WebRender renderer readback API.

### Workspace and build closure

- The canonical WebRender home is `gfx/wr` in the Firefox repository; `gfx/wr/README.md` explicitly says the Servo GitHub repository is a downstream mirror.
- `gfx/wr/Cargo.toml` is a workspace with `examples`, `webrender`, `webrender_api`, `wrench` and `wrshell`, and has a workspace patch for a pinned `gl_generator` git revision `71c792dbfe0ec5caeb242fc90937e19098386342`.
- The dedicated `gfx/wr/Cargo.lock` contains 711 package records at the pinned revision. It is distinct from Firefox's root workspace lock. Its package graph includes optional/dev and multiple-platform dependencies; it must not be misrepresented as the exact Android runtime closure.
- `webrender` is version `0.62.0`, MPL-2.0, and has a build script. Its default feature is `static_freetype`; `sw_compositor` activates the optional `swgl` crate; `gecko` activates Glean-related features and is excluded from the proposed RAIN feature set.
- `swgl` is version `0.1.0`, MPL-2.0. Its build dependencies are `cc`, `glsl-to-cxx` and `webrender_build`; its runtime dependency is `gleam`.
- `swgl/build.rs` expands shader includes, generates C shader source and headers, and uses `cc::Build` to preprocess/compile generated shader code. `webrender/build.rs` processes shader resources and uses `glslopt` to optimize shaders; Android target selection explicitly chooses GLES shader versions.
- `wr_glyph_rasterizer/Cargo.toml` has an Android-target dependency on FreeType and a default `static_freetype` feature. The exact Android FreeType packaging/linkage and whether a different feature set is viable must be verified with the real target build; do not assume it is provided by Android system libraries.
- The lock graph is not a substitute for `cargo metadata --filter-platform aarch64-linux-android` with the exact features, nor for a license scanner over the resolved graph and vendored/native shader sources. Neither operation was executed here.

### Android and pixel-output evidence

- `gfx/wr/webrender/build.rs` has an explicit Android branch selecting GLES shader variants.
- Mozilla Android compositor sources already inspected in the prior pass show Android EGL/OpenGL SWGL integration, EGL surface management and Android hardware-buffer/SurfaceTexture/ImageReader integration paths. This confirms upstream Android integration exists.
- `gfx/wr/swgl/README.md` describes SWGL as a single-threaded software OpenGL implementation designed for WebRender; its rasterization operates on spans and writes to a framebuffer.
- `gfx/wr/webrender/src/renderer/mod.rs` documents the Render thread as the only thread allowed to issue GPU commands, with RenderBackend/SceneBuilder/worker work separated. It exposes `read_pixels_into` and `read_pixels_rgba8` against `ReadTarget::Default`, with framebuffer coordinates Y-flipped for OpenGL.
- `gfx/wr/swgl/src/swgl_fns.rs` includes read-pixels implementations. This confirms the software GL API has readback-related functionality but does not establish that the final Android WebRender target is readable in RAIN's process configuration.
- No RAIN proof exists yet for initialization on Android arm64, successful render of a real display list, final target selection, pixel channel/alpha semantics, stride/row orientation, synchronization, bounded readback allocation or delivery through the current PFD frame protocol.

### WebRender/SWGL disposition

**Keep WebRender + SWGL as the preferred SINGTO backend candidate, not an approved dependency.** The source/build route is plausible for Android and has source-level readback APIs. B1 still needs the exact Android feature-filtered dependency/license closure and native build prerequisites. B2 still needs a RAIN display-list adapter and an instrumented Android arm64 readback-to-PFD proof with pixel tests, synchronization and memory bounds. Do not change the existing PFD/AIDL contract during this research pass.

## 44. HTML parser full Java source, generator and license closure audit — 2026-12-11

Source pin: Mozilla Firefox commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`; upstream `validator/htmlparser` commit `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`; JavaParser tag `javaparser-1.0.6` resolves to commit `2d4decafdf373c4d1cabd9c6f8a97707c72069ff`.

### Source closure and generator

- Firefox `parser/html/java/Makefile` fetches `validator/htmlparser` from the mutable `master` branch, then checks out the JavaParser tag `javaparser-1.0.6`. This recipe is not reproducible as written for the HTML parser because `master` is mutable; the upstream revision observed and pinned for this audit is `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`.
- At that upstream commit the repository tree has 244 entries, 193 blob files and 151 Java source files. The Java source families include 20 annotation files, 11 common files, 21 implementation files, 17 translator files and 3 generator files. The current Mozilla `parser/html/javasrc` snapshot contains only 8 files, not the full Java source closure.
- The 8 Mozilla snapshot Java files were byte-for-byte matched by Git blob SHA to the upstream revision: `Tokenizer.java`, `TreeBuilder.java`, `AttributeName.java`, `ElementName.java`, `Portability.java`, `StackNode.java`, `StateSnapshot.java` and `UTF16Buffer.java`.
- The translator consists of 17 Java source files under `translator-src/nu/validator/htmlparser/cpptranslate`, with additional generator code. `parser/html/java/Makefile` compiles those translator sources against JavaParser, then translates Java parser sources to Gecko-specific C++ and generates named-character tables.
- The generated Gecko C++ parser is not the same as a portable RAIN Java parser. `parser/html/moz.build` links the parser into `xul` and supplies Gecko DOM/atom/tree-operation integration; the current Java tree builder is generic/abstract and requires a concrete RAIN DOM/tree adapter.
- The upstream HTML parser repository has an `html5lib-tests` Git submodule at commit `e4463205ac3c4500e1379103daadfdcfe5e33af5`. This gives a pinned standards-oriented differential test source for the parser; its separate test-data license/notice must also be audited before copying the test corpus.

### License findings

- The main HTML parser source is MIT-style licensed by `validator/htmlparser/LICENSE.txt`; individual files retain their own copyright/license headers.
- The named-character data is derived from the WHATWG HTML specification and has a separate specification license notice. The checked-in `NamedCharacters.java` carries that notice.
- The rewindable input stream is separately licensed under a 3-clause BSD-style license; do not silently treat it as MIT.
- The translator files use an MPL 1.1 / GPL 2.0 / LGPL 2.1 tri-license notice (verified in `cpptranslate/Main.java`). The JavaParser 1.0.6 project declares LGPL-3.0-or-later in its README and includes the LGPL v3 license text. It is a build-time parser-generator dependency, not required by the HTML parser runtime if RAIN compiles/adapts the Java parser source directly.
- The generated Gecko C++ files carry MIT notices and “generated file” markers. Any source reuse must preserve the correct upstream source notices and generator chain; generated C++ must not be edited directly.
- A complete file-by-file license scan of all 151 Java files and the full html5lib test submodule has not been completed. The above is a verified license map for the principal source/generator families, not legal clearance.

### RAIN disposition

**Advance the upstream Java parser to a direct-Java feasibility candidate, but do not import it yet.** The complete upstream source tree is now pinned and its core files match Mozilla's snapshot. Direct Java reuse could avoid Gecko C++ translator/XUL coupling, but requires compiling the full required support classes on Android, replacing the DOM/tree-builder adapter, handling streaming/encoding/script-pause lifecycle, and running the pinned html5lib tokenizer/tree-construction tests. B1 remains DOING until source-level dependency and license closure plus compile/test feasibility are proven. B2 must decide how parser streaming, DOM ownership and script pause/resume integrate with INSEE and the Browser document lifecycle.


## 45. Candidate build-graph and parser source-family closure — 2026-12-11

Source pin remains `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`; HTML parser upstream remains `validator/htmlparser` commit `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`.

### SpiderMonkey — build graph and feature boundary

Additional inspected files: `js/src/moz.build`, `js/src/js-standalone.mozbuild`, `js/moz.configure`, `js/src/js-config.mozbuild`, `js/src/jit/moz.build`, `js/src/wasm/moz.build`, `js/src/frontend/moz.build`, `js/src/gc/moz.build`, `js/src/vm/moz.build`, `js/src/irregexp/moz.build`, `js/src/builtin/normalizer_glue/Cargo.toml`, `js/src/irregexp/properties_glue/Cargo.toml`, and `js/src/shell/moz.build`.

- The core JS target is a generated Mozilla build target, not a standalone hand-written CMake/Gradle library. Its build includes frontend, GC, VM, JIT, Wasm, regexp, Intl and generated headers/sources.
- Generated inputs include (at least) reserved-word/frontend tables, GC statistics phase tables, JIT architecture and CacheIR outputs, Wasm builtin module output, static preference headers, Intl/normalizer data and Glean metric metadata. Their generators and source data must be pinned and included in a reproducible build recipe.
- `JS_STANDALONE` is a build-project mode, not proof that all Gecko dependencies disappear. The standalone shell links `static:js`, `jsrust`, zlib and optional editline; RAIN needs a JSAPI embedding target and should not treat the shell executable as its deliverable.
- The aarch64 configure path selects ARM64 JIT code generation. JIT, Wasm, CTypes/libffi, Intl and experimental Wasm options are separately configurable; the RAIN profile must explicitly state which standards features remain enabled rather than disabling capabilities merely to simplify integration.
- The normalizer glue depends on ICU4X compiled normalization data, `write16`, `smallvec` and `encoding_rs`; optional property glue adds ICU4X properties/collections/case mapping. This is part of the real feature closure when the corresponding Intl features are enabled.
- `js/src/shell/moz.build` is a shell/test program with editline and test/fuzz hooks. It is not the production embedding target. The actual JS library must be built and linked with a small RAIN-owned embedding harness to prove exported API, native link closure and telemetry exclusions.

**Unresolved:** no `mach configure`, `mach build`, target-filtered Cargo metadata, linker map, symbol scan or Android runtime test has been executed here. Therefore native transitive dependency closure and an APK-ready artifact are still NOT VERIFIED.

### WebRender/SWGL — target build details

Additional inspected files: `gfx/wr/webrender/Cargo.toml`, `gfx/wr/swgl/Cargo.toml`, `gfx/wr/wr_glyph_rasterizer/Cargo.toml`, `gfx/wr/webrender/build.rs`, `gfx/wr/swgl/build.rs`, `gfx/wr/README.md` and `gfx/wr/swgl/README.md`.

- The canonical workspace contains examples, WebRender, API, Wrench and shell members. Its lockfile has 711 package records, but this includes non-runtime/dev/platform packages and is not the active Android dependency count.
- WebRender's default `static_freetype` feature activates the FreeType sys binding. The Android target dependency table explicitly includes FreeType. A RAIN build must decide and prove the exact FreeType build/link/package route; assuming Android provides the needed FreeType ABI is unsupported.
- The `sw_compositor` feature activates SWGL. SWGL's build script expands shader features and uses `cc`, `glsl-to-cxx` and `webrender_build` to generate/compile C/C++ shader code. WebRender's own build script invokes `glslopt` and selects GLES shader variants on Android.
- SWGL documents itself as a single-threaded software rasterizer. WebRender's renderer module restricts GL commands to its render thread and delegates scene/backend work to other threads. RAIN must preserve this ownership; PFD readback must happen at a defined point on the render thread or through a synchronized owned buffer.
- WebRender's default-target RGBA8 readback and Y-flipped framebuffer coordinates are source-confirmed. Actual RAIN frame output semantics (row order, stride, alpha premultiplication, channel order, fence/synchronization and memory copy bounds) remain unproven.

**Unresolved:** no Android arm64 Cargo build, SWGL initialization, real display-list render, pixel golden test or PFD transfer has been run. Do not describe SINGTO as integrated or the dependency closure as closed.

### HTML parser — complete repository inventory and source selection

The immutable upstream Git tree at `67d4c9b2e1e149a24d7fdd561a9072cb418c6377` was enumerated: 244 tree entries, 193 blobs, 151 Java source files, and the HTML5lib test submodule at `e4463205ac3c4500e1379103daadfdcfe5e33af5`.

- The 151 Java files are not all parser runtime files. The tree includes parser runtime packages, optional SAX/DOM/XOM adapters, GWT viewer code, a separate `nu.validator.saxtree` implementation, tests and the C++ translator/generator. These must be split into runtime-required, adapter-required, build-only and test-only sets before importing anything.
- The runtime parser family includes annotation/common/impl, encoding/input, stream/parser entry points and selected tree-builder adapters. The existing generic `TreeBuilder` requires a RAIN-owned DOM/tree adapter; the upstream W3C DOM adapter is only one implementation and must not be assumed to fit RAIN's DOM.
- The `super/translatable` package supplies Java/SAX compatibility types for the Java-to-C++ translator; whether those files are needed by a direct Android Java build must be decided from the selected source subset, not copied wholesale.
- The upstream `.gitmodules` file confirms the html5lib test corpus is a Git submodule, not part of the parser source archive. Its immutable commit is recorded above. Test-corpus reuse requires a separate license/data notice review.
- The main `LICENSE.txt` explicitly excludes the rewindable input stream, named-character data and Live DOM viewer from the main parser license. Individual Java files carry their own notices. The translator's tri-license and JavaParser's LGPL license are build-tool concerns if direct Java reuse avoids the C++ translator; they do not disappear if the translator itself is reused.

**Disposition:** Direct Java parser reuse remains the leading HTML parser candidate, but import is blocked on a precise runtime source subset, per-file notice scan, RAIN DOM adapter, encoding/stream/script-pause integration and Android differential tests. The mutable upstream fetch in Mozilla's Makefile must not be copied; use immutable pins.

### Updated B1/B2 gate conclusion

This pass strengthens source/build understanding but does not create missing build/test evidence. B1 remains DOING, not DONE. The exact outstanding hard gates are:

1. SpiderMonkey: configured Android aarch64 target build, feature-filtered C/C++/Rust link closure, all third-party notices, telemetry-free symbol/configuration proof, JSAPI harness and Test262/JIT execution.
2. WebRender/SWGL: Android aarch64 feature-filtered Cargo closure, native shader/FreeType build closure, complete license scan, render-thread output and PFD pixel proof.
3. HTML parser: runtime subset and per-file license inventory, RAIN tree adapter, streaming/encoding/script-pause behavior, Android compile and pinned html5lib differential tests.
4. Stylo/Servo, Gecko layout/text and Necko: retain their current deferred/reference-only dispositions unless a complete candidate closure is proposed; no partial cherry-pick is justified by this source review.
5. Cross-cutting: a reproducible source manifest and B3/B4/B5 disposition matrix tied to actual RAIN code/test paths.

B2 has a coherent proposal in `ARCHITECTURE.md` §56, but it is still a proposal: exact toolchain, integration harness, resource budgets and readback evidence are open. B6 remains BLOCKED.


## 46. HTML parser candidate core-source per-file license-header scan — 2026-12-11

At upstream `validator/htmlparser` commit `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`, individual file headers were fetched and inspected for the 56 Java files in the candidate parser core/support directories:

- 19 annotation files: MIT-style headers.
- 10 common files: MIT-style headers.
- 19 implementation files: 17 MIT-style and 2 named-character data files with separate WHATWG specification-derived notices.
- 6 input/encoding files: MIT-style headers.
- 2 rewindable stream files: 3-clause BSD-style headers.

Total: 56 file headers checked; 52 MIT-style, 2 WHATWG/spec-derived notice and 2 BSD-style. This confirms that the direct Java candidate is not uniformly MIT-only. Each notice must be retained if its file is selected.

The scan does not include translator/generator files, optional DOM/SAX/XOM/GWT adapters, tests, the `super/translatable` source set, generated C++ or the html5lib corpus. It also does not yet prove which annotations/support classes are needed by a RAIN-specific direct-Java subset. That exact subset must be established by compiler/import closure and then re-audited before any source import.

**Status:** parser core header inventory advanced; complete parser license/build/test gate remains open.


## 47. Firefox platform subsystem integration survey — 2026-12-11

Source pin: `mozilla-firefox/firefox` commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`. This pass inspected top-level build manifests for media, image, accessibility, graphics, canvas/WebGL, WebGPU, workers, service workers, storage, IndexedDB, Cache API and DOM security. It is a build-ownership survey, not a complete per-file implementation audit.

| Source family | Build evidence | Integration conclusion | RAIN disposition |
|---|---|---|---|
| Media / audio-video / WebRTC | `dom/media/moz.build` includes media subdirectories, HLS, WebRTC and platform sources; `FINAL_LIBRARY = "xul"`. | Media playback/capture is tied to Gecko DOM, platform codecs, WebRTC, permissions and IPC. | Keep Player/Downloader as separate RAIN modules through Browser events/contracts; do not import Gecko media subsystem as a bundle. |
| Image decode/encode | `image/moz.build` builds decoders, encoders and remote image paths into `xul`, with optional JPEG XL Rust target. | Decoder selection, remote decode and platform image surfaces are Gecko-integrated. | Study formats/security; choose individual maintained decoders only after independent license/build/security review. |
| Accessibility | `accessible/moz.build` selects platform-specific implementations (including Android) and builds shared accessibility directories. | Accessibility tree semantics and platform bridges depend on DOM/layout and OS accessibility APIs. | Keep as required future Web Platform capability; no isolated source import selected in this pass. |
| Font/text and 2D graphics | `gfx/thebes/moz.build` and `gfx/2d/moz.build` build into `xul`; platform selection includes FreeType, Skia and architecture-specific SIMD/NEON paths. | Font fallback, shaping, glyph rasterization and 2D surfaces are part of a broad graphics/font stack. | Keep HarfBuzz/ICU4X as separate feasibility candidates; do not cherry-pick Gecko text-run/graphics files. |
| Canvas/WebGL | `dom/canvas/moz.build` includes an ANGLE shader translator and IPDL sources and links into `xul`. | WebGL implementation is coupled to GPU process, graphics abstractions, DOM canvas and shader translation. | Do not import Gecko Canvas/WebGL as isolated files; define RAIN Canvas only in a separately scoped standards phase. |
| WebGPU | `dom/webgpu/moz.build` compiles WebGPU implementation and IPC sources into `xul`. | WebGPU has a separate API/security/GPU-process boundary and native backend requirements. | Future capability; no current B1/B2 source reuse candidate. |
| Workers / service workers | `dom/workers/moz.build` and `dom/serviceworkers/moz.build` include worker loader, shared/remote worker directories and IPDL actors; both link into `xul`. | Worker lifecycle is tied to JS runtime, event loops, origin, fetch, storage and process actors. | RAIN must design worker scheduling and process ownership around INSEE/DOM; do not cherry-pick Gecko worker files. |
| Storage / IndexedDB / Cache API | `dom/storage/moz.build`, `dom/indexedDB/moz.build` and `dom/cache/moz.build` define XPIDL/IPDL services and link into `xul`. | Persistence is coupled to principals, quota, origin partitioning, background actors and profile lifecycle. | Preserve RAIN Host storage broker boundary; define storage API separately before implementation. |
| DOM security | `dom/security/moz.build` contains CSP, Permissions Policy, Sanitizer and Trusted Types subdirectories, with implementation linked into `xul`. | Security policy is integrated with document, parser, fetch and JS execution lifecycle. | RAIN must implement standards-based policy enforcement at explicit Host/Renderer boundaries; no individual Gecko security file is portable by itself. |

### Cross-system implications

- Firefox's major platform subsystems are organized and linked through the Gecko `xul` build, with generated XPIDL/IPDL/WebIDL bindings and platform service dependencies. The existence of a source directory or MPL header does not establish a reusable standalone library.
- Media, workers, storage, DOM security, accessibility and canvas/WebGPU depend on the same document/origin/process lifecycle. They cannot safely be bolted on as unrelated helpers after B6.
- This supports the RAIN architecture's separation of Host-owned privileged services from untrusted Renderer execution, but the actual Web APIs and security policy remain RAIN implementation responsibilities.
- This survey did not inspect every source file, license, test or platform backend in these large subsystems. These areas are reference-only/deferred and are not represented as fully audited or approved for source reuse.

**B1 scope result:** The source-family survey now covers the selected Engine candidates and adjacent Firefox platform families that materially affect browser capability. B1 remains DOING because source survey coverage does not replace complete candidate-specific dependency/license closure, build reproduction and runtime proof.


## 48. Final B1 evidence reconciliation and source-license audit — 2026-12-12

### 48.1 Exact candidate build/test evidence

- INSEE: Native Engine Feasibility Run 48873988533 on RAIN commit `102cc320f93f59b42b6c0884cb6f33dc767015a7` completed successfully. Its artifact 16569532821 contains the Android ARM64 SpiderMonkey output, RAIN JSAPI embedder compile/link output, ELF/dynamic-section reports, toolchain manifest and source/dependency summary. This is a native build/compile result, not Android runtime acceptance.
- SINGTO: WebRender/SWGL Run 48867354212 on RAIN commit `e450b6364db9d2a316c6681d6acb110aec941331` completed successfully. Artifact 16567210247 contains WebRender/SWGL AArch64 outputs and the target-specific 96-package dependency/license inventory. No Gecko/Glean package/feature was enabled and no active package had undeclared Cargo license metadata. This is not render/readback/PFD runtime acceptance.
- HTML parser: RAIN DOM Validation Run 48874151382 on RAIN commit `4789023268d0f9ad891d6afdf8957772df745341` completed successfully. Artifact 16569467984 records the 52-file source subset, 48 MIT / 2 WHATWG / 2 BSD-3-Clause notices, 136 import edges (74 parser-internal, 62 JDK/SAX, zero unreviewed external imports), and 8,896 html5lib cases passed with zero failures and zero skips across 73 corpus files. This remains a test-only parser source/adapter result, not production Browser integration.

### 48.2 INSEE source/dependency artifact audit

The N3 artifact summary reports 2,764 compile-database source entries, 67 Rust dependencies, zero undeclared Cargo license expressions, one declared Cargo `license_file`, no Glean/Gecko crates in the JS Rust closure, 76 `UNKNOWN/REVIEW` source entries and 133 `GENERATED/REVIEW` entries.

The 133 generated/review entries comprise 131 generated `Unified_cpp_*` amalgamation translation units and two generated NSPR configuration headers. A unity translation unit contains multiple underlying source files, so its generated label is not a substitute for licensing the included source files. The five generated Intl files also need their individual generator/input-data provenance recorded.

The 76 unknown/review source paths group into 26 zlib files, 20 imported V8 regexp files, 14 GDB test files, 9 JSAPI test files, 5 generated Intl files, one Unicode utility source and one imported WebRTC thread-safety header. Preliminary source inspection identifies the zlib notice, V8 BSD-style notice, public-domain Unicode dedication and WebRTC BSD-style/PATENTS notice. The test-only files without explicit headers must conservatively be treated as MPL-2.0 unless Mozilla's public-domain test-code provenance is demonstrated. This classification is a triage result, not final license clearance.

Mozilla's official source-code license policy states that Firefox source defaults to MPL-2.0, with third-party code retaining its own license, and that test code without a demonstrated public-domain basis should be treated as MPL-2.0. The official Firefox license linter and Mozilla license policy are referenced below. CLDR 48.2 release data is governed by Unicode terms; Unicode data/software is generally under Unicode License V3, but each generated file's actual input source still needs to be traced before attributing that license.

### 48.3 B1 status decision

B1's archive inventory, Android frontend review, native subsystem research, Firefox capability/RAIN ownership map and B3–B5 disposition research are complete to the representative-source scope recorded in this document. The selected candidate build evidence for SpiderMonkey, WebRender/SWGL and the HTML parser now exists on the exact commits listed above.

**B1 remains DOING, not DONE.** The INSEE build artifact still contains unresolved underlying-source provenance for the 131 unity translation units, generated NSPR configuration and five generated Intl data sources. The source/license audit must map the unity translation units back to their included source files and identify each generated data input/generator before the work plan's source/generator/notice/dependency closure criterion is satisfied.

No Mozilla source has been imported into production RAIN code and no new dependency is approved. N4 Android runtime and N6 render/readback/PFD remain separate runtime feasibility gates; they are not passed by these build results.

### 48.4 Official licensing references

- Mozilla Source Code License Policy: https://www.mozilla.org/en-US/MPL/license-policy/
- Firefox source license linter: https://source.firefox.dev/docs/code-quality/lint/linters/license.html
- Unicode CLDR 48.2 release: https://cldr.unicode.org/index/downloads
- Unicode licensing policy: https://unicode.org/policies/licensing_policy.html


### 48.5 Run #63 source audit correction — supersedes stale counts in §§48.2–48.3

Native Engine Feasibility Run #63 (48900659012) completed SUCCESS on commit c0db9fe9fe33aa6221666e98828e37cfbd5e1fa3; artifact 16584082416 was downloaded and inspected.

- Compile inventory: 2,764 source entries, zero UNKNOWN/REVIEW source classifications, 131 GENERATED/REVIEW Unity wrappers, 67 Cargo dependencies, zero undeclared Cargo licenses and zero Cargo license-file review entries.
- Unity provenance maps 131 translation units to 713 unique underlying source files with SHA-256 hashes and zero unresolved includes. The two NSPR configuration headers are checked-in Mozilla source stubs, not generated headers.
- Generated Intl now has 16 per-input records with SHA-256, source path/URL and license/notice evidence. MeasureUnit, NumberingSystems and TimeZoneData reproduced exactly in Run #63.
- Locale did not reproduce in Run #63 because the audit inferred CLDR major version 48 from ICU metadata while the pinned generated file specifies CLDR 48.2. The audit script now passes CLDR 48.2 explicitly; Run #64 is verifying this correction.
- SIX ISO 4217 XML remains UNRESOLVED/REVIEW and is explicitly excluded from RAIN production source reuse and redistribution. The feasibility build is not approved for distribution. The generated currency output is not reproduced by the audit and must not be treated as licensed. This remains a known exclusion for future production adoption, not a cleared license.
- The earlier 76 unknown / 133 generated count in §48.2 is superseded by Run #63; the 131 Unity wrappers are now mapped to their constituent source files.

**B1 status remains DOING pending Run #64 verification and the final documented disposition of the excluded currency data.** N4, N6 and N9 remain separate gates; no production source import or B6 implementation is authorized.


## 49. B1 final closure — Native Engine Feasibility Run #64 (2026-12-12)

**B1 status: DONE — research matrix and source-reuse disposition closed.**

### 49.1 Run #64 verified evidence

Native Engine Feasibility Run `48902929671` completed SUCCESS on commit `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`; artifact `16585726688` was downloaded and inspected.

- Android ARM64 SpiderMonkey build and RAIN-owned JSAPI embedder compile passed. No Android device runtime test is claimed.
- 2,764 compiled-source entries; zero unknown source classifications. 131 generated Unity translation units map to 713 unique underlying source files with SHA-256 provenance and zero unresolved includes.
- The 67-crate Rust closure has zero undeclared license expressions and zero license-file review entries; no Glean/Gecko crates are in the jsrust closure.
- Generated Intl provenance has 16 hashed input records. The corrected CLDR 48.2 Locale and IANA tzdata outputs reproduce exactly. Run #64 SUCCESS confirms the audit's fail-on-mismatch rule passed for every non-excluded generated output.
- SIX ISO-4217 is the single intentionally excluded input, not a successful reproduction or cleared license.

### 49.2 Binding source-reuse disposition

SIX Group ISO-4217 List One XML has no confirmed explicit redistribution grant in the reviewed evidence. RAIN rejects this input and its generated currency output for production source reuse and redistribution unless written permission is obtained or a separately researched and approved licensed replacement is provided. Do not silently substitute CLDR or change currency semantics. The Run #64 feasibility binary/artifact contains the upstream generated currency data and is evidence-only; it must not be shipped, published or redistributed.

This is a completed accept/reject decision, not a legal clearance. No Mozilla source or third-party dependency is imported/approved by B1.

### 49.3 B1 completion checklist

- [x] Archive/container inventory and Android frontend/native-engine separation documented.
- [x] All 14 research-matrix subsystem areas have representative source/test references, official documentation, RAIN ownership decisions and explicit residual unknowns.
- [x] Firefox feature inventory and module ownership classification recorded.
- [x] Candidate source/dependency/build/license evidence reviewed to the documented representative scope.
- [x] Unity amalgamation source provenance and generated Intl per-input provenance audited.
- [x] Every identified source-reuse issue has a disposition; SIX ISO-4217 is rejected/excluded rather than treated as licensed.
- [x] No decompiled APK source or Firefox product asset copied into RAIN.

B1 DONE closes research and source disposition only. N4 Android runtime, N6 render/readback/PFD, N9 combined B1/B2 review, B2 architecture acceptance and B6 production integration remain separate gates. No claim of production readiness or Firefox parity is made.
