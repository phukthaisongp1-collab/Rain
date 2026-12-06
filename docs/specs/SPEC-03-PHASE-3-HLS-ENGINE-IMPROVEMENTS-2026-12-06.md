# SPEC-03 — Phase 3: Existing HLS Engine Improvements

**Status:** `WAITING_APPROVAL` · **Depends on:** ARC-01 + SPEC-01 + SPEC-02 approval · **Implementation:** NOT AUTHORIZED

## 1. Objective
ปรับปรุง HLS engine ที่มีอยู่ โดยไม่เขียนใหม่ทั้งหมด ให้ผู้ใช้เลือก Variant/Audio/Subtitle Rendition ได้ถูกต้อง จัดการ playlist/segment/recovery และตรวจสอบ package ได้ครบ โดยไม่ bypass DRM หรือ protected stream

## 2. Existing components to preserve
- `HlsPlaylistRegistry`, `HlsPlaylistFetcher`, `HlsPlaylistParser`
- `HlsHttpClient`, `HlsSegmentDownloader`, `HlsPackageDownloader`
- `HlsDownloadService`, `HlsPackageValidator`, `HlsPlaybackPlaylistValidator`
- Existing cancellation, segment metadata, checksum/integrity and live capture recovery
- `VideoRepository` HLS state transitions and Offline Player validation gate

ห้ามลบหรือเขียนทับ Engine ทั้งชุดโดยไม่มีหลักฐานว่า component เดิมใช้ต่อไม่ได้

## 3. Current observed limitations
- Parser มี Master variants และ AUDIO/SUBTITLES rendition metadata แล้ว
- MainActivity แสดง variants/renditions แต่ปัจจุบัน package confirmation ระบุว่าจะเก็บทุกคุณภาพ/track ที่รองรับ
- Parser ปฏิเสธ `EXT-X-MAP BYTERANGE` และ `EXT-X-BYTERANGE`
- Parser ปฏิเสธ I-frame playlist, SESSION-KEY, CONTENT-STEERING, DEFINE และ image stream
- HLS service ใช้ single-thread worker และ `FOREGROUND_SERVICE_TYPE_DATA_SYNC`
- Runtime behavior ของ recovery, process death และ Android 15/16 timeout ยังต้องพิสูจน์

## 4. Variant and rendition selection
1. Parse master playlist and expose stable variant IDs from URI fingerprint + manifest metadata.
2. Display resolution, bandwidth, codecs and estimated size only when known.
3. User selects exactly one video variant for the initial implementation.
4. Map selected variant's `AUDIO` and `SUBTITLES` group IDs to matching rendition entries.
5. If variant has no external audio group, treat audio as muxed/in-band; do not fabricate a separate track.
6. Let user select one audio rendition or the manifest-defined default when the user accepts the default.
7. Subtitle selection is optional; only selected supported subtitle rendition is fetched.
8. Do not fetch all variants/renditions unless user explicitly selects a documented multi-track/package option in a later approved scope.
9. If group references are missing, ambiguous or unsupported, reject the selection with a clear reason.

## 5. Playlist and segment capability matrix
| Feature | Required Phase 3 behavior |
|---|---|
| Master playlist / variants | Supported; user selection required |
| AUDIO/SUBTITLES rendition mapping | Support valid group mapping and selected tracks |
| Media playlist / sequence / EXTINF | Preserve existing support and strict validation |
| EXT-X-MAP | Support URI; byte-range map remains unsupported until explicitly implemented/tested |
| EXT-X-BYTERANGE | Add only with correct offset/length semantics and tests; otherwise fail closed |
| Discontinuity | Preserve boundaries in generated local playlist/package; if not safely representable, reject |
| AES-128 | Only standard HLS AES-128 where user is authorized and key URI is independently accessible under the same security policy; do not bypass access controls |
| SAMPLE-AES / DRM key formats / FairPlay / Widevine / PlayReady | Reject; no key/license extraction or decryption bypass |
| Low-Latency HLS parts/preload hints | Unsupported unless a later explicit capability spec is approved |
| Live playlist | Preserve existing supported capture behavior; explicit stop/finalization and recovery tests required |
| I-frame, content steering, variable substitution, image stream | Keep unsupported unless later specified and tested |
| Nested master playlist | Reject unless a separate tested requirement is approved |

## 6. Authorized request context
- Reuse the Phase 2 request-context interface for playlist, variant, rendition, segment, map and AES-128 key requests.
- Every URL is revalidated; redirects are revalidated.
- Credentials are origin-bound and stripped on origin change.
- Never persist raw secrets; process restart may require user reauthorization.
- If any child playlist/segment requires prohibited authentication or DRM/license handling, fail the package safely and clean only task-owned staging data.

## 7. Package and recovery behavior
- Preserve stable segment sequence, byte counts, checksums and manifest metadata.
- Download only selected streams and maintain a package graph linking selected video/audio/subtitle tracks.
- Verify every referenced local segment/map exists, has valid size and remains under managed directory.
- On resume, reconcile already-completed segments using source identity/sequence and stored validators; do not assume an existing segment is valid solely because the file exists.
- Process death must leave package either recoverable or explicitly failed/needs-authorization; never mark READY prematurely.
- Keep `PENDING_PLAYER_VALIDATION` gate; successful package validation alone must not claim playback compatibility.
- Final local playlist must preserve required track and discontinuity semantics.

## 8. Android background transition
- Until Phase 4 UIDT migration, the existing HLS service remains transitional.
- Add timeout-safe shutdown behavior for Android 15+ `dataSync` FGS and persist a recoverable checkpoint before stopping.
- A timeout must not crash the app, mark the package complete, or discard verified segments.
- Phase 4 owns migration of execution to UIDT; Phase 3 must not independently replace the global scheduler.

## 9. Acceptance criteria
- [ ] User can select one supported variant before transfer.
- [ ] Selected variant maps to correct audio/subtitle groups.
- [ ] Only selected streams are downloaded.
- [ ] Missing/ambiguous rendition group is rejected.
- [ ] Byte-range and discontinuity support is either implemented correctly with tests or clearly rejected; no silent corruption.
- [ ] AES-128 handling stays within the stated authorization/security boundary.
- [ ] SAMPLE-AES/DRM/protected playlists fail closed.
- [ ] Segment ordering, map references, checksum and package graph validate.
- [ ] Recovery after interruption does not skip, duplicate or corrupt segments.
- [ ] Android FGS timeout path shuts down safely and preserves state.
- [ ] Existing live capture behavior and Offline Player validation are not regressed.

## 10. Required tests
Parser fixtures for variants, duplicate variants, rendition group mapping, missing groups, URI resolution, malformed tags, byte ranges, map ranges, discontinuity, AES-128, SAMPLE-AES, SESSION-KEY, low-latency tags and live playlist. Package tests for selected-track output, segment gaps, duplicate sequence, missing map, checksum mismatch, path traversal, interrupted write, resume and process death. Instrumentation tests for notification, service timeout and Player-ready gate.

**Approval:** CEO approval of SPEC-03 is required before Phase 3 code changes.
