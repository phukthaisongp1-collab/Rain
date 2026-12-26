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
4. หากมี Branch/PR เดิมค้างอยู่ ให้ถือเป็นแหล่งงานที่ต้องตรวจสอบ ไม่ใช่ workflow สำหรับงานใหม่; ห้ามสร้าง Branch ใหม่ตามคำตัดสิน Owner ใน §2.2
5. หากจำเป็นต้องมีไฟล์ชั่วคราวเพื่อทำงาน ให้ถือเป็น working copy เท่านั้น ห้ามใช้เป็นแหล่งอ้างอิงหรือคำสั่งแทน `main` และต้องไม่นำสำเนานั้นเข้า branch/PR
6. README และเอกสาร pointer ทุกจุดต้องชี้ไปยังเอกสารหลักบน `main`
7. ประวัติการเปลี่ยนแปลงเก็บใน Git history ของ `main` ได้ ไม่ต้องเก็บ snapshot หรือ daily log ซ้ำเป็นเอกสารปัจจุบัน
8. เมื่อพบเอกสารบน branch อื่นที่ขัดแย้งกับ `main` ให้ยึด `main` และแจ้งให้ลบ/ยกเลิกสำเนาที่ไม่ใช่แหล่งจริงตามขอบเขตที่ได้รับอนุมัติ
9. ห้ามใช้ branch ที่ยังไม่ถูกรวมเข้า `main` เป็นหลักฐานว่าเอกสารได้รับการยืนยันแล้ว
10. Branch เก่าที่มีเอกสาร snapshot อยู่แล้วให้ถือเป็น historical refs เท่านั้น ไม่ใช่ canonical docs; ห้ามแก้ไขต่อหรือใช้อ้างอิง requirement ปัจจุบัน
11. ก่อนลบ Branch ต้องตรวจว่าไม่มี PR เปิดอยู่ ไม่มี source code/build/workflow ที่ยังต้องใช้ และไม่มีหลักฐานเฉพาะที่ยังไม่ได้เก็บรักษา
12. การมี prefix `docs/` ไม่ได้แปลว่าเป็น documentation-only branch; ต้องตรวจ changed files และ PR ก่อนจัดประเภท
13. สถานะ Branch/PR ล่าสุดให้ยึด `09_STATUS.md` ซึ่งต้องตรวจจาก GitHub ก่อนรายงาน
14. **ห้ามแก้ไขเอกสาร RAIN ทุกประเภทก่อน Owner อนุมัติอย่างชัดเจนและล่วงหน้า** ครอบคลุม Spec, Architecture, Plan, Decision, Status, Quality, README, pointer และคู่มือทั้งหมด การอนุมัติต้องระบุเอกสารหรือขอบเขตการแก้ไขให้เข้าใจได้; คำสั่งทั่วไป เช่น “ทำงานต่อ” หรือ “ปิดงาน” ไม่ถือเป็นการอนุมัติแก้เอกสารโดยอัตโนมัติ ห้ามแก้ เพิ่ม ลบ ย้าย หรือปรับสถานะเอกสารก่อนมีอนุมัติ


## 2.2 Owner Decision — พัฒนาและรวมงานบน main เท่านั้น (2026-12-22)

**คำตัดสินนี้มีผลตั้งแต่วันที่ 22 ธันวาคม 2026 จนกว่าโครงการ RAIN จะเสร็จสิ้น และมีผลเหนือข้อความเก่าที่อนุญาตหรือกำหนดให้ใช้ feature branch / integration branch / PR เป็น workflow ปกติ**

