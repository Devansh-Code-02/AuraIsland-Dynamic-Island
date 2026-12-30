package com.auraisland.dynamic.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Strictly optional AccessibilityService.
 * Used ONLY when the user explicitly enables it and assigns a Dynamic Island gesture
 * to a global system action (Back, Recents, Notification Shade, Lock Screen, Screenshot).
 * Never reads screen text or window content (`canRetrieveWindowContent="false"`).
 */
class IslandAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: AuraIsland never inspects screen contents.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: IslandAccessibilityService? = null

        fun perform(actionId: Int): Boolean {
            return instance?.performGlobalAction(actionId) ?: false
        }
    }
}
