# Source Document Register

**Snapshot date:** 2026-12-12  
This register records source branches, document provenance, version comparisons and historical dispositions. A document copied into this folder retains its source content; the register records whether it is approved, draft, reference or historical.

## Current audit status — latest snapshot

- Branch/path inventory: 131 branches enumerated.
- Focused document-version comparison: 33 documentation-focused branches, 421 document-path occurrences, 322 exact blob matches and 99 byte-different occurrences.
- 15 distinct source documents with continuing historical value were archived; the archive contains 30 branch-variant snapshots.
- Current hub count: 157 Markdown-family files and 2 TXT reports.
- Full semantic comparison of all 99 byte-different occurrences is still OPEN. Do not describe those 99 occurrences as semantically reconciled.
- Conflict rule: the latest applicable explicit owner decision wins; for same-subject revisions, the latest verifiable revision is current. See 02_OWNER_DECISIONS.md.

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
- 157 Markdown-family files and 2 TXT reference reports are present under `docs/RAIN_PROJECT/` after the branch-version archive refresh.

## Important status distinctions

- PR #102, #103, #99 and #96 were observed open during the snapshot; their documents are not automatically approved.
- PR #105 and #106 were observed open Draft; their Core work is not merged into `main`.
- Browser native-feasibility docs are work-branch material and do not themselves authorize production B6 integration.
- Historical plans are retained for traceability and must not silently override Greenfield decisions.

## Coverage limitation

The repository contained 131 branches in the complete listing inspected on 2026-12-12. Recursive Git trees for all 131 branch HEADs were enumerated. The path filter included docs/ plus Markdown, MDX, RST, AsciiDoc, TXT, HTML, PDF, DOC, DOCX, ODT and RTF files and root README files. This is a complete branch/path inventory at that snapshot; it is not a claim that every distinct same-path revision has received a full semantic review.

Newly discovered branches or document paths created after this 2026-12-12 inventory must be added to the register and the appropriate subject/archive folder. Do not treat this historical instruction as evidence that the 131-branch inventory is still incomplete.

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

## Historical initial consolidation checkpoint — superseded

At this earlier checkpoint, the hub contained the Browser B0–B5 audit snapshot but the repository-wide branch inventory had not yet been completed. This checkpoint was superseded by the later `Full branch inventory pass`, `Complete branch reference inventory`, `Centralization verification`, and `Focused document-version comparison` sections below. The current inventory is 131 branches; the remaining open limitation is semantic comparison of the 99 byte-different occurrences, not branch enumeration.


## Full branch inventory pass — 2026-12-12

- GitHub branch listing returned **131 branches** across two pages at inventory time.
- Recursive Git tree enumeration was performed for the full branch list. Most older feature/fix/test/release branches contain repeated snapshots of the same legacy Browser plan, security checklist and UI/player documents. These repeated copies are not treated as separate authoritative specifications; the latest applicable document/evidence is selected, and unique dated/phase-specific records are preserved in the subject folders or archive.
- Additional unique Downloader records recovered from `feature/DEV-04-central-download-queue-uidt-20261207` are stored under `05_DOWNLOADER/BRANCH_RESEARCH/` and indexed in that folder's README.
- Phase 0 initialization records and Phase 1 product-requirements draft are preserved under `90_ARCHIVE/` with their draft/historical status; they do not supersede current owner decisions or Core fixed constraints.
- Historical branches with only README or exact repeated document snapshots do not create a new canonical copy. Their branch names and SHAs remain available in Git history and the source-branch inventory above.
- At this earlier pass, only branch/path enumeration had been completed. The later focused comparison section below supersedes the byte-comparison scope: 33 documentation-focused branches and 421 document-path occurrences were compared by blob identity. Full semantic review of the 99 byte-different occurrences remains open.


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
- 117 Markdown-family documents and 2 TXT reference reports are under `docs/RAIN_PROJECT/`.
- Five legacy documentation paths remain outside the hub as short redirect/pointer files only: `docs/CORE_PLAN.md`, `docs/RAIN_BROWSER_MASTER_PLAN.md`, `docs/WORK_ORDER_5.md`, `docs/modules/BROWSER_PLAN.md`, `docs/modules/browser/ARCHITECTURE.md`. Their full content is copied into the hub; the root `README.md` links to the Master Index and is intentionally retained.
- Branch enumeration: 131 refs; recursive trees were enumerated for all 131. Unique dated Downloader and Player/Offline records plus Homepage research/spec were recovered into the hub.
- Important limitation at the current snapshot: enumeration is complete at the branch/path level, and a focused blob-identity comparison covered 33 documentation-focused branches (421 occurrences; 322 exact matches; 99 byte-different occurrences). The full semantic comparison of those 99 occurrences remains open. Preserve branch names and HEAD SHAs so each revision can be traced.


