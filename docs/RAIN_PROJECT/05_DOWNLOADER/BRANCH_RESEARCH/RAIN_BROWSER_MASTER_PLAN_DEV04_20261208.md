# RAIN Browser — Master Development Plan

เอกสารนี้เป็นแหล่งอ้างอิงหลัก (Single Source of Truth) สำหรับเป้าหมาย สถาปัตยกรรม ลำดับพัฒนา UI/UX ข้อกำหนดทางเทคนิค ตารางติดตามงาน และกฎการอัปเดต RAIN Browser ทุกการเปลี่ยนสถานะต้องบันทึกในเอกสารนี้เพื่อป้องกันงานซ้ำและข้อมูลขัดแย้ง

> สถานะเอกสาร: ฉบับปรับปรุง — เพิ่มเป้าหมาย Full-Potential Download System และยืนยันแนวทาง UI เดิม  
> หลักการ: ศึกษาต้นแบบให้ครบ → ออกแบบ → จัดทำ Specification → ขออนุมัติ → พัฒนา → ตรวจสอบ  
> ห้ามเริ่ม implementation ของระบบใดก่อนมี Technical Specification ของระบบนั้นที่เจ้าของโครงการอนุมัติ

## 1. เป้าหมายและแนวทางโครงการ

- พัฒนา RAIN Browser ใหม่โดยใช้ Repository เดิม `phukthaisongp1-collab/Rain` และรักษา Git history เดิม
- ไม่ยึดติดกับสถาปัตยกรรมเดิม หากจำเป็นสามารถออกแบบโครงสร้างใหม่ได้ แต่ต้องรักษาข้อจำกัดด้าน Application ID, Keystore, Signing และ Release
- ใช้ Google Chrome Android เป็นต้นแบบด้าน Browser และประสบการณ์ใช้งาน
- ใช้ All Video Downloader & Player เป็นต้นแบบหลักด้าน Browser Download, Media Detection, Download Manager, Download Engine, Background Download, Video Player และ File Management
- เป้าหมายระบบดาวน์โหลดคือ **Full-Potential / Feature-Parity Target**: ความสามารถที่แอปต้นแบบมีต้องถูกนำมาศึกษาและกำหนดเป็นเป้าหมายของ RAIN ไม่ลดขอบเขตเหลือเพียงการดาวน์โหลดไฟล์ MP4 ทั่วไป
- คำว่า Feature Parity หมายถึงการสร้างความสามารถและประสบการณ์ใช้งานเทียบเท่าจากการศึกษาพฤติกรรม ไม่ใช่การคัดลอก Source Code, Assets, Branding หรือทรัพย์สินทางปัญญาของแอปต้นแบบโดยไม่ได้รับอนุญาต
- หากความสามารถใดติดข้อจำกัดด้าน Android, เว็บไซต์, รูปแบบสื่อ, สิทธิ์เข้าถึง หรือ DRM ให้บันทึกหลักฐาน ข้อจำกัด และทางเลือก ห้ามแอบอ้างว่ารองรับ
- แยก Confirmed Facts, Assumptions, Unknowns และ Research Required ให้ชัดเจน
- ใช้เครื่องมือและบริการฟรีเป็นหลัก เว้นแต่เจ้าของอนุมัติค่าใช้จ่ายเป็นกรณีไป

## 2. Reference Applications

### 2.1 Google Chrome Android — Browser Reference

ศึกษาและใช้เป็นแนวทางด้าน:
- Browser Core และ WebView lifecycle
- Navigation, Address Bar และ Search
- Tab Management และ Session Restoration
- Homepage และ Browser UI
- Browser Menu และ Context Actions
- History และ Bookmarks
- Downloads integration
- Settings, Permissions, Privacy และ Security
- Browser interaction, loading, error และ offline states

### 2.2 All Video Downloader & Player — Download/Media Reference

ศึกษาให้ครบทั้งหน้าจอ User Flow, APK Manifest, Permissions, Resources, Decompiled Source และ runtime behavior เท่าที่ตรวจสอบได้ โดยครอบคลุม:
- In-app Browser และการนำทางไปยังเว็บไซต์
- Media Detection และการแจ้งเตือนเมื่อพบสื่อ
- Video / Audio Detection
- Media URL และ Request Metadata
- การจัดการ Cookie, Session และ HTTP Headers
- การแสดงรายการสื่อที่ตรวจพบ
- การแสดงชนิดสื่อ ความละเอียด คุณภาพ และขนาดโดยประมาณ
- การเลือกคุณภาพ/Representation
- Download Queue และ Concurrent Downloads
- Download Engine, Progress, Speed และ ETA
- Pause, Resume, Cancel, Retry และ Error Recovery
- Background Download และ Notification
- HLS / M3U8 และการจัดการ Playlist/Segments
- MPEG-DASH / MPD และ Representations
- File Naming, Storage, Duplicate Handling และ Integrity
- Download History และ Download Details
- Video Player, Playback Controls และ Playlist
- File Manager และการจัดการไฟล์
- Settings, Permissions, Storage และข้อจำกัดของระบบ

ห้ามสรุปการทำงานจากชื่อคลาสหรือเมธอดที่ถูก obfuscate เพียงอย่างเดียว ต้องเชื่อมโยงหลักฐานจาก source/resource กับพฤติกรรมที่ยืนยันได้

## 3. Full-Potential Download System — Product Requirements

ระบบดาวน์โหลดเป็นหนึ่งในระบบหลักของ RAIN และต้องถูกวิจัย/ออกแบบอย่างละเอียด ไม่ตัดความสามารถเพียงเพราะ implementation ซับซ้อน

### 3.1 Media Detection

เป้าหมาย:
- ตรวจจับวิดีโอและเสียงจากหน้าเว็บที่ผู้ใช้เปิด
- ตรวจจับ media URL และ metadata จากแหล่งที่เข้าถึงได้
- ตรวจจับสื่อจาก browser/network events ตามขอบเขต API และสิทธิ์ที่มี
- ตรวจจับแหล่งสื่อที่มีหลายคุณภาพหรือหลาย Representation
- ตรวจจับ Playlist/Manifest และ Segment-based media
- จัดการ URL ที่มี query/token หรืออายุการใช้งานจำกัดโดยไม่เปิดเผยข้อมูลลับใน log
- ลดรายการซ้ำและรวมรายการที่เป็นสื่อเดียวกัน
- แสดงรายการตรวจพบพร้อมชื่อ ชนิด ความละเอียด ขนาดโดยประมาณ และแหล่งที่มาเมื่อข้อมูลมี
- แยกสถานะ Detected, Available, Unsupported, Expired และ Requires Authentication ตามหลักฐานที่มี

### 3.2 Media Format and Streaming Coverage

ต้องทำ Compatibility Matrix โดยศึกษาอย่างน้อย:
- Direct files: MP4, WebM และรูปแบบไฟล์วิดีโออื่นที่ต้นแบบรองรับ
- Audio: MP3, AAC, M4A และรูปแบบเสียงอื่นที่ต้นแบบรองรับ
- HLS: M3U8, master/media playlists และ segments
- MPEG-DASH: MPD, representations และ segments
- Progressive download และ byte-range requests
- รูปแบบ/Container/Codec เพิ่มเติมที่พบจากการวิจัยต้นแบบ

ต้องแยกความสามารถ 4 ระดับให้ชัด:
1. Detect — ตรวจพบแหล่งสื่อ
2. Download — รับข้อมูลสื่อได้
3. Assemble/Remux — รวม segment หรือจัดรูปแบบ container เมื่อจำเป็นและได้รับอนุญาต
4. Playback — เล่นไฟล์ผลลัพธ์ได้ด้วย Player ที่รองรับ

การตรวจพบไม่ได้แปลว่าดาวน์โหลดหรือเล่นได้เสมอ ต้องรายงานแต่ละระดับแยกกัน

### 3.3 Quality and Media Selection

