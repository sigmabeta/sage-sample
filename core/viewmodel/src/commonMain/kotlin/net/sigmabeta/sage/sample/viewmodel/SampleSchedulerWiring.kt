package net.sigmabeta.sage.sample.viewmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.list.SageScheduler
import net.sigmabeta.sage.sample.settings.SampleDelayManager

/**
 * The sample's coroutine wiring for a SAGE list view model: the [scheduler] over [dispatchers] and the
 * view model's own [coroutineScope], the settings-backed [loadDelayMillis], and the computation
 * [derivationDispatcher].
 *
 * [SampleListViewModel] uses it for every feature screen, and the Component Library's view model uses
 * it too, because SAGE's gallery view model is its base class and `SampleListViewModel` cannot be.
 * Build it lazily: a view model's dispatchers are injected after its base class is constructed.
 */
class SampleSchedulerWiring(
    private val dispatchers: SageDispatchers,
    private val delayManager: SampleDelayManager,
    private val coroutineScope: CoroutineScope,
) {
    /** SAGE's coroutine seam, backed by the view model's scope instead of an app-wide one. */
    val scheduler: SageScheduler = object : SageScheduler {
        override val dispatchers: SageDispatchers = this@SampleSchedulerWiring.dispatchers
        override val coroutineScope: CoroutineScope = this@SampleSchedulerWiring.coroutineScope
        override val delayManager = this@SampleSchedulerWiring.delayManager
    }

    /** The simulated load delay the Settings screen currently selects. */
    val loadDelayMillis: Long get() = delayManager.delayMillis()

    val derivationDispatcher: CoroutineDispatcher get() = dispatchers.computation
}
