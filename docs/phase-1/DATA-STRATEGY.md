# RAIN Browser 1.0.0 — Data Strategy

**Document status:** Draft for CEO approval  
**Phase:** 1 — Product Requirements & Design  
**Target release:** 1.0.0  
**Source of authority:** Approved RAIN Browser Master Development Plan v1.0.0  
**Evidence source:** Phase 0 Initial Legacy Data Inventory  
**Related document:** [Product Requirements Document](./PRODUCT-REQUIREMENTS.md)

---

## 1. Purpose

This document records the data categories identified in the legacy RAIN Browser 0.1.9 application and defines the proposed data treatment for the Greenfield Rewrite.

The new application is being developed from a clean implementation. Legacy source code and legacy data structures are references for discovery only; they are not automatically the design or implementation baseline for 1.0.0.

This document does not authorize any action against the currently installed application, its files, databases, cookies, signing material or release configuration. It is a product/data decision draft and requires CEO approval before implementation.

## 2. Governing requirements

1. The 1.0.0 application must retain the required Application ID and signing continuity so it can be installed over the existing 0.1.9 application without uninstalling it.
2. Package install-over compatibility and continuity of individual legacy data categories are separate concerns.
3. No legacy data category will be migrated merely because it exists in the old application.
4. Data must not be copied, reset, deleted, overwritten or migrated by implementation until the relevant treatment is explicitly approved.
5. Any future migration/reset process must be documented, testable, safe against interruption and repeat execution, and covered by backup/recovery or an explicitly approved no-recovery decision.
6. Sensitive data such as cookies, authorization state and private-browsing data must not be included in repository reports or exposed during inventory.

## 3. Owner direction recorded

The owner has stated that the project is a fresh start and that old data does not need to be preserved for the Browser work discussed so far. The owner specifically confirmed that legacy Bookmarks and Browsing History data may be discarded rather than carried into the new product.

This direction is recorded narrowly as follows:

- **Legacy Bookmarks data:** approved in principle not to migrate to 1.0.0.
- **Legacy Browsing History data:** approved in principle not to migrate to 1.0.0.
- This does not decide whether the new Browser Module will provide bookmark or history features. Those are separate product/module-scope decisions.
- This document does not perform or authorize immediate deletion from the currently installed 0.1.9 application.
- The treatment of every other legacy data category remains pending explicit decision.

## 4. Legacy data inventory and proposed treatment

| Data category | Legacy evidence | Proposed 1.0.0 treatment | Decision status |
|---|---|---|---|
| Bookmarks and bookmark folders | SQLite tables `bookmarks`, `bookmark_folders` | Do not migrate legacy rows. New Browser feature scope is decided separately. | Owner direction recorded; approval to be included in final Data Strategy |
| Browsing History | SQLite table `history` | Do not migrate legacy rows. New Browser feature scope is decided separately. | Owner direction recorded; approval to be included in final Data Strategy |
| Resume / playback position | SQLite table `resume` | Undecided | CEO decision required |
| Browser settings | SQLite table `settings` | Undecided; do not assume old values or defaults should be imported | CEO decision required |
| Video / media metadata | SQLite table `videos` | Undecided | CEO decision required |
| RAIN-managed video files | App-specific Movies/RAIN directory | Undecided; file retention and ownership need a separate decision | CEO decision required |
| HLS media packages | Managed video directory, `rain-hls-<recordId>` | Undecided | CEO decision required |
| Legacy direct video files | Managed video directory, `rain-video-<recordId>.mp4` | Undecided | CEO decision required |
| Saved Pages metadata | SQLite table `saved_pages` | Undecided | CEO decision required |
| Saved Page archive files | `filesDir/saved_pages/<uuid>.mht` | Undecided; metadata and archive files must be considered together | CEO decision required |
| DownloadManager records | Android DownloadManager provider | Undecided | CEO decision required |
| Downloaded files | Android-managed download locations and URIs | Undecided; do not delete or assume ownership | CEO decision required |
| Dismissed download IDs | SQLite table `dismissed_downloads` | Undecided | CEO decision required |
| Recently Closed tabs | SQLite table `recently_closed` | Undecided; Browser feature scope is separate | CEO decision required |
| Tab session | SQLite table `tab_session` | Undecided; Browser feature scope is separate | CEO decision required |
| Tab Groups | SQLite table `tab_groups` | Undecided; Browser feature scope is separate | CEO decision required |
| Normal WebView cookies/session | WebView-managed application data | Undecided; no copying across origins or into private state | CEO decision required |
| Normal WebView DOM storage/cache | WebView-managed application data | Undecided | CEO decision required |
| Private Browsing state | Separate WebView data-directory suffix `rain_private` | Do not merge with normal browsing state; final reset/cleanup treatment requires decision | CEO decision required |
| Private Folder / vault | Not verified by Phase 0 source inventory | Do not assume it exists; investigate only if required | Unverified |
| Other app-private files/preferences | Not fully established by static inventory | Undecided pending approved inventory | CEO decision required |

