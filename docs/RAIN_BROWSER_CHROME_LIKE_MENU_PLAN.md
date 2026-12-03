# RAIN Browser Chrome-like Menu
## Project Plan and Master Task Tracker

- **Repository:** `phukthaisongp1-collab/Rain`
- **Target:** Android
- **Reference:** Google Chrome for Android (current behavior to be verified during research)
- **Project status (latest handoff 2026-12-01):** RAIN Browser 0.1.7 (versionCode 8) is installed and confirmed by the owner on the target phone. PRs #78–#83 are merged; latest merge is PR #83 at 551fe5a141daa0fd3caa764bcd4c89ae64cb64bf. Android Build #1176 and Signed Release Verification #29 passed for that commit. A signed 0.1.7 APK was supplied as a GitHub Actions artifact, not as an Official GitHub Release. GitHub development and physical-device acceptance remain separate; collect the owner's post-update bug list and complete the consolidated device acceptance only after the installed version is confirmed. See [CURRENT_PROJECT_HANDOFF_2026-12-01.md](CURRENT_PROJECT_HANDOFF_2026-12-01.md) for the authoritative continuation brief.
- **Document status:** Project plan and CEO-approved Technical Specification; P2-07 approval recorded
- **0.1.6 Auto Update:** CEO-authorized updater implementation and simplified policy are consolidated in PR #77. The published 0.1.6 APK has application ID `com.rain.browser`, versionCode `7`, versionName `0.1.6`, and expected signing-certificate SHA-256 `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`. Release workflow #46513955202 verified the original certificate and published the APK plus `.sha256` and `rain-update.json`. The Release workflow remains unchanged.
- **Last updated:** 2026-12-01 (handoff refresh)

> **CEO visual direction (2026-11-30):** Replace the previously approved cream/pastel Popup visual system with the Cyberpunk Neon Kawaii theme from the CEO's three supplied reference screenshots. Apply it to every RAIN-owned screen, menu, dialog, popup, card, and app-owned control surface. Preserve all behavior, website rendering, platform-owned dialogs, security boundaries, architecture, and release constraints. Full specification: [RAIN_NEON_CYBERPUNK_UI_SPEC.md](https://github.com/phukthaisongp1-collab/Rain/blob/feature/chrome-like-menu-implementation/docs/RAIN_NEON_CYBERPUNK_UI_SPEC.md).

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

**Mandatory order and entry gates — do not skip or reorder these stages.** Physical-device testing is the final acceptance activity, not an activity performed during feature development.

1. **Complete implementation (entry gate 1).**
   - Finish every approved implementation and integration task in the applicable scope.
   - Update the master tracker and confirm there are no unfinished implementation tasks being deferred merely to start device testing.
   - Do not run physical-device acceptance after individual features.

2. **Complete automated verification (entry gate 2).**
   - Review the integrated source and run all required unit tests, lint, debug/build checks, Android emulator/instrumentation tests, and GitHub Actions CI.
   - Verify the results belong to the exact integrated candidate commit.
   - Resolve blocking failures and rerun the affected checks before preparing the device update.
   - Automated/emulator success is not physical-device acceptance.

3. **Prepare the authorized update candidate (entry gate 3).**
   - Confirm the candidate app version/build, application ID, package identity, and compatibility with the installed app.
   - Preserve the existing Android Keystore and Signing Certificate. Preserve existing user data and the Release workflow.
   - Use only the established, authorized build/update path. This plan does not authorize creating or publishing an Official APK or GitHub Release; explicit CEO approval remains required.

4. **Update the app on the physical Android device (entry gate 4).**
   - Install the authorized candidate as an update over the existing RAIN installation, using the same approved signing identity and package.
   - Confirm and record the installed version/build before executing any Phase 6 test.
   - Do not uninstall the existing app, clear its data, change the signing identity, or substitute another package to bypass an upgrade failure. Stop, record the blocker, and resolve it through the approved process.

5. **Execute consolidated physical-device acceptance.**
   - Only after entry gates 1–4 are satisfied, execute the applicable batches in `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md` (A–F, including the H-01 Search Homepage follow-up).
   - Verify each changed or newly added action against its acceptance criteria.
   - Verify existing integrations only where affected by changes, and keep destructive/data-clearing tests isolated from session-restoration and saved-content checks.
   - Record actual results, device model, Android version, WebView version, installed app version/build, evidence, defect IDs, and tester/date. Never mark a case passed based on source review, emulator tests, instrumentation, or CI alone.

6. **Fix, retest, and hand off.**
   - Fix defects through the approved branch/PR process without bypassing repository or release constraints.
   - Install the corrected authorized candidate when required, then perform focused physical-device retests of affected cases.
   - Record final outcomes and attach the acceptance report to the master tracker. Keep GitHub development progress and physical-device acceptance status separate.

**Stop conditions:** If implementation is incomplete, exact-candidate CI is not green, the authorized update cannot be installed over the existing app, or device/version details cannot be verified, do not start or mark Phase 6 batches as passed. Record the blocker and resume from the failed gate.

Do not create redundant per-feature physical-device test cycles or retest untouched functionality without a concrete risk/change that justifies it. This does not remove or waive the final consolidated device acceptance.

**Deliverable:** Concise verification report and handoff summary covering both the exact candidate's automated evidence and the post-update physical-device acceptance results.
 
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
| P3-05 | UI | Define and implement shared RAIN Kawaii Popup visual system based on CEO reference image | Superseded — historical cream/pastel implementation; excluded from current denominator | Added `RainAlertDialogBuilder.kt` with reusable mascot/decorative header and per-action button styling; added `ic_popup_mascot.xml`, `rain_popup_background.xml`, and `RainAlertDialogTheme` with cream rounded surface, dimmed backdrop, dark readable text, and pastel blue/pink actions. Source commits: `3398dc32d2c574d233dbea2f1ffae8518d281296`, `a6d5da12055dcd94ca696f149b558637146e5f5f`, `8ccf160d9f466e5da428db1bab5996c750cd83ff`, `5dbd37008514f56315e835d10ffd88a598eac0bb`, `4d4a49e6cab704f68591b5a56600800736e4cbc8`, `f9484db874285337f5eaf11aff5e96e827ef7752`, `6d1be6d4dab7ec6dfc27bb091d79db7bdd314119`, `37bd349abd9cbeee738c9472b9c3b248d07423d7`, `d705e3025b9b936e8a0749a956587c6548f5402c`, `8bca3ecc2caef4a399cc07221b645d145091a88c`. Added dedicated rounded pink/blue button backgrounds and theme-level positive/negative button styles so dialogs remain styled even when callers install their own OnShowListener. Android Build run #580 (`46312651274`) failed at Kotlin compilation: `RainAlertDialogBuilder` was unresolved in `VideoLibraryActivity.kt` and `UpdateGateActivity.kt` because those Activities are in subpackages. Added the missing explicit imports in commits `342541591dfc67249e863a47f0de8531cd07112b` and `d423145ef6500e0f5098d2a583dda00273d46cb9`. Added missing imports in `VideoLibraryActivity.kt` and `UpdateGateActivity.kt` (`342541591dfc67249e863a47f0de8531cd07112b`, `d423145ef6500e0f5098d2a583dda00273d46cb9`). Android Build run #583 (`46315030274`) completed successfully against commit `d423145ef6500e0f5098d2a583dda00273d46cb9`: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests all passed. Device acceptance is deferred to consolidated Phase 6. |
| P3-06 | UI | Migrate all app-owned dialogs/popups to the approved shared visual system | Superseded — historical cream/pastel migration; replaced by P3-07–P3-11 and excluded from current denominator | Migrated all inspected native AlertDialog builder call sites: 51 in `MainActivity.kt`, 4 in `library/VideoLibraryActivity.kt`, 5 in `update/UpdateGateActivity.kt`, and 1 in `TabOverviewDialog.kt` (61 total). Also restyled the custom `BrowserMenuSheet` with cream/pastel colors, mascot/decorations, and stronger dimming. Existing dialog messages, callbacks, list/input/progress content, and button semantics are retained. PrivateBrowsingActivity, VideoPlayerActivity, and SavedPageViewerActivity were inspected and had no app-owned AlertDialog instances (toasts/normal page UI only). Android permission/system dialogs and website-rendered page content remain outside app control. Android Build run #583 (`46315030274`) passed all CI stages on the corrected source commit `d423145ef6500e0f5098d2a583dda00273d46cb9`. Device acceptance is deferred to consolidated Phase 6. Source commits include `92b8147b65ebb2022ecd5d47049215e928daab5f`, `e743ef87203a6e893aea188657745065b4ec2b85`, `79a65b51b7604f531a776eb67d88037db321a45f`, `206394af5dbe394d308cb3fd1486e730d08ea606`, and `4ab8db1e8c8fb8028189336c45471d13860e42f6`. |
| P4-01 | Integration | Integrate tab and private-browsing actions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: BrowserMenuSheet routes New Tab to the existing create-tab action, New Private Tab to the existing `PrivateBrowsingActivity` process boundary, and Tabs Overview to the existing tab dialog/count. Recently Closed Tabs remains a separate action. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-02 | Integration | Integrate bookmarks | Completed — implementation and CI; Phase 6 verification pending | Extended existing `BookmarkRepository` with validated update, folder listing/creation/rename APIs; added additive `bookmark_folders` SQLite migration (DB version 4); added bookmark edit and folder management dialogs with Thai/English resources; added repository tests for editing, moving, folder creation/rename and duplicate/default-folder guards; migration test now verifies folder table creation while preserving existing rows. Commits: `ced87eba1c163b2d29e53b5501c39e7e6c792e86`, `61a9028835af16d52a1ebdffd325427fbe5bb4f8`, `9fd730c004763ae3cc1c302c7a232b02c607051e`, `89f871a3914649e490815443a8dd516689db1e1b`, `effecb25806df2c1da5b87d6cde7f817d200970b`, `c92e55a81b67d63dfa518513db5f9af0026404be`, `48bbb87d2549698203058f65eb95ee097f221f52`, `a38a58b0356746054bda6b052dad63ba94c07ecb`. Android Build run #551 (`46308651751`) passed Unit Tests and all other CI stages for the implementation branch; device acceptance is deferred to consolidated Phase 6. |
| P4-03 | Integration | Integrate history | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: the menu History item routes through the existing `history_button` handler to `showHistoryDialog()`; no duplicate history repository was introduced. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-04 | Integration | Integrate downloads | Completed — implementation and CI; Phase 6 verification pending | Normal web downloads use Android DownloadManager and remain separate from VideoRepository/VideoLibrary. `DownloadRepository` queries entries and persists dismissed IDs in additive `dismissed_downloads` (SQLite v7→v8). Downloads menu provides list/details/open, status/source/type/progress/reason/date, missing-file detection, confirmed cancellation, metadata-only Remove Entry (file preserved), and separately confirmed Delete File. File open uses content URI read grant. Thai/English resources and migration/repository tests included. Source commits include `e100aa9f`, `fd087fe8`, `7e6e4b1e`. Android Build run #666 (`46331362145`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Physical-device DownloadManager/file-provider checks remain in consolidated Phase 6.
| P4-05 | Integration | Integrate protection and permissions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: Protection routes to the existing protection dialog; Site Permissions opens the current-origin supported-permission flow, while the separate all-site permissions manager remains reachable through its existing action. Unsupported website notifications are not presented as functional controls. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-06 | Integration | Integrate settings and RAIN-specific actions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: Settings, Search Engine, Video Detection, and Video Downloads route to their existing RAIN handlers/destinations. Video Library remains distinct from general browser Downloads. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P5-01 | New features | Implement Find in Page, if approved | Completed — implementation and CI; Phase 6 verification pending | Implemented query field, asynchronous match count, previous/next navigation, and match cleanup on close; source implementation recorded in P3-03. Android Build #702 passed on the integrated implementation branch; physical-device acceptance remains pending Phase 6. |
| P5-02 | New features | Implement Translate Page | On hold | Explicitly deferred by CEO on 2026-11-29; no implementation or placeholder in this project scope |
| P5-03 | New features | Implement Reading Mode | On hold | Explicitly deferred by CEO on 2026-11-29; no implementation or placeholder in this project scope |
| P5-04 | New features | Implement Site Controls, if approved | Completed — implemented under P3-03/P4-05; Phase 6 verification pending | Site Information and current-site supported permission controls (camera, microphone, location, revoke, unsupported-state handling) are implemented under P3-03 and integrated under P4-05. No separate duplicate Site Controls screen is being added. |
| P5-05 | New features | Implement Print Page, if approved | Completed — implementation and CI; Phase 6 verification pending | WebView print adapter integrated with Android PrintManager; unavailable service and failure paths handled; source implementation recorded in P3-03. Android Build #702 passed on the integrated implementation branch; physical-device acceptance remains pending Phase 6. |
| P5-06 | New features | Implement Save Page, if approved | Completed — implementation and CI; Phase 6 MHTML/provider verification pending | CEO approved investigation of A. Implemented isolated Viewer Activity and non-exported read-only ContentProvider; SavedPageRepository creates content:// URIs only for registered UUIDs and canonical app-private archive files. Provider rejects non-read modes, unknown paths/IDs, query/fragment, directory listing, and mutation. Viewer has JavaScript/DOM storage disabled, allowFileAccess=false, allowContentAccess=true only on this Viewer, mixed content blocked, Safe Browsing enabled, network loads blocked, all navigation denied, and only the exact archive URI is allowed through request interception. Normal WebViewFactory no longer handles MHTML through WebViewAssetLoader; normal BrowserSecurityPolicy remains unchanged. Static source review on 2026-11-30 confirmed provider/repository path checks and reviewed MainActivity save/open flow; WebViewFactory call sites remain MainActivity and PrivateBrowsingActivity. Android Build run #551 (`46308651751`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. These CI checks do not prove target-provider MHTML rendering or embedded-resource behavior; device acceptance is deferred to consolidated Phase 6. Source commits: 2678851a6f1c10fa4130830c559181a13bc82f18, 12db3102f665603163c5870afb9302626aa2e42a, e919751b1d1f22d1ad24cbcc7099cd813a8f2db6, a4df35df9c88d55e7c09e2191fb2901d13d616d4, ee10f32bfde4acb9b8a13bdad9853fc333d17117, 75527c0880576e3e88ebeed09518575a35cc9069, 50ebdf0e4a1342822ba8f874afbbe78dba5ea83b, a400ffc2962e390cf8ba1230ce1e60e72e70c66d, 0325fb6253bdec057d317464e47dc75e8479d4dc, 4ed4a1b54404980423f5e90243d3ba08c66f26be. Test/cleanup commits: bba7bbc3c9036c89a781726ec539a099dc32c45b, 4776cf9c81384d996c68ff8a7408077e1526d4a1, b690e8d32ca5478c0c7dd66a0d25feb057e0bd3b. Draft PR #71 opened for validation only (not merged). Existing Android Build workflow run `46307857379` completed with failure on 2026-11-29: `:app:compileDebugKotlin` reported four unresolved `singleLine` references in `MainActivity.kt` at lines 942, 1775, 1780, and 1785. Unit tests and Android 16 instrumentation were skipped because compilation failed. Fixed all four assignments by using `isSingleLine = true` in commit `f697f79c1015482634f83e487cad35e590c108c3`; Android Build run #551 (`46308651751`) subsequently passed all CI stages after the earlier compile failure was fixed. Physical-device MHTML/provider verification remains pending. The signed-release workflow does not listen to pull_request events. No Official APK was created or published. Initial CI compile failed due to four invalid `singleLine` assignments; fixed in `f697f79c1015482634f83e487cad35e590c108c3`. Android Build run #551 (`46308651751`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke; target WebView MHTML/provider validation remains pending. Physical-device provider access, MHTML rendering, embedded resources, offline behavior, and negative-access cases remain pending. MHTML compatibility, embedded-resource behavior, navigation/request filtering, and provider access must pass on target Android WebView before acceptance.
| P5-07 | New features | Implement Share Page, if approved | Completed — implementation and CI; Phase 6 verification pending | Current page title and URL shared through Android Sharesheet; source implementation recorded in P3-03. Android Build #702 passed on the integrated implementation branch; physical-device acceptance remains pending Phase 6. |
| P5-08 | New features | Implement other specifically approved features | Not applicable — no additional features approved | No additional feature beyond the approved Technical Specification has been authorized under this placeholder task. Do not invent or add scope. |
| P5-09 | New features | Implement Recently Closed Tabs | Completed — implementation and CI; Phase 6 verification pending | CEO approved retention of 10 entries / 30 days, explicit normal-tab closes only, no Private Browsing, separate RecentlyClosedRepository; source and tests are on feature branch; Android Build run #564 (`46310373912`) completed successfully, including lint, Debug APK build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests. Device UI acceptance is deferred to consolidated Phase 6 |
| P5-10 | New features | Implement Tab Groups | Completed — implementation and CI; Phase 6 verification pending | Persistent `TabGroupRepository` and SQLite v8→v9 migration; `groupId` in `BrowserTab`/`TabSessionEntry` persists membership with session restoration. UI supports create, add/move tabs, view/open members, remove from group, rename, ungroup without closing tabs, and close whole group with confirmation; closing group members records normal tabs in Recently Closed. Empty groups are pruned. Thai/English resources and repository/session/migration tests are included. Source commits include `64212a07`, `aa08fd98`, `5defe888`, `8478de58`, `f548ed5a`, `45d18ae7`, `bc29eb73`. Android Build run #666 (`46331362145`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Physical-device UI/process-restoration checks remain in consolidated Phase 6.
| P5-11 | Reliability | Restore the exact open-tab session like Chrome | Completed — implementation and CI; Phase 6 verification pending | Dedicated TabSessionRepository remains separate from ResumeRepository and RecentlyClosedRepository; exact snapshots preserve active tab, desktop mode and bounded WebView back/forward state. Follow-up fix makes the latest persisted tab session the single source of truth on Activity recreation, writes the exact open-tab snapshot synchronously before background Resume/prune work, and no longer restores a stale Bundle snapshot that could resurrect tabs already closed by the user. The URL consistency follow-up only commits the address/history URL after an approved navigation finishes and the WebView still displays that URL; canceled cross-site navigation cannot overwrite the last committed URL. Current PR #71 head `db6ab3`; Android Build #829 passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Google is the default in SettingsRepository and MainActivity restoration; DuckDuckGo remains user-selectable. Device verification is deferred to consolidated Phase 6. |
| P3-07 | UI | Implement shared Neon visual foundation and replace cream Popup/Dialog system | Completed — implementation/source audit and CI; Phase 6 verification pending | Shared Neon color tokens and dialog theme replace the previous cream/pastel popup system. Added cyan/pink action styling and mascot vector; applied `RainNeonEditText` through the AlertDialog theme so dialog inputs use readable Neon text, hint, tint and minimum height. Existing dialogs retain their content/callbacks. Android Build run #693 (`46335214556`) passed all CI stages for the pre-input-style revision; Android Build #702 passed on the latest integrated implementation branch head. Phase 6 visual/device acceptance remains pending. Source commits: `6f0fa4eb686161bd0e21511f2959421f9cafe21e`, `de6ee330336087f1ea0b729b5d11def16e63f0d7`.
| P3-08 | UI | Restyle browser shell, menu, tabs, Recently Closed Tabs, and Tab Groups | Completed — implementation/source audit and CI; Phase 6 verification pending | Main browser chrome/address field, menu Bottom Sheet, tab overview cards, Recently Closed Tabs and Tab Groups use the shared Neon system; Recently Closed/Tab Groups use the shared Neon AlertDialog theme while preserving actions and data behavior. Private Browsing shell now includes local mascot artwork, responsive header, themed address input and controls with Thai/English resources. Android Build run #693 (`46335214556`) passed all stages for the earlier shell revision; latest Private Browsing updates were validated by Android Build #702. Phase 6 visual/device acceptance remains pending. Source commits include `6f0fa4eb686161bd0e21511f2959421f9cafe21e`, `906d89c92d0af59bffa11022b5bb62be6b2537be`, `a07e1d003e8128d6d42dfaa75d4f8dc0eded8218`, and `5b40aa82cc5f4deacc3c7e1ec37506e75547d145`.
| P3-09 | UI | Restyle Bookmarks, History, Downloads, and Saved Pages screens | Completed — implementation/source audit and CI; Phase 6 verification pending | Bookmarks, History, Downloads, and Saved Pages library/action/confirmation/empty-state surfaces are implemented through `MainActivity.kt` AlertDialogs and inherit the shared Neon theme. Dialog text inputs use the new `RainNeonEditText` theme style. Repository operations, download semantics, Saved Pages provider isolation, and confirmations are unchanged. Phase 6 visual/device acceptance remains pending; latest style revision was validated by Android Build #702.
| P3-10 | UI | Restyle remaining app-owned screens and dialogs | Completed — implementation/source audit and CI; Phase 6 verification pending | Source inventory covered MainActivity browser/settings/dialogs, PrivateBrowsingActivity, VideoLibraryActivity, VideoPlayerActivity/RainPlayerView, UpdateGateActivity, TabOverviewDialog and SavedPageViewerActivity. App-owned controls use Neon colors/styles; Settings and feature management use shared dialogs. SavedPageViewer renders archived website content and remains unchanged by design; Android system dialogs and website-rendered content are excluded by spec. Phase 6 visual/device acceptance remains pending; Android Build #702 passed with the latest Private Browsing/dialog style changes.
| P3-11 | UI | Integrate local artwork and complete cross-app visual/accessibility audit | Completed — implementation/source audit and CI; Phase 6 verification pending | Reused locally packaged mascot vector in shared app-owned popup/menu surfaces and Private Browsing header; Neon toolbar/address/button/popup drawables provide the angular cyan/magenta frame language without external runtime dependencies. Source audit covered all app-owned Activities and custom Views identified in the implementation tree, shared dialogs, feature lists/empty states, and browser/tab surfaces. Dialog inputs inherit readable Neon text/hint/tint and minimum height; existing controls retain touch sizing and scroll containers. Website-rendered content and Android system-owned UI remain untouched. Android Build run #702 (`46339866982`) passed all stages for source commit `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation and install-launch smoke. Phase 6 device/accessibility acceptance remains pending. Phase 6 remains mandatory for actual visual contrast, TalkBack, font-scale and device layout acceptance.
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
- **2026-11-30 stale-tab restoration follow-up:** MainActivity restores from the latest TabSessionRepository snapshot and persists the exact open-tab snapshot synchronously, preventing stale Bundle state from reopening tabs already closed by the user. The committed URL guard prevents a canceled cross-site/skip-ad navigation from changing the address bar while the previous page remains visible. Current PR #71 head `db6ab3c303924523d777ced4e445ab4c1ef053bd8`; Android Build #829 (`46409957767`) passed all stages. Google is the default provider; DuckDuckGo remains selectable. Device checks remain in Phase 6 after app update.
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


