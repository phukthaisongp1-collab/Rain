# RAIN Downloader — ข้อกำหนดและแผนพัฒนา

> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


## 1. เป้าหมาย

Downloader รับ Media Candidate จาก Browser, ให้ผู้ใช้เลือกและยืนยัน, จัดการงานผ่าน Queue กลาง, ดาวน์โหลดด้วย Engine ที่เหมาะสม, ตรวจสอบไฟล์ และส่งต่อไป Library / Player / Offline ตาม contracts

Downloader เป็น workstream ที่เชื่อมกับ Browser ตาม Roadmap B0–B14 โดยแบ่ง ownership ชัดเจน: B9 เป็นงาน Browser สำหรับ background media/resource observation และออก source capability; B10 เป็นงาน Downloader สำหรับ aggregation/deduplication, safe metadata inspection ผ่าน Browser provider และ user selection/confirmation; B11 เป็นงาน Downloader สำหรับ queue/transfer/staging/validation. เริ่ม implementation ตาม dependency และ Native Runtime Readiness gate เท่านั้น เอกสาร/โค้ด Downloader จาก legacy branch เป็น research/reference ไม่ใช่ production implementation ของ Greenfield module

## 2. ขอบเขต

- Direct Video
- HLS/M3U8 และ manifest child-resource enumeration: DEFERRED / OUT OF SCOPE สำหรับ B11 จนกว่า Owner จะอนุมัติ scope แยกต่างหาก
- Direct Audio และ DASH/MPD: future/deferred candidates เท่านั้น ไม่ใช่ implementation scope ที่ได้รับอนุมัติใน Roadmap ปัจจุบัน
- Queue กลาง, progress, pause, resume, retry, cancel, recovery
- Validation, integrity, storage และ Library integration
- Generic browser file/APK download ต้องแยกจาก media downloader

ไม่รวม DRM bypass, paywall/authentication/access-control bypass หรือการดึงข้อมูลที่ผู้ใช้ไม่มีสิทธิ์

## 3. Architecture

```text
Browser Candidate Event (Browser owns observation and source authorization)
  -> Downloader Candidate Aggregator / Deduplication
  -> User Selection + Confirmation
  -> Download Queue Manager
  -> Engine Registry
      -> Direct HTTP Engine
      -> HLS Engine
      -> Audio Engine (Phase 5)
      -> DASH Engine (หลัง feasibility gate)
  -> Staging / Validation / Integrity
  -> Library / Offline Player
```

- Browser เป็นเจ้าของ page/DOM/resource observation, provenance, source authorization, source freshness และ network access; Downloader ห้าม scan DOM, อ่าน Browser internals หรือสร้าง authenticated source request เอง
- Downloader เป็นเจ้าของ candidate aggregation/deduplication, candidate view model/selection state exposed to App UI, queue/task lifecycle, transfer, staging และ validation
- การ inspect/revalidate/open source ทำผ่าน Browser AuthorizedSourceProvider capability ผ่าน Core; Downloader ได้เฉพาะ safe metadata, opaque handles และ bounded byte lease ตาม contract
- Queue Manager เป็นเจ้าของ task lifecycle และ concurrency
- Engine adapter รับ task ID, selection, authorized context handle, staging target และ cancellation token
- Engine ส่ง progress/state กลับ Queue Manager; ไม่แก้ persistent state โดยตรง
- ใช้ repository/storage owner เดียว; ห้ามสร้าง queue/database คู่ขนาน
- ใช้ Android UIDT สำหรับ long-running user-initiated transfer เมื่อเข้าเงื่อนไข platform
- Global concurrency ค่าเริ่มต้น 2 เป็น proposal ต้อง benchmark/อนุมัติก่อน implementation

## 4. Candidate และข้อมูล

Candidate ต้องมี media kind, MIME/container, tab/page identity, source revision, provenance, title/filename, size/quality เมื่อทราบ, capability state และ fingerprint

Deduplicate ด้วย fingerprint + media kind + page provenance; เมื่อพบซ้ำให้อัปเดต metadata/lastSeen ไม่สร้างรายการใหม่ ห้ามตัด query parameters ที่จำเป็นต่อ resource identity

