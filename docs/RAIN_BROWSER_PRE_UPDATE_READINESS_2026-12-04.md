# RAIN Browser — Pre-update Readiness Report

- **Report date:** 2026-12-04
- **Repository:** [phukthaisongp1-collab/Rain](https://github.com/phukthaisongp1-collab/Rain)
- **Current main:** `f9491d79df3d462db8becd4bef59e9aa2004ca57`
- **Owner-confirmed installed app:** RAIN Browser 0.1.8 / versionCode 9
- **Next candidate target:** 0.1.9 / versionCode 10 (Gradle metadata prepared on PR #95 branch; exact-head CI and signed artifact verification pending)
- **applicationId:** `com.rain.browser`
- **Purpose:** Complete the approved GitHub/source/automated-verification work before preparing one consolidated update for the owner's phone.

## 1. Owner constraints and update policy

- Preserve the original Android Keystore and Signing Certificate; expected certificate SHA-256 remains `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`.
- Preserve `applicationId=com.rain.browser`, existing Release workflow structure, and all current security boundaries.
- Do not uninstall the installed app or clear app data.
- Auto Update development/testing remains paused. The current delivery route is a manually downloaded signed Actions artifact.
- Do not create/publish an Official APK or GitHub Release. The signed Actions artifact is a test/update candidate only.
- Do not modify version metadata until all pre-update work is complete and the final candidate is approved by the documented update process.
- Keep GitHub/CI progress separate from website and physical-device acceptance.

## 2. Live GitHub baseline

| Item | Verified state |
|---|---|
| `main` | `f9491d79df3d462db8becd4bef59e9aa2004ca57` |
| Open pull requests | PR #95 prepares the 0.1.9 / code 10 update candidate, synchronizing docs, approved workflow literals and Gradle version metadata |
| PR #93 | Merged to `main` at the current merge commit |
| PR #94 | Documentation plan/tracker merged at `851e97674e4bccccc3d42e260459a3a0ccd0f646` |
| Android Build | #1419 / run [47009008383](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47009008383) — success on exact main merge SHA |
| Signed Release Verification | #34 / run [47009008591](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47009008591) — success on exact main merge SHA |
| Signed artifact | `rain-signed-release-apk`, artifact ID `15672279538`, 7,208,752 bytes, expires 2026-12-17 |
| Signed APK identity | `com.rain.browser`, versionName `0.1.8`, versionCode `9` |
| Certificate check | CI verified expected SHA-256 `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592` |
| Official Release | No new Official Release for the 0.1.8/PR #93 candidate; the older v0.1.6 release remains the only published release |

**Important:** The signed artifact from run #34 is still 0.1.8 / code 9. It is not a higher-version update for the owner's installed 0.1.8 / code 9 and must not be presented as the next update. The CI certificate check confirms the workflow's pinned certificate; a direct comparison with the certificate of the installed phone app has not yet been recorded.

## 3. RAIN Player implementation audit — merged baseline

PR #93 integrates one sequential coordinator in the approved method order. Its current capability must be described honestly:

| # | Method | Integrated behavior | Limitation / acceptance still required |
|---:|---|---|---|
| 1 | HTML5 video | Active element/source detection, dynamic insertion and source mutation | Actual site attribution, source switching and device playback not yet accepted |
| 2 | HLS | Exact active-video HLS candidate goes through existing playlist validation and Media3 path | Redirect/playlist edge cases and actual playback need website/device evidence |
| 3 | Network observation | Bounded passive GET observations; main-frame requests excluded; candidate requires exact active-source/session correlation | WebView cannot reliably prove owning-element identity for arbitrary requests; retain fail-closed behavior |
| 4 | Request headers / Referer | HTTPS same-origin origin-root Referer only when the page/media origin is confirmed equal | Never forward cookies, Authorization, bearer tokens, signed credentials or cross-origin Referer |
| 5 | External players | Validated public direct-media fallback with explicit user consent and suspend/resume/cancel handling | External playback is not RAIN Player success; real chooser/return behavior still needs device evidence |
| 6 | Iframe | Read-only same-origin iframe discovery tied to exact active element/session | Cross-origin iframe access remains unsupported by design |
| 7 | Player adapters | RAIN-owned public API adapters for Video.js, JW Player, hls.js and Shaka | Not desktop browser extensions or arbitrary userscripts; DASH/DRM and ambiguous ownership remain unsupported |
| 8 | Blob / MSE | Exact GET fetch/XHR Blob-to-object-URL mapping with bounded tracking and revoke cleanup | Opaque Blob and MSE-only reconstruction remain unsupported unless an exact safe original source is proven |

Coordinator protections include ordered execution, bounded timeouts, cancellation/session guards, stale-callback rejection, candidate de-duplication, actual playback evidence before stopping, and matching website-player restoration on failed native handoff.

### Automated evidence

Android Build #1419 passed lint, debug APK assembly, unit tests, KVM check, Android 16 instrumentation, install/launch smoke, and diagnostics upload on exact merge SHA `f9491d79...`.

Signed Release Verification #34 passed required signing-secret checks, Keystore restoration/validation, signed APK build, APK signature verification, app identity/version verification, artifact upload, and temporary Keystore removal. GitHub Release asset preparation/publication were skipped.

These results prove automated checks for this commit. They do **not** prove the seven real websites play in RAIN Browser or that the physical phone accepted the APK.

## 4. Outstanding acceptance and distribution gates

### Website acceptance — not run in RAIN Browser

The seven owner-selected targets remain untested in the actual app:
1. [037-hdd.com](https://www.037-hdd.com/)
2. [037hd4k.com](https://www.037hd4k.com/)
3. [24hd.today](https://www.24hd.today/)
4. [bokoaz.com](https://www.bokoaz.com/)
5. [nungfree4k.co](https://nungfree4k.co/)
6. [goseries4k.com](https://goseries4k.com/)
7. [fwip-tv.com/visionquest](https://fwip-tv.com/visionquest/)

Public-page inspection is setup research only. No site may be marked Passed until the active site player is tested inside RAIN and actual shared-player playback evidence is recorded.

### Physical-device acceptance — not run

Run the consolidated Phase 6 checklist only after the single authorized higher-version candidate is installed over the existing app and the installed build is recorded. This includes Browser shell/UI, navigation/security, tabs/session restore, Saved Pages, downloads, Player/Offline Video, search homepage, all seven websites, lifecycle and OEM behavior.

Before installation, directly compare the installed phone app's signing-certificate SHA-256 with the expected fingerprint. Do not uninstall or clear data to work around a mismatch.

### Public distribution — blocked separately

`docs/THIRD_PARTY_LICENSES.md` keeps the LGPL 2.1 corresponding-source/relinking path, same-location source offer, notice/terms review and codec-patent review open. This blocks an Official public APK/GitHub Release until reviewed and approved. It does not change the existing Release workflow and is not a reason to claim the current Actions artifact is an Official Release.

## 5. Pre-update work queue — do these before changing version metadata

| Order | Task | Current status | Exit evidence |
|---:|---|---|---|
| 1 | Synchronize current GitHub state across project docs and trackers | **Done in PR #95 branch** | PR #93 merge, exact CI runs, 0.1.8 installed state, outstanding gates, README version and Phase 6 E73–E87 gate aligned |
| 2 | Complete source-level audit of integrated RAIN Player coordinator, all eight strategies, source validators, redirects, lifecycle and privacy boundaries | **Done — no evidence-backed source defect found** | Reviewed strategy/pipeline code, MainActivity handoff, Media3 playback evidence, URL/DNS/redirect policy and strategy/security/WebView tests; limitations retained fail-closed |
| 3 | Audit remaining merged browser/UI/homepage/Saved Pages/Offline Video integration against approved specs and Phase 6 coverage | **Done — source/spec review complete** | Reviewed menu actions, forced Google homepage, tabs/session/group repositories, Saved Pages provider/viewer isolation, Offline HLS package/state validation and shared Player; visual artwork approximation remains a documented device-review gap |
| 4 | Add/fix only necessary automated tests and source changes supported by the audit | **Done — no new code change justified** | Existing strategy/pipeline/security/WebView, tab/session, Saved Pages, HLS package and repository tests are present; exact-main CI #1419 passed. Do not add speculative scope |
| 5 | Run integrated lint, unit, build and Android 16 instrumentation CI on the final pre-update PR head | **Done for pre-version baseline; rerun required after version bump** | Android Build #1432 / run `47202065038` passed on exact pre-version head `ddd9bb83e2b2690ac32aeb53c704cc74edac9c77`; the new Gradle version commit requires its own exact-head CI |
| 6 | Prepare the next candidate once: 0.1.9 / versionCode 10 | **Source metadata prepared on PR #95 branch** | Gradle now declares versionName `0.1.9` / versionCode `10`; workflow version literals were owner-approved and updated. Exact-head CI remains pending |
| 7 | Build and verify one signed candidate artifact | **Pending merge and main-branch signed workflow** | Verify exact certificate fingerprint, applicationId, version, APK SHA-256 and artifact provenance; no GitHub Release publication |
| 8 | Compare the installed phone app's certificate and install the candidate over 0.1.8 | Pending owner/device action | In-place upgrade succeeds without uninstall/data clearing |
| 9 | Run consolidated website and Phase 6 physical-device acceptance | Post-update only | Results/evidence recorded separately; defects fixed and retested if any |

**Do not bump versionCode, create a signed candidate, publish a Release, or start phone testing during tasks 1–5.** If a website/device test reveals a real defect after the consolidated update, a corrective update may still be unavoidable; this plan minimizes that risk but cannot guarantee that real-device testing finds no defects.

## 6. Completion definition

The next phone update is ready only when tasks 1–7 above are complete, the exact final source commit passes CI, the signed APK identity/certificate/version are verified, and the installed phone certificate comparison is prepared. Physical-device acceptance begins only after installation and remains a separate completion gate.

---


## 7. Candidate signing/version gate — owner approval recorded

The owner explicitly approved updating only the version-specific literals in the existing `.github/workflows/android-release.yml` to support 0.1.9 / versionCode 10, while preserving the existing triggers, jobs, signing checks, certificate pin, artifact flow and publication conditions.

- The workflow now expects `EXPECTED_VERSION_CODE=10` and `EXPECTED_VERSION_NAME=0.1.9`.
- APK asset and checksum names, release title and release notes use 0.1.9.
- Gradle metadata is now prepared on this PR branch as versionCode `10` / versionName `0.1.9`.
- No Keystore, Signing Certificate, applicationId, workflow structure, trigger, job, signing check or publication condition was changed.
- Android Build #1432 / run `47202065038` passed on the immediately preceding PR head. A fresh exact-head Android Build is required after the Gradle version commit.
- The signed candidate must be built by the existing `android-release.yml` workflow after the version-preparation changes are merged to `main`. The existing workflow runs on main pushes and uploads the signed APK artifact; its tag-gated Release asset preparation and publication steps must remain skipped.
- Do not create a tag, publish a GitHub Release, or present the Actions artifact as an Official APK. The public-distribution legal/source gate remains open.
- After the signed artifact exists, verify its certificate SHA-256, applicationId, version metadata and APK SHA-256. Compare the installed phone app certificate before asking the owner to install the candidate. Never uninstall or clear app data.

A successful PR Build alone is not a signed candidate. Physical-device testing remains post-install and separate from CI.

### Source audit findings recorded — 2026-12-04

- RAIN Player automated coverage includes 23 strategy tests, 19 pipeline tests, 4 URL/source security tests, 5 safe-header tests, 5 network-observation tests and 20 Android WebView bridge instrumentation tests. The merged exact-main CI #1419 passed.
- Offline HLS regression coverage includes 36 cases for parser/rendition rules, token/private URL rejection, package graph validation, READY gating, Live recovery, sequence integrity, cancellation, atomic replacement and error sanitization.
- Saved Pages is isolated in a non-exported Activity and non-exported read-only ContentProvider with URI/path validation; its viewer disables JavaScript, file access and network loads and blocks navigation. Repository and origin-policy tests exist; provider/WebView runtime behavior remains in Phase 6 device acceptance.
- Chrome-like Menu keeps Translate Page and Reading Mode deferred. H-02 uses live Google Search for homepage while address-bar plain-text search retains the persisted Google/DuckDuckGo selection.
- The Neon UI local vector artwork remains a structural approximation rather than pixel-perfect reference artwork. This is a known visual acceptance gap, not a basis for inventing replacement assets without approval.
- No app source code, app version metadata, signing identity or existing Release workflow has been changed in this pre-update audit.
