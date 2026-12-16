package net.sigmabeta.sage.sample.feature.listitems
import net.sigmabeta.sage.sample.models.ContentArtworkSize
import net.sigmabeta.sage.sample.models.SampleItem

import net.sigmabeta.sage.appcomm.SageAction

/**
 * Actions the List Items with Images screen's rows carry.
 *
 * It is a separate vocabulary from [ListItemsAction] because the two screens are separate
 * destinations: the app forwards the same tap, but each view model decides what it means.
 */
sealed class ListItemsWithImagesAction : SageAction() {
    /** [artwork] is the row's own image size, carried for the planned shared-element rollout. */
    data class ItemClicked(
        val item: SampleItem,
        val artwork: ContentArtworkSize? = null,
    ) : ListItemsWithImagesAction()
}
