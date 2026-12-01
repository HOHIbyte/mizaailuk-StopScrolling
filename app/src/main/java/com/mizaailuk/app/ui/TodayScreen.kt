package com.mizaailuk.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizaailuk.app.data.*

@Composable
fun TodayScreen(
    state: AppState,
    colors: MiZaiLukColors,
    isAccessibilityEnabled: Boolean,
    isOverlayEnabled: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onToggleChartKind: (ChartKind) -> Unit,
    onGoSettings: () -> Unit
) {
    var selectedRange by remember { mutableStateOf(ChartRange.DAILY) }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 權限狀態提醒（未開先顯示）
        if (!isAccessibilityEnabled || !isOverlayEnabled) {
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.card),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("開返兩個權限先開始捉你", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (!isAccessibilityEnabled) {
                        Button(
                            onClick = onOpenAccessibility,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) { Text("1. 開啟無障礙偵測（咪再碌）") }
                    }
                    if (!isOverlayEnabled) {
                        Button(
                            onClick = onOpenOverlay,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) { Text("2. 允許顯示喺其他 App 上層") }
                    }
                }
            }
        }

        // 今日額度主卡（1.5.3：無加時、無延後、無暫停、無重設掣）
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.card),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("今日短片時間", color = colors.subtext, fontSize = 13.sp)
                val usedMin = state.usedSecondsToday / 60
                val totalMin = state.dailyLimitMinutes + state.bonusMinutesToday
                Text(
                    "已用 $usedMin 分鐘 / 今日額度 $totalMin 分鐘",
                    color = colors.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "剩餘 ${state.remainingSeconds / 60} 分 ${state.remainingSeconds % 60} 秒 · 基本 ${state.dailyLimitMinutes} 分鐘" +
                        if (state.bonusMinutesToday > 0) " · 今日加時 +${state.bonusMinutesToday} 分鐘" else "",
                    color = colors.subtext,
                    fontSize = 12.sp
                )

                val progress = (state.usedSecondsToday.toFloat() / state.effectiveLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = colors.accent,
                    trackColor = colors.bg
                )

                Text(
                    Copy.progressTease(state),
                    color = colors.text,
                    fontSize = 14.sp
                )

                OutlinedButton(
                    onClick = onGoSettings,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("打開設定", color = colors.accent)
                }
            }
        }

        // 短片時間圖表（日／週／月 ＋ 條形／圓餅）
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.card),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("短片時間圖表", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = state.chartKind == ChartKind.BAR,
                            onClick = { onToggleChartKind(ChartKind.BAR) },
                            label = { Text("條形") }
                        )
                        FilterChip(
                            selected = state.chartKind == ChartKind.PIE,
                            onClick = { onToggleChartKind(ChartKind.PIE) },
                            label = { Text("圓餅") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartRange.entries.forEach { range ->
                        FilterChip(
                            selected = selectedRange == range,
                            onClick = { selectedRange = range },
                            label = { Text(range.label) }
                        )
                    }
                }

                if (state.chartKind == ChartKind.BAR) {
                    val points = buildBarPoints(state, selectedRange)
                    SimpleBarChart(points = points, accent = colors.accent, subtext = colors.subtext)
                } else {
                    SimplePieChart(byPlatform = state.byPlatformToday, accent = colors.accent, textColor = colors.text)
                }
            }
        }
    }
}

private fun buildBarPoints(state: AppState, range: ChartRange): List<Pair<String, Int>> {
    val all = state.history + DailyRecord(
        dayKey = state.dayKey.ifBlank { StateRepository.todayKey() },
        totalSeconds = state.usedSecondsToday,
        byPlatform = state.byPlatformToday
    )
    return when (range) {
        ChartRange.DAILY -> all.takeLast(7).map { it.dayKey.takeLast(5) to (it.totalSeconds / 60) }
        ChartRange.WEEKLY -> listOf("本週" to (all.takeLast(7).sumOf { it.totalSeconds } / 60))
        ChartRange.MONTHLY -> all.groupBy { it.dayKey.take(7) }
            .entries.toList().takeLast(6)
            .map { (m, list) -> m.takeLast(2) + "月" to (list.sumOf { it.totalSeconds } / 60) }
    }
}

@Composable
private fun SimpleBarChart(points: List<Pair<String, Int>>, accent: Color, subtext: Color) {
    val maxVal = (points.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEach { (label, mins) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${mins}m", fontSize = 11.sp, color = subtext)
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(((mins.toFloat() / maxVal) * 80f).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(accent)
                )
                Spacer(Modifier.height(4.dp))
                Text(label, fontSize = 11.sp, color = subtext)
            }
        }
    }
}

@Composable
private fun SimplePieChart(byPlatform: Map<String, Int>, accent: Color, textColor: Color) {
    val total = byPlatform.values.sum()
    if (total <= 0) {
        Text("今日仲未有平台分佈數據。", color = textColor, fontSize = 13.sp)
        return
    }
    val sliceColors = listOf(
        accent,
        Color(0xFF4A7874),
        Color(0xFF9BBFB9),
        Color(0xFF395D59),
        Color(0xFFB5CEC9)
    )
    val entries = Platform.entries.mapIndexedNotNull { idx, p ->
        val sec = byPlatform[p.id] ?: 0
        if (sec > 0) Triple(p.displayName, sec, sliceColors[idx % sliceColors.size]) else null
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(modifier = Modifier.size(110.dp)) {
            var start = -90f
            entries.forEach { (_, sec, color) ->
                val sweep = (sec.toFloat() / total) * 360f
                drawArc(color = color, startAngle = start, sweepAngle = sweep, useCenter = true, topLeft = Offset.Zero, size = Size(size.width, size.height))
                start += sweep
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            entries.forEach { (name, sec, color) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)))
                    Text("$name：${sec / 60} 分鐘", color = textColor, fontSize = 13.sp)
                }
            }
        }
    }
}
