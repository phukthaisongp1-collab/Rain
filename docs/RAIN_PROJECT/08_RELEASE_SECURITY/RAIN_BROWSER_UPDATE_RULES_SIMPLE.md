# กฎการอัปเดตแอป RAIN Browser (ฉบับเข้าใจง่าย)

วันที่ปรับปรุง: 4 ธันวาคม 2026  
สถานะเวอร์ชันที่เจ้าของยืนยันว่าติดตั้งอยู่: 0.1.8 (versionCode 9)  
Candidate ถัดไป: 0.1.9 (versionCode 10) — เตรียม metadata ใน PR #95 แล้ว; รอ exact-head CI และ signed artifact  
PR #89: Merged

เอกสารนี้เป็นกฎอ้างอิงสำหรับเจ้าของโครงการ, PM และ Developer ทุกคน หากจะเปลี่ยนกฎข้อใด ต้องได้รับอนุมัติจากเจ้าของโครงการก่อน

## 1. เป้าหมายการอัปเดต

- RAIN Browser จะพัฒนาต่อไปทีละเวอร์ชัน เช่น 0.1.5 → 0.1.6 → 0.1.7
- งาน Auto Update ที่เริ่มไว้ในรอบ 0.1.6 ยังคงเป็นระบบอัปเดตหลักและเปิดใช้งานใน Candidate 0.1.7
- อนุญาตให้กลับมาพัฒนา In-App Updater ต่อได้แล้ว โดยถือว่าคำสั่งพักการพัฒนาก่อนหน้านี้ถูกแทนที่ด้วยคำสั่งล่าสุดของเจ้าของโครงการ
- การอนุญาตให้พัฒนา Auto Update ไม่ได้หมายถึงอนุญาตให้เผยแพร่ APK หรือเปลี่ยนระบบ Release

## 2. กฎสำคัญที่ห้ามฝ่าฝืน

### 2.1 ห้ามเปลี่ยน Android Keystore เดิม

- ต้องใช้ Keystore ชุดเดิมที่สร้างไว้ผ่าน Termux
- ห้ามสร้าง Keystore ใหม่มาแทน ห้ามลบ เขียนทับ หรือเปลี่ยนไฟล์กุญแจเดิม
- ต้องเก็บรักษาไฟล์กุญแจและข้อมูลรหัสผ่าน/alias อย่างปลอดภัย ห้ามนำข้อมูลลับไปใส่ใน GitHub หรือ log

### 2.2 ห้ามเปลี่ยน Signing Certificate เดิม

- APK ทุกเวอร์ชันต้องลงนามด้วยกุญแจชุดเดิม เพื่อให้ Android มองว่าเป็นแอป RAIN Browser ตัวเดิม
- ห้ามเปลี่ยน certificate หรือใช้กุญแจคนละชุดในการสร้าง APK อัปเดต
- ต้องตรวจสอบลายเซ็นของ APK ก่อนส่งมอบทุกครั้ง

### 2.3 ต้องคงระบบ Release เดิม

- ห้ามเปลี่ยนขั้นตอน Build, Signing และ Release เดิม หากยังไม่ได้รับอนุมัติ
- GitHub Release ยังคงเป็นช่องทางเผยแพร่ APK ตามกระบวนการเดิม
- การพัฒนา Auto Update ต้องทำงานร่วมกับระบบ Release เดิม ไม่สร้างหรือเปลี่ยนช่องทางเผยแพร่เอง

### 2.4 ห้ามเผยแพร่ Official APK โดยไม่ได้รับอนุมัติ

- การเขียนโค้ด การ Build และการทดสอบ ไม่ถือว่าเป็นการอนุมัติให้เผยแพร่
- ห้ามสร้างหรือเผยแพร่ APK ในฐานะ Official Release จนกว่าเจ้าของโครงการจะสั่งอนุมัติอย่างชัดเจน

### 2.5 ห้าม Merge Pull Request โดยไม่ได้รับอนุมัติ

