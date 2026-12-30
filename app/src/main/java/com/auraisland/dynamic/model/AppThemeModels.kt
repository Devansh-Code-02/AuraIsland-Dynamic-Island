package com.auraisland.dynamic.model

/**
 * ARGB color palette extracted from album artwork or resolved from an app theme.
 */
data class ExtractedPalette(
    val dominantArgb: Long,
    val accentArgb: Long,
    val secondaryArgb: Long,
    val backgroundStartArgb: Long,
    val backgroundEndArgb: Long,
    val onBackgroundArgb: Long
)

/**
 * User-customizable theme configuration for an individual application.
 */
data class AppThemeConfig(
    val packageName: String,
    val enabled: Boolean = true,
    val useAutoAlbumColors: Boolean = true,
    val hideSensitiveContent: Boolean = false,
    val customBackgroundStartArgb: Long? = null,
    val customBackgroundEndArgb: Long? = null,
    val customAccentArgb: Long? = null,
    val customTextArgb: Long? = null,
    val customGlowEnabled: Boolean? = null
)

/**
 * Static definition of a supported application and its signature automatic theme.
 */
data class AppProfile(
    val packageName: String,
    val displayName: String,
    val categoryLabel: String,
    val defaultCategory: PriorityCategory,
    val backgroundStartArgb: Long,
    val backgroundEndArgb: Long,
    val accentArgb: Long,
    val secondaryArgb: Long,
    val onBackgroundArgb: Long = 0xFFFFFFFFL,
    val supportsAlbumArtTheme: Boolean = false
)

/**
 * Catalog of first-class supported apps with tailored automatic themes.
 */
object SupportedApps {
    const val SPOTIFY = "com.spotify.music"
    const val YOUTUBE_MUSIC = "com.google.android.apps.youtube.music"
    const val YOUTUBE = "com.google.android.youtube"
    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val INSTAGRAM = "com.instagram.android"
    const val TELEGRAM = "org.telegram.messenger"
    const val GMAIL = "com.google.android.gm"
    const val GOOGLE_MAPS = "com.google.android.apps.maps"
    const val GOOGLE_CLOCK = "com.google.android.deskclock"
    const val AOSP_CLOCK = "com.android.deskclock"
    const val GOOGLE_CALENDAR = "com.google.android.calendar"
    const val GOOGLE_DIALER = "com.google.android.dialer"
    const val SAMSUNG_DIALER = "com.samsung.android.dialer"
    const val GOOGLE_CONTACTS = "com.google.android.contacts"
    const val GOOGLE_CAMERA = "com.google.android.GoogleCamera"
    const val AOSP_CAMERA = "com.android.camera2"
    const val SAMSUNG_CAMERA = "com.sec.android.app.camera"
    const val SYSTEM_BATTERY = "android.battery"
    const val SYSTEM_BLUETOOTH = "android.bluetooth"
    const val SYSTEM_WIFI = "android.wifi"
    const val SYSTEM_CAMERA = "android.camera"

    val defaultProfile = AppProfile(
        packageName = "*",
        displayName = "Other Apps",
        categoryLabel = "System & Apps",
        defaultCategory = PriorityCategory.NOTIFICATION,
        backgroundStartArgb = 0xFF0A0C12L,
        backgroundEndArgb = 0xFF141824L,
        accentArgb = 0xFF6C8CFFL,
        secondaryArgb = 0xFF9B6BFFL
    )

