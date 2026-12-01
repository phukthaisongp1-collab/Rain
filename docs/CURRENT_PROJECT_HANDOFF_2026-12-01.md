# RAIN Browser — Current Project Handoff

**Report date:** 2026-12-01  
**Repository:** phukthaisongp1-collab/Rain  
**Application:** RAIN Browser  
**Installed version confirmed by owner:** **0.1.7**  
**versionCode:** **8**  
**applicationId:** **com.rain.browser**  
**Platform:** Android 16 / API 36  
**Build environment recorded in project:** JDK 17, Gradle 9.6.0  
**Status:** Current continuation brief for the next GPT / PM / Developer

> Read this document first when resuming the project after a ChatGPT interruption. Then read the mandatory working rules and the relevant feature specification. This brief is a dated handoff snapshot, not a replacement for checking live GitHub state when the next task requires it.

---

## 1. Current app and repository state

- The owner confirmed that RAIN Browser **0.1.7 (versionCode 8)** has been installed/updated on the target Android phone.
- The integrated source currently includes the work delivered through PR #83.
- Latest merged PR: **#83**, merge commit **551fe5a141daa0fd3caa764bcd4c89ae64cb64bf**.
- PRs **#78, #79, #80, #81, #82 and #83** are merged.
- Do not infer that all app behavior has passed real-device acceptance merely because the app is installed or CI passed.

### Latest verified CI / signed artifact

| Item | Result |
|---|---|
| Android Build | **#1176 — Success** |
| Build run ID | 46644303564 |
| Signed Release Verification | **#29 — Success** |
| Signed verification run ID | 46644303631 |
| Source commit | 551fe5a141daa0fd3caa764bcd4c89ae64cb64bf |
| Workflow artifact | rain-signed-release-apk |
| Artifact ID | 15486956733 |
| Delivered APK | rain-0.1.7.apk |
| APK size | 11,969,491 bytes |
| SHA-256 | f1352e275f9673dc9dbc080fb0837c5ebd2141f09cd1ea3b56ed9f0bee1fe162 |

The signed APK was delivered from a GitHub Actions artifact for manual installation. It was **not** an Official GitHub Release.

### Official Release status

- At the time of this report, GitHub Releases had no v0.1.7 tag/release.
- Latest published GitHub Release observed was **v0.1.6**.
- Do not create a tag, publish an Official APK, or create a GitHub Release without explicit owner approval.

---

## 2. Work merged through PR #83

| PR | Scope | Current status |
|---|---|---|
| #78 | Android 16 process detection CI stabilization | Merged |
| #79 | CI/merge documentation | Merged |
| #80 | CI/merge documentation | Merged |
| #81 | Restore Google Search homepage behavior | Merged |
| #82 | Neon Kawaii theme refinement across app screens | Merged |
| #83 | RAIN Player / website playback takeover / Offline Video integration and HLS package work | Merged |

PR #83 included the approved shared Player and Offline Video implementation, including supported MP4/WebM and HLS flows. Keep the documented source, DRM, authentication, paywall, token, private-network, and WebView credential boundaries intact. Do not expand formats or architecture without a new approved specification.

---

## 3. Current feature inventory — source presence, not device sign-off

The repository source includes the following app areas/features:

- Android WebView browser and tab management.
- Private browsing / isolated browsing process.
- Bookmarks, history, downloads, and saved pages.
- Google homepage/search behavior and search-engine settings.
- Desktop/mobile site mode, zoom, site permissions, and existing protection controls.
- Neon Kawaii / cyberpunk visual theme across RAIN-owned UI.
- Shared RAIN Video Player using Media3.
- Supported website video detection and consent-based fullscreen playback takeover.
- Offline Video flows for direct MP4/WebM and supported HLS VOD/Live package handling.
- Player timeline semantics: red played position and gray actual buffered-ahead media.
- Offline package integrity validation and shared-player readiness gate.
- PiP and existing playback lifecycle handling.

**Important:** This list records source-level implementation areas. It does not claim every feature has been fully exercised or accepted on the owner's physical device.

