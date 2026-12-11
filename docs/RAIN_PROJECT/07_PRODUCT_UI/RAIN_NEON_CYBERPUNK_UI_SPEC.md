# RAIN Browser — Neon Cyberpunk Kawaii UI Specification

- **Status:** CEO-approved Neon UI implementation is merged through PR #85; exact-head Android Build #1185 passed. Current integrated main CI #1419 also passed. Physical-device visual/accessibility acceptance remains pending.
- **Approval date:** 2026-11-30
- **Implementation branch:** `feature/chrome-like-menu-implementation`
- **Reference:** Three screenshots supplied by the CEO in the project conversation
- **Relationship:** Follow-up visual-system scope for the Chrome-like Menu project; preserves all existing behavior and security requirements

## 1. Objective
Replace the previously approved cream/pastel Kawaii visual system with one cohesive **Cyberpunk Neon Kawaii** visual system across all RAIN-owned screens, menus, dialogs, popups, cards, and navigation surfaces.

The references establish deep navy/near-black futuristic backgrounds, neon cyan/electric blue/magenta/violet accents, angular sci-fi frames, illuminated borders, dark glass-like surfaces, and cute RAIN mascot artwork. Thai and English content must remain readable. This is a complete app-owned UI reskin, not a change to browser behavior or website rendering.

## 2. Global design tokens
- Background: near-black navy / deep indigo.
- Surface: dark blue-violet with sufficient opacity for text readability.
- Primary accent: neon cyan.
- Secondary accent: neon magenta / pink.
- Tertiary accent: violet.
- Text: cool white primary; muted blue-grey secondary.
- Borders: thin cyan/magenta strokes; glow is an accent, not a substitute for contrast.
- States: distinct success, warning, error, disabled, selected, focused, pressed, and loading states.
- Shapes: angular sci-fi panels balanced with rounded touch targets and dialog corners.
- Typography: retain app-supported Thai/English fonts and scalable text; decorative fonts must not carry essential information.

## 3. Required coverage
Apply the same design language to every RAIN-owned UI surface, including at minimum:
1. Main browser chrome: address/search field, navigation controls, tab count, new-tab control, menu button, progress/loading affordances, bottom page/status controls, and new-tab/empty state.
2. Browser menu: Bottom Sheet, quick actions, sections, submenu rows, disabled states, and scroll affordances.
3. Tabs: Tab Overview cards, active state, close controls, new-tab action, Recently Closed Tabs, and Tab Groups screens/dialogs.
4. Bookmarks: list, folder navigation, edit/create/rename/move dialogs, empty and error states.
5. History: list/search/filter/clear dialogs and empty states.
6. Downloads: list, progress/status, detail/action surfaces, missing-file state, confirmations, and empty/error states.
7. Saved Pages: library list, empty/error states, and app-owned viewer chrome only.
8. Site information, site permissions, privacy, clear-browsing-data, Find in Page, and app-owned print/share surfaces.
9. Settings and every RAIN-owned settings/sub-settings screen.
10. Video Library, Video Player controls owned by RAIN, Update Gate, Private Browsing surfaces, and all other app-owned Activities/dialogs/popups.
11. Reusable alert, input, list, progress dialogs, toasts/custom notices where app-owned, and contextual action panels.

The implementation phase must inventory source Activities, Fragments, custom Views, XML layouts, and dialog builders so no RAIN-owned surface is missed. The list above is a minimum checklist, not permission to omit other app-owned screens.

## 4. Behavior and compatibility requirements
- Preserve all existing actions, callbacks, state transitions, navigation, persistence, and error handling.
- Do not modify website-rendered content, website dialogs, or page CSS. The active website remains visually controlled by that website.
- Android system-owned permission dialogs, file pickers, print UI, Sharesheet, and other OS-owned surfaces remain native.
- Preserve all security policies, WebView isolation, provider restrictions, permission behavior, and private-browsing boundaries.
- Maintain minimum 48dp touch targets where applicable, scalable text, content-driven heights, scrollability, keyboard/input usability, and TalkBack semantics.
- Maintain Thai and English localization; avoid hardcoded UI copy where resources are already used.
- Glow must not reduce readability or cause excessive visual noise.
- Use local vector/drawable assets and app-owned resources; no external runtime asset or icon dependency.
- Keep package names, core architecture, repositories, persistence, application ID, signing, Keystore, and release workflow unchanged.
- Preserve the previous visual-system history in the tracker as completed historical work.

