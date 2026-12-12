# RAIN Browser — Mozilla Source Reuse and Provenance Manifest

- Status: B1 research/source disposition **DONE** and B2 architecture specification **DONE** at their documented scopes. **No source import, binary redistribution or new production dependency is approved.** SIX ISO-4217 is excluded from production reuse pending written permission or a separately approved licensed replacement. N4 has an initial Termux smoke failure (SIGSEGV), N6 runtime proof remains open, and N9 combined acceptance remains blocked.
- Official source repository: https://github.com/mozilla-firefox/firefox
- Pinned source snapshot: `931381b1133c7a436c9a9c63fb8d6fd100f65b51`
- Audit date: 2026-12-11 (status reconciled 2026-12-12)
- Documentation index/status authority: `README.md`
- Owner direction: selectively evaluate official Mozilla source components as candidates; each proposed adoption requires its own technical, provenance, license, dependency, security and integration review plus explicit approval. Do not embed GeckoView, complete Gecko/libxul, Fenix, Android WebView, decompiled APK code or Firefox product assets.
- Blob SHAs below identify the exact files inspected at the pinned commit. They are not a statement that every file in a subsystem has been audited.

**Status authority (2026-12-12):** The dated audit sections below preserve point-in-time evidence and may contain historical gate statuses. The current B1/B2 state is defined by the header and §18: B1 research/disposition DONE; B2 architecture specification DONE; N4 entry smoke failed and remains open; N6 remains open; N9/B6 are blocked. For current phase status, use `BROWSER_PLAN.md` and `README.md`; do not infer current status from an older dated subsection.

## 1. Executive disposition

| RAIN subsystem | Mozilla source family | Current disposition | Reason |
|---|---|---|---|
| INSEE — JavaScript Engine | SpiderMonkey public JSAPI and runtime | **Feasibility candidate; N3 build passed, N4 runtime not passed** | Run `48902929671` built SpiderMonkey for Android ARM64 and compiled/linked the RAIN JSAPI harness. The Run #64 artifact then crashed in Termux with SIGSEGV at first global/realm creation (N4); no RAIN-app runtime, GC/thread/shutdown, JNI integration or resource-budget proof exists. The artifact includes excluded SIX ISO-4217 data and is non-distributable. |
| SINGTO — Rendering Engine | WebRender + SWGL | **Backend candidate; N5 build/feature closure passed, N6 runtime not passed** | Run `48867354212` built WebRender/SWGL for Android ARM64 and audited the active 96-package graph/license metadata. Android render initialization, real display-list readback, pixel normalization and the existing PFD round trip remain unproven. WebRender is not a layout engine. |
| HTML parser / B3 | Gecko HTML5 parser family / validator htmlparser Java source | **Keep direct production reuse deferred; N7 test-only audit passed** | The pinned 52-file test subset and adapter passed 8,896 html5lib cases (0 failed/skipped) on Run `48874151382`; this is differential test evidence only. It does not authorize production parser import or complete streaming/script-pause/DOM integration. |
| CSS / B4 | Stylo / Servo style | **Defer direct integration; retain RAIN CSS prototype** | Full Stylo crate has a substantial Rust dependency graph, generated property tables and DOM/style adapter requirements. |
| Layout / B5 | Gecko layout | **Do not cherry-pick individual files** | Frame construction/reflow code is coupled to Gecko DOM, style, frame, IPC and XUL build infrastructure. |
| Thai line breaking | Gecko intl/lwbrk + ICU4X | **Algorithm reference only** | Mozilla wrapper uses ICU4X generated C bindings and Gecko-specific types/lifecycle; not a one-file portable implementation. |
| DOM / WebIDL | dom/base + dom/bindings | **Do not reuse as isolated files** | Generated bindings and implementation are integrated into Gecko's XUL target and depend on Gecko object/lifecycle infrastructure. |
| Networking | Necko / netwerk | **Do not cherry-pick individual files** | HTTP channel and networking services depend on Gecko principals, cache, cookie, proxy, IPC, TLS and platform services. RAIN's Host broker remains the planned boundary. |

## 2. INSEE — SpiderMonkey

### Files inspected

| Source path | Blob SHA | Observed license / evidence |
|---|---|---|
| `js/src/moz.build` | `d03a55327d189fbe8d54db33ab92fbc6f7ac9cdf` | MPL-2.0. Defines the JS subsystem sources, subdirectories and generated preferences. |
| `js/public/Initialization.h` | `26578b6efd93302376c40430d01646e694880e5e` | MPL-2.0. `JS_Init` must precede other JSAPI use; initialization is process-global and cannot currently be repeated after shutdown. |
| `js/public/Context.h` | `2f2f0f202bea2ea0475ac0c8550fd89c4d95dda6` | MPL-2.0. Exactly one JSContext represents each JS/Wasm thread; first context creation must be single-threaded; context destruction must occur on its creating thread. |
| `js/src/vm/JSContext.cpp` | `3da05465510b6e0ab8cfeaa11a7827dd958b1f7f` | MPL-2.0. Implementation is deeply coupled to Mozilla runtime, GC, JIT, frontend and memory infrastructure. |
| `js/src/js-standalone.mozbuild` | `bc4d805923c4e4fbfac258fbbd664137edd93543` | MPL-2.0. Standalone build links `jsrust` and `zlib`; it is not a single C++ source file. |
| `js/src/jsglean.cpp` | `df81e3af6c204bc8786d4206ba34d28bbff0c052` | MPL-2.0. Standalone metric methods shown in this file are no-op implementations. |
| `js/src/metrics.yaml` | `003d0ad92eca7cfdc220f4eb1aade30786dfb340` | MPL-2.0. Contains JavaScript engine metric definitions. |
| `js/src/js-config.mozbuild` | `80bdd69cf78ce8c429e46bad104729c4ee2b3e85` | MPL-2.0. Configuration gates affect WASM/CTypes and platform build behavior. |

### Architecture constraints

- One isolated Renderer process per top-level tab remains the RAIN process boundary. The current RAIN implementation uses `bindIsolatedService` with a unique instance name and a single negotiated session per service instance.
- A candidate SpiderMonkey embedder should initialize SpiderMonkey once per Renderer process, create its JSContext on a dedicated JS thread, and destroy that context on the same thread. Do not move JSContext or JS objects across Binder callbacks or arbitrary worker threads.
- RAIN must own the browser event loop, task/microtask checkpoints, DOM/WebIDL bindings, Web APIs, origin/security hooks, page lifecycle and cancellation.
- `js/src/moz.build` includes `jsglean.cpp`; when `JS_STANDALONE` is set it also includes Glean build metadata and generates `JsSrcMetrics.h`. The no-op methods in `jsglean.cpp` are useful evidence but do not by themselves prove that every possible build configuration is telemetry-free. A RAIN build must explicitly exclude reporting integrations and verify the final linked symbols/runtime behavior.
- The standalone build path also brings Mozilla build-system generated headers, Rust support (`jsrust`), zlib, ICU/intl and other transitive components. The exact minimal Android aarch64 closure and license inventory are not yet complete.

**Disposition:** SpiderMonkey remains the preferred INSEE candidate, not an imported dependency. B1 still needs a reproducible minimal build graph, complete license/notice closure, telemetry-free configuration proof, security review and pinned Android toolchain. B2 still needs a JNI/FFI adapter design, thread lifecycle, GC/memory ceilings and acceptance.