## 5. RAIN Search Homepage — follow-up scope

This CEO-approved follow-up is tracked separately from the Chrome-like Menu P1–P5 task denominator. It does not change the historical P3/P4/P5 completion records above.

| Task ID | Phase | Task | Status | Completion evidence / notes |
|---|---|---|---|---|
| H-01 | Homepage | Implement the RAIN neon search homepage with working text, voice, and image search | Shipped in RAIN 0.1.6; historical scope | The custom RAIN search page was included in the 0.1.6 release. Its physical-device Batch F acceptance remains pending until 0.1.6 is installed. On 2026-12-01 the CEO superseded the homepage presentation with H-02; preserve this row as the historical H-01 record. |
| H-02 | Homepage | Restore Google Search website as the forced homepage regardless of the selected Search Engine setting | Merged to main; automated verification passed; 0.1.7 device acceptance pending | CEO-approved PR #81 merged at `00202832098118a1fc3550c27456175de77980c3`. Post-merge Android Build #880 and Signed Release Verification #881 passed on the exact main commit. Google remains the forced New Tab/Home destination; the selected Google/DuckDuckGo provider continues to control plain-text address-bar searches and persists across restart. No 0.1.7 Official APK or Release has been created. |

- **Homepage implementation scope:** See [RAIN_SEARCH_HOMEPAGE_SPEC.md](RAIN_SEARCH_HOMEPAGE_SPEC.md), including the CEO-approved H-02 follow-up dated 2026-12-01.
- **Homepage next gate:** H-02 is merged and post-merge CI is green. Physical-device H-02 acceptance is deferred until the authorized 0.1.7 update is installed; no 0.1.7 Official APK or Release is authorized by this status update.


## 6. RAIN Offline Video — follow-up workstream

Offline Video เป็น workstream แยกจาก Chrome-like Menu และ Search Homepage โดยใช้ Player, Repository, DownloadManager, HLS components, Video Library และ app-specific storage เดิม ห้ามสร้างระบบซ้ำ

- **Technical plan and task tracker:** [RAIN_OFFLINE_VIDEO_PLAN.md](RAIN_OFFLINE_VIDEO_PLAN.md)
- **Last updated:** 2026-11-30 — ปรับแผนตามข้อสรุป CEO ล่าสุดและเพิ่ม acceptance criteria/task breakdown
- **Source audit:** เสร็จแล้ว 1/1; ตรวจ MainActivity, RainPlayerView, VideoPlayerActivity, VideoLibraryActivity, VideoRepository, VideoDownloadCoordinator, HlsDownloadService และ HlsSegmentDownloader
- **Implementation:** 16/17 Offline Video implementation tasks completed and CI-verified (OV-02–OV-07, OV-09–OV-18); OV-08 source-reviewed with physical-device acceptance pending.
- **Physical-device acceptance:** Not run; ต้องทำหลังติดตั้งแอป update ที่ได้รับอนุมัติเท่านั้น

### 6.1 ข้อกำหนดสำคัญที่ยืนยันแล้ว

- ปฏิเสธ prompt แล้วถามใหม่ทุกครั้งเมื่อเริ่มเล่นวิดีโอเดิมรอบถัดไป
- Duplicate detection ใช้ Source URL เท่านั้น: URL เดิมที่กำลังโหลดแสดง progress เดิม; URL เดิมที่ valid แล้วเสนอเปิดไฟล์เดิม; URL ต่างกันเป็นคนละรายการ
- ไฟล์เสีย/ไม่สมบูรณ์ต้องแจ้งและดาวน์โหลดแทนที่ผ่าน temporary file + validation ก่อน replace
- ใช้ชื่อวิดีโอต้นฉบับที่ sanitize แล้ว ไม่แสดง internal ID/domain
- แจ้งเหตุการณ์สำคัญทั้งหมด; progress ใช้ notification เดิม update ไม่ spam
- HLS retry transient network errors สูงสุด 3 attempts พร้อม backoff; direct MP4/WebM คง Android DownloadManager ตามมติ CEO 2026-11-30 (ตัวเลือก A) โดย retry count เป็น Android-controlled และแอปไม่สามารถกำหนดเพดาน 3 attempts ได้; permanent errors ไม่ควรถูก retry ซ้ำโดยไม่จำเป็น
- Background download ทำต่อเท่าที่ Android อนุญาต; หลัง reboot ไม่ auto-resume แต่แจ้งเมื่อเปิด RAIN; Force Stop หยุดตามข้อจำกัดระบบ
- ยกเลิก application-level 4 GB cap; ไม่ตั้ง arbitrary cap ใหม่; ใช้ 64-bit size handling และ free-space checks ก่อน/ระหว่างดาวน์โหลด
- Retention 7 วันหลัง verified completion; Like ไม่หมดอายุ; Unlike เริ่มนับ 7 วันใหม่
- เปลี่ยนเมนูเดิมเป็น “วิดีโอออฟไลน์” / “Offline Videos”; ใช้ shared Player, Neon UI, private storage เดิม; เพิ่ม FLAG_SECURE
- ไม่ bypass DRM, authentication, token, paywall, Cloudflare หรือข้อจำกัดของเว็บไซต์; ไม่ส่ง credentials ไปยัง downloader

### 6.2 Task breakdown และสถานะ

| Task group | Task IDs | สถานะ |
|---|---|---|
| Source audit | OV-01 | Completed (1/1) |
| Prompt, dedupe, naming, integrity | OV-02–OV-05 | OV-02/OV-03 CI verified in Build #755; OV-04 CI verified in Build #758; OV-05 safe replacement CI verified in Build #830 |
| Notifications, retry, background, reboot | OV-06 notification/error redaction and OV-07 retry policy CI verified in Build #830; direct MP4/WebM retains DownloadManager per CEO decision; OV-08 source-reviewed/device pending; OV-09 reboot stop + explicit resume CI verified in Build #830 |
| Storage, size, retention, Like | OV-10 low-storage pause/checks CI verified in Build #830; OV-11–OV-13 CI verified in Build #748 |
| Menu, Player, Neon, privacy | OV-14 localized menu CI verified in Build #748; OV-15 Neon styling implemented and CI verified in PR #76 (Build #843 passed); OV-16 FLAG_SECURE and OV-17 managed-path/SQLite lifecycle hardening CI verified in Build #830/#838 |
| Automated verification | OV-18 PR #71 Build #829, PR #73 Build #836, PR #75 Build #838, and integrated PR #76 Build #843 all passed their required CI stages; PR #76 was validated on the diagnostic head based on PR #75 |
| Physical-device acceptance | OV-19 | Not run — mandatory after app update |

**Progress accounting:** Source audit 1/1 completed; Offline Video implementation 16/17 CI-verified (OV-02–OV-07, OV-09–OV-18); OV-08 source-reviewed/physical-device acceptance pending; physical-device acceptance remains separately pending. Physical-device acceptance is tracked separately and excluded from GitHub development percentage.

### 6.2.1 Implementation update — 2026-11-30

