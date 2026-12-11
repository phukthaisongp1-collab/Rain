# RAIN Browser

## เอกสารหลักของโครงการ

[RAIN Browser — Master Development Plan v1.0.0 (Revised Edition)](docs/RAIN_BROWSER_MASTER_PLAN.md)

เอกสารนี้เป็นแหล่งอ้างอิงหลักของโครงการ RAIN Browser Greenfield Rewrite ครอบคลุม Product Scope, Architecture, Data Continuity, Security, CI/CD, Execution Phases และ Release Acceptance

**สถานะ: Pending CEO Approval**

การเผยแพร่เอกสารนี้ใน Repository เป็นการกำหนดเอกสารอ้างอิงหลัก ไม่ใช่การอนุมัติ Master Plan และไม่ใช่คำสั่งเริ่ม Phase 0 หรือเริ่มพัฒนา

ข้อกำหนดสำคัญ:
- ห้ามเปลี่ยน Application ID, Android Keystore, Signing Certificate หรือ Release Workflow โดยไม่ได้รับอนุมัติ
- ห้าม Merge PR หรือเผยแพร่ Official APK โดยไม่ได้รับอนุมัติ
- ห้ามลบหรือ Reset ข้อมูลผู้ใช้โดยไม่ได้รับอนุมัติ
- ห้ามพัฒนา Feature โดยไม่มี Specification ที่ได้รับอนุมัติ
- เอกสาร License และ Copyright Notices ของ Third-party dependencies ต้องเก็บรักษาไว้

## สถานะและการส่งต่องาน

[Project Handoff — สถานะล่าสุดและกติกาการส่งต่องาน](docs/PROJECT_HANDOFF.md)

ต้องอัปเดตเอกสารส่งต่องานและเอกสารของโมดูลที่เกี่ยวข้อง **ทุกครั้งหลังมีการเปลี่ยนแปลง** ไม่รอจนจบ Phase หรือจบแชต โดยตรวจ Branch, Commit และ CI จาก GitHub ก่อนเริ่มงานต่อทุกครั้ง
