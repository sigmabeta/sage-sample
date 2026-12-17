package net.sigmabeta.sage.sample.feature.componentlibrary

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.componentlibrary.ComponentLibraryViewModel as SageComponentLibraryViewModel

/**
 * The Component Library's view model: SAGE's gallery view model opened on the sample's title and form
 * rows, with the sample's dependency-injection key and the same dispatcher and delay seams as
 * `SampleListViewModel`.
 *
 * That base class cannot be used here, because SAGE's view model is itself the base. Overriding
 * SAGE's `dispatchers` and `delayManager` is all the wiring the base needs: it builds the scheduler
 * over `viewModelScope` and reads the simulated delay from the delay manager.
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class ComponentLibraryViewModel(
    stringProvider: StringProvider,
    override val analytics: Analytics,
    override val dispatchers: SageDispatchers,
    override val delayManager: SampleDelayManager,
) : SageComponentLibraryViewModel(stringProvider, sampleComponentLibraryState()) {
    override val screenIdentifier = AnalyticsScreen.NONE

    init {
        sendAction(SageAction.InitNoArgs)
    }
}
