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
| Video Bridge / iframe / Blob | Existing `OnlineVideoBridgeEnhancementTest` covers same-origin iframe access, no cross-video fallback, Fetch/XHR Blob association and exact-response URL binding; Run #284 failed 4 fixture timeouts + 1 empty XHR Blob URL | Add fixture lifecycle/readiness evidence, same-origin iframe origin/document snapshots, iframe load events, WebView error/render-process callbacks, isolated repeated tests and exact Blob response association regression; do not relax same-origin or exact-URL rules |
| Candidate / device | No Candidate APK created and no physical phone test performed | Only after the automated matrix is green: use existing Release workflow and verify artifact/signature/version; device test remains owner-gated |

## 4. Ordered Phase 6 tasks

| Task ID | Work item | Status | Completion evidence |
|---|---|---|---|
| QA-06-01 | Add DASH VideoRepository pending/READY/integrity/identity regression tests | IN_PROGRESS | `VideoRepositoryDashPackageTest` remains in place; Run #258 passed on its earlier source, and Run #268 attempt 2 passed on `5cf05c3f27d025571b9fbe1ad3f898c7df9195e9`; source and regression coverage are in place; Run #282 (`47958865453`) reported 394 unit tests passed but did not start instrumentation because the emulator action invoked Bash syntax through `/usr/bin/sh`; corrected in commit `baaee1eb74f8485379bf147884b08ea9cb9b16af`; Run #283 (`47963845216`) is the required rerun |
| QA-06-02 | Add DASH downloader URL, redirect, byte-range and credential-boundary tests within the current secure network policy, including explicit negative Cookie/Authorization assertions on cross-origin redirects | IN_PROGRESS | `DashSegmentDownloaderTest` covers URL validation, redirect origin policy, HTTPS downgrade, cross-origin credential isolation and byte-range responses; commit `00d5cc8bd5d9ead8e3b24d94f2480004821fd4ee` also rejects invalid Content-Range totals and length overflow; add/confirm explicit negative assertions that Cookie and Authorization are never forwarded across Origin boundaries |
| QA-06-03 | Verify Audio/DASH queue service dispatch, interruption, authorization recovery, process-death and boot recovery, Android 16 UIDT quota/stop reasons, and mixed-engine concurrency | IN_PROGRESS | Added typed service dispatch tests, Audio/DASH process-restart authorization recovery coverage, and assertions that Direct/HLS/Audio/DASH share the two-worker queue; source audit found the two-worker cap remains 2; add explicit Android 16 process-death/boot-recovery and UIDT quota/stop-reason evidence |
| QA-06-04 | Verify Audio and DASH Player readiness gates and file/package revalidation | IN_PROGRESS | DASH repository tests verify pending/READY identity, checksum and storage containment; commit `ad832a2e14ee0e3020e43a1921cdd3cb1b4b58e8` adds an Audio post-prepare tamper regression; DASH identity/checksum/storage tests and Media3 prepare callbacks/revalidation are present; Run #283 had no instrumentation execution because test-source compilation failed; corrected in commit `3015b4842849a03c979541caa608128d7b7b4af7`; Run #284 (`47965270170`) is verifying the corrected instrumentation build; playback remains device-gated |
| QA-06-05 | Run full Direct/HLS/Audio/DASH regression, migration, security and storage matrix, including storage-full behavior and in-place migration from installed versionCode 10 | IN_PROGRESS | Expanded the existing Phase 4 QA workflow to run all Android 16 instrumentation packages in commit `a92946ba7748b379c5368425389aa0675e474529`; add explicit storage-full containment/recovery and versionCode 10 in-place upgrade/migration evidence; Candidate/real-device steps remain separately gated |
| QA-06-06 | Candidate build and artifact/signature/version verification through the existing Release workflow | BLOCKED_ON_QA | Candidate APK and verification report; no publication |
| QA-06-07 | One-time real-device update and acceptance | DEVICE_TEST_PENDING | Owner-authorized install over existing app and device acceptance report |
| QA-06-08a | Video Bridge / same-origin iframe and srcdoc boundary | IMPLEMENTED — CI VALIDATION PENDING | Owner approved Spec A. Production predicate compares non-opaque `doc.defaultView.origin` with non-opaque `window.origin`; exceptions and inaccessible/missing documents reject. Existing srcdoc tests preserved; positive inherited about:blank and negative cross-origin src, sandboxed srcdoc without allow-same-origin, data iframe remain. Reworked opaque-origin negative fixture to use an actually nested `about:blank` document under an opaque top-level document and assert both serialized origins are `null`, no Player ID and no Bridge messages; test meaning remains the Spec A rejection boundary. Production commit `8e563cf18988436fe8e90e4c7ded76e6acf8f10d`; fixture follow-ups `5b19548d4bc8a5ccabe83d8deb240bba24acb1f7`, `73d79056e7658d619b691cf6653788d27a8b6eee`, `7326e39a3d1f73c272c5fa09c416cb473acc0102`, `0fbe025d2b12c2f296c853bb1f7d7cc6a53a70e0`. Await current CI #301 and Mutation #300. |
| QA-06-08b | XHR Blob association and exact response URL binding | IMPLEMENTED — CI VALIDATION PENDING | Owner approved Spec B. XHR response getter wrapper calls native getter and returns the identical response; associates only GET/readyState 4/Blob responses with that XHR's exact absolute HTTP(S) responseURL. Empty/invalid/non-HTTP responseURL has no fallback; Blob identity is deduplicated. Added tests for listener order, cross-XHR separation, empty/non-HTTP URL, page-created Blob, non-Blob responseType, POST, and repeated getter reads. Production commit `d6d2c81dd61c6ffea27ef2c20c1058953ad3d08b`; strict URL validation follow-up `82b4fefa7b88d8da724836af1e70be937d2f85f9`; test coverage follow-up `73cddbf7e08eff8b740cfd823391d291f8b799b0`. Await Full CI evidence. |

