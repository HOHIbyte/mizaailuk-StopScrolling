# 咪再碌 Android 版（v1.5.3）

將電腦擴充功能「咪再碌 1.5.3」核心原則與介面完整移植到 Android（Kotlin + Jetpack Compose + AccessibilityService）。

## 已實作規格（對齊 1.5.3）
- **五大來源共用每日額度：** YouTube Shorts、Instagram Reels、TikTok、小紅書、抖音。
- **刻意不擋：** YouTube 長片、Instagram 私訊（靠無障礙節點 ID 區分）。
- **收窄加時入口：** 只有「設定」頁可以加時，需要再確認一次；冇延後掣、冇暫停掣、冇「重設今日紀錄」掣。
- **原裝搶口文案：** 完整保留 1.5.3 主選廣東話搶口文案（含 7 檔進度條、設定加時次數／夜晚 23:00–05:00、用完後加時彈窗、三句再入諷刺輪換），支援切換「平淡」語氣。
- **極簡 HUD 與封鎖牆：** 右上角細 HUD（剩餘時間＋4dp 進度條，可喺設定開關）；時間用完牆只留一句搶口標題＋一粒返回掣，支援柔和／輕度強制（3s 冷卻）／較強強制（5s 起每次加時 +3s，上限 30s）。
- **淺／深手動配色：** `#F7F6F2` / `#18191A` 背景、`#5C8D89` / `#7FA9A5` 強調色。

## 點樣喺 Windows 編譯成 APK 安裝落手機
1. 安裝 **Android Studio**（建議 Ladybug 或更新版本）。
2. 解壓呢個 ZIP，喺 Android Studio 揀 **Open** 打開 `MiZaiLuk-Android-1.5.3` 資料夾，等 Gradle 自動同步依賴。
3. 駁 USB 線去 Android 手機（開「開發人員選項 → USB 偵錯」），直接撳右上角綠色 **Run (▶)**；或者喺上方選單揀 **Build → Build Bundle(s) / APK(s) → Build APK(s)** 生成 `.apk` 傳落手機裝。
4. 打開 App，跟主畫面提示開返兩個權限：
   - **無障礙服務（Accessibility）：** 搵「咪再碌」並開啟。
   - **顯示於其他應用程式上層（Overlay）：** 允許「咪再碌」畫右上角細 HUD 同封鎖牆。
