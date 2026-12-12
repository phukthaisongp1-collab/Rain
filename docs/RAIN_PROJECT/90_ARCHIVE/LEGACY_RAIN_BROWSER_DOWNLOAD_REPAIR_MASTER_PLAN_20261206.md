# RAIN Browser — Master Development Plan

เอกสารนี้เป็น Single Source of Truth สำหรับเป้าหมาย แผนซ่อม/พัฒนาระบบดาวน์โหลด สถาปัตยกรรม ข้อกำหนดทางเทคนิค ตารางติดตามงาน และกฎการอัปเดต RAIN Browser

> สถานะเอกสาร: ปรับแผนหลักเป็น Download System Repair Roadmap โดยอ้างอิงผลตรวจ Source Code จริง
> หลักการ: ตรวจหลักฐาน → Architecture Blueprint → Technical Specification → ขออนุมัติ → พัฒนา → CI/QA → Candidate Verification → Device Acceptance → ขออนุมัติ Release
> ห้ามเริ่ม implementation ก่อน Architecture Blueprint และ Technical Specification ของขอบเขตนั้นได้รับอนุมัติจากเจ้าของโครงการ
> แผนนี้แทนลำดับงานพัฒนาเดิม แต่ไม่ได้ยกเลิกกฎโครงการ กฎการอัปเดต ขั้นตอน Candidate/Release หรือกฎการทดสอบในหัวข้อ 8–12

## 1. เป้าหมายและขอบเขตโครงการ

- พัฒนา RAIN Browser ต่อจาก Repository เดิม `phukthaisongp1-collab/Rain` และรักษา Git history เดิม
- เป้าหมายหลักของรอบแผนนี้คือทำให้ระบบดาวน์โหลดของ RAIN ทำงานครบตามความสามารถที่ได้รับอนุมัติ โดยเริ่มจากการเชื่อม Detection เข้ากับ Download Flow และแก้ Direct/HLS ที่มีอยู่ก่อน
- รักษา Browser Core, WebView, Website Online Playback, Offline Player, Video Library และ Security Policy เดิม เว้นแต่ Specification ที่ได้รับอนุมัติระบุการเปลี่ยนแปลงอย่างชัดเจน
- ไม่เขียน HLS Engine ใหม่ทั้งหมด ให้ตรวจและนำ Parser, HTTP Client, Segment Downloader, Package Downloader, Service, Recovery และ Validator ที่มีอยู่กลับมาใช้/ปรับปรุงตามหลักฐาน
- ไม่สร้าง Central Queue หรือ Download Engine แบบใหม่ก่อน ARC-01 และ SPEC ที่เกี่ยวข้องได้รับอนุมัติ
- แยกสถานะ Detect, Select, Download, Assemble/Remux, Validate และ Playback ออกจากกัน การตรวจพบสื่อไม่ได้หมายความว่าดาวน์โหลดหรือเล่นได้เสมอ
- ใช้เครื่องมือและบริการฟรีเป็นหลัก เว้นแต่เจ้าของอนุมัติค่าใช้จ่าย
- ทำงานตาม Source Code และเอกสารบน `main` ที่ตรวจสอบล่าสุด ไม่ใช้ branch เก่าหรือ PR เก่าเป็นฐานโดยไม่ตรวจความแตกต่างก่อน

### 1.1 ขอบเขตที่รวมในแผน

- Media Detection และ Candidate Aggregation
- Media metadata, MIME/type classification และ User Selection
- Direct Video/Audio Download
- Authorized Request Context สำหรับ Cookie/Session/Headers ที่ผู้ใช้มีสิทธิ์ใช้
- HLS/M3U8 ที่มีอยู่และการปรับปรุง Quality/Rendition/Resume
- Central Download Queue และ lifecycle
- Background execution และ recovery ตามข้อจำกัด Android
- Audio formats และ MPEG-DASH/MPD ตามผล feasibility และสิทธิ์การเข้าถึง
- Download Manager, Library, integrity validation และ Offline Player integration
- Automated tests, CI, Candidate verification และ Device Acceptance ตามกฎเดิม

### 1.2 สิ่งที่ไม่อยู่ในขอบเขตหรือห้ามทำ

- ห้าม bypass DRM, SAMPLE-AES หรือระบบป้องกันเนื้อหา, Paywall, Authentication, Access Control หรือข้อจำกัดที่เจ้าของเว็บไซต์กำหนด
- ห้ามดึงข้อมูลจากบัญชี/พื้นที่ที่ผู้ใช้ไม่มีสิทธิ์เข้าถึง
- ห้ามปิดหรือทำลาย Website Online Playback
- ห้ามลบหรือแทนที่ Offline Player, Video Library หรือ Browser Core
- ห้ามส่งต่อ Cookie, Authorization หรือ token ไปยังคนละ Origin โดยไม่มีสิทธิ์และการตรวจสอบที่ชัดเจน
- ห้ามบันทึก Secret, Cookie, Token หรือ Signed URL เต็มค่าใน log/report
- ห้ามลด URL/Network/File/Container security policy เพื่อทำให้การดาวน์โหลดผ่าน
- ห้ามเพิ่มฟีเจอร์นอกเหนือจาก Specification ที่ได้รับอนุมัติ