- Developer สามารถเตรียม branch และ Pull Request เพื่อให้ตรวจสอบได้
- ห้าม Merge Pull Request เข้าสู่ branch หลัก จนกว่าเจ้าของโครงการจะอนุมัติอย่างชัดเจน

## 3. กฎการเพิ่มเวอร์ชัน

- ต้องเพิ่มเลขเวอร์ชันตามลำดับ ไม่ย้อนกลับไปใช้ versionCode เดิมหรือต่ำกว่า
- การเปลี่ยน versionName และ versionCode ต้องสอดคล้องกับเวอร์ชันที่เจ้าของโครงการอนุมัติ
- APK เวอร์ชันใหม่ต้องใช้ applicationId และ Signing Certificate เดิม เพื่อให้ติดตั้งทับแอปเดิมได้
- ก่อนส่งมอบต้องตรวจสอบว่า APK เป็นเวอร์ชันที่ถูกต้องและลงนามด้วย certificate เดิม

## 4. กฎสำหรับระบบ Auto Update

- ระบบ Auto Update ที่มีอยู่เปิดใช้งานแล้วใน Candidate 0.1.7 (`AUTO_UPDATE_ENABLED = true`) และยังคงใช้ GitHub Latest Release + `rain-update.json`
- ระบบต้องตรวจสอบข้อมูลเวอร์ชันจากแหล่ง Release ที่กำหนด โดยไม่เปลี่ยนกระบวนการ Release เดิม
- ห้ามระบบดาวน์โหลดหรือติดตั้ง APK ที่ไม่ผ่านการตรวจสอบแหล่งที่มา เวอร์ชัน และลายเซ็นตามข้อกำหนด
- **พฤติกรรมที่มีอยู่แล้วในระบบปัจจุบัน:** ตรวจสอบ Latest GitHub Release ที่เผยแพร่แล้ว, อ่านไฟล์ `rain-update.json`, ค้นหา APK asset ตามชื่อใน metadata, เปรียบเทียบ versionCode/versionName และตรวจสอบ SHA-256, applicationId และ Signing Certificate SHA-256 ก่อนส่งไฟล์ให้ Android Package Installer
- เมื่อพบอัปเดต แอปจะแจ้งผู้ใช้ให้เลือกอัปเดตหรือภายหลัง; หาก Android ต้องการสิทธิ์ติดตั้งแอปจากแหล่งนี้ แอปจะพาผู้ใช้ไปตั้งค่า และ Android จะแสดงหน้าต่างยืนยันการติดตั้งเอง
- PR #52 มีขอบเขตเพียงเปิด Feature Flag `AUTO_UPDATE_ENABLED` เพื่อกลับมาใช้ implementation เดิม ไม่ได้เปลี่ยนวิธีตรวจสอบ ดาวน์โหลด ตรวจสอบความถูกต้อง หรือการติดตั้ง
- หากต้องการเปลี่ยนพฤติกรรมเดิม เช่น แหล่ง Release, รูปแบบ metadata, วิธีแจ้งเตือน, ขั้นตอนดาวน์โหลด/ตรวจสอบ หรือการยืนยันติดตั้ง ต้องจัดทำสเปกและได้รับอนุมัติก่อนแก้โค้ด
- การติดตั้งต้องเป็นไปตามข้อจำกัดและหน้าต่างยืนยันของ Android ห้ามอ้างว่าสามารถติดตั้งแบบเงียบ (silent install) ได้ หากแอปไม่มีสิทธิ์ระบบที่รองรับ
- การเปิดใช้งานจริงกับผู้ใช้และการเผยแพร่ Official APK ยังคงต้องได้รับอนุมัติจากเจ้าของโครงการ

## 5. การตรวจสอบก่อนส่งมอบแต่ละเวอร์ชัน

