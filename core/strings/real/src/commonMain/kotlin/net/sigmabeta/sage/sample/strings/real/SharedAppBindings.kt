package net.sigmabeta.sage.sample.strings.real

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.NoopAnalytics
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.ui.StringProvider

/**
 * The bindings every app graph (Android, desktop, browser and the UI-spec graph) needs in the same
 * form, contributed to [AppScope] once.
 *
 * Only what is identical on every platform lives here. Each app still binds its own [Hatchet]
 * (a different logger per platform), its `AppInfo` (build metadata) and its storage.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object SharedAppBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideStringProvider(): StringProvider = SampleStringProvider

    /** The sample reports nothing anywhere; analytics calls go to the log through [hatchet]. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideAnalytics(hatchet: Hatchet): Analytics = NoopAnalytics(hatchet)
}
