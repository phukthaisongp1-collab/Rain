#!/usr/bin/env bash
set -Eeuo pipefail

diagnostic_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
diagnostic_label="${WEBVIEW_TEST_LABEL:-system-image}"
logcat_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-logcat.txt"
tombstone_dir="${diagnostic_dir}/rain-android16-${diagnostic_label}-tombstones"
bugreport_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-bugreport.zip"
devices_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-adb-devices.txt"
mkdir -p "$diagnostic_dir"

diagnostics_captured=false

capture_diagnostics() {
  if [ "$diagnostics_captured" = "true" ]; then
    return 0
  fi
  diagnostics_captured=true

  {
    echo "=== UTC timestamp ==="
    date -u
    echo "=== adb devices -l ==="
    adb devices -l 2>&1 || true
    echo "=== adb get-state ==="
    adb get-state 2>&1 || true
    echo "=== boot completed ==="
    adb shell getprop sys.boot_completed 2>&1 || true
    echo "=== WebView test label ==="
    echo "$diagnostic_label"
    echo "=== Android build identity ==="
    adb shell getprop ro.build.version.sdk_full 2>&1 || true
    adb shell getprop ro.build.version.incremental 2>&1 || true
    adb shell getprop ro.build.fingerprint 2>&1 || true
    echo "=== WebView provider ==="
    adb shell dumpsys webviewupdate 2>&1 || true
    webview_version="$(adb shell dumpsys package com.google.android.webview 2>/dev/null | sed -n -E '/versionName=/s/.*versionName=([^ ]+).*/\1/p' | head -n 1 | tr -d '\r')"
    if [ -n "$webview_version" ]; then
      echo "WEBVIEW_VERSION=$webview_version"
    else
      echo "WEBVIEW_VERSION=UNKNOWN"
    fi
    for webview_package in com.google.android.webview com.android.webview com.google.android.chrome com.android.chrome; do
      echo "=== WebView package: $webview_package ==="
      adb shell dumpsys package "$webview_package" 2>/dev/null | grep -m 1 -E 'versionName=|versionCode=' || true
    done
  } > "$devices_file"

  : > "$logcat_file"
  device_id="$(adb devices | awk '$2 == "device" { print $1; exit }')"
  if [ -z "$device_id" ]; then
    echo "No online emulator was available for logcat capture." > "$logcat_file"
  else
    for buffer in crash main system; do
      set +e
      timeout --signal=TERM --kill-after=2s 10s adb -s "$device_id" logcat -d -v threadtime -b "$buffer" >> "$logcat_file" 2>&1
      logcat_status=$?
      set -e
      echo "LOGCAT_BUFFER_${buffer}_EXIT=$logcat_status" >> "$devices_file"
    done
  fi

  echo "ADB diagnostics: $devices_file"
  echo "Logcat artifact: $logcat_file"

  mkdir -p "$tombstone_dir"
  : > "$tombstone_dir/.keep"
  set +e
  timeout --signal=TERM --kill-after=5s 20s adb root > "${diagnostic_dir}/rain-android16-${diagnostic_label}-adb-root.txt" 2>&1
  root_status=$?
  set -e
  echo "ADB_ROOT_EXIT=$root_status" >> "$devices_file"
  if [ "$root_status" -eq 0 ]; then
    timeout --signal=TERM --kill-after=5s 20s adb wait-for-device || true
    timeout --signal=TERM --kill-after=5s 60s adb pull /data/tombstones "$tombstone_dir" >> "$devices_file" 2>&1 || echo "TOMBSTONE_PULL_FAILED=1" >> "$devices_file"
  else
    echo "TOMBSTONE_CAPTURE_UNAVAILABLE=adb_root_failed" >> "$devices_file"
  fi

  set +e
  timeout --signal=TERM --kill-after=5s 150s adb bugreport "$bugreport_file" >> "$devices_file" 2>&1
  bugreport_status=$?
  set -e
  echo "BUGREPORT_EXIT=$bugreport_status" >> "$devices_file"

  dropbox_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-data-app-crash.txt"
  set +e
  timeout --signal=TERM --kill-after=5s 20s adb shell dumpsys dropbox --print data_app_crash > "$dropbox_file" 2>&1
  dropbox_status=$?
  set -e
  echo "DROPBOX_CRASH_EXIT=$dropbox_status" >> "$devices_file"

  exit_info_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-exit-info.txt"
  set +e
  timeout --signal=TERM --kill-after=5s 20s adb shell dumpsys activity exit-info com.rain.browser > "$exit_info_file" 2>&1
  exit_info_status=$?
  set -e
  echo "EXIT_INFO_EXIT=$exit_info_status" >> "$devices_file"

  echo "--------- POST_BUGREPORT_LOGCAT ---------" >> "$logcat_file"
  for buffer in crash main system; do
    set +e
    timeout --signal=TERM --kill-after=2s 10s adb logcat -d -v threadtime -b "$buffer" >> "$logcat_file" 2>&1
    post_logcat_status=$?
    set -e
    echo "POST_LOGCAT_BUFFER_${buffer}_EXIT=$post_logcat_status" >> "$devices_file"
  done
}

