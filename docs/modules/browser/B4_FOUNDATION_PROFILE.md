# B4 Web Platform Foundation — Declared Support Profile v2

> **Document status — historical-evidence:** B4 Foundation Profile เป็น scope ที่อนุมัติในสถาปัตยกรรมก่อน Reboot; เก็บเป็นหลักฐานและ candidate สำหรับ Audit เท่านั้น ไม่ใช่ข้อกำหนด implementation ปัจจุบันโดยอัตโนมัติ.

**Status:** Owner-approved implementation scope (2026-12-22)  
**Phase:** B4 — Web Platform Foundation  
**Implementation boundary:** RAIN-owned Kotlin foundation in the existing `:app` Gradle module. This profile is deliberately a bounded subset, not a claim of browser-standard completeness or Firefox parity.

## 1. Non-goals and hard boundaries

- No layout, line layout, text shaping, font fallback, paint, rasterization, compositing, viewport rendering, hit testing or frame output; these belong to B5.
- No URL navigation, HTTP(S), TLS, redirects, DNS, sockets, subresource fetching, cache, cookies, fetch/XHR, service workers or network access; these belong to B7 or later approved phases.
- No SpiderMonkey/INSEE native library linkage, packaging, binary transfer or redistribution while the INSEE License/Provenance gate is BLOCKED.
- No WebView, GeckoView or legacy RAIN-Research implementation as the engine implementation.
- No Core contract changes and no feature-to-feature dependencies.
- No credential-bearing request context. Resource interfaces must reject Cookie, Authorization, Proxy-Authorization, Referer, Token and arbitrary raw headers.

## 2. HTML tokenizer and tree construction

Supported token classes:
- Start tags, end tags, text, comments and doctype.
- Tag and attribute names are ASCII-case-insensitive and normalized to lowercase.
- Attribute values: double-quoted, single-quoted and unquoted; duplicate attributes keep the first value.
- Character references: amp, lt, gt, quot, apos and decimal/hex numeric references for valid Unicode scalar values.
- Whitespace handling and EOF recovery for incomplete tags/comments.

Supported structural elements:
- Document structure: html, head, body, title, meta, link, base.
- Text/phrasing: div, span, p, br, hr, a, strong, em, b, i, u, small, code, pre, blockquote.
- Lists: ul, ol, li.
- Tables: table, caption, thead, tbody, tfoot, tr, th, td.
- Forms/controls as DOM nodes only: form, label, input, button, select, option, textarea.
- Media/resource elements as inert DOM nodes only: img, video, audio, source, picture, iframe.
- Script/style are retained as inert elements and text; no script execution or stylesheet/resource fetch in B4.
- Void elements: area, base, br, col, embed, hr, img, input, link, meta, param, source, track, wbr.

Tree construction scope:
- Implied html/head/body containers, head/body placement, void-element handling, basic paragraph/list/table closure and malformed-input recovery.
- No full WHATWG adoption-agency algorithm, foreign-content/SVG/MathML parsing, template contents, scripting-enabled parser behavior or network-driven parser pauses.

## 3. DOM

Node types: Document, Element, Text and Comment.  
Supported operations: parent/child/sibling traversal, append/insert/remove/replace, textContent, attributes, getElementById, getElementsByTagName, simple class lookup, and documentElement/body accessors.  
EventTarget contract:
- DOM nodes are EventTargets and dispatch along a snapshot of the DOM parent chain.
- Capture listeners run from the outermost ancestor toward the target; target capture listeners run before target non-capture listeners; bubbling listeners then run from the target's parent toward the outermost ancestor only when `event.bubbles` is true.
- Listener registration/removal supports the `capture` and `once` options. Duplicate registrations with the same type, callback identity and capture flag are ignored.
- `stopPropagation()` prevents propagation to later targets but does not suppress other listeners on the current target. `stopImmediatePropagation()` also suppresses remaining listeners on the current target.
- `preventDefault()` changes `defaultPrevented` only for cancelable events. Dispatch returns false when the event's default action was prevented.
- The propagation path is snapshotted before dispatch. Listener removal during dispatch takes effect immediately; listeners added during a listener invocation do not join that invocation's listener snapshot.
- Generic non-node EventTargets dispatch at-target listeners only.

