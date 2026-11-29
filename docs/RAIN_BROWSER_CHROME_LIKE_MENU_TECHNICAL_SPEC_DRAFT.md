# RAIN Browser Chrome-like Menu — Technical Specification (DRAFT)

- **Status:** DRAFT — Awaiting CEO/PM decisions and approval
- **Date:** 2026-11-29
- **Project plan:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md`
- **Research:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_RESEARCH.md`
- **Implementation gate:** No application source-code changes until P2-07 is explicitly approved.

> This document converts Phase 1 findings into an implementation-ready proposal. Items marked **DECISION REQUIRED** are not approved requirements. The developer must not resolve them by assumption.

---

## 1. Goals and non-goals

### Goals
1. Replace the flat three-line `PopupMenu` with a structured, scrollable, Chrome-inspired menu.
2. Preserve all currently working RAIN actions and route them to their existing implementations where possible.
3. Add approved missing browser actions with real Android/WebView behavior.
4. Make unavailable, disabled, loading, and failure states explicit.
5. Keep normal browsing, private browsing, general downloads, and RAIN video downloads correctly separated.

### Non-goals
- Exact pixel-for-pixel reproduction of Chrome or a promise of full Chrome feature parity.
- Replacing Android WebView with Chromium.
- Changing app architecture, signing, Keystore, certificate, release workflow, or unrelated features.
- Silent installation of downloaded APKs.
- Website notification support unless the WebView platform path is separately proven and approved.

## 2. Proposed menu information architecture

**Proposed only — final order and labels require CEO/PM approval.**

### 2.1 Quick-action row
| Position | Action | Proposed behavior |
|---|---|---|
| 1 | Back | Navigate back in the active normal/private WebView; disabled when no back history |
| 2 | Forward | Navigate forward; disabled when no forward history |
| 3 | Share | Open Android Sharesheet for current page URL and title |
| 4 | Bookmark | Toggle/add current page bookmark; reflect current saved state |

Reload/Stop remains a prominent menu item whose label and action follow page loading state. The row must not show an action that cannot be executed for the current tab.

### 2.2 Menu sections and proposed order

**A. Tabs**
1. New tab
2. New private tab
3. Tabs overview (show current tab count)

**B. Your browser**
1. Bookmarks
2. History
3. Downloads
4. Resume

**C. Page tools**
1. Find in page
2. Translate page — **DECISION REQUIRED**
3. Reading mode — **DECISION REQUIRED**
4. Desktop site / Mobile site (contextual current-state label)
5. Zoom controls
6. Save page
7. Print page
8. Share page

**D. Site and privacy**
1. Site information / connection details
2. Site permissions
3. Clear browsing data
4. Protection

**E. RAIN features**
1. Video detection
2. Video downloads / video library
3. Search engine
4. Settings

The exact grouping, labels, icon artwork, and whether some entries belong in submenus are open for approval. Existing RAIN actions must not disappear during menu redesign.

## 3. Action behavior specification

