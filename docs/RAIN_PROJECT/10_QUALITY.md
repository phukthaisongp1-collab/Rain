# RAIN — Test Strategy และ Acceptance Criteria

> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1; ข้อกำหนด Core Hub & Spoke ในเอกสารเดิมเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด โดย security, license/provenance และ quality gates ยังคงมีผล


## 1. Evidence rules

- ทุกผลทดสอบต้องระบุ exact commit SHA, workflow/run ID และ URL, test scope/command, result, environment/device และ artifact เมื่อมี
- ห้ามย้ายผล PASS จาก commit หนึ่งไปอ้างอีก commit
- Source inspection ไม่ใช่ runtime test; Build success ไม่ใช่ runtime success
- Emulator/instrumentation ไม่ใช่ physical-device acceptance
- CI pass ไม่ได้ยืนยัน website compatibility, product parity หรือ Owner acceptance
- ระบุ UNKNOWN / NOT RUN / NOT VERIFIED / BLOCKED แทนการเดา
- Prototype evidence ใช้ได้เฉพาะ prototype scope; ห้ามนำไปปิด production/product criteria
- ทุก Phase ต้องมี traceability: requirement → implementation → test case → evidence → acceptance decision

## 2. Browser-Centric architecture acceptance (supersedes legacy Core acceptance)

- Browser owns browser session, tab/page lifecycle, navigation and internal feature orchestration; no mandatory Core hub
- Feature-to-feature direct dependency ไม่มี
- Contracts/events มี version/type/provenance และ bounded payload
- Timeout, cancellation, backpressure และ failure isolation ผ่าน tests
- Sensitive headers/credentials remain inside explicitly authorized Browser/network scopes and never leak to UI, logs, diagnostics or unauthorized components
- Debug modules ไม่อยู่ใน Release build

## 3. Progressive Phase planning acceptance — B0–B13

- Roadmap B0–B14 ต้องคงเป็นกรอบระดับหลักที่ระบุเป้าหมาย ขอบเขต ลำดับ และจุดสิ้นสุดของโครงการ
- แต่ละ B จัดทำ detailed plan สำหรับ B ถัดไปเพียงหนึ่ง Phase เท่านั้น ห้ามข้าม B หรือวางแผนเชิงลึกหลาย Phase ล่วงหน้า
- B0 ต้องส่งมอบ detailed plan ของ B1; B1 ต้องส่งมอบ detailed plan ของ B2; ใช้กฎเดียวกันต่อเนื่องจน B13 ส่งมอบ detailed plan ของ B14
- แผน B ถัดไปต้องอิงผลลัพธ์จริง, findings, evidence, gaps, risks และ decisions จาก B ปัจจุบัน
- Detailed plan ต้องระบุ objective, scope, tasks, dependencies, risks, implementation approach, test strategy, acceptance criteria และ required evidence ให้เหมาะกับ Phase ถัดไป
- ก่อนปิด B ปัจจุบัน ต้องตรวจรับทั้งผลงาน/หลักฐานของ B ปัจจุบันและความพร้อมของ detailed plan สำหรับ B ถัดไป
- ห้ามเริ่ม B ถัดไปก่อน B ปัจจุบันผ่าน acceptance และปิดงานแล้ว
- งานที่อยู่นอก Product Goal/ขอบเขต B0–B14 ต้องบันทึกเป็น deferred/future work; ห้ามเพิ่ม scope โดยอัตโนมัติ
- การเปลี่ยนเป้าหมายหรือขอบเขตระดับหลักของ Roadmap ต้องได้รับ Owner approval ก่อนดำเนินการ

## 4. Dual reference study acceptance — B1

- ระบุ Firefox ZIP และ RAIN-Research-Full.zip filename, checksum, source/version/provenance และ extraction inventory
- ทำ module/directory/subsystem map และ coverage matrix แยก Firefox กับแอปตัวอย่าง RAIN-Research-Full
- Firefox coverage: Browser UI, tabs/navigation/session, engine/process/IPC, networking, HTML/DOM/CSS/layout, JS/Web APIs, storage/security, media/accessibility, Android integration และ tests
- RAIN-Research-Full coverage: APK/DEX/native libraries/manifest, media/video detection and resource observation, candidate metadata/grouping/selection, download queue/transfer/progress/pause/resume/retry/cancel, background work, storage/file handling, Player และ cross-component integration. WebView/BrowserActivity ให้ตรวจเฉพาะ incidental host context ที่เชื่อมหน้าเว็บกับ media workflow; ห้ามนับเป็น Browser engine/runtime/architecture coverage
- ทุก finding ต้องอ้าง path/file/class/method/native symbol, source revision, official documentation หรือ test location ที่ตรวจสอบย้อนกลับได้
- แยก observed facts, UI observations, interpretation, hypotheses, unknowns, trade-offs และ RAIN design decisions ออกจากกัน
- ระบุ disposition: REIMPLEMENT, ADAPT AS DESIGN, STUDY ONLY, CANDIDATE FOR REVIEW หรือ REJECT พร้อมเหตุผลและ evidence
- ทุก candidate source ระบุ license, notices, generated code, dependency/build closure, security impact และ disposition
- ห้ามใช้คำว่า complete study หาก inventory/coverage ของ ZIP ใด ZIP หนึ่งยังไม่ครบตาม B1 plan
- B1 completion ไม่อนุมัติ source import; source reuse ต้องได้รับ Owner approval แยก
- ไม่ศึกษา Chrome/Chromium เป็น reference ใน Roadmap ฉบับนี้

## 4. Browser Engine native gates

| Gate | Acceptance |
|---|---|
| N3 | INSEE ARM64 library และ RAIN JSAPI harness build/link |
| N4 | Android runtime, global/realm lifecycle, owner-thread, GC, interruption, shutdown และ crash-free smoke |
| N5 | SINGTO ARM64 build และ dependency/feature/license closure |
| N6 | Android rendering, frame readback, pixel correctness, resize/viewport และ PFD transport end-to-end |
| N7 | Parser differential corpus, encoding/tree-construction correctness และ regression |
| N9 | รวม N4 + N6 + required regression/security/resource/performance evidence บน exact compatible heads |

N-gate PASS ต้องผูก exact source commit และ test environment; build-only pass ไม่ทดแทน runtime/render pass.

**Phase mapping under the Owner-approved cadence (2026-12-21):** B3 Phase Validation Gate requires its complete implementation, required build/static/unit/integration/instrumentation suites, Renderer IPC/PFD/cancellation/resource-lifecycle checks, INSEE native build/link and the mandatory Emulator validation on compatible exact heads. B4 remains blocked until this B3 Phase Validation Gate passes. Physical-device execution of N4/N6/N9 is deferred to Final Integrated Acceptance; these gates remain OPEN / NOT RUN until the required final integrated device evidence passes. Deferral is not a waiver and does not permit Product Acceptance or Release. N5 (SINGTO ARM64 production-backend build and dependency/feature/license closure) remains a separate production-directed readiness gate for B6 after the rendering backend is selected and approved. B6 revalidates N4/N5/N6/N9 on the final integrated engine heads with the applicable regression/security/resource/performance suite. B3 evidence is not automatically reusable for B6; reuse requires an exact match of commit, workflow/test scope, environment and inputs.

## 4A. Downloader product acceptance — B8 to B10

### Background media detection — B8
- Detection ทำงานระหว่าง browse โดยไม่เปิด dialog/panel หรือเริ่ม transfer เอง
- Candidate ผูกกับ active tab/page/session/origin และมี provenance, fingerprint, observed time และ capability state
- Deduplication, stale candidate rejection, navigation teardown และ resource limits ผ่าน tests
- Protected/unsupported/unknown source ถูกจำแนกตรงตามหลักฐานและ fail closed เมื่อจำเป็น

### Extraction and user selection — B9
- Selection panel เปิดได้เฉพาะจาก user action บน download entry point
- Candidate list แสดงเฉพาะ metadata ที่ตรวจพบจริง เช่น title, duration, size, format/quality และ thumbnail; ไม่ทราบให้แสดง unknown/ไม่แสดง
- รองรับเลือก/ยกเลิกรายการ, select all, rename และ close
- การกด Download ต้องผ่าน user confirmation ก่อน enqueue; ปิด panel แล้วไม่มี task ใหม่
- Candidate ที่ stale, origin เปลี่ยน, permission หมดอายุ หรือไม่ผ่าน policy ต้อง reject/revalidate

### Transfer and queue — B10
- Direct HTTP range/resume, redirect isolation, cancellation, retry และ network interruption recovery ผ่าน tests
- HLS รองรับเฉพาะ subset ที่มี feasibility, license, security และ end-to-end evidence
- Queue state transitions explicit, transactional, persisted และ lifecycle-safe
- Pause/resume/retry/cancel/progress/background execution/process death/reboot ผ่าน tests
- Staging, content/container/integrity validation, disk-full/corrupt-file handling ก่อน READY
- Generic file/APK downloads และ Browser online playback ต้องไม่ regression
- SSRF/private IP, DNS rebinding, path traversal, MIME spoofing, credential/token leakage และ unauthorized cross-origin request ต้องมี negative tests
- No DRM, paywall, authentication หรือ access-control bypass

