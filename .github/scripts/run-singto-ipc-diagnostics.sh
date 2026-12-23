#!/usr/bin/env bash
set -uo pipefail

mkdir -p app/build/n6-device-test/diagnostic-results
adb logcat -c

./gradlew --no-daemon --stacktrace \
  -PrainTestBuildType=n6Diagnostic \
  -PrainIpcDiagnostics=true \
  -PrainIpcReleaseDelayMs=0 \
  :app:connectedN6DiagnosticAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.engine.renderer.RasterFramePfdTransportInstrumentationTest,com.rain.browser.engine.renderer.RendererFrameIpcInstrumentationTest#isolatedRendererReturnsNativeRasterizedPixelsThroughMessengerAndPfd,com.rain.browser.engine.renderer.RendererFrameIpcInstrumentationTest#isolatedRendererReturnsNative512FrameThroughMessengerAndPfd,com.rain.browser.engine.renderer.RendererCancellationInstrumentationTest,com.rain.browser.engine.renderer.RendererProcessDeathInstrumentationTest,com.rain.browser.engine.renderer.RendererDescriptorLeakInstrumentationTest,com.rain.browser.engine.renderer.singto.NativeSingtoRasterizerInstrumentationTest"
baseline_suite_status=$?
cp -R app/build/outputs/androidTest-results/connected/n6Diagnostic \
  app/build/n6-device-test/diagnostic-results/baseline-suite

adb logcat -d -s SingtoNativePerf:I > app/build/n6-device-test/singto-native-perf.log
native_perf_line=$(grep -E 'size=512x512;commands=5;iterations=50;p50_ns=[0-9]+;p95_ns=[0-9]+;.*budget_p95_ns=50000000' app/build/n6-device-test/singto-native-perf.log | tail -n 1 || true)
native_perf_p50_ns=$(sed -n 's/.*;p50_ns=\([0-9][0-9]*\);p95_ns=.*/\1/p' <<< "$native_perf_line")
native_perf_p95_ns=$(sed -n 's/.*;p95_ns=\([0-9][0-9]*\);.*budget_p95_ns=.*/\1/p' <<< "$native_perf_line")
if [[ -z "$native_perf_line" || -z "$native_perf_p50_ns" || -z "$native_perf_p95_ns" ]]; then
  echo "Missing SINGTO native P50/P95 instrumentation metrics" >&2
  baseline_suite_status=1
fi
if [[ -n "$native_perf_p95_ns" && "$native_perf_p95_ns" -gt 50000000 ]]; then
  echo "SINGTO native geometry P95 exceeded the 50 ms smoke budget" >&2
  baseline_suite_status=1
fi

./gradlew --no-daemon --stacktrace \
  -PrainTestBuildType=n6Diagnostic \
  -PrainIpcDiagnostics=true \
  -PrainIpcReleaseDelayMs=0 \
  :app:connectedN6DiagnosticAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.engine.renderer.RendererFrameIpcInstrumentationTest#isolatedRendererReturnsCorrectFramesAcrossViewportResize"
baseline_resize_status=$?
cp -R app/build/outputs/androidTest-results/connected/n6Diagnostic \
  app/build/n6-device-test/diagnostic-results/baseline-resize-30-cycles
adb logcat -d -s RainIpcDiag:D > app/build/n6-device-test/rain-ipc-diag-baseline.log

adb logcat -c
./gradlew --no-daemon --stacktrace \
  -PrainTestBuildType=n6Diagnostic \
  -PrainIpcDiagnostics=true \
  -PrainIpcReleaseDelayMs=500 \
  :app:connectedN6DiagnosticAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.engine.renderer.RendererFrameIpcInstrumentationTest#delayedRenderReleaseProducesFrameBusyDiagnostic" 
delay_experiment_status=$?
cp -R app/build/outputs/androidTest-results/connected/n6Diagnostic \
  app/build/n6-device-test/diagnostic-results/delay-500ms-30-runs
adb logcat -d -s RainIpcDiag:D > app/build/n6-device-test/rain-ipc-diag-delay-500ms.log

baseline_client_sends=$(grep -c 'client_send requestId=' app/build/n6-device-test/rain-ipc-diag-baseline.log || true)
baseline_frame_reads=$(grep -c 'client_pfd_read_complete requestId=' app/build/n6-device-test/rain-ipc-diag-baseline.log || true)
baseline_frame_busy=$(grep -c 'service_reply type=ERROR .*result=FRAME_BUSY' app/build/n6-device-test/rain-ipc-diag-baseline.log || true)
baseline_releases=$(grep -c 'service_release .*released=true' app/build/n6-device-test/rain-ipc-diag-baseline.log || true)
delay_frame_busy=$(grep -c 'service_reply type=ERROR .*result=FRAME_BUSY' app/build/n6-device-test/rain-ipc-diag-delay-500ms.log || true)
delay_releases=$(grep -c 'service_release .*released=true' app/build/n6-device-test/rain-ipc-diag-delay-500ms.log || true)
if [[ "$delay_frame_busy" -ne 30 || "$delay_releases" -ne 30 ]]; then
  delay_experiment_status=1
fi

printf 'baseline_suite_exit=%s\nbaseline_resize_30_cycles_exit=%s\nbaseline_client_sends=%s\nbaseline_pfd_reads=%s\nbaseline_frame_busy=%s\nbaseline_render_releases=%s\ndelay_experiment_30_runs_exit=%s\ndelay_frame_busy=%s\ndelay_render_releases=%s\n' \
  "$baseline_suite_status" "$baseline_resize_status" "$baseline_client_sends" \
  "$baseline_frame_reads" "$baseline_frame_busy" "$baseline_releases" \
  "$delay_experiment_status" "$delay_frame_busy" "$delay_releases" \
  > app/build/n6-device-test/rain-ipc-diag-status.txt
printf 'native_perf_p50_ns=%s\nnative_perf_p95_ns=%s\n' \
  "$native_perf_p50_ns" "$native_perf_p95_ns" \
  > app/build/n6-device-test/singto-native-perf-status.txt

if [[ "$baseline_suite_status" -ne 0 || "$baseline_resize_status" -ne 0 || "$delay_experiment_status" -ne 0 ]]; then
  exit 1
fi