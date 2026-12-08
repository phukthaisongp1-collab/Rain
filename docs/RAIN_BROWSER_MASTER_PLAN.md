# RAIN Browser

# Master Development Plan v1.0.0 — Revised Edition

**สถานะเอกสาร: Pending CEO Approval**

| รายการ | ข้อมูล |
|---|---|
| Project | RAIN Browser |
| Development Approach | Greenfield Rewrite |
| Target Version | 1.0.0 |
| Base Version | 0.1.9 |
| Base versionCode | 10 |
| Architecture | Hub and Spoke |
| Document | Master Development Plan |
| สถานะการพัฒนา | ยังไม่เริ่ม |

## 1. วัตถุประสงค์และหลักการโครงการ

สร้าง RAIN Browser ใหม่ทั้งหมดจากศูนย์ โดยไม่ย้ายโค้ดเดิมมาเป็นฐานของระบบใหม่ เพื่อสร้างระบบที่มีโครงสร้างชัดเจน แยกความรับผิดชอบได้จริง ทดสอบแยกส่วนได้ และขยายได้โดยไม่ทำให้ระบบเดิมเสียหาย

หลักการ:
- Greenfield Rewrite ไม่ใช่การนำโค้ดเก่ามาเปลี่ยนชื่อหรือแยกเป็นโมดูล
- ออกแบบสถาปัตยกรรมก่อนพัฒนา
- ทุก Feature มีขอบเขตความรับผิดชอบชัดเจน
- หลีกเลี่ยงการพึ่งพา Implementation ระหว่าง Feature โดยตรง
- ทุก Phase มีผลส่งมอบและหลักฐานตรวจสอบ
- ไม่เพิ่มฟีเจอร์นอกเหนือจาก Scope ที่อนุมัติ
- ใช้บริการและเครื่องมือฟรีตามข้อกำหนดโครงการ

## 2. Product Scope และ MVP

### 2.1 ความสามารถของ Version 1.0.0

| ระบบ | ขอบเขต | สถานะ |
|---|---|---|
| Browser | เปิดเว็บไซต์และจัดการแท็บ | MVP |
| Download | ดาวน์โหลดและจัดการสถานะไฟล์ | MVP |
| Player | เล่นไฟล์สื่อที่รองรับ | MVP |
| Offline Library | เข้าถึงไฟล์และเนื้อหาที่บันทึกไว้ | MVP |
| Translate | ระบบแปลภาษา | Post-MVP |
| TTS | อ่านข้อความออกเสียง | Post-MVP |

Acceptance Criteria ของแต่ละระบบจะจัดทำใน Product Specification และ Module Specification ก่อนเริ่มพัฒนาระบบนั้น

### 2.2 Non-goals

สิ่งที่ไม่อยู่ใน Version 1.0.0:
- ไม่พัฒนาระบบ VPN หรือระบบปลดบล็อกเว็บไซต์ภายในแอป
- ไม่ข้าม DRM หรือระบบยืนยันตัวตนของเว็บไซต์
- ไม่มีระบบบัญชีผู้ใช้
- ไม่มี Cloud Sync
- ไม่รวม Translate และ TTS ใน MVP
- ไม่เพิ่มฟีเจอร์อื่นโดยไม่ได้รับอนุมัติ

## 3. สถาปัตยกรรมระบบ

### 3.1 Architecture Overview

ใช้ Hub and Spoke Architecture โดยมี `:app` และ `:core` เป็นศูนย์กลางตามหน้าที่ที่แตกต่างกัน

- `:app` — Application Composition Root: Application Startup, Lifecycle, Module Assembly, Contracts และ Registration
- `:core` — Shared Architecture: Contracts, Interfaces, Events, Models, Policies และ Feature Integration
- Feature Modules เป้าหมายตามแนวคิด: `:feature-browser`, `:feature-download`, `:feature-player`, `:feature-offline`, `:feature-translate`, `:feature-tts`

ภาพแนวคิดระดับระบบ ไม่ใช่รายการโมดูลที่อนุมัติให้สร้างทั้งหมดในทันที

### 3.2 หน้าที่ของส่วนกลาง

**`:app`**
- ประกอบระบบทั้งหมด
- จัดการ Application Lifecycle
- ลงทะเบียน Feature Modules
- จัดการการเริ่มต้นและการปิดระบบ
- เชื่อม Implementation เข้ากับ Contracts

