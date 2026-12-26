# INSEE B3 Runtime Diagnostics

> **Document status — historical-tool:** README นี้อธิบาย diagnostic harness ของ B3 ก่อน Reboot. ใช้เป็นเอกสารประกอบการตรวจสอบเครื่องมือเดิมเท่านั้น; ไม่ใช่การเลือก JavaScript Engine หรืออนุมัติการนำ binary/source เข้า production.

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


## Android 16 Emulator validation

The CI workflow builds the standalone RAIN-owned native harness for Android x86_64 using the same pinned SpiderMonkey source revision and Android NDK r30. The harness and its exact matching shared libraries are pushed only into the ephemeral GitHub Actions Android 16 Emulator, then removed during cleanup.

The emulator runner executes the legacy negative-control sequence and the corrected JSAPI sequence as two separate processes. It records the emulator ABI, both exit codes, all stage logs and logcat. The corrected sequence must exit successfully and emit \`CORRECTED_SEQUENCE_PASS\`. The legacy result is recorded independently; an emulator result that does not reproduce the historical ARM64 SIGSEGV does not prove that the physical-device root cause is closed.

No diagnostic APK is packaged, no binary or shared library is uploaded, and nothing is transferred to the Owner's phone. This CI-only emulator execution does not replace the mandatory physical Android ARM64 tests deferred to Final Integrated Acceptance. N4/N9 remain OPEN until those exact physical-device cases pass with complete evidence.
