package net.sigmabeta.sage.sample.uitest

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.sample.nav.SampleDeepLink
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.nav.SampleRoute
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText
import net.sigmabeta.sage.sample.ui.shell.MutableSampleDeepLinkSource
import net.sigmabeta.sage.sample.ui.shell.SampleApp
import net.sigmabeta.sage.sample.ui.shell.toShellTarget
import net.sigmabeta.sage.sample.uitest.harness.TestSampleAppGraph
import net.sigmabeta.sage.sample.uitest.harness.createTestSampleAppGraph
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.testing.uitest.SageUiTest
import net.sigmabeta.sage.testing.uitest.runSageUiTest
import net.sigmabeta.sage.ui.SageStringId

/**
 * Runs [block] against the real sample shell over a fresh fake graph. The entry point every spec
 * starts from. A spec about the launch itself passes its own [graph], or the app link text the
 * user or host supplies, e.g. `"sagesample://settings"`, as [deepLink]. The link goes through the
 * same parser and shell-target adapter as the desktop and Android hosts; one the app does not
 * know fails the spec before it runs.
 */
@OptIn(ExperimentalTestApi::class)
fun runSampleUiTest(
    graph: TestSampleAppGraph = createTestSampleAppGraph(),
    deepLink: String? = null,
    block: SampleUiTest.() -> Unit,
) {
    val route = deepLink?.let { link ->
        requireNotNull(SampleDeepLink.routeFor(link)) {
            "\"$link\" is not a known app deep link (expected e.g. sagesample://settings)"
        }
    }
    runSageUiTest(create = { compose -> SampleUiTest(compose, graph, route) }, block = block)
}

/**
 * The sample's UI-test DSL: SAGE's [SageUiTest] verbs plus the few that know this app's shell.
 *
 * The content is the same [SampleApp] the apps host, under the same [ProvideSampleText], so a spec
 * sees exactly what a user does. Text is looked up through [text] rather than written out, so a
 * wording change in `:core:strings:real` does not break a spec.
 */
@OptIn(ExperimentalTestApi::class)
class SampleUiTest internal constructor(
    compose: ComposeUiTest,
    private val graph: TestSampleAppGraph,
    deepLink: SampleRoute?,
) : SageUiTest(compose) {
    private val deepLinks = MutableSampleDeepLinkSource(deepLink?.toShellTarget())

    override val hatchet: Hatchet get() = graph.hatchet
    override val viewModelFactory: MetroViewModelFactory get() = graph.metroViewModelFactory

    /** The shared settings managers, for specs that check the theme or developer switches. */
    val generalSettingsManager: GeneralSettingsManager get() = graph.generalSettingsManager

    @Composable
    override fun Content() {
        ProvideSampleText(
            stringProvider = graph.stringProvider,
            overlayProvider = graph.listItemOverlayProvider,
        ) {
            SampleApp(
                identityRepository = graph.identityRepository,
                screenViews = graph.screenViewRecorder,
                settingsManager = graph.settingsManager,
                generalSettingsManager = graph.generalSettingsManager,
                // The harness's resumed owner stands in for the window's or activity's foreground.
                screenLifecycleOwner = lifecycleOwner,
                deepLinkSource = deepLinks,
            )
        }
    }

    /** The text [id] shows, from the same table the apps use. */
    fun text(id: SageStringId): String = graph.stringProvider.getString(id)

    // Acting

    /**
     * Selects the top-level tab for [destination] in the navigation bar or rail. The tab is matched
     * by its role, because a tab root's title reads the same as its label.
     */
    fun openTab(destination: SampleDestination) {
        require(destination.isTopLevel) { "$destination is not a tab" }
        pauseForObservation()
        compose.onNode(hasText(text(destination.label)) and isTab).performClick()
        compose.waitForIdle()
    }

    /** Opens Settings from the top bar's menu button, as a user does from a tab root. */
    fun openSettings() = clickDescribed(text(SampleStringId.NAV_OPEN_SETTINGS_DESCRIPTION))

    /** Presses the top bar's back arrow. */
    fun navigateBack() = clickDescribed(text(SampleStringId.NAV_BACK_DESCRIPTION))

    /** Types [query] into the search field. */
    fun typeSearch(query: String) {
        pauseForObservation()
        compose.onNode(hasSetTextAction()).performTextInput(query)
        compose.waitForIdle()
    }

    /** Stays on the current screen for long enough that it counts as shown. */
    fun stay() {
        compose.mainClock.advanceTimeBy(ScreenViewRecorder.SETTLE_TIME.inWholeMilliseconds * 2)
        compose.waitForIdle()
    }

    // Waiting

    /** Waits for [id]'s text to show, for content that loads off the Compose clock. */
    fun waitForContent(id: SageStringId) = waitForContent(text(id))

    // Asserting

    /**
     * Asserts that the screen's title is [id]'s text. Unlike SAGE's `assertTitle(String)` it skips
     * the navigation tabs, whose labels repeat the tab roots' titles.
     */
    fun assertTitle(id: SageStringId) {
        compose.onNode(hasText(text(id)) and !isTab).assertIsDisplayed()
    }

    /** Asserts that [destination]'s tab is the selected one. */
    fun assertTabSelected(destination: SampleDestination) {
        compose.onNode(hasText(text(destination.label)) and isTab).assertIsSelected()
    }

    /**
     * Clicks the top-bar button announced as [description] through its click action, the way an
     * accessibility service does, rather than with a touch. On a phone the bar collapses while the
     * content scrolls (an assertion that scrolls to a row is enough), which clips its buttons to
     * nothing: a touch at the button's centre then lands on whatever is under it. The bar comes back
     * on the next route change, which the assertions after a pop check.
     */
    private fun clickDescribed(description: String) {
        pauseForObservation()
        compose.onNode(hasContentDescription(description) and hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)
        // A semantics action pumps no frames, so move the clock on for the navigation to settle.
        compose.mainClock.advanceTimeBy(CLICK_SETTLE_MS)
        compose.waitForIdle()
    }

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private companion object {
        const val CLICK_SETTLE_MS = 2_000L
    }
}
