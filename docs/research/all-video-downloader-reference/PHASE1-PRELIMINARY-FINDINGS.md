# All Video Downloader & Player — Phase 1 Preliminary Findings

วันที่บันทึก: 2026-12-06  
สถานะ: **ข้อมูลเบื้องต้นจาก Decompiled Source — ยังไม่ใช่ผลวิจัยฉบับสมบูรณ์**  
แหล่งข้อมูล: APK ที่ผู้ใช้เตรียมไว้ใน Termux และ JADX decompiled source ภายใต้ `~/storage/shared/Download/RAIN-Research/`

## 1. ขอบเขตและข้อจำกัดของหลักฐาน

- APK ที่ตรวจไว้ก่อนหน้าเป็น package `videoplayer.videodownloader.downloader`, versionName `2.0.1`, versionCode `101`; ใช้ JADX 1.5.7 และมีรายงาน decompilation errors 256 รายการ
- Decompiled source อาจไม่สมบูรณ์ ชื่อคลาส/เมธอดจำนวนมากถูก obfuscate และบางคลาสเป็น synthetic dispatcher ที่รวมหลายงานไว้ใน switch เดียว
- รายงานนี้บันทึกเฉพาะสิ่งที่เชื่อมโยงกับโค้ดที่ตรวจแล้ว ไม่ถือว่าการพบชื่อคลาสหรือ header ที่ถูกเข้ารหัสเป็นหลักฐานยืนยันความสามารถปลายทาง
- ยังไม่มีการยืนยันพฤติกรรม runtime ครบทุกกรณี และยังไม่ได้ตรวจ Download Engine/Service จนถึงตัวเขียนข้อมูลลงไฟล์

## 2. Browser และ WebView integration

### 2.1 BrowserActivity

จากรายงานและโค้ดที่ตรวจ:
- `BrowserActivity` สืบทอดจาก `ThemableBrowserActivity`
- ใน `onCreate` มีการตั้งค่า UI ที่เกี่ยวกับ Download FAB, parsing view, จำนวนวิดีโอ และ download drawer
- Event handler ที่รับ `ro3` แสดง flow สถานะ parsing: สถานะหนึ่งเพิ่ม URL และแสดง parsing view; อีกสถานะหนึ่งซ่อน parsing view; เมื่อสถานะสำเร็จจะตรวจรายการผ่าน `c69.M().J(url)` และ `c69.M().D(url)` ก่อนเปิด manual/automatic download drawer
- ข้อสังเกตนี้ยืนยันการเชื่อม Browser UI กับ media parsing/download selection flow แต่ยังไม่ยืนยันทุกเงื่อนไขการตรวจจับ

### 2.2 WebView setup — `defpackage/qg3.java`

พบการตั้งค่า:
- `setWebChromeClient(new gg3(...))`
- `setWebViewClient(new ug3(...))`
- `setDownloadListener(new kg3())`
- WebSettings ที่เห็นใน snippet มี DOM storage, cache, database และ zoom settings

จึงยืนยันได้ว่า WebView ใช้ทั้ง WebChromeClient, WebViewClient และ Android DownloadListener เป็นจุดเชื่อมต่อหลักบางส่วน

### 2.3 DownloadListener — `defpackage/kg3.java`

พบว่า `kg3` implements Android `DownloadListener`:
- `onDownloadStart(url, userAgent, contentDisposition, mimeType, contentLength)` รับ metadata จาก WebView
- อ่าน URL/title ของหน้าเว็บปัจจุบันจาก WebView
- เรียก `l40.l(...)` เพื่อตรวจเงื่อนไขก่อนส่งต่อ
- ส่งข้อมูลไป `c69.M().A(...)`
- `c69.A(...)` สร้างข้อมูลรายการ `ht6`, อ่าน Cookie ผ่าน `CookieManager.getInstance().getCookie(url)`, ประเมินชื่อไฟล์ด้วย `URLUtil.guessFileName` และเรียก `j(...)`

