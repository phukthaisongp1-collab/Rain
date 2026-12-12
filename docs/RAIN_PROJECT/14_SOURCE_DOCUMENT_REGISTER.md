# Source Document Register

**Snapshot date:** 2026-12-12  
This register records the source branches used for the initial consolidation. A document copied into this folder retains its content; this register records provenance and whether its content is approved, draft, reference or historical.

## Primary source branches inspected

| Branch | HEAD at inspection | Role / treatment |
|---|---|---|
| `main` | `9acdc8dbaf63acb636a7495635e3da1fa780e361` | Current default-branch baseline |
| `feature/browser-layout-renderer` | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` | Active Browser implementation snapshot; B3–B5 prototype plan/evidence |
| `feature/browser-native-feasibility` | `fd25dc725c6d2ee84a3ab6880ccf239ec2b78a65` | Detailed native feasibility, architecture, research and source-reuse documents |
| `docs/project-continuity-system-20261211` | `a3ff5ee3e79fb24ee873adb773698aa88a02fca8` | Dated handoff/continuity snapshot |
| `feature/core-build` | `8eaef483b536b7171e47b957f522ded382b46ece` | Core implementation documentation on an open Draft PR branch |
| `integration/core-s1-s9` | `1c8115651981df68c10b7d2bb68b36bea884c8cd` | Core integration documentation on an open Draft PR branch |
| `phase0/initialization-audit-20261208` | `4d32b5e05c128587d62929543b60a53c2d1f9c2e` | Phase 0 audit docs; PR #102 |
| `phase1/product-requirements-draft-20261208` | `1d5becbcd9e8651b3982db723cf2890aad419ea0` | Product requirements/architecture draft; PR #103 |
| `docs/download-system-repair-roadmap-20261206` | `0bff96c8835bfd27d477575000d916be803f569a` | Downloader architecture/research/specs; PR #99 |
| `docs/all-video-downloader-reference` | `e929c83870eb912b72f0f620c756ada616d80baa` | Legacy downloader/player/UI research; PR #96 |
| `docs/align-video-improvements-and-release-mode-20261129` | `214dba41ac0cd883da42ee4b2ad06ab5a47893cb` | Legacy phase trackers, security and release notes |
| `docs/pre-update-readiness-2026-12-04` | `1c4d8f98e6d077e3d8493005402a02772ea2c823` | Update readiness and historical product documents |
| `docs/replace-main-plan-with-approved-baseline` | `3fb93f21fd7b20441876b7fdf3dcc7da776e10b8` | Historical baseline and phase trackers |
| `docs/rain-homepage-redesign-spec` | `cc0a88f5471d933f307d171416fb108df7e15c46` | Homepage redesign research/specifications |
| `docs/private-browsing-rebuild-plan` | `6da2b437e854dc2af0196203571df277b4ebaafd` | Historical private-browsing rebuild plan |

## Consolidation PR

- PR #109: https://github.com/phukthaisongp1-collab/Rain/pull/109
- Branch: `docs/rain-project-hub-20261212`
- Base: `main`
- Status at this snapshot: open Draft, not merged.
- 105 Markdown/MDX/RST/AsciiDoc files are present under `docs/RAIN_PROJECT/` at the latest verified tree snapshot.

## Important status distinctions

- PR #102, #103, #99 and #96 were observed open during the snapshot; their documents are not automatically approved.
- PR #105 and #106 were observed open Draft; their Core work is not merged into `main`.
- Browser native-feasibility docs are work-branch material and do not themselves authorize production B6 integration.
- Historical plans are retained for traceability and must not silently override Greenfield decisions.

## Coverage limitation

The repository contains 128 branches in the branch listing inspected. The initial consolidation includes documents from the default branch, active Browser/native-feasibility branches, continuity branch, selected historical documentation branches, and open PR branches containing substantive project documentation. It does **not** claim that every historical or feature branch has been exhaustively content-reviewed or migrated. PR #109 is therefore the initial documentation hub, not a declaration that all 128 branch histories have been archived.

Additional unique branch documents must be added to this register and the appropriate archive folder before declaring repository-wide document migration complete.

## How to add a newly discovered document

1. Identify its branch and exact HEAD SHA.
2. Determine whether it is current, approved, draft, reference or historical.
3. Copy it into the matching subject folder or `90_ARCHIVE/` without rewriting its original content.
4. Add the source branch, source path and source SHA to this register.
5. Add it to `00_MASTER_INDEX.md` or the relevant subject README.
6. Preserve the original branch and PR; do not merge/delete as part of documentation consolidation.


## Browser documentation audit refresh — 2026-12-12

| Branch | HEAD | Source documents copied into this hub | Treatment |
|---|---|---|---|
| `audit/browser-b0-b5-20261212` | `07587b8a8586b7a6c7723d2358debeb2748cbd4c` | `docs/modules/BROWSER_PLAN.md`, `docs/modules/browser/ARCHITECTURE.md`, `docs/modules/browser/README.md`, `docs/PROJECT_HANDOFF.md` | Latest targeted B0–B5 audit snapshot; copied to `04_BROWSER/*AUDIT_20261212.md` and `13_HANDOFF_BROWSER_AUDIT_20261212.md`. CSS test fix is not CI-validated. |

The audit branch is not merged into the hub branch. Only the four named documentation snapshots and the corresponding status/index updates are copied. No source-code or workflow changes are included in this documentation hub refresh.

## Consolidation completeness update

The central hub now contains the current Browser B0–B5 audit snapshot and a refreshed Browser status addendum. The repository-wide migration is **not yet complete**: the initial hub inventory was selective, and the remaining source branches/documents still require branch-by-branch inventory and deduplication. Keep the source register as the authoritative migration checklist; do not describe the hub as exhaustive until every relevant document branch has been accounted for.


## Full branch inventory pass — 2026-12-12

- GitHub branch listing returned **131 branches** across two pages at inventory time.
- Recursive Git tree enumeration was performed for the full branch list. Most older feature/fix/test/release branches contain repeated snapshots of the same legacy Browser plan, security checklist and UI/player documents. These repeated copies are not treated as separate authoritative specifications; the latest applicable document/evidence is selected, and unique dated/phase-specific records are preserved in the subject folders or archive.
- Additional unique Downloader records recovered from `feature/DEV-04-central-download-queue-uidt-20261207` are stored under `05_DOWNLOADER/BRANCH_RESEARCH/` and indexed in that folder's README.
- Phase 0 initialization records and Phase 1 product-requirements draft are preserved under `90_ARCHIVE/` with their draft/historical status; they do not supersede current owner decisions or Core fixed constraints.
- Historical branches with only README or exact repeated document snapshots do not create a new canonical copy. Their branch names and SHAs remain available in Git history and the source-branch inventory above.
- This pass enumerated branches and document paths; it did not byte-compare every same-named document in all 131 branches. Therefore, do not claim semantic deduplication of every historical version is complete until the remaining unique path/version comparison is finished.


## Complete branch reference inventory — 2026-12-12

The following table records every branch returned by GitHub at the inventory timestamp (131 total). Recursive Git trees were enumerated branch-by-branch to identify Markdown/text documentation paths. A branch ref is retained for provenance; this table does not mean its documents were all semantically merged or that a feature branch is approved.

| Branch | HEAD SHA |
|---|---|
| `adhoc/phase4-instrumentation-20261207` | `c2bcb4fc952b1fedfd5117a57a304678b9e67ce0` |
| `agent-permission-check-20261125` | `70096f477d5e6abcabbfd43146271efa3f4be8ee` |
| `audit/browser-b0-b5-20261212` | `07587b8a8586b7a6c7723d2358debeb2748cbd4c` |
| `backup/rain-search-homepage-before-base-sync` | `0bb1b38f5ed70d8c55b2f1cafc08a0f424a794dd` |
| `chore/pause-in-app-updater-manual-release-20261129` | `70cec7ccc0bf8dca0d8531103f04b1e6d9e8a99a` |
| `ci/android16-smoke-robolectric-resilience-20261129` | `1c946a3cc51eb2fdab8961cc28affbd5dcbbfe0c` |
| `ci/native-feasibility-validation` | `9f9c893e61ca81067d843ed79ddb759268aa16da` |
| `design/neon-kawaii-visual-refresh-0.1.7` | `4af8408eea11a596442c295a4f8442ed543f2bf3` |
| `diagnostics/baseline-main-plus-pr56` | `65f21fef2a09e47720cee6d9fca42f723b6bf36c` |
| `docs/align-video-improvements-and-release-mode-20261129` | `214dba41ac0cd883da42ee4b2ad06ab5a47893cb` |
| `docs/all-video-downloader-reference` | `e929c83870eb912b72f0f620c756ada616d80baa` |
| `docs/browser-documentation-realignment-20261212` | `84a5a9bc19311956e4cae381a933403cf3e6de5d` |
| `docs/chrome-like-menu-project-plan` | `ebcda9f6db9d53602c815485b00193e3940813d6` |
| `docs/download-system-repair-roadmap-20261206` | `0bff96c8835bfd27d477575000d916be803f569a` |
| `docs/explicit-post-update-device-acceptance` | `b10ef1fb630ab479446ebfdff6174be6ab853f3d` |
| `docs/fix-day34-day39-schedule` | `8dae3da10740a912f61419008a6500253f4c061f` |
| `docs/full-potential-download-master-plan` | `14521f6cc0a33ae7bb4e59440104e68cf755c3f3` |
| `docs/improvement-1-video-fit-fill` | `445d2246fbc9fc7a3c15ff34bdbd0efe68d2e32a` |
| `docs/new-master-plan-and-update-process` | `3c3bee835df84777a1aea51ee897aab2194afb04` |
| `docs/phase1-final-review-and-device-checklist` | `a67c25b244c3d862bec59da4e571e5dc7bb84c18` |
| `docs/phase2-video-offline-download` | `783dc75b3066c4e1b7fa375679312ccdda25615f` |
| `docs/phase-1-6-replan` | `e10cf4b690cbbf8b5b2fd117ac42d2620c200cce` |
| `docs/plan-supplement-project-overview` | `73b67abdb02d34b7682b6e999c732efe26ce3d47` |
| `docs/post-pr87-merge-license-audit-2026-12-02` | `e270003bf57a1ae194aec7f311c17a299e732b9d` |
| `docs/pre-update-readiness-2026-12-04` | `1c4d8f98e6d077e3d8493005402a02772ea2c823` |
| `docs/private-browsing-phase2-m0-m4-plan` | `38dd248441d1ae77e5b293eaeec4d2f011459d2a` |
| `docs/private-browsing-phase2-plan` | `621c2a3bf4d6346cfd69d572aef0b66d8a70aa9a` |
| `docs/private-browsing-rebuild-plan` | `6da2b437e854dc2af0196203571df277b4ebaafd` |
| `docs/project-continuity-system-20261211` | `a3ff5ee3e79fb24ee873adb773698aa88a02fca8` |
| `docs/project-handoff-status-0.1.7-2026-12-01` | `adeef7c3f445eb853ee805cfd9eae070303a9225` |
| `docs/rain-homepage-redesign-spec` | `cc0a88f5471d933f307d171416fb108df7e15c46` |
| `docs/rain-player-eight-method-pipeline` | `33ddcaea1a72a3d37b595bd0f798157a59cf9669` |
| `docs/rain-player-maximum-native-playback-plan-2026-12-03` | `0bbb446827aba8f22493d4a1fa52a76c2b0c735f` |
| `docs/rain-project-hub-20261212` | `33b316c530967c32361886c7344e16dbcd662dc4` |
| `docs/record-pr78-post-merge-ci-20261201` | `0a17ad27b7dee2f219dbdec711ea2a97dcf28de8` |
| `docs/record-pr79-build874-20261201` | `7a9552405bed9b1a0ab9846b577523bc54f02cf2` |
| `docs/replace-main-plan-with-approved-baseline` | `3fb93f21fd7b20441876b7fdf3dcc7da776e10b8` |
| `docs/report-pr85-ui-2026-12-01` | `86c65d2a048be1e3e0d46caf3f588c65d126ee44` |
| `docs/tracker-browser-tabs-pass-20261129` | `85a30b735eb086e5e968d108131acabee4b96c91` |
| `docs/ui-0.1.8-merge-status-2026-12-01` | `b602db6f364178c70ef6d523af8815012e4cf138` |
| `docs/update-approval-and-0.1.8-handoff` | `b347f9e0e8980a3d0fa86ef4025a6575ef0c5072` |
| `docs/update-policy-auto-update-20261129` | `41f4dd758f1de9f3e15019498ec760f83849c492` |
| `feature/DEV-01-detection-download-integration-20261206-ci` | `799afc0bbe5eb7ebf2449c01ac49afa43539f80d` |
| `feature/DEV-01-detection-download-integration-20261206-v2` | `452ac1b1f6a32d5aed09ff09e72dedab32858a79` |
| `feature/DEV-01-detection-download-integration-20261206` | `65129e29243c84fce5e90e3e82cde758a2c0143c` |
| `feature/DEV-02-direct-download-auth-context-20261207` | `2f95b1af02ff0fd4b221d83902cb92cc0adc8634` |
| `feature/DEV-03-hls-engine-improvements-20261207` | `fe4532aeb164b69ecc4046d417ab9684247c6930` |
| `feature/DEV-04-central-download-queue-uidt-20261207` | `d2ba66b93757e481b368370c326c7c0ca70cc985` |
| `feature/DEV-04-opaque-origin-mutation-20261208` | `17657bc4cd44125c3efb7bc48038c781a4868570` |
| `feature/browser-css-engine` | `faee93ea5ef8d5dcb8abcfb10929c14cacded82c` |
| `feature/browser-css-engine-attempt-log` | `c371df74150d54a805043eb9f6383ab103deed4c` |
| `feature/browser-firefox-parity` | `2c4900eb9c69468aebab276eaa73771af676c7d7` |
| `feature/browser-layout-renderer` | `840faa7dadbd035c3c9fc00c4ecfa32fca35c4dc` |
| `feature/browser-native-feasibility` | `a9c3b9a8b571ed9566bd4aaccf47a4477265ec5b` |
| `feature/chrome-like-menu-implementation` | `db6ab3c303924523d777ced4e445ab4c1ef053bd` |
| `feature/compact-top-toolbar` | `3287e318472e8ec347b85b819a5e1d759c5f62ed` |
| `feature/core-build` | `8eaef483b536b7171e47b957f522ded382b46ece` |
| `feature/core-s05-teardown` | `380dfd66e92be93a019de18869c8a3c620d3e0b0` |
| `feature/day32-web-protection` | `72b76332555fa8d86e05576fc7cb90477c7bb265` |
| `feature/day33-35-protection-permissions-downloads` | `7cf54c6f081f097f6dff105da5c0ec38d8e0856f` |
| `feature/day36-39-security-navigation` | `0e76f875ba2470838e336ea5cc6af0534daa8681` |
| `feature/day40-45-network-controls` | `286d38626e34598c861cf51853b10731ff7b333e` |
| `feature/day47-56-data-settings` | `4e66545c5c88e1950aa780477dc863287e1ccc5f` |
| `feature/day49-51-bookmarks-history` | `1747320efa6e00edddc0d8a24770da7ca9d4f71f` |
| `feature/day52-55-resume-settings-localization` | `07ce37c7ebbdf7386057b3934eec5055e7fa4692` |
| `feature/google-homepage-native` | `fdc2d30b52a4078f26ad987b6f1de992c569a6b9` |
| `feature/immersive-fullscreen` | `6c331d6b2aa4b73225c1acdc2b593b24fe01a3fb` |
| `feature/neon-cyberpunk-ui` | `7e6e4b1e78955dccc90d79e5fd2840406fa622e3` |
| `feature/offline-video-neon-integration` | `022976b4f0e5f254f0b603c354adf7077ef88dd7` |
| `feature/offline-video-storage-policy` | `5a6076fd4fbda8187ad3dae0faa40df329550dfd` |
| `feature/rain-homepage-reference` | `16c79d8dbf31599e596e9a2a36234fb5fdf9e31b` |
| `feature/rain-player-eight-method-pipeline` | `fcb4e101e3d9e1c9125f30ec689c33cf8a0bbd0f` |
| `feature/rain-search-homepage` | `f5976793f1a031f234252e6124097a12428dcfc0` |
| `feature/rain-toolbar-video-fullscreen` | `3342ebeacba9114ce68bc32acd04c2def9d138ac` |
| `feature/shared-rain-player-online-offline` | `faeb251067d239f58058b8bcf8a553b2edcd8e6e` |
| `feature/ui-reference-match-0.1.8` | `7e770a2307a8df60ef2793603936f18115f54a1c` |
| `feature/youtube-like-player-takeover-0.1.7` | `653f1513f401b740ee505ce2548fd759e1b3d1da` |
| `feature/youtube-style-video-seeking` | `c82265115cb3d22240637b15e32701718a2c39b8` |
| `fix/android16-launch-smoke-check-20261129` | `948f4443c0fe391e2ea8c6af4983e090668dda57` |
| `fix/android16-logcat-timeout` | `db29edc0dba97114aaa8385963069fbca29a6c60` |
| `fix/android16-smoke-process-detection-20261201` | `3ddef726bc1a6d60ae23628c594a698d01f0acdc` |
| `fix/android-system-back-navigation` | `d0c37e29f81271a61843da2f5b8c2dadaf67f563` |
| `fix/black-status-bar` | `77360cb8f414a87c9dc16574dc21f4a8263c29cf` |
| `fix/ci-instrumentation-diagnostics` | `b58a22665e063089df62a68e87a1996051f88e6b` |
| `fix/google-search-homepage-0.1.7-20261201` | `d30db94f1551220e770dad47ab79ae98b3b90898` |
| `fix/offline-playback-persistence-20261129` | `d8cad271fd06fe681e7f0665a07a5295a421cbd2` |
| `fix/pause-in-app-updater-mainline` | `a732fcaa99213947339dbf92e12f04b1dad02ccf` |
| `fix/phase4-player-track-subtitle-20261129` | `ab90cf9164bd6e621e35c01c79895a6cde5d274e` |
| `fix/player-fullscreen-handoff-0.1.8` | `a4334cb0b7ae947b774698fb3d1524f31ae144b6` |
| `fix/player-subtitle-toggle-and-track-labels-20261129` | `2a966111e81b9cc07bd778ece6999c22e2fffe04` |
| `fix/private-multiprocess-instrumentation` | `302d9aeff081635d6eba9ad5d76ea5548e348c3f` |
| `fix/release-version-0.1.1` | `c8cff04cd7126d2b4c774f11a9716bfa2753a3e1` |
| `fix/release-workflow-version-check` | `73d5eedcb3b884599408e4d355d03728444ce88a` |
| `fix/signed-release-robolectric-runtime-0.1.8` | `0c4d9759eddc222d696878a2a5a3c507a48705a9` |
| `fix/web-message-callback-validation` | `9a966a7ec3409dc44ba5a2cafd1cc7174997f40d` |
| `fix/web-message-listener-origin-validation` | `ad31fd96cac639e1fcdf766cc659a9902f4e0c03` |
| `fix/youtube-double-tap-seek-sequence-20261129` | `a13e8f4b48e416e899a67de727228fbf94411289` |
| `integration/callback-webview-logcat-diagnostics` | `8f63eca4d9278f9c62d946c71d5c5944589d2511` |
| `integration/core-s1-s9` | `1c8115651981df68c10b7d2bb68b36bea884c8cd` |
| `integration/rain-0.1.6-candidate` | `63a63b27b57acf14695777e25a26519e6c73f31e` |
| `legacy/pre-core-0.1.9` | `e8d14c2d2d781871334ae6327fb9e4a285025591` |
| `main` | `9acdc8dbaf63acb636a7495635e3da1fa780e361` |
| `phase0/initialization-audit-20261208` | `4d32b5e05c128587d62929543b60a53c2d1f9c2e` |
| `phase1/day31-android16-baseline` | `23ae2ea17635f24c4412fe6af856c3762f27b528` |
| `phase1/product-requirements-draft-20261208` | `1d5becbcd9e8651b3982db723cf2890aad419ea0` |
| `phase2/day8-real-site-feasibility-probe` | `e9188ad7071d18c22960ce867b94aaa28b11ae19` |
| `phase2/day9-download-core-schema-v3` | `2a60aa2e62f5cb52ba4d83583ea5d08e232bd401` |
| `phase2/day10-18-download-system` | `598a28f726ce9f5704780938a89505018a5993fc` |
| `phase2/day19-30-video-library` | `0c0a6f5946798276a797377c7ea282eede39cbb0` |
| `phase2/day19-31-video-library` | `d20e989ce5b97fe08d9dcdf3108ca8ceccdfd43c` |
| `phase2/download-manager-emulator-probe` | `ebd730965f51564357c74092e57176230e622724` |
| `phase2/download-manager-emulator-probe-final` | `f5c1f171594c93eaf5e22b6f45b95cec6a6272a8` |
| `phase2/video-detection-poc` | `7c7add065becae467d73548cf1c4dea299a20bdb` |
| `phase2/video-detection-webm-probes` | `417c12a9df069b37fc0117f4fd9647bfebe6643e` |
| `phase2/video-foundation-clean` | `12ec0efe90795786ab1542d815ea8329d46527c9` |
| `phase2/video-library-persistence` | `d3f1fa681293ec2995683bb17d3d1ef5c31fd363` |
| `phase2/video-library-ui` | `5d807c74c5d2467c5e7e8b98413e488738c46584` |
| `phase2/video-offline-day17` | `acb8a4dc6582216a96563930c82a70c17f2b17d1` |
| `phase2/video-offline-foundation` | `245e916bdbc747ac726720a7f7fc5a95cada5ffa` |
| `phase2/video-offline-preparation` | `74926f997dcdc2a9cdb6e1ac8a8a9f2f4144659b` |
| `plan/phase1-days32-60-schedule` | `723d72ccdafb03df87072b6389c5db032295b47b` |
| `release/day59-metadata-verification` | `525903cc958a47d1705ee7960f0745f3822db9a3` |
| `release/rain-0.1.2-update` | `4b736761db1ea6d8f072063bd58ac24bea9a7c09` |
| `release/rain-0.1.4-video-tabs-insets` | `89a971e4e5d82e766c3a5890aad7cfdb51d638c5` |
| `release/0.1.8-version-metadata` | `85f105416cc51a24cabab51c8794e14cd282cf7b` |
| `sync/rain-search-homepage-onto-pr71` | `f5976793f1a031f234252e6124097a12428dcfc0` |
| `test/android16-smoke-30s-provider-20261129` | `7c3f6211b85fb18a6212d3afffc6afe9888c9a85` |
| `test/main-webview-gate-red` | `6ef5c5e700915c9f8ffb34a2ccf86ae3c4e66f95` |
| `test/web-message-listener-invalid-origin-regression` | `656e1ecdf6d8f06bf7765a86c0d65a467cb59e44` |
| `tests/network-policy-regressions` | `9d5636589934a7b96dfa63b789fba0d298baac28` |
| `work/reenable-auto-update-0.1.6-20261129` | `70cec7ccc0bf8dca0d8531103f04b1e6d9e8a99a` |


## Centralization verification — latest tree snapshot

- Verified commit/tree: `69724878a0dc48798d03bb9684a9463bbbb34e41` (subsequent documentation commits may advance this SHA).
- Recursive tree was not truncated.
- 105 Markdown-family documents are under `docs/RAIN_PROJECT/`.
- Five legacy documentation paths remain outside the hub as short redirect/pointer files only: `docs/CORE_PLAN.md`, `docs/RAIN_BROWSER_MASTER_PLAN.md`, `docs/WORK_ORDER_5.md`, `docs/modules/BROWSER_PLAN.md`, `docs/modules/browser/ARCHITECTURE.md`. Their full content is copied into the hub; the root `README.md` links to the Master Index and is intentionally retained.
- Branch enumeration: 131 refs; recursive trees were enumerated for all 131. Unique dated Downloader and Player/Offline records plus Homepage research/spec were recovered into the hub.
- Important limitation: enumeration is complete at the branch/path level, but a full semantic/byte-for-byte comparison of every same-path file version across every historical branch has not yet been completed. The register preserves all branch names and HEAD SHAs so any remaining version conflict can be traced. Do not call this semantic deduplication fully closed yet.
