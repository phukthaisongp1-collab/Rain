# RAIN — Phase Governance (4-Phase Model)

**สถานะ:** Owner-approved governance baseline  
**มีผลกับ:** ทุก Phase และผู้ทำงานทุกคน  
**Authority:** `02_DECISIONS.md` และ Owner decisions ล่าสุด

## 1. เป้าหมาย

กำหนดลำดับการทำงาน RAIN เป็น 4 เฟสที่แยกหน้าที่ชัดเจน ห้ามข้ามเฟส ห้ามเริ่มงานของเฟสถัดไปก่อนผ่าน Gate ของเฟสปัจจุบัน และห้ามตีความการอนุมัติเฟสหนึ่งเป็นการอนุมัติงานอีกเฟสโดยอัตโนมัติ

## 2. Phase model

### Phase 1 — Research & Reverse Engineering

- ศึกษา `Firefox-Research-Full.zip` ตาม `PHASE_1_FIREFOX_REVERSE_ENGINEERING.md` ให้ครบทุกไฟล์
- สร้าง inventory, per-file findings, evidence references, architecture/ownership/dependency/data-flow/control-flow maps และ unresolved register
- แยก VERIFIED / UNVERIFIED / UNRESOLVED
- ห้ามแก้ RAIN source, Gradle/module structure, Engine strategy หรือเริ่ม implementation
- ห้ามนำ `RAIN-Research-Full.zip` มาปนใน Phase 1
- Phase 1 ปิดได้เมื่อทุก Gate และ Knowledge/Closure criteria ในแผน Phase 1 ผ่านด้วยหลักฐาน

### Phase 2 — Architecture & Structure Planning

- เริ่มได้หลัง Phase 1 ผ่านการตรวจรับและ Owner อนุมัติปิด Phase 1
- ใช้ผลวิจัย Phase 1 เป็นหลักฐานตั้งต้น ไม่เดาจากชื่อไฟล์หรือความคุ้นเคย
- วาง Product/System Architecture, subsystem ownership, structure, interfaces, dependencies, lifecycle, security/privacy, data management, error/recovery behavior, build strategy, migration/legacy disposition และ acceptance strategy
- ต้องแบ่งงาน Phase 2 เป็น **B0–B6 เท่านั้น** รวม 7 work packages; ห้ามสร้าง B7 หรือหมายเลขเกิน B6
- รายละเอียดและชื่อหัวข้อของ B0–B6 ต้องกำหนดจากหลักฐาน Phase 1 และบันทึกใน Architecture & Execution Blueprint; ห้ามกำหนดเนื้อหาเชิงสถาปัตยกรรมล่วงหน้าโดยไม่มีหลักฐาน
- ผลลัพธ์คือ Blueprint ที่ครบถ้วน ตรวจสอบย้อนกลับได้ และได้รับ Owner approval
- Phase 2 เป็นงานวางแผน/ออกแบบ ไม่ใช่การเริ่ม implementation และไม่ใช่การลบ legacy source

### Phase 3 — Legacy Code Cleanup

- เริ่มได้เมื่อ Phase 2 Blueprint ผ่านการอนุมัติ และมี cleanup scope/disposition/compatibility plan ที่ชัดเจน
- เคลียร์ระบบและโค้ดเดิมตามรายการและลำดับที่อนุมัติเท่านั้น
- ห้ามลบหรือแก้สิ่งที่ไม่ได้ระบุใน approved cleanup manifest
- ต้องรักษา Application ID `com.rain.browser`, Keystore, Signing Certificate, updater, release workflow, persistent user data และ install-over-existing compatibility
- ต้องตรวจ dependency/reference ของไฟล์ก่อนลบ และมี recovery point ที่ตรวจสอบได้
- หากไฟล์มีความสัมพันธ์ไม่ชัดเจนหรือมีผลต่อ protected behavior ให้หยุดเฉพาะส่วนนั้นและขอ Owner decision
- Phase 3 ไม่ใช่ช่วงสร้าง implementation ใหม่

### Phase 4 — Implementation

