package com.usmankaissermoghal.earshot.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.usmankaissermoghal.earshot.app.ui.EmptyScreen
import com.usmankaissermoghal.earshot.app.ui.installedVersionLine
import com.usmankaissermoghal.earshot.app.ui.theme.EarshotTheme

/** The only activity. An empty, themed surface with the installed version on it. No navigation, no screens. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate and before any content, so there is no frame, and no Recents
        // thumbnail, that a screenshot or screen recorder could capture (spec section 8). Compose
        // dialogs and popups inherit this flag from their host window by default.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val versionLine = installedVersionLine()
        setContent {
            EarshotTheme {
                EmptyScreen(versionLine = versionLine)
            }
        }
    }
}
