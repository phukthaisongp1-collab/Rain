# RAIN — Mandatory Project Document & Knowledge Gate

**สถานะ:** Owner-approved governance baseline  
**ผู้มีหน้าที่:** Developer, Reviewer, PM และผู้ทำงาน/AI ทุกคนที่รับงาน RAIN

## 1. วัตถุประสงค์

ป้องกันการเริ่มงานจากการอ่านเฉพาะข้อความล่าสุด การเข้าใจข้อกำหนดผิด หรือกล่าวอ้างว่าอ่านเอกสารแล้วโดยไม่มีหลักฐานความเข้าใจ

การติ๊กว่า “อ่านแล้ว” หรือการกล่าวยืนยันด้วยข้อความเพียงอย่างเดียวไม่ถือว่าผ่าน Knowledge Gate

## 2. ห้ามเริ่มแก้ไขงานก่อนผ่าน Gate

ก่อนเริ่มงานใด ๆ ผู้รับงานต้อง:
1. ตรวจ Master Index และลำดับเอกสาร canonical
2. อ่าน Owner Decisions และข้อกำหนดคุ้มครองที่เกี่ยวข้อง
3. อ่าน Phase plan ปัจจุบันและ B/Task specification ที่ได้รับมอบหมาย
4. อ่าน dependency/interface/security/quality documents ที่ task อ้างถึง
5. อ่านสถานะงาน, Task Ledger, Next Action และ handover/recovery records
6. ตรวจสอบ repository branch/ref, exact HEAD, status และ diff
7. ผ่าน Understanding Check ที่ผูกกับเอกสารและ revision จริง

ห้ามเริ่มแก้ไข source, build configuration, resources, tests หรือ workflow ก่อนผ่าน Gate

## 3. Document Register

Master Index ต้องระบุ:
- canonical path
- document title
- document version/revision หรือ commit ที่ใช้
- authority level
- applicability (ทุก Phase / เฉพาะ Phase / เฉพาะ B)
- required readers
- superseded documents/sections (ถ้ามี)

เอกสารที่ไม่มีใน register หรือไม่ทราบสถานะให้ถือว่าไม่ใช่ authority จนกว่าจะตรวจสอบ

## 4. Understanding Check

ผู้ทำงานต้องตอบคำถามเฉพาะ task อย่างน้อยครอบคลุม:
- project goal และ phase boundary
- current approved scope
- files/components ที่แก้ได้และห้ามแก้
- dependency และ interface ที่ต้องรักษา
- test timing และ acceptance criteria
- security/privacy/license/data/update protections
- วิธีจัดการ ambiguity, defect และ change request
- Next Action และเงื่อนไขเริ่มงาน

คำตอบต้องอ้างอิง path และ section/heading ของเอกสารจริง ห้ามใช้คำตอบทั่วไปโดยไม่มีหลักฐานอ้างอิง

คำถามต้องสุ่ม/เลือกจากข้อกำหนดที่เกี่ยวข้องกับงานและมีทั้งกรณีปกติและกรณีขัดแย้ง เพื่อทดสอบความเข้าใจ ไม่ใช่การท่องจำคำตอบเดียว

## 5. การตรวจสอบและผล

ใช้สถานะ:
- NOT STARTED
- IN PROGRESS
- PASS
- FAIL
- BLOCKED
- EXPIRED (เมื่อเอกสารสำคัญที่ผู้ทำงานรับทราบมี revision เปลี่ยน)

บันทึก:
- worker identity/role
- date/time
- repository exact commit
- document paths + revision/commit
- questions and answers
- citations/sections used
- reviewer/PM decision
- result and limitations

ห้ามอ้างว่าระบบพิสูจน์การอ่านทุกบรรทัดได้ 100%; Gate นี้พิสูจน์การเข้าถึงเอกสารที่กำหนดและความเข้าใจจากคำตอบที่ตรวจสอบได้

## 6. การเปลี่ยน revision

เมื่อเอกสาร authority เปลี่ยน:
- ระบุว่า revision ใดเปลี่ยนและ task ใดได้รับผลกระทบ
- ผู้ทำงานต้องอ่าน delta และเอกสารที่อ้างอิงต่อเนื่องใหม่
- ทำ Understanding Check เฉพาะส่วนที่เปลี่ยนและส่วนที่ได้รับผลกระทบ
- หากการเปลี่ยนแปลงเปลี่ยน scope/architecture/acceptance ให้หยุดงานที่ได้รับผลกระทบจนกว่าจะได้รับอนุมัติและผ่าน Gate ใหม่

## 7. Non-compliance

หากไม่ผ่าน:
- ห้ามเริ่มหรือดำเนินการแก้ไขส่วนที่ต้องอาศัยข้อกำหนดนั้น
- กลับไปศึกษาเอกสารและทำ Understanding Check ใหม่
- หากเอกสารขัดแย้งหรือไม่ชัด ให้รายงาน PM/Owner แทนการเดา
- การกล่าวอ้างว่าอ่านแล้วโดยไม่มีคำตอบ/หลักฐานที่ผ่านการตรวจ ไม่ถือเป็นการผ่าน Gate

## 8. Gate checklist

- [ ] Master Index reviewed
- [ ] Owner Decisions reviewed
- [ ] Phase plan reviewed
- [ ] Assigned B/Task spec reviewed
- [ ] Relevant dependencies/interfaces reviewed
- [ ] Security/Quality/Release constraints reviewed
- [ ] Current status and Next Action reviewed
- [ ] Repository state verified
- [ ] Understanding Check passed
- [ ] PM/Owner authorization recorded

ผู้ทำงานใหม่ทุกคนและผู้กลับมาทำงานหลังเปลี่ยน revision ต้องผ่าน Gate ตาม applicability ก่อนเริ่มงาน
