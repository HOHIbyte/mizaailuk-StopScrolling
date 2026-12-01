package com.mizaailuk.app.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.mizaailuk.app.data.Platform
import com.mizaailuk.app.data.StateRepository

class MiZaiLukAccessibilityService : AccessibilityService() {

    private lateinit var repo: StateRepository
    private lateinit var overlay: OverlayManager
    private val handler = Handler(Looper.getMainLooper())

    private var activePlatform: Platform? = null
    private var enterTimeMs: Long = 0L

    private val ticker = object : Runnable {
        override fun run() {
            val p = activePlatform
            if (p != null) {
                val now = System.currentTimeMillis()
                // 進入短片頁約 1 秒後開始計時
                if (now - enterTimeMs >= 1000L) {
                    val state = repo.state.value
                    if (state.isExhausted) {
                        val isReentry = state.reentryArmedDayKey == state.dayKey
                        overlay.showBlockWall(state, p, isReentry) {
                            repo.armReentry()
                            // 返回主站或退回上層
                            performGlobalAction(GLOBAL_ACTION_BACK)
                        }
                    } else {
                        repo.tickSecond(p, 1)
                        overlay.showOrUpdateHud(repo.state.value)
                    }
                }
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = StateRepository.get(this)
        overlay = OverlayManager(this)
        handler.post(ticker)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val state = repo.state.value
        val detected = ShortVideoDetector.detect(pkg, rootInActiveWindow, state.enabledPlatforms)

        if (detected != activePlatform) {
            activePlatform = detected
            if (detected != null) {
                enterTimeMs = System.currentTimeMillis()
                if (state.isExhausted) {
                    val isReentry = state.reentryArmedDayKey == state.dayKey
                    overlay.showBlockWall(state, detected, isReentry) {
                        repo.armReentry()
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                } else {
                    overlay.showOrUpdateHud(state)
                }
            } else {
                // 離開短片頁立即停計並收起 HUD／遮罩
                overlay.hideHud()
                overlay.hideBlockWall()
            }
        }
    }

    override fun onInterrupt() {
        overlay.hideHud()
        overlay.hideBlockWall()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        overlay.hideHud()
        overlay.hideBlockWall()
        super.onDestroy()
    }
}
