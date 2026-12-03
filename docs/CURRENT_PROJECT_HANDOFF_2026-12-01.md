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



## 12. Current continuation checkpoint — 2026-12-02 (supersedes earlier pending CI snapshots)

This section is the latest verified handoff checkpoint for continuity across ChatGPT freezes, app restarts or a different GPT/Developer taking over. Always check the live PR and workflow state before making a new change.

### Verified GitHub state

- Repository: `phukthaisongp1-collab/Rain`.
- Active Player PR: [#87](https://github.com/phukthaisongp1-collab/Rain/pull/87), open, not merged, mergeable=true at the time of this checkpoint.
- Branch: `fix/player-fullscreen-handoff-0.1.8`.
- Exact PR head verified: `720e33f351546004e0467d83dea68cadc1cad94a`.
- PR #87 scope: immediate Online fullscreen handoff, shared Player seeking, Media3 + pinned FFmpeg audio fallback, broader local/container handling, local video picker, offline file validation and licensing notices.
- Android Build #1292 / run `46721097630`: completed with conclusion SUCCESS on the exact PR head above.
- Verified CI steps: lint + Debug APK assemble, unit tests, KVM verification, Android 16 instrumentation, install/launch smoke tests and diagnostics upload. All job steps completed successfully.
- PR #86 (UI redesign report) remains open and unmerged. Do not assume it has been merged.
- PR #85 UI implementation is merged; physical-device visual acceptance remains separate.

### Current completion assessment

- **GitHub source/CI:** latest verified PR #87 head passes the listed CI workflow.
- **License/distribution gate:** NOT fully signed off. Final LGPL Section 6 corresponding-source/relinking review and codec patent review remain outstanding. CI checksum verification does not independently rebuild the upstream AAR from source.
- **Physical-device acceptance:** NOT performed/recorded for this candidate. Must occur only after an owner-authorized update is installed over the existing app.
- **Merge/release:** PR #87 is NOT merged. No Official APK/GitHub Release is authorized or published by this checkpoint.
- **No claim of universal media compatibility:** FFmpeg in this build is an audio fallback only (AC-3, E-AC-3, DTS/DTS-HD, MLP, TrueHD). It adds no FFmpeg video decoder or container demuxer. Actual video support remains dependent on Media3 extractors, Android codecs, profiles, ABI and device.

### Mandatory next steps for the next GPT/Developer

1. Read this handoff, `docs/RAIN_WORKING_RULES_AND_TRACKING.md`, `docs/RAIN_VIDEO_PLAYER_SPEC.md` Sections 23–24, `docs/RAIN_OFFLINE_VIDEO_PLAN.md` Section 27, and `docs/THIRD_PARTY_LICENSES.md`.
2. Refresh live PR #87 metadata, exact head SHA, changed files and workflow runs before editing; do not rely on this dated snapshot alone.
3. Complete a source-based LGPL Section 6/relinking and third-party notice audit for the exact pinned FlowVid AAR; separately record codec patent considerations. Do not claim legal clearance without adequate evidence.
4. Review implementation and tests against the owner-approved acceptance criteria. Fix only evidenced issues within the approved scope.
5. Update this handoff and the relevant feature tracker/spec whenever a material task, commit, CI result, limitation or approval changes. Include timestamp, branch, PR, exact SHA, changed files, test evidence, unresolved risks and the next concrete action.
6. Do not merge PR #87 or #86, publish an APK/Release, change signing identity, application ID or Release workflow without separate explicit owner approval.
7. Keep physical-device testing separate from GitHub CI and perform it only after the authorized update is installed.

### Continuity/reporting rule

Because the ChatGPT mobile app may freeze or a conversation may be resumed by another GPT, every substantial work session must leave a durable GitHub handoff update before stopping. At the beginning of a resumed session, the next GPT must read the latest handoff and verify live GitHub state. Never infer that work was completed merely because a previous assistant said it was; use repository commits, PR state and CI evidence.


## 13. PR #87 merged — current Player and licensing checkpoint — 2026-12-02

This section supersedes the pending/open/unmerged PR #87 statements in Sections 9–12 above. Preserve those earlier sections as historical snapshots.

### Merge and exact-head CI evidence

- PR #87: https://github.com/phukthaisongp1-collab/Rain/pull/87
- Title: feat(player): expand shared RAIN Player compatibility and fullscreen handoff.
- Owner explicitly approved the merge on 2026-12-02.
- Squash merge commit: `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`.
- The merged PR head was `a4334cb0b7ae947b774698fb3d1524f31ae144b6`.
- Android Build #1294 / run `46724898697` passed on that exact PR head. Job `142920047824` passed lint, Debug APK assembly, unit tests, KVM verification, Android 16 instrumentation and install/launch smoke tests; all recorded job steps succeeded.
- GitHub confirmed PR #87 closed with `merged=true`; `main` points to merge commit `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4` at this checkpoint.

### Current source-level result and limits

- PR #87 implementation is integrated: immediate supported Online fullscreen handoff, shared Player seeking, pinned FFmpeg audio fallback, broader direct container handling, local video picker, offline file validation gate and license notices.
- The FFmpeg extension remains audio-only for AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD. No FFmpeg video decoder or general FFmpeg demuxer is included. Do not claim universal format support.
- Exact-head CI success is not physical-device acceptance. Device testing remains separate and must follow the authorized update-install sequence in the working rules.
- No APK was generated or published by this merge. No Official GitHub Release was created. No signing identity, application ID, version metadata or Release workflow change was made by this merge.

### Licensing review — source-based engineering findings, not legal clearance

- Upstream release `v1.11.1-1` exists as an immutable GitHub Release. Release target commit: `0df8c0b216e73382d2c7216af07da36e03aee68a`.
- Upstream release AAR SHA-256 matches the RAIN Gradle pin: `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c`. The upstream build-manifest asset digest matches the value recorded in `docs/THIRD_PARTY_LICENSES.md`.
- The release workflow pins Media3 commit `8c6678b657ede1e7883fc164ef73ed483c7796c3`, FFmpeg commit `3f92512fd1fd6f5e6d6eb45a156c352835314d69`, NDK `28.2.13676358`, the five audio decoders and four ABIs. It publishes an AAR, build manifest, checksums and invokes GitHub build-provenance attestation.
- Source review of Media3 `build_ffmpeg.sh` and `CMakeLists.txt` confirms FFmpeg static archives (`avutil`, `swresample`, `avcodec`) are linked into the shared JNI wrapper `libffmpegJNI.so`. This is not a separately replaceable FFmpeg shared-library arrangement; do not assume LGPL Section 6(b) is satisfied.
- The apparent technical compliance route is to satisfy LGPL 2.1 Section 6(a) or another applicable Section 6 alternative. Exact corresponding source must include the pinned FFmpeg source, Media3 JNI wrapper and Java/Kotlin module source, build scripts/configuration and the RAIN work that uses the library, with a usable modify/rebuild/relink path.
- RAIN CI verifies the prebuilt AAR checksum and decoder availability; it does not independently rebuild the upstream AAR from source. A checksum match is provenance/integrity evidence, not proof of corresponding-source or relinking compliance.
- Existing in-app license texts and attribution are present, but a user-facing, release-location source offer and a tested end-user relinking procedure have not been evidenced as complete. The current public distribution gate therefore remains OPEN.
- Codec patent obligations for AC-3, E-AC-3, DTS, MLP and TrueHD remain un-cleared and jurisdiction/use dependent. Open-source copyright licenses do not grant codec patent rights.
- This engineering review is not legal advice. Do not claim legal compliance, patent clearance or public-distribution approval until a qualified review confirms the exact Android package/signing/relinking arrangement and distribution materials.

### Next required work

1. Review and validate the technical steps in [docs/FFMPEG_SOURCE_RELINK_GUIDE.md](FFMPEG_SOURCE_RELINK_GUIDE.md), then complete the exact corresponding-source package and a reproducible end-user rebuild/relink procedure for the pinned AAR and RAIN app.
2. Verify the LGPL notices are sufficiently prominent in the distributed app and that no terms or technical controls prohibit modification/reverse engineering as required for the applicable LGPL path.
3. Ensure the corresponding source is offered from the same distribution location as any future APK, with equivalent access, before publishing.
4. Obtain a separate codec-patent review for intended distribution jurisdictions and use.
5. Keep Official APK/GitHub Release publication blocked until those gates are resolved and separately approved.

### Other open PRs and device acceptance

- PR #86 (PR #85 UI redesign report) remains open/unmerged at this checkpoint. Do not merge it without explicit approval.
- Documentation follow-up PR #88 contains this merge checkpoint, source-based licensing review and the relinking guide; it remains open/unmerged pending review and any triggered checks.
- Physical-device acceptance for the merged Player/UI candidate remains separate and not evidenced by CI.
- Preserve all existing signing, package identity, release workflow, website security and Player architecture boundaries.


## 14. Android Release corresponding-source assets — impact and rollback documentation — 2026-12-02

The owner approved preparation of an impact assessment and rollback plan for a possible future addition of LGPL corresponding-source assets to RAIN's Android Release process.

### Documents added

- [Android Release source-assets impact report](ANDROID_RELEASE_SOURCE_ASSETS_IMPACT_REPORT_2026-12-02.md)
- [Android Release source-assets rollback plan](ANDROID_RELEASE_SOURCE_ASSETS_ROLLBACK_PLAN_2026-12-02.md)

### Current workflow baseline inspected

- Workflow: `.github/workflows/android-release.yml`.
- Reviewed main commit: `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`.
- Workflow blob SHA: `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a`.
- Current design is one `signed-release` job: restore existing signing secrets/keystore, build signed APK, verify the pinned certificate, verify application ID/version, prepare APK/checksum/update metadata for `v*` tags, publish/update GitHub Release for tags, upload the signed APK as a 14-day Actions artifact, then remove the temporary keystore.
- Current identity checks expect application ID `com.rain.browser`, versionCode `8`, versionName `0.1.7`, and certificate SHA-256 `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`.

### Assessment and boundary

- The report explains expected effects on build duration, source/release asset size, workflow permissions, reliability, security, maintenance and legal review.
- The rollback plan covers containment, a minimal additive revert, release-asset incident handling and validation of the original APK pipeline.
- Both documents recommend that a future public Release must not be published if required source assets are missing or fail validation. The exact workflow structure and remaining design decisions still require a separate implementation specification and owner approval.
- This work is documentation only. No workflow YAML, app source, Gradle file, dependency, version metadata, application ID, signing configuration or secret was changed.
- No production workflow was dispatched, no tag was pushed, no APK was built or published, and no GitHub Release was created.
- No PR was merged. The documents are included in the existing documentation PR #88 for review.

### Next step

Review the two documents and decide the unresolved items listed in the impact report before authorizing any Release workflow implementation. Public distribution remains blocked by the open LGPL corresponding-source/relinking, source-offer, notice/terms and codec-patent gates.


---

## 15. PR #88 documentation candidate — exact-head CI result — 2026-12-02

This is a verification checkpoint for the documentation candidate before the next synchronization commit. It does not authorize merge or release publication.

- **PR:** [#88 — docs: record PR #87 merge and FFmpeg licensing audit](https://github.com/phukthaisongp1-collab/Rain/pull/88).
- **Branch:** `docs/post-pr87-merge-license-audit-2026-12-02`.
- **Reviewed candidate head:** `f17cb00bc313bc2f02f2a01dce09be81365a993d`.
- **Base:** `main` at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`.
- **Android Build:** #1304 / run `46728809827`, completed successfully on the exact reviewed head at 2026-12-02 02:47:33 ICT.
- **Job:** `142934162933`; lint and Debug APK assembly, unit tests, KVM verification, Android 16 instrumentation, install/launch smoke tests, diagnostics upload and cleanup all completed successfully.
- **PR scope:** six documentation files only. The PR changed no app source, Gradle configuration, dependency, application identity/version, signing configuration, Keystore, Signing Certificate or Release workflow.
- **Release workflow invariant:** `.github/workflows/android-release.yml` is byte-for-byte identical to `main` at blob SHA `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a`. `app/build.gradle.kts` is also identical to `main` at blob SHA `bf3c9d496ff1950c747cfe5f1e12cd45ddb0e73e`.
- **Merge state:** PR #88 remains open and unmerged. This documentation synchronization changes the PR head, so a fresh exact-head CI run is required before declaring the updated head ready for review.
- **Separate gates:** LGPL corresponding-source/relinking, same-location source offer, notice/terms review and codec-patent review remain open for any future public distribution. They are not represented as completed by this documentation PR.
- **Physical-device acceptance:** remains separate and is not established by Android CI.



---

## 16. Consolidated project audit and PR #88 readiness — 2026-12-02

This section supersedes older status snapshots above where they describe PR #85 or PR #87 as unmerged, the Player exact-head CI as pending, or the current project state before the PR #87 merge. Historical records are retained.

### Verified integration state

- **Main HEAD:** `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`.
- **PR #85 — Neon Cyberpunk UI reference redesign:** merged. Tested source head `7e770a2307a8df60ef2793603936f18115f54a1c`; Android Build #1185 / run `46659324015` passed; squash merge `aa004b5d5d65d7d9bce4b90864b99dea88cefc0a`. Full changed-file and visual-gap evidence is in `docs/RAIN_UI_REDESIGN_PR85_REPORT_2026-12-01.md`.
- **PR #87 — shared RAIN Player compatibility/fullscreen handoff:** merged. Tested PR head `a4334cb0b7ae947b774698fb3d1524f31ae144b6`; Android Build #1294 / run `46724898697` passed; squash merge `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`.
- **PR #88 — this documentation PR:** the preceding head `72513aa6ef092637dda0892f1ce1748d3dd9499f` passed Android Build #1305 / run `46730466951`, including lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload. This synchronization adds documentation files; the new resulting head requires its own exact-head CI.
- **PR #86:** its PR #85 report and status updates are incorporated into this PR's documentation set. PR #86 remains open/unmerged and has a GitHub merge-conflict state; do not merge it as a prerequisite or silently close it. Its disposition remains a separate repository housekeeping action.

### GitHub development status

- Chrome-like Menu approved implementation tasks P1–P5 are implemented and have recorded CI evidence. Translate Page and Reading Mode remain explicitly deferred. Consolidated Phase 6 device checks are separate.
- Homepage H-02 (Google Search as forced homepage while the selected Google/DuckDuckGo setting controls address-bar text searches) is merged and recorded in the master tracker.
- The approved Neon Cyberpunk UI implementation is merged in PR #85. The remaining UI work is physical-device visual/accessibility review and the documented high-detail artwork gap; do not call the vector artwork pixel-perfect.
- Approved RAIN Player and Offline Video source implementation is integrated through PR #87. The supported FFmpeg extension is an audio fallback only; it does not provide universal video decoding or general container demuxing.
- No additional GitHub source implementation task was identified in these approved workstream trackers during this audit. This is not a claim that every possible device, codec, website or visual combination has been accepted.

### Separate gates that remain open

- **Physical device:** no post-PR #87 update has been installed or accepted. The phone's previously confirmed 0.1.7/versionCode 8 installation predates PR #87. The current app metadata remains versionName 0.1.7/versionCode 8. A newer upgrade candidate requires a separately approved version/update preparation; do not change version metadata or signing/release configuration implicitly. Keep all Phase 6 rows Not run until an authorized newer build is installed over the existing app and its version/build is recorded.
- **Visual acceptance:** PR #85 source/CI completion does not replace the owner's review of the real-device screens, typography, contrast, scaling, TalkBack and mascot artwork.
- **Public distribution:** the LGPL corresponding-source/relinking, same-location source offer, notices/terms and codec-patent gates remain OPEN. These are future public-distribution gates, not blockers to merging this documentation-only PR.
- **Release workflow:** no workflow implementation is included or authorized by this PR. Preserve the original Keystore, Signing Certificate, application ID, version metadata and Release workflow.

### PR #88 scope and boundary

This PR remains documentation-only. It adds the PR #85 completion evidence and synchronizes the Player, Offline Video, Phase 6, working rules and update-rules status after PR #87. It does not change app source, Gradle/dependencies, version metadata, application ID, signing configuration, Keystore, Signing Certificate or Release workflow. No APK was built or published as an Official APK, no tag was pushed, no GitHub Release was created, and no PR was merged by this documentation update.


## 14. Owner-approved 0.1.8 download/update preparation and authorization rule — 2026-12-02

This section supersedes the earlier continuation instructions and status statements above wherever they conflict with the verified state below. Earlier sections remain historical records.

### Owner authorization rule

When the owner instructs the team to **“prepare the app for download/update”** or **“make the latest app version ready to download”**, this is standing, explicit authorization to perform all necessary and directly related work through delivery of a verified installable update candidate. Do not ask for separate approval for each ordinary implementation, documentation, branch/PR, CI, build, signing verification, artifact preparation, download-link and update-compatibility step within that scope.

This authorization includes updating project documentation, fixing directly related release-preparation defects, running automated checks, building and verifying a signed APK, making the candidate available to the owner, and carrying out the agreed update acceptance workflow. It does not permit unrelated features or scope expansion.

### Protected invariants and boundaries

- Preserve the original Android Keystore, Signing Certificate SHA-256, applicationId `com.rain.browser`, and the existing signing secrets. Never regenerate, replace, expose or document secret values.
- Preserve the existing Release workflow structure and behavior except for directly necessary version alignment or specifically approved changes. Keep all edits minimal and auditable.
- Use a branch and PR; never commit directly to `main`. Merge only after required CI succeeds and the owner's standing preparation authorization applies to that directly related work.
- A signed GitHub Actions artifact is a downloadable test/update candidate, not automatically an Official GitHub Release. Official public publication must still pass the documented legal/source-distribution gates and use the existing tag-triggered publication mechanism. Do not bypass a failed legal, security, signature or CI gate.
- Never uninstall the existing app or clear its data to test an update. Install over the existing app with the same application ID and signing identity.
- Keep GitHub development/CI status separate from physical-device acceptance. Do not claim device acceptance until evidence is recorded.

### 0.1.8 candidate checkpoint

- PR #89, `Prepare RAIN 0.1.8 signed update candidate`, was merged.
- Merge commit / main head at this checkpoint: `22d0193dd00747a05a598d8a4d5aeb258882613f`.
- App version: `0.1.8`; versionCode: `9`; applicationId: `com.rain.browser`.
- PR #89 changed only `app/build.gradle.kts` and `.github/workflows/android-release.yml` to align the app and existing release metadata with 0.1.8 / code 9.
- Android Build #1312 / run `46743211791` and Android Signed Release Verification #30 / run `46743211735` were in progress at the time this note was written. Do not record either as passed until the final GitHub conclusion and all required job steps are successful.
- The signed workflow must verify the original certificate fingerprint `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592` and app identity/version before the artifact is delivered.
- The immediate deliverable is the signed APK from the successful workflow artifact, with its artifact ID, APK filename, size, SHA-256, source commit and workflow run recorded. No tag or Official GitHub Release is required to provide this workflow artifact.
- In-app Auto Update currently discovers the latest published GitHub Release and its `rain-update.json`; a workflow artifact alone is not visible to that updater. Therefore, manual APK update and in-app updater availability are distinct states. Do not claim in-app update is available from an artifact-only build.
- Physical-device update acceptance is authorized as part of the preparation workflow, but the owner must perform the on-device installation interaction. Install over the existing RAIN app, record its prior and resulting version/build, and do not uninstall or clear data.

### Current next actions

1. Finish and inspect both workflows for exact main commit `22d0193dd00747a05a598d8a4d5aeb258882613f`.
2. If any check fails, inspect logs and fix only directly related defects on a branch; rerun CI.
3. When Signed Release Verification succeeds, retrieve the `rain-signed-release-apk` artifact and verify the actual APK, certificate, package identity, version, size and SHA-256.
4. Provide the verified download artifact and clear manual-install/update instructions.
5. Record physical-device update and acceptance results separately.
6. Do not begin the next feature PR until the owner has reviewed the 0.1.8 update result and the device test outcome.


## 15. Owner decision: Auto Update work paused — 2026-12-02

The owner has explicitly directed that Auto Update be put on hold for now. This supersedes any earlier handoff instructions that suggested continuing Auto Update development, enabling it, or performing Auto Update device tests during this release-preparation cycle.

- Do not implement, extend, troubleshoot or test the Auto Update feature until the owner explicitly resumes that work.
- The 0.1.8 delivery target is a **manually downloadable and manually installable signed APK**.
- Do not add Latest GitHub Release discovery, `rain-update.json`, update prompts, automatic APK download or installer-launch behavior to this task.
- “Paused” means development/testing is on hold. It does not authorize changing the existing feature flag, launcher activity, runtime behavior, or deleting/changing existing updater code. Such behavior changes require a separate explicit specification.
- Continue the ordinary manual APK build/signature/package/version/checksum verification using the original Keystore and certificate. Preserve applicationId `com.rain.browser`.
- Device update acceptance must install over the existing app; never uninstall or clear app data.
- All CI, signature, security and legal/source-distribution gates remain mandatory. This decision does not waive public-distribution restrictions.

### Current delivery route

1. Pass exact-head Android Build and Signed Release Verification.
2. Retrieve and verify the signed APK artifact, including its actual APK signature, package ID, versionName/versionCode and SHA-256.
3. Provide the owner a manual download route and manual install/update instructions.
4. Record physical-device installation and acceptance separately.
5. Do not resume Auto Update work or start unrelated feature work until the owner reviews the 0.1.8 manual-update outcome.



## 16. RAIN Player eight-method pipeline implementation handoff — 2026-12-03

- **PR:** #93, https://github.com/phukthaisongp1-collab/Rain/pull/93
- **Branch:** feature/rain-player-eight-method-pipeline
- **Base:** approved specification merge b273274c290db311956fdb23e8d080c45e0bb049
- **Latest application-source commit before this documentation synchronization:** c15638e716944f74bc0fa38625197816cb54a002
- **Latest source/test commit at this checkpoint:** 57b32077f321174b762dc1b8aca41ca6161a0c41
- **State:** Draft / open / not merged. Do not merge without explicit owner approval.
- **Runtime order:** HTML5 Video → HLS → exact active-source network attribution → safe Referer fallback → consent-based external player → same-origin iframe → reviewed RAIN-owned player adapters → exact Blob source mapping / MSE feasibility.
- **Coordinator:** app/src/main/java/com/rain/browser/player/VideoDetectionPipeline.kt
- **Strategy adapters:** app/src/main/java/com/rain/browser/player/DefaultVideoDetectionStrategies.kt
- **Method 1:** active HTML5 source plus dynamic video insertion/source mutation detection.
- **Method 2:** exact active HLS source through existing playlist fetcher, validators, secure HTTP client and Media3 HLS.
- **Method 3:** bounded passive GET observations; only an exact URL match to the active video element can be promoted. Unrelated requests are never candidates.
- **Method 4:** only the dedicated later fallback may send an HTTPS same-origin Referer reduced to the origin root. No cookies, Authorization, bearer tokens, signed credentials, session identifiers or other secrets are forwarded. Cross-origin redirects strip Referer. Methods 1–3 and 6–8 do not send page-derived headers.
- **Method 5:** independently validates a bounded response prefix and redirect chain with screened DNS/socket transport, so safe direct-media sources unsupported by Media3's native container/codec set can still be offered to VLC/MX Player/1DM+ after explicit consent. HTML/login pages, DASH and HLS manifests are blocked; external HLS remains disabled until its complete resource graph can be validated. No cookies, Referer, Authorization, bearer tokens or signed query data are sent. Cancel/no compatible app continues at method 6; launching an external player suspends the pipeline and returning to RAIN revalidates the session and resumes. External playback is not native success.
- **Method 6:** same-origin iframe discovery and exact-source validation; cross-origin iframe DOM/source remains blocked by design.
- **Method 7:** reviewed read-only adapters for Video.js, JW Player, hls.js and Shaka, each tied to the exact active HTMLVideoElement. Ambiguous JW variants, unknown frameworks, DASH and DRM are not guessed or bypassed.
- **Method 8:** exact fetch/XHR Blob-to-object-URL mapping with bounded mappings and revoke cleanup. MSE-only buffers are detected but not reconstructed; a public HLS manifest exposed by hls.js/Shaka is handled by method 7.
- **Playback evidence:** Media3 first-frame rendering or audio-only position progression; method-specific startup evidence windows (8–12 seconds) and a 14-second coordinator handoff guard. A detected URL or STATE_READY alone is not success.
- **Security handling:** URL, DNS/socket and redirect policy failures use typed MediaSourceSecurityException outcomes; both the original element URL and resolved candidate URL are checked so redirect aliases cannot be re-offered to method 5. No credential or page-derived header forwarding.
- **Method 4 iframe handling:** confirmed same-origin iframe media may use the origin-root Referer; cross-origin iframe Referer remains blocked.
- **External HLS boundary:** HLS MIME/URL candidates and extensionless `#EXTM3U` manifests are not offered to external apps until a complete segment/key/variant redirect and DNS/socket resource graph can be validated.
- **External lifecycle:** tab/session cancellation while an external player is suspended clears the pending session ID and stale pause target.
- **Duplicate/session handling:** source+safe-header+MIME candidate dedupe; stale bridge callback guard; cancellation/generation checks; Activity-owned timeout executor; website restore after failure/exhaustion.
- **Tests:** added per-strategy successful candidate tests through an injectable resolver, safe-header policy tests, duplicate observation/candidate tests, timeout/retry/fallback tests, same-origin/cross-origin iframe probes, Video.js/JW Player/hls.js/Shaka adapters, fetch/XHR Blob mapping, object URL revocation and MSE fail-closed coverage; additional tests cover external fallback for native-unsupported media, active-source lookup, security rejection propagation, blocked re-prompt and MIME-variant retry.
- **CI:** Android Build #1355 failed on earlier head 3188720b4b2c89ba7e67a5a0b213b398808e7486 because WebViewFactory.kt lacked the HlsPlaylistUrlPolicy import. The import was fixed afterward; later source/test commits followed. No check run is associated with the latest application-source head f4399fac04c6a42b592b039adbd550e28f308024 at this handoff checkpoint. Exact final-head CI remains pending. Do not use earlier passing builds as final acceptance.
- **Physical-device acceptance:** not performed. Do not test the phone before the authorized update is installed after GitHub code/CI work is complete.
- **Protected boundaries:** no app ID/version metadata, Android Keystore, Signing Certificate, Release workflow, Auto Update or official distribution changes. No PR merge or Official APK publication without separate owner approval.
