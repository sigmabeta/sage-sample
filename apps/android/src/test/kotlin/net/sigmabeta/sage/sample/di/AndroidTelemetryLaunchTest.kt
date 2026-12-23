package net.sigmabeta.sage.sample.di

import android.app.Application
import android.content.Context
import dev.zacsweers.metro.createGraphFactory
import net.sigmabeta.sage.appinfo.AppInfo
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

/** What the Android graph, started as `SampleApplication` starts it, sends to a collector. */
class AndroidTelemetryLaunchTest {
    private val filesDir = Files.createTempDirectory("sage-sample-telemetry").toFile()
    private val collector = TestCollector()

    @After
    fun tearDown() = collector.close()

    @Test
    fun `a build with an endpoint sends app_open, a screen_view and an error`() {
        val sent = collector.bodiesOfTwoLaunches(
            first = graph(collector.endpoint, consent = true),
            next = { graph(collector.endpoint, consent = true) },
            queue = File(filesDir, "telemetry/queue.jsonl"),
            expected = listOf("screen_view", "\"Browse\"", "\"error\""),
        ) {
            telemetryReporter.telemetry.recordScreenView(SampleTelemetryScreen.Browse)
            hatchet.e("$PRIVATE_TEXT is never sent")
        }

        assertFalse(sent, PRIVATE_TEXT in sent)
    }

    @Test
    fun `a build without an endpoint sends nothing and keeps no queue`() {
        val silent = graph(TelemetryEndpoint(url = "", token = ""), consent = true)
        val sent = collector.bodiesOfOneLaunch(silent) { recordSomething() }

        assertEquals(emptyList<String>(), sent)
        assertFalse(File(filesDir, "telemetry").exists())
    }

    @Test
    fun `nothing is sent once the user has turned Telemetry off`() {
        val sent = collector.bodiesOfOneLaunch(graph(collector.endpoint, consent = false)) { recordSomething() }

        assertEquals(emptyList<String>(), sent)
    }

    private fun SampleAppGraph.recordSomething() {
        telemetryReporter.telemetry.recordScreenView(SampleTelemetryScreen.Browse)
        hatchet.e(PRIVATE_TEXT)
    }

    /** The settings store is one per process, so each test sets the [consent] it needs. */
    private fun graph(endpoint: TelemetryEndpoint, consent: Boolean) = createGraphFactory<SampleAppGraph.Factory>()
        .create(FakeApplication(filesDir), APP_INFO, endpoint)
        .apply { telemetryConsent.setEnabled(consent) }

    private class FakeApplication(private val directory: File) : Application() {
        override fun getApplicationContext(): Context = this

        override fun getFilesDir(): File = directory
    }

    private companion object {
        const val PRIVATE_TEXT = "Private text"
        val APP_INFO = AppInfo(
            isDebug = false,
            versionName = "test",
            versionCode = 1,
            buildTimeMs = null,
            buildBranch = "test",
        )
    }
}
