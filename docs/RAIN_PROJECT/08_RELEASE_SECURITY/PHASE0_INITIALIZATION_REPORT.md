# Phase 0 — Project Initialization Report

**Project:** RAIN Browser Greenfield Rewrite  
**Target:** 1.0.0  
**Base stated by Master Plan:** 0.1.9 (versionCode 10)  
**Audit date:** 2026-12-08  
**Repository:** `phukthaisongp1-collab/Rain`  
**Audited branch:** `main`  
**Audited commit:** `02e6596723cec1b04860e13c5f379bfb95915a46`  
**Status:** In Progress — read-only repository audit completed; device-side and signing-identity verification remain pending.

## 1. Purpose and scope

This report records the initial state before starting the Greenfield implementation. The audit is limited to repository metadata and tracked text/source files. No legacy source code was copied, moved, refactored, or used as the foundation of a new architecture.

The following were not changed:
- Application ID, Android Keystore, Signing Certificate and release configuration.
- Existing Release Workflow or GitHub Actions workflow definitions.
- Existing pull requests, tags, releases, source code, dependencies or build configuration.
- User data on any device.

## 2. Repository baseline

| Item | Observed value |
|---|---|
| Default branch | `main` |
| Main HEAD at audit start | `02e6596723cec1b04860e13c5f379bfb95915a46` |
| Project type in current tree | Existing Android application |
| Gradle modules included | `:app` only |
| Project root name | `Rain` |
| Master Plan | `docs/RAIN_BROWSER_MASTER_PLAN.md` |
| README | Points to the Master Plan |
| Legacy research Markdown on main | Removed in the preceding documentation replacement |
| Tracked project Markdown after cleanup | `README.md`, `docs/RAIN_BROWSER_MASTER_PLAN.md` |

The current source tree is still the legacy application. It is not yet the approved Hub-and-Spoke Greenfield project. This is expected at the start of Phase 0 and is not a reason to migrate or refactor legacy code.

## 3. Workflow and CI baseline

The following workflow files are present and reported as active by GitHub:

| Workflow | File | State |
|---|---|---|
| Android Build | `.github/workflows/android-build.yml` | Active |
| Android Signed Release Verification | `.github/workflows/android-release.yml` | Active |
| Phase 2 Build and Lint | `.github/workflows/phase2-build-lint.yml` | Active |

The Android Build workflow runs lint, debug build, unit tests and Android 16 instrumentation/smoke checks. It also checks KVM availability before emulator execution.

The signed-release workflow:
- Reads signing material from GitHub Actions secrets.
- Reconstructs a temporary keystore in the runner.
- Builds a signed release APK.
- Verifies the certificate fingerprint, application identity and version metadata.
- Publishes or updates a GitHub Release when the ref is a version tag beginning with `v`.

After the Phase 0 report updates, Android Build workflow run `48003710399` for commit `262309ca6d225f87c10f30b73dc42b9ead23bd15` completed successfully. The job `Lint, Unit Tests, Android 16 Instrumentation, and Debug APK` passed all recorded steps: lint/debug build, unit tests, KVM verification, Android 16 instrumentation and install-launch smoke tests, and diagnostics upload. This is CI/Emulator evidence only; it is not a physical-device update-over test or Greenfield build.

Recent workflow history also contains failed and cancelled runs named **Phase 4 Download Queue Verification** on feature branches. Their root causes have not been investigated as part of this Phase 0 repository-baseline check; no conclusion about production defects is drawn from those statuses.

## 4. Open pull requests and branch inventory

Open pull requests observed:
- PR #99 — `docs: add download repair roadmap, architecture and phase specs`
- PR #96 — `docs: add All Video Downloader reference research`

Both remain open and unmerged. They were not modified, closed or merged.

The repository contains numerous historical feature, fix, integration, phase and documentation branches. No branch cleanup was performed.

The branch listing reports `main` as not protected. The repository rulesets query returned no rulesets. A direct branch-protection detail request was not accessible to the connected integration, so the full protection configuration could not be independently inspected. This is a governance risk to address before implementation branches are used.

No permanent branching policy is established by this report. A protected-main/release branching strategy remains a decision item.

## 5. Initial release and version findings

The current `app/build.gradle.kts` declares:
- `applicationId = com.rain.browser`
- `versionCode = 10`
- `versionName = 0.1.9`
- `minSdk = 36`
- `targetSdk = 36`
- `compileSdk = 36`

The currently published GitHub Release discovered by the audit is `v0.1.6`, published on 2026-11-30, with an APK, checksum file and update metadata.

The Git tag inventory returned `v0.1.6` only. No `v0.1.9` GitHub Release or tag was found in the queried release/tag listings. This does **not** disprove the Master Plan's stated 0.1.9 base: the source build configuration currently declares 0.1.9 / versionCode 10. It does mean the exact installed 0.1.9 APK and its provenance still need to be confirmed before migration and update-compatibility acceptance.

## 6. Signing and update-compatibility findings

The release workflow contains the expected certificate SHA-256 fingerprint:

`d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`

The workflow requires these GitHub Actions secrets:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The app Gradle configuration consumes:
- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The keystore itself is not tracked in the repository; `.gitignore` excludes `*.jks`, `*.keystore` and `keystore.properties`.

Important distinction: the fingerprint in the workflow is an expected value enforced by CI. This repository audit did not access the secret values, reconstruct the keystore, inspect the installed phone APK or independently compare the actual signing certificate. Therefore the original keystore and signing identity are **not yet independently verified by this Phase 0 audit**.

