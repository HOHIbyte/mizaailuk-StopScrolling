package com.mizaailuk.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.mizaailuk.app.data.*
import com.mizaailuk.app.service.MiZaiLukAccessibilityService
import com.mizaailuk.app.service.OverlayManager
import com.mizaailuk.app.ui.DarkColors
import com.mizaailuk.app.ui.LightColors
import com.mizaailuk.app.ui.SettingsScreen
import com.mizaailuk.app.ui.TodayScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var repo: StateRepository
    private lateinit var overlay: OverlayManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = StateRepository(applicationContext)
        overlay = OverlayManager(applicationContext)

        setContent {
            var state by remember { mutableStateOf(repo.load()) }
            var screen by remember { mutableStateOf("today") }
            var accEnabled by remember { mutableStateOf(isAccessibilityEnabled()) }
            var ovlEnabled by remember { mutableStateOf(overlay.canDraw()) }

            LaunchedEffect(Unit) {
                while (true) {
                    state = repo.load()
                    accEnabled = isAccessibilityEnabled()
                    ovlEnabled = overlay.canDraw()
                    delay(1000L)
                }
            }

            val isDark = state.darkTheme ?: ((resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES)
            val colors = if (isDark) DarkColors else LightColors

            if (screen == "settings") {
                SettingsScreen(
                    state = state,
                    colors = colors,
                    onBack = { screen = "today" },
                    onSaveState = { next ->
                        state = repo.save(next)
                        Toast.makeText(this, if (state.lang == AppLang.EN) "Saved" else "已儲存設定", Toast.LENGTH_SHORT).show()
                    },
                    onExportSync = { repo.exportSyncJson() },
                    onImportSync = { raw ->
                        val ok = repo.mergeSyncJson(raw)
                        if (ok) state = repo.load()
                        Toast.makeText(this, if (ok) "已合併額度" else "JSON 格式或日期不符", Toast.LENGTH_SHORT).show()
                        ok
                    },
                    onDriveSync = { token ->
                        lifecycleScope.launch {
                            val res = DriveSyncClient.syncWithDrive(token, repo.exportSyncJson())
                            if (res.isSuccess) {
                                val remote = res.getOrNull().orEmpty()
                                if (remote.isNotBlank()) repo.mergeSyncJson(remote)
                                state = repo.load()
                                Toast.makeText(this@MainActivity, "Drive 同步完成", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this@MainActivity, "Drive 同步失敗", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            } else {
                TodayScreen(
                    state = state,
                    colors = colors,
                    accessibilityEnabled = accEnabled,
                    overlayEnabled = ovlEnabled,
                    onOpenAccessibility = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    onOpenOverlayPermission = { overlay.openOverlayPermissionSettings() },
                    onExtendMinutes = { m ->
                        state = repo.extendToday(m)
                        Toast.makeText(this, if (state.lang == AppLang.EN) "Added +${m}m" else "已加 $m 分鐘", Toast.LENGTH_SHORT).show()
                    },
                    onExportStoryCard = {
                        val saved = StoryCardGenerator.saveToGallery(applicationContext, state)
                        Toast.makeText(
                            this,
                            if (saved) "已儲存 IG 戰績卡到相簿" else "儲存失敗",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onOpenSettings = { screen = "settings" },
                    onToggleTheme = {
                        state = repo.save(state.copy(darkTheme = !isDark))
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

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val expected = "${packageName}/${MiZaiLukAccessibilityService::class.java.canonicalName}"
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) || it.contains(packageName, ignoreCase = true) }
    }
}