## 5. CI failure and correction log

- Run #259 (47951520938) on commit 8d33c9c09a1b9a4d726b521d4cc573fd3dad86b3 failed during Kotlin compilation: the DASH downloader's parsed range type is DashByteRange, while the new shared policy helper initially accepted LongRange.
- Corrected the production helper and tests to use DashByteRange.start / endInclusive in commit 53d4a0301ec87713b937d8d22a1cc3c0fb0cf15b; no network or credential security policy was weakened.
- A follow-up test import (assertNull) was added in commit 3a17d78de5e36dd8cd7801a57b4deed094bcad74.
- Verification is pending in Run #266 (47951937842) for the source fix and Run #267 (47952258017) for the complete current branch head.
- Run #268 attempt 1 (47952478674, commit 5cf05c3f27d025571b9fbe1ad3f898c7df9195e9) failed in :app:testDebugUnitTest: JUnit reported 290 tests, 24 failures and 0 skipped. All 24 failures were classMethod setup failures with the same root cause: Robolectric could not fetch org.robolectric:android-all-instrumented:16-robolectric-13921718-i7; Maven Central returned HTTP 429 while fetching its .pom.sha512. The affected test classes were WebMessageOriginPolicyTest, AudioRepositoryTest, DownloadQueueRepositoryTest, RecentlyClosedRepositoryTest, SavedPageRepositoryTest, SqliteStorageMigrationTest, StorageMigrationTest, TabGroupRepositoryTest, TabSessionRepositoryTest, VideoRepositoryDashPackageTest, DashDownloadEngineTest, DashManifestParserTest, DashPackageValidatorTest, DirectAudioDownloadEngineTest, DownloadQueueJobServiceTest, DownloadQueueNotificationReceiverTest, DownloadQueueNotificationTest, DownloadQueueRecoveryTest, HlsHttpClientRequestHeadersTest, HlsOfflineRegressionTest, HlsPlaylistRegistryTest, VideoDownloadBootReceiverTest, VideoDownloadCoordinatorRecoveryTest, and VideoPlaybackSourceResolverTest. These were not 24 independent assertion failures; each class failed before its tests could run because of the shared artifact fetch.
- Run #268 attempt 2 completed successfully on the same commit: JUnit reported 393 tests, 0 failures and 0 skipped; Android 16 queue instrumentation reported 5 tests, 0 failures; the isolated WebView diagnostic job succeeded. This confirms the HTTP 429 was transient, but does not validate later source commits.
- Commit 6698d67a6144265e8b0c6b97c07d74240e88e552 configures Robolectric to use the existing Asia Maven Central mirror already declared in settings.gradle.kts; no new dependency or paid service was added. Validation is pending.
- Commit 00d5cc8bd5d9ead8e3b24d94f2480004821fd4ee hardens DASH Content-Range validation: a numeric complete length must exceed the final byte position, and unrepresentable range lengths are rejected; regression tests cover both cases.
- Commit ad832a2e14ee0e3020e43a1921cdd3cb1b4b58e8 adds an AudioRepository regression proving a file tampered after Player preparation cannot transition to READY.
- Run #271 (47955155599) is the current required CI validation for source commit ad832a2e14ee0e3020e43a1921cdd3cb1b4b58e8; it is IN_PROGRESS at this update.
- Commit a92946ba7748b379c5368425389aa0675e474529 expands the existing Phase 4 QA workflow from the downloads-only Android instrumentation filter to the full connectedDebugAndroidTest suite. This includes the existing downloads, player, browser/WebView and privacy instrumentation packages without adding a runner, dependency or paid service; Run #272 (47955995608) is pending.
- Commit 2244acaaac111f09d704d0d04c6f0c9bf63d7ac2 adds the existing Android Build workflow's Robolectric Android 16 runtime cache/pre-download/retry pattern to the Phase 4 QA workflow and sets ROBOLECTRIC_DEPENDENCY_DIR for Unit Tests. This uses the same pinned runtime and free mirror/fallback endpoints; Run #273 (47956234781) is pending.
- Run #271 JUnit report: 394 tests, 2 failures, 0 skipped. Both failures were in DashSegmentDownloaderTest: acceptsOnlyExactHttpPartialContentRange and rejectsIgnoredMalformedAndMismatchedByteRanges. The report confirms java.lang.IndexOutOfBoundsException: No group 3 in parseContentRange; CONTENT_RANGE defined the complete-length component as a non-capturing group while the parser read groupValues[3]. Fixed by making the complete-length component capturing in commit e9fa621670cc37436d54bf9d15e64ccd907822e6. The other 392 tests, including the Audio post-prepare tamper regression, passed in this run.
- Run #271 isolated WebView diagnostic artifact reported 15 Android 16 instrumentation tests, 0 failures and 0 skipped. This diagnostic job succeeded independently; it does not override the required Unit Test failure in the main job.
- Run #274 (`47956543075`) on source commit `e9fa621670cc37436d54bf9d15e64ccd907822e6`: Robolectric cache restore and pre-download succeeded; Lint, Debug Build and Unit Test step completed successfully after the regex correction. Full Android 16 instrumentation is currently IN_PROGRESS; final test counts and artifacts are pending.
- Run #274 isolated WebView diagnostic artifact reports 15 Android 16 instrumentation tests, 0 failures and 0 skipped. The required full instrumentation suite in the main job is still running.
- Run #274 full Android 16 instrumentation report: 42 tests, 12 failures, 0 skipped. Failures: 11 in OnlineVideoBridgeEnhancementTest and 1 in PrivateBrowsingIsolationTest. Source/test review identified fixture and harness defects: missing `.jwplayer` fixture class; one double-JSON-stringified result; BASE_URL path concatenation produced a doubled slash; POST requests cannot be intercepted through WebViewClient.shouldInterceptRequest, so the POST response fixtures now use controlled fetch/XHR responses before bridge injection; asynchronous bridge/setup evaluation is now chained and JS console messages are captured. PrivateBrowsingIsolationTest used ActivityScenario to launch an Activity in another process; it is now split into main/private/main-process checks using a dedicated test-only AndroidJUnitRunner targeting `com.rain.browser:private`, without adding a production bypass. The full suite excludes this class and runs its three checks in their correct processes. Fixes are in the latest test/workflow commits; Run #282 (`47958865453`) IN_PROGRESS on the latest test/workflow changes.
- Run #275 (`47958418644`) was an intermediate run on commit `13fac019d4b4ecf25e6eb708d000ea46dc183ffb`; it completed with the expanded instrumentation job failing. It is superseded by the later fixture, process-runner and workflow fixes included in Run #282 (`47958865453`); that run completed the unit-test stage but its Android 16 instrumentation did not execute because of the shell-wrapper failure documented below.
- Run #282 (`47958865453`) on commit `941af8e0cc1be3c80565e9db2b89ee10c7b26c0b`: lint/debug build/unit tests succeeded; the uploaded unit report shows 394 tests, 0 failures and 0 skipped. Android 16 instrumentation did not run: the emulator booted, then the action invoked the multiline script with `/usr/bin/sh`, which rejected `set -o pipefail` (`Illegal option`). This is a workflow shell-wrapper failure, not an instrumentation assertion failure; no Android 16 integration test result is claimed for this run.
- Commit `baaee1eb74f8485379bf147884b08ea9cb9b16af` changes only `.github/workflows/phase4-download-queue.yml`: the emulator script now starts an explicit `bash -euo pipefail` heredoc so its Bash-only syntax runs under Bash. No application source, dependency, Release workflow, signing or Application ID was changed.
- Run #283 (`47963845216`) verified the shell-wrapper correction: lint/build/unit tests passed (394 passed, 0 failed, 0 skipped) and isolated WebView Diagnostic passed. Android 16 instrumentation then failed before test execution at `:app:compileDebugAndroidTestKotlin`; `OnlineVideoBridgeEnhancementTest.kt` called `WebView.evaluateJavascript` with too many arguments at lines 678-679. The queue-verification artifact was reviewed; no Android 16 test-case results exist for this run.
- Run #284 (`47965270170`) on commit `3015b4842849a03c979541caa608128d7b7b4af7`: Lint, Debug Build and 394 Unit Tests passed (0 failures, 0 skipped); isolated WebView Diagnostic passed 15/15. Android 16 full instrumentation executed 41 tests with 5 failures and 0 skipped. Four failures were fixture completion timeouts in `OnlineVideoBridgeEnhancementTest`: `resolvesRelativeHlsJsManifestAgainstItsOwningIframeDocument`, `bridgeQueriesNeverFallBackToAnotherActiveVideoElement`, `detectsAndControlsVideoInSameOriginIframe`, and `mapsRelativeFetchBlobSourceInsideSameOriginIframe`. The fifth, `resolvesXhrBlobOnlyWhenTiedToItsExactResponseUrl`, expected `https://fixture.example.invalid/xhr-video.mp4` but received an empty source. These results do not establish whether the cause is fixture lifecycle, WebView timing, emulator behavior or production bridge behavior.

