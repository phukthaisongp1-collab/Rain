# แผนงานและตารางติดตาม: RAIN Core (SPEC-00)

ไฟล์นี้ต้องอยู่ใน repo (เช่น `docs/CORE_PLAN.md`) · ผู้อนุมัติ: เจ้าของโครงการ · เริ่ม: 2026-12-08

## 0. วิธีใช้ไฟล์นี้

- อ่านไฟล์นี้ทุกครั้งก่อนเริ่มงาน อย่าเชื่อความจำ ไฟล์นี้คือความจริงเดียว
- ถ้าความจำหรือแชตขัดกับไฟล์นี้ ให้ยึดไฟล์นี้ แล้วถามเจ้าของโครงการ
- ก่อนจบทุกเซสชัน อัปเดตตารางหัวข้อ 4 และ Attempt Log (หัวข้อ 7) แล้ว commit
- ลำดับความสำคัญเมื่อขัดกัน: คำตัดสินล่าสุดของเจ้าของ > ไฟล์นี้ > SPEC-00 > โค้ดและผล CI
- คำสั่งงาน #5 ฉบับเต็ม: [docs/WORK_ORDER_5.md](WORK_ORDER_5.md)

## 1. กติกากันวนซ้ำ (บังคับ)

1. ทำทีละขั้น ห้ามข้าม ห้ามเริ่มขั้นถัดไปจนกว่าขั้นปัจจุบันเป็น DONE
2. สถานะมี 5 ค่า: TODO, DOING, REVIEW, BLOCKED, DONE ขั้นเป็น DONE ได้เมื่อมี commit + CI Run ID + หลักฐานตามเกณฑ์ครบ
3. โควตา 3 รอบ: แก้ปัญหาเดียวกันได้ไม่เกิน 3 รอบ ถ้ารอบที่ 3 ยังไม่ผ่าน ให้ตั้ง BLOCKED และรายงานเจ้าของ ห้ามลองรอบที่ 4
4. ห้ามแก้ซ้ำโดยไม่มีสมมติฐานใหม่: ก่อนแก้ทุกรอบ ต้องเขียนใน Attempt Log ว่าสาเหตุที่คาด, หลักฐาน และสิ่งที่ต่างจากรอบก่อน ถ้าเขียนไม่ได้ ให้หยุดและรายงาน
5. ห้ามผ่อนเกณฑ์ ห้ามลบหรือข้าม test ห้ามเพิ่ม timeout หรือ retry เพื่อให้ผ่าน
6. ห้ามทำนอกขอบเขตของขั้น (ไม่เพิ่มฟีเจอร์ ไม่รื้อขั้นที่ DONE แล้ว) ขั้นที่ DONE เปิดซ้ำได้เมื่อเจ้าของอนุมัติเท่านั้น
7. สิ่งที่ยังไม่รู้ ให้เขียนว่า “ยังไม่ยืนยัน” ห้ามเดา และแยกข้อเท็จจริง / ข้อสันนิษฐาน / สิ่งที่ไม่รู้ในรายงานเสมอ
8. หยุดและรายงานทันทีเมื่อ: ติดครบ 3 รอบ, ต้องแตะระบบอัปเดต, ขัดข้อกำหนดตายตัว, ต้องเพิ่ม dependency นอก Tech Stack หรือ CI ไม่เสถียร (โค้ดเดิมแต่ผลไม่คงที่)
9. ไม่เปิดงานใหม่ระหว่างที่มีขั้น BLOCKED ค้างอยู่ จนกว่าเจ้าของตัดสิน

## 2. ข้อกำหนดตายตัว

- repo: `phukthaisongp1-collab/Rain` (ยังมีโค้ดเก่าอยู่; ต้องผ่าน S0.5 ก่อนเริ่ม S1 โดยคงระบบอัปเดตแอป)
- Application ID เดิม `com.rain.browser` ใช้ Keystore และ Signing Certificate เดิม
- ห้ามแก้ระบบอัปเดตแอปและ Release Workflow
- ต้องติดตั้งทับ 0.1.9 ได้ (versionCode เกิน 10, ลายเซ็นเดียวกัน, ไม่ต้องถอนหรือล้างข้อมูล) การสร้าง candidate APK และการเพิ่ม versionCode ต้องรออนุมัติ
- ไม่ merge PR และไม่ปล่อย APK จริงโดยไม่ได้รับอนุมัติ
- CI ใช้วิธีฟรีเท่านั้น
- ไม่ลดระดับความปลอดภัย ไม่มี DRM bypass ไม่ส่ง Cookie, Authorization, Token, Referer ผ่านช่องสื่อสาร
- ไม่เขียนฟีเจอร์จริง (เบราว์เซอร์ ดาวน์โหลด เครื่องเล่น ฯลฯ)
- โครงสร้าง Core baseline (2026-12-08): แพ็กเกจแยกชัดเจนใน Gradle module เดียว; การแยก Process ของ Browser Renderer เป็นข้อยกเว้นเฉพาะ Browser ที่เจ้าของอนุมัติเมื่อ 2026-12-09 ตามบันทึกการตัดสินใจด้านล่าง โดยไม่เปลี่ยน Core เป็น multi-process service framework และไม่อนุญาตให้โมดูลอื่นสร้าง Process เอง

## 3. Tech Stack (ตายตัว)

Kotlin · Jetpack Compose · Gradle · Hilt · Coroutines/Flow · Room · DataStore · JUnit + AndroidX Test · GitHub Actions

ห้ามเพิ่ม dependency นอกรายการนี้โดยไม่ขออนุมัติ

## 4. ตารางติดตามงานหลัก

