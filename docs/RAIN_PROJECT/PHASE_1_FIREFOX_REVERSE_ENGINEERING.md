# Phase 1 — Firefox Full Reverse Engineering

**สถานะ:** APPROVED PLAN / RESEARCH ONLY  
**Project:** RAIN Browser-Centric Reboot  
**Reference archive:** `Firefox-Research-Full.zip` เท่านั้น  
**ห้ามใช้ใน Phase นี้:** `RAIN-Research-Full.zip`  
**Implementation:** NOT AUTHORIZED

## 1. วัตถุประสงค์

ศึกษาชุด `Firefox-Research-Full.zip` ทุกไฟล์อย่างละเอียดและเป็นระบบ เพื่อสร้างความเข้าใจจากหลักฐานจริงว่าแต่ละไฟล์ทำหน้าที่อะไร เชื่อมโยงกับส่วนใด มี dependency อย่างไร และร่วมกันสร้าง architecture, data flow, control flow และ lifecycle ของ Firefox อย่างไร

เป้าหมายไม่ใช่เพียงอ่านไฟล์ Browser ที่เห็นได้ชัด แต่ต้องทำ inventory และวิเคราะห์ไฟล์ทั้งหมดใน archive รวมถึง source/decompiled code ทุกภาษา, build/configuration, resources/assets, scripts, native code, tests/fixtures, metadata และ supporting files

## 2. ขอบเขตและข้อห้าม

### อยู่ในขอบเขต
- ตรวจสอบ archive identity, filename, size, checksum/provenance เท่าที่ตรวจได้
- แตกและทำ inventory ของทุก entry โดยไม่ละเว้นไฟล์ที่ไม่รู้จัก
- วิเคราะห์ไฟล์ทีละไฟล์และเชื่อมโยงกับ subsystem ที่เป็นเจ้าของ
- วิเคราะห์ package/module, class, function/method, interface, native symbol, resource และ configuration ที่พบจริง
- สร้าง dependency graph, ownership map, architecture map, data-flow map และ control-flow map
- ตรวจ build scripts/configuration เพื่อเข้าใจ build composition และ dependency declaration ตามหลักฐานใน archive
- วิเคราะห์ tests/fixtures ที่มีอยู่จริง พร้อมระบุ coverage gaps
- เก็บ source path, symbol และหลักฐานสำหรับทุกข้อสรุปที่สำคัญ

### อยู่นอกขอบเขต / ห้ามทำ
- ห้ามแก้ไขหรือสร้าง RAIN source code
- ห้ามเปลี่ยน Gradle files, module/package structure, Engine backend หรือ architecture ของ RAIN
- ห้ามเริ่ม implementation หรือย้าย/คัดลอก code จาก Firefox
- ห้ามนำ assets, branding, icons, strings, dependencies, native binaries หรือ decompiled source มาใช้ใน RAIN
- ห้ามใช้ `RAIN-Research-Full.zip` ใน Phase 1 หรือผสมหลักฐานจากสอง archive
- ห้ามใช้ชื่อไฟล์, README หรือ directory name เพียงอย่างเดียวเป็นหลักฐานยืนยันหน้าที่/พฤติกรรม
- ห้ามอ้าง runtime behavior จาก static inspection เพียงอย่างเดียว
- ห้ามแก้ไขเอกสารนโยบาย/ข้อกำหนดอื่นนอกเหนือจากเอกสารที่ระบุใน scope โดยไม่มี Owner approval แยกต่างหาก

## 3. Evidence rules

ทุก finding ต้องจัดประเภทดังนี้:

- **VERIFIED:** มีหลักฐานจาก source/code/config/resource และมีการไล่ตามความสัมพันธ์หรือ call/data path ที่จำเป็นจนยืนยันข้อสรุปได้
- **UNVERIFIED:** พบ implementation หรือ reference ที่เกี่ยวข้อง แต่ยังพิสูจน์การทำงาน end-to-end, caller/callee, runtime behavior หรือ dependency closure ไม่ครบ
- **UNRESOLVED:** ไฟล์เข้าถึงไม่ได้, ข้อมูลขาด/เสีย, symbol ถูกตัดทอน, native implementation ไม่อยู่ใน archive หรือมีหลักฐานไม่พอตัดสิน

