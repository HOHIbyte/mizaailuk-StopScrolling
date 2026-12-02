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
        c.drawRect(100f, 160f, 980f, 182f, barPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E6EB")
            textSize = 86f
            isFakeBoldText = true
        }
        c.drawText(if (state.lang == AppLang.EN) "StopScrolling" else "咪再碌", 100f, 305f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A0A4AB")
            textSize = 36f
        }
        c.drawText("${state.dayKey} · ${CopyEngine.progressTease(state)}", 100f, 380f, subPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#242526") }
        c.drawRoundRect(RectF(90f, 470f, 990f, 1280f), 42f, 42f, cardPaint)

        val usedMin = (state.usedSeconds + 30) / 60
        val allowMin = (state.allowanceSeconds() + 30) / 60
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7FA9A5")
            textSize = 112f
            isFakeBoldText = true
        }
        val unit = if (state.lang == AppLang.EN) "min" else "分鐘"
        c.drawText("$usedMin / $allowMin $unit", 150f, 650f, numPaint)

        val msgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E6EB")
            textSize = 42f
        }
        c.drawText(CopyEngine.wallTitle(state).take(28), 150f, 820f, msgPaint)

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A0A4AB")
            textSize = 32f
        }
        c.drawText("#咪再碌  #StopScrolling  #戒短片", 100f, 1740f, footPaint)
        return bmp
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
