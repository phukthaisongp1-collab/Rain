# B3 INSEE Native License & Provenance Audit

> **Document status — historical license/provenance evidence:** รายงานนี้เป็นผล Audit ของ INSEE B3 ตาม revision และ scope ที่ระบุในรายงาน; ไม่ใช่การอนุมัติ reuse, transfer หรือ redistribution. ข้อจำกัดด้าน license/provenance และการอนุมัติที่ระบุในรายงานยังคงต้องปฏิบัติตาม.

**Audit date:** 2026-12-13  
**Scope:** Static audit of the pinned Mozilla source revision, current INSEE B3 diagnostic workflow, RAIN-owned harness inputs, and publicly documented Android NDK runtime licensing.  
**Pinned Mozilla revision:** `931381b1133c7a436c9a9c63fb8d6fd100f65b51`  
**NDK:** `30.0.16248370` (Linux archive SHA-1 `5107f898313790e449e87eee2183d9a20602dee9`)  
**Audit result:** **BLOCKED — NOT CLEARED FOR ARTIFACT TRANSFER OR REDISTRIBUTION.**  
**Important limitation:** This is a technical source/provenance audit, not legal advice or a legal opinion. The exact Run #8 native output was not retained as an artifact, so the produced ELF files and their complete linked-component inventory could not be independently inspected in this audit.

## 1. Executive result

The pinned SpiderMonkey JSAPI source includes MPL 2.0-covered code, but the Mozilla repository is not licensed solely by the root `LICENSE` file. That file directs readers to `toolkit/content/license.html` for the applicable copyright and licensing conditions. In the pinned source, `toolkit/content/moz.build` generates that page from `toolkit/content/license.html.mako` and `licenses.json`. The JavaScript build also includes multiple source subdirectories and generated/build-system inputs.

The current diagnostic workflow does not preserve the generated license page, source-level license inventory, complete dependency SBOM, per-component license texts/notices, or an artifact-level linked-library manifest. It prints toolchain metadata and ELF details only, and intentionally publishes no binaries. Therefore the available evidence is insufficient to clear the executable and its matching libraries for transfer.

## 2. Evidence inspected

| Evidence | Exact identity | Finding |
|---|---|---|
| Mozilla root `LICENSE` | Revision `931381b1133c7a436c9a9c63fb8d6fd100f65b51`; blob `373395d73e6664eb0dc595c0226ca74d3906b671` | Points to `toolkit/content/license.html`; expressly grants no Mozilla trademarks |
| `js/src/moz.build` | Same revision; blob `d03a55327d189fbe8d54db33ab92fbc6f7ac9cdf` | File header declares MPL 2.0; build includes JS engine subdirectories and generated/API inputs |
| `js/public/Initialization.h` | Same revision; blob `26578b6efd93302376c40430d01646e694880e5e` | JSAPI header has MPL 2.0 source notice |
| `toolkit/content/moz.build` | Same revision; blob `5833dd0eb9e96516578a1cfd9e6c4d65c9bd8188` | Generates `license.html` from `license.html.mako` and `licenses.json` |
| RAIN diagnostic workflow | `feature/browser-b3-insee-diagnostics`; blob `c62cf0ed311003f8e13d54bab8492b8bcbc9963f` | Pins Mozilla revision and NDK; does not create/publish a license bundle or SBOM; binary upload disabled |
| RAIN harness | `feature/browser-b3-insee-diagnostics`; blob `53064765ffc834287fefbe7ebabad75c4374cb9c` | RAIN-owned C++ diagnostic source includes Mozilla JSAPI headers; linked output depends on Mozilla and NDK runtime libraries |

Official references:
- Mozilla MPL 2.0: https://www.mozilla.org/en-US/MPL/2.0/
- Mozilla source licensing policy: https://www.mozilla.org/en-US/MPL/license-policy/
- Mozilla Firefox third-party licensing/SBOM documentation: https://source.firefox.dev/docs/mozbuild/vendor/licensing.html
- Android NDK C++ runtime documentation: https://developer.android.com/ndk/guides/cpp-support
- Android NDK downloads and r30 archive checksum: https://developer.android.com/ndk/downloads

