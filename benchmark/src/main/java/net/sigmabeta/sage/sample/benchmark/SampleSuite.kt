package net.sigmabeta.sage.sample.benchmark

import androidx.test.uiautomator.By
import net.sigmabeta.sage.perfbench.device.BenchApp
import net.sigmabeta.sage.perfbench.device.Ready
import net.sigmabeta.sage.perfbench.device.ScrollerKind
import net.sigmabeta.sage.perfbench.device.Seed
import net.sigmabeta.sage.perfbench.device.StartPoint
import net.sigmabeta.sage.perfbench.device.StartupKind
import net.sigmabeta.sage.perfbench.device.StartupSpec
import net.sigmabeta.sage.perfbench.device.UiSpec
import net.sigmabeta.sage.perfbench.device.launchChecked
import net.sigmabeta.sage.sample.nav.SampleDeepLink

/**
 * What is specific to the sample: the app under test, its Scenario ids and each Scenario's recipe
 * (where to start, what proves the content landed, what to scroll). Everything else — launching,
 * settling, strokes, position checks, measuring, writing the result — is SAGE's perfbench-device.
 *
 * The sample's demo content is deterministic, so there is no corpus or snapshot to seed: a Scenario
 * starts on its screen through the app's own deep link.
 */
internal object SampleSuite {
    /**
     * The app's benchmark-build-only launch extra (`BenchmarkSignIn.EXTRA_SIGN_IN` in `:apps:android`'s
     * `src/benchmark`; the app's own test pins the name) and the Demo account it signs in. Passed on
     * every launch.
     */
    private const val SIGN_IN_EXTRA = "sagesample.benchmark.signIn"
    private const val SIGN_IN_ACCOUNT = "demo"
    private const val SIGN_IN_TIMEOUT_MS = 30_000L

    /** Home's first content row (`Big image 1`); `startsWith` tolerates a randomized plan's instance number. */
    private const val HOME_CONTENT_PREFIX = "Big image"

    /** Each vertical stroke toward the end moves this share of the scroller's height. */
    private const val SCROLL_PERCENT = 0.6f

    /**
     * The stroke back is longer than the stroke out, so it stops against the list's start edge: the
     * same place every cycle. Equal strokes are not quite symmetric (the row came back 4 px short on a
     * Pixel 6a), and a shortfall that varies would make the workload vary.
     */
    private const val RETURN_PERCENT = 0.8f

    /** Each stroke across Home's image row moves this share of the row's width, out and back. */
    private const val ROW_SCROLL_PERCENT = 0.7f
    private const val ROW_RETURN_PERCENT = 0.9f

    val app = BenchApp(
        targetPackage = "net.sigmabeta.sage.sample",
        deepLinkScheme = SampleDeepLink.SCHEME,
        launchExtras = mapOf(SIGN_IN_EXTRA to SIGN_IN_ACCOUNT),
    )

    /**
     * Signs the Demo account in by launching Home once, and waits until Home's first content shows.
     *
     * The first sign-in on an install runs PBKDF2 (600k rounds), which would land inside the first
     * measured startup. Doing it stores the Session, so every measured launch afterwards finds it at
     * the startup check and the startup axis excludes the hashing. The library runs it after its
     * compilation reset, which reinstalls the app and so discards any earlier Session.
     */
    private val signIn = Seed(
        ready = Ready(
            landing = By.textStartsWith(HOME_CONTENT_PREFIX),
            needsScrollable = false,
            timeoutMs = SIGN_IN_TIMEOUT_MS,
        ),
    ) { scope ->
        // The same state macrobenchmark's own setup reaches: screen on (the library wakes it), launcher in front.
        scope.device.pressHome()
        scope.launchChecked(app, StartPoint.DeepLink("home"))
    }

