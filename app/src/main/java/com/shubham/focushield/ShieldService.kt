package com.shubham.focushield

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class ShieldService : AccessibilityService() {

    private var lastScrollTime = 0L
    private var lastBlockedTime = 0L

    private val studyKeywords = listOf(
        "study", "padhai", "lecture", "class", "chapter", "ncert",
        "physics", "chemistry", "maths", "math", "biology", "science",
        "history", "geography", "polity", "economics", "english", "hindi",
        "jee", "neet", "upsc", "ssc", "board", "exam", "revision",
        "one shot", "notes", "formula", "question", "solution", "tutorial",
        "coding", "programming", "python", "java", "kotlin", "course",
        "pw", "physics wallah", "unacademy", "vedantu", "khan sir", "allen"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val rootNode = rootInActiveWindow ?: return
        val pkgName = event?.packageName?.toString() ?: return
        val prefs = getSharedPreferences("FocushieldPrefs", Context.MODE_PRIVATE)

        val blockShorts = prefs.getBoolean("block_shorts", true)
        val studyOnly = prefs.getBoolean("study_only", true)

        // 1. CHECK SHORTS / REELS (YouTube & Instagram)
        if (blockShorts && isShortsOrReelsScreen(rootNode, pkgName)) {
            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {

                val now = System.currentTimeMillis()
                if (now - lastScrollTime > 1800) {
                    lastScrollTime = now
                    val count = prefs.getInt("shorts_count", 0) + 1
                    prefs.edit().putInt("shorts_count", count).apply()

                    if (count <= 3) {
                        showToast("Focushield: Short $count/3 allowed")
                    } else {
                        triggerBlock("3 Shorts limit over! Back to study.")
                    }
                }
            }
            return
        }

        // 2. CHECK YOUTUBE STUDY-ONLY FILTER
        if (studyOnly && pkgName == "com.google.android.youtube") {
            val allTexts = mutableListOf<String>()
            collectTexts(rootNode, allTexts)

            // Check if a video player is currently open (detected by player controls/description)
            val isWatchingVideo = allTexts.any {
                it.contains("minimize", true) ||
                it.contains("enter fullscreen", true) ||
                it.contains("playback settings", true) ||
                it.contains("share", true) && allTexts.any { t -> t.contains("subscribe", true) }
            }

            if (isWatchingVideo) {
                val combinedText = allTexts.joinToString(" ").lowercase()
                val isEducational = studyKeywords.any { keyword -> combinedText.contains(keyword) }

                if (!isEducational) {
                    triggerBlock("Non-study video blocked by Focushield!")
                }
            }
        }
    }

    private fun isShortsOrReelsScreen(node: AccessibilityNodeInfo, pkg: String): Boolean {
        val texts = mutableListOf<String>()
        collectTexts(node, texts)
        return if (pkg == "com.google.android.youtube") {
            texts.any { it.equals("Remix", true) || it.contains("Shorts player", true) }
        } else if (pkg == "com.instagram.android") {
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

    private fun triggerBlock(message: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockedTime > 2000) {
            lastBlockedTime = now
            showToast(message)
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    private fun showToast(msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onInterrupt() {}
}