## Additional unique documents centralized — 2026-12-12

The following distinct source documents/revisions were added to the hub. Exact blob content is preserved; the destination names identify their current or historical role.

| Central path | Source branch / path | Source blob SHA | Treatment |
|---|---|---|---|
| 04_BROWSER/ENGINE_RESEARCH.md | audit/browser-b0-b5-20261212: docs/modules/browser/ENGINE_RESEARCH.md | 44d6dc266a9b266d2f315adbab81215e4e8f8cc9 | Current B1 research snapshot |
| 04_BROWSER/SOURCE_REUSE_MANIFEST.md | audit/browser-b0-b5-20261212: docs/modules/browser/SOURCE_REUSE_MANIFEST.md | e8c67e30d65d70370d1081c475feb5e7a9eb547d | Current source disposition/gate snapshot |
| 90_ARCHIVE/HISTORICAL_GECKOVIEW_RESEARCH_20261209.md | audit/browser-b0-b5-20261212: docs/modules/browser/RESEARCH.md | 469c31a8798a452f8f0f86214439125ce0cd42fe | Explicitly superseded GeckoView option research |
| 04_BROWSER/INSEE_JSAPI_SMOKE_README_AUDIT_20261212.md | audit/browser-b0-b5-20261212: tools/native/insee-jsapi-smoke/README.md | 1747bde721c9b3e2edf86a6c326d2283bc77b403 | Native harness documentation |
| 04_BROWSER/ENGINE_RESEARCH_PRE_AUDIT_20261211.md | Pre-refresh hub snapshot: 04_BROWSER/ENGINE_RESEARCH.md | c5f6c33a822bc57222076e528381b1739f8c63ba | Historical prior version |
| 04_BROWSER/SOURCE_REUSE_MANIFEST_PRE_AUDIT_20261211.md | Pre-refresh hub snapshot: 04_BROWSER/SOURCE_REUSE_MANIFEST.md | 844729ac0da961865a4ff291774e09cbc6425663 | Historical prior version |
| 05_DOWNLOADER/BRANCH_RESEARCH/PHASE-6-INTEGRATION-QA-PLAN-OPAQUE-ORIGIN-REVISION.md | feature/DEV-04-opaque-origin-mutation-20261208: docs/research/PHASE-6-INTEGRATION-QA-PLAN-2026-12-08.md | 665bc29749b5088bb943100a96c3e65db3493ff1 | Later QA-plan revision; not evidence that Phase 6 passed |
| 90_ARCHIVE/LEGACY_FFMPEG_SOURCE_RELINK_GUIDE.md | docs/all-video-downloader-reference: docs/FFMPEG_SOURCE_RELINK_GUIDE.md | 3102a346784f9724e9fafc944d627e980926ffc1 | Historical build/licensing reference |
| 90_ARCHIVE/LEGACY_PHASE2_VIDEO_OFFLINE_DOWNLOAD_ADDENDUM.md | docs/phase2-video-offline-download: docs/PHASE2_VIDEO_OFFLINE_DOWNLOAD_ADDENDUM.md | 0b4d01f06417936d45ac85a42a80ed231bdd34c0 | Historical Phase 2 addendum |
| 90_ARCHIVE/LEGACY_CORE_PLAN_TEARDOWN_DRAFT.md | feature/core-s05-teardown: docs/CORE_PLAN.md | 510e14561ad6c59e962fb23f8ff5d3dbe590eaf5 | Historical Core teardown draft |
| 90_ARCHIVE/LEGACY_DOWNLOADER_REFERENCE_ANALYSIS.md | docs/all-video-downloader-reference: docs/research/all-video-downloader-reference/ANALYSIS.md | faa238174ebacc0480564e944863d476efbc914c | Historical static analysis |
| 90_ARCHIVE/LEGACY_DOWNLOADER_REFERENCE_README.md | docs/all-video-downloader-reference: docs/research/all-video-downloader-reference/README.md | 69c0c61beef1e46bac1aeb230faf3e1c8a9c39ff | Historical research index |
| 90_ARCHIVE/LEGACY_BROWSERACTIVITY_REPORT.txt | docs/all-video-downloader-reference: docs/research/all-video-downloader-reference/BrowserActivity-Report.txt | 1eb0fccfbe7e075945d2f03658b68b0ce17c9603 | Historical static report |
| 90_ARCHIVE/LEGACY_THEMABLE_BROWSERACTIVITY_REPORT.txt | docs/all-video-downloader-reference: docs/research/all-video-downloader-reference/ThemableBrowserActivity-Report.txt | ba713ccce8533ed260b03455c129ad2b3e4b8c64 | Historical static report |
| 90_ARCHIVE/LEGACY_RAIN_WORKING_RULES_AND_TRACKING.md | docs/all-video-downloader-reference: docs/RAIN_WORKING_RULES_AND_TRACKING.md | babbdbb654d3115b28d925ebf9cfae2bf3f053d4 | Historical project rules snapshot |
| 90_ARCHIVE/LEGACY_CURRENT_PROJECT_HANDOFF_2026-12-01.md | docs/rain-player-maximum-native-playback-plan-2026-12-03: docs/CURRENT_PROJECT_HANDOFF_2026-12-01.md | 7bb26bcb8c0e3493720967f1b3816c714c3ae874 | Historical handoff snapshot |

