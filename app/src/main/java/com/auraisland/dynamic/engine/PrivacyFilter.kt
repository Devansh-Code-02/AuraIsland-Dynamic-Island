package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandSettings

/**
 * Redacts sensitive notification/message previews based on global privacy settings,
 * lock-screen state, and per-app privacy overrides.
 */
class PrivacyFilter {

    fun shouldBlockPackage(packageName: String, settings: IslandSettings): Boolean {
        if (packageName in settings.privacy.excludedPackages) return true
        val appOverride = settings.appThemes[packageName]
        if (appOverride != null && !appOverride.enabled) return true
        return false
    }

    fun redact(
        activity: IslandActivity,
        settings: IslandSettings,
        isDeviceLocked: Boolean
    ): IslandActivity {
        val appHide = settings.appThemes[activity.packageName]?.hideSensitiveContent == true
        val shouldHideContent = (isDeviceLocked && settings.privacy.hideOnLockScreen) ||
            settings.privacy.hideMessagePreview ||
            appHide

        if (!shouldHideContent) return activity

        return when (activity) {
            is IslandActivity.Notification -> {
                if (activity.isSensitive || isDeviceLocked || appHide) {
                    activity.copy(
                        title = activity.appLabel,
                        text = if (isDeviceLocked) "Locked · Unlock to view" else "New notification hidden",
                        canReply = false
                    )
                } else {
                    activity
                }
            }
            is IslandActivity.Call -> {
                if (isDeviceLocked && appHide) {
                    activity.copy(callerName = "Private Call", subtitle = "Unlock to view caller")
                } else {
                    activity
                }
            }
            else -> activity
        }
    }
}
