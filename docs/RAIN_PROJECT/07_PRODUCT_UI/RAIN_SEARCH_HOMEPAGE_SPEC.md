# RAIN Browser — Search Homepage Specification

- Status: H-01 shipped historically in 0.1.6. CEO-approved H-02 (forced live Google Search homepage) is integrated in `main` through PR #81; exact main CI passed after merge. Physical-device acceptance remains pending.
- Approved: 2026-11-30
- Implementation branch: `integration/rain-0.1.6-candidate` (consolidated from the homepage feature branch)
- Base: `feature/chrome-like-menu-implementation`
- Related rules: `docs/RAIN_WORKING_RULES_AND_TRACKING.md`
- Related visual system: `docs/RAIN_NEON_CYBERPUNK_UI_SPEC.md`

## 1. Objective

Replace the current start/new-tab page with a RAIN-owned search page inspired by the supplied neon cyberpunk reference. This is a search entry page only, not an information dashboard.

## 2. Approved UI

1. Use the existing RAIN Cyberpunk Neon Kawaii visual system: dark navy surface with cyan and magenta neon frame/glow accents.
2. Show one prominent search field centered in the page.
3. Do not display the Google logo, Google wordmark, or Google-branded visual assets.
4. Do not display the three reference shortcut buttons or any website shortcut tiles.
5. Do not display the old home-page feature cards, weather label, news, market, lottery, product, or advertising content.
6. Keep the area below the search field empty/reserved for possible future use. Do not implement monetization or advertising.
7. The search field includes text entry, a voice-search action, an image-search action, and submit/search action. These are controls within the single search field, not shortcut buttons.

## 3. Search behavior

- Text search must use the currently selected search engine and render the results in the active RAIN browser tab.
- Google is the default for new installations/settings with no stored provider selection.
- DuckDuckGo remains selectable through the existing search-engine setting.
- Preserve a previously stored provider selection; do not overwrite existing user preferences during upgrade.
- URL/domain input must continue through the existing browser URL resolver and navigate normally.
- Empty submissions must not navigate to an empty query.

## 4. Voice search

- Use Android's installed speech-recognition activity via `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`.
- Pass recognized text into the same search/address resolver as typed input.
- Handle unavailable recognizer, cancellation, empty result, and launch failure without crashing.
- Do not add a paid speech API, SDK, backend, or new dependency.
- Android/system recognizer UI remains system-owned.

## 5. Image search

- User can choose an existing image from Android's system photo picker/content picker.
- User can capture a new image using the Android camera app.
- Forward the selected/captured image through Android's Sharesheet with read permission so the user can choose Google Lens or another compatible receiver.
- Do not claim Lens is embedded in RAIN; no public free Lens API is assumed.
- Handle no camera/receiver, cancellation, URI permission, and file cleanup safely.
- Do not add a paid image-search API, backend, or dependency.
- Android camera, picker, and Sharesheet surfaces remain system/app-provider owned.

## 6. Compatibility and constraints

- Preserve existing browser toolbar, tabs, WebView navigation, URL resolver, history/session behavior, search-engine preference persistence, navigation/security policy, and private-browsing boundaries.
- Keep all new-tab and home entry paths consistent.
- Do not expose privileged native bridges to dashboard HTML.
- Keep the existing Android application identity, package, Keystore, Signing Certificate, Release workflow, and dependencies unchanged unless separately approved.
- Do not change `main`, merge any PR, or publish an APK/release.

## 7. Acceptance criteria

- AC-01: New tab/home displays only the RAIN search field and empty reserved area.
- AC-02: No Google logo/wordmark or old shortcut/feature cards are displayed.
- AC-03: Typed search performs a real search in the active tab.
- AC-04: URL/domain input navigates using the existing resolver.
- AC-05: New install defaults to Google; an existing stored Google or DuckDuckGo choice is preserved.
- AC-06: Voice action launches Android speech recognition and searches recognized text.
- AC-07: Image action supports both selecting an existing image and capturing a new image.
- AC-08: Selected/captured image is shared to compatible apps, including Google Lens where installed; no embedded-Lens claim.
- AC-09: Cancelled/unavailable voice, camera, picker, or receiver paths show a recoverable state and do not crash.
- AC-10: Existing browser navigation, tabs, session persistence, and security boundaries remain unchanged.
- AC-11: No paid service, API key, backend, or new dependency is introduced.
- AC-12: Lint, unit tests, debug build, and applicable automated instrumentation pass before code completion is reported.
- AC-13: Physical-device acceptance remains a separate Phase 6 workstream.

