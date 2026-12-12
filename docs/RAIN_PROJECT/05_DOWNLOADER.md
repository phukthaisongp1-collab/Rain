# RAIN Downloader — ข้อกำหนดและแผนพัฒนา

## 1. เป้าหมาย

Downloader รับ Media Candidate จาก Browser, ให้ผู้ใช้เลือกและยืนยัน, จัดการงานผ่าน Queue กลาง, ดาวน์โหลดด้วย Engine ที่เหมาะสม, ตรวจสอบไฟล์ และส่งต่อไป Library / Player / Offline ตาม contracts

ลำดับปัจจุบันคือทำ Browser Engine ก่อน แล้วจึงพัฒนา Downloader ให้สอดคล้องกับ Core ใหม่ เอกสาร/โค้ด Downloader จาก legacy branch เป็น research/reference ไม่ใช่ production implementation ของ Greenfield module

## 2. ขอบเขต

- Direct Video
- HLS/M3U8 พร้อม Variant, Audio และ Subtitle Rendition ตามที่พิสูจน์ได้
- Direct Audio ใน Phase 5
- DASH/MPD เฉพาะ subset ที่ผ่าน feasibility, dependency, license และ security review
- Queue กลาง, progress, pause, resume, retry, cancel, recovery
- Validation, integrity, storage และ Library integration
- Generic browser file/APK download ต้องแยกจาก media downloader

ไม่รวม DRM bypass, paywall/authentication/access-control bypass หรือการดึงข้อมูลที่ผู้ใช้ไม่มีสิทธิ์

## 3. Architecture

```text
Browser Candidate Event
  -> Candidate Aggregator / Deduplication
  -> User Selection + Confirmation
  -> Download Queue Manager
  -> Engine Registry
      -> Direct HTTP Engine
      -> HLS Engine
      -> Audio Engine (Phase 5)
      -> DASH Engine (หลัง feasibility gate)
  -> Staging / Validation / Integrity
  -> Library / Offline Player
```

- Queue Manager เป็นเจ้าของ task lifecycle และ concurrency
- Engine adapter รับ task ID, selection, authorized context handle, staging target และ cancellation token
- Engine ส่ง progress/state กลับ Queue Manager; ไม่แก้ persistent state โดยตรง
- ใช้ repository/storage owner เดียว; ห้ามสร้าง queue/database คู่ขนาน
- ใช้ Android UIDT สำหรับ long-running user-initiated transfer เมื่อเข้าเงื่อนไข platform
- Global concurrency ค่าเริ่มต้น 2 เป็น proposal ต้อง benchmark/อนุมัติก่อน implementation

## 4. Candidate และข้อมูล

Candidate ต้องมี media kind, MIME/container, tab/page identity, source revision, provenance, title/filename, size/quality เมื่อทราบ, capability state และ fingerprint

Deduplicate ด้วย fingerprint + media kind + page provenance; เมื่อพบซ้ำให้อัปเดต metadata/lastSeen ไม่สร้างรายการใหม่ ห้ามตัด query parameters ที่จำเป็นต่อ resource identity

ไม่รับ arbitrary URL จาก script หรือ third-party origin โดยไม่มี validation/provenance

## 5. Authorized Request Context

- สร้างจาก active tab/page และ candidate ที่ผู้ใช้เลือกเท่านั้น
- ผูกกับ page origin, media origin, tab/session, candidate fingerprint และ expiry
- allowlist headers เท่านั้น; reject Host, Connection, Content-Length, Transfer-Encoding, Proxy-* และ hop-by-hop headers
- ห้ามใช้ credentials ข้าม origin หรือ redirect โดยไม่มี policy/authorization
- ห้ามเก็บ Cookie/Authorization/token ใน Core events, persistent logs, UI หรือ notifications
- Referer ใช้ได้เฉพาะกรณี HTTPS same-origin origin-root ตาม policy ที่อนุมัติ
- context ต้องมีอายุจำกัดและไม่ reuse ข้าม session/candidate

## 6. Transfer และ State

Direct ใช้ controlled HTTP client ที่รองรับ redirect, range/resume, cancellation และ staging file; รักษา generic DownloadManager path เดิม

