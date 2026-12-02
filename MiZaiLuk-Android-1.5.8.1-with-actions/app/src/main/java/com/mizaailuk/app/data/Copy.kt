package com.mizaailuk.app.data

object CopyEngine {
    fun wallTitle(state: MiZaiLukState): String {
        val custom = state.customWallMessage.trim()
        if (custom.isNotEmpty()) return custom
        if (state.isCurfewActive()) return curfewTitle(state.lang, state.tone)
        return when (state.lang) {
            AppLang.EN -> when (state.tone) {
                TonePack.CALM -> "Today's short-video quota is used up."
                TonePack.MOM -> "Time's up! Put the phone down right now!"
                TonePack.BOSS -> "Daily slacking budget hit zero. Back to work."
                TonePack.TEASE -> "Time's up. Doomscrolling is closed for today."
            }
            AppLang.ZH_TW -> when (state.tone) {
                TonePack.CALM -> "今天的短影片時間已用完"
                TonePack.MOM -> "時間到了！不准再滑了！"
                TonePack.BOSS -> "今日摸魚額度歸零，回去做正事。"
                TonePack.TEASE -> "時間到了啦，短影片今天收攤。"
            }
            AppLang.ZH_HK -> when (state.tone) {
                TonePack.CALM -> "今日的短片時間用完了"
                TonePack.MOM -> "夠鐘喇！唔准再碌！"
                TonePack.BOSS -> "今日額度清零，返去做正經嘢。"
                TonePack.TEASE -> "夠鐘喇喂，短片今日收檔。"
            }
        }
    }

    private fun curfewTitle(lang: AppLang, tone: TonePack): String = when (lang) {
        AppLang.EN -> when (tone) {
            TonePack.CALM -> "Late-night curfew active. Short videos are locked."
            TonePack.MOM -> "Do you know what hour it is?! Go to sleep!"
            TonePack.BOSS -> "Curfew active. Protect tomorrow's focus."
            TonePack.TEASE -> "Curfew's up. Put the phone down and sleep."
        }
        AppLang.ZH_TW -> when (tone) {
            TonePack.CALM -> "深夜門禁時段，暫停使用。"
            TonePack.MOM -> "半夜三更還在滑？馬上關掉去睡覺！"
            TonePack.BOSS -> "深夜門禁中，明天見。"
            TonePack.TEASE -> "深夜門禁鎖起來了啦，還不睡覺？"
        }
        AppLang.ZH_HK -> when (tone) {
            TonePack.CALM -> "深夜門禁時段，暫停使用。"
            TonePack.MOM -> "半夜三更仲碌？即刻熄機瞓覺！"
            TonePack.BOSS -> "深夜門禁中，聽朝見。"
            TonePack.TEASE -> "深夜門禁落咗閘喇，仲唔去瞓？"
        }
    }

    fun progressTease(state: MiZaiLukState): String {
        if (state.isCurfewActive()) return curfewTitle(state.lang, state.tone)
        val allow = state.allowanceSeconds().coerceAtLeast(1)
        val ratio = state.usedSeconds.toFloat() / allow.toFloat()
        val overMin = ((state.usedSeconds - allow).coerceAtLeast(0) + 30) / 60
        return when (state.lang) {
            AppLang.EN -> when {
                state.usedSeconds >= allow && overMin > 0 -> "Over quota by $overMin min."
                state.usedSeconds >= allow -> "Daily quota used up."
                ratio >= 0.7f -> "Almost out of short-video budget."
                ratio >= 0.3f -> "Halfway through today's quota."
                else -> "Plenty of budget left today."
            }
            AppLang.ZH_TW -> when {
                state.usedSeconds >= allow && overMin > 0 -> "已超時 $overMin 分鐘，收手啦！"
                state.usedSeconds >= allow -> "今日額度用完囉。"
                ratio >= 0.7f -> "快見底了，別假裝沒看到進度條。"
                ratio >= 0.3f -> "用掉一半了，手指開始自動滑了嗎？"
                else -> "剛開始而已，保持克制。"
            }
            AppLang.ZH_HK -> when {
                state.usedSeconds >= allow && overMin > 0 -> "超額咗 $overMin 分鐘，收皮lu！"
                state.usedSeconds >= allow -> "今日份額清晒。"
                ratio >= 0.7f -> "就見底喇，咪扮睇唔到條 bar 縮緊。"
                ratio >= 0.3f -> "行咗一半喇，隻手指係咪已經自動波？"
                else -> "啱啱熱身咋，睇你幾時破功。"
            }
        }
    }
}
