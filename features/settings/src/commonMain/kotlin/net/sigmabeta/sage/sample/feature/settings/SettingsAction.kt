package net.sigmabeta.sage.sample.feature.settings

import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.sample.settings.AnimationScale
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SimulateDelay

/**
 * Settings' app-row actions.
 *
 * The shared dropdown state and the Theme, Component library and developer rows use SAGE's
 * `SageSettingsAction`s; these actions carry the selection or toggle from the sample's own rows.
 */
sealed class SettingsAction : SageAction() {
    data class FontChoiceSelected(val choice: FontChoice) : SettingsAction()
    data class SimulateDelaySelected(val delay: SimulateDelay) : SettingsAction()
    data class AnimationScaleSelected(val scale: AnimationScale) : SettingsAction()
    data class DemoOutcomeSelected(val outcome: DemoOutcome) : SettingsAction()
    data object HomeShowsSameContentToggled : SettingsAction()
    data object ResetDemoDataClicked : SettingsAction()

    /** The Account section's Sign out button; no confirmation. */
    data object SignOutClicked : SettingsAction()
}
