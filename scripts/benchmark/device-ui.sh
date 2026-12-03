#!/usr/bin/env bash
#
# device-ui.sh — run the on-device ui benchmark and report what it measured.
#
# The ui axis: frame timing for each core surface (Home, the text and image List Items lists, the
# 50-image grid, Content detail), measured with a macrobenchmark (per-scenario compilation reset).
# Each scenario starts through the app's deep link, so navigation is not part of the measurement.
# The flow (devices, results, exit codes, options) is SAGE's shared device script:
# sage/testing/perfbench/scripts/device-common.sh. This wrapper only names what is the sample's.
#
# Runs on every attached device.
#
# Usage:
#   scripts/benchmark/device-ui.sh [--scenario <id>] [--iterations <n>]
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
AXIS="ui"
TEST_CLASS="net.sigmabeta.sage.sample.benchmark.UiScrollBenchmark"
BENCHMARK_TASK=":benchmark:connectedBenchmarkAndroidTest"
ADDITIONAL_OUT="benchmark/build/outputs/connected_android_test_additional_output"
source "$ROOT/sage/testing/perfbench/scripts/device-common.sh"
benchmark_device_main "$@"
