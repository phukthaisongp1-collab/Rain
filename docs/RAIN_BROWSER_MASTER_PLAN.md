# RAIN Browser — Master Development Plan

เอกสารนี้เป็นแหล่งอ้างอิงหลัก (Single Source of Truth) สำหรับทิศทางการพัฒนา RAIN Browser, ลำดับงาน, ตารางติดตาม, กฎและขั้นตอนการอัปเดตแอป ทุกการเปลี่ยนสถานะต้องปรับปรุงตารางในเอกสารนี้เพื่อป้องกันงานซ้ำหรือข้อมูลขัดแย้ง

> สถานะเอกสาร: แผนหลักฉบับใหม่ รอเจ้าของโครงการตรวจสอบและอนุมัติผ่าน Pull Request  
> หลักการ: วิเคราะห์ก่อน ออกแบบและเขียนสเปกให้ชัดเจนก่อนพัฒนา ไม่เริ่มเขียนระบบใดจนกว่าเจ้าของโครงการจะอนุมัติ Technical Specification ของระบบนั้น

## 1. เป้าหมายและแนวทาง

- พัฒนา RAIN Browser ใหม่โดยใช้ Repository เดิม `phukthaisongp1-collab/Rain` และเก็บ Git history เดิมไว้
- ออกแบบโครงสร้างแอปใหม่ ไม่ยึดติดกับสถาปัตยกรรมเดิม เว้นแต่ข้อจำกัดด้านตัวตนแอป การลงนาม และการอัปเดตที่ต้องรักษา
- ใช้ Google Chrome Android เป็นแอปอ้างอิงด้านประสบการณ์ Browser
- ใช้ All Video Downloader & Player เป็นแอปอ้างอิงด้านการตรวจจับสื่อ การดาวน์โหลด และการเล่นวิดีโอ
- ศึกษาพฤติกรรมและโครงสร้างจากหลักฐานที่ตรวจสอบได้ แยกข้อเท็จจริงออกจากข้อสันนิษฐาน ห้ามสรุปความสามารถจากชื่อคลาสหรือเมธอดที่ถูก obfuscate เพียงอย่างเดียว
- พัฒนาเป็นระบบย่อยตามลำดับ โดยแต่ละระบบต้องมี Blueprint และ Technical Specification ที่เจ้าของอนุมัติก่อนเริ่ม implementation
- ใช้เครื่องมือและบริการฟรีเป็นหลัก เว้นแต่เจ้าของอนุมัติค่าใช้จ่ายเป็นกรณีไป

## 2. ข้อกำหนดและขอบเขตที่ห้ามละเมิด

### 2.1 ตัวตนและการลงนามแอป

- ต้องรักษา application ID เดิม: `com.rain.browser` เว้นแต่เจ้าของอนุมัติการเปลี่ยนแปลงเป็นลายลักษณ์อักษร
- ห้ามเปลี่ยน Android Keystore เดิม
- ห้ามเปลี่ยน Signing Certificate เดิม ต้องตรวจสอบ certificate fingerprint ให้ตรงกับแอปที่ติดตั้งอยู่ก่อนสร้าง Candidate APK
- ห้ามถอนการติดตั้งแอปเดิมหรือสั่งล้างข้อมูลแอปเพื่อแก้ปัญหาการอัปเดต
- versionCode ของ Candidate/Release ใหม่ต้องสูงกว่าเวอร์ชันที่ติดตั้ง/เผยแพร่ก่อนหน้า และ versionName ต้องตรงกับแผนเวอร์ชันที่อนุมัติ

### 2.2 Release และการเผยแพร่

