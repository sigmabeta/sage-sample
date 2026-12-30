package net.sigmabeta.sage.sample.jvm.di

import dev.zacsweers.metro.createGraphFactory
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.crash.StoredCrashes
import net.sigmabeta.sage.sample.jvm.withSettingsFile
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen
import net.sigmabeta.sage.sample.telemetry.fake.CRASH_EVENT
import net.sigmabeta.sage.sample.telemetry.fake.CRASH_EXCEPTION_CLASS
import net.sigmabeta.sage.sample.telemetry.fake.CRASH_PRIVATE_TEXT
import net.sigmabeta.sage.sample.telemetry.fake.MARKER_TIMEOUT_MS
import net.sigmabeta.sage.sample.telemetry.fake.POLL_MS
import net.sigmabeta.sage.sample.telemetry.fake.SILENCE_MS
import net.sigmabeta.sage.sample.telemetry.fake.awaitAfter
import net.sigmabeta.sage.sample.telemetry.fake.awaitContains
import net.sigmabeta.sage.sample.telemetry.fake.awaitNewDelivered
import net.sigmabeta.sage.sample.telemetry.fake.bodiesOfOneLaunch
import net.sigmabeta.sage.sample.telemetry.fake.bodiesOfTwoLaunches
import net.sigmabeta.sage.sample.telemetry.fake.crashEvents
import net.sigmabeta.sage.sample.telemetry.fake.launched
import net.sigmabeta.sage.sample.telemetry.fake.sent
import net.sigmabeta.sage.sample.telemetry.fake.simulateCrash
import net.sigmabeta.sage.sample.telemetry.fake.textOrEmpty
import net.sigmabeta.sage.sample.telemetry.fake.unreachableEndpoint
import net.sigmabeta.sage.sample.telemetry.fake.withSilentCrashHandler
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.testing.TestCollector
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.Properties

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

    @Test
    fun `a crash in one launch is sent once by the next`() = inDirectory {
        withSilentCrashHandler {
            val beforeCrash = collector.bodies.size
            graph(collector.endpoint).launched {
                val marker = awaitCrashMarker()
                collector.awaitNewDelivered(beforeCrash, "app_open", queue())
                awaitAfter(marker)
                simulateCrash()
                assertTrue("the crash file keeps the full message", CRASH_PRIVATE_TEXT in crashReport().readText())
            }
            assertFalse("the crashing launch sends no crash", CRASH_EVENT in collector.sent())

            graph(unreachableEndpoint()).launched {
                queue().awaitContains(CRASH_EVENT)
            }

            val beforeDelivery = collector.bodies.size
            graph(collector.endpoint).launched {
                collector.awaitNewDelivered(beforeDelivery, CRASH_EVENT, queue())
            }
            val delivered = collector.sent()
            assertEquals("exactly one crash Event", 1, crashEvents(delivered))
            assertTrue("the crash names its exception type", CRASH_EXCEPTION_CLASS in delivered)
            assertFalse(CRASH_PRIVATE_TEXT in delivered)

            val beforeLater = collector.bodies.size
            graph(collector.endpoint).launched {
                collector.awaitNewDelivered(beforeLater, "app_open", queue())
                // The crash drain runs separately, so give it time to record a crash it would resend.
                Thread.sleep(SILENCE_MS)
            }
            val later = collector.bodies.drop(beforeLater).joinToString("\n")
            assertFalse("the later launch sends no crash", CRASH_EVENT in later)
            assertEquals("still one crash Event in total", 1, crashEvents(collector.sent()))
            assertFalse("no crash is queued by the later launch", CRASH_EVENT in queue().textOrEmpty())
        }
    }

    @Test
    fun `a crash is not sent once the user has turned Telemetry off`() = inDirectory {
        withSilentCrashHandler {
            val beforeCrash = collector.bodies.size
            graph(collector.endpoint).launched {
                val marker = awaitCrashMarker()
                collector.awaitNewDelivered(beforeCrash, "app_open", queue())
                awaitAfter(marker)
                simulateCrash()
                assertTrue(crashReport().isFile)
            }
            setConsent(enabled = false)

            val beforeSecond = collector.bodies.size
            graph(collector.endpoint).launched {
                Thread.sleep(SILENCE_MS)
            }
            assertEquals(0, crashEvents(collector.bodies.drop(beforeSecond).joinToString("\n")))
            assertFalse(CRASH_EVENT in queue().textOrEmpty())
            assertTrue("the crash file is untouched", crashReport().isFile)
        }
    }

    @Test
    fun `a crash is not sent by a build without an endpoint`() = inDirectory {
        val blank = TelemetryEndpoint(url = "", token = "")
        withSilentCrashHandler {
            graph(blank).launched {
                simulateCrash()
                assertTrue(crashReport().isFile)
            }

            graph(blank).launched {
                Thread.sleep(SILENCE_MS)
            }
            assertEquals(emptyList<String>(), collector.bodies)
            assertFalse(queue().exists())
        }
    }

    private fun JvmSampleAppGraph.recordSomething() {
        telemetryReporter.telemetry.recordScreenView(SampleTelemetryScreen.Browse)
        hatchet.e(PRIVATE_TEXT)
    }

    private fun graph(endpoint: TelemetryEndpoint) = createGraphFactory<JvmSampleAppGraph.Factory>().create(
        appInfo = APP_INFO,
        telemetryEndpoint = endpoint,
    )

    private fun inDirectory(block: () -> Unit) = withSettingsFile(settingsFile(), block)

    private fun settingsFile() = File(directory, "settings.properties")

    private fun queue() = File(directory, "telemetry/queue.jsonl")

    private fun crashReport(): File = File(directory, "crashes").listFiles().orEmpty()
        .single { it.isFile && it.name.endsWith(".json") }

    private fun JvmSampleAppGraph.awaitCrashMarker(): Long {
        val file = settingsFile()
        val deadline = System.currentTimeMillis() + MARKER_TIMEOUT_MS
        while (true) {
            marker(file)?.let { return it }
            check(System.currentTimeMillis() < deadline) { "Crash marker was not saved in $file" }
            Thread.sleep(POLL_MS)
        }
    }

    private fun marker(file: File): Long? = try {
        val properties = Properties()
        if (file.isFile) file.inputStream().use(properties::load)
        properties.getProperty("string.${StoredCrashes.MARKER_KEY}")?.toLongOrNull()
    } catch (_: IOException) {
        null
    }

    private fun setConsent(enabled: Boolean) {
        val file = settingsFile()
        val properties = Properties()
        if (file.isFile) file.inputStream().use(properties::load)
        properties.setProperty("string.setting.telemetry.enabled", enabled.toString())
        file.outputStream().use { properties.store(it, "test") }
    }

    private companion object {
        const val PRIVATE_TEXT = "Private text"
        val APP_INFO = AppInfo(
            isDebug = false,
            versionName = "1.2.3",
            versionCode = 1,
            buildTimeMs = null,
            buildBranch = "test",
        )
    }
}
