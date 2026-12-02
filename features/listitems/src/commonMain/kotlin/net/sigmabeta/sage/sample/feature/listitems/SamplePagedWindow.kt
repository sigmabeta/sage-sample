package net.sigmabeta.sage.sample.feature.listitems

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.list.PagedWindowController
import net.sigmabeta.sage.sample.models.SampleItem
import net.sigmabeta.sage.sample.settings.SampleDelayManager

/**
 * A SAGE [PagedWindowController] over one of the sample's paged repositories.
 *
 * Every page goes through the sample's single asynchronous seam: the Settings delay, then
 * [load] on the disk dispatcher. Rows are distinct by [SampleItem.id].
 */
internal fun samplePagedWindowController(
    scope: CoroutineScope,
    operationName: String,
    pageSize: Int,
    dispatchers: SageDispatchers,
    delayManager: SampleDelayManager,
    load: suspend (offset: Int, limit: Int) -> LCE<List<SampleItem>>,
): PagedWindowController<SampleItem> = PagedWindowController(
    scope = scope,
    operationName = operationName,
    pageSize = pageSize,
    idOf = { it.id },
) { offset, limit ->
    val delayMillis = delayManager.delayMillis()
    if (delayMillis > 0L) delay(delayMillis)

    withContext(dispatchers.disk) { load(offset, limit) }
}
