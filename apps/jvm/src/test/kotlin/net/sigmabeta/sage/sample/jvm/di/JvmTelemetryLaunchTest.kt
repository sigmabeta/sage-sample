package net.sigmabeta.sage.sample.jvm.di

import dev.zacsweers.metro.createGraphFactory
import net.sigmabeta.sage.sample.jvm.withSettingsFile
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen
import net.sigmabeta.sage.sample.telemetry.fake.bodiesOfOneLaunch
import net.sigmabeta.sage.sample.telemetry.fake.bodiesOfTwoLaunches
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.testing.TestCollector
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** What the desktop graph, started as `main` starts it, sends to a collector. */
class JvmTelemetryLaunchTest {
    private val directory = Files.createTempDirectory("sage-sample-telemetry").toFile()
    private val collector = TestCollector()

    @After
    fun tearDown() = collector.close()

    @Test
    fun `a build with an endpoint sends app_open, a screen_view and an error`() = inDirectory {
        val sent = collector.bodiesOfTwoLaunches(
            first = graph(collector.endpoint),
            next = { graph(collector.endpoint) },
            queue = File(directory, "telemetry/queue.jsonl"),
            expected = listOf("screen_view", "\"Browse\"", "\"error\""),
        ) {
            telemetryReporter.telemetry.recordScreenView(SampleTelemetryScreen.Browse)
            hatchet.e("$PRIVATE_TEXT is never sent")
        }

        assertFalse(sent, PRIVATE_TEXT in sent)
    }

    @Test
    fun `a build without an endpoint sends nothing and keeps no queue`() = inDirectory {
        val sent = collector.bodiesOfOneLaunch(graph(TelemetryEndpoint(url = "", token = ""))) { recordSomething() }

        assertEquals(emptyList<String>(), sent)
        assertFalse(File(directory, "telemetry").exists())
    }

    @Test
    fun `nothing is sent once the user has turned Telemetry off`() = inDirectory {
        File(directory, "settings.properties").writeText("string.setting.telemetry.enabled=false\n")

        val sent = collector.bodiesOfOneLaunch(graph(collector.endpoint)) { recordSomething() }

        assertEquals(emptyList<String>(), sent)
    }

    private fun JvmSampleAppGraph.recordSomething() {
        telemetryReporter.telemetry.recordScreenView(SampleTelemetryScreen.Browse)
        hatchet.e(PRIVATE_TEXT)
    }

    private fun graph(endpoint: TelemetryEndpoint) = createGraphFactory<JvmSampleAppGraph.Factory>().create(endpoint)

    private fun inDirectory(block: () -> Unit) = withSettingsFile(File(directory, "settings.properties"), block)

    private companion object {
        const val PRIVATE_TEXT = "Private text"
    }
}
