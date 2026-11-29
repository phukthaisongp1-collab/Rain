# RAIN Browser Chrome-like Menu
## Project Plan and Master Task Tracker

- **Repository:** `phukthaisongp1-collab/Rain`
- **Target:** Android
- **Reference:** Google Chrome for Android (current behavior to be verified during research)
- **Project status:** Proposed — awaiting CEO/PM approval
- **Document status:** Project plan with Technical Specification draft; not approved for implementation
- **Last updated:** 2026-11-29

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
| P2-01 | Specification | Define menu structure and item ordering | Completed | Proposed menu tree and section ordering drafted in docs/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md; CEO/PM decision still required |
| P2-02 | Specification | Define quick actions, icons, and states | Completed | Quick-action row, contextual states, and icon asset approach drafted; final UI/icon decision remains open |
| P2-03 | Specification | Define behavior for every menu action | Completed | M-01 through M-28 action/behavior matrix drafted, including state and failure handling |
| P2-04 | Specification | Define submenus and supporting screens | Completed | Submenu and screen navigation map drafted; final menu container decision remains open |
| P2-05 | Specification | Define dependencies, permissions, and limitations | Completed | Integration boundary and platform/privacy/dependency constraints drafted; external translation provider remains undecided |
| P2-06 | Specification | Complete Technical Specification and acceptance criteria | In progress | Draft created at docs/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md with AC-01–AC-20; 11 CEO/PM decisions remain before finalization |
| P2-07 | Approval | Submit specification for CEO/PM approval | Not started | Submit only after P2-06 is complete; implementation remains gated |
| P3-01 | UI | Implement approved menu container and layout | Awaiting approval | Depends on P2-07 |
| P3-02 | UI | Implement approved quick-action row | Awaiting approval | Depends on P2-07 |
| P3-03 | UI | Implement approved menu items and submenus | Awaiting approval | Depends on P2-07 |
| P3-04 | UI | Support Android screen sizes and accessibility | Awaiting approval | Depends on P2-07 |
| P4-01 | Integration | Integrate tab and private-browsing actions | Awaiting approval | Depends on P2-07 |
| P4-02 | Integration | Integrate bookmarks | Awaiting approval | Depends on P2-07 |
| P4-03 | Integration | Integrate history | Awaiting approval | Depends on P2-07 |
| P4-04 | Integration | Integrate downloads | Awaiting approval | Depends on P2-07 |
| P4-05 | Integration | Integrate protection and permissions | Awaiting approval | Depends on P2-07 |
| P4-06 | Integration | Integrate settings and RAIN-specific actions | Awaiting approval | Depends on P2-07 |
| P5-01 | New features | Implement Find in Page, if approved | Awaiting approval | Depends on approved feature scope |
| P5-02 | New features | Implement Translate Page, if approved | Awaiting approval | Provider/dependency approval required |
| P5-03 | New features | Implement Reading Mode, if approved | Awaiting approval | Depends on approved feature scope |
| P5-04 | New features | Implement Site Controls, if approved | Awaiting approval | Android/WebView capability constraints |
| P5-05 | New features | Implement Print Page, if approved | Awaiting approval | Depends on approved feature scope |
| P5-06 | New features | Implement Save Page, if approved | Awaiting approval | Depends on approved feature scope |
| P5-07 | New features | Implement Share Page, if approved | Awaiting approval | Depends on approved feature scope |
| P5-08 | New features | Implement other specifically approved features | Awaiting approval | Add individual task IDs before work |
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
- Phase 2 draft work: P2-01 through P2-05 are Completed as draft deliverables; P2-06 is In progress pending 11 CEO/PM decisions listed in the Technical Specification draft.
- P2-07 approval has not been requested; it must follow finalization of P2-06 and resolution of the open decisions.
- No app implementation is authorized by the research report or this plan alone.
- No project implementation PR is authorized for merge by this document.
- No Official APK is authorized for creation or publication.

**Next step:** CEO/PM to review the Technical Specification draft and answer the 11 decisions in Section 10. Then finalize P2-06 and submit P2-07 for explicit approval. No source-code implementation before that approval.

---

**End of document**
