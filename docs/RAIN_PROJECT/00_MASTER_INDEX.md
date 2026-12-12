# RAIN Project Documentation Hub

**Current status:** Current and unique project documentation centralization is complete on Draft PR #109. The hub contains 157 Markdown-family files and 2 TXT reports. All 131 branches were inventoried; 33 documentation-focused branches received a focused blob-version comparison. See 10_WORK_STATUS.md and 14_SOURCE_DOCUMENT_REGISTER.md for scope and historical limitations. PR #109 is not merged.

**Snapshot:** 2026-12-12  
**Repository:** [phukthaisongp1-collab/Rain](https://github.com/phukthaisongp1-collab/Rain)  
**Purpose:** Single entry point for project decisions, architecture, specifications, research, evidence and handoff.

> This hub is a documentation consolidation. It does not approve implementation, merge existing PRs, change the application, or supersede explicit owner decisions. Original source documents are preserved in this folder and labeled by provenance/status.

## Start here

1. [Project overview](01_PROJECT_OVERVIEW.md)
2. [Owner decisions and fixed constraints](02_OWNER_DECISIONS.md)
3. [Current work status](10_WORK_STATUS.md)
4. [Handoff / next safe action](13_HANDOFF.md)
5. [Source document register](14_SOURCE_DOCUMENT_REGISTER.md)

## Canonical project documents

| Area | Entry |
|---|---|
| Core architecture and work order | [Core documents](03_CORE/README.md) |
| Browser roadmap and engine architecture | [Browser documents](04_BROWSER/README.md) — current audit snapshot: [B0–B5 plan](04_BROWSER/BROWSER_PLAN_AUDIT_20261212.md), [engine architecture](04_BROWSER/ENGINE_ARCHITECTURE_AUDIT_20261212.md), [Engine Research](04_BROWSER/ENGINE_RESEARCH.md), [Source Reuse Manifest](04_BROWSER/SOURCE_REUSE_MANIFEST.md) |
| Firefox research and source reuse | [Research and source audit](04_BROWSER/README.md) |
| Downloader architecture and specifications | [Downloader documents](05_DOWNLOADER/README.md), including recovered branch research and phase acceptance records |
| Player and Offline | [Player / Offline documents](06_PLAYER_OFFLINE/README.md), including recovered Phase 2 branch records |
| Product UI / UX | [UI / UX documents](07_PRODUCT_UI/README.md), including homepage research and technical specification |
| Release, update, privacy and security constraints | [Release and security documents](08_RELEASE_SECURITY/README.md) |
| Phase requirements and legacy records | [History and archive](90_ARCHIVE/README.md), including recovered branch-specific reference documents and revision snapshots |

## Evidence and governance

- [Test and CI evidence register](11_TEST_CI_EVIDENCE.md)
- [Change history for this documentation hub](12_CHANGE_HISTORY.md)
- [Source document register and provenance](14_SOURCE_DOCUMENT_REGISTER.md)

## Status labels

- **CURRENT** — latest intended working document for its area; still subject to its approval gates.
- **APPROVED** — explicit owner-approved decision or specification.
- **DRAFT / PENDING** — present in an open Draft PR or otherwise not accepted as final.
- **REFERENCE** — research or supporting material, not implementation authorization.
- **HISTORICAL** — retained to preserve context; not the current source of truth.
- **UNVERIFIED** — reported status/evidence not independently re-checked in this consolidation.

## Conflict resolution

1. Latest explicit owner decision.
2. Fixed constraints and approved Core contracts.
3. Current module plan and accepted architecture.
4. Source research and manifests.
5. Code / CI evidence, only for the exact commit and scope tested.
6. Historical plans and chat summaries.

When documents disagree, do not silently combine incompatible requirements. Record the conflict in the handoff and request an owner decision if it changes scope or fixed constraints.
