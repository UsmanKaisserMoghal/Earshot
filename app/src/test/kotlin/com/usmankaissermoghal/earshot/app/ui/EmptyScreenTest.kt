package com.usmankaissermoghal.earshot.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.usmankaissermoghal.earshot.app.ui.theme.EarshotTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class EmptyScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the version line clears the system bars - under edge-to-edge it would sit beneath the gesture bar and be unreadable`() {
        val bar = 48.dp
        compose.setContent {
            EarshotTheme(darkTheme = false) {
                EmptyScreen(versionLine = "Earshot 1.23 (45)", insets = WindowInsets(left = bar, top = bar, right = bar, bottom = bar))
            }
        }
        val line = compose.onNodeWithText("Earshot 1.23 (45)").getBoundsInRoot()
        val root = compose.onRoot().getBoundsInRoot()
        // Robolectric reports no insets, so the supplied ones are the only thing keeping the text off
        // the edges: a screen that ignored them would put the bottom of the text at the root's bottom.
        assertTrue("line bottom ${line.bottom} is inside the bottom inset (root bottom ${root.bottom})", line.bottom <= root.bottom - bar)
        assertTrue("line top ${line.top} is inside the top inset", line.top >= root.top + bar)
        assertTrue("line left ${line.left} is inside the left inset", line.left >= root.left + bar)
        assertTrue("line right ${line.right} is inside the right inset", line.right <= root.right - bar)
    }
}