1. งานพัฒนา RAIN ทั้งหมดให้ทำบน Branch main โดยตรง ไม่สร้าง Branch ใหม่ ไม่แตก feature branch และไม่สร้าง integration branch เพิ่ม
2. การเปลี่ยนแปลงที่ได้รับอนุมัติให้ทำตาม Spec สามารถ Commit ลง main ได้โดยตรงตามขอบเขตงานและการอนุมัติของ Owner; ไม่ต้องเปิด PR เพื่อเป็นขั้นตอนบังคับ
3. Branch และ PR ที่มีอยู่ก่อนคำตัดสินนี้ต้องตรวจสอบเป็นรายรายการ ทั้งสถานะ, base/head, commits, changed files, dependencies, tests/CI, evidence, ความซ้ำซ้อน และความสอดคล้องกับเอกสารบน main
4. นำงานเดิมทุกส่วนที่ยังจำเป็น ถูกต้อง ไม่ซ้ำซ้อน และผ่านเกณฑ์ตรวจสอบ เข้ารวมใน main ตามลำดับ dependency โดยรักษาประวัติและความสามารถในการตรวจสอบย้อนกลับให้เหมาะสม งานที่ล้าสมัย, ถูกแทนที่, ผิดสเปก, ไม่ปลอดภัย หรือไม่มีหลักฐานเพียงพอ ห้ามนำเข้ารวมเพียงเพื่อให้ครบทุก PR; ให้บันทึกเหตุผลและเสนอการจัดการแทน
5. ห้าม Bulk merge หรือรวมทุก PR โดยไม่ตรวจ diff และ dependency ก่อน โดยเฉพาะ PR ที่เป็น Draft, PR ที่ซ้อนกัน, PR ที่มี head เดียวกัน/เนื้อหาซ้ำ และ PR ที่เปลี่ยน Workflow, Signing, Keystore หรือ Release configuration
6. PR ที่เปิดอยู่ยังคงสถานะเดิมจนกว่าจะตรวจและตัดสินใจเป็นรายรายการ; คำตัดสินนี้ไม่ใช่คำสั่งให้ Merge, Close, Retarget หรือ Delete PR/Branch ใดโดยอัตโนมัติ
7. ก่อนนำงานจาก Branch/PR เดิมเข้า main ต้องตรวจ exact commit, diff, build/test/CI evidence และผลกระทบต่อ fixed constraints; ห้าม force-push, reset หรือ rewrite main และห้าม rewrite Branch ที่มี PR เปิดอยู่
8. การทำงานบน main ไม่ได้ยกเลิกข้อกำหนดเรื่อง Spec, Quality Gates, acceptance evidence, review ของความปลอดภัย, หรือข้อห้ามเกี่ยวกับ Keystore, Signing Certificate, Application ID, updater และ Release Workflow
9. การอนุมัติให้ทำงานบน main เป็นการอนุมัติ workflow ระดับโครงการ ไม่ได้อนุมัติการเปลี่ยน scope, architecture, fixed constraints, merge งานที่ไม่ผ่านเกณฑ์, release หรือเผยแพร่ APK
10. สถานะการตรวจและรวมงานเดิมต้องบันทึกใน 09_STATUS.md; จนกว่าจะมีหลักฐานการรวมจริง ห้ามกล่าวว่างานจาก Branch/PR เดิมถูกรวมครบแล้ว

**การแทนที่ข้อกำหนดเดิม:** ข้อความในเอกสารที่กล่าวถึงการสร้าง/ใช้ feature branch, integration branch หรือ PR สำหรับงานใหม่ ให้ถือว่าถูกแทนที่โดยคำตัดสินนี้ ส่วนข้อกำหนดด้านการตรวจรับและ fixed constraints ยังคงมีผลเต็มรูปแบบ.

## 2.1 Mandatory onboarding before any project work — Owner decision

**มีผลกับผู้รับช่วงงานทุกคน ทุก task และทุก workstream** รวมถึง Developer, reviewer และผู้ช่วยที่เข้ามารับช่วงต่อ

1. ก่อนเริ่มงาน ต้องอ่านเอกสาร canonical ทั้ง 12 ไฟล์ใน `docs/RAIN_PROJECT/` (Master Index และเอกสารเจ้าของเรื่อง 11 ไฟล์) จาก `main` ให้ครบถ้วนและเข้าใจ ห้ามเลือกอ่านเฉพาะเอกสารที่เกี่ยวข้องกับ task ตามความเข้าใจของตนเอง
2. ต้องตรวจสอบ `main` และอ่าน current status/resume point จาก `09_STATUS.md` ก่อนใช้ข้อมูลจากแชต, branch หรือ handoff เก่า
3. ต้องศึกษาแอปอ้างอิงทั้งสองชุดที่กำหนดใน `04_BROWSER.md §4`: `Firefox-Research-Full.zip` และ `RAIN-Research-Full.zip` ก่อนเริ่มงาน
4. เมื่อพบปัญหา หรือจะออกแบบ/แก้ไข subsystem ใด ต้องตรวจโค้ด/ผล decompilation ของแอปอ้างอิงทั้งสองในส่วนที่เกี่ยวข้อง เปรียบเทียบ implementation, lifecycle, error handling, security และ tests เท่าที่หลักฐานมี ก่อนสรุปแนวทางแก้
5. รายงานต้องระบุไฟล์/class/method หรือ subsystem ที่ตรวจจากแต่ละแอป, สิ่งที่พบ, ข้อจำกัดของหลักฐาน, แนวทางที่เลือก และเหตุผลที่ไม่เลือกทางเลือกอื่น
6. ต้อง reconcile ผลศึกษากับ Owner decisions, RAIN architecture, contracts, security boundaries และ acceptance criteria ปัจจุบันก่อนลงมือ ห้ามคัดลอกแนวทางหรือ code โดยอัตโนมัติ