## PR inventory verification

The PR listing was checked across both pagination pages: 109 PRs total, 8 open at the time of the check (#109, #106, #105, #104, #103, #102, #99, #96). The second page contained no open PRs. No PR state was changed.

## Documentation file-type coverage

The 131 recursive branch trees were filtered for docs/ plus Markdown, MDX, RST, AsciiDoc, TXT, HTML, PDF, DOC, DOCX, ODT and RTF documents, and root README files. Two distinct TXT decompilation reports were recovered and centralized. No non-Markdown office/PDF documents were identified by this filter at the inventory snapshot.

## Version reconciliation status

At this historical checkpoint, branch/path enumeration was complete and exact blob IDs were used to avoid recopying byte-identical copies. Later focused comparisons and archive additions are recorded below. The semantic review of all 99 byte-different occurrences remains open.


## Additional historical branch variants recovered — 2026-12-12

These are superseded branch-specific snapshots retained for provenance. They do not replace the current canonical plans.

| Central path | Source branch / path | Source blob SHA | Treatment |
|---|---|---|---|
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_MASTER_PLAN_FULL_POTENTIAL_DOWNLOAD.md | docs/full-potential-download-master-plan: docs/RAIN_BROWSER_MASTER_PLAN.md | 5c483c6ea80e39aa6d5e8c23c077f6ade269c1cd | Historical Downloader/master-plan variant |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_MASTER_PLAN_UPDATE_PROCESS.md | docs/new-master-plan-and-update-process: docs/RAIN_BROWSER_MASTER_PLAN.md | 550039cc6714324777d4ad703751e7d90dd77928 | Historical update-process/master-plan variant |
| 90_ARCHIVE/BRANCH_VARIANTS/PRIVATE_BROWSING_PHASE2_M0_M4_TRACKER.md | docs/private-browsing-phase2-m0-m4-plan: docs/PHASE1_60_DAY_TRACKER.md | 0668b7db0866744912b3904ae08a73796201b3a7 | Historical private-browsing planning tracker |
| 90_ARCHIVE/BRANCH_VARIANTS/PRIVATE_BROWSING_PHASE2_M0_M4_PLAN.md | docs/private-browsing-phase2-m0-m4-plan: docs/RAIN_BROWSER_PLAN_V3.md | 2f15acba9e9eaff0d6247fdabccd07a3d8a892c9 | Historical private-browsing plan variant |
| 90_ARCHIVE/BRANCH_VARIANTS/PRIVATE_BROWSING_PHASE2_TRACKER.md | docs/private-browsing-phase2-plan: docs/PHASE1_60_DAY_TRACKER.md | 204f3ed70a06cfea1c164f86577f57b97800c8d1 | Historical private-browsing tracker |
| 90_ARCHIVE/BRANCH_VARIANTS/PRIVATE_BROWSING_PHASE2_PLAN.md | docs/private-browsing-phase2-plan: docs/RAIN_BROWSER_PLAN_V3.md | 843cae2ec25e37276e19e03ee96a3fb243f0e5fc | Historical private-browsing plan |
| 90_ARCHIVE/BRANCH_VARIANTS/PHASE2_VIDEO_OFFLINE_DOWNLOAD_EXECUTION_VIDEO_FIT_FILL.md | docs/improvement-1-video-fit-fill: docs/PHASE2_VIDEO_OFFLINE_DOWNLOAD_EXECUTION.md | 9b6e080f44d2a43cc28389896592d3debd2fe822 | Historical implementation/acceptance variant |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_PLAN_V3_VIDEO_FIT_FILL.md | docs/improvement-1-video-fit-fill: docs/RAIN_BROWSER_PLAN_V3.md | 1c9dfaa011d5f35f0384455e6662f371a2f636a5 | Historical Browser plan variant |

These revisions are stored separately because they are distinct blob contents. The current Master Index and subject READMEs continue to define which documents are authoritative.


## Additional 0.1.7 handoff/UI branch snapshots — 2026-12-12

| Central path | Source branch / path | Source blob SHA | Treatment |
|---|---|---|---|
| 90_ARCHIVE/BRANCH_VARIANTS/CURRENT_PROJECT_HANDOFF_0.1.7.md | docs/project-handoff-status-0.1.7-2026-12-01: docs/CURRENT_PROJECT_HANDOFF_2026-12-01.md | 6f50a9187b0bbea22c396691819c97cc7a782be3 | Historical 0.1.7 handoff |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN_0.1.7.md | docs/project-handoff-status-0.1.7-2026-12-01: docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md | 7ce86d5d2293c97e56a7debecdb71c964834aa3c | Historical 0.1.7 UI plan |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_NEON_CYBERPUNK_UI_SPEC_0.1.7.md | docs/project-handoff-status-0.1.7-2026-12-01: docs/RAIN_NEON_CYBERPUNK_UI_SPEC.md | a99578c88fca746c1bb9ea1ebbece250c8dbb0f4 | Historical 0.1.7 UI theme spec |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_OFFLINE_VIDEO_PLAN_0.1.7.md | docs/project-handoff-status-0.1.7-2026-12-01: docs/RAIN_OFFLINE_VIDEO_PLAN.md | 76b4cfd3dac52661f469ea55dc035e07a3c9d17e | Historical 0.1.7 Offline plan |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_VIDEO_PLAYER_SPEC_0.1.7.md | docs/project-handoff-status-0.1.7-2026-12-01: docs/RAIN_VIDEO_PLAYER_SPEC.md | d1382836a333f2d51c33132e917cc9750ae20ea9 | Historical 0.1.7 Player spec |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_WORKING_RULES_AND_TRACKING_0.1.7.md | docs/project-handoff-status-0.1.7-2026-12-01: docs/RAIN_WORKING_RULES_AND_TRACKING.md | 955d11069d67caff82c9cb5b20138c08d20a5c63 | Historical 0.1.7 project tracking rules |
| 90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_PLAN_V3_PROJECT_OVERVIEW_SUPPLEMENT.md | docs/plan-supplement-project-overview: docs/RAIN_BROWSER_PLAN_V3.md | fef180a8eb2dcc7d3f15360e74f23f7ae88e8872 | Historical project-overview supplement |


## Cross-check of additional documentation-focused branches — 2026-12-12

A second content-addressed check compared the 9 documentation branches listed below with the current hub tree:
- docs/rain-player-eight-method-pipeline
- docs/rain-player-maximum-native-playback-plan-2026-12-03
- docs/record-pr78-post-merge-ci-20261201
- docs/record-pr79-build874-20261201
- docs/report-pr85-ui-2026-12-01
- docs/tracker-browser-tabs-pass-20261129
- docs/ui-0.1.8-merge-status-2026-12-01
- docs/update-approval-and-0.1.8-handoff
- docs/update-policy-auto-update-20261129

The comparison found 112 documentation-path occurrences, 41 exact blob matches already present in the hub, and 33 distinct blob variants not byte-identical to a hub file. The unmatched set consists primarily of older same-path README, UI, Player/Offline, update-policy and handoff revisions for which the hub already has a later/current subject document. These were not copied as parallel current specifications. The Phase 6 consolidated verification checklist (blob 3e4913ece9449763b1ef34394945ffb14911f70a) had no current equivalent and has now been preserved as a clearly historical PR #87-era checklist at 90_ARCHIVE/LEGACY_PHASE6_VERIFICATION_CHECKLIST_PR87.md.

This earlier pass was a content-addressed/path comparison, not a complete semantic review of all 33 older variants. The later focused comparison summary below supersedes its counts. Original branches remain intact; the full semantic review of the 99 byte-different occurrences remains open.


## Additional Dec 4–11 continuity and pre-update snapshots — 2026-12-12

| Central path | Source branch / path | Source blob SHA | Treatment |
|---|---|---|---|
| 90_ARCHIVE/LEGACY_RAIN_BROWSER_DOWNLOAD_REPAIR_MASTER_PLAN_20261206.md | docs/download-system-repair-roadmap-20261206: docs/RAIN_BROWSER_MASTER_PLAN.md | 158ca5c72c5a7088b20a9a202fe6a7b469baa129 | Historical Downloader repair master plan; does not override Greenfield Browser-first sequence |
| 90_ARCHIVE/LEGACY_CURRENT_PROJECT_HANDOFF_PREUPDATE_20261204.md | docs/pre-update-readiness-2026-12-04: docs/CURRENT_PROJECT_HANDOFF_2026-12-01.md | bb3ba9162c5afdb9983c091b1a1ea74a9b0a9d84 | Historical 0.1.8-era handoff |
| 90_ARCHIVE/LEGACY_PHASE6_VERIFICATION_CHECKLIST_PREUPDATE_20261204.md | docs/pre-update-readiness-2026-12-04: docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md | bbb82aba1e5e5ae117900a4843681031ca68d983 | Later legacy physical-device checklist; old versionName/versionCode gates are historical |
| 90_ARCHIVE/LEGACY_CORE_PLAN_CONTINUITY_20261211.md | docs/project-continuity-system-20261211: docs/CORE_PLAN.md | 0556444ed3feb579028e357e5f0d45d24ac66c88 | Historical Core work plan snapshot; current owner decisions and Core README take precedence |
| 90_ARCHIVE/LEGACY_RAIN_BROWSER_PLAN_V3_PRIVATE_BROWSING_20261126.md | docs/private-browsing-rebuild-plan: docs/RAIN_BROWSER_PLAN_V3.md | 89ff7fc09eea09d6441757a0e70d3f3ef891b436 | Historical product/private-browsing specification |

## Further documentation-branch reconciliation — 2026-12-12

Seven documentation branches were compared against the hub tree: 185 document-path occurrences were checked; 162 were exact blob matches already in the hub. The remaining 21 unique blobs include old README variants, superseded same-path UI/player/security documents, and the five unique source documents listed above. The current hub's newer canonical UI/player/update-policy documents remain authoritative; the five unique continuity/pre-update/Downloader/private-browsing documents are now archived. This earlier seven-branch checkpoint is superseded by the later 33-branch / 421-occurrence comparison summary. The full semantic review of the 99 byte-different occurrences remains open.


## DEV-04 master-plan source recovered — 2026-12-12

| Central path | Source branch / path | Source blob SHA | Treatment |
|---|---|---|---|
| 05_DOWNLOADER/BRANCH_RESEARCH/RAIN_BROWSER_MASTER_PLAN_DEV04_20261208.md | feature/DEV-04-central-download-queue-uidt-20261207: docs/RAIN_BROWSER_MASTER_PLAN.md | bb0929596e71859042dffc8b0d84b24cedbeb4b5 | Latest recovered legacy Full-Potential Download master-plan snapshot; reference only, not current Greenfield authorization |

The DEV-04 branch also contains the Phase 3–6 research/spec records already copied under 05_DOWNLOADER/BRANCH_RESEARCH. The DEV-04 master plan was missing from the initial subject-folder migration and is now included. Earlier DEV-01/02/03 master-plan variants are superseded by this DEV-04 snapshot and are not copied as parallel current plans.


## Explicit resolution of legacy retention conflict — 2026-12-12

The historical Phase 2 Video Offline Foundation source (phase2/video-offline-foundation, blob ecf412663cd6ac8302b8532881b1a0a9dedb9116) describes a 30-day retention window. The current Owner Decisions file (02_OWNER_DECISIONS.md) sets offline-data cleanup at approximately 24 hours where appropriate, not indefinite retention. The Phase 2 30-day statement is therefore historical/superseded and must not be used as the current implementation requirement. The original source record is preserved unchanged for provenance.


## Additional early Core, Browser and Offline source snapshots — 2026-12-12

| Central path | Source branch / path | Source blob SHA | Treatment |
|---|---|---|---|
| 90_ARCHIVE/LEGACY_CORE_PLAN_PRE_CORE_0.1.9.md | legacy/pre-core-0.1.9: docs/CORE_PLAN.md | 8625b5e4c19b1ef99aed0425976c3f73e4e7863d | Pre-rewrite Core plan; superseded by current Core plan and owner decisions |
| 90_ARCHIVE/LEGACY_RAIN_BROWSER_MASTER_PLAN_PHASE1_DRAFT.md | phase1/product-requirements-draft-20261208: docs/RAIN_BROWSER_MASTER_PLAN.md | f0e9d5ab807bdb016a54d6a01aecc913452efdff | Early 1.0.0 Greenfield product draft; later subject plans and owner decisions take precedence |
| 90_ARCHIVE/LEGACY_PHASE2_VIDEO_OFFLINE_FOUNDATION_FULL.md | phase2/video-offline-foundation: docs/PHASE2_VIDEO_OFFLINE_FOUNDATION.md | ecf412663cd6ac8302b8532881b1a0a9dedb9116 | Full historical Phase 2 foundation source; contains the superseded 30-day retention rule |

These three distinct source blobs were not byte-identical to the existing hub copies and are now preserved unchanged as historical records.


## Consolidation closure — current-document scope

**Status:** COMPLETE for current and unique project documentation centralization on docs/rain-project-hub-20261212.

- 131 branch heads were inventoried.
- 33 documentation-focused source branches and 98 other branches were checked by documentation path and blob identity.
- At this earlier checkpoint, the hub contained 142 Markdown-family files and 2 TXT reports; subsequent archive additions raised the final documented hub count to 157 Markdown-family files and 2 TXT reports.
- All current subject areas have one canonical entry point in 00_MASTER_INDEX.md.
- Five old documentation paths outside the hub are pointer-only stubs; root README.md remains the repository landing page.
- Exact duplicate blobs are stored once. Distinct source documents with continuing historical/reference value are archived.
- Superseded same-path historical variants are not copied as competing current documents; original source branches remain intact and are traceable from this register.
- This closure does not claim a line-by-line semantic merge of every byte-different historical revision. That historical limitation is explicit and does not block handoff of the current canonical documents.
- PR #109 remains Draft and unmerged; owner/PM approval is required before merge. No main/source/release changes were made.


## Focused document-version comparison — 2026-12-12

The complete branch/path inventory identified **33 documentation-focused branches** within the 131-branch repository inventory. A second content-addressed comparison was run against the current hub tree for all 33 of those branches:

- Documentation-path occurrences compared: **421**.
- Exact source-blob matches already present in the hub: **322**.
- Byte-different source occurrences: **99**. These are historical revisions, not 99 separate current requirements.
- **15 distinct historical/source documents** with continuing reference value were copied unchanged into `90_ARCHIVE/BRANCH_VARIANTS/`. The archive now contains 30 branch-variant snapshots in total.
- Older same-path variants that are superseded by a later snapshot are not promoted to current specifications. Their source branches and exact HEAD SHAs remain in the complete branch inventory above.
- The focused comparison is content-addressed/path-level reconciliation. It is not a line-by-line semantic merge of all 99 byte-different occurrences. No historical revision is allowed to override current Owner Decisions or the current Greenfield module plans.

### 15 additional archived source documents

| Central archive path | Source branch | Source path | Source blob SHA | Disposition |
|---|---|---|---|---|
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN__e3a66f28.md` | `docs/rain-player-maximum-native-playback-plan-2026-12-03` | `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md` | `e3a66f280262671596aa630babae53ca57aa369a` | Historical 0.1.7 menu tracker |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC__d2a13cdb.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_BROWSER_CHROME_LIKE_MENU_TECHNICAL_SPEC_DRAFT.md` | `d2a13cdb356d61999c0de1ccbf60498024b71146` | Historical approved-scope technical spec |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_UPDATE_RULES__aa97a523.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_BROWSER_UPDATE_RULES_SIMPLE.md` | `aa97a5231a03c7cf6496f3bfaa5cf6e8d408b4b5` | Historical updater policy; fixed constraints remain in Owner Decisions |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_NEON_CYBERPUNK_UI_SPEC__3e744c35.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_NEON_CYBERPUNK_UI_SPEC.md` | `3e744c35d427de0c938b868ee4e7b9ec080812e3` | Historical UI specification |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_OFFLINE_VIDEO_PLAN__a1f5fa56.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_OFFLINE_VIDEO_PLAN.md` | `a1f5fa567bf17a823c9d113c678ca118c3941dfc` | Historical Offline Video tracker |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC__ff81b476.md` | `docs/rain-player-maximum-native-playback-plan-2026-12-03` | `docs/RAIN_PLAYER_EIGHT_METHOD_PIPELINE_SPEC.md` | `ff81b476b1c44a7f88c75e84e261a096415950a6` | Historical Player pipeline proposal |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_SEARCH_HOMEPAGE_SPEC__0b16f792.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_SEARCH_HOMEPAGE_SPEC.md` | `0b16f792b9424dcaac5aa2d4d132db06ec4c1bec` | Superseded homepage specification |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_VIDEO_PLAYER_SPEC__58bf0e1f.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_VIDEO_PLAYER_SPEC.md` | `58bf0e1f35874f9fb5cd9d4505cdb479f3bae8cd` | Historical Player specification |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_WORKING_RULES_AND_TRACKING__17628d11.md` | `docs/update-approval-and-0.1.8-handoff` | `docs/RAIN_WORKING_RULES_AND_TRACKING.md` | `17628d1119dfa985fd6dd766946e143c620508eb` | Historical working agreement |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER__0c7e4f25.md` | `docs/rain-player-maximum-native-playback-plan-2026-12-03` | `docs/RAIN_PLAYER_MAXIMUM_NATIVE_PLAYBACK_TRACKER.md` | `0c7e4f251b9cfd2593a40fad280e8e994d849602` | Historical Player progress tracker |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_PHASE6_VERIFICATION_CHECKLIST__6105cbd0.md` | `docs/ui-0.1.8-merge-status-2026-12-01` | `docs/RAIN_PHASE_6_VERIFICATION_CHECKLIST.md` | `6105cbd01daf819ad09773c5b1bfbb4b571e2fea` | Historical physical-device acceptance checklist |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_PLAN_V3__80215b5f.md` | `docs/tracker-browser-tabs-pass-20261129` | `docs/RAIN_BROWSER_PLAN_V3.md` | `80215b5f0a0ee2871395eab16a75637315e0b16a` | Superseded legacy product plan |
| `90_ARCHIVE/BRANCH_VARIANTS/ANDROID_RELEASE_SOURCE_ASSETS_IMPACT_REPORT__678e2bd4.md` | `docs/post-pr87-merge-license-audit-2026-12-02` | `docs/ANDROID_RELEASE_SOURCE_ASSETS_IMPACT_REPORT_2026-12-02.md` | `678e2bd4197fef9019cfd2a9cfd46ad6bf4d35eb` | Historical release/source-assets impact assessment |
| `90_ARCHIVE/BRANCH_VARIANTS/PHASE2_VIDEO_OFFLINE_DOWNLOAD_EXECUTION__94c45fb0.md` | `docs/replace-main-plan-with-approved-baseline` | `docs/PHASE2_VIDEO_OFFLINE_DOWNLOAD_EXECUTION.md` | `94c45fb03edb3b47ab874230b8b83de9efd9b872` | Historical Phase 2 execution plan |
| `90_ARCHIVE/BRANCH_VARIANTS/RAIN_BROWSER_PLAN_V3_2__d8792da1.md` | `docs/phase-1-6-replan` | `docs/RAIN_BROWSER_PLAN_V3.md` | `d8792da1d79ab9b94e4cb203b60a33abb46dd919` | Superseded v3.2 product plan |

### Current Browser document precedence

The `docs/browser-documentation-realignment-20261212` branch was also compared. Its Browser plan, Browser README and project handoff are earlier snapshots than the corresponding `audit/browser-b0-b5-20261212` documents. The audit branch commit is dated 2026-12-12 06:12:00Z, after the alignment branch's 06:10:05Z handoff update, and contains the additional malformed-CSS test correction note. The hub therefore retains the audit-branch Browser plan/handoff/index snapshots as the later source. The CSS test correction remains explicitly unvalidated by CI.


## Project-wide document precedence rule — 2026-12-12

The owner explicitly confirmed: when RAIN documents conflict, the latest version wins. Apply this rule across all modules and project areas:

1. The latest applicable explicit owner decision takes precedence over earlier decisions and documents.
2. Among revisions for the same subject, use the latest verifiable commit/update chronology as the current reference. Do not leave an older conflicting revision presented as current.
3. Preserve useful superseded revisions in the Archive or their original branches with source branch, commit/blob SHA, date and a clear HISTORICAL / SUPERSEDED label.
4. A newer draft remains a draft. Recency selects the latest revision; it does not approve implementation, merge a PR, pass a test gate or authorize a release.
5. Protected fixed constraints remain unchanged unless the owner explicitly changes them.
6. Update the Master Index, subject README, Work Status and Handoff whenever the current reference changes.

This policy is authoritative through 02_OWNER_DECISIONS.md and is summarized in 00_MASTER_INDEX.md. The 99 byte-different historical document occurrences remain subject to the explicitly recorded semantic-review limitation; their status must not be described as semantically reconciled until that review is completed.
