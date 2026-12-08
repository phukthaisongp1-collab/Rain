# Phase 6 — Integration and QA Plan

**Date opened:** 2026-12-08  
**Branch:** feature/DEV-04-central-download-queue-uidt-20261207  
**Phase 5 baseline:** source commit 2db68613c0c7ce600aa2c53fa590fe062f813faf  
**Phase 5 acceptance:** docs/research/PHASE-5-AUDIO-DASH-IMPLEMENTATION-ACCEPTANCE-2026-12-08.md  
**Status:** IN PROGRESS — automated integration QA and regression audit

## 1. Phase 6 boundary

Phase 6 validates integration and regression across Direct Video, HLS, Direct Audio, DASH/MPD, the shared Central Queue / UIDT, and the existing Media3 Player.

This phase does not expand the approved feature profile or change architecture. Any production-code fix must remain within the approved SPEC-01 through SPEC-05B scope. If a test reveals an ambiguity or requires a new dependency, permission, release change, or feature, stop and obtain owner approval before expanding scope.

Physical-device acceptance remains gated:
1. Complete source/CI and Candidate Verification.
2. Build Candidate APK only through the existing Release workflow, without changing that workflow.
3. Verify package ID, version metadata, SHA-256 and signing certificate.
4. Install the verified Candidate over the existing app only after the owner authorizes the device step.
5. Perform the planned one-time real-device acceptance after the app update is installed.

No PR merge, Official APK publication, GitHub Release, Keystore/Signing Certificate/Application ID change, or Release workflow modification is authorized by this plan.

## 2. Baseline evidence

Phase 5 final Run #254 (47945418812) passed on source commit 2db68613c0c7ce600aa2c53fa590fe062f813faf:

- Lint + Debug Build: passed.
- Unit Tests: 377 passed, 0 failed, 0 skipped.
- Android 16 Queue Instrumentation: 5 passed, 0 failed, 0 skipped.
- Android 16 WebView Diagnostic: 15 passed, 0 failed, 0 skipped.
- Queue and WebView artifacts uploaded.

These are the baseline results, not a substitute for the Phase 6 integration matrix below.

## 3. Initial coverage audit

| Area | Existing evidence | Phase 6 gap / next action |
|---|---|---|
| Direct Video | Transfer, container, resume/pause, integrity, migration, and shared-player readiness tests | Run combined regression against Audio/DASH queue changes; retain direct-file validation behavior |
| HLS | Playlist/parser/package tests, offline regression tests, Android 16 service and player-readiness instrumentation | Run full regression after Audio/DASH additions; verify HLS package and queue behavior remain unchanged |
| Direct Audio | Audio MIME/container validator, AudioRepository state/migration tests, loopback rejection test, player READY gate in source | Add repository/player-state regression where feasible; exercise supported media playback using valid fixtures; record unsupported-codec behavior |
| DASH/MPD | Parser, Representation selection, SegmentList byte-range/timing, offline-manifest generation, package checksum/path validation | Add VideoRepository DASH package state/integrity tests; add downloader security/range coverage feasible with the current no-private-network policy; verify local MPD playback when a valid fMP4 fixture/device is available |
| Shared Queue / UIDT | Two-worker global concurrency, FIFO, lease/generation, retry/pause/cancel/recovery, Audio + DASH typed-owner concurrency, 5 Android 16 queue instrumentation tests | Add/verify Audio and DASH service dispatch/recovery coverage; confirm mixed Direct/HLS/Audio/DASH behavior remains capped at 2 |
| Security / privacy | Authorized request-context tests, credential redaction, HTTPS downgrade and URL validation, DASH package validation | Verify DASH redirects, cross-origin credential isolation, byte-range mismatch, path containment, and no secret persistence |
| SQLite migration | v9→v10 and v10→v11 additive migration tests | Run combined migration/regression against all existing browser, video, queue and Audio records |
| Player / file integrity | Direct Video and HLS readiness gates; Audio and DASH readiness callbacks implemented | Add repository gate tests and run supported media playback checks; READY must follow successful Media3 prepare plus revalidation |
| Candidate / device | No Candidate APK created and no physical phone test performed | Only after the automated matrix is green: use existing Release workflow and verify artifact/signature/version; device test remains owner-gated |

