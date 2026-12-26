# RAIN Browser — Product & Engine Roadmap

> **Architecture authority:** ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1; เนื้อหา Hub & Spoke/Core ในส่วนเก่าของเอกสารนี้เป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด

> **Architecture authority:** ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1; เนื้อหา Hub & Spoke/Core ในส่วนเก่าของเอกสารนี้เป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด

## 1. เป้าหมายผลิตภัณฑ์

สร้าง Android Web Browser ที่ Browser เป็นแกนหลักของแอปและเป็นเจ้าของ Browser lifecycle ทั้งหมด โดย RAIN พัฒนาและเป็นเจ้าของ Browser Engine ของตนเอง ไม่ใช่เพียง UI ครอบ WebView หรือการฝัง Firefox ทั้งชุด เป้าหมายระยะยาวคือความสามารถและประสบการณ์ใช้งานใกล้เคียง Firefox ตาม Compatibility Profile ที่วัดผลได้ ห้ามอ้าง parity จนกว่าจะมีผลทดสอบจริงและ acceptance evidence ครบ

- ค้นหาและเปิด URL/เว็บไซต์จริงผ่านอินเทอร์เน็ต
- รองรับหลาย Tabs, Navigation, History, Bookmarks และ Session
- มี Private Browsing, Site Permissions และ Security Controls
- รองรับ HTML, DOM, CSS, Layout, JavaScript, Fonts, Rendering และ Web APIs ตาม Compatibility Profile
- มี Homepage, address/search UI, menus และ settings ที่ใช้งานได้จริง
- รองรับภาษาไทย, Unicode, scrolling, touch, input และ accessibility
- พัฒนา Download, Player และ Offline เป็นความสามารถที่เชื่อมกับ Browser ผ่าน interface ภายในที่ระบุ ownership, lifecycle และ security; ไม่ใช้ Core Hub & Spoke
- Browser ตรวจจับและผูก media/resource observations กับ tab/page/origin ในเบื้องหลัง; Downloader เป็นเจ้าของ candidate aggregation/deduplication, candidate view model และ selection/confirmation state; App UI เป็นผู้ render selection panel; Browser UI มีเพียง download entry point และไม่เป็นเจ้าของ queue/transfer logic
- RAIN ไม่ต้องมี Web Server ของตนเอง; เว็บไซต์เชื่อมต่อ Origin Server ตามปกติ

## 2. ขอบเขตเจ้าของระบบ

- Browser Module: UI, address/search, navigation, tabs, page lifecycle, history, bookmarks, session, private profile, permissions, browser settings และการเชื่อม Engine
- INSEE: JavaScript Engine และ runtime integration
- SINGTO: Rendering Engine; RAIN เป็นเจ้าของ HTML/DOM/CSS/layout/paint pipeline
- Host: network authority, permission decisions, storage authority, profile policy และ process supervision
- Renderer: ประมวลผลเนื้อหาเว็บใน process แยกจาก Host และเข้าถึง resource ผ่าน broker เท่านั้น
- Browser Application: เป็นเจ้าของการประสาน Browser, Download, Player, Offline, Translate และ TTS; ไม่มี Core Hub เป็นตัวกลางบังคับ

การเชื่อมความสามารถภายในต้องผ่าน interface ที่กำหนด ownership และ lifecycle อย่างชัดเจน ห้ามส่ง Cookie, Authorization, Token, Referer, raw credentials หรือ request headers ข้ามขอบเขตที่ไม่ได้รับอนุญาต

## 3. INSEE / SINGTO

### 3.1 INSEE — JavaScript Engine

ต้องพัฒนาและพิสูจน์ runtime initialization, global/realm lifecycle, dedicated owner thread, JNI/FFI boundary, garbage collection, interruption, cancellation, shutdown, event loop, task/microtask scheduling, timers, DOM/WebIDL bindings, approved Web APIs, exception handling, memory limits และ navigation teardown ที่ป้องกัน stale callbacks ได้ JavaScript ต้องไม่ block Host/UI thread และห้ามส่ง JS/native object ข้าม thread/process โดยไม่มี serialization contract

SpiderMonkey เป็น candidate/reference ที่ผ่านการตรวจ build บางส่วนเท่านั้น การนำ source/dependency มาใช้จริงต้องผ่าน license, provenance, dependency closure, security, ABI และ Owner approval แยกต่างหาก

### 3.2 SINGTO — Rendering Engine

RAIN เป็นเจ้าของ HTML parsing/document construction, DOM tree/mutation/events, CSS parsing/cascade/computed style, supported layout, text shaping/font fallback, Thai/Unicode handling, layout, paint/display list, rasterization/compositing policy, viewport, scrolling, hit testing, input, invalidation และ frame lifecycle

CPU Software Rasterizer v0 ใน PR #114 เป็น deterministic prototype/test backend สำหรับพิสูจน์ rasterization และ regression เท่านั้น ยังไม่ได้รับเลือกเป็น production backend. WebRender/SWGL หรือ backend อื่นยังเป็น candidate rendering backend ไม่ใช่สิ่งทดแทน RAIN-owned HTML/DOM/CSS/layout โดยอัตโนมัติ การเลือก production backend ต้องผ่านการวัด Android render/readback, pixel correctness, PFD transport, performance, license และ security พร้อม Owner acceptance ก่อนใช้จริง

## 4. Reference Study Policy — Firefox Browser + RAIN-Research Video Downloader

แหล่งอ้างอิง 2 ชุดที่ Owner จัดเตรียมมี **หน้าที่ศึกษาแยกกันอย่างชัดเจน** ดังนี้:

- **`Firefox-Research-Full.zip` (`org.mozilla.firefox`) — แหล่งอ้างอิงหลักสำหรับ Browser:** ใช้ศึกษาการทำงานและสถาปัตยกรรม Browser เช่น Browser UI/state, address/navigation, tabs/session, page lifecycle, engine integration, process/IPC, networking, permissions, storage, Web Platform, rendering interfaces, security และ Android Browser integration เท่าที่ APK ที่ decompile เปิดเผยได้
- **`RAIN-Research-Full.zip` (`videoplayer.videodownloader.downloader`) — แหล่งอ้างอิงหลักสำหรับการดาวน์โหลดวิดีโอ:** ใช้ศึกษาการตรวจจับ media/video, resource observation ที่เกี่ยวกับการหาแหล่งวิดีโอ, candidate metadata/grouping, candidate review/selection, download queue/transfer, background download, Player และการส่งต่องานระหว่างส่วนต่าง ๆ ของแอป

**ขอบเขตที่ห้ามสับสน:** `RAIN-Research-Full.zip` ไม่ใช่ตัวอย่างหลักสำหรับออกแบบหรือยืนยันการทำงานของ RAIN Browser และไม่ใช่ Browser Engine reference แม้ภายในแอปตัวอย่างจะมีหน้าจอ Browser หรือคลาส Android WebView อยู่ก็ตาม โค้ด WebView/Browser host เหล่านั้นให้ถือเป็นเพียงบริบทประกอบเพื่อเข้าใจว่าแอปดาวน์โหลดวิดีโอเชื่อมการตรวจจับสื่อกับหน้าเว็บอย่างไรเท่านั้น ห้ามใช้เป็นหลักฐานกำหนด Browser architecture, Browser behavior หรือ Engine implementation ของ RAIN; เรื่องเหล่านี้ให้ยึด Firefox archive และเอกสาร/implementation ของ RAIN เป็นหลัก

ทั้งสอง ZIP เป็น APK-derived/decompiled material สำหรับ static inspection ไม่ใช่ original source repositories หรือ complete Kotlin/Gradle projects และไม่ใช่หลักฐาน runtime โดยตัวมันเอง

**ข้อบังคับการรับช่วงงาน:** อ่านเอกสาร canonical ทั้ง 12 ไฟล์จาก `main` (Master Index และเอกสารเจ้าของเรื่อง 11 ไฟล์) ก่อนเริ่มงานทุกครั้ง จากนั้นเลือกศึกษา archive ตาม subsystem ที่กำลังทำ:
- งาน Browser/Engine/Web Platform ให้ศึกษา Firefox archive เป็นหลัก; ตรวจ RAIN-Research เฉพาะเมื่อมีคำถามเรื่องจุดเชื่อมต่อ media/download ที่เกี่ยวข้องโดยตรง และห้ามนำ WebView ภายใน RAIN-Research มาเป็น Browser reference
- งาน Media Detection/Video Downloader/Player handoff ให้ศึกษา RAIN-Research archive เป็นหลัก; ใช้ Firefox เฉพาะเมื่อมีประเด็น Android/platform หรือแนวคิดข้ามระบบที่เกี่ยวข้องจริง ไม่ใช่เพื่อแทนหลักฐานการดาวน์โหลดวิดีโอ
- หากงานมี cross-module boundary ให้ตรวจเฉพาะส่วนที่เกี่ยวข้องของแต่ละ archive ตามหน้าที่ข้างต้น และระบุเหตุผลที่เลือกตรวจ

หากข้อมูลจาก archive ไม่เพียงพอให้ระบุ `NOT VERIFIED` ห้ามสรุปแทนหลักฐาน

1. ZIP inventory, checksum, version/commit provenance และ directory/module map ของ archive ที่เกี่ยวข้อง
2. Firefox: Browser UI/state, navigation, tabs/session, engine/platform boundary และ Android Browser integration
3. Firefox: process/IPC, networking, permissions, storage, security และ Web Platform/rendering interfaces
4. RAIN-Research: media/video detection, resource observation, candidate metadata/grouping และ source lifecycle
5. RAIN-Research: candidate review/selection, download queue/transfer, background work, Player และ handoff
6. ทั้งสอง archive ตามความเกี่ยวข้อง: Android integration, error/recovery, performance/security evidence, notices/dependencies และ reuse disposition

แต่ละ finding ต้องระบุ path/file หรือ subsystem, สิ่งที่ยืนยันได้, test/reference, ประโยชน์ต่อ RAIN, ข้อจำกัด และ disposition: STUDY ONLY / REIMPLEMENT / CANDIDATE FOR REVIEW / REJECTED / APPROVED FOR USE

ห้ามอ้างว่าศึกษาครบหาก inventory/coverage ของ archive ที่เกี่ยวข้องยังไม่ครบตามหน้าที่ใน §4 การศึกษาจาก ZIP ไม่อนุมัติ source import โดยอัตโนมัติ

ข้อห้าม: ห้ามคัดลอก Firefox ทั้งชุดหรือ embed GeckoView, complete Gecko/libxul หรือ Fenix; ห้ามนำ branding/logo/product assets หรือ decompiled APK code มาใช้; ห้าม cherry-pick/import source หรือ dependency โดยไม่มีการตรวจ pinned provenance, license/notices, generated sources, dependency/build closure, security, Android/ARM64 integration และ Owner approval แยก

### 4.1 ตำแหน่งไฟล์อ้างอิงใน ChatGPT Library — ค้นหาให้พบได้ทันที

ไฟล์ ZIP ต้นฉบับทั้งสองชุดถูกเก็บไว้ใน **ChatGPT Library ที่โฟลเดอร์ราก (Library root)** ไม่ใช่ path ใน GitHub Repository หรือ path บนเครื่อง Termux

| ไฟล์ | ตำแหน่งใน Library | ขนาดที่ตรวจพบ | Package / หมายเหตุ |
|---|---|---:|---|
| `Firefox-Research-Full.zip` | `/Firefox-Research-Full.zip` | 179,759,155 bytes | Firefox reference archive; ตรวจ package identity จาก manifest ภายในก่อนอ้างเวอร์ชัน |
| `RAIN-Research-Full.zip` | `/RAIN-Research-Full.zip` | 113,644,054 bytes | `videoplayer.videodownloader.downloader`; แอปดาวน์โหลดวิดีโอที่ Owner ระบุเป็นแอปตัวอย่าง |

**วิธีค้นหาในครั้งถัดไป**
1. เปิด ChatGPT **Library** จากเมนูแอป
2. ค้นหาด้วยชื่อไฟล์แบบตรงตัว `Firefox-Research-Full.zip` หรือ `RAIN-Research-Full.zip`
3. เปิดไฟล์ ZIP จากผลค้นหา แล้วใช้ Files/Library retrieval เพื่ออ่านหรือ materialize เมื่อจำเป็น
4. หากค้นไม่พบ ให้ตรวจ Library search และสิทธิ์เข้าถึงก่อน ห้ามสรุปว่าไฟล์สูญหายจากการค้นหาใน Termux เพราะ Library ไม่ใช่พื้นที่จัดเก็บเดียวกับ `/storage/emulated/0/Download/`

**ข้อควรระวัง**
- path ที่ขึ้นต้นด้วย `/` ในตารางเป็น Library item path ไม่ใช่ URL และไม่ใช่ absolute filesystem path ที่นำไปรันใน Termux ได้
- สำเนาที่พบใน Termux เช่น `/storage/emulated/0/Download/Firefox-Research/` และ `/storage/emulated/0/Download/RAIN-Research/` เป็นคนละตำแหน่งกับไฟล์ ZIP ใน Library; ตรวจ checksum ก่อนถือว่าเป็นสำเนาที่ตรงกัน
- ขนาดไฟล์ข้างต้นเป็น metadata ที่ตรวจพบขณะเปิด Library เมื่อ 20 ธันวาคม 2026 ไม่ใช่ checksum หรือหลักฐาน provenance
- ทั้งสอง archive เป็น APK/decompiled static-inspection material ไม่ใช่ original source projects; ข้อจำกัดด้าน provenance, license, security และการห้ามคัดลอกโค้ดยังคงมีผลตาม §4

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

Roadmap B0–B14 เป็นแผนผลิตภัณฑ์ร่วมของ Browser และ Downloader แต่แต่ละ Feature มี ownership และ dependency แยกกัน การทำงานให้เดินตามลำดับ Phase และ Acceptance Gate; อนุญาตให้ทำงานย่อยคู่ขนานได้เฉพาะเมื่อ dependency/contract พร้อมและไม่ข้าม Phase Gate หรือเปลี่ยน ownership

**หลักการจัดลำดับ**
- B0–B3 เป็นงานที่ผ่านการตรวจรับแล้วตามหลักฐานใน §9 และห้ามย้อนทำซ้ำเพียงเพราะมีการจัด Roadmap ใหม่
- B4–B14 เป็นลำดับงานถัดไปที่ปรับตาม dependency: Web Platform → Layout/Rendering → Native readiness → Browser runtime/network → Browser UI → Media observation → Candidate selection → Downloader transfer → Player/Offline → Compatibility → Final Acceptance
- แผนละเอียดจัดทำทีละ Phase ตาม §11; ห้ามเริ่ม Phase ถัดไปก่อน Phase ปัจจุบันผ่านเกณฑ์ของตน เว้นแต่งานย่อยที่ระบุชัดว่า independent และไม่ถูกใช้เป็นหลักฐานปิด Phase
- ทุก Phase ที่ออกแบบหรือแก้ไข subsystem ต้องเลือกศึกษา archive ตาม ownership ใน §4: Firefox สำหรับ Browser/Engine/Web Platform และ RAIN-Research สำหรับ Media Detection/Video Downloader/Player; ตรวจอีก archive เฉพาะเมื่อมี cross-module หรือ Android/platform dependency ที่เกี่ยวข้องโดยตรง ไม่บังคับเปรียบเทียบทั้งสอง archive ในทุก subsystem; บันทึกเหตุผล, path/findings และ evidence limits ตาม §4 และ §11
- งานที่ไม่อยู่ใน Product Goal หรือถูก Owner ตัดออกให้เป็น deferred scope ไม่เพิ่มเข้ามาเอง

| Phase | ขอบเขตและผลส่งมอบ | Exit criteria |
|---|---|---|
| B0 — Product Direction & Baseline | ยืนยัน Browser + Downloader product goal, invariants, reference inputs, non-goals, dependency map และ detailed plan ของ B1 | Owner-confirmed scope; B1 study plan, inventory method และ evidence template พร้อม |
| B1 — Separated Reference Study | ศึกษา Firefox ZIP สำหรับ Browser/Engine/Web Platform และศึกษา RAIN-Research-Full.zip สำหรับ video/media detection, candidate selection, Downloader และ Player ตามหน้าที่แยกกันใน §4 | แยก inventory/checksum/provenance และ coverage matrix ตาม archive; findings, unknowns, risks, reuse disposition และ B2 plan พร้อม โดยไม่ใช้ RAIN-Research เป็น Browser reference |
| B2 — Integrated System Architecture | ออกแบบ Browser Engine, Media Detection, Candidate model, Selection UI, Downloader queue/engines, Player handoff และ Core contracts/events; กำหนด ownership/security/data flow | Architecture/sequence/state diagrams, contracts, threat model, dependencies และ test strategy ผ่าน review; ไม่มี feature-to-feature direct dependency |
| B3 — Engine & Android Runtime Foundation | วางรากฐาน INSEE JavaScript Engine, SINGTO Rendering Engine, Android host/renderer boundary, process/IPC และ resource lifecycle | Foundation build/link, host/runtime harness, Renderer process/IPC/PFD/Cancellation/resource-lifecycle tests และ Emulator validation ผ่านบน exact compatible heads; physical N4/N6/N9 cases ถูกบันทึกไว้ B14; unknowns/native risks ระบุชัด |
| B4 — Web Platform Foundation | HTML tokenization/tree construction, DOM mutation/query/events, CSS parsing/selector/cascade, deterministic JS event-loop/Web API subset และ inert resource interfaces ตาม Declared Support Profile | Support Profile v2 ถูก implement ตามขอบเขต; HTML/DOM/CSS/scheduler/resource regression suites ผ่าน; unsupported behavior fail-closed/inert; B3 regression และ Android 16 Emulator validation ผ่าน |
| B5 — Layout & Rendering Foundation | Layout tree/algorithms, text shaping/font fallback, Thai/Unicode, viewport, paint/display list, raster/frame output, resize/scroll/input baseline | Deterministic layout/visual/readback/pixel tests ผ่านตาม declared environments; prototype/test backend แยกจาก production backend; Emulator evidence ครบ |
| B6 — Production Rendering & Native Readiness | พัฒนา/ประเมิน SINGTO production rendering backend, Android integration, readback/PFD, ABI/dependency/security และ performance baseline; ทบทวน INSEE source/license/provenance gate แยกต่างหาก | SINGTO production path ผ่าน build/link, host tests และ Android 16 Emulator integration; INSEE gate มีผลตรวจและ provenance ชัดเจน หากยัง BLOCKED ห้าม integrate/package/transfer/redistribute binary และต้องคง JavaScript execution disabled; การผ่าน B6 ไม่ถือว่า INSEE license gate ผ่าน |
| B7 — Browser Host, Navigation & Network | เชื่อม Browser Host กับ B4/B5/B6 ผ่าน contracts; tab/document lifecycle, navigation state, HTTP(S), TLS, redirects, origin policy, subresources, cancellation และ request provenance | Browser Host/network lifecycle และ security tests ผ่าน; Emulator เปิดหน้าเว็บตาม non-scripted declared profile ได้; JavaScript-capable acceptance ทำได้ต่อเมื่อ INSEE license/provenance gate ผ่านและ runtime integration ได้รับอนุญาต |
| B8 — Browser Product UI & Controls | Homepage, address/search, tabs, navigation controls, history, bookmarks, settings, site permissions, download entry point, menus และ accessibility | UI actions เชื่อมกับ Browser Host จริง; preferences/session persistence ตาม policy; UI/lifecycle/accessibility/Thai input tests ผ่านบน Emulator |
| B9 — Browser Background Media Observation | Browser Host ตรวจจับ media/resource observations แบบ background, ผูก tab/page/origin/navigation generation/provenance, ตรวจ source validity และออก opaque SourceHandle ผ่าน Core | Observation ไม่เปิด UI หรือ enqueue เอง; source handle มี provenance/lifecycle ถูกต้อง; stale/unsupported/protected sources fail closed; contract/security tests ผ่าน |
| B10 — Downloader Candidate Review & User Selection | Downloader ขอ safe metadata/source inspection ผ่าน Browser capability, aggregate/deduplicate candidates, เป็นเจ้าของ candidate view model/selection state และส่งข้อมูลให้ App UI แสดง selection panel; รองรับ rename/select/select all และ explicit confirmation | Panel เปิดจาก user action; metadata มาจาก Browser provider; ไม่มี queue task ก่อน user confirmation; stale/unsupported/protected candidates fail closed; ไม่มีการ bypass DRM/paywall/authentication/access control |
| B11 — Downloader Engine & Queue | Direct transfer, authorized request context ภายใน Downloader, HTTP Range/resume เมื่อ server รองรับ, queue/progress/pause/resume/retry/cancel, background lifecycle, staging/validation/file management | Transactional state machine; transfer/recovery/integrity/security tests ผ่าน; READY หลัง validation เท่านั้น; generic file/APK download ไม่ regression; HLS/manifest child enumeration ยังคง DEFERRED และ OUT OF SCOPE |
| B12 — Player & Offline Integration | Shared Player สำหรับ Online/Offline, validated handoff จาก Downloader, Offline save/library, retention policy และ Core event integration | Playback/first-frame, failed-handoff recovery, file validation, Offline lifecycle/retention และ cross-module contract tests ผ่าน |
| B13 — Compatibility, Stability, Security & Performance | Real-site matrix, media-source matrix, download format/protocol matrix, long session, crash/recovery, memory/CPU/frame/transfer performance และ security regression | Coverage/known limitations วัดได้; critical security/data-isolation issues ไม่มี; performance thresholds ได้รับ Owner approval; unsupported JavaScript/native cases ถูกระบุจนกว่า INSEE gate จะผ่าน |
| B14 — RAIN Browser + Downloader Final Integrated Acceptance | End-to-end Browser → Observation → Candidate Review → User Confirmation → Queue → Transfer → Validation → Player/Offline; consolidated physical Android acceptance, regression, security และ final report | Required CI/test suites และ Emulator regression ผ่านบน integrated exact commit; mandatory physical-device N4/N6/N9 และ device-specific tests ผ่านบน Owner phone; INSEE license/provenance gate และ required runtime integration ผ่าน; evidence ครบและ Owner acceptance |

**Native Gate interpretation**
- N4/N6/N9 เป็น physical-device acceptance cases และคง OPEN / NOT RUN จนกว่าจะทดสอบบนอุปกรณ์จริงใน B14; การ defer ไม่ใช่ PASS หรือ waiver
- N5 historical PASS หมายถึงผล ARM64 build/feature-closure ตามขอบเขตเดิมเท่านั้น ไม่ใช่หลักฐานว่า SINGTO production backend ผ่าน B6
- B6 ต้องพิสูจน์ SINGTO production path บน CI/host/Emulator; B14 จึงพิสูจน์ physical-device rendering/readback/PFD และ combined behavior
- INSEE License/Provenance เป็น hard gate แยกจากผล CI: ห้ามนำ INSEE native binary เข้า APK, integrate, transfer หรือ redistribute จนกว่าจะผ่านการตรวจและได้รับอนุญาตอย่างชัดเจน หากยัง BLOCKED B14 Product Acceptance ต้อง BLOCKED ด้วย

**Dependency และ ownership rules**
- B4 → B5 → B6 → B7 เป็น dependency ของ Browser Engine/Host; B8 ต้องใช้ Browser Host ที่ผ่าน B7
- B9 เป็น Browser-owned background observation; B10 เป็น Downloader-owned candidate aggregation/review/selection; B11 เป็น Downloader-owned queue/transfer
- B12 ใช้ validated asset capability/lease จาก Downloader และ Offline ownership; ห้ามอ่านฐานข้อมูลหรือ path ภายในข้ามโมดูล
- Downloader ห้ามอ่าน DOM, scan page resources หรือสร้าง authenticated source request เอง; ต้องเรียก Browser source-provider capability ผ่าน Core สำหรับ inspect/revalidate/open
- Browser ไม่สร้าง candidate catalog, selection state หรือ download queue; Core เป็น thin contract/event hub และไม่รู้จัก module list
- Browser/Downloader/Player/Offline ห้ามเรียกกันโดยตรง; ใช้ Core contracts/events และห้ามส่ง Cookie, Authorization, Token, Referer หรือ raw request headers ใน Core payload
- HLS/manifest child-resource enumeration ถูก defer ตาม B2 Owner decision; ห้ามนำกลับเข้า B11 โดยอาศัยข้อความเก่าหรือ prototype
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

- B0–B2: **COMPLETED** ตาม scope ที่ตรวจรับแล้ว ได้แก่ Product Direction/Baseline, Dual Reference Study และ Integrated System Architecture; ไม่ย้อนทำซ้ำจากการปรับ Roadmap
- B3: **PHASE VALIDATION PASS / CLOSED** บน `main` source commit `e5f8a2314ed30d357a2c24066eac6ff345db49df` (ดู §22 และ `09_STATUS.md` §32); ไม่เปิด B3 ใหม่เพียงเพราะมีการจัดลำดับ B4–B14
- B4: **PHASE VALIDATION PASS / CLOSED** บน exact source/test commit `2877fe5b363edac9c91325bb0d19f207086b7baa`; ดู §23 และ `10_QUALITY.md` §20.7
- B5: **HISTORICAL PHASE VALIDATION PASS / CLOSED** บน exact source/test commit `acd5d92d47e05d2359808f357b2b9592e2441b86`; ดู §24.8 และ `10_QUALITY.md` §20.8. ผลนี้ไม่ปิด performance issue ที่ตรวจพบภายหลังใน B6 integration validation
- B6: **PHASE VALIDATION PASS / CLOSED** on compatible source/test heads `d323ccc4571a791419f320f4e7825241b4dbb88e` (SINGTO) and `cbfd8b08e10867351f9ebc5f5ed29357844faa57` (Android Build/Signed Release). The SINGTO run and artifact, unchanged performance budgets, ABI/dependency audit, PFD/lifecycle and resize/delayed-release evidence are recorded in `09_STATUS.md §43`. Physical N4/N6/N9 remain OPEN / NOT RUN for B14; INSEE License/Provenance remains BLOCKED and JavaScript execution disabled; native Release packaging/transfer remains outside this acceptance.
- B7: **PHASE VALIDATION PASS / CLOSED** on `main` source/test SHA `cbfd8b08e10867351f9ebc5f5ed29357844faa57`. Dual-reference findings, Browser Host/network/security coverage, Emulator HTTP/HTTPS/TLS, B5 layout and SINGTO/PFD frame evidence are recorded in `09_STATUS.md §43`. Acceptance is limited to the non-scripted declared profile; no JavaScript-capable acceptance is claimed.
- B8: **IN PROGRESS / NOT ACCEPTED**. Browser Product UI and Controls source/tests are present on `main`; implementation scope and the current Android instrumentation failure are recorded in `09_STATUS.md §44`. Do not claim B8 PASS until the consolidated Emulator acceptance cycle passes.
- B9–B14: **NOT STARTED**. Retain all later dependency and acceptance gates. Existing code/prototypes must be mapped as evidence/reuse candidates and are not automatically accepted.
- N4/N6/N9: **OPEN / NOT RUN**, physical-device tests deferred to B14 Final Integrated Acceptance; deferral is not PASS/waiver
- N5: historical ARM64 build/feature-closure PASS เท่านั้น; production SINGTO backend acceptance is a B6 requirement and is not implied by historical N5 PASS
- INSEE License/Provenance: **BLOCKED** for app integration, APK packaging, native binary transfer or redistribution; this restriction is independent of B3 PASS and remains a hard prerequisite for JavaScript-capable product acceptance
- การอนุมัติ Roadmap นี้ไม่อนุมัติเปลี่ยน Source Code, dependencies, build files, manifest, AIDL/PFD contract, Core contracts, signing หรือ workflow

