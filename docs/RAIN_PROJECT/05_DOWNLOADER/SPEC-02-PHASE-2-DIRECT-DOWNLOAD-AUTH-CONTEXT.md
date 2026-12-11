# SPEC-02 — Phase 2: Direct Download and Authorized Session Context

**Status:** `APPROVED` · **Depends on:** ARC-01 + SPEC-01 approval · **Implementation:** AUTHORIZED
> **Owner scope override (2026-12-07):** Phase 2 implementation is limited to **Direct Video only**. Direct Audio is deferred to Phase 5. This explicit owner decision supersedes the broader Direct Video/Audio wording in the original objective and any generic Phase 2 references below. No Direct Audio implementation is included in DEV-02.


## 1. Objective
ทำให้ Direct Video/Audio ที่ได้รับอนุญาตดาวน์โหลดได้จริง พร้อมควบคุม request headers, redirect, resume, progress, cancellation และความปลอดภัยของ session โดยไม่แตะ browser generic file/APK download path

## 2. Baseline
- `VideoDownloadCoordinator` ปัจจุบันใช้ Android DownloadManager สำหรับ Direct MP4/WebM และระบุชัดว่าไม่ใช้ WebView cookies/credentials
- `VideoSourceValidator` ตรวจ HTTP(S), redirect, response, MIME/container และ public URL
- `SafeMediaRequestHeaders` ปัจจุบันอนุญาต Referer ที่ normalize เป็น HTTPS same-origin
- `VideoRepository` เก็บ `VideoRecord`, transfer IDs, ETag/Last-Modified, checksum และ authorization confirmation
- OkHttp 4.12.0 มีอยู่ใน dependency ปัจจุบัน
- Generic browser DownloadManager path ต้องไม่เปลี่ยน

## 3. Proposed transport
- ใช้ OkHttp สำหรับ RAIN-managed Direct Media Engine เพื่อควบคุม redirect, headers, cancellation, byte range และ staging file
- คง `VideoDownloadCoordinator` เป็น façade/compatibility boundary ในช่วง migration เว้นแต่ implementation spec ที่อนุมัติภายหลังระบุเหตุจำเป็น
- เพิ่ม legacy reconciliation adapter สำหรับ DownloadManager video request IDs ที่สร้างจากแอปรุ่นก่อน เพื่อไม่ทิ้งงานเดิม
- ไม่แก้ generic browser file/APK download implementation

## 4. Authorized Request Context
### 4.1 Creation
- สร้าง context จาก active WebView/tab และ candidate ที่ผู้ใช้เลือกเท่านั้น
- อ่าน Cookie ด้วย WebView CookieManager สำหรับ exact media URL หลังผ่าน user authorization flow
- รับเฉพาะ header allowlist ที่กำหนด; Authorization header ใช้ได้เฉพาะเมื่อมาจาก observed request และ origin ตรงตาม policy
- ห้ามรับ arbitrary custom headers, Host, Connection, Content-Length, Transfer-Encoding, Proxy-* หรือ hop-by-hop headers
- ผูก context กับ page origin, media origin, candidate fingerprint, tab/session และ expiry

### 4.2 Use and redirect
- ตรวจ URL, DNS/IP และ redirect ทุก hop
- จำกัดจำนวน redirect ตามค่าคงที่ที่ระบุใน implementation review; HTTPS → HTTP downgrade ต้องถูกปฏิเสธ
- ส่ง Cookie/Authorization/Referer เฉพาะ origin ที่ context อนุญาต
- เมื่อ origin เปลี่ยน ให้ strip credentials และ origin-bound headers ก่อน request ถัดไป
- ห้ามนำ credentials ของ page origin ไปยัง CDN/third-party origin โดยอัตโนมัติ
- HTTP 401/403 หรือ login wall ให้แสดง Authorization Required; ห้าม retry ด้วยการ bypass

### 4.3 Persistence and privacy
- ห้าม persist raw Cookie, Authorization, bearer token, signed URL query หรือ key material
- เก็บ source reference แบบ redacted + fingerprint; public URL ที่ไม่มี secret เก็บได้ตาม policy
- Context อยู่ใน memory และมีอายุจำกัด
- เมื่อ process death ทำให้ context หาย ให้ task เป็น `NEEDS_AUTHORIZATION`; resume ต้องมาจาก user re-detection/reconfirmation
- ห้ามแสดง full signed URL ใน dialog, notification, logs หรือ crash reports

