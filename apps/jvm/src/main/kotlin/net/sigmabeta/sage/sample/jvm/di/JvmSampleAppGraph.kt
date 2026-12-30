package net.sigmabeta.sage.sample.jvm.di

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.coroutines.bindings.AppScopeBindings
import net.sigmabeta.sage.coroutines.bindings.JvmDispatcherBindings
import net.sigmabeta.sage.crash.CrashBindings
import net.sigmabeta.sage.debug.ListItemOverlayProvider
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryLaunch
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.storage.common.Storage
import net.sigmabeta.sage.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.telemetry.StoredTelemetryConsentBindings
import net.sigmabeta.sage.telemetry.TelemetryBindings
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.viewmodel.factory.ViewModelFactoryBindings

/**
 * The desktop app's dependency graph — the JVM counterpart of the Android `SampleAppGraph`.
 *
 * Extending [ViewModelGraph] gives the graph Metro's ViewModel multibinding map, which every
 * feature populates with `@ContributesIntoMap` + `@ViewModelKey`. Screens resolve their own view
 * model with `metroViewModel<...>()`; this interface needs no accessor per screen.
 *
 * There is no `Context` binding on the desktop side: Android-only seams are replaced by
 * [JvmSampleBindings]. Dispatchers (`Main` is the AWT event queue, hence `kotlinx-coroutines-swing`)
 * and the app `CoroutineScope` (a `SupervisorJob`) come from SAGE's opt-in binding containers.
 *
 * [SampleTelemetryLaunch] adds what `main` starts Telemetry and crash reporting with.
 */
@SingleIn(AppScope::class)
@DependencyGraph(
    AppScope::class,
    bindingContainers = [
        JvmDispatcherBindings::class,
        AppScopeBindings::class,
        ViewModelFactoryBindings::class,
        TelemetryBindings::class,
        StoredTelemetryConsentBindings::class,
        CrashBindings::class,
    ],
)
interface JvmSampleAppGraph :
    ViewModelGraph,
    SampleTelemetryLaunch {
    /**
     * The composition root reads the persisted theme from this app-scoped manager before any
     * screen exists, so it is a graph accessor rather than a per-screen view model.
     */
    val settingsManager: SampleSettingsManager

    /** The shared theme mode, collected by the composition root. */
    val generalSettingsManager: GeneralSettingsManager

    /** SAGE's plain debug-settings manager over the app's storage. */
    val debugSettingsManager: DebugSettingsManager

    /** The effective list-item debug overlay flag collected by the composition root's renderers. */
    val listItemOverlayProvider: ListItemOverlayProvider

    /**
     * Installed through [net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText] at the
     * composition root so the shared component renderers can resolve their accessibility labels.
     */
    val stringProvider: StringProvider

    /**
     * Read by the composition root before the window opens: the size and position the window was
     * closed with are startup state, not a screen's. The settings managers resolve it on their own.
     */
    val storage: Storage

    /**
     * The Sign-in gate reads the identity state at the composition root before any screen exists,
     * so the app-scoped repository is a graph accessor rather than a per-screen view model.
     */
    val identityRepository: IdentityRepository

    /** Records which screens are shown; the shell feeds it. */
    val screenViewRecorder: ScreenViewRecorder

    /** The app's logger; its errors are counted in Telemetry. */
    val hatchet: Hatchet

    @DependencyGraph.Factory
    fun interface Factory {
        /**
         * [appInfo] is this build's version and branch, and [telemetryEndpoint] is where it sends Telemetry;
         * a blank endpoint sends nothing.
         */
        fun create(
            @Provides appInfo: AppInfo,
            @Provides telemetryEndpoint: TelemetryEndpoint,
        ): JvmSampleAppGraph
    }
}
