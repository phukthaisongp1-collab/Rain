# B6 Reverse Engineering Audit — Production Rendering & Native Readiness

> **Document status — historical-evidence:** รายงานนี้เป็นผล Audit ตาม scope/architecture ก่อน Reboot; ใช้เป็นหลักฐานประกอบการประเมินงานเดิม ไม่ใช่ Reboot Architecture Spec หรือการอนุมัติ implementation.

**Audit date:** 2026-12-26  
**Audit disposition:** PARTIAL / BLOCKED — implementation evidence is present; mandatory dual-reference comparison is not complete.  
**RAIN repository audit baseline:** `main` at `159fda3d5a7bf64765fbbb37b7eddd1bfe610abe` (B8 test-seam work was in progress; no B6 source was changed by that work).  
**Governing requirements:** `04_BROWSER.md §24.9`, `§25.2–25.4`, and the B6 row in `§25.3`.

## 1. Executive finding

The reviewer is correct that the B6 closeout record in `09_STATUS.md §43.2` contains implementation and performance evidence but does not contain the required B6 comparative study record.

The status discrepancy itself needs a more precise interpretation: `09_STATUS.md §43.0` explicitly says that the later §43 closeout supersedes earlier ACTIVE / NOT ACCEPTED snapshots. Therefore §24.9 and §43 are not two equally current status decisions. The substantive acceptance gap is that the later closeout does not demonstrate the mandatory B6 Reverse Engineering outputs in `04_BROWSER.md §25.2–25.4`.

This audit verified and opened both supplied reference archives, confirmed their SHA-256 values, and checked ZIP integrity. It inspected Firefox's GeckoView wrapper and the WebRender/SWGL source at the pinned Firefox 161.0.1 tag, the RAIN-Research BrowserActivity/WebView call path, the packaged Android manifest/native libraries, and the RAIN SINGTO implementation.

The RAIN-Research reference is an Android WebView integration, not a custom browser renderer: `te5` subclasses `android.webkit.WebView`; `qg3` attaches it to the browser layout and installs `ug3` / `gg3` clients. It does not provide an application-owned pixel rasterizer or a browser-frame readback contract. The reference does include EGL helpers under Unity Ads, but their package ownership and isolated offscreen surface API show that they are SDK components, not the BrowserActivity's WebView rendering backend.

**Conclusion:** The previously missing RAIN-Research comparative study is now evidenced. The comparison supports the existing choice to implement a narrow, RAIN-owned CPU SINGTO profile rather than copy a platform WebView renderer or import WebRender/SWGL. B6 still requires an Owner acceptance decision against the exact required outputs and any remaining license/provenance gates; this report does not silently rewrite official status or plan documents.

## 2. Reference provenance and inspection scope

### 2.1 Firefox / WebRender / SWGL

Previously recorded archive identity:

- Archive: `Firefox-Research-Full.zip`
- Product/version: Firefox for Android 161.0.1
- Recorded SHA-256: `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`

The archive was materialized from the user's Library, SHA-256 verified as `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`, and passed ZIP integrity validation (30,447 entries). The decompiled GeckoView wrapper sources were inspected directly. The corresponding official Firefox source tag was also inspected for WebRender/SWGL internals not exposed in the Android Java wrapper:

- Repository: `mozilla-firefox/firefox`
- Tag: `FIREFOX_161_0_1_RELEASE`
- Tag commit: `33d569888c777e03a147c8318550602589eca55d`

This source inspection is useful for reconstructing upstream WebRender/SWGL boundaries. It does not replace inspection of the supplied archive's Android wrapper, packaged native libraries, or exact archive inventory.

Inspected source paths at the pinned tag:

| Source path | Observed responsibility / behavior |
|---|---|
| `gfx/wr/webrender/src/renderer/mod.rs` | Separates the GPU render thread from the RenderBackend thread; backend work can delegate to SceneBuilder threads and Rayon workers. GPU commands are confined to the render thread. |
| `gfx/wr/webrender/src/render_api.rs` | Defines display-list/resource update transactions, including persistent image/font resource updates. |
| `gfx/wr/webrender/src/scene_builder_thread.rs` | Owns the asynchronous scene-building request/result boundary and scene-builder thread state. |
| `gfx/wr/webrender/src/render_backend.rs` | Retains a built scene and frame builder; produces frames from retained scene state and manages render-task graph work. |
| `gfx/wr/webrender/src/resource_cache.rs` | Manages image and font/glyph resource caches and resource updates used by rendering. |
| `gfx/wr/swgl/README.md` | Describes SWGL as a single-threaded software OpenGL implementation for WebRender, rasterizing quads in spans and shading four pixels at a time with a 4-lane vector. |
| `gfx/wr/swgl/src/rasterize.h` | Implements span/depth-buffer rasterization structures; supports a span representation and a flattened representation for cases such as perspective/discard. |
| `gfx/wr/swgl/src/gl.cc` | Implements the software GL state/resource path, including texture/resource operations and rasterization integration. |
| `gfx/wr/swgl/Cargo.toml` | Declares MPL-2.0; build dependencies include `cc`, `glsl-to-cxx`, and `webrender_build`; runtime dependency includes workspace `gleam`. |
| `org/mozilla/geckoview/GeckoView.java` | Owns a `SurfaceViewWrapper` / `MagnifiableSurfaceView`; acquires a `GeckoDisplay` when attached, releases it when detached, and binds/unbinds the session display when sessions change. |
| `org/mozilla/geckoview/GeckoDisplay.java` | Receives `surfaceChanged` / `surfaceDestroyed` and forwards those events to the current `GeckoSession`; exposes asynchronous screenshot/capture APIs returning `GeckoResult<Bitmap>`. |
| `org/mozilla/geckoview/GeckoSession.java` | Owns the current display/surface association and renderer/session handlers; the view wrapper does not itself implement page rasterization. |

### 2.2 RAIN-Research

Previously recorded archive identity:

- Archive: `RAIN-Research-Full.zip`
- Package: `videoplayer.videodownloader.downloader`
- Version: `2.0.1`
- Recorded SHA-256: `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`

The archive was materialized from the user's Library, SHA-256 verified as `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`, and passed ZIP integrity validation (69,944 entries). The B6-specific browser rendering study inspected these exact paths:

| RAIN-Research path | Observed responsibility / behavior |
|---|---|
| `Browser-Report/sources/videoplayer/videodownloader/downloader/activity/BrowserActivity.java` | Owns the browser Activity and delegates browser-tab/view behavior through its tab/controller state; `onPause` and `onResume` iterate tab controllers and invoke their WebView pause/resume paths. |
| `Browser-Report/sources/defpackage/te5.java` | Subclasses Android `WebView`; its methods issue URL loads and browser-specific URL handling. It is not a custom rendering engine. |
| `Browser-Report/sources/defpackage/qg3.java` | Creates the browser layout, inserts `te5` into `home_root`, installs `gg3` as WebChromeClient and `ug3` as WebViewClient, attaches download/touch listeners, configures WebSettings, and loads the page. |
| `Browser-Report/sources/defpackage/ug3.java` | WebViewClient handles page lifecycle, navigation, request interception, HTTP/network errors, and renderer-process-gone callbacks. This overlaps B7 and is not a SINGTO-like pixel renderer. |
| `Browser-Report/sources/defpackage/k70.java` | ServiceWorkerClient interception path; handles selected downloadable/resource patterns and delegates other requests. |
| `Browser-Report/resources/AndroidManifest.xml` | Package `videoplayer.videodownloader.downloader`; minSdk 32, targetSdk 36; application hardware acceleration enabled. BrowserActivity is part of the app; ad SDK embedded browser activities are separate. |
| `Browser-Report/sources/com/unity3d/ads/gl/EglCore.java`, `EglSurfaceBase.java`, `OffscreenSurface.java` | Unity Ads EGL context/pbuffer/offscreen surface helpers. They are SDK-owned and are not wired as the BrowserActivity WebView's rendering or readback path. |

