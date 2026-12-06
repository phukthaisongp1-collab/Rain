# ARC-01 — Download System Architecture Blueprint

**Project:** RAIN Browser  
**Date:** 2026-12-06  
**Status:** `APPROVED`  
**Architecture baseline:** `main` at `e75e82a570e8817ed6121543e354e56bc1ec9eee`  
**Roadmap:** `docs/RAIN_BROWSER_MASTER_PLAN.md` (PR #99)  
**Scope:** Download System Repair Roadmap — Phases 1–6

> เอกสารนี้เป็น Architecture Proposal เพื่อให้ CEO ตรวจสอบและอนุมัติ ยังไม่ใช่คำสั่ง implementation ห้ามแก้ Source Code, Manifest, dependency, database schema หรือ workflow จนกว่า ARC-01 และ Technical Specification ของ Phase ที่เกี่ยวข้องจะได้รับอนุมัติ

## 1. เป้าหมาย

จัดสถาปัตยกรรมระบบดาวน์โหลดให้เส้นทางจากการตรวจพบสื่อไปจนถึงไฟล์ออฟไลน์มีเจ้าของสถานะเดียวกัน ตรวจสอบย้อนหลังได้ และไม่ทำลาย Browser Core, Website Online Playback, HLS Engine ที่มีอยู่, Video Library หรือ Offline Player

เป้าหมายความสามารถ:
- Direct Video / Audio ที่ได้รับอนุญาต
- HLS/M3U8 โดยนำ Engine เดิมกลับมาใช้และปรับปรุง
- DASH/MPD หลังผ่าน feasibility และ compatibility gate
- User media/quality/rendition selection
- Queue กลาง, lifecycle, progress, pause/resume/retry/cancel
- Background transfer และ recovery ตาม API ของ Android ที่รองรับ
- Integrity validation, Library และ Offline Player integration

## 2. ขอบเขตและข้อห้าม

### 2.1 In scope
- Detection → Candidate Aggregation → User Selection → Queue → Engine → Validation → Library/Player
- Request metadata และ authorized session context
- Persistent task state, retry/recovery และ background scheduling
- Direct, HLS, Audio, DASH capability matrix และ automated tests

### 2.2 Hard boundaries
- ห้าม bypass DRM, SAMPLE-AES/DRM key systems, Paywall, Authentication, Access Control หรือข้อจำกัดของเจ้าของเว็บไซต์
- ห้ามนำ Cookie, Authorization, token หรือ signed URL ไปใช้ข้าม Origin โดยไม่มีการอนุญาตที่ชัดเจน
- ห้ามเก็บ secret เต็มค่าใน log, analytics, crash report หรือ UI
- ห้ามลด URL, DNS/IP, redirect, file path, container หรือ integrity validation
- ห้ามปิด Website Online Playback หรือแทนที่/ลบ Offline Player
- Browser generic file/APK download path ไม่อยู่ในขอบเขตการเปลี่ยนแปลงนี้
- ไม่คัดลอก source/assets/branding จาก Reference App

## 3. Source Baseline และหลักฐาน

### 3.1 Source ที่ยืนยันจาก Repository
| ส่วน | สิ่งที่มีอยู่ | ข้อจำกัดที่ต้องแก้ |
|---|---|---|
| Detection | `VideoDetectionPipeline` 8 strategies และ `DefaultVideoDetectionStrategies` | listener ปัจจุบันผูกกับ playback handoff; ยังไม่มี download candidate contract กลาง |
| MainActivity | manual scan แสดง MP4/WebM และ HLS registry | direct scan จำกัด MP4/WebM; URL แสดงตรงในตัวเลือก; selection paths แยกกัน |
| Direct | `VideoDownloadCoordinator` ใช้ Android DownloadManager | ไม่ส่ง WebView Cookie/Session/Request Context; lifecycle บางอย่างควบคุมได้จำกัด |
| HLS | `HlsPlaylistParser`, `HlsHttpClient`, `HlsSegmentDownloader`, `HlsPackageDownloader`, `HlsDownloadService` | มี parser/engine แล้ว; variant selection และ rendition mapping ใน user flow ยังไม่สมบูรณ์; service ใช้ dataSync FGS |
| Persistence | `VideoRepository`, `Storage`, `VideoRecord` | แยก DownloadManager ID กับ HLS state; ยังไม่มี queue owner เดียว |
| Library/Player | `VideoLibraryActivity`, `VideoPlayerActivity`, Media3/MediaPlayer engines | ต้องรักษา existing validation และ Player-ready gate |
| Security | `VideoSourceValidator`, `SafeMediaRequestHeaders`, `ManagedVideoPathPolicy`, container/package validators | sensitive URL/query handling ต้องออกแบบร่วมกับ authorized context; ห้ามถอด policy |

### 3.2 Evidence caveats
- RAIN source audit และ repository baseline เป็น static inspection; ไม่ใช่ real-device runtime proof
- RES-03A–F ของ Reference App เป็น static research และรอ owner acceptance; ห้ามอ้างว่า feature ทุกอย่างได้รับการยืนยัน runtime
- RES-05 ยังไม่ปิดทั้งหมด; runtime unknowns และ acceptance mapping ต้องคงสถานะเปิด
- ไม่ถือว่า DASH engine มีอยู่แล้ว: ยังไม่พบ MPD parser/download engine ใน RAIN
- Reference App static evidence ไม่ใช่ข้อกำหนดให้คัดลอก implementation

## 4. Target Architecture

```text
WebView / Browser Tab
   |  HTML5, network observation, request metadata, HLS registry
   v
Media Detection Adapters
   |  independent from playback callback
   v
Media Candidate Aggregator
   |-- normalize + classify + provenance
   |-- deduplicate + stale/expired checks
   |-- URL / MIME / origin security checks
   v
User Selection UI
   |-- media / quality / rendition selection
   |-- explicit authorization confirmation
   v
Download Queue Manager  <----> Persistent Download Repository
   |-- state machine / concurrency / retry / recovery
   |-- scheduler / notification actions
   v
Download Engine Registry
   |-- Direct HTTP Engine (video/audio)
   |-- Existing HLS Engine Adapter
   |-- Audio specialization (Phase 5)
   |-- DASH Engine (Phase 5, feasibility-gated)
   v
Transfer Output (.part / package staging)
   v
Integrity + Container + Package Validation
   v
VideoRepository / Library
   v
Existing Offline Player (Player-ready validation remains separate)
```

### 4.1 Component responsibilities
| Component | Responsibility | Must not own |
|---|---|---|
| Detection Adapters | Observe eligible media and return source evidence | Queue state, download execution, player success |
| Candidate Aggregator | Normalize, classify, deduplicate, attach safe provenance | Persist raw credentials |
| Selection UI | Let user select stream/quality/tracks and confirm rights | Guess unsupported quality or bypass protection |
| Queue Manager | Own task lifecycle, concurrency, retries, pause/cancel and scheduling | Protocol-specific parsing |
| Persistent Repository | Store task state, safe metadata, progress, validators and file references | Plaintext secrets |
| Engine Registry | Select engine by validated media kind | UI state or policy exceptions |
| Direct Engine | HTTP transfer, redirect policy, range/resume and staging | Generic browser/APK downloads |
| HLS Adapter/Engine | Reuse existing HLS parser/client/segment/package components | Reimplement entire HLS stack |
| DASH Engine | Parse only approved MPD subset and transfer segments | DRM/license handling |
| Validator | Verify bytes, container/package graph, checksum and managed paths | Mark Player READY without player evidence |
| Background Scheduler | Execute user-initiated work and restore persisted queue | Create unrequested downloads |
| Library/Player | Present verified local media and play it | Mark transfer complete before validation |

## 5. Core contracts (logical; names are proposals)

### 5.1 MediaCandidate
Required logical fields:
- `candidateId`: stable opaque ID
- `tabId`, `pageOrigin`, `pageUrlReference`: provenance; no secrets in diagnostic strings
- `sourceKind`: `DIRECT_VIDEO`, `DIRECT_AUDIO`, `HLS_MASTER`, `HLS_MEDIA`, `DASH_MANIFEST`, `UNSUPPORTED_BLOB`
- `mediaUrlHandle`: in-memory URL handle; raw URL is not a UI label
- `mimeType`, `container`, `codec`, `duration`, `sizeEstimate`, `dimensions`: nullable metadata
- `requestContextHandle`: optional ephemeral context handle
- `provenance`, `observedAt`, `expiresAt`, `capabilityStatus`

Candidate identity must use normalized origin/path plus a non-reversible digest of sensitive query material where needed. Do not strip query parameters before making a request; query strings may be part of the resource identity. Do not display full signed URLs.

### 5.2 AuthorizedRequestContext
- Construct only from an active, user-visible WebView session and the exact media target.
- Cookie values may be obtained for that target URL from WebView CookieManager only after the approved authorization flow.
- Request headers are allowlisted and validated; no arbitrary header pass-through.
- Context is in-memory and short-lived; it is bound to the source origin, media origin, tab/session and expiry.
- On every redirect, revalidate destination. Strip Cookie, Authorization, Referer and other origin-bound headers when origin changes. Never downgrade HTTPS to HTTP.
- Do not persist raw Cookie/Authorization/token/signed query values. If process death removes the ephemeral context, transition task to `NEEDS_AUTHORIZATION` and require fresh user action/re-detection.
- User confirmation of download rights does not authorize sharing credentials with a different origin.

### 5.3 DownloadTask
Logical fields:
- task ID, candidate fingerprint, media kind, selected variant/renditions
- state, created/updated timestamps, progress bytes, expected bytes
- engine key, retry count, last safe error code
- safe source reference, file staging/final reference
- ETag/Last-Modified/Range capability where safe
- authorization-required flag; never store plaintext credentials

## 6. Task State Machine

Target logical lifecycle:

```text
DETECTED -> AWAITING_SELECTION -> QUEUED -> SCHEDULED -> RUNNING
                                               |           |
                                               |           +--> VERIFYING
                                               |                    |
                                               |                    +--> PENDING_PLAYER_VALIDATION
                                               |                    |             |
                                               |                    |             +--> READY
                                               |                    +--> FAILED_CORRUPTED
                                               |
                                               +--> PAUSED / WAITING_FOR_NETWORK
                                               +--> NEEDS_AUTHORIZATION
                                               +--> FAILED
RUNNING -> PAUSING -> PAUSED
RUNNING -> CANCELING -> CANCELED
FAILED / PAUSED / NEEDS_AUTHORIZATION -> RETRYABLE only after explicit policy/user action
```

Rules:
1. `READY` means transfer + integrity/container/package validation passed; for HLS, existing shared Player validation remains a separate gate before final READY.
2. A detected candidate is never a DownloadTask until the user selects it.
3. Retry must not append incompatible bytes. Validate ETag/Last-Modified/Range before resume; otherwise restart safely from byte zero.
4. Cancellation must be idempotent and clean only RAIN-managed staging files.
5. Process death must not create a false Completed/READY state.
6. A task requiring expired credentials becomes `NEEDS_AUTHORIZATION`, not a security bypass.

## 7. Transfer and Storage Strategy

### 7.1 Direct HTTP
- Recommended transport: existing OkHttp dependency, wrapped in a controlled Direct Engine with manual redirect handling and explicit cancellation.
- Keep `VideoDownloadCoordinator` as compatibility/facade boundary unless a later approved spec proves a rename necessary.
- Keep the browser's generic DownloadManager file/APK path unchanged.
- Existing DownloadManager video requests created by older installed versions must be reconciled through a legacy adapter until completed/canceled; do not orphan existing request IDs.
- New Direct Engine writes to RAIN-managed staging files, fsyncs/validates, then atomically promotes to final managed path.
- Range resume only when server response and validators prove continuity. Handle 200 vs 206 vs 416 explicitly.
- Never trust filename, MIME, Content-Length or redirect without validation.

### 7.2 HLS
- Reuse existing `HlsPlaylistParser`, `HlsHttpClient`, `HlsPlaylistFetcher`, `HlsSegmentDownloader`, `HlsPackageDownloader`, `HlsPackageValidator`, `HlsDownloadService` and existing recovery metadata.
- Introduce selection input so the package engine receives only the chosen variant and associated selected renditions.
- Keep package staging and existing Player validation gate.
- Unsupported playlist features fail closed with a specific reason; do not silently skip tags that change segment interpretation.

### 7.3 Audio and DASH
- Audio uses Direct Engine where byte-stream semantics match; Phase 5 adds audio-specific MIME/container validation, metadata and Library/Player behavior.
- DASH is a new engine only after the Phase 5 feasibility gate. Start with a bounded, documented MPD subset; no DRM/license requests or protected representations.
- DASH mux/remux is allowed only for permitted unencrypted streams and after dependency/license review.

## 8. Background Execution Decision Proposal

### 8.1 Recommended direction
Use **JobScheduler User-Initiated Data Transfer (UIDT)** as the primary carrier for explicit user-started long downloads on the current app baseline (`minSdk=36`, `targetSdk=36`). The app currently has an HLS `dataSync` foreground service. Keep it only as a transitional engine host during the approved HLS migration; do not expand it as the permanent queue scheduler.

Reasons:
- Android documents UIDT for long user-initiated transfers such as downloading a file.
- UIDT starts promptly, requires a user-visible notification, and is exempt from ordinary job quotas.
- Android 15+ applies a six-hour-per-24-hour budget to `dataSync` foreground services and requires prompt `onTimeout(int,int)` shutdown.
- Android 16 applies job runtime quota behavior to jobs running concurrently with foreground services; UIDT is the documented alternative for user-requested data transfers.
- Current `HlsDownloadService` uses `FOREGROUND_SERVICE_TYPE_DATA_SYNC`; timeout behavior is therefore a required risk item until migration.

### 8.2 Runtime rules
- Schedule UIDT only as a consequence of an explicit user action while the app is visible/eligible.
- Post an ongoing notification with pause/cancel/open-library actions; system Stop must be treated as immediate process termination, not a reliable callback.
- Persist state and segment/byte checkpoints frequently enough that recovery does not depend on `onStopJob()`.
- On system stop, save safe state and allow system rescheduling where allowed; on user Stop, do not silently recreate the user's stopped job.
- On reboot, restore only tasks that remain valid and do not require expired/ephemeral credentials. Require fresh user action for authorization-sensitive tasks.
- Do not use WorkManager as a hidden substitute for indefinite transfer. WorkManager remains suitable for short, deferrable maintenance/reconciliation only if later approved.

### 8.3 Transition and Android compatibility
- Phase 3 must make the existing HLS FGS stop safely on timeout and preserve recoverable state.
- Phase 4 moves queue execution to UIDT; remove/retire FGS use only through an approved implementation spec and regression tests.
- Since current minSdk is 36, no pre-34 fallback is required by the present build configuration. If minSdk changes later, a new compatibility decision is required.

## 9. Security and Privacy Design

1. URL schemes limited to HTTP(S); reject embedded userinfo, localhost/private/link-local/reserved IPs and unsafe redirects.
2. Re-resolve and validate destination IPs on every redirect/request to mitigate DNS rebinding/SSRF; do not rely only on hostname syntax.
3. No HTTPS-to-HTTP downgrade.
4. Origin-bound credentials are sent only to the exact permitted origin; strip them on origin change.
5. Sensitive query parameters are not automatically proof of maliciousness, but are secret material. Permit only a provenance-bound, user-confirmed candidate after URL/network validation; never log/display/persist raw values.
6. Do not infer authorization from the mere fact that a URL is detectable. Require explicit user confirmation.
7. Fail closed on DRM, SAMPLE-AES, Widevine, PlayReady, FairPlay, license endpoints, encrypted DASH protection descriptors, paywall and authentication/access-control barriers.
8. Sanitize exception messages, URLs, filenames and notification text.
9. Restrict all output paths to RAIN-managed directories; use atomic replacement and validate before promotion.
10. Preserve existing security tests and add regression tests; never weaken tests to make a download pass.

## 10. Data and Migration Strategy

- Keep the existing `Storage` and `VideoRepository` as the persistence starting point; do not introduce a second competing source of task truth.
- Extend the existing task record/state additively only after a schema migration plan and backup/rollback behavior are specified.
- Keep `downloadId` for legacy DownloadManager records during transition.
- New queue records carry engine type, task state, selected stream IDs, safe validators and managed file references.
- Do not store raw Cookie, Authorization, bearer token or signed URL query secrets. Persist a redacted source reference + fingerprint; after process death, re-detect/re-authorize if required.
- Migration must be idempotent, preserve existing Library records, playback positions, likes, completed files and HLS recovery metadata.
- No database destructive reset, app data clear, or uninstall/reinstall is allowed as a migration strategy.

## 11. Phased Architecture Migration

| Phase | Architecture increment | Existing assets preserved |
|---|---|---|
| 1 | Detection adapters → Candidate Aggregator → Selection → download entry adapters | VideoDetectionPipeline, HLS registry, Online Player callback |
| 2 | Authorized Request Context + Direct HTTP Engine + legacy DM adapter | VideoRepository, file validators, generic browser downloads |
| 3 | HLS variant/rendition selection and parser/package/recovery improvements | Existing HLS parser/client/segment/package/service |
| 4 | Persistent Queue Manager + Engine Registry + UIDT scheduler | Existing records, HLS/Direct engines, notification and Library |
| 5 | Audio specialization + feasibility-approved DASH engine | Existing queue, Media3 Player, Library |
| 6 | End-to-end integration, security, lifecycle and candidate gates | Browser Core, online playback, offline player, signing/release rules |

## 12. Observability and Error Model

Use stable non-secret reason codes, for example:
- `UNSUPPORTED_MEDIA_TYPE`
- `UNSUPPORTED_PLAYLIST_FEATURE`
- `PROTECTED_MEDIA`
- `AUTHORIZATION_REQUIRED`
- `SOURCE_EXPIRED`
- `REDIRECT_REJECTED`
- `ORIGIN_CREDENTIALS_STRIPPED`
- `RANGE_NOT_SUPPORTED`
- `INTEGRITY_MISMATCH`
- `INSUFFICIENT_STORAGE`
- `BACKGROUND_JOB_STOPPED`
- `NETWORK_FAILURE`

Diagnostics may include engine, phase, elapsed time, byte counts and reason code. They must not include full URL, query, Cookie, Authorization, token, key material or request body.

## 13. Architecture Decisions Requiring CEO Approval

| ID | Proposed decision | Why |
|---|---|---|
| ADR-01 | Independent Candidate Aggregator; playback callback remains separate | Prevents detection from hijacking Online/RAIN Player |
| ADR-02 | One persistent Queue Manager owns task lifecycle | Removes split Direct/HLS lifecycle |
| ADR-03 | OkHttp Direct Engine + legacy DownloadManager adapter | Enables controlled headers, redirect, pause/cancel/resume while preserving old requests and generic downloads |
| ADR-04 | Keep and improve existing HLS components; do not rewrite | Reuses tested code and package recovery |
| ADR-05 | Ephemeral authorized context; no plaintext credential persistence | Prevents secret leakage; reauthorization after process death |
| ADR-06 | UIDT primary background carrier for user-started downloads | Fits Android 14+ long transfer semantics and current minSdk 36 |
| ADR-07 | Existing Storage/VideoRepository remains persistence foundation | Avoids competing databases and protects Library records |
| ADR-08 | Validation and Player readiness are distinct gates | Prevents corrupted or unsupported output from being marked ready |
| ADR-09 | DASH is feasibility-gated, DRM/protected streams fail closed | Avoids claiming unsupported capability or bypassing protection |

## 14. Open Risks / Required Evidence

- Confirm HLS service behavior at dataSync timeout and after process kill.
- Verify UIDT scheduling/notification/stop/restart on Android 16 and the target OEM device.
- Validate WebView CookieManager behavior and origin scoping with test servers; do not test against unauthorized third-party content.
- Determine safe behavior for signed URL expiry and reauthorization.
- Confirm existing DB schema migration behavior and legacy DownloadManager request reconciliation.
- Complete HLS support matrix for byte-range, discontinuity, init map, AES-128 vs protected key methods, live and low-latency tags.
- Complete DASH subset/dependency/license feasibility before Phase 5 implementation.
- Reference App runtime evidence and owner acceptance remain separate from RAIN architecture.

## 15. Approval Gate

CEO approval recorded on 2026-12-06: ARC-01 and ADR-01 through ADR-09, including the UIDT direction, are approved as the governing architecture for the six approved phase specifications. Implementation must still follow each phase's scope and gates.

**No implementation is authorized by this document alone.** Each Phase SPEC must also be approved before its implementation begins.
