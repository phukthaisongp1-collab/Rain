#!/usr/bin/env bash
set -Eeuo pipefail

readonly api_level="36"
readonly system_image="system-images;android-36;google_apis;x86_64"
readonly avd_name="rain-android16"
readonly emulator_port="5554"
readonly emulator_boot_timeout=900
readonly emulator_options=(-accel on -no-window -gpu swiftshader -noaudio -no-boot-anim -no-snapshot -wipe-data)

sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$sdk_root" ]]; then
  echo "::error::ANDROID_HOME and ANDROID_SDK_ROOT are both unset."
  exit 2
fi

export ANDROID_AVD_HOME="${ANDROID_AVD_HOME:-$HOME/.android/avd}"
export ANDROID_SERIAL="emulator-${emulator_port}"
export EMULATOR_PORT="$emulator_port"
export PATH="$sdk_root/cmdline-tools/latest/bin:$sdk_root/platform-tools:$sdk_root/emulator:$PATH"

diagnostic_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
emulator_log="${diagnostic_dir}/rain-android16-emulator.log"
mkdir -p "$diagnostic_dir" "$ANDROID_AVD_HOME"
: > "$emulator_log"

emulator_pid=""

process_group_exists() {
  [[ -n "$emulator_pid" ]] && /bin/kill -0 -- "-$emulator_pid" 2>/dev/null
}

cleanup_emulator() {
  local exit_status=$?
  local attempt

  trap - EXIT INT TERM

  if [[ -n "$emulator_pid" ]]; then
    echo "::group::Terminate Android 16 Emulator"
    echo "Requesting graceful shutdown for $ANDROID_SERIAL."
    adb -s "$ANDROID_SERIAL" emu kill || true

    # Match the emulator's normal shutdown grace period before force cleanup.
    for attempt in $(seq 1 20); do
      process_group_exists || break
      sleep 1
    done

    if process_group_exists; then
      echo "Emulator process group $emulator_pid is still alive; sending SIGTERM."
      /bin/kill -TERM -- "-$emulator_pid" 2>/dev/null || true
      for attempt in $(seq 1 5); do
        process_group_exists || break
        sleep 1
      done
    fi

    if process_group_exists; then
      echo "Emulator process group $emulator_pid did not stop; sending SIGKILL."
      /bin/kill -KILL -- "-$emulator_pid" 2>/dev/null || true
      for attempt in $(seq 1 5); do
        process_group_exists || break
        sleep 1
      done
    fi

    if process_group_exists; then
      echo "::error::Android Emulator process group $emulator_pid remains after cleanup."
      exit_status=1
    else
      echo "Android Emulator process group cleanup completed."
    fi

    echo "Emulator log: $emulator_log"
    echo "::endgroup::"
  fi

  return "$exit_status"
}

trap cleanup_emulator EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

for command_name in sdkmanager avdmanager adb python3; do
  if ! command -v "$command_name" >/dev/null 2>&1; then
    echo "::error::Required Android SDK command not found: $command_name"
    exit 2
  fi
done

if [[ ! -x "$sdk_root/emulator/emulator" ]]; then
  echo "::error::Android Emulator binary is missing: $sdk_root/emulator/emulator"
  exit 2
fi

echo "::group::Create Android 16 Pixel 2 AVD"
printf 'no\n' | avdmanager create avd --force --name "$avd_name" --package "$system_image" --device pixel_2
avd_config="$ANDROID_AVD_HOME/$avd_name.avd/config.ini"
if [[ ! -f "$avd_config" ]]; then
  echo "::error::AVD configuration was not created: $avd_config"
  exit 2
fi
cat >> "$avd_config" <<'CONFIG'
hw.cpu.ncore=2
hw.ramSize=4096M
hw.heapSize=1024M
disk.dataPartition.size=6G
CONFIG
echo "AVD configured: API $api_level, Google APIs, x86_64, Pixel 2, 2 cores, 4096M RAM, 1024M heap, 6G data partition."
echo "::endgroup::"

echo "::group::Launch Android 16 Emulator"
emulator_pid="$(
  python3 - "$sdk_root/emulator/emulator" "$avd_name" "$emulator_port" "$emulator_log" "${emulator_options[@]}" <<'PY'
import subprocess
import sys

emulator_binary, avd_name, port, log_path, *options = sys.argv[1:]
with open(log_path, "ab", buffering=0) as log_file:
    process = subprocess.Popen(
        [emulator_binary, "-port", port, "-avd", avd_name, *options],
        stdin=subprocess.DEVNULL,
        stdout=log_file,
        stderr=subprocess.STDOUT,
        close_fds=True,
        start_new_session=True,
    )
print(process.pid)
PY
)"
if [[ ! "$emulator_pid" =~ ^[0-9]+$ ]]; then
  echo "::error::Could not obtain the Android Emulator process ID."
  exit 2
fi
echo "Started emulator PID/PGID=$emulator_pid; output is redirected to $emulator_log."
echo "::endgroup::"

echo "Waiting up to ${emulator_boot_timeout}s for Android API $api_level to boot."
boot_deadline=$((SECONDS + emulator_boot_timeout))
boot_completed=""

while (( SECONDS < boot_deadline )); do
  if ! /bin/kill -0 "$emulator_pid" 2>/dev/null; then
    echo "::error::Android Emulator exited before boot completed."
    tail -n 200 "$emulator_log" || true
    exit 1
  fi

  boot_completed="$(timeout 15s adb -s "$ANDROID_SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$boot_completed" == "1" ]]; then
    break
  fi
  sleep 2
done

if [[ "$boot_completed" != "1" ]]; then
  echo "::error::Android Emulator did not reach sys.boot_completed=1 within ${emulator_boot_timeout}s."
  tail -n 200 "$emulator_log" || true
  exit 1
fi

actual_api="$(adb -s "$ANDROID_SERIAL" shell getprop ro.build.version.sdk | tr -d '\r')"
if [[ "$actual_api" != "$api_level" ]]; then
  echo "::error::Expected Android API $api_level, received ${actual_api:-unknown}."
  exit 1
fi

adb -s "$ANDROID_SERIAL" shell input keyevent 82
adb -s "$ANDROID_SERIAL" shell settings put global window_animation_scale 0.0
adb -s "$ANDROID_SERIAL" shell settings put global transition_animation_scale 0.0
adb -s "$ANDROID_SERIAL" shell settings put global animator_duration_scale 0.0

echo "Android Emulator ready: API=$actual_api serial=$ANDROID_SERIAL."
echo "Running the unchanged Android 16 instrumentation and install-launch smoke suite."
bash .github/scripts/android16-smoke-test.sh