- ต้องรักษา Release workflow เดิมที่ `.github/workflows/android-release.yml` ห้ามเปลี่ยนโครงสร้างหรือพฤติกรรมโดยไม่ได้รับอนุมัติล่วงหน้า
- ห้ามสร้าง Git tag เพื่อเผยแพร่ Official Release และห้ามเผยแพร่ Official APK/GitHub Release หากเจ้าของยังไม่ได้อนุมัติอย่างชัดเจน
- ห้าม Merge Pull Request เอง ให้เจ้าของเป็นผู้ตัดสินใจขั้นสุดท้าย
- Candidate APK จาก GitHub Actions ใช้ตรวจสอบและติดตั้งอัปเดตด้วยตนเองได้ แต่ไม่ถือเป็น Official Release
- การเปลี่ยน version-specific literals ใน Release workflow ต้องได้รับอนุมัติก่อน แม้จะไม่เปลี่ยนโครงสร้าง workflow ก็ตาม

### 2.3 Auto Update

- ระบบ In-App/Auto Update ถูกพักงานตามคำสั่งเจ้าของโครงการเมื่อ 2 ธันวาคม 2026
- ห้ามพัฒนา ทดสอบ เปิดใช้งาน ปิดใช้งาน หรือเปลี่ยน Feature Flag, Launcher Activity หรือ runtime behavior ที่เกี่ยวข้อง จนกว่าเจ้าของจะสั่งให้กลับมาดำเนินการ
- แนวทางอัปเดตปัจจุบันคือดาวน์โหลด Candidate APK จาก GitHub Actions แล้วติดตั้งด้วยตนเองผ่าน Android Package Installer

### 2.4 การทดสอบบนมือถือจริง

- **ห้ามทดสอบบนมือถือจริงระหว่างการพัฒนารายระบบหรือระหว่างทำงานย่อย**
- การทดสอบบนมือถือจริงจะเริ่มได้เมื่อมี Candidate/เวอร์ชันใหม่ที่ผ่านการตรวจสอบและติดตั้งอัปเดตลงบนมือถือแล้วเท่านั้น
- หลังติดตั้งอัปเดต จึงดำเนินการ Device Acceptance Test ตามรายการทดสอบที่กำหนด
- ห้ามถอนการติดตั้งแอปเดิม ห้าม Clear Data และต้องติดตั้งทับแอปเดิมเพื่อยืนยันว่าอัปเดตได้จริง
- สถานะงานพัฒนาใน GitHub/CI ต้องแยกจากสถานะการยอมรับบนอุปกรณ์จริง ห้ามใช้การยังไม่ทดสอบมือถือมาเปลี่ยนสถานะงานพัฒนาที่เสร็จแล้วให้เป็นไม่เสร็จ

### 2.5 สิทธิ์ใช้งานและการเผยแพร่สาธารณะ

- ต้องคง License, Copyright Notice และ Third-party notices ที่จำเป็นในตัวแอปและ source distribution
- ก่อนเผยแพร่สาธารณะ ต้องตรวจสอบ LGPL corresponding source/relinking obligations รวมถึงวิธีเข้าถึง source ที่สอดคล้องกับเงื่อนไขใบอนุญาต
- ต้องตรวจสอบ codec และ patent licensing obligations ก่อนเผยแพร่สาธารณะ
- ประเด็นเหล่านี้เป็น Public Distribution Gate; ห้ามถือว่าผ่านแล้วจนกว่าจะมีหลักฐานและการอนุมัติ

## 3. แผนพัฒนาและลำดับงาน

### Phase 1 — Reference Research

1. ศึกษา Google Chrome Android: หน้าหลัก, address/search bar, navigation, tab management, menu, history, bookmarks, downloads, settings, privacy และ security
2. ศึกษา All Video Downloader & Player: หน้าจอ, browser, media detection, download flow, supported media types, background download, player, playlist และ file management
3. จัดทำแผนผัง flow และ evidence map เชื่อมโยงพฤติกรรมที่สังเกตได้กับ resource/source references
4. บันทึกข้อเท็จจริง ข้อสันนิษฐาน ข้อจำกัด และสิ่งที่ยังต้องตรวจสอบแยกจากกัน

### Phase 2 — New Architecture Blueprint