## 5. Implementation sequence and acceptance

### P3-07 — Neon visual foundation
Create shared color, dimension, shape, typography, state, glow, and reusable panel/button styles. Replace the cream AlertDialog theme/background/button assets with the Neon theme while preserving dialog content and callbacks.
Acceptance: no cream/pastel styling remains in app-owned alert dialogs; Thai/English and large font scales remain supported; focus/pressed/disabled/error states are distinguishable without color alone.

### P3-08 — Browser shell and tab surfaces
Restyle MainActivity browser chrome, new-tab/empty state, BrowserMenuSheet, TabOverviewDialog, Recently Closed Tabs, and Tab Groups.
Acceptance: existing actions remain unchanged; address text, tab count, navigation state, and website content remain readable; tab cards work at narrow widths and large font scales.

### P3-09 — Feature library and management screens
Restyle Bookmarks, History, Downloads, Saved Pages library, and related create/edit/rename/move/delete/confirmation/empty/error surfaces.
Acceptance: repository operations, data, download semantics, Saved Pages isolation, and confirmation requirements remain unchanged; long lists stay scrollable and item actions accessible.

### P3-10 — Remaining app-owned screens
Restyle Settings, Site Information/Permissions, Privacy/Clear Data, Find in Page, Video Library, Video Player app-owned controls, Update Gate, Private Browsing, and every remaining app-owned Activity/dialog/popup discovered during source inventory.
Acceptance: all app-owned screens use shared visual tokens; website content and Android system-owned UI remain untouched; no unsupported operation is presented as working.

### P3-11 — Asset integration and UI consistency review
Integrate locally packaged background/mascot/frame artwork, audit all app-owned screens and states, and fix visual inconsistencies/accessibility regressions.
Acceptance: every app-owned UI surface is inventoried; no un-themed dialog/screen/menu/empty/error state remains; artwork does not block controls or impair memory/performance/scrolling; automated build, lint, unit tests, and relevant instrumentation pass before Phase 6.

## 6. Explicit exclusions
- No changes to web page content or website UI.
- No re-theming Android system-owned permission prompts, file pickers, print dialogs, or Sharesheet.
- No external icon/theme dependency.
- No changes to core browser architecture, data model, persistence semantics, security policy, signing, Keystore, or release workflow.
- No PR merge or Official APK creation/publication without explicit CEO approval.

## 7. Approval record
On 2026-11-30, CEO explicitly confirmed that the Neon Cyberpunk Kawaii theme replaces the previously approved cream/pastel theme, including all Popup and Dialog surfaces, and applies to every app-owned screen and menu.


## 8. Implementation and automated verification status — 2026-11-30

- P3-07 through P3-11 source implementation and source-level coverage audit are complete on `feature/chrome-like-menu-implementation`.
- Android Build run #702 (`46339866982`) passed for source head `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke.
- This is GitHub/source and automated verification evidence only. Visual contrast, TalkBack, font-scale, responsive layout, and actual device popup acceptance remain pending the mandatory consolidated Phase 6 after the authorized app update.
- PR #71 remains Draft and unmerged. No Official APK, signing, Keystore, or Release workflow change is authorized by this status update.


## 9. CEO-approved visual refinement VR-01 — 2026-12-01

The CEO approved the supplied HTML/CSS/JS sample as the primary composition reference for the next visual refinement. Preserve the existing Neon Cyberpunk Kawaii design tokens and apply the following refinements using native Android Views/resources:

