# RAIN

> **สถานะปัจจุบัน:** Browser-Centric Reboot ได้รับอนุมัติแล้วตาม `docs/RAIN_PROJECT/02_DECISIONS.md` §9.1. ขณะนี้อยู่ในช่วงจัดทำแผนและศึกษาหลักฐาน ยังไม่มีการอนุมัติเริ่ม implementation ใหม่

## เอกสารหลัก

- [Master Index](docs/RAIN_PROJECT/00_MASTER_INDEX.md)
- [ภาพรวมโครงการ](docs/RAIN_PROJECT/01_PROJECT.md)
- [Owner Decisions และกฎที่ห้ามเปลี่ยน](docs/RAIN_PROJECT/02_DECISIONS.md)
- [Phase 1 — Firefox Reverse Engineering](docs/RAIN_PROJECT/PHASE_1_FIREFOX_REVERSE_ENGINEERING.md)
- [Release และ Security](docs/RAIN_PROJECT/08_RELEASE_SECURITY.md)
- [Quality และ Acceptance](docs/RAIN_PROJECT/10_QUALITY.md)

## สถานะเริ่มต้น Reboot

Phase 1 เป็นการศึกษา `Firefox-Research-Full.zip` อย่างละเอียดทุกไฟล์เพื่อทำความเข้าใจโครงสร้างและพฤติกรรมจากหลักฐานจริงเท่านั้น ไม่ใช่การเริ่มเขียน RAIN และไม่ใช้ `RAIN-Research-Full.zip` ใน Phase นี้

งาน INSEE, SINGTO, Renderer, Host, IPC และ Engine prototype เดิมต้องเก็บรักษาไว้ก่อน การนำกลับมาใช้ต้องผ่าน inventory, provenance/license, build/test evidence และ disposition review ตาม Owner Decision §9.1

## ข้อกำหนดที่คุ้มครอง

- Application ID: `com.rain.browser`
- Android Keystore และ Signing Certificate เดิม
- Release Workflow และ updater เดิม
- ต้องติดตั้งทับแอปเดิมได้โดยไม่ uninstall หรือ clear data
- ห้าม Merge PR, สร้าง tag/release หรือเผยแพร่ APK โดยไม่มี Owner approval
- ห้ามลบ source code, source branches หรือหลักฐานต้นฉบับโดยไม่มีการตรวจสอบและอนุมัติ
- ห้ามนำ third-party source/dependencies/assets/native binaries มาใช้โดยไม่ผ่าน license, provenance, dependency closure และ security gates

กฎและคำตัดสินฉบับเต็มอยู่ใน [02_DECISIONS.md](docs/RAIN_PROJECT/02_DECISIONS.md), [08_RELEASE_SECURITY.md](docs/RAIN_PROJECT/08_RELEASE_SECURITY.md) และ [10_QUALITY.md](docs/RAIN_PROJECT/10_QUALITY.md).
