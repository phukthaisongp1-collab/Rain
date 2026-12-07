# SPEC-05A — Direct Audio Download Implementation

**Date:** 2026-12-08  
**Status:** DRAFT FOR OWNER APPROVAL — implementation NOT authorized  
**Repository:** \`phukthaisongp1-collab/Rain\`  
**Branch:** \`feature/DEV-04-central-download-queue-uidt-20261207\`  
**Scope dependency:** Phase 5 Audio / DASH Feasibility Technical Assessment  
**Application ID:** \`com.rain.browser\`

> This is an implementation proposal only. No application source, database, manifest, dependency, release workflow, APK, or signing material is changed by this document. Source implementation may begin only after the owner explicitly approves this SPEC.

## 1. Goal

Add a complete, user-confirmed Direct Audio download path that uses the existing Central Queue / UIDT lifecycle, stores audio independently from video records, exposes an Audio category in the existing Library navigation, and validates playback with the existing RAIN player component.

Detection is already present in \`MediaCandidateAggregator\`; detection alone must not be presented as download support.

## 2. Scope

- Direct HTTP(S) audio downloads only.
- Initial supported output profile:
  - MP3: MPEG audio Layer III in an MP3 stream.
  - AAC: AAC-LC in ADTS framing.
  - M4A: AAC-LC in ISO-BMFF / M4A.
- Explicit user confirmation before network transfer.
- Ephemeral authorized request context; no credential persistence.
- Resumable transfer where the server provides safe range/validator support.
- Independent \`AudioRecord\` / \`AudioRepository\` and an additive \`audio_records\` table.
- Shared Central Queue, UIDT notification, global concurrency limit of 2, FIFO, lease/generation/CAS, pause/cancel/retry and recovery.
- Audio category entry in the existing Library navigation.
- Playback through the existing \`RainPlayerView\` and Media3 player engine; no player redesign.

## 3. Non-goals

- OGG, Opus, FLAC, WAV, ALAC, lossless or multichannel profiles in the first implementation.
- HLS audio-only rendition extraction.
- Audio extraction/transcoding from video.
- DRM, encrypted media, paywall, login or access-control bypass.
- Background playback service, playlists, equalizer, tags editor or new player UX.
- New permissions, paid services, paid runners, or recurring costs.
- Changes to Application ID, Keystore, Signing Certificate, release workflow, PR merge or APK publication.
- Reuse of decompiled reference-app code/assets.

## 4. Verified current source constraints

The current branch has the following verified implementation facts:

1. \`MediaCandidateAggregator.MediaKind.DIRECT_AUDIO\` recognizes \`audio/*\`, \`.mp3\`, \`.aac\`, \`.m4a\`, \`.ogg\` and \`.opus\`; this is classification only.
2. \`VideoContainerValidator\` accepts video MIME/container families only and maps \`.m4a\` to \`video/mp4\`; it must not be reused as an audio validator.
3. Existing persistent records are \`VideoRecord\` in \`videos\`, with \`VideoRepository\`; existing Library screen is \`VideoLibraryActivity\`.
4. \`DownloadQueueRepository\` currently has \`QueueEngine.DIRECT\` and \`QueueEngine.HLS\`; \`QueueTask.videoId\` and SQLite \`queue_tasks.video_id\` are the owner-record key. The queue table has no foreign key to \`videos\`.
5. \`DownloadQueueJobService\` resolves every task through \`VideoRepository\` before dispatch and has engine-specific Direct/HLS paths. Audio requires an explicit branch before video-record resolution.
6. \`SqliteStorage.DATABASE_VERSION\` is 10. Queue migration must be additive and preserve all existing records and queue rows.
7. \`RainPlayerView\` already requests audio focus, pauses on audio-becoming-noisy and uses the existing Media3 player engine. \`VideoPlayerActivity\` applies video-only container checks, so the audio entry path must not call those video checks.
8. \`AuthorizedMediaRequestContext.headersFor\` is short-lived and keeps Cookie/Authorization origin-bound; the existing security behavior must be preserved.

## 5. Data model and migration

### 5.1 AudioRecord

Add an independent \`AudioRecord\` model with at least:

- \`id\`, redacted \`sourceReference\`, safe \`title\`
- normalized \`mimeType\`, validated \`container\`, validated \`codec\`
- \`durationMs\`, \`sizeBytes\`, \`bytesDownloaded\`
- \`filePath\`, \`status\`, \`downloadedAt\`, \`expiresAt\`
- \`isLiked\`, \`lastError\`, \`etag\`, \`lastModified\`, \`checksumSha256\`
- \`authorizationConfirmed\`, \`playbackPositionMs\`, \`createdAt\`, \`updatedAt\`

Do not store raw source URLs, Cookie, Authorization, signed query values, user-agent, or request headers.

### 5.2 Audio status

Use explicit states corresponding to the existing download lifecycle:

\`QUEUED\`, \`DOWNLOADING\`, \`VERIFYING\`, \`PENDING_PLAYER_VALIDATION\`, \`READY\`, \`PAUSED\`, \`PAUSED_STORAGE\`, \`NEEDS_AUTHORIZATION\`, \`SOURCE_EXPIRED\`, \`FAILED\`, \`FAILED_CORRUPTED\`, \`CANCELED\`, \`MISSING\`.

The queue remains the authoritative scheduler/state-transition owner. Audio status is the library-facing projection and must be reconciled with the queue state.

### 5.3 SQLite migration

- Increment database version from 10 to 11 only in the approved implementation.
- Create \`audio_records\` and its required indexes.
- Add \`media_type TEXT NOT NULL DEFAULT 'VIDEO'\` and \`media_id TEXT NOT NULL DEFAULT ''\` to \`queue_tasks\`.
- Backfill every existing queue row with \`media_type='VIDEO'\` and \`media_id=video_id\`.
- Keep \`video_id\` unchanged for backward compatibility; it remains populated with the same owner ID for new Audio rows. New code must use \`media_type/media_id\` as the canonical owner key.
- Add a unique active-task index on \`(media_type, media_id)\` with the same active states as the current video index.
- Keep existing indexes and rows; no table drop, rename, destructive rebuild, or second database.
- Add migration tests proving existing bookmarks, videos, queue rows, task states, leases, fingerprints, and checkpoints are unchanged.

## 6. Queue and transfer contract

### 6.1 Queue engine

Add \`QueueEngine.AUDIO\`. Existing \`DIRECT\` and \`HLS\` behavior must remain unchanged. \`DASH\` is defined by SPEC-05B and must not be implemented as part of Audio.

### 6.2 Enqueue flow

1. User selects a candidate classified as \`DIRECT_AUDIO\`.
2. Revalidate that the candidate still belongs to the active tab/page and is not expired/protected.
3. Show the existing explicit rights/authorization confirmation.
4. Build an ephemeral \`AuthorizedMediaRequestContext\` after confirmation.
5. Fetch metadata and validate the response MIME and supported audio signature before creating a usable task.
6. Create an Audio record with a redacted source reference.
7. Enqueue one \`AUDIO\` task through the shared \`DownloadQueueRepository\`, using \`media_type='AUDIO'\` and \`media_id=AudioRecord.id\`.
8. Register the raw URL, User-Agent and request context only in a process-local Audio request registry, then schedule the existing UIDT job.

### 6.3 Transfer behavior

- Use OkHttp and existing RAIN URL/redirect/security policy primitives where their semantics are suitable; do not weaken the existing Direct Video path.
- Request \`Accept: audio/*, application/octet-stream;q=0.8, */*;q=0.1\`; validate actual response headers and bytes rather than trusting the extension.
- Support HTTP Range resume only when the server returns a consistent partial response and matching ETag/Last-Modified validators. If validators or range semantics are inconsistent, restart the Audio staging file safely rather than append uncertain bytes.
- Write to a managed staging file under app-specific RAIN storage, then atomically promote only after structural validation.
- Do not publish a partial file as READY.
- Bound response metadata, header values, title length and error text. Error codes persisted to queue must match the existing safe error-code pattern.
- Enforce storage availability and cancellation checks while reading and writing.

### 6.4 Validation

Create \`AudioContainerValidator\` separate from \`VideoContainerValidator\`.

- MP3: verify ID3 header when present and/or valid MPEG audio frame sync and bounded frame structure.
- AAC: require ADTS sync/header and valid frame length; do not accept raw AAC/ADIF under the ADTS profile.
- M4A: require ISO-BMFF \`ftyp\` signature and confirm AAC-LC track metadata through Media3/Android media inspection.
- MIME, extension, container and codec must agree. Ambiguous, mismatched, truncated, empty, encrypted or unsupported files fail closed.
- Check decoder availability on the target Android device; successful signature validation alone is not proof of playback support.
- Compute SHA-256 before pending-player-validation and verify it again before READY.

## 7. Playback and Library

- Add an Audio category entry to the existing Library navigation and an \`AudioLibraryActivity\` (or equivalent isolated Audio list screen) backed only by \`AudioRepository\`.
- Keep the existing Video Library list, record behavior, retention, and playback route unchanged.
- Add \`AudioPlayerActivity\` as a thin entry point that validates an AudioRecord and invokes the existing \`RainPlayerView\`; do not fork or redesign the player UI/engine.
- Use the existing player-prepared callback as the readiness gate. Only after Media3 reports prepared/ready and the Audio file path, size, container, codec and checksum are revalidated may Audio status and queue task become READY.
- Persist and restore Audio playback position using the Audio record.
- If the current player cannot prepare a specific codec/container, leave the record non-READY and report a safe unsupported-playback state; do not mark it READY merely because the file downloaded.

## 8. Queue service integration

Update \`DownloadQueueManager\` and \`DownloadQueueJobService\` so Audio tasks are handled before the current unconditional \`VideoRepository.get(task.videoId)\` path.

- Add \`enqueueAudio\`, Audio request-context registry operations, Audio cancellation, retry and resume handling.
- Dispatch \`QueueEngine.AUDIO\` to \`DirectAudioDownloadEngine\` and \`AudioRepository\`.
- Keep the same \`DownloadQueueJobService\`, worker pool, UIDT notification contract and \`DownloadQueueRepository.GLOBAL_CONCURRENCY_LIMIT = 2\`.
- Preserve FIFO and lease/generation/CAS checks for all engines.
- Extend interruption recovery to check for a live Audio request context. If the process died or the request context expired, transition to \`NEEDS_AUTHORIZATION\`; never silently replay credentials or auto-retry after Android Task Manager Stop.
- Do not schedule a second UIDT job or create a second queue/database.

## 9. Security and privacy

- Only explicit user-confirmed HTTP(S) candidates are eligible.
- Never forward Cookie or Authorization to a different origin. Authorization may be sent only to the exact authorized media URL under the existing policy.
- Cross-origin redirects/segments may proceed only without origin-bound credentials, with HTTPS downgrade rejected and all redirect targets revalidated.
- Keep raw URLs and secrets in memory only. Persist only a redacted source reference and SHA-256 fingerprints.
- Never put raw URLs, query strings, Cookie, Authorization or signed tokens in logs, notifications, analytics, exceptions, database fields or diagnostics.
- Reject DRM/protected/encrypted sources and do not bypass access controls.
- No new Android permission is expected; Audio files remain in app-specific storage.

## 10. Exact implementation file map

Expected new files:
- \`app/src/main/java/com/rain/browser/data/AudioRecord.kt\`
- \`app/src/main/java/com/rain/browser/data/AudioRepository.kt\`
- \`app/src/main/java/com/rain/browser/downloads/AudioContainerValidator.kt\`
- \`app/src/main/java/com/rain/browser/downloads/DirectAudioDownloadEngine.kt\`
- \`app/src/main/java/com/rain/browser/downloads/AudioQueueRequestRegistry.kt\`
- \`app/src/main/java/com/rain/browser/library/AudioLibraryActivity.kt\`
- \`app/src/main/java/com/rain/browser/player/AudioPlayerActivity.kt\`

Expected modified files:
- \`app/src/main/java/com/rain/browser/data/Storage.kt\`
- \`app/src/main/java/com/rain/browser/data/DownloadQueueRepository.kt\`
- \`app/src/main/java/com/rain/browser/downloads/DownloadQueueManager.kt\`
- \`app/src/main/java/com/rain/browser/downloads/DownloadQueueJobService.kt\`
- \`app/src/main/java/com/rain/browser/library/VideoLibraryActivity.kt\` (Audio category navigation only)
- \`app/src/main/java/com/rain/browser/MainActivity.kt\` (route confirmed Audio candidates into Audio confirmation/enqueue path; preserve existing Video/HLS flow)
- Existing manifest only if the new Activity is not already covered by the app's current registration conventions; no permission changes.

Expected tests:
- \`app/src/test/java/com/rain/browser/downloads/AudioContainerValidatorTest.kt\`
- \`app/src/test/java/com/rain/browser/downloads/DirectAudioDownloadEngineTest.kt\`
- \`app/src/test/java/com/rain/browser/data/AudioRepositoryTest.kt\`
- \`app/src/test/java/com/rain/browser/data/DownloadQueueRepositoryTest.kt\` (Audio/Video mixed concurrency and migration)
- \`app/src/test/java/com/rain/browser/downloads/DownloadQueueJobServiceTest.kt\` (Audio dispatch/recovery)
- Player readiness instrumentation for MP3/AAC-LC M4A fixtures.

The list is a reviewed change map, not permission to edit any file before approval. If source inspection reveals a required additional file, report it before expanding scope.

## 11. Failure and recovery matrix

| Condition | Required result |
|---|---|
| Candidate changed/expired before confirmation | Reject and request a fresh scan |
| 401/403 or expired signed source | \`NEEDS_AUTHORIZATION\`; require user action |
| Redirect to invalid URL or HTTPS downgrade | Reject safely |
| Cross-origin redirect | Continue only with no Cookie/Authorization; revalidate every hop |
| MIME/signature/codec mismatch | \`FAILED_CORRUPTED\` or safe unsupported state; never READY |
| Unsupported decoder | Keep non-READY; show clear playback limitation |
| Network interruption with valid Range validators | Preserve verified checkpoint and resume |
| Range/validator mismatch | Discard unsafe partial data and restart staging safely |
| Low storage | \`PAUSED_STORAGE\`; preserve existing completed files |
| User cancel | \`CANCELED\`; remove only this task's incomplete staging data |
| Process death / lost in-memory authorization | \`NEEDS_AUTHORIZATION\`; do not auto-replay |
| Player preparation failure | \`FAILED\` or playback-unsupported state; never READY |

## 12. Acceptance criteria

- [ ] MP3, AAC-ADTS and AAC-LC M4A fixtures download, validate and play on supported test devices.
- [ ] OGG/Opus and other out-of-scope formats are not incorrectly reported as supported.
- [ ] Audio has a separate persistent record/repository and Audio Library category.
- [ ] Existing Video Library and Direct/HLS flows remain behaviorally unchanged.
- [ ] Audio uses the shared queue and global concurrency never exceeds 2 across Direct, HLS and Audio.
- [ ] FIFO, deduplication, leases, CAS, cancellation, pause/resume, retry and UIDT recovery remain valid.
- [ ] SQLite v10→v11 migration is additive and preserves all existing rows and data.
- [ ] Raw URLs and credentials are absent from persisted download tables, logs, notifications and diagnostics.
- [ ] Playback readiness is verified by the existing Media3 player before READY.
- [ ] Automated tests, lint, debug build and Android 16 queue instrumentation pass.
- [ ] No release workflow, signing, Application ID, PR merge or APK publication changes occur.

## 13. Go / No-Go

**Recommendation: GO, conditional on owner approval.** The source already has candidate detection, OkHttp, Media3 playback, an audio-focus-aware player view, and a shared queue. A separate Audio model and validator are required because the current persistent model and container validator are video-specific.

**Owner decision required:** Explicitly approve this SPEC-05A before any source, schema, dependency, manifest or UI implementation begins.
