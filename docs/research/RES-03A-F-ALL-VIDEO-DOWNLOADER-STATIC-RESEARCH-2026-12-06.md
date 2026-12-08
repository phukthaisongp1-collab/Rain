# RES-03A–RES-03F — All Video Downloader & Player Static Research

**Date:** 2026-12-06  
**Reference application:** All Video Downloader & Player  
**Package:** `videoplayer.videodownloader.downloader`  
**Research archive:** `RAIN-Research-Full.zip` (113,644,054 bytes; previously audited, 69,944 entries)  
**Scope:** Static analysis of the supplied decompiled source, manifest, resources, layouts and packaged assets. No runtime/device test was performed.  
**Overall status:** `RES-03A–F STATIC RESEARCH COMPLETE — OWNER ACCEPTANCE PENDING`

> This report consolidates the static research for RES-03A through RES-03F. RES-03D's detailed engine findings remain in the separate [RES-03D report](RES-03D-DOWNLOAD-ENGINE-STATIC-RESEARCH-2026-12-06.md); this report summarizes and cross-references them. Static source evidence is not a substitute for runtime verification.

## 1. Executive summary

The reference app contains an in-app WebView browser, browser history/bookmarks/settings, media candidate detection, a download manager, a FileDownloader-structured transfer engine, HLS playlist/segment handling, a video player and local media/folder views.

The source-level path is now mapped across all six RES-03 sub-tasks:

- **RES-03A:** Browser and download-manager screens, navigation controls, browser menu actions, history/bookmarks and settings are represented in Activities, Fragments, layouts and menus.
- **RES-03B:** Media candidates enter through WebView resource-request handling and a DownloadListener-style callback. Candidates are de-duplicated, assigned metadata/cookies and size-probed before presentation.
- **RES-03C:** HLS playlist and master-variant parsing are present. Variant resolution is represented in candidate data. DASH MIME/extension classification exists, but no MPD parser or DASH download path was confirmed.
- **RES-03D:** Download task creation, service hand-off, HTTP Range/ETag, file writing, SQLite persistence, pause/resume/retry/recovery, HLS transfer and FFmpegKit post-processing are documented in the dedicated report.
- **RES-03E:** The engine runs through FileDownloader service binding. Its process mode is configured as separate-process by `filedownloader.properties`; Android 14+ uses a User-Initiated Job path through `DownloadTransferService` for running downloads. `NotifyService` is a distinct notification-panel shortcut service. WorkManager workers found are not demonstrated to be download carriers.
- **RES-03F:** Player, playlist, subtitle, equalizer, timer, file properties, local video/image/audio categories, folder browsing, download library and storage-location selection are represented in source/layouts.

The most important distinction is between **static implementation evidence** and **runtime capability**. We can identify code paths and UI affordances, but cannot claim exact device behavior, codec coverage, background survival under every Android/OEM policy, or universal site compatibility without runtime tests.

## 2. Evidence rules

- **Confirmed Fact:** directly supported by a source file, manifest entry, resource/layout or packaged asset.
- **Inference:** a reasoned interpretation supported by several facts but not directly proved.
- **Unknown:** not established by the inspected archive or requires runtime validation.
- Obfuscated string values were not decoded where doing so was unnecessary. Exact request-header names, hidden playlist tag names and FFmpeg command strings remain unknown.
- Third-party SDK code and merged/obfuscated classes are not attributed to the app unless an app call path supports that attribution.
- No DRM, paywall, authentication or access-control bypass was investigated.

## 3. RES-03A — UI and User Flow

### Confirmed facts

