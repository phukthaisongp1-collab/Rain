# RAIN Browser Module — Product & Engine Roadmap

## 1. เป้าหมายผลิตภัณฑ์

สร้าง Browser สำหรับ Android ที่เปิดเว็บไซต์จริงได้ โดย RAIN เป็นเจ้าของ Browser Module และพัฒนา Browser Engine ของตนเอง ไม่ใช่เพียง UI ครอบ WebView หรือการฝัง Firefox ทั้งชุด เป้าหมายระยะยาวคือความสามารถและประสบการณ์ใช้งานใกล้เคียง Firefox ตาม Compatibility Profile ที่วัดผลได้ ห้ามอ้าง parity จนกว่าจะมีผลทดสอบจริงและ acceptance evidence ครบ

- ค้นหาและเปิด URL/เว็บไซต์จริงผ่านอินเทอร์เน็ต
- รองรับหลาย Tabs, Navigation, History, Bookmarks และ Session
- มี Private Browsing, Site Permissions และ Security Controls
- รองรับ HTML, DOM, CSS, Layout, JavaScript, Fonts, Rendering และ Web APIs ตาม Compatibility Profile
- มี Homepage, address/search UI, menus และ settings ที่ใช้งานได้จริง
- รองรับภาษาไทย, Unicode, scrolling, touch, input และ accessibility
- พัฒนา Media Detection และ Downloader ควบคู่กับ Browser ตาม dependency; เชื่อม Browser/Downloader/Player/Offline ผ่าน Core contracts/events เท่านั้น
- ตรวจจับสื่อในเบื้องหลังโดยไม่รบกวนการท่องเว็บ; เปิด Media Selection Panel เฉพาะเมื่อผู้ใช้กดปุ่มดาวน์โหลด และต้องให้ผู้ใช้เลือก/ยืนยันก่อน enqueue
- RAIN ไม่ต้องมี Web Server ของตนเอง; เว็บไซต์เชื่อมต่อ Origin Server ตามปกติ

## 2. ขอบเขตเจ้าของระบบ

- Browser Module: UI, address/search, navigation, tabs, page lifecycle, history, bookmarks, session, private profile, permissions, browser settings และการเชื่อม Engine
- INSEE: JavaScript Engine และ runtime integration
- SINGTO: Rendering Engine; RAIN เป็นเจ้าของ HTML/DOM/CSS/layout/paint pipeline
- Host: network authority, permission decisions, storage authority, profile policy และ process supervision
- Renderer: ประมวลผลเนื้อหาเว็บใน process แยกจาก Host และเข้าถึง resource ผ่าน broker เท่านั้น
- RAIN Core: contracts/events/registry ตามขอบเขต Core; ไม่เป็นเจ้าของ Browser logic และไม่รู้จักรายชื่อ Feature Modules

Feature Module ห้ามเรียก Feature Module อื่นโดยตรง การ handoff ไป Downloader/Player/Offline ต้องผ่าน Core contracts/events และ payload ต้องไม่มี Cookie, Authorization, Token, Referer, raw credentials หรือ request headers

## 3. INSEE / SINGTO

### 3.1 INSEE — JavaScript Engine

ต้องพัฒนาและพิสูจน์ runtime initialization, global/realm lifecycle, dedicated owner thread, JNI/FFI boundary, garbage collection, interruption, cancellation, shutdown, event loop, task/microtask scheduling, timers, DOM/WebIDL bindings, approved Web APIs, exception handling, memory limits และ navigation teardown ที่ป้องกัน stale callbacks ได้ JavaScript ต้องไม่ block Host/UI thread และห้ามส่ง JS/native object ข้าม thread/process โดยไม่มี serialization contract

SpiderMonkey เป็น candidate/reference ที่ผ่านการตรวจ build บางส่วนเท่านั้น การนำ source/dependency มาใช้จริงต้องผ่าน license, provenance, dependency closure, security, ABI และ Owner approval แยกต่างหาก

### 3.2 SINGTO — Rendering Engine