**`:core`**
- กำหนด Interfaces และ Contracts
- กำหนด Shared Models และ Events
- กำหนด Error Contracts
- กำหนด Policies และข้อกำหนดการสื่อสาร
- ไม่เป็นที่เก็บ Business Logic ของ Feature

### 3.3 Core Governance

ป้องกันไม่ให้ Core กลายเป็น God Module ห้ามนำ Business Logic เฉพาะของ Feature เข้า Core เช่น Download Queue Logic, Video Decoding Logic, Player Business Logic และ Browser Business Logic

ใน Phase Architecture ต้องพิจารณาว่า Core ควรแยกเป็นส่วนย่อยหรือไม่ เช่น:
- `:core:contracts`
- `:core:models`
- `:core:ui`
- `:core:network`
- `:core:testing`

รายการเหล่านี้ยังเป็นข้อเสนอ ไม่ใช่การกำหนดโครงสร้างตายตัว

### 3.4 Dependency Rules

- Feature Module ไม่พึ่งพา Implementation ของ Feature อื่นโดยตรง
- การสื่อสารข้าม Feature ต้องผ่าน Contracts
- `:app` ทำหน้าที่ประกอบระบบ ไม่ควรกลายเป็นที่รวม Business Logic
- การใช้ Central Services ต้องผ่าน API และ Ownership ที่กำหนดไว้
- การถอด Feature หนึ่งต้องไม่ทำให้ Feature ที่เหลือ Compile ไม่ผ่าน

### 3.5 Module Registration และ Dependency Injection

ใน Architecture Blueprint ต้องเลือกแนวทางที่เหมาะสมจาก Hilt Multibindings, Koin, Manual Dependency Injection หรือ Service Locator และกำหนด Registration, Service Discovery, Feature Availability, Fallback และ No-op Implementation

ตัวอย่าง: เมื่อไม่มี Player โมดูล Browser ต้องไม่ Crash และต้องจัดการสถานะ Feature ที่ไม่พร้อมใช้งานตาม Contract

## 4. Data Continuity และ Migration Strategy

**Critical Requirement:** การสร้างระบบใหม่ต้องไม่ทำให้ข้อมูลผู้ใช้สูญหายโดยไม่มีการตัดสินใจจากเจ้าของโครงการ

### 4.1 Legacy Data Inventory

สำรวจข้อมูลใน 0.1.9 ก่อนตัดสินใจ ได้แก่:
- Bookmarks
- Browsing History
- Download Records
- Downloaded Files
- Offline Library
- Browser Settings
- Cookies และ Session Data
- Private Folder
- Database
- SharedPreferences

ระบุแหล่งจัดเก็บ รูปแบบ ความสัมพันธ์ และข้อจำกัดในการเข้าถึงของข้อมูลแต่ละประเภท

### 4.2 Migration Decision

เสนอแนวทางแยกตามประเภทข้อมูลให้ CEO อนุมัติ:

| แนวทาง | ความหมาย |
|---|---|
| Reuse Existing Schema | ใช้โครงสร้างข้อมูลเดิม |
| One-time Migration | ย้ายข้อมูลเข้าสู่โครงสร้างใหม่ครั้งเดียว |
| Reset / Deprecate | เริ่มข้อมูลใหม่โดยต้องได้รับอนุมัติ |

ห้ามถือว่าการเขียนระบบใหม่เป็นเหตุผลเพียงพอในการลบข้อมูลเดิม

### 4.3 Migration Design

ต้องออกแบบ One-shot หรือ Lazy Migration, Migration Versioning, Backup และ Recovery, Quarantine สำหรับข้อมูลเสียหาย, การป้องกัน Migration ซ้ำ, การป้องกันข้อมูลเก่าและใหม่ปะปน และการจัดการความล้มเหลวระหว่าง Migration

### 4.4 Migration Testing

ต้องครอบคลุมข้อมูลเดิมครบถ้วน, ข้อมูลบางส่วนสูญหาย, Database เสียหาย, Migration ถูกขัดจังหวะ, เปิดแอปซ้ำหลัง Migration, อัปเดตซ้ำโดยไม่เกิดข้อมูลซ้ำ และการเข้าถึงไฟล์ดาวน์โหลดเดิม

