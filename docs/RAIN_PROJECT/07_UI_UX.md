# RAIN Homepage และ UI/UX

> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


## 1. Visual identity

ใช้ Cyberpunk Neon Kawaii เป็น visual system หลักของทุกหน้าจอที่ RAIN เป็นเจ้าของ ได้แก่ Browser shell, toolbar, menus, dialogs, popups, cards, settings, library, download และ Player

แนวทางภาพรวม: พื้นหลัง navy/near-black, cyan/electric blue/magenta/violet neon, กรอบ sci-fi, dark glass surfaces และ mascot artwork ตาม asset ที่ได้รับอนุมัติ ต้องอ่านภาษาไทย/อังกฤษได้ชัดและรองรับ text scaling/accessibility

ห้ามเปลี่ยน website content ที่ render อยู่ในหน้าเว็บ และ Android system-owned dialogs อยู่นอกขอบเขตการ reskin

## 2. Homepage — current approved direction

Homepage เป็นหน้า RAIN แบบเรียบง่ายเพื่อเริ่มค้นหา/เข้าเว็บไซต์ ไม่ใช่ information dashboard

- มีช่อง Search/Address กลางหน้า
- Google เป็น search engine เริ่มต้น
- DuckDuckGo เลือกได้จาก Settings และจำค่าที่ผู้ใช้เลือก
- URL/domain input ต้องผ่าน URL resolver เดียวกับ address bar และเปิดใน tab ปัจจุบัน
- ไม่แสดง Google logo, wordmark หรือ Google-branded assets
- เอาปุ่ม shortcut และ information tiles ออก
- พื้นที่ว่างใต้ search box สงวนไว้สำหรับอนาคต แต่ปัจจุบันไม่ต้องแสดงโฆษณาหรือเนื้อหาที่ไม่ได้รับอนุมัติ
- ไม่มี dashboard ข่าว หุ้น อากาศ หวย หรือข้อมูลภายนอกใน homepage ปัจจุบัน

ข้อกำหนดนี้แทนที่แนวคิด Homepage dashboard รุ่นเก่าที่รวมข่าว หุ้น อากาศ หวย ทอง และ currency

## 3. Browser menu

ใช้เมนูแบบ browser menu ที่ใช้งานได้จริง มี quick actions, navigation, tabs, bookmarks/history, downloads, page tools, site/privacy controls และ settings ตาม feature ที่ implement แล้วเท่านั้น

ห้ามแสดงรายการที่กดแล้วไม่มี action; หากยังไม่รองรับให้แสดง unavailable state หรือซ่อนไว้จนกว่าจะอนุมัติ

## 4. UI behavior

- รักษา navigation, tabs, website rendering และ platform dialogs
- touch targets ต้องเหมาะกับ Android
- รองรับหน้าจอขนาดต่าง ๆ, scroll, keyboard, focus และ screen reader
- state สำคัญต้องแยก loading, empty, error, disabled และ success
- สีบน Player timeline ต้องสื่อความหมายและไม่ใช้สีตกแต่งแทนสถานะจริง

## 5. สถานะ

Neon visual implementation มีประวัติ merged ใน legacy app ผ่าน PR #85 แต่ physical-device visual/accessibility acceptance ต้องตรวจแยก และ UI ต้องถูกนำมาใช้กับ Greenfield app ตาม module plan ไม่ถือว่า legacy implementation เท่ากับ Greenfield UI เสร็จ


## 6. Browser menu scope

เมนูต้องรวม action ที่มี implementation จริงในกลุ่ม:
- Navigation และ tab controls
- Bookmarks / History
- Downloads และ Offline Library entry
- Page tools และ share/copy actions
- Site permissions, privacy/protection และ settings

แต่ละ action ต้องทำงานจริงหรือแสดง unavailable state ชัดเจน ห้ามเพิ่มเมนูหลอกที่ไม่มี behavior

## 7. Source lineage

- Neon Cyberpunk Kawaii implementation/reference: PR #85
- Homepage search behavior: PR #81 / H-02 specification
- Chrome-like menu plan and research: legacy menu workstream
- Device visual, touch, accessibility และ website rendering acceptance ต้องทดสอบแยกจาก source merge/CI

 
## 8. Reverse Engineering study requirement for UI/UX

UI/UX work must study the relevant Firefox and RAIN-Research screens and interaction paths in the supplied archives alongside this specification. Inspect navigation/state transitions, tab interactions, menus, address/search, settings, selection panels, dialogs, loading/error/empty states, accessibility semantics and Android integration. Record exact screen/resource/class paths and distinguish directly observed behavior from interpretation.

Use findings to derive a RAIN-owned interaction and state specification, then validate with RAIN screenshots, UI tests, touch/keyboard/accessibility checks and localization tests. Do not copy Firefox or sample-app branding, logos, icons, proprietary visual assets, strings or exact product identity. Preserve the approved RAIN cyberpunk visual direction and product constraints. Follow the phase study matrix and evidence template in `04_BROWSER.md §25`.