RAIN เป็นเจ้าของ HTML parsing/document construction, DOM tree/mutation/events, CSS parsing/cascade/computed style, supported layout, text shaping/font fallback, Thai/Unicode handling, layout, paint/display list, rasterization/compositing policy, viewport, scrolling, hit testing, input, invalidation และ frame lifecycle

WebRender/SWGL หรือ backend อื่นเป็นเพียง candidate rendering backend ไม่ใช่สิ่งทดแทน RAIN-owned HTML/DOM/CSS/layout โดยอัตโนมัติ ต้องผ่าน Android render/readback, pixel correctness, PFD transport, license และ security gates ก่อนใช้จริง

## 4. Reference Study Policy — Firefox ZIP + RAIN-Research-Full.zip

Firefox ZIP และ `RAIN-Research-Full.zip` ที่ Owner จัดเตรียมเป็นแหล่งอ้างอิงหลักสำหรับการศึกษา ต้องตรวจและบันทึกผลอย่างเป็นระบบ โดย Firefox ใช้ศึกษา Browser Engine/Web Platform/Architecture และ RAIN-Research-Full ใช้ศึกษาแอปตัวอย่างทั้ง Browser, Engine integration, Media Detection, Downloader, Player และการเชื่อมต่อ:

1. ZIP inventory, checksum, version/commit provenance และ directory/module map
2. Browser UI: homepage, address bar, tabs, menus, settings, history, bookmarks, private mode
3. Navigation/page lifecycle, session restore และ error handling
4. Architecture: process model, IPC, networking, permissions, storage และ security boundaries
5. JavaScript runtime, event loop, DOM และ Web APIs
6. HTML parser, CSS, layout, fonts, text, paint และ rendering pipeline
7. Resource loading, caching, cookies, service workers และ storage behavior
8. Media, accessibility, input, localization และ Android integration
9. Test suites, compatibility strategy, crash/recovery, performance และ security tests
10. Source/license notices, generated code, dependencies และ reuse disposition

แต่ละ finding ต้องระบุ path/file หรือ subsystem, สิ่งที่ยืนยันได้, test/reference, ประโยชน์ต่อ RAIN, ข้อจำกัด และ disposition: STUDY ONLY / REIMPLEMENT / CANDIDATE FOR REVIEW / REJECTED / APPROVED FOR USE

ห้ามอ้างว่าศึกษาครบหาก inventory/coverage ของทั้งสอง ZIP ยังไม่ครบ การศึกษาจาก ZIP ไม่อนุมัติ source import โดยอัตโนมัติ

ข้อห้าม: ห้ามคัดลอก Firefox ทั้งชุดหรือ embed GeckoView, complete Gecko/libxul หรือ Fenix; ห้ามนำ branding/logo/product assets หรือ decompiled APK code มาใช้; ห้าม cherry-pick/import source หรือ dependency โดยไม่มีการตรวจ pinned provenance, license/notices, generated sources, dependency/build closure, security, Android/ARM64 integration และ Owner approval แยก

## 5. Architecture และ Security invariants

- Host เป็นผู้มีอำนาจด้าน network, permission และ storage; Renderer ไม่มี network authority อิสระ
- Renderer แยก process จาก Host และมี isolation ตาม tab/page/session/origin policy
- IPC ต้อง versioned, typed, bounded, มี identity/correlation, sequence, timeout, cancellation, backpressure และ stale-message rejection
- URL/control payload มี size limits; ข้อมูลขนาดใหญ่ใช้ PFD/descriptor ที่มี framing, ownership และ lifecycle ชัดเจน
- Resource request ทุกครั้งผ่าน Host broker และผูก origin/tab/page/provenance
- TLS ต้องตรวจ certificate ตามระบบ ห้าม trust-all
- Same-origin policy และ cross-origin restrictions ต้องทดสอบ
- Cookies, cache, localStorage, sessionStorage, IndexedDB, Cache API และ service workers ต้องปิด/จำกัดจนกว่าจะมี implementation/policy/tests ครบ
- Private profile ต้องแยก persistent profile และไม่ทิ้งข้อมูล private หลังปิดตาม policy
- Renderer crash/restart ต้องไม่ทำให้ Host หรือ tabs อื่นเสียหาย
- ห้าม credentials, Cookie, Authorization, Token, Referer หรือ raw request headers อยู่ใน Core payload/logs

