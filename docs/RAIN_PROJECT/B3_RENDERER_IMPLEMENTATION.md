# B3 Renderer Process and IPC Foundation

**Branch:** `feature/browser-b3-renderer-ipc`  
**Parent:** `feature/browser-b3-foundation`  
**Status:** Implementation added; CI and Android runtime validation pending.  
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
| Protocol validation unit tests | ADDED / CI PENDING | Renderer B3 test workflow |
| Parcelable round-trip and payload bound | ADDED / CI PENDING | Unit test report |
| Isolated service declaration | ADDED / CI PENDING | Android package metadata assertion |
| HELLO/PING/SHUTDOWN round-trip | ADDED / CI PENDING | Android instrumentation result |
| Actual process UID/isolation behavior | NOT RUN | Android runtime evidence |
| Process death and bounded rebind | PARTIAL | Manual bounded restart/new-generation test added; actual OS-level isolated-process kill and automatic recovery test still required |
| Outstanding request/backpressure cap | IMPLEMENTED / CI PENDING | Request-window unit test and supervisor correlation test |
| Request timeout | IMPLEMENTED for PING / CI PENDING | Monotonic deadline expiry test and emulator round-trip |
| Cancellation protocol | IMPLEMENTED for control skeleton / CI PENDING | CANCEL/CANCEL_ACK instrumentation; asynchronous work interruption remains unimplemented because no asynchronous page work exists yet |
| Frame bounds and PFD ownership model | IMPLEMENTED / CI PENDING | 4096 dimension / 32 MiB / RGBA8888 validation, PFD duplication/parcel transfer and idempotent close tests |
| Frame/descriptor transport and exactly-once close | PARTIAL / CI PENDING | PFD duplicate/close and Android Parcel transfer tests; frame descriptor is not yet wired into Messenger frame messages |
| Secret exclusion sentinel scan | NOT IMPLEMENTED | B3-IPC-010 test |
| SINGTO Android smoke | BLOCKED | Separate authorization/provenance and physical runtime |
| INSEE physical runtime / SIGSEGV diagnosis | BLOCKED | Approved delivery route and device execution |

## 3. Explicit boundaries

- This PR does not import or link SpiderMonkey, WebRender or SWGL.
- It does not implement frame transport, DOM, HTML, CSS, layout, paint, network/resource loading or page execution.
- It does not modify application identity/version, signing, keystore, updater or release workflow.
- No native binary or source artifact is uploaded.
- CI emulator success, if obtained, is not physical-device acceptance for the Owner's phone.
- B3 cannot be marked COMPLETE until all required B3 runtime/process/IPC/lifecycle evidence is complete. N4/N6/N9 remain independent mandatory gates.

## 4. CI

The dedicated `.github/workflows/renderer-b3-tests.yml` runs protocol unit tests and Android 16 instrumentation on an emulator. It uploads test reports only; no APK/native binary artifact is published. A workflow result must be matched to the exact tested commit before any test ID is marked PASS.
