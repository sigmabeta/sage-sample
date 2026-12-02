package net.sigmabeta.sage.sample.feature.home.modules

import net.sigmabeta.sage.appcomm.LCE

/**
 * Collapses the two layers `asLce` puts around a flow that already carries [LCE] values: its own
 * loading and failure states stay, and a [LCE.Content] gives way to the state inside it.
 */
internal fun <T> LCE<LCE<T>>.flatten(): LCE<T> = when (this) {
    is LCE.Content -> data
    is LCE.Loading -> this
    is LCE.Error -> this
    LCE.Uninitialized -> LCE.Uninitialized
}
