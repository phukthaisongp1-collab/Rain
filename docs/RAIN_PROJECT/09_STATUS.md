# RAIN — สถานะงานปัจจุบัน

**Snapshot:** 2026-12-12  
สถานะนี้แยก research, prototype, build, runtime, integration และ physical-device acceptance ออกจากกัน

## 1. Project overview

| Workstream | สถานะ | ข้อเท็จจริง |
|---|---|---|
| Documentation rebuild | COMPLETE ON DOCUMENTATION BRANCH | สร้างเอกสารหลัก 11 ฉบับและนำเอกสาร/สำเนาส่วนเกิน 158 ไฟล์ออกจาก Hub แล้ว; PR #109 ยัง Draft/Unmerged |
| Core | S1–S9 reported DONE on feature/integration branches | PR #105/#106 ยัง Draft/Unmerged; ไม่ถือว่าเข้า main |
| Browser B0–B2 | DONE ตาม scope | Research และ architecture specification |
| Browser B3–B5 | DONE — prototype only | ไม่ใช่ production browser engine |
| INSEE N3 | PASS — build/compile only | ARM64 SpiderMonkey + JSAPI harness compile/link |
| INSEE N4 | FAILED / OPEN | Termux Android 16 SIGSEGV ขณะสร้าง global/realm; root cause unknown |
| SINGTO N5 | PASS — build only | WebRender/SWGL ARM64 build/feature closure |
| SINGTO N6 | NOT PASSED | ยังไม่มี Android render/readback/PFD round-trip ที่ผ่าน |
| HTML parser N7 | PASS — test only | 8,896 html5lib cases; ไม่ใช่ production integration |
| Browser N9 / B6 | BLOCKED | ต้องแก้ N4 และผ่าน N6 ก่อน |
| Downloader | SPEC / RESEARCH | Greenfield implementation ยังไม่เสร็จ |
| Player / Offline | LEGACY REFERENCE | ยังไม่ยืนยัน Greenfield module integration |
| Homepage / UI | SPEC / LEGACY IMPLEMENTATION REFERENCE | ต้องผูกกับ Greenfield UI; device acceptance แยก |
| Release / Update | FIXED CONSTRAINTS | ไม่มีการอนุมัติเปลี่ยน signing/release จากงานเอกสาร |

## 2. Browser — next critical path

1. Root-cause analysis และแก้ N4
2. ทำ N6 Android render/readback/PFD integration
3. ตรวจ regression บน exact latest source branch
4. รวม evidence และปิด N9
5. ขอ Owner acceptance
6. จึงพิจารณาเปิด B6

B6 ยังห้ามเริ่มก่อน N9 ผ่านและ Owner ยอมรับ

## 3. Core branches / PR

- PR #105 — Core build branch, Draft / Unmerged
- PR #106 — Core integration branch, Draft / Unmerged
- Debug modules A–D เป็น test scaffolding เท่านั้น
- ห้ามสรุปว่า Core implementation รวมเข้า main แล้วโดยไม่มีการตรวจ main ปัจจุบัน

## 4. Documentation PR

- PR #109 — Draft / Open / Unmerged; latest documentation commit must be reviewed before any merge
- Branch: `docs/rain-project-hub-20261212`
- Base: `main`
- เอกสารชุดใหม่กำลังแทนที่สำเนาเดิมใน branch นี้เท่านั้น
- ไม่มีการ merge หรือแก้ main ในงานนี้

## 5. Known limitations

- N4 root cause ยังไม่ทราบ
- N6 ยังไม่มี pass evidence
- CSS malformed-input test correction ยังไม่มี CI validation
- Website acceptance และ physical-device acceptance ไม่ได้อนุมานจาก CI
- Greenfield Downloader / Player / Offline ยังไม่ถือว่าเสร็จ
- Public distribution licensing review ยังมี gate ค้าง