ต้องทำ Data Migration Dry Run จาก 0.1.9 ไปยัง Candidate บนอุปกรณ์จริงในช่วง Acceptance ก่อนเผยแพร่

## 5. Product Design และ UI/UX

ก่อนพัฒนา UI จริง ต้องจัดทำ Product Design Specification โดยมี:
- Screen Inventory
- UI Design Specification
- Navigation Flow
- Interaction States
- Component Design System
- Typography และ Color System
- Responsive Layout
- Loading / Empty / Error States
- Accessibility Specification

กำหนดการรองรับ TalkBack, Font Scaling, Color Contrast, Touch Target และ Accessibility Labels ต้องผ่านการอนุมัติ Design Specification ก่อนเริ่มพัฒนา UI จริง

## 6. Browser Engine และ Technology Stack

### 6.1 Browser Engine Decision

ตัดสินใจใน Architecture Blueprint ระหว่าง Android WebView และ Custom Chromium-based Engine โดยพิจารณาความสามารถ ค่าใช้จ่าย การบำรุงรักษา ข้อจำกัด Android และความปลอดภัย

หากเลือก WebView ต้องกำหนด WebView Security, WebView Update Policy, Cookie Management, Tab Management, Web Permission Handling, Download Integration, Media Playback Integration, Browser Compatibility และ Security Update Strategy

### 6.2 Technology Stack

จัดทำ Tech Stack Proposal และอนุมัติก่อนเริ่ม Project Foundation:

| หมวด | ประเด็นที่ต้องเลือก |
|---|---|
| Language | Kotlin / Java |
| UI | Compose / Views / Hybrid |
| DI | Hilt / Koin / Manual |
| Async | Coroutines / Flow |
| Database | Room / Other |
| Preferences | DataStore / Other |
| Media | Media3 / Other |
| Networking | Library และแนวทางใช้งาน |
| Build | Gradle และ Plugin Versions |
| Testing | Unit / Integration / Instrumentation |

กำหนด `minSdk`, `targetSdk`, `compileSdk` และเหตุผลด้าน Android Compatibility ยังไม่ถือว่าตัวเลือกใดเป็นข้อสรุปจนกว่า CEO จะอนุมัติ

## 7. Download, Player และ Offline Policy

### 7.1 Cross-Feature Contracts

กำหนด Contracts สำหรับ Download และ Player ตั้งแต่ Architecture Design ครอบคลุม Download Complete Event, File Availability, File Metadata, MIME Type, File Access Permission, Playback Request, Partial Download Handling และ Error Handling

ต้องตัดสินใจว่า Player รับไฟล์ทันทีหลัง Download เสร็จได้อย่างไร และจัดการไฟล์ที่ยังดาวน์โหลดไม่เสร็จอย่างไร

### 7.2 Offline Policy

จัดทำ Offline Policy โดยกำหนด Internal / External / App-specific Storage, Storage Quota, File Retention, Automatic Cleanup, Manual Deletion, File Access Permission, Legacy File Compatibility และ Offline Data Migration

### 7.3 Offline Scope

**MVP Offline**
- เข้าถึงไฟล์ที่ดาวน์โหลดไว้
- เข้าถึงเนื้อหาที่บันทึกไว้ตามรูปแบบที่อนุมัติ
- ใช้งานไฟล์โดยไม่ต้องเชื่อมต่ออินเทอร์เน็ต

**Future Offline**
- Full Page Archive
- PWA-like Offline
- Service Worker Support ตามความสามารถของ Engine

ไม่เพิ่ม Full Offline เข้า MVP โดยไม่ได้รับอนุมัติ

## 8. Privacy, Security และ Permission Policy

จัดทำ Security & Privacy Specification ก่อนพัฒนา Feature ที่เกี่ยวข้องกับข้อมูลผู้ใช้หรือการสื่อสารเครือข่าย ครอบคลุม:
- Permission ที่จำเป็น
- Storage Access
- Notification Permission
- Microphone Permission สำหรับอนาคต
- Foreground Service Types
- Data-at-rest Protection
- Network Security Configuration
- Third-party SDK Policy
- Data Collection Policy
- Data Transmission Policy

