package net.sigmabeta.sage.sample.feature.contentdetail
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.models.contentIdOrNull
import net.sigmabeta.sage.sample.models.contentDetailRoute
import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.ContentId

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.sample.telemetry.SampleAction
import net.sigmabeta.sage.sample.viewmodel.SampleListViewModel
import net.sigmabeta.sage.telemetry.Telemetry
import net.sigmabeta.sage.telemetry.TelemetryDetail
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.sample.repository.CONTENT_DETAIL_OPERATION_NAME
import net.sigmabeta.sage.sample.repository.ContentDetailRepository
import net.sigmabeta.sage.sample.repository.FavoriteChange
import net.sigmabeta.sage.sample.repository.FavoritesRepository

/**
 * Content detail's view model.
 *
 * The addressed [ContentId] arrives from the screen through [SageAction.InitWithString], not from
 * the graph: `ContentDetailScreen` is a parameterized destination with its own view model per ID,
 * and the action is how that ID reaches this instance. A missing or invalid ID never reaches the
 * repository — it publishes the explicit not-found state ([LCE.Content] with a `null` payload).
 *
 * [SageAction.InitNoArgs] is only the screen-view report the base class logs; it does not load.
 * Collection runs in `viewModelScope` via [runInBackground], so it stops when the screen's
 * ViewModel is cleared and waits for the duration selected on the Settings screen. A second
 * `InitWithString` cancels the previous load, so an old ID's late emission cannot overwrite the
 * new screen state.
 *
 * Related rows and content parts address their own detail IDs (parent-qualified, so the opened
 * detail keeps that row's name and artwork) and push another detail, so Back returns through the
 * chain. The hero and generated call-to-action rows have no destination and still report their
 * text in a snackbar.
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class ContentDetailViewModel(
    override val stringProvider: StringProvider,
    override val analytics: Analytics,
    override val dispatchers: SageDispatchers,
    override val delayManager: SampleDelayManager,
    private val repository: ContentDetailRepository,
    private val favorites: FavoritesRepository,
    private val telemetry: Telemetry,
) : SampleListViewModel<ContentDetailState>() {
    override val screenIdentifier = AnalyticsScreen.NONE

    override fun initialState(): ContentDetailState = ContentDetailState()

    private var loadJob: Job? = null
    private var favoritesJob: Job? = null

    init {
        sendAction(SageAction.InitNoArgs)
    }

    override fun handleAction(action: SageAction) {
        when (action) {
            is SageAction.InitNoArgs -> Unit

            is SageAction.InitWithString -> {
                val contentId = contentIdOrNull(action.arg)
                if (contentId == null) {
                    showNotFound()
                } else {
                    load(contentId)
                }
            }

            is ContentDetailAction.HeroClicked -> {
                val title = (state.value.content as? LCE.Content)?.data?.title
                if (title != null) showClickedName(title)
            }

            is ContentDetailAction.CtaClicked -> showClickedName(action.label)

            is ContentDetailAction.ToggleFavorite -> toggleFavorite()

            is ContentDetailAction.ItemClicked -> navigateTo(action.contentId, action.artwork)

            is ContentDetailAction.RelatedClicked -> navigateTo(action.contentId, action.artwork)

            else -> Unit
        }
    }

    private fun load(contentId: ContentId) {
        loadJob?.cancel()
        // Publish the address alongside the loading state: the hero is seeded by it, so the screen
        // can show the destination's own artwork from its first composition (and the shared
        // element exists for the push transition) instead of a generic loading row.
        updateState {
            it.copy(
                contentId = contentId,
                content = LCE.Loading(CONTENT_DETAIL_OPERATION_NAME),
            )
        }

        observeFavorite(contentId)

        loadJob = repository.load(contentId)
            .onEach { content ->
                updateState { it.copy(content = content) }
            }
            .runInBackground()
    }

    /** Mirrors whether the signed-in User has favorited [contentId] into the state. */
    private fun observeFavorite(contentId: ContentId) {
        favoritesJob?.cancel()
        favoritesJob = favorites.favorites
            .onEach { ids -> updateState { it.copy(isFavorite = contentId in ids) } }
            .runInBackground()
    }

    /** Flips the favorite; the repository's flow updates the state, a failure shows a snackbar. */
    private fun toggleFavorite() {
        val current = state.value
        val contentId = current.contentId ?: return
        if (current.content !is LCE.Content) return
        val wanted = !current.isFavorite
        viewModelScope.launch {
            when (favorites.setFavorite(contentId, wanted)) {
                // On or off, never which content.
                FavoriteChange.CHANGED ->
                    telemetry.recordAction(SampleAction.FAVORITE_TOGGLED, TelemetryDetail.of(wanted))

                // Tapped before the favorites had loaded: the user changed nothing.
                FavoriteChange.UNCHANGED -> Unit

                FavoriteChange.FAILED -> emitEvent(
                    SageEvent.ShowSnackbar(
                        message = stringProvider.getString(SampleStringId.CONTENT_DETAIL_FAVORITE_FAILED),
                        withDismissAction = false,
                        source = "ContentDetailViewModel",
                    ),
                )
            }
        }
    }

    /** A missing or malformed ID is a defined destination state, not an error. */
    private fun showNotFound() {
        loadJob?.cancel()
        favoritesJob?.cancel()
        updateState { it.copy(contentId = null, content = LCE.Content(null), isFavorite = false) }
    }

    /** Pushes another detail on the active tab; Back returns to this one. */
    private fun navigateTo(contentId: ContentId, artwork: ContentArtworkSize?) {
        emitEvent(
            SageEvent.NavigateTo(
                destination = contentDetailRoute(contentId, artwork),
                source = "ContentDetailViewModel",
            ),
        )
    }

    private fun showClickedName(name: String) {
        emitEvent(
            SageEvent.ShowSnackbar(
                message = stringProvider.getStringOneArg(
                    SampleStringId.CONTENT_DETAIL_ITEM_CLICKED,
                    name,
                ),
                withDismissAction = false,
                source = "ContentDetailViewModel",
            ),
        )
    }
}
