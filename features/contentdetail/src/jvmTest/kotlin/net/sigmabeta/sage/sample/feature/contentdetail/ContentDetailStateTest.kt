package net.sigmabeta.sage.sample.feature.contentdetail
import net.sigmabeta.sage.testing.FakeStringProvider
import net.sigmabeta.sage.images.ArtworkCorner
import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.ContentDetailField
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.repository.CONTENT_DETAIL_OPERATION_NAME

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.components.CtaListModel
import net.sigmabeta.sage.components.EmptyStateListModel
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.HeroImageListModel
import net.sigmabeta.sage.components.HorizontalScrollerListModel
import net.sigmabeta.sage.components.ImageNameCaptionListModel
import net.sigmabeta.sage.components.LabelValueListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.LoadingItemListModel
import net.sigmabeta.sage.components.LoadingType
import net.sigmabeta.sage.components.SectionHeaderListModel
import net.sigmabeta.sage.components.SectionListModel
import net.sigmabeta.sage.components.WideItemListModel
import net.sigmabeta.sage.ui.Icon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentDetailStateTest {
    private val strings = FakeStringProvider.prefixed("str-")

    @Test
    fun `loading content maps every section to its loading shape`() {
        val sections = ContentDetailState().toListItems(strings).sections()

        assertEquals(5, sections.size)

        val hero = sections[0].sectionItems.single() as LoadingItemListModel
        assertEquals(LoadingType.BIG_IMAGE, hero.loadingType)

        val cta = sections[1].sectionItems.filterIsInstance<LoadingItemListModel>()
        assertEquals(5, cta.size)
        assertTrue(cta.all { it.loadingType == LoadingType.CTA })

        val details = sections[2].sectionItems.filterIsInstance<LoadingItemListModel>()
        assertEquals(
            LoadingType.SECTION_HEADER,
            details.first().loadingType,
        )
        assertEquals(
            4,
            details.count { it.loadingType == LoadingType.LABEL_VALUE },
        )

        val related = sections[3].sectionItems
        val relatedScroller = related.filterIsInstance<HorizontalScrollerListModel>().single()
        val relatedLoading = relatedScroller.scrollingItems
            .filterIsInstance<LoadingItemListModel>()
        assertTrue(relatedLoading.isNotEmpty())
        assertTrue(relatedLoading.all { it.loadingType == LoadingType.WIDE_ITEM })

        val items = sections[4].sectionItems
        assertEquals(
            LoadingType.SECTION_HEADER,
            items.filterIsInstance<LoadingItemListModel>().first().loadingType,
        )
        assertEquals(
            8,
            items.filterIsInstance<LoadingItemListModel>()
                .count { it.loadingType == LoadingType.TEXT_CAPTION_IMAGE },
        )
    }

    @Test
    fun `the title falls back to the destination name until content loads`() {
        val loading = ContentDetailState().title(strings)

        assertEquals("str-CONTENT_DETAIL_TITLE", loading.title)
        assertTrue(loading.shouldShowBack)
    }

    @Test
    fun `uninitialized content renders no rows until a load starts`() {
        val state = ContentDetailState(LCE.Uninitialized)

        assertTrue(state.toListItems(strings).isEmpty())
        val title = state.title(strings)
        assertEquals("str-CONTENT_DETAIL_TITLE", title.title)
        assertTrue(title.shouldShowBack)
    }

    @Test
    fun `not-found content renders one localized empty state and keeps Back`() {
        val state = ContentDetailState(LCE.Content(null))

        val rows = state.toListItems(strings)
        val empty = rows.filterIsInstance<EmptyStateListModel>().single()
        assertEquals("str-CONTENT_DETAIL_NOT_FOUND", empty.explanation)
        assertTrue(rows.none { it is ErrorStateListModel })
        assertTrue(state.title(strings).shouldShowBack)
    }

    @Test
    fun `not-found content keeps the fallback title`() {
        val notFound = ContentDetailState(LCE.Content(null)).title(strings)

        assertEquals("str-CONTENT_DETAIL_TITLE", notFound.title)
        assertTrue(notFound.shouldShowBack)
    }

    @Test
    fun `loaded content titles the screen with the item`() {
        val loaded = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE)).title(strings)

        assertEquals(CONTENT_DETAIL_FIXTURE.title, loaded.title)
        assertTrue(loaded.shouldShowBack)
    }

    @Test
    fun `the hero section uses the deterministic cover request`() {
        val hero = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE))
            .toListItems(strings)
            .sections()[0]
            .sectionItems
            .single() as HeroImageListModel

        assertEquals(
            "generated://list-items/1?width=528&height=704",
            hero.sourceInfo.info,
        )
        assertEquals(CONTENT_DETAIL_FIXTURE.title, hero.contentDescription)
        assertEquals(Icon.Album, hero.imagePlaceholder)
        assertEquals(ContentDetailAction.HeroClicked, hero.clickAction)
    }

    @Test
    fun `the cta section renders the generated actions`() {
        val cta = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE))
            .toListItems(strings)
            .sections()[1]
            .sectionItems
            .filterIsInstance<CtaListModel>()
            .drop(1) // the favorite toggle leads the section

        assertEquals(listOf("First action", "Second action"), cta.map { it.name })
        assertEquals(listOf(Icon.Calendar, Icon.Tag), cta.map { it.icon })
        assertEquals(
            listOf(
                ContentDetailAction.CtaClicked("First action"),
                ContentDetailAction.CtaClicked("Second action"),
            ),
            cta.map { it.clickAction },
        )
    }

    @Test
    fun `an unfavorited detail leads with an add-favorite toggle`() {
        val toggle = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE), isFavorite = false)
            .toListItems(strings)
            .sections()[1]
            .sectionItems
            .filterIsInstance<CtaListModel>()
            .first()

        assertEquals(Icon.FavoriteEmpty, toggle.icon)
        assertEquals("str-CONTENT_DETAIL_FAVORITE_ADD", toggle.name)
        assertEquals(ContentDetailAction.ToggleFavorite, toggle.clickAction)
    }

    @Test
    fun `a favorited detail leads with a remove-favorite toggle`() {
        val toggle = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE), isFavorite = true)
            .toListItems(strings)
            .sections()[1]
            .sectionItems
            .filterIsInstance<CtaListModel>()
            .first()

        assertEquals(Icon.FavoriteFilled, toggle.icon)
        assertEquals("str-CONTENT_DETAIL_FAVORITE_REMOVE", toggle.name)
        assertEquals(ContentDetailAction.ToggleFavorite, toggle.clickAction)
    }

    @Test
    fun `the toggle does not exist while loading or for an unknown id`() {
        val loading = ContentDetailState().toListItems(strings).sections()[1].sectionItems
        val notFound = ContentDetailState(LCE.Content(null)).toListItems(strings)

        assertTrue(loading.none { it is CtaListModel })
        assertTrue(notFound.none { it is CtaListModel })
    }

    @Test
    fun `the details section renders generated label value rows`() {
        val details = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE))
            .toListItems(strings)
            .sections()[2]
            .sectionItems

        val header = details.first() as SectionHeaderListModel
        assertEquals("str-CONTENT_DETAIL_SECTION_DETAILS", header.title)

        val rows = details.filterIsInstance<LabelValueListModel>()
        assertEquals(listOf("Alpha label", "Beta label"), rows.map { it.label })
        assertEquals(listOf("One", "Two"), rows.map { it.value })
    }

    @Test
    fun `blank generated fields are omitted`() {
        val details = ContentDetailState(
            LCE.Content(
                CONTENT_DETAIL_FIXTURE.copy(
                    details = listOf(
                        ContentDetailField(label = "Kept", value = "Value"),
                        ContentDetailField(label = "", value = "No label"),
                        ContentDetailField(label = "No value", value = " "),
                    ),
                ),
            ),
        )
            .toListItems(strings)
            .sections()[2]
            .sectionItems
            .filterIsInstance<LabelValueListModel>()

        assertEquals(listOf("Kept"), details.map { it.label })
    }

    @Test
    fun `the related section scrolls deterministic wide items`() {
        val related = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE))
            .toListItems(strings)
            .sections()[3]
            .sectionItems

        assertEquals(
            "str-CONTENT_DETAIL_SECTION_RELATED",
            (related.first() as SectionHeaderListModel).title,
        )

        val scroller = related.filterIsInstance<HorizontalScrollerListModel>().single()
        val items = scroller.scrollingItems.filterIsInstance<WideItemListModel>()
        assertEquals(listOf("Alpha", "Beta"), items.map { it.name })
        assertEquals(
            listOf(
                "generated://content-detail/related/list-items:1/1?width=128&height=128",
                "generated://content-detail/related/list-items:1/2?width=128&height=128",
            ),
            items.map { it.sourceInfo.info },
        )
        assertEquals(
            listOf(
                ContentDetailAction.RelatedClicked(
                    contentId = ContentId("content-detail:related:list-items:1:1"),
                    artwork = ContentArtworkSize(128, 128, ArtworkCorner.Rounded(8)),
                ),
                ContentDetailAction.RelatedClicked(
                    contentId = ContentId("content-detail:related:list-items:1:2"),
                    artwork = ContentArtworkSize(128, 128, ArtworkCorner.Rounded(8)),
                ),
            ),
            items.map { it.clickAction },
        )
    }

    @Test
    fun `the items section maps generated items to image name caption rows`() {
        val items = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE))
            .toListItems(strings)
            .sections()[4]
            .sectionItems

        assertEquals(
            "str-CONTENT_DETAIL_SECTION_ITEMS",
            (items.first() as SectionHeaderListModel).title,
        )

        val rows = items.filterIsInstance<ImageNameCaptionListModel>()
        assertEquals(listOf("One", "Two"), rows.map { it.name })
        assertEquals(listOf("Ann", "Bob"), rows.map { it.caption })
        assertEquals(
            listOf(
                "generated://content-detail/item/list-items:1/1?width=128&height=128",
                "generated://content-detail/item/list-items:1/2?width=128&height=128",
            ),
            rows.map { it.sourceInfo.info },
        )
        rows.forEach { row -> assertEquals(Icon.Person, row.imagePlaceholder) }
        assertEquals(
            listOf(
                ContentDetailAction.ItemClicked(
                    contentId = ContentId("content-detail:item:list-items:1:1"),
                    artwork = ContentArtworkSize(128, 128, ArtworkCorner.Circle),
                ),
                ContentDetailAction.ItemClicked(
                    contentId = ContentId("content-detail:item:list-items:1:2"),
                    artwork = ContentArtworkSize(128, 128, ArtworkCorner.Circle),
                ),
            ),
            rows.map { it.clickAction },
        )
    }

    @Test
    fun `error content maps to an error state`() {
        val rows = ContentDetailState(
            LCE.Error(
                CONTENT_DETAIL_OPERATION_NAME,
                IllegalStateException("boom"),
            ),
        )
            .toListItems(strings)

        val error = rows.filterIsInstance<ErrorStateListModel>().single()
        assertEquals(CONTENT_DETAIL_OPERATION_NAME, error.failedOperationName)
        assertEquals("boom", error.error.message)
    }

    @Test
    fun `the not-found state has stable model identity`() {
        val first = ContentDetailState(LCE.Content(null)).toActual(strings)
        val second = ContentDetailState(LCE.Content(null)).toActual(strings)

        assertEquals(first.listItems.map { it.dataId }, second.listItems.map { it.dataId })
    }

    @Test
    fun `the rendered list has no duplicate top-level ids`() {
        val state = ContentDetailState(LCE.Content(CONTENT_DETAIL_FIXTURE))
        val actual = state.toActual(strings)

        val ids = actual.listItems.map { it.dataId }
        assertEquals(ids.size, ids.distinct().size)
        assertFalse(actual.listItems.any { it is ErrorStateListModel })
    }

    /** Unwraps every top-level section; the screen renders exactly one section per feature block. */
    private fun List<ListModel>.sections(): List<SectionListModel> =
        filterIsInstance<SectionListModel>().also { sections ->
            assertEquals(size, sections.size)
        }
}
