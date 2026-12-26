# RAIN — ภาพรวมโครงการ

> **สถานะปัจจุบัน:** Browser-Centric Reboot ตาม Owner Decision ใน `02_DECISIONS.md §9.1` และลำดับ 4 เฟสตาม `02A_OWNER_DECISION_PHASE_GOVERNANCE.md`. ปัจจุบันอยู่ Phase 1; ยังไม่มีการอนุมัติเริ่ม Phase 2, Phase 3 หรือ Phase 4.

## 1. เป้าหมายผลิตภัณฑ์

RAIN คือ Android Web Browser โดย Browser เป็นแกนหลักของแอปและเป็นเจ้าของวงจรชีวิตการท่องเว็บทั้งหมด ส่วน App เป็น composition root ความสามารถ Download, Player, Offline, Translate และ TTS เชื่อมอยู่ภายใต้ประสบการณ์และ lifecycle ของ Browser ด้วยขอบเขตภายในที่ชัดเจน

RAIN ต้องทำงานบนอุปกรณ์ Android โดยไม่ต้องพึ่ง RAIN server เว็บไซต์เชื่อมต่อกับ Origin Server ตามปกติ

## 2. ทิศทางสถาปัตยกรรม

- Browser เป็นแกนผลิตภัณฑ์และสถาปัตยกรรม ไม่ใช่ Feature Module ใต้ Core
- Hub & Spoke / Core-as-module-hub ไม่ใช่สถาปัตยกรรมเป้าหมายของ Reboot
- App เป็น composition root
- ห้ามเปลี่ยนโครงสร้าง Gradle/module หรือกำหนด Engine backend ก่อนมี Reboot Architecture Spec ที่ Owner อนุมัติ
- การแยก package/module ทำได้เมื่อมีเหตุผลด้าน ownership, testability หรือ build boundaries ที่พิสูจน์ได้ และผ่านการอนุมัติ
- ความสามารถ Download, Player, Offline, Translate และ TTS ต้องมี ownership, lifecycle, permission และ data flow ที่ชัดเจน

## 3. Reference research ownership

- `Firefox-Research-Full.zip`: แหล่งศึกษา Browser UI, navigation, tabs, lifecycle, engine integration, networking, rendering, JavaScript/Web Platform, permissions, storage, security, accessibility และ test strategy
- `RAIN-Research-Full.zip`: ใช้ศึกษา Video/Media Detection, Downloader, transfer lifecycle, file handling และ Player workflow เท่านั้น
- ห้ามใช้ WebView/BrowserActivity ใน RAIN-Research เป็นหลักฐานออกแบบ Browser หรือ Browser Engine
- Phase 1 ศึกษา Firefox archive เพียงชุดเดียว; ห้ามนำ RAIN-Research archive มาปนใน Phase นี้
- Reference archive เป็น APK/decompiled inspection material ไม่ใช่ original source repository หรือ complete source/test project; static inspection ไม่พิสูจน์ runtime behavior

## 4. Existing implementation preservation

งานเดิม เช่น INSEE, SINGTO, Browser Engine, Renderer, Host, IPC และ prototypes ต้องเก็บรักษาไว้ก่อน ห้ามลบหรือทิ้งโดยอัตโนมัติ ก่อนนำกลับมาใช้ต้องทำ inventory, ตรวจ provenance/license, buildability, test evidence และความสอดคล้องกับ Reboot แล้วกำหนด disposition เป็น REUSE, ADAPT, RESEARCH ONLY, REPLACE หรือ RETIRE พร้อมเหตุผลและหลักฐาน

## 5. Phase 1 boundary

Phase 1 เป็น Reverse Engineering / research only:
- ศึกษาทุกไฟล์ใน `Firefox-Research-Full.zip` อย่างเป็นระบบ รวม source/decompiled code ทุกภาษา, build/configuration, resources/assets, scripts, native code, tests/fixtures และ supporting files
- ทำ inventory ครบถ้วนและบันทึกผลรายไฟล์
- ทำ architecture, ownership, dependency, data-flow และ control-flow maps
- แยก VERIFIED, UNVERIFIED และ UNRESOLVED
- อ้างอิง path และ source evidence จริง
- ไม่เขียนหรือแก้ RAIN source code, ไม่เปลี่ยน Gradle/module structure และไม่เริ่ม implementation
- ไม่ใช้ `RAIN-Research-Full.zip` ใน Phase 1