- ตรวจจับความละเอียด/Representation ที่มี
- แสดงตัวเลือกคุณภาพและรูปแบบ
- แสดงขนาดโดยประมาณเมื่อคำนวณได้
- แสดง Audio/Video track และข้อมูลที่เกี่ยวข้องเมื่อมี
- ให้ผู้ใช้เลือกก่อนเริ่มดาวน์โหลด
- จัดการกรณีเสียงและภาพแยก stream ตามรูปแบบที่รองรับ
- ระบุกรณีที่ต้อง mux/remux และตรวจสอบผลลัพธ์หลังประกอบไฟล์

### 3.4 Download Engine and Queue

เป้าหมาย:
- ดาวน์โหลดไฟล์จริงพร้อม progress
- รองรับหลายรายการพร้อมกันและกำหนด concurrency
- Queue และจัดลำดับงาน
- Pause / Resume / Cancel / Retry
- Resume ต่อจากเดิมเมื่อ Server รองรับ Range/Resume และเงื่อนไขของ stream อนุญาต
- ตรวจสอบ Content-Length, bytes received และ file integrity เมื่อข้อมูลรองรับ
- จัดการ timeout, network loss, HTTP errors, expired URL และ storage errors
- จัดการชื่อไฟล์ ชื่อซ้ำ นามสกุล และ MIME type อย่างปลอดภัย
- ป้องกันไฟล์ไม่สมบูรณ์ถูกแสดงเป็นไฟล์สำเร็จ
- บันทึกสถานะให้กู้คืนได้หลัง process ถูกระบบปิด
- แสดงความเร็วและเวลาคงเหลือเมื่อคำนวณได้

### 3.5 Streaming Download and Assembly

- วิเคราะห์และรองรับ HLS/DASH ตามผลการวิจัยและสิทธิ์การเข้าถึง
- จัดการ playlist, segment ordering, initialization segment และ representation metadata ตามชนิด stream
- ตรวจสอบความครบถ้วนของ segment ก่อนประกอบผลลัพธ์
- รองรับการเลือกคุณภาพตามโครงสร้าง stream ที่ต้นทางเปิดให้เข้าถึง
- ระบุข้อจำกัด codec/container และการ mux/remux
- ห้ามเปลี่ยนแปลงหรือถอดระบบป้องกันเนื้อหาเพื่อให้ได้ไฟล์ที่ไม่ได้รับอนุญาต

### 3.6 Background Download

- ทำงานต่อเมื่อผู้ใช้ออกจากหน้าเว็บหรือสลับแอป
- ใช้ Android background execution API ที่เหมาะสมตามรุ่น Android
- แสดง Notification และสถานะที่ผู้ใช้ควบคุมได้
- รองรับการกู้คืน queue/state หลัง process death เท่าที่ระบบอนุญาต
- จัดการข้อจำกัด Battery Optimization, Doze, network และ foreground service requirements
- แจ้งผู้ใช้เมื่อจำเป็นต้องได้รับ permission หรือการตั้งค่าเพิ่มเติม

### 3.7 Download Manager UI

ต้องออกแบบและรองรับ:
- Active / Queued / Paused / Completed / Failed
- Progress, speed, size และ ETA เมื่อมีข้อมูล
- Pause / Resume / Cancel / Retry
- รายละเอียดงานดาวน์โหลดและ error reason
- เปิดไฟล์ที่สำเร็จ
- ลบรายการและเลือกว่าจะลบไฟล์จริงด้วยหรือไม่
- ค้นหา เรียงลำดับ และกรองรายการ
- ป้องกันการแสดงสถานะสำเร็จก่อนตรวจสอบไฟล์เสร็จ

### 3.8 Video Player

- เล่นไฟล์ที่ดาวน์โหลดและรูปแบบที่กำหนดใน Player Compatibility Matrix
- Play / Pause, Seek, Fullscreen, Volume และ Playback Speed
- รองรับ Playlist/Queue ตามสเปก
- จดจำตำแหน่งเล่นตามข้อกำหนด
- Subtitle/Audio track selection เมื่อรูปแบบและ Player รองรับ
- แสดง error ที่เข้าใจได้เมื่อ codec/container ไม่รองรับ
- เชื่อมโยงกับ Download Manager และ File Manager

### 3.9 File Manager and Download Library

- แสดงไฟล์ดาวน์โหลดและแยกประเภท
- ค้นหา เรียงลำดับ และกรองไฟล์
- แสดงรายละเอียดไฟล์และ metadata
- เปิด/เล่น/แชร์/เปลี่ยนชื่อ/ลบตาม permission
- จัดการโฟลเดอร์และ Storage Access Framework
- ตรวจสอบไฟล์หาย ไฟล์ซ้ำ และไฟล์ไม่สมบูรณ์
- ปฏิบัติตาม Scoped Storage ของ Android

### 3.10 Security, Privacy and Access Boundaries

- ใช้ Cookie/Session/Headers เฉพาะบริบทที่ผู้ใช้มีสิทธิ์เข้าถึง
- ปกป้อง token, signed URL, Cookie และข้อมูลส่วนตัว ไม่บันทึกลง log โดยไม่จำเป็น
- ตรวจสอบ URL, redirect, MIME type และชื่อไฟล์
- ไม่ข้าม DRM, paywall, authentication, access control หรือข้อจำกัดที่เจ้าของเนื้อหาใช้ป้องกัน
- ไม่ดึงข้อมูลจากพื้นที่ที่ผู้ใช้ไม่มีสิทธิ์เข้าถึง
- หากสื่อถูกป้องกันหรือไม่สามารถดาวน์โหลดอย่างถูกต้องได้ ให้แจ้งข้อจำกัดอย่างชัดเจน

### 3.11 Download Acceptance Criteria

ระบบดาวน์โหลดจะถือว่าผ่านเมื่อ Specification ของแต่ละ capability มี testable acceptance criteria และมีหลักฐานทดสอบอย่างน้อย:
- ตรวจจับไฟล์ direct media ที่รองรับ
- แสดง metadata และคุณภาพได้ตรงกับแหล่งข้อมูล
- ดาวน์โหลดและตรวจสอบไฟล์สำเร็จ
- Pause/Resume ทำงานเมื่อ server/stream รองรับ
- Retry และ error recovery ไม่ทำให้ไฟล์เสียหาย
- Queue และ concurrent jobs ไม่ทำให้สถานะปะปน
- Background job รักษาสถานะได้ตามข้อจำกัด Android
- HLS/DASH แต่ละรูปแบบผ่าน test cases ที่ระบุไว้
- Player เล่นไฟล์ผลลัพธ์ตาม compatibility matrix
- File Manager จัดการไฟล์และ permission ได้ถูกต้อง
- Security/privacy checks ผ่าน
- ข้อจำกัดที่ไม่รองรับถูกระบุ ไม่แสดงเป็น success ปลอม

## 4. UI/UX Design — Existing Approved Direction

ต้องรักษาแนวทาง UI เดิมที่เจ้าของโครงการยืนยันแล้ว ห้ามเปลี่ยนธีมเอง

### 4.1 Visual Direction
- Theme: Neon Cyberpunk
- Main accents: Neon Pink และ Cyan
- ใช้ภาพอ้างอิงเดิมเป็นแนวทาง
- ออกแบบ Mobile-first และให้ใช้งานจริงได้
- ใช้ visual system เดียวกันทุกหน้าจอ เมนู Dialog และ Popup
- เน้น contrast, readability, touch target และ responsive layout

### 4.2 Homepage
- มีช่องค้นหา Google เป็นช่องค้นหาหลัก
- ไม่ใส่ Google Logo หรือ Wordmark ในงานออกแบบ
- พื้นที่ใต้ช่องค้นหาปล่อยว่างไว้สำหรับการขยายในอนาคต
- ไม่เพิ่ม shortcut/information tiles โดยไม่มีการอนุมัติใหม่

### 4.3 Screen Inventory
- Homepage
- Browser Screen
- Navigation / Address Bar
- Tab Manager
- Browser Menu
- Media Detection Panel
- Download Manager
- Download Details
- Video Player
- File Manager
- History
- Bookmarks
- Settings
- Privacy / Security
- Loading, Empty, Offline, Error, Permission Denied และ Completed States
- Dialogs และ Popups