## 6. Diagnostic-only follow-up approved by owner

The owner approved a diagnostics-only investigation based on the Technical Review. The first change set must not modify Production Code or change bridge/security behavior.

1. Record WebView `onPageStarted`, `onPageFinished`, `onReceivedError`, `onReceivedHttpError`, and `onRenderProcessGone` events.
2. Capture `document.readyState`, `location.origin`, iframe `src`, iframe `load` events, `contentDocument` accessibility, child document readiness and child origin.
3. Preserve the existing 10-second fixture timeout; do not mask failures by extending it.
4. Run the five Run #284 failing methods independently, 10 iterations per method, in a dedicated Android 16 job.
5. Run a WebView smoke-test preflight in that job and upload runner output, logcat, WebView provider details and test reports.
6. Classify preflight/environment, fixture-readiness and behavior-assertion outcomes separately. Use the collected evidence before deciding whether a later fix belongs in the test harness or Production Code.

The diagnostic implementation is limited to Android Instrumentation test code and the existing Phase 4/6 verification workflow. This revised diagnostics-only change adds parent/child Origin and production-predicate evidence, a 250ms iframe sampler, early capture-phase iframe-load and error listeners, WebChromeClient console capture, a same-origin real-src iframe control, an XHR post-send load-listener control, and failure-message evaluation after the existing 10-second wait. The original five failing tests remain enabled and unchanged. No delayed Lookup retries, Fixture substitution, @Ignore, Production Code, dependency, Release workflow, signing configuration, Application ID or security policy change is authorized.

