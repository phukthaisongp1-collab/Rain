# RAIN — คำตัดสิน Owner และข้อกำหนดกลาง

เอกสารนี้รวมคำตัดสินที่มีผลต่อทุก Module ใช้ร่วมกับ Master Index และสถานะงาน ห้ามใช้เอกสารเก่าที่ขัดแย้งกับข้อกำหนดด้านล่างเป็นคำสั่งปัจจุบัน

## 1. กฎการเลือกข้อมูลล่าสุด

1. เมื่อเอกสารหรือคำตัดสินขัดแย้งกัน ให้คำตัดสิน Owner ล่าสุดที่ยืนยันแล้วชนะ
2. หากเป็น revision ของเรื่องเดียวกัน ให้ใช้ฉบับล่าสุดที่ตรวจสอบ commit / วันที่ / แหล่งที่มาได้
3. Draft ล่าสุดยังคงเป็น Draft; ความใหม่ไม่ได้อนุมัติให้เขียนโค้ด, merge, ผ่าน test gate หรือ release
4. ข้อมูลเก่าที่ถูกแทนที่ไม่ใช้เป็น requirement ปัจจุบัน
5. เก็บเฉพาะประวัติที่จำเป็นต่อ audit หรืออธิบายเหตุผลทางเทคนิค; สำเนาซ้ำและข้อมูลที่ไม่เพิ่มสาระให้ตัดออกจาก Hub
6. หากวันที่/แหล่งที่มาไม่พอจะตัดสิน ให้ระบุ UNKNOWN และหยุดถาม Owner เฉพาะจุด
7. ข้อกำหนดคุ้มครองด้านล่างเปลี่ยนได้เฉพาะเมื่อ Owner ระบุเปลี่ยนอย่างชัดเจน

## 2. กฎเอกสารโครงการ — MAIN ONLY (บังคับใช้)

1. เอกสารโครงการ RAIN ที่เป็นข้อกำหนด, Spec, Architecture, Plan, Decision, Status, QA หรือคู่มือการทำงาน ต้องมีฉบับปัจจุบันอยู่บน Branch `main` เท่านั้น
2. `main` เป็น Single Source of Truth สำหรับเอกสารโครงการทุกประเภท ห้ามสร้างหรือดูแลชุดเอกสารหลักซ้ำบน feature branch, documentation branch หรือ branch อื่น
3. ห้ามเปิด documentation-only branch หรือ documentation-only PR เพื่อเก็บเอกสารฉบับจริง เอกสารที่แก้ไขต้องอัปเดตบน `main` ตามขั้นตอนอนุมัติของ Owner
4. Feature branches และ PR ของโค้ดต้องอ้างอิงเอกสารด้วยลิงก์ไปยังไฟล์บน `main` ห้ามคัดลอกเอกสารทั้งชุดไปเก็บเป็นสำเนาแยก
5. หากจำเป็นต้องมีไฟล์ชั่วคราวเพื่อทำงาน ให้ถือเป็น working copy เท่านั้น ห้ามใช้เป็นแหล่งอ้างอิงหรือคำสั่งแทน `main` และต้องไม่นำสำเนานั้นเข้า branch/PR
6. README และเอกสาร pointer ทุกจุดต้องชี้ไปยังเอกสารหลักบน `main`
7. ประวัติการเปลี่ยนแปลงเก็บใน Git history ของ `main` ได้ ไม่ต้องเก็บ snapshot หรือ daily log ซ้ำเป็นเอกสารปัจจุบัน
8. เมื่อพบเอกสารบน branch อื่นที่ขัดแย้งกับ `main` ให้ยึด `main` และแจ้งให้ลบ/ยกเลิกสำเนาที่ไม่ใช่แหล่งจริงตามขอบเขตที่ได้รับอนุมัติ
9. ห้ามใช้ branch ที่ยังไม่ถูกรวมเข้า `main` เป็นหลักฐานว่าเอกสารได้รับการยืนยันแล้ว
10. Branch เก่าที่มีเอกสาร snapshot อยู่แล้วให้ถือเป็น historical refs เท่านั้น ไม่ใช่ canonical docs; ห้ามแก้ไขต่อหรือใช้อ้างอิง requirement ปัจจุบัน
11. ก่อนลบ Branch ต้องตรวจว่าไม่มี PR เปิดอยู่ ไม่มี source code/build/workflow ที่ยังต้องใช้ และไม่มีหลักฐานเฉพาะที่ยังไม่ได้เก็บรักษา
12. การมี prefix `docs/` ไม่ได้แปลว่าเป็น documentation-only branch; ต้องตรวจ changed files และ PR ก่อนจัดประเภท
13. สถานะ Branch/PR ล่าสุดให้ยึด `09_STATUS.md` ซึ่งต้องตรวจจาก GitHub ก่อนรายงาน

