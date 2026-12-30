package net.sigmabeta.sage.sample.jvm.di

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.appinfo.isDevelopmentBuild
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.logging.Hatchet
import net.sigmabeta.sage.sample.database.SampleDatabase
import net.sigmabeta.sage.sample.database.SampleDatabases
import net.sigmabeta.sage.sample.jvm.DesktopBuildInfo
import net.sigmabeta.sage.storage.common.PropertiesFileStorage
import net.sigmabeta.sage.storage.common.Storage
import net.sigmabeta.sage.telemetry.TelemetryErrorForwarder
import net.sigmabeta.sage.telemetry.TelemetryJvmHatchet
import java.io.File

/**
 * Desktop implementations of SAGE's platform seams.
 *
 * The Android app binds `AndroidStringProvider`, `AndroidHatchet` and the Android dispatcher
 * module; the desktop target has no `Context`, so it supplies JVM equivalents here. Feature
 * modules still contribute their own bindings (view models, settings, …).
 */
@BindingContainer
@ContributesTo(AppScope::class)
object JvmSampleBindings {
    /** Logs to stdout/stderr (WARN and above to stderr); [errorForwarder] counts errors in Telemetry. */
    @Provides
    @SingleIn(AppScope::class)
    fun provideHatchet(errorForwarder: TelemetryErrorForwarder): Hatchet =
        TelemetryJvmHatchet(HATCHET_TAG, errorForwarder)

    /**
     * Version info shown in Settings' About section, from SAGE's generated `DesktopBuildInfo`.
     * `Main` passes it to the graph, so a test can supply another version.
     */
    fun desktopAppInfo(): AppInfo = AppInfo(
        isDebug = isDevelopmentBuild(DesktopBuildInfo.VERSION_NAME),
        versionName = DesktopBuildInfo.VERSION_NAME,
        versionCode = DesktopBuildInfo.VERSION_CODE,
        buildTimeMs = DesktopBuildInfo.BUILD_TIME_MS,
        buildBranch = DesktopBuildInfo.BUILD_BRANCH,
    )

    /**
     * SAGE's key-value storage seam. The settings manager persists the theme, font and
     * simulated-delay choices through it; the desktop app keeps them in a properties file. A fresh install
     * puts it under the per-OS `appDataDir`; an existing `~/.sage-sample` directory is kept (see
     * [SampleDesktopPaths]).
     */
    @Provides
    @SingleIn(AppScope::class)
    fun provideStorage(): Storage =
        PropertiesFileStorage(settingsFile(), header = "SAGE Sample desktop settings")

    /**
     * The Users and Sessions database behind the in-process identity source in
     * `:core:repository:demo`, beside the settings file.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun provideSampleDatabase(): SampleDatabase {
        val directory = SampleDesktopPaths.dataDirectory()
        directory.mkdirs()
        return SampleDatabases.file(File(directory, DATABASE_FILE_NAME).path)
    }

    private const val HATCHET_TAG = "SageSample"
    private const val DATABASE_FILE_NAME = "sage-sample.db"

    private fun settingsFile(): File = SampleDesktopPaths.settingsFile()
}
