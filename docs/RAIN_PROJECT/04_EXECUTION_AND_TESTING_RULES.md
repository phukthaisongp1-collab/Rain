# RAIN — Execution, Scope Control & Testing Rules

**สถานะ:** Owner-approved governance baseline  
**ใช้กับ:** Phase 2 planning, Phase 3 cleanup และ Phase 4 implementation

## 1. No Work Outside the Approved Plan

เป็นกฎบังคับสูงสุดสำหรับ Developer:

- ทำเฉพาะงานที่ระบุใน approved Phase plan, B specification และ Task Card
- ห้ามเพิ่ม feature, refactor, cleanup, dependency, interface, architecture หรือไฟล์นอก scope ด้วยตนเอง
- ห้ามเปลี่ยนชื่อไฟล์/แพ็กเกจ/โมดูล/ตัวแปรสำคัญที่เป็น contract เว้นแต่ระบุในแผน
- ห้ามแก้เอกสารโครงการนอก scope ที่ Owner อนุมัติ
- หากพบ defect หรือ prerequisite ที่แผนไม่ได้กำหนด ให้บันทึกหลักฐานและยื่น Change Request; ห้ามแก้เฉพาะหน้า
- หาก requirement คลุมเครือ ขัดแย้ง หรือขาดข้อมูลจำเป็น ให้หยุดงานที่เกี่ยวข้องและถาม PM/Owner

การหยุดงานนอกแผนไม่ได้หมายถึงหยุดงานทั้งหมด หากมีงานอื่นที่ไม่เกี่ยวข้องและทำได้โดยไม่เสี่ยง ให้ดำเนินงานนั้นตามแผนต่อได้

## 2. Specification Freeze

เมื่อ Owner อนุมัติ Architecture & Execution Blueprint แล้ว ให้ถือเป็น baseline สำหรับ Phase 3 และ Phase 4:

- Scope, architecture, B0–B6 boundaries, interfaces, dependencies, file map, acceptance criteria และ test plan ถูกล็อก
- ผู้ทำงานห้ามแก้ baseline เอง
- เอกสาร revision ใหม่มีผลเมื่อ Owner อนุมัติและระบุ revision ที่แทนที่ชัดเจน
- ห้ามใช้ข้อความสนทนาที่ไม่ถูกบันทึกเป็น approved project document เพื่อเปลี่ยนข้อกำหนด

## 3. Change Request procedure

Change Request ต้องมี:
1. CR ID และวันที่
2. Requirement/section เดิมที่ได้รับผลกระทบ
3. ปัญหาและหลักฐานที่ตรวจสอบได้
4. เหตุผลที่แผนเดิมทำต่อไม่ได้หรือมีความเสี่ยง
5. ทางเลือกอย่างน้อยเท่าที่มีจริง พร้อมข้อดี/ข้อเสีย
6. ผลกระทบต่อ architecture, interfaces, dependencies, files, security, privacy, data, schedule, tests และ downstream B
7. ขอบเขตแก้ไขที่เล็กที่สุด
8. ผลทดสอบที่ต้องเพิ่ม/เปลี่ยน (หากมี)
9. คำตัดสิน Owner: APPROVED / REJECTED / NEEDS REVISION

ห้ามเริ่มทำ Change Request ก่อนสถานะ APPROVED และห้ามขยายการอนุมัติไปยังเรื่องอื่นที่ไม่ได้ระบุ

## 4. Testing Discipline — จำกัดรอบการทดสอบ

การรันทดสอบของงาน implementation ทำได้เฉพาะ:
- เมื่อจบงานของ B แต่ละตัวใน Phase 4 (B0–B6) ตามชุดทดสอบและ Acceptance Criteria ที่วางไว้
- เมื่อปิด Phase ตาม Phase Close Test Plan ที่อนุมัติไว้

