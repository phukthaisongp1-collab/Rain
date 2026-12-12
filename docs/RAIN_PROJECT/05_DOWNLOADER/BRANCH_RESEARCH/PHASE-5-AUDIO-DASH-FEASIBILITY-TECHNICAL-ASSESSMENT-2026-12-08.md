# Phase 5 — Audio / DASH Feasibility Technical Assessment

**Date:** 2026-12-08  
**Status:** OWNER APPROVED — FEASIBILITY / SPECIFICATION COMPLETE; IMPLEMENTATION AUTHORIZED BY SEPARATE SPEC APPROVALS (2026-12-08)

**Owner approval record:** On 2026-12-08, the owner explicitly approved implementation of SPEC-05A Direct Audio and SPEC-05B MPEG-DASH. Implementation is authorized only within those two approved specifications. All project-level constraints remain in force.  
**Repository:** `phukthaisongp1-collab/Rain`  
**Branch:** `feature/DEV-04-central-download-queue-uidt-20261207`  
**Branch head checked before this document:** `85bdff6abcdeadbe540af9a3955199461d3876c3`  
**Phase 4 CI evidence:** Run #170 / `47897372734` / source head `2fd228738903a7f2accbba171bdb3512569a2cba`

> This document does not authorize implementation. It records the current source facts, feasibility findings, proposed scope, and acceptance criteria for owner review. No application source, dependency, database schema, manifest, release workflow, APK, or signing material is changed by this assessment.

## Owner approval record

**Approval:** The project owner approved continuation of Phase 5 feasibility research and specification work on 2026-12-08. This approval does not authorize application source changes, dependency additions, database/schema changes, architecture changes, release changes, PR merge, or APK publication. Any implementation requires a separate, explicit approval of its implementation specification.

## 1. Executive decision

| Capability | Current verified state | Feasibility conclusion |
|---|---|---|
| Direct Audio | Candidate classification exists for audio MIME types and selected extensions; no end-to-end audio transfer/validation/library path is present | Feasible in principle, but requires a defined audio record/output/playback contract and explicit queue integration design |
| MPEG-DASH / MPD | Candidate classification exists for `.mpd` / DASH MIME; no MPD parser, representation selector, segment downloader, or DASH queue engine is present | Technically feasible in principle for a deliberately limited clear-content profile; materially larger than adding a MIME classifier |
| Phase 4 queue integration | Persistent queue and UIDT currently dispatch only `QueueEngine.DIRECT` and `QueueEngine.HLS` | Reuse of the queue lifecycle is plausible, but new engine/task contracts must be specified and approved; do not assume schema changes are unnecessary |
| Reference ZIP reuse | Decompiled APK research bundle; no app-source license granting reuse of the reference application's code was identified | Use for static behavioral research only; do not copy reference-app code/assets |

**Recommendation:** Treat Phase 5 as a feasibility and specification gate. Do not add an Audio or DASH engine until the owner approves a separate implementation specification based on the findings below.

## 2. Verified repository baseline

- Current feature branch exists. The latest branch commit at inspection was `85bdff6abcdeadbe540af9a3955199461d3876c3`. Its only changed file relative to its parent is the Phase 4 Acceptance Audit document.
- Run #170 completed with conclusion `success`, on branch `feature/DEV-04-central-download-queue-uidt-20261207`, source SHA `2fd228738903a7f2accbba171bdb3512569a2cba`.
- Run #170 jobs completed successfully:
  - Lint, Debug Build and Unit Tests: 355 passed, 0 failed, 0 skipped.
  - Android 16 Queue Instrumentation: 5 passed, 0 failed, 0 skipped.
  - Isolated WebView diagnostic: 15 passed, 0 failed, 0 skipped.
- Artifacts were downloaded and inspected; both ZIPs passed CRC checks:
  - `phase4-queue-verification`, 96,755 bytes, artifact ID `16094554655`, 76 entries.
  - `phase4-webview-diagnostics`, 58,948 bytes, artifact ID `16093734127`, 31 entries.
