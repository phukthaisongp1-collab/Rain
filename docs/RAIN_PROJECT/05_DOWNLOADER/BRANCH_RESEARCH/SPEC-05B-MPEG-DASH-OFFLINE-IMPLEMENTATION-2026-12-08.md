# SPEC-05B — MPEG-DASH / MPD Offline Download Implementation

**Date:** 2026-12-08  
**Status:** OWNER APPROVED — IMPLEMENTATION AUTHORIZED (2026-12-08)

**Owner approval record:** The owner explicitly approved implementation of SPEC-05B on 2026-12-08. Implement only the scope and constraints in this SPEC; retain all project-level release, signing, security and QA boundaries.  
**Repository:** `phukthaisongp1-collab/Rain`  
**Branch:** `feature/DEV-04-central-download-queue-uidt-20261207`  
**Scope dependency:** Phase 5 Audio / DASH Feasibility Technical Assessment  
**Application ID:** `com.rain.browser`

> This is an implementation proposal only. No application source, database, manifest, dependency, release workflow, APK, or signing material is changed by this document. Source implementation may begin only after the owner explicitly approves this SPEC.

## 1. Goal

Add a deliberately limited MPEG-DASH offline-download engine that parses an eligible MPD, lets the user select one video Representation and one audio Representation, downloads the required initialization/media segments, writes a self-contained local DASH package, validates it, and verifies playback using the existing RAIN player.

DASH candidate classification already exists. There is currently no MPD parser, representation selector, segment downloader, DASH queue engine or DASH package validator.

## 2. Initial supported profile

**Recommended initial profile:** limited clear VOD.

- MPD type: static VOD only (`type="static"`).
- Exactly one Period with a finite duration.
- One selected video Representation and one selected audio Representation.
- Fragmented MP4 (fMP4) initialization and media segments only.
- Initial codec profile: H.264/AVC video (`avc1`) and AAC-LC audio (`mp4a.40.2`), subject to actual device decoder availability and Media3 playback validation.
- Segment addressing:
  - `SegmentTemplate` with `initialization`, `media`, and either a finite `SegmentTimeline` or finite `duration`-based sequence.
  - `SegmentList` with a finite `SegmentURL` list and optional single byte ranges; each list must provide either a positive `duration`/`timescale` pair or a finite `SegmentTimeline` so the offline MPD preserves segment timing. Untimed or count-mismatched lists are rejected.
- Relative and absolute HTTP(S) segment URLs after safe BaseURL resolution.
- Cross-origin segment retrieval only when no origin-bound credentials are sent to that origin.
- Offline package output; not an MP4 remux or single-file conversion.

## 3. Explicit non-goals / unsupported MPD features

Fail closed for:

- Dynamic/live MPD, low-latency DASH, time-shift buffers or open-ended timelines.
- DRM, `ContentProtection`, encrypted segments, license URLs, key systems or access-control bypass.
- More than one Period, XLink, external XML entities/DTDs, malformed or oversized XML.
- `SegmentBase`, `indexRange`, unsupported segment addressing, unbounded negative SegmentTimeline repeats, multiple alternative BaseURLs, or unsupported URL template operators.
- WebM, Matroska, MPEG-TS or other non-fMP4 segment formats in the first profile.
- Unsupported codecs, unsupported decoder profiles, text/subtitle tracks, trick-play, multiple audio tracks or audio-only DASH.
- Rewriting or extracting content from DRM-protected, paywalled or authentication-restricted sources.
- Replacing the existing Player or implementing the deferred MX Player-inspired redesign.

## 4. Verified current source constraints

1. `MediaCandidateAggregator` classifies `.mpd`, `application/dash+xml` and MPEG-DASH MIME observations as `DASH_MANIFEST`; no parser or download path is present.
2. `DownloadQueueRepository.QueueEngine` currently contains only `DIRECT` and `HLS`; the global concurrency limit is 2.
3. `DownloadQueueJobService` dispatches Direct/HLS only. DASH must be a new engine branch while preserving the existing UIDT job, worker pool, leases, generation/CAS and notification behavior.
4. HLS classes (`HlsDownloadEngine`, HLS playlist parser/downloader and `HlsPackageValidator`) are HLS-specific and must not be reused as if they parse MPD.
5. Existing persistent media records use `VideoRecord` / `VideoRepository`; the existing player path recognizes direct files and HLS packages but not DASH packages.
6. The current dependency catalog uses Media3 1.11.1 and includes ExoPlayer, decoder, HLS and OkHttp datasource. It does not include `media3-exoplayer-dash`.
7. `RainPlayerView` is the existing shared player UI. The Player activity and media-source setup need a minimal DASH package path; no player redesign is in scope.