---

## 4. Two separate workstreams — do not combine progress

### A. GitHub development

- PRs #78–#83 are integrated.
- Android Build #1176 passed.
- Signed Release Verification #29 passed.
- The signed 0.1.7 APK artifact was produced and delivered.
- The approved implementation scope through PR #83 is complete at repository/CI level.

### B. Physical-device acceptance

The owner confirmed installation of 0.1.7, but no complete, itemized device test report has yet been recorded.

Still requiring recorded device evidence include the applicable items in:

- Phase 6 checklist, batches A–F.
- Player acceptance E63/E64.
- HLS-P and HLS-L scenarios.
- Saved Pages MHTML rendering using the actual Android WebView provider.
- Visual, accessibility, responsive layout, and touch behavior.
- Playback, source handoff, background/resume, recovery, and OEM-specific behavior.

Do not mark these tests passed until the owner/tester supplies actual results. Do not deduct device testing from GitHub development progress.

---

## 5. Current next step

**Do not start by reopening or auditing every old PR.**

The next GPT/Developer should:

1. Read this handoff document.
2. Read docs/RAIN_WORKING_RULES_AND_TRACKING.md in full.
3. Read docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md and the specification for the requested feature.
4. Ask the owner for the remaining issues observed after installing 0.1.7, unless those issues are already present in the current conversation.
5. Record each issue and map it to an existing task/spec. Avoid duplicate tasks.
6. If a necessary behavior is unclear or conflicts with an approved spec, ask one focused clarification before coding.
7. Implement only the latest owner/PM-approved scope, using a branch and PR. Update the tracker with files, commits, tests, CI evidence, limitations, and next step.
8. Keep device acceptance separate and schedule the consolidated device pass after the approved update under test is installed and its version/build are recorded.

---

## 6. Mandatory safety and owner-approval boundaries

These restrictions remain active:

- Never replace, regenerate, or modify the original Android Keystore.
- Never change the original Signing Certificate.
- Never change applicationId com.rain.browser.
- Never change the established Release workflow without explicit approval.
- Never modify main directly; use the approved branch/PR process.
- Never merge a PR without explicit owner approval.
- Never create or publish an Official APK or GitHub Release without explicit owner approval.
- Do not uninstall the existing app or clear its data as a workaround.
- Do not expose signing secrets in source, logs, or documentation.
- Do not claim a build, test, signing check, release, merge, or device test passed without evidence.
- Do not expand the approved video formats or bypass DRM/authentication/paywall/token/security boundaries.

### Auto Update caution

Updater-related implementation exists in the repository, but implementation presence is not permission to change or test it. The 0.1.7 artifact delivered in this handoff was installed manually. Follow the owner's latest explicit instruction before doing any Auto Update work.

### Deferred / out of scope unless newly approved

- Translate Page.
- Reading Mode.
- Any additional video format/decoder beyond the approved support matrix.
- Unrelated older open PRs and feature branches.

---

## 7. Documentation status and historical records

Some older sections in the master tracker and working-rules document contain historical snapshots that still describe PR #83 as Draft/open/unmerged or 0.1.7 as awaiting installation. Those statements were accurate at the time they were written but are superseded by this handoff dated 2026-12-01 and Section 39 of the master tracker.

Preserve those historical records for auditability. For future status changes, add a dated superseding section rather than silently rewriting historical evidence.

---

## 8. Quick continuation instruction for the next GPT

> You are continuing the RAIN Browser project in repository phukthaisongp1-collab/Rain. The owner has installed RAIN Browser 0.1.7 (versionCode 8, applicationId com.rain.browser). PRs #78–#83 are merged; latest merge commit is 551fe5a141daa0fd3caa764bcd4c89ae64cb64bf. Android Build #1176 and Signed Release Verification #29 passed on that commit. The signed 0.1.7 APK was delivered as a GitHub Actions artifact, not an Official GitHub Release; v0.1.7 was not published as an Official Release at handoff time. GitHub development through PR #83 is complete, but physical-device acceptance is not fully evidenced. Read this handoff, docs/RAIN_WORKING_RULES_AND_TRACKING.md, the master tracker, and the relevant feature spec before continuing. Ask for or use the owner's latest post-update bug list. Work only on approved scope, use a branch/PR, and do not merge, publish, change signing identity, application ID, or Release workflow without explicit approval. Do not repeat the entire historical audit unless the requested task requires it.


