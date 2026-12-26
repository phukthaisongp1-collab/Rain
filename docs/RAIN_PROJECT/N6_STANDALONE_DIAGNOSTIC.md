# N6 Standalone SINGTO Diagnostic

> **Document status — historical-evidence:** เอกสาร diagnostic นี้เป็นหลักฐานเครื่องมือทดสอบของงานเดิม ไม่ใช่ข้อกำหนด production architecture หรือการอนุมัติเปลี่ยน release/build configuration.

## Purpose

Provide a launcher-startable diagnostic APK for TECNO LK7 when ADB / AndroidJUnitRunner cannot be used. The diagnostic is isolated to the `n6Diagnostic` build type and does not add an entry point to the production manifest.

## Runtime checks

- Bind to the real isolated `RendererService` and complete its Messenger handshake.
- Submit 30 render requests, alternating 2x2 and 3x1 viewports.
- Read each returned frame through the PFD-backed `RendererFrameEnvelope`.
- Validate dimensions, stride, byte length, positive renderer generation, monotonic frame sequence, and every opaque RGBA pixel.
- Close each received frame descriptor after reading.
- Close the supervisor when the run completes or fails.

## Explicit limitations

This is an on-device smoke/transport diagnostic, not a replacement for the full AndroidJUnitRunner suite. It does not claim to verify forced writer-delay / FRAME_BUSY behavior, cancellation races, renderer process death/restart, descriptor leak counts, long-duration memory use, or throughput. Those remain NOT RUN on the physical device until a permitted test route exists.

The result shown by this screen is a runtime result from the current installed diagnostic APK only. It must not be represented as a complete B3/N6 acceptance PASS.

## Build

Build only the diagnostic variant; do not build or publish a release:

```bash
./gradlew :app:assembleN6Diagnostic -PrainIpcDiagnostics=true
```

The diagnostic launcher is included only by `app/src/n6Diagnostic/AndroidManifest.xml` and its Activity source set. The production application ID and signing configuration are unchanged.

## Follow-up — cancellation race hardening

Branch: `feature/browser-b3-n6-cancellation-race`

The cancellation path now:
- Records cancelled request IDs for a bounded 10-second late-response window.
- Drops and closes a PFD frame that arrives after its request was cancelled instead of treating that expected race as a renderer protocol failure.
- Marks an active render request as cancelled in the isolated service and discards the rasterized result before PFD transfer when cancellation wins the race.
- Exposes `cancelActiveRender()` for the current single in-flight render and reports the cancellation acknowledgement to listeners.
- Adds `RendererCancellationInstrumentationTest`, which cancels a large in-flight render, asserts no late frame is delivered, and verifies the renderer session still answers PING.

The test is included in the SINGTO CI instrumentation suite. Until the corresponding workflow run completes successfully, this change is **implemented but unverified**. Emulator instrumentation is not physical-device acceptance.

## Physical-device evidence — 2026-12-17

The user ran the N6 standalone diagnostic on the TECNO LK7 and reported:
- Isolated Renderer handshake: PASS.
- PFD frame transfers: 30/30 PASS. The pasted per-frame output includes two consecutive 2x2 frames (26 and 27); strict 2x2/3x1 alternation is not claimed.
- PFD frame transfers: PASS.
- Frame metadata, RGBA pixel bytes and monotonically increasing sequence: PASS.

This closes the reported physical-device smoke/readback run. The diagnostic itself explicitly excludes cancellation, process death/restart, descriptor leak counts, long-duration memory and throughput profiling. Those remain open until separately tested.

## 5. Main-only N6 diagnostic validation — 2026-12-22

The N6 diagnostic build and test suite were validated on the exact B3 main source commit `e5f8a2314ed30d357a2c24066eac6ff345db49df` by [SINGTO CPU Rasterizer Tests #50948357906](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357906), job `157281330142` (SUCCESS).

The Emulator baseline passed 10/10 instrumentation tests, including isolated Renderer process death/rebind and PFD/resource lifecycle. The resize test completed 30 cycles; the 500 ms delayed-render diagnostic completed 30 runs with 30 `FRAME_BUSY` observations and 30 releases. The uploaded `singto-cpu-rasterizer-test-reports` artifact contains test reports/logs only; it contains no APK or native binary.

This closes the B3 Emulator N6 diagnostic scope only. Physical-device N6 remains OPEN / NOT RUN and is deferred to B14 Final Integrated Acceptance. No diagnostic APK was transferred to the Owner's phone.
