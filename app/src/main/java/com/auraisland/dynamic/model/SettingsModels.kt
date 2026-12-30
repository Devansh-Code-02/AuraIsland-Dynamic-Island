package com.auraisland.dynamic.model

/**
 * Complete user configuration persisted via DataStore Preferences.
 */
data class IslandSettings(
    val masterEnabled: Boolean = false,
    val stylePreset: IslandStylePreset = IslandStylePreset.IOS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val autoAppTheming: Boolean = true,
    val autoAlbumArtColors: Boolean = true,
    val alwaysOnCompact: Boolean = true,

    // Geometry & positioning (dp)
    val compactWidthDp: Float = 132f,
    val compactHeightDp: Float = 36f,
    val expandedWidthDp: Float = 360f,
    val expandedHeightDp: Float = 104f,
    val fullWidthDp: Float = 368f,
    val fullHeightDp: Float = 196f,
    val cornerRadiusDp: Float = 30f,
    val alignment: IslandAlignment = IslandAlignment.CENTER,
    val freePositionEnabled: Boolean = false,
    val positionXFraction: Float = 0.5f,
    val positionYFraction: Float = 0.015f,
    val isVerticalPillar: Boolean = false,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 8f,
    val adaptToCutout: Boolean = true,
    val showInLandscape: Boolean = true,
    val landscapeScale: Float = 0.85f,

    // Visual appearance
    val backgroundStartArgb: Long = 0xFF000000L,
    val backgroundEndArgb: Long = 0xFF090B10L,
    val accentArgb: Long = 0xFF6C8CFFL,
    val transparency: Float = 0.98f,
    val borderWidthDp: Float = 0.7f,
    val borderColorArgb: Long = 0x38FFFFFFL,
    val shadowElevationDp: Float = 14f,
    val edgeGlowEnabled: Boolean = true,
    val edgeGlowIntensity: Float = 0.65f,

    // Typography, icons & spacing
    val fontFamily: FontFamilyChoice = FontFamilyChoice.SYSTEM,
    val textScale: Float = 1.0f,
    val iconSizeDp: Float = 20f,
    val artworkSizeDp: Float = 46f,
    val horizontalPaddingDp: Float = 14f,
    val verticalPaddingDp: Float = 8f,
    val itemSpacingDp: Float = 10f,

    // Animations & feedback
    val animationStyle: AnimationStyle = AnimationStyle.SPRING_FLUID,
    val animationSpeed: Float = 1.0f,
    val expandDurationMs: Int = 340,
    val collapseDurationMs: Int = 260,
    val soundReactiveEnabled: Boolean = true,
    val animatedArtworkEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,

    // Integration toggles
    val enableMedia: Boolean = true,
    val enableCalls: Boolean = true,
    val enableNavigation: Boolean = true,
    val enableTimers: Boolean = true,
    val enableBattery: Boolean = true,
    val enableBluetooth: Boolean = true,
    val enableWifi: Boolean = true,
    val enableCameraIndicator: Boolean = true,
    val enableDownloads: Boolean = true,
    val enableNotifications: Boolean = true,

    // Auto-collapse timers (seconds)
    val notificationAutoDismissSec: Int = 6,
    val batteryAlertAutoDismissSec: Int = 5,

    // Privacy & history
    val privacy: PrivacySettings = PrivacySettings(),

    // Priority order (top = highest priority)
    val priorityOrder: List<PriorityCategory> = PriorityCategory.entries.sortedBy { it.defaultRank },

    // Configurable gestures
    val gestures: Map<GestureType, GestureAction> = defaultGestures(),

    // Per-app theme overrides and enable/disable toggles
    val appThemes: Map<String, AppThemeConfig> = emptyMap(),

    // Saved user presets
    val savedPresets: List<SavedPreset> = emptyList(),

    // Performance
    val batterySaverThrottle: Boolean = true
) {
    companion object {
        fun defaultGestures(): Map<GestureType, GestureAction> = mapOf(
            GestureType.SINGLE_TAP to GestureAction.EXPAND_TOGGLE,
            GestureType.DOUBLE_TAP to GestureAction.OPEN_SOURCE_APP,
            GestureType.LONG_PRESS to GestureAction.OPEN_FULL,
            GestureType.SWIPE_LEFT to GestureAction.NEXT_ACTIVITY,
            GestureType.SWIPE_RIGHT to GestureAction.PREV_ACTIVITY,
            GestureType.SWIPE_UP to GestureAction.COLLAPSE,
            GestureType.SWIPE_DOWN to GestureAction.OPEN_FULL
        )
    }
}

data class PrivacySettings(
    val hideMessagePreview: Boolean = false,
    val hideOnLockScreen: Boolean = true,
    val saveNotificationHistory: Boolean = false,
    val historyLimit: Int = 60,
    val excludedPackages: Set<String> = emptySet()
)

data class SavedPreset(
    val id: String,
    val name: String,
    val stylePreset: IslandStylePreset,
    val compactWidthDp: Float,
    val compactHeightDp: Float,
    val cornerRadiusDp: Float,
    val backgroundStartArgb: Long,
    val backgroundEndArgb: Long,
    val accentArgb: Long,
    val transparency: Float,
    val borderWidthDp: Float,
    val edgeGlowEnabled: Boolean,
    val edgeGlowIntensity: Float,
    val animationStyle: AnimationStyle,
    val animationSpeed: Float,
    val textScale: Float,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Current runtime status of Android permissions and special accesses.
 */
data class PermissionSnapshot(
    val notificationListenerGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val bluetoothConnectGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false
) {
    val coreReady: Boolean
        get() = overlayGranted && notificationListenerGranted

    val grantedCount: Int
        get() = listOf(
            notificationListenerGranted,
            overlayGranted,
            postNotificationsGranted,
            bluetoothConnectGranted,
            accessibilityGranted,
            ignoringBatteryOptimizations
        ).count { it }
}