## 2. Source Code Audit Baseline

ผลตรวจ Source Code ที่ใช้วางแผนนี้อ้างอิง Repository `main` ณ commit `e75e82a570e8817ed6121543e354e56bc1ec9eee` และไฟล์ระบบที่เกี่ยวข้องกับ Manifest, MainActivity, Media Detection, Download Coordinator, HLS Engine, Validators, Repository, Library และ Offline Player

### 2.1 ปัญหาที่ตรวจพบ

1. **Detection ไม่ได้เชื่อม Download Flow โดยตรง** — Detection Pipeline มีหลาย Strategy แต่ callback ที่พบใน MainActivity เชื่อมไป Online/RAIN Player เป็นหลัก ขณะที่ Manual Detection เป็นอีกเส้นทางหนึ่ง
2. **Direct Detection จำกัดชนิดสื่อ** — เส้นทาง Direct ใน MainActivity จำกัด MP4/WebM ทำให้ Audio และ Media MIME อื่นไม่เข้าสู่ flow อย่างครบถ้วน
3. **ยังไม่มี Candidate Aggregation/Selection กลาง** — ยังต้องรวมผล Detection, deduplicate, ตรวจ metadata และให้ผู้ใช้เลือกก่อนสร้าง Download Task
4. **Direct Download ขาด Request Context** — Download Coordinator ใช้ Android DownloadManager และยังไม่รับ Cookie/Session/Request Headers จาก WebView Candidate อย่างครบถ้วน
5. **Signed URL และ Security Policy ต้องออกแบบร่วมกัน** — Validator ปัจจุบันมีการปฏิเสธ sensitive query parameters รวมถึง token/signature บางชนิด ต้องแก้เฉพาะด้วย authorization-aware validation ห้ามลบ policy ทิ้ง
6. **HLS มี Engine อยู่แล้วแต่ flow ยังไม่ครบ** — มี Parser, HTTP Client, Segment/Package Downloader, Service, Recovery และ Validator แต่ User Quality Selection และ Rendition mapping ยังต้องตรวจ/ปรับปรุง
7. **Direct กับ HLS ยังไม่มี Queue Lifecycle กลาง** — lifecycle, pause/resume/retry/cancel และ recovery ยังแยกกัน
8. **ยังไม่พบ DASH/MPD Download Engine ที่ทำงานจริงจาก Source Audit**
9. **ยังไม่พบ Audio Download Engine แยกที่ครอบคลุมตามเป้าหมาย**
10. **Integrity/Playback Compatibility ยังต้องแยกความรับผิดชอบ** — ความสำเร็จของ download ต้องไม่ขึ้นกับการที่ Player รองรับไฟล์นั้นเพียงอย่างเดียว

### 2.2 Existing Components ที่ต้องประเมินและรักษา

- `VideoDetectionPipeline.kt` และ Detection Strategies
- `MainActivity.kt` และ WebView media/network observation integration
- `VideoDownloadCoordinator.kt` และ Download Policy
- HLS Parser, HTTP Client, Segment Downloader, Package Downloader และ HLS Service
- `VideoSourceValidator.kt`, `VideoContainerValidator.kt`, `ManagedVideoPathPolicy.kt`
- `VideoRepository.kt`, `VideoLibraryActivity.kt` และ persistence/recovery paths
- `VideoPlayerActivity.kt` และ Offline Player integration

ห้ามตีความรายการนี้เป็นคำสั่งให้เปลี่ยนทุกไฟล์ ต้องระบุไฟล์/contract ที่ต้องแก้จริงใน Technical Specification ก่อน implementation

## 3. Target Architecture — Draft for Approval

```text
RAIN Browser / WebView
        |
        v
Media Detection Strategies
        |
        v
Candidate Aggregator + Deduplication + Metadata
        |
        v
User Selection + Authorization/Request Context
        |
        v
Central Download Queue (persistent state machine)
        |
        +--> Direct Video/Audio Engine
        +--> Existing HLS Engine (improve and reuse)
        +--> DASH Engine (after feasibility/spec approval)
        |
        v
Integrity / Container / Storage Validation
        |
        v
Download Library / Offline Player
```

หลักการเชื่อมต่อ:

