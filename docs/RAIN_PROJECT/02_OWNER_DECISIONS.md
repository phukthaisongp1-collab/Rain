# Owner Decisions and Fixed Constraints

**Snapshot date:** 2026-12-12  
This file consolidates explicit owner decisions and non-negotiable boundaries. It is not permission to change any protected item.

## Product and architecture decisions

- Greenfield RAIN Browser / modular RAIN Core direction.
- Hub & Spoke architecture.
- `:app` is the composition root; `:core` is the thin contract/hub authority.
- Core must not know the feature-module list and must not contain Browser, Downloader or Player feature code.
- Feature modules communicate through Core contracts/events, not direct feature-to-feature calls.
- Initial separation is packages in one Gradle module; split Gradle modules later when boundaries stabilize.
- Browser is a feature module, not the system-wide center.
- Browser Engine is RAIN-owned: INSEE (JavaScript Engine) and SINGTO (Rendering Engine).
- Firefox is a study/reference and possible source of individually audited components; no GeckoView or wholesale Gecko embedding.
- Browser Engine runs locally on Android; RAIN does not require its own web server. Pages connect to their normal origin servers.

## Fixed release and repository boundaries

- Preserve application ID `com.rain.browser`.
- Preserve the existing Keystore and Signing Certificate.
- Preserve the Release Workflow.
- Preserve update-over-existing-app compatibility; do not require uninstall or data clearing.
- Target version 1.0.0 over stated base 0.1.9 / versionCode 10; target versionCode must be greater than 10.
- No PR merge, main-branch update, force push/reset, tag, Release, Candidate APK or Official APK without explicit approval.
- Do not change signing, keystore, updater or release workflow without explicit approval.
- Do not delete historical branches or evidence without explicit approval.
- Never force-update/reset `main` or branches with open PRs.

## Core / security boundaries

- Do not change Core contracts or Message Bus during Browser work without a separate owner decision.
- Never put Cookie, Authorization, Token, Referer, request headers or credentials in Core messages.
- No telemetry, analytics or browsing-data exfiltration.
- No DRM bypass.
- Keep arm64-v8a as the current target ABI unless the owner changes it.
- Do not weaken security, remove acceptance criteria, skip tests or import unreviewed dependencies/source.
- Debug modules A–D are test scaffolding only and must not ship in release builds.
- Offline data cleanup is approximately 24 hours where appropriate, not indefinite retention.

## Workflow and handoff rules

- Follow the approved specification; do not add features or change architecture independently.
- Ask the owner when a requirement is ambiguous or conflicts with a fixed constraint.
- Record changes, exact branch/commit, tests and evidence immediately after each work transaction.
- A CI result proves only the exact commit and test scope it ran.
- “ปิดงาน” authorizes actions necessary to close that task, but does not override the fixed constraints above.

## Authority

If an older plan or branch conflicts with these decisions, preserve it as historical material and use this file plus the latest explicit owner decision as the controlling reference. Draft PR content is not automatically approved.
