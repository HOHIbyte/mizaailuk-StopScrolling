package com.mizaailuk.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StateRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("duanpian_gate_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    companion object {
        @Volatile
        private var instance: StateRepository? = null

        fun get(context: Context): StateRepository {
            return instance ?: synchronized(this) {
                instance ?: StateRepository(context).also { instance = it }
            }
        }

        fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun loadState(): AppState {
        val raw = prefs.getString("state_json", null)
        val today = todayKey()
        if (raw.isNullOrBlank()) {
            return AppState(dayKey = today)
        }
        return try {
            val obj = JSONObject(raw)
            val storedDay = obj.optString("dayKey", today)
            val historyList = parseHistory(obj.optJSONArray("history"))
            val byPlatform = parseMap(obj.optJSONObject("byPlatformToday"))
            val enabled = parseSet(obj.optJSONArray("enabledPlatforms"))
                .ifEmpty { Platform.entries.map { it.id }.toSet() }

            var loaded = AppState(
                dailyLimitMinutes = obj.optInt("dailyLimitMinutes", 15).coerceIn(1, 720),
                usedSecondsToday = obj.optInt("usedSecondsToday", 0).coerceAtLeast(0),
                bonusMinutesToday = obj.optInt("bonusMinutesToday", 0).coerceAtLeast(0),
                extendCountToday = obj.optInt("extendCountToday", 0).coerceAtLeast(0),
                byPlatformToday = byPlatform,
                dayKey = storedDay,
                showHud = obj.optBoolean("showHud", true),
                blockIntensity = BlockIntensity.entries.firstOrNull { it.key == obj.optString("blockIntensity") }
                    ?: BlockIntensity.LIGHT,
                tone = ToneMode.entries.firstOrNull { it.key == obj.optString("tone") } ?: ToneMode.TEASE,
                theme = ThemePref.entries.firstOrNull { it.key == obj.optString("theme") } ?: ThemePref.DARK,
                chartKind = ChartKind.entries.firstOrNull { it.key == obj.optString("chartKind") } ?: ChartKind.BAR,
                warnBeforeBlock = obj.optBoolean("warnBeforeBlock", true),
                enabledPlatforms = enabled,
                reentryArmedDayKey = obj.optString("reentryArmedDayKey", ""),
                history = historyList
            )
            if (storedDay != today) {
                loaded = rolloverDay(loaded, today)
                saveState(loaded)
            }
            loaded
        } catch (_: Exception) {
            AppState(dayKey = today)
        }
    }

    private fun rolloverDay(old: AppState, newDay: String): AppState {
        val updatedHistory = old.history.toMutableList()
        if (old.dayKey.isNotBlank() && old.usedSecondsToday > 0) {
            updatedHistory.removeAll { it.dayKey == old.dayKey }
            updatedHistory.add(
                DailyRecord(
                    dayKey = old.dayKey,
                    totalSeconds = old.usedSecondsToday,
                    byPlatform = old.byPlatformToday,
                    extendCount = old.extendCountToday,
                    bonusMinutes = old.bonusMinutesToday
                )
            )
        }
        return old.copy(
            dayKey = newDay,
            usedSecondsToday = 0,
            bonusMinutesToday = 0,
            extendCountToday = 0,
            byPlatformToday = emptyMap(),
            reentryArmedDayKey = "",
            history = updatedHistory.takeLast(200)
        )
    }

    private fun saveState(s: AppState) {
        val obj = JSONObject().apply {
            put("dailyLimitMinutes", s.dailyLimitMinutes)
            put("usedSecondsToday", s.usedSecondsToday)
            put("bonusMinutesToday", s.bonusMinutesToday)
            put("extendCountToday", s.extendCountToday)
            put("byPlatformToday", JSONObject(s.byPlatformToday))
            put("dayKey", s.dayKey)
            put("showHud", s.showHud)
            put("blockIntensity", s.blockIntensity.key)
            put("tone", s.tone.key)
            put("theme", s.theme.key)
            put("chartKind", s.chartKind.key)
            put("warnBeforeBlock", s.warnBeforeBlock)
            put("enabledPlatforms", JSONArray(s.enabledPlatforms.toList()))
            put("reentryArmedDayKey", s.reentryArmedDayKey)
            val histArr = JSONArray()
            s.history.forEach { r ->
                histArr.put(JSONObject().apply {
                    put("dayKey", r.dayKey)
                    put("totalSeconds", r.totalSeconds)
                    put("byPlatform", JSONObject(r.byPlatform))
                    put("extendCount", r.extendCount)
                    put("bonusMinutes", r.bonusMinutes)
                })
            }
            put("history", histArr)
        }
        prefs.edit().putString("state_json", obj.toString()).apply()
        _state.value = s
    }

    private fun update(transform: (AppState) -> AppState) {
        val today = todayKey()
        val current = if (_state.value.dayKey != today) rolloverDay(_state.value, today) else _state.value
        val next = transform(current)
        saveState(next)
    }

    fun tickSecond(platform: Platform, deltaSeconds: Int = 1) {
        val clamped = deltaSeconds.coerceIn(1, 2)
        update { s ->
            val map = s.byPlatformToday.toMutableMap()
            map[platform.id] = (map[platform.id] ?: 0) + clamped
            s.copy(
                usedSecondsToday = s.usedSecondsToday + clamped,
                byPlatformToday = map
            )
        }
    }

    fun setDailyLimit(minutes: Int) = update {
        val next = it.copy(dailyLimitMinutes = minutes.coerceIn(1, 720))
        if (!next.isExhausted) next.copy(reentryArmedDayKey = "") else next
    }

    fun addBonusMinutes(minutes: Int): Pair<AppState, Boolean> {
        val wasExhausted = _state.value.isExhausted
        val add = minutes.coerceIn(1, 720)
        update { s ->
            val next = s.copy(
                bonusMinutesToday = s.bonusMinutesToday + add,
                extendCountToday = s.extendCountToday + 1
            )
            if (!next.isExhausted) next.copy(reentryArmedDayKey = "") else next
        }
        return _state.value to wasExhausted
    }

    fun setShowHud(show: Boolean) = update { it.copy(showHud = show) }
    fun setBlockIntensity(intensity: BlockIntensity) = update { it.copy(blockIntensity = intensity) }
    fun setTone(tone: ToneMode) = update { it.copy(tone = tone) }
    fun setTheme(theme: ThemePref) = update { it.copy(theme = theme) }
    fun setWarnBeforeBlock(warn: Boolean) = update { it.copy(warnBeforeBlock = warn) }
    fun setChartKind(kind: ChartKind) = update { it.copy(chartKind = kind) }

    fun togglePlatform(platformId: String, enabled: Boolean) = update { s ->
        val next = s.enabledPlatforms.toMutableSet()
        if (enabled) next.add(platformId) else next.remove(platformId)
        s.copy(enabledPlatforms = next)
    }

    fun armReentry() = update { it.copy(reentryArmedDayKey = it.dayKey) }

    fun restoreDefaults() = update { s ->
        // 還原預設設定不會清今日用量同歷史（1.5.3 規格）
        s.copy(
            dailyLimitMinutes = 15,
            showHud = true,
            blockIntensity = BlockIntensity.LIGHT,
            tone = ToneMode.TEASE,
            warnBeforeBlock = true,
            enabledPlatforms = Platform.entries.map { it.id }.toSet()
        )
    }

    private fun parseMap(obj: JSONObject?): Map<String, Int> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optInt(k, 0)
        }
        return out
    }

    private fun parseSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val out = mutableSetOf<String>()
        for (i in 0 until arr.length()) out.add(arr.optString(i))
        return out
    }

    private fun parseHistory(arr: JSONArray?): List<DailyRecord> {
        if (arr == null) return emptyList()
        val out = mutableListOf<DailyRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                DailyRecord(
                    dayKey = o.optString("dayKey"),
                    totalSeconds = o.optInt("totalSeconds", 0),
                    byPlatform = parseMap(o.optJSONObject("byPlatform")),
                    extendCount = o.optInt("extendCount", 0),
                    bonusMinutes = o.optInt("bonusMinutes", 0)
                )
            )
        }
        return out
    }
}