กำหนดให้ชัดว่าข้อมูลใดเก็บในเครื่อง ข้อมูลใดส่งออก และส่งไปยังระบบใด

ข้อกำหนดความปลอดภัยพื้นฐาน:
- ไม่ส่ง Cookie หรือ Authorization ข้าม Origin
- ไม่ลดระดับการตรวจสอบ Checksum เพื่อให้ผ่าน
- ไม่ Bypass DRM
- ไม่ข้ามระบบยืนยันตัวตนหรือข้อจำกัดด้านความปลอดภัยของเว็บไซต์
- ไม่ส่งข้อมูลผู้ใช้โดยไม่มีนโยบายและเหตุผลที่อนุมัติ

## 9. Development Workflow และ CI/CD

ใช้กระบวนการพัฒนาแบบแยกโมดูลก่อนประกอบระบบ

### 9.1 Module CI

CI ระดับโมดูลต้องทำงานได้โดยไม่พึ่ง Emulator ในงานพื้นฐาน:

| รายการ | การตรวจสอบ |
|---|---|
| Build | ตรวจ Compile และ Build |
| Lint | ตรวจคุณภาพและรูปแบบโค้ด |
| Unit Test | ตรวจ Logic ภายในโมดูล |
| Contract Test | ตรวจการทำงานตาม Contracts |
| Dependency Check | ตรวจข้อกำหนดการพึ่งพา |

### 9.2 Integration CI

ใช้ Emulator สำหรับการทดสอบที่ต้องอาศัย Android Runtime หรือ UI จริง ต้องตรวจ Emulator Configuration, KVM Availability และสิทธิ์ใน CI Environment, Instrumentation Tests, Cross-Module Integration, Application Startup และ Feature Availability

ไม่กำหนดให้ทุกการทดสอบต้องใช้ Emulator หากตรวจสอบด้วยวิธีอื่นได้

### 9.3 Architecture Enforcement

ต้องมีการตรวจสอบอัตโนมัติ:
- Gradle Dependency Rules
- API / Implementation Visibility
- Architecture Tests หรือ Custom Lint ตามความเหมาะสม
- Contract Tests
- Module Isolation Tests
- Module Removal Tests

เป้าหมายคือพิสูจน์ว่าโครงสร้างแยกกันจริง ไม่ใช่เพียงซ่อนปุ่มบน UI

### 9.4 CI Evidence

ทุกโมดูลต้องเก็บ Build Result, Lint Result, Unit Test Result, Contract Test Result, Dependency Report, Commit ที่ทดสอบ และ Workflow Run

## 10. Master Execution Phases

### Phase 0 — Project Initialization & Legacy Reference

เตรียมโครงการใหม่โดยไม่ย้ายโค้ดเดิม

งานหลัก:
- ตรวจสอบสถานะ Repository และ Release Workflow
- เก็บข้อมูล Legacy Version 0.1.9 สำหรับอ้างอิง
- ตรวจสอบข้อกำหนด Application ID และ Signing
- จัดทำ Legacy Data Inventory เบื้องต้น
- รวบรวมบทเรียน ข้อจำกัด และสถานการณ์ที่เคยพบ
- กำหนดแนวทางจัดเก็บเอกสารและหลักฐานโครงการ

ผลส่งมอบ: Project Initialization Report, Legacy Reference Document, Initial Data Inventory และ Existing Release Constraint Report

ขอบเขต: ยังไม่ย้ายโค้ด ไม่ลบของเดิม และไม่เปลี่ยน Release Workflow

### Phase 1 — Product Requirements & Design

กำหนดว่าผลิตภัณฑ์ต้องทำอะไรและมีหน้าตาอย่างไร

งานหลัก:
- ยืนยัน Product Scope และ MVP
- จัดทำ Acceptance Criteria ระดับ Feature
- กำหนด Non-goals
- กำหนด Data Continuity และ Migration Decisions
- จัดทำ Offline Policy
- จัดทำ UI/UX Design Specification
- กำหนด Privacy และ Product Requirements เบื้องต้น

ผลส่งมอบ: Product Requirements Document, MVP Acceptance Criteria, Data Strategy, Offline Policy, UI/UX Specification และ Product Approval

Gate: ต้องได้รับอนุมัติขอบเขตผลิตภัณฑ์ก่อนออกแบบสถาปัตยกรรมขั้นสุดท้าย

