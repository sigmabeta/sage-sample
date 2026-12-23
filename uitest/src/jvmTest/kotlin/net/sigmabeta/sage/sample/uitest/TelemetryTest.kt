package net.sigmabeta.sage.sample.uitest

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.engine.mock.toByteArray
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import net.sigmabeta.sage.components.CtaListModel
import net.sigmabeta.sage.components.SingleTextListModel
import net.sigmabeta.sage.sample.models.DEFAULT_CONTENT_ID
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.nav.SampleRoute
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.uitest.harness.createTestSampleAppGraph
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.ui.SageSettingsStringId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * What the real shell and features send to a collector. Each spec uses the app first and starts the reporter
 * last: its first request then carries everything recorded so far.
 */
class TelemetryTest {
    private val received = Channel<String>(Channel.UNLIMITED)

    private val graph = createTestSampleAppGraph(
        endpoint = TelemetryEndpoint("https://collector.example.com/v1/logs", "test-token"),
        httpClient = {
            HttpClient(
                MockEngine { request ->
                    received.send(request.body.toByteArray().decodeToString())
                    respondOk()
                },
            )
        },
    )

    @Test
    fun sendsEachScreenOnceAndNothingAboutItsContent() = runSampleUiTest(graph) {
        stay()
        openTab(SampleDestination.BROWSE)
        stay()
        // Selecting the open tab again shows no other screen.
        openTab(SampleDestination.BROWSE)
        stay()
        clickItem<SingleTextListModel>(text(SampleStringId.BROWSE_OPEN_CONTENT_DETAIL))
        waitForContent(SampleStringId.CONTENT_DETAIL_FAVORITE_ADD)
        clickItem<CtaListModel>(text(SampleStringId.CONTENT_DETAIL_FAVORITE_ADD))
        waitForContent(SampleStringId.CONTENT_DETAIL_FAVORITE_REMOVE)
        stay()
        navigateBack()
        stay()
        openTab(SampleDestination.SEARCH)
        typeSearch(QUERY)
        waitForContent(SampleStringId.SEARCH_SECTION_LIST)
        stay()

        val body = requireNotNull(bodyOfFirstRequest())
        assertEquals(listOf("Home", "Browse", "ContentDetail", "Browse", "Search"), screenViews(body))
        assertEquals(1, body.countOf(""""eventName":"search_performed""""), body)
        assertEquals(1, body.countOf(""""favorite_toggled""""), body)
        listOf(QUERY, DEFAULT_CONTENT_ID.value, """"demo"""", "user-1").forEach { private ->
            assertFalse(private in body, "$private is in $body")
        }
    }

    @Test
    fun sendsAChangedSetting() = runSampleUiTest(graph) {
        openSettings()
        click(text(SageSettingsStringId.LABEL_THEME))
        click(text(SageSettingsStringId.THEME_DARK))
        stay()

        val body = requireNotNull(bodyOfFirstRequest())
        assertEquals(listOf("Settings"), screenViews(body), "Home was only passed through")
        assertEquals(1, body.countOf(""""theme=dark""""), body)
    }

    @Test
    fun aDeepLinkSendsOnlyTheScreenItOpens() = runSampleUiTest(
        graph = graph,
        deepLink = SampleRoute(SampleDestination.BROWSE, SampleDestination.LIST_ITEMS),
    ) {
        stay()

        assertEquals(listOf("ListItems"), screenViews(requireNotNull(bodyOfFirstRequest())))
    }

    @Test
    fun loginIsAScreenToo() {
        runBlocking { graph.identityRepository.signOut() }
        runSampleUiTest(graph) {
            stay()
            runBlocking { graph.identityRepository.signIn("private-name", "private-password") }
            waitForContent(SampleStringId.HOME_TITLE)
            stay()

            val body = requireNotNull(bodyOfFirstRequest())
            assertEquals(listOf("Login", "Home"), screenViews(body))
            assertFalse("private-" in body, body)
        }
    }

    @Test
    fun sendsNothingWithTelemetryOff() {
        graph.telemetryConsent.setEnabled(false)
        runSampleUiTest(graph) {
            stay()
            openTab(SampleDestination.BROWSE)
            stay()

            assertNull(bodyOfFirstRequest(timeoutSeconds = 2))
        }
    }

    private fun String.countOf(text: String): Int = split(text).size - 1

    private fun bodyOfFirstRequest(timeoutSeconds: Int = 30): String? = runBlocking {
        withTimeout(30.seconds) { graph.telemetryConsent.enabled.first() }
        graph.telemetryReporter.start()
        withTimeoutOrNull(timeoutSeconds.seconds) { received.receive() }
    }

    /** The screens of the body's `screen_view` Events, in order. */
    private fun screenViews(body: String): List<String> = SCREEN_VIEW.findAll(body).map { it.groupValues[1] }.toList()

    private companion object {
        const val QUERY = "lorem"

        /** An `attributes` list has the Event's name and then its screen. */
        val SCREEN_VIEW = Regex(
            """"stringValue":"screen_view"\}\},\{"key":"screen","value":\{"stringValue":"(\w+)"""",
        )
    }
}
