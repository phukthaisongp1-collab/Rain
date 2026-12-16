# N6 Standalone SINGTO Diagnostic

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
