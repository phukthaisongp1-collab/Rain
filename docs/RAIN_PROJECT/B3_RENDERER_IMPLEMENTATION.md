# B3 Renderer Process and IPC Foundation

> **Document status — historical-evidence:** รายงานนี้เป็นหลักฐาน implementation/test ของ Renderer ในสถาปัตยกรรมก่อน Reboot; ใช้ประกอบ Engine inventory และ selective-recovery audit เท่านั้น ไม่ใช่การอนุมัติ reuse หรือ integration.

**Branch:** `feature/browser-b3-renderer-ipc`  
**Parent:** `feature/browser-b3-foundation`  
**Status:** Renderer IPC, SINGTO frame transport, cancellation and OS-level process-death/rebind implementation are CI/Emulator-verified on their recorded exact heads. B3 Phase Validation remains OPEN until the complete B3 implementation (including INSEE runtime) is integrated and the consolidated CI/Emulator gate passes. Physical N4/N6/N9 evidence remains deferred to Final Integrated Acceptance; no device criterion is waived.  
**Scope:** B3-05, B3-06, partial B3-07, partial B3-08.

## 1. Implemented

### Isolated service boundary
- `RendererService` is declared as non-exported in process `:renderer` with `android:isolatedProcess="true"`.
- Service exposes only a Messenger Binder endpoint.
- No Web content, native rendering, network requests, cookies, credentials, Core registry, app database or persistent storage operations are implemented.
- The service is a synthetic control-plane endpoint, not a rendering engine.

### Versioned bounded envelope
`RendererEnvelope` carries:
- Protocol major/minor.
- Message type.
- Session ID.
- Renderer generation.
- Correlation ID.
- Monotonic sequence.
- Payload capped at 64 KiB.

Parcelable decoding checks identifier byte lengths (maximum 512 UTF-8 bytes each) and payload length before allocating their buffers; malformed UTF-8 is rejected. The factory also checks identifier character lengths and payload size before copying. Structural validation rejects unsupported versions/types, blank or oversized identifiers, invalid generations/sequences and oversized payloads.

### Session and replay guard
`RendererSessionGuard` binds one session ID and generation, enforces strictly increasing sequence values, and rejects stale sessions/generations and replayed/out-of-order messages.

### Host supervisor
`RendererSupervisor` owns bind, HELLO handshake, PING/PONG, CANCEL/CANCEL_ACK, SHUTDOWN, unbind and one bounded restart attempt after process/binding death. PING requests have a 10-second monotonic deadline; outstanding requests are capped at 16. Cancellation is idempotent and removes the local correlation before sending CANCEL, so a late response is rejected. Shutdown waits for acknowledgement up to two seconds before forced unbind. Public operations are main-thread confined.

### Tests added
- Unit tests cover structural validation, unknown message type, unsupported major/minor versions, oversized identifiers before parcel allocation, exact payload boundary, oversized payload rejection before copy, parcel round-trip, request cap/deadline/cancellation, descriptor lease duplication/close, frame metadata bounds, stale session/generation and replay/out-of-order sequence.
- Android instrumentation tests check the manifest's isolated-process declaration, exercise HELLO → PING → SHUTDOWN and CANCEL/CANCEL_ACK/stale-generation rejection directly, exercise PFD parcel transfer with independent sender/receiver close ownership, reject malformed frame bounds and duplicate close, exercise the Host supervisor bind → handshake → ping → pong → close path, and verify a bounded manual restart advances generation and rejects further restart attempts.

## 2. Validation state

