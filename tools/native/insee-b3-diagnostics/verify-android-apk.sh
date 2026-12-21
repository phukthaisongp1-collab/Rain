#!/usr/bin/env bash
set -euo pipefail

: "${ANDROID_SDK_HOME:?Set ANDROID_SDK_HOME to the installed Android SDK}"

APK_DIR="${PWD}/app/build/outputs/apk/inseeDiagnostic"
mapfile -t APK_FILES < <(find "${APK_DIR}" -maxdepth 2 -type f -name '*.apk' -print | sort)
if [[ ${#APK_FILES[@]} -ne 1 ]]; then
  echo "Expected exactly one INSEE diagnostic APK under ${APK_DIR}; found ${#APK_FILES[@]}." >&2
  exit 2
fi
APK="${APK_FILES[0]}"
EXPECTED_ABI="${INSEE_EXPECTED_ABI:-arm64-v8a}"

AAPT="$(find "${ANDROID_SDK_HOME}/build-tools" -type f -name aapt -print | sort -V | tail -n 1)"
if [[ -z "${AAPT}" || ! -x "${AAPT}" ]]; then
  echo "Android aapt was not found in the installed SDK build-tools." >&2
  exit 2
fi

BADGING="$("${AAPT}" dump badging "${APK}")"
grep -Fq "package: name='com.rain.browser.insee'" <<< "${BADGING}"
grep -Fq "launchable-activity: name='com.rain.browser.engine.insee.diagnostic.InseeDiagnosticActivity'" <<< "${BADGING}"

APK_ENTRIES="$(unzip -Z1 "${APK}")"
NATIVE_ABIS="$(awk -F/ '/^lib\/[^/]+\/[^/]+\.so$/ { print $2 }' <<< "${APK_ENTRIES}" | sort -u)"
if [[ "${NATIVE_ABIS}" != "${EXPECTED_ABI}" ]]; then
  echo "INSEE diagnostic APK must contain ${EXPECTED_ABI} native libraries only; found: ${NATIVE_ABIS:-none}" >&2
  exit 3
fi
grep -Fxq "native-code: '${EXPECTED_ABI}'" <<< "${BADGING}"
for required in \
  "lib/${EXPECTED_ABI}/libinsee_runtime.so" \
  "lib/${EXPECTED_ABI}/libmozglue.so" \
  "lib/${EXPECTED_ABI}/libc++_shared.so"; do
  if ! grep -Fxq "${required}" <<< "${APK_ENTRIES}"; then
    echo "Required native APK entry is missing: ${required}" >&2
    exit 3
  fi
done
if ! grep -Eq "^lib/${EXPECTED_ABI}/libmozjs-[^/]+\\.so$" <<< "${APK_ENTRIES}"; then
  echo "The matching ${EXPECTED_ABI} SpiderMonkey shared library is missing from the APK." >&2
  exit 3
fi

if grep -Fq "package: name='com.rain.browser'" <<< "${BADGING}"; then
  echo "Diagnostic APK must never use the production application ID." >&2
  exit 4
fi

echo "INSEE_DIAGNOSTIC_APK=${APK}"
echo "INSEE_DIAGNOSTIC_PACKAGE=com.rain.browser.insee"
echo "INSEE_DIAGNOSTIC_LAUNCHER=com.rain.browser.engine.insee.diagnostic.InseeDiagnosticActivity"
echo "INSEE_DIAGNOSTIC_NATIVE_ABI=${EXPECTED_ABI}"
sha256sum "${APK}"
echo "INSEE_DIAGNOSTIC_APK_PACKAGE_VERIFICATION=PASS"
