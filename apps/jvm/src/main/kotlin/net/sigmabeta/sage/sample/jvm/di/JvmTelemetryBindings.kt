package net.sigmabeta.sage.sample.jvm.di

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import net.sigmabeta.sage.crash.CrashDirectory
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryPlatform
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import net.sigmabeta.sage.telemetry.TelemetryPlatform
import net.sigmabeta.sage.telemetry.jvmTelemetryDevice
import okio.FileSystem
import okio.Path.Companion.toOkioPath

/** The desktop's own parts of Telemetry; `:core:telemetry` has the rest. */
@BindingContainer
@ContributesTo(AppScope::class)
object JvmTelemetryBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideTelemetryPlatform(endpoint: TelemetryEndpoint): SampleTelemetryPlatform = SampleTelemetryPlatform(
        endpoint = endpoint,
        device = jvmTelemetryDevice(TelemetryPlatform.DESKTOP),
        httpClient = { HttpClient(OkHttp) },
        fileSystem = FileSystem.SYSTEM,
        queuePath = SampleDesktopPaths.telemetryQueueFile().toOkioPath(),
    )

    @Provides
    @SingleIn(AppScope::class)
    fun provideCrashDirectory(): CrashDirectory = CrashDirectory(SampleDesktopPaths.crashDirectory())
}
