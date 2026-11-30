# RAIN Browser — Working Rules and Project Handoff

**Repository:** `phukthaisongp1-collab/Rain`  
**Applies to:** All future RAIN Browser planning, implementation, GitHub work, and physical-device acceptance  
**Approved by:** CEO direction recorded 2026-11-30  
**Status:** Active — mandatory project working agreement

---

## 1. Mandatory pre-planning read

Before proposing, estimating, or starting **any new RAIN Browser task**, the Developer must:

1. Read this document in full.
2. Read the latest `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md` master tracker.
3. Read the relevant technical specification, decision record, checklist, or task document for the requested area.
4. Check the latest GitHub branch, PR, commit, and CI state relevant to that task.
5. Confirm the current approved scope and constraints before writing code.

This is a mandatory gate for every new planning cycle, not a one-time setup. Do not rely only on chat history or memory. If the documents conflict, stop and ask the CEO/PM rather than guessing. Do not ask the user to repeat a decision that is already recorded in the current GitHub documents.

## 2. Two separate workstreams

RAIN Browser work must be tracked as two distinct workstreams. Never combine their progress percentages.

### A. GitHub — development and repository delivery

This workstream includes:
- Source-code implementation and bug fixes.
- UI, graphics, theme, and app-owned screen changes.
- Unit and automated tests, source review, lint, builds, and CI.
- Branches, commits, PRs, review findings, and repository documentation.
- Code-level completion and implementation handoff.

**GitHub progress** measures only approved development/repository tasks and their stated evidence. Physical-device testing is not deducted from this percentage.

### B. Physical-device acceptance — real-device testing

This workstream is separate and includes:
- Installing and upgrading the target app version on a physical Android device.
- Real interaction and behavior checks.
- Visual layout, accessibility, touch target, font-scale, navigation, popup/redirect, session restoration, and other checklist cases.
- Recording device model, Android version, WebView version, evidence, defects, and retest results.

Physical-device acceptance has its own status and report. It must not reduce the GitHub development percentage.

## 3. Progress and completion language

Always report the two workstreams separately:

| Workstream | What 100% means |
|---|---|
| GitHub development | All approved development tasks in the defined scope are implemented and their required repository/automated evidence is recorded. |
| Physical-device acceptance | All applicable physical-device acceptance cases are executed, failures resolved or explicitly dispositioned, and the acceptance record is complete. |

It is valid to report **GitHub development 100%** while physical-device acceptance is still pending. Do not describe the whole release as device-accepted or ready for publication unless the relevant acceptance and release gates have also passed.

Deferred or explicitly out-of-scope items (for example, Translate Page and Reading Mode while they remain deferred) are excluded from the applicable development denominator. State exclusions clearly; do not silently count them as completed.

## 4. Planning and execution workflow

For every new task:

1. Complete the mandatory pre-planning read in Section 1.
2. Find the existing Task ID in the master tracker. Reuse it when continuing existing scope; do not create duplicate work.
3. If genuinely new scope is requested, define a new task and acceptance criteria in the tracker before implementation.
4. Check dependencies and identify work that can safely be performed in parallel.
5. Ask one focused clarification before coding only when a required specification detail is missing, ambiguous, or contradictory.
6. Implement only CEO/PM-approved scope.
7. Record changed files, commit/branch, tests and CI evidence, limitations, and next step.
8. Update the GitHub tracker/documentation when task status or evidence changes.
9. Keep physical-device acceptance tasks in the separate acceptance checklist/workstream.

## 5. GitHub and release safety constraints

The following existing project rules remain mandatory:

- Never change the existing Android Keystore.
- Never change the existing Signing Certificate.
- Preserve the existing Release workflow; do not modify it without explicit approval.
- Do not merge any PR without explicit CEO approval.
- Do not create or publish an Official APK or GitHub Release without explicit CEO approval.
- Do not modify `main` directly; use the approved working branch/PR process.
- Do not claim silent installation where Android requires user confirmation.
- Do not claim a build, test, CI, merge, release, or device check succeeded without verifiable evidence.
- Preserve existing app identity and approved architecture unless a change is explicitly approved.

## 6. Current project references

- Master plan and task tracker: [RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md](RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md)
- Consolidated physical-device checklist: [RAIN_PHASE_6_VERIFICATION_CHECKLIST.md](RAIN_PHASE_6_VERIFICATION_CHECKLIST.md)
- Chrome-like Menu technical specification: [RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md](RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md)
- Neon UI specification: [RAIN_NEON_CYBERPUNK_UI_SPEC.md](RAIN_NEON_CYBERPUNK_UI_SPEC.md)

## 7. Current tracking principle

The master tracker is the source of truth for GitHub development tasks. The Phase 6 checklist is the source of truth for physical-device acceptance. Keep their purposes separate and cross-reference them where necessary.

**Before starting a new plan, read this agreement and the latest master tracker again.**

---
