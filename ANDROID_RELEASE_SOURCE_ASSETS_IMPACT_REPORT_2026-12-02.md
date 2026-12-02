# RAIN Android Release — Corresponding-Source Assets Impact Report

**Date:** 2026-12-02  
**Status:** Design assessment only — no workflow implementation authorized by this document  
**Repository:** `phukthaisongp1-collab/Rain`  
**Reviewed baseline:** `main` at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`  
**Workflow:** `.github/workflows/android-release.yml`  
**Workflow blob SHA at review:** `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a`

> This is an engineering impact assessment, not legal advice or a finding that the current package is LGPL-compliant. The public-distribution gate recorded in `docs/THIRD_PARTY_LICENSES.md` remains OPEN.

## 1. Purpose

Assess how RAIN could provide the corresponding source, build materials, notices and relinking instructions required for the pinned Media3/FFmpeg audio dependency, while preserving the existing signed-APK build and release protections.

This report records the current workflow behavior, likely technical impact, risks, a low-impact implementation direction and decisions that must be approved before code changes.

## 2. Current Release workflow baseline

The reviewed workflow is a single workflow file and currently contains one job, `signed-release`.

| Area | Current behavior |
|---|---|
| Triggers | Push to `main` or `v*` tags when selected app/Gradle/workflow paths change; also `workflow_dispatch`. |
| Workflow permission | Top-level `contents: write`. |
| Signing secrets | Reads the four existing Android signing secrets; restores the existing keystore into runner temporary storage with restrictive file permissions. |
| Build | JDK 17, Android SDK 36/build-tools 36.0.0, then `clean testDebugUnitTest assembleRelease`. |
| Certificate guard | Verifies APK signature against the pinned certificate SHA-256 `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`. |
| App identity guard | Currently expects `com.rain.browser`, versionCode `8`, versionName `0.1.7`. |
| Tag-only preparation | On `refs/tags/v*`, prepares `rain-0.1.7.apk`, its SHA-256 file and `rain-update.json`; validates tag/version correspondence. |
| Tag-only publication | Creates or updates the GitHub Release and uploads the APK, checksum and update metadata. |
| CI artifact | Uploads the signed APK as `rain-signed-release-apk` with 14-day retention. |
| Cleanup | Removes the temporary keystore in an `always()` step. |

The current workflow is therefore not just a build script: it also signs, verifies, prepares update metadata and publishes a GitHub Release when a version tag is pushed. A future source-asset change must account for all of these behaviors.

## 3. Proposed source-asset deliverables

A future source companion package should be generated from the exact source/dependency identity used by the APK being distributed. Subject to legal review, the package is expected to contain:

1. Exact FFmpeg source revision and any patches.
2. Exact Media3 decoder/JNI wrapper source revision and any modifications.
3. FlowVid build recipe, workflow/configuration and pinned toolchain details.
4. RAIN source/build integration needed to replace the AAR and rebuild/relink the application.
5. Required license texts, copyright notices and attribution.
6. A machine-readable build manifest identifying app version, source commit, dependency release, source commits, AAR SHA-256, ABI list, decoder configuration and toolchain.
7. SHA-256 checksums for the source archive and manifest.
8. A user-facing build/relink guide, with a tested procedure and clear limitations.

The package must not contain signing secrets, the production keystore, passwords, tokens, user data, build caches or unrelated repository history. Source completeness and the exact legal sufficiency of the package require qualified review.

## 4. Expected impact

| Area | Expected impact | Control / mitigation |
|---|---|---|
| APK compilation | No change should be required to Gradle APK compilation or the APK output. | Keep source packaging separate from app build inputs. |
| APK signing | No intended change. | Do not add source steps to keystore restoration or signing commands; source packaging must not read signing secrets. |
| Signing identity | No intended change. | Preserve the pinned certificate check and compare its value before/after any future workflow PR. |
| Application identity/version | No intended change to app metadata. | Source manifest should read and record the APK version/commit; it must not edit Gradle version fields. |
| Release workflow | Additional source archive, manifest and checksum preparation/validation; potentially additional publication step(s). | Keep existing triggers and release conditions unless separately approved. Review the workflow diff line-by-line. |
| Release assets | Future GitHub Releases may include source/license assets alongside the APK/checksum/update metadata. | Use deterministic asset names and ensure source assets match the exact APK release. |
| Build duration | Longer due to source checkout, archive creation, validation and possibly native rebuild/reproduction. | Avoid rebuilding native libraries on every routine APK build unless required by the approved design; cache only non-sensitive build inputs. |
| Storage/bandwidth | Larger GitHub Release assets and additional downloads. | Measure archive size and verify GitHub asset limits before adoption. |
| Reliability | More steps can fail because of missing source, hash mismatch, archive errors or version mismatch. | Fail closed before public release publication if required source assets are incomplete or inconsistent. |
| Security | Source packaging introduces additional checkout/archive inputs and potentially another job/token permission. | Least privilege; no signing secrets; pin external source revisions; exclude credentials and generated private files. |
| Maintenance | Every dependency or app-source change may require updating the manifest/relink instructions. | Maintain an explicit dependency-to-app-version mapping and review checklist. |
| Legal review | Technical packaging alone does not establish LGPL compliance or patent clearance. | Qualified review of LGPL Section 6 route, notices/terms, source offer and codec patent obligations remains mandatory. |

## 5. Recommended low-impact design direction

The preferred direction for a future implementation is an additive source-companion preparation path that:

- Uses immutable source revisions and the exact AAR checksum already pinned by RAIN.
- Produces a deterministic source archive, manifest and checksum.
- Verifies that the source package identifies the same app version and source commit as the APK candidate.
- Makes source/license assets available from the same designated distribution location as the corresponding APK, if that is the approved and legally reviewed distribution route.
- Does not modify the APK bytes, signing inputs, signing secrets, application ID, version metadata or certificate pin.
- Does not publish an Official APK or GitHub Release merely because a source-preparation job succeeds.

**Publication must fail closed** when a required corresponding-source asset is absent, malformed, or does not match the APK candidate. The precise job/step arrangement must be designed against the current single-job workflow. If a separate job is chosen, the release-publication step must not run until both APK verification and source-package verification have succeeded. Do not create a partially published Release that exposes an APK without its required companion materials.

The smallest viable workflow structure is not yet approved. A same-job pre-publication source step may minimize workflow restructuring; a separate job can improve isolation but may require separating build/verification from publication. Select only after the detailed workflow specification is approved.

## 6. Decisions required before implementation

The following items remain open and must be settled in a separate implementation specification:

1. **Release scope:** Should source assets be attached only to tag-triggered Official Releases, or also to manually generated signed APK artifacts?
2. **Failure policy:** The recommended policy is to block public Release publication if source preparation or validation fails. Confirm this policy before implementation.
3. **Source packaging method:** Download immutable upstream source archives, checkout pinned repositories, or build a consolidated source bundle in CI.
4. **Source offer location:** Confirm the exact same-location distribution arrangement and retention policy after legal review.
5. **Asset naming/schema:** Approve stable archive, manifest and checksum names and the required manifest fields.
6. **Reproducibility:** Decide whether CI must reproduce the upstream AAR byte-for-byte, or whether pinned source/build instructions plus provenance and hash evidence are the accepted engineering target. A hash of a downloaded AAR alone is not a source rebuild.
7. **Validation responsibility:** Define who reviews LGPL Section 6, notice/terms prominence and codec patent obligations before any public distribution.

No unresolved item above is silently decided by this impact report.

## 7. Protected invariants

Any future implementation must preserve:

- Original Android Keystore and its secret values.
- Original Signing Certificate and pinned certificate SHA-256.
- Application ID `com.rain.browser`.
- Existing app version metadata unless a separately approved version task requires a change.
- APK build and signing commands, signing-secret names and cleanup behavior.
- Existing workflow triggers and tag-only Release publication condition unless separately approved.
- Existing signed APK artifact behavior and retention unless separately approved.
- No direct commits to `main`; use a branch and PR.
- No PR merge without explicit owner approval.
- No Official APK/GitHub Release publication without separate explicit owner approval.

## 8. Verification required for a future workflow PR

Before merging any implementation, compare the before/after workflow and verify:

- Signing secrets and keystore handling are unchanged and never exposed to source-packaging steps.
- Certificate SHA-256 verification remains byte-for-byte equivalent.
- Application ID/version validation remains intact.
- APK output name, checksum generation and update metadata remain correct.
- Tag/version correspondence remains enforced.
- Source manifest points to the exact app commit, dependency release, AAR checksum and source revisions.
- Source archive contains required corresponding source and notices, and excludes secrets/private data.
- Source archive and manifest checksums validate.
- A failed/missing source package prevents public Release publication.
- Non-tag/manual workflow behavior remains as approved.
- Rollback can remove the additive source path without altering APK build/signing behavior.

## 9. Current decision/status

- **This report:** prepared as documentation only.
- **Release workflow implementation:** not started and not authorized by this report.
- **Release workflow baseline:** unchanged at blob SHA `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a` on reviewed `main`.
- **Public distribution gate:** OPEN pending corresponding-source/relinking, same-location source offer, notices/terms review and codec-patent review.
- **Official APK/GitHub Release:** not authorized by this work.
- **Next step:** review this impact report and rollback plan, then approve a separate detailed implementation specification before any workflow edits.



## 10. 0.1.8 version-alignment addendum — 2026-12-02

This addendum supersedes the version metadata values in Section 2 for the current main branch; the original impact report baseline and its legal assessment remain historical and unchanged.

- PR #89 aligned `app/build.gradle.kts` and the existing `.github/workflows/android-release.yml` version literals to versionName `0.1.8` and versionCode `9`.
- Main merge commit: `22d0193dd00747a05a598d8a4d5aeb258882613f`.
- No Keystore, Signing Certificate, certificate pin, application ID, workflow trigger, job/step structure, signing secret, build command, artifact retention or tag-only publication condition was intentionally changed.
- The owner has established a standing authorization rule: a direct request to prepare the app for download/update authorizes all necessary, related preparation through signed APK artifact delivery and update acceptance. This does not authorize bypassing public-distribution compliance gates.
- A signed workflow artifact can be delivered for manual update testing without creating a GitHub Release. The current in-app updater still discovers only a published GitHub Latest Release and its `rain-update.json`; artifact-only delivery does not make the candidate available to the in-app updater.
- Public distribution remains blocked until the corresponding-source/relinking, notices/terms and codec-patent review is resolved and documented. Do not treat the owner's preparation authorization as legal clearance.
- At addendum time, Android Build #1312 (run `46743211791`) and Signed Release Verification (run `46743211735`) were still in progress. Record their final outcomes in the current handoff/tracker before delivery.
