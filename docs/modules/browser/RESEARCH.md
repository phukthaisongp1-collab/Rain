# Historical Research: GeckoView and Firefox Feature Reference

> **HISTORICAL / SUPERSEDED — 2026-12-09.** The owner has since directed RAIN to build its own Browser Engine. This document is retained only as historical research about the earlier GeckoView option. GeckoView is not the active Engine target, and the candidate dependency below is not approved or added. The current Browser document map and status authority are in [README.md](README.md).

- Project: RAIN Browser (SPEC-01)
- Research date: 2026-12-09
- Historical branch: `feature/browser-firefox-parity`
- Status: HISTORICAL / NOT ACTIVE
- No application source, Gradle files, manifest, workflow, scripts, signing, updater, or release configuration was changed by the original research.

## Historical conclusion

The earlier proposal was to use GeckoView ARM64 stable as an engine dependency and write a RAIN-owned browser layer around it. That proposal is superseded by the owner's latest decision to create a RAIN-owned Engine from independent implementation after deep Firefox study.

For the active direction, see:
- [ENGINE_RESEARCH.md](ENGINE_RESEARCH.md)
- [ARCHITECTURE.md](ARCHITECTURE.md)
- [BROWSER_PLAN.md](../BROWSER_PLAN.md)

The original GeckoView candidate details, artifact uncertainties, license notes and Firefox feature inventory remain below as historical evidence. They must not be treated as active dependency approval.


---

# B1 Research: GeckoView and Firefox Feature Reference

- Project: RAIN Browser (SPEC-01)
- Research date: 2026-12-09
- Branch: `feature/browser-firefox-parity`
- Status: REVIEW — research prepared; dependency approval and a few artifact-level checks remain
- Scope: research only. No application source, Gradle files, manifest, workflow, scripts, signing, updater, or release configuration changed.

## 1. Product target and reference material

The owner approved a long-term target of matching Firefox for Android as closely as practical across UI, UX, feature behavior, and internal browser capabilities, while implementing RAIN's own code and visual identity. Firefox is a reference for behavior and capability, not a codebase to copy.

### Reference archive inspected

Library file: `Firefox-Research-Full.zip` (179,759,155 bytes).

Its own `README-Research.txt` identifies the package as Firefox for Android 161.0.1, application ID `org.mozilla.firefox`, versionCode `2016199487`. The archive contains original base/split APKs, JADX output, resources, and feature/class inventories.

Archive metadata reports:
- Firefox version: 161.0.1
- minSdk: 32; targetSdk: 37; compileSdk: 37
- 24,268 Java source outputs; 4,149 resource files
- 5,608 Mozilla source outputs
- 462 RAIN-relevant class candidates; 300 feature-class candidates
- JADX reported 358 decompilation errors; extracted code may be incomplete or inaccurate
- base APK approximately 68 MB; arm64 split approximately 197 MB

The inventory is useful to identify feature areas and locate concepts for further study. It is not proof of runtime behavior. Decompiled source, APK resources, layouts, icons, strings, images, and other assets must not be copied or adapted into RAIN. Do not commit this archive or any Firefox APK to the repository.

The current public Firefox for Android release found during this research is 162.0, first offered on 2026-12-08. The archive remains a 161.0.1 snapshot, so the archive inventory must be cross-checked against current release notes and current official documentation.

## 2. Firefox capability inventory — initial parity map

This is an initial inventory for planning, not a claim that RAIN implements these capabilities. Each item must later be classified as Browser-owned, another RAIN module, a shared Core service, optional, or out of scope for a documented reason.

### A. Browser shell and UI/UX
- Home/start page, top sites/shortcuts, recent visits, recent tabs, bookmarks, collections, and configurable home content
- Address/awesome bar, URL editing, search suggestions, recent searches, search engine selection, voice/image/private search entry points
- Navigation toolbar, configurable top/bottom toolbar placement, progress/loading state, tab counter, browser menu, page-specific menu, contextual/long-press menus
- Tabs tray, regular/private tabs, inactive tabs, recently closed tabs, tab groups, group strip, synced tabs
- Responsive page layouts, light/dark/system theme, wallpaper/home customization, localization, accessibility, onboarding and in-app help
- Widgets, app shortcuts, intents/app links, share sheet, external-app handoff

