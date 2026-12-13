# RAIN — Test Strategy และ Acceptance Criteria

## 1. Evidence rules

- ทุกผลทดสอบต้องระบุ exact commit SHA, workflow/run ID และ URL, test scope/command, result, environment/device และ artifact เมื่อมี
- ห้ามย้ายผล PASS จาก commit หนึ่งไปอ้างอีก commit
- Source inspection ไม่ใช่ runtime test; Build success ไม่ใช่ runtime success
- Emulator/instrumentation ไม่ใช่ physical-device acceptance
- CI pass ไม่ได้ยืนยัน website compatibility, product parity หรือ Owner acceptance
- ระบุ UNKNOWN / NOT RUN / NOT VERIFIED / BLOCKED แทนการเดา
- Prototype evidence ใช้ได้เฉพาะ prototype scope; ห้ามนำไปปิด production/product criteria
- ทุก Phase ต้องมี traceability: requirement → implementation → test case → evidence → acceptance decision

## 2. Core acceptance

- เพิ่ม/ถอด module ได้โดยไม่แก้ Core; Core ไม่ hard-code module list
- Feature-to-feature direct dependency ไม่มี
- Contracts/events มี version/type/provenance และ bounded payload
- Timeout, cancellation, backpressure และ failure isolation ผ่าน tests
- Sensitive headers/credentials ไม่อยู่ใน Core payload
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
- RAIN-Research-Full coverage: APK/DEX/native libraries/manifest, Browser engine/runtime และ Android integration, media detection/extraction, candidate metadata, selection panel, download queue/transfer/progress/pause/resume/retry/cancel, background work, storage/file handling, Player และ cross-component integration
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

N-gate PASS ต้องผูก exact source commit และ test environment; build-only pass ไม่ทดแทน runtime/render pass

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
- DOM construction, mutation, events และ lifecycle tests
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
- Player handoff only via Core contract; Browser must not directly depend on Player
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
- Produce a detailed B1 plan for both approved reference archives, with inventory, coverage matrix, traceable findings, source/license disposition, risks, tasks, dependencies, test strategy, acceptance criteria and required evidence.
- Explicitly record unresolved items and state that B1 has not started until B0 is accepted and closed.

B0 closeout is documentation/audit acceptance only. It does not authorize source import, implementation, dependency or native toolchain changes, PR merge/close, branch deletion, APK generation, signing/updater changes or release actions.

## 12. B1 dual-reference study evidence addendum (2026-12-13)

B1 research evidence is recorded in `04_BROWSER.md`. The following are the verified scope boundaries for acceptance:

- Both supplied ZIP archives passed CRC validation; byte sizes, entry counts and SHA-256 values are recorded in `09_STATUS.md` and `04_BROWSER.md`.
- Static source tracing identified Firefox browser state/engine adapter/download/permission/media-session paths and RAIN sample WebView/tab/resource/candidate/selection/download/player paths.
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


## 15. B3 Engine & Android Runtime Foundation — Test and Evidence Plan

The detailed B3 scope and requirements are defined in 04_BROWSER.md §17. These test IDs are mandatory acceptance checks for B3 implementation. Listing an ID does not mean the test exists or has passed. Every result must identify the exact tested commit, command, workflow/run URL, environment/device, result and retained artifact.

### 15.1 Native provenance and reproducibility

| Test ID | Area | Minimum assertion | Evidence |
|---|---|---|---|
| B3-NATIVE-001 | Baseline pinning | Exact base/head SHA, toolchain, NDK/CMake/compiler, ABI, SDK and device/emulator are recorded | Baseline manifest |
| B3-NATIVE-002 | Dependency provenance | Native headers/libraries, source revision, license/notices and transitive dependencies are traceable; unapproved candidates are not linked into app artifacts | Dependency/provenance report |
| B3-NATIVE-003 | Reproducible build/link | INSEE and SINGTO harnesses build/link from documented commands on declared ARM64 environment | CI logs, artifact hashes, linker inputs |
| B3-NATIVE-004 | ABI/symbol closure | No missing symbols, unexpected ABI, duplicate native runtime or undeclared native library load | Linker/load report |

### 15.2 INSEE runtime