## 4. Ordered Phase 6 tasks

| Task ID | Work item | Status | Completion evidence |
|---|---|---|---|
| QA-06-01 | Add DASH VideoRepository pending/READY/integrity/identity regression tests | DONE | `VideoRepositoryDashPackageTest`; CI Run #258 (`47948707525`) on `6e1bb746fd596bff2b4075e77a07273c3e7f5a0b`; Build/Unit/Queue Instrumentation job and isolated Android 16 WebView diagnostic both passed; Lint, Debug Build, unit tests and queue instrumentation completed successfully |
| QA-06-02 | Add DASH downloader URL, redirect, byte-range and credential-boundary tests within the current secure network policy | IN_PROGRESS | Added production-shared URL/redirect/range policy helpers and `DashSegmentDownloaderTest`; latest CI validation is queued after correcting the `DashByteRange` model type; no private-network allowance added |
| QA-06-03 | Verify Audio/DASH queue service dispatch, interruption, authorization recovery and mixed-engine concurrency | IN_PROGRESS | Added typed service dispatch tests, Audio/DASH process-restart authorization recovery coverage, and assertions that Direct/HLS/Audio/DASH share the two-worker queue; CI pending |
| QA-06-04 | Verify Audio and DASH Player readiness gates and file/package revalidation | IN_PROGRESS | Added Audio and DASH tests rejecting READY before pending Player validation; source audit confirms Media3 prepare callbacks and post-prepare integrity revalidation; actual playback remains device-gated |
| QA-06-05 | Run full Direct/HLS/Audio/DASH regression, migration, security and storage matrix | NOT_STARTED | Integration Report and QA Report |
| QA-06-06 | Candidate build and artifact/signature/version verification through the existing Release workflow | BLOCKED_ON_QA | Candidate APK and verification report; no publication |
| QA-06-07 | One-time real-device update and acceptance | DEVICE_TEST_PENDING | Owner-authorized install over existing app and device acceptance report |

## 5. CI failure and correction log

- Run #259 (47951520938) on commit 8d33c9c09a1b9a4d726b521d4cc573fd3dad86b3 failed during Kotlin compilation: the DASH downloader's parsed range type is DashByteRange, while the new shared policy helper initially accepted LongRange.
- Corrected the production helper and tests to use DashByteRange.start / endInclusive in commit 53d4a0301ec87713b937d8d22a1cc3c0fb0cf15b; no network or credential security policy was weakened.
- A follow-up test import (assertNull) was added in commit 3a17d78de5e36dd8cd7801a57b4deed094bcad74.
- Verification is pending in Run #266 (47951937842) for the source fix and Run #267 (47952258017) for the complete current branch head.

## 6. Test rules

- Tests must exercise real production validation and state transitions; do not weaken URL, redirect, checksum, codec, or credential policies merely to make local test servers work.
- No new paid service, runner, or dependency without explicit approval.
- Do not add test-only production bypasses for public-address checks, DRM, authentication, or player readiness.
- A package or file must never become READY before the existing Media3 Player successfully prepares it and integrity is revalidated.
- Queue global concurrency remains exactly 2 across Direct, HLS, Audio and DASH.
- Do not claim physical-device playback or upgrade compatibility based on emulator/unit tests.
- Record every failing test with its exact source commit, root cause, fix and rerun evidence.

## 7. Exit criteria

Phase 6 source/automated QA can close only when:
- QA-06-01 through QA-06-05 pass and the integration/regression reports are recorded.
- Direct, HLS, Audio and DASH maintain the shared queue limit, lifecycle and security boundaries.
- Player readiness and package/file integrity gates are verified.
- Candidate APK is built only through the unchanged Release workflow and its package/version/hash/signing evidence is checked.
- Physical-device acceptance remains a separate final gate after the Candidate is verified and the owner authorizes installation.

**Current disposition:** QA-06-01 is DONE on commit `6e1bb746fd596bff2b4075e77a07273c3e7f5a0b` (Run #258 / `47948707525`, both jobs successful). QA-06-02 is next. Candidate creation and real-device testing have not started.