ข้อสรุป: มีเส้นทางรับไฟล์ดาวน์โหลดมาตรฐานจาก WebView พร้อม metadata และ Cookie ของ URL ที่เกี่ยวข้อง แต่ยังไม่สรุปว่าทุก Cookie/Header ถูกส่งไปยังทุก download transport

## 3. Media parsing และ request observation

### 3.1 WebViewClient — `defpackage/ug3.java`

จาก grep พบ callback:
- `onLoadResource`
- `onPageFinished`
- `onPageStarted`
- `shouldInterceptRequest`
- `shouldOverrideUrlLoading`
- error callbacks รวมถึง HTTP/renderer errors

มี snippet ของ `shouldInterceptRequest` ที่อ่าน request/response-related data บางส่วน แต่ยังไม่ได้ไล่ method เต็มและยังไม่สามารถยืนยันกฎตรวจจับ media, MIME filters หรือ URL patterns ได้

### 3.2 Browser event และ download drawer

จาก `BrowserActivity` event handler:
- มีสถานะ parsing และ URL ที่ถูกส่งเข้ามา
- ใช้ `c69.M().J(url)` เพื่ออ่านรายการที่เกี่ยวข้องกับ URL
- ใช้ `c69.M().D(url)` เป็นเงื่อนไขเพิ่มเติมก่อนเลือก drawer
- เปิด `download_manual_drawer` หรือ `download_drawer` ตามผลตรวจ

ความหมายเชิง UX ที่ยืนยันได้: แอปมีทั้งเส้นทางแสดงรายการให้ผู้ใช้จัดการ/เลือก และเส้นทางเปิด drawer ดาวน์โหลดอีกแบบหนึ่ง แต่ยังไม่ทราบกฎการตัดสินใจทั้งหมด

## 4. Download metadata, deduplication และ scheduling — `defpackage/c69.java`

### 4.1 Entry point `A(...)`

พบว่า:
- สร้าง metadata object `ht6` ผ่าน `si6.G(...)`
- เก็บ content length ที่รับเข้ามา
- อ่าน Cookie ของ URL ผ่าน Android CookieManager
- เดาชื่อไฟล์ด้วย `URLUtil.guessFileName` และประเมินชนิด/นามสกุลผ่าน `xj.F().E(...)`
- ส่งต่อเข้า `j(context, ht6)`

### 4.2 Queue/waiting map

จาก `j(...)` และ `l(ht6)`:
- มีการตัดสินใจว่าจะส่งเข้า `d(context, ht6)` หรือเก็บไว้ใน map
- `l(ht6)` เก็บรายการเป็น ArrayList ภายใน HashMap โดยใช้ URL เป็น key
- `D(url)` ตรวจรายการที่ได้จาก `J(url)` และใช้สถานะของรายการประกอบการตัดสินใจ

ข้อควรระวัง: ยังไม่ทราบความหมายของทุก field/status ใน `ht6`; จึงยังไม่เรียกกลไกนี้ว่า concurrent download queue ที่สมบูรณ์

### 4.3 Processing method `d(context, ht6)`

จาก snippet ที่ตรวจ:
- มี map อีกชุดสำหรับติดตามรายการตาม URL
- มีการเตรียมข้อมูลเพิ่มเติมผ่าน `oo0.x(...)` เมื่อข้อมูลบาง field ว่าง
- มีการตรวจค่า `ht6.i` ซึ่งสัมพันธ์กับขนาดข้อมูล
- พบการส่งงานผ่าน `x76.i().p(new l94(...))` ในกรณีที่ต้องตรวจ/เติมข้อมูล
- พบการเรียก `k41.c(...)` และ `k41.d(ht6)` ในบางเส้นทาง

ข้อจำกัด: output ของ JADX มี warning เรื่อง duplicated blocks และ snippet ที่ได้รับยังไม่ครบทุกบรรทัด จึงไม่สรุปลำดับการเริ่ม download จริงจาก method นี้เพียงอย่างเดียว


### 4.4 Callback/state update — `defpackage/k41.java`

