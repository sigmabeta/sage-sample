package net.sigmabeta.sage.sample.feature.componentlibrary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.list.SageScheduler
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.sample.viewmodel.SampleSchedulerWiring
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryViewModel as SageComponentLibraryViewModel

/**
 * The Component Library's view model: SAGE's gallery view model opened on the sample's title and form
 * rows, with the sample's dependency-injection key and the same dispatcher and delay wiring as
 * `SampleListViewModel`.
 *
 * That base class cannot be used here, because SAGE's view model is itself the base. The three
 * overrides below delegate to [SampleSchedulerWiring], the wiring that base class uses.
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class ComponentLibraryViewModel(
    stringProvider: StringProvider,
    override val analytics: Analytics,
    protected override val dispatchers: SageDispatchers,
    protected override val delayManager: SampleDelayManager,
) : SageComponentLibraryViewModel(stringProvider, sampleComponentLibraryState()) {
    override val screenIdentifier = AnalyticsScreen.NONE

    private val wiring by lazy { SampleSchedulerWiring(dispatchers, delayManager, viewModelScope) }

    override val scheduler: SageScheduler get() = wiring.scheduler

    override val loadDelayMillis: Long get() = wiring.loadDelayMillis

    override val derivationDispatcher: CoroutineDispatcher get() = wiring.derivationDispatcher

    init {
        sendAction(SageAction.InitNoArgs)
    }
}