1. กำหนด module boundaries และ data flow ของแอปใหม่
2. ออกแบบ Browser Core และ WebView lifecycle
3. ออกแบบ navigation, tab/session state และ persistence
4. ออกแบบ media detection, download engine, background execution และ player integration
5. ระบุ permission, security, privacy, storage และ error handling
6. ตรวจสอบความเข้ากันได้กับ application ID, signing identity และ release constraints

### Phase 3 — UI/UX Design

1. ทำ information architecture และ navigation map
2. ออกแบบ homepage, browser screen, tabs, menu และ settings
3. ออกแบบ download manager, detected media UI, player และ file manager
4. จัดทำ state designs: loading, empty, error, permission denied, offline และ completed
5. ตรวจสอบความสอดคล้องของ visual system ทุกหน้าจอ

### Phase 4 — Technical Specifications and Approval

- จัดทำ Blueprint และ Technical Specification แยกตามระบบ
- ทุกสเปกต้องระบุ scope, input/output, states, data model, APIs/interfaces, permissions, error handling, acceptance criteria และ dependencies
- ส่งให้เจ้าของตรวจสอบและอนุมัติ
- ห้ามเริ่ม implementation ของระบบที่ยังไม่ได้รับอนุมัติ
- เมื่อมีการแก้สเปกที่กระทบ scope หรือ architecture ต้องบันทึกการอนุมัติใหม่

### Phase 5 — Development

พัฒนาทีละระบบตามลำดับ dependency ที่อนุมัติ:

1. Project foundation และ Browser Core
2. Navigation และ Address/Search Bar
3. Tab Management และ Session State
4. Homepage และ Browser UI
5. Media Detection
6. Download Manager และ Download Engine
7. Background Download และ Notification
8. Video Player และ Playback Integration
9. File Manager / Download Library
10. History และ Bookmarks
11. Settings, Privacy และ Security

แต่ละงานต้องมี branch/PR, implementation summary, automated/local verification ตามความเหมาะสม และอัปเดตตารางติดตาม ห้ามทำงานซ้ำหากมีรายการที่เสร็จแล้ว เว้นแต่มี issue หรือคำสั่งแก้ไขชัดเจน

### Phase 6 — Integration and QA

1. ตรวจสอบ integration ระหว่าง modules
2. รัน build, static checks และ automated tests ที่กำหนด
3. ตรวจสอบ regression และ data migration โดยไม่ใช้การทดสอบบนมือถือจริงก่อนติดตั้ง Candidate ใหม่
4. สร้าง Candidate APK ผ่าน workflow เดิม
5. ตรวจสอบ artifact, package ID, version metadata, SHA-256 และ signing certificate
6. เมื่อ Candidate ผ่านการตรวจสอบและติดตั้งอัปเดตลงมือถือแล้ว จึงเริ่ม Device Acceptance Test
7. บันทึกผลทดสอบจริง แยก Passed / Failed / Blocked พร้อมหลักฐาน

### Phase 7 — Release Preparation

1. ปิดประเด็น build, signing, version และ regression
2. ตรวจสอบ Public Distribution Gate ด้าน LGPL/source offer/notices และ codec/patent
3. จัดทำ release notes และ checksum
4. ส่ง Candidate และหลักฐานให้เจ้าของตรวจสอบ
5. เผยแพร่ Official Release ได้ต่อเมื่อได้รับอนุมัติชัดเจนเท่านั้น

## 4. ระบบที่ต้องศึกษาและพัฒนา

| ลำดับ | ระบบ | Reference หลัก | ผลลัพธ์ที่ต้องมี |
|---:|---|---|---|
| 1 | Browser Core | Chrome Android | Browser lifecycle, WebView, navigation core |
| 2 | Navigation / Address Bar | Chrome Android | URL input, search, loading, navigation controls |
| 3 | Tab Management | Chrome Android | Create/switch/close/restore tabs และ session state |
| 4 | Homepage / Browser UI | Chrome Android | Screen structure, menu, responsive states |
| 5 | Media Detection | All Video Downloader | Detection rules, media metadata, supported sources |
| 6 | Download Manager / Engine | All Video Downloader | Queue, progress, retry, storage, errors |
| 7 | Background Download | All Video Downloader | Background execution, notification, recovery |
| 8 | Video Player | All Video Downloader | Playback, controls, formats, playlist |
| 9 | File Manager | All Video Downloader | Browse, sort, open, delete และ file actions |
| 10 | History / Bookmarks | Chrome Android | Persistence, search, edit, delete |
| 11 | Settings / Security | Chrome Android | Permissions, privacy, site settings, app settings |

