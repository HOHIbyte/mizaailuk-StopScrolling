package com.mizaailuk.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mizaailuk.app.data.*
import com.mizaailuk.app.service.OverlayManager
import com.mizaailuk.app.ui.MiZaiLukTheme
import com.mizaailuk.app.ui.SettingsScreen
import com.mizaailuk.app.ui.TodayScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = StateRepository(applicationContext)
        val overlay = OverlayManager(applicationContext)
        val driveClient = DriveSyncClient()

        setContent {
            var state by remember { mutableStateOf(repo.load()) }
            var screen by remember { mutableStateOf("today") }
            val scope = rememberCoroutineScope()

            val lifecycleOwner = LocalLifecycleOwner.current
            var accEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled()) }
            var ovEnabled by remember { mutableStateOf(overlay.canDraw()) }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        state = repo.load()
                        accEnabled = isAccessibilityServiceEnabled()
                        ovEnabled = overlay.canDraw()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            MiZaiLukTheme(darkThemeOverride = state.darkTheme) { colors ->
                if (screen == "settings") {
                    SettingsScreen(
                        state = state,
                        colors = colors,
                        onBack = {
                            state = repo.load()
                            screen = "today"
                        },
                        onSaveState = { next ->
                            state = repo.save(next)
                        },
                        onExportSync = { repo.exportSyncJson() },
                        onImportSync = { raw ->
                            val ok = repo.mergeSyncJson(raw)
                            if (ok) state = repo.load()
                            ok
                        },
                        onDriveSync = { token ->
                            scope.launch {
                                val merged = driveClient.syncOnce(token, repo.exportSyncJson())
                                if (merged != null && repo.mergeSyncJson(merged)) {
                                    state = repo.load()
                                    Toast.makeText(applicationContext, "Drive 同步咗。", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(applicationContext, "Drive 同步未成功，檢查返 Token。", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                } else {
                    TodayScreen(
                        state = state,
                        colors = colors,
                        accessibilityEnabled = accEnabled,
                        overlayEnabled = ovEnabled,
                        onOpenAccessibility = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        },
                        onOpenOverlayPermission = { overlay.openOverlayPermissionSettings() },
                        onExtendMinutes = { mins ->
                            val (next, added) = repo.extendTodayCapped(mins)
                            state = next
                            added
                        },
                        onSimulateTenSeconds = {
                            state = repo.simulateRemainingSeconds(10)
                        },
                        onExportStoryCard = {
                            val ok = StoryCardGenerator.saveToGallery(applicationContext, state)
                            Toast.makeText(
                                applicationContext,
                                if (ok) "存咗去相簿（Pictures/MiZaiLuk），去 IG 貼出嚟威下。" else "存唔到相，睇下儲存權限。",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onOpenSettings = { screen = "settings" },
                        onToggleTheme = {
                            val currentDark = state.darkTheme ?: (colors.bg.red < 0.2f)
                            state = repo.save(state.copy(darkTheme = !currentDark))
                        },
                        onCycleLang = {
                            val nextLang = when (state.lang) {
                                AppLang.ZH_HK -> AppLang.ZH_TW
                                AppLang.ZH_TW -> AppLang.EN
                                AppLang.EN -> AppLang.ZH_HK
                            }
                            state = repo.save(state.copy(lang = nextLang))
                        }
                    )
                }
            }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabled.any { it.resolveInfo?.serviceInfo?.packageName == packageName }
    }
}