## 3. SINGTO — WebRender + SWGL

### Files inspected

| Source path | Blob SHA | Observed license / evidence |
|---|---|---|
| `gfx/wr/Cargo.toml` | `9524b5f6c43ca20b565de77b22bca9eff077862a` | Cargo workspace includes examples, WebRender API, Wrench and shell members; workspace patches include a pinned `gl_generator` git revision. |
| `gfx/wr/webrender/Cargo.toml` | `00ad616c59814b254ee7e1014d7ab2bac1f1964c` | MPL-2.0, WebRender 0.62.0. Default feature is `static_freetype`; `sw_compositor` enables SWGL; `gecko` enables Glean-related features. |
| `gfx/wr/swgl/Cargo.toml` | `0455372e1fb136478e7c49d34fa0b3e8a16fac0c` | MPL-2.0. SWGL uses `cc`, `glsl-to-cxx`, `webrender_build` and `gleam`. |
| `gfx/wr/swgl/build.rs` | `650b09efb56261e92ecf058a98ce8be6474204da` | MPL-2.0. Generates shader C/C++ sources and headers from WebRender GLSL resources using a build-time C compiler and translator. |
| `gfx/wr/glsl-to-cxx/Cargo.toml` | `8161060c91dfd016badbf0ab532858cdadf1d637` | MPL-2.0; build-time dependency on the GLSL parser crate. |
| `gfx/wr/webrender_build/Cargo.toml` | `623291a47612e129448dca5c3c7f7d9b2373733e` | MPL-2.0; shared build/runtime shader helpers. |
| `gfx/wr/wr_glyph_rasterizer/Cargo.toml` | `de3ffa110ea619b62711308c3e3b2a3118d0a3f8` | MPL-2.0; default static FreeType feature and Android-target FreeType/libc dependencies. |
| `gfx/wr/webrender/src/renderer/mod.rs` | `88cecb36ee9a8ae89d6dca485c8b429255c9a310` | MPL-2.0. Renderer owns a render thread; source exposes `read_pixels_into` and `read_pixels_rgba8` for the default framebuffer. |
| `gfx/wr/swgl/src/lib.rs` | `e8fc030e0c91c74e82564352121e06501b4ab582` | MPL-2.0; SWGL crate entry point. |
| `gfx/wr/swgl/src/swgl_fns.rs` | `01936af886f2054209d4d5423346821e40487d7c` | MPL-2.0; SWGL exports GL-compatible functions backed by the software implementation. |
| `gfx/wr/webrender/src/telemetry.rs` | `26013e138e8fd8a654703126b07b01d6b0866653` | MPL-2.0. Non-`gecko` feature implementation is no-op; `gecko` feature records through Glean. |

### Architecture and build constraints

- SWGL is a software OpenGL implementation used by WebRender; its documented rasterizer is single-threaded. WebRender itself separates render-thread work from RenderBackend/scene-building/worker work.
- The `read_pixels_into` implementation reads from `ReadTarget::Default`; `read_pixels_rgba8` requests `ImageFormat::RGBA8`. The source comments describe framebuffer coordinates as Y-flipped on OpenGL. This is a possible technical bridge to RAIN's existing PFD raw-pixel frame contract, not proof that Android SWGL can currently produce the required frame.
- RAIN must validate row orientation, channel order, alpha premultiplication, stride, viewport dimensions and frame sequencing before using the existing PFD transport. The IPC/PFD contract is not changed by this proposal.
- The root Cargo workspace includes a broad set of members and patches. SWGL's shader build requires `cc`, `glsl-to-cxx`, `webrender_build` and shader resources. WebRender's default FreeType path and all transitive Cargo licenses must be included in the closure.
- The `gecko` feature must not be enabled for RAIN because it activates Glean integration. The `gleam` crate is a GL API abstraction and is distinct from Glean telemetry.
- No claim is made that the existing B5 Kotlin software rasterizer is equivalent to WebRender or that WebRender provides CSS layout.

**Disposition:** WebRender + SWGL is the preferred SINGTO backend candidate for a bounded feasibility study. It is not imported or build-approved. B1 still needs the minimal Cargo workspace/dependency/license closure and exact feature set; B2 still needs a reproducible Android arm64 build and PFD readback proof.

## 4. HTML parser — generated source and licensing

| Source path | Blob SHA | Observed license / evidence |
|---|---|---|
| `parser/html/moz.build` | `3d55641b339d63ff5b7e162e6cd433d81239ac0f` | MPL-2.0 build file; lists tokenizer, tree builder, stream parser, generated tables and Gecko support sources; final target is `xul`. |
| `parser/html/nsHtml5Tokenizer.cpp` | `572aadd7c5bd0aad97a25fcb7364344fa3320c25` | MIT; explicitly generated from `Tokenizer.java`; do not edit generated output directly. |
| `parser/html/nsHtml5TreeBuilder.cpp` | `184a4c0b1e5e0499056335163ca603700568c6d6` | MIT; explicitly generated from `TreeBuilder.java`. |
| `parser/html/javasrc/Tokenizer.java` | `2132d38a1a1581fd0f1b1c6f1b7520659e44321d` | MIT; Java source snapshot. |
| `parser/html/javasrc/TreeBuilder.java` | `b591a8c3eede02afbd33d951a48bc43202f75919` | MIT; Java source snapshot. |
| `parser/html/javasrc/Portability.java` | `0117e65cb69cc7a5288f1c0bbc194c56513e0876` | MIT; portability abstraction used by the parser source. |
| `parser/html/javasrc/README.txt` | `4555969cadfc66f100d3b1b0ae8e2e37a92521f7` | States these Java files are snapshots consumed by Mozilla's Java-to-C++ translator. |
| `parser/html/java/Makefile` | `d639e6d34acbf934ec15dadb359e64479b83522e` | MPL-2.0; fetches `validator/htmlparser` master and JavaParser 1.0.6 to generate the snapshot. |
| `parser/html/java/README.txt` | `b747eaa45f44916681498fc4befdfa4177667376` | Documents the external fetch/translation/generation steps. |

The Mozilla build recipe fetches the upstream `validator/htmlparser` repository from the mutable `master` branch rather than pinning a source commit in this recipe. The upstream repository head observed during this audit is `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`; it has **not** been proven to be the exact snapshot used to generate the pinned Mozilla files. The Java parser also references `nu.validator.htmlparser.annotation` and `common` packages that are not contained in the small `javasrc` snapshot.

The generated C++ parser is integrated with Gecko's DOM atoms, parser stream, tree operations and XUL build. Copying only `nsHtml5Tokenizer.cpp` or `TreeBuilder.java` would be incomplete and would risk losing the generator/license chain.

**Disposition:** Do not import this parser in the current B3 closeout. Keep the RAIN E0 parser as a bounded prototype. A later parser-reuse task must pin the exact upstream source and generator, include the complete Java support packages, implement a RAIN-owned tree-builder adapter and preserve MIT notices.

## 5. Stylo / CSS

