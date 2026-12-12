# RAIN Core — สถาปัตยกรรมและข้อกำหนด

## 1. บทบาท

Core เป็นชั้นกลางสำหรับ contracts, module registration, event/message routing และ shared platform policies เท่านั้น ไม่ใช่ที่รวม business logic ของทุก Feature

## 2. Architecture

```text
:app  (Composition Root)
 |
 +-- :core  (Contracts / Registry / Event Bus)
       |
       +-- Browser Module
       +-- Downloader Module
       +-- Player Module
       +-- Offline Module
       +-- Translate Module (future)
       +-- TTS Module (future)
```

ภาพนี้อธิบาย dependency ผ่าน contracts เท่านั้น Feature modules ไม่เรียกกันโดยตรง และ Core ไม่เก็บรายชื่อ modules แบบ hard-coded

## 3. ข้อกำหนดหลัก

- `:app` ประกอบ dependencies และเลือก modules ที่จะติดตั้ง
- `:core` กำหนด interface, event envelope, registry lifecycle และ permission boundary
- Module ลงทะเบียนผ่าน registry/DI multibinding โดย Core ไม่ต้องรู้ชื่อ module
- การส่งข้อมูลต้องมี type, version, origin/provenance, lifecycle และ bounded payload
- Event/Message ต้องรองรับ cancellation, timeout, error isolation และ backpressure
- ไม่ส่ง Cookie, Authorization, Token, Referer, request headers หรือ credentials ผ่าน Core
- ไม่ให้ module ใดอ่านฐานข้อมูลภายในของอีก module โดยตรง
- Data ownership อยู่ที่ module เจ้าของข้อมูล; ใช้ contract/API สำหรับการเข้าถึง

## 4. Tech Stack

Kotlin, Jetpack Compose, Gradle, Hilt + KSP, Coroutines/Flow, Room, DataStore, JUnit, AndroidX Test และ GitHub Actions

## 5. การแบ่ง Module

เริ่มจาก packages ภายใน Gradle module เดียวก่อน แยกเป็น Gradle module ต่อ Feature เมื่อชื่อและขอบเขตชัดเจน ห้ามสร้าง module list hard-coded ใน Core

## 6. สถานะงาน Core

S1–S9 และ Debug modules A–D มีรายงานว่าเสร็จในสายงาน Core build/integration แต่ PR #105 (`feature/core-build`) และ PR #106 (`integration/core-s1-s9`) ยังเป็น Draft / Unmerged ตาม snapshot เอกสารนี้ จึงห้ามกล่าวว่า merge เข้า main แล้ว

Debug modules A–D ใช้ทดสอบ registration, lifecycle และ failure isolation เท่านั้น ไม่ใช่ Feature จริงและต้องไม่อยู่ใน Release build

## 7. หลักฐานและข้อจำกัด

สถานะ DONE ต้องตรวจ commit และ CI ของ exact head อีกครั้งก่อนใช้อ้างอิงการรวมงานจริง PR #105/#106 และ branch history เป็นแหล่งหลักฐาน ไม่ใช่ main baseline

## 8. เกณฑ์ตรวจรับ Core

- Module เพิ่ม/ถอดได้โดยไม่แก้ Core
- Registry รองรับ duplicate/invalid registration และ lifecycle ที่กำหนด
- Event/message มี bounded queue, timeout, cancellation และ error isolation
- ไม่มี cross-feature direct dependency
- ไม่มี sensitive request context ใน Core payload
- Unit/instrumentation tests ครอบคลุม success, failure, cancellation, timeout และ module crash
- Release build ไม่รวม debug modules
