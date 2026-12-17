package net.sigmabeta.sage.sample.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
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
    protected abstract override val dispatchers: SageDispatchers
    protected abstract override val delayManager: SampleDelayManager

    private val wiring by lazy { SampleSchedulerWiring(dispatchers, delayManager, viewModelScope) }

    /** SAGE's coroutine seam, backed by [viewModelScope] instead of an app-wide scope. */
    override val scheduler: SageScheduler get() = wiring.scheduler

    override val loadDelayMillis: Long get() = wiring.loadDelayMillis

    override val derivationDispatcher: CoroutineDispatcher get() = wiring.derivationDispatcher
}