| ID | Finding | Evidence |
|---|---|---|
| A1 | `MainActivity` extends `BrowserActivity`; BrowserActivity creates the main browser screen and initializes WebView/tab/navigation UI. | `activity/MainActivity.java`; `activity/BrowserActivity.java` around onCreate (1492+) |
| A2 | Main browser layout includes a bottom web-navigation row with Back, Forward, New Tab and Copy Link controls; a bottom navigation area; a download floating action area; parsing indicator and detected-video count. | `res/layout/activity_main.xml`; BrowserActivity onCreate |
| A3 | Browser click handling includes tab count, Settings, Help, Home, Search, Back, Forward, New Tab and Copy Link actions. | `BrowserActivity.java` onClick (1367+) |
| A4 | Browser overflow menu dynamically offers New Tab, Share, History, Copy Link, Bookmarks, Add Bookmark, Desktop Mode, Share to Friends, optional Scan and Settings. | `BrowserActivity.java` onOptionsItemSelected (2217+) |
| A5 | History and Bookmarks have separate Activities, list views, empty states and delete/row actions. | `old/activity/HistoryActivity.java`, `BookmarkActivity.java`; `activity_history_d.xml`, `activity_bookmark.xml`; `menu_history.xml`, `menu_bookmark.xml` |
| A6 | Settings screen exposes Download Location, Wi-Fi-only download, Ad Block, Save Password, Search Engine, Clear Cache, Clear History, Clear Cookies, Language, Sync Gallery, Feedback, Privacy Policy and version controls. | `activity/SettingsActivity.java` onCreate (848+); `activity_settings.xml` |
| A7 | Download Manager has Progress and Finished navigation states; Progress contains dynamic category tabs and empty/help/network/battery UI. | `old/activity/DownloadActivity.java` onCreate (147+); `defpackage/zv4.java`; `fragment_progress.xml` |
| A8 | Browser media detection is represented by a floating download control and drawer layouts for detected media and manual-download flows. | `activity/BrowserActivity.java`; `download_drawer.xml`, `download_manual_drawer.xml`, `download_guide_drawer.xml` |
| A9 | Download Manager includes selection/menu actions and a separate finished/player-oriented view. | `old/activity/DownloadActivity.java`; `defpackage/vp4.java`; `fragment_player.xml` |
| A10 | Main browser includes a fallback Activity when the required WebView environment is unavailable. | `BrowserActivity.java` onCreate; `WebViewFailedActivity.java` |

### Static user-flow map

```text
Launch
  -> MainActivity / BrowserActivity
  -> WebView browser + tabs + navigation
      -> More menu: New Tab / Share / History / Bookmark / Desktop / Settings
      -> Web resource or DownloadListener detects candidate
          -> download floating control / media drawer
          -> select item or manual URL flow
          -> Download Manager
              -> Progress / category views
              -> Finished / player library
      -> History Activity
      -> Bookmark Activity
      -> Settings Activity
```

### Inferences

- The browser, media-detection drawer and Download Manager are integrated product flows rather than unrelated standalone screens.
- The media drawer appears to be the main user-facing bridge from detected media to task creation; the exact sequence of every variant depends on runtime state and the site.

### Unknowns

- Exact appearance, animation, gesture response, timing and navigation behavior cannot be confirmed from static layouts alone.
- No complete screenshot set or runtime interaction recording is present in the archive.
- Some screens and resources are shared with or injected by third-party SDKs; their presence does not prove they are app-owned product UI.

## 4. RES-03B — Media Detection and Metadata

### Confirmed facts

| ID | Finding | Evidence |
|---|---|---|
| B1 | WebView resource-request handling reads request headers and passes URL/header candidates through `to0.i0(...)`, then posts candidate handling to the UI thread. | `activity/BrowserActivity.java` around lines 355–367 |
| B2 | A DownloadListener-style callback `c69.A(...)` creates an `ht6` candidate, reads the WebView cookie using `CookieManager.getCookie(url)`, derives a name with `URLUtil.guessFileName`, classifies the file type and forwards the candidate. | `defpackage/c69.java` around lines 227–251 |
| B3 | `ht6` stores URL, page key, type, name, size, cookie, extra header fields and flags. | `defpackage/ht6.java` |
| B4 | Candidate routing through `z60` checks known/duplicate keys before forwarding to `c69`. | `defpackage/z60.java` |
| B5 | `c69` stores candidates in an in-memory page-key map and de-duplicates by URL. | `defpackage/c69.java` around lines 661–751 |
| B6 | Unknown-size candidates trigger a background HTTP metadata/size probe; response length and content-type-style metadata are written back to the candidate. | `defpackage/l94.java` case 13, around lines 185–244 |
| B7 | Candidate metadata updates are dispatched through an event bus and persisted through `si6` when the stored size is unknown. | `defpackage/k41.java` around lines 61–76 |
| B8 | HLS parsing is also connected to WebView-observed playlist responses; the parser creates one or more HLS candidates from playlist text. | `defpackage/ug3.java`; `defpackage/to0.java` playlist call sites |

