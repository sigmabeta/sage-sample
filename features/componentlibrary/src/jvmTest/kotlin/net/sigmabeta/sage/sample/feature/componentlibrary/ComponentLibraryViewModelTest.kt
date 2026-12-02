package net.sigmabeta.sage.sample.feature.componentlibrary

import net.sigmabeta.sage.testing.FakeAnalytics
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.testing.setUpMainDispatcher
import net.sigmabeta.sage.testing.single
import net.sigmabeta.sage.testing.tearDownMainDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.list.ColumnType
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryAction
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryLayout
import net.sigmabeta.sage.ui.componentlibrary.StyleToken
import net.sigmabeta.sage.ui.componentlibrary.componentLibraryStyleOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ComponentLibraryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        setUpMainDispatcher(dispatcher)
    }

    @After
    fun tearDown() {
        tearDownMainDispatcher()
    }

    @Test
    fun `a layout action changes the config and the reported column type`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.sendAction(ComponentLibraryAction.SetLayout(ComponentLibraryLayout.GRID))
        advanceUntilIdle()

        assertEquals(ColumnType.Regular(160), viewModel.uiStateActual.value.columnType)
    }

    @Test
    fun `a style action reaches the style carried in the rendered rows`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.sendAction(ComponentLibraryAction.SetStyle(StyleToken.HERO_CORNER, 24))
        advanceUntilIdle()

        assertEquals(24, componentLibraryStyleOf(viewModel.uiStateActual.value.listItems).heroCornerRadiusDp)
    }

    @Test
    fun `toggling a dropdown expands it in the rendered rows`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val before = viewModel.uiStateActual.value.listItems

        viewModel.sendAction(ComponentLibraryAction.ToggleDropdown("cl-layout"))
        advanceUntilIdle()

        assertFalse("the expanded dropdown changes the rows", before == viewModel.uiStateActual.value.listItems)
    }

    private fun createViewModel() = ComponentLibraryViewModel(
        stringProvider = FakeStringProvider.ids(),
        analytics = FakeAnalytics(),
        dispatchers = SageDispatchers.single(dispatcher),
        delayManager = object : SampleDelayManager {
            override fun delayMillis() = 0L
        },
    )
}
