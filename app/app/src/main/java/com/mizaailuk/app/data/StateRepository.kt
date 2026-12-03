package com.mizaailuk.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class StateRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("mizaailuk_prefs", Context.MODE_PRIVATE)

    @Volatile
    private var cachedState: MiZaiLukState? = null

    fun load(): MiZaiLukState {
        val existing = cachedState ?: readFromPrefs()
        val reconciled = reconcileDay(existing)
        cachedState = reconciled
        return reconciled
    }

    private fun readFromPrefs(): MiZaiLukState {
        val raw = prefs.getString("state_json", null) ?: return MiZaiLukState()
        return try {
            val obj = JSONObject(raw)
            val targetsArr = obj.optJSONArray("enabledTargets")
            val targets = if (targetsArr != null) {
                (0 until targetsArr.length()).mapNotNull { targetsArr.optString(it, null) }.toSet()
            } else {
                PlatformTarget.entries.map { it.id }.toSet()
            }
            val pkgsArr = obj.optJSONArray("customPackages")
            val pkgs = if (pkgsArr != null) {
                (0 until pkgsArr.length()).mapNotNull { pkgsArr.optString(it, null) }.distinct()
            } else {
                emptyList()
            }
            val byTargetObj = obj.optJSONObject("usedByTarget")
            val byTarget = mutableMapOf<String, Int>()
            if (byTargetObj != null) {
                for (k in byTargetObj.keys()) {
                    byTarget[k] = byTargetObj.optInt(k, 0)
                }
            }
            val hourObj = obj.optJSONObject("breakByHour")
            val byHour = mutableMapOf<String, Int>()
            if (hourObj != null) {
                for (k in hourObj.keys()) {
                    byHour[k] = hourObj.optInt(k, 0)
                }
            }
            val histArr = obj.optJSONArray("history")
            val history = mutableListOf<DailyHistoryEntry>()
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val h = histArr.optJSONObject(i) ?: continue
                    history.add(
                        DailyHistoryEntry(
                            dayKey = h.optString("dayKey", ""),
                            usedSeconds = h.optInt("usedSeconds", 0),
                            limitSeconds = h.optInt("limitSeconds", 900),
                            bonusSeconds = h.optInt("bonusSeconds", 0),
                            extendCount = h.optInt("extendCount", 0)
                        )
                    )
                }
            }
            val darkInt = if (obj.has("darkTheme") && !obj.isNull("darkTheme")) {
                if (obj.optBoolean("darkTheme")) true else false
            } else null

            MiZaiLukState(
                dayKey = obj.optString("dayKey", todayDayKey()),
                deviceId = obj.optString("deviceId", "android-phone"),
                weekdayLimitSeconds = obj.optInt("weekdayLimitSeconds", 15 * 60).coerceIn(60, 120 * 60),
                weekendLimitEnabled = obj.optBoolean("weekendLimitEnabled", false),
                weekendLimitSeconds = obj.optInt("weekendLimitSeconds", 30 * 60).coerceIn(60, 180 * 60),
                quotaLockUntilMs = obj.optLong("quotaLockUntilMs", 0L),
                quotaLockBundled = obj.optBoolean("quotaLockBundled", true),
                curfewEnabled = obj.optBoolean("curfewEnabled", false),
                curfewStartMinutes = obj.optInt("curfewStartMinutes", 23 * 60 + 30).coerceIn(0, 1439),
                curfewEndMinutes = obj.optInt("curfewEndMinutes", 7 * 60).coerceIn(0, 1439),
                extendFrictionEnabled = obj.optBoolean("extendFrictionEnabled", false),
                customWallMessage = obj.optString("customWallMessage", "").take(60),
                usedSeconds = obj.optInt("usedSeconds", 0).coerceAtLeast(0),
                bonusSeconds = obj.optInt("bonusSeconds", 0).coerceIn(0, 30 * 60),
                extendCount = obj.optInt("extendCount", 0).coerceAtLeast(0),
                usedByTarget = byTarget,
                breakByHour = byHour,
                enabledTargets = targets,
                customPackages = pkgs,
                tone = TonePack.fromId(obj.optString("tone", "tease")),
                lang = AppLang.fromCode(obj.optString("lang", "zh-HK")),
                intensity = BlockIntensity.fromId(obj.optString("intensity", "light")),
                darkTheme = darkInt,
                showHud = obj.optBoolean("showHud", true),
                hudX = obj.optInt("hudX", 24),
                hudY = obj.optInt("hudY", 96),
                history = history,
                lastSyncAtMs = obj.optLong("lastSyncAtMs", 0L)
            )
        } catch (_: Exception) {
            MiZaiLukState()
        }
    }

    @Synchronized
    fun save(state: MiZaiLukState): MiZaiLukState {
        val clampedBonus = state.bonusSeconds.coerceIn(0, 30 * 60)
        val cleanState = state.copy(bonusSeconds = clampedBonus)
        cachedState = cleanState
        val obj = JSONObject().apply {
            put("dayKey", cleanState.dayKey)
            put("deviceId", cleanState.deviceId)
            put("weekdayLimitSeconds", cleanState.weekdayLimitSeconds)
            put("weekendLimitEnabled", cleanState.weekendLimitEnabled)
            put("weekendLimitSeconds", cleanState.weekendLimitSeconds)
            put("quotaLockUntilMs", cleanState.quotaLockUntilMs)
            put("quotaLockBundled", cleanState.quotaLockBundled)
            put("curfewEnabled", cleanState.curfewEnabled)
            put("curfewStartMinutes", cleanState.curfewStartMinutes)
            put("curfewEndMinutes", cleanState.curfewEndMinutes)
            put("extendFrictionEnabled", cleanState.extendFrictionEnabled)
            put("customWallMessage", cleanState.customWallMessage)
            put("usedSeconds", cleanState.usedSeconds)
            put("bonusSeconds", cleanState.bonusSeconds)
            put("extendCount", cleanState.extendCount)
            put("usedByTarget", JSONObject(cleanState.usedByTarget))
            put("breakByHour", JSONObject(cleanState.breakByHour))
            put("enabledTargets", JSONArray(cleanState.enabledTargets.toList()))
            put("customPackages", JSONArray(cleanState.customPackages))
            put("tone", cleanState.tone.id)
            put("lang", cleanState.lang.code)
            put("intensity", cleanState.intensity.id)
            if (cleanState.darkTheme != null) put("darkTheme", cleanState.darkTheme) else put("darkTheme", JSONObject.NULL)
            put("showHud", cleanState.showHud)
            put("hudX", cleanState.hudX)
            put("hudY", cleanState.hudY)
            put("lastSyncAtMs", cleanState.lastSyncAtMs)
            val histArray = JSONArray()
            cleanState.history.takeLast(730).forEach { h ->
                histArray.put(JSONObject().apply {
                    put("dayKey", h.dayKey)
                    put("usedSeconds", h.usedSeconds)
                    put("limitSeconds", h.limitSeconds)
                    put("bonusSeconds", h.bonusSeconds)
                    put("extendCount", h.extendCount)
                })
            }
            put("history", histArray)
        }
        prefs.edit().putString("state_json", obj.toString()).apply()
        return cleanState
    }

    @Synchronized
    fun updateHudPosition(x: Int, y: Int): MiZaiLukState {
        val cur = load()
        return save(cur.copy(hudX = x, hudY = y))
    }

    @Synchronized
    fun simulateRemainingSeconds(targetSeconds: Int = 10): MiZaiLukState {
        val cur = load()
        val desiredUsed = (cur.allowanceSeconds() - targetSeconds.coerceAtLeast(1)).coerceAtLeast(0)
        return save(cur.copy(usedSeconds = desiredUsed))
    }

    @Synchronized
    private fun reconcileDay(state: MiZaiLukState): MiZaiLukState {
        val nowMs = System.currentTimeMillis()
        val today = todayDayKey()
        var current = state
        if (current.quotaLockUntilMs > 0L && nowMs >= current.quotaLockUntilMs) {
            current = current.copy(quotaLockUntilMs = 0L)
        }
        if (current.dayKey != today) {
            val archived = DailyHistoryEntry(
                dayKey = current.dayKey,
                usedSeconds = current.usedSeconds,
                limitSeconds = current.activeBaseLimitSeconds(),
                bonusSeconds = current.bonusSeconds,
                extendCount = current.extendCount,
                breakByHour = current.breakByHour
            )
            val nextHistory = (current.history.filterNot { it.dayKey == current.dayKey } + archived)
                .sortedBy { it.dayKey }
                .takeLast(730)
            current = current.copy(
                dayKey = today,
                usedSeconds = 0,
                bonusSeconds = 0,
                extendCount = 0,
                usedByTarget = emptyMap(),
                breakByHour = emptyMap(),
                history = nextHistory
            )
            return save(current)
        }
        return current
    }

    @Synchronized
    fun addTick(seconds: Int = 1, targetKey: String = "short_video"): MiZaiLukState {
        val cur = load()
        if (cur.isBlocking()) return cur
        val add = seconds.coerceIn(1, 2)
        val applied = add.coerceAtMost(cur.remainingSeconds())
        if (applied <= 0) return cur
        val updatedMap = cur.usedByTarget.toMutableMap()
        updatedMap[targetKey] = (updatedMap[targetKey] ?: 0) + applied
        val nextUsed = cur.usedSeconds + applied
        val nextHours = cur.breakByHour.toMutableMap()
        if (cur.remainingSeconds() - applied <= 0) {
            val hr = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).toString()
            nextHours[hr] = (nextHours[hr] ?: 0) + 1
        }
        return save(cur.copy(usedSeconds = nextUsed, usedByTarget = updatedMap, breakByHour = nextHours))
    }

    /**
     * Enforces a strict 30-minute daily bonus cap (1800s).
     * Returns pair of (updatedState, actuallyAddedMinutes).
     */
    @Synchronized
    fun extendTodayCapped(requestedMinutes: Int): Pair<MiZaiLukState, Int> {
        val cur = load()
        val capRemainingSec = cur.remainingBonusCapSeconds()
        if (capRemainingSec <= 0) return cur to 0
        val desiredSec = requestedMinutes.coerceIn(1, 10) * 60
        val actualSec = desiredSec.coerceAtMost(capRemainingSec)
        val actualMin = (actualSec + 30) / 60
        if (actualSec <= 0) return cur to 0
        val hr = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).toString()
        val nextHours = cur.breakByHour.toMutableMap()
        nextHours[hr] = (nextHours[hr] ?: 0) + 1
        val next = save(
            cur.copy(
                bonusSeconds = cur.bonusSeconds + actualSec,
                extendCount = cur.extendCount + 1,
                breakByHour = nextHours
            )
        )
        return next to actualMin
    }

    @Synchronized
    fun extendToday(minutes: Int): MiZaiLukState = extendTodayCapped(minutes).first

    fun exportSyncJson(): String {
        val s = load()
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("dayKey", s.dayKey)
            put("updatedAt", System.currentTimeMillis())
            put(
                "devices",
                JSONObject().put(
                    s.deviceId,
                    JSONObject().apply {
                        put("label", "Android Phone")
                        put("usedSeconds", s.usedSeconds)
                        put("bonusSeconds", s.bonusSeconds)
                        put("extendCount", s.extendCount)
                        put("updatedAt", System.currentTimeMillis())
                    }
                )
            )
        }.toString(2)
    }

    @Synchronized
    fun mergeSyncJson(rawJson: String): Boolean {
        return try {
            val obj = JSONObject(rawJson)
            val s = load()
            if (obj.optString("dayKey", "") != s.dayKey) return false
            val devs = obj.optJSONObject("devices") ?: return false
            var maxUsed = s.usedSeconds
            var maxBonus = s.bonusSeconds
            var maxExt = s.extendCount
            for (id in devs.keys()) {
                if (id == s.deviceId) continue
                val d = devs.optJSONObject(id) ?: continue
                maxUsed = maxOf(maxUsed, d.optInt("usedSeconds", 0))
                maxBonus = maxOf(maxBonus, d.optInt("bonusSeconds", 0).coerceAtMost(30 * 60))
                maxExt = maxOf(maxExt, d.optInt("extendCount", 0))
            }
            save(
                s.copy(
                    usedSeconds = maxUsed,
                    bonusSeconds = maxBonus,
                    extendCount = maxExt,
                    lastSyncAtMs = System.currentTimeMillis()
                )
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}