ไม่รับ arbitrary URL จาก script หรือ third-party origin โดยไม่มี validation/provenance

## 5. Authorized Request Context

- สร้างจาก active tab/page และ candidate ที่ผู้ใช้เลือกเท่านั้น
- ผูกกับ page origin, media origin, tab/session, candidate fingerprint และ expiry
- allowlist headers เท่านั้น; reject Host, Connection, Content-Length, Transfer-Encoding, Proxy-* และ hop-by-hop headers
- ห้ามใช้ credentials ข้าม origin หรือ redirect โดยไม่มี policy/authorization
- ห้ามเก็บ Cookie/Authorization/token ใน Core events, persistent logs, UI หรือ notifications
- Referer ใช้ได้เฉพาะกรณี HTTPS same-origin origin-root ตาม policy ที่อนุมัติ
- context ต้องมีอายุจำกัดและไม่ reuse ข้าม session/candidate

## 6. Transfer และ State

Direct ใช้ controlled HTTP client ที่รองรับ redirect, range/resume, cancellation และ staging file; รักษา generic DownloadManager path เดิม

HLS/M3U8 และ manifest child-resource enumeration ยังคง DEFERRED และ OUT OF SCOPE; ห้ามเพิ่ม playlist/variant/rendition/segment download implementation ใน B11 จากการพบ playback support หรือ legacy components ใน reference เพียงอย่างเดียว การนำกลับมาพิจารณาต้องมี Owner decision แยกต่างหาก

Queue states ขั้นต่ำ:
`QUEUED`, `SCHEDULED`, `RUNNING`, `PAUSING`, `PAUSED`, `WAITING_FOR_NETWORK`, `NEEDS_AUTHORIZATION`, `RETRY_WAIT`, `VERIFYING`, `PENDING_PLAYER_VALIDATION`, `READY`, `FAILED`, `FAILED_CORRUPTED`, `CANCELED`, `PAUSED_STORAGE`

State transitions ต้อง explicit, transactional, persisted และปฏิเสธ transition ที่ไม่ถูกต้อง Retry ต้องเป็น action ใหม่ที่ชัดเจน

## 7. Phase mapping ภายใต้ Roadmap B0–B14

รายละเอียด capability ของ Downloader ต้องถูกวางแผนและปิดงานภายใต้ B ที่เป็นเจ้าของตาม `04_BROWSER.md`; ตารางนี้เป็น mapping ไม่ใช่ Roadmap อีกชุดและไม่เปลี่ยนกฎวางแผนทีละ B

| Roadmap | Downloader responsibility | Gate |
|---|---|---|
| B1 | ศึกษา detection/extraction/selection/queue/transfer/storage/Player จาก RAIN-Research-Full.zip | Source inventory, traceable findings, unknowns และ reuse disposition |
| B2 | Candidate schema, provenance, authorized context, queue ownership, Core events/contracts | Architecture/security review; no feature-to-feature dependency |
| B9 | Consume Browser `MediaCandidateObservedV1` และตรวจ contract compatibility เท่านั้น; ไม่ทำ page/DOM/resource detection หรือ candidate aggregation ซ้ำ | Contract/provenance/stale-handle tests; Browser เป็นเจ้าของ observation และ source lifecycle |
| B10 | Downloader candidate aggregation/deduplication, safe metadata inspection ผ่าน Browser provider, candidate view model ที่ App UI ใช้ render selection panel, selection และ explicit confirmation; ไม่ scan DOM หรือสร้าง source request เอง | Selection/confirmation และ stale/authorization negative tests; ไม่มี queue task ก่อน user confirmation; HLS/manifest child enumeration ยังคง deferred |
| B11 | Direct transfer, queue, pause/resume/retry/cancel, background recovery, staging และ validation; ไม่รวม HLS/manifest child-resource enumeration | End-to-end transfer, lifecycle, integrity และ security tests |
| B12 | Validated file handoff ไป shared Player และ Offline | Playback/file validation, recovery และ contract tests |
| B13–B14 | Compatibility, security, performance และ integrated product acceptance | Matrix/evidence/device acceptance ตาม 10_QUALITY.md |

