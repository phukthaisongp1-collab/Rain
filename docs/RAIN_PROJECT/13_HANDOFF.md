# RAIN Project Handoff

**Last verified:** 2026-12-12 (B1 candidate evidence reconciliation)  
**Purpose:** Provide the next developer/PM/agent with a safe continuation point.

## Read first

1. `00_MASTER_INDEX.md`
2. `02_OWNER_DECISIONS.md`
3. `10_WORK_STATUS.md`
4. The active module plan and architecture documents linked from the area README.
5. `11_TEST_CI_EVIDENCE.md`
6. `14_SOURCE_DOCUMENT_REGISTER.md` before treating any copied plan as current or approved.

## Repository state

- Default branch: `main`, HEAD `9acdc8dbaf63acb636a7495635e3da1fa780e361`.
- Browser prototype branch: `feature/browser-layout-renderer`, HEAD `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc`.
- Native feasibility branch: `feature/browser-native-feasibility`, HEAD `da812991938e6e1073607571ae4a8a4affab971a` (documentation-only B1 evidence reconciliation).
- Documentation branch: `docs/rain-project-hub-20261212`, HEAD before this refresh `055d448fc4d6b92140d9b1397ce6738cbe5326ba`.
- Draft PR #109: https://github.com/phukthaisongp1-collab/Rain/pull/109
- PR #109 is open and unmerged; `main` has not been updated by the documentation work.
- Core PRs #105 and #106 remain open Draft and unmerged.
- Other observed open PRs: #104, #103, #102, #99 and #96. Existing PR states have not been changed.

## Current Browser gate

- B3, B4 and B5 remain accepted only as prototypes within their recorded scope.
- B1 is DOING: candidate build evidence is now available for INSEE (N3), SINGTO build/feature closure (N5) and HTML parser source/differential validation (N7), but the INSEE artifact still has 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries requiring source/generator provenance closure. B2 remains DOING; neither final gate has been accepted.
- N3 INSEE Android ARM64 build + JSAPI embedder compile/link passed on commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`, Run 48873988533, artifact 16569532821; source/license audit remains incomplete (76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW entries). Android runtime remains unverified.
- N5 WebRender/SWGL ARM64 build + active 96-package dependency/license audit passed on commit `e450b6364db9d2a316c6681d6acb110aec941331`, Run 48867354212, artifact 16567210247. This is build evidence only; N6 render/readback/PFD remains unpassed.
- N6 render/readback/PFD acceptance is not passed.
- N7 HTML parser source/import/license audit and html5lib differential suite passed on commit `4789023268d0f9ad891d6afdf8957772df745341`, Run 48874151382, artifact 16569467984: 8,896 passed, 0 failed, 0 skipped. This remains test-only parser evidence.
- N9 B1/B2 Final Gate is not passed.
- B6 remains BLOCKED until B1/B2 evidence is complete and the owner accepts the gate.

## Next safe actions

1. Finish B1 by mapping the 131 INSEE unity compilation units to their underlying source files, resolving generated NSPR/Intl provenance and closing the remaining source/license manifest. Current audit is recorded in `docs/modules/BROWSER_PLAN.md` §101, `docs/modules/browser/ENGINE_RESEARCH.md` §48 and `docs/modules/browser/SOURCE_REUSE_MANIFEST.md` §15 on the native feasibility branch.
2. Complete B2 architecture/native integration evidence and obtain explicit N9 owner acceptance.
3. Produce and verify INSEE Android runtime evidence (N4).
4. Complete SINGTO render/readback/PFD evidence (N6).
5. Only after N9 passes, proceed to B6 and subsequent Browser phases.
6. Downloader follows Browser in the approved project sequence.

## Change transaction requirements

For every future repository change, record:
- Date/time and task/work ID.
- Owner-approved specification.
- Branch and parent HEAD.
- Changed paths and summary.
- Commit SHA.
- Workflow/run ID and exact tested commit.
- Passed / failed / skipped counts and artifacts.
- Status before and after.
- Blockers, risks and next authorized action.

Do not claim the handoff is current after later code/plan/CI changes until this file and the affected module tracker are refreshed.

## B1 provenance audit execution handoff — 2026-12-12

- Native feasibility branch head under audit: `cdb85bda96ee11dfb48f3bad3992939d41e86020`.
- N3 audit rerun: [Run 48890000698](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48890000698), currently IN PROGRESS.
- New manifest generator expands each generated Unity translation unit to the exact source include paths, records SHA-256 for each source, and refuses ambiguous basename guesses. The workflow artifact is the acceptance evidence; the code change alone does not close B1.
- Preliminary license disposition: Zlib v1.4 → Zlib; V8 irregexp → BSD-3-Clause; test code → MPL-2.0 per Mozilla policy; Unicode.cpp output → Public Domain; WebRTC ThreadSafety → BSD-style plus PATENTS; CLDR 48.2 and ICU/tzdata → Unicode License V3; MeasureUnit/NumberingSystems generated data → MPL-2.0 from their source YAML.
- CurrencyDataGenerated.h comes from SIX ISO 4217 List One XML. SIX makes the list available online, but a clear redistribution license for the XML was not established in the source record; keep it excluded from RAIN source reuse unless rights are confirmed.
- Next action: inspect run 48890000698, download its artifact, verify Unity count/source include count/unresolved paths/license distribution, and reconcile any residuals. Do not mark B1 DONE until this evidence is complete.
- B1/B2 final gate N9 remains blocked; N4 runtime and N6 render/readback/PFD are separate outstanding gates. B6 remains BLOCKED.



## Latest Browser documentation audit — 2026-12-12

- The current Browser B0–B5 audit snapshot is stored centrally in `04_BROWSER/BROWSER_PLAN_AUDIT_20261212.md`; read the adjacent Browser README for document precedence.
- Audit source: `audit/browser-b0-b5-20261212`, HEAD `07587b8a8586b7a6c7723d2358debeb2748cbd4c`.
- B0–B5 are DONE only for their bounded historical/prototype deliverables. Do not label the Browser Engine production-ready.
- The malformed-CSS test now catches only `CssParseException`, but this audit-branch test correction has not yet been run through CI.
- N4 remains failed/unresolved on Termux Android 16 (SIGSEGV; root cause not proven); N6 has no successful Android SINGTO render/readback/PFD evidence; N9 and B6 remain blocked.
- The audit was targeted, not a full repository-wide character-by-character audit. Continue repository-wide document inventory using `14_SOURCE_DOCUMENT_REGISTER.md`; preserve branch/PR history and never force-update/reset branches.
- PR #109 remains open Draft and unmerged. This refresh updates only its documentation branch; no merge, main update, application source, CI workflow, signing, keystore or release configuration change is authorized or performed.


## Repository-wide documentation handoff — 2026-12-12

Start from `docs/RAIN_PROJECT/00_MASTER_INDEX.md`. The verified hub contains 105 Markdown-family documents under `docs/RAIN_PROJECT/`; the 131 branch refs and HEAD SHAs are recorded in `14_SOURCE_DOCUMENT_REGISTER.md`. Five old docs paths outside the hub are pointer stubs only; do not recreate full parallel documents there. Unique Downloader Phase 3–6, Player/Offline Phase 2, and Homepage research/spec records are included in their subject folders.

The branch/path inventory is complete for the 131 refs observed at this snapshot, but semantic comparison of every same-path historical version across all branches is not complete. Treat the Source Document Register as the outstanding version-conflict checklist. Do not claim all historical content conflicts are resolved until that pass is finished. Do not merge PRs or alter main/release/signing/workflow configuration as part of this documentation work.