| Test/requirement | State | Evidence required |
|---|---|---|
| Protocol validation unit tests | PASS — 17/17 RendererProtocolTest; 281/281 total JVM tests | CI Run #49089910106, tested head 5d8301c7e420eec62736e7a3a7157b3f8a75aea5 |
| Parcelable round-trip and payload bound | PASS | CI Run #49089910106 unit-test report |
| Isolated service declaration | PASS — manifest process name and isolated-process flag asserted | CI Run #49089910106, Android instrumentation |
| HELLO/PING/SHUTDOWN round-trip | PASS | CI Run #49089910106, Android instrumentation |
| Actual process UID/isolation behavior | PASS — Emulator instrumentation inspects the isolated Renderer process identity and UID during the process-death scenario | PR #117 exact-head Run #50637090844 |
| Process death and bounded rebind | PASS — OS-level isolated Renderer process kill, Host unavailable callback, bounded automatic rebind, generation advance and successful PING on the new generation | PR #117 exact-head Run #50637090844; physical-device repetition deferred to Final Integrated Acceptance |
| Outstanding request/backpressure cap | PASS — unit-test coverage; physical load limit still unmeasured | CI Run #49089910106 |
| Request timeout | PASS — monotonic request-window deadline unit coverage; end-to-end timeout under process stall remains unverified | CI Run #49089910106 |
| Cancellation protocol | PASS — control CANCEL/CANCEL_ACK and stale-session instrumentation; asynchronous SINGTO render cancellation is implemented in PR #116 and CI passed 14/14 JVM + 7/7 Android instrumentation | CI Run #49920975009; PR #116 |
| Frame bounds and PFD ownership model | PASS — bounds, PFD duplication/parcel transfer and idempotent close tests | CI Run #49089910106 |
| Frame/descriptor transport and exactly-once close | PASS — Messenger/PFD frame delivery, sender/receiver ownership, validation and cleanup tests | CI Runs #49089910106, #49169486234 and #50637090844 |
| Descriptor leak/resource stress | PASS — 50 sequential PFD frame transfers; Host `/proc/self/fd` growth is asserted bounded, Native Heap and throughput are recorded without introducing an unapproved threshold | PR #117 exact-head Run #50637090844 |
| Secret exclusion sentinel scan | PASS — source sentinel found no Cookie, Authorization, Token, Referer or raw request-header identifiers in Renderer source | PR #117 exact-head Run #50637090844 |
| SINGTO CPU/PFD device smoke | HISTORICAL SMOKE PASS — user-reported TECNO LK7 diagnostic 30/30 frames; this does not cover physical cancellation/process-death/leak/resource profiling or final integrated acceptance | Physical diagnostic reported 2026-12-17; all remaining device-only cases deferred to Final Integrated Acceptance |
| INSEE physical runtime / SIGSEGV diagnosis | BLOCKED | Approved delivery route and device execution |

## 3. Explicit boundaries

- This PR does not import or link SpiderMonkey, WebRender or SWGL.
- PFD frame transport and the deterministic CPU rasterizer test backend are implemented in the separate SINGTO workstream; this Renderer foundation does not implement DOM, HTML, CSS, layout, production paint, network/resource loading or page execution.
- It does not modify application identity/version, signing, keystore, updater or release workflow.
- No native binary or source artifact is uploaded.
- CI/Emulator success is not physical-device acceptance for the Owner's phone. Physical N4/N6/N9 remain mandatory at Final Integrated Acceptance.
- B3 cannot be marked COMPLETE until all required B3 runtime/process/IPC/lifecycle evidence is complete. N4/N6/N9 remain independent mandatory gates.

## 4. CI

The dedicated `.github/workflows/renderer-b3-tests.yml` runs protocol unit tests and Android 16 instrumentation on an emulator. It uploads test reports only; no APK/native binary artifact is published. A workflow result must be matched to the exact tested commit before any test ID is marked PASS.
 
### CI evidence update — PR #113 head