- The queue artifact's Gradle report independently shows 355 unit tests and 0 failures. Its Android test XML shows 5 tests and 0 failures. The WebView artifact's Android test XML shows 15 tests and 0 failures.
- The current `app/build.gradle.kts` declares application ID `com.rain.browser`, minSdk 36, targetSdk 36, versionCode 10 and versionName `0.1.9`. This is repository configuration only; it does not establish which version is installed on the owner's phone.
- The current dependency catalog includes Media3 ExoPlayer, decoder, HLS and OkHttp data source. It does not declare `media3-exoplayer-dash`.
- No standalone SPEC-04 file exists at the path referenced by the Phase 4 baseline (`docs/specs/SPEC-04-PHASE-4-CENTRAL-QUEUE-UIDT-2026-12-06.md`). The Phase 4 baseline and final acceptance audit preserve the acceptance decisions and identify this as a non-blocking documentation gap.
- Actual Android Task Manager Stop UI interaction remains a later physical-device check after Phase 6 Candidate Verification; it is not a Phase 5 CI blocker.

## 3. Current RAIN source findings

### 3.1 Audio

Verified existing partial groundwork:

- `MediaCandidateAggregator.MediaKind` includes `DIRECT_AUDIO`.
- The classifier recognizes `audio/*` MIME types and the extensions `.mp3`, `.aac`, `.m4a`, `.ogg`, and `.opus`.
- `MediaCandidateAggregatorTest` has a test proving an `audio/aac` observation is classified as `DIRECT_AUDIO`. This is detection-only coverage.
- The current Direct transport is explicitly video-oriented: its request Accept header prefers `video/*`, and it validates the response using `VideoContainerValidator`.
- `VideoContainerValidator` only accepts video MIME/container families. Its path mapping currently maps `.m4a` to `video/mp4`; this is not proof of an audio-only M4A path and must not be treated as working audio support.
- The persistent model is `VideoRecord` / `VideoRepository`; the queue manager creates Direct video tasks and HLS tasks only. There is no dedicated Audio queue adapter or end-to-end audio readiness validation.
- The current shared queue enum is `QueueEngine { DIRECT, HLS }`; the JobService dispatches only those two engines.

Conclusion: Detection must not be reported as download support. A complete audio feature needs explicit rules for audio MIME/container validation, output extension, metadata, resume behavior, player compatibility/readiness, Library presentation, and whether audio belongs in the existing video record or a separate model. Choosing between those data-model options is an owner-visible architecture decision.

### 3.2 MPEG-DASH

Verified existing partial groundwork:

- `MediaCandidateAggregator` classifies `.mpd`, `application/dash+xml`, and MPEG-DASH MIME observations as `DASH_MANIFEST`.
- `MediaCandidateAggregatorTest` verifies classification of an MPD URL. It does not parse a manifest or download segments.
- No MPD parser, DASH representation-selection model, DASH segment graph/downloader, or DASH queue engine appears in the current source tree.
- Existing HLS parser/downloader classes are HLS-specific. Their playlist and segment logic must not be assumed to parse or assemble DASH.
- The dependency catalog currently lacks the Media3 DASH module. Any dependency proposal must be checked for cost, license, Android compatibility, artifact provenance and version alignment before approval.

Conclusion: DASH requires a separate manifest/representation/segment feasibility study. A safe first candidate profile, if later approved, should be limited to clear, non-DRM, static VOD manifests with a documented supported MPD feature matrix. Dynamic/live MPD, unsupported segment addressing, encrypted/DRM-protected content, and unsupported timelines must fail closed rather than be guessed or bypassed.

## 4. Reference ZIP findings and reuse restrictions

Archive: `RAIN-Research-Full.zip`  
Materialized path during this review: `/mnt/data/files/RAIN-Research-Full.zip`

- Size: 113,644,054 bytes.
- ZIP entries: 69,944; CRC validation passed; SHA-256: `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`.
- It contains APKs, decompiled source/resource trees, Browser-Report, and static research indexes; it is not a Gradle source project.
- Its Research-Reports README explicitly warns that the indexes are static-analysis indexes, not proof of runtime behavior.
- The reference package has a `PreviewAudioActivity` UI class, but the inspected class is a preview screen and does not establish a standalone audio download engine.
- The supplied research reports conclude that DASH MIME/extension classification was observed, but no MPD parser or DASH download path was confirmed.
- Third-party license/notice files exist for selected bundled components, but no app-level license granting reuse of the decompiled reference application's code/assets was identified. Decompiled app code is therefore excluded from copy/adaptation. Third-party SDK code is not treated as app-owned implementation.
- No APK, ZIP, decompiled source, native library, asset, credential, or signing material is to be committed to GitHub.

Use the archive only to understand observable structures and compare approaches. Any future third-party dependency must be sourced from its official distribution and independently license-reviewed.

## 5. Security and Android constraints

The following existing RAIN boundaries must remain intact:

