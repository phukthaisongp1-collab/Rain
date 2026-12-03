# RAIN Browser Chrome-like Menu — Technical Specification

- **Status:** APPROVED by CEO for implementation on 2026-11-29 (P2-07)
- **Date:** 2026-11-29
- **Project plan:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md`
- **Research:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_RESEARCH.md`
- **Implementation gate:** Satisfied — P2-07 was explicitly approved by CEO on 2026-11-29.

> This specification incorporates the CEO's approval of all 11 recommendations on 2026-11-29. Translate Page and Reading Mode are explicitly deferred. P2-07 approval was recorded on 2026-11-29, and implementation is authorized within this approved scope.

---

## 1. Goals and non-goals

### Goals
1. Replace the flat three-line `PopupMenu` with a structured, scrollable, Chrome-inspired menu.
2. Preserve all currently working RAIN actions and route them to their existing implementations where possible.
3. Add approved missing browser actions with real Android/WebView behavior.
4. Make unavailable, disabled, loading, and failure states explicit.
5. Keep normal browsing, private browsing, general file downloads, and RAIN Offline Videos correctly separated.

### Non-goals
- Exact pixel-for-pixel reproduction of Chrome or a promise of full Chrome feature parity.
- Replacing Android WebView with Chromium.
- Changing app architecture, signing, Keystore, certificate, release workflow, or unrelated features.
- Silent installation of downloaded APKs.
- Website notification support unless the WebView platform path is separately proven and approved.

## 2. Approved menu information architecture

The CEO approved this structure and ordering on 2026-11-29. The menu uses a Bottom Sheet. Labels may be localized, but the functional grouping and order below are the approved baseline.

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
2. Desktop site / Mobile site (contextual current-state label)
3. Zoom controls
4. Save page
5. Print page
6. Share page

Translate Page and Reading Mode are deferred and must not appear as active menu items in this project scope.

**D. Site and privacy**
1. Site information / connection details
2. Site permissions
3. Clear browsing data
4. Protection

**E. RAIN features**
1. Video detection
2. Offline Videos / video library
3. Search engine
4. Settings

Use local Vector Drawables for menu icons. Reuse existing project assets where they fit; create local vector assets where needed. Do not add an external icon library. Existing RAIN actions must not disappear during menu redesign.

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
| M-14 | Translate page | Deferred; do not expose as an active menu action in this project | No placeholder or fake translation UI | Out of current implementation scope |
| M-15 | Reading mode | Deferred; do not expose as an active menu action in this project | No placeholder or fake reader UI | Out of current implementation scope |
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
| M-26 | Offline Videos | Open RAIN Offline Videos library/actions | Must remain separate from general file downloads | VideoRepository / VideoLibraryActivity |
| M-27 | Search engine | Open existing search engine setting/action | Preserve selected engine | SettingsRepository/current UI |
| M-28 | Settings | Open existing settings UI | Preserve current settings and values | Existing settings UI |
| M-29 | Recently closed tabs | Show recently closed normal tabs and allow explicit restore; implement before Tab Groups | Do not confuse with Resume; define bounded retention and handle unavailable/invalid restore state | New closed-tab record/restore flow; exact persistence integration to be confirmed before coding |
| M-30 | Tab groups | Allow users to create, rename, add/remove tabs from, and open/close groups | Preserve existing TabManager behavior; handle empty groups and tab closure without data loss | New group model/UI; must not replace TabManager without approved technical justification |

### 3.1 General downloads requirements
- The general downloads screen must represent browser file downloads, not RAIN video downloads.
- The initial screen should use Android DownloadManager as the source of truth for items created by the current app flow.
- Each row should show available filename, status, and size/progress where the platform exposes them.
- Open is available only for completed and accessible files; use the platform-provided content URI/intent flow.
- Provide both **Remove entry** and **Delete file** as separate operations, with distinct labels and confirmation before deleting the actual file.
- Removing an entry must not delete the downloaded file. Deleting a file must not be represented as merely hiding the record.
- Do not add a second download queue/database unless Android DownloadManager cannot satisfy a specifically approved requirement.