## 10. การจัดการผลงานและหลักฐานเดิมภายใต้ Roadmap ปัจจุบัน

การปรับ Roadmap ครั้งนี้เป็นการจัดลำดับงานที่ยังไม่เสร็จ **ไม่ใช่การเริ่มโครงการใหม่** และไม่ย้อนทำ B0–B3 ที่ผ่านการตรวจรับแล้ว

1. **รักษาสถานะที่ตรวจรับแล้ว:** B0–B2 คงสถานะ COMPLETED และ B3 คง PHASE VALIDATION PASS / CLOSED ตามหลักฐาน exact commit ที่ระบุใน §9; ห้ามเปลี่ยนเป็น NOT STARTED หรือบังคับทำซ้ำเพียงเพราะเลข Phase/ลำดับงานหลัง B4 เปลี่ยน
2. **ตรวจของเดิมสำหรับ Phase ที่ยังไม่เริ่ม:** source, prototype, tests, CI results และเอกสารที่เกี่ยวข้องต้อง map กับ B4–B14 ใหม่ พร้อมระบุ exact branch/commit, scope และ evidence ที่พิสูจน์ได้
3. **กำหนด disposition:** REUSE AS-IS, MODIFY/IMPROVE, REBUILD, RESEARCH/VERIFY, HISTORICAL/SUPERSEDED หรือ OBSOLETE พร้อมเหตุผล; การมี code หรือ CI PASS ในอดีตไม่ทำให้ Phase ใหม่ผ่านโดยอัตโนมัติ
4. **รักษา provenance และ boundaries:** ห้ามนำ decompiled code, assets, binaries หรือ dependencies จาก reference archives มาใช้; การ reuse ต้องสอดคล้องกับ architecture/security และได้รับอนุมัติตาม change-control
5. **แยกผลตรวจรับกับหลักฐานประกอบ:** Phase ที่ปิดแล้วคงสถานะเดิม; evidence จาก prototype หรือ partial work ของ Phase อื่นใช้เป็นข้อมูลประกอบได้ แต่ต้องตรวจ acceptance ของ Phase เป้าหมายบน exact compatible commit ใหม่
6. **ไม่ลบประวัติ:** เอกสาร/branch/PR เก่าที่ถูกแทนที่ให้ระบุ HISTORICAL/SUPERSEDED และเก็บหลักฐานที่จำเป็น ห้ามลบ branch, commit หรือเอกสารโดยไม่มีการตรวจและอนุมัติแยกต่างหาก
7. **ดำเนินงานต่อจากสถานะจริง:** ใช้ §7 เป็นลำดับหลักและ §11 เป็นกฎ progressive planning; B6 เป็นจุดทำงานปัจจุบันตาม §25 และ §24.9 โดยไม่เริ่ม B0 ใหม่

การเปลี่ยนแปลงนี้เป็นการปรับเอกสาร Roadmap และ phase mapping เท่านั้น ไม่อนุมัติการเปลี่ยน Source Code, dependencies, build files, manifest, AIDL/PFD contract, Core contracts หรือ workflow

## 11. Progressive phase planning — one B at a time

Roadmap B0–B14 เป็นกรอบระดับหลักที่กำหนดไว้ล่วงหน้า ส่วนรายละเอียดเชิงลึกต้องจัดทำแบบต่อเนื่องจากผลลัพธ์ของ Phase ก่อนหน้า โดยห้ามข้าม Phase หรือวางแผนรายละเอียดล่วงหน้าหลาย B

1. **B0 วางแผน B1:** B0 ต้องยืนยัน Product Direction, scope, constraints, non-goals และจัดทำ B1 detailed plan สำหรับการศึกษา Firefox ZIP และ RAIN-Research-Full.zip ก่อนปิด B0
2. **B1 วางแผน B2:** ระหว่าง B1 ให้ใช้ผลการศึกษาและ comparative findings มาจัดทำ B2 architecture plan ก่อนปิด B1
3. **B2–B13 ใช้กฎเดียวกัน:** แต่ละ B ต้องจัดทำ detailed plan ของ B ถัดไปเพียงหนึ่ง B โดยอิงผลลัพธ์, evidence, gaps, risks และ decisions ที่ยืนยันได้จากงานปัจจุบัน
4. **Reference review เป็นขั้นตอนบังคับ:** ก่อนออกแบบหรือแก้ไข subsystem ใน B ปัจจุบัน ต้องตรวจ archive ที่ตรงกับหน้าที่ของ subsystem ตาม §4: Firefox สำหรับ Browser/Engine/Web Platform และ RAIN-Research สำหรับ Media Detection/Video Downloader/Player; ตรวจอีก archive เฉพาะเมื่อมี cross-module dependency ที่เกี่ยวข้องโดยตรง ไม่บังคับนำทั้งสองมาเทียบใน subsystem เดียวกัน บันทึก path/file/class/method, behavior, lifecycle, error handling, security, tests, evidence limits และ disposition ของแต่ละ finding
5. **เลือกแนวทาง RAIN หลัง comparative review:** ต้องอธิบายเหตุผลที่เลือกหรือไม่เลือกแนวทางจาก reference; ห้ามคัดลอก decompiled code, assets, binaries หรือ dependencies และห้ามถือ static trace เป็น runtime proof
6. **หลักฐานไม่ครบให้หยุดเฉพาะงานที่พึ่งหลักฐานนั้น:** ระบุ BLOCKED / NOT VERIFIED พร้อม archive/path หรือข้อมูลที่ขาด และแจ้ง Owner; ห้ามเดาหรือข้ามขั้นตอน
7. **ห้ามเริ่ม B ถัดไปก่อนปิด B ปัจจุบัน:** B ปัจจุบันต้องผ่าน scope/acceptance, tests และ evidence พร้อมแผน B ถัดไปที่ตรวจสอบแล้ว จึงปิดได้และเริ่ม Phase ถัดไปได้
8. **ไม่กำหนดรายละเอียดแทนผลการศึกษา:** แผน B ถัดไปต้องระบุ objective, scope, tasks, dependencies, risks, implementation approach, test strategy, acceptance criteria และ required evidence ตามข้อมูลที่มีในเวลานั้น
9. **ปรับแผนได้โดยมีเหตุผล:** หากผลการทำงานพบข้อมูลใหม่ ให้ปรับ detailed plan ของ B ถัดไปก่อนเริ่มงาน พร้อมบันทึกเหตุผลและผลกระทบ โดยไม่เปลี่ยนเป้าหมาย/ขอบเขตระดับหลักของ Roadmap โดยพลการ
10. **ควบคุม Scope Creep:** งานที่ค้นพบเพิ่มเติมแต่ไม่จำเป็นต่อ Product Goal หรือ acceptance ของ B0–B14 ให้บันทึกเป็น deferred/future work ไม่เพิ่มเข้า scope ปัจจุบันโดยอัตโนมัติ หากจำเป็นต้องเปลี่ยน Roadmap ให้เสนอ Owner พิจารณาอนุมัติก่อน
11. **B14 เป็นจุดสิ้นสุดของ Roadmap นี้:** งานใหม่หลัง B14 ต้องเป็นข้อเสนอ/โครงการระยะถัดไป ไม่ขยาย B14 อย่างไม่มีขอบเขต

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

## 14. B1 dual-reference study — findings and disposition (2026-12-13)

### 14.1 Archive identity and integrity

| Archive | Observed package/version | Inventory | Integrity | SHA-256 |
|---|---|---:|---|---|
| `Firefox-Research-Full.zip` | `org.mozilla.firefox` 161.0.1 (versionCode 2016199487) | 30,447 entries; 24,268 decompiled Java files | ZIP CRC PASS | `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1` |
| `RAIN-Research-Full.zip` | `videoplayer.videodownloader.downloader` 2.0.1 (versionCode 101) | 69,944 entries; 30,639 decompiled Java files | ZIP CRC PASS | `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0` |

CRC confirms archive integrity only. Neither archive contains the original app's Kotlin/Gradle project, Git repository metadata or complete application test suite. Firefox JADX reported 358 errors. RAIN's decompiled trees include 9,629 obfuscated `defpackage` classes; the research report's app-owned index does not cover all of them. RAIN's `Decompiled` and `Browser-Report` trees are alternate extractions, not independent corroborating sources.

### 14.2 Firefox reference findings

- Browser UI/state: `BaseBrowserFragment`, `BrowserStore`, `BrowserState` and `TabSessionState` show a Compose-integrated browser UI and typed, Redux-like state/store architecture.
- Engine boundary: `GeckoEngine` / `GeckoEngineSession` adapt Gecko runtime/session APIs and delegate navigation, progress, content, permissions, prompts, history, media and translation events. Native HTML/DOM/CSS/JS/network implementation resides in native runtime binaries, not the decompiled Java layer.
- Downloads: `DownloadsFeature`, `DownloadMiddleware`, `AbstractFetchDownloadService`, `DownloadState`, `DownloadEntity` and `FetchDownloadManager` show queue/state/storage/service separation, pause/resume/cancel, HTTP Range and ETag handling, and resume outcomes (continue/restart/fail).
- Media: `GeckoMediaSessionDelegate` / `MediaSessionFeature` concern playback metadata and Android media-session control; `GeckoMediaDelegate` concerns recording/capture permissions. These are not proof of general media-resource extraction.
- Permissions: `GeckoSitePermissionsStorage` demonstrates persistent site-permission storage/integration.
- Archive limitations: no original build/test project; third-party notices exist, but no complete Mozilla source provenance/root license package was established from this ZIP. Native engine libraries are not approved for RAIN reuse.

Disposition: STUDY ONLY / ADAPT AS DESIGN for state ownership, engine adapter boundaries, download state transitions and permission separation. GeckoView, Fenix, `libxul`, decompiled code, branding and native binaries are REJECTED for import under the current product direction.

### 14.3 RAIN reference application findings

- Browser: `MainActivity` / `BrowserActivity` use a WebView subclass (`te5`) and wrapper/configuration (`qg3`). The observed configuration enables JavaScript, DOM storage/database, content access, third-party cookies and mixed content; it also adds multiple JavaScript bridges globally. This is a legacy behavior trace, not a safe RAIN baseline.
- Tabs: `y70` manages tabs and a bounded WebView pool with LRU reuse and saved state.
- Resource/media candidates: `ug3` intercepts WebView resource requests; `k70` handles service-worker requests; `kg3` receives direct WebView download callbacks. `ht6` represents candidate metadata and `c69` stores/deduplicates candidates by page URL. A user-initiated drawer/panel path exists; static trace indicates it is not automatically opened merely because a candidate appears.
- Security boundary: observed paths pass request headers and Cookie values into legacy download/candidate flows; global JavaScript bridges and permissive WebView settings require a different security design. None of these credentials/header behaviors may be copied into Core contracts or events.
- Downloader: `p64`, `el1` and `lk1` trace task creation, FileDownloader dispatch and transfer workers; storage helpers include SQLite-backed records. This supports a legacy direct-transfer/task-management design, but does not establish production-grade end-to-end reliability for RAIN's new Downloader.
- Player: `XVideoView`, `BasePlayerActivity` and `AcePlayerActivity` show local/player and FFmpeg-related paths. `.m3u8` playback exists, but a complete app-owned HLS segment downloader was not independently established. Offline web-page capture was not proven.
- Provenance/license: archive contains third-party notices and some library license files, but no app-level source license, full native-library licensing evidence or source/build repository. Do not import decompiled code or native libraries.

Disposition: STUDY ONLY / ADAPT AS DESIGN for candidate lifecycle, tab association, explicit user selection, task lifecycle and Player separation. REIMPLEMENT RAIN-owned logic with strict origin/provenance and permission boundaries. Legacy WebView configuration, global bridges, cookie/header propagation, decompiled classes and native binaries are REJECTED for direct reuse.

### 14.4 Cross-archive coverage and unresolved evidence

| Area | Finding | Evidence limit / disposition |
|---|---|---|
| Browser UI, tabs, state | Present in both references | Design study only; no RAIN production implementation implied |
| Engine/runtime | Firefox uses Gecko native runtime; RAIN uses Android WebView | Neither supplies an approved RAIN-owned engine implementation |
| HTML/DOM/CSS/JS internals | Firefox internals are in native binaries; RAIN delegates to WebView | Internal implementation not recoverable/proven from these archives |
| Media detection/selection | RAIN resource/service-worker callbacks and candidate/panel path traced | Static analysis only; runtime behavior not tested |
| Downloader | Queue/task/transfer classes and Firefox Range/ETag patterns traced | No end-to-end runtime test suite in either archive |
| HLS | Local playback evidence; parser/SDK references exist | Complete app-owned segment download path NOT VERIFIED |
| Player/Offline | Local player and media-session patterns | Offline web-page capture NOT VERIFIED |
| Security | Legacy RAIN passes cookie/header data through old flows | Must not be copied; new brokered authorization boundary required |
| Tests | No original application test suite found in either ZIP | Runtime, compatibility and security behavior remain NOT VERIFIED |
| Licensing/provenance | Partial third-party notices/license files | No source import approved; full license/provenance closure NOT VERIFIED |

### 14.5 B1 result and reuse policy

B1 archive inventory, subsystem tracing, cross-reference findings, known unknowns and reuse dispositions are documented. This is a static research result, not runtime validation, source-license clearance or approval to import source/dependencies. Findings requiring runtime verification remain NOT VERIFIED. Owner formally accepted the B1 research scope and its evidence limitations on 2026-12-13; B1 is COMPLETE for static research only.

## 15. B2 detailed architecture plan — Browser + Downloader (ACTIVE architecture review; implementation not started)

**Objective:** define and review a secure integrated architecture before implementation, preserving `:app` as composition root, `:core` as thin contracts/events/registry, and independent Browser, Downloader, Player and Offline feature ownership. Owner approved entry into B2 on 2026-12-13. Current work is architecture review and contract specification; no implementation has started.

### 15.1 Ownership boundaries

- **App:** creates and wires feature implementations and Core providers; sole composition root.
- **Core:** versioned contracts, event transport/registry and opaque identifiers only. It must not know the module list or contain Browser/Downloader logic.
- **Browser:** owns INSEE/SINGTO runtime, tabs/pages/sessions, navigation, origin policy, network authority, resource loading and the private authorization context.
- **Downloader:** owns candidate aggregation, user-confirmed queue, transfer engines, task persistence, progress, retry/resume/cancel and final file validation.
- **Player:** owns playback session and playback state; consumes only validated handoff data through Core.
- **Offline:** owns saved-page/content lifecycle and retention policy; no direct Browser/Downloader dependency.

No feature-to-feature direct dependency is allowed.

### 15.2 Contract and data-flow proposal

1. Browser detects a resource and creates an origin/tab/page-bound candidate record.
2. Browser publishes a bounded Core event containing an opaque candidate ID plus safe metadata (type, observed time, capability/expiry state and non-secret display metadata).
3. Downloader subscribes and maintains its own candidate view; it does not receive Cookie, Authorization, Token, Referer, raw request headers or credentials.
4. User explicitly opens the media panel, selects one or more candidates and confirms Download. No automatic panel or enqueue is allowed.
5. Downloader submits an authorized-source request through a typed Core contract using an opaque source handle.
6. Browser validates handle freshness, tab/page/origin binding, redirect policy and allowed operation, then privately resolves its own request context and streams the permitted resource/descriptor. Credentials remain inside Browser's authority boundary and are never serialized into Core payloads or logs.
7. Downloader owns transfer state and validates staged output before marking it READY.
8. Player/Offline receive a validated asset identity via Core events/contracts; they do not access Browser internals or Downloader private storage directly.

### 15.3 Candidate model and lifecycle

Candidate identity must bind at minimum candidate ID, source handle, tab ID, page/navigation generation, origin identity, resource provenance, observed timestamp, capability classification, expiry and a stable fingerprint. Metadata fields are bounded and explicitly optional/unknown when not observed. Deduplication must not merge candidates across unrelated origins or page generations. Navigation, tab close, permission revocation, source expiry or renderer/session teardown invalidates or requires revalidation of affected candidates.

### 15.4 Authorized resource and network policy

The Browser remains the only authority that can resolve page-scoped authorization. The contract must define typed operations, maximum resource size/stream limits, cancellation, timeout, backpressure, redirect revalidation, origin checks and byte-range semantics. Range requests and HLS child-resource access must be designed explicitly; a parent playlist authorization must not silently authorize arbitrary child URLs or cross-origin redirects. Every child resource must be independently checked against the approved policy. No credential/header material is exposed to Core or Downloader. Unsupported/protected/authentication-bypass requests fail closed.

### 15.5 Downloader queue state machine

Define explicit, persisted and tested transitions at least for candidate-selected, queued, preparing, running, paused, retry-wait, validating, ready, failed and cancelled. Resume must validate source freshness and response range semantics (including Content-Range/ETag where available); if safe continuation cannot be proven, restart or fail according to explicit policy. Staging files are not visible as READY until container/content/integrity validation passes. Disk-full, process death, network interruption, duplicate enqueue and cancellation races require tests.

### 15.6 Player/Offline handoff

Handoff uses opaque validated asset identity and safe metadata, not raw Browser request context or untrusted paths. Player validates asset availability before playback and reports failure without mutating Browser state. Offline save is a separate explicit user action with independent lifecycle and current ~24-hour retention policy; playback buffering is not Offline saving.

### 15.7 Threat model and required tests

Threats include stale candidate replay, cross-origin redirect, DNS rebinding/SSRF, private-network access, unauthorized child-resource fetch, credential leakage, forged/oversized metadata, duplicate enqueue, path traversal, MIME/container spoofing, corrupt/truncated streams, Range mismatch, cancellation races, process death and storage exhaustion. Tests must cover contract version/size bounds, origin/tab/page binding, invalidation, redirect and child-resource policy, range/resume, queue persistence/state transitions, staging validation, secret absence in Core/logs, and feature isolation.

### 15.8 B2 work packages and exit criteria

1. Finalize module/data ownership matrix.
2. Specify Browser Engine/Tab/Session/Page and resource-loader contracts.
3. Specify origin, redirect, subresource and authorized-source broker policy.
4. Specify candidate schema, provenance, fingerprint, deduplication and expiry.
5. Specify user selection/confirmation flow and UI state.
6. Specify Downloader queue schema, state machine and transfer-engine interface.
7. Specify Player/Offline validated handoff.
8. Complete threat model and contract/state-machine/security test plan.
9. Review diagrams, failure modes and lifecycle/resource ownership.

B2 exit requires versioned typed bounded contracts, sequence/data-flow and state-machine diagrams, threat model, dependency map, test strategy and review acceptance; no feature-to-feature dependency and no secrets in Core. B2 is a planning deliverable only. Implementation must not bypass the Native Readiness gate or any separate source/dependency approval; physical N4/N6/N9 execution is deferred to B14 under the current cadence in §§7 and 20.



## 16. B2 architecture review draft — ownership and contract boundary

**สถานะ: PROPOSAL FOR OWNER REVIEW — ยังไม่ใช่ approved implementation contract**

ส่วนนี้เริ่มแปลง B2 work packages ให้เป็น architecture artifacts โดยไม่แก้ Core source หรือ feature implementation การตัดสินใจที่ยังไม่ผ่าน review ต้องคงสถานะ OPEN และห้ามนำไป implement โดยอนุมาน

### 16.1 Module and data ownership matrix

| Owner | Owns | Must not own / access |
|---|---|---|
| `:app` | Composition root, dependency wiring, module installation choices, app lifecycle coordination | Browser/Downloader business rules or persistent feature data |
| `:core` | Versioned contracts, opaque IDs, generic capability registry, bounded event routing and lifecycle/error envelope | Module list, feature business logic, URLs containing secrets, Cookie, Authorization, Token, Referer, raw request headers or credentials |
| Browser | INSEE/SINGTO runtime, tabs, pages, navigation generations, origin policy, resource loading, source observations and private authorization/source-handle mapping | Downloader queue/database, Player state or Offline library records |
| Downloader | Candidate aggregation/dedup view, user selection/confirmation, queue/task persistence, transfer engines, staging, validation and download progress | Browser cookies/session credentials, Browser private network context, Player state or Offline database |
| Player | Playback session/state, playback controls and playback failure/recovery | Browser request context, Downloader queue internals or Offline retention database |
| Offline | Saved-page/content records, explicit save lifecycle and retention/cleanup policy | Browser private authorization state, Downloader queue internals or Player session state |

Each feature persists only its own data. Cross-feature access is through Core contracts/capabilities; no feature reads another feature's database or private filesystem path. No Store module is introduced.

### 16.2 Proposed contract envelope

All cross-feature calls/events should use a versioned typed envelope with bounded payloads and explicit lifecycle metadata:

- `contractId` and `contractVersion`
- opaque `correlationId` and bounded opaque entity identifiers
- `issuedAt` and `expiresAt` where applicable
- deadline/timeout and cancellation propagation for request-response operations
- explicit result/error type; no untyped map or arbitrary serialized object
- payload size/count limits and backpressure behavior

Core's registry should resolve a generic capability contract/provider, not a feature name. `:app` wires the Browser implementation of the authorized-source capability and the relevant consumers. This keeps Core independent of the installed module list and prevents Downloader from depending on Browser classes.

### 16.3 Proposed Browser-to-Downloader candidate event
`MediaCandidateObservedV1` is a proposal for a bounded event containing:

- opaque `candidateId` and opaque `sourceHandle`
- opaque tab/page/navigation-generation references
- observed timestamp and expiry
- bounded `mediaKind` / capability classification
- optional sanitized display metadata (title, MIME/container, duration, dimensions, size) only when actually observed- stable fingerprint that does not expose secret query parameters

The event must not contain source URL, Cookie, Authorization, Token, Referer, request headers, credentials, JavaScript objects or arbitrary response headers. Downloader owns the aggregate candidate view and deduplication; Browser retains the private mapping from `sourceHandle` to its authorized source context.

### 16.4 Proposed authorized-source capability

Downloader should request bytes by opaque handle through a generic Core capability, rather than reconstructing an HTTP request or receiving Browser credentials. Proposed operations:

1. `inspectSource(handle)` — return bounded safe metadata and supported operations.
2. `openSource(handle, range, validatorToken, cancellation)` — return a bounded response descriptor/stream plus safe response metadata.
3. `enumerateChildSources(handle)` — where a supported manifest format is approved, return opaque child handles and safe variant/rendition metadata; never expose child URLs or signed query strings to Core/Downloader.
4. `releaseSource(handle)` — release retained source resources and invalidate the handle when lifecycle ends.

The Browser provider validates tab/page/navigation generation, origin, expiry, permission, redirect chain and operation on every call. Redirects and child resources are revalidated independently. Cross-origin authorization is denied by default unless an explicit policy later permits the resource without forwarding credentials. Range and resume requests must be checked against the current source validator; the validator token is opaque to Downloader.

Large byte payloads should use a bounded streaming/descriptor transport with explicit ownership, close semantics, cancellation and backpressure. A `ParcelFileDescriptor` transport is a candidate, not yet a final selection; B2 must compare it with an in-process stream contract against the actual process boundary and test requirements.

### 16.5 Proposed user-confirmed flow

1. Browser observes a resource and creates a private source handle bound to tab/page/navigation generation and origin.
2. Browser emits `MediaCandidateObservedV1` with opaque identifiers and safe metadata.
3. Downloader aggregates/deduplicates candidates; browsing UI is not interrupted.
4. The user explicitly opens the download/media panel. The panel and candidate selection state are owned by Downloader, surfaced through the app's approved UI composition.
5. User selects candidate(s), confirms, and only then Downloader creates queue tasks.
6. Downloader obtains bytes only through the authorized-source capability; invalid/expired handles are rejected or revalidated.
7. Downloader writes to private staging, validates the output, and only then publishes a validated asset identity.
8. Player/Offline consume validated asset identities through their own contracts; they do not read Browser or Downloader private storage directly.

### 16.6 Candidate and handle invalidation

A source handle is bound to candidate fingerprint, tab, page, navigation generation, origin identity, capability set and expiry. It becomes invalid or requires revalidation on navigation, tab close, page/session teardown, permission revocation, origin change, source expiry or renderer crash/restart. Stale events and replayed handles must fail closed. Candidate aggregation must not merge entries across different origins or page generations.

### 16.7 Queue-state reconciliation — proposal prepared; Owner review OPEN

The detailed proposed Greenfield queue model is now recorded in §16.12 and mapped into `05_DOWNLOADER.md` §13. It separates durable task states from transient worker/UI operation markers and adds process-death recovery. This resolves the documentation-level reconciliation draft; state names, transitions and retry semantics remain unapproved until Owner review.

### 16.8 Open architecture decisions

- Choose the byte transport after confirming whether Browser and Downloader run in the same or separate Android process; compare bounded Kotlin Flow/stream with `ParcelFileDescriptor` lifecycle and backpressure.
- Finalize generic Core capability registration/invocation shape without module-name lookup or feature dependency.
- Define source-handle persistence policy: preferred default is process/session-scoped and non-persistent; resume after process death must reacquire and revalidate through Browser rather than persist credentials/context.
- Review/accept the proposed durable/transient queue states and process-death recovery semantics in §16.12.
- Define validated asset ownership and opaque asset access for Player/Offline without exposing filesystem paths.
- Define supported child-resource enumeration policy for HLS/manifest formats; HLS remains conditional on separate feasibility and end-to-end acceptance.

### 16.9 Review tests required before B2 closeout

- Contract version mismatch, oversized payload, invalid IDs, expired handles and correlation/deadline behavior.
- Candidate event contains no URL secrets, cookies, credentials, headers or Referer; logs/crash data also contain none.
- Cross-origin redirect, child-resource, origin change, private-network/SSRF and stale navigation negative tests.
- User action is required to open the panel; user confirmation is required before enqueue.
- Duplicate candidate/queue requests are idempotent within the approved fingerprint scope.
- Source stream cancellation, timeout, backpressure, descriptor closure and process-death behavior.
- Range/resume validator mismatch, truncated/corrupt staging file, disk-full and validation failure.
- Feature isolation: Browser/Downloader/Player/Offline have no direct feature dependencies and no cross-module database access.


