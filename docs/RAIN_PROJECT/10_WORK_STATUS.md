# RAIN Work Status

**Last verified:** 2026-12-12 (GitHub branch, pull request and Actions API audit)  
**Status type:** Repository/CI facts are verified below for the exact refs and commits shown. Product acceptance and owner gates remain separate from CI success.

## Current overall position

**RAIN is in Browser Engine research and native feasibility validation. It is not yet at a production-ready browser stage.** B3–B5 are retained as bounded prototypes. B1/B2 are still open, B6 is blocked, and Downloader/Player/Offline production implementation has not started.

## Repository snapshot

| Item | Verified state |
|---|---|
| Default branch | `main` |
| `main` HEAD | `9acdc8dbaf63acb636a7495635e3da1fa780e361` |
| Browser prototype branch | `feature/browser-layout-renderer` |
| Browser branch HEAD | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| Native feasibility branch | `feature/browser-native-feasibility` |
| Native branch HEAD | `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65` |
| Documentation hub branch | `docs/rain-project-hub-20261212` |
| Documentation PR | [#109](https://github.com/phukthaisongp1-collab/Rain/pull/109) — open, Draft, unmerged |
| Latest documentation Android Build | [Run 48884581278](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48884581278) — queued on current documentation branch HEAD `0bb191f0df7137d4af12b5247b079c167d21ba9e`. Prior run [48884484565](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48884484565) is in progress on the preceding commit `d8db23c7c2e6ce35db695eee509a8ef4e31d7c3d`; neither is a final result yet. |

The documentation branch is separate from `main`. This status refresh changes only this documentation branch; it does not merge or update `main`.

## Core

- Core S1–S9 are recorded as implemented/completed in the Core work documents.
- PR [#105](https://github.com/phukthaisongp1-collab/Rain/pull/105) and PR [#106](https://github.com/phukthaisongp1-collab/Rain/pull/106) remain open Draft PRs; neither is merged.
- Therefore, do not describe Core S1–S9 as integrated into `main`.
- Debug modules A–D remain test scaffolding, not production feature modules.

## Browser work tracker

| Work | Current status | Verified scope / blocker |
|---|---|---|
| B0 | DONE | Direction, constraints and working branch recorded. |
| B1 | DOING — gate open | Firefox archive/container audit is recorded, but semantic subsystem research and complete candidate source, generator, notice, dependency and target-build closure are not complete. |
| B2 | DOING — gate open | Architecture proposal exists; native feasibility and integration/runtime details are not fully proven or owner-accepted. |
| B3 | DONE — prototype only | Isolated service/IPC bootstrap and parser proof of concept. Not a production web engine. |
| B4 | DONE — prototype only | Initial scoped RAIN CSS implementation and test baseline. Not Stylo or full CSS conformance. |
| B5 | DONE — prototype only | First static HTML/CSS renderer and PFD frame transport. Not arbitrary-web rendering, WebRender integration or Firefox parity. |
| B6 | BLOCKED | Do not start production JavaScript/DOM/event-loop integration until B1 and B2 gates are complete and explicitly accepted. |
| B7–B10 | TODO | Networking/resources; storage/security; process/media/accessibility; standards/security/performance/product acceptance. |

### Native feasibility gates

| Gate | Current status | Evidence and qualification |
|---|---|---|
| N1 — Architecture | OWNER-REPORTED PASS | Recorded in the active planning context; no independent acceptance artifact was established in this audit. |
| N2 — Toolchain preparation | OWNER-REPORTED PASS | Preparation is recorded, but this alone does not prove the full native runtime. |
| N3 — INSEE / SpiderMonkey ARM64 build + JSAPI embedder | BUILD PASS on tested commit | [Run 48873988533](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48873988533), commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`. The SpiderMonkey Android ARM64 build and RAIN JSAPI embedder compile passed. This is not Android app runtime/GC/thread-lifecycle acceptance, and the tested commit is behind the current native branch HEAD. |
| N4 — INSEE Android runtime | NOT VERIFIED | No successful Android runtime/GC/thread lifecycle evidence was established in this audit. |
| N5 — SINGTO WebRender/SWGL ARM64 + smoke executable | PARTIAL; overall run FAILED | [Run 48877274815](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48877274815), current native branch HEAD `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65`. WebRender/SWGL Android ARM64 build and feature-graph audit passed, but the RAIN-owned render/readback smoke executable step failed. Do not mark N5 complete. |
| N6 — Render/readback/PFD round trip | BLOCKED / NOT PASSED | The SINGTO smoke executable did not pass; no successful end-to-end render/readback/PFD evidence was established. |
| N7 — HTML parser / DOM validation | CI PASS on tested commit; count details require artifact/log confirmation | Latest inspected pass: [Run 48877253909](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48877253909), commit `605b310e16677219dd17cfa2862df4fbbb3cc959`. DOM/parser unit-test, Android test-source compilation and html5lib differential-counter summary steps all succeeded. The tested commit is behind the current native branch HEAD; exact per-suite numeric counts are not independently confirmed from the API metadata inspected here. |
| N8 — B3–B5 disposition | DONE at documentation/planning level | Prototype disposition is recorded; it does not approve replacing prototypes with Mozilla source. |
| N9 — B1/B2 Final Gate | NOT PASSED | B1 and B2 remain DOING; B6 remains blocked. |

**Important:** Build success is not runtime success. A successful workflow on an older commit does not certify the current branch HEAD. CI evidence does not replace explicit owner acceptance.

## Downloader

- Downloader remains the next major feature area after Browser in the project sequence.
- PR [#99](https://github.com/phukthaisongp1-collab/Rain/pull/99) is a roadmap/spec reference; PR [#96](https://github.com/phukthaisongp1-collab/Rain/pull/96) is research/reference material.
- Both remain open and unmerged. Neither proves a production Downloader implementation.
- Production Downloader work has not started. Reconcile its plans with current Greenfield Core/module boundaries before implementation.

## Player / Offline / UI

- Existing Player, Offline, homepage and neon UI documents are retained as planning/reference material.
- No production completion is established for these feature modules in this audit.
- Do not treat historical feature branches as merged, current or approved implementation.

## Open pull requests observed

| PR | Subject | State at audit |
|---|---|---|
| #109 | Documentation hub | Open, Draft, unmerged |
| #106 | Core integration S1–S9 | Open, Draft, unmerged |
| #105 | Core build S1–S9 | Open, Draft, unmerged |
| #104 | Legacy teardown | Open, Draft, unmerged |
| #103 | Hub/module contracts | Open, Draft, unmerged |
| #102 | Phase 0 initialization/audit | Open, not Draft, unmerged |
| #99 | Downloader roadmap | Open, unmerged |
| #96 | Downloader research | Open, unmerged |

Do not merge, close, rewrite or otherwise change these PRs as part of a status update.

## Immediate next work

1. Diagnose the failed RAIN-owned SINGTO smoke-executable step in run 48877274815; preserve the passing WebRender/SWGL build evidence and do not weaken its acceptance criteria.
2. Complete and attach reproducible INSEE Android runtime evidence for N4.
3. Complete SINGTO render/readback/PFD proof for N6.
4. Confirm N7 test counts and artifacts against run 48877253909; keep the result tied to its exact commit.
5. Finish B1 source/license/dependency closure and B2 architecture/native integration evidence; obtain explicit owner acceptance for N9.
6. Keep B6 blocked until N9 passes.
7. Continue B7–B10 in the approved Browser sequence; Downloader follows Browser.
8. Review PR #109 and its Android Build CI result. Do not merge it without explicit owner approval.

## Scope and safety

This update is documentation-only. It does not change application source, Core contracts, build configuration, dependencies, CI workflows, scripts, updater, signing, keystore, release configuration or any existing PR state. No merge, tag, release or APK publication was performed.
