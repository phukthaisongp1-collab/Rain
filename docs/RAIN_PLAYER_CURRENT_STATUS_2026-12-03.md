# RAIN Player — Current Development Status

- **Status date:** 2026-12-03
- **Overall workstream:** IN PROGRESS — not complete
- **Repository:** [phukthaisongp1-collab/Rain](https://github.com/phukthaisongp1-collab/Rain)
- **Master plan:** [RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_PLAN.md](RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_PLAN.md)
- **Progress tracker:** [RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER.md](RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER.md)
- **Implementation PR:** [#93 — RAIN Player eight-method detection pipeline](https://github.com/phukthaisongp1-collab/Rain/pull/93)

## 1. Current GitHub state

| Item | Current status | Evidence |
|---|---|---|
| Master plan and tracker | Merged to `main` | PR #94; merge commit `851e97674e4bccccc3d42e260459a3a0ccd0f646` |
| RAIN Player implementation | In progress in PR #93 | PR is Open and Unmerged; base `main`; branch `feature/rain-player-eight-method-pipeline` |
| Source snapshot audited | `4d89bfd653dedd0aba41c8a8afe1326758a9b85b` | PR #93 head at the time of this status review |
| PR size at review | 34 changed files; 5,764 additions; 370 deletions | GitHub PR metadata |
| Integrated CI | Passed | Android Build Run #1393, ID `46983720239`, completed successfully on exact source head `4d89bfd653dedd0aba41c8a8afe1326758a9b85b` |
| Website acceptance | Not run in RAIN Browser | Seven owner-selected sites are listed in the tracker; no actual in-app playback result is claimed |
| Physical-device acceptance | Not run | Must be performed separately after an authorized update is installed |
| Official APK / release | Not performed | No APK publication or release-workflow change is part of this work |

**CI interpretation:** Run #1393 confirms the configured Android Build workflow passed for the recorded source commit. It does not prove all website players work, all eight methods are complete, or physical-device acceptance has passed.

## 2. Implementation coverage (candidate branch, not merged)

The implementation candidate contains the ordered eight-method pipeline and related validation, ownership, cancellation, player handoff and fallback code. The method-level status remains:

| # | Method | Current assessment | Remaining verification |
|---:|---|---|---|
| 1 | HTML5 Video Detection | Implemented in PR; acceptance pending | Dynamic insertion/source mutation, active element ownership and real sites |
| 2 | HLS Streaming | Implemented in PR; acceptance pending | Active-source correlation, playlist/redirect edge cases and device playback |
| 3 | Network Video Detection | Partial / fail-closed | WebView request observations cannot reliably identify the owning video element; retain exact active-source matching and test ads/preloads/unrelated requests |
| 4 | HTTP Headers / Referer | Partial, intentionally restrictive | Preserve narrow same-origin HTTPS origin-root Referer policy; never forward cookies, Authorization, bearer tokens or signed credentials |
| 5 | External Players | Controlled fallback implemented in PR | Consent/cancel/no-app/return behavior and website recovery; external playback is not RAIN Player success |
| 6 | Iframe Detection | Same-origin only / partial | Test same-origin handling; cross-origin remains inaccessible under current policy |
| 7 | Reviewed player adapters | Partial | Validate RAIN-owned Video.js, JW Player, hls.js and Shaka adapters; no arbitrary userscripts/extensions |
| 8 | Blob / MSE | Partial / fail-closed | Verify exact GET fetch/XHR Blob mapping and cleanup; opaque Blob/MSE reconstruction remains unsupported |

The pipeline must keep the approved order 1–8, stop only after actual shared RAIN Player playback evidence, and restore website playback when native playback fails.

## 3. Newly confirmed source-level gap: cancellable native handoff

During review of `VideoDetectionPipeline.kt` and `MainActivity.kt` at source head `4d89bfd...`, a lifecycle gap was identified:

- The pipeline's playback-handoff cancellation currently cancels its timeout future, but does not expose/call a cancellation handle for the native player startup itself.
- The MainActivity handoff starts `RainPlayerView` asynchronously and completes later from playback-start, playback-error or startup-timeout callbacks.
- The WebView/session cancellation path cancels the pipeline and removes pending session bookkeeping, but does not clearly cancel an in-flight, not-yet-confirmed native player startup associated with that session.
- Consequently, a timed-out or cancelled handoff may leave a native startup running while the pipeline proceeds to a later method. This risks overlapping attempts or stale playback callbacks.

**Status: Confirmed gap; source fix and regression tests are not yet implemented in this status snapshot.**

Required corrective work:
1. Give each native handoff a cancellable lifecycle handle tied to its session/generation.
2. On pipeline timeout, explicit cancellation, navigation/tab/lifecycle invalidation, cancel pending player startup and release/restore the correct website element before trying another method.
3. Guard late callbacks so they cannot complete or mutate a newer session.
4. Add deterministic tests for handoff timeout, explicit cancel, stale/late playback callbacks, cleanup and prevention of overlapping native players.
5. Run the full configured CI workflow on the exact resulting source HEAD and update this report/tracker with the actual result.

Do not solve this by weakening source validation, origin restrictions, credential policy or the fixed method order.

## 4. Website acceptance targets

The owner-selected acceptance set remains:

1. https://www.037-hdd.com/
2. https://www.037hd4k.com/
3. https://www.24hd.today/
4. https://www.bokoaz.com/
5. https://nungfree4k.co/
6. https://goseries4k.com/
7. https://fwip-tv.com/visionquest/

**All seven remain Not run in RAIN Browser.** Public-page inspection is not an in-app acceptance test. Record only sanitized evidence and never store signed media URLs, tokens, cookies or authorization values.

## 5. Remaining work, in order

| Priority | Task | Status |
|---:|---|---|
| 1 | Implement cancellable native handoff and cleanup across timeout/session/lifecycle cancellation | Not started |
| 2 | Add regression tests for cancellation, late callbacks and overlapping player prevention | Not started |
| 3 | Re-audit all eight methods and security/fallback requirements against the master plan | In progress |
| 4 | Run Android Build CI on the exact final source HEAD | Pending after source changes |
| 5 | Update the implementation PR and tracker with verified source/test/CI results | Pending |
| 6 | Execute the seven website acceptance cases in RAIN Browser and record per-site results | Pending — requires app execution |
| 7 | Perform separate physical-device acceptance after an authorized update is installed | Pending |
| 8 | Obtain/confirm the required final review and merge authorization before merging PR #93 | Pending; PR remains open |

## 6. Scope and release safeguards

This status update does not authorize or perform:
- merging PR #93;
- publishing an Official APK or creating a release;
- changing the Application ID, Android Keystore or Signing Certificate;
- changing the Release workflow or Auto Update;
- weakening URL, DNS, socket, redirect, origin, source or credential security;
- bypassing DRM, paywalls, authentication or anti-bot controls.

No physical-device or website pass is claimed in this report.

## 7. Change history

- **2026-12-03:** Created this status snapshot from the GitHub PR metadata, exact-head Actions run #1393 and source review of `VideoDetectionPipeline.kt` / `MainActivity.kt`. Recorded the native-handoff cancellation gap and the remaining verification gates. No source-code change is included in this status document.
