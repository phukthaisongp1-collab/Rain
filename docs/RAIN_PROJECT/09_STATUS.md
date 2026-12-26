# RAIN — สถานะงานปัจจุบันและผลตรวจ Repository

> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด
> **สถานะการเปลี่ยนผ่าน:** B0–B14 และสถานะ PASS/CLOSED/IN PROGRESS ที่บันทึกไว้เป็นหลักฐานของแผนและสถาปัตยกรรมเดิม ไม่ใช่แผนเริ่มต้นของ Reboot โดยอัตโนมัติ ต้องทำ Reboot audit เพื่อ map งานเดิมและหลักฐานแต่ละส่วนเข้ากับ Browser-Centric Architecture ใหม่ก่อนกำหนด phase/สถานะปัจจุบัน ห้ามลบหรือยกระดับ/ลดระดับผลเดิมโดยไม่มีหลักฐาน


> **ทิศทางสถาปัตยกรรมปัจจุบัน:** RAIN ใช้ Browser-Centric Reboot ตาม 02_DECISIONS.md §9.1 ความสามารถในเอกสารนี้เป็นส่วนหนึ่งของประสบการณ์ Browser และเชื่อมผ่าน interface ภายในที่กำหนด ownership/lifecycle ชัดเจน ข้อความ Core Hub & Spoke หรือ mandatory Core contracts ในเนื้อหาเก่าเป็น historical design และ SUPERSEDED เมื่อขัดแย้งกับคำตัดสินล่าสุด


**ตรวจสอบล่าสุด:** 2026-12-26 (B0–B8 source, documentation and CI reconciliation)  
**B0 audit baseline main SHA:** `e3d057628b55db1bf0999dc06eb07c578c803318` (source baseline audited before this documentation-only closeout)  
**Repository:** `phukthaisongp1-collab/Rain`

เอกสารนี้เป็นสถานะปัจจุบันที่ตรวจจาก GitHub จริง แยกเอกสารหลัก, Branch, PR, source code, CI และ acceptance ออกจากกัน

## 1. สถานะเอกสารหลักบน main

**CANONICAL DOCS — MAIN (11 files after Core-document retirement)**

