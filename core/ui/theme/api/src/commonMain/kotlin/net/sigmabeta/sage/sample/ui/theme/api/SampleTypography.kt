package net.sigmabeta.sage.sample.ui.theme.api

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import net.sigmabeta.sage.ui.typography.sageTypography

/**
 * The sample's Material 3 type scale, rendered in [fontFamily].
 *
 * Both apps render the same screens, so the type scale is shared; each app only maps the user's
 * persisted [net.sigmabeta.sage.sample.settings.FontChoice] to a platform [FontFamily] (Android
 * loads the bundled font as a resource, desktop from the classpath) and passes it here.
 *
 * The sizes, line heights, tracking and weights are SAGE's shared type scale; the sample supplies
 * only the family. [FontFamily.Default] is the platform default family, which is what the
 * "Standard" choice uses.
 */
fun sampleTypography(fontFamily: FontFamily = FontFamily.Default): Typography =
    sageTypography(brand = fontFamily, plain = fontFamily)