GitHub Actions Run [#49089910106](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49089910106), Job 151003845614, tested head 5d8301c7e420eec62736e7a3a7157b3f8a75aea5 and completed SUCCESS:
- Project JVM unit tests: 281/281 passed, zero failures/errors/skips.
- Renderer protocol unit tests: 17/17 passed.
- Android 16 emulator instrumentation: 7/7 passed, zero failures/errors/skips.
- Debug and Android test APK assembly passed; KVM and emulator instrumentation steps passed.
- Test report artifact: [renderer-b3-test-reports](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49089910106/artifacts/16666472957).

This evidence does not establish the actual isolated process UID at runtime or an OS-level process kill/automatic rebind. The current restart instrumentation exercises the supervisor's bounded manual restart and generation advance only.

### Physical SINGTO smoke evidence — 2026-12-17

The user reported the N6 standalone diagnostic on TECNO LK7 passed the isolated Renderer handshake and 30/30 PFD frame transfers, including metadata, RGBA bytes and increasing sequence. The pasted per-frame log contains two consecutive 2x2 frames (26 and 27), so strict 2x2/3x1 alternation is NOT claimed. This closes the physical smoke/readback scope of that diagnostic only; it does not close cancellation, process death, descriptor leak, long-duration memory or throughput acceptance.


### Cancellation CI evidence — PR #116

GitHub Actions Run [#49920975009](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49920975009) tested PR #116 head `90cfbd0e1690cef65049d6c699bd153924489a76` and completed SUCCESS:
- JVM tests: 14/14 passed.
- Android instrumentation baseline: 7/7 passed, including `RendererCancellationInstrumentationTest`.
- Resize 30-cycle and deliberate 500 ms delay diagnostic tasks passed.
- Baseline diagnostic: 0 FRAME_BUSY; all recorded task exit codes were 0.

This is emulator/CI evidence, not physical-device cancellation acceptance.

### OS-level process death follow-up — PR #117

PR [#117](https://github.com/phukthaisongp1-collab/Rain/pull/117) adds an instrumentation test that kills the isolated `:renderer` OS process, then asserts Host notification, bounded automatic rebind, generation advancement and successful PING on the new generation. Exact-head CI is pending. No process-death PASS is claimed yet.


### B3 lifecycle/resource/security follow-up — PR #117

PR [#117](https://github.com/phukthaisongp1-collab/Rain/pull/117) adds:
- `RendererProcessDeathInstrumentationTest`: OS-level kill of the isolated `:renderer` process, Host death notification, bounded automatic rebind, new generation and successful PING.
- `RendererDescriptorLeakInstrumentationTest`: 50 sequential PFD frame transfers, Host `/proc/self/fd` count before/after, Native Heap readings and measured frame throughput. The test asserts bounded Host descriptor growth; heap/throughput are recorded without an unapproved performance threshold.
- `.github/scripts/check-renderer-secret-exclusion.sh`: source sentinel for forbidden credential/request-header identifiers in Renderer Kotlin files.

Historical Run [#49927379970](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49927379970) was an earlier partial run. It is superseded by exact-head Run [#50637090844](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50637090844), which completed SUCCESS on `3fbc83bea80c6f19dd3fca33bba1c53594eec403`. The completed workflow ran the secret-exclusion sentinel, JVM/unit suites, Android 16 Emulator instrumentation, OS-level isolated Renderer process death/rebind and 50-cycle descriptor-leak stress. This closes the recorded CI/Emulator implementation checks on that exact head only; physical-device process-death, cancellation and resource profiling remain deferred to Final Integrated Acceptance.

## 9. Main-only integration and exact-main validation — 2026-12-22

The Renderer B3 implementation was integrated selectively into main commit `e5f8a2314ed30d357a2c24066eac6ff345db49df`. The current Compose/Hilt launcher, updater/FileProvider and release configuration were preserved. The integration adds the isolated Renderer service, typed bounded Messenger protocol, Supervisor/reconnect lifecycle, PFD frame transport, descriptor leases, cancellation/resource guards, display-list codec and SINGTO CPU test backend.

Validation:
- [Renderer B3 IPC Tests #50948357736](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357736), job `157281329239`: SUCCESS; 68 unit tests passed; 17 instrumentation tests had 16 PASS, 0 FAIL and one intentional skip because diagnostics were disabled in the default debug variant.
- The skipped delayed-render diagnostic was exercised in [SINGTO/N6 #50948357906](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357906) with diagnostics enabled and 500 ms release delay; it passed 30/30 runs.
- Android Build #50948357923 / job `157281330964` also passed 68 unit tests, 15 Android instrumentation tests and Android 16 install/launch smoke.
- SINGTO/N6 baseline passed 10/10, including process death/rebind, cancellation, PFD and descriptor lifecycle.

The result closes B3 Renderer/IPC foundation validation only. It does not claim production browser rendering, a production native SINGTO backend, physical-device N6 acceptance or B14 Product Acceptance.
