@file:OptIn(ExperimentalCoroutinesApi::class)

package net.sigmabeta.sage.sample.telemetry

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.testing.FakeTelemetry
import net.sigmabeta.sage.testing.FakeTelemetryConsent
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenViewRecorderTest {
    private val telemetry = FakeTelemetry()
    private val shown = MutableStateFlow<SampleTelemetryScreen?>(null)

    @Test
    fun aScreenThatStaysIsRecordedOnce() = runTest {
        follow()

        show(SampleTelemetryScreen.Home)
        advanceTimeBy(10_000)

        assertEquals(listOf<Any>(SampleTelemetryScreen.Home), telemetry.screenViews)
    }

    @Test
    fun screensPassedThroughOnTheWayToADeepLinkAreNotRecorded() = runTest {
        follow()

        show(SampleTelemetryScreen.Home)
        advanceTimeBy(16)
        show(SampleTelemetryScreen.Browse)
        advanceTimeBy(16)
        show(SampleTelemetryScreen.ListItems)
        advanceTimeBy(10_000)

        assertEquals(listOf<Any>(SampleTelemetryScreen.ListItems), telemetry.screenViews)
    }

    @Test
    fun aScreenShownBeforeTheStoredConsentHasLoadedIsNotLost() = runTest {
        val consent = FakeTelemetryConsent(loaded = false)
        follow(consent)

        show(SampleTelemetryScreen.Home)
        advanceTimeBy(10_000)
        assertEquals(emptyList(), telemetry.screenViews)

        consent.finishLoading()
        runCurrent()
        assertEquals(listOf<Any>(SampleTelemetryScreen.Home), telemetry.screenViews)
    }

    @Test
    fun noScreenIsRecordedWhileNoneIsShown() = runTest {
        follow()

        show(SampleTelemetryScreen.Home)
        advanceTimeBy(16)
        show(null)
        advanceTimeBy(10_000)

        assertEquals(emptyList(), telemetry.screenViews)
    }

    private fun TestScope.follow(consent: FakeTelemetryConsent = FakeTelemetryConsent()) {
        backgroundScope.launch { ScreenViewRecorder(telemetry, consent).follow(shown) }
        runCurrent()
    }

    private fun TestScope.show(screen: SampleTelemetryScreen?) {
        shown.value = screen
        runCurrent()
    }
}
