# RAIN

## เอกสารโครงการ

[เปิด RAIN Project Master Index](docs/RAIN_PROJECT/00_MASTER_INDEX.md)

เอกสารโครงการฉบับปัจจุบันจัดใหม่ไว้ใน `docs/RAIN_PROJECT/` จำนวน 11 ไฟล์ ครอบคลุมภาพรวม, Owner Decisions, Core, Browser Engine, Downloader, Player/Offline, UI/UX, Release/Security, สถานะงาน และเกณฑ์ตรวจรับ

ใช้ Master Index เป็นจุดเริ่มต้นเพียงแห่งเดียว เอกสารเก่าและสำเนาซ้ำถูกนำออกจาก Hub ใหม่แล้ว โดยไม่ลบ source branches, PRs หรือ Git history

## ข้อกำหนดที่ห้ามเปลี่ยนโดยไม่มีอนุมัติ

- Application ID: `com.rain.browser`
- Android Keystore และ Signing Certificate เดิม
- Release Workflow และ updater
- ความสามารถติดตั้งทับแอปเดิมโดยไม่ uninstall หรือ clear data
- ห้าม Merge PR, แก้ `main`, สร้าง tag/release หรือเผยแพร่ APK โดยไม่มี Owner approval
- ห้ามลบ source branches หรือหลักฐานต้นฉบับ
- ห้ามนำ third-party source/dependencies มาใช้โดยไม่ตรวจ license, provenance, dependency closure และ security
