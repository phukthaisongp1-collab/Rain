# RAIN Browser — Homepage Redesign Technical Specification

- **Status:** DRAFT — prepared for CEO/PM review; implementation is NOT authorized until explicit approval of this specification and the commercial/data-source gates below.
- **Prepared:** 2026-11-30
- **Target app:** RAIN Browser Android (existing Kotlin/WebView application)
- **Design system:** Existing approved RAIN Cyberpunk Neon Kawaii theme.
- **Existing implementation baseline:** `feature/chrome-like-menu-implementation`; do not modify this branch as part of this documentation-only task.
- **Related project rules:** `docs/RAIN_WORKING_RULES_AND_TRACKING.md`
- **Related project tracker:** `docs/RAIN_BROWSER_CHROME_LIKE_MENU_PLAN.md`


## 0. CEO clarification — provider independence and zero-cost requirement (2026-11-30)

**This section takes precedence over any later provider-specific wording in this draft.**

The homepage is defined by the six agreed information categories and the information each category must display, not by a fixed list of websites. Google, SIAMSPORT, Investing.com, Windy, GLO, The Verge and GOAL are reference examples/candidates only; no commercial website or provider is mandatory merely because it appeared in the earlier discussion.

Mandatory requirements:
1. Total operating cost must be exactly zero. Do not add a paid plan, subscription, paid API, metered service, paid translation, paid backend, trial that later charges, or hidden-cost dependency.
2. Select the best qualifying free source for each category based on accuracy, freshness, reliability, mobile compatibility, licensing, attribution, privacy and technical feasibility.
3. Prefer official/documented public feeds and APIs or explicitly permitted widgets. No undocumented scraping, private endpoints, paywall/access-control bypass, or unauthorized copying of article bodies/images.
4. GLO remains the authoritative source of lottery-result correctness, but the app may use any suitable official free data/publication channel rather than depending on one particular GLO webpage.
5. Technology and football news must be presented in Thai. Prefer sources that publish in Thai. Translation is permitted only when the method is fully free, lawful for the source content, privacy-safe and does not create hidden costs. If no such method exists, choose a suitable Thai-language source.
6. Weather must show the user's local weather, today's forecast first and the following 7 days. Windy is optional; do not use its paid production API or randomized/test tier.
7. Stock information must cover **both Thailand SET and US markets**, displayed as separate panels because their trading sessions occur at different local times. Each panel must show its own open/closed status, last-update timestamp and data-delay label. Include a market board and charts only when a zero-cost source explicitly permits display in a public non-commercial Android app. **The initial US individual-stock list is confirmed as the Magnificent Seven:** Apple (AAPL), Microsoft (MSFT), Alphabet (GOOGL), Amazon (AMZN), NVIDIA (NVDA), Meta Platforms (META) and Tesla (TSLA). This confirms the seven US stocks to feature; it does not select a specific US index, authorize a user-editable watchlist, or settle chart range.
8. Provider-specific code must be replaceable. Changing a source must not require changing the agreed dashboard categories or redesigning the UI.
9. If no qualifying free source exists for a category, show a transparent unavailable/source-link state and report the limitation. Never incur cost or use an unauthorized workaround.

Earlier references to Windy paid pricing, Investing.com widgets, The Verge, SIAMSPORT or GOAL describe research findings or candidate sources only; they do not override this zero-cost, provider-independent direction.


## 0.1 Free-source research

Initial source/licensing and current-code audit: `docs/RAIN_HOMEPAGE_FREE_SOURCE_RESEARCH.md`. This research takes precedence over provider-specific examples below. Key finding: several technically free sources are restricted to non-commercial use or do not authorize republication inside a native app. No such source may be treated as approved until the app's distribution/monetization status and the provider terms are confirmed.

## 1. Purpose and approved product direction

Replace the current fixed Google-only welcome/home page with a RAIN-owned information dashboard containing six user-selected destinations/content areas. The dashboard is a browser start page, not a replacement for the websites themselves. Selecting a headline/card opens the relevant original website/article in the existing browser tab flow.

