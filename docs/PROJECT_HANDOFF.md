# RAIN Project Handoff and Change-Control Record

- Snapshot date: 2026-12-12
- Repository: `phukthaisongp1-collab/Rain`
- Active work branch: `feature/browser-native-feasibility`
- Browser documentation alignment branch: `docs/browser-documentation-realignment-20261212`
- Latest reconciled Browser plan commit: `99022bccc4365f951b5c57d6422ef2b2a68b118b`
- Base Browser implementation snapshot: `feature/browser-layout-renderer` at `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc`
- Purpose: preserve a GitHub-verifiable continuation point across chat interruptions.
- Authority: current repository state and explicit owner-approved decisions; this file is a status snapshot, not a substitute for test evidence. Browser status authority map: [docs/modules/browser/README.md](modules/browser/README.md).

## 1. Mandatory continuity rule

Every project change must be recorded in the affected plan and this handoff immediately after the change and before starting another independent task. Record source, tests, build/workflows, dependencies, architecture, approvals, status, blockers, branches, commits, PRs, CI runs, artifacts, failures and rollbacks.

For every change transaction:
1. Inspect branch, HEAD, diff, relevant specification and constraints.
2. Make only the authorized change.
3. Update the affected plan and this handoff immediately.
4. Record the exact commit and validation evidence, including tested SHA and test counts.
5. Re-read the updated files and verify their content and branch.
6. Only then proceed.

If documentation cannot be updated or verified, stop and report. Never infer success from chat history or a different commit.

At the start of each resumed session, read this file and the linked Browser plan/architecture/research/manifest; query current branches, commits, PRs and CI; reconcile newer GitHub evidence before doing work.

## 2. Fixed project constraints

- Application ID: `com.rain.browser`.
- RAIN owns its Browser Engine: INSEE is the JavaScript Engine; SINGTO is the Rendering Engine.
- Firefox/Mozilla is a study reference and possible source of individually reviewed components, not GeckoView, whole Gecko/libxul or Firefox product assets.
- Core remains a thin hub/contracts layer; `:app` is composition root. No Browser feature logic in Core.
- Preserve update-over-existing-app behavior and user data.
- Do not change Keystore, Signing Certificate, Application ID, updater, versioning or Release Workflow.
- Do not merge PRs, update `main`, force-push/reset branches, tag, create releases, or publish Candidate/Official APKs without explicit owner approval. Current task approval does not waive fixed release/signing constraints.
- No Core contracts/Message Bus, AIDL, Binder protocol, PFD framing, or Host/Renderer security-boundary changes in the current native feasibility work.
- No unreviewed source import or dependency addition. Preserve B3/B4/B5 prototypes and tests.
- No telemetry, analytics, browsing-data exfiltration, secrets in Core messages, or DRM bypass.
- Target ABI remains `arm64-v8a`.
- Offline retention may clean eligible content after approximately 24 hours.

## 3. Verified repository snapshot

### Branches and commits

| Item | Verified state |
|---|---|
| Native feasibility work branch | `feature/browser-native-feasibility` |
| Parent baseline | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| Browser baseline branch | `feature/browser-layout-renderer` |
| Latest app CI for baseline | Run `48768964740`, Android Build #1832, SUCCESS |
| CI-tested SHA | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| Native feasibility CI | Not yet implemented or run |
| `main` | Not changed by this work |

The Android Build result proves only its existing app build/test scope. It does not prove SpiderMonkey, WebRender/SWGL, parser source compilation or Android ARM64 runtime feasibility.

### Open PR snapshot (must re-query before acting)

- #106 `integration/core-s1-s9` → `main`, Draft/Open/Unmerged.
- #105 `feature/core-build` → `main`, Draft/Open/Unmerged.
- #104 `feature/core-s05-teardown` → `main`, Draft/Open/Unmerged.
- #103 `phase1/product-requirements-draft-20261208` → `main`, Draft/Open/Unmerged.
- #102 `phase0/initialization-audit-20261208` → `main`, Ready/Open/Unmerged.
- #99 Download repair roadmap and #96 Downloader research remain open reference PRs.
- No PR exists for `feature/browser-layout-renderer` or `feature/browser-native-feasibility` at this snapshot.
- Do not merge or alter existing PRs as part of Browser feasibility.

## 4. Browser phase status

Authoritative tracker: [BROWSER_PLAN.md](modules/BROWSER_PLAN.md).  
Architecture: [ARCHITECTURE.md](modules/browser/ARCHITECTURE.md).  
Research: [ENGINE_RESEARCH.md](modules/browser/ENGINE_RESEARCH.md).  
Source audit: [SOURCE_REUSE_MANIFEST.md](modules/browser/SOURCE_REUSE_MANIFEST.md).

| Phase | Status | Evidence boundary |
|---|---|---|
| B0 | DONE | Project direction and gates recorded |
| B1 | DONE — research/disposition only | Representative Firefox research and source-reuse disposition closed; no source import or production dependency approved. See `BROWSER_PLAN.md` §106. |
| B2 | DONE — architecture specification only | Specification closed in `ARCHITECTURE.md` §57; runtime/build gates remain separate. See `BROWSER_PLAN.md` §107. |
| B3 | DONE — prototype | Isolated Renderer bootstrap / IPC / initial parser proof only |
| B4 | DONE — prototype | Scoped CSS prototype only; not Stylo/full CSS |
| B5 | DONE — prototype | Static HTML/CSS renderer, software raster and PFD frame transport only; accepted CI is tied to code HEAD `3856245f`. Later N7 `HtmlNode.kt`/`HtmlParserTest.kt` changes have JVM and Android test-source compile evidence, but no subsequent Android 16 instrumentation/install-launch rerun. Latest-branch Android regression is NOT VERIFIED. |
| B6 | BLOCKED | Production INSEE/DOM/event-loop integration waits for N4, N6, N9 and explicit owner authorization |
| B7–B10 | TODO | Resource loading, storage/security, process/media/accessibility and broad acceptance |

Do not redo B3–B5 without evidence of a defect or owner-approved change. Their prototype status does not imply general browser capability.

### B0–B5 source audit result — 2026-12-12

Diff from accepted B5 code HEAD `3856245f` to `feature/browser-native-feasibility` contains 32 paths. The only application source/test changes after B5 acceptance are the N7 DOM-model additions in `HtmlNode.kt` and `HtmlParserTest.kt`, plus the new N6 `SingtoPfdIntegrationTest.kt` harness. The separate audit branch also hardens one malformed-CSS test in `CssEngineTest.kt` so unexpected exceptions are no longer swallowed; no production CSS code changes, and this test correction has not yet been run through CI.

The current native branch is 549 commits ahead, 0 behind `integration/core-s1-s9`, with merge base `1c8115651981df68c10b7d2bb68b36bea884c8cd` and 71 changed paths. The earlier 45-path audit in `BROWSER_PLAN.md` §69 is a historical snapshot of `feature/browser-layout-renderer`; the current complete inventory is §112. The E0 parser, B4 CSS engine, B5 layout/raster, Renderer service/process manager, frame transport/presenter and AIDL v1 contracts are unchanged in that comparison. B5 remains DONE for its accepted snapshot; full Android 16 regression of the later integrated branch is not yet evidenced.

