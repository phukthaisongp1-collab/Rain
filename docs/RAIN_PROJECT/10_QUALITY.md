# RAIN — Test Strategy และ Acceptance Criteria

## 1. Evidence rules

- ทุกผลทดสอบต้องระบุ exact commit SHA, workflow/run ID, test scope, result และ artifact
- ห้ามย้ายผล PASS จาก commit หนึ่งไปอ้างอีก commit
- Source inspection ไม่ใช่ runtime test
- Build success ไม่ใช่ runtime success
- Emulator/instrumentation ไม่ใช่ physical-device acceptance
- CI pass ไม่ได้ยืนยัน website compatibility, product parity หรือ owner acceptance
- ระบุ UNKNOWN / NOT RUN / NOT VERIFIED แทนการเดา

## 2. Core acceptance

- เพิ่ม/ถอด module ได้โดยไม่แก้ Core
- Core ไม่ hard-code module list
- Feature-to-feature direct dependency ไม่มี
- Contracts/events มี version/type/provenance และ bounded payload
- Timeout, cancellation, backpressure และ failure isolation ผ่าน tests
- Sensitive headers/credentials ไม่อยู่ใน Core payload
- Debug modules ไม่อยู่ใน Release build

## 3. Browser Engine acceptance

### Native gates

| Gate | ต้องพิสูจน์ |
|---|---|
| N3 | INSEE ARM64 library และ RAIN JSAPI harness build/link |
| N4 | Android runtime, global/realm lifecycle, GC/thread/shutdown, crash-free smoke |
| N5 | SINGTO ARM64 build และ dependency/feature/license closure |
| N6 | Android rendering, frame readback, pixel correctness และ PFD transport end-to-end |
| N7 | Parser differential corpus และ encoding/tree-construction correctness |
| N9 | รวม N4 + N6 + required regression/security/performance evidence |

### Browser product acceptance

- URL/search resolution, navigation, redirects, tabs, session restore
- HTML/DOM/CSS/layout/rendering และ JavaScript runtime ที่ผ่าน compatibility profile
- Origin isolation, permissions, storage, private profile, network policy
- Thai text shaping, fonts, Unicode, viewport, scrolling, input, accessibility
- Renderer crash/restart และ Host/tab isolation
- Website tests ต้องรันใน RAIN app จริง; ห้ามอ้างผลจากการดูหน้าเว็บภายนอกแทน

B3–B5 prototypes ไม่ถือว่าเป็น production browser acceptance

## 4. Downloader acceptance

- Detection provenance, active tab/page association, deduplication, stale candidate rejection
- User selection/confirmation ก่อน enqueue
- Direct range/resume/cancel/retry และ redirect isolation
- HLS variant/audio/subtitle mapping, segment integrity และ recovery
- Queue state machine transactional และ lifecycle-safe
- UIDT/background/process-death/reboot tests
- Audio byte/container matrix; DASH เฉพาะ approved subset
- SSRF/private IP, DNS rebinding, path traversal, MIME spoof, corrupt file, token leakage tests
- Generic browser file/APK download และ website playback ต้องไม่ regression
- READY ต้องผ่าน validation จริง

## 5. Player / Offline acceptance

- Online takeover เฉพาะ source ที่ผูก active video/session และ validate แล้ว
- Actual first-frame/audio-progress evidence ก่อน pause website player
- หาก fail ต้อง restore website playback
- Online/Offline ใช้ shared Player เดียว
- Offline Save แยกจาก playback buffer และทำงานต่อเมื่อ user เลือก
- Retention ~24h ตาม policy ล่าสุด
- Protected/unsupported/expired/unauthorized ต้อง fail closed
- Background, lifecycle, process death, storage exhaustion และ file integrity tests

## 6. Release / Update acceptance

- ตรวจ package ID, version metadata, APK SHA-256 และ signing fingerprint
- physical install-over จาก version ที่ติดตั้งจริงโดยไม่ uninstall/clear data
- ตรวจ data continuity, app launch, updater และ failure recovery
- public release ต้องผ่าน third-party license/source obligations review
- ห้ามสร้าง Candidate/Official APK หรือเผยแพร่ release โดยไม่มี approval

## 7. Evidence snapshot ที่ยืนยันได้ในเอกสาร

- INSEE N3: Run 48873988533, commit 102cc320f93f59b42b6c0884cb6f33dc767015a7 — build + JSAPI compile/link pass
- SINGTO N5: Run 48867354212, commit e450b6364db9d2a316c6681d6acb110aec941331 — ARM64 build/feature closure pass; not N6
- HTML parser N7: Run 48874151382, commit 4789023268d0f9ad891d6afdf8957772df745341 — 8,896 pass, 0 fail, 0 skipped; test-only
- INSEE N4: Termux Android 16 smoke failed with SIGSEGV during first global/realm creation; root cause unknown
- N6: no successful Android render/readback/PFD end-to-end pass established

ตัวเลข/Run IDs ข้างต้นเป็นหลักฐานของ exact commit และ scope ที่ระบุเท่านั้น ต้องตรวจ Actions ก่อนนำไปใช้เป็นสถานะสด

## 8. Browser B2 — architecture specification acceptance

B2 is a documentation/design gate. Its acceptance does not require N4/N6 runtime success; those are separate native feasibility gates and feed N9. B2 acceptance is limited to the architecture and implementation plan.

| Criterion | Required record | Result |
|---|---|---|
| Product/process topology | Host in primary app process; isolated Renderer per live top-level tab; no privileged fallback | PASS — documented in Browser §13 |
| IPC/PFD contract | AIDL v1 unchanged; typed bounded control messages; 16 KiB control cap; 8 KiB URL cap; bounded PFD streams; ownership and validation | PASS — documented |
| INSEE lifecycle | SpiderMonkey candidate/revision; runtime/context/thread/realm ownership; task/microtask scheduling; GC, cancellation and shutdown | PASS — architecture defined; JNI implementation remains N4/B6 |
| SINGTO rendering | WebRender/SWGL candidate; RAIN-owned DOM/CSS/layout display-list producer; render-thread/readback normalization; existing PFD boundary | PASS — architecture defined; Android readback remains N6 |
| Parser/CSS/layout disposition | Retain B3/B4/B5 prototypes as bounded baselines; explicit retain/adapt/defer decisions | PASS — documented |
| Network/storage/permissions | Host-only broker authority; origin/profile partition; strict TLS; disabled capabilities until tested; credential-free IPC/Core | PASS — documented |
| Toolchain/reproducibility | Pinned feasibility inputs and explicit SDK/action pinning limitations | PASS — documented |
| Performance/resource budgets | Measurement method and required dimensions; no invented numeric budgets | PASS — documented |
| Verification and authorization | Test strategy, evidence boundaries, residual risks, N4/N6/N9 and B6 gates kept separate | PASS — documented |

**B2 result: DONE — architecture specification only.** This is not source-import approval, production readiness, runtime acceptance, or authorization to start B6. N4, N6 and N9 retain their independent status.
