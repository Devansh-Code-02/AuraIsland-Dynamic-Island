package com.auraisland.dynamic.model

/**
 * Expansion state of the Dynamic Island pill.
 */
enum class IslandExpansionState {
    HIDDEN,
    COMPACT,
    EXPANDED,
    FULL
}

/**
 * Visual style preset inspired by premium mobile OS interfaces.
 */
enum class IslandStylePreset(
    val displayName: String,
    val description: String,
    val defaultCornerRadiusDp: Float,
    val defaultTransparency: Float,
    val defaultBorderWidthDp: Float,
    val defaultShadowElevationDp: Float,
    val defaultGlowEnabled: Boolean,
    val defaultAnimationSpeed: Float
) {
    IOS(
        displayName = "iOS Pill",
        description = "Fluid black capsule with crisp spring physics",
        defaultCornerRadiusDp = 32f,
        defaultTransparency = 0.98f,
        defaultBorderWidthDp = 0.6f,
        defaultShadowElevationDp = 12f,
        defaultGlowEnabled = false,
        defaultAnimationSpeed = 1.0f
    ),
    HYPER_OS(
        displayName = "HyperOS",
        description = "Soft glossy capsule with subtle luminous rim",
        defaultCornerRadiusDp = 28f,
        defaultTransparency = 0.94f,
        defaultBorderWidthDp = 1.2f,
        defaultShadowElevationDp = 16f,
        defaultGlowEnabled = true,
        defaultAnimationSpeed = 1.15f
    ),
    COLOR_OS(
        displayName = "ColorOS",
        description = "Fluid aqua-tinted capsule with gentle bounce",
        defaultCornerRadiusDp = 26f,
        defaultTransparency = 0.92f,
        defaultBorderWidthDp = 1.0f,
        defaultShadowElevationDp = 14f,
        defaultGlowEnabled = true,
        defaultAnimationSpeed = 0.95f
    ),
    AMOLED(
        displayName = "AMOLED Black",
        description = "Pure #000000 pill that disappears into OLED bezels",
        defaultCornerRadiusDp = 30f,
        defaultTransparency = 1.0f,
        defaultBorderWidthDp = 0f,
        defaultShadowElevationDp = 0f,
        defaultGlowEnabled = false,
        defaultAnimationSpeed = 1.0f
    ),
    GLASS(
        displayName = "Glassmorphism",
        description = "Translucent frosted aesthetic with specular border",
        defaultCornerRadiusDp = 26f,
        defaultTransparency = 0.72f,
        defaultBorderWidthDp = 1.4f,
        defaultShadowElevationDp = 18f,
        defaultGlowEnabled = true,
        defaultAnimationSpeed = 0.9f
    ),
    TRANSPARENT(
        displayName = "Transparent",
        description = "Minimal floating icons and text over status bar",
        defaultCornerRadiusDp = 24f,
        defaultTransparency = 0.28f,
        defaultBorderWidthDp = 0.8f,
        defaultShadowElevationDp = 2f,
        defaultGlowEnabled = false,
        defaultAnimationSpeed = 1.1f
    ),
    MINIMAL(
        displayName = "Minimal",
        description = "Compact, distraction-free slim indicator",
        defaultCornerRadiusDp = 20f,
        defaultTransparency = 0.95f,
        defaultBorderWidthDp = 0.5f,
        defaultShadowElevationDp = 6f,
        defaultGlowEnabled = false,
        defaultAnimationSpeed = 1.25f
    )
}

enum class AnimationStyle(val displayName: String) {
    SPRING_BOUNCY("Spring Bouncy"),
    SPRING_FLUID("Fluid Silk"),
    SNAPPY("Snappy"),
    GENTLE("Gentle Ease")
}

enum class FontFamilyChoice(val displayName: String) {
    SYSTEM("System Default"),
    ROUNDED("Rounded Sans"),
    CLEAN("Clean Geometric"),
    MONO("Monospace")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("Automatic"),
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED Black")
}

enum class IslandAlignment(val displayName: String) {
    CENTER("Top Center"),
    LEFT("Top Left"),
    RIGHT("Top Right")
}

enum class GestureType(val displayName: String) {
    SINGLE_TAP("Single Tap"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down")
}

enum class GestureAction(val displayName: String, val requiresAccessibility: Boolean = false) {
    EXPAND_TOGGLE("Toggle Expand"),
    OPEN_FULL("Open Full View"),
    COLLAPSE("Collapse Island"),
    NEXT_ACTIVITY("Next Activity"),
    PREV_ACTIVITY("Previous Activity"),
    OPEN_SOURCE_APP("Open Active App"),
    PLAY_PAUSE_MEDIA("Play / Pause Media"),
    DISMISS_ACTIVITY("Dismiss Activity"),
    GLOBAL_BACK("System Back", requiresAccessibility = true),
    GLOBAL_NOTIFICATIONS("Open Notification Shade", requiresAccessibility = true),
    GLOBAL_RECENTS("Recent Apps", requiresAccessibility = true),
    GLOBAL_LOCK("Lock Screen", requiresAccessibility = true),
    GLOBAL_SCREENSHOT("Take Screenshot", requiresAccessibility = true),
    NONE("Do Nothing")
}

/**
 * Priority categories that determine which activity takes the foreground
 * when multiple events happen simultaneously.
 */
enum class PriorityCategory(val displayName: String, val defaultRank: Int) {
    INCOMING_CALL("Incoming & Active Calls", 0),
    SYSTEM_ALERT("Critical System Alerts", 1),
    NAVIGATION("Turn-by-Turn Navigation", 2),
    MEDIA("Music & Media Playback", 3),
    TIMER("Timer, Stopwatch & Alarm", 4),
    BATTERY("Charging & Battery", 5),
    COMMUNICATION("Messages & Social", 6),
    DEVICE("Bluetooth, Wi-Fi & Camera", 7),
    NOTIFICATION("Other Notifications", 8),
    DOWNLOAD("Downloads & Transfers", 9)
}

/**
 * Real-time activities rendered inside the Dynamic Island.
 */
sealed class IslandActivity {
    abstract val id: String
    abstract val packageName: String
    abstract val appLabel: String
    abstract val category: PriorityCategory
    abstract val timestampMs: Long
    abstract val isOngoing: Boolean
    abstract val notificationKey: String?

