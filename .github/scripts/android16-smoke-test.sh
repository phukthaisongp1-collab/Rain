#!/usr/bin/env bash
set -Eeuo pipefail

diagnostic_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
diagnostic_label="${WEBVIEW_TEST_LABEL:-system-image}"
diagnostics_captured=false
logcat_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-logcat.txt"
tombstone_dir="${diagnostic_dir}/rain-android16-${diagnostic_label}-tombstones"
bugreport_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-bugreport.zip"
devices_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-adb-devices.txt"
mkdir -p "$diagnostic_dir"

capture_diagnostics() {
  if [ "$diagnostics_captured" = "true" ]; then return 0; fi
  diagnostics_captured=true
  local device_id
  device_id="$(adb devices | awk '$2 == "device" { print $1; exit }')"
  {
    echo "=== UTC ==="; date -u
    echo "=== adb devices ==="; adb devices -l 2>&1 || true
    echo "=== WebView provider ==="; adb shell dumpsys webviewupdate 2>&1 || true
    echo "=== build fingerprint ==="; adb shell getprop ro.build.fingerprint 2>&1 || true
    for package in com.google.android.webview com.android.webview com.google.android.chrome com.android.chrome; do
      echo "=== $package ==="
      adb shell dumpsys package "$package" 2>/dev/null | grep -m 2 -E 'versionName=|versionCode=' || true
    done
    version="$(adb shell dumpsys webviewupdate 2>/dev/null | sed -n -E 's/.*Current WebView package \([^)]*\) version ([^ ]+).*/\1/p' | head -n 1 | tr -d '\r')"
    echo "WEBVIEW_VERSION=${version:-UNKNOWN}"
  } > "$devices_file"

  : > "$logcat_file"
  if [ -n "$device_id" ]; then
    for buffer in crash main system; do
      timeout --signal=TERM --kill-after=2s 15s adb -s "$device_id" logcat -d -v threadtime -b "$buffer" >> "$logcat_file" 2>&1 || true
    done
    mkdir -p "$tombstone_dir"
    : > "$tombstone_dir/.keep"
    timeout --signal=TERM --kill-after=5s 30s adb -s "$device_id" root >> "$devices_file" 2>&1 || true
    timeout --signal=TERM --kill-after=5s 30s adb -s "$device_id" wait-for-device >> "$devices_file" 2>&1 || true
    timeout --signal=TERM --kill-after=5s 45s adb -s "$device_id" pull /data/tombstones "$tombstone_dir" >> "$devices_file" 2>&1 || true
    timeout --signal=TERM --kill-after=5s 150s adb -s "$device_id" bugreport "$bugreport_file" >> "$devices_file" 2>&1 || true
    timeout --signal=TERM --kill-after=5s 20s adb -s "$device_id" shell dumpsys dropbox --print data_app_crash > "${diagnostic_dir}/rain-android16-${diagnostic_label}-data-app-crash.txt" 2>&1 || true
    timeout --signal=TERM --kill-after=5s 20s adb -s "$device_id" shell dumpsys activity exit-info com.rain.browser > "${diagnostic_dir}/rain-android16-${diagnostic_label}-exit-info.txt" 2>&1 || true
  else
    echo "No online emulator available." > "$logcat_file"
  fi
}

fail() {
  echo "SMOKE_RESULT=$1"
  echo "::error::$2"
  capture_diagnostics
  exit 1
}
trap 'status=$?; if [ "$status" -ne 0 ]; then capture_diagnostics; fi' EXIT

