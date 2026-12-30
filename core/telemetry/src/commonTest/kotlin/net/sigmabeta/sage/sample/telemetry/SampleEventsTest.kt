@file:OptIn(ExperimentalCoroutinesApi::class)

package net.sigmabeta.sage.sample.telemetry

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.engine.mock.toByteArray
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.logging.BluntHatchet
import net.sigmabeta.sage.telemetry.InstallIdStore
import net.sigmabeta.sage.telemetry.TelemetryDetail
import net.sigmabeta.sage.telemetry.TelemetryDevice
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.telemetry.TelemetryPlatform
import net.sigmabeta.sage.telemetry.TelemetryReporter
import net.sigmabeta.sage.telemetry.TelemetrySession
import net.sigmabeta.sage.testing.FakeStorage
import net.sigmabeta.sage.testing.FakeTelemetryConsent
import net.sigmabeta.sage.testing.single
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/** What the sample's Events look like in the request a collector receives, on every platform. */
class SampleEventsTest {
    private val bodies = mutableListOf<String>()
    private var clientsMade = 0

    @Test
    fun aReportingBuildSendsTheSamplesNameScreensAndActions() = runTest {
        val reporter = reporter(endpointUrl = "https://collector.example.com/v1/logs")
        SampleTelemetryScreen.ContentDetail.let(reporter.telemetry::recordScreenView)
        reporter.telemetry.recordSearch(resultCount = 7, destination = SampleTelemetryScreen.Search)
        reporter.telemetry.recordAction(SampleAction.FAVORITE_TOGGLED, TelemetryDetail.of(true))
        reporter.telemetry.recordAction(
            SampleAction.SETTING_CHANGED,
            TelemetryDetail.of(SampleSetting.HOME_SHOWS_SAME_CONTENT, false),
        )

        reporter.start()
        advanceTimeBy(5.minutes)

        val sent = bodies.joinToString("\n")
        listOf(
            "\"sage-sample\"",
            "app_open",
            "screen_view",
            "\"ContentDetail\"",
            "search_performed",
            "\"Search\"",
            "favorite_toggled",
            "\"on\"",
            "setting_changed",
            "\"home_shows_same_content=off\"",
        ).forEach { assertContains(sent, it) }
    }

    @Test
    fun aBuildWithoutAnEndpointMakesNoClient() = runTest {
        val reporter = reporter(endpointUrl = "")
        reporter.start()
        reporter.telemetry.recordScreenView(SampleTelemetryScreen.Home)
        advanceTimeBy(5.minutes)

        assertEquals(0, clientsMade)
        assertEquals(emptyList(), bodies)
    }

    @Test
    fun nothingIsSentWithConsentOff() = runTest {
        val reporter = reporter(
            endpointUrl = "https://collector.example.com/v1/logs",
            consent = FakeTelemetryConsent(initial = false),
        )
        reporter.start()
        reporter.telemetry.recordScreenView(SampleTelemetryScreen.Home)
        advanceTimeBy(5.minutes)

        assertEquals(emptyList(), bodies)
    }

    private fun TestScope.reporter(
        endpointUrl: String,
        consent: FakeTelemetryConsent = FakeTelemetryConsent(),
    ): TelemetryReporter = SampleTelemetryBindings.provideTelemetryReporter(
        platform = SampleTelemetryPlatform(
            endpoint = TelemetryEndpoint(endpointUrl, "test-token"),
            device = TelemetryDevice(TelemetryPlatform.DESKTOP, osVersion = "", modelIdentifier = "", abi = ""),
            httpClient = {
                clientsMade++
                HttpClient(MockEngine) {
                    engine {
                        // Requests run on the test's virtual time too.
                        dispatcher = StandardTestDispatcher(testScheduler)
                        addHandler { request ->
                            bodies += request.body.toByteArray().decodeToString()
                            respondOk()
                        }
                    }
                }
            },
            fileSystem = FakeFileSystem(),
            queuePath = "/telemetry/queue.jsonl".toPath(),
        ),
        session = TelemetrySession(),
        installIdStore = InstallIdStore(FakeStorage()),
        consent = consent,
        appInfo = AppInfo(
            isDebug = false,
            versionName = "1.2.3",
            versionCode = 1,
            buildTimeMs = null,
            buildBranch = "main",
        ),
        scope = backgroundScope,
        dispatchers = SageDispatchers.single(StandardTestDispatcher(testScheduler)),
        hatchet = BluntHatchet(),
    )
}
