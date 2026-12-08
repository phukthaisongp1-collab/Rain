# Initial Legacy Data Inventory — RAIN Browser 0.1.9

**Audit date:** 2026-12-08  
**Source:** Static inspection of the current `main` branch source/configuration  
**Status:** Initial inventory only — not a device dump, not a migration decision and not permission to access or modify private user data.

## 1. Known application database

The inspected `Storage.kt` defines an Android `SQLiteOpenHelper` database:

- Database filename: `rain_browser.db`
- Schema version: `9`
- Default Android SQLite location: application-private databases directory
- Current upgrade code adds schema objects incrementally for versions 2 through 9 and contains an explicit comment that schema migrations must be additive and must not drop existing user data.

Known tables:

| Table | Data represented | Evidence / notes |
|---|---|---|
| `bookmarks` | Bookmark ID, URL, title, folder, creation time | `BookmarkRepository` |
| `bookmark_folders` | Named bookmark folders | `BookmarkRepository` |
| `history` | Visited URL, title, visit timestamp | `HistoryRepository`; capped at 5,000 entries |
| `resume` | URL, title, playback/resume position, update time | `ResumeRepository`; capped at 10 entries and expires after 30 days |
| `settings` | Language, search engine, display mode, history retention, gambling-site blocking | `SettingsRepository` |
| `videos` | Video metadata, download state, path, checksum, playback position and related fields | `VideoRepository` |
| `saved_pages` | Saved-page metadata | `SavedPageRepository` |
| `recently_closed` | Recently closed normal tabs | `RecentlyClosedRepository`; capped at 10 and expires after 30 days |
| `tab_session` | Serialized restorable normal-tab session | `TabSessionRepository` |
| `dismissed_downloads` | DownloadManager IDs hidden from the app list | `DownloadRepository` |
| `tab_groups` | Tab group names and creation time | `TabGroupRepository` |

The presence of a table in source does not prove that a particular user's database contains rows in it. Actual row counts, database integrity and schema version on the user's phone remain unverified.

## 2. Files and media

| Category | Source-observed location / owner | Initial migration concern |
|---|---|---|
| Saved Page archives | `filesDir/saved_pages/<uuid>.mht` | Metadata in `saved_pages`; archive and metadata must be reconciled together |
| RAIN-managed video files | App-specific external Movies directory, subfolder `RAIN` | File paths are persisted in `videos`; preserve package/file structure and validate paths |
| HLS packages | Under the managed RAIN video directory, package directories named `rain-hls-<recordId>` | A package can contain multiple files and needs atomic/integrity-aware handling |
| Legacy direct video files | Managed directory, name pattern `rain-video-<recordId>.mp4` is referenced by the download service | Must not assume every legacy record has this file |
| Standard downloads | Android `DownloadManager` provider queried by `DownloadRepository` | Records and file ownership are not solely inside RAIN's SQLite database; URI/path access must be verified |
| App-managed database | `rain_browser.db` | Need database backup/integrity/schema-version verification before any migration |

The code references `getExternalFilesDir(Environment.DIRECTORY_MOVIES)` and a child directory named `RAIN` for managed video storage. The actual absolute path varies by device and Android storage implementation.

## 3. Browser cookies, sessions and web storage

- Normal browsing uses Android WebView's standard application data directory through the default WebView provider configuration.
- The inspected app code does not store cookies in the RAIN SQLite tables.
- WebView may maintain cookies, DOM storage, cache and other provider-managed browsing state outside the app's own SQLite database.
- Private browsing runs in a dedicated `:private` process and calls `WebView.setDataDirectorySuffix("rain_private")` before WebView use.
- Private browsing code attempts to clear cookies and WebStorage when closing the private session. A fallback path explicitly notes that Service Worker data removal cannot be guaranteed on older providers.

Migration decisions for normal WebView cookies/session state must be made separately from app database migration. Do not copy private-session state into normal browsing data.

## 4. Settings and preferences

The inspected `SettingsRepository` stores the following values in the SQLite `settings` table:
- Language
- Search engine
- Default display mode
- Automatic history-clear retention days
- Gambling-site blocking

No SharedPreferences implementation was identified in the inspected persistence files. This is **not proof that SharedPreferences are absent from the entire repository or installed app**; a complete source/configuration scan and device-side inventory remain pending.

## 5. Private Folder distinction

The inspected source tree contains `PrivateBrowsingActivity`, a private WebView browsing mode with a separate process/data-directory suffix. It does not establish the existence of a separate encrypted Private Folder or file vault.

The Master Plan's “Private Folder” item remains **Unverified / Needs owner clarification or further legacy inspection**. Do not treat Private Browsing as equivalent to a private file vault.

## 6. Backup and protection observations

The current Android manifest sets `android:allowBackup="false"`. This is a source-level configuration observation; it does not replace a device-side backup/recovery assessment.

No decision has been made about:
- Reusing the existing database schema.
- One-time migration to a new schema.
- Reset/deprecation of any category.
- One-shot versus lazy migration.
- Backup format, encryption, retention or recovery behavior.
- Whether cookies/session state should be retained.
- Whether any data category can be intentionally reset.

All such decisions require the Phase 1 Data Strategy and CEO approval.

## 7. Required next inventory evidence

Before designing migration, collect (without modifying user data):
1. Actual installed app package/version/versionCode and APK provenance.
2. Database file existence, schema version, integrity result and per-table row counts.
3. Saved Page archive count, total size and metadata/file consistency.
4. RAIN-managed video file/package count, total size and record/path consistency.
5. DownloadManager record count and availability of referenced files.
6. Settings keys present, without exposing sensitive values.
7. Normal WebView cookie/session and web-storage retention requirements.
8. Private browsing data isolation and cleanup behavior.
9. Whether a distinct Private Folder exists.
10. Any SharedPreferences, DataStore, files, caches or other persistent stores not identified by this static audit.

Do not upload cookies, authorization tokens, passwords, private browsing contents or other sensitive user data into repository reports.