### 3.2 Clear browsing data requirements
The approved selectable categories are:
- Browsing history
- Cached web resources
- Cookies
- Website Storage (Web SQL / HTML5 Web Storage supported by the platform APIs)

The initial implementation uses global clearing for the supported normal-browsing data scope; do not present origin-specific clearing. Cookies are removed asynchronously and globally by the researched API. WebStorage deletion does not mean every browser-data category is cleared. Download records and downloaded files are excluded from Clear Browsing Data and managed separately in Downloads. Show a confirmation that clearly names the selected categories and warns that clearing cookies may sign the user out of websites. Report partial failures per category.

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

The approved container is a **Bottom Sheet**. Implement it using existing project dependencies and resources where possible. Do not add a new UI library solely to provide the Bottom Sheet; if an additional dependency proves technically necessary, stop and request approval before adding it.

## 6. Integration boundaries and candidate components

The names below are verified existing integration points where noted. New component names are illustrative proposals, not approved architecture changes.

| Area | Existing verified component | Specification boundary |
|---|---|---|
| Menu entry | MainActivity.showBrowserMenu / bindActions | Replace presentation only after approval; preserve action wiring semantics |
| Tabs | TabManager, TabOverviewDialog | Reuse existing tab lifecycle |
| Private mode | PrivateBrowsingActivity | Preserve process/data isolation |
| Bookmarks | BookmarkRepository | Add bookmark edit, rename, folder create/rename/move flows while reusing the existing repository where possible; confirm exact persistence API before coding |
| History | HistoryRepository | Reuse current data and retention rules |
| Resume | ResumeRepository | Keep distinct from recently closed tabs; add a separate recently-closed flow and do not repurpose ResumeRepository data |
| Downloads | DownloadPolicy + Android DownloadManager enqueue path | Add general downloads manager; preserve validation/confirmation; expose separate Remove Entry and Delete File operations |
| Video | VideoRepository, VideoDownloadCoordinator, VideoLibraryActivity | Keep separate from general downloads |
| Site permissions | PermissionManager | Only supported Camera/Microphone/Location grants in initial integration |
| Display mode | DesktopModeManager | Reuse existing per-site behavior |
| Settings | SettingsRepository and existing settings UI | Preserve current values |
| Find in page | WebView APIs | New UI/controller; manage WebView listener lifecycle |
| Print | WebView + Android PrintManager | Activity-scoped integration |
| Save page | WebView.saveWebArchive | Save to app-owned storage and expose a dedicated in-app Saved Pages library with open/delete actions; no automatic expiry in initial scope, user can delete saved archives |
| Share | Android Sharesheet | Current page URL/title |
| Site info | WebView.getCertificate | Conservative certificate presentation |
| Clear data | HistoryRepository, CookieManager, WebStorage, WebView cache | Global normal-browsing scope for the four approved selectable categories; asynchronous operations and per-category result reporting |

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

### Explicitly deferred
- Translate Page — deferred; no provider, dependency, or UI placeholder in this project.
- Reading Mode — deferred; no extraction/reader UI in this project.

### Approved additional tab capabilities
- Recently Closed Tabs is included and must be implemented before Tab Groups.
- Tab Groups is included after Recently Closed Tabs. Its data model and integration must preserve the existing TabManager lifecycle; do not replace the current tab architecture without a separate technical justification and approval.

