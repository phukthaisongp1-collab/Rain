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
