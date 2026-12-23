package net.sigmabeta.sage.sample.feature.contentdetail
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.repository.ContentDetailRepository
import net.sigmabeta.sage.sample.repository.FavoriteChange
import net.sigmabeta.sage.sample.repository.FavoritesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import net.sigmabeta.sage.sample.models.ContentItem
import net.sigmabeta.sage.sample.models.RelatedContent
import net.sigmabeta.sage.sample.models.ContentAction
import net.sigmabeta.sage.sample.models.ContentDetailField
import net.sigmabeta.sage.sample.models.ContentDetail

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.ui.Icon

/**
 * Repository seam used by the view model tests.
 *
 * Each requested ID gets its own replayed [MutableSharedFlow], so the test decides exactly when a
 * value for a given address reaches the view model, and a stale ID's stream can be driven after
 * the view model has moved on. No real delays, no background threads.
 */
internal class FakeContentDetailRepository : ContentDetailRepository {
    private val streams = mutableMapOf<ContentId, MutableSharedFlow<LCE<ContentDetail?>>>()

    /** Every ID the view model asked for, in request order. */
    val requestedIds = mutableListOf<ContentId>()

    override fun load(contentId: ContentId): Flow<LCE<ContentDetail?>> {
        requestedIds += contentId
        return streamFor(contentId)
    }

    suspend fun emit(contentId: ContentId, value: LCE<ContentDetail?>) {
        streamFor(contentId).emit(value)
    }

    private fun streamFor(contentId: ContentId): MutableSharedFlow<LCE<ContentDetail?>> =
        streams.getOrPut(contentId) {
            MutableSharedFlow(replay = 1, extraBufferCapacity = 1)
        }
}

/** A [FavoritesRepository] held in memory; [accept] `false` makes every change fail. */
internal class FakeFavoritesRepository : FavoritesRepository {
    /** What [favorites] emits. */
    val held = MutableStateFlow<Set<ContentId>>(emptySet())

    /** What is saved; differs from [held] while the favorites have not loaded. */
    var stored = emptySet<ContentId>()
    var accept = true

    /** Every `setFavorite` call, in order. */
    val requests = mutableListOf<Pair<ContentId, Boolean>>()

    override val favorites: Flow<Set<ContentId>> = held

    override suspend fun setFavorite(contentId: ContentId, favorite: Boolean): FavoriteChange {
        requests += contentId to favorite
        if (!accept) return FavoriteChange.FAILED
        val before = stored
        stored = if (favorite) before + contentId else before - contentId
        held.value = stored
        return if (stored == before) FavoriteChange.UNCHANGED else FavoriteChange.CHANGED
    }
}

/** A small content detail fixture with stable, easy-to-assert values. */
internal val CONTENT_DETAIL_FIXTURE = ContentDetail(
    id = ContentId("list-items:1"),
    title = "Fugiat lorem ipsum",
    details = listOf(
        ContentDetailField(label = "Alpha label", value = "One"),
        ContentDetailField(label = "Beta label", value = "Two"),
    ),
    actions = listOf(
        ContentAction(label = "First action", icon = Icon.Calendar),
        ContentAction(label = "Second action", icon = Icon.Tag),
    ),
    related = listOf(
        RelatedContent(id = 1L, name = "Alpha"),
        RelatedContent(id = 2L, name = "Beta"),
    ),
    items = listOf(
        ContentItem(id = 1L, name = "One", caption = "Ann"),
        ContentItem(id = 2L, name = "Two", caption = "Bob"),
    ),
)