The five out-of-phase groups listed in `BROWSER_PLAN.md` §112.3 (Core Message Bus/test, debug demo/resources, Android Build workflow allow-list, existing video-probe test and `CORE_PLAN.md`) remain outside Browser acceptance and are deliberately untouched.


## Browser status reconciliation — 2026-12-12

The Browser status tables above have been reconciled with the current Browser plan, exact CI evidence and the owner's Termux report. Older dated status statements and work-package logs below are preserved as historical checkpoints; they must not override the current tables. For Browser documentation authority, scope and immediate blockers, use [docs/modules/browser/README.md](modules/browser/README.md).

N4 failure detail: the ARM64 Termux smoke using Run #64 artifact `16585726688` terminated with SIGSEGV/exit 139 at first global/realm creation. The top native frame resolves to `MOZ_CrashSequence` in the path to `JS_NewGlobalObject`. Missing `JS::InitSelfHostedCode(cx)` is only a root-cause hypothesis pending verification against the exact pinned Mozilla source. No successful N4 runtime pass is established.

## 5. Native feasibility work packages

| ID | Work | Current status |
|---|---|---|
| N1 | Inspect Android Build workflow and design separate non-release native CI | DONE — design recorded in BROWSER_PLAN.md §75 |
| N2 | Pin Android ARM64 NDK/Rust/Cargo/C++ toolchain | DONE — exact Mozilla pins verified; RAIN Rust/Cargo pin selected |
| N3 | INSEE SpiderMonkey ARM64 build and RAIN JSAPI compile/link | DONE — feasibility/build only; Run `48902929671`, artifact `16585726688`, tested commit `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1` |
| N4 | INSEE Android runtime entry smoke and broader lifecycle tests | DOING — initial Termux smoke failed with SIGSEGV (exit 139) at `JS_NewGlobalObject`; no runtime pass. See `BROWSER_PLAN.md` §109. |
| N5 | SINGTO WebRender/SWGL ARM64 build and feature/license closure | DONE — build only; Run `48867354212`, artifact `16567210247`; no frame readback proof. |
| N6 | SINGTO Android ARM64 render/readback and existing PFD proof | TODO — no passing end-to-end result. The prepared instrumentation test expects `singto-frame.rgba` in app external files, while the smoke executable defaults to `/data/local/tmp/singto-frame.rgba`; current SINGTO workflow does not stage/run it or execute the instrumentation test. |
| N7 | HTML parser subset, notices/dependency closure, Android compile and html5lib differential tests | DONE — test-only scope; Run `48874151382`, artifact `16569467984`; 8,896 passed, 0 failed, 0 skipped. Not production integration. |
| N8 | B3/B4/B5 prototype disposition and verification matrix | DONE — documentation gate; preserve all accepted prototypes/tests. |
| N9 | Combined evidence review and gate recommendation | BLOCKED — waits for N4 and N6 results and reconciliation. |

### N1 finding

The existing `.github/workflows/android-build.yml` is the app regression workflow: JDK 17, Android platform 36/build-tools 36.0.0, Android 16 x86_64 emulator, lint/Debug APK, JVM tests, KVM, instrumentation and install/launch smoke. It has no NDK, Rust/Cargo, Mozilla source, SpiderMonkey, WebRender/SWGL or parser-source build steps.

Decision: preserve it; implement a separate read-only-permission `native-engine-feasibility.yml` only after toolchain pins and verified build recipes exist. Separate INSEE, SINGTO and parser jobs. No APK signing, package publishing, deployment, release or tag operations.

### N2 preliminary evidence

- Android NDK r30 is the stable 2026 LTS candidate: `30.0.16248370`, Linux x86_64 SHA-1 `5107f898313790e449e87eee2183d9a20602dee9`, Clang revision `r574158c`.
- NDK r31 Beta 1 is pre-release and is not selected as a stable pin.
- Rust `1.100.1` is the latest stable release found on 2026-12-11; `aarch64-linux-android` is listed as Tier 2.5 with rust-std available.
- Mozilla's pinned SpiderMonkey Android instructions require `mach bootstrap` and `--target=aarch64-linux-android`; its exact bootstrap-managed NDK/toolchain must be reconciled before finalizing N2.
- N2 remains DOING; these are candidates, not accepted final pins.

Official references:
- https://github.com/android/ndk/releases
- https://developer.android.com/ndk/downloads/revision_history
- https://blog.rust-lang.org/releases/
- https://rust-lang.github.io/rustup-components-history/aarch64-linux-android.html
- https://github.com/mozilla-firefox/firefox/blob/931381b1133c7a436c9a9c63fb8d6fd100f65b51/js/src/doc/build.md

## 6. Recent change ledger

| Change | Branch / commit | Result |
|---|---|---|
| Native feasibility branch created | `feature/browser-native-feasibility`, based on `840faa7...` | Isolated branch; no main/PR mutation |
| N1 design and preliminary N2 research recorded | `2026741ee891ecd588924b49d813beee186ebe76` | BROWSER_PLAN §75 updated |
| Correct NDK r30 Linux archive SHA-1 | `07aadf709fc5387722aeed118f14d65d7fe236d5` | Corrected checksum in BROWSER_PLAN §75 |
| README handoff link | `0d7ee7cdbf1f0ae527c8e2045eb60567c00b9532` | README points to this handoff |
| Initial handoff snapshot | `99b4055be000a4fd6e129de28869d282e053de30` | Created and verified `docs/PROJECT_HANDOFF.md` |
| N2 exact toolchain pin evidence | `2bb36e140893516e2f5f4cadd2a89c93b7a9a233` | Updated BROWSER_PLAN §76 with values inspected at pinned Mozilla revision |
| INSEE JSAPI harness source | `cff0d31d1a882a9557be30902cd7f11732702848` | Added isolated RAIN-owned JSAPI smoke source |
| INSEE ARM64 build script | `ea7ad20fe6f6935d9c0a24c022615e1ebd72440d` | Added NDK Clang/LLD link script |
| INSEE source/license manifest generator | `907e25eaf823ea134fa333a56a82f4ff97138c50` | Added CompileDB + jsrust dependency evidence generator |
| Native feasibility workflow | `ae4b75ffc4bb1e03fc1643b884728db3509c4d1e` | Added read-only Native Engine Feasibility workflow; run #2 is pending |
| N3/N5 execution tracker | `24a4ac6fe1302eef3264d5991d1b62360d66417a` | Updated BROWSER_PLAN §77 with harness, CI and preliminary SINGTO findings |
| Native CI cancellation record | `003c4a526f3eecab0319930438df046460e6a47b` | Recorded cancelled run #2 and duplicate runs #3–#6 in BROWSER_PLAN §78 |
| Native CI run #3 correction | `24ede373809bcf16329218b19304e4f0912c3973` | Corrected run #3 to CANCELLED during setup; no build evidence |
| Bootstrap invocation fix | `e7931d7dc0c100be3b88e7c5d0169416d8b81ea8` | Moved `--no-interactive` to the global mach position; serializes jobs and narrows triggers |
| JSAPI harness cleanup | `265f1d5ab69008aa67187d828b3869601963c8c2` | Added explicit JS::RealmOptions and Class header |
| Temporary CI validation PR | `8c70ea831460a1237183d0148b5109bef70a010e` | Draft PR #107 opened solely to trigger corrected pull-request workflow; do not merge |
| Bootstrap retry tracker | `e0d932568ef29e2cdb25f642b9b9fb59f4fdb446` | BROWSER_PLAN §79 records failed runs #4–#6 and corrected run #9 pending |
| HTML parser runtime source list | `d98e85be35198cf938c2b9343966dd923241a075` | Frozen 56-file runtime subset at validator/htmlparser SHA `67d4c9b2e1e149a24d7fdd561a9072cb418c6377` |
| HTML parser per-file notices | `e799b4dcb0cc220819a2c2fdd57832d1300e78a` | Recorded 52 MIT, 2 WHATWG notice, 2 BSD 3-Clause files |
| HTML parser source/corpus audit | `2277e089621373602bf1540a066a9b3fa95587e5` | Added SOURCE_REUSE_MANIFEST §14 with pinned html5lib corpus `e4463205ac3c4500e1379103daadfdcfe5e33af5` |
| N7 gate tracker | `f58247de44951efca0ae51f063952a07bd430fa8` | BROWSER_PLAN §80 records source freeze and adapter blockers |
| N3 bootstrap root fix | `67e436c67cce9c1d21aae43ac72d873e7b10adfd` | Corrected NDK/SDK/JDK paths to Mozilla `MOZBUILD_PATH` and invalidated wrong-root cache |
| N3 bootstrap root audit | `487c54084d582b3e370492fdb0f51da55857c95d` | BROWSER_PLAN §81 records run #9 failure and correction |

