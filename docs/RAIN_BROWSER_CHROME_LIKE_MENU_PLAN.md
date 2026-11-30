# RAIN Browser Chrome-like Menu
## Project Plan and Master Task Tracker

- **Repository:** `phukthaisongp1-collab/Rain`
- **Target:** Android
- **Reference:** Google Chrome for Android (current behavior to be verified during research)
- **Project status:** Implementation in progress — 37/43 applicable tasks completed (86.0%); no implementation tasks in progress; consolidated Phase 6 verification not started
- **Document status:** Project plan and CEO-approved Technical Specification; P2-07 approval recorded
- **Last updated:** 2026-11-30

> **CEO visual direction (2026-11-30):** Replace the previously approved cream/pastel Popup visual system with the Cyberpunk Neon Kawaii theme from the CEO's three supplied reference screenshots. Apply it to every RAIN-owned screen, menu, dialog, popup, card, and app-owned control surface. Preserve all behavior, website rendering, platform-owned dialogs, security boundaries, architecture, and release constraints. Full specification: `docs/RAIN_NEON_CYBERPUNK_UI_SPEC.md`.

> **CEO direction (2026-11-30):** Complete all approved implementation work first. Do not pause for physical-device acceptance after individual features. Continue source review, automated tests, builds, and CI during development; consolidate all physical-device/manual acceptance into Phase 6 after implementation is complete. Phase 6 remains mandatory and is not waived.

---

## 1. Project objective

Upgrade the existing RAIN Browser three-line menu (`☰`) into a practical browser menu inspired by Google Chrome for Android. The scope includes menu presentation, navigation shortcuts, existing RAIN feature integration, and genuinely implemented new capabilities that are approved in the Technical Specification.

This project is not limited to visual changes. Every menu item included in the approved scope must perform its stated action, expose a clear unavailable state where platform limitations apply, or be excluded until its dependencies and behavior are approved.

Chrome is a behavioral reference, not a promise of exact feature parity. The current Chrome version and its device-dependent features must be researched before the final specification is approved.

## 2. Scope

### 2.1 Menu and quick actions

Research and specify:
- Back and Forward
- Reload / Stop
- Bookmark
- Download
- Site information / site controls
- Context-sensitive enabled and disabled states
- Scrollable menu behavior and Android screen-size support

The final placement and exact set of shortcuts will be confirmed in the Technical Specification.

### 2.2 Tabs and browsing

- New Tab
- New Incognito / Private Tab
- Tabs Manager and tab count
- Switch and close tabs
- Restore recently closed tabs, only if supported by the approved design and existing architecture

Integrate with the existing tab and private-browsing implementation.

### 2.3 Bookmarks and history

- Add, edit, remove, and manage bookmarks
- View and search browsing history
- Clear browsing history

Prefer existing `BookmarkRepository` and `HistoryRepository` where suitable. Do not create duplicate persistence layers without an approved technical reason.

### 2.4 Downloads

- Download list and details
- Open downloaded files
- Remove download entries and handle download states

Inspect the existing download implementation and distinguish general file downloads from video-specific functionality. Do not treat `VideoRepository` as a general download repository unless source inspection confirms that role.

### 2.5 Page tools

Evaluate and specify:
- Find in Page
- Translate Page
- Reading Mode
- Desktop / Mobile Site
- Zoom and text zoom
- Share Page
- Print Page
- Save Page

Each feature requires a real implementation path compatible with the app's Android and WebView versions.

### 2.6 Site controls, privacy, and protection

Evaluate and specify:
- Current-site information and connection security details
- Website permissions (camera, microphone, location, notifications where supported)
- Site-specific data controls
- Clear cache, cookies, and browsing data
- Existing protection controls and private browsing

Permission state must reflect actual Android/WebView capabilities. The UI must not claim that a permission or setting changed when the platform rejected or cannot perform the operation.

### 2.7 Existing RAIN features to preserve

The existing menu includes or exposes functionality such as:
- Resume
- Search Engine
- Protection
- Permissions
- Desktop Mode
- Video Detection
- Video Downloads
- Settings
- Existing navigation actions

The research phase must verify the current source and inventory every existing action. Do not remove or silently change existing functionality merely because Chrome uses a different menu.

### 2.8 External services and dependencies

Translation and any other service-dependent feature must document:
- Provider/API choice
- Cost and usage limits, if any
- Network requirements
- Privacy and data handling implications
- Failure and offline behavior
- Required dependencies and configuration

Do not create a mock feature or represent an unsupported operation as working. If no suitable implementation is available, record the limitation and submit alternatives for approval.

## 3. Delivery phases

### Phase 1 — Research and gap analysis
1. Survey the current Chrome for Android menu and relevant feature behavior.
2. Inspect the current RAIN source code and manifest.
3. Inventory existing RAIN menu actions and their real implementations.
4. Classify each candidate feature as Existing, Missing, Needs Extension, Platform-Limited, or External-Service-Dependent.
5. Check relevant Android, WebView, and dependency constraints.
6. Produce a concise gap-analysis report.

**Deliverable:** Research findings and Existing/Missing/Needs-Extension matrix.

### Phase 2 — Technical Specification and approval
1. Define menu structure, ordering, labels, icons, and states.
2. Define each action's behavior and navigation destination.
3. Specify submenus and supporting screens.
4. Identify affected existing files/classes and integration points.
5. Document dependencies, permissions, data handling, and platform limitations.
6. Define acceptance criteria for each approved feature.
7. Submit the complete specification to CEO/PM.

**Deliverable:** Approved Technical Specification. No implementation begins before approval.

### Phase 3 — Menu UI
1. Implement the approved menu container and layout.
2. Implement quick-action row and menu items.
3. Implement approved submenu/navigation behavior.
4. Support relevant Android screen sizes and accessibility needs.

**Deliverable:** Approved menu UI connected to the app.

### Phase 4 — Existing feature integration
1. Integrate tab actions.
2. Integrate bookmarks.
3. Integrate history.
4. Integrate downloads.
5. Integrate protection and permissions.
6. Integrate settings and RAIN-specific actions.