## 5. Manifest parser contract

Create `DashManifestParser` using a secure, bounded XML parser.

### 5.1 Input and URL safety

- Input must be a valid HTTP(S) MPD URL selected by the user.
- Reject URL user-info, fragments, non-HTTP(S) schemes and invalid hosts.
- Fetch the MPD only after explicit user confirmation.
- Enforce a bounded MPD body size (proposed maximum 2 MiB), XML depth/element limits, bounded attributes and bounded segment expansion.
- Disable DTDs and external entities. No external entity or XInclude resolution.
- Resolve at most one BaseURL at each MPD/Period/AdaptationSet/Representation level; reject ambiguous multiple alternatives.
- Normalize resolved URLs and reject unsupported schemes, user-info and fragments.
- Revalidate every redirect and every resolved segment URL before network access.

### 5.2 MPD structural validation

Accept only:

- MPD root with `type="static"` (missing type is not assumed static).
- One Period with finite, positive duration.
- One usable video AdaptationSet and one usable audio AdaptationSet.
- At least one Representation in each; user selects exactly one per set.
- Representation MIME/codecs/container metadata consistent with the supported fMP4 profile.
- Finite, resolvable segment lists.

Reject duplicate/ambiguous IDs, unresolved template tokens, malformed durations, overflow, invalid timescales, unsupported inherited attributes and inconsistent segment counts.

### 5.3 SegmentTemplate

Support only:

- `initialization` and `media` templates.
- `$RepresentationID$`, `$Number$`, `$Time$`, and `$Bandwidth$` tokens.
- `startNumber` and positive `timescale`.
- Finite `SegmentTimeline` entries with non-negative repeat counts.
- Finite duration-based expansion when Period duration and segment duration make the segment count deterministic.

Reject negative/open-ended repeats, unresolved tokens, unsupported formatting modifiers, missing initialization data, unbounded expansion, and templates that resolve outside HTTP(S).

### 5.4 SegmentList

Support only:

- Finite ordered `SegmentURL` entries.
- Optional `Initialization@sourceURL`.
- Optional single `mediaRange` per segment where the server supports byte ranges.
- Resolved HTTP(S) source URLs.

Reject `SegmentBase`, `indexRange`, nested/multiple range syntax and missing initialization data.

## 6. Representation selection

- Show safe labels only: resolution, bandwidth, codec, language metadata where present, and a sanitized host label.
- Do not show full MPD or segment URLs or query strings.
- Require the user to confirm the selected video and audio Representation pair before enqueue.
- Default selection may be suggested by a deterministic documented rule (lowest compatible bandwidth if no explicit selection is made), but the final pair must be visible in the confirmation screen.
- Do not silently switch to another Representation after enqueue. If the chosen Representation becomes unavailable, fail with a safe error and require a new user selection.
- Validate that the selected codecs are supported by the current device before scheduling the queue task.

## 7. Offline package contract

### 7.1 Package layout

Store under the existing app-specific RAIN managed directory:

```text
RAIN/
  rain-dash-<record-id>/
    manifest.mpd
    package.json
    video/
      init.mp4
      segment-000001.m4s
      segment-000002.m4s
    audio/
      init.mp4
      segment-000001.m4s
      segment-000002.m4s
```

The local MPD must be normalized and rewritten to reference only relative paths inside this package. It must not retain remote signed URLs, credentials or original remote query strings.

### 7.2 Package metadata

`package.json` contains only non-secret package metadata:

- package schema version
- record ID
- selected Representation IDs and safe codec/MIME labels
- local manifest relative path
- file list, byte lengths and SHA-256 digests
- total bytes and creation timestamp

Do not include original MPD URL, segment URLs, query parameters, cookies, authorization headers or user-agent.

### 7.3 Integrity and containment

- Write to a staging package directory; atomically promote only after all required files and the normalized MPD are complete.
- Canonical-path checks must prove every package file remains inside the managed package root.
- Validate every expected file exists, has a positive bounded length, matches its SHA-256, and is referenced by the normalized local MPD.
- Reject path traversal, absolute local paths, symlinks escaping the package root, missing segments, duplicate package paths and unexpected files.
- A package is not READY until the existing Media3 player successfully prepares the local MPD and the package is revalidated.

## 8. Queue and transfer contract

### 8.1 Queue engine

Add `QueueEngine.DASH`. Existing Direct, HLS and Audio engine semantics must remain unchanged.