ตรวจเนื้อหา `k41.java` บรรทัด 1–110 แล้วพบว่า:

- `k41.d(ht6)` ส่ง event object `um6` ซึ่งบรรจุ `ht6` ผ่าน `gu1.b().f(...)`
- จากนั้นเลือกค้นหารายการข้อมูลด้วย `si6.E(context, ht6.p)` เมื่อ `ht6.c()` เป็นจริง หรือ `si6.o(context, ht6.a)` ในอีก branch
- หากพบ `c25` และค่า `r` ยังไม่มากกว่า 0 จะกำหนด `c25.r = ht6.i` แล้วเรียก `si6.b0(context, c25)`
- `k41.c(str, arrayList, boolean)` สร้าง `ns6` ที่บรรจุ URL, ArrayList และ flag ก่อนส่งผ่าน Event Bus เดียวกัน

ข้อสรุป: จากโค้ดที่ตรวจ `k41.d()` ทำหน้าที่แจ้ง event และปรับปรุง/บันทึกข้อมูล metadata ของรายการ ไม่ใช่หลักฐานว่าเป็นตัวรับ bytes หรือ Download Engine โดยตรง ส่วน `k41.c()` เป็นการส่ง event ที่มี URL และรายการข้อมูลประกอบ

ข้อควรระวัง: คลาส `k41` ยังมีเมธอดอื่นที่ไม่เกี่ยวกับ download flow โดยตรง เช่น `b(ms3)` ซึ่งสร้าง MediaCodec adapter; ห้ามเหมารวมว่าทั้งคลาสเป็นส่วนของระบบดาวน์โหลด


### 4.5 SQLite-backed download record lookup/update — `defpackage/si6.java`

ตรวจ snippet ของ `si6.java` เพิ่มเติมแล้วพบหลักฐานดังนี้:

- `si6.E(context, str)` เรียก `y61.b(context).rawQuery(..., new String[]{str})` แล้วแปลง Cursor เป็น `c25` ผ่าน `C(cursor)` เมื่อพบแถว
- `si6.o(context, str)` ใช้ SQLite `rawQuery(...)` และแปลงผลเป็น `c25` ในลักษณะเดียวกัน
- `si6.b0(context, c25)` สร้าง `ContentValues` แล้วเรียก `SQLiteDatabase.update(...)` โดยใช้ `c25.m()` เป็นค่าที่จะบันทึก
- โค้ดปิด Cursor ในเส้นทางปกติและ exception handling ที่มองเห็นใน snippet

ข้อสรุปที่ยืนยันได้: เส้นทางที่ `k41.d(ht6)` เรียกใช้ `si6.E/o/b0` เชื่อมกับ SQLite database สำหรับค้นหา record และอัปเดตข้อมูล record จริง ไม่ใช่เพียงเก็บสถานะไว้ใน in-memory map เท่านั้น

ข้อจำกัด: ชื่อตาราง, column และ SQL ถูกซ่อนด้วย string obfuscation ใน snippet ที่ได้รับ จึงยังไม่ระบุ schema, ความหมายของ column ที่อัปเดต, transaction policy, index หรือความทนทานต่อ process death จากหลักฐานชุดนี้เพียงอย่างเดียว และการพบ SQLite ใน metadata path ยังไม่ยืนยันว่าไฟล์ดาวน์โหลดจริงถูกเขียนผ่าน SQLite (ไฟล์จริงย่อมต้องตรวจเส้นทาง I/O แยกต่างหาก)

## 5. HTTP probing และ media URL extraction — `defpackage/l94.java`, Case 13

ยืนยันได้ว่า `l94` เป็น synthetic class ที่ implements `Runnable` และมีหลาย switch cases; constructor ที่ถูกเรียกจาก `c69.d(...)` กำหนด case index เป็น 13 และส่ง `ht6` กับ `Context` เข้าไป

