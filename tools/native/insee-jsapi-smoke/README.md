# INSEE JSAPI ARM64 smoke harness

This directory contains an isolated build-time feasibility harness. It is not linked into the RAIN Android application and is not a production JavaScript integration.

## Required source build

Check out the exact Mozilla source revision recorded in `docs/modules/BROWSER_PLAN.md` §76. Bootstrap the Android toolchain for GeckoView/Firefox for Android with the global non-interactive flag before the command, then configure a SpiderMonkey-only object directory:

```bash
MOZ_AUTOMATION=1 ./mach --no-interactive bootstrap --application-choice="GeckoView/Firefox for Android"
```

```text
ac_add_options --enable-project=js
ac_add_options --target=aarch64-linux-android
ac_add_options --with-android-version=26
ac_add_options --enable-optimize
mk_add_options MOZ_OBJDIR=@TOPSRCDIR@/obj-rain-insee
```

Build with `./mach build` from the Mozilla source root. Do not enable GeckoView, Fenix, `libxul`, or production Browser integration for this feasibility task.

## Compile the RAIN-owned embedder

From the RAIN repository root, set:

- `MOZ_SRC`: absolute path to the pinned Mozilla source checkout.
- `MOZ_OBJDIR`: the SpiderMonkey object directory (defaults to `$MOZ_SRC/obj-rain-insee`).
- `ANDROID_NDK_HOME`: exact NDK r30 directory (defaults to `$HOME/.mozbuild/mozboot/android-ndk-r30`).
- `ARTIFACT_DIR`: output directory (defaults to `./artifacts/insee-jsapi-smoke`).

Then run:

```bash
bash tools/native/insee-jsapi-smoke/build.sh
python3 tools/native/insee-jsapi-smoke/generate_manifest.py \
  --mozilla-src "$MOZ_SRC" \
  --object-dir "$MOZ_OBJDIR" \
  --output-dir "$ARTIFACT_DIR"
```

The build script links the small C++ harness against the built `libmozjs` using the NDK ARM64 Clang/LLD toolchain. It verifies the output ELF architecture. The manifest generator records the CompileDB source inputs and reachable `jsrust` Cargo dependency metadata.

## Evidence boundary

A successful compile proves only that the selected SpiderMonkey library and this JSAPI embedder compile for Android ARM64. It does not prove on-device runtime behavior, thread/GC/JIT/shutdown safety, full source/license closure, DOM integration, or B6 readiness. Those remain separate N4/N9 acceptance gates.


## Android ARM64 device runtime smoke (N4 entry check)

After the pinned SpiderMonkey build and `build.sh` have completed, connect one authorized physical Android ARM64 device over ADB (USB debugging enabled), then run from the RAIN repository root:

```bash
bash tools/native/insee-jsapi-smoke/run_on_device.sh
```

The runner rejects multiple connected devices unless `ANDROID_SERIAL` is set, rejects non-`arm64-v8a` devices and Android API levels below 26, pushes only the feasibility executable and its three recorded runtime libraries to `/data/local/tmp/rain-insee-n4`, then executes the smoke test and writes `artifacts/insee-jsapi-smoke/android-device-runtime-result.txt` on success.

This entry check covers process initialization, context creation, realm/standard-class initialization, one JavaScript evaluation, context destruction and process-level shutdown. It is intentionally **not** the complete N4 acceptance suite: JS owner-thread enforcement, multiple document generations, Promise/microtask scheduling, GC pressure, cancellation, exception recovery, orderly shutdown under pending work and renderer process-death recovery remain unproven. Do not mark N4 DONE from this smoke result alone.

The current feasibility binary/artifact includes upstream SIX ISO-4217 generated data that B1 excluded from production reuse and redistribution. Treat it as non-distributable test material only; do not package it in RAIN, publish it or ship it to users. A production candidate requires a separately reviewed data-removal/replacement decision and a new build/license audit.


## Run the ARM64 smoke binary directly in Termux

This path does not require a computer or ADB. It executes the Android ARM64 binary in the Termux process environment on the physical phone.

1. Download the `rain-insee-arm64-feasibility` artifact from the successful **Native Engine Feasibility** GitHub Actions run. Do not use artifacts from an older run or a different commit.
2. Extract the artifact into a directory accessible to Termux, for example `~/insee-n4`. The extracted directory must contain `insee-jsapi-smoke`, one `libmozjs-*.so`, `libmozglue.so`, and `libc++_shared.so`.
3. In Termux, run:

```bash
bash run_in_termux.sh ~/insee-n4
```

If the script is stored elsewhere, use its full path. It checks that the phone reports `arm64-v8a`, checks Android API 26 or newer, verifies all runtime libraries, executes the binary with the artifact directory in `LD_LIBRARY_PATH`, and writes `android-termux-runtime-result.txt` beside the binary only after the expected success message is observed.

The Termux test is a physical-device Android/Bionic runtime smoke, but it runs as a Termux process, not inside the RAIN app sandbox or Renderer Service. It is evidence for the N4 entry-runtime subset only. Do not mark full N4 or N9 complete from this result alone.


## Latest Termux execution result — FAILED (2026-12-12)

The owner executed the ARM64 smoke using Native Engine Feasibility Run #64:

- Tested RAIN commit: `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`.
- Artifact: `16585726688`.
- Device: Android 16, `arm64-v8a`, Termux process.
- Result: `Segmentation fault`, exit code `139`; the harness log was empty.
- Logcat: `SIGSEGV / SEGV_MAPERR`, fault address `0x0`; top frames were `libmozjs-164a1.so + 0x16beba4`, `insee-jsapi-smoke + 0xe38`, and Android `libc (__libc_init+120)`.
- Address resolution maps the SpiderMonkey frame to `MOZ_CrashSequence` in `Assertions.h:266`, inlined from `JS_NewGlobalObject` in `jsapi.cpp:1878`.
- The harness source at the tested commit calls `JS_Init()`, creates a `JSContext`, then proceeds to `JS_NewGlobalObject` without a preceding `JS::InitSelfHostedCode(cx)` call.

**N4 is not passed.** The missing `JS::InitSelfHostedCode(cx)` call is a root-cause hypothesis only; verify the required initialization sequence against the exact pinned Mozilla headers/source before changing code. Do not report this artifact as a successful runtime test or repeat the same unmodified artifact as a passing test. The next attempt must use a corrected, newly built artifact and preserve its exact commit, logs and device result.

This Termux execution is outside the RAIN app sandbox and isolated Renderer Service. Even after the entry smoke is fixed, the broader N4 thread-affinity, realm/document-generation, task/microtask, GC, cancellation, exception-recovery, shutdown and process-recovery tests remain required.
