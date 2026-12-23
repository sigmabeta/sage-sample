package net.sigmabeta.sage.sample

import android.app.Application
import coil3.SingletonImageLoader
import dev.zacsweers.metro.createGraphFactory
import net.sigmabeta.sage.appinfo.readAppInfo
import net.sigmabeta.sage.images.coil.generatedImageLoader
import net.sigmabeta.sage.sample.di.SampleAppGraph
import net.sigmabeta.sage.sample.telemetry.startTelemetry
import net.sigmabeta.sage.telemetry.androidTelemetryEndpoint
import net.sigmabeta.sage.ui.perf.isPerfMeasurementEnabled

class SampleApplication : Application() {
    /**
     * The application-wide Metro graph, shared by every entry point that needs app-scoped bindings. Made first
     * thing in [onCreate], so only a `ContentProvider`, which Android creates earlier, can't use it.
     */
    lateinit var appGraph: SampleAppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        // `createGraphFactory` is generated at compile time by the Metro plugin; the factory binds this
        // `Application` into the graph so contributed modules can take a `Context`.
        appGraph = createGraphFactory<SampleAppGraph.Factory>().create(
            application = this,
            appInfo = readAppInfo(this, isDebug = BuildConfig.DEBUG),
            telemetryEndpoint = androidTelemetryEndpoint(this),
        )
        // Before anything else, so that a failing start is reported too.
        appGraph.startTelemetry()

        // Register before any composable resolves the singleton, so AsyncImage requests for
        // `generated://` URLs reach SAGE's :common:images-coil fetcher instead of the default loader.
        SingletonImageLoader.setSafe { context -> generatedImageLoader(context) }

        // The shared renderers wrap each item in SAGE's perf measurement; keep that visibility in
        // debug builds and skip the timing overhead in release.
        isPerfMeasurementEnabled = BuildConfig.DEBUG
    }
}