| Source path | Blob SHA | Observed license / evidence |
|---|---|---|
| `servo/components/style/Cargo.toml` | `92c4d2e14830931fbcb29d8fd440b3ccd17b8e42` | MPL-2.0; Rust 2024 crate; exposes `gecko` and `servo` feature sets and a broad path/crates.io dependency graph. |
| `servo/components/style/lib.rs` | `ed444d0f504bb7de0c6c0a4bedc03e2b803fd2ef` | MPL-2.0; style-system crate entry point. |
| `servo/components/style/build.rs` | `f119e9f1bc8ecb08fa38b4dc794085da0e938511` | MPL-2.0; build script invokes Python property generation. |
| `servo/components/style/properties/build.py` | `36e151848cf748fecb07af3efa2782ada8980589` | MPL-2.0; generates property Rust source and metadata from templates/data. |

The `servo` feature still depends on the Gecko source tree's DOM Rust crate, selectors, style_traits, style_derive, to_shmem, static_prefs and related crates; the build script requires Python and Mako templates. The `gecko` feature adds Gecko-specific bindings and build generation. A minimal RAIN style engine cannot be assumed to be one independent crate.

**Disposition:** Defer direct Stylo integration for now. Preserve B4 as the initial scoped RAIN CSS prototype and map its supported properties/selectors to future standards/differential tests. Reopen only after a complete minimal crate graph, build generator, license closure and DOM adapter have been reviewed.

## 6. Gecko layout, DOM/WebIDL, networking and line breaking

| Source path | Blob SHA | Observed license / evidence |
|---|---|---|
| `layout/generic/moz.build` | `97b95d764cfdcbc79137de1823eee7acf5e85713` | MPL-2.0; exports frame, reflow, text and layout types and sets `FINAL_LIBRARY = "xul"`. |
| `dom/base/moz.build` | `c9200309e7841adfbf1211c0ee9cb753151a4e36` | MPL-2.0; broad DOM implementation/build graph; sets `FINAL_LIBRARY = "xul"`. |
| `dom/base/Document.cpp` | `1ebf520f55907afc5191cda93264671fe083a35d` | MPL-2.0; includes principal, security, style, viewport, DOM and platform infrastructure. |
| `dom/bindings/moz.build` | `fdaa9a8753edbd2d0fa538d0b5dc5cc615faedd3` | MPL-2.0; generates WebIDL bindings and sets `FINAL_LIBRARY = "xul"`. |
| `dom/webidl/Document.webidl` | `b976b26687a5e4f21e00b93cc6cfc10eb91899b8` | MPL-2.0; imports interfaces and Web APIs tied to Gecko's implementation model. |
| `netwerk/base/moz.build` | `4ad95d800e0608ae905e8edd548ab2ef37792a6e` | MPL-2.0; builds URL, stream, DNS, socket, proxy, request and network services into `xul`. |
| `netwerk/protocol/http/moz.build` | `4dddbbd7b7233c1248a0fb35557b651738eba1fd` | MPL-2.0; HTTP channels, HTTP/2, HTTP/3, auth, cache and IPC are built into `xul`. |
| `netwerk/protocol/http/nsHttpChannel.cpp` | `e93771af6e29847638be2d4a7b8e7df0f6f0678e` | MPL-2.0; directly includes cache, cookies, anti-tracking, principals, parent channels and other Gecko services. |
| `intl/lwbrk/moz.build` | `ce6c2417cf734b10396c7e2a595778b8c4e63e8e` | MPL-2.0; line-breaking code is built into `xul`. |
| `intl/lwbrk/LineBreaker.cpp` | `36dbf2b63f2fd5a15003ca487d417976ee73b740` | MPL-2.0; uses ICU4X Diplomat-generated C++ headers plus `nsTArray`, `ClearOnShutdown` and Gecko line-break types. |

**Disposition:** Do not cherry-pick individual Gecko layout, DOM, WebIDL, Necko or line-breaking files into RAIN. Their source is valuable for architecture and behavior study, but the current implementations depend on Gecko's object model, generated bindings, build system and XUL linkage. RAIN retains its Host-brokered network design and the B3–B5 prototypes until separate subsystem decisions are accepted.

## 7. Current prototype disposition

| RAIN phase | Keep now | Not yet proven / future decision |
|---|---|---|
| B3 HTML/DOM | Keep isolated-service bootstrap, IPC and E0 parser/DOM test harness as verified prototype. | E0 is not WHATWG parser parity. Do not import generated Gecko parser files without the full generator/support/license chain. |
| B4 CSS | Keep current tokenizer/parser/cascade/invalidation prototype and its passing tests. | Not Stylo or full CSS conformance. Stylo remains deferred pending build/dependency review. |
| B5 Layout/Renderer | Keep block/inline static renderer, software raster, PFD frame transport and Host presenter prototype. | Not Gecko Layout or WebRender. WebRender/SWGL is a backend candidate only; it still needs a layout/display-list producer and proven PFD readback. |

No B3–B5 code or historical CI evidence is deleted or rewritten by this manifest.

## 8. Gates still required

### B1 source-reuse gate

**Interpretation after B1 closure:** the checklist below is the gate for approving production source adoption, not a requirement to keep the research phase open after a documented reject/no-adoption decision. RAIN has not selected or approved an upstream source component for production reuse. The checklist therefore remains intentionally unchecked until a specific component is proposed for adoption and receives its own full review. B1 research/disposition closure is recorded in §17.

- [ ] Complete source manifest for every selected component, including all source and generated files.
- [ ] Pin every external source, generator, tool and build script to immutable revisions.
- [ ] Produce full direct and transitive dependency closure, including Rust crates, C/C++ libraries, generated bindings, shader tools and Python packages.
- [ ] Record per-file SPDX/license, copyright headers, NOTICE obligations and source-distribution requirements.
- [ ] Prove telemetry-free feature configuration; do not include Glean/Nimbus/Adjust/Sentry or browsing-data telemetry.
- [ ] Review unsafe/native code, process/thread ownership, untrusted input and memory/resource behavior.
- [ ] Reproducibly build selected components for Android arm64 and report native/APK size, build time, CPU and memory.

### B2 architecture specification gate

- [x] Host/isolated Renderer boundary and one-session-per-renderer lifecycle specified.
- [x] SpiderMonkey runtime, JSContext/thread, task/microtask, GC, cancellation, shutdown and JNI boundary specified.
- [x] WebRender/SWGL render-thread, display-list producer, readback normalization and unchanged PFD adapter specified.
- [x] arm64-v8a, host-brokered privileges, no-Surface PFD frames, no telemetry and unchanged IPC contract preserved.
- [x] B3/B4/B5 retain/adapt/defer decisions, compatibility profile, test strategy and performance measurement contract recorded.
- [x] Native source/toolchain pins and known reproducibility limitations recorded; no source import or new app dependency authorized.

Numeric performance budgets are intentionally not fabricated. N4/N6 target-device measurements must establish memory, CPU, frame-time and native/APK-size budgets before production B6 integration.

**Current status (2026-12-12):** B1 DONE — research and source disposition closed; B2 DONE — architecture specification only; N4 is DOING after an initial Termux smoke failed with SIGSEGV (no runtime pass); N6 render/readback/PFD remains TODO; N5 standalone build/feature closure is DONE; N9 remains BLOCKED until runtime evidence is complete; B6 remains BLOCKED. This manifest is evidence only, not authorization to import source or change app build configuration.

## 9. Supplementary pinned-source closure audit — 2026-12-11

### SpiderMonkey / INSEE — Android build and dependency findings

