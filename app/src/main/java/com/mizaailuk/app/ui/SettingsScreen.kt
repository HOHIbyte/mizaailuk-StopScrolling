package com.mizaailuk.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizaailuk.app.data.*

@Composable
fun SettingsScreen(
    state: AppState,
    colors: MiZaiLukColors,
    repo: StateRepository
) {
    val scroll = rememberScrollState()
    var sliderVal by remember(state.dailyLimitMinutes) { mutableFloatStateOf(state.dailyLimitMinutes.toFloat()) }
    var pendingAddMinutes by remember { mutableStateOf<Int?>(null) }
    var postExtendAlert by remember { mutableStateOf<String?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 每日時間
        SettingsCard("每日時間（五個來源共用）", colors) {
            Text("${sliderVal.toInt()} 分鐘", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = sliderVal,
                onValueChange = { sliderVal = it },
                onValueChangeFinished = { repo.setDailyLimit(sliderVal.toInt()) },
                valueRange = 1f..720f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 30, 60, 120).forEach { m ->
                    FilterChip(
                        selected = state.dailyLimitMinutes == m,
                        onClick = { repo.setDailyLimit(m) },
                        label = { Text("${m}m") }
                    )
                }
            }
        }

        // 2. 頁面倒數 HUD
        SettingsCard("頁面倒數", colors) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("顯示右上角細 HUD", color = colors.text, fontSize = 14.sp)
                    Text("在短片頁右上角顯示剩餘時間。隱藏後，時間用完仍然會落閘。", color = colors.subtext, fontSize = 12.sp)
                }
                Switch(checked = state.showHud, onCheckedChange = { repo.setShowHud(it) })
            }
        }

        // 3. 擋法強度
        SettingsCard("時間用完後的擋法強度", colors) {
            BlockIntensity.entries.forEach { level ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = state.blockIntensity == level,
                        onClick = { repo.setBlockIntensity(level) }
                    )
                    Column {
                        Text(level.title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(level.desc, color = colors.subtext, fontSize = 12.sp)
                    }
                }
            }
        }

        // 4. 加今日額度（唯一加時入口，需要再確認）
        SettingsCard("加今日額度", colors) {
            Text(Copy.addSettingsJab(state), color = colors.subtext, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { m ->
                    Button(
                        onClick = { pendingAddMinutes = m },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) { Text("+${m}m") }
                }
            }
        }

        // 5. 提示語氣 & 淺深模式
        SettingsCard("語氣與外觀", colors) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.tone == ToneMode.TEASE,
                    onClick = { repo.setTone(ToneMode.TEASE) },
                    label = { Text("搶口（預設）") }
                )
                FilterChip(
                    selected = state.tone == ToneMode.CALM,
                    onClick = { repo.setTone(ToneMode.CALM) },
                    label = { Text("平淡") }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.theme == ThemePref.LIGHT,
                    onClick = { repo.setTheme(ThemePref.LIGHT) },
                    label = { Text("淺色模式") }
                )
                FilterChip(
                    selected = state.theme == ThemePref.DARK,
                    onClick = { repo.setTheme(ThemePref.DARK) },
                    label = { Text("深色模式") }
                )
            }
        }

        // 6. 封鎖清單
        SettingsCard("封鎖清單（五大來源）", colors) {
            Platform.entries.forEach { p ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(p.displayName, color = colors.text, fontSize = 14.sp)
                    Switch(
                        checked = state.enabledPlatforms.contains(p.id),
                        onCheckedChange = { repo.togglePlatform(p.id, it) }
                    )
                }
            }
        }

        // 7. 維護（1.5.3 規格：只留還原預設設定，不設「重設今日紀錄」掣）
        SettingsCard("維護", colors) {
            OutlinedButton(onClick = { confirmRestore = true }) {
                Text("還原預設設定（唔會清今日用量同歷史）", color = colors.text)
            }
            Text("版本：咪再碌 Android 1.5.3 · 本地儲存，無帳戶無廣告。", color = colors.subtext, fontSize = 12.sp)
        }
    }

    // 加時二次確認彈窗
    pendingAddMinutes?.let { mins ->
        AlertDialog(
            onDismissRequest = { pendingAddMinutes = null },
            title = { Text("確定加多 $mins 分鐘？") },
            text = { Text("只加今日額度，即時生效。") },
            confirmButton = {
                TextButton(onClick = {
                    val (updated, wasExhausted) = repo.addBonusMinutes(mins)
                    pendingAddMinutes = null
                    postExtendAlert = if (wasExhausted) {
                        Copy.extendAfterBlock(updated, mins)
                    } else {
                        Copy.extendConfirm(updated, mins)
                    }
                }) { Text("照加") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAddMinutes = null }) { Text("算數") }
            }
        )
    }

    // 加時後搶口提示
    postExtendAlert?.let { msg ->
        AlertDialog(
            onDismissRequest = { postExtendAlert = null },
            title = { Text("咪再碌") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { postExtendAlert = null }) { Text("知喇") }
            }
        )
    }

    // 還原預設設定確認
    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("還原預設設定？") },
            text = { Text("會將每日額度、語氣、HUD 同擋法強度還原預設；今日已用時間同歷史圖表會保留。") },
            confirmButton = {
                TextButton(onClick = {
                    repo.restoreDefaults()
                    confirmRestore = false
                }) { Text("確定還原") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, colors: MiZaiLukColors, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.card),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            content()
        }
    }
}
