package com.rain.browser

import androidx.compose.ui.platform.ComposeView
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityTest {
    @Test
    fun launchesWithComposeContent() {
        val activity = Robolectric.buildActivity(MainActivity::class.java)
            .setup()
            .get()

        val content = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
        assertNotNull(content)
        assertTrue(content.getChildAt(0) is ComposeView)
    }
}