## 5. ตารางติดตามงานหลัก

**ความหมายสถานะ**
- `DONE`: มีผลลัพธ์ที่ตรวจสอบได้แล้ว
- `IN_PROGRESS`: กำลังดำเนินการ
- `NOT_STARTED`: ยังไม่เริ่ม
- `WAITING_APPROVAL`: รอเจ้าของอนุมัติ
- `BLOCKED`: ติดข้อจำกัดหรือรอข้อมูลที่จำเป็น
- `DEVICE_TEST_PENDING`: งานพัฒนาพร้อมแล้ว แต่รอการติดตั้งเวอร์ชันใหม่ก่อนทดสอบมือถือจริง

| ID | งาน | สถานะเริ่มต้น | ผลลัพธ์/หมายเหตุ |
|---|---|---|---|
| GOV-01 | ยืนยันแนวทางสร้าง RAIN ใหม่โดยใช้ Repository เดิม | DONE | เจ้าของกำหนดทิศทางแล้ว |
| GOV-02 | กำหนด Chrome และ All Video Downloader เป็น reference apps | DONE | ใช้เป็นต้นแบบคนละขอบเขต |
| GOV-03 | กำหนดข้อจำกัด Keystore, Signing, application ID และ Release workflow | DONE | ต้องรักษาข้อกำหนดในหัวข้อ 2 |
| GOV-04 | กำหนดให้ทดสอบมือถือหลังติดตั้งเวอร์ชันใหม่เท่านั้น | DONE | แยก Device Acceptance ออกจาก GitHub progress |
| RES-01 | ดึง APK ต้นแบบและเตรียมเครื่องมือ JADX ใน Termux | DONE | มีไฟล์วิจัยในเครื่องผู้ใช้ |
| RES-02 | Decompiled source และสร้าง inventory/research reports เบื้องต้น | DONE | มี Class/Resource/Media reports; ยังไม่ใช่ข้อสรุปการทำงาน |
| RES-03 | วิเคราะห์ All Video Downloader จากหลักฐานให้ครบ flow | IN_PROGRESS | ต้อง map source/resource กับพฤติกรรมจริง; PR #96 ยังเป็น PR แยกและยังไม่ merge |
| RES-04 | ศึกษา Google Chrome Android อย่างเป็นระบบ | NOT_STARTED | ต้องทำ reference matrix และ flow |
| RES-05 | สรุป evidence map และรายการข้อเท็จจริง/ข้อสันนิษฐาน | NOT_STARTED | เป็น output ปิด Phase 1 |
| ARC-01 | ออกแบบ New Architecture Blueprint | NOT_STARTED | เริ่มหลัง reference research เพียงพอ |
| UX-01 | จัดทำ UI/UX flow และ visual system | NOT_STARTED | ครอบคลุมทุกหน้าจอ |
| SPEC-01 | จัดทำ Technical Specifications แยกตามระบบ | NOT_STARTED | ต้องได้รับอนุมัติก่อน implementation |
| DEV-01 | พัฒนา Browser Core | NOT_STARTED | รอ architecture/spec approval |
| DEV-02 | พัฒนา Navigation และ Address Bar | NOT_STARTED | รอ dependency และ spec |
| DEV-03 | พัฒนา Tab Management | NOT_STARTED | รอ dependency และ spec |
| DEV-04 | พัฒนา Homepage และ Browser UI | NOT_STARTED | รอ UX/spec approval |
| DEV-05 | พัฒนา Media Detection | NOT_STARTED | รอ research/spec approval |
| DEV-06 | พัฒนา Download Manager และ Engine | NOT_STARTED | รอ architecture/spec approval |
| DEV-07 | พัฒนา Background Download | NOT_STARTED | รอ download engine/spec |
| DEV-08 | พัฒนา Video Player | NOT_STARTED | รอ research/spec approval |
| DEV-09 | พัฒนา File Manager | NOT_STARTED | รอ data model/spec |
| DEV-10 | พัฒนา History และ Bookmarks | NOT_STARTED | รอ architecture/spec approval |
| DEV-11 | พัฒนา Settings, Privacy และ Security | NOT_STARTED | รอ security/spec approval |
| QA-01 | Integration, automated/local QA และ regression | NOT_STARTED | ไม่รวม device acceptance |
| REL-01 | Build Candidate และตรวจ artifact/signature/version | NOT_STARTED | ใช้ workflow เดิม |
| DEVTEST-01 | ติดตั้ง Candidate ใหม่ทับแอปเดิมบนมือถือ | DEVICE_TEST_PENDING | ทำหลัง Candidate ผ่าน verification เท่านั้น |
| DEVTEST-02 | Device Acceptance Test หลังอัปเดต | DEVICE_TEST_PENDING | เริ่มได้หลัง DEVTEST-01 เท่านั้น |
| LEGAL-01 | ตรวจ LGPL/source offer/notices และ codec/patent gate | BLOCKED | ต้องเคลียร์ก่อน public distribution |
| REL-02 | เจ้าของอนุมัติ Official Release | WAITING_APPROVAL | ห้ามเผยแพร่ก่อนอนุมัติ |

