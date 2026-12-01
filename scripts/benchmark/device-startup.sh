#!/usr/bin/env bash
#
# device-startup.sh — run the on-device startup benchmark and gate on a regression.
#
# The startup axis: cold and warm launch time to first content, measured with a macrobenchmark.
# The flow (devices, baselines, exit codes, options) is SAGE's shared device script:
# sage/testing/perfbench/scripts/device-common.sh. This wrapper only names what is the sample's.
#
# Runs on every attached device.
#
# Usage:
#   scripts/benchmark/device-startup.sh [--record [--record-runs <n>]] [--threshold <ratio>] [--scenario <id>]
#                                  [--iterations <n>]
#
# Environment:
#   SAGE_SAMPLE_PERF_BASELINE   baseline root (default build/perfbench-baseline/device)
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
AXIS="startup"
TEST_CLASS="net.sigmabeta.sage.sample.benchmark.StartupBenchmark"
BENCHMARK_TASK=":benchmark:connectedBenchmarkAndroidTest"
ADDITIONAL_OUT="benchmark/build/outputs/connected_android_test_additional_output"
BASELINE_ENV_VAR="SAGE_SAMPLE_PERF_BASELINE"
source "$ROOT/sage/testing/perfbench/scripts/device-common.sh"
benchmark_device_main "$@"
