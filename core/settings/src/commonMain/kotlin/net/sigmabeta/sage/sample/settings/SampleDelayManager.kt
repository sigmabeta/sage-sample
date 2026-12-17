package net.sigmabeta.sage.sample.settings

import net.sigmabeta.sage.list.DelayManager

/**
 * SAGE's debug-delay seam, as the sample supplies it.
 *
 * SAGE's [DelayManager] gates a background load with [shouldDelay] and takes its duration from
 * [delayMillis] (five seconds by default). The sample's Settings screen lets the user choose none,
 * one, two or five seconds, so [SettingsDelayManager] overrides [delayMillis] and this interface
 * derives [shouldDelay] from whether the chosen duration is positive.
 */
interface SampleDelayManager : DelayManager {
    override fun shouldDelay(): Boolean = delayMillis() > 0L
}