| ID | Menu action | Required behavior | State / error behavior | Existing integration |
|---|---|---|---|---|
| M-01 | Back | Call active WebView back navigation | Disabled without back history; do nothing if active WebView is unavailable | Existing navigation listener |
| M-02 | Forward | Call active WebView forward navigation | Disabled without forward history | Existing navigation listener |
| M-03 | Reload / Stop | Reload when idle; stop loading while loading | Label/icon changes with loading state | Existing navigation listener |
| M-04 | Home | Navigate using existing RAIN home behavior | Preserve current home semantics | Existing navigation listener |
| M-05 | New tab | Create and select a normal tab | Keep current tab if creation fails; report failure | TabManager |
| M-06 | New private tab | Launch/create private browsing using existing process boundary | Do not mix private and normal tab data; handle launch failure | PrivateBrowsingActivity |
| M-07 | Tabs overview | Open existing tab overview; show accurate count | Empty/one/multiple tab states handled | TabOverviewDialog, TabManager |
| M-08 | Bookmarks | Open current bookmark list/search flow | Empty state; open/delete behavior retained | BookmarkRepository and existing dialog |
| M-09 | Add/edit bookmark | Add current page; editing/folder management only if approved | Validate title/URL; show save failure | BookmarkRepository; edit UI is an extension |
| M-10 | History | Open history list/search/delete flow | Empty state; preserve retention policy | HistoryRepository |
| M-11 | Downloads | Open a general downloads manager for DownloadManager-owned browser downloads | Distinguish queued/running/success/failed/missing files; handle open/remove failures | Existing DownloadManager enqueue flow; manager UI is an extension |
| M-12 | Resume | Show saved URLs for later resume | Do not label as recently closed tabs | ResumeRepository |
| M-13 | Find in page | Show query field, match count, previous/next, close; use WebView find APIs | Async count; empty/no-match state; clear highlights on close and tab change | New page-find controller/UI |
| M-14 | Translate page | Only execute through a selected, approved translation provider | No fake translation; disclose network/provider failure | **External dependency; decision required** |
| M-15 | Reading mode | Extract supported page content and present a reader view | Explain unsupported/extraction failure; preserve original page | **New extraction/reader flow; decision required** |
| M-16 | Desktop/Mobile site | Toggle through existing per-site manager | Reflect active mode; handle reload requirement | DesktopModeManager |
| M-17 | Zoom | Reuse current zoom/text-zoom behavior | Define reset/default only if approved; avoid applying twice | Existing zoom controls |
| M-18 | Save page | Save current page as a Web Archive to app-owned storage | Show progress/result; handle callback failure, storage failure, and cancellation; define open/share destination | WebView.saveWebArchive; new file lifecycle UI |
| M-19 | Print page | Create print adapter and launch Android print UI | Handle unavailable PrintManager/provider and adapter failure | WebView.createPrintDocumentAdapter + PrintManager |
| M-20 | Share page | Share current page title and URL through Android Sharesheet | Handle missing receivers; share URL/title only in initial scope | Android ACTION_SEND chooser |
| M-21 | Site information | Show current URL and conservative connection/certificate details | Never equate certificate presence with reputation/safety verdict | WebView.getCertificate |
| M-22 | Site permissions | Show and revoke supported stored Camera/Microphone/Location grants for current origin | Unsupported types shown as unsupported, not as granted/denied toggles | PermissionManager |
| M-23 | Clear browsing data | Clear only the explicitly approved data categories with confirmation | Report partial/failed operations; asynchronous completion; no false success | HistoryRepository, CookieManager, WebStorage and cache APIs as approved |
| M-24 | Protection | Open existing RAIN Safe Browsing/protection information | Accurately describe current protection scope; no external threat-feed claim | Existing protection UI |
| M-25 | Video detection | Reuse current RAIN video detection action | Preserve current page eligibility and error handling | Existing video tools |
| M-26 | Video downloads | Open RAIN video library/actions | Must remain separate from general downloads | VideoRepository / VideoLibraryActivity |
| M-27 | Search engine | Open existing search engine setting/action | Preserve selected engine | SettingsRepository/current UI |
| M-28 | Settings | Open existing settings UI | Preserve current settings and values | Existing settings UI |

### 3.1 General downloads requirements
- The general downloads screen must represent browser file downloads, not RAIN video downloads.
- The initial screen should use Android DownloadManager as the source of truth for items created by the current app flow.
- Each row should show available filename, status, and size/progress where the platform exposes them.
- Open is available only for completed and accessible files; use the platform-provided content URI/intent flow.
- Remove-entry and delete-file are separate operations and must be clearly distinguished. **DECISION REQUIRED:** whether the initial release supports removing only the record, deleting the file, or both.
- Do not add a second download queue/database unless Android DownloadManager cannot satisfy a specifically approved requirement.

### 3.2 Clear browsing data requirements
Potential categories are:
- Browsing history
- Cached web resources
- Cookies (global scope using the currently researched API)
- Web SQL / HTML5 Web Storage (global or supported origin scope)
- Download history/records (not necessarily the downloaded files)

**DECISION REQUIRED:** select categories, scope (global only vs origin-specific), confirmation wording, and whether download records/files are included. Cookie removal is asynchronous and global in the researched API; do not label it per-site. WebStorage deletion does not mean every browser-data category is cleared.

## 4. Submenu and screen navigation map

| Entry point | Destination / presentation | Exit behavior |
|---|---|---|
| Three-line menu | Structured menu surface with scrollable content | Back/outside tap closes menu |
| Quick Back/Forward/Share/Bookmark | Executes action directly | Menu closes after action unless action needs a screen |
| Tabs > New tab | Create/select normal tab | Return to browser |
| Tabs > New private tab | Existing private browsing entry flow | Respect separate private process |
| Tabs > Tabs overview | Existing tab overview, visually integrated where approved | Select/close/new tab |
| Bookmarks | Existing bookmark list/search UI | Back to browser/menu context |
| History | Existing history list/search UI | Back to browser/menu context |
| Downloads | New general download list | Open file or return |
| Find in page | In-page search panel attached to active WebView | Close clears matches |
| Translate | Provider-backed translation flow, if approved | Restore original page on exit/failure |
| Reading mode | Reader presentation, if approved | Return to unchanged source page |
| Site information | Current-origin information panel | Close returns to page |
| Site permissions | Current-origin permission panel | Revoke only after explicit user action |
| Clear browsing data | Category selection + confirmation screen/dialog | Show per-category result |
| Print | Android print system UI | Return to browser |
| Save page | Save progress/result feedback | Open saved archive only if approved |
| Share | Android Sharesheet | Return to browser |
| RAIN video actions | Existing RAIN video flows | Preserve existing navigation |

