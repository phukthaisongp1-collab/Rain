# RAIN — เอกสารโครงการฉบับหลัก

> **Document status — current:** สถานะเอกสารอ้างอิง ณ 26 ธันวาคม 2026; ทิศทางปัจจุบันคือ Browser-Centric Reboot ตาม `02_DECISIONS.md` §9.1. B0–B14 และสถานะเดิมเป็น historical evidence ไม่ใช่แผนเริ่มงาน Reboot.

**สถานะเอกสาร:** ฉบับหลักสำหรับใช้งานบน `main`  
**ข้อมูลอ้างอิง ณ:** 26 ธันวาคม 2026  
**Repository:** phukthaisongp1-collab/Rain  
**Application ID:** `com.rain.browser`

เอกสารชุดนี้เป็นแหล่งอ้างอิงกลางเพียงชุดเดียวของโครงการ RAIN เขียนใหม่จากข้อมูลเดิมที่ตรวจสอบแล้ว โดยรวมเนื้อหาซ้ำ ตัดประวัติการทำงานที่ไม่จำเป็น และเก็บข้อกำหนดที่มีผลต่อการพัฒนาไว้ครบตามขอบเขตที่ตรวจสอบได้

<escape>**กฎสำคัญ: ตั้งแต่ 22 ธันวาคม 2026 จนกว่าโครงการจะเสร็จสิ้น ให้พัฒนาและบันทึกงานบน `main` เท่านั้น**</escape> ห้ามสร้าง Branch ใหม่; งานจาก Branch/PR เดิมต้องผ่านการตรวจสอบเป็นรายรายการก่อนนำเฉพาะส่วนที่ยังจำเป็นและถูกต้องเข้ารวม `main` ดูกฎฉบับเต็มใน [02_DECISIONS.md](02_DECISIONS.md) §2.2

## Current project checkpoint — 2026-12-26

**CURRENT REBOOT STATUS: PLANNING.** Owner has selected Browser-Centric Reboot with selective recovery. The Reboot Architecture/Work Plan has not yet been prepared or approved; therefore no new implementation phase is active under the Reboot. Existing Engine/source work is preserved for inventory and audit.

**Historical checkpoint — PRE-REBOOT:** The following B0–B14 phase statuses describe the previous architecture only; they are retained as audit evidence and must be reconciled against the Browser-Centric Reboot before any new work resumes. **They are not the current reboot roadmap.** The previous checkpoint stated: **RAIN Browser development is ACTIVE.** B0–B2 remain completed; B3–B7 have phase-validation closeouts recorded in [09_STATUS.md](09_STATUS.md) §§32, 37 and 43. B6 SINGTO Production Rendering and B7 Browser Host/Navigation/Network are CLOSED within their declared scopes; their separate physical-device and INSEE License/Provenance gates remain open as documented. **B8 Browser Product UI & Controls is IN PROGRESS / NOT ACCEPTED**: the Browser UI, navigation/session persistence, menus, history/bookmarks, settings, site-permission controls and accessibility implementation are present on `main`, but the latest Android Build run #2714 on source SHA `d949306f42fc92daf15c6ce53a889c9b510d3b0a` failed 4 of 14 Android instrumentation cases. The current audit records the failing cases and targeted UI-state correction in [09_STATUS.md](09_STATUS.md) §44; no B8 PASS is claimed until the consolidated validation cycle succeeds. B9–B14 remain future phases in the old plan and are NOT STARTED. The old Reverse Engineering method and phase matrix in [04_BROWSER.md](04_BROWSER.md) §25 are retained as historical reference, not as the Reboot work plan. Apply the Owner-approved validation cadence in [02_DECISIONS.md](02_DECISIONS.md) §8.4 and [10_QUALITY.md](10_QUALITY.md) §20; Emulator validation remains mandatory and physical-device validation remains mandatory at Final Integrated Acceptance.

## ข้อบังคับก่อนเริ่มงาน — ทุกผู้รับช่วงงาน

ก่อนเริ่มงานใหม่ รับช่วงจากผู้อื่น หรือกลับมาทำงานหลังเว้นช่วง ผู้รับช่วงทุกคนต้อง:

