# RAIN Browser Engine — INSEE / SINGTO

## 1. เป้าหมาย

สร้าง Browser Engine ของ RAIN เองบน Android เพื่อรองรับเว็บไซต์จริงแบบค่อยเป็นค่อยไป โดยพัฒนา subsystem ที่จำเป็น ได้แก่ networking, HTML, DOM, CSS, layout, JavaScript, rendering, storage, security, media, fonts และ accessibility

RAIN ไม่ต้องมี web server ของตนเอง เว็บไซต์เชื่อมต่อ Origin Server ตามปกติ

## 2. ศัพท์และเจ้าของระบบ

- **INSEE:** JavaScript Engine
- **SINGTO:** Rendering Engine
- **Browser Module:** UI, tabs, navigation, session, permissions และเชื่อม Engine
- **Core:** รับเฉพาะ module contracts/events ไม่เป็นเจ้าของ Browser logic

## 3. สถาปัตยกรรมระดับสูง

1. Android Browser Host / App UI
2. Browser Session และ Tab Lifecycle
3. Engine Controller / Scheduler
4. Network & Resource Broker
5. HTML Parser
6. DOM / Web Platform APIs / Events
7. CSS Parser / Cascade / Style
8. Layout / Text / Fonts
9. Paint / Raster / Compositor
10. INSEE JavaScript Runtime
11. Storage / Cookies / Permissions (ผ่าน broker และ origin policy)
12. Security / Process Isolation / Accessibility / Media

Renderer แยก process จาก Host ตาม architecture ที่กำหนด โดยใช้ versioned IPC contract, bounded payload, timeout, cancellation, lifecycle handling และ crash recovery

## 4. Security invariants

- Host เป็นผู้ควบคุม network authority, permissions และ storage
- Renderer ขอ resource ผ่าน broker; ห้ามมี network authority อิสระที่ข้าม policy
- ผูก request กับ origin, tab, page/session และ resource provenance
- ห้ามส่ง Cookie, Authorization, Token, Referer หรือ raw credentials ผ่าน Core messages
- IPC ต้องตรวจ message type/version/size, reject invalid payload และจำกัด queue/backpressure
- แยก origin และข้อมูลของแต่ละ profile; private session ต้องไม่รั่วไป persistent profile
- ไม่อนุญาต telemetry, DRM bypass หรือการยกระดับสิทธิ์จาก content
- Renderer crash ต้องไม่ทำให้ Host หรือ tabs อื่นเสียหาย

## 5. Firefox / Mozilla source policy

Firefox เป็น reference สำหรับ behavior, architecture, UX และ tests เท่านั้น การนำ source ของ Mozilla มาใช้ต้องตรวจไฟล์/ชุดไฟล์, pinned commit, license, notices, generated sources, build graph, dependency closure, security และ ARM64 integration แยกเป็นรายส่วน พร้อม Owner approval

ห้ามนำ decompiled APK code, Firefox product assets/branding, GeckoView, complete Gecko/libxul หรือ Fenix app มา embed ทั้งชุด

### ผลการศึกษาและ disposition

- B1 research/source disposition: DONE ในขอบเขตที่ระบุ; ไม่ได้หมายความว่าทุกไฟล์ใน ZIP หรือ Mozilla repository ถูกอ่านครบทุกบรรทัด
- SpiderMonkey / INSEE: ARM64 build และ JSAPI harness compile/link ผ่าน (N3); runtime smoke ใน Termux Android 16 ล้มด้วย SIGSEGV ระหว่างสร้าง global/realm (N4); root cause ยังไม่ยืนยัน
- WebRender + SWGL / SINGTO: ARM64 build และ active dependency/feature audit ผ่าน (N5); Android render/readback/PFD round-trip ยังไม่ผ่าน (N6)
- HTML parser: test-only differential suite ผ่าน 8,896 html5lib cases (N7); ไม่ใช่การอนุมัติ production source import
- SIX ISO-4217 data ถูกตัดออกจาก candidate reuse pending rights/permission review
- ไม่มี source import หรือ production dependency ได้รับอนุมัติจากผล research นี้เพียงอย่างเดียว

## 6. สถานะ Phase

| Phase | สถานะ | ความหมาย |
|---|---|---|
| B0 | DONE | Direction / constraints |
| B1 | DONE | Firefox research และ source disposition ตาม scope |
| B2 | DONE | Architecture specification |
| B3 | DONE — prototype | Isolated bootstrap, IPC, parser proof |
| B4 | DONE — prototype | CSS subset; ไม่ใช่ CSS conformance เต็มรูปแบบ |
| B5 | DONE — prototype | Static HTML/CSS render, software raster, PFD frame prototype |
| B6 | BLOCKED | รอ N9 และ Owner acceptance |
| B7–B10 | NOT STARTED | Resource loading, storage/security, process/media/accessibility และ broader acceptance |

## 7. Native feasibility gates

