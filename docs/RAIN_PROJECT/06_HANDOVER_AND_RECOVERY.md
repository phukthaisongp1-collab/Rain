# RAIN — Developer Handover & Emergency Recovery

**สถานะ:** Owner-approved governance baseline  
**เป้าหมาย:** เปลี่ยนผู้ทำงานได้โดยไม่สูญเสียสถานะ ไม่ทำงานซ้ำ และไม่ออกนอกแผน

## 1. หลักการ

Repository และ canonical project documents เป็นหลักฐานหลัก ไม่ใช้ความจำหรือบทสนทนาเป็นแหล่งสถานะเพียงอย่างเดียว การส่งต่องานต้องทำได้แม้ Developer เดิมหยุดทำงานกะทันหันและไม่สามารถเขียนรายงานได้

## 2. Standard Handover

เมื่อเปลี่ยนผู้ทำงานตามปกติ ผู้ส่งมอบต้องจัดเตรียม:
- current Phase, B และ Task ID
- approved specification revision
- last known good commit และ current HEAD
- Git status และ diff summary
- completed / in-progress / blocked / not-started tasks
- files changed and rationale
- tests already executed, exact SHA, run IDs, environment and results
- open issues, risks, unresolved decisions
- dependencies and prerequisites
- exact Next Action
- restrictions and protected files/operations
- links to evidence, CI artifacts and relevant documents

ผู้รับช่วงต้องตรวจเอกสารทั้งหมดและยืนยัน Repository state ก่อนแก้ไขใด ๆ

## 3. Emergency Recovery (ผู้ส่งมอบหายไป/ค้าง/หมดเวลา)

หากไม่มี Standard Handover:
1. ห้ามสมมติว่างานล่าสุดเสร็จหรือผ่าน acceptance
2. อ่าน Master Index, Owner Decisions, Phase plan, assigned B/Task spec และ Knowledge Gate
3. ตรวจ branch/ref และ exact HEAD จาก remote
4. ตรวจ commit history, changed files, Git status/diff หากเข้าถึงได้, open PR/CI runs/artifacts
5. เปรียบเทียบ repository evidence กับ Task Ledger และ Next Action ล่าสุด
6. แยกสิ่งที่ยืนยันได้เป็น VERIFIED, สิ่งที่ยังไม่ยืนยันเป็น UNVERIFIED และสิ่งที่ขาดเป็น UNRESOLVED
7. สร้าง Emergency Handover Record จากหลักฐานจริง โดยไม่อ้างคำพูดของผู้ทำงานเดิมเป็นข้อเท็จจริงที่ตรวจแล้ว
8. หากพบ uncommitted work ที่ไม่สามารถกู้คืนจาก remote ได้ ให้หยุดและรายงาน ห้าม reset/clean/overwrite
9. สรุป Next Action ที่ปลอดภัยและ dependency ที่ต้องผ่าน
10. ขอ PM/Owner ยืนยัน takeover เมื่อสถานะไม่ครบหรือมีการเปลี่ยนแปลงน่าสงสัย

## 4. Next Action Card

ทุก active Task ต้องมี Next Action Card ที่เตรียมไว้ล่วงหน้า ไม่รอให้ผู้ทำงานเดิมเขียนเมื่อจะหยุดงาน

Required fields:
- Task ID / Phase / B
- approved spec path + revision
- objective
- prerequisites
- permitted files/areas
- prohibited files/areas
- exact steps from approved specification
- expected outputs
- dependencies/interfaces
- acceptance criteria
- test suite and scheduled validation point
- known risks/blockers
- stop conditions
- next task after acceptance

Next Action ต้องเป็นคำสั่งที่เฉพาะเจาะจงและ trace กลับไปยัง approved spec ได้ ห้ามเขียนเป็นคำแนะนำกว้าง ๆ เช่น “ทำต่อจากเดิม”

## 5. Checkpoint & Work Journal

Checkpoint เป็นบันทึกสถานะเพื่อช่วย recovery ไม่ใช่การทดสอบ:
- record current Task ID and subtask
- last verified commit SHA
- current working tree state (clean/dirty/unknown)
- changed paths
- last completed step and current step
- pending actions
- last test evidence (ห้ามตีความว่าเป็นผลของ commit ใหม่หาก SHA ไม่ตรง)
- timestamp and worker

Work Journal ใช้ append-only event entries; ห้ามเขียนทับเหตุการณ์เก่า ควรบันทึกเมื่อเริ่ม/จบ Task, มี commit, เกิด blocker, มี Owner decision หรือเปลี่ยน Next Action

ห้ามสร้าง daily status files ซ้ำโดยไม่จำเป็น; canonical status อยู่ในเอกสารและ Git history ตาม Master Index

## 6. Git safety during takeover

- ห้าม force-push, reset --hard, rebase/rewrite shared history หรือ clean untracked files โดยไม่ตรวจสอบและอนุมัติ
- ห้ามลบ uncommitted changes ของผู้ทำงานเดิม
- ห้ามถือว่า commit เท่ากับ acceptance
- ห้ามนำ branch/PR เก่ามาเป็น baseline โดยไม่ตรวจ exact SHA และสถานะ integration
- ใช้ main-only policy ตาม Owner Decision; ห้ามสร้าง branch ใหม่เพื่อเก็บเอกสารโครงการ
- ก่อนแก้ไข ให้บันทึก exact HEAD และ working tree evidence เท่าที่เข้าถึงได้

## 7. Takeover Gate

ผู้รับช่วงเริ่มทำงานได้เมื่อ:
- [ ] ผ่าน Mandatory Project Document & Knowledge Gate
- [ ] ยืนยัน Phase/B/Task และ approved spec revision
- [ ] ยืนยัน repository HEAD และ diff/status
- [ ] เทียบ Task Ledger กับ repository evidence
- [ ] ตรวจ open issues และ dependencies
- [ ] ระบุ Next Action ที่อ้างอิง approved spec
- [ ] ไม่มี unresolved risk ที่ทำให้เริ่มงานไม่ได้
- [ ] ได้รับ PM/Owner authorization ตามระดับความเสี่ยง

## 8. Emergency Handover record template

```markdown
# Emergency Handover
- Detected at:
- Previous worker:
- New worker:
- Repository:
- Branch/ref:
- Exact HEAD:
- Working tree: CLEAN / DIRTY / UNKNOWN
- Phase / B / Task:
- Approved spec + revision:
- Verified completed work:
- Unverified work:
- Unresolved items:
- Changed paths:
- Last known test evidence (exact SHA):
- Open blockers/risks:
- Protected constraints checked:
- Next Action (exact spec reference):
- Takeover decision: READY / BLOCKED / OWNER REVIEW
```

## 9. Non-negotiable rule

RAIN ต้องสามารถรับช่วงงานได้แม้ผู้ทำงานเดิมหยุดโดยไม่ส่งมอบอะไรเลย แต่ความสามารถในการกู้คืนไม่ได้ให้อำนาจผู้รับช่วงเดา ตัดสินใจแทน Owner หรือแก้ไขงานนอกแผน
