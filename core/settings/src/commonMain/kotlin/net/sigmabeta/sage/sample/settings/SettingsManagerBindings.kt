package net.sigmabeta.sage.sample.settings

import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import net.sigmabeta.sage.coroutines.SageDispatchers
import net.sigmabeta.sage.debug.ListItemOverlayProvider
import net.sigmabeta.sage.di.AppScope
import net.sigmabeta.sage.settings.DebugSettingsManager
import net.sigmabeta.sage.settings.GeneralSettingsManager
import net.sigmabeta.sage.settings.migratedGeneralSettingsManager
import net.sigmabeta.sage.storage.common.Storage

/**
 * Graph bindings for SAGE's plain settings managers and the list-item overlay provider.
 *
 * `GeneralSettingsManager` and `DebugSettingsManager` take only [Storage] and carry no Metro
 * annotations, so every app and test graph gets them through this container. The general manager
 * uses SAGE's `migratedGeneralSettingsManager` with the sample's legacy `setting.appearance.theme`
 * key, so that value is copied to SAGE's shared theme key lazily on first read, before any
 * collector such as Android's system bars sees a theme. The shared settings screen reads and writes
 * the theme and developer switches through them; the composition roots pass
 * [ListItemOverlayProvider] to `ProvideSampleText`, which collects its overlay flow.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object SettingsManagerBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideGeneralSettingsManager(storage: Storage): GeneralSettingsManager =
        migratedGeneralSettingsManager(storage, legacyThemeKey = "setting.appearance.theme")

    @Provides
    @SingleIn(AppScope::class)
    fun provideDebugSettingsManager(storage: Storage): DebugSettingsManager =
        DebugSettingsManager(storage)

    @Provides
    @SingleIn(AppScope::class)
    fun provideListItemOverlayProvider(
        debugSettingsManager: DebugSettingsManager,
        scope: CoroutineScope,
        dispatchers: SageDispatchers,
    ): ListItemOverlayProvider = ListItemOverlayProvider(
        debugSettingsManager = debugSettingsManager,
        coroutineScope = scope,
        dispatchers = dispatchers,
    )
}