1. A download requires explicit user confirmation for the selected candidate.
2. Request credentials remain ephemeral and process-local; never place raw Cookie, Authorization, signed query URL, or full secret-bearing source URL in SQLite, logs, crash reports, analytics, notification text, or exported diagnostics.
3. Preserve the existing origin and redirect restrictions. Never forward origin-bound credentials to a different origin.
4. Reauthorization must be explicit and user-driven when a source expires or returns an authorization failure.
5. Reject DRM/protected content and do not bypass DRM, paywalls, authentication, Cloudflare, or other access controls.
6. Keep the current UIDT lifecycle, global concurrency limit of 2, task leases, generation/CAS checks, recovery behavior, and player-readiness gate unless a separately approved specification changes them.
7. Preserve additive-only SQLite migration behavior and existing user data.
8. Do not add permissions unless a concrete Android API requirement is demonstrated and approved.
9. No paid service, paid runner, or new recurring cost is permitted.

## 6. Proposed Phase 5 specification (for owner approval)

### 6.1 Scope

Phase 5 is a research/specification task covering:
- Direct Audio feasibility from media detection through validated file output and playback readiness.
- DASH/MPD feasibility from manifest parsing through representation selection, permitted segment retrieval, package validation and playback readiness.
- Explicit integration analysis with the existing Direct/HLS central queue and UIDT service.
- Security, permission, Android-version, dependency/license, storage and recovery analysis.
- A Go / No-Go recommendation for each capability, with a separately reviewable implementation SPEC only if the evidence supports it.

### 6.2 Non-goals

- No production Audio or DASH implementation in this phase.
- No queue/database/schema/manifest/player architecture changes.
- No Media3 dependency changes or new library adoption.
- No DRM, encrypted-stream, paywall, login or access-control bypass.
- No copying of decompiled reference code or assets.
- No APK, signing, release workflow, PR merge or publication work.

### 6.3 Inputs and outputs

**Inputs:** confirmed user-selected media candidate; current tab/page context; existing ephemeral authorized request context; safe MIME/manifest metadata; explicit user stream/representation selection where applicable.

**Outputs of this feasibility phase:** capability matrix, source/queue integration map, proposed state and data contracts, Android/API compatibility matrix, dependency/license assessment, security threat notes, error/recovery matrix, automated test plan, known limitations, and Go/No-Go recommendation. No media file is produced by the research task.

### 6.4 Candidate flow to evaluate (not yet an implementation contract)

1. Observe an eligible HTTP(S) media candidate without persisting its raw URL or secrets.
2. Classify it as Direct Audio or DASH manifest; protected/unsupported candidates remain unavailable.
3. Present a safe candidate description and request explicit user confirmation.
4. Build a short-lived authorized request context using existing origin restrictions.
5. Validate metadata/manifest and determine whether the candidate falls within the approved capability matrix.
6. Only in a future approved implementation, enqueue the selected task through the shared queue and preserve its lifecycle/notification/recovery contracts.
7. Validate the completed output structurally and through the approved player-readiness check before marking it READY.
8. On expiry, authorization failure, malformed manifest, unsupported feature, network failure or cancellation, transition to a safe, explicit state without leaking credentials or corrupting an existing record.

### 6.5 Proposed feasibility acceptance criteria

- [ ] Every existing Audio/DASH code path is identified; detection-only behavior is distinguished from transfer support.
- [ ] Direct Audio format matrix identifies MIME, container signature, extension, metadata and playback support separately; ambiguous/mismatched files fail closed.
- [ ] DASH matrix identifies MPD profile/features, static vs dynamic behavior, representation selection, initialization/media segments, byte ranges, timeline handling and unsupported cases.
- [ ] No unsupported or protected content is treated as downloadable.
- [ ] A documented mapping shows how any future Audio/DASH task would use queue identity, engine dispatch, concurrency=2, task state, checkpoints, cancellation, recovery and UIDT.
- [ ] The assessment proves whether current VideoRecord/VideoRepository/player validation can safely represent audio; if not, it documents the smallest data-model change and migration impact without implementing it.
- [ ] The assessment identifies whether a DASH dependency is required, its official source, license, free-of-charge status, version alignment and binary verification implications.
- [ ] Security review covers secret lifetime, same-origin handling, redirects, signed URL expiry, log/database redaction and reauthorization.
- [ ] Android compatibility review covers JobScheduler/UIDT, network constraints, process death, storage limits and Media3/player format support.
- [ ] Test plan includes synthetic local fixtures for valid/invalid audio, malformed/unsupported MPD, segment failure, redirect/origin changes, expired authorization, cancellation, resume/recovery, duplicate selection and credential persistence.
- [ ] No code, dependency, database, manifest, permission, release workflow or user data is changed during feasibility work.
- [ ] Owner receives separate Go/No-Go recommendations and must approve any implementation SPEC before source changes begin.

