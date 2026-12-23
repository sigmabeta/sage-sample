package net.sigmabeta.sage.sample.js.di

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.coroutines.CoroutineScope
import net.sigmabeta.sage.coroutines.bindings.AllDefaultDispatcherBindings
import net.sigmabeta.sage.coroutines.bindings.AppScopeBindings
import net.sigmabeta.sage.debug.ListItemOverlayProvider
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.sample.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.telemetry.StoredTelemetryConsentBindings
import net.sigmabeta.sage.telemetry.TelemetryBindings
import net.sigmabeta.sage.telemetry.TelemetryConsent
import net.sigmabeta.sage.telemetry.TelemetryReporter
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.tabshell.ShellTarget
import net.sigmabeta.sage.viewmodel.factory.ViewModelFactoryBindings
import net.sigmabeta.sage.webshell.BrowserNavigation

/**
 * The browser app's dependency graph — the JS twin of `JvmSampleAppGraph` / `SampleAppGraph`.
 *
 * Like the desktop graph it extends [ViewModelGraph], so every feature's `@ContributesIntoMap` view
 * model resolves through `metroViewModel()`. The repository interfaces resolve to the HTTP-backed
 * implementations contributed by `:core:repository:remote`; the demo sources in
 * `:core:repository:demo` are deliberately absent from this graph.
 */
@SingleIn(AppScope::class)
@DependencyGraph(
    AppScope::class,
    bindingContainers = [
        AllDefaultDispatcherBindings::class,
        AppScopeBindings::class,
        ViewModelFactoryBindings::class,
        TelemetryBindings::class,
        StoredTelemetryConsentBindings::class,
    ],
)
interface WebSampleAppGraph : ViewModelGraph {
    /** The composition root reads the persisted app preferences before any screen exists. */
    val settingsManager: SampleSettingsManager

    /** The shared theme mode, collected by the composition root. */
    val generalSettingsManager: GeneralSettingsManager

    /** SAGE's plain debug-settings manager over the browser's storage. */
    val debugSettingsManager: DebugSettingsManager

    /** The effective list-item debug overlay flag collected by the composition root's renderers. */
    val listItemOverlayProvider: ListItemOverlayProvider

    /** Installed into SAGE's `LocalSageStringProvider`; the shared renderers resolve labels through it. */
    val stringProvider: StringProvider

    /** Mirrors routes into the URL bar and drives the shell from Back/Forward. */
    val browserNavigation: BrowserNavigation<ShellTarget>

    /** The client's Session; the Sign-in gate in the shell follows its state. */
    val identityRepository: IdentityRepository

    /** Records which screens are shown; the shell feeds it. */
    val screenViewRecorder: ScreenViewRecorder

    /** Telemetry, which `main` starts, and what it needs to hand over the crashes caught before. */
    val telemetryReporter: TelemetryReporter
    val telemetryConsent: TelemetryConsent
    val appScope: CoroutineScope

    @DependencyGraph.Factory
    fun interface Factory {
        /** [hatchet] is made by `main`, because the crash listeners need it before the graph exists. */
        fun create(@Provides hatchet: Hatchet): WebSampleAppGraph
    }
}
