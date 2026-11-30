package com.example.bionic.feature.overlay

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BionicAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive: only reads on-screen text when explicitly requested by user action
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
    }

    fun captureVisibleText(): String {
        val root = rootInActiveWindow ?: return ""
        val blocks = mutableListOf<String>()
        collectTextNodes(root, blocks)
        return blocks.distinct().joinToString("\n\n")
    }

    private fun collectTextNodes(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrBlank() && text.length > 20 && !node.isPassword) {
            out.add(text)
        }
        for (i in 0 until node.childCount) {
            collectTextNodes(node.getChild(i), out)
        }
    }

    companion object {
        @Volatile
        var instance: BionicAccessibilityService? = null
            private set
    }
}
