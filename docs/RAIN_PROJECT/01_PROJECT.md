# RAIN — ภาพรวมโครงการ

> **ทิศทางปัจจุบัน:** Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 มีผลเหนือข้อความ Hub & Spoke/Core เก่าทั้งหมดที่ขัดแย้งกัน

> **ทิศทางปัจจุบัน:** Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 มีผลเหนือข้อความ Hub & Spoke/Core เก่าทั้งหมดที่ขัดแย้งกัน

## 1. เป้าหมาย

RAIN คือ Android Web Browser ที่มี Browser เป็นแกนหลักของแอปและเป็นเจ้าของวงจรชีวิตการท่องเว็บทั้งหมด โดย App เป็น composition root ส่วน Download, Player, Offline, Translate และ TTS เป็นความสามารถที่ทำงานร่วมภายใต้ Browser ด้วยขอบเขตภายในที่ชัดเจน ไม่มี RAIN Core Hub & Spoke เป็นศูนย์กลางบังคับ

เป้าหมายระยะยาวคือ Browser ที่ใช้งานเว็บไซต์จริงได้, ดาวน์โหลดสื่อที่ได้รับอนุญาต, เล่นสื่อผ่าน Player กลาง, เก็บเนื้อหา Offline และเพิ่ม Translate / TTS ในอนาคต

## 2. ทิศทางผลิตภัณฑ์

- สร้าง RAIN Browser Engine ของตนเองบน Android ไม่พึ่ง RAIN server
- เว็บไซต์เชื่อมต่อกับ Origin Server ตามปกติ
- Firefox เป็นแหล่งศึกษา UX, พฤติกรรม, สถาปัตยกรรม, test strategy และแหล่ง candidate source ที่ต้องตรวจแยกเป็นรายส่วน ไม่ใช่การนำ Firefox ทั้งชุดมาเป็น Engine
- INSEE คือ JavaScript Engine
- SINGTO คือ Rendering Engine
- Browser เป็นแกนหลักของผลิตภัณฑ์และสถาปัตยกรรม ไม่ใช่ Feature Module ใต้ Core
- Browser และ Downloader เป็น workstreams ที่ศึกษาและพัฒนาควบคู่กันตาม dependency: Browser เป็นผู้สร้าง page/resource context และ media provenance; Downloader เป็นเจ้าของ candidate selection, transfer queue, download engines และ file validation
- Media Detection ทำงานเบื้องหลังโดยไม่เปิด UI รบกวน; ผู้ใช้ต้องกดปุ่มดาวน์โหลดเองก่อนจึงเห็นรายการสื่อและยืนยันรายการที่จะ enqueue
- Player / Offline เชื่อมต่อกับ Browser ผ่าน interface ภายในที่กำหนด ownership, lifecycle, permissions และ data flow อย่างชัดเจน; ไม่บังคับผ่าน Core contracts/events

## 3. กลุ่มความสามารถ

| กลุ่ม | หน้าที่ | สถานะผลิตภัณฑ์ |
|---|---|---|
| Core | Module contracts, registry, events, shared policies | โครงสร้าง S1–S9 มีงานบน PR/branch; ยังไม่ถือว่ารวม main |
| Browser | Navigation, tabs, page lifecycle, web platform, rendering, JS | Engine prototypes และ research มีแล้ว; production browser ยังไม่เสร็จ |
| Downloader | Detect → Select → Queue → Transfer → Validate → Library | มี research/spec จากระบบเดิม; Greenfield implementation ยังไม่เสร็จ |
| Player | เล่น Online/Offline ผ่าน Player กลาง | มี legacy implementation/spec เป็น reference; Greenfield integration ยังไม่เสร็จ |
| Offline | บันทึกสื่อ/หน้าเว็บเพื่อใช้งานภายหลัง | ต้องออกแบบตาม Core และ retention ล่าสุด; ไม่ถือว่า legacy code เป็น Greenfield completion |
| Translate / TTS | แปลและอ่านข้อความ | Future modules; ยังไม่ใช่ MVP |

## 4. เทคโนโลยีหลัก

- Kotlin, Jetpack Compose, Gradle
- Hilt + KSP
- Coroutines / Flow
- Room และ DataStore
- JUnit และ AndroidX Test
- GitHub Actions
- Native Engine feasibility: Android NDK, C/C++ และ Rust/Cargo ตามความจำเป็นและการอนุมัติรายส่วน

