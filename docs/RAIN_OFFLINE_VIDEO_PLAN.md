# RAIN Offline Video — แผนและตารางความคืบหน้า (ฉบับปรับปรุง)

- **Repository:** `phukthaisongp1-collab/Rain`
- **Platform:** Android
- **สถานะ:** รวบรวมข้อกำหนดและตรวจสอบระบบเดิมแล้ว; ยังไม่อนุมัติเริ่ม implementation สำหรับรายการเปลี่ยนแปลงใหม่
- **อัปเดต:** 2026-11-30
- **แผนหลัก:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md`

> เอกสารนี้เป็นแผนปัจจุบันสำหรับ Offline Video และใช้แทนเฉพาะข้อกำหนดที่ขัดแย้งกับการตัดสินใจล่าสุด เช่น ระยะเวลาเก็บ 7 วัน ส่วนเอกสาร Phase 2 เดิมและ PR เก่ายังคงเป็นประวัติการพัฒนา ห้ามนำ branch เก่ามา merge/cherry-pick โดยไม่ตรวจสอบกับ source ปัจจุบันก่อน

## 1. เป้าหมาย

ให้ผู้ใช้เลือกดาวน์โหลดวิดีโอที่ RAIN ตรวจพบและแหล่งสื่ออนุญาต เพื่อเก็บไว้รับชม Offline โดยใช้ระบบ Player, Video Library, DownloadManager และ Storage ที่มีอยู่แล้วให้มากที่สุด ไม่สร้างระบบซ้ำ

## 2. ข้อกำหนดล่าสุดที่ตกลงกัน

1. เมื่อเริ่มเล่นวิดีโอที่ตรวจพบแหล่งสื่อและรองรับการดาวน์โหลดได้ ให้ RAIN แสดงป๊อปอัพถามว่าต้องการดาวน์โหลดหรือไม่
2. ตัวเลือกคือ **ดาวน์โหลด** และ **ไม่ดาวน์โหลด**; หากปฏิเสธ ให้เล่น Online ตามปกติและไม่เริ่มดาวน์โหลด
3. เมื่อผู้ใช้ยืนยันดาวน์โหลดแล้ว ให้เล่น Online ต่อพร้อมดาวน์โหลดจนเสร็จ โดยงานดาวน์โหลดไม่ผูกกับหน้า Player, Tab หรือ Activity
4. หากผู้ใช้ออกจากหน้าวิดีโอ สลับ Tab หรือออกจากแอปตามปกติ งานดาวน์โหลดต้องทำต่อเมื่อระบบ Android และแหล่งสื่อรองรับ
5. เมื่อดาวน์โหลดเสร็จและตรวจสอบไฟล์พร้อมเล่นแล้ว ให้เริ่มนับอายุไฟล์ **7 วัน**
6. วิดีโอที่ผู้ใช้กดถูกใจให้เก็บไว้โดยไม่ลบอัตโนมัติ จนกว่าผู้ใช้จะลบเอง
7. เพิ่ม/คงรายการ **Offline Videos** ในเมนูสามขีดเดิม เพื่อเปิดคลังและจัดการวิดีโอ ไม่เพิ่มปุ่มใหม่บนหน้าแรก
8. ใช้ RAIN Video Player ตัวเดียวกันสำหรับ Online และ Offline
9. ใช้ธีม Neon Cyberpunk และรูปแบบ Popup/Dialog ร่วมกับระบบหลักของ RAIN ไม่สร้างธีมใหม่
10. เก็บไฟล์ในพื้นที่จัดเก็บเฉพาะของแอป ไม่เผยแพร่ไปยัง Downloads หรือ Gallery และไม่เปิดไฟล์ผ่านเครื่องเล่นภายนอก
11. ใช้ `FLAG_SECURE` กับหน้าจอเล่นวิดีโอของ RAIN เพื่อลดการจับภาพ/บันทึกหน้าจอ โดยต้องไม่อ้างว่าเป็นการป้องกันการคัดลอกได้สมบูรณ์
12. ยังไม่เพิ่มระบบเข้ารหัสไฟล์หรือสร้าง encryption key ในขอบเขตนี้

## 3. ผลตรวจสอบระบบเดิม (หลักฐานจาก source ปัจจุบัน)

| ส่วน | สิ่งที่มีอยู่แล้ว | สถานะต่อแผนล่าสุด |
|---|---|---|
| Player Online/Offline | `RainPlayerView` เป็น Player component ร่วม; `VideoPlayerActivity` ใช้เล่นไฟล์ Offline; Online player ถูกสร้างจาก MainActivity | มีอยู่แล้ว — ห้ามสร้าง Player ซ้ำ |
| Popup ขอดาวน์โหลด | MainActivity แสดงคำถามเมื่อเริ่มเล่นแหล่ง MP4/WebM ที่ตรวจสอบได้ และมี prompt สำหรับ HLS candidate | มีอยู่แล้วบางส่วน — ต้องตรวจนโยบายการแสดงซ้ำ |
| การยืนยันสิทธิ์ | หลังเลือกดาวน์โหลด มีขั้นตอนยืนยันสิทธิ์/ตรวจสอบ source ก่อนเริ่ม transfer | คงไว้ตามขอบเขตความปลอดภัยเดิม จนกว่าจะมีการอนุมัติเปลี่ยน |
| Direct MP4/WebM | ใช้ `VideoDownloadCoordinator` และ Android `DownloadManager` พร้อม source validation และพื้นที่จัดเก็บเฉพาะแอป; source ปัจจุบันจำกัดขนาดสูงสุด 4 GB | มีอยู่แล้ว — ต้องยืนยันว่าเพดาน 4 GB นี้สอดคล้องกับข้อกำหนดก่อนปรับ; ห้ามสมมติว่าไม่จำกัดขนาด |
| HLS | มี `HlsDownloadService` และ `HlsSegmentDownloader`; มี recovery path ใน MainActivity | มีอยู่แล้วสำหรับรูปแบบที่รองรับ; ห้ามเหมารวมว่า HLS ทุกแบบใช้ได้ |
| Offline Library | มี `VideoLibraryActivity`, `VideoRepository`, สถานะ transfer และการเล่นไฟล์ READY | มีอยู่แล้ว — ปรับต่อจากของเดิม |
| เมนูคลังวิดีโอ | มีรายการเมนูเดิมชื่อ “รายการดาวน์โหลดวิดีโอ” | มีอยู่แล้ว — ปรับชื่อ/ข้อความให้ตรงกับ Offline Videos และภาษาไทย |
| Retention | ปัจจุบัน `VideoRepository.VIDEO_RETENTION_MILLIS` ตั้งไว้ 30 วัน; Like ตั้ง `expiresAt=null`; Unlike เริ่มนับใหม่ | ต้องเปลี่ยนจาก 30 เป็น 7 วันตามข้อกำหนดล่าสุด |
| Storage | ปัจจุบันใช้ app-specific `Movies/RAIN` ไม่ใช่ public Downloads/Gallery | สอดคล้องกับแนวทางพื้นที่เฉพาะแอป; ต้องตรวจเส้นทางและการลบเมื่อถอนการติดตั้ง |
| ป้องกันภาพหน้าจอ | `VideoPlayerActivity` ปัจจุบันตั้ง `FLAG_KEEP_SCREEN_ON` แต่ยังไม่พบ `FLAG_SECURE` | ยังไม่สมบูรณ์ — ต้องเพิ่มและตรวจสอบ |
| ธีม Neon | งาน restyle Video Library/Player อยู่ใน PR #71; PR ยังไม่ Merge | ใช้ implementation เดิมใน PR #71; ห้ามสร้างธีมซ้ำ |

### หลักฐาน GitHub ที่ตรวจสอบ

- PR #48 ถูก Merge เข้า `main`: รวม Player component สำหรับ Online/Offline และ prompt ดาวน์โหลดเมื่อเริ่มเล่นแหล่งสื่อที่รองรับ
- PR #65 ถูก Merge เข้า `main`: ปรับปรุง track/subtitle controls โดยคง shared Player engine เดิม
- PR #71 ยังเป็น Draft: Neon UI ครอบคลุม Video Library และ Video Player controls; Android Build #702 ผ่านบน head `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`
- PR #73 ยังเป็น Draft: Search Homepage; Android Build #722 ผ่านบน head `d3d9caf3d796aec26758abf2f2d724688589c73e`
- PR #31, #39, #40, #43 และ #44 เป็นงานเก่าที่ยังไม่ Merge; PR #45 ถูก Merge เข้า branch Phase 2 ไม่ใช่หลักฐานว่า branch นั้นถูกรวมเข้า `main`
- ห้ามใช้สถานะของ PR/branch เก่าแทนการตรวจสอบ source ปัจจุบัน และห้าม merge PR ใดโดยไม่มีอนุมัติ CEO

## 4. ตารางความคืบหน้า Offline Video

| Task ID | งาน | สถานะ | หมายเหตุ/หลักฐาน |
|---|---|---|---|
| OV-01 | ตรวจสอบ Player, Popup, Download, Library และ Storage ที่มีอยู่ | เสร็จ — Source Audit | ตรวจ MainActivity, RainPlayerView, VideoPlayerActivity, VideoLibraryActivity, VideoRepository, VideoDownloadCoordinator และ HlsDownloadService |
| OV-02 | Popup ถามก่อนดาวน์โหลดเมื่อเริ่มเล่น | มีอยู่แล้วบางส่วน | ปัจจุบันมี prompt สำหรับแหล่งที่รองรับ และใช้ `promptedMediaUrls` กัน prompt ซ้ำใน session; ต้องยืนยันว่าจะถามซ้ำหลังผู้ใช้เลือก “ไม่ดาวน์โหลด” หรือไม่ |
| OV-03 | ดาวน์โหลดต่อเบื้องหลังหลังออกจากหน้า Player | มี implementation เดิม | Direct ใช้ DownloadManager; HLS ใช้ Foreground Service; ยังต้องตรวจ lifecycle/recovery และข้อจำกัด Android ใน automated/device acceptance |
| OV-04 | เปลี่ยน Retention จาก 30 วันเป็น 7 วัน | ยังไม่เริ่ม | เป็นการเปลี่ยนจากค่าปัจจุบันใน VideoRepository; ต้องแก้ policy, tests และ cleanup ให้ใช้ค่าเดียวกัน |
| OV-05 | Like/Unlike และการลบอัตโนมัติ | มี Like exemption เดิม; ต้องปรับ/ยืนยัน | Like ปัจจุบันยกเว้น auto-delete; Unlike ปัจจุบันเริ่มนับใหม่ 30 วัน ต้องยืนยันว่าจะเปลี่ยนเป็น 7 วันหลัง Unlike ด้วยหรือไม่ |
| OV-06 | Offline Videos entry ในเมนูสามขีด | มี entry เดิม | ปรับ label/ข้อความให้ตรงกับ “Offline Videos” และคงการเปิด VideoLibraryActivity เดิม |
| OV-07 | ใช้ Player เดียวสำหรับ Online/Offline | เสร็จแล้วใน main | PR #48 รวม shared RAIN Player; ห้ามสร้าง Player ตัวที่สอง |
| OV-08 | ใช้ Neon Theme/Popup เดียวกับ RAIN | implementation อยู่ใน PR #71 | รอขั้นตอน PR ตามการอนุมัติ; ห้ามทำ theme/dialog system ซ้ำ |
| OV-09 | ป้องกันภาพหน้าจอด้วย FLAG_SECURE | ยังไม่เริ่ม | เพิ่มเฉพาะขอบเขตหน้าจอเล่นวิดีโอ RAIN และทดสอบผลข้างเคียง |
| OV-10 | ตรวจ storage/private playback และไม่เปิดผ่าน external player | มีพื้นฐานเดิม; ต้องตรวจเพิ่ม | ใช้ app-specific Movies/RAIN; ต้องยืนยันว่าไม่มี public share/export path และถอนติดตั้งแล้วไฟล์ถูกลบ |
| OV-11 | Automated tests, lint, build และ CI หลังเปลี่ยนแปลง | ยังไม่เริ่มสำหรับงานเปลี่ยนแปลงใหม่ | ทำหลังได้รับอนุมัติ implementation และตรวจ dependency |
| OV-12 | Physical-device acceptance | ยังไม่เริ่ม | ทำหลังติดตั้งแอปอัปเดตที่ได้รับอนุมัติเท่านั้น; ไม่ใช้ emulator/CI แทนผลจริง |

**สถานะรวม:** Source audit ของระบบเดิมเสร็จแล้ว 1/1; งานเปลี่ยนแปลงใหม่ยังไม่เริ่มและยังไม่อนุมัติ implementation; Physical-device acceptance ยังไม่เริ่ม

## 5. ข้อจำกัดและความปลอดภัย

- รองรับเฉพาะ source/format ที่ตรวจสอบได้และเว็บไซต์อนุญาตให้ดาวน์โหลด; การเล่นได้ไม่ได้แปลว่าดาวน์โหลดได้
- ไม่ bypass/decrypt DRM, Widevine/PlayReady, paywall, authentication, token, Cloudflare หรือข้อจำกัดของเว็บไซต์
- Direct validator ปัจจุบันรองรับ MP4/WebM ที่เข้าถึงได้โดยตรงและมีเพดานขนาด 4 GB; HLS ใช้เส้นทางเฉพาะที่มีอยู่และยังมีข้อจำกัดตาม playlist/encryption/codec; ไม่อ้างว่ารองรับ DASH หรือทุกเว็บไซต์
- ไม่ส่ง WebView cookies, Authorization headers หรือ credential ข้ามไปยัง media downloader
- Android อาจหยุดงานเมื่อผู้ใช้ Force Stop, ระบบจำกัด background/battery, OEM จัดการ process, เครือข่ายขาด หรือ URL/token หมดอายุ; ห้ามรับประกันว่าจะทำงานต่อได้ทุกสถานการณ์
- `FLAG_SECURE` ช่วยลด screenshot/screen recording ผ่าน Android API แต่ไม่ป้องกันกล้องภายนอกหรือทุกวิธีการคัดลอก
- ห้ามเปลี่ยน Android Keystore, Signing Certificate, application ID หรือ Release workflow เพื่อทำฟีเจอร์นี้
- ห้าม merge PR, สร้าง/เผยแพร่ Official APK หรือ GitHub Release โดยไม่มีอนุมัติ CEO

## 6. คำถามที่ต้องปิดก่อนเริ่มเขียนโค้ด

1. เมื่อผู้ใช้เลือก “ไม่ดาวน์โหลด” สำหรับ source เดิม ต้องถามอีกครั้งเมื่อเริ่มเล่น source เดิมรอบถัดไปหรือไม่? ปัจจุบันระบบกัน prompt ซ้ำต่อ URL ใน session
2. เมื่อผู้ใช้กด Unlike วิดีโอที่เคย Like ให้เริ่มนับ 7 วันใหม่จากเวลาที่ Unlike ใช่หรือไม่? ปัจจุบันเริ่มนับใหม่จาก Unlike แต่ใช้ค่า 30 วัน
3. ต้องการให้ข้อความเมนูแสดงเป็น “Offline Videos” ทุกภาษา หรือแปลเป็น “วิดีโอออฟไลน์” เมื่อเลือกภาษาไทย?
4. เพดานดาวน์โหลด 4 GB ที่มีอยู่ใน source ปัจจุบันยอมรับได้หรือไม่? ก่อนหน้านี้ระบุว่าไม่ต้องการจำกัด 30 นาที/1 GB แต่ยังไม่ได้กำหนดเพดานขนาดสูงสุดใหม่

ห้ามเดาคำตอบหรือเริ่ม implementation ในข้อที่ยังไม่ชัดเจน

## 7. ลำดับงานเมื่อได้รับอนุมัติ implementation

1. ปิดคำถามใน Section 6 และอนุมัติ Technical Specification ฉบับสุดท้าย
2. ตรวจ source/branch/PR/CI ล่าสุดอีกครั้ง; เลือก branch ที่ต่อยอดจาก source ปัจจุบัน ไม่ยก branch Phase 2 เก่ามาทับ
3. ปรับ retention เป็น 7 วันและ tests; ปรับ prompt ตามนโยบายที่อนุมัติ; เพิ่ม FLAG_SECURE; ปรับ label/menu และใช้ Neon UI ที่มีอยู่
4. ตรวจ DownloadManager/HLS background lifecycle, recovery, cancellation, network loss และ failure handling โดยไม่เปลี่ยน generic file/APK download flow
5. รัน unit tests, lint, build, instrumentation และ CI บน integrated candidate
6. เตรียม update candidate ตามกติกา Keystore/Signing/Release เดิม โดยต้องได้รับอนุมัติแยกสำหรับ Official APK/Release
7. อัปเดตแอปบนโทรศัพท์จริงก่อนเริ่ม Phase 6 acceptance
8. บันทึกผลทดสอบจริง แก้ defect และ retest ตาม checklist

**ขอบเขตปัจจุบัน:** เอกสารนี้บันทึกสถานะและแนวทางเท่านั้น ไม่ได้อนุมัติให้เริ่ม implementation ของ OV-04 ถึง OV-12