## 5. Browser product acceptance

### 5.1 Search, Address & Navigation
- Search query และ URL resolve ถูกต้อง รวม scheme, host, port, IDN และ invalid input
- Google default; DuckDuckGo selection persists after app/process restart
- HTTP/HTTPS navigation, redirect policy, back/forward/reload/stop และ error states
- Loading/progress state ไม่ค้างเมื่อ navigation ถูกยกเลิกหรือ process ตาย
- External intents และ unsupported schemes ปฏิบัติตาม policy
- Origin/security indicator ตรงกับ committed URL/origin

### 5.2 Tabs & Session
- Create/select/close/reorder tabs และ tab switcher
- Tab/page/session IDs ไม่ชนกัน; stale IPC/resource callbacks ถูก reject
- Active/background lifecycle และ renderer association ถูกต้อง
- Session restore คืนเฉพาะข้อมูลที่ policy อนุญาต
- Renderer crash/restart ไม่ทำให้ tabs อื่นหรือ Host ล่ม
- Private tabs ไม่ถูกบันทึกใน regular session

### 5.3 History & Bookmarks
- History บันทึก/ค้นหา/ลบ/clear ได้ตาม privacy policy
- Bookmark add/edit/remove/list และ persistence
- Private browsing ไม่สร้าง persistent history/bookmark metadata โดยไม่ตั้งใจ
- Corrupt/missing storage data ต้อง recover อย่างปลอดภัย

### 5.4 HTML, DOM, CSS, Layout & Rendering
- HTML parser differential/regression suite และ malformed-input corpus
- DOM construction, mutation, lifecycle และ EventTarget tests ตาม B4 declared profile: capture/at-target/bubble ordering, listener removal/once, stopPropagation/stopImmediatePropagation, cancelable default prevention และ listener mutation during dispatch
- CSS parsing, cascade, computed style และ supported property matrix
- Block/inline/positioning/overflow/viewport behavior ตาม declared profile
- Text shaping, font fallback, Thai marks/line breaking, Unicode and emoji
- Image/SVG/resource rendering เฉพาะ supported formats
- Scrolling, hit testing, touch, keyboard, resize, orientation และ invalidation
- Pixel tests ระบุ viewport, density, font set, color space และ tolerated differences

### 5.5 JavaScript & Web APIs
- Runtime creation/destruction, realm isolation, owner thread และ GC stress
- Tasks, microtasks, timers, cancellation และ navigation teardown
- DOM bindings/WebIDL behavior ตาม supported API matrix
- Exceptions, unhandled rejections, memory exhaustion และ infinite-work safeguards
- JS execution ต้องไม่ block Host/UI thread
- No JS/native object crosses forbidden thread/process boundary

### 5.6 Network & Resource Loading
- HTTPS/TLS certificate validation; trust-all tests ต้อง fail
- Redirect, DNS/network failure, timeout, cancellation และ retry policy
- Same-origin document subresources ตาม approved compatibility profile
- Origin/tab/page provenance และ stale request rejection
- MIME/encoding/content-length/stream truncation handling
- SSRF/private-network and scheme restrictions ตาม policy
- Cookies/credentials/Referer ไม่รั่วไป Core, logs หรือ unauthorized renderer
- Cross-origin fetch/XHR, POST, custom schemes และ local/file access remain disabled until implemented and approved

### 5.7 Storage, Profiles, Permissions & Security
- Host-only storage authority; Renderer ไม่มี direct DB/filesystem access
- Origin/profile separation และ access-control tests
- Cookies/cache/localStorage/sessionStorage/IndexedDB/Cache API เปิดใช้ได้ต่อเมื่อ implementation, policy และ tests ครบ
- Private profile isolation and clear-on-close across normal close, crash, force-stop and process death
- Permission prompt/grant/deny/revoke and navigation-origin binding
- IPC fuzz/bounds/version/unknown-message/backpressure/timeout/cancellation tests
- Renderer crash/compromise model; Host and other tabs remain isolated
- No credential/header leakage in Core events, logs, crash reports or unauthorized IPC recipients

### 5.8 UI/UX & Homepage
- Homepage follows approved RAIN UI spec; Google default and DuckDuckGo preference persistence
- No shortcut buttons/information tiles per current product decision
- Menus, dialogs, tab switcher, settings, history and bookmark actions perform real operations
- Loading, empty, error, permission and unavailable states are explicit
- UI state survives supported lifecycle recreation
- Browser chrome does not alter website document rendering or steal page input unexpectedly

### 5.9 Media, Input & Accessibility
- Touch, keyboard, text selection, forms, focus and viewport behavior
- Accessibility semantics/tree, focus order, labels, text scaling and Android accessibility service smoke
- Media metadata and handoff are origin/tab/page-bound and credential-free
- Player handoff uses a narrow Browser-owned internal interface with explicit lifecycle and authorization; no Core contract requirement
- Unsupported/protected media fails closed and does not bypass site policy

## 6. Compatibility, stability & performance — B13

- Define a versioned compatibility profile: supported APIs, CSS/HTML features, formats, known gaps and test corpus
- Maintain representative real-site matrix: static, responsive, JavaScript-heavy, forms, Thai-content and media pages
- Website tests must run inside RAIN app; external browser screenshots/source inspection are not acceptance
- Record page-load milestones, renderer crashes, memory, CPU and frame metrics on declared Android devices
- Performance thresholds must be measured and Owner-approved before treated as release gates; do not invent budgets
- Test long sessions, many tabs, repeated navigation, memory pressure, process death and recovery
- Report compatibility as measured coverage, not blanket Firefox parity

## 7. Final RAIN Browser + Downloader Product Acceptance — B14

B14 may pass only when:
- All mandatory Browser, Detection, Selection, Downloader, Player/Offline and B13 criteria are PASS or have explicit Owner-approved exclusions
- N9 is PASS and Owner accepted the native readiness gate
- End-to-end tests run on integrated RAIN application: Browser → background Detection → user Selection → Queue → Transfer → Validation → Player/Offline, all on exact candidate commit
- Required real-site matrix, media-detection/source matrix, download protocol/file matrix, security suite, regression suite and lifecycle tests pass
- At least one declared physical Android device completes mandatory smoke/acceptance suite; emulator results remain separately reported
- Download panel appears only after explicit user action; no automatic popup/transfer occurs during browsing
- UI controls and product features are implemented or explicitly excluded by Owner
- No unresolved critical security/data-isolation issue remains
- Exact SHA, workflow/run IDs, artifacts, device/build metadata and known limitations are recorded
- Owner explicitly accepts the Browser product milestone

Passing B14 does not authorize public release, signing changes, updater changes or release workflow changes.

## 8. Downloader acceptance

- Detection provenance, active tab/page association, deduplication, stale candidate rejection
- User selection/confirmation before enqueue
- Direct range/resume/cancel/retry and redirect isolation
- HLS variant/audio/subtitle mapping, segment integrity and recovery
- Queue state machine transactional and lifecycle-safe
- UIDT/background/process-death/reboot tests
- Audio byte/container matrix; DASH only approved subset
- SSRF/private IP, DNS rebinding, path traversal, MIME spoof, corrupt file, token leakage tests
- Generic browser file/APK download and website playback must not regress
- READY must pass validation

## 9. Player / Offline acceptance

- Online takeover only for source bound to active video/session and validated
- Actual first-frame/audio-progress evidence before pausing website player
- If takeover fails, restore website playback
- Online/Offline use shared Player
- Offline Save is separate from playback buffer and runs only after user action
- Retention ~24h per latest policy
- Protected/unsupported/expired/unauthorized content fails closed
- Background, lifecycle, process death, storage exhaustion and file integrity tests

## 10. Release / Update acceptance

- Verify package ID, version metadata, APK SHA-256 and signing fingerprint
- Physical install-over from actually installed version without uninstall/clear data
- Verify data continuity, app launch, updater and failure recovery
- Public distribution requires third-party license/source obligations review
- No Candidate/Official APK or public release without approval

## 11. Existing Browser evidence snapshot

- INSEE N3: Run 48873988533, commit 102cc320f93f59b42b6c0884cb6f33dc767015a7 — build + JSAPI compile/link pass
- SINGTO N5: Run 48867354212, commit e450b6364db9d2a316c6681d6acb110aec941331 — ARM64 build/feature closure pass; not N6
- HTML parser N7: Run 48874151382, commit 4789023268d0f9ad891d6afdf8957772df745341 — 8,896 pass, 0 fail, 0 skipped; test-only
- INSEE N4: Termux Android 16 smoke failed with SIGSEGV during first global/realm creation; root cause unknown
- N6: no successful Android render/readback/PFD end-to-end pass established

These are historical evidence tied to the exact commits/runs above. Check Actions before reporting current status. They do not establish production browser acceptance.


## 3A. B0 closeout acceptance — Product Direction & Baseline

B0 may be marked COMPLETE only when all of the following are evidenced:

- Confirm repository identity, default branch, current main SHA, application ID and current version metadata.
- Inspect main Gradle/module baseline and distinguish existing legacy implementation from Greenfield Core/Browser/Downloader work.
- Inventory relevant branches and compare candidate Browser branches against main; identify mixed source/test/build/workflow changes and prohibit blind branch merges.
- Inspect open PRs and preserve their state; B0 does not authorize merge, close, branch deletion or force-update.
- Inspect current CI evidence and state its exact scope; build success must not be represented as product acceptance.
- Review available Browser/Renderer/HTML/CSS/Layout/IPC/PFD prototypes and assign explicit source disposition (RESEARCH / VERIFY, MODIFY / IMPROVE, REUSE CANDIDATE, HISTORICAL / SUPERSEDED or REJECT).
- Record native feasibility gates separately: build-only, runtime, render/readback and combined readiness must not be conflated.
- Record reference archive filenames, byte sizes, entry counts, CRC result and SHA-256 when archives are available. CRC validation does not replace content inventory, provenance or license review.
- Produce a detailed B1 plan covering both approved reference archives **under their separate responsibilities**: Firefox Browser/Engine/Web Platform coverage and RAIN-Research video/media detection, Downloader and Player coverage, with separate inventory, traceable findings, source/license disposition, risks, tasks, dependencies, test strategy, acceptance criteria and required evidence. Do not use RAIN-Research Browser/WebView code as Browser evidence.
- Explicitly record unresolved items and state that B1 has not started until B0 is accepted and closed.

B0 closeout is documentation/audit acceptance only. It does not authorize source import, implementation, dependency or native toolchain changes, PR merge/close, branch deletion, APK generation, signing/updater changes or release actions.

## 12. B1 dual-reference study evidence addendum (2026-12-13)

B1 research evidence is recorded in `04_BROWSER.md`. The following are the verified scope boundaries for acceptance:

- Both supplied ZIP archives passed CRC validation; byte sizes, entry counts and SHA-256 values are recorded in `09_STATUS.md` and `04_BROWSER.md`.
- Static source tracing identified Firefox Browser state/engine adapter/navigation/permission/media-session paths as Browser-reference evidence. RAIN sample WebView/tab/resource paths were inspected only as incidental context for its video-download workflow; candidate/selection/download/player paths are the RAIN video-downloader reference evidence. These RAIN WebView findings are not Browser architecture evidence.
- Neither ZIP contains the original application's complete Kotlin/Gradle source project or application test suite. Firefox decompilation reported errors; the RAIN archive contains a large obfuscated class set and duplicate/alternate extraction trees.
- Static inspection is not runtime validation. Media detection, user selection, transfer reliability, playback, permission behavior and security behavior remain NOT VERIFIED at runtime.
- The supplied RAIN archive does not establish a complete app-owned HLS segment downloader end-to-end. Local HLS playback or parser/SDK references do not satisfy HLS download acceptance.
- Offline web-page capture was not established.
- Third-party notices/license files are partial evidence only; full source provenance, native-library licensing and dependency closure remain NOT VERIFIED.
- No source/dependency import or native binary reuse is approved by B1 research.

### B1 closeout gate

B1 may be marked COMPLETE only after Owner review accepts the documented inventory, subsystem coverage, findings, unknowns, reuse dispositions and evidence limits. No runtime claim may be inferred from static tracing. Source import requires separate approval.

### B2 architecture-plan readiness

B2 plan is prepared in `04_BROWSER.md`. Before B2 implementation, review must accept:
- module/data ownership and no feature-to-feature direct dependencies;
- versioned, typed, bounded Core contracts/events with no credentials or raw request headers;
- Browser-private authorized-source broker and origin/redirect/child-resource policy;
- candidate provenance, identity, deduplication, expiry and invalidation;
- explicit user selection and confirmation before enqueue;
- Downloader transactional queue/state machine, resume validation and staged-file validation;
- Player/Offline handoff and retention boundary;
- threat model, failure modes and contract/state-machine/security tests.

B2 planning does not waive B6 Native Runtime Readiness (N4/N6/N9) or separate source/dependency approval.



## 13. B1 Owner closeout and B2 architecture review

### B1 acceptance record — 2026-12-13

Owner accepted the dual-reference static research findings and the documented evidence limitations. B1 is COMPLETE for its approved research scope only.

- Static archive inspection is accepted; runtime behavior is not inferred.
- HLS segment download end-to-end and offline web-page capture remain NOT VERIFIED.
- No source, dependency, native binary or decompiled code reuse is approved.
- No implementation, build, workflow, PR, signing, updater or release change is authorized by this acceptance.

### B2 entry and exit criteria

B2 is ACTIVE for architecture review. Its detailed plan is in `04_BROWSER.md`. Before B2 can close or implementation can begin, review evidence must cover:

- Module ownership and data ownership, with no feature-to-feature direct dependency.
- Versioned, typed, bounded Core contracts/events; no Cookie, Authorization, Token, Referer, raw request headers or credentials in Core.
- Browser-private authorized-source broker, origin binding, redirects, child resources, expiry and revocation.
- Candidate identity, provenance, deduplication, invalidation and explicit user selection/confirmation before enqueue.
- Downloader queue/state machine, transactional persistence, resume validation, staging and final-file validation.
- Player/Offline handoff boundaries and retention policy.
- Threat model, abuse cases, failure handling and contract/state-machine/security test strategy.

B2 does not waive B6 Native Runtime Readiness. N4, N6 and N9 remain mandatory gates and must not be bypassed.


## 14. B2 architecture review — queue, source capability and asset gates

The B2 proposal in 04_BROWSER.md §§16.12–16.15 and 05_DOWNLOADER.md §13 is review material only. It does not authorize implementation.

Before B2 acceptance, review evidence must demonstrate:
- Candidate lifecycle and Download Queue lifecycle are separate state machines; no task is created before explicit user confirmation.
- Durable queue states, transient operation markers, legal transitions, retry semantics, process-death recovery and atomic READY publication are defined.
- Source access is Browser-owned and capability-based; redirects, origins, child resources, expiry, permission revocation, range validators and cancellation are rechecked.
- Core receives no source URLs, signed query strings, Cookie, Authorization, Token, Referer, raw headers or credentials; logs/crash data are also checked for leakage.
- Byte transport is selected only after the actual Browser Host/Downloader process boundary is documented; same-process stream and cross-process descriptor options have lifecycle/backpressure tests.
- Player consumes only opaque validated asset identities through a provider; Offline retains its separate explicit-save and ~24-hour retention lifecycle.
- HLS remains conditional; no child URL or raw signed playlist data crosses the Core boundary.
- Threat model and negative tests cover SSRF/private network, DNS rebinding, cross-origin redirects, stale/replayed handles, range mismatch, corrupt staging, disk exhaustion, cancellation races and descriptor/stream leaks.

B2 exit remains blocked while asset ownership, process topology/byte transport, Core capability invocation, or required threat-model/test decisions are unresolved. B6 N4/N6/N9 gates remain mandatory and are not waived by architecture review.


### 14.1 B2 threat-model and negative-test matrix

The threat model and trust boundaries are proposed in 04_BROWSER.md §16.16. Before B2 closeout, the test plan must map each threat to an automated test, expected denial/failure result, and retained evidence. Minimum negative-test groups:

| Test group | Minimum cases | Required result |
|---|---|---|
| Handle lifecycle | forged, replayed, expired, cross-tab, stale navigation generation, renderer restart | Denied; no source bytes or authority leaked |
| Origin/redirect/SSRF | cross-origin redirect, redirect to loopback/private IPv4/IPv6, DNS rebinding, disallowed scheme | Denied before unauthorized connection; no credential forwarding |
| Manifest children | cross-origin/private child, excessive child count/depth, cyclic or malformed playlist | Reject unsafe child; bounded work and memory |
| Contract/IPC | wrong version, unknown operation, malformed fields, oversized metadata, event flood, slow consumer | Typed error, bounded memory, backpressure/cancellation |
| Secret leakage | sentinel Cookie/Authorization/token/referrer/signed query in source context and response | No secret in Core payload, logs, notifications, errors or crash metadata |
| Transfer integrity | invalid 206, mismatched Content-Range/validator, changed ETag, truncated stream, unexpected 200 | Never append unverified bytes; restart or fail explicitly |
| Queue concurrency | duplicate enqueue, stale attempt callback, pause/cancel/complete races, process death | One authoritative task state; no stale write or duplicate asset |
| Storage safety | traversal, encoded separators, filename collision, symlink substitution, disk full | Remain inside app-owned storage; no READY publication |
| Asset access | guessed ID, revoked provider, non-READY asset, deletion with active lease | Access denied or safely deferred deletion |
| Resource lifecycle | consumer cancellation, provider death, descriptor leak, stalled stream, timeout | Bounded resource use; all leases eventually close |
| Content validation | MIME spoof, malformed container, digest mismatch, parser resource exhaustion | FAILED/FAILED_CORRUPTED; never READY |

For each test, record exact source SHA, test name, environment, expected result, actual result and artifact/log reference. Tests must run against the exact compatible contract/provider revisions; mocks alone do not establish Android Binder/PFD lifecycle correctness.

