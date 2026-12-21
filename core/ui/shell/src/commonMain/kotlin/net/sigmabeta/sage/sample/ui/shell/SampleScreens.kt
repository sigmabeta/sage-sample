package net.sigmabeta.sage.sample.ui.shell

import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.models.contentIdOrNull
import net.sigmabeta.sage.sample.nav.SampleDestination
import net.sigmabeta.sage.sample.nav.contentDetailScreenKey

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.ScreenKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import net.sigmabeta.sage.appcomm.ActionSink
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.list.ListStateActual
import net.sigmabeta.sage.list.ListViewModel
import net.sigmabeta.sage.sample.feature.browse.BrowseViewModel
import net.sigmabeta.sage.sample.feature.componentlibrary.ComponentLibraryViewModel
import net.sigmabeta.sage.sample.feature.contentdetail.ContentDetailViewModel
import net.sigmabeta.sage.sample.feature.home.HomeViewModel
import net.sigmabeta.sage.sample.feature.listitems.GridOfImagesViewModel
import net.sigmabeta.sage.sample.feature.listitems.ListItemsViewModel
import net.sigmabeta.sage.sample.feature.listitems.ListItemsWithImagesViewModel
import net.sigmabeta.sage.sample.feature.login.LoginViewModel
import net.sigmabeta.sage.sample.feature.search.SearchViewModel
import net.sigmabeta.sage.sample.feature.settings.SettingsViewModel
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.ui.composables.text
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryHost
import net.sigmabeta.sage.ui.composables.Content
import net.sigmabeta.sage.ui.list.AdaptiveListScreen
import net.sigmabeta.sage.ui.navscaffold.ShellChrome
import net.sigmabeta.sage.ui.search.SearchScreen as SageSearchScreen
import net.sigmabeta.sage.ui.settings.SageSettingsContent
import net.sigmabeta.sage.ui.settings.SageSettingsEvent
import net.sigmabeta.sage.ui.tabshell.ShellChromeScreen
import net.sigmabeta.sage.ui.tabshell.TablessScreen
import net.sigmabeta.sage.ui.voyager.ScreenLifecycleEffect

/**
 * A Voyager [Screen] that knows which app destination it renders. The shell reads the screen's
 * reported SAGE title state; the destination identifies the screen in routes and URLs.
 */
sealed interface SampleScreen : Screen {
    val destination: SampleDestination
}

data object HomeScreen : SampleScreen {
    override val destination = SampleDestination.HOME

    @Composable
    override fun Content() {
        SampleListScreen(metroViewModel<HomeViewModel>())
    }
}

data object BrowseScreen : SampleScreen {
    override val destination = SampleDestination.BROWSE

    @Composable
    override fun Content() {
        SampleListScreen(metroViewModel<BrowseViewModel>())
    }
}

/**
 * Search hides the shell's top bar because the in-screen field replaces it; the shell resets chrome
 * to its default on every route change, so leaving and returning to Search restores it here.
 */
data object SearchScreen : SampleScreen, ShellChromeScreen {
    override val destination = SampleDestination.SEARCH

    override val shellChrome: ShellChrome = ShellChrome(showTopBar = false)

    @Composable
    override fun Content() {
        val viewModel: SearchViewModel = metroViewModel()

        // The field shows the pipeline's text. SAGE's field keeps what was typed (and the cursor)
        // while this value catches up, and follows history refills and clears from the view model.
        val fieldText by viewModel.query.collectAsStateWithLifecycle()
        val navEffects = LocalSampleNavEffects.current

        SampleListScreen(viewModel) { state ->
            SageSearchScreen(
                listItems = state.listItems,
                query = fieldText,
                hint = SampleStringId.SEARCH_HINT.text(),
                clearContentDescription = SampleStringId.SEARCH_CLEAR_DESCRIPTION.text(),
                backContentDescription = SampleStringId.SEARCH_BACK_DESCRIPTION.text(),
                onQueryChange = { viewModel.sendAction(SageAction.SearchQueryEntered(it)) },
                onClear = { viewModel.sendAction(SageAction.SearchClearClicked) },
                onBack = {
                    navEffects.onEvent(SageEvent.NavigateBack(source = "SearchScreen"))
                },
                actionSink = viewModel,
            )
        }
    }
}

