#!/usr/bin/env bash
set -euo pipefail

: "${MOZ_SRC:?Set MOZ_SRC to the pinned Mozilla source checkout}"
: "${ANDROID_NDK_HOME:=${HOME}/.mozbuild/mozboot/android-ndk-r30}"

OBJDIR="${MOZ_OBJDIR:-${MOZ_SRC}/obj-rain-insee}"
DIST_BIN="${OBJDIR}/dist/bin"
JS_CONFDEFS="${OBJDIR}/js/src/js-confdefs.h"
REPO_ROOT="${GITHUB_WORKSPACE:-${PWD}}"
OUTPUT_DIR="${ARTIFACT_DIR:-${REPO_ROOT}/artifacts/insee-b3-diagnostics}/android-jni"
SOURCE_FILE="${REPO_ROOT}/tools/native/insee-b3-diagnostics/insee_jni.cpp"
NDK_HOST_TAG="${NDK_HOST_TAG:-linux-x86_64}"
NDK_BIN="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/bin"
INSEE_TARGET_ABI="${INSEE_TARGET_ABI:-arm64-v8a}"
case "${INSEE_TARGET_ABI}" in
  arm64-v8a)
    ANDROID_TARGET="aarch64-linux-android"
    EXPECTED_ELF_MACHINE="AArch64"
    LIBCXX_ABI_DIR="aarch64-linux-android"
    ;;
  x86_64)
    ANDROID_TARGET="x86_64-linux-android"
    EXPECTED_ELF_MACHINE="X86-64"
    LIBCXX_ABI_DIR="x86_64-linux-android"
    ;;
  *)
    echo "Unsupported INSEE_TARGET_ABI: ${INSEE_TARGET_ABI}" >&2
    exit 2
    ;;
esac
LIBCXX_SHARED="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/sysroot/usr/lib/${LIBCXX_ABI_DIR}/libc++_shared.so"
CLANGXX="${NDK_BIN}/${ANDROID_TARGET}26-clang++"
LLVM_READELF="${NDK_BIN}/llvm-readelf"
LLVM_NM="${NDK_BIN}/llvm-nm"

if [[ ! -x "${CLANGXX}" || ! -x "${LLVM_READELF}" || ! -x "${LLVM_NM}" ]]; then
  echo "Pinned Android NDK ${INSEE_TARGET_ABI} compiler/inspection tools are missing." >&2
  exit 2
fi
if [[ ! -f "${ANDROID_NDK_HOME}/source.properties" ]] || \
   ! grep -Fq "Pkg.Revision = 30.0.16248370" "${ANDROID_NDK_HOME}/source.properties"; then
  echo "Expected pinned Android NDK r30 (30.0.16248370)." >&2
  exit 2
fi
if [[ ! -f "${SOURCE_FILE}" ]]; then
  echo "INSEE JNI source was not found: ${SOURCE_FILE}" >&2
  exit 2
fi
if [[ ! -s "${JS_CONFDEFS}" ]]; then
  echo "Generated SpiderMonkey configuration header is missing: ${JS_CONFDEFS}" >&2
  exit 2
fi
for required_define in XP_UNIX XP_LINUX ANDROID JS_STANDALONE MOZ_MEMORY; do
  if ! grep -Eq "^#define ${required_define}([[:space:]]+1)?$" "${JS_CONFDEFS}"; then
    echo "Expected Android SpiderMonkey configuration macro is missing: ${required_define}" >&2
    exit 2
  fi
done

shopt -s nullglob
MOZJS_LIBRARIES=("${DIST_BIN}"/libmozjs-*.so)
shopt -u nullglob
if [[ ${#MOZJS_LIBRARIES[@]} -ne 1 ]]; then
  echo "Expected exactly one libmozjs shared library; found ${#MOZJS_LIBRARIES[@]}." >&2
  exit 3
fi
MOZJS_LIBRARY="${MOZJS_LIBRARIES[0]}"
MOZGLUE_LIBRARY="${DIST_BIN}/libmozglue.so"
for required in "${MOZGLUE_LIBRARY}" "${LIBCXX_SHARED}"; do
  if [[ ! -s "${required}" ]]; then
    echo "Required runtime library is missing: ${required}" >&2
    exit 3
  fi
done

for library in "${MOZJS_LIBRARY}" "${MOZGLUE_LIBRARY}"; do
  "${LLVM_READELF}" -h "${library}" | grep -Fq "${EXPECTED_ELF_MACHINE}" || {
    echo "Runtime library ABI does not match ${INSEE_TARGET_ABI}: ${library}" >&2
    exit 3
  }
done

DYNAMIC_SYMBOLS="$("${LLVM_NM}" -D --defined-only "${MOZGLUE_LIBRARY}")"
if ! awk '{ symbol = $NF; sub(/@.*/, "", symbol); if (symbol == "moz_xmalloc") found = 1 } END { exit !found }' <<< "${DYNAMIC_SYMBOLS}"; then
  echo "Required allocator symbol moz_xmalloc is not exported by libmozglue.so." >&2
  exit 3
fi

mkdir -p "${OUTPUT_DIR}"
"${CLANGXX}" \
  --target=${ANDROID_TARGET}26 \
  -shared -std=c++20 -O1 -g -fPIC -fvisibility=hidden -pthread \
  -I"${OBJDIR}/dist/include" \
  -include "${JS_CONFDEFS}" \
  "${SOURCE_FILE}" "${MOZJS_LIBRARY}" "${MOZGLUE_LIBRARY}" \
  -Wl,-soname,libinsee_runtime.so \
  -Wl,-rpath-link,"${DIST_BIN}" -Wl,--no-undefined \
  -landroid -llog -ldl -lm -lz \
  -o "${OUTPUT_DIR}/libinsee_runtime.so"

"${LLVM_READELF}" -h "${OUTPUT_DIR}/libinsee_runtime.so" > "${OUTPUT_DIR}/elf-header.txt"
"${LLVM_READELF}" -d "${OUTPUT_DIR}/libinsee_runtime.so" > "${OUTPUT_DIR}/dynamic-section.txt"
grep -Fq "${EXPECTED_ELF_MACHINE}" "${OUTPUT_DIR}/elf-header.txt"
"${LLVM_NM}" -D --defined-only "${OUTPUT_DIR}/libinsee_runtime.so" \
  | grep -F "Java_com_rain_browser_engine_insee_diagnostic_InseeNative_runCorrectedProbe"

cp "${MOZJS_LIBRARY}" "${OUTPUT_DIR}/"
cp "${MOZGLUE_LIBRARY}" "${OUTPUT_DIR}/"
cp "${LIBCXX_SHARED}" "${OUTPUT_DIR}/"
echo "INSEE_ANDROID_JNI_LIBRARY_BUILD=PASS"
echo "INSEE_ANDROID_JNI_ABI=${INSEE_TARGET_ABI}"
sha256sum "${OUTPUT_DIR}/libinsee_runtime.so"
