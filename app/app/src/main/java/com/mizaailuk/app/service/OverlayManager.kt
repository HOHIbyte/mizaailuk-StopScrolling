package com.mizaailuk.app.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.mizaailuk.app.MainActivity
import com.mizaailuk.app.data.AppLang
import com.mizaailuk.app.data.CopyEngine
import com.mizaailuk.app.data.MiZaiLukState
import com.mizaailuk.app.data.UiStrings
import kotlin.math.abs

private class OverlayHostOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    val registry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedController.savedStateRegistry

    fun create() {
        savedController.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}

class OverlayManager(private val context: Context) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var hudView: ComposeView? = null
    private var hudOwner: OverlayHostOwner? = null
    private var hudParams: WindowManager.LayoutParams? = null
    private var wallView: ComposeView? = null
    private var wallOwner: OverlayHostOwner? = null
    private var wallShownAtMs: Long = 0L

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    fun showHud(state: MiZaiLukState, onPositionSaved: ((Int, Int) -> Unit)? = null) {
        if (!canDraw() || !state.showHud || state.isBlocking()) {
            hideHud()
            return
        }
        val rem = state.remainingSeconds()
        val isEn = state.lang == AppLang.EN
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        if (hudView == null) {
            val owner = OverlayHostOwner().apply { create() }
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = state.hudX.coerceAtLeast(0)
                y = state.hudY.coerceAtLeast(0)
            }

            var initialX = lp.x
            var initialY = lp.y
            var touchStartX = 0f
            var touchStartY = 0f

            val view = ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setContent {
                    Box(
                        modifier = Modifier
                            .background(Color(0xE6242526), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isEn) "${UiStrings.formatClock(rem)} left" else "剩餘 ${UiStrings.formatClock(rem)}",
                            color = Color(0xFFE4E6EB),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                setOnTouchListener { v: View, ev: MotionEvent ->
                    when (ev.action) {
                        MotionEvent.ACTION_DOWN -> {
                            initialX = lp.x
                            initialY = lp.y
                            touchStartX = ev.rawX
                            touchStartY = ev.rawY
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = (ev.rawX - touchStartX).toInt()
                            val dy = (ev.rawY - touchStartY).toInt()
                            val screenW = context.resources.displayMetrics.widthPixels
                            val screenH = context.resources.displayMetrics.heightPixels
                            lp.x = (initialX + dx).coerceIn(0, (screenW - v.width).coerceAtLeast(0))
                            lp.y = (initialY + dy).coerceIn(0, (screenH - v.height).coerceAtLeast(0))
                            try {
                                wm.updateViewLayout(v, lp)
                            } catch (_: Exception) {
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            if (abs(ev.rawX - touchStartX) > 6f || abs(ev.rawY - touchStartY) > 6f) {
                                onPositionSaved?.invoke(lp.x, lp.y)
                            }
                            true
                        }
                        else -> false
                    }
                }
            }

            try {
                wm.addView(view, lp)
                hudView = view
                hudOwner = owner
                hudParams = lp
            } catch (_: Exception) {
                owner.destroy()
            }
        } else {
            hudView?.setContent {
                Box(
                    modifier = Modifier
                        .background(Color(0xE6242526), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isEn) "${UiStrings.formatClock(rem)} left" else "剩餘 ${UiStrings.formatClock(rem)}",
                        color = Color(0xFFE4E6EB),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    fun hideHud() {
        hudView?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        hudView = null
        hudParams = null
        hudOwner?.destroy()
        hudOwner = null
    }

    fun showBlockWall(state: MiZaiLukState, onGoHome: () -> Unit) {
        if (!canDraw()) return
        val now = System.currentTimeMillis()
        // Prevent re-triggering popups on every video swap while already showing
        if (wallView != null) {
            if (now - wallShownAtMs < 4000L) return
            return
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        val owner = OverlayHostOwner().apply { create() }
        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC18191A))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 440.dp)
                            .fillMaxWidth()
                            .background(Color(0xFF242526), RoundedCornerShape(20.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = CopyEngine.wallTitle(state),
                            color = Color(0xFFE4E6EB),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = CopyEngine.wallSubtitle(state),
                            color = Color(0xFFD0D4DC),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    hideBlockWall()
                                    onGoHome()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF7FA9A5),
                                    contentColor = Color(0xFF18191A)
                                )
                            ) {
                                Text(
                                    text = when (state.lang) {
                                        AppLang.EN -> "Back to Home"
                                        AppLang.ZH_TW -> "返回桌面"
                                        AppLang.ZH_HK -> "返回主頁"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    hideBlockWall()
                                    val launch = Intent(context, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                    try {
                                        context.startActivity(launch)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = when (state.lang) {
                                        AppLang.EN -> "Open App"
                                        AppLang.ZH_TW -> "打開設定加時"
                                        AppLang.ZH_HK -> "打開設定加時"
                                    },
                                    color = Color(0xFFE4E6EB)
                                )
                            }
                        }
                    }
                }
            }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            flags,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(view, lp)
            wallView = view
            wallOwner = owner
            wallShownAtMs = now
        } catch (_: Exception) {
            owner.destroy()
        }
    }

    fun hideBlockWall() {
        wallView?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        wallView = null
        wallOwner?.destroy()
        wallOwner = null
        wallShownAtMs = 0L
    }

    fun hideAll() {
        hideHud()
        hideBlockWall()
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
