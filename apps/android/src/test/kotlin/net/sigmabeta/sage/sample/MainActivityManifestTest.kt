package net.sigmabeta.sage.sample

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

/**
 * Guards the manifest's `.MainActivity` opt-in to handling Android configuration changes in place
 * and the app's shared SAGE launch theme. Without `allKnown`, rotation and other changes rebuild
 * the Activity and reset the shell; without the launch theme, the window is always light.
 */
class MainActivityManifestTest {
    @Test
    fun `MainActivity handles all known configuration changes in place`() {
        val activities = manifest().getElementsByTagName("activity")
        val mainActivity = (0 until activities.length)
            .map { activities.item(it) as Element }
            .singleOrNull { it.getAttributeNS(ANDROID_NAMESPACE, "name") == ".MainActivity" }
        assertTrue("Manifest has no .MainActivity activity", mainActivity != null)
        assertEquals(
            "allKnown",
            mainActivity!!.getAttributeNS(ANDROID_NAMESPACE, "configChanges"),
        )
    }

    @Test
    fun `the app launches in SAGE's shared launch theme`() {
        val application = manifest().getElementsByTagName("application").item(0) as Element
        assertEquals(
            "@style/Theme.Sage.Starting",
            application.getAttributeNS(ANDROID_NAMESPACE, "theme"),
        )
    }

    private fun manifest(): Document {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").isFile }
            ?: error("Could not find the repository root (no settings.gradle.kts above ${File("").absolutePath})")
        val manifest = File(root, "apps/android/src/main/AndroidManifest.xml")
        assertTrue("Missing ${manifest.path}", manifest.isFile)
        return DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(manifest)
    }

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
