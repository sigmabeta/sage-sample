package net.sigmabeta.sage.sample.feature.listitems
import net.sigmabeta.sage.sample.models.contentDetailRoute
import net.sigmabeta.sage.sample.models.ContentId

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.list.PagedWindowController
import net.sigmabeta.sage.sample.viewmodel.SampleListViewModel
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.sample.repository.SampleItemRepository

/**
 * List Items with Images' view model.
 *
 * It loads through the same [SampleItemRepository] as List Items, but opens a window and fetches
 * one page at a time instead of the whole generated set. SAGE's [PagedWindowController] owns the
 * window and its paging rules; this class feeds it the repository call, mirrors each window into
 * the state, and keeps the screen's own click action.
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class ListItemsWithImagesViewModel(
    override val stringProvider: StringProvider,
    override val analytics: Analytics,
    override val dispatchers: SageDispatchers,
    override val delayManager: SampleDelayManager,
    private val repository: SampleItemRepository,
) : SampleListViewModel<ListItemsWithImagesState>() {
    override val screenIdentifier = AnalyticsScreen.NONE

    private val paging = samplePagedWindowController(
        scope = viewModelScope,
        operationName = LIST_ITEMS_WITH_IMAGES_OPERATION_NAME,
        pageSize = LIST_ITEMS_WITH_IMAGES_PAGE_SIZE,
        dispatchers = dispatchers,
        delayManager = delayManager,
    ) { offset, limit -> repository.load(offset = offset, limit = limit).first() }

    override fun initialState(): ListItemsWithImagesState = ListItemsWithImagesState()

    init {
        paging.windows
            .onEach { window -> updateStateNow { it.copy(window = window) } }
            .launchIn(viewModelScope)
        sendAction(SageAction.InitNoArgs)
    }

    override fun handleAction(action: SageAction) {
        if (paging.handleAction(action)) return

        when (action) {
            is ListItemsWithImagesAction.ItemClicked -> emitEvent(
                SageEvent.NavigateTo(
                    destination = contentDetailRoute(
                        ContentId("list-items-with-images:${action.item.id}"),
                        action.artwork,
                    ),
                    source = "ListItemsWithImagesViewModel",
                ),
            )

            else -> Unit
        }
    }
}
