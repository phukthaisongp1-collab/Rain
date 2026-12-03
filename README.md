# RAIN Browser

RAIN is an Android browser built with Kotlin, Android SDK, Gradle, and Android WebView. Kotlin compilation uses the built-in Kotlin support provided by Android Gradle Plugin 9.5.

## Project configuration

- Application ID: `com.rain.browser`
- Product name: `RAIN`
- Current integrated version on `main`: `0.1.8` (versionCode `9`)
- Update candidate source prepared on PR #95: `0.1.9` (versionCode `10`; pending exact-head CI and signed artifact verification)
- Minimum Android version: Android 16 (API 36)
- Compile / target SDK: Android 16 (API 36)
- JDK / JVM toolchain: 17
- Android Gradle Plugin: 9.5.2 (built-in Kotlin support)
- Gradle Wrapper: 9.6.0

## Build

```sh
./gradlew clean lint testDebugUnitTest assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

## Release signing and update compatibility

Release signing reads the existing protected signing material through these environment variables:

- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Never replace or regenerate the original Android Keystore or Signing Certificate. Preserve the existing application ID, user data, and Release workflow. Do not create or publish an Official APK or GitHub Release without explicit CEO approval.

## WebView security

WebView configuration and navigation restrictions are maintained by the existing browser security policy and dedicated feature-specific boundaries. Changes must preserve the approved HTTP(S) navigation, Safe Browsing, SSL error handling, file/content access restrictions, mixed-content policy, private-browsing isolation, and Saved Pages viewer isolation. Do not weaken these controls to make a media source or page load.


## RAIN Player media compatibility

RAIN Player uses AndroidX Media3 1.11.1 with the platform decoders preferred. Its optional FFmpeg audio renderer is pinned to the immutable FlowVid Media3 1.11.1-1 release:

- Artifact: `flowvid-media3-ffmpeg-v1.11.1-1.aar`
- SHA-256: `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c`
- Source recipe and build manifest: https://github.com/flow-vid/flowvid-ffmpeg-android
- Media3 source: `8c6678b657ede1e7883fc164ef73ed483c7796c3` (1.11.1)
- FFmpeg source: `3f92512fd1fd6f5e6d6eb45a156c352835314d69` (release/6.0)
- NDK: `28.2.13676358`
- Enabled audio decoders: AC-3, E-AC-3, DTS, MLP and TrueHD; no video decoders, encoders, demuxers, network protocols, GPL or nonfree components.
- ABIs: arm64-v8a, armeabi-v7a, x86 and x86_64. The release build verifies 16 KB LOAD segment alignment for 64-bit native libraries.

The FFmpeg extension is a fallback audio renderer. Android platform decoders remain preferred. It does not provide universal video decoding or add container demuxers. Exact container/codec/profile/device support remains conditional on Media3 extractors and Android decoder capabilities.

The AAR is fetched from a versioned immutable GitHub release and checked by a pre-build SHA-256 verification task in `app/build.gradle.kts`. RAIN CI verifies the upstream binary's checksum and native decoder availability but does not independently rebuild the AAR from source. See `docs/THIRD_PARTY_LICENSES.md` for attribution, source, license and checksum details. Codec patent rights are separate from copyright licenses and are not granted by this dependency.


## Local video compatibility

Open **Offline Videos → Open local video** to choose a local video through Android's document picker. RAIN plays the granted `content://` URI through its existing shared Media3 Player without copying the selected file or requesting broad storage permissions.

The current container preflight covers MP4/QuickTime/3GP-family, WebM/Matroska (MKV), AVI, FLV, MPEG-TS and MPEG-PS. The actual video/audio codec, profile, resolution, HDR and decoder must still be supported by Media3 and the device. ASF/WMV are not currently included in the supported set. FLV and some constant-bitrate formats may not provide accurate seeking.

Direct offline downloads become READY only after the shared RAIN Player successfully prepares the file and verifies its managed path and SHA-256. See `docs/RAIN_VIDEO_PLAYER_SPEC.md` Section 24 for acceptance requirements and limitations.