No CI run is expected for these documentation-only commits. The last app CI run is still the baseline run listed in Section 3.

## 7. Next authorized action

N2 pins are recorded. N3 now has a non-release native feasibility workflow and a RAIN-owned isolated JSAPI smoke harness. Workflow runs #2 (`48794586736`) and #3 (`48794906096`) were CANCELLED. Runs #4 (`48794929437`), #5 (`48794966348`) and #6 (`48795010728`) FAILED because `--no-interactive` was placed after the `bootstrap` subcommand. Run #9 (`48795696202`) FAILED before build because the NDK was extracted outside Mozilla's `MOZBUILD_PATH` (`$HOME/.mozbuild/mozboot`), leading to a second unzip and overwrite prompt. Exact NDK r30 SHA verification succeeded. Workflow now uses the correct NDK/SDK/JDK root, cleans partial extraction, and invalidates the old cache. Temporary PRs #107 and #108 were both closed without merging. Corrected direct push run #18 (`48797405905`) is IN_PROGRESS at Mozilla source checkout. Duplicate PR runs #15 (`48796712167`) and #17 (`48797353418`) were also still IN_PROGRESS at last query. The corrected DOM workflow run #4 (`48797549402`) is IN_PROGRESS at Android SDK setup; earlier run #3 (`48797443969`) failed before Gradle due the obsolete `tools` SDK package. See BROWSER_PLAN §§78–81. Fix all N3 failures, then complete N4–N8 in dependency order and N9 review. N5 has preliminary source findings only; no SINGTO build has passed. B6 must remain BLOCKED until all B1/B2 evidence and acceptance gates are complete.

## 8. Closeout template

Record each independent change:

```text
Date/time:
Task / work package:
Branch:
Parent HEAD:
Changed paths:
Owner approval:
Summary:
Commit:
CI run and tested SHA:
Tests (passed / failed / skipped):
Artifacts:
Status before -> after:
Blockers / risks:
Next action:
Handoff verification:
```


## 9. Latest continuation snapshot — 2026-12-11

- Latest verified handoff update commit: 2d0c8cc811ec848654587eaf9696a8dd6b4a8637.
- Native workflow compatibility patch commit: 48e887409770212fc011dff3c0c577813d19eb91.
- The native workflow's push/pull_request path filters now include its own workflow file, so workflow-only fixes trigger validation.
- Native run #23 (48798274779) failed during pinned Mozilla bootstrap because Mozilla's old bootstrap code invokes a removed cmdline-tools/24.0/bin/android executable. NDK r30 archive checksum verification passed. No SpiderMonkey build or JSAPI link was attempted.
- The native workflow now applies a narrow, exact-match sdkmanager compatibility patch only to the ephemeral Mozilla checkout and uploads the patch diff as evidence. The pinned Mozilla source SHA remains unchanged.
- The corrected native workflow run triggered by commit 48e887409770212fc011dff3c0c577813d19eb91 must be queried and inspected before proceeding.
- DOM run #5 (48797782972, SHA b80133af72a09309789ac39e758c8a87d56c4a41) passed its then-current DOM JVM tests and Android test-source compilation. It predates the latest html5lib differential test staging and is not N7 acceptance.
- DOM run #9 (48798519684) was in progress at parser/DOM Gradle tests. DOM run #14 (48798949082, SHA 535f3d2423274b065c605324594cca8be07d59a6) was pending. Inspect final status and artifacts.
- BROWSER_PLAN §83 records the failure, correction and gate state. N3 remains DOING; N7 remains DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

### Latest commit record

| Change | Commit | Evidence / status |
|---|---|---|
| Native bootstrap sdkmanager compatibility workflow | 48e887409770212fc011dff3c0c577813d19eb91 | CI-only exact-match patch; awaiting new workflow result |
| N3 failure/correction tracker | 2d0c8cc811ec848654587eaf9696a8dd6b4a8637 | BROWSER_PLAN §83 updated; no claim of native build pass |

**Next action:** inspect the new native run and current parser validation run. Continue N3 and N7 only from their actual failure logs/results. Do not start B6 until N1–N8 are evidenced and N9 passes.


## 10. Latest continuation snapshot — 2026-12-11

- Native run #26 (48799838195, SHA 48e887409770212fc011dff3c0c577813d19eb91) FAILED because the workflow set ANDROID_SDK_HOME to a directory different from the path where pinned Mozilla bootstrap extracts the SDK. NDK r30 checksum verification and the ephemeral sdkmanager compatibility patch both ran; sdkmanager was not found due to this split root.
- Native workflow correction commit: 3c839084a494370e7ac6ea61d7efd4df913c13fe. It removes ANDROID_SDK_HOME, uses Mozilla's default SDK root $HOME/.mozbuild/android-sdk-linux, exports JDK at $HOME/.mozbuild/jdk/jdk-25.0.5.1+2, keeps NDK at $HOME/.mozbuild/mozboot/android-ndk-r30, and expands cache paths.
- DOM run #9 (48798519684) FAILED at Android test-source compilation because the selected parser source set included optional Driver/HtmlInputStreamReader classes that reference excluded ICU/Chardet classes.
- DOM run #14 (48798949082) FAILED during corpus preparation because the pinned html5lib tree contains three encoding .dat files, not four.
- DOM run #15 (48800540373, SHA d63d3c25951762b4a4c0dd7666a2448cc08070b9) FAILED because it was triggered between sequential commits and used a source list of 50 files while the script still expected 56. This was an intermediate commit, not the final corrected source snapshot.
- Parser corrections now reduce the compile set to 50 core Java files (46 MIT, 2 WHATWG, 2 BSD notices), remove optional I/O dependencies, feed UTF-8 text directly through the upstream Tokenizer/UTF16Buffer API, and correct the pinned encoding corpus count to three. Commits: d63d3c25951762b4a4c0dd7666a2448cc08070b9, b1e248e3948200dd758f7f3036e22876804f78da, b15d3bbe5bebc7e6b06db939664ccfbde101da7e, 63f50f6f1a67e98548e72a2514983ff31f27b6a1.
- Source reuse audit commit: 43c9eb0e1a80f330a05906c342fb755b2958ee52.
- BROWSER_PLAN §§84–85 record parser and native bootstrap corrections. Latest documentation commit: 866df9c91cc2b2689cd40bfd95dddde89650f0d1.
- Native build still has no successful bootstrap, SpiderMonkey library, JSAPI embedder or Android ARM64 runtime evidence. N3 remains DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.
- N7 remains DOING. The new direct Tokenizer adapter and corrected source/corpus manifests have not yet passed the complete validation suite.

