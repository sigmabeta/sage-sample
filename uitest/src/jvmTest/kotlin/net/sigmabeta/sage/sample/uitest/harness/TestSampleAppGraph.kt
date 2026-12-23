package net.sigmabeta.sage.sample.uitest.harness

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.coroutines.bindings.AppScopeBindings
import net.sigmabeta.sage.coroutines.bindings.JvmDispatcherBindings
import net.sigmabeta.sage.debug.ListItemOverlayProvider
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.logging.JvmHatchet
import net.sigmabeta.sage.sample.identity.fake.FakeIdentityRepository
import net.sigmabeta.sage.sample.repository.FavoritesRepository
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.repository.IdentityState
import net.sigmabeta.sage.sample.repository.SignInOutcome
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.repository.cache.CachedFavoritesRepository
import net.sigmabeta.sage.sample.repository.demo.DemoFavoritesRepository
import net.sigmabeta.sage.sample.repository.demo.DemoIdentityBindings
import net.sigmabeta.sage.sample.repository.demo.DemoIdentityRepository
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.sample.telemetry.ScreenViewRecorder
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryPlatform
import net.sigmabeta.sage.storage.common.Storage
import net.sigmabeta.sage.telemetry.StoredTelemetryConsentBindings
import net.sigmabeta.sage.telemetry.TelemetryBindings
import net.sigmabeta.sage.telemetry.TelemetryConsent
import net.sigmabeta.sage.telemetry.TelemetryDevice
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.telemetry.TelemetryPlatform
import net.sigmabeta.sage.telemetry.TelemetryReporter
import net.sigmabeta.sage.testing.FakeStorage
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.viewmodel.factory.ViewModelFactoryBindings
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

/**
 * The app graph the UI specs run the real shell over: the desktop app's graph with its
 * platform and persistence seams replaced by in-memory fakes.
 *
 * Everything a feature contributes to [AppScope] (its ViewModels, the settings managers, the demo
 * content sources) is the real code. The three contributions that need the Room database (the
 * identity source and the favorites store) are excluded and bound in [TestSampleBindings] instead,
 * so no test touches a file and the Session starts signed in.
 *
 * A fresh graph per test keeps the specs independent: nothing a test changes reaches the next one.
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
        TestSampleBindings::class,
    ],
    excludes = [
        DemoIdentityBindings::class,
        DemoIdentityRepository::class,
        DemoFavoritesRepository::class,
    ],
)
interface TestSampleAppGraph : ViewModelGraph {
    val settingsManager: SampleSettingsManager
    val generalSettingsManager: GeneralSettingsManager
    val debugSettingsManager: DebugSettingsManager
    val listItemOverlayProvider: ListItemOverlayProvider
    val stringProvider: StringProvider
    val identityRepository: IdentityRepository
    val screenViewRecorder: ScreenViewRecorder
    val hatchet: Hatchet
    val telemetryReporter: TelemetryReporter
    val telemetryConsent: TelemetryConsent

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides telemetryPlatform: SampleTelemetryPlatform): TestSampleAppGraph
    }
}

/**
 * A new, independent graph. It sends no Telemetry unless given an [endpoint], and then through [httpClient] once the
 * spec starts the graph's reporter.
 */
fun createTestSampleAppGraph(
    endpoint: TelemetryEndpoint = TelemetryEndpoint(url = "", token = ""),
    httpClient: () -> HttpClient = { error("A silent graph makes no client") },
): TestSampleAppGraph = createGraphFactory<TestSampleAppGraph.Factory>().create(
    SampleTelemetryPlatform(
        endpoint = endpoint,
        device = TelemetryDevice(TelemetryPlatform.DESKTOP, osVersion = "", modelIdentifier = "", abi = ""),
        httpClient = httpClient,
        fileSystem = FakeFileSystem(),
        queuePath = "/telemetry/queue.jsonl".toPath(),
    ),
)

/**
 * An [IdentityRepository] that is already signed in as [user], so the shell opens on its tabs rather
 * than Login. Signing in again accepts any credentials; signing out works as the real one.
 */
private fun signedInIdentity(user: User = User(id = "user-1", username = "demo")): IdentityRepository =
    FakeIdentityRepository(initial = IdentityState.SignedIn(user), outcome = SignInOutcome.Accepted(user))

/** The fakes and fixed values behind the seams the apps bind themselves. */
@BindingContainer
object TestSampleBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideHatchet(): Hatchet = JvmHatchet(HATCHET_TAG)

    @Provides
    @SingleIn(AppScope::class)
    fun provideAppInfo(): AppInfo = AppInfo(
        isDebug = true,
        versionName = "uitest",
        versionCode = 1,
        buildTimeMs = 0L,
        buildBranch = "uitest",
    )

    /** Settings start at their defaults, which include no simulated load delay. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideStorage(): Storage = FakeStorage()

    @Provides
    @SingleIn(AppScope::class)
    fun provideIdentityRepository(): IdentityRepository = signedInIdentity()

    /** The real User-keyed cache, over an in-memory source instead of the database. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideFavoritesRepository(identity: IdentityRepository, scope: CoroutineScope): FavoritesRepository =
        CachedFavoritesRepository(identity, InMemoryFavoritesSource(), scope)

    private const val HATCHET_TAG = "SampleUiTest"
}
