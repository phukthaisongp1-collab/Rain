# RAIN Homepage — Free Data Source and Integration Research

- Date: 2026-11-30
- Repository: `phukthaisongp1-collab/Rain`
- Baseline branch: `feature/chrome-like-menu-implementation`
- Baseline commit inspected: `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`
- Status: Initial research; non-commercial distribution confirmed by owner on 2026-11-30; not an implementation authorization.
- Cost requirement: zero operating cost. No paid API, subscription, metered service, paid translation, paid backend or hidden-cost dependency.

## 1. Product rule

The six dashboard categories are fixed; named websites are not. A provider is only a candidate after its current terms, cost, freshness, reliability, attribution, privacy and technical compatibility have been checked. Prefer official, documented, free sources. No undocumented scraping, private endpoints, paywall bypass or unauthorized republication.

A free API is not automatically licensed for every app distribution model. RAIN's owner confirmed on 2026-11-30 that the app will be strictly non-commercial: no advertising, paid features, subscriptions or other monetization. Non-commercial-only sources may therefore proceed to technical/license verification, while all attribution and source-specific restrictions still apply.

## 2. Source findings

### 2.1 Local weather — TMD is the preferred Thai-source candidate

**Evidence**
- TMD states that current and forecast weather data is supplied without charge. It allows public dissemination for non-commercial purposes when the source (TMD) is credited; commercial redistribution requires permission.
- The Government Data Catalog lists the TMD 7-day province forecast as public data, Open Data Common, with no access condition and an update schedule of Monday/Wednesday/Friday. The documented `WeatherForecast7Days` API supports a province filter and a public demo UID/key; its documentation marks authentication as not required. Verify the live endpoint and current response before implementation.
- The official TMD API catalog lists `WeatherForecast7Days` and `WeatherForecast7DaysByRegion`. The 7-day dataset is province/region based, so it is suitable for a local province forecast but not a precise point forecast.
- TMD also publishes RSS feeds for regional forecasts and local observation stations. The station feed can be selected by the closest supported station if the user grants location permission, or by a manually selected province.
- TMD's high-resolution NWP coordinate API requires a registered OAuth access token. A private token must not be embedded in the APK. Do not use that API unless a secure, zero-cost authorized credential path is established.

**Recommendation**
- First evaluate the public 7-day province API/RSS using a TMD station/province selected by the user. Show today's forecast first and the next 7 days after it.
- Use TMD attribution on the card and link to the official TMD forecast.
- Do not request background location. If exact coordinates are not necessary, a user-selected province or nearest public TMD station is preferable.
- RAIN's strictly non-commercial distribution status was confirmed by the owner on 2026-11-30. TMD remains subject to attribution, endpoint/schema verification and its current terms.

Official references:
- https://www.tmd.go.th/service/tmdData
- https://data.go.th/dataset/c4-1-2-1-7
- https://data.go.th/dataset/c4-1-2-1-7
- https://data.tmd.go.th/api/index1.php
- https://www.tmd.go.th/service/rss
- https://data.tmd.go.th/nwpapi/doc/main/getting_start.html

### 2.2 Weather alternative — Open-Meteo

- No API key or sign-up is required.
- Free API access is limited to non-commercial use (up to 10,000 calls/day); weather data is CC BY 4.0 and requires attribution.
- Commercial API use requires a paid plan, which is not permitted by the zero-cost rule.
- RAIN's strictly non-commercial distribution status was confirmed on 2026-11-30. Open-Meteo remains an optional alternative only if TMD does not meet coverage/quality needs and the current API terms are rechecked.

Official reference: https://open-meteo.com/

### 2.3 Technology news — Blognone is a qualifying candidate

- Blognone provides an official Atom feed.
- Blognone states that its content is licensed under Creative Commons Attribution 3.0 and can be republished without prior permission if the author's username is credited and the original article is linked.
- Use Thai headline and a short permitted summary, retain author/source attribution and canonical URL.
- Do not reuse article images until their individual image rights are verified; use text-only cards initially.

Official references:
- https://www.blognone.com/follow
- https://www.blognone.com/contact
- Feed URL shown by Blognone: https://www.blognone.com/atom.xml