The reference APK's ARM64 split contains Flutter, video/FFmpeg, telemetry, and SDK native libraries (including `libflutter.so`, `libapp.so`, `libavcodec.so`, `libavformat.so`, and `libunitycoherencenative.so`). No app-owned browser rasterizer library was identified in the inspected native library inventory. The base APK contains no `lib/` native-library entries.

**Important boundary:** The RAIN-Research browser delegates page rasterization/compositing to the Android System WebView provider. The inspected app code does not expose the WebView compositor's pixel format, stride, alpha convention, frame buffer ownership, or a page-frame readback API. Those details belong to the platform WebView implementation and cannot be inferred from the wrapper. The EGL pbuffer classes belong to Unity Ads and must not be attributed to the browser engine.

The earlier B7 observations for `ug3.java` and `k70.java` are now separated from this B6 rendering study: they describe WebView navigation/resource interception and ServiceWorker handling, while `te5.java` / `qg3.java` establish the actual renderer boundary used by the reference browser.

Additional lifecycle inspection found `Browser-Report/sources/defpackage/y70.java` owns explicit WebView disposal: its static cleanup removes the WebView from its parent, stops loading, calls `onPause`, clears history, hides it, removes child views, destroys its drawing cache, and calls `WebView.destroy()`. Its tab-manager cleanup iterates retained WebViews and clears tab collections. This is the resource-release path; it is separate from the qg3 tab-controller pause/resume methods.

The Firefox wrapper has a different explicit surface contract: `GeckoView.onAttachedToWindow()` acquires a display from its session; `onDetachedFromWindow()` releases the display back to the session; `GeckoDisplay.surfaceChanged()` and `surfaceDestroyed()` forward surface lifecycle to GeckoSession. This is a strong lifecycle/resource-ownership pattern to study, not code to copy.

## 3. Reconstructed reference behavior and trade-offs

### 3.1 Firefox WebRender

The documented rendering flow is:

1. Layout converts the DOM/style/frame representation into a display list.
2. The display list is serialized into a self-contained binary payload to cross the content/GPU process boundary and the C++/Rust boundary.
3. The GPU-side WebRender path deserializes the payload into a retained Scene.
4. A viewport-specific Frame is built from the Scene; glyph/resource preparation includes glyph atlas work.
5. The render thread submits GPU commands and composites the final page.

The source also exposes an alternate non-WebRender software/layer path with retained layer caches and dirty-region updates. This is not the same thing as SWGL.

**Trade-offs:** WebRender's retained scene, resource cache, parallel scene/backend work, and GPU command submission target complex web pages and repeated frame updates. The architecture brings substantially more state, threading, synchronization, graphics API, shader, texture, font, and process-boundary complexity. A CPU fallback can improve coverage on devices without a suitable GPU path, but it does not make the complete WebRender pipeline a small standalone CPU rasterizer.

### 3.2 SWGL

SWGL is not a separate general-purpose browser renderer. It is a software OpenGL implementation used by WebRender. Its documented model is single-threaded quad rasterization using span processing and four-pixel vector lanes. Its implementation retains GL-like state, textures, and rasterization machinery.

**Trade-offs:** SWGL avoids depending on a functioning hardware GPU for the WebRender software path, but still carries the GL/WebRender integration and shader/resource model. It is not equivalent to drawing a small RAIN display list of rectangles directly into a byte buffer.

### 3.3 RAIN SINGTO Profile v1 implementation

Inspected RAIN source paths:

| RAIN source path | Observed implementation |
|---|---|
| `app/src/main/cpp/singto_native.cpp` | JNI entry point; validates bounded display-list payloads; C++17 CPU rasterizes solid rectangles, rectangular clipping, and source-over alpha composition into premultiplied RGBA8888 pixels. |
| `app/src/main/cpp/CMakeLists.txt` | Builds the RAIN-owned shared library as C++17; enables warnings-as-errors, optimization, hidden visibility, stack protector, FORTIFY, no exceptions/RTTI, RELRO, and NOW. |
| `app/src/main/java/com/rain/browser/engine/renderer/singto/SingtoRenderingProfile.kt` | Declares profile `rain.singto.cpu-v1`, RGBA8888 premultiplied sRGB, supported geometry operations, and explicit unsupported operations. |
| `app/src/main/java/com/rain/browser/engine/renderer/singto/NativeSingtoRasterizer.kt` | Encodes the existing display-list contract, calls JNI, validates exact frame byte length, and returns the bounded raster frame. |
| `app/src/main/java/com/rain/browser/engine/renderer/singto/NativeSingtoRuntime.kt` | Loads `libsingto_native` only when the build variant enables the native runtime. |
| `app/src/androidTest/java/com/rain/browser/engine/renderer/singto/NativeSingtoRasterizerInstrumentationTest.kt` | Compares native pixels with the CPU reference backend; exercises Android Canvas/Paint text overlay, clipping, malformed input, and native rendering behavior. |
| `.github/scripts/check-singto-native-abi.sh` | Requires ARM64 and x86_64 ELF64 outputs and rejects unexplained dynamic dependencies outside its allow-list. |
| `app/build.gradle.kts` | Enables the native library for Debug diagnostics and keeps it disabled/excluded from Release packaging. |

The JNI input is bounded to 64 KiB, 256 commands, dimensions up to 4096, and frame output up to 32 MiB. The supported geometry profile is deliberately narrow. Text remains Android Canvas/Paint work after native geometry rendering. Images, gradients, shadows, arbitrary paths, and GPU acceleration are explicitly unsupported.

**Trade-offs:** This RAIN-owned CPU geometry path is smaller, deterministic, and bounded compared with importing WebRender/SWGL. It avoids introducing a large Rust/GL/shader/font/texture dependency graph and avoids adding GPU context ownership to the current Renderer boundary. Its cost is limited rendering capability and CPU-only geometry rasterization; it does not provide WebRender's retained scene, GPU acceleration, general shader model, or broad primitive coverage.

## 4. Comparative disposition

| Candidate | CPU/GPU model | State/resource/thread model | RAIN disposition |
|---|---|---|---|
| Firefox WebRender | GPU-primary 2D rendering; separate software/layer paths exist | Retained Scene/Frame, image/font/glyph resources, render/backend/scene-builder workers, process and serialization boundaries | **STUDY ONLY**. Reimplement only relevant architectural lessons; do not import the engine or dependencies. |
| Firefox SWGL | Software OpenGL path integrated with WebRender | Single-threaded span rasterizer with GL-like state, textures, and shader integration | **STUDY ONLY**. Not a drop-in replacement for the current RAIN bounded display-list rasterizer. |
| RAIN-Research WebView | **NOT VERIFIED** for B6 | Archive-specific rendering surface, readback, lifecycle, resource and ABI behavior not inspected in this audit | **BLOCKED / NOT VERIFIED** until the actual archive is available and inspected. |
| RAIN SINGTO Profile v1 | C++17 CPU geometry + Android Canvas/Paint text | Bounded display-list payload, JNI call, bounded RGBA frame, existing Renderer/PFD boundary; no GPU context | **REIMPLEMENT** as the RAIN-owned profile. Existing Owner-approved profile and implementation are not claimed to be Firefox parity. |

No decompiled code, assets, binaries, or dependencies from either reference archive were copied. No Firefox source was added to the RAIN build.

## 5. ABI, dependency, license, and security audit findings

### Verified from current RAIN source / recorded CI evidence

- The CMake target uses C++17 and hardening/compiler flags listed in §3.3.
- The ABI audit script checks ARM64 and x86_64 ELF64 outputs and validates the dynamic dependency allow-list.
- The SINGTO native/CPU workflow records ARM64 and x86_64 build results.
- The Release variant disables the native SINGTO runtime and excludes `libsingto_native.so`; no native package/transfer or official release is authorized by this audit.
- The RAIN JNI payload/frame limits and accepted command set are explicit and validated before rendering.
- The existing tests cover native/reference pixel equivalence, invalid/truncated/unknown payloads, Android text overlay, and PFD/IPC/lifecycle behavior.

