package net.sigmabeta.sage.sample.feature.settings

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.components.ButtonListModel
import net.sigmabeta.sage.components.DropdownSettingListModel
import net.sigmabeta.sage.components.LabelValueListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingItemListModel
import net.sigmabeta.sage.components.LoadingType
import net.sigmabeta.sage.components.NameCaptionCheckboxListModel
import net.sigmabeta.sage.components.NameCaptionListModel
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.settings.AnimationScale
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SimulateDelay
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.settings.SageSettingsContext
import net.sigmabeta.sage.ui.settings.SageSettingsContribution
import net.sigmabeta.sage.ui.settings.SageSettingsSection

/**
 * The sample's contribution to the shared settings screen, kept as one stable function instance
 * because `SageSettingsState` compares it by reference.
 *
 * The font dropdown extends SAGE's Appearance section; the Account (while signed in) and
 * Simulation sections are app sections; SAGE owns the Theme, About and Developer rows, including
 * the Component library row enabled by [SageSettingsContribution.componentLibrary]. No app row or
 * section repeats SAGE's reserved visible titles or labels, and every app row uses its own ids
 * outside the `sage.settings.` namespace.
 */
val sampleSettingsContribution: (SageSettingsContext, SettingsState) -> SageSettingsContribution =
    { context, state ->
        SageSettingsContribution(
            appearanceRows = listOf(
                enumDropdown(
                    context = context,
                    labelId = SampleStringId.SETTINGS_LABEL_FONT,
                    selected = state.fontChoice,
                    optionLabelId = { it.labelId() },
                    onSelected = SettingsAction::FontChoiceSelected,
                ),
            ),
            sections = buildList {
                state.signedInUser?.let { user ->
                    add(
                        SageSettingsSection(
                            title = context.stringProvider.getString(
                                SampleStringId.SETTINGS_ACCOUNT_SECTION,
                            ),
                            rows = accountRows(context.stringProvider, user),
                        ),
                    )
                }
                add(
                    SageSettingsSection(
                        title = context.stringProvider.getString(
                            SampleStringId.SETTINGS_SECTION_SIMULATION,
                        ),
                        rows = simulationRows(context, state),
                    ),
                )
            },
            componentLibrary = true,
        )
    }

private fun accountRows(strings: StringProvider, user: User): List<ListModel> = listOf(
    LabelValueListModel(
        label = strings.getString(SampleStringId.SETTINGS_ACCOUNT_SIGNED_IN_AS),
        value = user.username,
        clickAction = SageAction.Noop,
    ),
    ButtonListModel(
        label = strings.getString(SampleStringId.SETTINGS_ACCOUNT_SIGN_OUT),
        clickAction = SettingsAction.SignOutClicked,
        dataId = SampleStringId.SETTINGS_ACCOUNT_SIGN_OUT.name.hashCode().toLong(),
    ),
)

private fun simulationRows(
    context: SageSettingsContext,
    state: SettingsState,
): List<ListModel> = listOf(
    enumDropdown(
        context = context,
        labelId = SampleStringId.SETTINGS_LABEL_SIMULATE_DELAY,
        selected = state.simulateDelay,
        optionLabelId = { it.labelId() },
        onSelected = SettingsAction::SimulateDelaySelected,
    ),
    enumDropdown(
        context = context,
        labelId = SampleStringId.SETTINGS_LABEL_ANIMATION_SCALE,
        selected = state.animationScale,
        optionLabelId = { it.labelId() },
        onSelected = SettingsAction::AnimationScaleSelected,
    ),
    enumDropdown(
        context = context,
        labelId = SampleStringId.SETTINGS_LABEL_DEMO_OUTCOME,
        selected = state.demoOutcome,
        optionLabelId = { it.labelId() },
        onSelected = SettingsAction::DemoOutcomeSelected,
    ),
    homeShowsSameContentToggle(context.stringProvider, state.homeShowsSameContent),
    resetDemoDataRow(context.stringProvider, state.resetStatus),
)

