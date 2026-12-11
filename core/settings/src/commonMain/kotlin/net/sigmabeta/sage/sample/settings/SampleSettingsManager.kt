package net.sigmabeta.sage.sample.settings

import kotlinx.coroutines.flow.StateFlow
import net.sigmabeta.sage.settings.ThemeMode

/**
 * The app's persisted preferences, observable as state.
 *
 * [StateFlow] rather than a plain `Flow` because consumers read the current value without a
 * collector: the composition roots apply the theme and font, and [SettingsDelayManager] reads the
 * delay when a screen kicks off a background load.
 */
interface SampleSettingsManager {
    val themeMode: StateFlow<ThemeMode>
    val fontChoice: StateFlow<FontChoice>
    val simulateDelay: StateFlow<SimulateDelay>

    /**
     * How much slower screen-level animation runs. The shell provides it as the renderers'
     * `LocalAnimationScale`, so a change applies to the next transition without an app restart.
     */
    val animationScale: StateFlow<AnimationScale>

    /**
     * When true, Home renders one stable instance of every registered module in priority order,
     * so every visit shows the same rows in the same order. Off gives a fresh randomized plan
     * with 2–10 instances per visit.
     */
    val homeShowsSameContent: StateFlow<Boolean>

    /**
     * Which terminal outcome the sample's generated demo sources should produce. Read at call
     * time by the datasources, so changing it affects the next load without an app restart.
     */
    val demoOutcome: StateFlow<DemoOutcome>

    fun setThemeMode(mode: ThemeMode)
    fun setFontChoice(choice: FontChoice)
    fun setSimulateDelay(delay: SimulateDelay)
    fun setAnimationScale(scale: AnimationScale)
    fun setHomeShowsSameContent(showSameContent: Boolean)
    fun setDemoOutcome(outcome: DemoOutcome)
}

/** Default for [SampleSettingsManager.homeShowsSameContent]: show the stable plan each visit. */
const val DEFAULT_HOME_SHOWS_SAME_CONTENT = true