The six areas and owner-selected content are:

| Slot | Data category | Required content |
|---|---|---|
| 1 | Search | Normal search/home entry. Google is an initial example, not a mandatory provider; preserve the user's search-engine preference. |
| 2 | Sports news | Latest updated sports-news headlines from a free, permitted source. |
| 3 | Stocks and markets | Separate Thailand SET and US market boards/charts from free, permitted sources; independent market-session status and timestamps. |
| 4 | Local weather | Weather for the user's current area; today's forecast first, followed by a 7-day forecast. |
| 5A | Lottery results | Official GLO lottery results during the specified Thailand date windows. GLO remains the authority for result correctness; the data-delivery channel may vary if officially permitted. |
| 5B | Technology news | Latest technology news presented in Thai from a free, permitted source. |
| 6 | Gold prices and currency | Display Thai gold prices and US-market gold prices, plus the Thai baht (THB) exchange rate against the US dollar (USD), using free, permitted sources. |

Slot 5 intentionally contains two data categories. It must not be treated as a seventh layout slot.

The named sites in earlier discussions (Google, SIAMSPORT, Investing.com, Windy, GLO, The Verge and GOAL) are examples/candidates only. RAIN is defined by the information displayed, not by a fixed list of websites. Provider choices must remain replaceable.

## 2. Visual and interaction requirements

1. Use the existing Neon Kawaii tokens, typography, local assets, spacing and component conventions already implemented in RAIN. Do not create a second theme or introduce an unrelated visual language.
2. Use dark surfaces with the approved cyan/magenta accents. News text, stock values, weather values and source labels must remain legible; glow is decorative and must not reduce contrast.
3. Preserve the existing app toolbar/address bar, tab system, navigation policy, WebView security boundaries, private-browsing process boundary and existing browser actions.
4. The dashboard itself is RAIN-owned UI. Third-party website content opened in a browser tab remains site-controlled and must not be restyled or rewritten.
5. Cards must show a clear source identity, last-updated time where data is refreshed, loading state, empty state, stale-data state and recoverable error state.
6. Tapping a news headline opens its canonical source URL in the current normal tab unless the user explicitly chooses a new-tab action. Tapping the Google area opens the normal Google homepage/search experience. Tapping market/weather/GLO source controls opens the relevant source page.
7. Avoid auto-opening external tabs, popups or background pages. Refreshing data must not create browser tabs.
8. Support narrow Android screens, large system font scale, portrait/landscape, TalkBack labels and touch targets consistent with the existing accessibility baseline.
9. No ads, third-party scripts, remote executable code, or hidden tracking are to be injected into the dashboard.

## 3. Slot behavior

### 3.1 Search — normal homepage/search entry

- Display the normal Google homepage/search experience as currently expected by the user.
- Preserve the existing search engine preference as a separate setting; do not silently change the selected search engine.
- Do not convert this slot into a Google news feed or custom search-results scraper.

### 3.2 Sports news — latest updated headlines

- Show the newest available sports-news items, with title, thumbnail when legitimately provided, publication time and source attribution.
- Prefer an official RSS/feed/API or an explicitly licensed embed.
- Do not scrape undocumented HTML endpoints or copy full article bodies/images without permission.
- If only a headline/feed summary is licensed/available, show that limited preview and open SIAMSPORT for the full story.
- The exact feed endpoint, update cadence, image permissions and attribution must be verified during implementation research before selecting an adapter.

### 3.3 Stocks and markets — board and charts

- The user specifically requested a stock board and stock charts, not generic financial headlines.
- Prefer Investing.com's officially offered embeddable webmaster widgets, subject to their current terms and the exact widget's mobile/responsive behavior.
- Investing.com support currently states that it does not offer public API access and directs developers to its embeddable widgets; do not scrape private endpoints or reverse-engineer the app/site.
- The US individual-stock list is confirmed as the Magnificent Seven: Apple (AAPL), Microsoft (MSFT), Alphabet (GOOGL), Amazon (AMZN), NVIDIA (NVDA), Meta Platforms (META) and Tesla (TSLA). Do not silently expand or replace this initial list. The specific SET instruments/index, any US index, chart timeframe, and permitted data source remain unresolved and must be confirmed before implementation.
- Show provider attribution and any required branding/disclaimer. Never fabricate or extrapolate delayed/real-time status.
- If the permitted official widget cannot be embedded in the Android dashboard reliably, show a source card that opens Investing.com rather than using an unsupported scraping workaround.

