# RAIN Research ZIP — Archive Audit

**Date:** 2026-12-06  
**Source archive:** `RAIN-Research-Full.zip`  
**Research target:** All Video Downloader & Player  
**Purpose:** Phase 1 evidence inventory only; this report does not authorize implementation.

## 1. Scope and method

The attached archive was inspected directly. The audit checked ZIP readability and CRC integrity, entry counts, extension inventory, top-level layout, APK-internal entries, DEX headers, decoded manifest metadata, duplicate source-tree paths/content, and the extracted ARM64 native-library copy.

This is a static archive audit. It does not establish runtime behavior, complete feature parity, or that every file originally present on the source device was included.

## 2. Archive integrity

| Check | Result |
|---|---|
| Archive size | 113,644,054 bytes (about 108.4 MiB / 113.6 MB decimal) |
| ZIP entries | 69,944 |
| File entries | 65,745 |
| Directory entries | 4,199 |
| ZIP CRC test | Passed; `testzip()` returned no damaged entry |
| Duplicate ZIP entry names | 0 |
| SHA-256 | `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0` |

A successful CRC test confirms the integrity of the compressed entries as stored in this archive. It does not prove that the archive contains every source, runtime artifact, or device file required for complete research.

## 3. Top-level structure

```text
RAIN-Research/
├── base.apk
├── split_config.arm64_v8a.apk
├── split_config.xxhdpi.apk
├── Decompiled/
│   ├── sources/
│   └── resources/
├── Browser-Report/
│   ├── sources/
│   └── resources/
├── Native/
│   └── lib/arm64-v8a/libdtcore.so
├── Research-Reports/
├── BrowserActivity-Report.txt
├── ThemableBrowserActivity-Report.txt
├── Class-Inventory.txt
├── Core-Class-List.txt
├── Media-Class-Candidates.txt
└── Player-Part-00 ... Player-Part-03
```

The archive contains two large source/resource trees: `Decompiled` and `Browser-Report`. They have matching relative-path inventories, but they are not byte-for-byte identical.

## 4. File-type inventory

Counts below refer to files at the ZIP root level of the archive inventory. DEX and native libraries embedded inside APK files are counted separately in the APK sections and are not added to these extension counts.

| Extension | Count |
|---|---:|
| .java | 61,278 |
| .xml | 3,582 |
| .png | 578 |
| .proto | 46 |
| .webp | 46 |
| .json | 36 |
| .txt | 28 |
| No extension | 26 |
| .js | 22 |
| .kotlin_module | 20 |
| .kotlin_builtins | 16 |
| .glsl | 10 |
| .ttf | 8 |
| .html | 6 |
| .properties | 6 |
| .gz | 4 |
| .mp3 | 4 |
| .apk | 3 |
| .md | 3 |
| .amr | 2 |
| .bin | 2 |
| .css | 2 |
| .frag | 2 |
| .ico | 2 |
| .jpg | 2 |
| .mp4 | 2 |
| .prof | 2 |
| .profm | 2 |
| .textproto | 2 |
| .vert | 2 |
| .so | 1 |

The 61,278 Java files include both source trees and must not be interpreted as 61,278 unique application classes.

## 5. APK, split APK, DEX and manifest

### 5.1 APK inventory

| File | Size | Internal entries | DEX | Native libraries |
|---|---:|---:|---:|---:|
| `base.apk` | 42,670,954 bytes | 1,914 | 4 | 0 |
| `split_config.arm64_v8a.apk` | 23,873,464 bytes | 26 | 0 | 24 |
| `split_config.xxhdpi.apk` | 892,757 bytes | 174 | 0 | 0 |

All three APK archives opened and their internal ZIP listings were readable.

### 5.2 DEX

The four DEX files are inside `base.apk`:

| File | Size |
|---|---:|
| classes.dex | 9,218,176 bytes |
| classes2.dex | 9,276,968 bytes |
| classes3.dex | 9,701,880 bytes |
| classes4.dex | 8,425,804 bytes |

All four begin with the DEX magic/version bytes `dex\n037\0`.