จาก Case 13:
- สร้าง Request ด้วย `r55` และ URL จาก `ht6.a`
- เพิ่ม request headers จาก fields `ht6.n` และ `ht6.m` เมื่อมีค่า (ชื่อ header ถูก obfuscate ใน decompiled output จึงยังไม่ระบุชื่อจริง)
- ส่ง request ผ่าน `c15` โดยเลือก `qr7.s()` หรือ `qr7.t()` ตาม branch
- อ่าน response status และ headers ผ่าน `b75`
- มี branch ที่อ่านข้อมูลขนาดไฟล์/ชนิดข้อมูล แล้วอัปเดต `ht6.i` และแจ้ง `q53.l.d(ht6)`
- ใน branch ที่ `ht6.c()` เป็นจริง พบการ parse URL/list ผ่าน `jp0`, เลือก URL หนึ่งรายการจาก list, สร้าง request พร้อม headers เพิ่มเติม และอ่านค่าจาก response
- ใน branch ปกติ พบการเรียก `to0.i0(...)` เพื่อสร้างรายการ candidate `yn3`; จากนั้นสร้าง `ht6` ใหม่และส่งต่อด้วย `c69.M().f(context, ht6)`

ข้อสรุปที่ปลอดภัย:
- มี HTTP request/probing เพื่ออ่าน metadata จาก response
- มีการแยก URL/candidate media ออกจากข้อมูลที่ได้ และส่ง candidate กลับเข้าสู่ระบบจัดการรายการ
- มีการคำนวณขนาดข้อมูลใน branch ที่ parse URL/list โดยใช้ค่าจาก response และตัวแปรจำนวนรายการ/ขนาดช่วง
- **ยังไม่มีหลักฐานเพียงพอที่จะยืนยันว่าเป็น HTTP byte-range download หรือ segmented download จริง**; ห้ามตีความสูตรคำนวณที่เห็นว่าเป็นหลักฐานของ Range support โดยไม่ตรวจ request/response semantics เพิ่ม
- ไม่ควรถอดรหัสหรือเผยแพร่ URL token, Cookie หรือข้อมูล session จริงในรายงาน

## 6. Confirmed / Inferred / Unknown

### Confirmed from inspected source
- WebView ถูกติดตั้ง WebChromeClient, WebViewClient และ DownloadListener
- DownloadListener รับ URL, User-Agent, Content-Disposition, MIME type และ content length
- มีการอ่าน Cookie ผ่าน Android CookieManager ใน entry point `c69.A(...)`
- มี media parsing state และ download drawer flow ใน BrowserActivity
- มี metadata object `ht6`, URL-keyed maps/lists และการตรวจรายการก่อนส่งต่อ
- เส้นทาง `k41.d()` ใช้ `si6.E/o()` ค้นหา record ผ่าน SQLite `rawQuery` และ `si6.b0()` อัปเดต record ผ่าน `SQLiteDatabase.update`
- Case 13 ของ `l94` ทำ HTTP request/probing และมีเส้นทางสร้าง media candidates ผ่าน `to0.i0(...)`

### Inferred — ต้องตรวจเพิ่ม
- `c69` น่าจะทำหน้าที่ประสานงาน/จัดการรายการดาวน์โหลดหลายสถานะ
- `k41.d(ht6)` ยืนยันการส่ง event และอัปเดต/บันทึก metadata record ผ่าน `si6`; ยังไม่ใช่หลักฐานของ byte-transfer engine
- `k41.c(...)` ส่ง URL และรายการข้อมูลผ่าน Event Bus
- `to0.i0(...)` น่าจะเป็นตัวแยกหรือสร้าง candidate media records แต่ต้องอ่าน implementation ก่อนยืนยันรายละเอียด

### Unknown / Research Required
- ความหมายที่แน่นอนของ fields ใน `ht6` และ status values
- กฎ media detection ใน `ug3.shouldInterceptRequest` และ `onLoadResource`
- implementation ของ `to0.i0(...)` และโครงสร้าง `yn3`
- implementation ของ `q53`, `vx3` และ callback chain; schema/column/transaction/index ของ SQLite ใน `si6` ยังไม่ทราบ และยังต้องตรวจ file-output path แยกจาก metadata database
- ตัว Download Engine ที่รับ bytes, เขียนไฟล์, progress, pause/resume/cancel/retry
- Service, WorkManager/foreground service, notifications และ process-death recovery
- concurrent download policy, integrity checks, storage handling และ duplicate filename logic
- HLS/M3U8, DASH/MPD, audio/video quality selection และ stream assembly
- Player/File Manager integration และ runtime behavior

