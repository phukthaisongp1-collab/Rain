# RAIN Browser Engine — INSEE / SINGTO

## 1. เป้าหมาย

สร้าง Browser Engine ของ RAIN เองบน Android เพื่อรองรับเว็บไซต์จริงแบบค่อยเป็นค่อยไป โดยพัฒนา subsystem ที่จำเป็น ได้แก่ networking, HTML, DOM, CSS, layout, JavaScript, rendering, storage, security, media, fonts และ accessibility

RAIN ไม่ต้องมี web server ของตนเอง เว็บไซต์เชื่อมต่อ Origin Server ตามปกติ

## 2. ศัพท์และเจ้าของระบบ

- **INSEE:** JavaScript Engine
- **SINGTO:** Rendering Engine
- **Browser Module:** UI, tabs, navigation, session, permissions และเชื่อม Engine
- **Core:** รับเฉพาะ module contracts/events ไม่เป็นเจ้าของ Browser logic

## 3. สถาปัตยกรรมระดับสูง

1. Android Browser Host / App UI
2. Browser Session และ Tab Lifecycle
3. Engine Controller / Scheduler
4. Network & Resource Broker
5. HTML Parser
6. DOM / Web Platform APIs / Events
7. CSS Parser / Cascade / Style
8. Layout / Text / Fonts
9. Paint / Raster / Compositor
10. INSEE JavaScript Runtime
11. Storage / Cookies / Permissions (ผ่าน broker และ origin policy)
12. Security / Process Isolation / Accessibility / Media

Renderer แยก process จาก Host ตาม architecture ที่กำหนด โดยใช้ versioned IPC contract, bounded payload, timeout, cancellation, lifecycle handling และ crash recovery

## 4. Security invariants

- Host เป็นผู้ควบคุม network authority, permissions และ storage
- Renderer ขอ resource ผ่าน broker; ห้ามมี network authority อิสระที่ข้าม policy
- ผูก request กับ origin, tab, page/session และ resource provenance
- ห้ามส่ง Cookie, Authorization, Token, Referer หรือ raw credentials ผ่าน Core messages
- IPC ต้องตรวจ message type/version/size, reject invalid payload และจำกัด queue/backpressure
- แยก origin และข้อมูลของแต่ละ profile; private session ต้องไม่รั่วไป persistent profile
- ไม่อนุญาต telemetry, DRM bypass หรือการยกระดับสิทธิ์จาก content
- Renderer crash ต้องไม่ทำให้ Host หรือ tabs อื่นเสียหาย

## 5. Firefox / Mozilla source policy

Firefox เป็น reference สำหรับ behavior, architecture, UX และ tests เท่านั้น การนำ source ของ Mozilla มาใช้ต้องตรวจไฟล์/ชุดไฟล์, pinned commit, license, notices, generated sources, build graph, dependency closure, security และ ARM64 integration แยกเป็นรายส่วน พร้อม Owner approval

ห้ามนำ decompiled APK code, Firefox product assets/branding, GeckoView, complete Gecko/libxul หรือ Fenix app มา embed ทั้งชุด

### ผลการศึกษาและ disposition

- B1 research/source disposition: DONE ในขอบเขตที่ระบุ; ไม่ได้หมายความว่าทุกไฟล์ใน ZIP หรือ Mozilla repository ถูกอ่านครบทุกบรรทัด
- SpiderMonkey / INSEE: ARM64 build และ JSAPI harness compile/link ผ่าน (N3); runtime smoke ใน Termux Android 16 ล้มด้วย SIGSEGV ระหว่างสร้าง global/realm (N4); root cause ยังไม่ยืนยัน
- WebRender + SWGL / SINGTO: ARM64 build และ active dependency/feature audit ผ่าน (N5); Android render/readback/PFD round-trip ยังไม่ผ่าน (N6)
- HTML parser: test-only differential suite ผ่าน 8,896 html5lib cases (N7); ไม่ใช่การอนุมัติ production source import
- SIX ISO-4217 data ถูกตัดออกจาก candidate reuse pending rights/permission review
- ไม่มี source import หรือ production dependency ได้รับอนุมัติจากผล research นี้เพียงอย่างเดียว

## 6. สถานะ Phase