- เริ่มได้เมื่อ Phase 3 ผ่านการตรวจรับและ Owner อนุมัติเริ่ม Phase 4
- พัฒนาตาม Architecture & Execution Blueprint ที่อนุมัติใน Phase 2 เท่านั้น
- ใช้ B0–B6 ตาม work breakdown, dependency order, interfaces, file scope และ acceptance criteria ที่กำหนดไว้ใน Blueprint
- ห้ามเพิ่ม feature, เปลี่ยน architecture, เปลี่ยน dependency, เปลี่ยน interface หรือแก้ไฟล์นอก scope เอง
- หากพบข้อจำกัดหรือข้อมูลไม่ครบ ให้หยุดงานที่ได้รับผลกระทบและเสนอ Change Request
- ห้ามทำงานนอกแผนแม้เห็นว่าเป็นการปรับปรุงที่ดีกว่า เว้นแต่ Owner อนุมัติ Change Request ก่อน

## 3. Phase transition gates

| Transition | เงื่อนไขบังคับ |
|---|---|
| Phase 1 → Phase 2 | Phase 1 ทุก Gate ผ่าน, inventory ปิดครบ, unresolved items ถูกจัดการ/ยอมรับอย่างชัดเจน, Owner ปิด Phase 1 |
| Phase 2 → Phase 3 | B0–B6 planning outputs ครบ, Blueprint ผ่าน completeness review, dependency/risk/test/cleanup/compatibility plans ครบ, Owner อนุมัติ |
| Phase 3 → Phase 4 | cleanup manifest เสร็จตาม scope, protected assets/identity/update compatibility คงอยู่, phase-close acceptance ผ่าน, Owner อนุมัติ |
| Phase 4 → Completion | B0–B6 ผ่าน acceptance ตามลำดับ, final phase-close validation ผ่าน, documentation/evidence complete, Owner รับรอง |

ห้ามข้าม Gate โดยอาศัยกำหนดเวลา ความคืบหน้า หรือคำกล่าวอ้างว่า “น่าจะพร้อม”

## 4. B0–B6 governance

1. มีได้เฉพาะ B0, B1, B2, B3, B4, B5 และ B6
2. B แต่ละตัวต้องมี unique scope, prerequisites, inputs, outputs, file/package boundaries, interfaces, dependencies, risks, error cases, test plan และ acceptance criteria
3. แต่ละ B ต้องมี traceability จาก research evidence → architecture decision → implementation task → acceptance evidence
4. B ถัดไปเริ่มได้เมื่อ dependency ที่กำหนดผ่าน Gate แล้วเท่านั้น
5. ห้ามแยก B เพิ่มเป็น B7+; งานย่อยภายใน B ใช้ Task ID โดยไม่เปลี่ยนขอบเขต B
6. หากขอบเขต B ใดใหญ่เกินไป ให้จัด task ภายใน B โดยไม่สร้าง B ใหม่ และต้องไม่เปลี่ยนลำดับ/architecture โดยพลการ

## 5. Change control

- เอกสารที่ Owner อนุมัติแล้วเป็น baseline
- ผู้ทำงานไม่มีอำนาจเปลี่ยน scope, architecture, B boundaries, dependency order, acceptance criteria หรือ protected constraints เอง
- การเปลี่ยนแปลงต้องยื่น Change Request ระบุเหตุผล หลักฐาน ผลกระทบ ทางเลือก และไฟล์/งานที่ได้รับผลกระทบ
- หยุดเฉพาะงานที่ได้รับผลกระทบระหว่างรออนุมัติ งานอื่นที่ไม่พึ่งพาการเปลี่ยนแปลงสามารถดำเนินต่อได้เมื่อไม่เสี่ยงละเมิด baseline

## 6. Completion vocabulary

ใช้สถานะตามข้อเท็จจริงเท่านั้น: NOT STARTED, IN PROGRESS, BLOCKED, COMPLETED, ACCEPTED, NOT RUN, NOT APPLICABLE. COMPLETED ไม่เท่ากับ ACCEPTED; BUILD PASS ไม่เท่ากับ runtime PASS; Phase close ไม่เท่ากับ Release approval.

## 7. Fixed protections

ข้อกำหนดด้าน Security/Privacy, license/provenance, Quality, App ID, Keystore, Signing Certificate, updater, release workflow, persistent data และ data-preserving update ยังคงมีผลทุก Phase การอนุมัติ Phase ไม่ยกเลิกข้อกำหนดเหล่านี้