## 7. Next Research Steps

1. ตรวจผู้รับ Event Bus ของ `k41.d()`/`k41.c()` และ implementation ส่วนที่เหลือของ `si6`/`y61` เพื่อระบุ SQLite schema และ persistence/state flow
2. ตรวจ `q53.java` และจุดกำหนดค่า `q53.l`
3. ตรวจ `vx3.java` และ `l94` call chain เพื่อแยก metadata probing ออกจาก download transfer
4. ตรวจ `to0.java` และ `yn3` เพื่อยืนยัน media candidate extraction
5. ตรวจ `ug3.java` แบบเจาะจงใน `shouldInterceptRequest` และ `onLoadResource`
6. ไล่จาก callback ไปยัง Service/Executor/Network client และ file output
7. ตรวจ manifest, services, receivers, permissions, notification และ storage implementation
8. ศึกษา HLS/DASH, Player และ File Manager ต่อจากหลักฐาน source/resources
9. ทำ Chrome Android research แยกเป็น workstream ของ Phase 1
10. รวม Feature Inventory และ Evidence Map ก่อนขอปิด Phase 1

## 8. Security and Research Boundaries

- ใช้ผลวิจัยเพื่อออกแบบ implementation ใหม่ของ RAIN เท่านั้น ไม่คัดลอก proprietary source/assets/branding
- ทดสอบเฉพาะเว็บไซต์และสื่อที่ผู้ใช้มีสิทธิ์เข้าถึง
- ไม่ bypass DRM, paywall, authentication หรือ anti-bot/access controls
- ปกปิด Cookie, authorization headers, signed URLs, tokens และข้อมูลผู้ใช้ใน log/report
- ยังไม่เริ่ม implementation จนกว่า Architecture Blueprint และ Technical Specification จะได้รับอนุมัติ


## 9. Native string decoder and SQLiteOpenHelper — `y61.java`, `w50.java`, `Decoder.java`, `libdtcore.so`

วันที่ตรวจเพิ่มเติม: 2026-12-06  
แหล่งหลักฐาน: Decompiled Java source และ ARM64 split APK ที่ผู้ใช้ตรวจใน Termux

### 9.1 Java-side decoder dispatch

จาก `w50.l(String, String)`:

- เมื่อ `Decoder.a == true` จะเรียก `Decoder.decodeBytesNative(str, str2)` และแปลงผลเป็น UTF-8 String
- เมื่อ `Decoder.a == false` จะคืน bytes ของ argument แรกเป็น UTF-8 โดยตรง ซึ่งไม่ได้ยืนยันว่าเป็นผลถอดรหัส
- `Decoder` static initializer พยายาม `System.loadLibrary("dtcore")`; หากสำเร็จตั้ง `Decoder.a = true` และหากล้มเหลวตั้งเป็น false
- `Decoder` ประกาศ native methods ได้แก่ `decodeBytesNative`, `getAllJsonNative` และ `stringTwistNative`

### 9.2 SQLite helper initialization — `defpackage/y61.java`

ตรวจ source พบว่า:

- `y61` extends `SQLiteOpenHelper` และใช้ singleton แบบ `volatile` พร้อม synchronized initialization
- สร้าง helper ด้วย application context, database name ที่ได้จาก `w50.l(...)` และ database version `1`
- schema SQL ถูก decode ผ่าน `w50.l(...)` แล้วเก็บใน field `b`
- เปิด Write-Ahead Logging ด้วย `setWriteAheadLoggingEnabled(true)`
- `onCreate(SQLiteDatabase)` เรียก `execSQL(this.b)`
- `onUpgrade(SQLiteDatabase, int, int)` เป็น empty method ใน source ที่ตรวจ

