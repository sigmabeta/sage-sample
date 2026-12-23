package net.sigmabeta.sage.sample.telemetry

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import net.sigmabeta.sage.telemetry.Telemetry
import net.sigmabeta.sage.telemetry.TelemetryConsent
import kotlin.time.Duration.Companion.milliseconds

/**
 * Records one `screen_view` for each screen the user gets to see.
 *
 * A deep link, a browser URL or a restored route opens the shell on Home, then on the target's tab, then on
 * the target, within a few frames. Those steps are routes too, so a screen counts only once it has stayed
 * for [SETTLE_TIME].
 */
@Inject
class ScreenViewRecorder(
    private val telemetry: Telemetry,
    private val consent: TelemetryConsent,
) {
    /** Follows [shown], the screen on display or null for none, until cancelled. */
    suspend fun follow(shown: StateFlow<SampleTelemetryScreen?>) {
        shown.collectLatest { screen ->
            if (screen == null) return@collectLatest
            delay(SETTLE_TIME)
            // Telemetry drops what is recorded before the stored consent has loaded, which on a slow
            // start would lose the first screen.
            consent.enabled.first()
            // After a slow frame the delay can end before the collector hears of the next screen.
            if (shown.value == screen) telemetry.recordScreenView(screen)
        }
    }

    companion object {
        val SETTLE_TIME = 500.milliseconds
    }
}