| ขั้น | งาน | สถานะ | Commit | CI Run | หมายเหตุ |
|---|---|---|---|---|---|
| S0 | ตรวจสถานะ repo (รายงานอย่างเดียว) | DONE | d9019ee6787107a39f4eedd48e4fb4beb0bc74a2 | ไม่ต้องใช้ (ตรวจแบบอ่านอย่างเดียว) | เจ้าของรับทราบรายงานแล้ว |
| S0.5 | ถอดโค้ดเก่า โดยคงระบบอัปเดตและจุดเข้า MainActivity | DONE | 380dfd66e92be93a019de18869c8a3c620d3e0b0 | 48035529055 (success) | lint/build/Android 16 smoke ผ่าน; Unit Test 0 (NO-SOURCE); คง instrumentation-test debt 2 คลาส; ใช้ branch นี้เป็นฐาน S1 ตามคำสั่งเจ้าของ #5; PR #104 ยัง Draft ไม่ merge |
| S1 | โครงแอปเปล่า Gradle + Compose + Hilt | DONE | 2ddd6fadb24141faff64e9c1b9cb8ac1a1f5b584 | 48046408636 (success) | lint, unit test, assembleDebug และ Android 16 install-launch smoke ผ่าน; `SMOKE_RESULT=PASS`; app process คงอยู่ครบ 30 วินาที |
| S2 | สัญญาโมดูลและทะเบียนโมดูล | DONE | 518a159cf1d1ffb3ad23e86380cfd1df4bc26450 | 48051310792 (success) | Contract + Hilt @Multibinds Set + registry lifecycle/isolation; unit test 4 กรณีผ่าน; Android 16 smoke ผ่าน |
| S3 | หน้าหลักแสดงเมนูจากทะเบียน | DONE | 0e9b11355276dc365096123f36a94f7776c33e07 | 48064531319 (success) | Compose menu จาก ModuleRegistry, route host, JVM UI tests ผ่าน; Android 16 instrumentation/install-launch smoke ผ่าน |
| S4 | ช่องสื่อสาร (Message Bus) | DONE | dabae15151232bc73f69cac977712e2c43d06e2b | 48172966547 (success) | ModuleMessageBusTest 6/6 passed; unit tests ทั้งโปรเจกต์ 14/14 passed, skipped 0; lint/build/Android 16 instrumentation + install-launch smoke ผ่าน |
| S5 | บริการกลาง: Room และ DataStore | DONE | 64a065b7cd2fef5b0b4b6fbc12a943bf3595dce5 | 48181219581 (success) | Unit tests 19/19 passed, failed 0, skipped 0; ModuleDataServiceTest 2/2, RainDatabaseMigrationTest 1/1, ModuleSettingsServiceTest 2/2; lint/build/Android 16 instrumentation + install-launch smoke ผ่าน |
| S6 | บริการกลาง: ภาษา, Log, สิทธิ์ | DONE | 07ceedc59c1805cf54355a447cebc2d9cfc3ed73 | 48195469247 (success) | Unit tests 30/30 ผ่าน (S6 เพิ่ม 11); Android instrumentation 15/15 ผ่าน; รวม 45/45, failed 0, skipped 0; lint/build/Android 16 install-launch smoke ผ่าน (`SMOKE_RESULT=PASS`, process stable 30s) |
| S7 | โมดูลทดลอง A และ B | DONE | `01f6142dd9159a60004b8678700d1a58a56686da` | `48209272627` (success) | A มี 2 จุดเข้าและส่งข้อความ; B รับ/แสดงข้อความที่ส่งก่อนเปิด; generic Compose host; Demo A/B อยู่ใน debug source set; Unit 34/34, Instrumentation 15/15, lint/build/Android 16 smoke ผ่าน |
| S8 | โมดูลทดลอง C (พัง) และ D (เพิ่มโดยไม่แก้แกน) | DONE | `8d456acb9b52ff3532a1d9a173123d2f378bc886` + `a7352ab92ec5b1974bbf2c54a84a39602775185a` | `48220222198`, `48223915619` (success) | C แยก failure isolation; D เพิ่มผ่าน Hilt โดยไม่แตะ Core; Unit 36/36, Instrumentation 15/15, lint/build/Android 16 smoke ผ่าน; D diff 6 ไฟล์ตามขอบเขต |
| S9 | ตรวจรับรวม | DONE | `8eaef483b536b7171e47b957f522ded382b46ece` (candidate workflow trigger on feature/core-build), `015a0f48102e4de20faaf18a01cd3e5aee605e0b` (default-branch trigger), `61e2ac21dcced447f39d630837371834d3638309` (S9 docs), `4b03a9cd726d9678b17fef22dd696233fc39601e` (owner acceptance) | `48223915619` (attempts 1, 2, 3: success ทั้งหมดบน application source SHA เดิม `a7352ab92ec5b1974bbf2c54a84a39602775185a`), `48234468436` (candidate APK build; success) | เจ้าของอนุมัติตรวจรับและปิดงาน Core แล้ว; CI เขียว 3/3; เกณฑ์ 8/8 DONE; Candidate artifact `16251203603` ติดตั้งทับได้ตามการยืนยัน; PR #105 ยังคง Draft/Open/Not merged; ไม่เผยแพร่ Official APK |
| INT | นำ Core S1–S9 มารวมบน Integration Branch เพื่อเตรียม PR ตรวจสอบก่อน Merge | REVIEW | `e292cff2e6805626dd46d45e76f0109a9341e553` | `48282840844` (completed/success; 2026-12-09T10:48:08Z) | Branch `integration/core-s1-s9`; PR #106 Draft/Open/Not merged; 57 commits ahead, 1 behind เนื่องจาก docs-only commit `2e09963e5167062340ae734d9ae332edfc225327` บน main; GitHub รายงาน mergeable=true; CI lint/unit/Android 16 instrumentation/install-launch smoke ผ่านทั้งหมด; รอเจ้าของตรวจและอนุมัติ Merge; PR #105 คง Open/Draft; ไม่มีการ Merge |

## 5. รายละเอียดแต่ละขั้น

### S0 ตรวจสถานะ repo

- ทำ: รายงานไฟล์และโฟลเดอร์ที่เหลือ, ไฟล์ระบบอัปเดตอยู่ตรงไหน, ไฟล์ build และ workflow ที่มี, ค่า versionCode และ Application ID ปัจจุบัน
- ไม่ทำ: ไม่แก้ไฟล์ใดๆ
- DONE เมื่อ: ส่งรายงานตามแม่แบบ (หัวข้อ 9) และเจ้าของรับทราบ

### S0.5 ถอดโค้ดเก่า

- เป้าหมาย: ถอด implementation ฟีเจอร์เดิมออกจาก main เพื่อเตรียมพื้นที่สำหรับ RAIN Core ใหม่ โดยคงระบบอัปเดตและเส้นทางเปิดแอปผ่าน `MainActivity` ไว้
- S0.5a ตรวจ PR #102, #103, #99, #96 และทุก branch ว่ามีงานรื้อ/ถอดโค้ดเก่าที่ใช้ต่อได้หรือไม่
- รายงานแต่ละงาน: มีอะไร อยู่ที่ไหน สถานะ CI ใช้ต่อได้หรือไม่ และขัดกับ CORE_PLAN/ข้อกำหนดตายตัวตรงไหน
- หากพบงานรื้อที่เสร็จแล้วและใช้ต่อได้ ให้หยุด S0.5 ทันทีและรายงานเจ้าของ ห้ามทำ S0.5b
- S0.5b ทำได้เมื่อ S0.5a ยืนยันว่าไม่พบงานรื้อที่ใช้ต่อได้: ห้ามสร้าง tag หรือ Release; ใช้ SHA ของ main ก่อนเริ่มถอดเป็นจุดอ้างอิง และสร้าง branch `legacy/pre-core-0.1.9` ชี้ SHA ดังกล่าว (หากสร้าง branch ไม่ได้ ให้บันทึก SHA อย่างเดียว); จากนั้นสร้าง branch `feature/core-s05-teardown` จาก main และถอดโค้ดเก่าตามขอบเขตที่เจ้าของกำหนด
- ต้องคง `update/` ทั้งหมด, `rain_update_file_paths.xml`, FileProvider/permission ที่ updater ใช้, `MainActivity` แบบหน้าว่างที่ `UpdateGateActivity` เรียกได้, update tests, Application ID, versionCode 10, versionName 0.1.9, Signing และ workflow ทั้ง 3 ไฟล์พร้อม scripts
- ห้ามแก้ updater, Keystore, Signing Certificate, workflow หรือ scripts; ห้าม merge PR และห้ามสร้าง/เผยแพร่ APK จริง
- DONE เมื่อ lint, unit test และ build ผ่าน CI พร้อม Run ID; ตรวจเส้นทาง UpdateGateActivity → MainActivity หน้าว่างได้; git diff พิสูจน์ว่า updater/identity/signing/workflows ไม่เปลี่ยน; และรายงานรายการไฟล์ที่ลบแยกตามโฟลเดอร์พร้อมจำนวน
- หยุดและรายงานทันทีหากต้องแตะ updater/Keystore/Workflow, CI พังเพราะ workflow อ้างไฟล์ที่ลบ (ห้ามแก้ workflow เอง), หรือปัญหาเดียวกันครบ 3 รอบ
- ห้ามเริ่ม S1 จนกว่าเจ้าของอนุมัติ

### S1 โครงแอปเปล่า

- ทำ: Gradle + Compose + Hilt ให้แอปเปิดขึ้นหน้าว่างได้ พร้อมโครงแพ็กเกจ `core`, `services`, `modules`
- ไม่ทำ: ยังไม่มีทะเบียนโมดูล ไม่แตะระบบอัปเดต
- DONE เมื่อ: lint, unit test, build ผ่านใน CI และแอปบูตได้

### S2 สัญญาโมดูลและทะเบียน

