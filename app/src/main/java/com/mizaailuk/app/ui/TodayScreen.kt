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
                    text = "v1.5.8.1 · ${state.dayKey}",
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
                    if (!accessibilityEnabled) {
                        Button(onClick = onOpenAccessibility, colors = ButtonDefaults.buttonColors(containerColor = colors.accent)) {
                            Text(if (isEn) "Enable Accessibility Service" else "開啟無障礙服務")
                        }
                    }
                    if (!overlayEnabled) {
                        OutlinedButton(onClick = onOpenOverlayPermission) {
                            Text(if (isEn) "Allow Display Over Apps" else "允許顯示在其他應用程式上層")
                        }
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
                Text(
                    text = if (isEn) "Add Today's Time" else "加今日額度",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.ink
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { m ->
                        OutlinedButton(
                            onClick = { onExtendMinutes(m) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text("+${m}m", fontSize = 13.sp)
                        }
                    }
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