fail() {
  local classification="$1"
  local message="$2"
  capture_diagnostics
  echo "SMOKE_RESULT=$classification"
  echo "::error::$message"
  exit 1
}

trap 'status=$?; if [ "$status" -ne 0 ]; then capture_diagnostics; fi' EXIT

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

{
  echo "=== adb devices -l after boot ==="
  adb devices -l
  echo "=== Android API level ==="
  adb shell getprop ro.build.version.sdk
  echo "=== sys.boot_completed ==="
  adb shell getprop sys.boot_completed
  echo "=== WebView provider ==="
  adb shell dumpsys webviewupdate
  for webview_package in com.google.android.webview com.android.webview com.google.android.chrome com.android.chrome; do
    echo "=== WebView package: $webview_package ==="
    adb shell dumpsys package "$webview_package" 2>/dev/null | grep -m 1 -E 'versionName=|versionCode=' || true
  done
} | tee "$devices_file"

api_level="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
if [ "$api_level" != "36" ]; then
  fail "ADB_DEVICE_FAILURE" "Expected Android API 36 emulator, received API $api_level."
fi

echo "Preparing Android emulator user 0 before WebView initialization."
echo "ANDROID_CRYPTO_TYPE=$(adb shell getprop ro.crypto.type 2>/dev/null | tr -d '\r')" | tee -a "$devices_file"
keyguard_wm_output="$(timeout --signal=TERM --kill-after=2s 10s adb shell wm dismiss-keyguard 2>&1 || true)"
echo "KEYGUARD_WM_DISMISS=$keyguard_wm_output" | tee -a "$devices_file"
keyguard_input_output="$(timeout --signal=TERM --kill-after=2s 10s adb shell input keyevent 82 2>&1 || true)"
echo "KEYGUARD_INPUT_DISMISS=$keyguard_input_output" | tee -a "$devices_file"
sleep 2
unlock_output="$(timeout --signal=TERM --kill-after=2s 10s adb shell cmd activity unlock-user 0 2>&1 || true)"
echo "USER_UNLOCK_COMMAND=$unlock_output" | tee -a "$devices_file"
user_state=""
for attempt in $(seq 1 15); do
  user_state="$(timeout --signal=TERM --kill-after=2s 5s adb shell cmd activity get-started-user-state 0 2>/dev/null | tr -d '\r' || true)"
  echo "USER_UNLOCK_STATE_CHECK_$attempt=$user_state" >> "$devices_file"
  if [ "$user_state" = "RUNNING_UNLOCKED" ]; then
    break
  fi
  sleep 1
done
timeout --signal=TERM --kill-after=2s 10s adb shell dumpsys user >> "$devices_file" 2>&1 || true
timeout --signal=TERM --kill-after=2s 10s adb shell dumpsys activity activities | grep -A3 'KeyguardController:' >> "$devices_file" 2>&1 || true
if [ "$user_state" != "RUNNING_UNLOCKED" ]; then
  fail "USER_UNLOCK_FAILURE" "Android emulator user 0 did not reach RUNNING_UNLOCKED before WebView instrumentation (state: ${user_state:-unknown})."
fi
sleep 5
echo "Android emulator user 0 is unlocked."
echo "Running the existing Android 16 instrumentation probe."
set +e
./gradlew --no-daemon --stacktrace connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.browser.Html5VideoDetectionProbeTest
instrumentation_status=$?
set -e

