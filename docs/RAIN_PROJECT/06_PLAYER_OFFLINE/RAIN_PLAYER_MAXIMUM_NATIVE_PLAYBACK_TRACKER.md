# RAIN Player — Maximum Native Playback Progress Tracker

- **Project status:** **IN PROGRESS**
- **Last updated:** 2026-12-04
- **Master plan:** [RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_PLAN.md](RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_PLAN.md)
- **Technical specification:** [RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md](RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md)
- **Integrated implementation:** PR #93 merged to `main` at `f9491d79df3d462db8becd4bef59e9aa2004ca57`

> Status rule: `Done` means the task is implemented and its stated verification gate has passed. Code that exists only in an open PR is `In progress (PR)`, not merged/done. A method can be `Partial` or `Unsupported by design` without being forgotten; do not repeat work unless new evidence identifies a gap.

## 1. Overall status

| Work area | Status | Evidence / note |
|---|---|---|
| Owner objective and fixed 1–8 order | Done — plan baseline | Consolidated in the master plan and technical specification |
| Master plan and progress tracker | **Done — merged to main** | PR #94 merged after exact-head Android Build CI passed; merge commit `851e97674e4bccccc3d42e260459a3a0ccd0f646` |
| Eight-method implementation | **Merged into `main`** | PR #93 merged at `f9491d79df3d462db8becd4bef59e9aa2004ca57` |
| Integrated exact-head CI | **Passed on merged main** | Android Build #1419 / run `47009008383` and Signed Release Verification #34 / run `47009008591` both passed on exact merge SHA `f9491d79df3d462db8becd4bef59e9aa2004ca57` |
| Website-specific acceptance | **Target matrix prepared — in-app execution pending** | Seven owner-selected website domains are documented below; public-page structure has been inspected where accessible, but no RAIN Android playback result is claimed |
| Physical-device acceptance | Not run | Separate gate after an authorized update is installed and build/version recorded |
| RAIN Player feature acceptance | Not complete | Requires all relevant acceptance gates and honest recording of unsupported cases |

## 2. Eight-method implementation tracker

The status below describes the implementation now integrated in `main` by PR #93. CI passed on the exact merge commit; website-specific and physical-device acceptance remain separate and pending.

| # | Method | Integrated implementation status | What is present in main | Remaining work / next action |
|---:|---|---|---|---|
| 1 | HTML5 Video Detection | **Implemented in main; acceptance pending** | Active HTML5 source detection; dynamic video insertion and source mutation; exact source routed to existing resolver | Validate real website behavior, source changes and active-video ownership; record website/device evidence |
| 2 | HLS Streaming | **Implemented in main; acceptance pending** | Exact active-video HLS candidate; existing playlist fetch/validation, secure transport and Media3 HLS path | Verify redirect/playlist edge cases and device/website playback; do not treat arbitrary observed M3U8 as playable |
| 3 | Network Video Detection | **Partial / fail-closed in main** | Bounded passive GET observation; main-frame navigations excluded; subresource candidates promoted only on exact URL equality with the current active-video source and matching element/session evidence | Validate real-site attribution against ads, preload, background audio, unrelated requests and multiple videos. WebView request callbacks do not expose reliable owning-element identity; retain fail-closed behavior where exact correlation is unavailable |
| 4 | HTTP Headers / Referer / Cookies | **Partial / fail-closed in main** | Narrow same-origin HTTPS origin-only Referer policy for eligible same-origin sources/iframe media | Verify exact scope and tests; no cookies, Authorization, bearer tokens, signed credentials or cross-origin Referer; do not broaden policy without owner approval |
| 5 | External Players | **Implemented in main; acceptance pending** | Explicit consent, chooser, cancel/no-app continuation, suspend/resume; screened direct-media URL/redirect validation; exact session ownership; response-prefix checks reject HTML/XML/JSON even when mislabeled as generic binary content | Verify VLC/MX Player/1DM+ compatibility, cancellation, return, repeated prompt prevention and website recovery; never count as RAIN Player success |
| 6 | Iframe Detection | **Partial / fail-closed in main** | Read-only same-origin iframe discovery; lookups are bound to the session element and no longer fall back to another active iframe video | Test same-origin cases and cross-origin fail-closed behavior; no broad bridge or origin-policy relaxation |
| 7 | Browser Extensions / Userscripts techniques | **Partial / fail-closed in main** | RAIN-owned adapters for Video.js, JW Player, hls.js and Shaka public APIs; adapter lookup and Kotlin handoff require exact active element ID/revision/source | Validate each adapter on real supported fixtures and ensure no arbitrary scripts, desktop-extension claims, DASH/DRM bypass or wrong-element attribution |
| 8 | Blob / MSE | **Partial / fail-closed in main** | Exact fetch/XHR Blob-to-object-URL mapping with bounded tracking and cleanup; Blob query requires exact session element ID/revision/source; only GET fetch/XHR Blob responses are mapped as replayable sources | Test exact source mapping/revocation; opaque Blob and MSE-only buffer reconstruction remain unsupported unless exact safe original source can be proven |