### Other approved decisions
- Downloads supports both Remove Entry and Delete File as distinct actions.
- Clear Browsing Data offers selectable History, Cache, Cookies, and Website Storage categories using global normal-browsing scope; downloaded files/records are excluded.
- Save Page writes Web Archives to app-owned storage and provides an in-app Saved Pages library with open/delete actions. No automatic expiry in the initial scope.
- Bookmark management includes edit/rename and folder create/rename/move capabilities.
- Site Information and Site Permissions use a current-origin panel limited to facts and permission types supported by the current WebView/Android APIs.
- Menu icons use local Vector Drawables; no external icon dependency is approved.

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
- AC-21: The approved Bottom Sheet menu uses the approved section order and local vector icons, and remains scrollable/accessibility-compatible.
- AC-22: Translate Page and Reading Mode are absent as active features; no mock/placeholder behavior is shown.
- AC-23: General Downloads clearly separates Remove Entry from Delete File and confirms file deletion.
- AC-24: Clear Browsing Data offers History, Cache, Cookies, and Website Storage as separately selectable global normal-browsing categories; excludes downloaded files and download records and reports partial failures.
- AC-25: Saved Pages library lists successfully saved Web Archives and supports opening and deleting them; saved archives do not expire automatically in the initial scope.
- AC-26: Bookmark management supports editing/renaming bookmarks and creating, renaming, and moving between folders.
- AC-27: Recently Closed Tabs restores a recently closed normal tab and remains distinct from Resume.
- AC-28: Tab Groups supports the approved group lifecycle and is implemented after Recently Closed Tabs without replacing TabManager's existing lifecycle.
- AC-29: Site Information and Site Permissions expose only current-origin facts and permission types supported by Android/WebView; unsupported website notifications are not shown as functional controls.

## 10. CEO decisions recorded and remaining approval gate

The CEO confirmed the following direction on 2026-11-29:

1. **Menu container:** Bottom Sheet.
2. **Menu structure:** approve the proposed section order and quick-action row.
3. **Translate Page:** defer.
4. **Reading Mode:** defer.
5. **Recently Closed Tabs and Tab Groups:** include both; implement Recently Closed Tabs first, then Tab Groups.
6. **Downloads:** provide Remove Entry and Delete File as distinct actions.
7. **Clear Browsing Data:** selectable History, Cache, Cookies, and Website Storage categories; global normal-browsing scope; downloaded files/records excluded.
8. **Save Page:** app-owned storage plus an in-app Saved Pages library; open/delete support; no automatic expiry in initial scope.
9. **Bookmark management:** include edit/rename and folder create/rename/move.
10. **Site Information and Site Permissions:** include a current-origin panel limited to supported Android/WebView facts and permission types.
11. **Icons:** use local Vector Drawables; do not add an external icon dependency.

These decisions resolve the 11 scope/design questions from the draft review. CEO explicitly approved the complete specification and authorized implementation on 2026-11-29; P2-07 is complete.

### Additional implementation decision — Saved Pages (2026-11-30)

CEO approved adding AndroidX `WebViewAssetLoader` for opening app-owned Saved Page Web Archives. The implementation must:
- Store MHTML archives only under the app-private `filesDir/saved_pages` directory.
- Serve only registered, app-owned archive IDs through the reserved `https://appassets.androidplatform.net` origin.
- Validate archive identifiers and canonical file paths; reject traversal and unregistered files.
- Keep `allowFileAccess`, `allowContentAccess`, file-origin cross-access, and mixed-content security settings unchanged.
- Exclude the reserved archive origin from the native WebMessage bridge and deny Camera, Microphone, and Location permission requests from archived pages.
- Do not introduce `file://` archive navigation or weaken the existing WebView security policy.
- Keep Saved Pages metadata in an additive SQLite migration and provide an in-app library with open/delete actions.

### Security Design Review — Dedicated Saved Pages Viewer (2026-11-30)

CEO approved investigation of a dedicated Viewer using a narrowly scoped Android ContentProvider. This section records the research result; it does not authorize implementation until the detailed Viewer design and acceptance criteria below are incorporated and reviewed.

#### MHTML compatibility finding