### 2.4 Sports and football news — no app-cleared Thai feed yet

Findings:
- Sanook offers official sports and football RSS feeds, but its current terms limit RSS republication to content explicitly provided through its official RSS feature and to the user's website. They prohibit other forms of republication without written permission. A native RAIN app dashboard is not assumed to qualify as the user's website.
- Thairath's terms require written permission for use of RSS content by other websites and impose further restrictions.
- Thai PBS terms reserve copyright and prohibit copying/republication of its website material without permission.
- GOAL terms allow only a single copy for private, non-commercial viewing, prohibit copying/distribution for business use without permission, and prohibit scraping/text mining.
- SIAMSPORT has not yet been verified to provide a documented feed/API with terms that authorize in-app republication.

**Recommendation**
- Do not scrape any of these sites or republish their headlines/images in dashboard cards without explicit permission.
- Continue searching for a Thai sports/football publisher with a clearly documented license that permits in-app display. If none is found, show a transparent source-navigation card rather than unauthorized headlines.

References:
- https://www.sanook.com/termservice/
- https://news.sanook.com/rss/
- https://www.thairath.co.th/terms-condition
- https://www.thaipbs.or.th/org/terms-and-conditions/
- https://www.goal.com/th/ข้อตกฎหมาย/เงื่อนไขและข้อตกลง

### 2.5 Lottery results — GLO is authoritative, license/schema gate remains

- GLO's official data catalog lists resources for latest lottery results and results by draw date.
- The catalog identifies the dataset as open data but labels its license Creative Commons Non-Commercial (Any).
- The individual API resource pages show access condition "GLO Public Used", but do not expose a current response schema or clearly readable endpoint details in the catalog page. The resources were last updated in the catalog on 7 March 2024.
- GLO must remain the authority for result correctness. Do not use unofficial result aggregators as the source of truth.

**Recommendation**
- Use only an official GLO API or official publication channel after confirming current endpoint, schema, rate limits, draw-date behavior and the license for use in RAIN.
- RAIN's strictly non-commercial distribution status was confirmed on 2026-11-30, so the catalog's non-commercial license is directionally compatible. Still confirm that the license applies to in-app display, and verify the current API endpoint, schema, rate limits and draw-date behavior with GLO before implementation.
- Keep the existing date-window rules in Asia/Bangkok: previous month 29th through current month 3rd, and current month 15th through 18th inclusive.

References:
- https://gdcatalog.glo.or.th/th/dataset/dataset_c4-9_01
- https://gdcatalog.glo.or.th/dataset/dataset_c4-9_01/resource/0846af20-af93-498c-91d9-644a885733f7
- https://gdcatalog.glo.or.th/dataset/dataset_c4-9_01/resource/a4d750a4-f8a0-41f3-b62f-99ad97cd680a

### 2.6 Stocks and charts — both Thailand SET and US markets are required

**Owner decision (2026-11-30):** Display both Thailand's SET market and the US stock market. The two markets must be presented as separate sections because their trading sessions occur at different local times. Show each market's own status (open, closed, pre-market/after-hours only when the source provides it), last update timestamp and data-delay label. Never imply that a stale/closed-market quote is live.

Findings:
- SET's official API market-data services require an API key and paid service; the current official pricing research lists THB 15,000/month for personal/internal use. SET's own website offers some market data free to view, but this research has not established a license permitting extraction and redistribution of that data inside RAIN. Treat the official website as a safe navigation fallback unless SET confirms in-app display rights.
- TradingView offers free embeddable widgets for charts, market overview and stock-market lists. Its display-only/attribution restrictions and embed terms must be checked against native-app use, even though RAIN is confirmed non-commercial. The widgets rely on externally hosted JavaScript and do not meet the current native-dashboard no-third-party-script security constraint without a separately reviewed isolated surface.
- Twelve Data advertises a free Basic tier with US real-time quotes and a daily request allowance, but current plan/licensing research indicates the free tier is restricted to internal non-display use; it is not cleared for displaying quotes in a public app.
- Other free API tiers commonly restrict display or redistribution, provide only end-of-day data, or require credentials that must not be embedded in a public APK. A technically callable free endpoint is not sufficient proof of display rights.
- No undocumented stock-data endpoint or scraping fallback is allowed.

