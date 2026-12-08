# RES-03D — Download Engine Static Research Report

**Date:** 2026-12-06  
**Project:** RAIN Browser — Phase 1 Reference Research  
**Reference app:** All Video Downloader & Player  
**Status:** `COMPLETE — STATIC ANALYSIS` (owner acceptance pending)  
**Scope:** Decompiled source, manifest, resources and APK static evidence only.

> This report consolidates six interim checkpoints. It does not claim runtime/device verification. Residual unknowns are retained explicitly. No RAIN application source, APK, signing material, release workflow or proprietary reference-app source/assets are included here.

## 1. Executive summary

The reference app's download path is traceable at static-analysis level from WebView/DownloadListener media discovery through candidate metadata, size probing, task creation, service binding, network transfer, file persistence, state tracking and restart recovery.

The transfer engine is a FileDownloader-structured implementation using the `com.liulishuo` model/service interfaces, with app-specific classes in `defpackage`. The app also implements HLS playlist parsing and segment transfer, followed by an FFmpegKit conversion/remux step in at least one observed completion path.

The static evidence establishes a default network-thread count of three and a separate three-thread task-launch executor. These are distinct controls; they must not be conflated into a single proven user-visible simultaneous-download limit.

DASH support was not established. The available DEX inspection found MIME/extension classification and reflection-related class-name strings, but no confirmed MPD parser or DASH download path. This is a high-confidence negative static finding, not an absolute proof of runtime impossibility.

## 2. Evidence classification and method

- **Confirmed Fact:** directly supported by the cited decompiled source, manifest, resources or APK contents described below.
- **Inference:** interpretation supported by multiple observations but not fully established.
- **Unknown:** not established by static evidence or requires runtime verification.
- Line references refer to the decompiled research archive and may shift if a different source-tree variant is used. The archive audit found 19 differing file pairs between Decompiled and Browser-Report; relevant files should be checked against the selected tree before quoting exact lines.

No DRM, paywall, authentication or access-control bypass was investigated. Obfuscated string values and FFmpeg command strings were not decoded.

## 3. Confirmed facts

### 3.1 Application and engine structure

| ID | Finding | Evidence |
|---|---|---|
| F1 | Target package is `videoplayer.videodownloader.downloader`; 74 Java files are in its package path. | Decompiled source package tree; manifest package declaration |
| F2 | Those 74 package files contain no direct `com.liulishuo.filedownloader` references. | Package-scoped search |
| F3 | Significant app logic is in R8-obfuscated `defpackage` classes. | Activity imports and call paths into `defpackage` |
| F4 | Manifest declares FileDownloader shared/separate process services and `DownloadTransferService`. | AndroidManifest.xml around lines 1269–1276 |
| F5 | Decompiled library contains `com/liulishuo/filedownloader/{message,model,services}`; app-side interfaces `tw2/rw2/ow2/s22` use FileDownloader model/header/snapshot types. | Decompiled library and interface imports |
| F6 | `mt5` uses SQLite and `FileDownloadModel`; `ot5` defines the engine database schema. | `mt5.java`, `ot5.java` |
| F7 | Engine path is represented by task builder `el1`, service/binder path `tw2/p89`, task runnable `lk1`, connection runnable `xk1`, and persistence `mt5`. | `el1.java`, `p89.java`, `lk1.java`, `xk1.java`, `mt5.java` |
| F8 | Engine DB is `filedownloader.db`, version 4. | `ot5.java`; `p89.java` case 27 |
| F9 | `k02` writes using `RandomAccessFile`, buffered output and seek positioning. | `k02.java` around line 134 |

### 3.2 Detection and metadata path

| ID | Finding | Evidence |
|---|---|---|
| F10 | `ht6` is a media/download candidate model carrying URL, page key, type, name, size, cookie, header fields and flags. | `ht6.java` |
| F11 | `c69.A(...)` builds `ht6`, reads cookies through `CookieManager.getCookie`, derives a filename using `URLUtil.guessFileName`, maps file type and forwards the candidate. | `c69.java` around lines 227–251 |
| F12 | WebView resource-request handling reads request headers and passes URL/header candidates through `to0.i0(...)`, then posts work through `z60`. | `BrowserActivity.java` around lines 355–367 |
| F13 | `z60` routes candidates through `c69` and skips known/duplicate keys. | `z60.java` |
| F14 | `c69` maintains an in-memory page-key-to-candidate-list map and de-duplicates candidates by URL. Unknown-size candidates trigger a background size probe. | `c69.java` around lines 661–751 |
| F15 | `l94` case 13 performs an HTTP-style metadata request, reads length/content-type headers and updates candidate size. | `l94.java` around lines 185–244 |
| F16 | `k41.d` dispatches an event and updates the SQLite metadata row through `si6` when the stored size is unknown. | `k41.java` around lines 61–76 |

