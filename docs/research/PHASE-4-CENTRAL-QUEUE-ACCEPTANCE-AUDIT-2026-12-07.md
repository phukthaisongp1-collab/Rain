# Phase 4 — Central Queue / UIDT Acceptance Audit

**Audit date:** 2026-12-07  
**Branch:** `feature/DEV-04-central-download-queue-uidt-20261207`  
**Current status:** DONE — source acceptance, three consecutive Queue/UIDT CI runs, and the additional Direct + HLS credential-persistence regression run all passed  
**Approved global concurrency:** 2 across Direct + HLS  
**Scope:** Phase 4 only. No Phase 5 work.

## 1. Evidence reviewed

- `DownloadQueueRepository.kt` and its SQLite schema in `Storage.kt`
- `DownloadQueueManager.kt`
- `DownloadQueueJobService.kt`
- `DownloadQueueNotificationReceiver.kt`
- `VideoDownloadBootReceiver.kt`
- `VideoRepository.kt`
- `AuthorizedMediaRequestContext.kt`
- Queue repository, JobService, notification, recovery, boot receiver and coordinator JVM/Robolectric tests
- `HlsDownloadServiceInstrumentedTest.kt`
- UIDT reference implementation review and the Phase 4 baseline audit
- Documentation check: the baseline references `docs/specs/SPEC-04-PHASE-4-CENTRAL-QUEUE-UIDT-2026-12-06.md`, but that file is absent from the current feature branch and the default branch. The acceptance matrix therefore uses the explicit acceptance checklist recorded in `PHASE-4-CENTRAL-QUEUE-BASELINE-2026-12-07.md` and the owner-approved decisions; the missing standalone SPEC-04 file is recorded as a documentation gap, not silently assumed to exist.

## 2. Acceptance matrix

| Acceptance item | Source/test evidence | Audit result |
|---|---|---|
| Global concurrency = 2 across Direct + HLS | `GLOBAL_CONCURRENCY_LIMIT = 2`; shared transactional claim path; `queueEnforcesTwoGlobalActiveLeasesAcrossEngines` and `concurrentWorkersCannotExceedTwoGlobalActiveLeases` | Implemented; automated test exists |
| FIFO scheduling | `claimNext` orders by `created_at, rowid`; queue listing uses the same stable order; explicit same-timestamp mixed-engine test added | Passed in all three final CI runs |
| Active-task deduplication | Transactional active-video and active-fingerprint checks; unique partial SQLite indexes; dedup tests | Implemented; automated tests exist |
| CAS/state transitions | Expected state, generation, version and worker ownership checks; late callback tests | Implemented; automated tests exist |
| Lease expiry/stale workers | Lease expiration returns task to queue and increments generation; stale-worker transition/checkpoint tests | Implemented; automated tests exist |
| Direct + HLS share one queue | Both adapters call the same `DownloadQueueRepository.enqueue`; engine is a task attribute | Source verified; mixed-engine concurrency test exists |
| Pause / Resume / Cancel / Retry | Repository transition/retry tests; task-scoped notification receiver tests; manager resume path requeues the existing task | Implemented; automated tests exist |
| Process-death recovery | Direct + HLS restart recovery tests; authorization context is intentionally ephemeral; no UIDT job is scheduled during reconciliation | Implemented; automated tests exist |
| Reboot recovery | Boot receiver marks interrupted tasks as requiring authorization and does not schedule UIDT; reboot test asserts no pending job | Implemented; automated test exists |
| UIDT service and notification | Manifest binding permission; JobInfo uses `setUserInitiated(true)`; service calls `setNotification`; notification action test; Android 16 instrumentation checks service registration, the installed package's RUN_USER_INITIATED_JOBS permission, and the runtime JobInfo user-initiated/network configuration | Passed in all three final CI runs |
| Task Manager Stop | Stop policy does not reschedule a user stop; restart recovery tests assert no pending UIDT job. Android Task Manager Stop is an OS process-termination path and does not invoke `onStopJob` | Policy/recovery covered; actual system UI Stop is not automated in current instrumentation |
| SQLite persistence/migration | Additive version-10 `queue_tasks` table and indexes; no destructive migration; version-9-to-10 tests preserve bookmarks and the complete existing video record (download ID, READY status, liked flag, checksum, playback position, timestamps and metadata) | Passed in all three final CI runs |
| Credential/database security | Queue stores fingerprints and safe selection IDs; raw URL/request context stays process-local; video source URL is redacted; authorization context `toString` redacts credentials; `directAndHlsKeepRawUrlsAndCredentialsOutOfPersistentQueueDatabase` scans persisted `videos` and `queue_tasks` values for signed URL, Cookie and Authorization markers while confirming the in-memory request context still supplies those headers | Passed in Run #170; targeted download-table SQLite scan and production call sites/schema reviewed (not a blanket scan of unrelated browser history/bookmark tables) |
| Android 16 instrumentation | Queue package instrumentation workflow; UIDT service binding, installed-package permission, runtime JobInfo configuration and player-validation instrumentation cases | 5 tests passed, 0 failures in each of three consecutive runs |

## 3. CI history and current verification