- Online Playback และ Offline Playback เป็นคนละ flow; การตรวจพบสื่อหรือเริ่มดาวน์โหลดต้องไม่หยุด/เปลี่ยน Website Online Playback โดยไม่ผ่าน Specification ที่อนุมัติ
- Detection ส่ง Candidate metadata และ request context ที่ผ่าน policy ไปยัง Aggregator ไม่เรียก Player เป็นปลายทางแทน Download Flow
- ผู้ใช้ต้องเลือก Candidate/Quality ก่อนเริ่มดาวน์โหลด เว้นแต่ Specification ระบุกรณีที่อนุญาตให้เริ่มอัตโนมัติ
- Queue เป็นเจ้าของสถานะงานดาวน์โหลด ส่วน Engine แต่ละชนิดรับผิดชอบ byte/segment transfer และรายงาน progress/result กลับ Queue
- Download completion, integrity validation, container validation และ playback readiness ต้องเป็นสถานะที่แยกกัน
- Architecture นี้เป็น Draft เท่านั้น ต้องผ่าน ARC-01 และได้รับอนุมัติก่อนสร้าง implementation

## 4. Download System Requirements and Acceptance

### 4.1 Detection and Candidate Aggregation

- รวม Candidate จาก Detection Strategies และ Manual Detection โดยไม่ทำให้เกิดรายการซ้ำ
- รองรับ Direct Video, Audio, HLS และ DASH candidate ตามความสามารถที่ตรวจพบจริง
- เก็บ MIME, URL reference, origin, source page, request method, safe headers, size, duration, resolution, codecs และ representation metadata เฉพาะเมื่อมีหลักฐาน
- แยก Available, Unsupported, Expired, Requires Authentication และ Blocked by Policy
- Secret values ต้อง redacted ใน UI diagnostics/logs
- แยก Candidate detection จาก Player handoff อย่างชัดเจน

### 4.2 Direct Video and Audio

- รองรับ direct media formats ที่ระบุใน approved compatibility matrix เช่น MP4, WebM, MP3, AAC และ M4A
- ตรวจ HTTP status, MIME, content length, Range support, ETag/Last-Modified และ redirect behavior
- รองรับ pause/resume เฉพาะเมื่อ server และรูปแบบไฟล์รองรับอย่างถูกต้อง
- รองรับ retry, cancellation, duplicate handling, safe filename และ storage failure
- ตรวจสอบผลลัพธ์และไฟล์ไม่สมบูรณ์ก่อนแสดง Completed
- ไม่สรุปว่า extension อย่างเดียวเป็นหลักฐานชนิดไฟล์ ต้องตรวจ response metadata และ content ตามความเหมาะสม

### 4.3 Authorized Request Context and Security

- ออกแบบ Request Context ที่จำกัดตาม origin, lifetime และขอบเขตของงานดาวน์โหลด
- ใช้ Cookie/Session/Referer/Headers เฉพาะเมื่อได้มาจาก WebView context ที่ผู้ใช้เข้าถึงได้และ policy อนุญาต
- ตรวจ redirect ทุก hop และไม่ส่ง credential ข้าม origin โดยอัตโนมัติ
- แยก signed URL ที่ถูกต้องจาก URL อันตรายด้วย validation ที่ตรวจ host, scheme, origin, redirect, expiry/response และ request context; ห้ามแก้ด้วยการอนุญาต sensitive query ทุกกรณี
- คงการป้องกัน localhost/private network, embedded credentials, unsupported schemes และ unsafe redirects
- redact secret ใน logs, crash reports และ persisted diagnostics
- ไม่ bypass authentication หรือสร้างสิทธิ์ที่ผู้ใช้ไม่มี

### 4.4 HLS / M3U8

- นำ HLS Engine เดิมมาใช้และปรับปรุง ไม่เขียนใหม่โดยไม่มีเหตุผลจาก Audit/Blueprint
- แสดง Master Playlist variants และให้ผู้ใช้เลือก Quality/Representation
- map Audio/Subtitle Renditions กับ Variant ตาม Group ID และ URI
- ส่ง Request Context เฉพาะที่ปลอดภัยและจำเป็นสำหรับ Playlist/Segment
- รองรับ VOD download, segment ordering, initialization/map, byte-range และ recovery ตาม capability ที่อนุมัติ
- ตรวจ playlist/segment/package integrity ก่อน finalize
- DRM/SAMPLE-AES หรือ protected key/license flow ต้อง fail closed และไม่ถอดรหัส/ข้ามการป้องกัน

### 4.5 Central Queue and Background Execution

- มี persistent state machine ที่ระบุ Queued, Preparing, Downloading, Paused, Retrying, Verifying, Completed, Failed และ Canceled ตามความจำเป็น
- รองรับ concurrency limit, queue ordering, pause/resume/retry/cancel และ process-death recovery
- ป้องกัน task ซ้ำ, race condition, state corruption และ partial files ที่ถูกแสดงว่าสำเร็จ
- แยก Engine adapter จาก Queue orchestration
- เลือก Android background API หลังเปรียบเทียบ DownloadManager, Foreground Service, WorkManager และ User-Initiated Data Transfer Job ตาม Android version/ข้อจำกัดจริง
- ห้ามเลือก API หรือเปลี่ยน Service lifecycle ก่อน ARC-01/SPEC ได้รับอนุมัติ