### B. Page navigation and content actions
- Back/forward/reload/stop, redirect and external-link handling, desktop-site mode, find-in-page, text selection and copy/share
- Error pages, offline/network error handling, certificate/trust information, page information, site identity indicators
- Reader mode, save/print to PDF, print, add to home screen, add to shortcuts/collections, share page/link
- Page translation and listen/read-aloud entry points (coordinate with separate RAIN modules)
- PDF viewing and document handling
- Pull-to-refresh and fullscreen/custom-view behavior

### C. Privacy, security, and permissions
- Private browsing, private-tab separation and optional biometric/app-lock protection
- Tracking protection controls, tracker/fingerprinting protection, cookie isolation/protection, privacy dashboard/report
- Per-site permissions and permission prompts (camera, microphone, location, notifications, local network/device access, storage and related web capabilities)
- DNS-over-HTTPS and exception management
- Clear browsing data controls, secure connection/certificate trust UI
- Password/autofill protections and biometric confirmation where applicable
- Safe defaults, permission revocation, and explicit handling of dangerous Android permissions

### D. Personal data and browser library
- History, date grouping, search and deletion
- Bookmarks, folders, editing/importing, recently closed tabs
- Downloads list/status/open/share/delete and download notifications (actual download execution belongs to Downloader module in RAIN)
- Saved pages/offline content (storage belongs to Offline module in RAIN)
- Password manager, passkeys/credential integration, addresses and payment-card autofill (subject to privacy/security review)
- Collections and saved tab groups
- Backup/sync/account features are optional future decisions, not assumed requirements

### E. Extensions and customization
- WebExtensions installation, enable/disable/remove/update, extension prompts and permission review
- Extension toolbar actions, context menus, tab APIs, private-browsing policy and content-blocking extensions
- Add-on discovery/management and extension compatibility limits
- Browser settings, search settings, appearance, privacy, site permissions, downloads and advanced settings
- Advanced configuration/debugging features only after separate product/security decisions

### F. Media and device integration
- Media detection and metadata/state signals, media-session controls, background playback integration, fullscreen and picture-in-picture
- File/resource handoff to Downloader; playback handoff to Player; page/content handoff to Offline, Translate, TTS, and future modules
- Camera/microphone selection and web media permission flow
- QR scanning, share, print, Android credential/autofill, notifications and external intents where approved

### G. Newer/optional Firefox capabilities to assess separately
- Tab groups and save-link-to-tab-group flows
- AI/page summaries and AI controls
- VPN/IP protection and other network services
- Sponsored/recommended content and remote content services
- Mozilla account sync, remote tabs and cross-device state
- Experiments, telemetry, crash reporting, and remote configuration

These newer/service-backed capabilities are not automatically approved for RAIN. In particular, do not include Glean, Nimbus, Adjust, Sentry, analytics/telemetry, advertising identifiers, or user-data transmission. Any remote service, account, VPN, AI, or recommendation feature needs its own privacy, cost, legal, and owner decision.

## 3. Initial feature ownership and module interoperability

Browser owns navigation context, browser UI, tabs, engine lifecycle, browser state, page-level actions, and the browser-side discovery of web resources. Browser must not absorb the implementation responsibilities of other RAIN modules.

Initial examples (not a closed list):
- Downloader: Browser publishes a typed resource/download-intent event after user intent or agreed policy; Downloader owns transfer, queue, storage, resume, and notifications.
- Player: Browser publishes media/page context; Player owns playback UI, queue, and player lifecycle.
- Offline: Browser publishes a save-page/content request; Offline owns capture, storage, indexing, and retention.
- Translate: Browser publishes page/translation context; Translate owns translation processing and UI.
- TTS: Browser publishes selected/page text context; TTS owns speech synthesis and playback.

Future modules must be discoverable through Core contracts and the Message Bus without Browser importing or naming their implementation classes. Messages must be versioned/typed, capability-oriented, and safe when no receiver is installed or active. Never send Cookie, Authorization, Token, Referer, request headers, or other credentials through Core messages. Keep Browser's internal event model separate from public inter-module messages; only publish the minimum safe fields.

Potential message families for future contract design (not implementation in B1): `OpenUrlRequest`, `SearchRequest`, `MediaDetected`, `ExternalResourceRequested`, `PageContextAvailable`, `SavePageRequested`, and generic capability/action result events. Exact schemas and permissions belong to a later approved contract step.

## 4. GeckoView candidate

### Proposed single production dependency