## 5. ข้อจำกัดอุปกรณ์และสภาพแวดล้อมการพัฒนา

ข้อจำกัดที่ Owner ยืนยันเมื่อ 2026-12-13 และต้องถือเป็นเงื่อนไขพื้นฐานของทุกแผนงาน:

- มีอุปกรณ์ Android เพียง 1 เครื่อง และใช้ Termux บนอุปกรณ์เครื่องนั้น
- ไม่มีคอมพิวเตอร์หรือโน้ตบุ๊ก
- ไม่มีอุปกรณ์ Android เครื่องที่สองสำหรับทดสอบ
- ขั้นตอนพัฒนา ตรวจสอบ และทดสอบต้องออกแบบให้ทำได้จาก Android เครื่องเดียว หรือใช้ GitHub Actions/บริการ CI ระยะไกลเมื่อเหมาะสม
- ห้ามกำหนดขั้นตอนที่ต้องพึ่งพาคอมพิวเตอร์, emulator บนคอมพิวเตอร์ หรืออุปกรณ์ทดสอบเครื่องที่สอง โดยไม่ตรวจสอบข้อจำกัดและขอ Owner อนุมัติก่อน
- การใช้ CI ระยะไกลไม่ได้แปลว่าไฟล์ Native Binary หรือ Artifact ได้รับอนุญาตให้อัปโหลด/เผยแพร่ ต้องปฏิบัติตาม License, provenance และ artifact-handling policy แยกต่างหาก
- ข้อจำกัดนี้ไม่ใช่เหตุผลให้ลด Test, Quality Gate, Security Check หรือ Physical-device acceptance ที่อนุมัติแล้ว

## 6. ขอบเขต MVP และหลักการเติบโต

1. Browser เป็นเจ้าของ Browser session, tab/page lifecycle, navigation และการประสานความสามารถภายใน
2. เริ่มแยก module เป็น package ภายใน Gradle module เดียวก่อน แล้วค่อยแยก Gradle module เมื่อขอบเขตนิ่ง
3. ความสามารถภายในสื่อสารผ่าน interface ที่กำหนดตาม ownership; ไม่มี mandatory Core hub
4. ห้าม Feature เรียก Feature อื่นโดยตรง
5. ไม่เพิ่ม Store ในแผนปัจจุบัน
6. เพิ่มความสามารถเมื่อมี Spec, acceptance criteria, security review และ owner approval ครบ

## 7. วิธีอ่านสถานะ

- DONE หมายถึงผ่านเกณฑ์ที่ระบุเท่านั้น ไม่ได้แปลว่าผลิตภัณฑ์ทั้งระบบเสร็จ
- PROTOTYPE หมายถึงพิสูจน์แนวคิด ไม่ใช่ production-ready
- PASS (BUILD) ไม่เท่ากับ PASS (RUNTIME)
- MERGED / INTEGRATED ต้องตรวจจาก main จริง
- DRAFT / OPEN PR ยังไม่ถือว่ารวมเข้าผลิตภัณฑ์

## 8. Phone-only development execution standard — 2026-12-13

ข้อกำหนดนี้แปลงข้อจำกัดอุปกรณ์ใน §5 ให้เป็นวิธีปฏิบัติกลางของทุก workstream โดยไม่เปลี่ยน architecture, scope, roadmap หรือ acceptance criteria

### 8.1 Supported execution environment
- Primary development environment: Android phone + Termux.
- Remote execution: GitHub Actions สำหรับงาน build, static analysis, JVM/unit tests และงานที่ runner รองรับ โดยต้องบันทึก commit SHA, workflow/run ID, toolchain, command และ logs.
- Android runtime acceptance: ใช้โทรศัพท์ Android เครื่องเดียวที่มีอยู่เป็น physical-device target.
- ห้ามกำหนดขั้นตอนที่ต้องใช้ desktop IDE, desktop emulator, computer-attached ADB หรือ Android เครื่องที่สองเป็น prerequisite โดยไม่ขอ Owner อนุมัติและทบทวนแผนก่อน.