**Deliverable:** Existing RAIN features accessible through the new menu without unintended regressions.

### Phase 5 — New feature implementation
Implement only features explicitly included in the approved Technical Specification, such as Find in Page, Reading Mode, Translate Page, Site Controls, Print, Save, and Share.

**Deliverable:** New features that meet their approved behavior and acceptance criteria.

### Phase 6 — Consolidated verification and handoff
Perform one proportionate verification pass after the planned implementation work is integrated:
- Verify each changed or newly added menu action against its acceptance criteria.
- Verify existing integrations only where they were affected by the changes.
- Check relevant build/package output and high-impact error paths.
- Record failures and fix only the affected areas, then perform focused re-checks.

Do not create redundant per-phase test cycles or retest untouched functionality without a concrete risk or change that justifies it. Do not repeat equivalent checks merely to increase test count.

**Deliverable:** Concise verification report and handoff summary.

## 4. Master Task Tracker

The table below is the single source of truth for task status. Task IDs are stable and must be reused in reports, commits, PR descriptions, and follow-up work.

Status definitions:
- **Not started** — no work completed.
- **In progress** — work is actively underway.
- **Blocked** — work cannot proceed; record the reason.
- **Awaiting approval** — requires CEO/PM decision.
- **Completed** — deliverable has been produced and its completion is verified.
- **On hold** — intentionally paused.

