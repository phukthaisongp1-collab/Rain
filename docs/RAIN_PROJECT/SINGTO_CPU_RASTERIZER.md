# SINGTO v0 — CPU Software Rasterizer

**Implementation branch:** `feature/browser-b3-singto-cpu-rasterizer`  
**Base:** `feature/browser-b3-renderer-ipc`  
**Status:** CPU rasterizer v0 and bounded PFD frame readback implemented. CI Run `49117261677` passed on code SHA `0d74f92cab47ace87f24c1eb93112a4b1e82cd50`: 10 JVM pixel tests and 4 Android 16 emulator PFD instrumentation tests passed; Android build/assemble and KVM checks passed. Physical-device N6 acceptance remains open.  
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
- Android instrumentation tests for PFD Parcel transfer, byte-for-byte readback and ownership cleanup.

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

## 4. Transport contract

`RasterFramePfdTransport` creates an Android pipe and writes immutable raster bytes directly from the frame backing buffer on a dedicated daemon thread, avoiding a second full-frame allocation. The control Messenger remains bounded and does not carry frame bytes. `RendererFrameEnvelope` carries dimensions, stride, pixel format, sequence, generation, exact byte length and the PFD.

`FrameTransfer.awaitWrite` allows a producer to observe completion or write failure without blocking the UI thread. The receiver validates metadata and reads until EOF; it must also verify that the number of bytes read equals `byteLength`.

This implementation verifies CPU framebuffer-to-PFD transport and Android Parcelable descriptor ownership. It does not yet wire the frame envelope into a production Messenger render response or cause the isolated Renderer service to produce HTML/CSS frames. It is therefore not full Browser rendering or service-level render command integration.

## 5. Tests

JVM pixel tests cover exact fill, golden buffer, clipping, clip reset, alpha compositing, out-of-bounds drawing, immutability and allocation limits.

Android instrumentation tests cover:
- CPU frame bytes transferred through a PFD embedded in a Parcelable envelope.
- Sender descriptor close does not invalidate the receiver descriptor.
- Exact byte-for-byte readback, metadata, stride and sequence/generation.
- Transport close closes outstanding descriptors and terminates a blocked writer.
- Invalid sequence and generation are rejected.
- The provisional one-frame in-flight cap is enforced.

CI evidence: Run `49117261677`, Job `151090364105`, tested SHA `0d74f92cab47ace87f24c1eb93112a4b1e82cd50`; JVM suite 10/10 passed and Android 16 emulator instrumentation 4/4 passed with zero failures/errors/skips. Android debug/test-target assembly and KVM acceleration checks also passed. Emulator results are supporting evidence only; they do not replace physical TECNO LK7 acceptance.

## 6. Remaining N6 acceptance

N6 remains OPEN until:
- The isolated Renderer process is wired to a production render request/response path.
- Frame transport is exercised through actual Messenger/Binder process communication, not only Parcelable/PFD instrumentation.
- Descriptor ownership, cancellation, process death and leak behavior pass on device.
- Resize/viewport lifecycle is covered.
- Pixel correctness after the full Android transport path is verified.
- TECNO LK7 physical runtime evidence is recorded.

No APK/native binary is published by this work.