### 14.2 Additional Owner decision gate

B2 review must explicitly decide the private-browsing download policy: whether user-confirmed downloads from private tabs are allowed and which task metadata may persist after private-session teardown. Until accepted, implementation must not infer persistence behavior from normal-profile rules. Asset repository ownership, process topology/transport, generic Core capability invocation, retry/concurrency policy and manifest subset remain OPEN as listed in 04_BROWSER.md §16.17.


### 14.3 Typed contract and error-mapping acceptance

Before B2 closeout, verify:
- Request/response envelopes are typed, versioned, correlated and bounded; no arbitrary maps, URLs, raw paths, headers or credentials.
- Unknown contract versions/operations/enums and malformed/oversized payloads fail closed with stable typed errors.
- Provider registration/removal/replacement, in-flight cancellation, deadlines and lease release are lifecycle-safe.
- Every SourceErrorCode maps to a deterministic Downloader outcome without overriding newer user intent or task-attempt generation.
- Late/stale callbacks are rejected using correlation, attempt generation and provider generation.
- Retry disposition is bounded; permission/security denials never trigger credential collection or policy downgrade.
- Raw exceptions, stack traces, server bodies, signed URLs and secrets are absent from Core events, user-visible messages and persisted diagnostics.
- Compatibility tests cover supported-version matrix, additive evolution and breaking-version rejection.
- Numeric payload, stream, child-count and timeout limits are measured and Owner-reviewed rather than guessed.

The proposed contract shapes, error table and lifecycle rules are in 04_BROWSER.md §§16.18–16.20. They remain proposals until Owner acceptance.


### 14.4 Contract schema test catalog

The following stable test IDs are proposed so later implementation evidence can map to exact contract requirements. They define test intent, not a claim that tests already exist or pass.

| Test ID | Contract area | Minimum assertion |
|---|---|---|
| B2-CONTRACT-001 | Version negotiation | Supported version resolves; unsupported major version returns CONTRACT_VERSION_UNSUPPORTED |
| B2-CONTRACT-002 | Operation validation | Unknown operation and malformed payload fail closed |
| B2-CONTRACT-003 | Payload bounds | Oversized strings, lists, metadata and byte ranges are rejected before provider work |
| B2-CONTRACT-004 | Handle scope | Source/child handles cannot cross caller, tab, page, origin, source or provider generation |
| B2-CONTRACT-005 | Handle expiry | Expired/stale handles cannot open or enumerate resources |
| B2-CONTRACT-006 | Correlation | Response correlation ID must match request; mismatched/late response is discarded |
| B2-CONTRACT-007 | Idempotency | Duplicate release/enqueue operations do not duplicate side effects |
| B2-CONTRACT-008 | Deadline/cancellation | Deadline and cancellation close work and prevent late success publication |
| B2-CONTRACT-009 | Provider lifecycle | Unregister/replace during in-flight call cancels lease and invalidates old provider generation |
| B2-CONTRACT-010 | Secret exclusion | Sentinel URLs/query/header/cookie/token/referrer values are absent from serialized payloads and diagnostics |
| B2-CONTRACT-011 | Range validation | Negative, reversed, overflowing and over-limit ranges are rejected |
| B2-CONTRACT-012 | Resume validation | Validator/source generation mismatch never appends to existing staging |
| B2-CONTRACT-013 | Error mapping | Every SourceErrorCode maps to the documented queue response and retry disposition |
| B2-CONTRACT-014 | Unknown enum | Unknown authorization/status/error enum never maps to ACTIVE or success |
| B2-CONTRACT-015 | Lease lifecycle | Repeated close, cancellation, consumer death and provider death release resources exactly once |
| B2-CONTRACT-016 | Byte-source bounds | Read size, idle time, total size and concurrent leases stay within configured limits |
| B2-CONTRACT-017 | Child-source limits | Child count/depth/metadata limits enforced; raw child URL never returned |
| B2-CONTRACT-018 | Asset reference | READY and ValidatedAssetRef publish atomically; guessed ID alone grants no access |
| B2-CONTRACT-019 | Compatibility evolution | Additive compatible schema works; breaking change requires new major contract |
| B2-CONTRACT-020 | Android transport | Actual selected same/cross-process transport passes cancellation, backpressure, process-death and leak tests on Android |

Tests B2-CONTRACT-015 and -020 require Android runtime evidence; JVM mocks alone are insufficient. These IDs are proposed test names and are not evidence of implementation or passing status.

### 14.5 B2 contract-to-test traceability matrix

The contract definitions and ownership matrix are in `04_BROWSER.md` §§16.18–16.22. The following IDs extend the proposed B2-CONTRACT catalog with stable threat-test IDs. These IDs define required tests; they are not evidence that tests have been implemented or passed.

**Security / abuse test IDs**

| Test ID | Threat area | Minimum assertion |
|---|---|---|
| B2-SEC-001 | Forged/replayed handle | Guessed, replayed or wrong-caller handle is rejected; no bytes or authority returned |
| B2-SEC-002 | Stale page/navigation | Navigation, tab close, page teardown, permission revoke or renderer restart invalidates old handles and late callbacks |
| B2-SEC-003 | Redirect/origin boundary | Every redirect hop is checked; cross-origin credentials are never forwarded; default-denied redirect is rejected |
| B2-SEC-004 | SSRF/private destination | Loopback, private, link-local, disallowed schemes and DNS-rebinding destinations are blocked by Browser network authority |
| B2-SEC-005 | Manifest child abuse | Cross-origin/private, cyclic, malformed, excessive-depth/count or oversized child resources are rejected within bounded work |
| B2-SEC-006 | Secret leakage | Sentinel URL query, Cookie, Authorization, Token, Referer and raw headers are absent from Core payloads, logs, errors, notifications and crash metadata |
| B2-SEC-007 | Renderer-forged observation | Renderer cannot mint arbitrary authorized source handles or bypass Host provenance checks |
| B2-SEC-008 | Contract/IPC abuse | Wrong version, unknown operation/enum, malformed/oversized payload, event flood and slow consumer fail closed with bounded resources |
| B2-SEC-009 | Range/resume substitution | Wrong validator, changed source, invalid 206/Content-Range, unexpected 200 or truncated response never appends unverified bytes |
| B2-SEC-010 | Queue race/duplicate | Duplicate enqueue is idempotent; stale callbacks and pause/cancel/complete races cannot overwrite newer intent |
| B2-SEC-011 | Storage path safety | Traversal, encoded separators, collision and symlink substitution cannot escape app-owned storage |
| B2-SEC-012 | Content validation | MIME spoof, malformed container, truncated file, digest mismatch and parser exhaustion never produce READY |
| B2-SEC-013 | Storage exhaustion | Disk-full/quota failure at write/commit boundaries leaves no READY asset and recovers without corrupt append |
| B2-SEC-014 | Asset authorization | Guessed ID, non-READY asset, revoked provider or unauthorized consumer cannot obtain asset bytes |
| B2-SEC-015 | Lease/resource lifecycle | Cancellation, repeated close, consumer/provider death and timeout close streams/descriptors without leaks |

**Contract-family coverage**

| Contract family | Required contract tests | Required security tests | Evidence scope |
|---|---|---|---|
| `MediaCandidateObservedV1` | B2-CONTRACT-003, -004, -005, -006, -010, -014 | B2-SEC-001, -002, -006, -007, -008 | Schema/serialization and Browser navigation/renderer lifecycle tests |
| Core generic capability registry/invocation | B2-CONTRACT-001, -002, -006, -008, -009, -014, -019 | B2-SEC-006, -008 | Provider compatibility, correlation, deadline, cancellation and replacement tests |
| `inspectSource` | B2-CONTRACT-002, -003, -004, -005, -010, -013, -014 | B2-SEC-001, -002, -006, -007 | Browser authority and handle-scope tests |
| `openSource` / ByteSourceLease | B2-CONTRACT-003, -008, -009, -011, -012, -015, -016, -020 | B2-SEC-003, -004, -006, -009, -015 | Provider + actual Android byte-transport lifecycle/integrity tests |
| `revalidateSource` | B2-CONTRACT-004, -005, -011, -012, -013 | B2-SEC-001, -002, -003, -009 | Source-generation, permission, validator and resume tests |
| `enumerateChildSources` | B2-CONTRACT-003, -004, -005, -017 | B2-SEC-004, -005, -006 | Approved manifest subset only; no support claim before end-to-end evidence |
| `releaseSource` / lease close | B2-CONTRACT-008, -009, -015, -020 | B2-SEC-015 | Idempotent close, cancellation, provider/consumer death and leak tests |
| Candidate aggregation / selection / confirmation | B2-CONTRACT-006, -007, -008 | B2-SEC-002, -010 | User-action and repository idempotency; no enqueue before confirmation |
| Queue / transfer / staging / validation | B2-CONTRACT-007, -008, -011, -012, -013, -015, -016 | B2-SEC-009, -010, -011, -012, -013 | Transactional state machine, range integrity, crash recovery and storage tests |
| Validated asset provider / Player access | B2-CONTRACT-009, -015, -018, -020 | B2-SEC-014, -015 | READY atomicity, caller authorization, read-only lease and deletion coordination |
| Offline explicit-save handoff | B2-CONTRACT-003, -008, -018 | B2-SEC-006, -014, -015 | Explicit action, ownership, retention and lease tests |

