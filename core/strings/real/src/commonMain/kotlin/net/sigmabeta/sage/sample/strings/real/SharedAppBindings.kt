package net.sigmabeta.sage.sample.strings.real

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.ui.StringProvider

/**
 * The bindings every app graph (Android, desktop, browser and the UI-spec graph) needs in the same
 * form, contributed to [AppScope] once.
 *
 * Only what is identical on every platform lives here. Each app still binds its own `Hatchet`
 * (a different logger per platform), its `AppInfo` (build metadata) and its storage. Telemetry's
 * shared bindings, `Analytics` included, are in `:core:telemetry`.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object SharedAppBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideStringProvider(): StringProvider = SampleStringProvider
}
