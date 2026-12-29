package net.sigmabeta.sage.sample.feature.home

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.components.EmptyStateListModel
import net.sigmabeta.sage.components.ErrorStateListModel
import net.sigmabeta.sage.components.ListModel
import net.sigmabeta.sage.components.TitleBarModel
import net.sigmabeta.sage.home.HomeModule
import net.sigmabeta.sage.home.HomeModuleSection
import net.sigmabeta.sage.home.HomeSectionState
import net.sigmabeta.sage.home.toListItems
import net.sigmabeta.sage.list.ListState
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.ui.Icon
import net.sigmabeta.sage.ui.StringProvider

/**
 * Home's content, declared as a SAGE [ListState].
 *
 * [sections] is one slot per configured [HomeModule], in priority order, using SAGE's
 * [HomeSectionState]. Each slot owns its own [LCE] and renders through SAGE's `toListItems()`, so a
 * slow or failed row never blocks the rows around it. The screen keeps only its own empty and
 * all-error policy below.
 */
data class HomeState(
    val sections: ImmutableList<HomeSectionState> = persistentListOf(),
) : ListState() {
    override fun title(stringProvider: StringProvider) =
        TitleBarModel(
            title = stringProvider.getString(SampleStringId.HOME_TITLE),
            shouldShowBack = false,
        )

    override fun toListItems(stringProvider: StringProvider): List<ListModel> =
        screenLevelItems(stringProvider) ?: sections.flatMap { it.toListItems() }

    /**
     * The one row that replaces per-module rows once the whole plan has settled to a terminal,
     * screen-level state: every module failed, or every module resolved to no content.
     *
     * Returns null while any section has not emitted at all: a freshly built plan (including the
     * brief [HomeViewModel.replacePlan] window) is indistinguishable from Empty demo mode by
     * [LCE] value alone, because a module that hides itself also publishes `Uninitialized`.
     * [HomeSectionState.hasEmitted] is what tells the two apart, so the empty state waits for
     * every module to report once and loading never flashes it.
     */
    private fun screenLevelItems(stringProvider: StringProvider): List<ListModel>? {
        if (sections.any { !it.hasEmitted }) return null
        return when {
            sections.isNotEmpty() && sections.all { it.lce is LCE.Error } -> listOf(
                ErrorStateListModel(
                    failedOperationName = HOME_LOAD_OPERATION,
                    errorString = stringProvider.getString(SampleStringId.HOME_ALL_ERROR),
                    error = (sections.first().lce as LCE.Error).error,
                ),
            )

            sections.all { it.lce.resolvesToNoItems() } -> listOf(
                EmptyStateListModel(
                    icon = Icon.Home,
                    explanation = stringProvider.getString(SampleStringId.HOME_EMPTY),
                    showCrossOut = false,
                ),
            )

            else -> null
        }
    }

    private fun LCE<HomeModuleSection>.resolvesToNoItems(): Boolean = when (this) {
        LCE.Uninitialized -> true
        is LCE.Content -> data.items.isEmpty()
        else -> false
    }
}

/** Operation name for the screen-level plan result, when per-module operations are not shown. */
private const val HOME_LOAD_OPERATION = "home.load"