---

## 9. Owner-approved RAIN Player fullscreen handoff correction — 2026-12-01 21:32 ICT

This section supersedes older statements in this handoff and the Player specification that require a five-second Save Offline prompt before Online fullscreen takeover.

- Current development branch: `fix/player-fullscreen-handoff-0.1.8`.
- Base: `main` at `aa004b5d5d65d7d9bce4b90864b99dea88cefc0a`.
- Online inline playback remains in the website player. Entering native WebView fullscreen immediately attempts to hand off supported media to the existing shared RAIN Player.
- Both event orders are handled: an already-known source is handed off when fullscreen starts; a source message received after fullscreen starts triggers the same handoff.
- No five-second wait or Save Offline prompt is part of playback takeover. Offline saving remains a separate explicit user action.
- The exact source is still validated and the website video must confirm it has paused before the native Player replaces it. Unsupported sources remain in website playback.
- Offline playback continues to use the existing shared RainPlayerView / PlayerEngine / Media3 implementation.
- MainActivity implementation and the Player spec/offline plan have been updated on the branch. Exact-head CI, PR review and physical-device acceptance are pending.
- PR #86 is a separate documentation PR and remains open/unmerged at the time of this handoff. Do not merge any PR without explicit approval.
- Preserve the Android Keystore, Signing Certificate, application ID, Release workflow and existing architecture. Do not publish an Official APK/GitHub Release without separate explicit approval.


## 10. CEO-approved RAIN Player broad format compatibility — 2026-12-01

- Owner approved Media3 + FFmpeg Extension (Option B), broad compatibility scope.
- The approved specification and pre-implementation plan are Section 23 of `docs/RAIN_VIDEO_PLAYER_SPEC.md`.
- This is planning/specification only: no FFmpeg dependency, native binary or decoder code is included in this documentation update.
- Media3's official FFmpeg extension is an audio renderer only, not a universal video decoder or demuxer. Container/video compatibility remains extractor-, codec-, profile-, device- and ABI-dependent.
- Complete source/toolchain/decoder pinning and LGPL/GPL/nonfree, source/relinking/notice and codec patent review before packaging binaries.
- Keep the existing shared Player architecture and all protected source/download/security boundaries. No second engine, DRM/access-control bypass, signing/release changes, APK publication or PR merge is authorized.
- PR #87 remains the working Player branch for consolidating approved Player changes before one review/merge decision.


## 11. RAIN Player broad compatibility implementation authorization — 2026-12-01

The owner superseded the Section 10 planning-only boundary and authorized implementation of all related files. This section also supersedes the earlier Section 6 bullet that deferred any expansion beyond the approved video-format matrix; the current approved scope is recorded in Section 24 of `docs/RAIN_VIDEO_PLAYER_SPEC.md`.

- FFmpeg audio extension integrated in the existing Media3 engine using the pinned FlowVid AAR, SHA-256 verification and pinned source/toolchain evidence.
- Audio decoder coverage: AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD. Platform renderers remain preferred; no FFmpeg video decoder or GPL/nonfree component is included.
- Expanded direct file container validation and SAF local video picker use the existing shared RAIN Player. Direct offline downloads remain pending until successful Media3 prepare and second SHA-256/path/container validation.
- License texts and in-app Settings license viewer are included. Public release remains blocked pending final LGPL Section 6 and codec patent review.
- Exact latest-head CI and physical-device acceptance are pending separately. No merge, Official APK, GitHub Release, signing or release-workflow change is authorized.
- Authoritative implementation record: Section 24 of `docs/RAIN_VIDEO_PLAYER_SPEC.md`.