The implementation must avoid nested modal stacks that trap the user. Android Back should close the topmost menu/panel first and must not unexpectedly navigate the WebView while a menu or submenu is open.

## 5. UI, accessibility, and state requirements

1. Menu content is vertically scrollable and must fit narrow and short Android screens.
2. Quick actions must remain reachable without horizontal clipping; define a responsive layout for constrained widths.
3. Use consistent icon assets from the project where suitable. If new vector assets are required, keep them local and dependency-free unless an external icon dependency is explicitly approved.
4. Every icon-only control must have an accessible content description.
5. Touch targets must meet Android accessibility guidance; labels must remain readable under system font scaling.
6. Menu state must refresh when active tab, loading state, navigation capability, bookmark state, or site mode changes.
7. Do not retain a stale WebView or Activity reference after tab changes or Activity destruction.
8. Use localized string resources; do not hardcode user-visible strings in Kotlin.
9. Preserve dark/light theme behavior already supported by the app.
10. No menu item may appear enabled if its underlying action cannot run in the current context.

**DECISION REQUIRED:** confirm whether the new menu is a bottom sheet, anchored popup, or full-screen/edge-to-edge panel. Recommendation: a modal bottom sheet or anchored custom popup should be selected after checking existing app theme/layout conventions; do not introduce a new UI library without approval.

## 6. Integration boundaries and candidate components

The names below are verified existing integration points where noted. New component names are illustrative proposals, not approved architecture changes.

| Area | Existing verified component | Specification boundary |
|---|---|---|
| Menu entry | MainActivity.showBrowserMenu / bindActions | Replace presentation only after approval; preserve action wiring semantics |
| Tabs | TabManager, TabOverviewDialog | Reuse existing tab lifecycle |
| Private mode | PrivateBrowsingActivity | Preserve process/data isolation |
| Bookmarks | BookmarkRepository | Extend UI/repository only for approved edit/folder scope |
| History | HistoryRepository | Reuse current data and retention rules |
| Resume | ResumeRepository | Keep distinct from recently closed tabs |
| Downloads | DownloadPolicy + Android DownloadManager enqueue path | Add manager for general downloads; preserve validation/confirmation |
| Video | VideoRepository, VideoDownloadCoordinator, VideoLibraryActivity | Keep separate from general downloads |
| Site permissions | PermissionManager | Only supported Camera/Microphone/Location grants in initial integration |
| Display mode | DesktopModeManager | Reuse existing per-site behavior |
| Settings | SettingsRepository and existing settings UI | Preserve current values |
| Find in page | WebView APIs | New UI/controller; manage WebView listener lifecycle |
| Print | WebView + Android PrintManager | Activity-scoped integration |
| Save page | WebView.saveWebArchive | App-owned storage and callback lifecycle |
| Share | Android Sharesheet | Current page URL/title |
| Site info | WebView.getCertificate | Conservative certificate presentation |
| Clear data | HistoryRepository, CookieManager, WebStorage, WebView cache | Explicit category/scope contract before implementation |

No new persistence layer, navigation framework, dependency, or architecture pattern is authorized merely by appearing in this draft. Before coding, confirm exact source files and lifecycle integration against the implementation branch.

## 7. Platform, privacy, and dependency constraints

| Feature | Constraint | Required handling |
|---|---|---|
| Website notifications | Current inspected WebView path explicitly does not support website Notification.requestPermission | Do not expose as a working website permission control |
| Cookies | removeAllCookies is asynchronous and global | Confirm global scope; wait for callback before reporting completion |
| Web storage | WebStorage APIs cover Web SQL/HTML5 Web Storage, not every browser-data type | Label exact categories; do not claim complete data erasure |
| Site security | Certificate availability alone is not a complete reputation verdict | Show transport/certificate facts only; avoid “safe” guarantee |
| Translation | No translation provider currently identified in project dependencies | Provider, data transfer, API key, costs, quotas, supported languages, offline behavior, and failure policy require approval |
| Reading mode | WebView has no built-in universal reader mode | Extraction can fail on dynamic, protected, or unusual pages; preserve original content |
| Printing | Depends on Android print framework/provider and Activity lifecycle | Handle provider unavailable and print cancellation |
| Save page | Web archive generation is callback-based and may fail | Define storage path, retention, cleanup, and opening UX |
| Share | Receiver availability varies by device | Use chooser and handle no receiver |
| Private browsing | Existing separate process boundary | Do not share cookies/history/download state unless explicitly approved |
| General downloads | Existing validation and confirmation must remain | Do not bypass DownloadPolicy or user confirmation |
| APK/installation | Android install permissions/system UI govern installation | No silent-install claims |