### 4.6 DASH / MPD and Extended Formats

- ศึกษา MPD parsing, Period, AdaptationSet, Representation, initialization/media segments, timing, audio/video mapping และ mux/remux requirements
- ตรวจ feasibility, supported encryption/DRM boundaries, codecs และ container compatibility
- Audio engine ต้องแยกประเภท/metadata และใช้ Queue ร่วมกัน
- เพิ่ม format เฉพาะเมื่อมี evidence, implementation specification และ test coverage
- หาก format/stream ไม่รองรับ ให้แสดง Unsupported พร้อมเหตุผล ไม่สร้างไฟล์ผิดพลาด

### 4.7 Library and Offline Player

- ใช้ VideoRepository/Library/Offline Player ที่มีอยู่เป็นฐาน
- Download success ต้องไม่ถูกปฏิเสธเพียงเพราะ Player ไม่รองรับ codec/container
- Player readiness ต้องตรวจแยกจาก transfer/integrity status
- รักษาการเล่นไฟล์เดิมและ data compatibility; migration ต้องมี specification และ regression tests
- ไม่เปลี่ยน Website Online Playback behavior ในงาน Download System โดยไม่มี approval

### 4.8 Acceptance Criteria

แต่ละ capability จะถือว่าผ่านเมื่อมี Specification และ testable evidence อย่างน้อย:

- Detection candidate ถูกส่งถึง Aggregator และแสดงรายการที่ deduplicate แล้ว
- ผู้ใช้เลือก media/quality แล้วสร้าง Download Task ได้ถูกต้อง
- Direct media ดาวน์โหลดได้พร้อมตรวจ HTTP/MIME/size/integrity
- Request Context ใช้ได้เฉพาะ authorized origin และไม่รั่ว credential เมื่อ redirect
- HLS quality/rendition selection, segment download, recovery และ package validation ผ่านกรณีที่ระบุ
- Queue state, concurrency, pause/resume/retry/cancel และ recovery ไม่ปะปนกัน
- Audio/DASH ผ่านเฉพาะ formats ที่อยู่ใน approved compatibility matrix
- Library แสดงไฟล์และสถานะจริง; Offline Player เล่นไฟล์ที่รองรับได้
- Existing browser, Online Playback, Offline Player, storage และ security regressions ผ่าน
- ทุกข้อจำกัดที่ไม่รองรับถูกบันทึกและไม่แสดงผลสำเร็จปลอม

## 5. Six-Phase Download System Repair Roadmap

### Phase 1 — Detection to Download Integration (P0)

เป้าหมาย: เชื่อม Detection ที่มีอยู่เข้ากับ Candidate Aggregator, User Selection และ Download Task โดยไม่กระทบ Online Playback

งาน:
1. ทำ flow map ของ Detection Strategies, Manual Detection และ callback ใน MainActivity
2. กำหนด Candidate data contract และ deduplication key
3. รวม direct/HLS/audio/manifest candidates ที่ตรวจพบได้ตามจริง
4. แยก Online Player handoff ออกจาก Download selection
5. สร้าง/เชื่อม UI selection entry point ตาม UX specification
6. ตรวจ MIME/metadata และป้องกัน candidate ที่ไม่ปลอดภัย
7. ส่ง Candidate ที่ผู้ใช้เลือกเข้าสู่ Download Coordinator/Queue adapter
8. เพิ่ม unit/integration tests สำหรับ detection, deduplication, selection และ playback regression

Deliverables:
- Detection Flow Map
- Candidate Contract
- Approved Technical Specification
- Detection-to-Download Integration
- Automated Test Evidence

Exit criteria:
- Candidate ที่รองรับปรากฏในรายการเลือก
- Candidate ซ้ำถูกรวมอย่างถูกต้อง
- การเลือก candidate สร้าง task ที่ถูกต้อง
- Website Online Playback ยังทำงานตามเดิม

### Phase 2 — Direct Download and Authorized Session Context (P0)

เป้าหมาย: ทำให้ Direct Video download ทำงานกับ public และ authorized sources โดยไม่รั่ว session/credentials (ตาม owner scope override: Direct Audio ย้ายไป Phase 5)

