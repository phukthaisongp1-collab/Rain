# RAIN Player — Maximum Native Playback Master Plan

- **Project:** RAIN Browser / RAIN Player
- **Repository:** `phukthaisongp1-collab/Rain`
- **Project status:** **IN PROGRESS**
- **Plan owner:** Project owner / CEO
- **Implementation role:** Developer
- **Last updated:** 2026-12-03
- **Related technical specification:** [RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md](RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md)
- **Progress tracker:** [RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER.md](RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER.md)
- **Current implementation PR:** [PR #93 — RAIN Player eight-method detection pipeline](https://github.com/phukthaisongp1-collab/Rain/pull/93)

## 1. Mission and outcome

RAIN Browser must make the **RAIN Player the preferred playback destination for as many website videos as can be safely and reliably supported**.

When a user starts a website video through the existing approved fullscreen takeover flow, RAIN must automatically evaluate the eight detection methods in the fixed order below. The user must not need to select or manually run detection methods.

The objective is maximum practical native playback coverage, not an unsafe promise to extract every video. A video must only be taken over when RAIN can prove that the source belongs to the active video/session, validate it under the existing security rules, and demonstrate actual playback through the existing shared RAIN Player. If no safe native route succeeds, the website player must remain usable.

### Definition of success

A video counts as a **RAIN Player success** only when:
1. the candidate is tied to the current active video and playback session;
2. the existing source resolver and security policies accept it;
3. the existing shared RAIN Player / PlayerEngine / Media3 path receives it;
4. actual playback is evidenced (video first frame/render evidence, or audio-only playback progression); and
5. the website player is paused without leaving duplicate audio/video playback.

Finding a URL, opening the RAIN Player screen, preparing a Media3 item, reaching STATE_READY, or launching an external app is not by itself a successful RAIN Player playback.

## 2. Runtime order — fixed and mandatory

The pipeline must evaluate methods sequentially in this exact order and stop immediately after proven RAIN Player playback:

| Order | Method | Intended contribution | Safe capability boundary |
|---:|---|---|---|
| 1 | HTML5 Video Detection | Read the active video element and exact current source; detect dynamic insertion/source changes | Current document and exact active element/source |
| 2 | HLS Streaming | Resolve and play the active video's HLS playlist | Existing HLS URL, playlist, redirect, DNS/socket and Media3 validation |
| 3 | Network Video Detection | Find media requests that correspond to the active video | Passive observation only; exact ownership/correlation required |
| 4 | HTTP Headers / Referer / Cookies | Diagnose request-context differences and apply permitted request metadata | No cookies, Authorization, bearer tokens, session IDs or signed credentials; only explicitly approved non-secret headers |
| 5 | External Players | Offer a compatible external app when RAIN cannot natively decode a safe direct-media source | Explicit user consent; external playback is not RAIN Player success |
| 6 | Iframe Detection | Find the active video in an iframe | Same-origin only unless a separately approved safe mechanism exists |
| 7 | Browser Extensions / Userscripts techniques | Apply reviewed RAIN-owned site/player adapters | No desktop-extension claim and no arbitrary downloaded scripts |
| 8 | Blob / Media Source Extensions (MSE) | Map a Blob object URL to its exact original source when provable | No guessing, memory scraping, MSE buffer reconstruction, DRM extraction or access-control bypass |

**Do not reorder methods by confidence or convenience.** Confidence/evidence may rank multiple candidates inside one method only. It must never cause methods to run concurrently or change the owner-approved 1–8 order.

Method 5 remains step 5. It is a user-controlled alternative route, not a native RAIN Player success. If the user declines, cancels, or no compatible app exists, continue at method 6. If an external app launches, suspend the pipeline for that session and revalidate the session before resuming on return.

## 3. Capability tiers

Tiers describe the engineering approach, not a replacement for the fixed runtime order.

- **Tier A — Core native capability:** methods 1–4. Prioritize robust source detection, HLS handling, deterministic active-video attribution and safe request diagnostics.
- **Tier B — Conditional browser capability:** methods 6 and 8. Implement where the current WebView can prove same-origin ownership or exact Blob-to-source mapping; otherwise fail closed with a recorded reason.
- **Tier C — Controlled compatibility paths:** methods 5 and 7. External handoff always requires consent. In-app adapters must be RAIN-owned, reviewed, narrowly origin-scoped and testable.

“Full capability” means the strongest safe implementation possible under Android WebView, Media3, website behavior and the current security policy. It does not mean bypassing protected content or claiming unsupported browser capabilities.

## 4. Required processing architecture

Preserve the existing project architecture. The conceptual path is:

```text
Active website video / fullscreen takeover
                  |
                  v
        Detection coordinator
          (one session, ordered)
                  |
                  v
        Active-video ownership check
                  |
                  v
       Existing source validation
                  |
                  v
       Existing RAIN Player bridge
                  |
                  v
       Media3 playback proof gate
             /          \
          success       failure
            |              |
            v              v
      Stop pipeline    Cleanup + restore
                       website playback
                            |
                            v
                     Next method 1–8
                            |
                            v
                    Website fallback
```

The coordinator must:
- own the one active detection session and run methods sequentially;
- use a session/generation identity and cancellation token;
- cancel old work on source, tab, navigation, fullscreen or Activity lifecycle changes;
- reject stale callbacks and duplicate handoffs;
- release a failed attempt before continuing;
- prevent simultaneous audible/visible website and RAIN playback;
- restore the website player only when the original source/session is still current;
- stop permanently for that session after actual RAIN Player playback succeeds; and
- avoid restarting the full chain for an unchanged, already-exhausted source.

Reuse the current shared `RainPlayerView`, `PlayerEngine`, Media3 engine, validators, secure HTTP client and existing WebView bridge. Do not create a second player, engine, browser extension runtime, repository, or parallel playback architecture.

## 5. Active-video ownership and candidate confidence

A candidate must belong to the current active playback session. Prefer exact evidence from the active element, its current source, an explicitly observed same-origin frame, or a documented player API tied to that exact element.

Never promote a candidate merely because:
- its filename looks like a video;
- it was requested near the time playback started;
- it appears in a page-wide resource list;
- it belongs to an advertisement, preload, background audio or another video element; or
- a Blob/MSE object exists without a provable original source.

If a method finds multiple candidates, confidence may rank them within that method using deterministic evidence such as exact active-element identity, current-source equality, media type and current-session association. Confidence must not relax validation or change method order.

## 6. Playback proof, recovery and failure reasons

### Native playback proof

- Video: require actual rendered first-frame/video output evidence from the existing Media3 integration.
- Audio-only: require playback-position progression, not merely a ready/prepared state.
- A candidate is not successful while buffering or before proof is observed.
- Use bounded, method-specific timeouts and evidence windows supported by tests; do not add arbitrary fixed long waits.
- On failure, release the native attempt, safely restore website playback if the same session remains active, then advance.

### Standard diagnostic reason codes

Use stable, privacy-safe reason categories, including:
`NO_SOURCE`, `NOT_ACTIVE_VIDEO`, `OWNERSHIP_MISMATCH`, `CORS_BLOCKED`, `NEED_AUTH`, `UNSUPPORTED_FORMAT`, `PLAYBACK_TIMEOUT`, `USER_CANCELLED`, `NO_EXTERNAL_APP`, `SECURITY_REJECTED`, `DUPLICATE_CANDIDATE`, `STALE_SESSION`, `CLEANUP_FAILED`.

Diagnostics may record method, result, sanitized media type, elapsed time and reason code. Never persist or log full signed URLs, query strings, cookies, Authorization values, tokens, personal page data or other secrets.

### Kill switch / website recovery

At every failure, cancellation, timeout, unsupported outcome or security rejection, RAIN must retain a reliable route back to the website player. Security rejection must not be retried through another method to bypass the same policy. If a recovery path itself fails, record it as a blocking defect rather than claiming success.

## 7. Security and product boundaries

- Preserve the current URL, DNS, socket, redirect, WebView origin and source-validation policies.
- Do not extract, forward or persist WebView cookies, Authorization, bearer tokens, session identifiers, signed credentials or private page-derived secrets.
- Do not bypass DRM, paywalls, anti-bot controls, authentication or other access controls.
- Do not reconstruct MSE buffers, inspect arbitrary browser memory or guess Blob sources.
- Do not loosen cross-origin restrictions or add a broadly callable native bridge.
- Do not run arbitrary downloaded userscripts or claim desktop extensions work inside Android WebView.
- Do not silently launch an external player.
- Do not change inline-video behavior, unrelated browser features, app identity, version metadata, Keystore, Signing Certificate, Release workflow or Official APK distribution as part of this workstream.

If a capability requires weakening an existing security policy, stop and request a separate owner decision. The correct result may be a tested `UNSUPPORTED` outcome.

## 8. Work phases and completion gates

1. **Plan baseline:** maintain this master plan and the independent progress tracker; preserve the source-backed audit of PR #93.
2. **Review current implementation:** inspect PR #93 source, tests, exact head and CI before changing any implementation already present there.
3. **Close core gaps:** improve active-video ownership, network attribution and safe request diagnostics where the source and tests prove a safe path.
4. **Complete conditional paths:** validate same-origin iframe and reviewed adapters; prove Blob mapping and retain fail-closed MSE behavior where no exact source exists.
5. **Harden lifecycle and recovery:** verify cancellation, timeout, duplicate suppression, source changes, external-player cancel/return and website restoration.
6. **Integrated verification:** run focused tests during implementation, then the agreed integrated unit/instrumentation/lint/build checks on the exact final PR head.
7. **Device acceptance:** only after an authorized update is installed over the existing app; track separately from GitHub code/CI completion.

Do not redo a completed task. Before coding, check the tracker and existing PR diff; add a new task only when evidence identifies a real gap or regression.

## 9. Acceptance checklist

- [ ] All eight methods are registered and executed in exact order 1–8.
- [ ] The pipeline is automatic and has one coordinator/session.
- [ ] Every native candidate is tied to the active video/session and passes existing validators.
- [ ] Actual RAIN Player playback proof is required before stopping.
- [ ] A successful RAIN Player session stops all further methods.
- [ ] Failure/cancellation cleans up and advances without duplicate playback.
- [ ] External playback requires consent and is not counted as native success.
- [ ] Network, iframe, adapters and Blob/MSE use evidence-based ownership and fail closed when needed.
- [ ] No credential forwarding, DRM bypass or security-policy weakening is introduced.
- [ ] Website playback is recoverable after failed or exhausted attempts.
- [ ] Each method has focused positive/negative coverage where technically supported.
- [ ] Integrated exact-head CI passes.
- [ ] Website-specific and physical-device acceptance are recorded separately.

The project is not complete merely because the eight method classes exist or the app builds. Completion requires the acceptance checklist, transparent unsupported limitations, exact-head CI and separate device/website evidence.

## 10. Current work status

The project is **IN PROGRESS**. PR #93 contains the current implementation candidate, but it is not equivalent to a merged, fully accepted feature. Its method-level implementation and remaining gaps are recorded in the [progress tracker](RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER.md).

The plan/tracker documentation PR is separate and documentation-only. Merging that documentation does not merge PR #93, certify the implementation, or authorize an APK/Release.

## 11. Source specifications and decision precedence

This master plan consolidates the owner-approved eight-method objective and the five advisor recommendation sets. For implementation details, consult [RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md](RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md) and [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md).

If a recommendation conflicts with the fixed method order, existing security policy or product boundaries, preserve the owner-approved order and stricter security boundary. Do not resolve a material ambiguity by guessing; ask the owner/PM.