## 3. Product และ Architecture

- ใช้ Greenfield Rewrite / RAIN Core เป็นฐาน ไม่ถือว่า legacy browser เป็นสถาปัตยกรรมปัจจุบัน
- Architecture: Hub & Spoke
- `:app` เป็น Composition Root
- `:core` เป็น thin hub / contracts / events เท่านั้น
- Core ห้ามรู้จักรายชื่อ Feature Modules
- Core ห้ามมี Browser, Downloader หรือ Player feature implementation
- Feature Modules ห้ามเรียกกันโดยตรง ให้สื่อสารผ่าน Core contracts/events
- เริ่มแยกเป็น package ใน Gradle module เดียว; แยก Gradle modules เมื่อขอบเขตนิ่ง
- Browser เป็น Module หนึ่ง ไม่ใช่ศูนย์กลางของ Core
- ไม่เพิ่ม Store ในแผนปัจจุบัน
- INSEE = JavaScript Engine; SINGTO = Rendering Engine
- RAIN Engine ทำงานบนอุปกรณ์ Android; ไม่ต้องมี RAIN server
- Firefox ใช้ศึกษาและตรวจ candidate source เป็นรายส่วนเท่านั้น ห้ามนำ decompiled APK code, Firefox branding, UI assets, icons หรือ strings มาใช้

## 4. Fixed technology stack

Kotlin, Jetpack Compose, Gradle, Hilt + KSP, Coroutines/Flow, Room, DataStore, JUnit, AndroidX Test และ GitHub Actions

Native dependencies ต้องตรวจ technical scope, source provenance, license, dependency closure, security และ Android ARM64 ก่อนเสนอใช้งานจริง

## 5. Release / Update — ห้ามเปลี่ยนเอง

- Application ID: `com.rain.browser`
- ใช้ Android Keystore เดิม
- ใช้ Signing Certificate เดิม
- คง Release Workflow เดิม
- เป้าหมายรุ่น 1.0.0 จากฐาน 0.1.9 / versionCode 10; versionCode ใหม่ต้องมากกว่า 10
- ต้องติดตั้งทับแอปเดิมได้ ไม่บังคับ uninstall หรือ clear data
- ห้ามเปลี่ยน updater, signing, keystore, certificate, package ID, version assertions หรือ release configuration โดยไม่มีอนุมัติ
- ห้ามสร้าง tag, GitHub Release, Candidate APK หรือ Official APK โดยไม่มีอนุมัติ
- ห้าม Merge PR หรือเปลี่ยน main โดยไม่มีอนุมัติแยกต่างหาก

## 6. Security / Privacy

- ห้ามส่ง Cookie, Authorization, Token, Referer, request headers หรือ credentials ผ่าน Core messages
- ห้ามส่ง telemetry, analytics หรือ browsing data ออกโดยไม่ได้รับอนุญาต
- ห้าม DRM bypass, paywall bypass, authentication/access-control bypass
- จำกัด network access ตาม Origin, redirect และ SSRF policy
- ห้ามเปิดเผย token, signed URL หรือ credentials ใน UI, log, notification หรือเอกสาร
- arm64-v8a เป็น ABI เป้าหมายปัจจุบัน เว้นแต่ Owner เปลี่ยน
- Debug modules A–D เป็น test scaffolding เท่านั้น ห้ามเข้า Release build

## 7. Offline retention

ข้อมูล Offline ที่เข้าเงื่อนไขอาจถูกล้างหลังประมาณ 24 ชั่วโมงตามนโยบายล่าสุด ไม่ใช้ข้อกำหนดเก่า 30 วัน และไม่เก็บถาวรโดยไม่มีเหตุผล/อนุมัติ

## 8. การทำงานและตรวจรับ

- ทำตาม Spec ที่ได้รับ ไม่เพิ่ม feature หรือเปลี่ยน architecture เอง
- ทุกสถานะ DONE ต้องมี commit และหลักฐานตาม acceptance criteria
- CI ผ่านเฉพาะ commit และ test scope ที่รันจริง
- แยก CI, emulator, runtime, physical-device และ owner acceptance ออกจากกัน
- บันทึก commit, CI run, test results, known limitations และ approval ทุกครั้ง
- คำว่า “ปิดงาน” อนุมัติการดำเนินการที่จำเป็นต่อการปิด task นั้น แต่ไม่ยกเลิกข้อจำกัด fixed ด้านบน