งาน:
1. ตรวจ DownloadManager path และข้อจำกัดการควบคุม lifecycle
2. ออกแบบ Authorized Request Context และ safe header allowlist
3. จัดการ Cookie/Session/Referer ตาม origin และสิทธิ์ของ WebView
4. ตรวจ redirect ทุก hop และ strip credentials เมื่อเปลี่ยน origin
5. ปรับ URL validation ให้ไม่ reject signed URL ที่ถูกต้องแบบเหมารวม แต่ต้องคง SSRF/private-network/unsafe-scheme protection
6. ตรวจ HTTP status, MIME, Range, ETag, Last-Modified, content length และ expired URL
7. รองรับ progress, cancellation, retry และ resume เมื่อ server รองรับ
8. เพิ่ม security tests สำหรับ token redaction, redirect, origin isolation และ private network rejection

Deliverables:
- Request Context Security Design
- Direct Download Specification
- Direct Video implementation slice เท่านั้น; Direct Audio อยู่ Phase 5
- Security and HTTP Test Evidence

Exit criteria:
- Direct media ที่อนุญาตดาวน์โหลดได้จริง
- Credentials ไม่รั่วข้าม origin หรือ logs
- URL/network security regression ผ่าน
- ไฟล์ไม่สมบูรณ์ไม่ถูก mark Completed

### Phase 3 — Improve Existing HLS Engine (P1)

เป้าหมาย: ปรับ HLS engine เดิมให้รองรับ user selection, rendition mapping และ recovery ที่ระบุใน Specification

งาน:
1. Trace HLS detection → playlist registry/parser → package/segment downloader → service → repository/library
2. เพิ่ม Master Playlist variant selection ก่อนเริ่มดาวน์โหลด
3. map AUDIO/SUBTITLES renditions กับ selected variant ตาม manifest metadata
4. ใช้ Authorized Request Context อย่างปลอดภัยกับ playlist/segment requests
5. ตรวจ byte-range, initialization map, discontinuity และ playlist feature support
6. ปรับ pause/resume/recovery และ package integrity ตาม compatibility matrix
7. ปฏิเสธ DRM/protected flows แบบ fail closed
8. เพิ่ม HLS regression, parser, package, recovery และ request-header tests

Deliverables:
- HLS Capability Matrix
- HLS Technical Specification
- Quality/Rendition Selection
- HLS Regression and Recovery Evidence

Exit criteria:
- ผู้ใช้เลือก variant/rendition ที่รองรับได้
- package มี playlist/segments ที่ครบและผ่าน validation
- recovery ไม่ข้ามหรือสร้างข้อมูลเสียหาย
- DRM/protected flows ไม่ถูก bypass

### Phase 4 — Central Download Queue and Lifecycle (P1)

เป้าหมาย: รวม Direct และ HLS lifecycle ไว้ภายใต้ Queue กลาง โดย Engine ยังคงแยกตามชนิดสื่อ

งาน:
1. กำหนด persistent queue model และ state machine
2. กำหนด Engine adapter contract สำหรับ Direct/HLS และ future Audio/DASH
3. รวม enqueue, concurrency, progress, pause, resume, retry, cancel และ completion
4. จัดการ process death, reboot/recovery และ stale tasks
5. จัดการ network/storage constraints, duplicate tasks และ atomic file state
6. เลือก Android background execution API จาก evidence ของ Android versions ที่รองรับ
7. แยก transfer completion, integrity validation และ player readiness
8. เพิ่ม queue concurrency/race/recovery tests

Deliverables:
- Queue Architecture and State Machine
- Queue/Engine Adapter Specification
- Central Queue Implementation
- Lifecycle and Recovery Test Evidence

Exit criteria:
- Direct/HLS ใช้ queue state contract เดียวกัน
- pause/resume/retry/cancel ทำงานตาม capability
- process recovery คืนสถานะได้โดยไม่ corrupt
- queue concurrency ไม่ทำให้ task สลับสถานะหรือไฟล์ปะปน

### Phase 5 — Audio and DASH/MPD Engines (P2)

เป้าหมาย: เพิ่ม Audio และ DASH ตาม evidence และ compatibility ที่อนุมัติ โดยใช้ Central Queue

งาน:
1. จัดทำ Audio format/detection/metadata matrix
2. เพิ่ม Audio Engine สำหรับ format ที่อนุมัติ เช่น MP3/AAC/M4A
3. จัดทำ DASH MPD capability/compatibility matrix
4. ออกแบบ MPD parser, Period/AdaptationSet/Representation และ segment timeline
5. รองรับ initialization/media segments และ audio/video mapping ตามที่อนุมัติ
6. ระบุ mux/remux requirements และ validate output
7. ใช้ Central Queue และ Library/Offline Player integration
8. เพิ่ม parser/engine/integrity/playback compatibility tests

Deliverables:
- Audio and DASH Compatibility Matrix
- Audio/DASH Technical Specifications
- Approved Engine Implementations
- Format-specific Test Evidence

Exit criteria:
- รองรับเฉพาะ format/stream ที่อยู่ใน approved matrix
- output integrity ผ่าน และ playback result แยกจาก download result
- protected/DRM streams ไม่ถูก bypass
- unsupported formats แสดงเหตุผลชัดเจน