### 3.4 Local weather — today + 7 days

- Ask Android for location permission only when needed and explain that location is used to show local weather.
- Use foreground/while-in-use location only; no background location, geofencing or continuous tracking.
- If permission is denied or location is unavailable, provide manual location selection and do not block the rest of the dashboard.
- Today's forecast is the primary presentation. Show the next 7 days as secondary, compact forecast information.
- Clearly label forecast issue/update time, units and weather source/model when available. Never present sample/test values as live weather.
- Windy's Point Forecast API provides machine-readable forecasts for coordinates. Its published testing tier returns randomized/modified values and is for development only; it is not permitted for production integration. The published Professional tier is paid (currently listed at €990/year) and has usage/model restrictions. API terms also impose key-protection, attribution, use and redistribution restrictions.
- Therefore no Windy API key may be embedded in the APK, no trial/test key may be used in production, and no paid subscription may be purchased or assumed without CEO approval. Before implementation, obtain written confirmation that the intended display and data flow in a publicly distributed browser app are permitted by Windy's current terms. If not approved, the slot must open Windy.com and any alternate weather-data provider requires separate CEO approval.
- Windy logo/attribution requirements and model/source attribution must be respected if licensed integration is approved.

### 3.5 Lottery results — official results on specified dates

- Use the official Government Lottery Office data catalogue/API where available; do not scrape unofficial result aggregators.
- Show the official results page/data during these local Thailand date windows:
  - From the 29th day of the previous calendar month through the 3rd day of the current month, inclusive.
  - From the 15th through the 18th day of the current month, inclusive.
- Evaluate windows using the `Asia/Bangkok` calendar date. Handle month/year rollover correctly (including January).
- Outside these windows, hide the detailed result panel or show a compact next-draw/official-results entry; do not show stale results as if newly drawn.
- On a scheduled draw date, show results only after the official source publishes them. If the source has not published results yet, clearly state that results are not yet available.
- Official draw dates may be changed by GLO; the app must follow the official published draw date rather than assuming every draw is always on the 1st and 16th.
- Show draw date, source and retrieval/update time. Provide a direct link to the official GLO result page.
- Verify current API schema, access conditions, rate limits, data licence and response behavior before implementation.

### 3.6 Technology news — latest updates in Thai

- Show latest technology-news headlines from The Verge with a permitted thumbnail, original publication time, Thai title and Thai summary.
- Prefer an official RSS/feed or licensed syndication source. Do not scrape article pages or copy full article text/images without permission.
- Thai translation must be generated only from content RAIN is permitted to process. The default preview should be a translated headline and short summary, not a republished full article.
- Each item must retain the original title/source, canonical article URL, original publication date and a clear link to the English original.
- Translation provider, API, cost/quota, key storage, privacy/data transfer, retention and failure behavior are unresolved. No external translation service, SDK or API key may be added before explicit CEO approval.
- If translation is unavailable, show the original headline with a clear English label and allow opening the original; never show a failed or partial translation as complete.

### 3.7 Gold prices and currency — Thailand and US

- Show the current published Thai gold prices and the corresponding US-market gold price information in clearly separated, clearly labeled sections.
- Show the THB/USD exchange rate so users can understand the Thai-baht/US-dollar conversion context.
- Identify the exact quote type, unit, currency and market/source for every value. Do not compare unlike measures (for example, Thai gold bar prices versus a US spot quote) without clearly explaining the distinction and any conversion basis.
- Show source attribution, retrieval/update timestamp and any delay or indicative-quote label. Never describe stale, delayed, indicative or closed-market values as live.
- Use only free sources whose current terms explicitly permit display in a public, strictly non-commercial Android app. No paid API, subscription, metered service, undocumented endpoint, scraping or embedded personal API key is allowed.
- The preferred source is not fixed. Verify the official source, publication frequency, units, market conventions, licensing, attribution and technical access before selecting a provider.
- If no qualifying source is available, show a transparent unavailable/source-navigation state rather than inventing or silently substituting values.

