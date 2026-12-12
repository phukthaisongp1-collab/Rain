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
