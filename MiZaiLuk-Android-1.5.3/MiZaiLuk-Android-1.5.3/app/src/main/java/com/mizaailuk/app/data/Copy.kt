package com.mizaailuk.app.data

import java.util.Calendar

object Copy {
    private fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    private fun isNight(hour: Int = currentHour()): Boolean = hour >= 23 || hour < 5

    fun progressTease(state: AppState): String {
        val used = state.usedSecondsToday
        val limit = state.effectiveLimitSeconds.coerceAtLeast(60)
        val ratio = used.toDouble() / limit.toDouble()

        if (state.tone == ToneMode.CALM) {
            return when {
                used <= 0 -> "今日尚未開始計算短片時間。"
                used >= limit -> "今日短片額度已用完。"
                else -> "今日已用 ${used / 60} 分鐘，剩餘 ${state.remainingSeconds / 60} 分鐘。"
            }
        }

        return when {
            used <= 0 -> "條 bar 白過張紙，睇你幾時破功。"
            ratio < 0.30 -> "啱啱熱身咋，未算冇得救。"
            ratio < 0.70 -> "行咗一半喇，隻手指係咪已經自動波？"
            ratio < 0.90 -> "就見底喇，咪扮睇唔到條 bar 縮緊。"
            ratio < 1.0 -> "吊緊鹽水喇，準備好食閉門羹未？"
            used == limit -> "今日份額清晒，收皮lu。"
            else -> {
                val overMin = ((used - limit) / 60).coerceAtLeast(1)
                "超額咗 ${overMin} 分鐘，條 bar 畀你撐到爆廠。"
            }
        }
    }

    fun addSettingsJab(state: AppState, hour: Int = currentHour()): String {
        if (state.tone == ToneMode.CALM) {
            return "今日已加時 ${state.extendCountToday} 次（+${state.bonusMinutesToday} 分鐘）。"
        }
        if (isNight(hour)) {
            return "成 ${hour} 點幾仲加時，聽朝唔使做人㗎？"
        }
        return when {
            state.extendCountToday <= 0 -> "未加過，今日暫時仲算有啲骨氣。"
            state.extendCountToday < 5 -> "今日已經加過 ${state.extendCountToday} 次，隻眼唔乾㗎咩？"
            else -> "加到第 ${state.extendCountToday} 次，不如直接改做無限任睇算啦。"
        }
    }

    fun extendAfterBlock(state: AppState, addedMinutes: Int, hour: Int = currentHour()): String {
        if (state.tone == ToneMode.CALM) {
            return "已增加今日額度 ${addedMinutes} 分鐘。"
        }
        if (isNight(hour)) {
            return "成 ${hour} 點仲要加 ${addedMinutes} 分鐘，對眼聽日實報廢。"
        }
        return when {
            state.extendCountToday <= 1 -> "一夠鐘就走入嚟加時，手腳都幾快。"
            state.extendCountToday < 5 -> "又加多 ${addedMinutes} 分鐘，頭先嗰次當發夢？"
            else -> "第 ${state.extendCountToday} 次喇，費事同你拗，再塞多 ${addedMinutes} 分鐘畀你。"
        }
    }

    fun extendConfirm(state: AppState, addedMinutes: Int): String {
        return if (state.tone == ToneMode.CALM) {
            "已加 ${addedMinutes} 分鐘。"
        } else {
            "加咗 ${addedMinutes} 分鐘，陣間夠鐘唔好又走入嚟。"
        }
    }

    fun wallTitle(state: AppState, isReentry: Boolean): String {
        if (state.tone == ToneMode.CALM) {
            return if (isReentry) "你頭先返咗主站，又再入咗短片頁。" else "今日短片時間已用完。"
        }
        if (!isReentry) {
            return "夠鐘喇喂，短片今日收檔。"
        }
        val jabs = listOf(
            "先話返回，轉頭又鑽返入嚟？",
            "返得咁快，又踎返入去碌？",
            "主站都未坐暖，又翻嚟碌短片？"
        )
        val idx = (state.usedSecondsToday + state.extendCountToday) % jabs.size
        return jabs[idx]
    }
}