HLS ใช้ components เดิมเป็น reference; ตรวจ master/media playlist, selected variant, audio/subtitle rendition, segment, encryption/protection, package graph และ recovery ให้ครบ ไม่เขียนทับ engine เดิมโดยไม่มี source audit

Queue states ขั้นต่ำ:
`QUEUED`, `SCHEDULED`, `RUNNING`, `PAUSING`, `PAUSED`, `WAITING_FOR_NETWORK`, `NEEDS_AUTHORIZATION`, `RETRY_WAIT`, `VERIFYING`, `PENDING_PLAYER_VALIDATION`, `READY`, `FAILED`, `FAILED_CORRUPTED`, `CANCELED`, `PAUSED_STORAGE`

State transitions ต้อง explicit, transactional, persisted และปฏิเสธ transition ที่ไม่ถูกต้อง Retry ต้องเป็น action ใหม่ที่ชัดเจน

## 7. Phase Plan

| Phase | เนื้อหา | Gate |
|---|---|---|
| 1 | Detection → Candidate → Selection | Provenance, dedup, stale candidate, protected/unsupported classification |
| 2 | Direct Video + authorized request context | Redirect isolation, range/resume, validation, cancellation |
| 3 | HLS improvements | Variant/rendition selection, segment/package integrity, recovery |
| 4 | Central Queue + UIDT | Lifecycle, persistence, concurrency, process death/reboot |
| 5A | Direct Audio | MP3/AAC/M4A detection, byte/container validation, playback |
| 5B | DASH/MPD | Feasibility/license/dependency/security gate ก่อน implementation |
| 6 | End-to-end QA | Detection → Queue → Engine → Validate → Library → Player + regression |

Phase 5A และ 5B แยก acceptance ได้; DASH ไม่ผ่าน feasibility ไม่ block Audio

## 8. Acceptance

- Candidate ถูกต้องและสัมพันธ์กับ active tab/session
- ไม่มี duplicate task สำหรับ fingerprint/selection เดียวกัน
- Pause/resume/retry/cancel ทำงานซ้ำได้อย่างปลอดภัย
- Redirect, SSRF/private IP, DNS rebinding, token leakage, path traversal, MIME spoof และ corrupt file ถูกทดสอบ
- ไฟล์ READY ต้องผ่าน content/container/integrity validation ไม่ใช่ดู MIME อย่างเดียว
- Browser online playback และ generic file/APK download ต้องไม่ regression
- Offline Player เปิดไฟล์ที่ผ่าน validation ได้จริง
- CI ต้องผูกกับ exact commit; device acceptance เป็น gate แยก

## 9. สถานะ

มี ARC-01, SPEC-01 ถึง SPEC-06 และ static research จาก legacy download project แล้ว แต่ Greenfield Downloader ยังไม่ถือว่า implement เสร็จ และต้อง reconcile contracts กับ Core ก่อนเริ่มงานจริง


## 10. Known legacy research findings (reference only)

Static inspection of the older reference application found a WebView-based candidate path, request metadata/cookie handling, persistent download records, HTTP Range/ETag behavior, HLS playlist/segment transfer and FFmpeg post-processing in at least one path. These findings describe the inspected legacy/reference code only; they do not prove that the Greenfield Downloader has those capabilities.

Legacy HLS parser limitations recorded in the source audit included unsupported `EXT-X-MAP BYTERANGE`, `EXT-X-BYTERANGE`, I-frame playlists, `SESSION-KEY`, `CONTENT-STEERING`, `DEFINE` and image streams. Re-test each against the current implementation before changing the support matrix.

DASH/MPD parsing and transfer were not established in the static legacy audit. Treat DASH as unsupported until the approved feasibility and end-to-end tests pass.

## 11. Source lineage

- Download repair roadmap / PR #99
- DEV-04 central queue research branch: `feature/DEV-04-central-download-queue-uidt-20261207`
- ARC-01 and SPEC-01..06 are historical phase specs; their approved scope must be reconciled with Greenfield Core contracts before implementation.
