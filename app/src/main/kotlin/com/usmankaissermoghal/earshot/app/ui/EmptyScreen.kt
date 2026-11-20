package com.usmankaissermoghal.earshot.app.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.usmankaissermoghal.earshot.R

/**
 * The only screen until the ledger arrives: an empty surface and the version of the build that is
 * installed, so a delivered APK can be read back on the phone (spec section 13).
 *
 * [insets] defaults to the live system insets. The window is edge-to-edge, so without them the line
 * would sit under the gesture bar or the camera cut-out and the delivery could not be confirmed. It
 * is a parameter so a test can supply a known inset, since Robolectric reports none.
 */
@Composable
fun EmptyScreen(
    versionLine: String,
    modifier: Modifier = Modifier,
    insets: WindowInsets = WindowInsets.safeDrawing,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(insets)) {
            Text(
                text = versionLine,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            )
        }
    }
}

/**
 * "Earshot 0.1 (1)", read from the package the system has installed rather than from a constant in
 * the source, so it cannot disagree with the APK it is printed in. A copy in the source would go
 * stale the first time only one of the two was bumped, and the user would read back the wrong build.
 */
internal fun Context.installedVersionLine(): String {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    // The code is passed as text, not as %d: a number format follows the phone's locale and would
    // print non-ASCII digits on some of them.
    return getString(
        R.string.version_line,
        getString(R.string.app_name),
        info.versionName ?: "?",
        info.longVersionCode.toString(),
    )
}
