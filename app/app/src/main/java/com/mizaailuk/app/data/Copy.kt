package com.mizaailuk.app.data

object CopyEngine {
    const val SURRENDER_PHRASE_HK = "我認輸，我今日真係忍唔住要碌短片"
    const val SURRENDER_PHRASE_TW = "我認輸，我今天真的忍不住要滑短影片"
    const val SURRENDER_PHRASE_EN = "I surrender, I cannot stop scrolling today"

    fun surrenderPhrase(lang: AppLang): String = when (lang) {
        AppLang.EN -> SURRENDER_PHRASE_EN
        AppLang.ZH_TW -> SURRENDER_PHRASE_TW
        AppLang.ZH_HK -> SURRENDER_PHRASE_HK
    }

    fun authorLine(lang: AppLang): String = when (lang) {
        AppLang.EN -> "Built by HOHI · No ads, no login, stays local"
        AppLang.ZH_TW -> "由 HOHI 整 · 免登入、無廣告、資料留本地"
        AppLang.ZH_HK -> "由 HOHI 整 · 冇廣告、唔使登入、嘢留返喺部機"
    }

    fun wallTitle(state: MiZaiLukState): String {
        val custom = state.customWallMessage.trim()
        if (custom.isNotEmpty()) return custom
        if (state.isCurfewActive()) return curfewTitle(state.lang, state.tone)
        return when (state.lang) {
            AppLang.EN -> when (state.tone) {
                TonePack.CALM -> "Today's short-video quota is used up."
                TonePack.MOM -> "Time's up! Put the phone down right now."
                TonePack.BOSS -> "Daily slacking budget hit zero. Back to work."
                TonePack.TEASE -> "Time's up. Doomscrolling is closed for today."
            }
            AppLang.ZH_TW -> when (state.tone) {
                TonePack.CALM -> "今天的短影片時間已用完"
                TonePack.MOM -> "時間到了！不准再滑了！"
                TonePack.BOSS -> "今日摸魚額度歸零，回去做正事。"
                TonePack.TEASE -> "夠鐘了啦，今天短影片收攤。"
            }
            AppLang.ZH_HK -> when (state.tone) {
                TonePack.CALM -> "今日短片額度用完。"
                TonePack.MOM -> "夠鐘喇！唔准再碌落去！"
                TonePack.BOSS -> "今日額度清零，返去做正經嘢。"
                TonePack.TEASE -> "夠鐘喇喂，今日短片收檔。"
            }
        }
    }

    fun wallSubtitle(state: MiZaiLukState): String = when (state.lang) {
        AppLang.EN -> "This page can still be viewed, but short videos are blocked. Go to Settings and add time to unlock."
        AppLang.ZH_TW -> "這一頁仍可看，但就是不給看短影片，進設定加時認輸就會還給你。"
        AppLang.ZH_HK -> "呢一頁仍可睇，但就係唔畀睇短片，入設定加時認輸就會畀返你睇。"
    }

    private fun curfewTitle(lang: AppLang, tone: TonePack): String = when (lang) {
        AppLang.EN -> when (tone) {
            TonePack.CALM -> "Late-night curfew active. Short videos are locked."
            TonePack.MOM -> "Do you know what hour it is?! Go to sleep."
            TonePack.BOSS -> "Curfew active. Protect tomorrow's focus."
            TonePack.TEASE -> "Curfew's up. Put the phone down and sleep."
        }
        AppLang.ZH_TW -> when (tone) {
            TonePack.CALM -> "深夜門禁時段，暫停使用。"
            TonePack.MOM -> "半夜三更還在滑？快關掉去睡覺！"
            TonePack.BOSS -> "深夜門禁中，明天見。"
            TonePack.TEASE -> "深夜門禁鎖起來了啦，還不去睡？"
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
                state.usedSeconds >= allow && overMin > 0 -> "Over quota by $overMin min. Time to stop."
                state.usedSeconds >= allow -> "Daily quota used up."
                ratio >= 0.7f -> "Almost out of budget — don't pretend the bar isn't shrinking."
                ratio >= 0.3f -> "Halfway through. Is your thumb on autopilot yet?"
                else -> "Just getting started. Let's see how long you last."
            }
            AppLang.ZH_TW -> when {
                state.usedSeconds >= allow && overMin > 0 -> "超時 $overMin 分鐘了，收手吧！"
                state.usedSeconds >= allow -> "今日額度用完囉。"
                ratio >= 0.7f -> "快見底了，別假裝沒看到進度條縮緊。"
                ratio >= 0.3f -> "用掉一半了，手指是不是已經自動滑了？"
                else -> "剛起筷而已，看你能撐多久。"
            }
            AppLang.ZH_HK -> when {
                state.usedSeconds >= allow && overMin > 0 -> "超額咗 $overMin 分鐘，收皮 lu。"
                state.usedSeconds >= allow -> "今日份額清晒。"
                ratio >= 0.7f -> "就見底喇，咪扮睇唔到條 bar 縮緊。"
                ratio >= 0.3f -> "行咗一半喇，隻手指係咪已經自動波？"
                else -> "啱啱起筷啫，睇你撐到幾耐。"
            }
        }
    }
}
