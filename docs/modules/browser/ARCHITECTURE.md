SPEC-01a: โครงสร้างโค้ดและ Roadmap โมดูลเบราว์เซอร์ (GeckoView)
ไฟล์ใน repo: docs/modules/browser/ARCHITECTURE.md · ใช้คู่กับ docs/modules/BROWSER_PLAN.md (ขั้น B0–B10) · อ้างอิงแกนตาม SPEC-00 · ร่างเมื่อ 2026-12-08
1. สรุป
เอกสารนี้กำหนด โครงสร้างแพ็กเกจ สัญญาโค้ด และลำดับไฟล์ที่ต้องสร้างในแต่ละขั้น ของโมดูลเบราว์เซอร์ เพื่อให้ผู้ลงมือเขียนโค้ดเดินตามได้โดยไม่ต้องออกแบบเอง ข้อเท็จจริงในหัวข้อ 2 มาจากการอ่านชื่อคลาสและลายเซ็นเมธอดในโค้ดถอดรหัสของ Firefox for Android 161.0.1 (ศึกษาเท่านั้น ไม่คัดลอกโค้ด)
ข้อเสนอหลัก: เขียน ชั้นบางของเราเองบน GeckoView (State เป็น StateFlow, UI เป็น Compose, DI เป็น Hilt) โดยยืมแนวคิดโครงสร้างของ Mozilla แต่ ไม่นำ Mozilla Android Components ทั้งชุดมาใช้ เหตุผลอยู่ในหัวข้อ 2 และ 10
2. ข้อเท็จจริงที่พบจากไฟล์ศึกษา
1.  Mozilla แบ่งเป็นชั้น: GeckoView (GeckoRuntime, GeckoSession พร้อม delegate) → ชั้นนามธรรม Engine / EngineSession → BrowserStore แบบ Redux (State + Action + Middleware) → ชุด feature-* → UI ของ Fenix
2.  GeckoSession มี delegate แยกตามหน้าที่: Content, Navigation, Progress, Permission, Prompt, MediaSession, History, SelectionAction, Print, TextInput, Scroll และ GeckoRuntime.create(context, settings) สร้าง runtime ได้ มี getWebExtensionController() และ getStorageController()
3.  EngineSession ส่งเหตุการณ์ผ่าน Observer เช่น onTitleChange, onProgress, onLoadingStateChange, onContentPermissionRequest, onPromptRequest, onMediaActivated, onMediaMetadataChanged, onMediaPlaybackStateChanged, onCrash, onProcessKilled และ onExternalResource (ส่ง url, ชื่อไฟล์, ขนาด, ชนิดไฟล์ ใช้เป็นจุดเริ่มของการดาวน์โหลด)
4.  รูปทรง State ของ Mozilla: BrowserState (รายการแท็บ, selectedTabId, closedTabs, downloads, search, extensions ฯลฯ) และ TabSessionState ที่มี ContentState (url, title, progress, loading, canGoBack, canGoForward, permissionRequestsList, promptRequests ฯลฯ)
5.  ชั้น Mozilla ผูกกับระบบของ Mozilla: EngineSession อ้างถึง Nimbus (ระบบทดลอง) และ Glean (telemetry) ในลายเซ็นเมธอด และ browser-state มีไฟล์ราว 200 ไฟล์ จึงไม่ควรนำมาทั้งชุด
3. สถาปัตยกรรม 4 ชั้นของโมดูลเรา
ชั้น
หน้าที่
พึ่งพาอะไรได้
ui
หน้าจอ Compose, ViewModel
state, tabs, search
state และ tabs
BrowserState, Action, Reducer, TabManager, ธุรกิจของแท็บ
engine (interface)
engine (interface)
สัญญาของเอนจินแบบของเราเอง
ไม่พึ่งใคร
engine/gecko
ตัวทำงานจริงด้วย GeckoView
org.mozilla.geckoview
กฎพึ่งพา (บังคับด้วย test):
• มีเฉพาะแพ็กเกจ engine/gecko ที่ import org.mozilla.geckoview ได้
• โมดูลนี้ห้ามถูก import จากแกน และห้าม import โมดูลอื่นโดยตรง สื่อสารผ่านช่องสื่อสารของแกนเท่านั้น
• ชั้นล่างห้ามรู้จักชั้นบน
4. โครงสร้างแพ็กเกจ
com.rain.browser.modules.browser/
  BrowserModule.kt              // ทำตามสัญญาโมดูลของแกน, 2 จุดเข้า
  di/BrowserModuleBindings.kt   // Hilt @IntoSet ลงทะเบียนกับแกน
  engine/
    BrowserEngine.kt            // interface
    EngineSession.kt            // interface
    EngineEvent.kt              // sealed interface ของเหตุการณ์
    gecko/
      GeckoBrowserEngine.kt     // GeckoRuntime (Singleton, สร้างแบบ lazy)
      GeckoEngineSession.kt     // GeckoSession + delegate แปลงเป็น EngineEvent
      GeckoViewHost.kt          // Composable ครอบ GeckoView (AndroidView)
  state/
    BrowserState.kt, TabState.kt
    BrowserAction.kt            // sealed interface
    BrowserReducer.kt           // ฟังก์ชันบริสุทธิ์
    BrowserStore.kt             // StateFlow, เขียนได้ที่เดียว
  tabs/
    TabManager.kt               // เปิด/ปิด/สลับแท็บ, ถือ EngineSession ต่อแท็บ
  search/
    SearchEngine.kt, SearchEngineRepository.kt
    UrlInputClassifier.kt       // แยก URL กับคำค้น
  permissions/
    WebPermissionMapper.kt      // คำขอของเว็บ -> บริการสิทธิ์ของแกน
  media/
    MediaSignalPublisher.kt     // ส่งข้อความไปช่องสื่อสารของแกน
  persist/
    TabSnapshotStore.kt         // บันทึก/คืนแท็บผ่าน Room/DataStore ของแกน
  extensions/
    ExtensionManager.kt         // ครอบ WebExtensionController (ขั้น B9)
  ui/
    BrowserScreen.kt, AddressBar.kt, TabsSheet.kt, SearchHome.kt
    BrowserViewModel.kt
