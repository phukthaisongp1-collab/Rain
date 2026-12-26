# RAIN — Task Ledger, Next Action & Acceptance Records

**สถานะ:** Owner-approved governance baseline

## 1. Purpose

กำหนดรูปแบบทะเบียนงานและหลักฐานตรวจรับให้ผู้ทำงานทุกคนเห็นสถานะเดียวกัน และระบุได้ทันทีว่างานถัดไปคืออะไร

## 2. Task Ledger

ทุก B0–B6 ต้องมีรายการ Task ที่ trace กลับไปยัง approved Blueprint ได้

Required fields:
- Task ID (unique)
- Phase / B
- title and objective
- approved specification section
- owner/worker
- dependencies and prerequisites
- permitted files/paths
- expected outputs
- acceptance criteria IDs
- status
- commit SHA(s)
- validation cycle reference
- blockers/risks
- Next Action

Allowed status:
- NOT STARTED
- IN PROGRESS
- BLOCKED
- COMPLETED
- ACCEPTED
- REJECTED
- NOT APPLICABLE

COMPLETED หมายถึงงานตาม implementation checklist เสร็จ แต่ยังไม่ผ่านการตรวจรับ; ACCEPTED ใช้เมื่อ acceptance evidence ผ่านครบและผู้มีอำนาจตรวจรับแล้วเท่านั้น

## 3. Next Action Card

ทุก Task ที่ IN PROGRESS หรือ BLOCKED ต้องระบุ:
- งานที่ต้องทำต่อเป็นข้อแรก
- เอกสาร/หัวข้อที่เป็นแหล่งคำสั่ง
- prerequisite ที่ต้องผ่านก่อน
- ไฟล์ที่อนุญาตให้แก้
- สิ่งที่ห้ามทำ
- output ที่ต้องส่ง
- acceptance criteria ที่จะใช้ตรวจ
- เงื่อนไขที่ต้องหยุดและถาม Owner

Next Action ต้องเป็น actionable instruction ไม่ใช่สถานะทั่วไป

## 4. Acceptance Record

ต่อ B และ Phase ต้องเก็บ:
- B/Phase ID
- approved spec revision
- exact source commit SHA
- changed files summary
- acceptance criteria checklist
- test commands/workflows and exact run IDs
- test environment (OS/API/ABI/device/emulator/configuration)
- logs/artifacts and URLs
- PASS / FAIL / NOT RUN / BLOCKED per criterion
- known limitations and unresolved items
- reviewer/Owner decision and timestamp

ห้ามสรุป PASS หากไม่มีหลักฐานตรงกับ exact commit และ test scope

## 5. Work Journal (append-only)

บันทึกเฉพาะ event ที่มีความหมาย:
- task started/paused/resumed/completed
- commit created
- blocker discovered
- approved decision/change request
- validation cycle completed
- handover/takeover

แต่ละ entry ระบุ timestamp, worker, Task ID, exact SHA (ถ้ามี), event, evidence link และผลกระทบ ห้ามเขียนทับ entry เก่า

## 6. Repository as source of truth

- Git history ยืนยันว่า commit ใดเปลี่ยนอะไร
- CI record ยืนยันว่า workflow ใดรันกับ SHA ใด
- Acceptance Record ยืนยันว่า criteria ใดผ่าน
- Task Ledger บอกสถานะงานและ Next Action
- Owner Decision ยืนยันการอนุมัติ

ไม่มีหลักฐานใดแทนหลักฐานอีกประเภทหนึ่งได้ เช่น commit ไม่ใช่ test pass และ test pass ไม่ใช่ Owner approval

## 7. B closeout checklist

- [ ] Scope เทียบกับ approved spec ครบ
- [ ] Outputs/interfaces ตรงสเปก
- [ ] Files changed อยู่ใน allowed scope
- [ ] Diff review complete
- [ ] Scheduled B validation cycle complete
- [ ] Acceptance criteria มีผลและหลักฐานครบ
- [ ] Security/privacy/license/data/update checks ครบตาม scope
- [ ] Known issues และ downstream impact บันทึกแล้ว
- [ ] Next B และ dependency ระบุแล้ว
- [ ] PM/Owner acceptance recorded

## 8. Phase closeout checklist

- [ ] ทุก B/Task ใน Phase มีสถานะถูกต้อง
- [ ] Phase deliverables ครบ
- [ ] Phase close validation cycle ผ่านตามแผน
- [ ] Repository exact SHA และ state บันทึกแล้ว
- [ ] unresolved/risks/deferred tests ระบุครบ
- [ ] Protected constraints ยืนยันแล้ว
- [ ] Handover readiness ผ่าน
- [ ] Owner ปิด Phase อย่างชัดเจน
