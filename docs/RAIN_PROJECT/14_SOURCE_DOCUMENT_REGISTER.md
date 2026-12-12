# Source Document Register

**Snapshot date:** 2026-12-12  
This register records the source branches used for the initial consolidation. A document copied into this folder retains its content; this register records provenance and whether its content is approved, draft, reference or historical.

## Primary source branches inspected

| Branch | HEAD at inspection | Role / treatment |
|---|---|---|
| `main` | `9acdc8dbaf63acb636a7495635e3da1fa780e361` | Current default-branch baseline |
| `feature/browser-layout-renderer` | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` | Active Browser implementation snapshot; B3–B5 prototype plan/evidence |
| `feature/browser-native-feasibility` | `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65` | Detailed native feasibility, architecture, research and source-reuse documents |
| `docs/project-continuity-system-20261211` | `a3ff5ee3e79fb24ee873adb773698aa88a02fca8` | Dated handoff/continuity snapshot |
| `feature/core-build` | `8eaef483b536b7171e47b957f522ded382b46ece` | Core implementation documentation on an open Draft PR branch |
| `integration/core-s1-s9` | `1c8115651981df68c10b7d2bb68b36bea884c8cd` | Core integration documentation on an open Draft PR branch |
| `phase0/initialization-audit-20261208` | `4d32b5e05c128587d62929543b60a53c2d1f9c2e` | Phase 0 audit docs; PR #102 |
| `phase1/product-requirements-draft-20261208` | `1d5becbcd9e8651b3982db723cf2890aad419ea0` | Product requirements/architecture draft; PR #103 |
| `docs/download-system-repair-roadmap-20261206` | `0bff96c8835bfd27d477575000d916be803f569a` | Downloader architecture/research/specs; PR #99 |
| `docs/all-video-downloader-reference` | `e929c83870eb912b72f0f620c756ada616d80baa` | Legacy downloader/player/UI research; PR #96 |
| `docs/align-video-improvements-and-release-mode-20261129` | `214dba41ac0cd883da42ee4b2ad06ab5a47893cb` | Legacy phase trackers, security and release notes |
| `docs/pre-update-readiness-2026-12-04` | `1c4d8f98e6d077e3d8493005402a02772ea2c823` | Update readiness and historical product documents |
| `docs/replace-main-plan-with-approved-baseline` | `3fb93f21fd7b20441876b7fdf3dcc7da776e10b8` | Historical baseline and phase trackers |
| `docs/rain-homepage-redesign-spec` | `cc0a88f5471d933f307d171416fb108df7e15c46` | Homepage redesign research/specifications |
| `docs/private-browsing-rebuild-plan` | `6da2b437e854dc2af0196203571df277b4ebaafd` | Historical private-browsing rebuild plan |

## Consolidation PR

- PR #109: https://github.com/phukthaisongp1-collab/Rain/pull/109
- Branch: `docs/rain-project-hub-20261212`
- Base: `main`
- Status at this snapshot: open Draft, not merged.
- 80 files are present under `docs/RAIN_PROJECT/`.

## Important status distinctions

- PR #102, #103, #99 and #96 were observed open during the snapshot; their documents are not automatically approved.
- PR #105 and #106 were observed open Draft; their Core work is not merged into `main`.
- Browser native-feasibility docs are work-branch material and do not themselves authorize production B6 integration.
- Historical plans are retained for traceability and must not silently override Greenfield decisions.

## Coverage limitation

The repository contains 128 branches in the branch listing inspected. The initial consolidation includes documents from the default branch, active Browser/native-feasibility branches, continuity branch, selected historical documentation branches, and open PR branches containing substantive project documentation. It does **not** claim that every historical or feature branch has been exhaustively content-reviewed or migrated. PR #109 is therefore the initial documentation hub, not a declaration that all 128 branch histories have been archived.

Additional unique branch documents must be added to this register and the appropriate archive folder before declaring repository-wide document migration complete.

## How to add a newly discovered document

1. Identify its branch and exact HEAD SHA.
2. Determine whether it is current, approved, draft, reference or historical.
3. Copy it into the matching subject folder or `90_ARCHIVE/` without rewriting its original content.
4. Add the source branch, source path and source SHA to this register.
5. Add it to `00_MASTER_INDEX.md` or the relevant subject README.
6. Preserve the original branch and PR; do not merge/delete as part of documentation consolidation.


## Browser documentation audit refresh — 2026-12-12

| Branch | HEAD | Source documents copied into this hub | Treatment |
|---|---|---|---|
| `audit/browser-b0-b5-20261212` | `07587b8a8586b7a6c7723d2358debeb2748cbd4c` | `docs/modules/BROWSER_PLAN.md`, `docs/modules/browser/ARCHITECTURE.md`, `docs/modules/browser/README.md`, `docs/PROJECT_HANDOFF.md` | Latest targeted B0–B5 audit snapshot; copied to `04_BROWSER/*AUDIT_20261212.md` and `13_HANDOFF_BROWSER_AUDIT_20261212.md`. CSS test fix is not CI-validated. |

The audit branch is not merged into the hub branch. Only the four named documentation snapshots and the corresponding status/index updates are copied. No source-code or workflow changes are included in this documentation hub refresh.

## Consolidation completeness update

The central hub now contains the current Browser B0–B5 audit snapshot and a refreshed Browser status addendum. The repository-wide migration is **not yet complete**: the initial hub inventory was selective, and the remaining source branches/documents still require branch-by-branch inventory and deduplication. Keep the source register as the authoritative migration checklist; do not describe the hub as exhaustive until every relevant document branch has been accounted for.


## Full branch inventory pass — 2026-12-12

- GitHub branch listing returned **131 branches** across two pages at inventory time.
- Recursive Git tree enumeration was performed for the full branch list. Most older feature/fix/test/release branches contain repeated snapshots of the same legacy Browser plan, security checklist and UI/player documents. These repeated copies are not treated as separate authoritative specifications; the latest applicable document/evidence is selected, and unique dated/phase-specific records are preserved in the subject folders or archive.
- Additional unique Downloader records recovered from `feature/DEV-04-central-download-queue-uidt-20261207` are stored under `05_DOWNLOADER/BRANCH_RESEARCH/` and indexed in that folder's README.
- Phase 0 initialization records and Phase 1 product-requirements draft are preserved under `90_ARCHIVE/` with their draft/historical status; they do not supersede current owner decisions or Core fixed constraints.
- Historical branches with only README or exact repeated document snapshots do not create a new canonical copy. Their branch names and SHAs remain available in Git history and the source-branch inventory above.
- This pass enumerated branches and document paths; it did not byte-compare every same-named document in all 131 branches. Therefore, do not claim semantic deduplication of every historical version is complete until the remaining unique path/version comparison is finished.