## 6. Product feature inventory

### 6.1 Search, Address & Navigation
Search/address input, URL-vs-query resolution, Google default, DuckDuckGo option persisted in Settings, HTTP/HTTPS navigation, redirects, back/forward/reload/stop, loading/progress, error/interstitial state, external intent policy และ origin/security indicator

### 6.2 Tabs & Session
Create/select/close/reorder tabs, tab switcher, active/background lifecycle, per-tab page identity, renderer association, session persistence/restore, crash recovery และ private tabs แยกจาก regular profile

### 6.3 History, Bookmarks & Page tools
History chronology/search/delete/clear, bookmark add/edit/remove/list, page actions และ downloads/media handoff ผ่าน Core contract เมื่อโมดูลปลายทางพร้อม รายการที่ยังไม่มี implementation ต้องแสดง unavailable ไม่ใช่ DONE

### 6.4 Private Browsing, Permissions & Settings
Private profile/session isolation, no persistent private history/cookies/storage ตาม policy, clear-on-close, site permission prompt/grant/deny/revoke, origin binding, browser settings และ search provider preference

### 6.5 Homepage & UI/UX
RAIN custom homepage, Google default/DuckDuckGo selectable and remembered, no shortcut buttons or information tiles, Cyberpunk Neon Kawaii visual direction ตาม UI spec, functional menus/dialogs/tabs/settings และ website rendering ต้องไม่ถูก homepage/theme แทรกแซง

### 6.6 Web platform & rendering
HTML, DOM, CSS, layout, paint/raster/compositing, JavaScript, events, timers, microtasks, approved Web APIs, images/fonts/SVG ตาม supported formats, Thai/Unicode text shaping, viewport, zoom, scrolling, touch, keyboard และ forms

### 6.7 Media & Accessibility
Media metadata ที่ผูก origin/tab/page, Player handoff ผ่าน Core contract, accessibility tree/semantics, focus, keyboard navigation, text scaling และ Android accessibility services; unsupported/protected media ต้อง fail closed

## 7. Roadmap B0–B14 และ Phase acceptance — Browser + Downloader

Roadmap นี้เป็นกรอบระดับหลักร่วมของ Browser และ Downloader ตั้งแต่ B0 ถึง B14 โดยทั้งสอง workstreams ต้องศึกษาและพัฒนาควบคู่กันตาม dependency ไม่ใช่ทำ Browser ให้เสร็จทั้งหมดแล้วค่อยเริ่ม Downloader แต่ละ Phase ต้องมีผลส่งมอบและ Exit criteria ชัดเจน; B14 เป็นจุดสิ้นสุดของ Roadmap นี้

**การวางแผนสองระดับ**
- แผนระดับหลัก: B0–B14 ระบุเป้าหมายและจุดสิ้นสุดไว้ล่วงหน้าเพื่อควบคุม scope
- แผนละเอียด: B0 วางแผน B1, B1 วางแผน B2 ต่อเนื่องทีละ Phase จน B13 วางแผน B14; ห้ามวางแผนละเอียดข้าม B
- ปิด Phase ได้เมื่อผลงาน, tests, evidence และแผนละเอียดของ Phase ถัดไปครบตามเกณฑ์
- งานที่ค้นพบแต่ไม่จำเป็นต่อ Product Goal ให้เป็น deferred/future scope ไม่เพิ่มเข้า Roadmap โดยอัตโนมัติ