| รายการ | สถานะ | หลักฐาน |
|---|---|---|
| เอกสารหลัก | COMPLETE | `docs/RAIN_PROJECT/` มี 11 ไฟล์ (Master Index 1 + เอกสารเจ้าของเรื่อง 10) |
| README | COMPLETE | ชี้ไป Master Index |
| Owner Decisions | COMPLETE | บันทึก MAIN ONLY และข้อห้าม |
| Compatibility pointers | COMPLETE | 5 ไฟล์เดิมชี้กลับเอกสารหลัก |
| Internal links | PASS (ก่อน merge #109) | ตรวจลิงก์ Markdown 17 ไฟล์ ไม่มี broken internal links |
| PR #109 | MERGED | Main commit `e7b52aeec26a75fa71d400a8c9fc36aeec05b912` |
| Source/build/release files | UNCHANGED BY DOCS PR #109 | PR #109 เป็นเอกสารเท่านั้น |

ไฟล์ canonical 12 ไฟล์:
- `00_MASTER_INDEX.md`
- `01_PROJECT.md`
- `02_DECISIONS.md`
- `03_CORE.md`
- `04_BROWSER.md`
- `05_DOWNLOADER.md`
- `06_PLAYER_OFFLINE.md`
- `07_UI_UX.md`
- `08_RELEASE_SECURITY.md`
- `09_STATUS.md`
- `10_QUALITY.md`
- `11_MEDIA_EXTRACTOR.md`

Compatibility pointers 5 ไฟล์:
- `docs/CORE_PLAN.md`
- `docs/WORK_ORDER_5.md`
- `docs/RAIN_BROWSER_MASTER_PLAN.md`
- `docs/modules/BROWSER_PLAN.md`
- `docs/modules/browser/ARCHITECTURE.md`

## 2. ผลตรวจ Branch ทั้ง Repository

ตรวจ Branch ได้ 131 รายการจาก GitHub branch search: หน้าแรก 100 และหน้าถัดไป 31 รายการ พบ Branch prefix `docs/` จำนวน 33 รายการ

### 2.1 Documentation-prefixed branches

| กลุ่ม | Branch | ผลตรวจ / การจัดการ |
|---|---|---|
| Hub ที่ merge แล้ว | `docs/rain-project-hub-20261212` | เนื้อหาถูกรวมเข้า main ผ่าน PR #109 แล้ว; ref ยังอยู่; ห้ามถือเป็นแหล่งเอกสารปัจจุบัน |
| มี source/build/workflow ปะปน | `docs/browser-documentation-realignment-20261212`, `docs/project-continuity-system-20261211` | ไม่ใช่ documentation-only; พบการเปลี่ยน Android source, tests, Gradle/manifest และ workflow; ห้ามลบเหมารวม |
| ไม่มี commit ใหม่เหนือ main | `docs/new-master-plan-and-update-process`, `docs/plan-supplement-project-overview`, `docs/pre-update-readiness-2026-12-04` | Git compare รายงาน ahead 0; stale/behind |
| เอกสาร legacy/แผนเดิม | `docs/align-video-improvements-and-release-mode-20261129`, `docs/chrome-like-menu-project-plan`, `docs/explicit-post-update-device-acceptance`, `docs/fix-day34-day39-schedule`, `docs/improvement-1-video-fit-fill`, `docs/phase1-final-review-and-device-checklist`, `docs/phase2-video-offline-download`, `docs/phase-1-6-replan`, `docs/private-browsing-phase2-m0-m4-plan`, `docs/private-browsing-phase2-plan`, `docs/private-browsing-rebuild-plan`, `docs/project-handoff-status-0.1.7-2026-12-01`, `docs/rain-homepage-redesign-spec`, `docs/rain-player-eight-method-pipeline`, `docs/rain-player-maximum-native-playback-plan-2026-12-03`, `docs/record-pr79-build874-20261201`, `docs/replace-main-plan-with-approved-baseline`, `docs/report-pr85-ui-2026-12-01`, `docs/tracker-browser-tabs-pass-20261129`, `docs/ui-0.1.8-merge-status-2026-12-01`, `docs/update-approval-and-0.1.8-handoff`, `docs/update-policy-auto-update-20261129`, `docs/full-potential-download-master-plan`, `docs/download-system-repair-roadmap-20261206`, `docs/all-video-downloader-reference`, `docs/post-pr87-merge-license-audit-2026-12-02`, `docs/record-pr78-post-merge-ci-20261201` | มีเอกสารเก่าหรือ revision ที่ diverge จาก main; ไม่ใช่ source of truth ปัจจุบัน; ใช้เป็น historical evidence เท่านั้นเมื่อมีเหตุผล |
 
### 2.2 Branch ที่ไม่ได้ขึ้นต้นด้วย docs/ แต่มีการเปลี่ยนเอกสาร

ตรวจ Git compare ของ Branch ที่เหลืออีก 98 รายการกับ `main` ครบแล้ว พบ Branch ที่เปลี่ยน `docs/**` หรือ `README.md` เพิ่มเติมดังนี้

| กลุ่ม | Branch ที่มีเอกสารเปลี่ยน | ข้อสังเกต |
|---|---|---|
| Browser Engine / Core | `audit/browser-b0-b5-20261212`, `ci/native-feasibility-validation`, `feature/browser-css-engine`, `feature/browser-css-engine-attempt-log`, `feature/browser-firefox-parity`, `feature/browser-layout-renderer`, `feature/browser-native-feasibility`, `feature/core-build` | มี revision ของ Core/Browser plan, research และ source reuse manifest; ใช้ main เป็นเอกสารปัจจุบัน |
| Downloader / HLS / Queue | `adhoc/phase4-instrumentation-20261207`, `feature/DEV-01-detection-download-integration-20261206-v2`, `feature/DEV-01-detection-download-integration-20261206`, `feature/DEV-03-hls-engine-improvements-20261207`, `feature/DEV-04-central-download-queue-uidt-20261207`, `feature/DEV-04-opaque-origin-mutation-20261208` | มี ARC/SPEC และ technical research เก่าบน feature branches; ห้ามถือเป็นการอนุมัติ Greenfield Downloader ปัจจุบัน |
| Legacy UI / Player / Offline | `backup/rain-search-homepage-before-base-sync`, `design/neon-kawaii-visual-refresh-0.1.7`, `feature/day40-45-network-controls`, `feature/ui-reference-match-0.1.8`, `fix/android16-smoke-process-detection-20261201`, `fix/google-search-homepage-0.1.7-20261201`, `fix/player-fullscreen-handoff-0.1.8`, `fix/private-multiprocess-instrumentation` | มี UI spec, handoff, legacy phase tracker หรือ network policy notes; เป็น historical context ไม่ใช่ current requirement |
| Phase 0 / Product baseline | `phase0/initialization-audit-20261208`, `phase1/product-requirements-draft-20261208` | มี baseline audit และ product requirement draft; draft ไม่ใช่การอนุมัติใหม่ |
| Legacy Phase 2 Download / Offline | `phase2/day8-real-site-feasibility-probe`, `phase2/day19-30-video-library`, `phase2/download-manager-emulator-probe`, `phase2/download-manager-emulator-probe-final`, `phase2/video-foundation-clean`, `phase2/video-library-persistence`, `phase2/video-library-ui`, `phase2/video-offline-day17`, `phase2/video-offline-foundation`, `phase2/video-offline-preparation`, `plan/phase1-days32-60-schedule` | มี offline/download probes, old phase trackers และ UI audits; เก็บเป็น historical evidence เท่านั้น |

Branch เหล่านี้เป็น Branch สำหรับงาน source/test/integration หรือ baseline ที่มีเอกสารร่วมอยู่ ไม่ใช่ documentation-only branches โดยอัตโนมัติ ห้ามลบเพียงเพราะพบไฟล์ Markdown

### 2.3 ข้อสรุปเรื่อง Branch

- การมี prefix `docs/` ไม่ได้พิสูจน์ว่า Branch นั้นมีแต่เอกสาร; ต้องดู changed files ก่อนทุกครั้ง
- Branch ที่มี source, tests, build หรือ workflow ห้ามลบในงานจัดเอกสาร
- Branch ที่มี PR เปิดอยู่ต้องเก็บไว้จนกว่าจะตัดสินใจ PR นั้นโดยเฉพาะ
- Branch ที่ merge แล้วหรือ stale อาจเก็บเป็น Git history ได้ แต่ห้ามใช้อ้างอิง requirement ปัจจุบัน
- เครื่องมือ GitHub ที่ใช้ตรวจรอบนี้ไม่มี branch/ref delete operation จึงยังไม่ได้ลบ Branch ใด; ห้ามรายงานว่าลบแล้ว
- ไม่ force-push, reset, rewrite หรือย้าย ref เพื่อทำให้ Branch ดูเหมือนสะอาด

## 3. Pull Requests ที่ตรวจพบ

### 3.1 Open PR — คงไว้ ไม่ปิดหรือ merge อัตโนมัติ

| PR | หัวข้อ | ประเภท | สถานะ/การดำเนินการ |
|---|---|---|---|
| #96 | All Video Downloader reference research | Research docs | Open; ต้องพิจารณาความเป็น legacy ก่อนปิด |
| #99 | Download repair roadmap, architecture and phase specs | Legacy download plan/specs | Open; แยกจาก Greenfield Downloader ปัจจุบัน |
| #102 | Phase 0 initialization and legacy baseline audit | Baseline docs | Open; เก็บเป็นหลักฐาน baseline จนกว่าจะยืนยันว่าถูกย้ายสาระครบ |
| #103 | RAIN HUB and module contracts | Source + docs | Open; ห้ามปิด/merge โดยงานเอกสาร |
| #104 | Remove legacy feature implementation | Source | Open Draft; fixed constraints และ CI ต้องตรวจแยก |
| #105 | Core build S1–S9 | Source/build/workflow | Open Draft; ห้าม merge โดยงานเอกสาร |
| #106 | Integrate Core S1–S9 | Source/build/workflow | Open Draft; ห้าม merge โดยงานเอกสาร |

### 3.2 Merged PR

- PR #109 — `docs: rebuild RAIN project documentation into concise canonical set`
- สถานะ: MERGED
- Main commit: `e7b52aeec26a75fa71d400a8c9fc36aeec05b912`
- เอกสาร canonical 12 ไฟล์ (Master Index + subject docs 11 ไฟล์) และ pointer files อยู่บน main แล้ว
- PR นี้ไม่ได้แก้ application source, build, signing, updater หรือ release workflow

## 4. สถานะระบบพัฒนา

| Workstream | สถานะ | ข้อเท็จจริง |
|---|---|---|
| Core | S1–S9 reported DONE on feature/integration branches | PR #105/#106 ยัง Open Draft; ไม่ถือว่าเข้า main |
| Browser B0 | COMPLETE | Product direction และ baseline audit ผ่านการตรวจรับ |
| Browser B1 | COMPLETE | Dual-reference study ผ่าน Owner acceptance เมื่อ 2026-12-13; static research เท่านั้น |
| Browser B2 | COMPLETE — architecture/specification | Owner accepted all six architecture decisions on 2026-12-13; implementation NOT STARTED |
| Browser B3–B5 | Prototype only | ยังไม่ใช่ production browser engine |
| INSEE N3 | PASS — build/compile only | ARM64 SpiderMonkey + JSAPI harness compile/link |
| INSEE N4 | FAILED / OPEN | Android 16 SIGSEGV ขณะสร้าง global/realm; root cause unknown |
| SINGTO N5 | PASS — build only | WebRender/SWGL ARM64 build/feature closure |
| SINGTO N6 | NOT PASSED | ยังไม่มี Android render/readback/PFD round-trip ที่ผ่าน |
| HTML parser N7 | PASS — test only | 8,896 html5lib cases; ไม่ใช่ production integration |
| Browser N9 / B6 | BLOCKED | ต้องแก้ N4 และผ่าน N6 ก่อน |
| Downloader | SPEC / RESEARCH | Greenfield implementation ยังไม่เสร็จ |
| Player / Offline | LEGACY REFERENCE | Greenfield module integration ยังไม่ยืนยัน |
| Homepage / UI | SPEC / LEGACY IMPLEMENTATION REFERENCE | ต้องผูกกับ Greenfield UI; device acceptance แยก |
| Release / Update | FIXED CONSTRAINTS | ไม่มีการอนุมัติเปลี่ยน signing/release จากงานเอกสาร |

## 5. Browser — critical path

1. Root-cause analysis และแก้ N4
2. ทำ N6 Android render/readback/PFD integration
3. ตรวจ regression บน exact latest source branch
4. รวม evidence และปิด N9
5. ขอ Owner acceptance
6. จึงพิจารณาเปิด B6

B6 ห้ามเริ่มก่อน N9 ผ่านและ Owner ยอมรับ

## 6. Known limitations / งานค้าง

- ยังไม่ได้ลบ Branch ใดจาก GitHub
- ยังไม่ได้ปิด PR #96/#99/#102; ต้องจัดการเนื้อหาและหลักฐานก่อน
- Branch docs prefix ที่มี source/build/workflow ยังต้องเก็บไว้ตามขอบเขตงาน
- N4 root cause ยังไม่ทราบ
- N6 ยังไม่มี pass evidence
- CSS malformed-input test correction ยังไม่มี CI validation
- Website acceptance และ physical-device acceptance ไม่ได้อนุมานจาก CI
- Greenfield Downloader / Player / Offline ยังไม่ถือว่าเสร็จ
- Public distribution licensing review ยังมี gate ค้าง

## 7. กฎการอัปเดตสถานะ

ทุกครั้งที่เปลี่ยนสถานะ ให้ตรวจ GitHub main, PR, branch head และ CI run ล่าสุดก่อนแก้เอกสารนี้ ระบุ SHA และหลักฐานที่ตรงกับสถานะ ห้ามใช้ snapshot เก่าหรือข้อความใน branch อื่นแทนสถานะจริง


## 8. Legacy branch document-pointer cleanup — initial phase

ส่วนนี้เป็นบันทึกระยะเริ่มต้นของการ cleanup และถูกขยาย/ปรับยอดแล้วใน Section 9 ด้านล่าง ตัวเลขและขอบเขตปัจจุบันให้ยึด Section 9 เป็นหลัก

## 9. Final update — legacy branch document pointers, 2026-12-12

ผลการเก็บกวาดรอบนี้ขยายจากเอกสาร Branch โดยตรงไปยังเอกสารที่อยู่ใน Feature/Legacy branches ด้วย โดยแก้เฉพาะไฟล์ Markdown/README ที่ตรวจพบจาก diff เท่านั้น:

- เปลี่ยนเนื้อหาเอกสารเก่าเป็นข้อความชี้ทางไปยัง `main/docs/RAIN_PROJECT/00_MASTER_INDEX.md` จำนวน **227 ไฟล์**
- ครอบคลุม **59 Branch**: กลุ่ม `docs/` 26 Branch และกลุ่มชื่ออื่นที่มี docs/README changes 33 Branch
- เนื้อหาเดิมยังอยู่ใน Git history ของแต่ละ Branch; ไม่มีการ rewrite history
- ไม่มี Source Code, Gradle, Manifest, Workflow, CI Script, Signing, Keystore, Updater หรือ Release configuration ถูกแก้ไขในงาน pointer cleanup นี้

### 9.1 Non-`docs/` branches ที่เปลี่ยนเอกสารเป็น pointer แล้ว

- `audit/browser-b0-b5-20261212`
- `ci/native-feasibility-validation`
- `feature/browser-css-engine`
- `feature/browser-css-engine-attempt-log`
- `feature/browser-firefox-parity`
- `feature/browser-layout-renderer`
- `feature/browser-native-feasibility`
- `adhoc/phase4-instrumentation-20261207`
- `feature/DEV-01-detection-download-integration-20261206-v2`
- `feature/DEV-01-detection-download-integration-20261206`
- `feature/DEV-03-hls-engine-improvements-20261207`
- `feature/DEV-04-central-download-queue-uidt-20261207`
- `feature/DEV-04-opaque-origin-mutation-20261208`
- `backup/rain-search-homepage-before-base-sync`
- `design/neon-kawaii-visual-refresh-0.1.7`
- `feature/day40-45-network-controls`
- `feature/ui-reference-match-0.1.8`
- `fix/android16-smoke-process-detection-20261201`
- `fix/google-search-homepage-0.1.7-20261201`
- `fix/player-fullscreen-handoff-0.1.8`
- `fix/private-multiprocess-instrumentation`
- `phase1/product-requirements-draft-20261208`
- `phase2/day8-real-site-feasibility-probe`
- `phase2/day19-30-video-library`
- `phase2/download-manager-emulator-probe`
- `phase2/download-manager-emulator-probe-final`
- `phase2/video-foundation-clean`
- `phase2/video-library-persistence`
- `phase2/video-library-ui`
- `phase2/video-offline-day17`
- `phase2/video-offline-foundation`
- `phase2/video-offline-preparation`
- `plan/phase1-days32-60-schedule`

### 9.2 Branches intentionally not changed

- Open PR heads remain untouched: #96, #99, #102, #103, #104, #105, #106.
- `docs/all-video-downloader-reference` (#96) and `docs/download-system-repair-roadmap-20261206` (#99) remain unchanged while their PRs are open.
- `phase0/initialization-audit-20261208` (#102) remains unchanged while its PR is open.
- `docs/browser-documentation-realignment-20261212` and `docs/project-continuity-system-20261211` remain unchanged because they contain mixed source/build/workflow and continuity/research content that needs separate review.
- `docs/new-master-plan-and-update-process`, `docs/plan-supplement-project-overview`, and `docs/pre-update-readiness-2026-12-04` are behind main with zero commits ahead; no new commit was created on these stale refs.
- `feature/core-build` (#105) and other open-PR source branches were not modified.

**สถานะ:** งานเปลี่ยนเอกสารเก่าที่ตรวจพบใน 59 Branch เสร็จแล้วตามขอบเขตข้างต้น แต่ยังไม่ถือว่าลบ Branch หรือปิด PR เสร็จ และ Branch ที่ระบุใน 9.2 ยังคงเป็นข้อยกเว้นโดยเจตนา


## 10. Browser Roadmap expansion — 2026-12-12

Owner approved the expansion of the Browser Module roadmap and acceptance criteria. Canonical documents were updated directly on main; no source code, Core, branch, PR, workflow, signing, updater or release configuration was changed by this documentation task.

### 10.1 Canonical document revisions

| Document | Update | Commit |
|---|---|---|
| 04_BROWSER.md | Expanded product goal, INSEE/SINGTO ownership, Firefox ZIP study policy, security invariants, full product feature inventory and B0–B14 roadmap | 386fccc0264ba5d0282d10a329eafe5b7dbe4b81 |
| 10_QUALITY.md | Added Firefox ZIP study acceptance, detailed Engine/product test criteria, compatibility/performance criteria and B14 final acceptance | 48ea427ee33db74ecd0d41184290d8d3b1155b60 |

### 10.2 Roadmap interpretation

- B0–B5 historical DONE statuses remain limited to their original direction/research/architecture/prototype scopes.
- B6 remains the mandatory Native Runtime Readiness gate; N4 and N6 are not passed in the last documented evidence and N9 remains blocked until refreshed evidence and Owner acceptance.
- B7–B14 now explicitly cover integrated Web Platform, Network/Resource Loading, Navigation/Tabs, Storage/Profiles/Security, Browser UI, Media/Input/Accessibility, Compatibility/Stability/Performance and final Browser Product Acceptance.
- Earlier B7–B10 labels are superseded by the expanded phase mapping in 04_BROWSER.md. Historical evidence is retained; no prior prototype is promoted to production acceptance.
- Firefox ZIP study is explicitly part of B1 and requires inventory, traceable findings, coverage matrix and source/license disposition. Study does not authorize source import.
- Browser Product Acceptance requires real-site tests inside RAIN, exact-commit evidence, mandatory physical-device smoke, security/regression results and explicit Owner acceptance.

### 10.3 Execution boundary

This approval authorized documentation updates only. It did not authorize implementation changes, source/dependency import, native toolchain changes, Core contract changes, B6 gate bypass, PR merge/close, branch deletion, APK creation, signing/updater changes or release actions.

Next execution entry condition: prepare a task-level plan for the currently blocked B6 Native Runtime Readiness work, refresh exact branch/commit/CI evidence for N4 and N6, and obtain any required implementation-scope approval before changing source.


## 4. Roadmap revision — Browser + Downloader (2026-12-12)

Owner approved revising the canonical B0–B14 roadmap to study and develop the RAIN Browser and Downloader together. The previous Chrome comparative-study scope and Browser-first/Downloader-later sequencing are superseded by this revision.

### 4.1 Current roadmap

- B0 — Product Direction & Baseline
- B1 — Dual Reference Study: Firefox ZIP + RAIN-Research-Full.zip
- B2 — Integrated System Architecture
- B3 — Engine & Android Runtime Foundation
- B4 — Web Platform Foundation
- B5 — Layout & Rendering Foundation
- B6 — Native Runtime Readiness
- B7 — Integrated Browser Runtime & Network
- B8 — Background Media Detection
- B9 — Media Extraction & User Selection
- B10 — Downloader Engine & Queue
- B11 — Browser Product UI & Controls
- B12 — Player & Offline Integration
- B13 — Compatibility, Stability, Security & Performance
- B14 — RAIN Browser + Downloader Product Acceptance

### 4.2 UX and architecture invariants

- Media detection runs in the background and must not interrupt normal browsing.
- The media selection panel appears only after explicit user action on the download entry point.
- No download is enqueued until the user selects and confirms candidate(s).
- Browser, Downloader, Player and Offline remain separate feature responsibilities connected only through Core contracts/events.
- Core remains a thin contract/event hub and must not contain downloader logic or a hard-coded module list.
- No DRM, paywall, authentication or access-control bypass is allowed.
- B0–B14 remains the bounded high-level roadmap; detailed planning proceeds one phase at a time (B0 plans B1 through B13 plans B14).

### 4.3 Canonical documentation commits

| Document | Revision | Commit |
|---|---|---|
| 01_PROJECT.md | Browser and Downloader concurrent workstreams; user-confirmed selection behavior | cc5bbb05575e25e1bd14e9212c2083d66cd0ae6b |
| 04_BROWSER.md | Revised B0–B14, dual-reference study, integrated Browser/Downloader gates | b11157b66cfdd8370b5d123d15280dbecfd3fefc |
| 05_DOWNLOADER.md | Downloader phase mapping aligned to B1/B2/B8/B9/B10/B12–B14 | aae50b3ef53145c9ce4b892e2bbecf87db9c56b1 |
| 06_PLAYER_OFFLINE.md | Player/Offline integration aligned to B12 | 3f90b79377657c4542bae5f6869d1cc152b94ac2 |
| 10_QUALITY.md | Dual-reference study, detection/selection/transfer acceptance and combined B14 gates | 34fca0c59dfe55dc2747f5528775ec4d00fef5af |

A follow-up wording correction in 04_BROWSER.md aligns the progressive B1 plan with the two approved reference ZIPs; its latest commit is recorded in Git history.

### 4.4 Change boundary

This was a documentation-only update on main. No application source, Core contracts, build configuration, dependencies, branches, pull requests, CI workflows, signing, updater or release configuration were changed. No PR was merged or closed. Existing phase completion statuses and historical evidence are not promoted to the revised roadmap; each new phase must pass its own acceptance criteria.


## 11. B0 — Product Direction & Baseline: closeout record (2026-12-12)

**สถานะ B0: COMPLETE — audit และ B1 planning deliverable เท่านั้น**

ตรวจสอบบน `main` ที่ HEAD `0f7c97208dd2226039be12e20c1751c0ea6647c5` ก่อนการบันทึก closeout นี้ โดยมีขอบเขตดังต่อไปนี้:

### 11.1 Baseline ที่ยืนยัน

- Repository: `phukthaisongp1-collab/Rain`; default branch `main`.
- Application ID: `com.rain.browser`; version บน main ที่ตรวจพบ `0.1.9`, versionCode `10`.
- `:app` เป็น Gradle module เดียวที่ถูก include ใน `settings.gradle.kts`; ยังไม่พบ `:core` หรือ feature Gradle modules บน main ณ baseline นี้
- Main ยังมี legacy WebView Browser และ legacy Downloader/Player/storage code; ห้ามถือว่า Greenfield Browser/Downloader implementation อยู่บน main แล้ว
- Android Build workflow run `48985720097` ผ่านบน commit ที่ตรวจสอบ; ผลนี้เป็น build/CI evidence เท่านั้น ไม่ใช่ Browser product acceptance.
- Open PR #96, #99, #102, #103, #104, #105 และ #106 ยังคง untouched และไม่ถูก merge/ปิดในงาน B0 นี้

### 11.2 Branch comparison และ source disposition

| Branch | Ahead | Behind | Changed files | Disposition |
|---|---:|---:|---:|---|
| `feature/browser-layout-renderer` | 386 | 37 | 214 | Prototype/research; ห้าม merge เหมารวม |
| `feature/browser-native-feasibility` | 615 | 37 | 240 | Native feasibility evidence; ห้าม merge เหมารวม |
| `feature/browser-css-engine` | 232 | 37 | 206 | Prototype/research; ห้าม merge เหมารวม |
| `feature/browser-firefox-parity` | 145 | 37 | 204 | Prototype/research; ห้าม merge เหมารวม |
| `audit/browser-b0-b5-20261212` | 651 | 37 | 241 | Mixed audit/source branch; ไม่ใช่ audit-only |

Source inspection พบ bounded HTML tokenizer/parser, limited CSS parser/style computation, block/inline layout, Thai grapheme line-break tests, isolated Renderer Service, AIDL IPC และ PFD frame transport prototype. Disposition:
- HTML parser: RESEARCH / VERIFY
- CSS and Layout: MODIFY / IMPROVE
- Renderer / IPC / PFD: REUSE CANDIDATE หลังผ่าน additional validation
- Legacy WebView and legacy feature code: HISTORICAL / SUPERSEDED; ใช้เป็น behavioral/data reference เท่านั้น
- Native dependencies: RESEARCH / VERIFY

ยังไม่มีหลักฐาน production JavaScript runtime, dynamic DOM/Web APIs, production network/resource loader, origin/CORS/CSP/security/storage implementation หรือ end-to-end production browser.

### 11.3 Native feasibility evidence snapshot

- N3 INSEE ARM64 build + compile/link: PASS, run `48873988533`.
- N4 INSEE Android runtime: FAILED / OPEN; SIGSEGV ระหว่างสร้าง Global/Realm; root cause ยังไม่ทราบ.
- N5 SINGTO ARM64 build: PASS, run `48867354212`.
- N6 SINGTO Android render/readback/PFD: NOT PASSED.
- N7 HTML parser html5lib differential corpus: PASS 8,896 cases ใน test-only scope, run `48874151382`.
- N9 combined native readiness gate: BLOCKED จนกว่า N4/N6 และ evidence ที่เกี่ยวข้องจะผ่านและได้รับการยอมรับ.

Build-only และ parser test-only results ไม่ใช่ production integration หรือ Browser acceptance.

### 11.4 Reference archive integrity baseline

| Archive | Size | ZIP entries | CRC | SHA-256 |
|---|---:|---:|---|---|
| `Firefox-Research-Full.zip` | 179,759,155 bytes | 30,447 | PASS | `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1` |
| `RAIN-Research-Full.zip` | 113,644,054 bytes | 69,944 | PASS | `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0` |

ZIP CRC PASS ยืนยันเพียงความสมบูรณ์ของข้อมูลใน archive; ยังไม่ใช่ content inventory, provenance validation, source/license audit หรือการอนุมัติ source reuse. งานเหล่านั้นเป็น scope ของ B1.

### 11.5 B0 completion decision and boundary

B0 ผ่านตามขอบเขต Product Direction & Baseline เพราะ:
- ตรวจสอบ main baseline, branches, open PRs, CI, source prototypes และ native feasibility evidence แล้ว
- ระบุความแตกต่างระหว่าง main, prototype branches และ production acceptance ชัดเจน
- กำหนด source disposition และ unresolved gates โดยไม่อนุมัติการนำ source เข้า repository
- จัดทำ detailed B1 plan สำหรับศึกษา `Firefox-Research-Full.zip` และ `RAIN-Research-Full.zip` ตาม dual-reference study acceptance ใน `10_QUALITY.md`

**B1 ยังไม่เริ่มและยังไม่ถือว่าเสร็จ**; B0 closeout ไม่อนุมัติ source import, implementation, dependency/toolchain changes, PR merge/close, branch deletion, APK, signing, updater หรือ release changes. งานนี้แก้เฉพาะเอกสารที่ได้รับอนุมัติสองไฟล์บน main เท่านั้น.

## 12. B1 dual-reference study and B2 preparation update (2026-12-13)

### 12.1 B1 research status

B1 static research work has been performed for both supplied archives and its findings/dispositions are recorded in `04_BROWSER.md`:

- ZIP CRC, byte size, entry count and SHA-256 recorded for both archives.
- Firefox package/version, decompiled inventory and Browser state/engine/download/permission/media-session paths inspected.
- RAIN sample package/version, decompiled inventory, WebView/tab/resource interception/candidate selection/download/player paths inspected.
- Cross-archive subsystem coverage, evidence limits, source/license provenance gaps and reuse dispositions recorded.
- No source code, dependency, native binary, manifest, Gradle, workflow or PR changes were made.

**Phase state: B1 research findings documented; formal B1 closeout remains pending review/acceptance.** Static inspection does not prove runtime behavior. No original application test suite was found in either archive; complete license/provenance closure is not established; HLS segment downloading and offline web-page capture remain NOT VERIFIED.

### 12.2 B2 planning status

A detailed B2 Browser + Downloader architecture plan is recorded in `04_BROWSER.md`. It covers module ownership, Core contracts/events, Browser-owned authorization context, opaque candidate/source handles, user selection/confirmation, Downloader queue/state machine, Player/Offline handoff, threat model and test work packages.

**B2 state: PLAN PREPARED; implementation NOT STARTED.** B2 must pass architecture review before implementation. B6 Native Runtime Readiness remains a mandatory gate; N4/N6/N9 remain unresolved as recorded above.

### 12.3 Change boundary

This update records research and planning only. It does not authorize source import, dependency/native-library reuse, implementation, PR merge/close, branch deletion, APK creation, signing/updater/release changes or workflow changes.



## 13. B1 formal closeout and B2 start — 2026-12-13

### 13.1 B1 Owner acceptance

**สถานะ B1: COMPLETE — Owner อนุมัติผลการศึกษาและข้อจำกัดของหลักฐานแล้ว**

การตรวจรับครอบคลุมผลศึกษา Firefox ZIP และ RAIN-Research-Full.zip ที่บันทึกใน `04_BROWSER.md` รวมถึง inventory, subsystem findings, source disposition, provenance/license limitations และรายการที่ยัง NOT VERIFIED

ขอบเขตการยอมรับ:
- ยอมรับผล static research ตามหลักฐานที่บันทึกไว้ ไม่ได้ยืนยัน runtime behavior ของแอปตัวอย่าง
- HLS segment download end-to-end และ Offline web-page capture ยังคง NOT VERIFIED
- ไม่มีการอนุมัติ source/dependency/native binary import หรือ reuse
- ไม่มีการเปลี่ยนแปลง Source Code, Gradle, Manifest, Workflow, PR, Signing, Updater หรือ Release

### 13.2 B2 execution status

**สถานะ B2: ACTIVE — Integrated Browser + Downloader Architecture**

- Detailed plan พร้อมแล้วใน `04_BROWSER.md`
- เริ่มขั้นตอน architecture review และการกำหนด contracts/data ownership ตามแผน
- ยังไม่มี implementation changes; ห้ามเริ่ม implementation จนกว่า architecture decisions, contracts, threat model และ test strategy จะผ่าน review
- B6 Native Runtime Readiness ยังคงเป็น mandatory gate; N4/N6/N9 ไม่ได้รับการยกเว้นหรือ bypass

### 13.3 Next acceptance target

B2 จะปิดได้เมื่อ architecture/sequence/state diagrams, versioned contracts, ownership boundaries, authorized-source policy, candidate lifecycle, queue state machine, Player/Offline handoff, threat model และ test strategy ได้รับการตรวจรับครบตาม `04_BROWSER.md` และ `10_QUALITY.md`.


## 14. B2 architecture review progress — 2026-12-13

B2 remains ACTIVE; implementation has not started. The following architecture-review drafts are now documented on main:
- Canonical Downloader durable queue states are reconciled separately from the Media Candidate Lifecycle; transient operation markers and process-death recovery are defined as proposals.
- AuthorizedSourceProvider operations, safe response metadata, redirect/origin checks, child-source policy and cancellation/resource limits are specified at proposal level.
- Byte transport remains OPEN pending confirmation of the actual Browser Host/Downloader process boundary; same-process bounded stream and cross-process descriptor transport are comparison candidates.
- Downloader-owned validated asset identity and capability-based Player access are proposed; Offline remains separately owned with explicit save and ~24-hour retention.
- HLS child-source handling remains conditional on feasibility and end-to-end evidence.

Owner review is still required for queue semantics, Core capability invocation, process topology/byte transport, validated asset ownership and Player/Offline handoff. No source code, dependency, build, manifest, workflow, PR, signing, updater or release changes were made. B6 N4/N6/N9 remain mandatory.


### 14.1 B2 threat-model progress

A structured trust-boundary/threat proposal and negative-test matrix are now recorded in 04_BROWSER.md §16.16 and 10_QUALITY.md §14.1. Private-browsing download persistence has been identified as an explicit Owner decision; it is not silently assumed. B2 remains ACTIVE and implementation remains NOT STARTED.


### 14.2 B2 typed-contract progress

Typed invocation envelopes, AuthorizedSourceProvider operation payloads, stable error taxonomy, Downloader error mapping and provider lifecycle/versioning rules are now documented as review proposals in 03_CORE.md §11, 04_BROWSER.md §§16.18–16.20 and 05_DOWNLOADER.md §14. Matching acceptance checks are recorded in 10_QUALITY.md §14.3. B2 remains ACTIVE; implementation remains NOT STARTED and all unresolved Owner decisions remain OPEN.


### 14.3 B2 typed schema progress

The language-neutral data catalog and 20 proposed contract test IDs are now recorded in 04_BROWSER.md §16.21 and 10_QUALITY.md §14.4. These remain design/test specifications only; no test implementation or pass result is claimed. B2 remains ACTIVE and Owner review is still required.

## 14.4 B2 dependency and contract coverage closeout — 2026-12-13

The B2 documentation-coverage package is now recorded:
- `04_BROWSER.md` §16.22 maps each proposed contract/capability to provider, consumer, data direction, lifecycle authority, test coverage and unresolved dependency.
- The matrix establishes dependency order from Core generic routing and Browser source-handle issuance through user-confirmed queue creation, Browser-authorized byte access, Downloader validation, and optional Player/Offline handoff.
- `05_DOWNLOADER.md` §15 records Downloader ownership and the no-credential/no-direct-feature-dependency boundary.
- `10_QUALITY.md` §14.5 maps stable contract and security test IDs to each contract family and defines the B2 evidence bundle.

**B2 status: architecture documentation coverage prepared; Owner decision review still required; NOT COMPLETE; implementation NOT STARTED.** The six unresolved decisions remain those in `04_BROWSER.md` §16.17. No decision is inferred from this documentation update.

No source code, dependencies, build files, manifest, workflows, PR state, signing, updater or release configuration changed. B6 N4/N6/N9 remain mandatory.

## 14.5 B2 architecture closeout — Owner approval 2026-12-13

**B2: COMPLETE — ARCHITECTURE / SPECIFICATION.** The Owner explicitly approved all six decisions and the integrated Browser + Downloader architecture. The authoritative decision record is in 02_DECISIONS.md §3.1; detailed contract/process/ownership decisions are in 04_BROWSER.md §16.24.

Accepted decisions:
1. Private-tab downloads require explicit user confirmation; user-requested output may remain as a normal download, while private-session identifiers/source context/history associations are removed at session close.
2. Downloader owns downloaded media/tasks/staging/validation/asset identity; Offline owns saved-page/content records and ~24-hour retention; no Store module.
3. Browser Host + Downloader share the app process initially; Renderer is isolated; ByteSourceLease uses a bounded same-process pull stream.
4. Core capability invocation uses a generic typed registry resolved by contract ID/version, not feature names.
5. Retry is finite/bounded; numeric retry/backoff/concurrency values are measured before transfer implementation; security/permission denials are not auto-retried.
6. HLS/manifest child enumeration is deferred and excluded from initial scope.

**Implementation status: NOT STARTED.** No Browser/Downloader source implementation, byte transport implementation, runtime test, native dependency integration or production acceptance is claimed. Numeric resource and retry/concurrency limits remain engineering measurement tasks. B6 N4/N6/N9 gates remain mandatory for native runtime work.

No PR was merged or closed. No source/build/manifest/workflow/signing/updater/release change was made as part of this B2 closeout.

**Historical note:** Sections 14.1–14.4 record the sequence of B2 work before Owner approval. Their earlier ACTIVE / decision-review wording is historical and is superseded by the final acceptance in §14.5.

## 15. Owner-confirmed development equipment constraint — 2026-12-13

**Current environment**
- Available device: one Android phone.
- Android terminal environment: Termux on that same phone.
- Computer/laptop: not available.
- Second Android test device: not available.

**Project execution impact**
- Development and device-side diagnostics must be planned for the phone + Termux environment where possible.
- GitHub Actions may provide remote build/test execution, but CI evidence must remain distinct from on-device runtime evidence.
- No desktop-only workflow, computer-based build step, desktop emulator, or second-device test may be assumed.
- Native binaries built remotely still need an approved and license-compliant delivery path before they can be tested on the phone. No such path is established or authorized by this status entry.
- Required tests that cannot currently be executed must remain BLOCKED / NOT RUN; this constraint does not waive or reduce any approved Quality Gate, Native Gate or physical-device acceptance criterion.

This is an environment constraint, not an architecture change or approval to publish/download native artifacts. The Owner may revise it if the available equipment changes.

## 16. Single-device execution-plan alignment — 2026-12-13

Owner approved updating the project execution documentation to reflect the confirmed environment: one Android phone, Termux on that phone, no computer/laptop and no second Android test device.

### 16.1 Documents aligned
- `01_PROJECT.md` §8: project-wide phone-only execution standard and artifact controls.
- `04_BROWSER.md` §18: B3–B14 phase-specific execution mapping and current B3 blocker.
- `05_DOWNLOADER.md` §17: Downloader execution mapping for B8–B10 and B12–B14.
- `10_QUALITY.md` §17: evidence classes, device-test matrix and native/artifact gates.
- Existing equipment-constraint records in §15 and the corresponding sections in the other documents remain in force.

### 16.2 Current B3 evidence boundary
- INSEE diagnostic CI Run #8 (49032792307) on commit `e3d014a966387ceef447871f1e010937fa3140c1`: native ARM64 build, harness compile/link and ELF inspection PASS.
- This result is CI/build evidence only. It does not establish Android runtime success.
- Physical-phone execution of the legacy and corrected JSAPI probes remains NOT RUN; SIGSEGV root cause remains unconfirmed.
- The remote-built executable and matching libraries do not yet have an approved delivery path to the phone. No public/private artifact upload or distribution approval is recorded here.
- Mozilla source/license/provenance closure remains open; the existing narrow authorization does not permit app integration, APK packaging or source commit.

### 16.3 Change boundary
This is a documentation-only execution-plan alignment. It does not change B0–B14 order/scope, architecture, source code, dependencies, Gradle, Manifest, CI workflows, existing PR state, artifact permissions, signing, updater or release configuration. No PR was merged or closed. N4/N6/N9 and all approved Quality Gates remain mandatory; tests that cannot be run remain BLOCKED / NOT RUN.

## 17. INSEE B3 Termux feasibility and next execution path — 2026-12-13

Owner-provided Termux diagnostics confirm Android API 36 / `arm64-v8a`, Clang 21.1.8 (target `aarch64-unknown-linux-android24`), approximately 1.47 GiB available memory and approximately 158 GB free storage at inspection time. Git, Python, Clang/Clang++ and Make are installed; Rust/Cargo, CMake and Ninja were absent.

The required SpiderMonkey JSAPI headers and runtime libraries were not present under the Termux prefix: no `Initialization.h`, `jsapi.h`, `libmozjs*.so` or `libmozglue.so`. Termux package search for `mozjs` returned no results. Therefore the current Termux environment cannot build/run the existing INSEE harness because its primary JSAPI dependency is absent. This is not a claim that all possible on-device build methods are impossible.

**Next path**
1. Keep the pinned GitHub Actions ARM64 build as the build environment.
2. Complete exact-revision and dependency license/provenance/notice review, including produced native libraries; do not assume a single license applies to all components.
3. Obtain separate approval for a controlled diagnostic artifact transfer before enabling any upload/distribution.
4. If approved, transfer the executable and matching libraries with run/source/toolchain identity and SHA-256; verify on Termux before running both probes.
5. Record physical Android logs and exit codes. Until then, Android runtime remains NOT RUN/BLOCKED, SIGSEGV root cause remains OPEN, and N4/N9 remain OPEN.

No packages were installed, no source/build/workflow files were changed, no artifact was uploaded, and no Mozilla source was checked out on the phone. No APK/app integration, release, signing or Quality Gate change is authorized by this status update.

## 18. INSEE B3 License and Provenance audit — 2026-12-13

A static audit was completed against Mozilla revision `931381b1133c7a436c9a9c63fb8d6fd100f65b51`, the current RAIN B3 diagnostic workflow and harness, and official Mozilla/Android licensing documentation. The detailed report is `docs/RAIN_PROJECT/B3_INSEE_LICENSE_AUDIT.md` on the B3 diagnostic branch / PR #112.

**Result: BLOCKED — NOT CLEARED FOR ARTIFACT TRANSFER OR REDISTRIBUTION.**

Key findings:
- Mozilla root `LICENSE` points to `toolkit/content/license.html` for the actual copyright/licensing disclosures. At the pinned revision, `toolkit/content/moz.build` generates that page from `license.html.mako` and `licenses.json`.
- The pinned JSAPI source/header inspected carries MPL 2.0 notices, but this does not establish the complete license closure for every file linked into `libmozjs` and `libmozglue`.
- The current diagnostic workflow does not retain the generated Mozilla license page, complete source-file license inventory, CycloneDX SBOM, full notice texts or exact ELF dependency closure. It intentionally does not upload binaries.
- The workflow pins Android NDK r30 and its archive checksum. Official Android documentation identifies `libc++_shared.so` as the NDK shared libc++ runtime and describes LLVM libc++ licensing, but the exact r30 runtime license/notice bundle has not yet been extracted and recorded.
- `--without-intl-api` excludes the Intl build path; it is not proof that all other generated/third-party components have been audited.
- Historical native artifact inventories contain unresolved generated/unknown license classifications; these are treated as historical warning evidence, not as an exact inventory of current Run #8.

**Required next evidence:** exact-build source/license manifest, generated Mozilla license disclosure and SBOM, active Rust dependency notices, exact NDK libc++ license/notice, ELF dependency closure, MPL executable/source compliance package, RAIN harness license status and build-patch provenance.

No legal clearance is claimed. No binary upload/transfer, Mozilla source checkout on the phone, APK packaging, app integration, workflow modification, signing/release change or Quality Gate reduction was performed. Physical Android runtime remains NOT RUN; SIGSEGV root cause and N4/N9 remain OPEN.


## 19. Owner-requested project pause and resume checkpoint — 2026-12-14

**PROJECT STATUS: PAUSED.** The Owner explicitly requested that the RAIN project be put on hold and that work resume from this recorded point. No further implementation, branch changes, PR merges, releases or device-test instructions are to be initiated until the Owner resumes the project.

### 19.1 Exact resume point — B3 / SINGTO N6 diagnostic

- PR #114 — `feature/browser-b3-singto-cpu-rasterizer`, Draft / Open / Unmerged.
- PR #115 — `feature/browser-b3-n6-standalone-diagnostic`, Draft / Open / Unmerged; base is the PR #114 branch.
- PR #115 latest verified head: `29b7e9901c9b5a4cc3af6a2d622b469e9a92972c`.
- CI Run #48: `49186420826`, workflow `SINGTO CPU Rasterizer Tests`, conclusion SUCCESS for the above head.
- Latest diagnostic APK artifact: `singto-n6-device-test-apks`, artifact ID `16706064533`, size 8,902,215 bytes, expires 2026-12-21T00:45:09Z.
- Artifact ZIP SHA-256: `e25e7a499edc4d563edcc5de78d05fed4cf890004f0bb640436b061d984e1630`.
- CI report artifact: `singto-cpu-rasterizer-test-reports`, artifact ID `16707115261`.
- PR #113 remains untouched; do not alter its state.

### 19.2 Verified versus unverified

| Item | State | Evidence boundary |
|---|---|---|
| CPU Software Rasterizer CI / emulator checks | PASS | CI #44 and inherited test coverage; emulator evidence only |
| Standalone N6 Diagnostic build | PASS | CI #48 produced the diagnostic APK |
| Diagnostic UI fix (visible text styling / scrolling) | BUILT; DEVICE RESULT NOT RUN | CI proves build, not phone display behavior |
| Latest APK execution on TECNO LK7 | NOT RUN | No result from the corrected CI #48 APK |
| B3 N6 physical-device acceptance | NOT ACCEPTED | Must not be marked PASS until required physical-device evidence is captured |
| Full N6 coverage beyond this smoke diagnostic | NOT RUN / OPEN | FRAME_BUSY, cancellation races, process death/restart, descriptor leak counts, long-duration memory and throughput are not covered by this launcher diagnostic |

The earlier phone attempt with the previous diagnostic build showed the Run again button but no visible result text. The UI was subsequently adjusted in commit `29b7e990`; that adjustment has not yet been verified on the physical device. Do not infer PASS or FAIL from the earlier UI symptom.

### 19.3 First actions when the Owner resumes

1. Re-check PR #115 head, PR state and CI #48 artifact availability/expiry.
2. If the artifact is still available, use only the CI #48 APK and verify its SHA-256 before installation.
3. Test the diagnostic UI and Renderer readback on the Owner's TECNO LK7 using the supported on-device installation path; no ADB/USB/Wireless Debugging workaround.
4. Capture the displayed diagnostic result and classify each required item PASS / FAIL / NOT RUN / BLOCKED.
5. Resolve all required B3/N6 physical-device gates before starting B4.

### 19.4 Constraints preserved during pause and resume

- Keep PR #114 and #115 Draft / Open / Unmerged; keep PR #113 unchanged.
- Do not merge PRs, publish Official APKs, create releases, or alter Keystore, signing, updater or release workflow without explicit approval.
- Do not force-push, reset or rewrite Git history.
- Do not uninstall or clear data from the existing RAIN app.
- The available environment remains one TECNO LK7 Android 16 / API 36 / arm64-v8a phone with Termux; no PC or second Android device is available.
- Wireless debugging is locked on the device; do not attempt to bypass device/security restrictions or suggest ADB, USB or wireless-debugging paths.
- CI/emulator evidence must remain separate from physical-device evidence.

This checkpoint records the resume position only. It does not approve a merge, release, scope change, architecture change or waiver of any acceptance gate.

## 20. Owner resumed project execution — 2026-12-20

**PROJECT STATUS: ACTIVE / RESUMED.** The Owner has instructed that RAIN resume from the recorded pause checkpoint. The pause in §19 is retained as historical evidence; it is not the current project status. This is a continuation, not a restart: completed work and existing branches remain intact, and no earlier phase is to be repeated without evidence of a defect.

### 20.1 Current phase and acceptance boundary

- Browser roadmap is active at **B3 — Engine & Android Runtime Foundation**.
- **B3 is NOT ACCEPTED. B4 remains BLOCKED** until every required B3 acceptance gate, including physical-device N6 and applicable INSEE/N4/N9 requirements, has passed with evidence.
- CPU Software Rasterizer implementation and emulator/CI checks remain CI evidence only; they do not establish TECNO LK7 runtime acceptance.
- The original pause checkpoint in §19 identified N6 physical-device validation as the resume task. Subsequent work added PRs #116 and #117; those later changes are included in the current continuation record below and must not be discarded or mistaken for a completed acceptance gate.

### 20.2 Verified open PR state at resume

The following PRs were checked on GitHub on 2026-12-20. All remain Draft / Open / Unmerged:

| PR | Branch | Latest verified head | Current role |
|---|---|---|---|
| #114 | `feature/browser-b3-singto-cpu-rasterizer` | `e0eef2abbc3ddfa75d6ce15f3e39b585af3d8e47` | SINGTO CPU rasterizer |
| #115 | `feature/browser-b3-n6-standalone-diagnostic` | `9cf83d529d0cbe4b8fd7a88689af8a13d36f44b0` | Standalone N6 device diagnostic |
| #116 | `feature/browser-b3-n6-cancellation-race` | `3aebfd8f252f8d32a0f31ab294c58253f6114e40` | N6 cancellation-race coverage |
| #117 | `feature/browser-b3-process-death-acceptance` | `3474f002505944e5d3d9fb1dbd8eb9b8a99a5b1f` | Isolated Renderer process-death / automatic-rebind acceptance |

PR #117 targets `feature/browser-b3-n6-cancellation-race`. Preserve the existing PR stack and branch history. Do not merge, close, retarget, force-push or rewrite any of these branches without the required approval.

### 20.3 Latest PR #117 evidence and blocker

- Exact-head CI Run #96: [50620141719](https://github.com/actions/runs/50620141719), commit `3474f002505944e5d3d9fb1dbd8eb9b8a99a5b1f`, **FAILURE**.
- SINGTO unit tests, PFD transport, Renderer IPC, Cancellation and Descriptor Leak checks passed in that run; the Process Death instrumentation test failed during shell-command diagnostics.
- The captured `ps` invocation returned stderr `ps: bad __rain_exit_code=$?;`; the `logcat` invocation reported `-t '1500;' not in time format`. This demonstrates that the appended shell control syntax was passed as command arguments rather than interpreted by a shell.
- **No actual Renderer OS-process kill/rebind attempt was established by Run #96.** Therefore this run does not prove or disprove whether the Supervisor receives process-death callbacks. Do not classify the production cause as A, B or C from this run.
- Immediate technical task: verify the supported `UiAutomation.executeShellCommandRwe()` invocation contract and a safe way to execute a script through the returned stdin descriptor; correct the instrumentation helper, then obtain real PID/UID/kill/rebind evidence. Do not assume the API internally behaves like `Runtime.exec(String)` without source/API evidence.

### 20.4 N6 device artifact status

- Latest verified PR #115 head CI: Run `49915313591`, conclusion SUCCESS; artifact `singto-n6-device-test-apks`, ID `17054516795`, SHA-256 `49348f318fbe74dd7c37e41e55ffca72142de4e99f387f06223b578e1b98e8ad`, expiry `2026-12-23T22:07:58Z`.
- Latest verified PR #116 head CI: Run `49927429349`, conclusion SUCCESS; artifact `singto-n6-device-test-apks`, ID `17059937203`, SHA-256 `b43bf8fcfa8d8fba18dbdd209a93cb0a6d5cdca76353759258ca5d73862ddd79`, expiry `2026-12-23T23:10:40Z`.
- These artifacts belong to different PR heads and are not interchangeable. Select an APK only after verifying its source SHA, PR stack compatibility and embedded checksums. No claim is made that either artifact has been installed or executed on TECNO LK7.

### 20.5 Next execution order

1. Continue PR #117 from its current head; verify the Android API/AOSP contract for shell execution and repair only the instrumentation helper needed to obtain reliable command output and exit status.
2. Rerun exact-head CI and require actual process-death evidence: correct isolated PID/UID, old PID gone, new PID different, generation increment exactly once, successful PING after rebind, bounded repeated restarts, no stale/duplicate binds, and no FD leak.
3. In parallel with the approved B3 sequence, complete physical-device N6 validation using the exact verified diagnostic artifact selected from the current PR stack; capture displayed diagnostic result and Renderer readback on TECNO LK7.
4. Reconcile INSEE/N4/N9 and all remaining B3 gates from their own evidence. Keep any unavailable runtime test BLOCKED / NOT RUN.
5. Start B4 only after the complete B3 Acceptance Gate passes.

### 20.6 Preserved constraints

All existing project constraints remain unchanged: Hub & Spoke boundaries; Core must not know feature modules; no Browser/Downloader/Player logic in Core; no credential/header leakage into Renderer; isolated-process security and PFD/Cancellation lifecycle must remain; one TECNO LK7 Android 16/API 36/arm64-v8a device with Termux and no PC/second device; no ADB/USB/Wireless Debugging workaround; no uninstall or data clearing; no force-push/reset; no PR merge, Official APK, release, signing, keystore, updater or release-workflow changes without explicit approval.

This entry records the Owner's resume instruction and the verified continuation checkpoint only. It does not claim B3 acceptance or authorize B4, PR merge or release.

## 21. PR #117 shell-command harness correction — 2026-12-20

The PR #117 instrumentation shell helper has been corrected on its existing branch after confirming the Android platform implementation:

- Android API reference documents `executeShellCommandRwe()` descriptors as `[stdout, stdin, stderr]`.
- AOSP `UiAutomationConnection.executeShellCommandWithStderr()` invokes `Runtime.getRuntime().exec(command)`; it does not implicitly parse shell operators or variable expansion. This explains Run #96's literal `$?` / semicolon arguments and malformed `logcat -t` argument.
- The helper now starts the explicit executable `/system/bin/sh`, writes a bounded command script to descriptor index 1, closes stdin to deliver EOF, drains stdout and stderr concurrently from indices 0 and 2, and extracts the command exit code from the script's marker.
- Existing process-death assertions, PID/UID checks, restart expectations and timeouts were not changed.

**Implementation commit:** `6fb95bed016f7ec0730e5fb58c5b43e41e3f38f5` on `feature/browser-b3-process-death-acceptance`.

**Exact-head CI:** Run [#50630619647](https://github.com/actions/runs/50630619647), head `6fb95bed016f7ec0730e5fb58c5b43e41e3f38f5`, was observed QUEUED at the time of this record. No compile, instrumentation, process-death or rebind PASS is claimed yet.

The commit comparison against the prior PR #117 head `3474f002505944e5d3d9fb1dbd8eb9b8a99a5b1f` shows exactly one changed file: `RendererProcessDeathInstrumentationTest.kt`. No production source, manifest, release workflow, signing, updater or security configuration was changed. PR #117 remains Draft / Open / Unmerged. B3 remains NOT ACCEPTED and B4 remains BLOCKED.


## 22. Project-wide CI run-frequency standard — 2026-12-20

The Owner directed that RAIN reduce the **number of CI runs without reducing the testing or acceptance standard**. This is now a project-wide operating rule in `10_QUALITY.md §15.1`, with a pointer from `00_MASTER_INDEX.md`.

- Reduce redundant runs by batching related edits into one coherent validation commit/push.
- Inspect existing results and reuse evidence only when the exact SHA, workflow revision, test scope and relevant inputs match.
- Do not rerun an unchanged failing SHA without a specific diagnostic reason.
- For code/test failures, consolidate root-cause fixes before validating the new SHA. For confirmed infrastructure-only failures, retry failed jobs rather than successful jobs when supported.
- Preserve all existing CI triggers, configured jobs, test suites, assertions, timeouts, security checks, thresholds, Native Gates and physical-device acceptance requirements.
- Keep early diagnostic runs when correctness, risk or troubleshooting requires them; run-count reduction never takes priority over a necessary check.
- Record exact SHA and run/job evidence; CI PASS remains separate from product and physical-device acceptance.

**Implementation boundary:** This change establishes the project operating standard and does not modify any workflow file, source code, PR state, branch protection, release workflow, signing, keystore, updater or artifact distribution. Existing workflow behavior remains unchanged. PR #117 and B3 acceptance status are unaffected.


## 23. B3 process-death acceptance evidence refresh — 2026-12-20

### 23.1 PR #117 implementation and exact-head CI

- PR [#117](https://github.com/phukthaisongp1-collab/Rain/pull/117) remains **Draft / Open / Unmerged**.
- Latest tested head: `3fbc83bea80c6f19dd3fca33bba1c53594eec403`.
- Exact-head CI: [Run #50637090844](https://github.com/actions/runs/50637090844), conclusion **SUCCESS**.
- The change set adds a generation-scoped Renderer connection, deduplicates connection-loss callbacks, ignores stale callbacks/responses, posts unbind/rebind through the main Handler, and unbinds the terminal connection when the configured restart limit is reached.
- The process-death instrumentation now waits for the exact old PID and isolated UID to disappear, even when Android temporarily renames the dying process to `[RendererService]`. The restart-limit check also checks known renderer PIDs and ActivityManager process state.
- The test-only process-death command implementation exists only in `debug` and `n6Diagnostic` source sets. The main service dispatcher is gated by both `BuildConfig.DEBUG` and `BuildConfig.RAIN_IPC_DIAGNOSTICS`; the release variant does not contain the command implementation.

### 23.2 CI evidence — evidence class C (emulator/host)

Run #50637090844 validated the exact head above:

- JVM unit tests: 15 passed — `RendererSupervisorStateMachineTest` (1), `CpuSoftwareRasterizerTest` (10), and `RendererDisplayListCodecTest` (4).
- Baseline Android instrumentation: 10 passed — PFD transport (5), Renderer IPC (1), Cancellation (1), process death/rebind (2), and descriptor leak (1).
- Resize stress: 30 cycles passed.
- Delayed-frame stress: 30 runs passed; all 30 expected `FRAME_BUSY` outcomes were observed and all 30 frames were released.
- Process-death evidence: first isolated Renderer PID `3781` / UID `99001` / user `u0_i9001` was replaced by PID `4109` / UID `99002` / user `u0_i9002`; the generation advanced from 1 to 2 and PING/PONG worked after rebind. The test observed the dying PID under the temporary name `[RendererService]` and waited until the PID/UID row disappeared.
- After the second process death, the configured restart limit was reached, the exact PID was reaped, no third generation was created, no Renderer process row or ActivityManager ProcessRecord remained, and no `REPLAYED_OR_OUT_OF_ORDER` / `INVALID_RENDERER_HANDSHAKE` event was observed.
- Binder-crash rebind, PFD lifecycle, Cancellation and descriptor-leak checks passed.

Artifacts:
- Device-test APK bundle: artifact ID `17371131246`, digest `sha256:640f8c006a25171fa2bb6918dc94bc67e473917760ec22de6014ac4b4d1f8e10`, expires `2026-12-27T14:32:23Z`.
- Test reports: artifact ID `17370797262`, digest `sha256:11028b59da6e4d012dd59cae344b54cf9d735cd168180d14b58045ee69dcefc0`, expires `2027-01-03T14:32:25Z`.
- Diagnostic APK SHA-256: `514ea55827c276adff14eb9e7c403b2c510c0ad801f1e1ec5be6cafbed16619a`.

This is CI/emulator evidence only. It does not replace physical-device acceptance on the Owner's TECNO LK7.

### 23.3 INSEE and SINGTO native gate status

- SINGTO native build/rasterizer evidence: PR #114 head `e0eef2abbc3ddfa75d6ce15f3e39b585af3d8e47`, Run [#49169486234](https://github.com/actions/runs/49169486234), SUCCESS.
- INSEE build/provenance evidence: PR #112 head `1dd644e373081a886d9be353aa6f8c831ee0f450`, Run [#49941119803](https://github.com/actions/runs/49941119803), SUCCESS. The retained provenance archive SHA-256 is `38ee488467a20a8e7da4083fb90405deeb51f641abe167a21c85decc7d6b3b78`. It contains SBOM, license/notices, toolchain and ELF/dependency metadata, but no harness executable or runtime `.so` binaries. Therefore it does not establish INSEE Android runtime execution.

### 23.4 Physical-device blockers and signing boundary

- **N4 / INSEE:** physical Termux runtime remains **NOT RUN / BLOCKED**. The current provenance artifact contains no executable or matching runtime libraries. A binary diagnostic bundle must not be uploaded/transferred until the Owner explicitly approves after the existing license/provenance review.
- **N6 / SINGTO:** emulator instrumentation is PASS; physical-device runtime remains **NOT RUN**. The currently installed diagnostic package is `com.rain.browser.n6test`, installed from the earlier Run #48 APK (SHA-256 `40aeaba9e36b40785a39b8628a42617debe97b4bc301d8d8e4053f359dc4ece1`, signing certificate SHA-256 `3d3a261cf4ec6103759535a04d1c092f203db6d0d593d3d807570dc120963916`). The Run #50637090844 APK uses the same package ID but a different signing certificate SHA-256 `58d33197cb970a1108c173825f92e57335ff5c7a67d8e680f77042a0303c558d`. It cannot update the installed diagnostic app without uninstalling, which is not permitted. No installation was attempted.
- A safe physical N6 route requires separate Owner approval to use a stable **test-only** debug signing key and a new diagnostic package suffix such as `.n6test2`, allowing side-by-side installation without touching the official `com.rain.browser` package, production keystore or signing certificate.
- **N9:** combined INSEE/SINGTO physical smoke test remains **NOT RUN** until N4 and N6 device tests are completed.

### 23.5 Current phase decision

- PR #117's process-death/rebind CI acceptance is PASS at evidence class C.
- Overall B3 remains **NOT ACCEPTED / BLOCKED** by physical N4, N6 and N9 gates under `04_BROWSER.md §18.2`.
- B4 remains BLOCKED. Do not begin B4 implementation before B3 acceptance.
- PRs #112 and #114–#117 remain Draft / Open / Unmerged. No PR was merged, no Official APK was published, and no production signing, keystore, updater or release workflow was changed.
- The renderer lifecycle reference-app study and archive checksums are recorded in `04_BROWSER.md §21`.


## 24. Owner-approved N6 diagnostic replacement route and current GitHub snapshot — 2026-12-21

### 24.1 N6 diagnostic installation decision

- Owner approved uninstalling only the previous test-only diagnostic package `com.rain.browser.n6test` and installing the newer verified diagnostic APK. This approval does **not** apply to the official package `com.rain.browser`.
- A new signing key and package suffix such as `.n6test2` are **not required** for this replacement route. Do not create or rotate a test key, rename the diagnostic package, or change production signing.
- The earlier Run #48 diagnostic installation may be removed because it is a test-only package. Uninstalling it clears that diagnostic app's local data; this does not authorize uninstalling or clearing data from the official RAIN app.
- Before installation, verify the selected APK belongs to the intended exact CI artifact/head, confirm its embedded package ID is `com.rain.browser.n6test`, and verify the APK SHA-256 against the artifact evidence. The Run #50637090844 diagnostic APK SHA-256 recorded in §23.2 is `514ea55827c276adff14eb9e7c403b2c510c0ad801f1e1ec5be6cafbed16619a`.
- Physical N6 remains **NOT RUN** until the old test-only diagnostic is uninstalled, the verified APK is installed, and the full N6 render/readback/PFD test is executed on TECNO LK7. Capture the visible result, exact APK hash, device/runtime details and failure logs if any.
- N4 remains **NOT RUN / BLOCKED** pending a binary diagnostic bundle and the separate Owner approval required after license/provenance review. N9 remains **NOT RUN** until N4 and N6 are complete on compatible evidence.

### 24.2 Current open pull-request snapshot

GitHub was queried on 2026-12-21. The following PRs were OPEN and UNMERGED at the time of the query; this is a point-in-time snapshot, not a statement that their source is integrated into `main`:

| PR | Status at query | Current role |
|---|---|---|
| #117 | Draft / Open | Renderer process-death and automatic rebind |
| #112 | Draft / Open | INSEE B3 runtime diagnostics and provenance |
| #116 | Draft / Open | N6 cancellation-race hardening |
| #115 | Draft / Open | Standalone SINGTO N6 device diagnostic |
| #114 | Draft / Open | SINGTO CPU software rasterizer |
| #113 | Draft / Open | Renderer IPC foundation |
| #111 | Draft / Open | B3 baseline and native provenance audit |
| #110 | Draft / Open | B3 engine/runtime foundation specification |
| #103 | Draft / Open | RAIN Core HUB/module contracts |
| #106 | Draft / Open | Core S1–S9 integration review |
| #105 | Draft / Open | Core S1–S9 implementation |
| #99 | Open (not Draft) | Legacy downloader roadmap/reference documentation |
| #102 | Open (not Draft) | Phase 0 baseline audit documentation |
| #104 | Draft / Open | Legacy feature teardown |
| #96 | Open (not Draft) | All Video Downloader reference research |

No PR was merged, closed, retargeted or modified as part of this status refresh.

### 24.3 Current execution order

1. Verify the exact N6 APK artifact, package ID and SHA-256 before installing.
2. Uninstall only the old `com.rain.browser.n6test` diagnostic package; preserve official `com.rain.browser` and all of its data.
3. Install and execute N6 on TECNO LK7; report PASS/FAIL/NOT RUN strictly from observed device evidence.
4. Keep N4 blocked until its native diagnostic artifact transfer is separately approved after provenance review.
5. Run N9 only after N4 and N6 are complete on compatible exact heads.
6. B3 remains NOT ACCEPTED and B4 remains BLOCKED until all B3 acceptance criteria pass. B6 remains a separate integrated-runtime revalidation gate after B4/B5 as defined in `04_BROWSER.md §7` and `10_QUALITY.md §4`.

### 24.4 Preserved boundaries

No official app uninstall/data clearing, production keystore/signing-certificate change, package-ID change, updater/release-workflow change, PR merge, force-push/reset, Official APK or release action is authorized by this diagnostic replacement decision. The existing CI quality standard and every B3/B6 acceptance requirement remain unchanged.


## 25. Owner-approved phase test cadence — 2026-12-21

The Owner approved a project-wide validation cadence change, documented authoritatively in `02_DECISIONS.md §8.4`, `01_PROJECT.md §8.4` and `10_QUALITY.md §20`.

- Each Phase must complete its implementation before the consolidated validation cycle.
- Every Phase must pass its required CI/build/static/unit/integration/instrumentation suites and Emulator validation before phase closeout.
- Routine physical-device testing is deferred; mandatory device-specific cases are accumulated and executed during Final Integrated Acceptance after relevant implementations are integrated.
- This changes execution timing only. It does not waive N4/N6/N9 or any other physical/native/security/performance criterion. Those remain OPEN / NOT RUN until actual device evidence passes.
- Historical checkpoint statements in §§19–24 describe the decision and status at their recorded dates. Their routine per-Phase device-test timing is superseded by this Owner decision; historical results are not rewritten.

**Current B3 status is not automatically promoted:** existing source/CI, Emulator, license/provenance and physical-device evidence must be reconciled against the new cadence. N4/N6/N9 remain open for final acceptance; B3 may close its phase-validation gate only after its required implementation, CI suites and Emulator validation pass on compatible exact heads. Do not infer B4 readiness solely from this policy update.
## 26. Owner Decision — main-only workflow and current PR inventory (2026-12-22)

**Audit timestamp:** 2026-12-22 (GitHub repository query; all times returned by GitHub are UTC).  
**Main baseline before this documentation update:** 0b155a6954b8b13377cb884101ba1cc7e4fa2ca5.  
**Repository default branch:** main.

### 26.1 Owner workflow decision

- From 2026-12-22 until project completion, all new development work must be performed directly on main; do not create new branches.
- Existing Branches and PRs are legacy work inventory. They have not been consolidated merely because this policy was approved.
- Review every relevant existing work item individually; integrate valid, non-duplicate, dependency-ready work into main in a controlled order. Do not bulk merge, and do not merge stale, superseded, unsafe, unverified or out-of-scope changes.
- Keep existing PR/Branch states unchanged until each item has been reviewed and a separate action is justified. No PR was merged or closed by this documentation update.
- Never force-push, reset or rewrite main; preserve production signing, keystore, updater and Release Workflow boundaries.

### 26.2 Open PR inventory at audit time

GitHub search returned the following **19 OPEN / UNMERGED PRs**. This is a point-in-time inventory, not approval to merge and not proof that the listed work is present on main.

| PR | State | Title / role | Initial disposition for audit |
|---|---|---|---|
| #124 | Draft / Open | Integrated INSEE + SINGTO B3 foundation; head a98fe61c4f5bbc845a38a8100c945b6cba74e6a2, base feature/browser-b3-foundation | Primary B3 integration candidate; exact-head CI/Emulator and all gates must be reviewed before integration. |
| #123 | Draft / Open | Integrated B3 validation mirror | Superseded by #124 per its PR description; inspect for unique changes before deciding disposition. |
| #120 | Draft / Open | Standalone INSEE Android native runtime diagnostic | Review against #124 for unique required files and provenance/transfer constraints. |
| #117 | Draft / Open | Renderer process-death and automatic rebind tests | Check whether fully included in #124 and whether exact-head evidence remains valid. |
| #122 | Draft / Open | B3 quality-gate alignment with phase cadence | Documentation change; compare against current canonical 10_QUALITY.md before any integration. |
| #112 | Draft / Open | Isolated INSEE B3 runtime diagnostics | Check overlap with #120/#124 and preserve license/provenance restrictions. |
| #116 | Draft / Open | N6 renderer cancellation-race hardening | Check whether included in #124 and validate exact-head tests. |
| #115 | Draft / Open | Standalone SINGTO N6 device diagnostic | Review diagnostic-only scope and device acceptance evidence. |
| #114 | Draft / Open | SINGTO CPU software rasterizer v0 | Review source, dependency, IPC and tests against B3 architecture. |
| #113 | Draft / Open | Isolated Renderer IPC foundation | Review overlap and commit ancestry with #124 before integration. |
| #111 | Draft / Open | B3 baseline and native provenance audit | Documentation/evidence; reconcile against current artifacts and canonical docs. |
| #110 | Draft / Open | B3 engine and Android runtime foundation specification | Documentation/spec; compare against current canonical B3 requirements. |
| #103 | Draft / Open | RAIN HUB and module contracts | Core implementation candidate; review against current Core contracts and #105/#106. |
| #106 | Draft / Open | Core S1-S9 integration review | Integration candidate; inspect merge ancestry, changed files and CI before selecting. |
| #105 | Draft / Open | Core build S1-S9 | Core implementation candidate; compare with #106 and current main. |
| #99 | Open (not Draft) | Downloader repair roadmap and phase specifications | Legacy documentation candidate; reconcile with current canonical roadmap before reuse. |
| #102 | Open (not Draft) | Phase 0 initialization and legacy baseline audit | Historical documentation/evidence; preserve only still-relevant facts. |
| #104 | Draft / Open | Legacy feature teardown | High-impact source candidate; inspect full diff and fixed updater/release boundaries before any integration. |
| #96 | Open (not Draft) | All Video Downloader reference research | Research documentation candidate; verify relevance and provenance before reuse. |

### 26.3 Audit limits and next integration sequence

- The PR inventory above was queried from GitHub and confirms PR state/title. It is not a complete branch-by-branch diff audit; the remaining Branch inventory and each PR's changed files, ancestry, dependencies and CI evidence still require review.
- PR #124's description identifies it as the primary B3 integration PR and #123 as a superseded validation mirror. These descriptions are useful triage evidence only; the source trees and exact commits must still be compared.
- Do not infer that a PR is safe to merge because it is Draft/mergeable, has passing historical CI, or is described as an integration PR.
- Recommended audit order: (1) identify duplicate/superseded PRs and ancestry, (2) inspect Core and teardown foundations, (3) inspect B3 spec/evidence and native runtime dependencies, (4) compare B3 integration candidates, (5) integrate only verified changes on main, running required tests on the resulting exact main commits.
- At this checkpoint, **existing work consolidation is NOT COMPLETE**. No source-code change, PR merge/close, branch deletion, workflow change, signing/keystore change or release action was performed as part of this documentation update.
## 27. PR #124 detailed B3 integration audit (2026-12-22)

**Audit base:** current main at `a632da925e6bbb66001be8dd1fcac14433ab5c95`.  
**Primary candidate:** PR #124, head `a98fe61c4f5bbc845a38a8100c945b6cba74e6a2`, branch `integration/browser-b3-acceptance`.  
**Result:** **DO NOT INTEGRATE YET — base divergence, incomplete INSEE runtime gate, unresolved PR #116 delta, workflow trigger mismatch, physical-device acceptance and license/provenance restrictions.**

### 27.1 Exact PR identity and ancestry

- PR #124 is Draft/Open, base `feature/browser-b3-foundation` at `e5d62e00abe77f09cc75b0971bc48c14df8d6be4`, head `integration/browser-b3-acceptance` at `a98fe61c4f5bbc845a38a8100c945b6cba74e6a2`.
- PR #124 reports 299 commits, 53 changed files, 7,908 additions and 1 deletion. Its head is 299 commits ahead of its stated base with no commits behind.
- Comparing `main` to PR #124 head reports 305 commits ahead and 63 behind. The PR base branch itself is 6 commits ahead and 63 behind current main. Therefore PR #124 is not a direct, current-main-based integration candidate; do not merge it blindly or change its base without a full tree/diff reconciliation.
- The repository branch search returned 145 branch names (100 in the first page and 45 in the second). This is a name inventory only; exact head SHA, ancestry, reachability and relevance have not yet been audited for all 145 branches.

### 27.2 Related B3 PR ancestry and duplication

- The exact PR-head comparisons show PR #124 contains the ancestry of PR #110 (B3 spec), #111 (B3 baseline/provenance), #112 (INSEE diagnostics), #113 (Renderer IPC), #114 (SINGTO CPU rasterizer), #115 (N6 diagnostic), #117 (process-death acceptance) and #120 (INSEE Android diagnostic). These are not independent additions to merge again without checking for any post-ancestor commits.
- PR #123 has exactly the same head SHA as #124. Its own description explicitly calls it a superseded validation mirror and says not to merge it. Keep #123 out of any integration sequence; inspect only if a unique file/commit is later demonstrated.
- PR #116 head `3aebfd8f252f8d32a0f31ab294c58253f6114e40` is not identical to the ancestry in #124: comparison reports 158 commits ahead and 3 commits behind from #116 to #124. The three commits present on #116 but absent from #124 must be identified and their unique changes reviewed before closing or superseding #116. Do not assume the cancellation-race work is fully represented solely because #117 is in #124's ancestry.

### 27.3 Exact-head CI evidence

| Workflow | Run ID | Result | What the result establishes |
|---|---:|---|---|
| Renderer B3 IPC Tests | 50932438985 | SUCCESS | Renderer unit tests, debug assembly and Android 16 emulator instrumentation job completed successfully on the queried PR head. |
| SINGTO CPU Rasterizer Tests | 50932439205 | SUCCESS | SINGTO unit tests, debug/N6 diagnostic assembly and Android 16 emulator PFD instrumentation completed successfully. This is not physical-device acceptance. |
| INSEE B3 Runtime Diagnostics | 50932439024 | FAILURE | ARM64 SpiderMonkey build, x86_64 emulator build, JNI compilation, diagnostic APK packaging and APK verification steps succeeded; the Android 16 JSAPI test step failed during emulator ABI preflight, before the INSEE instrumentation test ran. |

INSEE failure diagnosis: the emulator-runner multiline script assigns and then reads `ABI_LIST` across script lines. The runner's per-line shell execution prevents the variable/trap state from persisting between lines. The correction is to move the complete preflight/test/logcat sequence into one checked-in shell script and invoke that file as a single `script:` command. Until a new exact-head run reaches and passes `InseeDiagnosticInstrumentationTest`, corrected JSAPI runtime remains NOT RUN / NOT ACCEPTED.

### 27.4 Integration blockers found in the PR diff

1. **Workflow branch filters:** the Renderer, SINGTO and INSEE workflows are scoped to existing `feature/browser-*` base/push branches. They do not provide the required `push` trigger for direct commits to `main`. Before moving these workflows to the main-only process, their triggers must be explicitly reconciled so main commits actually execute the relevant gates while existing PRs remain auditable.
2. **INSEE runtime:** the latest queried INSEE run did not execute the JSAPI instrumentation. A successful native compile or APK package is not proof that SpiderMonkey initializes/evaluates/shuts down correctly on Android.
3. **Physical-device gates:** the queried workflow evidence is emulator evidence. It does not close the required TECNO LK7 physical-device N4/N6/N9 prototype acceptance or the B3 physical runtime checks.
4. **License/provenance:** `B3_INSEE_LICENSE_AUDIT.md` in the PR explicitly states BLOCKED — NOT CLEARED FOR ARTIFACT TRANSFER OR REDISTRIBUTION. No INSEE native binary or APK may be transferred/released on this evidence.
5. **Diagnostic APK artifact:** SINGTO run #50932439205 uploaded `singto-n6-device-test-apks` (artifact ID `17493909244`, 9,432,600 bytes, expiry 2026-12-29) as a CI artifact. It is a test-only artifact, not an official release; nevertheless, under the current no-APK/native-binary publication boundary it must be treated as restricted and not distributed. The workflow's artifact publication step needs review before reuse. No artifact was deleted in this audit.
6. **Canonical docs conflict risk:** PR #124 carries older copies/edits of canonical `09_STATUS.md` and `10_QUALITY.md`. Do not replace current main documentation with those branch copies. Preserve current main as the canonical baseline and port only reviewed B3-specific evidence into it.

### 27.5 Current disposition and next steps

- PR #124 remains the primary B3 source candidate for further review, but is **NOT READY TO INTEGRATE**.
- PR #123 is a superseded mirror; do not merge it.
- PR #116 requires a three-commit delta audit before any disposition.
- Next sequence: (1) identify the three missing #116 commits, (2) fix the INSEE emulator runner in the candidate source and add main push triggers, (3) rerun exact-head Renderer/SINGTO/INSEE gates, (4) inspect all 53 changed files and reconcile canonical docs against current main, (5) obtain required physical-device and license/provenance evidence, then (6) construct a reviewed main integration that preserves current main history and does not rewrite refs.
- No source code, workflow, branch, PR state, CI run, artifact or release setting was modified by this audit. Existing-work consolidation remains **NOT COMPLETE**; B3 remains **NOT ACCEPTED**.

## 28. Main-only consolidation — Core S1–S9 integration and follow-up audit (2026-12-22)

### 28.1 PR #106 integration result

**PR #106: MERGED into main.** Merge commit: `5ba89ed574a65bcda1516013756ab74fc653cfc4`.

- PR head: `1c8115651981df68c10b7d2bb68b36bea884c8cd`; base at PR creation: `468287266690995c0a646225e911273992a5cf3d`.
- Integration tree: 178 changed files, 2,698 additions and 26,281 deletions.
- Comparison showed the current-main changes since the PR base were documentation-only (18 files); PR #106's changed-file set did not overlap those documentation updates. The merge therefore preserves current canonical documentation while integrating the reviewed source/build tree.
- Exact-head Android Build run `48287540440` completed SUCCESS. Its job included lint/debug assembly, unit tests, Android 16 instrumentation, and install-launch smoke tests; every reported step succeeded.
- No force-push, reset, branch deletion, tag or manual Release creation was performed.

### 28.2 Core / app boundary after merge

- Core S1–S9 is now present in the repository. It remains package-separated within the single Gradle module `:app`; `settings.gradle.kts` still includes only `:app`. No new Gradle module was introduced.
- Legacy Browser/Downloader/Player implementation was removed by the integrated teardown baseline; the updater entry path, FileProvider and updater path resource remain in the merged manifest.
- Application ID remains `com.rain.browser`; the merged app build file retains `versionName = "0.1.9"` and `versionCode = 10`. This is not the requested 1.0.0 update build and does not establish install-over acceptance.
- The Android Build workflow was adjusted by PR #106 to run the Android 16 emulator helper script. The separate `.github/workflows/android-release.yml` file was not changed by this integration.

### 28.3 Superseded Core foundation PRs

- PR #105 was based on PR #104's exact teardown head and is contained in the reviewed PR #106 integration ancestry.
- PR #104 and PR #105 were closed after PR #106 merged; GitHub reports their commits as merged/reachable from main. Their branches were not deleted.
- PR #106 is the selected Core integration. Do not re-merge PR #104 or #105 and do not delete their refs as part of this audit.

### 28.4 Main-push release-workflow side effect — monitor

The merge commit triggered two push workflows on `main` because the existing workflow path filters include `app/**`:

| Workflow | Run ID | State at audit | Evidence / boundary |
|---|---:|---|---|
| Android Signed Release Verification | 50944527211 | IN_PROGRESS | Existing `.github/workflows/android-release.yml`; signing secrets and keystore validation succeeded, signed APK build was running. |
| Android Build | 50944527217 | PENDING at last query | Must be checked on the exact merge commit before reporting post-merge CI. |

The existing release workflow has `push: branches: [main]` and runs a signed release APK build plus an unconditional CI artifact upload on a matching main push. Its GitHub Release preparation/publication steps are guarded by `startsWith(github.ref, 'refs/tags/v')`, so a normal `refs/heads/main` push does not satisfy those publication conditions. The workflow file was inspected and not modified. The signed APK build/artifact side effect remains a restricted CI artifact concern; no new tag or Official GitHub Release was created by this work. Do not treat this workflow run as authorization to distribute its APK artifact.

### 28.5 PR #116 three-commit delta audit

The three commits on PR #116 but not in PR #124 are:

| Commit | Change | Comparison with PR #124 |
|---|---|---|
| `4c17945344cde1eca8e08b160fbf1753566360e9` | Add the `feature/browser-b3-n6-cancellation-race` branch to SINGTO workflow PR filters | Already represented in PR #124's workflow. |
| `9b325dad23beba625369462373c0eac462ae0465` | Add the Renderer secret-exclusion script to workflow path filters and execute the sentinel step | **Unique required delta:** PR #124 contains the script but its workflow does not invoke it or include it in the path filters. |
| `3aebfd8f252f8d32a0f31ab294c58253f6114e40` | Add `.github/scripts/check-renderer-secret-exclusion.sh` | The identical 16-line script is already present in PR #124. |

Therefore PR #116 is mostly represented by PR #124, but is not a pure duplicate: preserve the unique workflow invocation/path-filter change when the B3 candidate is reconciled. Keep PR #116 open until that change is accounted for and B3 integration disposition is decided.

### 28.6 Current gates and remaining work

- Core S1–S9 source integration is on main; the exact PR-head Android Build CI passed. Post-merge main CI still requires the runs listed in §28.4 to complete and be checked.
- B3 is **NOT ACCEPTED**. PR #124 remains **NOT READY TO INTEGRATE** because INSEE JSAPI instrumentation did not run, physical-device acceptance is missing, license/provenance is blocked, workflow triggers/artifact handling need reconciliation, and the PR tree still needs a full current-main reconciliation.
- PR #123 remains a superseded mirror. PR #116's unique sentinel workflow delta must be preserved. No B3 source/workflow files were integrated by the Core merge.
- No version bump to 1.0.0, versionCode increase, install-over test, APK distribution, native binary transfer, signing change, Keystore change, Release workflow edit, tag or Official Release was performed.
- Continue the existing-work audit individually. Main-only development policy remains in force; do not create new branches, force-push, reset or rewrite main. Existing branches are not deleted merely because a PR is merged or closed.


## 29. Follow-up audit — cadence reconciliation and PR dispositions (2026-12-22)

### 29.1 Owner-confirmed Native Gate cadence correction

The Owner stated on 2026-12-21 that physical-device N4/N6/N9 execution remains required at Final Integrated Acceptance. PR #122 contained the corresponding one-paragraph correction to the canonical Quality document. That exact scope has been ported directly to main in commit `5f6e189394776ee5fd5194b3e50cd3adf84f6345`:

- B3 Phase Validation still requires its implementation, required build/static/unit/integration/instrumentation suites, Renderer IPC/PFD/cancellation/resource-lifecycle checks, INSEE native build/link and mandatory Emulator validation on compatible exact heads.
- Physical-device N4/N6/N9 execution is deferred to Final Integrated Acceptance; those gates remain OPEN / NOT RUN until final integrated device evidence passes.
- Deferral is not a waiver and does not allow Product Acceptance or Release.
- B6 revalidates N4/N5/N6/N9 on final integrated engine heads.

PR #122 was closed as superseded by this main commit; its branch was not deleted.

### 29.2 Additional PR dispositions

| PR | Disposition | Reason |
|---|---|---|
| #123 | CLOSED — duplicate | Exact same head SHA as #124; validation mirror only. #124 remains the B3 integration candidate. |
| #103 | CLOSED — superseded | Uses separate `:core/contracts` and `:core/hub` Gradle modules, conflicting with the approved initial single-`:app` module/package separation. Core S1–S9 is now integrated by #106. |
| #99 | CLOSED — historical/superseded | 2026-12-06 Downloader ARC/SPEC plan is superseded by current canonical B0–B14 and Owner-approved B2 architecture/phase ownership. |
| #102 | CLOSED — historical/superseded | Phase 0 inventory and baseline facts are represented in canonical project/status documents on main. |
| #96 | CLOSED — out of current scope | All Video Downloader reference research is outside the approved B1 dual-reference scope (Firefox-Research-Full.zip and RAIN-Research-Full.zip only). Retained as optional historical reference; no third-party source imported. |

All closures above preserve their source branches. No branch deletion or history rewrite was performed.

### 29.3 B3 constituent work inventory

PRs #110, #111, #112, #113, #114, #115, #117 and #120 are represented in the ancestry/tree of B3 integration candidate #124 and remain open pending the B3 integration decision. PR #116 remains open because its three-commit delta has one unique required change: its secret-exclusion sentinel invocation and path-filter additions are missing from PR #124's workflow, even though the sentinel script and cancellation-race workflow branch filter are already present there. Preserve that delta during any later B3 reconciliation.

PR #124 remains NOT READY TO INTEGRATE and B3 remains NOT ACCEPTED. The INSEE corrected JSAPI instrumentation did not execute in the last recorded exact-head run; license/provenance remains BLOCKED; physical-device N4/N6/N9 is reserved for Final Integrated Acceptance as described in §29.1.

### 29.4 Post-merge workflow status recheck

- Android Build run `50944527217` on merge commit `5ba89ed574a65bcda1516013756ab74fc653cfc4`: **CANCELLED**. Do not report post-merge Android Build PASS; only the pre-merge exact-head PR run `48287540440` is SUCCESS.
- Android Signed Release Verification run `50944527211`: remained **IN_PROGRESS** at the latest status query. The workflow has already validated signing secrets and the Keystore alias and was executing `Build signed release APK`. The subsequent APK verification and unconditional signed-APK artifact upload had not yet been observed as completed.
- The run is on `refs/heads/main`, not a tag. The workflow's GitHub Release preparation/publication steps require `refs/tags/v*` and therefore are not eligible on this main push. Nevertheless, the signed APK build and CI artifact upload remain a restricted side effect; do not distribute any resulting artifact. The workflow file and signing configuration were not changed.
- The connected GitHub actions do not expose a workflow-cancel operation in this session. A human with repository Actions access must cancel run `50944527211` if the signed APK CI artifact is not permitted. Until its terminal state is checked, the run remains an outstanding operational risk.

### 29.5 Consolidation checkpoint

- Core S1–S9: integrated into main by merge commit `5ba89ed574a65bcda1516013756ab74fc653cfc4`; pre-merge exact-head Android Build CI passed; post-merge Android Build was cancelled.
- B3: not integrated and not accepted.
- Main-only policy: remains active; no new branch created.
- Signing, Keystore, Release workflow, app identity and version metadata were not edited. No tag or GitHub Release was created.
- Existing-work consolidation is still INCOMPLETE while B3, remaining open PRs and branch inventory require their own review and acceptance.


## 30. B3 candidate reconciliation against post-Core main (2026-12-22)

A fresh tree inspection after the Core S1–S9 merge found that PR #124's base/head are still on the pre-Core application tree:

- PR #124 base: `e5d62e00abe77f09cc75b0971bc48c14df8d6be4`.
- PR #124 head: `a98fe61c4f5bbc845a38a8100c945b6cba74e6a2`.
- Current main contains the Core S1–S9 tree from merge `5ba89ed574a65bcda1516013756ab74fc653cfc4`.
- Current main `MainActivity.kt` is the Compose Core module home and `RainApplication.kt` is Hilt-enabled; PR #124 head still contains the legacy WebView `MainActivity` and legacy `RainApplication`.
- Current main `app/build.gradle.kts` includes Compose compiler, KSP and Hilt plugins/dependencies; PR #124 head has the earlier Android application-only plugin set plus its B3 diagnostic build types.
- Current main `AndroidManifest.xml` retains the updater/FileProvider and Core launcher path without legacy feature services; PR #124 head still has the pre-teardown legacy feature components plus the Renderer service.

The GitHub compare endpoint's file list is not sufficient to prove a safe merge here because the comparison spans divergent histories and a large commit range. Direct file inspection confirms that PR #124 is **not a current-Core-based tree**. A future B3 integration must preserve the current Core MainActivity, Hilt setup, Compose dependencies, updater/FileProvider, and the current manifest teardown while porting only the required B3 engine/diagnostic additions. Do not merge or retarget PR #124 directly, and do not restore legacy Browser/Downloader/Player code.

This is an additional reconciliation blocker, separate from the INSEE runtime, workflow, physical-device and license/provenance gates. No source files were changed by this inspection.


## 31. Historical PR inventory consolidation checkpoint — pre-B3 integration snapshot (2026-12-22; superseded by §32)

This is the inventory snapshot immediately before the B3 main integration and closure of PR #124/#116. The current PR disposition and B3 closeout are recorded in §32.

A fresh GitHub search at that earlier checkpoint returned exactly **two OPEN PRs**:

| PR | Current state | Remaining reason |
|---|---|---|
| #124 | Draft / Open | Sole B3 integration candidate. Not ready to integrate: its tree must be reconciled with post-Core main and the B3 gates remain incomplete. |
| #116 | Draft / Open | Holds the unique Renderer secret-exclusion workflow invocation/path-filter delta not present in #124. Keep until this delta is ported/accounted for. |

All other PRs from the 19-item inventory in §26 are now either merged (#104, #105, #106) or closed with an explicit superseded/out-of-scope disposition (#96, #99, #102, #103, #110, #111, #112, #113, #114, #115, #117, #120, #122, #123). Closing/merging did not delete their branches. No branch cleanup or mass deletion was performed.

Comments were added to #124 and #116 recording the exact reconciliation requirements and unique delta. No B3 source or workflow change was made on main. Main-only development policy remains active.

**Consolidation status:** Core S1–S9 is integrated; the PR inventory has been reduced to the two active B3 work items; complete project consolidation is still INCOMPLETE because B3 is not accepted and the remaining branch inventory has not been exhaustively reconciled.



## 32. B3 Phase Validation closeout — 2026-12-22

### 32.1 สถานะการปิด Phase

**B3 PHASE VALIDATION: PASS / CLOSED**

ปิด B3 Engine & Android Runtime Foundation ตาม Owner-approved cadence ใน `04_BROWSER.md` §20 และ acceptance criteria ใน `10_QUALITY.md` §20.6 บน source commit `e5f8a2314ed30d357a2c24066eac6ff345db49df` (branch `main`). การปิดนี้หมายถึง B3 Foundation/Phase Validation ผ่าน ไม่ได้หมายถึง Production Browser Engine หรือ B14 Product Acceptance เสร็จแล้ว

### 32.2 Exact-main workflow evidence

ทุก workflow ด้านล่างรันบน SHA เดียวกันและจบด้วย SUCCESS:

| Workflow | Run / Job | ผลและขอบเขต |
|---|---|---|
| Android Signed Release Verification | [50948357899](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357899) / 157281330451 | Signed APK verification ผ่าน |
| Android Build | [50948357923](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357923) / 157281330964 | 68 unit tests, 15 Android instrumentation tests และ Android 16 install/launch smoke ผ่าน |
| Renderer B3 IPC Tests | [50948357736](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357736) / 157281329239 | 68 unit tests ผ่าน; instrumentation 16 PASS, 0 FAIL, 1 intentional skip |
| SINGTO CPU Rasterizer Tests | [50948357906](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357906) / 157281330142 | 15 unit tests; baseline instrumentation 10/10; resize 30 cycles; delayed-render 30 runs ผ่าน |
| INSEE B3 Runtime Diagnostics | [50948357944](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357944) / 157281330559 | ARM64/x86_64 build, JNI/harness compile, Android 16 Emulator legacy/corrected JSAPI probes และ provenance collector ผ่าน |

Renderer workflow มี 1 test ที่ skip เพราะ debug build ปิด `RAIN_IPC_DIAGNOSTICS`; test เดียวกันถูกรันจริงใน SINGTO/N6 diagnostic mode และผ่านด้วย delayed-render 500 ms. ไม่ได้นับรายการ skip เป็น PASS ของ Renderer workflow

### 32.3 INSEE root-cause evidence

Android 16 Emulator ใช้ primary ABI `x86_64` (ABI list มี `x86_64, arm64-v8a`). Legacy negative control ที่ข้าม `JS::InitSelfHostedCode` ทำให้เกิด SIGSEGV / exit 139 ที่ `JS_NewGlobalObject` พร้อม null-address fault. Corrected sequence ที่เรียก `JS::InitSelfHostedCode(cx)` ก่อนสร้าง global ผ่านทุก stage, JavaScript evaluation ได้ผล 42, GC/interrupt callback/context destroy และ `JS_ShutDown` ผ่าน

นี่เป็น runtime confirmation บน Emulator x86_64; ไม่ใช่ physical ARM64 runtime result. Physical N4 remains OPEN / NOT RUN until B14.

### 32.4 SINGTO / N6 evidence

SINGTO/N6 baseline 10/10 passed รวม process death/rebind, cancellation, PFD transport และ descriptor lifecycle. Resize/viewport 30 cycles ผ่าน. Delayed-render 30 runs พบ `FRAME_BUSY` ครบ 30 ครั้งและ release ครบ 30 ครั้ง. SINGTO v0 ใน B3 เป็น Kotlin CPU software rasterizer test backend; production native SINGTO backend/N5 ยังเป็น B6 gate.

### 32.5 License, artifact และ Release boundary

INSEE provenance artifact มี source revision, SBOM, license notices, SHA-256, ELF header และ dynamic dependency evidence เท่านั้น. Product SBOM มี 163 components ที่ไม่มีรายการขาด license declaration; build-tooling SBOM มี 1,263 components และ 9 รายการที่ยังไม่มี license declaration. จึงคง License/Provenance gate เป็น BLOCKED สำหรับ INSEE app integration, APK packaging, binary transfer หรือ redistribution. ไม่มี INSEE APK/native binary ถูก upload หรือส่งไปยังโทรศัพท์

Signed Release Verification workflow เดิมสร้าง Actions artifact `rain-signed-release-apk` (artifact ID `17501726156`) ตามพฤติกรรมเดิม; ไม่ได้สร้าง GitHub Release และตรวจใน APK แล้วว่าไม่มี `libmozjs` หรือ `libmozglue`. ไม่มีการแก้ Keystore, Signing หรือ Release workflow.

### 32.6 Main-only disposition และงานที่ยังค้าง

- PR #124 และ #116: Closed / Not merged หลัง port เฉพาะ B3 deltas เข้า main; branches เดิมยังคงอยู่. ไม่มี open PR เหลือจาก B3 audit ณ จุดปิดงาน.
- ไม่สร้าง branch ใหม่, ไม่ merge PR, ไม่ force-push/reset และไม่ลบ branch.
- Application ID `com.rain.browser`, versionName `0.1.9`, versionCode `10` คงเดิม; ไม่มี install-over-old-version test ในงาน B3 รอบนี้.
- B4 ถูกปลดล็อกจาก B3 Phase Validation และเริ่มดำเนินงานแล้ว; สถานะยัง IN PROGRESS / NOT ACCEPTED.
- Physical N4/N6/N9 ยังคง OPEN / NOT RUN และต้องทดสอบใน B14 Final Integrated Acceptance; N5 production SINGTO backend remains B6.
- B6 และ Product Acceptance ยังไม่ผ่าน.


## 33. B4 Web Platform Foundation — execution checkpoint (2026-12-22)

- Owner authorized completion of B4 within the existing project constraints.
- B4 support profile: `docs/modules/browser/B4_FOUNDATION_PROFILE.md`.
- Profile documentation commit: `aed7f43b4f95615aaf511a3a3613bc7032584431`.
- Initial Kotlin foundation commit: `63884e84083434fd4115d28173c17e8e1973a859`.
- Initial selector/test correction commit: `83308253601403ed65c15a2c5064caa00556bd5c`.
- Current implementation includes bounded HTML tokenization and basic document tree construction, DOM node/attribute/mutation/query primitives, CSS rule/declaration parsing and bounded selector/cascade calculation, target-level EventTarget contract, deterministic task/microtask/timer scheduler, Window/Console façade, and inert resource request validation.
- Current Android Build workflow run `50957149863` is running on exact source SHA `83308253601403ed65c15a2c5064caa00556bd5c`; result not yet known.
- B4 status: **IN PROGRESS / NOT ACCEPTED**. Parser differential coverage, full profile regression, Android 16 Emulator B4 integration evidence and acceptance review remain outstanding.
- No INSEE binary was integrated or packaged. No new dependency, manifest, Core contract, Renderer B3 IPC, Signing, Keystore or Release workflow change was made. No APK was transferred or published.


## 34. B4 DOM EventTarget scope amendment — Owner-approved (2026-12-22)

- Owner approved adding DOM node-to-node Event Bubbling/Capture to B4; this supersedes the earlier exclusion in Support Profile v1.
- Canonical scope is now Support Profile v2 in `docs/modules/browser/B4_FOUNDATION_PROFILE.md` §3 and Acceptance Evidence §7.
- Required behavior: ancestor capture, target capture then target non-capture, conditional ancestor bubbling, stopPropagation, stopImmediatePropagation, cancelable preventDefault/defaultPrevented, once/removal and listener-list mutation semantics.
- Event propagation uses a parent-chain snapshot. Generic EventTargets remain target-only. Composed/shadow events, slots, shadow DOM, pointer/hit-testing integration, layout and navigation/network behavior remain out of scope.
- `10_QUALITY.md` §5.4 and `04_BROWSER.md` §23 are aligned with this decision.
- Source and regression tests implementing this amendment are present on `main`; the latest B4 source/test commit is `c33cfc31361106ce3046ce2807bd5d1e44251419`. This decision is a scope approval, not B4 acceptance; B4 remains IN PROGRESS / NOT ACCEPTED until all required suites and exact-commit Android 16 Emulator evidence pass.


## 35. B4 detailed source audit and validation checkpoint — 2026-12-22

### 35.1 Source and test corrections on main

The Owner-authorized B4 audit continued directly on `main`; no branch was created. The following corrections and coverage additions are present:

| Area | Change | Commit |
|---|---|---|
| DOM mutation | Recalculate insertion/replacement indices after moving a sibling; handle insert-before-self and replace-self as no-ops | `f86fa9f38e6ee04fea9f3218835c5c64076bb036` |
| HTML tree construction | Keep following title/style content in the head and close an open paragraph even when inline descendants are nested | `f86fa9f38e6ee04fea9f3218835c5c64076bb036` |
| CSS selectors | Parse descendant whitespace outside quoted attribute values; validate compound selectors so unsupported attribute operators fail closed | `f86fa9f38e6ee04fea9f3218835c5c64076bb036` |
| CSS rule handling | Split selector lists outside attribute-value quotes and keep unsupported/nested at-rules inert rather than leaking nested declarations into the flat rule set | `ad172ae9e29eac0a7358211bb7becba177f9020b` |
| Resource contract | Reject control characters in request IDs and Accept metadata, malformed/oversized ports, unsafe schemes, stale generations and credential-bearing URL user-info | `ad172ae9e29eac0a7358211bb7becba177f9020b` |
| Regression tests | Expand B4 JVM tests to 31 cases, including DOM sibling moves, head placement, nested paragraph closure, CSS specificity/important/unsupported rules, event path snapshots, timer ordering/teardown and resource bounds | `3f964d6ae321f7ca1988c5c3fcb64eabd93e65d5` |
| Android integration tests | Exercise head placement and quoted CSS attribute selectors in the Android instrumentation suite (2 B4 instrumentation tests total) | `c33cfc31361106ce3046ce2807bd5d1e44251419` |
| Profile security clarification | Record that ResourceRequest has no caller-supplied header map or credential-bearing request-context field | `df8c6c55e3c28e026d94cc881998f9f454941116` |

The above commits are the source/test/documentation audit trail. The latest B4 source/test commit is `c33cfc31361106ce3046ce2807bd5d1e44251419`; the current canonical profile and phase documentation were subsequently updated on `main`.

### 35.2 CI evidence and limits

The previously observed green workflows remain valid only for their exact earlier commit:

| Workflow | Run / Job | Exact tested commit | Result |
|---|---|---|---|
| Android Build | [51032332740](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51032332740) / 157559272087 | `3c58ce5e9f9c1ecc5fb8d3b9759252c295a803e8` | SUCCESS — lint, debug build, unit tests, Android 16 instrumentation and smoke |
| Android Signed Release Verification | [51032333125](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51032333125) / 157559272931 | `3c58ce5e9f9c1ecc5fb8d3b9759252c295a803e8` | SUCCESS — signed APK build, signature and app identity/version metadata verification |

A fresh query for workflow runs and combined status on the corrected source/test head returned no runs/status checks. The earlier green runs predate the source and test corrections and must not be reused as PASS evidence for the corrected tree. No claim is made that the 31 JVM tests or 2 B4 Android instrumentation tests have passed on the corrected head.

### 35.3 Current disposition

- B4: **IN PROGRESS / NOT ACCEPTED**.
- Remaining mandatory work: execute the full B4 JVM and Android instrumentation suites, lint/build, and Android 16 Emulator validation on one final exact `main` commit; inspect logs and record each Support Profile v2 Acceptance Evidence item.
- Parser differential/corpus coverage and any profile gaps not proven by the current bounded regression suite remain OPEN / NOT VERIFIED.
- Existing B3 tests must remain green on the final exact commit.
- INSEE License/Provenance remains BLOCKED for app integration, APK packaging, native binary transfer or redistribution. No INSEE binary was integrated.
- No Keystore, Signing Certificate, Application ID, version metadata, updater, Release workflow, GitHub Release, tag, or APK distribution action was authorized or changed by this audit.
- The previously uploaded Signed Release Verification artifact remains restricted; do not download, distribute or transfer it without separate Owner approval.

This checkpoint records code and tests present on `main`; it does not close B4 or claim CI/Emulator PASS.


## 36. Browser B4–B14 roadmap reconciliation — historical checkpoint as of 2026-12-22

**Historical snapshot:** the B4 status recorded in this section reflects the state on 2026-12-22 only. It is superseded by the final B4 Phase Validation closeout and current project checkpoint in §37 (2026-12-23). Do not use this section's earlier B4 IN PROGRESS / NOT ACCEPTED status as the current status.

### 36.1 Audit findings and conflicts corrected

A cross-document review of `04_BROWSER.md`, `B4_FOUNDATION_PROFILE.md`, `10_QUALITY.md`, `02_DECISIONS.md`, `03_CORE.md` and `00_MASTER_INDEX.md` found these conflicts:

1. The roadmap described Browser and Downloader work as concurrent while the progressive planning rule requires one Phase at a time. The revised rule is dependency-first Phase sequencing; only explicitly independent subtasks may overlap without bypassing a Phase Gate.
2. B2 explicitly deferred HLS/manifest child-resource enumeration, but the old B10 description reintroduced an HLS subset. HLS/manifest remains deferred and is removed from the active Downloader Engine Phase scope.
3. The old B6 description coupled production readiness to physical N4/N6/N9 completion, while the Owner-approved cadence defers those physical tests to B14. B6 now validates SINGTO production readiness on CI/host/Emulator; physical N4/N6/N9 remain mandatory at B14.
4. Historical N5 ARM64 build/feature-closure PASS was easy to misread as production SINGTO acceptance. The revised plan explicitly separates historical N5 evidence from the B6 production backend gate.
5. The old §10 instructed restarting at B0, conflicting with B0–B2 completion and B3 Phase Validation closeout. The revised rule preserves B0–B3 completion and resumes at B4.
6. The Core document showed a separate `:core` Gradle module and stale PR #105/#106 unmerged status. It now describes Core/Feature as logical packages within the current single Gradle module and records the main integration evidence.

### 36.2 Revised B4–B14 execution order

| Phase | Revised scope | Status |
|---|---|---|
| B4 | Web Platform Foundation | IN PROGRESS / NOT ACCEPTED |
| B5 | Layout & Rendering Foundation | NOT STARTED |
| B6 | Production Rendering & Native Readiness (SINGTO production gate; INSEE license gate remains independent) | NOT STARTED |
| B7 | Browser Host, Navigation & Network | NOT STARTED |
| B8 | Browser Product UI & Controls | NOT STARTED |
| B9 | Browser Background Media Observation | NOT STARTED |
| B10 | Downloader Candidate Review & User Selection | NOT STARTED |
| B11 | Downloader Engine & Queue (HLS/manifest remains deferred) | NOT STARTED |
| B12 | Player & Offline Integration | NOT STARTED |
| B13 | Compatibility, Stability, Security & Performance | NOT STARTED |
| B14 | Final Integrated Acceptance, including physical N4/N6/N9 | NOT STARTED |

B0–B2 remain COMPLETED and B3 remains PHASE VALIDATION PASS / CLOSED. No completed Phase was reopened or reimplemented by this documentation change.

### 36.3 Hard gates preserved

- INSEE License/Provenance remains BLOCKED for app integration, APK packaging, native binary transfer or redistribution. No B6 wording authorizes bypassing this gate.
- If INSEE remains blocked, JavaScript execution must remain disabled; B7 and later work must not claim JavaScript-capable compatibility. B14 Product Acceptance cannot pass until the required INSEE legal/provenance and runtime gates are cleared.
- N4/N6/N9 physical-device tests remain OPEN / NOT RUN until B14; Emulator results do not replace physical evidence.
- B6 production SINGTO acceptance is distinct from historical N5 ARM64 build/feature-closure evidence.
- HLS/manifest child-resource enumeration remains DEFERRED; re-entry requires a separate Owner decision and feasibility/security/acceptance review.
- Main-only development, no new branches, no force-push/reset, and all signing/release constraints remain unchanged.

### 36.4 Latest B4 source/CI checkpoint

- Latest B4 source/test commit at the time of this audit: `6e8766bca9981c32c54dad3aa105f707d8a3db4e`.
- Android Build Run [51058010945](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51058010945), workflow run #2147: **SUCCESS**. Job steps for lint/build, unit tests and Android 16 instrumentation/install-launch smoke all completed successfully.
- Android Signed Release Verification Run [51058010939](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51058010939), workflow run #87: **SUCCESS**. Signed APK build, signature verification and application identity/version checks passed; GitHub Release preparation/publication were skipped. The pre-existing workflow uploaded its normal signed APK Actions artifact; it remains restricted and must not be downloaded, distributed or transferred without separate Owner approval.
- B4 remains **IN PROGRESS / NOT ACCEPTED** until the Support Profile v2 criteria are mapped individually to source/tests and exact-SHA Emulator evidence, including parser/corpus gaps, and the remaining acceptance review is complete.

### 36.5 Documentation-only commits

- `b474d620bbc6fe0af3aaaf0ac61cd8970ea6b6cd` — revised canonical B4–B14 roadmap, phase disposition and B4 checkpoint.
- `0f32d6e4884342ea4d29cce139e074a2fd8a5a0b` — aligned phone/Emulator/physical-device mapping with revised Phase order.
- `f96f0296961bca7d6685663fcc8bc0f252b89e50` — corrected Core logical-module diagram and main integration status.

These commits change documentation only; no Browser/Core source, build configuration, manifest, dependencies, Core contracts, Native binaries, signing configuration or Release workflow were changed.


## 37. B4 Web Platform Foundation — Phase Validation PASS / CLOSED — 2026-12-23

### 37.1 Final source and CI identity

- Repository branch: `main`.
- Exact B4 source/test commit: `2877fe5b363edac9c91325bb0d19f207086b7baa`.
- Android Build workflow Run [#2172 / 51095221264](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51095221264): **SUCCESS**; job `Lint, Unit Tests, Android 16 Instrumentation, and Debug APK` completed successfully.
- Signed Release Verification Run [#95 / 51095221331](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51095221331): **SUCCESS**; signed APK build, signature verification and application identity/version metadata verification completed successfully. Release asset preparation and GitHub Release publication were skipped.
- The signed APK Actions artifact was produced by the existing workflow and remains restricted. It was not downloaded, distributed or transferred. No GitHub Release or tag was created.

### 37.2 Verified test results

| Suite | Result |
|---|---:|
| All unit tests | 115/115 PASS |
| B4 unit tests | 47/47 PASS |
| Android 16 instrumentation | 20/20 PASS |
| B4 instrumentation | 5/5 PASS |
| Android 16 install/launch smoke | PASS |
| Lint | Build PASS; 33 warnings retained |

The Run #2172 test artifact reports zero unit-test failures/errors/skips and zero instrumentation failures/errors/skips. Android 16 Emulator API 36 was used. The install/launch smoke reported `SMOKE_RESULT=PASS` and the app process remained stable for the recorded 30-second interval. The platform differential test provider was `com.google.android.webview` version `133.0.6943.137`.

### 37.3 Final parser differential coverage

The final B4 Android instrumentation suite contains five tests:
- `htmlParserMatchesPlatformParserForDeclaredSubset`
- `htmlParserMatchesPlatformListAndTableRecovery`
- `htmlParserMatchesPlatformMalformedParagraphAndCommentRecovery`
- `androidRuntimeDispatchesDomCaptureAndBubbleEvents`
- `androidRuntimeExecutesDeclaredWebPlatformFoundation`

The final unit suite includes the regression for unquoted URL trailing slashes versus the HTML self-closing flag, along with the existing tokenizer, tree-construction, DOM, EventTarget, CSS, scheduler and resource-contract tests. Differential results apply only to the tested fixtures and declared subset; they do not establish full HTML-standard conformance.

### 37.4 Reference-study and limitations record

- Firefox archive SHA-256: `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`; decompiled Java wrappers were inspected, but the archive does not expose the complete native HTML parser/DOM implementation.
- RAIN-Research archive SHA-256: `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`; the inspected browser uses Android WebView and does not contain an independent custom HTML parser/DOM engine.
- Both inputs are decompiled APK research archives, not original source projects or complete original test suites. Static inspection is not runtime proof. No code, assets, binaries or dependencies were copied from either archive.

### 37.5 Phase disposition and next step

**B4 is PHASE VALIDATION PASS / CLOSED.** The implementation and tests are mapped to the Owner-approved B4 Support Profile v2, and the required CI/test and Android 16 Emulator validation passed on the exact final B4 source/test SHA.

**B5 — Layout & Rendering Foundation is PHASE VALIDATION PASS / CLOSED** on accepted source/test SHA `acd5d92d47e05d2359808f357b2b9592e2441b86`. The implementation profile, reference-study findings, traceability matrix and detailed B6 entry plan are recorded in [04_BROWSER.md §24.8–§24.9](04_BROWSER.md). **B6 — Production Rendering & Native Readiness is the next phase and is READY TO PLAN / NOT STARTED.**

The following gates remain unchanged:
- B6 Production SINGTO readiness is separate; the CPU rasterizer remains prototype/test backend until B6 acceptance.
- INSEE License/Provenance remains BLOCKED for app integration, APK packaging, binary transfer and redistribution; JavaScript execution remains disabled.
- N4/N6/N9 physical-device tests remain OPEN / NOT RUN and deferred to B14.
- No navigation/network, Browser UI, media observation, Downloader, Player/Offline or final Product Acceptance phase is declared complete.
- Application identity/version, Keystore, signing, release workflow and artifact restrictions remain unchanged.


## 38. B5 Layout & Rendering Foundation — Phase Validation closeout (2026-12-23)

**Decision: B5 PHASE VALIDATION PASS / CLOSED** on exact source/test commit `acd5d92d47e05d2359808f357b2b9592e2441b86`.

### 38.1 Final implementation and test evidence

- Android Build Run [#2234 / 51238149926](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149926): SUCCESS. Unit Tests 141/141; Android 16 API 36 instrumentation 26/26; zero failures/errors/skips. B5-specific unit tests 26/26 and B5-specific Android instrumentation tests 6/6.
- Android 16 install/launch smoke: `SMOKE_RESULT=PASS`; app process PID 4866 remained stable for the full 30-second observation. WebView provider `com.google.android.webview 133.0.6943.137`.
- Lint and Debug Build passed. Lint reported 35 warnings; they remain recorded and were not waived.
- SINGTO CPU Rasterizer Run [#179 / 51238149875](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149875): SUCCESS. CPU rasterizer 10/10; Renderer display-list codec 4/4; supervisor state machine 1/1. Android PFD/renderer baseline suite 10/10; 30-cycle viewport-resize test 1/1; delayed-release 30-run test 1/1.
- N6 diagnostic metrics: baseline client sends 113, PFD reads 61, FRAME_BUSY replies 0, successful render releases 113. Delayed-release experiment: FRAME_BUSY replies 30, successful render releases 30. These are emulator diagnostic results, not physical-device acceptance.
- Renderer B3 IPC regression Run [#122 / 51238149883](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238149883): SUCCESS; B3 remains closed.
- Signed Release Verification Run [#149 / 51238150050](https://github.com/phukthaisongp1-collab/Rain/actions/runs/51238150050): SUCCESS. Signed APK, signature and app identity/version checks passed; GitHub Release asset preparation/publication were skipped. The signed APK remains a restricted CI artifact and was not downloaded or distributed.

### 38.2 Accepted B5 profile and limits

- B5 uses a detached DOM snapshot and enforces DOM, text, attributes, CSS rules/declarations/selectors, layout depth/coordinate, text-line, display-list and frame-byte bounds.
- Device scale defaults to 1.0 and converts CSS geometry/text metrics to output pixels; viewport output dimensions are device pixels and scroll offsets are CSS pixels.
- Supported overflow modes are `visible` and `hidden`; `auto` and `scroll` are unsupported and fail closed.
- Display List construction and Renderer codec share a 256-command maximum. RGBA frame allocation is limited to 32 MiB.
- Text uses Android `StaticLayout` and platform font fallback; inline descendants are flattened with parent style in this initial subset. Child-specific inline style fidelity and full CSS/browser compatibility are not claimed.
- The CPU rasterizer and B5PageRenderer remain prototype/test implementation, not Production SINGTO.

### 38.3 Reference study and deferred gates

- Firefox decompiled `NestedGeckoView.java` and `BaseBrowserFragment.java` provided host nested-scroll and browser UI lifecycle observations, not native Gecko layout/paint internals.
- RAIN-Research `qg3.java`, `te5.java` and `ug3.java` showed Android WebView host setup, scroll/touch callbacks and page/render-process lifecycle handling. The sample does not contain an independent layout/render engine. Its permissive mixed-content setting was not adopted.
- Both archives are decompiled APK research inputs; static inspection is not runtime proof. No code, assets, binaries or dependencies were copied.
- Production SINGTO remains a separate B6 gate. INSEE License/Provenance remains BLOCKED independently; JavaScript execution remains disabled.
- Physical-device N4/N6/N9 and actual-device rendering/readback remain OPEN / NOT RUN and deferred to B14.

### 38.4 Next phase

**B6 — Production Rendering & Native Readiness is READY TO PLAN / NOT STARTED.** Its detailed work packages and exit gates are recorded in [04_BROWSER.md §24.9](04_BROWSER.md). B6 implementation must not begin before its entry decisions are reviewed and approved.

 
## Documentation alignment note — Reverse Engineering methodology

On 2026-12-24, the Owner directed that the project planning documents adopt evidence-led Reverse Engineering as the governing method across all applicable phases, with reference-file study performed in parallel with each Phase's design, implementation and validation. The canonical phase matrix, finding template, rework rules and legal/security boundaries are recorded in `04_BROWSER.md §25`; acceptance requirements are in `10_QUALITY.md §21`.

This documentation direction does not by itself change source-code state, CI results, Phase acceptance, Native Gate results or release status. Historical closeouts remain preserved. Any Phase reopening or implementation rework must be justified by traceable evidence and handled under the existing Owner change-control rules. The current B6 failure/open evidence is not converted to PASS by this documentation update.

 
## 39. B6 SINGTO production-readiness validation checkpoint — 2026-12-24

**Status: B6 ACTIVE / NOT ACCEPTED.** This checkpoint supersedes the earlier §37–§38 statements that B6 was READY TO PLAN / NOT STARTED. Those sections remain historical records of their dates and must not be interpreted as the current resume point.

### Exact current evidence

- Main source head at the time of validation: `3b9195429292913b448dabdaa7f5679db98afe5e`.
- Android Build #2260 / Run `51481379365`: SUCCESS.
- SINGTO #202 / Run `51481379540`, Job `159094530354`: FAILURE.
- SINGTO artifact: `singto-cpu-rasterizer-test-reports`, artifact ID `17725354407`, 631,199 bytes; expires 2027-01-07.
- ABI audit passed using approved NDK `30.0.16248370`; unit/build/assemble stages passed. Android 16 instrumentation job reached the performance gate.
- **Blocking performance result:** B5 1080p text-rendering P95 = `120.80 ms`, exceeding the existing `100 ms` first-paint budget. P50 = `33.43 ms`; sample count = 50. Do not lower the budget.
- Other reported performance results passed: native geometry P95 `9.68 ms` / budget 50 ms; Messenger/PFD P95 `85.97 ms` / budget 175 ms; 32 MiB frame P95 `7.76 ms` / budget 150 ms; B5 Java heap approximately 17.0 MiB / budget 32 MiB; B5 Native heap approximately 1.33 MiB / budget 16 MiB.
- Instrumentation XML reported 21/21 passed; resize 30 cycles passed; delayed-render experiment detected 30/30 frame-busy events and 30/30 releases. The separate `baseline_suite_exit=1` diagnostic discrepancy remains OPEN and must be explained; do not relabel the XML test result as a failed test suite without evidence.
- Emulator startup logged transient `adb: device offline` messages, but the job continued. The explicit text-rendering P95 gate failed and caused the SINGTO job to exit non-zero.

### Required follow-up

1. Study the Firefox rendering/display-list/scene/frame/text pipeline and the relevant RAIN-Research Android rendering paths under `04_BROWSER.md §25`; record exact archive paths and evidence limits.
2. Compare the current RAIN B5 text path, display-list model, SINGTO native backend, compositing and PFD path with those findings. Identify the actual source of the 120.80 ms P95 using profiling/benchmarks; do not guess.
3. Investigate `baseline_suite_exit=1` separately from the 21/21 instrumentation XML result.
4. Implement only the approved, evidence-backed correction; retain all existing performance thresholds, sample counts, test coverage and security boundaries.
5. Rerun the required SINGTO/Android validation on the final compatible main SHA and record the new run/job/artifact evidence. B6 remains NOT ACCEPTED until every required gate passes.

This checkpoint does not authorize a backend switch, source/dependency import, binary transfer, release change or physical-device acceptance. INSEE License/Provenance remains a separate BLOCKED gate; N4/N6/N9 physical-device tests remain OPEN / NOT RUN for Final Integrated Acceptance.


## 40. B0 Reverse Engineering reassessment — final audit record (2026-12-24)

**Decision: B0 REVERSE ENGINEERING REASSESSMENT PASS / CLOSED.** The source baseline audited was `e3d057628b55db1bf0999dc06eb07c578c803318`; current main head before this evidence update was `6f5c85e3d996c27ed30796a8a6925e4f15782562`. The compare showed two documentation-only commits and no source changes. Detailed B0 reference findings, exact CI scope and B1 reconciliation plan are recorded in `04_BROWSER.md §26`. This section refreshes B0 evidence only; unrelated sections above remain dated snapshots.

### 40.1 Repository and application baseline

| Item | Verified result |
|---|---|
| Repository | `phukthaisongp1-collab/Rain` |
| Default branch | `main` |
| Audited source baseline SHA | `e3d057628b55db1bf0999dc06eb07c578c803318` |
| Current main head before this evidence update | `6f5c85e3d996c27ed30796a8a6925e4f15782562` (2 commits ahead, 0 behind; docs-only changes) |
| Application ID | `com.rain.browser` |
| versionName / versionCode | `0.1.9` / `10` |
| Gradle modules | `:app` only |
| Android SDK | min/target/compile SDK 36 |
| Native packaging distinction | Debug enables the diagnostic SINGTO native path; Release sets `RAIN_SINGTO_NATIVE_ENABLED=false` and excludes `libsingto_native.so` |
| Main source baseline | Module hub, B4 WebPlatform prototype, Renderer IPC/PFD and B5/SINGTO prototypes; no production Browser UI/navigation/network host, production INSEE runtime or integrated Downloader/Player feature module |

The source baseline does not represent a production browser. Existing prototypes are classified in `04_BROWSER.md §26.5`; no source code was changed during B0.

### 40.2 Dual-reference archive verification

- `Firefox-Research-Full.zip`: 179,759,155 bytes; 30,447 ZIP entries; 24,268 Java source outputs; package `org.mozilla.firefox` 161.0.1; CRC PASS; SHA-256 `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`.
- `RAIN-Research-Full.zip`: 113,644,054 bytes; 69,944 ZIP entries; two alternate extraction trees with 30,639 Java files each; package `videoplayer.videodownloader.downloader` 2.0.1; CRC PASS; SHA-256 `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`.
- Firefox decompilation was previously reported as 358 JADX errors; the ZIP inventory contains no corresponding JADX log/report, so this count is REPORTED / NOT INDEPENDENTLY VERIFIED. The RAIN archive's `Decompiled/` and `Browser-Report/` trees are duplicate/alternate extraction views, not independent source corroboration.
- Exact reference paths, class findings, facts and evidence limitations are recorded in `04_BROWSER.md §26.3–§26.4`.

### 40.3 Relevant branch inventory and comparison against main

GitHub returned 146 branches. The 22 Browser/Engine/INSEE/SINGTO-related branches below were compared against the audited main SHA. All compare results were `diverged`; changed-file categories are `S/T/B/W/D/O` = source / tests / build-or-manifest / workflow / docs / other. These are inventories only, not merge recommendations.

| Branch | Ahead / behind | Changed files | S/T/B/W/D/O |
|---|---:|---:|---:|
| `audit/browser-b0-b5-20261212` | 593 / 349 | 72 | 28/16/2/4/9/13 |
| `docs/browser-documentation-realignment-20261212` | 579 / 349 | 72 | 28/16/2/4/9/13 |
| `docs/tracker-browser-tabs-pass-20261129` | 2 / 1316 | 1 | 0/0/0/0/1/0 |
| `feature/DEV-03-hls-engine-improvements-20261207` | 189 / 460 | 37 | 19/12/0/3/2/1 |
| `feature/browser-b3-foundation` | 6 / 330 | 4 | 0/0/0/0/4/0 |
| `feature/browser-b3-insee-android-diagnostic` | 85 / 330 | 20 | 3/1/3/1/6/6 |
| `feature/browser-b3-insee-diagnostics` | 51 / 330 | 12 | 1/0/0/1/6/4 |
| `feature/browser-b3-n6-cancellation-race` | 150 / 330 | 35 | 14/7/3/2/7/2 |
| `feature/browser-b3-n6-standalone-diagnostic` | 134 / 330 | 33 | 14/6/3/2/7/1 |
| `feature/browser-b3-process-death-acceptance` | 203 / 330 | 40 | 16/10/3/2/7/2 |
| `feature/browser-b3-renderer-ipc` | 68 / 330 | 17 | 8/2/1/1/5/0 |
| `feature/browser-b3-singto-cpu-rasterizer` | 127 / 330 | 30 | 13/6/2/2/6/1 |
| `feature/browser-b3-spec` | 2 / 330 | 2 | 0/0/0/0/2/0 |
| `feature/browser-css-engine` | 174 / 349 | 31 | 16/7/2/1/5/0 |
| `feature/browser-css-engine-attempt-log` | 158 / 349 | 31 | 16/7/2/1/5/0 |
| `feature/browser-firefox-parity` | 87 / 349 | 29 | 15/6/2/1/5/0 |
| `feature/browser-layout-renderer` | 328 / 349 | 45 | 25/11/2/1/6/0 |
| `feature/browser-native-feasibility` | 557 / 349 | 71 | 28/16/2/4/8/13 |
| `feature/insee-n4-device-bundle-ci` | 8 / 330 | 5 | 0/0/0/1/4/0 |
| `feature/insee-n4-private-device-bundle` | 54 / 330 | 12 | 1/0/0/1/6/4 |
| `fix/b6-singto-performance-gate` | 6 / 41 | 5 | 3/1/0/0/0/1 |
| `integration/browser-b3-acceptance` | 305 / 330 | 55 | 19/11/5/3/9/8 |

Branches with source, tests, Gradle/manifest or workflow changes are mixed technical branches, not documentation-only branches. Preserve all branch histories; no branch was merged, deleted, reset, force-updated or otherwise changed by this B0 task.

### 40.4 Pull request inspection

Open PR count at audit time: **0**. No PR state was changed. No branch was deleted or merged.

### 40.5 Current CI evidence on audited source SHA

All four runs below were triggered against source SHA `e3d057628b55db1bf0999dc06eb07c578c803318`. Job logs were inspected, not just workflow summaries.

| Workflow | Run ID | Job ID / result | Exact scope and evidence |
|---|---:|---|---|
| Android Build | `51522646746` | `159229981475` / FAILURE | `Run unit tests (maximum two retries)`; 159 tests completed, 2 failed: `retainsReliableMessageWhenSubscriberIsCancelledDuringDelivery` (`ModuleMessageBusTest.kt:74`) and `retainsReliableMessageWhenSubscriberThrowsDuringDelivery` (`ModuleMessageBusTest.kt:55`). Debug assemble/lint passed; Emulator/instrumentation steps were skipped after unit-test failure. |
| Renderer B3 IPC Tests | `51522646704` | `159229849425` / FAILURE | `Run Renderer protocol unit tests and assemble debug test target`; the same two `ModuleMessageBusTest` failures appear in the job output. Renderer instrumentation did not run in this job. |
| SINGTO Native and CPU Rasterizer Tests | `51522646736` | `159229892539` / SUCCESS | SINGTO native host tests, unit tests, ABI/dependency audit and PFD Android instrumentation steps passed. This is SINGTO workflow scope only. |
| Android Signed Release Verification | `51522646777` | `159229849477` / FAILURE | `Build signed release APK`; Gradle `:app:testDebugUnitTest` reported the same two failing `ModuleMessageBusTest` cases. Signing-secret and keystore validation passed; signature/identity verification and release asset steps were skipped. No signed APK verification completed and no release was published. |

The two failing tests are in `ModuleMessageBusTest`, outside Browser implementation scope. Their root cause remains **NOT VERIFIED** by this B0 audit. This record does not authorize a Core change, test suppression, signing change or Release Workflow change. The successful SINGTO run is not production Browser acceptance.

### 40.6 B0 closeout and scope boundary

The B0 reassessment criteria in `10_QUALITY.md §3A` and the B0 reference-study matrix in `04_BROWSER.md §25.3` are mapped to the expanded findings and evidence in `04_BROWSER.md §26`. B0 is accepted for product direction and baseline only; it does not claim completion of B1's full dual-reference coverage matrix or any production Browser feature.

**B0 REVERSE ENGINEERING REASSESSMENT PASS / CLOSED.** The Firefox and RAIN-Research findings separate observed facts, inference, evidence limits, RAIN comparison and disposition. Exact CI job/step evidence and unresolved root causes are explicit. Historical B0/B1 closeouts remain preserved; B1's additional Reverse Engineering reconciliation remains a distinct follow-up. B3–B5 validation and B6 active status remain unchanged.

No application source, tests, Gradle, manifest, Core, dependencies, native toolchain, CI workflow, signing, keystore, updater, APK or release file was changed. No PR/branch action was taken.


## 41. B1 Reverse Engineering dual-reference study — status (2026-12-24)

**Status: B1 REVERSE ENGINEERING STATIC STUDY — PASS / CLOSED.**

B1's historical static-research acceptance in `04_BROWSER.md §14` is preserved. The additional Reverse Engineering coverage reconciliation is documented in `04_BROWSER.md §27`, including archive and nested APK hashes, DEX/native/manifest inventories, the Firefox and RAIN-Research coverage matrix, traceable findings, facts versus inferences, current RAIN source comparison, reuse/license disposition, unresolved evidence and B2 handoff.

- Research source snapshot: `main` source baseline `e3d057628b55db1bf0999dc06eb07c578c803318`; main documentation head before B1 report update was `cfae01085fe933e93b6f375f62f78a35360a720e`. The B1 report update is documentation-only.
- Both supplied archives passed ZIP CRC and SHA-256 verification. The nested base/ARM64/density APKs were also inventoried; Firefox contains 3 DEX files and 20 ARM64 native libraries, RAIN-Research contains 4 DEX files and 24 ARM64 native libraries.
- Required B1 coverage is recorded for Firefox Browser UI/state, tabs/session, engine/process/IPC, networking, Web platform visibility, storage/permissions, rendering, media/accessibility, Android packaging, tests and notices; and for RAIN-Research Browser/WebView, navigation/tabs, resource/media candidates, selection, transfer/queue, background services, storage, Player/Offline, native libraries and cross-component integration.
- Native engine internals, obfuscated code paths, original test suites, runtime behavior and complete source/license/build provenance remain explicitly PARTIAL / NOT VERIFIED where the archives cannot establish them. No source or dependency reuse is approved.
- Current RAIN implementation comparison confirms the module-home, B4 Web Platform primitives and B3/B5 Renderer prototypes; it does not claim production Browser Host, production INSEE, Downloader, Player or Offline completion.
- B2 handoff is limited to review of the existing architecture in `04_BROWSER.md §§15–16`. No B2 implementation, Core change, contract change, dependency change or architecture change was made by B1.

**B1 REVERSE ENGINEERING STATIC STUDY — PASS / CLOSED.** This is static reference-study acceptance only. It is not runtime validation or production Browser acceptance. No application source, tests, Gradle, manifest, Core, dependencies, CI workflow, signing, keystore, APK or release file was changed. No PR/branch action was taken.


## 42. B0–B5 Reverse Engineering alignment audit — 2026-12-24

**Audit baseline:** `main` at `109cc5d847fcbc99a6213a8ae8cf16b9419f28bf`.
**Scope:** B0–B5 only. This is a status/evidence record; no roadmap, phase plan, architecture decision, support profile or acceptance threshold is changed by this audit.

### 42.1 Phase disposition

| Phase | Required scope | Current disposition | Evidence boundary |
|---|---|---|---|
| B0 | Product direction, baseline map, non-goals and dual-reference coverage plan | PASS / CLOSED | `04_BROWSER.md §26`, `09_STATUS.md §40`; no production Browser feature is implied |
| B1 | Static dual-reference study and evidence reconciliation | PASS / CLOSED | `04_BROWSER.md §27`, `09_STATUS.md §41`; archive internals not exposed by APKs remain NOT VERIFIED |
| B2 | Integrated ownership/contract architecture and threat model | PASS / CLOSED — architecture/specification only | Owner accepted all six decisions in `04_BROWSER.md §16.23–16.24`; implementation is intentionally NOT STARTED |
| B3 | Renderer process, IPC, session/generation and PFD lifecycle foundation | PASS / CLOSED | `04_BROWSER.md §21–22`, `10_QUALITY.md §20.6`; physical N4/N6/N9 remain deferred to B14 |
| B4 | Declared Web Platform Foundation v2 | PASS / CLOSED | `B4_FOUNDATION_PROFILE.md`, `04_BROWSER.md §23`, `10_QUALITY.md §20.7`; bounded subset only, no JavaScript execution |
| B5 | Bounded layout, text, display-list and raster prototype | PASS / CLOSED | `04_BROWSER.md §24.8`, `10_QUALITY.md §20.8`; not Production SINGTO or full CSS/browser parity |

### 42.2 B2 dual-reference decision reconciliation

The B2 Owner-approved architecture was cross-checked against the two supplied research archives. Archive identities and SHA-256 values are the same as recorded in §§26–27.

| Owner-approved B2 decision | Firefox evidence | RAIN-Research evidence | RAIN disposition |
|---|---|---|---|
| 1. Private-session download requires explicit confirmation; private context is torn down | Browser/session state and private-session internals are not sufficiently exposed in the supplied decompiled APK to prove this exact workflow — NOT VERIFIED | BrowserActivity and download entry points are visible, but a complete private-session download/teardown state machine is not verified — NOT VERIFIED | Retain the Owner-approved privacy and confirmation rule; implement independently and require teardown tests before the relevant product phase closes |
| 2. Downloader owns downloaded assets; Offline separately owns saved content; no Store module | `DownloadsFeature.java`, `DownloadMiddleware.java`, `DownloadState.java`, `DownloadEntity.java`, `FetchDownloadManager.java`, `AbstractFetchDownloadService.java` expose a separated download feature/state/manager/service path | `p64.java`, `el1.java`, `lk1.java` and FileDownloader service classes expose task/transfer paths; `BasePlayerActivity.java` shows a separate Player boundary; complete Offline web capture is NOT VERIFIED | REIMPLEMENT the ownership separation in RAIN; do not import sample storage, queue or player implementation |
| 3. Browser Host + Downloader initially share app process; Renderer is isolated; initial byte transport is bounded same-process pull stream | `GeckoProcessManager.java`, `ServiceAllocator.java`, `GeckoServiceChildProcess.java` and manifest child-process services show explicit process/service lifecycle and Binder failure handling | `ug3.java` exposes WebView `onRenderProcessGone`; manifest/FileDownloader declarations show a downloader process boundary, not a RAIN-equivalent custom Renderer IPC | Use reference lifecycle lessons, but retain RAIN's explicitly tested isolated Renderer. The selected Host/Downloader topology and ByteSourceLease are RAIN decisions, not copied reference behavior |
| 4. Core capability lookup is generic typed contract ID/version, not feature-name routing | No equivalent RAIN-specific generic capability registry was established from the inspected Firefox adapter/store paths — NOT VERIFIED | No equivalent generic typed capability registry was established from the inspected app paths — NOT VERIFIED | REIMPLEMENT as a RAIN Core contract; keep Core independent of feature names and module inventory |
| 5. Retry is finite/bounded; permission/security denials are not automatically retried | `FetchDownloadManager.java` and `AbstractFetchDownloadService.java` expose resume response handling including continue/restart/fail and HTTP range/validator paths | `p64.java`, `el1.java`, `lk1.java` expose task/transfer and range/validator handling; exact production retry/concurrency policy is not fully verified | Reimplement bounded retry and explicit integrity checks; numeric limits must be measured before transfer implementation is accepted |
| 6. HLS/manifest child enumeration is deferred | The inspected download APIs do not establish a safe RAIN-equivalent HLS child-resource authorization model — NOT VERIFIED | Candidate/resource classes do not establish a complete safe child-manifest authorization model — NOT VERIFIED | Keep HLS deferred; do not infer child authorization from parent-source observation |

**B2 conclusion:** the six architecture decisions remain Owner-approved and complete for architecture/specification. Reference evidence supports selected lifecycle, state ownership and transfer-validation patterns; where the archives do not prove a decision, the decision is explicitly treated as RAIN-owned design or NOT VERIFIED, not as copied reference behavior. No B2 implementation is claimed.

### 42.3 Current-source and exact-CI reconciliation

- Current `main` is `109cc5d847fcbc99a6213a8ae8cf16b9419f28bf`.
- Android Build Run `51538255034` (#2306) on that exact SHA completed SUCCESS. Lint/debug build, unit tests, Android 16 instrumentation, install/launch smoke and diagnostic upload steps all completed successfully.
- Android Signed Release Verification Run `51538255022` (#179) on the same SHA completed SUCCESS, including signed APK build, signature and application identity/version verification. Release publication was skipped; the existing workflow uploaded its normal restricted Actions artifact.
- The two prior Android Build failures on `e3d057628b55db1bf0999dc06eb07c578c803318` were caused by the two `ModuleMessageBusTest` fixture failures. The final fixture correction is isolated to `app/src/test/java/com/rain/browser/core/message/ModuleMessageBusTest.kt`; no Core production implementation was changed.
- Git compare from `e3d057628b55db1bf0999dc06eb07c578c803318` to current `main` is 8 commits ahead / 0 behind. The only application source/test file changed in that interval is the Core message-bus test fixture; the other changed files are status/specification documents. B3, B4 and B5 implementation and test blobs are unchanged across those two SHAs.
- Renderer B3 IPC Run `51511433034` (#139) completed SUCCESS on `5afcc1bdc8c02ee385a3d752622d05a86a84e7ef`. The audited B3 protocol, service, supervisor, session guard, descriptor lease, PFD transport and corresponding unit/instrumentation test blobs are identical on current `main`. Current Android Build #2306 also passed the full Android instrumentation job.
- SINGTO Run `51522646736` (#212) completed SUCCESS on `e3d057628b55db1bf0999dc06eb07c578c803318`. Its job completed the native host tests, unit/build tasks, ABI/dependency audit and Android 16 PFD/renderer diagnostic step. The diagnostic script's final exit gate requires baseline instrumentation, B5 1080p text P95, native geometry/PFD performance, frame/heap limits, 30-cycle resize and delayed-release checks all to pass.
- The B5 performance diagnostic script, B5 layout/page renderer, CPU rasterizer and B5/SINGTO instrumentation test blobs are identical between that SINGTO-tested SHA and current `main`. Therefore the earlier 120.80 ms B5 text P95 failure recorded in §39 is superseded by the later successful #212 run on the same B5 implementation now present on `main`. The script enforces the unchanged 100 ms P95 budget; no threshold reduction was made. The exact numeric P95 value is retained in the workflow artifact, not exposed in the decoded job log inspected for this audit.
- The earlier `baseline_suite_exit=1` discrepancy recorded in §39 is superseded by the later #212 workflow success: the current diagnostic script includes the baseline instrumentation exit status in its final failure condition, and the complete job exited SUCCESS.

### 42.4 Final scope boundary

**B0–B5 phase scope is aligned with the approved Reverse Engineering method and has passing phase evidence on the implementation currently present on `main`.** This is not a claim that RAIN is already a production Browser or that every future Browser feature is complete.

The following remain separate, explicitly retained gates and are not silently marked complete by this B0–B5 audit:

- INSEE app/runtime integration, packaging and redistribution remain BLOCKED by the independent License/Provenance gate; JavaScript execution is not enabled.
- Production SINGTO readiness is B6, not B5. B5's CPU/native diagnostic paths remain prototype/validation scope until B6 acceptance.
- Physical-device N4/N6/N9 checks remain OPEN / NOT RUN and are scheduled for B14 Final Integrated Acceptance.
- Navigation/network loading, Browser product UI, media observation, Downloader queue/transfer and Player/Offline integration belong to later roadmap phases.
- No Firefox or RAIN-Research decompiled code, assets, branding, binaries or dependencies were copied or approved for reuse.

No roadmap, plan, support profile, architecture decision, quality threshold, Core production implementation, dependency, manifest, workflow, signing, keystore, APK release or PR/branch state was changed by this audit.



## 43. B6 Production Rendering and B7 Browser Host — formal phase closeout (2026-12-26)

**Decision: B6 PHASE VALIDATION PASS / CLOSED; B7 PHASE VALIDATION PASS / CLOSED. B8 entry dependency is satisfied.** This record supersedes the earlier B6 ACTIVE / NOT ACCEPTED and B7 NOT STARTED status snapshots in §§39–42. Historical evidence and their original dates remain preserved.

### 43.1 Exact source and workflow evidence

| Evidence | Exact source SHA | Run / artifact | Result |
|---|---|---|---|
| SINGTO Native and CPU Rasterizer Tests | `d323ccc4571a791419f320f4e7825241b4dbb88e` | Run `51819374740`; artifact `17860359767` (`singto-cpu-rasterizer-test-reports`, 289,615 bytes) | SUCCESS |
| Android Build | `cbfd8b08e10867351f9ebc5f5ed29357844faa57` | Run `51820452198` | SUCCESS |
| Android Signed Release Verification | `cbfd8b08e10867351f9ebc5f5ed29357844faa57` | Run `51820452193` | SUCCESS |

The compare from the SINGTO-tested SHA to the final Android-tested source SHA is one commit ahead / zero behind. The only intervening change is the B7 Android acceptance assertion in `BrowserHostNetworkAcceptanceTest.kt`; no SINGTO native source, renderer implementation, Gradle, manifest, Core or dependency file changed. The final Android Build and Signed Release workflows both passed on the exact current application source/test SHA. The SINGTO workflow is therefore reused only for the unchanged SINGTO implementation and its directly tested paths; this is not represented as a SINGTO workflow run on the later test-only SHA.

### 43.2 B6 — Production Rendering & Native Readiness

The SINGTO artifact records:

| Metric | Measured P95 / value | Existing limit | Result |
|---|---:|---:|---|
| Native geometry, 512×512 | 3.122 ms | 50 ms | PASS |
| Messenger/PFD, 512×512 | 69.434 ms | 175 ms | PASS |
| B5 Android text | 27.589 ms | 100 ms | PASS |
| Maximum 32 MiB frame | 32.378 ms | 150 ms | PASS |
| B5 Java heap delta | 8,720,432 bytes | 33,554,432 bytes | PASS |
| B5 native heap delta | 632,304 bytes | 16,777,216 bytes | PASS |
| Maximum-frame Java heap delta | 33,591,344 bytes | 41,943,040 bytes | PASS |
| Maximum-frame native heap delta | 8,880 bytes | 16,777,216 bytes | PASS |

Additional artifact evidence:
- Native/CPU performance instrumentation: 13/13 passed; zero failures, errors or skips.
- PFD/IPC/lifecycle baseline: 10/10 passed; process death/rebind, cancellation, descriptor ownership and transfer lifecycle included.
- 30-cycle viewport resize test passed.
- Delayed-render experiment: 30/30 FRAME_BUSY observations and 30/30 renderer releases; all diagnostic exit codes were zero.
- ARM64 and x86_64 SINGTO libraries built and passed the recorded ABI/dependency audit; dynamic dependencies were limited to Android system libraries `libm.so`, `libdl.so` and `libc.so`.
- SINGTO workflow completed successfully, including its native host/build and test stages.

**B6 decision: PHASE VALIDATION PASS / CLOSED** for the Owner-approved SINGTO Profile v1 readiness scope and its CI/host/Emulator validation. No performance threshold was reduced.

B6 does not waive or close independent gates:
- N4/N6/N9 physical-device acceptance remains OPEN / NOT RUN and is retained for B14.
- INSEE License/Provenance remains BLOCKED; JavaScript execution remains disabled.
- The Release APK was not changed to package or transfer `libsingto_native.so`; native packaging/transfer remains subject to its separate approval.
- No official APK or release was published.

### 43.3 B7 — Browser Host, Navigation & Network

**Reverse Engineering references and provenance**

Both required reference archives were identified against the previously verified B1 archive inventory:
- `Firefox-Research-Full.zip`, Firefox 161.0.1, SHA-256 `9f2339b8c1f1b37268faee73266ad8c2890463fe81fd15b72403cc684a3c90c1`.
- `RAIN-Research-Full.zip`, package `videoplayer.videodownloader.downloader` 2.0.1, SHA-256 `20171de0cc0b8cb1db3baf3a4ea73084aae4b0ee0b9286bc2a7f2c8ebc6449c0`.

Relevant inspected paths/classes:
- Firefox: `GeckoEngineSession.java`, `RequestInterceptor.java`, `GeckoWebExecutor.java`, `GeckoRuntime.java`, `GeckoSession.java`; the Java adapter exposes navigation/session callbacks and request interception while the underlying engine/network implementation is native and not reconstructable from the decompiled Java layer.
- RAIN-Research: `Decompiled/sources/defpackage/ug3.java`, `k70.java`, `qg3.java`, `te5.java`, and BrowserActivity. The inspected WebViewClient and ServiceWorkerClient paths expose navigation, resource, error and renderer-failure callbacks. Observed Cookie/request-header forwarding is explicitly rejected as a RAIN security pattern.

Disposition: STUDY ONLY for reference behavior; REIMPLEMENT RAIN-owned host/network contracts. No decompiled code, assets, binaries or dependencies were copied.

**RAIN implementation mapping**

- `BrowserHost.kt`: composition root for tabs, navigation, bounded document loading, B4 validation, B5 layout and renderer handoff; includes close-tab and host shutdown lifecycle.
- `BrowserNavigationController.kt`: navigation state, history, reload, stop, generation invalidation and tab close.
- `BrowserNetworkClient.kt`: bounded HTTP(S) requests, DNS filtering, redirects, response limits, request provenance and underlying-call cancellation.
- `BrowserNetworkPolicy.kt`: URL/origin validation, public-address policy, same-origin redirect/resource policy and non-scripted resource restrictions.
- `BrowserRendererBridge.kt`: suspend bridge to the existing B3 RendererSupervisor; RendererSupervisor retains IPC protocol, process lifecycle, correlation, cancellation and PFD ownership.

**Security and lifecycle verification**

- HTTP and HTTPS are supported; platform TLS certificate verification remains enabled. The Android acceptance test rejects an untrusted self-signed TLS endpoint as TLS_FAILURE.
- Direct private/local IP literals and private, reserved or non-global DNS answers are rejected. Mixed public/private DNS answer sets fail closed.
- Redirects are followed manually and accepted only within the same origin; cross-origin redirect attempts are rejected before a second request.
- Cross-origin subresources, scripts and unknown resource kinds are rejected in the non-scripted profile.
- CookieJar is disabled; credentials and unsafe request metadata are not forwarded. Response sizes, URL lengths, request duration and resource classes are bounded.
- Tab/document generations prevent stale request registration and stale navigation commit; cancellation propagates to the underlying OkHttp call.
- Host close-tab/stop/close paths cancel work and release the corresponding document/renderer resources.
- `AndroidManifest.xml` has `INTERNET` and the Owner-approved `usesCleartextTraffic="true"`; the Browser Host policy remains responsible for URL, origin, redirect and destination-IP checks. TLS verification is not disabled. A source scan found no other first-party active HTTP client in the app main source tree at this baseline.

**Test and Emulator evidence**

Relevant B7 tests include:
- `BrowserHostTest.kt`: document + same-origin stylesheet loading without script execution, cross-origin stylesheet rejection, committed-document stop behavior and B4 resource-contract/provenance checks.
- `BrowserNetworkClientTest.kt`: public/private DNS answer handling, same-origin and cross-origin redirects, credential non-forwarding, request provenance, subresource/script blocking, response-size bounds and cancellation races.
- `BrowserNetworkPolicyTest.kt`: HTTP(S), embedded credentials, private/reserved IPv4, non-global/mapped IPv6, origin rules and oversized URL/redirect rejection.
- `BrowserNavigationControllerTest.kt`: history, forward-history truncation, stale generations, stop, reload and tab close.
- `BrowserHostNetworkAcceptanceTest.kt` on Android 16 Emulator: plain HTTP load, invalid TLS certificate rejection, and HTTPS website load followed by B5 layout and actual BrowserHost → BrowserRendererBridge → isolated Renderer/PFD frame render. The test asserts the returned frame dimensions and exact RGBA byte length.

On final source/test SHA `cbfd8b08e10867351f9ebc5f5ed29357844faa57`, Android Build passed with 235/235 unit tests and 29/29 Android instrumentation tests; Android Signed Release Verification also passed. The Android Emulator integration test exercised the real Renderer bridge rather than only the layout prototype.

**B7 decision: PHASE VALIDATION PASS / CLOSED** for the declared non-scripted Browser Host, navigation and network profile. B7 does not claim JavaScript execution, full browser compatibility, Browser product UI, media observation or real-device N4/N6/N9 acceptance.

### 43.4 B8 handoff and retained boundaries

B7 satisfies the prerequisite in `04_BROWSER.md §7` for B8. **B8 — Browser Product UI & Controls is READY TO START / NOT STARTED.** B8 must connect its UI actions to the accepted Browser Host; it must not reimplement networking or bypass the Host's origin/security policy.

No Browser plan scope, phase exit criteria, quality threshold, Core contract, dependency, signing, keystore, Release workflow or package identity was changed. No PR was merged, no branch was deleted, no force update/reset was performed, and no official APK/release was published.


## 44. B8 implementation audit and targeted UI-state correction — 2026-12-26

### 44.1 Audit baseline and phase reconciliation

- Audit baseline: `main` SHA `d949306f42fc92daf15c6ce53a889c9b510d3b0a`; base tree `3e6e1858ba2734456257f6de337cbd1593e262a2`.
- Compare from the B7 closeout source/test SHA `cbfd8b08e10867351f9ebc5f5ed29357844faa57` to the audit baseline reports 165 commits ahead / 0 behind. The intervening history contains the B8 Browser feature module, product UI, persistence, permissions, accessibility and Android acceptance work; therefore the B8 status in §§43.4 and the older B8–B14 status row in `04_BROWSER.md §9` saying “READY TO START / NOT STARTED” was stale.
- Correct phase disposition: B0–B7 retain their documented closeouts; B8 is **IN PROGRESS / NOT ACCEPTED**; B9–B14 remain **NOT STARTED**. This audit does not reopen B0–B7 or promote B8 to PASS.
- Core audit: `CorePayloadSerializer` is integrated in the production `ModuleMessageBus` serialization path and `CapabilityRegistry` capability request/response path. No concrete Core defect or Browser integration dependency was found in this focused reconciliation; no Core source changes are required.

### 44.2 B8 source and acceptance evidence

B8 implementation currently present on `main` includes:
- Browser homepage and address/search resolver; Google remains the default provider and DuckDuckGo remains optional.
- Tab lifecycle, tab selection/reordering, navigation controls, history, reload/stop and bounded per-tab session restoration.
- Bookmark create/edit/remove and persistence.
- Settings and origin-scoped site-permission preferences/prompts, with unsupported browser permission APIs explicitly blocked.
- Browser menu and an explicitly unavailable Downloader entry point; this does not claim a Downloader implementation.
- Thai/English strings, accessibility semantics, keyboard support and Android UI acceptance tests.
- Browser Host remains responsible for navigation/network/security; B8 does not implement a second network path.

Latest prior validation evidence:
- Android Build run #2714, run ID `51952151040`, on exact source SHA `d949306f42fc92daf15c6ce53a889c9b510d3b0a`, completed FAILURE.
- Lint/debug build and unit-test jobs passed; Android 16 instrumentation failed 4/14 cases in `BrowserProductUiAcceptanceTest`.
- Failing cases: `bookmarksCanBeAddedEditedAndRemovedThroughBrowserUi`, `browserSessionRestoresCommittedPageAfterActivityRecreation`, `sitePermissionPreferenceSurvivesActivityRecreation`, and `historyCanBeSearchedOpenedAndClearedThroughBrowserUi`.
- Failure diagnostics show the Host returned `Loaded`, the navigation callback ran for the active tab, and the UI callback applied `currentUrl=https://example.com/` with an empty error. The origin indicator did not expose `example.com`; no visible `browser-status` node was present. This narrows the defect to the UI's committed-navigation-state presentation/observation path; it does not prove a Host/network failure.

### 44.3 Targeted correction included in this audit commit

- The prior B8 UI change replaced the synchronous Host snapshot read (`host.navigationState(tabId)`) with a collected map mirror (`navigationStates.collectAsState()`) and derived the active snapshot from that mirror.
- The failing diagnostics show the Host result and callback state are correct while the origin indicator remains stale. The correction restores the Host snapshot as the authoritative read for the active tab. Existing Compose state updates from the completed navigation callback (`currentUrl`) trigger recomposition after the Host commit; tab selection, restoration and loading transitions already update Compose state at their respective UI boundaries.
- The navigation-state Flow remains owned by `BrowserNavigationController` for other observers; this correction removes the redundant UI mirror rather than adding another source of truth.
- This is a targeted, evidence-led correction, not a claim that the regression is fixed. The single consolidated Android validation cycle on the resulting commit must confirm the four previously failing cases and the complete existing suite.

### 44.4 Scope and execution boundary

- No B0–B7 implementation is reopened; no B9–B14 feature is added ahead of its phase.
- No Core contract, dependency, manifest, application identity/version, signing, keystore, release workflow, PR state or branch state is changed.
- No tests are run during intermediate edits. The consolidated validation cycle is reserved for after this audit's source and documentation changes are complete.
- B8 remains **IN PROGRESS / VALIDATION PENDING** until exact-commit Android Build and required Emulator acceptance evidence is available. Physical-device N4/N6/N9 and INSEE License/Provenance remain separate gates and are not waived.