**Recommendation**
- SET paid data remains excluded. RAIN's strictly non-commercial status removes one TradingView commercial-use concern, but does not resolve its display-only license, attribution, third-party widget script, or native-app embedding constraints. Do not embed the widget until those terms are confirmed.
- If no qualifying zero-cost source is found, offer direct links to official market pages and report that in-dashboard stock data/charts are unavailable under the current zero-cost/security constraints.
- Confirm the market/instruments before selecting a widget or source. Do not assume the user wants SET only or US markets only.

References:
- https://www.set.or.th/th/services/connectivity-and-data/data/realtime
- https://www.set.or.th/app/online-data/market-data
- https://www.tradingview.com/widget/
- https://www.tradingview.com/policies/

## 3. Current RAIN implementation baseline

Inspected on `feature/chrome-like-menu-implementation` at `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`:

- `MainActivity.showWelcomePage()` currently sets the active tab URL/title to `GOOGLE_HOME_URL` and calls `webView.loadUrl(GOOGLE_HOME_URL)`.
- `GOOGLE_HOME_URL` is `https://www.google.com/`.
- `WELCOME_PAGE` is a large static HTML constant inside `MainActivity.kt`; no other reference to this constant was found in that file. It contains a static Bangkok weather label and is not the active home path in the inspected source.
- `WebViewFactory.create()` enables JavaScript and injects `RainNativeBridge` into browser WebViews under the configured origin rules. The dashboard must not expose that bridge to third-party content or run third-party widget scripts in the privileged browser WebView.
- `app/build.gradle.kts` already includes OkHttp 4.12.0. No feed parser or weather dependency is currently declared; standard Android XML parsing plus existing OkHttp may be sufficient after a source adapter is approved.
- `AndroidManifest.xml` already declares fine/coarse location permissions, but that does not itself establish that a safe app-owned dashboard location-permission flow exists.
- The app's current search-engine preference must remain independent from the dashboard's content providers.

**Planning implication**
- The home flow must be changed from the direct Google URL to a RAIN-owned dashboard while preserving the active tab/session and normal search-engine setting.
- Dashboard content should be isolated from privileged browser JavaScript bridges. A native RAIN-owned view or a separately configured bridge-free rendering surface is a candidate; final file-level design must be reviewed before implementation.
- Do not add a backend, paid dependency, new third-party script, secret key, background location or change to the browser engine as an unapproved workaround.

## 4. Repository state checked

- PR #71 remains open/Draft/unmerged. Feature branch: `feature/chrome-like-menu-implementation`.
- Feature branch head: `7f55a22f27f9ffd2bb14bc4dc17bff9fc4df448a`.
- Compare against `main`: 199 commits ahead, 0 behind, 49 changed files.
- CI run #702 (`46339866982`) for the feature head passed. This is automated CI evidence, not physical-device acceptance.
- PR #72 remains open/Draft/unmerged and contains documentation only.
- No app source code, manifest, dependency, Keystore, Signing Certificate, Release workflow, Official APK or GitHub Release was changed by this research.

## 5. Decisions required before final provider selection/implementation

1. **Confirmed:** RAIN will be strictly non-commercial: no advertising, paid features, subscriptions or other monetization. Confirmed by the owner on 2026-11-30. This permits evaluation of non-commercial-only sources but does not waive any source-specific restrictions.
2. **Confirmed:** Show both Thailand SET and US stock markets in separate panels because their trading hours differ. Exact instruments/watchlist and chart range remain open until data-source rights and coverage are verified.
3. **Open:** Approve the final source shortlist and any separately isolated official market-widget approach, if a widget is still the only qualifying free chart source.

Implementation remains blocked only on the unresolved category/source and technical approvals above; do not add paid services, secret keys or unauthorized scraping.


## 6. Proposed file-level integration plan (review only; no coding authorized)

This is the smallest currently visible additive integration candidate based on the inspected source. It must be reviewed and approved before implementation.