| Gate | สถานะ | ขอบเขต |
|---|---|---|
| N1 | PASS | Architecture scope |
| N2 | PASS | Toolchain preparation |
| N3 | PASS | INSEE ARM64 build + JSAPI compile/link |
| N4 | FAILED / OPEN | Termux Android 16 SIGSEGV; root cause unknown |
| N5 | PASS | SINGTO ARM64 build/feature closure |
| N6 | NOT PASSED | No successful Android render/readback/PFD round-trip |
| N7 | PASS | 8,896 differential parser tests; test-only |
| N8 | DONE | Prototype disposition |
| N9 | BLOCKED | Combined gate; N4 and N6 unresolved |

**ห้ามเริ่ม B6 จนกว่า N9 ผ่านและ Owner ยอมรับ gate**

## 8. Prototype boundaries

B3/B4/B5 พิสูจน์เฉพาะ isolated prototype ตามขอบเขต ไม่ใช่ production browser, full CSS/DOM, arbitrary website support, full Mozilla parity หรือ production SINGTO/INSEE integration

การแก้ malformed CSS test ใน audit branch ยังไม่มี CI validation ณ snapshot นี้ ห้ามระบุว่าผ่าน

## 9. ลำดับงานต่อไป

1. วิเคราะห์และแก้ N4 runtime crash โดยพิสูจน์ root cause ด้วยหลักฐาน
2. ทำ N6 Android render/readback/PFD integration ให้ผ่าน
3. ตรวจ regression บน exact latest branch/head
4. รวมผลเป็น N9 evidence pack
5. ขอ Owner acceptance ก่อนเปิด B6
6. หลัง B6 ให้เดินตาม B7–B10 และ acceptance criteria ใน architecture

ห้ามนำ prototype ไปอ้างว่า production-ready และห้ามเปลี่ยน Core IPC/Message Bus, AIDL/PFD framing หรือ security boundary นอกขอบเขตที่ได้รับอนุมัติ


## 10. Browser Module user-facing scope

Browser Module เป็นเจ้าของ:
- Search/address resolution และ navigation
- Tabs, tab lifecycle, session restore
- Back/Forward/Reload, page loading/error state
- Bookmarks และ History
- Private Browsing profile/lifecycle และ clear-on-close policy
- Site permissions, origin/security indicators และ browser settings
- Homepage, menu, downloads handoff และ page tools
- Web platform integration กับ Engine

รายการใดที่ยังไม่มี implementation ต้องแสดงเป็น planned/unavailable ไม่ใช่แสดงว่าเสร็จแล้ว

## 11. Host / Renderer IPC minimum contract

ทุก IPC message ต้องมี message type, protocol version, message/session/page identity, sequence/correlation ID และ typed payload ตาม schema ที่ตรวจสอบได้

- Reject unknown message type/version และ payload ที่ใหญ่เกิน limit
- ใช้ bounded queue, backpressure, timeout, cancellation และ stale-session rejection
- แยก command, event และ response; ห้ามใช้ payload เป็นช่องส่ง arbitrary object
- Resource request ต้องผ่าน Host broker และผูกกับ origin/tab/page
- Renderer crash, timeout หรือ process death ต้อง recover โดยไม่ทำให้ Host หรือ tab อื่นเสียหาย
- PFD/frame payload ต้องมี framing, bounds, ownership และ lifecycle ที่ชัดเจน

## 12. Prototype evidence boundary

B5 accepted prototype code HEAD ที่ระบุใน handoff คือ `3856245f`; ภายหลังมี N7 DOM model/test และ N6 PFD harness changes บน native feasibility branch การทดสอบ Android 16 regression ของ integrated latest branch ยังไม่ครบ จึงห้ามขยายคำว่า B5 DONE ไปเป็น latest-branch production acceptance

แหล่งข้อมูลหลัก: Browser audit branch `audit/browser-b0-b5-20261212` (commit `07587b8a8586b7a6c7723d2358debeb2748cbd4c`), Browser architecture audit และ native feasibility evidence

---

## 13. B2 Detailed Architecture Specification — final decisions and closure (2026-12-12)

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

- NetworkBroker in Host is the only network-capable component. Initial navigation/resource profile is limited to HTTPS and same-origin document subresources with GET/HEAD only, consistent with the current Release/Security policy that enforces HTTPS. Plain cleartext HTTP remains disabled unless a separately reviewed and Owner-approved exception changes that policy. TLS is strict and certificate errors fail closed. Cross-origin fetch/XHR, credentialed cross-origin requests, form POST, arbitrary methods, custom schemes and local/file access stay disabled until origin/CORS/CSP/credential contracts and tests exist.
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

B2 is DONE because the implementation specification defines subsystem ownership, interfaces, runtime/thread lifecycle, native candidates/toolchain, compatibility profile, security boundaries, source dispositions, test strategy, resource-measurement policy and residual risks. The Owner requested completion and review of this specification; this appendix records the accepted architecture scope.

This approval is limited to architecture documentation. It does NOT authorize production source import, adding NDK/Rust/Cargo/JNI/FFI to the app, changing Gradle/manifest/AIDL/PFD, adding dependencies, editing workflows, changing ABI/Core, beginning B6, merging PRs, changing main, touching signing/updater/Release Workflow or publishing an APK. Continue in order with N4; N5 is already DONE at build-only scope; then complete N6 and N9. B6 remains BLOCKED until N9 and explicit production-integration authorization.
