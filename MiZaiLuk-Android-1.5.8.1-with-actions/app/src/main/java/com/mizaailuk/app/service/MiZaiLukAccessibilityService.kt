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

    private val tickerRunnable = object : Runnable {
        override fun run() {
            val target = activeTarget
            if (target != null) {
                val updated = repo.addTick(seconds = 1, targetKey = target)
                if (updated.isBlocking()) {
                    overlay.hideHud()
                    overlay.showBlockWall(updated) { goHome() }
                } else {
                    overlay.hideBlockWall()
                    overlay.showHud(updated)
                }
            } else {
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
        val pkg = event.packageName?.toString()
        if (pkg == applicationContext.packageName) {
            activeTarget = null
            overlay.hideHud()
            overlay.hideBlockWall()
            return
        }
        val state = repo.load()
        val detected = ShortVideoDetector.detectTarget(pkg, rootInActiveWindow, state)
        activeTarget = detected

        if (detected != null) {
            if (state.isBlocking()) {
                overlay.hideHud()
                overlay.showBlockWall(state) { goHome() }
            } else {
                overlay.hideBlockWall()
                overlay.showHud(state)
            }
        } else {
            overlay.hideHud()
            overlay.hideBlockWall()
        }
    }

    override fun onInterrupt() {
        activeTarget = null
        overlay.hideAll()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickerRunnable)
        overlay.hideAll()
        super.onDestroy()
    }

    private fun goHome() {
        activeTarget = null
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
