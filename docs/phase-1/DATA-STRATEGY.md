# RAIN Browser 1.0.0 — Data Strategy

**Document status:** Draft for CEO approval  
**Phase:** 1 — Product Requirements & Design  
**Target release:** 1.0.0  
**Source of authority:** RAIN Browser Master Development Plan v1.0.0  
**Related document:** [Product Requirements Document](./PRODUCT-REQUIREMENTS.md)

---

## 1. Purpose

This document records the data direction for the Greenfield RAIN Browser 1.0.0 application. It deliberately avoids further analysis of the previous application's internal data structures.

The new application will define its own data model, storage ownership and lifecycle through the approved Architecture Blueprint and Feature Module Specifications.

## 2. Owner direction

The owner has directed that the new application starts fresh. Legacy application data does not need to be migrated into RAIN 1.0.0.

This is a product-level no-migration direction. It is not an instruction to delete files, clear application data, reset the installed application, or change any release/signing configuration.

## 3. New application data principles

Subject to the later Architecture and Module approvals:

- Each new data category must have a documented owner and lifecycle.
- Data formats and schemas must be versioned where applicable.
- Features must access data through approved contracts and ownership boundaries.
- The application must handle missing, invalid, incomplete and inaccessible data truthfully.
- User-visible files must not be silently deleted.
- Data retention, deletion, backup and recovery behavior must be explicitly defined before implementation.
- Sensitive data must be protected according to the approved Privacy and Security requirements.

No database, preference store, filesystem layout, encryption mechanism or migration framework is selected by this document.

### 3.1 Shared Store Module

The owner has confirmed that RAIN will have a separate **Store Module** serving as the central storage facility for all RAIN application data and files. Approved Feature Modules will use Store's approved contracts to store and retrieve the data and files they are authorized to access.

Store access must differ by Feature Module. Each module receives only its individually approved access scope; access granted to one module must not automatically grant equivalent access to another module. The exact data/file scope and permitted operations for each module must be defined in the relevant specifications and approved before implementation.

Store is distinct from the Offline Library. Store is the central storage facility used by application modules; Offline Library is the user-facing feature for accessing eligible downloaded files and saved content.

This document establishes the product direction only. It does not decide whether central storage is implemented through one or multiple physical storage technologies, nor does it select the data model, schema, access-control mechanism, module permission matrix, retention, deletion, backup or recovery rules. Those decisions must be defined in the relevant Store specification and approved Architecture Blueprint before implementation. This direction does not authorize implementation during Phase 1.

## 4. Update-over compatibility boundary

The new application must be installable as an update over the existing installation. The following values and processes must remain compatible:

| Item | Requirement |
|---|---|
| Application ID | Preserve `com.rain.browser` |
| Android Keystore | Preserve and use the existing approved keystore |
| Signing Certificate | Preserve the existing signing certificate |
| Release Workflow | Keep the existing workflow unchanged unless separately approved |
| versionName | Target `1.0.0` |
| versionCode | Must be greater than the installed release's versionCode |
| Uninstall requirement | Must not be required for normal update installation |

These are package/release compatibility requirements. They do not require the new application to reuse the old application's internal implementation or data schema.

## 5. Install-over and data handling

- The 1.0.0 package must be validated for install-over compatibility at the designated release-candidate gate.
- No legacy data migration is required.
- This document does not authorize clearing app data or deleting any existing files.
- The implementation must not perform destructive cleanup merely because the new application starts with a fresh data model.
- Any future cleanup behavior, if considered necessary, requires a separate explicit CEO decision defining scope, timing, user disclosure and safeguards.
- User-visible files outside the application's private ownership must not be deleted or modified by an implicit reset.

## 6. Verification requirements

At the release-candidate gate, verify independently:

1. Application ID matches the required package identity.
2. APK signing certificate matches the existing approved signing identity.
3. The new versionCode is greater than the installed versionCode.
4. The candidate installs over the existing application without uninstalling it.
5. The new application starts and initializes its own data stores correctly.
6. No unauthorized data deletion or reset occurs.

This verification does not include a legacy data migration test because migration is not part of the approved fresh-start direction.

## 7. Decisions deferred to later specifications

The following are new-system design decisions and must be resolved only when their relevant specification is prepared:

- Data categories owned by each MVP Feature Module.
- Database and preference technology.
- Storage location and file ownership.
- Backup and recovery expectations for new data.
- Retention and deletion behavior.
- Data-at-rest protection and access control.
- Cross-feature data contracts.
- The Store's central ownership of all RAIN application data and files, with individually defined access scopes and permitted operations for each Feature Module.

## 8. Approval status

This document records the owner's fresh-start direction and the required update-over compatibility boundary. It remains a Phase 1 draft until included in the Product Approval package.

It does not authorize implementation, data cleanup, signing changes, release-workflow changes or publication.

---

**Current status:** Draft — awaiting Phase 1 Product Approval.  
**Implementation status:** Not authorized by this document.
