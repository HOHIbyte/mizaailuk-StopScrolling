package com.mizaailuk.app.data

enum class Platform(val id: String, val displayName: String, val returnLabel: String) {
    YOUTUBE("youtube", "YouTube Shorts", "返回 YouTube"),
    INSTAGRAM("instagram", "Instagram Reels", "返回 Instagram"),
    TIKTOK("tiktok", "TikTok", "離開 TikTok"),
    XHS("xhs", "小紅書", "返回 小紅書"),
    DOUYIN("douyin", "抖音", "離開 抖音")
}

enum class ToneMode(val key: String) {
    TEASE("tease"),
    CALM("calm")
}

enum class BlockIntensity(val key: String, val title: String, val desc: String) {
    SOFT("soft", "柔和提醒", "提示框唔會鎖死，撳外面可暫時收起，無冷卻。"),
    LIGHT("light", "輕度強制（預設推薦）", "全畫面遮罩，返回掣有 3 秒冷卻，再鑽入短片會重鎖。"),
    STRONG("strong", "較強強制", "首次 5 秒冷卻，當日每加時一次 +3 秒（上限 30 秒）。")
}

enum class ThemePref(val key: String) {
    LIGHT("light"),
    DARK("dark")
}

enum class ChartKind(val key: String) {
    BAR("bar"),
    PIE("pie")
}

enum class ChartRange(val label: String) {
    DAILY("每日"),
    WEEKLY("每星期"),
    MONTHLY("每個月")
}

data class DailyRecord(
    val dayKey: String,
    val totalSeconds: Int = 0,
    val byPlatform: Map<String, Int> = emptyMap(),
    val extendCount: Int = 0,
    val bonusMinutes: Int = 0
)

data class AppState(
    val dailyLimitMinutes: Int = 15,
    val usedSecondsToday: Int = 0,
    val bonusMinutesToday: Int = 0,
    val extendCountToday: Int = 0,
    val byPlatformToday: Map<String, Int> = emptyMap(),
    val dayKey: String = "",
    val showHud: Boolean = true,
    val blockIntensity: BlockIntensity = BlockIntensity.LIGHT,
    val tone: ToneMode = ToneMode.TEASE,
    val theme: ThemePref = ThemePref.DARK,
    val chartKind: ChartKind = ChartKind.BAR,
    val warnBeforeBlock: Boolean = true,
    val enabledPlatforms: Set<String> = Platform.entries.map { it.id }.toSet(),
    val reentryArmedDayKey: String = "",
    val history: List<DailyRecord> = emptyList()
) {
    val effectiveLimitSeconds: Int
        get() = (dailyLimitMinutes + bonusMinutesToday) * 60

    val remainingSeconds: Int
        get() = (effectiveLimitSeconds - usedSecondsToday).coerceAtLeast(0)

    val isExhausted: Boolean
        get() = usedSecondsToday >= effectiveLimitSeconds

    val cooldownSeconds: Int
        get() = when (blockIntensity) {
            BlockIntensity.SOFT -> 0
            BlockIntensity.LIGHT -> 3
            BlockIntensity.STRONG -> (5 + extendCountToday * 3).coerceAtMost(30)
        }
}
