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
    state: MiZaiLukState,
    colors: MiZaiLukColors,
    onBack: () -> Unit,
    onSaveState: (MiZaiLukState) -> Unit,
    onExportSync: () -> String,
    onImportSync: (String) -> Boolean,
    onDriveSync: (String) -> Unit
) {
    val isEn = state.lang == AppLang.EN
    var weekdayMin by remember(state.weekdayLimitSeconds) { mutableStateOf((state.weekdayLimitSeconds / 60).coerceIn(1, 120)) }
    var weekendEnabled by remember(state.weekendLimitEnabled) { mutableStateOf(state.weekendLimitEnabled) }
    var weekendMin by remember(state.weekendLimitSeconds) { mutableStateOf((state.weekendLimitSeconds / 60).coerceIn(1, 180)) }
    var curfewEnabled by remember(state.curfewEnabled) { mutableStateOf(state.curfewEnabled) }
    var frictionEnabled by remember(state.extendFrictionEnabled) { mutableStateOf(state.extendFrictionEnabled) }
    var customWall by remember(state.customWallMessage) { mutableStateOf(state.customWallMessage) }
    var syncPayloadText by remember { mutableStateOf("") }
    var driveToken by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onBack) {
                Text(if (isEn) "← Back" else "← 返回")
            }
            Text(
                text = if (isEn) "Settings" else "設定",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        }

        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Weekday Quota: $weekdayMin min (Max 120)" else "平日上限：$weekdayMin 分鐘（上限 120）",
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Slider(
                    value = weekdayMin.toFloat(),
                    onValueChange = { weekdayMin = it.toInt().coerceIn(1, 120) },
                    valueRange = 1f..120f
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = weekendEnabled, onCheckedChange = { weekendEnabled = it })
                    Text(if (isEn) "Separate Weekend Quota (Max 180 min)" else "週末分開額度（上限 180 分鐘）", color = colors.ink)
                }
                if (weekendEnabled) {
                    Text(
                        text = if (isEn) "Weekend Quota: $weekendMin min" else "週末上限：$weekendMin 分鐘",
                        color = colors.subtext,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = weekendMin.toFloat(),
                        onValueChange = { weekendMin = it.toInt().coerceIn(1, 180) },
                        valueRange = 1f..180f
                    )
                }
            }
        }

        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = curfewEnabled, onCheckedChange = { curfewEnabled = it })
                    Text(if (isEn) "Late-Night Curfew (23:30–07:00)" else "深夜門禁（23:30 – 07:00）", color = colors.ink)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = frictionEnabled, onCheckedChange = { frictionEnabled = it })
                    Text(if (isEn) "Extend Friction" else "加時心理阻力", color = colors.ink)
                }
                OutlinedTextField(
                    value = customWall,
                    onValueChange = { customWall = it.take(60) },
                    label = { Text(if (isEn) "Custom Block Wall Text" else "自訂封鎖牆句子（最多 60 字）") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveState(
                            state.copy(
                                weekdayLimitSeconds = weekdayMin * 60,
                                weekendLimitEnabled = weekendEnabled,
                                weekendLimitSeconds = weekendMin * 60,
                                curfewEnabled = curfewEnabled,
                                extendFrictionEnabled = frictionEnabled,
                                customWallMessage = customWall.trim()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text(if (isEn) "Save Settings" else "儲存設定")
                }
            }
        }

        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Cross-Device Sync (JSON / Drive)" else "跨裝置額度同步（JSON / Drive）",
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { syncPayloadText = onExportSync() }) {
                        Text(if (isEn) "Export JSON" else "匯出 JSON")
                    }
                    OutlinedButton(onClick = { if (syncPayloadText.isNotBlank()) onImportSync(syncPayloadText) }) {
                        Text(if (isEn) "Merge JSON" else "合併 JSON")
                    }
                }
                if (syncPayloadText.isNotBlank()) {
                    OutlinedTextField(
                        value = syncPayloadText,
                        onValueChange = { syncPayloadText = it },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                }
                OutlinedTextField(
                    value = driveToken,
                    onValueChange = { driveToken = it.trim() },
                    label = { Text("Google Drive OAuth Token") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { if (driveToken.isNotBlank()) onDriveSync(driveToken) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text(if (isEn) "Sync Drive" else "立即同步 Drive")
                }
            }
        }
    }
}