## 3. Coordinator, lifecycle and playback proof

| Task | Status | Evidence / remaining action |
|---|---|---|
| One sequential coordinator, exact method order 1–8 | Implemented in main; acceptance pending | Present in PR #93; verify on exact head and test early success/fallback |
| Typed strategy outcomes | Implemented in main; acceptance pending | Candidate/no-match/unsupported/retryable/user-action/security outcomes are represented; verify each branch |
| Stop only on actual RAIN Player playback | Implemented in main; acceptance pending | Video first-frame or audio-only position progression is used; verify end-to-end behavior |
| Session/generation guards and stale callback rejection | Implemented in main; acceptance pending | Session-bound cancellation now reaches pending native handoff; late callbacks are ignored and stale player callbacks are keyed to the exact handoff. Verify on final exact-head CI and lifecycle cases |
| Duplicate candidate and callback suppression | Implemented in main; acceptance pending | Source identity and safe-header fingerprint; test MIME-distinct legitimate candidate behavior |
| External-player suspend/resume | Implemented in main; acceptance pending | Present in candidate; validate user cancel, app return and stale-session behavior |
| Website playback restoration / no overlapping playback | Implemented in main; acceptance pending | Timeout/session cancellation releases the matching native player and restores the matching website element before Pipeline advances; verify CI and lifecycle behavior |
| Privacy-safe diagnostic evidence | Partial | Sanitized method/result/reason diagnostics exist; audit boundedness and ensure no signed URL/query or secret leakage |

## 4. Verification tracker

| Verification item | Status | Completion evidence required |
|---|---|---|
| Focused unit tests for coordinator and strategy contracts | Passed in merged main CI | Timeout cancellation is asserted before method 2 starts; explicit session cancellation and late completion are covered. Android Build #1419 passed on the exact merge commit. |
| HTML5 WebView instrumentation | Implemented in main; acceptance pending | Dynamic insertion, source mutation, active source and lifecycle cases pass |
| HLS website/fixture coverage | Not run / needs evidence | Realistic valid HLS and rejected/invalid playlist cases |
| Network attribution negative cases | Not run / needs evidence | Ad, preload, background audio, unrelated request and multiple-video cases |
| Request-header security tests | Implemented in main; acceptance pending | Same-origin allowed case and cross-origin/credential rejection |
| External-player tests | Implemented in main; acceptance pending | Consent, no app, cancel, launch, return, unsupported container, blocked redirect, disguised HTML/XML/JSON response-prefix rejection |
| Iframe tests | Implemented in main; acceptance pending | Same-origin supported; cross-origin blocked |
| Adapter tests | Implemented in main; acceptance pending | Video.js, JW Player, hls.js, Shaka; wrong/ambiguous element rejected |
| Blob/MSE tests | Implemented in main; acceptance pending | Exact GET fetch/XHR mapping and revoke cleanup; POST Blob responses and opaque Blob/MSE fail closed |
| Lint + Android build + unit tests | Passed on exact merge commit #1419 | Previous successful runs cover earlier source commits only; final exact-head workflow result is required |
| Android 16 instrumentation + install/launch smoke | Passed on exact merge commit #1419 | Android Build #1419 passed on exact merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57` |
| Website-specific acceptance | Not run | Record site, test case, result and limitation without storing private URLs/tokens |
| Physical-device acceptance | Not run | After authorized update installation; record device, app version/build and test results separately |

## 5. Website-specific acceptance target matrix

The owner-selected websites below are the required real-site acceptance set for this workstream. Public-page inspection is used only to identify a sensible watch-page fixture and visible player workflow; it does **not** prove that RAIN Player can play the media. Every row remains **Not run in RAIN Browser** until tested on the app and actual playback evidence is recorded.