instrumentation_source="app/build/outputs/androidTest-results/connected/debug/TEST-test(AVD) - 16.xml"
instrumentation_file="${diagnostic_dir}/rain-android16-${diagnostic_label}-instrumentation.xml"
if [ -s "$instrumentation_source" ]; then
  cp "$instrumentation_source" "$instrumentation_file"
else
  fail "INSTRUMENTATION_RESULT_MISSING" "Android 16 instrumentation did not produce its XML test result."
fi
if [ "$instrumentation_status" -ne 0 ]; then
  fail "INSTRUMENTATION_FAILURE" "Android 16 instrumentation tests failed (exit: $instrumentation_status)."
fi
echo "Android 16 instrumentation results saved: $instrumentation_file"

echo "Installing the debug APK and launching RAIN."
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop com.rain.browser
adb logcat -c
adb shell monkey -p com.rain.browser 1

for attempt in 1 2 3; do
  state="$(adb get-state 2>/dev/null || true)"
  if [ "$state" != "device" ]; then
    fail "ADB_DEVICE_FAILURE" "ADB became unavailable during launch verification (state: ${state:-unknown})."
  fi

  pid="$(adb shell pidof com.rain.browser 2>/dev/null | tr -d '\r' || true)"
  if [ -n "$pid" ]; then
    echo "RAIN process is alive: $pid"
    sleep 5
    stable_pid="$(adb shell pidof com.rain.browser 2>/dev/null | tr -d '\r' || true)"
    if [ -z "$stable_pid" ]; then
      echo "RAIN process exited during the 5-second startup stability check."
      capture_diagnostics
      echo "SMOKE_RESULT=APP_CRASHED_DURING_STARTUP_STABILITY_CHECK"
      exit 1
    fi
    if [ "$stable_pid" != "$pid" ]; then
      echo "RAIN process changed from PID $pid to $stable_pid during startup stability check."
      capture_diagnostics
      echo "SMOKE_RESULT=APP_RESTARTED_DURING_STARTUP_STABILITY_CHECK"
      exit 1
    fi
    echo "RAIN process remained stable for 5 seconds: $stable_pid"
    capture_diagnostics
    final_pid="$(adb shell pidof com.rain.browser 2>/dev/null | tr -d '\r' || true)"
    if [ -z "$final_pid" ]; then
      echo "RAIN process exited during diagnostics capture."
      echo "SMOKE_RESULT=APP_CRASHED_DURING_DIAGNOSTICS"
      exit 1
    fi
    echo "RAIN process remained alive after diagnostics: $final_pid"
    echo "SMOKE_RESULT=PASS"
    exit 0
  fi

  echo "RAIN process not visible after check ${attempt}/3."
  if [ "$attempt" -lt 3 ]; then
    sleep 3
  fi
done

capture_diagnostics
devices_snapshot="$(cat "$devices_file" 2>/dev/null || true)"
if printf '%s\n' "$devices_snapshot" | grep -Eq 'offline|no devices/emulators found'; then
  echo "SMOKE_RESULT=ADB_DEVICE_FAILURE"
  echo "::error::ADB device became offline or disappeared during process verification."
  exit 1
fi

fatal_for_rain=false
fatal_evidence="$(
  awk '
    /FATAL EXCEPTION/ {
      pending=1
      print "DECISION_EVIDENCE: " $0
      next
    }
    pending && /Process:/ {
      print "DECISION_EVIDENCE: " $0
      if ($0 ~ /Process: com\.rain\.browser([,[:space:]]|$)/) {
        found=1
      }
      pending=0
    }
  ' "$logcat_file"
)"
if [ -n "$fatal_evidence" ]; then
  printf '%s\n' "$fatal_evidence"
fi
if printf '%s\n' "$fatal_evidence" | grep -Eq 'Process: com\.rain\.browser([,[:space:]]|$)'; then
  fatal_for_rain=true
fi

if [ "$fatal_for_rain" = "true" ]; then
  echo "SMOKE_RESULT=APP_CRASH_FATAL_EXCEPTION"
  echo "::error::A FATAL EXCEPTION explicitly identifies Process: com.rain.browser."
  exit 1
fi

echo "SMOKE_RESULT=PROCESS_NOT_FOUND_NO_MATCHING_FATAL"
echo "::error::RAIN process was not found after three checks, but no FATAL EXCEPTION explicitly identified Process: com.rain.browser."
exit 1