- ทำ: interface สัญญาโมดูล (id, ชื่อ, ไอคอน, จุดเข้าหลายจุด, วงจรชีวิต, ข้อความที่ส่งและรับ, สิ่งที่ต้องการ) และทะเบียนที่รับโมดูล เปิดหรือปิดได้ และจับข้อผิดพลาดของโมดูลโดยไม่ให้แอปพัง
- DONE เมื่อ: unit test ครอบคลุมลงทะเบียน, id ซ้ำ, ปิดโมดูล และโมดูลโยนข้อผิดพลาดแล้วแอปไม่ล้ม

### S3 หน้าหลัก

- ทำ: หน้าเมนูจากทะเบียน กดแล้วเปิดจุดเข้า โมดูลที่ใช้ไม่ได้แสดงสถานะชัดเจน
- ไม่ทำ: ห้ามมีปุ่มที่เขียนตายตัวสำหรับโมดูลใด
- DONE เมื่อ: UI test ยืนยันว่าเมนูเปลี่ยนตามโมดูลที่ลงทะเบียน

### S4 ช่องสื่อสาร

- ทำ: ข้อความมีชนิดและเนื้อหา, publish/subscribe, ผู้ส่งไม่รู้ผู้รับ, ตรวจชนิดข้อความที่ประกาศในสัญญา
- ไม่ทำ: ไม่ส่ง Cookie, Authorization, Token, Referer
- DONE เมื่อ: test ยืนยันว่าส่งถึงผู้รับ, ไม่มีผู้รับแล้วไม่ล้ม, ชนิดที่ไม่ได้ประกาศถูกปฏิเสธ

### S5 Room และ DataStore

- ทำ: บริการฐานข้อมูล (migration แบบเพิ่มอย่างเดียว พื้นที่แยกต่อโมดูล) และการตั้งค่าแยกต่อโมดูล
- DONE เมื่อ: test ยืนยัน migration และการแยกพื้นที่ระหว่างโมดูล

### S6 ภาษา, Log, สิทธิ์

- ทำ: ภาษาไทยและอังกฤษใช้ร่วมกัน, log รูปแบบเดียวที่ไม่บันทึกข้อมูลลับ, การขอสิทธิ์ผ่านแกนพร้อมเหตุผลที่แสดงให้ผู้ใช้เห็น
- DONE เมื่อ: test สลับภาษา และ test ว่า log ไม่มีข้อมูลลับ

### S7 โมดูลทดลอง A และ B

- ทำ: A มี 2 จุดเข้าและส่งข้อความทดสอบ, B รับแล้วแสดงผล อยู่เฉพาะ debug build และไม่นับเป็นโมดูลจริง
- Core ต้องมี generic Compose UI host ผ่าน Module Contract; แต่ละโมดูลเป็นเจ้าของ Composable ของตนเอง และ Core เรียกผ่าน registration/entry point โดยไม่รู้จักชื่อหรือรายละเอียดโมดูล
- ข้อความทดสอบที่ส่งก่อน B เปิดต้องค้างใน Message Bus แบบ in-memory ภายใน process จน B subscribe และรับข้อความ; เมื่อรับแล้วให้เอาออกจาก pending queue เพื่อไม่ส่งซ้ำ การเก็บนี้ไม่ใช่ persistent storage และไม่เปลี่ยนเป็นการเก็บข้าม process
- DONE เมื่อ: เกณฑ์ข้อ 1–3 ในหัวข้อ 6 ผ่านใน CI โดย A และ B ไม่รู้จักกัน

### S8 โมดูล C (พัง) และโมดูล D

- ทำ: C โยนข้อผิดพลาดตอนเริ่ม เพื่อพิสูจน์ข้อ 4 ส่วน D เพิ่มเข้ามาทีหลังโดยไม่แก้ไฟล์ใดในแกน (ตรวจด้วย `git diff` ว่าแตะเฉพาะโฟลเดอร์ของ D)
- DONE เมื่อ: test ผ่านและแนบ `git diff` ของ D

### S9 ตรวจรับรวม

- ทำ: ไล่เกณฑ์ทั้ง 8 ข้อ, ตรวจว่าไม่มีโค้ดฟีเจอร์จริง, เตรียมรายงานรวม
- ผลตรวจรับ: เจ้าของโครงการอนุมัติให้ปิดงาน RAIN Core S1–S9 เมื่อ 2026-12-09; สถานะ S9 เปลี่ยนเป็น DONE ตามคำอนุมัติล่าสุด โดยไม่ Merge PR และไม่เผยแพร่ Official APK
- ข้อ 7 (ติดตั้งทับ 0.1.9): เจ้าของอนุมัติ candidate APK และ workflow แยกแล้ว; CI สร้าง APK versionCode 11/versionName 0.1.9 พร้อมตรวจ Signing Certificate เดิมผ่าน; เจ้าของยืนยันว่าติดตั้ง Candidate APK ทับแล้วและระบบติดตั้งทำงานปกติ ไม่มีข้อความผิดพลาด; หน้าจอแสดง “ยังไม่มีโมดูล” ตามสภาพ Core ที่ยังไม่มีโมดูลใน release; การคงอยู่ของข้อมูลเดิมยังไม่สามารถตรวจจากหน้าจอนี้ได้
- DONE เมื่อ: CI เขียว 3 รอบติดกันบนโค้ดเดิม และเจ้าของลงนามรับ

## 6. เกณฑ์ตรวจรับแกน (SPEC-00 หัวข้อ 10)

| ข้อ | เกณฑ์ | พิสูจน์ที่ขั้น | สถานะ | หลักฐาน |
|---|---|---|---|---|
| 1 | แอปบูตได้ เมนูมาจากโมดูลทดลอง | S1, S3, S7 | DONE | S1/S3 CI ผ่าน; S7 `DemoModulesTest`; Demo A/B อยู่ใน debug source set; Android 16 install-launch smoke ผ่าน |
| 2 | กดปุ่มแล้วเข้าจุดเข้าที่ถูกต้อง รวมกรณีหลายจุดเข้า | S3, S7 | DONE | `ModuleHomeScreenTest` และ `DemoModulesTest`; A มี 2 entry points; generic module host เปิด entry point ผ่าน Module Contract |
| 3 | ข้อความ A ถึง B ผ่านช่องสื่อสาร โดยไม่รู้จักกัน | S4, S7 | DONE | `ModuleMessageBusTest` และ `DemoModulesTest`; A publish, B subscribe ผ่าน Message Bus; A/B ไม่อ้างอิงกันโดยตรง; Unit 34/34 ใน S7 |
| 4 | C พัง แต่แอปและโมดูลอื่นใช้ได้ | S2, S8 | DONE | `DemoModuleCTest`; CI `48220222198` success; A/B ยัง RUNNING หลัง C FAILED |
| 5 | เพิ่ม D โดยไม่แก้โค้ดแกน | S8 | DONE | `DemoModuleDTest`; diff จาก `8d456ac` ถึง `a7352ab`: 6 ไฟล์ เฉพาะ D + debug strings; ไม่มี Core files |
| 6 | lint, unit test, build ผ่านใน CI | ทุกขั้น | DONE | CI Run `48223915619` attempts 1/3, 2/3, 3/3 ทั้งหมด success บน application source SHA `a7352ab92ec5b1974bbf2c54a84a39602775185a`; attempt 3 job lint/unit/instrumentation/debug APK completed success; หลักฐาน test 36/36 unit และ 15/15 instrumentation, skipped 0 |
| 7 | ติดตั้งทับ 0.1.9 ได้ | S9 | DONE | Candidate Run `48234468436` success; Artifact `16251203603`; CI verified Application ID `com.rain.browser`, versionCode `11`, versionName `0.1.9`, original Signing Certificate SHA-256 `d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`; APK SHA-256 `a3a3432dd90e49174404289ce3d20df96018c6e7210ee668561a7c918eea7422`; owner confirmed install completed normally over existing app; no install error reported. Data persistence not independently verified because current Core screen contains no user data view |
| 8 | ไม่มีโค้ดฟีเจอร์จริง | S9 | DONE | ตรวจ source tree ที่ `a7352ab92ec5b1974bbf2c54a84a39602775185a`: ไม่พบ Browser/Downloader/Player feature implementation ใน `app/src/main` หรือ debug module sources; Demo modules เป็น debug-only |