| Phase | สถานะ | ความหมาย |
|---|---|---|
| B0 | DONE | Direction / constraints |
| B1 | DONE | Firefox research และ source disposition ตาม scope |
| B2 | DONE | Architecture specification |
| B3 | DONE — prototype | Isolated bootstrap, IPC, parser proof |
| B4 | DONE — prototype | CSS subset; ไม่ใช่ CSS conformance เต็มรูปแบบ |
| B5 | DONE — prototype | Static HTML/CSS render, software raster, PFD frame prototype |
| B6 | BLOCKED | รอ N9 และ Owner acceptance |
| B7–B10 | NOT STARTED | Resource loading, storage/security, process/media/accessibility และ broader acceptance |

## 7. Native feasibility gates

| Gate | สถานะ | ขอบเขต |
|---|---|---|
| N1 | PASS | Architecture scope |
| N2 | PASS | Toolchain preparation |
| N3 | PASS | INSEE ARM64 build + JSAPI compile/link |
| N4 | FAILED / OPEN | Termux Android 16 SIGSEGV; root cause unknown |
| N5 | PASS | SINGTO ARM64 build/feature closure |
| N6 | NOT PASSED | No successful Android render/readback/PFD round-trip |
| N7 | PASS | 8,896 differential parser tests; test-only |
| N8 | DONE | Prototype disposition |
| N9 | BLOCKED | Combined gate; N4 and N6 unresolved |

**ห้ามเริ่ม B6 จนกว่า N9 ผ่านและ Owner ยอมรับ gate**

## 8. Prototype boundaries

B3/B4/B5 พิสูจน์เฉพาะ isolated prototype ตามขอบเขต ไม่ใช่ production browser, full CSS/DOM, arbitrary website support, full Mozilla parity หรือ production SINGTO/INSEE integration

การแก้ malformed CSS test ใน audit branch ยังไม่มี CI validation ณ snapshot นี้ ห้ามระบุว่าผ่าน

## 9. ลำดับงานต่อไป

1. วิเคราะห์และแก้ N4 runtime crash โดยพิสูจน์ root cause ด้วยหลักฐาน
2. ทำ N6 Android render/readback/PFD integration ให้ผ่าน
3. ตรวจ regression บน exact latest branch/head
4. รวมผลเป็น N9 evidence pack
5. ขอ Owner acceptance ก่อนเปิด B6
6. หลัง B6 ให้เดินตาม B7–B10 และ acceptance criteria ใน architecture

ห้ามนำ prototype ไปอ้างว่า production-ready และห้ามเปลี่ยน Core IPC/Message Bus, AIDL/PFD framing หรือ security boundary นอกขอบเขตที่ได้รับอนุมัติ


## 10. Browser Module user-facing scope

Browser Module เป็นเจ้าของ:
- Search/address resolution และ navigation
- Tabs, tab lifecycle, session restore
- Back/Forward/Reload, page loading/error state
- Bookmarks และ History
- Private Browsing profile/lifecycle และ clear-on-close policy
- Site permissions, origin/security indicators และ browser settings
- Homepage, menu, downloads handoff และ page tools
- Web platform integration กับ Engine

รายการใดที่ยังไม่มี implementation ต้องแสดงเป็น planned/unavailable ไม่ใช่แสดงว่าเสร็จแล้ว

## 11. Host / Renderer IPC minimum contract

ทุก IPC message ต้องมี message type, protocol version, message/session/page identity, sequence/correlation ID และ typed payload ตาม schema ที่ตรวจสอบได้

- Reject unknown message type/version และ payload ที่ใหญ่เกิน limit
- ใช้ bounded queue, backpressure, timeout, cancellation และ stale-session rejection
- แยก command, event และ response; ห้ามใช้ payload เป็นช่องส่ง arbitrary object
- Resource request ต้องผ่าน Host broker และผูกกับ origin/tab/page
- Renderer crash, timeout หรือ process death ต้อง recover โดยไม่ทำให้ Host หรือ tab อื่นเสียหาย
- PFD/frame payload ต้องมี framing, bounds, ownership และ lifecycle ที่ชัดเจน

## 12. Prototype evidence boundary

B5 accepted prototype code HEAD ที่ระบุใน handoff คือ `3856245f`; ภายหลังมี N7 DOM model/test และ N6 PFD harness changes บน native feasibility branch การทดสอบ Android 16 regression ของ integrated latest branch ยังไม่ครบ จึงห้ามขยายคำว่า B5 DONE ไปเป็น latest-branch production acceptance

แหล่งข้อมูลหลัก: Browser audit branch `audit/browser-b0-b5-20261212` (commit `07587b8a8586b7a6c7723d2358debeb2748cbd4c`), Browser architecture audit และ native feasibility evidence