Explicitly excluded: composed/shadow events, slots, shadow DOM, custom elements, ranges, mutation observers and full WebIDL reflection.

## 4. CSS parser, selector matching and cascade

Supported rules:
- Qualified rules with comma-separated selectors and declaration blocks.
- Declarations with property/value parsing, whitespace, comments and !important.
- Simple selectors: universal, type, ID, class, attribute presence, attribute equals, descendant combinator only; child/sibling combinators are rejected.
- Specificity for supported selectors and source-order tie breaking.
- Inheritance for color, font-family, font-size, font-style, font-weight, line-height, text-align and visibility.
- Computed style values preserve trimmed declaration tokens as strings; no CSS value normalization, layout-dependent or used-value calculation.

Supported properties:
- color, background-color, opacity, display, visibility, position, top, right, bottom, left, width, height, min-width, min-height, max-width, max-height, margin and side margins, padding and side paddings, border and side border color/width/style, font-family, font-size, font-style, font-weight, line-height, text-align, text-decoration, white-space, overflow, z-index.

Explicitly excluded: @import, @font-face, @media, @supports, @keyframes, animations, transitions, custom properties/var(), calc(), pseudo-elements, pseudo-classes, sibling combinators, namespace selectors, CSSOM mutation and layout/used values.

## 5. JavaScript scheduling and Web API boundary

- Deterministic single-owner-thread scheduler abstraction with FIFO task queue, FIFO microtask queue, timers, cancellation and teardown.
- After each task, drain microtasks to quiescence with a bounded iteration guard; timers are ordered by due time then insertion order.
- Web API façade: Window, Document reference, EventTarget, Console and timer API contracts.
- This phase does not evaluate JavaScript source. INSEE integration and actual JS bindings remain blocked by the independent license/provenance and native integration gates.
- No UI/Host thread execution, no cross-thread JS/native objects and no unbounded task/microtask execution.

## 6. Resource interfaces

- Define typed, bounded resource request/response metadata contracts for future Renderer ↔ Host broker integration.
- B4 interfaces are inert contracts only; no network or filesystem provider is implemented.
- Response metadata is correlated to request ID and document generation, with bounded status, MIME type, content length and optional opaque body handle; no response body transport is implemented.
- Requests contain resource kind, opaque request ID, document generation, destination URL string and bounded accept metadata only. The request type deliberately has no header map, cookie/token field or credential-bearing request-context parameter.
- Reject unsafe schemes, malformed/oversized URLs, invalid ports, stale generations, unsupported resource kinds, control characters in IDs/metadata, URL user-info credentials and all caller-supplied headers/credentials.
- No response body transport is added to the B3 control-plane envelope; any future streaming transport requires a separately approved protocol change.

## 7. Acceptance evidence

B4 is eligible for Phase Validation only when:
1. The profile is implemented as declared and unsupported features fail closed or remain inert.
2. HTML tokenizer/tree-builder regression tests cover valid, malformed, incomplete and bounded-input cases.
3. DOM mutation/traversal/event tests pass, including listener removal, once, capture/bubble ordering, at-target ordering, stopPropagation(), stopImmediatePropagation(), preventDefault()/defaultPrevented, and listener-list mutation during dispatch.
4. CSS parser/selector/specificity/cascade/inheritance tests pass against the declared property/selector subset.
5. Scheduler ordering, microtask draining, timer ordering/cancellation, teardown and starvation guard tests pass.
6. Resource contract validation tests prove rejection of unsafe schemes, stale generations, oversized values and sensitive headers.
7. Existing B3 tests remain green.
8. Android 16 Emulator integration smoke validates the B4 foundation on an exact commit; Emulator evidence is separate from physical-device acceptance.
9. Evidence records exact SHA, workflow/run IDs, commands/suites, environment and results. No PASS claim without recorded results.

Any unsupported standard behavior discovered during testing must be documented as a profile gap, not silently expanded into B4.