### 3.3 Task creation and network transfer

| ID | Finding | Evidence |
|---|---|---|
| F17 | `p64.m(...)` is the app-level start path: it binds the engine service when needed, creates/configures `el1`, supplies path/name/known size and headers, then starts the task. | `p64.java` around lines 412–540 |
| F18 | `el1.h()` marks a task as starting and submits it to a fixed three-thread `LauncherTask` executor. Starting an already-running task is rejected/logged. | `el1.java` around lines 120–163; `u22.java`; `k9.java` |
| F19 | Service-side network pool is created by `y22` using `o22.a.d`; default network thread count is 3. `rp0.s(int)` can resize it from 1 to 12 while idle. | `o22.java`; `y22.java` case 18; `rp0.java` around lines 566–572 |
| F20 | Request builder copies permitted custom headers, adds `If-Match` when an ETag is present, constructs `Range: bytes=start-end` (open-ended when end is -1), and supplies a default User-Agent if missing. | `iu0.java` around lines 25–80 |
| F21 | Transfer path handles HTTP 206 partial responses and HTTP 416 retry/discard-range cases; it uses saved offsets and file pre-allocation/seek operations. | `lk1.java` around lines 373, 414, 475–532, 690 |
| F22 | Per-task and per-connection work is split across `lk1` and `xk1`; non-HLS ConnectionBlock pool is a cached-style executor with an unbounded maximum, distinct from the three-thread network pool. | `lk1.java` and `xk1.java` |
| F23 | Retry-related and connection/progress states are written to `FileDownloadModel`. | `lk1.java` state update call sites |

### 3.4 Persistence, states and recovery

| ID | Finding | Evidence |
|---|---|---|
| F24 | Engine DB tables are `filedownloader` and `filedownloaderConnection`; fields include URL/path/status/sofar/total/error/ETag/filename/connectionCount and per-connection offsets. | `ot5.java` |
| F25 | Observed engine status bytes include 2 (connected), 3 (progress), 5 (retry exception), 6 (start-of-run), -2 (paused/stopped) and -3 (completed); -1 is treated as an error state in recovery logic. | `lk1.java`, `gd6.java` |
| F26 | `gd6.f(mt5)` changes in-flight states (2/3), error (-1), and started-with-data (1) to paused (-2), and excludes entries with no data from the restored set. | `gd6.java` lines 20–46 |
| F27 | First access through `gd6.b()` lazily creates the manager and invokes the restore routine. Engine access paths include calls from `lk1` construction and `xk1`. | `gd6.java` lines 106–122; `lk1`; `xk1` |
| F28 | A resume inquiry UI path exists. On the relevant affirmative callback, stored rows are loaded, completed files are marked complete, and remaining eligible rows are restarted through `p64.m(...)`. | `p45.java`, `cv5.java`, `bv5.java`, `av5.java`, `l94.java` case 28 |
| F29 | The app also has automatic restart/retry call paths for selected error/target-change/HLS-prefix cases. | `p64.java` around lines 160, 349, 392 |

### 3.5 Naming and storage

| ID | Finding | Evidence |
|---|---|---|
| F30 | Filename generation uses URL/content-disposition/MIME-derived names or URL-derived fallback, then appends an extension based on detected type when needed. Some page categories use timestamp-based names. | `oo0.java` around lines 1723–1800 |
| F31 | When duplicate-avoidance flag is enabled, suffixes `_1`, `_2`, etc. are tried against existing files, companion paths and database records. | `oo0.java` around lines 1775–1795 |
| F32 | Storage path uses a saved writable directory setting, falling back to `sn0.M(context)` and persisting that choice. | `sn0.java` around lines 244–253 |

### 3.6 HLS and post-processing

| ID | Finding | Evidence |
|---|---|---|
| F33 | `ug3.o(...)` parses HLS playlist text, resolves segment URLs and durations, recognizes an initialization-segment-like tag structurally, and handles master-playlist variants by fetching/parsing variants. | `ug3.java` lines 64–134 |
| F34 | HLS candidate `yn3` stores URL/source/duration/resolution/segment list and descriptor JSON fields `key`, `iv`, `ts[]`, `prefix`, `ignoreEtag`. | `yn3.java` |
| F35 | The HLS engine task uses that descriptor JSON as its task URL; `jp0` parses it into segment/key/prefix data. | `lk1.java` constructor; `jp0.java` |
| F36 | HLS segments are requested sequentially and appended to one output file; the transfer path requires HTTP 200 for each segment. | `lk1.java` around lines 146–215 |
| F37 | When a segment key is present, the code uses AES/CBC/PKCS7Padding with playlist-provided key/IV data; this is a standard HLS AES-128-style path, not evidence of DRM handling. | `lk1.java` around lines 178–205 |
| F38 | HLS resume is tracked by segment index and persisted after each segment. | `lk1.java` around lines 204–215 |
| F39 | HLS progress includes a synthetic increment of 1 MiB per segment, separate from real byte progress updates. | `lk1.java` around lines 203–205 |
| F40 | Three HLS pools named `m3u8Executor1/2/3` are created on demand, each with six threads. | `lk1.java` around lines 336–352 |
| F41 | A post-download FFmpegKit conversion path exists; it consumes a downloaded file path and writes to a target path, including a MediaStore.Downloads output path under one API/condition branch. | `fh4.java` around lines 222–262; `t31.java` around lines 452–460 |
| F42 | ARM64 split APK contains FFmpegKit and FFmpeg codec/format/filter/device/resample/scale native libraries. | `split_config.arm64_v8a.apk` inventory |