1. ตรวจสอบว่าใช้ Android Keystore เดิม
2. ตรวจสอบว่า Signing Certificate ตรงกับเวอร์ชันที่ติดตั้งอยู่
3. ตรวจสอบ applicationId, versionName และ versionCode
4. ตรวจสอบว่า Release workflow เดิมไม่ถูกเปลี่ยนแปลง
5. ทดสอบการอัปเดตจากเวอร์ชันก่อนหน้า โดยไม่ถอนการติดตั้งแอปเดิม
6. แยกผล CI ออกจากผลทดสอบบนโทรศัพท์จริง และบันทึกหลักฐานทั้งสองอย่าง
7. รอคำสั่งอนุมัติก่อน Merge PR หรือเผยแพร่ Official APK

## 6. สรุปจำง่าย

- กุญแจเดิม: ห้ามเปลี่ยน
- ลายเซ็นเดิม: ห้ามเปลี่ยน
- ระบบ Release เดิม: ห้ามเปลี่ยนเอง
- Auto Update: เปิดใช้งานใน Candidate 0.1.7 และต้องทดสอบการอัปเดตจริงบนเครื่อง
- เวอร์ชันใหม่: เพิ่มเลขเวอร์ชันตามลำดับ และต้องอัปเดตทับแอปเดิมได้
- Official APK: ห้ามเผยแพร่ถ้าเจ้าของโครงการยังไม่อนุมัติ
- Pull Request: ห้าม Merge ถ้ายังไม่ได้รับอนุมัติ

---

**หมายเหตุ:** เอกสารนี้บันทึกนโยบายและพฤติกรรมของ implementation ที่มีอยู่แล้ว การเปิด Feature Flag ใน PR #52 เป็นการนำระบบเดิมกลับมาใช้เท่านั้น ไม่ใช่การอนุมัติให้เปลี่ยนพฤติกรรมหรือเผยแพร่ Official APK


## 7. สถานะการเตรียมอัปเดต 0.1.7 — 1 ธันวาคม 2026

- `UpdateGateActivity` เป็น Launcher Activity และ `AUTO_UPDATE_ENABLED` เปิดเป็น `true` ใน Candidate 0.1.7
- ระบบตรวจ Latest GitHub Release, `rain-update.json`, APK asset, SHA-256, application ID, versionCode/versionName และ Signing Certificate SHA-256 ก่อนเปิด Android Package Installer
- CEO อนุมัติให้ปรับเฉพาะค่าเวอร์ชันที่ Release workflow ตรวจสอบจาก 0.1.6 / code 7 เป็น 0.1.7 / code 8 และให้ชื่อ APK/Release metadata สอดคล้องกับ 0.1.7
- การปรับดังกล่าวอยู่บน PR #83 เท่านั้น ไม่แก้ `main`; คง Keystore, Signing Certificate, application ID และขั้นตอน Build/Signing/Release เดิม
- การแก้ workflow ไม่ใช่การอนุมัติให้สร้างหรือเผยแพร่ Official APK/GitHub Release และไม่ใช่การอนุมัติ Merge PR
- ยังต้องผ่าน exact-head CI, signed APK verification และทดสอบ Auto Update จริงจากแอปเดิมบนโทรศัพท์ โดยบันทึก installed version/build ก่อนทดสอบ


### 7.1 ปรับความทนทานของการดาวน์โหลด APK — 1 ธันวาคม 2026

- แยก HTTP client สำหรับดาวน์โหลด APK ออกจากคำขอตรวจ Release/metadata
- การดาวน์โหลด APK ใช้ idle read timeout 30 วินาที และไม่จำกัดเวลารวมของการดาวน์โหลด เพื่อรองรับ APK ขนาดใหญ่หรือเครือข่ายมือถือที่ช้า
- ยังคงจำกัดขนาด APK, ตรวจ SHA-256, application ID, versionCode/versionName และ Signing Certificate SHA-256 เหมือนเดิม
- ไม่เปลี่ยนแหล่ง Release, รูปแบบ metadata, ขั้นตอนยืนยันของ Android หรือการติดตั้งแบบผู้ใช้ยืนยัน
- Source commit: `aeebe9a01c96734dcd445d7da6dfb1cac99433eb`; ต้องรอ exact-head CI และทดสอบจริงบนอุปกรณ์ก่อนยืนยันผล


