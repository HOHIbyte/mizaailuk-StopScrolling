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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizaailuk.app.data.AppLang
import com.mizaailuk.app.data.CopyEngine
import com.mizaailuk.app.data.MiZaiLukState
import com.mizaailuk.app.data.SupportTreats
import com.mizaailuk.app.data.UiStrings

@Composable
fun TodayScreen(
    state: MiZaiLukState,
    colors: MiZaiLukColors,
    accessibilityEnabled: Boolean,
    overlayEnabled: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onExtendMinutes: (Int) -> Int,
    onSimulateTenSeconds: () -> Unit,
    onExportStoryCard: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onCycleLang: () -> Unit
) {
    val context = LocalContext.current
    val isEn = state.lang == AppLang.EN
    val usedMin = (state.usedSeconds + 30) / 60
    val quotaMin = (state.allowanceSeconds() + 30) / 60
    val remMin = (state.remainingSeconds() + 30) / 60
    val progress = if (quotaMin > 0) (usedMin.toFloat() / quotaMin.toFloat()).coerceIn(0f, 1f) else 0f

    val bonusAddedMin = (state.bonusSeconds + 30) / 60
    val capReached = state.remainingBonusCapSeconds() <= 0

    var showSupport by remember { mutableStateOf(false) }
    var treatPair by remember { mutableStateOf(SupportTreats.pickRandom(state.lang, -1)) }
    var pendingExtendMin by remember { mutableStateOf<Int?>(null) }

    fun triggerExtend(mins: Int) {
        if (capReached) {
            Toast.makeText(
                context,
                if (isEn) "Daily bonus cap (30m) reached." else "今日已經加盡 30 分鐘，唔好再加喇。",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (state.extendFrictionEnabled) {
            pendingExtendMin = mins
        } else {
            val added = onExtendMinutes(mins)
            if (added > 0) {
                Toast.makeText(
                    context,
                    if (isEn) "Added +${added}m today." else "加咗 ${added} 分鐘，認輸啦喂。",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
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
            Column {
                Text(
                    text = if (isEn) "StopScrolling" else "咪再碌 StopScrolling",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Text(
                    text = "v1.6.1 · ${state.dayKey}" + if (state.isQuotaLocked()) " · 🔒" else "",
                    fontSize = 12.sp,
                    color = colors.subtext
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onCycleLang, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(
                        when (state.lang) {
                            AppLang.ZH_HK -> "港"
                            AppLang.ZH_TW -> "台"
                            AppLang.EN -> "EN"
                        },
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(onClick = onToggleTheme, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(if (colors.bg.red < 0.2f) "☀️" else "🌙", fontSize = 12.sp)
                }
            }
        }

        // Permission & status quick check + 10s test trigger
        Surface(
            color = colors.card,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Service & Quick Test" else "服務狀態同測試",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val accText = if (accessibilityEnabled) {
                        if (isEn) "🟢 Accessibility ON" else "🟢 無障礙已開"
                    } else {
                        if (isEn) "🔴 Accessibility OFF" else "🔴 無障礙未開"
                    }
                    val ovText = if (overlayEnabled) {
                        if (isEn) "🟢 Overlay ON" else "🟢 懸浮窗已開"
                    } else {
                        if (isEn) "🔴 Overlay OFF" else "🔴 懸浮窗未開"
                    }
                    Text(accText, fontSize = 12.sp, color = if (accessibilityEnabled) colors.ink else colors.danger)
                    Text(ovText, fontSize = 12.sp, color = if (overlayEnabled) colors.ink else colors.danger)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!accessibilityEnabled) {
                        Button(
                            onClick = onOpenAccessibility,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) {
                            Text(if (isEn) "Enable Accessibility" else "去開無障礙", fontSize = 12.sp)
                        }
                    }
                    if (!overlayEnabled) {
                        OutlinedButton(onClick = onOpenOverlayPermission, modifier = Modifier.weight(1f)) {
                            Text(if (isEn) "Allow Overlay" else "去開懸浮窗", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onSimulateTenSeconds()
                            Toast.makeText(
                                context,
                                if (isEn) "Set remaining to ~10s for testing." else "已調至剩餘約 10 秒，返去碌陣試封鎖牆。",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isEn) "Test 10s Left" else "模擬剩 10 秒", fontSize = 12.sp)
                    }
                }
            }
        }

        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = UiStrings.usedVsQuota(state.lang, usedMin, quotaMin),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Text(
                    text = UiStrings.remainingMin(state.lang, remMin) +
                        if (state.isCurfewActive()) (if (isEn) " · Curfew Active" else " · 深夜門禁中") else "",
                    fontSize = 13.sp,
                    color = colors.subtext
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.line)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (usedMin > quotaMin) colors.danger else colors.accent)
                    )
                }
                Text(
                    text = CopyEngine.progressTease(state),
                    fontSize = 13.sp,
                    color = colors.subtext
                )
            }
        }

        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) "Add Today's Quota (Max 30m)" else "加今日額度（最多加 30 分鐘）",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.ink
                    )
                    Text(
                        text = if (isEn) "Added ${bonusAddedMin}/30m" else "已加 ${bonusAddedMin}/30 分鐘",
                        fontSize = 12.sp,
                        color = if (capReached) colors.danger else colors.subtext
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { triggerExtend(5) },
                        enabled = !capReached,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isEn) "+5m" else "加五分鐘", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { triggerExtend(10) },
                        enabled = !capReached,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isEn) "+10m" else "加十分鐘", fontSize = 13.sp)
                    }
                }
                if (capReached) {
                    Text(
                        text = if (isEn) "Daily 30-minute bonus limit reached." else "今日已經加盡 30 分鐘，唔好再加喇。",
                        fontSize = 12.sp,
                        color = colors.danger
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(if (isEn) "Settings" else "設定")
            }
            OutlinedButton(onClick = onExportStoryCard, modifier = Modifier.weight(1f)) {
                Text(if (isEn) "Story Card" else "IG 戰績卡")
            }
        }

        OutlinedButton(
            onClick = {
                treatPair = SupportTreats.pickRandom(state.lang, treatPair.first)
                showSupport = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("${treatPair.second.emoji} ${treatPair.second.shortLabel}")
        }

        Text(
            text = CopyEngine.authorLine(state.lang),
            fontSize = 11.sp,
            color = colors.subtext,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    pendingExtendMin?.let { mins ->
        AlertDialog(
            onDismissRequest = { pendingExtendMin = null },
            title = { Text(if (isEn) "Confirm Extra Time" else "加時前諗清楚", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isEn) "Add +${mins}m today? (Max +30m/day)"
                    else "真係要加多 ${mins} 分鐘？加完今日就多咗 ${mins} 分鐘碌短片。"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = onExtendMinutes(mins)
                        pendingExtendMin = null
                        if (added > 0) {
                            Toast.makeText(
                                context,
                                if (isEn) "Added +${added}m." else "加咗 ${added} 分鐘，認輸啦喂。",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text(if (isEn) "Add" else "照加")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExtendMin = null }) {
                    Text(if (isEn) "Cancel" else "算喇")
                }
            }
        )
    }

    if (showSupport) {
        SupportTreatDialog(
            lang = state.lang,
            treat = treatPair.second,
            colors = colors,
            onReroll = { treatPair = SupportTreats.pickRandom(state.lang, treatPair.first) },
            onDismiss = { showSupport = false }
        )
    }
}