### Phase 6 — End-to-End Integration, QA and Candidate

เป้าหมาย: ยืนยันเส้นทาง Detection → Selection → Queue → Engine → Integrity → Library → Offline Player และเตรียม Candidate ตาม workflow เดิม

งาน:
1. integration tests สำหรับ Direct, HLS, Audio และ DASH ที่ implement แล้ว
2. multi-download, queue, concurrency, pause/resume/retry/cancel tests
3. session, redirect, expired URL, origin isolation และ security tests
4. Android background execution, process death และ recovery tests
5. Library, file naming, storage, integrity และ Offline Player regression
6. Browser Core, website playback, tabs, permissions และ existing features regression
7. lint, unit tests, instrumentation และ CI บน exact candidate commit
8. สร้าง Candidate APK ผ่าน Release/build workflow เดิม โดยไม่เปลี่ยน workflow
9. ตรวจ application ID, versionCode/versionName, SHA-256 และ signing certificate
10. หลัง Candidate ผ่าน verification แล้วจึงติดตั้ง update ทับแอปเดิมและเริ่ม Device Acceptance ตามหัวข้อ 8–9
11. แยก GitHub/CI completion กับ Device Acceptance status
12. ส่งรายงานและรอ owner approval สำหรับ Official Release

Deliverables:
- End-to-End Integration Report
- Automated QA and Regression Report
- Compatibility Matrix Results
- Candidate APK Artifact
- Version/Identity/Signing/SHA-256 Verification Report
- Device Acceptance Report (หลังติดตั้ง Candidate เท่านั้น)

Exit criteria:
- ทุก implemented capability ผ่าน approved acceptance criteria
- ไม่มี critical security/data-loss/regression issue
- CI ผ่านบน exact candidate commit
- Candidate identity/signing/version ผ่าน
- Device Acceptance ทำหลังติดตั้ง Candidate เท่านั้น
- Official Release ยังคงรอ owner approval

## 6. System Breakdown and Dependency Order

| ลำดับ | ระบบ | Phase | Dependency | ผลลัพธ์ |
|---:|---|---:|---|---|
| 1 | Detection Flow Audit / Candidate Contract | 1 | Source audit | Candidate data contract |
| 2 | Candidate Aggregator / Deduplication | 1 | 1 | Unified candidate list |
| 3 | User Media/Quality Selection | 1, 3 | 1–2 | Explicit user selection |
| 4 | Direct Download / Request Context | 2 | 1 | Authorized direct transfer |
| 5 | Existing HLS Engine Improvements | 3 | 1, 2 | Selected HLS package |
| 6 | Central Download Queue | 4 | 1–3 | Unified lifecycle |
| 7 | Audio Engine | 5 | 4 | Audio downloads |
| 8 | DASH/MPD Engine | 5 | 4 | Permitted DASH downloads |
| 9 | Integrity / Storage / Library integration | 2–6 | Existing repositories | Verified local assets |
| 10 | Offline Player integration | 6 | Existing Player | Supported offline playback |
| 11 | Android Background Execution / Recovery | 4, 6 | Queue architecture | Background lifecycle |
| 12 | E2E QA / Candidate Verification | 6 | Implemented phases | Candidate evidence |

## 7. Task Tracking

### Status Definitions

- `DONE`: มี deliverable/evidence ที่ตรวจสอบได้
- `IN_PROGRESS`: กำลังดำเนินการ
- `NOT_STARTED`: ยังไม่เริ่ม
- `WAITING_APPROVAL`: รอเจ้าของอนุมัติ
- `BLOCKED`: ติดข้อจำกัดหรือขาดข้อมูล
- `DEVICE_TEST_PENDING`: งานพัฒนา/CI พร้อมแล้ว แต่รอ Candidate ใหม่ติดตั้งบนมือถือก่อนทดสอบจริง

### Main Tracker