1. ตรวจสอบ `main` และอ่านเอกสาร canonical ทั้ง 11 ไฟล์ (Master Index 1 ไฟล์และเอกสารเจ้าของเรื่อง 10 ไฟล์) ตามลำดับด้านล่างให้ครบ ไม่อ่านเฉพาะไฟล์ของงานที่ได้รับ
2. ทำความเข้าใจ Product Goal, Owner Decisions, Browser-centric architecture and subsystem boundaries, Roadmap, Security, Release constraints, Quality Gates และสถานะ/จุด resume ล่าสุด
3. ตรวจชื่อไฟล์ package identity และ inventory/ขอบเขตโดยรวมของ archive ทั้งสองตาม [04_BROWSER.md §4](04_BROWSER.md); การอ่านโค้ดเชิงลึกให้เลือกเฉพาะ archive หลักของ subsystem ที่รับผิดชอบ
4. เมื่อวิเคราะห์ปัญหาหรือออกแบบ/แก้ไขส่วนใด ให้ตรวจ archive หลักตาม ownership ของ subsystem ใน [04_BROWSER.md §4](04_BROWSER.md): Firefox สำหรับ Browser/Engine/Web Platform และ RAIN-Research สำหรับ Video/Media Detection, Downloader และ Player; ตรวจอีก archive เฉพาะเมื่อมีคำถาม cross-module/platform ที่เกี่ยวข้องโดยตรง พร้อมบันทึกเหตุผลและข้อจำกัด
5. ตรวจสอบผลการศึกษาเทียบกับเอกสารและสถาปัตยกรรม RAIN ปัจจุบัน ห้ามนำแนวทางหรือโค้ดจากแอปตัวอย่างมาใช้โดยอัตโนมัติ

แอปอ้างอิงคือ `Firefox-Research-Full.zip` (แพ็กเกจ `org.mozilla.firefox`) และ `RAIN-Research-Full.zip` (แพ็กเกจ `videoplayer.videodownloader.downloader`) ตาม inventory ใน [04_BROWSER.md §14](04_BROWSER.md) และหลักฐานใน [09_STATUS.md](09_STATUS.md) ชุด ZIP เหล่านี้เป็น archive สำหรับ static research/decompiled inspection ไม่ใช่ original Kotlin/Gradle source projects; ต้องระบุข้อจำกัดนี้ทุกครั้งที่รายงาน และห้ามอ้างว่ามีหลักฐานต้นฉบับหรือ runtime behavior ที่ไม่ได้ตรวจจริง

หากเข้าถึง archive/code ไม่ได้, checksum/provenance ไม่ตรง, หรือข้อมูลไม่พอ ให้หยุดเฉพาะงานที่ต้องพึ่งข้อมูลนั้น ระบุ `BLOCKED / NOT VERIFIED` และแจ้ง Owner ห้ามเดาชื่อไฟล์หรือวิธีทำงานแทนการตรวจสอบ

## ตำแหน่งไฟล์แอปอ้างอิง

ไฟล์อ้างอิงทั้งสองอยู่ใน ChatGPT Library ที่โฟลเดอร์ราก ค้นหาด้วยชื่อไฟล์ตรงตัว:
- `Firefox-Research-Full.zip`
- `RAIN-Research-Full.zip`

ดูตำแหน่ง, ขนาดไฟล์, วิธีค้นหา และข้อควรระวังได้ที่ [04_BROWSER.md §4.1](04_BROWSER.md) ห้ามสับสน Library item path กับพื้นที่ Download ใน Termux

## เปิดอ่านตามลำดับ

1. [ภาพรวมโครงการและขอบเขตผลิตภัณฑ์](01_PROJECT.md)
2. [คำตัดสิน Owner และข้อกำหนดห้ามเปลี่ยน](02_DECISIONS.md)
3. [Browser Engine — INSEE / SINGTO](04_BROWSER.md)
4. [Downloader](05_DOWNLOADER.md)
5. [Player และ Offline](06_PLAYER_OFFLINE.md)
6. [Homepage และ UI/UX](07_UI_UX.md)
7. [Release, Update และ Security](08_RELEASE_SECURITY.md)
8. [สถานะงานปัจจุบัน](09_STATUS.md)
9. [การทดสอบ เกณฑ์ตรวจรับ และหลักฐาน](10_QUALITY.md)
10. [Media Extractor — แผนงานโมดูลในอนาคต](11_MEDIA_EXTRACTOR.md)