## 7. Open decisions required before implementation

1. Should Direct Audio be stored in the existing video library model only if the file is compatible, or should a distinct Audio record/library category be designed? This changes data and player contracts.
2. If DASH is feasible, should the first implementation target only clear static VOD MPD, and which MPD segment-addressing/representation features are in scope?
3. Should DASH download produce a self-contained offline package playable by the existing RAIN Player, or is a different output contract required? This must be decided before choosing a parser/packager.
4. Which audio formats and player behaviors are required for the first release (for example MP3/AAC/M4A only, or also OGG/Opus)?
5. Are cross-origin media segments permitted only when no origin-bound credentials are forwarded, or should they be excluded from the initial supported profile?

No implementation should begin until these decisions are answered and the resulting implementation specification is explicitly approved.

## 8. Phase 5 exit deliverables

- Approved Audio feasibility matrix and Go/No-Go.
- Approved DASH/MPD feasibility matrix and Go/No-Go.
- Phase 4 queue integration and data-model impact assessment.
- License/dependency and Android compatibility report.
- Security and privacy review.
- Separate implementation SPEC(s) with state machine, data model, interfaces, failure/recovery behavior, tests and acceptance criteria, if approved by the owner.

**Current disposition:** Phase 4 GitHub/source/CI acceptance is DONE. Phase 5 feasibility/specification work is OWNER-APPROVED and IN PROGRESS. Phase 5 implementation is NOT STARTED and NOT AUTHORIZED.


## 9. Official platform / Media3 research (2026-12-08)

This section adds primary-source constraints to the static repository review. It is research evidence, not an implementation approval.

### 9.1 Media3 DASH support is playback support, not an offline downloader contract

The official Android Media3 DASH guide documents the separate artifact `androidx.media3:media3-exoplayer-dash`. The current RAIN version catalog uses Media3 `1.11.1`, and the official release page lists `1.11.1` as a stable release. Adding the DASH artifact is technically consistent with the existing version family, but it is still a dependency change and is not approved by this feasibility authorization.

The Media3 DASH guide documents playback of MPD URIs and adaptation between representations based on bandwidth and device capability. It documents supported DASH containers including fragmented MP4, WebM and Matroska, with demuxed audio/video tracks. This does **not** by itself define an offline download/package implementation, guarantee every MPD profile, or prove that a downloaded set of segments will be playable as a standalone file. Offline output needs its own manifest parsing, track/representation selection, segment acquisition, initialization data, timeline/period handling, package/index strategy, integrity checks and playback validation.

For an initial feasibility profile, evaluate static/on-demand MPD with supported demuxed FMP4 first. Treat WebM/Matroska as additional candidates only after device/Media3 compatibility checks. Explicitly exclude MPEG-TS DASH segments from a Media3-supported profile, and fail closed for unsupported segment addressing, content protection, malformed manifests and unsupported codecs. DASH live/low-latency is not automatically an offline-download use case and should remain out of initial scope unless the owner separately requests it.

### 9.2 Audio format support is not uniform across Android devices

Android's official supported-formats matrix documents AAC LC in MP4/M4A, 3GP, ADTS AAC and some MPEG-TS cases; Vorbis in Ogg and selected containers; and device/API-dependent support for other codecs and containers. Therefore an extension or MIME match is not sufficient to claim playback compatibility. A future implementation must distinguish:
- detected media type;
- validated container and codec;
- decoder availability on the target device;
- output-file readability/seekability;
- actual RAIN player readiness.

The existing classifier's `.ogg` and `.opus` recognition is only candidate classification; it does not establish that all Ogg/Opus variants are supported on all supported devices. The first implementation profile should be selected from the verified target-device matrix, not from filename extensions alone.

### 9.3 UIDT constraints directly affect queue recovery design

Android's official UIDT guidance confirms that UIDT jobs are user-initiated, require a notification, must be scheduled while the app is visible or under a permitted background-start condition, and are subject to system health constraints. Android also documents that when the user stops a UIDT job through Task Manager, the app process is terminated immediately; `onStopJob()` is not called and the app must not reschedule that user-stopped job. Persistent transfer state therefore cannot rely exclusively on graceful callbacks. The existing RAIN requirement to persist safe checkpoints and recover state on the next start remains important, but recovery must distinguish user-stopped work from system-interrupted work and must not silently restart a job the user explicitly stopped.

