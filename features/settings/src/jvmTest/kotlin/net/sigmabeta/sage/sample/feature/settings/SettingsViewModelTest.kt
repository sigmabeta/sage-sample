package net.sigmabeta.sage.sample.feature.settings

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.components.ButtonListModel
import net.sigmabeta.sage.components.DropdownSettingListModel
import net.sigmabeta.sage.components.LabelValueListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingItemListModel
import net.sigmabeta.sage.components.NameCaptionCheckboxListModel
import net.sigmabeta.sage.components.NameCaptionListModel
import net.sigmabeta.sage.components.SectionHeaderListModel
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.sample.identity.fake.FakeIdentityRepository
import net.sigmabeta.sage.sample.repository.IdentityState
import net.sigmabeta.sage.sample.repository.SignOutRequested
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.settings.AnimationScale
import net.sigmabeta.sage.sample.settings.DemoDataResetter
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.sample.settings.SimulateDelay
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.telemetry.SampleAction
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.testing.FakeAnalytics
import net.sigmabeta.sage.testing.FakeStorage
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.testing.FakeTelemetry
import net.sigmabeta.sage.testing.FakeTelemetryConsent
import net.sigmabeta.sage.testing.setUpMainDispatcher
import net.sigmabeta.sage.testing.single
import net.sigmabeta.sage.testing.tearDownMainDispatcher
import net.sigmabeta.sage.ui.SageSettingsStringId
import net.sigmabeta.sage.ui.settings.SageSettingsAction
import net.sigmabeta.sage.ui.settings.SageSettingsEvent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val telemetry = FakeTelemetry()
    private val consent = FakeTelemetryConsent()

    @Before
    fun setUp() {
        setUpMainDispatcher(dispatcher)
    }

    @After
    fun tearDown() {
        tearDownMainDispatcher()
    }

    @Test
    fun `the Privacy row shows the app's caption and turns Telemetry off`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val row = viewModel.uiStateActual.value.listItems.filterIsInstance<NameCaptionCheckboxListModel>()
            .single { it.name == SageSettingsStringId.LABEL_SHARE_TELEMETRY.toString() }
        assertEquals(SampleStringId.SETTINGS_CAPTION_TELEMETRY.toString(), row.caption)
        viewModel.sendAction(SageSettingsAction.TelemetryToggled)
        advanceUntilIdle()

        assertEquals(listOf(false), consent.setEnabledCalls)
    }

    @Test
    fun `each changed setting is recorded with its new value`() = runTest(dispatcher) {
        val viewModel = createViewModel(settings = FakeSettingsManager(initialHomeShowsSameContent = false))
        advanceUntilIdle()

        viewModel.sendAction(SageSettingsAction.ThemeSelected(ThemeMode.DARK))
        viewModel.sendAction(SettingsAction.FontChoiceSelected(FontChoice.INTER))
        viewModel.sendAction(SettingsAction.SimulateDelaySelected(SimulateDelay.ONE_SECOND))
        viewModel.sendAction(SettingsAction.AnimationScaleSelected(AnimationScale.TWO_X))
        viewModel.sendAction(SettingsAction.DemoOutcomeSelected(DemoOutcome.ERROR))
        viewModel.sendAction(SettingsAction.HomeShowsSameContentToggled)
        advanceUntilIdle()

        assertEquals(
            listOf(
                "theme=dark",
                "font=inter",
                "simulate_delay=one_second",
                "animation_scale=two_x",
                "demo_outcome=error",
                "home_shows_same_content=on",
            ),
            telemetry.calls.map { call ->
                val change = call as FakeTelemetry.Call.Action
                assertEquals(SampleAction.SETTING_CHANGED, change.action)
                change.detail?.wireValue
            },
        )
    }

    @Test
    fun `picking the value a setting already has records nothing`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.sendAction(SageSettingsAction.ThemeSelected(ThemeMode.DEFAULT))
        viewModel.sendAction(SettingsAction.FontChoiceSelected(FontChoice.DEFAULT))
        advanceUntilIdle()

        assertTrue(telemetry.calls.isEmpty())
    }

    @Test
    fun `initial state mirrors the persisted values and app info`() = runTest(dispatcher) {
        val settings = FakeSettingsManager(
            initialFontChoice = FontChoice.INTER,
            initialSimulateDelay = SimulateDelay.ONE_SECOND,
            initialAnimationScale = AnimationScale.ONE_X,
            initialDemoOutcome = DemoOutcome.ERROR,
            initialHomeShowsSameContent = true,
        )
        val viewModel = createViewModel(settings = settings, appInfo = testAppInfo(versionName = "9.9.9"))

        val items = viewModel.uiStateActual.value.listItems

        assertEquals(SageSettingsStringId.LABEL_THEME.toString(), themeDropdown(items).name)
        assertEquals(0, themeDropdown(items).selectedPosition)
        assertEquals(FontChoice.INTER.ordinal, fontDropdown(items).selectedPosition)
        assertEquals(SimulateDelay.ONE_SECOND.ordinal, delayDropdown(items).selectedPosition)
        assertEquals(AnimationScale.ONE_X.ordinal, animationScaleDropdown(items).selectedPosition)
        assertEquals(DemoOutcome.ERROR.ordinal, demoOutcomeDropdown(items).selectedPosition)
        assertEquals(true, homeShowsSameContentToggle(items).checked)
        assertEquals("9.9.9", versionRow(items).value)
    }

    @Test
    fun `theme flow seeds and updates the shared state`() = runTest(dispatcher) {
        val storage = FakeStorage(mapOf("setting.general.theme" to "DARK"))
        val viewModel = createViewModel(storage = storage)
        advanceUntilIdle()

        assertEquals(2, themeDropdown(viewModel.uiStateActual.value.listItems).selectedPosition)

        storage.writeExternally("setting.general.theme", "LIGHT")
        advanceUntilIdle()

        assertEquals(1, themeDropdown(viewModel.uiStateActual.value.listItems).selectedPosition)
    }

    @Test
    fun `selecting a theme writes the shared key and collapses the dropdown`() = runTest(dispatcher) {
        val storage = FakeStorage()
        val viewModel = createViewModel(storage = storage)
        advanceUntilIdle()

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(THEME_SETTING_ID))
        advanceUntilIdle()
        assertTrue(themeDropdown(viewModel.uiStateActual.value.listItems).expanded)

        viewModel.sendAction(SageSettingsAction.ThemeSelected(ThemeMode.LIGHT))
        advanceUntilIdle()

        assertEquals("LIGHT", storage.raw("setting.general.theme"))
        assertEquals(1, themeDropdown(viewModel.uiStateActual.value.listItems).selectedPosition)
        assertFalse(themeDropdown(viewModel.uiStateActual.value.listItems).expanded)
    }

    @Test
    fun `build date is the ISO local date of the build time in the system zone`() = runTest(dispatcher) {
        val buildTimeMs = 1_747_483_200_000L // 2025-05-17T12:00:00Z
        val expected = java.time.Instant.ofEpochMilli(buildTimeMs)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
            .toString()

        val viewModel = createViewModel(appInfo = testAppInfo(buildTimeMs = buildTimeMs))

        assertEquals(expected, buildDateRow(viewModel.uiStateActual.value.listItems).value)
    }

    @Test
    fun `build date is absent when the build time is unknown`() = runTest(dispatcher) {
        val viewModel = createViewModel(appInfo = testAppInfo(buildTimeMs = null))

        val labels = viewModel.uiStateActual.value.listItems
            .filterIsInstance<LabelValueListModel>()
            .map { it.label }
        assertEquals(listOf(SageSettingsStringId.LABEL_VERSION.toString()), labels)
        assertEquals(
            SageSettingsAction.BuildDateClicked,
            versionRow(viewModel.uiStateActual.value.listItems).clickAction,
        )
    }

    @Test
    fun `selecting a font writes through and collapses the dropdown`() = runTest(dispatcher) {
        val settings = FakeSettingsManager()
        val viewModel = createViewModel(settings = settings)

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(FONT_SETTING_ID))
        advanceUntilIdle()
        assertTrue(fontDropdown(viewModel.uiStateActual.value.listItems).expanded)

        viewModel.sendAction(SettingsAction.FontChoiceSelected(FontChoice.INTER))
        advanceUntilIdle()

        assertEquals(listOf(FontChoice.INTER), settings.setFontChoiceCalls)
        assertEquals(FontChoice.INTER.ordinal, fontDropdown(viewModel.uiStateActual.value.listItems).selectedPosition)
        assertFalse(fontDropdown(viewModel.uiStateActual.value.listItems).expanded)
    }

    @Test
    fun `selecting a delay writes through and collapses the dropdown`() = runTest(dispatcher) {
        val settings = FakeSettingsManager()
        val viewModel = createViewModel(settings = settings)

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(DELAY_SETTING_ID))
        advanceUntilIdle()

        viewModel.sendAction(SettingsAction.SimulateDelaySelected(SimulateDelay.FIVE_SECONDS))
        advanceUntilIdle()

        assertEquals(listOf(SimulateDelay.FIVE_SECONDS), settings.setSimulateDelayCalls)
        assertEquals(
            SimulateDelay.FIVE_SECONDS.ordinal,
            delayDropdown(viewModel.uiStateActual.value.listItems).selectedPosition,
        )
        assertFalse(delayDropdown(viewModel.uiStateActual.value.listItems).expanded)
    }

    @Test
    fun `selecting an animation scale writes through and collapses the dropdown`() = runTest(dispatcher) {
        val settings = FakeSettingsManager()
        val viewModel = createViewModel(settings = settings)

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(ANIMATION_SCALE_SETTING_ID))
        advanceUntilIdle()
        assertTrue(animationScaleDropdown(viewModel.uiStateActual.value.listItems).expanded)

        viewModel.sendAction(SettingsAction.AnimationScaleSelected(AnimationScale.FIVE_X))
        advanceUntilIdle()

        assertEquals(listOf(AnimationScale.FIVE_X), settings.setAnimationScaleCalls)
        assertEquals(
            AnimationScale.FIVE_X.ordinal,
            animationScaleDropdown(viewModel.uiStateActual.value.listItems).selectedPosition,
        )
        assertFalse(animationScaleDropdown(viewModel.uiStateActual.value.listItems).expanded)
    }

    @Test
    fun `selecting a demo outcome writes through and collapses the dropdown`() = runTest(dispatcher) {
        val settings = FakeSettingsManager()
        val viewModel = createViewModel(settings = settings)

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(DEMO_OUTCOME_SETTING_ID))
        advanceUntilIdle()
        assertTrue(demoOutcomeDropdown(viewModel.uiStateActual.value.listItems).expanded)

        viewModel.sendAction(SettingsAction.DemoOutcomeSelected(DemoOutcome.EMPTY))
        advanceUntilIdle()

        assertEquals(listOf(DemoOutcome.EMPTY), settings.setDemoOutcomeCalls)
        assertEquals(
            DemoOutcome.EMPTY.ordinal,
            demoOutcomeDropdown(viewModel.uiStateActual.value.listItems).selectedPosition,
        )
        assertFalse(demoOutcomeDropdown(viewModel.uiStateActual.value.listItems).expanded)
    }

    @Test
    fun `toggling home shows same content writes through`() = runTest(dispatcher) {
        val settings = FakeSettingsManager(initialHomeShowsSameContent = false)
        val viewModel = createViewModel(settings = settings)

        assertFalse(homeShowsSameContentToggle(viewModel.uiStateActual.value.listItems).checked!!)

        viewModel.sendAction(SettingsAction.HomeShowsSameContentToggled)
        advanceUntilIdle()

        assertEquals(listOf(true), settings.setHomeShowsSameContentCalls)
        assertTrue(homeShowsSameContentToggle(viewModel.uiStateActual.value.listItems).checked!!)
    }

    @Test
    fun `expanding another dropdown replaces the open one and re-tapping closes it`() = runTest(dispatcher) {
        val viewModel = createViewModel(settings = FakeSettingsManager())

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(THEME_SETTING_ID))
        advanceUntilIdle()
        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(DELAY_SETTING_ID))
        advanceUntilIdle()

        assertFalse(themeDropdown(viewModel.uiStateActual.value.listItems).expanded)
        assertTrue(delayDropdown(viewModel.uiStateActual.value.listItems).expanded)

        viewModel.sendAction(SageSettingsAction.DropdownExpandClicked(DELAY_SETTING_ID))
        advanceUntilIdle()

        assertFalse(delayDropdown(viewModel.uiStateActual.value.listItems).expanded)
    }

    @Test
    fun `resetting demo data runs the resetter and reports success`() = runTest(dispatcher) {
        val resetter = FakeDemoDataResetter()
        val viewModel = createViewModel(resetter = resetter)
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { events += it }
        }

        viewModel.sendAction(SettingsAction.ResetDemoDataClicked)
        advanceUntilIdle()

        assertEquals(1, resetter.resetCalls)
        val snackbar = events.filterIsInstance<SageEvent.ShowSnackbar>().single()
        assertEquals(SampleStringId.SETTINGS_RESET_DEMO_DATA_SUCCESS.toString(), snackbar.message)
        assertEquals(
            RESET_ROW_ACTION,
            resetDemoDataRow(viewModel.uiStateActual.value.listItems).clickAction,
        )
        assertTrue(viewModel.uiStateActual.value.listItems.none { it is LoadingItemListModel })
    }

    @Test
    fun `a failed reset reports failure and leaves the row actionable`() = runTest(dispatcher) {
        val resetter = FakeDemoDataResetter(failure = IllegalStateException("storage unavailable"))
        val viewModel = createViewModel(resetter = resetter)
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { events += it }
        }

        viewModel.sendAction(SettingsAction.ResetDemoDataClicked)
        advanceUntilIdle()

        assertEquals(1, resetter.resetCalls)
        val snackbar = events.filterIsInstance<SageEvent.ShowSnackbar>().single()
        assertEquals(SampleStringId.SETTINGS_RESET_DEMO_DATA_FAILURE.toString(), snackbar.message)
        assertEquals(
            RESET_ROW_ACTION,
            resetDemoDataRow(viewModel.uiStateActual.value.listItems).clickAction,
        )
        assertTrue(viewModel.uiStateActual.value.listItems.none { it is LoadingItemListModel })
    }

    @Test
    fun `a second reset while one is running is ignored`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val resetter = FakeDemoDataResetter(gate = gate)
        val viewModel = createViewModel(resetter = resetter)
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { events += it }
        }

        viewModel.sendAction(SettingsAction.ResetDemoDataClicked)
        advanceUntilIdle()
        assertTrue(viewModel.uiStateActual.value.listItems.any { it is LoadingItemListModel })

        viewModel.sendAction(SettingsAction.ResetDemoDataClicked)
        advanceUntilIdle()
        assertEquals(1, resetter.resetCalls)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, resetter.resetCalls)
        assertEquals(1, events.filterIsInstance<SageEvent.ShowSnackbar>().size)
        assertTrue(viewModel.uiStateActual.value.listItems.none { it is LoadingItemListModel })
    }

    @Test
    fun `the Account section follows the identity state`() = runTest(dispatcher) {
        val identity = FakeIdentityRepository(IdentityState.SignedIn(ADA))
        val viewModel = createViewModel(identity = identity)

        assertEquals(
            ADA.username,
            accountRow(viewModel.uiStateActual.value.listItems).value,
        )
        assertEquals(1, viewModel.uiStateActual.value.listItems.filterIsInstance<ButtonListModel>().size)

        identity.mutableState.value = IdentityState.SignedOut
        advanceUntilIdle()

        val items = viewModel.uiStateActual.value.listItems
        assertTrue(items.none { it is ButtonListModel })
        assertEquals(
            SageSettingsStringId.SECTION_APPEARANCE.toString(),
            (items.first() as SectionHeaderListModel).title,
        )
    }

    @Test
    fun `sign out asks the app to sign out and does not end the Session itself`() = runTest(dispatcher) {
        val identity = FakeIdentityRepository(IdentityState.SignedIn(ADA))
        val viewModel = createViewModel(identity = identity)
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(dispatcher) {
            viewModel.uiEvents.collect { events += it }
        }

        viewModel.sendAction(SettingsAction.SignOutClicked)
        advanceUntilIdle()

        assertEquals(listOf<SageEvent>(SignOutRequested(source = "SettingsViewModel")), events)
        assertEquals("the gate, not Settings, ends the Session", 0, identity.signOutCalls)
    }

    @Test
    fun `the shared Component library action emits OpenComponentLibrary`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(dispatcher) {
            viewModel.uiEvents.collect { events += it }
        }

        viewModel.sendAction(SageSettingsAction.ComponentLibraryClicked)
        advanceUntilIdle()

        assertEquals(listOf<SageEvent>(SageSettingsEvent.OpenComponentLibrary), events)
    }

    @Test
    fun `the fifth build date tap reveals the Developer section and its rows`() = runTest(dispatcher) {
        val storage = FakeStorage()
        val viewModel = createViewModel(
            storage = storage,
            appInfo = testAppInfo(buildTimeMs = 1_747_483_200_000L),
        )
        val events = mutableListOf<SageEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiEvents.collect { events += it }
        }

        repeat(4) {
            viewModel.sendAction(SageSettingsAction.BuildDateClicked)
        }
        advanceUntilIdle()

        assertFalse(viewModel.state.value.developerVisible == true)
        assertTrue(
            viewModel.uiStateActual.value.listItems.none {
                it is SectionHeaderListModel &&
                    it.title == SageSettingsStringId.SECTION_DEVELOPER.toString()
            },
        )

        viewModel.sendAction(SageSettingsAction.BuildDateClicked)
        advanceUntilIdle()

        assertEquals(true, viewModel.state.value.developerVisible)
        assertEquals("true", storage.raw("setting.debug.visible"))
        val items = viewModel.uiStateActual.value.listItems
        assertTrue(
            items.any {
                it is SectionHeaderListModel &&
                    it.title == SageSettingsStringId.SECTION_DEVELOPER.toString()
            },
        )
        assertTrue(
            items.any {
                it is NameCaptionListModel &&
                    it.name == SageSettingsStringId.LABEL_COMPONENT_LIBRARY.toString()
            },
        )
        assertEquals(
            listOf<SageEvent>(
                SageEvent.ShowSnackbar(
                    message = SageSettingsStringId.SNACKBAR_DEVELOPER_SHOWN.toString(),
                    withDismissAction = false,
                    source = "SageSettingsViewModel",
                ),
            ),
            events.toList(),
        )
    }

    private fun createViewModel(
        identity: FakeIdentityRepository = FakeIdentityRepository(),
        settings: FakeSettingsManager = FakeSettingsManager(),
        appInfo: AppInfo = testAppInfo(),
        resetter: DemoDataResetter = FakeDemoDataResetter(),
        storage: FakeStorage = FakeStorage(),
    ) = SettingsViewModel(
        stringProvider = FakeStringProvider.ids(),
        analytics = FakeAnalytics(),
        dispatchers = SageDispatchers.single(dispatcher),
        delayManager = object : SampleDelayManager {
            override fun delayMillis() = 0L
        },
        settingsManager = settings,
        demoDataResetter = resetter,
        generalSettingsManager = GeneralSettingsManager(storage),
        debugSettingsManager = DebugSettingsManager(storage),
        appInfo = appInfo,
        identityRepository = identity,
        telemetry = telemetry,
        telemetryConsent = consent,
    )

    private fun accountRow(items: List<ListModel>): LabelValueListModel =
        items.filterIsInstance<LabelValueListModel>()
            .single { it.label == SampleStringId.SETTINGS_ACCOUNT_SIGNED_IN_AS.toString() }

    private fun themeDropdown(items: List<ListModel>): DropdownSettingListModel =
        items.filterIsInstance<DropdownSettingListModel>()
            .single { it.name == SageSettingsStringId.LABEL_THEME.toString() }

    private fun fontDropdown(items: List<ListModel>): DropdownSettingListModel =
        items.filterIsInstance<DropdownSettingListModel>()
            .single { it.name == SampleStringId.SETTINGS_LABEL_FONT.toString() }

    private fun delayDropdown(items: List<ListModel>): DropdownSettingListModel =
        items.filterIsInstance<DropdownSettingListModel>()
            .single { it.name == SampleStringId.SETTINGS_LABEL_SIMULATE_DELAY.toString() }

    private fun animationScaleDropdown(items: List<ListModel>): DropdownSettingListModel =
        items.filterIsInstance<DropdownSettingListModel>()
            .single { it.name == SampleStringId.SETTINGS_LABEL_ANIMATION_SCALE.toString() }

    private fun demoOutcomeDropdown(items: List<ListModel>): DropdownSettingListModel =
        items.filterIsInstance<DropdownSettingListModel>()
            .single { it.name == SampleStringId.SETTINGS_LABEL_DEMO_OUTCOME.toString() }

    private fun homeShowsSameContentToggle(items: List<ListModel>): NameCaptionCheckboxListModel =
        items.filterIsInstance<NameCaptionCheckboxListModel>()
            .single {
                it.name == SampleStringId.SETTINGS_LABEL_HOME_SHOWS_SAME_CONTENT.toString()
            }

    private fun resetDemoDataRow(items: List<ListModel>): NameCaptionListModel =
        items.filterIsInstance<NameCaptionListModel>()
            .single { it.name == SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.toString() }

    private fun versionRow(items: List<ListModel>): LabelValueListModel =
        items.filterIsInstance<LabelValueListModel>()
            .single { it.label == SageSettingsStringId.LABEL_VERSION.toString() }

    private fun buildDateRow(items: List<ListModel>): LabelValueListModel =
        items.filterIsInstance<LabelValueListModel>()
            .single { it.label == SageSettingsStringId.LABEL_BUILD_DATE.toString() }

    private companion object {
        val ADA = User(id = "user-ada", username = "ada")
        const val THEME_SETTING_ID = "sage.settings.theme"
        val FONT_SETTING_ID = SampleStringId.SETTINGS_LABEL_FONT.name
        val DELAY_SETTING_ID = SampleStringId.SETTINGS_LABEL_SIMULATE_DELAY.name
        val ANIMATION_SCALE_SETTING_ID = SampleStringId.SETTINGS_LABEL_ANIMATION_SCALE.name
        val DEMO_OUTCOME_SETTING_ID = SampleStringId.SETTINGS_LABEL_DEMO_OUTCOME.name
        val RESET_ROW_ACTION = SettingsAction.ResetDemoDataClicked
    }
}