    val catalog: List<AppProfile> = listOf(
        AppProfile(
            packageName = SPOTIFY,
            displayName = "Spotify",
            categoryLabel = "Music",
            defaultCategory = PriorityCategory.MEDIA,
            backgroundStartArgb = 0xFF08140CL,
            backgroundEndArgb = 0xFF050607L,
            accentArgb = 0xFF1DB954L,
            secondaryArgb = 0xFF1ED760L,
            supportsAlbumArtTheme = true
        ),
        AppProfile(
            packageName = YOUTUBE_MUSIC,
            displayName = "YouTube Music",
            categoryLabel = "Music",
            defaultCategory = PriorityCategory.MEDIA,
            backgroundStartArgb = 0xFF1B0709L,
            backgroundEndArgb = 0xFF090607L,
            accentArgb = 0xFFFF1E34L,
            secondaryArgb = 0xFFFF5252L,
            supportsAlbumArtTheme = true
        ),
        AppProfile(
            packageName = YOUTUBE,
            displayName = "YouTube",
            categoryLabel = "Video",
            defaultCategory = PriorityCategory.MEDIA,
            backgroundStartArgb = 0xFF190606L,
            backgroundEndArgb = 0xFF060607L,
            accentArgb = 0xFFFF0000L,
            secondaryArgb = 0xFFFF4E45L,
            supportsAlbumArtTheme = true
        ),
        AppProfile(
            packageName = WHATSAPP,
            displayName = "WhatsApp",
            categoryLabel = "Messaging",
            defaultCategory = PriorityCategory.COMMUNICATION,
            backgroundStartArgb = 0xFF061A12L,
            backgroundEndArgb = 0xFF050B09L,
            accentArgb = 0xFF25D366L,
            secondaryArgb = 0xFF128C7EL
        ),
        AppProfile(
            packageName = WHATSAPP_BUSINESS,
            displayName = "WhatsApp Business",
            categoryLabel = "Messaging",
            defaultCategory = PriorityCategory.COMMUNICATION,
            backgroundStartArgb = 0xFF061A16L,
            backgroundEndArgb = 0xFF050B0AL,
            accentArgb = 0xFF1DA851L,
            secondaryArgb = 0xFF075E54L
        ),
        AppProfile(
            packageName = INSTAGRAM,
            displayName = "Instagram",
            categoryLabel = "Social",
            defaultCategory = PriorityCategory.COMMUNICATION,
            backgroundStartArgb = 0xFF1F0A22L,
            backgroundEndArgb = 0xFF210C08L,
            accentArgb = 0xFFE1306CL,
            secondaryArgb = 0xFFF77737L
        ),
        AppProfile(
            packageName = TELEGRAM,
            displayName = "Telegram",
            categoryLabel = "Messaging",
            defaultCategory = PriorityCategory.COMMUNICATION,
            backgroundStartArgb = 0xFF071624L,
            backgroundEndArgb = 0xFF060B12L,
            accentArgb = 0xFF29A9EBL,
            secondaryArgb = 0xFF56C2F6L
        ),
        AppProfile(
            packageName = GMAIL,
            displayName = "Gmail",
            categoryLabel = "Email",
            defaultCategory = PriorityCategory.NOTIFICATION,
            backgroundStartArgb = 0xFF1A0B0BL,
            backgroundEndArgb = 0xFF0C0E14L,
            accentArgb = 0xFFEA4335L,
            secondaryArgb = 0xFFFBBC05L
        ),
        AppProfile(
            packageName = GOOGLE_MAPS,
            displayName = "Google Maps",
            categoryLabel = "Navigation",
            defaultCategory = PriorityCategory.NAVIGATION,
            backgroundStartArgb = 0xFF061B16L,
            backgroundEndArgb = 0xFF071522L,
            accentArgb = 0xFF34A853L,
            secondaryArgb = 0xFF4285F4L
        ),
        AppProfile(
            packageName = GOOGLE_CLOCK,
            displayName = "Google Clock",
            categoryLabel = "Timer & Alarm",
            defaultCategory = PriorityCategory.TIMER,
            backgroundStartArgb = 0xFF141122L,
            backgroundEndArgb = 0xFF090A12L,
            accentArgb = 0xFFA8C7FAL,
            secondaryArgb = 0xFFFFB74DL
        ),
        AppProfile(
            packageName = GOOGLE_CALENDAR,
            displayName = "Google Calendar",
            categoryLabel = "Schedule",
            defaultCategory = PriorityCategory.NOTIFICATION,
            backgroundStartArgb = 0xFF091426L,
            backgroundEndArgb = 0xFF080C14L,
            accentArgb = 0xFF4285F4L,
            secondaryArgb = 0xFF7BAAF7L
        ),
        AppProfile(
            packageName = GOOGLE_DIALER,
            displayName = "Phone",
            categoryLabel = "Calls",
            defaultCategory = PriorityCategory.INCOMING_CALL,
            backgroundStartArgb = 0xFF071A14L,
            backgroundEndArgb = 0xFF070C12L,
            accentArgb = 0xFF30D158L,
            secondaryArgb = 0xFF34C759L
        ),
        AppProfile(
            packageName = SYSTEM_BATTERY,
            displayName = "Battery & Charging",
            categoryLabel = "System",
            defaultCategory = PriorityCategory.BATTERY,
            backgroundStartArgb = 0xFF05180EL,
            backgroundEndArgb = 0xFF06080BL,
            accentArgb = 0xFF30D158L,
            secondaryArgb = 0xFF64D2FFL
        ),
        AppProfile(
            packageName = SYSTEM_BLUETOOTH,
            displayName = "Bluetooth",
            categoryLabel = "Connectivity",
            defaultCategory = PriorityCategory.DEVICE,
            backgroundStartArgb = 0xFF081428L,
            backgroundEndArgb = 0xFF070B14L,
            accentArgb = 0xFF0A84FFL,
            secondaryArgb = 0xFF64D2FFL
        ),
        AppProfile(
            packageName = SYSTEM_WIFI,
            displayName = "Wi-Fi",
            categoryLabel = "Connectivity",
            defaultCategory = PriorityCategory.DEVICE,
            backgroundStartArgb = 0xFF081624L,
            backgroundEndArgb = 0xFF070A10L,
            accentArgb = 0xFF38BDF8L,
            secondaryArgb = 0xFF6366F1L
        ),
        AppProfile(
            packageName = SYSTEM_CAMERA,
            displayName = "Camera Indicator",
            categoryLabel = "Privacy",
            defaultCategory = PriorityCategory.DEVICE,
            backgroundStartArgb = 0xFF090A0FL,
            backgroundEndArgb = 0xFF14110CL,
            accentArgb = 0xFF30D158L,
            secondaryArgb = 0xFFFF9F0AL
        )
    )

