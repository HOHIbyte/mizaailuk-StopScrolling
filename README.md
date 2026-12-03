[README.md](https://github.com/user-attachments/files/35830862/README.md)
# 咪再碌 StopScrolling (v1.6.1)

由 **HOHI** 整 · 冇廣告、唔使登入、資料留返喺自己部機。

專治「本來只想睇一條，結果碌咗兩個鐘」——精準只擋短片（YouTube Shorts、Instagram Reels、TikTok、小紅書、抖音、Facebook Reels），**睇長片、覆私訊、碌普通動態完全唔會干擾**。

---

## 核心功能（Android + Windows / Chrome 雙平台對齊）

- **精準短片偵測（長片與換片防誤彈）：** 睇 YouTube 長片（`/watch`）或普通帖子唔會亂計時；同一段短片上下滑動唔會每次轉片重複彈遮罩，亦唔會狂閃。
- **每日額度上限與分開設定：** 平日上限 1–120 分鐘、週末分開額度 1–180 分鐘，凌晨 00:00 自動重設。
- **加今日額度上限（最多 30 分鐘）：** 每日累計最多只可加 30 分鐘，只保留「加五分鐘」同「加十分鐘」掣，加滿自動封頂。
- **🔒 時限額度鎖 + 認輸解鎖：** 上鎖期間只准改低上限（愈改愈嚴），並可連坐鎖實深夜門禁同加時阻力；想提早解鎖就要親手打齊認輸句（`我認輸，我今日真係忍唔住要碌短片`）先算數。
- **可拖曳浮動 HUD：** 剩餘時間膠囊可以直接喺螢幕拖移，放開自動記低位置，唔會遮住字幕或按讚掣。
- **IG 戰績卡匯出（1080×1920）：** 顯示今日用量、各平台分鐘分佈、加時次數、累計守規日數同 `by HOHI` 水印，一鍵存去相簿。
- **跨裝置夾額度（JSON / Google Drive）：** 支援匯出／合併今日額度 JSON，手機同電腦可以夾埋計。

---

## 安裝教學

### 1. Android 版（APK 安裝與權限設定）

1. 前往本 Repo 右側 **Releases**（或最新 **Actions** Artifact）下載 `MiZaiLuk-Android-v1.6.1.apk`。
2. 安裝時如彈出 **Google Play Protect「為保護裝置，系統已封鎖應用程式」**（因為側載 APK 且需使用無障礙服務偵測短片）：
   - 打開手機 **「設定」→「安全性與隱私權」→「Google Play Protect」→ 右上角齒輪**，將 **「掃描已安裝的應用程式」** 暫時關閉（或放行「咪再碌 StopScrolling」），完成安裝與權限開啟後可再重新開啟掃描。
3. 打開 **「咪再碌 StopScrolling」**，按主頁提示開啟：
   - **無障礙服務（AccessibilityService）**
   - **顯示在其他應用程式上層（懸浮窗權限）**
4. 可按主頁 **「模擬剩 10 秒」** 測試倒數膠囊同全螢幕封鎖牆效果。

### 2. Windows / Chrome（及 Edge）擴充版

1. 下載本 Repo 的 `chrome-extension` 資料夾（或直接下載完整原始碼 ZIP 並解壓）。
2. 打開 Chrome 或 Edge，在網址列輸入 `chrome://extensions/`（Edge 輸入 `edge://extensions/`）。
3. 開啟右上角 **「開發人員模式（Developer mode）」**。
4. 按 **「載入未封裝項目（Load unpacked）」**，選擇解壓出來的 **`chrome-extension`** 資料夾即可啟用。

---

## GitHub Actions 自動編譯與固定 Keystore 簽名（開發者備忘）

本專案已內建 `.github/workflows/build-apk.yml`：
- 每次推送到 `main`／`master` 或建立 `v*` Tag（例如 `git tag v1.6.1 && git push origin v1.6.1`），會自動編譯並改名為 `MiZaiLuk-Android-v1.6.1.apk`，Tag 推送時會自動掛上 GitHub Releases。
- 如已在 Repo **Settings → Secrets and variables → Actions** 設定 `ANDROID_KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`，Workflow 會自動使用固定 Keystore 簽名，日後更新可直接覆蓋安裝。

---

## 請 HOHI 飲杯嘢

如果呢個小工具幫到你少碌陣、瞓多陣，隨緣請飲杯凍檸茶或者咖啡，無壓力：

- **Buy Me a Coffee（信用卡 / Apple Pay）：** https://buymeacoffee.com/hohi0531
- **一按即 PayMe！：** https://payme.hsbc/ce280f07d5814303a86bedb08f9f37d6
- **FPS 轉數快識別碼（FPS ID）：** `165841024`