- **Atmosphere:** deep navy layered surfaces with controlled cyan, violet, and magenta light; subtle rain streaks and circuit/grid motifs may decorate RAIN-owned backgrounds only. Avoid dense repeating patterns, excessive glow, and low-contrast text.
- **Mascot:** use the existing locally packaged RAIN mascot/vector asset or a specifically approved local illustration. Do not ship emoji as final character artwork and do not fetch runtime assets from the network.
- **Tab overview:** retain the existing two-column tab grid but improve visual hierarchy, spacing, card proportions, preview framing, active-tab indication, and close/new-tab affordances to follow the supplied sample. Preserve tab selection, swipe-to-close, close button, and session behavior.
- **Browser shell:** refine the existing compact top toolbar, address field, new-tab/tab-count/menu controls, progress and status surfaces. Do not add decorative controls without a real existing action. Preserve all current IDs/callback wiring unless a reviewed implementation requires a compatible change.
- **Dialogs:** refine shared app-owned dialogs into a balanced centered neon panel with clear title/body/action hierarchy and the existing mascot treatment. Keep button labels, callbacks, cancelability, and confirmation semantics unchanged.
- **Consistency:** propagate the same spacing, border, corner, typography, surface, and state language to all app-owned screens already listed in Section 3. Do not introduce a separate theme for one screen.

The supplied HTML is a visual reference only. Do not embed it in WebView, replace Kotlin/native screen implementations with a web UI, add external font/runtime dependencies, or modify website content. Existing Android system-owned UI remains native and untouched. Decorative effects must be lightweight, non-interactive, and must not sit over active website content.

**Acceptance gate:** automated checks prove code/build integrity only. Final visual acceptance is reserved to the CEO after installing and reviewing the authorized update on the real device. If the appearance is rejected, revise the implementation from the CEO's feedback; do not mark visual acceptance complete solely because CI passed or a PR merged.


### VR-01 implementation status — 2026-12-01

