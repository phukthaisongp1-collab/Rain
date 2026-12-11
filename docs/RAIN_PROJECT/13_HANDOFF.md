# RAIN Project Handoff

**Last verified:** 2026-12-12  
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
- Native feasibility branch: `feature/browser-native-feasibility`, HEAD `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65`.
- Documentation branch: `docs/rain-project-hub-20261212`, HEAD before this refresh `055d448fc4d6b92140d9b1397ce6738cbe5326ba`.
- Draft PR #109: https://github.com/phukthaisongp1-collab/Rain/pull/109
- PR #109 is open and unmerged; `main` has not been updated by the documentation work.
- Core PRs #105 and #106 remain open Draft and unmerged.
- Other observed open PRs: #104, #103, #102, #99 and #96. Existing PR states have not been changed.

## Current Browser gate

- B3, B4 and B5 remain accepted only as prototypes within their recorded scope.
- B1 and B2 are still DOING; neither final gate has been accepted.
- N3 INSEE Android ARM64 build + JSAPI embedder compile passed on commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`; Android runtime remains unverified.
- N5 WebRender/SWGL ARM64 build passed, but the RAIN-owned smoke executable failed on current native branch HEAD `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65`.
- N6 render/readback/PFD acceptance is not passed.
- N7 DOM/parser validation workflow passed on commit `4789023268d0f9ad891d6afdf8957772df745341`; keep it tied to that exact commit and confirm numeric counters from artifacts before quoting them.
- N9 B1/B2 Final Gate is not passed.
- B6 remains BLOCKED until B1/B2 evidence is complete and the owner accepts the gate.

## Next safe actions

1. Diagnose the SINGTO smoke executable failure without weakening acceptance criteria.
2. Produce and verify INSEE Android runtime evidence (N4).
3. Complete SINGTO render/readback/PFD evidence (N6).
4. Confirm N7 numeric test counters and artifacts from the exact run.
5. Finish B1 source/license/dependency closure and B2 architecture/native integration evidence; obtain explicit N9 owner acceptance.
6. Only then proceed to B6 and subsequent Browser phases.
7. Downloader follows Browser in the approved project sequence.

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
