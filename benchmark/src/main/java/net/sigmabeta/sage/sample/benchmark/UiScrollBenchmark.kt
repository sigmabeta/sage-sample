package net.sigmabeta.sage.sample.benchmark

import androidx.test.ext.junit.runners.AndroidJUnit4
import net.sigmabeta.sage.perfbench.device.DeviceBench
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Scrolls each core sample surface — Home, the text and image List Items lists, the 50-image grid,
 * and Content detail — and records frame timing plus the trace-section sums behind the app's
 * `TraceSection`s (none for the text-only list). Every scenario is written into one perfbench
 * `results-ui.json` (device fingerprint + `ui` axis) in the run's additional test output directory,
 * so no scenario overwrites another.
 *
 * Each scenario starts on its screen through the app's deep link (`sagesample://browse/list-items`),
 * so the navigation UI is never part of the measured surface. The recipes live in [SampleSuite]; the
 * driver is SAGE's `DeviceBench`.
 *
 * Run via:
 *
 *   ./gradlew :benchmark:connectedBenchmarkAndroidTest
 *
 * One scenario: `-Pandroid.testInstrumentationRunnerArguments.scenario=ui.grid_of_images_scroll`
 * (or `scripts/benchmark/device-ui.sh --scenario <id>`).
 *
 * The captured Perfetto trace per iteration lands under
 *   benchmark/build/outputs/connected_android_test_additional_output/.../
 * and can be opened directly in https://ui.perfetto.dev.
 */
@RunWith(AndroidJUnit4::class)
class UiScrollBenchmark {
    private val bench = DeviceBench(SampleSuite.app, this::class.java, SampleSuite.allIds)

    @Test
    fun scrollScenarios() = bench.ui(SampleSuite.uiScenarios)
}