### 8.2 Enqueue flow

1. User selects a candidate classified as `DASH_MANIFEST`.
2. Revalidate candidate/tab/page identity and expiry.
3. Show explicit offline-rights confirmation.
4. Build an ephemeral `AuthorizedMediaRequestContext`.
5. Fetch and parse the MPD; validate the initial supported profile.
6. Show the Representation pair selection and confirmation.
7. Create a VideoRecord with a redacted source reference and DASH media type.
8. Enqueue through the existing shared `DownloadQueueRepository` with `QueueEngine.DASH`; persist only safe selection identifiers and fingerprints.
9. Keep raw manifest/segment URLs and authorization context in a process-local DASH request registry only.
10. Schedule the existing UIDT job.

### 8.3 Segment transfer

- Implement `DashDownloadEngine` and a DASH-specific segment downloader. Do not route MPD through HLS parser/downloader.
- Use existing OkHttp and request-context policy where compatible.
- Preserve segment ordering and exact byte-range semantics.
- Check cancellation before and during each request/write.
- Checkpoint completed segment count and total bytes through the existing queue repository with the current task generation and lease owner.
- Verify a completed segment before counting it as complete.
- On resume, revalidate already downloaded segment checksums; redownload only missing/corrupt segments when the in-memory authorization context remains valid.
- If authorization context is lost after process death, transition to `NEEDS_AUTHORIZATION`; do not replay credentials or silently refetch with ambient WebView cookies.
- Apply bounded retry only to transient network failures within the existing queue retry policy. Do not retry 401/403, malformed manifests, unsupported features or protected content automatically.

## 9. Player and VideoRepository integration

- Add `DASH_MEDIA_MIME_TYPE = "application/dash+xml"` (or an equally explicit internal package marker) without overloading the HLS MIME constant.
- Add DASH-specific repository methods:
  - mark a structurally validated package as `PENDING_PLAYER_VALIDATION`
  - mark a package READY only after Media3 preparation and a second package-integrity check
  - mark corrupted/missing packages safely
- Extend `VideoPlayerActivity` package detection to distinguish HLS and DASH. Do not pass DASH directories through direct-video container validation.
- Add Media3 DASH source support to the existing player engine and load the local `manifest.mpd` URI with MIME `application/dash+xml`.
- Reuse `RainPlayerView` and the existing playback-prepared callback. Do not create a replacement player UI or alter unrelated controls.
- Keep HLS package validation and playback behavior unchanged.

## 10. Dependency and license decision

The current version catalog does not include the DASH playback module. The implementation requires:

- `androidx.media3:media3-exoplayer-dash:1.11.1`
- Exact version alignment with the existing Media3 1.11.1 family.
- Official AndroidX/Media3 Maven artifact only; no copied binary from the reference ZIP.
- Verify official artifact provenance, Apache-2.0 license/NOTICE obligations, dependency graph and checksum policy in CI.
- No paid service or license fee is expected for this library; confirm the official artifact/license at implementation time.
- This dependency addition is part of this SPEC and is NOT authorized until this SPEC is approved.

The DASH module provides DASH playback; it does not provide the offline segment downloader or package validator. Those remain RAIN-owned implementation components.

## 11. Security and privacy

- Require explicit user confirmation and an eligible HTTP(S) candidate.
- Never forward Cookie or Authorization to a different origin. Authorization remains restricted to the exact authorized manifest URL under the existing request-context contract.
- Cross-origin segment retrieval is permitted only without origin-bound credentials; reject HTTPS-to-HTTP downgrade and revalidate each redirect hop.
- Do not persist raw MPD/segment URLs, query strings, Cookie, Authorization, signed tokens, or user-agent.
- The rewritten local MPD and package metadata must contain local relative paths only.
- Reject DRM, encryption, license requests, protected streams and access-control bypass attempts.
- Do not add Android permissions. Store package in app-specific storage.

## 12. Exact implementation file map

Expected new files:
- `app/src/main/java/com/rain/browser/downloads/DashManifestParser.kt`
- `app/src/main/java/com/rain/browser/downloads/DashRepresentationSelection.kt`
- `app/src/main/java/com/rain/browser/downloads/DashSegmentDownloader.kt`
- `app/src/main/java/com/rain/browser/downloads/DashDownloadEngine.kt`
- `app/src/main/java/com/rain/browser/downloads/DashPackageValidator.kt`
- `app/src/main/java/com/rain/browser/downloads/DashQueueRequestRegistry.kt`