- Draft PR [#82](https://github.com/phukthaisongp1-collab/Rain/pull/82) contains the first native refinement slice for the main browser toolbar, tab overview, browser menu, shared alert dialogs, and common drawable surfaces.
- The branch is `design/neon-kawaii-visual-refresh-0.1.7`; implementation commit before tracker synchronization: `6fccecc570ab2fcb69d733d50abac7edb9bce922`.
- Exact-head CI is pending after the final documentation synchronization. No merge or release is authorized by this work item.
- Remaining app-owned Activity/screen surfaces still require an implementation coverage audit. The CEO's visual acceptance remains pending real-device review after an authorized update.

### Player timeline semantic colors — CEO requirement (2026-12-01)

The RAIN Player timeline has semantic colors that intentionally override the general Neon accent palette:
- Red is the played position.
- Gray is actual buffered-ahead media.
- These colors must remain distinguishable and must not be recolored cyan/magenta by shared theme styling.
- Player buffer progress remains separate from Save Offline task progress.

## 10. VR-01 full app-owned UI coverage audit — 2026-12-01

The source inventory was checked against every Activity declared in `app/src/main/AndroidManifest.xml`, the app-owned custom dialogs/sheets, and the browser's programmatically built management screens. The audit confirms the following coverage and the final gaps addressed by the VR-01 refinement:

| Surface | Source / UI owner | Neon coverage and VR-01 action |
|---|---|---|
| Main browser shell and toolbars | `MainActivity.kt`, `activity_main.xml`, shared toolbar/address/status drawables | Shared deep-navy surfaces, cyan/pink controls, address frame, progress/status colors and compact toolbar; refined in PR #82. |
| Browser menu and quick actions | `BrowserMenuSheet.kt` | Neon sheet, separators, icon/action states and responsive layout; refined in PR #82. |
| Tabs, Recently Closed and Tab Groups | `TabOverviewDialog.kt`, `MainActivity.kt` | Two-column tab cards, active state, close/new-tab affordances and shared themed management dialogs; refined in PR #82. |
| Bookmarks, History, Downloads, Saved Pages library, Settings, Protection, Site Information/Permissions, Find in Page, Clear Data, Resume and shortcut management | `MainActivity.kt` | App-owned dialogs use `RainAlertDialogBuilder` and the shared Neon dialog/input/action styles; existing data operations and callbacks remain unchanged. |
| Private Browsing | `PrivateBrowsingActivity.kt`, `activity_private_browsing.xml` | Uses the shared dark background, toolbar/address/button resources, local mascot, Thai/English labels and minimum-size controls. Website content remains untouched. |
| Saved Pages isolated viewer | `SavedPageViewerActivity.kt` | VR-01 closes the prior light/white chrome gap: the viewer shell/header/title/back action now use the shared dark-navy and cyan/magenta language. The archived website is still rendered unchanged inside its isolated WebView. |
| Offline Video Library | `VideoLibraryActivity.kt` | Existing dark-neon list/cards, status hierarchy and cyan/pink action controls retained; app-owned confirmation/details dialogs use the shared builder. |
| Online/offline Video Player | `RainPlayerView.kt`, `VideoPlayerActivity.kt` | Existing dark player surface and control states retained; speed and audio/video/subtitle selection dialogs now use the shared Neon dialog builder. Playback, gestures, PiP and media behavior are unchanged. |
| Update Gate | `UpdateGateActivity.kt` | Existing dark-neon update surface and shared app-owned confirmation/progress dialogs retained. |
| Shared dialogs, inputs and menu/tab panels | `RainAlertDialogBuilder.kt`, `BrowserMenuSheet.kt`, `TabOverviewDialog.kt` | Shared mascot, panel, action, input and state styling; content, labels, callbacks and confirmation semantics remain owned by the original callers. |

The manifest inventory contains six app Activities: MainActivity, PrivateBrowsingActivity, SavedPageViewerActivity, VideoLibraryActivity, VideoPlayerActivity and UpdateGateActivity. All are accounted for above. App-owned screens and popups are in scope; Android-owned permission prompts, file pickers, print UI, Sharesheet, and website-rendered UI remain intentionally native/site-controlled.

**Source-level coverage result:** all identified app-owned Activity, toolbar, menu, tab, management, library, player, update, dialog and popup surfaces have a defined Neon treatment. The two final consistency gaps addressed in this refinement were Saved Pages viewer chrome and player selection dialogs.

**Verification gate:** this audit is a source-level implementation review only. Exact-head lint, unit tests, build and Android instrumentation CI must pass before code-level completion. Physical-device layout, contrast, font scaling, touch targets, TalkBack and CEO visual acceptance remain pending the authorized update and consolidated Phase 6 review.


## 11. Player experience follow-up — 2026-12-01

The existing Neon styling for Video Library and shared Player remains the baseline. The CEO has separately approved a YouTube-like usability refinement for the shared Player and Playback Takeover. The detailed behavior/layout requirements are maintained in [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md). This refinement must reuse `RainPlayerView`, retain the Neon visual language, and preserve Online/Offline behavior. It does not authorize a second Player component or changes to website-rendered UI beyond safe pause/hide/restore during a supported playback handoff.

## 12. PR #82 integration and 0.1.7 candidate status — 2026-12-01

This section supersedes earlier Section 9/VR-01 statements that PR #82 was still Draft or that its exact-head CI was pending. Historical implementation notes remain intact.

- PR #82 was squash-merged with CEO approval. The merge commit and resulting main HEAD are 1014f153728ffd18a9a4497d9fdc02b617a795d4.
- The 0.1.7 candidate branch feature/youtube-like-player-takeover-0.1.7 is based on that current main commit and includes the Neon UI implementation/refinement.
- Candidate exact-head Android Build #1161 (run 46628478957) passed on 5c832ef43bb9144d8371fe7f85ed0816a48e713b, including lint, debug build, unit tests, Android 16 instrumentation and install/launch smoke.
- Source coverage and CI do not equal final visual acceptance. CEO review of contrast, Thai/English typography, font scaling, touch targets, TalkBack, responsive layout, popup/dialog appearance and mascot treatment remains pending until the authorized 0.1.7 update is installed on the physical device.
- No PR #83 merge, Official APK/GitHub Release, Keystore, Signing Certificate, application ID or Release workflow change is authorized by this status update.


## 13. CEO-approved reference-matching implementation — RAIN 0.1.8 (2026-12-01)

The CEO supplied three authoritative visual references and approved implementation across all related app-owned UI files for the 0.1.8 workstream:

1. **Main browser:** compact neon-framed address toolbar, new-tab/tab-count/menu controls, deep navy cyberpunk atmosphere, RAIN mascot footer, heart and skull-cat accents, and a narrow page/status ticker.
2. **Tab overview:** two-column neon tab cards with website previews, title/URL hierarchy, close affordances, new-tab action, mascot and matching footer decoration.
3. **Centered confirmation popup:** balanced dark panel, neon cyan/magenta frame, mascot/skull-cat artwork, clear Thai/English title/body hierarchy, and paired actions.

For every app-owned screen without a dedicated screenshot, use these references as the shared visual language. Do not invent a separate theme per feature.

### Scope and constraints
- Apply to all RAIN-owned Activities, layouts, dialogs, sheets, cards, controls, empty/error/loading states and local artwork.
- Preserve every existing action, callback, navigation/state transition, persistence behavior, error path, Player semantic timeline colors, and security boundary.
- Do not restyle website-rendered WebView content or Android system-owned UI.
- Use local resources only; no runtime network assets, external UI dependencies, HTML/WebView replacement, or emoji as final mascot artwork.
- Preserve application ID, Android Keystore, Signing Certificate, core architecture and Release workflow.
- Use a dedicated feature branch and PR. Merge, Official APK and GitHub Release remain separately approval-gated.

### Implementation tracking
- Branch: `feature/ui-reference-match-0.1.8`
- Initial source slice includes the MainActivity toolbar/bottom panel, shared neon panel/status styles, local vector decorations, TabOverviewDialog, RainAlertDialogBuilder, BrowserMenuSheet, Private Browsing layout, Video Library, Video Player loading surface, Saved Pages viewer chrome and Update Gate loading surface.
- Source changes are in progress. The branch must receive full source review and exact-head automated verification before GitHub development can be marked complete.
- The local vector artwork is a lightweight structural approximation, not a substitute for a high-detail cyberpunk city wallpaper or final CEO visual acceptance.
- No version metadata or Release workflow change is included in this UI-only scope. Version/release alignment must follow the protected release process and be separately authorized if required.
- Physical-device visual acceptance remains pending until the authorized update is installed; CI and source inspection do not establish visual acceptance.


### VR-02 incremental implementation update — shared Player controls

The shared `RainPlayerView` controls are included in the reference-matching work: the top title/close/fullscreen panel and bottom timeline/action panel now use dark navy surfaces with neon framing and larger touch targets. The semantic timeline colors remain unchanged (**red = played position; gray = actual buffered-ahead media**). This is source progress only; exact-head CI and physical-device visual acceptance remain pending.


## 14. PR #85 — 0.1.8 Neon Cyberpunk UI implementation and verification result (2026-12-01)

- PR #85 is closed and merged after exact source head `7e770a2307a8df60ef2793603936f18115f54a1c` passed Android Build #1185 (run `46659324015`).
- Lint, Debug APK assembly, unit tests, KVM verification, Android 16 instrumentation and install/launch smoke tests passed. CI completed at 20:49:32 ICT.
- Squash merge completed at 20:53:01 ICT. Merge commit: `aa004b5d5d65d7d9bce4b90864b99dea88cefc0a`.
- The PR changed 20 files (289 additions / 60 deletions), including Main Browser, tab overview, shared popup/menu styling, Private Browsing, Video Library, Player controls/loading, Saved Pages viewer chrome, Update Gate and local vector resources.
- No Application ID, Keystore, Signing Certificate, version metadata or Release workflow change was included in the PR diff. No Official APK/GitHub Release was published.
- **Not yet accepted visually:** physical-device testing remains pending until an authorized newer update is installed. Current local vector artwork remains a structural approximation and is not pixel-perfect against the supplied high-detail cityscape/mascot references.
- Full changed-file inventory and evidence are in [RAIN_UI_REDESIGN_PR85_REPORT_2026-12-01.md](RAIN_UI_REDESIGN_PR85_REPORT_2026-12-01.md).


## 15. Current integrated visual status — 2026-12-04

- PR #85 is merged; its exact-head Android Build #1185 passed. The current integrated main commit `f9491d79df3d462db8becd4bef59e9aa2004ca57` also passed Android Build #1419.
- All app-owned UI surfaces covered by the approved implementation remain in the integrated baseline. This does not establish visual acceptance on the owner's phone.
- The local vector artwork remains a structural approximation and is not pixel-perfect against the supplied high-detail cityscape/mascot references. Record this as a known visual gap; do not label it complete or silently introduce unapproved artwork.
- Actual contrast, Thai/English typography, font scaling, responsive layout, touch targets, TalkBack, popup/menu appearance and mascot review remain in the one consolidated Phase 6 physical-device pass after the next authorized update is installed.
