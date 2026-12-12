# RAIN — ภาพรวมโครงการ

## 1. เป้าหมาย

RAIN คือ Android browser ที่พัฒนาเป็นระบบ Modular โดยมี RAIN Core เป็นศูนย์กลางสัญญาและการเชื่อมต่อ แต่ละความสามารถแยกเป็น Module เพื่อพัฒนา ทดสอบ และขยายได้โดยไม่ผูกระบบทั้งหมดไว้กับ Browser ตัวเดียว

เป้าหมายระยะยาวคือ Browser ที่ใช้งานเว็บไซต์จริงได้, ดาวน์โหลดสื่อที่ได้รับอนุญาต, เล่นสื่อผ่าน Player กลาง, เก็บเนื้อหา Offline และเพิ่ม Translate / TTS ในอนาคต

## 2. ทิศทางผลิตภัณฑ์

- สร้าง RAIN Browser Engine ของตนเองบน Android ไม่พึ่ง RAIN server
- เว็บไซต์เชื่อมต่อกับ Origin Server ตามปกติ
- Firefox เป็นแหล่งศึกษา UX, พฤติกรรม, สถาปัตยกรรม, test strategy และแหล่ง candidate source ที่ต้องตรวจแยกเป็นรายส่วน ไม่ใช่การนำ Firefox ทั้งชุดมาเป็น Engine
- INSEE คือ JavaScript Engine
- SINGTO คือ Rendering Engine
- Browser เป็น Feature Module ไม่ใช่ Core
- Browser และ Downloader เป็น workstreams ที่ศึกษาและพัฒนาควบคู่กันตาม dependency: Browser เป็นผู้สร้าง page/resource context และ media provenance; Downloader เป็นเจ้าของ candidate selection, transfer queue, download engines และ file validation
- Media Detection ทำงานเบื้องหลังโดยไม่เปิด UI รบกวน; ผู้ใช้ต้องกดปุ่มดาวน์โหลดเองก่อนจึงเห็นรายการสื่อและยืนยันรายการที่จะ enqueue
- Player / Offline เชื่อมต่อผ่าน Core contracts/events ตามแผน B12 และ acceptance ที่ผ่านแล้ว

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

1. Core ต้องบางและไม่รู้จักรายชื่อ Feature Modules
2. เริ่มแยก module เป็น package ภายใน Gradle module เดียวก่อน แล้วค่อยแยก Gradle module เมื่อขอบเขตนิ่ง
3. แต่ละ Feature สื่อสารผ่าน Core contracts/events
4. ห้าม Feature เรียก Feature อื่นโดยตรง
5. ไม่เพิ่ม Store ในแผนปัจจุบัน
6. เพิ่มความสามารถเมื่อมี Spec, acceptance criteria, security review และ owner approval ครบ

## 7. วิธีอ่านสถานะ

- DONE หมายถึงผ่านเกณฑ์ที่ระบุเท่านั้น ไม่ได้แปลว่าผลิตภัณฑ์ทั้งระบบเสร็จ
- PROTOTYPE หมายถึงพิสูจน์แนวคิด ไม่ใช่ production-ready
- PASS (BUILD) ไม่เท่ากับ PASS (RUNTIME)
- MERGED / INTEGRATED ต้องตรวจจาก main จริง
- DRAFT / OPEN PR ยังไม่ถือว่ารวมเข้าผลิตภัณฑ์