Confirmed: helper ใช้ SQLiteOpenHelper, DB version 1, WAL enabled และ executes schema SQL on create.  
Unknown: database filename, decoded schema/table/column names, migration behavior เมื่อ version เปลี่ยน และเหตุผลที่ onUpgrade ว่าง

### 9.3 Native library evidence — `libdtcore.so`

ผู้ใช้ตรวจไฟล์ `RAIN-Research/split_config.arm64_v8a.apk` และพบ `lib/arm64-v8a/libdtcore.so` ขนาด 21,992 bytes; แตกสำเนาวิจัยไปยัง `RAIN-Research/Native/lib/arm64-v8a/libdtcore.so` โดยไม่แก้ APK ต้นฉบับ

ผล `readelf -h` ยืนยัน ELF64, little-endian, shared object (DYN), machine AArch64.

ผล `readelf -Ws` พบ exported JNI symbols:
- `Java_industries_deepthought_decode_Decoder_decodeBytesNative`
- `Java_industries_deepthought_decode_Decoder_getAllJsonNative`
- `Java_industries_deepthought_decode_Decoder_stringTwistNative`
- `JNI_OnLoad`
- รวมถึง `decodeNative`, `decodeZipNative`, `decodeAudioNative`, `decodeStringNative`, `decodeStringServer`, `readFileNative`, `getAllIntroJson` และ `openAt`

Dynamic dependencies ที่เห็นจาก `readelf -d`: `libandroid.so`, `liblog.so`, `libm.so`, `libdl.so`, `libc.so`. การไม่พบ SQLite/OpenSSL ใน NEEDED list ไม่ได้พิสูจน์ว่าไม่มี implementation หรือ static/internal use.

`strings -a` พบชื่อ JNI symbols และข้อความ build toolchain; ยังไม่พบ URL, endpoint หรือชื่อ crypto algorithm ที่ยืนยันได้จาก string filter ที่ใช้

### 9.4 Confirmed / Inferred / Unknown

**Confirmed**
- Java decoder ใช้ native dispatch เมื่อ `Decoder.a` เป็น true และพยายามโหลด `dtcore`.
- ARM64 split APK มี `libdtcore.so`; ELF header และ JNI symbols ยืนยัน architecture และ exported entry points.
- SQLite helper `y61` สร้าง database ผ่าน obfuscated database name/schema, version 1, WAL enabled และ empty `onUpgrade`.
- Native library export มีฟังก์ชันด้าน byte/string/ZIP/audio decode และ file/JSON access ตามชื่อ symbols.

**Inferred — ต้องตรวจ implementation เพิ่ม**
- `dtcore` เป็นส่วนสำคัญของ string/config decoding path ใน Java.
- Native library อาจรองรับการ decode ข้อมูลหลายชนิด แต่ชื่อ symbol เพียงอย่างเดียวไม่ยืนยัน input/output contract หรือ behavior.

**Unknown / Research Required**
- Algorithm, key derivation, parameter semantics และ exact behavior ของ `decodeBytesNative`.
- Implementation ของ JNI methods และความสัมพันธ์ระหว่าง `decodeBytesNative`, `decodeNative`, `decodeZipNative` และ methods อื่น.
- Decoded database filename/schema และ migration strategy.
- ยังไม่ได้ตรวจ disassembly/decompilation ของ native function; ยังไม่มีข้อสรุป algorithm หรือ security properties.
- ยังไม่ยืนยันว่า Native Library เกี่ยวข้องกับการถ่ายโอน bytes ของ media downloads; ห้ามเหมารวม decodeAudioNative เป็น download engine.

### 9.5 Next research steps

1. ตรวจ disassembly ของ exported `decodeBytesNative` และ JNI registration/dispatch โดยคงไฟล์ต้นฉบับแบบ read-only.
2. ตรวจ JNI methods ที่เกี่ยวข้องเพื่อหา call graph และ input/output handling.
3. ถอดรหัส database name/schema เฉพาะเพื่อทำความเข้าใจ metadata persistence โดยไม่เผยแพร่ secret/session data.
4. เชื่อม native findings กลับไปยัง Java call sites ก่อนสรุปหน้าที่.