| ID | งาน | สถานะ | Deliverable / หมายเหตุ |
|---|---|---|---|
| GOV-01 | ยืนยันใช้ Repository เดิมและรักษา Git history | DONE | โครงการกำหนดแล้ว |
| GOV-02 | กำหนดเป้าหมาย Full-Potential Download System | DONE | ใช้ reference research และ source audit เป็นฐาน |
| GOV-03 | กำหนด App Identity, Signing, Release และ Device Testing constraints | DONE | คงกฎหัวข้อ 8–9 |
| RES-01 | เตรียม APK/JADX research workspace | DONE | หลักฐานใน research workspace |
| RES-02 | ตรวจ ZIP/APK/DEX/Native/source inventory | DONE | รายงาน `docs/research/RAIN-RESEARCH-ZIP-AUDIT-2026-12-06.md` |
| RES-03 | All Video Downloader static research | IN_PROGRESS | RES-03A–F static analysis เสร็จแต่รอ owner acceptance; runtime unknowns ยังเหลือ; PR #96 ยัง OPEN/ห้าม merge |
| RES-03A–F | Browser flow, detection, formats/HLS/DASH, engine, background, Player/Library research | DONE (STATIC; OWNER ACCEPTANCE PENDING) | รายงาน `docs/research/RES-03A-F-ALL-VIDEO-DOWNLOADER-STATIC-RESEARCH-2026-12-06.md`; ไม่ใช่ runtime proof |
| RES-04 | Chrome Android reference research | NOT_STARTED | ไม่ block download repair phases เว้นแต่ dependency ชัดเจน |
| RES-05 | Consolidated Evidence Map / gap mapping | IN_PROGRESS | RES05-01..09 available evidence reviewed; overall ยังไม่ปิดเพราะ runtime/acceptance mapping/owner acceptance |
| AUDIT-01 | ตรวจ Source Code จริงของ RAIN Download/Detection/HLS/Library/Player | DONE | Baseline commit `e75e82a570e8817ed6121543e354e56bc1ec9eee`; findings อยู่หัวข้อ 2 |
| ARC-01 | Architecture Blueprint สำหรับ Download System | APPROVED | CEO อนุมัติ ARC-01, ADR-01..09 และ UIDT direction เมื่อ 2026-12-06 |
| SPEC-01..06 | Technical Specifications และ Acceptance Criteria แยก Phase 1–6 | APPROVED | CEO อนุมัติ SPEC-01 ถึง SPEC-06 เมื่อ 2026-12-06; implementation ต้องเรียงตาม dependency/gates |
| DEV-01 | Phase 1 — Detection to Download Integration | DONE | Merged PR #101, merge commit `db63d65c7bceb07baeb306c4678a7523ef40ec4d`; historical automated tests and install/launch smoke evidence recorded |
| DEV-02 | Phase 2 — Direct Video Download and Authorized Session | DONE (IMPLEMENTATION + CI) | Branch `feature/DEV-02-direct-download-auth-context-20261207`, commit `2f95b1af02ff0fd4b221d83902cb92cc0adc8634`; CI run `47713057191` SUCCESS (Android lint + debug build); test report 307 tests / 38 suites / 0 failures / 0 errors / 0 skipped; Direct Audio explicitly deferred to Phase 5 |
| DEV-03 | Phase 3 — Existing HLS Engine Improvements | IN_PROGRESS | Branch `feature/DEV-03-hls-engine-improvements-20261207`; explicit Variant/Audio/Subtitle selection integrated through UI, service and selected-only package builder; opaque selection metadata and resume validation added; origin-bound request context propagated through playlist/rendition/segment/map/AES-128 key requests; byte-range/map-range/discontinuity remain explicitly fail-closed; timeout checkpoint handling and recovery guards added; CI run #47725442480 exposed two Kotlin compile errors; both were corrected; CI rerun #47725722507 passed (323 tests / 39 suites); Android 16 instrumentation coverage added; Phase 3 CI #47726346032 and Android Build/emulator CI #47726345941 are in progress; no merge/PR/device test/APK/release |
| DEV-04 | Phase 4 — Central Download Queue | BLOCKED | รอ DEV-01 ถึง DEV-03 acceptance ตาม dependency |
| DEV-05 | Phase 5 — Audio and DASH/MPD | BLOCKED | Audio รอ Phase 1–4 integration; DASH ยังต้องผ่าน feasibility gate แยกต่างหาก |
| QA-01 | Phase 6 — Integration, automated QA and regression | BLOCKED | รอ Phase 1–5 implementation/integration evidence; แยกจาก Device Acceptance |
| REL-01 | Candidate build and artifact/signature/version verification | NOT_STARTED | ใช้ workflow เดิมเท่านั้น |
| DEVTEST-01 | ติดตั้ง Candidate update ทับแอปเดิม | DEVICE_TEST_PENDING | เริ่มหลัง verification และผู้ใช้ยืนยันติดตั้ง |
| DEVTEST-02 | Device Acceptance Test | DEVICE_TEST_PENDING | เริ่มหลัง DEVTEST-01 |
| LEGAL-01 | LGPL/source offer/notices and codec/patent review | BLOCKED | ต้องผ่านก่อน public distribution |
| REL-02 | Owner approval for Official Release | WAITING_APPROVAL | ไม่มีการเผยแพร่ก่อนอนุมัติ |

### Tracker Update Rules

1. อัปเดตสถานะเมื่อมี deliverable หรือ blocker ใหม่
2. เปลี่ยนเป็น DONE เมื่อมีหลักฐาน เช่น commit/PR, report, build หรือ test result
3. งานที่ยังไม่อนุมัติห้ามเลื่อนเข้าสู่ implementation
4. แยก Device Test Pending จาก Development Completion
5. ใช้ Task ID เดิม ไม่สร้างงานซ้ำ
6. ทุก PR ต้องระบุ Task ID และบันทึก commit/PR/deliverable
7. หาก scope เปลี่ยน ให้แก้ tracker และขออนุมัติก่อนเริ่มงานที่เปลี่ยน

