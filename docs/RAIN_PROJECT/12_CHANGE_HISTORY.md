# Documentation Hub Change History

This log records changes to the consolidated documentation hub. It does not replace the Git commit history or the original module-specific change logs.

| Date | Change | Source / evidence | Result |
|---|---|---|---|
| 2026-12-12 | Approved Option A: central `docs/RAIN_PROJECT/` folder with separate responsibility-based documents and a Master Index | Owner approval in ChatGPT conversation | Approved scope |
| 2026-12-12 | Created documentation consolidation branch from `main` | `docs/rain-project-hub-20261212` | Branch created; no main changes |
| 2026-12-12 | Added 80 documentation files, including Master Index, area READMEs, project overview, decisions, work status, CI register, handoff and source register | Commit `15d2d0c6741ed6cec117f85b664f3bbdb8ed128b` | Initial consolidation committed |
| 2026-12-12 | Added README link to the documentation hub | Commit `b4d6854a76caadc256c3b9fc6dfee489353b519a` | Repository entry point updated on feature branch |
| 2026-12-12 | Opened Draft PR #109 to `main` | https://github.com/phukthaisongp1-collab/Rain/pull/109 | Open, unmerged; owner review required |
| 2026-12-12 | Audited current branch heads, open PRs and exact Actions jobs; refreshed work status, CI evidence and handoff | Main `9acdc8d...`; Browser `840faa7...`; Native `fd25dc7...`; INSEE run 48873988533; SINGTO run 48877274815; DOM/parser run 48874151382 | Documentation-only status refresh; no application or workflow changes; PR #109 remains open Draft |

| 2026-12-12 | Reconciled B1 candidate build/test evidence and inspected the INSEE N3 artifact source-license summary | N3 Run 48873988533 / artifact 16569532821; N5 Run 48867354212 / artifact 16567210247; N7 Run 48874151382 / artifact 16569467984 | B1 remains DOING because INSEE has 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries requiring underlying-source/generator provenance; N4/N6 remain separate runtime gates. Updated the native Browser plan and research record; no application code or workflows changed. |

| 2026-12-12 | Extended INSEE manifest generation to expand generated Unity files into exact included source paths, hash each source and apply explicit source/license policy classifications; began a new N3 run | Native branch commit `cdb85bda96ee11dfb48f3bad3992939d41e86020`; run 48890000698 | Audit rerun in progress; B1 remains DOING. Preliminary generated Intl provenance is recorded; ISO 4217 List One remains excluded from reuse because no clear redistribution license was established. |



## 2026-12-12 — Browser B0–B5 audit consolidation refresh

- Added four latest Browser audit source snapshots from `audit/browser-b0-b5-20261212` to `04_BROWSER/` and a Browser-specific audit handoff snapshot.
- Updated the Master Index, Browser README, Work Status, Handoff, Source Document Register and CI Evidence Register.
- Recorded the audit commit SHA and explicit limitations: CSS test fix not CI-validated; N4 SIGSEGV unresolved; N6 Android PFD round trip not passed; N9/B6 blocked.
- This is a documentation-only refresh on `docs/rain-project-hub-20261212`; no merge, main update, app source, CI workflow, signing, keystore or release change.
- Repository-wide migration remains incomplete pending branch-by-branch inventory and deduplication.
