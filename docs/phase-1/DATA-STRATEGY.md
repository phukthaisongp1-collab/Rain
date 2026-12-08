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

The owner has confirmed that RAIN 1.0.0 is a fresh start and that legacy application data does not need to be preserved. This direction applies to all legacy data categories identified in the Phase 0 inventory, not only Browser data.

The proposed product-level treatment is:

- **All legacy application data:** do not migrate into RAIN 1.0.0.
- This includes bookmarks, browsing history, browser settings, tab/session records, download records, downloaded-file references, media metadata and files, HLS packages, Saved Pages metadata and archives, resume positions, WebView-managed browsing state and private-browsing state.
- This does not decide which corresponding capabilities the new product will provide. New Browser, Download, Player and Offline Library features are defined by their own approved product and module specifications.
- This records a no-migration direction for the new application; it does not authorize immediate deletion or modification of data in the currently installed 0.1.9 application.
- The exact behavior of Android install-over when the same Application ID is retained must be verified at the designated acceptance gate. Not migrating legacy data is not the same as physically clearing the old app's private storage.

## 4. Legacy data inventory and proposed treatment

| Data category | Legacy evidence | Proposed 1.0.0 treatment | Decision status |
|---|---|---|---|
| Bookmarks and bookmark folders | SQLite tables `bookmarks`, `bookmark_folders` | Do not migrate legacy rows. New Browser feature scope is decided separately. | Owner direction recorded; included in proposed no-migration policy |
| Browsing History | SQLite table `history` | Do not migrate legacy rows. New Browser feature scope is decided separately. | Owner direction recorded; included in proposed no-migration policy |
| Resume / playback position | SQLite table `resume` | Do not migrate legacy data | Owner direction: fresh start |
| Browser settings | SQLite table `settings` | Do not migrate legacy values; new settings use the new product's approved defaults | Owner direction: fresh start |
| Video / media metadata | SQLite table `videos` | Do not migrate legacy metadata | Owner direction: fresh start |
| RAIN-managed video files | App-specific Movies/RAIN directory | Do not migrate legacy files into the new app | Owner direction: fresh start; no deletion authorization |
| HLS media packages | Managed video directory, `rain-hls-<recordId>` | Do not migrate legacy packages | Owner direction: fresh start; no deletion authorization |
| Legacy direct video files | Managed video directory, `rain-video-<recordId>.mp4` | Do not migrate legacy files | Owner direction: fresh start; no deletion authorization |
| Saved Pages metadata | SQLite table `saved_pages` | Do not migrate legacy metadata | Owner direction: fresh start |
| Saved Page archive files | `filesDir/saved_pages/<uuid>.mht` | Do not migrate legacy archives | Owner direction: fresh start; no deletion authorization |
| DownloadManager records | Android DownloadManager provider | Do not import legacy records into the new app | Owner direction: fresh start |
| Downloaded files | Android-managed download locations and URIs | Do not migrate or claim ownership of legacy downloads | Owner direction: fresh start; files remain outside this migration decision |
| Dismissed download IDs | SQLite table `dismissed_downloads` | Do not migrate legacy IDs | Owner direction: fresh start |
| Recently Closed tabs | SQLite table `recently_closed` | Do not migrate legacy records | Owner direction: fresh start |
| Tab session | SQLite table `tab_session` | Do not migrate legacy session records | Owner direction: fresh start |
| Tab Groups | SQLite table `tab_groups` | Do not migrate legacy records | Owner direction: fresh start |
| Normal WebView cookies/session | WebView-managed application data | Do not migrate legacy WebView state | Owner direction: fresh start |
| Normal WebView DOM storage/cache | WebView-managed application data | Do not migrate legacy WebView state | Owner direction: fresh start |
| Private Browsing state | Separate WebView data-directory suffix `rain_private` | Do not migrate legacy private-browsing state | Owner direction: fresh start |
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

The owner has provided the product direction that legacy data is not required in the Greenfield 1.0.0 application. The remaining CEO / PM review is to confirm this consolidated no-migration policy in the final Product Approval package and resolve the following operational boundaries:

- Confirm the user-facing behavior of install-over when the existing Application ID is retained and legacy private app storage may still exist.
- Decide whether any explicit cleanup of legacy app-private data is required, and if so, define its exact scope, timing, safeguards and user disclosure. No cleanup is authorized by this draft.
- Confirm treatment of legacy downloaded files stored outside app-private storage; the current direction is not to migrate or delete them.
- Determine whether the Phase 0 static inventory missed any additional persistent stores before final approval.
- Confirm whether any new 1.0.0 data category requires backup/recovery.

## 9. Approval status

This is a draft. It is not authorization to implement a migration, reset, deletion, storage schema or backup mechanism.

The Data Strategy becomes binding only after the CEO explicitly approves the per-category treatment and any required recovery exceptions. Until then, unresolved categories must not be changed by implementation.

---

**Current status:** Draft — awaiting CEO decisions and approval.  
**Implementation status:** Not authorized by this document.
