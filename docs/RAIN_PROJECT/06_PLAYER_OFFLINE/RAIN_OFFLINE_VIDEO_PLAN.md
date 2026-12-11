# RAIN Offline Video — Technical Plan and Task Tracker

- **Repository:** `phukthaisongp1-collab/Rain`
- **Platform:** Android
- **Document status:** แผน Offline Video เดิมและ task OV-01–OV-19 คงประวัติเดิม; เพิ่ม scope OV-20–OV-32 สำหรับ YouTube-like shared Player, Playback Takeover และ HLS Package ตามอนุมัติ CEO 2026-12-01
- **Implementation status:** Offline MP4/WebM and HLS VOD/Live Package source work is integrated in `main` through PR #83 and PR #87. The online eight-method detection pipeline is integrated through PR #93. Android Build #1419 and Signed Release Verification #34 passed on exact main merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57`. All actual-source, package, playback, lifecycle, background/reboot/OEM and website acceptance remains pending the single higher-version physical-device update. See the current readiness report for the ordered pre-update gate.
- **Last updated:** 2026-12-04
- **Master tracker:** [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- **Working rules:** [RAIN_WORKING_RULES_AND_TRACKING.md](RAIN_WORKING_RULES_AND_TRACKING.md)
- **Physical-device acceptance:** [RAIN_PHASE_6_VERIFICATION_CHECKLIST.md](RAIN_PHASE_6_VERIFICATION_CHECKLIST.md)

> เอกสารนี้เป็นแหล่งอ้างอิงล่าสุดของ Offline Video เมื่อมีข้อกำหนดเก่าขัดแย้งกัน ให้ยึดข้อกำหนดในเอกสารนี้และการอนุมัติ CEO ล่าสุด เอกสาร/PR/branch Phase 2 เก่ายังคงเป็นประวัติ ห้ามนำมา merge หรือ cherry-pick โดยไม่ตรวจ source ปัจจุบันก่อน

---

## 1. เป้าหมายและขอบเขต

ให้ผู้ใช้เลือก **เก็บวิดีโอไว้ดูออฟไลน์ (Save Offline)** สำหรับแหล่งวิดีโอที่ผ่านเงื่อนไขปัจจุบัน โดยเริ่มเก็บระหว่างรับชม Online และให้ภารกิจเก็บข้อมูลทำงานต่อแยกจาก Player ในเบื้องหลังเท่าที่ Android และแหล่งสื่ออนุญาต

หลักการสำคัญ:

- ใช้ Player, Video Library, Repository, DownloadManager, HLS components และพื้นที่จัดเก็บเดิมที่มีอยู่แล้ว
- ไม่สร้าง Player, database, Download Manager หรือระบบจัดเก็บซ้ำ
- ไม่เปลี่ยน generic file/APK download flow
- การเล่นได้ไม่ได้หมายความว่ามีสิทธิ์ดาวน์โหลด ต้องผ่าน source validation และเงื่อนไขสิทธิ์เดิม
- ไม่เพิ่มบริการแบบเสียเงิน, API key, backend หรือ dependency ใหม่โดยไม่มีการอนุมัติแยก
- งานนี้เป็นการพัฒนา Offline Video เท่านั้น ไม่เปลี่ยน Release workflow, Keystore, Signing Certificate หรือ application ID

## 2. ข้อกำหนดที่ CEO ยืนยันแล้ว

### 2.1 การถามและเริ่ม Save Offline

1. เมื่อเริ่มเล่นวิดีโอที่ RAIN รับช่วงเล่นได้ ให้แสดง Popup ถามว่าจะ **เก็บไว้ดูออฟไลน์** หรือไม่ โดยการรับช่วงเล่นไม่ขึ้นกับการเลือกบันทึก
2. หากเลือก **Not now / ไม่บันทึกตอนนี้** ให้เล่นผ่าน RAIN Player ต่อไปตามปกติ และถามใหม่เมื่อเริ่ม playback session ใหม่ตามนโยบาย prompt เดิม
3. หากเลือก **Save Offline / เก็บไว้ดูออฟไลน์** ให้สร้างภารกิจเก็บข้อมูลทั้งแหล่งที่รองรับ แยกจาก Player และทำงานต่อในเบื้องหลัง
4. ถ้า URL เดียวกันกำลังดาวน์โหลดอยู่แล้ว ห้ามสร้างงานซ้ำ ให้แสดงสถานะและความคืบหน้าของงานเดิม
5. ถ้า URL เดียวกันมีไฟล์ที่ดาวน์โหลดเสร็จและตรวจสอบแล้ว ให้แจ้งว่ามีไฟล์อยู่แล้วและเสนอให้เปิดไฟล์เดิม เพื่อประหยัดข้อมูล
6. ถ้าไฟล์เดิมถูกลบไปแล้ว อนุญาตให้ดาวน์โหลด URL เดิมใหม่ได้
7. ถ้าพบไฟล์เดิมเสียหรือไม่สมบูรณ์ ให้แจ้งผู้ใช้และอนุญาตให้ดาวน์โหลดใหม่ โดยดาวน์โหลดลงไฟล์ชั่วคราว ตรวจสอบให้ผ่านก่อน แล้วจึงแทนที่ไฟล์เดิมอย่างปลอดภัย

### 2.2 การตรวจรายการซ้ำและชื่อไฟล์

- ตรวจรายการซ้ำจาก **Source URL เท่านั้น** ไม่ใช้ content hash เป็นเกณฑ์รวมรายการ
- URL ต่างกันถือเป็นคนละรายการ แม้เนื้อหาอาจเหมือนกัน
- การ normalize URL ทำได้เฉพาะรูปแบบที่ปลอดภัยและไม่ทำให้ resource identity เปลี่ยน ต้องเก็บ query parameters ที่จำเป็นต่อการระบุ resource ไว้ครบ ห้ามตัด token/query โดยคาดเดา
- ชื่อที่ผู้ใช้เห็นให้ใช้ชื่อวิดีโอต้นฉบับเท่านั้น ไม่แสดง internal ID หรือ source domain
- ทำความสะอาดอักขระที่ใช้เป็นชื่อไฟล์ไม่ได้ รักษานามสกุลที่จำเป็น และจัดการชื่อซ้ำด้วย metadata/internal identifier โดยไม่เพิ่มรหัสภายในในชื่อที่ผู้ใช้เห็น

### 2.3 การแจ้งเตือน

ต้องแจ้งเหตุการณ์สำคัญ ได้แก่ เริ่มดาวน์โหลด, สำเร็จ, ล้มเหลว, พบ URL ซ้ำ, พบไฟล์เดิมที่เปิดได้, พบไฟล์เสีย/ไม่สมบูรณ์, เริ่ม retry และการแทนที่ไฟล์

- ระหว่างดาวน์โหลดให้ใช้ notification เดิมอัปเดต progress ไม่สร้าง notification ใหม่ทุกเปอร์เซ็นต์
- ถ้า Android notification permission ไม่อนุญาต ให้มีสถานะ/ข้อความแจ้งใน RAIN UI เมื่อผู้ใช้กลับเข้ามา
- การแจ้งเตือนต้องไม่เปิดเผย URL, token, internal ID หรือ source domain ที่ไม่จำเป็น

### 2.4 Retry และการทำงานเบื้องหลัง

- **มติ CEO 2026-11-30 (ตัวเลือก A):** คง Android DownloadManager สำหรับ direct MP4/WebM และยอมรับการควบคุม retry ตาม Android; ไม่เปลี่ยนเป็น custom downloader เพียงเพื่อบังคับจำนวน retry
- HLS ใช้ retry ที่แอปควบคุมเอง สูงสุด 3 attempts ต่อการทำงานของ playlist/key/segment ตาม implementation และ backoff
- สำหรับ direct MP4/WebM ห้ามอ้างหรือรับประกันว่า retry สูงสุด 3 attempts เพราะ Android DownloadManager ไม่เปิด API ให้กำหนดจำนวนครั้งดังกล่าว
- ห้าม retry ถาวรเมื่อเป็นข้อผิดพลาดที่แก้ด้วยการ retry ไม่ได้ เช่น URL ไม่ถูกต้อง, source ปฏิเสธ, permission ไม่ผ่าน หรือเนื้อหาไม่รองรับ
- เมื่อ retry ครบแล้วยังไม่สำเร็จ ให้แจ้งเตือนและเปิดให้ผู้ใช้สั่ง retry เอง
- งานดาวน์โหลดควรทำต่อเมื่อผู้ใช้ออกจากหน้า Player, เปลี่ยน Tab, ปิด Activity/แอปตามปกติ หรือ swipe แอปออกจาก Recent Apps ในกรณีที่ Android อนุญาต
- ห้ามรับประกันการทำงานต่อทุกสถานการณ์ เพราะ Android, OEM, battery policy, force-stop, network และ source URL อาจหยุดงานได้
- หลัง reboot **ไม่เริ่มดาวน์โหลดต่อเอง** เมื่อผู้ใช้เปิด RAIN ให้ตรวจงานที่ค้าง/หยุดไว้ แจ้งผู้ใช้ และเสนอ Resume
- Force Stop ให้ถือว่างานหยุดตามข้อจำกัด Android; เมื่อเปิดแอปใหม่ให้ reconcile สถานะและแจ้งทางเลือกที่ทำได้

### 2.5 ขนาดไฟล์และพื้นที่จัดเก็บ

- ยกเลิกเพดานขนาดดาวน์โหลด 4 GB ที่แอปกำหนดอยู่ในปัจจุบัน
- ไม่เพิ่ม arbitrary application-level maximum size ใหม่ เว้นแต่มีข้อจำกัดทางเทคนิค/แพลตฟอร์มที่พิสูจน์ได้และได้รับอนุมัติ
- ขนาดจริงยังถูกจำกัดโดยพื้นที่ว่าง, filesystem, Android API, DownloadManager, source server และข้อจำกัดของ format
- ใช้การจัดการขนาดแบบ 64-bit/Long ตลอดเส้นทาง ห้าม overflow หรือแปลงเป็น 32-bit
- ตรวจพื้นที่ว่างก่อนเริ่ม และตรวจซ้ำระหว่างดาวน์โหลดตามช่วงที่เหมาะสม
- เมื่อพื้นที่ไม่พอ ให้ pause/หยุดอย่างปลอดภัย แจ้งพื้นที่ที่ต้องการ/พื้นที่ที่เหลือ และเก็บ partial data ที่ยัง resume/recover ได้
- ไม่ลบวิดีโอเก่าอัตโนมัติเพื่อเปิดพื้นที่ และไม่ลบไฟล์ของผู้ใช้โดยไม่มีการสั่งลบตาม policy

### 2.6 อายุไฟล์และ Like

- เริ่มนับอายุ **7 วันหลังดาวน์โหลดสำเร็จและผ่านการตรวจสอบว่าเปิดเล่นได้**
- รายการที่ผู้ใช้ Like ให้ยกเว้นการลบอัตโนมัติจนกว่าผู้ใช้จะลบเอง
- เมื่อ Unlike ให้เริ่มนับ 7 วันใหม่จากเวลาที่ Unlike
- ห้ามลบรายการที่กำลังดาวน์โหลด/กำลังตรวจสอบ และห้าม cleanup ไฟล์ที่ไม่ผ่าน path/ownership validation

### 2.7 เมนู, Player และหน้าจอ

- Player ใช้แถบความคืบหน้า 2 ชั้นตามรูปแบบเครื่องเล่นวิดีโอคลาสสิก: **สีแดง = ตำแหน่งที่เล่นไปแล้ว**, **สีเทา = ข้อมูลที่ Buffer ไว้ล่วงหน้าจริง**
- เมื่อ Pause ตำแหน่งสีแดงหยุด; สีเทายังเดินหน้าได้เมื่อแหล่งสื่อและนโยบาย Buffer ของ Player อนุญาต โดยต้องไม่สร้าง Buffer ไม่จำกัดหรือแสดงความคืบหน้าปลอม
- แถบ Buffer สีเทาไม่ใช่ความคืบหน้า Save Offline และไม่รับประกันว่าจะเก็บไว้หลังปิด Player; สถานะ Save Offline ต้องแสดงแยกจาก Buffer
- เปลี่ยนรายการเมนูเดิม “รายการดาวน์โหลดวิดีโอ” เป็น **“วิดีโอออฟไลน์”** เมื่อใช้ภาษาไทย และ **“Offline Videos”** เมื่อใช้ภาษาอังกฤษ
- ใช้เมนูสามขีดเดิมและเปิด Video Library เดิม ไม่เพิ่มปุ่มหน้าแรก
- ใช้ RAIN Player ตัวเดียวกันสำหรับ Online/Offline
- ใช้ Neon Cyberpunk theme และ Popup/Dialog system ที่มีอยู่ในงาน PR #71 ไม่สร้างธีมหรือ Popup system ใหม่
- เพิ่ม `FLAG_SECURE` ในขอบเขตหน้าจอเล่นวิดีโอ RAIN ตามที่อนุมัติ เพื่อลดการจับภาพ/บันทึกหน้าจอ โดยไม่อ้างว่าเป็นการป้องกันการคัดลอกที่สมบูรณ์

## 3. ขอบเขตความปลอดภัยและสิ่งที่ไม่รองรับ

- ดาวน์โหลดเฉพาะ source ที่เข้าถึงได้อย่างถูกต้องและมีสิทธิ์/ได้รับอนุญาตให้บันทึก
- ห้าม bypass หรือ decrypt DRM/Widevine/PlayReady, paywall, authentication, token, Cloudflare หรือข้อจำกัดการเข้าถึงของเว็บไซต์
- ห้ามใช้การมี playback URL เป็นหลักฐานว่ามีสิทธิ์ดาวน์โหลด
- ไม่ส่ง WebView cookies, Authorization headers หรือ credentials ไปยัง media downloader
- Direct download ที่มีอยู่รองรับ MP4/WebM ตาม validator ปัจจุบัน; HLS ใช้ implementation เฉพาะและมีข้อจำกัดด้าน playlist, encryption, codec และ server behavior
- ไม่อ้างว่ารองรับ DASH, DRM stream หรือทุกเว็บไซต์/ทุก HLS variant
- ไฟล์ต้องอยู่ใน app-private/app-specific managed storage ไม่เผยแพร่ใน public Downloads/Gallery และไม่ส่งต่อให้ external player
- การถอนการติดตั้งแอปทำให้ข้อมูลในพื้นที่เฉพาะแอปถูกลบตาม Android storage lifecycle
- ยังไม่เพิ่ม file encryption หรือสร้าง encryption key ใน scope นี้
- `FLAG_SECURE` ลดช่องทาง screenshot/recording ผ่าน Android API แต่ไม่ป้องกันกล้องภายนอกหรือทุกวิธีคัดลอก

## 4. Source audit — ระบบเดิมที่นำกลับมาใช้

| Component / file | สิ่งที่มีอยู่แล้วจากการตรวจ source | แนวทาง |
|---|---|---|
| `MainActivity.kt` | Online player integration, playback-start prompt, download coordination/recovery entry points | ปรับ prompt policy, duplicate routing, notifications/reconciliation เท่าที่จำเป็น |
| `RainPlayerView.kt` | Shared Player component | ใช้ต่อ ห้ามสร้าง Player ใหม่ |
| `VideoPlayerActivity.kt` | Offline playback; มี `FLAG_KEEP_SCREEN_ON`; audit ก่อนหน้าไม่พบ `FLAG_SECURE` | เพิ่ม secure flag ตาม scope |
| `VideoLibraryActivity.kt` | Video Library และการจัดการรายการ | ใช้ต่อ ปรับข้อความ/สถานะเท่าที่จำเป็น |
| `VideoRepository.kt` | Metadata, lifecycle, Like/Unlike, retention; ปัจจุบัน retention 30 วัน | เปลี่ยนเป็น 7 วันและตรวจ migration/cleanup semantics |
| `VideoDownloadCoordinator.kt` | Direct MP4/WebM transfer ผ่าน Android DownloadManager และ source validation | ปรับ dedupe, file integrity/replacement, 64-bit size และ storage checks |
| `HlsDownloadService.kt` / `HlsSegmentDownloader.kt` | HLS transfer path และ recovery behavior | ตรวจ retry, storage, cancellation และ safe recovery; ไม่ขยายไปยัง stream ที่ไม่อนุญาต |
| App-specific `Movies/RAIN` | พื้นที่จัดเก็บที่ใช้อยู่ | คงแนวทาง private managed storage และตรวจ path ownership |

### Baseline และหลักฐานประวัติ

- PR #48 ถูก merge เข้า `main`: shared RAIN Player สำหรับ Online/Offline และ playback-start download prompt
- PR #65 ถูก merge เข้า `main`: player track/subtitle improvements
- PR #71 เป็น Draft/unmerged: Neon UI รวม Video Library/Player controls; ใช้เป็น dependency ของ UI ห้ามสร้างระบบธีมซ้ำ
- PR #73 เป็น Draft/unmerged: Search Homepage; เป็นคนละ workstream
- PR #70 เป็น PR เอกสารแผนหลัก; การอัปเดตเอกสารใน branch นี้ไม่ใช่การอนุมัติ merge
- PR/branch Phase 2 เก่าเป็นหลักฐานประวัติเท่านั้น ต้องตรวจ source ปัจจุบันก่อนนำโค้ดกลับมาใช้

## 5. Technical design decisions

1. **Single source of truth:** ใช้ VideoRepository และ transfer coordinator เดิมเป็นแหล่งสถานะ ห้ามสร้าง repository หรือ database ใหม่
2. **Duplicate identity:** ใช้ source URL เป็น key ตามข้อกำหนด; normalization ต้องรักษาส่วนที่ทำให้ URL ระบุ resource ได้ครบ
3. **Safe replacement:** ดาวน์โหลดไป temporary managed path, ตรวจ HTTP/transfer completion, container/signature และ media readiness ตาม validator ที่มี ก่อนสลับไฟล์เดิม; ใช้ atomic rename/replace เมื่อ filesystem รองรับ หากไม่รองรับให้ทำ fallback ที่ไม่ทำให้ไฟล์เดิมสูญหายก่อนมีไฟล์ใหม่ที่ valid
4. **Filename:** แสดง original title ที่ผ่าน sanitization; จัดการ collision ภายใน metadata/path ไม่เติม internal ID ลงชื่อที่ผู้ใช้เห็น
5. **Retry classification:** HLS แยก transient/permanent failure และ retry transient สูงสุด 3 attempts พร้อม backoff; direct MP4/WebM คง Android DownloadManager และใช้ retry behavior ที่ Android ควบคุม โดยไม่รับประกันจำนวนครั้งสูงสุด 3; เก็บเหตุผล failure เพื่อให้ผู้ใช้สั่ง retry ได้
6. **Background execution:** ใช้ DownloadManager สำหรับ direct transfer ตามเดิม; ใช้ service/WorkManager เฉพาะจุดที่จำเป็นและเข้ากับ Android background limits สำหรับ HLS/reconciliation/cleanup โดยไม่สร้าง worker/service ซ้ำ
7. **Reboot:** ไม่ auto-resume หลัง reboot; ทำ reconciliation เมื่อเปิดแอปและแจ้งงานที่หยุด พร้อม Resume action
8. **Storage accounting:** ใช้ Long/64-bit byte counts; preflight free-space check และ periodic checks; pause safely เมื่อพื้นที่ไม่พอ; ห้าม auto-delete older media
9. **Notification behavior:** event notifications สำหรับเหตุการณ์สำคัญ; update progress notification เดิม; มี in-app status fallback เมื่อ notification permission ไม่พร้อม
10. **Retention:** READY/verified timestamp เป็นจุดเริ่ม 7 วัน; Like ไม่มี expiry; Unlike ตั้ง expiry ใหม่จาก unlike timestamp
11. **Security:** คง source validation, path containment, private storage, no external playback/export, no credentials forwarding, no DRM/access bypass
12. **UI integration:** ใช้ Neon tokens/components/dialogs ที่มีอยู่และ menu entry เดิม; localization ไทย/อังกฤษ

## 6. Task tracker

สถานะมีความหมายดังนี้:
- **Completed:** มี source/commit/test evidence ที่ตรงกับ task แล้ว
- **Existing — verify/extend:** มี implementation บางส่วน แต่ยังต้องปรับหรือยืนยันให้ตรงข้อกำหนดใหม่
- **Not started:** ยังไม่มี implementation ตามข้อกำหนดล่าสุด
- **Blocked:** ต้องรอ dependency หรือการอนุมัติ
- **Not run:** physical-device acceptance ยังไม่เริ่ม

| Task ID | ประเภท | งาน | สถานะปัจจุบัน | เกณฑ์เสร็จ |
|---|---|---|---|---|
| OV-01 | Audit | ตรวจ Player, prompt, direct/HLS download, Library, Repository และ Storage | **Completed — Source Audit** | รายการ source/component และ baseline บันทึกครบ |
| OV-02 | Prompt | ถามทุกครั้งเมื่อเริ่มเล่นใหม่หลังผู้ใช้ปฏิเสธ | **Implemented + CI verified — PR #75 / Build #755** | ปฏิเสธแล้วเล่นต่อ; เริ่มเล่นรอบถัดไปถามใหม่; ไม่มี stale session suppression |
| OV-03 | Dedupe | ตรวจ URL ซ้ำก่อนสร้างงานใหม่ | **Implemented + CI verified — PR #75 / Build #755** | Active URL แสดง progress เดิม; READY URL เสนอเปิดไฟล์เดิม; URL ต่างกันเป็นคนละรายการ |
| OV-04 | Naming | ใช้ชื่อวิดีโอต้นฉบับเป็นชื่อที่แสดง | **Implemented + CI verified — PR #75 / Build #758** | Sanitization/collision handling ปลอดภัย; ไม่มี internal ID/domain ในชื่อแสดง |
| OV-05 | Integrity | ตรวจไฟล์เสีย/ไม่สมบูรณ์และดาวน์โหลดแทนที่ | **Implemented + CI verified — PR #75 / Build #830** | ดาวน์โหลด temp; validate ก่อน replace; ไฟล์เดิมไม่หายก่อนมีไฟล์ใหม่ที่ valid; same-URL corrupt/missing/failed records reused safely |
| OV-06 | Notification | แจ้งเหตุการณ์สำคัญและ progress | **Implemented + CI verified — PR #75 / Build #830** | ครบ event list; progress update notification เดิม; in-app fallback; source URLs/domains/credentials redacted |
| OV-07 | Retry | จัดการ retry ของ direct MP4/WebM และ HLS ตามข้อจำกัดของแต่ละระบบ | **Implemented per CEO decision + CI verified — PR #75 / Build #830** | HLS: transient errors retry up to 3 attempts with backoff; permanent errors do not retry. Direct: retain Android DownloadManager behavior and allow manual retry; no app-controlled retry cap |
| OV-08 | Background | ทำงานต่อเมื่อเปลี่ยน Tab/ออกจาก Player/ปิดแอปตามปกติ/ปัดออกจาก Recent Apps เมื่อ OS อนุญาต | **Existing behavior source-reviewed; device acceptance pending** | Direct uses Android DownloadManager; HLS uses foreground service; Android/OEM restrictions and Force Stop limitations are documented; no guarantee beyond platform behavior |
| OV-09 | Reboot | หลัง reboot ไม่ auto-resume; แจ้งเมื่อเปิด RAIN | **Implemented + CI verified — PR #75 / Build #830** | Boot receiver cancels persisted active transfers; opening RAIN offers explicit Resume; Later leaves records paused |
| OV-10 | Storage | ตรวจพื้นที่ก่อนและระหว่างดาวน์โหลด; pause อย่างปลอดภัย | **Implemented + CI verified — PR #75 / Build #830** | HLS checks per chunk; direct preflight/refresh checks; `PAUSED_STORAGE` preserves retry state; no automatic deletion of older videos |
| OV-11 | Size | ยกเลิกเพดานแอป 4 GB และใช้ 64-bit size handling | **Implemented + CI verified** — PR #75 / Build #748 | ไม่มี arbitrary app cap; ไม่มี integer overflow; ตรวจ platform/source/storage limits |
| OV-12 | Retention | เปลี่ยน retention จาก 30 เป็น 7 วัน | **Implemented + CI verified** — PR #75 / Build #748 | นับจาก verified completion; cleanup และ tests ใช้ค่าเดียวกัน |
| OV-13 | Like | Like ยกเว้น auto-delete; Unlike เริ่ม 7 วันใหม่ | **Existing behavior retained + regression tests CI verified** — PR #75 / Build #748 | Like ไม่มี expiry; Unlike ใช้ timestamp ใหม่; cleanup ไม่ลบ active/liked |
| OV-14 | Menu | เปลี่ยน label ไทย/อังกฤษเป็น วิดีโอออฟไลน์ / Offline Videos | **Implemented + CI verified** — PR #75 / Build #748 | ใช้ menu entry เดิม, localized string resources และเปิด VideoLibraryActivity เดิม |
| OV-15 | Player/UI | ใช้ shared Player และ Neon UI/Popup เดิม | **Implemented + CI verified — PR #76 / Build #843** | Reuse the approved Neon dialog builder, theme resources and existing shared RainPlayerView; preserve Offline Video behavior, storage and security safeguards. Physical-device visual/player acceptance remains in Phase 6. |
| OV-16 | Privacy | เพิ่ม FLAG_SECURE ใน Offline Player | **Implemented + CI verified — PR #75 / Build #830** | Flag applies to the RAIN offline playback window; broader capture limitations remain documented |
| OV-17 | Storage privacy | ยืนยัน app-private storage, no external player/export, uninstall cleanup | **Implemented + CI verified — PR #75 / Build #830** | Offline player enforces managed-path containment; HLS service and offline player close SQLite storage handles; no public export/share; app-specific storage lifecycle documented |
| OV-18 | Automated verification | Unit tests, lint, build, instrumentation และ CI บน integrated candidate | **PR #77 source integration CI passed — Build #854; final docs-only head CI pending** | PR #75 Build #838 and PR #76 Build #843 passed on their exact heads. PR #76 diagnostic head `022976b4f0e5f254f0b603c354adf7077ef88dd7` passed all stages including 30-second stable-process smoke. Consolidated Draft PR #77 source head `d633ea4a98604d5112161a833b7a6189179fd365` passed Android Build #854 (`46425457529`) all stages. Artifact `rain-android-build` ID `15380234445` uploaded. Latest docs-only candidate head `352ce5aa04d9add1e89024014d1c8e832baa14dd` must pass its own final CI run. |
| OV-19 | Device acceptance | ทดสอบจริงหลังติดตั้งแอปอัปเดตที่ได้รับอนุมัติ | **Not run — mandatory post-update gate** | ทดสอบ flow ที่เกี่ยวข้องบนโทรศัพท์จริง บันทึก device/OS/WebView/app version/evidence/defects/retest |

### การนับความคืบหน้า

- Source audit: **1/1 completed**
- Implementation tasks: **16/17 completed and CI-verified** (OV-02–OV-07, OV-09–OV-18); **1/17 source-reviewed with physical-device acceptance pending** (OV-08). OV-19 device acceptance remains a separate mandatory post-update gate.
- Physical-device acceptance: **Not run** และไม่รวมในเปอร์เซ็นต์ GitHub development
- OV-19 จะเริ่มได้หลัง implementation และ automated verification เสร็จ และติดตั้งแอปอัปเดตที่ได้รับอนุมัติแล้วเท่านั้น
- งาน Offline Video แยก denominator จาก Chrome-like Menu 35/35 และ Search Homepage H-01 โดยเด็ดขาด

## 6.1 Implementation activity — 2026-11-30

- Draft PR [#75](https://github.com/phukthaisongp1-collab/Rain/pull/75) created from `main` on branch `feature/offline-video-storage-policy`.
- Source changes: removed the application-level 4 GB limit from direct MP4/WebM and HLS transfer accounting; retained 64-bit byte counters with overflow guards; made free-space safety-margin addition overflow-safe; changed retention to 7 days after verified completion.
- Tests added for 7-day retention after verified completion, Like/Unlike expiry behavior, and HLS progress greater than 4 GiB.
- Android Build #742 initially exposed stale regression-test references to the removed 4 GB cap and old 30-day retention; these were corrected in commit `00ded8e`. The latest current-head run, **Android Build #748** (run ID `46400247224`, commit `9b35023fb056611d2705dc8f1e01314cfcac5e23`), completed successfully: lint/debug build, unit tests, KVM acceleration, Android 16 instrumentation, and install-launch smoke all passed. OV-11–OV-14 are now **implemented and CI-verified**. This CI result does not count as physical-device acceptance and does not authorize PR merge or release.
- OV-02/OV-03 implementation added in PR #75: removed lifetime-wide per-URL prompt suppression; each new playback session checks the exact source URL first; active records display persisted status/byte progress and link to the existing library; valid READY files offer the existing offline player; missing/corrupt READY records are marked accordingly and may be downloaded again. The final direct/HLS enqueue paths repeat the lookup on the serialized storage executor to avoid creating a duplicate after the prompt.
- `VideoRepository.findByUrl` uses exact URL equality (query parameters remain significant); regression coverage confirms distinct URLs remain separate.
- Android Build #755 (`46401870966`) passed all stages on commit `7c91c8007ad4cb7739938039dcbbe11d7dde84e1`; OV-02/OV-03 are CI-verified. Android Build #758 (`46404393823`) also passed all stages on commit `b224cc80cef95fb8401ccde1b0893fed4bd20d7b`, verifying OV-04 title sanitization and regression tests.
- OV-04 implementation: display titles are sanitized, source URLs are never used as display-title fallback, and duplicate display titles remain distinct records through existing UUID-backed internal storage. The internal storage filename remains private and is not shown in the library/player/notification title.
- PR #75 current head `5a6076fd4fbda8187ad3dae0faa40df329550dfd` passed Android Build #838 (`46411923550`) all stages: Lint, Debug APK Build, Unit Tests, KVM, Android 16 Instrumentation, and Install/Launch Smoke. This includes the final 64-bit/no-4GB-cap and 7-day retention work plus the prior safe replacement, recoverable `PAUSED_STORAGE`, reboot-resume prompt, HLS retry, notification redaction, `FLAG_SECURE`, managed-path validation and SQLite lifecycle safeguards. Direct MP4/WebM retains Android DownloadManager per CEO decision.
- OV-15 Neon integration is implemented in Draft [PR #76](https://github.com/phukthaisongp1-collab/Rain/pull/76), branch `feature/offline-video-neon-integration`, diagnostic head `022976b4f0e5f254f0b603c354adf7077ef88dd7`. It ports the shared `RainAlertDialogBuilder`, Neon resources, Video Library styling and shared `RainPlayerView` styling while preserving PR #75's `PAUSED_STORAGE`, managed-path, replacement, and `FLAG_SECURE` behavior. Initial Build #839 failed the 30-second process-stability smoke; diagnostic follow-up Build #843 (`46418576742`) passed all required stages, with stable PID `4595` for 30 seconds and artifact `15378655080`. OV-15 and PR #76's integrated verification OV-18 are CI-verified; the separate consolidated 0.1.6 candidate still needs exact-head CI.
- Android Build #760 (`46404498931`) passed all stages on the documentation PR #70 branch; PR #70 remains open/unmerged.
- No application update, Official APK, Release, merge, signing, or Keystore changes were made.

## 7. Acceptance criteria สำหรับ Offline Video

- **OV-AC-01:** เมื่อเริ่มเล่นแหล่งที่ผ่านเงื่อนไข ระบบถามว่าจะดาวน์โหลดหรือไม่
- **OV-AC-02:** เมื่อปฏิเสธแล้วเริ่มเล่นวิดีโอเดิมอีกครั้ง ระบบถามใหม่
- **OV-AC-03:** URL ที่กำลังดาวน์โหลดไม่สร้าง transfer ซ้ำ และแสดง progress ของงานเดิม
- **OV-AC-04:** URL ที่ดาวน์โหลดเสร็จและ valid แล้วแจ้งให้เปิดไฟล์เดิมได้; URL ที่ไฟล์ถูกลบแล้วดาวน์โหลดใหม่ได้
- **OV-AC-05:** URL ต่างกันไม่ถูกรวมเป็นรายการเดียวเพียงเพราะ content อาจเหมือนกัน
- **OV-AC-06:** ไฟล์เสีย/ไม่สมบูรณ์แจ้งผู้ใช้และแทนที่ได้โดยไม่ทำลายไฟล์เดิมก่อนตรวจไฟล์ใหม่ผ่าน
- **OV-AC-07:** ชื่อที่แสดงใช้ชื่อวิดีโอต้นฉบับที่ sanitize แล้ว ไม่มี internal ID/domain
- **OV-AC-08:** แจ้ง start/success/failure/duplicate/corrupt/retry/replacement; progress ไม่ spam notification
- **OV-AC-09:** HLS transient failures retry สูงสุด 3 attempts พร้อม backoff และ permanent failures ไม่วน retry; direct MP4/WebM ใช้ Android DownloadManager ตามมติ CEO โดย retry count เป็น Android-controlled และไม่รับประกันเพดาน 3 attempts
- **OV-AC-10:** background behavior เป็นไปตาม Android constraints; force-stop/reboot behavior ตรงข้อกำหนด
- **OV-AC-11:** reboot ไม่ auto-resume; เมื่อเปิด RAIN แจ้งงานที่หยุดและเสนอ Resume
- **OV-AC-12:** free-space check ก่อน/ระหว่างดาวน์โหลด; insufficient space pause safely และไม่ auto-delete วิดีโอเก่า
- **OV-AC-13:** ไม่มี application-level 4 GB cap; ใช้ 64-bit size handling และจัดการ platform limits อย่างปลอดภัย
- **OV-AC-14:** retention 7 วันเริ่มหลังไฟล์ verified; Like ไม่หมดอายุ; Unlike เริ่ม 7 วันใหม่
- **OV-AC-15:** menu label ไทย/อังกฤษถูกต้องและเปิด Library เดิม
- **OV-AC-16:** ใช้ shared Player และ Neon design system เดิม; Offline Player ใช้ FLAG_SECURE
- **OV-AC-17:** ไฟล์อยู่ใน managed app-private storage; ไม่ส่งออกไป Gallery/Downloads/external player
- **OV-AC-18:** ไม่ bypass DRM, access control, authentication, token, paywall หรือ Cloudflare; ไม่ส่ง credentials ข้าม downloader
- **OV-AC-19:** automated checks ผ่านบน integrated commit; physical-device acceptance ทำหลังติดตั้ง update เท่านั้น

## 8. ลำดับดำเนินงาน

1. ใช้เอกสารนี้เป็นแหล่งข้อกำหนด Offline Video และตรวจความสอดคล้องกับ master tracker
2. เมื่อได้รับอนุมัติ implementation ให้ตรวจ branch, PR, source และ CI ล่าสุดอีกครั้ง
3. เริ่มจาก prompt/dedupe/transfer lifecycle และ storage correctness ก่อน UI text/retention/security finishing
4. ทำ retry, reboot reconciliation, notifications และ safe replacement โดย reuse components เดิม
5. ปรับ size handling, free-space guard, retention, Like/Unlike, menu label, FLAG_SECURE และ Neon integration
6. ทำ automated tests, lint, build, instrumentation และ CI บน integrated candidate
7. เตรียม update candidate ตาม signing/release policy เดิม; การสร้าง/เผยแพร่ Official APK หรือ GitHub Release ต้องได้รับอนุมัติแยก
8. ติดตั้ง update ลงแอป RAIN เดิมบนโทรศัพท์จริง
9. ทำ physical-device acceptance หลัง update เท่านั้น แก้ defects และ retest เฉพาะจุด

## 9. ข้อกำหนดด้าน GitHub และ Release

- ทำงานผ่าน branch และ PR เท่านั้น ห้ามแก้ `main` โดยตรง
- ห้าม merge PR โดยไม่มีอนุมัติ CEO
- ห้ามสร้าง/เผยแพร่ Official APK หรือ GitHub Release โดยไม่มีอนุมัติ CEO
- ห้ามเปลี่ยน Android Keystore, Signing Certificate, application ID หรือ Release workflow
- ต้องรักษาประวัติ task, commit, CI evidence, limitation และ acceptance outcome
- เอกสารนี้อนุมัติการจัดทำแผนและตารางติดตามเท่านั้น ไม่ใช่การอนุมัติให้แก้ source code หรือเผยแพร่แอป

**End of Offline Video Technical Plan**


## 8. Integrated Neon CI verification — 2026-11-30

- Draft PR #76 `feature/offline-video-neon-integration` diagnostic head: `022976b4f0e5f254f0b603c354adf7077ef88dd7`.
- Android Build #843 (`46418576742`) passed all required stages: Lint, Debug APK Build, Unit Tests on attempt 1, KVM acceleration, Android 16 Instrumentation, and Install/Launch Smoke.
- Smoke evidence: APK installed successfully; RAIN launched; process PID `4595` was detected on check 1 and remained stable for the complete 30-second observation; `SMOKE_RESULT=PASS`.
- Diagnostics/build artifact `rain-android-build` ID `15378655080` uploaded successfully.
- The preceding Build #839 smoke failure is resolved at the verification level by this successful follow-up. No app behavior was changed and no smoke assertion was weakened.
- This is automated Android 16 emulator/CI evidence only. Physical-device acceptance remains pending until the authorized app update is installed and Phase 6 is executed.
- PRs #75 and #76 were closed without merge after their implementation was consolidated into PR #77. No Official APK/GitHub Release was created; Keystore, Signing Certificate, application ID, and Release workflow remain unchanged.


## 10. Consolidated RAIN 0.1.6 candidate — 2026-11-30

- Candidate branch `integration/rain-0.1.6-candidate`, head `a4abbe0a7b245826bb7e7fd0102f05a6a8de8944`, is 241 commits ahead and 0 behind `main`.
- Source inspection confirms the candidate includes Offline Video prompt/reboot reconciliation, exact-URL deduplication, safe replacement staging, `PAUSED_STORAGE`, HLS retry/storage safeguards, 7-day retention, app-private storage, localized menu entry, shared Neon dialogs/Video Library/Player styling and `FLAG_SECURE`.
- PR #75 Build #838, PR #76 Build #843 and consolidated PR #77 Build #854 passed on their respective source heads. The latest exact-head CI gate is tracked in PR #77 and must be green before final integration closure.
- Historical preparation note: PR #76's all-buffer Logcat and ActivityManager exit-info/activity-state diagnostics are included in the candidate smoke script. The later ps fallback correction is recorded in Section 12.
- OV-08 and OV-19 remain physical-device acceptance items and must not be started until the authorized 0.1.6 update is installed on the existing RAIN app.


## 11. Consolidated 0.1.6 candidate CI — 2026-11-30

- Draft integration PR [#77](https://github.com/phukthaisongp1-collab/Rain/pull/77) is open against `main`, head `7e9392d874f8de185eaee6dde4e2644ee123d8fe`.
- Initial consolidated Android Build #848 (`46424334205`) passed all stages on source head `7e9392d874f8de185eaee6dde4e2644ee123d8fe`.
- Android Build #854 (`46425457529`) passed all stages on source head `d633ea4a98604d5112161a833b7a6189179fd365`; artifact `rain-android-build` ID `15380234445` uploaded. For subsequent candidate commits, use the latest exact-head check shown on PR #77 as the merge-readiness gate. OV-08 and OV-19 remain mandatory post-update physical-device acceptance items.
- No merge, Official APK, GitHub Release, Keystore, Signing Certificate or Release workflow changes.


## 12. Candidate CI smoke-check follow-up — 2026-11-30

- Android Build #858 (46427298896) on candidate head b82700515c4af3fb7d15d03dd556efb6d4d1ac54 passed Lint, Debug APK build, Unit Tests and Android 16 instrumentation; the final install/launch smoke check failed at its first 30-second process sample.
- The captured ActivityManager state still listed com.rain.browser/.update.UpdateGateActivity as resumed with PID 4592, while the immediate pidof sample was empty. No RAIN FATAL EXCEPTION or process-death event was found in the captured log. Do not interpret this as a confirmed app crash.
- Updated the smoke process lookup to fall back to Android process table (ps -A -o PID,NAME) when pidof temporarily returns no result. The 30-second same-PID assertion remains required. Exact-candidate CI must pass after this correction.
- Current candidate head at this documentation update: 31a0e3d33550d2eaeee33966799fd282a0782a1c. OV-08 and OV-19 remain mandatory post-update physical-device acceptance items and have not started.
- No PR merge, APK/Release publication, Keystore, Signing Certificate, application ID or Release workflow change.


## 13. Final integrated candidate CI update — 2026-11-30

- The consolidated candidate PR #77 head `d3a513872cd3b7c2377f5cd48054fda3598028fa` passed exact-head Android Build #865 (run `46429764342`). Lint, Debug APK build, Unit Tests, KVM, Android 16 Instrumentation, and Install/Launch Smoke all completed successfully. Artifact ID: `15384843101`.
- This supersedes the older note that the final candidate CI was pending for the prior candidate revision. The exact candidate CI is green on the commit above.
- Implementation accounting remains 16/17 CI-verified; OV-08 still requires the actual supported-device/source-permission acceptance defined by this plan and cannot be closed from emulator CI. OV-19 and all Phase 6 physical-device cases remain not started until the authorized 0.1.6 update is installed on the existing phone.
- No PR merge, Official APK, GitHub Release, Keystore, Signing Certificate, or Release workflow change has occurred.
- A documentation-only update to record this status requires a new exact-head CI run before final review readiness.


## 14. Latest consolidated candidate CI confirmation — 2026-11-30

- Candidate head `f7d121474c07ff0c401b7df4bbf5f1edb7e9a5a5` passed exact-head Android Build #866 (run `46432454375`).
- Lint, Debug APK build, Unit Tests, KVM validation, Android 16 instrumentation, and the 30-second install/launch process-stability smoke test all passed.
- Offline Video remains source/CI verified at 16/17; OV-08 still requires supported-device/source-permission acceptance, and OV-19 plus Phase 6 device cases remain pending until the authorized 0.1.6 update is installed.
- No PR merge, Official APK, GitHub Release, Keystore, Signing Certificate, or Release workflow change has occurred.


## 15. YouTube-like Player and Playback Takeover follow-up — 2026-12-01

The CEO approved full improvements needed to meet the RAIN Player goal. This follow-up extends the existing Offline Video architecture; it does not create a new Player or replace the existing Video Library/Repository/DownloadManager.

**Dedicated specification:** [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md)

### 15.1 Source audit findings

- `RainPlayerView.kt` is already shared by Online and Offline playback.
- `PlayerEngine` is the existing engine abstraction; `MediaPlayerEngine.kt` currently uses Android `MediaPlayer`.
- Existing controls include play/pause, timeline, double-tap ±10s, long-press 2x, vertical brightness/volume gestures, speed selection, audio/video/subtitle tracks, Fit/Crop, mute, fullscreen and PiP.
- Current Online path only takes over certain HTTP(S) sources that pass `VideoSourceValidator`, which is explicitly a public direct MP4/WebM download validator.
- HLS playlist requests are recorded for the download path but are not handed to the Online Player.
- Blob/data/MediaStream sources are not resolved; cross-origin iframe DOM is not accessible through the current main-frame bridge.
- Unsupported or invalid sources can remain in the website player. This is the primary mismatch with the CEO-approved goal for supported sources.
- Current UI is functional but requires a more polished video-first overlay layout and responsive control hierarchy.
- App dependencies currently contain no Media3/ExoPlayer module. Evaluate the existing MediaPlayer engine against the format/track requirements before selecting an engine change.

### 15.2 Approved task breakdown

| Task | Area | Scope | Status | Acceptance / evidence |
|---|---|---|---|---|
| OV-20 | Source/engine audit | Inspect RainPlayerView, PlayerEngine, MediaPlayerEngine, bridge, source validator, HLS registry, Online/Offline lifecycle and current dependencies | **Source review completed 2026-12-01** | Baseline and gaps recorded in RAIN_VIDEO_PLAYER_SPEC.md |
| OV-21 | Detection/resolution | Improve HTML5 video and safe network media detection; dynamic video elements; separate playback validation from download authorization | **Source implementation complete; exact-head CI pending** | VP-AC-01, 02, 06, 13 |
| OV-22 | Playback Takeover | Pause website video, show download choice, route both choices into the same RAIN Player, prevent duplicate/overlapping playback, restore correctly on close | **Source implementation complete; exact-head CI pending** | VP-AC-03, 04, 05 |
| OV-23 | Online formats/engine | Verify MP4/WebM and implement supported public HLS VOD/live playback/track handling behind PlayerEngine; select minimum reliable engine | **Media3 engine and supported MP4/WebM/HLS playback path implemented; exact-head CI pending** | VP-AC-06, 07, 08, 09 |
| OV-24 | Shared Player UX | Refine shared Online/Offline Player layout, overlays, controls, responsive behavior, accessibility and Neon styling; preserve current gestures and controls | **Shared Player UX implementation complete; exact-head CI pending** | VP-AC-10, 11, 12, 14 |
| OV-25 | Automated verification | Unit/instrumentation tests for detection, source resolution, handoff lifecycle, engine states and regressions; exact-head Android CI | **Regression tests added; final exact-head CI pending** | VP-AC-15, 16 |\n| OV-26 | Global format compatibility | Survey container, video/audio codec, subtitle, streaming and HDR families; classify current Media3/platform coverage, prioritize tiers, and document decoder/FFmpeg trade-offs before any expansion | **Survey and matrix documented; decoder expansion not approved** | VP-AC-20, 21 |
| OV-19 extension | Device acceptance | Add Player/takeover cases to consolidated Phase 6; run only after authorized update is installed | **Not run — mandatory post-update gate** | VP-AC-17 and Phase 6 Batch E cases |

### 15.3 Required playback flow

1. User taps Play on a website video.
2. RAIN identifies a supported source and its owning active WebView/video element.
3. Pause the website element to prevent overlapping playback.
4. Ask whether the user wants **Save Offline / เก็บไว้ดูออฟไลน์**.
5. If Save Offline is accepted, create the persistent full-source capture task using the existing Offline Video architecture; if declined, do not enqueue a task.
6. Regardless of the Save Offline choice, play the source in the existing shared RainPlayerView.
7. Hide the website element after handoff is accepted; restore it safely if RAIN Player closes or handoff fails.
8. Unsupported sources must not be reported as taken over; leave website playback recoverable.

### 15.4 Player requirements

- Keep one `RainPlayerView` and one `PlayerEngine` abstraction for Online/Offline.
- Show red played progress and gray actual buffered-ahead progress on the same timeline; Pause stops red while gray may continue within Media3/source buffer limits.
- Keep Buffer progress separate from persistent Save Offline task progress and completion state.
- Preserve all current gestures, seek, speed, tracks, Fit/Crop, mute, fullscreen, PiP, audio focus and persistence.
- Use a video-first canvas with translucent overlay controls, title/back, central play/pause/loading state, timeline/time labels, auto-hide, accessible touch targets, Thai/English localization and responsive portrait/landscape layouts.
- Expose HLS quality/audio/subtitle choices only when the engine/source actually provides those options.
- Add seek thumbnail preview only where valid preview data is safely available; otherwise retain clear time/seek feedback.
- Evaluate MediaPlayer capability first. If it cannot reliably meet supported MP4/WebM/HLS requirements, use a maintained engine behind the existing PlayerEngine boundary, recording minimum dependency/version and compatibility. Do not create a second Player component.

### 15.5 Security and scope

- Supported target: public MP4/WebM and HLS VOD when codec/playlist/encryption are supported.
- DASH/MPD, DRM/Widevine/PlayReady, protected/paywalled streams, credential-dependent sources and unsupported cross-origin iframe/blob extraction remain out of scope.
- No DRM/access-control bypass and no credential forwarding to playback or download engine.
- Playing a source does not imply permission to Save Offline; all current source validation, consent, dedupe, retry, storage and retention rules remain unchanged. A broader rights/permission workflow and enhanced user-facing authorization handling are deferred to a later version, but no existing security restriction is removed.
- Preserve WebView origin/navigation/security policies, private browsing, Saved Pages isolation, app identity, Keystore, Signing Certificate and Release workflow.

### 15.6 Acceptance criteria

See [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md) Sections 9 and 11 for VP-AC-01 through VP-AC-34. These criteria extend, but do not rewrite, the historical OV-AC-01 through OV-AC-19.

**Progress accounting:** OV-20–OV-24 source implementation is complete; OV-25 regression coverage is added and final exact-head CI is the remaining GitHub verification gate. OV-26 format survey and compatibility matrix are documented; decoder-library expansion remains a separate decision gate and is not approved. OV-19/Phase 6 physical-device acceptance remains separate and Not run until the authorized update is installed.


### 15.7 Implementation progress — PR #83

- Draft PR #83 is open on `feature/youtube-like-player-takeover-0.1.7`; source implementation is underway.
- Media3 1.11.1 is integrated behind the shared PlayerEngine; secure OkHttp playback transport reuses RAIN's existing HLS DNS/socket and URL checks without a fixed total-call timeout for streaming.
- Shared Player overlays and track/quality controls have been refined; current gestures and Offline Player reuse remain.
- Playback source resolver and HLS playback validator are implemented on the branch. HLS playback accepts live/VOD playlist forms and separate audio/subtitle renditions where Media3 supports them; Offline HLS download remains governed by the existing stricter VOD parser.
- The website bridge now reports same-document PerformanceResourceTiming media candidates for MP4/WebM/HLS. Opaque Blob sources are handed off only when exactly one safe underlying source can be identified.
- Both download-choice actions now route supported sources to RAIN Player; cancel restores the website video. Download rights confirmation and download flow remain unchanged.
- Unit tests were added for HLS playback validation and source resolution boundaries. Android Build runs #920 and #932–#937 were cancelled/superseded by branch updates; #938 was pending on source commit `495a9e47c8e09476b190b713c05ec029d7942f60`. Final exact-head CI and all device tests remain unverified.
\n\n### 15.8 Global video-format compatibility survey — 2026-12-01\n\n- The CEO requested the widest practical support for video files used globally. The survey covers containers, video/audio codecs, subtitles, streaming protocols, and HDR/profile variations; the detailed matrix and tiering are in `RAIN_VIDEO_PLAYER_SPEC.md` Sections 5.1–5.5.\n- Media3 extractors, Android platform decoders, and actual device capabilities are separate layers. Container recognition alone does not prove that a particular codec/profile can be decoded.\n- Tier 1 common playback is prioritized; Tier 2 legacy/extended formats and Tier 3 specialist/professional formats are investigated based on evidence and demand. No promise of literal universal compatibility is made.\n- Media3 remains the primary engine. No FFmpeg/native decoder package or additional Media3 module is approved by this survey. Any fallback must first pass format-gap evidence, licensing/patent review, APK-size/performance/security/maintenance analysis, and explicit approval.\n- OV-26 records the research deliverable. Device-specific format acceptance is part of the later consolidated physical-device pass, after the authorized update is installed.\n

## 16. CEO clarification — complete Offline Save after the user stops watching (2026-12-01)

This is the latest approved product requirement for the combined Player + Offline Video workstream. It clarifies that Offline Save must not stop merely because the user watched only part of a video.

### 16.1 Product requirement

- The target is maximum practical Playback Takeover into RAIN Player and, after the user accepts **เก็บไว้ดูออฟไลน์ (Save Offline)**, preservation of the complete video for later offline viewing.
- Save Offline is a persistent background task separate from the Player, WebView, tab, and Activity lifecycle.
- Closing Player, closing the tab, navigating to another page, or leaving RAIN normally must not cancel an accepted task.
- The task aims to continue until the complete finite source is acquired and validated. Android, network, storage, source availability, and legitimate-access constraints still apply.
- Keep the explicit user consent/confirmation flow. Declining Save Offline must not prevent supported Playback Takeover.
- User-facing copy should say Save Offline / เก็บไว้ดูออฟไลน์. Android DownloadManager remains acceptable as an internal MP4/WebM transport; do not frame the feature as a generic file downloader.

### 16.2 Full-source capture rules

| Source | Required behavior after Save Offline is accepted | Known engineering gap |
|---|---|---|
| MP4 / WebM | Acquire the complete source independently of the current playback position, even if the user watched only a few seconds | Verify independent task persistence, source expiry, HTTP range/resume and complete-file validation while retaining Android DownloadManager |
| HLS VOD media playlist | Acquire every required segment and finalize a complete playable offline item | Verify restart/recovery, segment completeness and finalization |
| HLS Master playlist | Resolve a supported rendition and required alternate audio/subtitle renditions, then acquire the complete finite media playlists | Existing Offline parser is stricter and currently accepts a single Media Playlist; master/rendition parity remains open |
| HLS Live | Capture segments available from accepted capture start until user stop or stream end, then finalize the captured window | Live capture/finalization is not the same as finite VOD; no pre-capture history can be promised |
| Blob / MediaStream / opaque source | Save only if a legitimate, safe, complete underlying source can be resolved | Do not infer an accessible source from a Blob URL or ambiguous resource candidates |
| DRM / protected / access-controlled | Do not decrypt, bypass or extract protected content | Explicitly unsupported for Offline Save |

The Player's playback buffer/cache is not by itself a complete offline copy. A partially watched source must be fetched/assembled to completion through an authorized source path. Reuse cached bytes only when source identity, completeness, integrity and authorization are proven.

### 16.3 Background lifecycle and recovery

- Reuse existing VideoRepository, VideoDownloadCoordinator, Android DownloadManager, HlsDownloadService and HlsSegmentDownloader; do not create a second repository/database/transfer manager.
- Direct MP4/WebM work must continue independently through Android DownloadManager after Player/Activity/WebView closure.
- HLS work must use an Android-appropriate persistent background execution path based on the existing service/coordinator. Audit whether foreground-service declarations/types, notification behavior, process-death recovery and Android 16 restrictions are correctly implemented before claiming completion.
- Persist/reconcile source identity, task state, progress, completed segments/bytes, rendition/track selection, retry state and validation status using existing storage architecture.
- Ordinary process/Activity/Player/tab lifecycle changes are not user cancellation. Explicit cancellation remains a separate user action.
- Preserve current post-reboot policy: do not silently auto-resume after reboot; on next RAIN launch, show pending work and offer explicit Resume.
- Force Stop, OEM battery optimization, network loss, expired URLs, source permission changes and storage exhaustion can still prevent completion. Report the actual state and recover partial work safely when possible; do not guarantee background execution in OS-forbidden conditions.
- Keep existing direct-download Android-controlled retry policy and HLS retry policy (up to 3 attempts as already specified). Keep 64-bit sizes, storage checks, no arbitrary 4 GB cap, no auto-delete, retention, Like/Unlike, app-private storage and FLAG_SECURE.

### 16.4 Required state model

For every source, record separate outcomes:
1. Playback Takeover: safely resolved and playing through RAIN Player.
2. Save Offline: user consent recorded and full-source/live-window capture task running or completed.
3. Offline verification: content completeness/integrity validated and opened successfully in the shared Offline Player.

Do not mark a video Offline-ready while only partially captured. If RAIN can play a source but cannot legitimately or technically save it, playback may continue, but the Offline limitation must be explicit and tracked as an incomplete playback/offline parity case.

### 16.5 New task breakdown

| Task | Area | Scope | Status | Acceptance |
|---|---|---|---|---|
| OV-27 | Persistent Save Offline lifecycle | Decouple accepted save tasks from Player/WebView/Activity/tab lifecycle; reconcile state after process death; preserve post-reboot explicit Resume | **Foreground HLS service, persisted task state, process recovery and explicit Resume paths implemented; integrated/device acceptance pending** | VP-AC-22, 26, 31 |
| OV-28 | Full-source MP4/WebM and HLS VOD | Acquire full MP4/WebM source; save selected finite HLS media playlist; complete HLS Master/separate audio/subtitle rendition parity; integrity and finalization | **HLS VOD package source implementation now retains supported variants and separate audio/subtitle renditions; exact-head CI and integrated/device acceptance pending** | VP-AC-23, 24, 25, 28, 49, 52 |
| OV-29 | HLS Live capture | Capture available segments from accepted start to stop/end and finalize an offline-playable window | **Live package capture, media-sequence de-duplication, resume, explicit Stop/end finalization and fail-closed gap handling implemented in source; exact-head CI and device acceptance pending** | VP-AC-27, 50, 51 |
| OV-30 | Product language and consent | Use Save Offline / เก็บไว้ดูออฟไลน์ wording while retaining explicit consent and keeping playback independent of save choice | **Implemented in player prompts, confirmations, Video Library, reboot strings and HLS notifications; Android Build #1017 passed on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`** | VP-AC-30 |
| OV-31 | Unified parity verification | Track takeover, save authorization, capture completion and Offline playback as separate acceptance outcomes | **Source-state separation and acceptance mapping implemented; integrated device parity acceptance pending** | VP-AC-28, 29 |
| OV-32 | Two-layer Player timeline and Pause buffering | Add red played progress and gray actual buffered progress; keep Buffer separate from Save Offline; allow bounded continued buffering during Pause where supported | **Implemented in PlayerEngine/Media3/RainPlayerView; unit tests added; Android Build #1017 passed on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`; device acceptance pending** | VP-AC-32, 33, 34 |

These are additions to OV-20–OV-26, not replacements. Do not mark any new task complete based only on documentation or CI.

### 16.6 Acceptance and test requirements

See [RAIN_VIDEO_PLAYER_SPEC.md](RAIN_VIDEO_PLAYER_SPEC.md) Section 11.6 for VP-AC-22 through VP-AC-37. Add corresponding real-device cases to Phase 6 Batch E, but execute them only after the authorized update is installed and its version recorded.

### 16.7 Scope and safety

- No DRM/protected-source decryption or access-control bypass; no cookies, Authorization headers or credentials forwarded to playback/capture workers.
- A playback source does not automatically prove Offline Save authorization. Existing authorization/source validation checks remain mandatory for this version; a broader rights/permission workflow is deferred to a later version.
- Keep existing architecture, private managed storage, repository, notification/retry/retention rules, app identity, Keystore, Signing Certificate and Release workflow.
- This documentation update does not authorize PR merge, Official APK creation/publication, or release workflow changes.



## 17. CEO clarification — classic two-layer timeline and Pause buffering (2026-12-01)

### 17.1 Required Player timeline

- The shared RAIN Player must show the familiar two-layer video progress bar:
  - **Red (played):** the playback position already consumed by the user.
  - **Gray (buffered):** media data actually buffered ahead and currently available to the Player.
- Both layers must be driven by real PlayerEngine/Media3 playback and buffering state. Do not estimate, fake, or substitute Offline Save task progress for buffered progress.
- When the user presses Pause, red played progress stops. The Player should continue loading ahead and allow gray progress to advance while the source, network, and configured Media3 load-control policy permit it.
- Buffering remains bounded by the configured buffer/load-control limits and source behavior. Do not attempt to hold an entire long movie in RAM or promise the gray bar will always reach the end. When the normal buffer target is reached, the source is exhausted, or the source/network cannot provide more data, gray progress stops accurately.
- The same visual semantics apply to supported progressive MP4/WebM and HLS playback, subject to the engine's actual buffered-range reporting and stream type.

### 17.2 Buffer is not persistent Offline Save

- The gray buffered region is temporary playback data; it may be discarded when Player/Activity/process is closed and must not be represented as a durable offline copy.
- Save Offline is a separate persistent task that acquires the complete finite source or the defined HLS Live capture window through the existing Offline Video components.
- Display Save Offline task state/progress separately from the red/gray playback timeline. A fully gray timeline does not mean the complete source has been saved or verified Offline.
- The user scenario “pause while on Wi-Fi, leave the app, then watch at a location without Wi-Fi” is satisfied by a completed and verified Save Offline item, not by assuming the temporary Player buffer survives app closure.

### 17.3 Authorization scope for this version

- Retain every existing source eligibility, validation, and security restriction for the current version. Do not weaken or bypass any existing check.
- A broader source-rights/permission determination workflow and expanded user-facing authorization handling are deferred to a later version, as requested by the CEO. This is a scope deferral only; it is not permission to bypass DRM, authentication, paywalls, tokens, Cloudflare, or other access controls.

### 17.4 Acceptance criteria

- **OV-32 / VP-AC-32:** Red played and gray buffered progress are both visible and accurately reflect actual PlayerEngine state.
- **OV-32 / VP-AC-33:** On Pause, red stops while gray continues only while the source and bounded load-control policy permit; no fake/unbounded buffering.
- **OV-32 / VP-AC-34:** Buffer state and persistent Save Offline progress/readiness remain separate; full buffer alone never marks a video Offline-ready.

**Historical implementation note:** This reflected the state when Section 17 was first added. It is superseded by Section 18: OV-32 is implemented in PlayerEngine/Media3/RainPlayerView, with unit tests and Android Build #1017 passing on exact head `8055eb5e78474e4213e710ec022cd6ada41445b3`; physical-device acceptance remains pending.


## 18. Integrated RAIN Player implementation update — 2026-12-01

The CEO authorized the combined Player + Offline Save work to be handled as one integrated delivery. Source changes below are committed to PR #83's working branch; this section does not claim all parity tasks are complete.

### 18.1 Implemented source changes on the current branch

- Shared Player exposes actual buffered position from Media3 and renders the classic two-layer timeline: red played progress and gray buffered-ahead progress.
- Media3 LoadControl is bounded to a 120-second maximum ahead-buffer and respects its track-based byte target. Pause may continue loading until the time target, memory target, or source/network limit; high-bitrate media may stop earlier to protect memory.
- Timeline math is clamped and overflow-safe, with unit tests for progress separation, clamping, unknown duration, and large values.
- HLS playback follows at most five safe redirects; each destination is checked for URL policy, HTTPS downgrade, DNS, and connected socket safety.
- Native takeover no longer uses page-wide PerformanceResourceTiming candidates to guess a Blob source. Only exact supported media URLs are eligible; unresolved Blob/opaque sources remain on the website player.
- Save Offline wording has been applied to player prompts, confirmations, Video Library labels/status, reboot-resume strings, and HLS foreground notifications. Generic browser file downloads remain unchanged.
- HLS playback may support Master playlists and separate tracks through Media3, but Offline Save currently uses a selected finite media playlist. Master playlists with separate audio/subtitle renditions and HLS Live capture remain unsupported for Offline Save and must be shown as parity limitations.

### 18.2 Background and complete-source behavior audit

- Direct MP4/WebM uses Android DownloadManager to acquire the complete source independently of the Player position and continues independently of the Activity/WebView lifecycle under Android's own execution policy.
- HLS VOD uses the existing foreground HLS service and segment downloader, separate from the Player lifecycle. Process-death/reboot behavior remains subject to the existing explicit-resume policy and platform restrictions.
- A completed item is only marked READY after file/container/media inspection, checksum calculation, and managed-file promotion. The shared Offline Player checks the managed path and saved record before opening.
- This does **not** establish a guarantee against Force Stop, OEM battery restrictions, network/source loss, expired URLs, Android foreground-service limits, or storage exhaustion.

### 18.3 Remaining work before GitHub development can be declared complete

1. Exact-head Android CI for all latest code and documentation commits.
2. Source review of the integrated branch and correction of any CI/runtime findings.
3. Close the supported Offline Save parity gap for HLS separate audio/subtitle renditions or retain an explicit, user-visible limitation and scope decision.
4. Design/implement HLS Live capture and finalization if it remains in the approved 0.1.7 acceptance scope; it is not implemented by this update.
5. Add/complete automated tests for background recovery and supported-source parity where testable without a physical device.
6. Update all task statuses only against actual source and CI evidence.

### 18.4 Historical acceptance boundary snapshot — superseded by Section 31

- OV-32 is implemented in source and Android Build #1017 passed on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`; physical-device acceptance remains pending until Phase 6 after an authorized update install.
- Historical status at the time of this snapshot: OV-27/OV-28 were partially supported and OV-29 was not implemented. These statements are superseded by Section 31, which records the current HLS Package source implementation and its remaining CI/device gates.
- OV-30 source copy is updated; Android Build #1017 passed on exact PR #83 head `8055eb5e78474e4213e710ec022cd6ada41445b3`.
- OV-31 remains open pending end-to-end parity evidence.
- Physical-device acceptance remains a separate workstream and must wait until the authorized 0.1.7 update is installed.
- PR #83 remains Draft/open/unmerged. No Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow, or main-branch change is authorized by this update.


### 18.5 Exact-head CI result — 2026-12-01

- PR #83 current head: `b5b12ae8cf4f5d519c87a447f583eb27d78b66ab`.
- Android Build #1008, run `46559026738`, completed with **success** on that exact SHA.
- Passed steps: Gradle wrapper validation, lint, debug APK build, unit tests (maximum two retries), KVM acceleration, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- This is CI/emulator evidence, not physical-device acceptance. The user must install an authorized 0.1.7 candidate before Phase 6 can begin.


### 18.6 Save Offline wording and direct-source security follow-up — 2026-12-01

- User-facing video-capture errors in HLS and direct MP4/WebM paths now consistently say เก็บวิดีโอไว้ดูออฟไลน์ / Save Offline. Generic browser file/APK downloads are unchanged.
- Direct MP4/WebM validation rejects signed/tokenized query parameter aliases and custom token/signature suffixes on each redirect destination; network-independent unit coverage is included.
- Android Build #1016 (run `46562496818`) passed all stages on exact PR #83 head `d8ab5410e3e08a7409cabd5eeb38a68c141576ac`: lint, debug APK build, unit tests, KVM, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- Physical-device background completion and Offline playback remain pending Phase 6 after the authorized update is installed.


### 18.7 Latest exact-head CI and Live playback audit — 2026-12-01

- Current PR #83 head at this audit: `8055eb5e78474e4213e710ec022cd6ada41445b3`.
- Android Build #1017 (run `46563631248`) passed all stages on that exact head: lint, debug APK build, unit tests, KVM, Android 16 instrumentation, install/launch smoke, and diagnostics upload.
- Additional source commits expose live state/seekability, avoid saving live/DVR positions as finite resume positions, restore website playback on inactive-tab handoff cleanup, and avoid retaining credential-bearing HLS candidate URLs.
- These commits improve Online Live playback and source handling. They do **not** implement HLS Live Offline capture.

### 18.8 Historical engineering blockers for remaining Offline parity — superseded by Section 31

**HLS Live capture (OV-29)**
- The current finite VOD parser requires `#EXT-X-ENDLIST`; a live playlist without it is rejected.
- `HlsSegmentDownloader.download()` requires a fixed complete segment list and resets its temporary manifest when the playlist fingerprint changes. A sliding live playlist therefore cannot be repeatedly passed to the current method without losing prior capture state.
- `HlsMediaRemuxer` requires a complete finite segment set and currently rejects multiple initialization maps. Live capture needs a persistent sequence-indexed segment manifest, duplicate/overlap/gap handling, safe polling, graceful user-stop distinct from Cancel, bounded capture/storage policy, and a verified finalization path.
- The current notification Cancel action cancels the transfer; it does not finalize a partial live window. Do not relabel Cancel as Stop Live until graceful finalization is implemented and tested.

**HLS alternate audio/subtitle parity (OV-28)**
- `HlsPlaylistParser` currently rejects separate AUDIO renditions in a Master playlist and does not model audio/subtitle rendition groups for Offline selection.
- The current remuxer consumes one media playlist and requires a video track; it cannot combine independently downloaded video/audio rendition playlists into a verified single offline item.
- Separate subtitles need a supported persisted sidecar/track representation and explicit wiring into the shared Offline Player. Merely downloading a subtitle playlist or showing it in Online track selection is not offline parity.
- Keep the current user-facing limitation until all required tracks are captured, verified, and played Offline. Do not mark video-only output READY when the selected Master rendition requires alternate audio/subtitles.

These are implementation gaps, not merely device-test gaps. OV-28 and OV-29 remain open; Build #1017 does not close them.


### 16.8 Ad-to-movie source transition follow-up — OV-33

- **OV-33 — Per-source playback session detection:** detect a new supported source when a website reuses the same HTMLVideoElement for a pre-roll advertisement and then the actual movie. The session key includes WebView, element identity, and exact source identity; duplicate lifecycle events for the same source must not duplicate the prompt. Source changes during asynchronous validation invalidate the stale candidate.
- **Implementation:** PR #83 updates the native bridge to observe play, playing, loadedmetadata, loadstart, emptied, and ended, re-checks the active source during the existing polling cycle, and scopes pending handoffs by a source digest. Exact-source pause validation remains the final stale-candidate guard.
- **Limit:** a site that reuses an unchanged opaque Blob/MediaSource URL while replacing its internal buffered content does not expose a provable new source identity to this bridge. Do not guess or claim that every such ad-to-movie transition is detectable.
- **Acceptance:** VP-AC-38 and Phase 6 Batch E50. Automated CI and physical-device acceptance are still required; the source change alone does not mark OV-33 complete.


## 28. CEO-approved fullscreen-only Player flow and simplified controls — 2026-12-01

- Online inline video remains on the website player; inline play events no longer trigger takeover or Save Offline prompts.
- Native website fullscreen entry starts a 5-second timer. Exiting fullscreen before the timer expires cancels the pending prompt.
- After 5 seconds, one modal Save Offline prompt appears while website playback continues. It cannot be dismissed by timeout, Back, or outside tap; it stays until Accept/Decline.
- Source changes while the prompt is visible update the active source for the eventual choice but do not close or stack another dialog.
- Accept starts the existing Save Offline path and attempts RAIN Player takeover. Decline attempts takeover without saving. All fullscreen videos use the same path; no ad/content classification.
- Offline compact and fullscreen playback use the existing shared RAIN Player.
- Player controls are simplified; speed, tracks, Fit/Crop, mute, and PiP are grouped under More.
- Preserve all existing source validation, downloader eligibility, and security restrictions.
- This is a specification/implementation refinement only. HLS Live Offline capture and alternate audio/subtitle Offline parity remain open.


## 29. Historical PR #83 exact-head verification snapshot — 2026-12-01 (superseded by Section 31)

- Latest source head: `cc2acfe04a0c52aecea7c77f6498d51362043f18` on `feature/youtube-like-player-takeover-0.1.7`.
- Android Build #1034 (run `46593455166`) passed on that exact SHA, including lint, Debug APK, unit tests, KVM, Android 16 instrumentation, install/launch smoke and diagnostics upload.
- The fullscreen-first five-second persistent prompt, latest-source choice, Accept/Decline behavior and simplified shared Player controls are implemented on this head. The stale Fit/Crop button reference found by Build #1033 was removed and the exact-head build passed.
- OV-21–OV-25 and OV-27/OV-28 finite-source work still require final integrated source/acceptance review; CI success alone does not close playback/save parity.
- At this historical snapshot, OV-29 HLS Live Offline capture and OV-28 separate HLS audio/subtitle parity were not implemented. Section 31 supersedes this status with the current source implementation and verification gates.
- Physical-device acceptance remains Not run. Run Phase 6 only after an authorized 0.1.7 update is installed over the existing RAIN app and its version/build is recorded.
- PR #83 remains Draft/open/unmerged. No PR merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow or direct `main` change is authorized by this update.


## 30. CEO-approved HLS Offline Package architecture — 2026-12-01

The CEO approved a hybrid storage model for the remaining Offline HLS work:

- MP4/WebM remain single managed media files and continue using the existing direct-download path.
- HLS VOD is stored as a managed HLS package: a local master/media playlist plus verified media segments, initialization maps, and supported alternate audio/subtitle rendition assets.
- HLS Live capture uses the same package format. Capture begins only after explicit user acceptance, follows the live playlist window from that point forward, de-duplicates media sequence/discontinuity identities, and finalizes a finite local playlist on explicit Stop or a valid stream end. No pre-capture history is claimed.
- Offline playback continues through the existing shared RAIN Player / Media3 HLS playback path. No second Player, repository/database, or transfer manager is permitted.
- Package readiness requires every referenced local asset to exist, pass managed-path and integrity checks, and the packaged playlist to open in the shared Player. Partial packages are never READY.
- Cancellation, network loss, process death, storage exhaustion, source expiry, unsupported LL-HLS, DRM, authentication, tokenized/private resources, and unsafe redirects must fail safely or remain recoverable; never bypass website access controls or forward WebView credentials.
- Existing retention, Like/Unlike, exact source URL identity, explicit post-reboot Resume, and private managed storage rules remain in force. Package deletion must be path-validated and atomic at the metadata/state boundary.

Implementation is authorized on PR #83. This decision records architecture approval only; implementation, automated verification, integrated acceptance review, and physical-device acceptance remain separate gates.


## 31. HLS Package source review and implementation follow-up — 2026-12-01

This section supersedes the older OV-28/OV-29 statements in Sections 16.5, 18.4, 18.8 and 29 that described HLS Master audio/subtitle parity and Live capture as not implemented. Those entries remain historical records of the state before the CEO-approved HLS Package implementation.

### Current source implementation

- MP4/WebM remain single-file downloads through the existing Android DownloadManager path.
- HLS VOD now builds a managed package with all parsed supported video variants and supported AUDIO/SUBTITLES renditions, local rendition playlists, verified segments and initialization maps.
- HLS Live capture starts after explicit consent, records per-rendition source fingerprints and sequence baselines, de-duplicates overlapping media windows, reconstructs committed segments for recovery, and finalizes on the notification action **หยุดและบันทึก** or a valid stream end.
- Missing sequence windows, sequence regression/overflow, source-rendition changes during recovery, unsupported playlist features and incomplete rendition sets fail closed; they are not marked READY.
- Package asset copies, local playlists and capture-state files use same-directory temporary files and rename-based replacement so an interrupted write does not first delete the previous committed file.
- HLS parser and package validator reject malformed/empty master playlists, dangling rendition groups, invalid AUDIO/SUBTITLES attributes, missing subtitle playlist URIs, nested master renditions, unfinished media playlists, missing local assets and unsafe/network references.
- HLS package readiness uses a two-stage state transition: after structural validation, `VideoRepository.markPackagePendingPlaybackValidation` stores `PENDING_PLAYER_VALIDATION`; the item is opened through the existing `VideoPlayerActivity` / shared `RainPlayerView`; Media3 `STATE_READY` triggers `VideoRepository.markReadyPackage`, which revalidates managed path, package size and SHA-256 before setting READY. Playback prepare failure marks the pending package corrupted, never READY. `markReadyPackage` remains the only HLS package READY transition. `VideoLibraryActivity` validates/deletes package directories and applies the existing 7-day/Like retention rules. Legacy single-file HLS MP4 entries remain supported.
- Existing DNS/socket/redirect checks, token/private/authenticated-source restrictions, no-WebView-credential-forwarding rule, DRM/SAMPLE-AES restrictions, exact source identity and explicit post-reboot Resume behavior remain in force.

### Review and verification status

- Critical-path source review covered `HlsPackageDownloader`, `HlsPlaylistParser`, `HlsPackageValidator`, `HlsDownloadService`, `VideoRepository`, `VideoLibraryActivity`, `VideoPlayerActivity`, `HlsHttpClient`, `HlsPlaylistFetcher`, and the shared Media3 playback path.
- Review findings were fixed on PR #83: malformed single-media HLS master serialization; validator acceptance of malformed/empty/nested playlists and dangling groups; blank in-band AUDIO URI handling; rendition source association; live recovery source fingerprinting; unsafe sequence regression/overflow; and non-atomic replacement of committed capture state, playlists and assets.
- Added regression coverage for malformed HLS master playlists, missing/dangling rendition groups, invalid rendition attributes, nested/unfinished rendition playlists and invalid subtitle URI cases.
- Source and documentation are synchronized on the current PR #83 branch. The latest exact-head Android Build must be green on the latest PR commit; check PR #83 for live status. Build #1069 on an older head is historical evidence only.
- CI success will establish lint/build/unit/emulator evidence only. HLS-P01–P05, HLS-L01–L08 and the applicable Phase 6 A–F physical-device cases remain Not run until the authorized 0.1.7 update is installed and its version/build recorded.
- PR #83 remains Draft/open/unmerged. No merge, Official APK/Release, Keystore, Signing Certificate, application ID, Release workflow or direct `main` change is authorized.


### Shared-player READY validation gate — 2026-12-01

- The earlier implementation note that READY occurred before shared-player open validation is superseded by the current PR #83 source.
- A completed HLS package is first stored as `PENDING_PLAYER_VALIDATION`; it is not counted as READY, liked, or subject to the 7-day retention clock yet.
- Opening the pending entry uses the one existing shared Player. `RainPlayerView` reports successful preparation only after Media3 reaches `STATE_READY`; `VideoPlayerActivity` then calls `VideoRepository.markReadyPackage` on its persistence worker.
- The repository revalidates that the package remains inside managed storage and that its complete playlist graph, byte size and SHA-256 still match the committed record. Only then does it set READY and begin the normal retention period.
- A shared-player preparation error marks the pending package corrupted and leaves it unavailable as a READY offline video. No parallel/second Player or engine is created.
- Unit coverage confirms direct READY promotion from the transfer state is rejected and the pending-validation state is required. Device-level successful open and offline track behavior remain in Phase 6 and are not claimed from unit tests.

## 32. HLS Live recovery and package graph hardening — 2026-12-01

This update supersedes any earlier wording that implied recovery could skip missing local segment files.

- Live recovery now requires a valid local playlist header and media-sequence baseline. Each recovered segment filename must encode exactly the next expected sequence number, and the corresponding non-empty file must exist inside the managed package.
- Every referenced initialization map must exist and pass managed-path validation. Missing segments, gaps, out-of-order sequence values, missing maps, malformed baselines, malformed playlists and entries after ENDLIST fail closed; they are never silently omitted during reconstruction.
- A committed local rendition playlist cannot be resumed when its saved capture baseline is missing or corrupt. The implementation does not guess a new recovery point over previously committed data.
- HLS package graph validation now rejects unreferenced files. The local master playlist must reach every rendition playlist; each rendition playlist must reach its segments/maps. The only permitted non-playlist metadata exception is `capture.properties`.
- Added unit regression coverage for missing physical segment files, sequence gaps/order, missing initialization maps, trailing ENDLIST entries and unreferenced package assets.
- Source review commit before this documentation synchronization: `6d632b5e3930fde86505478f601fb7a0a244a67f`. Android Build #1123 (run `46623137885`) was queued on that source head. Build #1102's compile failure from `java.lang.Long.SIZE` was corrected to `java.lang.Long.BYTES`; exact-head CI must pass after the final documentation synchronization before GitHub development is closed.
- The shared-player READY gate remains mandatory: structural validation stores `PENDING_PLAYER_VALIDATION`; only successful preparation through the existing shared RAIN Player followed by repository path/size/SHA-256 revalidation can set READY.
- Physical-device Phase 6 A–F and HLS-P01–P11/HLS-L01–L10 remain Not run until the authorized 0.1.7 update is installed and its version/build recorded. PR #83 remains Draft/open/unmerged; no merge or Official APK/Release is authorized.


### Exact-head CI correction — 2026-12-01

- Build #1123 failed at Kotlin compilation: the Live recovery baseline check referenced `existingPlaylist` outside its scope.
- Corrected in commit `be728e758714d222fe13b9954ea7ff4e2ef9251a` by defining the current rendition's local playlist path inside the polling loop.
- Build #1129 (run `46623953842`) was queued on the corrected source head. Final documentation synchronization must also pass exact-head CI before GitHub development is closed.


## 33. Persisted Live capture mode across source end — 2026-12-01

- HLS Live capture intent is persisted as `mode=live` in the managed `capture.properties` file before Live package preparation/download proceeds.
- On service recovery, `HlsDownloadService` checks the persisted Live marker before reclassifying the current source. If the original Live stream has ended and its playlists now contain ENDLIST, RAIN resumes the original Live capture path rather than switching to a VOD download that could include pre-consent history.
- The marker is atomically written and treated as part of the package integrity graph. A conflicting/corrupt capture mode fails closed; RAIN does not switch an existing Live task to VOD or vice versa.
- Regression coverage verifies the persisted mode survives service-style reconstruction and rejects a mode change.
- Latest source head before this documentation update: `50cf1feb3d30ade5fd8589f3b9a2a8bd2cc5c8bc`. Android Build #1140 (run `46625474649`) is running on that head; a final exact-head build is required after documentation synchronization.
- GitHub implementation remains separate from HLS-L01–L11 and Phase 6 physical-device acceptance, which remain Not run until the authorized 0.1.7 update is installed.

## 34. PR #83 final handoff synchronization — 2026-12-01

- The fullscreen Save Offline prompt timer now follows the active source session: no timer starts until a valid source and element identity are available; a different source before prompt display cancels and restarts the full five-second interval; source changes after dialog display retain the same persistent dialog and update the source used by the final choice.
- Source fix: MainActivity.kt commit 7439d04766f5ce0ceb30558e494abba1fb622151. Phase 6 E63 and Player VP-AC-54 cover this behavior.
- The 0.1.7 development candidate metadata is versionName 0.1.7 / versionCode 8 in app/build.gradle.kts (commit 25cd01578d27ad5a267adb44a899bd7419165822). README configuration was synchronized in commit b3329ad3bbbf49388342abad9a4947febc346185.
- The latest exact-head Android Build is run #1159 (run ID 46627812512) on the synchronized PR #83 candidate; it is in progress at the time of this update. Do not mark OV-21–OV-25 or OV-27–OV-33 CI-verified until all required workflow stages pass on the final exact head.
- OV-08 and OV-19 remain physical-device acceptance tasks. OV-31 end-to-end parity, HLS-P01–P11/HLS-L01–L11, and Phase 6 A–F remain Not run until an authorized 0.1.7 update is installed over the existing app and its installed version/build is recorded.
- PR #83 remains Draft/open/unmerged. No PR merge, Official APK/GitHub Release, Keystore, Signing Certificate, application ID or Release workflow change is authorized.

## 35. Offline Player Activity resume lifecycle — exact-head CI passed — 2026-12-01

- VideoPlayerActivity now defers offline Player startup until the Activity is resumed. If asynchronous package/file validation completes before onResume, the validated start request is retained once and consumed on resume. If the Activity is destroyed first, the pending start is discarded. No Player start is performed from a destroyed Activity.
- The change is isolated to Activity lifecycle coordination and retains the existing shared RainPlayerView, Media3 engine, persistence worker, package integrity checks, and HLS PENDING_PLAYER_VALIDATION → READY transition.
- Source commit and exact candidate head: 5c832ef43bb9144d8371fe7f85ed0816a48e713b.
- Android Build #1161 (run 46628478957) passed on this exact head after rerunning the transient Maven Central HTTP 429 failure. Successful latest-attempt job 142578135728 completed lint/debug build, unit tests, KVM, Android 16 instrumentation and install/launch smoke successfully.
- The previous Build #1159/#1160 cancellation and Build #1161 first-attempt dependency-resolution failure are historical and are superseded by this successful exact-head result.
- GitHub source implementation and automated verification for this lifecycle change are complete. Add/execute the physical-device case only after the authorized 0.1.7 update is installed: open an offline asset while validation is still pending; verify exactly one Player start after resume; separately leave/destroy before validation completes and verify no delayed Player start occurs.
- HLS-P01–P12, HLS-L01–L11, Phase 6 and visual/device acceptance remain Not run until the installed candidate version/build is recorded.
- PR #83 remains Draft/open/unmerged. No Official APK/GitHub Release, merge, signing identity, application ID or Release workflow change is authorized.

## 36. Offline Video GitHub implementation closeout — 2026-12-01

This section supersedes older task-table entries above that say exact-head CI is pending for the integrated PR #83 candidate. Historical statuses remain as records of earlier implementation stages.

| Task | Current GitHub development status | Remaining physical-device acceptance |
|---|---|---|
| OV-20 | Source/engine audit complete | None beyond consolidated acceptance |
| OV-21 | Detection, source resolution and exact-source checks implemented | Cross-site compatibility |
| OV-22 | Fullscreen prompt, Accept/Decline and shared Player takeover implemented | Takeover/restore behavior |
| OV-23 | Media3 MP4/WebM/HLS playback path implemented | Codec/source/device compatibility |
| OV-24 | Shared Player UX, Neon controls and responsive source implementation complete | Visual/accessibility review |
| OV-25 | Regression tests included; Android Build #1161 passed on exact reviewed source head | No outstanding GitHub CI task on that source head |
| OV-26 | Format/codec support survey documented; decoder expansion not approved | No expansion authorized |
| OV-27 | Persistent task lifecycle, foreground HLS service, recovery and explicit Resume implemented | Background/reboot/OEM behavior |
| OV-28 | Full-source MP4/WebM and supported HLS VOD package/rendition implementation complete | Actual source, rendition and offline playback |
| OV-29 | Consent-based HLS Live package capture, sequence-safe recovery and Stop/end finalization implemented | Live capture/recovery device scenarios |
| OV-30 | Save Offline wording and consent behavior implemented | UI/device wording review |
| OV-31 | Source-state separation and acceptance mapping implemented | Unified Online/Offline end-to-end parity remains a Phase 6 acceptance item |
| OV-32 | Red played / gray buffered timeline and bounded Pause buffering implemented with regression coverage | Real-device buffer behavior |
| OV-33 | Per-source handoff identity and source replacement observation implemented | Real-device ad-to-content transition cases |
| VP-AC-54 / E63 | Five-second timer is source-session scoped and restarts for a changed source before prompt display | Real-device timing/source-change case |
| VP-AC-55 / E64 | Offline Player start is deferred until Activity resume and discarded on destroy | Real-device lifecycle case |

**GitHub implementation and automated verification:** complete for the approved PR #83 0.1.7 scope on source head 5c832ef43bb9144d8371fe7f85ed0816a48e713b. Android Build #1161 (run 46628478957), latest successful job 142578135728, passed lint, debug APK build, unit tests, KVM, Android 16 instrumentation and install/launch smoke.

**Physical-device acceptance:** OV-08, OV-19, OV-31 end-to-end parity, VP-AC-17 onward, HLS-P01–P12, HLS-L01–L11 and Phase 6 remain Not run until the authorized 0.1.7 update is installed over the existing app and the installed version/build are recorded. CI success is not a substitute for those tests.

PR #83 remains Draft/open/unmerged. No merge, Official APK/GitHub Release, signing identity, application ID or Release workflow change is authorized.


## 25. Online fullscreen takeover reliability correction — 2026-12-01 21:32 ICT

**Owner-approved behavior correction**

- Website inline/small video continues using the website player.
- Entering native WebView fullscreen immediately attempts takeover by the existing shared RAIN Player; the previous five-second Save Offline prompt is removed from the playback path.
- The source-notification and fullscreen event order are both handled: use the latest source snapshot when fullscreen begins, and also attempt takeover if a source notification arrives after fullscreen has begun.
- Save Offline is now a separate explicit action. Fullscreen playback takeover does not create a download or HLS package.
- Keep exact-source validation, pause confirmation, pending-handoff de-duplication, and website fallback. Unsupported sources must remain recoverable in the website player.
- Offline playback continues through the same shared RainPlayerView / PlayerEngine / Media3 path.

**Implementation status at 2026-12-01 21:32 ICT**

- Source change implemented on branch `fix/player-fullscreen-handoff-0.1.8`, starting from main `aa004b5d5d65d7d9bce4b90864b99dea88cefc0a`.
- MainActivity now attempts takeover directly from both the fullscreen callback and a later active-source notification; the five-second prompt/timer code has been removed.
- Player specification updated with VP-AC-56–VP-AC-62.
- Exact-head CI and PR review are pending. No merge or Official APK/Release is authorized by this implementation.
- Physical-device acceptance remains separate and must verify both source-event orderings, supported/unsupported sources, playback continuity and return-to-page behavior.


## 26. Shared RAIN Player broad format compatibility — 2026-12-01

The CEO approved a broad compatibility plan using the existing Media3 engine plus the Media3 FFmpeg audio decoder extension (Option B). This is specification/investigation only; no decoder implementation or binary is authorized by this section.

- Keep the shared `RainPlayerView` / `PlayerEngine` / `Media3PlayerEngine` path for Online and Offline playback.
- The official Media3 FFmpeg extension is an audio renderer only; it does not provide universal video decoding or every container demuxer.
- Platform decoders remain preferred. Additional extractors, decoder extensions, subtitle paths and streaming modules must be assessed individually.
- Use lawful redistributable, public-domain or self-generated samples and record container/codec/profile/subtitle/encryption/device evidence before marking a format Verified.
- Complete LGPL/GPL/nonfree, source/relinking/notice and codec patent review before packaging FFmpeg binaries.
- Preserve Offline authorization, managed storage validation, HLS safeguards, DRM/authentication/paywall/token restrictions and website fallback.
- See Section 23 of `docs/RAIN_VIDEO_PLAYER_SPEC.md` for the compatibility matrix and FC-AC-01–FC-AC-13 acceptance criteria.


## 27. Implemented broad-format support and shared-player validation — 2026-12-01

This section supersedes the Section 26 planning-only statement following the owner's explicit authorization to implement all related RAIN Player files.

- The shared Media3 engine now loads the pinned FFmpeg audio decoder extension (AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD) as a fallback renderer; platform decoders remain preferred.
- Direct-download video files move to `PENDING_PLAYER_VALIDATION` after container/MIME/size/SHA-256 checks. They become READY only after the existing shared Media3 Player reaches `STATE_READY` and the repository revalidates managed path, container, size and SHA-256.
- Local video files can be selected through Android Storage Access Framework and are played from the granted `content://` URI by the same `VideoPlayerActivity` / `RainPlayerView` / `Media3PlayerEngine`. No broad storage permission or second player is introduced.
- Container signature and MIME validation covers MP4/QuickTime/3GP-family, WebM/Matroska, AVI, FLV, MPEG-TS and MPEG-PS. ASF/WMV remain outside the verified set.
- HLS package READY gating, Offline authorization, managed storage validation, DNS/redirect checks, token restrictions and DRM/authentication/paywall protections remain unchanged.
- Third-party LGPL/Apache/MIT texts are packaged in app assets and accessible from Settings. Final LGPL relinking/source compliance and codec patent review remain required before public distribution.
- See Section 24 of `docs/RAIN_VIDEO_PLAYER_SPEC.md` for the implementation record and FC-AC-01–FC-AC-18 acceptance criteria.


## 28. PR #87 merge and current Offline Video implementation status — 2026-12-02

This section supersedes earlier statements that the PR #87 Player/Offline compatibility work remains on an open branch. Historical implementation records remain intact.

- PR #87 was squash-merged into main at `f57b5d34c15a6fcadef2a62ce914c0553ad4ccd4`; tested PR head `a4334cb0b7ae947b774698fb3d1524f31ae144b6`.
- Android Build #1294 / run `46724898697` passed on the exact PR head, including lint, Debug APK assembly, unit tests, KVM, Android 16 instrumentation and install/launch smoke.
- Direct video download finalization now records `PENDING_PLAYER_VALIDATION`; the shared Media3 Player must reach `STATE_READY`, after which the repository rechecks managed path, container, size and SHA-256 before READY. A codec prepare failure alone does not classify an otherwise integrity-valid direct file as corrupted.
- Local video selection uses Android Storage Access Framework `content://` grants and the existing VideoPlayerActivity/RainPlayerView/Media3PlayerEngine. No broad storage permission or second Player is introduced.
- Container signature/MIME preflight covers MP4/QuickTime/3GP-family, WebM/Matroska, AVI, FLV, MPEG-TS and MPEG-PS. ASF/WMV remain outside the supported set; codec/profile/device support is still conditional.
- The FFmpeg extension is an audio fallback only for AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD. It does not add video decoding or general demuxing.
- **GitHub development:** the approved PR #87 source scope is integrated and exact-head CI passed.
- **Physical-device acceptance:** OV-08/OV-19, Phase 6, Player E63/E64, HLS-P01–P12 and HLS-L01–L11 remain Not run until a newer owner-authorized update is installed over the existing app and its version/build are recorded.
- **Public distribution:** corresponding-source/relinking, same-location source offer, notices/terms and codec-patent review remain OPEN. Do not publish an Official APK/GitHub Release or alter the Release workflow under this status update.


## 29. Online RAIN Player eight-method pipeline cross-reference — 2026-12-03

The Online detection pipeline is tracked separately in RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md and PR #93. It reuses the existing shared RainPlayerView / PlayerEngine / Media3 playback path and does not create a second Player or change Offline repository, package, download-consent or retention behavior.

- Methods 1–8 are sequential: HTML5, HLS, exact active-source network attribution, safe Referer fallback, consent-based external player, same-origin iframe, reviewed in-app player adapters, exact Blob source mapping/MSE feasibility.
- Cookies, Authorization, bearer tokens, signed credentials, DRM, paywall bypass and opaque MSE buffer extraction remain prohibited.
- Cross-origin iframe access remains blocked. Opaque Blob/MSE without an exact public source remains unsupported by design.
- Current implementation and test status is recorded in the master tracker Section 48.3 and the current handoff Section 16. Exact-head CI remains the GitHub completion gate; real-device acceptance remains post-update only.
- This Online pipeline does not authorize a change to Offline Save consent, package validation, storage, repository state transitions or the established Release workflow.



## 30. Current integrated Offline Video status — 2026-12-04

- The approved Offline Video and shared Player implementation through PR #83/#87 is integrated in `main`; PR #93 adds only the online eight-method detection pipeline and reuses the same shared Player. It does not alter Offline Save consent, package validation, storage, retention or repository state transitions.
- Android Build #1419 and Signed Release Verification #34 passed on exact main merge commit `f9491d79df3d462db8becd4bef59e9aa2004ca57`.
- The actual-device acceptance cases remain Not run: full MP4/WebM/HLS source completion, package graph/readiness, alternate audio/subtitle renditions, Live capture/recovery, offline playback, notifications, background completion, reboot, low storage, process death and OEM restrictions.
- Public distribution remains blocked by the separate LGPL corresponding-source/relinking and codec-patent review. Do not change Release workflow or claim legal clearance.
- The owner-confirmed installed app is 0.1.8 / code 9. The next planned candidate is 0.1.9 / code 10; prepare only after the pre-update audit is complete, then run one consolidated Phase 6 pass.
