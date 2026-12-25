#!/usr/bin/env bash
set -uo pipefail

mkdir -p app/build/n6-device-test/diagnostic-results
performance_gate_status=0
baseline_instrumentation_status=0

# Keep Log.d IPC diagnostics out of the performance measurement path.
adb logcat -c
./gradlew --no-daemon --stacktrace \
  -PrainTestBuildType=n6Diagnostic \
  -PrainIpcDiagnostics=false \
  -PrainIpcReleaseDelayMs=0 \
  :app:connectedN6DiagnosticAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.engine.renderer.RendererFrameIpcInstrumentationTest#isolatedRendererReturnsNative512FrameThroughMessengerAndPfd,com.rain.browser.engine.renderer.singto.NativeSingtoRasterizerInstrumentationTest"
performance_instrumentation_status=$?
cp -R app/build/outputs/androidTest-results/connected/n6Diagnostic \
  app/build/n6-device-test/diagnostic-results/performance-suite
if [[ "$performance_instrumentation_status" -ne 0 ]]; then
  baseline_instrumentation_status=1
fi
adb logcat -d -s SingtoNativePerf:I > app/build/n6-device-test/singto-native-perf.log

# Run lifecycle, descriptor and IPC diagnostics separately with logging enabled.
adb logcat -c
./gradlew --no-daemon --stacktrace \
  -PrainTestBuildType=n6Diagnostic \
  -PrainIpcDiagnostics=true \
  -PrainIpcReleaseDelayMs=0 \
  :app:connectedN6DiagnosticAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=com.rain.browser.engine.renderer.RasterFramePfdTransportInstrumentationTest,com.rain.browser.engine.renderer.RendererFrameIpcInstrumentationTest#isolatedRendererReturnsNativeRasterizedPixelsThroughMessengerAndPfd,com.rain.browser.engine.renderer.RendererCancellationInstrumentationTest,com.rain.browser.engine.renderer.RendererProcessDeathInstrumentationTest,com.rain.browser.engine.renderer.RendererDescriptorLeakInstrumentationTest"
diagnostic_instrumentation_status=$?
cp -R app/build/outputs/androidTest-results/connected/n6Diagnostic \
  app/build/n6-device-test/diagnostic-results/baseline-suite
if [[ "$diagnostic_instrumentation_status" -ne 0 ]]; then
  baseline_instrumentation_status=1
fi

native_perf_line=$(grep -E 'size=512x512;commands=5;iterations=50;p50_ns=[0-9]+;p95_ns=[0-9]+;.*budget_p95_ns=50000000' app/build/n6-device-test/singto-native-perf.log | tail -n 1 || true)
native_perf_p50_ns=$(sed -n 's/.*;p50_ns=\([0-9][0-9]*\);p95_ns=.*/\1/p' <<< "$native_perf_line")
native_perf_p95_ns=$(sed -n 's/.*;p95_ns=\([0-9][0-9]*\);.*budget_p95_ns=.*/\1/p' <<< "$native_perf_line")

pfd_perf_line=$(grep -E 'size=512x512;path=messenger-pfd;commands=5;iterations=50;p50_ns=[0-9]+;p95_ns=[0-9]+;throughput_fps=[0-9.]+;read_buffer_bytes=65536' app/build/n6-device-test/singto-native-perf.log | tail -n 1 || true)
pfd_perf_p50_ns=$(sed -n 's/.*;p50_ns=\([0-9][0-9]*\);p95_ns=.*/\1/p' <<< "$pfd_perf_line")
pfd_perf_p95_ns=$(sed -n 's/.*;p95_ns=\([0-9][0-9]*\);throughput_fps=.*/\1/p' <<< "$pfd_perf_line")
pfd_perf_throughput_fps=$(sed -n 's/.*;throughput_fps=\([0-9.]*\);read_buffer_bytes=.*/\1/p' <<< "$pfd_perf_line")