    private val byPackage: Map<String, AppProfile> = catalog.associateBy { it.packageName } + mapOf(
        AOSP_CLOCK to catalog.first { it.packageName == GOOGLE_CLOCK },
        SAMSUNG_DIALER to catalog.first { it.packageName == GOOGLE_DIALER },
        GOOGLE_CONTACTS to catalog.first { it.packageName == GOOGLE_DIALER },
        GOOGLE_CAMERA to catalog.first { it.packageName == SYSTEM_CAMERA },
        AOSP_CAMERA to catalog.first { it.packageName == SYSTEM_CAMERA },
        SAMSUNG_CAMERA to catalog.first { it.packageName == SYSTEM_CAMERA }
    )

    fun profileFor(packageName: String): AppProfile = byPackage[packageName] ?: defaultProfile

    fun isMediaApp(packageName: String): Boolean {
        return packageName == SPOTIFY ||
            packageName == YOUTUBE_MUSIC ||
            packageName == YOUTUBE ||
            packageName.contains("music", ignoreCase = true) ||
            packageName.contains("spotify", ignoreCase = true) ||
            packageName.contains("podcast", ignoreCase = true)
    }

    fun isCommunicationApp(packageName: String): Boolean {
        return packageName == WHATSAPP ||
            packageName == WHATSAPP_BUSINESS ||
            packageName == INSTAGRAM ||
            packageName == TELEGRAM ||
            packageName.contains("messaging", ignoreCase = true) ||
            packageName.contains("signal", ignoreCase = true) ||
            packageName.contains("discord", ignoreCase = true)
    }

    fun isNavigationApp(packageName: String): Boolean {
        return packageName == GOOGLE_MAPS ||
            packageName.contains("waze", ignoreCase = true) ||
            packageName.contains("maps", ignoreCase = true)
    }

    fun isClockApp(packageName: String): Boolean {
        return packageName == GOOGLE_CLOCK ||
            packageName == AOSP_CLOCK ||
            packageName.contains("deskclock", ignoreCase = true) ||
            packageName.contains("clock", ignoreCase = true)
    }

    fun isDialerApp(packageName: String): Boolean {
        return packageName == GOOGLE_DIALER ||
            packageName == SAMSUNG_DIALER ||
            packageName.contains("dialer", ignoreCase = true) ||
            packageName.contains("telecom", ignoreCase = true) ||
            packageName.contains("incallui", ignoreCase = true)
    }
}