## 4. Data acquisition and security architecture constraints

This document does not approve a new app architecture. During implementation planning, inspect the exact current branch source and propose the smallest compatible integration with the existing MainActivity/home-page lifecycle and Neon UI components.

Required constraints:
- No undocumented HTML scraping, private API reverse engineering, bypassing paywalls, authentication, bot controls or access restrictions.
- Use official public APIs, documented feeds, licensed widgets or source-page navigation only.
- Do not embed provider secrets/API keys in the APK. Any provider requiring a protected secret needs an approved secure backend or must be excluded; adding a backend is not authorized by this specification.
- Do not add new network, analytics, advertising or translation dependencies without a specific approved rationale.
- Use HTTPS, strict host allowlists for provider requests, bounded response sizes/timeouts, safe parsing and graceful error handling.
- Do not execute third-party JavaScript in a privileged WebView or expose NativeBridge to dashboard content.
- Do not forward browser cookies, credentials, location or other personal data to news/market providers.
- Location coordinates may be sent only to the approved weather provider after permission and terms approval; do not retain precise location beyond the minimum required for the selected experience.
- Cache only what source terms permit. Display data freshness; do not present cached content as current.
- Refresh only while the dashboard is visible or on an explicitly approved refresh schedule. No continuous background polling or background location.
- User can refresh manually. Network failures must not prevent normal browser navigation or opening Google.

## 5. Proposed default presentation (subject to CEO/PM approval)

- Google search/home panel at the top.
- SIAMSPORT and GOAL news cards grouped as sports/football news.
- Investing.com board/chart panel.
- Windy today panel with compact 7-day strip.
- A combined GLO + The Verge section with an internal switch or two clearly separated sub-cards; the GLO result panel follows its date-window rule.
- Use responsive single-column cards on narrow screens and compact two-column arrangements only where content remains readable.
- Show a small source label and relative/absolute update time on every dynamic panel.
- Do not auto-rotate, auto-play or move content unexpectedly.

The ordering above is a proposal, not a separately confirmed user decision. The user's confirmed decisions are the six source/content selections in Section 1.

## 6. Refresh, cache and failure behavior — proposed defaults

These are implementation defaults for review, not final approvals:
- News feeds: refresh on dashboard entry when cached data is stale; proposed freshness window 15 minutes.
- Market widget: follow the official widget's refresh behavior and data-delay disclosures; do not independently poll or scrape.
- Weather: refresh on dashboard entry when stale; proposed freshness window 60 minutes; location lookup only after permission.
- GLO: check official results on dashboard entry during the specified windows; outside those windows do not poll for result updates.
- Translation: translate once per new permitted feed item and cache only as allowed by the source/provider terms.
- Add manual refresh and per-panel retry.
- Preserve last successful content with a visible stale timestamp when refresh fails.
- Proposed maximum card counts: 5 sports headlines, 5 technology headlines, 5 football headlines. These are proposed limits to keep the start page concise.

All cache durations and card counts require final approval or may be adjusted in the final task breakdown.

## 7. Licensing, provider and decision gates

The following are hard gates; they must not be silently resolved by scraping or by incurring cost:

| Gate | Current finding | Required decision before implementation |
|---|---|---|
| Windy data | Point Forecast test data is not production data; Professional plan currently lists €990/year; published terms impose use, key, attribution and redistribution restrictions | CEO must approve cost and receive confirmation that the RAIN public app use is licensed; otherwise choose Windy website-only or approve another provider |
| Investing.com | No public API; official support points to embeddable webmaster widgets and their terms | Confirm the exact widgets/instruments and terms; no scraping fallback |
| News sources | Official feeds/API availability and thumbnail/republication permissions must be checked per source | Use only documented/licensed fields; headline-only fallback where necessary |
| Translation | Provider, cost, quotas and personal-data processing are undecided | CEO approval required before adding provider/dependency/key |
| GLO | Official catalogue exposes API resources for latest and date-specific results | Verify schema, auth, limits and permitted use before integration |
| Homepage order/layout | Content selection is approved; exact layout/order is not fully decided | Approve the proposed presentation or amend it before implementation |

## 8. Acceptance criteria

- HP-STOCK-01: Dashboard contains separate SET and US market panels; each uses its own exchange timezone/session schedule and does not reuse the other market's open/closed state.
- HP-STOCK-02: Each quote/chart clearly shows source, last update time and any delay; stale/closed-session data is never labeled live.
- HP-STOCK-03: Only use data sources whose terms permit display in a public non-commercial Android app at zero operating cost; no scraping, paid APIs or embedded personal secrets.
- HP-STOCK-04: The initial US individual-stock list contains exactly the seven owner-confirmed Magnificent Seven symbols: AAPL, MSFT, GOOGL, AMZN, NVDA, META and TSLA; do not imply a user-editable watchlist or a selected US index unless separately approved.

- HP-01: New normal tabs and Home show the RAIN dashboard; Google remains available as the normal Google search/home panel.
- HP-02: Existing search-engine preference remains unchanged and independent of the dashboard.
- HP-03: SIAMSPORT panel displays only successfully retrieved, attributable latest sports headlines and opens canonical source URLs.
- HP-04: Investing.com panel uses an approved official widget or opens the source page; no scraped/private API data is used.
- HP-05: Weather uses a permitted production data source, shows today's forecast first and 7-day forecast second, and requests location only with user permission.
- HP-06: Denied/unavailable location offers manual location selection and leaves other dashboard panels usable.
- HP-07: GLO result display follows the exact Thailand date windows and only shows results confirmed by the official source.
- HP-08: The Verge displays permitted latest headlines with Thai headline/summary only when an approved translation path is available; original source and URL remain accessible.
- HP-09: GOAL displays latest Thai football headlines; English-only items are translated only through an approved provider.
- HP-10: Each panel has loading, empty, stale, retry and error states; one provider failure does not break the rest of the dashboard.
- HP-11: No undocumented scraping, paywall bypass, private endpoint reverse engineering, secret embedded in APK, or unauthorized full-article republication.
- HP-12: Dashboard uses the existing Neon design system and remains accessible at supported screen sizes/font scales.
- HP-13: Opening a story uses existing tab/navigation behavior and does not create unexpected tabs or bypass navigation guards.
- HP-14: Existing tab/session restoration, bookmarks, downloads, private browsing, menu, update gate and release behavior are not regressed.
- HP-15: Tests cover date-window boundaries/month rollover, feed parsing, malformed/oversized responses, stale cache, translation failure, location denied, and provider/network errors.
- HP-16: Documentation records provider terms, attribution, credentials/configuration, data freshness and limitations.
- HP-GOLD-01: Slot 6 displays Thai gold prices and US-market gold prices as clearly distinguished values with source, unit and currency labels.
- HP-GOLD-02: Slot 6 displays the THB/USD exchange rate with source and update timestamp.
- HP-GOLD-03: Gold and currency values use only free sources explicitly permitting display in RAIN's public non-commercial Android app; no scraping, paid services or embedded personal secrets.
- HP-GOLD-04: Delayed, indicative, stale or closed-market values are labeled accurately and never presented as live.

## 9. Required implementation research before coding

1. Re-read the active working rules, master tracker and this approved specification.
2. Inspect the latest implementation branch files and exact existing home-page flow; do not rely on old file names or memory.
3. Identify the current Google home URL and search engine preference boundaries.
4. Verify official feed/API/widget endpoints and current terms for SIAMSPORT, Investing.com, Windy, GLO, The Verge and GOAL.
5. Confirm translation-provider selection and CEO approval before integration.
6. Resolve the Windy licensing/cost gate before any production integration.
7. Produce a file-level implementation plan with additive/minimal integration and test plan.
8. Only then implement on a dedicated feature branch and submit a PR. Do not merge or publish an APK without separate explicit approval.

