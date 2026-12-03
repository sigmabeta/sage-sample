package net.sigmabeta.sage.sample.feature.listitems
import net.sigmabeta.sage.testing.FakeAnalytics
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.testing.setUpMainDispatcher
import net.sigmabeta.sage.testing.single
import net.sigmabeta.sage.testing.tearDownMainDispatcher
import net.sigmabeta.sage.sample.models.SampleItem
import net.sigmabeta.sage.sample.repository.LIST_ITEMS_OPERATION_NAME

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.LoadingItemListModel
import net.sigmabeta.sage.components.NameCaptionListModel
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListItemsViewModelTest {
    private lateinit var dispatcher: TestDispatcher
    private lateinit var repository: FakeSampleItemRepository

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        setUpMainDispatcher(dispatcher)
        repository = FakeSampleItemRepository()
    }

    @After
    fun tearDown() {
        tearDownMainDispatcher()
    }

    @Test
    fun `init loads content through the action and state path`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiStateActual.value.listItems.any { it is LoadingItemListModel })

        repository.emit(
            LCE.Content(
                listOf(
                    SampleItem(
                        id = 1L,
                        name = "Sleve McDichael",
                        caption = "Fermentum pellentesque iaculis",
                    ),
                    SampleItem(
                        id = 2L,
                        name = "Exie Clayton",
                        caption = "Lorem ipsum dolor",
                    ),
                ),
            ),
        )
        advanceUntilIdle()

        val rows = viewModel.uiStateActual.value.listItems
            .filterIsInstance<NameCaptionListModel>()

        assertEquals(listOf(1L, 2L), rows.map { it.dataId })
        assertEquals(listOf("Sleve McDichael", "Exie Clayton"), rows.map { it.name })
        assertEquals(
            listOf("Fermentum pellentesque iaculis", "Lorem ipsum dolor"),
            rows.map { it.caption },
        )
    }

    @Test
    fun `an error publishes the error state`() = runTest {
        val viewModel = createViewModel()
        val state = viewModel.uiStateActual
        advanceUntilIdle()

        repository.emit(LCE.Error(LIST_ITEMS_OPERATION_NAME, IllegalStateException("boom")))
        advanceUntilIdle()

        val errorState = state.value.listItems.filterIsInstance<ErrorStateListModel>().single()
        assertEquals(LIST_ITEMS_OPERATION_NAME, errorState.failedOperationName)
        assertEquals("boom", errorState.error.message)
    }

    @Test
    fun `clicking an item opens the detail for its own stable id`() = runTest {
        val viewModel = createViewModel()
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { event -> events += event }
        }
        val item = SampleItem(
            id = 7L,
            name = "Sleve McDichael",
            caption = "Fermentum pellentesque iaculis",
        )

        viewModel.sendAction(ListItemsAction.ItemClicked(item))
        advanceUntilIdle()

        val navigation = events.filterIsInstance<SageEvent.NavigateTo>().single()
        assertEquals("content-detail/list-items:7", navigation.destination)
        assertEquals("ListItemsViewModel", navigation.source)
        assertTrue(events.none { it is SageEvent.ShowSnackbar })
    }

    private fun createViewModel() = ListItemsViewModel(
        stringProvider = FakeStringProvider.prefixed("str-"),
        analytics = FakeAnalytics(),
        dispatchers = SageDispatchers.single(dispatcher),
        delayManager = object : SampleDelayManager {
            override fun delayMillis() = 0L
        },
        repository = repository,
    )
}
