package net.sigmabeta.sage.sample.jvm.di

import net.sigmabeta.sage.appdirs.AppDirHost
import net.sigmabeta.sage.appdirs.appDataDir
import java.io.File

/**
 * Where the desktop app keeps its settings file, and beside it the identity database, the Telemetry queue
 * and the crash files.
 *
 * Earlier builds always used `~/.sage-sample`; a user who already has that directory keeps it, so
 * their settings and accounts stay put. A fresh install gets the per-OS data directory.
 */
internal object SampleDesktopPaths {
    /** A system property naming the settings *file* (not a directory); used by tests and scripts. */
    const val SETTINGS_FILE_PROPERTY = "sage.sample.settingsFile"

    private const val SETTINGS_FILE_NAME = "settings.properties"
    private const val LEGACY_DIR_NAME = ".sage-sample"

    fun settingsFile(host: AppDirHost = AppDirHost.system()): File {
        host.property(SETTINGS_FILE_PROPERTY)?.let { return File(it) }

        val legacy = File(host.userHome, LEGACY_DIR_NAME)
        val directory = if (legacy.isDirectory) {
            legacy
        } else {
            appDataDir(xdgName = "sage-sample", nativeName = "SAGE Sample", host = host)
        }
        return File(directory, SETTINGS_FILE_NAME)
    }

    /** The settings file's directory, where the app keeps everything else too. */
    fun dataDirectory(host: AppDirHost = AppDirHost.system()): File = settingsFile(host).absoluteFile.parentFile

    /** The Telemetry **Events** not sent yet. */
    fun telemetryQueueFile(host: AppDirHost = AppDirHost.system()): File =
        File(dataDirectory(host), "telemetry/queue.jsonl")

    /** The crash reports, and nothing else. */
    fun crashDirectory(host: AppDirHost = AppDirHost.system()): File = File(dataDirectory(host), "crashes")
}
