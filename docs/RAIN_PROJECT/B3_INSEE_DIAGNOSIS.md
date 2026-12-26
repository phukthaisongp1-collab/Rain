# INSEE B3 Runtime Diagnosis — Initial Finding

> **Document status — historical-evidence:** รายงานนี้เป็นหลักฐานวินิจฉัยของงาน B3 ก่อน Reboot; ไม่ใช่ข้อกำหนดสถาปัตยกรรมปัจจุบันหรือการยืนยันว่า Engine ผ่าน Reboot acceptance.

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
| B3-NATIVE-003 | PASS — CI build/link | Run #8 (`49032792307`) at source SHA `e3d014a966387ceef447871f1e010937fa3140c1` completed successfully |
| B3-NATIVE-004 | PASS — CI metadata | Run #8 emitted and checked ARM64 ELF header/dynamic-section metadata; this is not device runtime evidence |
| B3-INSEE-001 | IMPLEMENTED / NOT RUN | Dedicated owner thread and same-thread context lifecycle in harness |
| B3-INSEE-002 | NOT RUN | Physical Android runtime not executed |
| B3-INSEE-003 | NOT RUN | Legacy/corrected global and realm sequence awaits device execution |
| B3-INSEE-004 | NOT RUN | Fixed local script awaits device execution |
| B3-INSEE-007 | OPEN | Root-cause hypothesis identified; symbolized Android crash stack and runtime comparison not yet captured |

GitHub Actions Run #8 (`49032792307`) completed with `success` at source SHA `e3d014a966387ceef447871f1e010937fa3140c1`: https://github.com/phukthaisongp1-collab/Rain/actions/runs/49032792307. The ARM64 SpiderMonkey build, RAIN harness compile/link, allocator-symbol check and ELF metadata checks passed. The workflow run reports zero uploaded artifacts; no executable or shared library is available for phone download.

## 5. Runtime execution boundary

The public repository's CI workflow deliberately does not expose a downloadable binary artifact. Run #8 confirms `total_count=0` for the run's Actions artifacts, and the workflow has no upload step. A physical Android ARM64 test still needs a controlled execution path with the exact build output and matching shared libraries. Do not substitute an x86_64 emulator, host Linux execution or build-only result for Android ARM64 evidence.

The current status is therefore:

- API-contract omission: CONFIRMED by pinned source inspection.
- Cause of prior SIGSEGV: HYPOTHESIS — NOT YET CONFIRMED.
- Corrected JSAPI sequence: IMPLEMENTED in diagnostic harness — NOT YET EXECUTED on Android.
- N4/N9: OPEN; no acceptance gate is closed by this finding.

## 6. Run #8 result and single-phone execution assessment — 2026-12-13