### 8.2 Build and test classification
ทุกงานต้องระบุชนิดหลักฐานแยกกันอย่างชัดเจน:
1. STATIC / SOURCE: source inspection, formatting, lint, configuration และ license/provenance checks.
2. CI / HOST: remote build, JVM/unit tests, host-side native compile/link และ automated tests ที่ไม่ต้องพึ่ง Android runtime.
3. TERMUX / DEVICE: คำสั่งและ diagnostics ที่ทำงานบน Android เครื่องจริง.
4. EMULATOR RUNTIME: Android app/process behavior and Android-framework integration exercised on the approved emulator configuration. Emulator evidence is required for every Phase but cannot establish physical-device-specific behavior.
5. PHYSICAL RUNTIME: Android process, JNI/NDK, rendering/readback, lifecycle, network, storage, UI/touch และ behavior ที่ต้องพิสูจน์บนเครื่องจริง; collect this evidence during Final Integrated Acceptance, not during individual Phases.

ผลจากระดับหนึ่งห้ามนำไปอ้างแทนอีกระดับหนึ่ง เช่น CI build PASS ไม่ใช่ Android runtime PASS และ Emulator PASS ไม่ใช่ Physical Runtime PASS.

### 8.3 Artifact and native delivery control
- Remote-built binaries/libraries ต้องมี provenance, license/notice closure และ artifact-handling approval ก่อนส่งออกจาก runner.
- ห้ามถือว่า private artifact upload ปลอดภัยหรือได้รับอนุญาตโดยอัตโนมัติ; public/private upload และ distribution ต้องมี approval แยกตาม policy.
- ก่อนทดสอบไฟล์บนโทรศัพท์ ต้องตรวจชื่อไฟล์, ABI, build/source identity และ SHA-256 ให้ตรงกับ build ที่ได้รับอนุมัติ.
- หากไม่มี transfer path ที่ได้รับอนุมัติ ให้คงงานเป็น BLOCKED / NOT RUN และระบุ prerequisite; ห้ามสร้าง workaround ด้วยการลด gate.

### 8.4 Phase planning and execution rule — Owner decision, 2026-12-21
ก่อนเริ่มแต่ละ Phase ให้ทำ execution checklist ระบุ implementation scope, CI/host/static/unit/integration/instrumentation suites, Emulator tests, toolchain/SDK/NDK/ABI, commands, outputs/evidence, artifact provenance/license/transfer needs, blockers และ physical-device cases ที่ต้องเก็บไว้ทดสอบช่วงท้าย

**Execution cadence:** ศึกษา Spec/เอกสาร/reference archives → พัฒนาโค้ดให้ครบทั้ง Phase → review diff/interfaces/security/integration → เมื่อโค้ดพร้อมให้รัน CI/test suites ที่จำเป็นและ Emulator validation ครบใน validation cycle ของ Phase → แก้ root cause และทดสอบซ้ำตามจำเป็นจนผ่านบน exact final SHA → บันทึกหลักฐานและปิด Phase

Emulator validation เป็นข้อบังคับทุก Phase ต้องบันทึก image/API/ABI/configuration, exact SHA, test command/run, logs และผลรายเกณฑ์ หาก Emulator ไม่พร้อมให้ระบุ BLOCKED/NOT RUN ห้ามใช้ CI แทน Emulator

ห้ามทดสอบบนโทรศัพท์จริงเป็นกิจวัตรระหว่าง Phase ให้รวบรวม mandatory physical-device tests ทุกระบบไว้ทำใน Final Integrated Acceptance หลัง implementation ที่เกี่ยวข้องรวมครบแล้ว การเลื่อนเวลาไม่ใช่การยกเว้น: ทุก physical/native/security/performance criterion ยังคง mandatory และต้องผ่านก่อน Product Acceptance/Release หากมี critical safety/correctness dependency ที่จำเป็นต้องพิสูจน์บนเครื่องจริงก่อน ให้หยุด dependency นั้นและขอ Owner decision

ใช้การ batch ตาม `10_QUALITY.md §15.1`; ห้ามลด tests, coverage, assertions, thresholds, workflow triggers หรือ quality gates. วางแผนครั้งละหนึ่ง Phase ตาม progressive planning rule.

## 9. Mandatory onboarding standard — all contributors and handovers

ข้อกำหนดนี้ใช้กับ Developer, reviewer, ผู้รับช่วงงาน และผู้ช่วยทุกคน โดยไม่มีข้อยกเว้นตามตำแหน่งหรือระยะเวลาของงาน