- Mozilla's `js/src/doc/build.md` documents SpiderMonkey on Android aarch64, including `--target=aarch64-linux-android`, Android bootstrap/NDK setup, installation of the JS shell and remote Android `mach jit-test --remote` execution.
- `python/mozboot/mozboot/android.py` pins NDK bootstrap to `r30` at the source revision. This is upstream's build toolchain baseline, not an approved RAIN NDK version.
- `js/moz.configure` defaults JIT on for `aarch64` and sets `JS_CODEGEN_ARM64`; the source tree has separate JIT and Wasm directories. This is source/build configuration evidence, not a completed RAIN ARM64 build.
- The standalone build target links `jsrust` and `zlib`. `jsrust` is a Rust static library built from local `jsrust_shared` and `mozglue-static`, plus `wast`. `jsrust_shared` brings `encoding_c`, `encoding_c_mem`, normalizer glue and optional ICU4X/bidi/collation/locale glue. `mozglue-static` has `arrayvec` and build dependencies `mozbuild`, `cc`, `rustc_version`.
- The repository root Cargo.lock is the whole Firefox workspace lock (904 package records at this pin); it is not a minimal SpiderMonkey dependency lock. A target/feature-filtered Cargo metadata result and a complete license inventory are still required.
- License notices are mixed: most inspected engine/build source is MPL-2.0, the `js/src/rust/lib.rs` file is Apache-2.0, and third-party Rust crates carry their own licenses. Do not assume one top-level license covers all files.
- `js/src/moz.build` generates preference headers and conditionally generates Glean metric metadata in standalone mode; `jsglean.cpp` has no-op standalone metric methods. RAIN still requires explicit no-telemetry feature/build/link verification.
- Official test entry points: Test262 via `mach jstests`, internal/JIT tests via `mach jit-test`, and Android remote JIT tests via `mach jit-test --remote`. None were executed in this pass.

### WebRender/SWGL / SINGTO — workspace and lock findings

- Canonical source is `gfx/wr` inside the pinned Firefox repository; the separate `gfx/wr/Cargo.lock` contains 711 package records. It is distinct from Firefox's 904-package root lock.
- `webrender` 0.62.0 has `static_freetype` as its default feature and `sw_compositor` to activate SWGL. The `gecko` feature activates Glean-related integration and is excluded from the RAIN candidate profile.
- SWGL's build closure includes `cc`, `glsl-to-cxx`, `webrender_build`, GL shader resources and C/C++ shader preprocessing. WebRender's build script also runs shader optimization; Android chooses GLES shader variants.
- Android-target glyph rasterizer dependencies include FreeType. The exact target-selected feature closure and packaging/link strategy remain unproven.
- The 711-package lock includes optional, dev and multi-platform entries. Do not report it as the active Android dependency count. Need `cargo metadata --filter-platform aarch64-linux-android` with the exact RAIN feature set, then license scanning of the resolved graph and source/vendored C/C++/shader resources.
- Source-level Android EGL/SWGL integration and default framebuffer RGBA8 readback exist, but no RAIN Android readback-to-PFD proof exists.

### HTML parser — pinned upstream source and licenses

- Upstream `validator/htmlparser` is pinned to `67d4c9b2e1e149a24d7fdd561a9072cb418c6377` (244 tree entries, 193 blobs, 151 Java sources).
- Source family counts: 20 annotation, 11 common, 21 impl, 17 C++ translator and 3 generator Java files. Mozilla's checked-in Java snapshot has only 8 files; all 8 match the pinned upstream files by Git blob SHA.
- Firefox's current Makefile fetches the HTML parser from mutable `master`, so RAIN must use the immutable commit pin rather than repeat that recipe.
- Main parser source: MIT-style; named-character data: separate WHATWG specification notice; rewindable input stream: 3-clause BSD-style; translator: MPL-1.1/GPL-2.0/LGPL-2.1 tri-license; JavaParser 1.0.6: LGPL-3.0-or-later (build-time only). Individual file headers and generated output notices still need a complete scan.
- Upstream HTML5lib test submodule pin: `e4463205ac3c4500e1379103daadfdcfe5e33af5`. Test-data license and full corpus handling remain open.
- Direct Java reuse is a candidate path that may avoid the Gecko C++ translator, but the complete compile/runtime support closure, Android compilation, RAIN DOM adapter and streaming/parser-pause behavior have not yet been proven.

### Gate status

These source passes materially improve source pinning and identify exact build/test/license work, but they do not complete the B1 acceptance gate. Outstanding: feature-filtered native/Cargo dependency closure and per-file license inventory for SpiderMonkey/WebRender; full 151-file/parser test-data license scan and Android compile/differential test for the HTML parser; measured RAIN Android build/readback evidence; and B2's accepted runtime/adapter/resource-budget architecture. B1/B2 remain DOING; B6 remains BLOCKED.


## 10. Candidate build-graph and parser source-family closure — 2026-12-11

This section extends §9 with the additional source/build files inspected in ENGINE_RESEARCH.md §45. It does not approve import or native build changes.

### SpiderMonkey / INSEE — generated build graph

- Additional source inspected: `js/src/moz.build`, `js/src/js-standalone.mozbuild`, `js/moz.configure`, `js/src/js-config.mozbuild`, `js/src/jit/moz.build`, `js/src/wasm/moz.build`, `js/src/frontend/moz.build`, `js/src/gc/moz.build`, `js/src/vm/moz.build`, `js/src/irregexp/moz.build`, `js/src/builtin/normalizer_glue/Cargo.toml`, `js/src/irregexp/properties_glue/Cargo.toml`, and `js/src/shell/moz.build`.
- The JS library is built by Mozilla's generated build graph. It includes generated frontend/reserved-word, GC, JIT, Wasm, preferences, Intl/normalizer and other source inputs. The exact generators and data sources are part of the reproducible build closure.
- The standalone shell is not the production JSAPI artifact: it adds shell sources, optional editline, test/fuzz support, `jsrust` and zlib. RAIN needs a separate embedding harness linked against the actual JS library.
- aarch64 enables ARM64 JIT code generation. JIT, Wasm, CTypes/libffi and Intl are independently configured. RAIN must explicitly preserve the intended web-platform capability profile; features must not be disabled merely to simplify a feasibility build.
- Normalizer and optional Intl glue introduce ICU4X compiled data, `write16`, `smallvec`, `encoding_rs` and additional ICU4X property/locale crates.
- **Not verified:** no configured Mozilla Android build, target-filtered Cargo metadata, link map, exported-symbol audit, telemetry-free runtime proof or RAIN Android harness build has been run.

### WebRender/SWGL / SINGTO — Android-specific dependency risks

- Additional source inspected: `gfx/wr/webrender/Cargo.toml`, `gfx/wr/swgl/Cargo.toml`, `gfx/wr/wr_glyph_rasterizer/Cargo.toml`, `gfx/wr/webrender/build.rs`, `gfx/wr/swgl/build.rs`, `gfx/wr/README.md` and `gfx/wr/swgl/README.md`.
- The default WebRender `static_freetype` feature activates the FreeType sys binding. The glyph rasterizer has an Android-target FreeType dependency; its build, link and packaging strategy must be proven.
- The SWGL build requires `cc`, `glsl-to-cxx`, `webrender_build`, shader resources and generated C/C++ code. WebRender shader build invokes `glslopt` and selects GLES shader variants for Android.
- SWGL is single-threaded. WebRender's render thread owns GL calls; all scene/backend and pixel readback work must respect that thread model.
- The 711-record WebRender lockfile is not the active Android runtime closure. Exact target/feature Cargo metadata and license scanning are still required.
- **Not verified:** no Android aarch64 build, SWGL runtime initialization, final framebuffer pixel test or PFD transfer proof has been executed.

