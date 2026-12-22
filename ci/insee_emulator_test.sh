#!/usr/bin/env bash
set -Eeuo pipefail

: "${ARTIFACT_DIR:?ARTIFACT_DIR must point to the INSEE diagnostic build directory}"

ABI_EXPECTED="${INSEE_EMULATOR_ABI:-x86_64}"
DEVICE="${ANDROID_SERIAL:-}"
SOURCE_DIR="${ARTIFACT_DIR}/x86_64"
EVIDENCE_DIR="${ARTIFACT_DIR}/android-test-evidence"
REMOTE_DIR="/data/local/tmp/rain-insee-b3"
mkdir -p "${EVIDENCE_DIR}"

if [[ -z "${DEVICE}" ]]; then
  DEVICE="$(adb devices | awk '$2 == "device" && $1 ~ /^emulator-/ { print $1; exit }')"
fi
if [[ -z "${DEVICE}" ]]; then
  echo "No booted Android Emulator serial was found." >&2
  adb devices -l >&2 || true
  exit 2
fi

capture_diagnostics() {
  adb -s "${DEVICE}" logcat -d -v threadtime -s DEBUG:E linker:E > "${EVIDENCE_DIR}/emulator-logcat.txt" 2>&1 || true
  adb -s "${DEVICE}" shell rm -rf "${REMOTE_DIR}" >/dev/null 2>&1 || true
}
trap capture_diagnostics EXIT

adb -s "${DEVICE}" wait-for-device
boot_complete=""
for attempt in $(seq 1 450); do
  boot_complete="$(adb -s "${DEVICE}" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' | tr -d '[:space:]' || true)"
  if [[ "${boot_complete}" == "1" ]]; then
    break
  fi
  sleep 2
done
if [[ "${boot_complete}" != "1" ]]; then
  echo "Android Emulator did not report sys.boot_completed=1." >&2
  adb -s "${DEVICE}" shell getprop >&2 || true
  exit 3
fi

ABI_LIST="$(adb -s "${DEVICE}" shell getprop ro.product.cpu.abilist | tr -d '\r' | tr -d '[:space:]')"
PRIMARY_ABI="$(adb -s "${DEVICE}" shell getprop ro.product.cpu.abi | tr -d '\r' | tr -d '[:space:]')"
printf 'INSEE_EMULATOR_SERIAL=%s\nINSEE_EMULATOR_ABIS=%s\nINSEE_EMULATOR_PRIMARY_ABI=%s\n' "${DEVICE}" "${ABI_LIST}" "${PRIMARY_ABI}" | tee "${EVIDENCE_DIR}/emulator-manifest.txt"
if [[ ",${ABI_LIST}," != *",${ABI_EXPECTED},"* && "${PRIMARY_ABI}" != "${ABI_EXPECTED}" ]]; then
  echo "Expected Emulator ABI ${ABI_EXPECTED}; received primary=${PRIMARY_ABI}, list=${ABI_LIST}" >&2
  exit 4
fi

BINARY="${SOURCE_DIR}/insee-b3-diagnostics"
MOZGLUE="${SOURCE_DIR}/libmozglue.so"
LIBCXX="${SOURCE_DIR}/libc++_shared.so"
shopt -s nullglob
MOZJS_FILES=("${SOURCE_DIR}"/libmozjs-*.so)
shopt -u nullglob
if [[ ! -x "${BINARY}" || ! -s "${MOZGLUE}" || ! -s "${LIBCXX}" || ${#MOZJS_FILES[@]} -ne 1 ]]; then
  echo "Expected one executable and the exact matching mozjs/mozglue/libc++ runtime set under ${SOURCE_DIR}." >&2
  find "${SOURCE_DIR}" -maxdepth 2 -type f -print >&2 || true
  exit 5
fi

adb -s "${DEVICE}" shell "mkdir -p '${REMOTE_DIR}'"
adb -s "${DEVICE}" push "${BINARY}" "${MOZGLUE}" "${LIBCXX}" "${MOZJS_FILES[0]}" "${REMOTE_DIR}/" > "${EVIDENCE_DIR}/adb-push.txt"
adb -s "${DEVICE}" shell "chmod 700 '${REMOTE_DIR}/insee-b3-diagnostics'"

run_probe() {
  local probe="$1"
  local log_file="${EVIDENCE_DIR}/${probe}.log"
  local exit_file="${EVIDENCE_DIR}/${probe}.exit"
  local status=0
  set +e
  adb -s "${DEVICE}" shell "cd '${REMOTE_DIR}' && export LD_LIBRARY_PATH='${REMOTE_DIR}' && ./insee-b3-diagnostics '--probe=${probe}-sequence'" > "${log_file}" 2>&1
  status=$?
  set -e
  if grep -Eiq '(^|[[:space:]])Segmentation fault([[:space:]]|$)|signal 11|SIGSEGV' "${log_file}"; then
    status=139
  fi
  printf '%s\n' "${status}" > "${exit_file}"
  echo "INSEE_PROBE=${probe}; EXIT_CODE=${status}"
  cat "${log_file}"
}

run_probe legacy
run_probe corrected

LEGACY_STATUS="$(cat "${EVIDENCE_DIR}/legacy.exit")"
CORRECTED_STATUS="$(cat "${EVIDENCE_DIR}/corrected.exit")"
{
  printf 'LEGACY_EXIT_CODE=%s\n' "${LEGACY_STATUS}"
  if [[ "${LEGACY_STATUS}" -eq 139 ]]; then
    echo "LEGACY_RESULT=SIGSEGV"
  elif [[ "${LEGACY_STATUS}" -eq 0 ]]; then
    echo "LEGACY_RESULT=PASS_NO_CRASH_REPRODUCED"
  else
    echo "LEGACY_RESULT=FAILED_NONZERO"
  fi
  printf 'CORRECTED_EXIT_CODE=%s\n' "${CORRECTED_STATUS}"
  if [[ "${CORRECTED_STATUS}" -eq 0 ]] && grep -Fq "CORRECTED_SEQUENCE_PASS" "${EVIDENCE_DIR}/corrected.log"; then
    echo "CORRECTED_RESULT=PASS"
  else
    echo "CORRECTED_RESULT=FAIL"
  fi
} | tee "${EVIDENCE_DIR}/summary.txt"

if [[ "${CORRECTED_STATUS}" -ne 0 ]] || ! grep -Fq "CORRECTED_SEQUENCE_PASS" "${EVIDENCE_DIR}/corrected.log"; then
  exit 10
fi

echo "INSEE_ANDROID_16_EMULATOR_RUNTIME=PASS"