data object ListItemsScreen : SampleScreen {
    override val destination = SampleDestination.LIST_ITEMS

    @Composable
    override fun Content() {
        SampleListScreen(metroViewModel<ListItemsViewModel>())
    }
}

data object ListItemsWithImagesScreen : SampleScreen {
    override val destination = SampleDestination.LIST_ITEMS_WITH_IMAGES

    @Composable
    override fun Content() {
        SampleListScreen(metroViewModel<ListItemsWithImagesViewModel>())
    }
}

data object GridOfImagesScreen : SampleScreen {
    override val destination = SampleDestination.GRID_OF_IMAGES

    @Composable
    override fun Content() {
        SampleListScreen(metroViewModel<GridOfImagesViewModel>())
    }
}

/**
 * Content detail for one [ContentId], or the explicit not-found state when the route carried no
 * usable ID.
 *
 * A data class whose [key] embeds the full ID: Voyager keys its per-screen ViewModelStore by
 * `Screen.key`, so each ID gets its own ViewModel (and its own load) instead of sharing stale
 * state with the previously opened item. The ID reaches the ViewModel through an init action, not
 * a graph binding, because the ViewModel itself is graph-constructed.
 *
 * [artworkSize] is the size the tapped row rendered its artwork at. It is not content, so it does
 * not go to the ViewModel; the screen keeps it for the planned shared-element rollout, when the
 * detail can reuse the row's cached bitmap.
 *
 * The constructor stores the ID and artwork size as their wire strings, not as [ContentId] /
 * [ContentArtworkSize]: Voyager writes the Screen into the Activity's saved state as a
 * `java.io.Serializable`, and those model types are not serializable. The typed values are
 * recomputed from the strings after a restore.
 */
data class ContentDetailScreen(
    private val contentIdValue: String? = null,
    private val artworkValue: String? = null,
) : SampleScreen {
    val contentId: ContentId? get() = contentIdValue?.let(::contentIdOrNull)

    val artworkSize: ContentArtworkSize? get() = artworkValue?.let(ContentArtworkSize::parse)

    override val destination = SampleDestination.CONTENT_DETAIL

    override val key: ScreenKey = contentDetailScreenKey(contentId)

    @Composable
    override fun Content() {
        val viewModel: ContentDetailViewModel = metroViewModel()

        LaunchedEffect(contentId) {
            viewModel.sendAction(SageAction.InitWithString(contentId?.value.orEmpty()))
        }

        SampleListScreen(viewModel)
    }
}

/**
 * SAGE's shared settings screen, pushed from the top bar's menu as a tabless screen.
 *
 * The app contributes its rows through [net.sigmabeta.sage.sample.feature.settings.sampleSettingsContribution];
 * this wrapper reports the SAGE title, runs the foreground lifecycle, hosts the shared content and
 * maps the shared Component library event onto the app's component-library route.
 */
data object SettingsScreen : SampleScreen, TablessScreen {
    override val destination = SampleDestination.SETTINGS

    @Composable
    override fun Content() {
        val viewModel: SettingsViewModel = metroViewModel()
        val state by viewModel.uiStateActual.collectAsStateWithLifecycle()
        val navEffects = LocalSampleNavEffects.current

        LaunchedEffect(viewModel) {
            viewModel.uiEvents.collect { event -> navEffects.onEvent(settingsNavEvent(event)) }
        }

        SampleScreenTitle(state.title)

        ScreenLifecycleEffect(viewModel)

        SageSettingsContent(
            state = state,
            actionSink = viewModel,
            widthClass = LocalSampleWidthClass.current,
        )
    }
}

/** Maps the shared settings screen's one-shot events onto the app's navigation vocabulary. */
internal fun settingsNavEvent(event: SageEvent): SageEvent = when (event) {
    SageSettingsEvent.OpenComponentLibrary -> SageEvent.NavigateTo(
        destination = SampleDestination.COMPONENT_LIBRARY.destName,
        source = "SettingsViewModel",
    )

    else -> event
}

