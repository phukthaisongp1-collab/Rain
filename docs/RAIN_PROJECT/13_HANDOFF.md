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
- Documentation PR #109: open Draft, unmerged.
- Other open PRs at the audit: #106, #105, #104, #103, #102, #99 and #96. All source branches and PR states remain unchanged.
- 131 branches were enumerated; recursive documentation-path trees were inspected for all 131.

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

- All current project documentation entry points are under docs/RAIN_PROJECT/; start at 00_MASTER_INDEX.md.
- Five legacy paths outside the hub are pointer-only stubs. Root README.md is intentionally retained as the repository landing page.
- Exact duplicate blobs are not recopied. Distinct source versions are kept as clearly labeled historical/revision records when useful.
- Branch/path enumeration is complete for the 131 refs at this snapshot. A semantic comparison of every distinct same-path revision is not yet complete; the remaining limitation is recorded in 14_SOURCE_DOCUMENT_REGISTER.md. Do not claim full semantic deduplication until that work is closed.

## Fixed safety boundaries

Do not merge PRs, change main, force-update/reset branches, delete source branches, change application source or Core contracts, alter workflows/release/signing/keystore/package identity, publish APKs/releases or create tags without the required explicit approval.

## Next safe action

Continue the documentation version-conflict audit from 14_SOURCE_DOCUMENT_REGISTER.md: preserve unique evidence, select the latest applicable version without silently merging conflicting requirements, and keep historical drafts labeled. Only after the register and all subject indexes agree should the documentation task be reported closed.