| Task ID | Phase | Task | Initial status | Completion evidence / notes |
|---|---|---|---|---|
| P1-01 | Research | Survey current Chrome Android menu and behavior | Completed | Chromium Android menu strings and Google Chrome Android Help reviewed 2026-11-29; see research report |
| P1-02 | Research | Inspect RAIN source, manifest, and current menu actions | Completed | Relevant MainActivity, menu/layout, tab, repository, permission, download, manifest, and Gradle sources inspected; see research report |
| P1-03 | Research | Build Existing / Missing / Needs-Extension matrix | Completed | Initial matrix recorded in docs/RAIN_BROWSER_CHROME_LIKE_MENU_RESEARCH.md |
| P1-04 | Research | Check Android, WebView, permissions, and dependencies | Completed | Initial feasibility checked against compileSdk/minSdk/targetSdk 36 and Android/WebView APIs; see research report |
| P1-05 | Research | Complete research and gap-analysis report | Completed | docs/RAIN_BROWSER_CHROME_LIKE_MENU_RESEARCH.md added; source inspection is read-only, not runtime verification |
| P2-01 | Specification | Define menu structure and item ordering | Completed | CEO approved Bottom Sheet, quick-action row, and menu section order; recorded in docs/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md |
| P2-02 | Specification | Define quick actions, icons, and states | Completed | CEO approved quick-action row, contextual states, and local Vector Drawables; no external icon dependency |
| P2-03 | Specification | Define behavior for every menu action | Completed | M-01 through M-30 action/behavior matrix finalized, including state, failure handling, Recently Closed Tabs, and Tab Groups |
| P2-04 | Specification | Define submenus and supporting screens | Completed | Bottom Sheet, menu navigation map, Downloads actions, Clear Data flow, Saved Pages library, bookmark management, and site panels specified |
| P2-05 | Specification | Define dependencies, permissions, and limitations | Completed | Platform/privacy/dependency constraints finalized; Translate and Reading Mode deferred; Android/WebView limitations documented |
| P2-06 | Specification | Complete Technical Specification and acceptance criteria | Completed | Finalized docs/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md; CEO decisions recorded; AC-01–AC-29 defined |
| P2-07 | Approval | Submit specification for CEO/PM approval | Completed | CEO explicitly approved the complete Technical Specification and authorized source-code implementation on 2026-11-29 |
| P3-01 | UI | Implement approved menu container and layout | Completed — implementation and CI; Phase 6 verification pending | Added `BrowserMenuSheet.kt`: dependency-free bottom Dialog, bottom gravity, rounded surface, scrollable sections, and close behavior. Connected through `MainActivity.kt`. Android Build run #608 (`46322410459`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Device acceptance is deferred to consolidated Phase 6; development continues using source review and CI. |
| P3-02 | UI | Implement approved quick-action row | Completed — implementation and CI; Phase 6 verification pending | Back/Forward/Share/Bookmark are wired with contextual enabled states and local vector assets; English/Thai labels are present. Android Build run #608 (`46322410459`) passed all CI stages for the implementation branch. Device acceptance is deferred to consolidated Phase 6; development continues using source review and CI. |
| P3-03 | UI | Implement approved menu items and submenus | Completed — implementation and CI; Phase 6 verification pending | Share Page, Site Information, Find in Page, Print Page, Clear Browsing Data, and current-origin Site Permissions are implemented with the approved category, warning, async-result, and unsupported-state handling. Android Build run #608 (`46322410459`) passed all CI stages for the implementation branch. Device acceptance is deferred to consolidated Phase 6; development continues using source review and CI. |
| P3-04 | UI | Support Android screen sizes and accessibility | Completed — implementation and CI; Phase 6 verification pending | 2026-11-30: updated `BrowserMenuSheet.kt` in source commits `eb7af61c353a412e17fe2df4661410b4a81e09c0` and `5c6c2d7cddb54295c1d465ac6e92f8f5517d1d6e`: quick actions wrap into two rows when available width is constrained or system font scale is large; labels can use two lines; quick-action cells, header, section headings, and menu items can grow with scaled text; menu rows retain minimum 48dp touch height; quick-action child icon/label are hidden from accessibility traversal so the action is announced once by its parent. The first CI attempt #613 (`46327757123`) exposed invalid Android View size property names (`minHeight`/`minWidth`); corrected to `minimumHeight`/`minimumWidth` in source commit `6ccfda59d55401d47fa20d5db386302a03615b44`. Android Build run #661 (`46330746366`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke for the corrected responsive implementation. Device acceptance is deferred to consolidated Phase 6. |
| P3-05 | UI | Define and implement shared RAIN Kawaii Popup visual system based on CEO reference image | Completed — implementation and CI; Phase 6 verification pending | Added `RainAlertDialogBuilder.kt` with reusable mascot/decorative header and per-action button styling; added `ic_popup_mascot.xml`, `rain_popup_background.xml`, and `RainAlertDialogTheme` with cream rounded surface, dimmed backdrop, dark readable text, and pastel blue/pink actions. Source commits: `3398dc32d2c574d233dbea2f1ffae8518d281296`, `a6d5da12055dcd94ca696f149b558637146e5f5f`, `8ccf160d9f466e5da428db1bab5996c750cd83ff`, `5dbd37008514f56315e835d10ffd88a598eac0bb`, `4d4a49e6cab704f68591b5a56600800736e4cbc8`, `f9484db874285337f5eaf11aff5e96e827ef7752`, `6d1be6d4dab7ec6dfc27bb091d79db7bdd314119`, `37bd349abd9cbeee738c9472b9c3b248d07423d7`, `d705e3025b9b936e8a0749a956587c6548f5402c`, `8bca3ecc2caef4a399cc07221b645d145091a88c`. Added dedicated rounded pink/blue button backgrounds and theme-level positive/negative button styles so dialogs remain styled even when callers install their own OnShowListener. Android Build run #580 (`46312651274`) failed at Kotlin compilation: `RainAlertDialogBuilder` was unresolved in `VideoLibraryActivity.kt` and `UpdateGateActivity.kt` because those Activities are in subpackages. Added the missing explicit imports in commits `342541591dfc67249e863a47f0de8531cd07112b` and `d423145ef6500e0f5098d2a583dda00273d46cb9`. Added missing imports in `VideoLibraryActivity.kt` and `UpdateGateActivity.kt` (`342541591dfc67249e863a47f0de8531cd07112b`, `d423145ef6500e0f5098d2a583dda00273d46cb9`). Android Build run #583 (`46315030274`) completed successfully against commit `d423145ef6500e0f5098d2a583dda00273d46cb9`: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests all passed. Device acceptance is deferred to consolidated Phase 6. |
| P3-06 | UI | Migrate all app-owned dialogs/popups to the approved shared visual system | Completed — implementation and CI; Phase 6 verification pending | Migrated all inspected native AlertDialog builder call sites: 51 in `MainActivity.kt`, 4 in `library/VideoLibraryActivity.kt`, 5 in `update/UpdateGateActivity.kt`, and 1 in `TabOverviewDialog.kt` (61 total). Also restyled the custom `BrowserMenuSheet` with cream/pastel colors, mascot/decorations, and stronger dimming. Existing dialog messages, callbacks, list/input/progress content, and button semantics are retained. PrivateBrowsingActivity, VideoPlayerActivity, and SavedPageViewerActivity were inspected and had no app-owned AlertDialog instances (toasts/normal page UI only). Android permission/system dialogs and website-rendered page content remain outside app control. Android Build run #583 (`46315030274`) passed all CI stages on the corrected source commit `d423145ef6500e0f5098d2a583dda00273d46cb9`. Device acceptance is deferred to consolidated Phase 6. Source commits include `92b8147b65ebb2022ecd5d47049215e928daab5f`, `e743ef87203a6e893aea188657745065b4ec2b85`, `79a65b51b7604f531a776eb67d88037db321a45f`, `206394af5dbe394d308cb3fd1486e730d08ea606`, and `4ab8db1e8c8fb8028189336c45471d13860e42f6`. |
| P4-01 | Integration | Integrate tab and private-browsing actions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: BrowserMenuSheet routes New Tab to the existing create-tab action, New Private Tab to the existing `PrivateBrowsingActivity` process boundary, and Tabs Overview to the existing tab dialog/count. Recently Closed Tabs remains a separate action. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-02 | Integration | Integrate bookmarks | Completed — implementation and CI; Phase 6 verification pending | Extended existing `BookmarkRepository` with validated update, folder listing/creation/rename APIs; added additive `bookmark_folders` SQLite migration (DB version 4); added bookmark edit and folder management dialogs with Thai/English resources; added repository tests for editing, moving, folder creation/rename and duplicate/default-folder guards; migration test now verifies folder table creation while preserving existing rows. Commits: `ced87eba1c163b2d29e53b5501c39e7e6c792e86`, `61a9028835af16d52a1ebdffd325427fbe5bb4f8`, `9fd730c004763ae3cc1c302c7a232b02c607051e`, `89f871a3914649e490815443a8dd516689db1e1b`, `effecb25806df2c1da5b87d6cde7f817d200970b`, `c92e55a81b67d63dfa518513db5f9af0026404be`, `48bbb87d2549698203058f65eb95ee097f221f52`, `a38a58b0356746054bda6b052dad63ba94c07ecb`. Android Build run #551 (`46308651751`) passed Unit Tests and all other CI stages for the implementation branch; device acceptance is deferred to consolidated Phase 6. |
| P4-03 | Integration | Integrate history | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: the menu History item routes through the existing `history_button` handler to `showHistoryDialog()`; no duplicate history repository was introduced. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-04 | Integration | Integrate downloads | Completed — implementation and CI; Phase 6 verification pending | Normal web downloads use Android DownloadManager and remain separate from VideoRepository/VideoLibrary. `DownloadRepository` queries entries and persists dismissed IDs in additive `dismissed_downloads` (SQLite v7→v8). Downloads menu provides list/details/open, status/source/type/progress/reason/date, missing-file detection, confirmed cancellation, metadata-only Remove Entry (file preserved), and separately confirmed Delete File. File open uses content URI read grant. Thai/English resources and migration/repository tests included. Source commits include `e100aa9f`, `fd087fe8`, `7e6e4b1e`. Android Build run #666 (`46331362145`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Physical-device DownloadManager/file-provider checks remain in consolidated Phase 6.
| P4-05 | Integration | Integrate protection and permissions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: Protection routes to the existing protection dialog; Site Permissions opens the current-origin supported-permission flow, while the separate all-site permissions manager remains reachable through its existing action. Unsupported website notifications are not presented as functional controls. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-06 | Integration | Integrate settings and RAIN-specific actions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: Settings, Search Engine, Video Detection, and Video Downloads route to their existing RAIN handlers/destinations. Video Library remains distinct from general browser Downloads. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P5-01 | New features | Implement Find in Page, if approved | Completed | Implemented query field, asynchronous match count, previous/next navigation, and match cleanup on close; source implementation recorded in P3-03. Build/runtime verification pending. |
| P5-02 | New features | Implement Translate Page | On hold | Explicitly deferred by CEO on 2026-11-29; no implementation or placeholder in this project scope |
| P5-03 | New features | Implement Reading Mode | On hold | Explicitly deferred by CEO on 2026-11-29; no implementation or placeholder in this project scope |
| P5-04 | New features | Implement Site Controls, if approved | Completed — implemented under P3-03/P4-05; Phase 6 verification pending | Site Information and current-site supported permission controls (camera, microphone, location, revoke, unsupported-state handling) are implemented under P3-03 and integrated under P4-05. No separate duplicate Site Controls screen is being added. |
| P5-05 | New features | Implement Print Page, if approved | Completed | WebView print adapter integrated with Android PrintManager; unavailable service and failure paths handled; source implementation recorded in P3-03. Build/runtime verification pending. |
| P5-06 | New features | Implement Save Page, if approved | Completed — implementation and CI; Phase 6 MHTML/provider verification pending | CEO approved investigation of A. Implemented isolated Viewer Activity and non-exported read-only ContentProvider; SavedPageRepository creates content:// URIs only for registered UUIDs and canonical app-private archive files. Provider rejects non-read modes, unknown paths/IDs, query/fragment, directory listing, and mutation. Viewer has JavaScript/DOM storage disabled, allowFileAccess=false, allowContentAccess=true only on this Viewer, mixed content blocked, Safe Browsing enabled, network loads blocked, all navigation denied, and only the exact archive URI is allowed through request interception. Normal WebViewFactory no longer handles MHTML through WebViewAssetLoader; normal BrowserSecurityPolicy remains unchanged. Static source review on 2026-11-30 confirmed provider/repository path checks and reviewed MainActivity save/open flow; WebViewFactory call sites remain MainActivity and PrivateBrowsingActivity. Android Build run #551 (`46308651751`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. These CI checks do not prove target-provider MHTML rendering or embedded-resource behavior; device acceptance is deferred to consolidated Phase 6. Source commits: 2678851a6f1c10fa4130830c559181a13bc82f18, 12db3102f665603163c5870afb9302626aa2e42a, e919751b1d1f22d1ad24cbcc7099cd813a8f2db6, a4df35df9c88d55e7c09e2191fb2901d13d616d4, ee10f32bfde4acb9b8a13bdad9853fc333d17117, 75527c0880576e3e88ebeed09518575a35cc9069, 50ebdf0e4a1342822ba8f874afbbe78dba5ea83b, a400ffc2962e390cf8ba1230ce1e60e72e70c66d, 0325fb6253bdec057d317464e47dc75e8479d4dc, 4ed4a1b54404980423f5e90243d3ba08c66f26be. Test/cleanup commits: bba7bbc3c9036c89a781726ec539a099dc32c45b, 4776cf9c81384d996c68ff8a7408077e1526d4a1, b690e8d32ca5478c0c7dd66a0d25feb057e0bd3b. Draft PR #71 opened for validation only (not merged). Existing Android Build workflow run `46307857379` completed with failure on 2026-11-29: `:app:compileDebugKotlin` reported four unresolved `singleLine` references in `MainActivity.kt` at lines 942, 1775, 1780, and 1785. Unit tests and Android 16 instrumentation were skipped because compilation failed. Fixed all four assignments by using `isSingleLine = true` in commit `f697f79c1015482634f83e487cad35e590c108c3`; Android Build run #551 (`46308651751`) subsequently passed all CI stages after the earlier compile failure was fixed. Physical-device MHTML/provider verification remains pending. The signed-release workflow does not listen to pull_request events. No Official APK was created or published. Initial CI compile failed due to four invalid `singleLine` assignments; fixed in `f697f79c1015482634f83e487cad35e590c108c3`. Android Build run #551 (`46308651751`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke; target WebView MHTML/provider validation remains pending. Physical-device provider access, MHTML rendering, embedded resources, offline behavior, and negative-access cases remain pending. MHTML compatibility, embedded-resource behavior, navigation/request filtering, and provider access must pass on target Android WebView before acceptance.
| P5-07 | New features | Implement Share Page, if approved | Completed | Current page title and URL shared through Android Sharesheet; source implementation recorded in P3-03. Build/runtime verification pending. |
| P5-08 | New features | Implement other specifically approved features | Not applicable — no additional features approved | No additional feature beyond the approved Technical Specification has been authorized under this placeholder task. Do not invent or add scope. |
| P5-09 | New features | Implement Recently Closed Tabs | Completed — implementation and CI; Phase 6 verification pending | CEO approved retention of 10 entries / 30 days, explicit normal-tab closes only, no Private Browsing, separate RecentlyClosedRepository; source and tests are on feature branch; Android Build run #564 (`46310373912`) completed successfully, including lint, Debug APK build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests. Device UI acceptance is deferred to consolidated Phase 6 |
| P5-10 | New features | Implement Tab Groups | Completed — implementation and CI; Phase 6 verification pending | Persistent `TabGroupRepository` and SQLite v8→v9 migration; `groupId` in `BrowserTab`/`TabSessionEntry` persists membership with session restoration. UI supports create, add/move tabs, view/open members, remove from group, rename, ungroup without closing tabs, and close whole group with confirmation; closing group members records normal tabs in Recently Closed. Empty groups are pruned. Thai/English resources and repository/session/migration tests are included. Source commits include `64212a07`, `aa08fd98`, `5defe888`, `8478de58`, `f548ed5a`, `45d18ae7`, `bc29eb73`. Android Build run #666 (`46331362145`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Physical-device UI/process-restoration checks remain in consolidated Phase 6.
| P5-11 | Reliability | Restore the exact open-tab session like Chrome | Completed — implementation and CI; Phase 6 verification pending | User explicitly requested Chrome-like tab behavior. Added dedicated TabSessionRepository separate from ResumeRepository and RecentlyClosedRepository; exact snapshots replace the previous snapshot and preserve active tab, desktop mode and serialized WebView back/forward state (bounded to 512 KiB per tab), while excluding non-web/credential URLs. MainActivity saves after tab creation/selection/closure, navigation start/finish, title changes, permission-driven WebView recreation and onPause; restoration first attempts WebView.restoreState and falls back to the saved URL if state is absent or rejected. Restored desktop settings are applied before WebView.restoreState in both persisted-session and savedInstanceState restoration paths (follow-up commit `5d838488ce20a019c7f779f07ee566c4d41554da`). SQLite v6→v7 migration adds tab_session. Android Build run #605 (`46321286168`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests on commit `b058989af79b721cc9d1c55906d7411f14bb7f0f`. Follow-up Android Build run #608 (`46322410459`) passed all stages for commit `5d838488ce20a019c7f779f07ee566c4d41554da`: lint, Debug APK build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Source review confirms persistence tasks are serialized through a single-thread executor and queued writes are allowed to drain on Activity destruction. Device verification is deferred to consolidated Phase 6; the consolidated checklist retains process/app removal from Recent Apps, closing a tab without it reappearing, active tab, desktop mode, Back/Forward history, and Private Browsing exclusion. |
| P3-07 | UI | Implement shared Neon visual foundation and replace cream Popup/Dialog system | Completed — implementation and CI; Phase 6 verification pending | Shared Neon color tokens and dialog theme replace the previous cream/pastel popup system. Added cyan/pink action styling and mascot vector; applied `RainNeonEditText` through the AlertDialog theme so dialog inputs use readable Neon text, hint, tint and minimum height. Existing dialogs retain their content/callbacks. Android Build run #693 (`46335214556`) passed all CI stages for the pre-input-style revision; the new input-style revision is included in the current CI validation. Phase 6 visual/device acceptance remains pending. Source commits: `6f0fa4eb686161bd0e21511f2959421f9cafe21e`, `de6ee330336087f1ea0b729b5d11def16e63f0d7`.
| P3-08 | UI | Restyle browser shell, menu, tabs, Recently Closed Tabs, and Tab Groups | Completed — implementation and CI; Phase 6 verification pending | Main browser chrome/address field, menu Bottom Sheet, tab overview cards, Recently Closed Tabs and Tab Groups use the shared Neon system; Recently Closed/Tab Groups use the shared Neon AlertDialog theme while preserving actions and data behavior. Private Browsing shell now includes local mascot artwork, responsive header, themed address input and controls with Thai/English resources. Android Build run #693 (`46335214556`) passed all stages for the earlier shell revision; latest Private Browsing updates are included in current CI validation. Phase 6 visual/device acceptance remains pending. Source commits include `6f0fa4eb686161bd0e21511f2959421f9cafe21e`, `906d89c92d0af59bffa11022b5bb62be6b2537be`, `a07e1d003e8128d6d42dfaa75d4f8dc0eded8218`, and `5b40aa82cc5f4deacc3c7e1ec37506e75547d145`.
| P3-09 | UI | Restyle Bookmarks, History, Downloads, and Saved Pages screens | Completed — implementation and CI; Phase 6 verification pending | Bookmarks, History, Downloads, and Saved Pages library/action/confirmation/empty-state surfaces are implemented through `MainActivity.kt` AlertDialogs and inherit the shared Neon theme. Dialog text inputs use the new `RainNeonEditText` theme style. Repository operations, download semantics, Saved Pages provider isolation, and confirmations are unchanged. Phase 6 visual/device acceptance remains pending; latest style revision is included in current CI validation.
| P3-10 | UI | Restyle remaining app-owned screens and dialogs | Completed — implementation and CI; Phase 6 verification pending | Source inventory covered MainActivity browser/settings/dialogs, PrivateBrowsingActivity, VideoLibraryActivity, VideoPlayerActivity/RainPlayerView, UpdateGateActivity, TabOverviewDialog and SavedPageViewerActivity. App-owned controls use Neon colors/styles; Settings and feature management use shared dialogs. SavedPageViewer renders archived website content and remains unchanged by design; Android system dialogs and website-rendered content are excluded by spec. Phase 6 visual/device acceptance remains pending; current CI validates latest Private Browsing/dialog style changes.
| P3-11 | UI | Integrate local artwork and complete cross-app visual/accessibility audit | Completed — source audit; Phase 6 verification pending | Reused locally packaged mascot vector in shared app-owned popup/menu surfaces and Private Browsing header; Neon toolbar/address/button/popup drawables provide the angular cyan/magenta frame language without external runtime dependencies. Source audit covered all app-owned Activities and custom Views identified in the implementation tree, shared dialogs, feature lists/empty states, and browser/tab surfaces. Dialog inputs inherit readable Neon text/hint/tint and minimum height; existing controls retain touch sizing and scroll containers. Website-rendered content and Android system-owned UI remain untouched. Android Build run #702 (`46339866982`) passed all stages for source commit `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Phase 6 device/accessibility acceptance remains pending. Phase 6 remains mandatory for actual visual contrast, TalkBack, font-scale and device layout acceptance.
| P6-01 | Verification | Verify changed/new actions against acceptance criteria | Prepared — not executed | Execute independent Phase 6 batches A–E from `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md`; do not infer device acceptance from CI. |
| P6-02 | Verification | Verify affected existing integrations | Prepared — not executed | Includes tabs/session, bookmarks/history, DownloadManager, permissions, print/share/find-in-page and RAIN video integrations. See consolidated checklist. |
| P6-03 | Verification | Check relevant build output and high-impact error paths | CI passed; device error-path checks prepared | Android Build #702 passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Physical checks for redirects/popups, missing downloads, provider denial, MHTML and process restoration remain unexecuted. |
| P6-04 | Handoff | Record final results and acceptance status | Prepared — not executed | Record batch outcomes, device/OS/WebView, evidence, defects and focused re-checks in `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md`; produce final handoff only after execution. |

