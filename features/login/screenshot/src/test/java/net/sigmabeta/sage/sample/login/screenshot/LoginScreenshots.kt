package net.sigmabeta.sage.sample.login.screenshot

import net.sigmabeta.sage.testing.screenshot.ScreenshotTest
import org.junit.Test

class LoginScreenshots : ScreenshotTest() {
    @Test
    fun loginEmpty() = snapshot { LoginEmpty(syntheticWidthClass = widthClass) }

    @Test
    fun loginFilled() = snapshot { LoginFilled(syntheticWidthClass = widthClass) }

    @Test
    fun loginSubmitting() = snapshot { LoginSubmitting(syntheticWidthClass = widthClass) }

    @Test
    fun loginRejected() = snapshot { LoginRejected(syntheticWidthClass = widthClass) }

    @Test
    fun loginThrottled() = snapshot { LoginThrottled(syntheticWidthClass = widthClass) }

    @Test
    fun loginUnreachable() = snapshot { LoginUnreachable(syntheticWidthClass = widthClass) }
}
