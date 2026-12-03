package net.sigmabeta.sage.sample.jvm.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.sigmabeta.sage.sample.jvm.di.JvmSampleBindings
import net.sigmabeta.sage.ui.desktopwindow.WindowSizeKeys
import net.sigmabeta.sage.ui.desktopwindow.restoredWindowState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Pins what the desktop window keeps in the settings file: users' saved sizes live under
 * `window.width` / `window.height`, and a first launch opens at [SAMPLE_WINDOW_SIZE].
 */
class WindowSizeContractTest {
    @Test
    fun `the sample keeps its stored window keys`() {
        assertEquals("window.width", SAMPLE_WINDOW_KEYS.width)
        assertEquals("window.height", SAMPLE_WINDOW_KEYS.height)
        assertEquals(WindowSizeKeys.Default, SAMPLE_WINDOW_KEYS)
    }

    @Test
    fun `the default window size is 1000 by 800`() {
        assertEquals(DpSize(1000.dp, 800.dp), SAMPLE_WINDOW_SIZE)
    }

    @Test
    fun `a size saved by an earlier build restores from the settings file`() {
        val file = settingsFile("int.window.width=1234\nint.window.height=567\n")
        val storage = withSettingsFile(file) { JvmSampleBindings.provideStorage() }

        val state = restoredWindowState(storage, SAMPLE_WINDOW_SIZE, SAMPLE_WINDOW_KEYS)

        assertEquals(DpSize(1234.dp, 567.dp), state.size)
    }

    @Test
    fun `an empty settings file opens at the default size`() {
        val file = settingsFile("")
        val storage = withSettingsFile(file) { JvmSampleBindings.provideStorage() }

        val state = restoredWindowState(storage, SAMPLE_WINDOW_SIZE, SAMPLE_WINDOW_KEYS)

        assertEquals(SAMPLE_WINDOW_SIZE, state.size)
        runBlocking { assertEquals(null, storage.savedIntFlow("window.width").first()) }
    }

    private fun settingsFile(text: String): File =
        File(Files.createTempDirectory("sage-sample-window").toFile(), "settings.properties").apply { writeText(text) }

    private fun <T> withSettingsFile(file: File, block: () -> T): T {
        val previous = System.getProperty(PROPERTY)
        System.setProperty(PROPERTY, file.path)
        try {
            return block()
        } finally {
            if (previous == null) System.clearProperty(PROPERTY) else System.setProperty(PROPERTY, previous)
        }
    }

    private companion object {
        const val PROPERTY = "sage.sample.settingsFile"
    }
}
