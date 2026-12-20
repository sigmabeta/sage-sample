package net.sigmabeta.sage.sample.feature.settings

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.settings.AnimationScale
import net.sigmabeta.sage.sample.settings.DEFAULT_HOME_SHOWS_SAME_CONTENT
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SimulateDelay

/**
 * The app state behind the shared SAGE settings screen.
 *
 * SAGE's `SageSettingsState` owns the screen title, the shared theme, developer visibility, the
 * expanded dropdown and the About/Developer standard rows; this state carries the sample's own
 * preferences, the account state and the reset action's progress. [sampleSettingsContribution]
 * turns it into the rows and sections SAGE renders around its standard rows.
 */
data class SettingsState(
    val fontChoice: FontChoice = FontChoice.DEFAULT,
    val simulateDelay: SimulateDelay = SimulateDelay.DEFAULT,
    val animationScale: AnimationScale = AnimationScale.DEFAULT,
    val demoOutcome: DemoOutcome = DemoOutcome.DEFAULT,
    val homeShowsSameContent: Boolean = DEFAULT_HOME_SHOWS_SAME_CONTENT,
    /** Progress of the "Reset demo data" action; the row shows inline progress while loading. */
    val resetStatus: LCE<Unit> = LCE.Uninitialized,
    /** The signed-in User; the Account section is shown only while there is one. */
    val signedInUser: User? = null,
)