## 5. Task tracking and anti-duplication rules

1. Check this tracker before starting any task.
2. Every task must have a Task ID. Do not create a second task for work already represented by an existing ID.
3. When new scope is discovered, add a new task or subtask before starting it; link it to the parent task.
4. Update the tracker immediately after each task is completed, blocked, or otherwise changes status.
5. Every completion update must record: Task ID, status, work performed, deliverable or evidence, files changed (if any), issues/limitations, and next eligible task.
6. Preserve completed task history. Do not reset completed work to Not started; create a follow-up task for new work.
7. If a task is only partially completed, keep it In progress and state what remains.
8. Do not mark research, code, or verification complete without evidence.
9. Keep the tracker in this document current in each subsequent project-plan PR update.
10. Do not begin implementation while P2-07 is awaiting approval.

## 6. Roles and approvals

**CEO**
- Sets project direction and makes final scope decisions.
- Approves the Technical Specification and material changes.

**Project Manager**
- Breaks approved scope into tasks, sequences work, and checks completeness.
- Maintains project-level decisions and approval records.

**Developer**
- Inspects and implements only approved specifications.
- Reports changed files, results, limitations, and task status.
- Must stop and ask when requirements are ambiguous or conflict with existing architecture.

## 7. Non-negotiable project constraints