### Detection flow

```text
WebView
  -> resource request callback OR DownloadListener
  -> URL + request metadata + page context
  -> ht6 candidate
  -> cookie/name/type metadata
  -> duplicate/known check
  -> optional size probe when size is unknown
  -> event + local metadata persistence
  -> candidate list / download UI
```

### Inferences

- The implementation combines at least two discovery inputs: resource requests and the WebView DownloadListener callback.
- Cookie and request-header metadata are carried with candidates to support requests that need the same web-session context.
- The size probe is metadata discovery, not the actual file transfer.

### Unknowns

- Exact header-name mapping is obfuscated and intentionally not decoded in this pass.
- The complete detection coverage across all sites, redirects, blob URLs, MediaSource extensions, JavaScript-created streams and expired/signed URLs is not established.
- No runtime false-positive/false-negative rate or real-site compatibility matrix can be inferred from source alone.
- Detection does not imply permission or technical ability to download the media.

## 5. RES-03C — Formats, HLS/DASH and Quality

### Confirmed facts

| ID | Finding | Evidence |
|---|---|---|
| C1 | File-type classification distinguishes broad categories including audio, video, image, archive/ZIP, document and unknown types. | `defpackage/xj.java`; `BaseRequestPermissionActivity.java` type-to-icon mapping |
| C2 | MIME classification recognizes `application/x-mpegURL`, `application/vnd.ms-sstr+xml`, `application/dash+xml` and `application/x-rtsp` as separate stream/content categories. | `defpackage/jo6.java` around lines 512–540 |
| C3 | Extension classification recognizes `mpd` and `m3u8` as special stream extensions. | `defpackage/jo6.java` around lines 512–542 |
| C4 | HLS playlist parsing reads playlist lines, resolves relative and absolute segment URLs, sums EXTINF-style durations and builds segment lists. | `defpackage/ug3.java` around lines 64–134 |
| C5 | Master playlist variant entries are parsed into separate candidates; a numeric resolution value is extracted and stored on the candidate. | `defpackage/ug3.java`; `defpackage/to0.java` resolution parser `R(...)`; `defpackage/yn3.java` |
| C6 | HLS candidate data includes playlist/source URL, duration, resolution, segment list and descriptor metadata used by the engine. | `defpackage/yn3.java`; `defpackage/jp0.java` |
| C7 | The download engine handles HLS segments sequentially and writes them into one output file; a separate FFmpegKit post-processing path exists. | Dedicated RES-03D report; `defpackage/lk1.java`, `fh4.java` |
| C8 | No confirmed MPD parser or DASH segment-download path was found in the inspected DEX/source paths. | DEX/source searches; `jo6.java` classification path only |

### Compatibility matrix — evidence level

| Format / path | Detect / classify | Download / assemble | Playback | Evidence status |
|---|---|---|---|---|
| Direct video file | Broad video type and URL/MIME filename classification | FileDownloader direct HTTP path is present | Player stack is present; exact codec matrix unknown | Partial static confirmation |
| Direct audio file | Audio type classification | Generic file transfer path can receive classified file candidates | Audio/background playback UI exists | Partial static confirmation |
| Images / documents / archives | Broad type categories and icons | Generic download/file handling is present for candidates | Not a video-player claim | Static UI/type evidence |
| HTTP progressive / byte ranges | URL candidate + metadata probe | Range/ETag path confirmed in RES-03D | Depends on resulting file and player | Confirmed static path |
| HLS / M3U8 | Playlist parsing and master variants confirmed | Sequential segment transfer, segment resume and post-processing path confirmed | Playback of final output is intended; exact output compatibility not runtime-verified | Confirmed static path with runtime unknowns |
| MPEG-DASH / MPD | MIME/extension classification only | No parser or download path confirmed | No DASH playback source/parser confirmed in this build | Not established; high-confidence negative static finding |
| RTSP / Smooth Streaming | MIME category recognition | No app-specific download path established here | Runtime support not established | Classification only |

