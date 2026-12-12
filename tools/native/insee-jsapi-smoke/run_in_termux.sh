#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

usage() {
  echo "Usage: bash run_in_termux.sh <artifact-directory>" >&2
  exit 2
}

[[ $# -eq 1 ]] || usage
ARTIFACT_DIR="$(realpath "$1")"

if [[ ! -d "$ARTIFACT_DIR" ]]; then
  echo "Artifact directory does not exist: $ARTIFACT_DIR" >&2
  exit 2
fi

if ! command -v getprop >/dev/null 2>&1; then
  echo "Android getprop is unavailable; run this script inside Termux on Android." >&2
  exit 3
fi

ABI="$(getprop ro.product.cpu.abi | tr -d '\r')"
API_LEVEL="$(getprop ro.build.version.sdk | tr -d '\r')"

if [[ "$ABI" != "arm64-v8a" ]]; then
  echo "Unsupported device ABI: $ABI (expected arm64-v8a)." >&2
  exit 4
fi

if [[ ! "$API_LEVEL" =~ ^[0-9]+$ ]] || (( API_LEVEL < 26 )); then
  echo "Unsupported Android API level: $API_LEVEL (minimum 26)." >&2
  exit 4
fi

BINARY="$ARTIFACT_DIR/insee-jsapi-smoke"
MOZGLUE="$ARTIFACT_DIR/libmozglue.so"
LIBCXX="$ARTIFACT_DIR/libc++_shared.so"

if [[ ! -x "$BINARY" ]]; then
  if [[ -f "$BINARY" ]]; then
    chmod u+x "$BINARY"
  else
    echo "Smoke binary not found: $BINARY" >&2
    exit 5
  fi
fi

shopt -s nullglob
MOZJS_LIBRARIES=("$ARTIFACT_DIR"/libmozjs-*.so)
shopt -u nullglob

if [[ ${#MOZJS_LIBRARIES[@]} -ne 1 ]]; then
  echo "Expected exactly one libmozjs-*.so; found ${#MOZJS_LIBRARIES[@]}." >&2
  exit 5
fi

for required in "$MOZGLUE" "$LIBCXX"; do
  if [[ ! -f "$required" ]]; then
    echo "Required runtime library missing: $required" >&2
    exit 5
  fi
done

OUTPUT_FILE="$ARTIFACT_DIR/android-termux-runtime-result.txt"
LOG_FILE="$ARTIFACT_DIR/android-termux-runtime.log"
MOZJS_NAME="$(basename "${MOZJS_LIBRARIES[0]}")"

{
  echo "DEVICE_ABI=$ABI"
  echo "ANDROID_API=$API_LEVEL"
  echo "EXECUTION_ENVIRONMENT=Termux on physical Android"
  echo "BINARY=$BINARY"
  echo "MOZJS_LIBRARY=$MOZJS_NAME"
  echo "MOZGLUE_LIBRARY=libmozglue.so"
  echo "CXX_LIBRARY=libc++_shared.so"
  echo "TEST_SCOPE=INSEE JSAPI process/realm/evaluate/context-shutdown entry smoke"
  echo "LIMITATION=Not RAIN app sandbox or Renderer Service acceptance"
} > "$OUTPUT_FILE.tmp"

set +e
(
  cd "$ARTIFACT_DIR"
  LD_LIBRARY_PATH="$ARTIFACT_DIR${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" \
    "$BINARY"
) 2>&1 | tee "$LOG_FILE"
STATUS=${PIPESTATUS[0]}
set -e

if [[ $STATUS -ne 0 ]] || ! grep -Fq "RAIN INSEE JSAPI smoke test passed." "$LOG_FILE"; then
  rm -f "$OUTPUT_FILE.tmp"
  echo "INSEE smoke test failed (exit=$STATUS). See $LOG_FILE." >&2
  exit 10
fi

{
  cat "$OUTPUT_FILE.tmp"
  echo "EXIT_CODE=0"
  echo "RESULT=PASS"
  echo "LOG=android-termux-runtime.log"
} > "$OUTPUT_FILE"
rm -f "$OUTPUT_FILE.tmp"

echo "INSEE Termux Android runtime smoke passed."
echo "Evidence: $OUTPUT_FILE"