## 10. Explicit non-goals

- Replacing the WebView engine or changing browser architecture.
- Replacing the approved Neon theme.
- Changing app identity, applicationId, Keystore, Signing Certificate, version/signing policy or Release workflow.
- Changing existing search-engine settings.
- Adding background location or continuous tracking.
- Scraping private endpoints or republishing full copyrighted articles.
- Adding a translation service, paid data subscription, server/backend or new dependency without approval.
- Merging PRs, publishing an Official APK or creating a GitHub Release.

## 11. Owner decisions and confirmations

1. **Confirmed 2026-11-30:** RAIN is strictly non-commercial: no advertising, paid features, subscriptions or other monetization. Non-commercial data licenses may be considered, subject to their remaining attribution, redistribution and embedding terms.
2. **Confirmed 2026-11-30:** Show both Thailand SET and US markets in separate panels. The initial US individual-stock list is the Magnificent Seven: AAPL, MSFT, GOOGL, AMZN, NVDA, META and TSLA.
3. **Confirmed 2026-11-30:** Slot 6 is changed from football news to gold prices and currency: Thai gold prices, US-market gold prices, and THB/USD exchange rate. Exact quote types/units and qualifying free sources remain subject to research.
4. Approve the proposed native dashboard integration plan and final source shortlist before source-code implementation.
4. Proposed dashboard ordering, combined slot-5 presentation, refresh intervals and card limits remain proposals unless separately approved.

**Implementation status:** Not started. Strictly non-commercial distribution is confirmed; gold/FX and other source selection and file-level plan approval remain pending. This is a planning/specification document only. No application source code, manifest, dependencies, release settings, Keystore, Signing Certificate or Release workflow were changed.


## 13. Initial free-source research outcome (2026-11-30)

- **Weather candidate:** Thailand Meteorological Department (TMD) publishes a no-cost 7-day province forecast dataset/API with Open Data Common licensing and no access condition in the Government Data Catalog. TMD's own service terms permit public dissemination without commercial benefit with attribution; commercial redistribution requires permission. The high-resolution coordinate forecast API requires an OAuth access token and must not have a private token embedded in the APK. See `docs/RAIN_HOMEPAGE_FREE_SOURCE_RESEARCH.md`.
- **Technology-news candidate:** Blognone publishes an official Atom feed and permits republication under CC BY 3.0 with author username and original-link attribution. Use text fields only until image rights are verified.
- **Lottery:** GLO's official result dataset exposes latest/date-specific API resources, but the catalog marks the data license Creative Commons Non-Commercial (Any), and the resource page does not expose a usable response schema. Confirm the permitted app use and current API details with GLO before implementing result cards.
- **Stocks:** SET's official market-data APIs are paid. TradingView's widgets are free to embed but its terms restrict commercial usage and require attribution; the widget also conflicts with the current no-third-party-script dashboard constraint. No stock-data provider is approved yet.
- **Sports/football news:** No Thai-language feed has yet been verified as both free and licensed for republication inside a native app. Sanook's official RSS terms limit republication to websites; Thairath requires written permission for external use; Thai PBS and GOAL terms restrict copying/republication or scraping. Do not use these sources for app cards without explicit permission.
- **No-cost rule:** No paid fallback is permitted. If a category has no qualifying source, the dashboard must disclose the limitation and offer a source-navigation fallback.
- **Open decision:** Confirm whether RAIN will be distributed strictly as a non-commercial app (no advertising, paid features, subscription, or commercial promotion). This materially affects TMD, GLO, Open-Meteo and TradingView licensing eligibility.
- **Confirmed decision (2026-11-30):** Both Thailand SET and US markets are required, shown in separate panels with independent trading status/timestamps because their sessions differ. Exact instruments/watchlist and chart range remain open pending a qualifying source.