### Inferences

- HLS master-playlist variants are represented as separate selectable candidates because each variant is materialized as its own candidate with a resolution field. A complete universal quality-selection UI for every format is not established.
- The existence of FFmpegKit and ExoPlayer-related libraries does not by itself prove every codec, container, streaming profile or encrypted format is supported.
- DASH should be recorded as **unverified / no confirmed pipeline**, not as a supported feature.

### Unknowns

- Exact set of direct file extensions is partly hidden by string obfuscation; no complete extension list is asserted.
- Exact FFmpeg command, target container selection and whether all HLS tasks are converted remain unknown.
- No runtime test verifies each HLS variant, initialization segment, discontinuity, live playlist, alternate audio, subtitles, byte ranges or output playback.
- No MPD/Representation/SegmentTemplate/SegmentTimeline implementation was confirmed.

## 6. RES-03D — Download Engine

RES-03D is **complete for static analysis, pending owner acceptance**. Its detailed findings are preserved in [RES-03D Download Engine Static Research](RES-03D-DOWNLOAD-ENGINE-STATIC-RESEARCH-2026-12-06.md).

Key confirmed points:
- App-level task creation and hand-off: `p64.m(...)` → `el1` → FileDownloader service/binder → `lk1`/`xk1`.
- HTTP Range and ETag handling, partial responses and saved-offset file writing.
- SQLite engine schema and status/recovery transitions.
- Separate launch executor and network concurrency controls.
- HLS sequential segment transfer, segment-index resume and FFmpegKit post-processing path.
- Residual runtime/obfuscation unknowns remain explicitly recorded.

## 7. RES-03E — Background Download and Recovery

### Confirmed facts

| ID | Finding | Evidence |
|---|---|---|
| E1 | `assets/filedownloader.properties` sets `process.non-separate=false`, so the FileDownloader configuration is separate-process mode by default. | `assets/filedownloader.properties` |
| E2 | The FileDownloader client binds to `FileDownloadService$SeparateProcessService` through `t22` when the separate-process configuration is selected. | `defpackage/t22.java`; `defpackage/p89.java` constructor case 13 |
| E3 | FileDownloader service `p22` creates the engine manager and a `PauseAllChecker` handler thread; its start command calls `startForeground()` only when the intent carries `is_foreground=true`. | `defpackage/p22.java` |
| E4 | The service binding/start path computes the `is_foreground` flag from app process visibility and Android version conditions. | `defpackage/t22.java`; `defpackage/w22.java` |
| E5 | On Android 14+ (API 34+), the FileDownloader service adapter `v22.g0(...)` schedules `DownloadTransferService` as a User-Initiated Job for a running download, with network and estimated-byte constraints and a notification. | `defpackage/v22.java` |
| E6 | `DownloadTransferService` is a `JobService`; it sets the job notification on start and reports job-stop retry behavior. | `com/liulishuo/filedownloader/services/DownloadTransferService.java`; manifest |
| E7 | `NotifyService` is a separate special-use Foreground Service with RemoteViews shortcuts to Home, Download Progress and Player/Finished screens. | `service/NotifyService.java`; manifest around lines 306–312 |
| E8 | The manifest's declared special-use purpose for `NotifyService` is notification-panel shortcuts for tracking downloads, managing files and playing videos. | `AndroidManifest.xml` around lines 306–312 |
| E9 | `WorkManagerUtil$RegularWorker` posts a scheduled next-day notification; `NotificationWorker` is enqueued from FCM message handling and processes notification input data. | `utils/WorkManagerUtil$RegularWorker.java`; `service/NotificationWorker.java`; `service/FCMService.java`; `defpackage/qr7.java` |
| E10 | The manifest declares `INTERNET`, network state, storage/media, notification, wake-lock, foreground-service and ignore-battery-optimization-related permissions. | `AndroidManifest.xml` permission declarations |
| E11 | On first engine-manager access, stored in-flight states are normalized to paused; a separate resume-inquiry flow can load eligible stored rows and restart them through the app task-start method. | `defpackage/gd6.java`; `p45.java`; `bv5.java`; `av5.java`; `l94.java` case 28; RES-03D report |