| Item | Research result |
|---|---|
| Group | `org.mozilla.geckoview` |
| Artifact candidate | `geckoview-arm64-v8a` |
| Candidate version | `162.0.20261204170453` |
| Candidate coordinate | `org.mozilla.geckoview:geckoview-arm64-v8a:162.0.20261204170453` |
| Repository | `https://maven.mozilla.org/maven2/` |
| Release alignment | Firefox for Android 162.0 Release, 2026-12-08 |
| Reported AAR download size | 89.7 MB (third-party Maven index; not final APK/install size) |
| Reported license | Mozilla Public License 2.0 (MPL-2.0) |
| ABI | arm64-v8a only, matching the existing project constraint |

The exact coordinate/version and AAR size were found in a Maven artifact index that identifies Mozilla as publisher and the Mozilla Maven repository as the artifact source. Mozilla's official consumer guide confirms the official Maven repository, Stable/Beta/Nightly channels, and Java 17 requirement. Direct access to the Maven metadata/POM was unavailable in this research environment; therefore the artifact must still be resolved from the official Maven repository and its POM/AAR inspected before dependency approval or implementation. Treat the coordinate as a candidate, not yet an approved dependency.

Do not use Nightly or Beta for production. The current GeckoView central Javadoc is for a newer development build (164) and must not be treated as proof that every API exists in stable 162. Before implementation, verify every used API against the exact approved 162 artifact/Javadoc and changelog.

### GeckoView API capability areas to map

Official GeckoView documentation describes:
- `GeckoRuntime`: process-level engine initialization/configuration
- `GeckoSession`: one web-content session; navigation, delegates, state and page interaction
- `GeckoView`: Android view that renders a session
- Navigation, progress, content, permission, prompt, media, history, selection, print and picture-in-picture delegate surfaces
- WebExtension controllers and extension lifecycle/permission/download callbacks
- PDF save/print and page interaction capabilities

These APIs are engine capabilities, not a complete browser product. RAIN must implement its own tab/state model, UI, menus, settings, storage policies, permission UX, browser history/bookmarks, extensions management, and Core module integration.

## 5. Android Components assessment

Owner decision dated 2026-12-08: use a thin RAIN-owned layer over GeckoView; do not adopt Mozilla Android Components as a complete framework.

Components identified in Mozilla's Android Components documentation include browser-state, browser-engine/engine-gecko, browser-toolbar, browser-domains, browser-errorpages, browser-search, browser-tabstray, browser-menu, session-storage, autocomplete, colors, fonts and icons.

Recommendation: do not add these as dependencies in B1. Use their public documentation and conceptual component boundaries as research references only. RAIN will implement its own equivalents in the approved four-layer architecture (UI, state/tabs, engine interface, engine/gecko). Any individual Mozilla component would require a new owner decision and license/dependency review; the current approved direction does not need them.

## 6. Platform/build compatibility findings

### Existing RAIN project (verified from branch source files)
- Android Gradle Plugin: 9.5.2
- Gradle wrapper: 9.6.0
- Kotlin: 2.2.10
- compileSdk: 36
- minSdk: 36
- targetSdk: 36
- Java source/target compatibility: 17
- Kotlin JVM toolchain: 17
- Unit-test Java launcher: 21
- CI currently sets up JDK 17

### GeckoView requirements from official consumer documentation
- Java 17 APIs are required; configure Java source/target compatibility as 17. This matches the existing app compile settings.
- Mozilla's consumer guide does not specify a minimum Gradle or Android Gradle Plugin version.
- Current official consumer guide does not state the minimum Android API level in the retrieved page.
- The inspected Firefox 161.0.1 APK declares minSdk 32, targetSdk 37, compileSdk 37. This is Firefox app metadata, not proof of GeckoView AAR minSdk.
- An older Mozilla GeckoView wiki lists Android 8.0/API 26, but that is historical documentation and is not accepted as the current artifact's authoritative minimum.

Before approval, inspect the exact 162 AAR/POM manifest metadata and resolve it with the existing AGP 9.5.2 / Gradle 9.6.0 toolchain in a controlled build. Do not alter the toolchain to make the dependency work without a separate owner decision. RAIN's current minSdk 36 is already higher than the Firefox 161 APK's declared minSdk 32, but compatibility with GeckoView 162 still requires artifact-level verification.

## 7. Size and release impact

