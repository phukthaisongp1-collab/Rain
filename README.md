# RAIN

> **Document status — current:** เอกสารโครงการฉบับปัจจุบันอ้างอิง Browser-Centric Reboot ตาม `docs/RAIN_PROJECT/02_DECISIONS.md` §9.1; เอกสารสถาปัตยกรรมและแผนก่อน Reboot ใช้เป็นหลักฐานย้อนหลังเท่านั้น จนกว่า Reboot Architecture/Work Plan จะได้รับอนุมัติ.

## เอกสารโครงการ

[เปิด RAIN Project Master Index](docs/RAIN_PROJECT/00_MASTER_INDEX.md)  
[ดูสถานะงานและผลตรวจ Branch/PR ล่าสุด](docs/RAIN_PROJECT/09_STATUS.md)

เอกสารโครงการหลักจัดไว้ใน `docs/RAIN_PROJECT/` โดยใช้ Browser-Centric Reboot เป็นทิศทางปัจจุบัน; ไม่มี Core Hub & Spoke เป็นสถาปัตยกรรมเป้าหมาย

**กฎเอกสาร MAIN ONLY:** เอกสารโครงการฉบับจริงต้องอยู่บน Branch `main` เท่านั้น ห้ามสร้างชุดเอกสารซ้ำบน feature/documentation branches; Branch สำหรับพัฒนาโค้ดต้องลิงก์มายังเอกสารบน `main` ดูกฎฉบับเต็มใน [Owner Decisions](docs/RAIN_PROJECT/02_DECISIONS.md)

## ข้อบังคับก่อนเริ่มงาน

ผู้รับช่วงงานทุกคนต้องอ่านเอกสารโครงการ RAIN ทั้ง 11 ฉบับจาก `main` ให้ครบและเข้าใจ รวมถึงศึกษาชุดโค้ดแอปอ้างอิงทั้ง 2 ชุดที่ระบุใน [Browser Reference Study Policy](docs/RAIN_PROJECT/04_BROWSER.md) ก่อนเริ่มงานทุกครั้ง ห้ามเริ่มแก้ไขจากบริบทแชตหรือ branch เก่าเพียงอย่างเดียว ดูขั้นตอนและเกณฑ์ตรวจสอบใน [Owner Decisions](docs/RAIN_PROJECT/02_DECISIONS.md) และ [Quality](docs/RAIN_PROJECT/10_QUALITY.md)

## ข้อกำหนดที่ห้ามเปลี่ยนโดยไม่มีอนุมัติ

- Application ID: `com.rain.browser`
- Android Keystore และ Signing Certificate เดิม
- Release Workflow และ updater
- ความสามารถติดตั้งทับแอปเดิมโดยไม่ uninstall หรือ clear data
- ห้าม Merge PR, แก้ `main`, สร้าง tag/release หรือเผยแพร่ APK โดยไม่มี Owner approval
- ห้ามลบ source branches หรือหลักฐานต้นฉบับ
- ห้ามนำ third-party source/dependencies มาใช้โดยไม่ตรวจ license, provenance, dependency closure และ security