- Run #149 (`47826086732`) was cancelled after the build, unit-test and Android 16 test steps reported success but diagnostics had not completed and no artifacts were uploaded.
- Run #150 (`47847471722`) completed successfully against the source before the FIFO/concurrency/migration additions. Lint, debug build and all 351 unit tests passed (0 failures); queue Android 16 instrumentation passed (3 tests, 0 failures). Artifact `phase4-queue-verification` was uploaded (93,292 bytes). The separate non-blocking WebView diagnostic had 1 failing smoke test because `WebView.getCurrentWebViewPackage()` and a URL getter were called from the instrumentation thread instead of the main thread; this is a test-harness thread violation, not an observed app crash. The test was corrected in commit `6782693`.
- Ad hoc Run #3 (`47847481242`) completed successfully: Android 16 queue instrumentation passed (3 tests, 0 failures), diagnostic capture and artifact upload all passed; artifact `phase4-adhoc-android16-instrumentation` is available (11,036 bytes).
- Runs #151–#164 were superseded/cancelled as newer source and documentation commits were pushed. The active Run #150 was not cancelled.
- Run #165 (`47849131327`) was superseded by the WebView smoke-test fix. Run #165's unit report contained 354 tests with 1 failure: the new concurrency test generated invalid SHA-256 fingerprint characters (`g`/`h`) and failed input validation before exercising concurrent claims. FIFO and SQLite migration tests passed. The test data was corrected to use valid hexadecimal values in commit `2efb897`; no production source change was needed. Android 16 instrumentation was skipped because the unit-test step failed. The non-blocking WebView diagnostic in #165 reproduced the separate old-source `WebView.getUrl()` thread violation; the main-thread fix is in commit `6782693`. Run #167 (`47850123680`) completed successfully: lint/debug build passed; all 354 unit tests passed (0 failures); Android 16 queue instrumentation passed (5 tests, 0 failures); WebView smoke + media-detection diagnostics passed (15 tests, 0 failures). Queue artifact `phase4-queue-verification` (97,030 bytes, 76 files) and WebView artifact `phase4-webview-diagnostics` (59,708 bytes) were uploaded. The queue report confirms the concurrent-claim test and FIFO test both pass. Run #168 (`47850802701`) completed successfully: all 354 unit tests passed (0 failures), Android 16 queue instrumentation passed (5 tests, 0 failures), the expanded version-9 migration assertions passed, and both queue/WebView artifacts were uploaded. This is consecutive green run 2 of 3 after #167. Run #169 (`47853269109`) completed successfully and is the third consecutive green run after #167 and #168:
  - Lint + Debug Build: passed.
  - Unit Tests: 354 passed, 0 failed.
  - Android 16 Queue Instrumentation: 5 passed, 0 failed.
  - WebView smoke + isolated media detection: 15 passed, 0 failed.
  - Queue artifact: `phase4-queue-verification` (102,652 bytes).
  - WebView artifact: `phase4-webview-diagnostics` (56,706 bytes).
  - Run URL: https://github.com/phukthaisongp1-collab/Rain/actions/runs/47853269109

The three-consecutive-green Queue/UIDT gate is satisfied by runs #167 (`47850123680`), #168 (`47850802701`) and #169 (`47853269109`). An additional full Run #170 (`47897372734`) passed after adding the Direct + HLS persistent-database credential regression test:
  - Lint + Debug Build: passed.
  - Unit Tests: 355 passed, 0 failed, 0 skipped (including the new database credential test).
  - Android 16 Queue Instrumentation: 5 passed, 0 failed, 0 skipped.
  - WebView smoke + isolated media detection: 15 passed, 0 failed, 0 skipped.
  - Queue artifact: `phase4-queue-verification` (96,755 bytes).
  - WebView artifact: `phase4-webview-diagnostics` (58,948 bytes).
  - Run URL: https://github.com/phukthaisongp1-collab/Rain/actions/runs/47897372734

Workflow hardening committed:
- Increase job timeout to 50 minutes.
- Bound diagnostic collection to an 8-minute step and use command-level timeouts for adb collection.
- Disable cancellation of an active run by a newer push on the same branch.
- Ignore documentation-only pushes so they do not supersede an active app verification run.
- Keep hardware KVM required for queue instrumentation; no TCG fallback and no paid runner.

## 4. Closeout result

**Status: DONE — GitHub/source/CI acceptance**

- All Phase 4 source acceptance items in the matrix are implemented and covered by source review and automated tests.
- Three consecutive Queue/UIDT CI runs passed; the final run has complete and inspectable artifacts.
- No unresolved critical code or CI defects remain.
- SQLite v9→v10 migration tests preserve existing bookmark and full video-library records.
- Database schema/source review found no credential columns; current Direct + HLS production call sites persist redacted source references. Run #170's regression test confirms persisted `videos` and `queue_tasks` values do not contain the test signed URLs, Cookie or Authorization values, while the process-local request contexts still provide the required headers. The test deliberately scopes its scan to the download-related tables, not unrelated browser history/bookmark data.
- Task Manager Stop is covered through the Android user-stop policy and restart-reconciliation tests. Actual system Task Manager UI interaction is not automated; physical-device verification remains separate and deferred until the approved later candidate stage.
- The standalone SPEC-04 file referenced by the baseline is absent from both the feature branch and default branch. The acceptance criteria used here are recorded in the Phase 4 baseline and approved owner decisions; this is documented as a non-blocking source-document gap.

## 5. Guardrails

- No PR merge.
- No Candidate/Official APK build or publication.
- Do not change Application ID, original Keystore, Signing Certificate, or Release workflow.
- No paid runner or paid service.
- No Phase 5 work.
- No real-device testing before the approved later candidate-verification stage.

**Disposition:** Phase 4 is DONE for GitHub/source/CI acceptance. Three consecutive full Queue/UIDT verification runs passed, and Run #170 passed with the added credential-persistence regression. Physical-device Task Manager UI verification remains intentionally separate for the later candidate stage; no release or merge was performed.