**Evidence limitation:** reference archives เป็น APK/decompiled inspection archives ไม่ใช่ original source repositories หรือ complete Kotlin/Gradle source projects และไม่มี complete original test suites ตามข้อเท็จจริงใน `04_BROWSER.md §14` และ `10_QUALITY.md §12`. การศึกษา archive ไม่ได้พิสูจน์ runtime behavior และไม่อนุญาตให้นำ decompiled code, assets, dependencies หรือ native binaries มาใช้ใน RAIN

หาก archive/code ไม่พร้อมหรือหลักฐานไม่พอ ให้ระบุ `BLOCKED / NOT VERIFIED` และแจ้ง Owner ก่อนเริ่มส่วนงานที่ต้องพึ่งข้อมูลนั้น ห้ามเดาหรือข้ามขั้นตอนเงียบ ๆ

ข้อกำหนดนี้เป็น onboarding/work method ไม่ได้เปลี่ยน architecture, roadmap, scope, source reuse policy, license/security gates หรืออนุมัติ implementation/merge/release ใด ๆ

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
- ไม่ใช้ PR merge เป็น workflow บังคับอีกต่อไป; ให้ทำงานบน main ตามคำตัดสิน Owner ใน §2.2 และห้ามนำงานที่ยังไม่ผ่านการตรวจเข้า main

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

### 8.1 คำสั่งทำงานต่อและขอบเขตการอนุมัติ

- เมื่อ Owner สั่ง “ทำงานต่อ” หรือ “ทำงาน RAIN ต่อจาก Roadmap” ให้เริ่มจากอ่านเอกสาร canonical บน `main` และตรวจสถานะ GitHub ล่าสุด จากนั้นดำเนินงานถัดไปที่ Roadmap และ Spec อนุมัติไว้แล้ว โดยไม่ถามยืนยันซ้ำในขั้นตอนปกติ
- คำสั่งดังกล่าวอนุญาตให้ดำเนินงานภายในขอบเขตที่อนุมัติอยู่แล้วบน main โดยตรงตาม §2.2 แต่ **ไม่อนุญาตให้แก้เอกสารใด ๆ** เว้นแต่ Owner อนุมัติการแก้เอกสารนั้นไว้ก่อนอย่างชัดเจนตามข้อ 2.14
- การอนุญาตข้างต้นจำกัดเฉพาะการบันทึกผลและสถานะตาม Spec เดิม ไม่อนุญาตให้เปลี่ยน Product Scope, Spec, Architecture, Owner Decision หรือข้อกำหนด fixed โดยพลการ
- คำสั่งดังกล่าวไม่อนุญาตให้ merge/ปิด PR เดิมโดยอัตโนมัติ, force-push/reset/rewrite refs, เปลี่ยน Keystore/Signing/Updater/Release Workflow, สร้าง Tag/Release/APK หรือเผยแพร่แอป การกระทำเหล่านี้ยังต้องได้รับอนุมัติแยกต่างหากตามข้อกำหนดที่เกี่ยวข้อง
- หากพบ requirement ขัดแย้ง ข้อมูลจำเป็นไม่ครบ หรือจำเป็นต้องเปลี่ยนขอบเขต ให้หยุดเฉพาะส่วนนั้นและถาม Owner; งานส่วนอื่นที่ไม่ติดข้อขัดข้องดำเนินต่อได้

### 8.2 ขั้นตอนบังคับเมื่อจบแต่ละ Task