### กฎการอัปเดตตาราง

1. อัปเดตสถานะทันทีเมื่อมีการส่งมอบงานหรือพบ blocker
2. เปลี่ยนเป็น `DONE` ได้เมื่อมีหลักฐาน เช่น commit/PR, เอกสาร, build result หรือผลตรวจสอบที่ระบุได้
3. งานที่ยังไม่ผ่านการอนุมัติห้ามเลื่อนเป็น implementation
4. งาน Device Test คงสถานะรอไว้จนกว่าจะติดตั้งเวอร์ชันใหม่ลงมือถือ
5. เมื่อมีการเปลี่ยน scope ให้เพิ่ม/แก้รายการในตารางก่อนเริ่มงาน ห้ามสร้างรายการซ้ำโดยไม่ตรวจ ID เดิม
6. ทุก PR ต้องระบุ Task ID ที่เกี่ยวข้อง และหลังปิดงานต้องใส่ PR/commit/deliverable ไว้ในคอลัมน์ผลลัพธ์

## 6. กฎและขั้นตอนการอัปเดตแอป

### 6.1 ก่อนเริ่มทำ Candidate

1. ตรวจสอบ branch และสถานะ `main` ล่าสุด
2. ตรวจสอบ versionName/versionCode ปัจจุบันจาก source/build metadata และ Release ล่าสุด ห้ามอาศัยเอกสารเก่าหรือคาดเดา
3. ตรวจสอบ application ID ว่ายังคงเป็น `com.rain.browser`
4. ตรวจสอบว่า signing configuration ใช้ Keystore เดิม และมีวิธีเข้าถึง key อย่างปลอดภัย
5. ยืนยัน certificate fingerprint จาก APK เดิม/Release ที่เชื่อถือได้ เพื่อใช้เทียบกับ Candidate
6. ตรวจสอบว่าไม่มีการแก้ Release workflow นอกเหนือจากที่ได้รับอนุมัติ

### 6.2 สร้างและตรวจสอบ Candidate

1. ทำงานผ่าน feature branch และ Pull Request
2. รัน CI/build ตาม workflow เดิม
3. ตรวจสอบว่า workflow ทำงานกับ commit/PR head ที่ต้องการจริง
4. ดาวน์โหลด Candidate artifact จาก GitHub Actions
5. ตรวจสอบ package ID, versionName, versionCode และ SHA-256
6. ตรวจสอบ signing certificate fingerprint ให้ตรงกับแอปเดิม
7. หากตรวจสอบข้อใดไม่ผ่าน ให้หยุด ห้ามนำไปติดตั้งอัปเดต

