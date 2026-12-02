# Third-party notices

## AndroidX Media3 FFmpeg audio decoder

RAIN includes the Media3 FFmpeg audio decoder extension from the immutable FlowVid build release:

- Artifact: `flowvid-media3-ffmpeg-v1.11.1-1.aar`
- Release: https://github.com/flow-vid/flowvid-ffmpeg-android/releases/tag/v1.11.1-1
- AAR SHA-256: `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c`
- Release manifest SHA-256: `4a69f41939dde156e5291d6a69d9ba497112af0a77f02755b51c4ce0c3ca82ce`
- Build recipe and provenance workflow: https://github.com/flow-vid/flowvid-ffmpeg-android
- Media3 source: https://github.com/androidx/media/tree/8c6678b657ede1e7883fc164ef73ed483c7796c3 (tag 1.11.1)
- FFmpeg source: https://github.com/FFmpeg/FFmpeg/tree/3f92512fd1fd6f5e6d6eb45a156c352835314d69 (release/6.0)
- NDK: 28.2.13676358 (r28c)
- ABIs: arm64-v8a, armeabi-v7a, x86, x86_64
- Enabled FFmpeg audio decoders: `ac3`, `eac3`, `dca`, `mlp`, `truehd`.
- FFmpeg configuration does not enable GPL or nonfree components. The AAR includes no FFmpeg video decoders, encoders, demuxers, muxers, filters or network code.

The Media3 decoder wrapper is licensed under Apache License 2.0. FFmpeg is licensed under GNU Lesser General Public License 2.1 or later. The FFmpeg libraries are statically linked into Media3's `libffmpegJNI.so` shared library; the source repository documents the corresponding source revisions and reproducible build procedure. The application uses the FFmpeg renderer as a fallback and keeps platform audio renderers preferred.

Upstream notices and license texts:
- Media3: https://github.com/androidx/media/blob/1.11.1/LICENSE
- FFmpeg LGPL: https://github.com/FFmpeg/FFmpeg/blob/3f92512fd1fd6f5e6d6eb45a156c352835314d69/COPYING.LGPLv2.1
- FFmpeg legal considerations: https://www.ffmpeg.org/legal.html
- FlowVid build notice: https://github.com/flow-vid/flowvid-ffmpeg-android/blob/main/NOTICE

The exact AAR checksum is enforced by the `verifyPinnedFfmpegArtifact` Gradle task in `app/build.gradle.kts`. The AAR is retrieved from its immutable versioned release; Android builds must fail if the artifact checksum does not match. RAIN CI verifies the pinned prebuilt AAR but does not independently rebuild it from source. The exact upstream source commits and build manifest are recorded below.

## Codec patent notice

Open-source copyright licenses do not grant patent licenses for codec implementations or bitstreams. Patent coverage and licensing requirements may vary by codec, jurisdiction, distribution method and use. RAIN does not make a blanket patent-clearance claim for AC-3, E-AC-3, DTS, MLP, TrueHD, AVC, HEVC, AAC or other codecs. This notice is technical attribution, not legal advice. Review applicable patent obligations before commercial distribution.

## No change to application signing

This dependency does not change RAIN's application ID, Android Keystore, Signing Certificate, release signing configuration or release workflow.


## In-app license access

The complete FFmpeg LGPL 2.1 text, FFmpeg attribution notice, AndroidX Media Apache 2.0 text, FlowVid build notice and FlowVid MIT license are packaged in `app/src/main/assets/licenses/`. Users can open them from **Settings → Open-source licenses**. The app presents the full texts in a selectable, scrollable dialog.


## FlowVid build tooling license

The FlowVid build scripts and documentation are MIT-licensed. The bundled FFmpeg library and AndroidX Media wrapper remain under their respective LGPL 2.1-or-later and Apache 2.0 licenses. The MIT license text is packaged at `app/src/main/assets/licenses/FlowVid-MIT-LICENSE.txt`.


## Distribution gate

The AAR's source commits, build manifest, ABI list and checksum are pinned in the repository. The complete license texts are packaged in app assets and displayed through Settings. The CI workflow intentionally does not upload the debug APK artifact while the final distribution review is pending. This engineering review does not constitute a legal opinion. Before any public APK distribution, obtain a final review that the LGPL 2.1 Section 6 corresponding-source/relinking path is adequate for the exact Android packaging/signing arrangement and assess codec patent obligations in the intended distribution jurisdictions. Until then, no Official APK/GitHub Release may be published.


## 2026-12-02 — source-based LGPL Section 6 engineering review

**Status: OPEN distribution gate. This is a technical source review, not legal advice or legal clearance.**

A practical source/relink engineering guide is maintained at [FFMPEG_SOURCE_RELINK_GUIDE.md](FFMPEG_SOURCE_RELINK_GUIDE.md). It documents the pinned source revisions, the static-link build, local rebuild steps and required public-distribution evidence.

### Pinned release and provenance evidence