| Phase | ขอบเขตและผลส่งมอบ | Exit criteria |
|---|---|---|
| B0 — Product Direction & Baseline | ยืนยัน Browser + Downloader product goal, invariants, reference inputs, non-goals, dependency map และ detailed plan ของ B1 | Owner-confirmed scope; B1 study plan, inventory method และ evidence template พร้อม |
| B1 — Dual Reference Study | ศึกษา Firefox ZIP และ RAIN-Research-Full.zip อย่างละเอียด: Browser/Engine, Android integration, media detection/extraction, selection UI, Downloader, Player, storage, tests และ security | Inventory/checksum/provenance, subsystem map, coverage matrix, source findings, unknowns, risks และ reuse disposition ครบทั้งสอง ZIP; B2 plan พร้อม |
| B2 — Integrated System Architecture | ออกแบบ Browser Engine, Media Detection, Candidate model, Selection UI, Downloader queue/engines, Player handoff และ Core contracts/events; กำหนด ownership/security/data flow | Architecture/sequence/state diagrams, contracts, threat model, dependencies และ test strategy ผ่าน review; ไม่มี feature-to-feature direct dependency |
| B3 — Engine & Android Runtime Foundation | วางรากฐาน INSEE JavaScript Engine, SINGTO Rendering Engine, Android host/renderer boundary, process/IPC และ resource lifecycle | Build/link/runtime harness และ IPC/lifecycle tests ผ่านตาม scope; unknowns และ native gates ระบุชัด |
| B4 — Web Platform Foundation | HTML parsing, DOM, CSS parsing/cascade, JavaScript event loop/Web APIs subset และ resource interfaces | Declared support profile, parser/DOM/CSS/JS regression suites ผ่านในขอบเขตที่ประกาศ |
| B5 — Layout & Rendering Foundation | Layout, text shaping, Thai/Unicode, viewport, paint/raster/frame output, resize/scroll/input baseline | Visual/readback/pixel tests ผ่านบน declared environments; prototype แยกจาก production acceptance |
| B6 — Native Runtime Readiness | ปิด INSEE Android runtime และ SINGTO Android rendering/readback/PFD gates รวม N9 | N4, N6, required regression/security/resource tests และ N9 ผ่านบน compatible exact heads พร้อม Owner acceptance |
| B7 — Integrated Browser Runtime & Network | รวม Engine กับ Browser Host, navigation/page lifecycle, HTTP(S), TLS, redirects, subresources, cancellation และ provenance | เปิดเว็บจริงใน RAIN ได้ตาม compatibility profile; network/security/lifecycle tests ผ่าน |
| B8 — Background Media Detection | ตรวจจับ media/resource candidates ระหว่างใช้งานเว็บ, associate tab/page/origin, deduplicate, classify supported/protected/unknown และเก็บ candidate state โดยไม่รบกวน UI | Detection ไม่เปิด dialog เอง, ไม่มี duplicate/stale candidate, provenance/security tests ผ่าน และปุ่มเรียก panel ได้ |
| B9 — Media Extraction & User Selection | วิเคราะห์ candidate/variants/quality/format/size/duration เมื่อทราบ; Media Selection Panel แสดงรายการ, thumbnail เมื่อมี, rename, select item/select all, close/download | Panel เปิดเฉพาะ user action; metadata ระบุ unknown เมื่อไม่มีหลักฐาน; user selection/confirmation ก่อน enqueue; stale/unsupported/protected candidates fail closed |
| B10 — Downloader Engine & Queue | Direct transfer, authorized request context, HTTP Range/resume, HLS subset ที่ผ่าน feasibility, queue, progress, pause/resume/retry/cancel, background lifecycle, staging/validation/file management | State machine transactional; transfer/recovery/integrity/security tests ผ่าน; READY หลัง validation เท่านั้น; generic file/APK download ไม่ regression |
| B11 — Browser Product UI & Controls | Homepage, address/search, tabs, navigation controls, history, bookmarks, settings, permissions, download entry point และ browser menus | UI actions ทำงานจริง, preferences/session persistence ตาม policy, accessibility/lifecycle tests ผ่าน |
| B12 — Player & Offline Integration | Shared Player สำหรับ Online/Offline, validated handoff จาก Downloader, file library/offline save, retention policy และ Core event integration | Playback/first-frame, failed-handoff recovery, file validation, Offline lifecycle/retention และ cross-module contract tests ผ่าน |
| B13 — Compatibility, Stability, Security & Performance | Real-site matrix, media-source matrix, download format/protocol matrix, long session, crash/recovery, memory/CPU/frame/transfer performance และ security regression | Coverage และ known limitations วัดได้; critical security/data-isolation issues ไม่มี; performance thresholds ต้องมี Owner approval |
| B14 — RAIN Browser + Downloader Product Acceptance | End-to-end Browser → Detection → Selection → Queue → Transfer → Validation → Player/Offline; physical Android acceptance, regression, security และ final report | Mandatory criteria ใน 10_QUALITY.md ผ่านบน integrated RAIN exact commit, physical-device smoke ผ่าน, evidence ครบ และ Owner acceptance |

