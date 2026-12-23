#!/usr/bin/env bash
set -euo pipefail

readonly ndk_version="27.2.12479018"
readonly ndk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?ANDROID_SDK_ROOT or ANDROID_HOME is required}}/ndk/${ndk_version}"
readonly readelf="${ndk_root}/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf"
readonly report="app/build/n6-device-test/singto-native-abi.txt"

mkdir -p "$(dirname "$report")"
: > "$report"

if [[ ! -x "$readelf" ]]; then
  echo "Missing pinned NDK llvm-readelf: $readelf" >&2
  exit 1
fi

mapfile -d '' libraries < <(
  find app/build/intermediates -type f -name 'libsingto_native.so' -print0 | sort -z
)
if [[ "${#libraries[@]}" -eq 0 ]]; then
  echo "No built libsingto_native.so found under app/build/intermediates" >&2
  exit 1
fi

declare -A seen_abis=()
for library in "${libraries[@]}"; do
  abi="$(basename "$(dirname "$library")")"
  case "$abi" in
    arm64-v8a)
      expected_machine="AArch64"
      ;;
    x86_64)
      expected_machine="Advanced Micro Devices X86-64"
      ;;
    *)
      echo "Unexpected SINGTO ABI directory: $abi ($library)" >&2
      exit 1
      ;;
  esac

  header="$("$readelf" -h "$library")"
  grep -q 'Class:.*ELF64' <<< "$header" || {
    echo "Expected ELF64 for $library" >&2
    exit 1
  }
  grep -Fq "Machine:                           $expected_machine" <<< "$header" || {
    echo "Unexpected ELF machine for $library (expected $expected_machine)" >&2
    exit 1
  }

  needed="$("$readelf" -d "$library" | sed -n 's/.*Shared library: \[\(.*\)\].*/\1/p')"
  while IFS= read -r dependency; do
    [[ -z "$dependency" ]] && continue
    case "$dependency" in
      libc.so|libm.so|libdl.so|liblog.so|libandroid.so|libz.so|libjnigraphics.so|libnativewindow.so|libEGL.so|libGLESv2.so|libvulkan.so|libaaudio.so|libmediandk.so)
        ;;
      *)
        echo "Unapproved or unexplained SINGTO dynamic dependency: $dependency" >&2
        exit 1
        ;;
    esac
  done <<< "$needed"

  {
    echo "file=$library"
    echo "abi=$abi"
    echo "machine=$expected_machine"
    echo "sha256=$(sha256sum "$library" | awk '{print $1}')"
    if [[ -n "$needed" ]]; then
      while IFS= read -r dependency; do
        [[ -n "$dependency" ]] && echo "needed=$dependency"
      done <<< "$needed"
    else
      echo "needed=none"
    fi
    echo
  } >> "$report"

  seen_abis["$abi"]=1
done

for abi in arm64-v8a x86_64; do
  if [[ -z "${seen_abis[$abi]:-}" ]]; then
    echo "Required SINGTO ABI was not built: $abi" >&2
    exit 1
  fi
done

if grep -Eq 'libc\+\+_shared\.so|libstdc\+\+\.so' "$report"; then
  echo "Unexpected C++ runtime dependency in SINGTO native output" >&2
  exit 1
fi

cat "$report"