**Next action:** inspect the next native run after commit 3c839084a494370e7ac6ea61d7efd4df913c13fe and the DOM run after the final parser source/adapter fixes. Do not mark any gate DONE without its required evidence.


## 11. Latest continuation snapshot — 2026-12-11

- DOM run #18 (48800570424, tested SHA 28df54f01cdb554768f5ff1be0db1f001b5615d4) passed source preparation and Java/Kotlin test compilation but failed 2 of 161 JVM tests.
- The tree differential result was passed=43, failed=20 (report output capped at 20), skipped=40 across 56 non-scripted files. Report inspection identified a systematic extra newline introduced by the test parser's unconditional input postfix; input normalization now preserves only explicit trailing blank lines.
- The other failure was the existing Windows-1252 meta charset test, showing that the direct UTF-8-only test adapter was insufficient. Added pinned upstream Encoding.java and MetaSniffer.java to the selected source set and a RAIN test-only BOM/meta-charset byte decoder.
- Selected parser/encoding source set is now 52 Java files: 48 MIT, 2 WHATWG notices and 2 BSD-3-Clause notices. Optional ICU/Chardet integrations remain excluded.
- Added Html5libEncodingTest for tests1.dat, tests2.dat and test-yahoo-jp.dat; it has not yet run.
- New code commits: input normalization 1a314dbd260336b6f8a806bb7c88a07f0ca86a1a; encoding sources 93ec8944add816b178c15dab29c009d006d154cc; source count 5b94f95915c85f4db4bbe887d81b811de259e1f1; adapter 7ce964e88e7a2d7b1fad4a1012144abb45b0a856; encoding suite 9603680f35967de92ce04fe880d4c4cadad75856.
- Source reuse audit update: be4dc538561ac9c9480acce9a07ebbc135b2deca.
- BROWSER_PLAN §86 records the run evidence and corrections. Latest plan commit: 20ee62095467c425d58de66643a4c066cd372c76.
- Tokenizer differential tests remain unimplemented. N7 remains DOING, not passed.
- Native run #27 (48801192175, SHA 3c839084a494370e7ac6ea61d7efd4df913c13fe) was IN_PROGRESS at Mozilla source checkout. Inspect its final result; no native pass has been recorded yet.
- N3 remains DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect the latest DOM run triggered by the encoding adapter/test changes and native run #27. Fix evidence-backed failures, implement tokenizer differential coverage, and continue the remaining native gates. Do not start B6 before N9 passes.


## 12. Latest continuation snapshot — 2026-12-11

- Native run #28 (48802702230, SHA 818c34dc0f5ee467aa4ca01016fe6e9d862ad7be) passed Android NDK checksum, Mozilla Android bootstrap, SDK/JDK/NDK path checks and Rust/Cargo 1.100.1 + aarch64-linux-android target setup. It failed at SpiderMonkey configure/build because Mozilla bootstrap attempted to fetch host artifact toolchain-linux64-clang, which is not indexed for the pinned GitHub mirror SHA. No SpiderMonkey source compilation, libmozjs, JSAPI link or runtime test occurred.
- Native workflow adds Ubuntu 24.04 host Clang/LLVM 19.1.1 package pin and --enable-bootstrap=no-update, while keeping NDK r30 Clang/LLD for Android target builds. Initial workflow commit fa302589d7b9bb33fc8e385a8a5f388d4d7e9c89 used an incorrect package name; corrected commit b2415d3aafb9c75f5ee6b59a02392534ce7f8301. Run #29 (48804339804) was IN_PROGRESS and #30 (48804361308) PENDING at last query.
- DOM run #25 (48803407966, SHA 8af9b88c699c9d6db7fc1e55ca1c99f331e175a4) compiled and completed 162 JVM tests. Html5libEncodingTest passed; RainHtmlParserTest passed 5 tests; tree-construction passed 1,633, failed 20 (report capped at 20), skipped 40. Remaining mismatches were mostly comments/processing instructions because CoalescingTreeBuilder defaults wantsComments=false and the adapter ignored PI callbacks.
- Updated RainHtmlTreeBuilder to enable comments and map processing instructions to comments, commit 2fcdd99c0eb3ec21836850e874bad582a1f03c05. Awaiting new validation.
- Added Html5libTokenizerTest custom JSON/token handler harness and staged it in prepare_sources.py; commits a74485678e4030e932f4f8e939961b8775fdb832 and 681e80467278d9d17fea21caec914b4a5a9cbf3b. It has not yet passed compilation or tests.
- Latest BROWSER_PLAN update commit 8d0628da1a1f6fbc07013723f585a9fe5910736e records §§87 and current gates.
- N3 remains DOING; N7 remains DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect native runs #29/#30 and DOM run #27. Correct host compiler/toolchain acquisition and tokenizer/tree differential failures from exact logs. Do not promote B6 before N9 acceptance.


## 13. Latest continuation snapshot — 2026-12-11

- DOM run #25 (48803407966, SHA 8af9b88c699c9d6db7fc1e55ca1c99f331e175a4) compiled and ran 162 JVM tests. Html5libEncodingTest PASS; RainHtmlParserTest 5/5 PASS; tree-construction 1,633 passed, 20 failed (report capped at 20), 40 skipped.
- Tree failures were mostly comments/processing instructions. RainHtmlTreeBuilder now overrides wantsComments=true and maps PI callbacks to comments; commit 2fcdd99c0eb3ec21836850e874bad582a1f03c05. The two malformed-name mismatches still need source-level tracing: upstream parser output contains U00003C while the corpus expects literal '<'.
- Added Html5libTokenizerTest for all 14 non-scripted tokenizer files, using a local test-only JSON parser and upstream ErrorReportingTokenizer with matching XML violation policy settings. The harness is staged by prepare_sources.py. Follow-up state handling now matches upstream's carried lastStartTag behavior. Commits a74485678e4030e932f4f8e939961b8775fdb832, 681e80467278d9d17fea21caec914b4a5a9cbf3b, 5f9d9320961d7eb69a20eab1d593987317019f24.
- DOM run #27 (48803652299, SHA 681e80467278d9d17fea21caec914b4a5a9cbf3b) was in progress and predates comment/PI and tokenizer state fixes. A new DOM run was triggered by commit 5f9d9320961d7eb69a20eab1d593987317019f24; inspect its full reports.
- Native run #28 (48802702230) completed bootstrap, path validation and Rust target installation, but failed before SpiderMonkey compile because pinned GitHub mirror SHA had no Taskcluster host clang artifact. Workflow now installs pinned Ubuntu Clang 19.1.1 host tools and sets --enable-bootstrap=no-update, while Android target still uses NDK r30. The package-name correction is in b2415d3aafb9c75f5ee6b59a02392534ce7f8301.
- Native run #29 (48804339804) was IN_PROGRESS; run #30 (48804361308) was PENDING at last query. Inspect both.
- Latest BROWSER_PLAN update commit: 51a1dfa35c708185e5acd4f05128111459e7293c, including §88.
- N3 and N7 remain DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect the latest native and DOM runs. Fix the actual compiler, tokenizer, tree and encoding failures; keep all gates open until evidence is complete.


