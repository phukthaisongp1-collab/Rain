# RAIN Work Status

**Last verified:** 2026-12-12 (B1 candidate evidence and N3 artifact audit)  
**Status type:** Repository/CI facts are verified below for the exact refs and commits shown. Product acceptance and owner gates remain separate from CI success.

## Current overall position

**RAIN is in Browser Engine research and native feasibility validation. It is not yet at a production-ready browser stage.** B3–B5 are retained as bounded prototypes. B1 is DOING pending final INSEE generated-source/license provenance audit; B2 is still open, B6 is blocked, and Downloader/Player/Offline production implementation has not started.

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
| Latest observed documentation Android Build | [Run 48884581278](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48884581278) — was in progress on commit `0bb191f0df7137d4af12b5247b079c167d21ba9e` when last inspected. This is not the final documentation PR head after subsequent status-file commits; no successful result for the final PR head is established. |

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
| B1 | DOING — final INSEE source-license provenance audit open | Research and representative subsystem/source-family study are complete. N3 SpiderMonkey Android ARM64 build + JSAPI compile/link passed (Run 48873988533); N5 WebRender/SWGL Android ARM64 build + active dependency/license graph passed (Run 48867354212); N7 parser source/import/license audit and 8,896/8,896 html5lib cases passed (Run 48874151382). N3 artifact still has 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries; 131 are generated unity translation units and five are generated Intl inputs. See Browser plan §101. B1 cannot be marked DONE until underlying-source and generator/input provenance is closed. |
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
| N3 — INSEE / SpiderMonkey ARM64 build + JSAPI embedder | BUILD + JSAPI COMPILE/LINK PASS on tested commit | [Run 48873988533](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48873988533), commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`, artifact `16569532821`. The Android ARM64 build and RAIN JSAPI embedder compile/link passed; AArch64 ELF and runtime libraries are recorded. The source audit still reports 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries, so B1 license/source closure remains open. This is not Android app runtime/GC/thread-lifecycle acceptance. |
| N4 — INSEE Android runtime | NOT VERIFIED | No successful Android runtime/GC/thread lifecycle evidence was established in this audit. |
| N5 — SINGTO WebRender/SWGL ARM64 + smoke executable | PARTIAL; overall run FAILED | [Run 48877274815](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48877274815), current native branch HEAD `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65`. WebRender/SWGL Android ARM64 build and feature-graph audit passed, but the RAIN-owned render/readback smoke executable step failed. Do not mark N5 complete. |
| N6 — Render/readback/PFD round trip | BLOCKED / NOT PASSED | The SINGTO smoke executable did not pass; no successful end-to-end render/readback/PFD evidence was established. |
| N7 — HTML parser / DOM validation | CI PASS on tested commit; count details require artifact/log confirmation | Latest inspected pass: [Run 48877253909](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48877253909), commit `605b310e16677219dd17cfa2862df4fbbb3cc959`. DOM/parser unit-test, Android test-source compilation and html5lib differential-counter summary steps all succeeded. The tested commit is behind the current native branch HEAD; exact per-suite numeric counts are not independently confirmed from the API metadata inspected here. |
| N8 — B3–B5 disposition | DONE at documentation/planning level | Prototype disposition is recorded; it does not approve replacing prototypes with Mozilla source. |
| N9 — B1/B2 Final Gate | NOT PASSED | B1 remains DOING pending INSEE source/license provenance closure; B2 remains DOING; B6 remains blocked. |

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


## B1 evidence reconciliation — 2026-12-12

- INSEE Run 48873988533 passed SpiderMonkey Android ARM64 build and RAIN JSAPI compile/link. Artifact 16569532821 still reports 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries; the latter include 131 unity amalgamation units whose underlying source licenses must be mapped. Five generated Intl files still need input/generator provenance.
- SINGTO Run 48867354212 passed WebRender/SWGL Android ARM64 build and active 96-package dependency/license audit. This is N5 build evidence only; N6 render/readback/PFD remains open.
- HTML parser Run 48874151382 passed its 52-file source/import/license audit and all 8,896 html5lib cases with zero failures/skips. This is N7 test-only parser evidence.
- Therefore B1 is not yet DONE. N4/N6 are separate runtime gates; N9 remains not passed and B6 remains blocked.

## B1 provenance audit execution — 2026-12-12

- Native feasibility branch: `feature/browser-native-feasibility`, audit tooling commit `cdb85bda96ee11dfb48f3bad3992939d41e86020`.
- The INSEE manifest generator now expands generated Unity translation units by parsing their exact source include paths, hashes each resolved source, and leaves unresolved paths explicit rather than guessing by basename. It also records per-source license evidence for the expanded unity closure.
- Preliminary source review: zlib v1.4 carries its Zlib license; imported V8 irregexp is pinned by `js/src/irregexp/moz.yaml` to `f8e74b163471aba777cfe6b5e570465c8f8c238f` and carries BSD-3-Clause; GDB/JSAPI test code without demonstrated public-domain provenance is MPL-2.0 under Mozilla policy; the Unicode.cpp output has an explicit public-domain dedication; WebRTC ThreadSafety.h requires both the upstream BSD-style LICENSE and PATENTS notice.
- Generated Intl provenance is now individually traced: CLDR 48.2 / Unicode License V3 for LocaleGenerated.cpp; MPL source YAML for MeasureUnitGenerated.h and NumberingSystemsGenerated.h; tzdata 2026f / Unicode License V3 package notice (with TZDB public-domain statement) for TimeZoneDataGenerated.h. CurrencyDataGenerated.h derives from SIX's external ISO 4217 List One XML; its redistribution license is not established, so it is excluded from any RAIN source reuse unless rights are confirmed.
- Native Engine Feasibility Run [48890000698](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48890000698) is running against the audit-tooling commit. B1 remains DOING until its artifact proves every unity include is mapped and no unexplained source remains. No production source import is approved.
- Official references: [Mozilla source license policy](https://www.mozilla.org/en-US/MPL/license-policy/), [SIX terms of use](https://developer.six-group.com/en/services/legal/terms-of-use.html), [SIX ISO 4217 data standards](https://www.six-group.com/en/products-services/financial-information/market-reference-data/data-standards.html), and [ISO 4217 data license review](https://datahub.io/core/currency-codes).

### Generated source and build-time generator provenance

The pinned Firefox source metadata establishes these exact origins:

| Output / source family | Generator or upstream pin | License / disposition |
|---|---|---|
| V8 irregexp | `js/src/irregexp/moz.yaml`, V8 revision `f8e74b163471aba777cfe6b5e570465c8f8c238f` | BSD-3-Clause; retain `LICENSE.v8`. |
| zlib | `modules/zlib/moz.yaml`, release `v1.4` | Zlib license; retain `modules/zlib/LICENSE`. |
| ICU | `intl/icu/moz.yaml`, release `78.3`, revision `21d1eb0f306e1141c10931e914dfc038c06121da` | Unicode License V3. |
| timezone data | `intl/tzdata/moz.yaml`, release `2026f`, revision `6eac2f4d349d9f4a0825103bb41845d8e5ab7add` | Unicode License V3 package notice; the bundled TZ Database itself is identified in that notice as public-domain data. |
| `LocaleGenerated.cpp` | `make_intl_data.py langtags`, CLDR 48.2 archive URL embedded in output | Unicode License V3 data provenance; generator is MPL-2.0. |
| `MeasureUnitGenerated.h` | `make_intl_data.py units` from `SanctionedSimpleUnitIdentifiers.yaml` | MPL-2.0 source YAML and generator. |
| `NumberingSystemsGenerated.h` | `make_intl_data.py numbering` from `NumberingSystems.yaml` | MPL-2.0 source YAML and generator. |
| `TimeZoneDataGenerated.h` | `make_intl_data.py tzdata`, tzdata 2026f / ICU data | Unicode License V3 package notice; TZ Database data is public domain. |
| `CurrencyDataGenerated.h` | `make_intl_data.py currency`, default input is SIX ISO 4217 List One XML (output says 2026-01-01) | Source redistribution license not established; explicitly excluded from RAIN source reuse pending permission. |
| `js/src/util/Unicode.cpp` | `make_unicode.py`, Unicode version 17.0.0 | Generated output explicitly dedicates copyright to the Public Domain. The generator itself is GPL-3.0-or-later and is build-time-only; do not copy it into RAIN. |

The N3 build's `mozinfo.json` also records `appname=js`, `buildapp=js`, `telemetry=false`, `datareporting=false`, `healthreport=false`, `crashreporter=false` and `updater=false`. This supports the telemetry-free SpiderMonkey-only configuration claim for that exact build, not a claim about a future integrated RAIN application.



## Documentation consolidation refresh — 2026-12-12 (latest audit branch)

This section supersedes earlier Browser/native status snapshots in this file wherever they conflict. It is tied to the exact audit branch snapshot and is not a claim that all project code or all historical branches have been exhaustively reviewed.

- Browser documentation audit branch: `audit/browser-b0-b5-20261212`, HEAD `07587b8a8586b7a6c7723d2358debeb2748cbd4c`.
- B0–B5 remain DONE only within their recorded bounded scopes: B0 direction/boundaries; B1 research disposition only; B2 architecture specification; B3 isolated bootstrap/IPC prototype; B4 CSS prototype; B5 first static renderer/PFD prototype. These are not a production-ready Browser Engine.
- The audit branch corrected Browser plan/architecture/README/handoff cross-references, headings, phase boundaries, and the distinction between accepted historical snapshots and current native-feasibility work. The exact updated documents are copied into this hub under `04_BROWSER/*AUDIT_20261212.md` and `13_HANDOFF_BROWSER_AUDIT_20261212.md`.
- The audit branch also narrows a malformed-CSS test to catch only `CssParseException`; this test-only correction has NOT been CI-validated as of this snapshot.
- B6 remains BLOCKED. Native feasibility is not closed: N4 INSEE Android runtime still fails with a Termux SIGSEGV and root cause is not yet proven; N6 has no successful SINGTO Android render/readback/PFD round-trip evidence; N9 remains blocked. Do not infer completion from build/link-only evidence.
- The Browser audit was a targeted static review of the named Browser documents and selected B3–B5 source/test paths. It was NOT a full character-by-character audit of every repository file, every branch, or every project workflow.
- No PR was merged, no main branch was changed, and no application/release/signing/keystore/workflow configuration was changed by this documentation refresh.


## Repository-wide documentation consolidation — 2026-12-12

- Enumerated 131 repository branches and recursively inspected their Git trees for documentation paths.
- Latest verified central hub tree contains 105 Markdown-family files under `docs/RAIN_PROJECT/`.
- Unique Downloader Phase 3–6 research/spec records, Player/Offline Phase 2 branch records, and Homepage research/technical spec have been copied into their subject folders and indexed.
- Five legacy file paths outside the hub are now pointer-only stubs; full documents are stored centrally. Root `README.md` directs readers to `00_MASTER_INDEX.md`.
- All branch refs and HEAD SHAs are listed in `14_SOURCE_DOCUMENT_REGISTER.md`.
- Remaining closeout limitation: same-path document versions have not all been semantically compared across all 131 branches. Keep the migration open until that version-level conflict audit is complete. Source branches/PRs remain unchanged.
