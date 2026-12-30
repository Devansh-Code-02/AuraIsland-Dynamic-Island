package com.auraisland.dynamic.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.auraisland.dynamic.engine.JsonCodec
import com.auraisland.dynamic.model.AnimationStyle
import com.auraisland.dynamic.model.AppThemeConfig
import com.auraisland.dynamic.model.FontFamilyChoice
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.GestureType
import com.auraisland.dynamic.model.IslandAlignment
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.IslandStylePreset
import com.auraisland.dynamic.model.NotificationHistoryEntry
import com.auraisland.dynamic.model.PriorityCategory
import com.auraisland.dynamic.model.PrivacySettings
import com.auraisland.dynamic.model.SavedPreset
import com.auraisland.dynamic.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.auraDataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_island_settings")

/**
 * Persistent settings, presets, per-app theme overrides, and opt-in notification history
 * backed by AndroidX DataStore Preferences.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val STYLE_PRESET = stringPreferencesKey("style_preset")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_APP_THEMING = booleanPreferencesKey("auto_app_theming")
        val AUTO_ALBUM_ART = booleanPreferencesKey("auto_album_art")
        val ALWAYS_ON_COMPACT = booleanPreferencesKey("always_on_compact")

        val COMPACT_WIDTH = floatPreferencesKey("compact_width_dp")
        val COMPACT_HEIGHT = floatPreferencesKey("compact_height_dp")
        val EXPANDED_WIDTH = floatPreferencesKey("expanded_width_dp")
        val EXPANDED_HEIGHT = floatPreferencesKey("expanded_height_dp")
        val FULL_WIDTH = floatPreferencesKey("full_width_dp")
        val FULL_HEIGHT = floatPreferencesKey("full_height_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val ALIGNMENT = stringPreferencesKey("alignment")
        val FREE_POSITION = booleanPreferencesKey("free_position_enabled")
        val POS_X_FRAC = floatPreferencesKey("position_x_fraction")
        val POS_Y_FRAC = floatPreferencesKey("position_y_fraction")
        val VERTICAL_PILLAR = booleanPreferencesKey("is_vertical_pillar")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val ADAPT_CUTOUT = booleanPreferencesKey("adapt_cutout")
        val SHOW_LANDSCAPE = booleanPreferencesKey("show_landscape")
        val LANDSCAPE_SCALE = floatPreferencesKey("landscape_scale")

        val BG_START = longPreferencesKey("bg_start_argb")
        val BG_END = longPreferencesKey("bg_end_argb")
        val ACCENT = longPreferencesKey("accent_argb")
        val TRANSPARENCY = floatPreferencesKey("transparency")
        val BORDER_WIDTH = floatPreferencesKey("border_width_dp")
        val BORDER_COLOR = longPreferencesKey("border_color_argb")
        val SHADOW_ELEVATION = floatPreferencesKey("shadow_elevation_dp")
        val EDGE_GLOW = booleanPreferencesKey("edge_glow")
        val EDGE_GLOW_INTENSITY = floatPreferencesKey("edge_glow_intensity")

        val FONT_FAMILY = stringPreferencesKey("font_family")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val ICON_SIZE = floatPreferencesKey("icon_size_dp")
        val ARTWORK_SIZE = floatPreferencesKey("artwork_size_dp")
        val H_PADDING = floatPreferencesKey("h_padding_dp")
        val V_PADDING = floatPreferencesKey("v_padding_dp")
        val ITEM_SPACING = floatPreferencesKey("item_spacing_dp")

        val ANIM_STYLE = stringPreferencesKey("anim_style")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val EXPAND_MS = intPreferencesKey("expand_ms")
        val COLLAPSE_MS = intPreferencesKey("collapse_ms")
        val SOUND_REACTIVE = booleanPreferencesKey("sound_reactive")
        val ANIMATED_ARTWORK = booleanPreferencesKey("animated_artwork")
        val HAPTICS = booleanPreferencesKey("haptics")

        val ENABLE_MEDIA = booleanPreferencesKey("enable_media")
        val ENABLE_CALLS = booleanPreferencesKey("enable_calls")
        val ENABLE_NAV = booleanPreferencesKey("enable_nav")
        val ENABLE_TIMERS = booleanPreferencesKey("enable_timers")
        val ENABLE_BATTERY = booleanPreferencesKey("enable_battery")
        val ENABLE_BT = booleanPreferencesKey("enable_bt")
        val ENABLE_WIFI = booleanPreferencesKey("enable_wifi")
        val ENABLE_CAMERA = booleanPreferencesKey("enable_camera")
        val ENABLE_DOWNLOADS = booleanPreferencesKey("enable_downloads")
        val ENABLE_NOTIFICATIONS = booleanPreferencesKey("enable_notifications")

        val NOTIF_TTL_SEC = intPreferencesKey("notif_ttl_sec")
        val BATTERY_TTL_SEC = intPreferencesKey("battery_ttl_sec")

        val PRIVACY_HIDE_PREVIEW = booleanPreferencesKey("privacy_hide_preview")
        val PRIVACY_HIDE_LOCK = booleanPreferencesKey("privacy_hide_lock")
        val PRIVACY_SAVE_HISTORY = booleanPreferencesKey("privacy_save_history")
        val PRIVACY_EXCLUDED_PKGS = stringSetPreferencesKey("privacy_excluded_pkgs")

        val PRIORITY_ORDER = stringPreferencesKey("priority_order")
        val GESTURES = stringPreferencesKey("gestures")
        val APP_THEMES = stringPreferencesKey("app_themes")
        val SAVED_PRESETS = stringPreferencesKey("saved_presets")
        val BATTERY_THROTTLE = booleanPreferencesKey("battery_throttle")
        val NOTIFICATION_HISTORY = stringPreferencesKey("notification_history")
    }

    val settingsFlow: Flow<IslandSettings> = context.auraDataStore.data.map { prefs ->
        val d = IslandSettings()
        IslandSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: d.masterEnabled,
            stylePreset = prefs[Keys.STYLE_PRESET]?.let { n ->
                IslandStylePreset.entries.firstOrNull { it.name == n }
            } ?: d.stylePreset,
            themeMode = prefs[Keys.THEME_MODE]?.let { n ->
                ThemeMode.entries.firstOrNull { it.name == n }
            } ?: d.themeMode,
            autoAppTheming = prefs[Keys.AUTO_APP_THEMING] ?: d.autoAppTheming,
            autoAlbumArtColors = prefs[Keys.AUTO_ALBUM_ART] ?: d.autoAlbumArtColors,
            alwaysOnCompact = prefs[Keys.ALWAYS_ON_COMPACT] ?: d.alwaysOnCompact,
            compactWidthDp = prefs[Keys.COMPACT_WIDTH] ?: d.compactWidthDp,
            compactHeightDp = prefs[Keys.COMPACT_HEIGHT] ?: d.compactHeightDp,
            expandedWidthDp = prefs[Keys.EXPANDED_WIDTH] ?: d.expandedWidthDp,
            expandedHeightDp = prefs[Keys.EXPANDED_HEIGHT] ?: d.expandedHeightDp,
            fullWidthDp = prefs[Keys.FULL_WIDTH] ?: d.fullWidthDp,
            fullHeightDp = prefs[Keys.FULL_HEIGHT] ?: d.fullHeightDp,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: d.cornerRadiusDp,
            alignment = prefs[Keys.ALIGNMENT]?.let { n ->
                IslandAlignment.entries.firstOrNull { it.name == n }
            } ?: d.alignment,
            freePositionEnabled = prefs[Keys.FREE_POSITION] ?: d.freePositionEnabled,
            positionXFraction = prefs[Keys.POS_X_FRAC] ?: d.positionXFraction,
            positionYFraction = prefs[Keys.POS_Y_FRAC] ?: d.positionYFraction,
            isVerticalPillar = prefs[Keys.VERTICAL_PILLAR] ?: d.isVerticalPillar,
            offsetXDp = prefs[Keys.OFFSET_X] ?: d.offsetXDp,
            offsetYDp = prefs[Keys.OFFSET_Y] ?: d.offsetYDp,
            adaptToCutout = prefs[Keys.ADAPT_CUTOUT] ?: d.adaptToCutout,
            showInLandscape = prefs[Keys.SHOW_LANDSCAPE] ?: d.showInLandscape,
            landscapeScale = prefs[Keys.LANDSCAPE_SCALE] ?: d.landscapeScale,
            backgroundStartArgb = prefs[Keys.BG_START] ?: d.backgroundStartArgb,
            backgroundEndArgb = prefs[Keys.BG_END] ?: d.backgroundEndArgb,
            accentArgb = prefs[Keys.ACCENT] ?: d.accentArgb,
            transparency = prefs[Keys.TRANSPARENCY] ?: d.transparency,
            borderWidthDp = prefs[Keys.BORDER_WIDTH] ?: d.borderWidthDp,
            borderColorArgb = prefs[Keys.BORDER_COLOR] ?: d.borderColorArgb,
            shadowElevationDp = prefs[Keys.SHADOW_ELEVATION] ?: d.shadowElevationDp,
            edgeGlowEnabled = prefs[Keys.EDGE_GLOW] ?: d.edgeGlowEnabled,
            edgeGlowIntensity = prefs[Keys.EDGE_GLOW_INTENSITY] ?: d.edgeGlowIntensity,
            fontFamily = prefs[Keys.FONT_FAMILY]?.let { n ->
                FontFamilyChoice.entries.firstOrNull { it.name == n }
            } ?: d.fontFamily,
            textScale = prefs[Keys.TEXT_SCALE] ?: d.textScale,
            iconSizeDp = prefs[Keys.ICON_SIZE] ?: d.iconSizeDp,
            artworkSizeDp = prefs[Keys.ARTWORK_SIZE] ?: d.artworkSizeDp,
            horizontalPaddingDp = prefs[Keys.H_PADDING] ?: d.horizontalPaddingDp,
            verticalPaddingDp = prefs[Keys.V_PADDING] ?: d.verticalPaddingDp,
            itemSpacingDp = prefs[Keys.ITEM_SPACING] ?: d.itemSpacingDp,
            animationStyle = prefs[Keys.ANIM_STYLE]?.let { n ->
                AnimationStyle.entries.firstOrNull { it.name == n }
            } ?: d.animationStyle,
            animationSpeed = prefs[Keys.ANIM_SPEED] ?: d.animationSpeed,
            expandDurationMs = prefs[Keys.EXPAND_MS] ?: d.expandDurationMs,
            collapseDurationMs = prefs[Keys.COLLAPSE_MS] ?: d.collapseDurationMs,
            soundReactiveEnabled = prefs[Keys.SOUND_REACTIVE] ?: d.soundReactiveEnabled,
            animatedArtworkEnabled = prefs[Keys.ANIMATED_ARTWORK] ?: d.animatedArtworkEnabled,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: d.hapticsEnabled,
            enableMedia = prefs[Keys.ENABLE_MEDIA] ?: d.enableMedia,
            enableCalls = prefs[Keys.ENABLE_CALLS] ?: d.enableCalls,
            enableNavigation = prefs[Keys.ENABLE_NAV] ?: d.enableNavigation,
            enableTimers = prefs[Keys.ENABLE_TIMERS] ?: d.enableTimers,
            enableBattery = prefs[Keys.ENABLE_BATTERY] ?: d.enableBattery,
            enableBluetooth = prefs[Keys.ENABLE_BT] ?: d.enableBluetooth,
            enableWifi = prefs[Keys.ENABLE_WIFI] ?: d.enableWifi,
            enableCameraIndicator = prefs[Keys.ENABLE_CAMERA] ?: d.enableCameraIndicator,
            enableDownloads = prefs[Keys.ENABLE_DOWNLOADS] ?: d.enableDownloads,
            enableNotifications = prefs[Keys.ENABLE_NOTIFICATIONS] ?: d.enableNotifications,
            notificationAutoDismissSec = prefs[Keys.NOTIF_TTL_SEC] ?: d.notificationAutoDismissSec,
            batteryAlertAutoDismissSec = prefs[Keys.BATTERY_TTL_SEC] ?: d.batteryAlertAutoDismissSec,
            privacy = PrivacySettings(
                hideMessagePreview = prefs[Keys.PRIVACY_HIDE_PREVIEW] ?: d.privacy.hideMessagePreview,
                hideOnLockScreen = prefs[Keys.PRIVACY_HIDE_LOCK] ?: d.privacy.hideOnLockScreen,
                saveNotificationHistory = prefs[Keys.PRIVACY_SAVE_HISTORY] ?: d.privacy.saveNotificationHistory,
                excludedPackages = prefs[Keys.PRIVACY_EXCLUDED_PKGS] ?: d.privacy.excludedPackages
            ),
            priorityOrder = JsonCodec.decodePriorityOrder(prefs[Keys.PRIORITY_ORDER]),
            gestures = JsonCodec.decodeGestures(prefs[Keys.GESTURES], IslandSettings.defaultGestures()),
            appThemes = JsonCodec.decodeAppThemes(prefs[Keys.APP_THEMES]),
            savedPresets = JsonCodec.decodePresets(prefs[Keys.SAVED_PRESETS]),
            batterySaverThrottle = prefs[Keys.BATTERY_THROTTLE] ?: d.batterySaverThrottle
        )
    }

    val historyFlow: Flow<List<NotificationHistoryEntry>> = context.auraDataStore.data.map { prefs ->
        JsonCodec.decodeHistory(prefs[Keys.NOTIFICATION_HISTORY])
    }

    suspend fun update(transform: (IslandSettings) -> IslandSettings) {
        var latest = IslandSettings()
        context.auraDataStore.edit { prefs ->
            val current = readFromPrefs(prefs)
            val next = transform(current)
            latest = next
            writeToPrefs(prefs, next)
        }
        IslandEventBus.updateSettings(latest)
    }

    suspend fun applyStylePreset(preset: IslandStylePreset) {
        update { s ->
            val (bgStart, bgEnd, accent) = when (preset) {
                IslandStylePreset.IOS -> Triple(0xFF000000L, 0xFF050608L, 0xFF6C8CFFL)
                IslandStylePreset.HYPER_OS -> Triple(0xFF0D1018L, 0xFF171D2BL, 0xFF5EA8FFL)
                IslandStylePreset.COLOR_OS -> Triple(0xFF08141CL, 0xFF0C1F2AL, 0xFF38BDF8L)
                IslandStylePreset.AMOLED -> Triple(0xFF000000L, 0xFF000000L, 0xFFFFFFFFL)
                IslandStylePreset.GLASS -> Triple(0xFF181D2AL, 0xFF252D40L, 0xFFA5B4FCL)
                IslandStylePreset.TRANSPARENT -> Triple(0xFF0A0D14L, 0xFF0A0D14L, 0xFF60A5FAL)
                IslandStylePreset.MINIMAL -> Triple(0xFF0A0A0CL, 0xFF121216L, 0xFFD4D4D8L)
            }
            s.copy(
                stylePreset = preset,
                cornerRadiusDp = preset.defaultCornerRadiusDp,
                transparency = preset.defaultTransparency,
                borderWidthDp = preset.defaultBorderWidthDp,
                shadowElevationDp = preset.defaultShadowElevationDp,
                edgeGlowEnabled = preset.defaultGlowEnabled,
                animationSpeed = preset.defaultAnimationSpeed,
                backgroundStartArgb = bgStart,
                backgroundEndArgb = bgEnd,
                accentArgb = accent
            )
        }
    }

    suspend fun saveCustomPreset(name: String) {
        update { s ->
            val preset = SavedPreset(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifBlank { "Preset ${s.savedPresets.size + 1}" },
                stylePreset = s.stylePreset,
                compactWidthDp = s.compactWidthDp,
                compactHeightDp = s.compactHeightDp,
                cornerRadiusDp = s.cornerRadiusDp,
                backgroundStartArgb = s.backgroundStartArgb,
                backgroundEndArgb = s.backgroundEndArgb,
                accentArgb = s.accentArgb,
                transparency = s.transparency,
                borderWidthDp = s.borderWidthDp,
                edgeGlowEnabled = s.edgeGlowEnabled,
                edgeGlowIntensity = s.edgeGlowIntensity,
                animationStyle = s.animationStyle,
                animationSpeed = s.animationSpeed,
                textScale = s.textScale
            )
            s.copy(savedPresets = listOf(preset) + s.savedPresets.take(19))
        }
    }

    suspend fun applySavedPreset(preset: SavedPreset) {
        update { s ->
            s.copy(
                stylePreset = preset.stylePreset,
                compactWidthDp = preset.compactWidthDp,
                compactHeightDp = preset.compactHeightDp,
                cornerRadiusDp = preset.cornerRadiusDp,
                backgroundStartArgb = preset.backgroundStartArgb,
                backgroundEndArgb = preset.backgroundEndArgb,
                accentArgb = preset.accentArgb,
                transparency = preset.transparency,
                borderWidthDp = preset.borderWidthDp,
                edgeGlowEnabled = preset.edgeGlowEnabled,
                edgeGlowIntensity = preset.edgeGlowIntensity,
                animationStyle = preset.animationStyle,
                animationSpeed = preset.animationSpeed,
                textScale = preset.textScale
            )
        }
    }

    suspend fun deleteSavedPreset(id: String) {
        update { s -> s.copy(savedPresets = s.savedPresets.filterNot { it.id == id }) }
    }

    suspend fun updateAppTheme(config: AppThemeConfig) {
        update { s -> s.copy(appThemes = s.appThemes + (config.packageName to config)) }
    }

    suspend fun updateGesture(gesture: GestureType, action: GestureAction) {
        update { s -> s.copy(gestures = s.gestures + (gesture to action)) }
    }

    suspend fun updatePriorityOrder(order: List<PriorityCategory>) {
        update { s -> s.copy(priorityOrder = order) }
    }

    suspend fun recordHistoryEntry(entry: NotificationHistoryEntry, limit: Int = 60) {
        context.auraDataStore.edit { prefs ->
            val enabled = prefs[Keys.PRIVACY_SAVE_HISTORY] ?: false
            if (!enabled) return@edit
            val current = JsonCodec.decodeHistory(prefs[Keys.NOTIFICATION_HISTORY])
            val updated = (listOf(entry) + current.filterNot { it.id == entry.id }).take(limit)
            prefs[Keys.NOTIFICATION_HISTORY] = JsonCodec.encodeHistory(updated)
        }
    }

    suspend fun clearHistory() {
        context.auraDataStore.edit { prefs ->
            prefs.remove(Keys.NOTIFICATION_HISTORY)
        }
    }

    suspend fun resetToDefaults() {
        val defaults = IslandSettings()
        context.auraDataStore.edit { prefs ->
            prefs.clear()
            writeToPrefs(prefs, defaults)
        }
        IslandEventBus.updateSettings(defaults)
    }

    private fun readFromPrefs(prefs: Preferences): IslandSettings {
        val d = IslandSettings()
        return IslandSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: d.masterEnabled,
            stylePreset = prefs[Keys.STYLE_PRESET]?.let { n ->
                IslandStylePreset.entries.firstOrNull { it.name == n }
            } ?: d.stylePreset,
            themeMode = prefs[Keys.THEME_MODE]?.let { n ->
                ThemeMode.entries.firstOrNull { it.name == n }
            } ?: d.themeMode,
            autoAppTheming = prefs[Keys.AUTO_APP_THEMING] ?: d.autoAppTheming,
            autoAlbumArtColors = prefs[Keys.AUTO_ALBUM_ART] ?: d.autoAlbumArtColors,
            alwaysOnCompact = prefs[Keys.ALWAYS_ON_COMPACT] ?: d.alwaysOnCompact,
            compactWidthDp = prefs[Keys.COMPACT_WIDTH] ?: d.compactWidthDp,
            compactHeightDp = prefs[Keys.COMPACT_HEIGHT] ?: d.compactHeightDp,
            expandedWidthDp = prefs[Keys.EXPANDED_WIDTH] ?: d.expandedWidthDp,
            expandedHeightDp = prefs[Keys.EXPANDED_HEIGHT] ?: d.expandedHeightDp,
            fullWidthDp = prefs[Keys.FULL_WIDTH] ?: d.fullWidthDp,
            fullHeightDp = prefs[Keys.FULL_HEIGHT] ?: d.fullHeightDp,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: d.cornerRadiusDp,
            alignment = prefs[Keys.ALIGNMENT]?.let { n ->
                IslandAlignment.entries.firstOrNull { it.name == n }
            } ?: d.alignment,
            freePositionEnabled = prefs[Keys.FREE_POSITION] ?: d.freePositionEnabled,
            positionXFraction = prefs[Keys.POS_X_FRAC] ?: d.positionXFraction,
            positionYFraction = prefs[Keys.POS_Y_FRAC] ?: d.positionYFraction,
            isVerticalPillar = prefs[Keys.VERTICAL_PILLAR] ?: d.isVerticalPillar,
            offsetXDp = prefs[Keys.OFFSET_X] ?: d.offsetXDp,
            offsetYDp = prefs[Keys.OFFSET_Y] ?: d.offsetYDp,
            adaptToCutout = prefs[Keys.ADAPT_CUTOUT] ?: d.adaptToCutout,
            showInLandscape = prefs[Keys.SHOW_LANDSCAPE] ?: d.showInLandscape,
            landscapeScale = prefs[Keys.LANDSCAPE_SCALE] ?: d.landscapeScale,
            backgroundStartArgb = prefs[Keys.BG_START] ?: d.backgroundStartArgb,
            backgroundEndArgb = prefs[Keys.BG_END] ?: d.backgroundEndArgb,
            accentArgb = prefs[Keys.ACCENT] ?: d.accentArgb,
            transparency = prefs[Keys.TRANSPARENCY] ?: d.transparency,
            borderWidthDp = prefs[Keys.BORDER_WIDTH] ?: d.borderWidthDp,
            borderColorArgb = prefs[Keys.BORDER_COLOR] ?: d.borderColorArgb,
            shadowElevationDp = prefs[Keys.SHADOW_ELEVATION] ?: d.shadowElevationDp,
            edgeGlowEnabled = prefs[Keys.EDGE_GLOW] ?: d.edgeGlowEnabled,
            edgeGlowIntensity = prefs[Keys.EDGE_GLOW_INTENSITY] ?: d.edgeGlowIntensity,
            fontFamily = prefs[Keys.FONT_FAMILY]?.let { n ->
                FontFamilyChoice.entries.firstOrNull { it.name == n }
            } ?: d.fontFamily,
            textScale = prefs[Keys.TEXT_SCALE] ?: d.textScale,
            iconSizeDp = prefs[Keys.ICON_SIZE] ?: d.iconSizeDp,
            artworkSizeDp = prefs[Keys.ARTWORK_SIZE] ?: d.artworkSizeDp,
            horizontalPaddingDp = prefs[Keys.H_PADDING] ?: d.horizontalPaddingDp,
            verticalPaddingDp = prefs[Keys.V_PADDING] ?: d.verticalPaddingDp,
            itemSpacingDp = prefs[Keys.ITEM_SPACING] ?: d.itemSpacingDp,
            animationStyle = prefs[Keys.ANIM_STYLE]?.let { n ->
                AnimationStyle.entries.firstOrNull { it.name == n }
            } ?: d.animationStyle,
            animationSpeed = prefs[Keys.ANIM_SPEED] ?: d.animationSpeed,
            expandDurationMs = prefs[Keys.EXPAND_MS] ?: d.expandDurationMs,
            collapseDurationMs = prefs[Keys.COLLAPSE_MS] ?: d.collapseDurationMs,
            soundReactiveEnabled = prefs[Keys.SOUND_REACTIVE] ?: d.soundReactiveEnabled,
            animatedArtworkEnabled = prefs[Keys.ANIMATED_ARTWORK] ?: d.animatedArtworkEnabled,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: d.hapticsEnabled,
            enableMedia = prefs[Keys.ENABLE_MEDIA] ?: d.enableMedia,
            enableCalls = prefs[Keys.ENABLE_CALLS] ?: d.enableCalls,
            enableNavigation = prefs[Keys.ENABLE_NAV] ?: d.enableNavigation,
            enableTimers = prefs[Keys.ENABLE_TIMERS] ?: d.enableTimers,
            enableBattery = prefs[Keys.ENABLE_BATTERY] ?: d.enableBattery,
            enableBluetooth = prefs[Keys.ENABLE_BT] ?: d.enableBluetooth,
            enableWifi = prefs[Keys.ENABLE_WIFI] ?: d.enableWifi,
            enableCameraIndicator = prefs[Keys.ENABLE_CAMERA] ?: d.enableCameraIndicator,
            enableDownloads = prefs[Keys.ENABLE_DOWNLOADS] ?: d.enableDownloads,
            enableNotifications = prefs[Keys.ENABLE_NOTIFICATIONS] ?: d.enableNotifications,
            notificationAutoDismissSec = prefs[Keys.NOTIF_TTL_SEC] ?: d.notificationAutoDismissSec,
            batteryAlertAutoDismissSec = prefs[Keys.BATTERY_TTL_SEC] ?: d.batteryAlertAutoDismissSec,
            privacy = PrivacySettings(
                hideMessagePreview = prefs[Keys.PRIVACY_HIDE_PREVIEW] ?: d.privacy.hideMessagePreview,
                hideOnLockScreen = prefs[Keys.PRIVACY_HIDE_LOCK] ?: d.privacy.hideOnLockScreen,
                saveNotificationHistory = prefs[Keys.PRIVACY_SAVE_HISTORY] ?: d.privacy.saveNotificationHistory,
                excludedPackages = prefs[Keys.PRIVACY_EXCLUDED_PKGS] ?: d.privacy.excludedPackages
            ),
            priorityOrder = JsonCodec.decodePriorityOrder(prefs[Keys.PRIORITY_ORDER]),
            gestures = JsonCodec.decodeGestures(prefs[Keys.GESTURES], IslandSettings.defaultGestures()),
            appThemes = JsonCodec.decodeAppThemes(prefs[Keys.APP_THEMES]),
            savedPresets = JsonCodec.decodePresets(prefs[Keys.SAVED_PRESETS]),
            batterySaverThrottle = prefs[Keys.BATTERY_THROTTLE] ?: d.batterySaverThrottle
        )
    }

    private fun writeToPrefs(prefs: androidx.datastore.preferences.core.MutablePreferences, s: IslandSettings) {
        prefs[Keys.MASTER_ENABLED] = s.masterEnabled
        prefs[Keys.STYLE_PRESET] = s.stylePreset.name
        prefs[Keys.THEME_MODE] = s.themeMode.name
        prefs[Keys.AUTO_APP_THEMING] = s.autoAppTheming
        prefs[Keys.AUTO_ALBUM_ART] = s.autoAlbumArtColors
        prefs[Keys.ALWAYS_ON_COMPACT] = s.alwaysOnCompact
        prefs[Keys.COMPACT_WIDTH] = s.compactWidthDp
        prefs[Keys.COMPACT_HEIGHT] = s.compactHeightDp
        prefs[Keys.EXPANDED_WIDTH] = s.expandedWidthDp
        prefs[Keys.EXPANDED_HEIGHT] = s.expandedHeightDp
        prefs[Keys.FULL_WIDTH] = s.fullWidthDp
        prefs[Keys.FULL_HEIGHT] = s.fullHeightDp
        prefs[Keys.CORNER_RADIUS] = s.cornerRadiusDp
        prefs[Keys.ALIGNMENT] = s.alignment.name
        prefs[Keys.FREE_POSITION] = s.freePositionEnabled
        prefs[Keys.POS_X_FRAC] = s.positionXFraction
        prefs[Keys.POS_Y_FRAC] = s.positionYFraction
        prefs[Keys.VERTICAL_PILLAR] = s.isVerticalPillar
        prefs[Keys.OFFSET_X] = s.offsetXDp
        prefs[Keys.OFFSET_Y] = s.offsetYDp
        prefs[Keys.ADAPT_CUTOUT] = s.adaptToCutout
        prefs[Keys.SHOW_LANDSCAPE] = s.showInLandscape
        prefs[Keys.LANDSCAPE_SCALE] = s.landscapeScale
        prefs[Keys.BG_START] = s.backgroundStartArgb
        prefs[Keys.BG_END] = s.backgroundEndArgb
        prefs[Keys.ACCENT] = s.accentArgb
        prefs[Keys.TRANSPARENCY] = s.transparency
        prefs[Keys.BORDER_WIDTH] = s.borderWidthDp
        prefs[Keys.BORDER_COLOR] = s.borderColorArgb
        prefs[Keys.SHADOW_ELEVATION] = s.shadowElevationDp
        prefs[Keys.EDGE_GLOW] = s.edgeGlowEnabled
        prefs[Keys.EDGE_GLOW_INTENSITY] = s.edgeGlowIntensity
        prefs[Keys.FONT_FAMILY] = s.fontFamily.name
        prefs[Keys.TEXT_SCALE] = s.textScale
        prefs[Keys.ICON_SIZE] = s.iconSizeDp
        prefs[Keys.ARTWORK_SIZE] = s.artworkSizeDp
        prefs[Keys.H_PADDING] = s.horizontalPaddingDp
        prefs[Keys.V_PADDING] = s.verticalPaddingDp
        prefs[Keys.ITEM_SPACING] = s.itemSpacingDp
        prefs[Keys.ANIM_STYLE] = s.animationStyle.name
        prefs[Keys.ANIM_SPEED] = s.animationSpeed
        prefs[Keys.EXPAND_MS] = s.expandDurationMs
        prefs[Keys.COLLAPSE_MS] = s.collapseDurationMs
        prefs[Keys.SOUND_REACTIVE] = s.soundReactiveEnabled
        prefs[Keys.ANIMATED_ARTWORK] = s.animatedArtworkEnabled
        prefs[Keys.HAPTICS] = s.hapticsEnabled
        prefs[Keys.ENABLE_MEDIA] = s.enableMedia
        prefs[Keys.ENABLE_CALLS] = s.enableCalls
        prefs[Keys.ENABLE_NAV] = s.enableNavigation
        prefs[Keys.ENABLE_TIMERS] = s.enableTimers
        prefs[Keys.ENABLE_BATTERY] = s.enableBattery
        prefs[Keys.ENABLE_BT] = s.enableBluetooth
        prefs[Keys.ENABLE_WIFI] = s.enableWifi
        prefs[Keys.ENABLE_CAMERA] = s.enableCameraIndicator
        prefs[Keys.ENABLE_DOWNLOADS] = s.enableDownloads
        prefs[Keys.ENABLE_NOTIFICATIONS] = s.enableNotifications
        prefs[Keys.NOTIF_TTL_SEC] = s.notificationAutoDismissSec
        prefs[Keys.BATTERY_TTL_SEC] = s.batteryAlertAutoDismissSec
        prefs[Keys.PRIVACY_HIDE_PREVIEW] = s.privacy.hideMessagePreview
        prefs[Keys.PRIVACY_HIDE_LOCK] = s.privacy.hideOnLockScreen
        prefs[Keys.PRIVACY_SAVE_HISTORY] = s.privacy.saveNotificationHistory
        prefs[Keys.PRIVACY_EXCLUDED_PKGS] = s.privacy.excludedPackages
        prefs[Keys.PRIORITY_ORDER] = JsonCodec.encodePriorityOrder(s.priorityOrder)
        prefs[Keys.GESTURES] = JsonCodec.encodeGestures(s.gestures)
        prefs[Keys.APP_THEMES] = JsonCodec.encodeAppThemes(s.appThemes)
        prefs[Keys.SAVED_PRESETS] = JsonCodec.encodePresets(s.savedPresets)
        prefs[Keys.BATTERY_THROTTLE] = s.batterySaverThrottle
    }
}
