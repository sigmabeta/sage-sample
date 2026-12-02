package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.foundation.layout.WindowInsetsSides
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Which window edges the shell asks SAGE's list screens to stay clear of (`LocalListSideInsets`).
 *
 * The navigation rail sits on the start edge and pads itself past the cutout and system bars
 * there, so beside it a list only needs the end edge. With a bottom bar nothing covers either side.
 */
class ListSideInsetsTest {
    @Test
    fun `beside the rail lists only clear the end edge`() {
        assertEquals(WindowInsetsSides.End, listSideInsetSides(useRail = true))
    }

    @Test
    fun `without the rail lists clear both side edges`() {
        assertEquals(WindowInsetsSides.Horizontal, listSideInsetSides(useRail = false))
    }

    @Test
    fun `the rail pads its own start edge and its full height`() {
        assertEquals(WindowInsetsSides.Start + WindowInsetsSides.Vertical, railInsetSides)
    }
}