## 5. Direct transfer protocol
1. Validate candidate URL and provenance.
2. Validate resolved IP is public and permitted; reject loopback/private/link-local/reserved destinations.
3. Perform bounded preflight/metadata request without trusting Content-Length/MIME blindly.
4. Select output extension only from validated MIME/container mapping.
5. Write to RAIN-managed staging file; never write directly to final visible file.
6. Persist progress checkpoints and safe validators.
7. For resume, send Range only if prior ETag/Last-Modified and server range semantics permit continuity.
8. Validate status: 200, 206 and 416 with explicit rules; reject malformed Content-Range or inconsistent response.
9. On redirect, repeat URL/IP checks and apply origin credential stripping.
10. On completion, validate expected size when known, container signature, checksum if computed, and managed path.
11. Atomically promote staging file; only then set transfer validation state.
12. Player compatibility validation remains separate from transfer completion.

## 6. Task controls
- Pause: cancel active call, persist offset/validators, leave staging file managed
- Resume: revalidate source and validators; restart safely if continuity cannot be proven
- Retry: only retry eligible transient errors; no retry loop on 401/403, policy rejection or unsupported media
- Cancel: cancel request and remove only task-owned staging data when user chooses
- Progress: bytes transferred / total when known; speed/ETA omitted when not reliable
- Duplicate: compare candidate fingerprint and active task; ask/avoid duplicate according to approved UI policy

## 7. MIME / format scope
- Phase 2 direct transfer: MP4, WebM and direct audio files only where validated MIME/container support is present
- Audio metadata, format-specific Library/Player behavior and any specialized engine work remain Phase 5
- Unknown MIME or mismatched container is rejected or retained as unsupported; never rename to a supported extension to force playback

## 8. Failure handling
| Condition | Result |
|---|---|
| 401/403 | NEEDS_AUTHORIZATION / user-facing restriction; no bypass |
| Signed URL expired | SOURCE_EXPIRED; require re-detection |
| Cross-origin redirect | Strip credentials; proceed only if destination independently validates and is public |
| HTTPS downgrade | REDIRECT_REJECTED |
| 200 returned to a Range resume | Restart from zero safely; do not append |
| 206 malformed Content-Range | Fail validation |
| 416 | Reconcile actual file/validator state; never assume complete |
| Network loss | Persist checkpoint and retry only under policy |
| Low storage | PAUSED_STORAGE; preserve or safely clean staging |
| MIME/container mismatch | FAILED_CORRUPTED or unsupported |
| Process death with ephemeral auth | NEEDS_AUTHORIZATION |

## 9. Acceptance criteria
- [ ] Public direct video downloads successfully through the new engine.
- [ ] Authorized same-origin request context works only after explicit user selection/confirmation.
- [ ] Cookie/Authorization never cross an unapproved origin.
- [ ] Redirect chains are bounded, revalidated and HTTPS downgrade is rejected.
- [ ] Sensitive URL/header values never appear in logs, UI or persistent plaintext.
- [ ] Range resume is correct for 206, 200 and 416 cases.
- [ ] Cancellation stops network/file writes and leaves no false Completed state.
- [ ] Retry does not append incompatible bytes.
- [ ] Final file is promoted only after container/integrity validation.
- [ ] Existing DownloadManager video requests are reconciled; generic file/APK download remains unchanged.
- [ ] Existing Library records and Offline Player behavior remain intact.
- [ ] Security tests cover SSRF, DNS/IP validation, redirect, origin isolation, secret redaction and path traversal.

## 10. Required tests
Mock HTTP server: public 200, 206, malformed range, 416, redirects same/cross origin, HTTPS downgrade, 401/403, expired URL, changed ETag, interrupted body, MIME spoofing, HTML body disguised as octet-stream, low storage, cancellation race, process restart, legacy DownloadManager request reconciliation.

**Approval:** CEO approval of SPEC-02 is required before Phase 2 code changes.