## 7. Attempt Log (เพิ่มแถวทุกครั้งที่แก้ปัญหา)
| 2026-12-09 | INT | Android Build CI สำหรับ PR #106 ผ่านครบทุกขั้น | ตรวจ Run `48282840844` โดยตรง: `completed/success`, head SHA `e292cff2e6805626dd46d45e76f0109a9341e553`; lint, unit tests, Android 16 instrumentation และ install-launch smoke สำเร็จ | ไม่แก้โค้ด; อัปเดตเฉพาะตารางและ Attempt Log บน `main`; เปลี่ยนสถานะ INT เป็น REVIEW; บันทึกว่า PR #106 ยัง Draft/Open/Not merged และ `main` มี docs-only commit `2e09963e5167062340ae734d9ae332edfc225327` ทำให้ integration branch behind 1 | CI ผ่านทั้งหมด; ยังไม่ถือว่า Merge/Integration เสร็จจนกว่าเจ้าของตรวจและอนุมัติ; ไม่ merge PR #105/#106 และไม่แตะ updater, signing, Application ID หรือ release workflow | 1 |
| 2026-12-09 | INT | เตรียม Core S1–S9 จาก PR #105 บน Integration Branch ใหม่ เนื่องจาก PR #105 diverged และ GitHub รายงาน dirty/mergeable=false | ใช้ `main` SHA `2fe8d577b28b7e62ca3a2781178b54721646db7e` เป็น first parent และ PR #105 head `8eaef483b536b7171e47b957f522ded382b46ece` เป็น second parent; คง `CORE_PLAN.md` และ `candidate-apk.yml` จาก main พร้อมเอกสาร Browser ล่าสุด; ตรวจ tree แล้วไม่พบไฟล์ต่างนอกเหนือผลรวมที่ตั้งใจ | สร้าง merge commit ใหม่ `e292cff2e6805626dd46d45e76f0109a9341e553` และเลื่อน `integration/core-s1-s9` แบบ fast-forward (`force:false`); เปิด Draft PR #106; ไม่แก้ main, ไม่ merge PR #105, ไม่แตะ updater/signing/release workflow | PR #106 เปิดและ GitHub รายงาน mergeable=true; Android Build Run `48282840844` ยัง in_progress; รอ CI ก่อนประเมินความพร้อมขั้นต่อไป | 1 |
| 2026-12-09 | S9 | เจ้าของตรวจรับและอนุมัติปิดงาน Core S1–S9 | เจ้าของยืนยันอนุมัติหลังรายงาน CI 3/3 attempts success และเกณฑ์ตรวจรับ 8/8 DONE | อัปเดตเฉพาะ `docs/CORE_PLAN.md` บน `main`; S9 เปลี่ยน REVIEW → DONE; PR #105 ตรวจยืนยันยัง Draft/Open/Not merged | ปิดงาน Core ตามคำอนุมัติ; ไม่มีการ merge PR, ปิด PR, tag/release หรือเผยแพร่ Official APK | N/A |
| 2026-12-09 | S9 | ตรวจ CI เขียว 3 รอบติดกันบนโค้ดเดิม | เจ้าของสั่ง Re-run all jobs ของ Run `48223915619` สำหรับ attempt 2 และ 3; ไม่มีการแก้ application source ระหว่างรอบ; ทั้งสาม attempt ใช้ head SHA `a7352ab92ec5b1974bbf2c54a84a39602775185a` | Run `48223915619`: attempt 1 success, attempt 2 success, attempt 3 success; attempt 3 เริ่ม `2026-12-09T07:15:34Z`, จบ `2026-12-09T07:22:17Z`; job `Lint, Unit Tests, Android 16 Instrumentation, and Debug APK` completed success | เกณฑ์ CI 3/3 ผ่าน; ไม่แก้โค้ดเพื่อสร้างรอบ; S9 เปลี่ยนเป็น REVIEW และหยุดรอเจ้าของลงนามรับ | 3 |
| 2026-12-09 | S9 | เตรียม Candidate APK และทดสอบติดตั้งทับ 0.1.9 | เจ้าของอนุมัติ candidate workflow แยกไฟล์แล้ว; `android-release.yml` ไม่เปลี่ยน; workflow ใช้ secrets/keystore เดิม, patch versionCode=11 เฉพาะ runner, versionName=0.1.9, ตรวจ cert SHA-256 และอัปโหลด artifact 7 วัน | Candidate Run `48234468436` completed success; job `148068476656` ทุก 17 ขั้นสำเร็จ; Artifact `16251203603` (`rain-candidate-vc11-overlay-test`) พร้อม checksum; APK SHA-256 `a3a3432dd90e49174404289ce3d20df96018c6e7210ee668561a7c918eea7422`; เจ้าของยืนยันติดตั้งทับสำเร็จและระบบติดตั้งปกติ ไม่มี error | เกณฑ์ติดตั้งทับผ่านจากผลยืนยันของเจ้าของ; หน้าจอ “ยังไม่มีโมดูล” เป็นสถานะที่คาดไว้ของ release Core; ไม่สามารถยืนยันการคงอยู่ของข้อมูลจากหน้าจอปัจจุบัน; ไม่ merge PR หรือเผยแพร่ Release | 1 |
| 2026-12-09 | S8 | CI Run `48223915619` ตรวจ S8-D | Run completed `success`; artifact `16245819653`: Unit Tests 36/36 ผ่าน, failed 0, skipped 0; Android 16 instrumentation 15/15 ผ่าน, failed 0, skipped 0; lint, assembleDebug และ smoke ผ่าน (`SMOKE_RESULT=PASS`, PID คงอยู่ 30 วินาที) | ไม่ต้องแก้โค้ด; ตรวจ artifact XML และ compare `8d456ac...` → `a7352ab...` ยืนยัน D เพิ่มโดยไม่แก้ Core | ผ่าน; `DemoModuleDTest` 1/1, `DemoModuleCTest` 1/1; compare มี 6 ไฟล์ตรงขอบเขต | 1 |

