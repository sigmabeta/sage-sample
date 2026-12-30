package net.sigmabeta.sage.sample.feature.home
import net.sigmabeta.sage.home.HomeModule
import net.sigmabeta.sage.home.HomeModuleSection
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.testing.FakeAnalytics
import net.sigmabeta.sage.testing.single
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.testing.setUpMainDispatcher
import net.sigmabeta.sage.testing.tearDownMainDispatcher
import net.sigmabeta.sage.sample.models.ContentId

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.components.EmptyStateListModel
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.GridImageListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.SectionHeaderListModel
import net.sigmabeta.sage.images.SourceInfo
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.ui.Icon
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The module fan-in contract: each module's flow owns one section slot, sections render in
 * priority order, a row tap opens Content detail for its stable ID, and flipping "Home shows same
 * content" rebuilds the plan without recreating the screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private lateinit var dispatcher: TestDispatcher

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        setUpMainDispatcher(dispatcher)
    }

    @After
    fun tearDown() {
        tearDownMainDispatcher()
    }

    @Test
    fun `each module patches only its own section slot`() = runTest(dispatcher) {
        val lateModule = MutableSharedFlow<LCE<HomeModuleSection>>(extraBufferCapacity = 1)
        val viewModel = createViewModel(
            listOf(
                fakeDefinition("first", 0, flowOf(LCE.Content(section("First", 1L)))),
                fakeDefinition("second", 1, lateModule),
            ),
        )

        advanceUntilIdle()
        assertEquals(listOf("First"), renderedHeaders(viewModel))
        assertEquals(listOf("Item 1"), renderedImageNames(viewModel))

        lateModule.emit(LCE.Content(section("Second", 2L)))
        advanceUntilIdle()

        // The late module filled its own slot without disturbing the first module's content.
        assertEquals(listOf("First", "Second"), renderedHeaders(viewModel))
        assertEquals(listOf("Item 1", "Item 2"), renderedImageNames(viewModel))
    }

    @Test
    fun `sections render in module priority order regardless of injection order`() =
        runTest(dispatcher) {
            val viewModel = createViewModel(
                listOf(
                    fakeDefinition("later", 20, flowOf(LCE.Content(section("Later", 2L)))),
                    fakeDefinition("earlier", 10, flowOf(LCE.Content(section("Earlier", 1L)))),
                ),
            )

            advanceUntilIdle()

            assertEquals(listOf("Earlier", "Later"), renderedHeaders(viewModel))
        }

    @Test
    fun `an item tap opens the detail for its content id`() = runTest(dispatcher) {
        val viewModel = createViewModel(emptyList())
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { events += it }
        }
        advanceUntilIdle()

        viewModel.sendAction(HomeAction.ItemClicked(ContentId("home:big_image_1:7")))
        advanceUntilIdle()

        val navigation = events.filterIsInstance<SageEvent.NavigateTo>().single()
        assertEquals("content-detail/home:big_image_1:7", navigation.destination)
        assertEquals("HomeViewModel", navigation.source)
        assertTrue(events.none { it is SageEvent.ShowSnackbar })
    }

    @Test
    fun `every module hears the actions home handles`() = runTest(dispatcher) {
        val modules = listOf(
            ListeningModule("first"),
            ListeningModule("second"),
        )
        val definitions = modules.mapIndexed { index, module ->
            FakeHomeModuleDefinition(module.id, index) { _, _ -> module }
        }
        val viewModel = createViewModel(definitions)
        val itemTap = HomeAction.ItemClicked(ContentId("home:first:7"))

        listOf(SageAction.Resume, itemTap, SageAction.Pause).forEach(viewModel::sendAction)
        advanceUntilIdle()

        val handled = listOf(
            SageAction.InitNoArgs,
            SageAction.Resume,
            itemTap,
            SageAction.Pause,
        )
        modules.forEach { assertEquals(it.id, handled, it.heard) }
    }

    @Test
    fun `flipping home shows same content rebuilds the plan and cancels old collections`() =
        runTest(dispatcher) {
            val builds = mutableMapOf<String, Int>()
            val cancelledInstances = mutableListOf<String>()

            fun countingDefinition(
                typeId: String,
                priority: Int,
                title: String,
                itemBase: Long,
            ) = FakeHomeModuleDefinition(typeId, priority) { instanceNumber, _ ->
                val build = builds.merge(typeId, 1, Int::plus)!!
                // A replaying flow never completes while Home is collecting it, so its
                // onCompletion runs when the plan rebuild cancels the collector.
                val updates = MutableSharedFlow<LCE<HomeModuleSection>>(replay = 1)
                val stateFlow = updates
                    .onCompletion { cancelledInstances += "${typeId}_$instanceNumber" }
                updates.tryEmit(
                    LCE.Content(section("$title:$build", itemBase + build)),
                )

                    FakeHomeModule(
                        id = "${typeId}_$instanceNumber",
                        priority = instanceNumber - 1,
                        flow = stateFlow,
                    )
                }

            val settings = FakeHomeSettingsManager(initialHomeShowsSameContent = true)
            val viewModel = createViewModel(
                listOf(
                    countingDefinition("hero", 0, "Hero", itemBase = 0L),
                    countingDefinition("gallery", 1, "Gallery", itemBase = 1_000L),
                ),
                settings,
            )
            advanceUntilIdle()

            assertEquals(listOf("Hero:1", "Gallery:1"), renderedHeaders(viewModel))

            settings.setHomeShowsSameContent(false)
            advanceUntilIdle()

            // The stable instances were cancelled, and every rendered header comes from a
            // freshly created plan (build 2 or later).
            assertEquals(2, cancelledInstances.size)
            assertTrue(builds.getValue("hero") >= 2)
            assertTrue(builds.getValue("gallery") >= 2)
            val headers = renderedHeaders(viewModel)
            assertTrue(headers.isNotEmpty())
            assertTrue(headers.none { it.endsWith(":1") })
        }

    @Test
    fun `empty modules settle to one screen-level empty state`() = runTest(dispatcher) {
        val viewModel = createViewModel(
            listOf(
                fakeDefinition(
                    "hero",
                    0,
                    flowOf(LCE.Loading("home.hero_1.load"), LCE.Uninitialized),
                ),
                fakeDefinition(
                    "gallery",
                    1,
                    flowOf(LCE.Loading("home.gallery_2.load"), LCE.Uninitialized),
                ),
            ),
        )

        // A freshly built plan has not emitted yet: the empty state must not flash while loading.
        assertTrue(
            viewModel.uiStateActual.value.listItems.none { it is EmptyStateListModel },
        )

        advanceUntilIdle()

        val empty = viewModel.uiStateActual.value.listItems
            .filterIsInstance<EmptyStateListModel>()
            .single()
        assertEquals("str-HOME_EMPTY", empty.explanation)
    }

    @Test
    fun `an all-module failure shows one screen-level error`() = runTest(dispatcher) {
        val viewModel = createViewModel(
            listOf(
                fakeDefinition(
                    "hero",
                    0,
                    flowOf(
                        LCE.Loading("home.hero_1.load"),
                        LCE.Error("home.hero_1.load", IllegalStateException("hero")),
                    ),
                ),
                fakeDefinition(
                    "gallery",
                    1,
                    flowOf(
                        LCE.Loading("home.gallery_2.load"),
                        LCE.Error("home.gallery_2.load", IllegalStateException("gallery")),
                    ),
                ),
            ),
        )

        advanceUntilIdle()

        val error = viewModel.uiStateActual.value.listItems
            .filterIsInstance<ErrorStateListModel>()
            .single()
        assertEquals("str-HOME_ALL_ERROR", error.errorString)
    }

    @Test
    fun `changing the demo outcome reloads home into the empty and error presentations`() =
        runTest(dispatcher) {
            val settings = FakeHomeSettingsManager()
            val viewModel = createViewModel(
                listOf(
                    outcomeDefinition("hero", 0, settings),
                    outcomeDefinition("gallery", 1, settings),
                ),
                settings,
            )
            advanceUntilIdle()
            assertTrue(viewModel.uiStateActual.value.listItems.isNotEmpty())
            assertTrue(
                viewModel.uiStateActual.value.listItems.none {
                    it is EmptyStateListModel || it is ErrorStateListModel
                },
            )

            settings.setDemoOutcome(DemoOutcome.EMPTY)
            advanceUntilIdle()

            val empty = viewModel.uiStateActual.value.listItems
                .filterIsInstance<EmptyStateListModel>()
                .single()
            assertEquals("str-HOME_EMPTY", empty.explanation)

            settings.setDemoOutcome(DemoOutcome.ERROR)
            advanceUntilIdle()

            val error = viewModel.uiStateActual.value.listItems
                .filterIsInstance<ErrorStateListModel>()
                .single()
            assertEquals("str-HOME_ALL_ERROR", error.errorString)
        }

    /**
     * A module whose flow reads the demo outcome when it is collected, like the real generated
     * repositories: rebuilding the plan is what makes the new outcome take effect.
     */
    private fun outcomeDefinition(
        typeId: String,
        priority: Int,
        settings: FakeHomeSettingsManager,
    ): FakeHomeModuleDefinition = FakeHomeModuleDefinition(typeId, priority) { instanceNumber, _ ->
        FakeHomeModule(
            id = "${typeId}_$instanceNumber",
            priority = instanceNumber - 1,
            flow = flow {
                val operationName = "home.${typeId}_$instanceNumber.load"
                emit(LCE.Loading(operationName))
                emit(
                    when (settings.demoOutcome.value) {
                        DemoOutcome.CONTENT ->
                            LCE.Content(section("$typeId:$instanceNumber", instanceNumber.toLong()))

                        DemoOutcome.EMPTY -> LCE.Uninitialized

                        DemoOutcome.ERROR ->
                            LCE.Error(operationName, IllegalStateException("demo"))
                    },
                )
            },
        )
    }

    // Touch the mapped state before the test advances the scheduler: `uiStateActual` is eager,
    // but its first collection has to be scheduled while time can still advance.
    private fun createViewModel(
        definitions: List<HomeModuleDefinition>,
        settings: SampleSettingsManager = FakeHomeSettingsManager(),
    ) = HomeViewModel(
        moduleFactory = HomeModuleFactory(definitions.toSet()),
        settingsManager = settings,
        stringProvider = FakeStringProvider.prefixed("str-"),
        analytics = FakeAnalytics(),
        dispatchers = SageDispatchers.single(dispatcher),
        delayManager = object : SampleDelayManager {
            override fun delayMillis() = 0L
        },
    ).also { it.uiStateActual }

    private fun renderedHeaders(viewModel: HomeViewModel): List<String> =
        viewModel.uiStateActual.value.listItems
            .filterIsInstance<SectionHeaderListModel>()
            .map { it.title }

    private fun renderedImageNames(viewModel: HomeViewModel): List<String> =
        viewModel.uiStateActual.value.listItems
            .filterIsInstance<GridImageListModel>()
            .map { it.name }

    private fun section(title: String, id: Long) = HomeModuleSection(
        title = title,
        items = persistentListOf(bigImage(id)),
    )

    private fun bigImage(id: Long): ListModel = GridImageListModel(
        dataId = id,
        name = "Item $id",
        sourceInfo = SourceInfo("generated://home/$id"),
        imagePlaceholder = Icon.Album,
        clickAction = HomeAction.ItemClicked(ContentId("home:test:$id")),
        aspectRatio = 0.75f,
        maxWidthDp = 400f,
    )
}

private class ListeningModule(
    override val id: String,
    override val priority: Int = 0,
) : HomeModule {
    val heard = mutableListOf<SageAction>()

    override fun state(): Flow<LCE<HomeModuleSection>> = emptyFlow()

    override fun onAction(action: SageAction) {
        heard += action
    }
}
