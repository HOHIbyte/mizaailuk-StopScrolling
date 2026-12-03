package com.mizaailuk.app.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.mizaailuk.app.data.MiZaiLukState
import com.mizaailuk.app.data.PlatformTarget

object ShortVideoDetector {
    fun detectTarget(
        pkg: String?,
        root: AccessibilityNodeInfo?,
        state: MiZaiLukState
    ): String? {
        if (pkg.isNullOrBlank()) return null
        val p = pkg.lowercase()

        // If user is on a standard long-video watch screen, never count or block as short video.
        if (isLongVideoWatchSurface(root)) {
            return null
        }

        val matchedCustom = state.customPackages.firstOrNull { raw ->
            val token = raw.trim().lowercase()
            if (token.isBlank()) return@firstOrNull false
            when (token) {
                "facebook", "fb" -> {
                    val isFb = p == "com.facebook.katana" || p == "com.facebook.lite" || p.contains("facebook")
                    isFb && hasShortVideoSurface(root)
                }
                "instagram", "ig", "reels" -> {
                    val isIg = p == "com.instagram.android" || p.contains("instagram")
                    isIg && hasReelsPlayer(root)
                }
                "youtube", "yt", "shorts" -> {
                    val isYt = p == "com.google.android.youtube" || p.contains("youtube")
                    isYt && hasShortsPlayer(root)
                }
                "messenger" -> p == "com.facebook.orca"
                "threads" -> p == "com.instagram.barcelona"
                "bilibili", "b站" -> p == "tv.danmaku.bili" || p == "com.bilibili.app.in"
                else -> p == token || p.contains(token)
            }
        }
        if (matchedCustom != null) {
            return "custom:${matchedCustom.trim()}"
        }

        return when (p) {
            "com.google.android.youtube" -> {
                if (state.enabledTargets.contains(PlatformTarget.YT_SHORTS.id) && hasShortsPlayer(root)) {
                    PlatformTarget.YT_SHORTS.id
                } else null
            }
            "com.instagram.android" -> {
                if (state.enabledTargets.contains(PlatformTarget.IG_REELS.id) && hasReelsPlayer(root)) {
                    PlatformTarget.IG_REELS.id
                } else null
            }
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> {
                if (state.enabledTargets.contains(PlatformTarget.TIKTOK.id)) PlatformTarget.TIKTOK.id else null
            }
            "com.xingin.xhs" -> {
                if (state.enabledTargets.contains(PlatformTarget.XHS.id)) PlatformTarget.XHS.id else null
            }
            "com.ss.android.ugc.aweme" -> {
                if (state.enabledTargets.contains(PlatformTarget.DOUYIN.id)) PlatformTarget.DOUYIN.id else null
            }
            else -> null
        }
    }

    /**
     * Detects standard long-video watch views (watch_player, comments/recommendations panel, scrubber)
     * so switching between long videos never triggers short-video popups.
     */
    private fun isLongVideoWatchSurface(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        return findNodeMatch(root) { node ->
            val vid = node.viewIdResourceName?.lowercase() ?: ""
            vid.contains("watch_player") ||
                vid.contains("watch_panel") ||
                vid.contains("player_control_seekbar") ||
                vid.contains("engagement_panel")
        }
    }

    private fun hasShortVideoSurface(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        val rootBounds = Rect()
        root.getBoundsInScreen(rootBounds)
        val minHeight = (rootBounds.height() * 0.45f).toInt().coerceAtLeast(300)

        return findNodeMatch(root) { node ->
            val vid = node.viewIdResourceName?.lowercase() ?: ""
            val isShortContainer = vid.contains("reel_watch") ||
                vid.contains("reel_player") ||
                vid.contains("shorts_player") ||
                vid.contains("clips_viewer") ||
                vid.contains("clips_video") ||
                vid.contains("short_video")
            if (!isShortContainer) return@findNodeMatch false
            val rect = Rect()
            node.getBoundsInScreen(rect)
            rect.height() >= minHeight
        }
    }

    private fun hasShortsPlayer(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        val rootBounds = Rect()
        root.getBoundsInScreen(rootBounds)
        val minHeight = (rootBounds.height() * 0.45f).toInt().coerceAtLeast(300)

        return findNodeMatch(root) { node ->
            val vid = node.viewIdResourceName?.lowercase() ?: ""
            val isPlayerId = vid.contains("reel_watch") ||
                vid.contains("reel_player") ||
                vid.contains("shorts_player") ||
                vid.contains("reel_recycler")
            if (!isPlayerId) return@findNodeMatch false

            val rect = Rect()
            node.getBoundsInScreen(rect)
            rect.height() >= minHeight
        }
    }

    private fun hasReelsPlayer(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        val rootBounds = Rect()
        root.getBoundsInScreen(rootBounds)
        val minHeight = (rootBounds.height() * 0.45f).toInt().coerceAtLeast(300)

        return findNodeMatch(root) { node ->
            val vid = node.viewIdResourceName?.lowercase() ?: ""
            val isClipsId = vid.contains("clips_viewer") ||
                vid.contains("clips_video") ||
                vid.contains("reel_viewer") ||
                vid.contains("clips_pager")
            if (!isClipsId) return@findNodeMatch false

            val rect = Rect()
            node.getBoundsInScreen(rect)
            rect.height() >= minHeight
        }
    }

    private fun findNodeMatch(node: AccessibilityNodeInfo, predicate: (AccessibilityNodeInfo) -> Boolean): Boolean {
        if (predicate(node)) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val matched = findNodeMatch(child, predicate)
            child.recycle()
            if (matched) return true
        }
        return false
    }
}
