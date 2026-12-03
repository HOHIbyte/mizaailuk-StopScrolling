package com.mizaailuk.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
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
    var quotaLockBundled by remember(state.quotaLockBundled) { mutableStateOf(state.quotaLockBundled) }

    var showUnlockDialog by remember { mutableStateOf(false) }
    var surrenderInput by remember { mutableStateOf("") }
    var syncPayloadText by remember { mutableStateOf("") }
    var driveToken by remember { mutableStateOf("") }

    val requiredPhrase = CopyEngine.surrenderPhrase(state.lang)

    fun saveAll() {
        val pkgs = customPackagesText
            .split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val origWeekdayMin = (state.weekdayLimitSeconds / 60).coerceIn(1, 120)
        val origWeekendMin = (state.weekendLimitSeconds / 60).coerceIn(1, 180)
        val safeWeekdayMin = if (isLocked) weekdayMin.coerceAtMost(origWeekdayMin) else weekdayMin
        val safeWeekendMin = if (isLocked) weekendMin.coerceAtMost(origWeekendMin) else weekendMin
        val safeCurfew = if (isLocked && quotaLockBundled && state.curfewEnabled) true else curfewEnabled
        val safeFriction = if (isLocked && quotaLockBundled && state.extendFrictionEnabled) true else frictionEnabled

        onSaveState(
            state.copy(
                weekdayLimitSeconds = safeWeekdayMin * 60,
                weekendLimitEnabled = if (isLocked) state.weekendLimitEnabled else weekendEnabled,
                weekendLimitSeconds = safeWeekendMin * 60,
                quotaLockUntilMs = quotaLockUntilMs,
                quotaLockBundled = quotaLockBundled,
                curfewEnabled = safeCurfew,
                curfewStartMinutes = curfewStartMin,
                curfewEndMinutes = curfewEndMin,
                extendFrictionEnabled = safeFriction,
                showHud = showHud,
                tone = selectedTone,
                intensity = selectedIntensity,
                enabledTargets = enabledTargets,
                customPackages = pkgs,
                customWallMessage = customWall.trim()
            )
        )
        Toast.makeText(
            context,
            if (isEn) "Saved." else "改好晒，儲存咗。",
            Toast.LENGTH_SHORT
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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
                Text(if (isEn) "Save" else "儲存")
            }
        }

        // Quotas + Lock
        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Daily Quotas" else "每日額度上限",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.ink
                )
                Text(
                    text = if (isEn) "Weekday: $weekdayMin min (Max 120)" else "平日上限：$weekdayMin 分鐘（上限 120）",
                    color = colors.ink,
                    fontSize = 14.sp
                )
                Slider(
                    value = weekdayMin.toFloat(),
                    onValueChange = { nextVal ->
                        val v = nextVal.toInt().coerceIn(1, 120)
                        val maxAllowed = if (isLocked) (state.weekdayLimitSeconds / 60).coerceIn(1, 120) else 120
                        weekdayMin = v.coerceAtMost(maxAllowed)
                    },
                    valueRange = 1f..120f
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
                        onValueChange = { nextVal ->
                            val v = nextVal.toInt().coerceIn(1, 180)
                            val maxAllowed = if (isLocked) (state.weekendLimitSeconds / 60).coerceIn(1, 180) else 180
                            weekendMin = v.coerceAtMost(maxAllowed)
                        },
                        valueRange = 1f..180f
                    )
                }

                HorizontalDivider(color = colors.line)
                Text(
                    text = if (isEn) "🔒 Quota Lock (Surrender to Unlock)" else "🔒 時限額度鎖（鎖緊期間只准改嚴，解鎖要認輸）",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.ink
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = quotaLockBundled,
                        onCheckedChange = { if (!isLocked) quotaLockBundled = it },
                        enabled = !isLocked
                    )
                    Text(
                        if (isEn) "Bundle curfew & extend friction lock" else "連坐鎖埋「深夜門禁」同「加時阻力」",
                        color = colors.ink,
                        fontSize = 12.sp
                    )
                }

                if (!isLocked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            1 to (if (isEn) "24h" else "鎖 1 日"),
                            3 to (if (isEn) "3d" else "鎖 3 日"),
                            7 to (if (isEn) "7d" else "鎖 7 日"),
                            365 to (if (isEn) "Lock" else "直接鎖")
                        ).forEach { (days, label) ->
                            OutlinedButton(
                                onClick = {
                                    val lockedUntil = System.currentTimeMillis() + days * 24L * 3600L * 1000L
                                    quotaLockUntilMs = lockedUntil
                                    onSaveState(
                                        state.copy(
                                            weekdayLimitSeconds = weekdayMin * 60,
                                            weekendLimitEnabled = weekendEnabled,
                                            weekendLimitSeconds = weekendMin * 60,
                                            quotaLockUntilMs = lockedUntil,
                                            quotaLockBundled = quotaLockBundled,
                                            curfewEnabled = if (quotaLockBundled) curfewEnabled else state.curfewEnabled,
                                            extendFrictionEnabled = if (quotaLockBundled) frictionEnabled else state.extendFrictionEnabled
                                        )
                                    )
                                    Toast.makeText(
                                        context,
                                        if (isEn) "Quota locked." else "鎖實咗喇，唔好偷改放水。",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Text("🔒 $label", fontSize = 11.sp)
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isEn) "🔒 Locked. You can only lower limits or surrender to unlock."
                        else "🔒 鎖緊中：只可以改低上限，想解鎖就要認輸打字。",
                        fontSize = 12.sp,
                        color = colors.danger
                    )
                    OutlinedButton(
                        onClick = {
                            surrenderInput = ""
                            showUnlockDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEn) "Surrender & Unlock" else "認輸解鎖", fontSize = 13.sp, color = colors.danger)
                    }
                }
            }
        }

        // Curfew, Intensity & Tone
        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Curfew, Intensity & Tone" else "深夜門禁、強度同語氣",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.ink
                )
                val curfewEditable = !(isLocked && quotaLockBundled && state.curfewEnabled)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = curfewEnabled,
                        onCheckedChange = { if (curfewEditable) curfewEnabled = it },
                        enabled = curfewEditable
                    )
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
                val frictionEditable = !(isLocked && quotaLockBundled && state.extendFrictionEnabled)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = frictionEnabled,
                        onCheckedChange = { if (frictionEditable) frictionEnabled = it },
                        enabled = frictionEditable
                    )
                    Text(
                        if (isEn) "Extend Friction" else "加時阻力（加時前彈句問清楚）",
                        color = colors.ink,
                        fontSize = 13.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showHud, onCheckedChange = { showHud = it })
                    Text(
                        if (isEn) "Draggable Floating HUD" else "浮動剩餘時間膠囊（可拖曳移位）",
                        color = colors.ink,
                        fontSize = 13.sp
                    )
                }

                Text(if (isEn) "Tone Pack" else "語氣包", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink)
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

        // Monitored platforms & custom apps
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
                    label = { Text(if (isEn) "Custom Apps (comma separated)" else "自訂 App 名稱或套件名（逗號分隔）") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Text(
                    text = if (isEn)
                        "Tip: facebook / instagram / youtube only count short-video views; long videos are ignored."
                    else
                        "提示：填 facebook / instagram / youtube 只會計短片畫面，睇長片唔會亂計時。",
                    fontSize = 11.sp,
                    color = colors.subtext
                )
            }
        }

        // Cross-device sync
        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Cross-Device Sync (JSON / Drive)" else "跨裝置夾額度（JSON / Drive）",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.ink
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { syncPayloadText = onExportSync() }) {
                        Text(if (isEn) "Export JSON" else "匯出 JSON")
                    }
                    OutlinedButton(
                        onClick = {
                            if (syncPayloadText.isNotBlank()) {
                                val ok = onImportSync(syncPayloadText)
                                Toast.makeText(
                                    context,
                                    if (ok) (if (isEn) "Merged." else "合併咗。") else (if (isEn) "Invalid JSON or day mismatch." else "JSON 格式唔啱或者唔係今日紀錄。"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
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

        Text(
            text = CopyEngine.authorLine(state.lang),
            fontSize = 11.sp,
            color = colors.subtext,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (showUnlockDialog) {
        AlertDialog(
            onDismissRequest = { showUnlockDialog = false },
            title = { Text(if (isEn) "Surrender to Unlock" else "要解鎖就要認輸", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isEn) "Type this exact phrase to unlock:" else "逐隻字打齊下面呢句先解到鎖：",
                        fontSize = 13.sp,
                        color = colors.subtext
                    )
                    Text(
                        text = requiredPhrase,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    OutlinedTextField(
                        value = surrenderInput,
                        onValueChange = { surrenderInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                val matched = surrenderInput.trim() == requiredPhrase
                Button(
                    onClick = {
                        if (matched) {
                            quotaLockUntilMs = 0L
                            showUnlockDialog = false
                            onSaveState(
                                state.copy(
                                    weekdayLimitSeconds = weekdayMin * 60,
                                    weekendLimitEnabled = weekendEnabled,
                                    weekendLimitSeconds = weekendMin * 60,
                                    quotaLockUntilMs = 0L
                                )
                            )
                            Toast.makeText(
                                context,
                                if (isEn) "Unlocked. Next time hold on longer!" else "解開咗喇，下次頂耐啲啦！",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                if (isEn) "Phrase doesn't match yet." else "未打啱成句，再打多次。",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = matched,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text(if (isEn) "Confirm Surrender" else "認輸解鎖")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockDialog = false }) {
                    Text(if (isEn) "Cancel" else "算喇唔解")
                }
            }
        )
    }
}

private fun formatMinutes(totalMin: Int): String {
    val h = (totalMin / 60) % 24
    val m = totalMin % 60
    return "%02d:%02d".format(h, m)
}