A proposed treatment of “do not migrate” does not by itself mean the old installation's data should be erased immediately. Any destructive operation must be part of an approved and tested release/update procedure.

## 5. Data strategy principles for the new application

Subject to approval:

- The new application should own and document its own data stores and data lifecycle.
- New data must use versioned formats and explicit ownership boundaries.
- Each Feature Module must access shared files/data through approved contracts rather than depending on another Feature Module's private storage implementation.
- File metadata must not be treated as proof that a referenced file exists or is readable.
- Missing, incomplete, moved and corrupted files must be represented as unavailable or invalid, not as successful content.
- Deletion must distinguish app-managed data from user-owned or externally managed files.
- Sensitive browsing state must be isolated according to the approved Privacy and Security Specification.

Technical choices such as database engine/schema, storage APIs, encryption, backup format, migration framework and module-level storage ownership are deferred to the relevant approval gates. This document does not select them.

## 6. Update compatibility versus data continuity

The following requirements must be verified independently:

| Concern | Required outcome |
|---|---|
| Package identity | Keep `Application ID=com.rain.browser`. |
| Signing continuity | Use the original approved signing identity; do not replace the existing keystore or signing certificate. |
| Install-over | 1.0.0 Candidate can update over installed 0.1.9 without uninstalling the app. |
| Legacy data treatment | Follow the approved per-category decisions in this document. |
| New data integrity | New 1.0.0 data remains valid across ordinary app restarts and supported updates. |

A successful install-over test does not prove that legacy data was retained. A decision not to migrate a legacy category does not authorize changing the Application ID, signing identity or release workflow.

## 7. Required verification before release

The approved data treatment must be verified at the appropriate acceptance gate:

1. Confirm package identity and signing certificate continuity without exposing signing secrets.
2. Install the 1.0.0 Candidate over the existing 0.1.9 installation without uninstalling.
3. Verify each category according to its approved treatment: retained, migrated, reset/deprecated or intentionally unavailable.
4. Verify new application data creation, read/write behavior and persistence across restart.
5. Verify missing, corrupt, incomplete and interrupted data cases.
6. Verify that any approved reset affects only the intended data category and does not unintentionally delete unrelated files or state.
7. Verify repeat execution does not duplicate, corrupt or unexpectedly reset data.
8. Keep device-side evidence separate from repository-side documentation status.

## 8. Decisions still required

Before this Data Strategy can be approved, CEO / PM must resolve:

- Treatment of Resume / playback position.
- Treatment of Browser settings.
- Treatment of video metadata, managed media files and HLS packages.
- Treatment of Saved Pages metadata and archive files.
- Treatment of DownloadManager records and downloaded files.
- Treatment of recently closed tabs, tab sessions and tab groups.
- Treatment of normal WebView cookies, DOM storage and cache.
- Treatment and cleanup guarantees for private browsing state.
- Whether any additional legacy data stores exist beyond the Phase 0 static inventory.
- Whether a backup/recovery mechanism is required for any category that is retained or migrated.

## 9. Approval status

This is a draft. It is not authorization to implement a migration, reset, deletion, storage schema or backup mechanism.

The Data Strategy becomes binding only after the CEO explicitly approves the per-category treatment and any required recovery exceptions. Until then, unresolved categories must not be changed by implementation.

---

**Current status:** Draft — awaiting CEO decisions and approval.  
**Implementation status:** Not authorized by this document.
