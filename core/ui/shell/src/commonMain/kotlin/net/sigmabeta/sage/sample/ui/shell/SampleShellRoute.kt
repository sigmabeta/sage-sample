package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.nav.SampleRoute
import net.sigmabeta.sage.sample.nav.SampleRouteUrl
import net.sigmabeta.sage.ui.tabshell.ShellTarget

/**
 * Maps the sample's decoded [SampleRoute] to SAGE's shell route type: the owning tab's key (its
 * [SampleDestination.destName]) and the pushed screen, or `null` for a tab root.
 */
fun SampleRoute.toShellTarget(): ShellTarget = ShellTarget(
    tabKey = tab.destName,
    screen = if (isRoot) null else screenFor(screen, contentId),
)

/**
 * Maps a shell route back to the sample's [SampleRoute] (for the Sign-in gate and the URL codec).
 * Returns null when the tab key or screen is not one of the sample's destinations.
 */
fun ShellTarget.toSampleRoute(): SampleRoute? {
    val tab = SampleDestination.topLevel.firstOrNull { it.destName == tabKey } ?: return null
    val top = screen ?: return SampleRoute(tab, tab)
    val screen = top as? SampleScreen ?: return null
    return SampleRoute(
        tab = tab,
        screen = screen.destination,
        contentId = (screen as? ContentDetailScreen)?.contentId,
    )
}

/** Encodes a shell target through the sample's URL codec. */
fun encodeShellTarget(target: ShellTarget): String? = target.toSampleRoute()?.let(SampleRouteUrl::encode)

/** Decodes a URL path into a shell target through the sample's URL codec. */
fun decodeShellTarget(path: String): ShellTarget? = SampleRouteUrl.decode(path)?.toShellTarget()
