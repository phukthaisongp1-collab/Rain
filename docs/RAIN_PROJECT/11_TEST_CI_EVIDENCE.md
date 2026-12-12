# Test and CI Evidence Register

**Last verified:** 2026-12-12 (GitHub Actions API audit)

## Evidence rules

- Record workflow/run ID, tested commit SHA, test scope, steps and result.
- Never transfer a passing result to a different commit.
- Distinguish compile/build success from runtime success.
- Distinguish emulator/instrumentation evidence from physical-device acceptance.
- A successful CI run does not establish product parity or owner acceptance.
- Do not mark B1/B2 or B6 complete from a generic Android app build.

## Browser prototype evidence

| Phase | Run | Tested commit | Result | Exact scope |
|---|---:|---|---|---|
| B3 | [48418280171](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48418280171) | `6fe5bbd8afb402073fc04bff705dd6205eb4e877` | SUCCESS; 68/68 JVM and 26/26 Android 16 instrumentation as recorded in module plan | Isolated-service/IPC bootstrap and E0 proof of concept only |
| B4 | [48501216073](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48501216073) | Source `f2dd7304db2892c60e18d5d97132bbb7c01fbe7c`; tests `4c6281388a3d18db9b7129889adb8e5bde430c46` | SUCCESS; 56 authored CSS tests as recorded in module plan | Initial scoped RAIN CSS prototype only |
| B5 | [48702682748](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48702682748) | `3856245f434e4e08d34bbd5bf5d9f5e4cbf02517` | SUCCESS; 151/151 JVM and 32/32 Android 16 instrumentation as recorded in module plan | First static renderer and PFD frame-transport prototype only |
| Browser app build | [48768964740](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48768964740) | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` | SUCCESS | App lint/build/unit/instrumentation/install-launch workflow; not native Engine readiness |

The B3–B5 test counts above are transcribed from the Browser work plan and retained as historical, exact-commit prototype evidence. They do not certify the current branch HEAD or a production browser.

## Native feasibility evidence verified from Actions

| Gate | Run | Tested commit | Result | Verified workflow scope |
|---|---:|---|---|---|
| N3 — INSEE | [48873988533](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48873988533) | `102cc320f93f59b42b6c0884cb6f33dc767015a7` | SUCCESS | SpiderMonkey Android ARM64 build and RAIN-owned JSAPI embedder compile both passed. No Android app runtime/GC/thread lifecycle test is established by this run. |
| N5/N6 — SINGTO | [48877274815](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48877274815) | `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65` | FAILURE | WebRender/SWGL Android ARM64 build and feature-graph audit passed; RAIN-owned render/readback smoke executable step failed. N5 is partial; N6 is not passed. |
| N7 — HTML parser/DOM | [48877253909](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48877253909) | `605b310e16677219dd17cfa2862df4fbbb3cc959` | SUCCESS | DOM/parser unit-test step, Android test-source compilation and html5lib differential-counter summary steps succeeded. Exact per-suite pass counts are not visible in the Actions API metadata inspected for this refresh; confirm them from run logs/artifacts before publishing a numeric breakdown. |

### Native evidence interpretation

- N3 is a native Android ARM64 build + JSAPI embedder compile, not proof that INSEE is running correctly inside the Android app.
- N5 proves the WebRender/SWGL ARM64 build stage passed in that run, but the complete workflow failed at the RAIN-owned smoke executable.
- N6 requires a passing end-to-end render/readback/PFD proof; no such pass is established here.
- N7 is tied to commit `605b310e16677219dd17cfa2862df4fbbb3cc959`; do not transfer its result to later commits.
- N4 Android runtime validation remains unestablished in this audit.

## Current documentation hub CI

| Run | Commit | Status at audit | Scope |
|---|---|---|---|
| [48884581278](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48884581278) | `0bb191f0df7137d4af12b5247b079c167d21ba9e` | IN PROGRESS at last inspection | Android Build workflow on an intermediate documentation commit; not evidence for the final PR head after subsequent documentation commits. |
| [48884468828](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48884468828) | `134e61364f2f3cbab9708c46aa8b29f194574775` | CANCELLED | Superseded by later pushes to the documentation branch. |

## Evidence not established

- INSEE Android app runtime, GC/thread lifecycle and stability.
- SINGTO successful render/readback and PFD round trip.
- Physical-device update-over from an installed 0.1.9 build to 1.0.0.
- Controlled proof of signing-certificate continuity.
- Full standards compatibility or Firefox parity.
- N7 exact numeric suite breakdown, pending log/artifact inspection.

## Future update format

| Date | Work ID | Workflow/run | Tested commit | Passed / Failed / Skipped | Artifact | Result / scope |
|---|---|---|---|---|---|---|
| YYYY-MM-DD | N# / B# / module | ID | SHA | n / n / n | ID or URL | Exact demonstrated scope |


## B1 candidate source/build evidence — 2026-12-12

| Candidate / gate | Run | Tested commit | Artifact | Verified result | Limitation |
|---|---:|---|---:|---|---|
| INSEE / N3 | [48873988533](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48873988533) | `102cc320f93f59b42b6c0884cb6f33dc767015a7` | `16569532821` | SpiderMonkey Android ARM64 build and RAIN JSAPI embedder compile/link passed; AArch64 ELF/runtime dependency evidence preserved. | Source summary still has 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries; this is not N4 Android runtime evidence. |
| SINGTO / N5 | [48867354212](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48867354212) | `e450b6364db9d2a316c6681d6acb110aec941331` | `16567210247` | WebRender 0.62.0 and SWGL Android ARM64 build passed; active 96-package target graph contains SWGL, no Gecko/Glean, and no undeclared Cargo license metadata. | No real Android frame render/readback/PFD proof; that remains N6. |
| HTML parser / N7 | [48874151382](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48874151382) | `4789023268d0f9ad891d6afdf8957772df745341` | `16569467984` | 52 reviewed source files; 48 MIT, 2 WHATWG, 2 BSD-3-Clause; 136 import edges with zero unreviewed external imports; 8,896 passed, 0 failed, 0 skipped. | Test-only source subset and adapter differential suite; not production integration. |

### INSEE license/source audit residual

Artifact 16569532821 reports 2,764 compile-database source entries, 67 Rust dependencies, zero undeclared Cargo license expressions, one declared Cargo license-file dependency, 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW source entries. The 133 generated entries include 131 unity amalgamation translation units and two generated NSPR config headers. The 76 unknown entries group into 26 zlib, 20 imported V8 regexp, 14 GDB tests, 9 JSAPI tests, 5 generated Intl files, one public-domain Unicode utility and one WebRTC BSD thread-safety header. The exact source/generator/input mapping is still required before B1 can close.

N4 and N6 remain separate runtime gates. Build results above must not be represented as runtime success or as N9 acceptance.

## INSEE source-provenance audit rerun — 2026-12-12

| Run | Tested commit | Status at update | Scope |
|---|---|---|---|
| [48890000698](https://github.com/phukthaisongp1-collab/Rain/actions/runs/48890000698) | `cdb85bda96ee11dfb48f3bad3992939d41e86020` | IN PROGRESS | Regenerates the N3 source/license manifest with exact Unity translation-unit include expansion and per-source hashes/license evidence. |

The workflow must finish successfully and its artifact must be inspected before this rerun is accepted. Do not count the prior 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW counts as resolved merely because the generator changed. The explicit ISO 4217 source-license uncertainty remains excluded from RAIN source reuse pending rights confirmation.

### INSEE configuration and generator provenance details

The inspected N3 artifact's `mozinfo.json` records `appname=js`, `buildapp=js`, `telemetry=false`, `datareporting=false`, `healthreport=false`, `crashreporter=false` and `updater=false`. The 67-crate JS Rust closure also contains no Glean or Gecko crates. This proves the telemetry-free SpiderMonkey-only candidate build configuration at the tested source/toolchain pin; it does not prove that a future RAIN app integration is telemetry-free.

Pinned upstream metadata reviewed at Mozilla commit `931381b1133c7a436c9a9c63fb8d6fd100f65b51`:
- V8 irregexp: `f8e74b163471aba777cfe6b5e570465c8f8c238f`, BSD-3-Clause, `LICENSE.v8`.
- zlib: v1.4, Zlib license.
- ICU: 78.3 / `21d1eb0f306e1141c10931e914dfc038c06121da`, Unicode License V3.
- tzdata: 2026f / `6eac2f4d349d9f4a0825103bb41845d8e5ab7add`, Unicode License V3 package notice; TZ Database data is public domain.
- `make_unicode.py` is GPL-3.0-or-later build-time tooling; the generated Unicode 17.0.0 `Unicode.cpp` carries an explicit Public Domain dedication. The generator is not part of the RAIN runtime reuse scope.
- Currency data generated from SIX ISO 4217 List One remains excluded from source reuse until redistribution rights are established.

These are source/configuration findings, not N4 runtime, GC/thread/shutdown, or N9 acceptance evidence.



## Browser audit branch validation note — 2026-12-12

- Audit source commit: `07587b8a8586b7a6c7723d2358debeb2748cbd4c` on `audit/browser-b0-b5-20261212`.
- The audit-branch CSS malformed-input test change is documentation-recorded but **not CI-tested**. No pass/fail result is claimed for that change.
- Historical B3/B4/B5 runs remain valid only for their exact tested commits and bounded prototype scopes as listed above. They do not validate the audit branch HEAD.
- N4 Android runtime remains failed/unresolved (Termux SIGSEGV); N6 SINGTO Android render/readback/PFD remains unpassed; N9/B6 remain blocked.
