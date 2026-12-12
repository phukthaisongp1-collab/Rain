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