**Evidence bundle required for B2 implementation authorization**

- Accepted architecture/ownership decisions and exact contract version/schema.
- Process map identifying Browser Host, Renderer, Core and Downloader process placement.
- Selected byte transport with Android lifecycle/backpressure/cancellation/death tests.
- Private-browsing persistence decision and asset repository/Player/Offline ownership decision.
- Approved retry/concurrency bounds and explicit manifest/HLS scope or deferral.
- Threat-to-test mapping, test implementation references, exact source SHA, environment/device, command, result and retained artifacts.
- Security review confirming no secrets or raw request metadata cross Core/logging boundaries.

JVM unit tests and mocks can establish pure schema/state-machine rules, but cannot replace Android evidence for the selected Binder/PFD or in-process transport lifecycle. No B2 test is marked PASS by this catalog alone.

**B2 gate interpretation — updated 2026-12-13:** Owner accepted all six decisions and the architecture. B2 is COMPLETE for architecture/specification. Implementation remains NOT STARTED. The approved same-process bounded pull-stream transport, private-session teardown, asset ownership, generic capability registry and HLS deferral must each receive their mapped implementation/runtime tests. Numeric resource/retry/concurrency limits must be measured before transfer implementation is finalized. B6 N4/N6/N9 gates remain mandatory.

### 14.6 B2 Owner acceptance and implementation evidence boundary

Owner acceptance of B2 architecture was recorded on 2026-12-13. This closes the architecture/specification gate, not implementation or runtime acceptance.

The following remain required evidence before the corresponding implementation can be accepted:
- Private-session teardown tests: identifiers, source context and history associations are removed; explicit user-confirmed output is retained as a normal download without private credentials/context.
- Same-process ByteSourceLease tests on Android: bounded reads, backpressure, cancellation, timeout, close, process lifecycle and leak behavior.
- Renderer isolation tests: no direct network, credential, Core registry or persistent-storage authority.
- Core registry tests: contract ID/version resolution, unsupported-version rejection, provider replacement, correlation, deadlines, cancellation, idempotency and sanitized errors.
- Downloader tests: finite retry behavior, measured retry/backoff/concurrency bounds, queue generation races, range/resume integrity, staging and atomic READY publication.
- Asset ownership tests: Downloader-owned media records, capability-protected Player read leases, Offline separation and retention behavior.
- HLS/manifest is out of initial scope; no acceptance test or support claim should be added unless separately approved.

These tests are NOT RUN by the act of Owner approval. B2 implementation may proceed from the accepted architecture subject to the relevant roadmap dependencies and the mandatory B6 N4/N6/N9 gates.


## 15. CI/CD Quality Gate Non-Downgrade Policy

มาตรฐาน CI/CD, Quality Gates, Test Suites, Security Checks และ Acceptance Criteria ที่ Owner อนุมัติแล้ว ถือเป็น baseline ที่ห้ามลดโดยพลการ

- ห้ามลด ลบ ปิด ข้าม ทำให้เป็น optional หรือผ่อนปรน Quality Gate, Test, Security Check, Coverage/Threshold หรือ Acceptance Criteria ที่ได้รับอนุมัติแล้ว หากยังไม่ได้รับ Owner approval ล่วงหน้าอย่างชัดเจน
- ห้ามเปลี่ยนเกณฑ์หรือวิธีตรวจเพียงเพื่อทำให้ CI/CD ผ่าน, ซ่อนผลล้มเหลว, ลดจำนวนกรณีทดสอบ หรือหลีกเลี่ยงการตรวจจับข้อบกพร่อง
- เมื่อ CI/CD ไม่ผ่าน ให้ตรวจสอบหลักฐานและแก้สาเหตุที่แท้จริงก่อน การแก้ test/tooling ที่ผิดพลาดทำได้ แต่ต้องรักษาความสามารถในการตรวจจับข้อผิดพลาดและไม่ลดระดับการคุ้มครองเดิม
- การเสนอให้ลดหรือยกเว้นมาตรฐานต้องมีเหตุผลอันสมควรและตรวจสอบได้ พร้อมระบุปัญหาที่ต้องแก้ ความจำเป็น เหตุผลที่ทางเลือกอื่นไม่เหมาะสม ขอบเขตที่ได้รับผลกระทบ ความเสี่ยง/ผลกระทบต่อคุณภาพและความปลอดภัย มาตรการชดเชย และระยะเวลาหรือเงื่อนไขสิ้นสุด หากเป็นข้อยกเว้นชั่วคราว
- ต้องได้รับ Owner approval ก่อนดำเนินการลดหรือยกเว้นทุกครั้ง การเสนอหรือการมีเหตุผลประกอบเพียงอย่างเดียวไม่ถือเป็นการอนุมัติ
- เมื่อได้รับอนุมัติ ต้องบันทึกการตัดสินใจ ขอบเขต เหตุผล ผู้อนุมัติ หลักฐาน มาตรการชดเชย และเงื่อนไขการคืนสู่ baseline ในเอกสารโครงการ พร้อมปรับ test/CI configuration อย่างตรวจสอบย้อนกลับได้
- การแก้ไขที่ทำให้การตรวจเข้มงวดขึ้นหรือแก้ false positive/ข้อผิดพลาดของเครื่องมือตรวจ โดยไม่ลดการคุ้มครองเดิม ไม่ถือเป็นการลดมาตรฐาน
- ห้ามตีความ CI PASS ว่าเป็น Product Acceptance; ทุก Phase และ Native Gate ยังคงต้องผ่าน Acceptance Criteria และมี evidence ตามข้อกำหนดของตนเอง


### 15.1 CI run-frequency and work-batching standard — Owner decision, 2026-12-20

**Objective:** Reduce the number of redundant CI runs while preserving 100% of the currently approved test, security, quality and acceptance requirements. This section changes execution cadence only; it does not change what must pass.

#### Mandatory operating rules

1. **Batch one coherent work unit.** Complete related source, test and configuration edits before pushing the validation commit whenever an intermediate run is not needed for diagnosis or risk control. Prefer one consolidated commit/push for one completed work unit instead of pushing every small intermediate edit.
2. **Do not weaken workflow triggers to save runs.** Keep existing CI workflow triggers, required checks, test selection, security checks, thresholds and acceptance criteria unchanged under this policy. Do not disable workflows, add broad path exclusions, skip jobs, or make checks optional as a run-count optimization.
3. **Run against the completed change.** The normal target is one CI validation cycle for the latest commit of a completed work unit. If a task spans multiple commits, batch the remaining related fixes and validate the final exact SHA; do not create a new commit for every small edit merely to obtain another run.
4. **Do not rerun unchanged failures.** When a test fails because of a code or test defect, inspect the evidence, fix the root cause, group related fixes, and push one consolidated correction. Do not repeatedly rerun the same failing SHA without a specific diagnostic reason.
5. **Retry only what failed when the failure is infrastructure-only.** For a confirmed transient runner, network, service or infrastructure failure, use the platform's failed-job retry capability where available instead of rerunning successful jobs. Preserve the original failed run and its logs as evidence.
6. **Avoid duplicate runs for the same inputs.** Before starting or requesting another run, check whether the same workflow has already completed for the exact commit SHA and equivalent workflow/configuration/dependency inputs. Reuse valid evidence instead of starting a duplicate run.
7. **Evidence is SHA-bound.** A PASS applies only to the exact source SHA, workflow revision, test scope and relevant dependency/configuration inputs that were tested. Do not transfer PASS between different commits, PR heads, workflow definitions or incompatible PR-stack bases.
8. **Final acceptance remains complete.** Before declaring a task, phase, PR or Native Gate ready for acceptance, all CI jobs and test suites required by its existing acceptance criteria must pass against the final compatible source state. Physical-device and other non-CI gates remain separately mandatory.
9. **Early runs remain allowed when justified.** Run earlier when needed to isolate a risky change, diagnose a failure, validate a toolchain/workflow change, protect shared branches, or obtain evidence required before proceeding. Run-count reduction must never delay a necessary safety or correctness check.
10. **Keep audit evidence.** Record the final SHA, workflow/run/job IDs and URLs, test scope, result, and any retry reason. Report the number of runs only as an efficiency metric; it is never a pass/fail criterion.

#### Required developer workflow

- Inspect existing CI results before starting another run.
- Finish and review the related change set.
- Commit/push the consolidated work unit once it is ready for validation.
- Allow the existing CI triggers and full configured checks to run.
- If it fails, classify the failure as code/test, infrastructure, or unknown before taking action.
- For code/test failures, fix the cause in a consolidated follow-up change and validate the new SHA.
- For infrastructure-only failures, retry only failed jobs when supported.
- At closeout, verify that every required check passed on the final compatible SHA and retain all separate device/acceptance gates.

