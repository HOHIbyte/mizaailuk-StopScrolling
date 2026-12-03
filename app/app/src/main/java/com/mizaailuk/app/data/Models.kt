package com.mizaailuk.app.data

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class AppLang(val code: String) {
    ZH_HK("zh-HK"),
    ZH_TW("zh-TW"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLang = when (code) {
            "zh-TW" -> ZH_TW
            "en" -> EN
            else -> ZH_HK
        }
    }
}

enum class TonePack(val id: String) {
    TEASE("tease"),
    CALM("calm"),
    MOM("mom"),
    BOSS("boss");

    companion object {
        fun fromId(id: String?): TonePack = entries.firstOrNull { it.id == id } ?: TEASE
    }
}

enum class BlockIntensity(val id: String) {
    SOFT("soft"),
    LIGHT("light"),
    STRONG("strong");

    companion object {
        fun fromId(id: String?): BlockIntensity = entries.firstOrNull { it.id == id } ?: LIGHT
    }
}

enum class PlatformTarget(val id: String, val labelHk: String, val labelEn: String) {
    YT_SHORTS("yt_shorts", "YouTube Shorts", "YouTube Shorts"),
    IG_REELS("ig_reels", "Instagram Reels", "Instagram Reels"),
    TIKTOK("tiktok", "TikTok 短片", "TikTok"),
    XHS("xhs", "小紅書", "RedNote"),
    DOUYIN("douyin", "抖音", "Douyin");

    fun displayLabel(lang: AppLang): String = if (lang == AppLang.EN) labelEn else labelHk
}

data class DailyHistoryEntry(
    val dayKey: String,
    val usedSeconds: Int,
    val limitSeconds: Int,
    val bonusSeconds: Int,
    val extendCount: Int,
    val breakByHour: Map<String, Int> = emptyMap()
)

data class MiZaiLukState(
    val dayKey: String = todayDayKey(),
    val deviceId: String = "android-phone",
    val weekdayLimitSeconds: Int = 15 * 60,
    val weekendLimitEnabled: Boolean = false,
    val weekendLimitSeconds: Int = 30 * 60,
    val quotaLockUntilMs: Long = 0L,
    val quotaLockBundled: Boolean = true,
    val curfewEnabled: Boolean = false,
    val curfewStartMinutes: Int = 23 * 60 + 30,
    val curfewEndMinutes: Int = 7 * 60,
    val extendFrictionEnabled: Boolean = false,
    val customWallMessage: String = "",
    val usedSeconds: Int = 0,
    val bonusSeconds: Int = 0,
    val extendCount: Int = 0,
    val usedByTarget: Map<String, Int> = emptyMap(),
    val breakByHour: Map<String, Int> = emptyMap(),
    val enabledTargets: Set<String> = PlatformTarget.entries.map { it.id }.toSet(),
    val customPackages: List<String> = emptyList(),
    val tone: TonePack = TonePack.TEASE,
    val lang: AppLang = AppLang.ZH_HK,
    val intensity: BlockIntensity = BlockIntensity.LIGHT,
    val darkTheme: Boolean? = null,
    val showHud: Boolean = true,
    val hudX: Int = 24,
    val hudY: Int = 96,
    val history: List<DailyHistoryEntry> = emptyList(),
    val lastSyncAtMs: Long = 0L
) {
    fun isWeekendToday(): Boolean {
        val dow = LocalDate.now().dayOfWeek.value // 6=Sat, 7=Sun
        return dow == 6 || dow == 7
    }

    fun activeBaseLimitSeconds(): Int =
        if (weekendLimitEnabled && isWeekendToday()) weekendLimitSeconds else weekdayLimitSeconds

    fun allowanceSeconds(): Int = activeBaseLimitSeconds() + bonusSeconds

    fun remainingSeconds(): Int = (allowanceSeconds() - usedSeconds).coerceAtLeast(0)

    fun isQuotaLocked(nowMs: Long = System.currentTimeMillis()): Boolean =
        quotaLockUntilMs > nowMs

    fun isCurfewActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!curfewEnabled) return false
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
        val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val s = curfewStartMinutes
        val e = curfewEndMinutes
        if (s == e) return false
        return if (s > e) nowMin >= s || nowMin < e else nowMin >= s && nowMin < e
    }

    fun isBlocking(nowMs: Long = System.currentTimeMillis()): Boolean =
        remainingSeconds() <= 0 || isCurfewActive(nowMs)

    fun remainingBonusCapSeconds(): Int = (30 * 60 - bonusSeconds).coerceAtLeast(0)
}

fun todayDayKey(zoneId: ZoneId = ZoneId.systemDefault()): String =
    LocalDate.now(zoneId).format(DateTimeFormatter.ISO_LOCAL_DATE)
