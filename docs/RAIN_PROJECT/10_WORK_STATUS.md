# RAIN Work Status

**Consolidation snapshot:** 2026-12-12  
**Important:** This is a handoff snapshot, not a fresh CI audit. Repository facts below were checked during consolidation; detailed native test results marked owner-reported must be revalidated against exact runs/commits before being treated as verified.

## Repository snapshot checked during consolidation

| Item | State |
|---|---|
| Default branch | `main` |
| Main HEAD | `9acdc8dbaf63acb636a7495635e3da1fa780e361` |
| Active Browser implementation branch | `feature/browser-layout-renderer` |
| Browser branch HEAD | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| Native feasibility branch | `feature/browser-native-feasibility` |
| Native feasibility HEAD | `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65` |
| Documentation continuity branch | `docs/project-continuity-system-20261211` |
| Documentation consolidation PR | #109 — open Draft, unmerged |
| Other open PRs observed | #106, #105, #104, #103, #102, #99, #96 (re-fetch before acting) |

## Core

- Core S1–S9 are recorded as completed in Core planning/evidence documents.
- PR #105 and PR #106 were observed open and Draft during the repository snapshot.
- Do not describe Core as merged into `main` unless GitHub confirms a later merge.
- Debug modules A–D are test scaffolding only.

## Browser

| Work | Status at handoff | Qualification |
|---|---|---|
| B0 | DONE | Direction and boundaries recorded. |
| B1 | DOING / gate not passed | Firefox research and full source/license/dependency closure still require final review. |
| B2 | DOING / gate not passed | RAIN Engine architecture and native feasibility evidence require final owner gate. |
| B3 | DONE — prototype | Isolated service / IPC / parser proof only; not production browser. |
| B4 | DONE — prototype | Initial scoped CSS prototype; not Stylo or full CSS conformance. |
| B5 | DONE — prototype | First static renderer and PFD frame transport; not general web rendering or Firefox parity. |
| B6 | BLOCKED | Do not begin production JS/DOM/event-loop integration until B1/B2 gates are accepted. |
| B7–B10 | TODO | Networking/resources, storage/security, process/media/accessibility and acceptance. |

### Native feasibility progress — owner-reported, not independently verified here

The latest owner-provided status in the active conversation reported:
- N1 architecture design: passed.
- N2 toolchain preparation: passed.
- N3 SpiderMonkey / INSEE ARM64 and JSAPI build: in progress.
- N4 Android runtime: not yet tested.
- N5 WebRender / SWGL ARM64 build and dependency audit: passed.
- N6 render/readback/PFD smoke test: in progress.
- N7 HTML parser: an earlier 1/163 failure was later superseded by a reported HTML5lib run of 8,896/8,896 passing (tree construction 1,778; tokenizer 7,036; encoding 82; no skips).
- N8 B3–B5 disposition: passed at documentation/planning level.
- N9 B1/B2 final gate: not passed.

These are conversation-reported results. Before changing B6 status, verify the relevant workflow artifacts, exact commit, test scope, and owner acceptance in GitHub.

## Downloader

- Downloader is the next major feature area after Browser according to the current project direction.
- PR #99 is a documentation/research roadmap branch and PR #96 is a downloader research/reference branch; they were observed open and unmerged during the repository snapshot.
- Treat these as research/spec references, not proof of completed production implementation or automatic approval to integrate legacy downloader code.
- Reconcile downloader plans against the Greenfield Core/module boundaries before implementation.

## Player / Offline / UI

- Historical Player, Offline Video, homepage, neon UI and Chrome-like menu plans exist in older docs branches.
- Keep these as reference until mapped to current Greenfield module boundaries and explicitly accepted for the current product plan.
- Do not assume old feature branches are merged or current.

## Immediate blockers / safe next actions

1. Re-fetch GitHub branch heads, open PRs and latest CI runs before starting new implementation.
2. Reconcile B1/B2 final gate evidence and confirm exact N3/N4/N6/N7 artifacts.
3. Keep B6 blocked until B1/B2 acceptance is explicit.
4. Keep Core PRs and all other open PRs unchanged.
5. Review PR #109; do not merge it without owner approval.
6. Continue the approved Browser work order; Downloader follows Browser once its gate/order is approved.
