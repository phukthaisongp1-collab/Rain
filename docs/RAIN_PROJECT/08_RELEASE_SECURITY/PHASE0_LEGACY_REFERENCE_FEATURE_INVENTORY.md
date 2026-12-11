# Legacy Reference and Feature Inventory — RAIN Browser

**Audit date:** 2026-12-08  
**Reference baseline:** current `main` source tree at `02e6596723cec1b04860e13c5f379bfb95915a46`  
**Purpose:** read-only discovery for Greenfield requirements; legacy implementation is not the new system's code foundation.

## 1. Legacy project identity

| Item | Source-observed value |
|---|---|
| Android application ID | `com.rain.browser` |
| Gradle namespace | `com.rain.browser` |
| versionName | `0.1.9` |
| versionCode | `10` |
| minSdk | `36` |
| targetSdk | `36` |
| compileSdk | `36` |
| UI layout baseline | Android Views/XML files are present |
| Main Gradle module | `:app` |
| Browser engine | Android WebView APIs |
| Media playback | Media3 APIs and FFmpeg decoder dependency |

These are static configuration facts from the current source. They are not a confirmation of the version installed on a physical device.

## 2. Feature inventory from tracked source

| Legacy area | Source evidence | Initial capability inventory | Runtime parity still needed |
|---|---|---|---|
| Browser | `browser/`, `MainActivity.kt`, `TabManager.kt` | WebView navigation, URL resolution, tabs, navigation guards, security policies, desktop mode | Tab lifecycle, redirects, popup attempts, downloads, WebView compatibility |
| Bookmarks | `BookmarkRepository.kt` | Add/search/update/delete, folders | Import/export, ordering, edge cases |
| History | `HistoryRepository.kt` | Record/search/delete/clear, retention | Redirect handling, private-mode exclusion, retention behavior |
| Tab session | `TabSessionRepository.kt` | Persist/restore normal tabs and active index | Restore failure, invalid payload, WebView state continuity |
| Tab groups | `TabGroupRepository.kt` | Create/rename/delete/prune groups | Membership consistency and restore behavior |
| Recently closed | `RecentlyClosedRepository.kt` | Restore list, age/size pruning | Exact close semantics and tab restoration |
| Resume | `ResumeRepository.kt` | Persist media/page resume positions | Correct identity and playback continuity |
| Download | `downloads/`, `DownloadRepository.kt` | Android DownloadManager integration and app-managed media transfers | Pause/resume, process death, auth boundaries, partial/corrupt files |
| Offline video | `VideoRepository.kt`, `HlsDownloadService.kt` | Persist video metadata and HLS transfer/package state | Storage exhaustion, interrupted transfer, package validation, playback compatibility |
| Player | `player/`, `VideoPlayerActivity.kt` | Media3 player engine, FFmpeg dependency, video detection pipeline | Codec/container compatibility, tracks, seeking, lifecycle, failure recovery |
| Saved Pages | `SavedPageRepository.kt`, `SavedPageViewerActivity.kt` | MHT archive storage and local content access | Asset completeness, corrupted archive, migration |
| Private browsing | `privacy/PrivateBrowsingActivity.kt` | Dedicated process/WebView data suffix, clear-on-close flow | Cookie/cache/service-worker cleanup on actual WebView provider |
| Settings | `SettingsRepository.kt` | Language, search engine, display mode, history retention, gambling-site blocking | UI coverage and backward compatibility |
| App update gate | `update/UpdateGateActivity.kt` | Update-gate activity exists in legacy source | Update flow is not automatically part of new MVP; owner approval/spec required |

The list describes code areas found in the repository, not a claim that every behavior is complete, reliable or accepted. Translate and TTS implementation was not identified in the inspected source tree and remain Post-MVP under the Master Plan.

## 3. Manifest permission baseline

The current manifest declares:
- INTERNET
- REQUEST_INSTALL_PACKAGES
- CAMERA
- RECORD_AUDIO
- ACCESS_FINE_LOCATION
- ACCESS_COARSE_LOCATION
- POST_NOTIFICATIONS
- RECEIVE_BOOT_COMPLETED
- FOREGROUND_SERVICE
- FOREGROUND_SERVICE_DATA_SYNC

It also declares optional camera and microphone hardware features. The application declares a data-sync foreground service for HLS downloads.

This list is a legacy baseline only. It does not authorize carrying every permission into the Greenfield application. Each permission must be justified against approved MVP behavior, Android target SDK requirements and the Privacy & Permission Specification.

## 4. Security and behavior evidence to preserve as requirements, not code

The current source includes:
- WebView navigation and origin policies.
- Safe Browsing handling and SSL error cancellation.
- Restrictions on file/content access and mixed content via a central browser security policy.
- Web message origin validation.
- Private browsing separation from normal app persistence.
- Media download authorization and managed-path checks.
- SHA-256 and container validation for selected media flows.

These are candidates for requirement-level review and regression scenarios. Their implementation must not be copied into the new architecture without a new approved Module Specification and security review.

## 5. Feature parity and edge-case inventory still required

Phase 0/1 must expand the static inventory into user-visible workflows and edge cases, including:
- First launch, home/search, URL navigation, redirects and unsupported schemes.
- Multiple tabs, tab restoration, groups, recently closed tabs and process recreation.
- Bookmark folders and browsing history retention/clearing.
- Private browsing isolation and cleanup.
- DownloadManager and app-managed downloads, interrupted/failed downloads and storage exhaustion.
- HLS packages, direct media files, corrupt files and playback validation.
- Player lifecycle, background/foreground transitions, audio focus, tracks, seeking and resume.
- Saved Page archive creation, opening, missing assets and deletion.
- Settings persistence and migration.
- Update gate, package identity, version and signature checks as a release-compatibility concern, not an assumed MVP feature.

Each behavior needs evidence and an explicit disposition: **Preserve**, **Redesign**, **Replace**, **Defer** or **Drop**. The disposition must be approved before it becomes a Greenfield requirement.
