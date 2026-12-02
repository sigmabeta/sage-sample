package net.sigmabeta.sage.sample.jvm.di

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Pins the desktop settings file's on-disk contract: users' existing `settings.properties` must
 * keep loading, and what the app writes must stay readable by earlier builds.
 */
class JvmSampleStorageTest {
    @Test
    fun `a settings file written by an earlier build reads back`() {
        val file = File(Files.createTempDirectory("sage-sample-storage").toFile(), "settings.properties")
        file.writeText("string.setting.appearance.theme=DARK\nint.window.width=1234\n")

        val storage = withSettingsFile(file) { JvmSampleBindings.provideStorage() }

        runBlocking {
            assertEquals("DARK", storage.savedStringFlow("setting.appearance.theme").first())
            assertEquals(1234, storage.savedIntFlow("window.width").first())
        }
    }

    @Test
    fun `saved values keep the typed key prefixes and the header comment`() {
        val file = File(Files.createTempDirectory("sage-sample-storage").toFile(), "settings.properties")
        val storage = withSettingsFile(file) { JvmSampleBindings.provideStorage() }

        storage.saveString("setting.appearance.theme", "LIGHT")
        storage.saveInt("window.height", 640)

        val text = file.readText()
        assertTrue(text, text.lineSequence().first() == "#SAGE Sample desktop settings")
        assertTrue(text, "string.setting.appearance.theme=LIGHT" in text.lines())
        assertTrue(text, "int.window.height=640" in text.lines())
    }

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