The earlier blocker statement that Chromium accepts MHTML only from local schemes was too broad and is corrected here. Chromium's Blink `MHTMLArchive::CanLoadArchive()` source explicitly allows local schemes, HTTP-family schemes, and Android `content://` URLs. The same source comments that Android `content://` support is allowed due to MHTML sandboxing enforcement. Therefore a dedicated `content://` route is a technically plausible way to load the archive; this is not yet runtime proof for the target Android System WebView provider.

Evidence:
- Chromium MHTMLArchive.cpp, `CanLoadArchive()`, lines 117–129: https://chromium.googlesource.com/chromium/src/+/822449eabd6f5c248beabea55fecc304f783d7a2/third_party/WebKit/Source/platform/mhtml/MHTMLArchive.cpp
- Android WebSettings `setAllowContentAccess`: https://developer.android.com/reference/android/webkit/WebSettings
- Android WebView unsafe file inclusion guidance: https://developer.android.com/privacy-and-security/risks/webview-unsafe-file-inclusion

#### Proposed Viewer boundary (design under review)

1. Keep the normal browser WebView's `allowContentAccess=false`, `allowFileAccess=false`, file-origin cross-access disabled, and mixed-content policy unchanged.
2. Create a dedicated Saved Pages Viewer WebView instance/activity, not reuse the normal browsing WebView.
3. Set `allowContentAccess=true` only on that Viewer instance; keep `allowFileAccess=false`, file-origin cross-access disabled, and mixed content blocked.
4. Register a dedicated app-owned ContentProvider whose `exported=false` and `grantUriPermissions=false`; it exposes only read-only `content://` URIs for UUIDs registered in SavedPageRepository.
5. Provider `openFile` must validate the UUID, metadata registration, canonical path under `filesDir/saved_pages`, regular-file status, and non-empty archive. Reject all unknown paths, write modes, traversal, query parameters, and unregistered IDs. Do not expose directory listing or arbitrary path access.
6. Viewer navigation and request policy must allow only the exact Saved Pages provider authority and registered archive URI. Block all other `content://` authorities, `file://`, `javascript:`, `intent:`, external top-level navigation, and unapproved schemes. Verify the request interception behavior for both main-frame and subresource requests on supported WebView versions.
7. Disable JavaScript in the Viewer unless a concrete Saved Pages acceptance requirement proves it is necessary; do not install JavaScript interfaces, native WebMessage bridges, file chooser, geolocation, camera, or microphone capabilities.
8. Keep permission callbacks denied in the Viewer. Do not allow archive content to navigate into the normal browser WebView with inherited trust or privileges.
9. Return the MHTML MIME type `multipart/related` from the provider and use read-only file descriptors. Ensure file descriptors are closed by the framework and handle deleted/missing archives safely.
10. Do not grant the URI to other packages, do not add intent filters that make the provider externally discoverable, and do not change the existing FileProvider used for update flows.

#### Existing RAIN source integration review

Read-only inspection of the implementation branch on 2026-11-30 found:

- `BrowserSecurityPolicy` centralizes the normal WebView security defaults, including `allowContentAccess=false`, `allowFileAccess=false`, file-origin cross-access disabled, and `MIXED_CONTENT_NEVER_ALLOW`. These values must not be changed for normal browsing.
- `WebViewFactory` is not safe to reuse unchanged for the Saved Pages Viewer: it enables JavaScript and DOM storage, installs the `RainNativeBridge` WebMessage listener, wires general browsing navigation/download callbacks, and applies the normal browser security policy. The Viewer needs its own minimal WebView configuration and must not inherit the native bridge or general browsing callbacks.
- `MainActivity` currently owns the normal `WebViewFactory` and `SavedPageRepository`; the Saved Pages Viewer should be a separate Activity so its settings and navigation policy cannot leak into normal tabs.
- `SavedPageRepository` currently validates registered UUIDs and canonical archive paths, but exposes a filesystem `File` and HTTPS `archiveUrl` for the WebViewAssetLoader prototype. The approved investigation path needs a provider-facing read-only stream/descriptor API and a content URI builder, while preserving the existing metadata and archive lifecycle.
- The manifest already contains an app-owned AndroidX `FileProvider` for update files with `grantUriPermissions=true`. Do not reuse or broaden its paths for Saved Pages. A separate provider with a narrowly scoped authority and no external URI grants is required.
- No current custom Saved Pages ContentProvider or dedicated Viewer Activity was found in the inspected manifest/source.

