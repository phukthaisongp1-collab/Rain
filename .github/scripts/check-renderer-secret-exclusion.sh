#!/usr/bin/env bash
set -euo pipefail

renderer_root="app/src/main/java/com/rain/browser/engine/renderer"
if [[ ! -d "$renderer_root" ]]; then
  echo "Renderer source directory is missing: $renderer_root" >&2
  exit 1
fi

forbidden_pattern='(^|[^[:alnum:]_])(cookie(manager)?|authorization|token|referer|request[_]?headers|raw[_]?headers)([^[:alnum:]_]|$)'
if grep -RInE --include='*.kt' "$forbidden_pattern" "$renderer_root"; then
  echo "FAIL: secret-bearing identifiers or request metadata references found in Renderer source." >&2
  exit 1
fi

echo "PASS: no Cookie, Authorization, Token, Referer or raw request-header identifiers found in Renderer source."
