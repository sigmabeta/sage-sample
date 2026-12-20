package net.sigmabeta.sage.sample.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.sigmabeta.sage.analytics.Analytics
import net.sigmabeta.sage.analytics.AnalyticsScreen
import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.repository.IdentityState
import net.sigmabeta.sage.sample.repository.SignOutRequested
import net.sigmabeta.sage.sample.settings.DemoDataResetter
import net.sigmabeta.sage.sample.settings.SampleDelayManager
import net.sigmabeta.sage.sample.settings.SampleSettingsManager
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.ui.StringProvider
import net.sigmabeta.sage.ui.settings.SageSettingsViewModel

/**
 * Settings' view model, on SAGE's shared settings base.
 *
 * SAGE owns the screen title, the shared theme, developer options (the five-tap unlock and the
 * list-item overlay) and the About rows; it writes the theme through [GeneralSettingsManager]
 * and the developer switches through [DebugSettingsManager]. This class mirrors the sample's own
 * preferences from [SampleSettingsManager], follows [IdentityRepository.state] for the Account
 * section and handles the sample's [SettingsAction]s, including the demo-data reset. Sign out is
 * only a request (see [SignOutRequested]).
 */
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Inject
class SettingsViewModel(
    stringProvider: StringProvider,
    override val analytics: Analytics,
    dispatchers: SageDispatchers,
    override val delayManager: SampleDelayManager,
    private val settingsManager: SampleSettingsManager,
    private val demoDataResetter: DemoDataResetter,
    generalSettingsManager: GeneralSettingsManager,
    debugSettingsManager: DebugSettingsManager,
    appInfo: AppInfo,
    private val identityRepository: IdentityRepository,
) : SageSettingsViewModel<SettingsState>(
    stringProvider = stringProvider,
    dispatchers = dispatchers,
    generalSettingsManager = generalSettingsManager,
    debugSettingsManager = debugSettingsManager,
    appInfo = appInfo,
    contributionOf = sampleSettingsContribution,
    initialAppState = SettingsState(),
) {
    override val screenIdentifier = AnalyticsScreen.SETTINGS

    init {
        sendAction(SageAction.InitNoArgs)

        viewModelScope.launch {
            identityRepository.state.collect { identity ->
                updateAppState { it.copy(signedInUser = (identity as? IdentityState.SignedIn)?.user) }
            }
        }
        viewModelScope.launch {
            settingsManager.fontChoice.collect { choice ->
                updateAppState { it.copy(fontChoice = choice) }
            }
        }
        viewModelScope.launch {
            settingsManager.simulateDelay.collect { delay ->
                updateAppState { it.copy(simulateDelay = delay) }
            }
        }
        viewModelScope.launch {
            settingsManager.animationScale.collect { scale ->
                updateAppState { it.copy(animationScale = scale) }
            }
        }
        viewModelScope.launch {
            settingsManager.demoOutcome.collect { outcome ->
                updateAppState { it.copy(demoOutcome = outcome) }
            }
        }
        viewModelScope.launch {
            settingsManager.homeShowsSameContent.collect { showSameContent ->
                updateAppState { it.copy(homeShowsSameContent = showSameContent) }
            }
        }
    }

    override fun handleAppAction(action: SageAction) {
        when (action) {
            is SettingsAction.FontChoiceSelected -> {
                settingsManager.setFontChoice(action.choice)
                collapseExpandedDropdown()
            }

            is SettingsAction.SimulateDelaySelected -> {
                settingsManager.setSimulateDelay(action.delay)
                collapseExpandedDropdown()
            }

            is SettingsAction.AnimationScaleSelected -> {
                settingsManager.setAnimationScale(action.scale)
                collapseExpandedDropdown()
            }

            is SettingsAction.DemoOutcomeSelected -> {
                settingsManager.setDemoOutcome(action.outcome)
                collapseExpandedDropdown()
            }

            SettingsAction.HomeShowsSameContentToggled -> settingsManager.setHomeShowsSameContent(
                !settingsManager.homeShowsSameContent.value,
            )

            SettingsAction.ResetDemoDataClicked -> resetDemoData()

            // Not identityRepository.signOut(): the app's Sign-in gate must see a deliberate
            // sign-out (so the next Sign in opens Home), and it ends the Session itself.
            SettingsAction.SignOutClicked -> emitEvent(SignOutRequested(source = "SettingsViewModel"))

            else -> Unit
        }
    }

    /**
     * Runs the multi-step demo reset off the main thread, replacing the row with inline progress
     * until it finishes.
     *
     * The `LCE.Loading` guard is set synchronously on the main dispatcher, so a second tap that
     * arrives before the background job starts is ignored rather than starting a parallel reset.
     */
    @Suppress("TooGenericExceptionCaught")
    private fun resetDemoData() {
        val operationName = stringProvider.getString(SampleStringId.SETTINGS_LABEL_RESET_DEMO_DATA)
        if (state.value.appState.resetStatus is LCE.Loading) {
            return
        }
        updateStateNow { it.copy(appState = it.appState.copy(resetStatus = LCE.Loading(operationName))) }

        viewModelScope.launch(dispatchers.disk) {
            val outcome = try {
                demoDataResetter.reset()
                ResetOutcome(LCE.Content(Unit), SampleStringId.SETTINGS_RESET_DEMO_DATA_SUCCESS)
            } catch (ex: CancellationException) {
                // The screen is going away; a failure snackbar would be noise.
                throw ex
            } catch (ex: Throwable) {
                ResetOutcome(
                    LCE.Error(operationName, ex),
                    SampleStringId.SETTINGS_RESET_DEMO_DATA_FAILURE,
                )
            }

            // Back on the main dispatcher so the state update and the snackbar are ordered and
            // other main-confined state edits cannot interleave between them.
            withContext(dispatchers.main) {
                updateStateNow { it.copy(appState = it.appState.copy(resetStatus = outcome.status)) }
                emitEvent(
                    SageEvent.ShowSnackbar(
                        message = stringProvider.getString(outcome.snackbarId),
                        withDismissAction = false,
                        source = "SettingsViewModel",
                    ),
                )
            }
        }
    }

    private data class ResetOutcome(
        val status: LCE<Unit>,
        val snackbarId: SampleStringId,
    )
}