## 3. Component-by-component disposition

| Component | What is established | Missing evidence / risk | Status |
|---|---|---|---|
| SpiderMonkey JSAPI / `libmozjs` | Pinned source revision; public JSAPI files inspected carry MPL 2.0 notices; Mozilla root license points to generated third-party license disclosures | Complete exact-build source-file inventory, all third-party license texts/notices, generated-source classification, exact binary-to-source mapping, and MPL source-availability/notice package for any executable distribution | **PARTIAL / BLOCKED** |
| `libmozglue.so` | Workflow builds and links it from the same Mozilla checkout | Per-file/component license closure and exact binary dependency inventory not captured for Run #8 | **OPEN** |
| `libc++_shared.so` | Copied from pinned Android NDK r30; NDK archive SHA-1 is pinned and verified by workflow; Android docs identify NDK libc++ as LLVM libc++ under Apache 2.0 with LLVM Exceptions | Exact NDK r30 license/notice files for the distributed binary not extracted or attached; verify exact runtime file provenance and include the applicable license text/notice | **PARTIAL / OPEN** |
| Android NDK toolchain | Exact version and archive checksum are pinned; used as build tooling | Do not redistribute the NDK archive as part of the diagnostic bundle; verify Google SDK license terms and each redistributed open-source component separately | **BUILD TOOL ONLY** |
| Rust/Cargo and host Clang/LLVM | Versions are pinned in workflow | Build-time tools are not necessarily shipped, but their exact source/build provenance and any components copied into output must be distinguished; no complete build SBOM is retained | **BUILD TOOL ONLY / PARTIAL** |
| Generated data and other transitive dependencies | `--without-intl-api` excludes the JS Intl API build path described in the workflow | This does not prove that all other generated or third-party content is excluded. Exact build graph and generated-file license mapping are absent | **OPEN** |
| RAIN diagnostic harness | RAIN-owned source is in the repository and is separate from Mozilla source | Ensure its own license/copyright status is explicitly recorded before any onward source/binary bundle is prepared | **REVIEW REQUIRED** |

## 4. Important interpretation

1. The root Mozilla `LICENSE` file is a pointer to a generated license disclosure page, not a complete single-license declaration for every file in the build.
2. The MPL 2.0 source notice on JSAPI files confirms the license for those files; it does not establish the license of every source file linked into `libmozjs` or `libmozglue`.
3. Mozilla's own build documentation describes `about:license` and a CycloneDX SBOM generated from license declarations. The current RAIN workflow does not retain those outputs or an equivalent exact-build report.
4. `--without-intl-api` is a build-scope exclusion, not a substitute for a full dependency/license inventory.
5. The historical feasibility artifact inventory previously recorded generated/review and unknown/review source entries. Those records are historical and are not treated as a definitive inventory of Run #8; they do demonstrate why a fresh exact-run inventory is necessary.
6. Android's documentation identifies the NDK shared C++ runtime as `libc++_shared.so` and describes LLVM libc++ licensing. The exact r30 notice bundle still needs to be extracted and verified for the actual file selected by the workflow.

## 5. Required closure work before any artifact transfer

| ID | Required evidence | Acceptance condition |
|---|---|---|
| LIC-01 | Exact source/build manifest for the pinned Mozilla revision and exact RAIN commit | Every compiled, generated, vendored and linked component is traceable |
| LIC-02 | Generated `toolkit/content/license.html`, source `licenses.json`, relevant `LICENSES` / `LICENSED_UNDER` declarations and CycloneDX SBOM (or documented equivalent) from the same build | License identifiers and full notice texts are available and mapped to included components |
| LIC-03 | Rust dependency inventory from the exact lockfiles and active features | Every active crate has a pinned version, source, license expression and required notice/license text |
| LIC-04 | Exact NDK r30 runtime provenance for `libc++_shared.so` | File hash, source package identity, applicable license and notice recorded |
| LIC-05 | ELF dependency closure for the harness, `libmozjs`, and `libmozglue` | All non-system shared-library dependencies identified; no missing or unexplained binary |
| LIC-06 | MPL executable/source compliance package | Required source availability and recipient notices are defined for the exact executable and any modifications |
| LIC-07 | RAIN harness licensing and build-patch provenance | RAIN-owned source license status and ephemeral Mozilla bootstrap patch are recorded with hashes |
| LIC-08 | Transfer scope decision | Separate explicit Owner approval after the above evidence is reviewed; access, retention and recipient scope defined |

