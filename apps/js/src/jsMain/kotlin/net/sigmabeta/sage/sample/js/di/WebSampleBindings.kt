package net.sigmabeta.sage.sample.js.di

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.browser.window
import kotlinx.serialization.json.Json
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.ConsoleHatchet
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.sample.js.WebBuildInfo
import net.sigmabeta.sage.sample.nav.SampleRoute
import net.sigmabeta.sage.sample.repository.remote.RemoteSessionState
import net.sigmabeta.sage.sample.repository.remote.SampleApiClient
import net.sigmabeta.sage.sample.ui.shell.decodeShellTarget
import net.sigmabeta.sage.sample.ui.shell.encodeShellTarget
import net.sigmabeta.sage.sample.ui.shell.toShellTarget
import net.sigmabeta.sage.storage.common.LocalStorageStorage
import net.sigmabeta.sage.storage.common.Storage
import net.sigmabeta.sage.ui.tabshell.ShellTarget
import net.sigmabeta.sage.webshell.BrowserHistoryBridge
import net.sigmabeta.sage.webshell.BrowserNavigation
import net.sigmabeta.sage.webshell.WindowHistory

/**
 * Browser implementations of SAGE's platform seams.
 *
 * The twin of `JvmSampleBindings`/`SampleBindings`: the graph, features and repository interfaces
 * are shared, and this container supplies what only a browser can. The remote repository
 * implementations in `:core:repository:remote` are discovered from this module's dependencies, so
 * there is no per-repository provider here.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object WebSampleBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideHatchet(): Hatchet = ConsoleHatchet("SageSample")

    /** Version info shown in Settings' About section. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideAppInfo(): AppInfo = AppInfo(
        isDebug = false,
        versionName = WebBuildInfo.VERSION_NAME,
        versionCode = WebBuildInfo.VERSION_CODE,
        buildTimeMs = WebBuildInfo.BUILD_TIME_MS,
        buildBranch = WebBuildInfo.BUILD_BRANCH,
    )

    /** Settings persist in `window.localStorage`, so they survive reloads and sync across tabs. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideStorage(): Storage = LocalStorageStorage()

    @Provides
    @SingleIn(AppScope::class)
    fun provideHttpClient(): HttpClient = HttpClient(Js) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    /**
     * The API lives on the page's origin, and only there: the Session is an HttpOnly, `SameSite=Lax`
     * cookie that same-origin requests carry. [session] is where a content call's 401 sends the
     * client to Signed out.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun provideApiClient(httpClient: HttpClient, session: RemoteSessionState): SampleApiClient =
        SampleApiClient(httpClient, window.location.origin, session)

    @Provides
    @SingleIn(AppScope::class)
    fun provideBrowserNavigation(): BrowserNavigation<ShellTarget> = BrowserHistoryBridge(
        history = WindowHistory(),
        stateTag = "sagesample",
        encode = ::encodeShellTarget,
        decode = ::decodeShellTarget,
        fallback = SampleRoute.HOME.toShellTarget(),
    )
}
