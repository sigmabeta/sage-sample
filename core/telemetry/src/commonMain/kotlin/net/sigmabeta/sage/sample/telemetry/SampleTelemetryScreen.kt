package net.sigmabeta.sage.sample.telemetry

/**
 * Every screen a `screen_view` or `search_performed` **Event** can name. SAGE sends an entry's simple
 * class name, so these names are the wire names: renaming one splits its history.
 *
 * Separate from the shell's Voyager screens so that a feature can name its own screen, and so that nothing
 * passed to Telemetry carries an argument: Content detail is one entry, whatever it shows.
 */
sealed interface SampleTelemetryScreen {
    data object Home : SampleTelemetryScreen
    data object Browse : SampleTelemetryScreen
    data object Search : SampleTelemetryScreen
    data object ListItems : SampleTelemetryScreen
    data object ListItemsWithImages : SampleTelemetryScreen
    data object GridOfImages : SampleTelemetryScreen
    data object ContentDetail : SampleTelemetryScreen
    data object Settings : SampleTelemetryScreen
    data object ComponentLibrary : SampleTelemetryScreen
    data object Login : SampleTelemetryScreen
}
