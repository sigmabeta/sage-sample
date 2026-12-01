#!/usr/bin/env bash
#
# device-ui.sh — run the on-device ui benchmark and gate on a regression.
#
# The ui axis: frame timing for each core surface (Home, the text and image List Items lists, the
# 50-image grid, Content detail), measured with a macrobenchmark (per-scenario compilation reset).
# Each scenario starts through the app's deep link, so navigation is not part of the measurement.
# The flow (devices, baselines, exit codes, options) is SAGE's shared device script:
# sage/testing/perfbench/scripts/device-common.sh. This wrapper only names what is the sample's.
#
# Runs on every attached device.
#
# Usage:
#   scripts/benchmark/device-ui.sh [--record [--record-runs <n>]] [--threshold <ratio>] [--scenario <id>]
#                                  [--iterations <n>]
#
# Environment:
#   SAGE_SAMPLE_PERF_BASELINE   baseline root (default build/perfbench-baseline/device)
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
AXIS="ui"
TEST_CLASS="net.sigmabeta.sage.sample.benchmark.UiScrollBenchmark"
BENCHMARK_TASK=":benchmark:connectedBenchmarkAndroidTest"
ADDITIONAL_OUT="benchmark/build/outputs/connected_android_test_additional_output"
BASELINE_ENV_VAR="SAGE_SAMPLE_PERF_BASELINE"
source "$ROOT/sage/testing/perfbench/scripts/device-common.sh"
benchmark_device_main "$@"