## 5. Seven Development Phases

### Phase 1 — Reference Research

1. ศึกษา Chrome Android ด้าน Browser, tabs, navigation, homepage, menu, history, bookmarks, settings และ security
2. ศึกษา All Video Downloader ทุก flow โดยให้ความสำคัญกับ Media Detection และ Download System
3. ทำ Full Feature Inventory แยกทุกหน้าจอและทุก capability
4. สร้าง Compatibility Matrix สำหรับ media formats, protocols, containers และ playback
5. เชื่อมโยงพฤติกรรมกับ APK resources, manifest, decompiled source และหลักฐานที่ยืนยันได้
6. ทำ Evidence Map แยก Confirmed / Assumption / Unknown / Research Required
7. บันทึกข้อจำกัดและความแตกต่างระหว่าง Detect, Download, Assemble และ Playback

Deliverables:
- Chrome Android Research Report
- All Video Downloader Full Research Report
- Full Feature Inventory
- Media/Protocol Compatibility Matrix
- Evidence Map
- User Flow Diagrams

### Phase 2 — New Architecture Blueprint

1. กำหนด module boundaries และ data flow
2. ออกแบบ Browser Core และ WebView lifecycle
3. ออกแบบ navigation, tabs, session state และ persistence
4. ออกแบบ Media Detection pipeline และ event/data contracts
5. ออกแบบ Download Engine, scheduler, queue, persistence และ recovery
6. ออกแบบ HLS/DASH processing และ assembly boundaries ตามหลักฐาน/ข้อกำหนด
7. ออกแบบ Background Download และ Android lifecycle integration
8. ออกแบบ Player, File Manager และ storage integration
9. กำหนด security, privacy, permissions, logging และ error handling
10. ตรวจสอบ compatibility กับ Application ID, signing และ release constraints

Deliverables:
- Architecture Blueprint
- Module Diagram
- Data Flow Diagrams
- Download Pipeline Diagram
- Storage/Data Model
- Dependency Map
- Security and Permission Model

### Phase 3 — UI/UX Design

1. จัดทำ Information Architecture และ Navigation Map
2. ออกแบบ Homepage/Browser/Navigation/Tabs/Menu
3. ออกแบบ Media Detection และ Download Manager ทุกสถานะ
4. ออกแบบ Download Details, Quality Selection และ Error States
5. ออกแบบ Player และ File Manager
6. ออกแบบ Settings, Privacy และ Security
7. สร้าง Design System ตาม Neon Cyberpunk Pink/Cyan direction เดิม
8. ตรวจสอบ usability, accessibility, contrast และ mobile layout

Deliverables:
- UI/UX Specification
- Screen Inventory
- Navigation Flow
- Design System
- Screen States and Interaction Specification

### Phase 4 — Technical Specifications and Approval

จัดทำ Specification แยกตามระบบ โดยทุกฉบับต้องระบุ:
- Scope / Non-goals
- User Flow
- Input / Output
- State Machine
- Data Model
- API / Module Interfaces
- Permissions
- Security / Privacy
- Error Handling / Recovery
- Dependencies
- Compatibility Matrix เมื่อเกี่ยวข้อง
- Acceptance Criteria และ Test Cases
- Known Limitations

ส่งให้เจ้าของตรวจสอบและอนุมัติก่อนเริ่ม implementation ของระบบนั้น การแก้ scope/architecture ภายหลังต้องบันทึกและขออนุมัติใหม่

### Phase 5 — Development

พัฒนาตาม dependency และ Specification ที่อนุมัติแล้ว:
1. Project Foundation และ Browser Core
2. Navigation / Address Bar / Search
3. Tab Management / Session
4. Homepage / Browser UI
5. Media Detection
6. Media Metadata / Quality Selection
7. Download Queue / Download Engine
8. Direct File Download / Resume / Retry
9. HLS / DASH Processing ตามขอบเขตที่อนุมัติ
10. Background Download / Notifications
11. Download Manager UI
12. Video Player / Playback Integration
13. File Manager / Download Library
14. History / Bookmarks
15. Settings / Privacy / Security
16. System Integration

แต่ละงานต้องอ้าง Task ID, ทำผ่าน Branch/PR, มี implementation summary และ verification evidence ห้ามพัฒนาฟีเจอร์นอกสเปก

### Phase 6 — Integration and QA

1. Module integration และ contract verification
2. Build, static analysis และ automated/local tests
3. Media detection test matrix
4. Download engine test matrix: direct, resume, retry, queue, concurrency, interruption
5. HLS/DASH test matrix ตามรูปแบบที่รองรับ
6. Background execution และ recovery tests
7. Player/file integrity tests
8. Security/privacy/permission tests
9. Regression และ data migration checks
10. สร้าง Candidate APK ผ่าน Release workflow เดิม
11. ตรวจ package ID, version metadata, SHA-256 และ signing certificate
12. เริ่ม Device Acceptance หลัง Candidate ผ่าน verification และติดตั้งอัปเดตบนมือถือแล้วเท่านั้น
13. ตรวจ Video Bridge / same-origin iframe / Fetch-XHR Blob fixtures โดยแยก Fixture Readiness, WebView Lifecycle, Emulator Health และ Production Behavior
14. ต้องมี Full CI ผ่าน 3 รอบติดต่อกัน โดยไม่มี failed, skipped หรือ ignored tests ก่อน Candidate gate

Deliverables:
- Integration Report
- QA Report
- Compatibility/Test Matrix Results
- Candidate APK
- Artifact and Signing Verification Report

### Phase 7 — Release Preparation

1. ตรวจ build, signing, version และ regression
2. ตรวจ Public Distribution Gate: LGPL corresponding source/relinking, source availability, notices/terms และ codec/patent obligations
3. จัดทำ release notes และ checksum
4. ส่ง Candidate และหลักฐานให้เจ้าของตรวจสอบ
5. รออนุมัติก่อนสร้าง tag หรือเผยแพร่ Official APK/GitHub Release

## 6. System Breakdown

| ลำดับ | ระบบ | Reference | Required Outcome |
|---:|---|---|---|
| 1 | Browser Core | Chrome Android | Browser lifecycle, rendering, navigation core |
| 2 | Navigation / Address Bar | Chrome Android | URL/search, loading, navigation controls |
| 3 | Tab Management | Chrome Android | Create/switch/close/restore tabs |
| 4 | Homepage / Browser UI | Chrome Android + approved RAIN UI | Neon Cyberpunk UI and browser screens |
| 5 | Media Detection | All Video Downloader | Media discovery, deduplication, metadata |
| 6 | Media/Quality Selection | All Video Downloader | Format, quality and representation selection |
| 7 | Download Queue / Engine | All Video Downloader | Queue, concurrency, progress, retry, resume |
| 8 | HLS/DASH Processing | All Video Downloader | Playlist/manifest/segment handling where permitted |
| 9 | Background Download | All Video Downloader | Android background execution and recovery |
| 10 | Download Manager UI | All Video Downloader | Active/paused/completed/failed management |
| 11 | Video Player | All Video Downloader | Playback and supported media formats |
| 12 | File Manager | All Video Downloader | Browse, search, sort and file operations |
| 13 | History / Bookmarks | Chrome Android | Persistent history and bookmarks |
| 14 | Settings / Privacy / Security | Chrome Android | Permissions, privacy and site controls |

## 7. Task Tracking

### Status Definitions
- `DONE`: มี deliverable/evidence ที่ตรวจสอบได้
- `IN_PROGRESS`: กำลังดำเนินการ
- `NOT_STARTED`: ยังไม่เริ่ม
- `WAITING_APPROVAL`: รอเจ้าของอนุมัติ
- `BLOCKED`: ติดข้อจำกัดหรือขาดข้อมูล
- `DEVICE_TEST_PENDING`: งานพัฒนา/CI พร้อมแล้ว แต่รอ Candidate ใหม่ติดตั้งบนมือถือก่อนทดสอบจริง

### Main Tracker

