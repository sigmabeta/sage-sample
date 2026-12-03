package net.sigmabeta.sage.sample.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.list.ListState
import net.sigmabeta.sage.list.ListViewModel
import net.sigmabeta.sage.list.SageScheduler
import net.sigmabeta.sage.sample.settings.SampleDelayManager

/**
 * Base class for the sample's list screens: SAGE's [ListViewModel] wired to the sample's dispatchers
 * and its settings-backed simulated delay.
 *
 * Metro lets each screen resolve its own `ViewModel`, so this class *is* the screen's ViewModel:
 *
 * - the feature module contributes its factory into Metro's ViewModel map (see
 *   `@ContributesIntoMap` + `@ViewModelKey` on each view model), and `metroViewModel<...>()` uses
 *   it to build an instance;
 * - that instance lives in the Voyager screen's own `ViewModelStore`: it is retained while the
 *   screen stays in the back stack and cleared when the screen is popped or removed, at which
 *   point `viewModelScope` is cancelled. The app-scope contribution never makes the instance
 *   app-scoped, and popping + re-pushing builds a fresh one;
 * - there is no `BrainProvider` shell and no graph accessor per screen.
 *
 * What this class adds to [ListViewModel] is only the wiring: the [scheduler] over [dispatchers]
 * and `viewModelScope`, [loadDelayMillis] from the Settings screen's simulated delay, and
 * [derivationDispatcher] on the computation dispatcher. Everything screen-specific is
 * [initialState] and [handleAction].
 *
 * ## Foreground resume / pause
 *
 * There is exactly one foreground pair: the app's shared screen sends `SageAction.Resume` when it
 * enters composition and `SageAction.Pause` when it leaves. SAGE's own `ListScreen` / `GridScreen`
 * additionally emit a `Resume` whenever the rendered title changes, which is not a second
 * foreground entry. [ListViewModel.sendAction] coalesces the pair: only a false→true `Resume` and
 * a true→false `Pause` reach [handleAction] (and analytics), so a feature's resume/pause side
 * effects run once per foreground entry no matter how many title changes SAGE reports.
 */
abstract class SampleListViewModel<StateType : ListState> : ListViewModel<StateType>() {
    protected abstract val dispatchers: SageDispatchers
    protected abstract val delayManager: SampleDelayManager

    /** SAGE's coroutine seam, backed by [viewModelScope] instead of an app-wide scope. */
    override val scheduler: SageScheduler by lazy {
        object : SageScheduler {
            override val dispatchers: SageDispatchers = this@SampleListViewModel.dispatchers
            override val coroutineScope: CoroutineScope = viewModelScope
            override val delayManager = this@SampleListViewModel.delayManager
        }
    }

    override val loadDelayMillis: Long get() = delayManager.delayMillis()

    override val derivationDispatcher: CoroutineDispatcher get() = dispatchers.computation
}