### HTML parser — complete upstream tree inventory

- The pinned upstream tree contains 244 entries, 193 blobs and 151 Java source files. The html5lib test corpus is a separate submodule pinned to `e4463205ac3c4500e1379103daadfdcfe5e33af5`.
- The 151 Java files span runtime parser classes, optional SAX/DOM/XOM adapters, GWT/viewer, test code, C++ translator and generator. They must not be treated as one runtime dependency closure.
- The main parser `LICENSE.txt` explicitly excludes the rewindable input stream, named-character data and Live DOM viewer. Individual Java source files retain copyright/license notices; the translator has its own MPL-1.1/GPL-2.0/LGPL-2.1 tri-license.
- Direct Java source reuse could avoid the translator/JavaParser build dependency, but it still requires a minimal runtime class set, complete per-file notice inventory, RAIN tree-builder adapter and encoding/stream/script-pause integration.
- **Not verified:** no Android compile, HTML5lib tokenizer/tree-construction differential run or full per-file license scan has been executed.

### Current gate state

B1 remains DOING. The source/build graph is better mapped, but the hard closure is not complete because the configured native build, target-filtered dependency graph, exhaustive notices and Android runtime tests have not been produced. B2 remains DOING: `ARCHITECTURE.md` §56 is a coherent proposal, not a closed/accepted implementation plan. B6 remains BLOCKED.


## 11. RAIN B3/B4/B5 prototype disposition matrix — 2026-12-11

This matrix is grounded in the current branch source paths and the pinned Mozilla source audit. It preserves all accepted prototype code and does not authorize source import.

| RAIN area | Current source path | What the code currently proves | Mozilla source relationship | Disposition now | Required evidence before change |
|---|---|---|---|---|---|
| B3 DOM model | `app/src/main/java/com/rain/browser/browser/engine/html/HtmlNode.kt` | Small mutable DOM model with parent/child invariants; source explicitly says it is not a complete WHATWG DOM. | Gecko DOM/WebIDL is integrated with XUL and generated bindings; not an isolated source candidate. | **RETAIN** as RAIN-owned DOM bootstrap; evolve only under a separately scoped DOM/WebIDL spec. | DOM invariants, mutation/fragment/adoption semantics, parser adapter and WebIDL compatibility tests. |
| B3 tokenizer/parser | `.../html/HtmlTokenizer.kt`, `.../html/HtmlParser.kt` | Bounded Kotlin parser with explicit byte/token/node/depth/attribute limits and a simplified tree builder. | Pinned validator HTML parser Java source is the leading direct reuse candidate; Mozilla generated C++ parser depends on Gecko integration. | **RETAIN temporarily; PREPARE ADAPT/REPLACE evaluation** with direct Java parser. | Runtime source subset, per-file notices, Android compile, RAIN TreeBuilder adapter, encoding/stream/script-pause behavior and html5lib differential tests. |
| B4 CSS tokenizer/parser/cascade | `app/src/main/java/com/rain/browser/browser/engine/css/CssEngine.kt` | A large bounded CSS syntax/selector/parser/style implementation with scoped support, not complete CSS. | Stylo is a substantial Servo Rust crate with generated properties, DOM contracts and threading/shared-memory dependencies. | **RETAIN** as current prototype and regression baseline; Stylo remains DEFERRED. | Complete Stylo dependency/generator/license closure, RAIN DOM adapter, feature mapping and CSS/WPT differential results before considering integration. |
| B5 layout | `app/src/main/java/com/rain/browser/browser/engine/layout/LayoutEngine.kt` | Bounded block/inline layout, Android Paint metrics/drawing and grapheme fallback; no full CSS formatting contexts or Gecko text pipeline. | Gecko frame construction/reflow is coupled to Gecko DOM/style/frame infrastructure; individual files are not portable. WebRender does not provide layout. | **RETAIN** as first static-layout prototype and fallback/regression baseline; do not cherry-pick Gecko layout. | A separately approved layout architecture and standards/golden coverage; complete font/shaping/line-break integration plan. |
| B5 software raster | `SoftwareRasterizer` nested in `LayoutEngine.kt` | Software Bitmap output for the accepted bounded display commands. | WebRender + SWGL is the preferred SINGTO backend candidate; it requires a RAIN display-list adapter and native build. | **RETAIN until SINGTO PFD proof; candidate REPLACE backend only** after proof. | Android arm64 build, real display-list rendering, thread ownership, RGBA/alpha/stride/orientation tests, bounded readback and PFD round-trip. |
| B5 frame transport | `app/src/main/java/com/rain/browser/browser/engine/renderer/RendererFrameTransport.kt` | Bounded RGBA_8888 frame transfer through PFD with generation/sequence/viewport validation and cancellation. | WebRender readback must adapt to this existing transport; no direct Surface path is approved. | **RETAIN unchanged**. | Regression tests must remain green after any future renderer backend integration. |
| B5 process/Host presenter | `RendererProcessManager.kt`, `RendererService.kt`, `RendererFramePresenter.kt` | Isolated Renderer service lifecycle, Host-owned descriptor handling and frame presentation. | Gecko process manager is architectural reference only; no Gecko process source is to be copied. | **RETAIN unchanged** as RAIN-owned process and Host boundary. | Any future native runtime must run inside this boundary and pass process-death, cancellation and resource-limit tests. |

### Matrix rules

1. A prototype marked RETAIN is not promoted to a final standards-complete subsystem; it remains a working baseline.
2. ADAPT/REPLACE is a future decision only after the exact source subset, immutable source pin, per-file license notices, transitive dependencies and generated inputs are accepted.
3. Do not remove a prototype until its replacement passes the same regression tests plus the relevant standards/differential tests.
4. WebRender/SWGL may replace the raster/backend role only. It does not replace HTML parsing, DOM, CSS cascade or layout.
5. The HTML parser Java source may replace/adapt the parser algorithm, but RAIN retains ownership of DOM nodes, document lifecycle and the DOM adapter.
6. No current matrix row authorizes NDK/Rust/Cargo/JNI/FFI configuration, source import, IPC/AIDL/PFD change, Core contract change or workflow change.

**Disposition result:** all B3–B5 prototypes are preserved. B3 parser is the first direct-source feasibility target; B4 Stylo and Gecko layout remain deferred; B5 raster may later be replaced by SINGTO only after Android PFD proof; existing PFD transport and Host/isolated process boundaries remain unchanged.


## 12. HTML parser core-source per-file header scan — 2026-12-11

At upstream commit `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`, the following 56 Java files were individually fetched and their leading copyright/license headers inspected. This is a file-header inventory for the likely parser core/support family, not legal clearance for all 151 Java files or the full repository.

