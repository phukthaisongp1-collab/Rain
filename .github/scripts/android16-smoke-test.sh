#!/usr/bin/env bash
set -Eeuo pipefail

package_name="com.rain.browser"
diagnostic_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
logcat_file="${diagnostic_dir}/rain-android16-logcat.txt"
devices_file="${diagnostic_dir}/rain-android16-adb-devices.txt"
process_file="${diagnostic_dir}/rain-android16-process-timeline.txt"
provider_file="${diagnostic_dir}/rain-android16-webview-provider.txt"
result_file="${diagnostic_dir}/rain-android16-smoke-result.txt"
mkdir -p "$diagnostic_dir"

result="NOT_STARTED"
failure_reason=""

record() {
  printf '[%s] %s\n' "$(date -u +'%Y-%m-%dT%H:%M:%SZ')" "$*" | tee -a "$result_file"
}

get_app_pids() {
  local pids

  pids="$(adb shell pidof "$package_name" 2>/dev/null | tr -d '\r' || true)"
  if [ -n "$pids" ]; then
    printf '%s\n' "$pids"
    return 0
  fi

  # Android toolbox ps output differs across API levels. Parse the standard
  # process listing by its final NAME column instead of relying on -o support.
  pids="$(adb shell ps -A 2>/dev/null |
    awk -v package="$package_name" '$NF == package || index($NF, package ":") == 1 { print $2 }' |
    tr -d '\r' || true)"
  if [ -n "$pids" ]; then
    printf '%s\n' "$pids"
    return 0
  fi

  # ActivityManager is the final fallback for emulator builds whose ps output
  # omits application process names. Filter the exact package before parsing
  # the PID from its ProcessRecord entry.
  adb shell dumpsys activity processes 2>/dev/null |
    grep -F "$package_name" |
    sed -nE 's/.*ProcessRecord\{[^ ]+ ([0-9]+):[^/ ]+.*/\1/p' |
    sort -u |
    tr -d '\r' || true
}

capture_diagnostics() {
  {
    echo "=== UTC timestamp ==="
    date -u
    echo "=== adb devices -l ==="
    adb devices -l 2>&1 || true
    echo "=== adb get-state ==="
    adb get-state 2>&1 || true
    echo "=== boot completed ==="
    adb shell getprop sys.boot_completed 2>&1 || true
    echo "=== Android build ==="
    adb shell getprop ro.build.version.sdk 2>&1 || true
    adb shell getprop ro.build.version.release 2>&1 || true
  } > "$devices_file"
  adb shell dumpsys webviewupdate > "$provider_file" 2>&1 || true
  adb logcat -b all -d -v threadtime > "$logcat_file" 2>&1 || true
  {
    echo "=== Android process table ==="
    adb shell ps -A 2>&1 || true
    echo "=== ActivityManager tracked processes ==="
    adb shell dumpsys activity processes 2>&1 || true
    echo "=== ActivityManager process exit info ==="
    adb shell dumpsys activity exit-info "$package_name" 2>&1 || true
    echo "=== Activity/task state ==="
    adb shell dumpsys activity activities 2>&1 || true
  } >> "$logcat_file"
  record "Diagnostics saved: $devices_file $provider_file $process_file $logcat_file"
}

fail() {
  result="$1"
  failure_reason="$2"
  record "SMOKE_RESULT=$result"
  record "FAILURE_REASON=$failure_reason"
  capture_diagnostics
  echo "::error::$failure_reason"
  exit 1
}

trap 'status=$?; if [ "$status" -ne 0 ]; then capture_diagnostics; fi' EXIT

: > "$result_file"
: > "$process_file"
record "Starting Android 16 smoke test."

echo "Waiting for Android emulator ADB connection."
timeout 180 adb wait-for-device || fail "ADB_DEVICE_FAILURE" "ADB did not report a ready emulator within 180 seconds."

boot_ready=false
for attempt in $(seq 1 180); do
  state="$(adb get-state 2>/dev/null || true)"
  if [ "$state" = "device" ]; then
    boot_completed="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    if [ "$boot_completed" = "1" ]; then
      boot_ready=true
      break
    fi
  fi
  sleep 2
done

if [ "$boot_ready" != "true" ]; then
  devices_snapshot="$(adb devices -l 2>&1 || true)"
  if printf '%s\n' "$devices_snapshot" | grep -Eq 'offline|no devices/emulators found'; then
    fail "ADB_DEVICE_FAILURE" "Emulator remained offline or unavailable while waiting for Android boot."
  fi
  fail "ADB_DEVICE_FAILURE" "Android emulator did not reach sys.boot_completed=1 within the boot wait window."
fi

api_level="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
if [ "$api_level" != "36" ]; then
  fail "ANDROID_API_MISMATCH" "Expected Android API 36 emulator, received API ${api_level:-unknown}."
fi

record "Android API level verified: $api_level"
{
  echo "=== adb devices -l ==="
  adb devices -l
  echo "=== Android API level ==="
  adb shell getprop ro.build.version.sdk
  echo "=== Android release ==="
  adb shell getprop ro.build.version.release
  echo "=== boot completed ==="
  adb shell getprop sys.boot_completed
} | tee "$devices_file"

instrumentation_filter=""
if [[ "${GITHUB_HEAD_REF:-}" == "fix/b8-compose-host-revision" || "${GITHUB_REF_NAME:-}" == "fix/b8-compose-host-revision" ]]; then
  instrumentation_filter="com.rain.browser.modules.browser.BrowserProductUiAcceptanceTest#bookmarksCanBeAddedEditedAndRemovedThroughBrowserUi"