## 7. Test rules

- Tests must exercise real production validation and state transitions; do not weaken URL, redirect, checksum, codec, or credential policies merely to make local test servers work.
- No new paid service, runner, or dependency without explicit approval.
- Do not add test-only production bypasses for public-address checks, DRM, authentication, or player readiness.
- A package or file must never become READY before the existing Media3 Player successfully prepares it and integrity is revalidated.
- Queue global concurrency remains exactly 2 across Direct, HLS, Audio and DASH.
- Do not claim physical-device playback or upgrade compatibility based on emulator/unit tests.
- Record every failing test with its exact source commit, root cause, fix and rerun evidence.
- Do not increase fixture timeouts, add retries that hide failures, ignore tests, relax exact-response URL binding, or relax no-fallback-to-another-video assertions.
- Repeat the five Video Bridge failures 10 times each and retain per-method runner output and logcat.

## 8. Exit criteria

Phase 6 source/automated QA can close only when:
- QA-06-01 through QA-06-05 and QA-06-08 pass and the integration/regression reports are recorded.
- Three consecutive complete green CI runs have no failed, skipped or ignored tests.
- Direct, HLS, Audio and DASH maintain the shared queue limit, lifecycle and security boundaries.
- Player readiness and package/file integrity gates are verified.
- Candidate APK is built only through the unchanged Release workflow and its package/version/hash/signing evidence is checked; Candidate creation remains blocked until the owner approves target version metadata and all QA gates pass.
- Physical-device acceptance remains a separate final gate after the Candidate is verified and the owner authorizes installation.

