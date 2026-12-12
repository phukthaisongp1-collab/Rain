# Downloader Documents

**Status:** Research/specification reference; not proof of completed Greenfield implementation.

The documents here come from the download repair roadmap branch (PR #99). Preserve their original scope and reconcile them with the current Core contracts before implementation. Do not import legacy downloader code or change Core boundaries based only on these documents.

## Additional branch research and implementation records

The following records were recovered from the active DEV-04 download queue branch and preserved as supporting evidence/specification snapshots. They are not automatically current implementation authorization; use their recorded dates, acceptance state and source provenance when applying them.

- `BRANCH_RESEARCH/PHASE-3-HLS-CAPABILITY-AUDIT-2026-12-07.md`
- `BRANCH_RESEARCH/PHASE-4-CENTRAL-QUEUE-ACCEPTANCE-AUDIT-2026-12-07.md`
- `BRANCH_RESEARCH/PHASE-4-CENTRAL-QUEUE-BASELINE-2026-12-07.md`
- `BRANCH_RESEARCH/PHASE-4-UIDT-REFERENCE-IMPLEMENTATION-REVIEW-2026-12-07.md`
- `BRANCH_RESEARCH/PHASE-5-AUDIO-DASH-FEASIBILITY-TECHNICAL-ASSESSMENT-2026-12-08.md`
- `BRANCH_RESEARCH/PHASE-5-AUDIO-DASH-IMPLEMENTATION-ACCEPTANCE-2026-12-08.md`
- `BRANCH_RESEARCH/PHASE-6-INTEGRATION-QA-PLAN-2026-12-08.md`
- `BRANCH_RESEARCH/PHASE-6-SPEC-A-SAME-ORIGIN-IFRAME-PREDICATE-2026-12-08.md`
- `BRANCH_RESEARCH/PHASE-6-SPEC-B-XHR-BLOB-ASSOCIATION-2026-12-08.md`
- `BRANCH_RESEARCH/SPEC-05A-DIRECT-AUDIO-IMPLEMENTATION-2026-12-08.md`
- `BRANCH_RESEARCH/SPEC-05B-MPEG-DASH-OFFLINE-IMPLEMENTATION-2026-12-08.md`

Source branch: `feature/DEV-04-central-download-queue-uidt-20261207` (with common DEV-01/02/03 ancestry). Original branches and PR history remain unchanged.

## Additional revision and legacy reference records

- BRANCH_RESEARCH/PHASE-6-INTEGRATION-QA-PLAN-OPAQUE-ORIGIN-REVISION.md — later Phase 6 QA plan revision from feature/DEV-04-opaque-origin-mutation-20261208. Preserve alongside the earlier baseline; it does not imply Phase 6 passed.
- ../90_ARCHIVE/LEGACY_PHASE2_VIDEO_OFFLINE_DOWNLOAD_ADDENDUM.md — historical Phase 2 offline/download addendum.
- ../90_ARCHIVE/LEGACY_FFMPEG_SOURCE_RELINK_GUIDE.md — historical FFmpeg source relink/licensing workflow reference.
- ../90_ARCHIVE/LEGACY_DOWNLOADER_REFERENCE_ANALYSIS.md and related TXT reports — static legacy reference material only.

All these records are historical/research evidence. They do not authorize legacy code reuse or change the current Greenfield Core/module boundaries.

## Legacy Downloader master-plan reference

- [RAIN_BROWSER_MASTER_PLAN_DEV04_20261208.md](BRANCH_RESEARCH/RAIN_BROWSER_MASTER_PLAN_DEV04_20261208.md) — later Full-Potential Download master-plan snapshot from the DEV-04 branch. This is legacy single-app/download-system planning, not an approved Greenfield module specification; current Core boundaries and the Browser-first sequence take precedence.

## Revision precedence

For Downloader documents, the latest applicable explicit owner decision wins. Among competing revisions for the same subject, use the latest verifiable revision as the current reference; preserve older versions as HISTORICAL / SUPERSEDED. Draft/research status remains visible and does not itself authorize implementation. Reconcile any current Downloader specification with the latest Core contracts before implementation.