1. ตรวจ diff และเทียบผลที่ทำกับ Spec, scope และ acceptance criteria ของ task
2. รันทดสอบที่เกี่ยวข้องตามเกณฑ์ตรวจรับจริง ห้ามใช้ผล build แทน runtime test หรือใช้ emulator แทน physical-device acceptance
3. บันทึกหลักฐานที่ตรวจย้อนกลับได้ ได้แก่ main exact commit SHA (หรือ branch/PR เฉพาะกรณีตรวจงานเดิม), workflow/run ID และ URL, test scope/command, ผล PASS/FAIL/NOT RUN/BLOCKED และ artifact ที่เกี่ยวข้อง
4. ตรวจ acceptance criteria ทีละข้อ และบันทึก known limitations, regression, blocker และรายการที่ยังไม่ทดสอบอย่างตรงไปตรงมา
5. ก่อนแก้ไข `09_STATUS.md`, `10_QUALITY.md` หรือเอกสารเจ้าของเรื่องทุกกรณี ต้องได้รับ Owner approval ล่วงหน้าอย่างชัดเจนตามข้อ 2.14 ก่อนเสมอ เมื่อได้รับอนุมัติแล้วจึงอัปเดตเฉพาะขอบเขตที่อนุมัติ; หากยังไม่ได้รับอนุมัติ ให้รายงานผลและสถานะในข้อความส่งมอบโดยไม่แก้เอกสาร
6. ระบุ Next Task ที่ทำต่อได้ทันที พร้อม dependency, prerequisite และเงื่อนไขที่ต้องผ่านก่อนเริ่ม
7. รายงาน Owner สั้น ๆ ว่าทำอะไร, เปลี่ยนไฟล์ใด, ทดสอบอะไร, หลักฐานอยู่ที่ใด, อะไรยังค้าง และงานถัดไปคืออะไร

### 8.3 เงื่อนไขการกำหนดสถานะ

- ใช้ `DONE` ได้เมื่อ scope และ acceptance criteria ของ task ผ่านครบ มีหลักฐานตรงกับ exact commit และอัปเดตสถานะ canonical บน `main` แล้ว
- หากโค้ดเสร็จบน feature branch แต่ PR ยังไม่ merge ให้ระบุว่า implementation เสร็จบน branch / รอ integration ห้ามรายงานว่า integrated หรือ merged แล้ว
- หาก acceptance criteria ยังไม่ผ่านหรือหลักฐานไม่ครบ ให้ใช้ `IN_PROGRESS`, `BLOCKED`, `NOT RUN` หรือสถานะที่ตรงข้อเท็จจริง ห้ามยกระดับเป็น DONE
- งานที่ถูก block ต้องบันทึกสาเหตุ หลักฐานที่มี สิ่งที่ยังขาด และเงื่อนไขที่ทำให้กลับมาดำเนินการต่อได้
- ไม่สร้าง daily log หรือสำเนา status ซ้ำบน feature branch; ใช้ Git history ของ `main` และ canonical status/quality docs เป็นบันทึกกลาง

### 8.4 Owner Decision — Phase implementation, Emulator validation and final physical-device acceptance (2026-12-21)

Owner approved this project-wide execution cadence. It changes when validation runs, not what must pass.

1. Complete each Phase implementation as a coherent work unit after studying its canonical Spec/documents and the relevant subsystems in both required Android reference archives.
2. After implementation is complete, review the full diff, interfaces, integration, error handling, lifecycle and security; then run the Phase's required CI/build, static analysis/lint, unit, integration, instrumentation and other Spec-mandated tests in a consolidated validation cycle.
3. Emulator validation is mandatory for every Phase. Record exact source SHA, emulator image/API/ABI/configuration, commands/workflow/run IDs, logs, artifacts and per-criterion results. Emulator PASS is not physical-device PASS.
4. Do not perform routine physical-device testing during individual Phases. Accumulate mandatory device/runtime test cases and execute them together during Final Integrated Acceptance after the relevant implementation is integrated.
5. Deferral is not a waiver. Physical/native/security/performance criteria remain mandatory and Product Acceptance/Release remain blocked until all required final physical-device tests and other gates pass with evidence.
6. If a critical safety/correctness dependency cannot responsibly proceed without earlier device evidence, stop that dependency and request an Owner decision; do not silently break this cadence or bypass a gate.
7. Batch related edits under `10_QUALITY.md §15.1`. Early CI runs are allowed only for justified diagnosis, security or correctness needs. Never suppress workflows, remove tests, weaken assertions, reduce coverage or lower thresholds to save runs.