### Phase 2 — Architecture & Technical Blueprint

กำหนดวิธีสร้างระบบก่อนเขียนโค้ด

งานหลัก:
- กำหนดหน้าที่ `:app` และ `:core`
- กำหนด Feature Boundaries
- กำหนด Core Governance
- ตัดสินใจ Core Decomposition
- กำหนด Contracts และ Events
- กำหนด Dependency Rules
- ออกแบบ Module Registration และ DI
- ตัดสินใจ Browser Engine
- จัดทำ Tech Stack Proposal
- ออกแบบ Download / Player / Offline Contracts
- กำหนด Security และ Permission Architecture
- กำหนด Architecture Enforcement

ผลส่งมอบ: Architecture Blueprint, Technical Stack Decision, Contract Design, Dependency Graph, Security Architecture และ Architecture Approval

Gate: ห้ามสร้าง Foundation โดยอาศัยตัวเลือกทางสถาปัตยกรรมที่ยังไม่ได้รับอนุมัติ

### Phase 3 — Project Foundation & CI Setup

สร้างโครงสร้างโครงการใหม่

งานหลัก:
- ตั้งค่า Android Project และ Gradle
- สร้าง `:app` และ `:core` ตาม Blueprint
- เตรียมระบบ Module Registration
- เตรียม Contracts และ Manager Foundation
- เตรียม Dependency Injection
- ตั้งค่า CI สำหรับ Build, Lint และ Unit Tests
- ตั้งค่า Architecture Enforcement
- ตรวจสอบ Build จาก Clean Environment

ผลส่งมอบ: Working Project Foundation, Initial CI Pipeline, Architecture Enforcement Evidence และ Foundation Build Report

Gate: โครงสร้างพื้นฐานต้อง Build ผ่านก่อนเริ่มพัฒนา Feature

### Phase 4 — Feature Module Development

พัฒนาโมดูลตามลำดับและ Dependency ที่อนุมัติ

โมดูล MVP: Browser, Download, Player และ Offline Library; Translate และ TTS เป็นงาน Post-MVP

แต่ละโมดูลต้องมี Module Specification, Approved Acceptance Criteria, Implementation, Unit Tests, Contract Tests, Dependency Verification และ Module CI Evidence

ผลส่งมอบ: Feature Modules ที่ผ่านเกณฑ์ และ Module Completion Reports

Gate: ต้องผ่านเกณฑ์ของโมดูลปัจจุบันก่อนเริ่มโมดูลถัดไป เว้นแต่ Dependency Plan อนุมัติให้ทำงานคู่ขนาน

### Phase 5 — System Integration

ประกอบระบบทั้งหมดเข้าด้วยกัน

งานหลัก:
- เชื่อม Feature ผ่าน Contracts
- ตรวจสอบ Download ↔ Player
- เชื่อม Offline กับระบบจัดเก็บ
- ตรวจสอบ Module Registration
- ตรวจสอบ Fallback และ No-op
- ทดสอบ Module Removal
- ตรวจสอบ Application Lifecycle
- ตรวจสอบการทำงานร่วมกันของระบบ

ผลส่งมอบ: Integrated Application, Integration Test Report, Module Isolation Report และ Dependency Verification Report

Gate: ระบบต้องผ่าน Integration Criteria ก่อนเข้าสู่ System QA

### Phase 6 — System QA & Security Verification

ตรวจสอบคุณภาพและความปลอดภัยทั้งระบบ

งานหลัก: Full Build, Unit / Contract / Integration Tests, Regression Tests, Security Tests, Permission Tests, Data Integrity Tests, Migration Tests ในสภาพแวดล้อมทดสอบ, Performance และ Stability Tests และ Compatibility

ผลส่งมอบ: System QA Report, Security Report, Data Integrity Report, Defect Report และ Release Readiness Assessment

Gate: ไม่มี Critical Defect ที่ยังไม่ได้รับการแก้ไขหรือมีข้อยกเว้นที่ CEO อนุมัติ

### Phase 7 — Release Candidate & Device Acceptance

เตรียม Candidate สำหรับตรวจสอบบนอุปกรณ์จริง