**Current disposition:** QA-06-01 through QA-06-05 remain IN_PROGRESS. Owner approved Spec A and Spec B on 2026-12-08; both production changes are implemented on the active branch, with separate production commits and test follow-ups:

- Spec A production predicate: `8e563cf18988436fe8e90e4c7ded76e6acf8f10d`; initial boundary tests: `5b19548d4bc8a5ccabe83d8deb240bba24acb1f7`; corrected opaque-parent test fixture: `73d79056e7658d619b691cf6653788d27a8b6eee`.
- Spec B XHR response getter association: `d6d2c81dd61c6ffea27ef2c20c1058953ad3d08b`; strict responseURL validation and MIME/path matching: `82b4fefa7b88d8da724836af1e70be937d2f85f9`; expanded getter/negative coverage: `73cddbf7e08eff8b740cfd823391d291f8b799b0`.
- First Spec A validation, Run #47977328516 on `8e563cf...`: lint/build passed and Unit Tests 394/394 passed; Android 16 instrumentation 47 tests, 45 passed and 2 failed. One failure was the invalid opaque-parent fixture (corrected in `73d79056...`); the other was the original XHR exact-response test, expected before Spec B. Repeat diagnostics failed before test execution because `emulator-5554` was not found / emulator boot preflight timed out.
- Spec B Full CI Run #47978056209 on `73cddbf...` remains IN_PROGRESS; its build/unit/queue instrumentation, 10-iteration repeat job, and isolated WebView diagnostic have not all reported completion. Run #47978614679 for the corrected opaque-parent fixture commit `73d79056...` is PENDING. Latest active branch HEAD at this update is `687ead17034c2ebbc713dd3349284e52087c6545`, a documentation-only update after those test commits; no Full CI run has yet been observed covering that HEAD.
- The opaque-parent test was changed to run the bridge inside the opaque sandboxed document itself and assert no player ID/native bridge messages; it no longer attempts a prohibited nested cross-origin Window read. The sandboxed-srcdoc negative case remains covered separately.
- Do not treat pending/in-progress jobs as green. The repeat-job emulator preflight remains a known environment risk; workflow architecture was not changed. QA-06-06 remains BLOCKED_ON_QA; Candidate creation has not started. QA-06-07 remains owner-gated; no physical-device installation or testing has occurred.
## 9. Run #287 diagnostic results and Spec handoff

- Run #287 (`47973183068`) executed on diagnostic commit `2f86a6677a7ff736d25f046f667eb2c1f6f841df`. Lint/Debug Build and 394 Unit Tests passed; isolated WebView Diagnostic passed 15/15; Android 16 instrumentation reported 43 tests, 38 passed, 5 failed, 0 skipped. The 43 tests comprise the prior 41 plus two newly added controls.
- The five failures are the same original Video Bridge methods recorded from Run #284. They remain enabled and their original fixtures were not changed to force a pass.
- Same-origin real-`src` iframe control passed. The srcdoc origin snapshot showed `document.location.origin` as `null`, child `defaultView.origin` matching parent origin, and `prodPredicate=false`.
- XHR control with its load listener registered after `send()` passed while the original XHR test failed. This supports listener-order-dependent Blob association. No delayed Lookup retry was added.
- The dedicated repeat job failed during Emulator/ADB boot preflight before running the repeated test methods. Artifact `16129164040` is only 840 bytes and contains no usable repeated-test evidence. This is an environment/job failure, not a product test assertion.
- Artifact IDs: Video Bridge repeat diagnostics `16129164040`; isolated WebView diagnostic `16128148918`; queue verification `16127904904`.
- Renderer crash log messages were not linked to either failure group by the available evidence.
- Draft Spec A and Spec B are available at [PHASE-6-SPEC-A-SAME-ORIGIN-IFRAME-PREDICATE-2026-12-08.md](PHASE-6-SPEC-A-SAME-ORIGIN-IFRAME-PREDICATE-2026-12-08.md) and [PHASE-6-SPEC-B-XHR-BLOB-ASSOCIATION-2026-12-08.md](PHASE-6-SPEC-B-XHR-BLOB-ASSOCIATION-2026-12-08.md). Both remain DRAFT — WAITING FOR OWNER APPROVAL. No Production Code change is authorized or included.
- Follow-up: redesign the repeat job to reuse the primary job's emulator session (or another owner-approved single-session approach) so repeated diagnostics do not trigger a second emulator boot. Do not implement this workflow change until its scope is separately confirmed; no Release workflow is involved.

