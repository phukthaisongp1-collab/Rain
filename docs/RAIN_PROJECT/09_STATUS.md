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
| Browser B0–B2 | DONE ตาม scope | Research และ architecture specification |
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

## 10. Browser B2 architecture closeout — 2026-12-12

**สถานะ: DONE — Architecture Specification only.**

การตรวจ B2 แบบละเอียดพบช่องว่างเดิมว่าเอกสาร docs/RAIN_PROJECT/04_BROWSER.md บน main มีเพียงสรุประดับสูง ขณะที่รายละเอียด B2 ฉบับปิดงานยังอยู่ใน historical commit 07587b8a8586b7a6c7723d2358debeb2748cbd4c และไฟล์ compatibility path เป็น pointer ตามกฎ MAIN ONLY

### สิ่งที่ดำเนินการ

- คืนรายละเอียด B2 ฉบับ final decisions/closure เข้า canonical docs/RAIN_PROJECT/04_BROWSER.md บน main โดยอ้างอิง historical §57 และคงขอบเขตที่ได้รับการยืนยัน
- บันทึก Host/isolated Renderer topology, AIDL v1/PFD contract, INSEE lifecycle, SINGTO rendering/readback, parser/CSS/layout disposition, broker/security boundaries, toolchain/reproducibility, performance methodology และ verification gates
- เพิ่มการตรวจรับ B2 รายข้อใน docs/RAIN_PROJECT/10_QUALITY.md
- แก้ความกำกวมด้าน Network ให้สอดคล้องกับ 08_RELEASE_SECURITY.md: initial profile ใช้ HTTPS และ same-origin GET/HEAD เท่านั้น; cleartext HTTP ยังคงปิด เว้นแต่มีการอนุมัติ exception แยกต่างหาก
- คง B2 เป็น DONE เฉพาะ architecture specification ไม่ยกระดับ N4/N6/N9 และไม่ถือเป็น production/source-import approval

### หลักฐานเอกสาร

| รายการ | Commit |
|---|---|
| Restore detailed B2 specification — 04_BROWSER.md | [b96eda8aab9b6254db5c2ad3cd75dbf7bb927b9f](https://github.com/phukthaisongp1-collab/Rain/commit/b96eda8aab9b6254db5c2ad3cd75dbf7bb927b9f) |
| Add B2 acceptance criteria — 10_QUALITY.md | [27db464362dd2061871d7a045a096aa8e1eeb4f0](https://github.com/phukthaisongp1-collab/Rain/commit/27db464362dd2061871d7a045a096aa8e1eeb4f0) |

### Verification boundary

- Documentation review: PASS — final B2 section restored and acceptance criteria recorded.
- Consistency review: PASS — cleartext HTTP remains disabled under current Security policy; B2 does not alter that policy.
- Android build / JVM / instrumentation / physical-device tests: NOT RUN — no source code changed in this documentation closeout.
- N4: FAILED / OPEN — Android runtime SIGSEGV remains unresolved.
- N6: NOT PASSED — Android render/readback/PFD end-to-end proof remains outstanding.
- N9: BLOCKED — requires N4 and N6 plus combined evidence review.
- B6: BLOCKED — do not start until N9 passes and the required Owner acceptance/implementation authorization is obtained.

No source code, Gradle, manifest, AIDL/PFD implementation, Core contracts, dependency, workflow, ABI, signing, updater, release configuration, PR state, tag or APK was changed. Open PRs were left untouched.

### Next task

**N4 root-cause investigation** is the next Browser Engine critical-path task. After N4 is resolved, complete N6, assemble N9 evidence, and obtain Owner acceptance before B6.