- Do not change the existing Android Keystore.
- Do not change the existing Signing Certificate.
- Do not change the existing Release Workflow without explicit approval.
- Do not merge any PR without explicit approval.
- Do not create or publish an Official APK without explicit approval.
- Do not modify unrelated project features or architecture without approval.
- Do not claim silent installation or platform capabilities that Android does not grant.
- Do not implement mock functionality in place of a working feature.
- Preserve existing RAIN functionality unless a change is explicitly approved.

## 8. Verification approach — minimum sufficient testing

Testing is intentionally consolidated to avoid unnecessary work:
- One integrated verification pass after the approved implementation scope is complete.
- Cover changed/new behavior and existing components directly affected by those changes.
- Do not retest untouched functionality without a specific risk, dependency, or observed failure.
- When a defect is fixed, re-check the affected behavior rather than restarting the entire test cycle.
- Do not run duplicate checks or separate test cycles for each phase without a technical reason.

This approach reduces redundant effort; it does not waive checks needed to confirm changed functionality or prevent material regressions.

## 9. Current project state

- Phase 1 Research & Gap Analysis completed on 2026-11-29.
- Research evidence: `docs/RAIN_BROWSER_CHROME_LIKE_MENU_RESEARCH.md`.
- Source inspection was read-only against `main`; no app source code or runtime behavior was changed or tested.
- P1-01 through P1-05 are Completed with evidence recorded in the Master Task Tracker.
- CEO approved all 11 Technical Specification direction decisions on 2026-11-29. The approved decisions are recorded in docs/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md.
- P2-01 through P2-06 are Completed; final specification contains AC-01 through AC-29.
- P2-07 was explicitly approved by CEO on 2026-11-29; source-code implementation is authorized.
- P3-01 through P3-03 are Completed for implementation and CI. Android Build run #608 (`46322410459`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Physical-device acceptance is deferred to consolidated Phase 6.
- P3-03 includes Share Page, Site Information, Find in Page, Print Page, Clear Browsing Data, and current-origin Site Permissions; implementation and CI are complete. Physical acceptance is deferred to Phase 6.






