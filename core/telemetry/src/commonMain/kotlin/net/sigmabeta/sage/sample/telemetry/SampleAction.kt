package net.sigmabeta.sage.sample.telemetry

import net.sigmabeta.sage.telemetry.TelemetryAction

/** The only actions the sample reports. An action that is not an entry cannot be sent. */
enum class SampleAction(override val wireName: String) : TelemetryAction {
    /** The detail is `on` or `off`, never which item. */
    FAVORITE_TOGGLED("favorite_toggled"),

    /** The detail is `<setting>=<value>`, with a [SampleSetting] and one of its closed set of values. */
    SETTING_CHANGED("setting_changed"),
}

/** The settings a [SampleAction.SETTING_CHANGED] can name, sent in lower case (`simulate_delay`). */
enum class SampleSetting {
    THEME,
    FONT,
    SIMULATE_DELAY,
    ANIMATION_SCALE,
    DEMO_OUTCOME,
    HOME_SHOWS_SAME_CONTENT,
}