| 2026-12-09 | S7 | CI Run `48207052299` ผ่าน lint และ assemble แต่ Unit Tests ล้ม 4/34 ใน `ModuleMessageBusTest`; pending queue ไม่ว่างหลังผู้รับได้รับข้อความ | Artifact `16239576908` ยืนยัน assertion ที่ตรวจ pending queue ล้มทั้ง 4 กรณี; source เดิมเรียก `acknowledge()` หลัง `emit()` ซึ่งอาจไม่ทำงานเมื่อ terminal operator (`first()`/`take()`) ยกเลิก Flow หลังรับค่า | ปัญหาใหม่ด้าน acknowledgement; แก้ให้ยืนยันใน `finally` ภายใต้ `NonCancellable` โดยไม่เปลี่ยน semantics ของ queue หรือเกณฑ์ทดสอบ | แก้สำเร็จใน commit `01f6142`; CI `48209272627` ผ่าน: Unit 34/34, Instrumentation 15/15, lint/build/Android 16 smoke ผ่าน | 1 |
| 2026-12-09 | S7 | CI Run `48205860178` ล้มที่ `:app:lintDebug`; พบ `MissingTranslation` 10 รายการใน Core main resources สำหรับ locale `th` | Artifact lint report `16239590468` ระบุ `app_name`, `module_home_empty`, `module_no_entry_points`, `module_status_available`, `module_status_running`, `module_status_disabled`, `module_status_failed`, `module_entry_point_title`, `module_navigation_back`, `permission_rationale_generic`; ตรวจ repo พบ `values/strings.xml` และ `values-en/strings.xml` แต่ไม่มี `values-th/strings.xml`; `locales_config.xml` ประกาศทั้ง `th` และ `en` | รอบที่ 2 ของปัญหา MissingTranslation: รอบก่อนเพิ่มเฉพาะ debug localized resources; รอบนี้เพิ่ม locale resources ให้ Core main โดยไม่ suppress lint หรือเปลี่ยนเกณฑ์ | บันทึกสมมติฐานก่อนแก้; Unit/Instrumentation ถูก skip เพราะ lint ล้ม | 2 |
| 2026-12-09 | S7 | CI Run `48204251039` ล้มที่ `:app:lintDebug`; พบ `MissingTranslation` 13 รายการใน debug-only strings ทั้งหมดไม่ถูกแปลใน locale `en` | Artifact lint report `16236209519` ระบุ resource IDs: `demo_a_name`, `demo_a_entry_first`, `demo_a_entry_second`, `demo_b_name`, `demo_b_entry_inbox`, `demo_a_title`, `demo_b_title`, `demo_send_button`, `demo_message_sent`, `demo_waiting_message`, `demo_received_message`, `demo_sender_missing`, `demo_message_type_missing`; debug strings มีเฉพาะ `values/` ขณะที่ app ประกาศ locale `en` และ `th` | รอบแรกของปัญหา MissingTranslation: เพิ่ม localized debug resources แยก `values-en` และ `values-th` โดยไม่ suppress lint และไม่เปลี่ยนเกณฑ์ | กำลังบันทึกสมมติฐานก่อนแก้; Unit/Instrumentation ถูก skip เพราะ lint ล้ม | 1 |
| วันที่ | ขั้น | ปัญหา | สาเหตุที่คาด + หลักฐาน | สิ่งที่ต่างจากรอบก่อน | ผล | รอบที่ (1–3) |
|---|---|---|---|---|---|---|
| 2026-12-09 | S7 | ตรวจทานโค้ดก่อน CI พบการเรียก stringResource ใน coroutine และ import Flow operators ไม่ครบ | ตรวจ source หลัง commit `259ee53`; `stringResource` เป็น Composable จึงเรียกจาก coroutine ไม่ได้ และ test ใช้ `take/toList` โดยยังไม่มี imports | รอบแรก: แก้เฉพาะจุด compile/test ที่พบจาก static review ก่อนเริ่ม CI โดยไม่เปลี่ยนขอบเขต S7 | บันทึกสาเหตุไว้ก่อนแก้; CI ยังไม่เริ่ม | 1 |
| 2026-12-08 | S1 | Version catalog มีหัวข้อ `[libraries]` ซ้ำจากการเพิ่ม Compose/Hilt | ตรวจไฟล์ `gradle/libs.versions.toml` พบประกาศ `[libraries]` ซ้ำสองครั้ง ซึ่งเป็น TOML table duplicate และอาจทำให้ Gradle parse ไม่ผ่าน | รอบแรก: รวม aliases โดยใช้ table เดิมและไม่เปลี่ยน dependency versions | แก้ไฟล์ catalog ก่อนรอผล CI; ยังไม่มีการผ่อนเกณฑ์ | 1 |
| 2026-12-08 | S1 | Gradle ล้มตอน apply Hilt plugin: `Android BaseExtension not found` | CI Run `48043305059` ล้มใน `:app:configure` ก่อน lint/test/build; stack trace มาจาก `HiltGradlePlugin.configureCompileClasspath` โดยโปรเจกต์ใช้ AGP `9.5.2` และ Hilt `2.57.2`. เอกสาร/Release ทางการของ Dagger ระบุ AGP 9 support ใน Hilt `2.59` และแนวทาง Android ระบุ Hilt `2.59.2+`, KSP `2.3.6+` สำหรับ AGP 9 | ปรับเฉพาะ Hilt เป็น `2.61` และ KSP เป็น `2.3.6` ใน `gradle/libs.versions.toml`; ไม่เปลี่ยน workflow, Gradle architecture หรือ acceptance criteria | แก้สำเร็จ; CI Run `48046408636` ผ่านทุก step | 1 |
| 2026-12-08 | S2 | Kotlin compile ล้มจาก resource annotations บน abstract interface properties | CI Run `48050924119` ล้มที่ `ModuleContract.kt` บรรทัด 36 และ 39: `This annotation is not applicable to target 'member property without backing field or delegate'`; `@StringRes` และ `@DrawableRes` ถูกวางบน abstract properties โดยไม่ระบุ use-site target | แก้เฉพาะ annotation target เป็น `@get:StringRes` และ `@get:DrawableRes`; ไม่เปลี่ยน contract, registry behavior, tests หรือ acceptance criteria | แก้สำเร็จ; CI Run `48051310792` ผ่านทุก step | 1 |
| 2026-12-08 | S3 | Kotlin compile ล้มจาก import Compose UI assertion ที่เป็น member functions | CI Run `48053067475` ล้มที่ `ModuleHomeScreenTest.kt` บรรทัด 5–6: `Unresolved reference 'assertDoesNotExist'` และ `assertExists`; API reference ระบุสองคำสั่งนี้เป็น public member functions ของ `SemanticsNodeInteraction` ไม่ใช่ top-level imports | ลบเฉพาะ import สองบรรทัด; คง assertions และ test coverage เดิม | แก้สำเร็จ; UI test suite ผ่านใน CI Run `48064531319` | 1 |
| 2026-12-08 | CI Emulator Runner (S3 verification) | Android 16 Smoke Test ผ่าน แต่ GitHub Actions job ไม่จบหลัง emulator shutdown | CI Run `48054480737`, Job `147436307627`: log ยืนยัน `SMOKE_RESULT=PASS`, process observation ครบ 30 วินาที และ `adb emu kill` ตอบ `OK`; job ค้างหลัง `Terminate Emulator` จนเจ้าของยกเลิก. อาการตรงกับ upstream `ReactiveCircus/android-emulator-runner` PR #497 ที่ยัง OPEN ซึ่งอธิบาย output pipe/process group ค้างหลัง `emu kill` | รอบที่ 1: เพิ่ม `.github/scripts/run-android16-emulator.sh` ให้สร้าง Pixel 2 API 36 AVD, เปิด Emulator เป็น process group แยกพร้อม redirect output ลงไฟล์ และ cleanup แบบ graceful/TERM/KILL; เปลี่ยน workflow ให้ติดตั้ง system image แล้วเรียกสคริปต์ โดยคงชุด instrumentation/smoke เดิม | แก้สำเร็จในรอบที่ 1; CI Run `48064531319` success และ log ยืนยัน `Android Emulator process group cleanup completed` หลัง `adb emu kill` | 1 |
| 2026-12-08 | S3 | Compose UI test โยน `IllegalArgumentException` ขณะ render module card | CI Run `48053763421`; test XML ของ `ModuleHomeScreenTest` ทั้ง 3 กรณีระบุ `Only VectorDrawables and rasterized asset types are supported`; stack trace ชี้ `painterResource` ใน `ModuleHomeScreen.kt:94`; test fixture ใช้ `R.mipmap.ic_launcher` ซึ่งเป็น adaptive icon ไม่ใช่ชนิดที่ Compose `painterResource` รองรับ | เปลี่ยนเฉพาะ icon fixture เป็น VectorDrawable สำหรับทดสอบ; คง production rendering และเกณฑ์ UI test เดิม | แก้สำเร็จ; UI test suite ผ่านใน CI Run `48064531319` | 1 |

