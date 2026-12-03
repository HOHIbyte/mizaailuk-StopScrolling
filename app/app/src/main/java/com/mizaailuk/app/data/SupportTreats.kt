package com.mizaailuk.app.data

data class SupportTreat(
    val id: String,
    val emoji: String,
    val shortLabel: String,
    val title: String,
    val note: String,
    val customIcon: String? = null
)

object SupportTreats {
    private val hkTreats = listOf(
        SupportTreat("milk_tea", "🧋", "請 HOHI 飲凍檸茶", "請 HOHI 飲杯凍檸茶", "少碌陣短片，留返啲時間飲杯凍檸茶抖下先。"),
        SupportTreat("hk_milktea", "🧋", "請 HOHI 飲港式凍奶茶", "請 HOHI 飲杯港式凍奶茶", "茶底夠濃、冰夠涼，幫你頂住唔好亂碌。", customIcon = "hk-milktea"),
        SupportTreat("egg_tart", "🥧", "請 HOHI 食個蛋撻", "請 HOHI 食個酥皮蛋撻", "出爐蛋撻熱辣辣，好過喺度刷到半夜。", customIcon = null),
        SupportTreat("siu_mai", "🥟", "請 HOHI 食兩粒燒賣", "請 HOHI 食兩粒燒賣", "加啲豉油辣油，食飽先至做正經嘢。")
    )

    private val twTreats = listOf(
        SupportTreat("bubble_tea", "🧋", "請 HOHI 喝杯飲料", "請 HOHI 喝杯微糖飲料", "少滑一會短影片，留點時間休息一下。"),
        SupportTreat("coffee", "☕", "請 HOHI 喝杯咖啡", "請 HOHI 喝杯咖啡", "省下來的專注力，拿去做想做的事。")
    )

    private val enTreats = listOf(
        SupportTreat("iced_tea", "🧋", "Buy HOHI a drink", "Buy HOHI an iced drink", "Less doomscrolling, more actual rest."),
        SupportTreat("coffee", "☕", "Buy HOHI a coffee", "Buy HOHI a coffee", "Zero ads, no login — just a quick tip jar.")
    )

    fun pickRandom(lang: AppLang, excludeIndex: Int): Pair<Int, SupportTreat> {
        val list = when (lang) {
            AppLang.EN -> enTreats
            AppLang.ZH_TW -> twTreats
            AppLang.ZH_HK -> hkTreats
        }
        val candidates = list.indices.filter { it != excludeIndex }
        val idx = if (candidates.isNotEmpty()) candidates.random() else 0
        return idx to list[idx]
    }
}
