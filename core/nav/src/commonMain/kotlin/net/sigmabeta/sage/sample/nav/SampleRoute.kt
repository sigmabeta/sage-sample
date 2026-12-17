package net.sigmabeta.sage.sample.nav

import net.sigmabeta.sage.common.routeurl.EmptySegmentPolicy
import net.sigmabeta.sage.common.routeurl.FragmentPolicy
import net.sigmabeta.sage.common.routeurl.QueryPolicy
import net.sigmabeta.sage.common.routeurl.RawStringArg
import net.sigmabeta.sage.common.routeurl.RoutePattern
import net.sigmabeta.sage.common.routeurl.RouteRule
import net.sigmabeta.sage.common.routeurl.RouteUrlCodec
import net.sigmabeta.sage.common.routeurl.RouteUrlOptions
import net.sigmabeta.sage.common.routeurl.TrailingSlashPolicy
import net.sigmabeta.sage.common.routeurl.WhitespacePolicy
import net.sigmabeta.sage.common.routeurl.routePattern
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.models.contentIdOrNull

/**
 * One addressable screen in the app shell: the owning top-level tab, the screen on top of that
 * tab's stack, and the content ID when that screen is Content detail.
 *
 * The browser uses this as its URL model. A top-level route has `screen == tab`; a pushed route
 * names a non-top-level [screen]. Keeping the owning tab in the route is what makes a deep link
 * to a pushed screen reload into the same tab instead of always landing on Home.
 */
data class SampleRoute(
    val tab: SampleDestination,
    val screen: SampleDestination,
    val contentId: ContentId? = null,
) {
    init {
        require(tab.isTopLevel) { "A route's tab must be top-level: ${tab.destName}" }
        require(contentId == null || screen == SampleDestination.CONTENT_DETAIL) {
            "Only content-detail routes carry a content id: ${screen.destName}"
        }
        if (screen.isTopLevel) {
            require(screen == tab && contentId == null) {
                "A top-level route must be its own tab: ${tab.destName}/${screen.destName}"
            }
        }
    }

    /** True when the route names the tab's root rather than a pushed screen. */
    val isRoot: Boolean get() = screen == tab

    companion object {
        /** The app's default address: Home at its root. */
        val HOME = SampleRoute(SampleDestination.HOME, SampleDestination.HOME)
    }
}

/**
 * The pure route ↔ URL codec shared by the browser bridge and its tests, built on SAGE's
 * `:common:route-url` codec.
 *
 * Canonical URLs:
 * - `/` and `/home` → Home
 * - `/browse`, `/search` → a tab root
 * - `/browse/list-items` → List Items pushed on Browse
 * - `/home/content-detail/home:big_image_1:5` → Content detail on Home
 * - `/settings`, `/content-detail/{id}` → the same screens on Home (the canonical form adds the
 *   `home` prefix on load)
 *
 * The content ID sits in the final path segment. Content IDs are restricted to `A-Za-z0-9_.:-`,
 * so they need no percent-encoding; an invalid segment decodes to the not-found state (a null
 * content ID) rather than failing the whole route.
 */
object SampleRouteUrl {
    /** Encodes [route] as an absolute path. */
    fun encode(route: SampleRoute): String =
        checkNotNull(sampleRouteCodec.encode(route)) { "Route has no URL: $route" }

    /**
     * Decodes a path (query string and fragment are ignored), or null when it does not name an
     * app destination. The caller decides how to canonicalise an unknown path.
     */
    fun decode(path: String): SampleRoute? =
        // The codec rejects empty input; the app's route model treats it as the root.
        sampleRouteCodec.decodeRoute(path.ifEmpty { "/" })
}

private const val CONTENT_ID_ARG = "contentId"

internal val sampleRouteCodec: RouteUrlCodec<SampleRoute> = RouteUrlCodec(
    rules = sampleRouteRules(),
    options = RouteUrlOptions(
        query = QueryPolicy.Ignore,
        fragment = FragmentPolicy.Ignore,
        trailingSlash = TrailingSlashPolicy.Accept,
        emptySegments = EmptySegmentPolicy.Ignore,
        // Whitespace stays in the path so a malformed Content detail ID still reaches the rule's
        // decode lambda and becomes the not-found state.
        whitespace = WhitespacePolicy.Trim,
        canonicalizePath = ::canonicalizeSamplePath,
    ),
)

private fun canonicalizeSamplePath(segments: List<String>): List<String> = when {
    segments.isEmpty() -> segments

    SampleDestination.topLevel.any { it.destName == segments.first() } -> segments

    // Tab-less short links land on Home: /settings -> /home/settings.
    else -> listOf(SampleDestination.HOME.destName) + segments
}

private fun sampleRouteRules(): List<RouteRule<SampleRoute>> = buildList {
    SampleDestination.topLevel.forEach { tab ->
        add(tabRootRule(tab))
        SampleDestination.entries
            .filterNot { it.isTopLevel }
            .forEach { screen -> addAll(pushedScreenRules(tab, screen)) }
    }
    add(rootPathRule())
}

private fun tabRootRule(tab: SampleDestination): RouteRule<SampleRoute> = RouteRule(
    pattern = routePattern { literal(tab.destName) },
    encode = { route ->
        if (route.tab == tab && route.screen == tab) emptyMap() else null
    },
    decode = { SampleRoute(tab, tab) },
)

private fun pushedScreenRules(
    tab: SampleDestination,
    screen: SampleDestination,
): List<RouteRule<SampleRoute>> =
    if (screen == SampleDestination.CONTENT_DETAIL) {
        listOf(bareContentDetailRule(tab), contentDetailWithIdRule(tab))
    } else {
        listOf(pushedScreenRule(tab, screen))
    }

private fun pushedScreenRule(
    tab: SampleDestination,
    screen: SampleDestination,
): RouteRule<SampleRoute> = RouteRule(
    pattern = routePattern {
        literal(tab.destName)
        literal(screen.destName)
    },
    encode = { route -> if (matches(route, tab, screen)) emptyMap() else null },
    decode = { SampleRoute(tab, screen) },
)

private fun bareContentDetailRule(tab: SampleDestination): RouteRule<SampleRoute> = RouteRule(
    pattern = routePattern {
        literal(tab.destName)
        literal(SampleDestination.CONTENT_DETAIL.destName)
    },
    encode = { route ->
        if (matches(route, tab, SampleDestination.CONTENT_DETAIL) && route.contentId == null) {
            emptyMap()
        } else {
            null
        }
    },
    decode = { SampleRoute(tab, SampleDestination.CONTENT_DETAIL) },
)

private fun contentDetailWithIdRule(tab: SampleDestination): RouteRule<SampleRoute> = RouteRule(
    pattern = routePattern {
        literal(tab.destName)
        literal(SampleDestination.CONTENT_DETAIL.destName)
        arg(CONTENT_ID_ARG, RawStringArg)
    },
    encode = { route ->
        if (matches(route, tab, SampleDestination.CONTENT_DETAIL)) {
            route.contentId?.let { mapOf(CONTENT_ID_ARG to it.value) }
        } else {
            null
        }
    },
    decode = { values ->
        SampleRoute(
            tab,
            SampleDestination.CONTENT_DETAIL,
            values.string(CONTENT_ID_ARG)?.let(::contentIdOrNull),
        )
    },
)

private fun rootPathRule(): RouteRule<SampleRoute> = RouteRule(
    pattern = RoutePattern.ROOT,
    encode = { _ -> null },
    decode = { SampleRoute.HOME },
)

private fun matches(route: SampleRoute, tab: SampleDestination, screen: SampleDestination): Boolean =
    route.tab == tab && route.screen == screen
