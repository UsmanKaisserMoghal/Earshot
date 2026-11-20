package com.usmankaissermoghal.earshot.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The first screenshot tests, and the template for the later ones (ADR 0010: every screen is
 * checked at both depths, in light and dark). Reference images live in src/test/snapshots and are
 * committed.
 *
 * Failure prevented: a design token (a colour role, the surface, the type scale) being changed by
 * accident while editing something else. Nothing else in the build would notice, because the code
 * would still compile and every behavioural test would still pass.
 *
 * STATE AT S1, stated plainly: recording works (`gradlew :app:recordRoborazziDebug` wrote both
 * images and the tests passed). COMPARING is not yet hooked into `gradlew check`, so today a changed
 * token would overwrite nothing and fail nothing. Hooking the plugin's verify task into `check` and
 * proving it fails on a changed token is the remaining step and was not run in S1 (see the S1 report).
 *
 * Record or update references deliberately, and look at the images before committing them.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class ThemeScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `empty themed surface in light - the light tokens must look like the design canvas surface`() {
        compose.setContent { EmptySurface(dark = false) }
        compose.onRoot().captureRoboImage("src/test/snapshots/empty-surface-light.png")
    }

    @Test
    fun `empty themed surface in dark - the dark tokens must keep a calm neutral ground`() {
        compose.setContent { EmptySurface(dark = true) }
        compose.onRoot().captureRoboImage("src/test/snapshots/empty-surface-dark.png")
    }

    @androidx.compose.runtime.Composable
    private fun EmptySurface(dark: Boolean) {
        EarshotTheme(darkTheme = dark) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                Box(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