test: engine/fake/FakeBrowserEngine.kt  // เอนจินปลอมสำหรับ test บน JVM
5. สัญญาหลัก (โครงโค้ด Kotlin)
interface BrowserEngine {
    fun createSession(): EngineSession
    fun warmUp()
    fun shutdown()
}

interface EngineSession {
    val id: String
    val events: Flow<EngineEvent>
    fun load(url: String)
    fun reload()
    fun stop()
    fun goBack()
    fun goForward()
    fun setActive(active: Boolean)
    fun saveState(): ByteArray?
    fun restoreState(state: ByteArray)
    fun close()
}

sealed interface EngineEvent {
    data class UrlChanged(val url: String) : EngineEvent
    data class TitleChanged(val title: String) : EngineEvent
    data class Progress(val percent: Int) : EngineEvent
    data class LoadingChanged(val loading: Boolean) : EngineEvent
    data class NavigationChanged(val canBack: Boolean, val canForward: Boolean) : EngineEvent
    data class PermissionRequested(val request: WebPermissionRequest) : EngineEvent
    data class MediaDetected(val pageUrl: String, val mediaUrl: String?, val mime: String?) : EngineEvent
    data class ExternalResource(val url: String, val fileName: String?, val sizeBytes: Long?, val mime: String?) : EngineEvent
    object Crashed : EngineEvent
}
รายละเอียดจริงของเมธอด GeckoView ที่ใช้ (ชื่อ delegate, ลายเซ็น) ต้องยืนยันจากเอกสารทางการของ Mozilla ในขั้น B1 ห้ามอาศัยโค้ดถอดรหัส
6. ข้อความผ่านช่องสื่อสารของแกน
ส่งออก: MediaDetected (พบสื่อในหน้า), ExternalResourceRequested (เบราว์เซอร์พบไฟล์ที่ควรให้โมดูลดาวน์โหลดรับไป) รับเข้า: OpenUrlRequest(url) และ SearchRequest(query) เพื่อให้โมดูลอื่นสั่งเปิดหน้าหรือค้นหา
ห้ามมีในข้อความทุกชนิด: Cookie, Authorization, Token, Referer, header ใดๆ ของคำขอ (ข้อมูลที่ Mozilla ส่งมากับ external resource ให้ตัดทิ้ง เหลือเฉพาะฟิลด์ข้างต้น) ต้องมี test ยืนยัน
7. กฎวงจรชีวิตและความปลอดภัย
• GeckoRuntime เป็น Singleton ผ่าน Hilt สร้างแบบ lazy ตอนเข้าโมดูลครั้งแรกเท่านั้น ไม่สร้างตอนแอปเริ่ม เพื่อไม่กระทบเส้นทาง UpdateGateActivity -> MainActivity
• 1 แท็บ = 1 EngineSession; เฉพาะแท็บที่เลือกเป็น active; ปิดแท็บต้อง close() session เสมอ (test กันรั่ว)
• onCrash และ process ถูกฆ่า: แท็บแสดงสถานะล่มและโหลดซ้ำได้ ห้ามทำให้แอปล้ม
• State เปลี่ยนได้ทางเดียว: Action -> Reducer -> State ห้ามแก้ State จากที่อื่น
• ไม่เก็บ telemetry ไม่เรียกบริการของ Mozilla นอกเหนือจากที่ GeckoView ทำเองภายใน (ตรวจค่าตั้งของ runtime ใน B1 และปิดสิ่งที่ปิดได้)
8. Roadmap: ขั้นงาน, ไฟล์ที่สร้าง, test ที่ต้องมี
ขั้น
ไฟล์ที่สร้าง
test ที่ต้องผ่าน
B1
RESEARCH.md (ไม่มีโค้ด)
ผู้ตรวจรับรายการไลบรารี
B2
BrowserModule, di/, ui/ แบบว่าง, ชนิดข้อความ
เมนูแสดง 2 จุดเข้า, git diff ไม่แตะแกน
B3
engine/ ทั้งหมด, gecko/, FakeBrowserEngine
บูต, เปิดหน้าได้, test สแกน import
B4
state/, tabs/, TabsSheet
Reducer, TabManager, session ถูกปิดครบ
B5
search/, AddressBar, SearchHome
UrlInputClassifier, เปลี่ยนเครื่องมือค้นหา
B6
permissions/
ทุกคำขอผ่านบริการแกน, ปฏิเสธเป็นค่าเริ่มต้น
B7
media/
ข้อความถูกส่ง, ไม่มี Cookie/Token/Referer
B8
persist/
บันทึก-คืนแท็บ, migration แบบเพิ่มอย่างเดียว
B9
extensions/
ส่วนเสริมทดสอบ 1 ตัวทำงาน, ตรวจใบอนุญาต
B10
test สถาปัตยกรรมรวม
เกณฑ์ SPEC-01 ข้อ 1-9
9. กฎบังคับของโครงสร้าง
1.  Test สถาปัตยกรรม (JUnit บน JVM สแกนไฟล์ต้นฉบับ ไม่ต้องเพิ่มไลบรารี): org.mozilla.geckoview ต้องอยู่เฉพาะใน engine/gecko; แกนห้ามอ้าง modules.browser; ห้ามมี org.mozilla.gecko.telemetry, Adjust, Sentry
2.  ทุกขั้นเริ่มจาก interface และ FakeBrowserEngine ก่อน แล้วค่อยต่อ GeckoView เพื่อให้ test ส่วนใหญ่รันบน JVM ได้
3.  ห้ามคัดลอกโค้ดจากไฟล์ที่ถอดรหัส ใช้ชื่อแนวคิด (เช่น Reducer, Observer) ได้ แต่ต้องเขียนเองจากเอกสารทางการ
4.  ทุกไลบรารีที่เพิ่มต้องอยู่ใน RESEARCH.md ที่เจ้าของอนุมัติแล้ว
10. ข้อตัดสินใจที่ต้องให้เจ้าของยืนยัน
• ชั้นบางของเราเอง (ข้อเสนอ) หรือใช้ Mozilla Android Components: เสนอแบบแรก เพราะเข้ากับ Compose + Hilt + Flow ของแกน หลีกเลี่ยงการผูกกับ Nimbus/Glean และเล็กกว่ามาก ข้อเสียคือเราต้องเขียนฟีเจอร์พื้นฐาน (แท็บ ค้นหา สิทธิ์) เอง
• เพดานขนาด APK (MB), ตัวบล็อกโฆษณาที่จะใช้ (ตรวจใบอนุญาต B9), ที่เก็บแผนของแอปอื่น
11. ผลการตัดสินใจ (2026-12-08)
• เจ้าของยืนยัน: เขียนชั้นบางของเราเองบน GeckoView ไม่ใช้ Mozilla Android Components ทั้งชุด
• ผลต่อการทำงาน: B3–B9 สร้างตามโครงในหัวข้อ 4–5 ได้เลย ไม่ต้องขออนุมัติรายตัวสำหรับ Mozilla Android Components ในขั้น B1
• ยังเปิดอยู่: เพดานขนาด APK (MB), ตัวบล็อกโฆษณา (ตรวจใบอนุญาตใน B9), ที่เก็บแผนของแอปอื่น