elif [[ -n "${GITHUB_EVENT_PATH:-}" && -f "$GITHUB_EVENT_PATH" ]]; then
  instrumentation_filter="$(python3 - "$GITHUB_EVENT_PATH" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as event_file:
    event = json.load(event_file)

head_commit = event.get("head_commit") or {}
message = head_commit.get("message", "")
if "[B8_SINGLE_TEST]" in message:
    print(
        "com.rain.browser.modules.browser.BrowserProductUiAcceptanceTest"
        "#bookmarksCanBeAddedEditedAndRemovedThroughBrowserUi"
    )
PY
  )"
fi

if [[ -n "$instrumentation_filter" ]]; then
  record "Running targeted Android 16 instrumentation test: $instrumentation_filter"
  ./gradlew --no-daemon --stacktrace connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=$instrumentation_filter"
else
  record "Running Android 16 instrumentation tests, including WebView Provider verification."
  ./gradlew --no-daemon --stacktrace connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.browser.Html5VideoDetectionProbeTest,com.rain.browser.player.Media3FfmpegDecoderInstrumentedTest,com.rain.browser.engine.webplatform.B4WebPlatformInstrumentationTest,com.rain.browser.engine.renderer.B5LayoutEngineInstrumentationTest,com.rain.browser.engine.browserhost.BrowserHostNetworkAcceptanceTest,com.rain.browser.modules.browser.BrowserProductUiAcceptanceTest
fi

b8_log_file="${diagnostic_dir}/rain-b8-diagnostics.txt"
adb logcat -b all -d -v threadtime | grep -E ' [VDIWEF] B8[[:space:]]*:' | tee "$b8_log_file" || true
if [[ -s "$b8_log_file" ]]; then
  record "B8 diagnostic log captured: $b8_log_file"
else
  record "No B8 log entries were emitted by the targeted instrumentation test."
fi

record "Capturing selected WebView Provider diagnostics."
adb shell dumpsys webviewupdate > "$provider_file" 2>&1 || fail "WEBVIEW_PROVIDER_QUERY_FAILED" "Unable to capture Android WebView update service diagnostics."
if ! grep -Eiq 'Current WebView package|WebView package|\bversion(Name|Code)?\b' "$provider_file"; then
  fail "WEBVIEW_PROVIDER_UNVERIFIED" "WebView Provider instrumentation did not establish a provider; dumpsys output is retained for diagnosis."
fi
record "WebView Provider diagnostics captured: $provider_file"

record "Installing debug APK and launching RAIN."
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop "$package_name"
adb logcat -c
adb shell monkey -p "$package_name" 1

initial_pid=""
for attempt in 1 2 3; do
  state="$(adb get-state 2>/dev/null || true)"
  [ "$state" = "device" ] || fail "ADB_DEVICE_FAILURE" "ADB became unavailable during launch verification (state: ${state:-unknown})."
  pid="$(get_app_pids)"
  if [ -n "$pid" ]; then
    initial_pid="$pid"
    record "Initial app process detected: pid=$initial_pid on check $attempt."
    break
  fi
  record "App process not visible on initial check $attempt/3."
  sleep 3
done
[ -n "$initial_pid" ] || fail "PROCESS_NOT_FOUND" "RAIN process was not detected after launch."

record "Beginning 30-second continuous process observation; expected PID=$initial_pid."
start_epoch="$(date +%s)"
end_epoch=$((start_epoch + 30))
sample=0
while [ "$(date +%s)" -lt "$end_epoch" ]; do
  sample=$((sample + 1))
  state="$(adb get-state 2>/dev/null || true)"
  [ "$state" = "device" ] || fail "ADB_DEVICE_FAILURE" "ADB became unavailable during the 30-second observation."

  current_pids="$(get_app_pids)"
  timestamp="$(date -u +'%Y-%m-%dT%H:%M:%SZ')"
  if [ -z "$current_pids" ]; then
    printf '[%s] sample=%s pid=NONE status=NOT_RUNNING\n' "$timestamp" "$sample" | tee -a "$process_file"
    fail "PROCESS_EXITED_DURING_30S" "RAIN process disappeared before completing the 30-second stability window."
  fi

  process_status="$(adb shell "for p in $current_pids; do grep -E '^(Name|State):' /proc/\$p/status 2>/dev/null | tr '\n' ' '; echo; done" 2>/dev/null | tr -d '\r' || true)"
  printf '[%s] sample=%s pid=%s details=%s\n' "$timestamp" "$sample" "$current_pids" "${process_status:-status-unavailable}" | tee -a "$process_file"

  if printf '%s' "$process_status" | grep -Eq 'State:[[:space:]]+[ZX]'; then
    fail "PROCESS_ZOMBIE_OR_DEAD" "RAIN process entered zombie/dead state during the 30-second observation."
  fi
  sleep 2
done

final_pids="$(get_app_pids)"
[ -n "$final_pids" ] || fail "PROCESS_EXITED_AT_WINDOW_END" "RAIN process was not alive at the end of the 30-second observation."
if [ "$final_pids" != "$initial_pid" ]; then
  fail "PROCESS_RESTARTED" "RAIN process PID changed during the 30-second window (initial=$initial_pid final=$final_pids)."
fi

capture_diagnostics
if grep -q "FATAL EXCEPTION" "$logcat_file" && grep -q "Process: $package_name" "$logcat_file"; then
  fail "APP_CRASH_FATAL_EXCEPTION" "RAIN emitted FATAL EXCEPTION during the smoke test."
fi

result="PASS"
record "SMOKE_RESULT=PASS"
record "Continuous process observation completed: 30 seconds; stable PID=$initial_pid."
record "Evidence files: $logcat_file $devices_file $provider_file $process_file $result_file"
echo "Android 16 smoke test passed."

# Temporary B8 focused-run marker; removed after acceptance verification.