/**
 * SAGE's debug component gallery, reached from Settings' Developer section.
 *
 * The host applies the live style tweaks to the shared renderers, so the list is wrapped in it.
 */
data object ComponentLibraryScreen : SampleScreen {
    override val destination = SampleDestination.COMPONENT_LIBRARY

    @Composable
    override fun Content() {
        val viewModel = metroViewModel<ComponentLibraryViewModel>()
        val state by viewModel.uiStateActual.collectAsStateWithLifecycle()
        ComponentLibraryHost(state.listItems) { SampleListScreen(viewModel) }
    }
}

/**
 * Login, shown by the Sign-in gate while the client is Signed out.
 *
 * Not a [SampleScreen]: Login is no app destination, so no route, deep link or browser URL names
 * it and it never sits on a tab's stack. The gate hosts it in its own navigator instead.
 */
data object LoginScreen : Screen {
    @Composable
    override fun Content() {
        SampleListScreen(metroViewModel<LoginViewModel>())
    }
}

/**
 * Renders a SAGE [ListViewModel] (the sample's `SampleListViewModel`, or the Component
 * Library's, which extends SAGE's gallery model) with the shared
 * [net.sigmabeta.sage.ui.composables.Content] renderer.
 *
 * Every destination goes through this, so the only per-screen decisions are which view model it
 * resolves, what state it produces, and whether it replaces the shared list presentation
 * (Search overlays its field on the grid).
 *
 * The shared path owns three cross-cutting behaviours:
 * - **Chrome:** the screen's [net.sigmabeta.sage.list.ListStateActual.title] is reported through
 *   [SampleScreenTitle], so a dynamic title updates the shell's top bar.
 * - **Layout:** SAGE's `AdaptiveListScreen` picks `ListScreen` or `GridScreen` (staggered when the
 *   state asks for it) from the state's [net.sigmabeta.sage.list.ColumnType] and the window's
 *   [net.sigmabeta.sage.list.WidthClass]. A state that fits at most one column keeps the existing
 *   list presentation.
 * - **Lifecycle:** exactly one foreground pair is sent here by [ScreenLifecycleEffect] — [SageAction.Resume]
 *   when the active screen is visible and the host is in the foreground, [SageAction.Pause] when it
 *   is covered, left, or backgrounded. Screens outside the shell (previews, isolated render tests)
 *   get no owner and therefore no actions. SAGE's own title-change `Resume` is coalesced in
 *   [ListViewModel.sendAction], so feature side effects run once per foreground entry.
 */
@Composable
private fun SampleListScreen(
    viewModel: ListViewModel<*>,
    content: (@Composable (ListStateActual) -> Unit)? = null,
) {
    val state by viewModel.uiStateActual.collectAsStateWithLifecycle()
    val navEffects = LocalSampleNavEffects.current
    val widthClass = LocalSampleWidthClass.current

    // One-shot effects are forwarded, never stored: the flow has replay = 0, so recomposition or
    // popping and re-pushing this screen cannot replay an old navigation.
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event -> navEffects.onEvent(event) }
    }

    SampleScreenTitle(state.title)

    ScreenLifecycleEffect(viewModel)

    if (content != null) {
        content(state)
        return
    }

    val itemContent: @Composable (
        model: ListModel,
        sink: ActionSink,
        debug: Boolean,
        modifier: Modifier,
        padding: PaddingValues,
    ) -> Unit = { model, sink, debug, itemModifier, padding ->
        model.Content(sink = sink, debug = debug, mod = itemModifier, pad = padding)
    }

    val sideMargin = SCREEN_SIDE_MARGIN_DP.dp
    val screenModifier = Modifier.fillMaxSize()

    AdaptiveListScreen(
        state = state,
        actionSink = viewModel,
        showDebug = false,
        widthClass = widthClass,
        sideMargin = sideMargin,
        modifier = screenModifier,
        itemContent = itemContent,
    )
}

private const val SCREEN_SIDE_MARGIN_DP = 16
