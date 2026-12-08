# Production Specification B — XHR Blob Association Independent of Listener Order

**Document ID:** PHASE-6-SPEC-B  
**Date:** 2026-12-08  
**Status:** DRAFT — WAITING FOR OWNER APPROVAL  
**Target:** `app/src/main/java/com/rain/browser/player/OnlineVideoBridgeEnhancementScript.kt`  
**Related QA:** QA-06-08b  
**Evidence baseline:** Diagnostic commit `2f86a6677a7ff736d25f046f667eb2c1f6f841df`, CI Run #287 (`47973183068`)

> This document is a proposal only. It does not authorize Production Code changes. Implementation may begin only after the owner explicitly approves this Spec.

## 1. Problem statement

The current XHR tracking wraps `XMLHttpRequest.prototype.send()` and registers a `load` listener at send time. If page code assigned an `onload` handler before calling `send()`, that page handler may run before the observer listener. When the page handler reads `xhr.response` and immediately calls `URL.createObjectURL()`, the Blob-to-source association may not yet exist.

The diagnostic control registers the page's `load` listener after `send()` and passes, while the original test (handler assigned before `send()`) fails. This is evidence of listener-order-dependent behavior.

The proposed fix is to observe the native XHR `response` getter. The page's own read of `response` then triggers association at the moment the response Blob is obtained, regardless of whether the page uses `onload` or `addEventListener`, and regardless of listener registration order.

## 2. Required production behavior

For each instrumented same-origin window, inspect the existing `XMLHttpRequest.prototype.response` property descriptor and, when safely patchable, wrap its getter.

Proposed behavior:

1. Preserve and call the original native getter using the original descriptor's getter and the current XHR instance as `this`.
2. Return exactly the value returned by the native getter; do not clone, wrap, replace or otherwise mutate the returned Blob.
3. Only consider association when all conditions hold:
   - The XHR method recorded by `open()` is `GET`.
   - `readyState === 4`.
   - `responseType === 'blob'`.
   - The native getter returns a Blob object belonging to that XHR window's `Blob` type.
   - `responseURL` is a non-empty valid HTTP(S) URL under the existing URL validation policy.
4. Use that XHR instance's own `responseURL` as the source URL. It represents the response URL for that request, including redirects as exposed by the browser. Preserve the absolute `responseURL` string as exposed by the browser; URL parsing may validate it, but must not replace it with a reconstructed request URL or another XHR's URL.
5. If `responseURL` is empty, invalid, inaccessible or throws, do not associate the Blob.
6. Check the Blob WeakMap before recording. Repeated reads of the same response must not create repeated writes or overwrite an existing exact association.
7. Keep the association keyed by the exact Blob object. Do not associate by request order, URL similarity, filename, MIME type alone, active XHR, or another XHR's state.
8. Continue to use the existing `URL.createObjectURL()` observer to map the exact Blob object to the generated object URL. If the existing generic helper normalizes/reconstructs the URL, add a narrowly scoped XHR association helper that validates `responseURL` but stores the browser-provided absolute value unchanged.
9. If the native response descriptor cannot be safely wrapped (missing getter or non-configurable descriptor), fail closed: leave the native property unchanged and do not introduce a fallback that guesses the response URL.

Illustrative pseudocode (not a final implementation):

~~~javascript
var descriptor = Object.getOwnPropertyDescriptor(xhrPrototype, 'response');
if (descriptor && typeof descriptor.get === 'function' && descriptor.configurable) {
    var originalGet = descriptor.get;
    Object.defineProperty(xhrPrototype, 'response', {
        configurable: descriptor.configurable,
        enumerable: descriptor.enumerable,
        get: function () {
            var response = originalGet.call(this);
            if (this.__rainRequestMethod !== 'GET' ||
                this.readyState !== 4 ||
                this.responseType !== 'blob' ||
                !response ||
                !(response instanceof view.Blob) ||
                blobSourceByBlob.has(response)) {
                return response;
            }

            var responseUrl = this.responseURL || '';
            if (isHttpUrl(responseUrl, view.document.baseURI)) {
                rememberBlobSource(response, responseUrl, view.document.baseURI);
            }
            return response;
        }
    });
}
~~~

The final implementation must preserve the descriptor's native behavior and must not assume that the illustrative snippet handles every browser/WebView edge case. In particular, native getter exceptions must propagate exactly as they did before; the wrapper must not swallow them or return a fabricated value.

## 3. URL fallback decision

**Decision proposed by this Spec: do not use `__rainRequestUrl` as a fallback when `responseURL` is empty.**

Rationale:

- The required association is to the URL of the actual response, not merely the URL originally requested.
- Redirects may make the final response URL differ from the requested URL.
- An empty `responseURL` does not prove that the response came from the requested URL.
- Guessing from the request URL would weaken exact-response URL binding.

Required behavior:

- `responseURL` present and valid HTTP(S): association may proceed.
- `responseURL` empty, invalid or inaccessible: no association; Blob remains unresolved/opaque.
- Remove the use of `__rainRequestUrl` as a source fallback. Since no other current use has been identified, the implementation should remove its storage as dead tracking state unless a source audit discovers a separate required consumer. Do not log the request URL as a substitute.
- `__rainRequestMethod` may remain as the GET eligibility marker; it must not contain credentials or headers.