The Android JobInfo reference also states that UIDT requires `RUN_USER_INITIATED_JOBS`, a notification, and network constraints on Android 14+. The repository currently targets SDK 36 and already contains the UIDT implementation; Phase 5 must reuse the existing policy rather than invent a parallel scheduler.

### 9.4 Official references

- Android Media3 DASH guide: https://developer.android.com/media/media3/exoplayer/dash
- AndroidX Media3 release notes (version 1.11.1): https://developer.android.com/jetpack/androidx/releases/media3
- Android supported media formats: https://developer.android.com/media/platform/supported-formats
- Android UIDT guide: https://developer.android.com/develop/background-work/background-tasks/uidt
- Android JobInfo.Builder reference: https://developer.android.com/reference/android/app/job/JobInfo.Builder#setUserInitiated(boolean)
- Android data-transfer options: https://developer.android.com/develop/background-work/background-tasks/data-transfer-options

## 10. Updated feasibility recommendations

1. **Direct Audio:** Feasible as a constrained extension, but the implementation SPEC must settle the data model/library contract first. Do not generalize the current video validator by simply accepting `audio/*`; require format-specific container/codec validation and device playback readiness.
2. **DASH:** Feasible only as a separately scoped manifest/segment pipeline. Media3 DASH playback support is useful for validation and player compatibility but does not replace a defined offline packager. Keep protected/DRM content out of scope.
3. **Queue:** Prefer a future adapter that preserves the existing central queue/UIDT lifecycle, global concurrency and state recovery. The engine enum, task payload and dispatch are current extension points, but their exact change/migration cost must be specified before coding.
4. **Authorization:** Continue to use ephemeral, origin-scoped request context. For multi-segment DASH, credential policy must be applied per resolved segment URI and redirects; do not blindly forward headers across origins.
5. **First release candidate profile:** Evaluate clear, static VOD DASH using demuxed FMP4 and a narrowly defined Audio codec/container set validated on the actual target Android device. This is a research recommendation only; the owner must approve the supported profile in the implementation SPEC.



## 11. Implementation specification handoff — 2026-12-08

The repository source was rechecked on the Phase 4 feature branch before drafting the implementation contracts. The review confirmed, among other things:

- Audio classification is in-memory only; VideoContainerValidator, VideoRecord, VideoRepository, VideoLibraryActivity, and the current queue dispatch are video-oriented.
- queue_tasks.video_id is currently an owner-record key without a foreign-key constraint. The proposed Audio SPEC therefore specifies additive media_type / media_id columns while retaining and backfilling the existing video_id column for compatibility.
- SqliteStorage.DATABASE_VERSION is 10. The proposed Audio migration is additive version 10→11 and must preserve every existing row.
- DownloadQueueJobService currently resolves a VideoRecord before engine dispatch. Audio implementation must branch before that lookup; DASH remains a VideoRecord-backed package.
- RainPlayerView already uses the shared Media3 player engine and audio-focus handling. Audio can use that player component without a player redesign; its entry/readiness validation must not call the video-only container validator.
- DASH requires a distinct parser/downloader/package validator and the Media3 DASH playback module; HLS parsing/packaging is not a substitute.

Two implementation specifications have now been drafted:

1. docs/specs/SPEC-05A-DIRECT-AUDIO-IMPLEMENTATION-2026-12-08.md
   - Proposes a separate Audio record/repository and audio_records table.
   - Defines the initial MP3, AAC-ADTS and AAC-LC M4A profile.
   - Defines queue media-owner migration, QueueEngine.AUDIO, a separate Audio Library category, and playback through the existing RainPlayerView.
2. docs/specs/SPEC-05B-MPEG-DASH-OFFLINE-IMPLEMENTATION-2026-12-08.md
   - Proposes static, clear, single-Period VOD only, with one selected fMP4 video Representation and one selected fMP4 audio Representation.
   - Defines supported SegmentTemplate / SegmentList addressing, local normalized MPD package, integrity validation, QueueEngine.DASH, and minimal existing-player integration.
   - Identifies androidx.media3:media3-exoplayer-dash:1.11.1 as a dependency proposal, not an approved addition.

**Current disposition:** Feasibility assessment complete; SPEC-05A and SPEC-05B are DRAFTED and awaiting explicit owner approval. Phase 5 implementation remains NOT STARTED and NOT AUTHORIZED. No application source, dependency, database, manifest, permission, player, release workflow, signing material, PR merge or APK publication was changed.