| # | Website / target fixture | Public-page observation for test setup | RAIN acceptance focus | Status |
|---:|---|---|---|---|
| 1 | [037-hdd.com](https://www.037-hdd.com/) — [Hoppers (2026)](https://www.037-hdd.com/2026/06/07/hoppers-2026-%E0%B9%80%E0%B8%94%E0%B9%89%E0%B8%87%E0%B9%82%E0%B8%94%E0%B8%94-%E0%B9%80%E0%B8%9B%E0%B8%A5%E0%B8%B5%E0%B9%88%E0%B8%A2%E0%B8%99%E0%B9%82%E0%B8%AB%E0%B8%A1%E0%B8%94%E0%B9%80%E0%B8%9B/) | Public page describes separate Thai and soundtrack player choices; exact media implementation remains unverified | Player selection, active-source ownership, multiple player controls, ad/preload exclusion | Not run |
| 2 | [037hd4k.com](https://www.037hd4k.com/) — [Avengers Endgame Encore](https://www.037hd4k.com/avengers-endgame-encore/) | Watch page exposes a click-to-play area and a wide-screen control; underlying player/source type not established | User-initiated playback, fullscreen takeover, source detection and website recovery | Not run |
| 3 | [24hd.today](https://www.24hd.today/) — [Second Life (2024)](https://www.24hd.today/second-life) | Search-indexed watch pages label a main Movie player; another page exposes an iframe player | Main player vs iframe attribution, same-origin/cross-origin fail-closed handling, episode/source selection | Not run |
| 4 | [bokoaz.com](https://www.bokoaz.com/) — [Steve (2025)](https://www.bokoaz.com/movies/steve-2025/) | Watch page includes a receive/watch section and a timed skip control; exact primary media source remains unverified | Distinguish the actual media from timed overlays, ads and trailer embeds; no false-positive takeover | Not run |
| 5 | [nungfree4k.co](https://nungfree4k.co/) | Public page could not be retrieved by the external inspection tool; this is not evidence that the site is down | Open directly in RAIN Browser; record reachability, player workflow and any site-side access requirement before classifying | Not run — manual access required |
| 6 | [goseries4k.com](https://goseries4k.com/) — [Merry Berry Love (2026)](https://goseries4k.com/merry-berry-love/) | Series page exposes episode-oriented navigation; exact player implementation remains unverified | Episode switching, dynamic video/source replacement, stale-session cancellation and correct active episode | Not run |
| 7 | [fwip-tv.com/visionquest](https://fwip-tv.com/visionquest/) | Series page exposes an episode-selection section with eight episodes | Episode selection, iframe/player ownership, source changes and preview-vs-main-player separation | Not run |

### Required procedure for every website

1. Open the listed watch page in the RAIN Android app and record the app build/version, date and network conditions.
2. Start one user-selected title/episode using the website's normal controls. Do not use hidden endpoints, bypass access controls, or manually extract protected media URLs.
3. Confirm which visible player is active, then trigger the existing RAIN fullscreen takeover flow.
4. Record the ordered methods attempted (1–8), sanitized outcome/reason for each, and whether a candidate was tied to the exact active video/session.
5. Count success only if the shared RAIN Player actually renders a video frame (or audio-only playback position progresses), while the website player is paused and no duplicate playback remains.
6. If native playback fails, confirm that the same website player can resume. Record unsupported/blocked behavior honestly; do not weaken security rules to force a pass.
7. On series pages, change episode/source and verify stale callbacks from the previous episode cannot take over. On all sites, watch for ads, preload requests, trailers and unrelated background media being misidentified.
8. Keep website acceptance evidence separate from CI and physical-device acceptance. Do not store full signed URLs, query tokens, cookies, authorization values or personal data in the tracker.

**Evidence status:** public-page inspection has been performed for the accessible fixtures above. Actual in-app website acceptance has not yet been run; no website is marked Passed.

## 6. Work queue — do these next, in order


| Priority | Next task | Why / expected result | Status |
|---:|---|---|---|
| 1 | Merge the documentation-only plan/tracker PR | Canonical plan and tracker are on `main`; PR #94 exact-head CI passed | **Done** |
| 2 | Inspect PR #93 current head, changed files, source diff and exact-head CI | Audited 33 changed files and current source/test diff; prior exact-head run #1375 passed | **Done — baseline audit** |
| 3 | Review/fix only evidence-backed PR #93 gaps | Added ownership checks, GET-only Blob mapping, external response-prefix validation, and cancellable native handoff tied to session lifecycle; added timeout/cancel/late-callback regression tests | **Done — merged; exact-main CI passed; website/device acceptance pending** |
| 4 | Close method 3 attribution gaps where safe evidence exists | Exclude main-frame navigations and retain exact active-source matching; WebView cannot reliably identify the owning element for arbitrary requests | **Done for safe evidence; retain fail-closed limitation; website/device acceptance pending** |
| 5 | Verify methods 4–8 against the master plan and source-backed tests | Ensure security boundaries and conditional capability are real, not assumed | **Done — source/test audit and exact-main CI passed; documented limitations retained** |
| 6 | Run integrated exact-head CI after the final source change | Run the configured Android Build workflow on the latest implementation and documentation commit; the prior Run #1396 was cancelled before final source head `e31627d` | **Done — Android Build #1419 and Signed Release Verification #34 passed on exact merge SHA** |
| 7 | Run website-specific acceptance cases on the seven owner-selected sites | Execute the procedure in Section 5 and record per-site evidence; public-page inspection alone is not a pass | Pending — requires RAIN Android app execution |
| 8 | Run physical-device acceptance after an authorized update is installed | Confirm actual device behavior; do not mix this status with GitHub progress | Pending |

## 7. Regression cases that must not be forgotten

- A page contains two videos; the second video must not be selected while the first active video owns the session.
- An advertisement, preload or background audio request must not be promoted as the active video.
- The active source changes while a strategy is pending; old callbacks must be ignored.
- The user exits fullscreen, changes tab, navigates or closes the tab; the pipeline must cancel and clean up.
- Network disconnect or invalid HLS playlist must advance safely and restore the website player.
- A cross-origin iframe must remain inaccessible under the current origin policy.
- External-player cancel/no-app must continue at method 6; external launch must suspend and return safely.
- A credential-bearing URL, private/reserved destination or blocked redirect must not be offered to an external app or retried through another strategy.
- Blob URL revocation and opaque MSE must not cause stale mapping or guessed source playback.
- A successful RAIN Player playback must stop the pipeline and must not leave website audio/video playing.

## 8. Definition of done

The workstream can be marked **Done** only when:
1. the implementation PR is merged after the required review/approval and exact-head CI;
2. all eight methods have an honest, evidence-backed disposition (supported, partial or unsupported by design);
3. coordinator, lifecycle, ownership, security and website recovery acceptance criteria pass;
4. integrated CI passes on the final source head;
5. website-specific acceptance evidence is recorded; and
6. physical-device acceptance is recorded separately after the authorized update installation.

A method being unsupported by design does not automatically block completion if the limitation is inherent to the platform/security model, has negative tests, and the website fallback works. It must never be falsely marked as implemented or successful.

## 9. Change log

- **2026-12-03:** Added the seven-site owner-selected website acceptance matrix and a repeatable per-site test procedure. Public-page inspection identified watch-page fixtures and visible player workflows where accessible; all actual RAIN Browser website tests remain not run. Created the canonical maximum-native-playback master plan and tracker; PR #94 was merged to `main` after exact-head CI passed. Audited PR #93 and hardened active-video ownership across HTML5, iframe, adapters, Blob and external-player query paths; restricted Blob replay mapping to GET-only responses. Added unit and Android WebView instrumentation regression coverage. External-player preflight now also rejects HTML/XML/JSON payload prefixes even when mislabeled as generic binary content. PR #93 remains open. Exact-head CI Run #1386 passed on `35f24bd`; Method 3 now excludes main-frame navigations while retaining exact URL matching. Exact-head Android Build Run #1388 passed on `3da8318`; the subsequent external-response validation and regression-fixture corrections were verified by Run #1391 on `0772dd7`. Website acceptance and physical-device acceptance remain separate gates.
- **2026-12-03:** Implemented a session-bound native handoff cancellation handle across `VideoDetectionPipeline.kt` and `MainActivity.kt`. Pipeline timeout and explicit session cancellation now invoke native startup cleanup; the MainActivity waits for main-thread cleanup before advancing, restores the matching website element, and rejects stale player callbacks using the handoff key. Added unit regressions for timeout cancellation before the next strategy, explicit session cancellation and ignored late completion. Source commit: `e31627d55a8f8b2d438947d9528be57094227bde`. Final exact-head CI remains pending; no website/device acceptance is claimed.


## 10. Current integrated status — 2026-12-04 (supersedes earlier PR-open snapshots)

- PR #93 is merged to `main` at `f9491d79df3d462db8becd4bef59e9aa2004ca57`; there are no open implementation PRs; PR #95 is the documentation-only readiness synchronization.
- Android Build #1419 / run `47009008383` and Signed Release Verification #34 / run `47009008591` both passed on that exact merge commit.
- The signed Actions artifact is versionName `0.1.8` / versionCode `9`, applicationId `com.rain.browser`. The owner confirmed 0.1.8 is already installed, so this artifact is not the next upgrade.
- All seven website-specific acceptance cases remain Not run in RAIN Browser. Physical-device Phase 6 remains Not run until one authorized higher-version update is installed and its build is recorded.
- The eight methods retain their documented conditional/fail-closed limitations. Network attribution does not prove owning-element identity; cross-origin iframe access and opaque Blob/MSE reconstruction remain unsupported, and external-player playback is not RAIN Player success.
- Next update target is planned as 0.1.9 / versionCode 10 but has not been applied to source or built. Complete the pre-update audit first.
- See [RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md](RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md) for the authoritative pre-update work queue and evidence.