## 8. Current project update status — 2026-12-02

- PR #87 Player implementation is merged into main at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`; exact-head Android Build #1294 passed.
- PR #85 Neon UI implementation is merged; its exact-head Android Build #1185 passed. Real-device visual acceptance remains pending.
- Current app metadata remains versionName 0.1.7 / versionCode 8. The previously confirmed phone installation predates PR #87; a newer upgrade candidate has not been prepared or authorized.
- Keep the existing Keystore, Signing Certificate, application ID and Release workflow unchanged. Do not change version metadata, create an Official APK, publish a GitHub Release, push a tag or merge a PR without the applicable explicit approval.
- PR #88 is a documentation-only PR; its preceding head `72513aa6ef092637dda0892f1ce1748d3dd9499f` passed Android Build #1305. A later documentation commit requires fresh exact-head CI.
- The LGPL corresponding-source/relinking and codec-patent review remains an open public-distribution gate; it is not a reason to change the existing Release workflow without a separate approved specification.


## 9. Owner standing authorization — “prepare app for download/update” — 2 December 2026

When the owner gives an instruction such as **“เตรียมแอปให้พร้อมดาวน์โหลด/อัปเดต”** or **“ทำแอปเวอร์ชันล่าสุดให้พร้อมดาวน์โหลด”**, treat it as explicit approval for all normal and necessary work directly related to delivering a verified latest-version update candidate. This is not merely permission to start planning. Do not pause to request approval for each related step.

Included work:
- Read and update project docs, trackers and handoff records.
- Inspect the current source, app version, signing and release configuration.
- Implement directly necessary fixes and version alignment within the existing architecture.
- Create branches/PRs, run CI, review diffs and merge directly related PRs after required checks pass.
- Build the signed APK with the original Keystore and certificate, verify its package identity/version/signature/checksum, and prepare a usable download artifact/link.
- Carry out update-acceptance preparation and record physical-device results after the owner installs the candidate over the existing app.

Protected boundaries:
- Never replace/regenerate the original Android Keystore or Signing Certificate; preserve certificate SHA-256 and `applicationId`.
- Keep the established Release workflow structure and publication conditions unless a specific directly necessary change is documented and approved by this standing instruction. Do not make unrelated workflow redesigns.
- Never expose signing secrets, uninstall the existing app, or clear app data.
- CI, signing, legal/source-distribution, security and device checks remain mandatory. Authorization does not mean a failed gate may be bypassed.
- A GitHub Actions signed artifact is suitable for manual download/update testing but is not an Official GitHub Release and is not discoverable by the current in-app updater, which checks the latest published GitHub Release and `rain-update.json`.
- Official public release is only performed when all documented legal/source-distribution gates are satisfied and the existing tag-triggered release path is used. Never bypass an open legal or compliance gate to make a release appear available.
- Keep GitHub development status and physical-device acceptance as separate workstreams. Do not start unrelated feature work until the requested update has been delivered and reviewed.

This standing authorization supersedes older blanket wording that would require separate approval for every ordinary step in a download/update preparation task. It does not authorize unrelated feature work or changing the protected signing identity.

### 9.1 Current 0.1.8 preparation — 2 December 2026

- PR #89 is merged at `22d0193dd00747a05a598d8a4d5aeb258882613f`.
- Candidate: versionName `0.1.8`, versionCode `9`, applicationId `com.rain.browser`.
- PR #89 changed only app version metadata and matching version literals in the existing signed-release workflow.
- Android Build #1312 / run `46743211791` and Signed Release Verification / run `46743211735` were in progress at documentation time. Their outcomes must be checked live before claiming success.
- Deliverable is a signed workflow artifact after the original certificate and app identity/version checks pass. Artifact-only distribution supports manual installation; it does not activate the in-app updater because the updater reads the latest published GitHub Release metadata.
- Physical-device test must update over the installed app without uninstalling or clearing data. Record installed version before and after.