Expected modified files:
- `app/src/main/java/com/rain/browser/data/DownloadQueueRepository.kt`
- `app/src/main/java/com/rain/browser/downloads/DownloadQueueManager.kt`
- `app/src/main/java/com/rain/browser/downloads/DownloadQueueJobService.kt`
- `app/src/main/java/com/rain/browser/data/VideoRepository.kt`
- `app/src/main/java/com/rain/browser/player/VideoPlayerActivity.kt`
- Existing Media3 player engine/source factory (exact path to be confirmed during implementation source review).
- `gradle/libs.versions.toml`
- `app/build.gradle.kts`

Expected tests:
- `app/src/test/java/com/rain/browser/downloads/DashManifestParserTest.kt`
- `app/src/test/java/com/rain/browser/downloads/DashRepresentationSelectionTest.kt`
- `app/src/test/java/com/rain/browser/downloads/DashSegmentDownloaderTest.kt`
- `app/src/test/java/com/rain/browser/downloads/DashPackageValidatorTest.kt`
- `app/src/test/java/com/rain/browser/data/VideoRepositoryDashPackageTest.kt`
- `app/src/test/java/com/rain/browser/data/DownloadQueueRepositoryTest.kt` (mixed Direct/HLS/Audio/DASH concurrency, lease and recovery)
- `app/src/test/java/com/rain/browser/downloads/DownloadQueueJobServiceTest.kt` (DASH dispatch/recovery)
- Android instrumentation tests for local MPD playback on supported Android 16 devices.

The list is a reviewed change map, not permission to edit any file before approval. If source inspection reveals a required additional file, report it before expanding scope.

## 13. Failure and recovery matrix

| Condition | Required result |
|---|---|
| Candidate changed/expired before confirmation | Reject and rescan |
| MPD malformed, dynamic or unsupported | Fail closed before enqueue |
| DRM / ContentProtection / encrypted segments | Reject; no license/key request |
| Unsupported codec or decoder | Do not enqueue or do not mark READY |
| Missing initialization/media segment | Fail package validation |
| Cross-origin segment | Fetch only without Cookie/Authorization |
| Redirect to invalid URL or HTTPS downgrade | Reject safely |
| 401/403 or expired signed source | `NEEDS_AUTHORIZATION`; require user action |
| Transient segment failure with valid context | Bounded retry/checkpoint |
| Process death / lost authorization | `NEEDS_AUTHORIZATION`; do not auto-replay |
| Segment checksum mismatch | Redownload if authorized; otherwise fail corrupted |
| User cancel | `CANCELED`; delete only incomplete staging package |
| Low storage | `PAUSED_STORAGE`; preserve completed package data |
| Player preparation failure | Never READY; show safe error |

## 14. Acceptance criteria

- [ ] Static one-Period clear VOD MPD with supported fMP4 H.264 + AAC-LC representations parses correctly.
- [ ] SegmentTemplate finite timeline and duration modes work for supported tokens.
- [ ] SegmentList finite sequence works, including supported single byte ranges; duration/timescale or finite SegmentTimeline timing is preserved in the generated offline MPD, and untimed or count-mismatched lists fail closed.
- [ ] Dynamic/live, multi-Period, SegmentBase, DRM, encrypted, unsupported codecs and malformed MPDs fail closed.
- [ ] User selects/ confirms one video and one audio Representation.
- [ ] Offline package contains normalized local MPD and all required local segments; no remote secret-bearing URL remains.
- [ ] Package validation verifies containment, file existence, size and SHA-256.
- [ ] Existing RAIN Media3 player prepares the local MPD and only then allows READY.
- [ ] DASH uses the existing Central Queue / UIDT with global concurrency 2 across every engine.
- [ ] FIFO, deduplication, leases, CAS, pause/cancel/retry and process-death recovery remain valid.
- [ ] Cross-origin, redirect, credential-redaction and HTTPS downgrade tests pass.
- [ ] HLS and Direct Video regression tests remain green.
- [ ] Dependency version/license/provenance checks pass.
- [ ] Lint, debug build, unit tests and Android 16 instrumentation pass.
- [ ] No release workflow, signing, Application ID, PR merge or APK publication changes occur.

## 15. Go / No-Go

**Recommendation: GO, limited to the static clear VOD profile above, conditional on owner approval.** A separate parser/downloader/package validator and Media3 DASH playback module are required. The HLS implementation is not a DASH substitute.

**Owner decision required:** Explicitly approve this SPEC-05B before any source, dependency, database, manifest or player implementation begins.
