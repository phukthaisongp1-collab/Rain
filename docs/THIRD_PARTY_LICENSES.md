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
