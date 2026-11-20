package com.usmankaissermoghal.earshot.app

import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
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

    @Test
    fun `the screen shows the installed version - a hardcoded or stale line would have Usman read back the wrong build`() {
        val versionPattern = Regex("""Earshot \d+\.\d+ \(\d+\)""")
        val shown = compose.onAllNodes(
            SemanticsMatcher("shows text matching ${versionPattern.pattern}") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { versionPattern.matches(it.text) } == true
            },
        )
        // Exactly one: zero means the line is not on the screen, two means two builds are claimed.
        val nodes = shown.fetchSemanticsNodes()
        assertEquals("expected one version line on screen", 1, nodes.size)
        val text = nodes.single().config[SemanticsProperties.Text].single().text

        // The expectation is built from what the framework reports for the installed package, never
        // from a constant, so a stale string in the source cannot make this test agree with itself.
        val info = compose.activity.packageManager.getPackageInfo(compose.activity.packageName, 0)
        assertTrue("versionName came back empty, which would make the comparison below meaningless", !info.versionName.isNullOrBlank())
        assertEquals("Earshot ${info.versionName} (${info.longVersionCode})", text)
    }
}