### 5.3 Decoded manifest facts

The decoded manifest at `Decompiled/resources/AndroidManifest.xml` records:

- Package: `videoplayer.videodownloader.downloader`
- Version name: `2.0.1`
- Version code: `101`
- Minimum SDK: `32`
- Target SDK: `36`
- Compile SDK: `37`
- Components counted in the decoded manifest: 113 activities/aliases, 20 services, 9 receivers and 11 providers.
- Required split types: `base__abi` and `base__density`.

These are decoded-manifest observations. Component counts include SDK components and do not equal the number of user-facing screens.

## 6. Decompiled Source comparison

| Check | Result |
|---|---:|
| Files in `Decompiled` | 32,863 |
| Files in `Browser-Report` | 32,863 |
| Relative paths in common | 32,863 |
| Paths missing from either tree | 0 |
| Same-content files (SHA-256) | 32,844 |
| Different-content file pairs | 19 |

The 19 differing pairs comprise 11 paths under third-party SDK/package namespaces and 8 paths under `defpackage`. Therefore the two trees must not be treated as interchangeable without checking the relevant file. The 74 Java files under the application's package path `videoplayer/videodownloader/downloader/` are byte-identical between these two trees.

The inventory reports `Class-Inventory.txt` and `Core-Class-Candidates.txt` each list 74 application-package Java candidates. These are indexes, not proof that all behavior has been understood.

## 7. Resources, assets and existing research indexes

- `base.apk` contains 41 asset files.
- The decoded resource tree and APK include XML, images, fonts, JavaScript, CSS, HTML, shader files, audio and video examples.
- Examples observed in APK assets include `assets/guide/video.html`, `assets/guide/video.mp4`, `assets/guide/style.css`, `assets/guide/lang.js`, `assets/mraid.js` and `assets/mraid-bridge.js`.
- `Research-Reports/` contains six files: `Class-Inventory.txt`, `Core-Class-Candidates.txt`, `Media-References.txt`, `Resource-Inventory.txt`, `Package-Summary.txt` and `README.md`.
- The existing research README reports 74 Java files, 74 core candidates, 94 media-reference matches and 2,224 resource files. It explicitly describes these as static-analysis indexes, not proof of runtime behavior.
- Four `Player-Part-00` through `Player-Part-03` files and the two Activity reports are present. Their presence does not prove that every Player flow has been fully documented.

## 8. Native libraries and ABI

The ARM64 split contains 24 files under `lib/arm64-v8a/`:

`libapminsighta.so`, `libapminsightb.so`, `libapp.so`, `libapplovin-native-crash-reporter.so`, `libavcodec.so`, `libavdevice.so`, `libavfilter.so`, `libavformat.so`, `libavutil.so`, `libbuffer_pgl.so`, `libdatastore_shared_counter.so`, `libdtcore.so`, `libfanplayer.so`, `libffmpegkit.so`, `libfile_lock_pgl.so`, `libflutter.so`, `libmmkv.so`, `libnms.so`, `libpglarmor.so`, `libsigner.so`, `libswresample.so`, `libswscale.so`, `libtt_ugen_layout.so` and `libunitycoherencenative.so`.

A separate extracted copy exists at `Native/lib/arm64-v8a/libdtcore.so` (21,992 bytes). Its SHA-256 matches the copy inside the ARM64 split:

`24088e90f36e89860eb4fb558e2d285e8c4e0f8b758a23f3ecd4f5de71b734c9`

The archive contains evidence for ARM64 native binaries. It does not contain another ABI split from which to establish support for other ABIs.

## 9. Previously reported Native Analysis — carried forward

The following findings were supplied as already established project research and are preserved here as carry-forward notes; this archive audit did not repeat the disassembly:

- `lilllilili`: Base64URL-style decoder using `A-Z a-z 0-9 - _`.
- `decodeBytesNative`: invokes the decoder and contains XOR-related data transformation; the full algorithm remains unknown.
- `stringTwistNative`: converts Java UTF-16 input into a byte buffer before calling the decode path.
- `decryptDataAndConvertToString`: contains XOR between 16-bit data units and key bytes; key schedule/details remain unconfirmed.
- `getAllJsonNative`: has a path that calls `readFile`; the target file and format remain unknown.

