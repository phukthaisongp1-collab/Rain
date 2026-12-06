# SPEC-06 — Phase 6: End-to-End Integration, QA and Candidate Verification

**Status:** `WAITING_APPROVAL` · **Depends on:** ARC-01 + implemented Phase SPEC approvals · **Implementation:** NOT AUTHORIZED

## 1. Objective
ตรวจเส้นทางที่ implement แล้วตั้งแต่ Detection → Selection → Queue → Engine → Validation → Library → Offline Player พร้อม regression ต่อ Browser Core และจัดเตรียม Candidate verification ตามกฎ Release/Update เดิม โดยแยก CI completion ออกจาก real-device acceptance

## 2. Test layers
1. Unit tests: parser, candidate aggregation, URL/header policy, state machine, range/resume, validators
2. Component/integration tests: Direct Engine, HLS package/service, Queue/UIDT, repository migration, Library
3. Instrumentation tests: notification actions, foreground/background transitions, UIDT lifecycle, storage permission and activity/player integration
4. CI smoke tests: install/launch on configured emulator, no fatal exception/ANR in defined window
5. Candidate verification: APK artifact, package identity, version, signing certificate fingerprint, SHA-256
6. Real-device acceptance: only after a verified Candidate update is installed over existing app with user confirmation

## 3. Required end-to-end scenarios
- Direct public video: detect → select → confirm → queue → download → validate → Library → Offline Player
- Direct authorized video: same-origin context → authorized request → redirect isolation → download → validation
- Direct audio: MP3/AAC/M4A matrix → Library → playback
- HLS: master → choose variant/audio/subtitle → package → validate → Player gate
- DASH: only approved subset; unsupported/protected fixtures fail closed
- Multiple downloads: concurrency, ordering, progress, pause/resume/retry/cancel
- Lifecycle: app background, process death, system job stop, user Stop, reboot and manual resume
- Security: SSRF/private IP, DNS rebinding, redirect, origin leakage, token redaction, path traversal, MIME spoof, corrupt segment/file
- Regression: website online playback, tabs/navigation, Browser Core, generic file/APK download, existing Library records, Offline Player

## 4. CI gates
- Exact commit under test must be recorded.
- Run lint, unit tests, instrumentation tests and repository-defined CI workflows.
- Do not claim tests passed from source inspection alone.
- Fail the phase gate for critical security, data loss, corrupted output, false READY, Browser Core regression or signing identity mismatch.
- Existing lint warnings may be tracked; no new error or unreviewed warning regression.
- Attach machine-readable test reports and diagnostics with secrets redacted.

## 5. Candidate verification gates
Before any real-device installation:
1. Verify build artifact is the expected APK and is downloadable from the authorized CI artifact.
2. Verify `applicationId=com.rain.browser`.
3. Verify versionCode is greater than installed version and versionName matches approved release plan.
4. Verify signing certificate fingerprint matches the original installed app.
5. Verify APK SHA-256 and record it in the report.
6. Verify no workflow, signing, keystore or release-process change occurred.
7. Confirm candidate is explicitly for testing and is not an Official APK/Release.

If any check fails, stop; do not ask user to uninstall, clear data or install over the existing app.

## 6. Device acceptance gate
- Real-device testing begins only after all development/CI and Candidate verification gates pass.
- User installs Candidate over existing app through Android Package Installer and confirms installation.
- Never uninstall existing app or clear app data.
- Run device acceptance checklist covering upgrade continuity, browser startup, tabs/session, website playback, direct/HLS/Audio/DASH capabilities implemented, queue controls, background behavior, notifications, storage, Library and Offline Player.
- Record device model, Android version, app version, candidate SHA-256, test case, expected/actual result and evidence.
- Keep device testing status separate from GitHub/CI development completion.

## 7. Release safeguards
- Do not merge PRs, create tags, publish Official APK or create GitHub Release without explicit owner instruction.
- Do not modify original Android Keystore, signing certificate, application ID or `.github/workflows/android-release.yml`.
- Auto Update remains paused.
- Candidate verification does not equal Official Release approval.
- PR #96 and PR #99 remain unmerged unless explicitly instructed.

## 8. Acceptance criteria
- [ ] All implemented Phase capabilities pass their approved test matrices.
- [ ] No critical security/data-loss/corruption issue remains.
- [ ] CI passes on exact candidate commit.
- [ ] Artifact, package ID, version, signing certificate and SHA-256 verified.
- [ ] Generic file/APK download, Browser Core, website online playback and Offline Player regressions pass.
- [ ] Real-device test starts only after verified Candidate installation over existing app.
- [ ] GitHub/CI status and Device Acceptance status are reported separately.
- [ ] Official release remains blocked until explicit owner approval.

## 9. Required deliverables
- End-to-End Integration Report
- Automated QA/Regression Report
- Format/Feature Compatibility Matrix
- CI workflow run and test artifacts
- Candidate APK artifact (not official publication)
- Candidate identity/signature/SHA-256 report
- Device Acceptance Report after installation
- Final release readiness report with unresolved limitations

**Approval:** CEO approval of SPEC-06 is required before Phase 6 QA/candidate work begins. Device installation and official release remain separately gated.