timeout 180 adb wait-for-device || fail ADB_DEVICE_FAILURE "ADB did not become ready."
boot_ready=false
for attempt in $(seq 1 180); do
  if [ "$(adb get-state 2>/dev/null || true)" = device ] && [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then
    boot_ready=true; break
  fi
  sleep 2
done
[ "$boot_ready" = true ] || fail ADB_DEVICE_FAILURE "Android boot did not complete."
api="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
[ "$api" = 36 ] || fail ADB_DEVICE_FAILURE "Expected API 36, got $api."

echo "Preparing unlocked emulator user."
adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
adb shell cmd activity unlock-user 0 >/dev/null 2>&1 || true
for attempt in $(seq 1 20); do
  [ "$(adb shell cmd activity get-started-user-state 0 2>/dev/null | tr -d '\r')" = RUNNING_UNLOCKED ] && break
  sleep 1
done
[ "$(adb shell cmd activity get-started-user-state 0 2>/dev/null | tr -d '\r')" = RUNNING_UNLOCKED ] || fail USER_UNLOCK_FAILURE "Emulator user 0 did not unlock."

echo "Running Android instrumentation probes."
set +e
./gradlew --no-daemon --stacktrace connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.browser.Html5VideoDetectionProbeTest,com.rain.browser.browser.MainActivityWebViewListenerSmokeTest
instrumentation_status=$?
set -e
instrumentation_source="app/build/outputs/androidTest-results/connected/debug/TEST-test(AVD) - 16.xml"
instrumentation_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-instrumentation.xml"
[ -s "$instrumentation_source" ] || fail INSTRUMENTATION_RESULT_MISSING "Instrumentation XML is missing."
cp "$instrumentation_source" "$instrumentation_file"
instrumentation_failed=false
if [ "$instrumentation_status" -ne 0 ]; then
  instrumentation_failed=true
  echo "INSTRUMENTATION_RESULT=FAIL" | tee -a "$devices_file"
else
  echo "INSTRUMENTATION_RESULT=PASS" | tee -a "$devices_file"
fi

echo "Launching RAIN through launcher activity with am start -W."
adb shell am force-stop com.rain.browser
adb logcat -c
start_output="$(adb shell am start -W -n com.rain.browser/.update.UpdateGateActivity 2>&1)" || fail APP_LAUNCH_FAILURE "am start -W failed: $start_output"
printf '%s\n' "$start_output" | tee "${diagnostic_dir}/rain-android16-${diagnostic_label}-am-start.txt"
printf '%s\n' "$start_output" | grep -q 'Status: ok' || fail APP_LAUNCH_FAILURE "am start -W did not return Status: ok."

initial_pid="$(adb shell pidof com.rain.browser 2>/dev/null | tr -d '\r' | awk '{print $1}')"
[ -n "$initial_pid" ] || fail APP_PROCESS_MISSING "RAIN PID was not present immediately after launch."
echo "INITIAL_RAIN_PID=$initial_pid"

for second in $(seq 1 20); do
  current_pid="$(adb shell pidof com.rain.browser 2>/dev/null | tr -d '\r' | awk '{print $1}')"
  [ -n "$current_pid" ] || fail APP_PROCESS_DIED "RAIN process disappeared at second $second."
  [ "$current_pid" = "$initial_pid" ] || fail APP_PID_CHANGED "RAIN PID changed from $initial_pid to $current_pid at second $second."

  activity_dump="$(adb shell dumpsys activity activities 2>/dev/null)"
  printf '%s\n' "$activity_dump" | grep -E 'com\.rain\.browser/\.MainActivity|com\.rain\.browser\.MainActivity' | grep -q 'RESUMED' || {
    if printf '%s\n' "$activity_dump" | grep -E 'mResumedActivity|topResumedActivity' | grep -q 'com\.rain\.browser.*MainActivity'; then :; else
      fail APP_NOT_RESUMED "MainActivity was not RESUMED at second $second."
    fi
  }

  crash_log="$(adb logcat -d -v threadtime -b crash 2>&1 || true)"
  all_log="$(adb logcat -d -v threadtime -b all 2>&1 || true)"
  combined_log="$crash_log
$all_log"
  if printf '%s\n' "$combined_log" | awk '
    /FATAL EXCEPTION/ { pending=1; block=$0 ORS; next }
    pending { block=block $0 ORS; if (/Process:/) { if (/Process: com\.rain\.browser([,[:space:]]|$)/) found=1; pending=0 } }
    END { exit(found ? 0 : 1) }'; then
    fail APP_FATAL_EXCEPTION "FATAL EXCEPTION identifies Process: com.rain.browser."
  fi
  if printf '%s\n' "$combined_log" | grep -Eiq 'ANR in com\.rain\.browser|ANR.*com\.rain\.browser|Application Not Responding.*com\.rain\.browser|Process com\.rain\.browser.*has died|Process: com\.rain\.browser.*has died'; then
    fail APP_ANR_OR_DIED "RAIN ANR or process death was recorded."
  fi
  sleep 1
done

final_pid="$(adb shell pidof com.rain.browser 2>/dev/null | tr -d '\r' | awk '{print $1}')"
[ "$final_pid" = "$initial_pid" ] || fail APP_PID_CHANGED "RAIN PID changed during the 20-second gate."
capture_diagnostics
if [ "$instrumentation_failed" = true ]; then
  echo "SMOKE_RESULT=INSTRUMENTATION_FAILURE"
  echo "::error::MainActivity listener instrumentation test failed."
  exit 1
fi
echo "SMOKE_RESULT=PASS"
echo "RAIN_PID_STABLE=$initial_pid"
