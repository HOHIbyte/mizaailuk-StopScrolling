package com.mizaailuk.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.provider.MediaStore

object StoryCardGenerator {
    fun generateBitmap(state: MiZaiLukState): Bitmap {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#18191A"))

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A574A") }
        c.drawRect(90f, 140f, 990f, 162f, barPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E6EB")
            textSize = 84f
            isFakeBoldText = true
        }
        c.drawText(if (state.lang == AppLang.EN) "StopScrolling" else "咪再碌", 90f, 285f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A0A4AB")
            textSize = 34f
        }
        c.drawText("${state.dayKey} · ${CopyEngine.progressTease(state)}", 90f, 355f, subPaint)

        // Main stats card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#242526") }
        c.drawRoundRect(RectF(90f, 420f, 990f, 1540f), 40f, 40f, cardPaint)

        val usedMin = (state.usedSeconds + 30) / 60
        val allowMin = (state.allowanceSeconds() + 30) / 60
        val isOver = state.usedSeconds > state.activeBaseLimitSeconds()
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isOver) Color.parseColor("#E06C75") else Color.parseColor("#7FA9A5")
            textSize = 108f
            isFakeBoldText = true
        }
        val unit = if (state.lang == AppLang.EN) "min" else "分鐘"
        c.drawText("$usedMin / $allowMin $unit", 145f, 575f, numPaint)

        // Extend count & compliance pill
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#303234")
        }
        c.drawRoundRect(RectF(145f, 620f, 935f, 705f), 20f, 20f, badgePaint)
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E6EB")
            textSize = 32f
            isFakeBoldText = true
        }
        val bonusMin = (state.bonusSeconds + 30) / 60
        val badgeStr = if (state.lang == AppLang.EN) {
            "Extensions today: ${state.extendCount} (+${bonusMin}m / 30m cap)"
        } else {
            "今日加時：${state.extendCount} 次（已加 ${bonusMin}/30 分鐘）"
        }
        c.drawText(badgeStr, 175f, 674f, badgeTextPaint)

        // Platform breakdown section
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A0A4AB")
            textSize = 32f
            isFakeBoldText = true
        }
        c.drawText(
            if (state.lang == AppLang.EN) "Platform Breakdown" else "今日各平台用量",
            145f,
            785f,
            secPaint
        )

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3A3B3C")
            strokeWidth = 3f
        }
        c.drawLine(145f, 808f, 935f, 808f, linePaint)

        val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E6EB")
            textSize = 36f
        }
        val rowValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7FA9A5")
            textSize = 36f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }

        val sortedTargets = state.usedByTarget.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .take(5)

        var curY = 875f
        if (sortedTargets.isEmpty()) {
            c.drawText(
                if (state.lang == AppLang.EN) "0m scrolled so far — clean sheet!" else "今日暫時 0 分鐘，未破功！",
                145f,
                curY,
                rowLabelPaint
            )
            curY += 70f
        } else {
            for ((key, sec) in sortedTargets) {
                val label = resolveTargetDisplayName(key, state.lang)
                val mins = ((sec + 30) / 60).coerceAtLeast(1)
                c.drawText(label, 145f, curY, rowLabelPaint)
                c.drawText(if (state.lang == AppLang.EN) "${mins}m" else "${mins} 分鐘", 935f, curY, rowValPaint)
                curY += 68f
            }
        }

        // Bottom quote inside card
        c.drawLine(145f, 1265f, 935f, 1265f, linePaint)
        val msgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0D4DC")
            textSize = 38f
        }
        c.drawText(CopyEngine.wallTitle(state).take(26), 145f, 1345f, msgPaint)

        val streakDays = state.history.count { it.usedSeconds <= it.limitSeconds } + if (!isOver) 1 else 0
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7FA9A5")
            textSize = 34f
            isFakeBoldText = true
        }
        c.drawText(
            if (state.lang == AppLang.EN) "Disciplined days: $streakDays" else "累計守規日數：$streakDays 日",
            145f,
            1435f,
            streakPaint
        )

        // Footer tags + HOHI watermark
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A0A4AB")
            textSize = 30f
        }
        c.drawText("#咪再碌  #StopScrolling  #戒短片", 90f, 1720f, footPaint)

        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7FA9A5")
            textSize = 30f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        c.drawText("by ${DonateConfig.AUTHOR_NAME}", 990f, 1720f, authorPaint)

        return bmp
    }

    private fun resolveTargetDisplayName(key: String, lang: AppLang): String {
        PlatformTarget.entries.firstOrNull { it.id == key }?.let {
            return it.displayLabel(lang)
        }
        return if (key.startsWith("custom:")) key.removePrefix("custom:") else key
    }

    fun saveToGallery(context: Context, state: MiZaiLukState): Boolean {
        return try {
            val bmp = generateBitmap(state)
            val filename = "mizaailuk-story-${state.dayKey}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MiZaiLuk")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