| ID | งาน | สถานะตั้งต้น | Deliverable / หมายเหตุ |
|---|---|---|---|
| GOV-01 | ยืนยันแนวทางสร้าง RAIN ใหม่โดยใช้ Repository เดิม | DONE | เจ้าของกำหนดทิศทางแล้ว |
| GOV-02 | กำหนด Chrome และ All Video Downloader เป็น reference apps | DONE | ใช้เป็นต้นแบบคนละขอบเขต |
| GOV-03 | กำหนด Keystore, Signing, application ID และ Release constraints | DONE | ต้องรักษาข้อกำหนดหัวข้อ 2 |
| GOV-04 | กำหนด Device Testing หลังติดตั้ง Candidate ใหม่เท่านั้น | DONE | แยก Device Acceptance จาก GitHub progress |
| RES-01 | เตรียม APK และ JADX ใน Termux | DONE | มีไฟล์วิจัยในเครื่องผู้ใช้ |
| RES-02 | สร้าง Decompiled Source และ inventory/research reports เบื้องต้น | DONE | รับและตรวจ RAIN-Research-Full.zip แล้ว; ตรวจ CRC/โครงสร้าง/APK/DEX/Native/source-tree differences; รายงาน [RAIN-RESEARCH-ZIP-AUDIT-2026-12-06.md](research/RAIN-RESEARCH-ZIP-AUDIT-2026-12-06.md); เป็นหลักฐาน Static Analysis ไม่ใช่ข้อสรุปครบทุก flow |
| RES-03 | All Video Downloader Full Research | IN_PROGRESS | วิเคราะห์ flow และ source/resource ให้ครบ; ตรวจ ZIP archive แล้วแต่ยังต้องเจาะลึก Runtime-related call paths และ feature evidence; PR #96 แยกอยู่และยังไม่ merge |
| RES-03A | สำรวจหน้าจอและ User Flow ของต้นแบบ | DONE (STATIC ANALYSIS; OWNER ACCEPTANCE PENDING) | สำรวจ BrowserActivity/MainActivity, navigation/tab controls, overflow menu, History, Bookmarks, Settings, media drawer และ Download Manager flow; runtime interaction ยังเป็น Unknown. ดูรายงาน [RES-03A–F Static Research](research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md) |
| RES-03B | วิเคราะห์ Media Detection และ metadata extraction | DONE (STATIC ANALYSIS; OWNER ACCEPTANCE PENDING) | ยืนยัน WebView resource-request + DownloadListener paths, ht6 metadata/cookie, duplicate checks, size probe และ persistence/event flow; real-site coverage ยังไม่ทราบ. ดูรายงาน [RES-03A–F Static Research](research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md) |
| RES-03C | วิเคราะห์ formats, HLS/DASH และ quality selection | DONE (STATIC ANALYSIS; OWNER ACCEPTANCE PENDING) | ยืนยัน HLS playlist/master-variant parsing, resolution metadata, segment path และ FFmpegKit post-process; DASH มี MIME/extension classification แต่ไม่พบ MPD parser/download path; direct-format/codec matrix ยังมี Unknowns. ดูรายงาน [RES-03A–F Static Research](research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md) |
| RES-03D | วิเคราะห์ Download Engine, queue, pause/resume/retry | DONE (STATIC ANALYSIS; OWNER ACCEPTANCE PENDING) | Trace ครบระดับ static ตั้งแต่ `ht6`/metadata probe → `p64.m`/`el1` → service/`lk1`/`xk1` → HTTP Range/ETag → file write/SQLite/state/recovery; พบ launch executor 3 threads และ default network pool 3 (คนละ pool); HLS parse/segment/AES-128 path และ FFmpegKit post-process path; DASH support ยังไม่ยืนยัน; runtime/obfuscated details คงเป็น Unknowns. รายงาน [RES-03D Download Engine Static Research](research/RES-03D-DOWNLOAD-ENGINE-STATIC-RESEARCH-2026-12-06.md) |
| RES-03E | วิเคราะห์ Background Download และ recovery | DONE (STATIC ANALYSIS; OWNER ACCEPTANCE PENDING) | ยืนยัน FileDownloader separate-process config, service binding, conditional foreground path, Android 14+ User-Initiated Job/DownloadTransferService, แยก NotifyService และ WorkManager/FCM notification paths; runtime survival ยังต้องทดสอบ. ดูรายงาน [RES-03A–F Static Research](research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md) |
| RES-03F | วิเคราะห์ Player, File Manager และ storage | DONE (STATIC ANALYSIS; OWNER ACCEPTANCE PENDING) | ยืนยัน XPlayer/XVideoView player paths, playlist/subtitle/equalizer/timer controls, MediaStore media library, folder browser, download library และ configurable storage path; codec/SAF/SD-card runtime compatibility ยังเป็น Unknowns. ดูรายงาน [RES-03A–F Static Research](research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md) |
| RES-04 | Chrome Android Research | NOT_STARTED | Reference matrix และ user flows |
| RES-05 | Consolidated Evidence Map / Feature Inventory | NOT_STARTED | ปิด Phase 1 |
| ARC-01 | New Architecture Blueprint | NOT_STARTED | เริ่มเมื่อ research เพียงพอ |
| UX-01 | UI/UX Specification | NOT_STARTED | ต้องรักษา Neon Pink/Cyan direction |
| SPEC-01 | Technical Specifications and Approval | NOT_STARTED | อนุมัติแยกระบบก่อน implementation |
| DEV-01 | Browser Core | NOT_STARTED | รอ architecture/spec approval |
| DEV-02 | Navigation / Address Bar | NOT_STARTED | รอ dependency/spec |
| DEV-03 | Tab Management | NOT_STARTED | รอ dependency/spec |
| DEV-04 | Homepage / Browser UI | NOT_STARTED | รอ UX/spec approval |
| DEV-05 | Media Detection | NOT_STARTED | รอ research/spec approval |
| DEV-06 | Media Metadata / Quality Selection | NOT_STARTED | รอ detection/spec |
| DEV-07 | Download Queue / Engine | NOT_STARTED | รอ architecture/spec approval |
| DEV-08 | HLS/DASH Processing | NOT_STARTED | รอ compatibility research/spec |
| DEV-09 | Background Download | NOT_STARTED | รอ engine/spec |
| DEV-10 | Download Manager UI | NOT_STARTED | รอ UX/spec |
| DEV-11 | Video Player | NOT_STARTED | รอ research/spec |
| DEV-12 | File Manager | NOT_STARTED | รอ data model/spec |
| DEV-13 | History / Bookmarks | NOT_STARTED | รอ architecture/spec |
| DEV-14 | Settings / Privacy / Security | NOT_STARTED | รอ security/spec |
| QA-01 | Integration, automated/local QA และ regression | IN_PROGRESS | Phase 6 เปิดแล้ว; QA-06-01 DONE ตาม Run #258 (`47948707525`) บน commit `6e1bb746fd596bff2b4075e77a07273c3e7f5a0b`; QA-06-02 ถึง QA-06-05 ยังดำเนินต่อ; ไม่รวม device acceptance |
| REL-01 | Candidate Build และ artifact/signature/version verification | NOT_STARTED | ใช้ workflow เดิม |
| DEVTEST-01 | ติดตั้ง Candidate ใหม่ทับแอปเดิมบนมือถือ | DEVICE_TEST_PENDING | ทำหลัง verification เท่านั้น |
| DEVTEST-02 | Device Acceptance Test หลังอัปเดต | DEVICE_TEST_PENDING | เริ่มหลัง DEVTEST-01 |
| LEGAL-01 | LGPL/source offer/notices และ codec/patent review | BLOCKED | Public Distribution Gate |
| REL-02 | Owner approval สำหรับ Official Release | WAITING_APPROVAL | ห้ามเผยแพร่ก่อนอนุมัติ |

### Tracker Update Rules

1. อัปเดตสถานะเมื่อมี deliverable หรือ blocker ใหม่
2. เปลี่ยนเป็น DONE เมื่อมีหลักฐาน เช่น commit/PR, report, build หรือ test result
3. งานที่ยังไม่อนุมัติห้ามเลื่อนเข้าสู่ implementation
4. แยก Device Test Pending จาก Development Completion
5. ใช้ Task ID เดิม ไม่สร้างงานซ้ำ
6. ทุก PR ต้องระบุ Task ID และบันทึก commit/PR/deliverable
7. หาก scope เปลี่ยน ให้แก้ tracker และขออนุมัติก่อนเริ่มงานที่เปลี่ยน