- **2026-11-30 Phase 6 preparation:** Compared `main` with `feature/chrome-like-menu-implementation` (feature branch is 199 commits ahead, 0 behind; 43 files differ in the comparison) and confirmed PR #71 remains open/Draft with head `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`. Added `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md` with five parallel batches: UI/accessibility, navigation/security, tabs/session, data/storage, and RAIN integrations. Destructive Clear Browsing Data tests are isolated from session/archive checks. Physical-device tests are still not run. P6-01..P6-04 are now marked prepared, not executed.
- **2026-11-30 CI #702 result:** Passed. Run `46339866982` for source commit `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a` completed successfully. All workflow steps passed: Android SDK/Gradle validation, Lint + Debug APK build, Unit Tests, KVM acceleration, Android 16 Instrumentation, and install-launch smoke. This validates the latest committed-URL session persistence and preceding Neon UI source batch. It does not replace physical-device, real-world redirect/popup, visual, TalkBack, or font-scale acceptance in Phase 6. No PR merge or Official APK publication.


> Historical progress notes below preserve the decision trail. Older statements that Downloads/Tab Groups/Neon work were in progress or CI #702 was pending are superseded by the current tracker rows and the CI #702 result above.
- **2026-11-30 Neon visual source audit:** P3-07 through P3-11 source implementation and source-level coverage review are complete. The shared Neon theme covers app-owned dialogs and inputs; browser shell, tab cards, Recently Closed/Tab Groups, bookmarks/history/downloads/saved pages, settings, Private Browsing, Video Library/Player and Update Gate have been reviewed. Local mascot and frame/button/address assets are integrated. Website page content and Android-owned dialogs remain intentionally unchanged. Current implementation tracker: 37/43 applicable tasks (86.0%); only the pre-existing P4/P5 integration task and consolidated Phase 6 verification/handoff remain. Latest source commit `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a` is awaiting CI run #702 (`46339866982`).
- **2026-11-30 implementation review closure:** P4-04 Downloads and P5-10 Tab Groups source flows were re-reviewed. Downloads correctly distinguishes metadata-only dismissal from DownloadManager file deletion, and requires confirmation before deleting a completed file; Tab Groups preserve membership in tab-session storage and support group management/close flows. Both tasks are now marked implementation+CI complete based on Android Build run #666 (`46331362145`); device acceptance remains in Phase 6. This brings the tracker to 36/43 applicable tasks (83.7%), with P3-11 asset/accessibility audit and Phase 6 still outstanding. Latest code follow-ups remain under CI #702.
- **2026-11-30 committed-URL persistence follow-up:** Further source review found `saveTabSession()` still read transient `WebView.url` when serializing session and Resume entries, which could persist the blocked destination even after the address-bar fix. Updated it to persist `BrowserTab.url` (the last committed URL), and serialize WebView back/forward state only when `WebView.url` exactly matches that committed URL. This also keeps the manual Resume list aligned with the visible page. Source commit: `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`. CI pending; target-device redirect/popup verification remains in Phase 6.
- **2026-11-30 Neon UI follow-up:** Android Build run #696 (`46336343385`) completed successfully for URL commit `f8edcc8192ebaff405af96068f4e8c9c83087cba`, including Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Subsequent visual batch localized Private Browsing labels in Thai/English, integrated the local mascot into its header, improved address/control spacing and touch sizes, and applied a shared Neon EditText style to app-owned dialogs. Source commits: `906d89c92d0af59bffa11022b5bb62be6b2537be`, `a07e1d003e8128d6d42dfaa75d4f8dc0eded8218`, `5b40aa82cc5f4deacc3c7e1ec37506e75547d145`, `de6ee330336087f1ea0b729b5d11def16e63f0d7`. Latest CI for this follow-up batch is pending; do not treat it as passed until complete.
- **2026-11-30 URL mismatch fix:** MainActivity previously assigned `tab.url` in `onPageStarted`, before a navigation was committed. This could leave the address field showing a destination even when WebView continued displaying the previous page after navigation interception. Removed the early URL assignment; `onPageFinished` remains the commit point for `tab.url`, history and session snapshot. The browser-home detection now also uses the committed `tab.url`, avoiding use of a transient `WebView.url`. Cross-site confirmation and NavigationGuardPolicy are unchanged. Source commit: `f8edcc8192ebaff405af96068f4e8c9c83087cba`. CI for this fix is pending; do not treat it as verified until a run completes. Device verification remains in Phase 6.
- P5-06 Saved Pages implementation and automated CI are complete. Android Build run #551 (`46308651751`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. The isolated Viewer and non-exported read-only ContentProvider retain the approved security restrictions. MHTML rendering, embedded resources, offline behavior, and provider negative-access cases are deferred to consolidated Phase 6. PR #71 remains Draft and unmerged; no Official APK or release workflow was changed.
- P5-10 Tab Groups implementation is in progress. Group membership is stored with the tab session so groups can be restored without replacing TabManager or changing tab identity. Group management supports create/select members, add/move members, remove individual members, view/select members, rename, ungroup, close an entire group with confirmation (each normal tab is recorded in Recently Closed), and automatic removal of empty group metadata. CI run #661 passed all stages for the preceding implementation revision; run #666 is validating the latest dialog-transition and Downloads changes.
- P4-04 general Downloads integration is in progress. It reuses Android DownloadManager rather than treating video downloads as general downloads; app-only entry dismissal is stored separately so Remove Entry does not delete the downloaded file, while Delete File and cancellation of partial downloads require confirmation. Completed-but-missing/inaccessible files are shown distinctly; open/remove errors are handled. Android Build run #661 passed all stages for the preceding revision; run #666 validates the latest menu-order and error-path adjustments. Physical-device acceptance is deferred to Phase 6.
- P3-04 responsive/accessibility implementation is complete. Implementation commits `eb7af61c353a412e17fe2df4661410b4a81e09c0`, `5c6c2d7cddb54295c1d465ac6e92f8f5517d1d6e`, and `6ccfda59d55401d47fa20d5db386302a03615b44` wrap quick actions on constrained widths/large font scales, permit multi-line labels and content-driven heights, and retain minimum touch-target sizing. Android Build run #661 (`46330746366`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Device acceptance is deferred to consolidated Phase 6.
- P5-11 Chrome-like tab session restoration implementation and CI are complete. It uses a dedicated exact-snapshot TabSessionRepository separate from ResumeRepository and RecentlyClosedRepository, preserves active tab, Desktop Mode, and bounded WebView back/forward state, and falls back to URL restoration if serialized state cannot be restored. Android Build run #608 (`46322410459`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Process-death restoration, no-reopen-after-close, active tab, Desktop Mode, Back/Forward, and Private Browsing exclusion are consolidated Phase 6 checks.
- P5-09 Recently Closed Tabs implementation and CI are complete: dedicated repository, 10-entry cap, 30-day expiry, explicit normal-tab close only, no Private Browsing, restore/delete/clear UI. Android Build run #564 (`46310373912`) passed all stages. Device acceptance is deferred to consolidated Phase 6.
- P4-02 Bookmark Management implementation and automated CI are complete. Edit, rename, move, create-folder, and folder rename use the existing BookmarkRepository and additive SQLite migration; Android Build run #551 (`46308651751`) passed. Device acceptance is deferred to consolidated Phase 6.
- No Official APK is authorized for creation or publication.

