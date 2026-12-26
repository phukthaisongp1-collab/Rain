# RAIN — Owner Decision Addendum: Four-Phase Governance & Work Continuity

**Decision date:** 2026-12-26  
**Status:** APPROVED — Owner confirmation in project conversation  
**Authority:** Addendum to `02_DECISIONS.md`; this addendum is authoritative for the subjects below where older text conflicts.  
**Applies to:** All workers, Developers, reviewers, PMs and AI assistants working on RAIN.

## 1. Four-phase project sequence

The approved project sequence is:

1. **Phase 1 — Research & Reverse Engineering:** complete the approved Firefox archive research and pass its closure/knowledge gates.
2. **Phase 2 — Architecture & Structure Planning:** after Phase 1 acceptance, design the new RAIN architecture and structure. Phase 2 must contain exactly seven work packages: B0, B1, B2, B3, B4, B5 and B6. No B7 or higher is permitted. The actual scope/title of each B must be derived from Phase 1 evidence and approved in the Architecture & Execution Blueprint.
3. **Phase 3 — Legacy Code Cleanup:** after Phase 2 Blueprint approval, remove/retire old code and systems only within the approved cleanup manifest. Preserve all protected app identity, signing, update, release and user-data compatibility requirements.
4. **Phase 4 — Implementation:** after Phase 3 acceptance, implement the new RAIN systems strictly according to the Phase 2 approved B0–B6 plan.

No phase may be skipped or started early. Approval to close/start one phase does not authorize work in another phase.

## 2. Phase and B boundaries

- Phase 1 is research only; no RAIN implementation or legacy deletion.
- Phase 2 is architecture/structure/work planning only; it does not authorize source implementation or legacy deletion.
- Phase 3 is cleanup only; it does not authorize new implementation.
- Phase 4 is implementation only, constrained by the approved Blueprint.
- B0–B6 are the only B-level work packages. The Phase 4 implementation must map to the same approved B0–B6 boundaries.
- Work items below B level use Task IDs and do not create additional B packages.
- A B or phase may not be expanded, reordered, split, merged or re-scoped without an approved Change Request.

## 3. Absolute no-out-of-plan rule

Every worker must execute only the exact scope approved by the Owner:
- no unapproved features, refactors, cleanup, architecture changes, dependency changes, file changes or interface changes;
- no silent fixes for defects outside the assigned scope;
- no assumptions when a specification is incomplete or contradictory;
- stop only the affected work, preserve evidence, and submit a Change Request to PM/Owner;
- resume changed work only after explicit approval.

This rule applies even when a worker believes an out-of-plan change would improve quality or speed.

## 4. Phase 2 completeness obligation

Phase 2 must not be rushed. Before Owner approval, the Architecture & Execution Blueprint must fully define:
- product/system scope and explicit exclusions;
- architecture, component ownership, lifecycle and process/thread boundaries;
- package/module/directory/file structure and ownership;
- dependency graph and exact B0–B6 work breakdown;
- interfaces/contracts, inputs/outputs, error behavior and compatibility rules;
- data lifecycle, persistence, migration and recovery;
- security, privacy, permissions, license and provenance controls;
- build/dependency strategy and supported environment;
- Phase 3 legacy inventory, disposition and exact cleanup manifest;
- Phase 4 implementation mapping and task dependencies;
- test matrix, validation timing, commands/workflows, environments and PASS/FAIL criteria;
- Definition of Done, risk register, recovery/rollback plan and handover system;
- preservation of Application ID, existing Keystore/Signing Certificate, updater, Release Workflow, persistent data and install-over-existing compatibility.

Every important decision must trace to Phase 1 evidence or be explicitly identified as an Owner decision/assumption requiring approval. No architecture may be invented to fill an evidence gap.

## 5. Testing cadence — Owner-approved restriction

Testing must be planned in Phase 2 and executed only at these scheduled points:
1. **At the close of each implementation B in Phase 4 (B0–B6)** — run the complete test/validation set assigned to that B.
2. **At the close of each Phase** — run the approved Phase Close validation set.

Do not run tests repeatedly during implementation, after minor edits, or merely for reassurance. Do not add ad hoc test runs without Owner approval.

This changes test timing only; it does not lower, waive, suppress or remove any quality, security, regression, compatibility or acceptance requirement. Required tests must be consolidated into the B-close or Phase-close validation cycles.

If a serious safety, data-integrity, security, privacy, signing or release risk is discovered, stop the affected work and notify Owner immediately. An emergency test run still requires explicit Owner approval unless the approved plan has already defined that exact emergency procedure.

Reviewing source, Git diffs, existing CI logs and prior test artifacts is not a new test run. Evidence from an older commit must never be represented as validation of a newer commit.

## 6. Mandatory Project Document & Knowledge Gate

