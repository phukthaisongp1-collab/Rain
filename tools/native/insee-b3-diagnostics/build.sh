#!/usr/bin/env bash
set -euo pipefail
: "${MOZ_SRC:?Set MOZ_SRC to the pinned Mozilla source checkout}"
: "${ANDROID_NDK_HOME:=${HOME}/.mozbuild/mozboot/android-ndk-r30}"
OBJDIR="${MOZ_OBJDIR:-${MOZ_SRC}/obj-rain-insee}"
DIST_DIR="${OBJDIR}/dist"
DIST_BIN="${DIST_DIR}/bin"
REPO_ROOT="${GITHUB_WORKSPACE:-${PWD}}"
OUTPUT_DIR="${ARTIFACT_DIR:-${REPO_ROOT}/artifacts/insee-b3-diagnostics}"
SOURCE_FILE="${REPO_ROOT}/tools/native/insee-b3-diagnostics/main.cpp"
NDK_HOST_TAG="${NDK_HOST_TAG:-linux-x86_64}"
NDK_BIN="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/bin"
INSEE_TARGET_ABI="${INSEE_TARGET_ABI:-arm64-v8a}"
case "${INSEE_TARGET_ABI}" in
  arm64-v8a)
    ANDROID_TARGET="aarch64-linux-android"
    LIBCXX_ABI_DIR="aarch64-linux-android"
    EXPECTED_ELF_MACHINE="AArch64"
    ;;
  x86_64)
    ANDROID_TARGET="x86_64-linux-android"
    LIBCXX_ABI_DIR="x86_64-linux-android"
    EXPECTED_ELF_MACHINE="X86-64"
    ;;
  *)
    echo "Unsupported INSEE_TARGET_ABI: ${INSEE_TARGET_ABI}" >&2
    exit 2
    ;;
esac
CLANG="${NDK_BIN}/${ANDROID_TARGET}26-clang++"
LLVM_READELF="${NDK_BIN}/llvm-readelf"
LLVM_NM="${NDK_BIN}/llvm-nm"
if [[ ! -x "${CLANG}" ]]; then
  echo "Android ARM64 Clang was not found: ${CLANG}" >&2
  exit 2
fi
if [[ ! -f "${ANDROID_NDK_HOME}/source.properties" ]] || \
   ! grep -Fq "Pkg.Revision = 30.0.16248370" "${ANDROID_NDK_HOME}/source.properties"; then
  echo "Expected pinned Android NDK r30 (30.0.16248370)." >&2
  exit 2
fi
if [[ ! -f "${SOURCE_FILE}" ]]; then
  echo "INSEE B3 diagnostic source was not found: ${SOURCE_FILE}" >&2
  exit 2
fi
shopt -s nullglob
MOZJS_LIBRARIES=("${DIST_BIN}"/libmozjs-*.so)
shopt -u nullglob
if [[ ${#MOZJS_LIBRARIES[@]} -ne 1 ]]; then
  echo "Expected exactly one libmozjs shared library; found ${#MOZJS_LIBRARIES[@]}." >&2
  exit 3
fi
MOZJS_LIBRARY="${MOZJS_LIBRARIES[0]}"
MOZGLUE_LIBRARY="${DIST_BIN}/libmozglue.so"
LIBCXX_SHARED="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/sysroot/usr/lib/${LIBCXX_ABI_DIR}/libc++_shared.so"
for required in "${MOZGLUE_LIBRARY}" "${LIBCXX_SHARED}"; do
  if [[ ! -f "${required}" ]]; then
    echo "Required runtime library was not found: ${required}" >&2
    exit 3
  fi
done

if [[ ! -x "${LLVM_NM}" ]]; then
  echo "Android NDK llvm-nm was not found: ${LLVM_NM}" >&2
  exit 2
fi
DYNAMIC_SYMBOLS="$("${LLVM_NM}" -D --defined-only "${MOZGLUE_LIBRARY}")"
if ! awk '{ symbol = $NF; sub(/@.*/, "", symbol); if (symbol == "moz_xmalloc") found = 1 } END { exit !found }' <<< "${DYNAMIC_SYMBOLS}"; then
  echo "Required Mozilla allocator symbol moz_xmalloc is not exported by ${MOZGLUE_LIBRARY}." >&2
  exit 3
fi
mkdir -p "${OUTPUT_DIR}"
"${CLANG}" \
  --target=${ANDROID_TARGET}26 \
  -std=c++20 -DXP_UNIX=1 -O1 -g -fno-omit-frame-pointer \
  -fno-rtti -pthread \
  -I"${DIST_DIR}/include" "${SOURCE_FILE}" "${MOZJS_LIBRARY}" "${MOZGLUE_LIBRARY}" \
  -Wl,-rpath-link,"${DIST_BIN}" -Wl,--no-undefined \
  -landroid -llog -ldl -lm -lz \
  -o "${OUTPUT_DIR}/insee-b3-diagnostics"
cp "${MOZJS_LIBRARY}" "${OUTPUT_DIR}/"
cp "${MOZGLUE_LIBRARY}" "${OUTPUT_DIR}/"
cp "${LIBCXX_SHARED}" "${OUTPUT_DIR}/"
"${LLVM_READELF}" -h "${OUTPUT_DIR}/insee-b3-diagnostics" > "${OUTPUT_DIR}/elf-header.txt"
"${LLVM_READELF}" -d "${OUTPUT_DIR}/insee-b3-diagnostics" > "${OUTPUT_DIR}/dynamic-section.txt"
sha256sum "${OUTPUT_DIR}/insee-b3-diagnostics" "${OUTPUT_DIR}"/libmozjs-*.so \
  "${OUTPUT_DIR}/libmozglue.so" "${OUTPUT_DIR}/libc++_shared.so" \
  > "${OUTPUT_DIR}/sha256.txt"
grep -Fq "${EXPECTED_ELF_MACHINE}" "${OUTPUT_DIR}/elf-header.txt"
echo "INSEE B3 diagnostic harness compiled for Android ABI ${INSEE_TARGET_ABI}."