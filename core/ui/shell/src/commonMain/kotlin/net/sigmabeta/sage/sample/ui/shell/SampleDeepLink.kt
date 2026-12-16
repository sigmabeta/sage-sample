package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.sigmabeta.sage.ui.tabshell.ShellTarget

/**
 * A native route waiting to open the app, supplied by an app entry point.
 *
 * Android offers the intent's URI from `onCreate`/`onNewIntent`; desktop offers its launch argument
 * before the window opens. Unlike SAGE's browser bridge this seam has no reverse direction: the
 * browser owns its URL, but an intent or a launch argument is a one-shot request, so the shell
 * simply applies it to its navigator and calls [consume].
 */
interface SampleDeepLinkSource {
    /** The target to apply, or null when there is nothing to do. */
    val pending: StateFlow<ShellTarget?>

    /**
     * Called by the shell after [pending] has been applied. A recreated host (process restore or
     * other recreation, a reopened window) must not replay a link the user already followed.
     */
    fun consume()
}

/**
 * [SampleDeepLinkSource] whose target is set by the host and cleared by the shell.
 *
 * Android keeps one per Activity, so an outgoing shell cannot consume the next launch's link;
 * desktop creates one from the process arguments. [offer] ignores null because a plain launcher
 * intent (`intent.data == null`) must not clear an unconsumed link.
 */
class MutableSampleDeepLinkSource(initial: ShellTarget? = null) : SampleDeepLinkSource {
    private val mutablePending = MutableStateFlow(initial)

    override val pending: StateFlow<ShellTarget?> = mutablePending.asStateFlow()

    /** Offers [target]; a null target (an ordinary launch) leaves any pending link alone. */
    fun offer(target: ShellTarget?) {
        if (target != null) mutablePending.value = target
    }

    override fun consume() {
        mutablePending.value = null
    }
}

/** Provided by `SampleApp`; null on hosts without native deep links. */
val LocalSampleDeepLinkSource = staticCompositionLocalOf<SampleDeepLinkSource?> { null }
