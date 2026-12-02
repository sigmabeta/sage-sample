package net.sigmabeta.sage.sample.feature.listitems
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.images.ArtworkCorner
import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.SampleItem

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.components.EmptyStateListModel
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.GridImageListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingType
import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.list.ColumnType
import net.sigmabeta.sage.list.ListState
import net.sigmabeta.sage.list.PagedWindow
import net.sigmabeta.sage.list.PaginationType
import net.sigmabeta.sage.list.toListItems
import net.sigmabeta.sage.ui.Icon
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.sample.repository.GRID_OF_IMAGES_OPERATION_NAME

/**
 * Grid of Images' content, declared as a SAGE [ListState].
 *
 * It maps the same generated [SampleItem] data as the List Items screens to
 * [GridImageListModel]s. The [ColumnType.Regular] declaration is what makes the shared screen
 * choose SAGE's `GridScreen`: 160 dp cells give two columns on a compact window and more as it
 * widens.
 *
 * The grid is a [PaginationType.Standard] window held as a SAGE [PagedWindow]: its loading flags add
 * an inline boundary loader while a page is in flight. Loaders only appear beside non-empty
 * content, so an initial empty result still renders the one localized [EmptyStateListModel] and a
 * failed load still renders the one localized [ErrorStateListModel] naming the operation.
 */
data class GridOfImagesState(
    val window: PagedWindow<SampleItem> = PagedWindow(
        content = LCE.Loading(GRID_OF_IMAGES_OPERATION_NAME),
    ),
) : ListState() {
    /** Convenience for fixtures and tests: a window that holds [content] and nothing else. */
    constructor(content: LCE<List<SampleItem>>) : this(PagedWindow(content = content))

    /** The window's rows, or the state of its first page. */
    val content: LCE<List<SampleItem>> get() = window.content

    override val columnType = ColumnType.Regular(GRID_OF_IMAGES_CELL_WIDTH_DP)

    override val paginationType: PaginationType.Standard = PaginationType.Standard(
        loadingType = LoadingType.SQUARE,
        pageSize = GRID_OF_IMAGES_PAGE_SIZE,
    )

    override fun title(stringProvider: StringProvider) =
        TitleBarModel(
            title = stringProvider.getString(SampleStringId.GRID_OF_IMAGES_TITLE),
            shouldShowBack = true,
        )

    override fun toListItems(stringProvider: StringProvider): List<ListModel> =
        when (val loaded = window.content) {
            is LCE.Error -> listOf(
                ErrorStateListModel(
                    failedOperationName = GRID_OF_IMAGES_OPERATION_NAME,
                    errorString = stringProvider.getString(SampleStringId.GRID_OF_IMAGES_ERROR),
                    error = loaded.error,
                ),
            )

            is LCE.Content -> if (loaded.data.isEmpty()) {
                listOf(emptyState(stringProvider))
            } else {
                window.toListItems(
                    pagination = paginationType,
                    operationName = GRID_OF_IMAGES_OPERATION_NAME,
                ) { _, item -> cell(item) }
            }

            is LCE.Loading,
            LCE.Uninitialized -> loading(
                operationName = GRID_OF_IMAGES_OPERATION_NAME,
                loadingType = LoadingType.SQUARE,
                loadingItemCount = LOADING_ITEM_COUNT,
            )
        }

    private fun cell(item: SampleItem) = GridImageListModel(
        dataId = item.id,
        name = item.name,
        sourceInfo = imageSourceFor(
            item = item,
            seedPrefix = GRID_OF_IMAGES_SEED_PREFIX,
            imageSize = GRID_OF_IMAGES_IMAGE_SIZE,
        ),
        imagePlaceholder = Icon.Person,
        clickAction = GridOfImagesAction.ItemClicked(
            contentId = gridOfImagesContentId(item.id),
            artwork = ContentArtworkSize(
                width = GRID_OF_IMAGES_IMAGE_SIZE,
                height = GRID_OF_IMAGES_IMAGE_SIZE,
                corner = ArtworkCorner.Rounded(GRID_OF_IMAGES_CORNER_RADIUS_DP),
            ),
        ),
    )

    private fun emptyState(stringProvider: StringProvider) = EmptyStateListModel(
        icon = Icon.Album,
        explanation = stringProvider.getString(SampleStringId.GRID_OF_IMAGES_EMPTY),
        showCrossOut = false,
    )

    private companion object {
        const val LOADING_ITEM_COUNT = 10
    }
}

/** Cells fetched per page by Grid of Images' standard paging window. */
const val GRID_OF_IMAGES_PAGE_SIZE = 20

private const val GRID_OF_IMAGES_SEED_PREFIX = "grid-of-images"

/**
 * The generated bitmap's pixel size. It is larger than a 160 dp grid cell so the image stays
 * sharp on high-density screens; the size is not part of the seed.
 */
private const val GRID_OF_IMAGES_IMAGE_SIZE = 256

/** The cell's [ElevatedRoundRect] radius, so the detail's clip starts from the cell's shape. */
private const val GRID_OF_IMAGES_CORNER_RADIUS_DP = 16

/** The preferred grid cell width; SAGE divides the window's width class by this. */
private const val GRID_OF_IMAGES_CELL_WIDTH_DP = 160
