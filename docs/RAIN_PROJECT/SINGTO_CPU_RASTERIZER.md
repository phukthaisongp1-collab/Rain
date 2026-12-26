# SINGTO v0 — CPU Software Rasterizer

> **Document status — historical-evidence:** รายงานนี้เป็นหลักฐาน implementation/test ของ SINGTO ในสถาปัตยกรรมก่อน Reboot; ใช้ประกอบ Engine inventory และ selective-recovery audit เท่านั้น ไม่ใช่การอนุมัติ reuse หรือ integration.

**Implementation branch:** `feature/browser-b3-singto-cpu-rasterizer`  
**Base:** `feature/browser-b3-renderer-ipc`  
**Status:** CPU rasterizer v0, bounded display-list Messenger request/response, and PFD frame readback through the isolated Renderer service are implemented. CI Run `49118478793` passed on tested code SHA `bb6a4e204490d2e31b72e6f61e4c0e2945233c27`: 14 JVM tests and 5 Android 16 emulator instrumentation tests passed with zero failures/errors/skips. Physical-device N6 acceptance remains open.  
**Owner decision:** CPU Software Rasterizer first; Android OpenGL ES is deferred as a future accelerated backend.

## 1. Scope

This work implements a RAIN-owned deterministic CPU rasterizer as the first SINGTO backend. It does not import or depend on Firefox, GeckoView, WebRender, SWGL, SpiderMonkey, or external rendering libraries.

Included:
- Backend-neutral immutable Display List.
- RGBA8888 sRGB frame output with premultiplied alpha.
- Solid rectangle fill, rectangular clipping and explicit clip reset.
- Deterministic integer alpha compositing.
- Bounded dimensions and frame allocation.
- Pixel-level golden-buffer JVM tests.
- Bounded PFD pipe transport for frame bytes, separate from the control-plane payload.
- Independent descriptor ownership, exact metadata validation, readback stream and deterministic cleanup.
- Android instrumentation tests for PFD Parcel transfer, byte-for-byte readback, ownership cleanup and isolated-service Messenger/Binder frame delivery.

Deferred:
- Text shaping/font rendering and Thai glyph layout.
- Image decoding and image drawing.
- Nested clip stack, paths, gradients, filters and shadows.
- Layout, DOM, CSS and HTML parsing.
- Scrolling, animation, dirty rectangles, tile rasterization and SIMD.
- Android OpenGL ES backend.

## 2. Pixel contract

- Channel order: R, G, B, A.
- Channel space: sRGB encoded channel values.
- API input colors: straight alpha.
- Framebuffer output: premultiplied alpha.
- Pixel stride: tightly packed, `width * 4` bytes.
- Row order: top to bottom.
- Rectangles: integer device-pixel coordinates; right and bottom are exclusive.
- Alpha compositing: source-over with integer round-to-nearest arithmetic.
- Initial framebuffer: transparent black.

The B3 frame envelope uses the RGBA8888 wire format identifier. For SINGTO v0, that identifier is defined as premultiplied RGBA8888 in sRGB channel space. Consumers must not reinterpret it as straight alpha.

## 3. Resource bounds and ownership

- Maximum width and height: 4096 pixels.
- Maximum framebuffer allocation: 32 MiB.
- PFD transport currently allows one in-flight frame as a conservative provisional memory-safety cap. Final concurrency and throughput limits remain unapproved until measured on TECNO LK7.
- Frame dimensions, pixel format, stride and byte length are validated before pipe creation.
- The frame envelope owns the read descriptor.
- The writer thread owns the write descriptor and closes it after writing.
- Parcel transfer creates an independently owned descriptor at the receiver.
- Read streams duplicate the receiver descriptor and own their duplicate.
- Closing a transport closes all outstanding transfer endpoints.
- Callers must close the received envelope and input stream after consumption.

## 4. Renderer IPC and transport contract

`RendererDisplayListCodec` encodes a bounded display-list request in the existing 64 KiB control payload. It supports only solid rectangle fill, rectangular clip, and clip reset, with at most 256 commands. The isolated `RendererService` validates the session and request, executes the RAIN-owned CPU rasterizer on its dedicated worker, and responds with `FRAME_READY` plus a `RendererFrameEnvelope`.

`RasterFramePfdTransport` creates an Android pipe and writes immutable raster bytes directly from the frame backing buffer on a dedicated daemon thread, avoiding a second full-frame allocation. The Messenger control envelope carries no pixel bytes. `RendererFrameEnvelope` carries dimensions, stride, pixel format, sequence, generation, exact byte length and the PFD.