**Explicit non-goals:** No test deletion, test-count reduction, coverage reduction, assertion weakening, timeout reduction, security-check bypass, acceptance waiver, workflow-trigger suppression, release-workflow modification, signing/keystore change, or release action is authorized by this policy.

This policy supplements and must be read together with §15 (CI/CD Quality Gate Non-Downgrade Policy), §16–§18 (single-device and native evidence requirements), and the task-specific acceptance criteria. If batching conflicts with a required diagnostic checkpoint, run the necessary check; correctness and evidence take priority over run-count reduction.

## 16. Single-device development and test execution constraint — 2026-12-13

The Owner has one Android phone with Termux and has no computer/laptop or second Android test device. Test planning and evidence collection must respect this fixed environment.

- On-device commands, diagnostics and runtime tests should be runnable from Termux where technically supported.
- Remote build/test workloads may use GitHub Actions; record exact commit SHA, workflow/run ID, toolchain, command, job result and logs.
- Tests requiring Android runtime or physical-device behavior must run on the available phone when feasible. Do not substitute a CI build, JVM test, emulator result or static inspection for required physical-device evidence.
- Do not assume desktop-only tools, desktop emulator access, a second device, or a computer for USB/ADB transfer.
- A remote-built executable/library is not considered delivered to the phone until an approved transfer mechanism is defined and the exact files are integrity-verified (for example, by recorded SHA-256). No artifact upload or distribution permission is implied by this constraint.
- Any binary/source artifact handling must independently satisfy provenance, license, notice and repository artifact policies. No public artifact publication is authorized by this section.
- When the required test cannot be executed with the available equipment or approved transfer path, mark it BLOCKED / NOT RUN, state the missing prerequisite and retain the gate as OPEN.
- The single-device limitation must never be used to lower or bypass approved CI/CD, security, regression, native runtime, or physical-device acceptance gates. Any proposed exception still requires prior Owner approval under §15.

This section changes test execution logistics only; it does not change acceptance criteria or classify unrun tests as passed.

## 17. Single-device test matrix and evidence rules — 2026-12-13

This matrix operationalizes §16 for Browser B3–B14 and Downloader B8–B14. It does not add exemptions, reduce coverage, change thresholds or replace any previously approved acceptance criterion.

### 17.1 Evidence classes
| Class | Environment | What it can establish | What it cannot establish by itself |
|---|---|---|---|
| S — Static | Source/config/repository inspection | Source structure, configuration, dependency/provenance review, static policy checks | Buildability or runtime behavior |
| C — CI / Host | GitHub Actions remote runner | Reproducible build, host/JVM tests, compile/link, static analysis and host-side automated tests | Android runtime, device lifecycle, physical rendering/network/storage behavior |
| T — Termux | Owner's Android phone running Termux | Supported local commands, device metadata, on-device diagnostics and local test execution | Behavior not exercised by the actual test or missing app integration |
| P — Physical runtime | RAIN app/process on the actual Android phone | Android integration, native loading, UI, rendering, network, storage, lifecycle and device-specific behavior | Behavior on other devices/Android versions not tested |

Every result must identify its evidence class. A result cannot be promoted from C or S to P without the required physical-device test.

### 17.2 Minimum evidence record
For each test or gate, retain:
- Test ID and acceptance criterion.
- Source commit SHA and repository branch/PR where applicable.
- Evidence class (S/C/T/P), exact device model/build/API/ABI for T/P.
- Toolchain and dependency versions; exact command or workflow/run/job ID.
- Exit/result status, logs, relevant output files and SHA-256 for retained artifacts.
- Known limitations, unexecuted cases and BLOCKED prerequisites.
- Reviewer/Owner decision where acceptance requires it.

### 17.3 Required device-test mapping
| Area | CI/host evidence | Termux/phone evidence | Physical runtime acceptance |
|---|---|---|---|
| INSEE / B3-N4 | Native build/link, symbols, ABI and harness compile | Device ABI/API and diagnostic invocation preparation | Actual JSAPI initialization/evaluation/teardown and required crash/root-cause probes |
| SINGTO / B3-N6 | Native build/link and static ELF/dependency checks | Device capability and approved test invocation | Android render/readback/PFD, lifecycle and output correctness |
| B4 Web Platform | Parser/DOM/CSS/scheduler/resource host tests and differential corpus | Supported diagnostics | Android integration and device-dependent APIs/input/text behavior |
| B5 Rendering | Deterministic layout/scene tests and image comparison | Capture/run supported diagnostics | Actual Android pixel/render/readback, Thai fonts, viewport, scrolling and input |
| B6 Production Rendering / Native Readiness | SINGTO production build/link, ABI/dependency/security, host and Emulator readback/PFD tests | Supported diagnostics only; no unapproved binary transfer | N4/N6/N9 physical runtime cases remain deferred to B14 |
| B7 Browser Host / Network | Protocol/parser/security and navigation lifecycle tests | Device network diagnostics | Real navigation, TLS, redirects, origin policy and process-isolation behavior |
| B8 Browser UI | Unit/build checks and supported UI automation | Device logs/capture preparation | Touch, keyboard, tabs, menus, settings, accessibility and Thai input |
| B9 Background Media Observation | Observation, provenance, source-handle and fail-closed tests | Device setup/diagnostics | Background-only detection must not interrupt browsing or enqueue downloads |
| B10 Candidate Review / Selection | Candidate aggregation, dedup, stale-handle, authorization and explicit-confirmation negative tests | Device setup/diagnostics | No task before explicit user confirmation |
| B11 Downloader Engine | Queue, direct transfer, range, retry, cancellation, staging, hash and corruption tests; HLS/manifest excluded | Device storage/network diagnostics | Real transfer, resume, process death, storage failure and validated output |
| B12 Player/Offline | Contract, lease, ownership, retention and repository tests | Device diagnostics | Playback, explicit save, retention/cleanup and lifecycle integration |
| B13–B14 | Full regression/security/fuzz/performance CI matrix | On-device stress/diagnostics | Required physical-device stability, security, performance and end-to-end product acceptance |

### 17.4 Native and artifact gates
- N4, N6 and N9 remain mandatory. CI native build/link/ELF PASS is not runtime PASS.
- A remote-built binary is not available for device acceptance until a separate transfer route is approved, provenance/license/notice requirements are met, and SHA-256 is verified on the receiving phone.
- No public/private artifact upload or distribution is authorized by this test matrix.
- If an artifact cannot lawfully or securely be transferred, the affected runtime test remains BLOCKED / NOT RUN. Do not substitute a host-only harness or lower the gate.
- Physical-device acceptance remains tied to the existing approved criteria; this section only specifies how evidence is collected and classified.

### 17.5 Non-downgrade enforcement
The single-device constraint is an execution limitation, not grounds to reduce CI/CD, security, regression, Native Gate or physical-device quality requirements. Any proposed exception must follow §15 and receive explicit Owner approval before implementation.

## 18. INSEE B3 Termux and native diagnostic artifact evidence requirements

The Owner's Termux inspection establishes the following environment facts at the time of inspection: Android API 36 / `arm64-v8a`; Clang 21.1.8 targeting `aarch64-unknown-linux-android24`; approximately 1.47 GiB available memory and 158 GB free storage; no SpiderMonkey JSAPI headers or `libmozjs` / `libmozglue` libraries under the Termux prefix; and no `mozjs` package result from the configured Termux repository. The existing harness therefore cannot be built or run locally in the inspected environment because its required JSAPI dependency is absent.

**Evidence and transfer requirements**
- A CI build/link PASS is not Android runtime evidence and does not close any physical-device Native Gate.
- Before any diagnostic artifact is uploaded or transferred, complete and record the exact pinned source/dependency/binary license and provenance inventory, applicable notices and permitted redistribution/access conditions.
- Artifact transfer requires separate explicit approval after that review. This record itself does not authorize public or private upload/distribution.
- The approved transfer, if any, must identify the exact RAIN source SHA, Mozilla revision, workflow/run ID, toolchain/ABI/API, artifact filenames and SHA-256 values. The phone must verify every transferred file against the manifest before execution.
- The diagnostic bundle must include only the harness executable and its exact matching runtime libraries needed for the test, plus the applicable notices and integrity manifest. No APK packaging or RAIN app integration is implied.
- Execute legacy and corrected probes as separate processes on the physical Android phone. Preserve device details, stage logs, exit codes and crash evidence. A corrected success alone does not confirm the historical SIGSEGV root cause unless the comparison and required diagnostic evidence support that conclusion.
- Until physical execution is completed, B3-INSEE runtime cases remain NOT RUN/BLOCKED, the SIGSEGV root cause remains OPEN, and N4/N9 remain OPEN.

Do not install tools or alter the pinned build/toolchain merely to work around the missing JSAPI dependency. Do not reduce existing quality, security, native or physical-device acceptance gates.

## 19. Mandatory onboarding and reference-app investigation gate

This gate applies to every new task, handover, resumed task and contributor before implementation or technical recommendations begin.