## 8. Project Constraints and Update Rules

### 8.1 App Identity and Signing

- ต้องรักษา application ID `com.rain.browser` เว้นแต่เจ้าของอนุมัติเป็นลายลักษณ์อักษร
- ห้ามเปลี่ยน Android Keystore เดิม
- ห้ามเปลี่ยน Signing Certificate เดิม
- ตรวจ certificate fingerprint ให้ตรงกับแอปเดิมก่อน Candidate installation
- versionCode ใหม่ต้องสูงกว่าเวอร์ชันเดิม และ versionName ต้องเป็นไปตามแผนที่อนุมัติ
- ห้ามถอนการติดตั้งแอปเดิมหรือ Clear Data เพื่อแก้ปัญหาอัปเดต

### 8.2 Release Workflow and Approval

- รักษา `.github/workflows/android-release.yml` ห้ามเปลี่ยนโครงสร้างหรือพฤติกรรมโดยไม่มีอนุมัติ
- ห้ามเปลี่ยน version-specific literals ใน workflow โดยไม่มีอนุมัติ
- ห้าม Merge PR เอง เว้นแต่เจ้าของสั่งให้ merge อย่างชัดเจน
- ห้ามสร้าง tag หรือเผยแพร่ Official APK/GitHub Release โดยไม่มีอนุมัติ
- Candidate APK สำหรับทดสอบไม่ใช่ Official Release

### 8.3 Auto Update

- In-App/Auto Update ถูกพักงานตามคำสั่งเจ้าของโครงการเมื่อ 2 ธันวาคม 2026
- ห้ามพัฒนา ทดสอบ เปิด/ปิด Feature Flag, เปลี่ยน Launcher Activity หรือ runtime behavior ที่เกี่ยวข้องจนกว่าเจ้าของจะสั่งให้กลับมาทำ
- แนวทางปัจจุบันคือดาวน์โหลด Candidate APK จาก GitHub Actions และติดตั้งด้วยตนเองผ่าน Android Package Installer

### 8.4 Device Testing

- ห้ามทดสอบบนมือถือจริงระหว่างพัฒนารายระบบหรือทำงานย่อย
- เริ่ม Real Device Acceptance Test หลัง Candidate ผ่าน verification และติดตั้งอัปเดตลงมือถือแล้วเท่านั้น
- ติดตั้งทับแอปเดิมผ่าน Android Package Installer โดยผู้ใช้เป็นผู้ยืนยัน
- ห้ามถอนการติดตั้งหรือ Clear Data
- แยก Development/CI status จาก Device Acceptance status

### 8.5 Legal and Public Distribution

- คง License, Copyright Notice และ Third-party notices ที่จำเป็น
- ตรวจ LGPL corresponding source/relinking obligations และ source availability
- ตรวจ codec/patent licensing obligations
- ไม่ข้าม DRM, authentication หรือ access control ของเว็บไซต์
- Public Distribution Gate ต้องมีหลักฐานและการอนุมัติก่อนเผยแพร่

## 9. Candidate Update Procedure

### 9.1 Pre-build Verification
1. ตรวจ branch และ main ล่าสุด
2. ตรวจ versionName/versionCode จาก source/build metadata และ Release จริง
3. ยืนยัน application ID
4. ตรวจ signing configuration และการเข้าถึง Keystore เดิมอย่างปลอดภัย
5. ยืนยัน certificate fingerprint จาก APK เดิม/Release ที่เชื่อถือได้
6. ตรวจว่า Release workflow ไม่ถูกแก้โดยไม่ได้รับอนุมัติ

### 9.2 Candidate Build and Verification
1. ทำงานผ่าน feature branch และ PR
2. ใช้ CI/build workflow เดิม
3. ตรวจว่า workflow build commit/PR head ที่ถูกต้อง
4. ดาวน์โหลด Candidate artifact
5. ตรวจ package ID, versionName, versionCode และ SHA-256
6. ตรวจ signing certificate fingerprint
7. หากรายการใดไม่ผ่าน ให้หยุด ห้ามติดตั้ง Candidate

### 9.3 Installation and Device Acceptance
1. ดาวน์โหลด Candidate ที่ผ่าน verification แล้ว
2. ติดตั้งทับ RAIN Browser เดิมผ่าน Android Package Installer
3. ให้ผู้ใช้ยืนยันการติดตั้ง
4. ห้าม silent install, uninstall หรือ Clear Data
5. หาก signature/package/version conflict ให้หยุดและเก็บ error ห้ามแก้ด้วยการลบแอปเดิม
6. หลังติดตั้งสำเร็จจึงเริ่ม acceptance tests ตาม scope ของ Candidate
7. บันทึก Passed / Failed / Blocked พร้อมหลักฐานและขั้นตอนทำซ้ำ

### 9.4 Official Release Gate
1. สรุป CI, artifact verification, device acceptance และ known issues
2. ตรวจ LGPL/source offer/notices และ codec/patent
3. ส่งหลักฐานให้เจ้าของตรวจสอบ
4. รอคำสั่งอนุมัติอย่างชัดเจนก่อน merge/tag/publish ตามขอบเขตที่อนุมัติ
5. การอนุมัติ Candidate สำหรับทดสอบไม่เท่ากับการอนุมัติ Official Release

## 10. Research Workspace and Existing PR

- Research workspace ใน Termux: `~/storage/shared/Download/RAIN-Research/`
- มี APK, Decompiled source และรายงาน inventory เบื้องต้นที่เจ้าของเตรียมไว้
- ใช้ไฟล์ที่มีอยู่ก่อน ห้ามสร้าง ZIP/source bundle ขนาดใหญ่โดยไม่จำเป็น
- ค้นหาเฉพาะ package/class/resource ที่เกี่ยวข้องกับ Task ปัจจุบัน
- PR #96 (`docs: add All Video Downloader reference research`) เป็น PR แยกที่ยังเปิดอยู่ ณ เวลาปรับปรุงแผนนี้ ห้าม merge หรือปิดโดยไม่มีคำสั่งเจ้าของ และต้องตรวจสอบความเข้ากันได้ของเอกสารก่อนดำเนินการในอนาคต

## 11. Collaboration and Anti-duplication Rules

- ก่อนเริ่มทุกงาน ให้ตรวจ Master Plan, tracker, GitHub branches, PRs และ issues
- ใช้ Task ID ใน branch, commit, PR และรายงาน
- ตรวจงานที่มีอยู่ก่อนสร้าง Task/PR ใหม่
- ทำงานตาม dependency และ approval gates
- ห้ามเริ่ม implementation จากภาพอ้างอิงหรือแนวคิดเพียงอย่างเดียว
- ทุก deliverable ต้องระบุไฟล์ที่เปลี่ยน, commit/PR, verification และงานถัดไป
- หากข้อมูลไม่ครบหรือหลักฐานขัดแย้งกัน ให้หยุดและถามเจ้าของ
- ห้ามรวม GitHub/CI กับ Real Device Acceptance เป็นสถานะเดียวกัน

## 12. Reporting Format

ทุกรายงานความคืบหน้าต้องระบุ:
- Current Phase
- Task ID
- Current Status
- Completed Work
- Evidence / References
- Files and Deliverables
- Verification Results
- Remaining Work
- Blockers / Dependencies
- Next Proposed Task
- Approval Required

ห้ามรายงาน DONE หากไม่มีหลักฐานหรือ Acceptance Criteria รองรับ

## 13. Change Log