### 6.3 ติดตั้งอัปเดตบนมือถือ

1. ยืนยันว่า Candidate ผ่าน build และ signing verification แล้ว
2. ดาวน์โหลด APK ลงมือถือ
3. ติดตั้งทับแอป RAIN Browser เดิมผ่าน Android Package Installer
4. ผู้ใช้ต้องเป็นผู้ยืนยันการติดตั้งเอง ห้าม silent install
5. ห้ามถอนการติดตั้งแอปเดิมและห้าม Clear Data
6. หาก Android แจ้ง signature/package/version conflict ให้หยุดและเก็บ error; ห้ามแก้ด้วยการลบแอปเดิม

### 6.4 Device Acceptance Test

เริ่มขั้นตอนนี้ได้หลังติดตั้ง Candidate/เวอร์ชันใหม่ลงมือถือเรียบร้อยแล้วเท่านั้น

- บันทึก versionName/versionCode ก่อนและหลังอัปเดตเท่าที่ตรวจสอบได้
- ตรวจว่าแอปติดตั้งทับได้และเปิดใช้งานได้
- ตรวจข้อมูลผู้ใช้และข้อมูลที่ต้องคงอยู่
- ทดสอบเฉพาะ acceptance criteria ของงานที่รวมอยู่ใน Candidate
- บันทึก Passed / Failed / Blocked พร้อมขั้นตอนทำซ้ำและหลักฐาน
- หากพบปัญหา ให้สร้าง issue/PR แก้ไขและอัปเดต tracker; การทดสอบซ้ำบนมือถือให้ทำเมื่อมี Candidate ใหม่ที่ติดตั้งอัปเดตแล้ว

### 6.5 อนุมัติและเผยแพร่

1. สรุป CI, artifact verification, device acceptance และ known issues
2. ตรวจ Public Distribution Gate ด้าน LGPL, corresponding source/relinking, notices และ codec/patent
3. ส่งหลักฐานให้เจ้าของพิจารณา
4. ห้ามสร้าง tag, Merge PR หรือเผยแพร่ Official APK/GitHub Release จนกว่าเจ้าของอนุมัติอย่างชัดเจน
5. การอนุมัติ Candidate สำหรับทดสอบ ไม่ถือเป็นการอนุมัติ Official Release

## 7. วิธีทำงานร่วมกันและป้องกันงานวนซ้ำ

- ก่อนเริ่มทุกงาน ให้ตรวจเอกสารนี้ ตารางติดตาม PR/issue และ branch ที่เกี่ยวข้อง
- ใช้ Task ID เป็นตัวอ้างอิงหลักใน branch, commit, PR และรายงาน
- ก่อนสร้างงานใหม่ ให้ตรวจว่ามี Task ID หรือ PR ที่ทำเรื่องเดียวกันอยู่แล้วหรือไม่
- ทำทีละระบบตาม dependency และ approval gate
- ห้ามเริ่ม implementation จากแนวคิดหรือภาพอ้างอิงเพียงอย่างเดียว ต้องมี Technical Specification ที่อนุมัติแล้ว
- เมื่อส่งมอบแต่ละงาน ให้บันทึกไฟล์/โมดูลที่เปลี่ยน, commit/PR, ผลตรวจสอบ และงานถัดไป
- ถ้าข้อมูลไม่พอหรือหลักฐานขัดแย้งกัน ให้หยุดและถามเจ้าของ ไม่เดา
- ห้ามรวมสถานะ GitHub/CI กับผลทดสอบเครื่องจริงเป็นสถานะเดียวกัน

## 8. บันทึกการเปลี่ยนแปลงเอกสาร

| วันที่ | รายการ |
|---|---|
| 2026-12-06 | จัดทำ Master Development Plan ฉบับใหม่ รวมแผนพัฒนา ตารางติดตาม กฎและขั้นตอนอัปเดตไว้ในเอกสารเดียว |
