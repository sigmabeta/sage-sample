package net.sigmabeta.sage.sample.di

import android.app.Application
import android.content.Context
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.crash.StoredCrashes
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen
import net.sigmabeta.sage.sample.telemetry.fake.CRASH_EVENT
import net.sigmabeta.sage.sample.telemetry.fake.CRASH_EXCEPTION_CLASS
import net.sigmabeta.sage.sample.telemetry.fake.CRASH_PRIVATE_TEXT
import net.sigmabeta.sage.sample.telemetry.fake.MARKER_TIMEOUT_MS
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
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** What the Android graph, started as `SampleApplication` starts it, sends to a collector. */
class AndroidTelemetryLaunchTest {
    private val directory = Files.createTempDirectory("sage-sample-telemetry").toFile()
    private val filesDir = File(directory, "files").apply { mkdir() }
    private val noBackupFilesDir = File(directory, "no_backup").apply { mkdir() }
    private val application = FakeApplication(filesDir, noBackupFilesDir)
    private val collector = TestCollector()

    @After
    fun tearDown() = collector.close()

    /** The settings store is one per process, so an earlier test's crash marker would still be there. */
    @Before
    fun resetCrashMarker() {
        val graph = createGraphFactory<SampleAppGraph.Factory>().create(application, APP_INFO, BLANK)
        runBlocking {
            val storage = SampleBindings.provideStorage(application, graph.appScope, graph.dispatchers)
            storage.saveString(StoredCrashes.MARKER_KEY, "")
            withTimeout(MARKER_TIMEOUT_MS) {
                storage.savedStringFlow(StoredCrashes.MARKER_KEY).first { it == "" }
            }
        }
        graph.appScope.cancel()
    }

    @Test
    fun `a build with an endpoint sends app_open, a screen_view and an error`() {
        val sent = collector.bodiesOfTwoLaunches(
            first = graph(collector.endpoint, consent = true),
            next = { graph(collector.endpoint, consent = true) },
            queue = File(noBackupFilesDir, "telemetry/queue.jsonl"),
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
        assertFalse(File(noBackupFilesDir, "telemetry").exists())
    }

    @Test
    fun `unsent Events and crash files are kept out of backups`() {
        val queue = AndroidTelemetryBindings.provideTelemetryPlatform(application, collector.endpoint).queuePath
        val crashes = AndroidTelemetryBindings.provideCrashDirectory(application).file

        assertEquals(File(noBackupFilesDir, "telemetry/queue.jsonl"), queue.toFile())
        assertEquals(File(noBackupFilesDir, "crashes"), crashes)
    }

    @Test
    fun `nothing is sent once the user has turned Telemetry off`() {
        val sent = collector.bodiesOfOneLaunch(graph(collector.endpoint, consent = false)) { recordSomething() }

        assertEquals(emptyList<String>(), sent)
    }

    @Test
    fun `a crash in one launch is sent once by the next`() {
        withSilentCrashHandler {
            val beforeCrash = collector.bodies.size
            graph(collector.endpoint, consent = true).launched {
                val marker = awaitCrashMarker()
                collector.awaitNewDelivered(beforeCrash, "app_open", queue())
                awaitAfter(marker)
                simulateCrash()
                assertTrue("the crash file keeps the full message", CRASH_PRIVATE_TEXT in crashReport().readText())
            }
            assertFalse("the crashing launch sends no crash", CRASH_EVENT in collector.sent())

            graph(unreachableEndpoint(), consent = true).launched {
                queue().awaitContains(CRASH_EVENT)
            }

            val beforeDelivery = collector.bodies.size
            graph(collector.endpoint, consent = true).launched {
                collector.awaitNewDelivered(beforeDelivery, CRASH_EVENT, queue())
            }
            val delivered = collector.sent()
            assertEquals("exactly one crash Event", 1, crashEvents(delivered))
            assertTrue("the crash names its exception type", CRASH_EXCEPTION_CLASS in delivered)
            assertFalse(CRASH_PRIVATE_TEXT in delivered)

            val beforeLater = collector.bodies.size
            graph(collector.endpoint, consent = true).launched {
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
    fun `a crash is not sent once the user has turned Telemetry off`() {
        withSilentCrashHandler {
            val beforeCrash = collector.bodies.size
            graph(collector.endpoint, consent = true).launched {
                val marker = awaitCrashMarker()
                collector.awaitNewDelivered(beforeCrash, "app_open", queue())
                awaitAfter(marker)
                simulateCrash()
                assertTrue(crashReport().isFile)
            }

            val beforeSecond = collector.bodies.size
            graph(collector.endpoint, consent = false).launched {
                Thread.sleep(SILENCE_MS)
            }
            assertEquals(0, crashEvents(collector.bodies.drop(beforeSecond).joinToString("\n")))
            assertFalse(CRASH_EVENT in queue().textOrEmpty())
            assertTrue("the crash file is untouched", crashReport().isFile)
        }
    }

    @Test
    fun `a crash is not sent by a build without an endpoint`() {
        val blank = TelemetryEndpoint(url = "", token = "")
        withSilentCrashHandler {
            graph(blank, consent = true).launched {
                simulateCrash()
                assertTrue(crashReport().isFile)
            }

            graph(blank, consent = true).launched {
                Thread.sleep(SILENCE_MS)
            }
            assertEquals(emptyList<String>(), collector.bodies)
            assertFalse(File(noBackupFilesDir, "telemetry").exists())
        }
    }

    private fun SampleAppGraph.recordSomething() {
        telemetryReporter.telemetry.recordScreenView(SampleTelemetryScreen.Browse)
        hatchet.e(PRIVATE_TEXT)
    }

    /** The settings store is one per process, so each test sets the [consent] it needs. */
    private fun graph(endpoint: TelemetryEndpoint, consent: Boolean) = createGraphFactory<SampleAppGraph.Factory>()
        .create(application, APP_INFO, endpoint)
        .apply { telemetryConsent.setEnabled(consent) }

    private fun queue() = File(noBackupFilesDir, "telemetry/queue.jsonl")

    private fun crashReport(): File = File(noBackupFilesDir, "crashes").listFiles().orEmpty()
        .single { it.isFile && it.name.endsWith(".json") }

    private fun SampleAppGraph.awaitCrashMarker(): Long {
        val storage = SampleBindings.provideStorage(application, appScope, dispatchers)
        return runBlocking {
            withTimeout(MARKER_TIMEOUT_MS) {
                val value = storage.savedStringFlow(StoredCrashes.MARKER_KEY).first { it?.toLongOrNull() != null }
                checkNotNull(value).toLong()
            }
        }
    }

    private class FakeApplication(private val files: File, private val noBackupFiles: File) : Application() {
        override fun getApplicationContext(): Context = this

        override fun getPackageName(): String = "net.sigmabeta.sage.sample"

        override fun getFilesDir(): File = files

        override fun getNoBackupFilesDir(): File = noBackupFiles
    }

    private companion object {
        const val PRIVATE_TEXT = "Private text"
        val BLANK = TelemetryEndpoint(url = "", token = "")
        val APP_INFO = AppInfo(
            isDebug = false,
            versionName = "1.2.3",
            versionCode = 1,
            buildTimeMs = null,
            buildBranch = "test",
        )
    }
}
