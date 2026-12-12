# Browser Documents

**Status:** B0–B5 DONE within their documented research, architecture and prototype scopes. B1 research/source disposition and B2 architecture specification are DONE; native runtime gates N4/N6 remain open, N9 is blocked, and B6 must not start.

## Current audit snapshot (2026-12-12)

- [BROWSER_PLAN_AUDIT_20261212.md](BROWSER_PLAN_AUDIT_20261212.md) — latest B0–B5 plan audit, tracker corrections, branch-delta notes and acceptance boundaries from audit/browser-b0-b5-20261212 at 07587b8a8586b7a6c7723d2358debeb2748cbd4c.
- [ENGINE_ARCHITECTURE_AUDIT_20261212.md](ENGINE_ARCHITECTURE_AUDIT_20261212.md) — updated Browser Engine architecture and cross-reference audit.
- [README_AUDIT_20261212.md](README_AUDIT_20261212.md) — audit notes and document status.
- [Browser audit handoff](../13_HANDOFF_BROWSER_AUDIT_20261212.md) — Browser-specific handoff snapshot.

## Current research and source disposition

- [ENGINE_RESEARCH.md](ENGINE_RESEARCH.md) — latest B1 Firefox/RAIN Engine research status, source-study limits and architecture implications.
- [SOURCE_REUSE_MANIFEST.md](SOURCE_REUSE_MANIFEST.md) — latest B1/B2 Mozilla source disposition, provenance, licensing, dependency and runtime gate status; no production source import or dependency is authorized by this manifest.
- [INSEE_JSAPI_SMOKE_README_AUDIT_20261212.md](INSEE_JSAPI_SMOKE_README_AUDIT_20261212.md) — native JSAPI smoke harness notes and limitations.

## Supporting and historical snapshots

- BROWSER_PLAN_ACTIVE_BRANCH.md — prior Browser prototype plan snapshot from feature/browser-layout-renderer.
- BROWSER_PLAN_NATIVE_FEASIBILITY.md — native feasibility plan snapshot from feature/browser-native-feasibility.
- ENGINE_ARCHITECTURE_NATIVE_FEASIBILITY.md — prior RAIN Engine architecture proposal.
- ENGINE_RESEARCH_PRE_AUDIT_20261211.md — prior Engine Research snapshot, retained for provenance.
- SOURCE_REUSE_MANIFEST_PRE_AUDIT_20261211.md — prior source-reuse snapshot, retained for provenance.
- GECKOVIEW_RESEARCH_REFERENCE.md — historical GeckoView study; reference only.
- ../90_ARCHIVE/HISTORICAL_GECKOVIEW_RESEARCH_20261209.md — explicitly superseded GeckoView-option research from the latest audit branch.

## Status and precedence

Use the 2026-12-12 audit plan, Engine Research and Source Reuse Manifest for current B0–B5/B1/B2 documentation status. Earlier snapshots remain historical and must not override the latest evidence. B3/B4/B5 are complete only as bounded prototypes, not a production-ready Browser Engine. The CSS malformed-input test correction in the audit branch has not yet been CI-validated. N4 INSEE Android runtime failed with SIGSEGV in Termux and its root cause is unproven; N6 SINGTO render/readback/PFD has not passed; N9 is blocked; B6 must not start.

**Revision precedence:** If Browser documents conflict, the latest applicable explicit owner decision wins; otherwise use the latest verifiable same-subject revision. Preserve older versions as historical records. A newer draft or audit note does not change approval state or claim a test passed without evidence.
