package com.mizaailuk.app.service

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

        if (state.customPackages.any { it.equals(pkg, ignoreCase = true) }) {
            return "custom:$pkg"
        }

        return when (p) {
            "com.google.android.youtube" -> {
                if (state.enabledTargets.contains(PlatformTarget.YT_SHORTS.id) && hasShortsSurface(root)) {
                    PlatformTarget.YT_SHORTS.id
                } else null
            }
            "com.instagram.android" -> {
                if (state.enabledTargets.contains(PlatformTarget.IG_REELS.id) && hasReelsSurface(root)) {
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

    private fun hasShortsSurface(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        return findNodeMatch(root) { node ->
            val vid = node.viewIdResourceName?.lowercase() ?: ""
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            vid.contains("reel") || vid.contains("shorts") || desc.contains("shorts")
        }
    }

    private fun hasReelsSurface(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        return findNodeMatch(root) { node ->
            val vid = node.viewIdResourceName?.lowercase() ?: ""
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            vid.contains("reel") || desc.contains("reel")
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