### 16.10 Proposed interaction sequence

The following sequence is a logical flow only; it does not select the final byte transport or Android process topology.

```mermaid
sequenceDiagram
    actor User
    participant Browser
    participant Core
    participant Downloader
    participant Origin as Origin Server
    participant Player
    participant Offline

    Browser->>Browser: Observe resource and create private source handle
    Browser->>Core: MediaCandidateObservedV1 (opaque IDs + safe metadata)
    Core-->>Downloader: Deliver bounded candidate event
    Note over Browser,Downloader: No source URL, cookies, tokens, Referer or raw headers cross Core
    User->>Downloader: Open media panel explicitly
    Downloader-->>User: Show aggregated candidates
    User->>Downloader: Select candidate(s) and confirm
    Downloader->>Core: Request authorized source by opaque handle
    Core->>Browser: Invoke generic authorized-source capability
    Browser->>Browser: Validate origin, tab/page generation, expiry and redirect policy
    Browser->>Origin: Fetch permitted resource using Browser-private context
    Origin-->>Browser: Resource bytes + response
    Browser-->>Downloader: Bounded stream/descriptor + safe metadata
    Downloader->>Downloader: Stage, verify and validate output
    Downloader->>Core: Publish validated asset identity
    Core-->>Player: Validated asset available (when requested/eligible)
    Core-->>Offline: Validated asset available (only after explicit save action)
```

### 16.11 Proposed candidate lifecycle

```mermaid
stateDiagram-v2
    [*] --> Observed
    Observed --> Available: safe metadata + handle accepted
    Available --> Selected: user selects in panel
    Selected --> Confirmed: user confirms download
    Confirmed --> Enqueued: Downloader creates task
    Available --> Expired: handle expiry
    Available --> Invalidated: navigation/tab/permission/session change
    Selected --> Invalidated
    Confirmed --> Invalidated: source revalidation fails
    Expired --> [*]
    Invalidated --> [*]
    Enqueued --> [*]: queue owns task lifecycle
```

This candidate lifecycle is separate from the Downloader transfer state machine. The final queue states must be reconciled with `05_DOWNLOADER.md` before B2 approval.


### 16.12 Canonical Downloader queue model — proposal for review

The queue state machine is separate from the Media Candidate Lifecycle in §§15.3/16.6. A candidate may expire while a task remains valid only if the task holds a separately validated transfer capability; a queued task may also be blocked because its source handle expired. Candidate status must never substitute for transfer-task status.

**Proposed durable task states**

| State | Meaning | Recovery / exit |
|---|---|---|
| QUEUED | User confirmed the selection; task is durably accepted but has not started | Scheduler prepares it or moves it to a blocking state |
| WAITING_FOR_NETWORK | Required network is unavailable | Return to QUEUED when usable; revalidate source first |
| NEEDS_AUTHORIZATION | Browser-owned source permission/capability needs explicit revalidation or user action | Return to QUEUED only after Browser confirms authorization; Downloader never stores credentials |
| RUNNING | Transfer attempt writes only to private staging | Pause, retry, cancel, failure, or completion-to-validation |
| PAUSED | User explicitly paused the task | Resume through QUEUED and source/range revalidation |
| PAUSED_STORAGE | Storage capacity/access prevents safe progress | Resolve storage condition, then revalidate before QUEUED |
| RETRY_WAIT | Retry policy scheduled another attempt after transient failure | Retry deadline or explicit retry returns to QUEUED |
| RECOVERY_REQUIRED | Process death/restart left attempt outcome or staging boundary uncertain | Reconcile staging and source validator; then QUEUED, VERIFYING, or failure |
| VERIFYING | Transfer bytes are complete; staged output is being checked | READY, FAILED_CORRUPTED, or FAILED |
| READY | Downloader content/container/integrity checks passed and an opaque validated asset ID exists | Terminal for this task; Player compatibility is checked separately |
| FAILED | Non-integrity terminal failure requiring explicit retry decision | Explicit retry may reset safe staging and return to QUEUED |
| FAILED_CORRUPTED | Staged output failed integrity/container validation | Never expose as an asset; retry starts a clean staging generation |
| CANCELED | User/owner canceled and transfer resources are closed | Terminal; a new enqueue gets a new task identity |

**Transient operation markers (not durable states):** PREPARING, PAUSE_REQUESTED and CANCEL_REQUESTED describe worker/UI operations. Persisting them risks leaving tasks stuck after process death.

**Reconciliation of existing names in 05_DOWNLOADER.md**
- Keep QUEUED, RUNNING, PAUSED, WAITING_FOR_NETWORK, NEEDS_AUTHORIZATION, RETRY_WAIT, VERIFYING, READY, FAILED, FAILED_CORRUPTED, CANCELED and PAUSED_STORAGE.
- Treat PAUSING as transient PAUSE_REQUESTED, not a persisted state.
- Omit SCHEDULED unless a separately approved scheduled-download requirement is added; none is currently specified.
- Add RECOVERY_REQUIRED for process-death ambiguity and staging reconciliation.
- Remove PENDING_PLAYER_VALIDATION from the queue lifecycle. Downloader validation determines whether bytes are safe and complete; Player codec/compatibility is checked when Player consumes the asset.

**Transition invariants**
1. Only explicit user confirmation creates a task in QUEUED.
2. Every transfer attempt has a unique attempt/generation ID and private staging generation; late callbacks from older attempts are rejected.
3. RUNNING may enter VERIFYING only after the transfer reports completion and closes its writer.
4. READY is reachable only from successful VERIFYING; the validated asset record and READY state commit atomically.
5. Resume after pause, network loss, authorization change or process death revalidates source and byte-range semantics. A mismatched validator or Content-Range must never append bytes.
6. CANCELED, FAILED and FAILED_CORRUPTED never expose staging as a valid asset. Cancellation closes streams/descriptors and invalidates the attempt generation.
7. Retry is an explicit action. Corrupt output requires a clean staging generation.
8. Queue persistence is the single source of truth. Engines report events/results and never mutate the database directly.

**High-level transition map**

~~~mermaid
stateDiagram-v2
    [*] --> QUEUED: user confirms
    QUEUED --> RUNNING: scheduler starts
    QUEUED --> WAITING_FOR_NETWORK: offline
    QUEUED --> NEEDS_AUTHORIZATION: source needs revalidation
    WAITING_FOR_NETWORK --> QUEUED: network restored
    NEEDS_AUTHORIZATION --> QUEUED: Browser reauthorizes
    RUNNING --> PAUSED: pause committed
    RUNNING --> PAUSED_STORAGE: storage blocked
    RUNNING --> WAITING_FOR_NETWORK: network lost
    RUNNING --> NEEDS_AUTHORIZATION: capability expired
    RUNNING --> RETRY_WAIT: transient failure
    RUNNING --> VERIFYING: transfer complete
    RUNNING --> CANCELED: cancel committed
    PAUSED --> QUEUED: user resumes
    PAUSED_STORAGE --> QUEUED: storage resolved
    RETRY_WAIT --> QUEUED: retry due / user retries
    RUNNING --> RECOVERY_REQUIRED: process restart
    VERIFYING --> READY: validation passed
    VERIFYING --> FAILED_CORRUPTED: invalid output
    VERIFYING --> FAILED: validation could not complete
    RECOVERY_REQUIRED --> QUEUED: safe continuation/restart
    RECOVERY_REQUIRED --> VERIFYING: complete staging is rechecked
    RECOVERY_REQUIRED --> FAILED: recovery impossible
    FAILED --> QUEUED: explicit retry
    FAILED_CORRUPTED --> QUEUED: explicit clean retry
~~~

The diagram is a review proposal, not an approved implementation contract. Retry/backoff limits, concurrency and scheduled-download behavior remain OPEN.

### 16.13 AuthorizedSourceProvider contract detail — proposal

The cross-feature API is capability-oriented and transport-neutral:
- inspectSource(SourceHandle): bounded safe metadata, supported operations, expiry and capability status.
- openSource(SourceHandle, RangeRequest?, ValidatorToken?, Cancellation): response descriptor and byte-source lease. Safe response fields are limited to status, bounded content length, normalized media/container type, range support, validated Content-Range and an opaque validator token. No URL, Set-Cookie, request/response header map or credential value is returned.
- enumerateChildSources(SourceHandle): only for an approved manifest subset; Browser validates/resolves each child independently and returns opaque child handles plus safe variant/rendition/sequence metadata, never child URLs or signed query strings.
- releaseSource(SourceHandle): idempotently closes retained resources and invalidates the lease.
- revalidateSource(SourceHandle, ResumeDescriptor?): rechecks page/session/origin/permission/expiry and returns a fresh opaque validator or typed stale/denied result. It cannot silently recreate an expired authenticated context.

Every request carries contract version, correlation ID, deadline and cancellation. Limits cover concurrent leases, metadata/child counts, per-read chunk size, total stream bytes when known, idle timeout and total operation timeout. Errors are typed (stale, denied, unsupported, redirect denied, range mismatch, expired, resource limit, canceled, unavailable); raw server bodies and headers are not forwarded in errors or logs.

**Redirect and origin rules:** Browser validates every redirect hop before following it. Credentials are never forwarded across origins. Cross-origin redirects and child resources are denied by default unless a later explicit policy permits a credential-free request. Private-network/loopback/link-local destinations and DNS rebinding protections are enforced by Browser network authority, not Downloader.

**Manifest ownership proposal:** Browser owns URL resolution, origin policy and opaque child-handle issuance. Downloader owns transfer scheduling, package assembly and task progress. For HLS, Browser may parse only the approved manifest subset needed to issue safe child handles and variant/rendition metadata; Downloader never receives raw playlist URLs or signed query strings. This split is conditional on B10 feasibility/tests; no HLS implementation is approved here.

### 16.14 Byte transport and process boundary — Owner-approved initial selection

Owner approved the initial topology on 2026-12-13: Browser Host and Downloader share the application process; Renderer runs in a separate isolated process. This is the initial implementation baseline.

The provider API must hide transport behind a ByteSourceLease abstraction:
- Same-process candidate: bounded pull-based stream on an IO dispatcher, with explicit close, cancellation, backpressure and read limits. Avoid unbounded Flow<ByteArray> buffering.
- Cross-process candidate: Binder-mediated ParcelFileDescriptor pipe (or equivalent descriptor transport) with explicit ownership transfer, close-on-cancel, bounded buffering, death-recipient/reconnection handling and no descriptor reuse after process death.
- Both implementations expose identical typed response semantics and are tested for truncation, cancellation races, timeout, backpressure, stream/descriptor leaks, process death and stale-generation rejection.

Initial transport selection: bounded same-process pull-based stream on an IO dispatcher, with explicit close, cancellation, backpressure and bounded read/size/idle-time/total-time limits. Do not use unbounded Flow<ByteArray> buffering. Benchmark memory/copy overhead and test lifecycle behavior before finalizing numeric limits. Byte payloads must never pass through generic Core event broadcasting.

### 16.15 Validated asset ownership and Player/Offline handoff — proposal

- Downloader owns each download task, staging generation, final validation result and downloaded-asset record. Successful validation creates an opaque ValidatedAssetId; raw filesystem paths remain private to the storage owner.
- ValidatedAssetRefV1 may contain only opaque asset ID, media kind, normalized container/MIME, verified byte length, digest algorithm/value where available, validation profile/version and creation time. It contains no Browser source context, URL secrets, headers or raw path.
- Player requests access through a typed asset-provider capability using the opaque ID. The provider checks existence, READY status, caller capability, lease lifetime and integrity policy before returning a read-only byte-source lease. Player owns playback/decoder state and reports unsupported codec/format separately; this does not invalidate a correct download.
- Offline owns saved-page/content records and its ~24-hour retention/cleanup lifecycle. Downloaded media is not silently copied into Offline storage and playback buffering is not an Offline save. Any future promote/import flow requires an explicit contract and user action.
- Player and Offline must not query Downloader's database or read private file paths. Cross-module access is capability-based and revocable.
- Asset deletion accounts for active read leases: storage owner may mark pending deletion, reject new leases and delete bytes after existing leases close; this lifecycle requires tests.

**Owner decision (2026-12-13):** Downloader owns downloaded media, task/staging/validation records and validated asset identity. Offline separately owns saved-page/content records and its ~24-hour retention/cleanup lifecycle. No Store module is introduced. Player receives validated assets only through an authorized read-only capability/lease. Exact Kotlin/API declarations and numeric lease limits remain implementation details; any Offline import/promote flow requires a future explicit contract and user action.


### 16.16 B2 threat model — proposal for review

**Trust boundaries**
1. Web page/script and all network responses are untrusted input.
2. Renderer is treated as potentially compromised; it has no direct network, credential, Core-registry or persistent-storage authority.
3. Browser Host is the authority for navigation identity, origin policy, permission decisions, network access and source-handle resolution.
4. Core transports typed, bounded contracts only; it is not a security decision-maker and must not store secrets.
5. Downloader treats candidate metadata, source handles, stream results and downloaded bytes as untrusted until validated.
6. Player/Offline are separate consumers; an opaque asset ID is not sufficient authorization by itself.

| Threat / abuse case | Required control (proposal) | Negative evidence required |
|---|---|---|
| Forged, guessed or replayed candidate/source handle | High-entropy opaque IDs; bind to tab/page/navigation generation, origin, capability set and expiry; verify on every operation | Forged ID, replay, cross-tab reuse, old-generation and expired-handle tests are denied |
| Stale candidate after navigation/tab close | Invalidate handle generation; reject stale event/callback; require fresh observation/revalidation | Navigation, close, renderer restart and delayed callback race tests |
| Cross-origin redirect credential leakage | Browser validates every hop; no credential forwarding across origins; default deny cross-origin redirect | Redirect chain tests prove credentials never leave original authorized origin |
| SSRF, DNS rebinding, local-network access | Browser Host resolves and validates destination policy at connection time; block loopback, link-local, private and disallowed schemes; bind checks to actual connected address | IPv4/IPv6 private ranges, DNS answer change, redirect-to-private and alternate encoding tests |
| Unauthorized HLS/manifest child fetch | Browser issues only individually validated opaque child handles; bounded child count/depth/size; no raw child URL in Core/Downloader | Playlist with cross-origin, private-IP, oversized, cyclic and malicious child references is rejected |
| Credential/source metadata leakage | Allowlisted safe metadata only; no URL/query/header/cookie/token/referrer in Core events, logs, errors, notifications or crash reports | Structured payload/log scanning with sentinel secrets and signed query strings |
| Renderer compromise or forged observations | Host independently validates page/session/origin and resource provenance; renderer cannot mint arbitrary authorized handles | Renderer-originated forged candidate and unauthorized IPC calls are rejected |
| Oversized/flooded IPC or event abuse | Typed schemas, strict byte/count limits, quotas, backpressure, deadlines and cancellation | Fuzzed malformed/oversized payload, event flood and slow-consumer tests |
| Range/resume confusion or response substitution | Opaque validator, status/Content-Range/length checks; never append unless byte continuity is proven | Wrong ETag/validator, mismatched range, 200 instead of expected 206, truncated body and changed resource tests |
| Queue duplication, stale worker callback or cancellation race | Idempotency key scoped to selected candidate/fingerprint; attempt generation IDs; repository-owned atomic transitions | Duplicate enqueue, old attempt callback, pause/cancel/complete interleavings and process-death tests |
| Path traversal, symlink or staging substitution | Storage owner generates paths; no user-controlled path concatenation; private staging generation; canonical/sandbox checks | ../, encoded traversal, separator variants, symlink substitution and filename collision tests |
| MIME/container spoofing or corrupt payload | Treat server metadata as hints; inspect bytes/container structure and configured validation profile; READY only after validation | MIME mismatch, truncated container, malformed index, digest mismatch and parser resource-exhaustion tests |
| Disk exhaustion or unbounded transfer | Quota, bounded staging, free-space checks, maximum size policy, cleanup of abandoned attempts | Disk-full at each write/commit boundary; quota and cleanup recovery tests |
| Asset ID disclosure or unauthorized Player access | Asset provider checks caller capability, READY status, lease and deletion state; ID alone grants no access | Guessed ID, revoked capability, deleted asset and cross-feature unauthorized access tests |
| Stream/descriptor leak or provider process death | Explicit lease ownership, idempotent close, cancellation propagation, death handling and bounded pipe buffers | Repeated open/close, consumer crash, provider death, cancellation and leak-count tests |

**Security invariants**
- Fail closed when origin, source identity, permission, redirect target, validator or byte integrity cannot be established.
- Never downgrade TLS validation or accept trust-all certificates.
- No DRM, paywall, login, entitlement or other access-control bypass.
- Browser is the sole network authority for page-authorized resources; Downloader cannot construct arbitrary authenticated requests.
- Core and cross-feature contracts carry no secrets or raw request metadata.
- A downloaded file is not a validated asset until its staging generation passes the declared validation profile.
- A validated asset reference is not a bearer authorization token; every open is checked by its owner.


### 16.17 B2 Owner decision checklist — RESOLVED 2026-12-13

All six Owner decisions are approved and recorded authoritatively in 02_DECISIONS.md §3.1 and 04_BROWSER.md §16.24:
1. Private-tab downloads are allowed only after explicit user confirmation; private-session identifiers/source context/history associations are removed when the session closes; the user-requested output may remain as a normal download.
2. Downloader owns downloaded media/task/staging/validation/asset identity; Offline owns saved-page/content records and ~24-hour retention; no Store module.
3. Browser Host and Downloader share the app process initially; Renderer is isolated; byte transfer uses a bounded same-process pull stream.
4. Core capability lookup/invocation uses a generic typed registry resolved by contract ID/version, never feature-name routing.
5. Retry is finite and bounded; numeric retry/backoff/concurrency limits are measured before transfer implementation; security/permission denials are not automatically retried.
6. HLS/manifest child enumeration is deferred and excluded from initial scope.

The six architecture decisions no longer block B2. Remaining numeric bounds and implementation evidence are engineering tasks, not unresolved Owner decisions.

### 16.18 Typed request/response contract — proposal for review

This proposal defines the shape and semantics of cross-feature calls without selecting Kotlin declarations, serialization library, Binder topology or final byte transport.

**Generic invocation envelope**

| Field | Direction | Rule |
|---|---|---|
| contractId / contractVersion | Both | Stable contract identity and explicit major-compatible version; unsupported versions fail before operation |
| operationId | Request | Closed enum/operation type; unknown operation is rejected |
| correlationId | Both | Opaque identifier for one invocation; echoed unchanged in the result |
| idempotencyKey | Request, where applicable | Opaque key scoped to caller + operation + entity; prevents duplicate enqueue/release side effects |
| issuedAt / deadlineAt | Request | Monotonic deadline semantics within the process/IPC contract; expired requests are rejected |
| cancellationId | Request | Explicit cancellation channel/token; cancellation is idempotent |
| entityHandle | Request | Typed opaque handle only; no URL/path/credential encoded inside |
| payload | Both | Operation-specific typed payload with schema and size/count bounds |
| result | Response | Exactly one typed success payload or typed error; never both |
| providerGeneration | Response | Opaque generation for detecting provider replacement/stale completion |

Wall-clock timestamps may be included for audit/display, but timeout enforcement must use a monotonic clock within the executing boundary. Correlation and idempotency identifiers are not authorization by themselves.

**AuthorizedSourceProviderV1 operation shapes**

| Operation | Request (safe fields only) | Success response |
|---|---|---|
| inspectSource | SourceHandle | SourceStatus, allowed operation set, expiry, safe media metadata and capability generation |
| openSource | SourceHandle, optional ByteRange, optional opaque ValidatorToken, deadline and cancellation | SourceResponseInfo + ByteSourceLease |
| enumerateChildSources | SourceHandle, approved ManifestProfile, bounded page/cursor request | Bounded list of opaque ChildSourceHandle + safe rendition/sequence metadata |
| revalidateSource | SourceHandle + optional ResumeDescriptor (opaque validator, expected offset, prior safe length) | Fresh SourceStatus and opaque ValidatorToken, or typed stale/denied error |
| releaseSource | SourceHandle / LeaseId | Idempotent release acknowledgement |

No operation accepts an arbitrary URL, arbitrary header map, Cookie, Authorization, Referer, user-supplied filesystem path or serialized Browser session. Range values must be non-negative and bounded; integer overflow and invalid range ordering are rejected. A validator is opaque and scoped to the source handle/generation; Downloader cannot interpret it as an HTTP header.

**Safe response payloads**

- SourceResponseInfo: status classification, bounded expected byte length when known, normalized media kind/container, range capability, validated returned range, opaque validator token, and whether the response is complete.
- SourceStatus: ACTIVE / EXPIRED / STALE / REVALIDATION_REQUIRED / DENIED / UNSUPPORTED.
- ByteSourceLease: opaque lease ID, declared ownership/close semantics, bounded read interface and expiry. It is not serialized as an ordinary event or persisted in the queue database.
- ChildSourceDescriptor: opaque child handle and bounded safe rendition/sequence attributes only. Raw playlist lines, child URLs, signed queries and response headers are excluded.

**Result and error envelope**

A response is exactly one of:
- `Success<T>(correlationId, providerGeneration, payload)`
- `Failure(correlationId, providerGeneration?, error)`

The stable error object contains:
- `code`: closed `SourceErrorCode` enum
- `retryDisposition`: NEVER / AFTER_CONDITION / EXPLICIT_RETRY
- `safeMessageKey`: localization key, not server-provided text
- `operationId`: operation that failed
- `correlationId`: matching request
- optional `retryAfterMillis`: bounded, advisory delay only
- optional `safeDiagnosticId`: opaque reference to redacted local diagnostics

It must not contain Throwable, stack trace, raw HTTP body, URL, header values, signed query, credential, file path or arbitrary server message.

### 16.19 Error taxonomy and mapping — proposal

| Stable code | Provider meaning | Downloader response |
|---|---|---|
| CONTRACT_VERSION_UNSUPPORTED | Contract major/version not supported | Fail closed; mark task FAILED with non-retryable contract error; report compatibility defect |
| OPERATION_UNSUPPORTED | Provider does not support requested operation/profile | FAILED; no automatic retry |
| PROVIDER_UNAVAILABLE | No live provider registered or provider is stopping | RETRY_WAIT only if provider recovery is expected; otherwise FAILED after bounded policy |
| PROVIDER_REPLACED | Provider generation changed during operation | Discard stale callback; re-inspect/revalidate before retry |
| INVALID_HANDLE | Handle malformed, unknown or not owned by caller | FAILED; security diagnostic; never guess/reconstruct a handle |
| HANDLE_EXPIRED | Handle lifetime ended | NEEDS_AUTHORIZATION or FAILED according to whether explicit Browser revalidation is possible |
| SOURCE_STALE | Tab/page/navigation/source generation changed | NEEDS_AUTHORIZATION; require fresh observation/selection where identity cannot be proven |
| PERMISSION_DENIED | User/site/profile policy denies operation | FAILED; no retry until permission state changes |
| ORIGIN_DENIED | Origin/redirect/child origin violates policy | FAILED; no automatic cross-origin fallback |
| DESTINATION_BLOCKED | Private, loopback, link-local or otherwise disallowed destination | FAILED; security event, no retry |
| REDIRECT_REJECTED | Redirect chain failed policy validation | FAILED; do not forward credentials or follow alternate URL |
| CHILD_SOURCE_REJECTED | Manifest child is unsupported or violates policy | Fail that child/package according to approved manifest policy; do not fetch raw URL |
| RANGE_UNSUPPORTED | Source cannot satisfy requested range safely | Restart from byte zero only when policy and storage permit; otherwise FAILED |
| RANGE_MISMATCH | Status/Content-Range/validator does not match expected continuation | Discard unsafe append; RECOVERY_REQUIRED then clean restart or FAILED |
| SOURCE_CHANGED | Validator indicates resource identity/content changed | Discard partial bytes unless independently verified; queue returns to QUEUED for clean attempt or FAILED |
| RESOURCE_LIMIT_EXCEEDED | Size/count/depth/concurrency/read limit exceeded | FAILED; no automatic retry with relaxed limits |
| TIMEOUT | Operation exceeded deadline/idle timeout | RETRY_WAIT for safe transient cases; close lease and reject late result |
| CANCELED | Caller or owner canceled operation | Commit PAUSED or CANCELED according to the explicit user action; close lease |
| IO_UNAVAILABLE | Temporary stream/descriptor/storage I/O failure | WAITING_FOR_NETWORK, PAUSED_STORAGE or RETRY_WAIT according to classified cause |
| INTEGRITY_FAILED | Staged bytes failed declared validation | FAILED_CORRUPTED; quarantine/delete staging; never publish asset |
| INTERNAL_FAILURE | Unexpected provider failure after sanitization | Fail closed; bounded retry only when classified transient; retain redacted diagnostic ID |

**Mapping rules**
1. Error mapping is performed at the provider/contract boundary; raw platform/HTTP exceptions do not cross Core.
2. Downloader queue state is derived from both error code and current task/user intent. An error alone must not override a user pause/cancel.
3. Late results are ignored when correlation ID, task attempt generation or provider generation no longer matches.
4. Retry disposition is advisory and bounded by Downloader policy; no infinite retry loops.
5. Authorization errors never trigger credential collection by Downloader. User-facing action, if any, is routed to Browser's permission UI.
6. Security-policy denials are not retried automatically and never fall back to a less restrictive origin policy.

### 16.20 Contract lifecycle and compatibility rules — proposal

- Provider registration advertises exact contract IDs/versions and a provider generation. Core resolves only a compatible registered capability.
- Missing provider, provider shutdown or version mismatch returns a typed failure immediately; no indefinite wait.
- Each request has a deadline and cancellation. Provider teardown cancels in-flight work, closes leases and invalidates provider-generation-bound handles.
- Release is idempotent. Duplicate release returns success if the lease is already closed; it must not reopen a resource.
- Enqueue idempotency is enforced by Downloader's repository, not by Core event deduplication.
- Core event delivery is not a substitute for request/response authorization. Possession of an opaque ID alone never grants access.
- Contract evolution is additive within a compatible major version. Breaking field/semantic changes require a new major contract version and explicit compatibility tests.
- Unknown enum values, oversized payloads and malformed handles fail closed; parsers must not silently coerce unknown security-relevant values.
- Exact numeric payload/read/child-count limits, timeout budgets and supported version policy remain OPEN for benchmark and Owner review.