Direct Audio และ DASH/MPD ไม่ได้อนุมัติเป็น implementation scope โดยอัตโนมัติ; ต้องผ่าน feasibility, license, dependency, security และ B-level acceptance ก่อนเพิ่ม support.

## 8. Acceptance

- Candidate ถูกต้องและสัมพันธ์กับ active tab/session
- ไม่มี duplicate task สำหรับ fingerprint/selection เดียวกัน
- Pause/resume/retry/cancel ทำงานซ้ำได้อย่างปลอดภัย
- Redirect, SSRF/private IP, DNS rebinding, token leakage, path traversal, MIME spoof และ corrupt file ถูกทดสอบ
- ไฟล์ READY ต้องผ่าน content/container/integrity validation ไม่ใช่ดู MIME อย่างเดียว
- Browser online playback และ generic file/APK download ต้องไม่ regression
- Offline Player เปิดไฟล์ที่ผ่าน validation ได้จริง
- CI ต้องผูกกับ exact commit; device acceptance เป็น gate แยก

## 9. สถานะ

มี ARC-01, SPEC-01 ถึง SPEC-06 และ static research จาก legacy download project แล้ว แต่ Greenfield Downloader ยังไม่ถือว่า implement เสร็จ และต้อง reconcile contracts กับ Core ก่อนเริ่มงานจริง


## 10. Known legacy research findings (reference only)

Static inspection of the older reference application found a WebView-based candidate path, request metadata/cookie handling, persistent download records, HTTP Range/ETag behavior, HLS playlist/segment transfer and FFmpeg post-processing in at least one path. These findings describe the inspected legacy/reference code only; they do not prove that the Greenfield Downloader has those capabilities.

Legacy HLS parser limitations recorded in the source audit included unsupported `EXT-X-MAP BYTERANGE`, `EXT-X-BYTERANGE`, I-frame playlists, `SESSION-KEY`, `CONTENT-STEERING`, `DEFINE` and image streams. Re-test each against the current implementation before changing the support matrix.

DASH/MPD parsing and transfer were not established in the static legacy audit. Treat DASH as unsupported until the approved feasibility and end-to-end tests pass.

## 11. Source lineage

- Download repair roadmap / PR #99
- DEV-04 central queue research branch: `feature/DEV-04-central-download-queue-uidt-20261207`
- ARC-01 and SPEC-01..06 are historical phase specs; their approved scope must be reconciled with Greenfield Core contracts before implementation.

## 12. Clarification from B1 dual-reference study (2026-12-13)

The earlier static-research note that mentioned HLS playlist/segment transfer must be treated as provisional. Inspection of the supplied `RAIN-Research-Full.zip` established local `.m3u8` playback and HLS-related parser/SDK references, but did **not** independently establish a complete app-owned HLS segment downloader end-to-end. Therefore:

- Legacy HLS download capability: NOT VERIFIED end-to-end from the supplied archive.
- HLS support in the Greenfield Downloader: NOT IMPLEMENTED / NOT ACCEPTED unless separately implemented and tested against an approved subset.
- Do not infer HLS download capability from local playback support, parser references or third-party SDK classes.
- B10 HLS scope remains conditional on feasibility, licensing/provenance, security review and end-to-end tests.
- This correction does not change the existing prohibition on DRM, paywall, authentication or access-control bypass.



## 13. B2 queue-state reconciliation — proposal for review

This section reconciles §6 with the Browser architecture draft. It is a proposal, not an approved implementation contract.

### 13.1 Candidate lifecycle is not a queue state

A candidate is observed and bound to a page/navigation generation by Browser, then aggregated/deduplicated and presented for selection by Downloader; it may be selected, expired or invalidated. A queue task exists only after the user explicitly confirms a selection. Candidate expiry does not automatically cancel an already-created task; the task must independently revalidate its Browser-owned source capability before transfer or resume.

### 13.2 Proposed canonical durable queue states