## 14. Latest continuation snapshot — 2026-12-11

- DOM run #27 (48803652299, SHA 681e80467278d9d17fea21caec914b4a5a9cbf3b) failed at Kotlin test compilation before tests ran. Kotlin rejected several tokens += listOf(...) expressions in Html5libTokenizerTest as reassignment of a val collection.
- Corrected the test token collector to use explicit tokens.add(...) calls and fixed all closing delimiters. Commits 0cfad172249ac5971073aabdf15b67cc9ca8462b and 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036.
- RainHtmlTreeBuilder comment/PI correction is commit 2fcdd99c0eb3ec21836850e874bad582a1f03c05; not yet validated.
- Latest BROWSER_PLAN update commit c57765fb20f614e04fe714e8620045aff7fad55d, including §89.
- Native run #29 (48804339804) was IN_PROGRESS at Mozilla Android bootstrap; run #30 (48804361308) was PENDING with corrected Ubuntu Clang package name. Neither has produced a native build result yet.
- The new DOM run triggered by the tokenizer test collector corrections must compile and execute tokenizer/tree/encoding tests. Do not count the earlier run #27 as tokenizer evidence.
- N3 and N7 remain DOING; N4–N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect the new DOM and native workflow runs. Continue fixing only exact failures and keep the evidence synchronized.


## 15. Latest continuation snapshot — 2026-12-11

- Added SINGTO N5 feasibility workflow and Cargo active-feature/dependency/license audit:
  - tools/native/singto-webrender/audit_features.py
  - .github/workflows/singto-native-feasibility.yml
  - Selected WebRender features: --no-default-features --features sw_compositor,static_freetype.
  - Workflow pins Mozilla SHA 931381b1133c7a436c9a9c63fb8d6fd100f65b51, NDK r30, Rust/Cargo 1.100.1, Ubuntu host Clang 19.1.1, and aarch64-linux-android.
  - It must prove SWGL active and Glean/Gecko absent, then build WebRender/SWGL rlibs and inspect AArch64 objects.
  - Commits d8f430fcc42da367151f6de480ddf1f1fdf12c2e, b506989d1ebf89883771bbeab5f90b654043f71a, 6c5406f9f8fe1485389e928b70c4a3943bd6400f, 67b64a3e9ca02dca778786115acdd14f360ddd41.
- BROWSER_PLAN §90 records the SINGTO source/feature findings and acceptance boundary. Latest plan commit 72060342ae42fb449ecdcf4f66bbda3ac6ce64ba.
- SINGTO workflow result has not yet been inspected; N5 remains DOING, not passed.
- Native INSEE run #30 (48804361308) was IN_PROGRESS at last query; run #29 failed during host compiler package availability check (the pinned package loop stopped after two packages; exact missing package not yet printed). The corrected workflow commit c544e51c3242e9cea6514ae9749f8f18e8139ad2 removes lld-19 from the host package list and adds diagnostics; its run must be inspected.
- DOM run #29 (48804847936) was IN_PROGRESS with source preparation complete and JVM tests running. It includes the tokenizer harness and encoding adapter but predates the final token collector correction commits 0cfad172249ac5971073aabdf15b67cc9ca8462b and 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036. DOM run #31 (48805039150) was pending for the corrected tokenizer source.
- Tree comments/PI fix 2fcdd99c0eb3ec21836850e874bad582a1f03c05 remains unvalidated.
- N3/N5/N7 remain DOING; N4/N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect the latest DOM, INSEE and SINGTO runs. Continue the native builds and parser differential suites from their exact logs and artifacts.


## 16. Latest continuation snapshot — 2026-12-11

- INSEE native run #30 (48804361308, tested SHA b2415d3aafb9c75f5ee6b59a02392534ce7f8301) passed pinned Mozilla checkout, NDK r30 checksum/revision, sdkmanager bootstrap compatibility, Android SDK/JDK/NDK path checks, Ubuntu host Clang 19, Rust/Cargo 1.100.1 and Android ARM64 rust-std setup. It is actively building SpiderMonkey for aarch64-linux-android. No build completion or JSAPI artifact yet.
- SINGTO run #2 (48805726424, tested SHA 67b64a3e9ca02dca778786115acdd14f360ddd41) is IN_PROGRESS at Mozilla source checkout. NDK install, Cargo feature audit and WebRender/SWGL build have not started.
- DOM run #31 (48805039150, tested SHA 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036) is IN_PROGRESS at JVM test execution after parser source and corpus preparation succeeded. This SHA includes the tokenizer token-collector correction and comment/PI preservation fix. Inspect its reports when complete.
- BROWSER_PLAN §§90–91 record SINGTO and current run states. Latest plan update commit c0141206b4b3878a69a8217cb080af1df605cc4c.
- N3, N5 and N7 remain DOING; N4/N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect exact outcomes and artifacts for native run #30, SINGTO run #2 and DOM run #31. Do not advance a gate based on an in-progress run or source-only research.


## 17. Latest continuation snapshot — 2026-12-11

- INSEE run #30 (48804361308, SHA b2415d3aafb9c75f5ee6b59a02392534ce7f8301) passed Android bootstrap, NDK r30 checksum, SDK/JDK/NDK path checks, Ubuntu host Clang 19 and Rust/Cargo 1.100.1. It failed during configure's compiler/linker capability checks because Mozilla invoked the host Clang with Android target flags and LLD could not find libgcc.
- Corrective commit 7b2bf614e2541539d23ad6cd0448af12797bc2a2 explicitly selects NDK r30 aarch64-linux-android26-clang/clang++/llvm-ar for Android target builds, keeps Ubuntu Clang 19 as HOST_CC/HOST_CXX, exports both into mozconfig, and adds an ARM64 compiler/link smoke check. A new native run is pending/queued; no SpiderMonkey compile pass yet.
- SINGTO run #2 (48805726424) completed Mozilla source checkout and is installing NDK r30. Feature audit and WebRender/SWGL build are not yet reached.
- DOM run #31 (48805039150) is still in JVM test execution after parser/corpus preparation. No final reports yet.
- Latest BROWSER_PLAN §92 commit: 99b0a77ec4dac88fcfdbbe8d24a4912d4b1884ec.
- N3, N5, N7 remain DOING; N4/N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect the new INSEE run after 7b2bf, SINGTO run #2, and DOM run #31. Do not promote any gate until the relevant build/test artifacts pass.


