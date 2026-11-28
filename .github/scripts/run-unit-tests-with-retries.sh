#!/usr/bin/env bash
set -Eeuo pipefail

max_attempts=3
attempt=1

while [ "$attempt" -le "$max_attempts" ]; do
  echo "::group::Robolectric unit tests - attempt ${attempt}/${max_attempts}"
  if ./gradlew --no-daemon --stacktrace testDebugUnitTest; then
    echo "Unit tests passed on attempt ${attempt}."
    echo "::endgroup::"
    exit 0
  else
    status=$?
  fi
  echo "Unit tests failed on attempt ${attempt} (exit ${status})."
  echo "::endgroup::"
  if [ "$attempt" -eq "$max_attempts" ]; then
    echo "::error::Unit tests still fail after two retries. Stop here; do not bypass or skip tests. Propose emulator-based test fallback for approval."
    exit "$status"
  fi
  attempt=$((attempt + 1))
  sleep 5
done