b5_perf_line=$(grep -E 'size=1080x1920;path=b5-android-text;commands=1;text_lines=16;iterations=50;p50_ns=[0-9]+;p95_ns=[0-9]+;throughput_fps=[0-9.]+;cpu_total_ms=[0-9]+;java_heap_before_bytes=[0-9]+;sampled_peak_java_heap_bytes=[0-9]+;native_heap_before_bytes=[0-9]+;sampled_peak_native_heap_bytes=[0-9]+' app/build/n6-device-test/singto-native-perf.log | tail -n 1 || true)
b5_perf_p50_ns=$(sed -n 's/.*;p50_ns=\([0-9][0-9]*\);p95_ns=.*/\1/p' <<< "$b5_perf_line")
b5_perf_p95_ns=$(sed -n 's/.*;p95_ns=\([0-9][0-9]*\);throughput_fps=.*/\1/p' <<< "$b5_perf_line")
b5_perf_throughput_fps=$(sed -n 's/.*;throughput_fps=\([0-9.]*\);cpu_total_ms=.*/\1/p' <<< "$b5_perf_line")
b5_java_heap_before_bytes=$(sed -n 's/.*;java_heap_before_bytes=\([0-9][0-9]*\);sampled_peak_java_heap_bytes=.*/\1/p' <<< "$b5_perf_line")
b5_java_heap_peak_bytes=$(sed -n 's/.*;sampled_peak_java_heap_bytes=\([0-9][0-9]*\);native_heap_before_bytes=.*/\1/p' <<< "$b5_perf_line")
b5_native_heap_before_bytes=$(sed -n 's/.*;native_heap_before_bytes=\([0-9][0-9]*\);sampled_peak_native_heap_bytes=.*/\1/p' <<< "$b5_perf_line")
b5_native_heap_peak_bytes=$(sed -n 's/.*;sampled_peak_native_heap_bytes=\([0-9][0-9]*\).*/\1/p' <<< "$b5_perf_line")

max_frame_line=$(grep -E 'size=4096x2048;path=native-max-frame;bytes=33554432;elapsed_ns=[0-9]+;cpu_ms=[0-9]+;java_heap_before_bytes=[0-9]+;sampled_peak_java_heap_bytes=[0-9]+;native_heap_before_bytes=[0-9]+;sampled_peak_native_heap_bytes=[0-9]+' app/build/n6-device-test/singto-native-perf.log | tail -n 1 || true)
max_frame_elapsed_ns=$(sed -n 's/.*;elapsed_ns=\([0-9][0-9]*\);cpu_ms=.*/\1/p' <<< "$max_frame_line")
max_frame_java_heap_before_bytes=$(sed -n 's/.*;java_heap_before_bytes=\([0-9][0-9]*\);sampled_peak_java_heap_bytes=.*/\1/p' <<< "$max_frame_line")
max_frame_java_heap_peak_bytes=$(sed -n 's/.*;sampled_peak_java_heap_bytes=\([0-9][0-9]*\);native_heap_before_bytes=.*/\1/p' <<< "$max_frame_line")
max_frame_native_heap_before_bytes=$(sed -n 's/.*;native_heap_before_bytes=\([0-9][0-9]*\);sampled_peak_native_heap_bytes=.*/\1/p' <<< "$max_frame_line")
max_frame_native_heap_peak_bytes=$(sed -n 's/.*;sampled_peak_native_heap_bytes=\([0-9][0-9]*\).*/\1/p' <<< "$max_frame_line")

if [[ -z "$native_perf_line" || -z "$native_perf_p50_ns" || -z "$native_perf_p95_ns" ]]; then
  echo "Missing SINGTO native P50/P95 instrumentation metrics" >&2
  performance_gate_status=1
fi
if [[ -n "$native_perf_p95_ns" && "$native_perf_p95_ns" -gt 50000000 ]]; then
  echo "SINGTO native geometry P95 exceeded the 50 ms smoke budget" >&2
  performance_gate_status=1
fi

if [[ -z "$pfd_perf_line" || -z "$pfd_perf_p50_ns" || -z "$pfd_perf_p95_ns" || -z "$pfd_perf_throughput_fps" ]]; then
  echo "Missing SINGTO Messenger/PFD P50/P95 instrumentation metrics" >&2
  performance_gate_status=1
fi
if [[ -n "$pfd_perf_p95_ns" && "$pfd_perf_p95_ns" -gt 175000000 ]]; then
  echo "SINGTO 512x512 Messenger/PFD P95 exceeded the 175 ms first-frame budget" >&2
  performance_gate_status=1
fi

if [[ -z "$b5_perf_line" || -z "$b5_perf_p50_ns" || -z "$b5_perf_p95_ns" || -z "$b5_perf_throughput_fps" || -z "$b5_java_heap_before_bytes" || -z "$b5_java_heap_peak_bytes" || -z "$b5_native_heap_before_bytes" || -z "$b5_native_heap_peak_bytes" ]]; then
  echo "Missing B5 1080p text-rendering performance or heap metrics" >&2
  performance_gate_status=1
fi
if [[ -n "$b5_perf_p95_ns" && "$b5_perf_p95_ns" -gt 100000000 ]]; then
  echo "B5 1080p text-rendering P95 exceeded the 100 ms first-paint budget" >&2
  performance_gate_status=1