| Source family | Files scanned | Header result |
|---|---:|---|
| `src/nu/validator/htmlparser/annotation/` | 19 | MIT-style permission/copyright headers |
| `src/nu/validator/htmlparser/common/` | 10 | MIT-style permission/copyright headers |
| `src/nu/validator/htmlparser/impl/` | 19 | 17 MIT-style; 2 named-character files carry the separate WHATWG specification-derived notice |
| `src/nu/validator/htmlparser/io/` | 6 | MIT-style permission/copyright headers |
| `src/nu/validator/htmlparser/rewindable/` | 2 | 3-clause BSD-style headers |
| **Total** | **56** | **52 MIT-style, 2 WHATWG/spec-notice, 2 BSD-style** |

Important implementation/license handling:

- Preserve the MIT notice on every copied parser/support source file and the separate WHATWG-derived notice for `NamedCharacters.java` and `NamedCharactersAccel.java`.
- Preserve the 3-clause BSD notice for `Rewindable.java` and `RewindableInputStream.java`; do not describe the whole 56-file candidate set as MIT-only.
- The Java annotation package includes translator-oriented annotations. The final runtime subset may omit annotations not referenced by the direct Java build, but removal must be proven by compiler/import closure rather than assumption.
- This scan does not cover the 20 translator Java files, 3 generator Java files, optional DOM/SAX/XOM/GWT adapters, test Java sources, SAX compatibility sources under `super/`, generated C++ output or html5lib test corpus. Those remain separate inventories.
- This scan is source-header evidence only. It is not legal advice or a determination that all notice, attribution, distribution and source-offer obligations are satisfied.

**Gate update:** The likely parser core/support family now has a per-file header scan. The overall HTML parser license gate remains open until the exact runtime source subset is compiler-verified, every included/excluded file and generator is recorded, and all optional adapters/build/test data are separately dispositioned.


## 13. Adjacent Firefox platform subsystem survey — 2026-12-11

The source/build survey in `ENGINE_RESEARCH.md` §47 reviewed top-level build manifests for media, image, accessibility, graphics/font, Canvas/WebGL, WebGPU, workers/service workers, storage/IndexedDB/Cache API and DOM security.

| Family | Source/build observation | Reuse disposition |
|---|---|---|
| Media / WebRTC | `dom/media` includes HLS, WebRTC, platform audio/video and links to `xul`. | Reference only; RAIN Player/Downloader remain separate modules. |
| Image | `image` builds decoders/encoders/remote decode and optional Rust JPEG XL into `xul`. | Review individual decoder only if a specific format requires it; no bundle reuse. |
| Accessibility | `accessible` selects Android/platform backends and depends on DOM/layout. | Required future capability; no isolated source candidate selected. |
| Font/text/2D | `gfx/thebes` and `gfx/2d` build into `xul`, with FreeType/Skia and architecture-specific SIMD. | HarfBuzz/ICU4X remain separate candidates; Gecko text-run/2D files are not cherry-picked. |
| Canvas/WebGL | `dom/canvas` includes ANGLE shader translation and IPC. | Deferred; no isolated Gecko import. |
| WebGPU | `dom/webgpu` builds API/GPU IPC implementation into `xul`. | Future capability; no current source candidate. |
| Workers/service workers | Worker and service-worker build trees include loader/remote actors/IPDL and link into `xul`. | RAIN must own worker lifecycle around INSEE/event loops; no Gecko file cherry-pick. |
| Storage/IndexedDB/Cache | Storage trees use XPIDL/IPDL actors and profile/origin services in `xul`. | Preserve Host storage broker; define RAIN APIs separately. |
| DOM security | CSP, Permissions Policy, Sanitizer and Trusted Types build into Gecko's DOM/security tree. | Reference for standards/security behavior; RAIN must enforce policies in its own lifecycle. |

These source directories are not standalone libraries merely because their build manifests are visible. This pass reviewed build ownership, not every implementation, test, license or platform backend. They remain reference-only/deferred and are not approved for source reuse.

B1 remains DOING; candidate-specific build/license closure and Android runtime evidence are still open.


## 14. HTML parser runtime source freeze and differential corpus — 2026-12-11

### 14.1 Frozen runtime source subset

- Upstream: `validator/htmlparser`
- Immutable source commit: `67d4c9b2e1e149a24d7fdd561a9072cb418c6377`
- Frozen test-only Java source set: exactly 52 files under `src/nu/validator/htmlparser/{annotation,common,impl,io,rewindable}`; the authoritative list is `tools/native/htmlparser/source-files.txt`.
- Exact path list: `tools/native/htmlparser/source-files.txt`.
- The 52-file subset contains tokenizer/tree-construction logic, common contracts, rewindable utilities, the upstream encoding-label table and the upstream meta-charset prescanner. From the six upstream `io/` files, only `Encoding.java` and `MetaSniffer.java` are included. `BomSniffer.java`, `Confidence.java`, `Driver.java` and `HtmlInputStreamReader.java` are excluded; the optional `extra/` integrations (`ChardetSniffer`, `IcuDetectorSniffer`, `NormalizationChecker`) are also excluded. RAIN's test-only byte adapter applies the upstream encoding metadata and BOM rules before feeding decoded UTF-16 text to the upstream Tokenizer.
- Optional SAX, DOM, XOM, JAXP adapters, GWT UI, translator/generator sources and upstream test harness implementation are excluded from the runtime subset. The RAIN adapter will use the parser's `CoalescingTreeBuilder`/ `TreeBuilder` contract directly.
- Static dependency review for the selected subset: Java/Android platform APIs only (`java.io`, `java.net`, `java.nio.charset`, `java.util`, `org.xml.sax` and `org.xml.sax.ext`); no Maven runtime library is selected. The upstream POM's optional ICU4J, XOM, jchardet and test-only jsontools dependencies are excluded. Compiler and differential evidence is still required before treating this as a closed dependency audit.
- The source staging script removes stale `nu/validator/htmlparser` trees from both test source sets before copying the 52-file allowlist, preventing optional classes from older inventories from leaking into the Android test compilation. Android platform compile and adapter tests remain required; this static inventory is not a compile result.

### 14.2 Per-file notice disposition

The 52 selected Java headers were inspected:
- 48 files: MIT license. Retain the upstream `LICENSE.txt` and each complete source header.
- `impl/NamedCharacters.java` and `impl/NamedCharactersAccel.java`: WHATWG entity-table permission notice. Retain both complete notices verbatim; do not relabel as MIT.
- `rewindable/Rewindable.java` and `rewindable/RewindableInputStream.java`: Thai Open Source Software Center Ltd BSD 3-Clause notice. Retain both complete headers and disclaimers.

The exact notice inventory is `tools/native/htmlparser/NOTICE.md`. No parser source has yet been copied into production source sets.

### 14.3 Pinned html5lib differential corpus

- Upstream: `html5lib/html5lib-tests`
- Immutable test corpus commit: `e4463205ac3c4500e1379103daadfdcfe5e33af5`
- Corpus license: MIT; preserve its root `LICENSE`.
- Pinned tree contains 59 tree-construction `.dat` files (3 are under `scripted/`), 14 tokenizer `.test` files and 4 encoding `.dat` files.
- Initial differential scope follows the upstream parser harness's non-scripted policy: 56 non-scripted tree-construction files, 14 tokenizer files and 3 encoding files. Scripted tree tests remain separately gated until a deterministic script-pause/resume harness is implemented.
- RAIN will author a tree adapter and differential harness; do not use the upstream SAX tree adapter as evidence of RAIN DOM correctness.

### 14.4 Remaining acceptance work

