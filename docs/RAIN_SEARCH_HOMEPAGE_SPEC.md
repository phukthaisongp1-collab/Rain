# RAIN Browser — Search Homepage Specification

- Status: CEO-approved scope; source implementation and Android Build CI #721/#722 passed; physical-device acceptance pending
- Approved: 2026-11-30
- Implementation branch: `feature/rain-search-homepage`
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

Implementation is committed on 2026-11-30. Android Build runs #721 (46358138071) and #722 (46358143854) passed on head d3d9caf3d796aec26758abf2f2d724688589c73e: lint, debug APK build, unit tests, KVM, Android 16 instrumentation, and install-launch smoke. Physical-device Batch F remains pending and must be run only after the authorized app update.

- `MainActivity.kt`: replaced the forced Google homepage and legacy dashboard with the centered neon search field and empty reserved area; text search and URL entry continue through `BrowserUrlResolver`.
- Voice search: uses Android speech recognition and handles unavailable service, cancellation, empty result, and launch errors.
- Image search: adds camera/gallery choice, secure FileProvider camera output, URI-granted Sharesheet handoff, cancellation/error handling, and 24-hour cache cleanup. Lens remains an external receiver, not an embedded RAIN feature.
- `SettingsRepository.kt`: Google is the default only when no provider preference exists; stored Google/DuckDuckGo choices remain unchanged.
- `rain_update_file_paths.xml`: adds a dedicated cache-only path for temporary camera images.
- `.github/workflows/android-build.yml`: enables CI on pushes to this implementation branch and PRs targeting the existing menu feature branch. The Release workflow is unchanged.
- Source commits: `5d9417a4d237f54a2b341415dec606121b522234`, `f01afb4bd85f76e36af7f25063b5d6cd10b67332`, `ad88ba48859dff57a18ffd93891798466e047889`, `91b4951658425ca9044e3241e47a61e2cd11e52d`, `5815c0a94103b8e4979fb0d59664ec1ae57c01f6`, `b483914079028c1299fe82d8e0602c3dab54423e`, `f79796728597dc812924e309eb66a6e6dffe9b7d`.
- Draft PR: [#73](https://github.com/phukthaisongp1-collab/Rain/pull/73), targeting `feature/chrome-like-menu-implementation`; unmerged.
- Android Build workflow trigger is configured for pushes to this branch and PRs targeting `feature/chrome-like-menu-implementation`. The initial run #715 was cancelled before build steps completed when a later commit superseded it; a fresh push-triggered run is expected from this status update. Physical-device acceptance: pending Phase 6.