## 10. พักงาน Auto Update และใช้การดาวน์โหลด APK ด้วยตนเอง — 2 ธันวาคม 2026

คำสั่งล่าสุดของเจ้าของโครงการให้ **พักงาน Auto Update ไว้ก่อน** ข้อความในเอกสารส่วนก่อนหน้าที่ระบุให้พัฒนาต่อ เปิดใช้งาน หรือทดสอบ Auto Update ในรอบนี้ ให้ถือเป็นประวัติการตัดสินใจก่อนหน้าและถูกแทนที่ด้วยข้อกำหนดนี้

- ระงับงานพัฒนา ปรับปรุง และทดสอบฟีเจอร์ Auto Update ไว้ก่อน จนกว่าเจ้าของโครงการจะสั่งให้กลับมาดำเนินการ
- งานเตรียม RAIN 0.1.8 รอบนี้ให้เน้น **APK ที่ดาวน์โหลดและติดตั้งด้วยตนเอง** เท่านั้น
- ห้ามเพิ่มงานเชื่อมต่อ GitHub Latest Release, `rain-update.json`, การแจ้งเตือนอัปเดต หรือการดาวน์โหลด/ติดตั้งอัตโนมัติเข้ามาในขอบเขตการส่งมอบครั้งนี้
- คำว่า “พัก Auto Update” หมายถึงพักงานพัฒนา/ทดสอบ ไม่ใช่คำสั่งให้เปลี่ยน Feature Flag, Launcher Activity, runtime behavior หรือแก้/ลบ implementation ที่มีอยู่ การเปลี่ยนพฤติกรรมในแอปต้องมีสเปกและคำสั่งแยกต่างหาก
- การเตรียม APK ด้วยตนเองยังต้องใช้ Android Keystore และ Signing Certificate เดิม ตรวจ applicationId, versionName, versionCode, SHA-256 และความเข้ากันได้กับแอปเดิมให้ครบ
- การติดตั้งทดสอบต้องติดตั้งทับแอปเดิม ห้ามถอนการติดตั้งและห้ามล้างข้อมูล
- การพัก Auto Update ไม่ได้ยกเลิกข้อกำหนด CI, signature verification, source/license review หรือข้อจำกัดการเผยแพร่สาธารณะ

**สถานะเป้าหมายปัจจุบัน:** RAIN Browser 0.1.8 (versionCode 9) เป็น APK สำหรับดาวน์โหลดและติดตั้งด้วยตนเอง เมื่อ Signed Release Verification และการตรวจสอบไฟล์จริงผ่านครบถ้วน


## 11. สถานะเตรียมอัปเดตหลัง PR #93 — 4 ธันวาคม 2026

