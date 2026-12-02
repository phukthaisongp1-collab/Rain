# RAIN Player — Maximum Native Playback Progress Tracker

- **Project status:** **IN PROGRESS**
- **Last updated:** 2026-12-03
- **Master plan:** [RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_PLAN.md](RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_PLAN.md)
- **Technical specification:** [RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md](RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md)
- **Current implementation PR:** [#93 — RAIN Player eight-method detection pipeline](https://github.com/phukthaisongp1-collab/Rain/pull/93)

> Status rule: `Done` means the task is implemented and its stated verification gate has passed. Code that exists only in an open PR is `In progress (PR)`, not merged/done. A method can be `Partial` or `Unsupported by design` without being forgotten; do not repeat work unless new evidence identifies a gap.

## 1. Overall status

| Work area | Status | Evidence / note |
|---|---|---|
| Owner objective and fixed 1–8 order | Done — plan baseline | Consolidated in the master plan and technical specification |
| Master plan and progress tracker | **Done — merged to main** | PR #94 merged after exact-head Android Build CI passed; merge commit `851e97674e4bccccc3d42e260459a3a0ccd0f646` |
| Eight-method implementation candidate | In progress — PR #93 | Source and tests are in the open PR; not counted as merged into `main` |
| Integrated exact-head CI for PR #93 | **Passed — source head `0772dd7`** | Android Build Run #1391 passed on exact head `0772dd79e708c11e5efb840e22b2544eec17cbad`; lint, debug build, unit tests, Android 16 instrumentation and install/launch smoke completed successfully |
| Website-specific acceptance | Not run | Requires supported real website fixtures |
| Physical-device acceptance | Not run | Separate gate after an authorized update is installed and build/version recorded |
| RAIN Player feature acceptance | Not complete | Requires all relevant acceptance gates and honest recording of unsupported cases |

## 2. Eight-method implementation tracker

The status below is based on the source-level audit recorded in PR #93's technical-specification history. It describes the candidate branch, not the merged `main` application.

| # | Method | Candidate implementation status | What is already present in PR #93 | Remaining work / next action |
|---:|---|---|---|---|
| 1 | HTML5 Video Detection | **In progress (PR)** | Active HTML5 source detection; dynamic video insertion and source mutation; exact source routed to existing resolver | Validate real website behavior, source changes and active-video ownership; record website/device evidence |
| 2 | HLS Streaming | **In progress (PR)** | Exact active-video HLS candidate; existing playlist fetch/validation, secure transport and Media3 HLS path | Verify redirect/playlist edge cases and device/website playback; do not treat arbitrary observed M3U8 as playable |
| 3 | Network Video Detection | **Partial (PR)** | Bounded passive GET observation; main-frame navigations excluded; subresource candidates promoted only on exact URL equality with the current active-video source and matching element/session evidence | Validate real-site attribution against ads, preload, background audio, unrelated requests and multiple videos. WebView request callbacks do not expose reliable owning-element identity; retain fail-closed behavior where exact correlation is unavailable |
| 4 | HTTP Headers / Referer / Cookies | **Partial (PR)** | Narrow same-origin HTTPS origin-only Referer policy for eligible same-origin sources/iframe media | Verify exact scope and tests; no cookies, Authorization, bearer tokens, signed credentials or cross-origin Referer; do not broaden policy without owner approval |
| 5 | External Players | **In progress (PR)** | Explicit consent, chooser, cancel/no-app continuation, suspend/resume; screened direct-media URL/redirect validation; exact session ownership; response-prefix checks reject HTML/XML/JSON even when mislabeled as generic binary content | Verify VLC/MX Player/1DM+ compatibility, cancellation, return, repeated prompt prevention and website recovery; never count as RAIN Player success |
| 6 | Iframe Detection | **Partial (PR)** | Read-only same-origin iframe discovery; lookups are bound to the session element and no longer fall back to another active iframe video | Test same-origin cases and cross-origin fail-closed behavior; no broad bridge or origin-policy relaxation |
| 7 | Browser Extensions / Userscripts techniques | **Partial (PR)** | RAIN-owned adapters for Video.js, JW Player, hls.js and Shaka public APIs; adapter lookup and Kotlin handoff require exact active element ID/revision/source | Validate each adapter on real supported fixtures and ensure no arbitrary scripts, desktop-extension claims, DASH/DRM bypass or wrong-element attribution |
| 8 | Blob / MSE | **Partial (PR)** | Exact fetch/XHR Blob-to-object-URL mapping with bounded tracking and cleanup; Blob query requires exact session element ID/revision/source; only GET fetch/XHR Blob responses are mapped as replayable sources | Test exact source mapping/revocation; opaque Blob and MSE-only buffer reconstruction remain unsupported unless exact safe original source can be proven |

## 3. Coordinator, lifecycle and playback proof

| Task | Status | Evidence / remaining action |
|---|---|---|
| One sequential coordinator, exact method order 1–8 | In progress (PR) | Present in PR #93; verify on exact head and test early success/fallback |
| Typed strategy outcomes | In progress (PR) | Candidate/no-match/unsupported/retryable/user-action/security outcomes are represented; verify each branch |
| Stop only on actual RAIN Player playback | In progress (PR) | Video first-frame or audio-only position progression is used; verify end-to-end behavior |
| Session/generation guards and stale callback rejection | In progress (PR) | Present in candidate; verify source/tab/navigation/fullscreen/Activity lifecycle transitions |
| Duplicate candidate and callback suppression | In progress (PR) | Source identity and safe-header fingerprint; test MIME-distinct legitimate candidate behavior |
| External-player suspend/resume | In progress (PR) | Present in candidate; validate user cancel, app return and stale-session behavior |
| Website playback restoration / no overlapping playback | In progress (PR) | Candidate restores on failed native handoff; verify failure paths and same-source checks |
| Privacy-safe diagnostic evidence | Partial | Sanitized method/result/reason diagnostics exist; audit boundedness and ensure no signed URL/query or secret leakage |

## 4. Verification tracker

| Verification item | Status | Completion evidence required |
|---|---|---|
| Focused unit tests for coordinator and strategy contracts | In progress (PR) | Pass on exact final PR #93 head |
| HTML5 WebView instrumentation | In progress (PR) | Dynamic insertion, source mutation, active source and lifecycle cases pass |
| HLS website/fixture coverage | Not run / needs evidence | Realistic valid HLS and rejected/invalid playlist cases |
| Network attribution negative cases | Not run / needs evidence | Ad, preload, background audio, unrelated request and multiple-video cases |
| Request-header security tests | In progress (PR) | Same-origin allowed case and cross-origin/credential rejection |
| External-player tests | In progress (PR) | Consent, no app, cancel, launch, return, unsupported container, blocked redirect, disguised HTML/XML/JSON response-prefix rejection |
| Iframe tests | In progress (PR) | Same-origin supported; cross-origin blocked |
| Adapter tests | In progress (PR) | Video.js, JW Player, hls.js, Shaka; wrong/ambiguous element rejected |
| Blob/MSE tests | In progress (PR) | Exact GET fetch/XHR mapping and revoke cleanup; POST Blob responses and opaque Blob/MSE fail closed |
| Lint + Android build + unit tests | **Passed — `0772dd7`** | Android Build Run #1391 completed successfully on exact PR head |
| Android 16 instrumentation + install/launch smoke | **Passed — `0772dd7`** | Android Build Run #1391 completed successfully on exact PR head |
| Website-specific acceptance | Not run | Record site, test case, result and limitation without storing private URLs/tokens |
| Physical-device acceptance | Not run | After authorized update installation; record device, app version/build and test results separately |

## 5. Work queue — do these next, in order

| Priority | Next task | Why / expected result | Status |
|---:|---|---|---|
| 1 | Merge the documentation-only plan/tracker PR | Canonical plan and tracker are on `main`; PR #94 exact-head CI passed | **Done** |
| 2 | Inspect PR #93 current head, changed files, source diff and exact-head CI | Audited 33 changed files and current source/test diff; prior exact-head run #1375 passed | **Done — baseline audit** |
| 3 | Review/fix only evidence-backed PR #93 gaps | Added exact active-element ID, source-revision and element-source ownership checks to native and external query paths; removed unrelated active-video fallback from bridge lookups; restricted Blob source mapping to GET responses; added POST regression fixtures and external response-prefix rejection for mislabeled web documents | **In progress (PR)** |
| 4 | Close method 3 attribution gaps where safe evidence exists | Exclude main-frame navigations and retain exact active-source matching; WebView cannot reliably identify the owning element for arbitrary requests | In progress (PR) |
| 5 | Verify methods 4–8 against the master plan and source-backed tests | Ensure security boundaries and conditional capability are real, not assumed | Pending |
| 6 | Run integrated exact-head CI after the final source change | Android Build Run #1391 passed on source head `0772dd7`; lint, debug build, unit tests, Android 16 instrumentation and install/launch smoke succeeded | **Done for current source head** |
| 7 | Run website-specific acceptance cases | Confirm practical playback coverage and website fallbacks | Pending |
| 8 | Run physical-device acceptance after an authorized update is installed | Confirm actual device behavior; do not mix this status with GitHub progress | Pending |

## 6. Regression cases that must not be forgotten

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

## 7. Definition of done

The workstream can be marked **Done** only when:
1. the implementation PR is merged after the required review/approval and exact-head CI;
2. all eight methods have an honest, evidence-backed disposition (supported, partial or unsupported by design);
3. coordinator, lifecycle, ownership, security and website recovery acceptance criteria pass;
4. integrated CI passes on the final source head;
5. website-specific acceptance evidence is recorded; and
6. physical-device acceptance is recorded separately after the authorized update installation.

A method being unsupported by design does not automatically block completion if the limitation is inherent to the platform/security model, has negative tests, and the website fallback works. It must never be falsely marked as implemented or successful.

## 8. Change log

- **2026-12-03:** Created the canonical maximum-native-playback master plan and tracker; PR #94 was merged to `main` after exact-head CI passed. Audited PR #93 and hardened active-video ownership across HTML5, iframe, adapters, Blob and external-player query paths; restricted Blob replay mapping to GET-only responses. Added unit and Android WebView instrumentation regression coverage. External-player preflight now also rejects HTML/XML/JSON payload prefixes even when mislabeled as generic binary content. PR #93 remains open. Exact-head CI Run #1386 passed on `35f24bd`; Method 3 now excludes main-frame navigations while retaining exact URL matching. Exact-head Android Build Run #1388 passed on `3da8318`; the subsequent external-response validation and regression-fixture corrections were verified by Run #1391 on `0772dd7`. Website acceptance and physical-device acceptance remain separate gates.