## 8. บันทึกการตัดสินใจ
- 2026-12-09 CEO อนุมัติให้สร้าง Candidate APK เพื่อทดสอบติดตั้งทับ 0.1.9 เท่านั้น และอนุมัติ workflow แยกไฟล์สำหรับ candidate โดยใช้ GitHub Secrets/Keystore เดิม, versionCode=11, ตรวจ Signing Certificate เดิม, อัปโหลดเป็น artifact ทดสอบเท่านั้น; ไม่อนุมัติ Official APK, merge PR หรือเปลี่ยน Keystore/Signing/Release Workflow. เพิ่ม `.github/workflows/candidate-apk.yml` บน `main` และ `feature/core-build`; workflow ปรับ versionCode=11 ใน runner workspace เท่านั้น, คง versionName=0.1.9, ตรวจ applicationId/certificate/version metadata และอัปโหลด artifact อายุ 7 วัน; ไม่มีขั้นตอนสร้าง tag หรือ GitHub Release. เพิ่ม push trigger เฉพาะเมื่อไฟล์ candidate workflow เปลี่ยนบน `feature/core-build`; Candidate run `48234468436` completed success; artifact `16251203603` มี APK สำหรับทดสอบเท่านั้น; CI ตรวจ applicationId, versionCode 11, versionName 0.1.9 และ Signing Certificate SHA-256 เดิมผ่าน. เจ้าของยืนยันว่าติดตั้ง Candidate APK ทับแล้วตามปกติ ไม่มีข้อความผิดพลาด; เกณฑ์ข้อ 7 จึงบันทึกเป็น DONE; ข้อมูลเดิมยังไม่ยืนยันแยกต่างหาก. APK SHA-256: `a3a3432dd90e49174404289ce3d20df96018c6e7210ee668561a7c918eea7422`.
- 2026-12-09 S8 DONE: S8-C commit `8d456acb9b52ff3532a1d9a173123d2f378bc886`, CI Run `48220222198` success; S8-D commit `a7352ab92ec5b1974bbf2c54a84a39602775185a`, CI Run `48223915619` success. Artifact `16245819653` ยืนยัน Unit Tests 36/36 ผ่าน, failed 0, skipped 0; `DemoModuleCTest` 1/1 และ `DemoModuleDTest` 1/1. Android 16 instrumentation 15/15 ผ่าน, failed 0, skipped 0; lint และ assembleDebug ผ่าน; install-launch smoke `SMOKE_RESULT=PASS`, process PID 4614 คงอยู่ครบ 30 วินาที. Compare จาก `8d456ac` ถึง `a7352ab` มี 6 ไฟล์เท่านั้น: D source 2, D test 1, debug strings ไทย/อังกฤษ/default 3; ไม่มี Core file เปลี่ยน. PR #105 ยังคง Draft/Open/Not merged; ไม่สร้าง candidate APK และไม่แตะ updater/signing/release workflow.

- 2026-12-09 S7 DONE: implementation commit `01f6142dd9159a60004b8678700d1a58a56686da` บน `feature/core-build`; CI Run `48209272627` success. Artifact `rain-android-build` ID `16238674160` ยืนยัน Unit Tests 34/34 passed, failed 0, skipped 0 (รวม `ModuleMessageBusTest` 9/9 และ `DemoModulesTest` 1/1); Android 16 instrumentation 15/15 passed, failed 0, skipped 0. Lint และ assembleDebug ผ่าน; Android 16 install-launch smoke ผ่าน (`SMOKE_RESULT=PASS`) และ process คงอยู่ครบ 30 วินาที. ตรวจ source พบ Demo A/B ถูก bind ใน `app/src/debug` เท่านั้น; A มี 2 entry points และ UI publish ข้อความ, B subscribe และแสดงข้อความ; Core host เรียก Composable ผ่าน `FeatureModule.Content` แบบ generic. ไม่ merge PR และไม่สร้าง candidate APK.

- 2026-12-09 S7 owner approval: อนุมัติ generic module UI host ใน Core โดยให้แต่ละโมดูลเป็นเจ้าของ Composable ของตนเอง; อนุมัติให้ข้อความทดสอบจาก A ถูกเก็บรอใน Message Bus แบบ in-memory จน B เปิดและรับข้อความ แล้วจึงนำออกจาก pending queue. ไม่เพิ่ม persistent storage และไม่เก็บข้าม process.
- 2026-12-09 S6 DONE: commit `07ceedc59c1805cf54355a447cebc2d9cfc3ed73` on `feature/core-build`; CI Run `48195469247` success. Artifact `rain-android-build` ID `16232822812` JUnit XML confirms Unit Tests 30/30 passed, failed 0, skipped 0; S6 additions: AppLanguageServiceTest 4/4, CoreLoggerTest 3/3, CorePermissionServiceTest 4/4 (11/11). Android 16 instrumentation 15/15 passed (existing smoke probe classes). Total reported test cases across both suites: 45/45 passed, failed 0, skipped 0. CI lint, assembleDebug, KVM, Android 16 instrumentation and install-launch smoke passed; log confirms `SMOKE_RESULT=PASS` and stable process for 30 seconds. Permission service returns a required rationale resource before launching the platform request; the caller remains responsible for presenting it, and the Activity/platform launcher remains outside Core. No new manifest permission was added; updater, signing, release workflow, and scripts were not changed.


- 2026-12-09 S5 DONE: commit `64a065b7cd2fef5b0b4b6fbc12a943bf3595dce5` บน `feature/core-build`; CI Run `48181219581` success. Artifact `rain-android-build` ID `16227256882` มี JUnit XML ยืนยัน Unit Test ทั้งโปรเจกต์ 19 รัน, ผ่าน 19, ไม่ผ่าน 0, ข้าม 0: MainActivityTest 1, ModuleHomeScreenTest 3, ModuleMessageBusTest 6, ModuleRegistryTest 4, ModuleDataServiceTest 2, RainDatabaseMigrationTest 1, ModuleSettingsServiceTest 2. S5 tests: Room module isolation/removal 2/2; additive migration preservation 1/1; per-module DataStore isolation/removal 2/2. CI ผ่าน lint, assembleDebug, unit tests (attempt 1), KVM, Android 16 instrumentation/install-launch smoke (`SMOKE_RESULT=PASS`) และ diagnostics upload. มี Kotlin compiler warnings เรื่อง parameter name `database` เทียบกับ supertype `db` ใน migration test; ไม่ทำให้ build/test ล้ม และยังไม่แก้เพราะไม่กระทบ acceptance criteria.

- 2026-12-08: ใช้ repo เดิม, แพ็กเกจแยกใน Gradle module เดียว, กระบวนการเดียว, Tech Stack ตามหัวข้อ 3
- 2026-12-08: ระบบอัปเดตแอปคงไว้ ไม่แก้ และเป็นข้อกำหนดถาวรของ Master Plan (SPEC-00 หัวข้อ 13)

- 2026-12-09 — Owner architecture decision (Browser Renderer isolation): เจ้าของโครงการอนุมัติแนวทาง A ให้ RAIN Browser Engine แยกส่วน Renderer ที่ประมวลผลเนื้อหาเว็บที่ไม่น่าเชื่อถือออกเป็น Android Isolated Process โดย Browser Host/Core ยังคงอยู่ใน app process หลัก. รายการนี้เป็นข้อยกเว้นแบบจำกัดขอบเขตต่อข้อกำหนด "ใช้กระบวนการเดียว" เดิม เฉพาะ Browser Renderer เท่านั้น; ไม่ใช่การอนุมัติให้เปลี่ยน Core เป็น multi-process framework หรือให้โมดูลอื่นสร้าง process เอง. การอนุมัตินี้ครอบคลุมการออกแบบและการแก้เอกสารเท่านั้น; ยังไม่อนุมัติการแก้ AndroidManifest, Service/IPC implementation, Core contracts, Gradle/dependencies, production Engine code หรือ workflow. ก่อน implementation ต้องจัดทำและตรวจสอบ IPC contract, privilege boundary, process lifecycle/crash recovery, Binder payload limits, resource-handle policy, test matrix และผลกระทบต่อ Core; การเปลี่ยนไฟล์ Core/manifest ต้องแยกขอบเขตและขออนุมัติตามแผนงานก่อนลงมือ. ห้ามส่ง Cookie, Authorization, Token, Referer หรือ raw credentials ข้าม IPC.

