# All Video Downloader & Player — Research Reference

This directory stores research notes derived from the installed Android application **All Video Downloader & Player** (package: `videoplayer.videodownloader.downloader`, observed version: `2.0.1`).

The purpose is to provide an easy-to-browse reference for RAIN Browser planning and implementation. It is not the original source code of the reference application.

## Contents

- [BrowserActivity report](BrowserActivity-Report.txt) — JADX-generated class summary and keyword matches.
- [Analysis notes](ANALYSIS.md) — observed facts, limitations, and items requiring further investigation.
- `ThemableBrowserActivity-Report.txt` — pending addition; the report exists on the research device, but its text has not yet been provided to this repository workflow.

## Research method and limitations

The reports were generated from APK files using JADX. Decompiled output is an approximation of compiled bytecode, may contain obfuscated identifiers, and may omit or misrepresent behavior. Search results and method declarations alone do not establish what a method actually does.

Use the reports as navigation aids. Verify important behavior against method bodies, resources, manifest entries, and controlled observations of the reference app before treating them as a design requirement.

## Use in RAIN

Use this material to understand feature organization and user-visible behavior, then design an independent implementation for RAIN. Do not copy proprietary source code, assets, branding, or other protected materials. Preserve RAIN's approved security and content-policy boundaries; do not implement DRM, paywall, authentication, or anti-bot bypasses.

## Provenance

- Application package: `videoplayer.videodownloader.downloader`
- Observed version name: `2.0.1`
- Analysis tool: JADX `1.5.7`
- Report generation date: 2026-12-06
