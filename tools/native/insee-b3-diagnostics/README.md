# INSEE B3 Runtime Diagnostics

This is a RAIN-owned diagnostic harness for the pinned Mozilla SpiderMonkey JSAPI. Mozilla source is checked out only into the ephemeral GitHub Actions workspace at revision 931381b1133c7a436c9a9c63fb8d6fd100f65b51; it is never committed to this repository.

## Diagnostic question

The previous feasibility harness called JS_NewGlobalObject immediately after JS_NewContext. The pinned revision's js/public/Initialization.h states that embedders must call JS::InitSelfHostedCode(cx) exactly once per runtime/context before the first JS_NewGlobalObject.

This harness compares two separate-process sequences:

- --probe=legacy-sequence: negative control that intentionally omits JS::InitSelfHostedCode, matching the prior harness sequence.
- --probe=corrected-sequence: calls JS::InitSelfHostedCode before creating the first global.

Each JSAPI operation is logged as a flushed stage marker. All context/global/realm operations occur on one dedicated owner thread; JS_Init occurs before that thread starts, and JS_ShutDown occurs after it joins.

## Build

The GitHub Actions workflow uses the pinned Mozilla revision and Android NDK r30. The SpiderMonkey build is configured with --without-intl-api so the diagnostic build does not include the unresolved SIX ISO-4217 generated data. It is a JS-engine-only build, not GeckoView or a RAIN app dependency.

Run bash tools/native/insee-b3-diagnostics/build.sh after the pinned Mozilla Android toolchain and SpiderMonkey object directory have been prepared.

## Execution and evidence boundary

The GitHub Actions workflow compiles the Android ARM64 diagnostic executable and prints its hashes and ELF metadata. It deliberately does not upload or publish the executable or native libraries because full source/license/notice closure is not accepted.

Compilation is not runtime evidence. A physical Android ARM64 execution is still required to establish whether the legacy sequence reproduces the crash and whether the corrected sequence succeeds. N4/N9 remain open until that evidence is captured and the full B3 acceptance set passes.

No Browser APIs, DOM, WebIDL, network, storage, page execution, or app integration are included.

## Physical Android probe

After a controlled ARM64 Android environment has the diagnostic binary and its matching runtime libraries, run:

    bash tools/native/insee-b3-diagnostics/run-on-android.sh

The script records ABI, API level, device model/build fingerprint, per-probe stage logs and exit codes. It starts the legacy and corrected probes as separate processes because SpiderMonkey cannot be initialized repeatedly in one process. The corrected sequence must pass; the legacy sequence result is recorded independently as PASS_NO_CRASH_REPRODUCED, SIGSEGV or FAILED_NONZERO.

The current public CI workflow intentionally does not upload the executable or shared libraries. It only builds them in the ephemeral runner and prints hashes/ELF metadata. Therefore no physical-device result is claimed by a CI build alone.


## Provenance evidence collection

After the harness is built, the diagnostic-only workflow invokes `collect-provenance.sh`. It attempts to generate the configured Mozilla license disclosure and strict CycloneDX SBOM, records the pinned source tree, inventories NDK license/notice file hashes, hashes the exact NDK libc++ runtime, and captures ELF dependency tables for the executable and matching libraries.

The collector is evidence-only. It does not upload or publish binaries, source, SBOM or license bundles. Its output remains in the ephemeral GitHub Actions runner; only a compact summary is written to the workflow step summary. A successful script commit is not evidence that the collector has run successfully. Check the workflow result for the exact commit before relying on its output.

The generated report set is not yet a retained compliance package. License/provenance clearance and artifact transfer remain blocked until the generated evidence is reviewed, complete notices are retained through an approved route, and separate Owner approval is obtained.


## Standalone Android diagnostic APK

The `inseeDiagnostic` Android build type mirrors the launcher-startable structure used by the N6 diagnostic while keeping a separate application ID:

- Application ID: `com.rain.browser.insee`.
- Launcher: `InseeDiagnosticActivity`, merged only from `app/src/inseeDiagnostic/AndroidManifest.xml`.
- Native entry point: `libinsee_runtime.so`, linked against the exact SpiderMonkey, mozglue and NDK libc++ outputs from this workflow.
- ABI: Android ARM64 (`arm64-v8a`), API 26 minimum for the native build.
- Device action: open **RAIN INSEE Diagnostic** and press **Run device test**. The corrected JSAPI probe runs on a worker thread and reports each initialization, realm, evaluation and shutdown stage.

The CI workflow compiles the JNI library, stages the matching shared libraries into the diagnostic variant, runs the variant unit-test/lint/build tasks, and verifies the APK package ID, launcher and native-library entries. The APK is built and inspected in the ephemeral runner only; it is not uploaded as an artifact while the license/provenance transfer gate remains open.

This Android launcher currently exercises the corrected JSAPI sequence. The existing command-line harness continues to provide the legacy negative-control comparison as two separate processes. The launcher does not claim that the legacy crash was reproduced, and a device PASS does not close the full B3 acceptance gate.

## Android Emulator validation

The inseeDiagnosticAndroidTest source set contains an instrumentation test that launches the isolated diagnostic Activity, runs the ARM64 JNI probe, and requires the complete corrected JSAPI lifecycle to report RESULT: PASS. The test checks JS initialization, context creation, self-hosted code initialization, global/realm creation, standard classes, script evaluation, a forced major GC verified by the GC counter, a cross-thread interrupt request delivered to the owner-thread callback, context destruction, shutdown and the final pass marker.

The INSEE workflow builds the instrumentation APK and runs :app:connectedInseeDiagnosticAndroidTest on an Android 16 Google APIs x86_64 Emulator. Before execution, the workflow verifies that the system image advertises arm64-v8a through its native bridge. This Emulator result is a separate evidence class from physical TECNO LK7 acceptance; it does not reproduce the legacy negative-control process or close N4/N9.

The workflow retains only non-binary provenance evidence. The diagnostic APK and plaintext native libraries are not uploaded.
