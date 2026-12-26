# RAIN — Architecture & Execution Blueprint (Phase 2 Deliverable Template)

**สถานะ:** TEMPLATE ONLY — ยังไม่ใช่ Architecture approval  
**เริ่มกรอกได้:** หลัง Phase 1 ผ่าน Gate และได้รับอนุมัติเริ่ม Phase 2  
**ห้ามใช้เอกสารนี้เป็นอำนาจเริ่ม implementation หรือ cleanup**

## 1. Document control

- Blueprint revision:
- Owner approval:
- Approval date:
- Source Phase 1 report revision/commit:
- Supersedes:
- Status: DRAFT / REVIEW / APPROVED / SUPERSEDED

## 2. Evidence baseline

- Research archive identity/checksum:
- Inventory totals:
- Phase 1 Gate results:
- VERIFIED findings:
- UNVERIFIED findings:
- UNRESOLVED findings:
- Findings accepted as design inputs:
- Findings excluded and reasons:

ทุก architecture decision ต้องอ้างอิง evidence ID/path/symbol; hypotheses ต้องระบุชัดและห้ามใช้เป็น verified fact

## 3. Product and system requirements

- Product scope:
- User-facing capabilities:
- Non-functional requirements:
- Explicit exclusions:
- Compatibility requirements:
- Security/privacy invariants:
- License/provenance requirements:
- Data lifecycle/retention requirements:

## 4. Target architecture

- Architecture overview:
- Component/subsystem boundaries:
- Ownership and lifecycle:
- Process/thread model:
- Data/control flows:
- Networking/resource loading:
- Storage/profile/session model:
- Rendering/Web Platform/JavaScript strategy:
- Native/JNI/IPC boundaries (if applicable):
- Permission/security model:
- Error handling and recovery:
- Observability/diagnostics:
- Accessibility/localization:
- Build/dependency strategy:

ทุกหัวข้อต้องระบุ evidence, decision rationale, alternatives considered, risks และ unresolved items

## 5. Structure and file map

- Package/module structure:
- Directory tree:
- File ownership matrix:
- Files to create:
- Files to modify:
- Files to preserve:
- Files eligible for Phase 3 cleanup:
- Protected files:
- Dependency graph:
- Build graph:

ห้ามระบุไฟล์ลบ/แก้โดยไม่ตรวจ reference, resource usage, manifest/build/workflow use และ runtime ownership

## 6. B0–B6 Work Breakdown (exactly seven)

กำหนด B0, B1, B2, B3, B4, B5, B6 เท่านั้น ห้าม B7 หรือเกินกว่านี้ แต่ละ B ต้องมีหัวข้อดังต่อไปนี้:

### B0
- Title/objective:
- Scope and exclusions:
- Evidence references:
- Inputs/prerequisites:
- Outputs/deliverables:
- Architecture decisions:
- Interfaces/contracts:
- Dependencies:
- Allowed files/paths:
- Prohibited files/paths:
- Error/security/lifecycle cases:
- Test plan and validation point:
- Acceptance criteria:
- Risks/open questions:
- Next B dependency:

### B1
ใช้ field set เดียวกับ B0

### B2
ใช้ field set เดียวกับ B0

### B3
ใช้ field set เดียวกับ B0

### B4
ใช้ field set เดียวกับ B0

### B5
ใช้ field set เดียวกับ B0

### B6
ใช้ field set เดียวกับ B0

ห้ามเว้น field สำคัญโดยไม่ระบุ N/A พร้อมเหตุผล ห้ามเพิ่ม B7+; งานย่อยใช้ Task IDs ภายใน B เท่านั้น

## 7. Phase 3 Legacy Cleanup Plan

- Legacy inventory:
- Per-component disposition: REUSE / ADAPT / RESEARCH ONLY / REPLACE / RETIRE
- Evidence and rationale:
- Dependency/reference closure:
- Exact cleanup manifest:
- Protected files/assets:
- Order of operations:
- Recovery points:
- Data migration/preservation:
- Build/update compatibility:
- Phase 3 acceptance criteria:

ห้ามลบ source ใดก่อน Phase 3 โดยมี manifest ที่ Owner อนุมัติ

## 8. Phase 4 Implementation Plan

- B0–B6 implementation mapping:
- Task breakdown:
- Dependency order:
- Interface freeze points:
- File/package ownership:
- Integration strategy:
- Error/recovery strategy:
- Security/privacy implementation:
- License/provenance gates:
- Performance/resource budgets:
- Rollback/recovery strategy:
- Definition of Done:

## 9. Testing & Validation Plan

สำหรับแต่ละ B:
- Test suites and exact commands/workflows:
- Test environment:
- Required fixtures/data:
- Expected result:
- PASS/FAIL criteria:
- Evidence outputs:
- Scheduled run point (B close only):
- Required CI/emulator/device coverage:
- Tests deferred to Phase close/final integrated acceptance:

Phase close:
- Complete test matrix:
- Exact run sequence:
- Environment and evidence:
- PASS/FAIL criteria:

ห้ามกำหนด routine test runs ระหว่างงาน; ยึด `04_EXECUTION_AND_TESTING_RULES.md`

## 10. Security, privacy and data

- Threat model:
- Origin/process isolation:
- Permissions and user consent:
- Credential/token handling:
- Storage encryption/access:
- Private browsing guarantees:
- Data deletion/retention:
- Network/SSRF/redirect protections:
- Native memory/resource safety:
- Supply-chain/license/provenance:

## 11. App identity, update and release compatibility

- Application ID: `com.rain.browser`
- Existing Keystore and Signing Certificate preservation:
- Existing updater behavior and metadata contract:
- Release Workflow preservation:
- Persistent user data compatibility:
- Install-over-existing test plan:
- versionCode/versionName constraints:
- Protected files and owners:

ห้ามถือว่าเอกสารนี้อนุมัติการเปลี่ยน signing/release/updater หรือการเผยแพร่ APK

## 12. Dependency and risk register

| ID | Dependency/risk | Evidence | Impact | Mitigation | Owner | Status |
|---|---|---|---|---|---|---|

## 13. Developer continuity system

- Document Register:
- Mandatory Knowledge Gate:
- Task Ledger:
- Next Action Cards:
- Work Journal:
- Standard Handover:
- Emergency Recovery:
- Takeover authorization:

## 14. Definition of Done

ทุก B ต้องครบ:
1. Implementation ตาม scope/spec
2. Integration ตาม interface/dependency
3. Validation ตาม test plan ณ จุดที่กำหนด
4. Security/privacy/license/compatibility criteria
5. Documentation and traceability
6. Acceptance record and Owner/PM review

## 15. Completeness Review

Blueprint จะส่ง Owner อนุมัติได้เมื่อ:
- [ ] Evidence coverage and unresolved items explicit
- [ ] Architecture and ownership complete
- [ ] Structure/file/dependency maps complete
- [ ] B0–B6 exactly seven packages and all fields complete
- [ ] Phase 3 cleanup manifest and protections complete
- [ ] Phase 4 execution mapping complete
- [ ] Interface contracts and error/lifecycle behavior complete
- [ ] Security/privacy/data/license requirements complete
- [ ] Testing plan and test timing complete
- [ ] App identity/update/release compatibility complete
- [ ] Handover and Knowledge Gate complete
- [ ] Risks, recovery and rollback complete
- [ ] No contradictory or unowned requirements
- [ ] Owner approval recorded

**Approval effect:** Owner approval of this Blueprint authorizes only the explicitly stated scope and phase transition. It does not automatically authorize merge, APK/release, signing changes, or work outside the approved B0–B6 plan.