| State | Meaning |
|---|---|
| QUEUED | User-confirmed task accepted and waiting for scheduling |
| WAITING_FOR_NETWORK | Network unavailable; retry after connectivity restoration and source revalidation |
| NEEDS_AUTHORIZATION | Browser-owned capability needs explicit revalidation/permission action; Downloader never collects or stores credentials |
| RUNNING | Active transfer attempt writing only to private staging |
| PAUSED | User-paused task |
| PAUSED_STORAGE | Storage space/access blocks safe progress |
| RETRY_WAIT | Transient failure with a retry deadline |
| RECOVERY_REQUIRED | Process death/restart left staging or attempt outcome uncertain |
| VERIFYING | Transfer complete; content/container/integrity checks are running |
| READY | Validation passed and an opaque validated asset identity was committed |
| FAILED | Terminal non-integrity failure pending explicit retry decision |
| FAILED_CORRUPTED | Validation failed; staging is not exposed and retry must use a clean generation |
| CANCELED | User/owner canceled; all active resources are closed |

### 13.3 Reconciliation of the previous state list

- PAUSING becomes transient PAUSE_REQUESTED; it is not persisted.
- SCHEDULED is omitted unless a separately approved scheduled-download feature is specified.
- PENDING_PLAYER_VALIDATION is removed from the queue lifecycle. Downloader READY means download integrity/container validation passed; Player codec/compatibility checks happen at playback time.
- RECOVERY_REQUIRED is added for crash/process-death reconciliation.
- PREPARING, PAUSE_REQUESTED and CANCEL_REQUESTED are transient operation markers, not durable task states.

### 13.4 Transition and persistence invariants

1. A task enters QUEUED only after explicit user confirmation.
2. Each attempt has a unique generation ID and private staging generation; stale callbacks are rejected.
3. Only a completed and closed transfer writer may move a task to VERIFYING.
4. READY and its opaque validated asset record are committed atomically after all required checks pass.
5. Resume always revalidates source freshness and Range/Content-Range/validator semantics. Never append when continuity is uncertain.
6. CANCELED, FAILED and FAILED_CORRUPTED never expose staging bytes as a valid asset.
7. Retry is an explicit action. Corrupt output requires a clean staging generation.
8. Queue repository is the single source of truth; engines report results and never mutate persistent state directly.

The transition diagram and detailed provider/asset boundary are in 04_BROWSER.md §§16.12–16.15. Exact retry/backoff limits, concurrency and process topology remain OPEN. HLS child-resource support remains conditional on separate feasibility and end-to-end acceptance.


## 14. Typed source errors and queue mapping — proposal for review

The canonical error taxonomy is in `04_BROWSER.md` §16.19. Downloader must map provider errors into queue behavior without leaking Browser internals:

| Error family | Queue behavior |
|---|---|
| Provider unavailable / replaced | Discard stale callback; bounded retry or FAILED according to provider recovery state |
| Expired / stale source | NEEDS_AUTHORIZATION; require Browser revalidation or fresh candidate selection |
| Permission / origin / destination denied | FAILED; no automatic retry or policy downgrade |
| Timeout / transient I/O / network loss | RETRY_WAIT or WAITING_FOR_NETWORK after closing the active lease |
| Range mismatch / source changed | RECOVERY_REQUIRED; never append uncertain bytes; clean restart or FAILED |
| Resource limit exceeded / unsupported operation | FAILED; do not relax limits automatically |
| User cancellation | PAUSED or CANCELED according to the explicit command; close lease and invalidate attempt |
| Integrity failure | FAILED_CORRUPTED; staging never becomes READY |
| Contract mismatch / invalid handle | Fail closed and record a redacted compatibility/security diagnostic |

Queue state transition remains repository-owned and transactional. An incoming provider error cannot override a newer pause/cancel command or a newer attempt generation. Retry disposition is bounded and does not create infinite retries. Browser permission prompts, if needed, remain Browser-owned; Downloader must not collect credentials.

## 15. B2 contract ownership and dependency coverage

The canonical cross-module matrix is in `04_BROWSER.md` §16.22. Downloader authority and ordering are:

| Responsibility | Downloader owns/provides | Consumes | Must not own or receive |
|---|---|---|---|
| Candidate aggregation | Deduplication, candidate list/view, safe display metadata and selection state | Browser `MediaCandidateObservedV1` through Core | Source URL, Browser cookies/session, raw headers or source authorization context |
| User confirmation | Selection and explicit confirmation action | App UI user intent | Automatic enqueue from observation/background detection |
| Queue repository | Task identity, durable states, attempt generation, idempotency, progress and recovery | User-confirmed selections and typed Browser results | Browser or Player/Offline databases |
| Transfer engine | Bounded byte consumption, private staging, range/resume checks and cancellation | Browser `AuthorizedSourceProviderV1` lease | Arbitrary authenticated HTTP construction or credential storage |
| Validation/storage | Staging integrity/container checks, atomic READY publication and opaque asset identity | Transfer completion and validation profile | Public raw filesystem path or unvalidated bytes as an asset |
| Asset access provider | Authorized read-only lease for validated assets | Player/Offline typed requests | Treating ValidatedAssetId as bearer authorization |

Required order: candidate event → aggregation/dedup → user opens panel → selection → explicit confirmation → durable QUEUED task → Browser source inspection/revalidation → byte lease → private staging → validation → atomic READY/asset publication → optional Player or explicit Offline handoff.

Queue state is repository-owned. Transfer engines report typed outcomes and never mutate persistent state directly. Browser remains the only network/source authority. Core is only the generic typed contract router. Owner approved the six B2 decisions on 2026-12-13; see `02_DECISIONS.md` §3.1 and `04_BROWSER.md` §16.24. Downloader owns downloaded media/task/staging/validation records. Browser Host and Downloader initially share the app process and use a bounded same-process pull stream; Renderer remains isolated. Retries are finite and bounded, with numeric values measured before transfer implementation. HLS/manifest enumeration is deferred from initial scope.

## 16. Owner-approved B2 decisions affecting Downloader

- Private-tab downloads are allowed only after explicit user selection/confirmation. The requested output file may remain as a normal download; private-session identifiers/source context/history associations are removed when the private session closes. No private cookies or credentials enter Downloader or Core.
- Downloader owns downloaded media, queue/task state, staging, validation and validated asset identity. Offline separately owns saved-page/content records; no Store module.
- Browser Host and Downloader initially share the app process. Byte access uses a bounded same-process pull stream; Renderer remains isolated.
- Retry is finite and bounded. Numeric retry/backoff/concurrency values require measurement; security/permission denials are not auto-retried.
- HLS/manifest child enumeration is deferred and excluded from initial scope.

## 17. Single-phone Downloader execution plan — 2026-12-13

Downloader implementation and acceptance must be executable with the Owner's Android phone + Termux environment, supported remote CI, and that same physical Android device. This section does not change Downloader ownership, Browser/Core contracts, B9–B11 scope, security rules or acceptance requirements.

### 17.1 Execution responsibilities
- Termux: repository operations, supported Kotlin/Gradle or native tooling, local scripts, device diagnostics, test-data preparation and inspection of generated output where supported.
- GitHub Actions: reproducible build, static analysis, JVM/unit/contract/state-machine tests, host-side integration tests and failure-injection tests that do not require Android runtime.
- Physical Android phone: Android service/process lifecycle, network transfer, storage permission/space behavior, cancellation, pause/resume, app/process death recovery, file validation and Player/Offline handoff runtime tests.
- CI evidence and physical-device evidence must be recorded separately with source SHA, environment, commands/workflow IDs, logs and test results.

### 17.2 Phase mapping
| Roadmap phase | Downloader work | Required evidence |
|---|---|---|
| B1–B2 | Research and architecture/contract specifications | Static source evidence, approved decisions and traceable contract/test catalog; no implementation PASS implied |
| B9 | Validate Downloader's consumer contract for Browser background observations; candidate aggregation remains out of scope until B10 | Contract/provenance/stale-handle tests; device evidence that Browser observation is background-only and does not enqueue |
| B10 | Implement Downloader-owned candidate aggregation/deduplication, safe metadata inspection through Browser provider, candidate panel, selection and explicit confirmation | State-machine/authorization negative tests; device evidence that no task is created before confirmation and Browser remains source/network authority |
| B11 | Durable direct-transfer queue, staging, resume/cancel, validation and asset publication; HLS/manifest child-resource enumeration remains deferred | CI queue/range/integrity/recovery tests plus real Android network/storage/lifecycle tests |
| B12 | Player/Offline capability handoff | Contract/authorization tests plus physical-device playback, explicit save, retention and teardown evidence |
| B13–B14 | Compatibility, security, performance and end-to-end acceptance | Complete CI matrix plus real-device end-to-end Browser-to-Downloader evidence |

