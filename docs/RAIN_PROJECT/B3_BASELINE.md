# B3 Baseline and Provenance Audit

**Audit date:** 2026-12-13  
**Audit scope:** Static GitHub repository and Actions metadata review. No local device test was run by this audit.  
**Status:** Repository baseline recorded; physical-device inventory and native provenance closure remain OPEN.  
**Implementation branch:** `feature/browser-b3-foundation`  
**Specification parent:** `feature/browser-b3-spec` at `d1ff253aecc372e09f8260f3ce310dde0f6a9577`

## 1. Exact repository baseline

| Item | Observed value |
|---|---|
| Repository | `phukthaisongp1-collab/Rain` |
| Main base SHA | `301e944b5e739d7dcb29fb964bc2062accde0f1b` |
| Application ID / namespace | `com.rain.browser` |
| versionName / versionCode | `0.1.9` / `10` |
| Gradle wrapper | `9.6.0` |
| Android Gradle Plugin | `9.5.2` |
| compileSdk / minSdk / targetSdk | `36 / 36 / 36` |
| Kotlin/JVM toolchain | JVM 17; Gradle unit-test launcher uses Java 21 |
| Main Gradle projects | `:app` only |
| Main source inventory | 76 Java/Kotlin source files under `app/src/main/java` |
| Main native/AIDL/CMake inventory | No `.c`, `.cpp`, `.h`, `.rs`, `.aidl`, `CMakeLists.txt`, or native source directories found in the main tree |
| Native app dependency | No SpiderMonkey, WebRender or SWGL dependency configured in the main app build |

Main build configuration currently uses AndroidX Activity/WebKit, OkHttp and Media3 dependencies. The legacy Browser still uses Android WebView. The main manifest has no isolated Renderer service declaration. These are baseline observations, not authorization to preserve legacy feature implementation.

## 2. Main CI evidence

| Evidence | Exact revision | Result | Interpretation |
|---|---|---|---|
| Android Build run `49016457935` | `301e944b5e739d7dcb29fb964bc2062accde0f1b` | SUCCESS | Existing main Android lint/build/test workflow passed; this is not native engine acceptance |
| Android Build run `49017380436` | `d1ff253aecc372e09f8260f3ce310dde0f6a9577` | QUEUED at audit time | Spec branch CI had not completed |

The existing Android Build workflow uses Ubuntu 24.04, JDK 17, Android SDK 36 and an x86_64 Android 16 emulator. It does not configure an Android NDK native-engine build. The release/signing workflow is not part of B3 and was not changed.

## 3. Existing native feasibility prototype evidence

The following workflows and source files exist only on the historical `feature/browser-native-feasibility` branch, not on the audited main baseline.

### 3.1 INSEE / SpiderMonkey