**Dependency และ execution rules**
- Browser, Detection และ Downloader ทำงานคู่ขนานได้ภายใน Phase เมื่อ interfaces/provenance/ownership พร้อม; ห้ามข้าม required dependency หรือ native readiness gate
- B6 เป็น mandatory gate ก่อน production-directed integrated Engine runtime
- Detection เป็น background-only; ห้ามเปิด selection panel หรือเริ่ม download อัตโนมัติ
- Downloader logic และ queue อยู่ใน Downloader feature เท่านั้น; Core เป็น thin contract/event hub และไม่รู้จัก module list
- Browser/Downloader/Player/Offline ห้ามเรียกกันโดยตรง; ใช้ Core contracts/events และห้ามส่ง Cookie, Authorization, Token, Referer หรือ raw request headers ใน Core payload
- ไม่ bypass DRM, paywall, authentication หรือ access control; protected/unsupported content ต้อง fail closed
- B7–B14 ห้ามปิดด้วย prototype/build-only evidence

## 8. Native feasibility gates — historical evidence

| Gate | Last documented result | Meaning |
|---|---|---|
| N1 | PASS | Architecture scope |
| N2 | PASS | Toolchain preparation |
| N3 | PASS | INSEE ARM64 build + JSAPI compile/link |
| N4 | FAILED / OPEN | Termux Android 16 SIGSEGV during first global/realm creation; root cause unknown |
| N5 | PASS | SINGTO ARM64 build/feature closure |
| N6 | NOT PASSED | No successful Android render/readback/PFD round-trip |
| N7 | PASS | 8,896 html5lib differential cases; test-only |
| N8 | DONE | Prototype disposition |
| N9 | BLOCKED | Combined gate; N4/N6 unresolved |

N-gate results เป็น historical snapshots ผูก exact commits/runs ใน 10_QUALITY.md ต้อง refresh ก่อนอ้างสถานะปัจจุบัน และไม่ถือว่าเป็น production Browser acceptance

## 9. Existing phase/evidence disposition

- B0–B2 DONE ตาม scope เดิม: direction, Firefox research/source disposition และ architecture specification
- B3–B5 DONE — prototype ตามขอบเขตเดิมเท่านั้น
- B6 เดิม BLOCKED; Roadmap ฉบับนี้กำหนดเป็น Native Runtime Readiness gate
- B7–B10 เดิม NOT STARTED; ขอบเขตถูกแจกแจงใหม่ใน B7–B14 เพื่อไม่ให้ product requirements สูญหาย
- Prototype evidence/historical commits ยังคงเป็นหลักฐานของงานเดิม ห้ามย้ายสถานะไปอ้างว่า Phase ใหม่ผ่านแล้ว
- การอนุมัติ Roadmap นี้ไม่อนุมัติเปลี่ยน Source Code, dependencies, build files, manifest, AIDL/PFD contract, Core contracts หรือ workflow

## 10. การจัดการแผนงาน โค้ด และหลักฐานจากรอบเดิม

การเริ่มรอบพัฒนา Browser ใหม่ให้เริ่มดำเนินงานตาม Roadmap ตั้งแต่ B0 อีกครั้ง แต่ **ไม่ใช่การทิ้งความรู้ ผลงาน หรือหลักฐานเดิมทั้งหมด และไม่ใช่การนำงานเดิมมาใช้ต่อโดยไม่ตรวจสอบ** ให้ใช้แนวทาง “ตรวจของเดิมก่อน แล้วแก้ไข/ปรับปรุง/นำกลับมาใช้เท่าที่ผ่านเกณฑ์ และเติมสิ่งที่ยังขาด” ดังนี้

