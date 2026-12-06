# SPEC-01 — Phase 1: Detection-to-Download Integration

**Status:** `WAITING_APPROVAL` · **Depends on:** ARC-01 approval · **Implementation:** NOT AUTHORIZED

## 1. Objective
แยกการตรวจพบสื่อเพื่อดาวน์โหลดออกจาก Online/RAIN Player handoff และสร้าง Candidate flow กลางที่ให้ผู้ใช้เลือกก่อนสร้าง Download Task โดยไม่เปลี่ยนพฤติกรรมการเล่นวิดีโอของเว็บไซต์

## 2. Baseline
- `VideoDetectionPipeline` มี 8 strategies และ `Listener.onPlayableSource` มี contract สำหรับยืนยันการเล่นจริง
- `DefaultVideoDetectionStrategies` สร้าง Candidate พร้อม MIME, request headers, source kind และ element revision
- `MainActivity.detectVideosOnCurrentPage()` สแกน direct MP4/WebM และ HLS registry; direct path ยังไม่ครอบคลุม Audio/DASH
- HLS selection แยกจาก direct selection และปัจจุบันแสดง URL ในรายการ
- Online Player callback ต้องคงความหมายเดิม: playback success ต้องมาจากหลักฐาน Player จริง

## 3. Inputs
- HTML5 media element source และ MIME
- Network-observed media candidate ที่ผ่าน existing source provider
- Same-origin request-header observation ตาม policy
- HLS master/media playlist URL จาก `HlsPlaylistRegistry`
- Active tab/page identity, element ID/revision, title และ metadata ที่ตรวจได้
- Manual detection ที่ผู้ใช้สั่งเอง

ไม่รับ arbitrary URL จาก script หรือ third-party origin โดยไม่มี validation/provenance

## 4. Required behavior
1. เพิ่ม independent download-candidate event/adapter; ห้ามเปลี่ยนความหมายหรือ flow ของ `onPlayableSource`.
2. รวม Candidate จาก detection inputs ที่รองรับลง Aggregator เดียว
3. Normalize media type เป็น Direct Video, Direct Audio, HLS Master, HLS Media, DASH Manifest (Phase 5 capability), Unsupported/Protected
4. Deduplicate ด้วย source fingerprint + media kind + tab/page provenance; ห้ามตัด query string จาก request URL
5. Candidate เดิมที่พบซ้ำให้ update metadata/lastSeen แทนการเพิ่มรายการซ้ำ
6. Candidate จาก tab เก่าหรือ source revision เก่าต้องไม่ถูกเลือกโดยไม่แจ้ง stale state
7. แสดงชื่อ/host/path/quality metadata แบบไม่เปิดเผย signed query/token เต็มค่า
8. ให้ผู้ใช้เลือก candidate; การ detect อย่างเดียวห้ามสร้าง task หรือเริ่ม network download
9. แสดง capability state: `AVAILABLE`, `UNSUPPORTED`, `EXPIRED`, `AUTHORIZATION_REQUIRED`, `PROTECTED` หรือ `UNKNOWN` ตามหลักฐาน
10. ยืนยันสิทธิ์เก็บสื่อก่อนสร้าง task; confirmation ไม่ใช่การอนุญาตให้ข้าม access control
11. หากไม่มี metadata ให้แสดง unknown ไม่เดาความละเอียด/ขนาด
12. HLS Candidate เปิด flow HLS เดิมได้ แต่ส่ง selection object ที่มี stable candidate ID ไม่ใช่ URL label จาก UI

## 5. Candidate contract
Required fields:
- `candidateId`, `sourceFingerprint`, `tabId`, `pageOrigin`, `sourceKind`
- `mimeType?`, `title?`, `width?`, `height?`, `durationMs?`, `sizeEstimateBytes?`
- `observedAt`, `lastSeenAt`, `expiresAt?`, `capabilityStatus`
- `requestContextHandle?` (opaque in-memory reference only)
- `sourceReference` (safe display/persistence representation; never raw secret query)

Candidate ID must be stable for repeated observations within the same page/session. Sensitive query material must contribute to a one-way fingerprint without being exposed.

## 6. Outputs
- Unified candidate list for selection UI
- Explicit selected candidate object
- A user-authorized enqueue request to the existing Direct/HLS entry adapters
- Sanitized diagnostics and deterministic reason codes

## 7. Out of scope
- Implementing Direct/HLS engines
- Cookie/Authorization propagation
- Central Queue
- DASH parser/engine
- UI redesign beyond the minimum selection entry point
- Changes to Online Player, Browser Core, generic file/APK download

## 8. Error and edge behavior
- Empty result: show “no supported media found”; no task created
- Stale tab/revision: invalidate selection and request fresh scan
- Invalid/private URL: reject and emit sanitized reason
- Unsupported MIME/container: show unsupported reason, no download
- Duplicate candidate: update existing row, do not create duplicate task
- Script timeout/provider failure: preserve existing playback pipeline behavior and report detection failure separately
- Protected/DRM evidence: fail closed and do not offer a download action

## 9. Acceptance criteria
- [ ] All supported detection inputs converge into one Candidate model.
- [ ] Online Player success/failure behavior remains unchanged.
- [ ] Detection never starts a download without explicit selection and confirmation.
- [ ] Duplicate observations produce one candidate with updated metadata.
- [ ] Candidate from a stale tab/source revision cannot be enqueued.
- [ ] UI and diagnostics do not expose signed URL query, Cookie or Authorization.
- [ ] Direct Video, Direct Audio, HLS Master and HLS Media are classified correctly when metadata is available.
- [ ] Unsupported/Protected candidates are visibly distinguished and cannot start an engine.
- [ ] Unit tests cover classification, deduplication, stale revision, source fingerprint and redaction.
- [ ] Integration tests prove detection does not regress website online playback.

## 10. Test matrix
| Case | Expected |
|---|---|
| MP4/WebM source | Direct Video candidate |
| MP3/AAC/M4A source | Direct Audio candidate; engine availability shown separately |
| HLS master/media | HLS candidate with playlist type |
| Same URL observed twice | One candidate |
| Same path, different signed query | Distinct fingerprint; query not displayed |
| Tab switched before selection | Stale candidate rejected |
| Blob/MSE without safe export path | Unsupported; no bypass |
| DRM/protected marker | Protected; no enqueue |
| Empty or malformed source | Rejected with safe reason |
| Existing online playback | Continues independently |

## 11. Deliverables
- Detection Flow Map
- Candidate contract implementation plan
- Candidate aggregation/deduplication
- Selection-to-enqueue integration
- Unit/integration test evidence

**Approval:** CEO approval of SPEC-01 is required before Phase 1 code changes.