The official Mozilla licensing references explain that MPL executable distribution has corresponding source-availability and notice requirements, and Mozilla's source policy requires third-party code to be handled according to its own license. The audit does not infer that the current evidence satisfies those conditions.

## 6. Current decision

- **License/provenance closure:** NOT COMPLETE.
- **Artifact upload or distribution:** NOT AUTHORIZED by this audit.
- **Mozilla source checkout on the phone:** NOT AUTHORIZED; the existing narrow permission remains CI-ephemeral only.
- **APK packaging / RAIN app integration:** NOT AUTHORIZED.
- **Build workflow changes:** NOT made.
- **Physical Android runtime:** NOT RUN.
- **B3-INSEE runtime cases:** NOT RUN / BLOCKED.
- **SIGSEGV root cause:** OPEN.
- **N4/N9:** OPEN; no gate is waived.

## 7. Next permitted action

Prepare a reviewed, non-publishing CI evidence-only change that emits the exact build's source/license inventory, generated Mozilla license disclosure, dependency SBOM, NDK libc++ license/notice evidence, ELF dependency closure, and hashes. Before implementing that workflow change, review its exact outputs and ensure it does not upload or distribute binaries. A separate approval is still required before enabling any artifact upload or transfer.



## 8. First exact-build evidence and remaining closure — 2026-12-13

Run #49039048185 completed successfully for RAIN commit `d2c5099f83d5182c8761bdae366b22b554588a41`. It generated a configured Mozilla license disclosure (10,411 bytes; 4 notices), a product CycloneDX SBOM (163 components), and hashes for 13 NDK LICENSE/NOTICE/COPYRIGHT-named files. The build emitted hashes for the harness, `libmozjs-164a1.so`, `libmozglue.so` and `libc++_shared.so`; see B3_INSEE_DIAGNOSIS.md §9.

The SBOM output explicitly reported 469 build/test/tooling crates left for a separate build-tooling SBOM. Two license values were free text ("Unicode"), so they require human/source-level review and must not be silently normalized to SPDX identifiers. The first collector did not produce the build-tooling SBOM.

The collector has therefore been extended to generate both product and build-tooling CycloneDX SBOMs, count components without license declarations, and summarize ELF NEEDED entries. This correction is committed at `aaef738c77485317a650bf4389c144fcd2bf9a20`; Run #49045664339 is queued and its result is pending.

**Disposition:** the first collector run is a successful evidence-generation test, not license clearance. Full source-to-binary mapping, build-tooling closure, exact relevant NDK notices, free-text/unknown license review, complete notice retention and MPL compliance package remain OPEN. Binary/source upload, phone transfer and app integration remain unauthorized. No artifacts were uploaded in Run #49039048185.

## 7. Exact-build provenance evidence update — 2026-12-17