## 9.6 Native decoder disassembly — libdtcore.so (เพิ่มเติม, 2026-12-06)

หลักฐานจากคำสั่ง objdump/readelf ที่ผู้ใช้รันใน Termux บนไฟล์ RAIN-Research/Native/lib/arm64-v8a/libdtcore.so

### lilllilili — Base64URL-style decoder

**Confirmed**
- พบ alphabet table ที่ .rodata address 0x1228 เป็น ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_ ซึ่งตรงกับ Base64URL alphabet.
- ฟังก์ชัน lilllilili อยู่ที่ 0x2a40 ขนาด 844 bytes (0x34c) และมีรูปแบบการรวมกลุ่มอักขระ 4 ตัวเป็นข้อมูลสูงสุด 3 bytes พร้อมจัดการ padding/กลุ่มท้ายตาม assembly ที่ตรวจ.
- decodeBytesNative มี call ไปยัง lilllilili@plt ที่ 0x44a0.

**ข้อจำกัด**
- การพบ Base64URL decoder ใน native library ไม่ได้พิสูจน์ว่า input ทุกชนิดของแอปถูกเข้ารหัสด้วยรูปแบบนี้ หรือเป็นกลไกป้องกันข้อมูลที่มีความปลอดภัย.

### decodeBytesNative — JNI byte decoding path

**Confirmed**
- JNI function อยู่ที่ 0x4300 ขนาด 1,252 bytes (0x4e4).
- disassembly ก่อนหน้าแสดงการใช้ getpid, fopen, fgets, fclose ใน branch หนึ่ง, การเรียก JNI เพื่อรับ/สร้างข้อมูล Java, การจัดสรร buffer และการแปลงข้อมูลด้วย XOR.
- มีการเรียก lilllilili@plt และมีการเรียก strstr@plt ที่ 0x4498 รวมถึง strchr@plt ที่ 0x44c8, 0x44d8, 0x44e8, 0x44f8, 0x473c, 0x474c, 0x475c และ 0x476c.
- การกรอง output ด้วย grep แสดงเฉพาะ call ที่ตรง pattern จึงไม่ใช่ disassembly ครบทุกคำสั่ง.

**Unknown**
- ยังไม่ยืนยัน input contract, รูปแบบ prefix/marker, ความหมายของอักขระที่ตรวจ, XOR key/ตาราง, output format และความสัมพันธ์กับข้อมูล JSON/config.
- ยังไม่สรุปว่าเป็น cryptographic encryption หรือเป็นเพียง obfuscation/encoding.

### stringTwistNative และ decryptDataAndConvertToString

**Confirmed**
- stringTwistNative อยู่ที่ 0x3bc4 ขนาด 480 bytes (0x1e0); assembly แสดงการแปลงข้อมูลจาก Java UTF-16 โดยคัด low byte ของ code unit ลง buffer แบบ byte ต่อเนื่อง แล้วเรียก decryptDataAndConvertToString@plt ที่ 0x3d30.
- decryptDataAndConvertToString อยู่ที่ 0x3380 ขนาด 540 bytes (0x21c).
- ในลูป 0x34e0–0x3530 มีการอ่าน 16-bit unit (ldrh), อ่าน key byte จากอีก buffer (ldrb), ทำ XOR (eor) และเขียนกลับเป็น 16-bit unit (strh) เมื่อผลไม่เป็นศูนย์; ตัวชี้ข้อมูลขยับ 4 bytes ต่อรอบ และ key pointer ขยับ 1 byte ต่อรอบ.
- มีการเรียก JNI หลายตำแหน่งผ่าน function table; ยังไม่ระบุชื่อ JNI function จาก offset เพียงอย่างเดียว.

