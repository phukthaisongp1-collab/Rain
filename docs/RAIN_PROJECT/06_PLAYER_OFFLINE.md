# RAIN Player และ Offline — ข้อกำหนดกลาง

> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


## 1. เป้าหมาย

มี Player กลางหนึ่งชุดสำหรับ Online และ Offline playback และมี Offline module จัดการการเก็บสื่อ/เนื้อหาที่ได้รับอนุญาตให้ดูภายหลัง โดย Browser, Downloader, Player และ Offline ติดต่อกันผ่าน Core contracts ไม่เรียกกันโดยตรง

## 2. Player behavior

- ใช้ shared Player เดียว ไม่สร้าง Player UI, playback engine, Video Library, repository หรือ download manager คู่ขนาน
- Online takeover ทำเฉพาะเมื่อ candidate ผูกกับ active video/session, ผ่าน source validation และพิสูจน์ actual playback ได้
- เมื่อ native playback สำเร็จ ต้อง pause website player เพื่อป้องกันเสียง/ภาพซ้ำ
- หาก handoff ไม่สำเร็จ ให้คืนการควบคุม website player อย่างปลอดภัย
- Fullscreen-first และ controls เรียบง่ายตาม owner direction; Online/Offline ใช้ประสบการณ์เดียวกัน
- รองรับ track selection เมื่อ Engine เปิดเผยข้อมูลจริง
- ห้ามกล่าวอ้างรองรับ format หรือ source ที่ยังไม่ผ่าน test

## 3. Eight-method sequential detection reference

ลำดับ pipeline ที่บันทึกใน legacy Player spec:
1. HTML5 Video Detection
2. HLS Streaming
3. Network Video Detection
4. HTTP Headers / Referer / Cookies — ใช้ policy แบบจำกัดและ fail-closed
5. External Players — เฉพาะ adapter ที่ผ่าน review
6. Iframe Detection — same-origin เป็นหลัก
7. Reviewed Player Adapters / extension techniques — ไม่รับ arbitrary userscripts
8. Blob / Media Source Extensions — ต้องพิสูจน์ source mapping; opaque MSE ที่สร้างกลับไม่ได้ให้ fail closed

ผู้ใช้ไม่ต้องเลือกวิธีตรวจเอง ระบบทำตามลำดับและหยุดเมื่อ shared Player มีหลักฐานว่าเล่นได้จริง วิธีที่ไม่ปลอดภัยหรือพิสูจน์ไม่ได้ต้องไม่ถูกใช้

## 4. Offline Save

- การ Save Offline เป็นงานแยกจาก playback; เมื่อผู้ใช้เลือกแล้วให้ทำต่อใน background เท่าที่ Android และ source อนุญาต
- Buffer ของ Player ไม่ใช่ Offline Save และไม่รับประกันการเก็บหลังปิด Player
- ต้องแสดงสถานะ Save Offline แยกจาก playback/buffer
- เก็บทั้ง source ที่ได้รับอนุญาตและ package metadata ที่จำเป็นต่อการเปิดเล่น
- ตรวจรายการซ้ำ, ชื่อไฟล์, พื้นที่ว่าง, integrity และสถานะก่อนประกาศ READY
- Retry/recovery ต้องจำกัดและตรวจสอบได้
- Retention ล่าสุด: ล้างข้อมูล Offline ที่เข้าเงื่อนไขหลังประมาณ 24 ชั่วโมงตามนโยบาย; ข้อกำหนดเก่า 30 วันถูกแทนที่
- ห้ามเก็บ token/URL credentials ในชื่อไฟล์, UI, notification หรือ log

## 5. Security

- ไม่ bypass DRM, paywall, authentication หรือ access control
- ไม่ใช้ Cookie/Authorization ข้าม Origin โดยไม่มี authorization policy
- same-origin context และ source provenance ต้องชัดเจน
- Protected / unsupported / expired / unauthorized ต้องแสดงสถานะตรงตามจริง
- ไฟล์ต้องผ่าน validator ก่อน READY และก่อนส่งเข้า Player
- Private session ต้องไม่ทิ้งข้อมูลใน persistent profile

## 6. Data ownership / contracts

- Player เป็นเจ้าของ playback state และ session
- Offline เป็นเจ้าของ saved-item metadata และ retention lifecycle
- Downloader เป็นเจ้าของ transfer task
- Core ส่งเฉพาะ typed events/contracts; ไม่ส่ง credentials หรือ raw request headers
- ห้าม module อ่าน database ของอีก module โดยตรง

## 7. สถานะปัจจุบัน

เอกสารและโค้ดจาก legacy Player/Offline workstreams มีประโยชน์เป็น reference (เช่น shared Player, HLS package, eight-method pipeline และ lifecycle handling) แต่ยังไม่ใช่หลักฐานว่า Player/Offline modules ถูกสร้างและเชื่อมกับ Greenfield RAIN Core แล้ว การพัฒนาและ integration อยู่ใน B12 ของ Roadmap B0–B14 โดยต้องอาศัย Browser/Downloader contracts ที่ผ่าน acceptance แล้วและสื่อสารผ่าน Core เท่านั้น


## 8. Pipeline method names and Offline capture rules

Method 5 is External Player integration; method 7 is Browser Extensions / Userscript techniques. Both require explicit review and must not execute arbitrary userscripts or take over playback without a validated source. Method 8 is Blob / Media Source Extensions; opaque MSE that cannot be safely mapped to a retrievable source remains unsupported.

Offline capture must acquire the complete authorized source/package, not merely copy the current playback buffer. For HLS, retain the selected playlist/variant and the required audio/subtitle/segment graph with integrity metadata. Playback buffer and persistent Offline Save are separate state machines.

## 9. Source lineage

Legacy Player/Offline specifications and implementation reports include PR #83, #87 and #93, plus the eight-method pipeline and HLS package work. These are legacy app references and do not establish Greenfield Core module integration.

 
## 11. Reverse Engineering study requirement for Player and Offline

For every Player/Offline task, inspect the corresponding media-session, playback, file handoff, saved-content, persistence and lifecycle paths in both required reference archives before choosing an implementation. Firefox's Android media-session controls must not be mistaken for a general-purpose media extraction or local-library implementation. RAIN-Research findings must be traced to exact classes/methods and classified by what the archive actually demonstrates.

Compare playback state ownership, validated asset handoff, file identity/integrity, foreground/background lifecycle, recovery, offline retention and cleanup behavior with this document and the approved Core contracts. Record unavailable or unprovable behavior as NOT FOUND / NOT VERIFIED. The output must include a RAIN-owned state/lifecycle model and tests for invalid/stale assets, process recreation, playback failure, storage cleanup and cross-module isolation. Follow `04_BROWSER.md §25`; no decompiled code, assets or binaries may be reused.