fi
b5_java_heap_delta_bytes=$(( ${b5_java_heap_peak_bytes:-0} - ${b5_java_heap_before_bytes:-0} ))
b5_native_heap_delta_bytes=$(( ${b5_native_heap_peak_bytes:-0} - ${b5_native_heap_before_bytes:-0} ))
if [[ "$b5_java_heap_delta_bytes" -gt 33554432 || "$b5_native_heap_delta_bytes" -gt 16777216 ]]; then
  echo "B5 1080p text-rendering heap delta exceeded the 32 MiB Java / 16 MiB native budget" >&2
  performance_gate_status=1
fi

if [[ -z "$max_frame_line" || -z "$max_frame_elapsed_ns" || -z "$max_frame_java_heap_before_bytes" || -z "$max_frame_java_heap_peak_bytes" || -z "$max_frame_native_heap_before_bytes" || -z "$max_frame_native_heap_peak_bytes" ]]; then
  echo "Missing SINGTO 32 MiB frame latency or heap metrics" >&2
  performance_gate_status=1
fi
if [[ -n "$max_frame_elapsed_ns" && "$max_frame_elapsed_ns" -gt 150000000 ]]; then
  echo "SINGTO 32 MiB frame exceeded the 150 ms processing budget" >&2
  performance_gate_status=1
fi
max_frame_java_heap_delta_bytes=$(( ${max_frame_java_heap_peak_bytes:-0} - ${max_frame_java_heap_before_bytes:-0} ))
max_frame_native_heap_delta_bytes=$(( ${max_frame_native_heap_peak_bytes:-0} - ${max_frame_native_heap_before_bytes:-0} ))
if [[ "$max_frame_java_heap_delta_bytes" -gt 41943040 || "$max_frame_native_heap_delta_bytes" -gt 16777216 ]]; then
  echo "SINGTO 32 MiB frame heap delta exceeded the 40 MiB Java / 16 MiB native budget" >&2
  performance_gate_status=1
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

printf 'baseline_instrumentation_exit=%s\nperformance_instrumentation_exit=%s\ndiagnostic_instrumentation_exit=%s\nperformance_gate_exit=%s\nbaseline_resize_30_cycles_exit=%s\nbaseline_client_sends=%s\nbaseline_pfd_reads=%s\nbaseline_frame_busy=%s\nbaseline_render_releases=%s\ndelay_experiment_30_runs_exit=%s\ndelay_frame_busy=%s\ndelay_render_releases=%s\n' \
  "$baseline_instrumentation_status" "$performance_instrumentation_status" "$diagnostic_instrumentation_status" "$performance_gate_status" "$baseline_resize_status" "$baseline_client_sends" \
  "$baseline_frame_reads" "$baseline_frame_busy" "$baseline_releases" \
  "$delay_experiment_status" "$delay_frame_busy" "$delay_releases" \
  > app/build/n6-device-test/rain-ipc-diag-status.txt
printf 'native_perf_p50_ns=%s\nnative_perf_p95_ns=%s\nnative_perf_budget_p95_ns=50000000\npfd_perf_p50_ns=%s\npfd_perf_p95_ns=%s\npfd_perf_budget_p95_ns=175000000\npfd_perf_throughput_fps=%s\nb5_perf_p50_ns=%s\nb5_perf_p95_ns=%s\nb5_perf_budget_p95_ns=100000000\nb5_perf_throughput_fps=%s\nb5_java_heap_delta_bytes=%s\nb5_java_heap_budget_bytes=33554432\nb5_native_heap_delta_bytes=%s\nb5_native_heap_budget_bytes=16777216\nmax_frame_elapsed_ns=%s\nmax_frame_budget_ns=150000000\nmax_frame_java_heap_delta_bytes=%s\nmax_frame_java_heap_budget_bytes=41943040\nmax_frame_native_heap_delta_bytes=%s\nmax_frame_native_heap_budget_bytes=16777216\n' \
  "$native_perf_p50_ns" "$native_perf_p95_ns" \
  "$pfd_perf_p50_ns" "$pfd_perf_p95_ns" "$pfd_perf_throughput_fps" \
  "$b5_perf_p50_ns" "$b5_perf_p95_ns" "$b5_perf_throughput_fps" \
  "$b5_java_heap_delta_bytes" "$b5_native_heap_delta_bytes" \
  "$max_frame_elapsed_ns" "$max_frame_java_heap_delta_bytes" "$max_frame_native_heap_delta_bytes" \
  > app/build/n6-device-test/singto-native-perf-status.txt

if [[ "$baseline_instrumentation_status" -ne 0 || "$performance_gate_status" -ne 0 || "$baseline_resize_status" -ne 0 || "$delay_experiment_status" -ne 0 ]]; then
  exit 1
fi