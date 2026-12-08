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

The owner has confirmed that the Store Module is the central storage facility for all RAIN application data and files, including files handled by the MVP capabilities. Feature Modules must access stored data and files only within their individually approved Store access scopes and permitted operations.

This is the product-level ownership direction. It does not mean every module receives unrestricted access to every stored item, and it does not select the physical storage technology or filesystem arrangement. The approved Architecture Blueprint and Store specification must define those technical details.

The Master Plan requires the policy to cover Internal, External and App-specific Storage. The following physical storage decisions remain open:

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
| Completed downloads | Retain until the user explicitly requests deletion; no automatic deletion for now. |
| Saved content | Retain until the user explicitly requests deletion; no automatic deletion for now. |
| Partial downloads from failed or cancelled downloads | Retain for up to 24 hours from the failure or cancellation, then automatically delete the incomplete file and its RAIN-managed temporary data. |
| Temporary files associated with a failed or cancelled download | Retain for up to 24 hours from the failure or cancellation, then automatically delete. |
| Cache | Automatically remove expired or no-longer-needed cache; when storage is low, prioritize cache cleanup and prefer cache that has been unused longer. Cache cleanup must not delete completed downloads or user-saved content. |
| Metadata for unavailable files | Retention behavior remains pending CEO / PM decision. |
| User-selected deletions | Delete the selected file and all Store-managed records and metadata associated with that file. |

**Current CEO decision:** Completed downloads and saved content must not be deleted automatically. They remain stored until the user explicitly requests deletion. This is the current policy and may be revised by a later CEO decision.

**Current CEO decision for incomplete downloads:** When a download fails or the user cancels it, retain its incomplete file and associated RAIN-managed temporary download data for up to 24 hours, measured from the failure or cancellation. After that period, automatically delete the incomplete file and its associated temporary download data. This 24-hour rule does not apply to completed downloads or saved content. Cleanup rules for temporary files unrelated to failed or cancelled downloads and unavailable-file metadata remain open.

**Manual deletion decision:** When the user explicitly deletes a file managed by RAIN, the application must remove the file and every RAIN-managed artifact associated with it, including Store records and metadata, Library entries, indexes, thumbnails, generated previews, cached copies, temporary copies and other derivatives. No recycle-bin entry, recoverable in-app copy, deletion-history record or orphaned reference may be retained.

The purpose is to release device storage and avoid retaining unnecessary data. Deletion applies to the selected RAIN-managed content and its associated artifacts only; it must not affect unrelated files or arbitrary user-owned files outside the approved RAIN-managed scope.

The implementation must remove all copies under RAIN's control. Android-managed storage behavior, flash-storage wear-leveling and copies exported or backed up outside RAIN may prevent a guarantee that every underlying physical storage block or external copy is immediately and forensically erased. The Architecture and Security specifications must define the strongest feasible deletion behavior and ensure RAIN does not retain a recoverable copy or deletion trace within its own managed data.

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

## 8. Fresh-start data boundary

The Offline Library is designed for new content created or made available under the approved 1.0.0 product behavior.

- No legacy file or metadata migration is required.
- The new application must not assume ownership of files merely because they are visible or accessible on the device.
- The application must not perform implicit cleanup or deletion of pre-existing user-visible files.
- New content formats, storage ownership and access rules must be defined in the Offline Module Specification and approved Architecture Blueprint.
- The Offline Library must validate availability and readability before presenting content as usable.

This policy does not require further inspection of the previous application's internal storage or file formats.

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
3. Automatic cleanup rules for temporary files unrelated to failed or cancelled downloads and unavailable-file metadata.
4. Deletion completeness, failure handling and consistency across the file and all RAIN-managed associated artifacts, with no in-app recovery copy or deletion-history record.
5. Handling of temporary files beyond the approved 24-hour retention period for failed or cancelled downloads.
6. Supported saved-content formats for MVP.
7. Access permissions and cross-feature handoff requirements.
8. Low-storage behavior and user-visible warnings.
9. Whether any new content requires encryption at rest.
10. Backup/recovery expectations for new Offline Library content.

The retention policy for completed downloads and saved content is decided for now: retain until explicit user deletion, with no automatic deletion. On explicit deletion, remove the selected file and all RAIN-managed associated artifacts, without retaining an in-app recovery copy or deletion-history record. Failed or cancelled incomplete downloads and their associated temporary download data are retained for up to 24 hours, then automatically deleted. Cache is cleaned automatically when expired or no longer needed, and prioritized for cleanup under low-storage conditions, starting with cache unused for longer; this cleanup must not delete completed downloads or user-saved content. A later CEO decision may revise this policy.

Legacy file compatibility and legacy data migration are not Offline Policy requirements for the Greenfield 1.0.0 application.

## 11. Approval status

This document is a Phase 1 draft. It does not authorize storage implementation, automatic cleanup, deletion, legacy file migration or changes to the existing installation.

The Offline Policy becomes binding only after CEO approval and alignment with the Data Strategy, Privacy/Security Specification and later Architecture Blueprint.

---

**Current status:** Draft — awaiting CEO / Project Manager review.  
**Implementation status:** Not authorized by this document.
