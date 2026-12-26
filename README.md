# RAIN

> **สถานะปัจจุบัน:** Browser-Centric Reboot ได้รับอนุมัติแล้วตาม `docs/RAIN_PROJECT/02_DECISIONS.md §9.1`. โครงการใช้ลำดับ 4 เฟสตาม Owner Decision Addendum; ปัจจุบันอยู่ที่ Phase 1 — Firefox Reverse Engineering. ยังไม่มีการอนุมัติเริ่ม Phase 2 planning, Phase 3 cleanup หรือ Phase 4 implementation.

## เอกสารหลัก

- [Master Index](docs/RAIN_PROJECT/00_MASTER_INDEX.md)
- [ภาพรวมโครงการ](docs/RAIN_PROJECT/01_PROJECT.md)
- [Owner Decisions และข้อกำหนดกลาง](docs/RAIN_PROJECT/02_DECISIONS.md)
- [Owner Decision Addendum — Four-Phase Governance](docs/RAIN_PROJECT/02A_OWNER_DECISION_PHASE_GOVERNANCE.md)
- [Phase Governance — 4 Phases](docs/RAIN_PROJECT/03_PHASE_GOVERNANCE.md)
- [Execution, Scope Control & Testing Rules](docs/RAIN_PROJECT/04_EXECUTION_AND_TESTING_RULES.md)
- [Mandatory Project Document & Knowledge Gate](docs/RAIN_PROJECT/05_DOCUMENT_COMPLIANCE_GATE.md)
- [Developer Handover & Emergency Recovery](docs/RAIN_PROJECT/06_HANDOVER_AND_RECOVERY.md)
- [Task Ledger, Next Action & Acceptance](docs/RAIN_PROJECT/07_TASK_LEDGER_AND_ACCEPTANCE.md)
- [Phase 1 — Firefox Reverse Engineering](docs/RAIN_PROJECT/PHASE_1_FIREFOX_REVERSE_ENGINEERING.md)
- [Architecture & Execution Blueprint Template — Phase 2](docs/RAIN_PROJECT/11_ARCHITECTURE_EXECUTION_BLUEPRINT_TEMPLATE.md)
- [Release และ Security](docs/RAIN_PROJECT/08_RELEASE_SECURITY.md)
- [Quality และ Acceptance](docs/RAIN_PROJECT/10_QUALITY.md)

## Current phase sequence

1. **Phase 1 — Research & Reverse Engineering:** ศึกษา `Firefox-Research-Full.zip` ให้ครบถ้วนและผ่าน research closure gates
2. **Phase 2 — Architecture & Structure Planning:** วางสถาปัตยกรรมและโครงสร้างใหม่ แบ่งเป็น B0–B6 เท่านั้น
3. **Phase 3 — Legacy Code Cleanup:** เคลียร์โค้ดเดิมตาม approved cleanup manifest
4. **Phase 4 — Implementation:** พัฒนาตาม Blueprint และ B0–B6 ที่ Owner อนุมัติ

ห้ามข้ามเฟส ห้ามทำงานนอกแผน และห้ามเริ่มเฟสถัดไปก่อนผ่าน Gate ของเฟสปัจจุบัน

## Phase 1 boundary

Phase 1 เป็นการศึกษา `Firefox-Research-Full.zip` อย่างละเอียดทุกไฟล์เพื่อทำความเข้าใจโครงสร้างและพฤติกรรมจากหลักฐานจริงเท่านั้น ไม่ใช่การเริ่มเขียน RAIN และไม่ใช้ `RAIN-Research-Full.zip` ใน Phase นี้

งาน INSEE, SINGTO, Renderer, Host, IPC และ Engine prototype เดิมต้องเก็บรักษาไว้ก่อน การนำกลับมาใช้ต้องผ่าน inventory, provenance/license, build/test evidence และ disposition review ตาม Owner Decision §9.1.

## Mandatory controls

- ห้ามทำงานนอก approved plan; การเปลี่ยนแปลงต้องผ่าน Change Request และ Owner approval
- Phase 2 ต้องจัดทำ Architecture & Execution Blueprint ให้ครบถ้วนก่อนอนุมัติ Phase 3
- Testing runs ทำเฉพาะเมื่อจบ B ใน Phase 4 และเมื่อปิด Phase เท่านั้น เว้นแต่ Owner อนุมัติ emergency run
- ผู้ทำงานทุกคนต้องผ่าน Mandatory Project Document & Knowledge Gate ก่อนเริ่มงาน
- ต้องมี Task Ledger, Next Action Card, Checkpoint, Work Journal, Acceptance Record และ Handover/Recovery process
- ผู้ทำงานใหม่ต้องตรวจสอบ Repository และหลักฐานจริง ห้ามเชื่อคำกล่าวอ้างว่าอ่าน/ทำ/ทดสอบแล้วโดยไม่มีหลักฐาน

## Protected app and release requirements

- Application ID: `com.rain.browser`
- Android Keystore และ Signing Certificate เดิม
- Release Workflow และ updater เดิม
- ต้องติดตั้งทับแอปเดิมได้โดยไม่ uninstall หรือ clear data
- ห้าม Merge PR, สร้าง tag/release หรือเผยแพร่ APK โดยไม่มี Owner approval
- ห้ามลบ source code, source branches หรือหลักฐานต้นฉบับนอกขอบเขตที่ Owner อนุมัติ
- ห้ามนำ third-party source/dependencies/assets/native binaries มาใช้โดยไม่ผ่าน license, provenance, dependency closure และ security gates

กฎและคำตัดสินฉบับเต็มอยู่ในเอกสาร canonical ที่ระบุใน Master Index.
