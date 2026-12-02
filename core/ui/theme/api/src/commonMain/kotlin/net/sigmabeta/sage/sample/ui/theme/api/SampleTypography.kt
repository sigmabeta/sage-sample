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
 * [FontFamily.Default] reproduces the Material 3 defaults, which is what the "Standard" choice
 * uses. The slots start from Material 3's own defaults (`base = Typography()`) rather than SAGE's
 * shared scale, so the sample's look is unchanged; SAGE's builder applies the family.
 */
fun sampleTypography(fontFamily: FontFamily = FontFamily.Default): Typography =
    sageTypography(brand = fontFamily, plain = fontFamily, base = Typography())
