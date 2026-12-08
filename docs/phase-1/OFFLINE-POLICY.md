# RAIN Browser 1.0.0 — Offline Policy

**Document status:** Draft for CEO / Project Manager review  
**Phase:** 1 — Product Requirements & Design  
**Target release:** 1.0.0  
**Source of authority:** Approved RAIN Browser Master Development Plan v1.0.0  
**Related documents:** [Product Requirements](./PRODUCT-REQUIREMENTS.md), [MVP Acceptance Criteria](./MVP-ACCEPTANCE-CRITERIA.md), [Data Strategy](./DATA-STRATEGY.md)

---

## 1. Purpose

This policy defines the product-level offline scope and the decisions required for storage, access, retention, cleanup and offline data handling in RAIN Browser 1.0.0.

It does not select a storage API, database, filesystem layout, download implementation or module architecture. Those technical decisions belong to the approved Architecture Blueprint and relevant Module Specifications.

## 2. Approved MVP offline scope

The Master Plan defines the following MVP offline outcomes:

1. Access files that have been downloaded and are locally available.
2. Access saved content only in formats explicitly approved for 1.0.0.
3. Use eligible local files/content without an active internet connection.

The following are not part of the MVP unless separately approved:

- Full Page Archive as a generalized offline-web feature.
- PWA-like offline behavior.
- Service Worker support as an offline capability.
- Reconstructing or serving arbitrary websites offline.
- Any additional offline capability not approved through project governance.

The Offline Library is a user-facing capability for eligible local content. It is not a promise that every website, download or saved page will work offline.

## 3. Core offline behavior

| ID | Policy requirement | Required product behavior |
|---|---|---|
| OFF-P-001 | Local availability | Fully stored and eligible content remains accessible when the network is unavailable. |
| OFF-P-002 | Network-dependent operation | An operation requiring a network must report that connectivity is unavailable instead of implying it succeeded. |
| OFF-P-003 | Partial content | Incomplete downloads or partially stored content must not be presented as fully available offline. |
| OFF-P-004 | Missing content | Missing or moved files must be shown as unavailable and must not cause a crash. |
| OFF-P-005 | Corrupt content | Content that fails integrity or format validation must not be represented as usable. |
| OFF-P-006 | Metadata accuracy | The Library must distinguish stored metadata from verified file availability. |
| OFF-P-007 | Access control | Local content is accessible only through the approved Android permissions and application access rules. |
| OFF-P-008 | Cross-feature access | Download, Player and Offline Library exchange file availability and access through approved contracts. |

## 4. Storage policy decisions

The Master Plan requires the policy to cover Internal, External and App-specific Storage. No location is selected by this draft.

| Storage area | Policy questions requiring resolution |
|---|---|
| Internal app storage | Which content, metadata and temporary files may be stored privately by the app? |
| App-specific external storage | Which downloaded or media files may use app-specific external directories, and what happens when storage is unavailable? |
| Shared / user-visible storage | Which files, if any, should be user-visible outside RAIN, and what Android access mechanism is permitted? |
| Temporary storage | Where are partial downloads and temporary playback files held, and how are they cleaned after failure or cancellation? |

Storage ownership must be explicit. The app must not assume ownership of arbitrary user files merely because it can read them.

## 5. Storage quota and low-storage behavior

The following decisions are pending:

- Whether the app enforces a total offline-storage quota.
- Whether quotas apply globally or separately to downloads, saved content and temporary files.
- Whether users can view storage usage.
- How the app responds when the device is low on storage.
- Whether a download may be rejected before starting when available space is insufficient.
- How temporary and partial files are accounted for.

Required behavior once approved:

- Do not silently delete user content to make room.
- Do not report a download as complete until the final file is available and validated according to the approved policy.
- Report insufficient storage and other write failures clearly.
- Preserve unrelated files when cleaning a failed or cancelled operation.

No numeric quota or automatic storage threshold is selected in this draft.

## 6. Retention and cleanup

The policy must define the following independently:

| Content type | Retention decision |
|---|---|
| Completed downloads | Pending CEO / PM decision |
| Saved content | Pending CEO / PM decision |
| Partial downloads | Pending CEO / PM decision |
| Temporary files and caches | Pending CEO / PM decision |
| Metadata for unavailable files | Pending CEO / PM decision |
| User-selected deletions | Must follow an explicit user action and the approved deletion scope |

Automatic cleanup must never delete completed user content unless the retention policy has been explicitly approved and the user-facing behavior is clear.

Manual deletion must clearly identify whether the action deletes:
- Only the Library entry / metadata.
- The app-managed file as well.
- A file that is user-owned or stored outside app-specific storage.

These outcomes must not be conflated.

## 7. File access and cross-feature policy

The final contracts must define:

- File identity and stable reference.
- File availability states (for example: available, partial, missing, inaccessible, invalid).
- Display metadata and MIME type.
- Read/write permission boundaries.
- Whether the receiving feature receives a URI, stream or another approved access handle.
- Download-complete notification/event behavior.
- Player handoff behavior for completed versus partial files.
- Error reporting and revocation/expiry of access grants.

A Feature Module must not directly access another Feature Module's private database or implementation-specific storage. Cross-feature access must follow the approved contracts.

## 8. Legacy file compatibility and offline data treatment

Phase 0 identified legacy Saved Page archives, RAIN-managed video files, HLS packages, DownloadManager records and associated metadata.

No legacy file is assumed compatible with the new application merely because it exists in the old installation.

The treatment of each legacy category must follow the approved [Data Strategy](./DATA-STRATEGY.md). In particular:

- Do not move, rename, delete, rewrite or migrate legacy files before the required approval.
- Do not treat a database record as proof that its referenced file exists.
- Do not treat an accessible file as proof that its metadata is correct.
- Any retained or migrated file must be validated for existence, readability, supported format and ownership.
- Metadata and the file it references must be reconciled as a unit where the product depends on both.

The owner has stated that legacy Bookmarks and Browsing History do not need to be carried forward. Those categories are not Offline Library files and are recorded separately in the Data Strategy.

## 9. Offline security and privacy

- Do not expose private browsing data as Offline Library content.
- Do not expose cookies, authorization tokens or session secrets in file metadata, logs or reports.
- Respect Android storage permissions and user-selected access grants.
- Do not silently copy content into a less-protected storage area.
- Any encryption-at-rest requirement must be defined in the approved Security & Privacy Specification.
- File sharing or opening in another application must use an approved, least-privilege access mechanism.

## 10. Open decisions required for approval

1. Approved storage location(s) for each MVP content category.
2. Whether a storage quota is required and its numeric limits.
3. Retention periods for completed downloads and saved content.
4. Automatic cleanup scope, trigger and user notification behavior.
5. Manual deletion semantics for metadata versus physical files.
6. Handling of partial downloads and temporary files.
7. Supported saved-content formats for MVP.
8. Legacy downloaded-file and saved-content compatibility treatment.
9. Access permissions and cross-feature handoff requirements.
10. Low-storage behavior and user-visible warnings.
11. Whether any content requires encryption at rest.
12. Backup/recovery expectations for retained offline content.

These decisions must be resolved before implementation of the affected storage or offline behavior.

## 11. Approval status

This document is a Phase 1 draft. It does not authorize storage implementation, automatic cleanup, deletion, legacy file migration or changes to the existing installation.

The Offline Policy becomes binding only after CEO approval and alignment with the Data Strategy, Privacy/Security Specification and later Architecture Blueprint.

---

**Current status:** Draft — awaiting CEO / Project Manager review.  
**Implementation status:** Not authorized by this document.
