package net.sigmabeta.sage.sample.jvm.di

import net.sigmabeta.sage.appdirs.AppDirHost
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SampleDesktopPathsTest {
    private val home = Files.createTempDirectory("sage-sample-home").toFile()

    private fun host(
        os: String,
        properties: Map<String, String> = emptyMap(),
        env: Map<String, String> = emptyMap(),
    ) = AppDirHost(os, home.path, env::get, properties::get)

    @Test
    fun `the settings file property names the file itself and wins over everything`() {
        File(home, ".sage-sample").mkdirs()

        val properties = mapOf("sage.sample.settingsFile" to "/tmp/x/s.properties")
        val file = SampleDesktopPaths.settingsFile(host("Linux", properties))

        assertEquals(File("/tmp/x/s.properties"), file)
    }

    @Test
    fun `an existing home dot directory keeps being used`() {
        File(home, ".sage-sample").mkdirs()

        assertEquals(File(home, ".sage-sample/settings.properties"), SampleDesktopPaths.settingsFile(host("Mac OS X")))
        assertEquals(File(home, ".sage-sample/settings.properties"), SampleDesktopPaths.settingsFile(host("Linux")))
    }

    @Test
    fun `a fresh install uses the per-OS data directory`() {
        assertEquals(
            File(home, "Library/Application Support/SAGE Sample/settings.properties"),
            SampleDesktopPaths.settingsFile(host("Mac OS X")),
        )
        assertEquals(
            File(home, ".local/share/sage-sample/settings.properties"),
            SampleDesktopPaths.settingsFile(host("Linux")),
        )
    }

    @Test
    fun `the Telemetry queue and the crash files go beside the settings file`() {
        val host = host("Linux", mapOf("sage.sample.settingsFile" to "/tmp/x/s.properties"))

        assertEquals(File("/tmp/x/telemetry/queue.jsonl"), SampleDesktopPaths.telemetryQueueFile(host))
        assertEquals(File("/tmp/x/crashes"), SampleDesktopPaths.crashDirectory(host))
    }
}