- Candidate AAR download size reported by the Maven index: 89.7 MB.
- This is not the incremental installed size, APK size, app bundle size, or compressed update size.
- Actual impact must be measured only after the owner approves the dependency and B3 builds the candidate on the existing arm64-only configuration.
- Record before/after debug APK size, release/candidate size only when separately approved, build duration, dependency tree, native library contents and ABI filters.
- GeckoView is self-contained and bundled with the app; unlike Android System WebView it increases app package size. Do not imply that it is a small dependency.

No APK, candidate build, version bump, release, updater change, signing change, workflow change, or manifest permission change is authorized by B1.

## 8. Privacy, permissions, telemetry, and license review

- Do not include Glean, Nimbus, Adjust, Sentry, analytics, advertising identifiers, remote experiments, or telemetry SDKs.
- Do not add Mozilla account, sync, Pocket, Contile, VPN/IP protection, AI services, remote recommendation services, or other network service integrations without a separate owner decision and privacy/cost review.
- GeckoView itself exposes runtime settings and delegate APIs; audit all defaults and any network/crash-reporting behavior of the exact approved artifact before shipping. Disable any optional data collection that can be disabled without breaking engine security/update needs; report anything that cannot be disabled rather than silently accepting it.
- GeckoView candidate is reported as MPL-2.0. Preserve required license notices and source-disclosure obligations for any modified MPL-covered files. Do not copy decompiled Firefox implementation or Mozilla UI assets.
- Inspect the full transitive dependency graph and every license before approval. The third-party artifact index reports 14 dependency entries; the exact POM/transitive graph was not independently fetched in this environment.
- Request Android manifest permissions individually and only when a specific Browser feature requires them. Do not copy Firefox's permission list wholesale. Firefox's inspected APK includes permissions and integrations that RAIN explicitly must not adopt (e.g. AD_ID, Adjust-related permissions, telemetry/remote services).

## 9. Sources checked on 2026-12-09

### Official Mozilla sources
- GeckoView consumer quick start: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/geckoview-quick-start.html
- GeckoView overview: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/index.html
- GeckoView consumer documentation: https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/index.html
- GeckoView API changelog (development docs; use version-specific entries cautiously): https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/doc-files/CHANGELOG
- Mozilla Android Components component overview (historical repo, archived 2024-06-17): https://github.com/mozilla-mobile/firefox-android/blob/main/docs/components.md
- Firefox for Android feature overview: https://support.mozilla.org/en-US/kb/get-familiar-firefox-android
- Firefox for Android tabs: https://support.mozilla.org/en-US/kb/manage-tabs-firefox-android
- Firefox for Android menu: https://support.mozilla.org/en-US/kb/explore-firefox-android-menu
- Firefox for Android 162.0 release notes (2026-12-08): https://www.firefox.com/en-US/firefox/android/162.0/releasenotes/

### Artifact index (discovery only; official repository is Mozilla Maven)
- GeckoView ARM64 162.0.20261204170453: https://mvnrepository.com/artifact/org.mozilla.geckoview/geckoview-arm64-v8a/162.0.20261204170453
- GeckoView universal 162.0.20261204170453: https://mvnrepository.com/artifact/org.mozilla.geckoview/geckoview/162.0.20261204170453
- Official artifact repository: https://maven.mozilla.org/maven2/

## 10. B1 recommendation and owner approval

### Recommended
1. Approve only the single GeckoView ARM64 stable candidate coordinate listed in Section 4, subject to successful direct resolution from Mozilla Maven and exact AAR/POM inspection.
2. Do not use Mozilla Android Components as dependencies; keep the approved RAIN-owned thin architecture.
3. Do not add any telemetry, experiment, account, advertising, VPN, Pocket, Contile, or other external service SDKs.
4. Defer all other dependencies until a concrete feature requires them and a separate research/license approval is completed.

### Still unverified
- Direct fetch/resolution of the candidate POM and AAR from Mozilla Maven in this environment.
- Exact AAR minSdk and native library contents.
- Exact transitive dependency versions and complete license inventory.
- Compatibility of the candidate with the current AGP/Gradle toolchain.
- Actual APK/install/update size and build-time impact (must be measured in B3 after approval).
- Exact stable-162 API signatures for every GeckoView API that later implementation will use.

B1 remains REVIEW until the owner approves the GeckoView dependency and the listed verification gaps are closed. No dependency has been added to the project.