### 17.3 Transfer and test-data constraints
- Use test URLs/content that the project is authorized to access; do not bypass DRM, paywalls, authentication or access controls.
- Do not copy Browser cookies, credentials, Authorization, Token, Referer or raw request headers into Downloader or Core for testing.
- Use bounded test files and record expected size/hash so transfer, resume and validation outcomes are independently checkable.
- Exercise cancellation, network loss, process death, storage exhaustion, stale source, range mismatch and corrupt content with deterministic CI fixtures where possible; Android-specific outcomes still require device tests.
- Test outputs must remain in controlled staging until validation passes. Only READY assets may be exposed through the approved capability lease.
- Do not use an unapproved CI artifact upload as a shortcut for native/device testing. Any binary transfer requires prior applicable approval, license/provenance closure and SHA-256 verification.

### 17.4 Blocked-test handling
If no approved way exists to execute a mandatory test on the phone, record BLOCKED / NOT RUN with the exact missing tool, artifact, permission or transfer prerequisite. Keep the relevant acceptance gate OPEN. A mocked transfer, JVM test, CI build or static code inspection cannot replace mandatory Android network/storage/lifecycle evidence.

## 18. B2 Downloader architecture closeout — 2026-12-13

**B2 Downloader architecture/specification: COMPLETE.** The Owner accepted all six integrated Browser + Downloader decisions recorded in `02_DECISIONS.md` §3.1 and `04_BROWSER.md` §16.24. Downloader's accepted responsibility boundary is summarized in §§15–16 above.

B2 deliverables accepted:
- Downloader owns candidate aggregation/deduplication, selection/confirmation state, queue/task persistence, transfer staging, validation and validated downloaded-asset identity.
- Browser remains the only authority for source authorization, origin/page context and network access; Downloader receives opaque handles and bounded byte leases, never raw credentials or arbitrary authenticated request authority.
- Queue creation requires explicit user confirmation; private-session context is torn down at private-session close while a user-requested output may remain as a normal download.
- Offline separately owns explicit saved-page/content records and the approximately 24-hour retention policy; there is no Store module.
- Browser Host + Downloader initially share the app process; Renderer remains isolated; byte access uses a bounded same-process pull stream.
- Retry is finite/bounded; numeric retry/backoff/concurrency limits are measured before transfer implementation; security/permission denials are not automatically retried.
- HLS/manifest child enumeration is deferred and excluded from initial scope.

**Implementation/runtime status: NOT STARTED / NOT PASSED.** This closeout does not authorize or claim Downloader source implementation, Browser-to-Downloader transport implementation, Android runtime tests, transfer/queue acceptance, or HLS support. Those activities belong to their mapped roadmap phases and must retain all existing quality/security gates. Numeric resource bounds remain engineering measurements, not unresolved Owner architecture decisions.

 
## 12. Reverse Engineering study requirement for Downloader

Downloader work must use the continuous comparative study method in `04_BROWSER.md §25`. For each Downloader Phase, inspect the relevant Firefox download architecture and the RAIN-Research implementation before design or changes. Required topics include download manager/service boundaries, queue/state persistence, candidate metadata, user confirmation, HTTP Range/ETag/resume behavior, pause/resume/retry/cancel, background lifecycle, staging, integrity validation, file ownership and failure recovery.

RAIN-Research is the primary application-level reference for candidate detection/selection and its Downloader workflow; Firefox is a comparative reference for download service/manager lifecycle and platform integration. A feature absent from either archive must be recorded NOT FOUND / NOT VERIFIED. Do not infer that Firefox playback-session delegates perform general media-resource extraction.

Every finding must include exact archive paths/classes/methods, observed behavior, limitations, comparison to this document, RAIN-specific decision, and test/acceptance impact. RAIN retains Downloader ownership of candidate aggregation, selection state, queue and transfer; Browser remains the source-observation provider; Core remains a thin contract hub. Do not copy decompiled code or weaken user confirmation, origin/security, file validation or protocol limits.
