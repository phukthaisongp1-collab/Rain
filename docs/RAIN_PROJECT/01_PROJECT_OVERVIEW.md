# RAIN Project Overview

**Snapshot date:** 2026-12-12  
**Repository:** phukthaisongp1-collab/Rain  
**Application ID:** com.rain.browser

## Product direction

RAIN is a Greenfield Android browser product built around a modular RAIN Core. The product is intended to grow through independent modules while retaining a stable Core contract boundary.

The Browser Engine is RAIN-owned:
- **INSEE** — RAIN JavaScript Engine.
- **SINGTO** — RAIN Rendering Engine.
- Firefox / Mozilla is a reference for capabilities, architecture, behavior, tests and candidate source components. It is not the embedded browser engine or product identity.
- Any Mozilla source reuse is component-by-component and requires source, generator, license, notice, dependency, security and Android ARM64 build closure review.
- GeckoView and wholesale Firefox/Gecko engine embedding are outside the current approved direction.

## Architecture at a glance

- `:app` is the composition root.
- `:core` is a thin hub and contract layer.
- Core does not know the feature-module list and must not contain Browser, Downloader or Player feature implementation.
- Feature modules communicate through Core contracts/events; they must not call each other directly.
- Browser is a feature module, not the center of Core.
- Initial module separation may use packages within one Gradle module; split into Gradle modules when module boundaries/names are stable.

## Planned product areas

1. Browser
2. Download / Downloader
3. Player
4. Offline Library
5. Translate (post-MVP unless re-approved)
6. Text-to-Speech (post-MVP unless re-approved)

Current implementation order from the project planning context is Browser Engine first, Downloader second. The phase and acceptance criteria in the relevant current plan remain authoritative.

## Technology baseline

Kotlin, Jetpack Compose, Gradle, Hilt with KSP, Coroutines/Flow, Room, DataStore, JUnit, AndroidX Test and GitHub Actions. Native Engine feasibility work may evaluate Android NDK, Rust/Cargo and C/C++ toolchains only within the specific approved feasibility scope.

## Release compatibility

The intended compatibility goal is to update over the existing 0.1.9 installation (versionCode 10) without uninstalling the app or clearing user data. The target product version is 1.0.0 with a versionCode greater than 10. Actual signer continuity and physical-device update acceptance must be proven at the release acceptance gate.

## Document authority

When project documents conflict, the latest applicable explicit owner decision wins. Among revisions for the same subject, the latest verifiable revision is the current reference; older conflicting versions are historical/superseded. Draft status and fixed constraints remain in force. See [Master Index](00_MASTER_INDEX.md) and [Owner Decisions](02_OWNER_DECISIONS.md).

See [Owner decisions](02_OWNER_DECISIONS.md) and [Release / security docs](08_RELEASE_SECURITY/README.md).
