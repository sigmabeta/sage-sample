package net.sigmabeta.sage.sample.di

import android.content.Context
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
import net.sigmabeta.sage.telemetry.androidTelemetryDevice
import okio.FileSystem
import okio.Path.Companion.toOkioPath

/** Android's own parts of Telemetry; `:core:telemetry` has the rest. */
@BindingContainer
@ContributesTo(AppScope::class)
object AndroidTelemetryBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideTelemetryPlatform(context: Context, endpoint: TelemetryEndpoint): SampleTelemetryPlatform =
        SampleTelemetryPlatform(
            endpoint = endpoint,
            device = androidTelemetryDevice(),
            httpClient = { HttpClient(OkHttp) },
            fileSystem = FileSystem.SYSTEM,
            queuePath = context.filesDir.resolve("telemetry/queue.jsonl").toOkioPath(),
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideCrashDirectory(context: Context): CrashDirectory = CrashDirectory(context.filesDir.resolve("crashes"))
}