ก่อนเริ่ม task, รับช่วงจากคนอื่น หรือกลับมาทำงานหลังเว้นช่วง ต้อง:
1. อ่านเอกสาร canonical ทั้ง 12 ไฟล์ใน `docs/RAIN_PROJECT/` (Master Index และเอกสารเจ้าของเรื่อง 11 ไฟล์) จาก `main` ให้ครบถ้วน ไม่ใช่อ่านเฉพาะเอกสารที่คิดว่าเกี่ยวข้อง
2. ทำความเข้าใจเป้าหมาย, Owner decisions, architecture/ownership, roadmap/dependencies, security/privacy, release constraints, quality gates และ exact current status/resume point
3. ศึกษา reference app archives ทั้งสองชุดที่กำหนดใน `04_BROWSER.md §4` ได้แก่ `Firefox-Research-Full.zip` และ `RAIN-Research-Full.zip` ให้เข้าใจ directory/module map และ subsystem สำคัญ
4. เมื่อ task เกี่ยวข้องกับ subsystem ใด ให้ตรวจ implementation/findings ของแอปตัวอย่างทั้งสองใน subsystem นั้นโดยตรงก่อนออกแบบหรือแก้ไข พร้อมบันทึก path/class/method ที่ตรวจ, สิ่งที่พบ, ความแตกต่าง, ข้อจำกัด และแนวทางที่เลือก/ไม่เลือก
5. ทำ reconciliation กับเอกสารและ code baseline ปัจจุบันของ RAIN ก่อนลงมือ ห้ามใช้ legacy implementation หรือ reference app เป็นฐาน Greenfield โดยอัตโนมัติ

ข้อจำกัดของหลักฐาน: ZIP ทั้งสองเป็น archive จาก APK/decompiled inspection ตามรายละเอียดใน `04_BROWSER.md §14` ไม่ใช่ original source repositories หรือ complete Kotlin/Gradle projects และไม่มี complete original test suites การศึกษาใช้เพื่อทำความเข้าใจ behavior/architecture และสร้าง comparative evidence เท่านั้น ไม่ใช่หลักฐาน runtime และไม่ใช่สิทธิ์นำ source/assets/dependencies มาใช้

หากไฟล์อ้างอิงไม่พร้อม, เนื้อหาไม่ครบ, หรือ subsystem ที่ต้องตรวจไม่สามารถยืนยันได้ ให้รายงาน `BLOCKED / NOT VERIFIED` พร้อมระบุสิ่งที่ขาด ห้ามแต่งผลการศึกษา ห้ามข้ามขั้นตอนโดยไม่แจ้ง Owner

หลักฐาน onboarding ขั้นต่ำต้องบันทึกใน task handoff/report: เอกสารทั้ง 11 ฉบับที่อ่าน, current `main` commit, archive filename/checksum ที่ตรวจ, subsystem ที่ศึกษาใน reference ทั้งสอง, findings และข้อจำกัด, และเอกสาร/Spec/acceptance criteria ที่ใช้กับ task นั้น

 
## 10. Reverse Engineering execution method — mandatory for every Phase

Use the evidence-led Reverse Engineering method defined in `04_BROWSER.md §25` for every Browser and dependent module Phase B0–B14. Work sequence is: (1) read current canonical RAIN specifications and exact implementation; (2) inspect the corresponding subsystem in both reference archives; (3) map observed components, boundaries, state/data/control flow, lifecycle, failure paths, security and tests; (4) compare with RAIN and record gaps/trade-offs; (5) choose STUDY ONLY / REIMPLEMENT / CANDIDATE FOR REVIEW / REJECT; (6) implement only the approved RAIN design; (7) validate against RAIN acceptance criteria and differential/reference fixtures where available.

Reference study is continuous, not a one-time B1 activity: study before design, during implementation when a subsystem question arises, and during validation when behavior needs comparison. Each Phase handoff must include file/class/method or native symbol paths from both archives, exact archive identity/checksum where available, observed facts versus hypotheses, evidence limitations, selected RAIN design and test traceability. If a path is absent or the APK/decompilation cannot prove behavior, record NOT FOUND / NOT VERIFIED; do not infer.

This method changes the engineering workflow, not the product scope or technology decisions. It does not authorize source reuse, dependency import, binary transfer or branding reuse. Existing license/provenance and Owner approval gates remain mandatory. See `10_QUALITY.md §21`.
