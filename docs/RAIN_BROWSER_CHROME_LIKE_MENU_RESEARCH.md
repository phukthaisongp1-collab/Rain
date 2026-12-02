# RAIN Browser Chrome-like Menu — Phase 1 Research & Gap Analysis

- **Date:** 2026-11-29
- **Project plan:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md`
- **Source baseline inspected:** `main` (read-only)
- **Status:** Phase 1 research findings; preliminary feasibility, not an implementation specification
- **Reference baseline:** Chromium Android menu string catalog and current Google Chrome Android Help pages consulted on 2026-11-29

---

## 1. Executive summary

RAIN already has a working but basic `PopupMenu` wired to the three-line toolbar button. It exposes navigation, tab overview, bookmarks, history, resume, search engine, private browsing, protection, site permissions, desktop mode, zoom, settings, and RAIN video tools.

The main gap is not that RAIN has no browser functionality. The gap is that the current menu is a flat native popup that reuses hidden toolbar buttons, while several expected Chrome-style menu actions are absent or only partially covered by RAIN's existing systems.

A safe implementation should:
1. Replace the flat popup with an approved menu UI without discarding existing RAIN actions.
2. Reuse the existing tab, bookmark, history, permission, settings, protection, and video systems.
3. Add only the missing capabilities that have a confirmed Android/WebView implementation path.
4. Clearly separate general file downloads from RAIN-managed video downloads.
5. Avoid claiming Chrome parity for features requiring external services or browser-engine capabilities that Android WebView does not provide.

## 2. Chrome Android reference findings

The Chromium Android string catalog contains menu concepts including:
- Back, Forward, Bookmark, Download, Save and print
- New tab and New Incognito tab
- Bookmarks, Recent tabs, History, Downloads
- Delete browsing data, Site controls
- Find in page, Translate
- Desktop site
- Print and Share

Google's Android Chrome help material also documents tab management, downloads, reading pages offline, printing, sharing, and other device-dependent browser functions. The exact visible menu varies by Chrome release, device form factor, feature rollout, and context. Therefore this project uses Chrome as a behavioral reference, not as a guarantee that every Chrome feature can be reproduced in WebView.

Primary reference sources:
- Chromium Android menu strings: https://chromium.googlesource.com/chromium/src.git/+/5b04ca4165f3a1f365b0db14125a5b177285ed5f/chrome/browser/ui/android/strings/android_chrome_strings.grd
- Google Chrome Help — Android: https://support.google.com/chrome/?co=GENIE.Platform%3DAndroid&hl=en
- Google Chrome Help — Manage tabs: https://support.google.com/chrome/answer/2391819?co=GENIE.Platform%3DAndroid&hl=en

## 3. RAIN source inspection

Files inspected on `main`:
- `app/src/main/java/com/rain/browser/MainActivity.kt`
- `app/src/main/java/com/rain/browser/TabOverviewDialog.kt`
- `app/src/main/java/com/rain/browser/browser/TabManager.kt`
- `app/src/main/java/com/rain/browser/browser/WebViewFactory.kt`
- `app/src/main/java/com/rain/browser/browser/DesktopModeManager.kt`
- `app/src/main/java/com/rain/browser/permissions/PermissionManager.kt`
- `app/src/main/java/com/rain/browser/data/BookmarkRepository.kt`
- `app/src/main/java/com/rain/browser/data/HistoryRepository.kt`
- `app/src/main/java/com/rain/browser/data/ResumeRepository.kt`
- `app/src/main/java/com/rain/browser/data/SettingsRepository.kt`
- `app/src/main/java/com/rain/browser/data/VideoRepository.kt`
- `app/src/main/java/com/rain/browser/downloads/DownloadPolicy.kt`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/values/strings.xml`
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`

### 3.1 Current menu implementation

- `activity_main.xml` contains `menu_button`, a 44dp-wide text control displaying `☰`.
- `MainActivity.bindActions()` opens `showBrowserMenu()` from this control.
- `showBrowserMenu()` constructs an Android `PopupMenu`.
- Menu actions are mostly wired by calling `performClick()` on existing hidden toolbar buttons. Two RAIN-specific video actions are handled directly.
- This is a flat menu, not a Chrome-like menu surface with quick-action row, structured sections, and contextual submenus.

### 3.2 Existing systems confirmed

**Navigation and tabs**
- Back, Forward, Reload/Stop and Home actions exist.
- `TabManager` supports add, select, close, close-active, and clear.
- `TabOverviewDialog` provides a two-column tab overview, thumbnails, close controls, swipe-to-close, and new-tab action.
- Private browsing is launched through a separate `PrivateBrowsingActivity` declared with its own process.
- Activity state can save and restore WebView tab state. `ResumeRepository` persists up to 10 HTTP(S) URLs for later resume; this is not the same as a recently-closed-tabs list.
- No tab-group or recently-closed-tab repository was found in the inspected source.

**Bookmarks**
- `BookmarkRepository` supports add, get, search, delete, and delete-all, including a folder field.
- The current dialog supports open, delete, add-current-page, and search.
- An edit-bookmark flow and a complete folder-management UI were not found in the inspected code.

**History**
- `HistoryRepository` supports record, search, delete, clear, and retention pruning.
- The current dialog supports open, delete, search, and clear-all.

**Downloads**
- General WebView downloads are intercepted, validated by `DownloadPolicy`, confirmed with the user, and queued through Android `DownloadManager`.
- The inspected menu has no general downloads-manager destination.
- RAIN video downloads are a separate subsystem: `VideoRepository`, `VideoDownloadCoordinator`, HLS services, and `VideoLibraryActivity`. These must remain distinct from general downloads.

**Permissions and protection**
- `PermissionManager` stores per-origin Camera, Microphone, and Location grants and supports revoke/revoke-all.
- Current UI can review/revoke stored grants.
- Source explicitly states that website Notification.requestPermission is not supported by the current Android WebView; the app-notification control is for RAIN notifications, not website notifications.
- Protection UI displays RAIN's WebView Safe Browsing decision and explains that no external threat-intelligence feed is connected.
- WebView security policy is already configured in `WebViewFactory`.

**Display and settings**
- Desktop/Mobile mode is implemented using a per-site manager and WebView user-agent/settings changes.
- Zoom and text zoom actions exist.
- Settings include language, search engine, default display mode, history retention, and video display mode.

## 4. Existing / Missing / Needs-extension matrix

| Feature | Current RAIN state | Classification | Research conclusion |
|---|---|---|---|
| Back / Forward | Implemented using active WebView | Existing | Reuse and expose contextual enabled states |
| Reload / Stop | Implemented | Existing | Reuse; label changes while loading |
| Home | Implemented | Existing | Preserve as RAIN-specific action |
| New tab | Implemented | Existing | Reuse |
| Tabs overview | Implemented with grid dialog | Needs extension | Review UI integration and Chrome-like presentation; tab core already exists |
| New private tab | Separate PrivateBrowsingActivity exists | Needs extension | Confirm exact interaction/entry flow; do not merge private data into normal tabs |
| Recently closed tabs | No matching repository/flow found | Missing | Requires persistence and restore design; distinguish from Resume |
| Tab groups | No matching implementation found | Missing | Defer unless explicitly approved |
| Bookmark current page | Implemented | Existing | Reuse |
| Bookmark list/search/delete | Implemented | Existing | Reuse |
| Edit bookmark / folder management | Not found in current dialog/repository API | Needs extension | Define only if included in approved spec |
| History search/delete/clear | Implemented | Existing | Reuse |
| General downloads | DownloadManager queue exists | Needs extension | Add a general downloads list/management destination; do not route to VideoLibrary |
| Video detection/downloads | Implemented RAIN-specific tools | Existing | Preserve as clearly labeled RAIN-specific actions |
| Desktop / Mobile site | Implemented | Existing | Reuse and show current state |
| Zoom / Text zoom | Implemented | Existing | Reuse; define reset/default behavior only if approved |
| Find in page | No menu action or UI found | Missing | Native WebView API supports asynchronous find/highlight/next/clear |
| Translate page | No implementation found | Missing / external dependency | Requires provider/API, privacy, cost, language, and offline policy decisions |
| Reading mode | No implementation found | Missing | Requires content extraction and a dedicated reader presentation; dynamic/protected pages may not extract reliably |
| Site information | No dedicated panel found | Needs extension | WebView exposes current page certificate; define safe HTTPS/HTTP and certificate presentation |
| Site controls | Partial permissions manager exists | Needs extension | Current grants only cover camera/mic/location; site-level settings are incomplete |
| Website notifications | Explicitly unsupported by current WebView per source | Platform-limited | Do not present app notification permission as website notification support |
| Clear browsing data | History clear exists; no unified clear-data menu found | Needs extension | Cookies/cache/storage have different scopes and asynchronous behavior; define exact data categories and confirmation |
| Print page | No implementation found | Missing | Android Print Framework and WebView print adapter are available |
| Save page | No implementation found | Missing | WebView `saveWebArchive` API exists; define destination, file lifecycle, and offline-open behavior |
| Share page | No current-page share menu action found | Missing | Android Sharesheet can support URL/title sharing |
| Resume | Existing saved URL list | Existing | Preserve; do not label as Recent Tabs |
| Search engine | Existing setting/action | Existing | Preserve |
| Protection | Existing Safe Browsing presentation | Existing | Preserve and accurately describe current protection scope |
| Permissions | Existing partial site-permission manager | Needs extension | Preserve current grants and platform limitations |
| Settings | Existing dialog | Existing | Preserve and reorganize only after approval |

Classification reflects the inspected source, not a claim that no related code exists anywhere in the repository. The final implementation specification should re-check any disputed or newly discovered integration point before assigning files.

## 5. Android / WebView feasibility findings

Project build configuration inspected:
- `compileSdk = 36`
- `minSdk = 36`
- `targetSdk = 36`
- `androidx.webkit = 1.13.0`
- Java/Kotlin toolchain configuration uses Java 17 for source compatibility and Java 21 for test launcher.

| Candidate | Available platform path | Constraints / decision needed |
|---|---|---|
| Find in Page | `WebView.findAllAsync`, `setFindListener`, `findNext`, `clearMatches` | Custom UI and lifecycle handling needed; clear highlights on close/tab switch |
| Print | `WebView.createPrintDocumentAdapter(String)` + Android `PrintManager` | Must run from Activity; print provider/system UI required; visible WebView draw behavior during conversion must be handled |
| Save Page | `WebView.saveWebArchive(..., callback)` | Define safe app-owned destination, success/failure UI, file cleanup and opening behavior |
| Share | Android `ACTION_SEND` / chooser | Share only the current page URL/title; handle missing receivers |
| Site certificate info | `WebView.getCertificate()` | Certificate presence is not a complete site reputation verdict; show connection state conservatively |
| Clear cookies | `CookieManager.removeAllCookies(callback)` / session-cookie APIs | Asynchronous; remove-all is global, not a site-specific cookie deletion API |
| Clear web storage | `WebStorage.deleteAllData()`, `deleteOrigin()`, origin query | API docs describe Web SQL/HTML5 Web Storage; do not imply this alone clears every browser data category |
| Desktop site | Existing WebView user-agent and viewport handling | Reuse existing manager |
| Translation | No first-party translation service/API identified in inspected RAIN dependencies | External provider, privacy, network, cost, and key management need approval |
| Reading Mode | No built-in WebView reader-mode API identified | Would need page extraction and reader UI; arbitrary sites and paywalled/dynamic content may fail |

Official Android API references:
- WebView find and print APIs: https://developer.android.com/reference/android/webkit/WebView
- CookieManager: https://developer.android.com/reference/android/webkit/CookieManager
- WebStorage: https://developer.android.com/reference/android/webkit/WebStorage
- PrintManager: https://developer.android.com/reference/android/print/PrintManager
- AndroidX WebKit release notes: https://developer.android.com/jetpack/androidx/releases/webkit

## 6. Important architecture and safety observations

1. Do not treat RAIN's video library as a general browser downloads manager.
2. Do not treat `ResumeRepository` as recently closed tabs. Its current purpose and stored data are different.
3. Do not show a website-notifications toggle until the underlying WebView/provider support is verified and implemented.
4. Do not claim that certificate presence alone proves a site is safe.
5. Do not label global cookie removal as per-site clearing.
6. Do not promise translation without selecting and approving a real provider.
7. Do not promise a universal reader mode; page extraction can be blocked or incomplete.
8. Preserve the existing Private Browsing process boundary and review its lifecycle before adding a Chrome-style private-tab entry.
9. Keep existing security policies and download confirmation/blocking behavior intact.
10. This phase was read-only. No app source code, signing configuration, release workflow, or APK was changed.

## 7. Recommended specification decisions for CEO/PM

These are recommendations for review, not approved implementation requirements:

- Make the menu a structured Chrome-inspired surface with a quick-action row and clearly separated menu sections.
- Preserve all existing RAIN-specific actions in a dedicated RAIN section or relevant group.
- Prioritize local features with clear platform APIs: Find in Page, Share, Print, Save Page, and a general downloads manager.
- Extend Site Controls using existing PermissionManager and WebView certificate information, while explicitly labeling unsupported permission types.
- Treat Translate and Reading Mode as separately scoped features with their own acceptance criteria and dependency/limitation review.
- Keep Recently Closed Tabs separate from Resume and design persistence explicitly before implementation.
- Define exact Clear Browsing Data categories and whether scope is all-sites only or includes origin-specific controls before implementation.

## 8. Phase 1 result and next work

Phase 1 research has produced:
- Chrome Android reference inventory.
- RAIN existing-system inventory.
- Existing/Missing/Needs-extension/platform-limited matrix.
- Initial Android/WebView feasibility notes.
- Risks and recommended decisions for the Technical Specification.

**Next phase:** P2-01 through P2-06 — create the menu tree, quick-action definitions, per-action behavior, submenu navigation, integration/dependency map, and acceptance criteria. P2-07 approval must occur before any app implementation starts.

## 9. Evidence and limitations

This report is based on the listed source files from the repository's `main` branch and public Android/Chrome documentation available on 2026-11-29. It is a code/documentation inspection, not a runtime test or device verification. Platform behavior can vary with Android System WebView provider versions and installed print/share handlers. Features marked Missing mean no implementation was found in the inspected relevant source paths; they are not a repository-wide formal proof of absence.

**End of Phase 1 report**
