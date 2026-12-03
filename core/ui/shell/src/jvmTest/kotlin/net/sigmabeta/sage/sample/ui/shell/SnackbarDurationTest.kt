package net.sigmabeta.sage.sample.ui.shell

import androidx.compose.material3.SnackbarDuration
import net.sigmabeta.sage.appcomm.ActionSink
import net.sigmabeta.sage.appcomm.SageAction
import net.sigmabeta.sage.appcomm.SageEvent
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The duration the shell shows a feature's snackbar for. SAGE's `showSageSnackbar` makes the caller
 * choose; the sample keeps Material's own `showSnackbar` default: a plain message is short, and one
 * with an action button stays until the user acts on it or dismisses it.
 */
class SnackbarDurationTest {
    @Test
    fun `a plain message is short`() {
        assertEquals(SnackbarDuration.Short, snackbarDurationFor(snackbar(actionDetails = null)))
    }

    @Test
    fun `a message with an action stays until the user acts on it`() {
        val details = SageEvent.ShowSnackbar.SnackbarActionDetails(
            actionSink = ActionSink { },
            clickAction = SageAction.Resume,
            clickActionLabel = "Undo",
        )

        assertEquals(SnackbarDuration.Indefinite, snackbarDurationFor(snackbar(actionDetails = details)))
    }

    private fun snackbar(actionDetails: SageEvent.ShowSnackbar.SnackbarActionDetails?) =
        SageEvent.ShowSnackbar(
            message = "Saved",
            withDismissAction = false,
            actionDetails = actionDetails,
            source = "test",
        )
}
