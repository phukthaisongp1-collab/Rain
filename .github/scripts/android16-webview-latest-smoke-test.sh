#!/usr/bin/env bash
set -Eeuo pipefail

diagnostic_dir="${RUNNER_TEMP:-${TMPDIR:-/tmp}}"
metadata_file="${diagnostic_dir}/rain-android16-latest-stable-install.txt"
mkdir -p "$diagnostic_dir"

provider_snapshot() {
  adb shell dumpsys webviewupdate 2>&1 || true
  for webview_package in com.google.android.webview com.android.webview com.google.android.chrome com.android.chrome; do
    echo "=== WebView package: $webview_package ==="
    adb shell dumpsys package "$webview_package" 2>/dev/null | grep -m 1 -E 'versionName=|versionCode=' || true
  done
}

provider_version() {
  local snapshot package version
  snapshot="$(adb shell dumpsys webviewupdate 2>/dev/null || true)"
  package="$(printf '%s\n' "$snapshot" | sed -nE 's/.*Current WebView package \(name, version\): \(([^,]+),.*/\1/p' | head -n 1)"
  if [ -n "$package" ]; then
    version="$(adb shell dumpsys package "$package" 2>/dev/null | sed -nE 's/.*versionName=([^ ]+).*/\1/p' | head -n 1 | tr -d '\r')"
    if [ -n "$version" ]; then
      printf '%s|%s\n' "$package" "$version"
      return 0
    fi
  fi
  for package in com.google.android.webview com.android.webview com.google.android.chrome com.android.chrome; do
    version="$(adb shell dumpsys package "$package" 2>/dev/null | sed -nE 's/.*versionName=([^ ]+).*/\1/p' | head -n 1 | tr -d '\r')"
    if [ -n "$version" ]; then
      printf '%s|%s\n' "$package" "$version"
      return 0
    fi
  done
  return 1
}

echo "Waiting for Android emulator before Play Store WebView update attempt."
timeout 180 adb wait-for-device
for attempt in $(seq 1 180); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then
    break
  fi
  sleep 2
done
if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" != "1" ]; then
  echo "LATEST_STABLE_INSTALL_RESULT=EMULATOR_BOOT_FAILED" | tee "$metadata_file"
  exit 1
fi

before="$(provider_version || true)"
{
  echo "=== Android 16 WebView latest-stable installation attempt ==="
  date -u
  echo "=== Provider before Play Store ==="
  provider_snapshot
  echo "PROVIDER_BEFORE=$before"
} | tee "$metadata_file"

install_result="UNAVAILABLE"
install_reason="Play Store did not confirm an update or current latest version."
update_clicked=false

if adb shell am start -a android.intent.action.VIEW -d "market://details?id=com.google.android.webview" >/dev/null 2>&1; then
  for attempt in $(seq 1 30); do
    adb shell uiautomator dump /sdcard/rain-webview-playstore.xml >/dev/null 2>&1 || true
    adb pull /sdcard/rain-webview-playstore.xml "$diagnostic_dir/rain-webview-playstore.xml" >/dev/null 2>&1 || true

    action="$(python3 - "$diagnostic_dir/rain-webview-playstore.xml" <<'PY'
import sys
import xml.etree.ElementTree as ET

path = sys.argv[1]
try:
    root = ET.parse(path).getroot()
except Exception:
    raise SystemExit(0)

for node in root.iter("node"):
    label = node.attrib.get("text", "").strip()
    description = node.attrib.get("content-desc", "").strip()
    if label in {"Update", "Install"} or description in {"Update", "Install"}:
        print(f"{label or description}|{node.attrib.get('bounds', '')}")
        break
    if label == "Open" or description == "Open":
        print("Open|")
        break
    if "Sign in" in label or "Sign in" in description:
        print("Sign in|")
        break
PY
)"
    current="$(provider_version || true)"

    if [ -n "$current" ] && [ "$current" != "$before" ]; then
      before="$current"
      current_version="${current#*|}"
      current_major="${current_version%%.*}"
      if [[ "$current_major" =~ ^[0-9]+$ ]] && [ "$current_major" -ge 159 ]; then
        install_result="UPDATED"
        install_reason="Play Store installed Android WebView major version $current_major."
        break
      fi
      install_reason="Play Store updated the provider to $current, but stable WebView major version 159 is still required."
    fi

    if [[ "$action" == Update\|* || "$action" == Install\|* ]]; then
      bounds="${action#*|}"
      if [[ "$bounds" =~ \[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\] ]]; then
        center_x=$(( (BASH_REMATCH[1] + BASH_REMATCH[3]) / 2 ))
        center_y=$(( (BASH_REMATCH[2] + BASH_REMATCH[4]) / 2 ))
        adb shell input tap "$center_x" "$center_y"
        update_clicked=true
        install_reason="Tapped the Play Store update/install control; waiting for package version change."
      fi
    elif [ "$action" = "Open|" ] && [ -n "$current" ]; then
      current_version="${current#*|}"
      current_major="${current_version%%.*}"
      if [[ "$current_major" =~ ^[0-9]+$ ]] && [ "$current_major" -ge 159 ]; then
        install_result="NO_UPDATE_AVAILABLE"
        install_reason="Play Store offered Open; stable WebView major version $current_major is already installed."
      elif [ "$update_clicked" = "true" ]; then
        install_reason="The Play Store update action completed without installing stable WebView major version 159; installed provider is $current."
      else
        install_reason="Play Store offered Open but the installed provider is $current; Google release notes list Android WebView v159."
      fi
      break
    elif [ "$action" = "Sign in|" ]; then
      install_reason="Play Store requires sign-in before it can offer or install the WebView update."
      break
    fi

    sleep 20
  done
else
  install_reason="The Play Store WebView listing could not be opened on this emulator."
fi

if [ "$install_result" = "UNAVAILABLE" ] && [ "$update_clicked" = "true" ]; then
  install_reason="Play Store update was tapped, but the installed provider version did not change before the wait limit."
fi

{
  echo "INSTALL_RESULT=$install_result"
  echo "INSTALL_REASON=$install_reason"
  echo "=== Provider after Play Store ==="
  provider_snapshot
  echo "PROVIDER_AFTER_VERSION=$(provider_version || true)"
} | tee -a "$metadata_file"

set +e
WEBVIEW_TEST_LABEL=latest-stable bash .github/scripts/android16-smoke-test.sh
smoke_status=$?
set -e

if [ "$smoke_status" -ne 0 ]; then
  exit "$smoke_status"
fi

if [ "$install_result" = "UNAVAILABLE" ]; then
  echo "LATEST_STABLE_INSTALL_RESULT=UNAVAILABLE"
  echo "::error::$install_reason"
  exit 1
fi

echo "LATEST_STABLE_INSTALL_RESULT=$install_result"
