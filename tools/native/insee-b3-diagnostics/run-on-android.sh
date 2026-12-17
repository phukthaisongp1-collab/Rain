#!/usr/bin/env bash
set -uo pipefail

ARTIFACT_DIR="${ARTIFACT_DIR:-${PWD}/artifacts/insee-b3-diagnostics}"
BINARY="${ARTIFACT_DIR}/insee-b3-diagnostics"
if [[ ! -x "${BINARY}" ]]; then
  echo "Diagnostic binary not found or not executable: ${BINARY}" >&2
  exit 2
fi

if ! command -v getprop >/dev/null 2>&1; then
  echo "Run this probe script inside Termux on a physical Android device." >&2
  exit 3
fi

ABI="$(getprop ro.product.cpu.abi | tr -d '\r')"
API="$(getprop ro.build.version.sdk | tr -d '\r')"
if [[ "${ABI}" != "arm64-v8a" ]] || [[ ! "${API}" =~ ^[0-9]+$ ]] || (( API < 26 )); then
  echo "Unsupported Android environment: ABI=${ABI}, API=${API}" >&2
  exit 4
fi

export LD_LIBRARY_PATH="${ARTIFACT_DIR}${LD_LIBRARY_PATH:+:${LD_LIBRARY_PATH}}"
mkdir -p "${ARTIFACT_DIR}/runtime-probes"

run_probe() {
  local name="$1"
  local mode="$2"
  local log="${ARTIFACT_DIR}/runtime-probes/${name}.log"
  set +e
  "${BINARY}" "${mode}" >"${log}" 2>&1
  local status=$?
  set -e
  printf '%s\n' "${status}" > "${ARTIFACT_DIR}/runtime-probes/${name}.exit"
  cat "${log}"
  return 0
}

set -e
{
  echo "DEVICE_ABI=${ABI}"
  echo "ANDROID_API=${API}"
  echo "DEVICE_MODEL=$(getprop ro.product.model | tr -d '\r')"
  echo "ANDROID_BUILD=$(getprop ro.build.fingerprint | tr -d '\r')"
  echo "EXECUTION_ENVIRONMENT=Termux on physical Android"
  echo "MOZILLA_REVISION=931381b1133c7a436c9a9c63fb8d6fd100f65b51"
} > "${ARTIFACT_DIR}/runtime-probes/device-manifest.txt"

run_probe legacy --probe=legacy-sequence
run_probe corrected --probe=corrected-sequence

LEGACY_STATUS="$(cat "${ARTIFACT_DIR}/runtime-probes/legacy.exit")"
CORRECTED_STATUS="$(cat "${ARTIFACT_DIR}/runtime-probes/corrected.exit")"
{
  echo "LEGACY_EXIT_CODE=${LEGACY_STATUS}"
  if [[ "${LEGACY_STATUS}" -eq 139 ]]; then
    echo "LEGACY_RESULT=SIGSEGV"
  elif [[ "${LEGACY_STATUS}" -eq 0 ]]; then
    echo "LEGACY_RESULT=PASS_NO_CRASH_REPRODUCED"
  else
    echo "LEGACY_RESULT=FAILED_NONZERO"
  fi
  echo "CORRECTED_EXIT_CODE=${CORRECTED_STATUS}"
  if [[ "${CORRECTED_STATUS}" -eq 0 ]] && grep -Fq "CORRECTED_SEQUENCE_PASS" "${ARTIFACT_DIR}/runtime-probes/corrected.log"; then
    echo "CORRECTED_RESULT=PASS"
  else
    echo "CORRECTED_RESULT=FAIL"
  fi
} > "${ARTIFACT_DIR}/runtime-probes/summary.txt"

cat "${ARTIFACT_DIR}/runtime-probes/summary.txt"
if [[ "${CORRECTED_STATUS}" -ne 0 ]] || ! grep -Fq "CORRECTED_SEQUENCE_PASS" "${ARTIFACT_DIR}/runtime-probes/corrected.log"; then
  exit 10
fi