### Phase 2 Closure Record — 2026-12-07

- Implementation scope closed as **Direct Video only**. Direct Audio is deferred to Phase 5 by explicit owner instruction; this overrides older generic Direct Video/Audio wording in this roadmap and SPEC-02 objective/deliverable references.
- Verified source branch: `feature/DEV-02-direct-download-auth-context-20261207`, commit `2f95b1af02ff0fd4b221d83902cb92cc0adc8634`.
- CI evidence: [Phase 2 Build and Lint run #47713057191](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47713057191) completed successfully; Android lint and debug build passed.
- Downloaded automated test report: **307 tests, 38 suites, 0 failures, 0 errors, 0 skipped**.
- Scope review found no change to `.github/workflows/android-release.yml`; generic browser file/APK download path remains outside Phase 2.
- Real-device testing, Candidate APK, Official APK, GitHub Release, and PR merge remain deferred until Phase 6 / explicit owner approval. No claim of device acceptance is made.

### Phase 3 Implementation Progress — 2026-12-07

- DEV-03 implementation is integrated on `feature/DEV-03-hls-engine-improvements-20261207`; current head at the latest recorded CI run is `f79f1f64bd224ac63bd3c6af324ad634d008ad65`. Subsequent implementation commits are being verified by the active CI run.
- User selection now carries one stable video Variant plus the selected linked Audio rendition and optional Subtitle rendition through MainActivity, HlsDownloadService and HlsPackageDownloader. Package generation is restricted to that selected stream graph.
- Selection recovery stores only opaque 128-bit SHA-256-derived manifest IDs. Package validation explicitly validates and permits only the known selection metadata keys; raw URLs, cookies, authorization values and tokens are not persisted there.
- AuthorizedMediaRequestContext is passed per request target for master/child playlists, selected rendition playlists, segments, initialization maps and AES-128 keys. HlsHttpClient independently strips Cookie/Authorization/Referer on cross-origin redirects; User-Agent remains the only allowed header across origin changes.
- Existing AES-128 identity policy remains; SAMPLE-AES, DRM/session keys, low-latency/delta, nested master, I-frame, steering, DEFINE, image streams, byte-range segments, byte-range maps and discontinuity tags remain fail-closed. These unsupported features are not treated as successful downloads.
- Live/VOD capture mode, verified segment hashes, sequence recovery and PENDING_PLAYER_VALIDATION are preserved. Foreground-service timeout signals a distinct timeout cancellation, shuts down the worker and retains verified chunk checkpoints for retry.
- CI evidence: [Phase 3 HLS Build and Verification run #47725722507](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47725722507) passed Android Lint, Unit Tests and Debug Build; downloaded JUnit report confirms 323 tests / 39 suites / 0 failures / 0 errors / 0 skipped. An Android 16 instrumentation class now covers the HLS notification channel, timeout cancellation signal and Player-ready gate. [Phase 3 CI #47726346032](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47726346032) and [Android Build/emulator CI #47726345941](https://github.com/phukthaisongp1-collab/Rain/actions/runs/47726345941) are in progress to verify the latest instrumentation changes.
- Real-device tests, Candidate/Official APK, GitHub Release, PR creation/merge remain deferred under the Phase 6 gate.

### Owner Scope Override — Phase 2

- Phase 2 contains Direct Video only.
- Direct Audio is Phase 5 work and must not be implemented under DEV-02.
- This override controls where older roadmap/spec wording conflicts.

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

| วันที่ | รายการ |
| 2026-12-07 | ปิด DEV-01/DEV-02 ตามหลักฐาน: DEV-01 merged PR #101; DEV-02 Direct Video only, CI #47713057191 success, 307 tests/38 suites ผ่าน; Direct Audio ย้าย Phase 5; Device Acceptance/Candidate/Release คงรอ Phase 6; เริ่ม DEV-03 บน branch แยก |
|---|---|
| 2026-12-06 | CEO อนุมัติ ARC-01, ADR-01..09 และ SPEC-01..06; เปิด Approval Gate สำหรับ implementation ตามลำดับ Phase; DEV-01 เริ่ม IN_PROGRESS; DASH feasibility และ Candidate/Device/Release gates ยังคงแยกต่างหาก |
| 2026-12-06 | แทนแผนพัฒนาเดิมด้วย Download System Repair Roadmap 6 ระยะ อ้างอิง Source Audit; คงกฎโครงการ/Update/Release/Device Testing เดิมในหัวข้อ 8–12 โดยไม่แก้ Release Workflow หรือ Source Code |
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
