# RAIN Work Status

**Last verified:** 2026-12-12  
**Status authority:** Latest owner decisions, Browser audit snapshot, native feasibility evidence and repository state. Historical branch documents are references, not approval.

## Overall position

RAIN is building a RAIN-owned Android Browser Engine. B0–B5 are closed only within their documented research, architecture and prototype scopes. This is not a production-ready browser engine. B6 remains blocked.

## Browser status

| Work | Current status | Boundary |
|---|---|---|
| B0 | DONE | Direction and project boundaries recorded. |
| B1 | DONE — research/source disposition scope | Representative Firefox research and Mozilla source-reuse disposition closed. This does not mean every decompiled APK file or every Mozilla native source file was semantically reviewed. |
| B2 | DONE — architecture specification scope | RAIN Engine architecture specification documented. Runtime feasibility gates remain separate. |
| B3 | DONE — prototype only | Isolated bootstrap/IPC/parser proof; not production integration. |
| B4 | DONE — prototype only | RAIN CSS prototype; not full CSS conformance or Stylo integration. |
| B5 | DONE — prototype only | First static renderer/PFD prototype; not arbitrary-web rendering or production SINGTO. |
| B6 | BLOCKED | Do not start until N9 passes and the owner accepts the gate. |
| B7–B10 | NOT STARTED | Later Browser stages; follow the approved sequence. |

## Native feasibility gates

| Gate | Current status | Evidence boundary |
|---|---|---|
| N1 | PASS — architecture scope | Architecture decision recorded; does not prove runtime. |
| N2 | PASS — toolchain preparation scope | Preparation is not full engine validation. |
| N3 — INSEE build/link | PASS — tested build only | SpiderMonkey ARM64 build and JSAPI harness compile/link passed on the recorded commit. |
| N4 — INSEE runtime | FAILED / OPEN | Termux Android 16 smoke crashed with SIGSEGV during first global/realm creation. Root cause is not proven. |
| N5 — SINGTO build | PASS — build scope only | WebRender/SWGL Android ARM64 build/feature closure evidence does not prove rendering. |
| N6 — SINGTO render/readback/PFD | NOT PASSED | No successful Android render/readback/PFD round-trip evidence. |
| N7 — HTML parser differential tests | PASS — test-only scope | 8,896 html5lib cases passed in the recorded audit; this does not authorize production parser import. |
| N8 — prototype disposition | DONE — documentation scope | B3–B5 prototypes retained with explicit limits. |
| N9 — combined final gate | BLOCKED | N4 and N6 remain open; B6 cannot start. |

The CSS malformed-input test correction in the Browser audit branch has not yet been CI-validated. Do not claim a CI pass for that change.

## Core

- Core remains a thin contracts/event hub; it must not contain Browser, Downloader or Player feature implementation and must not know the module list.
- Core S1–S9 and debug modules A–D are documented as completed on their work branches.
- PR #105 and PR #106 remain open Draft and unmerged. Do not describe their work as integrated into main.
- Debug modules A–D are test scaffolding, not production modules.

## Downloader, Player, Offline and UI

- Downloader is the next major feature after Browser, but historical Downloader PRs/specs do not prove a production Greenfield Downloader implementation.
- Player and Offline branch records are preserved as historical/reference material; production module completion is not established by this documentation consolidation.
- Homepage/UI research and designs are preserved as references; do not treat historical implementation branches as current authorization.
- Reconcile all legacy feature documents with current Greenfield Core contracts before implementing any module.

## Repository and pull requests

- Repository: phukthaisongp1-collab/Rain
- main HEAD at inventory time: 9acdc8dbaf63acb636a7495635e3da1fa780e361
- Documentation branch: docs/rain-project-hub-20261212
- Documentation PR #109: open Draft, unmerged; 165 changed files, all documentation paths plus the root README (no application source or workflow paths).
- All repository branches observed: 131.
- All 131 branch recursive trees were enumerated for documentation paths.
- PR listing pagination returned 109 PRs; 8 were open at the audit: #109, #106, #105, #104, #103, #102, #99 and #96. No PR state was changed.

## Documentation consolidation

- Centralization of current and unique project documents is COMPLETE on this documentation branch: 157 Markdown-family files and 2 TXT reports are under docs/RAIN_PROJECT/. The archive contains 30 branch-variant snapshots.
- All 131 branch heads were enumerated and their documentation paths/blob identities checked: 33 documentation-focused source branches plus 98 other branches, with the current hub branch included in the 131-branch inventory. A focused comparison of the 33 documentation-focused branches covered 421 documentation-path occurrences; 322 occurrences were exact blob matches already present in the hub. The remaining 99 occurrences were byte-different revisions; 15 distinct source documents with continuing historical value were added to the archive, while older same-path revisions superseded by later snapshots remain traceable on their original branches.
- Every current project subject has a canonical hub location. Unique historical/source documents with continuing reference value are archived; exact duplicate blobs are stored once.
- Five old documentation paths outside the hub are pointer-only stubs; root README.md remains the repository landing page and links to the hub.
- Final PR file-list verification: 165 changed paths; zero non-documentation paths. The 157 Markdown-family files and 2 TXT reports are inside the hub; the other six paths are five pointer stubs and root README.md.
- Byte-different historical same-path revisions that are superseded by later/current canonical documents are intentionally not copied as parallel specifications. Their source branches remain intact and the register records the audit scope.
- A line-by-line semantic comparison of every byte-different historical revision (99 occurrences) has not been completed. This is a known historical-audit limitation; do not claim that every historical semantic conflict has been reviewed.

## Project-wide document precedence

- The latest applicable explicit owner decision wins over earlier decisions and documents.
- For competing revisions of the same subject, the latest verifiable commit/update chronology is the current reference. Older conflicting revisions must not remain presented as current requirements.
- Newer drafts remain labeled DRAFT; recency does not grant implementation approval, pass acceptance gates, merge PRs or authorize releases.
- Preserve useful superseded versions as HISTORICAL / SUPERSEDED with source provenance and a pointer to the current document.
- Keep fixed constraints unchanged unless the owner explicitly changes them.
- The complete rule is defined in 02_OWNER_DECISIONS.md and summarized in 00_MASTER_INDEX.md.

## Fixed scope and safety

This documentation task does not authorize:
- PR merge or change of any existing PR state.
- Changes to main, force updates, branch resets or deletion of source branches.
- Application source, Core contracts, Gradle/build configuration or dependencies.
- CI workflow, Release workflow, Keystore, Signing Certificate, package ID or release configuration changes.
- Official APK publication, GitHub Release or tags.

No such changes were made in this consolidation.