**Exact RAIN commit:** `73a16e0e5ace649d66c0bac880454304262dfa68`  
**Pinned Mozilla revision:** `931381b1133c7a436c9a9c63fb8d6fd100f65b51`  
**CI:** [Run #49939265258](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49939265258) — SUCCESS  
**Non-binary evidence artifact:** [#17064908889](https://github.com/phukthaisongp1-collab/Rain/actions/runs/49939265258), retained until 2026-12-31.

The exact-build provenance collector now retains:
- Generated Mozilla license disclosure (`mozilla-license.html`, 10,411 bytes).
- Product CycloneDX SBOM: 163 components, 0 missing license declarations.
- Build-tooling CycloneDX SBOM: 1,263 components. Nine components lack a license declaration; all nine are marked `scope=excluded` in the SBOM: ansicon, diskarzhan, glean-parser, gyp, karma-sinon, memorystream, requests-unixsocket, tv4 and zerofrom-derive.
- GPL-labelled tooling components dlmanager, pylru and yamllint are also marked `scope=excluded`; they are not product/runtime components in this SBOM. Their tooling disposition still requires review.
- The complete 13 NDK license/notice/copyright-named files, copied with relative paths under `ndk-notices/`, plus SHA-256 hashes.
- Exact NDK `libc++_shared.so` SHA-256: `7466ed097631a564ed6bff0b47768caa76bf03270d2047b5a65c03f497b824df`.
- ELF headers and dependency summaries for the diagnostic executable, `libmozjs-164a1.so`, `libmozglue.so` and `libc++_shared.so`.
- A recursive SHA-256 manifest covering the complete retained evidence tree.

The executable and shared libraries are deliberately **not** included in the artifact. The workflow performs build/link/provenance checks only; it does not run the Android ARM64 harness on the Owner's phone.

### Updated disposition

| Audit item | Updated status | Evidence / remaining condition |
|---|---|---|
| LIC-01 exact pinned source revision and source-tree inventory | EVIDENCE RETAINED | Pinned Mozilla revision and source-tree manifest in artifact #17064908889 |
| LIC-02 generated Mozilla disclosure and product/tooling SBOM | EVIDENCE RETAINED / REVIEW | Product SBOM has no missing license declarations; excluded build-tooling entries still need documented disposition |
| LIC-03 Rust/build-tooling dependency inventory | PARTIAL | Build-tooling SBOM retained; 9 excluded components have no license declaration; review required |
| LIC-04 NDK runtime provenance and notices | EVIDENCE RETAINED / REVIEW | Exact libc++ hash and all 13 notice texts retained; verify applicable notice mapping before redistribution |
| LIC-05 ELF dependency closure | EVIDENCE RETAINED | All recorded NEEDED entries are identified; Android system libraries are distinguished from bundled Mozilla/NDK libraries |
| LIC-06 MPL executable/source compliance package | OPEN | Source availability, recipient notice and modification-disclosure requirements still need an approved distribution decision |
| LIC-07 RAIN harness license and ephemeral build-patch provenance | PARTIAL | Harness source and ephemeral patch are identifiable; RAIN-owned licensing disposition still needs explicit review |
| LIC-08 transfer approval | NOT APPROVED | Requires separate explicit Owner approval after this evidence review |

**Audit decision remains: NOT CLEARED FOR NATIVE BINARY TRANSFER OR APP INTEGRATION.** The exact-build provenance gap is substantially reduced, but technical evidence is not legal clearance. Physical Android ARM64 execution of both legacy and corrected probes remains NOT RUN; N4/N9 remain OPEN. No native binary was uploaded or distributed, no source was checked out on the phone, and no app integration or release/signing change was made.

## 9. Main-only Emulator validation and continuing restrictions — 2026-12-22

The main-only B3 workflow [#50948357944](https://github.com/phukthaisongp1-collab/Rain/actions/runs/50948357944) built the pinned SpiderMonkey source for ARM64 and x86_64, compiled the RAIN-owned JNI runtime and ran the standalone harness only inside an ephemeral Android 16 x86_64 Emulator. The legacy negative control reproduced SIGSEGV at `JS_NewGlobalObject`; the corrected JSAPI sequence passed.

The retained provenance artifact contains source revision, source-tree inventory, Product and Tooling SBOMs, license notices, SHA-256 manifests, ELF headers and dynamic dependency metadata. It contains no native executable, shared library, APK, AAR or other binary. The separate Emulator evidence artifact contains logs, ABI manifest, probe exit codes and summary only.

SBOM summary: 163 product components with no missing license declaration; 1,263 build-tooling components, of which 9 still have no license declaration. These counts are inventory evidence, not legal clearance. The audit remains **BLOCKED** for integrating INSEE into the RAIN app, APK packaging, native-binary transfer or redistribution until the outstanding license/provenance review and separate approvals are complete.

No INSEE diagnostic APK was packaged, no INSEE binary was uploaded, and no artifact was transferred to the Owner's phone. B3 Phase Validation can close on the Emulator/build/test evidence under the approved cadence; this does not close the separate License/Provenance gate or physical N4/N9 acceptance.