### Reference-side observations / limitations

- The inspected SWGL source declares MPL-2.0 and the dependencies listed in §2.1. This is not a complete feature-filtered transitive dependency/license audit for all of WebRender/SWGL.
- Both supplied reference archives passed ZIP integrity checks and their recorded hashes matched. The Firefox APK and RAIN Research APK/split inventories were inspected. This is an inventory check, not a complete recursive license/provenance audit of every transitive native library.
- RAIN-Research manifest and native split were inspected: minSdk 32 / targetSdk 36 / hardwareAccelerated=true; ARM64 split includes Flutter, FFmpeg/video, telemetry, and advertising SDK libraries. These libraries must not be mistaken for a custom browser rendering backend.
- The RAIN-Research app's WebView wrapper does not reveal the platform provider's internal native dependencies, ABI closure, or license notices. The provider's own supply-chain review is outside the decompiled app wrapper.
- The inspected Unity Ads EGL helpers are SDK-owned and are not evidence that the browser Activity renders through that EGL path.

## 6. Existing implementation validation evidence

The existing B6 implementation evidence recorded in `09_STATUS.md §43.1–43.2` is retained as implementation evidence, not as a substitute for the missing comparative study:

| Metric | Recorded P95 / value | Existing limit | Recorded result |
|---|---:|---:|---|
| Native geometry, 512×512 | 3.122 ms | 50 ms | PASS |
| Messenger/PFD, 512×512 | 69.434 ms | 175 ms | PASS |
| B5 Android text | 27.589 ms | 100 ms | PASS |
| Maximum 32 MiB frame | 32.378 ms | 150 ms | PASS |
| B5 Java heap delta | 8,720,432 bytes | 33,554,432 bytes | PASS |
| B5 native heap delta | 632,304 bytes | 16,777,216 bytes | PASS |
| Maximum-frame Java heap delta | 33,591,344 bytes | 41,943,040 bytes | PASS |
| Maximum-frame native heap delta | 8,880 bytes | 16,777,216 bytes | PASS |

Additional recorded evidence:

- Native/CPU performance instrumentation: 13/13 passed.
- PFD/IPC/lifecycle baseline: 10/10 passed.
- Viewport resize: 30 cycles passed.
- Delayed-render diagnostic: 30/30 expected FRAME_BUSY observations and 30/30 renderer releases.
- SINGTO workflow: `51819374740`, source SHA `d323ccc4571a791419f320f4e7825241b4dbb88e`.
- Android Build: `51820452198`, source SHA `cbfd8b08e10867351f9ebc5f5ed29357844faa57`.
- Android Signed Release Verification: `51820452193`, same source SHA.

These values and workflow outcomes are quoted from the existing status/evidence record; this audit did not rerun the B6 performance suite.

## 7. Required remaining work before B6 can be certified complete

1. Make the actual `RAIN-Research-Full.zip` archive available to the audit environment; verify its recorded SHA-256 before extraction.
2. Inspect its WebView rendering surface, drawing/readback path, resource lifetime, process/thread model, lifecycle, cancellation, resize behavior, failure recovery, manifest/native libraries, ABI, dependencies, licenses, and relevant tests.
3. Record exact archive paths/classes/methods and distinguish observed facts from inferences.
4. Complete the B6 comparative matrix using both required references and the exact RAIN source baseline; document CPU/GPU/software trade-offs and why the existing SINGTO profile is appropriate.
5. Complete or explicitly scope the transitive dependency/license/provenance review for every component that could be shipped.
6. Attach the exact source SHA, workflow/job IDs, artifacts, and final Owner/backend decision evidence to the closeout record.

Until those steps are complete, the accurate state is:

- **B6 implementation validation:** PASS on the previously recorded scope.
- **B6 Reverse Engineering acceptance:** PARTIAL / BLOCKED.
- **B6 overall phase closure under §25.2–25.4:** NOT VERIFIED / PENDING.

No Browser plan, phase scope, exit criterion, backend architecture, dependency, Core contract, build workflow, signing configuration, or release artifact was changed by this audit.