This is a fail-closed choice and is part of the approval requested for Spec B.

## 4. Scope boundaries

In scope:
- XHR response getter observation in `installBlobTracking(view)`.
- Exact association of an eligible XHR response Blob to that same XHR instance's `responseURL`.
- Minimal state needed to record the request method and deduplicate Blob association.
- Focused XHR regression and negative tests.

Out of scope:
- Changing Fetch Blob tracking or its response handling.
- Changing `URL.createObjectURL()` semantics or MediaSource handling.
- Changing `__rainResolveBlobSource` output contract except as required to prove the existing exact association.
- Cookie, Authorization, request headers, credentials or network policy.
- Cross-origin frame access or iframe origin predicate.
- Player architecture, Media3, DRM, authentication or access-control behavior.
- New dependencies, WebView settings, permissions, manifest or Release configuration.

## 5. Required positive tests

1. Keep the original failing test `resolvesXhrBlobOnlyWhenTiedToItsExactResponseUrl` unchanged as the primary regression test. It must pass with its original handler order.
2. Keep the diagnostic control `resolvesXhrBlobWhenLoadListenerIsRegisteredAfterSend` enabled and passing.
3. Add/retain an ordering matrix proving association works when the page:
   - Assigns `onload` before `send()`.
   - Registers `load` with `addEventListener` before `send()`.
   - Registers `load` after `send()`.
4. Verify the Blob is associated only after the response is complete and the page reads `xhr.response`.
5. Verify `URL.createObjectURL(blob)` followed by the existing Blob resolver returns the exact `responseURL` for that XHR.

Do not add delayed Lookup retries, timers or polling to mask the association-order defect.

## 6. Required negative tests

All negative tests must remain enabled and pass:

| Case | Required result |
|---|---|
| Two distinct GET Blob XHR responses with different `responseURL` values | Each Blob resolves only to its own XHR response URL |
| Blob from XHR A used in a video while XHR B is active or completes later | No cross-XHR URL association |
| Non-GET XHR with `responseType = 'blob'` | No association |
| GET XHR with `responseType` other than `'blob'` | No association |
| XHR Blob whose `responseURL` is empty | No association; do not fall back to `__rainRequestUrl` |
| XHR Blob whose `responseURL` is invalid or non-HTTP(S) | No association |
| Blob not obtained from an eligible XHR (for example, a page-created Blob) | No XHR source URL association |
| Repeated reads of the same XHR response | Idempotent; no reassignment or cross-request overwrite |

Negative tests must assert the resolved source is empty/opaque where appropriate, not merely that an internal observer callback ran.

## 7. Getter and state safety requirements

1. Obtain the descriptor from the actual `view.XMLHttpRequest.prototype`; do not replace the XHR constructor or instance methods beyond the existing request-method capture needed for eligibility.
2. Preserve `configurable` and `enumerable` exactly as reported by the native descriptor.
3. Call the original getter with the current XHR instance as receiver and return its exact result.
4. Do not access `response` from inside the wrapper through `this.response`, which would recurse.
5. Native getter exceptions must propagate unchanged.
6. Use a WeakMap membership check before recording a Blob. Do not overwrite an existing mapping on repeated reads or when the same Blob object is encountered again.
7. Keep Blob identity as the association key and use only the responseURL belonging to the XHR instance whose native response getter returned that Blob. Never use another XHR instance's request/response state or associate across origins.
8. If the descriptor cannot be patched safely, leave native behavior intact and fail closed; record the unsupported condition in diagnostics/tests without throwing into page code.
9. Do not expose raw URLs, tokens, cookies or headers in logs.

## 8. Acceptance criteria

Spec B is complete only when:

1. The original XHR regression test passes unchanged.
2. The post-`send()` control continues to pass.
3. The listener-order matrix passes.
4. All required negative tests pass.
5. Empty `responseURL` never falls back to `__rainRequestUrl`.
6. Blob identity remains tied to the exact originating XHR response; no cross-XHR association is possible.
7. Fetch Blob, MediaSource, object-URL revocation and the existing Blob resolver regression tests remain green.
8. The existing 36 passing Android instrumentation tests and all unit tests remain green.
9. No security, credential, Player or Release boundary is weakened or changed.

## 9. Implementation and verification sequence (after approval)

1. Record the owner's explicit approval of the getter strategy and the no-`__rainRequestUrl`-fallback decision.
2. Implement Spec B in a dedicated commit separate from Spec A.
3. Run focused XHR ordering and negative tests.
4. Run all Blob/Fetch/MediaSource and Video Bridge tests.
5. Run the complete CI suite and compare all previously passing tests.
6. Record exact commit, CI run, test totals and artifact references in the Phase 6 QA plan.
7. Do not start the three-consecutive-green exit sequence until all approved Production changes are complete.

## 10. Explicit non-goals

This Spec does not authorize XHR interception beyond the existing same-origin passive observer, network request modification, credential forwarding, request replay, Fetch behavior changes, cross-origin access, DRM/authentication bypass, or Player architecture changes.

---

**Approval:** Pending owner decision  
**Implementation status:** Not started  
**Production Code changed by this document:** No