## 10. Candidate version gate

The current source and unchanged .github/workflows/android-release.yml both pin versionName=0.1.9 and versionCode=10, matching the installed baseline stated in the handover. An update Candidate requires a higher versionCode and an approved next versionName. The Release workflow hard-codes both expected values; do not change those literals or the workflow without explicit owner approval. Complete QA-06-01 through QA-06-05 and QA-06-08, with three consecutive green full CI runs, then stop at QA-06-06 until the owner supplies/approves the target version and any required Release-workflow change.


## Spec A first CI validation — Run #47977328516

- Commit under test: `8e563cf18988436fe8e90e4c7ded76e6acf8f10d` (Spec A production predicate + initial negative/positive tests).
- Lint and Debug Build succeeded. Unit Tests: 394 passed, 0 failed, 0 skipped.
- Android 16 instrumentation: 47 tests, 45 passed, 2 failed, 0 skipped. All four original srcdoc-dependent failures from baseline #287 were no longer reported as failures; the same-origin `src` control also passed.
- Failure 1: `rejectsOpaqueParentOriginEvenWhenNestedFrameOriginIsAlsoOpaque` had an invalid fixture that attempted to read a nested Window origin across sandboxed opaque origins, raising `SecurityError` before posting the result. Corrected in `73d79056e7658d619b691cf6653788d27a8b6eee`; await validation.
- Failure 2: `resolvesXhrBlobOnlyWhenTiedToItsExactResponseUrl` is the baseline XHR failure and was expected in this Spec A-only commit because Spec B had not yet been applied.
- Video Bridge 10-iteration repeat job failed at emulator preflight (`emulator-5554` not found / boot timeout); no repeated tests ran.
- Run #47978056209 validates the Spec B commit `73cddbf7e08eff8b740cfd823391d291f8b799b0`; Run #47978614679 is queued for corrected Spec A negative fixture `73d79056e7658d619b691cf6653788d27a8b6eee`.
- 2026-12-08 | Phase 6 CI workflow correction: Main Job now explicitly reinstalls the target/test APKs after `connectedDebugAndroidTest` before checking `PrivateProcessAndroidJUnitRunner` and running the dedicated private-process cases; this addresses the observed post-Gradle runner-registration check failure without reducing instrumentation coverage. The five Video Bridge repeat cases (10 iterations each) now execute in the same KVM-enabled Main Job emulator session; standalone emulator job removed. Mutation branch push trigger added only for `feature/DEV-04-opaque-origin-mutation-*`. Workflow file `.github/workflows/phase4-download-queue.yml` only; Release workflow untouched. Workflow commits `5a5f791e8c512ba85541b619c8debe45902e2875`, `280d882516a861c6c6a9e5febe20477862834384`; mutation branch counterparts `63eaa9fb651cceef9cec181f9a2ae614b7df8474`, `9408763fe4041e87d075bccafaaeeb618f54cd3e`. CI #294/#295 are earlier in-flight workflow attempts; latest source validations #300/#301 are queued. No PR merge, APK publication, signing or release change.
- 2026-12-08 | Follow-up CI shell compatibility correction: Run #294/#295 confirmed the first Runner-check rewrite still failed at the shell parser (`/usr/bin/sh: Syntax error: redirection unexpected`) because the emulator action executes the supplied script through a POSIX shell. The emulator script is now POSIX-compatible end-to-end: no here-strings, Bash arrays, `[[ ]]`, `local`, or `PIPESTATUS`; repeat commands capture Gradle exit status with `if`/redirection rather than relying on Bash pipeline state. Commits `9ecbfb6001c6539055f25a0bc36e77bd01f1fa48` / `eafb981d78d8143e96b1bc92c84a5d29457d7cc5` (portable grep and repeat command) and `46d082e3aa671cb6fe549a2ae0c9965efd5aef51` / `17657bc4cd44125c3efb7bc48038c781a4868570` (full POSIX shell conversion). Latest runs #304 (production) and #305 (mutation) queued behind earlier runs; no pass claimed.