ข้อห้าม:
- ห้ามรัน test/build/test suite ซ้ำพร่ำเพรื่อหลังแก้ไขเล็กน้อย
- ห้ามเพิ่มรอบทดสอบเองเพื่อความมั่นใจหรือความสะดวก
- ห้ามรันชุดทดสอบเดิมซ้ำระหว่างงานโดยไม่มี Owner approval
- ห้ามลด/ข้าม test criteria เพื่อให้ผ่านเร็วขึ้น

ข้อกำหนดการวางแผน:
- Phase 2 ต้องกำหนด test matrix ล่วงหน้าสำหรับ B0–B6 และ Phase close
- ต้องระบุ test suites, commands/workflows, environment, prerequisites, expected results, evidence, PASS/FAIL criteria และการทดสอบที่ต้องสะสมไป Final Integrated Acceptance
- รวมการทดสอบที่เกี่ยวข้องให้เป็น validation cycle เมื่อจบ B หรือ Phase
- การทดสอบแต่ละรอบต้องผูกกับ exact commit SHA และ environment

ข้อยกเว้นด้านความปลอดภัย/ความถูกต้อง:
- หากพบเหตุที่อาจทำให้ข้อมูลผู้ใช้เสียหาย, security/privacy breach, signing/release damage หรือความผิดพลาดร้ายแรง ให้หยุดงานที่เกี่ยวข้องและแจ้ง Owner ทันที
- ห้ามใช้ข้อยกเว้นนี้เป็นเหตุรัน test เองโดยอัตโนมัติ; ต้องขอ Owner อนุมัติรอบวิเคราะห์/ทดสอบฉุกเฉิน เว้นแต่ Owner สั่งไว้ล่วงหน้าในแผน
- การตรวจอ่าน source, Git diff, static evidence ที่มีอยู่ และ CI logs เดิม ไม่ถือเป็นการรันทดสอบใหม่ แต่ห้ามอ้างว่าเป็น test PASS ใหม่

หมายเหตุ: Phase 1 เป็น research-only และใช้หลักฐานจาก archive ไม่ใช่ implementation test cadence; การรันทดสอบใด ๆ ใน Phase 1 ต้องอยู่ในขอบเขตที่แผน Phase 1 อนุมัติไว้

## 5. B Acceptance Gate

เมื่อจบ B ต้อง:
- ตรวจ diff เทียบกับ B specification
- ตรวจว่าทุก output และ interface ตรงตามสเปก
- รันทดสอบเฉพาะ validation cycle ที่กำหนดสำหรับ B นั้น
- บันทึก PASS/FAIL/NOT RUN/BLOCKED ราย acceptance criterion
- ระบุ exact commit SHA, workflow/run ID, environment, command, logs และ artifacts
- ระบุ known issues, limitations และ downstream impact
- ห้ามรายงาน ACCEPTED จนกว่า acceptance criteria และหลักฐานผ่านครบ

## 6. Phase Close Gate

เมื่อปิด Phase ต้องทำ Phase Close Review และ validation cycle ตามแผน:
- scope completion
- B/task acceptance status
- architecture/interface consistency
- security/privacy/license/provenance
- data integrity and update compatibility
- full diff and repository state
- tests and evidence
- documentation, unresolved items and handover readiness
- Owner acceptance

## 7. Protected operations

ห้ามทำโดยไม่มี Owner approval แยกต่างหาก:
- merge/close PR
- force push, reset, rewrite history หรือเปลี่ยน ref แบบไม่ fast-forward
- สร้าง tag/release หรือเผยแพร่ APK
- เปลี่ยน Keystore, Signing Certificate, Application ID, updater หรือ Release Workflow
- ลบ legacy source นอก cleanup manifest
- เปลี่ยน dependency หรือ engine backend นอก approved architecture

## 8. Required completion report

รายงานทุก B/Phase ต้องระบุ:
- scope ที่ทำและ requirement mapping
- ไฟล์ที่เพิ่ม/แก้ไข/ลบ
- commit SHA และ repository state
- tests ที่รันจริงและผล (หรือ NOT RUN พร้อมเหตุผล)
- acceptance criteria status
- blockers, unresolved items และ risk
- Next Action ที่ระบุ Task/B ถัดไปจากแผน
