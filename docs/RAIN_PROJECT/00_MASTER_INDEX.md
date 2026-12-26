# RAIN — เอกสารโครงการฉบับหลัก

> **สถานะ ณ 26 ธันวาคม 2026:** Browser-Centric Reboot ได้รับอนุมัติตาม `02_DECISIONS.md §9.1`. ลำดับโครงการ 4 เฟสและกฎควบคุมงานได้รับการบันทึกใน `02A_OWNER_DECISION_PHASE_GOVERNANCE.md`. ปัจจุบันอยู่ที่ Phase 1 — Firefox Reverse Engineering; Phase 1 ยังไม่ถูกประกาศว่าผ่าน.

**Repository:** phukthaisongp1-collab/Rain  
**Branch เอกสารหลัก:** `main` เท่านั้น  
**Application ID:** `com.rain.browser`

## Current checkpoint

- **Project direction:** Browser-Centric Reboot — APPROVED.
- **Phase 1:** Firefox Reverse Engineering — แผนอยู่ใน [PHASE_1_FIREFOX_REVERSE_ENGINEERING.md](PHASE_1_FIREFOX_REVERSE_ENGINEERING.md); research execution/closure ยังต้องมีหลักฐานจริง.
- **Phase 2:** Architecture & Structure Planning — NOT STARTED; ต้องรอ Phase 1 acceptance.
- **Phase 3:** Legacy Code Cleanup — NOT STARTED; ต้องรอ Phase 2 Blueprint approval.
- **Phase 4:** Implementation — NOT STARTED; ต้องรอ Phase 3 acceptance.
- **B0–B6:** กรอบ B ปัจจุบันสำหรับ Phase 2 planning และ Phase 4 implementation; ห้ามมี B7 หรือสูงกว่า.
- **Legacy engine work:** PRESERVE จนกว่า Phase 3 cleanup manifest จะได้รับอนุมัติ; disposition ต้องมีหลักฐาน.
- **Implementation:** NOT AUTHORIZED at current checkpoint.

## อ่านเอกสารตามลำดับ

### Governance and authority
1. [ภาพรวมโครงการ](01_PROJECT.md)
2. [Owner Decisions และข้อกำหนดกลาง](02_DECISIONS.md)
3. [Owner Decision Addendum — Four-Phase Governance](02A_OWNER_DECISION_PHASE_GOVERNANCE.md)
4. [Phase Governance — 4 Phases](03_PHASE_GOVERNANCE.md)
5. [Execution, Scope Control & Testing Rules](04_EXECUTION_AND_TESTING_RULES.md)

### Worker onboarding and continuity
6. [Mandatory Project Document & Knowledge Gate](05_DOCUMENT_COMPLIANCE_GATE.md)
7. [Developer Handover & Emergency Recovery](06_HANDOVER_AND_RECOVERY.md)
8. [Task Ledger, Next Action & Acceptance](07_TASK_LEDGER_AND_ACCEPTANCE.md)

### Research, architecture and protected requirements
9. [Phase 1 — Firefox Reverse Engineering](PHASE_1_FIREFOX_REVERSE_ENGINEERING.md)
10. [Architecture & Execution Blueprint Template — Phase 2](11_ARCHITECTURE_EXECUTION_BLUEPRINT_TEMPLATE.md)
11. [Release, Update และ Security](08_RELEASE_SECURITY.md)
12. [Quality, Testing และ Acceptance](10_QUALITY.md)

## Document authority and applicability

- `02_DECISIONS.md` เป็น authority สำหรับ Owner decisions เดิมและ fixed project constraints
- `02A_OWNER_DECISION_PHASE_GOVERNANCE.md` เป็น Owner-approved addendum และมีผลเหนือข้อความเก่าที่ขัดแย้งในเรื่อง phase sequence, B0–B6 ceiling, testing cadence, mandatory knowledge gate และ handover/recovery
- เอกสาร 03–07 กำหนดขั้นตอนปฏิบัติตาม addendum
- เอกสาร 11 เป็น template เท่านั้น ไม่ใช่ Architecture approval และไม่อนุญาตให้เริ่ม implementation
- เอกสาร Phase 1 เป็นข้อกำหนดวิจัยปัจจุบันจนกว่าจะมี Owner-approved revision
- เอกสารที่ไม่อยู่ในรายการ canonical หรือถูกระบุ superseded/historical ไม่ใช่คำสั่งปัจจุบัน เว้นแต่ Owner ระบุให้ใช้เป็น historical evidence

## กฎสำคัญ

- เอกสารโครงการฉบับปัจจุบันต้องอยู่บน `main` ตาม MAIN ONLY policy; ห้ามสร้าง documentation branch
- ห้ามแก้เอกสารโดยไม่มี Owner approval ที่ชัดเจนและล่วงหน้า
- ห้ามเริ่มเฟสถัดไปก่อนผ่าน Gate ของเฟสปัจจุบัน
- ห้ามทำงานนอก approved plan; ต้องยื่น Change Request และรอ Owner approval
- Phase 1 ใช้ `Firefox-Research-Full.zip` เป็นแหล่งศึกษาเพียงชุดเดียว; `RAIN-Research-Full.zip` สงวนไว้สำหรับ Video/Media Detection, Downloader และ Player
- ห้ามใช้ RAIN-Research WebView/BrowserActivity เป็นหลักฐานสำหรับ Browser Engine
- ทุกข้อสรุปจาก research ต้องแยก VERIFIED, UNVERIFIED และ UNRESOLVED พร้อม source path/หลักฐาน
- Testing runs ทำเฉพาะ B close และ Phase close ตามแผน; emergency run ต้องได้รับ Owner approval
- ผู้ทำงานทุกคนต้องผ่าน Mandatory Project Document & Knowledge Gate
- การเปลี่ยนผู้ทำงานต้องใช้ Task Ledger, Next Action Card และ Handover/Recovery process
- Security/privacy, license/provenance, quality, app identity, data-preserving update, signing/keystore และ release safety ยังคงมีผล

## Evidence and reporting

หาก archive หรือไฟล์ใดเข้าถึงไม่ได้ ให้บันทึก UNRESOLVED / BLOCKED พร้อมระบุ path และเหตุผล ห้ามเดาเนื้อหาจากชื่อไฟล์หรือ README และห้ามกล่าวว่า Phase, B หรือ Gate ผ่านหากไม่มีหลักฐานตรวจสอบได้.
