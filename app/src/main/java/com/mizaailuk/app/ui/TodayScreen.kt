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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizaailuk.app.data.AppLang
import com.mizaailuk.app.data.CopyEngine
import com.mizaailuk.app.data.MiZaiLukState
import com.mizaailuk.app.data.PlatformTarget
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
    onExtendMinutes: (Int) -> Unit,
    onExportStoryCard: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onCycleLang: () -> Unit
) {
    val isEn = state.lang == AppLang.EN
    val usedMin = (state.usedSeconds + 30) / 60
    val quotaMin = (state.allowanceSeconds() + 30) / 60
    val remMin = (state.remainingSeconds() + 30) / 60
    val progress = if (quotaMin > 0) (usedMin.toFloat() / quotaMin.toFloat()).coerceIn(0f, 1f) else 0f

    var showSupport by remember { mutableStateOf(false) }
    var treatPair by remember { mutableStateOf(SupportTreats.pickRandom(state.lang, -1)) }
    var pendingExtendMin by remember { mutableStateOf<Int?>(null) }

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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isEn) "StopScrolling" else "咪再碌 StopScrolling",
                            fontSize = if (isWide) 26.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Text(
                            text = "v1.5.9 · ${state.dayKey}" +
                                if (state.isQuotaLocked()) (if (isEn) " · 🔒 Quota Locked" else " · 🔒 額度已鎖定") else "",
                            fontSize = 12.sp,
                            color = colors.subtext
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onCycleLang,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                when (state.lang) {
                                    AppLang.ZH_HK -> "港"
                                    AppLang.ZH_TW -> "台"
                                    AppLang.EN -> "EN"
                                },
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleTheme,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (colors.bg.red < 0.2f) "☀️" else "🌙", fontSize = 12.sp)
                        }
                    }
                }

                // Setup Banner
                if (!accessibilityEnabled || !overlayEnabled) {
                    Surface(
                        color = colors.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isEn) "Setup Required" else "啟用前準備",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = colors.danger
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!accessibilityEnabled) {
                                    Button(
                                        onClick = onOpenAccessibility,
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) {
                                        Text(if (isEn) "Enable Accessibility" else "開啟無障礙服務")
                                    }
                                }
                                if (!overlayEnabled) {
                                    OutlinedButton(onClick = onOpenOverlayPermission) {
                                        Text(if (isEn) "Allow Overlay" else "允許浮動視窗")
                                    }
                                }
                            }
                        }
                    }
                }

                // Main Content: 2-Column on Wide / Landscape, 1-Column on Phone
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuotaCard(state, colors, isEn, usedMin, quotaMin, remMin, progress)
                            ExtendCard(isEn, colors) { m ->
                                if (state.extendFrictionEnabled) pendingExtendMin = m else onExtendMinutes(m)
                            }
                            PlatformBreakdownCard(state, colors, isEn)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TrendChartCard(state, colors, isEn)
                            BreakageStatsCard(state, colors, isEn)
                            ActionButtonsCard(
                                isEn = isEn,
                                colors = colors,
                                treatEmoji = treatPair.second.emoji,
                                treatLabel = treatPair.second.shortLabel,
                                onOpenSettings = onOpenSettings,
                                onExportStoryCard = onExportStoryCard,
                                onOpenSupport = {
                                    treatPair = SupportTreats.pickRandom(state.lang, treatPair.first)
                                    showSupport = true
                                }
                            )
                        }
                    }
                } else {
                    QuotaCard(state, colors, isEn, usedMin, quotaMin, remMin, progress)
                    ExtendCard(isEn, colors) { m ->
                        if (state.extendFrictionEnabled) pendingExtendMin = m else onExtendMinutes(m)
                    }
                    PlatformBreakdownCard(state, colors, isEn)
                    TrendChartCard(state, colors, isEn)
                    BreakageStatsCard(state, colors, isEn)
                    ActionButtonsCard(
                        isEn = isEn,
                        colors = colors,
                        treatEmoji = treatPair.second.emoji,
                        treatLabel = treatPair.second.shortLabel,
                        onOpenSettings = onOpenSettings,
                        onExportStoryCard = onExportStoryCard,
                        onOpenSupport = {
                            treatPair = SupportTreats.pickRandom(state.lang, treatPair.first)
                            showSupport = true
                        }
                    )
                }
            }
        }
    }

    // Extend Friction Confirmation Dialog
    val confirmMin = pendingExtendMin
    if (confirmMin != null) {
        AlertDialog(
            onDismissRequest = { pendingExtendMin = null },
            title = {
                Text(if (isEn) "Confirm Extra Time" else "確定要加時？", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    if (isEn)
                        "You are about to add +${confirmMin}m to today's short-video quota. Is it really worth your sleep and focus?"
                    else
                        "你準備加多 $confirmMin 分鐘短片額度。真係值得用你嘅專注力同休息時間去換？"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExtendMinutes(confirmMin)
                        pendingExtendMin = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text(if (isEn) "Yes, Add +${confirmMin}m" else "照加 +${confirmMin}m")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExtendMin = null }) {
                    Text(if (isEn) "Cancel" else "算了，唔加")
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

@Composable
private fun QuotaCard(
    state: MiZaiLukState,
    colors: MiZaiLukColors,
    isEn: Boolean,
    usedMin: Int,
    quotaMin: Int,
    remMin: Int,
    progress: Float
) {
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
                    if (state.isCurfewActive()) (if (isEn) " · 🌙 Curfew Active" else " · 🌙 深夜門禁中") else "",
                fontSize = 13.sp,
                color = if (state.isCurfewActive()) colors.danger else colors.subtext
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
}

@Composable
private fun ExtendCard(
    isEn: Boolean,
    colors: MiZaiLukColors,
    onExtend: (Int) -> Unit
) {
    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isEn) "Add Today's Time" else "加今日額度",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = colors.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { m ->
                    OutlinedButton(
                        onClick = { onExtend(m) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text("+${m}m", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformBreakdownCard(
    state: MiZaiLukState,
    colors: MiZaiLukColors,
    isEn: Boolean
) {
    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isEn) "Today by Platform" else "各平台今日用量",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = colors.ink
            )
            val totalSec = state.usedByTarget.values.sum().coerceAtLeast(1)
            PlatformTarget.entries.forEach { target ->
                val sec = state.usedByTarget[target.id] ?: 0
                val min = (sec + 30) / 60
                val ratio = (sec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
                val enabled = state.enabledTargets.contains(target.id)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = target.displayLabel(state.lang) + if (!enabled) (if (isEn) " (Off)" else "（已停用）") else "",
                            fontSize = 13.sp,
                            color = if (enabled) colors.ink else colors.subtext
                        )
                        Text(
                            text = if (isEn) "${min}m" else "$min 分鐘",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.subtext
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.line)
                    ) {
                        if (sec > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendChartCard(
    state: MiZaiLukState,
    colors: MiZaiLukColors,
    isEn: Boolean
) {
    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (isEn) "7-Day Trend (Minutes)" else "近 7 日用量趨勢（分鐘）",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = colors.ink
            )
            val recent = state.history.takeLast(6).map {
                Triple(it.dayKey.takeLast(5), (it.usedSeconds + 30) / 60, (it.limitSeconds + it.bonusSeconds + 30) / 60)
            } + Triple(
                if (isEn) "Today" else "今日",
                (state.usedSeconds + 30) / 60,
                (state.allowanceSeconds() + 30) / 60
            )
            val maxMin = recent.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(15) ?: 15

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                recent.forEach { (label, used, limit) ->
                    val frac = (used.toFloat() / maxMin.toFloat()).coerceIn(0.05f, 1f)
                    val over = used > limit && limit > 0
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "${used}m",
                            fontSize = 10.sp,
                            color = colors.subtext,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height((72f * frac).dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(if (over) colors.danger else colors.accent)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            color = colors.subtext,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakageStatsCard(
    state: MiZaiLukState,
    colors: MiZaiLukColors,
    isEn: Boolean
) {
    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isEn) "Breakage & Peak Hours" else "破功統計與高危時段",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = colors.ink
            )
            val bonusMin = (state.bonusSeconds + 30) / 60
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEn) "Extensions Today: ${state.extendCount}" else "今日加時次數：${state.extendCount} 次",
                    fontSize = 13.sp,
                    color = colors.ink
                )
                Text(
                    text = if (isEn) "Extra: +${bonusMin}m" else "已加額度：+$bonusMin 分鐘",
                    fontSize = 13.sp,
                    color = if (bonusMin > 0) colors.danger else colors.subtext
                )
            }
            val topHours = state.breakByHour.entries
                .sortedByDescending { it.value }
                .take(3)
            Text(
                text = if (topHours.isEmpty()) {
                    if (isEn) "No slip records today. Keep it up!" else "今日暫無破功紀錄，繼續保持！"
                } else {
                    val summary = topHours.joinToString(" · ") { "${it.key}:00 (${it.value})" }
                    if (isEn) "Peak slip hours: $summary" else "最易破功時段：$summary"
                },
                fontSize = 12.sp,
                color = colors.subtext
            )
        }
    }
}

@Composable
private fun ActionButtonsCard(
    isEn: Boolean,
    colors: MiZaiLukColors,
    treatEmoji: String,
    treatLabel: String,
    onOpenSettings: () -> Unit,
    onExportStoryCard: () -> Unit,
    onOpenSupport: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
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
        OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth()) {
            Text("$treatEmoji $treatLabel")
        }
    }
}
