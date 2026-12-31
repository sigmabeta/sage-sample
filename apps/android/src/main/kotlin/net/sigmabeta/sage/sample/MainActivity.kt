package net.sigmabeta.sage.sample

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.launch
import net.sigmabeta.sage.android.firstcontent.firstContentReporter
import net.sigmabeta.sage.sample.nav.SampleDeepLink
import net.sigmabeta.sage.sample.ui.components.api.ProvideSampleText
import net.sigmabeta.sage.sample.ui.shell.SampleApp
import net.sigmabeta.sage.sample.ui.shell.toShellTarget
import net.sigmabeta.sage.ui.composables.subs.LocalFirstContentReporter
import net.sigmabeta.sage.ui.tabshell.MutableShellDeepLinkSource
import net.sigmabeta.sage.ui.themes.ThemedSystemBars

class MainActivity : ComponentActivity() {
    /**
     * This Activity's one-shot deep-link source.
     *
     * Per Activity rather than app-scoped: a `FLAG_ACTIVITY_CLEAR_TASK` relaunch creates the new
     * Activity while the outgoing one's shell may still be collecting. A shared source lets the
     * outgoing shell consume the new launch's route, leaving the new shell on Home.
     */
    private val deepLinks = MutableShellDeepLinkSource()

    /** Set in [onCreate]; a `FLAG_ACTIVITY_CLEAR_TASK` relaunch builds a fresh Activity and hook. */
    private var launchHook: BenchmarkLaunchHook? = null

    // In benchmark builds, report the app fully drawn the first time a content-bearing image
    // composes — the "first content" the device startup macrobenchmark measures
    // (StartupTimingMetric's `timeToFullDisplayMs`). SAGE's reporter calls `reportFullyDrawn()`
    // once and is built per Activity instance, so every warm relaunch reports again. Outside the
    // benchmark build it is null and costs nothing.
    private val firstContentReporter: (() -> Unit)? = firstContentReporter(enabled = BuildConfig.BENCHMARK)

    /**
     * Draws edge to edge with system bar icons that follow the app's Theme setting rather than the
     * system's dark mode, so a forced light or dark theme never gets icons that vanish into the bars.
     */
    private val systemBars = ThemedSystemBars(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        systemBars.enable()

        // No @AndroidEntryPoint member injection: entry points read the graph off the
        // application. Here that is only the ViewModel factory — screens resolve their own
        // view models from it with metroViewModel().
        val graph = (application as SampleApplication).appGraph
        lifecycleScope.launch {
            graph.generalSettingsManager.getThemeMode()
                .collect { mode -> systemBars.setDarkTheme(mode.darkOverride) }
        }
        // Benchmark builds sign a Demo account in from a launch extra before the gate settles; every
        // other build type passes the identity repository straight through.
        val launchHook = BenchmarkLaunchHook(graph.identityRepository, lifecycleScope)
        this.launchHook = launchHook

        // Only a fresh launch applies the intent's link. A recreated activity (process restore, or
        // an explicit `recreate()`) keeps the shell state it saved instead of replaying the link on
        // top of it; a finished task reopened from Recents delivers the original VIEW intent again
        // with FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY, which is not a new request either. Rotation and
        // other known configuration changes stay in this Activity because the manifest opts into
        // `allKnown`.
        if (savedInstanceState == null) {
            launchHook.onIntent(intent)
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
                offerDeepLink(intent)
            }
        }

        setContent {
            CompositionLocalProvider(
                LocalMetroViewModelFactory provides graph.metroViewModelFactory,
                LocalFirstContentReporter provides firstContentReporter,
            ) {
                // Back at the home tab root is left to the system, which finishes the activity;
                // an explicit back at the root reaches the host through onOuterBack.
                ProvideSampleText(
                    stringProvider = graph.stringProvider,
                    overlayProvider = graph.listItemOverlayProvider,
                ) {
                    SampleApp(
                        identityRepository = launchHook.gatedIdentity,
                        screenViews = graph.screenViewRecorder,
                        settingsManager = graph.settingsManager,
                        generalSettingsManager = graph.generalSettingsManager,
                        interFontFamily = InterFontFamily,
                        deepLinkSource = deepLinks,
                        onOuterBack = { finish() },
                    )
                }
            }
        }
    }

    /**
     * `launchMode="singleTop"` makes a link tapped while this activity is on top arrive here
     * instead of stacking a second shell; the intent's URI is decoded by the shared route codec.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchHook?.onIntent(intent)
        offerDeepLink(intent)
    }

    /** Offers the intent's deep link to the shell; a plain launcher intent has none. */
    private fun offerDeepLink(intent: Intent?) {
        deepLinks.offer(intent?.dataString?.let(SampleDeepLink::routeFor)?.toShellTarget())
    }
}

/**
 * Inter ships as three OTF weights in `res/font`; the family covers the weights the Material type
 * scale uses so bold and medium text stay true to the typeface instead of being synthesized.
 */
private val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_bold, FontWeight.Bold),
)