## 6. Development environment constraints

ข้อจำกัดสภาพแวดล้อมที่ Owner ยืนยัน:
- ใช้อุปกรณ์ Android เพียง 1 เครื่อง และใช้ Termux บนอุปกรณ์นั้น
- ไม่มีคอมพิวเตอร์/โน้ตบุ๊ก และไม่มี Android เครื่องที่สอง
- วางแผนงาน build/test ให้ทำได้จาก Android เครื่องเดียว หรือใช้ GitHub Actions/CI ระยะไกลเมื่อเหมาะสม
- ห้ามกำหนด desktop IDE, desktop emulator หรืออุปกรณ์เครื่องที่สองเป็น prerequisite โดยไม่ตรวจสอบและขอ Owner อนุมัติ
- ข้อจำกัดนี้ไม่ลด Quality Gates, Security Checks หรือ acceptance criteria ที่อนุมัติแล้ว

## 7. Fixed product and release constraints

- Application ID: `com.rain.browser`
- คง Android Keystore และ Signing Certificate เดิม
- คง Release Workflow และ updater เดิม
- เป้าหมายรุ่น 1.0.0 จากฐานติดตั้ง 0.1.9 / versionCode 10; versionCode ใหม่ต้องมากกว่า 10
- ต้องติดตั้งทับแอปเดิมได้โดยไม่ uninstall หรือ clear data
- ห้ามสร้าง tag/release, Candidate APK หรือ Official APK และห้ามเผยแพร่ APK โดยไม่มี Owner approval
- ห้ามเปลี่ยน security/privacy invariants, license/provenance gates หรือ quality gates โดยไม่มีอนุมัติ

## 8. สถานะและคำศัพท์

- APPROVED หมายถึง Owner อนุมัติทิศทางหรือเอกสารตามขอบเขตที่ระบุ ไม่ได้อนุมัติสิ่งอื่นโดยอัตโนมัติ
- VERIFIED หมายถึงยืนยันจากหลักฐานที่ตรวจจริงและอ้างอิงได้
- UNVERIFIED หมายถึงพบเบาะแสแต่ยังพิสูจน์กลไก/พฤติกรรมไม่ครบ
- UNRESOLVED หมายถึงยังเข้าถึงหลักฐานไม่ได้หรือมีข้อมูลไม่พอ
- PROTOTYPE ไม่เท่ากับ production-ready
- BUILD PASS ไม่เท่ากับ runtime PASS
- Phase 1 completion ไม่เท่ากับ Reboot Architecture approval หรือ implementation authorization

## 9. Phase sequence and execution governance

RAIN ใช้ลำดับ 4 เฟสเท่านั้น:
1. Phase 1 — Research & Reverse Engineering
2. Phase 2 — Architecture & Structure Planning (B0–B6 เท่านั้น)
3. Phase 3 — Legacy Code Cleanup
4. Phase 4 — Implementation ตาม Blueprint ที่อนุมัติใน Phase 2

รายละเอียด Gate, B0–B6 rules, no-out-of-plan rule, testing cadence, mandatory document/knowledge gate, Task Ledger, Next Action, handover และ emergency recovery อยู่ใน:
- `02A_OWNER_DECISION_PHASE_GOVERNANCE.md`
- `03_PHASE_GOVERNANCE.md`
- `04_EXECUTION_AND_TESTING_RULES.md`
- `05_DOCUMENT_COMPLIANCE_GATE.md`
- `06_HANDOVER_AND_RECOVERY.md`
- `07_TASK_LEDGER_AND_ACCEPTANCE.md`

Phase 2 ต้องสร้าง Architecture & Execution Blueprint ให้ครบก่อน Phase 3. Phase 3 ต้องเสร็จและผ่านการตรวจรับก่อน Phase 4. Testing runs ทำเฉพาะเมื่อจบ B ใน Phase 4 และเมื่อปิด Phase ตามแผนที่อนุมัติ; emergency run ต้องได้รับ Owner approval.

การอนุมัติเอกสาร governance ไม่ได้หมายความว่า Phase 1 ผ่านแล้ว และไม่ได้อนุมัติ architecture, cleanup, implementation, merge, APK หรือ release โดยอัตโนมัติ.