## 18. Latest continuation snapshot — 2026-12-11

- SINGTO run #2 (48805726424, SHA 67b64a3e9ca02dca778786115acdd14f360ddd41) failed at Cargo feature audit because the raw-string-authored workflow retained a backslash before GitHub expression markers, making MOZ_SRC resolve to a non-existent path. NDK r30, host Clang 19, Rust/Cargo 1.100.1 and Android target setup all passed; Cargo metadata/build did not run.
- SINGTO workflow path correction commit 39ea250d7b3ab700bc93a87352956cc90ad78117 removes the unintended backslashes. Run #3 (48806651724) is IN_PROGRESS at Mozilla source checkout; feature audit and WebRender/SWGL build are not yet reached.
- INSEE run #31 (48805263862) is still IN_PROGRESS on the pre-NDK-compiler selection workflow; it is expected to reproduce the known libgcc linker failure. Run #32 (48806169114) is PENDING with explicit NDK target CC/CXX and host CC/CXX separation.
- DOM run #31 (48805039150) remains IN_PROGRESS at JVM test execution after source/corpus preparation. No final tokenizer/tree/encoding report yet.
- BROWSER_PLAN §93 records the SINGTO failure and correction. Latest plan commit 8878405aae15653d8c888d19f2592e944e8ea617.
- N3/N5/N7 remain DOING; N4/N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect SINGTO run #3, INSEE run #32 and DOM run #31. Do not mark N5, N3 or N7 complete without the build/test artifacts.


## 19. Latest continuation snapshot — 2026-12-11

- INSEE run #30 confirmed host Clang cannot be used as the Android target compiler in this NDK r30 setup: LLD reported missing -lgcc. Workflow commit 7b2bf614e2541539d23ad6cd0448af12797bc2a2 now selects NDK aarch64-linux-android26-clang/clang++ for target and host Clang 19 for host. Commit 84b3b1add80956a884d3ce55de1e1d8185608639 sets cancel-in-progress=true and retains the Android ARM64 link-smoke executable as an artifact. The new run triggered by these commits must be inspected; no SpiderMonkey compile success yet.
- SINGTO run #2 failed because the workflow contained a literal backslash before GitHub expression markers, breaking MOZ_SRC. Commit 39ea250d7b3ab700bc93a87352956cc90ad78117 fixed the workflow. Run #3 (48806651724) is IN_PROGRESS at pinned Mozilla checkout; Cargo feature audit and WebRender/SWGL build remain untested.
- DOM run #31 (48805039150, SHA 263c5ed90bb6c4e4959b8e4f515fe2e313c3f036) is still in the JVM test step; source/corpus preparation succeeded. Await the final tokenizer/tree/encoding reports.
- Existing PFD transport audit is recorded in BROWSER_PLAN §95. The current RendererFrameTransport/Presenter already validates frame headers, RGBA_8888 bytes, stale generation/viewport, stream length and descriptor lifecycle; Robolectric tests cover these. N6 still requires a real SINGTO Android ARM64 readback frame through this unchanged PFD path.
- Latest BROWSER_PLAN commit 7c2ed3d8a71951ae24eb898601a3143269905f31 records §§94–95.
- N3/N5/N7 remain DOING; N4/N6/N8 TODO; N9 BLOCKED; B6 BLOCKED.

**Next action:** inspect the newest INSEE, SINGTO and DOM runs. Continue only from their exact logs and artifacts; do not change the existing PFD/AIDL contracts.



## 20. Latest continuation snapshot — 2026-12-12

### Branch and safety boundary
- Active work branch: `feature/browser-native-feasibility`; latest verified work in this handoff includes commits `fb7a97b9`, `d4fdb75d`, `c2b5b2bd`, `c40a7d7e` and `982725fe`. Check the live branch HEAD before the next write because the branch may receive concurrent commits.
- No PR was opened or merged. No changes were made to `main`, the release workflow, APK signing, keystore, signing certificate, Application ID, app version or updater. No force push/reset was performed.
- Preserve all B3/B4/B5 prototypes and tests. B6 remains blocked.

### Latest CI runs at handoff
- **INSEE / N3:** Native Engine Feasibility run `48867342576`, tested SHA `6511cdbe`, is running. Mozilla checkout, sdkmanager patch, exact NDK r30 checksum/revision and bootstrap are being exercised. The earlier run `48856423944` passed SpiderMonkey Android ARM64 compilation and manifest generation but failed while compiling the RAIN JSAPI embedder because the external C++ build omitted Mozilla's `XP_UNIX` platform define. The current `tools/native/insee-jsapi-smoke/build.sh` includes `-std=c++20` and `-DXP_UNIX=1`; this correction must be confirmed by run `48867342576`. Do not call N3 complete until the JSAPI executable links and its artifact is inspected.
- **SINGTO / N5:** SINGTO WebRender ARM64 run `48867354212`, tested SHA `e450b636`, is running. It passed Mozilla source checkout, NDK r30 installation/checksum, host Clang 19, Rust/Cargo 1.100.1, Android target installation and cross-compiler setup; the target-filtered Cargo feature/dependency audit is running. The latest workflow checks WebRender/SWGL ARM64 outputs. No N5 pass or render/readback proof exists yet.
- **HTML Parser / N7:** DOM validation run `48867488725`, tested SHA `fb7a97b9`, passed source/corpus checkout, SDK setup, the reviewed 52-file source staging and pinned html5lib corpus preparation; JVM differential tests and Android test-source compilation are running. A newer parser policy correction commit `9844fce9` has a queued follow-up run `48867537001`. The parser staging script now removes stale upstream parser package files before copying the allowlist. The notice inventory is corrected to 52 total files: 48 MIT, 2 WHATWG-notice and 2 BSD-3-Clause. The source-reuse manifest §14 has been aligned to the 52-file subset; inspect the CI reports and confirm the latest queued parser-policy change separately.
- **N8:** B3/B4/B5 KEEP / ADJUST / REPLACE disposition and preservation map is documented in `docs/modules/BROWSER_PLAN.md` §96. The current tracker marks N8 DONE as a documentation gate only; it does not authorize replacing any prototype.
- **N4/N6/N9:** not yet started/closed. N4 still needs Android ARM64 runtime evidence for INSEE thread ownership, GC/memory, JIT capability, exception handling and shutdown. N6 still needs an actual SINGTO render/readback frame through the unchanged RAIN RGBA_8888 PFD path on Android ARM64. N9 remains blocked until N3–N8 evidence is complete and reviewed.

### Exact next actions
1. Poll runs `48867342576`, `48867354212`, `48867488725` and queued run `48867537001`; inspect job logs, test XML and uploaded artifacts.
2. Fix only failures shown by those exact runs. Do not weaken assertions or infer success from a completed compile step alone.
3. After N3 JSAPI link passes, implement the Android ARM64 runtime harness for N4. Verify exact SpiderMonkey JSAPI thread/GC/JIT APIs against the pinned source before coding.
4. After N5 feature/license closure and ARM64 build pass, implement a minimal SINGTO render/readback harness for N6 using the exact pinned WebRender/SWGL APIs and unchanged PFD contract.
5. Update BROWSER_PLAN and this handoff with exact tested commit IDs, run IDs, artifact IDs and test counts. Keep B1/B2 and B6 blocked until N9 has all required evidence.


