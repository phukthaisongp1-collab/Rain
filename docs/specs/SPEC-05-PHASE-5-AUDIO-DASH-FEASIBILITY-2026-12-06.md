# SPEC-05 — Phase 5: Audio and DASH/MPD Engines

**Status:** `WAITING_APPROVAL` · **Depends on:** ARC-01 + SPEC-01..04 approval · **Implementation:** NOT AUTHORIZED

## 1. Objective
เพิ่ม Direct Audio formats และ DASH/MPD ตาม compatibility/feasibility ที่พิสูจน์ได้ โดยใช้ Central Queue, validation, Library และ Offline Player เดิม และไม่กล่าวอ้างรองรับ format/stream ที่ยังไม่ได้ทดสอบ

## 2. Phase gates
Phase 5 มีสอง work packages ที่แยก acceptance ได้:
- **5A Audio:** implement หลัง Audio MIME/container/player compatibility matrix ผ่าน
- **5B DASH:** เริ่ม implementation ได้ต่อเมื่อ MPD subset, Media3/dependency, mux/remux, license และ security feasibility ผ่าน CEO approval เพิ่มเติมหากมีผลกระทบด้าน dependency/license

การไม่ผ่าน DASH feasibility ไม่ block Audio work; DASH ต้องคงสถานะ BLOCKED/NOT_SUPPORTED โดยไม่กระทบระบบอื่น

## 3. Audio requirements
### Inputs
- Direct audio candidate จาก Phase 1
- Validated HTTP(S) source และ authorized request context จาก Phase 2
- User-selected title/format/quality when available

### Initial format matrix
| Format | Detection | Download | Validate | Offline playback |
|---|---|---|---|---|
| MP3 | Required | Required | Signature/MIME consistency | Test required |
| AAC/ADTS | Required | Required | Frame/container validation | Test required |
| M4A/MP4 audio | Required | Required | ISO BMFF + audio track check | Test required |
| OGG/Opus/FLAC | Detect as unsupported initially unless later approved | Not in initial scope | N/A | N/A |

### Behavior
1. Reuse Direct Engine and Queue; do not create a parallel queue.
2. Add audio-specific MIME/container validator; do not force video validator to accept arbitrary audio.
3. Validate actual bytes/container; MIME header alone is insufficient.
4. Use safe file extension and collision policy.
5. Store audio metadata in existing repository model additively; preserve existing video records.
6. Add Audio Library category/filter and playback entry using existing Media3/MediaPlayer capabilities only after format-specific tests.
7. Do not transcode/re-encode in initial Audio scope.
8. Preserve duration/metadata only when extracted reliably; unknown remains unknown.

## 4. DASH/MPD feasibility and initial subset
### Must evaluate before implementation
- MPD parser/dependency options and maintenance status
- Existing Media3 version and whether a DASH module can be added without incompatible dependency/license changes
- MPD/representation/segment support and output packaging strategy
- Audio/video mux/remux requirements and supported codecs/containers
- Android memory/storage/performance cost
- LGPL/FFmpeg/codec/patent obligations where relevant
- Security validation of BaseURL, SegmentTemplate, SegmentTimeline, SegmentList, SegmentBase, redirects and initialization segments

### Proposed initial supported subset (subject to feasibility approval)
- Static VOD MPD only
- HTTP(S) BaseURL with every resolved segment URL revalidated
- Period / AdaptationSet / Representation parsing
- SegmentTemplate and SegmentTimeline, plus SegmentList only if implementation and test evidence prove correctness
- One selected video Representation and one selected audio Representation
- Initialization and media segments
- No dynamic/live MPD in initial scope
- No DRM `ContentProtection`, license server, Widevine, PlayReady, FairPlay or encrypted/protected representation
- No multi-period timeline stitching until a separate acceptance matrix exists

### Unsupported cases
- Dynamic MPD/live
- DRM/protected representations or license requests
- Unsupported SegmentBase/index structures
- Unsupported codecs/container or unsafe URL graph
- Unresolvable BaseURL or inconsistent timeline
Unsupported cases must be explicitly reported; never silently download an incomplete output.

## 5. Assembly and validation
- If selected audio/video are separate, mux only unencrypted, permitted streams with an approved dependency.
- Validate initialization segments, segment order, timestamps/timeline, output container and media tracks.
- Verify final file is playable by the existing Offline Player; do not mark READY based on transfer completion alone.
- If mux/remux fails, preserve safe diagnostic reason and do not publish an incomplete file as ready.
- Do not transcode in this phase unless a separate approved specification explicitly adds it.

## 6. Acceptance criteria
### Audio
- [ ] MP3, AAC and M4A detection/transfer/validation tested with representative fixtures.
- [ ] Invalid MIME/signature mismatch is rejected.
- [ ] Audio files appear in Library with correct metadata when available.
- [ ] Existing Player can play each format in the approved matrix.
- [ ] Video download, HLS, Library and player regressions pass.

### DASH
- [ ] Feasibility report and dependency/license review approved before coding.
- [ ] Static MPD subset is explicitly documented.
- [ ] Selected Representation and segment graph are correct.
- [ ] Initialization/media segments and timeline are validated.
- [ ] Separate audio/video streams mux only when permitted and tested.
- [ ] DRM/protected/live/unsupported MPD fail closed.
- [ ] Offline Player compatibility is proven for every claimed output format.

## 7. Required tests
Audio fixture matrix; malformed/mismatched MIME; partial downloads; metadata extraction; playback tests. DASH fixtures for BaseURL resolution, SegmentTemplate, SegmentTimeline, SegmentList, missing init segment, gaps/overlaps, multi-period rejection, dynamic MPD rejection, ContentProtection rejection, malicious URLs, redirect/IP checks, mux failure, checksum and playback.

**Approval:** CEO approval of SPEC-05 and a separate DASH feasibility result are required before Phase 5 implementation.
