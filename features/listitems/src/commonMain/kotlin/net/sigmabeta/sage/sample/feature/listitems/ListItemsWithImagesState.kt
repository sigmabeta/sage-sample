package net.sigmabeta.sage.sample.feature.listitems
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.images.ArtworkCorner
import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.SampleItem

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.components.EmptyStateListModel
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.ImageNameCaptionListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingType
import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.images.SourceInfo
import net.sigmabeta.sage.list.ListState
import net.sigmabeta.sage.list.PagedWindow
import net.sigmabeta.sage.list.PaginationType
import net.sigmabeta.sage.list.toListItems
import net.sigmabeta.sage.images.coil.GeneratedImageFetcher
import net.sigmabeta.sage.ui.Icon
import net.sigmabeta.sage.ui.StringProvider

/**
 * List Items with Images' content, declared as a SAGE [ListState].
 *
 * The rows carry the same generated [SampleItem] data as List Items, but each one renders as an
 * [ImageNameCaptionListModel]. Its [SourceInfo] is a `generated://` URL: SAGE's `:common:images-coil`'
 * Coil fetcher turns that URL into deterministic artwork, so the same item always shows the same
 * image without shipping any bitmap assets.
 *
 * The screen is a [PaginationType.Standard] window held as a SAGE [PagedWindow]: its loading flags
 * add an inline boundary loader while a page is in flight. Loaders only appear beside non-empty
 * content, so an initial empty result still renders the one localized [EmptyStateListModel] and a
 * failed load still renders the one localized [ErrorStateListModel] naming the operation.
 */
data class ListItemsWithImagesState(
    val window: PagedWindow<SampleItem> = PagedWindow(
        content = LCE.Loading(LIST_ITEMS_WITH_IMAGES_OPERATION_NAME),
    ),
) : ListState() {
    /** Convenience for fixtures and tests: a window that holds [content] and nothing else. */
    constructor(content: LCE<List<SampleItem>>) : this(PagedWindow(content = content))

    /** The window's rows, or the state of its first page. */
    val content: LCE<List<SampleItem>> get() = window.content

    override val paginationType: PaginationType.Standard = PaginationType.Standard(
        loadingType = LoadingType.TEXT_CAPTION_IMAGE,
        pageSize = LIST_ITEMS_WITH_IMAGES_PAGE_SIZE,
    )

    override fun title(stringProvider: StringProvider) =
        TitleBarModel(
            title = stringProvider.getString(SampleStringId.LIST_ITEMS_WITH_IMAGES_TITLE),
            shouldShowBack = true,
        )

    override fun toListItems(stringProvider: StringProvider): List<ListModel> =
        when (val loaded = window.content) {
            is LCE.Error -> listOf(
                ErrorStateListModel(
                    failedOperationName = LIST_ITEMS_WITH_IMAGES_OPERATION_NAME,
                    errorString = stringProvider.getString(
                        SampleStringId.LIST_ITEMS_WITH_IMAGES_ERROR,
                    ),
                    error = loaded.error,
                ),
            )

            is LCE.Content -> if (loaded.data.isEmpty()) {
                listOf(emptyState(stringProvider))
            } else {
                window.toListItems(
                    pagination = paginationType,
                    operationName = LIST_ITEMS_WITH_IMAGES_OPERATION_NAME,
                ) { _, item -> row(item) }
            }

            is LCE.Loading,
            LCE.Uninitialized -> loading(
                operationName = LIST_ITEMS_WITH_IMAGES_OPERATION_NAME,
                loadingType = LoadingType.TEXT_CAPTION_IMAGE,
                loadingItemCount = LOADING_ITEM_COUNT,
            )
        }

    private fun row(item: SampleItem) = ImageNameCaptionListModel(
        dataId = item.id,
        name = item.name,
        caption = item.caption,
        sourceInfo = imageSourceFor(item),
        imagePlaceholder = Icon.Person,
        clickAction = ListItemsWithImagesAction.ItemClicked(
            item = item,
            artwork = ContentArtworkSize(
                width = LIST_ITEMS_WITH_IMAGES_IMAGE_SIZE,
                height = LIST_ITEMS_WITH_IMAGES_IMAGE_SIZE,
                // The row's thumbnail is a circle.
                corner = ArtworkCorner.Circle,
            ),
        ),
    )

    private fun emptyState(stringProvider: StringProvider) = EmptyStateListModel(
        icon = Icon.Person,
        explanation = stringProvider.getString(SampleStringId.LIST_ITEMS_WITH_IMAGES_EMPTY),
        showCrossOut = false,
    )

    private companion object {
        const val LOADING_ITEM_COUNT = 10
    }
}

/**
 * The deterministic image request for [item].
 *
 * The URL's path is the seed and its query only selects the rendered size, so the artwork is
 * stable across app runs and independent of the image's display size. [seedPrefix] keeps one
 * screen's seeds distinct from any other `generated://` artwork in the app.
 */
internal fun imageSourceFor(
    item: SampleItem,
    seedPrefix: String = LIST_ITEMS_WITH_IMAGES_SEED_PREFIX,
    imageSize: Int = LIST_ITEMS_WITH_IMAGES_IMAGE_SIZE,
): SourceInfo = SourceInfo(
    GeneratedImageFetcher.urlFor(
        seed = "$seedPrefix/${item.id}",
        width = imageSize,
        height = imageSize,
    ),
)

/** API operation name for List Items with Images' LCE loading and error rows. */
const val LIST_ITEMS_WITH_IMAGES_OPERATION_NAME = "list-items-with-images"

/** Rows fetched per page by List Items with Images' standard paging window. */
const val LIST_ITEMS_WITH_IMAGES_PAGE_SIZE = 10

private const val LIST_ITEMS_WITH_IMAGES_SEED_PREFIX = "list-items-with-images"

/**
 * The generated bitmap's pixel size. It is larger than the 56 dp row thumbnail so the image stays
 * sharp on high-density screens; the size is not part of the seed.
 */
private const val LIST_ITEMS_WITH_IMAGES_IMAGE_SIZE = 128
