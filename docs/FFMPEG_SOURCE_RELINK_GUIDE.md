# RAIN Player — FFmpeg corresponding-source and relinking guide

**Status:** Engineering instructions for the pinned development dependency. This guide is not legal advice and does not certify LGPL compliance.

## 1. Exact dependency identity

RAIN currently references the FlowVid Media3 FFmpeg audio AAR:

| Input | Pinned value |
|---|---|
| FlowVid release | `v1.11.1-1` (immutable release) |
| FlowVid recipe commit | `0df8c0b216e73382d2c7216af07da36e03aee68a` |
| AAR | `flowvid-media3-ffmpeg-v1.11.1-1.aar` |
| AAR SHA-256 | `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c` |
| Media3 source commit | `8c6678b657ede1e7883fc164ef73ed483c7796c3` |
| FFmpeg source commit | `3f92512fd1fd6f5e6d6eb45a156c352835314d69` |
| NDK | `28.2.13676358` |
| Minimum native API | `24` |
| ABIs | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` |
| Enabled audio decoders | `ac3`, `eac3`, `dca`, `mlp`, `truehd` |

The release page supplies the AAR, `build-manifest.txt` and `SHA256SUMS.txt`:
https://github.com/flow-vid/flowvid-ffmpeg-android/releases/tag/v1.11.1-1

## 2. Corresponding source locations

The build/relink source is split across these repositories at immutable revisions:

- FlowVid recipe and release workflow: https://github.com/flow-vid/flowvid-ffmpeg-android/tree/0df8c0b216e73382d2c7216af07da36e03aee68a
- Media3 source, including `decoder_ffmpeg` Java classes, JNI wrapper, CMake and FFmpeg build script: https://github.com/androidx/media/tree/8c6678b657ede1e7883fc164ef73ed483c7796c3
- FFmpeg source: https://github.com/FFmpeg/FFmpeg/tree/3f92512fd1fd6f5e6d6eb45a156c352835314d69
- RAIN app source and Gradle integration: https://github.com/phukthaisongp1-collab/Rain

The FlowVid release workflow is the build recipe. It checks out the pinned Media3 and FFmpeg commits, pins NDK r28c, adds the NDK version to the Media3 FFmpeg module build file, invokes Media3's `build_ffmpeg.sh`, assembles `:lib-decoder-ffmpeg:assembleRelease`, verifies all four ABI libraries and 16 KB LOAD alignment for 64-bit ABIs, then writes the manifest and checksums.

## 3. Rebuild the unmodified pinned AAR

The upstream workflow supports a manual build-only run when no version input is supplied. To reproduce the pinned build without publishing a release:

1. Fork the FlowVid repository or use a controlled clone with Actions enabled.
2. Create a temporary branch pointing exactly to recipe commit `0df8c0b216e73382d2c7216af07da36e03aee68a`; do not dispatch from the tag itself, because a tag-triggered run sets the release path.
3. Open the Actions page on that branch and select **Build LGPL FFmpeg Media3 audio decoder**.
4. Run the workflow with that temporary branch as the ref and leave the optional `version` input empty. The workflow then selects its build-only path and does not publish a release.
5. Retain the workflow artifact containing the AAR, build manifest and SHA256SUMS.
6. Verify the AAR SHA-256 against the pinned value above. Record the workflow run URL, source ref, artifact name, digest and build result.

The workflow's Linux build environment installs the pinned Android NDK and native build tools. Its script compiles the four configured ABIs and builds the Media3 JNI wrapper. Do not substitute a different Media3 commit, FFmpeg commit, NDK or decoder list while claiming this is the same binary.

For a modified FFmpeg library, create and retain an explicit patch against the pinned FFmpeg source, update the build recipe to apply that patch, and produce a new manifest/checksum. Re-audit the resulting FFmpeg configuration and every enabled component; do not enable GPL or nonfree components without a separate approval and license decision.

## 4. Why replacing only a separate FFmpeg .so is not sufficient

At the pinned Media3 revision:

- `build_ffmpeg.sh` configures FFmpeg with `--enable-static` and `--disable-shared`.
- Media3's `CMakeLists.txt` imports `libavutil.a`, `libswresample.a` and `libavcodec.a` as static libraries.
- Those archives are linked into the shared JNI target `libffmpegJNI.so`.

The produced AAR therefore contains FFmpeg code statically linked into the Media3 JNI shared object. It does not contain separate `libav*.so` libraries. A modified FFmpeg build must be relinked with the Media3 JNI wrapper to produce a replacement `libffmpegJNI.so`, then repackaged into the AAR.

## 5. Rebuild RAIN against a modified AAR (local development only)

The RAIN application source is required to rebuild the executable that uses the LGPL library. The current Gradle integration uses the Maven AAR coordinate and an explicit SHA-256 pre-build check in `app/build.gradle.kts`.

For a local modified build:

1. Keep the original repository and branch unchanged; use a separate local working copy or a dedicated experimental branch.
2. Place the rebuilt AAR in a local app library directory.
3. Change the local Gradle dependency from the Maven coordinate to a file dependency pointing at that AAR.
4. Change the local verification configuration to verify the rebuilt AAR's newly calculated SHA-256. Never remove integrity verification silently.
5. Build the app using the repository's documented Gradle/JDK/Android SDK toolchain.
6. Retain the modified FFmpeg patch, Media3/FlowVid source revisions, AAR checksum, build logs and resulting application build identity.

The source project may be signed with the modifier's own development key for personal testing. Do not request, expose, copy or alter RAIN's protected production Keystore or Signing Certificate. A locally re-signed build may not install as an in-place update over the production-signed app; do not uninstall the owner's app or clear its data as a workaround.

This guide does not change the official RAIN dependency, production signing setup or Release workflow.

## 6. Distribution evidence required before any public RAIN APK

A future public distribution package must be reviewed for all applicable LGPL 2.1 Section 6 requirements. Because the FFmpeg archives are statically linked into `libffmpegJNI.so`, do not assume the Section 6(b) shared-library alternative applies. Section 6(a) or another applicable route requires qualified legal review.

At minimum, prepare and validate:

- Complete corresponding machine-readable FFmpeg source and any patches.
- Complete corresponding Media3 wrapper/module source and any modifications.
- Exact build scripts, configure options, NDK/toolchain requirements and build instructions.
- RAIN source/build materials needed to replace the AAR and relink/rebuild the application.
- A practical procedure tested by someone other than the original build author.
- Required copyright notices, attribution and full license texts.
- Confirmation that the applicable terms and technical controls permit modification and reverse engineering for debugging those modifications.
- Equivalent access to the corresponding source from the same designated location used to distribute the APK, subject to legal review of the exact distribution method.
- A separate codec-patent review for the intended jurisdictions and distribution/commercial use.

Do not publish an Official APK or GitHub Release until these items are reviewed, the owner separately approves publication, and all existing signing/release protections remain intact.