**Unknown**
- ยังไม่ทราบแหล่งที่มาของ key buffer, สูตรคำนวณ index อย่างครบถ้วน, ความหมายของ UTF-16 buffer, string literals ที่ถูกส่งเข้า JNI และผลลัพธ์ที่ caller คาดหวัง.
- ห้ามสรุปว่าเป็น cipher มาตรฐานหรืออ้างระดับความปลอดภัยจาก XOR loop เพียงอย่างเดียว.

### getAllJsonNative — file-read/error-handling path

**Confirmed**
- JNI function อยู่ที่ 0x3714.
- เรียก setjmp@plt; ใน error branch เรียก JNI callback ที่รับ string constants แล้วกำหนดผลลัพธ์เป็น null.
- ใน branch ที่มี input string ไม่เป็น null เรียก readFile@plt และส่งผลกลับ Java.
- มี longjmp@plt ใน branch ที่ input เป็น null หลังการตั้ง jump context.

**Unknown**
- ยังไม่ทราบไฟล์ที่อ่าน, รูปแบบข้อมูล, ความหมายของ arguments ที่ส่งให้ readFile หรือว่าเนื้อหาเป็น JSON จริงหรือไม่. ชื่อ getAllJsonNative เพียงอย่างเดียวไม่เพียงพอที่จะยืนยัน data format.

### JNI interpretation boundary

Android JNI documentation อธิบายว่า JNIEnv เป็น interface ผ่าน function table; ดังนั้น indirect calls ผ่าน offset ใน assembly เป็นการเรียกผ่าน JNI table ได้ แต่การระบุชื่อ method ต้อง map offset กับ JNI specification/header และตรวจชนิด/ลำดับ arguments ให้ตรงกัน. เอกสารอ้างอิง: https://developer.android.com/ndk/guides/jni-tips

### Updated Confirmed / Inferred / Unknown

**Confirmed**
- Native library มี Base64URL-style alphabet/decoder path.
- decodeBytesNative มีการเรียก Base64URL-style decoder, ตรวจข้อความด้วย strstr/strchr และมี buffer/XOR operations ใน assembly ที่ตรวจ.
- stringTwistNative แปลง low byte จาก Java UTF-16 code units ก่อนเรียก helper.
- decryptDataAndConvertToString มี XOR ระหว่าง 16-bit data units กับ key bytes จากอีก buffer.
- getAllJsonNative มี setjmp/longjmp error path และเรียก readFile ใน branch ปกติที่ตรวจ.

**Inferred — ต้องตรวจเพิ่ม**
- Native functions เหล่านี้น่าจะเป็นส่วนหนึ่งของ data/config/string decoding และ file access layer.
- ชื่อ getAllJsonNative และ symbol names บ่งชี้เจตนาของผู้พัฒนา แต่ยังไม่ยืนยัน data format หรือ behavior ทั้งหมด.

**Unknown / Research Required**
- Java call sites และ caller-provided arguments ของ JNI methods ทั้งหมด.
- Exact decode pipeline, marker/prefix rules, XOR key source/index semantics และ output contracts.
- readFile implementation, file path source และ actual file contents.
- ความสัมพันธ์ระหว่าง native decode path กับ download/media engine; ยังไม่มีหลักฐานว่าเป็น byte-transfer engine.

### Next research steps

1. ตรวจ Java call sites ของ decodeBytesNative, getAllJsonNative และ stringTwistNative เพื่อ map arguments/return values.
2. ตรวจ disassembly รอบ 0x4460–0x4520 และ 0x4700–0x47e0 แบบเต็มเพื่อเข้าใจ branches ที่ strstr/strchr ใช้.
3. ตรวจ readFile implementation และผู้เรียก โดยไม่เปิดเผย tokens, cookies หรือข้อมูล session.
4. เชื่อม native decoder กับ Java decoder/config call chain ก่อนสรุปหน้าที่.
5. ZIP bundle ที่ Termux กำลังสร้างยังไม่ใช่หลักฐานที่ตรวจแล้ว; ปรับ inventory หลังได้รับและตรวจไฟล์จริงเท่านั้น.