- ยังเปิดอยู่: รายชื่อโมดูลจริง (แยกเป็นเอกสารต่างหาก ยังไม่ตัดสิน) และการย้ายระบบอัปเดตมาเป็นบริการกลาง (พิจารณาภายหลัง)

- 2026-12-09: ห้ามใช้ force update หรือ reset เพื่อเขียนทับประวัติของ `main` และทุก branch ที่มี PR เปิดอยู่; หากต้องแก้ commit ที่ผิด ให้เพิ่ม commit ใหม่เท่านั้น. การเลื่อน ref ต้องเป็น Fast-forward เท่านั้นและใช้ `force:false`; หากไม่ผ่านให้หยุดตรวจสอบ ห้ามเปลี่ยนไปใช้ force. ห้ามใช้ `git reset` กับ refs เหล่านี้
- 2026-12-09 ประวัติ main: มีการใช้ force update บน `main` หนึ่งครั้งในเหตุการณ์ที่เลื่อน ref ไปยัง sibling commit ทำให้ `52eae7f52330c1797eeb800af58f9cb1e26ab84e` ไม่เป็น ancestor ของ `main`; commit ดังกล่าวยังเรียกดูได้จาก Git object และไม่มีหลักฐานว่าข้อมูล commit สูญหาย. ห้ามทำซ้ำ
- 2026-12-09 S4 DONE: commit `dabae15151232bc73f69cac977712e2c43d06e2b`, CI Run `48172966547` (success). Artifact `rain-android-build` ID `16224021081` มี JUnit XML ยืนยัน `ModuleMessageBusTest` รัน 6 ผ่าน 6 ไม่ผ่าน 0 ข้าม 0; Unit Test ทั้งโปรเจกต์รัน 14 ผ่าน 14 ไม่ผ่าน 0 ข้าม 0 (MainActivityTest 1, ModuleHomeScreenTest 3, ModuleMessageBusTest 6, ModuleRegistryTest 4). Job ผ่าน lint, assembleDebug, unit tests, KVM, Android 16 instrumentation/install-launch smoke และ diagnostics upload; log ยืนยัน Android 16 smoke test passed.

- 2026-12-08 S0 findings: `main` ยังไม่ได้ถอด/ล้างโค้ดเก่า; `MainActivity` เป็น Activity ที่ `UpdateGateActivity` เรียกเมื่อไม่มีการอัปเดตให้ติดตั้ง จึงต้องคง entry point นี้ไว้ในรูปแบบขั้นต่ำ; ณ main ที่ตรวจยังไม่มีการตั้งค่า/implementation ของ Jetpack Compose, Hilt, Room และ DataStore ตาม Tech Stack ใหม่
- 2026-12-08 S0.5 decision: ห้ามสร้าง tag หรือ Release เพื่อป้องกันการกระตุ้น workflow ปล่อย APK; จุดอ้างอิงโค้ดเก่าก่อนเริ่มถอดคือ `28fb4b9c90e77deb709161e961af168f2a0b55dd` (main ณ เวลาก่อนเริ่ม S0.5b); สร้าง branch `legacy/pre-core-0.1.9` ชี้ SHA นี้
- 2026-12-08 S0.5 workflow review: Draft PR เข้า `main` trigger เฉพาะ Android Build; Android Signed Release Verification ไม่ trigger จาก feature branch หรือ pull_request; Phase 2 Build and Lint ไม่ trigger เพราะ branch ไม่ใช่ `phase2/**`. ไม่พบเส้นทางสร้าง Signed APK/Release จาก branch/PR นี้
- 2026-12-08 S0.5b implementation: สร้าง `feature/core-s05-teardown`; ลบ legacy source/tests/resources โดยคง instrumentation tests 2 คลาสที่ `.github/scripts/android16-smoke-test.sh` เรียกโดยตรง เพื่อไม่ให้ workflow ที่ห้ามแก้เสีย; เปิด Draft PR #104; CI Run `48035529055` สำเร็จ
- 2026-12-08 S0.5 verification: CI `48035529055` ผ่าน lint, unit tests, debug build และ Android 16 instrumentation/smoke; Artifact `rain-android-build` (ID `16156127267`) มี Logcat ยืนยัน `UpdateGateActivity` ถูกเปิดเป็น launcher, จากนั้น ActivityTaskManager เริ่มและแสดง `MainActivity`; ไม่พบ FATAL EXCEPTION. Compare main → teardown: 123 ไฟล์ถูกลบ (72 main/java, 33 unit tests, 2 instrumentation tests ที่ไม่อยู่ใน smoke script, 16 resources), 5 ไฟล์ถูกแก้; ไม่พบการเปลี่ยนแปลง `update/`, `rain_update_file_paths.xml`, `app/build.gradle.kts`, Gradle root config, workflows หรือ scripts. Draft PR #104 ยังไม่ merge; S0.5 เปลี่ยนเป็น REVIEW รอเจ้าของตรวจรับ

### S0.5 instrumentation-test debt

- คงคลาสทดสอบเดิมไว้ชั่วคราว เพราะสคริปต์ `.github/scripts/android16-smoke-test.sh` เรียกคลาสเหล่านี้โดยตรง:
  - `com.rain.browser.browser.Html5VideoDetectionProbeTest`: ตรวจ WebView Provider และทดลองอ่าน/สังเกตสัญญาณ HTML5 Video จาก DOM, source, poster, การเปลี่ยนแปลง element/source, ad UI markers และคำขอ resource MP4/WebM โดยไม่สรุปสิทธิ์ดาวน์โหลดหรือจำแนกเนื้อหาแทนเว็บไซต์
  - `com.rain.browser.player.Media3FfmpegDecoderInstrumentedTest`: ตรวจการโหลด FFmpeg native library และการรองรับ Audio MIME types ที่กำหนด พร้อมยืนยันว่าไม่มี H.264 video decoder
- สถานะ: **หนี้ที่ต้องจัดการ** — เป็น instrumentation tests ของ Browser/Player เดิม ไม่ใช่การทดสอบ RAIN Core
- เงื่อนไขนำออก: รอเจ้าของอนุมัติให้แก้ workflow/scripts ก่อน จึงค่อยแก้คำสั่งเรียก test ใน `.github/scripts/android16-smoke-test.sh` และ workflow ที่เกี่ยวข้อง แล้วจึงพิจารณาลบคลาสทดสอบเหล่านี้ ห้ามแก้ workflow/scripts หรือลบคลาสก่อนอนุมัติ
- หลักฐานจาก CI Run `48035529055`: `:app:testDebugUnitTest NO-SOURCE` — Unit Test มี 0 test (ผ่าน 0, ข้าม 0); Android Instrumentation/Smoke เป็นคนละชุดและทำงานสำเร็จ

## 9. แม่แบบรายงาน (ใช้ทุกขั้น)

1. ขั้นที่และสถานะ
2. สิ่งที่เปลี่ยน (ไฟล์ + commit)
3. หลักฐาน (CI Run ID, ผล test เป็นตัวเลข)
4. ข้อเท็จจริง / ข้อสันนิษฐาน / สิ่งที่ยังไม่ยืนยัน
5. ปัญหาที่ติดและรอบที่ใช้ (จาก Attempt Log)
6. ขั้นถัดไปและสิ่งที่ต้องขออนุมัติ

