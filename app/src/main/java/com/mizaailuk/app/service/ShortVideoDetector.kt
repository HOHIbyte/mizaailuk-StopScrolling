package com.mizaailuk.app.service

import android.view.accessibility.AccessibilityNodeInfo
import com.mizaailuk.app.data.Platform

/**
 * 根據前景 App Package 與無障礙節點 ID，區分短片頁與非短片頁（如 YouTube 長片、IG 私訊）。
 * 註：各大 App 更新版面時，部分 viewId 可能需要微調。
 */
object ShortVideoDetector {

    fun detect(packageName: String, root: AccessibilityNodeInfo?, enabledPlatforms: Set<String>): Platform? {
        return when (packageName) {
            "com.google.android.youtube" -> {
                if (!enabledPlatforms.contains(Platform.YOUTUBE.id)) return null
                // 刻意不擋 YouTube 長片，只認 Shorts 播放器節點
                if (hasAnyViewId(root, listOf(
                        "com.google.android.youtube:id/reel_recycler",
                        "com.google.android.youtube:id/reel_player_page_container",
                        "com.google.android.youtube:id/reel_watch_player"
                    ))) Platform.YOUTUBE else null
            }

            "com.instagram.android" -> {
                if (!enabledPlatforms.contains(Platform.INSTAGRAM.id)) return null
                // 刻意不擋 IG 私訊（Direct）
                if (hasAnyViewId(root, listOf(
                        "com.instagram.android:id/direct_thread_recycler_view",
                        "com.instagram.android:id/inbox_refreshable_thread_list_recyclerview"
                    ))) return null
                if (hasAnyViewId(root, listOf(
                        "com.instagram.android:id/clips_viewer_view_pager",
                        "com.instagram.android:id/clips_video_container"
                    ))) Platform.INSTAGRAM else null
            }

            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> {
                if (!enabledPlatforms.contains(Platform.TIKTOK.id)) null else Platform.TIKTOK
            }

            "com.xingin.xhs" -> {
                if (!enabledPlatforms.contains(Platform.XHS.id)) null else Platform.XHS
            }

            "com.ss.android.ugc.aweme" -> {
                if (!enabledPlatforms.contains(Platform.DOUYIN.id)) null else Platform.DOUYIN
            }

            else -> null
        }
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo?, ids: List<String>): Boolean {
        if (root == null) return false
        for (id in ids) {
            val found = root.findAccessibilityNodeInfosByViewId(id)
            if (!found.isNullOrEmpty()) return true
        }
        return false
    }
}