1. **สำรวจและจัดประเภทของเดิมก่อนเริ่มพัฒนา:** ตรวจเอกสารแผน, Spec, Architecture, research, Firefox ZIP study, source code, prototype, tests, CI results และหลักฐานที่เกี่ยวข้อง โดยระบุแหล่งที่มา, branch/commit และขอบเขตที่ตรวจสอบได้
2. **เทียบกับเป้าหมายและ Roadmap ปัจจุบัน:** จัดทำ mapping ว่ารายการเดิมสนับสนุน B0–B14 ข้อใด ยังใช้ได้, ใช้ได้บางส่วน, ล้าสมัย/ขัดแย้ง, หรือยังไม่มีหลักฐานเพียงพอ
3. **เลือก disposition อย่างชัดเจน:** ใช้สถานะ REUSE AS-IS, MODIFY/IMPROVE, REBUILD, RESEARCH/VERIFY, HISTORICAL/SUPERSEDED หรือ OBSOLETE พร้อมเหตุผลและหลักฐาน ห้ามนำกลับมาใช้เพียงเพราะเคยมีอยู่ใน branch หรือเคยผ่าน CI
4. **แก้ไขและปรับปรุงสิ่งที่ยังมีประโยชน์:** นำ requirement, design, code, tests หรือ prototype ที่ตรวจแล้วว่าสอดคล้องกับ architecture/security และ acceptance criteria ปัจจุบันมาปรับให้ครบได้ โดยต้องรักษา provenance และตรวจ regression
5. **เติมสิ่งที่ขาด:** เพิ่ม implementation, test coverage, security controls, compatibility coverage, integration หรือเอกสารข้อกำหนดที่ยังไม่มี ให้ครบตาม Product Goal และ Acceptance Criteria ของ Phase ปัจจุบัน
6. **จัดการสิ่งที่ถูกแทนที่:** แผนหรือ requirement เก่าที่ขัดกับฉบับปัจจุบันให้ถือเป็น HISTORICAL/SUPERSEDED ไม่ใช้เป็นคำสั่งพัฒนาใหม่; เก็บเฉพาะประวัติ/หลักฐานที่จำเป็นต่อ audit และห้ามลบไฟล์หรือ branch เพียงเพราะเก่าโดยไม่ตรวจ source, unique evidence, PR และ references ก่อน
7. **ตรวจรับใหม่ทุกครั้ง:** ผล PASS/DONE จากรอบเดิมใช้ได้เฉพาะเป็น historical evidence ของ commit และ scope เดิมเท่านั้น การนำ code/prototype กลับมาใช้ต้องรันทดสอบตาม acceptance criteria ปัจจุบันบน exact commit ใหม่ และห้ามโอนสถานะ DONE เดิมมายังรอบใหม่
8. **เริ่มรอบใหม่อย่างเป็นทางการ:** หลัง audit และยืนยัน disposition แล้ว ให้เริ่ม execution cycle ที่ B0 และเดินตาม B0–B14 ตามลำดับ dependency โดยบันทึก baseline, สิ่งที่นำกลับมาใช้, สิ่งที่ต้องแก้, สิ่งที่ต้องสร้างใหม่ และ gaps ที่ต้องปิด ก่อนรายงานความคืบหน้าแต่ละ Phase

การตรวจสอบแบบ read-only ไม่ได้อนุญาตให้แก้ไขหรือลบเอกสาร/ไฟล์โดยอัตโนมัติ การแก้ไข เพิ่ม ย้าย หรือลบเอกสารโครงการยังต้องได้รับ Owner approval ล่วงหน้าตาม 02_DECISIONS.md; การนำ source code กลับมาใช้ต้องผ่านขอบเขตอนุมัติและ change-control ที่เกี่ยวข้องด้วย

## 11. Progressive phase planning — one B at a time