งานหลัก:
- กำหนด Version `1.0.0`
- กำหนด versionCode ที่สูงกว่า 10
- ตรวจสอบ Application ID
- ตรวจสอบ Keystore และ Signing Certificate
- ตรวจสอบ SHA-256
- ตรวจสอบ APK และ Release Compatibility
- ทดสอบติดตั้งอัปเดตทับ 0.1.9
- ทดสอบข้อมูลเดิมและ Migration
- ทดสอบการเปิดใช้งานหลังอัปเดต
- ตรวจสอบการไม่ต้องถอนแอปและไม่ต้องล้างข้อมูล

ผลส่งมอบ: Release Candidate, Signing Verification Report, APK Verification Report, Device Acceptance Report และ Final Approval Package

Gate: ต้องได้รับอนุมัติจาก CEO ก่อนเผยแพร่ Official APK

## 11. Release และ Version Compatibility

เป้าหมายคือ RAIN Browser 1.0.0 สามารถอัปเดตทับ Version 0.1.9 ได้

| รายการ | ข้อกำหนด |
|---|---|
| Application ID | ต้องเหมือนเดิม |
| Keystore | ต้องใช้ของเดิม |
| Signing Certificate | ต้องตรงกับแอปเดิม |
| Base versionCode | 10 |
| Target versionName | 1.0.0 |
| Target versionCode | มากกว่า 10 |
| Uninstall ก่อนอัปเดต | ไม่อนุญาตให้เป็นขั้นตอนบังคับ |
| Clear App Data | ไม่อนุญาตให้เป็นขั้นตอนบังคับ |
| Release Workflow | รักษาของเดิม |

การเปลี่ยนแปลง Database หรือ Data Storage ต้องผ่าน Data Strategy และ Migration Approval ก่อนนำมาใช้จริง

การตรวจสอบความเข้ากันได้ของ APK ต้องเริ่มตั้งแต่ช่วง Foundation โดยใช้การตรวจสอบที่ไม่กระทบแอปที่ติดตั้งอยู่ และทดสอบติดตั้งทับบนอุปกรณ์จริงในช่วง Acceptance

## 12. Project Documentation & Traceability

ต้องมีเอกสารกลางสำหรับควบคุมโครงการ:

| เอกสาร | หน้าที่ |
|---|---|
| Master Development Plan | แผนหลักของโครงการ |
| Product Requirements | ข้อกำหนดผลิตภัณฑ์ |
| Architecture Blueprint | สถาปัตยกรรมระบบ |
| Technical Decisions | บันทึกการตัดสินใจด้านเทคนิค |
| Security & Privacy Policy | นโยบายความปลอดภัย |
| Data Strategy | การจัดการข้อมูล |
| Module Specifications | ข้อกำหนดแต่ละโมดูล |
| Test Strategy | แนวทางทดสอบ |
| CI Evidence | หลักฐานการตรวจสอบ |
| Release Report | รายงาน Candidate และการส่งมอบ |

ทุกการเปลี่ยนแปลงที่มีผลต่อ Architecture, Data, Security หรือ Release ต้องบันทึกเหตุผล ผู้อนุมัติ และผลกระทบ

## 13. Definition of Done

โครงการจะถือว่าผ่านเมื่อ:
- Product Scope และ MVP ผ่านการอนุมัติ
- Architecture Blueprint ได้รับอนุมัติและนำไปใช้จริง
- `:app` และ `:core` มีขอบเขตความรับผิดชอบชัดเจน
- Feature Modules แยกกันได้จริง
- Dependency Rules ผ่านการตรวจสอบอัตโนมัติ
- Module Removal Tests ผ่าน
- Feature Modules ผ่านเกณฑ์ CI
- Integration Tests ผ่าน
- System QA และ Security Verification ผ่าน
- Data Strategy และ Migration Tests ผ่านตามขอบเขตที่อนุมัติ
- Candidate มี Application ID และ Signing ที่ถูกต้อง
- ทดสอบอัปเดตทับ 0.1.9 บนอุปกรณ์จริงผ่าน
- เอกสารและหลักฐานส่งมอบครบ
- CEO อนุมัติการส่งมอบขั้นสุดท้าย

## 14. Governance และ Approval Gates