| File | Proposed responsibility | Change type |
|---|---|---|
| `app/src/main/java/com/rain/browser/MainActivity.kt` | Change blank/new-tab home handling so a blank tab displays the RAIN dashboard instead of loading `GOOGLE_HOME_URL`; update `showActiveTab()` to attach the dashboard for blank tabs and the existing WebView for navigated tabs; preserve tab/session state and existing search-engine settings. | Modify existing file |
| `app/src/main/java/com/rain/browser/home/HomeDashboardView.kt` | New native RAIN-owned dashboard view using existing Neon resources; render category cards, loading/empty/stale/error states and source attribution. | New file |
| `app/src/main/java/com/rain/browser/home/HomeDataRepository.kt` | Coordinate approved source adapters, caching and freshness metadata; avoid background polling. | New file |
| `app/src/main/java/com/rain/browser/home/WeatherDataSource.kt` | Fetch and parse approved TMD 7-day forecast data/RSS using existing OkHttp and Android XML parsing; map a selected province/station and provide manual fallback. | New file, after license confirmation |
| `app/src/main/java/com/rain/browser/home/TechnologyNewsDataSource.kt` | Parse Blognone Atom feed; keep author, publication time and canonical URL; no image reuse until rights are confirmed. | New file |
| `app/src/main/java/com/rain/browser/home/SportsNewsDataSource.kt` | Adapter interface only until a Thai sports feed with explicit in-app republication rights is found. | New file, source pending |
| `app/src/main/java/com/rain/browser/home/FootballNewsDataSource.kt` | Adapter interface only until a Thai football feed with explicit in-app republication rights is found. | New file, source pending |
| `app/src/main/java/com/rain/browser/home/LotteryDataSource.kt` | GLO official API adapter, only after non-commercial license and current schema/access details are confirmed; preserve Asia/Bangkok date-window logic. | New file, source pending |
| `app/src/main/java/com/rain/browser/home/MarketDataSource.kt` | Adapter contract only until a fully free and permitted market data/chart source is approved. | New file, source pending |
| `app/src/main/res/values/strings.xml` and `values-th/strings.xml` | Add localized labels, source attributions and fallback/error strings. | Modify existing files |

**Security/architecture note:** `activity_main.xml` already provides `webview_container`, a FrameLayout into which `MainActivity.showActiveTab()` attaches the active WebView. A native dashboard view can use this same container without creating a second WebView, changing the WebView engine, modifying `WebViewFactory`, injecting third-party JavaScript or exposing `RainNativeBridge` to dashboard content. This is preferred over loading provider widgets inside the privileged browser WebView.

**Dependencies:** Existing OkHttp 4.12.0 is available. Standard Android XML/Atom parsing should be evaluated before adding any dependency. No new dependency or backend is proposed.

**Location:** Fine/coarse permissions already exist in the manifest, but runtime permission handling, rationale, foreground-only behavior and manual province selection still need a focused source review. Do not add background location.

**Implementation gates:** no coding until the owner confirms RAIN's commercial/non-commercial distribution status, confirms the stock market/instruments, and approves the final free-source shortlist and this file-level plan. The sports, football, GLO and stock adapters must not fabricate data or silently fall back to scraping.


## 2.7 Gold prices and currency — source research pending

**Owner decision (2026-11-30):** Homepage slot 6 is changed from football news to financial reference data. Show Thai gold prices, US-market gold prices, and the THB/USD exchange rate.

- No provider is approved yet. Identify official or otherwise clearly licensed zero-cost sources that explicitly permit display in RAIN's public, strictly non-commercial Android app.
- Verify quote type, unit, currency, market convention, publication frequency, update timestamp, delay/indicative status, attribution, terms and API/feed access before implementation.
- Keep Thai and US gold values clearly distinguished; do not imply that different gold products/units are directly comparable without stating the basis.
- Do not scrape websites, use undocumented endpoints, pay for market data, embed personal API keys or present stale/delayed/indicative values as live.
- If no qualifying source is found, use a transparent source-navigation/unavailable state. No fabricated values.