## Latest verified continuation — 2026-12-12

- Current work branch: `feature/browser-native-feasibility`; no PR opened and no merge/main/release operation performed.
- Latest Browser Plan evidence is in §97; B3/B4/B5 retain/adapt/replace matrix is in §96.
- INSEE: run #35 built Android ARM64 SpiderMonkey shared library and JS shell; external JSAPI embedder failed on missing `XP_UNIX`. The compile flag is corrected; run #41 (`48867342576`) is in progress. Runtime Thread/GC/JIT/Shutdown testing has not started.
- SINGTO: run #3 (`48806651724`) passed Cargo feature/dependency audit and completed the Android ARM64 WebRender/SWGL build; its artifact-verification step used incorrect paths. The paths are corrected; run #4 (`48867354212`) is in progress.
- HTML parser: pinned 52-file source preparation and license inventory succeeded; html5lib tokenizer and encoding tests passed, while tree construction had 1,700 pass / 20 fail / 40 skipped. The parser adapter now sets WHATWG-preserving tokenizer policies; DOM run #34 (`48867537001`) is queued to validate the fix.
- N6 remains open: existing PFD transport tests pass only on Robolectric/JVM fixtures; no actual SINGTO readback frame has crossed the unchanged PFD transport on Android ARM64.
- N8 documentation disposition is recorded, but actual source migration remains gated. N9 and B6 remain blocked.
- Fixed constraints remain unchanged: no force-push/reset, no main update, no PR merge, no Keystore/signing/App ID/version/release changes, no Core contract or AIDL/PFD protocol changes.

**Resume protocol:** first query this branch HEAD and the exact latest Native Engine, SINGTO and DOM workflow runs; inspect logs/artifacts before changing any source. Continue from Browser Plan §97 and update both the plan and this handoff after each evidence-bearing change.


## N5 acceptance update — 2026-12-12

- SINGTO WebRender/SWGL Android ARM64 feasibility is now **DONE** for the standalone build and active dependency-feature gate.
- Successful workflow run #4: `48867354212`, tested commit `e450b6364db9d2a316c6681d6acb110aec941331`; artifact `16567210247` (SHA-256 `85714a3e091a31515d6e25b10368b14d9f19bcdfd818917826b45115e49d88ed`).
- Verified outputs: AArch64 `libwebrender.rlib`, `libswgl-*.rlib`, and SWGL `libgl_cc.a`; pinned source SHA `931381b1133c7a436c9a9c63fb8d6fd100f65b51`; NDK r30; Rust/Cargo 1.100.1.
- Active dependency audit: 226 packages, SWGL present, no Gecko features, no Glean packages, no undeclared Cargo license metadata.
- N6 remains TODO: no actual Android runtime render/readback or PFD round-trip proof yet.
- Latest detailed evidence is Browser Plan §98. Continue from there; do not re-run or repeat the N5 build unless its pinned source/toolchain changes.



## 21. Continuation snapshot after native gate corrections — 2026-12-12

### Active source / latest work
- The live branch HEAD at the time of this snapshot includes the parser corrections through 205373dc and the SINGTO NDK cache correction 9d95d1cd. The BROWSER_PLAN live evidence is recorded in §97. Check the current branch commit list before writing; concurrent commits may arrive.
- No PR was opened or merged. No main, release workflow, signing, keystore, versioning, Application ID or updater changes. No force push/reset.

### Current CI runs
- **N3:** Run 48869430898, tested revision 4cb929c2, job 150284763611. sdkmanager compatibility patch, exact NDK r30, Mozilla Android bootstrap, host Clang 19 and Rust/target setup passed. SpiderMonkey Android ARM64 configure/build is running. Earlier JSAPI compile failure was due missing XP_UNIX; the current build script adds -DXP_UNIX=1. Wait for the full build and JSAPI link result.
- **N5:** Run 48870115386, tested revision 9d95d1cd, job 150283999053. NDK cache install, Clang 19, Rust/target compiler, corrected package-specific audit and WebRender/SWGL ARM64 library build passed. The RAIN-owned render/readback executable build is running. The old 226-package metadata manifest was over-inclusive; exact cargo tree inspection showed 96 active package/version entries, all with declared SPDX license metadata, SWGL present, no Glean/Gecko. The new audit script now emits the package-specific 96-package closure and must be checked in the run artifact.
- **N7:** Run 48870296791, tested revision 205373dc, job 150285497675. Pinned source/corpus preparation and 52-file staging passed; DOM/differential tests and Android test-source compilation are running. Previous run 48867537001 still had 19 tree mismatches after Tokenizer policy correction. Run 48869752254 then reduced the remaining mismatches to four selectedcontent cases after the separate TreeBuilder name policy was added. The current source implements the upstream optionElementPopped hook and selected option cloning; this current run is the first one testing that full correction.
- **N8:** DONE as documentation gate; B3/B4/B5 dispositions and preservation rules are in BROWSER_PLAN.md §96.
- **N4/N6/N9:** not passed. N4 needs Android ARM64 INSEE runtime evidence (thread ownership, GC, JIT configuration/hot loop and shutdown). N6 needs SINGTO render/readback on Android ARM64 and the resulting RGBA frame through the existing PFD transport. N9 remains blocked until all evidence is complete and B1/B2 are closed.

### Next actions
1. Poll the exact N3/N5/N7 runs above; inspect their logs, test XML and artifacts before updating any gate.
2. If N7's current tree-construction run passes, do not yet claim full script-mode coverage: the harness currently skips script-enabled/noscript cases and legacy keygen cases. Consider parameterizing RainHtmlParser with a scriptingEnabled argument and running the script-on/off corpus; keep only documented intentional exclusions.
3. If N5 smoke executable compilation passes, add an Android ARM64 emulator execution step, verify the output RGBA quadrant pattern, then pass those actual bytes through RendererFrameTransport and RendererFramePresenter in an Android instrumentation test. Do not mark N6 complete from a host-only or compile-only result.
4. After N3 JSAPI link passes, extend the INSEE harness with Thread/GC/JIT/Shutdown runtime checks and execute it on Android ARM64. Collect its shared-library dependency closure for the emulator runtime.
5. Update BROWSER_PLAN.md and this handoff with exact commit, run, job, artifact and test-count evidence. Keep B6 BLOCKED until N9.



## 22. Latest evidence after first SINGTO smoke and parser corpus runs — 2026-12-12

