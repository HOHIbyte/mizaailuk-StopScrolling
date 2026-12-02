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
    val isLocked = state.isQuotaLocked()

    var weekdayMin by remember(state.weekdayLimitSeconds) { mutableStateOf((state.weekdayLimitSeconds / 60).coerceIn(1, 120)) }
    var weekendEnabled by remember(state.weekendLimitEnabled) { mutableStateOf(state.weekendLimitEnabled) }
    var weekendMin by remember(state.weekendLimitSeconds) { mutableStateOf((state.weekendLimitSeconds / 60).coerceIn(1, 180)) }
    var curfewEnabled by remember(state.curfewEnabled) { mutableStateOf(state.curfewEnabled) }
    var curfewStartMin by remember(state.curfewStartMinutes) { mutableStateOf(state.curfewStartMinutes) }
    var curfewEndMin by remember(state.curfewEndMinutes) { mutableStateOf(state.curfewEndMinutes) }
    var frictionEnabled by remember(state.extendFrictionEnabled) { mutableStateOf(state.extendFrictionEnabled) }
    var showHud by remember(state.showHud) { mutableStateOf(state.showHud) }
    var selectedTone by remember(state.tone) { mutableStateOf(state.tone) }
    var selectedIntensity by remember(state.intensity) { mutableStateOf(state.intensity) }
    var enabledTargets by remember(state.enabledTargets) { mutableStateOf(state.enabledTargets) }
    var customPackagesText by remember(state.customPackages) { mutableStateOf(state.customPackages.joinToString(", ")) }
    var customWall by remember(state.customWallMessage) { mutableStateOf(state.customWallMessage) }
    var quotaLockUntilMs by remember(state.quotaLockUntilMs) { mutableStateOf(state.quotaLockUntilMs) }
    var syncPayloadText by remember { mutableStateOf("") }
    var driveToken by remember { mutableStateOf("") }

    fun saveAll() {
        val pkgs = customPackagesText
            .split(",", "\n", " ")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        onSaveState(
            state.copy(
                weekdayLimitSeconds = weekdayMin * 60,
                weekendLimitEnabled = weekendEnabled,
                weekendLimitSeconds = weekendMin * 60,
                quotaLockUntilMs = quotaLockUntilMs,
                curfewEnabled = curfewEnabled,
                curfewStartMinutes = curfewStartMin,
                curfewEndMinutes = curfewEndMin,
                extendFrictionEnabled = frictionEnabled,
                showHud = showHud,
                tone = selectedTone,
                intensity = selectedIntensity,
                enabledTargets = enabledTargets,
                customPackages = pkgs,
                customWallMessage = customWall.trim()
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val isWide = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 960.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                    Button(
                        onClick = { saveAll() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(if (isEn) "Save" else "儲存設定")
                    }
                }

                val quotaCard: @Composable () -> Unit = {
                    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isEn) "Daily Quotas" else "每日額度上限",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.ink
                            )
                            if (isLocked) {
                                Text(
                                    text = if (isEn) "🔒 Quota is locked until lock expires." else "🔒 時限額度鎖生效中，暫不可調高上限。",
                                    fontSize = 12.sp,
                                    color = colors.danger
                                )
                            }
                            Text(
                                text = if (isEn) "Weekday: $weekdayMin min (Max 120)" else "平日上限：$weekdayMin 分鐘（上限 120）",
                                color = colors.ink,
                                fontSize = 14.sp
                            )
                            Slider(
                                value = weekdayMin.toFloat(),
                                onValueChange = { if (!isLocked) weekdayMin = it.toInt().coerceIn(1, 120) },
                                valueRange = 1f..120f,
                                enabled = !isLocked
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = weekendEnabled,
                                    onCheckedChange = { if (!isLocked) weekendEnabled = it },
                                    enabled = !isLocked
                                )
                                Text(if (isEn) "Separate Weekend Quota (Max 180m)" else "週末分開額度（上限 180 分鐘）", color = colors.ink, fontSize = 13.sp)
                            }
                            if (weekendEnabled) {
                                Text(
                                    text = if (isEn) "Weekend: $weekendMin min" else "週末上限：$weekendMin 分鐘",
                                    color = colors.subtext,
                                    fontSize = 13.sp
                                )
                                Slider(
                                    value = weekendMin.toFloat(),
                                    onValueChange = { if (!isLocked) weekendMin = it.toInt().coerceIn(1, 180) },
                                    valueRange = 1f..180f,
                                    enabled = !isLocked
                                )
                            }
                            HorizontalDivider(color = colors.line)
                            Text(
                                text = if (isEn) "Quota Lock (Prevent impulsive edits)" else "時限額度鎖（防止一時衝動偷改）",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = colors.ink
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1 to "24h", 3 to if (isEn) "3d" else "3 日", 7 to if (isEn) "7d" else "7 日").forEach { (days, label) ->
                                    OutlinedButton(
                                        onClick = {
                                            val target = System.currentTimeMillis() + days * 24L * 3600L * 1000L
                                            if (target > quotaLockUntilMs) quotaLockUntilMs = target
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
                                        Text("🔒 $label", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                val curfewAndBehaviorCard: @Composable () -> Unit = {
                    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isEn) "Curfew, Intensity & Tone" else "深夜門禁、強度與語氣",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.ink
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = curfewEnabled, onCheckedChange = { curfewEnabled = it })
                                Text(
                                    text = if (isEn)
                                        "Late-Night Curfew (${formatMinutes(curfewStartMin)}–${formatMinutes(curfewEndMin)})"
                                    else
                                        "深夜門禁（${formatMinutes(curfewStartMin)} – ${formatMinutes(curfewEndMin)}）",
                                    color = colors.ink,
                                    fontSize = 13.sp
                                )
                            }
                            if (curfewEnabled) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        Triple("22:30–07:00", 22 * 60 + 30, 7 * 60),
                                        Triple("23:30–07:00", 23 * 60 + 30, 7 * 60),
                                        Triple("00:00–08:00", 0, 8 * 60)
                                    ).forEach { (label, s, e) ->
                                        OutlinedButton(
                                            onClick = { curfewStartMin = s; curfewEndMin = e },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                                        ) {
                                            Text(label, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = frictionEnabled, onCheckedChange = { frictionEnabled = it })
                                Text(if (isEn) "Extend Friction (Confirmation step)" else "加時心理阻力（加時前二次確認）", color = colors.ink, fontSize = 13.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = showHud, onCheckedChange = { showHud = it })
                                Text(if (isEn) "Show Floating Remaining-Time HUD" else "顯示浮動剩餘時間 HUD", color = colors.ink, fontSize = 13.sp)
                            }

                            Text(
                                text = if (isEn) "Block Intensity" else "封鎖強度",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = colors.ink
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BlockIntensity.entries.forEach { level ->
                                    val selected = selectedIntensity == level
                                    val label = when (level) {
                                        BlockIntensity.SOFT -> if (isEn) "Soft" else "溫和"
                                        BlockIntensity.LIGHT -> if (isEn) "Light" else "標準"
                                        BlockIntensity.STRONG -> if (isEn) "Strong" else "嚴格"
                                    }
                                    if (selected) {
                                        Button(
                                            onClick = { selectedIntensity = level },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                        ) { Text(label, fontSize = 12.sp) }
                                    } else {
                                        OutlinedButton(
                                            onClick = { selectedIntensity = level },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                        ) { Text(label, fontSize = 12.sp) }
                                    }
                                }
                            }

                            Text(
                                text = if (isEn) "Tone Pack" else "語氣包",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = colors.ink
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TonePack.entries.forEach { tone ->
                                    val selected = selectedTone == tone
                                    val label = when (tone) {
                                        TonePack.TEASE -> if (isEn) "Tease" else "寸嘴"
                                        TonePack.CALM -> if (isEn) "Calm" else "冷靜"
                                        TonePack.MOM -> if (isEn) "Mom" else "阿媽"
                                        TonePack.BOSS -> if (isEn) "Boss" else "老細"
                                    }
                                    if (selected) {
                                        Button(
                                            onClick = { selectedTone = tone },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                        ) { Text(label, fontSize = 12.sp) }
                                    } else {
                                        OutlinedButton(
                                            onClick = { selectedTone = tone },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                        ) { Text(label, fontSize = 12.sp) }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customWall,
                                onValueChange = { customWall = it.take(60) },
                                label = { Text(if (isEn) "Custom Block Wall Text" else "自訂封鎖牆句子（最多 60 字）") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                val platformsCard: @Composable () -> Unit = {
                    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isEn) "Monitored Platforms" else "監測平台開關（只擋短片）",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.ink
                            )
                            PlatformTarget.entries.forEach { target ->
                                val checked = enabledTargets.contains(target.id)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            enabledTargets = if (isChecked) enabledTargets + target.id else enabledTargets - target.id
                                        }
                                    )
                                    Text(target.displayLabel(state.lang), color = colors.ink, fontSize = 13.sp)
                                }
                            }
                            OutlinedTextField(
                                value = customPackagesText,
                                onValueChange = { customPackagesText = it },
                                label = { Text(if (isEn) "Custom App Packages (comma separated)" else "自訂 App 套件名（逗號分隔）") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2
                            )
                        }
                    }
                }

                val syncCard: @Composable () -> Unit = {
                    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isEn) "Cross-Device Sync (JSON / Drive)" else "跨裝置額度同步（JSON / Drive）",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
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

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            quotaCard()
                            platformsCard()
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            curfewAndBehaviorCard()
                            syncCard()
                        }
                    }
                } else {
                    quotaCard()
                    curfewAndBehaviorCard()
                    platformsCard()
                    syncCard()
                }
            }
        }
    }
}

private fun formatMinutes(totalMin: Int): String {
    val h = (totalMin / 60) % 24
    val m = totalMin % 60
    return "%02d:%02d".format(h, m)
}
