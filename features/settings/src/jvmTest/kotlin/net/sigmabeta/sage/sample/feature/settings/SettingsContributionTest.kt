package net.sigmabeta.sage.sample.feature.settings

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.components.ButtonListModel
import net.sigmabeta.sage.components.DropdownSettingListModel
import net.sigmabeta.sage.components.LabelValueListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingItemListModel
import net.sigmabeta.sage.components.LoadingType
import net.sigmabeta.sage.components.NameCaptionCheckboxListModel
import net.sigmabeta.sage.components.NameCaptionListModel
import net.sigmabeta.sage.components.SectionHeaderListModel
import net.sigmabeta.sage.components.SingleTextListModel
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.settings.AnimationScale
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SimulateDelay
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.ui.SageSettingsStringId
import net.sigmabeta.sage.ui.settings.SageSettingsAction
import net.sigmabeta.sage.ui.settings.SageSettingsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsContributionTest {
    @Test
    fun `sections follow SAGE's order with the app rows in their slots`() {
        val items = items(SettingsState(signedInUser = ADA), developerVisible = true)

        val headers = items.filterIsInstance<SectionHeaderListModel>().map { it.title }
        assertEquals(
            listOf(
                SageSettingsStringId.SECTION_APPEARANCE.toString(),
                SampleStringId.SETTINGS_ACCOUNT_SECTION.toString(),
                SampleStringId.SETTINGS_SECTION_SIMULATION.toString(),
                SageSettingsStringId.SECTION_ABOUT.toString(),
                SageSettingsStringId.SECTION_DEVELOPER.toString(),
            ),
            headers,
        )
        assertTrue(items[1] is DropdownSettingListModel)
        assertEquals(SageSettingsStringId.LABEL_THEME.toString(), (items[1] as DropdownSettingListModel).name)
        assertEquals(SampleStringId.SETTINGS_LABEL_FONT.toString(), fontDropdown(items).name)
        val reservedLabels = listOf(
            SageSettingsStringId.LABEL_VERSION.toString(),
            SageSettingsStringId.LABEL_BUILD_DATE.toString(),
        )
        assertEquals(
            reservedLabels,
            items.filterIsInstance<LabelValueListModel>()
                .map { it.label }
                .filter { it in reservedLabels },
        )
        assertEquals(
            SageSettingsStringId.LABEL_COMPONENT_LIBRARY.toString(),
            items.filterIsInstance<NameCaptionListModel>()
                .single { it.name == SageSettingsStringId.LABEL_COMPONENT_LIBRARY.toString() }
                .name,
        )
    }

    @Test
    fun `the Account section appears only while a User is signed in`() {
        val signedOutHeaders = items(SettingsState()).filterIsInstance<SectionHeaderListModel>().map { it.title }

        assertEquals(
            listOf(
                SageSettingsStringId.SECTION_APPEARANCE.toString(),
                SampleStringId.SETTINGS_SECTION_SIMULATION.toString(),
                SageSettingsStringId.SECTION_ABOUT.toString(),
            ),
            signedOutHeaders,
        )

        val signedIn = items(SettingsState(signedInUser = ADA))
        val accountHeader = signedIn
            .indexOfFirst { it is SectionHeaderListModel && it.title == ACCOUNT_TITLE }
        val accountRow = signedIn[accountHeader + 1] as LabelValueListModel
        assertEquals(SampleStringId.SETTINGS_ACCOUNT_SIGNED_IN_AS.toString(), accountRow.label)
        assertEquals(ADA.username, accountRow.value)
        assertEquals(SageAction.Noop, accountRow.clickAction)
        assertEquals(
            ButtonListModel(
                label = SampleStringId.SETTINGS_ACCOUNT_SIGN_OUT.toString(),
                clickAction = SettingsAction.SignOutClicked,
                dataId = SampleStringId.SETTINGS_ACCOUNT_SIGN_OUT.name.hashCode().toLong(),
            ),
            signedIn[accountHeader + 2],
        )
    }

    @Test
    fun `font dropdown lists every choice in enum order and selects the current one`() {
        val dropdown = fontDropdown(items(SettingsState(fontChoice = FontChoice.INTER)))

        assertEquals(
            listOf(
                SampleStringId.SETTINGS_FONT_STANDARD.toString(),
                SampleStringId.SETTINGS_FONT_INTER.toString(),
            ),
            dropdown.options.map { it.first },
        )
        assertEquals(FontChoice.INTER.ordinal, dropdown.selectedPosition)
    }

    @Test
    fun `delay dropdown lists every duration in enum order and selects the current one`() {
        val dropdown = delayDropdown(items(SettingsState(simulateDelay = SimulateDelay.TWO_SECONDS)))

        assertEquals(
            listOf(
                SampleStringId.SETTINGS_DELAY_NONE.toString(),
                SampleStringId.SETTINGS_DELAY_ONE_SECOND.toString(),
                SampleStringId.SETTINGS_DELAY_TWO_SECONDS.toString(),
                SampleStringId.SETTINGS_DELAY_FIVE_SECONDS.toString(),
            ),
            dropdown.options.map { it.first },
        )
        assertEquals(SimulateDelay.TWO_SECONDS.ordinal, dropdown.selectedPosition)
    }

    @Test
    fun `animation scale dropdown lists every multiplier in enum order and selects the current one`() {
        val dropdown = animationScaleDropdown(items(SettingsState(animationScale = AnimationScale.TWO_X)))

        assertEquals(
            listOf(
                SampleStringId.SETTINGS_ANIMATION_SCALE_ONE_X.toString(),
                SampleStringId.SETTINGS_ANIMATION_SCALE_TWO_X.toString(),
                SampleStringId.SETTINGS_ANIMATION_SCALE_THREE_X.toString(),
                SampleStringId.SETTINGS_ANIMATION_SCALE_FIVE_X.toString(),
            ),
            dropdown.options.map { it.first },
        )
        assertEquals(AnimationScale.TWO_X.ordinal, dropdown.selectedPosition)
    }

    @Test
    fun `demo outcome dropdown lists every outcome in enum order and selects the current one`() {
        val dropdown = demoOutcomeDropdown(items(SettingsState(demoOutcome = DemoOutcome.ERROR)))

        assertEquals(
            listOf(
                SampleStringId.SETTINGS_DEMO_OUTCOME_CONTENT.toString(),
                SampleStringId.SETTINGS_DEMO_OUTCOME_EMPTY.toString(),
                SampleStringId.SETTINGS_DEMO_OUTCOME_ERROR.toString(),
            ),
            dropdown.options.map { it.first },
        )
        assertEquals(DemoOutcome.ERROR.ordinal, dropdown.selectedPosition)
    }

    @Test
    fun `option rows carry the typed selection action`() {
        val state = SettingsState()
        val font = fontDropdown(items(state))
        val delay = delayDropdown(items(state))
        val animationScale = animationScaleDropdown(items(state))
        val outcome = demoOutcomeDropdown(items(state))

        assertEquals(
            FontChoice.entries.map { SettingsAction.FontChoiceSelected(it) },
            font.options.map { it.second.clickAction() },
        )
        assertEquals(
            SimulateDelay.entries.map { SettingsAction.SimulateDelaySelected(it) },
            delay.options.map { it.second.clickAction() },
        )
        assertEquals(
            AnimationScale.entries.map { SettingsAction.AnimationScaleSelected(it) },
            animationScale.options.map { it.second.clickAction() },
        )
        assertEquals(
            DemoOutcome.entries.map { SettingsAction.DemoOutcomeSelected(it) },
            outcome.options.map { it.second.clickAction() },
        )
    }

    @Test
    fun `an app dropdown expands through SAGE's shared expansion action`() {
        val dropdown = fontDropdown(items(SettingsState(), expandedDropdownId = FONT_SETTING_ID))

        assertTrue(dropdown.expanded)
        assertEquals(
            SageSettingsAction.DropdownExpandClicked(FONT_SETTING_ID),
            dropdown.onExpandClicked,
        )
        assertFalse(delayDropdown(items(SettingsState(), expandedDropdownId = FONT_SETTING_ID)).expanded)
        assertFalse(
            delayDropdown(
                items(SettingsState(), expandedDropdownId = "sage.settings.theme"),
            ).expanded,
        )
    }

    @Test
    fun `home shows same content toggle is captioned and carries the toggle action`() {
        val on = homeShowsSameContentToggle(items(SettingsState()))
        assertEquals(true, on.checked)
        assertEquals(
            SampleStringId.SETTINGS_LABEL_HOME_SHOWS_SAME_CONTENT.toString(),
            on.name,
        )
        assertEquals(
            SampleStringId.SETTINGS_CAPTION_HOME_SHOWS_SAME_CONTENT.toString(),
            on.caption,
        )
        assertEquals(SettingsAction.HomeShowsSameContentToggled, on.clickAction)

        val off = homeShowsSameContentToggle(
            items(SettingsState(homeShowsSameContent = false)),
        )
        assertEquals(false, off.checked)
    }

    @Test
    fun `reset demo data row has a stable id, captioned text and the reset action`() {
        val row = resetDemoDataRow(items(SettingsState()))

        assertEquals(
            SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.name.hashCode().toLong(),
            row.dataId,
        )
        assertEquals(
            SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.toString(),
            row.name,
        )
        assertEquals(
            SampleStringId.SETTINGS_CAPTION_RESET_DEMO_DATA.toString(),
            row.caption,
        )
        assertEquals(SettingsAction.ResetDemoDataClicked, row.clickAction)
    }

    @Test
    fun `a pending reset replaces the action row with inline progress`() {
        val operationName = SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.toString()
        val items = items(SettingsState(resetStatus = LCE.Loading(operationName)))

        val loading = items.filterIsInstance<LoadingItemListModel>().single()
        assertEquals(LoadingType.TEXT_CAPTION, loading.loadingType)
        assertEquals(operationName, loading.loadOperationName)
        assertTrue(
            items.none {
                it is NameCaptionListModel &&
                    it.name == SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.toString()
            },
        )
    }

    @Test
    fun `a finished reset leaves the action row actionable`() {
        listOf(
            LCE.Uninitialized,
            LCE.Content(Unit),
            LCE.Error(SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.toString(), IllegalStateException()),
        ).forEach { status ->
            val items = items(SettingsState(resetStatus = status))

            assertEquals(
                SettingsAction.ResetDemoDataClicked,
                resetDemoDataRow(items).clickAction,
            )
            assertTrue(items.none { it is LoadingItemListModel })
        }
    }

    @Test
    fun `component library is contributed in SAGE's Developer section`() {
        val visible = items(SettingsState(), developerVisible = true)
            .filterIsInstance<NameCaptionListModel>()
            .single { it.name == SageSettingsStringId.LABEL_COMPONENT_LIBRARY.toString() }
        assertEquals(SageSettingsStringId.LABEL_COMPONENT_LIBRARY.toString(), visible.name)
        assertEquals(SageSettingsAction.ComponentLibraryClicked, visible.clickAction)

        val hidden = items(SettingsState(), developerVisible = false)
        assertTrue(
            hidden.none {
                it is NameCaptionListModel &&
                    it.name == SageSettingsStringId.LABEL_COMPONENT_LIBRARY.toString()
            },
        )
        assertTrue(
            hidden.none {
                it is SectionHeaderListModel &&
                    it.title == SageSettingsStringId.SECTION_DEVELOPER.toString()
            },
        )
    }

    @Test
    fun `the contribution has no duplicate row ids in the rendered list`() {
        val state = state(
            SettingsState(signedInUser = ADA),
            developerVisible = true,
            listItemOverlay = false,
            appInfo = testAppInfo(buildTimeMs = 1_700_000_000_000L),
        )
        val actual = state.toActual(FakeStringProvider.ids())

        assertEquals(state.toListItems(FakeStringProvider.ids()), actual.listItems)
        assertTrue(actual.listItems.none { it is net.sigmabeta.sage.components.ErrorStateListModel })
    }

    private fun items(
        appState: SettingsState = SettingsState(),
        expandedDropdownId: String? = null,
        developerVisible: Boolean = false,
    ): List<ListModel> = state(appState, expandedDropdownId, developerVisible)
        .toListItems(FakeStringProvider.ids())

    private fun state(
        appState: SettingsState = SettingsState(),
        expandedDropdownId: String? = null,
        developerVisible: Boolean = false,
        listItemOverlay: Boolean? = false,
        appInfo: AppInfo = testAppInfo(buildTimeMs = 1_700_000_000_000L),
        themeMode: ThemeMode = ThemeMode.DEFAULT,
    ): SageSettingsState<SettingsState> = SageSettingsState(
        appState = appState,
        contributionOf = sampleSettingsContribution,
        themeMode = themeMode,
        listItemOverlay = listItemOverlay,
        developerVisible = developerVisible,
        expandedDropdownId = expandedDropdownId,
        appInfo = appInfo,
    )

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

    private fun ListModel.clickAction(): SageAction = when (this) {
        is SingleTextListModel -> clickAction
        else -> error("unexpected option model: $this")
    }

    private companion object {
        val ADA = User(id = "user-ada", username = "ada")
        val ACCOUNT_TITLE = SampleStringId.SETTINGS_ACCOUNT_SECTION.toString()
        val FONT_SETTING_ID = SampleStringId.SETTINGS_LABEL_FONT.name
    }
}
