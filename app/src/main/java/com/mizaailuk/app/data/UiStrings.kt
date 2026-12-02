package com.mizaailuk.app.data

object UiStrings {
    fun isEn(lang: AppLang): Boolean = lang == AppLang.EN

    fun usedVsQuota(lang: AppLang, usedMin: Int, quotaMin: Int): String =
        if (lang == AppLang.EN) "Used $usedMin min / Quota $quotaMin min"
        else "已用 $usedMin 分鐘 / 今日額度 $quotaMin 分鐘"

    fun remainingMin(lang: AppLang, remMin: Int): String =
        if (lang == AppLang.EN) "$remMin min remaining" else "剩餘 $remMin 分鐘"

    fun formatClock(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, sec) else String.format("%d:%02d", m, sec)
    }

    fun formatMinutesHm(totalMinutes: Int, lang: AppLang): String {
        val m = totalMinutes.coerceAtLeast(0)
        val h = m / 60
        val rem = m % 60
        return if (lang == AppLang.EN) {
            if (h > 0) "${h}h ${rem}m" else "${rem}m"
        } else {
            if (h > 0) "${h} 小時 ${rem} 分" else "$rem 分鐘"
        }
    }
}
