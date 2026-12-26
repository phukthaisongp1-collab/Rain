# RAIN — เอกสารโครงการฉบับหลัก

> **สถานะ ณ 26 ธันวาคม 2026:** Browser-Centric Reboot ได้รับอนุมัติตาม `02_DECISIONS.md` §9.1. งานปัจจุบันคือจัดทำเอกสาร Reboot และ Phase 1 research; ยังไม่มี implementation phase ใหม่ที่ได้รับอนุมัติ

**Repository:** phukthaisongp1-collab/Rain  
**Branch เอกสารหลัก:** `main` เท่านั้น  
**Application ID:** `com.rain.browser`

## Current checkpoint

- **Project direction:** Browser-Centric Reboot — APPROVED.
- **Phase 1:** Firefox Reverse Engineering — แผนจัดทำใน [PHASE_1_FIREFOX_REVERSE_ENGINEERING.md](PHASE_1_FIREFOX_REVERSE_ENGINEERING.md).
- **Implementation:** NOT STARTED / NOT AUTHORIZED by Phase 1.
- **Legacy engine work:** PRESERVE; ต้อง inventory และประเมินแยกก่อนตัดสินใจ REUSE, ADAPT, RESEARCH ONLY, REPLACE หรือ RETIRE.
- **B0–B14:** เป็นแผนของสถาปัตยกรรมก่อน Reboot ที่ถูกยกเลิกแล้ว ไม่ใช่ roadmap ปัจจุบัน และเอกสารแผนเดิมถูกนำออกจากชุดเอกสารหลัก

## อ่านเอกสารตามลำดับ

1. [ภาพรวมโครงการ](01_PROJECT.md)
2. [Owner Decisions และข้อกำหนดกลาง](02_DECISIONS.md)
3. [Phase 1 — Firefox Reverse Engineering](PHASE_1_FIREFOX_REVERSE_ENGINEERING.md)
4. [Release, Update และ Security](08_RELEASE_SECURITY.md)
5. [Quality, Testing และ Acceptance](10_QUALITY.md)

เอกสารที่เหลืออยู่ใน repository อาจเป็น historical material หรือเอกสารเฉพาะเรื่องที่ยังต้องผ่าน reconciliation; อย่าสรุปว่าเอกสารเก่าหรือ source implementation ได้รับการอนุมัติให้ใช้เพียงเพราะยังอยู่ใน Git history หรือ branch เดิม

## กฎสำคัญ

- `02_DECISIONS.md` เป็น authority สำหรับ Owner decisions, scope และข้อห้าม
- เอกสารโครงการฉบับปัจจุบันต้องอยู่บน `main` ตาม MAIN ONLY policy; ห้ามสร้าง documentation branch
- ห้ามแก้เอกสารโดยไม่มี Owner approval ที่ชัดเจนและล่วงหน้า
- ห้ามเริ่ม implementation, เปลี่ยน Gradle/module structure หรือเปลี่ยน Engine strategy จนกว่า Reboot Architecture/Work Plan จะได้รับอนุมัติ
- Phase 1 ใช้ `Firefox-Research-Full.zip` เป็นแหล่งศึกษาเพียงชุดเดียว; `RAIN-Research-Full.zip` สงวนไว้สำหรับ Video/Media Detection, Downloader และ Player
- ห้ามใช้ RAIN-Research WebView/BrowserActivity เป็นหลักฐานสำหรับ Browser Engine
- ทุกข้อสรุปต้องแยก VERIFIED, UNVERIFIED และ UNRESOLVED พร้อม source path/หลักฐาน
- การศึกษา decompiled archive ไม่ใช่หลักฐาน runtime และไม่อนุญาตให้คัดลอก source, assets, dependencies หรือ binaries
- Security/privacy, license/provenance, quality gates, app identity, data-preserving update, signing/keystore และ release safety ยังคงมีผล

## ข้อจำกัดหลักฐานและการรายงาน

หาก archive หรือไฟล์ใดเข้าถึงไม่ได้ ให้บันทึก UNRESOLVED / BLOCKED พร้อมระบุ path และเหตุผล ห้ามเดาเนื้อหาจากชื่อไฟล์หรือ README และห้ามกล่าวว่า Phase หรือ Gate ผ่านหากไม่มีหลักฐานตรวจสอบได้