`RendererSupervisor.renderFrame` permits one in-flight render request and delivers the received frame envelope to `RendererListener.onFrame`. Frame ownership transfers to the listener, which must close the envelope and read stream. `FrameTransfer.awaitWrite` allows the producer to observe completion or write failure without blocking the UI thread. The receiver validates metadata and reads until EOF; it must also verify that the number of bytes read equals `byteLength`.

This is an end-to-end diagnostic render path for the supported v0 display-list commands. It is not HTML/CSS/DOM rendering or a complete Browser page renderer.

## 5. Tests

JVM pixel tests cover exact fill, golden buffer, clipping, clip reset, alpha compositing, out-of-bounds drawing, immutability and allocation limits.

Android instrumentation tests cover:
- CPU frame bytes transferred through a PFD embedded in a Parcelable envelope.
- Sender descriptor close does not invalidate the receiver descriptor.
- Exact byte-for-byte readback, metadata, stride and sequence/generation.
- Transport close closes outstanding descriptors and terminates a blocked writer.
- Invalid sequence and generation are rejected.
- The provisional one-frame in-flight cap is enforced.
- The isolated Renderer service receives a bounded render request over Messenger and returns the CPU frame through a PFD-backed Parcelable envelope; end-to-end instrumentation test passed.

CI evidence: Run `49118478793`, Job `151094176804`, tested SHA `bb6a4e204490d2e31b72e6f61e4c0e2945233c27`. JVM: CPU rasterizer 10/10 and display-list codec 4/4 passed. Android 16 emulator: PFD transport 4/4 and isolated Renderer Messenger/PFD end-to-end 1/1 passed. Total 14 JVM + 5 instrumentation tests, zero failures/errors/skips. Android debug/test-target assembly and KVM acceleration checks passed. Emulator results are supporting evidence only; they do not replace physical TECNO LK7 acceptance.

## 6. Remaining N6 acceptance

N6 remains OPEN until:
- Descriptor ownership, cancellation, process death and leak behavior pass on device.
- Resize/viewport lifecycle is covered.
- Pixel correctness after the full Android transport path is verified.
- TECNO LK7 physical runtime evidence is recorded.

No APK/native binary is published by this work.


## 7. CI verification update — Run #24 (2026-12-13)