The existing Chromium source allows MHTML archive URLs on HTTP-family schemes as well as Android `content://`; therefore this review does not claim that HTTPS/WebViewAssetLoader MHTML is universally rejected. The selected A direction is an isolated `content://` Viewer to establish a narrow, explicit archive boundary and keep the normal browser settings unchanged. The actual target-provider behavior must be proven on device before acceptance.

#### Security risks that remain to be verified

- `allowContentAccess=true` enables WebView content URL access generally; `exported=false` alone does not limit requests initiated by the app's own WebView. Viewer-side scheme/authority filtering and provider-side UUID/path validation are both required.
- Chromium's documented opaque-origin behavior for `content://` pages and its MHTML sandboxing must be validated against the target Android WebView provider. Do not assume origin isolation without tests.
- MHTML may contain active HTML/JavaScript and links to external resources. Viewer JavaScript should remain disabled initially; external network requests and navigation must be blocked unless a separately reviewed requirement permits them.
- A ContentProvider that accidentally exposes a broader path or grants URI permissions could disclose app-private data. Add negative tests for arbitrary authorities, IDs, paths, modes, and external package access.
- Actual MHTML rendering, embedded resource fidelity, Back behavior, delete-while-open behavior, and process/lifecycle handling require device/provider tests.

#### Implementation gate

P5-06 remains **Blocked / Security Design Review** until the Viewer-specific design is added to this specification and the above constraints are confirmed against the actual source integration points. After that review, implementation may proceed within this dedicated Viewer boundary. Do not modify the normal WebView's security settings, do not use `file://`, and do not use WebViewAssetLoader as the MHTML document transport. WebViewAssetLoader may remain available for ordinary static assets only if needed and already approved.

No Build, automated test, or device verification is claimed by this research update.
Any newly discovered technical ambiguity or security issue during implementation must be raised rather than guessed.

---

**End of Technical Specification**



### Dedicated Saved Pages Viewer — first implementation (2026-11-30)

Initial source implementation has been committed to `feature/chrome-like-menu-implementation`.

- Added `SavedPageViewerActivity` as a separate, non-exported Activity. It creates a minimal WebView rather than reusing WebViewFactory; JavaScript, DOM storage, file access, file-origin access, mixed content, and network loads are disabled. Safe Browsing remains enabled. All navigations are denied; request interception allows only the exact archive content URI.
- Added `SavedPageContentProvider`, declared non-exported with URI grants disabled. It is read-only, serves MIME `multipart/related`, rejects non-read modes, rejects malformed authority/path/query/fragment and unknown/unregistered UUIDs, and resolves only files accepted by SavedPageRepository canonical-path checks. Directory queries and all mutations are unsupported.
- `SavedPageRepository.contentUri(id)` returns a URI only when the archive is registered and the file is present. `isSavedPageUrl` now recognizes only the exact private content authority and registered-UUID path shape.
- MainActivity launches the dedicated Viewer instead of loading archives in a normal browser tab.
- Normal `WebViewFactory` no longer installs the MHTML WebViewAssetLoader interception. Normal `BrowserSecurityPolicy` remains unchanged, including `allowContentAccess=false` and `allowFileAccess=false`.
- Updated SavedPageRepository tests to cover the private content URI and reject unknown authority/IDs.
- Source commits: `2678851a6f1c10fa4130830c559181a13bc82f18`, `12db3102f665603163c5870afb9302626aa2e42a`, `e919751b1d1f22d1ad24cbcc7099cd813a8f2db6`, `a4df35df9c88d55e7c09e2191fb2901d13d616d4`, `ee10f32bfde4acb9b8a13bdad9853fc333d17117`, `75527c0880576e3e88ebeed09518575a35cc9069`, `50ebdf0e4a1342822ba8f874afbbe78dba5ea83b`, `a400ffc2962e390cf8ba1230ce1e60e72e70c66d`.
- Test commits: `bba7bbc3c9036c89a781726ec539a099dc32c45b`, `4776cf9c81384d996c68ff8a7408077e1526d4a1`.