| Test ID | Area | Minimum assertion | Evidence |
|---|---|---|---|
| B3-INSEE-001 | Owner thread | Runtime/context/global/realm operations execute only on the dedicated owner thread | Thread assertions and instrumentation log |
| B3-INSEE-002 | Initialization | Runtime initialization succeeds or the known failure is deterministically reproduced; no silent fallback | Android runtime log |
| B3-INSEE-003 | Global/Realm lifecycle | Create/use/destroy lifecycle is ordered, same-thread and repeatable | Lifecycle trace |
| B3-INSEE-004 | Evaluate smoke | Fixed local script returns the expected deterministic result without network or browser APIs | Script/result artifact |
| B3-INSEE-005 | Exception/cancel/timeout | Script exception, interruption, cancellation and timeout produce bounded sanitized outcomes | Unit + Android tests |
| B3-INSEE-006 | Shutdown/late callback | Repeated shutdown is safe; no callback from a closed runtime or stale generation is delivered | Android lifecycle test |
| B3-INSEE-007 | Crash diagnosis | Global/Realm SIGSEGV has a minimal reproducer, symbolized stack and root-cause report; unresolved cause blocks B3 runtime acceptance | Crash artifact and diagnosis |

### 15.3 SINGTO Android smoke

| Test ID | Area | Minimum assertion | Evidence |
|---|---|---|---|
| B3-SINGTO-001 | Backend provenance | Backend revision, license/notices, generated code, dependency closure and feature configuration are recorded | Provenance manifest |
| B3-SINGTO-002 | Android initialization | Declared backend initializes on the target ARM64 Android environment and shuts down cleanly using a deterministic synthetic scene | Device log and smoke result |
| B3-SINGTO-003 | Capability boundary | Unsupported surface/configuration is reported explicitly; no implicit fallback is represented as native backend success | Capability report |

B3-SINGTO smoke is not N6. Pixel correctness, full frame readback, viewport resize and end-to-end PFD transport remain B6 N6 acceptance.

### 15.4 Renderer process and IPC

| Test ID | Area | Minimum assertion | Evidence |
|---|---|---|---|
| B3-IPC-001 | Process isolation | Renderer is in a separate process and lacks direct network, credentials, Core registry and persistent-storage authority | Android manifest/process inspection and instrumentation |
| B3-IPC-002 | Protocol handshake | Compatible major/minor versions negotiate; unsupported major versions fail closed | Unit + Android tests |
| B3-IPC-003 | Identity/generation | Wrong session, stale renderer generation and stale request correlation are rejected | Unit + Android tests |
| B3-IPC-004 | Sequence/replay | Duplicate, replayed or out-of-order sequence values are rejected | Protocol tests |
| B3-IPC-005 | Payload bounds | Oversized/malformed messages are rejected before allocation/work exceeds configured limits | Boundary/fuzz tests |
| B3-IPC-006 | Cancellation/deadline | Cancellation is idempotent; expired work cannot publish late success | Unit + Android tests |
| B3-IPC-007 | Backpressure | Outstanding requests, callbacks and frame queues remain within documented bounds under a slow/disconnected consumer | Stress instrumentation |
| B3-IPC-008 | Binder/process death | Host survives Renderer death; old callbacks are rejected; restart is bounded and receives a new generation | Android instrumentation |
| B3-IPC-009 | Descriptor lifecycle | Read/write failure, cancellation, consumer/provider death and repeated close release each descriptor/stream exactly once | Android leak/lifecycle test |
| B3-IPC-010 | Secret exclusion | URL secrets, Cookie, Authorization, Token, Referer and raw headers do not enter Core, IPC diagnostics or ordinary logs | Sentinel scan/security test |

### 15.5 B3 acceptance evidence bundle

A B3 evidence bundle must contain:
- Exact repository, branch, base SHA and tested head SHA.
- Toolchain, NDK/CMake/compiler, ABI, SDK levels and named Android device/emulator environment.
- Native source/library provenance, license/notices, generated-code and dependency-closure report.
- Reproducible commands and exact workflow/run URLs for build, link, runtime, unit and instrumentation tests.
- Machine-readable test result summary mapped to every B3 test ID, including PASS/FAIL/NOT RUN/BLOCKED.
- Symbolized native crash logs and root-cause report for the prior INSEE Global/Realm SIGSEGV.
- Renderer process declaration, IPC protocol version, configured message/queue/resource bounds and lifecycle/leak artifacts.
- Explicit statement that B3 smoke does not close B6 N4/N6/N9 and does not establish production Browser compatibility.

**Acceptance rule:** B3 cannot be marked COMPLETE while a required B3 runtime, process-isolation or Android lifecycle test is BLOCKED/NOT RUN. N4, N6 and N9 remain independent mandatory B6 gates; a B3 PASS never substitutes for them.


