#!/usr/bin/env bash
set -euo pipefail

: "${MOZ_SRC:?Set MOZ_SRC to the pinned Mozilla source checkout}"
: "${ANDROID_NDK_HOME:=${HOME}/.mozbuild/mozboot/android-ndk-r30}"

OBJDIR="${MOZ_OBJDIR:-${MOZ_SRC}/obj-rain-insee}"
DIST_DIR="${OBJDIR}/dist"
DIST_BIN="${DIST_DIR}/bin"
OUTPUT_DIR="${ARTIFACT_DIR:-${PWD}/artifacts/insee-jsapi-smoke}"
SOURCE_FILE="${PWD}/tools/native/insee-jsapi-smoke/main.cpp"
NDK_HOST_TAG="${NDK_HOST_TAG:-linux-x86_64}"
CLANG="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/bin/aarch64-linux-android26-clang++"
LLVM_READELF="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/bin/llvm-readelf"

if [[ ! -x "${CLANG}" ]]; then
    echo "Android ARM64 Clang was not found: ${CLANG}" >&2
    exit 2
fi

if [[ ! -f "${ANDROID_NDK_HOME}/source.properties" ]] || \
   ! grep -Fq "Pkg.Revision = 30.0.16248370" "${ANDROID_NDK_HOME}/source.properties"; then
    echo "Expected pinned Android NDK r30 (30.0.16248370) at ${ANDROID_NDK_HOME}." >&2
    exit 2
fi

if [[ ! -f "${SOURCE_FILE}" ]]; then
    echo "JSAPI smoke source was not found: ${SOURCE_FILE}" >&2
    exit 2
fi

mkdir -p "${OUTPUT_DIR}"

shopt -s nullglob
MOZJS_LIBRARIES=("${DIST_BIN}"/libmozjs-*.so)
shopt -u nullglob

if [[ ${#MOZJS_LIBRARIES[@]} -ne 1 ]]; then
    echo "Expected exactly one libmozjs shared library in ${DIST_BIN}; found ${#MOZJS_LIBRARIES[@]}." >&2
    printf '%s\n' "${MOZJS_LIBRARIES[@]}" >&2
    exit 3
fi

MOZJS_LIBRARY="${MOZJS_LIBRARIES[0]}"
MOZGLUE_LIBRARY="${DIST_BIN}/libmozglue.so"
LIBCXX_SHARED="${ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/${NDK_HOST_TAG}/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so"

if [[ ! -f "${MOZGLUE_LIBRARY}" ]]; then
    echo "Required SpiderMonkey runtime library was not found: ${MOZGLUE_LIBRARY}" >&2
    exit 3
fi

if [[ ! -f "${LIBCXX_SHARED}" ]]; then
    echo "Android ARM64 libc++_shared.so was not found: ${LIBCXX_SHARED}" >&2
    exit 3
fi

"${CLANG}" \
    --target=aarch64-linux-android26 \
    -std=c++20 \
    -DXP_UNIX=1 \
    -O2 \
    -fno-exceptions \
    -fno-rtti \
    -I"${DIST_DIR}/include" \
    "${SOURCE_FILE}" \
    "${MOZJS_LIBRARY}" \
    -Wl,-rpath-link,"${DIST_BIN}" \
    -Wl,--no-undefined \
    -landroid \
    -llog \
    -ldl \
    -lm \
    -lz \
    -o "${OUTPUT_DIR}/insee-jsapi-smoke"

cp "${MOZJS_LIBRARY}" "${OUTPUT_DIR}/"
cp "${MOZGLUE_LIBRARY}" "${OUTPUT_DIR}/"
cp "${LIBCXX_SHARED}" "${OUTPUT_DIR}/"
"${LLVM_READELF}" -h "${OUTPUT_DIR}/insee-jsapi-smoke" > "${OUTPUT_DIR}/elf-header.txt"
"${LLVM_READELF}" -d "${OUTPUT_DIR}/insee-jsapi-smoke" > "${OUTPUT_DIR}/dynamic-section.txt"
"${LLVM_READELF}" -d "${OUTPUT_DIR}/$(basename "${MOZJS_LIBRARY}")" > "${OUTPUT_DIR}/libmozjs-dynamic-section.txt"
"${LLVM_READELF}" -d "${OUTPUT_DIR}/libmozglue.so" > "${OUTPUT_DIR}/libmozglue-dynamic-section.txt"
printf '%s\\n' "$(basename "${MOZJS_LIBRARY}")" "libmozglue.so" "libc++_shared.so" > "${OUTPUT_DIR}/runtime-dependencies.txt"

grep -q "AArch64" "${OUTPUT_DIR}/elf-header.txt"
echo "INSEE JSAPI ARM64 embedder compiled and runtime libraries collected successfully."