### 16.21 Typed data catalog and invariants — proposal for review

The following is a language-neutral logical schema. It is not Kotlin source and does not select a serializer or persistence format.

| Type | Logical fields | Invariants |
|---|---|---|
| SourceHandle | opaque random value, contract scope, provider generation | Non-guessable; no embedded URL, origin text, token or credentials; never persisted as a reusable credential |
| ChildSourceHandle | opaque random value, parent capability reference, provider generation | Same protections as SourceHandle; cannot be used outside the approved manifest operation/scope |
| LeaseId | opaque random value, provider generation | Identifies one open byte lease; release is idempotent; cannot be treated as a SourceHandle |
| ValidatorToken | opaque random value, source generation, validator scope | Only Browser interprets it; scoped to source identity and representation; invalidated when resource changes |
| ByteRange | startInclusive, optional endInclusive | Non-negative, end >= start; bounded length; arithmetic overflow rejected |
| ResumeDescriptor | completedByteCount, optional ValidatorToken, prior safe response length, staging generation ID | Contains no URL/header; continuation allowed only when Browser and response validation prove byte continuity |
| SourceStatus | status enum, allowed operation enum set, expiresAt, capability generation, safe metadata | Closed enum; unknown security-relevant values fail closed |
| SourceResponseInfo | normalized status class, optional expectedLength, mediaKind, normalized container, rangeSupport, optional validated range, optional ValidatorToken, complete flag | No raw headers/body/URL; values validated and bounded |
| ChildSourceDescriptor | ChildSourceHandle, rendition kind, optional bandwidth/dimensions/language/sequence metadata | No raw playlist line, child URL, signed query or arbitrary attributes |
| ByteSourceLease | LeaseId, declared byte length if known, expiry, read/close operations | Bounded pull reads; explicit ownership; cancellation closes; not persisted or broadcast as event data || ValidatedAssetId | opaque storage-owner ID and asset generation | ID alone is not authorization; only storage owner resolves it |
| ValidatedAssetRefV1 | ValidatedAssetId, media kind, normalized container/MIME, verified length, optional digest, validation profile/version, creation time | No raw path, source handle, URL or credential; issued only after atomic READY commit |

**Closed enums proposed**
- SourceStatus: ACTIVE, EXPIRED, STALE, REVALIDATION_REQUIRED, DENIED, UNSUPPORTED.
- SourceOperation: INSPECT, OPEN, ENUMERATE_CHILDREN, REVALIDATE, RELEASE.
- MediaKind: VIDEO, AUDIO, UNKNOWN. UNKNOWN is display-only and cannot bypass validation.- RangeSupport: NONE, SINGLE_RANGE, UNKNOWN.
- RetryDisposition: NEVER, AFTER_CONDITION, EXPLICIT_RETRY.
- SourceErrorCode: the stable values in §16.19; unknown values are fatal to the current invocation and must not be coerced into success.

**Serialization and compatibility invariants**
- Optional/unknown metadata must remain explicitly absent/unknown; do not fabricate defaults such as zero duration or zero size.
- Enum additions are compatible only when older consumers safely reject/ignore non-security display metadata; security/authorization enums require fail-closed behavior for unknown values.
- Every handle/lease/validator is scoped to provider generation and relevant source generation. Provider restart invalidates old generation-bound references.
- No handle, lease or validator is written into ordinary logs, analytics, crash text or user-facing notification.
- Exact entropy, TTL, read chunk size, max lease count, metadata limits and serialization byte limits remain OPEN for security review and measurement.

### 16.22 Contract dependency and ownership coverage matrix — review baseline

This matrix consolidates proposed contracts into one traceable view. “Provider” owns and executes the operation; “consumer” requests or receives the capability. Core routes typed contracts but owns no feature data and makes no feature-security decisions.

| Contract / capability | Provider and authority | Consumer(s) | Direction and allowed data | Lifecycle authority | Required tests | Open dependency |
|---|---|---|---|---|---|---|
| `MediaCandidateObservedV1` | Browser owns observation, provenance and private SourceHandle mapping | Downloader | Browser → Core → Downloader; opaque candidate/source/tab/page/navigation IDs, expiry and allowlisted observed metadata only | Browser invalidates on navigation, tab/page/session teardown, permission/origin change, renderer restart or expiry; Downloader removes stale entries | B2-CONTRACT-003, -004, -005, -006, -010, -014; B2-SEC-001, -002, -006, -007, -008 | Metadata allowlist and numeric bounds require measurement; no URL/secrets |
| Generic capability registration/invocation | Core owns generic registry/routing lifecycle; `:app` wires providers | Registered provider/consumer pairs | Consumer → Core → provider; contract ID/version, operation, correlation, deadline, cancellation and typed payload/result | Core owns registration/provider generation and dispatch cancellation; provider owns operation resources | B2-CONTRACT-001, -002, -006, -008, -009, -014, -019; B2-SEC-006, -008 | Exact API, provider cardinality and timeout budgets require Owner review |
| `AuthorizedSourceProviderV1.inspectSource` | Browser Host owns source authorization, origin and handle resolution | Downloader | Downloader → Core → Browser; SourceHandle only; safe status, allowed operations, expiry and sanitized metadata | Browser validates handle scope, page/navigation generation, permission and expiry on every call | B2-CONTRACT-002, -003, -004, -005, -010, -013, -014; B2-SEC-001, -002, -006, -007 | SourceHandle TTL/entropy and metadata limits remain to be measured |
| `AuthorizedSourceProviderV1.openSource` | Browser Host owns network request and private authorization context; Browser issues ByteSourceLease | Downloader | Downloader → Core → Browser; handle + bounded ByteRange + opaque ValidatorToken; returns safe SourceResponseInfo + byte lease only | Browser owns source/lease authority; cancellation/provider death closes both sides; Downloader closes consumer lease | B2-CONTRACT-003, -008, -009, -011, -012, -015, -016, -020; B2-SEC-003, -004, -006, -009, -015 | Process topology and byte transport must be selected first; Android lifecycle tests required |
| `AuthorizedSourceProviderV1.revalidateSource` | Browser Host owns source freshness and authorization | Downloader | Downloader → Core → Browser; SourceHandle + safe ResumeDescriptor; returns fresh opaque ValidatorToken/status | Browser rechecks origin, tab/page/session, permission, source generation and validator | B2-CONTRACT-004, -005, -011, -012, -013; B2-SEC-001, -002, -003, -009 | Private-session teardown and resume behavior remain unresolved |
| `AuthorizedSourceProviderV1.enumerateChildSources` | Browser owns manifest subset, URL resolution, origin checks and child-handle issuance | Downloader | Parent handle + approved ManifestProfile + bounded cursor; returns opaque child handles and safe rendition/sequence metadata | Browser validates each child and binds it to parent/source generation | B2-CONTRACT-003, -004, -005, -017; B2-SEC-004, -005, -006 | HLS/manifest subset is conditional; no format support is approved |
| `releaseSource` / lease close | Browser owns provider resources; consumer requests close | Downloader | Opaque handle/LeaseId and idempotent release result | Browser performs final release; provider teardown cancels work; repeated close is safe | B2-CONTRACT-008, -009, -015, -020; B2-SEC-015 | Close/death semantics depend on selected process topology |
| Candidate aggregation and user selection | Downloader owns candidate view, dedup and selection state | App UI presents; user decides | Downloader → app UI: safe metadata; user action → Downloader: selected IDs and explicit confirmation | Downloader owns selection state; Browser owns source validity; stale candidates revalidate/reject before task creation | B2-CONTRACT-006, -007, -008; B2-SEC-002, -010 | Dedup scope and UI contract require final review; enqueue-before-confirm forbidden |
| Queue and transfer lifecycle | Downloader owns task repository, attempt generations, staging and validation | App UI observes; Browser supplies authorized bytes | Confirmation → queue; Downloader ↔ Browser capability; transfer engine → repository results | Downloader repository is sole task-state authority; attempt generation rejects stale callbacks; cancellation closes lease | B2-CONTRACT-007, -008, -011, -012, -013, -015, -016; B2-SEC-009, -010, -011, -012, -013 | Retry/backoff and concurrency remain OPEN; no implicit scheduled-download feature |
| Validated asset publication/access | Downloader owns downloaded asset and validation record under current proposal | Player; Offline only through separate contract | Opaque ValidatedAssetRefV1; consumer requests read-only lease through provider | Storage owner checks READY, caller capability, lease and deletion generation | B2-CONTRACT-007, -009, -015, -018, -020; B2-SEC-014, -015 | Long-term asset owner, Player lease API and deletion policy remain OPEN |
| Offline explicit-save handoff | Offline owns saved-page/content records and retention | User via app UI; approved source providers | Explicit save intent → Offline; typed safe content/asset reference only | Offline owns save/retention/cleanup; current target approximately 24 hours | B2-CONTRACT-003, -008, -018; B2-SEC-006, -014, -015 | Import/promote contract and eligible content types remain OPEN; no Store module |
| Player playback handoff | Player owns playback session/decoder state; asset provider owns bytes | App UI/user | Player requests read-only lease for opaque validated asset; no raw path or Browser request context | Player owns playback lifecycle; provider owns asset lease and deletion coordination | B2-CONTRACT-015, -018, -020; B2-SEC-014, -015 | Exact lease contract and long-term asset owner remain OPEN |

**Dependency order**

1. `:app` composition wiring and Core generic capability registry precede provider/consumer integration.
2. Browser source observation and private SourceHandle issuance precede candidate events.
3. Downloader aggregation and explicit user confirmation precede queue creation.
4. Queue creation precedes source inspection/open; every open/resume is revalidated by Browser.
5. ByteSourceLease transport/lifecycle must be fixed against the actual process map before transfer implementation.
6. Downloader staging/validation precede atomic READY + ValidatedAssetRef publication.
7. Player/Offline access follows only after asset-provider and ownership decisions; Offline save remains explicit.
8. Manifest child enumeration is optional and cannot weaken direct-resource safety; HLS remains unapproved pending separate evidence.

**Authority and data-flow invariants**

- Core is a generic typed router, never the owner of source authorization, queue state, bytes, downloaded files, playback state or Offline records.
- Browser is the sole authority for page-authorized network access. Downloader cannot construct arbitrary authenticated requests.
- Downloader is the authority for queue/task/attempt/staging/validation state under this proposal. READY publication is atomic with the validated asset record.
- No feature reads another feature's database or private filesystem path. No feature-to-feature direct dependency is introduced.
- Core events carry metadata and opaque references only. Bytes travel only over the selected provider lease transport, never event broadcasting.
- An opaque handle/asset ID is not authorization by possession; every operation checks caller scope, generation, expiry and policy.
- User confirmation is the only transition that creates a queue task. Background detection never opens the panel or starts a transfer.


### 16.23 B2 architecture review result — Owner accepted

The documentation package and integrated Browser + Downloader architecture were accepted by the Owner on 2026-12-13 after explicit approval of all six decisions recorded in 02_DECISIONS.md §3.1 and detailed in §16.24.

**B2: COMPLETE — ARCHITECTURE / SPECIFICATION.** B2 implementation has **NOT STARTED**; no source-code, transport implementation, test-pass or runtime acceptance is implied.

No source implementation, dependency import, native binary reuse, build/manifest/workflow change, PR merge/close, branch deletion, APK, signing, updater or release action was performed as part of B2 closeout. Native readiness and physical-device acceptance gates remain mandatory and are not waived by B2; current allocation is defined in §7.

### 16.24 Owner-approved B2 decision record — 2026-12-13

This section is the authoritative decision record and supersedes earlier unresolved/proposal wording in §§16.12–16.17 and review-only portions of §§16.14–16.15.

| # | Decision | Accepted rule | Implementation guard |
|---|---|---|---|
| 1 | Private browsing downloads | Allowed only after explicit user selection and confirmation. The requested output file may remain as a normal download. On private-session close, remove private-session identifiers, source/session context and private history associations; never copy private cookies/credentials into Downloader/Core. | Add teardown tests proving identifiers/context are cleared while the user-requested file is handled as a normal download. |
| 2 | Downloaded asset owner | Downloader owns downloaded media, task/staging/validation records and validated asset identity. Offline separately owns saved-page/content records and ~24-hour retention. No Store module. Player uses authorized read-only asset leases. | No cross-module database/path access; test lease authorization, revocation and deletion coordination. |
| 3 | Process and byte transport | Browser Host + Downloader share the app process initially. Renderer remains isolated in a separate process. Initial ByteSourceLease is a bounded same-process pull stream. | Explicit close/cancel/backpressure/read limits; Android lifecycle and leak tests required. No unbounded byte queues or Core event byte payloads. |
| 4 | Core capability API | Generic typed provider registry/invocation resolved by contract ID + version, not feature name. | Preserve correlation, deadline, cancellation, idempotency where applicable, provider generation and sanitized typed errors. |
| 5 | Retry/concurrency | Retries are finite and bounded; security/permission denials are not auto-retried. Numeric backoff/retry/concurrency limits are measured and documented before transfer implementation is finalized. | No infinite retry and no adoption of legacy concurrency defaults. Numeric values are not architecture blockers for B2 closeout. |
| 6 | HLS/manifest | Deferred and excluded from initial B2 implementation scope. | No HLS/manifest support claim. Re-entry requires separate feasibility, security and end-to-end acceptance. |

**B2 acceptance:** all six Owner decisions accepted; contract ownership/dependency and test traceability documented; threat model and security boundaries recorded. Therefore B2 is COMPLETE for architecture/specification. Contract implementation, transport tests, Browser runtime and Downloader runtime remain future work and must pass their own gates.

## 17. Owner device constraint and execution model — 2026-12-13

The Owner has confirmed the available development/test equipment:

- One Android phone only.
- Termux runs on that same phone.
- No desktop or laptop computer is available.
- No second Android device is available for testing.

**Execution requirements**
- Prefer workflows executable directly on the single Android device through Termux.
- Use GitHub Actions or other approved remote CI runners for workloads that cannot reasonably run on-device, while keeping exact source SHA, toolchain, command, run ID and logs traceable.
- Physical-device runtime evidence must use the available Android phone unless the Owner changes the equipment constraint.
- Do not assume access to a desktop emulator, a second device, local desktop IDE, USB/ADB from a separate computer, or a computer-based build environment.
- Remote CI build success is not Android runtime success. A CI-built native executable must not be treated as available on the phone unless an approved, license-compliant transfer path is defined and its identity/integrity is verified.
- No public or private artifact upload, binary distribution, source/dependency reuse or license exception is authorized by this device constraint. Such handling requires its own applicable approval and must preserve the existing provenance/license controls.
- If a test cannot be run with the available equipment, report it as BLOCKED / NOT RUN with the exact reason and required evidence. Do not waive, weaken or silently replace its acceptance criteria.

This constraint changes the execution approach only. It does not change Browser architecture, B3/B6 scope, N4/N6/N9 gates, security requirements, CI/CD quality gates or physical-device acceptance requirements.

## 18. Phone-only Browser execution plan — 2026-12-13

This section defines how B3–B14 are executed under the Owner's single-Android-phone + Termux environment. It changes execution logistics only; the B0–B14 roadmap, architecture, security invariants, Native Gates and acceptance criteria remain unchanged.

### 18.1 Common execution rules
- Use Termux for repository work, scripts, supported builds and on-device diagnostics where the required toolchain is available and reproducible.
- Use GitHub Actions for remote builds, static checks, host tests and CI workloads that cannot reasonably run in Termux. Pin toolchains and record exact source SHA, workflow/run ID, commands, logs and outputs.
- A remote compile/link result is CI evidence only. It does not prove Android loading, JNI behavior, process lifecycle, rendering, network behavior or product acceptance.
- Any remote-built executable/library needed on the phone requires a separately approved, license-compliant delivery path and SHA-256/integrity verification. No public or private artifact upload is implicitly approved.
- If a mandatory test cannot be run, record BLOCKED / NOT RUN, exact blocker, missing prerequisite and retained gate. Do not substitute a weaker test or claim completion.
- Preserve N4/N6/N9 as mandatory physical-device gates deferred to B14; B6 owns SINGTO production readiness and does not move those physical tests earlier.

### 18.2 Phase-specific execution mapping — aligned with Roadmap §7

| Phase | Termux / phone work during Phase | Remote CI / host + Emulator validation during Phase | Physical-device evidence deferred to B14 |
|---|---|---|---|
| B3 Engine & Android Runtime Foundation | Phase closed; no repeat implementation | Exact-main B3 host/Emulator evidence recorded in §22 | N4/N6/N9 remain OPEN / NOT RUN |
| B4 Web Platform Foundation | No routine physical-device tests | HTML/DOM/CSS/scheduler/resource suites, static checks and Android 16 Emulator integration | Physical Android behavior, Thai/Unicode, device-specific input/runtime |
| B5 Layout & Rendering Foundation | No routine physical-device tests | Layout/style, deterministic scene, font/viewport/scroll and pixel/readback tests on Emulator | Real-device text shaping, scrolling, raster/readback and PFD |
| B6 Production Rendering & Native Readiness | No routine physical-device tests | SINGTO production build/link, ABI/dependency/security checks, host tests and Emulator render/readback/PFD; INSEE license review remains a separate hard gate | N6 and combined N9 device behavior; N4 INSEE device runtime |
| B7 Browser Host, Navigation & Network | No routine physical-device tests | Host/protocol/network/security tests; Emulator navigation, TLS/redirect/origin policy and lifecycle | Real-device navigation, TLS, renderer isolation and lifecycle |
| B8 Browser Product UI & Controls | No routine physical-device tests | UI logic/build and Emulator tabs, menus, settings, Thai input and accessibility | Actual Android touch/layout/input/accessibility |
| B9 Browser Background Media Observation | No routine physical-device tests | Observation/provenance/source-handle unit, contract and security tests; Emulator real-page observation | Device evidence that observation does not interrupt browsing or enqueue |
| B10 Downloader Candidate Review & User Selection | No routine physical-device tests | Candidate aggregation, stale-handle, authorization and explicit-confirmation tests; Emulator selection UI | Device flow proving no task exists before explicit confirmation |
| B11 Downloader Engine & Queue | No routine physical-device tests | Queue/state-machine, direct transfer, range/integrity, retry and failure-injection tests; Emulator transfer/cancel/resume/storage | Real Android network/storage/background lifecycle and validated output |
| B12 Player & Offline Integration | No routine physical-device tests | Contract, ownership, lease, playback/save/retention and lifecycle tests; Emulator integration | Real-device playback, storage, teardown and integration |
| B13 Compatibility, Stability, Security & Performance | No routine physical-device tests | Regression/fuzz/security/benchmark suites; Emulator stress/crash/recovery/performance | Device-specific stability, rendering, memory, lifecycle, security and performance |
| B14 Final Integrated Acceptance | Use the Owner's Android phone during the approved final acceptance window | Full CI matrix, Emulator regression and evidence aggregation | End-to-end Browser → observation → selection → Downloader → validation → Player/Offline; N4/N6/N9 and all required device tests |

### 18.3 Historical B3 execution blocker — 2026-12-13 (superseded by §22)
The INSEE diagnostic harness CI build/link and ELF inspection passed in Run #8 (49032792307, source commit e3d014a966387ceef447871f1e010937fa3140c1). This is not Android runtime evidence. The harness has not been executed on the Owner's phone; the negative/corrected runtime probes and SIGSEGV root-cause confirmation remain NOT RUN / OPEN. The remote-built executable and matching libraries have no approved delivery path at this record, and Mozilla license/provenance closure remains open. Do not upload or distribute artifacts until the separate policy and approval requirements are satisfied.

### 18.4 Phase execution checklist
Before starting each phase, prepare a phase-specific checklist containing: source SHA, Termux commands and supported packages, CI workflow/toolchain, device ABI/API, required runtime tests, artifact provenance/transfer requirements, exact evidence locations, and BLOCKED criteria. Detailed planning remains progressive: prepare the next phase only after the current phase's acceptance/closeout.

## 18.5 INSEE B3 Termux feasibility result and controlled runtime route — 2026-12-13

The Owner supplied Termux diagnostics from the sole Android device (TECNO LK7):

- Android 16 / API 36, ABI `arm64-v8a`; Clang 21.1.8 targets `aarch64-unknown-linux-android24`.
- Git, Python, Clang/Clang++ and Make are present. Rust/Cargo, CMake and Ninja were not present at inspection time.
- Reported available memory was approximately 1.47 GiB and free storage approximately 158 GB at inspection time.
- No SpiderMonkey JSAPI headers (`js/Initialization.h`, `jsapi.h`, or `mozjs` include directory) and no `libmozjs*.so` / `libmozglue.so` were found under the Termux prefix.
- `pkg search mozjs` returned no package results on the selected Termux repository mirror. Clang rejected `-print-sysroot`; its target triple was reported successfully.

**Finding:** the current Termux environment does not contain the SpiderMonkey headers/libraries required to compile or execute the existing INSEE B3 harness. This does not prove that every possible on-device build route is impossible; it means local build is not a viable next step with the inspected environment. Do not install unrelated tools or modify the pinned build configuration as a speculative workaround.

**Approved execution direction:** retain GitHub Actions as the reproducible ARM64 build environment and use the Owner's phone only for physical runtime validation after a controlled, license-compliant delivery route is separately reviewed and approved. This is an execution-plan clarification, not approval to upload/distribute artifacts or integrate Mozilla code into the RAIN app.

Required sequence:
1. Complete source, dependency, binary and notice provenance/license inventory for the exact pinned revision and produced runtime libraries; do not assume one license covers every component.
2. Review the permitted form, access scope and retention of any diagnostic artifact transfer; obtain the separate required approval before enabling upload or distribution.
3. If approved, transfer only the exact diagnostic executable and matching runtime libraries, with source SHA, workflow/run identity, toolchain metadata and SHA-256 manifest.
4. Verify hashes on Termux before execution; capture device identity, probe stage logs and exit codes for the separate legacy and corrected processes.
5. Keep physical-device runtime tests NOT RUN/BLOCKED until Final Integrated Acceptance. Under the Owner-approved cadence, do not execute these tests during B3; keep N4/N6/N9 and all existing Native/Quality Gates open until their full acceptance criteria pass at B14.

No Mozilla source checkout on the phone, APK packaging, app integration, release workflow modification, Quality Gate reduction or automatic artifact publication is authorized by this plan.


## 19. Owner pause checkpoint — 2026-12-14

Historical pause snapshot. It is superseded by the Owner-approved deferred-device cadence in §20 and the B3 Phase Validation closeout in §22.

**Browser roadmap execution is PAUSED.** The current resume point is B3 / SINGTO N6 physical-device validation, not B4.