| 2026-12-08 | Phase 6 Technical Review follow-up approved: Run #284 evidence recorded (394 Unit Tests pass, WebView Diagnostic 15/15 pass, Android 16 instrumentation 41 tests / 5 failures / 0 skipped); added Instrumentation-only WebView lifecycle and iframe fixture diagnostics (`9a136fab`), dedicated Android 16 Video Bridge diagnostic job with smoke preflight and 10 iterations per each of the five failing methods (`85299e02`), and QA-06-08 for Video Bridge/iframe/Blob. Expanded QA matrix for cross-origin credential stripping, process-death/boot recovery + UIDT quota/stop reasons, storage-full and in-place versionCode 10 migration. No Production Code, dependency, signing or Release workflow behavior changed; no PR merge, Candidate APK or device installation. |
| วันที่ | รายการ |
|---|---|
| 2026-12-08 | เปิด Phase 6 Integration and QA หลัง Phase 5 ปิดสำเร็จ; เพิ่ม `docs/research/PHASE-6-INTEGRATION-QA-PLAN-2026-12-08.md`; เริ่ม QA-06-01 ตรวจ DASH VideoRepository package state/integrity; แยก automated integration coverage จาก Candidate/Device Acceptance; ไม่สร้าง Candidate APK และยังไม่ทดสอบมือถือจริง |
| 2026-12-08 | ตรวจสอบ CI Run #268: Attempt 1 ล้มเหลวจาก HTTP 429 ขณะ Robolectric ดึง android-all-instrumented จาก Maven Central (JUnit 290 tests / 24 classMethod setup failures); Attempt 2 ผ่าน 393 Unit Tests, 5 Android 16 Queue Instrumentation และ WebView Diagnostic; ปรับ Robolectric ไปใช้ Asia Maven Central mirror ที่มีอยู่แล้ว (commit `6698d67`), เพิ่ม DASH Content-Range total/overflow validation (commit `00d5cc8`) และ Audio post-prepare tamper regression (commit `ad832a2`); Run #271 บน source ล่าสุดกำลังตรวจ; Candidate gate พบ Release Workflow และ source ยัง pin versionName 0.1.9/versionCode 10 ซึ่งเท่ากับ baseline ที่ติดตั้ง จึงต้องได้รับ target version/approval ก่อนเปลี่ยน version-specific literals หรือสร้าง Candidate สำหรับอัปเดต |
| 2026-12-08 | ขยาย Phase 6 QA Workflow ให้รัน connectedDebugAndroidTest ทุก package (downloads/player/browser/privacy) และใช้ Robolectric Android 16 runtime cache/pre-download ที่มีอยู่ใน Android Build workflow; commit `a92946ba` และ `2244acaa`; Run #274 (`47956543075`) Lint/Debug/394 Unit Tests passed; full instrumentation 42 tests/12 failures (11 WebView Bridge fixture/harness, 1 cross-process ActivityScenario); test harness/process-runner fixes committed; Run #282 (`47958865453`) IN_PROGRESS; ไม่แก้ Release Workflow หรือเพิ่ม runner/dependency/ค่าใช้จ่าย |
| 2026-12-08 | Run #271 (`47955155599`) JUnit: 394 tests, 2 failures, 0 skipped. Both failures were in DashSegmentDownloaderTest because Content-Range regex total length was non-capturing while parser read group 3; corrected to a capturing group in commit `e9fa6216`; the other 392 tests passed, including Audio post-prepare tamper regression. Run #274 pending for latest source and expanded QA workflow |
| 2026-12-08 | Run #274 (`47956543075`) Robolectric cache/pre-download passed; Lint, Debug Build and Unit Tests passed after fixing the DASH regex; full Android 16 instrumentation across all packages is IN_PROGRESS; final report pending |
| 2026-12-08 | Intermediate Run #275 (`47958418644`) on commit `13fac019` failed expanded instrumentation; it was superseded by additional WebView fixture and private-process test-runner fixes. Latest Run #282 (`47958865453`) on commit `941af8e0` is IN_PROGRESS |
| 2026-12-08 | Run #274 full Android 16 instrumentation: 42 tests, 12 failures (11 OnlineVideoBridgeEnhancementTest fixture/harness failures; 1 PrivateBrowsingIsolationTest cross-process ActivityScenario limitation). Fixed WebView fixtures, POST response mocks, JS injection ordering/diagnostics, and split private-process test execution through a dedicated test-only runner; Run #282 (`47958865453`) pending |
| 2026-12-08 | ปิด Phase 5 Direct Audio + DASH/MPD ในขอบเขต Source + Automated CI: SPEC-05A/SPEC-05B; commit `2db68613c0c7ce600aa2c53fa590fe062f813faf`; Run #254 (`47945418812`) ผ่าน Lint/Debug Build, 377 Unit Tests, 5 Android 16 Queue Instrumentation และ 15 WebView Diagnostic (0 failures/skips); artifacts uploaded; บันทึก `docs/research/PHASE-5-AUDIO-DASH-IMPLEMENTATION-ACCEPTANCE-2026-12-08.md`; Device Media Playback/Candidate Acceptance ย้ายไป Phase 6; ไม่มี PR merge, APK release, Keystore/Signing/Release workflow changes |
| 2026-12-08 | Phase 5 feasibility handover reviewed on branch head `fccdab2f5c32580ec030c4c6617d1ed32233b685`; reviewed owner-approved assessment `docs/research/PHASE-5-AUDIO-DASH-FEASIBILITY-TECHNICAL-ASSESSMENT-2026-12-08.md`, the 113,644,054-byte `RAIN-Research-Full.zip`, current Direct/HLS queue and Android/Media3 platform constraints; no app source/dependency/schema/manifest/release changes; implementation remains unauthorized pending owner decisions and a separately approved implementation SPEC |
| 2026-12-08 | Phase 4 closeout evidence synchronized: Run #170 (`47897372734`) on source commit `2fd228738903a7f2accbba171bdb3512569a2cba` passed Lint/Debug Build, 355 unit tests, 5 Android 16 queue tests and 15 WebView diagnostic tests (0 failures/skips); both verification artifacts are present; Acceptance Audit records the result; Task Manager Stop UI remains a separate Phase 6 device check; no PR merge, APK release, Keystore/Signing/Release workflow changes |
| 2026-12-07 | ปิด Download System Phase 3 (HLS Engine Improvements) ในขอบเขต Source Code และ Automated CI: เพิ่มการเลือก Variant/Rendition แบบ selected-only, authorized request context, package graph/sequence validation, fail-closed byte-range/discontinuity, FGS timeout-safe worker/storage shutdown; Phase 3 HLS CI และ Android 16 instrumentation/smoke test ผ่านบน commit `6435a17`; Device Acceptance ยังรอ Phase 6 |
| 2026-12-07 | เริ่ม Download System Phase 4 ตาม SPEC-04 หลัง CEO อนุมัติ Global Queue Concurrency = 2; สร้าง branch `feature/DEV-04-central-download-queue-uidt-20261207` จาก Phase 3 head และเพิ่ม baseline audit; ยังไม่อ้างว่า implementation/acceptance เสร็จ |
| 2026-12-07 | ตรวจ `RAIN-Research-Full.zip` และ RES-03D/RES-03E เพิ่มเติมสำหรับ Phase 4: ยืนยัน UIDT bridge ใน `defpackage/v22.java` และ `DownloadTransferService`; เทียบกับ Android UIDT lifecycle; เพิ่ม reference review และแก้ process-death recovery, HLS reauthorization retry, pending-player cancellation และ service lifecycle cleanup; CI/Android 16 instrumentation verification ยัง pending | 
| 2026-12-06 | ปิด RES-03A–RES-03F ในขอบเขต Static Analysis (รอ owner acceptance): เพิ่ม `docs/research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md`; รวม Browser/User Flow, Media Detection, HLS/DASH/quality evidence, Background Download/Recovery, Player/File Manager/Storage; RES-03D รายงานเชิงลึกแยกไฟล์; runtime unknowns คงไว้; RES-04 และ RES-05 ยังไม่เริ่ม |
| 2026-12-06 | ปิด RES-03D ในขอบเขต Static Analysis (รอ owner acceptance): เพิ่มรายงาน `docs/research/RES-03D-DOWNLOAD-ENGINE-STATIC-RESEARCH-2026-12-06.md`; บันทึก task hand-off, engine/service, Range/ETag, SQLite/state/recovery, queue/pool, naming/storage, HLS parser/segments และ FFmpegKit post-process; แยก runtime/obfuscated/DASH uncertainties |
| 2026-12-06 | รับและตรวจ `RAIN-Research-Full.zip`: 69,944 entries, CRC ผ่าน, 3 APK, 4 DEX, 24 ARM64 native libraries; เปรียบเทียบ Decompiled/Browser-Report พบ 19 คู่ต่างกัน; เพิ่มรายงาน `docs/research/RAIN-RESEARCH-ZIP-AUDIT-2026-12-06.md`; ไม่อัปโหลด APK/Source/Assets และไม่เปลี่ยนโค้ดแอป |
| 2026-12-06 | ตรวจ `si6.java`: ยืนยัน SQLite `rawQuery` สำหรับ lookup และ `SQLiteDatabase.update` สำหรับ metadata record ผ่าน `k41.d()`; schema/column และเส้นทางเขียนไฟล์จริงยังต้องตรวจ |
| 2026-12-06 | ตรวจ `k41.java`: ยืนยัน event dispatch ผ่าน `gu1` และ metadata record update/persistence ผ่าน `si6`; ปรับข้อสรุปว่า `k41.d()` ไม่ใช่หลักฐานของ Download Engine/byte transfer และอัปเดต RES-03D |
| 2026-12-06 | จัดทำ Master Development Plan ฉบับใหม่ รวมแผนพัฒนา ตารางติดตาม และกฎการอัปเดต |
| 2026-12-06 | ปรับปรุงเป้าหมายเป็น Full-Potential Download System เพิ่มรายละเอียด Media Detection, formats, HLS/DASH, Download Engine, Background Download, Player, File Manager และ Acceptance Criteria |
| 2026-12-06 | ยืนยัน UI เดิม: Neon Cyberpunk, Neon Pink/Cyan, Homepage ใช้ Google Search โดยไม่ใช้ Logo/Wordmark และเว้นพื้นที่ใต้ช่องค้นหา |
| 2026-12-06 | บันทึกผลวิจัยเบื้องต้นจาก Decompiled Source ของ All Video Downloader: WebView/DownloadListener, parsing flow, metadata routing และ HTTP probing; แยก Confirmed/Inference/Unknown และ next steps |