Roadmap B0–B14 เป็นกรอบระดับหลักที่กำหนดไว้ล่วงหน้า ส่วนรายละเอียดเชิงลึกต้องจัดทำแบบต่อเนื่องจากผลลัพธ์ของ Phase ก่อนหน้า โดยห้ามข้าม Phase หรือวางแผนรายละเอียดล่วงหน้าหลาย B

1. **B0 วางแผน B1:** B0 ต้องยืนยัน Product Direction, scope, constraints, non-goals และจัดทำ B1 detailed plan สำหรับการศึกษา Firefox ZIP และ RAIN-Research-Full.zip ก่อนปิด B0
2. **B1 วางแผน B2:** ระหว่าง B1 ให้ใช้ผลการศึกษาและ comparative findings มาจัดทำ B2 architecture plan ก่อนปิด B1
3. **B2–B13 ใช้กฎเดียวกัน:** แต่ละ B ต้องจัดทำ detailed plan ของ B ถัดไปเพียงหนึ่ง B โดยอิงผลลัพธ์, evidence, gaps, risks และ decisions ที่ยืนยันได้จากงานปัจจุบัน
4. **ห้ามเริ่ม B ถัดไปก่อนปิด B ปัจจุบัน:** B ปัจจุบันต้องผ่าน scope/acceptance, tests และ evidence พร้อมแผน B ถัดไปที่ตรวจสอบแล้ว จึงปิดได้และเริ่ม Phase ถัดไปได้
5. **ไม่กำหนดรายละเอียดแทนผลการศึกษา:** แผน B ถัดไปต้องระบุ objective, scope, tasks, dependencies, risks, implementation approach, test strategy, acceptance criteria และ required evidence ตามข้อมูลที่มีในเวลานั้น
6. **ปรับแผนได้โดยมีเหตุผล:** หากผลการทำงานพบข้อมูลใหม่ ให้ปรับ detailed plan ของ B ถัดไปก่อนเริ่มงาน พร้อมบันทึกเหตุผลและผลกระทบ โดยไม่เปลี่ยนเป้าหมาย/ขอบเขตระดับหลักของ Roadmap โดยพลการ
7. **ควบคุม Scope Creep:** งานที่ค้นพบเพิ่มเติมแต่ไม่จำเป็นต่อ Product Goal หรือ acceptance ของ B0–B14 ให้บันทึกเป็น deferred/future work ไม่เพิ่มเข้า scope ปัจจุบันโดยอัตโนมัติ หากจำเป็นต้องเปลี่ยน Roadmap ให้เสนอ Owner พิจารณาอนุมัติก่อน
8. **B14 เป็นจุดสิ้นสุดของ Roadmap นี้:** งานใหม่หลัง B14 ต้องเป็นข้อเสนอ/โครงการระยะถัดไป ไม่ขยาย B14 อย่างไม่มีขอบเขต

ตัวอย่างลำดับที่ต้องปฏิบัติ: B0 ทำงานและวางแผน B1 → ปิด B0 → B1 ทำงานและวางแผน B2 → ปิด B1 → B2 ทำงานและวางแผน B3 → ดำเนินต่อในรูปแบบเดียวกันจน B13 วางแผน B14 และ B14 เป็น Phase สุดท้าย

## 12. Phase execution and change control

ก่อนเริ่มแต่ละ Phase ต้องมี task breakdown, dependencies, implementation scope, acceptance criteria และ test plan การเปลี่ยน architecture/security invariants, Core contract, native dependency/source import, Gradle/NDK/ABI, manifest/permissions หรือ release boundary ต้องขออนุมัติเฉพาะเรื่องก่อน

ทุกการปิด Phase ต้องตรวจ diff เทียบ Spec, รันทดสอบ, บันทึก exact SHA/run/artifact, ระบุข้อจำกัดและ untested items และอัปเดต canonical status/quality documents ตามกฎอนุมัติเอกสารของ Owner

## 13. แหล่งอ้างอิง

- Product goal: 01_PROJECT.md
- Owner decisions/document control: 02_DECISIONS.md
- Core boundaries: 03_CORE.md
- Browser acceptance: 10_QUALITY.md
- Current status/evidence: 09_STATUS.md