## 4. Download state model

The following is a compact interpretation of observed engine byte values. State names are conventional labels and should be treated as interpretation where not directly named in source.

```text
created
  -> PENDING (1)
  -> STARTED (6)
  -> CONNECTED (2)
  -> PROGRESS (3)
  -> COMPLETED (-3)

CONNECTED / PROGRESS
  -> RETRY (5)
  -> STARTED (6) -> CONNECTED (2)

active -> PAUSED (-2)
active -> ERROR (-1)

process restart:
  {CONNECTED (2), PROGRESS (3), ERROR (-1), STARTED (1 with bytes)}
  -> PAUSED (-2) during restore
  -> optional user-confirmed resume path calls app-level p64.m(...)
```

Do not conflate these engine status bytes with the separate app-level `c25` row/status fields.

## 5. Inferences

- **I1 — Engine attribution:** the app's download path uses a FileDownloader-structured engine. This is supported by the task builder, binder/service path, task/connection runnables and persistence model; the initial possibility of SDK-only inclusion is materially weakened by app call paths.
- **I2 — Resume after process death:** restore itself normalizes in-flight work to paused; a separate resume inquiry path can restart eligible rows. The presence of that path does not establish that every process-death scenario always displays it.
- **I3 — Concurrency interpretation:** the launch executor has three threads and the default network pool has three threads. These are separate queues/pools; do not state a proven end-user cap of three without runtime observation of service scheduling and HLS behavior.
- **I4 — HLS conversion:** FFmpegKit is used in an observed post-processing path. The exact command and whether every HLS download follows that path are not established.
- **I5 — DASH:** MIME/extension mapping and reflection-related strings exist, but a DASH parser/download pipeline was not found in the inspected DEX/source paths. Treat lack of support as high-confidence static inference, not absolute proof.
- **I6 — WorkManager/NotifyService:** WorkManager workers and a special-use `NotifyService` are present. Their presence alone does not prove they carry or keep the download transfer alive.

## 6. Remaining unknowns and limits

| ID | Unknown | Why unresolved |
|---|---|---|
| S1 | Exact FFmpeg command, obfuscated playlist tag values and request header names. | String values intentionally not decoded. |
| S2 | Whether FFmpeg post-processing runs for every HLS task; runtime concurrency; actual default folder name; exact background survival behavior. | Requires runtime/device evidence and/or additional approved investigation. |
| S3 | Whether/how third-party SDK code also interacts with the engine. | Static attribution is not exhaustive across merged/obfuscated classes. |
| S4 | Exact Android storage permission/SAF behavior and compatibility across Android versions. | Static path selection alone does not prove runtime access behavior. |
| S5 | Whether DASH is supported through an unobserved or dynamically supplied component. | No confirmed parser/download call path in inspected DEX. |

## 7. Scope completion decision

**RES-03D: COMPLETE — STATIC ANALYSIS, pending owner acceptance.**

Completed at static-analysis level: task creation and hand-off, metadata/size probing, engine/service structure, HTTP Range/ETag handling, file writing, database schema, state updates, retry/pause/resume/recovery paths, launch/network pools, duplicate naming, storage path selection, HLS parsing/segment transfer and observed FFmpeg post-processing path.

Not included in this completion claim: runtime/device verification, full decoding of obfuscated strings/FFmpeg commands, absolute proof of DASH absence, or confirmation that every HLS task follows the same post-processing path.

RES-03 overall remains `IN_PROGRESS`. RES-03E Background Download research remains a separate task and has not been started by this report. RES-03C's broader format/quality-selection matrix is not closed by the HLS findings here.

## 8. Safeguards

- Analysis only; no RAIN source code was modified.
- No GitHub PR was merged or closed.
- No Android Keystore, signing certificate or release workflow was changed.
- No Official APK was built or published.
- No proprietary APK, decompiled source bundle or assets are included in this report.
- No DRM, paywall, authentication or access-control bypass was investigated.
