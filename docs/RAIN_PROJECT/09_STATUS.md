# RAIN — สถานะงานปัจจุบันและผลตรวจ Repository

**ตรวจสอบล่าสุด:** 2026-12-12  
**Audit baseline main SHA:** `e7b52aeec26a75fa71d400a8c9fc36aeec05b912` (ก่อนบันทึกผล audit ชุดนี้; commit ที่อัปเดตรายงานตรวจสอบดูได้จาก Git history)  
**Repository:** `phukthaisongp1-collab/Rain`

เอกสารนี้เป็นสถานะปัจจุบันที่ตรวจจาก GitHub จริง แยกเอกสารหลัก, Branch, PR, source code, CI และ acceptance ออกจากกัน

## 1. สถานะเอกสารหลักบน main

**CANONICAL DOCS — MAIN**

| รายการ | สถานะ | หลักฐาน |
|---|---|---|
| เอกสารหลัก | COMPLETE | `docs/RAIN_PROJECT/` มี 11 ไฟล์ |
| README | COMPLETE | ชี้ไป Master Index |
| Owner Decisions | COMPLETE | บันทึก MAIN ONLY และข้อห้าม |
| Compatibility pointers | COMPLETE | 5 ไฟล์เดิมชี้กลับเอกสารหลัก |
| Internal links | PASS (ก่อน merge #109) | ตรวจลิงก์ Markdown 17 ไฟล์ ไม่มี broken internal links |
| PR #109 | MERGED | Main commit `e7b52aeec26a75fa71d400a8c9fc36aeec05b912` |
| Source/build/release files | UNCHANGED BY DOCS PR #109 | PR #109 เป็นเอกสารเท่านั้น |

ไฟล์หลัก 11 ไฟล์:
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
- เอกสารหลัก 11 ไฟล์และ pointer files อยู่บน main แล้ว
- PR นี้ไม่ได้แก้ application source, build, signing, updater หรือ release workflow

## 4. สถานะระบบพัฒนา

| Workstream | สถานะ | ข้อเท็จจริง |
|---|---|---|
| Core | S1–S9 reported DONE on feature/integration branches | PR #105/#106 ยัง Open Draft; ไม่ถือว่าเข้า main |
| Browser B0 | COMPLETE | Product direction และ baseline audit ผ่านการตรวจรับ |
| Browser B1 | COMPLETE | Dual-reference study ผ่าน Owner acceptance เมื่อ 2026-12-13; static research เท่านั้น |
| Browser B2 | COMPLETE — architecture/specification | Owner accepted all six architecture decisions on 2026-12-13; implementation NOT STARTED |
| Browser B3 | ACTIVE — B3-01 audit recorded; B3-02 INSEE diagnostic harness implemented; CI build pending | PR #110/#111 and B3 implementation PR are Draft; Android runtime not yet tested |
| Browser B4–B5 | Prototype only | ยังไม่ใช่ production browser engine |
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

## 15. B3 execution status — 2026-12-13

**B3: ACTIVE — implementation phase opened; B3-01 static audit recorded.**

- Detailed B3 scope and test plan are documented in 04_BROWSER.md §17 and 10_QUALITY.md §15 on the stacked Draft PR #110.
- B3-01 baseline/provenance audit is recorded in B3_BASELINE.md on Draft PR #111. It pins main SHA 301e944b5e739d7dcb29fb964bc2062accde0f1b, current Gradle/Android configuration, main CI evidence, historical prototype commit identities and downloaded native artifact hashes/manifests.
- B3-01 static repository/artifact inspection is complete. Physical-device inventory, fresh on-device evidence and complete native license/notice closure remain OPEN.
- Historical INSEE and SINGTO ARM64 build results remain build-only evidence from earlier commits. INSEE N4 Global/Realm SIGSEGV remains unresolved; SINGTO N6 Android render/readback/PFD remains NOT PASSED; N9 remains BLOCKED.
- No native source/library, Gradle dependency, app source, manifest, build configuration or workflow has been added or changed by B3-01.
- INSEE/SINGTO app integration is not authorized until the separate provenance/license/dependency/security/ABI review and explicit Owner approval required by B3 §17.
- PR #110 and #111 are Draft and unmerged. #111 is stacked on the B3 specification branch; both remain for review. No PR merge/close, APK, signing, updater or release action was performed.

**Next work boundary:** continue B3 tasks that do not import/link unapproved native source or dependencies. B6 N4/N6/N9 remain independent mandatory gates; B3 activity does not close or bypass them.


## 16. B3-02 INSEE diagnostic implementation — 2026-12-13

- Added a RAIN-owned JSAPI diagnostic harness on feature/browser-b3-insee-diagnostics.
- Pinned-source inspection found that the prior harness omitted JS::InitSelfHostedCode(cx), which the exact Mozilla revision requires once per runtime/context before the first JS_NewGlobalObject. This is a confirmed API-contract omission and a strong SIGSEGV hypothesis, not yet a runtime-confirmed root cause.
- Added a negative-control sequence matching the old call order and a corrected sequence with JS::InitSelfHostedCode. Each operation emits flushed stage markers; context/global/realm operations run on one dedicated owner thread.
- Added an isolated CI workflow using the same pinned Mozilla revision and NDK r30. The standalone JS build disables Intl API to exclude the unresolved SIX ISO-4217 data from this diagnostic build.
- CI is configured not to upload or publish the executable or native shared libraries. Mozilla source is checked out only into the ephemeral runner workspace and is not committed.
- Physical Android ARM64 execution, SIGSEGV reproduction, symbolized stack and corrected-sequence runtime result remain NOT RUN / OPEN. Build-only CI cannot close N4 or N9.
- No application source, Gradle dependency, manifest, app build configuration, native library in the APK, signing, updater or release workflow was changed.

## 17. INSEE B3 Run #8 and phone execution blocker — 2026-12-13

- Run #8 (`49032792307`) at RAIN SHA `e3d014a966387ceef447871f1e010937fa3140c1` completed successfully: ARM64 SpiderMonkey build, harness compile/link, allocator-symbol guard and ELF metadata checks PASS.
- The run's GitHub Actions artifact endpoint reports zero artifacts. The executable and matching libraries are not downloadable from that run.
- `build.sh` currently targets the NDK `linux-x86_64` host toolchain path; it is not directly compatible with Termux as currently written. This does not yet prove that an adapted on-device build is impossible.
- No binary upload/distribution or Mozilla source checkout on the phone is authorized by the current record. Mozilla source/license/notice closure remains open.
- Physical Android probes, SIGSEGV root-cause confirmation and corrected-sequence runtime remain NOT RUN / OPEN. N4/N9 remain open.
- Next investigation is a Termux capability/resource inventory and a safe local-build feasibility assessment. No workflow artifact publishing, app integration or quality-gate reduction is authorized.


## 18. INSEE provenance collector added; validation pending — 2026-12-13

- Added `tools/native/insee-b3-diagnostics/collect-provenance.sh` and invoked it from the diagnostic-only workflow after the native harness build.
- The collector attempts to generate the configured Mozilla license disclosure and strict CycloneDX SBOM, record the exact Mozilla source tree, hash NDK license/notice-named files and the exact libc++ runtime, and capture ELF dependency tables for the executable and matching native libraries.
- The workflow remains non-publishing: no binary, source, SBOM or license bundle upload step was added. Generated detailed files remain in the ephemeral runner; the workflow summary contains only compact counts/metadata.
- Latest PR #112 head: `d2c5099f83d5182c8761bdae366b22b554588a41`. Diagnostic workflow run `49039048185` is queued; no result is claimed yet.
- Collector implementation is committed but its execution is NOT RUN / UNVERIFIED. B3-NATIVE-002 remains OPEN until the actual output is reviewed and the complete license/notice package is retained through an approved route.
- No artifact transfer approval is implied. INSEE physical runtime, SIGSEGV root-cause confirmation, SINGTO smoke, Renderer/IPC/lifecycle tests remain NOT RUN or OPEN. N4/N6/N9 remain mandatory.
- No app source, Gradle dependency, manifest, app build, signing, updater, release workflow or Quality Gate was changed.



## 19. INSEE provenance first run and build-tooling coverage correction — 2026-12-13

- Run #49039048185 at RAIN SHA `d2c5099f83d5182c8761bdae366b22b554588a41` completed SUCCESS. The collector generated a 10,411-byte configured Mozilla license disclosure (4 notices), a 163-component product SBOM and hashed 13 NDK LICENSE/NOTICE/COPYRIGHT-named files.
- The build log explicitly reports 469 build/test/tooling crates left to a separate SBOM. Two license values were free text ("Unicode") and require manual review.
- Harness and shared-library hashes were emitted; the harness NEEDED list included libmozjs, libmozglue, Android system libraries and libc++_shared. No workflow artifacts were uploaded.
- The collector was extended to generate the separate strict build-tooling SBOM, count components without license declarations and summarize ELF dependencies. New head `aaef738c77485317a650bf4389c144fcd2bf9a20`; Run #49045664339 is queued.
- First-run evidence generation PASS does not close LIC-01..LIC-08. License/provenance remains PARTIAL/BLOCKED; no artifact transfer, source/binary upload, app integration or N4/N9 gate closure is authorized.
- Physical Android runtime, SINGTO Android smoke and Renderer/IPC/lifecycle implementation/tests remain outstanding. No B3 COMPLETE claim is made.