- First Offline Video implementation slice is in Draft [PR #75](https://github.com/phukthaisongp1-collab/Rain/pull/75), branch `feature/offline-video-storage-policy`, based on `main`.
- PR #75 current head `5a6076fd4fbda8187ad3dae0faa40df329550dfd` passed Android Build #838 (`46411923550`) all stages: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and Install/Launch Smoke. OV-11–OV-14 remain covered by Build #748; OV-02/OV-03 by Build #755; OV-04 by Build #758; the current head revalidates the PR #75 Offline Video code. Direct MP4/WebM retains Android DownloadManager per CEO decision. PR #75 remains Draft/unmerged.
- OV-15 Neon integration is implemented in Draft [PR #76](https://github.com/phukthaisongp1-collab/Rain/pull/76), containing PR #75's Offline Video changes plus the approved Neon dialog builder, resources, Video Library and shared Player styling. Initial Android Build #839 (`46415391216`) failed at the 30-second process-stability smoke check. Diagnostic-only commit `022976b4f0e5f254f0b603c354adf7077ef88dd7` added all-buffer Logcat plus ActivityManager exit-info/activity-state capture. Follow-up Android Build #843 (`46418576742`) passed Lint, Debug APK, Unit Tests (first attempt), KVM, Android 16 Instrumentation, and Install/Launch Smoke. The emulator installed and launched RAIN, detected PID 4595 on the first check, and observed the same PID continuously for 30 seconds (`SMOKE_RESULT=PASS`). Artifact `rain-android-build` ID `15378655080` was uploaded. This verifies the integrated candidate's automated CI; it does not replace physical-device acceptance.
- PR #75 changes only Offline Video source/tests. It does not alter signing, Keystore, application ID, Release workflow, or main; no APK/release was created and no merge is authorized.

### 6.3 Dependency และข้อจำกัด

- Neon styling ของ Video Library/Player ใช้ implementation ใน PR #71 (Draft/unmerged); ห้ามสร้าง theme/dialog system ซ้ำ
- PR #48 และ #65 เป็น baseline ที่ merge เข้า main แล้ว; PR/branch Phase 2 เก่าเป็นประวัติ ต้องตรวจ source ปัจจุบันก่อนนำโค้ดกลับมาใช้
- Android background/battery/OEM/force-stop/network/source constraints อาจทำให้งานหยุดได้ ห้ามรับประกันการทำงานต่อทุกกรณี
- Offline Video progress ไม่รวมใน denominator 35/35 ของ Chrome-like Menu และไม่รวม H-01 Search Homepage
- เอกสารแผนนี้ไม่ใช่การอนุมัติ source implementation, PR merge, Official APK หรือ GitHub Release

---

**End of document**


## 7. RAIN 0.1.6 Auto Update — approved existing workstream

- CEO authorized resuming the existing In-App Updater as the first 0.1.6 update feature; do not create a replacement updater or alter the Release pipeline.
- Implementation: [PR #52](https://github.com/phukthaisongp1-collab/Rain/pull/52), branch `chore/pause-in-app-updater-manual-release-20261129`, base `main`; `AUTO_UPDATE_ENABLED = true` on the PR branch. Android Build #509 passed all required CI stages.
- Update policy documentation: [PR #69](https://github.com/phukthaisongp1-collab/Rain/pull/69), branch `docs/update-policy-auto-update-20261129`; Android Build #510 passed.
- Existing updater checks the latest published GitHub Release and `rain-update.json`, validates application ID/version/SHA-256/signing certificate, uses a trusted GitHub release asset URL, and asks the user to confirm before invoking Android's package installer.
- The implementation and policy are consolidated in PR #77; source PRs #52 and #69 are closed without merge. No Official APK or GitHub Release has been created or published. Original Keystore, Signing Certificate, application ID and Release workflow remain unchanged. Real update acceptance must occur only after an authorized 0.1.6 app update is installed on the phone.

### 6.2.2 Integrated CI failure investigation — 2026-11-30

- Android Build #839 (`46415391216`, head `ce36f807b54048a08b368e2e5aada5c0cbdb57a5`) passed Lint, Debug APK, Unit Tests, KVM, and Android 16 Instrumentation, but failed the install-launch smoke test because `pidof com.rain.browser` returned no process at the first 30-second observation sample after initially detecting PID 4554.
- The captured Logcat contains no `FATAL EXCEPTION` for `com.rain.browser`; therefore this evidence does not establish an application crash or its root cause. Do not modify application behavior or weaken the smoke assertion based on a guess.
- Added diagnostic-only capture to `.github/scripts/android16-smoke-test.sh`: all Logcat buffers, `dumpsys activity exit-info com.rain.browser`, and Activity/task state. Commit: `022976b4f0e5f254f0b603c354adf7077ef88dd7` on `feature/offline-video-neon-integration`.
- Follow-up Android Build #843 (`46418576742`) passed. The diagnostic smoke test recorded `SMOKE_RESULT=PASS`, stable PID `4595` throughout the full 30-second observation, and uploaded process/logcat/activity diagnostics in artifact `15378655080`. No application-code workaround or weakened smoke assertion was needed. OV-15 and OV-18 are CI-verified on commit `022976b4f0e5f254f0b603c354adf7077ef88dd7`; physical-device acceptance remains pending until the authorized app update is installed.


## 10. Integrated RAIN 0.1.6 candidate preparation — 2026-11-30

- Candidate branch: `integration/rain-0.1.6-candidate`; current head `a4abbe0a7b245826bb7e7fd0102f05a6a8de8944` (`integrate(docs): add approved RAIN 0.1.6 project documentation`). Comparison with `main`: 241 commits ahead, 0 behind.
- The candidate contains the Chrome-like Menu/Neon implementation and Search Homepage changes (PR #71 and PR #73 ancestry is present), Offline Video implementation and Neon integration, and the existing updater re-enable. Source checks confirm the candidate has the Offline Video reboot-resume prompt, duplicate URL handling, safe staging-file replacement, storage pause state, `FLAG_SECURE`, and the Neon dialog/Video Library styling.
- Candidate configuration verified: `applicationId = com.rain.browser`, `versionCode = 7`, `versionName = 0.1.6`, `AUTO_UPDATE_ENABLED = true`. Updater expected certificate SHA-256 matches the unchanged Release workflow's expected certificate SHA-256: `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`.
- `.github/workflows/android-release.yml` is byte-for-byte unchanged from `main` (blob `2c3ffe403621aedb61f4bbfec6dd372d392ef5ce`). `.github/workflows/android-build.yml` carries only the already-approved Android Build triggers for the homepage implementation branch/PR target; no Release workflow modification was made.
- Automated evidence exists on the individual PR heads: PR #71 Build #829, PR #73 Build #836, PR #75 Build #838, PR #76 Build #843, PR #52 Build #509, PR #69 Build #510, and docs PR #70 Build #846 all passed. These do not substitute for a fresh CI run on the exact consolidated candidate head.
- Historical preparation note: the 30-second stable-process check and ActivityManager exit-info/all-buffer Logcat diagnostics are present in the consolidated candidate. The later process-table fallback correction and its verification are recorded in Section 12.
- Next gate: create a Draft consolidation PR from `integration/rain-0.1.6-candidate` to `main` to trigger Android Build CI on the exact candidate. Do not merge. Do not create/publish an Official APK or GitHub Release. Physical-device acceptance remains deferred until an authorized update is installed.


## 11. Consolidated candidate PR #77 — 2026-11-30

- Opened Draft PR [#77](https://github.com/phukthaisongp1-collab/Rain/pull/77) from `integration/rain-0.1.6-candidate` to `main` to validate the combined 0.1.6 feature set on one exact commit. Head: `7e9392d874f8de185eaee6dde4e2644ee123d8fe`.
- Candidate PR includes Chrome-like Menu/Saved Pages/Neon UI, Search Homepage, Offline Video and Neon integration, Auto Update, and the current project policy/tracking documents.
- Initial exact-head Android Build #848 (`46424334205`) passed on app/source head `7e9392d874f8de185eaee6dde4e2644ee123d8fe`; artifact `rain-android-build` ID `15381575342` uploaded. After syncing the consolidated plan and Offline Video tracker, Android Build #854 (`46425457529`) passed all stages on source head `d633ea4a98604d5112161a833b7a6189179fd365`; artifact `rain-android-build` ID `15380234445` uploaded. A final exact-head CI run is required for the latest docs-only commit `352ce5aa04d9add1e89024014d1c8e832baa14dd` before PR #77 is marked ready.
- Static integration checks confirm `applicationId = com.rain.browser`, `versionCode = 7`, `versionName = 0.1.6`, updater enabled with the expected certificate digest, and `.github/workflows/android-release.yml` is byte-for-byte identical to `main`.
- PRs #68 and #72 were closed without merge: #68 remains a historical record for a previous device test; #72's dashboard proposal was superseded by the CEO-approved search-only homepage. Source PRs #52, #69, #70, #71, #73, #75 and #76 were also closed without merge after confirming all their changed file paths are covered by PR #77.
- No PR was merged, no Official APK or GitHub Release was created, and no signing identity or Release workflow was changed. Physical-device acceptance remains mandatory after installing the authorized update.


## 12. Candidate smoke-check follow-up — 2026-11-30

- PR #77 exact candidate Build #858 (run 46427298896, head b82700515c4af3fb7d15d03dd556efb6d4d1ac54) passed Lint, Debug APK build, Unit Tests and Android 16 instrumentation; it failed only in the final install/launch smoke check at the first 30-second process sample.
- Captured diagnostics showed UpdateGateActivity resumed and ActivityManager still associated the app with PID 4592; the smoke script immediate pidof lookup returned empty. No FATAL EXCEPTION or app-process death event was present in the captured log. This is evidence of a process-observation mismatch, not proof of an application crash.
- Updated .github/scripts/android16-smoke-test.sh to fall back to Android ps -A -o PID,NAME when pidof returns empty. The 30-second stable-PID assertion remains intact; a genuinely missing process or changed PID still fails. Exact-head CI revalidation is required before PR #77 can be marked ready.
- Latest candidate branch head at this documentation update: 31a0e3d33550d2eaeee33966799fd282a0782a1c. PR #77 remains Draft/open. No PR merge, Official APK, GitHub Release, Keystore, Signing Certificate, application ID or Release workflow change was made.
- Physical-device acceptance remains Not run and must wait until the authorized update is installed on the existing app.


## 13. Final integrated candidate verification — 2026-11-30

- Latest integrated candidate: `integration/rain-0.1.6-candidate`, commit `d3a513872cd3b7c2377f5cd48054fda3598028fa`; Draft PR [#77](https://github.com/phukthaisongp1-collab/Rain/pull/77) targets `main`.
- Exact-head Android Build #865 (run `46429764342`) completed with conclusion **success** on that exact commit. The single job passed lint, debug APK build, unit tests, KVM validation, Android 16 instrumentation, and install/launch smoke test. Artifact `rain-android-build` ID `15384843101` was uploaded.
- The earlier Build #858 failure and cancelled intermediate runs are historical; they are superseded for candidate CI status by successful exact-head Build #865.
- PR #77 currently remains open and Draft; GitHub reports mergeable/clean. No PR reviews or comments are recorded. This is preparation evidence only and is not CEO approval to merge.
- Candidate configuration rechecked: `applicationId=com.rain.browser`, `versionCode=7`, `versionName=0.1.6`. Candidate `.github/workflows/android-release.yml` has the same blob SHA as `main` (`2c3ffe403621aedb61f4bbfec6dd372d392ef5ce`); the Release workflow was not changed.
- The current CI run validates the integrated source and automated emulator checks. Physical-device acceptance remains **not started** and must wait until an authorized 0.1.6 update is installed over the existing app; then execute Phase 6 Batches A–F.
- No PR was merged; no Official APK or GitHub Release was created or published; no Keystore, Signing Certificate, application ID, or Release workflow was changed.
- Because this status correction changes repository documentation after Build #865, obtain a fresh exact-head CI result before marking PR #77 ready for review.


## 14. Latest exact-head CI confirmation — 2026-11-30

- The documentation update at candidate head `f7d121474c07ff0c401b7df4bbf5f1edb7e9a5a5` was verified by Android Build #866 (run `46432454375`), which completed with conclusion **success** on that exact SHA.
- The job passed lint, Debug APK build, Unit Tests, KVM validation, Android 16 instrumentation, and the 30-second install/launch process-stability smoke test.
- Candidate PR #77 remains open and Draft pending final exact-head revalidation after this tracking update; GitHub previously reported mergeable/clean.
- The candidate Release workflow remains unchanged: `.github/workflows/android-release.yml` has the same blob SHA on candidate and `main` (`2c3ffe403621aedb61f4bbfec6dd372d392ef5ce`). PR #77 does not modify that file.
- The PR file list contains 73 files and does not include the Release workflow. The Android Build workflow was adjusted only for candidate branch CI triggers.
- Physical-device acceptance remains not started. Gate A–F must wait until the authorized 0.1.6 update is installed over the existing app.
- No merge, Official APK, GitHub Release, Keystore change, Signing Certificate change, or Release workflow change has occurred.


## 15. Post-merge Android 16 smoke-check correction — 2026-12-01

- After PR #77 was merged as commit `57552e322087b18ba638d82ff9bc4a1ee91558ec`, Android Build #870 (run `46478492006`) passed Lint, Debug APK build, Unit Tests, KVM validation, and Android 16 instrumentation, but the install/launch smoke check failed at its first process sample.
- Review of artifact `15406532732` showed that `UpdateGateActivity` was still `RESUMED` and ActivityManager still associated the app with PID `4500`; the process had not been shown to exit. No RAIN `FATAL EXCEPTION` or app-process-death evidence was present. The failure was a process-detection false negative, not a confirmed app crash.
- The earlier fallback `ps -A -o PID,NAME` depended on Android toolbox `ps` option formatting and did not reliably identify the live process. The CI smoke script now checks, in order: `pidof`, the portable standard `ps -A` output (PID plus final process-name column), and an exact-package ActivityManager `ProcessRecord` fallback. The 30-second same-PID stability assertion is unchanged.
- Failure diagnostics now also capture the complete Android process table and ActivityManager tracked-process list alongside Logcat, process-exit information, and Activity/task state.
- Hotfix branch: `fix/android16-smoke-process-detection-20261201`; latest commit: `ad46647a915c590907895aa61a4855e016f27305`. Exact-head CI and review are pending; do not report the fix as passed until the new run completes successfully.
- Android Signed Release Verification #25 (run `46478491977`) passed on merge commit `57552e322087b18ba638d82ff9bc4a1ee91558ec`, including validation of the existing Keystore, signed APK signature, package identity, and version metadata. This verification uploaded an Actions artifact only; no GitHub Release was published.
- No app runtime source, application ID, Keystore, Signing Certificate, or Release workflow was changed. Physical-device acceptance remains pending until an authorized update is installed over the existing app; Phase 6 batches A–F have not started.


## 16. PR #78 merge and post-merge CI confirmation — 2026-12-01

- CEO approved merging PR [#78](https://github.com/phukthaisongp1-collab/Rain/pull/78), `fix(ci): stabilize Android 16 process detection`, from `fix/android16-smoke-process-detection-20261201` into `main`.
- PR #78 head `3ddef726bc1a6d60ae23628c594a698d01f0acdc` was validated by Android Build #871 (run `46480417364`) with conclusion **success**. The smoke log reported `SMOKE_RESULT=PASS` and stable PID `4432` for the complete 30-second observation.
- PR #78 merge commit and current `main` HEAD: `225a1acda3cc18021ca69ea45efa97d73d723c34`.
- Post-merge Android Build #872 (run `46498601556`) completed with conclusion **success** on that exact merge commit. All job steps passed: Lint, Debug APK build, Unit Tests, KVM validation, Android 16 instrumentation, install/launch smoke test, and diagnostics upload.
- The correction changes CI process detection and diagnostics only. It does not change app runtime source, application ID, Keystore, Signing Certificate, or Release workflow.
- No Official APK or GitHub Release has been published. Physical-device acceptance remains **pending** until the authorized 0.1.6 update is installed over the existing app; only then may Phase 6 Batches A–F begin.


## 17. PR #79 merge and post-merge Android Build #874 — 2026-12-01

- CEO approved merging documentation-only PR [#79](https://github.com/phukthaisongp1-collab/Rain/pull/79), which records PR #78's merge and Android Build #872 result.
- PR #79 head: `0a17ad27b7dee2f219dbdec711ea2a97dcf28de8`; PR #79 was merged using squash merge.
- Merge commit and resulting `main` HEAD: `76b180b5c187e7cc68f7a269465b02affb9ae984`.
- PR #79 exact-head Android Build #873 (run `46500103578`) passed before merge.
- Post-merge Android Build #874 (run `46504713963`) completed with conclusion **success** on the exact merge commit. All job steps passed: Lint, Debug APK build, Unit Tests, KVM validation, Android 16 instrumentation and install-launch smoke test, and diagnostics upload.
- This PR changes project documentation only. No app runtime source, application ID, Keystore, Signing Certificate, or Release workflow was changed.
- No Official APK or GitHub Release has been published. Physical-device acceptance remains **pending** until the authorized 0.1.6 update is installed over the existing app; only then may Phase 6 Batches A–F begin.


## 18. CEO-approved Google Search homepage follow-up — 2026-12-01

- The CEO reviewed the RAIN 0.1.6 custom homepage and directed that the app return to the live Google Search website as the homepage. The CEO selected the explicit behavior: Google is always the homepage, even when DuckDuckGo is selected in Settings.
- Approved scope: newly created tabs, Home button, and RAIN logo load `https://www.google.com/`; the RAIN custom HTML homepage is no longer used as the active homepage.
- Preserve the Google/DuckDuckGo setting and saved preference. DuckDuckGo remains selectable and continues to control plain-text searches entered through RAIN's address field. Homepage navigation itself always uses Google.
- Preserve exact persisted-tab restoration: existing saved tabs and active index must be restored, not forcibly replaced with Google at app startup. A blank or invalid restored tab falls back to Google.
- No changes are authorized to app identity, architecture, WebView security/navigation policy, Keystore, Signing Certificate, or Release workflow.
- Implementation branch: `fix/google-search-homepage-0.1.7-20261201`. Source implementation commit: `e242406b9e912ad2ed08109064451930fa15e27a`. Exact-head CI and PR review are pending.
- Target: RAIN 0.1.7 follow-up. This work does not authorize PR merge or creation/publication of a 0.1.7 APK/Release.
- Physical-device verification must occur only after the authorized 0.1.7 update is installed. Keep it separate from GitHub development progress.


## 19. CEO-approved Neon Kawaii visual refinement — 2026-12-01 (VR-01)

- The CEO approved using the supplied single-file HTML/CSS/JS cyber-neon UI sample as the primary visual reference for a further RAIN visual refinement. The sample demonstrates the desired composition: dark navy atmosphere, restrained cyan/violet/pink neon, subtle rain and circuit-grid texture, a cute mascot, two-column tab cards, a compact browser bar, and a centered confirmation dialog.
- This is a visual refinement of the existing Neon Cyberpunk Kawaii system (P3-07–P3-11), not a new browser architecture or feature scope. Implement natively in the existing Android/Kotlin UI; do not embed the sample HTML as the browser UI or replace the existing WebView/browser shell.
- Apply the visual language consistently to RAIN-owned screens and popups. Start with the browser shell, tab overview, and shared app-owned dialog surfaces, then propagate the same shared components/tokens to the remaining app-owned screens already covered by the Neon specification.
- Use the existing local mascot/vector asset where suitable; do not use emoji as a substitute for final mascot artwork. Rain/grid decoration must remain subtle, performant, non-interactive, and must never overlay or alter website-rendered WebView content or Android system-owned UI.
- Do not add decorative controls that have no real action. Existing actions, tab/session behavior, address-bar behavior, navigation guards, repositories, security policy, localization, accessibility, and persistence must remain unchanged.
- User acceptance is explicitly visual and remains pending: a passing build/CI or PR merge does not mean the CEO has accepted the appearance. After the authorized update is installed, the CEO will review the actual app; if the appearance is not satisfactory, record the feedback and revise the visual implementation before calling the design accepted.
- Implementation branch: `design/neon-kawaii-visual-refresh-0.1.7`. No PR merge, Official APK, GitHub Release, Keystore/signing change, or Release workflow change is authorized by this task.


### VR-01 implementation update — PR #82 (2026-12-01)

- Draft PR [#82](https://github.com/phukthaisongp1-collab/Rain/pull/82) is open from `design/neon-kawaii-visual-refresh-0.1.7` to `main`.
- Source commit at PR creation: `6fccecc570ab2fcb69d733d50abac7edb9bce922`.
- Initial native UI refinement covers `activity_main.xml`, `TabOverviewDialog.kt`, `BrowserMenuSheet.kt`, `RainAlertDialogBuilder.kt`, and shared toolbar/address/status/popup drawable resources. Existing tab selection, swipe-to-close, close/new-tab callbacks, menu action callbacks, and dialog button callbacks are preserved in the reviewed diff.
- Exact-head Android Build #888 (run `46526889274`) passed on latest PR head `6f1bb0f750cf220e894dff8a2f71ced672b92d01`; all steps passed, including lint, debug APK assembly, unit tests, KVM verification, Android 16 instrumentation and install/launch smoke. PR #82 remains Draft and unmerged pending CEO merge approval. Do not treat physical-device or visual design acceptance as complete.
- PR #81 H-02 was merged by CEO approval as `00202832098118a1fc3550c27456175de77980c3`. Post-merge Android Build #880 and Android Signed Release Verification #881 both completed successfully on that exact main commit. No 0.1.7 Official APK or GitHub Release was created.
- VR-01 full app-owned UI coverage audit completed on 2026-12-01 against all six Activities in the manifest, browser management/dialog surfaces, menu/tab panels, and app-owned player/update controls. PR #82 includes the Saved Pages viewer chrome correction and routes player speed/track selection dialogs through the shared Neon dialog builder. The source-level coverage matrix is recorded in `docs/RAIN_NEON_CYBERPUNK_UI_SPEC.md` Section 10. Exact-head Android Build #888 passed on latest PR head `6f1bb0f750cf220e894dff8a2f71ced672b92d01` (run `46526889274`), including lint, debug build, unit tests, KVM, Android 16 instrumentation and install/launch smoke. PR #82 remains Draft/unmerged pending explicit CEO merge approval; no 0.1.7 Official APK or Release is created. Physical-device acceptance and CEO visual acceptance remain pending after an authorized update is installed.


## 20. PR #82 merge — Neon Kawaii UI refinement — 2026-12-01

- CEO-approved PR [#82](https://github.com/phukthaisongp1-collab/Rain/pull/82) was marked ready for review after exact-head Android Build #889 (run `46528100156`) completed successfully on head `4af8408eea11a596442c295a4f8442ed543f2bf3`.
- All Build #889 job steps passed: lint, debug APK build, unit tests, KVM, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- PR #82 was squash-merged with CEO approval. Merge commit and resulting `main` HEAD: `1014f153728ffd18a9a4497d9fdc02b617a795d4`.
- PR #82 applies the Neon refinement across all RAIN-owned UI surfaces, including Saved Pages viewer chrome and shared player speed/track dialogs. Physical-device and CEO visual acceptance remain pending until the authorized 0.1.7 update is installed.
- The post-merge workflow result for merge commit `1014f153728ffd18a9a4497d9fdc02b617a795d4` has not yet been retrieved; do not describe post-merge CI as passed.
- No 0.1.7 Official APK/Release, Keystore, Signing Certificate, application ID, or Release workflow change was made by this merge.

## 21. CEO-approved YouTube-like RAIN Player and Playback Takeover — 2026-12-01

- The CEO authorized full improvements needed to meet the RAIN Player goal: an iPhone-like native-player experience **inside RAIN only**, where websites provide media and the shared RAIN Player takes over supported playback as often as technically possible.
- Dedicated specification: [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md).
- Keep one shared `RainPlayerView` and the existing `PlayerEngine` abstraction for Online and Offline playback. Do not create a second Player UI, repository, database, or download manager.
- The source audit confirms existing gestures and controls (double-tap seek, long-press 2x, brightness/volume swipes, speed, track selection, Fit/Crop, mute, fullscreen and PiP). The gaps are primarily the current MediaPlayer engine's verified format capability, incomplete HLS/Blob/website handoff, download-only validation being used in the playback path, and Player UI/layout polish.
- Task breakdown: OV-20 source/engine audit (source review completed); OV-21 detection and playback-source resolution; OV-22 safe Playback Takeover and Save Offline choice; OV-23 supported online MP4/WebM/HLS engine integration; OV-24 shared Player UI/controls including the red/gray timeline; OV-25 automated regression tests and exact-head CI; OV-26 global format survey; OV-27–OV-31 complete Offline Save/background lifecycle; OV-32 two-layer timeline and Pause buffering. OV-19/Phase 6 is extended for final physical-device acceptance.
- Required flow: detect a supported source, pause the website player, ask whether to **Save Offline**, and use RAIN Player for either choice. Accepting creates an independent complete-source save task; declining does not prevent takeover. Save Offline consent and existing source validation remain separate from playback.
- Scope excludes DASH/MPD, DRM/protected streams, access-control bypass, credential forwarding, and unsupported cross-origin iframe/blob extraction. Unsupported sources must fail honestly and leave website playback recoverable.
- Implementation branch: `feature/youtube-like-player-takeover-0.1.7`, based on main commit `1014f153728ffd18a9a4497d9fdc02b617a795d4`. Specification/tracker baseline is committed; source implementation is in progress on PR #83. Android Build #920 is pending on the current PR head.
- No 0.1.7 Official APK/Release is authorized. Preserve the existing Keystore, Signing Certificate, application ID, Release workflow, browser security policy, and user data.


## 22. PR #83 implementation progress — YouTube-like Player / Playback Takeover

- PR: [#83](https://github.com/phukthaisongp1-collab/Rain/pull/83) — Draft, open, not merged.
- Branch: `feature/youtube-like-player-takeover-0.1.7`.
- Earlier Android Build runs #920 and #932–#937 were cancelled/superseded. Android Build #962 (run `46549473960`) passed on exact prior documentation head `31f52c5746b69597ac439a13fca10fdc984ee621`; this confirms automated CI for that exact prior head only. The documentation changes in this update require a fresh exact-head CI run.
- Implemented on branch so far:
  - Added AndroidX Media3/ExoPlayer 1.11.1 behind the existing `PlayerEngine` and shared `RainPlayerView`.
  - Added Media3 HLS and OkHttp data-source modules; Media3 network requests reuse RAIN's credential-free, DNS/socket-screened HTTP client and URL policy. Playback uses a separate streaming client without the downloader's fixed total-call timeout.
  - Upgraded the shared Player UI to video-first translucent top/bottom overlays, responsive compact controls, timeline, quality/audio/subtitle selection, buffering indicator, and accessibility labels. Existing gestures, speed, Fit/Crop, mute, fullscreen, PiP and Offline Player reuse are retained. The classic red played / gray buffered timeline and bounded Pause-buffering behavior are newly specified as OV-32 and are not yet source-verified.
  - Added a dedicated playback source resolver for public MP4/WebM/HLS; HLS playback playlist validation is separate from the stricter Offline download parser, supports HLS live/VOD and separate audio/subtitle renditions, and rejects DRM/session keys, tokenized/private URLs, Low-Latency/delta playlists and ambiguous sources.
  - Added active-document PerformanceResourceTiming candidates for same-frame MP4/WebM/HLS source discovery. Blob URLs are only handed off when exactly one safe underlying media candidate can be identified; ambiguous or inaccessible sources remain on the website player.
  - Reworked the handoff so the supported website video pauses, the user receives the Save Offline / Not now choice, both choices start RAIN Player, and canceling the choice restores website playback. The Save Offline consent/validation flow remains separate from playback.
  - Added unit coverage for HLS playback playlist security and source-resolution ambiguity/unsupported schemes.
- Not yet verified: final exact-head Android Build, Android 16 instrumentation, actual MP4/WebM/HLS playback on device, visual acceptance, cross-site compatibility, fullscreen/PiP lifecycle.
- OV-21–OV-25 remain In progress until source review and required automated verification pass. OV-27–OV-32 are additional specification tasks and must not be marked implemented based on documentation alone. Android Build #962 passed on the prior exact head; the current documentation update requires a new exact-head run. OV-19/Phase 6 device acceptance remains Not run until the authorized update is installed.
\n\n## 23. Global video-format compatibility survey — 2026-12-01\n\n- The CEO agreed to document a global video-format survey and staged compatibility target as part of the RAIN Player / Playback Takeover workstream. The objective is the widest practical compatibility, not a false guarantee that every format/profile can play on every Android device.\n- The matrix in [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md) Sections 5.1–5.5 covers common and legacy containers, video/audio codecs, subtitle formats, streaming protocols, and HDR/profile dependencies. Formats are classified by implementation tier and must be verified as container + codec + profile + device combinations before being advertised.\n- Tier 1 common formats are prioritized; Tier 2 legacy/extended formats and Tier 3 specialist/professional formats remain an evidence-driven backlog. HLS remains the current streaming implementation scope; DASH, SmoothStreaming, RTSP/RTP, and RTMP require separate implementation decisions. DRM/protected streams and access-control bypass remain prohibited.\n- Media3/ExoPlayer remains the primary engine behind the existing shared Player. No FFmpeg/native decoder library or additional Media3 module is approved by this survey. Any fallback requires a demonstrated compatibility gap, licensing/patent review, APK-size/performance/security/maintenance assessment, and explicit approval before code changes.\n- Added OV-26 to the Offline Video task breakdown and VP-AC-20/21 to the Player specification. Format expansion is not marked implemented merely because the research matrix exists.\n- PR [#83](https://github.com/phukthaisongp1-collab/Rain/pull/83) remains Draft/open/unmerged. Current exact-head commit: `f9093467318da932d753b8978e81a1a7b3b8bba6`; Android Build #959 (run `46540792517`) passed all steps, including lint, debug APK build, unit tests, KVM, Android 16 instrumentation, and install/launch smoke. This CI result verifies the current source head before the documentation update; the updated docs will require a new exact-head CI run.\n- No PR merge, 0.1.7 Official APK/Release, Keystore, Signing Certificate, application ID, or Release workflow change is authorized by this documentation update. Physical-device acceptance remains pending until the authorized update is installed.\n

## 24. CEO clarification — complete Offline Save independent of viewing session — 2026-12-01

- The CEO clarified that the objective is not a generic file-download feature: RAIN should take over supported website video playback as much as practically possible, and when the user accepts **เก็บไว้ดูออฟไลน์ (Save Offline)**, RAIN must continue acquiring the complete video even if the user stops watching before it ends.
- Save Offline is a persistent task independent of RainPlayerView, the WebView, tab, and Activity lifecycle. Closing Player/tab, navigating away, or leaving the app normally must not cancel an accepted task.
- Do not save only the portion watched or treat the playback buffer as a complete offline copy. Finite MP4/WebM must acquire the full source; HLS VOD must acquire all required segments and supported alternate tracks. HLS Master playlist/rendition parity is an explicit gap to resolve.
- HLS Live capture is a distinct bounded recording window: capture available segments from accepted start until user stop or stream end; never promise recovery of pre-capture segments.
- Keep explicit user consent. Declining Save Offline must not prevent supported Playback Takeover. User-facing wording is Save Offline / เก็บไว้ดูออฟไลน์; Android DownloadManager can remain an internal direct-source transport.
- Persist task state and reconcile after process/lifecycle changes. Preserve the existing post-reboot explicit Resume rule. Android Force Stop, OEM battery restrictions, network/storage failures and expired source URLs remain platform/source limitations; do not promise impossible execution.
- Track Playback Takeover, Save Offline completion and Offline playback verification as separate acceptance states. A partially captured file must never be marked Offline-ready.
- Added OV-27–OV-32 and VP-AC-22–VP-AC-34 to the dedicated Player/Offline specifications. Phase 6 Batch E receives complete Offline Save and red/gray timeline/Pause-buffering cases E31–E43.
- PR [#83](https://github.com/phukthaisongp1-collab/Rain/pull/83) remains Draft/open/unmerged. This is a documentation/specification update only; source implementation, exact-head CI, and physical-device acceptance are still pending for the new requirements.
- No PR merge, 0.1.7 Official APK/Release, Keystore, Signing Certificate, application ID, or Release workflow change is authorized by this update.



## 25. CEO-confirmed complete RAIN Player experience — 2026-12-01

The CEO confirmed that the requirements discussed in this conversation describe the complete intended Player experience. This section consolidates and clarifies the existing OV-20–OV-32 scope; it does not authorize a new Player architecture.

- **In-app native-player takeover:** Like the native-player experience observed on iPhone, RAIN should take control of supported website video playback through its own shared Player as often as technically possible. This behavior applies only inside the RAIN app; it is not a system-wide Android player registration. The website supplies the media source and RAIN owns the in-app playback experience.
- **One shared Player:** Reuse `RainPlayerView`, `PlayerEngine`, Media3, and the existing Online/Offline integration. Do not add a second Player, repository/database, or transfer manager.
- **Classic two-layer timeline:** Red indicates the position already played. Gray indicates actual media buffered ahead. Both must reflect real Player state.
- **Pause behavior:** On Pause, red stops while gray may continue advancing when the source/network and bounded Media3 load-control policy allow. Do not force unbounded full-movie RAM buffering or fake progress; stop accurately at the buffer target/source limit.
- **Separate Offline Save:** Buffer is temporary and is not an offline file. When the user accepts Save Offline, the existing Offline Video system must acquire the complete finite video (or the explicitly bounded HLS Live capture window) independently in the background. The task continues after normal Player/tab/app exit where Android permits. The saved item is Offline-ready only after validation and successful playback in the shared Offline Player.
- **Wi-Fi-to-offline use case:** The user can accept Save Offline while connected to Wi-Fi, leave RAIN normally, and later watch the fully saved/verified video where no Wi-Fi is available. This outcome depends on Save Offline completion, not on the gray Buffer bar surviving app closure.
- **Consent:** Declining Save Offline must not prevent supported Playback Takeover. Keep explicit consent and use Save Offline / เก็บไว้ดูออฟไลน์ wording rather than presenting this as a generic file downloader.
- **Authorization scope:** Keep all existing source eligibility, validation, and security checks for this version. A broader source-rights/permission workflow and enhanced authorization UX are deferred to a later version; this does not permit DRM decryption or bypass of authentication, paywalls, tokens, Cloudflare, or other access controls.
- **Honest compatibility:** No promise that every website/source works. Unsupported sources remain recoverable in the website player; do not claim takeover, buffering, or Offline Save succeeded when it did not.

**Tracking:** OV-32 covers the two-layer timeline, bounded Pause buffering, and separation from Save Offline state. VP-AC-32–VP-AC-34 and Phase 6 cases E41–E43 verify the requirements. The dual timeline, bounded Pause buffering, safe HLS redirects, exact-source Blob fail-closed behavior, and Save Offline product wording are implemented in source on PR #83. Android Build #1008 (`46559026738`) passed all stages on exact head `b5b12ae8cf4f5d519c87a447f583eb27d78b66ab`. Physical-device verification remains pending. HLS Live Offline capture and separate HLS audio/subtitle Offline parity remain open.

**Current PR status:** PR #83 remains Draft/open/unmerged. This documentation update does not authorize PR merge, 0.1.7 Official APK/Release, or changes to Keystore, Signing Certificate, application ID, Release workflow, or main.


## 26. Integrated Player + Offline Save implementation batch — 2026-12-01

The CEO authorized the related Player and Offline Save work to be consolidated and implemented as one integrated delivery. This batch continues on the existing PR #83 branch and preserves the approved architecture.

### 26.1 Historical source changes committed before HLS Package approval — superseded by Section 32

- **Player timeline:** `PlayerEngine.bufferedPosition()` exposes Media3's actual buffered position. `RainPlayerView` displays red played progress and gray buffered-ahead progress using separate SeekBar progress layers.
- **Pause buffering:** Media3 LoadControl now uses a bounded 120-second maximum ahead-buffer while respecting its track-based byte target. On Pause, the played position stops while loading may continue until the time target, memory target, or source/network limit. High-bitrate media may stop earlier; no unbounded full-movie RAM buffering is attempted.
- **Timeline tests:** added unit tests for played/buffered separation, clamping, unknown duration, and large 64-bit values.
- **HLS redirect safety:** Media3's OkHttp playback client follows at most five validated redirects, rejects HTTPS downgrade and unsafe/tokenized destinations, and retains DNS/connected-socket screening.
- **Direct media redirect safety:** expanded the existing MP4/WebM validator to reject signed/tokenized query parameters on every redirect hop (including encoded aliases and token/signature suffixes), with network-independent unit coverage.
- **Source attribution:** removed page-wide PerformanceResourceTiming candidates from the native-player bridge. Blob/opaque sources are rejected unless a future implementation can prove the exact underlying source; the website player remains available rather than guessing.
- **Save Offline language:** updated the in-player choice, direct/HLS confirmation, Video Library menu/status, reboot-resume copy, and HLS foreground notifications. Generic browser file downloads are unchanged.
- **Historical HLS limitation at this point:** Media3 HLS playback could support live and separate renditions, but Offline Save was still finite-media-playlist based. This statement is superseded by Section 32, which records the later HLS Package source implementation and its remaining verification gates.

### 26.2 Integrated implementation commits

- PlayerEngine buffered-position API: `e133491cee7d6f91c6bfdbc8f9a1f7bd9d41d406`
- Media3 bounded Pause buffer: `a160c70be6e0eff7d232a24321c6569d4fc733a5`
- Red/gray Player timeline: `c0e1f22dc0668377d36d41164428c565f5c9ebcb`
- Timeline unit tests: `fa9c171f693996ab442f028f4d4c659148ee620b`
- Save Offline copy and UI strings: commits recorded in PR #83 history.
- Safe HLS playback redirect policy/tests and exact-source Blob fail-closed changes: commits recorded in PR #83 history.

### 26.3 Current task status

| Task | Current status |
|---|---|
| OV-20 source/engine audit | Complete |
| OV-21 source detection/resolution | In progress; exact-source handoff and Blob fail-closed behavior implemented; broader website compatibility remains conditional |
| OV-22 Playback Takeover/Save Offline choice | In progress; UI wording updated, consent flow preserved |
| OV-23 MP4/WebM/HLS playback | In progress; Media3 and safe HLS redirects implemented; exact device compatibility pending |
| OV-24 shared Player UX | In progress; red/gray timeline and bounded Pause buffering implemented; visual acceptance pending |
| OV-25 automated verification | Tests added; Android Build #1017 passed on exact PR head `8055eb5e78474e4213e710ec022cd6ada41445b3` |
| OV-26 global format survey | Research/matrix documented; decoder expansion remains unapproved |
| OV-27 persistent Save Offline lifecycle | Foreground HLS service, persisted task state, process recovery and explicit Resume source implemented; integrated/device acceptance pending |
| OV-28 complete-source Offline Save | HLS VOD package source implemented for supported variants and separate audio/subtitle renditions; exact-head CI and integrated/device acceptance pending |
| OV-29 HLS Live Offline capture | Source implemented: consent-based capture, sequence de-duplication, resume, Stop/end finalization and fail-closed gap handling; exact-head CI and device acceptance pending |
| OV-30 Save Offline product language | Source copy updated; Android Build #1017 passed on exact PR head `8055eb5e78474e4213e710ec022cd6ada41445b3` |
| OV-31 unified parity verification | End-to-end automated/device evidence pending |
| OV-32 red/gray timeline and Pause buffering | Source implemented; Android Build #1017 passed on exact PR head; physical-device acceptance pending |

### 26.4 Historical verification and release boundary — superseded by Section 32

- Android Build #966 (run `46553770619`) passed on exact earlier head `ce14892032a5dcd6e444df30356e5f52c793485d`; it does not verify the later integrated source changes.
- Android Build #1017 (run `46563631248`) completed with **success** on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`. All job steps passed: Gradle wrapper validation, lint, debug APK build, unit tests, KVM acceleration, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- The bounded Player buffer respects Media3's track-based byte target; the configured 120-second maximum is an upper time limit, not a promise that every stream/device will buffer for 120 seconds.
- Phase 6 physical-device acceptance remains Not run until the authorized 0.1.7 update is installed and its version is recorded.
- PR #83 remains Draft/open/unmerged. This batch does not authorize PR merge, Official APK/Release, Keystore/Signing Certificate/application ID/Release workflow changes, or direct modification of `main`.


### 26.5 Live playback and handoff lifecycle follow-up — 2026-12-01

- The shared Player now exposes Media3's live-stream state and seekability; the UI identifies live playback and disables seeking when the current stream does not expose a seekable window.
- Live playback position is not written into the finite-video resume store, avoiding invalid DVR/live seek positions being restored as ordinary VOD progress.
- The handoff lifecycle resumes the website video if its tab becomes inactive while a pending native-player handoff is being cleaned up.
- Credential-bearing/tokenized HLS candidate URLs are not retained in the per-WebView playlist registry.
- Android Build #1017 (run `46563631248`) passed all CI stages on exact head `8055eb5e78474e4213e710ec022cd6ada41445b3`.
- These changes improve **Live playback**, not Live Offline capture. OV-29 remains open because the current Offline HLS parser requires `EXT-X-ENDLIST`, the segment downloader expects a fixed finite playlist, and the remux/finalization path requires a complete finite segment set. Do not confuse live seekability with Live Save Offline support.


## 27. Per-source Player handoff — ad-to-movie transition follow-up (2026-12-01)

- **Observed issue:** During real-device use of RAIN 0.1.6, the Save/Download prompt appeared for a pre-roll video advertisement, but did not appear again when the actual movie began.
- **Scope:** Continue the existing PR #83 Player/Offline Save workstream. Do not create another Player, transfer manager, or repository. The same HTMLVideoElement may be reused for multiple media sources, so prompt identity must include the exact source, not only the element ID.
- **OV-33:** Detect a new supported media source on the same video element, issue one prompt for each distinct source session, suppress duplicate events for the same source, and reject stale async handoffs if the element has already switched source.
- **Source implementation:** Added source-aware pending-handoff keys and JavaScript observation of play, playing, loadedmetadata, loadstart, emptied, and ended; the existing active-element polling also checks for source replacement. Exact-source pause validation prevents handing off a stale source.
- **Known limit:** Some sites use one unchanged Blob/MediaSource URL while replacing internal ad/movie segments. That transition cannot be reliably attributed from the current exposed URL; keep unsupported/ambiguous content on the website player rather than guessing.
- **Acceptance:** VP-AC-38 / Phase 6 E50. Android Build exact-head CI and real-device acceptance remain pending for this source change. Physical-device acceptance must wait until the authorized 0.1.7 update is installed.
- **PR boundary:** PR #83 remains Draft/open/unmerged. No merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow, or direct main change is authorized by this tracker update.


## 29. CEO-approved Player behavior refinement — fullscreen-first and simple iPhone-like UI (2026-12-01)

This section is the current authoritative behavior for PR #83 and supersedes earlier generic takeover wording and any checklist rows that say to prompt on inline playback.

### Product behavior
- Online inline video stays on the website player. Inline play/playing/metadata events only update the active source observation; they do not hand off or prompt.
- Website fullscreen entry starts a 5-second timer for the active video source. Exiting fullscreen before the timer expires cancels the pending prompt.
- After 5 seconds, one modal Save Offline prompt appears while website playback continues behind it.
- The prompt stays until explicit Accept or Decline. Disable Back/outside cancellation and timeout. Do not dismiss or stack a second prompt if the active source changes while the first prompt is visible.
- While the prompt is visible, keep observing the active source. Apply the user's eventual choice to the latest source observed for that WebView.
- Accept starts the existing Save Offline path and attempts shared RAIN Player takeover. Decline attempts RAIN Player takeover without enqueuing a save task.
- Every fullscreen video follows the same rule, including advertisements; no ad/movie detection branch.
- If the source is unsupported or fails existing safety checks, leave website playback recoverable and explain the limitation.
- Offline playback always uses the shared RAIN Player, in compact and fullscreen layouts.
- Keep controls simple and familiar. Put secondary actions under More; preserve their existing behavior.

### Implementation status and acceptance
| Task | Status after this implementation batch |
|---|---|
| OV-21 source observation | Existing exact-source tracking retained; handoff is now gated by fullscreen prompt choice |
| OV-22 takeover / Save Offline choice | Updated to fullscreen-only trigger, 5-second delay, persistent modal, and latest-source choice |
| OV-24 shared Player UX | Primary controls simplified; secondary controls grouped under More |
| OV-25 automated verification | New exact-head CI required after this commit batch |
| OV-31 Online/Offline parity | Shared Player retained; Offline compact/fullscreen acceptance remains required |
| OV-33 source-session detection | Source identity retained; while a modal is open the current source is updated without stacking another modal |

### Physical-device acceptance
Add Phase 6 cases E53–E62. Do not start them until the authorized 0.1.7 update is installed and its version is recorded. CI/emulator checks remain separate from physical-device acceptance.

PR #83 remains Draft/open/unmerged. This update does not authorize merge or Official APK/Release publication and does not change Keystore, Signing Certificate, application ID, or Release workflow.


## 30. PR #83 fullscreen Player implementation and exact-head CI — 2026-12-01

### Implementation verified on branch head

- Latest implementation commit: `cc2acfe04a0c52aecea7c77f6498d51362043f18` on `feature/youtube-like-player-takeover-0.1.7`.
- Removed the obsolete `fitButton` reference left behind after moving Fit/Crop into the More dialog.
- Online inline/small playback stays in the website player. Native WebView fullscreen starts a 5-second prompt timer; exiting before expiry cancels it.
- After five seconds, one non-cancelable Save Offline prompt appears while website playback continues. The dialog remains until explicit Accept/Decline; source changes update the source used by the eventual choice without stacking another dialog.
- Accept starts the existing Save Offline flow and attempts shared RAIN Player takeover. Decline attempts takeover without creating a save task. All fullscreen video types, including advertisements, use the same path.
- Offline playback continues to reuse the shared RAIN Player in compact and fullscreen layouts. Primary controls are simple; speed, tracks, Fit/Crop, mute and PiP are grouped under More.
- Existing source validation, DRM/token/access-control protections, repository, downloader, PlayerEngine, Keystore, signing identity and Release workflow remain unchanged.

### Exact-head automated verification

- Android Build #1034 (run `46593455166`) passed on exact head `cc2acfe04a0c52aecea7c77f6498d51362043f18`.
- All steps passed: lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload.
- This verifies automated build/emulator checks only. It is not physical-device acceptance.

### Remaining items — do not mark complete

- HLS Live Offline capture and HLS separate audio/subtitle Offline rendition parity have since received source implementations under the CEO-approved HLS Package architecture; see Section 32. Exact-head CI and post-update physical-device acceptance remain pending.
- Broader website/source compatibility and actual playback/save behavior require post-update physical-device acceptance.
- Phase 6 E53–E62 and other applicable A–F cases remain Not run until an authorized 0.1.7 update is installed and identified.

PR #83 remains Draft/open/unmerged. No merge, Official APK/GitHub Release, Keystore, Signing Certificate, application ID, Release workflow or direct `main` change is authorized by this status update.


## 31. Historical HLS Package implementation snapshot — PR #83 — 2026-12-01 (superseded by Section 32)

### Architecture and code progress

- The CEO approved hybrid storage: MP4/WebM stay single-file; HLS VOD and Live use managed HLS packages.
- HlsPlaylistParser.kt now models master variants and AUDIO/SUBTITLES renditions, and can parse live media playlists only when the caller explicitly opts in. Unsupported discontinuity, byte-range, LL-HLS/delta and DRM constructs remain rejected.
- Added HlsPackageDownloader.kt to build VOD packages containing all supported variants/renditions and to capture Live windows from consent onward. Live capture deduplicates media sequence, resumes from committed local playlist segments, fails closed on missed sequence windows, and exposes a notification Stop-and-Finalize action.
- Added HlsPackageValidator and VideoRepository.markReadyPackage for managed-path, playlist-reference, completion, file-size and package SHA-256 validation before READY.
- HlsDownloadService now routes HLS VOD and Live through package capture. VideoLibraryActivity handles package directories, deletion and retention. VideoPlayerActivity validates the package and opens its local master playlist in the existing shared RAIN Player. Legacy single-file HLS MP4 entries remain playable.
- MainActivity now confirms HLS master playlists as one package operation instead of asking the user to select one variant, preserving all supported variants and separate tracks.
- Existing direct MP4/WebM DownloadManager behavior, app identity, signing, release workflow and browser security boundaries are unchanged.

### Verification and remaining work

- Historical source head before the integrated source-review pass: `c7d0585244ed3df5c7adb7c6f3efb133b935b01e`.
- Historical Android Build #1060 (run `46606689169`) was pending on that old code head. This status is superseded by Section 32.
- Source review and CI must confirm package generation, retry/recovery, live stop/finalize, variant/audio/subtitle playback, and cleanup before OV-28/OV-29 can be marked CI-verified.
- Physical-device HLS-P01–HLS-L06 and the remaining Phase 6 A–F cases remain Not run until an authorized 0.1.7 update is installed and its version/build recorded.
- PR #83 remains Draft/open/unmerged. No merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow or direct main change is authorized.


## 32. HLS Package implementation source review and current delivery status — 2026-12-01

This section supersedes earlier OV-28/OV-29 rows and status statements in Sections 26 and 31 that described separate HLS audio/subtitle Offline rendition parity and HLS Live Offline capture as not implemented. Those entries remain historical snapshots from before the CEO approved the HLS Package architecture.

### Current implementation on PR #83

- MP4/WebM remain single-file downloads through Android DownloadManager.
- HLS VOD uses managed packages containing supported video variants, separate AUDIO/SUBTITLES renditions, local media playlists, verified segments and initialization maps.
- HLS Live uses the same package structure. Capture starts only after explicit consent, records source fingerprints and sequence baselines, de-duplicates overlapping windows, resumes from committed local playlists, and finalizes on **หยุดและบันทึก** or a valid stream end.
- Sequence gaps/regression/overflow, source-rendition changes, missing required renditions, malformed playlists, unsafe references and incomplete package graphs fail closed.
- Package assets, playlists and capture-state files use temporary same-directory writes and rename-based replacement so the previous committed file remains until the replacement is complete.
- The package validator checks master/media playlist roles, rendition-group references, subtitle URI presence, finite ENDLIST placement, local managed references, non-empty assets and package-tree SHA-256.
- The existing `VideoRepository`, `HlsDownloadService`, `HlsSegmentDownloader`, `HlsHttpClient`, `VideoLibraryActivity`, `VideoPlayerActivity`, `RainPlayerView` and Media3 path are reused. No second Player, repository/database or transfer manager is introduced.
- Existing DRM/authentication/paywall/token/private-network/Cloudflare and WebView-credential boundaries remain unchanged. Legacy HLS single-file MP4 entries remain playable.

### Integrated source review findings fixed

- Fixed malformed newline serialization for a single-media HLS source's generated master playlist.
- Tightened package validation to reject malformed/empty/nested master playlists, unfinished or trailing media playlist entries, missing local assets, dangling AUDIO/SUBTITLES groups and subtitle renditions without local playlist URIs.
- Corrected blank AUDIO URI handling for in-band audio and matched renditions by exact group ID and source URL.
- Added fail-closed HLS variable substitution and invalid rendition-attribute checks.
- Bound Live recovery to persisted source fingerprints and rejected sequence regression/overflow or skipped sequence windows.
- Replaced delete-before-rename behavior with same-directory rename replacement for committed capture state, playlists and package assets.
- Added regression tests for the above parser/validator cases.

### Current verification and acceptance gates

- Source and documentation are synchronized on the current PR #83 branch. The latest exact-head Android Build must be green on the latest PR commit; check PR #83 for live status. Build #1069 on an older head is historical evidence only.
- Previous Build #1069 passing on the older implementation head remains historical evidence only; it does not verify the current code or this documentation update.
- GitHub development is tracked separately from physical-device acceptance. Phase 6 remains Not run until an authorized 0.1.7 update is installed and its version/build recorded.
- **Shared-player READY gate implemented:** HLS packages remain `PENDING_PLAYER_VALIDATION` after structural validation. The user opens the package through the existing shared `VideoPlayerActivity` / `RainPlayerView`; Media3 `STATE_READY` invokes `VideoRepository.markReadyPackage`, which revalidates managed path, size and SHA-256 before promoting to READY. A prepare error marks the pending package corrupted. No second Player/engine is added.
- PR #83 remains Draft/open/unmerged. No merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow or direct `main` change is authorized.


### Shared-player readiness gate correction — 2026-12-01

The prior statement that READY-before-player-validation remained unresolved is superseded by the current source. The transfer service stores a structurally validated package as `PENDING_PLAYER_VALIDATION`; the library exposes it for first-open validation; the shared Player's successful Media3 prepare callback is the only route to `VideoRepository.markReadyPackage`. Package integrity is rechecked at promotion. If prepare fails, the package is marked corrupted, not READY. This uses the existing Player and engine. Exact-head CI and physical-device acceptance are still tracked separately.

### PR #83 — Final HLS recovery and package-graph hardening — 2026-12-01

- The source review now validates recovery of every committed HLS Live segment rather than silently skipping missing local files. Segment filenames must match the contiguous media-sequence order; initialization maps must exist and remain inside the managed package; malformed or missing capture baselines fail closed.
- A committed local playlist with a missing sequence, missing segment, missing map, invalid header, or non-final ENDLIST cannot be resumed as a complete package.
- HLS package validation now verifies reachability: every package asset must be referenced from the local master/media playlist graph, except the known Live capture metadata file `capture.properties`. Stale rendition folders and orphan assets prevent package validation.
- Added regression coverage for missing/out-of-order Live segments, missing maps, trailing ENDLIST entries, and orphan package assets.
- Reviewed source commit before this documentation synchronization: `6d632b5e3930fde86505478f601fb7a0a244a67f`. Build #1123 (run `46623137885`) was queued on that source head; a final exact-head build is required after all documentation updates. Build #1102's `Long.SIZE` compile failure was corrected to `Long.BYTES`; no CI pass is claimed yet.
- The existing two-stage HLS READY gate remains: structural validation → `PENDING_PLAYER_VALIDATION` → successful shared Media3 prepare → repository graph/size/SHA-256 revalidation → READY.
- Physical-device acceptance remains separate and Not run. PR #83 stays Draft/open/unmerged; no merge, Official APK/Release, or signing/release workflow changes are authorized.


### Exact-head CI correction — 2026-12-01

Build #1123 failed because the Live recovery baseline check referenced a rendition playlist variable outside its scope. The fix defines the playlist path within the per-rendition polling loop in commit `be728e758714d222fe13b9954ea7ff4e2ef9251a`. Build #1129 (run `46623953842`) was queued on that corrected source head; final documentation synchronization still requires a new exact-head build.

### PR #83 — Preserve Live capture identity after stream end — 2026-12-01

- Persisted Live capture mode is now checked before the service reclassifies a source on recovery. If a captured Live stream has ended and its playlist now carries ENDLIST, RAIN resumes Live capture from the saved post-consent baseline rather than switching to full VOD download.
- The Live mode marker is atomically stored in managed `capture.properties`; conflicting or corrupt mode data fails closed.
- Added a regression test for persisted Live intent and rejection of a Live-to-VOD mode switch.
- Android Build #1140 (run `46625474649`) was running on source head `50cf1feb3d30ade5fd8589f3b9a2a8bd2cc5c8bc`; final exact-head CI after this documentation update remains required. Device acceptance remains separate.

## 34. PR #83 handoff audit — fullscreen source timer and 0.1.7 candidate metadata — 2026-12-01

- Reviewed the current PR #83 source against the CEO-approved fullscreen-first behavior and found that a source change during the pending five-second interval did not restart the timer, despite the master behavior note requiring a fresh interval for the new source.
- Fixed in MainActivity.kt: a prompt timer is now scheduled only for a resolved active source; repeated events for the same source do not restart it; a different source cancels the old timer and starts a new five-second interval. Once the dialog is visible, it remains persistent and the eventual choice still uses the latest source payload.
- Source commit: 7439d04766f5ce0ceb30558e494abba1fb622151.
- Set the 0.1.7 candidate metadata in app/build.gradle.kts to versionName 0.1.7 / versionCode 8, following the published 0.1.6 versionCode 7. Commit: 25cd01578d27ad5a267adb44a899bd7419165822.
- Updated README.md to match the Android 16/API 36 baseline, current Gradle/JDK configuration, candidate version, protected signing environment variables and security boundaries. Commit: b3329ad3bbbf49388342abad9a4947febc346185.
- Added VP-AC-54 and Phase 6 E63 for source changes during the pending timer.
- Android Build #1144 (run 46625756364) on the prior documentation head was cancelled during lint/build; it is not a pass. A fresh Android Build must pass on the exact final PR #83 head after all documentation synchronization.
- GitHub implementation/source review is separate from physical-device acceptance. Gate 1 remains complete after this synchronization; Gate 2 remains open until exact-head CI passes. Gates 3–5 and Phase 6 A–F/HLS acceptance remain pending until the authorized 0.1.7 update is installed and its version/build recorded.
- PR #83 remains Draft/open/unmerged. No merge, Official APK/GitHub Release, Keystore, Signing Certificate, application ID, Release workflow or direct main change is authorized.

## 35. PR #83 — Offline Player Activity lifecycle and exact-head CI completion — 2026-12-01

This section supersedes the older pending/running/cancelled CI snapshots in Sections 30–34 for the candidate source head identified below. It does not supersede physical-device acceptance or release approval requirements.

- Current candidate head: 5c832ef43bb9144d8371fe7f85ed0816a48e713b on feature/youtube-like-player-takeover-0.1.7.
- Lifecycle fix: VideoPlayerActivity no longer creates/starts the offline Player from an asynchronous validation callback before the Activity is resumed. It defers one start until onResume; onResume consumes and clears the pending start, while onDestroy clears it without starting playback. Existing shared Player, Media3, PiP and HLS READY validation architecture is retained.
- Source commit: 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- Exact-head Android Build #1161: run 46628478957; latest rerun job 142578135728 completed with conclusion success. All job steps passed: Android SDK/JDK setup, Robolectric runtime preparation, lint and debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload. The initial attempt failed only while Maven Central returned HTTP 429 for a Robolectric runtime dependency; the rerun passed.
- Gate 1 — source/repository review: complete for this candidate. Gate 2 — exact-head automated CI: passed on the exact head above.
- Candidate metadata: versionName 0.1.7, versionCode 8; application ID remains com.rain.browser. Existing signing identity and release configuration are not changed.
- Branch comparison: main...feature/youtube-like-player-takeover-0.1.7 is 335 commits ahead and 0 behind at the time of this record.
- Remaining acceptance: Gates 3–5, Phase 6 A–F, E63/E64, HLS-P01–P12 and HLS-L01–L11 remain device tests, Not run until an authorized 0.1.7 update is installed and the installed version/build are recorded. Saved Pages actual-provider MHTML rendering and visual/accessibility acceptance are included in this device phase.
- Release boundary: PR #83 remains Draft/open/unmerged. Do not merge it, publish an Official APK/GitHub Release, change Keystore/Signing Certificate/application ID/Release workflow, or modify main without explicit CEO approval.

## 36. PR #83 approved GitHub development scope closeout — 2026-12-01

This is the current workstream closeout snapshot for the approved 0.1.7 Player / Playback Takeover / Offline Save candidate. Historical task rows above remain as audit snapshots; this section supersedes their older implementation/CI-pending wording.

| Task | GitHub development status | Separate remaining acceptance |
|---|---|---|
| OV-20 | Source/engine audit complete | None beyond consolidated device acceptance |
| OV-21 | Source detection/resolution and exact-source handling implemented | Cross-site/device compatibility cases |
| OV-22 | Fullscreen prompt, Accept/Decline, persistent modal and shared Player takeover implemented | Real-device takeover/restore behavior |
| OV-23 | Shared Media3 MP4/WebM/HLS playback path implemented | Actual-device/codec/source compatibility |
| OV-24 | Shared Player UX and secondary-control grouping implemented | Visual, accessibility and responsive device review |
| OV-25 | Regression tests and exact-head Android Build #1161 passed | No outstanding GitHub CI item on the reviewed head |
| OV-26 | Format survey and support matrix documented; decoder expansion remains unapproved | No decoder expansion is in this approved scope |
| OV-27 | Persistent Save Offline lifecycle, foreground HLS service and explicit recovery/Resume implemented | Device background/reboot/OEM behavior |
| OV-28 | MP4/WebM and supported HLS VOD package/rendition implementation complete | Actual-source and offline track verification |
| OV-29 | Consent-based HLS Live capture, recovery and finalization implementation complete | Actual Live source/recovery device scenarios |
| OV-30 | Save Offline wording and consent presentation implemented | Device wording/layout review |
| OV-31 | Source-state separation and acceptance mapping implemented; automated candidate workflow passed | Unified end-to-end parity acceptance remains in Phase 6 |
| OV-32 | Red played / gray buffered timeline and bounded Pause buffering implemented | Actual-device playback/buffer semantics |
| OV-33 | Per-source handoff identity and source-change handling implemented | Ad-to-content/device source-transition cases |
| VP-AC-54 / E63 | Source-session five-second timer behavior implemented | Physical-device timing/source-change case |
| VP-AC-55 / E64 | Activity-resume deferred offline Player start implemented | Physical-device resume/destroy lifecycle case |

**GitHub Development result:** 100% of the approved PR #83 implementation, source-review, repository documentation and exact-head automated verification scope is complete on candidate source head 5c832ef43bb9144d8371fe7f85ed0816a48e713b, with Android Build #1161 passing all stages. This is not a claim that Phase 6, real-device acceptance, final visual approval or release approval is complete.

**Physical-device workstream:** OV-08, OV-19, OV-31 end-to-end parity, Phase 6 A–F, E63/E64, HLS-P01–P12, HLS-L01–L11, Saved Pages MHTML/provider behavior and visual/accessibility acceptance remain Not run until an authorized 0.1.7 update is installed and its installed version/build recorded.

PR #83 remains Draft/open/unmerged. No Official APK/GitHub Release, Keystore/Signing Certificate/application ID change, Release workflow modification or direct main change is authorized.


## 37. 0.1.7 update workflow and in-app updater preparation — 2026-12-01

- CEO approved a narrow version alignment in `.github/workflows/android-release.yml` on PR #83 branch only: expected app version `0.1.7` / `versionCode 8`; generated APK and checksum asset names, Release title and notes now use `0.1.7`.
- Workflow commit: `7043d5dcdd537fb8e57b26b0cda508bbedae65ae`.
- Existing Auto Update is confirmed enabled in `UpdateGateActivity` (`AUTO_UPDATE_ENABLED = true`) and declared as the Launcher Activity. The existing flow checks GitHub Latest Release and `rain-update.json`, downloads the named APK, validates SHA-256, application ID, versionCode/versionName and pinned Signing Certificate SHA-256, then opens Android Package Installer for user approval.
- No updater implementation, release trigger, signing procedure, Keystore, certificate pin, application ID or publish condition was changed. No Official APK/GitHub Release was created. `main` remains unchanged; PR #83 remains Draft/open/unmerged.
- Next verification: run exact-head Android CI after documentation synchronization; then use the protected signing workflow only when authorized, verify the signed APK identity/certificate, and complete real-device update tests after the authorized 0.1.7 installation. Device acceptance is separate from CI.


## 38. Auto Update download reliability correction — 2026-12-01

- Reviewed the existing in-app update path and found the APK download shared a 15-second total OkHttp call timeout with small metadata requests. This was too restrictive for APK downloads on slower mobile networks.
- Added a dedicated download client with a 30-second idle-read timeout and no short total call timeout; metadata checks retain the existing bounded request timeouts.
- All existing safety gates remain: trusted GitHub Release URL, release metadata, APK size cap, SHA-256, package name, version code/name, pinned Signing Certificate SHA-256, and user-confirmed Android Package Installer.
- Source commit: `aeebe9a01c96734dcd445d7da6dfb1cac99433eb`. Documentation commits: `b3d66ddd4a939c8889e58d46a206a87b6e660049`, `e0a267e5926a5d3ceec5709485daf7efb5322ba9`.
- Exact-head CI and actual update installation on the target phone remain pending. No Official APK/GitHub Release was created; PR #83 remains Draft/open/unmerged.


## 39. Current project handoff — RAIN Browser 0.1.7 (2026-12-01)

This section supersedes the older PR #83 Draft/open/unmerged and pre-update candidate status statements in historical sections above. Retain those entries as audit history; do not use them as the current status.

- **Installed app confirmed by owner:** RAIN Browser **0.1.7**, versionCode **8**, package **com.rain.browser**. The owner confirmed the update was installed on the phone on 2026-12-01.
- **Current integrated source:** PRs **#78, #79, #80, #81, #82 and #83 are merged**. Latest merge is PR #83, merge commit **551fe5a141daa0fd3caa764bcd4c89ae64cb64bf**.
- **Automated verification:** Android Build **#1176** (run **46644303564**) passed; Android Signed Release Verification **#29** (run **46644303631**) passed for the same merge commit.
- **Signed APK artifact:** GitHub Actions artifact ID **15486956733**, artifact **rain-signed-release-apk**. The delivered APK was **rain-0.1.7.apk**, SHA-256 **f1352e275f9673dc9dbc080fb0837c5ebd2141f09cd1ea3b56ed9f0bee1fe162**. This was a signed workflow artifact supplied for manual installation, **not** an Official GitHub Release.
- **Release state:** GitHub Releases did not contain a v0.1.7 release at the time of this handoff; latest published release was v0.1.6. Do not create a tag, Official APK or Release without explicit CEO approval.
- **Current development boundary:** Do not revisit older unrelated open PRs. Work only on the newest issues/tasks the owner explicitly identifies. Do not merge PRs without explicit approval.
- **Next action:** Ask the owner to report the remaining problems observed after installing 0.1.7. Record each issue, map it to the existing task/spec, and ask for approval/spec clarification before coding if scope is not already approved.
- **Physical-device acceptance:** Separate from GitHub development. The owner has confirmed installation, but no detailed Phase 6 acceptance results have yet been supplied. Do not mark Phase 6, HLS-P/HLS-L, E63/E64, Saved Pages MHTML provider behavior, visual/accessibility or end-to-end device acceptance as passed without recorded test evidence.
- **Documentation hygiene:** Older sections in this tracker and working-rules document contain historical snapshots that say PR #83 is still open. This Section 39 and the current handoff document are the later source of truth for the 2026-12-01 state. When refreshing documentation later, preserve historical records and add a dated superseding status rather than silently rewriting audit history.
- **Protected constraints:** preserve the original Android Keystore, Signing Certificate, application ID com.rain.browser, and Release workflow. Do not uninstall the existing app or clear its data. Do not modify main directly. Do not create/publish Official APK or GitHub Release, and do not merge PRs, without explicit approval.
- **Auto Update caution:** updater-related source exists in the repository, but do not assume that implementation presence equals owner authorization to change or test it. The current delivery path used for 0.1.7 was manual download/install; follow the owner's latest explicit instruction before any updater work.
- **Required startup sequence for the next GPT/Developer:** (1) open this handoff document; (2) read docs/RAIN_WORKING_RULES_AND_TRACKING.md; (3) read the current master tracker and the specific feature spec; (4) verify current GitHub main/PR/CI state only if needed for the requested task; (5) continue from the owner's latest issue without redoing the entire historical audit.

**Workstream status at handoff:** GitHub integration through PR #83 and the exact signed 0.1.7 artifact verification are complete. Post-update physical-device acceptance is not yet evidenced as complete. The application must not be described as fully device-accepted or officially released.


## 40. CEO-approved 0.1.8 full UI reference match — 2026-12-01

- **Approval:** CEO approved implementation across every file related to RAIN-owned UI, using the three supplied references as the authoritative direction: Main Browser, two-column Tab Overview, and centered confirmation Popup.
- **Branch:** `feature/ui-reference-match-0.1.8`.
- **Scope:** all RAIN-owned Activities, layouts, dialogs, menus/sheets, cards, controls, local graphics, loading/empty/error states and shared presentation resources. Screens without a dedicated screenshot inherit the same dark cyberpunk/neon frame, cyan/magenta/violet palette, mascot artwork, spacing and typography language.
- **Protected boundaries:** preserve browser behavior, callbacks, persistence, security, WebView website content, Android system-owned surfaces, Player timeline red/gray semantics, application ID, original Keystore/Signing Certificate and Release workflow. No direct main changes, PR merge, Official APK or GitHub Release without their separate approval.
- **Initial implementation slice:** Main browser toolbar and mascot footer/status panel; shared popup/toolbar/status styling; local heart/skull-cat/circuit vector resources; tab overview; shared alert dialog header; browser menu; Private Browsing; Video Library; Video Player loading surface; Saved Pages viewer chrome; Update Gate loading surface.
- **Current status:** source implementation in progress; full inventory/review, exact-head lint/build/unit/instrumentation CI and documentation synchronization remain required before GitHub development completion. CEO visual acceptance remains pending post-update physical-device review.
- **Asset limitation:** the current local vector circuit and skull-cat/heart artwork are lightweight structural artwork. They do not yet reproduce the high-detail cityscape/mascot composition at pixel-level fidelity; this must remain visible in the final visual gap report rather than being called 100% matched.
- **Version/release:** no version metadata or Release workflow change is included in this UI-only work. Any 0.1.8 release alignment must preserve the established protected workflow and receive the required separate approval.


### VR-02 implementation update — shared Player

The implementation now also includes the shared `RainPlayerView` top and bottom control panels, preserving the required red played-position and gray buffered-ahead timeline semantics. Exact-head automated verification and post-update device review remain pending.


## 41. PR #85 — 0.1.8 Neon Cyberpunk UI implementation, CI and merge result (2026-12-01 20:53 ICT)

This dated section supersedes Section 40's in-progress/pending-CI status for PR #85. Historical entries are retained for auditability.

- **PR status:** PR #85 is closed and merged: https://github.com/phukthaisongp1-collab/Rain/pull/85
- **Branch/source:** `feature/ui-reference-match-0.1.8`; tested head `7e770a2307a8df60ef2793603936f18115f54a1c`.
- **CI evidence:** Android Build #1185, run `46659324015`, success on the exact PR head. Lint, Debug APK assembly, unit tests, KVM acceleration, Android 16 instrumentation and install/launch smoke passed. Completed 20:49:32 ICT.
- **Merge evidence:** squash merge at 20:53:01 ICT; merge commit `aa004b5d5d65d7d9bce4b90864b99dea88cefc0a`. The post-merge `main` branch head was fetched and matched this SHA.
- **Scope delivered:** 20 files changed (289 additions / 60 deletions), covering BrowserMenuSheet, shared alert dialogs, TabOverviewDialog, Saved Pages viewer, Video Library, RainPlayerView, VideoPlayerActivity, UpdateGateActivity, local vector assets/backgrounds, Main/Private Browsing layouts, shared styles, and synchronized UI documentation.
- **Protected-boundary review:** changed-file list contains no application ID, Keystore, Signing Certificate, version metadata or Release workflow changes. No Official APK/GitHub Release was created or published.
- **Acceptance boundary:** source integration and automated CI are complete for this PR. Physical-device visual acceptance remains pending after an authorized update is installed. Current vector art is a structural approximation and does not yet match the reference cityscape/mascot at pixel-level fidelity.
- **Detailed report:** [RAIN_UI_REDESIGN_PR85_REPORT_2026-12-01.md](RAIN_UI_REDESIGN_PR85_REPORT_2026-12-01.md).

## 42. PR #87 merged and Player licensing gate — 2026-12-02

This section supersedes prior PR #87 open/unmerged and exact-head-CI-pending snapshots. Historical sections remain unchanged for auditability.

| Item | Current status | Evidence / remaining action |
|---|---|---|
| PR #87 | Merged by squash | Merge commit `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`; PR head `a4334cb0b7ae947b774698fb3d1524f31ae144b6`. |
| Exact-head Android CI | Passed | Android Build #1294 / run `46724898697` on exact PR head; lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation and install/launch smoke passed. |
| Player implementation | Integrated in main | Immediate fullscreen handoff, shared Player seek gesture, FFmpeg audio fallback, expanded container validation, local video picker and Offline READY validation gate. |
| FFmpeg media scope | Conditional, not universal | Audio fallback only for AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD; no FFmpeg video decoder/demuxer. Actual support depends on Media3/device. |
| LGPL Section 6 | OPEN — distribution gate | Source review confirms FFmpeg static archives are linked into `libffmpegJNI.so`; do not assume Section 6(b). Complete Section 6(a) corresponding-source and modify/relink package review. |
| Corresponding-source delivery | Not yet evidenced complete | Prepare a usable source package and rebuild/relink instructions; offer equivalent access from the same location as any future APK. |
| Codec patents | OPEN — distribution gate | AC-3, E-AC-3, DTS, MLP and TrueHD patent obligations require jurisdiction/use-specific review. |
| Physical-device acceptance | Separate / pending evidence | Must occur only after the authorized app update is installed and its version/build recorded. CI does not satisfy this gate. |
| Official APK / GitHub Release | Not authorized / not published | Requires separate owner approval after legal and technical gates. |

### Source-based licensing evidence

- Technical rebuild/relink instructions: [docs/FFMPEG_SOURCE_RELINK_GUIDE.md](FFMPEG_SOURCE_RELINK_GUIDE.md). This guide is an engineering aid, not a legal opinion.
- Upstream immutable release: `flow-vid/flowvid-ffmpeg-android@v1.11.1-1`, target commit `0df8c0b216e73382d2c7216af07da36e03aee68a`.
- AAR SHA-256: `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c`; release manifest digest agrees with the value in `docs/THIRD_PARTY_LICENSES.md`.
- Pinned Media3 commit: `8c6678b657ede1e7883fc164ef73ed483c7796c3`; FFmpeg commit: `3f92512fd1fd6f5e6d6eb45a156c352835314d69`; NDK: `28.2.13676358`.
- Media3 `build_ffmpeg.sh` configures static FFmpeg libraries; Media3 `CMakeLists.txt` links `libavutil.a`, `libswresample.a`, and `libavcodec.a` into `libffmpegJNI.so`.
- RAIN CI checks the AAR checksum; it does not independently rebuild the AAR. Do not treat checksum verification as proof of LGPL compliance.
- See the dated engineering review in `docs/THIRD_PARTY_LICENSES.md` and current handoff Section 13. This is not legal advice or patent clearance.

### Current PR / merge boundary

- PR #87 was merged only after explicit owner approval.
- PR #86 remains open/unmerged; no approval to merge it is implied.
- No version metadata, Keystore, Signing Certificate, application ID or Release workflow changes were made by PR #87.
- No Official APK or GitHub Release was published.


## 43. Android Release corresponding-source assets — impact and rollback plan — 2026-12-02

**Owner approval:** Prepare documentation assessing the impact and rollback path for a possible future LGPL corresponding-source asset addition to the Android Release process.

| Item | Status | Evidence / next action |
|---|---|---|
| Current workflow inspected | Complete | `.github/workflows/android-release.yml`, blob SHA `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a` on main commit `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`. |
| Impact report | Written | `docs/ANDROID_RELEASE_SOURCE_ASSETS_IMPACT_REPORT_2026-12-02.md`. |
| Rollback plan | Written | `docs/ANDROID_RELEASE_SOURCE_ASSETS_ROLLBACK_PLAN_2026-12-02.md`. |
| Workflow implementation | Not started / not authorized | Requires a separate implementation specification and approval. |
| Keystore / Signing Certificate / app ID | Unchanged | Preserve original Keystore, certificate SHA-256, and `com.rain.browser`. |
| APK version metadata | Unchanged | Current workflow baseline checks versionCode 8 / versionName 0.1.7; no metadata edits in this documentation task. |
| Release workflow | Unchanged | No YAML edits and no production workflow dispatch. |
| Official APK / GitHub Release | Not created | No tag pushed and no Release publication. |
| PR / merge | Documentation is in PR #88 | PR #88 remains open/unmerged; no merge approval is implied. |

### Current workflow facts captured

The existing workflow is a single `signed-release` job. It restores the configured signing key from GitHub Actions secrets, builds and verifies the signed APK, checks the pinned certificate and app identity/version, prepares APK/checksum/update metadata on `v*` tags, publishes or updates the GitHub Release for tags, uploads a 14-day signed APK Actions artifact, and removes the temporary keystore.

### Design direction and unresolved decisions

- Keep APK build/signing and all protected identity checks unchanged.
- Add only the approved source archive, manifest and checksum preparation/validation.
- Do not expose signing secrets to source-packaging logic.
- Recommended safety policy: block public Release publication if required source assets are absent, corrupt or inconsistent with the APK candidate.
- Decide in a separate spec whether source assets apply to tag Releases only or also manual signed artifacts; how source archives are assembled; the exact asset/manifest schema; source-offer location/retention; and the required reproducibility standard.
- A source checksum alone is not a source rebuild and does not establish LGPL compliance. Qualified LGPL Section 6, notices/terms and codec-patent review remain necessary.

### Next action

Review the impact and rollback documents. Only after the open design decisions are resolved and the owner separately approves implementation may a workflow PR be prepared. Do not merge or publish without the relevant separate approvals.


## 44. PR #88 documentation candidate — exact-head CI and invariant review — 2026-12-02

This section records the automated verification of the PR #88 documentation candidate. The following synchronization commit will create a new head and must receive its own exact-head CI result.

| Item | Verified result |
|---|---|
| PR | [#88 — docs: record PR #87 merge and FFmpeg licensing audit](https://github.com/phukthaisongp1-collab/Rain/pull/88) |
| Reviewed head | `f17cb00bc313bc2f02f2a01dce09be81365a993d` |
| Base | `main` at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4` |
| Android Build | #1304 / run `46728809827`, success on exact reviewed head |
| Job | `142934162933`; lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke, diagnostics upload and cleanup passed |
| PR contents | Six documentation files only; no app or build source changes |
| Release workflow | Unchanged; main and PR branch blob SHA `77f5f42bc93f6a8e3bab256ea4ffbd6d21b3bb8a` |
| App Gradle configuration | Unchanged; main and PR branch blob SHA `bf3c9d496ff1950c747cfe5f1e12cd45ddb0e73e` |
| PR state | Open, unmerged; mergeable at the time of review |
| Device acceptance | Separate; not established by CI |
| Public distribution gate | OPEN: corresponding source/relinking, same-location source offer, notice/terms review and codec-patent review remain unresolved |

### Final-head rule

The documentation update that records this result creates a new PR head. Do not call PR #88 fully CI-verified until Android Build passes again on that new exact head. No PR merge, Official APK, GitHub Release, tag push, production workflow dispatch, signing change or Release workflow modification is authorized by this tracking update.



## 45. Consolidated project audit and documentation synchronization — 2026-12-02

This section consolidates the current status after PR #85 and PR #87 integration. It does not replace the separate physical-device or public-distribution gates.

| Workstream | GitHub/source status | Separate remaining gate |
|---|---|---|
| Chrome-like Menu P1–P5 | Approved implementation and CI evidence recorded; P5-02 Translate and P5-03 Reading Mode remain On hold by CEO decision | Phase 6 A–E navigation, popup, session, storage and UI acceptance |
| Homepage H-02 | PR #81 merged; post-merge Android Build #880 and Signed Release Verification #881 passed | Phase 6 Batch F2 on an authorized installed update |
| Neon Cyberpunk UI | PR #85 merged; Android Build #1185 passed; source-level surface inventory recorded | Physical-device visual/accessibility review; high-detail cityscape/mascot artwork remains a known visual gap |
| RAIN Player / broad compatibility | PR #87 merged at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`; Android Build #1294 passed on exact PR head | Device codec/container, fullscreen takeover, seeking, local picker, lifecycle, ABI/performance and long-playback evidence |
| Offline Video / HLS | Approved source implementation integrated through PR #87; shared-player READY validation and package integrity remain in place | Phase 6, HLS-P01–P12 and HLS-L01–L11 device acceptance |
| LGPL/source and codec patents | Source-based engineering review, relinking guide, impact report and rollback plan documented in PR #88 | Qualified LGPL Section 6/relinking, same-location source offer, notices/terms and jurisdiction-specific codec-patent review before public distribution |
| PR #88 | Documentation-only; preceding head `72513aa6ef092637dda0892f1ce1748d3dd9499f` passed Android Build #1305 / run `46730466951` | New documentation head must pass exact-head CI; owner approval is required before merge |

**Current code identity:** `com.rain.browser`, versionName `0.1.7`, versionCode `8`. Do not change these values without separate approval. The previously confirmed phone installation predates PR #87; no post-PR #87 physical-device acceptance is claimed.

**Current PR boundary:** do not merge PR #88, close PR #86, publish an Official APK/GitHub Release, push a tag, or change the Release workflow/signing identity without the applicable explicit owner approval.


## 46. Owner-approved RAIN Player eight-method sequential pipeline — 2026-12-02

The owner confirmed that all eight advisor-recommended methods must operate as one coordinated sequential pipeline, in this exact runtime order: (1) HTML5 Video Detection, (2) HLS Streaming Support, (3) Network Video Detection, (4) HTTP Headers / Referer / Cookies, (5) External Players, (6) Iframe Video Detection, (7) Browser Extensions / Userscripts techniques, and (8) Blob / MSE.

- **Architecture direction:** one coordinator, eight ordered strategy adapters, a shared session identity, typed results, cancellation/stale-result protection, diagnostics and a single native success gate.
- **Native success:** a URL being found is not success. The candidate must pass current security validation, the website source must pause safely, and the existing shared RAIN Player must actually start playback. On success the pipeline stops; otherwise it advances in order.
- **Final fallback:** after all eligible methods are exhausted, preserve or restore the website player.
- **Existing architecture:** reuse `RainPlayerView`, `PlayerEngine`, Media3, existing HTML5 bridge, source resolver, HLS and WebView request-observation components. No second Player or engine.
- **Important boundaries:** external players require explicit user consent and are not counted as RAIN Player success; desktop browser extensions cannot run directly in Android WebView, so only reviewed RAIN-owned in-app adaptations may be evaluated; cross-origin iframe and Blob/MSE remain fail-closed unless exact safe source ownership is proven; do not forward WebView cookies/Authorization/tokens or bypass DRM/access controls.
- **Specification:** [RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md](RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md).
- **Current status:** specification drafted on branch `docs/rain-player-eight-method-pipeline`; no application source code changed. Source-level implementation mapping, open technical decisions and tests must be completed before coding. GitHub implementation and post-update physical-device acceptance remain separate.
- **Next step:** review the specification and resolve the eight source/test questions in its Section 10; then implement the coordinator and tests through a separate branch/PR. No PR merge, Official APK/Release, signing identity or Release workflow change is authorized by this documentation task.

## 47. RAIN Player eight-method implementation — initial source pass — 2026-12-02

- **Branch:** `feature/rain-player-eight-method-pipeline`, based on the approved eight-method specification merge `b273274c290db311956fdb23e8d080c45e0bb049`.
- **Method 1 source change:** the existing main-document HTML5 bridge now observes dynamically inserted `<video>` elements and `src` attribute changes with a subtree `MutationObserver`. It retains the existing event listeners, exact-source session de-duplication, same-document boundary and geometry tracking. It does not inspect iframe documents or promote DOM visibility to playback permission.
- **Method 1 instrumentation coverage:** added a WebView-provider probe for dynamically added video elements and source-attribute mutation records. This is a capability probe, not a complete end-to-end RAIN bridge acceptance test.
- **Current source commits:** `a22f28876977ac09b20b5d03dd79808f1788ba82` (bridge) and `8c3314bd1ee9f29b0895574eec222e9a806b0580` (probe).
- **Method 2:** existing HLS registry/fetcher/validator/Media3 path has not yet been changed. The audit confirmed that request observation is passive and page-wide; a registry candidate is not sufficient evidence that it belongs to the active video. Do not automatically hand off an arbitrary registry entry.
- **Methods 3–8:** implementation remains pending. Method 3 needs deterministic active-session attribution; method 4 remains credential-free and does not forward WebView cookies/Authorization; method 5 requires explicit user consent; method 6 cannot weaken frame-origin policy; method 7 is limited to reviewed RAIN-owned adapters; method 8 remains fail-closed unless exact source ownership can be proven.
- **Pipeline coordinator / native success evidence:** not implemented yet. In particular, Media3 currently reports preparation at `STATE_READY` but does not expose a dedicated first-frame/playback-progression callback through `PlayerEngine`. This must be addressed before claiming actual playback success.
- **Verification:** no CI result is claimed for these new commits yet. Exact-head Android Build and the relevant instrumentation/unit tests are required before PR readiness.
- **Device acceptance:** not run; remains separate and requires an authorized installed update.
- **Protected boundaries:** no Keystore, Signing Certificate, app ID, version metadata, Release workflow or official distribution change.


## 48. RAIN Player eight-method pipeline — integrated implementation pass — 2026-12-02

- **PR:** [#93 — WIP: implement RAIN Player eight-method detection pipeline](https://github.com/phukthaisongp1-collab/Rain/pull/93). Draft only; not merged.
- **Runtime coordinator:** VideoDetectionPipeline now registers and executes the eight strategies in the approved order. It uses typed outcomes, one active session identity, callback de-duplication, cancellation, stale-session checks, and stops only after the shared RAIN Player reports playback evidence.
- **Method 1 — HTML5 Video Detection:** the existing bridge observes dynamically inserted main-document video elements and source changes. The pipeline resolves only the active video's exact public HTTP(S) source; HLS candidates are passed to method 2 instead.
- **Method 2 — HLS Streaming Support:** the active video's exact .m3u8 source is fetched and validated by the existing HLS resolver/validator before the existing Media3 HLS path is attempted. Page-wide registry entries are not promoted to playback candidates because active-video ownership is not proven.
- **Method 3 — Network Video Detection:** registered as a safe no-match path for now. Passive WebView resource requests are not deterministically attributed to the active video; arbitrary requests are not handed to Media3.
- **Method 4 — HTTP Headers / Referer / Cookies:** registered as unsupported under the current policy. No WebView cookies, Authorization values, bearer tokens, signed credentials or session identifiers are forwarded. Referer forwarding remains out of scope pending a separate policy review.
- **Method 5 — External Players:** after a validated RAIN Player attempt fails, RAIN asks before showing Android's app chooser. No compatible app or user cancellation advances to method 6. Launching an external app suspends this pipeline session; returning to RAIN resumes at method 6. External playback is not reported as RAIN Player success.
- **Method 6 — Iframe Video Detection:** unsupported under the current frame-origin boundary. No cross-origin access, generic bridge exposure or weakening of WebMessageOriginPolicy was introduced.
- **Method 7 — Browser Extensions / Userscripts:** unsupported until a specific RAIN-owned, origin-scoped script adapter is reviewed and approved. Desktop extensions are not claimed as Android WebView capabilities.
- **Method 8 — Blob / MSE:** unsupported unless an exact public source can be proven. Opaque Blob/MSE extraction, memory inspection, DRM bypass and URL guessing remain prohibited.
- **Playback evidence:** Media3PlayerEngine now reports video first-frame rendering, or audio-only playback position progression. RainPlayerView forwards that evidence to the online handoff. The fullscreen attempt has a bounded 6-second start-evidence window; on failure the website video is restored and the pipeline continues.
- **Lifecycle / fallback:** navigation, tab changes, fullscreen exit, user close and Activity destruction cancel active attempts or invalidate late callbacks. Failed native attempts restore/resume the website video; successful native playback stops the pipeline and releases session bookkeeping.
- **Tests added:** deterministic unit tests cover exact order, all-method fall-through, stop-on-success, failed native start, external-player suspension/resume and late callback cancellation. The earlier WebView instrumentation probe covers dynamic HTML5 video/source mutations.
- **Verification checkpoint (superseded):** Android Build #1343 / run 46769656005 targeted an earlier commit and was cancelled when the branch advanced. The final exact-head CI result is recorded in Section 48.1 below.
- **Current implementation classification:** methods 1, 2 and 5 are implemented within current safe capabilities; method 3 is diagnostic-only/no-match; methods 4, 6, 7 and 8 are explicit fail-closed unsupported adapters. This is an ordered eight-method pipeline, not a claim that all eight methods can extract every website's video.
- **Device acceptance:** not run. Requires a later owner-authorized app update and separate real-device validation.
- **Protected boundaries:** no change to app ID, version, Keystore, Signing Certificate, Release workflow, Auto Update, official APK publication or tag workflow. PR #93 must remain unmerged until the owner reviews the completed implementation and explicitly approves merge.


## 48.1. Final implementation verification checkpoint — 2026-12-02

- **Coordinator regression coverage:** added a separate test confirming that cancelling the external-player prompt continues with method 6; the existing tests cover exact order, all-method fall-through, native-success stop, native-start failure, external-player suspension/resume and stale callback cancellation.
- **Additional lifecycle hardening:** ignore delayed `onHideCustomView` callbacks once RAIN has already taken over fullscreen, so a stale website callback cannot cancel the active native handoff.
- **Exact-head CI:** the PR Checks tab for the current head is authoritative. Earlier successful run #1346 passed on an earlier head; earlier runs cancelled when the branch advanced. Do not use those earlier runs as final acceptance.
- **PR #93:** remains Draft/open/unmerged. No merge approval is implied.
- **Physical device:** not tested; GitHub CI does not prove website-specific playback acceptance.


## 48.2. RAIN Player eight-method implementation audit — 2026-12-03

This section supersedes the implementation classification in Section 48 while preserving that section as the historical first pass.

- **PR:** [#93 — RAIN Player eight-method detection pipeline](https://github.com/phukthaisongp1-collab/Rain/pull/93), Draft/open/unmerged.
- **Current branch head at this tracker update:** 58cef45aec9b4e4b13c5f7bbaab0730ed5255f13.
- **Runtime coordinator:** sequential order 1–8; one active session; bounded per-strategy and playback-evidence timeouts; stale-session cancellation; candidate de-duplication; stop only after Media3 first-frame/audio-progression evidence.
- **Method 1:** HTML5 active source plus dynamic video/source mutation — implemented.
- **Method 2:** validated public HLS manifest through existing secure fetch/Media3 path — implemented.
- **Method 3:** passive GET observation plus exact active-element URL attribution — implemented; no page-wide timing or filename inference.
- **Method 4:** dedicated same-origin HTTPS Referer fallback, reduced to origin root — implemented. Cookies/Authorization/tokens are never forwarded; redirects drop Referer on origin change.
- **Method 5:** explicit user confirmation, Android chooser, suspend/resume and cancel/no-app continuation at method 6 — implemented in source; real-device chooser behavior remains unverified.
- **Method 6:** same-origin iframe query and exact-source validation — implemented; cross-origin DOM/source access remains unsupported by design.
- **Method 7:** reviewed public API adapters for Video.js, JW Player, hls.js and Shaka, bound to the exact active media element — implemented; unknown/ambiguous frameworks and DASH/DRM remain unsupported by design.
- **Method 8:** exact fetch/XHR Blob source mapping, bounded object URL registry and revoke cleanup — implemented; opaque Blob and MSE-only buffer reconstruction remain unsupported by design.
- **Regression evidence added:** successful candidate resolution for each native strategy via injectable resolver; safe-header isolation; duplicate bridge callback and candidate suppression; timeout/retry/fallback; iframe boundaries; four adapter fixtures; fetch/XHR Blob and MSE probes.
- **CI correction:** Android Build #1355 failed on earlier head 3188720b4b2c89ba7e67a5a0b213b398808e7486 due a missing HlsPlaylistUrlPolicy import in WebViewFactory.kt. The import was fixed in a later commit; additional implementation/tests followed. Exact-head CI for current head remains pending.
- **GitHub completion gate:** do not mark the work complete until current-head lint/build/unit tests/Android instrumentation pass and the PR files/spec/tracker agree.
- **Physical-device gate:** Not run. It remains separate and starts only after the authorized app update is installed and its build/version is recorded.
- **Protected boundaries:** no Keystore, Signing Certificate, Application ID, version metadata, Release workflow, Official APK, tag or merge change. PR #93 remains unmerged until the owner reviews the completed evidence and explicitly approves merge.



## 48.3. PR #93 external fallback and security classification correction — 2026-12-03

This section supersedes the source-head and method-5 details in Section 48.2 while preserving its earlier implementation record.

- **Latest application-source commit before this documentation synchronization:** `c15638e716944f74bc0fa38625197816cb54a002`.
- **Latest source/test commit at this checkpoint:** `57b32077f321174b762dc1b8aca41ca6161a0c41`.
- **Method 5 — External Players:** independent safe-source validation now permits an active public direct-media HTTP(S) URL to be offered even when its container/codec is not supported by Media3. Validation uses a bounded response prefix, existing HlsHttpClient transport, screened DNS/socket addresses and redirect policy; the chooser is shown only after explicit user confirmation. HTML/login pages, DASH and HLS manifests are blocked. HLS remains native-only in this pass because a complete segment/key/variant redirect graph cannot be guaranteed by a single external URL preflight.
- **External privacy boundary:** no cookies, Referer, Authorization, bearer tokens, signed query values or page-derived headers are passed to external apps. Tokenized URLs, private/reserved addresses and blocked redirects fail closed.
- **Security rejection:** a typed security exception distinguishes blocked URL/DNS/socket/redirect destinations from ordinary unsupported formats. The coordinator checks both the original element URL and the resolved candidate URL, so a redirect alias cannot re-offer a source rejected by an earlier method.
- **Candidate identity:** de-duplication includes exact source, sanitized header fingerprint and MIME type, allowing a legitimate different MIME interpretation while preventing identical repeat handoffs.
- **Method 4 iframe capability:** same-origin iframe sources may use the origin-root Referer when the iframe/page/media origin is confirmed equal; cross-origin iframe Referer is never forwarded.
- **External HLS boundary:** method 5 rejects HLS MIME/URL candidates and extensionless `#EXTM3U` manifests. External HLS remains unsupported by design until the complete segment/key/variant redirect and DNS/socket resource graph can be validated.
- **External lifecycle cleanup:** cancelling a tab/session while an external player is suspended clears the pending external session ID and stale pause target so a later Activity result cannot resume an obsolete pipeline.
- **Lifecycle:** the pipeline uses the Activity-owned timeout executor and releases it with Activity destruction.
- **Additional tests:** method-5 external fallback for a native-unsupported container; active-video source lookup for empty fullscreen payload; security rejection propagation; no external prompt for rejected sources; MIME-variant candidate retry.
- **Current head:** documentation is being synchronized after the source changes. Exact-head CI has not yet run on the latest source head; earlier Build #1352 and #1355 results are historical and do not satisfy the final gate.
- **Physical-device acceptance:** Not run. Batch G E73–E85 remains post-update only.
- **PR #93:** Draft/open/unmerged. Do not merge, publish an Official APK, change app identity/signing or alter Release workflow without separate approval.


## 49. Current integrated baseline and one-update readiness — 2026-12-04

This dated status supersedes earlier 0.1.7 / PR-open snapshots while preserving them as history.

- Owner-confirmed installed app: RAIN Browser 0.1.8 / versionCode 9.
- Current `main`: `f9491d79df3d462db8becd4bef59e9aa2004ca57`; PR #93 is merged; no implementation PRs are open. PR #95 is the documentation-only readiness synchronization.
- Android Build #1419 and Signed Release Verification #34 passed on the exact merge commit. The signed artifact is 0.1.8 / code 9, not an update for the installed 0.1.8.
- RAIN Player's eight-method pipeline is integrated. Its conditional/fail-closed limitations remain; all seven website acceptance cases and physical-device Phase 6 remain Not run.
- The next candidate is planned as 0.1.9 / versionCode 10. No version metadata change or candidate build has started. Complete the source/spec audit and all GitHub-only work before preparing the single phone update.
- Auto Update development/testing remains paused. Preserve the existing Keystore, certificate, application ID, Release workflow, data and security boundaries.
- A new public Official APK/GitHub Release remains blocked by the open LGPL corresponding-source/relinking and codec-patent review; no new Release was created for the current 0.1.8 candidate.
- Authoritative pre-update work queue: [RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md](RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md).
