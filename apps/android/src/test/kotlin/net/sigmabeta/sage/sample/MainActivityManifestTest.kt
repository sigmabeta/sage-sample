package net.sigmabeta.sage.sample

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Guards the manifest opt-in that makes Android configuration changes recompose `.MainActivity` in
 * place instead of recreating it. Without `allKnown`, rotation and other changes rebuild the
 * Activity and reset the shell.
 */
class MainActivityManifestTest {
    @Test
    fun `MainActivity handles all known configuration changes in place`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").isFile }
            ?: error("Could not find the repository root (no settings.gradle.kts above ${File("").absolutePath})")
        val manifest = File(root, "apps/android/src/main/AndroidManifest.xml")
        assertTrue("Missing ${manifest.path}", manifest.isFile)

        val document = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(manifest)
        val activities = document.getElementsByTagName("activity")
        val mainActivity = (0 until activities.length)
            .map { activities.item(it) as Element }
            .singleOrNull { it.getAttributeNS(ANDROID_NAMESPACE, "name") == ".MainActivity" }
        assertTrue("Manifest has no .MainActivity activity", mainActivity != null)
        assertEquals(
            "allKnown",
            mainActivity!!.getAttributeNS(ANDROID_NAMESPACE, "configChanges"),
        )
    }

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
