package com.mizaailuk.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.mizaailuk.app.data.StateRepository

class MiZaiLukAccessibilityService : AccessibilityService() {
    private lateinit var repo: StateRepository
    private lateinit var overlay: OverlayManager
    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeTarget: String? = null

    @Volatile
    private var lastDetectedMs: Long = 0L

    private val tickerRunnable = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val target = activeTarget
            if (target != null) {
                val updated = repo.addTick(seconds = 1, targetKey = target)
                if (updated.isBlocking()) {
                    overlay.hideHud()
                    overlay.showBlockWall(updated) { goHome() }
                } else {
                    overlay.hideBlockWall()
                    overlay.showHud(updated, onPositionSaved = { x, y -> repo.updateHudPosition(x, y) })
                }
            } else if (now - lastDetectedMs > 1800L) {
                overlay.hideHud()
                overlay.hideBlockWall()
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repo = StateRepository(applicationContext)
        overlay = OverlayManager(applicationContext)
        handler.postDelayed(tickerRunnable, 1000L)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == "com.android.systemui") return

        if (pkg == applicationContext.packageName) {
            activeTarget = null
            lastDetectedMs = 0L
            overlay.hideHud()
            overlay.hideBlockWall()
            return
        }

        val state = repo.load()
        val detected = ShortVideoDetector.detectTarget(pkg, rootInActiveWindow, state)

        if (detected != null) {
            activeTarget = detected
            lastDetectedMs = System.currentTimeMillis()
            if (state.isBlocking()) {
                overlay.hideHud()
                overlay.showBlockWall(state) { goHome() }
            } else {
                overlay.hideBlockWall()
                overlay.showHud(state, onPositionSaved = { x, y -> repo.updateHudPosition(x, y) })
            }
        } else if (
            pkg != "com.google.android.youtube" &&
            pkg != "com.instagram.android" &&
            pkg != "com.facebook.katana" &&
            pkg != "com.facebook.lite"
        ) {
            activeTarget = null
            lastDetectedMs = 0L
            overlay.hideHud()
            overlay.hideBlockWall()
        } else {
            activeTarget = null
        }
    }

    override fun onInterrupt() {
        activeTarget = null
        lastDetectedMs = 0L
        overlay.hideAll()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickerRunnable)
        overlay.hideAll()
        super.onDestroy()
    }

    private fun goHome() {
        activeTarget = null
        lastDetectedMs = 0L
        overlay.hideAll()
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            startActivity(home)
        } catch (_: Exception) {
        }
    }
}
