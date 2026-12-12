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

## Project-wide document precedence

This rule applies to every RAIN project area, module, branch-derived document, specification, tracker, handoff and archive reference.

1. When two documents or decisions conflict, the latest applicable, explicitly stated owner decision wins over earlier decisions and documents.
2. For competing document revisions in the same subject area, use the latest revision by its verifiable commit/update chronology as the current reference. Do not choose an older version merely because it is more detailed.
3. A newer draft is the latest draft/reference, but its draft status remains visible; recency alone does not convert a draft into implementation approval or close an acceptance gate.
4. Preserve superseded versions in the Archive or source register when they have historical or audit value. Label them HISTORICAL / SUPERSEDED and link to the current document.
5. Update dependent indexes, module READMEs, work status and handoff references when a current document changes. Avoid parallel current specifications for the same subject.
6. Keep provenance (branch, commit/blob SHA, date and approval status) so the precedence decision can be audited.
7. Fixed constraints remain in force until the owner explicitly changes them. A newer ordinary draft or historical branch cannot silently override a protected constraint.

## Workflow and handoff rules

- Follow the latest applicable specification and the project-wide precedence rules above; do not add features or change architecture independently.
- Ask the owner only when the chronology/provenance cannot establish which revision is latest, a decision is genuinely ambiguous, or a proposed change would alter a fixed constraint.
- Record changes, exact branch/commit, tests and evidence immediately after each work transaction.
- A CI result proves only the exact commit and test scope it ran.
- “ปิดงาน” authorizes actions necessary to close that task, but does not override the fixed constraints above.

## Authority

The latest explicit owner decision controls when owner decisions conflict. For document revisions, the latest verifiable revision controls the current reference, subject to the approval and fixed-constraint boundaries above. Older conflicting material must be retained only as clearly labeled history where useful; it must not remain presented as a competing current requirement.
