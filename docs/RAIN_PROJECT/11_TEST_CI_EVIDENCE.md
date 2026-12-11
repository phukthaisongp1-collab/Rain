# Test and CI Evidence Register

**Snapshot date:** 2026-12-12

## Evidence rules

- Record the workflow/run ID, tested commit SHA, test counts, skips, artifacts and result.
- Never transfer a passing result to a different commit.
- Distinguish build success from runtime success and prototype acceptance from production capability.
- Distinguish emulator/instrumentation evidence from physical-device acceptance.
- Do not mark B1/B2 or B6 complete from a generic Android app build.

## Browser prototype evidence recorded in project documents

| Phase | Run | Recorded result | Scope boundary |
|---|---:|---|---|
| B3 | 48418280171 | 68/68 JVM; 26/26 Android 16 instrumentation | Isolated-service/IPC bootstrap and E0 proof-of-concept only |
| B4 | 48501216073 | 56 authored CSS tests | Initial scoped RAIN CSS prototype only |
| B5 | 48702682748 | 151/151 JVM; 32/32 Android 16 instrumentation | First static renderer / PFD frame transport prototype only |
| App build | 48768964740 | SUCCESS on `840faa7...` | App-level Android Build only; does not prove native Engine readiness |

The values above are transcribed from the project handoff snapshot and must be rechecked before use as current release or gate evidence.

## Native feasibility evidence

The current conversation reports a later HTML5lib differential run of 8,896/8,896 passing, with:
- Tree construction: 1,778
- Tokenizer: 7,036
- Encoding: 82
- Skips: 0

This is owner-reported in the consolidation context. The exact workflow/run ID, tested commit, artifact and detailed test command still need to be linked here after repository verification.

## Evidence not established by this document

- INSEE Android runtime/GC/thread lifecycle validation.
- SINGTO on-device render/readback/PFD smoke test.
- Physical-device update-over from the actual 0.1.9 installation to 1.0.0.
- Actual signing-certificate continuity through controlled release verification.
- Full standards compatibility or Firefox parity.

## Update format

| Date | Work ID | Workflow/run | Tested commit | Passed / Failed / Skipped | Artifact | Result / scope |
|---|---|---|---|---|---|---|
| YYYY-MM-DD | N# / B# / module | ID | SHA | n / n / n | ID or URL | Exact demonstrated scope |
