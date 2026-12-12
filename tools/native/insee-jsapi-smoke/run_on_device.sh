#!/usr/bin/env bash
set -euo pipefail

ARTIFACT_DIR="${ARTIFACT_DIR:-${PWD}/artifacts/insee-jsapi-smoke}"
REMOTE_DIR="${REMOTE_DIR:-/data/local/tmp/rain-insee-n4}"
ADB="${ADB:-adb}"
BINARY="${ARTIFACT_DIR}/insee-jsapi-smoke"

if [[ ! -x "${BINARY}" ]]; then
  echo "N4 runtime binary not found or not executable: ${BINARY}" >&2
  echo "Build it first with tools/native/insee-jsapi-smoke/build.sh." >&2
  exit 2
fi

shopt -s nullglob
RUNTIME_LIBS=(
  "${ARTIFACT_DIR}"/libmozjs-*.so
  "${ARTIFACT_DIR}"/libmozglue.so
  "${ARTIFACT_DIR}"/libc++_shared.so
)
shopt -u nullglob

if [[ ${#RUNTIME_LIBS[@]} -lt 3 ]]; then
  echo "Expected libmozjs, libmozglue and libc++_shared in ${ARTIFACT_DIR}." >&2
  exit 2
fi

if [[ -z "${ANDROID_SERIAL:-}" ]]; then
  mapfile -t DEVICES < <("${ADB}" devices | awk 'NR > 1 && $2 == "device" { print $1 }')
  if [[ ${#DEVICES[@]} -ne 1 ]]; then
    echo "Connect exactly one authorized Android device, or set ANDROID_SERIAL." >&2
    printf 'Detected authorized devices: %s\n' "${#DEVICES[@]}" >&2
    exit 2
  fi
  DEVICE="${DEVICES[0]}"
else
  DEVICE="${ANDROID_SERIAL}"
fi

ADB_ARGS=(-s "${DEVICE}")
if [[ $("${ADB}" "${ADB_ARGS[@]}" get-state) != "device" ]]; then
  echo "Selected Android device is not in device state." >&2
  exit 2
fi

ABI=$("${ADB}" "${ADB_ARGS[@]}" shell getprop ro.product.cpu.abi | tr -d '\r')
API=$("${ADB}" "${ADB_ARGS[@]}" shell getprop ro.build.version.sdk | tr -d '\r')
if [[ "${ABI}" != "arm64-v8a" ]]; then
  echo "N4 requires arm64-v8a; connected device reports: ${ABI}" >&2
  exit 3
fi
if [[ ! "${API}" =~ ^[0-9]+$ ]] || (( API < 26 )); then
  echo "N4 requires Android API 26 or newer; connected device reports: ${API}" >&2
  exit 3
fi

"${ADB}" "${ADB_ARGS[@]}" shell "mkdir -p '${REMOTE_DIR}'"
"${ADB}" "${ADB_ARGS[@]}" push "${BINARY}" "${REMOTE_DIR}/insee-jsapi-smoke"
for library in "${RUNTIME_LIBS[@]}"; do
  "${ADB}" "${ADB_ARGS[@]}" push "${library}" "${REMOTE_DIR}/"
done

echo "Running INSEE JSAPI smoke on Android ABI=${ABI}, API=${API}."
OUTPUT=$(
  "${ADB}" "${ADB_ARGS[@]}" shell \
    "cd '${REMOTE_DIR}' && chmod 700 insee-jsapi-smoke && LD_LIBRARY_PATH='${REMOTE_DIR}' ./insee-jsapi-smoke" \
    2>&1 | tr -d '\r'
)
printf '%s\n' "${OUTPUT}"
grep -Fq "RAIN INSEE JSAPI smoke test passed." <<< "${OUTPUT}"

mkdir -p "${ARTIFACT_DIR}"
{
  echo "RESULT=PASS"
  echo "ABI=${ABI}"
  echo "ANDROID_API=${API}"
  echo "TEST=JS_Init, JS_NewContext, create realm, initialize standard classes, evaluate JavaScript, destroy context, JS_ShutDown"
  echo "OUTPUT=RAIN INSEE JSAPI smoke test passed."
} > "${ARTIFACT_DIR}/android-device-runtime-result.txt"

echo "N4 initial Android runtime smoke passed. Extended thread/GC/task/shutdown-recovery gates remain open."
