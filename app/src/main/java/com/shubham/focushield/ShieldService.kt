package com.shubham.focushield

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShieldService : AccessibilityService() {

    private var lastScrollTime = 0L
    private var lastBlockedTime = 0L
    private val handler = Handler(Looper.getMainLooper())

    private val studyKeywords = listOf(
        "study", "padhai", "lecture", "class", "chapter", "ncert",
        "physics", "chemistry", "maths", "math", "biology", "science",
        "history", "geography", "polity", "economics", "english", "hindi",
        "jee", "neet", "upsc", "ssc", "board", "exam", "revision",
        "one shot", "notes", "formula", "question", "solution", "tutorial",
        "coding", "programming", "python", "java", "kotlin", "course",
        "pw", "physics wallah", "unacademy", "vedantu", "khan sir", "allen",
        "syllabus", "derivation", "numerical", "mcq", "pyq", "cbse", "icse"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val rootNode = rootInActiveWindow ?: return
        val pkgName = event?.packageName?.toString() ?: return
        val prefs = getSharedPreferences("FocushieldPrefs", Context.MODE_PRIVATE)

        // Daily Auto-Reset at Midnight
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedDate = prefs.getString("last_reset_date", "")
        if (savedDate != today) {
            prefs.edit().putString("last_reset_date", today).putInt("shorts_count", 0).apply()
        }

        val blockShorts = prefs.getBoolean("block_shorts", true)
        val studyOnly = prefs.getBoolean("study_only", true)

        // 1. CHECK SHORTS / REELS (YouTube & Instagram)
        if (blockShorts && isShortsOrReelsScreen(rootNode, pkgName)) {
            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {

                val now = System.currentTimeMillis()
                if (now - lastScrollTime > 2000) {
                    lastScrollTime = now
                    val count = prefs.getInt("shorts_count", 0) + 1
                    prefs.edit().putInt("shorts_count", count).apply()

                    if (count <= 3) {
                        showToast("Focushield: Short $count/3 allowed")
                    } else {
                        hardBlock("3 Shorts limit over! Back to study.", closeMiniplayer = false)
                    }
                }
            }
            return
        }

        // 2. CHECK YOUTUBE STUDY-ONLY FILTER + KILL MINIPLAYER
        if (studyOnly && pkgName == "com.google.android.youtube") {
            val allTexts = mutableListOf<String>()
            collectTexts(rootNode, allTexts)

            val isWatchingFullVideo = allTexts.any {
                it.contains("minimize", true) ||
                it.contains("enter fullscreen", true) ||
                it.contains("playback settings", true) ||
                (it.contains("share", true) && allTexts.any { t -> t.contains("subscribe", true) })
            }

            if (isWatchingFullVideo) {
                val combinedText = allTexts.joinToString(" ").lowercase()
                val isEducational = studyKeywords.any { keyword -> combinedText.contains(keyword) }

                if (!isEducational) {
                    hardBlock("Non-study video blocked by Focushield!", closeMiniplayer = true)
                }
            }
        }
    }

    private fun isShortsOrReelsScreen(node: AccessibilityNodeInfo, pkg: String): Boolean {
        val texts = mutableListOf<String>()
        val viewIds = mutableListOf<String>()
        collectNodesInfo(node, texts, viewIds)

        return if (pkg == "com.google.android.youtube") {
            viewIds.any { it.contains("reel_recycler", true) || it.contains("shorts_player", true) } ||
            texts.any { it.equals("Remix", true) || it.contains("Shorts player", true) }
        } else if (pkg == "com.instagram.android") {
            viewIds.any { it.contains("clips_viewer", true) || it.contains("reels_viewer", true) } ||
            texts.any { it.contains("Reels", true) && it.contains("Camera", true) }
        } else {
            false
        }
    }

    private fun collectTexts(node: AccessibilityNodeInfo?, list: MutableList<String>) {
        if (node == null) return
        node.text?.toString()?.let { if (it.isNotBlank()) list.add(it) }
        node.contentDescription?.toString()?.let { if (it.isNotBlank()) list.add(it) }
        for (i in 0 until node.childCount) {
            collectTexts(node.getChild(i), list)
        }
    }

    private fun collectNodesInfo(node: AccessibilityNodeInfo?, texts: MutableList<String>, ids: MutableList<String>) {
        if (node == null) return
        node.text?.toString()?.let { if (it.isNotBlank()) texts.add(it) }
        node.contentDescription?.toString()?.let { if (it.isNotBlank()) texts.add(it) }
        node.viewIdResourceName?.let { if (it.isNotBlank()) ids.add(it) }
        for (i in 0 until node.childCount) {
            collectNodesInfo(node.getChild(i), texts, ids)
        }
    }

    private fun clickMiniplayerCloseButton(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val desc = node.contentDescription?.toString() ?: ""
        val viewId = node.viewIdResourceName ?: ""

        if ((desc.contains("Close", true) || viewId.contains("close", true) || viewId.contains("miniplayer_close", true)) &&
            node.isClickable) {
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }
        for (i in 0 until node.childCount) {
            if (clickMiniplayerCloseButton(node.getChild(i))) return true
        }
        return false
    }

    private fun hardBlock(message: String, closeMiniplayer: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastBlockedTime > 2200) {
            lastBlockedTime = now
            showToast(message)

            // Step 1: Back dabao (taaki full video miniplayer mein aaye)
            performGlobalAction(GLOBAL_ACTION_BACK)

            if (closeMiniplayer) {
                // Step 2: 350ms baad miniplayer ka 'X' (Close) button dabao
                handler.postDelayed({
                    rootInActiveWindow?.let { clickMiniplayerCloseButton(it) }
                }, 350)

                // Step 3: 650ms baad seedha Home screen par bhej do (PiP rokne ke liye)
                handler.postDelayed({
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }, 650)
            } else {
                // Shorts/Reels ke liye seedha Home screen par bhej do
                handler.postDelayed({
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }, 250)
            }
        }
    }

    private fun showToast(msg: String) {
        handler.post {
            Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onInterrupt() {}
}