## วิธีอ่านเอกสาร

- `01_PROJECT.md` อธิบายเป้าหมายและขอบเขตผลิตภัณฑ์
- `02_DECISIONS.md` เป็น authority ของคำตัดสินและข้อห้าม รวมถึงกฎเอกสาร MAIN ONLY
- `04_BROWSER.md` ถึง `08_RELEASE_SECURITY.md` เป็นข้อกำหนดรายระบบ
- `09_STATUS.md` แสดงสถานะล่าสุดที่ตรวจสอบได้
- `10_QUALITY.md` กำหนด test gates และหลักฐานที่ต้องใช้ปิดงาน
- กฎการลดจำนวน CI Run โดยไม่ลดมาตรฐานอยู่ใน `10_QUALITY.md` §15.1; ใช้การรวมชุดงาน/Commit และการนำผลตรวจเดิมที่ยังใช้ได้กลับมาอ้างอิง โดยคง Workflow triggers และ Quality Gates เดิม
- กฎรอบการพัฒนาและทดสอบรายเฟสอยู่ใน `02_DECISIONS.md` §8.4 และ `10_QUALITY.md` §20: พัฒนาให้ครบเฟส → CI/test suites + Emulator → ปิดเฟส; ทดสอบอุปกรณ์จริงรวบยอดช่วง Final Integrated Acceptance

## กฎการเลือกข้อมูล

- เมื่อข้อมูลขัดแย้งกัน ให้คำตัดสิน Owner ล่าสุดที่ยืนยันแล้วเป็นหลัก
- เมื่อเป็น revision ของเรื่องเดียวกัน ให้ใช้ฉบับล่าสุดที่ตรวจสอบ commit/date ได้
- ฉบับร่างใหม่ยังคงเป็น DRAFT ไม่ได้กลายเป็นการอนุมัติ implementation เพียงเพราะใหม่กว่า
- ข้อมูลที่ไม่แน่ชัดต้องระบุ UNKNOWN / NOT VERIFIED ห้ามเดา
- เอกสารหลักต้องไม่ซ้ำซ้อนกัน: รายละเอียดเชิงลึกอยู่ในเอกสารเจ้าของเรื่อง และเอกสารอื่นลิงก์มาแทนการคัดลอก
- เก็บเฉพาะประวัติที่จำเป็นต่อ audit หรืออธิบายเหตุผลทางเทคนิค สำเนาซ้ำและ log รายวันไม่ใช่เอกสารหลัก
- เอกสารโครงการฉบับปัจจุบันอยู่ใน `main` เท่านั้น ห้ามใช้ branch อื่นเป็นแหล่งอ้างอิง

## การจัดระเบียบและการลบ

ชุดเอกสาร canonical ปัจจุบันประกอบด้วย 11 ไฟล์ในโฟลเดอร์นี้: Master Index 1 ไฟล์ และเอกสารเจ้าของเรื่อง 10 ไฟล์ เอกสารเก่าที่ซ้ำ, snapshots, daily logs, duplicate plans และ archive copies จำนวน 158 ไฟล์ถูกนำออกจาก Hub หลังจากย้ายสาระสำคัญแล้ว ตรวจ local links ของเอกสาร canonical ทั้ง 11 ไฟล์ ไม่พบลิงก์เสีย

ตัวเลขการตรวจ Branch 131 รายการ, diff ของ Branch prefix `docs/` 33 รายการ และ Open PR 7 รายการ เป็น snapshot จาก audit วันที่ 2026-12-12 เพื่อเก็บประวัติเท่านั้น ไม่ใช่สถานะปัจจุบัน; ให้ตรวจ GitHub และใช้ checkpoint ล่าสุดใน [09_STATUS.md](09_STATUS.md) §24 ก่อนรายงานสถานะทุกครั้ง

Branch เก่าที่ยังมี snapshot เอกสารอยู่เป็น historical refs เท่านั้น ไม่ใช่เอกสารปัจจุบัน; ห้ามใช้อ้างอิง requirement หรือคัดลอกกลับมาโดยไม่ตรวจคำตัดสินล่าสุดบน `main` ก่อน การลบ Branch ต้องตรวจ PR และ source/evidence ก่อนเสมอ

## สถานะการส่งมอบ

