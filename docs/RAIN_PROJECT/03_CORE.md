# RAIN Core — สถาปัตยกรรมและข้อกำหนด

## 1. บทบาท

Core เป็นชั้นกลางสำหรับ contracts, module registration, event/message routing และ shared platform policies เท่านั้น ไม่ใช่ที่รวม business logic ของทุก Feature

## 2. Architecture

```text
:app  (Composition Root; current single Gradle module)
 |
 +-- Core packages
 |     Contracts / Registry / Event Bus / shared policies
 |
 +-- Feature packages
       Browser / Downloader / Player / Offline
       Translate (future) / TTS (future)
```

ภาพนี้แสดง logical/package boundaries ภายใน Gradle module ปัจจุบัน ไม่ได้หมายความว่ามี Gradle subproject `:core` หรือแยก Feature Gradle modules แล้ว การแยกเป็น Gradle module ต่อ Feature ทำได้ภายหลังเมื่อขอบเขตและชื่อคงที่ โดยต้องไม่เปลี่ยน ownership/dependency rules. Feature modules ไม่เรียกกันโดยตรง และ Core ไม่เก็บรายชื่อ modules แบบ hard-coded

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

Core S1–S9 implementation/integration ถูกนำเข้า `main` เป็นส่วนหนึ่งของ B3 main integration บน commit `e5f8a2314ed30d357a2c24066eac6ff345db49df` ตามหลักฐานใน `04_BROWSER.md` §22 และ `09_STATUS.md` §32. สถานะนี้หมายถึง Core foundation ที่จำเป็นสำหรับการพัฒนา Feature modules พร้อมใช้งานในสถาปัตยกรรมปัจจุบัน ไม่ได้หมายความว่าทุก future capability หรือทุก Feature integration เสร็จแล้ว

Debug modules A–D เป็น test scaffolding สำหรับ registration, lifecycle และ failure isolation เท่านั้น ไม่ใช่ Feature จริง และต้องไม่อยู่ใน Release build.

## 7. หลักฐานและข้อจำกัด

เมื่อรายงาน Core ว่า integrated ให้ยึด exact main commit และ CI evidence ใน `09_STATUS.md` §32; ห้ามใช้ snapshot เก่าที่ระบุว่า PR #105/#106 ยัง unmerged. Core ยังคงเป็น logical/package boundary ภายใน Gradle module เดียวตามแผนปัจจุบัน ไม่ใช่การยืนยันว่ามี Gradle subproject `:core` แยกออกมาแล้ว.

## 8. เกณฑ์ตรวจรับ Core

- Module เพิ่ม/ถอดได้โดยไม่แก้ Core
- Registry รองรับ duplicate/invalid registration และ lifecycle ที่กำหนด
- Event/message มี bounded queue, timeout, cancellation และ error isolation
- ไม่มี cross-feature direct dependency
- ไม่มี sensitive request context ใน Core payload
- Unit/instrumentation tests ครอบคลุม success, failure, cancellation, timeout และ module crash
- Release build ไม่รวม debug modules


## 9. Core implementation stages (S0–S9)

| Stage | ขอบเขต |
|---|---|
| S0 | Read-only repository baseline audit |
| S0.5 | Legacy teardown while preserving updater and app entry point |
| S1 | Empty Android app foundation: Gradle, Compose, Hilt |
| S2 | Module contracts, registration and registry lifecycle |
| S3 | Core home/empty state |
| S4 | Event/message communication channel |
| S5 | Room and DataStore foundation |
| S6 | Language, logging and permission foundation |
| S7 | Test modules A/B for normal registration and communication |
| S8 | Test module C for failure isolation and module D for registration without changing Core |
| S9 | Integrated acceptance and Core boundary verification |

S1–S9 เป็น Core foundation ที่ integrate เข้า `main` แล้วตาม exact main integration commit และ evidence ที่อ้างใน §6; การเปลี่ยนแผน Browser ไม่เปิด Core stages ซ้ำ

## 10. Source lineage

- Core S1–S9 main integration: commit `e5f8a2314ed30d357a2c24066eac6ff345db49df`; see `04_BROWSER.md` §22 and `09_STATUS.md` §32 for exact evidence.
- PR #105 / #106 and their branches are historical implementation lineage, not the current integration baseline.
- ใช้ `main` exact commit และ CI evidence ล่าสุดเป็นหลักฐานสถานะ; ห้ามคัดลอก snapshot branch/PR เก่ามารายงานเป็นสถานะปัจจุบัน


