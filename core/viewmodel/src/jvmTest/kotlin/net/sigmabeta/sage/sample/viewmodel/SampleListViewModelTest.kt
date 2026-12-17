package net.sigmabeta.sage.sample.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.analytics.AnalyticsScreenId
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.list.ListState
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.testing.FakeAnalytics
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.testing.setUpMainDispatcher
import net.sigmabeta.sage.testing.single
import net.sigmabeta.sage.testing.tearDownMainDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The shared Resume/Pause policy and the wiring SAGE's `ListViewModel` builds from the sample's
 * injected seams.
 *
 * The app screen owns the foreground pair, and SAGE's list/grid screens also emit Resume when the
 * title changes. Coalescing in [SampleListViewModel]'s inherited `sendAction` is what keeps feature
 * side effects to once per foreground entry.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SampleListViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        setUpMainDispatcher(dispatcher)
    }

    @After
    fun tearDown() {
        tearDownMainDispatcher()
    }

    @Test
    fun `repeated resume and pause actions only reach handleAction on transitions`() =
        runTest(dispatcher) {
            val viewModel = TestViewModel(dispatcher)

            viewModel.sendAction(SageAction.Resume)
            viewModel.sendAction(SageAction.Resume)
            viewModel.sendAction(SageAction.Pause)
            viewModel.sendAction(SageAction.Pause)
            advanceUntilIdle()

            assertEquals(listOf(SageAction.Resume, SageAction.Pause), viewModel.handled)
            assertEquals(2, viewModel.analytics.actions.size)
        }

    @Test
    fun `resume after pause is a fresh transition`() = runTest(dispatcher) {
        val viewModel = TestViewModel(dispatcher)

        viewModel.sendAction(SageAction.Resume)
        viewModel.sendAction(SageAction.Pause)
        viewModel.sendAction(SageAction.Resume)
        advanceUntilIdle()

        assertEquals(
            listOf(SageAction.Resume, SageAction.Pause, SageAction.Resume),
            viewModel.handled,
        )
    }

    @Test
    fun `actions other than resume and pause are never coalesced`() = runTest(dispatcher) {
        val viewModel = TestViewModel(dispatcher)

        viewModel.sendAction(SageAction.Noop)
        viewModel.sendAction(SageAction.Noop)
        advanceUntilIdle()

        assertEquals(listOf(SageAction.Noop, SageAction.Noop), viewModel.handled)
        assertEquals(2, viewModel.analytics.actions.size)
    }

    @Test
    fun `the base builds its scheduler from the injected dispatchers and delay manager`() =
        runTest(dispatcher) {
            val viewModel = TestViewModel(dispatcher, delayMillis = 2_000L)

            val scheduler = requireNotNull(viewModel.resolvedScheduler)
            assertSame(viewModel.resolvedDispatchers, scheduler.dispatchers)
            assertSame(viewModel.resolvedDelayManager, scheduler.delayManager)
            assertSame(viewModel.resolvedViewModelScope, scheduler.coroutineScope)
            assertEquals(2_000L, viewModel.resolvedLoadDelayMillis)
        }

    @Test
    fun `background work waits for the configured delay before collecting`() =
        runTest(dispatcher) {
            val viewModel = TestViewModel(dispatcher, delayMillis = 2_000L)
            val values = mutableListOf<Int>()

            viewModel.collectInBackground(flowOf(1)) { values += it }
            advanceTimeBy(1_999L)
            assertTrue("no emission before the selected delay", values.isEmpty())

            advanceUntilIdle()
            assertEquals(listOf(1), values)
        }
}

private class TestViewModel(
    dispatcher: CoroutineDispatcher,
    delayMillis: Long = 0L,
) : SampleListViewModel<TestState>() {
    override val stringProvider = FakeStringProvider.ids()

    // Widened so the test can assert which actions were logged.
    public override val analytics = FakeAnalytics()
    override val dispatchers = SageDispatchers.single(dispatcher)
    override val delayManager = object : SampleDelayManager {
        override fun delayMillis() = delayMillis
    }

    val handled = mutableListOf<SageAction>()

    val resolvedScheduler get() = scheduler
    val resolvedDispatchers get() = dispatchers
    val resolvedDelayManager get() = delayManager
    val resolvedLoadDelayMillis get() = loadDelayMillis
    val resolvedViewModelScope get() = viewModelScope

    override val screenIdentifier: AnalyticsScreenId = AnalyticsScreen.NONE

    override fun initialState(): TestState = TestState

    override fun handleAction(action: SageAction) {
        handled += action
    }

    /** Exposes the protected background seam so the delay policy can be tested. */
    fun collectInBackground(flow: Flow<Int>, onValue: (Int) -> Unit) {
        flow.onEach(onValue).runInBackground()
    }
}

private object TestState : ListState() {
    override fun title(stringProvider: StringProvider): TitleBarModel = TitleBarModel()

    override fun toListItems(stringProvider: StringProvider): List<ListModel> = emptyList()
}
