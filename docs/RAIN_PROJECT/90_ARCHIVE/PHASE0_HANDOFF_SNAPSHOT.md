# RAIN Project Handoff and Change-Control Record

> **Snapshot date:** 2026-12-11  
> **Purpose:** Preserve a verifiable continuation point when a chat ends, fails, or is replaced.  
> **Authority:** GitHub repository evidence and owner-approved decisions. This file is a snapshot, not permission to bypass approval gates.

## 1. Mandatory operating rule

**Every project change must be recorded in the same work session, immediately after the change is made and before proceeding to the next independent task. Do not wait for phase completion or chat closeout.**

This applies to:
- source code, tests, build files, workflows and dependencies;
- plans, specifications, architecture, security and data decisions;
- task status, blockers, scope changes and owner approvals;
- branches, commits, pull requests, CI runs, artifacts and test evidence;
- failed attempts, rollbacks, cancellations and reverted changes.

For each change, update the affected module/plan document and this handoff record when the project-wide continuation state, current branch/commit, next action, blocker, approval, CI evidence or cross-module dependency changes.

### Required change transaction

1. Inspect the current branch, HEAD, working tree/diff and relevant specification before changing anything.
2. Make only the authorized change.
3. Record the change immediately: what changed, why, affected paths, owner approval (if required), commit SHA and resulting status.
4. Record validation evidence exactly: workflow/run ID, tested commit, passed/failed/skipped counts, artifact ID and unresolved failures. Never infer success from a different commit or workflow.
5. Re-read the updated documents and verify they agree with the resulting repository state.
6. Only then begin the next independent task.

If documentation cannot be updated or verified, stop further work and report the exact gap. Never claim the handoff is current when it is not.

### Chat interruption / resume protocol

At the start of every new or resumed work session:

1. Read this file and the linked module plan/architecture/research documents.
2. Query GitHub for the current branch HEAD, recent commits, open PRs and latest relevant workflow runs.
3. Compare the repository state with the last recorded snapshot.
4. Treat newer repository evidence as authoritative; reconcile the handoff before implementation.
5. Identify the last verified completed action and the next authorized action.
6. Do not repeat completed work, assume uncommitted work survived, or infer success from chat history.

At the end of a session, update this file even if the work stopped early, failed, or was blocked. State the exact stopping point and next safe action.

## 2. Project identity and fixed constraints

- Repository: `phukthaisongp1-collab/Rain`
- Application ID: `com.rain.browser`
- Product direction: Greenfield RAIN Browser / modular RAIN Core.
- Core is a thin hub and contract layer; `:app` is the composition root. Core must not know the module list or contain Browser/Downloader/Player feature logic.
- Browser is a feature module, not the Core or system-wide center.
- RAIN builds its own browser engine. INSEE is the RAIN JavaScript Engine; SINGTO is the RAIN Rendering Engine. Firefox/Mozilla is a research reference and a possible source of individually reviewed components, not the embedded browser engine or product identity.
- No GeckoView or wholesale Firefox/Gecko engine embedding.
- Preserve update-over-existing-app compatibility. Do not uninstall or clear user data as a required update step.
- Preserve Application ID, Keystore, Signing Certificate and Release Workflow.
- No merge of open PRs, no main update, no force push/reset, no tag, Release, Candidate APK or Official APK without explicit approval.
- Do not change Core contracts/message bus during Browser work without a separate owner decision.
- Do not weaken security, skip tests, remove acceptance criteria or import unreviewed source/dependencies.
- Do not put Cookie, Authorization, Token, Referer, request headers or credentials in Core messages.
- No telemetry/analytics or browsing-data exfiltration; no DRM bypass.
- Current target ABI is arm64-v8a unless owner changes it.
- Offline data cleanup policy is approximately 24 hours where appropriate, not indefinite retention.

## 3. Current verified repository snapshot

**Snapshot is based on GitHub evidence inspected on 2026-12-11.**

