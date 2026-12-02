# RAIN Android Release — Corresponding-Source Assets Rollback Plan

**Date:** 2026-12-02  
**Status:** Planned rollback procedure — no Release workflow change has been made  
**Baseline workflow:** `.github/workflows/android-release.yml`  
**Baseline workflow blob SHA:** `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a`  
**Reviewed main commit:** `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`

> This plan applies only to a future, separately approved corresponding-source workflow change. It is not permission to edit, merge, or publish a Release.

## 1. Rollback goals

If a future source-asset workflow change causes build, signing, verification or publication problems:

1. Restore the previously approved APK build/signing/release behavior.
2. Preserve the original Android Keystore and Signing Certificate.
3. Avoid changing application ID or app version metadata as a rollback workaround.
4. Prevent publication of an incomplete or mismatched APK/source asset set.
5. Preserve logs and artifacts needed to investigate the failure.
6. Do not uninstall the owner's app, clear app data or overwrite an installed build.

## 2. Rollback triggers

Start the rollback assessment if any of the following occurs:

- APK build or signature verification fails after the source-asset change.
- The pinned certificate SHA-256 or application identity check changes unexpectedly.
- The source archive is missing, corrupt, incomplete or has a checksum mismatch.
- The manifest does not match the APK version, app commit, AAR hash, source revisions or ABI configuration.
- A source-packaging step accesses signing secrets or includes credentials/private data.
- A failed source step does not prevent public Release publication.
- Existing manual workflow behavior or the 14-day signed APK artifact behavior regresses.
- A GitHub Release is created or updated with an incomplete/mismatched asset set.

## 3. Immediate containment

1. Stop creating new version tags and do not dispatch the production Release workflow while investigating.
2. Do not retry a tag-triggered publication until the cause is understood.
3. If a Release was partially published, treat it as a distribution incident: pause further distribution and have the owner decide whether to mark it as a draft, remove incorrect assets or otherwise correct it. Do not silently delete or replace published assets.
4. Preserve the workflow run URL, commit SHA, job logs, source archive, manifest, checksums and any APK checksum for audit.
5. Do not download, print, copy or expose signing secrets or the production keystore during diagnosis.
6. Notify the owner with the exact affected tag, commit, workflow run, asset names and verified state.

## 4. Code rollback procedure (only after separate approval)

If the source-asset implementation is merged and must be reverted:

1. Identify the exact merge commit/PR that introduced only the source-companion workflow changes.
2. Confirm the current `main` head and check whether later workflow edits depend on that change.
3. Create a dedicated rollback branch from the current `main`; never commit directly to `main`.
4. Revert only the additive source packaging, source validation and source-asset publication changes.
5. Preserve the pre-existing APK build, signing, certificate verification, app identity/version verification, tag condition, APK checksum/update metadata, artifact upload and keystore cleanup.
6. If the original implementation split a job or moved the publication step, restore the previous control flow without changing the APK signing configuration.
7. Add a PR that shows the minimal workflow diff and explicitly lists every protected invariant.
8. Run the approved non-production verification on the rollback PR. Do not push a version tag or publish an Official APK/GitHub Release as a rollback test.
9. Merge only after explicit owner approval.

If the source-asset change has not been merged, close or revise its PR instead of reverting unrelated commits on `main`.

## 5. Release asset recovery

For an already-created Release:

- Compare the Release assets against the exact APK and source manifest for that tag.
- If the APK is valid but source assets are missing/mismatched, do not describe the Release as complete or compliant. Pause distribution and obtain qualified review.
- If source assets are valid but the APK is invalid, pause distribution and follow the existing owner-approved APK correction/republication procedure; do not change signing identity.
- Any asset replacement/removal or Release draft/publication state change requires explicit owner authorization.
- Keep the original run logs and checksums so the incident remains auditable.

## 6. Rollback validation checklist

- [ ] Current workflow matches the intended pre-change APK build/signing behavior.
- [ ] Original signing-secret names and keystore restore/cleanup behavior are preserved.
- [ ] Pinned Signing Certificate SHA-256 check is unchanged.
- [ ] Application ID and version checks are unchanged.
- [ ] APK build command and APK artifact upload behavior are restored.
- [ ] Tag-only Release condition is restored.
- [ ] APK filename, checksum and updater metadata generation are restored.
- [ ] No source-packaging step can publish or alter an APK.
- [ ] No production tag or Official Release was created during rollback testing.
- [ ] Owner reviewed the rollback PR and explicitly approved its merge.

## 7. Protected materials and actions

Never include the following in a rollback commit, issue, log excerpt or artifact:

- Android Keystore file or base64 content.
- Keystore, alias or key passwords.
- GitHub Actions secret values or tokens.
- Private user data or unrelated build outputs.

Do not regenerate or replace the Keystore, change the Signing Certificate, change `com.rain.browser`, uninstall the installed app, clear its data, or bypass signature verification to make a build install.

## 8. Current status

- No Release workflow code has been modified by this work.
- No rollback has been executed because there is no workflow change to roll back.
- The baseline remains `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a` on reviewed `main`.
- This document records the planned response for a future, separately approved implementation.