- 2026-12-08 S0.5 owner instruction #3: ยกเลิกการสร้าง tag `legacy-pre-core-0.1.9` โดยเด็ดขาด; ไม่สร้าง tag หรือ Release ใดๆ. ตรวจพบว่า `main` มี commit ใหม่หลัง SHA เดิม จึงใช้ SHA ล่าสุดก่อนบันทึกการตัดสินใจนี้เป็นจุดอ้างอิงเพิ่มเติม: `e8d14c2d2d781871334ae6327fb9e4a285025591`; branch `legacy/pre-core-0.1.9` ถูกเลื่อนไปชี้ SHA นี้ (แทน SHA เดิม `28fb4b9c90e77deb709161e961af168f2a0b55dd`). งาน S0.5b มีอยู่แล้วบน `feature/core-s05-teardown` และ Draft PR #104 จึงไม่สร้างซ้ำหรือแก้ PR; ตรวจ workflow แล้ว PR เข้า `main` เรียก Android Build เท่านั้น ไม่เรียก Signed Release Verification หรือ Phase 2 Build and Lint และไม่มีการ publish Release จาก branch/PR นี้.

- 2026-12-08 ชุดงาน #5 ขั้น 0 pre-merge audit: CI Run `48035529055` มี `:app:testDebugUnitTest NO-SOURCE` จึงมี Unit Test 0 รายการ (ผ่าน 0, ไม่ผ่าน 0, ข้าม 0); ไม่ถือเป็นหลักฐานว่ามี Unit Test ผ่านจริง. Android instrumentation test ที่คงไว้เป็นหนี้มี 2 คลาส: `Html5VideoDetectionProbeTest` (ตรวจ WebView Provider และการอ่าน/เปลี่ยนแปลง metadata ของ HTML5 Video) และ `Media3FfmpegDecoderInstrumentedTest` (ตรวจ FFmpeg native library และ Audio MIME support โดยไม่มี H.264 decoder). ห้ามลบจนกว่าเจ้าของอนุมัติการแก้ workflow/scripts ที่เรียก test เหล่านี้.
- 2026-12-08 ชุดงาน #5 ข้อยกเว้น dependency: อนุญาต Robolectric เฉพาะ testImplementation เพื่อให้ Compose UI test ทำงานบน JVM เนื่องจาก workflow ปัจจุบันห้ามแก้และไม่สามารถเพิ่ม androidTest job ใหม่ได้; ข้อยกเว้นนี้ไม่อนุญาต dependency อื่นนอก Tech Stack.
- 2026-12-08 ชุดงาน #5 release trigger audit: PR #104 เปลี่ยนไฟล์ใต้ `app/**`; หาก merge เข้า main จะ trigger `android-release.yml` ผ่าน push + path filter, ใช้ signing secrets, สร้าง/ตรวจ Signed Release APK และอัปโหลด artifact. Publish/Update GitHub Release มีเงื่อนไข tag `v*` เท่านั้น จึงไม่ทำงานจาก merge push เข้า main. พบ Release `v0.1.6`; ไม่พบ tag หรือ Release `v0.1.9` จากการตรวจ API. ข้อเสนอ: ยังไม่ merge PR #104 ในชุดงานนี้.

- 2026-12-08 ชุดงาน #5: เจ้าของสั่งให้ดำเนินงาน S1–S9 ต่อโดยสร้าง `feature/core-build` จาก S0.5 commit `380dfd66e92be93a019de18869c8a3c620d3e0b0`; ใช้คำสั่งนี้เป็นการอนุมัติให้ใช้ผล S0.5 เป็นฐานงานต่อ โดย PR #104 ยังคงเปิด Draft และไม่ merge. S0.5 CI `48035529055` มี Unit Test 0 (`NO-SOURCE`) ซึ่งบันทึกเป็นข้อจำกัดชัดเจน ไม่อ้างว่ามี unit test ผ่าน.

- 2026-12-08 S1 DONE: commit `2ddd6fadb24141faff64e9c1b9cb8ac1a1f5b584` บน `feature/core-build`; PR #105 CI Run `48046408636` สำเร็จทุก 14 ขั้น. Log ยืนยัน `:app:lint`, `:app:assembleDebug`, `:app:testDebugUnitTest` สำเร็จ (unit test script ระบุ passed on attempt 1), Android 16 emulator instrumentation/build สำเร็จ, ติดตั้ง debug APK สำเร็จ, เปิด package `com.rain.browser`, process คงอยู่ 30 วินาที และ `SMOKE_RESULT=PASS`. Artifact `rain-android-build` ID `16161813597`. ยังไม่สร้าง candidate APK สำหรับติดตั้งทับเครื่องจริง; ไม่ merge PR #105 และไม่แตะ updater/signing/workflow/scripts.

- 2026-12-08 S2 DONE: PR #105 branch `feature/core-build`, cumulative diff จาก S1 มีเพียง 4 ไฟล์ใหม่: `core/module/ModuleContract.kt`, `core/module/ModuleRegistry.kt`, `core/module/CoreModuleBindings.kt`, `test/core/module/ModuleRegistryTest.kt`; ไม่มีไฟล์อื่นเปลี่ยนใน S2. Commit `518a159cf1d1ffb3ad23e86380cfd1df4bc26450`; CI Run `48051310792` ผ่านทุก 14 ขั้น. `lint`, `assembleDebug`, `testDebugUnitTest` ผ่าน (4 test cases ตาม test source; runner ผ่าน attempt 1), Android 16 instrumentation/install-launch smoke ผ่าน `SMOKE_RESULT=PASS`. Artifact `rain-android-build` ID `16164331058`. Hilt set multibinding ถูกประกาศผ่าน `@Multibinds` เพื่อให้ set ว่างได้ และโมดูลในอนาคตจะ contribute ผ่าน `@IntoSet`; registry ทดสอบ register, duplicate ID rejection, enable/disable และ start failure isolation.

- 2026-12-08 CI Emulator Runner owner approval: เจ้าของอนุมัติให้ปรับเฉพาะกลไก CI ที่ทำให้ Android Emulator Runner ไม่จบหลัง Smoke Test ผ่าน โดยเปลี่ยนจาก `reactivecircus/android-emulator-runner@v2` เป็นสคริปต์จัดการ Emulator ภายใน RAIN; อนุญาตให้แก้ workflow/scripts เฉพาะขอบเขตนี้เท่านั้น ต้องคง API 36, Google APIs, x86_64, Pixel 2 profile, hardware acceleration, instrumentation tests, install-launch smoke, 30-second process observation และหลักฐาน diagnostics เดิมครบถ้วน ห้ามลด/ข้ามเกณฑ์, เพิ่ม timeout/retry เพื่อกลบปัญหา, แตะ updater/signing/identity/release workflow หรือสร้าง candidate APK/tag/Release; PR #105 ยังคง Draft และไม่ merge.

- 2026-12-08 CI Emulator Runner implementation (owner-approved scope): เปลี่ยนเฉพาะ `.github/workflows/android-build.yml` และเพิ่ม `.github/scripts/run-android16-emulator.sh` บน `feature/core-build`. คง API 36 / Google APIs / x86_64 / Pixel 2 / KVM acceleration / emulator options / 2 cores / 4096M RAM / 1024M heap / 6G data partition / boot wait 900s / animation scales และเรียก `.github/scripts/android16-smoke-test.sh` เดิมโดยไม่แก้; เพิ่ม emulator log ลง artifact. Commits: script `2649a1c9a89bf8d83f1e969e7d3426e18455b07f`, workflow `9e973b3a52b8bcaf5fee14e7efa150600cdf823e`. Compare จาก S3 head `0e9b113` แสดง 2 ไฟล์เท่านั้น (1 เพิ่ม, 1 แก้); ไม่มี updater, signing, app identity, release workflow, version หรือ test source เปลี่ยน. CI Run `48064531319` completed with `success`; log ยืนยัน `SMOKE_RESULT=PASS`, `Android 16 smoke test passed`, `OK: killing emulator, bye bye` และ `Android Emulator process group cleanup completed`; diagnostics artifact ID `16169062922`. ปัญหา runner hang ปิดได้ใน Attempt 1.