| Item | Verified state |
|---|---|
| Active Browser work branch | `feature/browser-layout-renderer` |
| Browser branch HEAD | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| Latest commit message | `docs(browser): track approved INSEE and SINGTO feasibility work` |
| Latest Android Build run | `48768964740` — SUCCESS |
| Tested commit for that run | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| Main | Not changed by this handoff work |
| Browser feature branch PR | No PR was listed for `feature/browser-layout-renderer` at snapshot time |
| Core integration PR | #106 open, Draft; not merged |
| Core build PR | #105 open, Draft; not merged |

The Android Build success is app-level CI evidence only. It does **not** prove native SpiderMonkey, WebRender/SWGL or parser feasibility, and it does not close B1/B2.

### Open pull requests at snapshot time

| PR | Branch | State | Rule |
|---|---|---|---|
| #106 Core Integration | `integration/core-s1-s9` | Open Draft | Do not merge without owner approval |
| #105 Core S1–S9 | `feature/core-build` | Open Draft | Do not merge without owner approval |
| #104 Legacy teardown | `feature/core-s05-teardown` | Open Draft | Leave untouched |
| #103 HUB/module contract draft | `phase1/product-requirements-draft-20261208` | Open Draft | Do not treat draft as approved over fixed Core decisions |
| #102 Phase 0 audit | `phase0/initialization-audit-20261208` | Open Ready | Do not merge without owner approval |
| #99 Download repair roadmap | `docs/download-system-repair-roadmap-20261206` | Open Ready | Legacy reference only unless re-approved for Greenfield |
| #96 Downloader research | `docs/all-video-downloader-reference` | Open Ready | Research reference; not a completed implementation |

Always re-fetch PR state before acting; this table is a dated snapshot.

## 4. Core status

- Core S0–S9 are recorded as completed in the Core plan and have CI evidence on their respective work branches.
- PR #105 and integration PR #106 remain open and unmerged in this snapshot.
- Therefore do not describe the Core implementation as merged into `main` or assume all consumers are running from the integrated branch.
- Debug modules A–D are test scaffolding only and must not ship in release builds.

## 5. Browser status and B5 baseline alignment

Source plan: [BROWSER_PLAN.md](modules/BROWSER_PLAN.md)  
Architecture: [ARCHITECTURE.md](modules/browser/ARCHITECTURE.md)  
Research: [ENGINE_RESEARCH.md](modules/browser/ENGINE_RESEARCH.md)  
Source reuse manifest: [SOURCE_REUSE_MANIFEST.md](modules/browser/SOURCE_REUSE_MANIFEST.md)

| Phase | Status | Meaning |
|---|---|---|
| B0 | DONE | Project gates and direction recorded |
| B1 | DOING | Firefox system/source research and source/license/dependency closure remain incomplete |
| B2 | DOING | RAIN Engine architecture and Android ARM64 native feasibility design remain incomplete |
| B3 | DONE — prototype | Isolated renderer bootstrap, AIDL IPC v1, HTML parser/DOM proof; not production browser |
| B4 | DONE — prototype | Initial scoped CSS engine; not Stylo or full CSS conformance |
| B5 | DONE — prototype | First static renderer, PFD frame transport and Host presentation; not general web rendering or Firefox parity |
| B6 | BLOCKED | Production JavaScript/DOM/event-loop integration waits for B1/B2 gates |
| B7–B10 | TODO | Networking/resources, storage/security, process/media/accessibility and full acceptance |

**B5 Baseline Alignment:** B5 and the owner instructions given during B5 form the baseline for reviewing all related work. Preserve the verified B5 prototype and tests. Align B0–B4, B1 and B2 to that baseline without repeating completed work or downgrading the final RAIN Engine capability target.

