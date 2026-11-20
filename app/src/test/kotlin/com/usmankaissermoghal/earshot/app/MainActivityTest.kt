package com.usmankaissermoghal.earshot.app

import android.view.WindowManager
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the window is FLAG_SECURE - Recents, screenshots and screen recorders would otherwise show bank alerts`() {
        val flags = compose.activity.window.attributes.flags
        assertTrue("FLAG_SECURE is not set on the activity window (flags=0x${flags.toString(16)})", flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
    }

    @Test
    fun `the themed empty surface composes - a theme or setContent crash would make the app die on open`() {
        compose.onRoot().assertExists()
    }
}