- **N3:** Run 48869430898, job 150284763611, remains in the SpiderMonkey Android ARM64 build. The sdkmanager compatibility patch, NDK r30 verification, Mozilla bootstrap, host Clang and Rust target setup passed. No runtime evidence yet.
- **N5 base build/audit:** Run 48870115386 completed with failure only at the RAIN smoke executable build. Its artifact 16567397006 proves WebRender 0.62.0 and SWGL compiled for aarch64-linux-android. The corrected active graph contains 96 package/version entries; SWGL is present; no Gecko/Glean packages/features; every active package has declared SPDX license metadata. The previous 226-package count was workspace metadata over-inclusion and is no longer the audit source.
- **N5 smoke failure:** The RAIN executable build reached the mozangle bindgen host build and failed because the host glibc development header bits/libc-header-start.h was missing. Commit c434a0bb adds libc6-dev and libstdc++-12-dev. Run 48871891928 is retesting. N5 is not complete until the RAIN executable builds and runs on Android ARM64.
- **N7 baseline:** Run 48870296791 succeeded for the executed non-scripted tree corpus, tokenizer, encoding, app unit tests and Android test-source compilation. Forty tree cases were skipped by the previous harness for script-enabled/noscript/keygen modes.
- **N7 expansion:** RainHtmlParser now exposes scriptingEnabled for document and fragment parsing. Html5libTreeConstructionTest now passes each case's script mode and no longer skips those cases; it reports an explicit total failure count and summary. Run 48871724574 is the latest queued full-corpus run. Run 48871665265 was superseded/cancelled by the newer formatting commit.
- **N8:** DONE as documentation gate in BROWSER_PLAN.md §96.
- **N4/N6/N9:** Still not passed. Need INSEE ARM64 runtime Thread/GC/JIT/Shutdown, SINGTO ARM64 render/readback plus existing PFD transport, then N9 evidence review and B1/B2 closure. B6 remains BLOCKED.

### Immediate continuation
1. Poll runs 48869430898 (N3), 48871891928 (N5) and 48871724574 (N7). Inspect logs/artifacts, not just job conclusion.
2. If N7 reports failures in script-enabled/noscript/keygen cases, fix the parser or adapter; do not reintroduce blanket skips.
3. If N5 smoke executable builds, add Android ARM64 emulator execution, verify the RGBA quadrant output, then feed that exact frame into an Android instrumentation test using RendererFrameTransport and RendererFramePresenter.
4. After N3 JSAPI link succeeds, add Thread/GC/JIT/Shutdown checks and run the executable on Android ARM64, including its required shared-library dependencies.
5. Update this handoff and BROWSER_PLAN with exact run/job/artifact evidence. No PR merge, main changes, signing/release changes, force push or reset.



## 23. Full parser corpus result and native artifact audit — 2026-12-12

### N7 full differential result
- Run 48872270063 completed the Gradle test task successfully. Its only failure was the post-test summary utility: summarize_results.py unpacked five regex groups into four variables.
- JUnit artifact 16568266820 contains exact results: tree construction 1,778/1,778 pass (56 files), tokenizer 7,036/7,036 pass (14 files), encoding 82/82 pass (3 files). Total 8,896 pass, zero failures, zero skipped.
- Commit 47890232 fixes the summary utility. Run 48874151382 is the verification rerun. Do not call N7 complete until this rerun also passes and its source/license/dependency audit is checked.

### N5 SINGTO bindgen issue
- Run 48871891928 still failed at mozangle bindgen after libc6-dev was installed. The error confirms bindgen used host /usr/include/stdint.h while compiling for aarch64-linux-android.
- Commit fa075554 adds target-specific BINDGEN_EXTRA_CLANG_ARGS for the NDK sysroot and Android ARM64 include directories. Run 48874276030 is testing this.
- WebRender 0.62.0 and SWGL build plus the corrected 96-package Cargo feature/license audit passed in run 48870115386. The RAIN-owned smoke executable has not yet built or run.

### N3 INSEE runtime dependency and source-license audit
- Run 48869430898 compiled and linked the JSAPI embedder, but the artifact's ELF dependencies include libmozjs-164a1.so, libmozglue.so and libc++_shared.so; the earlier artifact omitted the latter two runtime libraries.
- The build script now collects libmozglue.so and NDK libc++_shared.so and records their dynamic sections. Run 48873988533 is testing the corrected artifact.
- The earlier Rust dependency report flagged zerofrom-derive 0.1.3 because its Cargo manifest uses license-file = LICENSE. The pinned upstream manifest at unicode-org/icu4x commit 65df8a5e390a and its LICENSE identify Unicode License V3 (Unicode-3.0). The generator now reads and hashes Cargo license_file.
- The earlier compiled-source classifier missed MPL headers where “Mozilla Public” and “License, v. 2.0” span lines. The updated generator normalizes whitespace, inspects nearby third-party license files and labels generated object files separately. Inspect the next artifact for the remaining unknown-source count; do not infer legal clearance from a classifier alone.

### Active runs
- N3: 48873988533 — updated runtime libraries and license manifest.
- N5: 48874276030 — NDK sysroot for bindgen.
- N7: 48874151382 — summary-script verification after 8,896/8,896 corpus pass.

### Next actions
1. Poll these exact runs and inspect artifact manifests.
2. If N5 smoke executable builds, add a separate Android ARM64 runtime workflow to run it, verify the 64×64 RGBA quadrants, and feed the frame bytes through RendererFrameTransport/RendererFramePresenter instrumentation.
3. If N3 artifacts now include libmozjs, libmozglue and libc++_shared, add the same Android ARM64 runtime workflow for INSEE Thread/GC/JIT/Shutdown checks.
4. Keep N4/N6/N9 open until runtime evidence is uploaded. B6 remains BLOCKED. No main/release/signing changes, PR merge, force push or reset.



## 24. N7 HTML Parser gate completed — 2026-12-12

- Run 48874151382 succeeded; artifact 16569467984 contains the complete parser audit and test evidence.
- Source subset: validator/htmlparser revision 67d4c9b2e1e149a24d7fdd561a9072cb418c6377; 52 Java files; 48 MIT, 2 WHATWG, 2 BSD-3-Clause.
- Dependency audit: 136 import edges; 74 internal parser imports; 62 JDK/SAX imports; 0 unreviewed external imports; no separate Gradle runtime htmlparser dependency. Sources are staged only in test/androidTest source sets.
- Differential corpus: html5lib-tests revision e4463205ac3c4500e1379103daadfdcfe5e33af5.
  - Tree construction, scripting on/off: 1,778 pass, 0 fail, 0 skip.
  - Tokenizer: 7,036 pass, 0 fail, 0 skip.
  - Encoding: 82 pass, 0 fail, 0 skip.
  - Total: 8,896 pass, 0 fail, 0 skip across 73 corpus files.
- Android test-source compilation and JVM unit tests passed.
- The summary utility now records exact counters in outputs/htmlparser/html5lib-results.txt.
- **N7 is DONE** for the audited test-only parser subset and RAIN adapter. This does not mean production Browser parser integration or B6 is complete.

### Remaining work after N7
- N3: current run 48873988533 is verifying JSAPI runtime dependency packaging (libmozjs, libmozglue, libc++_shared) and corrected source/license classification.
- N4: Android ARM64 runtime tests for Thread/GC/JIT/Shutdown.
- N5: current SINGTO retry needs a valid GITHUB_ENV variable name; run 48874276030 failed at environment setup before bindgen/build. Commit e2baa01c removed the invalid hyphenated environment variable name; poll the resulting retry.
- N6: Android ARM64 SINGTO render/readback and PFD integration.
- N9: final cross-gate evidence review and B1/B2 closure. B6 remains BLOCKED.
