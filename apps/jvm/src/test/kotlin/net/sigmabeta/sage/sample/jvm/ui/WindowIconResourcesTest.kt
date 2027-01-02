package net.sigmabeta.sage.sample.jvm.ui

import javax.imageio.ImageIO
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the desktop window icon path used by `Main`'s `rememberWindowIcon`.
 *
 * A wrong path leaves the window with the platform's default icon and no error, so a missing or
 * undecodable resource would otherwise go unnoticed.
 */
class WindowIconResourcesTest {
    @Test
    fun `the window icon is packaged on the classpath and decodes`() {
        val path = "icons/sage-sample.png"
        val resource = javaClass.classLoader.getResource(path)
        assertNotNull("Missing window icon $path", resource)
        val image = resource!!.openStream().use { ImageIO.read(it) }
        assertNotNull("The window icon $path did not decode", image)
        assertTrue(
            "The window icon $path decoded to ${image!!.width}x${image.height}",
            image.width > 0 && image.height > 0,
        )
    }
}