### 15.6 INSEE diagnostic implementation trace — 2026-12-13

| Test ID | Implementation | Execution state | Acceptance evidence still required |
|---|---|---|---|
| B3-NATIVE-001 | Workflow pins Mozilla revision, NDK r30, Rust and Clang; device metadata runner added | PARTIAL | Exact successful build SHA plus physical device manifest |
| B3-NATIVE-002 | Standalone JS build uses --without-intl-api; no native binary is published | OPEN | Complete source/license/notice and transitive dependency closure |
| B3-NATIVE-003 | ARM64 harness build workflow added | PENDING | Successful workflow run and exact artifact hashes |
| B3-NATIVE-004 | ELF and dynamic-section metadata emitted after compile | PENDING | Successful link/load report and symbol closure |
| B3-INSEE-001 | Dedicated owner thread implemented; JS_Init precedes thread creation; context/global/realm lifecycle stays on owner thread | NOT RUN | Android runtime thread trace |
| B3-INSEE-002 | Stage markers around JS_Init, context, self-hosted initialization, global, realm and shutdown | NOT RUN | Physical Android ARM64 runtime logs |
| B3-INSEE-003 | Legacy and corrected global/realm sequences implemented as separate-process probes | NOT RUN | Device comparison and repeatability |
| B3-INSEE-004 | Fixed local 40 + 2 script implemented | NOT RUN | Corrected sequence evaluates to true on Android |
| B3-INSEE-007 | API-contract omission identified in pinned source; diagnostic negative control added | OPEN | Reproduced SIGSEGV, symbolized stack, corrected run and root-cause confirmation |

The exact pinned API contract requires JS::InitSelfHostedCode(cx) exactly once per runtime/context before the first JS_NewGlobalObject. The previous feasibility harness omitted this call. This establishes a real API-contract defect, but the causal link to the previously observed SIGSEGV remains a hypothesis until the negative-control and corrected probes are executed on Android ARM64.

The public CI workflow intentionally does not upload native binaries or shared libraries. A compile-only workflow result is not Android runtime evidence and cannot close N4/N9.


### 15.7 INSEE provenance collector trace — 2026-12-13

| Evidence item | Implementation | Validation state |
|---|---|---|
| Exact Mozilla revision/tree | `git rev-parse` and `git ls-tree` at pinned revision | Implemented; CI pending |
| Mozilla license disclosure | `./mach licenses` from configured checkout | Implemented; CI pending |
| CycloneDX SBOM | `./mach sbom --strict` | Implemented; CI pending |
| NDK license/notice inventory | SHA-256 of NDK files named LICENSE/NOTICE/COPYRIGHT | Implemented; CI pending; completeness not yet assessed |
| libc++ runtime identity | SHA-256 of exact NDK r30 `libc++_shared.so` | Implemented; CI pending |
| ELF dependencies | `llvm-readelf -h/-d` for executable and matching libraries | Implemented; CI pending |
| Evidence retention | Compact summary only; detailed reports stay in ephemeral runner | Not sufficient for final license clearance |

The collector is not evidence of its own successful execution. The latest PR #112 workflow run `49039048185` is queued at head `d2c5099f83d5182c8761bdae366b22b554588a41`. B3-NATIVE-002 remains OPEN until output is reviewed, notice coverage is complete, and detailed evidence has an approved retention path. No binary upload or transfer is enabled.



### 15.8 First INSEE provenance run and follow-up

Run #49039048185 at RAIN commit `d2c5099f83d5182c8761bdae366b22b554588a41` completed successfully. The configured Mozilla product SBOM contained 163 components and the license disclosure contained 4 configured notices. The command output separately identified 469 build/test/tooling crates for a build-tooling SBOM; those are not covered by the product SBOM. The output also included free-text "Unicode" license values requiring manual review.

The collector was extended at head `aaef738c77485317a650bf4389c144fcd2bf9a20` to generate the separate build-tooling SBOM, count components lacking license declarations and report ELF NEEDED dependencies. Run #49045664339 is queued; these additions remain NOT RUN until that run completes.

B3-NATIVE-002 remains PARTIAL/BLOCKED until product and build-tooling SBOMs, source mapping, notices, free-text/unknown entries and exact runtime dependencies are reviewed and retained through an approved route. A successful evidence-generation step alone is not legal clearance.