ข้อกำหนด:
1. ทุก finding สำคัญต้องระบุ exact archive path และ line/symbol/class/function เมื่อมี
2. ระบุสิ่งที่สังเกตได้แยกจากข้ออนุมานและสมมติฐาน
3. ระบุ negative findings เช่น NOT FOUND และขอบเขตที่ค้นหาแล้ว
4. ห้ามยกระดับ UNVERIFIED/UNRESOLVED เป็น VERIFIED ด้วยการคาดเดา
5. checksum ที่ยังไม่ได้ตรวจต้องระบุ UNKNOWN ห้ามใช้ค่าจากรายงานเก่าแทนการตรวจ archive ปัจจุบัน
6. Static/decompiled archive ไม่ใช่ original source repository หรือ complete build/test environment เว้นแต่ตรวจพบหลักฐานยืนยันเป็นรายกรณี

## 4. File inventory — mandatory coverage

สร้าง inventory ครบทุก entry โดยอย่างน้อยมี:
- archive-relative path
- file type / extension / detected language
- size
- category (code, build, config, resource, asset, script, native, test, fixture, metadata, documentation, unknown)
- likely subsystem (เป็นเพียง preliminary classification จนกว่าจะตรวจเนื้อหา)
- inspection status: NOT STARTED / IN PROGRESS / ANALYZED / BLOCKED
- finding references
- reason when skipped or inaccessible

ต้องตรวจสอบยอดรวมจำนวน entry ก่อนและหลังการวิเคราะห์ให้ตรงกัน ทุกไฟล์ต้องมี terminal status; ห้ามปิด inventory หากมีไฟล์ที่ไม่มีสถานะ

## 5. Per-file analysis record

สำหรับแต่ละไฟล์ ให้บันทึก:
1. Path และ file identity
2. Type/language/format
3. หน้าที่ที่ยืนยันจากเนื้อหาจริง
4. Classes, functions, methods, interfaces, constants, resources หรือ native symbols สำคัญ
5. Mechanism / algorithm / configuration behavior ที่พบ
6. Inputs, outputs, state และ side effects
7. Callers/callees, imports, references และ dependency edges
8. Data flow และ control flow เข้า/ออกไฟล์
9. Lifecycle, threading/async behavior และ error handling เมื่อมีหลักฐาน
10. Security/privacy/license implications ที่พบ
11. Tests/fixtures ที่เกี่ยวข้องและสิ่งที่ทดสอบจริง
12. Evidence path + line/symbol references
13. Finding status: VERIFIED / UNVERIFIED / UNRESOLVED
14. Relevance ต่อการออกแบบ RAIN (เป็น research note เท่านั้น ยังไม่ใช่ design approval)

ไฟล์ที่ไม่มี executable code เช่น resource, image, font, manifest, configuration หรือ metadata ต้องวิเคราะห์รูปแบบ, consumer/reference, loading/use path และข้อจำกัดเท่าที่หลักฐานมี ไม่ใช่ทำเครื่องหมายผ่านโดยไม่ตรวจ

## 6. System analysis groups

จัดกลุ่มเพื่อการศึกษาและ checkpoint โดยไม่ใช้เป็นข้อสรุป architecture ล่วงหน้า:

1. Archive integrity, metadata and complete file inventory
2. Build system, toolchain and dependency declarations
3. Application entry points, process and lifecycle
4. Browser UI, navigation, tabs and user interaction
5. Browser-to-engine integration and embedding boundaries
6. Gecko / browser engine internals ที่ปรากฏใน archive
7. HTML, CSS, DOM and layout pipeline
8. Rendering, compositing, graphics and display
9. JavaScript engine and Web Platform bindings
10. Networking, HTTP, resource loading and caching
11. Storage, profiles, history, cookies and persistence
12. Security, permissions, sandboxing and privacy
13. Native code, JNI/FFI, IPC and process boundaries
14. Background work, scheduling, memory and resource management
15. Crash handling, process death and recovery
16. Tests, fixtures, test infrastructure and diagnostics
17. Localization, accessibility, themes and supporting resources
18. Remaining/unknown files and cross-cutting dependencies

