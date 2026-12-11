package net.sigmabeta.sage.sample.jvm

import net.sigmabeta.sage.sample.jvm.di.SampleDesktopPaths
import java.io.File

/**
 * Runs [block] with the desktop settings file pointed at [file], then puts the property back as it
 * was, so a test never leaks its override into the next one.
 */
internal fun <T> withSettingsFile(file: File, block: () -> T): T {
    val previous = System.getProperty(SampleDesktopPaths.SETTINGS_FILE_PROPERTY)
    System.setProperty(SampleDesktopPaths.SETTINGS_FILE_PROPERTY, file.path)
    try {
        return block()
    } finally {
        if (previous == null) {
            System.clearProperty(SampleDesktopPaths.SETTINGS_FILE_PROPERTY)
        } else {
            System.setProperty(SampleDesktopPaths.SETTINGS_FILE_PROPERTY, previous)
        }
    }
}
