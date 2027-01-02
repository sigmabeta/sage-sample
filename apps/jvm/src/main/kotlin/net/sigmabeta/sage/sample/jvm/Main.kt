package net.sigmabeta.sage.sample.jvm

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import coil3.SingletonImageLoader
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.flow.MutableSharedFlow
import net.sigmabeta.sage.images.coil.generatedImageLoader
import net.sigmabeta.sage.sample.jvm.di.JvmSampleAppGraph
import net.sigmabeta.sage.sample.jvm.di.JvmSampleBindings
import net.sigmabeta.sage.sample.jvm.ui.SAMPLE_WINDOW_KEYS
import net.sigmabeta.sage.sample.jvm.ui.SAMPLE_WINDOW_SIZE
import net.sigmabeta.sage.sample.nav.SampleDeepLink
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.strings.real.SampleStringProvider
import net.sigmabeta.sage.sample.telemetry.startTelemetry
import net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText
import net.sigmabeta.sage.sample.ui.shell.SampleApp
import net.sigmabeta.sage.sample.ui.shell.toShellTarget
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.ui.desktopwindow.BackKeyHandler
import net.sigmabeta.sage.ui.desktopwindow.CloseSplash
import net.sigmabeta.sage.ui.desktopwindow.rememberPersistedWindowState
import net.sigmabeta.sage.ui.desktopwindow.rememberWindowFocusLifecycleOwner
import net.sigmabeta.sage.ui.desktopwindow.rememberWindowIcon
import net.sigmabeta.sage.ui.keyboardfocus.arrowKeyFocus
import net.sigmabeta.sage.ui.tabshell.DesktopShellPlatformBack
import net.sigmabeta.sage.ui.tabshell.LocalShellPlatformBack
import net.sigmabeta.sage.ui.tabshell.MutableShellDeepLinkSource

/**
 * Desktop entry point: builds the app-scoped Metro graph once, starts Telemetry and crash reporting, and
 * opens the Compose window.
 *
 * Screens resolve their own view models with `metroViewModel()`, so the window only installs the
 * graph's `MetroViewModelFactory`; there is no feature state to hand across the boundary.
 *
 * Escape and Backspace are caught at the window level so they work whenever the window is focused,
 * not only after a focusable child has been clicked. SAGE's `BackKeyHandler` fires once per
 * physical press and emits into [backKeyEvents], which runs the shell's shared Back policy. The
 * arrow keys move focus (`arrowKeyFocus`) the way a D-pad does.
 *
 * The window opens at the size the last run left it: SAGE's `rememberPersistedWindowState` restores it
 * from the graph's `Storage` before the platform window exists.
 *
 * A launch argument such as `sagesample://browse/list-items` opens that route, using the same link
 * parser as Android and the same shell navigation a browser URL drives. Arguments that are not app
 * links are ignored.
 */
fun main(args: Array<String>) {
    val graph = createGraphFactory<JvmSampleAppGraph.Factory>().create(
        appInfo = JvmSampleBindings.desktopAppInfo(),
        telemetryEndpoint = TelemetryEndpoint(TelemetryBuildConfig.URL, TelemetryBuildConfig.TOKEN),
    )
    // Before anything else, so that a failing start is reported too.
    graph.startTelemetry()

    val deepLinks = MutableShellDeepLinkSource(
        args.firstNotNullOfOrNull(SampleDeepLink::routeFor)?.toShellTarget(),
    )

    // Register before any composable resolves the singleton, so AsyncImage requests for
    // `generated://` URLs reach SAGE's :common:images-coil fetcher instead of the default loader.
    SingletonImageLoader.setSafe { context -> generatedImageLoader(context) }

    application {
        val backKeyEvents = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
        val backKeyHandler = remember(backKeyEvents) { BackKeyHandler { backKeyEvents.tryEmit(Unit) } }
        val platformBack = remember(backKeyEvents) { DesktopShellPlatformBack(backKeyEvents) }

        Window(
            onCloseRequest = ::exitApplication,
            title = SampleStringProvider.string(SampleStringId.APP_NAME),
            icon = rememberWindowIcon("icons/sage-sample.png"),
            state = rememberPersistedWindowState(
                storage = graph.storage,
                defaultSize = SAMPLE_WINDOW_SIZE,
                keys = SAMPLE_WINDOW_KEYS,
            ),
            onKeyEvent = backKeyHandler::onKeyEvent,
        ) {
            CloseSplash()
            // A KeyUp can be delivered to another window after focus loss, so held keys are
            // forgotten as soon as this window is unfocused.
            backKeyHandler.TrackWindowFocus()

            val screenLifecycleOwner = rememberWindowFocusLifecycleOwner()

            CompositionLocalProvider(
                LocalMetroViewModelFactory provides graph.metroViewModelFactory,
                LocalShellPlatformBack provides platformBack,
            ) {
                ProvideSampleText(
                    stringProvider = graph.stringProvider,
                    overlayProvider = graph.listItemOverlayProvider,
                ) {
                    Box(Modifier.fillMaxSize().arrowKeyFocus()) {
                        SampleApp(
                            identityRepository = graph.identityRepository,
                            screenViews = graph.screenViewRecorder,
                            settingsManager = graph.settingsManager,
                            generalSettingsManager = graph.generalSettingsManager,
                            interFontFamily = InterFontFamily,
                            screenLifecycleOwner = screenLifecycleOwner,
                            deepLinkSource = deepLinks,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Desktop loads the bundled OTF files from the classpath (`src/main/resources/fonts`) rather than
 * an Android `R.font` resource; the three weights otherwise match the Android mapping.
 */
private val InterFontFamily = FontFamily(
    Font("fonts/inter_regular.otf", FontWeight.Normal),
    Font("fonts/inter_medium.otf", FontWeight.Medium),
    Font("fonts/inter_bold.otf", FontWeight.Bold),
)
