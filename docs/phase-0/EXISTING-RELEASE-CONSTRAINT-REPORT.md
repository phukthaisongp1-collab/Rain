# Existing Release Constraint Report — RAIN Browser

**Audit date:** 2026-12-08  
**Audited branch:** `main`  
**Audited commit:** `02e6596723cec1b04860e13c5f379bfb95915a46`  
**Status:** Static workflow/configuration review; actual key material and installed APK certificate not inspected.

## 1. Non-negotiable compatibility target

The Master Development Plan requires RAIN Browser 1.0.0 to update over the existing 0.1.9 installation without requiring uninstall or clearing app data.

| Item | Current source / plan baseline | Greenfield target |
|---|---|---|
| Application ID | `com.rain.browser` | Must remain identical |
| Signing identity | Existing release certificate fingerprint is pinned in CI | Must remain identical |
| Keystore | Stored outside tracked source and provided to CI via secrets | Must use the original keystore |
| versionName | `0.1.9` | `1.0.0` |
| versionCode | `10` | Greater than 10 |
| Uninstall | Not a required step | Must not be required |
| Clear app data | Not a required step | Must not be required |
| Release workflow | `.github/workflows/android-release.yml` | Preserve unless CEO explicitly approves a change |

## 2. Current Gradle identity

The current `app/build.gradle.kts` declares:
- namespace: `com.rain.browser`
- applicationId: `com.rain.browser`
- versionCode: `10`
- versionName: `0.1.9`

The release workflow independently checks these same values before preparing a release. It currently expects versionCode 10 and versionName 0.1.9; a future 1.0.0 release will require a planned and approved update to the version assertions at the appropriate time. This report does not authorize making that change now.

## 3. Signing workflow

The existing `android-release.yml` workflow:
1. Checks that the four required signing secrets are present.
2. Decodes `ANDROID_KEYSTORE_BASE64` into a temporary runner file.
3. Validates the configured alias using `keytool`.
4. Builds the release APK using Gradle environment variables.
5. Runs `apksigner verify --verbose --print-certs`.
6. Compares the APK signer certificate SHA-256 with the fixed expected fingerprint:
   `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`.
7. Verifies applicationId, versionCode and versionName using `aapt`.
8. For a version tag, prepares APK/checksum/update metadata and publishes or updates a GitHub Release.

Secret names used by the workflow:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The workflow's Gradle environment contract uses:
- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

No secret values or keystore bytes were accessed or exposed during Phase 0.

## 4. Release and tag observations

- GitHub Release `v0.1.6` exists and has `rain-0.1.6.apk`, a SHA-256 file and `rain-update.json`.
- The queried tag list returned `v0.1.6`.
- No `v0.1.9` Release or tag was found in those queried listings.
- Current Gradle source and release workflow are configured for 0.1.9 / versionCode 10.

The 0.1.6 public release and 0.1.9 source configuration are different evidence types. The actual APK installed on the owner's phone must be inspected or otherwise authoritatively confirmed before the update-over test.

## 5. Release workflow triggers and protection

The current signed-release workflow is active. It is configured for:
- Push to `main` when specified app/build/Gradle/release-workflow paths change.
- Push of tags matching `v*`.
- Manual `workflow_dispatch`.

It has write permission to repository contents because its tag-triggered job can publish GitHub Release assets. This is part of the existing workflow and was not changed.

The main branch listing reports `protected=false`; the rulesets query returned an empty list. The detailed branch-protection endpoint was inaccessible to the connected integration. A main/release protection strategy is therefore an unresolved governance requirement, not something this audit silently changes.

## 6. Owner-reported physical-device update observation

On 2026-12-08, the owner provided an App Info screenshot showing RAIN Browser version `0.1.9` and confirmed that this installation had been updated from `0.1.8` by installing over the existing app, without uninstalling first.

The owner further confirmed that the app and its existing user-facing data remained normal after that update, including bookmarks, browsing history, settings, previously downloaded files and Saved Pages. The owner summarized the overall result as everything functioning normally.

**Evidence classification:** Owner-reported physical-device observation for the update path `0.1.8 → 0.1.9`. This is useful continuity evidence for the legacy release path, but it is not an independently instrumented test report. It does not verify the installed APK's signing-certificate fingerprint, prove the contents of the GitHub signing secrets, or establish compatibility of the future `0.1.9 → 1.0.0` Greenfield update.

No device data was accessed or modified by this audit.

## 7. Required early compatibility checks

At the approved Phase 3 / Foundation checkpoint, before broad feature implementation:
1. Build a minimal APK with the original Application ID and the original signing identity.
2. Verify the APK signer certificate SHA-256 against the known original certificate fingerprint.
3. Verify versionCode is strictly greater than 10 and versionName is set to the approved target.
4. Verify package identity and signing continuity without uninstalling or clearing data on the user's phone.
5. Keep the real-device update-over and data-continuity acceptance test for the approved Candidate stage.
6. Preserve the original release workflow unless the CEO explicitly approves a change.

The early check is a build/signing compatibility gate. It does not replace the later real-device update and migration acceptance tests.

## 8. Explicit limitations of this report

This report does not prove:
- That the current GitHub Actions secrets still contain the original keystore.
- That the configured alias still resolves to the original signing certificate.
- That the 0.1.9 APK installed on the owner's phone has the expected signer.
- That the 0.1.9 APK can be retrieved from a published release.
- That update-over and user-data continuity work on the physical device for the future 1.0.0 build.

Those items require controlled verification at the appropriate phase. Do not request or publish keystore passwords, private key material, cookies or other secrets in repository documents.
