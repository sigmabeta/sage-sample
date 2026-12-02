package net.sigmabeta.sage.sample.ui.previews

import app.cash.paparazzi.DeviceConfig
import net.sigmabeta.sage.list.WidthClass
import net.sigmabeta.sage.testing.screenshot.ScreenshotDevices
import net.sigmabeta.sage.testing.screenshot.toWidthClass as harnessToWidthClass

/**
 * The device matrix and width mapping for the screenshot modules that have not moved onto SAGE's
 * `ScreenshotTest` base class yet (Search and Component Library); both come from the harness.
 * Delete this object, `DevicePreviews` and [toWidthClass] once they do.
 */
object PreviewTestUtils {
    const val SUFFIX_TESTNAME = ScreenshotDevices.SUFFIX_TESTNAME

    val INTERESTING_DEVICES: List<Array<Any>> = ScreenshotDevices.matrix
}

/** Maps a Paparazzi device width onto SAGE's 600 dp / 840 dp breakpoints. */
fun DeviceConfig.toWidthClass(): WidthClass = harnessToWidthClass()