The documentation-updated PR head `88e3221f496dd1929c4d329290aa91fd42570caa` was verified by GitHub Actions Run [#24](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49118972572), Job `151095650307`.

- Workflow conclusion: SUCCESS.
- PR head SHA: `88e3221f496dd1929c4d329290aa91fd42570caa`.
- CI checkout/merge SHA from job log: `be2d02a5262b0d78fe48dfd6b2199e2eb496ab15` (PR #114 head merged for testing with base `5d8301c7e420eec62736e7a3a7157b3f8a75aea5`).
- CPU rasterizer JVM tests: 10/10 passed.
- Display List codec JVM tests: 4/4 passed.
- Android 16 emulator PFD transport instrumentation: 4/4 passed.
- Android 16 emulator isolated Renderer Messenger/PFD end-to-end instrumentation: 1/1 passed.
- Total: 14 JVM + 5 Android instrumentation tests; zero failures, errors or skips.
- Debug/test-target assembly, KVM acceleration check and report publication completed successfully.
- Retained report artifact: `singto-cpu-rasterizer-test-reports`, artifact ID `16678257741`, SHA-256 `b9cb8f35e1ce243daabdb3d37c2729d59f0a2b8145f7bfffd38f28f3af487e49`.

This run confirms the PR head's emulator/JVM test scope. It does not establish physical TECNO LK7 acceptance. N6 remains OPEN pending device-side render/readback, resize/viewport lifecycle, cancellation/process-death and descriptor-leak evidence plus resource measurements. N9 remains BLOCKED.


## 8. CI verification update — Run #44 (2026-12-14)

GitHub Actions Run [#44](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49166738903) completed with **SUCCESS** for the SINGTO CPU rasterizer workflow.

- CPU software rasterizer JVM tests: 10/10 passed.
- Display List codec JVM tests: 4/4 passed.
- Android instrumentation baseline: 6/6 passed, including PFD transport ownership/cancellation and isolated Renderer Messenger/PFD frame readback.
- Resize/no-delay stress: 30 cycles passed.
- Baseline diagnostic counters: 61 client sends, 61 PFD reads, 61 render releases, and 0 `FRAME_BUSY` responses.
- Deliberate 500 ms writer-delay experiment: 30/30 runs returned the expected `FRAME_BUSY` result and recorded 30 render-slot releases. This is a forced contention diagnostic, not a baseline failure.
- Workflow jobs for Gradle task graph, Debug/N6 assembly, KVM, SINGTO JVM tests and Android instrumentation all passed.

The run verifies the race fix that releases the render slot from the writer-finishing path before the receiver observes EOF. The baseline repeated-resize path completed without `FRAME_BUSY`; the deliberate delay experiment reproduced the expected busy response.

**Acceptance boundary:** CI #44 is emulator/JVM evidence only. It does not pass N6 Physical Device Acceptance. TECNO LK7 still requires physical-device verification of frame readback, resize/viewport lifecycle, cancellation, renderer process death, descriptor cleanup/leak behavior, and memory/throughput measurements. N9 remains BLOCKED until the native/runtime acceptance requirements are independently met.


## 9. N6 diagnostic package preparation — CI #44

CI Run #44 also successfully produced the isolated N6 device-test package artifact:

- Artifact: `singto-n6-device-test-apks`
- Artifact ID: `16698850903`
- GitHub artifact SHA-256: `eed67d3f8c26ae2d0dc660a078d5a0c63ac7d48148ff1ab107b83f68791f13c7`
- Retention expiry: 2026-12-20 21:39 UTC (GitHub Actions artifact retention: 7 days).
- Package contains the N6 diagnostic app APK and its matching Android instrumentation-test APK, plus `SHA256SUMS.txt`.

After downloading the artifact ZIP, its SHA-256 matched the GitHub artifact digest. Both embedded APK checksums were independently recomputed and matched `SHA256SUMS.txt`:

- `rain-n6-diagnostic.apk`: `4f74ff5cb65e14cd6810616b5cb2c3f43ca8e5cf98ea8fd7d517f365ab9d4113`
- `rain-n6-diagnostic-androidTest.apk`: `17c34a6a248ee9837001288c1f40ea525db39f25002ca17edad86c80dd72d994`

This establishes artifact integrity in the current verification environment only. It does **not** establish that either APK has been transferred to, installed on, or executed by the TECNO LK7. No physical-device acceptance result is claimed. The diagnostic application uses the dedicated `n6Diagnostic` build type and application ID suffix `.n6test`; it is not an update to or replacement for the production RAIN package.

## 10. Physical TECNO LK7 N6 smoke result — 2026-12-17

User-reported standalone diagnostic output on the physical device:
- Isolated Renderer handshake: PASS.
- 30/30 alternating 2x2 and 3x1 frame requests: PASS.
- PFD frame transfers: PASS.
- Frame metadata, exact RGBA pixel bytes and monotonically increasing sequence: PASS.

This is physical-device smoke/readback evidence for the tested diagnostic build. It does not cover cancellation races, process death/restart, descriptor leak counts, long-duration memory or throughput profiling. The diagnostic output itself explicitly notes these exclusions.

## 11. Cancellation race follow-up

A follow-up implementation on `feature/browser-b3-n6-cancellation-race` hardens cancellation across Host and isolated Renderer:
- The Host retains a bounded cancellation marker so late PFD frames are closed and dropped without incorrectly invalidating the session.
- The isolated Renderer marks the active correlation ID cancelled and discards the rasterized result before PFD transfer when cancellation wins the race.
- A listener acknowledgement callback and `cancelActiveRender()` expose the cancellation path to tests.
- `RendererCancellationInstrumentationTest` covers cancellation of a large in-flight render, absence of a late frame, and a successful PING on the same session.

PR #116 cancellation follow-up CI completed successfully on head `90cfbd0e1690cef65049d6c699bd153924489a76` (Run #49920975009): 14/14 JVM tests and 7/7 Android instrumentation tests passed, including `RendererCancellationInstrumentationTest`. This is emulator/CI evidence only; physical-device cancellation remains NOT RUN. Process death/restart is being addressed separately in PR #117 (exact-head CI pending), and descriptor leak/resource profiling remain open.

## 11. Main-only SINGTO/N6 validation — 2026-12-22

Exact source commit: `e5f8a2314ed30d357a2c24066eac6ff345db49df`. Workflow [SINGTO CPU Rasterizer Tests #50948357906](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357906), job `157281330142`, SUCCESS.

- Unit tests: 15/15 passed, including 10 CPU rasterizer tests.
- N6 baseline Android instrumentation: 10/10 passed, including Renderer process death/rebind, cancellation, PFD transport and descriptor/resource lifecycle.
- Resize/viewport stress: 30 cycles passed.
- Delayed-render diagnostic: 30 runs passed; 30 `FRAME_BUSY` observations and 30 releases were recorded.
- No test APK or native binary was included in the uploaded test-report artifact; it contains reports and diagnostic logs only.

SINGTO v0 is the Kotlin CPU software rasterizer/test backend used to validate the B3 Renderer boundary. It is not the production native rendering backend. N5 (production SINGTO ARM64 backend build, dependency, feature and license closure) remains a separate B6 gate. Physical N6 remains OPEN / NOT RUN until B14.