No standard cipher, cryptographic strength, JSON format, secret/key source, or download byte-transfer engine should be inferred from these partial observations or function names.

## 10. Confirmed Facts, Inferences and Unknowns

### Confirmed Facts

- The ZIP is readable and all ZIP entry CRC checks passed.
- The archive contains three APKs, four DEX files inside `base.apk`, and 24 ARM64 native libraries inside the ARM64 split.
- The decoded manifest contains the package/version/SDK/component metadata recorded above.
- The two source trees have identical path inventories; 19 file pairs differ in content.
- The 74 Java files under the application's package path are identical between the two source trees.
- The extracted `libdtcore.so` is byte-identical to the copy in the ARM64 split.
- The archive contains no standalone `.db`, `.sqlite`, `.sqlite3`, `.wal`, `.m3u8` or `.mpd` files.

### Inferences

- The APK and source material are sufficient to continue substantial static research into application components, WebView integration, media-related code, Player-related code, resources and native entry points.
- The 19 differing source pairs warrant a targeted comparison before relying on either source tree for those classes.
- The ARM64 split and matching density split appear aligned with the required split types recorded in the decoded manifest; this alone is not a complete installation or runtime validation.

### Unknowns

- Whether every original file from the source device was included in the archive.
- Whether other ABI variants exist outside this archive.
- Runtime database schema/content, queue state and persistence behavior.
- Actual end-to-end download byte-transfer and file-output paths.
- Whether Pause/Resume/Retry, concurrent downloads and background recovery work in practice.
- Whether HLS/M3U8 or DASH/MPD is detected, downloaded, assembled or played by this app.
- The full native decoder algorithm, key source, input/output contract and file read target.
- Runtime Player behavior and complete File Manager workflows.

## 11. Absence checks and limitations

No standalone `.m3u8`, `.mpd`, `.db`, `.sqlite`, `.sqlite3`, `.wal` or `.journal` files were found in the archive. This is an archive-content observation only; it does not prove that the application lacks support for those formats or database mechanisms.

No duplicate ZIP entry names were found. The duplicated source trees are separate paths, not duplicate ZIP entry names.

CRC validation cannot establish completeness of the original collection. The archive contains static APK/source/resource material but no confirmed runtime capture set demonstrating complete download sessions, database state transitions or player behavior.

## 12. Research sufficiency and next priorities

**Decision:** The archive is sufficient to proceed with deeper Phase 1 static research. It is not sufficient to close Phase 1 or approve architecture/implementation.

Priority order:

1. Compare the 19 differing source pairs; preserve both versions and document which evidence is used for each finding.
2. Trace the app's media-detection path from WebView callbacks and DownloadListener through parsing/metadata handling.
3. Trace download task creation, state persistence, queue scheduling, byte transfer and file output separately; do not treat metadata database updates as proof of byte transfer.
4. Inspect manifest-declared services/workers/receivers and connect them to background download behavior only where call paths support it.
5. Continue Player and File Manager analysis using application-package source, resources and relevant native/FFmpeg integration points.
6. Build a media compatibility evidence matrix with separate Detect / Download / Assemble / Playback columns.
7. Study Google Chrome Android after the primary All Video Downloader research, following the approved Phase 1 order.
8. Consolidate the evidence map and six research deliverables before requesting Phase 1 acceptance.

## 13. Project safeguards

This report records research metadata and findings only. The ZIP, APKs, Decompiled Source and proprietary assets were not uploaded to the public GitHub repository. No RAIN application source code, Android Keystore, Signing Certificate, Release Workflow or APK was changed. No PR was merged, no Official APK was published, and no DRM, paywall, authentication or access-control bypass was researched.

Phase 1 remains `IN_PROGRESS`. Architecture Blueprint, Technical Specification and implementation remain unstarted and require the owner's explicit approval.
