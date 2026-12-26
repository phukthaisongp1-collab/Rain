# RAIN Media Extractor — แผนงานและข้อกำหนดเบื้องต้น

> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1; ข้อกำหนด Core Hub & Spoke ในเอกสารเดิมเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด โดย security, license/provenance และ quality gates ยังคงมีผล


**สถานะ:** PROPOSED / ยังไม่อนุมัติเริ่ม Implementation  
**ประเภทเอกสาร:** แผนงานโมดูลในอนาคต  
**ลำดับงาน:** หลัง B3 ผ่าน Acceptance Gate และได้รับการจัดลำดับงานจาก Owner  
**ชื่อโมดูลเสนอ:** `:feature-media-extractor`  
**วันที่บันทึก:** 20 ธันวาคม 2026

## 1. วัตถุประสงค์

จัดทำโมดูลกลางสำหรับค้นหาและเตรียมข้อมูล Media Stream จากแหล่งที่รองรับ เพื่อให้ RAIN Player สามารถรับสื่อไปเล่นได้ โดยไม่ผูก Player เข้ากับเว็บไซต์หรือ Extractor รายใดรายหนึ่ง

โมดูลนี้เป็นส่วนเสริมของ RAIN ไม่ใช่ Browser Engine และไม่ใช่ Player

## 2. ขอบเขตหน้าที่

โมดูล Media Extractor มีหน้าที่ตามข้อเสนอ:

- รับคำขอวิเคราะห์ Media Source จากแหล่งที่ได้รับอนุญาต
- เลือก Extractor/Adapter ที่เหมาะสมกับแหล่งข้อมูล
- แปลงผลลัพธ์เป็นข้อมูล Media Candidate ในรูปแบบกลาง
- รายงานชนิดสื่อ รูปแบบสตรีม คุณภาพ และข้อมูล track เฉพาะที่ตรวจพบจริง
- ส่งผลลัพธ์ผ่าน Browser-owned internal interface ให้ความสามารถที่ได้รับอนุญาตนำไปใช้
- จัดการข้อผิดพลาด แหล่งข้อมูลที่หมดอายุ และรูปแบบที่ไม่รองรับอย่างชัดเจน

โมดูลนี้ **ไม่** ทำหน้าที่เล่นสื่อ, ดาวน์โหลดไฟล์, จัดเก็บ Offline, แสดง UI ของ Player หรือเป็นเจ้าของ Browser session

## 3. ความสัมพันธ์กับโมดูลอื่น

- **Browser:** เป็นเจ้าของ page/resource context และเป็นจุดประสานการเรียก Media Extractor ผ่าน interface ภายในที่จำกัดสิทธิ์
- **Browser:** อาจส่งข้อมูลอ้างอิงหน้า/Media Source ที่จำเป็นผ่าน Contract ที่กำหนดและผ่านนโยบายความปลอดภัย
- **Player:** เป็นเจ้าของ Playback Session และเลือกเริ่มเล่นจาก Candidate ที่ผ่านการตรวจสอบ
- **Downloader:** เป็นเจ้าของ Transfer Task; รับคำขอเฉพาะเมื่อแหล่งข้อมูลและการกระทำนั้นได้รับอนุญาต
- **Offline:** เป็นเจ้าของ Saved Item และ Retention Lifecycle ไม่ให้ Extractor จัดเก็บข้อมูล Offline เอง

ห้ามเรียกใช้ API ภายในของโมดูลอื่นโดยตรง และห้ามอ่านฐานข้อมูลของโมดูลอื่น

## 4. โครงสร้างภายในที่เสนอ

ชื่อและการแบ่งส่วนต่อไปนี้เป็นแนวทางเบื้องต้น ไม่ใช่การล็อกชื่อ Package/Class:

- Extractor Registry: จัดการรายการ Adapter ที่ติดตั้ง/เปิดใช้งาน
- Extractor Adapter: เชื่อมต่อกับแหล่งข้อมูลแต่ละประเภท
- Source Resolver: เลือก Adapter ตามชนิดแหล่งข้อมูล
- Media Candidate Mapper: แปลงผลลัพธ์เป็น Model กลาง
- Policy Validator: ตรวจสอบสิทธิ์ ข้อจำกัด และความปลอดภัยก่อนส่งผลลัพธ์
- Diagnostics: บันทึกเหตุผลความล้มเหลวโดยไม่บันทึกข้อมูลลับ

ควรเริ่มจาก Package แยกภายในโครงสร้าง Gradle ตามแนวทาง Modularization ของ RAIN ก่อนพิจารณาแยก Gradle Module เมื่อ Contract และขอบเขตนิ่งแล้ว

## 5. แหล่งข้อมูลและไลบรารีที่ต้องศึกษา

### 5.1 NewPipe Extractor

เป็นตัวเลือกที่ควรศึกษาสำหรับการทำ Extractor ฝั่ง JVM/Android โดยไม่ต้องพก Python Runtime แบบแนวทาง yt-dlp

ก่อนเลือกใช้ต้องตรวจสอบอย่างน้อย:

- License ของเวอร์ชันและ dependency ที่จะนำมาใช้ รวมถึงผลต่อการเผยแพร่ RAIN
- ข้อกำหนดการใช้งานของบริการต้นทางและข้อจำกัดของแต่ละเว็บไซต์
- ความเข้ากันได้กับ Android, Kotlin, Java และสถาปัตยกรรม RAIN
- ความถี่ในการเปลี่ยนแปลง API และภาระดูแลรักษา
- การจัดการ URL ชั่วคราว, อายุของ Stream URL และข้อมูล Session
- การทดสอบกับเนื้อหาที่ได้รับอนุญาตเท่านั้น

**ยังไม่มีการอนุมัติให้นำ NewPipe Extractor มาเป็น Dependency**

### 5.2 yt-dlp

เก็บไว้เป็นตัวเลือกสำหรับศึกษาเปรียบเทียบเท่านั้น ต้องประเมิน Python Runtime/ขนาดแอป, การเรียกใช้บน Android, License, การอัปเดต และต้นทุนการดูแล ก่อนตัดสินใจ

### 5.3 Adapter ของ RAIN

ควรออกแบบ Adapter Contract ให้ไม่ผูกกับไลบรารีใด เพื่อให้เปลี่ยนหรือถอด Implementation ได้โดยไม่กระทบ Browser และ Player

## 6. Security และข้อจำกัด

- ห้าม bypass DRM, Paywall, Authentication หรือ Access Control
- ห้ามดึงหรือส่งต่อสื่อที่ผู้ใช้ไม่มีสิทธิ์เข้าถึง
- ห้ามส่ง Cookie, Authorization, Token, Referer หรือ Raw Request Headers ผ่าน interface ภายในที่ได้รับอนุญาต
- ข้อมูล Session หรือ Header ที่จำเป็นตามนโยบายต้องถูกจำกัดอยู่ในขอบเขตที่ได้รับอนุญาตและไม่ถูกเขียนลง Log
- ห้ามบันทึก URL ที่มี Credential/Token ลง UI, Log, Notification หรือชื่อไฟล์
- Candidate ต้องระบุ Source Provenance และผลการตรวจสอบ
- หากพิสูจน์สิทธิ์หรือความสามารถในการเล่นไม่ได้ ให้ปฏิเสธอย่างปลอดภัย (fail closed)
- ต้องเคารพข้อกำหนดของบริการต้นทางและกฎหมายที่เกี่ยวข้อง

## 7. Contract ระหว่างโมดูล (แนวคิด)

Browser-owned internal interface ในอนาคตอาจมีข้อมูลเชิงโครงสร้าง เช่น:

- Request ID และ Source Reference
- Media Candidate ID
- Media Type และ Container/Codec เมื่อทราบแน่ชัด
- Stream Type เช่น progressive หรือ segmented เมื่อยืนยันได้
- Track/Quality metadata ที่ตรวจพบจริง
- Expiration/Refresh capability โดยไม่เปิดเผย Credential
- Extraction Status และเหตุผลเมื่อไม่สำเร็จ