/** One dropdown over every entry of [E]; the row expands while the shared context has its id open. */
private inline fun <reified E : Enum<E>> enumDropdown(
    context: SageSettingsContext,
    labelId: SampleStringId,
    selected: E,
    noinline optionLabelId: (E) -> SampleStringId,
    noinline onSelected: (E) -> SageAction,
): ListModel {
    val settingId = labelId.name
    return DropdownSettingListModel.ofEnum(
        settingId = settingId,
        name = context.stringProvider.getString(labelId),
        selected = selected,
        label = { context.stringProvider.getString(optionLabelId(it)) },
        onSelected = onSelected,
        expanded = context.expandedDropdownId == settingId,
        onExpandClicked = context.expandAction(settingId),
    )
}

private fun homeShowsSameContentToggle(
    stringProvider: StringProvider,
    homeShowsSameContent: Boolean,
): ListModel {
    val settingId = SampleStringId.SETTINGS_LABEL_HOME_SHOWS_SAME_CONTENT.name
    return NameCaptionCheckboxListModel(
        settingId = settingId,
        name = stringProvider.getString(SampleStringId.SETTINGS_LABEL_HOME_SHOWS_SAME_CONTENT),
        caption = stringProvider.getString(
            SampleStringId.SETTINGS_CAPTION_HOME_SHOWS_SAME_CONTENT,
        ),
        checked = homeShowsSameContent,
        clickAction = SettingsAction.HomeShowsSameContentToggled,
    )
}

private fun resetDemoDataRow(
    stringProvider: StringProvider,
    resetStatus: LCE<Unit>,
): ListModel = when (resetStatus) {
    is LCE.Loading -> LoadingItemListModel(
        loadingType = LoadingType.TEXT_CAPTION,
        loadOperationName = resetStatus.operationName,
        loadPositionOffset = 0,
    )

    else -> NameCaptionListModel(
        dataId = SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA.name.hashCode().toLong(),
        name = stringProvider.getString(SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA),
        caption = stringProvider.getString(SampleStringId.SETTINGS_CAPTION_RESET_DEMO_DATA),
        clickAction = SettingsAction.ResetDemoDataClicked,
    )
}

private fun FontChoice.labelId(): SampleStringId = when (this) {
    FontChoice.STANDARD -> SampleStringId.SETTINGS_FONT_STANDARD
    FontChoice.INTER -> SampleStringId.SETTINGS_FONT_INTER
}

private fun SimulateDelay.labelId(): SampleStringId = when (this) {
    SimulateDelay.NONE -> SampleStringId.SETTINGS_DELAY_NONE
    SimulateDelay.ONE_SECOND -> SampleStringId.SETTINGS_DELAY_ONE_SECOND
    SimulateDelay.TWO_SECONDS -> SampleStringId.SETTINGS_DELAY_TWO_SECONDS
    SimulateDelay.FIVE_SECONDS -> SampleStringId.SETTINGS_DELAY_FIVE_SECONDS
}

private fun AnimationScale.labelId(): SampleStringId = when (this) {
    AnimationScale.ONE_X -> SampleStringId.SETTINGS_ANIMATION_SCALE_ONE_X
    AnimationScale.TWO_X -> SampleStringId.SETTINGS_ANIMATION_SCALE_TWO_X
    AnimationScale.THREE_X -> SampleStringId.SETTINGS_ANIMATION_SCALE_THREE_X
    AnimationScale.FIVE_X -> SampleStringId.SETTINGS_ANIMATION_SCALE_FIVE_X
}

private fun DemoOutcome.labelId(): SampleStringId = when (this) {
    DemoOutcome.CONTENT -> SampleStringId.SETTINGS_DEMO_OUTCOME_CONTENT
    DemoOutcome.EMPTY -> SampleStringId.SETTINGS_DEMO_OUTCOME_EMPTY
    DemoOutcome.ERROR -> SampleStringId.SETTINGS_DEMO_OUTCOME_ERROR
}
