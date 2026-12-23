package net.sigmabeta.sage.sample.telemetry

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DevelopmentBuildTest {
    @Test
    fun onlyTheDevVersionIsADevelopmentBuild() {
        assertTrue(isDevelopmentBuild("0.0.0-dev"))
        assertFalse(isDevelopmentBuild("26.12.10"), "a release's tag")
        assertFalse(isDevelopmentBuild("261210"), "a nightly's date")
    }
}