#### Outstanding verification / acceptance gates

1. Compile and run unit tests, including SavedPageRepository and StorageMigration.
2. Confirm ContentProvider manifest registration and that external packages cannot access it.
3. Confirm the actual Android WebView provider loads the archive from `content://` and correctly renders embedded MHTML resources with `allowContentAccess=true`.
4. Verify no external network requests or navigation escape the Viewer.
5. Verify missing/deleted archives fail safely and deleting a Saved Page removes metadata and archive.
6. Verify ordinary browser WebViews still have `allowContentAccess=false`, `allowFileAccess=false`, and unchanged mixed-content policy.
7. Review whether MHTML JavaScript remains disabled as expected and whether any user-visible archive functionality requires a separate threat review.

This is a first implementation, not a security sign-off. Build, tests, and device validation have not run. P5-06 remains In progress.

## Current P5-06 status — Dedicated Saved Pages Viewer — 2026-12-01

This status supersedes the earlier research/design snapshots in Sections 10 and the first-implementation note that described P5-06 as Blocked, In Progress, or awaiting initial compilation. Historical entries are retained.

- The dedicated non-exported SavedPageViewerActivity and private read-only SavedPageContentProvider are implemented on the current integrated candidate. The Viewer uses a narrowly scoped exact content:// archive URI, disables JavaScript/DOM storage/file access/mixed content/network loading, denies navigation outside the archive, and does not reuse a normal browser WebView.
- The provider remains non-exported with URI grants disabled; it validates the private authority, registered UUID and managed canonical archive path. The normal browser BrowserSecurityPolicy remains unchanged, including allowContentAccess=false and allowFileAccess=false.
- Automated candidate verification is complete: Android Build #1161 (run 46628478957) passed on exact PR #83 head 5c832ef43bb9144d8371fe7f85ed0816a48e713b, including lint, debug build, unit tests, Android 16 instrumentation and install/launch smoke.
- Current status: P5-06 implementation and automated CI are complete for GitHub development. This is not a security sign-off or actual-provider compatibility sign-off.
- Still required on the physical device after authorized 0.1.7 installation: confirm the installed WebView provider renders the MHTML archive and embedded resources through the private content URI; verify no external network/navigation escape; verify missing/deleted archive behavior, delete-while-open behavior, provider non-accessibility to external packages, and ordinary browser WebView security settings.
- Do not change normal WebView security policy, use file://, or transport MHTML through WebViewAssetLoader. Any newly discovered provider/security issue must be recorded and reviewed rather than bypassed.


## 19. Current integrated menu / browser implementation status — 2026-12-04

- The approved Chrome-like Menu implementation and related browser features are integrated in `main`; the current main commit `f9491d79df3d462db8becd4bef59e9aa2004ca57` passed Android Build #1419.
- Automated CI and source integration do not replace Phase 6 acceptance for menu ordering/actions, tabs/Tab Groups/Recently Closed, bookmarks/history, DownloadManager behavior, Find in Page, Print/Share, Saved Pages MHTML rendering/security, permissions, navigation and tab-session restoration.
- Translate Page and Reading Mode remain explicitly deferred and must not be added as active menu actions in this workstream.
- Physical-device and accessibility acceptance remains pending until the single authorized higher-version candidate is installed. Do not start separate device cycles for individual features.