No external translation service or new library may be added until explicitly selected and approved.

## 8. Proposed scope split for CEO/PM decision

### Recommended initial implementation scope
- Structured menu UI and quick actions.
- Preserve and integrate existing tabs, private browsing, bookmarks, history, resume, settings, protection, permissions, desktop/mobile mode, zoom, video detection, and video library.
- General downloads manager using the existing DownloadManager flow.
- Find in Page.
- Share Page.
- Print Page.
- Save Page as Web Archive.
- Site information and supported site-permission controls.
- Clear browsing data, but only for explicitly selected categories and scopes.

### Defer unless separately approved
- Translate Page — external provider/privacy/cost decisions.
- Reading Mode — extraction and reader presentation design.
- Recently Closed Tabs — distinct persistence/restore design; not equivalent to Resume.
- Tab Groups — new tab model/UI behavior not found in current source.

**DECISION REQUIRED:** approve or change this scope split. “Chrome has it” alone is not sufficient to add a feature whose provider, data behavior, or implementation boundary is unresolved.

## 9. Acceptance criteria

### Menu shell and existing integration
- AC-01: Tapping the three-line button opens the approved structured menu, not the old flat PopupMenu.
- AC-02: Menu scrolls on supported screen sizes without clipping or inaccessible actions.
- AC-03: Quick actions and contextual enabled/disabled states reflect the active tab.
- AC-04: Every existing RAIN menu capability listed in M-01 through M-28 that is in approved scope remains reachable and invokes the intended existing implementation.
- AC-05: Private browsing remains isolated and uses the existing process boundary.
- AC-06: General downloads and RAIN video downloads open distinct destinations and never mix records.
- AC-07: Resume remains labeled and behaves as saved-URL resume, not recently closed tabs.
- AC-08: No user-visible strings are hardcoded; accessibility labels and system font scaling are supported.

### New page tools
- AC-09: Find in Page displays accurate asynchronous match counts, supports next/previous, and clears highlights/listeners on close or tab change.
- AC-10: Share opens Android Sharesheet with the current page title and URL; no receiver/failure is handled without crash.
- AC-11: Print launches the Android print flow for the active page and handles unavailable service/failure/cancel.
- AC-12: Save Page reports actual Web Archive completion/failure and stores only in the approved app-owned destination.
- AC-13: Site information reports only facts available from WebView and does not claim a complete safety verdict.
- AC-14: Site permission UI lists only supported permission types and reports revoke outcome accurately.
- AC-15: Clear browsing data clears only approved categories, waits for asynchronous callbacks, and reports partial failures honestly.

### Quality and project constraints
- AC-16: Existing download validation/confirmation and WebView security settings are preserved.
- AC-17: No unrelated source, Keystore, Signing Certificate, or Release Workflow changes are made.
- AC-18: No implementation begins before P2-07 approval.
- AC-19: One consolidated verification pass covers changed/new behavior and affected integrations only; defect fixes receive focused re-checks.
- AC-20: No PR merge or Official APK creation/publication occurs without separate explicit authorization.

## 10. Decisions required before P2-06 can be finalized

CEO/PM must decide:
1. Menu container: bottom sheet, anchored custom popup, or full-screen panel.
2. Approve or adjust proposed section order and quick-action row.
3. Initial scope: approve Translate and Reading Mode now, or defer them.
4. Recently Closed Tabs and Tab Groups: include now or defer.
5. Downloads manager: remove entry only, delete file only, or offer both as distinct actions.
6. Clear browsing data: exact categories and global/origin scope.
7. Save Page: destination, retention/cleanup, and whether saved archives get an in-app library/open screen.
8. Bookmark editing/folder management: include in this project or retain current add/list/search/delete scope.
9. Site information and permissions: approve current-origin panel limited to supported APIs.
10. Icon source/style: reuse existing assets or add local vector assets.
11. Any feature to remove from the recommended initial scope.

Until these decisions are recorded, P2-01 through P2-06 remain In progress / Not started as shown in the Master Task Tracker, and no implementation work may begin.

---

**End of Technical Specification Draft**
