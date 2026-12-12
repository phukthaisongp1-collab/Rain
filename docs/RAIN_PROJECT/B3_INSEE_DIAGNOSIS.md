# INSEE B3 Runtime Diagnosis — Initial Finding

**Date:** 2026-12-13  
**Status:** API-contract defect identified in the previous harness; runtime confirmation PENDING.  
**Pinned Mozilla revision:** 931381b1133c7a436c9a9c63fb8d6fd100f65b51  
**RAIN diagnostic branch:** feature/browser-b3-insee-diagnostics

## 1. Initial finding

The previous RAIN feasibility harness performed this sequence:

1. JS_Init()
2. JS_NewContext()
3. JS_NewGlobalObject()
4. JSAutoRealm
5. JS::InitRealmStandardClasses()
6. Evaluate JavaScript
7. JS_DestroyContext()
8. JS_ShutDown()

Inspection of the exact pinned Mozilla source found a missing mandatory initialization call. In js/public/Initialization.h, the API contract for JS::InitSelfHostedCode states that embedders must call it exactly once per runtime/context, before the first JS_NewGlobalObject call. The prior harness did not call it.

The SpiderMonkey shell at the same revision calls JS::InitSelfHostedCode(cx) before creating the global object. The omission is therefore a concrete JSAPI contract violation and a strong candidate explanation for the earlier Global/Realm initialization failure.

**This is not yet a confirmed root cause.** Only an Android ARM64 runtime comparison can establish whether the legacy sequence reproduces the reported SIGSEGV and whether the corrected sequence resolves it.

## 2. Diagnostic harness

RAIN-owned files added:

- tools/native/insee-b3-diagnostics/main.cpp
- tools/native/insee-b3-diagnostics/build.sh
- tools/native/insee-b3-diagnostics/run-on-android.sh
- tools/native/insee-b3-diagnostics/README.md
- .github/workflows/insee-b3-runtime-diagnostics.yml

The harness runs two separate processes:

- Legacy negative control: omits JS::InitSelfHostedCode to match the prior sequence.
- Corrected sequence: calls JS::InitSelfHostedCode(cx) once, before JS_NewGlobalObject.

Every major operation emits a flushed stage marker. Context/global/realm work is confined to one dedicated owner thread. JS_Init runs before the owner thread starts, and JS_ShutDown runs after the owner thread joins. The corrected sequence initializes standard classes before firing the new-global hook and then evaluates a fixed local script.

## 3. Native source handling and data exclusion

- Mozilla source is checked out only to the ephemeral GitHub Actions workspace at the pinned revision.
- The workflow configures SpiderMonkey as a JS standalone build with --without-intl-api. The pinned Mozilla configure source confirms this option disables the ECMAScript Internationalization API for standalone JS builds; it excludes the unresolved SIX ISO-4217 generated data from this diagnostic build.
- No Mozilla source, binary, header, dependency or library is committed to RAIN.
- The workflow does not upload or publish native binaries or shared libraries because full source/license/notice closure remains unaccepted.
- No RAIN Android app, manifest, Gradle dependency, signing or release configuration is modified.

## 4. Test/evidence state

| Test | Current state | Notes |
|---|---|---|
| B3-NATIVE-001 | PARTIAL | Exact source revision and toolchain pins are in workflow; tested runtime device remains unknown |
| B3-NATIVE-002 | OPEN | Build scope excludes SIX data; complete source/license/notice closure is still required |
| B3-NATIVE-003 | QUEUED | Workflow run 49025351602 at source SHA 138114eef05544d9f825945df3a96a3c06a3c220 is queued |
| B3-NATIVE-004 | PENDING | Link and ELF metadata are emitted only after successful build |
| B3-INSEE-001 | IMPLEMENTED / NOT RUN | Dedicated owner thread and same-thread context lifecycle in harness |
| B3-INSEE-002 | NOT RUN | Physical Android runtime not executed |
| B3-INSEE-003 | NOT RUN | Legacy/corrected global and realm sequence awaits device execution |
| B3-INSEE-004 | NOT RUN | Fixed local script awaits device execution |
| B3-INSEE-007 | OPEN | Root-cause hypothesis identified; symbolized Android crash stack and runtime comparison not yet captured |

GitHub Actions run 49025351602 is queued at source SHA 138114eef05544d9f825945df3a96a3c06a3c220: https://github.com/phukthaisongp1-collab/Rain/actions/runs/49025351602. The build result must be recorded against this exact SHA before B3-NATIVE-003 can be marked PASS.

## 5. Runtime execution boundary

The public repository's CI workflow deliberately does not expose a downloadable binary artifact. A physical Android ARM64 test still needs a controlled execution path with the exact build output and matching shared libraries. Do not substitute an x86_64 emulator, host Linux execution or build-only result for Android ARM64 evidence.

The current status is therefore:

- API-contract omission: CONFIRMED by pinned source inspection.
- Cause of prior SIGSEGV: HYPOTHESIS — NOT YET CONFIRMED.
- Corrected JSAPI sequence: IMPLEMENTED in diagnostic harness — NOT YET EXECUTED on Android.
- N4/N9: OPEN; no acceptance gate is closed by this finding.