### Background/recovery model

```text
User starts download
  -> app binds/starts FileDownloader service
  -> service process owns transfer engine
  -> app can move to background while service/OS scheduling continues
  -> API 34+ adapter can schedule User-Initiated Job + notification
  -> process restart:
       persisted in-flight tasks -> PAUSED during restore
       -> separate resume inquiry path may restart eligible tasks
```

### Inferences

- The configured separate-process service is intended to isolate the transfer engine from the browser Activity process.
- On API 34+, User-Initiated Job integration is intended to comply with Android's user-initiated data-transfer execution path for active downloads.
- `NotifyService` is a persistent shortcut notification service, not the byte-transfer engine.
- WorkManager classes found in this archive are associated with scheduled/FCM notifications; no inspected call path shows them executing the actual download transfer.

### Unknowns

- Static analysis does not prove survival across force-stop, OEM task killers, battery saver, reboot, network handover or all Android versions.
- It does not establish whether every download path uses the same service adapter or notification behavior.
- Runtime notification visibility/permission behavior, job scheduling outcome and exact foreground-service behavior require device/emulator tests.
- Restore changes tasks to paused; the exact UI prompt timing and behavior for every startup path are not fully proven.

## 8. RES-03F — Player, File Manager and Storage

### Confirmed facts

| ID | Finding | Evidence |
|---|---|---|
| F1 | The main XPlayer activity path is `AcePlayerActivity`, which extends `com.inshot.xplayer.activities.PlayerActivity`; the player controller uses `XVideoView`. | `activity/AcePlayerActivity.java`; `com/inshot/xplayer/activities/PlayerActivity.java`; `defpackage/r67.java` |
| F2 | A second player base, `BasePlayerActivity`, also builds an `XVideoView`-based controller and accepts a playlist of `VideoPlayListBean` entries. | `activity/BasePlayerActivity.java`; `defpackage/ko3.java` |
| F3 | Player UI resources expose playback speed, previous/next, repeat modes, shuffle, playlist, fullscreen, lock/orientation, brightness and volume controls. | `res/layout/dialog_player_menu.xml`; player layouts; `res/values/strings.xml` |
| F4 | Player menu includes color filter, night mode, equalizer, mirror, A-B repeat, sleep timer, file properties and share actions. | `dialog_player_menu.xml`; `dialog_player_equalizer.xml`; `dialog_player_timer.xml`; `dialog_player_properties.xml` |
| F5 | Subtitle UI includes enable/disable, import, online download, translation-related controls, subtitle style and delay. | `dialog_player_subtitle_menu.xml`; strings resources |
| F6 | Player properties UI includes file name, location, size, date, format and duration fields. | `dialog_player_properties.xml` |
| F7 | `AllVideosActivity` hosts a media library view; `ts6` switches between Playlist and Folder views. | `twelve/activity/AllVideosActivity.java`; `defpackage/ts6.java`; `fragment_video.xml` |
| F8 | The folder/library view exposes categorized media entries and navigates into player-folder or website-player-folder views. | `defpackage/xo4.java`; `activity/PlayerFolderActivity.java`; `activity/WebsitePlayerFolderActivity.java` |
| F9 | Local video/image records are queried through MediaStore; selected video deletion on Android 11+ uses `MediaStore.createDeleteRequest`. | `defpackage/xo4.java`; `twelve/videoclean/VideoCleaningActivity.java` |
| F10 | A custom folder chooser lists directories using `File.listFiles()` and saves a selected writable path into settings. | `activity/ChooseFolderActivity.java` |
| F11 | A location chooser offers phone storage and SD-card selection; phone storage can use a Downloads subfolder, while SD-card selection displays a warning. | `old/activity/SelectLocationActivity.java` |
| F12 | Download path selection is persisted in settings; the engine uses the saved writable path or a fallback path. | `defpackage/sn0.java`; `defpackage/qo0.java`; RES-03D report |
| F13 | FFmpegKit output can be written through a MediaStore Downloads URI on a supported API/condition branch. | `defpackage/fh4.java`; `defpackage/t31.java` |
| F14 | Download Manager separately exposes progress and finished states, with database-backed download records and file/player views. | `old/activity/DownloadActivity.java`; `defpackage/vp4.java`; RES-03D report |

