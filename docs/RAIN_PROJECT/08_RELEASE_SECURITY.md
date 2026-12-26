# RAIN — Release, Update และ Security

> **Architecture note:** RAIN uses the Browser-Centric direction in 02_DECISIONS.md §9.1. Legacy Core Hub & Spoke references in historical security/release records do not define the current product architecture. Security, privacy, signing, update and release safeguards remain in force.


## 1. App identity และ update compatibility

| รายการ | ข้อกำหนด |
|---|---|
| Application ID | `com.rain.browser` |
| Existing base | 0.1.9 / versionCode 10 |
| Target product version | 1.0.0 |
| Target versionCode | มากกว่า 10 |
| Install behavior | ต้องติดตั้งทับได้ ไม่ต้อง uninstall หรือ clear data |
| Keystore | ใช้ของเดิม |
| Signing Certificate | ต้องตรงกับของเดิม |
| Release Workflow | คงเดิม |

เป้าหมาย update-over ต้องพิสูจน์ด้วย signed candidate และ physical-device test จริง เอกสาร/CI อย่างเดียวไม่ยืนยันว่าเครื่องผู้ใช้ติดตั้งทับได้

## 2. Protected actions

ห้ามทำโดยไม่มี Owner approval:
- เปลี่ยน Keystore, Signing Certificate, package ID, updater หรือ release configuration
- แก้ Release Workflow หรือ version assertions
- สร้าง tag, GitHub Release, Candidate APK หรือ Official APK
- Merge PR หรือ update `main`
- Force-push/reset `main` หรือ branch ที่มี open PR
- ลบ source branches, commits หรือหลักฐานต้นฉบับ

## 3. Update verification

ก่อนทดสอบ update ต้องตรวจ:
1. Application ID และ versionName/versionCode
2. Signing certificate fingerprint ตรงกับ identity เดิม
3. APK SHA-256 และ artifact provenance
4. Release metadata ตรงกับ APK
5. Install over existing app โดยไม่ uninstall/clear data
6. App launch, data continuity, updater และ rollback/failure behavior

CI signing check ไม่ใช่หลักฐานแทนการเทียบ certificate ของแอปที่ติดตั้งจริง หากยังไม่มี device evidence ให้ระบุ NOT VERIFIED

## 4. Network / browser security

- enforce HTTPS/Origin/redirect/SSRF policies
- ห้ามส่ง credentials ผ่าน Core messages
- จำกัด request headers และ authorization context ตาม module policy
- ป้องกัน private IP/local network access, DNS rebinding, redirect abuse และ path traversal
- ป้องกัน sensitive URL/token ใน logs, UI, notification และ crash reports
- private browsing ต้องแยก storage/profile และล้างข้อมูลตาม lifecycle ที่กำหนด
- ไม่ bypass DRM, paywall หรือ access controls

## 5. Third-party licensing

การใช้ dependency/source ต้อง pin revision และตรวจ license, notices, source availability, generated files, dependency closure, build reproducibility และ redistribution obligations

Media3/FFmpeg audio dependency มี LGPL/source-relinking และ codec patent review ที่ยังเป็น public distribution gate ในเอกสาร evidence ที่ตรวจได้ ห้ามอ้างว่าผ่าน legal clearance แล้ว

Mozilla source reuse ต้องตรวจเป็นราย component และได้รับ approval; research ไม่เท่ากับ production dependency approval

## 6. Release status

เอกสารนี้ไม่สั่งให้เพิ่ม versionCode, เปลี่ยน workflow, สร้าง APK หรือเผยแพร่ release การดำเนินการดังกล่าวต้องผ่าน approval และ gate แยกตาม Owner Decisions


## 7. Pinned release / licensing evidence

เอกสาร pre-update audit ระบุ expected signing-certificate SHA-256:
`d1b9587fd636c1e0e92a5718576381aadbc72190f5c927f45e7d4ebe0eadb592`

ค่านี้เป็น fingerprint ที่บันทึกใน CI/reference audit ไม่ใช่หลักฐานว่าได้อ่าน certificate จาก APK ที่ติดตั้งบนอุปกรณ์จริงแล้ว ต้องตรวจเทียบกับ installed app ใน acceptance gate

Media3/FFmpeg audio dependency มี pinned artifact/source/build evidence และ notice แต่ LGPL 2.1 Section 6 corresponding-source/relinking adequacy และ codec patent obligations ยังเป็น public-distribution gate ในเอกสารที่ตรวจพบ ไม่ถือว่าได้รับ legal clearance

## 8. INSEE B3 native diagnostic license/provenance gate — 2026-12-13

The B3 INSEE diagnostic license/provenance audit is recorded in `docs/RAIN_PROJECT/B3_INSEE_LICENSE_AUDIT.md` on `main`. Its initial evidence was reviewed from PR #112 / the consolidated B3 work; the current main-only execution boundary is recorded in that audit's §9.

The audit found that:
- Mozilla's root `LICENSE` points to the generated `toolkit/content/license.html`; the pinned source build generates this from `license.html.mako` and `licenses.json`.
- Individual JSAPI source files inspected carry MPL 2.0 notices, but this does not prove the full license closure of all code linked into `libmozjs` / `libmozglue`.
- The current RAIN workflow does not retain an exact-build source/license manifest, generated license disclosure, complete SBOM/notices or full ELF dependency closure.
- The NDK r30 archive is version/checksum pinned. The exact `libc++_shared.so` runtime license/notice evidence for that archive is still required.
- `--without-intl-api` is not a complete third-party/generated-source audit.

**Policy:** Native diagnostic artifacts remain NOT CLEARED for upload or transfer. A non-publishing CI evidence-generation change may be prepared for review, but binary upload/transfer requires a separate explicit Owner approval after evidence closure. This is not legal advice or a legal clearance.

No artifact was uploaded, no source was checked out on the phone, and no APK/app integration, release workflow, signing or Quality Gate was changed. Runtime tests and N4/N9 remain OPEN.


### 8.1 Main-only B3 execution boundary — 2026-12-22

B3 CI compiled the pinned SpiderMonkey source for ARM64 and x86_64, compiled the RAIN-owned JNI runtime and executed the standalone harness only inside an ephemeral Android 16 Emulator. The workflow uploaded non-binary logs and provenance evidence; it did not package an INSEE APK, upload native libraries, transfer binaries to the Owner's phone, or integrate SpiderMonkey into the RAIN application.

The License/Provenance audit remains BLOCKED for app integration, APK packaging, transfer or redistribution. A successful build/runtime test is not a license grant. The tooling SBOM still contains 9 components without a license declaration requiring review. No Release workflow, signing configuration or Keystore was changed.

 
## 9. Reverse Engineering does not waive Security, License or Release gates

Reference-app study may inform threat modeling, process isolation, permission boundaries, origin handling, storage separation, update safety and recovery. Every applicable Phase must inspect relevant security and lifecycle paths in both archives and compare them with RAIN's current threat model. Record exact paths and evidence limitations; decompiled static inspection is not proof that a control is effective at runtime.

Reference findings cannot weaken RAIN security invariants or authorize credentials in Core payloads, trust-all TLS, permission bypass, DRM/paywall/access-control bypass, unsafe storage, or unreviewed native code. Source, dependency, binary and asset reuse remains prohibited unless exact provenance, license/notices, dependency closure, security/ABI review and separate Owner approval are complete. Signing, keystore, release workflow and distribution boundaries remain unchanged. See `04_BROWSER.md §25` and `10_QUALITY.md §21`.
