package net.sigmabeta.sage.sample.ui.previews

/**
 * The throwable for an `LCE.Error` fixture.
 *
 * Error rows render the exception's first stack frame, which would otherwise name the fixture
 * file and line, so adding a line above a fixture would change its golden. Give the exception
 * one fixed [StackTraceElement] instead.
 */
fun screenshotError(): Throwable =
    IllegalStateException("Screenshot fixture").apply {
        stackTrace = arrayOf(
            StackTraceElement("ScreenshotFixture", "error", "Fixture.kt", 1),
        )
    }