- CPU Software Rasterizer implementation and CI/emulator checks have passed their recorded CI gates (CI #44); this is not physical-device acceptance.
- Standalone N6 Diagnostic is available through PR #115, latest head `29b7e9901c9b5a4cc3af6a2d622b469e9a92972c`.
- CI #48 (`49186420826`) passed and produced artifact `singto-n6-device-test-apks` (artifact ID `16706064533`; ZIP SHA-256 `e25e7a499edc4d563edcc5de78d05fed4cf890004f0bb640436b061d984e1630`).
- The latest diagnostic UI visibility fix is build-verified only. Its behavior and renderer readback have **not** yet been verified on the TECNO LK7.
- B3 N6 physical-device acceptance remains **OPEN / NOT RUN** until B14 Final Integrated Acceptance. This is a historical pause snapshot; its old B6 dependency wording is superseded by current §§7, 9, 22 and 36.

On resume, first re-check PR #115 and artifact availability, then test only the CI #48 diagnostic APK and record evidence. Preserve PR #114 and #115 as Draft / Open / Unmerged; do not change PR #113. All existing device, signing, release, history and security constraints remain in force. See [09_STATUS.md §19](09_STATUS.md) for the complete checkpoint and evidence boundary.

## 20. Browser execution resumed — 2026-12-20

Historical status snapshot as of 2026-12-20. The current B3/B4/B6 status is recorded in §22.

The Owner has resumed RAIN development from the pause checkpoint. Browser work is **ACTIVE at B3**, not restarted from B0/B1/B2. Section 19 remains the historical pause record; the current verified PR/CI continuation, process-death blocker, N6 artifact identities and next execution order are maintained in [09_STATUS.md §20](09_STATUS.md).

**Historical status snapshot as of 2026-12-20; superseded by §22.** At that time B3 was NOT ACCEPTED and PRs #114–#117 were Draft / Open. Subsequent main-only integration and exact-main validation are recorded in §22; PR #124 and #116 were closed as superseded without merge. B3 Phase Validation is now PASS; B4 is unblocked but not started. The physical N4/N6/N9 gates remain open for B14.


## 21. Renderer process lifecycle reference study — 2026-12-20

**Onboarding baseline:** The 12 canonical documents (Master Index plus 11 subject documents) in `00_MASTER_INDEX.md` were read from `main` at `6a01877f080da3f05a0ceffbb76ffcaa0e52f127` before this subsystem review.

### 21.1 Reference archive identity

| Archive | SHA-256 | Inspection boundary |
|---|---|---|
| `Firefox-Research-Full.zip` | `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1` | Decompiled APK classes/resources; static inspection only |
| `RAIN-Research-Full.zip` | `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0` | Decompiled APK classes/resources; static inspection only |

### 21.2 Firefox process and service lifecycle findings

Inspected paths:

- `Firefox-Research/Decompiled/sources/org/mozilla/gecko/process/GeckoProcessManager.java`
- `Firefox-Research/Decompiled/sources/org/mozilla/gecko/process/ServiceAllocator.java`
- `Firefox-Research/Decompiled/sources/org/mozilla/gecko/process/GeckoServiceChildProcess.java`
- `Firefox-Research/Decompiled/sources/org/mozilla/gecko/process/GeckoChildProcessServices.java`
- `Firefox-Research/Decompiled/resources/AndroidManifest.xml`

Static observations:

- `ServiceAllocator.InstanceInfo.Binding` treats connection callbacks as one-shot: it tracks whether connected/lost callbacks have already been delivered. On `onServiceDisconnected`, it unbinds the binding set, marks the instance defunct and releases the allocation instead of reusing the lost connection.
- `GeckoProcessManager.ChildConnection` handles `DeadObjectException` during Binder connection/PID acquisition by unbinding and completing the pending connection result exceptionally.
- `GeckoServiceChildProcess` has explicit service lifecycle states, returns its Binder from `onBind`, and terminates its child process during destruction.
- The manifest declares dedicated Gecko child-process services, including isolated-process service declarations. This is an engine-owned process boundary rather than a WebView renderer callback.

### 21.3 RAIN reference-app process recovery findings

Inspected paths:

- `RAIN-Research/Decompiled/sources/videoplayer/videodownloader/downloader/activity/BrowserActivity.java`
- `RAIN-Research/Decompiled/sources/defpackage/te5.java`
- `RAIN-Research/Decompiled/sources/defpackage/ug3.java`
- `RAIN-Research/Decompiled/sources/defpackage/qg3.java`
- `RAIN-Research/Decompiled/sources/defpackage/q42.java`
- `RAIN-Research/Decompiled/resources/AndroidManifest.xml`

Static observations:

- The reference browser is based on Android WebView. Its app-specific WebView client `ug3` overrides `onRenderProcessGone`.
- The recovery path is configuration-gated. When enabled, the callback logs the affected URL, posts a `q42` event when the renderer reports a crash, and returns the handled result. The BrowserActivity event handler then performs its cleanup path and starts `MainActivity`; this is an app-level browser restart path, not an isolated custom-renderer Binder rebind.
- The inspected manifest shows a separate `:filedownloader` process for the download service, but no app-owned isolated renderer service comparable to Firefox's Gecko child-process services.

### 21.4 RAIN-specific engineering decision

The two applications provide different comparative patterns, not implementation source to copy:

- Firefox demonstrates defunct-instance handling, callback deduplication and releasing a lost service allocation.
- The RAIN reference demonstrates a WebView renderer-gone callback and a coarse browser restart fallback.
- RAIN's custom SINGTO renderer must retain its own isolated service and Core/Renderer protocol. The accepted Supervisor approach is a distinct `ServiceConnection` per generation, generation/identity checks for callbacks, one connection-loss transition per generation, main-Handler unbind/rebind, and terminal unbind at the restart limit. Responses from older generations are discarded and any attached frame descriptor is closed.
- No decompiled code, assets, binaries or dependencies were copied from either archive.

**Evidence limitation:** Both archives are decompiled APK research material. These observations do not prove runtime behavior on Android 16, do not expose the complete native Gecko implementation, and do not establish the default value of the RAIN reference app's recovery flag. Runtime and acceptance evidence must come from RAIN's own tests and the Owner's device.


## 22. B3 Phase Validation closeout — 2026-12-22

**B3 Engine & Android Runtime Foundation: PHASE VALIDATION PASS / CLOSED.** The exact B3 source integration commit is `e5f8a2314ed30d357a2c24066eac6ff345db49df` on `main`. The phase was validated against the approved cadence in §20 and the B3 acceptance criteria in `10_QUALITY.md` §20.6.

### 22.1 Exact-main CI evidence

All five workflows below completed successfully on the same source SHA:

| Workflow | Run / Job | Result |
|---|---|---|
| Android Signed Release Verification | [Run 50948357899](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357899) / Job 157281330451 | SUCCESS |
| Android Build | [Run 50948357923](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357923) / Job 157281330964 | SUCCESS |
| Renderer B3 IPC Tests | [Run 50948357736](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357736) / Job 157281329239 | SUCCESS |
| SINGTO CPU Rasterizer Tests | [Run 50948357906](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357906) / Job 157281330142 | SUCCESS |
| INSEE B3 Runtime Diagnostics | [Run 50948357944](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357944) / Job 157281330559 | SUCCESS |

- Android Build: 68 unit tests and 15 Android instrumentation tests passed; Android 16 install/launch smoke passed.
- Renderer: 68 unit tests passed; 17 instrumentation tests had 16 PASS, 0 FAIL and 1 intentional skip because the default debug build has `RAIN_IPC_DIAGNOSTICS=false`. The skipped delayed-render diagnostic was executed in the SINGTO/N6 diagnostic run with the flag enabled and passed.
- SINGTO/N6: 15 unit tests passed; baseline instrumentation 10/10 passed, including process death/rebind and resource/PFD lifecycle. Resize/viewport test completed 30 cycles. Delayed-render test completed 30 runs with 30 `FRAME_BUSY` observations and 30 releases.
- INSEE: SpiderMonkey ARM64 and x86_64 builds passed; RAIN-owned native harness and JNI runtime compilation passed. Android 16 Emulator primary ABI was x86_64. Legacy negative control reproduced SIGSEGV / exit 139 at `JS_NewGlobalObject` when `JS::InitSelfHostedCode` was omitted. The corrected JSAPI sequence exited 0 and emitted `CORRECTED_SEQUENCE_PASS`; evaluation, GC, interrupt callback and shutdown stages passed.

### 22.2 Scope and deferred gates

- B3 Phase Validation is closed; this does **not** mean the complete production Browser Engine or B14 Product Acceptance is complete.
- Physical-device N4/N6/N9 tests remain **OPEN / NOT RUN** and are deferred to B14 Final Integrated Acceptance. They are not waived or marked PASS.
- N5 (SINGTO ARM64 production rendering-backend build, dependency, feature and license closure) remains a separate B6 production-readiness gate.
- SINGTO v0 delivered here is the Kotlin CPU software rasterizer test backend, not the production native rendering backend.
- INSEE native build/JNI compile and standalone Emulator harness are validated; INSEE is not packaged into the RAIN APK and is not loaded by the production app.
- B4 was unblocked by this Phase Validation result. Under current §7, B6 validates SINGTO production readiness on CI/host/Emulator; N4/N6/N9 physical-device acceptance remains deferred to B14. INSEE License/Provenance remains an independent hard gate.

### 22.3 License, artifact and release boundary

The INSEE provenance run retained source revision, SBOMs, license notices, hashes, ELF headers and dependency metadata only. The product SBOM contained 163 components with no missing license declarations; the build-tooling SBOM contained 1,263 components, including 9 components without a license declaration. The separate License/Provenance review therefore remains **BLOCKED** for INSEE app integration, APK packaging, binary transfer or redistribution. No INSEE native binary or diagnostic APK was uploaded or transferred to the Owner's phone.

The existing Signed Release Verification workflow uploaded its normal `rain-signed-release-apk` Actions artifact (artifact ID `17501726156`). This was the pre-existing workflow behavior; no GitHub Release was created, no Release workflow/Keystore/Signing configuration was changed, and inspection confirmed the APK does not contain `libmozjs` or `libmozglue`.

### 22.4 Main-only integration disposition

The B3 integration commit added 48 files (+7,532 lines, 0 deletions) while preserving the current Compose/Hilt app shell, updater/FileProvider, Core contracts and release-signing configuration. PR #124 and #116 were closed as **Closed / Not merged** after their required B3 deltas were ported; their branches were preserved. No new branch, PR merge, force-push, reset or branch deletion was performed.


## 23. B4 Web Platform Foundation — Phase Validation PASS / CLOSED

**B4 status: IMPLEMENTATION COMPLETE / PHASE VALIDATION PASS / CLOSED (2026-12-23).** The Owner-approved support boundary remains [B4_FOUNDATION_PROFILE.md](../modules/browser/B4_FOUNDATION_PROFILE.md), Support Profile v2. The work was performed directly on `main` in the existing `:app` Gradle module. No new dependency, manifest change, B3 IPC contract change, Core contract change, INSEE native integration or JavaScript execution was introduced.

### 23.1 Implemented scope and boundaries

The B4 implementation provides the bounded pure-Kotlin Web Platform Foundation:
- HTML tokenizer and tree construction, including malformed-input recovery, raw-text/RCDATA handling, HTML void/non-void semantics, self-closing-flag handling and preservation of trailing slashes inside unquoted attribute values.
- DOM nodes, tree mutation/traversal/query operations, text content and DOM EventTarget capture/at-target/bubble dispatch under the approved profile.
- CSS token/rule parsing, supported selectors, specificity, cascade, inheritance and the declared property subset.
- Deterministic task/microtask/timer scheduling with cancellation, bounded microtask draining and teardown.
- Window/Console façade contracts and inert, bounded resource request/response validation. No network or filesystem provider is implemented.

B4 explicitly does **not** provide layout, text shaping, font fallback, paint, rasterization, compositing, viewport rendering or frame output; these belong to B5/B6. It does not provide URL navigation or network loading (B7), Browser product UI (B8), media observation (B9), Downloader work (B10/B11), or JavaScript evaluation. INSEE remains blocked by its independent License/Provenance gate.

### 23.2 Final source and test evidence

- Exact source/test commit: `2877fe5b363edac9c91325bb0d19f207086b7baa`.
- Android Build Run [#2172 / 51095221264](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51095221264): **SUCCESS**. The Lint/Unit/Android 16 Instrumentation/Debug APK job completed successfully, including Gradle lint/build, unit tests, Android 16 instrumentation, install-launch smoke and diagnostic upload steps.
- Signed Release Verification Run [#95 / 51095221331](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51095221331): **SUCCESS**. Signed APK build, signature verification and application identity/version metadata checks passed. GitHub Release asset preparation and publication were **SKIPPED**. The existing workflow uploaded its normal signed APK Actions artifact; it remains restricted and was not downloaded, distributed or transferred.
- Test results extracted from the Run #2172 artifact: **115/115 unit tests passed**, including **47/47 B4 unit tests**; **20/20 Android 16 instrumentation tests passed**, including **5/5 B4 instrumentation tests**; no failures, errors or skipped tests.
- Android 16 Emulator evidence: API 36; Android 16 instrumentation completed; install/launch smoke reported `SMOKE_RESULT=PASS`; the app process remained stable for the recorded 30-second smoke interval. WebView differential test provider reported `com.google.android.webview` version `133.0.6943.137`.
- Lint reported **33 warnings** and did not fail the build. These warnings are retained as known findings; this closeout does not authorize unrelated warning cleanup or any quality-gate reduction.

### 23.3 Differential and regression coverage

The final B4 instrumentation set includes:
1. `htmlParserMatchesPlatformParserForDeclaredSubset`
2. `htmlParserMatchesPlatformListAndTableRecovery`
3. `htmlParserMatchesPlatformMalformedParagraphAndCommentRecovery`
4. `androidRuntimeDispatchesDomCaptureAndBubbleEvents`
5. `androidRuntimeExecutesDeclaredWebPlatformFoundation`

The final unit suite includes the tokenizer slash/self-closing regression and the previously recorded DOM, CSS, EventTarget, scheduler and resource-contract coverage. The two additional parser differential cases compare list/table recovery and malformed paragraph/comment recovery against the Android platform parser for the declared subset. Differential agreement is evidence only for the tested fixtures and is not a claim of full WHATWG conformance.

### 23.4 Reference-study disposition

B4 reference-study disposition is based on the archive assigned to Browser/Engine/Web Platform work:
- Firefox archive SHA-256: `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`. The decompiled Java archive exposes GeckoView/session/runtime wrappers but not the complete native HTML parser/DOM implementation. Official Firefox source review provides comparative subsystem context; no Firefox implementation code or binary was copied.
- RAIN-Research archive SHA-256: `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`. Its Android WebView observation is retained only as a negative/incidental cross-check: it does not provide an independent HTML parser/DOM engine and is not Browser architecture evidence or an implementation reference.
- Both archives are decompiled APK research material, not original Kotlin/Gradle source projects or complete original test suites. Static inspection does not prove runtime behavior. No decompiled code, assets, binaries or dependencies were copied.

### 23.5 Deferred gates and closeout decision

- B5 owns layout tree, geometry, text shaping/font fallback, display list, CPU raster prototype and viewport/scroll baseline.
- B6 remains the separate Production SINGTO readiness gate; the existing CPU rasterizer is not declared production-ready by B4.
- INSEE License/Provenance remains BLOCKED for app integration, APK packaging, binary transfer and redistribution; JavaScript execution remains disabled.
- Physical N4/N6/N9 remain OPEN / NOT RUN and are deferred to B14. Emulator results do not replace physical-device evidence.
- No navigation/network (B7), Browser product UI (B8), media observation (B9), candidate review (B10), transfer queue (B11), Player/Offline integration (B12), or final product acceptance (B13/B14) is claimed complete.

**Closeout decision:** all B4 Support Profile v2 implementation and phase-validation criteria are mapped to the final source/tests and the required Android 16 Emulator/CI evidence above. B4 is therefore recorded **PHASE VALIDATION PASS / CLOSED**. This does not mean final physical-device acceptance, production SINGTO readiness, INSEE legal clearance or Browser product acceptance has passed.

## 24. B5 Layout & Rendering Foundation — detailed entry plan

**Status: PHASE VALIDATION PASS / CLOSED** on source/test commit `acd5d92d47e05d2359808f357b2b9592e2441b86`. The final Android 16 Emulator, unit, Renderer IPC and SINGTO diagnostic evidence is recorded in [09_STATUS.md §38](09_STATUS.md) and [10_QUALITY.md §20.8](10_QUALITY.md). This section records the approved B5 entry plan. B5 implementation and acceptance evidence are now complete and recorded in §24.8. The original B5 start condition was satisfied by B4's closeout in §23 and [09_STATUS.md §37](09_STATUS.md).

### 24.1 Objective

Build a deterministic RAIN-owned layout and rendering foundation that consumes the B4 DOM and computed-style subset and produces bounded, testable display-list/frame output. B5 establishes the first coherent layout-to-raster path; it does not claim full browser CSS/layout compatibility or Production SINGTO readiness.

### 24.2 Initial repository and implementation audit

At B5 entry, inspect the exact current `main` tree and preserve/reuse only code whose contracts and tests match the approved architecture. The current inventory includes the SINGTO renderer package with:
- `app/src/main/java/com/rain/browser/engine/renderer/singto/CpuSoftwareRasterizer.kt`
- `app/src/main/java/com/rain/browser/engine/renderer/singto/DisplayList.kt`
- `app/src/main/java/com/rain/browser/engine/renderer/singto/RasterPrimitives.kt`

Also locate and inspect the current renderer codec, service, transport, frame presentation and process-supervision implementations by repository search; do not assume historical filenames such as `LayoutEngine.kt`, `RendererFrameTransport.kt` or `RendererFramePresenter.kt` exist at previously guessed paths. Record exact paths, public contracts, call sites, tests, resource ownership and gaps before changing code.

### 24.3 Required reference study for B5

- **Firefox:** inspect the relevant official source and available archive paths for layout tree construction, style-to-layout inputs, block/inline flow, text/font shaping, display-list/paint and WebRender/software fallback boundaries. Record exact source paths/classes/functions and distinguish source-level findings from the decompiled archive's limited visibility. Do not claim that the decompiled Java archive contains the native layout implementation.
- **RAIN-Research:** no Browser layout/rendering reference role. Inspect its Player/media frame integration only if a concrete B5 dependency requires it; otherwise mark `NOT APPLICABLE`. Its WebView host does not provide a custom layout engine or renderer.
- Compare the Firefox Browser reference with the current RAIN SINGTO code and B4 Support Profile. Use RAIN-Research only for a documented, directly relevant Player/media integration question, never as a second Browser renderer reference. The result must justify the RAIN-specific design; copying decompiled code, assets, binaries or dependencies is prohibited.

### 24.4 In-scope work packages

1. **B4 integration and computed-style input:** define a stable, bounded input snapshot from the B4 DOM and supported computed CSS values; handle unsupported/inert styles without silently broadening B4.
2. **Layout tree and geometry:** define layout nodes/boxes, containing-block and coordinate rules, margin/padding/border/content geometry, deterministic block flow and the approved initial inline/text flow subset.
3. **Text and fonts:** establish deterministic text measurement/shaping interfaces, Android font resolution/fallback strategy, Unicode and Thai text handling, line breaking and overflow behavior. Keep platform font access behind a testable abstraction.
4. **Viewport and scene generation:** define viewport dimensions, scale/density inputs, scroll offset semantics and deterministic conversion from layout results to a display list.
5. **Raster prototype integration:** use the existing CPU rasterizer only as the B5 prototype/test backend; define bounded commands, clipping, coordinate limits, pixel format and frame dimensions. Do not label this Production SINGTO.
6. **Frame lifecycle and presentation baseline:** audit and integrate the existing renderer service/codec/transport/presentation contracts where appropriate; ensure descriptor ownership, close-once semantics, generation checks, resize handling and failure cleanup are explicit.
7. **Input baseline:** support only the layout/scroll/input primitives explicitly needed by the B5 profile; hit testing or full pointer interaction must not be added unless already included in the approved B5 scope/acceptance criteria.
8. **Resource and security limits:** bound DOM/layout node counts, text length, nesting/depth, dimensions, pixel count, display-list size, allocation and execution time; fail closed on malformed or oversized input.

### 24.5 Explicit non-goals

- No production SINGTO certification or native backend promotion; that is B6.
- No JavaScript execution or INSEE integration while the license/provenance gate is blocked.
- No URL navigation, HTTP/TLS, redirects, DNS, sockets, resource fetching or browser cache; that is B7.
- No Browser product UI, tabs, menus or settings; that is B8.
- No media observation or Downloader candidate/queue features; those are B9–B11.
- No HLS/manifest child-resource enumeration.
- No claim of full CSS layout, flex/grid, transforms, compositing, SVG/Canvas, animation, WebGL or Firefox parity unless separately approved and added to the profile.

### 24.6 Required test and validation strategy

- Deterministic unit tests for layout-tree construction, box geometry, block/inline flow, margins/padding/borders, containing blocks, overflow and viewport/scroll coordinate calculations.
- Text tests covering ASCII, Thai, mixed Thai/Latin, combining marks, Unicode supplementary characters, fallback behavior, line wrapping and stable measurement under a pinned test font/environment.
- Display-list serialization/validation tests, including invalid opcodes/coordinates, clipping, maximum dimensions, malformed data and version compatibility.
- Deterministic raster tests with golden pixel/frame comparisons for supported primitives; compare exact bytes only in a pinned environment and use documented tolerances only where the platform/font stack requires them.
- Renderer lifecycle tests for resize, stale generation, process/service failure, descriptor transfer/closure, duplicate close, cancellation and cleanup after partial failure.
- Android 16 Emulator validation on the exact final B5 SHA for font resolution, Thai text, viewport resize, scrolling, frame transport/readback and app/renderer lifecycle. Record image/API/ABI, test commands, workflow/run/job IDs and artifacts.
- Keep physical-device-only N4/N6/N9 and actual-device rendering/readback cases OPEN / NOT RUN until B14 Final Integrated Acceptance.

### 24.7 B5 exit criteria and required evidence

B5 may close only when:
1. The implementation remains within the approved B5 scope and consumes B4 contracts without changing B4 semantics or Core boundaries.
2. Layout and geometry are deterministic and covered by the declared regression matrix.
3. Thai/Unicode text measurement, fallback and line-break behavior are covered by reproducible tests.
4. Display-list validation and bounded CPU raster output pass deterministic tests.
5. Renderer frame/descriptor lifecycle and failure cleanup pass their tests.
6. All required build, lint/static, unit, integration and Android 16 Emulator checks pass on the final compatible SHA.
7. A B5 traceability matrix links each criterion to implementation, test and exact evidence.
8. Reference-study findings, unresolved gaps, limitations and deferred physical-device gates are recorded.
9. A detailed plan for B6 is prepared from B5's actual findings before B5 closeout; B6 implementation must not start before B5 is accepted and closed.
B5 implementation and closeout are complete within the profile below. B6 remains READY TO PLAN / NOT STARTED until its entry decisions are reviewed and approved; no B6 implementation, dependency addition, native binary packaging, release/signing change or physical-device artifact transfer is authorized by this plan.

### 24.8 B5 implemented profile, traceability and closeout evidence

**Accepted source/test SHA:** `acd5d92d47e05d2359808f357b2b9592e2441b86`.
#### Implemented behavior and explicit limits

- B5 validates the bounded live B4 DOM, then copies the selected document subtree into a detached layout snapshot. Layout output does not retain mutable B4 DOM nodes.
- DOM bounds: maximum depth 256; 10,000 layout nodes; 65,536 aggregate text/comment characters; 128 attributes per element; 128-character tag and attribute names; 4,096 characters per attribute value; 65,536 aggregate attribute characters.
- CSS bounds: 262,144 stylesheet characters; 4,096 valid rules; 16,384 valid declarations; 256 selectors per rule. The CSS parser fails closed when a configured bound is exceeded.
- Layout coordinates are bounded to ±1,000,000 CSS pixels; maximum text lines are 8,192. Viewport dimensions are at most 4,096 output pixels per axis, and the RGBA frame allocation must not exceed the Renderer contract limit of 32 MiB.
- `B5Viewport.width` and `height` are output/device pixels. `scrollX` and `scrollY` are CSS pixels. `deviceScaleFactor` defaults to 1.0, is bounded to 0.5–4.0, and converts CSS geometry and text metrics into output pixels.
- The supported flow remains bounded block flow plus flattened inline text flow measured with Android `StaticLayout`; platform font fallback supplies Thai and Unicode glyph coverage. Child-specific inline styles are not independently shaped/painted by this initial profile and are not advertised as supported inline-style fidelity.
- `overflow: visible` and `overflow: hidden` are supported. Hidden overflow clips descendant paint and text to the padding box. `overflow: auto` and `overflow: scroll` are unsupported and fail closed; scrolling remains viewport-level only.
- `DisplayList.Builder` enforces 256 commands at construction, and `RendererDisplayListCodec.MAX_COMMANDS` references the same limit. Output remains bounded by the existing Renderer payload and frame contracts.
- B5PageRenderer combines the CPU rasterizer's background/border paint with Android Canvas text output. This is a deterministic B5 prototype/test path, not Production SINGTO certification.

#### Reference-study findings and disposition

- **Firefox archive:** `Firefox-Research/Decompiled/sources/mozilla/components/browser/engine/gecko/NestedGeckoView.java` shows host-level nested-scroll integration through `NestedScrollingChildHelper`, touch handling and Gecko PanZoomController interaction. `Firefox-Research/Decompiled/sources/org/mozilla/fenix/browser/BaseBrowserFragment.java` shows browser-host toolbar/scroll behavior. These are Android host integration observations, not evidence of Gecko's native layout or raster algorithms.
- **RAIN-Research archive:** `RAIN-Research/Decompiled/sources/defpackage/qg3.java` (including the inspected WebView setup/settings and client configuration blocks) configures the browser through Android WebView. Its permissive mixed-content setting was explicitly not adopted. `te5.java` is a WebView subclass whose `onScrollChanged` and `onTouchEvent` route host scroll/touch observations through a throttled helper; `ug3.java` handles `onPageFinished` and `onRenderProcessGone` host lifecycle callbacks. This archive does not expose an independent HTML/CSS layout or renderer implementation.
- The official Firefox source review covered Gecko layout/text and the WebRender/SWGL rendering boundary at source level. The decompiled APK archives do not contain the complete native Gecko layout/rendering implementation; static review is not runtime proof.
- No decompiled code, assets, binaries or dependencies were copied from either archive. The research informs architecture and lifecycle comparisons only.

#### B5 requirement-to-test traceability

| Requirement | Implementation | Verification | Result |
|---|---|---|---|
| Detached bounded DOM input | `B5LayoutEngine.snapshotElement`, `validateDocumentBounds` | `layoutResultIsDetachedFromLaterDomMutations`, DOM metadata/node/text/depth bound tests | PASS |
| CSS input bounds | `CssParser` rule/declaration/selector limits | `layoutRejectsStylesheetsExceedingCssRuleLimit`, `layoutRejectsExcessiveCssDeclarationsAndSelectors` | PASS |
| Containing-block and box geometry | `layoutElement`, content-box width, margins/padding/borders | `blockElementsProduceNestedGeometryAndPreserveDocumentOrder`, `childWidthUsesParentContentBoxAsContainingBlock`, `blockMarginsStayOutsideBorderBoxAndSeparateSiblings` | PASS |
| Thai/Unicode text and fallback | Android `StaticLayout` and platform font fallback | Thai/mixed text, combining-mark and supplementary-character unit and Android 16 tests | PASS |
| Device scale and viewport/scroll | `B5Viewport.deviceScaleFactor`, scaled display list and Canvas text | `deviceScaleFactorConvertsCssPixelsToOutputPixels`, Android 16 scale/resize/scroll tests | PASS |
| Overflow behavior | inherited clipping in display-list paint and text-line Canvas clipping | visible/hidden/unsupported-mode unit tests; Android 16 hidden-overflow pixel test | PASS |
| Bounded display list and frame | 256-command builder/codec limit; 32 MiB frame cap | B5 display-list bound test; `RendererDisplayListCodecTest`; viewport/frame bound test | PASS |
| Renderer/PFD lifecycle | existing Renderer service, protocol, descriptor and supervisor contracts | SINGTO baseline lifecycle suite, 30-cycle resize test and delayed-release diagnostic below | PASS |
| Android 16 integrated B5 path | final B5 source/test SHA | Android Build Run #2234, API 36, B5 instrumentation 6/6 | PASS |

#### Exact final evidence

- Android Build Run [#2234 / 51238149926](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149926): SUCCESS on the accepted source/test SHA. Unit tests 141/141; Android 16 instrumentation 26/26; no failures, errors or skips. B5 unit tests 26/26 and B5 Android instrumentation tests 6/6.
- Android 16 API 36 install/launch smoke: `SMOKE_RESULT=PASS`; process PID 4866 remained stable for the full 30-second observation. WebView provider was `com.google.android.webview 133.0.6943.137`.
- Lint and Debug APK build completed successfully. Lint reported 35 warnings; they remain visible and are not waived by B5 acceptance.
- SINGTO CPU Rasterizer Run [#179 / 51238149875](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149875): SUCCESS. CPU rasterizer 10/10, display-list codec 4/4, supervisor state machine 1/1; Android PFD/renderer baseline instrumentation 10/10; 30-cycle viewport-resize test 1/1; delayed-release 30-run diagnostic 1/1. Baseline diagnostics: 113 client sends, 61 PFD reads, 0 FRAME_BUSY replies and 113 successful releases. Delayed-release diagnostic: 30 FRAME_BUSY replies and 30 successful releases.
- Renderer B3 IPC regression Run [#122 / 51238149883](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149883): SUCCESS. This is regression evidence only; B3 remains closed from its earlier acceptance.
- Signed Release Verification Run [#149 / 51238150050](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238150050): SUCCESS; signed APK, signature and application identity/version checks passed. GitHub Release asset preparation and publication were skipped. The signed APK remains a restricted CI artifact and was not downloaded or distributed.

#### Phase disposition

**B5 — Layout & Rendering Foundation: PHASE VALIDATION PASS / CLOSED.**

B5 closure does not certify Production SINGTO, full browser/CSS compatibility, Firefox parity, physical-device acceptance or Browser Product Acceptance. The CPU rasterizer remains a prototype/test backend until B6. Physical-device N4/N6/N9 cases remain OPEN / NOT RUN and are deferred to B14. INSEE License/Provenance remains an independent BLOCKED gate; JavaScript execution remains disabled.

### 24.9 B6 Production Rendering & Native Readiness — detailed entry plan

**Status: ACTIVE / NOT ACCEPTED (2026-12-24).** B5 is historically closed; B6 implementation and validation work is underway. This plan remains the governing scope. The current SINGTO CI failure and required follow-up are recorded in `09_STATUS.md §39`. Reverse Engineering findings must be added to the B6 decision record before changing the approved backend direction. Any architecture/backend/dependency/source-reuse change remains subject to its existing Owner approval gate.

#### Objective

Establish and validate the production SINGTO rendering architecture and native-readiness path. B6 is a separate production gate; it must not promote the B5 CPU rasterizer merely because its tests pass.

#### Work packages

1. **B6 entry audit:** inspect the exact B5-accepted tree, renderer contracts, frame transport, display-list codec, B5 text and clipping limitations, memory bounds and all B5 evidence. Preserve B3/B5 accepted contracts unless an explicit change is approved.
2. **Reference study:** examine the official Firefox/WebRender and SWGL source boundaries for scene/display-list processing, software/GPU backend separation, texture/resource lifetime, text/glyph handling and renderer process ownership. Firefox is the Browser rendering reference. Do not compare RAIN-Research WebView as a Browser renderer; inspect its Player/media frame integration only if a concrete B6 dependency requires it, otherwise mark it NOT APPLICABLE. Record exact source paths, classes/functions, lifecycle, error handling, security properties and evidence limitations. No decompiled code/assets/binaries/dependencies may be copied.
3. **Native backend decision:** evaluate viable native implementation approaches, Android ABI/NDK/JNI/IPC boundaries, build reproducibility, license/provenance, maintenance, memory footprint and fallback behavior. Do not choose a language, add dependencies or introduce native binaries until the technical and provenance assessment is documented and approved.
4. **Production rendering profile:** specify the exact supported primitives and semantics for geometry, clipping, text shaping/glyph rasterization, opacity/compositing, resource lifetime, resize, cancellation, frame format and failure behavior. Any unsupported feature must fail safely or be explicitly marked unsupported; do not claim full browser parity.
5. **Process and memory safety:** define bounded allocations, frame dimensions/bytes, descriptor ownership, generation/session validation, renderer process death/rebind, cancellation, cleanup and denial-of-service behavior. Preserve the rule that sensitive request headers, cookies, authorization tokens and referers never cross Core contracts.
6. **Backend implementation and integration:** only after the approved backend decision, implement the production renderer behind the existing SINGTO boundary. Keep the B5 CPU backend as a test/reference backend unless a separately approved migration plan says otherwise.
7. **Validation:** add deterministic pixel/golden tests, supported-profile conformance tests, malformed/oversized-input tests, lifecycle/process-death/cancellation tests, resize and descriptor-leak tests, stress tests, and Android 16 Emulator validation on the exact final B6 SHA. Record ABI, environment, workflow/run/job IDs and artifacts.
8. **Performance and reliability:** measure frame latency, throughput, memory peak, CPU/GPU use, thermal behavior where measurable, cancellation/recovery and repeated navigation-like render workloads. Establish explicit budgets before claiming production readiness.
9. **Deferred device acceptance:** physical-device N4/N6/N9 and final integrated rendering checks remain OPEN / NOT RUN until B14 Final Integrated Acceptance.

#### B6 exit gates

- Production backend architecture and supported rendering profile are explicitly approved.
- Native dependency and license/provenance closure is complete for every shipped component.
- Production renderer implementation passes deterministic, lifecycle, safety, resource-bound, performance and Android 16 Emulator checks on one exact SHA.
- B5 CPU prototype is not misrepresented as production SINGTO.
- INSEE License/Provenance remains an independent gate and is not waived by B6.
- No native binary packaging, APK distribution, release/tag creation, signing/keystore/workflow change or physical-device artifact transfer is authorized by this plan alone.

 
## 25. Owner direction — Reverse Engineering-driven development across B0–B14

### 25.1 Purpose and meaning

Reverse Engineering is the required engineering method for RAIN Browser and the dependent Browser/Downloader/Player/Offline/Media subsystems. The team studies the supplied reference applications to understand architecture and behavior, reconstructs their relevant design at the level supported by evidence, compares it with RAIN's current specifications and implementation, and then independently designs and implements RAIN-owned components.

The goal is to reduce avoidable trial-and-error and discover proven boundaries, state machines, lifecycle patterns, rendering stages, resource policies, failure recovery and test strategies. It is **not** a directive to copy an application wholesale or to import decompiled implementation. Firefox is the principal and authoritative sample for Browser/Engine study. RAIN-Research is the sample for video/media detection, candidate selection, Downloader, background transfer and Player workflow. Any WebView/Browser host code inside RAIN-Research is incidental context for its video-download workflow, not a Browser reference. Neither archive is a complete original source project.

### 25.2 Mandatory study cycle in every Phase

For each Phase B0–B14, the assigned work must include all applicable steps below:
1. **Before design:** read the governing RAIN documents, Phase Spec and current implementation; identify the exact subsystem question to investigate.
2. **Reference inspection:** inspect the archive assigned to the subsystem by §4: Firefox for Browser/Engine/Web Platform; RAIN-Research for video/media detection, candidate selection, Downloader and Player. Inspect the other archive only for a directly relevant cross-module/platform question, and record why that cross-reference is needed. Do not use RAIN-Research WebView/Browser host code as Browser architecture, behavior, navigation, engine or rendering evidence. Use archive inventory, decompiled paths, classes, methods, resources, manifest entries and native symbols as available. A reference may be marked NOT FOUND only after a documented search.
3. **Behavior reconstruction:** map component ownership, inputs/outputs, state transitions, control/data flow, threads/processes, resource ownership, lifecycle, cancellation, error/recovery behavior, security checks and relevant tests.
4. **Comparison:** compare each reference with the approved RAIN architecture and actual RAIN implementation. Record similarities, differences, gaps, risks, performance implications and evidence limitations.
5. **RAIN design decision:** classify each finding as STUDY ONLY, REIMPLEMENT, CANDIDATE FOR REVIEW, REJECTED or APPROVED FOR USE (the last status requires the existing separate Owner/license gate). Explain why the chosen RAIN approach is appropriate; do not assume the reference is correct for Android or RAIN constraints.
6. **Implementation:** implement only the approved RAIN design, preserving module ownership and contracts. Revisit reference files when implementation reveals a new question; do not treat the initial study as a one-time checkbox.
7. **Validation:** compare behavior using lawful observable fixtures, differential tests, regression tests and RAIN acceptance criteria. Static decompilation is not runtime proof; record untestable behavior as NOT VERIFIED.
8. **Handoff/closeout:** include study coverage, exact paths, findings, decisions, test links/results, unresolved questions and the next Phase's focused study plan.

A Phase cannot claim its required reference study is complete if a relevant archive was not inspected and no explicit NOT FOUND / NOT VERIFIED explanation is supplied. If archive access, extraction or decompilation blocks a necessary decision, mark the dependent work BLOCKED and notify the Owner rather than guessing.

### 25.3 Phase-by-phase reference study matrix

| Phase | Firefox study focus | RAIN-Research study focus | Required comparative output |
|---|---|---|---|
| B0 — Product Direction & Baseline | Product boundaries, Firefox Browser/Engine decomposition, browser lifecycle and non-goals visible in the archive | App feature inventory focused on video/media detection, download and Player workflow; Android packaging | Baseline map, scope/non-goals, archive responsibility map, reference coverage plan and B1 study plan |
| B1 — Dual Reference Study | Browser UI/state, engine adapter, tabs/session, process/IPC, networking, HTML/DOM/CSS/JS visibility, storage, permissions, rendering, tests and notices | Video/media detection, resource observation, candidate metadata/selection, download queue/transfer, background work, storage and Player; incidental WebView code is not Browser evidence | Separate archive inventories/checksums, Firefox Browser coverage, RAIN video-download coverage, traceable findings, unknowns, reuse disposition and source/license limits |
| B2 — Integrated System Architecture | GeckoView/engine adapter boundary, browser state/store, process separation, permission/resource interfaces and subsystem ownership | Downloader app architecture, service/repository/worker boundaries, media-to-download flow, queue state and Player handoff; not Browser architecture | RAIN ownership map, component/sequence/state diagrams, contracts, threat model and rejected alternatives |
| B3 — Engine & Android Runtime Foundation | Firefox Browser runtime/session lifecycle, process model, IPC, service binding, crash/restart, descriptor/resource ownership and Android integration | RAIN-Research download-service/background lifecycle only when directly relevant to a cross-module dependency; no substitution for Browser process evidence | Host/Renderer/Engine boundary comparison, IPC/PFD lifecycle matrix, runtime harness cases and NOT VERIFIED register |
| B4 — Web Platform Foundation | Available parser/DOM/CSS/JS adapter interfaces, Web APIs and platform boundaries; native implementation absent from APK must be marked NOT VERIFIED | No Browser/Engine reference role. Inspect only a directly relevant media/download handoff boundary; otherwise NOT APPLICABLE | Supported-platform profile, parser/DOM/CSS/scheduler decisions, differential fixtures and explicit unsupported behavior |
| B5 — Layout & Rendering Foundation | Firefox-exposed layout/frame/display-list concepts and rendering interfaces; identify what the APK cannot expose | No RAIN Browser rendering reference. Inspect Player/media frame integration only if directly required; otherwise NOT APPLICABLE | RAIN layout-to-display-list pipeline, text/font strategy, scene invalidation model, visual fixtures and performance budget mapping |
| B6 — Production Rendering & Native Readiness | Firefox-exposed rendering backend interfaces, compositor/process boundaries, GPU/software fallback clues, frame lifecycle and native library metadata | No RAIN Browser renderer reference. Inspect media/Player integration only if a concrete dependency requires it; otherwise NOT APPLICABLE | Backend comparison matrix, CPU/GPU/software trade-offs, ABI/dependency/license/security audit, Android benchmark and production-backend decision evidence |
| B7 — Browser Host, Navigation & Network | Firefox Browser navigation/session state, request interception, redirects, TLS/security interfaces, resource loading and cancellation | No RAIN Browser/navigation reference. RAIN-Research media-observation boundaries may be consulted only for a direct Browser-to-Downloader integration question | Host/network state machine, origin/resource policy, cancellation and security test matrix |
| B8 — Browser Product UI & Controls | Firefox Browser UI patterns: homepage, address/search, tabs, menus, settings, history, bookmarks, permissions and accessibility behavior | Only Downloader-facing entry point/handoff UI where relevant; do not use RAIN-Research WebView tabs/navigation as RAIN Browser UI reference | RAIN-owned UI/state mapping, interaction inventory, localization/accessibility and UI test matrix; no copied branding/assets |
| B9 — Browser Background Media Observation | Media/session delegates, resource lifecycle, tab/page association and supported metadata interfaces; distinguish playback control from resource extraction | Media/resource detection, metadata extraction, source lifecycle and background observation behavior | Evidence-based observation model, origin/tab/page provenance, stale invalidation and false-positive tests |
| B10 — Downloader Candidate Review & User Selection | Browser-to-download handoff and permission/user-confirmation patterns | Candidate aggregation, deduplication, selection panel, rename/select-all and confirmation flow | Candidate state machine, UI ownership, user-confirmation boundary and no-enqueue-before-confirmation tests |
| B11 — Downloader Engine & Queue | Download APIs/manager patterns, pause/resume/retry, HTTP Range/ETag and service lifecycle | Transfer engine, queue persistence, progress, retry, file validation and background work | RAIN-owned queue state machine, authorized request boundary, recovery/integrity tests and explicit protocol limits |
| B12 — Player & Offline Integration | Media session, playback control, offline/storage interfaces and lifecycle where exposed | Player implementation, file handoff, playback state, saved-file/library lifecycle | Validated asset capability/lease, Player/Offline ownership and retention/recovery tests |
| B13 — Compatibility, Stability, Security & Performance | Relevant compatibility suites, crash recovery, security controls, performance methodology and known platform limits | Real-site behavior, app lifecycle, transfer/playback stability and resource limits | Measured compatibility matrix, risk register, regression/security/performance comparison; no blanket parity claim |
| B14 — Final Integrated Acceptance | End-to-end reference workflows and known limitations for comparison | End-to-end browse → observe → select → download → validate → play/offline workflows | Integrated evidence matrix, physical-device results, unresolved limitations and Owner acceptance |

The matrix is a required minimum. The detailed study depth for the next Phase is planned progressively under §11; do not invent detailed implementation scope for future Phases before the preceding evidence is available.

### 25.4 Required finding record

Each material finding must record:
- Phase and RAIN subsystem/question;
- archive filename, package identity, version and SHA-256 when available;
- exact archive path plus class/method/resource/native symbol (or documented search scope when not found);
- observed fact, inferred behavior and hypothesis as separate statements;
- component ownership, inputs/outputs, state/data/control flow, lifecycle, error/recovery and security behavior;
- relevant reference tests or official documentation, if available;
- comparison with current RAIN Spec and source path;
- RAIN decision and rationale: STUDY ONLY / REIMPLEMENT / CANDIDATE FOR REVIEW / REJECTED / APPROVED FOR USE;
- evidence limitations, unknowns, risk, test case and acceptance criterion affected.

Use this compact template in each Phase report:

```text
Finding ID:
Phase / RAIN subsystem:
Reference archive + package/version + SHA-256:
Reference path / class / method / symbol:
Observed facts:
Inferences / hypotheses:
Lifecycle / state / error / security:
RAIN implementation/spec comparison:
Decision + rationale:
Required RAIN change (if any):
Validation/test evidence:
Limitations: VERIFIED / NOT VERIFIED / NOT FOUND
```

### 25.5 Rework and phase-status control

The new method applies to future work and to any necessary reassessment of existing work. It does not automatically invalidate prior acceptance records or silently reopen B0–B5. When reference study or current implementation audit identifies a material mismatch:
1. identify the exact RAIN requirement, source path, reference evidence and acceptance criterion affected;
2. classify impact as no change, documentation clarification, targeted implementation rework, or architecture-level change;
3. determine whether the issue is within the current Phase or requires a formally reopened/adjusted earlier Phase;
4. preserve historical closeout evidence and record any superseding decision transparently;
5. obtain Owner approval where the existing change-control rules require it before changing architecture, contracts, dependencies, source reuse, security invariants or Phase acceptance;
6. update the relevant canonical Spec and status before implementation when the approved design/plan changes.

B0–B5 closeouts remain historical records until an evidence-based review determines otherwise. Current B6 work and its failed performance gate must be evaluated against this methodology without reducing any existing threshold. In particular, the documented B5 text-rendering P95 miss and B6 backend/IPC diagnostic discrepancies must be treated as open evidence items, not hidden by changing budgets or declaring PASS.

### 25.6 Legal, security and technical boundaries

- The supplied archives are decompiled APK inspection material, not complete original source repositories or complete test suites.
- Do not copy decompiled source, product assets, branding, icons, strings, native binaries or dependencies.
- Source/dependency reuse requires exact provenance, applicable license/notices, generated-code and dependency/build closure, security/ABI/Android review and separate Owner approval.
- A reference architecture is evidence, not an automatic design mandate. RAIN must independently implement compatible concepts under its approved Kotlin/Android/Native stack and module boundaries.
- Do not select GeckoView, Gecko/libxul, WebRender, SWGL, SpiderMonkey or any other backend/runtime merely because Firefox uses it. Evaluate fit, license, Android integration, CPU/GPU/readback, memory, performance and maintenance.
- Do not bypass authentication, DRM, paywalls, origin isolation or user consent. Never place Cookie, Authorization, Token, Referer or raw request headers in Core payloads.
- Existing CI, Emulator, physical-device, Native Gate, performance, security, signing and Release acceptance requirements remain unchanged.


## 26. B0 Reverse Engineering reassessment — evidence and closeout (2026-12-24)

**Decision: B0 REVERSE ENGINEERING REASSESSMENT PASS / CLOSED.** This reassessment preserves the historical B0 closeout and adds a B0-level baseline map under the current §25 method. It is a documentation/audit closeout only; it does not claim that B1's full dual-reference study or any production Browser feature is complete. The source baseline is `e3d057628b55db1bf0999dc06eb07c578c803318`; current `main` is `6f5c85e3d996c27ed30796a8a6925e4f15782562`. The two commits between them change only this Browser specification and `09_STATUS.md`; no application source changed.

### 26.1 Owner-confirmed product direction, boundaries and non-goals

The current product direction is confirmed by `01_PROJECT.md`, §§1–6 and Owner decisions:

- RAIN owns an Android Browser Engine running on-device; RAIN does not operate a web server. Websites connect to their normal origin servers.
- Browser is a Feature Module, not Core. Core remains a thin contracts/events/registry boundary and must not know the feature-module list.
- Browser owns browser UI, address/search, navigation, tabs, page lifecycle, history, bookmarks, session, private profile, permissions, browser settings and its Engine integration.
- Browser supplies page/resource context and provenance for background media observation. Downloader owns candidate aggregation, selection/confirmation, queue, transfer and file validation. Player and Offline are separate owners connected through approved Core contracts/events.
- Feature modules do not call one another directly. Core messages must not carry Cookie, Authorization, Token, Referer, raw credentials or request headers.
- Firefox is a behavior/architecture reference, not a product to embed or copy. RAIN-Research is an application-workflow reference, not the RAIN product specification.
- Non-goals include embedding the complete Firefox/Gecko/libxul/Fenix stack, using GeckoView as the final engine, copying decompiled implementation/assets/branding/binaries, building a RAIN web server, allowing Browser to own Downloader queue/transfer, bypassing DRM/paywalls/authentication/access controls, or claiming Firefox parity without measured compatibility evidence.
- Translate/TTS remain future modules; this B0 reassessment adds no product scope.

### 26.2 Reference archive identity and integrity — rechecked

Both Library originals were materialized read-only for this audit. ZIP CRC and SHA-256 were recomputed; no archive contents were changed.

| Archive | Package / version | Size | ZIP inventory | Integrity | SHA-256 |
|---|---|---:|---:|---|---|
| `Firefox-Research-Full.zip` | `org.mozilla.firefox` 161.0.1; versionCode 2016199487 | 179,759,155 bytes | 30,447 entries; 24,268 Java source outputs | CRC PASS | `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1` |
| `RAIN-Research-Full.zip` | `videoplayer.videodownloader.downloader` 2.0.1; versionCode 101 | 113,644,054 bytes | 69,944 entries; 30,639 Java files in each of two extraction views | CRC PASS | `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0` |

The RAIN archive's `Decompiled/` and `Browser-Report/` trees contain the same number of Java files and are alternate/duplicate extraction views, not two independent source sets. Both archives are decompiled APK research material, not original source repositories or complete test suites. Static inspection does not prove runtime behavior or expose all native implementation details.

**Decompilation-error evidence limit:** the earlier record reports 358 Firefox JADX errors, but no corresponding JADX log/report is present in the ZIP inventory inspected in this reassessment. The number is therefore **REPORTED / NOT INDEPENDENTLY VERIFIED** and must not be used as a measured archive-quality statistic until the original log is located.

### 26.3 Firefox reference findings for B0

Exact archive paths inspected:

- `Firefox-Research/Decompiled/resources/AndroidManifest.xml`: package identity and declarations for `FenixApplication`, `HomeActivity`, `DownloadService` and `MediaSessionService`.
- `Firefox-Research/Decompiled/sources/org/mozilla/fenix/HomeActivity.java`: host activity creation, intent handling, selected-tab/store access and Activity lifecycle.
- `Firefox-Research/Decompiled/sources/org/mozilla/fenix/browser/BrowserFragment.java`: browser-screen lifecycle and tab/collection integration.
- `Firefox-Research/Decompiled/sources/mozilla/components/browser/state/store/BrowserStore.java`: browser state reducer and action dispatch boundary.
- `Firefox-Research/Decompiled/sources/mozilla/components/browser/toolbar/BrowserToolbar.java`: toolbar presentation/edit state and URL/search/site-information accessors.

**Finding FX-B0-01 — application host and lifecycle**

- **Observed facts:** `HomeActivity.java` contains `onCreate`, `onStart`, `onResume`, `onPause`, `onStop` and `onDestroy` overrides. The inspected code obtains the application Core store, reads selected-tab state and creates/uses the Gecko engine view through the application component boundary. Lifecycle work is not concentrated in one navigation callback.
- **Inferences:** the host activity coordinates app-level lifecycle and connects UI to shared browser state; it is not itself the complete engine.
- **RAIN comparison:** current RAIN `:app` has an UpdateGate launcher and a module-home `MainActivity`; no production Browser host/navigation screen is present on current `main`.
- **Decision:** STUDY ONLY for host/lifecycle decomposition; REIMPLEMENT with RAIN-owned Browser host and explicit Engine/Renderer boundary.

**Finding FX-B0-02 — browser screen and state ownership**

- **Observed facts:** `BrowserFragment.java` exposes `onStart`, `onResume` and `onStop`; it observes tab-collection storage and uses browser/session state. `BrowserStore.java` dispatches actions through reducer paths including tab-list and tracking-protection actions. `BrowserToolbar.java` exposes URL/title/private/site-info state and edit/autocomplete/URL-commit listeners.
- **Inferences:** screen lifecycle, browser state transitions and toolbar presentation are distinct responsibilities with explicit state interfaces.
- **Evidence limits:** this B0 inspection does not reconstruct every reducer action, tab persistence implementation or full UI event sequence; those belong in B1's coverage matrix.
- **RAIN comparison:** RAIN's current module-home is not a Browser UI. Its future Browser state must remain Browser-owned and must not migrate into Core.
- **Decision:** STUDY ONLY; REIMPLEMENT the separation using RAIN contracts and ownership.

**Finding FX-B0-03 — download and media service boundary**

- **Observed facts:** the Firefox manifest declares `DownloadService` and `MediaSessionService` separately from `HomeActivity`.
- **Inferences:** the package exposes distinct Android service entry points for download and media-session concerns.
- **Evidence limits:** the B0 paths inspected do not prove the complete download queue, media extraction, service restart or persistence behavior. These are B1 questions.
- **RAIN comparison:** RAIN's approved design assigns transfer/queue to Downloader and playback to Player; Browser must not absorb either owner.
- **Decision:** STUDY ONLY; keep the RAIN ownership split. No Firefox source or dependency is approved for reuse.

The decompiled Java layer exposes host/UI and typed browser-state boundaries, but not the complete native Gecko HTML/DOM/CSS/JavaScript/network implementation. It supports product decomposition and host-boundary study, not a claim that the complete engine has been reconstructed.

### 26.4 RAIN-Research incidental WebView/app-shell observations for B0 — not Browser reference

**Scope clarification:** The Owner-provided purpose of `RAIN-Research-Full.zip` is to study video downloading. The WebView and BrowserActivity observations below are retained only as incidental context showing how this video-downloader app hosts web content and connects page/resource callbacks to its media/download workflow. They are **not** a reference baseline for RAIN Browser architecture, Browser behavior or Engine implementation. Use `Firefox-Research-Full.zip` for those Browser questions.

Exact archive paths inspected:

- `RAIN-Research/Browser-Report/resources/AndroidManifest.xml` and `RAIN-Research/Decompiled/resources/AndroidManifest.xml`: package/version and Android component declarations.
- `RAIN-Research/Browser-Report/sources/videoplayer/videodownloader/downloader/activity/MainActivity.java`: sample entry activity; extends `BrowserActivity`.
- `RAIN-Research/Browser-Report/sources/videoplayer/videodownloader/downloader/activity/BrowserActivity.java`: browser host, WebView setup/integration, download affordances and Activity lifecycle.
- `RAIN-Research/Browser-Report/sources/videoplayer/videodownloader/downloader/activity/ThemableBrowserActivity.java`: shared Activity/theme base.
- `RAIN-Research/Decompiled/sources/defpackage/te5.java`: `te5` extends Android `WebView`; includes scroll/touch handling.
- `RAIN-Research/Decompiled/sources/defpackage/qg3.java`: browser-view composition and WebView/tab-related state.
- `RAIN-Research/Decompiled/sources/defpackage/ug3.java`: WebView-client callbacks.
- `RAIN-Research/Browser-Report/sources/videoplayer/videodownloader/downloader/activity/BasePlayerActivity.java` and `.../twelve/activity/VideoPlayerActivity.java`: Player Activity lifecycle and screen boundary.
- `RAIN-Research/Browser-Report/sources/videoplayer/videodownloader/downloader/app/DownloaderApp.java`: application class.

**Finding RN-B0-01 — browser host, WebView and tab lifecycle**

- **Observed facts:** `MainActivity` extends `BrowserActivity`. `BrowserActivity` overrides `onCreate`, `onResume`, `onPause` and `onDestroy`; the inspected lifecycle code iterates its browser-view collection and invokes per-view lifecycle methods. `qg3` composes the browser view and holds a `te5` instance; `te5` is a subclass of Android `WebView`.
- **Inferences:** the sample's visible browser is a WebView-host application with an app-managed collection of browser views/tabs; it is not an independent HTML/DOM/CSS/JavaScript engine.
- **RAIN comparison:** RAIN's current B4/B5 code is its own prototype foundation; production Browser host, navigation and network authority are not yet present.
- **Decision:** STUDY ONLY for Android host and lifecycle patterns. Do not adopt WebView as the RAIN-owned final Engine.

**Finding RN-B0-02 — navigation, resource and renderer callbacks**

- **Observed facts:** `ug3.java` contains `onPageStarted`, `onPageFinished`, `shouldOverrideUrlLoading` (both overloads), `shouldInterceptRequest`, `onLoadResource`, `onReceivedError`, `onReceivedHttpError`, `onReceivedHttpAuthRequest` and `onRenderProcessGone`. The callbacks update browser view/activity state, handle navigation/resource observations and react to load/render-process errors.
- **Inferences:** the sample relies on WebView callbacks as its host integration point for page lifecycle, resource observation and failure notification.
- **Evidence limits:** callback presence and static code paths do not establish reliable media detection, complete redirect/origin security, request authorization policy, crash recovery correctness or runtime behavior. The obfuscated helper calls in `ug3` require B1 tracing before any behavioral conclusion.
- **RAIN comparison:** RAIN's future Browser Host owns navigation/network authority; Renderer is isolated and must not gain independent network authority. Resource observations must be provenance-bound and must not forward secrets through Core.
- **Decision:** STUDY ONLY for callback inventory; REIMPLEMENT under RAIN's security and process boundaries. The sample's callback code is not approved for reuse.

**Finding RN-B0-03 — Download, storage and Player app surface**

- **Observed facts:** the inspected manifest declares 113 Activity entries and 20 Service entries in total, including third-party SDK components. App-package Activity entries include `DownloadActivity`, `WebDownloadActivity`, `HistoryActivity`, `BookmarkActivity`, `ChooseFolderActivity`, `SelectLocationActivity`, `PlayerFolderActivity`, `VideoPlayerActivity` and `WebsitePlayerFolderActivity`. It declares app-package `NotifyService` and `FCMService`; it also declares `com.liulishuo.filedownloader.services.FileDownloadService$SharedMainProcessService`, `...SeparateProcessService` and `DownloadTransferService`. `BasePlayerActivity` has Activity lifecycle overrides including `onCreate`, `onPause`, `onResume`, `onDestroy` and state save.
- **Inferences:** the sample exposes separate screens for downloads/history/bookmarks/Player and uses a third-party FileDownloader service family. Manifest presence alone does not establish who owns the transfer implementation or how a selected media source reaches Player.
- **Ownership limits:** `industries.deepthought.core.service.DownloadService` also appears in the manifest, but its owner/dependency provenance is **NOT VERIFIED** from the B0 evidence. Third-party SDK Activity entries are not app-owned product screens. The two manifest extraction views are alternate views of the same package, not independent corroboration.
- **Not verified:** full candidate aggregation/deduplication, user-selection state, queue persistence, transfer/retry/resume, background recovery, final-file validation, media-to-player handoff and offline-page capture.
- **RAIN comparison:** the approved RAIN plan assigns candidate aggregation/selection and transfer to Downloader, playback to Player and saved-page retention to Offline; Browser is not to own these.
- **Decision:** STUDY ONLY for app-surface inventory; REIMPLEMENT only according to RAIN's approved ownership. No decompiled code, asset, binary or dependency is approved for reuse.

**B0 conclusion with separated reference roles:** Firefox provides the Browser/Engine behavior and architecture reference. RAIN-Research provides the video-download application workflow reference, including its incidental WebView host context, media/download surfaces and Player screens. RAIN-Research does not serve as Browser architecture evidence, and neither archive proves a complete production media-download pipeline or a standalone rendering engine. The references inform B0 decomposition and the B1 study plan; they do not replace RAIN's approved architecture.

### 26.5 Current RAIN main baseline and prototype disposition

The RAIN source baseline audited is `e3d057628b55db1bf0999dc06eb07c578c803318`. Current `main` is `6f5c85e3d996c27ed30796a8a6925e4f15782562`; comparison reports two commits ahead, zero behind, with changes limited to `docs/RAIN_PROJECT/04_BROWSER.md` and `docs/RAIN_PROJECT/09_STATUS.md`. No source files changed after the audited source baseline.

- Repository: `phukthaisongp1-collab/Rain`; default branch: `main`.
- Application ID: `com.rain.browser`; versionName `0.1.9`; versionCode `10`.
- Gradle includes only `:app`; feature/core separation currently appears as packages in that Gradle module, not separate feature Gradle modules.
- `app/src/main/AndroidManifest.xml` declares `UpdateGateActivity` as launcher and `RendererService` with `isolatedProcess=true`; `MainActivity` is not exported.
- `MainActivity.kt` hosts `ModuleHomeScreen`/module entry points; it is not a Browser product screen.
- Current main contains the B4 Web Platform prototype, Renderer IPC/PFD and SINGTO/B5 prototypes, but no production Browser UI/navigation/network host, production INSEE JavaScript runtime or integrated Downloader/Player feature module.
- This is a prototype foundation, not a usable production browser. B5 CPU rasterization is not production SINGTO; native build, runtime, render/readback and combined readiness remain separate gates.

| Current source / area | B0 disposition | Boundary |
|---|---|---|
| `MainActivity.kt`, `core/home/*`, `core/module/*` | RESEARCH / VERIFY | Current module hub only; not Browser UI. Core is outside this Browser-only task and is not changed. |
| `engine/webplatform/B4WebPlatform.kt` | REUSE CANDIDATE | Existing RAIN-owned B4 prototype only, within its accepted support profile; not full Web Platform conformance. |
| `engine/renderer/RendererProtocol.kt`, `RendererService.kt`, `RasterFramePfdTransport.kt`, descriptor/session/supervisor classes | REUSE CANDIDATE | Existing Renderer IPC/PFD foundation; use only within existing contracts and acceptance limits. |
| `engine/renderer/singto/B5LayoutEngine.kt`, `B5PageRenderer.kt`, `CpuSoftwareRasterizer.kt`, `DisplayList.kt` | MODIFY / IMPROVE | Prototype/test path only; not Production SINGTO. Preserve the current performance gate. |
| `NativeSingtoRuntime.kt`, `NativeSingtoRasterizer.kt` | RESEARCH / VERIFY | Native path is not a production acceptance; release packaging remains disabled. |
| Production Browser UI/navigation/network/resource loader | NOT FOUND in current main | Plan in its proper later Phase; do not implement during B0. |
| Production INSEE JavaScript runtime | NOT FOUND in current main | INSEE license/provenance and runtime gates remain independent blockers. |
| Greenfield Downloader / Player / Offline feature modules | NOT FOUND in current main | Reference study only; preserve planned ownership boundaries. |
| Legacy Browser/Downloader/Player implementations | HISTORICAL / SUPERSEDED | Not the Greenfield implementation baseline. |

### 26.6 Branch, PR, CI and native-gate evidence

**Branch/PR audit:** at the B0 audit snapshot GitHub returned 146 branches; 22 Browser/Engine/INSEE/SINGTO-related branches were compared against the audited source baseline. All 22 compare results were `diverged`; they are mixed histories and are not merge recommendations. Open PR count at audit time was 0. No branch was merged, deleted, reset or force-updated, and no PR state was changed. Exact branch names and file-category counts are in `09_STATUS.md §40.3`.

**Exact CI evidence on source SHA `e3d0576...`:**

| Workflow / run | Job / result | Exact failing step or scope | Interpretation |
|---|---|---|---|
| Android Build `51522646746` | Job `159229981475` — FAILURE | `Run unit tests (maximum two retries)`; 159 tests completed, 2 failed: `retainsReliableMessageWhenSubscriberIsCancelledDuringDelivery` (`ModuleMessageBusTest.kt:74`) and `retainsReliableMessageWhenSubscriberThrowsDuringDelivery` (`ModuleMessageBusTest.kt:55`). Debug APK assembly/lint step passed; Emulator/instrumentation steps were skipped after unit-test failure. | Whole-app unit-test failure; not Browser product acceptance. Root cause not established by this B0 audit. |
| Renderer B3 IPC `51522646704` | Job `159229849425` — FAILURE | `Run Renderer protocol unit tests and assemble debug test target`; the same two `ModuleMessageBusTest` failures are reported in the test output. | Renderer workflow is blocked by unit-test stage; no instrumentation result from this run. Root cause not established here. |
| SINGTO CPU pixel/PFD `51522646736` | Job `159229892539` — SUCCESS | SINGTO native host tests, unit tests, ABI/dependency audit and PFD Android instrumentation steps passed. | SINGTO workflow scope only; not proof of production Browser or physical-device acceptance. |
| Android Signed Release Verification `51522646777` | Job `159229849477` — FAILURE | `Build signed release APK`; Gradle's `:app:testDebugUnitTest` reported the same two failing `ModuleMessageBusTest` cases. Signing-secret and keystore validation steps passed; signature/identity verification and release asset steps were skipped. | No signed APK verification completed and no release was published. This is recorded evidence only; no signing/keystore/release workflow change was made. |

The two failing tests are in `ModuleMessageBusTest` and are outside Browser implementation scope. Their root cause is **NOT VERIFIED** in this B0 task; this finding does not authorize or require a Core change. No test was skipped, removed or weakened by this audit.

Native readiness remains separated into (1) build/compile, (2) runtime initialization/lifecycle, (3) render/readback/PFD correctness and (4) combined host/device readiness. B6 remains ACTIVE / NOT ACCEPTED: the 1080p text-rendering P95 of 120.80 ms exceeds the unchanged 100 ms budget. N4 runtime, N6 render/readback and N9 combined/device acceptance remain separate gates under §§7–8 and B14. B0 does not waive, lower or resolve those gates.

### 26.7 B1 detailed plan — dual-reference study and evidence reconciliation

B1 was previously recorded as Owner-accepted on 2026-12-13 under its then-approved static-research scope. This plan preserves that historical acceptance and does not silently declare the new Reverse Engineering coverage reconciliation complete. It defines the evidence required for B1 follow-up under §25.

**Objective:** build a traceable dual-reference map sufficient to validate RAIN architecture and prepare any required B2 follow-up, without indiscriminate review of every decompiled class.

**Work packages**
1. **Archive identity and inventory:** retain names, package/version, byte sizes, entry counts, CRC and SHA-256; record duplicate extraction views, obfuscation and decompilation evidence limits.
2. **Coverage matrix:** map each archive only across its assigned responsibilities: Firefox across Browser UI/state, tabs/navigation/session, engine/Android boundary, networking/resource loading, HTML/DOM/CSS/JS visibility, storage/permissions/security and rendering; RAIN-Research across media observation, Downloader candidate/queue/transfer, Player/Offline, Android app integration, manifest/packaging and available tests/notices. Record incidental RAIN WebView/Browser host material separately and exclude it from Browser coverage.
3. **Targeted semantic tracing:** for each material architecture question, record exact path/class/method, observed state/data/control flow, lifecycle, error/recovery and security behavior. Mark inaccessible, obfuscated or native behavior NOT VERIFIED.
4. **RAIN comparison:** compare each finding with the current canonical RAIN specification and exact main source paths; classify STUDY ONLY, REIMPLEMENT, CANDIDATE FOR REVIEW or REJECTED.
5. **Source/license disposition:** maintain a separate candidate register. No source, generated code, assets, native binaries or dependency may be imported without pinned provenance, applicable license/notices, dependency/build closure, security/ABI review and separate Owner approval.
6. **B2 handoff:** use only validated B1 findings to confirm or amend existing B2 decisions through change control. Do not invent Core contracts or change Core from this Browser plan.

**Dependencies:** both supplied archives; canonical project documents; exact current RAIN source tree; existing B1 evidence in §14.

**Validation:** recompute archive SHA-256/CRC if bytes change; verify manifest/package/version; cross-check exact paths/classes; keep duplicate extraction views distinct; link findings to RAIN source/spec and acceptance criteria. Static decompilation is not runtime proof. Use lawful observable fixtures and RAIN tests only when later Phase requirements call for them.

**Risks/limits:** decompilation errors, obfuscated classes, duplicate extraction views, unavailable original source/build/test projects, native engine internals hidden in binaries and incomplete license/dependency closure. Record NOT FOUND / NOT VERIFIED rather than infer.

**B1 outputs:** dual-archive inventory and coverage matrix; traceable findings with facts separated from inference; unknown/risk register; reuse disposition; current RAIN comparison; B2 handoff and explicit evidence limits. No source import or architecture change is approved by this plan.

### 26.8 B0 exit-criteria check against `10_QUALITY.md §3A` and §25.3

| B0 acceptance item | Result | Evidence |
|---|---|---|
| Repository identity, default branch, current main SHA, app ID/version | PASS | §26.5; source baseline and current docs-only head both identified |
| Gradle/module baseline and legacy-vs-Greenfield distinction | PASS | §26.5; `:app` only and production Browser gaps recorded |
| Relevant branch inventory and comparison; prohibit blind merge | PASS | §26.6 and `09_STATUS.md §40.3` |
| Open PR inspection and preservation | PASS | §26.6 and `09_STATUS.md §40.4`; 0 open PRs at audit time |
| Current CI evidence and exact scope; no product-acceptance overclaim | PASS | §26.6; exact run/job/step and failed test names recorded; root cause remains NOT VERIFIED |
| Prototype and source dispositions | PASS | §26.5 |
| Native build/runtime/render-readback/combined gates separated | PASS | §26.6 |
| Both archive identities, sizes, entry counts, CRC and SHA-256 | PASS | §26.2 |
| B0 Firefox product/lifecycle decomposition and explicit limits | PASS | §26.3 |
| B0 RAIN-Research app/Browser/Download/Player inventory and explicit ownership unknowns | PASS | §26.4 |
| B1 dual-reference plan, coverage, risks, reuse disposition and evidence method | PASS | §26.7 |
| Unresolved items and prior B1 acceptance status explicit | PASS | §§26.2–26.7 |

**B0 REVERSE ENGINEERING REASSESSMENT PASS / CLOSED.** This is a B0 product-direction and baseline acceptance only. It does not mean B1's full coverage matrix is complete, the Browser is production-ready, CI is green, B6 is accepted, or any physical-device gate has passed. No application source, tests, Gradle, manifest, Core, dependencies, native toolchain, CI workflow, signing, keystore, updater, APK or release file was changed. No PR/branch action was taken.


## 27. B1 Reverse Engineering dual-reference coverage reconciliation (2026-12-24)

**Status: B1 REVERSE ENGINEERING STATIC STUDY — PASS / CLOSED.** This section supplements, and does not erase, the historical B1 static-research acceptance in §14 (2026-12-13). The new §25 method is now applied across the complete required B1 coverage matrix. “PASS / CLOSED” means the two supplied archives were inventoried and the available static evidence was traced, compared and dispositioned. It does **not** mean native engine internals were recovered, the sample apps were runtime-tested, source provenance is cleared for reuse, or RAIN Browser features are implemented.

### 27.1 Scope, evidence inputs and reproducibility

**RAIN source snapshot:** repository `phukthaisongp1-collab/Rain`, branch `main`, HEAD `cfae01085fe933e93b6f375f62f78a35360a720e`. The source code baseline remains `e3d057628b55db1bf0999dc06eb07c578c803318`; the intervening commits are documentation-only. No RAIN application source was changed during B1 research.

**Reference archive identity:** the exact Library originals were materialized read-only to the research workspace. ZIP CRC verification and SHA-256 were recomputed.

| Archive | Package / version | ZIP size / entries | Decompiled Java inventory | CRC | Archive SHA-256 |
|---|---|---:|---:|---|---|
| `Firefox-Research-Full.zip` | `org.mozilla.firefox` 161.0.1 / versionCode 2016199487 | 179,759,155 bytes / 30,447 | 24,268 Java files | PASS | `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1` |
| `RAIN-Research-Full.zip` | `videoplayer.videodownloader.downloader` 2.0.1 / versionCode 101 | 113,644,054 bytes / 69,944 | 30,639 Java files in each of two extraction views; 74 app-package Java files | PASS | `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0` |

RAIN's `Decompiled/sources/` and `Browser-Report/sources/` are alternate/duplicate extraction views of the same application package. They are not independent source corroboration. The 74 app-package Java files are the app-owned inventory reported by `Research-Reports/README.md`; the remaining decompiled files include Android, Google, advertising, media and other SDK/library packages.

**Nested APK inventory:** the ZIPs contain the actual base and split APKs. The native libraries were therefore inspected from the nested APKs, not inferred from the decompiled Java tree.

| Archive / APK | APK SHA-256 | DEX | ARM64 native libraries |
|---|---|---:|---:|
| Firefox `APK/base.apk` | `17f942d036e7f71a4c5c8275ff1994bdfa83600576a6df371c6d194b901f9aff` | 3 | 0 |
| Firefox `APK/split_config.arm64_v8a.apk` | `cd22a60bc428678e7e18bac214bc831d4d200d083fa9722e5a485d45d5ab7b07` | 0 | 20 |
| Firefox `APK/split_config.xxhdpi.apk` | `0d2cf4e10c7980a003a2d9f68215528e188f310f0ec7b05a1eb8b00070e51490` | 0 | 0 |
| RAIN `base.apk` | `7e2650c0850f2e0d754ade4e376cd89eecb1433e20d42ff2ab22fa7a8457b1aa` | 4 | 0 |
| RAIN `split_config.arm64_v8a.apk` | `71863c4f770e5662c7b6ae4bb49a4c734740726c63a4836fcc2d845c81457d11` | 0 | 24 |
| RAIN `split_config.xxhdpi.apk` | `81a25f7b5d562e742d4b84bbb8a3d713c8f5993fa29a75f4a1b2aa05f636286e` | 0 | 0 |

**Manifest/package inventory**
- Firefox manifest: 23 Activity declarations, 26 Activity aliases, 110 Service declarations, 19 Receiver declarations and 10 Provider declarations. Components span `org.mozilla.fenix`, `mozilla.components`, `org.mozilla.gecko` and SDK packages; the manifest is not a list of app-owned classes only. The Service declarations include `org.mozilla.fenix.downloads.DownloadService`, `org.mozilla.fenix.media.MediaSessionService`, Gecko media/crash services and many process-specific `GeckoChildProcessServices.*` entries with named Android processes.- RAIN manifest: 113 Activity declarations, of which 38 use the app package prefix; 20 Service declarations, of which 2 use the app package prefix. App Activities include Browser, download/history/bookmark and Player screens. App-package Services are `NotifyService` and `FCMService`. The manifest also declares third-party FileDownloader services (`com.liulishuo.filedownloader.services.*`) and `industries.deepthought.core.service.DownloadService`; the latter's vendor/dependency provenance is **NOT VERIFIED** from the archive.
- RAIN's ARM64 split includes Flutter, FFmpeg/codec, player and decoder libraries. Their presence is not evidence of a RAIN-owned Browser rendering engine.

**Research artifacts and integrity limits**
- Firefox archive includes `Class-Inventory.txt`, `Mozilla-Class-Inventory.txt`, `Mozilla-Package-Inventory.txt`, `RAIN-Relevant-Class-Inventory.txt`, `RAIN-Feature-Class-Inventory.txt`, APK metadata/permission/content inventories and `Resource-Inventory.txt`.
- RAIN archive includes `Class-Inventory.txt`, `Core-Class-List.txt`, `Media-Class-Candidates.txt`, `BrowserActivity-Report.txt`, `ThemableBrowserActivity-Report.txt`, `Research-Reports/Media-References.txt` and `Research-Reports/Resource-Inventory.txt`. Its report README records 74 app Java files, 94 media-reference matches and 2,224 resource files.
- Neither archive contains the original source repository, Gradle build project, full dependency lock/build closure or complete application test suite. No test source directory or app-owned test suite was found in either extracted source inventory. This means tests are **NOT AVAILABLE IN THESE ARCHIVES**, not that the original projects had no tests.- Firefox's earlier “358 JADX errors” figure remains **REPORTED / NOT INDEPENDENTLY VERIFIED** because the corresponding JADX log was not found in the supplied ZIP.
- Firefox contains third-party license metadata, `third_party_licenses` resources and individual `META-INF/*/LICENSE.txt` files. RAIN contains a smaller set of third-party license/notice files (including AndroidX and a Fyber third-party notice). Neither archive provides sufficient complete source/build provenance to approve importing app code or native libraries.

### 27.2 Required B1 coverage matrix

Legend: **STATIC TRACED** = exact archive paths/classes were inspected; **PARTIAL / NATIVE LIMIT** = wrapper or binary metadata is visible but internal behavior is not reconstructable from this APK; **NOT VERIFIED** = no adequate evidence in the archive or runtime evidence is absent. The matrix is a coverage record, not a claim that the reference implementation is fully understood.

| Required area | Firefox Browser reference evidence/status | RAIN-Research video-download evidence/status | RAIN design consequence |
|---|---|---|---|
| Browser UI / app host | `org/mozilla/fenix/HomeActivity.java`, `browser/BrowserFragment.java`, `browser/toolbar/BrowserToolbar.java`; **STATIC TRACED — PRIMARY BROWSER REFERENCE** | **NOT A BROWSER REFERENCE.** `BrowserActivity`/WebView classes are incidental app-shell context only; excluded from Browser architecture comparison. | Use Firefox for Browser behavior/architecture study; implement RAIN-owned host/UI without importing Firefox/Fenix UI or branding. |
| Browser state / tabs | `BrowserStore.java`, `BrowserState.java`, `TabSessionState.java`, reducers and tab actions; **STATIC TRACED — PRIMARY BROWSER REFERENCE** | WebView/tab classes exist but are incidental to the downloader app; **NOT USED AS BROWSER DESIGN EVIDENCE** | Keep tab/session state Browser-owned; use Firefox study plus RAIN's approved contracts/specs, not RAIN-Research tab implementation. |
| Session persistence | `SessionStorage.java`, `FileEngineSessionStateStorage.java`, `AutoSave.java`, `BrowserStateReader/Writer.java`; **STATIC TRACED** | Persistent browser-session model is outside the archive's assigned video-download study scope; **NOT ASSESSED** | Define RAIN's explicit regular/private session persistence and restore rules independently. |
| Engine adapter / runtime | `GeckoEngine.java`, `GeckoEngineSession.java`, `GeckoRuntime.java`, `GeckoSession.java`; **STATIC TRACED at Java adapter/API layer** | WebView implementation is incidental host context; **NOT A RAIN ENGINE REFERENCE** | Study Firefox's exposed adapter boundary; RAIN's final Engine remains independently owned. |
| Process / IPC | Firefox manifest Gecko child-process Services and process names; `GeckoRuntime` / `GeckoSession` lifecycle APIs; **PARTIAL / NATIVE LIMIT** | WebView renderer callback is incidental app-host context; Android WebView internals are platform-owned; **NOT USED AS BROWSER IPC EVIDENCE** | Keep RAIN's explicit Host/Renderer/Engine ownership; do not equate WebView callbacks with RAIN IPC. |
| Networking / navigation | `RequestInterceptor.java`, `GeckoEngineSession.java` navigation delegates, `GeckoWebExecutor.java`; **STATIC TRACED at adapter layer** | WebView callbacks exist but are not the assigned Browser reference; **NOT USED AS BROWSER NETWORKING EVIDENCE** | Browser Host retains network authority; use Firefox Browser study and RAIN's own security rules. |
| HTML / DOM / CSS / layout | Native engine payload is in `libxul.so` and associated native libraries; Java wrapper does not expose full parser/DOM/CSS implementation; **PARTIAL / NATIVE LIMIT** | WebView delegates web platform implementation to Android System WebView; **NOT RAIN-owned engine internals; INCIDENTAL ONLY** | No engine internals can be reconstructed from either decompiled Java view; use RAIN's declared B4/B5 support profile and independent tests. |
| JavaScript / Web APIs | GeckoView Java APIs and native `libxul.so` visible; SpiderMonkey internals and full Web API implementation are not present as source; **PARTIAL / NATIVE LIMIT** | WebView settings/bridges are incidental; JavaScript implementation is platform-owned; **NOT A RAIN JS ENGINE REFERENCE** | No claim of JS/Web API parity; no global bridge pattern copied into RAIN. |
| Rendering / compositor | `GeckoDisplay.java`, `GeckoSession.java` compositor/surface APIs and ARM64 `libxul.so`, `libEGL_angle.so`, `libGLESv2_angle.so`; **PARTIAL / NATIVE LIMIT** | WebView surface and Flutter/FFmpeg/player libraries are incidental to the downloader app; **NOT BROWSER RENDERER EVIDENCE** | RAIN SINGTO remains independent; Firefox informs Browser study only at exposed API/boundary level; binary reuse is rejected. |
| Storage / site permissions | `SessionStorage.java`, `FileEngineSessionStateStorage.java`, `GeckoSitePermissionsStorage.java`, `GeckoRuntime.getStorageController()`; **STATIC TRACED at integration layer** | WebView storage settings, MMKV/SQLite/FileDownloader references and file screens; full data schema/recovery **PARTIAL** | Define RAIN storage/privacy lifecycle separately; do not copy legacy storage or cookie behavior. |
| Security / origin / credentials | Gecko permission delegates, tracking-protection state and site-permission storage visible; full native enforcement not source-verifiable; **PARTIAL** | `ug3.java`, `k70.java`, `c69.java`, `ht6.java` show request headers/Cookie entering candidate and request paths; **STATIC TRACED** | Reject raw Cookie/header propagation. No secrets in Core events, logs or Downloader payloads. |
| Media observation / playback | `GeckoMediaSessionDelegate.java`, `MediaSessionFeature.java`, `GeckoMediaDelegate.java`; playback/session and recording permission only; general resource extraction **NOT VERIFIED** | `ug3.java`, `k70.java`, `kg3.java`, `ht6.java`, `c69.java`; candidate discovery and metadata path **STATIC TRACED** | Separate playback control from media resource observation; Browser only observes/provides safe provenance. |
| Candidate selection | No evidence in Firefox archive of RAIN's exact candidate-panel workflow; **NOT VERIFIED / NOT APPLICABLE** | Browser download FAB/drawer and candidate event paths in `BrowserActivity.java`; **STATIC TRACED**, complete UI state machine not runtime-verified | Preserve explicit user review/confirmation; no enqueue merely because a candidate is detected. |
| Download queue / transfer | `DownloadsFeature.java`, `DownloadMiddleware.java`, `DownloadState.java`, `DownloadEntity.java`, `FetchDownloadManager.java`, `AbstractFetchDownloadService.java`; **STATIC TRACED** | `p64.java`, `el1.java`, `lk1.java`, FileDownloader model/service classes; **STATIC TRACED**, third-party ownership boundary identified | Downloader owns queue/transfer. Study state transitions, validators and recovery; do not import the sample's implementation. |
| Background work / service recovery | Firefox DownloadService, MediaSessionService and process-specific services in manifest; service methods visible; complete OS-level runtime behavior **NOT VERIFIED** | FileDownloader services and WorkManager/SDK declarations; app's two own services are Notify/FCM; full restart/reboot behavior **NOT VERIFIED** | RAIN needs independent process-death, foreground-service, cancellation and recovery tests. |
| Player / Offline | Firefox media-session playback control visible; offline web-page capture **NOT VERIFIED** | `BasePlayerActivity.java`, `AcePlayerActivity.java`, `VideoPlayerActivity.java`, `XVideoView` references and FFmpeg libraries; Offline web-page capture **NOT VERIFIED** | Player and Offline remain separate RAIN owners; FFmpeg/player native libraries are not approved for reuse. |
| Android packaging / native | Manifest, base APK, ARM64 and density splits, 3 DEX files, 20 ARM64 libraries; **STATIC INVENTORY VERIFIED** | Manifest, base APK, ARM64 and density splits, 4 DEX files, 24 ARM64 libraries; **STATIC INVENTORY VERIFIED** | Use as packaging inventory only; no native binary/dependency import. |
| Accessibility / tests / notices | GeckoSession accessibility API and third-party notices visible; no test sources; full Mozilla source license/provenance not included; **PARTIAL** | Android accessibility/UI components and partial SDK notices; no test sources or app-level source license/build closure; **PARTIAL** | RAIN accessibility and test acceptance must be RAIN-owned; no license approval inferred from bundled notices. |

### 27.3 Traceable Firefox findings

**FX-B1-01 — Browser state and tab ownership**
- **Archive:** Firefox-Research-Full.zip; `org.mozilla.firefox` 161.0.1; SHA-256 in §27.1.
- **Paths:** `Decompiled/sources/mozilla/components/browser/state/store/BrowserStore.java`, `.../state/state/BrowserState.java`, `.../state/state/TabSessionState.java`, `.../state/reducer/BrowserStateReducer.java`, `.../browser/toolbar/BrowserToolbar.java`.
- **Observed facts:** `BrowserStore` extends the shared Store abstraction for `BrowserState` and `BrowserAction`; `TabSessionState` contains tab identity/content/engine/media/tracking-protection/translation state; reducers map actions to immutable state updates. Toolbar exposes display/edit state and navigation-related callbacks.
- **Inference:** the reference separates UI presentation, tab/session data and state transitions rather than making the Activity the state owner.
- **Lifecycle / errors / security:** state and reducer shape are visible; complete concurrency, persistence transaction and native session recovery are not proven by these classes alone.
- **RAIN comparison:** current RAIN `MainActivity.kt` is a module-home host, not Browser state. RAIN has not yet shipped a production Browser tab/session store.
- **Decision:** STUDY ONLY / REIMPLEMENT the ownership separation using RAIN-owned state and tests. Do not copy decompiled reducer code.

**FX-B1-02 — Engine adapter, navigation and error surface**
- **Paths:** `.../browser/engine/gecko/GeckoEngine.java`, `.../browser/engine/gecko/GeckoEngineSession.java`, `.../concept/engine/request/RequestInterceptor.java`, `.../org/mozilla/geckoview/GeckoRuntime.java`, `.../org/mozilla/geckoview/GeckoSession.java`.
- **Observed facts:** `GeckoEngine.createSession` asserts UI-thread use; `GeckoEngineSession` installs navigation/content/permission delegates. The navigation delegate handles `onLoadRequest`, `onLocationChange` and `onLoadError`; content delegate handles `onCrash`; permission delegate handles content and media permission requests. Session exposes load/stop/close operations. `GeckoRuntime` exposes initialization, lifecycle and shutdown APIs.
- **Inference:** Fenix's Java layer is an adapter between browser concepts and a separately implemented Gecko runtime/session.
- **Lifecycle / error / security:** crash and load-error callbacks are visible, but native restart policy and full process recovery are not reconstructable from the Java APK output. Interception decisions are delegated through an explicit request-interceptor interface.
- **RAIN comparison:** RAIN currently has an isolated Renderer service and IPC protocol, but no production Browser Host/network stack or production INSEE runtime on `main`.
- **Decision:** STUDY ONLY for adapter and callback boundaries; REIMPLEMENT within RAIN's approved Host/Renderer/INSEE/SINGTO boundaries. No GeckoView or Gecko binary adoption.

**FX-B1-03 — Process and native engine boundary**
- **Paths:** `Decompiled/resources/AndroidManifest.xml`, nested `APK/split_config.arm64_v8a.apk`, `org/mozilla/geckoview/GeckoRuntime.java`, `GeckoSession.java`.
- **Observed facts:** manifest declares multiple process-specific Gecko child services (tab, isolated tab, GPU, RDD, utility and plugin-related processes). ARM64 split contains 20 native libraries including `libxul.so` (154,849,240 bytes), `libmozglue.so`, `libmegazord.so`, `libplugin-container.so`, `libnss3.so`, `libgkcodecs.so`, ANGLE and media codec libraries. ELF inspection confirms AArch64 shared objects and dynamic dependencies.
- **Inference:** the Java APK layer is only a small host/adapter surface over a large native runtime and multi-process service topology.
- **Evidence limits:** binary metadata and exported symbols do not reconstruct Gecko's internal IPC protocol, HTML/DOM/CSS parser, SpiderMonkey execution, network stack, compositor algorithms or crash-recovery guarantees.
- **RAIN comparison:** RAIN's `RendererService` is an explicit isolated process, but it is not equivalent to Firefox's multiple Gecko process classes.
- **Decision:** STUDY ONLY for process decomposition; REJECTED for importing `libxul`, Gecko process services, or other Firefox binaries.

**FX-B1-04 — Session persistence and site permissions**
- **Paths:** `.../browser/session/storage/SessionStorage.java`, `FileEngineSessionStateStorage.java`, `AutoSave.java`, `BrowserStateReader.java`, `BrowserStateWriter.java`, `.../browser/engine/gecko/permission/GeckoSitePermissionsStorage.java`.
- **Observed facts:** session storage serializes browser state and delegates engine-session state storage; autosave has a synchronized save-job path; site permission storage supports find/save/update/remove and temporary permission operations.
- **Inference:** browser session restore and site permission persistence are separate concerns, not a single Activity bundle.
- **Limits:** full serialization compatibility, corruption recovery and database/native storage internals are not fully established from this decompiled view.
- **RAIN comparison:** no production Browser session or permission store is present on current `main`.
- **Decision:** STUDY ONLY / REIMPLEMENT with explicit regular/private profile rules and corruption/recovery tests.

**FX-B1-05 — Download lifecycle and resumability**
- **Paths:** `.../feature/downloads/DownloadsFeature.java`, `DownloadMiddleware.java`, `manager/FetchDownloadManager.java`, `AbstractFetchDownloadService.java`, `.../feature/downloads/db/DownloadEntity.java`, `.../browser/state/state/content/DownloadState.java`.
- **Observed facts:** the feature starts/stops its integration and handles permission results; middleware restores/saves/updates/removes download state; manager registers for `ACTION_DOWNLOAD_COMPLETE`; service owns start-command handling, per-job work, cancellation and verification. Service defines `ResumeResponseAction.CONTINUE`, `RESTART_FROM_BEGINNING` and `FAIL`, and its response logic references HTTP Range, Content-Range and ETag.
- **Inference:** the reference distinguishes UI/state middleware, manager and transfer service, with explicit resume-response outcomes.
- **Limits:** no original tests or runtime traces in the archive; the decompiled method contains JADX control-flow warnings, so exact edge-case semantics require original source/tests for full confirmation.
- **RAIN comparison:** RAIN-Research delegates transfer to FileDownloader; RAIN's new Downloader is not yet implemented on current `main`.
- **Decision:** STUDY ONLY / ADAPT AS DESIGN for state separation, validators and resume outcomes; independently implement and test RAIN's own transfer engine.

**FX-B1-06 — Media session versus resource extraction**
- **Paths:** `.../browser/engine/gecko/mediasession/GeckoMediaSessionDelegate.java`, `.../feature/media/MediaSessionFeature.java`, `.../browser/engine/gecko/media/GeckoMediaDelegate.java`.
- **Observed facts:** delegate methods include activation/deactivation, metadata, play/pause/stop, position state and fullscreen; recording status is handled separately by GeckoMediaDelegate.
- **Inference:** media-session control and recording permission are distinct browser integrations.
- **Limits:** these APIs do not prove general discovery/extraction of arbitrary media URLs or downloadable stream manifests.
- **RAIN comparison:** RAIN's Browser resource-observation workflow must remain distinct from Player playback control.
- **Decision:** STUDY ONLY; do not treat media-session callbacks as media extraction.

**FX-B1-07 — Networking, Web APIs, rendering and accessibility visibility**
- **Paths:** `.../concept/engine/request/RequestInterceptor.java`, `.../org/mozilla/geckoview/GeckoWebExecutor.java`, `GeckoDisplay.java`, `GeckoSession.java`, ARM64 `libxul.so` and ANGLE libraries.
- **Observed facts:** Java exposes request-interceptor and web-executor entry points, session navigation/permission delegates, display surface lifecycle and capture APIs, and accessibility accessors.
- **Inference:** networking, Web API execution and rendering are bridged through Java APIs to native Gecko code.
- **Limits:** the archive does not contain Gecko source, WebIDL implementation, full DOM/CSS/layout code, JS engine source, compositor source or original tests. Native binaries alone do not establish conformance.
- **RAIN comparison:** RAIN's B4/B5 profile is a limited independent implementation; no parity claim is supported by this reference APK.
- **Decision:** STUDY ONLY for exposed contracts; mark hidden internals NOT VERIFIED. No native backend selection or source reuse is authorized.

### 27.4 Traceable RAIN-Research video-download findings

**Scope note:** This archive is the video-download application reference. The WebView/BrowserActivity observations in RN-B1-01 and RN-B1-02 below are retained as incidental context for understanding how the downloader app observes page resources and exposes download actions. They are not authoritative Browser/Engine findings and must not be used to design or validate RAIN Browser; use Firefox findings in §27.3 for Browser study.

**RN-B1-01 — Incidental WebView host context, configuration and JavaScript bridge surface**
- **Archive:** RAIN-Research-Full.zip; `videoplayer.videodownloader.downloader` 2.0.1; SHA-256 in §27.1.
- **Paths:** `Decompiled/sources/defpackage/te5.java`, `qg3.java`, `Browser-Report/sources/videoplayer/videodownloader/downloader/activity/BrowserActivity.java`.
- **Observed facts:** `te5` extends Android `WebView`; `qg3` constructs a tab view and attaches WebChromeClient, WebViewClient and DownloadListener. Main Browser settings enable JavaScript, DOM storage and database storage; set mixed-content mode to compatibility mode; allow content access while disabling file access; accept third-party cookies; and add three JavaScript interfaces. `BrowserActivity` owns the Activity lifecycle and tab host.
- **Inference:** this sample is an application built around Android WebView, not an independently implemented browser engine.
- **Lifecycle / security:** the configuration and global bridges expose a broad legacy trust surface. Static inspection does not prove every bridge method's reachable origin or exploitability, but it is not a safe baseline for RAIN.
- **RAIN comparison:** RAIN's B4 primitives and SINGTO prototype are RAIN-owned and should not inherit WebView as the final engine.
- **Decision:** STUDY ONLY for Android host integration; REJECTED for its WebView configuration and global bridge model.

**RN-B1-02 — Incidental WebView tab/navigation callbacks and renderer-failure context**
- **Paths:** `Decompiled/sources/defpackage/y70.java`, `qg3.java`, `ug3.java`; `Browser-Report/sources/.../BrowserActivity.java`.
- **Observed facts:** `y70` maintains a tab collection and bounded WebView pool; its eviction path selects the oldest `qg3.K` timestamp, removes the tab and calls stop/pause/clear-history/remove-views/destroy on its WebView. `ug3` contains page-start/page-finish, navigation override, request interception, resource, load-error, HTTP-error and render-process-gone callbacks. `onRenderProcessGone` may report the event and return handled depending on a setting.
- **Inference:** the sample's tabs are app-managed wrappers around WebView instances with an LRU-like eviction strategy.
- **Limits:** `ug3.q` has a 530-instruction method body that JADX did not decompile; exact navigation-policy behavior is **NOT VERIFIED**. A handled renderer-gone callback does not prove the affected tab is correctly recreated or restored.
- **RAIN comparison:** RAIN has Renderer IPC generation/session guards and PFD transport; these are different from WebView's internal renderer process.
- **Decision:** STUDY ONLY for tab lifecycle/eviction concepts; REIMPLEMENT under RAIN's own session and renderer contracts.

**RN-B1-03 — Resource observation and candidate metadata**
- **Paths:** `Decompiled/sources/defpackage/ug3.java`, `k70.java`, `kg3.java`, `ht6.java`, `c69.java`, `i70.java`, `j93.java`.
- **Observed facts:** WebViewClient callbacks inspect resource URLs and playlist-like response text; ServiceWorkerClient also observes requests; DownloadListener receives URL/user-agent/content-disposition/MIME/length. Candidate records are represented by `ht6`; call sites populate resource/page metadata, type/quality/size and timestamp-like fields. `c69` groups candidate lists by a page-associated key and compares source identifiers when updating existing candidates. Candidate registration is routed to BrowserActivity/UI event paths.
- **Inferences:** detection combines WebView resource callbacks, service-worker requests, direct download callbacks and site-specific parser/bridge paths. The candidate manager is grouped by page context, but the full deduplication policy cannot be reduced to a single exact rule from the obfuscated class.
- **Security:** `CookieManager.getCookie()` values are assigned into candidate records in observed paths; ServiceWorkerClient passes request-header values into candidate update code. These are direct observations, not an approved data model.
- **Limits:** obfuscated identifiers, string decoding and missing method bodies limit semantic certainty. Runtime false-positive/false-negative rates and cross-origin/stale-candidate behavior are **NOT VERIFIED**.
- **RAIN comparison:** the approved RAIN model binds candidates to origin/tab/page/session and forbids Cookie/Authorization/Token/Referer in Core.
- **Decision:** STUDY ONLY for detection stages and candidate lifecycle; REIMPLEMENT with strict provenance, secret isolation, stale invalidation and explicit user selection. Reject cookie/header propagation.

**RN-B1-04 — WebView request interception and ServiceWorker path**
- **Paths:** `Decompiled/sources/defpackage/ug3.java` (`shouldInterceptRequest`, `shouldOverrideUrlLoading`, `onReceivedError`, `onReceivedHttpError`, `onRenderProcessGone`), `k70.java` (`ServiceWorkerClient.shouldInterceptRequest`).
- **Observed facts:** `ug3.shouldInterceptRequest` inspects WebResourceRequest headers and, for a matching path, copies non-empty headers into a request builder, executes a custom client request and wraps the response body/headers in `WebResourceResponse`. `k70` inspects service-worker request URLs and passes selected request headers to UI-side candidate update callbacks. Some error callbacks and HTTP-auth handling exist.
- **Inference:** the sample combines WebView callbacks with a second request client for selected resources and service-worker observations.
- **Security:** forwarding request headers into custom fetch/candidate paths can carry cookies or authorization-like values. RAIN must not copy this pattern across Core or Downloader boundaries.
- **Limits:** obfuscated header names and missing code prevent a complete per-header/redirect/origin policy reconstruction. The full security policy is **NOT VERIFIED**.
- **Decision:** REJECTED as a security architecture; STUDY ONLY for callback coverage. RAIN network authority remains Browser-owned.

**RN-B1-05 — Candidate grouping, user selection and Download entry point**
- **Paths:** `c69.java` methods `d`, `A`, `B`, `D`; `BrowserActivity.java` download FAB/drawer and candidate event handlers; `ht6.java`.
- **Observed facts:** `c69.d` maintains a map of candidate lists keyed by the candidate's page-associated field and compares candidate source identifiers; `c69.A` creates a download candidate from a WebView DownloadListener callback and reads the Cookie for the source URL. BrowserActivity has download FAB/count UI and manual/automatic drawer layouts, and receives candidate events.
- **Inference:** the sample has a distinct candidate review/download UI rather than treating every resource observation as a transfer task.
- **Limits:** complete selection state transitions, whether every path requires confirmation, and no-enqueue-before-confirmation are not proven by static code alone. The previous B1 note that the panel is not automatically opened on every candidate remains a static observation, not runtime acceptance.
- **RAIN comparison:** RAIN requires explicit user action and confirmation before enqueue; candidate detection must not create Downloader tasks.
- **Decision:** STUDY ONLY; independently implement and test the explicit confirmation boundary.

**RN-B1-06 — Download queue, transfer, validators and background services**
- **Paths:** `Decompiled/sources/defpackage/p64.java`, `el1.java`, `lk1.java`; SDK classes under `com/liulishuo/filedownloader/`; manifest Service declarations.
- **Observed facts:** `el1` holds task identity, file name/path, headers and task/status references; it uses `FileDownloadHeader`. `p64` coordinates task operations. `lk1` is a connection/transfer worker with range-block handling, ETag comparisons, HTTP 416 recovery branches, progress callbacks and retry counters. Manifest declares FileDownloader shared/separate-process and transfer services.
- **Inference:** the sample relies substantially on the third-party FileDownloader implementation for transfer execution and task state rather than providing a fully app-owned network engine.
- **Limits:** app-level queue database schema, atomic file publication, process-death/reboot recovery, retry guarantees and complete pause/resume/cancel state machine are not fully proven. No tests are supplied.
- **RAIN comparison:** RAIN Downloader must own its queue and transfer logic behind Browser's authorized-source boundary; no task may be enqueued before confirmation.
- **Decision:** STUDY ONLY / ADAPT AS DESIGN for HTTP range/validator and task lifecycle questions; reject importing FileDownloader code or binaries.

**RN-B1-07 — Player, codecs and Offline**
- **Paths:** `Browser-Report/sources/.../activity/BasePlayerActivity.java`, `AcePlayerActivity.java`, `twelve/activity/VideoPlayerActivity.java`; nested ARM64 split libraries.
- **Observed facts:** app Player Activities use a shared base and an `XVideoView`/player integration. ARM64 libraries include `libavcodec.so`, `libavformat.so`, `libavutil.so`, `libavfilter.so`, `libswscale.so`, `libswresample.so`, `libffmpegkit.so` and `libfanplayer.so`. `libfanplayer.so` depends on FFmpeg libraries and exposes native player/audio-related symbols.
- **Inference:** the sample includes a substantial native media playback stack, separate from its WebView Browser.
- **Limits:** the archive does not establish a complete app-owned HLS segment downloader or a verified offline webpage capture/save/restore path. Licensing/build configuration for all FFmpeg/player binaries is not closed.
- **RAIN comparison:** RAIN Player and Offline remain separate modules; Browser/Downloader must hand off validated opaque assets.
- **Decision:** STUDY ONLY for ownership/handoff concepts; REJECTED for importing Player/FFmpeg binaries or code.

### 27.5 Current RAIN implementation comparison

The comparison below is against current `main` HEAD `cfae01085fe933e93b6f375f62f78a35360a720e`. Blob SHAs identify the exact source files inspected.

| RAIN path | Blob SHA | Observed current role | B1 disposition |
|---|---|---|---|
| `app/src/main/AndroidManifest.xml` | `0001c38c90e24111bff1fe5d63d3758bd3181109` | Launcher is `UpdateGateActivity`; declares non-exported isolated `RendererService` in `:renderer`; `MainActivity` is non-exported. No production Browser Activity or Downloader Service is declared. | Current host/Renderer baseline; not production Browser. |
| `settings.gradle.kts` | `3402255fa11f03a95bbf9ca0e26d85ffcd294312` | Only `:app` is included. | Feature boundaries remain package-level in this snapshot; no Gradle module split is inferred. |
| `app/src/main/java/com/rain/browser/MainActivity.kt` | `cf6db67959ca5e9fb7280be29799d8ef9e9da593` | Compose module-home and module entry-point host. | Not a Browser product host. |
| `app/src/main/java/com/rain/browser/engine/webplatform/B4WebPlatform.kt` | `63b46e963018e4de89ef9aa49a88aa2c4157b967` | Bounded HTML tokenizer/Web Platform primitives; file explicitly separates these primitives from layout and I/O. | RAIN-owned prototype; limited profile, not full HTML/DOM/Web APIs. |
| `app/src/main/java/com/rain/browser/engine/renderer/RendererProtocol.kt` | `c372ab230525e4c8d4d046d2a6050166617e7714` | Versioned Renderer message types, bounded envelope validation and protocol errors. | RAIN-owned Renderer contract; retain existing acceptance. |
| `app/src/main/java/com/rain/browser/engine/renderer/RendererService.kt` | `f1a025bc4280c326fbdac98152938e4c6b644530` | Isolated Renderer endpoint, bounded control plane and out-of-band PFD pixel transport. | RAIN-owned Renderer prototype; not Browser network authority. |
| `app/src/main/java/com/rain/browser/engine/renderer/singto/B5LayoutEngine.kt` | `b440d3a04479baba171e93927b58cfe451a24e4e` | B5 layout over RAIN DOM/CSS primitives and viewport constraints. | Prototype; not production SINGTO. |
| `app/src/main/java/com/rain/browser/engine/renderer/singto/B5PageRenderer.kt` | `02c0f0f8d7b7d7a71291b8f53e146118fdae7343` | CPU frame generation, rasterizer and bounded text overlay. | Prototype; not production SINGTO. |

**Current implementation gaps confirmed by this comparison**
- No production Browser Host, navigation controller, origin policy, HTTP/network stack or Browser tab/session store is present in the inspected current-main baseline.
- No production INSEE JavaScript runtime is established by the inspected current-main baseline.
- B4/B5 are bounded prototypes; the Firefox native platform and the RAIN sample's Android WebView are not substitutes for RAIN's own engine.
- No Greenfield Downloader, Player or Offline feature Gradle modules are present in `settings.gradle.kts`; this is consistent with the current package-level module strategy.
- B1 has not changed Core, feature contracts, dependencies, source, tests or build configuration.

### 27.6 Source, license, security and reuse disposition

| Candidate/reference | Provenance and license evidence | Disposition |
|---|---|---|
| Firefox/Fenix Java and Kotlin decompilation | APK-derived; original Mozilla source revision/build graph not included in archive; partial third-party notices only | STUDY ONLY; no source import |
| Firefox native Gecko libraries (`libxul`, `libmozglue`, `libmegazord`, ANGLE, NSS, codecs) | ARM64 binaries inventoried; complete source/build/license closure not established by this archive | REJECTED for import under current direction |
| RAIN sample app Java/decompiled classes | APK-derived, obfuscated; original app source/build graph and app-level license absent | STUDY ONLY; no source import |
| RAIN sample FileDownloader/FFmpeg/player/Flutter/decoder libraries | Mixed third-party native and Java dependencies; complete dependency/license/build closure not established | REJECTED for import |
| RAIN Browser B4/B5/Renderer prototypes | RAIN-owned current-main source; exact paths and blob SHAs in §27.5 | REUSE / MODIFY only under their existing RAIN specs and acceptance gates; not production acceptance |

**Security findings that must remain rejected**
- No Cookie, Authorization, Token, Referer, signed URL or raw request header may be placed in Core messages, Downloader candidate payloads, logs or crash metadata.
- Do not copy RAIN-Research's global JavaScript bridge model, permissive third-party-cookie configuration or request-header forwarding.
- Do not bypass DRM, paywalls, authentication, origin isolation, website permissions or user consent.
- Do not equate media-session playback control with permission to extract arbitrary media resources.
- Candidate metadata must retain page/tab/origin provenance and expire or be invalidated on navigation/session changes.

### 27.7 Unknowns, limitations and validation plan

| Unknown / risk | Current evidence | Required later validation |
|---|---|---|
| Firefox native HTML/DOM/CSS/layout/JS internals | Native libraries are present; Java wrappers expose APIs only | Do not infer implementation. Use independent RAIN parser/DOM/CSS/JS differential fixtures in B4/B5 and later compatibility phases. |
| Gecko internal IPC and crash recovery | Manifest process declarations and Java lifecycle callbacks | No protocol reconstruction from APK alone; validate RAIN Renderer process death/reconnect independently. |
| RAIN sample's obfuscated navigation method `ug3.q` | JADX explicitly skipped a 530-instruction method | Keep NOT VERIFIED; do not infer navigation policy. |
| RAIN sample candidate dedup and user confirmation | Candidate grouping and UI paths are visible; runtime traces absent | RAIN must test duplicates, stale candidate invalidation, panel close and no-enqueue-before-confirmation. |
| RAIN sample transfer persistence/recovery | FileDownloader worker/service references and Range/ETag paths visible | Do not claim reliable reboot/process-death recovery; implement RAIN queue recovery tests in its approved phase. |
| HLS full-segment transfer | Playlist parsing/candidate paths and player libraries are visible | Complete app-owned HLS downloader path remains NOT VERIFIED; B2/B10 decisions remain conditional. |
| Offline webpage capture | No complete app-owned save/restore flow found in archive | NOT FOUND in inspected app-owned class/report coverage; do not claim Offline feature. |
| Third-party/native license closure | Partial notices and binaries only | No reuse candidate is approved. Reopen only with exact provenance, license, dependency closure and Owner approval. |
| Reference runtime behavior | No original test project or runtime fixture suite supplied | Static findings are not runtime proof; use lawful RAIN-owned fixtures in implementation/validation phases. |

### 27.8 B2 handoff — existing architecture review only

B1 does not create a new architecture or alter Core. The existing B2 design in §§15–16 remains the review baseline. The following evidence must be explicitly considered during B2 architecture review:

1. Browser owns tabs, session, navigation, origin policy, network authority and resource provenance; Core remains a thin opaque contract/event boundary.
2. Downloader owns candidate aggregation, user confirmation, durable queue, transfer, retry/resume/cancel and final-file validation. Candidate discovery must not enqueue work.
3. Browser-to-Downloader access must use opaque, expiring, origin/tab/page-bound capabilities. Credentials remain inside Browser; Core never receives raw headers or source secrets.
4. Player receives validated opaque assets; Offline owns explicit save/retention. Media-session events are not media extraction.
5. RAIN Renderer IPC/PFD process topology must be reasoned from RAIN's exact implementation and tests, not copied from Gecko's process declarations or WebView renderer callbacks.
6. HLS remains conditional until source authorization, child-resource policy, transfer feasibility, license and end-to-end tests are closed.
7. Any B2 change to contracts, process topology, security invariants, dependencies or source reuse follows the existing Owner/change-control gate. No such change is approved by this B1 report.

### 27.9 B1 exit criteria against `10_QUALITY.md §4` and `04_BROWSER.md §25.3–25.6`

| B1 requirement | Result | Evidence |
|---|---|---|
| Archive filename, package/version, checksum and extraction inventory | PASS | §27.1 |
| Nested APK/DEX/native/manifest inventory | PASS | §27.1 |
| Firefox module/directory/subsystem map and required coverage | PASS with explicit native limits | §§27.2–27.3 |
| RAIN-Research video-download app/subsystem map and required coverage | PASS with explicit obfuscation/runtime limits; incidental WebView context is not Browser acceptance evidence | §§27.2, 27.4 |
| Exact paths/classes/methods/native symbols for material findings | PASS | §§27.3–27.4 |
| Facts separated from inferences and hypotheses | PASS | §§27.3–27.4 |
| Inputs/outputs, state/control flow, lifecycle, error and security observations | PASS to static evidence limits | §§27.3–27.4 |
| Comparison with current RAIN Spec and source paths | PASS | §27.5 |
| STUDY ONLY / REIMPLEMENT / ADAPT / REJECTED dispositions | PASS | §§27.3–27.6 |
| License, notices, native and dependency provenance limits | PASS; no reuse approved | §§27.1, 27.6 |
| Unknowns, NOT FOUND / NOT VERIFIED and test implications | PASS | §27.7 |
| B2 handoff and change-control boundary | PASS | §27.8 |

**B1 REVERSE ENGINEERING STATIC STUDY — PASS / CLOSED.** This acceptance closes the required dual-reference static study and its evidence reconciliation. It does not certify native implementation internals, runtime behavior of either sample, RAIN feature implementation, CI status, production Browser readiness or source/dependency reuse. B2 remains the next architecture-review phase; no B2 implementation or architecture change is started by this closeout. No source, test, Gradle, manifest, dependency, Core, CI workflow, signing, keystore, APK or release file was changed by B1 research.