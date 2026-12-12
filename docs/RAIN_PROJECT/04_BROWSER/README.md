# Browser Documents

**Status:** B0–B5 audit refreshed on 2026-12-12. B6 remains blocked; B1/B2/native feasibility gates are not closed.

## Current audit snapshot (2026-12-12)

- [BROWSER_PLAN_AUDIT_20261212.md](BROWSER_PLAN_AUDIT_20261212.md) — latest B0–B5 plan audit, tracker corrections, branch-delta notes and acceptance boundaries copied from `audit/browser-b0-b5-20261212` at `07587b8a8586b7a6c7723d2358debeb2748cbd4c`.
- [ENGINE_ARCHITECTURE_AUDIT_20261212.md](ENGINE_ARCHITECTURE_AUDIT_20261212.md) — updated Browser Engine architecture and cross-reference audit.
- [README_AUDIT_20261212.md](README_AUDIT_20261212.md) — audit notes and document status.
- [Browser audit handoff](../13_HANDOFF_BROWSER_AUDIT_20261212.md) — latest Browser-specific handoff snapshot.

## Supporting / source documents

- `BROWSER_PLAN_ACTIVE_BRANCH.md` — prior Browser prototype plan snapshot from `feature/browser-layout-renderer`.
- `BROWSER_PLAN_NATIVE_FEASIBILITY.md` — native feasibility plan snapshot from `feature/browser-native-feasibility`.
- `ENGINE_ARCHITECTURE_NATIVE_FEASIBILITY.md` — prior RAIN Engine architecture proposal.
- `ENGINE_RESEARCH.md` — Firefox/Mozilla subsystem research.
- `SOURCE_REUSE_MANIFEST.md` — candidate source/license/dependency disposition.
- `GECKOVIEW_RESEARCH_REFERENCE.md` — historical GeckoView study; reference only.

## Status and precedence

Use the 2026-12-12 audit snapshot above for the current B0–B5 documentation status. Older snapshots remain preserved as provenance/history and must not override newer evidence. B3/B4/B5 are complete only as bounded prototypes, not a production-ready Browser Engine. The CSS malformed-input test correction in the audit branch has not yet been CI-validated. N4 Android runtime and N6 SINGTO render/readback/PFD remain unpassed; N9 is blocked; B6 must not start.