## 8. Implementation status

Implementation is committed on 2026-11-30. Android Build #731 (`46374707590`) passed on the prior homepage head `bb4af9cb70aff4219c73fbbb14f08f0d4596c832`. The homepage changes have now been synchronized onto current PR #71 base `db6ab3c303924523d777ced4e445ab4c1ef053bd` on the staging branch; comparison is 6 commits ahead and 0 behind, and the synchronized tree retains the latest persisted-tab restoration, committed-URL guard, and Google-default fixes. The original PR #73 head branch will be updated to this synchronized commit with a backup branch retained; no PR is being merged. Fresh CI for the synchronized PR #73 head is pending. Physical-device Batch F remains pending and must be run only after the authorized app update.

- `MainActivity.kt`: replaced the forced Google homepage and legacy dashboard with the centered neon search field and empty reserved area; text search and URL entry continue through `BrowserUrlResolver`.
- Voice search: uses Android speech recognition and handles unavailable service, cancellation, empty result, and launch errors.
- Image search: adds camera/gallery choice, secure FileProvider camera output, URI-granted Sharesheet handoff, cancellation/error handling, and 24-hour cache cleanup. Lens remains an external receiver, not an embedded RAIN feature.
- `SettingsRepository.kt`: Google is the default only when no provider preference exists; stored Google/DuckDuckGo choices remain unchanged. `MainActivity.onRestoreInstanceState` also falls back to Google (not DuckDuckGo) when an older/missing saved provider value is restored; existing `SettingsRepository` regression tests cover the default and persisted provider values.
- `rain_update_file_paths.xml`: adds a dedicated cache-only path for temporary camera images.
- `.github/workflows/android-build.yml`: enables CI on pushes to this implementation branch and PRs targeting the existing menu feature branch. The Release workflow is unchanged.
- Source commits: `5d9417a4d237f54a2b341415dec606121b522234`, `f01afb4bd85f76e36af7f25063b5d6cd10b67332`, `ad88ba48859dff57a18ffd93891798466e047889`, `91b4951658425ca9044e3241e47a61e2cd11e52d`, `5815c0a94103b8e4979fb0d59664ec1ae57c01f6`, `b483914079028c1299fe82d8e0602c3dab54423e`, `f79796728597dc812924e309eb66a6e6dffe9b7d`.
- Integration follow-up: restored open tabs from the latest persisted TabSessionRepository snapshot rather than a stale savedInstanceState Bundle; persist the exact tab snapshot synchronously; commit address/history URL only after approved navigation finishes and WebView still displays that URL; preserve Google as the default when restoring a missing provider setting. The synchronized tree is based directly on PR #71 head `db6ab3c303924523d777ced4e445ab4c1ef053bd`.
- Draft PR: [#73](https://github.com/phukthaisongp1-collab/Rain/pull/73), targeting `feature/chrome-like-menu-implementation`; unmerged.
- Android Build workflow trigger is configured for pushes to this branch and PRs targeting `feature/chrome-like-menu-implementation`. The initial run #715 was cancelled before build steps completed when a later commit superseded it; a fresh push-triggered run is expected from this status update. Physical-device acceptance: pending Phase 6.


## 9. Consolidated candidate status — 2026-11-30

- Homepage implementation is included in Draft PR #77, together with the approved Chrome-like Menu/Neon UI, Offline Video and existing Auto Update work. Source PR #73 was closed without merge after consolidation.
- Consolidated Android Build #858 (46427298896, candidate head b82700515c4af3fb7d15d03dd556efb6d4d1ac54) passed Lint, Debug APK build, Unit Tests and Android 16 instrumentation; the final process smoke check failed because its immediate pidof sample returned empty even though ActivityManager still listed RAIN UpdateGateActivity as resumed. No RAIN fatal-exception/process-death event was found in the captured log.
- The smoke script now falls back to Android process table (ps -A -o PID,NAME) while preserving the 30-second same-PID requirement. Exact-head candidate CI revalidation is pending. Prior statements in Section 8 about PR #73 standalone branch/CI are historical and superseded by this consolidated candidate status.
- Physical-device Batch F remains pending and must be run only after the authorized 0.1.6 update is installed on the existing app.


## 10. CEO-approved homepage behavior change — 2026-12-01 (H-02)

The CEO selected the original Google Search website as the RAIN homepage after reviewing the 0.1.6 custom homepage. This decision supersedes Sections 2 and 3 and acceptance criteria AC-01 through AC-09 only where they describe the custom homepage presentation or in-home search behavior. The earlier H-01 implementation remains part of the 0.1.6 release history; do not rewrite that historical record.

### Required behavior

1. The homepage must load the live Google Search website directly at `https://www.google.com/`; do not render the RAIN-owned custom HTML search page.
2. Google is always used for homepage navigation, regardless of the stored Search Engine preference in Settings.
3. The existing Google / DuckDuckGo setting remains available and its selected value must continue to be saved and restored.
4. The selected Search Engine preference continues to control plain-text searches entered in RAIN's browser address field through the existing `BrowserUrlResolver`. This setting does not override the forced Google homepage.
5. Opening a new tab, using the Home button, or tapping the RAIN logo must load Google Search.
6. If the app has a saved tab session, restore those existing tabs exactly as before. Do not replace an intentionally restored website/session with Google merely because the app starts.
7. Keep existing URL/domain resolution, tab/session persistence, navigation guards, WebView security policy, history behavior, Neon browser chrome, settings UI, app identity, signing, and release workflow unchanged.
8. Do not add a new dependency, paid service, API, backend, or additional homepage UI.

### H-02 acceptance criteria

- H02-01: A newly created tab loads `https://www.google.com/` directly.
- H02-02: Home button and RAIN logo navigate the active tab to Google Search.
- H02-03: With DuckDuckGo selected in Settings, homepage navigation still opens Google.
- H02-04: With DuckDuckGo selected, a plain-text query typed in RAIN's address field still uses DuckDuckGo; with Google selected it uses Google.
- H02-05: The selected Search Engine preference survives app restart and remains visible/selectable in Settings.
- H02-06: Existing saved tabs and their active index restore unchanged; startup does not discard or overwrite a valid saved session.
- H02-07: Blank or invalid restored tab URLs fall back to Google Search.
- H02-08: Existing WebView security/navigation policies, app identity, Keystore, Signing Certificate, and Release workflow remain unchanged.
- H02-09: Lint, unit tests, debug build, Android 16 instrumentation, and exact-head CI pass.
- H02-10: Physical-device acceptance is performed only after the authorized 0.1.7 update is installed over the existing app; it is tracked separately from GitHub development.

### Implementation record

- Target workstream: RAIN 0.1.7 follow-up.
- Source entry points: `MainActivity.createTab()`, persisted-tab fallback, `loadHome()`, and the shared homepage loader.
- Search Engine setting and `BrowserUrlResolver` are intentionally retained; no SettingsRepository behavior change is authorized.


## 11. Current H-02 integration status — 2026-12-04

- H-02 is integrated in `main`: New Tab, Home button and RAIN logo use the live Google Search website; the Google/DuckDuckGo setting continues to control address-bar plain-text searches and persists as specified.
- The current integrated main commit `f9491d79df3d462db8becd4bef59e9aa2004ca57` passed Android Build #1419. Earlier PR #81 exact post-merge checks are retained in the master tracker history.
- The owner-confirmed installed app is 0.1.8 / code 9. Real-device checks for homepage navigation, saved-tab restoration, provider persistence, Thai/English query behavior, keyboard/layout and TalkBack remain in Phase 6 after one higher-version update is installed.
- H-01 custom homepage requirements remain historical only where H-02 explicitly supersedes them; do not reintroduce the old custom search UI or reserved information slots without a new approved specification.
