# RAIN Project Handoff

**Last verified:** 2026-12-12  
**Purpose:** One safe continuation point for the next PM/developer.

## Start here

1. 00_MASTER_INDEX.md
2. 02_OWNER_DECISIONS.md
3. 10_WORK_STATUS.md
4. 04_BROWSER/README.md and its current audit/research links
5. 11_TEST_CI_EVIDENCE.md
6. 14_SOURCE_DOCUMENT_REGISTER.md

## Repository state

- Default branch: main, HEAD 9acdc8dbaf63acb636a7495635e3da1fa780e361 at inventory time.
- Documentation branch: docs/rain-project-hub-20261212.
- Documentation PR #109: open Draft, unmerged; 165 changed paths, all docs/ or root README.md (no application source/workflow paths).
- Other open PRs at the audit: #106, #105, #104, #103, #102, #99 and #96. All source branches and PR states remain unchanged.
- 131 branches were enumerated; recursive documentation-path trees were inspected for all 131.
- Focused version comparison covered 33 documentation-focused branches and 421 document-path occurrences; 322 were exact blob matches. Fifteen distinct historical source documents were added to the archive.

## Current Browser gate

- B0–B5 are DONE only within their recorded research, architecture and prototype scopes.
- B1 research/source disposition and B2 architecture specification are DONE at their documented scopes.
- N4 INSEE runtime is FAILED/OPEN: Termux Android 16 smoke produced SIGSEGV during first global/realm creation; root cause remains unproven.
- N6 SINGTO Android render/readback/PFD round trip is NOT PASSED.
- N9 remains BLOCKED. B6 must not start.
- The CSS malformed-input test correction in the latest Browser audit branch has not yet been CI-validated.
- Read 04_BROWSER/README.md for precedence and the latest research/source manifest.

## Core and other modules

- Core remains a thin contract/event hub; no feature implementation belongs in Core and Core must not know the module list.
- Core PRs #105 and #106 remain open Draft and unmerged; do not report their work as integrated into main.
- Downloader follows Browser in the project sequence. Existing Downloader, Player, Offline and UI records are retained as historical/reference documents, not production implementation authorization.

## Documentation consolidation state

- Current and unique project documentation is centralized in docs/RAIN_PROJECT/ (157 Markdown-family files and 2 TXT reports). Start at 00_MASTER_INDEX.md.
- All 131 branch heads were inventoried and documentation paths/blob identities checked. The 33 documentation-focused source branches and 98 other branches were compared against the hub. The focused comparison covered 421 document-path occurrences; 322 were exact blob matches, and 15 additional historical source documents were copied into the archive.
- Five legacy paths outside the hub are pointer-only stubs. Root README.md is intentionally retained as the repository landing page.
- Exact duplicate blobs are stored once; distinct historical records with continuing reference value are archived. Superseded same-path variants remain in their original branches rather than being copied as competing current specifications.
- A line-by-line semantic diff of every byte-different historical revision (99 occurrences) was not performed. This limitation is recorded in 14_SOURCE_DOCUMENT_REGISTER.md; do not claim the full historical semantic conflict audit is complete.

## Project-wide document precedence — mandatory

1. When documents conflict, the latest applicable explicit owner decision wins.
2. Among revisions for the same subject, the latest verifiable commit/update chronology is the current reference; older conflicting revisions must not remain presented as current requirements.
3. A newer draft remains DRAFT. Recency does not authorize implementation, close a test gate, merge a PR or authorize a release.
4. Preserve useful older revisions as HISTORICAL / SUPERSEDED with provenance and a pointer to the current document.
5. Fixed constraints remain in force until the owner explicitly changes them.
6. Update the Master Index, affected module README, work status and handoff when a current reference changes.

See 02_OWNER_DECISIONS.md for the full policy. If chronology cannot establish precedence, or a fixed constraint would need to change, stop and ask the owner.

## Fixed safety boundaries

Do not merge PRs, change main, force-update/reset branches, delete source branches, change application source or Core contracts, alter workflows/release/signing/keystore/package identity, publish APKs/releases or create tags without the required explicit approval.

## Handoff state

Current and unique document centralization is complete on the documentation branch. The hub contains 157 Markdown-family files and 2 TXT reports, including 30 branch-variant archive snapshots. The 33-branch version comparison and archive provenance are recorded in 14_SOURCE_DOCUMENT_REGISTER.md. The semantic comparison of all 99 byte-different historical occurrences remains open; older same-path variants remain traceable on their original branches.

PR #109 remains Draft and unmerged. The remaining actions are to finish the historical semantic reconciliation, review the updated hub, and obtain the separately required owner approval before any merge. Do not merge it or change main without that approval.
