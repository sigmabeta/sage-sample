package net.sigmabeta.sage.sample.jvm.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import net.sigmabeta.sage.ui.desktopwindow.WindowSizeKeys

/** The size the window opens with before anything has been stored. */
internal val SAMPLE_WINDOW_SIZE = DpSize(1000.dp, 800.dp)

/**
 * The settings-file keys the window size is kept under. A stored contract: changing them loses
 * every user's saved size, so they are pinned by a test.
 */
internal val SAMPLE_WINDOW_KEYS = WindowSizeKeys(width = "window.width", height = "window.height")