## 7. Initial risk register

| ID | Risk / observation | Impact | Required follow-up |
|---|---|---|---|
| P0-R01 | Main branch reports unprotected; no rulesets were returned | Accidental changes to main/release branches may not be blocked | Define and approve branch protection and branching strategy |
| P0-R02 | Source declares 0.1.9 / code 10, but only v0.1.6 release/tag was found | Base APK provenance may be unclear | Confirm the exact installed 0.1.9 APK and its source commit |
| P0-R03 | Actual keystore and secret values were not inspected | Cannot yet prove update-over signing continuity | Verify only through an approved, controlled signing check; never expose secret values |
| P0-R04 | Data inventory is based on static source inspection | Actual user data, file counts and corruption states remain unknown | Perform a device-side inventory/dry run at the approved Acceptance stage |
| P0-R05 | Private Folder is listed in the Master Plan's legacy inventory, but the inspected source identifies a Private Browsing Activity, not a separate vault | Risk of conflating private browsing with private file storage | Determine whether a distinct Private Folder exists in the installed legacy app/data |
| P0-R06 | SharedPreferences use was not established from the inspected source files | Potential untracked preference store | Complete repository-wide source/config search and device inventory |
| P0-R07 | Existing main CI run was in progress during audit | Build state for the latest docs commit was not final | Record final run result separately |
| P0-R08 | Multiple old branches and open PRs remain | Legacy work may be mistaken for the Greenfield baseline | Keep legacy refs read-only; do not merge or delete without approval |

## 8. Phase 0 work completed

- Captured default branch and main commit.
- Enumerated the current tracked source tree and workflow files.
- Read the current Android application, Gradle, manifest and release workflow configuration.
- Read key persistence repositories and private browsing implementation.
- Recorded current release/tag and open PR state.
- Identified initial version, signing and branch-protection verification gaps.
- Preserved all existing workflows and application code.

## 9. Phase 0 completion and deferred verification

The six repository-side tasks defined by the Master Plan's Phase 0 have been completed:

- Repository state and existing Release Workflow were inspected and documented.
- Legacy 0.1.9 source/configuration was inventoried as a read-only reference.
- Application ID, version baseline, signing constraints and release-workflow expectations were recorded.
- Initial legacy data stores, database tables, files and WebView persistence boundaries were inventoried from source.
- Legacy feature areas, known constraints, prior user-reported update behavior and candidate edge cases were recorded.
- Project documentation and evidence are organized under `docs/phase-0/` and collected in PR #102.

The most recent observed Android Build run for the preceding Phase 0 PR commit (`48003710399`, commit `262309ca6d225f87c10f30b73dc42b9ead23bd15`) completed successfully, including lint, debug build, unit tests, KVM and Android 16 instrumentation/install-launch smoke checks. The final report-only commit (`71c4775c93ba281cf04f33b893c5176a4b77c905`) has no associated pull_request workflow run in the queried run list; CI success is therefore attributed only to commit `262309c`, not to the final report commit.

The following are **not blockers to the repository-side Phase 0 exit**, and must be handled at the appropriate later gate or with owner-provided evidence:

- Physical-device inventory of database row counts, file counts, storage contents and WebView data.
- Authoritative APK provenance and direct signer-certificate comparison.
- Real-device update-over and data-migration acceptance from 0.1.9 to the 1.0.0 candidate.
- Runtime-only feature behavior and full feature-parity acceptance, which must be converted into Phase 1 requirements and acceptance criteria.
- Final branch-protection policy: current repository observations are recorded as a governance risk; no protection settings were changed without an approved policy.

The owner-reported 0.1.8 → 0.1.9 install-over observation is documented in the Existing Release Constraint Report. It is not a substitute for the future 0.1.9 → 1.0.0 device acceptance.

## 10. Carry-forward requirements for later phases

The following preserved proposals must be carried into their corresponding planning gates; this report does not approve their implementation details:

- **Phase 1:** Decide the treatment of every legacy data category and record backward-compatibility/migration decisions. Include legacy feature parity and edge-case inventory in Product Requirements.
- **Phase 2:** Decide Core decomposition and ownership; define DI/registration and fallback/no-op behavior; establish security, permission and storage boundaries.
- **Phase 3:** Perform an early signed-APK compatibility check using the original signing identity, verify the certificate fingerprint and ensure the target versionCode is greater than 10. Split fast CI (build/lint/unit) from slower integration/instrumentation CI where approved. Automate module-removal/compile-isolation checks. Establish approved branch protections before implementation proceeds.
- **Phase 4:** Lock MVP scope and implementation order through an approved plan. The proposed sequence is Browser → Download → Player → Offline Library; Translate and TTS remain Post-MVP unless CEO changes the scope.
- **Phase 1 / Architecture:** Confirm target SDK, permission rationale, scoped-storage behavior and foreground-service requirements against the selected Android compatibility target.

## 11. Constraints

This Phase 0 report does not authorize:
- Reusing legacy implementation code as the Greenfield foundation.
- Changing Application ID, Keystore, Signing Certificate or Release Workflow.
- Merging existing PRs, deleting historical branches or publishing an Official APK.
- Resetting, deleting, migrating or modifying user data.
- Starting Feature implementation before the relevant specifications and approval gates.

**Phase 0 status: Completed — repository-side scope.** Device-side, signer-identity and future update/migration acceptance evidence is explicitly deferred to the appropriate later gates.
