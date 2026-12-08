# Production Specification A — Same-Origin Iframe Predicate

**Document ID:** PHASE-6-SPEC-A  
**Date:** 2026-12-08  
**Status:** DRAFT — WAITING FOR OWNER APPROVAL  
**Target:** `app/src/main/java/com/rain/browser/player/OnlineVideoBridgeEnhancementScript.kt`  
**Related QA:** QA-06-08a  
**Evidence baseline:** Diagnostic commit `2f86a6677a7ff736d25f046f667eb2c1f6f841df`, CI Run #287 (`47973183068`)

> This document is a proposal only. It does not authorize Production Code changes. Implementation may begin only after the owner explicitly approves this Spec.

## 1. Problem statement

The current predicate checks `doc.location.origin` against the top-level `window.location.origin`:

~~~javascript
return !!doc && doc.location.origin === window.location.origin;
~~~

The diagnostic evidence shows that for a same-origin `srcdoc` document:

- `doc.location.origin` is the string `"null"`.
- `doc.defaultView.origin` matches the parent window's origin.
- The current production predicate evaluates to `false`.
- The same-origin iframe loaded from a real same-origin `src` URL passes its control test.

This identifies a narrow gap in the current origin predicate. It does not justify relaxing the cross-origin boundary.

## 2. Required production behavior

Replace the current comparison with a comparison of the child document's associated Window origin against the current window's origin.

Proposed predicate:

~~~javascript
function isSameOriginDocument(doc) {
    try {
        var w = doc && doc.defaultView;
        var c = w && w.origin;
        var p = window.origin;
        return typeof c === 'string' && c !== 'null' && c === p;
    } catch (error) {
        return false;
    }
}
~~~

Requirements:

1. Read the child origin from `doc.defaultView.origin`, not `doc.location.origin`.
2. Compare it with the current `window.origin`.
3. Reject a child origin that is not a string.
4. Reject the opaque-origin sentinel `"null"`.
5. Return `false` for a missing document, missing `defaultView`, inaccessible property, or any thrown exception.
6. Do not add an origin allowlist, wildcard, URL-prefix comparison, hostname-only comparison, or fallback to `doc.location.origin`.
7. Keep all existing cross-origin access restrictions and the existing HTTPS/injection guard unchanged.
8. Do not add a test-only production bypass.

## 3. In-scope production change

Only the same-origin predicate in `OnlineVideoBridgeEnhancementScript.kt` is authorized by this proposal.

The existing call sites must continue to use this predicate, including the checks in frame attachment and iframe-video message handling. Do not broaden the set of documents or frames read by the bridge.

No changes are authorized to:
- Native bridge message routing or video identity/fallback behavior.
- Blob tracking, XHR or Fetch handling.
- Player architecture, Media3 integration or playback lifecycle.
- Cookie, Authorization, request-header or credential handling.
- DRM, authentication or access-control behavior.
- WebView settings, permissions, dependencies or manifest.
- Release workflow, signing, Application ID or version metadata.

## 4. Required positive tests

The following four existing tests must remain enabled and must pass without changing their original fixtures merely to obtain a pass:

1. `resolvesRelativeHlsJsManifestAgainstItsOwningIframeDocument`
2. `bridgeQueriesNeverFallBackToAnotherActiveVideoElement`
3. `detectsAndControlsVideoInSameOriginIframe`
4. `mapsRelativeFetchBlobSourceInsideSameOriginIframe`

The same-origin real-`src` control `detectsVideoInSameOriginSrcIframe` must continue to pass.

Acceptance requires evidence that the bridge attaches to and operates on the intended child document, not merely that the predicate returns `true`.

## 5. Required negative tests

All negative tests must remain enabled and pass:

| Case | Required result |
|---|---|
| Cross-origin iframe loaded by `src` | Reject; do not inspect or attach to its document |
| `srcdoc` iframe sandboxed without `allow-same-origin` | Reject opaque child origin |
| Opaque parent origin (`window.origin === "null"`) | Reject; do not treat two opaque-origin sentinels as same-origin |
| `data:` iframe | Reject opaque/non-HTTP(S) document and do not attach |

The opaque-parent test must exercise the actual predicate semantics in a controlled test context. Do not weaken the production HTTPS guard or introduce a test-only production bypass to make this case executable. If the current instrumentation architecture cannot exercise this case without such a bypass, stop and request an owner decision rather than substituting a weaker test.

Negative tests must also assert that no iframe-active bridge message or video-source result is emitted for rejected documents.

## 6. Owner decisions required before implementation

The owner must explicitly decide the supported-document boundary:

- **`srcdoc`:** Should same-origin `srcdoc` documents inheriting the secure parent origin be supported? Proposed default: **Yes**, when `defaultView.origin` is a non-opaque exact match.
- **`about:blank`:** Should same-origin `about:blank` documents inheriting the secure parent origin be supported? Proposed default: **Yes**, when `defaultView.origin` is a non-opaque exact match.
- Sandboxed `srcdoc` without `allow-same-origin`, cross-origin `src`, opaque parent documents and `data:` documents remain unsupported and rejected.

The owner must approve or amend these boundary decisions explicitly; implementation must not infer approval from acceptance of the predicate code alone.

## 7. Compatibility and message metadata review

The current iframe-active message includes `frameOrigin` populated from `video.ownerDocument.location.origin`. For `srcdoc`, that value may remain `"null"` even when the new predicate accepts the inherited non-opaque origin.

Before implementation, audit the native consumer of `frameOrigin` and record whether it is informational only or participates in validation/routing. Do not silently change the message contract as part of this Spec. If changing its meaning is necessary, raise it as a separate explicit decision and update the relevant tests.

## 8. Acceptance criteria

Spec A is complete only when:

1. The approved predicate is implemented with fail-closed exception handling.
2. All four existing iframe tests pass unchanged and enabled.
3. The real-`src` same-origin control passes.
4. All four required negative cases pass and emit no bridge result.
5. `srcdoc` and `about:blank` support decisions are recorded by the owner.
6. The existing no-cross-video-fallback and origin-security tests remain green.
7. The full unit and Android instrumentation suites pass; results identify all test counts and failures.
8. No unrelated Production Code, security boundary, architecture or Release configuration changes are included.

A passing predicate-only unit test is insufficient; the integration behavior and negative cases must be demonstrated.

## 9. Implementation and verification sequence (after approval)

1. Record the owner's explicit approval and the approved `srcdoc` / `about:blank` boundary in this document.
2. Implement Spec A in a dedicated commit; do not combine it with Spec B.
3. Run focused positive and negative iframe tests.
4. Run the complete CI suite and compare the previously passing 36 baseline instrumentation tests and all unit tests.
5. Record exact commit, CI run, test totals and artifact references in the Phase 6 QA plan.
6. Do not start the three-consecutive-green exit sequence until all approved Production changes are complete.

## 10. Explicit non-goals

This Spec does not claim that all iframe types are supported. It does not authorize cross-origin inspection, opaque-origin access, arbitrary frame traversal, relaxed WebView policy, or any Player/Blob behavior change.

---

**Approval:** Pending owner decision  
**Implementation status:** Not started  
**Production Code changed by this document:** No