### Inferences

- The reference app has at least three related but distinct file surfaces: Download Manager records, the local media library/player folders and a custom download-location browser.
- It mixes direct filesystem path handling with MediaStore-based access/deletion. The exact behavior depends on Android version and selected destination.
- Player UI affordances imply a rich local playback experience, but not universal codec/container support.

### Unknowns

- Exact codec/container/subtitle-format support and the fallback behavior for unsupported media are not fully established.
- Exact default download-folder name is obfuscated; it is not guessed here.
- Complete Scoped Storage/SAF compatibility and permissions across Android 10–16 require runtime validation.
- The archive does not prove whether every file action works on removable SD cards or every OEM storage provider.
- Subtitle translation/download features have UI resources, but their full service/backend behavior was not exhaustively traced.

## 9. Consolidated feature inventory

| Area | Evidence-backed capabilities | Limits / caveats |
|---|---|---|
| Browser | WebView navigation, tabs, history, bookmarks, settings, desktop mode, share/copy | Runtime UX not tested |
| Detection | Resource-request and DownloadListener candidate paths; cookie/header metadata; duplicate checks; size probing | Site coverage and false-positive rate unknown |
| Direct download | FileDownloader service, HTTP Range/ETag, persistence, retry/pause/resume | Server-specific behavior needs testing |
| HLS | Playlist/master-variant parsing, resolution metadata, segment transfer/resume, AES-128 path, FFmpegKit post-process path | Exact command/output and all playlist variants not runtime-verified |
| DASH | MIME/extension classification | No confirmed MPD parser/download/playback path |
| Background | Separate-process service configuration; conditional FGS path; API 34+ User-Initiated Job integration; restore/resume inquiry | Force-stop/OEM/reboot behavior unknown |
| Notifications | FileDownloader job notification; separate shortcut notification service; WorkManager/FCM notifications | Do not conflate notification workers with transfer engine |
| Player | XVideoView/XPlayer path, playlist, speed, repeat/shuffle, subtitles, equalizer, timer, brightness/volume, properties | Exact codec/format matrix unknown |
| File library | Playlist/folder views, media categories, MediaStore queries, custom folder chooser, private-folder UI | Permission and storage compatibility needs device tests |
| Storage | Configurable path, fallback path, phone/SD choice, MediaStore Downloads output | Exact default path and complete SAF behavior unknown |

## 10. Residual unknowns requiring runtime or additional evidence

1. Full real-device screen/user-flow behavior and exact UI state transitions.
2. Real-site media-detection coverage and candidate quality.
3. Direct file extension list where values remain obfuscated.
4. Whether all HLS downloads run the FFmpegKit post-processing path and the exact output container.
5. Whether DASH is absent at runtime or supplied by a dynamically loaded component not found in the inspected archive.
6. Background survival under force-stop, reboot, Doze, OEM task management and Android version-specific restrictions.
7. Real codec/container/subtitle support and failure behavior.
8. Storage behavior across scoped storage, SD cards, SAF providers and Android releases.

## 11. RES-03 completion decision

**RES-03A–F: COMPLETE FOR STATIC ANALYSIS; OWNER ACCEPTANCE PENDING.**

All six subtasks now have source/resource/manifest-level evidence and bounded Unknowns. This does **not** mean runtime QA is complete. RES-03D's detailed report remains the authoritative deep dive for the download engine.

**Phase 1 is not complete.** RES-04 (Google Chrome Android research) and RES-05 (consolidated evidence map, feature inventory, compatibility matrix and user-flow deliverables) remain outstanding. Phase 2 Architecture Blueprint and implementation remain gated on Phase 1 owner acceptance and subsequent approval.

## 12. Safeguards

- Analysis only. No RAIN source code, app APK or project build configuration was changed.
- No GitHub PR was merged or closed.
- No Android Keystore, signing certificate or release workflow was changed.
- No Official APK was built or published.
- The reference APK, decompiled source and proprietary assets are not included in this report or committed to GitHub.
- No DRM, paywall, authentication or access-control bypass was investigated.
