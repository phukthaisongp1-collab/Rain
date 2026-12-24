#!/usr/bin/env bash
set -euo pipefail

: "${JAVA_HOME:?JAVA_HOME must be set by the JDK setup step}"

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
build_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
binary_path="$build_dir/singto-native-host-test"

"${CXX:-c++}" \
  -std=c++17 \
  -O1 \
  -g \
  -Wall \
  -Wextra \
  -Werror \
  -fsanitize=address,undefined \
  -fno-omit-frame-pointer \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/linux" \
  "$repo_root/app/src/main/cpp/host_tests/singto_native_host_test.cpp" \
  -o "$binary_path"

ASAN_OPTIONS=detect_leaks=1:halt_on_error=1 \
UBSAN_OPTIONS=halt_on_error=1 \
  "$binary_path"