## 11. B2 typed capability contract review boundary

The detailed Browser/Downloader contract proposal is maintained in `04_BROWSER.md` §§16.18–16.20. This section records only Core-level invariants; it does not add Browser or Downloader business logic to Core.

- Core transports typed, versioned request/response contracts and bounded events. It does not interpret source handles, origins, media formats, transfer states or asset ownership.
- Capability resolution is by a generic contract type/version and registered provider capability, never by hard-coded feature/module name.
- Provider registration and invocation must be lifecycle-safe: unavailable, stopping or replaced providers return typed errors; in-flight operations receive cancellation/closure during teardown.
- Request/response correlation, deadlines, cancellation and idempotency are explicit. No implicit global mutable request context.
- Contract payloads must not contain URLs, signed query strings, Cookie, Authorization, Token, Referer, raw request/response headers, credentials, arbitrary exception objects or raw server error bodies.
- Core error envelopes expose only stable contract-level codes and bounded safe diagnostics. Provider-specific exceptions are mapped before crossing the boundary.
- Large byte streams are not event payloads. Core may broker a capability/lease request, while byte transport is handled by the provider contract selected after process-topology review.
- Exact serialized size limits, timeout budgets, provider cardinality and retry policy remain OPEN until measured and Owner-reviewed.

## 12. Owner-approved B2 capability invocation decision

Owner approved the generic typed capability registry/invocation model on 2026-12-13:
- Resolve providers by stable contract ID and version, never by a hard-coded feature/module name.
- Keep Core generic: no Browser/Downloader business logic, source authorization, transfer state, file ownership or byte-stream handling.
- Preserve typed request/result envelopes, correlation, deadlines, cancellation, idempotency where applicable, provider generation and sanitized stable errors.
- ByteSourceLease bytes do not travel through Core events. The initial approved topology places Browser Host and Downloader in the same app process and uses a bounded same-process pull stream; Renderer remains isolated in a separate process.
- Exact payload/read/time limits and timeout budgets are engineering values to measure and test; this does not reopen the approved generic invocation architecture.

## 13. B2 Core architecture closeout — 2026-12-13

**B2 Core architecture contribution: COMPLETE — SPECIFICATION ONLY.** The Owner-approved generic typed provider registry/invocation model in §12 is the accepted Core-side architecture for Browser + Downloader.

Accepted invariants:
- Resolve capabilities by contract ID and version; Core does not know feature names or contain Browser/Downloader behavior.
- Preserve typed request/result, correlation, deadline, cancellation, idempotency where applicable, provider generation and sanitized errors.
- Core does not own source authorization, transfer/task state, file/asset ownership or byte streams.
- Browser Host and Downloader initially share the app process; the Renderer remains isolated; bounded same-process ByteSourceLease bytes do not pass through Core events.

Implementation status remains **NOT STARTED**. Exact payload/read/time limits, timeout budgets and provider cardinality are measured engineering parameters for later implementation and tests; they do not reopen the accepted B2 architecture. No Core source implementation, build change, dependency change or runtime PASS is claimed here.

 
## 14. Reverse Engineering boundary for Core and module contracts

Reference study may inform how RAIN structures capability boundaries, event delivery, process supervision, lifecycle, backpressure and failure isolation. It must not cause Core to learn Browser/Downloader/Player module internals or maintain a module list. Core remains a thin, typed contract/event hub; feature modules retain their own state and implementation.

For every Phase that changes or consumes a Core contract, inspect the corresponding reference IPC/event/capability paths in both required archives and compare them with the current RAIN contract and threat model. Record exact reference paths and limitations, then design a RAIN-specific contract. Do not copy reference payloads or transport assumptions blindly. Existing bans on credentials and sensitive request headers in Core payloads, direct feature-to-feature dependencies, and unbounded data remain unchanged.

The governing phase matrix and evidence record are in `04_BROWSER.md §25`; contract acceptance is in `10_QUALITY.md §21`. Study does not authorize contract changes or source/dependency reuse without the applicable Owner approval.
