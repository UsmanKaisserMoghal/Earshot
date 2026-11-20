package com.usmankaissermoghal.earshot.app.ui.theme

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.usmankaissermoghal.earshot.app.ui.EmptyScreen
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
 * would still compile and every behavioural test would still pass. Since S2 the image also carries
 * the version line, so it equally catches that line becoming illegible: wrong colour role, wrong
 * type style, or pushed off the screen.
 *
 * These tests COMPARE, they do not only record: gradle.properties sets roborazzi.test.verify=true, so
 * every `gradlew test` and `gradlew check` checks the render against the committed image and fails
 * with "Roborazzi: ...png is changed" when they differ. Proven in S1 by changing the light surface
 * token and watching the build fail (the compare image lands under app/build/outputs/roborazzi).
 *
 * To change a token on purpose, run `gradlew :app:recordRoborazziDebug`, look at the new images,
 * and commit them with the token change. Never record to make a failing check pass without looking.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class ThemeScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `empty screen in light - the light tokens must look like the design canvas surface and the version line must read`() {
        compose.setContent { EarshotTheme(darkTheme = false) { EmptyScreen(versionLine = FIXTURE_VERSION_LINE) } }
        compose.onRoot().captureRoboImage("src/test/snapshots/empty-surface-light.png")
    }

    @Test
    fun `empty screen in dark - the dark tokens must keep a calm neutral ground and the version line must read`() {
        compose.setContent { EarshotTheme(darkTheme = true) { EmptyScreen(versionLine = FIXTURE_VERSION_LINE) } }
        compose.onRoot().captureRoboImage("src/test/snapshots/empty-surface-dark.png")
    }

    private companion object {
        // Deliberately not the real version. The conductor bumps versionCode on every delivered build,
        // so an image of the real line would fail `check` after each delivery for no design reason.
        // That the real line is the installed one is MainActivityTest's job, not this image's.
        const val FIXTURE_VERSION_LINE = "Earshot 1.23 (45)"
    }
}