- Compile the frozen 52-file parser/encoding subset against the pinned Android SDK API; verify the source manifest contains exactly 48 MIT, 2 WHATWG-notice and 2 BSD-3-Clause files.
- Implement and test a RAIN tree-builder adapter, including namespace-aware elements/attributes, foster parenting, document/fragment contexts and template handling.
- Run the pinned tokenizer, encoding and tree-construction differential suites; report pass/fail/skip counts and every excluded test. Encoding tests use the upstream Encoding/MetaSniffer source and RAIN byte adapter; optional ICU/Chardet auto-detection remains excluded and must be explicitly recorded as unsupported or separately reviewed.
- Keep the existing Kotlin tokenizer/parser and B3 tests as regression baselines until the new parser passes and a separate integration decision is recorded.


## 15. Candidate feasibility evidence reconciliation — 2026-12-12

| Candidate | Exact run / commit | Verified result | Source-reuse decision |
|---|---|---|---|
| SpiderMonkey / INSEE | Run 48873988533; RAIN commit `102cc320f93f59b42b6c0884cb6f33dc767015a7`; artifact 16569532821 | Android ARM64 SpiderMonkey build and RAIN JSAPI embedder compile/link passed. The artifact records 2,764 compile-database entries and 67 Rust dependencies. | Preferred technical candidate only. The artifact still reports 76 UNKNOWN/REVIEW and 133 GENERATED/REVIEW compile entries; no import is approved until underlying unity-source and generated-data provenance is closed. |
| WebRender + SWGL / SINGTO | Run 48867354212; RAIN commit `e450b6364db9d2a316c6681d6acb110aec941331`; artifact 16567210247 | Android ARM64 WebRender/SWGL build passed; 96-package active target graph includes SWGL, excludes Gecko/Glean and has no undeclared Cargo license metadata. | Preferred backend candidate only. It is not a layout engine and is not integrated; N6 render/readback/PFD remains separate. |
| HTML parser | Run 48874151382; RAIN commit `4789023268d0f9ad891d6afdf8957772df745341`; artifact 16569467984 | 52-file source/import/license audit and 8,896 html5lib cases passed with zero failures/skips. | Reviewed test-only source subset and RAIN adapter feasibility. No production source import is approved. |

### 15.1 INSEE source/license audit residual

The N3 source report's 76 UNKNOWN/REVIEW entries group into 26 zlib files, 20 imported V8 regexp files, 14 GDB test files, 9 JSAPI test files, 5 generated Intl files, one public-domain Unicode utility and one WebRTC BSD thread-safety header. Preliminary review identified the respective upstream license families, but the test-code public-domain status and generated Intl input provenance must be established from source metadata before closing the inventory.

The 133 GENERATED/REVIEW entries include 131 `Unified_cpp_*` amalgamation translation units and two generated NSPR configuration headers. The unity translation units must be mapped to their underlying included source files; generated labels do not establish the license of their inputs.

**B1 remains DOING.** No source import or new dependency is approved by this manifest. The next action is to close the INSEE underlying-source/generator provenance manifest and rerun the source/license audit. N4 Android runtime and N6 render/readback/PFD are later runtime gates and remain independent.


## 16. INSEE source provenance audit correction — 2026-12-12

### 16.1 Unity translation units

Native Engine Feasibility Run #53 succeeded on RAIN commit `84cd48f3e896f9758e8f01f8f6350dbc74bc8c4d`, artifact 16579208450. The new `insee-unity-source-provenance.tsv` maps all 131 Unity translation units to 713 unique source files, with 713 include records and zero unresolved includes. The manifest records SHA-256 for each Unity file and each included source file.

This supersedes the earlier assumption that the 131 generated amalgamation translation units were still untraceable. The generated Unity wrappers themselves are build products; their included source files now have individual provenance records.

### 16.2 NSPR headers

The two NSPR build headers are not generated outputs in this build. They are tracked source stubs under `config/external/nspr/`; their own comments say they replaced the old build-time generation step. `moz.build` declares them as source headers. The audit classifies them as MPL-2.0 Mozilla-owned build stubs. No NSPR generator provenance is required.

### 16.3 Generated Intl inventory

The audit generator now emits `insee-generated-intl-provenance.tsv` for all five generated Intl files. Each row records the generated file hash, `make_intl_data.py` hash, input-source references and license-file evidence.

| Generated file | Generator inputs | Current classification |
|---|---|---|
| `intl/components/src/LocaleGenerated.cpp` | CLDR 48.2 archive | Unicode-3.0 |
| `js/src/builtin/intl/MeasureUnitGenerated.h` | `SanctionedSimpleUnitIdentifiers.yaml` plus ICU consistency inputs | MPL-2.0 |
| `js/src/builtin/intl/NumberingSystemsGenerated.h` | ICU `numberingSystems.txt` and CLDR-derived data; YAML is a consistency assertion | Unicode-3.0 |
| `js/src/builtin/intl/TimeZoneDataGenerated.h` | IANA tzdata 2026f plus ICU time-zone data | Unicode-3.0; TZ database public-domain notice retained |
| `js/src/builtin/intl/CurrencyDataGenerated.h` | SIX Group ISO 4217 List One XML | `ISO-4217-DATA/REVIEW`; no explicit redistribution license confirmed |

The ISO 4217 source is published by SIX and ISO states that currency codes may be used free of charge, but the available terms do not clearly grant redistribution rights for the downloaded XML dataset. Keep this entry in review; do not infer a software license from free-of-charge access.

### 16.4 Other license families and test-code defaults

- zlib: 26 compiled source files point to `modules/zlib/LICENSE`.
- V8 regexp: 19 compiled source files point to `js/src/irregexp/LICENSE.v8`.
- WebRTC ThreadSafety header: BSD-style license and patent grant are both recorded.
- Unicode utility: explicit public-domain dedication is recognized.
- GDB/JSAPI tests: the audit now checks explicit headers and ancestor license files before applying Mozilla's conservative MPL-2.0 default to test code without demonstrated public-domain provenance.

### 16.5 Verification state

The Unity source mapping is verified by Run #53 SUCCESS. The combined audit-generator changes are on commit `74b1889b47cfcaabdd273818f3c263f496e02afe`; Native Engine Feasibility Run #57 completed SUCCESS and its artifact is recorded in §16.6. No source import is approved by this manifest. B1 remains open because ISO 4217 data rights and complete per-input Intl provenance are unresolved.


### 16.6 Run #57 artifact verification — 2026-12-12

- Native Engine Feasibility Run #57 (48895895629) completed with SUCCESS on commit 74b1889b47cfcaabdd273818f3c263f496e02afe; artifact 16581141709 was downloaded and inspected.
- The artifact reports 2,764 compile-database entries, 131 generated Unity translation units, zero UNKNOWN source classifications, 131 GENERATED/REVIEW wrappers, and one ISO-4217-DATA/REVIEW generated Intl input. The separate Unity provenance manifest maps 131 Unity units to 713 unique included source files with zero unresolved includes. Its license distribution is 638 MPL-2.0, 40 Apache-2.0, 30 BSD, 1 BSL-1.0, 1 MIT, 2 Public-Domain and 1 Unicode-3.0.
- The generated Intl manifest contains five rows and one explicit review item: SIX Group ISO 4217 List One XML. The downloaded SIX XML has no recorded content hash or independently verified redistribution grant in this artifact. The manifest therefore does not prove permission to redistribute the generated currency table.
- The other four Intl rows identify generator/input paths, but the current TSV does not record content hashes for downloaded CLDR/tzdata archives or every ICU data input. It also assigns one output classification where the generator consumes multiple inputs. This is adequate provenance discovery, not complete per-input license closure.
- The aggregate compile summary still labels the 131 generated Unity wrappers as GENERATED/REVIEW; that is expected for wrappers and must be read together with the separate constituent-source manifest. Do not interpret the wrapper label as 131 unresolved source files.
- Decision: mechanical Unity mapping and CI validation are complete. Generated Intl per-input rights are not fully closed, and SIX ISO 4217 redistribution remains unresolved. B1 remains DOING; no source import or dependency adoption is approved.


