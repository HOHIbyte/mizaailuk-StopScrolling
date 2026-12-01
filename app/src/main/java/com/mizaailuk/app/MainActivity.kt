package com.mizaailuk.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.mizaailuk.app.data.StateRepository
import com.mizaailuk.app.ui.MiZaiLukTheme
import com.mizaailuk.app.ui.SettingsScreen
import com.mizaailuk.app.ui.TodayScreen
import com.mizaailuk.app.ui.paletteFor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = StateRepository.get(this)

        setContent {
            val state by repo.state.collectAsState()
            val colors = paletteFor(state.theme)
            var currentTab by remember { mutableIntStateOf(0) }

            var accessibilityOk by remember { mutableStateOf(checkAccessibilityEnabled()) }
            var overlayOk by remember { mutableStateOf(Settings.canDrawOverlays(this)) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        accessibilityOk = checkAccessibilityEnabled()
                        overlayOk = Settings.canDrawOverlays(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            MiZaiLukTheme(state.theme) {
                Scaffold(
                    containerColor = colors.bg,
                    bottomBar = {
                        NavigationBar(containerColor = colors.card) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                label = { Text("今日") },
                                icon = {}
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                label = { Text("設定") },
                                icon = {}
                            )
                        }
                    }
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        if (currentTab == 0) {
                            TodayScreen(
                                state = state,
                                colors = colors,
                                isAccessibilityEnabled = accessibilityOk,
                                isOverlayEnabled = overlayOk,
                                onOpenAccessibility = {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                },
                                onOpenOverlay = {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:$packageName")
                                        )
                                    )
                                },
                                onToggleChartKind = { repo.setChartKind(it) },
                                onGoSettings = { currentTab = 1 }
                            )
                        } else {
                            SettingsScreen(state = state, colors = colors, repo = repo)
                        }
                    }
                }
            }
        }
    }

    private fun checkAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(packageName)
    }
}
