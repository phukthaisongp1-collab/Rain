# Preliminary APK Analysis

## Scope

This note records only what is directly supported by the available JADX reports and APK inspection notes. It is not a complete reverse-engineering result.

## Observed facts

- The package is `videoplayer.videodownloader.downloader`.
- The inspected APK metadata reported version name `2.0.1`, version code `101`, min SDK `32`, and target SDK `36`.
- JADX `1.5.7` produced decompiled source and resources, with 256 reported decompilation errors. The output therefore requires verification and may be incomplete.
- The decompiled declaration identifies `BrowserActivity` as extending `ThemableBrowserActivity`.
- The decompiled declaration identifies `ThemableBrowserActivity` as an abstract class extending `BaseRequestPermissionActivity`.
- The ThemableBrowserActivity report lists `onResume()`, `onWindowFocusChanged(boolean)`, and `F()`. The report contains no WebView or download/media references in its corresponding keyword sections.
- The BrowserActivity report lists a download floating-action-button container and related views, a manual/download drawer layout, a video player activity reference, and an error activity reference.
- The BrowserActivity report contains references to `WebChromeClient.CustomViewCallback`, but its keyword scan does not show the core WebView client/navigation/download callback implementations.

## What cannot yet be concluded

- The reports do not establish the complete browser architecture or the implementation of WebView navigation.
- The absence of WebView or download/media matches in the ThemableBrowserActivity keyword scan does not prove that the class has no indirect role in those features.
- The presence of download-related view IDs or layout names does not prove how media detection or downloading works.
- Obfuscated method names cannot be assigned reliable meanings from names or signatures alone. In particular, the report does not establish the behavior of `F()`.
- The reports do not establish support for every website, media format, or streaming protocol.

## Next investigation targets

1. Inspect `ThemableBrowserActivity` method bodies and its superclass chain.
2. Locate WebView construction, settings, WebViewClient, WebChromeClient, download listeners, and navigation callbacks across the decompiled project.
3. Trace the download button from UI event to detection, candidate selection, job creation, network transfer, and file persistence.
4. Inspect manifest declarations, resources, and relevant SDK/library components.
5. Compare static findings with controlled, authorized observations of the app.

## RAIN implementation boundary

Use findings to inform an independently designed implementation. Do not copy proprietary code or assets. Do not bypass DRM/content protection, paywalls, authentication, or anti-bot controls. Keep RAIN's approved WebView security policy and content boundaries intact.