### Research update — 2026-12-06 (SQLite helper and native decoder)

- RES-03D remains `IN_PROGRESS`. Added evidence that `y61` is a singleton SQLiteOpenHelper (DB version 1, WAL enabled, schema executed in onCreate, empty onUpgrade) and that `si6` performs record lookup/update. Exact decoded schema and migration behavior remain unknown.
- Native decoder investigation: ARM64 split APK contains `libdtcore.so` (21,992 bytes). ELF64/AArch64 confirmed; exported JNI symbols include `decodeBytesNative`, `getAllJsonNative`, `stringTwistNative`, `JNI_OnLoad`, plus decode/read helpers. `w50.l()` dispatches to `decodeBytesNative` when the native library loads successfully.
- Native disassembly has now been inspected for decodeBytesNative, getAllJsonNative, stringTwistNative, decryptDataAndConvertToString and the Base64URL-style helper. Confirmed operations and unresolved questions are recorded in PHASE1-PRELIMINARY-FINDINGS.md.
- Confirmed native observations include a Base64URL alphabet, strstr/strchr checks, buffer/XOR operations, low-byte extraction from UTF-16 code units, a 16-bit-data/key-byte XOR loop, and a getAllJsonNative path using setjmp/longjmp plus readFile.
- Exact algorithms, key source, input/output contracts, file paths/content and Java call-site semantics remain unknown. No cryptographic strength, security property, JSON format or download byte-transfer capability is inferred from names or partial assembly.
- Research artifacts remain local to the Termux workspace; APK originals and project source/release configuration were not modified.
- Next evidence task: map native JNI calls to Java call sites and inspect the full decodeBytesNative branch logic, then continue SQLite schema verification.



### Research update — 2026-12-06 (Native decoder disassembly follow-up)

- Updated the All Video Downloader research report with disassembly evidence for lilllilili, decodeBytesNative, stringTwistNative, decryptDataAndConvertToString and getAllJsonNative.
- Confirmed Base64URL-style alphabet/table and decode helper call; decodeBytesNative also calls strstr/strchr and contains buffer/XOR operations. Exact input markers, key derivation and output contract remain unknown.
- Confirmed stringTwistNative extracts low bytes from UTF-16 code units before calling decryptDataAndConvertToString; the helper contains a loop XORing 16-bit data units with bytes from another buffer. This does not identify a standard cipher or establish security strength.
- Confirmed getAllJsonNative has setjmp/longjmp error handling and calls readFile on a non-null-input branch. The target path and actual file format remain unknown; function name alone does not prove JSON content.
- JNI function-table offsets are not assigned method names without mapping against JNI definitions and validating arguments. Android JNI reference: https://developer.android.com/ndk/guides/jni-tips
- RES-03 / native research remains IN_PROGRESS; RES-03D remains IN_PROGRESS. No implementation, PR merge, release workflow, signing material or APK was changed.
- The ZIP currently being created in Termux has not yet been received or inspected and is not counted as verified evidence.


### Research update — 2026-12-06 (Full research ZIP archive audit)

- The owner-provided `RAIN-Research-Full.zip` is now received and directly inspected. It is 113,644,054 bytes with 69,944 ZIP entries (65,745 files and 4,199 directory entries); ZIP CRC validation passed and no duplicate ZIP entry names were found.
- The archive contains `base.apk`, `split_config.arm64_v8a.apk` and `split_config.xxhdpi.apk`. The base APK contains four DEX files; the ARM64 split contains 24 native libraries. The decoded manifest records package `videoplayer.videodownloader.downloader`, version 2.0.1 / code 101, min SDK 32, target SDK 36 and compile SDK 37.
- `Decompiled` and `Browser-Report` each contain 32,863 files with identical relative-path inventories. SHA-256 comparison found 19 differing file pairs (11 third-party namespace paths and 8 `defpackage` paths); the 74 Java files under the application's package path are identical across both trees. Do not assume the two full source trees are interchangeable.
- The standalone `Native/lib/arm64-v8a/libdtcore.so` is 21,992 bytes and SHA-256-identical to the copy inside the ARM64 split. This audit adds a hash match, not a new decoder-algorithm finding.
- The archive contains no standalone `.db`, `.sqlite`, `.sqlite3`, `.wal`, `.m3u8` or `.mpd` files. This absence does not establish that the application lacks database or streaming-format support.
- Confirmed archive facts, inferences, unknowns, full extension inventory, APK/DEX/native inventory, limitations and next research priorities are recorded in [RAIN-RESEARCH-ZIP-AUDIT-2026-12-06.md](research/RAIN-RESEARCH-ZIP-AUDIT-2026-12-06.md).
- Historical note clarification: the earlier entry stating that the ZIP had not yet been received describes the state at that earlier point in time. It is superseded by this completed archive audit.
- RES-02 archive verification is complete. RES-03 and its research subtasks remain `IN_PROGRESS`; Phase 1 is not complete. Download byte-transfer, queue lifecycle, background recovery, HLS/DASH behavior, Player workflows and Chrome Android research remain to be evidenced.
- The ZIP, APKs, Decompiled Source and proprietary assets were not uploaded to the public repository. No application source, signing material, Release Workflow or APK was changed. PR #96 remains open and unmerged; no PR was merged and no Official APK was published.




### Phase 6 CI update — 2026-12-08

