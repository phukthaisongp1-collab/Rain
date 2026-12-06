# DEV-03 — HLS Capability Audit

**Date:** 2026-12-07  
**Status:** Baseline audit complete; stable manifest identity and validated rendition-selection model implemented; package/UI/service integration remains in progress  
**Baseline commit:** `2f95b1af02ff0fd4b221d83902cb92cc0adc8634`  
**Specification:** `docs/specs/SPEC-03-PHASE-3-HLS-ENGINE-IMPROVEMENTS-2026-12-06.md`

## Scope

This audit covers the existing HLS implementation only. It does not authorize or implement Direct Audio, DASH/MPD, Central Download Queue, generic file downloads, or changes to release/signing configuration. Direct Audio remains Phase 5.

## Existing components traced

- `HlsPlaylistRegistry.kt` — per-WebView candidate registry.
- `HlsPlaylistFetcher.kt` and `HlsHttpClient.kt` — playlist/resource retrieval and redirect/network policy.
- `HlsPlaylistParser.kt` — Master/Media parsing, variant/rendition metadata, AES-128 policy, and feature rejection.
- `HlsPackageDownloader.kt` — stream preparation, segment transfer orchestration, package assembly and live-capture recovery.
- `HlsSegmentDownloader.kt` — bounded segment/map transfer, checksummed resume chunks and temporary-file handling.
- `HlsDownloadService.kt` — foreground service, task execution and repository state transitions.
- `HlsPackageValidator.kt` / `HlsPlaybackPlaylistValidator.kt` — package and player-readiness validation.
- `MainActivity.kt` — playlist inspection and confirmation UI.
- `VideoRepository.kt` — persisted task state and Offline Player validation gate.

## Capability matrix — observed baseline

| Capability | Existing behavior | Phase 3 action |
|---|---|---|
| Master playlist variants | Parser extracts bandwidth, average bandwidth, resolution, codecs and URI | Preserve metadata; add stable identity and explicit selection |
| AUDIO/SUBTITLES | Parser extracts group metadata and checks that referenced groups exist | Validate exact group mapping and expose only valid choices |
| Download selection | MainActivity summary says all supported qualities/tracks will be packaged; package preparation expands every variant and external rendition | Replace all-stream behavior with one selected video variant and only its selected audio/subtitle renditions |
| In-band audio | Variant may reference an AUDIO group whose rendition URI is blank | Preserve as muxed/in-band; do not create a separate audio download |
| EXT-X-MAP | URI map is parsed, fetched and copied; BYTERANGE on map is rejected | Preserve URI map support; keep map byte-range explicitly unsupported unless separately implemented and tested |
| EXT-X-BYTERANGE | Parser rejects byte-range segments | Implement correct offset/length semantics with HTTP range and tests, or fail closed |
| Discontinuity | Parser rejects discontinuity tags | Preserve boundaries in local playlist/package or reject safely |
| AES-128 | Identity key format is accepted; key is fetched under existing public-resource policy and decrypted | Reuse Phase 2 authorized context only within its origin policy; no access-control bypass |
| SAMPLE-AES / DRM | Parser rejects SAMPLE-AES, unsupported key formats and session keys | Keep fail-closed behavior |
| Low-latency / delta playlist | PART, PRELOAD-HINT, SERVER-CONTROL, SKIP and RENDITION-REPORT are rejected | Keep unsupported unless separately approved |
| Nested master / I-frame / steering / DEFINE / image streams | Rejected or unsupported | Keep fail-closed |
| VOD package integrity | Segment chunks have resume metadata/checksums; package validator checks final package | Add selected-track graph and gap/map/sequence validation |
| Live recovery | Existing capture state and sequence recovery are present | Preserve and add regression coverage |
| Request context | HLS fetch path currently uses HlsHttpClient without a Phase 2 AuthorizedMediaRequestContext parameter | Add safe context plumbing for playlist/variant/rendition/segment/map/key requests; revalidate every hop |
| Background service | HLS service currently runs a single-thread worker as DATA_SYNC foreground service | Keep transitional service in Phase 3; add Android 15+ timeout-safe checkpoint/shutdown; Phase 4 owns UIDT migration |
| Player readiness | Package validation and PENDING_PLAYER_VALIDATION gate exist | Preserve; do not equate package validity with playback compatibility |

## Confirmed implementation gaps

1. The current UI does not offer a video variant/rendition selection flow before starting a package.
2. `HlsPackageDownloader.prepare()` creates a stream for every Master variant and every external rendition.
3. `downloadVod()` downloads every prepared stream and `writeMasterPlaylist()` writes the resulting full stream set.
4. The request path has no explicit Phase 2 authorized request-context argument for HLS child resources.
5. Byte-range and discontinuity are rejected; map URI is supported but map byte-range is rejected.
6. Service timeout/process-death behavior needs targeted Android instrumentation evidence; static inspection alone is not runtime proof.


## Implementation progress — 2026-12-07

- Added `HlsManifestIdentity`: stable SHA-256-derived IDs for variants and renditions; IDs do not expose raw source URLs or query secrets.
- Added `HlsStreamSelection` and `resolveHlsStreamSelection`: resolves exactly one variant, enforces variant-to-group AUDIO/SUBTITLES membership, chooses a unique manifest-default audio track when unambiguous, treats no external audio group as muxed/in-band, and rejects missing or ambiguous choices.
- Added unit tests for stable identity, secret non-disclosure, selected group mapping, manifest default audio, ambiguous audio rejection, unrelated group rejection, and in-band audio behavior.
- Added dedicated Phase 3 lint/unit-test/debug-build workflow at `.github/workflows/phase3-hls-build-lint.yml`. It does not alter the Android release workflow.
- Automated execution result is pending; no build/test pass is claimed until GitHub Actions reports it.

## Implementation order

1. Introduce a validated HLS selection model with stable variant identity and exact AUDIO/SUBTITLES group binding.
2. Carry the selected model from the confirmation UI into the HLS task without adding a database schema migration.
3. Restrict package preparation, transfer, local master playlist and validation to selected tracks only.
4. Add safe Phase 2 request-context propagation through every HLS request and redirect hop.
5. Implement or explicitly reject byte-range/discontinuity features according to testable capability.
6. Harden package recovery, service timeout checkpointing and regression tests.

## Guardrails

- No DRM, SAMPLE-AES, license, paywall, authentication or access-control bypass.
- No raw Cookie, Authorization, token or signed URL persistence/logging.
- No changes to Application ID, Keystore, Signing Certificate or `.github/workflows/android-release.yml`.
- No Candidate/Official APK, GitHub Release, PR merge or real-device testing before Phase 6.
- Do not migrate the global scheduler/queue in Phase 3; that belongs to Phase 4.

## Evidence and limitations

This is a static source audit against the Phase 2 verified branch head. It does not claim that HLS runtime behavior, Android service timeout behavior, or real-device acceptance has been tested. Required parser/package/instrumentation tests remain part of DEV-03 verification.
