package net.sigmabeta.sage.sample.settings

import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.storage.common.Storage
import net.sigmabeta.sage.storage.common.booleanFlow
import net.sigmabeta.sage.storage.common.enumFlow
import net.sigmabeta.sage.storage.common.saveBoolean
import net.sigmabeta.sage.storage.common.saveEnum

/**
 * [SampleSettingsManager] over SAGE's key-value [Storage] seam.
 *
 * Each preference is one string key. Enum-backed preferences go through SAGE's `enumFlow` and
 * `saveEnum` (stored as the entry's name) and the boolean flag through `booleanFlow` and
 * `saveBoolean`; missing or unrecognised values fall back to the preference's default instead of
 * failing the screen. The keys are the sample's own and must not change, or users' choices reset.
 *
 * The theme moved to SAGE's shared settings managers under `setting.general.theme`; the legacy
 * `setting.appearance.theme` value is copied there once when the new key is unset, so an existing
 * user's theme survives the upgrade without overriding a choice made in the shared screen.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class StorageSampleSettingsManager(
    private val storage: Storage,
    scope: CoroutineScope,
) : SampleSettingsManager {
    override val fontChoice: StateFlow<FontChoice> = storage
        .enumFlow(KEY_FONT_CHOICE, FontChoice.DEFAULT)
        .stateIn(scope, SharingStarted.Eagerly, FontChoice.DEFAULT)

    override val simulateDelay: StateFlow<SimulateDelay> = storage
        .enumFlow(KEY_SIMULATE_DELAY, SimulateDelay.DEFAULT)
        .stateIn(scope, SharingStarted.Eagerly, SimulateDelay.DEFAULT)

    override val homeShowsSameContent: StateFlow<Boolean> = storage
        .booleanFlow(KEY_HOME_SHOWS_SAME_CONTENT, DEFAULT_HOME_SHOWS_SAME_CONTENT)
        .stateIn(scope, SharingStarted.Eagerly, DEFAULT_HOME_SHOWS_SAME_CONTENT)

    override val animationScale: StateFlow<AnimationScale> = storage
        .enumFlow(KEY_ANIMATION_SCALE, AnimationScale.DEFAULT)
        .stateIn(scope, SharingStarted.Eagerly, AnimationScale.DEFAULT)

    override val demoOutcome: StateFlow<DemoOutcome> = storage
        .enumFlow(KEY_DEMO_OUTCOME, DemoOutcome.DEFAULT)
        .stateIn(scope, SharingStarted.Eagerly, DemoOutcome.DEFAULT)

    init {
        migrateLegacyTheme(scope)
    }

    override fun setFontChoice(choice: FontChoice) =
        storage.saveEnum(KEY_FONT_CHOICE, choice)

    override fun setSimulateDelay(delay: SimulateDelay) =
        storage.saveEnum(KEY_SIMULATE_DELAY, delay)

    override fun setAnimationScale(scale: AnimationScale) =
        storage.saveEnum(KEY_ANIMATION_SCALE, scale)

    override fun setHomeShowsSameContent(showSameContent: Boolean) =
        storage.saveBoolean(KEY_HOME_SHOWS_SAME_CONTENT, showSameContent)

    override fun setDemoOutcome(outcome: DemoOutcome) =
        storage.saveEnum(KEY_DEMO_OUTCOME, outcome)

    private fun migrateLegacyTheme(scope: CoroutineScope) {
        scope.launch {
            if (storage.savedStringFlow(KEY_SHARED_THEME_MODE).first() == null) {
                storage.savedStringFlow(KEY_LEGACY_THEME_MODE).first()?.let { legacy ->
                    storage.saveString(KEY_SHARED_THEME_MODE, legacy)
                }
            }
        }
    }

    internal companion object {
        const val KEY_LEGACY_THEME_MODE = "setting.appearance.theme"
        const val KEY_SHARED_THEME_MODE = "setting.general.theme"
        const val KEY_FONT_CHOICE = "setting.appearance.font"
        const val KEY_SIMULATE_DELAY = "setting.debug.simulate_delay"
        const val KEY_ANIMATION_SCALE = "setting.debug.animation_scale"
        const val KEY_HOME_SHOWS_SAME_CONTENT = "setting.debug.home_shows_same_content"
        const val KEY_DEMO_OUTCOME = "setting.debug.demo_outcome"
    }
}
