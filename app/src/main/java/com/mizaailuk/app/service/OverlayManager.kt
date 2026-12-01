package com.mizaailuk.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.mizaailuk.app.data.AppState
import com.mizaailuk.app.data.BlockIntensity
import com.mizaailuk.app.data.Copy
import com.mizaailuk.app.data.Platform
import com.mizaailuk.app.data.ThemePref

class OverlayManager(private val context: Context) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var hudView: View? = null
    private var hudText: TextView? = null
    private var hudProgress: ProgressBar? = null

    private var wallView: View? = null
    private var cooldownRunnable: Runnable? = null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun showOrUpdateHud(state: AppState) {
        if (!canDrawOverlays() || !state.showHud || state.isExhausted) {
            hideHud()
            return
        }
        if (hudView == null) {
            val dark = state.theme == ThemePref.DARK
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(6), dp(10), dp(6))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (dark) "#E6242526" else "#E6FFFFFF"))
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), Color.parseColor(if (dark) "#7FA9A5" else "#5C8D89"))
                }
            }
            val tv = TextView(context).apply {
                setTextColor(Color.parseColor(if (dark) "#E4E6EB" else "#2C3034"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            }
            val bar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(4)).apply {
                    topMargin = dp(4)
                }
            }
            container.addView(tv)
            container.addView(bar)
            hudText = tv
            hudProgress = bar
            hudView = container

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = dp(14)
                y = dp(48)
            }
            try {
                wm.addView(container, params)
            } catch (_: Exception) {
                hudView = null
            }
        }
        val rem = state.remainingSeconds
        val mm = rem / 60
        val ss = rem % 60
        hudText?.text = String.format("%d:%02d", mm, ss)
        val pct = ((state.usedSecondsToday * 100) / state.effectiveLimitSeconds.coerceAtLeast(1)).coerceIn(0, 100)
        hudProgress?.progress = pct
    }

    fun hideHud() {
        hudView?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        hudView = null
        hudText = null
        hudProgress = null
    }

    /**
     * 1.5.3 規格：時間用完牆只留一句搶口標題 + 一粒返回掣。
     * 無正文、無進度條、無打開設定掣、無加時／延後／暫停掣。
     */
    fun showBlockWall(state: AppState, platform: Platform, isReentry: Boolean, onReturnClick: () -> Unit) {
        if (!canDrawOverlays()) return
        hideHud()
        if (wallView != null) return

        val dark = state.theme == ThemePref.DARK
        val isSoft = state.blockIntensity == BlockIntensity.SOFT

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(Color.parseColor(if (dark) "#F218191A" else "#F2F7F6F2"))
            if (isSoft) {
                setOnClickListener { hideBlockWall() }
            }
        }

        val title = TextView(context).apply {
            text = Copy.wallTitle(state, isReentry)
            setTextColor(Color.parseColor(if (dark) "#E4E6EB" else "#2C3034"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            gravity = Gravity.CENTER
        }

        val btn = Button(context).apply {
            text = platform.returnLabel
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (dark) "#7FA9A5" else "#5C8D89"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(24)
            }
            setPadding(dp(24), dp(12), dp(24), dp(12))
            setOnClickListener {
                hideBlockWall()
                onReturnClick()
            }
        }

        root.addView(title)
        root.addView(btn)
        wallView = root

        val cooldown = state.cooldownSeconds
        if (cooldown > 0) {
            btn.isEnabled = false
            btn.alpha = 0.55f
            var left = cooldown
            val tick = object : Runnable {
                override fun run() {
                    if (left > 0) {
                        btn.text = "${platform.returnLabel} (${left}s)"
                        left--
                        handler.postDelayed(this, 1000L)
                    } else {
                        btn.isEnabled = true
                        btn.alpha = 1f
                        btn.text = platform.returnLabel
                    }
                }
            }
            cooldownRunnable = tick
            handler.post(tick)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(root, params)
        } catch (_: Exception) {
            wallView = null
        }
    }

    fun hideBlockWall() {
        cooldownRunnable?.let { handler.removeCallbacks(it) }
        cooldownRunnable = null
        wallView?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        wallView = null
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).toInt()
}
