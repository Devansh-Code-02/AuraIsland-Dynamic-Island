package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.AnimationStyle
import com.auraisland.dynamic.model.AppThemeConfig
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.GestureType
import com.auraisland.dynamic.model.IslandStylePreset
import com.auraisland.dynamic.model.NotificationHistoryEntry
import com.auraisland.dynamic.model.PriorityCategory
import com.auraisland.dynamic.model.SavedPreset

/**
 * Dependency-free compact serializer/deserializer for DataStore preference strings
 * (presets, per-app theme overrides, gestures, priority rules, notification history).
 * Avoids external JSON reflection/plugin requirements and stays 100% JVM unit-testable.
 */
object JsonCodec {
    private const val RECORD_SEP = "\u001E"
    private const val FIELD_SEP = "\u001F"

    private fun enc(value: String): String =
        value.replace("\\", "\\\\")
            .replace(RECORD_SEP, "\\r")
            .replace(FIELD_SEP, "\\f")
            .replace("\n", "\\n")

    private fun dec(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> sb.append('\\')
                    'r' -> sb.append(RECORD_SEP)
                    'f' -> sb.append(FIELD_SEP)
                    'n' -> sb.append('\n')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(c)
                i += 1
            }
        }
        return sb.toString()
    }

    fun encodePriorityOrder(order: List<PriorityCategory>): String =
        order.joinToString(",") { it.name }

    fun decodePriorityOrder(raw: String?): List<PriorityCategory> {
        if (raw.isNullOrBlank()) return PriorityCategory.entries.sortedBy { it.defaultRank }
        val parsed = raw.split(",")
            .mapNotNull { name -> PriorityCategory.entries.firstOrNull { it.name == name.trim() } }
            .distinct()
        val missing = PriorityCategory.entries.filterNot { it in parsed }
        return parsed + missing
    }

    fun encodeGestures(gestures: Map<GestureType, GestureAction>): String =
        gestures.entries.joinToString(RECORD_SEP) { "${it.key.name}$FIELD_SEP${it.value.name}" }

    fun decodeGestures(raw: String?, defaults: Map<GestureType, GestureAction>): Map<GestureType, GestureAction> {
        if (raw.isNullOrBlank()) return defaults
        val result = defaults.toMutableMap()
        raw.split(RECORD_SEP).forEach { entry ->
            val parts = entry.split(FIELD_SEP)
            if (parts.size == 2) {
                val g = GestureType.entries.firstOrNull { it.name == parts[0] }
                val a = GestureAction.entries.firstOrNull { it.name == parts[1] }
                if (g != null && a != null) result[g] = a
            }
        }
        return result
    }

    fun encodeAppThemes(themes: Map<String, AppThemeConfig>): String =
        themes.values.joinToString(RECORD_SEP) { cfg ->
            listOf(
                enc(cfg.packageName),
                cfg.enabled.toString(),
                cfg.useAutoAlbumColors.toString(),
                cfg.hideSensitiveContent.toString(),
                cfg.customBackgroundStartArgb?.toString() ?: "",
                cfg.customBackgroundEndArgb?.toString() ?: "",
                cfg.customAccentArgb?.toString() ?: "",
                cfg.customTextArgb?.toString() ?: "",
                cfg.customGlowEnabled?.toString() ?: ""
            ).joinToString(FIELD_SEP)
        }

    fun decodeAppThemes(raw: String?): Map<String, AppThemeConfig> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = LinkedHashMap<String, AppThemeConfig>()
        raw.split(RECORD_SEP).forEach { record ->
            val p = record.split(FIELD_SEP)
            if (p.size >= 9) {
                val pkg = dec(p[0])
                if (pkg.isNotBlank()) {
                    map[pkg] = AppThemeConfig(
                        packageName = pkg,
                        enabled = p[1].toBooleanStrictOrNull() ?: true,
                        useAutoAlbumColors = p[2].toBooleanStrictOrNull() ?: true,
                        hideSensitiveContent = p[3].toBooleanStrictOrNull() ?: false,
                        customBackgroundStartArgb = p[4].toLongOrNull(),
                        customBackgroundEndArgb = p[5].toLongOrNull(),
                        customAccentArgb = p[6].toLongOrNull(),
                        customTextArgb = p[7].toLongOrNull(),
                        customGlowEnabled = p[8].toBooleanStrictOrNull()
                    )
                }
            }
        }
        return map
    }

    fun encodePresets(presets: List<SavedPreset>): String =
        presets.joinToString(RECORD_SEP) { pr ->
            listOf(
                enc(pr.id),
                enc(pr.name),
                pr.stylePreset.name,
                pr.compactWidthDp.toString(),
                pr.compactHeightDp.toString(),
                pr.cornerRadiusDp.toString(),
                pr.backgroundStartArgb.toString(),
                pr.backgroundEndArgb.toString(),
                pr.accentArgb.toString(),
                pr.transparency.toString(),
                pr.borderWidthDp.toString(),
                pr.edgeGlowEnabled.toString(),
                pr.edgeGlowIntensity.toString(),
                pr.animationStyle.name,
                pr.animationSpeed.toString(),
                pr.textScale.toString(),
                pr.createdAtMs.toString()
            ).joinToString(FIELD_SEP)
        }

    fun decodePresets(raw: String?): List<SavedPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { record ->
            val p = record.split(FIELD_SEP)
            if (p.size < 17) return@mapNotNull null
            val style = IslandStylePreset.entries.firstOrNull { it.name == p[2] } ?: IslandStylePreset.IOS
            val anim = AnimationStyle.entries.firstOrNull { it.name == p[13] } ?: AnimationStyle.SPRING_FLUID
            SavedPreset(
                id = dec(p[0]),
                name = dec(p[1]),
                stylePreset = style,
                compactWidthDp = p[3].toFloatOrNull() ?: 132f,
                compactHeightDp = p[4].toFloatOrNull() ?: 36f,
                cornerRadiusDp = p[5].toFloatOrNull() ?: 30f,
                backgroundStartArgb = p[6].toLongOrNull() ?: 0xFF000000L,
                backgroundEndArgb = p[7].toLongOrNull() ?: 0xFF090B10L,
                accentArgb = p[8].toLongOrNull() ?: 0xFF6C8CFFL,
                transparency = p[9].toFloatOrNull() ?: 0.98f,
                borderWidthDp = p[10].toFloatOrNull() ?: 0.7f,
                edgeGlowEnabled = p[11].toBooleanStrictOrNull() ?: true,
                edgeGlowIntensity = p[12].toFloatOrNull() ?: 0.65f,
                animationStyle = anim,
                animationSpeed = p[14].toFloatOrNull() ?: 1.0f,
                textScale = p[15].toFloatOrNull() ?: 1.0f,
                createdAtMs = p[16].toLongOrNull() ?: 0L
            )
        }
    }

    fun encodeHistory(entries: List<NotificationHistoryEntry>): String =
        entries.joinToString(RECORD_SEP) { e ->
            listOf(
                enc(e.id),
                enc(e.packageName),
                enc(e.appLabel),
                enc(e.title),
                enc(e.preview),
                e.timestampMs.toString(),
                e.category.name
            ).joinToString(FIELD_SEP)
        }

    fun decodeHistory(raw: String?): List<NotificationHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { record ->
            val p = record.split(FIELD_SEP)
            if (p.size < 7) return@mapNotNull null
            NotificationHistoryEntry(
                id = dec(p[0]),
                packageName = dec(p[1]),
                appLabel = dec(p[2]),
                title = dec(p[3]),
                preview = dec(p[4]),
                timestampMs = p[5].toLongOrNull() ?: 0L,
                category = PriorityCategory.entries.firstOrNull { it.name == p[6] }
                    ?: PriorityCategory.NOTIFICATION
            )
        }
    }
}
