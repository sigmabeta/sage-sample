package net.sigmabeta.sage.sample.di

import android.app.Application
import android.content.Context
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.crash.CrashBindings
import net.sigmabeta.sage.crash.ExitInfoCrashBindings
import net.sigmabeta.sage.debug.ListItemOverlayProvider
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryLaunch
import net.sigmabeta.sage.sample.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.telemetry.StoredTelemetryConsentBindings
import net.sigmabeta.sage.telemetry.TelemetryBindings
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.viewmodel.factory.ViewModelFactoryBindings

/**
 * The application-wide dependency graph.
 *
 * SAGE no longer ships Hilt: `@DependencyGraph(AppScope::class)` is the entry point, and every
 * sage module + app module contributes bindings to this same scope with
 * `@ContributesTo(AppScope::class)` / `@BindingContainer`.
 *
 * Extending [ViewModelGraph] adds Metro's ViewModel multibinding map, so each feature contributes
 * its view model (`@ContributesIntoMap` + `@ViewModelKey`) and screens resolve it with
 * `metroViewModel<...>()`. The graph therefore needs no accessor per screen — only
 * `metroViewModelFactory` (bound by SAGE's opt-in `ViewModelFactoryBindings`, listed in
 * `bindingContainers`), which MainActivity installs via `LocalMetroViewModelFactory`.
 *
 * [SampleTelemetryLaunch] adds what [net.sigmabeta.sage.sample.SampleApplication] starts Telemetry and crash
 * reporting with.
 */
@SingleIn(AppScope::class)
@DependencyGraph(
    AppScope::class,
    bindingContainers = [
        ViewModelFactoryBindings::class,
        TelemetryBindings::class,
        StoredTelemetryConsentBindings::class,
        CrashBindings::class,
        ExitInfoCrashBindings::class,
    ],
)
interface SampleAppGraph :
    ViewModelGraph,
    SampleTelemetryLaunch {
    /**
     * The composition root reads the persisted theme from this app-scoped manager before any
     * screen exists, so it is a graph accessor rather than a per-screen view model.
     */
    val settingsManager: SampleSettingsManager

    /** The shared theme mode, collected by the composition root and the system bars. */
    val generalSettingsManager: GeneralSettingsManager

    /** SAGE's plain debug-settings manager over the app's storage. */
    val debugSettingsManager: DebugSettingsManager

    /** The effective list-item debug overlay flag collected by the composition root's renderers. */
    val listItemOverlayProvider: ListItemOverlayProvider

    /**
     * The composition root installs this app-scoped provider through
     * [net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText] — a thin wrapper over SAGE's
     * `ProvideSageRenderers` — so the shared component renderers can resolve accessibility labels
     * without reaching into DI.
     */
    val stringProvider: StringProvider

    /**
     * The Sign-in gate reads the identity state at the composition root before any screen exists,
     * so the app-scoped repository is a graph accessor rather than a per-screen view model.
     */
    val identityRepository: IdentityRepository

    /** Records which screens are shown; the shell feeds it. */
    val screenViewRecorder: ScreenViewRecorder

    /** The app's logger; its errors are counted in Telemetry. */
    val hatchet: Hatchet

    /**
     * Contributed modules that take a `Context` (strings, storage) get the application
     * context from this binding. With a single app-scope graph there is no qualifier to
     * disambiguate — Metro matches `Context` directly.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun provideAppContext(application: Application): Context = application

    @DependencyGraph.Factory
    fun interface Factory {
        /**
         * [appInfo] and [telemetryEndpoint] are read from the installed package and its assets. A blank endpoint
         * sends nothing.
         */
        fun create(
            @Provides application: Application,
            @Provides appInfo: AppInfo,
            @Provides telemetryEndpoint: TelemetryEndpoint,
        ): SampleAppGraph
    }
}