**Engine ownership:** RAIN owns INSEE and SINGTO. Firefox is studied deeply for capabilities, architecture, behavior and candidate source components. Any source reuse must be reviewed per component for exact files, notices, generated inputs, dependency closure, Android target build, security and technical compatibility. Research does not make Firefox/GeckoView the RAIN Engine.

## 6. Authorized Browser feasibility work

The Browser plan §74 records the current owner authorization for feasibility/build-test infrastructure. It does not authorize production B6 integration, Core changes, release changes or unreviewed source imports.

| Work ID | Item | Snapshot status |
|---|---|---|
| N1 | Inspect Android Build workflow and design non-release native CI path | TODO — next action |
| N2 | Pin Android ARM64 NDK/Rust/Cargo/C++ toolchain | TODO |
| N3 | INSEE SpiderMonkey source/build/dependency/license closure and minimal JSAPI embedder build | TODO |
| N4 | INSEE Android runtime harness, thread/GC/shutdown/Test262/JIT evidence | TODO |
| N5 | SINGTO WebRender/SWGL Cargo/native/license closure | TODO |
| N6 | SINGTO Android ARM64 render/readback/PFD proof | TODO |
| N7 | HTML parser exact subset/license/Android compile/html5lib differential proof | TODO |
| N8 | Revised B2 implementation specification | TODO |
| N9 | B1/B2 evidence review and gate recommendation | BLOCKED until evidence is complete |

The next authorized action is N1. Follow the dependency order in BROWSER_PLAN.md §74 and update both the relevant tracker and this handoff immediately after each change.

## 7. Prototype and CI evidence boundaries

- B3 CI: run `48418280171` — 68/68 JVM and 26/26 Android 16 instrumentation tests, as recorded in the Browser plan.
- B4 CI: run `48501216073` — 56 authored CSS tests for the scoped prototype, as recorded in the Browser plan.
- B5 CI: run `48702682748` — 151/151 JVM and 32/32 Android 16 instrumentation tests, as recorded in the Browser plan.
- Latest app CI at this snapshot: run `48768964740`, SUCCESS on HEAD `840faa7...`.
- These results prove their recorded scopes only. They do not prove native engine readiness, full standards compatibility, Firefox parity or real-device acceptance.

## 8. Documentation map and update responsibility

| File | Responsibility |
|---|---|
| `docs/PROJECT_HANDOFF.md` | Cross-project continuation snapshot, current verified state, constraints and next action |
| `docs/modules/BROWSER_PLAN.md` | Browser phase tracker, work packages, gates, attempts and Browser CI evidence |
| `docs/modules/browser/ARCHITECTURE.md` | RAIN Engine architecture and implementation specification |
| `docs/modules/browser/ENGINE_RESEARCH.md` | Firefox/Mozilla subsystem research and evidence |
| `docs/modules/browser/SOURCE_REUSE_MANIFEST.md` | Exact candidate source files, licenses, notices and dependency closure |
| `docs/CORE_PLAN.md` | Core scope, contracts, milestones and CI evidence |
| `docs/WORK_ORDER_5.md` | Current Core work order and technical constraints |

When another module becomes active, add its authoritative plan and handoff link here. Do not duplicate full specifications in this file; link to the module source of truth and summarize only the current continuation state.

## 9. Change log

| Date | Change | Evidence / commit | Handoff action |
|---|---|---|---|
| 2026-12-11 | Initial continuity protocol and project snapshot created | Browser branch HEAD `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc`; Android Build run `48768964740` SUCCESS | Establish baseline; future changes must append an entry and refresh affected status |

## 10. Required closeout template

Append or update an entry for every change transaction:

```text
Date/time:
Change ID / task:
Owner approval / spec:
Branch:
Parent HEAD:
Changed paths:
Summary:
Commit:
CI workflow/run:
Test counts (passed / failed / skipped):
Artifacts:
Status before -> after:
Blockers / risks:
Next authorized action:
Handoff verification:
```

A commit without updated task evidence is not a complete work transaction. A chat statement without repository evidence is not proof of a repository change.