**Next step:** Implementation and source-level Neon audit are complete for the approved scope. Execute one consolidated Phase 6 acceptance pass using `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md`. Run independent batches A–E in parallel where they do not share destructive state; keep Clear Browsing Data isolated from session/archive tests. Record device/OS/WebView versions, evidence, defects and focused re-checks. Translate Page and Reading Mode remain deferred. No PR merge or Official APK creation/publication is authorized.

---

**End of document**


---

## 10. New workstream — RAIN Homepage Redesign (2026-11-30)

**Status:** Specification drafted; awaiting CEO/PM approval. No implementation is authorized yet.

- Technical specification: `docs/RAIN_HOMEPAGE_REDESIGN_TECHNICAL_SPEC.md`.
- Dedicated documentation branch: `docs/rain-homepage-redesign-spec`.
- Source baseline to inspect before implementation: `feature/chrome-like-menu-implementation`.
- Confirmed content selections:
  1. Google normal homepage.
  2. SIAMSPORT latest sports news.
  3. Investing.com stock board and stock charts.
  4. Windy local weather: today first, then 7-day forecast.
  5. GLO official lottery results during the 29th-of-previous-month–3rd and 15th–18th date windows, plus The Verge technology news in Thai.
  6. Thai and US gold prices, plus THB/USD exchange rate.
