package net.sigmabeta.sage.sample.settings.screenshot

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import net.sigmabeta.sage.appcomm.ActionSink
import net.sigmabeta.sage.appinfo.AppInfo
import net.sigmabeta.sage.list.WidthClass
import net.sigmabeta.sage.sample.feature.settings.SettingsState
import net.sigmabeta.sage.sample.feature.settings.sampleSettingsContribution
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.settings.AnimationScale
import net.sigmabeta.sage.sample.settings.DemoOutcome
import net.sigmabeta.sage.sample.settings.FontChoice
import net.sigmabeta.sage.sample.settings.SimulateDelay
import net.sigmabeta.sage.sample.strings.api.SampleStringId
import net.sigmabeta.sage.sample.ui.previews.ScreenPreview
import net.sigmabeta.sage.sample.ui.previews.previewWidthClass
import net.sigmabeta.sage.settings.ThemeMode
import net.sigmabeta.sage.testing.screenshot.DevicePreviews
import net.sigmabeta.sage.ui.settings.SageSettingsContent
import net.sigmabeta.sage.ui.settings.SageSettingsState

@DevicePreviews
@Composable
internal fun Settings(
    darkTheme: Boolean = isSystemInDarkTheme(),
    syntheticWidthClass: WidthClass = previewWidthClass(),
) {
    ScreenPreview(darkTheme = darkTheme) { strings ->
        SageSettingsContent(
            state = settingsState().toActual(strings),
            actionSink = ActionSink { },
            widthClass = syntheticWidthClass,
        )
    }
}

@DevicePreviews
@Composable
internal fun SettingsExpandedDropdown(
    darkTheme: Boolean = isSystemInDarkTheme(),
    syntheticWidthClass: WidthClass = previewWidthClass(),
) {
    ScreenPreview(darkTheme = darkTheme) { strings ->
        SageSettingsContent(
            state = settingsState(expandedDropdownId = SampleStringId.SETTINGS_LABEL_FONT.name)
                .toActual(strings),
            actionSink = ActionSink { },
            widthClass = syntheticWidthClass,
        )
    }
}

/**
 * A settled, signed-in Settings screen: the shared SAGE state with the Developer section visible
 * and the fixture's fixed app info, plus the sample's font, Account and Simulation contribution.
 * The version and build time normally come from build config, so the fixture pins them rather than
 * reading the real build; the build time is midday UTC so its ISO date is stable across zones.
 */
private fun settingsState(
    expandedDropdownId: String? = null,
): SageSettingsState<SettingsState> = SageSettingsState(
    appState = SettingsState(
        fontChoice = FontChoice.STANDARD,
        simulateDelay = SimulateDelay.NONE,
        animationScale = AnimationScale.ONE_X,
        demoOutcome = DemoOutcome.CONTENT,
        homeShowsSameContent = true,
        signedInUser = User(id = "user-demo", username = "demo"),
    ),
    contributionOf = sampleSettingsContribution,
    themeMode = ThemeMode.SYSTEM,
    telemetryCaptionId = SampleStringId.SETTINGS_CAPTION_TELEMETRY,
    telemetryEnabled = true,
    listItemOverlay = false,
    developerVisible = true,
    expandedDropdownId = expandedDropdownId,
    appInfo = fixtureAppInfo,
)

private val fixtureAppInfo = AppInfo(
    isDebug = false,
    versionName = "0.1.0",
    versionCode = 1,
    // 2026-11-07T12:00:00Z: the same calendar date across the common time zones.
    buildTimeMs = 1_794_052_800_000L,
    buildBranch = "main",
)