## 16.7 Generated Intl input audit hardening — 2026-12-12

The previous generated-Intl table assigned one license label to outputs that combine multiple inputs. That was too coarse for source provenance. The audit now records one row per actual input with SHA-256, source URL/path, license evidence and notice hash, and reproduces generated outputs from the pinned inputs before comparing hashes.

- New audit: `tools/native/insee-jsapi-smoke/audit_generated_intl.py`.
- CI invokes the audit before writing the compiled-source manifest.
- CLDR 48.2, IANA tzdata 2026f and SIX ISO 4217 List One are downloaded as explicit external inputs and hashed.
- Local inputs include Mozilla's unit/numbering/time-zone mapping YAML, ICU unit and numbering resources, ICU time-zone resources, and the corresponding license/notice files.
- `MeasureUnitGenerated.h`, `NumberingSystemsGenerated.h` and `TimeZoneDataGenerated.h` are classified as multi-source outputs; their licenses must be read from the per-input manifest rather than inferred from one output-level label.
- The generator reproduction check restores the pinned checked-in generated files after checking, so the audit does not leave the Mozilla source checkout modified.
- SIX Group's current website terms reserve rights in website content and do not provide an explicit redistribution grant for the downloaded XML list. The XML is therefore excluded from RAIN source reuse and redistribution unless written permission is obtained. This is a conservative project disposition, not a legal conclusion.
- The audit implementation is committed, but its full CI result and generated artifact still need inspection before B1 can be closed.

Official evidence:
- CLDR release/download and license pointer: https://cldr.unicode.org/index/downloads
- ICU data/software license and notices: https://github.com/unicode-org/icu/blob/main/LICENSE
- SIX Group terms of use: https://www.six-group.com/en/services/legal/terms-and-conditions/terms-of-use.html

**B1 status remains DOING pending the new reproducibility/provenance CI artifact review.**


## 16.8 Run #63 artifact review and Locale reproduction correction — 2026-12-12

Native Engine Feasibility Run #63 completed SUCCESS on commit `c0db9fe9fe33aa6221666e98828e37cfbd5e1fa3`. Artifact `16584082416` (SHA-256 `88560f306509bbe36e2e8862810d8b0eb5b3a265854c4e18010307dfb801ef12`) was downloaded and inspected.

Artifact evidence:
- 2,764 compiled source entries; zero unknown source classifications; 131 generated wrappers retained as GENERATED/REVIEW.
- Cargo closure: 67 Rust dependencies, zero undeclared licenses, zero license-file review entries, one declared license_file; no telemetry/Gecko crates in the jsrust closure.
- Unity source provenance: 131 translation units, 713 unique included source files, zero unresolved includes.
- Generated Intl per-input manifest: 16 input records with hashes and license/notice evidence.
- MeasureUnit, NumberingSystems and TimeZoneData reproduced exactly.
- Locale reproduction initially mismatched because the audit inferred CLDR version `48` from ICU's `cldrVersion{"48"}`, while the pinned generated file explicitly identifies CLDR `48.2`. The audit now passes `--version 48.2` explicitly.
- Currency generation is no longer run by the audit. SIX XML is hashed as evidence only and the generated currency output is marked `EXCLUDED:UNRESOLVED/REVIEW`; it is not represented as a passed reproduction or cleared for redistribution.
- The initial artifact therefore does NOT close the generated-Intl gate: its non-excluded Locale mismatch was corrected in the follow-up audit script.

Follow-up commit: `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`. Native Engine Feasibility Run #64 is the required verification of that correction.

**B1 remains DOING.** The compiled source inventory still reports one `ISO-4217-DATA/REVIEW` source entry. Excluding the downloaded XML from reuse does not itself prove that the compiled SpiderMonkey binary can be redistributed without that generated currency data. This requires a documented, technically verified disposition before the source/license gate can close.


## 17. B1 final disposition — Native Engine Feasibility Run #64 (2026-12-12)

Native Engine Feasibility Run `48902929671` completed SUCCESS on commit `a4ec3f1cfcc6a6c03d870b81f03d28e0835bd4a1`; artifact `16585726688` was downloaded and inspected.

- SpiderMonkey Android ARM64 build and RAIN JSAPI embedder compile passed.
- 2,764 compiled-source entries; zero unknown source classifications. The 131 generated Unity wrappers map to 713 unique underlying source files with zero unresolved includes.
- Cargo closure: 67 dependencies, zero undeclared license expressions and zero license-file review entries; no Glean/Gecko crates in the jsrust closure.
- Generated Intl audit: 16 hashed input records. The corrected CLDR 48.2 Locale output and IANA tzdata output reproduce exactly; Run #64 success confirms the audit's exact-reproduction gate for all non-excluded outputs. SIX ISO-4217 is the sole intentionally excluded/rejected input.

### Binding project decision

SIX Group ISO-4217 List One XML remains `UNRESOLVED/REVIEW`; no explicit redistribution grant was confirmed. RAIN therefore rejects this dataset and its generated currency output for production source reuse and redistribution unless written permission is obtained or an independently reviewed licensed replacement is approved. Do not silently replace it with CLDR or change currency behavior. The Run #64 binary/artifact contains this upstream data and is evidence-only, not approved for shipping or redistribution.

**B1: DONE — research and source-reuse disposition closed.** DONE means the research and every identified candidate's accept/reject disposition are documented; it does not mean every upstream input is licensed or approved. No source import or new dependency is approved. N4, N6, N9 and B2 remain separate gates; B6 remains blocked until its own acceptance criteria are met.


## 18. B2 architecture closeout — 2026-12-12

B2 architecture is **DONE** at specification scope. The binding architecture, subsystem contracts, native candidate decisions, source disposition, compatibility profile, security model, evidenced toolchain pins, verification matrix and unresolved risks are recorded in docs/modules/browser/ARCHITECTURE.md §57.

This is not production-source approval. No Mozilla source files have been imported into the app, and the current N3 feasibility binary containing excluded SIX ISO-4217 data is not distributable. SpiderMonkey Android runtime behavior remains N4; SINGTO Android render/readback/PFD remains N6; combined evidence/owner acceptance remains N9. N5 is DONE only for standalone ARM64 build and feature/license closure. Numeric resource budgets remain NOT MEASURED until target-device N4/N6 measurements.

B2 closeout makes no change to AIDL/PFD, Gradle, manifest, dependencies, app ABI, workflows, Core contracts, signing, updater or Release Workflow. B6 remains BLOCKED until N9 and explicit production-integration authorization.