กลุ่มเหล่านี้เป็น research buckets; หาก source evidence แสดง ownership อื่น ให้บันทึกตามหลักฐานและอธิบาย mapping

## 7. Cross-file and system maps

ต้องสร้างผลลัพธ์ที่เชื่อมโยงไฟล์ทั้งหมด ไม่ใช่เพียงสรุปรายไฟล์:

- Directory/package/module map
- Component and ownership map
- Build/configuration composition map
- Dependency graph (compile/runtime/native/resource/test)
- Entry point and application lifecycle map
- Browser UI → navigation/session → engine request path
- URL/resource request → network → parsing/platform → layout → rendering path เท่าที่ archive พิสูจน์ได้
- JavaScript execution and DOM/Web Platform interaction path
- Storage/profile/cache interaction map
- Permission/security decision path
- IPC/JNI/native boundary map
- Tab/page/process/resource lifecycle map
- Crash/process death/recovery map
- Test-to-component traceability map

ทุกเส้นในแผนผังต้องมี evidence reference หรือทำเครื่องหมาย UNVERIFIED/UNRESOLVED

## 8. Required end-to-end investigations

ตอบคำถามเหล่านี้ด้วย trace ที่อ้างอิงไฟล์และ symbol จริง:

1. App startup: entry point, initialization order, dependency setup และ process lifecycle เกิดอย่างไร?
2. URL navigation: จากผู้ใช้ป้อน URL จนเกิด navigation request มี control path อย่างไร?
3. Engine boundary: Browser UI/host ติดต่อ engine ผ่าน API, interface, IPC หรือ JNI อะไร?
4. Page pipeline: HTML/CSS/JS, DOM, style/layout และ rendering ถูกประสานอย่างไรในขอบเขตที่ archive แสดง?
5. Networking: request/resource loading, redirects, cache และ errors ถูกจัดการตรงไหน?
6. Storage: profile, cookies, history, cache และ persistent state มี ownership และ lifecycle อย่างไร?
7. Security: origin/process isolation, permission, sandbox และ privacy boundary อยู่ที่ใด?
8. Multi-tab: tab/page/session/resource ownership และ cleanup ทำงานอย่างไร?
9. Native integration: native library loading, ABI, JNI/FFI, IPC และ error boundary เป็นอย่างไร?
10. Recovery: crash, process death, session restore และ resource cleanup มีเส้นทางใด?
11. Tests: test architecture ครอบคลุม component และ integration ใดบ้าง และมีช่องว่างอะไร?

หาก archive ไม่มี source ที่จำเป็น ให้ระบุสิ่งที่ไม่สามารถพิสูจน์ได้อย่างชัดเจน ห้ามเติมคำตอบจากความรู้ทั่วไปเกี่ยวกับ Firefox แทนหลักฐานของ archive นี้

## 9. Phase checkpoints and acceptance gates

### Gate 0 — Archive integrity and inventory
- ยืนยัน archive ที่ใช้และ provenance/checksum เท่าที่ทำได้
- inventory ครบทุก entry และยอดรวมตรง
- ระบุไฟล์เสีย, encrypted, unsupported หรือ inaccessible
- ไม่มีไฟล์ที่หายไปจาก inventory โดยไม่มีคำอธิบาย

### Gate 1 — Build and application structure
- วิเคราะห์ build/configuration และ dependency declarations ที่มี
- ระบุ entry points, package/module structure และ application lifecycle
- มี evidence-linked maps และ unknowns

### Gate 2 — Browser UI and navigation
- วิเคราะห์ UI ownership, state, events, tabs, navigation และ session lifecycle
- trace จาก user action ไปยัง engine boundary เท่าที่พิสูจน์ได้

### Gate 3 — Engine, Web Platform and rendering
- วิเคราะห์ engine integration, parsing/platform, JavaScript, layout, rendering และ native boundaries
- ระบุ ownership, data/control flow, dependencies และข้อจำกัดของ archive

### Gate 4 — Networking, storage and security
- trace request/resource, persistence, cache, profiles, permissions, sandbox และ privacy boundaries
- ระบุ security-sensitive flows และ evidence gaps

