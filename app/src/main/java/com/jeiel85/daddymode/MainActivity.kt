package com.jeiel85.daddymode

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jeiel85.daddymode.data.ThemeMode
import com.jeiel85.daddymode.notification.HomeListener
import com.jeiel85.daddymode.ui.screens.AppScreen
import com.jeiel85.daddymode.ui.screens.Tab
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.ui.theme.ModeTheme
import com.jeiel85.daddymode.viewmodel.ModeViewModel

class MainActivity : ComponentActivity() {
    private val vm: ModeViewModel by viewModels()
    private var listening by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) receive(intent)
        val app = application as ModeApp
        setContent {
            val settings by app.settings.settings.collectAsStateWithLifecycle()
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            ModeTheme(dark) {
                CompositionLocalProvider(LocalContentColor provides LocalInk.current.ink) {
                    Box(Modifier.fillMaxSize().background(LocalInk.current.paper)) { AppScreen(vm, listening) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent?) {
        vm.request.value = when (intent?.action) {
            ACTION_HELD -> Tab.HELD.route
            ACTION_NOW -> Tab.NOW.route
            else -> null
        } ?: return
    }

    override fun onStart() {
        super.onStart()
        listening = HomeListener.allowed(this)
        vm.refresh()
    }

    companion object {
        const val ACTION_HELD = "com.jeiel85.daddymode.HELD"
        const val ACTION_NOW = "com.jeiel85.daddymode.NOW"
    }
}