| ผู้รับผิดชอบ | หน้าที่ |
|---|---|
| CEO | อนุมัติ Scope, Architecture, Data Strategy และ Release |
| Project Manager | วางแผน จัดทำ Specification และติดตามผล |
| Developer | วิเคราะห์ เขียนโค้ด ทดสอบ และส่งหลักฐานตาม Specification |

การอนุมัติที่จำเป็น:
- Gate 0: อนุมัติการเตรียมโครงการ
- Gate 1: อนุมัติ Product Requirements และ MVP
- Gate 2: อนุมัติ Architecture และ Technical Decisions
- Gate 3: อนุมัติ Project Foundation
- Gate 4: อนุมัติ Specification ของแต่ละโมดูล
- Gate 5: อนุมัติ Integration
- Gate 6: อนุมัติ QA Results
- Gate 7: อนุมัติ Release Candidate และการเผยแพร่

ไม่มีการถือว่าการอนุมัติ Phase หนึ่งเป็นการอนุมัติการเปลี่ยนแปลงทุกอย่างใน Phase ถัดไปโดยอัตโนมัติ

## 15. ข้อกำหนดที่ห้ามละเมิด

- ไม่ย้ายโค้ด Legacy มาเป็นฐานของระบบใหม่
- ไม่เปลี่ยน Application ID
- ไม่เปลี่ยน Android Keystore
- ไม่เปลี่ยน Signing Certificate
- ไม่เปลี่ยน Release Workflow โดยไม่ได้รับอนุมัติ
- ไม่ Merge PR ที่ค้างอยู่เอง
- ไม่เผยแพร่ Official APK โดยไม่ได้รับอนุมัติ
- ไม่ลบหรือ Reset ข้อมูลผู้ใช้โดยไม่ได้รับอนุมัติ
- ไม่ลดระดับ Security เพื่อให้ Build หรือ Test ผ่าน
- ไม่เพิ่มบริการเสียเงิน
- ไม่พัฒนา Feature โดยไม่มี Specification ที่อนุมัติ
- ไม่ข้าม Approval Gate

## 16. สิ่งที่ยังไม่กำหนดใน Master Plan

รายละเอียดต่อไปนี้จะจัดทำเป็นเอกสารแยกเมื่อถึงขั้นตอนที่เกี่ยวข้อง:
- โครงสร้างไฟล์ภายในโมดูล
- รายละเอียด Manager และ Components
- API และ Interface รายตัว
- Database Schema
- Module Registration Implementation
- UI Component รายหน้าจอ
- Browser Engine Configuration
- Test Cases ราย Feature
- Download / Player / Offline Implementation
- Translate และ TTS Specifications

การแยกเอกสารมีวัตถุประสงค์เพื่อให้ Master Plan ควบคุมภาพรวม ส่วนเอกสารย่อยควบคุมรายละเอียดการปฏิบัติงาน

## 17. สรุปสถานะเอกสาร

**RAIN Browser 1.0.0 — Pending CEO Approval**

| รายการ | สถานะ |
|---|---|
| Master Plan | Revised v1.0.0 |
| Product Scope | MVP Defined — Pending Approval |
| Architecture | Blueprint Pending |
| Module Specifications | จัดทำภายหลัง |
| Repository Changes | ยังไม่มี (ก่อนการนำเอกสารฉบับนี้ขึ้น Repository) |
| Code Development | ยังไม่เริ่ม |

Master Plan ฉบับนี้นำข้อเสนอ v1.0.1 มาบูรณาการเป็นแผนดำเนินโครงการ ตั้งแต่ Product, Architecture, Data, Security, CI/CD ไปจนถึง Release Acceptance โดยไม่บังคับให้เขียนรายละเอียดโมดูลย่อยทั้งหมดตั้งแต่ต้น

เรื่องที่ยังต้องให้ CEO ตัดสินใจใน Phase ที่เกี่ยวข้อง ได้แก่ Data Migration, Browser Engine, Tech Stack และ Core Decomposition

**ขั้นตอนถัดไป:** ให้ CEO ตรวจและอนุมัติ Master Plan ฉบับนี้ก่อน จากนั้นจึงเริ่ม Phase 0 ตามขอบเขตที่อนุมัติ โดยการนำเอกสารขึ้น Repository ไม่ถือเป็นการอนุมัติแผนหรืออนุญาตให้เริ่มพัฒนา
