# RAIN 1.0.0 — HUB Architecture

## เป้าหมาย
สร้าง HUB กลางที่ทำให้โมดูลของ RAIN ลงทะเบียน เริ่ม/หยุด และสื่อสารกันผ่าน Contracts ได้ โดยไม่ผูก Implementation ของโมดูลเข้าหากัน

## โครงสร้าง
- `:app` — Composition Root: สร้าง HUB และลงทะเบียนโมดูล
- `:core:contracts` — สัญญากลาง เช่น Module, Context, Service และ Event
- `:core:hub` — ลงทะเบียน ตรวจ Dependency จัดลำดับ และควบคุม Lifecycle
- `:feature:store` — สร้างใน Phase Store เป็นคลังข้อมูลกลางพร้อมสิทธิ์รายโมดูล
- `:feature:*` — โมดูลความสามารถแต่ละส่วน

## กติกาการเชื่อมต่อ
1. โมดูล implement `RainModule` และประกาศ ID, version และ dependencies
2. แอปลงทะเบียนโมดูลกับ `RainHub` ก่อนเรียก `start()`
3. HUB ปฏิเสธ ID ซ้ำ, dependency ที่หายไป และ dependency cycle
4. HUB เรียก `onCreate` ทุกโมดูลตาม dependency order ก่อน แล้วจึงเรียก `onStart`
5. โมดูลเปิดเผย Service ผ่าน `ServiceRegistrar` และระบุ consumer ที่ได้รับอนุญาต
6. โมดูลเรียก Service ผ่าน resolver ที่จำกัดสิทธิ์ตาม Module ID; owner เข้าถึง Service ของตนเองได้
7. Event ส่งผ่าน EventBus กลางผ่าน Contracts
8. เมื่อเริ่มโมดูลล้มเหลว HUB rollback โมดูลที่สร้างไปแล้วตามลำดับย้อนกลับ
9. การหยุดระบบทำงานย้อนลำดับ dependency

## ขอบเขตความปลอดภัย
- ไม่ให้โมดูลเข้าถึง Service ทุกตัวโดยอัตโนมัติ
- Service เป็น deny-by-default; ต้องระบุ consumer ชัดเจน
- Store จะมี permission matrix และขอบเขตข้อมูลแยกตามโมดูลใน Store Specification ก่อนสร้าง Store
- Contracts ไม่เก็บ Business Logic ของ Browser, Download, Player หรือ Offline
- โมดูลไม่เรียกฐานข้อมูลหรือไฟล์ภายในของโมดูลอื่นโดยตรง

## เทคโนโลยี
- Kotlin และ Gradle multi-project
- Android Library modules สำหรับ Contracts และ HUB
- ประกอบ Dependency แบบ explicit ใน `:app` ก่อน ไม่เพิ่ม DI framework โดยไม่จำเป็น
- ใช้ Android SDK/ไลบรารีที่มีอยู่ก่อน ไม่เพิ่มบริการเสียเงิน

## โครงสร้างระยะแรก
```
:app
 └── :core:hub
      └── :core:contracts
```

## เกณฑ์ตรวจรับ
- ลงทะเบียนโมดูลและปฏิเสธ ID ซ้ำ
- ปฏิเสธ dependency ที่ไม่มีและ dependency cycle
- เริ่มโมดูลตามลำดับ dependency และหยุดย้อนลำดับ
- Service เข้าถึงได้เฉพาะ owner และ consumer ที่อนุญาต
- Event ส่งผ่าน EventBus ได้
- Lifecycle failure ทำให้ rollback โมดูลที่เริ่มไปแล้ว
- `:app` ประกอบ HUB ได้โดยไม่ย้าย Business Logic ของ Feature เข้า Core

## ข้อกำหนดที่ต้องรักษา
การเพิ่มโมดูลต้องไม่เปลี่ยน Application ID, Keystore, Signing Certificate หรือ Release Workflow และต้องรักษาความสามารถในการอัปเดตทับแอปเดิม
