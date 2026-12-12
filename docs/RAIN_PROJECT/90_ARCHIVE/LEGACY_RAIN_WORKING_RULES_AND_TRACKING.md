# RAIN Browser — Working Rules and Project Handoff

**Repository:** `phukthaisongp1-collab/Rain`  
**Applies to:** All future RAIN Browser planning, implementation, GitHub work, and physical-device acceptance  
**Approved by:** CEO direction recorded 2026-11-30  
**Status:** Active — mandatory project working agreement

---

## 1. Mandatory pre-planning read

Before proposing, estimating, or starting **any new RAIN Browser task**, the Developer must:

1. Read this document in full.
2. Read the latest `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md` master tracker.
3. Read the relevant technical specification, decision record, checklist, or task document for the requested area.
4. Check the latest GitHub branch, PR, commit, and CI state relevant to that task.
5. Confirm the current approved scope and constraints before writing code.

This is a mandatory gate for every new planning cycle, not a one-time setup. Do not rely only on chat history or memory. If the documents conflict, stop and ask the CEO/PM rather than guessing. Do not ask the user to repeat a decision that is already recorded in the current GitHub documents.

## 2. Two separate workstreams

RAIN Browser work must be tracked as two distinct workstreams. Never combine their progress percentages.

### A. GitHub — development and repository delivery

This workstream includes:
- Source-code implementation and bug fixes.
- UI, graphics, theme, and app-owned screen changes.
- Unit and automated tests, source review, lint, builds, and CI.
- Branches, commits, PRs, review findings, and repository documentation.
- Code-level completion and implementation handoff.

**GitHub progress** measures only approved development/repository tasks and their stated evidence. Physical-device testing is not deducted from this percentage.

### B. Physical-device acceptance — real-device testing

This workstream is separate and includes:
- Installing and upgrading the target app version on a physical Android device.
- Real interaction and behavior checks.
- Visual layout, accessibility, touch target, font-scale, navigation, popup/redirect, session restoration, and other checklist cases.
- Recording device model, Android version, WebView version, evidence, defects, and retest results.

Physical-device acceptance has its own status and report. It must not reduce the GitHub development percentage.

## 3. Progress and completion language

Always report the two workstreams separately:

| Workstream | What 100% means |
|---|---|
| GitHub development | All approved development tasks in the defined scope are implemented and their required repository/automated evidence is recorded. |
| Physical-device acceptance | All applicable physical-device acceptance cases are executed, failures resolved or explicitly dispositioned, and the acceptance record is complete. |

It is valid to report **GitHub development 100%** while physical-device acceptance is still pending. Do not describe the whole release as device-accepted or ready for publication unless the relevant acceptance and release gates have also passed.

Deferred or explicitly out-of-scope items (for example, Translate Page and Reading Mode while they remain deferred) are excluded from the applicable development denominator. State exclusions clearly; do not silently count them as completed.

## 4. Planning and execution workflow

For every new task:

1. Complete the mandatory pre-planning read in Section 1.
2. Find the existing Task ID in the master tracker. Reuse it when continuing existing scope; do not create duplicate work.
3. If genuinely new scope is requested, define a new task and acceptance criteria in the tracker before implementation.
4. Check dependencies and identify work that can safely be performed in parallel.
5. Ask one focused clarification before coding only when a required specification detail is missing, ambiguous, or contradictory.
6. Implement only CEO/PM-approved scope.
7. Record changed files, commit/branch, tests and CI evidence, limitations, and next step.
8. Update the GitHub tracker/documentation when task status or evidence changes.
9. Keep physical-device acceptance tasks in the separate acceptance checklist/workstream.

### Mandatory execution order — physical-device testing happens only after the app update

The following sequence is compulsory for every release candidate covered by a physical-device acceptance checklist. Do not reorder, skip, or interpret these stages as optional:

1. **Finish implementation first.** Complete all approved source-code and integration tasks in the defined scope. Do not stop development to run physical-device acceptance after individual features.
2. **Finish automated verification on the integrated candidate.** Complete source review, required unit tests, lint, build/package checks, Android emulator/instrumentation checks, and GitHub Actions CI for the exact candidate commit. Resolve blocking failures before proceeding.
3. **Prepare an authorized update build.** Confirm the candidate version and package identity. Preserve the existing Android Keystore, Signing Certificate, application ID, user data compatibility, and Release workflow. Creating or publishing an Official APK or GitHub Release still requires explicit CEO approval under Section 5.
4. **Update the app on the physical Android device.** Install the authorized candidate as an upgrade over the existing RAIN installation using the established signing/release process. Confirm the installed app version/build before testing. Do not uninstall, clear app data, change signing identity, or use a different package as a workaround for an upgrade failure; record and resolve the blocker first.
5. **Run the consolidated physical-device acceptance pass.** Only after Stage 4 is confirmed may the tester execute the applicable batches in `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md` (currently A–F). Record actual results, device model, Android version, WebView version, installed app version/build, evidence, defects, and retests.
6. **Close defects and report separately.** Fix failures through the approved branch/PR process and perform focused retests on the updated candidate. Keep GitHub development progress and physical-device acceptance status as separate workstreams.