This decision supersedes earlier routine per-Phase physical-device execution timing statements. Historical evidence remains unchanged. Detailed execution rules are in `01_PROJECT.md §8.4`, `04_BROWSER.md` and `10_QUALITY.md §20.

## 3.1 Owner Decision — Browser + Downloader Architecture (B2)

**Approval:** Owner approval received 2026-12-13 for all six B2 architecture decisions below. This section is authoritative over earlier review-only proposals where they differ.

1. **Private browsing downloads:** A download from a private tab is permitted only after the user explicitly selects and confirms it. The resulting user-requested download file may remain as a normal downloaded file. When the private session closes, private-session identifiers, source/session context and private browsing/history associations must be removed; private credentials and session cookies must never be copied into Downloader or Core.
2. **Downloaded asset ownership:** Downloader owns downloaded media files, task records, staging and validation records. Offline separately owns saved-page/content records and its retention lifecycle. No Store module is introduced. Player accesses validated assets through a read-only capability/lease, not raw paths or another module's database.
3. **Initial process topology and byte transport:** Browser Host and Downloader run in the same application process initially. Renderer remains isolated in a separate process without direct network, credential, Core-registry or persistent-storage authority. ByteSourceLease initially uses a bounded same-process pull stream with explicit close, cancellation, backpressure and read/size/time limits. No unbounded byte buffering and no byte payloads through Core events.
4. **Core capability invocation:** Use a generic typed capability registry/invocation model resolved by contract ID and version. Core must not route by hard-coded feature/module names. Typed requests/results retain correlation, deadline, cancellation, idempotency where applicable, provider generation and stable sanitized errors.
5. **Retry and concurrency:** Retry must be finite and bounded; no infinite automatic retry. Retry/backoff thresholds and concurrency ceilings are engineering parameters to be measured and recorded before transfer implementation is finalized. Do not inherit legacy concurrency values by default. Permission/origin/security denials are not automatically retried.
6. **Manifest/HLS scope:** Manifest/HLS child-resource enumeration is deferred and excluded from the initial B2 implementation scope. No HLS format support is claimed or implemented under this approval. Any future inclusion requires a separate feasibility, security and end-to-end acceptance review.

This approval closes the B2 architecture decision gate. It does not claim that contracts, stream transport, Browser runtime or Downloader have been implemented or passed tests. Numeric resource limits and retry/concurrency values remain measurable implementation parameters, not unresolved Owner architecture decisions.

 
## 9. Owner direction — Reverse Engineering as the governing engineering method

## 9.1 Owner Decision — Browser-Centric RAIN Reboot (2026-12-26)

**สถานะ: APPROVED — เป็นทิศทางสถาปัตยกรรมและผลิตภัณฑ์ปัจจุบัน มีผลเหนือข้อกำหนดเดิมที่ขัดแย้งกัน**

1. RAIN เป็น Android Web Browser โดย Browser เป็นแกนหลักของแอปและเป็นเจ้าของวงจรชีวิตการท่องเว็บทั้งหมด ไม่ใช่ Feature Module ที่อยู่ใต้ RAIN Core
2. ยกเลิก Hub & Spoke / Core-as-module-hub สำหรับสถาปัตยกรรมเป้าหมายของ Reboot ห้ามออกแบบ Core เป็นศูนย์กลางบังคับของทุกความสามารถ และห้ามเพิ่ม Core contracts/events/registry เพียงเพื่อคงสถาปัตยกรรมเดิม
3. App เป็น composition root ของแอป และ Browser เป็นแกนผลิตภัณฑ์/สถาปัตยกรรม ความสามารถ Download, Player, Offline, Translate และ TTS เป็นความสามารถที่เชื่อมอยู่ภายใต้ประสบการณ์และ lifecycle ของ Browser ด้วยขอบเขตภายในที่ชัดเจน ไม่ใช่ spokes ที่ต้องผ่าน Core
4. การแยก package หรือ Gradle module ภายใน Browser ทำได้เมื่อมีเหตุผลด้าน ownership, testability หรือ build boundaries ที่พิสูจน์ได้ แต่ห้ามถือว่าเป็นข้อบังคับให้กลับไปใช้ Hub & Spoke และห้ามเปลี่ยนโครงสร้างจริงจนกว่าจะมี Reboot Architecture Spec ที่อนุมัติ
5. ใช้ Firefox-Research-Full.zip เป็นแหล่งอ้างอิงหลักสำหรับ Browser UI, navigation, tabs, lifecycle, engine integration, networking, rendering, JavaScript/Web Platform, permissions, storage, security, accessibility และ test strategy โดยใช้ evidence-led Reverse Engineering ทีละ subsystem
6. Reverse Engineering หมายถึงตรวจไฟล์/คลาส/เมธอด/ทรัพยากร/สัญลักษณ์ที่พบจริง ทำแผนผัง ownership และ data/control flow แยก observed facts ออกจาก hypotheses แล้วออกแบบและเขียน implementation ที่ RAIN เป็นเจ้าของเอง ไม่ใช่คัดลอก decompiled source หรือ embed Firefox ทั้งชุด
7. RAIN-Research-Full.zip ใช้ศึกษาเฉพาะ Video/Media Detection, Downloader, transfer lifecycle, file handling และ Player workflow เท่านั้น ห้ามใช้ WebView/BrowserActivity ภายใน archive นี้เป็นหลักฐานออกแบบ Browser หรือ Browser Engine
8. งาน INSEE, SINGTO, Browser Engine, Renderer, Host, IPC และ prototype เดิมให้เก็บรักษาไว้ก่อน ห้ามลบหรือทิ้งโดยอัตโนมัติ ต้องทำ inventory, ตรวจ provenance/license, buildability, test evidence และความสอดคล้องกับสถาปัตยกรรมใหม่ แล้วจัด disposition เป็น REUSE, ADAPT, RESEARCH ONLY, REPLACE หรือ RETIRE ก่อนนำกลับมาใช้
9. Reboot เริ่มจากเอกสารและ Architecture Spec ก่อน implementation ห้ามเริ่มเขียนโค้ดหรือเปลี่ยน Gradle/module structure จากคำตัดสินนี้เพียงอย่างเดียว ต้องจัดทำ Reboot Architecture/Work Plan ที่ระบุ product scope, Browser subsystem boundaries, engine strategy, recovery plan ของงานเดิม, phase sequence และ acceptance gates แล้วขอ Owner อนุมัติก่อน
10. ข้อกำหนดเก่าที่ระบุ Browser เป็น Feature Module, Core เป็น mandatory hub, inter-feature communication ผ่าน Core หรือกำหนด Core contracts/registry เป็นสถาปัตยกรรมเป้าหมาย ให้ถือว่า SUPERSEDED สำหรับ Reboot นี้ ส่วนหลักฐานประวัติการทำงาน/ผลทดสอบเดิมยังคงเป็น historical evidence และห้ามแก้สถานะ PASS/CLOSED ย้อนหลังโดยไม่มี audit
11. ข้อกำหนดด้าน security/privacy, license/provenance, test quality, app identity, data-preserving update, signing/keystore และ release safety ยังคงมีผล เว้นแต่ Owner อนุมัติเปลี่ยนแปลงแยกต่างหาก

คำตัดสินนี้เปลี่ยนทิศทางเอกสารและสถาปัตยกรรมเป้าหมายเท่านั้น ไม่ได้อนุมัติการลบ source code, การเปลี่ยน dependency/engine backend, การ merge/ปิด PR, การสร้าง APK, การเปลี่ยน signing/release workflow หรือการเผยแพร่ release


RAIN Browser and its dependent product modules shall use evidence-led Reverse Engineering of the Owner-provided Firefox and RAIN reference archives as the required development method. The objective is to understand and compare architecture, behavior, interfaces, lifecycle, failure handling, security and test strategy, then independently design and implement RAIN-owned systems.

This direction requires reference-file study in every applicable Phase, not only B1. The phase-by-phase matrix and evidence requirements are canonical in `04_BROWSER.md §25`; acceptance enforcement is in `10_QUALITY.md §21`. Findings must be traceable to archive paths/classes/methods/native symbols and must distinguish observed facts from hypotheses and NOT VERIFIED items.

This direction does not authorize copying decompiled code, assets, branding, binaries or dependencies; does not select GeckoView, Gecko/libxul, WebRender, SWGL, SpiderMonkey or another candidate automatically; and does not change Core contracts, technology stack, security invariants, performance budgets, release/signing workflow or physical-device gates. Any source/dependency/backend selection requiring separate approval remains subject to its existing gate.

Completed Phase records remain historical evidence. If the new comparative study exposes a material gap, record the affected acceptance criteria, evidence, impact and smallest necessary rework proposal. Reopen or revise a Phase only through the existing Owner decision/change-control process; do not erase or silently downgrade a valid historical closeout.
