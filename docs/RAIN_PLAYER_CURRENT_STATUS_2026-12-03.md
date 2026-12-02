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
| Latest implementation source commit | `e31627d55a8f8b2d438947d9528be57094227bde` | Cancellable native handoff and regression tests are committed on PR #93 branch |
| PR size at latest check | 35 changed files; 6,050 additions; 376 deletions | GitHub PR metadata after handoff fix |
| Integrated CI | **Pending on latest source** | Run #1393 passed on older source head `4d89bfd`; Run #1396 was cancelled on intermediate source head `4f68f93`; final exact-head CI still required |
| Website acceptance | Not run in RAIN Browser | Seven owner-selected sites are listed in the tracker; no actual in-app playback result is claimed |
| Physical-device acceptance | Not run | Must be performed separately after an authorized update is installed |
| Official APK / release | Not performed | No APK publication or release-workflow change is part of this work |

**CI interpretation:** Run #1393 confirms only the older recorded source commit. It does not verify the handoff fix. Final exact-head CI, website acceptance and physical-device acceptance remain separate gates.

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

## 3. Native handoff cancellation — source fix implemented, verification pending

A source-level gap was confirmed at the earlier source head `4d89bfd...`: the pipeline timeout cancelled its own timer but did not cancel the asynchronous native player startup.

**Source fix implemented in PR #93:**
- `VideoDetectionPipeline.Listener.onPlayableSource` now returns a cancellation handle for the native handoff.
- Pipeline timeout and explicit session cancellation invoke that handle; timeout does not advance to the next method until the MainActivity has completed its main-thread cleanup action.
- `MainActivity` cancellation marks the handoff invalid, cancels pending startup, releases the matching `RainPlayerView` when present, restores the matching website element, and removes pending handoff bookkeeping.
- The active player is associated with its exact handoff key. Late start/error/close callbacks from an older handoff cannot close or confirm a newer player.
- Regression tests cover timeout cancellation before method 2 begins, explicit session cancellation and ignored late completion.

**Implementation source commit:** `e31627d55a8f8b2d438947d9528be57094227bde`.

**Verification status: Pending.** Run #1396 was cancelled on an intermediate commit before the latest source update. The configured Android Build workflow must pass on the final PR head before this fix can be marked verified. Website and physical-device acceptance remain separate and have not been run.

Do not solve any remaining gap by weakening source validation, origin restrictions, credential policy or the fixed method order.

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

- **2026-12-03:** Updated after implementing session-bound native handoff cancellation and regression tests in PR #93. The latest implementation source commit is `e31627d55a8f8b2d438947d9528be57094227bde`. Final exact-head CI, seven-site in-app acceptance and physical-device acceptance remain pending.
