package net.sigmabeta.sage.sample.ui.theme.api

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import net.sigmabeta.sage.ui.theme.SageTheme

/** The sample's light Material 3 colour scheme. Its background is pinned in `colors.xml`. */
val SampleLightColors: ColorScheme = lightColorScheme()

/** The sample's dark Material 3 colour scheme. Its background is pinned in `values-night/colors.xml`. */
val SampleDarkColors: ColorScheme = darkColorScheme()

/**
 * The sample's single Compose theme.
 *
 * [darkTheme] comes from the user's [net.sigmabeta.sage.settings.ThemeMode] resolved against
 * the system setting (or directly from the device config in previews). [fontFamily] is supplied by
 * the platform app because Android loads the bundled Inter weights from `R.font` and desktop loads
 * them from the classpath; the shared type scale is [sampleTypography].
 *
 * Delegates to SAGE's [SageTheme] with [SampleLightColors], [SampleDarkColors] and type scale.
 * Both apps and the screenshot harness use this, so the theme cannot drift between them.
 */
@Composable
fun SampleTheme(
    darkTheme: Boolean,
    fontFamily: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit,
) {
    SageTheme(
        lightColors = SampleLightColors,
        darkColors = SampleDarkColors,
        typography = sampleTypography(fontFamily),
        darkTheme = darkTheme,
        content = content,
    )
}