    val uiScenarios = listOf(
        UiSpec(
            id = "ui.home_scroll",
            testName = "homeScroll",
            start = StartPoint.DeepLink("home"),
            // The first content row proves Home's modules emitted, not just that the shell composed.
            ready = Ready(landing = By.textStartsWith(HOME_CONTENT_PREFIX)),
            traceSections = listOf("GridImage", "CrossfadeImage"),
            // Home's two-row stable plan already composes both rows by the time the shell lands, so
            // a vertical-only gesture records no image sections. Reveal the nested image row and
            // scroll it horizontally to compose new cells, then return to the top. The feed is
            // stroked only while the row is below the fold, and returned only if it was: on a short
            // screen the first stroke collapses the top bar, the content then fits and the feed is
            // no longer scrollable, so a fixed stroke back would find no vertical scroller.
            gesture = { cycles ->
                val row = reveal(
                    ScrollerKind.HORIZONTAL,
                    "Home's image row",
                    percent = SCROLL_PERCENT,
                    returnPercent = RETURN_PERCENT,
                )
                cycle(
                    ScrollerKind.HORIZONTAL,
                    cycles,
                    "Home's image row",
                    outPercent = ROW_SCROLL_PERCENT,
                    returnPercent = ROW_RETURN_PERCENT,
                )
                row.undo()
            },
        ),
        UiSpec(
            id = "ui.list_items_scroll",
            testName = "listItemsScroll",
            start = StartPoint.DeepLink("browse/list-items"),
            // A Browse-menu row carries the same text as the destination's title, so a link that only
            // switched to the Browse tab would otherwise look like a landing. The last menu row is
            // gone once the destination screen is pushed.
            ready = Ready(landing = By.text("List Items"), landingGone = By.text("Content detail")),
            // Text-only rows: the list emits no trace sections.
            traceSections = emptyList(),
            gesture = { cycles -> cycle(ScrollerKind.VERTICAL, cycles, "the list") },
        ),
        UiSpec(
            id = "ui.grid_of_images_scroll",
            testName = "gridOfImagesScroll",
            start = StartPoint.DeepLink("browse/grid-of-images"),
            ready = Ready(landing = By.text("Grid of images"), landingGone = By.text("Content detail")),
            traceSections = listOf("GridImage", "CrossfadeImage"),
            gesture = { cycles -> cycle(ScrollerKind.VERTICAL, cycles, "the list") },
        ),
        UiSpec(
            id = "ui.content_detail_scroll",
            testName = "contentDetailScroll",
            // A known generated ID: the detail's title is derived from it, so the route is stable
            // without depending on whichever content was opened last.
            start = StartPoint.DeepLink("home/content-detail/grid-of-images:7"),
            // The detail's title is generated from the ID and its "Details" section starts below the
            // hero, so neither is a stable above-the-fold landing signal. The top bar's back
            // affordance proves a pushed screen opened; Home (where a failed deep link leaves the
            // app) has none.
            ready = Ready(landing = By.desc("Back")),
            // The hero and the related/item rows are images; there are no grid cells.
            traceSections = listOf("CrossfadeImage"),
            // A bounded cycle leaves and re-enters the top region, recomposing the hero and its
            // images inside the measured window instead of settling at the bottom of a long page.
            gesture = { cycles -> cycle(ScrollerKind.VERTICAL, cycles, "the list") },
        ),
    )

    val startupScenarios = listOf(
        startup("startup.cold", "coldStartup", StartupKind.COLD),
        startup("startup.warm", "warmStartup", StartupKind.WARM),
    )

    /** Every Scenario id, so a test class can tell another class's id from a typo. */
    val allIds: List<String> = uiScenarios.map { it.id } + startupScenarios.map { it.id }

    private fun startup(id: String, testName: String, kind: StartupKind) = StartupSpec(
        id = id,
        testName = testName,
        kind = kind,
        // The Sign-in gate's startup check draws a blank first frame, so Home's first image can
        // compose after the launch is reported complete. Keep the trace open until it has, or the
        // app's reportFullyDrawn() lands outside the measured window.
        awaitContent = By.textStartsWith(HOME_CONTENT_PREFIX),
        seed = signIn,
    )
}
