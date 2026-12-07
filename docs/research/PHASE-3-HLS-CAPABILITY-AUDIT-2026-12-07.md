# DEV-03 — HLS Capability Audit

**Date:** 2026-12-07  
**Status:** DONE — source implementation and automated CI verified; real-device acceptance remains deferred to Phase 6  
**Baseline commit:** `2f95b1af02ff0fd4b221d83902cb92cc0adc8634`  
**Verified implementation head:** `6435a173a362d24a7e57f2574711a9aa6b661d6e`  
**Branch:** `feature/DEV-03-hls-engine-improvements-20261207`  
**Specification:** `docs/specs/SPEC-03-PHASE-3-HLS-ENGINE-IMPROVEMENTS-2026-12-06.md`

## Scope and preserved architecture

This work improves the existing HLS engine only. It does not add Direct Audio, DASH/MPD, a central queue/UIDT scheduler, or generic downloads. Existing `HlsPlaylistRegistry`, `HlsPlaylistFetcher`, `HlsPlaylistParser`, `HlsHttpClient`, `HlsSegmentDownloader`, `HlsPackageDownloader`, `HlsDownloadService`, package validators, `VideoRepository` state transitions, cancellation, checksums, and Offline Player validation gate are retained.

## Implemented capability matrix

| Capability | Phase 3 result |
|---|---|
| Master variants | Stable opaque IDs derived from manifest entry metadata; UI presents resolution/bandwidth/codecs and requires one video variant |
| AUDIO/SUBTITLES | Selection is restricted to groups referenced by the chosen variant; one audio choice/default and optional one subtitle; in-band audio remains muxed |
| Package preparation | Only selected variant and selected external renditions are prepared/downloaded and written to the local master playlist |
| Selection recovery | Only opaque selected entry IDs are persisted; a changed selection cannot be mixed into an existing package |
| Authorized request context | Ephemeral Phase 2 context is passed to child playlist, rendition, segment, map and AES-128 key requests; target-origin filtering is re-evaluated for each redirect hop |
| AES-128 | Identity AES-128 remains supported only through independently accessible resources and the existing URL/origin security policy |
| DRM/protected streams | SAMPLE-AES, non-identity key formats, session keys and unsupported encryption remain fail-closed |
| Byte ranges | `EXT-X-BYTERANGE` and `EXT-X-MAP BYTERANGE` remain explicitly unsupported and rejected; no partial resource is silently treated as a complete segment |
| Discontinuity | `EXT-X-DISCONTINUITY` and `EXT-X-DISCONTINUITY-SEQUENCE` remain explicitly unsupported and rejected |
| LL-HLS/delta/nested master/I-frame/steering/DEFINE/image | Remain unsupported and fail closed |
| Segment integrity | Existing resume manifest fingerprints, byte counts and SHA-256 chunk verification are retained; invalid chunks are discarded and fetched again |
| Package graph | Validator checks local-only references, managed paths, selected single-variant graph, selected AUDIO/SUBTITLES group cardinality, map references, segment/EXTINF pairing, media sequence validity, target duration, gaps and unfinished playlists |
| Live capture | Existing sequence baseline, stop/finalization and recovery logic is preserved; recovered segment ordering and initialization maps are validated |
| Player readiness | Package remains `PENDING_PLAYER_VALIDATION`; it is not promoted to READY until the shared RAIN Player validation succeeds |
| Android FGS timeout | Timeout is distinguished from user cancellation, verified staging checkpoints are retained, and storage close is deferred until the transfer worker terminates; Phase 4 still owns UIDT migration |

## Security notes

- Authorization context is ephemeral and is not written into package or resume metadata.
- Selection metadata contains only opaque IDs; raw media URLs, query tokens, cookies and authorization values are not persisted.
- HLS HTTP requests retain URL validation, DNS/public-address screening, connected-socket screening and redirect validation.
- Credentials are only attached when the Phase 2 request context permits the target origin and exact authorization URL.
- HTTP 401/403 and protected content are not bypassed.
- No release/signing configuration, Application ID, Keystore, Signing Certificate, or Android release workflow was changed.

## Verification evidence

<badge color="success">All required source/CI checks passed</badge>

- Commit `6435a173a362d24a7e57f2574711a9aa6b661d6e` was the exact source head checked by both workflows.
- Phase 3 HLS Build and Verification: run [#47732418969](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47732418969) — success. Includes Android lint, unit tests and debug build. Test report artifact ID: `16022071869`.
- Android Build: run [#47732419050](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47732419050) — success. Includes lint, unit tests, KVM verification, Android 16 instrumentation, WebView Provider verification, debug APK install/launch and 30-second process stability smoke test. Build/diagnostic artifact ID: `16022777339`.
- Regression coverage passed for manifest identity and selection, ambiguous/mismatched rendition groups, in-band audio, selected package graph cardinality, media sequence defaults/invalid values, segment gaps, discontinuity and byte-range rejection, DRM rejection, live recovery, package path/reference validation, and Offline Player readiness.
- Android OS dataSync FGS timeout was not artificially triggered over its long platform time window. Timeout cancellation semantics are instrumented and the shutdown/checkpoint path is implemented; real platform timeout/device acceptance remains a Phase 6 validation item.
- No physical-device acceptance test has been run; it remains deferred until Phase 6.

## Phase 3 exit checklist

- [x] User can select exactly one supported video variant.
- [x] Selected variant is mapped to its AUDIO/SUBTITLES groups.
- [x] Only selected tracks are downloaded and emitted in the local package.
- [x] Missing, ambiguous and mismatched groups fail closed.
- [x] Byte-range and discontinuity features are explicitly rejected rather than silently corrupted.
- [x] AES-128 remains within the authorized resource policy; DRM/protected formats fail closed.
- [x] Package graph, local references, segment ordering, sequence, map and checksum integrity are validated.
- [x] Resume/recovery retains verified checkpoints and rejects changed source/selection identity.
- [x] FGS timeout path preserves checkpoints and avoids closing storage while the worker is still handling interruption.
- [x] Offline Player readiness gate remains in place.
- [x] Lint, unit tests and debug build pass on the verified source head.
- [x] Android 16 instrumentation and install-launch smoke test pass on the verified source head.
- [x] Both required GitHub Actions workflows succeed on the verified source head.

**Phase 3 is DONE for source implementation and automated CI.** Real-device acceptance, long-duration platform FGS timeout validation, and Candidate APK verification remain Phase 6 work. Phase 4 has not started.
