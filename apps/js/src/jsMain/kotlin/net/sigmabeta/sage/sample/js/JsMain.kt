@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package net.sigmabeta.sage.sample.js

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeViewport
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.browser.document
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import net.sigmabeta.sage.logging.ConsoleHatchet
import net.sigmabeta.sage.sample.js.di.WebSampleAppGraph
import net.sigmabeta.sage.sample.js.ui.WebPlatformBack
import net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText
import net.sigmabeta.sage.sample.ui.shell.SampleApp
import net.sigmabeta.sage.telemetry.PendingCrashes
import net.sigmabeta.sage.telemetry.TelemetryErrorForwarder
import net.sigmabeta.sage.telemetry.TelemetryHatchet
import net.sigmabeta.sage.telemetry.installBrowserCrashListeners
import net.sigmabeta.sage.ui.composables.subs.LocalForceFakeImages
import net.sigmabeta.sage.ui.keyboardfocus.arrowKeyFocus
import net.sigmabeta.sage.ui.tabshell.LocalShellPlatformBack
import net.sigmabeta.sage.webshell.installEscapeListener
import net.sigmabeta.sage.webshell.removeSplashElement

/**
 * Browser entry point. Mirrors `apps/jvm`'s `main` and Android's `MainActivity.onCreate`: build the
 * app-scoped graph once, start Telemetry and its crash listeners, install the graph's ViewModel factory and strings,
 * then mount the shared shell in a [ComposeViewport].
 *
 * The web client is a release-shaped client: the server owns the data and the generated artwork is
 * drawn directly (not fetched through Coil), so the app only supplies browser seams.
 */
fun main() {
    val errorForwarder = TelemetryErrorForwarder()
    val hatchet = TelemetryHatchet(ConsoleHatchet("SageSample"), errorForwarder)
    val crashes = PendingCrashes()
    // Before the graph, so that a failing start is reported too.
    installBrowserCrashListeners(crashes, hatchet)

    val graph = createGraphFactory<WebSampleAppGraph.Factory>().create(hatchet)
    val telemetry = graph.telemetryReporter.telemetry
    graph.telemetryReporter.start()
    errorForwarder.attach(telemetry)
    graph.appScope.launch { crashes.attach(telemetry, graph.telemetryConsent) }

    val backKeys = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    // Escape is Back, except while typing in an input or textarea.
    installEscapeListener { backKeys.tryEmit(Unit) }
    val platformBack = WebPlatformBack(backKeys)

    removeSplashElement()

    ComposeViewport(document.body!!) {
        CompositionLocalProvider(
            LocalMetroViewModelFactory provides graph.metroViewModelFactory,
            LocalShellPlatformBack provides platformBack,
            // The sample's images are generated gradients. Drawing them directly is the same path
            // previews use, and it avoids needing a Coil fetcher for `generated://` on the web.
            LocalForceFakeImages provides true,
        ) {
            ProvideSampleText(
                stringProvider = graph.stringProvider,
                overlayProvider = graph.listItemOverlayProvider,
            ) {
                // Compose for Web only wires Tab/Shift-Tab; arrow keys move focus like a D-pad, as
                // the desktop and Android builds do.
                Box(modifier = Modifier.fillMaxSize().arrowKeyFocus()) {
                    SampleApp(
                        identityRepository = graph.identityRepository,
                        screenViews = graph.screenViewRecorder,
                        settingsManager = graph.settingsManager,
                        generalSettingsManager = graph.generalSettingsManager,
                        browserNavigation = graph.browserNavigation,
                    )
                }
            }
        }
    }
}