**Hard gate:** No physical-device acceptance batch may be marked as started or passed before the target RAIN update is installed and its version is recorded. Source review, emulator tests, instrumentation, and CI do not count as physical-device acceptance. Phase 6 is mandatory and is never waived merely because automated checks pass.

## 5. GitHub and release safety constraints

The following existing project rules remain mandatory:

- Never change the existing Android Keystore.
- Never change the existing Signing Certificate.
- Preserve the existing Release workflow; do not modify it without explicit approval.
- Do not merge any PR without explicit CEO approval.
- Do not create or publish an Official APK or GitHub Release without explicit CEO approval.
- Do not modify `main` directly; use the approved working branch/PR process.
- Do not claim silent installation where Android requires user confirmation.
- Do not claim a build, test, CI, merge, release, or device check succeeded without verifiable evidence.
- Preserve existing app identity and approved architecture unless a change is explicitly approved.

## 6. Current project references

- Master plan and task tracker: [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- Offline Video plan and progress: [RAIN_OFFLINE_VIDEO_PLAN.md](RAIN_OFFLINE_VIDEO_PLAN.md)
- Consolidated physical-device checklist: [RAIN_PHASE_6_VERIFICATION_CHECKLIST.md](RAIN_PHASE_6_VERIFICATION_CHECKLIST.md)
- Chrome-like Menu technical specification: [RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md](RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md)
- Neon UI specification: [RAIN_NEON_CYBERPUNK_UI_SPEC.md](RAIN_NEON_CYBERPUNK_UI_SPEC.md)

## 7. Current tracking principle

The master tracker is the source of truth for GitHub development tasks. The Phase 6 checklist is the source of truth for physical-device acceptance. Keep their purposes separate and cross-reference them where necessary.

**Before starting a new plan, read this agreement and the latest master tracker again.**

---


## 8. CEO-confirmed RAIN Player + Offline Save objective

The complete product objective for the 0.1.7 Player follow-up is:

- RAIN takes over supported website video playback through the single shared native Player **inside the RAIN app only**, as often as technically and safely possible. Do not describe this as an Android-wide player takeover.
- The shared Player timeline uses **red = played position** and **gray = actual buffered-ahead media**. Both values must come from PlayerEngine/Media3 state.
- On Pause, red stops; gray may continue while the source/network and bounded Media3 load-control policy permit. Never fake progress or attempt unbounded full-movie RAM buffering.
- Gray Buffer is temporary playback data and is **not** a saved offline file. When the user accepts **Save Offline / เก็บไว้ดูออฟไลน์**, the existing Offline Video pipeline must acquire the complete finite source independently of playback position and continue after normal Player/tab/app exit where Android permits.
- A video is Offline-ready only after complete-source/segment validation and successful playback in the shared Offline Player. Buffer completion is not Offline Save completion.
- Declining Save Offline must not prevent supported Playback Takeover. Keep the existing explicit consent/source-validation/security gates; a broader rights/permission workflow is deferred to a later version, not bypassed.
- Reuse `RainPlayerView`, `PlayerEngine`, Media3, `VideoRepository`, `VideoDownloadCoordinator`, Android DownloadManager, `HlsDownloadService`, and `HlsSegmentDownloader`. Do not add a second Player, repository/database, or transfer manager without a separately approved architecture change.
- Do not guess Blob/MediaStream ownership from page-wide resource timing. Unsupported sources remain on the website player with an honest limitation state.
- HLS Live Offline capture and HLS separate audio/subtitle rendition Offline parity are distinct open tasks until implemented and tested. Do not claim they are complete merely because Media3 can play those streams.
- Track GitHub implementation/CI and post-update physical-device acceptance separately. Physical-device Phase 6 starts only after the authorized update is installed and its version is recorded.

PR #83 remains Draft/open/unmerged unless the CEO separately approves a merge. Official APK/Release publication and changes to Keystore, Signing Certificate, application ID, or Release workflow require their existing explicit approval gates.


### PR #83 integrated Player + Offline Save — verification update (2026-12-01)

- Current implementation branch: `feature/youtube-like-player-takeover-0.1.7`.
- Latest verified source head: `8055eb5e78474e4213e710ec022cd6ada41445b3`.
- Android Build #1017 (run `46563631248`) passed all stages on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`: lint, debug APK build, unit tests, KVM, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- The batch includes the red/gray timeline, bounded Pause buffering, exact-source handoff, safe HLS redirects, direct MP4/WebM tokenized-redirect rejection, Save Offline terminology cleanup, and live playback state/seekability.
- Live playback improvements do not implement Live Offline capture. HLS Live capture and separate HLS audio/subtitle Offline parity remain open.
- HLS Live Offline capture and separate HLS audio/subtitle Offline parity remain open and must not be reported complete.
- PR #83 remains Draft/open/unmerged. No merge, Official APK/Release, Keystore, Signing Certificate, application ID, or Release workflow change is authorized. Physical-device acceptance remains separate and pending until an authorized 0.1.7 update is installed.


## 9. Latest CEO clarification — RAIN Player fullscreen behavior and visual scope (2026-12-01)

This section supersedes any older generic statement in Section 8 that could be read as taking over every inline play event.

- Online inline/small video remains in the website player. A play event alone does not trigger RAIN Player takeover or a Save Offline prompt.
- On website fullscreen entry, start a 5-second timer for the active video source. If fullscreen ends before expiry, cancel the pending prompt.
- When the timer expires, show one modal Save Offline prompt. Keep website playback running behind it. The prompt cannot time out, close via Back/outside tap, or be replaced by another prompt; it remains until explicit Accept/Decline.
- If source changes while the prompt is open, keep the same dialog and apply the eventual choice to the latest active source observed. Apply the same rule to advertisements and movies; do not build ad/content classification.
- Accept starts the existing Save Offline flow and attempts shared RAIN Player takeover. Decline attempts shared RAIN Player takeover without creating a save task. Unsupported sources stay recoverable in the website player.
- Offline playback always uses the shared RAIN Player in compact and fullscreen layouts.
- Keep the UI restrained and familiar: primary playback/timeline controls remain visible; secondary actions are grouped under More. Reuse the existing shared RainPlayerView and PlayerEngine; no second Player or engine.
- The prompt and Player behavior are defined in docs/RAIN_VIDEO_PLAYER_SPEC.md Section 14. Physical-device acceptance remains deferred until the authorized 0.1.7 update is installed.


## 10. PR #83 exact-head automated verification — 2026-12-01

- Latest PR #83 implementation head: `cc2acfe04a0c52aecea7c77f6498d51362043f18`.
- Android Build #1034 (run `46593455166`) completed with **success** on that exact commit.
- All workflow stages passed: lint, Debug APK assembly, unit tests, KVM acceleration, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- The compile issue in Build #1033 was one stale `fitButton` reference in `RainPlayerView.kt`; it was removed in `cc2acfe`, and exact-head Build #1034 passed.
- This automated result does not establish physical-device playback, popup behavior, visual acceptance, or cross-site compatibility. Phase 6 remains Not run until an authorized 0.1.7 update is installed and its version is recorded.
- HLS Live Offline capture and HLS separate audio/subtitle Offline rendition parity remain explicit implementation gaps. Do not report the entire Offline Video parity scope as complete.
- PR #83 remains Draft/open/unmerged. No Official APK/Release, merge, Keystore, Signing Certificate, application ID, Release workflow, or direct `main` change is authorized by this verification update.


## 11. CEO approval — hybrid Offline HLS package storage — 2026-12-01

Approved architecture for PR #83:
- Keep MP4/WebM as single files.
- Store HLS VOD and Live as managed local HLS packages with playlists, media segments, initialization maps, and supported alternate audio/subtitle renditions.
- Use the existing VideoRepository, HlsDownloadService, HlsSegmentDownloader, and shared RAIN Player. No parallel Player/database/repository/transfer manager.
- Live capture begins only after explicit acceptance, includes only subsequently observed segments, de-duplicates overlapping windows, and finalizes on Stop/end.
- READY requires complete package graph and integrity validation plus successful shared-player open.
- Preserve all existing URL/DNS/socket security, DRM/authentication/paywall/token restrictions, no-WebView-credential-forwarding rule, retention, Like/Unlike, and explicit post-reboot Resume behavior.
- Implementation and CI are authorized on PR #83. This does not authorize merge, Official APK/Release, Keystore/signing changes, Release workflow changes, or physical-device testing before the authorized 0.1.7 update is installed.


## 12. PR #83 — CEO-approved HLS Package implementation status — 2026-12-01

The CEO approved the hybrid HLS Package architecture and authorized implementation on the existing PR #83 branch.

- MP4/WebM remain single-file assets and keep their existing DownloadManager path.
- HLS VOD and HLS Live are packaged as managed local HLS playlists and media assets. Supported video variants, separate audio renditions, and subtitle renditions are retained in the local master playlist.
- HLS Live capture starts only after the existing explicit user confirmation, captures from the accepted start point forward, and exposes a notification action to stop and finalize. Missing sequence windows fail closed rather than silently creating a discontinuous READY package.
- Package READY requires complete local playlist-reference validation, managed-path validation, non-empty asset checks, and a stored package-tree SHA-256. Offline playback opens the local master playlist in the existing shared Media3/RainPlayerView path.
- Reuses HlsPlaylistFetcher, HlsHttpClient, HlsSegmentDownloader, HlsDownloadService, VideoRepository, and the existing shared Player. No second Player, repository/database, or transfer manager.
- Existing AES-128 identity support remains limited to the already-supported non-DRM path. SAMPLE-AES, DRM/session keys, tokenized/private URLs, authentication, paywalls, local/private network destinations, byte ranges, Low-Latency/delta playlists, and HLS discontinuity tags remain unsupported.
- Existing legacy HLS single-file MP4 records remain playable. Replaced legacy HLS MP4 files are removed only after the new package passes validation.
- Historical snapshot before the integrated HLS source-review pass: Build #1060 (run 46606689169) was pending on code head `c7d0585244ed3df5c7adb7c6f3efb133b935b01e`. This status is superseded by Section 13.
- Physical-device acceptance remains Not run until the authorized 0.1.7 update is installed and its version/build recorded. PR #83 remains Draft/open/unmerged; no Official APK/Release or signing/release workflow change is authorized.


## 13. PR #83 — HLS Package source review and current verification status — 2026-12-01

This section supersedes the older implementation-status statements in Sections 8, 10 and 12 that described HLS Live Offline capture and separate HLS audio/subtitle Offline rendition parity as not implemented. Those statements remain historical snapshots from before the CEO-approved HLS Package architecture was implemented.

- **Current branch:** `feature/youtube-like-player-takeover-0.1.7`; PR #83 remains Draft/open/unmerged.
- **Source/document status:** the current PR #83 branch contains the synchronized HLS implementation and project documents. The latest exact-head Android Build must be green on the latest PR commit; check PR #83 for live status.
- **OV-28 source implementation:** HLS VOD packages preserve parsed supported video variants and separate AUDIO/SUBTITLES renditions with local playlists, verified segments and initialization maps. MP4/WebM remain single-file DownloadManager transfers.
- **OV-29 source implementation:** HLS Live capture starts only after explicit consent, captures post-consent media windows, de-duplicates by media sequence, resumes from committed local playlists, and finalizes on explicit Stop/end. Sequence gaps, regression/overflow and changed rendition sources fail closed.
- **Package integrity:** local package master/media playlist roles, rendition groups, subtitle URI presence, finite ENDLIST placement, local references, managed paths, non-empty files and package-tree SHA-256 are checked before the repository READY transition.
- **Crash safety:** capture state, playlists and copied package assets are written to same-directory temporary files and replaced by rename only after complete writes; the previous committed file is not deleted first.
- **Source review fixes:** malformed single-media master serialization; malformed/empty/nested playlist acceptance; dangling rendition groups; blank in-band AUDIO URI handling; rendition matching; variable substitution and invalid rendition attributes; live source fingerprint and sequence recovery; non-atomic file replacement.
- **Regression coverage:** tests added for malformed/empty masters, dangling rendition groups, invalid rendition attributes, nested/unfinished media playlists and missing subtitle playlist URIs.
- **Reused architecture:** existing `VideoRepository`, `HlsDownloadService`, `HlsSegmentDownloader`, `HlsHttpClient`, `RainPlayerView` and Media3 engine. No second Player, database/repository or transfer manager.
- **Security boundary:** no DRM/SAMPLE-AES decryption, authentication/paywall/token/private-network/Cloudflare bypass, or WebView cookie/Authorization forwarding. Existing direct MP4/WebM path, app identity, signing and Release workflow remain unchanged.
- **Verification boundary:** Build #1069 on the older head is historical evidence only. The final docs/code head must pass exact-head CI before GitHub development can be considered complete; check the latest PR #83 status rather than relying on historical runs.
- **Shared-player READY gate implemented:** HLS package completion first persists `PENDING_PLAYER_VALIDATION`. `VideoLibraryActivity` allows the pending package to be opened through the existing `VideoPlayerActivity` and shared `RainPlayerView`; only the shared Media3 `onPlaybackPrepared` callback invokes `VideoRepository.markReadyPackage`. That method revalidates the managed package graph, size and SHA-256 before transitioning to `READY`. Playback failure marks the pending package corrupted instead of READY. This satisfies the approved ordering without a second Player/engine.
- **Physical-device acceptance:** still Not run. Do not test until the authorized 0.1.7 update is installed over the existing RAIN installation and installed version/build are recorded; then execute Phase 6 A–F plus HLS-P01–P05/HLS-L01–L08.
- **Approval boundary:** no PR merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow or direct `main` change is authorized.


## 14. Shared-player validation gate correction — 2026-12-01

- The earlier Section 13 statement that successful Media3 prepare-before-READY was unresolved is superseded by the current implementation on PR #83.
- `VideoStatus.PENDING_PLAYER_VALIDATION` is persisted after structural HLS package validation. The pending item is visible and can be opened through the existing shared offline Player.
- `RainPlayerView` calls `onPlaybackPrepared` only after Media3 reaches `STATE_READY`. `VideoPlayerActivity` then calls `VideoRepository.markReadyPackage`; that repository method rechecks managed path, package size and SHA-256 before setting `READY` and starting the retention clock.
- If the shared Player reports an error before successful preparation, the pending package is marked corrupted and is not promoted to READY. No second Player, engine, repository, database or transfer manager is introduced.
- The unit regression `repositoryMarksOnlyValidatedHlsPackageReady` verifies the repository cannot transition directly from a transfer state to READY and must pass through `PENDING_PLAYER_VALIDATION` first. Runtime Media3 and device behavior remain subject to exact-head CI and Phase 6 physical-device acceptance.
- Latest exact-head CI and source commit must be recorded after this documentation synchronization. Physical-device acceptance remains Not run until the authorized 0.1.7 update is installed and recorded.

## 15. PR #83 — HLS Live recovery and package graph hardening — 2026-12-01

This update extends Sections 13–14 and preserves their historical implementation/verification records.

- **Reviewed implementation source head:** `6d632b5e3930fde86505478f601fb7a0a244a67f` on `feature/youtube-like-player-takeover-0.1.7`.
- **Live recovery integrity:** committed local media playlists are now reconstructed only when every segment filename matches the expected contiguous media-sequence number, every segment exists inside the managed package, every referenced initialization map exists, the playlist header/media-sequence are valid, and ENDLIST (when present) is final. Missing/out-of-order assets fail closed instead of being silently skipped.
- **Recovery state integrity:** a malformed persisted per-rendition baseline is rejected. A previously committed rendition playlist cannot be resumed if its capture baseline is absent or invalid.
- **Package graph integrity:** HlsPackageValidator now rejects any package file not reachable from the local master/media playlist graph, except the known `capture.properties` metadata file. This prevents stale rendition folders and orphan media assets from being included as if they belonged to the completed package.
- **Regression coverage:** added tests for missing and out-of-order Live segments, missing initialization maps, trailing ENDLIST entries, and unreferenced package assets. Earlier malformed-master, dangling-group, invalid-rendition, nested-playlist and READY-gate tests remain.
- **CI history:** Build #1102 failed because the package digest used the unavailable `java.lang.Long.SIZE` constant. The implementation now uses `java.lang.Long.BYTES`. Build #1123 (run `46623137885`) was queued for source head `6d632b5e3930fde86505478f601fb7a0a244a67f`; no pass is claimed until its result is confirmed. Documentation changes require a new exact-head CI run.
- **Scope and safety:** MP4/WebM DownloadManager behavior, existing player/repository architecture, URL/DNS/socket security, DRM/authentication/paywall/private-source restrictions, Keystore, Signing Certificate, application ID and Release workflow remain unchanged.
- **Acceptance separation:** GitHub source review and documentation work do not count as physical-device acceptance. HLS-P01–P11/HLS-L01–L10 and Phase 6 A–F remain Not run until the authorized 0.1.7 update is installed and its installed version/build is recorded.
- **Approval boundary:** PR #83 remains Draft/open/unmerged. No merge, Official APK or GitHub Release is authorized.


### Exact-head CI correction — 2026-12-01

- Build #1123 (run `46623137885`) failed at Kotlin compilation because the baseline check referenced `existingPlaylist` outside its scope.
- Fixed by defining the rendition-local playlist path inside the Live polling loop in commit `be728e758714d222fe13b9954ea7ff4e2ef9251a`.
- Build #1129 (run `46623953842`) was queued on that corrected source head. The later documentation commits require the final exact-head run to pass before Gate 2 can be checked.

### Persisted Live-mode recovery correction — 2026-12-01

- A further integration review found that a Live HLS source can become a finite VOD playlist while RAIN is closed. Re-detecting only the current playlist type could then switch a previously accepted Live capture into full VOD download and include pre-consent history.
- Fixed on PR #83: persist `mode=live` atomically in managed `capture.properties` before Live package preparation; `HlsDownloadService` checks the persisted marker before current-source classification. A Live task remains a Live capture after stream end and resumes only from its committed post-consent sequence baseline.
- A conflicting/corrupt mode fails closed. A task cannot silently switch between Live and VOD capture modes.
- Regression test `persistedLiveCaptureIntentSurvivesServiceRecoveryAndCannotSwitchMode` verifies the marker and mode guard.
- Android Build #1140 (run `46625474649`) was running on source head `50cf1feb3d30ade5fd8589f3b9a2a8bd2cc5c8bc`; the final exact-head CI after documentation synchronization remains required. Physical-device acceptance remains separate and Not run.

## 16. PR #83 — lifecycle correction, synchronized project status, and exact-head CI — 2026-12-01

This section is the latest status snapshot and supersedes earlier pending/running/cancelled CI statements in Sections 8–15 where they refer to earlier commits or runs. Historical records are retained.

- Current candidate: RAIN Browser 0.1.7, versionCode 8, branch feature/youtube-like-player-takeover-0.1.7.
- Latest source head: 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- Offline Player lifecycle correction: VideoPlayerActivity defers Player creation/start until the Activity enters onResume. If validation finishes earlier, one pending start is retained and consumed on resume. If the Activity is destroyed first, the pending start is cleared. The existing shared RainPlayerView / Media3 path and HLS PENDING_PLAYER_VALIDATION → READY integrity gate remain unchanged. Source commit: 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- Exact-head CI: Android Build #1161, run 46628478957, completed successfully on the exact source head after rerunning the failed job. Successful latest-attempt job 142578135728 reports every step successful: JDK/SDK setup, Robolectric runtime preparation, lint + debug APK build, unit tests, KVM verification, Android 16 instrumentation, install/launch smoke, and diagnostics upload. The first attempt's Maven Central HTTP 429 was transient dependency rate limiting; the rerun passed. Gate 2 is passed for this exact source head.
- Branch integration: comparison with main reports ahead_by=335, behind_by=0. The candidate is based on main commit 1014f153728ffd18a9a4497d9fdc02b617a795d4.
- Candidate identity: app/build.gradle.kts declares application ID com.rain.browser, versionName 0.1.7, and versionCode 8. README records Android 16/API 36, JDK 17, AGP 9.5.2 and Gradle 9.6.0.
- Gate status: GitHub implementation/source review (Gate 1) and exact-head automated verification (Gate 2) are complete for the reviewed candidate head. Gates 3–5 and consolidated Phase 6 physical-device acceptance remain Not run until an authorized 0.1.7 update is installed over the existing app and its installed version/build are recorded.
- Saved Pages boundary: P5-06's dedicated isolated Viewer/ContentProvider implementation is present and covered by the passing automated candidate workflow. Actual target-device WebView-provider MHTML rendering, embedded-resource fidelity, and provider/security behavior remain physical-device acceptance items; this is not a device/security sign-off.
- Neon UI boundary: PR #82 was squash-merged with CEO approval as 1014f153728ffd18a9a4497d9fdc02b617a795d4. Automated/source coverage is separate from CEO visual acceptance, which remains pending the authorized device update.
- Protected constraints remain active: no PR #83 merge, no Official APK/GitHub Release, no Android Keystore or Signing Certificate replacement, no application ID change, no Release workflow change, and no direct main modification is authorized by this status update.
- PR #83 remains Draft/open/unmerged. Physical-device acceptance is a separate workstream and is not counted against GitHub development completion.


## 17. CEO-approved 0.1.7 update preparation — 2026-12-01

- CEO explicitly approved the narrowly scoped update to `.github/workflows/android-release.yml` on `feature/youtube-like-player-takeover-0.1.7`: expected `versionName` changes from `0.1.6` to `0.1.7`, expected `versionCode` from `7` to `8`, and generated APK / checksum / Release title and notes are aligned to `0.1.7`.
- Workflow change commit: `7043d5dcdd537fb8e57b26b0cda508bbedae65ae`.
- No workflow trigger, permission, concurrency, signing-secret, Keystore restoration, certificate SHA-256 verification, APK signing, identity verification, artifact upload, or publish condition was changed. Release publication still occurs only for `refs/tags/v*`.
- Existing in-app updater is present and enabled in the candidate: `UpdateGateActivity` is the manifest Launcher Activity and `AUTO_UPDATE_ENABLED = true`. It checks the latest published GitHub Release, reads `rain-update.json`, downloads the named APK, verifies SHA-256, application ID, version code/name and the pinned Signing Certificate SHA-256, then invokes Android Package Installer for user confirmation.
- Auto Update implementation was inspected and not otherwise modified. This work only aligns the existing release asset naming/metadata with the 0.1.7 candidate.
- Exact-head CI is required after these workflow/documentation commits. No signed APK has been built or published by this change. No GitHub Release, Official APK, PR merge, `main` change, Keystore replacement, Signing Certificate replacement or application ID change is authorized.
- Physical-device update acceptance remains Not run. After a separately authorized 0.1.7 installation is available, record the installed version/build and test both manual installation over 0.1.6 and the in-app update path without uninstalling the existing app.


### Auto Update download reliability correction — 2026-12-01

- Review of `UpdateGateActivity` found that the shared OkHttp client applied a 15-second total call timeout to APK downloads. This could abort a valid APK download on slower mobile connections even though the updater allows APKs up to 512 MiB.
- Added a dedicated APK download client with a 30-second idle-read timeout and no short total call timeout. The metadata/release client retains its existing short timeouts.
- Existing APK maximum-size enforcement, SHA-256 verification, package/version identity checks, pinned Signing Certificate SHA-256 check, and Android Package Installer confirmation remain unchanged.
- Source commit: `aeebe9a01c96734dcd445d7da6dfb1cac99433eb`; documentation commit follows. Exact-head CI and physical-device update acceptance are still required.


## 18. Current PR #85 / PR #87 integration and post-update acceptance — 2026-12-02

This section supersedes older statements in this document that PR #87 remains open/unmerged or that the Player implementation and exact-head CI are still pending. Historical records remain unchanged.

- PR #85 Neon UI implementation is merged; Android Build #1185 passed on its exact source head. Physical-device visual acceptance and the documented high-detail mascot/cityscape artwork gap remain separate.
- PR #87 shared RAIN Player compatibility/fullscreen handoff is merged at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`; Android Build #1294 passed on its exact PR head.
- Supported Online fullscreen takeover is immediate after validated source/pause confirmation; the former five-second Save Offline prompt is not part of takeover. Save Offline remains a separate explicit action.
- The FFmpeg extension is an audio fallback only; no universal video decoder or general demuxer is added. Follow `docs/RAIN_VIDEO_PLAYER_SPEC.md` Section 25 for limits and evidence.
- Current app metadata remains 0.1.7/versionCode 8. The previously confirmed phone installation predates PR #87. Do not run Phase 6 until a newer authorized update is prepared, installed over the existing app, and its version/build is recorded.
- The corresponding-source/relinking, same-location source offer, notices/terms and codec-patent gates remain open for public distribution. They do not authorize changes to the Release workflow.
- PR #88 is documentation-only. Exact-head Build #1305 passed on its preceding head `72513aa6ef092637dda0892f1ce1748d3dd9499f`; any new documentation commit requires fresh exact-head CI.
- Preserve the existing Keystore, Signing Certificate, application ID, version metadata and Release workflow. No PR merge, Official APK or GitHub Release is authorized by this status update.


## 39. Owner-approved 0.1.8 download/update preparation — 2026-12-02

This section supersedes earlier status snapshots above where they conflict with the current GitHub state. Preserve prior sections as historical records.

### Standing authorization rule

The owner's instruction **“prepare the app for download/update”** or **“make the latest app version ready to download”** is explicit authorization to complete all normal, necessary work directly related to producing and delivering a verified update candidate. This includes related documentation, code/configuration fixes, branch/PR work, CI, merge after required checks, signed APK build, signature/version/checksum verification, artifact preparation and update acceptance. Do not ask for repeated approval for each directly related step.

This authorization is limited to the requested update. It does not authorize unrelated features or bypass any CI, security, signature, licensing or distribution gate.

### Protected requirements

- Keep the original Android Keystore and Signing Certificate unchanged; verify the pinned certificate SHA-256.
- Keep `applicationId=com.rain.browser` unchanged.
- Preserve the existing Release workflow structure and tag-only publication condition, except narrowly required version alignment or specifically approved update-preparation changes.
- Do not expose signing secrets; do not uninstall the installed app or clear its data.
- Use branch/PR and record evidence. Merge directly related PRs only after all required CI checks succeed.
- A workflow artifact is a manual-download candidate, not an Official GitHub Release. The in-app updater checks the latest published GitHub Release and `rain-update.json`; artifact-only delivery does not make the updater see the candidate.
- Public distribution remains subject to the corresponding-source/relinking, notices/terms and codec-patent review recorded in `docs/THIRD_PARTY_LICENSES.md`. Do not bypass unresolved compliance gates.
- Physical-device acceptance is separate from GitHub progress and occurs after the candidate is available; update over the existing app and record before/after versions.

### PR #89 / 0.1.8 candidate

| Item | Verified state |
|---|---|
| PR | [#89](https://github.com/phukthaisongp1-collab/Rain/pull/89) — merged |
| Merge commit / main head | `22d0193dd00747a05a598d8a4d5aeb258882613f` |
| Version Name | `0.1.8` |
| Version Code | `9` |
| Application ID | `com.rain.browser` |
| Changed files | `app/build.gradle.kts`; `.github/workflows/android-release.yml` |
| Android Build | #1312 / run `46743211791` — in progress when this entry was written |
| Signed Release Verification | run `46743211735` — in progress when this entry was written |
| Signed APK artifact | Pending successful signed workflow and artifact verification |
| Official GitHub Release | Not created by this preparation entry |
| Physical-device acceptance | Pending candidate delivery and owner installation over existing app |

### Required completion evidence

1. Both main-branch workflows finish successfully; inspect all required steps.
2. Signed workflow confirms the original certificate SHA-256 `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592` and the expected app ID/version.
3. Retrieve artifact `rain-signed-release-apk`; record artifact ID, run ID, commit, APK filename, byte size and SHA-256. Verify the APK itself, not just the artifact label.
4. Provide the owner with a working download artifact and safe manual update instructions.
5. Record device model/Android version, old installed version, updated version/build, install outcome and applicable acceptance results. Never uninstall or clear data.
6. Wait for the owner's review before starting the next feature PR.

Historical status in earlier sections remains historical; use this section plus live GitHub workflow state as the current 0.1.8 checkpoint.


## 40. Owner decision — Auto Update paused; manual APK delivery only — 2026-12-02

**Current direction:** Auto Update development and testing are paused until the owner explicitly resumes them. The RAIN 0.1.8 delivery task is limited to preparing a signed APK for manual download and manual installation.

- Do not develop, refactor, enable/disable, troubleshoot or test Auto Update as part of this task.
- Pausing development does not authorize changing the existing updater's Feature Flag, Launcher Activity, runtime behavior or implementation. Do not modify these without a separate specification.
- Do not add Latest Release discovery, `rain-update.json` handling, update prompts, automatic download or installer-launch work to this task.
- Continue the signed manual APK pipeline with the original Keystore and Signing Certificate, unchanged app ID, correct version metadata, signature verification and SHA-256 checks.
- Install over the existing RAIN app for device acceptance. Never uninstall or clear app data.
- CI, signing, security and legal/source-distribution gates remain mandatory. Public release gates are not waived.
- Once the 0.1.8 manual APK is verified, deliver the download route and record phone acceptance separately. Wait for the owner's review before resuming Auto Update or unrelated feature work.

This section supersedes earlier tracker statements that Auto Update was active work for the current candidate. Historical implementation details remain as records only.


## 41. Current pre-update readiness — 2026-12-04

This section supersedes stale 0.1.7 / PR-open status snapshots above while preserving them as historical records.

- Owner-confirmed installed app: RAIN Browser 0.1.8 / versionCode 9 / `com.rain.browser`.
- Current `main`: `f9491d79df3d462db8becd4bef59e9aa2004ca57`; PR #93 is merged; no implementation PRs are open. PR #95 is the documentation-only readiness synchronization.
- Android Build #1419 / run `47009008383` and Signed Release Verification #34 / run `47009008591` passed on the exact merge commit. The signed artifact is still 0.1.8 / code 9 and is not a higher-version update.
- Next candidate target is planned as 0.1.9 / versionCode 10, but version metadata is not changed and no candidate has been built.
- Auto Update remains paused for development/testing. Manual signed Actions artifact remains the test/update route; no new Official APK/GitHub Release has been published for the current 0.1.8 candidate (the older v0.1.6 release remains).
- RAIN Player website acceptance (seven sites) and all physical-device Phase 6 batches remain Not run until the one authorized higher-version candidate is installed and recorded.
- Public distribution remains blocked by the open LGPL corresponding-source/relinking, same-location source offer, notice/terms and codec-patent gates. Do not bypass these or change the Release workflow.
- Follow [RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md](RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md) for the ordered pre-update work queue. Do not start device tests early or create interim phone updates.


### Candidate version/signing gate — 2026-12-04

- The existing `.github/workflows/android-release.yml` hardcodes versionName `0.1.8` / versionCode `9` in verification and release-asset steps. A 0.1.9 / code 10 Gradle change would fail Signed Release Verification unless those workflow values change.
- The owner rule prohibits changing the existing Release workflow. Do not modify workflow or version metadata to work around this conflict.
- A local Termux signature or separate candidate workflow alone cannot prevent the existing `android-release.yml` from running and failing on a main-branch version bump.
- The only route to merge 0.1.9 / code 10 while keeping main CI green is an explicit owner-approved update of only the version-specific expected values and asset/release naming in `android-release.yml`, preserving its workflow structure and steps. Without that narrow approval, keep version metadata unchanged and stop candidate preparation.
