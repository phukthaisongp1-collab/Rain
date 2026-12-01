# RAIN Browser

RAIN is an Android browser built with Kotlin, Android SDK, Gradle, and Android WebView. Kotlin compilation uses the built-in Kotlin support provided by Android Gradle Plugin 9.5.

## Project configuration

- Application ID: `com.rain.browser`
- Product name: `RAIN`
- Current development candidate: `0.1.7` (versionCode `8`)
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