    data class Music(
        override val id: String,
        override val packageName: String,
        override val appLabel: String,
        val title: String,
        val artist: String,
        val album: String = "",
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val hasArtwork: Boolean = false,
        val artVersion: Long = 0L,
        val palette: ExtractedPalette? = null,
        val canSeek: Boolean = true,
        val canSkipNext: Boolean = true,
        val canSkipPrevious: Boolean = true,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = true,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val category: PriorityCategory = PriorityCategory.MEDIA
        val progressFraction: Float
            get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }

    data class Call(
        override val id: String,
        override val packageName: String,
        override val appLabel: String,
        val callerName: String,
        val subtitle: String,
        val state: CallState,
        val startedAtMs: Long = System.currentTimeMillis(),
        val hasAvatar: Boolean = false,
        val canAnswer: Boolean = false,
        val canDecline: Boolean = false,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = state != CallState.MISSED,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val category: PriorityCategory = PriorityCategory.INCOMING_CALL
    }

    enum class CallState {
        INCOMING,
        ONGOING,
        MISSED
    }

    data class Navigation(
        override val id: String,
        override val packageName: String,
        override val appLabel: String,
        val nextTurn: String,
        val distance: String,
        val eta: String,
        val direction: TurnDirection = TurnDirection.STRAIGHT,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = true,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val category: PriorityCategory = PriorityCategory.NAVIGATION
    }

    enum class TurnDirection {
        LEFT, RIGHT, SLIGHT_LEFT, SLIGHT_RIGHT, U_TURN, ROUNDABOUT, STRAIGHT, ARRIVE
    }

    data class Timer(
        override val id: String,
        override val packageName: String,
        override val appLabel: String,
        val label: String,
        val kind: ClockKind,
        val displayTime: String,
        val targetEpochMs: Long? = null,
        val baseEpochMs: Long? = null,
        val isPaused: Boolean = false,
        val totalDurationMs: Long = 0L,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = kind != ClockKind.ALARM,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val category: PriorityCategory = PriorityCategory.TIMER
    }

    enum class ClockKind {
        TIMER,
        STOPWATCH,
        ALARM
    }

    data class Battery(
        override val id: String = "system_battery",
        val percent: Int,
        val state: BatteryAlertState,
        val chargingSource: ChargingSource,
        val isBatterySaver: Boolean = false,
        val statusLabel: String,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = false,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val packageName: String = "android.battery"
        override val appLabel: String = "Battery"
        override val category: PriorityCategory =
            if (state == BatteryAlertState.LOW_BATTERY) PriorityCategory.SYSTEM_ALERT else PriorityCategory.BATTERY
    }

    enum class BatteryAlertState {
        CHARGING,
        FULL,
        LOW_BATTERY,
        UNPLUGGED,
        BATTERY_SAVER
    }

    enum class ChargingSource {
        NONE, AC, USB, WIRELESS, DOCK
    }

    data class DeviceStatus(
        override val id: String,
        val kind: DeviceKind,
        val title: String,
        val subtitle: String,
        val isConnected: Boolean,
        val batteryPercent: Int? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = kind == DeviceKind.CAMERA,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val packageName: String = when (kind) {
            DeviceKind.BLUETOOTH -> "android.bluetooth"
            DeviceKind.WIFI -> "android.wifi"
            DeviceKind.CAMERA -> "android.camera"
        }
        override val appLabel: String = when (kind) {
            DeviceKind.BLUETOOTH -> "Bluetooth"
            DeviceKind.WIFI -> "Wi-Fi"
            DeviceKind.CAMERA -> "Camera"
        }
        override val category: PriorityCategory = PriorityCategory.DEVICE
    }

    enum class DeviceKind {
        BLUETOOTH,
        WIFI,
        CAMERA
    }

    data class Download(
        override val id: String,
        override val packageName: String,
        override val appLabel: String,
        val title: String,
        val subtitle: String,
        val progress: Int,
        val maxProgress: Int,
        val indeterminate: Boolean,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = true,
        override val notificationKey: String? = null
    ) : IslandActivity() {
        override val category: PriorityCategory = PriorityCategory.DOWNLOAD
        val fraction: Float
            get() = if (maxProgress > 0) (progress.toFloat() / maxProgress.toFloat()).coerceIn(0f, 1f) else 0f
    }

    data class Notification(
        override val id: String,
        override val packageName: String,
        override val appLabel: String,
        val title: String,
        val text: String,
        val isCommunication: Boolean = false,
        val isSensitive: Boolean = false,
        val canReply: Boolean = false,
        val hasAvatar: Boolean = false,
        val unreadCount: Int = 1,
        override val category: PriorityCategory =
            if (isCommunication) PriorityCategory.COMMUNICATION else PriorityCategory.NOTIFICATION,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isOngoing: Boolean = false,
        override val notificationKey: String? = null
    ) : IslandActivity()
}

data class NotificationHistoryEntry(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val preview: String,
    val timestampMs: Long,
    val category: PriorityCategory
)
