# RAIN Browser — Phase 6 Consolidated Verification Checklist

- **Current integrated baseline:** `main` at `f9491d79df3d462db8becd4bef59e9aa2004ca57` (PR #93 merged; includes PR #87 and later integrated work).
- **Latest Player source:** PR #93 merged at `f9491d79df3d462db8becd4bef59e9aa2004ca57`; Android Build #1419 / run `47009008383` and Signed Release Verification #34 / run `47009008591` passed on that exact merge commit.
- **Latest integrated documentation CI before this synchronization:** PR #88 head `72513aa6ef092637dda0892f1ce1748d3dd9499f`; Android Build #1305 / run `46730466951` passed all stages. The new documentation synchronization requires a fresh exact-head CI run.
- **Target:** Physical Android device; perform one consolidated acceptance pass only after the single authorized higher-version update is installed over the existing app.
- **Status:** Prepared; physical-device execution has not started.
- **Execution order:** Complete implementation → pass exact-head automated verification → obtain approval and prepare a newer update candidate → install as an upgrade → record installed version/build → run batches A–F.
- **Important version gate:** owner-confirmed installed app and current main metadata are versionName `0.1.8` / versionCode `9`. The next candidate is planned as `0.1.9` / versionCode `10` but has not been prepared. Do not install a same-versionCode artifact as an update; do not change version metadata until the pre-update readiness queue is complete.
- **Rule:** Record actual result, device/OS/WebView version, evidence, and defect ID. Never mark a test passed based on source review or CI alone.

## Mandatory pre-test gate — complete before Batch A–F


**Do not start physical-device testing until every gate below is satisfied.** This is a required sequence, not optional guidance.

- [x] **Gate 1 — Implementation complete:** approved Chrome-like Menu, H-02 homepage, Neon UI PR #85, Player/Offline PR #87, and eight-method pipeline PR #93 source scopes are integrated in the current main baseline. Their historical exact-head CI evidence and current trackers/specifications are recorded. Physical-device acceptance remains a separate gate. No per-feature physical-device test cycle is required during development.
- [x] **Gate 2 — Automated verification complete for current main baseline:** Android Build #1419 / run `47009008383` and Signed Release Verification #34 / run `47009008591` passed on exact merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57`. If source or documentation changes are merged afterward, rerun CI on the new exact main commit before keeping this gate checked.
- [ ] **Gate 3 — Authorized update candidate ready:** candidate version/build and package identity are confirmed; existing Android Keystore, Signing Certificate, application ID, user data compatibility, and Release workflow are preserved. Official APK/GitHub Release creation or publication requires separate explicit CEO approval.
- [ ] **Gate 4 — App updated on the real device:** install the authorized candidate as an upgrade over the existing RAIN installation using the established signing/update process. Do not uninstall the existing app, clear app data, or change signing identity to bypass a failed upgrade.
- [ ] **Gate 5 — Installed build identified:** record device model, Android version, WebView version, installed RAIN version/build, and candidate commit before running any batch.

**Hard stop:** If any gate is incomplete, keep all A–F execution rows as **Not run**. CI/emulator/instrumentation results must never be copied into the physical-device result column. If the upgrade fails, record a blocker and resolve it before testing. Older PR #77/PR #83/PR #88 candidate gate snapshots are historical; use the current integrated baseline and exact main commit recorded at the top of this checklist.

## Parallel test batches

Run independent batches in parallel where the device and test data permit. Keep destructive/data-clearing tests isolated from session-restoration and saved-content tests.

### Batch A — Browser shell, Neon UI, accessibility and responsive layout
- [ ] A01 Main browser screen matches the approved Neon Kawaii direction; no clipped controls.
- [ ] A02 Bottom-sheet menu opens/closes, scrolls, and retains approved item order.
- [ ] A03 Quick Actions enable/disable correctly for navigation state.
- [ ] A04 Tab overview, Recently Closed Tabs, Tab Groups and all app-owned dialogs use the same visual language.
- [ ] A05 Bookmarks, History, Downloads, Saved Pages library and isolated viewer chrome, Settings, Protection, Site Information, Site Permissions, Find in Page and Clear Data surfaces are themed and readable.
- [ ] A06 Private Browsing, Video Library, Video Player controls and speed/track selection dialogs, and Update Gate app-owned controls are themed.
- [ ] A07 Check normal and large system font scale, narrow screen, landscape, scrolling and 48dp minimum touch targets.
- [ ] A08 TalkBack announces each action once with meaningful labels; focus order is logical; focus/pressed/disabled states remain legible.
- [ ] A09 Android-owned permission dialogs and website-rendered content remain platform/site controlled (not expected to use RAIN theme).
- [ ] A10 Verify every Activity, app-owned dialog, popup, sheet, toolbar and management surface in the manifest/source inventory uses the shared Neon visual language; no RAIN-owned surface is left with the former light/white theme.

### Batch B — Navigation, redirects, popups and security
- [ ] B01 Open a normal HTTPS page; address bar and displayed page URL agree.
- [ ] B02 Trigger a cross-origin redirect/navigation; inspect confirmation prompt.
- [ ] B03 Choose Stay/Cancel; original page remains visible and address bar remains the last committed URL.
- [ ] B04 Choose Continue; destination loads and address bar updates only after commit.
- [ ] B05 Exercise popup/new-window and ad skip flows; ensure blocked destinations do not replace committed URL or session snapshot.
- [ ] B06 Verify same-origin navigation and normal links are not incorrectly blocked.
- [ ] B07 Verify HTTPS certificate/site information reflects the current committed page and does not overstate site safety.
- [ ] B08 Verify supported Camera/Microphone/Location permission grant/revoke and unsupported notifications state.
- [ ] B09 Check back/forward/reload, malformed URLs, failed loads, offline transition and rapid repeated navigation.

### Batch C — Tabs, session restore, Recently Closed and Tab Groups
- [ ] C01 Create multiple normal tabs, switch between them, and verify active tab.
- [ ] C02 Close one tab explicitly; it appears once in Recently Closed and does not reopen in the active session.
- [ ] C03 Close all unwanted tabs; restart process and verify only the exact still-open tab snapshot returns.
- [ ] C04 Swipe app from Recents / force-stop and relaunch; verify session restoration and no stale/closed tabs reappear.
- [ ] C05 Verify active tab, Desktop Mode, and WebView Back/Forward history restore where supported; URL fallback is acceptable when serialized state is rejected.
- [ ] C06 Verify Private Browsing tabs never enter normal session or Recently Closed.
- [ ] C07 Create, rename, add/move, remove, ungroup and close a Tab Group.
- [ ] C08 Close a group; normal tabs are recorded in Recently Closed and empty group metadata is pruned.
- [ ] C09 Verify group membership survives Activity/process restoration.
- [ ] C10 Verify Recently Closed cap (10), expiry (30 days), reopen, individual delete and clear actions.

### Batch D — Saved Pages, Downloads, bookmarks, history and clear data
- [ ] D01 Save an eligible web page; entry appears in Saved Pages and opens offline.
- [ ] D02 Verify archive embedded resources/rendering on target WebView.
- [ ] D03 Verify Saved Page viewer cannot navigate away, load network resources, execute JavaScript, or access arbitrary file paths.
- [ ] D04 Verify ContentProvider is not exported and rejects unknown IDs/paths, non-read modes, query/fragment and directory/mutation access.
- [ ] D05 Download a file; status/progress/source/type and open action work.
- [ ] D06 Remove Entry hides only the DownloadManager entry from RAIN list while preserving the file.
- [ ] D07 Delete File requires confirmation and removes the actual downloaded file.
- [ ] D08 Cancel an active download requires confirmation and handles partial file cleanup.
- [ ] D09 Missing/inaccessible completed file state is clear and open/delete actions are safely disabled/handled.
- [ ] D10 Edit bookmark, rename/create/move folders; verify persistence and duplicate/default-folder protections.
- [ ] D11 Verify History view and clear history behavior.
- [ ] D12 Clear selected History/Cache/Cookies/Website Storage categories; confirm cookie warning and verify scope. Keep this batch separate because it destroys test state.

### Batch E — RAIN integrations and platform actions
- [ ] E01 Share Page opens Android Sharesheet with correct title/URL.
- [ ] E02 Find in Page counts matches, navigates previous/next and clears highlights on dismissal.
- [ ] E03 Print Page opens Android print flow or reports unavailable service cleanly.
- [ ] E04 Verify video detection, Video Downloads, Video Library and playback remain functional.
- [ ] E05 Offline Video prompt: decline once, keep Online playback working, then start the same video again and confirm the prompt appears again.
- [ ] E06 Duplicate handling: an active exact-URL download shows its existing progress without creating a second task; a completed valid exact-URL download offers the existing offline player.
- [ ] E07 Safe replacement: corrupt/missing/incomplete same-URL files are reported; a replacement downloads to a temporary file; failed validation leaves the previous file untouched; a valid replacement becomes the final file.
- [ ] E08 Notifications: verify start, success, failure, duplicate, corrupt/missing, retry and replacement events; progress updates the same notification; no URL, token, internal ID or source domain is exposed; RAIN UI remains informative when notification permission is denied.
- [ ] E09 Retry: transient HLS network/server failures retry with backoff up to three attempts; permanent source/permission/unsupported-format failures do not loop; manual retry is available after failure. Record Android DownloadManager's platform-controlled retry behavior for direct MP4/WebM separately.
- [ ] E10 Background lifecycle: switch tabs, leave Player, close RAIN normally and swipe from Recents; confirm permitted downloads continue. Force Stop must stop work and must not silently resume without user action when RAIN is reopened.
- [ ] E11 Reboot: confirm active transfers are stopped after reboot; opening RAIN presents an explicit Resume prompt; selecting Later leaves transfers paused.
- [ ] E12 Storage: test low-space preflight and mid-transfer behavior; verify PAUSED_STORAGE state, recovery after freeing space, no deletion of older videos, and no corruption of the previous file. Test files larger than 4 GB only when sufficient device storage/source are available.
- [ ] E13 Retention: verify 7-day expiry starts after verified completion; Like exempts a video; Unlike starts a fresh 7-day period; active downloads are never auto-deleted.
- [ ] E14 Privacy/menu: verify Offline Videos menu label in Thai/English, app-private storage, no public export/external-player handoff, uninstall cleanup expectation, and FLAG_SECURE behavior on the offline player.
- [ ] E15 Verify app update gate and existing settings/search-engine controls still work.
- [ ] E16 Verify system permission dialogs remain native and app resumes correctly after permission changes.


### Batch F — RAIN Search Homepage (follow-up H-01)
- [ ] F01 New tab/home shows only the centered RAIN search field; no Google logo/wordmark, website shortcut tiles, weather, news, feature cards, or advertising.
- [ ] F02 The area below the search field remains blank/reserved.
- [ ] F03 Submit a Thai and English text query; results load in the active RAIN tab using the selected provider.
- [ ] F04 Verify domain/URL input navigates normally rather than being forced into a search query.
- [ ] F05 A fresh installation defaults to Google; an existing stored Google or DuckDuckGo preference survives upgrade/restart.
- [ ] F06 Voice search opens Android speech recognition; verify Thai/English where supported, no-recognizer, cancellation, empty result, and service failure.
- [ ] F07 Image search offers both camera capture and gallery selection.
- [ ] F08 Capture a photo and select an existing image; verify Android Sharesheet grants read access and a compatible receiver can open each image.
- [ ] F09 Verify Google Lens is only an external receiver where installed; verify a no-compatible-receiver state is recoverable.
- [ ] F10 Cancel camera/gallery/voice flows; verify no crash and temporary camera files are cleaned up according to the cache policy.
- [ ] F11 Verify the homepage remains usable with keyboard open, narrow screen, landscape, large font scale, and TalkBack.

### Batch F2 — Google Search Homepage (follow-up H-02; target 0.1.7)
- [ ] F2-01 A newly created tab loads the live Google Search website at `https://www.google.com/`.
- [ ] F2-02 Home button and RAIN logo navigate the active tab to Google Search.
- [ ] F2-03 Select DuckDuckGo in Settings; confirm new-tab and Home navigation still open Google.
- [ ] F2-04 With DuckDuckGo selected, submit a plain-text query in RAIN's address field; confirm results use DuckDuckGo. Repeat with Google selected.
- [ ] F2-05 Confirm the selected Search Engine setting remains saved after app restart.
- [ ] F2-06 Confirm existing saved tabs and active index restore unchanged; startup does not replace a valid restored session.
- [ ] F2-07 Confirm blank/invalid restored tab URLs fall back to Google Search.
- [ ] F2-08 Confirm browser URL/domain navigation, tabs, session persistence, and WebView security behavior remain unchanged.
- [ ] F2-09 Verify the Google website renders and remains usable with keyboard open, narrow screen, landscape, large font scale, and TalkBack.

## Execution record

| Batch | Result | Device / OS / WebView | Evidence / defect IDs | Tester / date |
|---|---|---|---|---|
| A — UI/accessibility | Not run | — | — | — |
| B — Navigation/security | Not run | — | — | — |
| C — Tabs/session | Not run | — | — | — |
| D — Data/storage | Not run | — | — | — |
| E — RAIN integrations | Not run | — | — | — |
| F — Search Homepage (H-01 / 0.1.6) | Not run | — | — | — |
| F2 — Google Search Homepage (H-02 / 0.1.7) | Not run | — | — | — |

## Acceptance and release gate

- [ ] All required cases pass, or each failure has an approved disposition and focused re-check.
- [ ] No regression in existing security boundaries or data-retention rules.
- [ ] All high-impact defects fixed and rechecked.
- [ ] Final verification report attached to project tracker.
- [ ] CEO explicitly authorizes any PR merge or Official APK/release action separately.

**Constraints:** This checklist does not authorize PR merge, Official APK creation/publication, keystore/signing changes, release workflow changes, or edits to `main`. Translate Page and Reading Mode remain deferred.


## Candidate CI revalidation note — 2026-11-30

Build #858 logs showed Android ActivityManager still listed UpdateGateActivity as resumed under PID 4592, while the immediate pidof sample returned empty. No RAIN fatal-exception or process-death event was found in the captured log. The smoke script now checks Android process table with ps -A -o PID,NAME as a fallback, without removing the 30-second stable-PID requirement. Keep Gate 2 unchecked until a new CI run passes on the exact latest candidate commit. All physical-device rows A–F remain Not run until the authorized 0.1.6 update is installed and identified.


## Latest candidate CI evidence — 2026-11-30

- Android Build #866 (run `46432454375`) passed on exact candidate SHA `f7d121474c07ff0c401b7df4bbf5f1edb7e9a5a5`, including lint, Debug APK build, Unit Tests, KVM, Android 16 instrumentation, and 30-second install/launch smoke verification.
- This CI result applies only to that exact SHA. A new exact-head CI run is required after this checklist/tracker synchronization commit.
- Device acceptance remains Not run. Gates 3–5 remain incomplete until an authorized update is prepared, installed over the existing app, and the installed build/device details are recorded.


## Exact-head automated verification — 2026-11-30

- Android Build #868 (run `46434442287`) completed with `success` on exact candidate SHA `3599d437afcc4aa6afcb0f16f42232f07730371f`.
- All workflow steps passed, including lint and Debug APK build, Unit Tests, KVM, Android 16 instrumentation, and install/launch smoke verification.
- Gate 2 is satisfied for that SHA. This documentation update itself creates a new candidate commit and therefore requires a fresh exact-head CI run before Gate 2 can be considered satisfied for the updated head.
- Gates 3–5 and all physical-device batches A–F remain pending until the authorized update is prepared and installed over the existing app.


### Batch E — Player and Playback Takeover acceptance extension (target 0.1.7)

- [ ] E17 Supported HTML5 MP4/WebM play events are detected once, including dynamically inserted/replaced video elements on the active page.
- [ ] E18 The download-choice popup appears for supported sources; choosing either Download or Do not download starts the same RAIN Player.
- [ ] E19 Website playback pauses during handoff; confirm there is no duplicate audio/video and the correct website element is hidden only after successful handoff.
- [ ] E20 Close RAIN Player; verify the original website element is restored and resumes only according to the approved close behavior.
- [ ] E21 Verify public MP4 and WebM sources play in RAIN Player without requiring the user to authorize a download.
- [ ] E22 Verify supported HLS VOD plays in RAIN Player; test Auto and only the actual available quality/audio/subtitle tracks. Record unsupported codec/encryption behavior.
- [ ] E23 Verify unsupported Blob/MediaStream, cross-origin iframe, DASH, DRM, tokenized or protected sources fail honestly and leave website playback recoverable; no bypass or credential forwarding.
- [ ] E24 Verify Player overlay controls in portrait/landscape: play/pause, timeline, time labels, auto-hide, touch targets, Thai/English, large font and TalkBack.
- [ ] E25 Verify double-tap seek, long-press 2x, brightness/volume swipes, speed, track selection, Fit/Crop, mute, fullscreen and PiP.
- [ ] E26 Verify buffering, playback errors, retry, resume position, tab switch/navigation/close lifecycle and no leaked Surface/player instance.
- [ ] E27 Confirm Online and Offline use the same Player UI/engine contract; Offline FLAG_SECURE, managed-path validation, playback-position persistence and library behavior remain intact.
- [ ] E28 Confirm download behavior is unchanged: explicit confirmation, no duplicate transfer, background behavior, retry/storage policy, retention and Like/Unlike.

**Player acceptance reference:** [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md). These cases are part of the consolidated Phase 6 pass and must not start until the authorized update is installed and its version recorded.


- [ ] E29 Verify source candidates are read only from the active document's PerformanceResourceTiming list; inaccessible cross-origin iframe resources are not attributed to the main-frame video.
- [ ] E30 Verify HLS live and VOD playback where supported; confirm AES-128 identity works when source supports it, and DRM/session keys, SAMPLE-AES, tokenized/private URLs, Low-Latency/delta playlists fail safely.

### Batch E — Complete Offline Save / background completion acceptance extension (target 0.1.7)

- [ ] E31 Accept Save Offline for a finite MP4/WebM, watch only a short portion, close RAIN Player and the originating tab, then verify the task continues independently and completes the full source.
- [ ] E32 Accept Save Offline for a finite HLS VOD, watch only a short portion, leave the page/app normally, and verify all required segments are acquired and the final offline item plays from beginning to end.
- [ ] E33 Verify HLS Master playlist handling: selected/appropriate video rendition and supported alternate audio/subtitle renditions are captured completely; no partial rendition is marked Offline-ready.
- [ ] E34 Verify closing Player, closing tab, navigation, Activity recreation, and ordinary app process lifecycle changes do not cancel an accepted save task; verify task progress/state is reconciled on next launch.
- [ ] E35 Verify reboot follows the existing rule: no silent auto-resume; pending task is shown and explicit Resume is offered after RAIN is opened.
- [ ] E36 Verify Force Stop, network loss, source URL expiry, insufficient storage and OEM background restrictions produce truthful states, preserve recoverable partial data where safe, and never falsely mark a task complete.
- [ ] E37 Verify HLS Live capture stores the available window from accepted start until user stop or stream end, finalizes it, and does not claim pre-capture history.
- [ ] E38 Verify Offline-ready is set only after full-source/segment integrity checks and successful playback in the shared Offline Player.
- [ ] E39 Verify choosing Not now / Do not Save Offline still starts RAIN Player for supported sources and does not enqueue a capture task.
- [ ] E40 Verify user-facing prompt and status use Save Offline / เก็บไว้ดูออฟไลน์ language, while generic file downloads remain a separate feature.
- [ ] E41 Verify the shared Player timeline shows **red played progress** and **gray actual buffered-ahead progress**; both positions match the real PlayerEngine/Media3 state and do not use estimated values.
- [ ] E42 Press Pause on supported progressive MP4/WebM and HLS samples; verify red stops while gray continues to advance only when the source/network and bounded Player load-control policy permit, then stops accurately at the buffer target/source limit. Confirm no unbounded RAM buffering or fake progress.
- [ ] E43 Verify Buffer (gray) and Save Offline task progress/readiness are distinct. A fully gray timeline must not mark the item Offline-ready. Accept Save Offline on Wi-Fi, leave RAIN normally, then after full validation verify the video opens and plays offline without Wi-Fi; separately verify incomplete/failed tasks are not presented as ready.
- [ ] E44 Verify Blob/MediaStream and inaccessible cross-origin iframe sources are not incorrectly attributed to unrelated page-wide network requests. RAIN must leave unsupported website playback recoverable and must not claim native takeover.
- [ ] E45 Verify supported HLS redirects follow no more than five safe hops, reject HTTPS-to-HTTP downgrade and tokenized/private destinations, and retain DNS/connected-socket screening for each redirect target.
- [ ] E46 Verify Live playback shows the correct live state; seeking is enabled only when Media3 reports a seekable DVR window, and live/DVR positions are not persisted/restored as ordinary finite VOD resume positions.
- [ ] E47 During a pending takeover, switch away from or close the source tab; verify cleanup removes the pending handoff and resumes the website video when required, without leaving two players playing.
- [ ] E48 For HLS Master sources with alternate audio/subtitle renditions, verify Online Player lists only source/engine-reported tracks. If Offline capture cannot package all required renditions, the app must state the limitation and must not mark a video-only result READY as full Offline parity.
- [ ] E49 (Historical wording superseded by HLS Live package implementation) Verify Online playback remains available when supported; after explicit consent, Live capture includes only post-consent segments and finalizes a valid package on Stop/end. Verify unsupported or incomplete capture never becomes Offline-ready. See HLS-L01–L08.
- [ ] E46 Verify direct MP4/WebM redirects reject tokenized/signed query parameters on every hop, including encoded aliases and custom token/signature suffixes, before handing the final URL to RAIN Player or Android DownloadManager.

**Offline Save acceptance reference:** [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md) Section 11 and [RAIN_OFFLINE_VIDEO_PLAN.md](RAIN_OFFLINE_VIDEO_PLAN.md) Section 16. These cases remain part of the consolidated Phase 6 pass and must not start until the authorized update is installed and its version recorded.



**Player timeline acceptance reference:** [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md) VP-AC-32 through VP-AC-37 and [RAIN_OFFLINE_VIDEO_PLAN.md](RAIN_OFFLINE_VIDEO_PLAN.md) Section 17. These cases are part of the consolidated Phase 6 pass and must not start until the authorized update is installed and its version recorded.


### Batch E — Per-source ad-to-movie handoff acceptance extension (target 0.1.7)

- [ ] E50 Open a supported movie page with a pre-roll advertisement where the website reuses the same HTMLVideoElement but changes its media source URL for the movie. Verify RAIN offers one Save Offline choice for the ad source and a separate new choice when the actual movie source begins. Confirm the movie prompt appears even though the element ID is unchanged.
- [ ] E51 Verify duplicate play, playing, and loadedmetadata events, Pause/Play on the same source, and geometry polling do not show duplicate prompts. Change source while validation is pending and confirm the stale source is not offered; only the currently active source may be handed off.
- [ ] E52 If the site uses an unchanged opaque Blob/MediaSource URL while replacing internal buffered content, verify RAIN does not guess that the movie is a new source or claim a successful handoff; unsupported source behavior remains recoverable on the website player.

**Reference:** VP-AC-38 in RAIN_VIDEO_PLAYER_SPEC.md and OV-33 in RAIN_OFFLINE_VIDEO_PLAN.md. These are Phase 6 cases and must not start until an authorized 0.1.7 update is installed and its version recorded.


### Batch E — CEO-approved fullscreen Player behavior and persistent prompt (target 0.1.7)

The following cases supersede earlier E17/E18 wording where those cases imply inline takeover or a prompt before fullscreen.

- [ ] E53 Play supported and unsupported videos inline in a webpage. Confirm website playback remains active and no RAIN takeover or Save Offline prompt appears.
- [ ] E54 Enter website fullscreen. Confirm the website video continues playing and no prompt appears before five seconds.
- [ ] E55 Exit fullscreen before five seconds. Confirm the pending prompt is canceled and no delayed prompt appears.
- [ ] E56 Remain fullscreen for five seconds. Confirm exactly one Save Offline prompt appears for the active video, including advertisement videos.
- [ ] E57 While the prompt is visible, verify video playback continues behind it. Tap Back, tap outside, wait, pause/play, and rotate the device; confirm the prompt remains until Accept or Decline.
- [ ] E58 While the prompt is visible, change the active source on the same HTMLVideoElement (for example, advertisement to movie). Confirm the same dialog remains visible with no duplicate/stacked dialog, and the final choice applies to the latest observed source.
- [ ] E59 Choose Accept. Confirm the existing Save Offline eligibility/confirmation flow runs and supported playback transfers to the shared RAIN Player. Choose Decline in a separate run; confirm playback transfers without creating an Offline Save task.
- [ ] E60 Verify every fullscreen video uses the same behavior without ad/content classification. Unsupported/unsafe sources remain recoverable on the website player.
- [ ] E61 Verify RAIN Player primary controls are simple and readable; secondary speed, tracks, Fit/Crop, mute, and PiP actions are available under More and remain functional.
- [ ] E62 Verify Offline videos use the same shared RAIN Player in compact and fullscreen layouts, with no second player UI or engine.

**Reference:** RAIN_VIDEO_PLAYER_SPEC.md Section 14, VP-AC-39 through VP-AC-48. Run only after an authorized 0.1.7 update is installed and its version recorded.


## Exact-head automated verification update — 2026-12-01

- Android Build #1034 (run `46593455166`) passed on PR #83 implementation head `cc2acfe04a0c52aecea7c77f6498d51362043f18`.
- Lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload all passed.
- This is automated/emulator evidence only. All physical-device cases, including E53–E62, remain Not run until the authorized 0.1.7 update is installed and the installed version/build is recorded.


## HLS package physical-device acceptance additions — approved 2026-12-01

Run only after the authorized 0.1.7 update is installed and its version/build recorded.

- [ ] HLS-P01 VOD with multiple quality variants opens offline; every offered quality is local and playable.
- [ ] HLS-P02 Alternate audio renditions are selectable offline and remain synchronized.
- [ ] HLS-P03 Subtitle renditions are selectable offline; missing/unsupported subtitle formats are not falsely offered.
- [ ] HLS-P04 Airplane mode confirms the package has no network dependency.
- [ ] HLS-P05 Interrupt VOD package capture at several points; recovery validates existing chunks and never marks an incomplete package READY.
- [ ] HLS-L01 Accept Live capture and verify only segments observed after acceptance are included.
- [ ] HLS-L02 Overlapping live playlist windows do not duplicate segments.
- [ ] HLS-L03 Stop capture finalizes a finite package that opens and seeks as supported.
- [ ] HLS-L04 Stream end finalizes safely; network loss/expired source reports a recoverable incomplete state.
- [ ] HLS-L05 Low storage, cancellation, app process death, and reboot do not produce a false READY package or damage existing videos.
- [ ] HLS-L06 DRM/SAMPLE-AES, LL-HLS unsupported constructs, protected/tokenized/authenticated sources remain blocked without bypass.
- [ ] HLS-L07 Live recovery rejects changed rendition sources, media-sequence regression/overflow and skipped windows without mixing segments or marking an incomplete package READY.
- [ ] HLS-L08 Interrupt package asset, playlist and capture-state writes; verify the previous committed file remains intact or the incomplete temporary file is safely discarded during recovery.
- [ ] HLS-P06 Malformed/empty/nested master playlists, dangling rendition groups, invalid rendition attributes and missing subtitle playlist URIs are rejected before READY.


## PR #83 / RAIN 0.1.7 latest gate status — 2026-12-01

- This checklist now targets PR #83 / branch `feature/youtube-like-player-takeover-0.1.7`, not the historical PR #77 / 0.1.6 candidate.
- Source and documentation are synchronized on the current PR #83 branch. Gate 2 remains unchecked until the latest exact-head Android Build is green; check PR #83 for live status.
- Gate 1 and Gate 2 are intentionally unchecked until final implementation/source review and exact-head CI pass. Gates 3–5 remain unchecked until an authorized 0.1.7 update is ready and installed.
- HLS-P06 and HLS-L07–L08 add physical checks for package graph validation, live sequence recovery and atomic commit/recovery behavior.
- No physical-device testing has been performed for PR #83. Run Phase 6 A–F and HLS-P01–P06/HLS-L01–L08 only after the authorized 0.1.7 update is installed over the existing app and its installed version/build is recorded.
- PR #83 remains Draft/open/unmerged. This checklist does not authorize merge, Official APK/Release, Keystore, Signing Certificate, application ID or Release workflow changes.


## Shared-player READY validation acceptance — target 0.1.7

- [ ] HLS-P07 A completed HLS package first appears as `PENDING_PLAYER_VALIDATION`, not READY, and is excluded from Like/retention READY-only actions.
- [ ] HLS-P08 Open the pending package from the library. Confirm the existing shared RAIN Player reaches Media3 `STATE_READY`; only then does the record become READY and its 7-day retention period begin (unless liked).
- [ ] HLS-P09 Force a media preparation failure or corrupt/missing package asset before preparation. Confirm the package is not promoted to READY and receives a recoverable corrupted/error state.
- [ ] HLS-P10 Close/recreate the app while a package is pending first-open validation. Confirm it remains pending until a successful shared-player prepare occurs; no background or transfer-completion shortcut marks it READY.

These checks are part of the consolidated physical-device Phase 6 pass and must run only after the authorized 0.1.7 update is installed over the existing app and its installed version/build is recorded.


## Documentation synchronization note — 2026-12-01

The HLS Live limitation in E49 is retained only as historical wording and is superseded by HLS-L01–L08. The shared-player READY gate is now implemented as PENDING_PLAYER_VALIDATION -> successful shared Media3 prepare -> repository revalidation -> READY. Exact-head CI must be rerun after this documentation update; all physical-device items remain Not run until the authorized update is installed.

## HLS recovery / package graph acceptance additions — 2026-12-01

Run these in the consolidated physical-device Phase 6 pass only after an authorized 0.1.7 update is installed and its version/build is recorded.

- [ ] HLS-L09 Interrupt Live capture after several committed segments, remove/corrupt one committed local segment in a controlled test build, then resume. Confirm RAIN refuses to skip the missing sequence or mark/finalize an incomplete package READY.
- [ ] HLS-L10 Corrupt/remove a committed initialization map or the persisted per-rendition capture baseline. Confirm recovery fails closed and does not guess a new baseline or mix unrelated media.
- [ ] HLS-P11 Add an unreferenced media asset or stale rendition folder to a controlled package fixture. Confirm package graph validation rejects it and the library does not promote the package to READY.

### Current GitHub gate snapshot

- Source review and implementation hardening were completed through source commit `6d632b5e3930fde86505478f601fb7a0a244a67f`; the strict recovery and reachability regression tests are included.
- Gate 1 can be considered complete after this tracker/spec/checklist synchronization is committed.
- Gate 2 remains unchecked until Android Build #1123 and a final exact-head Android Build after documentation synchronization pass on the current PR #83 head.
- Gates 3–5 and every physical-device test remain Not run. No 0.1.7 APK/Release, PR merge, signing or Release workflow change is authorized by this checklist.


### Build failure and source correction — 2026-12-01

- Build #1123 failed during Kotlin compilation on an out-of-scope `existingPlaylist` reference in HLS Live baseline validation.
- The source fix is commit `be728e758714d222fe13b9954ea7ff4e2ef9251a`; Build #1129 (run `46623953842`) was queued on that corrected source.
- Gate 2 remains unchecked until a passing Android Build completes on the exact final PR #83 head after this documentation synchronization.


## Gate 1 completion / final exact-head build — 2026-12-01

- Gate 1 is complete for GitHub implementation and documentation: integrated source review fixes are committed and all five project tracking/specification documents are synchronized.
- Build #1123's failed `existingPlaylist` scope reference was fixed in commit `be728e758714d222fe13b9954ea7ff4e2ef9251a`.
- Build #1133 (run `46624119433`) is the exact PR head before this Gate 1 status-only checklist update. A final Android Build must pass on the resulting latest PR head before Gate 2 is checked.
- Gate 2 remains unchecked. Gates 3–5 and all physical-device test rows remain Not run.

- [ ] HLS-L11 Start an accepted Live capture, close/stop RAIN long enough for the source to end and expose ENDLIST, then reopen and explicitly Resume. Confirm RAIN keeps the persisted Live capture mode, includes only segments after the original consent baseline, and never switches to full VOD history.

### Persisted Live-mode recovery source gate — 2026-12-01

- Source implementation now persists `mode=live` and checks it before current-source reclassification on service recovery.
- Regression test `persistedLiveCaptureIntentSurvivesServiceRecoveryAndCannotSwitchMode` is included.
- Android Build #1140 (run `46625474649`) was running on source head `50cf1feb3d30ade5fd8589f3b9a2a8bd2cc5c8bc`; final exact-head CI after this documentation update remains required.
- HLS-L11 and all other device tests remain Not run until the authorized 0.1.7 update is installed and its version/build recorded.

### Fullscreen source timer restart — target 0.1.7

- [ ] E63 During website fullscreen, change the active source before the five-second prompt timer expires. Confirm the previous timer is canceled and the new source receives a full five-second interval; no early or duplicate prompt appears. Exit fullscreen before the new interval expires and confirm the prompt is canceled.

**Reference:** RAIN_VIDEO_PLAYER_SPEC.md Section 19 / VP-AC-54. Run only after an authorized 0.1.7 update is installed and its installed version/build is recorded.

## Final PR #83 handoff correction — 2026-12-01

- Fixed the fullscreen source-session timer behavior in MainActivity.kt commit 7439d04766f5ce0ceb30558e494abba1fb622151.
- Set candidate app metadata to versionName 0.1.7 / versionCode 8 in commit 25cd01578d27ad5a267adb44a899bd7419165822.
- Updated README configuration and protected signing/security notes in commit b3329ad3bbbf49388342abad9a4947febc346185.
- Android Build #1144 (run 46625756364) was cancelled during lint/build and does not satisfy Gate 2. Keep Gate 2 unchecked until a new Android Build passes on the exact final PR #83 head.
- Gate 1 is complete after implementation and documentation synchronization. Gates 3–5 and all physical-device acceptance cases remain Not run until the authorized 0.1.7 update is prepared, installed over the existing app, and its installed version/build are recorded.
- PR #83 remains Draft/open/unmerged. No PR merge, Official APK/GitHub Release, signing identity or Release workflow change is authorized.

## Final PR #83 exact-head verification — 2026-12-01

This status supersedes earlier statements in this checklist that Gate 2 was waiting for Build #1123, #1129, #1133, #1140, #1144, #1159 or #1160. Those runs are historical snapshots; the following result is the current exact-head evidence.

- Candidate branch: feature/youtube-like-player-takeover-0.1.7.
- Exact source head: 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- Android Build #1161 (run 46628478957), latest rerun job 142578135728: completed / success. Every job step passed, including JDK/SDK setup, Robolectric runtime preparation, lint + debug APK build, unit tests, KVM verification, Android 16 instrumentation, install/launch smoke and diagnostics upload.
- The initial Build #1161 attempt failed during Maven Central dependency resolution with HTTP 429 for Robolectric nativeruntime-dist-compat:1.0.18; the rerun passed. This is not an outstanding source/build failure.
- Gate 1 — implementation/source review: complete. Gate 2 — exact-head automated verification: passed.
- Gates 3–5 and all physical-device cases remain Not run. The CI emulator smoke test does not replace the required real-device update/install and Phase 6 acceptance.
- No PR #83 merge, Official APK/GitHub Release, signing identity change or Release workflow change is authorized.

### Offline Player lifecycle acceptance — target 0.1.7

- [ ] E64 / VP-AC-55: Start opening an offline asset while package/file validation is still pending. Confirm the Player starts exactly once and only after VideoPlayerActivity reaches onResume.
- [ ] In a separate run, finish/destroy the Player Activity before validation completes. Confirm the pending start is discarded and no Player UI is created after destruction.
- [ ] Confirm the existing shared Player and HLS PENDING_PLAYER_VALIDATION → READY behavior remain intact.

Reference: RAIN_VIDEO_PLAYER_SPEC.md Section 21 / VP-AC-55. Run only after an authorized 0.1.7 update is installed and its installed version/build is recorded.

### Gate snapshot after exact-head CI

- [x] Gate 1 — approved source implementation and source-level review.
- [x] Gate 2 — Android Build #1161 passed on exact source head 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- [ ] Gates 3–5 — consolidated physical-device acceptance after update installation.
- [ ] Phase 6 A–F, E63/E64, HLS-P01–P12 and HLS-L01–L11 — not run; retain until real-device evidence is recorded.


## Current post-PR #87 acceptance additions — 2026-12-02

This section supersedes the old PR #83 Draft/open branch label at the top of this checklist. Earlier exact-head snapshots remain historical. The integrated source is now main at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`; PR #87 exact-head Android Build #1294 passed. The documentation candidate's preceding head `72513aa6ef092637dda0892f1ce1748d3dd9499f` also passed Android Build #1305. None of these CI results is physical-device evidence.

### Additional Batch E — PR #87 Player and media compatibility

- [ ] E65 Online fullscreen takeover when the source bridge message is already known: confirm immediate handoff to the shared RAIN Player without a five-second delay or Save Offline prompt.
- [ ] E66 Online fullscreen takeover when fullscreen occurs before the source bridge message: confirm the later valid source triggers one immediate handoff, with no duplicate Player or overlapping website audio/video.
- [ ] E67 Unsupported, protected, invalid or unresolvable sources remain in the website player with a truthful recoverable state; confirm no DRM/authentication/token/paywall/security bypass.
- [ ] E68 Horizontal swipe seeks only on seekable non-live media; vertical brightness/volume gestures and double-tap seeking remain correct; cancellation/vertical movement does not cause an unintended seek.
- [ ] E69 Open a local video using the Android document picker. Confirm the shared RAIN Player plays the granted `content://` source, no broad storage permission is requested, and cancel/provider failure is recoverable.
- [ ] E70 Test representative AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD audio tracks inside supported containers. Record sample provenance/hash, codec, profile, selected decoder and result; platform decoders remain preferred. Do not infer universal support from one passing sample.
- [ ] E71 Record native library load and ABI behavior on the target device, APK size, 16 KB page alignment evidence, long-playback stability, CPU/memory/battery/thermal behavior and any native crash.
- [ ] E72 Confirm Settings → Open-source licenses opens the full selectable license/notice text. This is a UI check only and does not establish LGPL compliance or codec-patent clearance.

### Current physical-device gate status

- Gate 1 — approved source implementation/review: complete for the integrated PR #87 source scope.
- Gate 2 — automated verification: passed for PR #87 exact head by Build #1294 and for the preceding PR #88 documentation head by Build #1305. Re-run on the new PR #88 documentation head before review.
- Gate 3 — authorized newer update candidate: **Not ready**. Current main metadata is still 0.1.7/versionCode 8; a newer version/build requires separate approval and the established signing process.
- Gate 4 — install over existing app: **Not run**. Never uninstall or clear data.
- Gate 5 — record installed build: **Not run**.
- Batches A–F, E63/E64, HLS-P01–P12 and HLS-L01–L11 remain **Not run** until Gates 3–5 are complete.

### Existing reported browser regressions retained for focused acceptance

- B05: exercise popup/new-window and ad-skip flows; blocked destinations must not replace the last committed page URL or session snapshot.
- C03/C04: close the unwanted tabs, restart/restore the app, and confirm only the exact still-open tab snapshot returns. Explicitly verify the reported repeated/reappearing tab behavior.
- These are not marked fixed solely from source review; record actual device evidence and defects if observed.


## Additional Batch G — RAIN Player eight-method detection acceptance (post-update only)

Run these cases only after the authorized update is installed over the existing app and the installed version/build is recorded. Do not use a device test as a prerequisite for finishing GitHub source work.

- [ ] E73 / PIPE-01, 14: Play an ordinary public HTML5 MP4/WebM source. Confirm exact active-element attribution, one native handoff, visible first-frame evidence, website pause, and no second audible player. Repeat with a dynamically inserted video and a changed src.
- [ ] E74 / PIPE-02: Play public HLS VOD and supported live HLS. Confirm manifest/variant/rendition validation, Media3 playback evidence, and correct fallback for invalid, tokenized, unsupported-codec or DRM-protected playlists.
- [ ] E75 / PIPE-03: Load unrelated images/scripts/fonts and a video request on the same page. Confirm only the exact URL reported by the active video element and present in the bounded network observation registry can be handed off; no filename/timing guesses.
- [ ] E76 / PIPE-04: Use same-origin HTTPS media that requires a Referer fallback. Confirm only the origin-root Referer is sent by method 4 after methods 1–3 fail. Confirm path/query/credentials are stripped, cross-origin redirects drop Referer, and Cookie/Authorization/token headers are never sent.
- [ ] E77 / PIPE-05: Exercise external-player consent. Cancel, back out or test with no compatible app and confirm the pipeline resumes at method 6. Select an external app in a separate run; confirm website playback pauses, the in-app pipeline suspends, return to RAIN revalidates the session, and external playback is never counted as RAIN Player success.
- [ ] E78 / PIPE-06: Play a supported video in a same-origin iframe and confirm exact-source handoff. Repeat with a cross-origin iframe and confirm no DOM/source access, no bridge-policy weakening and recoverable website playback.
- [ ] E79 / PIPE-07: Use separate Video.js, JW Player, hls.js and Shaka fixtures. Confirm only the active video element's public API source is accepted; ambiguous JW source lists, unknown frameworks, DASH and DRM remain unsupported without guessing.
- [ ] E80 / PIPE-08: Test a Blob created from an exact fetch().blob() response and an XHR responseType="blob" response. Confirm the original public URL is used only while the exact object-URL association exists; after revoke, source mapping is removed. Test opaque Blob and MSE-only sources and confirm no buffer extraction/reconstruction.
- [ ] E81 / PIPE-09: Force methods 1–8 to return no match in sequence. Confirm strict order, one attempt at a time, method-specific timeout/fall-through, no duplicate same-source handoff, and immediate stop after first actual Media3 playback evidence.
- [ ] E82 / PIPE-10: Change source, switch tabs, navigate, exit fullscreen and close the tab while validation/player startup is pending. Confirm old callbacks are ignored, pending requests/players are released, and website playback is restored only for the same still-active source/session.
- [ ] E83 / PIPE-11: Force native playback failure at each supported method. Confirm no simultaneous audio/video, website restoration, truthful diagnostics, and no retry of a security-rejected source through another method.
- [ ] E84 / PIPE-05: Use a public video source whose container/codec is not supported by Media3 but whose URL/redirect chain is publicly accessible. Confirm method 5 offers it only after consent, launches the chosen external handler, sends no page-derived headers, and does not report native success.
- [ ] E85 / PIPE-05/07: Test external-source preflight with a tokenized URL, a private/reserved DNS destination, and a redirect to a private/reserved destination. Confirm each is blocked before the chooser and the rejected source is not retried through another method.
- [ ] E86 / PIPE-05: Test an HLS manifest URL and an extensionless URL whose response is an HLS playlist. Confirm method 5 does not offer either to external apps while the HLS resource graph remains outside the approved external-handoff validator; native method 2 remains the only HLS path.
- [ ] E87 / PIPE-04/13: Test same-origin iframe media with an origin-root Referer requirement. Confirm the safe origin-only header may be used, while a cross-origin iframe receives no page-derived Referer; canceling its external session and changing tabs must not resume a stale session.

**Evidence record:** attach fixture/site, method, source category (never full signed URL), device/API level, app build, observed result, log reason code and pass/fail. Record external-app availability and Media3 decoder/first-frame evidence. Never include cookies, authorization headers, tokenized URLs or personal page data in the evidence.

**Gate:** all E73–E87 remain Not run until the authorized update is installed. This is separate from PR #93 GitHub source completion and CI.


## Current pre-update status — 2026-12-04

- PR #93 is merged; Android Build #1419 and Signed Release Verification #34 passed on exact main merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57`.
- The owner confirmed RAIN Browser 0.1.8 / versionCode 9 is installed. The signed artifact from run #34 is also 0.1.8 / code 9 and is not a higher-version update.
- Next candidate target is planned as 0.1.9 / versionCode 10. Do not change version metadata or prepare the signed candidate until the pre-update source audit and all GitHub-only work are complete.
- Website acceptance for all seven selected sites and every physical-device batch remain Not run. They start only after the single higher-version candidate is installed and its build/version recorded.
- See [RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md](RAIN_BROWSER_PRE_UPDATE_READINESS_2026-12-04.md) for the ordered pre-update gate and remaining work.


## Candidate signing/version gate — 2026-12-04

The current `.github/workflows/android-release.yml` hardcodes versionName `0.1.8` / versionCode `9` in both APK verification and release-asset preparation. A 0.1.9 / code 10 candidate cannot pass this signed workflow unless the existing workflow changes. Since the owner rule prohibits Release workflow changes, keep Gate 3 unchecked. A local Termux signing route or separate candidate workflow alone does not prevent the existing main-push workflow from failing on a version bump. The only route to merge 0.1.9 / code 10 and keep main CI green is explicit owner approval for a version-only update to the expected version/asset literals while preserving the existing workflow structure. Otherwise, do not change version metadata.