- เจ้าของยืนยันว่าโทรศัพท์ติดตั้ง RAIN Browser 0.1.8 / versionCode 9 อยู่แล้ว
- PR #93 Merge เข้า `main` ที่ `f9491d79df3d462db8becd4bef59e9aa2004ca57` แล้ว
- Android Build #1419 และ Signed Release Verification #34 ผ่านบน Merge Commit เดียวกัน โดย Signed Release workflow ตรวจ certificate SHA-256 ที่กำหนด, applicationId และ version metadata สำเร็จ
- Signed artifact ดังกล่าวยังเป็น 0.1.8 / code 9 จึงไม่ใช่การอัปเดตที่สูงกว่าแอปบนโทรศัพท์ และห้ามใช้เป็น Candidate อัปเดตครั้งถัดไป
- งาน pre-update audit ข้อ 1–5 เสร็จแล้ว โดย Android Build #1432 ผ่านบน PR #95 head ก่อน version bump; เจ้าของสั่งเตรียมแอปให้อัปเดต จึงเริ่มเตรียม Candidate 0.1.9 / code 10 ตาม standing authorization ในข้อ 9
- ยังคงใช้ APK ที่ดาวน์โหลดและติดตั้งด้วยตนเอง; Auto Update development/testing remains paused. ห้ามเปลี่ยน Feature Flag, Launcher Activity หรือ updater runtime behavior
- ก่อนติดตั้งต้องเปรียบเทียบ Signing Certificate SHA-256 ของแอปที่ติดตั้งจริงกับ fingerprint ที่ workflow คาดหวัง ห้ามถอนการติดตั้งหรือล้างข้อมูล
- ไม่ได้เผยแพร่ Official APK/GitHub Release; ขั้นตอนเตรียม Release assets และ Publish ถูก Skip ใน workflow
- เงื่อนไข LGPL corresponding-source/relinking, same-location source offer, notice/terms และ codec-patent ยังคงเป็น public-distribution gate แยกต่างหาก


### 11.1 Candidate version/signing process conflict — resolved by owner approval, 4 ธันวาคม 2026

- `.github/workflows/android-release.yml` ยังคงล็อก `EXPECTED_VERSION_CODE=9`, `EXPECTED_VERSION_NAME=0.1.8` และชื่อ APK/Release เป็น 0.1.8
- หากเปลี่ยน Gradle เป็น 0.1.9 / code 10 โดยไม่แก้ workflow เดิม ขั้น Signed Release Verification จะ Fail; แต่การแก้ workflow เดิมขัดกับกฎที่ห้ามเปลี่ยน Release workflow
- เจ้าของอนุมัติให้แก้เฉพาะ version-specific literals ใน workflow เดิม โดยคง Keystore/Certificate, applicationId, triggers, jobs, signing checks, artifact flow และ publication conditions เดิม
- เนื่องจาก workflow เดิมทำงานบน Push เข้า `main` และตรวจค่ารุ่นแบบ Hardcode การเซ็นผ่าน Termux หรือเพิ่ม workflow แยกไม่ทำให้ workflow เดิมผ่านหลัง Merge version bump ได้
- ได้ปรับเฉพาะค่า expected version, ชื่อ APK asset และ Release title/notes ใน `android-release.yml` บน PR #95 แล้ว โดยคงโครงสร้าง Trigger, Jobs, Signing checks และขั้นตอนทั้งหมดเดิม
- Gradle metadata บน PR #95 ถูกเตรียมเป็น versionName `0.1.9` / versionCode `10`; ต้องผ่าน exact-head CI ก่อน Merge ตาม standing authorization ข้อ 9


### 11.2 การเตรียม Candidate 0.1.9 — 4 ธันวาคม 2026

- `app/build.gradle.kts` บน PR #95 ตั้งค่า versionName `0.1.9` / versionCode `10` แล้ว
- Release Workflow บน PR #95 ปรับเฉพาะ version-specific literals ตามที่เจ้าของอนุมัติ; ไม่เปลี่ยนโครงสร้าง workflow
- Android Build #1432 / run `47202065038` ผ่านบน PR head ก่อนเปลี่ยน Gradle; ต้องรอ CI รอบใหม่บน commit ที่รวม version bump
- หลัง Merge เข้า `main` ให้ตรวจ Signed Release Verification artifact จาก workflow เดิม โดยต้องไม่สร้าง tag และต้องไม่มีการ Publish GitHub Release
- Candidate ใช้สำหรับดาวน์โหลดและติดตั้งด้วยตนเองเท่านั้น; Auto Update ยังคงพักไว้
- ก่อนติดตั้งจริง ต้องตรวจ certificate SHA-256 ของ APK และเปรียบเทียบกับ certificate ของแอปที่ติดตั้งบนโทรศัพท์ ห้ามถอนการติดตั้งหรือล้างข้อมูล