รายการนี้เป็นเพียงแนวคิด ยังไม่ใช่ API Schema และห้ามเริ่มเขียน Contract จากเอกสารฉบับนี้เพียงอย่างเดียว

## 8. แผนการทดสอบและ Acceptance Gate ในอนาคต

ก่อนรับงานต้องกำหนด Test Matrix ตามแหล่งข้อมูลและชนิดสตรีม โดยอย่างน้อยควรครอบคลุม:

- Adapter selection และ unsupported source
- ผลลัพธ์ที่ไม่สมบูรณ์/ผิดรูปแบบ
- URL หมดอายุและการ Refresh ที่ได้รับอนุญาต
- DRM/protected/unauthorized source ต้องถูกปฏิเสธ
- ไม่มี Secret หลุดใน Contract, Log, Crash Report หรือ Diagnostics
- Player รับ Candidate แล้วตรวจสอบและเริ่มเล่นได้จริง
- การยกเลิกงานและการปล่อย Resource
- Regression เมื่อ Adapter ตัวหนึ่งล้มเหลวต้องไม่ทำให้ Adapter อื่นเสีย
- License/Notice review ก่อนนำ Dependency เข้าแอปหรือเผยแพร่

CI Pass เพียงอย่างเดียวไม่ถือเป็นการยอมรับการทำงานบนอุปกรณ์จริง ต้องมีหลักฐานตาม Quality Gate ของ RAIN

## 9. ลำดับงานและสิ่งที่ยังไม่อนุมัติ

1. ปิด B3 และผ่าน Acceptance Gate ตามลำดับงานปัจจุบัน
2. Owner/PM จัดลำดับและอนุมัติการเริ่มงาน Media Extractor
3. ศึกษาและเปรียบเทียบ NewPipe Extractor, yt-dlp และแนวทาง Adapter ที่ RAIN เขียนเอง
4. ตรวจ License, Notice, Terms of Service และข้อจำกัดทางเทคนิค
5. จัดทำ Detailed Spec ของ Contract, Adapter Lifecycle, Security และ Test Matrix
6. จึงเริ่ม Implementation หลังได้รับอนุมัติ Spec

**เอกสารนี้ไม่อนุมัติ** การแก้ Player, Downloader, Browser, Dependency, Release Workflow หรือการเพิ่มโค้ดใด ๆ ในทันที และไม่เปลี่ยนลำดับงาน B3/B4 ที่กำลังดำเนินอยู่

## 10. การตัดสินใจที่ยังเปิดอยู่

- ชื่อสุดท้ายของโมดูลและ Package
- แหล่งข้อมูล/เว็บไซต์ที่จะรองรับในรุ่นแรก
- การเลือกใช้ NewPipe Extractor, yt-dlp หรือ RAIN-owned adapters
- รูปแบบ Browser-owned interface และการส่ง Source Reference
- นโยบาย Refresh/Session ที่สอดคล้องกับ Security
- ขอบเขตการเชื่อมต่อกับ Player และ Downloader
- Acceptance Matrix และอุปกรณ์ทดสอบ

 
## 11. Reverse Engineering study requirement for Media Extractor

Before each Media Extractor design or implementation task, inspect the relevant media/resource observation, metadata, manifest, source validation, lifecycle and platform integration paths in both required archives. Compare Firefox media-session and playback-control interfaces separately from resource extraction; they are different capabilities and must not be conflated. Inspect RAIN-Research detection/extraction paths and record exact classes/methods, observed behavior, obfuscation/decompilation limitations and unverified cases.

Every finding must state whether it supports background observation, candidate creation, source revalidation, authorized transfer or playback control; identify origin/tab/page association and lifecycle implications; and map to the RAIN-owned Browser/Downloader contract boundaries. Use `04_BROWSER.md §25` for the phase matrix and finding template. Do not bypass DRM, authentication, paywalls or access controls, and do not copy decompiled implementation or binaries.