### 19.1 Project-document comprehension
- Read all 11 canonical project documents listed in `00_MASTER_INDEX.md` from the current `main` branch, in full.
- Record the exact `main` commit SHA and confirm the current task/resume point in `09_STATUS.md`.
- Identify the governing Owner decisions, relevant module ownership/contracts, roadmap dependencies, security/release constraints and acceptance criteria.
- Do not treat chat summaries, old branches, old PR descriptions or stale handoff files as substitutes for current canonical documents.

### 19.2 Required reference study by subsystem
- Select the primary archive according to ownership in `04_BROWSER.md §4`: `Firefox-Research-Full.zip` (`org.mozilla.firefox`) for Browser/Engine/Web Platform; `RAIN-Research-Full.zip` (`videoplayer.videodownloader.downloader`) for video/media detection, candidate selection, Downloader and Player.
- Inspect the other archive only when a concrete cross-module, Android/platform or handoff question requires it. State the question and why the additional archive is relevant; do not inspect or compare unrelated subsystems merely to satisfy a both-archives checklist.
- Never treat RAIN-Research WebView/BrowserActivity code as Browser engine, architecture, navigation, rendering or behavior evidence. It may be used only as incidental context for how the video-downloader app connects page/resource observations to its media workflow.
- Record the selected archive filename, available checksum/provenance, relevant paths/classes/methods, observed behavior, limitations and RAIN-specific decision. For any optional cross-reference, record its reason and boundary.
- If the assigned archive does not contain the relevant subsystem or does not expose enough evidence, record `NOT FOUND` / `NOT VERIFIED`; do not infer behavior.

### 19.3 Evidence limitations and prohibited conclusions
- The two supplied archives are APK/decompiled inspection material, not original source repositories, complete Kotlin/Gradle projects or complete original test suites.
- Static inspection does not prove runtime behavior, app behavior on current Android versions, or correctness of a proposed implementation.
- Study does not authorize copying decompiled code, product assets/branding, dependencies or native binaries. Existing provenance, license, dependency-closure, security and Owner-approval gates remain unchanged.
- Reference-app findings are comparative evidence only; the accepted RAIN architecture, Core boundaries, security policy and task acceptance criteria remain authoritative.

### 19.4 Task-start evidence checklist
A task may proceed to implementation only after its handoff/report records:
1. All 11 canonical documents read and understood.
2. Current `main` SHA and current status/resume point.
3. The Phase's assigned primary archive inspected, with checksum/provenance where available; any secondary archive inspection has a documented cross-module/platform reason, or is marked NOT APPLICABLE.
4. Relevant subsystem paths/classes from each archive and a comparison, or an explicit `NOT FOUND / NOT VERIFIED` explanation.
5. Applicable RAIN spec, constraints, acceptance criteria and unresolved decisions.
6. Any blocker that prevents the required inspection.

If a required archive or project document cannot be accessed, mark the dependent work `BLOCKED` and notify the Owner. This gate adds no new feature scope and does not reduce or replace any existing quality, security, native or physical-device acceptance criterion.


## 20. Owner-approved phase validation cadence and final physical-device acceptance — 2026-12-21

This section implements `02_DECISIONS.md §8.4`. It changes execution timing only; all existing test coverage, security controls, thresholds, Native Gates and Product Acceptance criteria remain mandatory.

### 20.1 Required work sequence for every Phase

1. Read canonical project documents and the Phase Spec; inspect the primary reference archive assigned to the Phase's subsystem in `04_BROWSER.md §4` / §25.3 before implementation. Inspect the other archive only for a documented, directly relevant cross-module/platform question; do not use it as a substitute reference for the assigned subsystem.
2. Complete the Phase implementation as a coherent work unit. Do not trigger CI for every small edit unless a specific diagnostic, security or correctness need justifies an early run.
3. Review the complete diff, interfaces, dependency boundaries, error handling, resource lifecycle, security and integration points.
4. Once implementation is complete, run the required validation set in a consolidated cycle: build, static analysis/lint, unit, integration, instrumentation and all other suites required by the Phase Spec/workflows.
5. Run Emulator validation in every Phase. Record emulator image/API/ABI/configuration, exact source SHA, commands/workflow/run/job IDs, logs, artifacts and per-criterion results.
6. If a test fails, classify root cause, batch related corrections and rerun necessary checks. Before phase closeout, all required checks must pass on the final compatible SHA.
7. Record physical-device-only cases as DEFERRED — FINAL INTEGRATED ACCEPTANCE, not PASS, with prerequisites, artifact/provenance needs and acceptance criteria.

### 20.2 Emulator requirements

- Emulator validation is mandatory for every Phase; CI build or JVM tests do not substitute for Emulator execution.
- Record system image, Android API, ABI, configuration, exact tested SHA, test suite/command, result and retained logs/artifacts.
- If required Emulator capability is unavailable, mark the case BLOCKED / NOT RUN; do not substitute another evidence class.
- Emulator PASS proves only the behavior exercised in that configuration. It does not prove physical GPU/driver behavior, device-specific process/resource behavior, actual hardware performance or other unexercised characteristics.

### 20.3 Physical-device testing is consolidated at the end

- Do not perform routine physical-device testing during individual Phases. Execute mandatory physical-device cases together after relevant implementations are integrated, during Final Integrated Acceptance (currently B14 for Browser + Downloader).
- Deferral is not waiver. Existing physical runtime, JNI/NDK, rendering/readback/PFD, lifecycle, network, storage, UI/touch, security, stability and performance criteria remain mandatory where applicable.
- N4, N6 and N9 remain OPEN / NOT RUN until their exact final integrated tests pass on the actual Android device with complete evidence. Emulator, CI/host and Termux results cannot be relabeled as physical-device evidence.
- Product Acceptance and Release remain blocked until required final physical-device tests, CI suites, Emulator regressions, security checks and Owner acceptance pass.
- If a critical safety/correctness dependency cannot responsibly proceed without earlier device evidence, stop that dependency and request an explicit Owner decision.

### 20.4 CI batching and closeout evidence

- Follow §15.1: batch related implementation and test changes; retain existing workflow triggers and full required checks; do not remove tests, reduce coverage, weaken assertions/thresholds, suppress workflows or change release workflows.
- Normal cadence is one complete validation cycle after each Phase implementation is ready, plus justified diagnostic reruns/corrections. Run count is an efficiency metric, never a pass criterion.
- Phase closeout evidence includes final source SHA, branch/PR, CI workflow/run/job IDs and URLs, test scope, Emulator configuration/results, artifact hashes where relevant, deferred physical test register, limitations and blockers.
- A Phase may be recorded as implementation-complete and phase-validation-passed only when required CI/test suites and Emulator checks pass. This does not imply final physical-device or Product Acceptance has passed.

### 20.5 Relationship to earlier evidence matrices

This Owner-approved cadence supersedes the execution timing in earlier per-Phase physical-device rows in §§16–18. Those rows remain catalogs of evidence types and mandatory physical test cases, but physical execution is deferred to Final Integrated Acceptance. No criterion is deleted or downgraded; historical results and historical pause records remain unchanged.


### 20.6 B3 Phase Validation evidence closeout — 2026-12-22

B3 Phase Validation Gate passed on exact main source commit `e5f8a2314ed30d357a2c24066eac6ff345db49df`. The evidence set is:

- Android Build: Run 50948357923 / Job 157281330964 — 68 unit tests, 15 Android instrumentation tests and Android 16 install/launch smoke passed.
- Renderer: Run 50948357736 / Job 157281329239 — 68 unit tests passed; 16 instrumentation passed and one diagnostics-flag-dependent test was skipped in the default build. The skipped diagnostic case passed in the SINGTO/N6 run.
- SINGTO/N6: Run 50948357906 / Job 157281330142 — 15 unit tests, 10 baseline instrumentation tests, 30 resize cycles and 30 delayed-render runs passed.
- INSEE: Run 50948357944 / Job 157281330559 — ARM64 and x86_64 SpiderMonkey builds, JNI/harness compilation, Android 16 Emulator legacy SIGSEGV negative control, corrected JSAPI runtime and provenance collection passed.
- Signed Release Verification: Run 50948357899 / Job 157281330451 — existing signed APK verification passed; no GitHub Release was published.

The physical N4/N6/N9 tests remain OPEN / NOT RUN and deferred to B14 Final Integrated Acceptance. N5 remains a separate B6 production SINGTO backend gate. The INSEE License/Provenance audit remains BLOCKED for app integration, APK packaging, binary transfer and redistribution; no license gate is waived by CI success.


### 20.7 B4 Web Platform Foundation Phase Validation closeout — 2026-12-23

**Decision: B4 PHASE VALIDATION PASS / CLOSED** on exact source/test commit `2877fe5b363edac9c91325bb0d19f207086b7baa`.

#### Requirement-to-evidence traceability