- เอกสาร canonical 11 ไฟล์ (Master Index + เอกสารเจ้าของเรื่อง 10 ไฟล์): จัดระเบียบและตรวจลิงก์แล้ว
- กฎ MAIN ONLY สำหรับเอกสาร และคำตัดสิน Owner เรื่องพัฒนา `main` โดยตรง: บันทึกใน Master Index และ Owner Decisions
- การอัปเดตเอกสารรอบ 22 ธันวาคม 2026 ได้รับอนุมัติให้ Commit ลง `main` โดยตรง; รายละเอียดอยู่ใน Git history และ `09_STATUS.md` §26
- B3 source/diagnostic foundation was integrated into `main` on 2026-12-22; Core contracts, Keystore, Signing and Release workflow were not changed.

- การเก็บกวาดรอบ 2026-12-12: แทนเนื้อหาเอกสารเก่า 227 ไฟล์ใน 59 branches (26 `docs/` branches และ 33 branches กลุ่มอื่น) ด้วย pointer ไปยัง Master Index บน main; รายชื่อและข้อยกเว้นอยู่ใน [09_STATUS.md](09_STATUS.md) ยังมี Branch ที่เปิด PR, mixed source/docs และ stale refs ตามข้อยกเว้นใน Status


## Current checkpoint — 2026-12-23

- **B3 Engine & Android Runtime Foundation: Phase Validation PASS / CLOSED** on source commit `e5f8a2314ed30d357a2c24066eac6ff345db49df`; see [09_STATUS.md §32](09_STATUS.md) and [04_BROWSER.md §22](04_BROWSER.md).
- **B4 Web Platform Foundation: Phase Validation PASS / CLOSED** on source/test commit `2877fe5b363edac9c91325bb0d19f207086b7baa`. Android Build Run #2172 and Signed Release Verification Run #95 passed. See [04_BROWSER.md §23](04_BROWSER.md), [09_STATUS.md §37](09_STATUS.md), and [10_QUALITY.md §20.7](10_QUALITY.md).
- **Next phase: B5 Layout & Rendering Foundation — READY TO START**, with the bounded detailed plan in [04_BROWSER.md §24](04_BROWSER.md). No B5 implementation is claimed by this checkpoint.
- Physical Native Gates N4/N6/N9 remain **OPEN / NOT RUN** and are deferred to B14 Final Integrated Acceptance. N5 (production SINGTO backend readiness) remains a separate B6 gate.
- INSEE License/Provenance remains **BLOCKED for app integration, APK packaging, binary transfer or redistribution**. JavaScript execution remains disabled while this gate is blocked.
- HLS/manifest child-resource enumeration remains DEFERRED; B11 does not implement it without separate Owner approval.
- Application ID, app version/versionCode, Keystore, Signing and Release workflow remain unchanged. No GitHub Release was published; the signed Actions artifact remains restricted.

 
## Reverse Engineering — governing development method

RAIN adopts evidence-led Reverse Engineering of the two Owner-provided reference archives as the required method for Browser and dependent product modules. This means studying observable architecture, component boundaries, data/control flow, lifecycle, error handling, security and tests, then independently designing and implementing RAIN-owned components. It does **not** mean copying decompiled source, binaries, assets, branding or dependencies.

The per-Phase B0–B14 study matrix and its acceptance mapping belong to the pre-Reboot plan and are retained as historical reference only. The current Reboot research direction is governed by `02_DECISIONS.md` §9.1; a new Reboot Architecture/Work Plan must be prepared and approved before implementation. Firefox-Research-Full.zip is the primary Browser research source; RAIN-Research-Full.zip is limited to media detection, Downloader and Player research. The required references remain `Firefox-Research-Full.zip` and `RAIN-Research-Full.zip`, each with a separate purpose: Firefox for Browser/Engine/Web Platform; RAIN-Research for video/media detection, Downloader and Player. Each Phase inspects its assigned primary archive; a secondary archive is inspected only for a directly relevant cross-module/platform question, with the reason recorded. RAIN-Research WebView/Browser host code is incidental video-workflow context, never Browser architecture evidence.

This methodology does not silently reopen completed Phases or declare existing work accepted under new criteria. A documented gap triggers an impact assessment and a proposed targeted rework/acceptance decision before implementation. Existing Owner constraints, module ownership, license/provenance gates, security rules, performance budgets and release boundaries remain unchanged.
