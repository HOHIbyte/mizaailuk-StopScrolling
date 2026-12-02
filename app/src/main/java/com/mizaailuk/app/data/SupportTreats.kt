package com.mizaailuk.app.data

import kotlin.random.Random

/**
 * 目前所有連結預設指向 404，防止用家唔小心過錯數；日後換成你自己嘅連結／FPS ID 即可即時收款。
 */
object DonateConfig {
    const val BUY_ME_A_COFFEE_URL = "https://example.com/404"
    const val KOFI_URL = "https://example.com/404"
    const val PAYME_URL = "https://example.com/404"
    const val FPS_ID = "404（暫未開放收款）"

    fun isPlaceholderFps(): Boolean = FPS_ID.trim().startsWith("404")
}

data class SupportTreat(
    val emoji: String,
    val shortLabel: String,
    val title: String,
    val note: String,
    val customIcon: String? = null
)

object SupportTreats {
    private val hkTreats = listOf(
        SupportTreat("🧊", "請飲凍奶茶", "請開發者飲杯茶記凍奶茶", "正宗茶記高杯走珍珠！正常冰少甜最醒神！", customIcon = "hk-milktea"),
        SupportTreat("🍋", "請飲凍檸茶", "請開發者飲杯凍檸茶（少甜）", "篤爆啲檸檬，順便幫你篤爆短片癮。"),
        SupportTreat("🍵", "請飲碗廿四味", "請開發者飲碗超苦廿四味", "清熱下火，等佢寫 Code 寫少啲 Bug。"),
        SupportTreat("🍢", "請食魚蛋燒賣", "請開發者食串咖喱魚蛋燒賣", "加辣油加甜醬，補充寫 App 嘅靈魂。"),
        SupportTreat("🥤", "請飲鹹檸七", "請開發者飲杯鹹檸七", "潤下喉嚨，先夠氣繼續鬧醒你咪再碌。"),
        SupportTreat("🧴", "買支防脫髮洗頭水", "贊助開發者買支防脫髮洗頭水", "日日改 Bug 改到髮際線向後移緊。"),
        SupportTreat("🥬", "請飲杯五青汁", "請開發者飲杯地獄五青汁", "幫佢清腸胃續命，保證唔會棄坑。"),
        SupportTreat("🍜", "請食沙嗲牛麵", "請開發者食個沙嗲牛公仔麵", "加底轉出前一丁，食飽即刻出新功能。"),
        SupportTreat("🧃", "買包維他檸檬茶", "請開發者買包維他檸檬茶", "澀得起，就係呢種戒短片嘅覺悟。"),
        SupportTreat("🫚", "請飲熱檸樂煲薑", "請開發者飲杯熱檸樂煲薑", "驅寒暖胃，半夜三更都幫你守住個閘。"),
        SupportTreat("🥛", "請飲忌廉溝鮮奶", "請開發者飲杯忌廉溝鮮奶", "邪惡童年回憶，飲完即刻有靈感。"),
        SupportTreat("💧", "買支滾水", "請開發者買支滾水（通脹好犀利）", "雖然係滾水，但呢份心意夠晒熱辣辣。")
    )

    private val twTreats = listOf(
        SupportTreat("🧋", "請喝珍奶", "請開發者喝杯全糖珍珠奶茶", "微冰全糖，靠熱量支撐繼續寫程式。"),
        SupportTreat("🥛", "請喝大冰奶", "請開發者喝杯早餐店大冰奶", "順暢通腸，順便把 Bug 一起排乾淨。"),
        SupportTreat("🌿", "請喝青草茶", "請開發者喝杯超退火青草茶", "降火氣，寫出來的程式碼才不會發脾氣。"),
        SupportTreat("🍗", "請吃鹽酥雞", "請開發者吃份鹽酥雞加九層塔", "宵夜救星，吃飽才有體力幫你擋短片。"),
        SupportTreat("☕", "請喝香菜拿鐵", "請開發者喝杯香菜拿鐵（？？）", "挑戰人類味覺極限，提神效果 200%。"),
        SupportTreat("🧴", "買防掉髮洗髮精", "贊助開發者買罐防掉髮洗髮精", "熬夜修 Bug 真的會掉頭髮，救救他。"),
        SupportTreat("🍵", "請喝苦茶", "請開發者喝碗超苦苦茶", "苦口良藥，跟被鎖短片的感覺一樣醒腦。"),
        SupportTreat("🍚", "請吃滷肉飯", "請開發者吃碗滷肉飯加滷蛋", "台灣靈魂美食，吃完馬上更新下一版。"),
        SupportTreat("⚡", "買瓶提神飲料", "請開發者喝瓶熬夜提神飲料", "幫他充個電，守護你的專注力。"),
        SupportTreat("🍋", "請喝四季春", "請開發者喝杯四季春微糖去冰", "清爽解膩，戒短影片也要清清爽爽。")
    )

    private val enTreats = listOf(
        SupportTreat("🧊", "Buy HK Iced Milk Tea", "Buy the dev an HK-style iced milk tea", "Authentic Cha Chaan Teng silk-stocking tea with ice—no boba!", customIcon = "hk-milktea"),
        SupportTreat("🍵", "Buy Bitter Herbal Tea", "Buy the dev a suspiciously bitter 24-herb tea", "Cools down developer rage and reduces bugs."),
        SupportTreat("🧴", "Anti-Hair-Loss Shampoo", "Sponsor an anti-hair-loss shampoo", "Debugging Android accessibility APIs is rough on hairlines."),
        SupportTreat("🍢", "Buy Street Fishballs", "Buy the dev a skewer of curry fishballs", "Spicy street fuel for shipping new updates."),
        SupportTreat("🌿", "Buy Cilantro Latte", "Buy the dev a cursed cilantro latte", "Questionable taste, undeniable wake-up power."),
        SupportTreat("👁️", "Buy 3 AM Eye Drops", "Buy the dev some 3 AM debugging eye drops", "Saving your eyes while sacrificing theirs."),
        SupportTreat("🥤", "Buy Salted Lemon 7-Up", "Buy the dev a salted lemon 7-Up", "Soothing the throat to keep roasting your scroll habit."),
        SupportTreat("🍜", "Buy Instant Noodles", "Buy the dev a midnight pack of instant noodles", "Classic indie developer fine dining."),
        SupportTreat("💧", "Buy Tap Water", "Buy the dev a cup of lukewarm tap water", "Inflation hits hard, every drop still counts!"),
        SupportTreat("☕", "Buy Emergency Espresso", "Buy the dev an emergency double espresso", "Zero ads, zero trackers—just caffeine.")
    )

    fun listFor(lang: AppLang): List<SupportTreat> = when (lang) {
        AppLang.ZH_HK -> hkTreats
        AppLang.ZH_TW -> twTreats
        AppLang.EN -> enTreats
    }

    fun pickRandom(lang: AppLang, excludeIndex: Int = -1): Pair<Int, SupportTreat> {
        val list = listFor(lang)
        var idx = Random.nextInt(list.size)
        if (list.size > 1 && idx == excludeIndex) {
            idx = (idx + 1 + Random.nextInt(list.size - 1)) % list.size
        }
        return idx to list[idx]
    }
}