### Gate 5 — Lifecycle, recovery and testing
- วิเคราะห์ multi-tab/resource cleanup, background work, crash/process death/recovery
- วิเคราะห์ test/fixture infrastructure และ map tests ไปยัง components

### Gate 6 — Full archive closure and knowledge gate
- ทุกไฟล์มี terminal inspection status และ per-file record ตามที่เหมาะสม
- cross-file maps ครอบคลุมทุก subsystem และ unresolved edges ถูกบันทึก
- คำถาม end-to-end ใน §8 มีคำตอบพร้อม evidence หรือระบุ UNRESOLVED
- สรุป VERIFIED / UNVERIFIED / UNRESOLVED และข้อจำกัดโดยรวม
- ส่งรายงาน Phase 1 ให้ Owner review

Gate แต่ละข้อจะ PASS ได้ต่อเมื่อมี artifact/evidence ที่ตรวจสอบได้ ห้ามใช้ความคืบหน้าหรือจำนวนไฟล์ที่อ่านเป็นตัวแทนความเข้าใจที่พิสูจน์แล้ว

## 10. Knowledge Gate — Phase 1 completion criteria

ก่อนเสนอปิด Phase 1 ต้องอธิบายได้โดยอ้างอิง source:
- startup และ initialization sequence
- URL-to-navigation-to-engine request control path
- Browser/engine API และ process boundary
- page processing/rendering pipeline
- networking, storage และ security interactions
- multi-tab, resource ownership และ cleanup
- crash/process death/session recovery
- test architecture, fixtures และ coverage limitations
- build/dependency composition และ native integration

หากคำตอบใดไม่มีหลักฐานพอ ต้องคงเป็น UNRESOLVED; Phase report ต้องเปิดเผยข้อจำกัดและเสนอคำถาม/หลักฐานที่ยังต้องการ ไม่ปิดบังด้วยข้อสรุปทั่วไป

## 11. Deliverables

1. Archive identity and integrity report
2. Complete file inventory
3. Per-file analysis records
4. Build/configuration/dependency report
5. Architecture and ownership maps
6. Data-flow and control-flow maps
7. Native/IPC/JNI boundary report
8. Security/privacy and lifecycle report
9. Tests/fixtures and coverage map
10. End-to-end investigation report
11. VERIFIED / UNVERIFIED / UNRESOLVED register
12. Phase 1 final report and Owner review package

ไฟล์รายงานย่อยควรเชื่อมโยงกลับมาที่เอกสาร Phase 1 นี้ หลีกเลี่ยงการทำสำเนาเนื้อหาซ้ำโดยไม่จำเป็น

## 12. Completion does not authorize implementation

Phase 1 completion หมายถึงปิดเฉพาะการศึกษา Firefox archive ตามขอบเขตนี้เท่านั้น ไม่ได้อนุมัติ:
- Reboot Architecture/Work Plan
- การเลือกหรือเปลี่ยน Engine strategy/backend
- การนำ source/dependencies/assets/binaries มาใช้
- การกู้คืนหรือแทนที่ INSEE/SINGTO/Renderer/Host/IPC
- การเปลี่ยน Gradle/module structure
- การเริ่ม implementation phase ถัดไป

หลัง Phase 1 ต้องนำ findings ไปจัดทำ Reboot Architecture/Work Plan และขอ Owner approval แยกต่างหากก่อนเริ่ม implementation

## 13. Research integrity

- ใช้เฉพาะหลักฐานจาก `Firefox-Research-Full.zip` ใน Phase 1
- บันทึก archive checksum จริงก่อนอ้างอิงผล หากยังไม่ได้ตรวจให้ระบุ UNKNOWN
- อ้าง path/symbol/line ทุกครั้งที่กล่าวถึง implementation detail
- แยก observation, interpretation และ hypothesis
- ห้ามยืนยัน runtime behavior จาก static inspection
- ห้ามคัดลอก code, assets, branding, dependencies หรือ native binaries
- ไม่แก้ project rules หรือ protected policy documents
- หากมี scope ambiguity หรือหลักฐานไม่พร้อม ให้หยุดเฉพาะส่วนที่ได้รับผลและรายงาน BLOCKED / NOT VERIFIED
