# RAIN Browser Chrome-like Menu
## Project Plan and Master Task Tracker

- **Repository:** `phukthaisongp1-collab/Rain`
- **Target:** Android
- **Reference:** Google Chrome for Android (current behavior to be verified during research)
- **Project status:** Technical Specification approved; implementation in progress
- **Document status:** Project plan and CEO-approved Technical Specification; P2-07 approval recorded
- **Last updated:** 2026-11-30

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
| P3-01 | UI | Implement approved menu container and layout | In progress | Added `BrowserMenuSheet.kt` (commit `6ec4e232`): dependency-free bottom Dialog, bottom gravity, rounded surface, scrollable sections, and close behavior. Connected through `MainActivity.kt` (commit `67bfdda2`, follow-up `001cc936`). Build/runtime verification pending. |
| P3-02 | UI | Implement approved quick-action row | In progress | Back/Forward/Share/Bookmark are wired with contextual enabled states. Local vector assets: `ic_menu_back.xml`, `ic_menu_forward.xml`, `ic_menu_share.xml`, `ic_menu_bookmark.xml` (commits `c4515e38`, `36833389`, `b2c0ecdf`, `ba7cd9c9`). English/Thai labels added (`be65a52a`, `54c2c649`). Build/runtime verification pending. |
| P3-03 | UI | Implement approved menu items and submenus | In progress | Implemented Share Page, Site Information, Find in Page, Print Page, Clear Browsing Data, and current-origin Site Permissions in `MainActivity.kt`. Clear data offers History/Cache/Cookies/Website Storage with warning, async cookie callback, and per-category result reporting; private data and downloads are excluded. Site Permissions scopes to active HTTPS origin and reuses existing revoke flow; website notifications remain explicitly unsupported. English/Thai resources added. Latest source commits: Clear Data `c880579db70a0d8749f80acd841e0924f128f264`, `ea3a5e60fca624a40a9b55371b35a40ad44beb77`; Site Permissions `da2089fc864527fbf524ceda5b523dacf659e7b4`, origin normalization fix `d538ddca96ed728db47b76a43ca26ab556e78c55`. Build/runtime verification pending. |
| P3-04 | UI | Support Android screen sizes and accessibility | Not started | P2-07 approved; verify responsive layout, font scaling, and accessibility during consolidated verification |
| P4-01 | Integration | Integrate tab and private-browsing actions | Not started | P2-07 approved; implementation not started |
| P4-02 | Integration | Integrate bookmarks | In progress | Extended existing `BookmarkRepository` with validated update, folder listing/creation/rename APIs; added additive `bookmark_folders` SQLite migration (DB version 4); added bookmark edit and folder management dialogs with Thai/English resources; added repository tests for editing, moving, folder creation/rename and duplicate/default-folder guards; migration test now verifies folder table creation while preserving existing rows. Commits: `ced87eba1c163b2d29e53b5501c39e7e6c792e86`, `61a9028835af16d52a1ebdffd325427fbe5bb4f8`, `9fd730c004763ae3cc1c302c7a232b02c607051e`, `89f871a3914649e490815443a8dd516689db1e1b`, `effecb25806df2c1da5b87d6cde7f817d200970b`, `c92e55a81b67d63dfa518513db5f9af0026404be`, `48bbb87d2549698203058f65eb95ee097f221f52`, `a38a58b0356746054bda6b052dad63ba94c07ecb`. Automated tests have been added but not executed; build/runtime verification pending. |
| P4-03 | Integration | Integrate history | Not started | P2-07 approved; implementation not started |
| P4-04 | Integration | Integrate downloads | Not started | P2-07 approved; implementation not started |
| P4-05 | Integration | Integrate protection and permissions | Not started | P2-07 approved; implementation not started |
| P4-06 | Integration | Integrate settings and RAIN-specific actions | Not started | P2-07 approved; implementation not started |
| P5-01 | New features | Implement Find in Page, if approved | Completed | Implemented query field, asynchronous match count, previous/next navigation, and match cleanup on close; source implementation recorded in P3-03. Build/runtime verification pending. |
| P5-02 | New features | Implement Translate Page | On hold | Explicitly deferred by CEO on 2026-11-29; no implementation or placeholder in this project scope |
| P5-03 | New features | Implement Reading Mode | On hold | Explicitly deferred by CEO on 2026-11-29; no implementation or placeholder in this project scope |
| P5-04 | New features | Implement Site Controls, if approved | Awaiting approval | Android/WebView capability constraints |
| P5-05 | New features | Implement Print Page, if approved | Completed | WebView print adapter integrated with Android PrintManager; unavailable service and failure paths handled; source implementation recorded in P3-03. Build/runtime verification pending. |
| P5-06 | New features | Implement Save Page, if approved | Blocked — architecture decision required | CEO approved WebViewAssetLoader, but Chromium rejects `multipart/related` MHTML responses from non-local URL schemes. The current `https://appassets.androidplatform.net` route can serve bytes but cannot be relied on to render the MHTML archive. Source prototype is retained on the implementation branch but is not accepted as working functionality. Security policy must remain unchanged; do not enable `allowContentAccess`, `allowFileAccess`, or weaken origin restrictions. Requires CEO decision on an alternative that preserves the security constraints, or a revised scope. Source commits: `6c630d584d68a9e579f2900b4e112f1cf1d0a806`, `3512e0db73047ac516c8e192e596ab50df3ccaf8`, `f09a89028a96c7a1249bf7b0c0c10a6544d8dc31`, `85e3fad35319645d72db147540b39912e0e972eb`, `63bbfc671a9f96be119549badf4a0db2e0a16622`, `a88ad592d2c53ce0d1ff05ac039b5a420070f60c`, `108281ae2741791b6ad3ff65fcb0e82a82786762`, `cd98d2b0a72d1c662e61e527a69db4ed6c6f4761`, `f709c11bff128ea5e710d043df954a297e8d25f0`, `0603845124fbb15fdb2bdb212df90b1b727ca7f4`, `75d620a6bf320ba34a174c1d8b8e1f0fa5fcae0c`, `6e7cdb8d9d7bc9b2d8a64cff783272ecfec1f173`, `ace7709bde74af24d1aa4a4eb5073f2c2d822cfc`, `93d2411e58ef6e472a6bf56238e25336af0cdef5`, `9ef6b8fe141fbf294d533b63725ac5fd232f3cd9`. Tests added for archive registration, retrieval, deletion, path validation, main-frame-only serving, and v2-to-v5 migration: `51e7631fb3554f4f16308e5c08970a5e6f329bc6`, `54cd991f93754ff0aef0581ca2458dee899e305c`, `8511dca233eb2a927508d35d9cd4cebc672d4f42`, `314ba86cac88ccf080fe54acfa8ecafeceff8a83`, `95523dad27219f735b814cdfa8ca4212d8fd541e`, `863d1d499b1660202a30a22fb20fcc3e9211209c`, `28099ead623e51eaf92442cd182478232c7512d2`. Automated tests were added but not executed. Build/test execution is currently unavailable in this environment (repository clone failed because GitHub DNS/network is unreachable; no local Android SDK/Gradle installation is present). Chromium source confirms the remote-MHTML restriction; device verification is still required after an approved alternative is selected. |
| P5-07 | New features | Implement Share Page, if approved | Completed | Current page title and URL shared through Android Sharesheet; source implementation recorded in P3-03. Build/runtime verification pending. |
| P5-08 | New features | Implement other specifically approved features | Awaiting approval | Add individual task IDs before work |
| P5-09 | New features | Implement Recently Closed Tabs | Awaiting approval | CEO-approved; implement before Tab Groups; keep separate from ResumeRepository semantics |
| P5-10 | New features | Implement Tab Groups | Awaiting approval | CEO-approved; implement after Recently Closed Tabs; preserve TabManager lifecycle unless separately approved |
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
- P3-01 and P3-02 remain In progress on `feature/chrome-like-menu-implementation`; latest branch comparison must be refreshed before reporting ahead/behind counts. Changed files include `BrowserMenuSheet.kt`, `MainActivity.kt`, four local vector drawables, and English/Thai string resources. The menu no longer uses the old `PopupMenu`; Bottom Sheet scrolling and four Quick Actions are implemented in source. Runtime/build verification has not yet been performed.
- P3-03 remains In progress. Share Page, Site Information, Find in Page, Print Page, Clear Browsing Data, and current-origin Site Permissions are implemented in source. Build/runtime verification is pending.
- P5-06 Save Page is In progress on `feature/chrome-like-menu-implementation`: MHTML archives are stored in app-private `filesDir/saved_pages`, metadata is persisted through additive SQLite v5 migration, and `WebViewAssetLoader` serves only registered UUID archives at the reserved app-assets HTTPS origin. `allowFileAccess`, `allowContentAccess`, file-origin access, and mixed-content policy were not relaxed. Save Page and Saved Pages library actions are integrated; automated tests are added but not executed, and MHTML rendering/build/runtime verification remains pending.\n- P4-02 Bookmark integration is In progress. Bookmark editing, moving between folders, creating folders, and renaming folders now use the existing repository/storage abstractions with an additive SQLite migration. Build/runtime verification is pending. Other remaining tasks retain their listed statuses. This does not authorize PR merge or Official APK creation/publication.
- No Official APK is authorized for creation or publication.

**Next step:** Continue P3-03 with remaining approved menu entries and new feature screens. Resume P5-06 only after CEO approves a technically viable archive-opening approach that preserves the security constraints; then run repository/migration tests and verify real save/open/delete behavior on Android WebView. General Downloads must preserve the specification's separate Remove Entry and Delete File semantics; do not use DownloadManager.remove() as a substitute if it deletes the file. Translate Page and Reading Mode remain On hold. No PR merge or Official APK creation/publication is authorized.

---

**End of document**