### 6.1 CI result
- Workflow run: `49032792307` (Run #8), conclusion `success`.
- RAIN source SHA: `e3d014a966387ceef447871f1e010937fa3140c1`.
- Passed: pinned SpiderMonkey ARM64 build, RAIN harness compile/link, `moz_xmalloc` dynamic-symbol guard, ELF header and dynamic-section inspection.
- GitHub Actions run artifact endpoint returned `total_count=0`; no downloadable executable or matching libraries were published.
- This closes the CI build/link evidence items only. It does not execute either probe on Android.

### 6.2 Termux compatibility finding
- The current `build.sh` defaults `NDK_HOST_TAG` to `linux-x86_64` and expects the NDK compiler under `toolchains/llvm/prebuilt/linux-x86_64/bin/`.
- The workflow builds on `ubuntu-24.04` and cross-compiles for Android ARM64. The current script is therefore not directly runnable in Termux as written.
- This is a script/environment compatibility finding, not proof that a specially adapted native build on the phone is impossible. A Termux build feasibility check must first record device ABI, Android API, available storage/RAM, Termux packages and whether the required host build tools can run.
- Do not replace the pinned compiler/toolchain or alter the build script merely to make it run on-device without a reviewed compatibility plan and equivalent evidence.

### 6.3 Current safe execution decision
- Do not add an Actions artifact upload step or publish/private-share native binaries at this stage. The existing Mozilla source/license/notice closure is still open, and no separate artifact-transfer approval is recorded.
- Do not fetch the Mozilla source onto the phone under the current narrow authorization, which confines the approved checkout to the ephemeral CI workspace.
- Next investigation: collect Termux device/toolchain/resource facts and determine whether a RAIN-owned minimal diagnostic can be built locally without importing unapproved Mozilla source. If not, the remaining route requires resolving provenance/license and obtaining explicit approval for a controlled binary transfer.
- Until a lawful and approved route exists, B3-INSEE-002/003/004 remain NOT RUN, B3-INSEE-007 remains OPEN, and N4/N9 remain OPEN.

## 7. Owner Termux inspection and revised execution decision — 2026-12-13

### 7.1 Observed device and toolchain
The Owner supplied the following Termux output from the only available Android phone:

- Device: TECNO LK7; Android API 36; ABI `arm64-v8a`.
- Clang 21.1.8; target triple `aarch64-unknown-linux-android24`.
- Git, Python/Python3, Clang/Clang++ and Make were installed. Rust/Cargo, CMake and Ninja were not installed at inspection time.
- Available memory: 1,539,272 kB (approximately 1.47 GiB); free storage: approximately 158 GB.
- `clang -print-sysroot` is unsupported by this Termux Clang invocation; this does not prevent reporting its target triple.
- No `$PREFIX/include/js/Initialization.h`, `jsapi.h`, or `mozjs` include directory was found.
- No `libmozjs*.so` or `libmozglue.so` was found under `$PREFIX/lib`.
- `pkg search mozjs` returned no package results.

### 7.2 Finding
The inspected Termux environment lacks the SpiderMonkey JSAPI headers and matching runtime libraries required by `main.cpp` and the existing harness. Therefore the current local environment cannot build or execute this harness. This finding does not establish that all conceivable on-device build methods are impossible; it establishes that installing generic build tools alone will not solve the missing primary dependency.

No package was installed and no local build was attempted. Do not check out Mozilla source onto the phone under the existing narrow authorization. Do not change the pinned NDK/toolchain or `build.sh` speculatively.

### 7.3 Revised execution route and gates
- Keep GitHub Actions as the reproducible Android ARM64 build environment.
- Complete exact-revision source, dependency, binary and notice license/provenance review. Evaluate each component and its redistribution conditions; do not assume a single license applies to the whole bundle.
- A controlled artifact upload/transfer is a separate action and requires its own explicit approval after the review. This documentation update does not grant that approval.
- If separately approved, transfer the exact diagnostic executable and matching libraries with source SHA, Mozilla revision, workflow/run ID, toolchain metadata and SHA-256 manifest. Verify the files on Termux before execution.
- Run legacy and corrected probes as separate processes on the physical phone and retain device details, stage logs and exit codes.
- Until that physical test is completed, B3-INSEE-002/003/004 remain NOT RUN, B3-INSEE-007 remains OPEN, and N4/N9 remain OPEN. CI build/link PASS does not close these runtime gates.

No source implementation, build script, workflow, artifact publication, app integration, APK packaging, signing, updater or release configuration was changed by this assessment.


## 8. Non-publishing provenance collector implementation — 2026-12-13

A RAIN-owned collector was added at `tools/native/insee-b3-diagnostics/collect-provenance.sh` and invoked by the diagnostic-only workflow after the harness build. Its intended evidence includes:

- The exact pinned Mozilla Git tree identity and tracked-tree manifest.
- The configured build's `./mach licenses` disclosure and strict CycloneDX `./mach sbom` output.
- SHA-256 inventory of NDK license/notice/copyright-named files.
- Exact `libc++_shared.so` SHA-256.
- ELF headers and dynamic dependency tables for the diagnostic executable, `libmozjs`, `libmozglue` and libc++ runtime.
- A compact SBOM/license summary written to the GitHub Actions step summary.

The collector does not upload or publish the executable, shared libraries, Mozilla source, SBOM or license bundle. Generated files exist only in the ephemeral runner workspace; the step summary records counts and selected metadata, not the complete source/notice bundle.

**Validation state:** implementation committed, but no workflow run for the new head has been observed yet. Therefore collector execution, command compatibility, completeness of the SBOM/license output and NDK notice inventory are **NOT RUN / UNVERIFIED**. Do not mark LIC-01..LIC-07 complete from the presence of the script alone. Full evidence retention and any artifact transfer remain blocked pending review and separate approval.

This diagnostic workflow change does not alter the app build, Gradle dependencies, manifest, signing, updater, release workflow, or any acceptance threshold.



## 9. Provenance collector Run #49039048185 — 2026-12-13

The workflow at RAIN commit `d2c5099f83d5182c8761bdae366b22b554588a41` completed successfully (Run #49039048185). The job built the Android ARM64 diagnostic harness and executed the first provenance collector revision.

Observed output:
- `./mach licenses` generated a 10,411-byte license disclosure and reported 4 configured license notices.
- Product CycloneDX SBOM generated successfully with 163 components; reported license values: Apache-2.0, BSD-2-Clause, BSD-3-Clause, BSL-1.0, ISC, MIT, MPL-2.0, Unicode, Unicode-3.0 and Zlib.
- NDK-wide filename inventory found 13 LICENSE/NOTICE/COPYRIGHT-named files and hashed them.
- SHA-256 values emitted by the build for this run:
  - Harness: `6527cedf98b126f89dd1e6b32145ee4464e52f8ac66b04cc0013b24431730db6`
  - `libmozjs-164a1.so`: `05d2c7a2ad348feedb1c0e9a3c3b2a33b8b3721bb540dee8366e1244c780a51a`
  - `libmozglue.so`: `858b0f56da45ad8399015937c484435f41db8b007fe0100f86cca72a6009b335`
  - `libc++_shared.so`: `7466ed097631a564ed6bff0b47768caa76bf03270d2047b5a65c03f497b824df`
- The harness ELF dependency table includes `libmozjs-164a1.so`, `libmozglue.so`, Android system libraries and `libc++_shared.so`.
- Workflow result: SUCCESS; no artifacts were uploaded; physical Android execution remains NOT RUN.

Important limitation found in Mozilla's command output: the product SBOM reported 163 components while explicitly leaving 469 build/test/tooling crates to the separate build-tooling SBOM. Two license values were free text ("Unicode"), not SPDX identifiers. The initial collector did not yet generate the separate build-tooling SBOM.

### Follow-up correction
The collector was extended to also generate `./mach sbom --strict --build-tooling`, report component counts and components without declared license data for both SBOMs, and summarize each ELF's NEEDED dependencies. This follow-up is committed at head `aaef738c77485317a650bf4389c144fcd2bf9a20`; workflow Run #49045664339 is queued. Do not treat the follow-up as validated until that exact run completes and its output is reviewed.

**Current conclusion:** provenance collection is operational for the first revision, but license/provenance clearance remains PARTIAL/BLOCKED. The 163-component product SBOM is not a complete build-input SBOM; build-tooling coverage and review of free-text/unlicensed components remain necessary. Detailed generated evidence is ephemeral and no redistribution route is approved.


## 10. Standalone Android diagnostic APK implementation — 2026-12-21

A separate stacked implementation branch adds a launcher-startable Android diagnostic without integrating INSEE into the production Browser application:

- Build type: `inseeDiagnostic`.
- Application ID: `com.rain.browser.insee`; production `com.rain.browser` is unchanged.
- Activity and launcher manifest exist only under `app/src/inseeDiagnostic`.
- JNI entry point invokes the corrected SpiderMonkey sequence on a worker thread: `JS_Init`, `JS_NewContext`, `JS::InitSelfHostedCode`, global/realm initialization, local JavaScript evaluation, context destruction and `JS_ShutDown`.
- The matching ARM64 `libmozjs`, `libmozglue` and NDK `libc++_shared` outputs are staged only in the ephemeral CI workspace for the diagnostic variant.
- CI is extended to compile the JNI shared library, run the INSEE variant unit-test/lint/build tasks, and verify the APK package ID, launcher and native-library entries.

The APK is built and inspected in the ephemeral runner only. No APK or native runtime binary is uploaded by this change. Existing provenance evidence retention remains non-binary. Artifact transfer, physical TECNO LK7 execution and license/provenance clearance remain separate pending gates.

**Coverage limitation:** the launcher currently runs the corrected JSAPI probe. The existing command-line harness retains the legacy negative-control probe in a separate process. The Android launcher does not yet compare the legacy sequence and does not establish that the prior SIGSEGV has been reproduced or resolved. This diagnostic APK build does not close B3 Acceptance Gate, N4 or N9.

## 11. Main-only B3 runtime validation — 2026-12-22

Exact source commit: `e5f8a2314ed30d357a2c24066eac6ff345db49df` on `main`. Workflow: [INSEE B3 Runtime Diagnostics #50948357944](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357944), job `157281330559`, SUCCESS.

- SpiderMonkey ARM64 build: PASS.
- SpiderMonkey x86_64 Emulator build: PASS.
- RAIN-owned INSEE diagnostic harness and JNI runtime compilation: PASS.
- Android 16 Emulator: primary ABI `x86_64`; ABI list also advertised `arm64-v8a`.
- Legacy negative control: SIGSEGV / exit 139 at `JS_NewGlobalObject` when `JS::InitSelfHostedCode` was omitted; log recorded a null-address fault.
- Corrected JSAPI sequence: exit 0 and `CORRECTED_SEQUENCE_PASS`; self-hosted code initialization, global/realm setup, evaluation (42), GC, interrupt callback, context destruction and shutdown all passed.

The previous empty-`INSEE_EMULATOR_ABIS` failure was removed by invoking the complete test as one checked-in Bash script. The script reads the ABI from the running Emulator, runs the two probes as separate processes and captures stage logs/exit codes/logcat.

This is Emulator x86_64 runtime evidence. It does not claim physical ARM64 runtime acceptance. N4/N9 physical cases remain OPEN / NOT RUN until B14. No diagnostic APK was packaged and no native binary was uploaded or transferred to the Owner's phone.