- Corrected `.github/workflows/phase4-download-queue.yml` (QA workflow only): explicitly reinstall target and test APKs after `connectedDebugAndroidTest` before validating the custom private-process instrumentation runner and executing the dedicated private-process cases.
- Moved all five Video Bridge repeat tests into the same KVM-enabled Main Job emulator session, preserving 10 iterations per test and collecting per-test runner/logcat output plus a repeat summary. Removed the separate repeat emulator job to avoid its missing KVM setup and second emulator boot.
- Added a narrow push trigger for `feature/DEV-04-opaque-origin-mutation-*` so the owner-approved negative Mutation Check can run; no general workflow trigger expansion.
- Tightened the Spec A opaque-origin regression fixture: it now creates an opaque top-level document with a nested inherited `about:blank` document, verifies both serialized origins are `null`, and asserts that no Player ID or Bridge message is produced.
- Workflow/source commits: `5a5f791e8c512ba85541b619c8debe45902e2875`, `280d882516a861c6c6a9e5febe20477862834384`, `7326e39a3d1f73c272c5fa09c416cb473acc0102`, `0fbe025d2b12c2f296c853bb1f7d7cc6a53a70e0`; Mutation branch validation counterparts `63eaa9fb651cceef9cec181f9a2ae614b7df8474`, `9408763fe4041e87d075bccafaaeeb618f54cd3e`, `dcdac62bbb4da012747d5c2ac7d3845f7ca237c0`, `3c52d485c916325baf75e77b43f1f024a330e296`.
- Latest CI validations: Run #300 (Mutation Check) and Run #301 (production branch) are pending; no result is claimed yet. Earlier #294/#295 runs use intermediate workflow revisions.
- No PR merge, Official APK/GitHub Release, Keystore/Signing Certificate/Application ID change, Release Workflow change, or real-device installation was performed.
- Follow-up: Runs #294/#295 exposed a POSIX-shell parsing failure in the emulator action script (`/usr/bin/sh: Syntax error: redirection unexpected`). The emulator script was converted end-to-end to POSIX shell (portable grep, no here-strings/arrays/`[[ ]]`/`local`/`PIPESTATUS`, repeat Gradle status captured through `if` and output files). Latest source validations #304 (production) and #305 (mutation) are queued; no success is claimed yet. Commits `9ecbfb6001c6539055f25a0bc36e77bd01f1fa48`, `eafb981d78d8143e96b1bc92c84a5d29457d7cc5`, `46d082e3aa671cb6fe549a2ae0c9965efd5aef51`, `17657bc4cd44125c3efb7bc48038c781a4868570`.

## 14. Download System Repair Roadmap Status

ส่วนนี้ติดตาม Download System Repair Roadmap แยกจาก DEV-01–DEV-14 ใน Main Tracker เพื่อไม่ให้ Task ID ของงาน Browser UI/Tab Management ปะปนกับ Phase ของ Download Engine โดยยึด ARC-01 และ SPEC-01–SPEC-06 ที่ได้รับอนุมัติเป็นกรอบงาน (เอกสารชุดดังกล่าวยังอยู่บน branch `docs/download-system-repair-roadmap-20261206`; ไม่มีการ Merge branch หรือ PR ในการอัปเดตนี้)

| Phase | งาน | สถานะ | หลักฐาน / ขอบเขต |
|---|---|---|---|
| 1 | Detection to Download Integration | DONE | ปิดตาม SPEC-01 |
| 2 | Direct Video Download and Authorized Session Context | DONE | ปิดตาม SPEC-02; Direct Audio ไม่รวมใน Phase 2 |
| 3 | Improve Existing HLS Engine | DONE (SOURCE + AUTOMATED CI) | Branch `feature/DEV-03-hls-engine-improvements-20261207`; commit `6435a173a362d24a7e57f2574711a9aa6b661d6e`; Phase 3 HLS CI #47732418969 และ Android Build #47732419050 ผ่าน รวม Android 16 instrumentation และ install-launch smoke test |
| 4 | Central Download Queue / UIDT | DONE (SOURCE + CI) | Global Queue Concurrency = 2; branch `feature/DEV-04-central-download-queue-uidt-20261207`; shared persistent Direct + HLS queue, transactional CAS, deduplication, leases/generation, stable FIFO, pause/resume/cancel/retry, process/reboot recovery, UIDT/notifications, credential redaction and additive SQLite migration; runs #167/#168/#169 and additional Run #170 passed; Run #170: 355 unit tests, 5 Android 16 queue tests and 15 WebView diagnostic tests, all with 0 failures/skips; artifacts uploaded; Acceptance Audit `docs/research/PHASE-4-CENTRAL-QUEUE-ACCEPTANCE-AUDIT-2026-12-07.md`; physical-device Task Manager Stop check remains separate for Phase 6; standalone SPEC-04 file remains a documented non-blocking gap; no PR merge or APK release |
| 5 | Direct Audio and DASH/MPD | DONE (SOURCE + AUTOMATED CI) | SPEC-05A + SPEC-05B implemented on `feature/DEV-04-central-download-queue-uidt-20261207`; final commit `2db68613c0c7ce600aa2c53fa590fe062f813faf`; Run #254 (`47945418812`) passed Lint/Debug Build, 377 unit tests, 5 Android 16 queue instrumentation tests and 15 WebView diagnostic tests (0 failures/skips); acceptance evidence: `docs/research/PHASE-5-AUDIO-DASH-IMPLEMENTATION-ACCEPTANCE-2026-12-08.md`; real-device media playback and Candidate acceptance remain Phase 6; no PR merge, Official APK, signing or release-workflow changes |
| 6 | Integration, Automated QA and Regression | IN_PROGRESS (AUTOMATED QA) | Owner อนุมัติ Spec A/B แล้วและ Implement แล้ว: A predicate `8e563cf18988436fe8e90e4c7ded76e6acf8f10d`; fixture/test follow-ups `5b19548d4bc8a5ccabe83d8deb240bba24acb1f7`, `73d79056e7658d619b691cf6653788d27a8b6eee`. B XHR getter `d6d2c81dd61c6ffea27ef2c20c1058953ad3d08b`; strict URL/MIME/path validation `82b4fefa7b88d8da724836af1e70be937d2f85f9`; test coverage `73cddbf7e08eff8b740cfd823391d291f8b799b0`. CI #47977328516: lint/build และ 394 unit tests ผ่าน; Android instrumentation 47 tests = 45 passed / 2 failed (opaque-parent fixture แก้แล้ว; XHR exact-response เป็น baseline ที่รอ Spec B). Repeat job boot preflight ล้มก่อนเริ่ม tests. CI #47978056209 (B) ยัง in progress; #47978614679 (fixture correction) pending; ยังไม่มีผล CI ครอบคลุม latest branch HEAD `687ead17034c2ebbc713dd3349284e52087c6545`. ต้องรอ Full CI green และ 3 consecutive green full CI runs; Candidate รออนุมัติ target version (installed 0.1.9/code 10). ไม่ Merge PR/ไม่เผยแพร่ Official APK/ไม่เปลี่ยน Keystore, Signing Certificate หรือ Release workflow |

**Phase 3 boundaries:** ไม่มีการ Merge PR, ไม่มี Candidate/Official APK หรือ GitHub Release, ไม่มีการเปลี่ยน Application ID, Keystore, Signing Certificate หรือ `.github/workflows/android-release.yml`; ไม่มี UIDT/global queue migration, Direct Audio หรือ DASH/MPD implementation ใน Phase 3. การทดสอบบนมือถือจริงยังแยกไว้ใน Phase 6 และไม่ถูกนับเป็นงาน CI.


- 2026-12-08 | QA-06-08 diagnostic scope refined: split into QA-06-08a (same-origin iframe/srcdoc boundary) and QA-06-08b (XHR Blob association); retain the original five failing tests unchanged and enabled; add Origin/predicate snapshots, 250ms iframe sampler, early iframe-load/error capture, same-origin real-src control and XHR post-send listener-order control; remove delayed Lookup retry proposal; no Production Code/security behavior change or Spec approval implied. Diagnostic CI pending.


- 2026-12-08 | Phase 6 Diagnostic CI #287 completed: 394 unit tests and isolated WebView 15/15 passed; Android 16 instrumentation 43 tests (38 pass, 5 original failures, 0 skipped), including passing same-origin real-src iframe and XHR post-send listener controls. Evidence supports drafting separate Same-origin predicate and XHR Blob association Specs; both are DRAFT — WAITING FOR OWNER APPROVAL. Repeat job failed before test execution from Emulator/ADB boot timeout. No Production Code, Release workflow, signing or security policy change; no PR merge or APK publication.