- Workflow: `.github/workflows/native-engine-feasibility.yml`.
- Pinned upstream Mozilla source revision in that workflow: `931381b1133c7a436c9a9c63fb8d6fd100f65b51`.
- Build inputs declared by the workflow: Android NDK `30.0.16248370` (archive SHA-1 `5107f898313790e449e87eee2183d9a20602dee9`), Rust `1.100.1`, host Clang/LLVM `19.1.1`, Android ARM64 target and Android API 26 target for the smoke executable.
- RAIN-owned JSAPI smoke source: `tools/native/insee-jsapi-smoke/main.cpp`; build script links against the generated `libmozjs`.
- Workflow run `48873988533` SUCCESS at RAIN commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`.
- The current historical prototype branch head at audit time was `e9893fbacf0b441658ab6d28e4bdf289dc3147f6`, which is not the tested run SHA. The successful run therefore must not be attributed to the current branch head.
- The README explicitly limits successful build/link to compile feasibility; it does not prove in-app runtime, thread/GC/JIT/shutdown safety, full license closure or production integration.
- The previously accepted project status records an Android runtime SIGSEGV during Global/Realm initialization. The minimal reproducer/root-cause evidence remains a required B3 task; this audit did not rerun it.
- The workflow's own README flags generated SIX ISO-4217 data in the feasibility artifact as non-distributable test material. It must not be packaged, published or shipped.

### 3.2 SINGTO / WebRender + SWGL

- Workflow: `.github/workflows/singto-native-feasibility.yml`.
- Pinned Mozilla source revision: `931381b1133c7a436c9a9c63fb8d6fd100f65b51`.
- Build inputs declared: Android NDK `30.0.16248370`, Rust `1.100.1`, host Clang/LLVM `19.1.1`, target `aarch64-linux-android`.
- The workflow builds WebRender, SWGL and a synthetic render/readback smoke executable for Android ARM64.
- Workflow run `48867354212` SUCCESS at RAIN commit `e450b6364db9d2a316c6681d6acb110aec941331`.
- The current historical prototype branch head at audit time was `e9893fbacf0b441658ab6d28e4bdf289dc3147f6`; the successful run is an earlier commit and is not proof for that branch head.
- The observed workflow is a cross-compile/build job. It does not establish that the smoke executable ran on Android, nor Android frame readback/PFD correctness.
- License/notices and complete transitive dependency closure for a distributable RAIN integration have not been accepted.

### 3.3 Renderer/IPC prototype

The historical prototype branch contains Kotlin Renderer service/process manager, AIDL interfaces, protocol envelope, frame transport, unit tests and Android instrumentation tests. The prototype manifest declares an isolated `:renderer` service. None of these files or declarations exists on main at the audited SHA.

The prototype is a research candidate only. It must not be copied wholesale. B3 implementation must revalidate isolation, message bounds, process death/rebind, stale-generation rejection, descriptor ownership and leak behavior against the approved B3 specification.

## 4. Other historical validation

- HTML parser differential workflow run `48874151382` SUCCESS at RAIN commit `4789023268d0f9ad891d6afdf8957772df745341`.
- This is test-only parser validation; it is not proof of native engine runtime, Browser compatibility or rendering correctness.
- The historical browser branches contain broad mixed source/test/build/workflow changes and are not clean implementation baselines. No wholesale merge/cherry-pick is authorized.

## 5. Native provenance and license disposition

| Candidate | Provenance known | License/dependency closure | B3 disposition |
|---|---|---|---|
| SpiderMonkey / INSEE | Pinned Mozilla source revision is recorded in historical workflow | Full source, generated-data and transitive notice audit not accepted; generated SIX data explicitly non-distributable | RESEARCH ONLY; no app link/package |
| WebRender / SWGL / SINGTO | Pinned Mozilla source revision and Cargo feature graph workflow are recorded | Full license/notice and distributable dependency closure not accepted | RESEARCH ONLY; no app link/package |
| Renderer Kotlin/AIDL prototype | Historical branch source and test paths identified | Must be reimplemented/reviewed against current B3 contract; prototype test evidence is not inherited | REUSE NOT APPROVED; design reference only |

No native source, native binary, Gradle dependency, Maven artifact or third-party code is added by this audit. Any native integration/import requires the separate provenance, license, dependency-closure, security and ABI review plus explicit Owner approval required by B3 §17.

## 6. Mandatory gates and open evidence

| Gate | Current recorded state | B3 implication |
|---|---|---|
| N4 — INSEE Android runtime | Previously recorded FAIL/BLOCKED at Global/Realm initialization SIGSEGV | Must reproduce and diagnose; build/link PASS cannot substitute |
| N6 — SINGTO Android render/readback/PFD | NOT PASSED | Cross-compile success cannot substitute |
| N9 — combined native readiness | BLOCKED pending N4/N6 evidence | Remains mandatory at B6 |

Physical Android device model, OS build, ABI, runtime logs and exact test artifact SHA were not established by this static repository audit. They must be recorded for subsequent on-device tests. Do not infer a test device from the current chat client.

## 7. Branch, PR and protected-scope observations

- PR #110 remains an open Draft PR targeting main; its spec branch is the parent of this B3 foundation branch.
- Existing open PRs #96, #99, #102, #103, #104, #105 and #106 were left untouched.
- Main, application identity/version, signing configuration, keystore handling, updater and release workflows were not changed.
- No PR was merged, no tag/release was created, and no APK was produced.

## 8. B3-01 audit result

**Completed:** static main baseline, Gradle/app configuration, main CI result, historical native workflow inputs, exact tested-vs-current prototype SHA distinction, Renderer prototype inventory and current N4/N6/N9 evidence boundary.

**Still OPEN:** physical-device inventory and fresh device evidence; full Mozilla source/license/generated-data/transitive dependency closure; deterministic reproduction and root-cause analysis of the INSEE SIGSEGV.

**Next permitted work:** proceed with B3 implementation tasks that do not import or link unapproved native source/dependencies. INSEE/SINGTO application integration remains blocked pending the separate Owner approval and required provenance/license/security/ABI review. B6 N4/N6/N9 are not waived.
