package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryScreen

/** The name a `screen_view` gives this destination. It has no argument, so a content id can't be sent. */
internal val SampleDestination.telemetryScreen: SampleTelemetryScreen
    get() = when (this) {
        SampleDestination.HOME -> SampleTelemetryScreen.Home
        SampleDestination.BROWSE -> SampleTelemetryScreen.Browse
        SampleDestination.SEARCH -> SampleTelemetryScreen.Search
        SampleDestination.LIST_ITEMS -> SampleTelemetryScreen.ListItems
        SampleDestination.LIST_ITEMS_WITH_IMAGES -> SampleTelemetryScreen.ListItemsWithImages
        SampleDestination.GRID_OF_IMAGES -> SampleTelemetryScreen.GridOfImages
        SampleDestination.CONTENT_DETAIL -> SampleTelemetryScreen.ContentDetail
        SampleDestination.SETTINGS -> SampleTelemetryScreen.Settings
        SampleDestination.COMPONENT_LIBRARY -> SampleTelemetryScreen.ComponentLibrary
    }