- Upstream immutable release: [FlowVid Media3 FFmpeg v1.11.1-1](https://github.com/flow-vid/flowvid-ffmpeg-android/releases/tag/v1.11.1-1).
- Release tag target commit: `0df8c0b216e73382d2c7216af07da36e03aee68a`.
- Release asset `flowvid-media3-ffmpeg-v1.11.1-1.aar`: SHA-256 `358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c`; this matches the RAIN Gradle verification pin.
- `build-manifest.txt` asset digest: `4a69f41939dde156e5291d6a69d9ba497112af0a77f02755b51c4ce0c3ca82ce`; this matches the pinned manifest digest recorded above.
- Upstream release is marked immutable and includes AAR, build manifest and SHA256SUMS assets. Its release workflow pins Media3 `8c6678b657ede1e7883fc164ef73ed483c7796c3`, FFmpeg `3f92512fd1fd6f5e6d6eb45a156c352835314d69`, NDK `28.2.13676358`, decoder list `ac3 eac3 dca mlp truehd`, and ABIs `arm64-v8a, armeabi-v7a, x86, x86_64`.

### Static-linking finding

Source reviewed at the pinned Media3 commit:

- `libraries/decoder_ffmpeg/src/main/jni/build_ffmpeg.sh` sets `--enable-static` and `--disable-shared`, enables only the listed decoders and the resampler, and disables the general demuxer/muxer/filter/program components.
- `libraries/decoder_ffmpeg/src/main/jni/CMakeLists.txt` imports `libavutil.a`, `libswresample.a` and `libavcodec.a` as STATIC libraries and links them into the SHARED target `ffmpegJNI`, producing `libffmpegJNI.so`.
- Therefore, FFmpeg code is statically incorporated into the Media3 JNI shared object. It is not a separate replaceable `libav*.so` library loaded independently at runtime. Do not assume LGPL 2.1 Section 6(b)'s suitable shared-library mechanism applies to this artifact.

### Section 6(a) engineering requirements still to evidence

The plausible engineering route is Section 6(a), subject to qualified legal review. The complete corresponding source/relink path needs to include, as applicable:

1. Exact FFmpeg source at the pinned commit and any changes (the upstream build recipe currently checks out the exact commit).
2. Exact Media3 source at the pinned commit, including the JNI wrapper, Java decoder classes, CMake configuration and the workflow's NDK-version adjustment.
3. Complete build/configuration instructions and pinned toolchain needed to rebuild the AAR for each shipped ABI.
4. The RAIN application source and build configuration needed to replace the AAR and relink/rebuild the resulting application.
5. A practical user-facing procedure and source offer that lets a recipient modify the LGPL library and relink the application for their own use, without contractual or technical restrictions that defeat the applicable LGPL rights.
6. Equivalent access to the corresponding source from the same designated location used to distribute any future APK, as required by the applicable Section 6 distribution route.

RAIN currently includes the full LGPL text and attribution files in app assets and links the pinned upstream source repositories. The source repositories and upstream build workflow are publicly inspectable. However, RAIN CI only downloads/checksums the prebuilt AAR; it does not independently rebuild it. A tested end-user source package/relink guide and same-location source offer for a future RAIN APK have not yet been evidenced. These gaps keep the public distribution gate OPEN.

### GPL/nonfree configuration review

The inspected upstream workflow invokes the Media3 build script with only the five named audio decoders. The script disables all FFmpeg features before enabling the selected decoders and resampler, and does not enable GPL or nonfree components. This is positive source-level evidence, but the final shipped binary configuration should still be checked against the release manifest and build provenance before distribution.

### Notices and user rights

- RAIN packages the LGPL 2.1 text, FFmpeg attribution notice, AndroidX Apache 2.0 text, FlowVid NOTICE and MIT build-tooling license in app assets. Source review of `MainActivity.kt` confirms the viewer is reachable from **Settings → Open-source licenses** and opens selectable, scrollable license text.
- The notice is currently reachable through Settings; source review did not find a first-run or always-visible About-screen FFmpeg notice. Whether the Settings-only entry is sufficiently prominent for each distributed copy requires qualified legal review; do not assume it is sufficient.
- No app-specific EULA/terms file was found in the inspected repository tree. This does not assess terms imposed by a future app store or external distribution channel.
- A final review must verify that any applicable EULA/terms or technical controls do not prohibit modification or reverse engineering needed for the applicable LGPL path.
- Do not claim that the in-app license viewer alone proves Section 6 compliance.

### Codec patent review — unresolved

FFmpeg copyright licenses do not grant patent rights for codec implementations or bitstreams. The enabled audio codecs are AC-3, E-AC-3, DTS/DTS-HD, MLP and TrueHD. Patent exposure may vary by jurisdiction, patent family, expiry, distribution method and commercial use. No blanket patent-clearance claim is made. Obtain jurisdiction-specific legal review before public distribution.

### Release decision

**Do not publish an Official APK or GitHub Release with this dependency until** the corresponding-source/relinking path, same-location source offer, notice/terms review and codec-patent review are completed and separately approved by the owner. This document is an engineering record, not legal advice.