No worker may start or resume work until they:
- read all active canonical project documents listed in the Master Index/Document Register that apply to the project and assigned task;
- read the current Owner decisions, current Phase plan, assigned B/Task specification, relevant interfaces/dependencies, Quality, Security/Release and current project state;
- verify exact repository HEAD and current changes;
- pass an Understanding Check by answering scenario-based questions and citing exact document paths/sections.

A simple “I have read everything” statement or checkbox is not sufficient evidence. The check records worker, timestamp, repository SHA, document revisions, questions, answers, citations, reviewer and PASS/FAIL result.

Historical/superseded documents must be identified as such in the register. They are not current instructions; read them only when the task requires historical context. If an active canonical document is missing, contradictory or has unknown status, stop and ask PM/Owner.

When an approved document changes in a way that affects a task, the worker must read the changed sections and impacted dependencies and pass a delta Understanding Check before continuing affected work.

## 7. Developer continuity and handover

RAIN must remain recoverable if a worker changes, disconnects, times out or becomes unable to write a handover report.

The mandatory continuity system consists of:
- **Task Ledger:** authoritative task status and dependencies;
- **Next Action Card:** exact next actionable instruction, tied to approved spec;
- **Work Journal:** append-only record of meaningful work events;
- **Checkpoint:** exact commit, working-tree state, changed paths and current subtask;
- **Acceptance Record:** exact SHA, test run IDs, environment, evidence and acceptance decision;
- **Standard Handover:** structured handover by outgoing worker;
- **Emergency Recovery:** evidence-based takeover when no handover is available.

Next Action Cards must be prepared before work begins, not only when a worker leaves. They must identify objective, prerequisites, allowed/prohibited files, exact spec references, outputs, acceptance criteria, scheduled test point, stop conditions and next dependency.

## 8. Emergency takeover when the previous worker cannot hand over

The incoming worker must not assume the previous task is complete. They must:
1. pass the Mandatory Project Document & Knowledge Gate;
2. inspect the canonical project state and approved Task/B specification;
3. inspect repository ref, exact HEAD, history, changed files, working-tree state where available, PR/CI records and existing artifacts;
4. reconcile Task Ledger/Next Action against repository evidence;
5. classify findings VERIFIED / UNVERIFIED / UNRESOLVED;
6. preserve all uncommitted or unexplained changes; never reset, clean, overwrite or force-push to make the tree appear consistent;
7. create an Emergency Handover Record from verifiable evidence;
8. identify the exact safe next action and blockers;
9. obtain PM/Owner authorization when state, scope or safety is uncertain.

A commit is not proof of acceptance. A CI run is valid only for its exact source SHA and test scope. If local uncommitted changes cannot be recovered, stop and report rather than silently discard or recreate them from guesswork.

## 9. Task completion and acceptance

A task is not accepted merely because code was written or committed. Every B must meet the approved Definition of Done:
1. implementation matches approved scope;
2. integration matches approved interfaces and dependencies;
3. scheduled B-close validation passes;
4. security/privacy/license/data/update requirements pass;
5. documentation and traceability are complete;
6. acceptance record is complete and reviewed.

Use COMPLETED for implementation work finished but not yet accepted. Use ACCEPTED only after required evidence and review pass. Never claim PASS, DONE or ACCEPTED without evidence tied to exact commit and criteria.

## 10. Change control

Any proposed change to phase order, B0–B6, architecture, file scope, dependencies, interfaces, test timing, acceptance criteria, security/privacy requirements or protected app/release behavior requires a Change Request and explicit Owner approval before implementation.

## 11. Protected project invariants

This addendum does not authorize:
- deleting source outside the Phase 3 approved cleanup manifest;
- changing Application ID `com.rain.browser`;
- changing or replacing the existing Keystore or Signing Certificate;
- changing updater, Release Workflow or update metadata contract without separate approval;
- breaking persistent user data or install-over-existing compatibility;
- merging/closing PRs, force-pushing, resetting/re-writing shared history;
- creating official APKs, tags/releases or publishing releases without separate approval;
- copying decompiled Firefox code/assets/binaries or unapproved third-party materials.

## 12. Supersession and precedence

For the subjects explicitly covered here, this Owner decision supersedes conflicting earlier project text, including:
- older phase/roadmap sequencing and the superseded B0–B14 plan;
- earlier instructions that conflict with the four-phase sequence and exact B0–B6 ceiling;
- earlier routine testing cadence that permits interim/diagnostic runs without Owner approval;
- older onboarding requirements that conflict with the current Phase 1 archive boundary or the Mandatory Project Document & Knowledge Gate;
- legacy architecture statements superseded by Owner Decision `02_DECISIONS.md §9.1`.

Unchanged requirements remain in force, including quality thresholds, security/privacy, license/provenance, data protection, app identity, signing, updater, release safety and evidence integrity. Where this addendum does not expressly change a requirement, the existing canonical requirement remains effective.

**This addendum records governance and planning rules only. It does not mean Phase 1 is complete, does not approve any architecture before Phase 2 review, and does not authorize implementation or cleanup before their phase gates.**