- Existing approved Cyberpunk Neon Kawaii theme remains the visual system for all RAIN-owned dashboard UI.
- Critical provider gates: Windy's production Point Forecast API is not the free randomized test tier; its published Professional plan currently lists €990/year and terms impose strict use/key/attribution/redistribution conditions. Investing.com states it has no public API and directs developers to official embeddable widgets. Translation provider/cost/privacy and news-feed republication rights remain undecided. No paid service, new backend, translation provider, secret, scraping path or dependency is approved by this planning request.
- Before implementation: obtain explicit decisions on provider/licensing gates, translation provider, stock instruments/timeframe, proposed layout/order, and refresh/card limits; inspect exact current source integration points.
- GitHub implementation progress for the existing Chrome-like Menu project is unchanged by this new planning work. Physical-device acceptance remains a separate workstream. Do not alter the existing percentage denominator without reconciling the tracker.
- No source code, manifest, dependencies, app identity, Keystore, Signing Certificate, release workflow, PR merge, Official APK or GitHub Release was changed/authorized by this planning task.


---

## 11. CEO clarification — RAIN Homepage provider independence and zero-cost rule (2026-11-30)

- The homepage requirement is defined by the six agreed information categories, not by fixed websites. SIAMSPORT, Investing.com, Windy and The Verge are examples/candidates only; suitable free and permitted alternatives may be selected. Slot 6 is gold prices and currency, not football news.
- Total operating cost must be zero. No paid plan, subscription, paid API, metered service, paid translation or hidden-cost dependency may be added.
- GLO remains the authority for lottery results, but the presentation/data access path may use any suitable official free channel.
- Technology and football news must be shown in Thai; prefer Thai-language sources and use translation only if a fully free, lawful and privacy-safe method is available.
- Provider choices must remain replaceable; source changes must not require redesigning the dashboard or changing the agreed information shown.
- Before implementation, research and compare free sources for accuracy, freshness, reliability, mobile compatibility, terms, attribution and privacy. If no qualifying source exists for a category, report the limitation and use a transparent fallback rather than incurring cost or scraping restricted content.
- This clarification updates the homepage specification only; Chrome-like Menu progress and its denominator remain unchanged. No app source code or release settings are authorized by this clarification.


---

## 12. RAIN Homepage — free-source research and integration gate (2026-11-30)

**Status:** Initial source research completed; strictly non-commercial distribution confirmed by owner (2026-11-30); remaining provider/source and implementation decisions are pending. This is a separate workstream and does not change the Chrome-like Menu denominator.

- Research report: `docs/RAIN_HOMEPAGE_FREE_SOURCE_RESEARCH.md`.
- Updated product rule: the six information categories are fixed; websites/providers are replaceable examples only. Total operating cost must remain zero.
- Weather: TMD publishes free 7-day province forecasts and public RSS/API resources. Its own terms permit non-commercial public display with attribution; commercial redistribution needs permission. TMD's high-resolution coordinate API requires OAuth and must not expose private tokens in the APK. Open-Meteo is also free only for non-commercial API use. See research report.
- Technology news: Blognone is a qualifying Thai-language candidate under CC BY 3.0, requiring author username and original-link attribution. Avoid images until their rights are verified.
- Sports/football: no Thai-language feed has yet been confirmed as licensed for in-app republication. Sanook's official RSS terms restrict reuse to websites; Thairath requires written permission; Thai PBS and GOAL terms restrict copying/republication or scraping. Do not scrape or display copied headlines without permission.
- Lottery: GLO has official latest/date-specific API resources, but the dataset license is Creative Commons Non-Commercial (Any); current schema/access details need confirmation with GLO.
- Stocks: owner confirmed both SET and US markets are required, displayed in separate panels because their trading sessions differ. SET's official API is paid; free website display does not itself grant RAIN redistribution rights. TradingView's free widgets require attribution and remote JavaScript, conflicting with the current native-dashboard security constraint pending a separate review. Twelve Data's free tier is not cleared for public display. No quote/chart provider is approved yet.
- Current source baseline inspection: `MainActivity.showWelcomePage()` directly loads `GOOGLE_HOME_URL`; the large `WELCOME_PAGE` HTML constant is not referenced elsewhere in the inspected MainActivity file. `WebViewFactory` enables JavaScript and injects `RainNativeBridge` into browser WebViews, so the dashboard must not expose that bridge to third-party content.
- Proposed file-level integration plan is recorded in `docs/RAIN_HOMEPAGE_FREE_SOURCE_RESEARCH.md` Section 6. Candidate approach: native dashboard view inside the existing `webview_container`; keep normal browser WebViews and `RainNativeBridge` isolated; reuse existing OkHttp and Android XML parsing; add provider adapters only after licensing approval.
- **Confirmed by owner (2026-11-30):** RAIN is strictly non-commercial, with no advertising, paid features, subscriptions or other monetization. This makes non-commercial-only data sources eligible for further review, but does not waive attribution, redistribution or embedding restrictions.
- **Confirmed:** both SET and US market panels are required, with separate session/status and timestamps.
- **Confirmed by owner (2026-11-30):** the initial US individual-stock list is the Magnificent Seven: Apple (AAPL), Microsoft (MSFT), Alphabet (GOOGL), Amazon (AMZN), NVIDIA (NVDA), Meta Platforms (META) and Tesla (TSLA).
- **Confirmed by owner (2026-11-30):** Slot 6 replaces football news with Thai gold prices, US-market gold prices and the THB/USD exchange rate. Exact gold quote types/units and the qualifying free source remain subject to research.
- **Open:** specific SET instruments/index, any US index, chart timeframe, gold/FX source and final approved free data sources; approve the file-level integration plan and source shortlist. A user-editable watchlist has not been approved. No paid source, embedded personal API key or unauthorized scraping is allowed.
- Repository correction: latest comparison of `main` to `feature/chrome-like-menu-implementation` is 199 commits ahead, 0 behind, 49 files changed (supersedes the earlier historical note of 43 changed files). PR #71 remains open/Draft/unmerged; CI #702 passed; physical-device acceptance remains separate.
- No application source code, manifest, dependency, Keystore, Signing Certificate, Release workflow, Official APK or GitHub Release was changed by this research.
