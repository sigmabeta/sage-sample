package net.sigmabeta.sage.sample.feature.componentlibrary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.list.SageScheduler
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryViewModel as SageComponentLibraryViewModel

/**
 * The Component Library's view model: SAGE's gallery view model opened on the sample's title and form
 * rows, with the sample's dependency-injection key and the same dispatcher and delay wiring as
 * `SampleListViewModel`.
 *
 * That base class cannot be used here, because SAGE's view model is itself the base. The three
 * overrides below repeat its wiring.
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class ComponentLibraryViewModel(
    stringProvider: StringProvider,
    override val analytics: Analytics,
    private val dispatchers: SageDispatchers,
    private val delayManager: SampleDelayManager,
) : SageComponentLibraryViewModel(stringProvider, sampleComponentLibraryState()) {
    override val screenIdentifier = AnalyticsScreen.NONE

    override val scheduler: SageScheduler by lazy {
        object : SageScheduler {
            override val dispatchers: SageDispatchers = this@ComponentLibraryViewModel.dispatchers
            override val coroutineScope: CoroutineScope = viewModelScope
            override val delayManager = this@ComponentLibraryViewModel.delayManager
        }
    }

    override val loadDelayMillis: Long get() = delayManager.delayMillis()

    override val derivationDispatcher: CoroutineDispatcher get() = dispatchers.computation

    init {
        sendAction(SageAction.InitNoArgs)
    }
}
