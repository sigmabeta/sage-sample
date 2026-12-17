package net.sigmabeta.sage.sample.ui.components.api

import net.sigmabeta.sage.images.coil.GeneratedBitmap
import net.sigmabeta.sage.ui.composables.SageRenderers

/**
 * The sample's renderer configuration for SAGE's shared renderer suite.
 *
 * Every model, the shared form rows included, falls through to SAGE's built-in renderers. The
 * sample only plugs in its own preview art: `previewImage` draws the sample's `:common:images-coil`
 * (SAGE) generated art in place of SAGE's inspection-mode stand-in, so the Paparazzi goldens stay
 * byte-identical to the old `subs/FakeImage`.
 */
val SampleRenderers = SageRenderers(
    previewImage = { sourceInfo, modifier ->
        GeneratedBitmap(sourceInfo = sourceInfo.info.toString(), modifier = modifier)
    },
)