| B4 Support Profile v2 area | Implementation / test evidence | Result |
|---|---|---|
| HTML tokenizer and bounded tree construction | Kotlin tokenizer/tree-builder regression suite; malformed/incomplete input, raw-text/RCDATA, void/non-void and self-closing slash semantics; Android WebView differential fixtures | PASS for declared subset |
| DOM mutation, traversal and EventTarget | DOM unit suite; capture/at-target/bubble, propagation cancellation, listener mutation and lifecycle coverage; Android instrumentation | PASS |
| CSS parser, selectors and cascade | CSS comments, selector parsing, specificity, cascade, inheritance and unsupported-rule regression suite | PASS for declared subset |
| Task/microtask/timer scheduler | Ordering, nested microtasks, cancellation, bounded checkpoint and teardown tests | PASS |
| Window/Console and resource contracts | Façade contract tests; unsafe scheme, stale generation, malformed/oversized metadata and sensitive-header rejection tests | PASS |
| Android integration | Android 16 API 36 instrumentation, including 5 B4 instrumentation cases | PASS |
| App install/launch smoke | Android 16 Emulator smoke; `SMOKE_RESULT=PASS`, stable process for 30 seconds | PASS |
| Existing regression suite | 115 unit tests and 20 Android instrumentation tests | PASS |

#### Exact CI evidence

- Android Build Run [#2172 / 51095221264](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51095221264): job completed SUCCESS. Artifact inspection recorded 115/115 unit tests, 47/47 B4 unit tests, 20/20 Android instrumentation tests and 5/5 B4 instrumentation tests, with no failures/errors/skips.
- Signed Release Verification Run [#95 / 51095221331](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51095221331): signed APK build, signature and application identity/version checks passed. Release preparation/publication were skipped. The workflow's signed APK artifact remains restricted and was not downloaded or distributed.
- Environment: Android 16 Emulator, API 36; WebView differential provider `com.google.android.webview` version `133.0.6943.137`.
- Lint completed without failing the build and reported 33 warnings. The warnings remain recorded; this closeout does not waive or reduce lint policy and does not authorize unrelated cleanup.

#### Reference-study evidence and limitations

- Firefox archive SHA-256 `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`: decompiled GeckoView/runtime/session wrappers were inspected; the archive does not provide the complete native HTML parser/DOM source.
- RAIN-Research archive SHA-256 `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`: inspected browser code is Android WebView-based, not an independent HTML engine.
- Both are decompiled APK archives, not original Kotlin/Gradle projects or complete source/test repositories. Static inspection does not establish runtime behavior beyond the tested RAIN evidence. No decompiled code, assets, binaries or dependencies were copied.

#### Deferred and separate acceptance gates

- B5 owns layout, text shaping/font fallback, display-list generation and the rendering foundation; none is claimed complete by B4.
- B6 Production SINGTO acceptance remains separate; CPU rasterization remains prototype/test backend until that gate passes.
- INSEE License/Provenance remains BLOCKED for integration, packaging, binary transfer and redistribution; no JavaScript execution is enabled.
- N4/N6/N9 physical-device tests remain OPEN / NOT RUN and deferred to B14.
- B4 PASS does not imply full HTML-standard conformance, Firefox parity, website compatibility, production rendering, physical-device acceptance or Browser Product Acceptance.

This record satisfies the Phase Validation evidence requirement for B4 only.

### 20.8 B5 Layout & Rendering Foundation Phase Validation closeout — 2026-12-23

**Decision: B5 PHASE VALIDATION PASS / CLOSED** on exact source/test commit `acd5d92d47e05d2359808f357b2b9592e2441b86`.

#### B5 traceability matrix

| Area | Implementation and tests | Evidence | Result |
|---|---|---|---|
| Detached DOM snapshot and bounded input | `B5LayoutEngine.snapshotElement`, DOM metadata/node/text/depth tests | Android Build #2234 / 51238149926; B5 unit 26/26 | PASS |
| CSS bounds | 4,096 rules; 16,384 declarations; 256 selectors/rule; tests for each limit | Android Build #2234 / 51238149926 | PASS |
| Containing-block and box geometry | Block flow, content-box sizing, margins/padding/borders | Android Build #2234 / 51238149926 | PASS |
| Thai, combining and supplementary Unicode | Android StaticLayout and system font fallback | Android Build #2234; B5 instrumentation 6/6 | PASS |
| Scale, viewport and scroll | CSS-pixel layout converted by deviceScaleFactor to output pixels | Android Build #2234 / API 36 | PASS |
| Overflow visible/hidden | Descendant display-list clipping and text Canvas clipping | Android Build #2234 / API 36 | PASS |
| Display-list and frame bounds | Shared 256-command maximum; 32 MiB frame cap | Android Build #2234; codec tests | PASS |
| Renderer lifecycle and PFD ownership | Transfer, cancellation, process death, descriptor leak, resize and delayed release | SINGTO Run #179 / 51238149875 | PASS |
| App integration | Debug build, Android 16 install/launch smoke | Android Build #2234; stable PID 4866 for 30 seconds | PASS |

#### Exact CI evidence

- Android Build Run [#2234 / 51238149926](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149926): SUCCESS; 141/141 unit tests, 26/26 Android 16 instrumentation tests; B5 26/26 unit and 6/6 instrumentation.
- SINGTO CPU Rasterizer Run [#179 / 51238149875](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149875): SUCCESS; CPU rasterizer 10/10, codec 4/4, supervisor 1/1; baseline PFD/renderer instrumentation 10/10; resize 30 cycles PASS; delayed-release 30 runs PASS (30 FRAME_BUSY and 30 releases).
- Renderer B3 IPC Run [#122 / 51238149883](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149883): SUCCESS; regression verification only.
- Signed Release Verification Run [#149 / 51238150050](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238150050): SUCCESS; signed APK/signature/application identity/version checks passed. Release asset preparation and publication were skipped. The artifact was not downloaded or distributed.
- Android environment: API 36 Emulator; WebView provider `com.google.android.webview 133.0.6943.137`. Install/launch smoke `SMOKE_RESULT=PASS`, stable process PID 4866 for 30 seconds.
- Lint completed successfully with 35 warnings. They remain recorded; B5 closeout does not waive lint policy or authorize unrelated cleanup.

#### Limitations and separate gates

B5 does not establish full CSS/browser compatibility, Firefox parity, Production SINGTO, physical-device acceptance or Browser Product Acceptance. The CPU rasterizer remains a prototype/test backend until B6. Child-specific inline styling is not independently rendered by the initial flattened inline text subset. Physical N4/N6/N9 acceptance remains OPEN / NOT RUN until B14. INSEE License/Provenance remains independently BLOCKED and JavaScript execution remains disabled.

The detailed B6 Production Rendering & Native Readiness plan is recorded in [04_BROWSER.md §24.9](04_BROWSER.md). B6 is READY TO PLAN / NOT STARTED and must not begin before its entry decisions are approved.

 
## 21. Reverse Engineering study and implementation acceptance — all applicable Phases

### 21.1 Mandatory per-Phase study

Reference study is not limited to B1. Every applicable Phase B0–B14 must inspect the **primary archive assigned to its subsystem** before design decisions, revisit that reference during implementation when questions arise, and use available observable fixtures during validation. The assignment is Firefox for Browser/Engine/Web Platform and RAIN-Research for video/media detection, candidate selection, Downloader and Player. Inspect the other archive only for a documented, directly relevant cross-module/platform dependency; this is not a requirement to compare both apps in every Phase. Follow the per-Phase matrix in `04_BROWSER.md §25.3`.

For each Phase report, require:
1. archive identity/package/version and SHA-256 where available;
2. exact paths/classes/methods/resources/native symbols inspected in each archive;
3. component/ownership map and relevant state, data/control flow, lifecycle, errors/recovery and security behavior;
4. comparison with current RAIN specification and implementation;
5. observed facts separated from inference/hypothesis;
6. finding disposition (STUDY ONLY / REIMPLEMENT / CANDIDATE FOR REVIEW / REJECTED / APPROVED FOR USE);
7. evidence limitations and explicit NOT FOUND / NOT VERIFIED items;
8. resulting RAIN design/implementation decision and requirement-to-test traceability.

If the relevant archive is inaccessible or does not expose enough evidence, the dependent decision must be marked BLOCKED / NOT VERIFIED. Do not claim complete study based only on a general archive inventory or on findings from another Phase.

### 21.2 Acceptance gate

A Phase cannot close until its implementation and normal acceptance criteria pass **and** its required reference-study record is complete. Reference study does not replace implementation tests, differential fixtures, Emulator validation, physical-device gates, security review or performance gates. Static inspection cannot establish runtime correctness or compatibility.

### 21.3 Rework decision for previously completed Phases

A new reference finding does not automatically reopen a closed Phase. The report must identify the affected requirement, evidence, current RAIN path, impact and smallest corrective action. Classify the outcome as no change, documentation clarification, targeted rework, or architecture-level rework. If an earlier Phase must be reopened, preserve its original closeout and record the superseding decision, updated scope and new acceptance evidence. Obtain the Owner approval required by the existing change-control rules before changing architecture, Core contracts, dependencies, source reuse, security invariants or acceptance criteria.

### 21.4 No quality or legal downgrade

The Reverse Engineering method does not authorize source/dependency/asset/binary copying and does not relax license/provenance, security, performance, CI, Emulator, physical-device, Native Gate, signing or Release requirements. Do not lower budgets or remove tests to match a reference implementation. A reference pattern may be rejected where it conflicts with RAIN's approved constraints.
