# SINGTO v0 — CPU Software Rasterizer

**Implementation branch:** `feature/browser-b3-singto-cpu-rasterizer`  
**Base:** `feature/browser-b3-renderer-ipc`  
**Status:** CPU rasterizer v0 implemented; targeted JVM pixel-test CI passed on implementation SHA `ee177e0f90f39d674e9809725d1aa1c1419b6631`; PR review and N6 Android integration remain pending.  
**Owner decision:** CPU Software Rasterizer first; Android OpenGL ES is deferred as a future accelerated backend.

## 1. Scope

This work implements a RAIN-owned deterministic CPU rasterizer as the first SINGTO backend. It does not import or depend on Firefox, GeckoView, WebRender, SWGL, SpiderMonkey, or external rendering libraries.

Included in v0:
- Backend-neutral immutable Display List.
- RGBA8888 sRGB frame output with premultiplied alpha.
- Solid rectangle fill.
- Surface clipping and one active rectangular clip, with explicit reset.
- Deterministic integer alpha compositing.
- Bounded frame dimensions and allocation size.
- Pixel-level unit tests suitable for headless CI.

Deferred:
- Text shaping/font rendering and Thai glyph layout.
- Image decoding and image drawing.
- Nested clip stack, paths, gradients, filters and shadows.
- Layout, DOM, CSS and HTML parsing.
- Scrolling, animation, dirty rectangles, tile rasterization and SIMD.
- Android OpenGL ES backend.
- Android Frame Readback / PFD transport integration.

## 2. Pixel contract

- Channel order: R, G, B, A.
- Channel space: sRGB encoded channel values.
- API input colors: straight alpha.
- Framebuffer output: premultiplied alpha.
- Pixel stride: tightly packed, `width * 4` bytes.
- Row order: top to bottom.
- Rectangles: integer device-pixel coordinates; right and bottom are exclusive.
- Alpha compositing: source-over with integer round-to-nearest arithmetic; no floating-point operations in the raster loop.
- Initial framebuffer: transparent black.

This contract is internal to SINGTO v0. The existing B3 `RendererFrameEnvelope` declares RGBA8888 but does not yet carry the alpha/color-space metadata; the frame bridge must explicitly map and validate this contract before PFD transport is enabled.

## 3. Resource bounds

- Maximum width: 4096 pixels.
- Maximum height: 4096 pixels.
- Maximum framebuffer allocation: 32 MiB.
- Stride: exactly `width * 4`.
- Dimensions and allocation are validated before allocation.
- Frame pixel access returns defensive copies; the frame does not expose its mutable backing array.

## 4. Rendering model

The Display List is an immutable ordered sequence of:
- `FillRect(rect, color)`
- `SetClip(rect)`
- `ClearClip`

The CPU backend executes commands in order. Each clip is intersected with surface bounds and applies to following draw commands until replaced or cleared. Rectangle edges are half-open to avoid ambiguity at adjacent pixel boundaries.

The design keeps the Display List independent of the rasterizer implementation so a future GLES backend can consume the same scene commands. GLES is not implemented or selected as a dependency in v0.

## 5. Tests

The v0 unit suite checks:
- Exact solid-fill pixel values and row/stride layout.
- Clip behavior and clip reset.
- Deterministic source-over alpha blending.
- Out-of-surface drawing.
- Frame immutability/defensive copies.
- Invalid dimensions and allocation bounds.
- Pixel-content equality.

Targeted CI evidence: workflow run `49115094223` / job `151083452015` completed successfully on implementation SHA `ee177e0f90f39d674e9809725d1aa1c1419b6631` using `:app:testDebugUnitTest --tests com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizerTest`. The first attempt exposed an incorrect expected byte-length value in the test (12 instead of 24); the fixture expectation was corrected, and the succeeding run passed.

These host/JVM tests establish deterministic CPU output only. They do not establish Android rendering, PFD descriptor lifecycle, Renderer process transport, device performance, or physical-device acceptance.

## 6. Remaining N6 work

N6 remains OPEN until the implementation is integrated with Android frame readback and PFD transport, and the required physical-device tests pass:
- Renderer Frame Envelope mapping including pixel-format/alpha semantics.
- Bounded producer/consumer framing and exact byte-length validation.
- Descriptor ownership, cancellation, close, process death and leak behavior.
- Pixel correctness after Android transport.
- Resize/viewport lifecycle.
- TECNO LK7 physical runtime evidence.

CI PASS or emulator PASS cannot replace the physical-device N6 evidence. No native binaries are published or uploaded by this work.
