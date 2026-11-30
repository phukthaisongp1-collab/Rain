# RAIN Browser Chrome-like Menu
## Project Plan and Master Task Tracker

- **Repository:** `phukthaisongp1-collab/Rain`
- **Target:** Android
- **Reference:** Google Chrome for Android (current behavior to be verified during research)
- **Project status:** Implementation in progress — 29/38 applicable tasks completed (76.3%); 3 implementation tasks in progress; consolidated Phase 6 verification not started
- **Document status:** Project plan and CEO-approved Technical Specification; P2-07 approval recorded
- **Last updated:** 2026-11-30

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
| P3-04 | UI | Support Android screen sizes and accessibility | In progress | 2026-11-30: updated `BrowserMenuSheet.kt` in source commits `eb7af61c353a412e17fe2df4661410b4a81e09c0` and `5c6c2d7cddb54295c1d465ac6e92f8f5517d1d6e`: quick actions wrap into two rows when available width is constrained or system font scale is large; labels can use two lines; quick-action cells, header, section headings, and menu items can grow with scaled text; menu rows retain minimum 48dp touch height; quick-action child icon/label are hidden from accessibility traversal so the action is announced once by its parent. The first CI attempt #613 (`46327757123`) exposed invalid Android View size property names (`minHeight`/`minWidth`); corrected to `minimumHeight`/`minimumWidth` in source commit `6ccfda59d55401d47fa20d5db386302a03615b44`. CI for the correction is pending. Device acceptance is deferred to consolidated Phase 6. |
| P3-05 | UI | Define and implement shared RAIN Kawaii Popup visual system based on CEO reference image | Completed — implementation and CI; Phase 6 verification pending | Added `RainAlertDialogBuilder.kt` with reusable mascot/decorative header and per-action button styling; added `ic_popup_mascot.xml`, `rain_popup_background.xml`, and `RainAlertDialogTheme` with cream rounded surface, dimmed backdrop, dark readable text, and pastel blue/pink actions. Source commits: `3398dc32d2c574d233dbea2f1ffae8518d281296`, `a6d5da12055dcd94ca696f149b558637146e5f5f`, `8ccf160d9f466e5da428db1bab5996c750cd83ff`, `5dbd37008514f56315e835d10ffd88a598eac0bb`, `4d4a49e6cab704f68591b5a56600800736e4cbc8`, `f9484db874285337f5eaf11aff5e96e827ef7752`, `6d1be6d4dab7ec6dfc27bb091d79db7bdd314119`, `37bd349abd9cbeee738c9472b9c3b248d07423d7`, `d705e3025b9b936e8a0749a956587c6548f5402c`, `8bca3ecc2caef4a399cc07221b645d145091a88c`. Added dedicated rounded pink/blue button backgrounds and theme-level positive/negative button styles so dialogs remain styled even when callers install their own OnShowListener. Android Build run #580 (`46312651274`) failed at Kotlin compilation: `RainAlertDialogBuilder` was unresolved in `VideoLibraryActivity.kt` and `UpdateGateActivity.kt` because those Activities are in subpackages. Added the missing explicit imports in commits `342541591dfc67249e863a47f0de8531cd07112b` and `d423145ef6500e0f5098d2a583dda00273d46cb9`. Added missing imports in `VideoLibraryActivity.kt` and `UpdateGateActivity.kt` (`342541591dfc67249e863a47f0de8531cd07112b`, `d423145ef6500e0f5098d2a583dda00273d46cb9`). Android Build run #583 (`46315030274`) completed successfully against commit `d423145ef6500e0f5098d2a583dda00273d46cb9`: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests all passed. Device acceptance is deferred to consolidated Phase 6. |
| P3-06 | UI | Migrate all app-owned dialogs/popups to the approved shared visual system | Completed — implementation and CI; Phase 6 verification pending | Migrated all inspected native AlertDialog builder call sites: 51 in `MainActivity.kt`, 4 in `library/VideoLibraryActivity.kt`, 5 in `update/UpdateGateActivity.kt`, and 1 in `TabOverviewDialog.kt` (61 total). Also restyled the custom `BrowserMenuSheet` with cream/pastel colors, mascot/decorations, and stronger dimming. Existing dialog messages, callbacks, list/input/progress content, and button semantics are retained. PrivateBrowsingActivity, VideoPlayerActivity, and SavedPageViewerActivity were inspected and had no app-owned AlertDialog instances (toasts/normal page UI only). Android permission/system dialogs and website-rendered page content remain outside app control. Android Build run #583 (`46315030274`) passed all CI stages on the corrected source commit `d423145ef6500e0f5098d2a583dda00273d46cb9`. Device acceptance is deferred to consolidated Phase 6. Source commits include `92b8147b65ebb2022ecd5d47049215e928daab5f`, `e743ef87203a6e893aea188657745065b4ec2b85`, `79a65b51b7604f531a776eb67d88037db321a45f`, `206394af5dbe394d308cb3fd1486e730d08ea606`, and `4ab8db1e8c8fb8028189336c45471d13860e42f6`. |
| P4-01 | Integration | Integrate tab and private-browsing actions | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: BrowserMenuSheet routes New Tab to the existing create-tab action, New Private Tab to the existing `PrivateBrowsingActivity` process boundary, and Tabs Overview to the existing tab dialog/count. Recently Closed Tabs remains a separate action. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-02 | Integration | Integrate bookmarks | Completed — implementation and CI; Phase 6 verification pending | Extended existing `BookmarkRepository` with validated update, folder listing/creation/rename APIs; added additive `bookmark_folders` SQLite migration (DB version 4); added bookmark edit and folder management dialogs with Thai/English resources; added repository tests for editing, moving, folder creation/rename and duplicate/default-folder guards; migration test now verifies folder table creation while preserving existing rows. Commits: `ced87eba1c163b2d29e53b5501c39e7e6c792e86`, `61a9028835af16d52a1ebdffd325427fbe5bb4f8`, `9fd730c004763ae3cc1c302c7a232b02c607051e`, `89f871a3914649e490815443a8dd516689db1e1b`, `effecb25806df2c1da5b87d6cde7f817d200970b`, `c92e55a81b67d63dfa518513db5f9af0026404be`, `48bbb87d2549698203058f65eb95ee097f221f52`, `a38a58b0356746054bda6b052dad63ba94c07ecb`. Android Build run #551 (`46308651751`) passed Unit Tests and all other CI stages for the implementation branch; device acceptance is deferred to consolidated Phase 6. |
| P4-03 | Integration | Integrate history | Completed — integration and CI; Phase 6 verification pending | Source review 2026-11-30: the menu History item routes through the existing `history_button` handler to `showHistoryDialog()`; no duplicate history repository was introduced. Android Build run #608 (`46322410459`) passed all CI stages for this implementation branch. Device acceptance is deferred to consolidated Phase 6. |
| P4-04 | Integration | Integrate downloads | In progress | 2026-11-30: source review confirmed normal web downloads already enqueue through Android DownloadManager and are separate from VideoRepository/VideoLibrary. Added `DownloadRepository` to query app-owned DownloadManager entries and persist dismissed entry IDs in a new additive `dismissed_downloads` table (SQLite v7→v8). Added Downloads menu destination and list/detail/actions: open completed files through content URI with read grant, display status/source/type/progress/reason/date, confirm before cancelling active downloads (partial files are removed), remove an entry without deleting its file, and delete completed files only after explicit confirmation. Added Thai/English resources and migration/repository tests. Source commits: `e100aa9f`, `fd087fe8`, `a5c32972`, `0948f55a`, `576c4f62`, `dff989ef`, `19e459cc`, `dc69e26d`, `ff6f826b`, `a20e157c`, `9c68bef1`, `7c48b828`, `30a64616`. Automated CI for this batch is pending; physical-device acceptance is deferred to consolidated Phase 6. |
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
| P5-10 | New features | Implement Tab Groups | In progress | 2026-11-30: added persistent `TabGroupRepository` and SQLite v8→v9 migration; added `groupId` to `BrowserTab` and `TabSessionEntry` so group membership survives activity/process restoration. Added menu entry after Recently Closed Tabs, create group from selected tabs, add/move tabs into groups, view/select group members, rename groups, ungroup without closing tabs, and prune group metadata when its final tab closes. Added Thai/English resources and repository/session/migration tests. Source commits: `64212a07`, `aa08fd98`, `5defe888`, `53c3c028`, `f4af7646`, `5ce55ae1`, `d3784521`, `de23fc8e`, `523c402f`, `7bf75b84`, `48e34920`, `9ab11030`, `13139010`, `8478de58`, `f548ed5a`. Automated CI for this batch is pending; device acceptance is deferred to consolidated Phase 6. |
| P5-11 | Reliability | Restore the exact open-tab session like Chrome | Completed — implementation and CI; Phase 6 verification pending | User explicitly requested Chrome-like tab behavior. Added dedicated TabSessionRepository separate from ResumeRepository and RecentlyClosedRepository; exact snapshots replace the previous snapshot and preserve active tab, desktop mode and serialized WebView back/forward state (bounded to 512 KiB per tab), while excluding non-web/credential URLs. MainActivity saves after tab creation/selection/closure, navigation start/finish, title changes, permission-driven WebView recreation and onPause; restoration first attempts WebView.restoreState and falls back to the saved URL if state is absent or rejected. Restored desktop settings are applied before WebView.restoreState in both persisted-session and savedInstanceState restoration paths (follow-up commit `5d838488ce20a019c7f779f07ee566c4d41554da`). SQLite v6→v7 migration adds tab_session. Android Build run #605 (`46321286168`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests on commit `b058989af79b721cc9d1c55906d7411f14bb7f0f`. Follow-up Android Build run #608 (`46322410459`) passed all stages for commit `5d838488ce20a019c7f779f07ee566c4d41554da`: lint, Debug APK build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke. Source review confirms persistence tasks are serialized through a single-thread executor and queued writes are allowed to drain on Activity destruction. Device verification is deferred to consolidated Phase 6; the consolidated checklist retains process/app removal from Recent Apps, closing a tab without it reappearing, active tab, desktop mode, Back/Forward history, and Private Browsing exclusion. |
| P6-01 | Verification | Verify changed/new actions against acceptance criteria | Not started | One consolidated verification report |
| P6-02 | Verification | Verify affected existing integrations | Not started | Limit checks to affected areas |
| P6-03 | Verification | Check relevant build output and high-impact error paths | Not started | Record only actionable findings |
| P6-04 | Handoff | Record final results and acceptance status | Not started | Handoff report |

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
- P3-01 through P3-03 remain In progress pending physical-device acceptance. Android Build run #608 (`46322410459`) passed Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke for the implementation branch. Bottom Sheet, four Quick Actions, and the specified menu actions are present in source; physical UI/interaction verification remains pending.
- P3-03 remains In progress. Share Page, Site Information, Find in Page, Print Page, Clear Browsing Data, and current-origin Site Permissions are implemented in source. Build/runtime verification is pending.
- CEO approved an app-wide Popup visual refresh on 2026-11-30, using the supplied kawaii cream-dialog image as the visual reference. P3-05 and P3-06 source implementation has passed CI Run #583 (`46315030274`) on commit `d423145ef6500e0f5098d2a583dda00273d46cb9`; all lint/build/unit/instrumentation/install-launch steps succeeded. Shared `RainAlertDialogBuilder`, mascot vector, cream rounded dialog background, pastel blue/pink rounded action buttons, and app alert-dialog theme are in place. Migrated 61 native AlertDialog builder call sites across MainActivity, VideoLibraryActivity, UpdateGateActivity, and TabOverviewDialog; restyled custom BrowserMenuSheet. PrivateBrowsingActivity, VideoPlayerActivity, and SavedPageViewerActivity were inspected and contained no app-owned AlertDialogs. Android/system-owned permission dialogs and website content cannot be restyled by RAIN. Manual visual/device validation remains pending.
- P5-06 Save Page remains In progress on `feature/chrome-like-menu-implementation`: latest source commit `b690e8d32ca5478c0c7dd66a0d25feb057e0bd3b`; branch is 74 commits ahead of `main` and 0 behind as of 2026-11-30. Draft PR #71 was opened solely to trigger the existing Android Build validation workflow; run `46307857379` is queued. PR #71 is not merged. The signed-release workflow is not triggered by pull_request events. Repository exposes registered UUID content URIs backed only by canonical app-private archive files; provider rejects write modes and unknown paths/IDs. Viewer has no JavaScript, DOM storage, native bridge, site permission callbacks, file access, mixed content, or network loads; `allowContentAccess=true` is scoped to this Viewer. Normal WebViewFactory no longer intercepts MHTML using WebViewAssetLoader and normal BrowserSecurityPolicy is unchanged. Repository tests were updated for content URI validation. Source commits: `2678851a6f1c10fa4130830c559181a13bc82f18`, `12db3102f665603163c5870afb9302626aa2e42a`, `e919751b1d1f22d1ad24cbcc7099cd813a8f2db6`, `a4df35df9c88d55e7c09e2191fb2901d13d616d4`, `ee10f32bfde4acb9b8a13bdad9853fc333d17117`, `75527c0880576e3e88ebeed09518575a35cc9069`, `50ebdf0e4a1342822ba8f874afbbe78dba5ea83b`, `a400ffc2962e390cf8ba1230ce1e60e72e70c66d`. Test commits: `bba7bbc3c9036c89a781726ec539a099dc32c45b`, `4776cf9c81384d996c68ff8a7408077e1526d4a1`. Initial CI attempt failed at Kotlin compilation on four `singleLine` assignments; corrected to `isSingleLine` in commit `f697f79c1015482634f83e487cad35e590c108c3`. Android Build rerun `46308651751` (run #551) completed successfully on 2026-11-30: lint, Debug APK assembly, Unit Tests, KVM acceleration check, Android 16 instrumentation, and install-launch smoke tests all passed. This validates CI build/tests, but target-device MHTML save/open/offline rendering and provider negative cases still require dedicated runtime verification. Await rerun, then verify MHTML rendering, embedded-resource behavior, request filtering, and provider access on target Android WebView.
- P5-10 Tab Groups implementation started on 2026-11-30. Group membership is stored with the tab session so groups can be restored without replacing TabManager or changing tab identity. Group management currently supports create/select members, add/move members, view/select members, rename, ungroup, and automatic removal of empty group metadata.
- P4-04 general Downloads integration began on 2026-11-30. It reuses Android DownloadManager rather than treating video downloads as general downloads; app-only entry dismissal is stored separately so Remove Entry does not delete the downloaded file, while Delete File uses DownloadManager.remove only after a confirmation prompt. Automated validation is pending. Physical-device acceptance is deferred to Phase 6.
- P3-04 responsive/accessibility work started on 2026-11-30 after source review found a single-row quick-action layout and fixed-height text containers. Implementation commits `eb7af61c353a412e17fe2df4661410b4a81e09c0` and `5c6c2d7cddb54295c1d465ac6e92f8f5517d1d6e` wrap quick actions on constrained widths/large font scales, permit multi-line labels and content-driven heights (including quick-action cells), and retain minimum touch-target sizing. CI and physical-device acceptance are pending.
- P5-11 Chrome-like tab session restoration started on 2026-11-30 after user clarified that RAIN should behave like Chrome. Root cause confirmed: ResumeRepository was being used both as automatic startup session and manual Resume list, and saveResumeSession only upserted current URLs without removing stale entries. Added dedicated TabSessionRepository with one-row exact snapshot persistence, active-tab index and desktop-mode metadata; added additive SQLite v6→v7 migration and Robolectric tests for exact replacement, empty-session clearing, URL filtering, active-tab restoration, and WebView-state serialization roundtrip. MainActivity startup restoration now reads the dedicated session store, while the manual Resume dialog remains on ResumeRepository; currently open web URLs continue to update the manual Resume history independently. RecentlyClosedRepository remains separate. Session writes are queued in MainActivity's single-thread storageExecutor, preserving write order; onDestroy uses shutdown() so queued tasks can drain. WebView back/forward state is serialized per tab with a 512 KiB cap and URL fallback. Feature branch source commits: 9a9f3c792096232fff3dbaf1adf96e48e90fff88, 61b0d6f0257a81995a76e8c4b566b12e5ba7c66d, fce0cb1a332d81b58f7779a85b8a7f3d593b39ad, 8e23ee747d9c50cb06046363859aee38d2ba6160, 1a63607b2d327cdc9bbfbf76cf0d530c9381fc70, 31323a1758b87c1b0f0eb0909e847d33601c0239, 89dfcc37f40d344140dd4d57192acd6555409323, a881b1afe8a8a10df3a6bddf8b95c42581b179b3, 6a8d269637f57fdf828834bae8b97621eee54545, 525ae0dc95bd4d1ed97dff76048c769b2e804fe0, 25a80084ad7d6cc7515f344f2fc89d9bba7430fd, 7bd2a1c4d3d0081f196ccb94dd3ae198b74e4c7e, and `b058989af79b721cc9d1c55906d7411f14bb7f0f`; commit `5d838488ce20a019c7f779f07ee566c4d41554da` also applies Desktop Mode settings before restoring the Android savedInstanceState tab bundle. Android Build Run #596 (`46317490211`) passed all stages for the base repository/session implementation. Android Build Run #602 (`46319511817`) passed all stages for lifecycle persistence and WebView-history restoration. The final desktop-mode-before-restore adjustment in commit `b058989af79b721cc9d1c55906d7411f14bb7f0f` also passed Android Build Run #605 (`46321286168`): Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and install-launch smoke tests. Physical-device verification remains pending; do not claim full Chrome parity until process-death restoration and tab-close behavior are verified.
- P5-09 Recently Closed Tabs moved to In progress on 2026-11-30 after explicit CEO approval. Implemented a dedicated RecentlyClosedRepository, additive SQLite v5→v6 migration and allowlisted recently_closed table, 10-entry cap and 30-day expiry, URL validation, restore/delete/clear UI, and explicit-close hooks for normal tabs only. Private Browsing remains isolated in its separate process and does not use this repository. Source/test commits: c20aea0fc0a356cf81bb64df9499ffd61d9c2c57, 4e1a2600690c763ffc0ec7a249a3578140f04edb, 2e7c892a268eb461fea9a205d0d84799369caf4f, 4f764209fe48d4510f85caeefa841d2aacc4cf76, 6d6dce0831dacead1f531c6de5b8f5f6980f06a0, aec920bffe289ddae0656425caa6f95b129eb382, d0c5a0e0afeb10fef97f29617d471f67ed67234a, 5b0545794721f29e1d5e2714d5261475dadc3bb0. Latest feature-branch commit for this batch: ce4752c2af0de4fb6f68f39d5477c86f1abe898a. Android Build run #564 (`46310373912`) is in progress for this latest commit; earlier run #562 was cancelled when a newer commit arrived. Device UI validation remains pending.
- P4-02 Bookmark integration is In progress. Bookmark editing, moving between folders, creating folders, and renaming folders use the existing repository/storage abstractions with an additive SQLite migration. Android Build run #551 (`46308651751`) passed Unit Tests; physical-device bookmark UI/flow validation remains pending. Other remaining tasks retain their listed statuses. This does not authorize PR merge or Official APK creation/publication.
- No Official APK is authorized for creation or publication.

**Next step:** Perform physical-device validation for P5-11: remove RAIN from Recent Apps / simulate process death, confirm only currently open tabs return, close a tab and confirm it does not reappear, verify active-tab selection, Desktop Mode and Back/Forward history, and confirm Private Browsing tabs are never restored. If device verification passes, update P5-11 evidence and proceed to the next eligible approved task. Continue P5-06 validation in its own batch; do not close it until MHTML save/open/offline rendering/delete and provider negative cases pass on target Android WebView. General Downloads must preserve the specification's separate Remove Entry and Delete File semantics; do not use DownloadManager.remove() as a substitute if it deletes the file. Translate Page and Reading Mode remain On hold. No PR merge or Official APK creation/publication is authorized.

---

**End of document**
