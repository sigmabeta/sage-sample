package net.sigmabeta.sage.sample.benchmark

import androidx.test.ext.junit.runners.AndroidJUnit4
import net.sigmabeta.sage.perfbench.device.DeviceBench
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures app startup — cold and warm — up to Home's first content, and writes a perfbench
 * `results-startup.json` (device fingerprint + `startup` axis) to the run's additional test output
 * directory.
 *
 * "First content" is the first content-bearing image on Home. In the `benchmark` build type the app
 * calls `Activity.reportFullyDrawn()` the first time a `CrossfadeImage` composes, which the
 * macrobenchmark's `StartupTimingMetric` records as `timeToFullDisplayMs`. That time-to-full-display
 * is what this benchmark reports as time-to-first-content. Navigating elsewhere would measure
 * startup *plus* navigation, not startup. The recipes live in [SampleSuite]; the driver is SAGE's
 * `DeviceBench`.
 *
 * Run via:
 *
 *   ./gradlew :benchmark:connectedBenchmarkAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    private val bench = DeviceBench(SampleSuite.app, this::class.java, SampleSuite.allIds)

    @Test
    fun coldAndWarmStartup() = bench.startup(SampleSuite.startupScenarios)
}
