package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.AppThemeConfig
import com.auraisland.dynamic.model.ExtractedPalette
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.SupportedApps
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Resolves the active Dynamic Island color palette from:
 * 1. Per-app user customization overrides (highest priority)
 * 2. Album artwork extracted palette (for Spotify / YouTube Music / media when enabled)
 * 3. Automatic app-based signature theme
 * 4. Global Dynamic Island style preset colors
 */
class DynamicThemeEngine {

    fun resolvePalette(
        activity: IslandActivity?,
        settings: IslandSettings
    ): ExtractedPalette {
        val globalDefault = ExtractedPalette(
            dominantArgb = settings.backgroundStartArgb,
            accentArgb = settings.accentArgb,
            secondaryArgb = blendArgb(settings.accentArgb, 0xFFFFFFFFL, 0.25f),
            backgroundStartArgb = settings.backgroundStartArgb,
            backgroundEndArgb = settings.backgroundEndArgb,
            onBackgroundArgb = contrastTextColor(settings.backgroundStartArgb)
        )

        if (activity == null) return globalDefault

        val appOverride: AppThemeConfig? = settings.appThemes[activity.packageName]
        val appProfile = SupportedApps.profileFor(activity.packageName)

        // Start from auto app profile or global default
        var base = if (settings.autoAppTheming) {
            ExtractedPalette(
                dominantArgb = appProfile.backgroundStartArgb,
                accentArgb = appProfile.accentArgb,
                secondaryArgb = appProfile.secondaryArgb,
                backgroundStartArgb = appProfile.backgroundStartArgb,
                backgroundEndArgb = appProfile.backgroundEndArgb,
                onBackgroundArgb = contrastTextColor(appProfile.backgroundStartArgb)
            )
        } else {
            globalDefault
        }

        // Dynamic battery state tinting
        if (activity is IslandActivity.Battery && settings.autoAppTheming) {
            val accent = when (activity.state) {
                IslandActivity.BatteryAlertState.LOW_BATTERY -> 0xFFFF453AL
                IslandActivity.BatteryAlertState.BATTERY_SAVER -> 0xFFFF9F0AL
                IslandActivity.BatteryAlertState.FULL -> 0xFF34C759L
                IslandActivity.BatteryAlertState.CHARGING -> 0xFF30D158L
                IslandActivity.BatteryAlertState.UNPLUGGED -> 0xFF8E8E93L
            }
            base = base.copy(
                accentArgb = accent,
                secondaryArgb = blendArgb(accent, 0xFFFFFFFFL, 0.30f),
                backgroundStartArgb = darkenArgb(accent, 0.88f),
                backgroundEndArgb = 0xFF06070AL
            )
        }

        // Dynamic call state tinting
        if (activity is IslandActivity.Call && settings.autoAppTheming) {
            val accent = when (activity.state) {
                IslandActivity.CallState.INCOMING -> 0xFF30D158L
                IslandActivity.CallState.ONGOING -> 0xFF32D74BL
                IslandActivity.CallState.MISSED -> 0xFFFF453AL
            }
            base = base.copy(
                accentArgb = accent,
                backgroundStartArgb = darkenArgb(accent, 0.86f),
                backgroundEndArgb = 0xFF06080CL
            )
        }

        // Album artwork dynamic gradient (Spotify, YT Music, etc.)
        val allowArtColors = settings.autoAlbumArtColors && (appOverride?.useAutoAlbumColors ?: true)
        if (activity is IslandActivity.Music && allowArtColors && activity.palette != null) {
            base = activity.palette
        }

        // Per-app explicit user overrides
        if (appOverride != null) {
            val bgStart = appOverride.customBackgroundStartArgb ?: base.backgroundStartArgb
            val bgEnd = appOverride.customBackgroundEndArgb ?: base.backgroundEndArgb
            val accent = appOverride.customAccentArgb ?: base.accentArgb
            val text = appOverride.customTextArgb ?: contrastTextColor(bgStart)
            base = base.copy(
                dominantArgb = bgStart,
                accentArgb = accent,
                secondaryArgb = blendArgb(accent, 0xFFFFFFFFL, 0.28f),
                backgroundStartArgb = bgStart,
                backgroundEndArgb = bgEnd,
                onBackgroundArgb = text
            )
        }

        return base
    }

    /**
     * Pure Kotlin dominant-color extractor from ARGB pixel samples (works both on Android
     * as a fallback and in pure JVM unit tests without Bitmap dependencies).
     */
    fun extractFromPixels(pixels: IntArray, fallbackAccentArgb: Long = 0xFF1DB954L): ExtractedPalette {
        if (pixels.isEmpty()) {
            return paletteFromSeed(fallbackAccentArgb)
        }

        // Quantize RGB into 12-bit buckets (4 bits per channel) for fast low-memory clustering
        val counts = HashMap<Int, Int>(256)
        val rSums = HashMap<Int, Long>(256)
        val gSums = HashMap<Int, Long>(256)
        val bSums = HashMap<Int, Long>(256)

        val step = max(1, pixels.size / 1024)
        var i = 0
        while (i < pixels.size) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a >= 128) {
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val bucket = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
                counts[bucket] = (counts[bucket] ?: 0) + 1
                rSums[bucket] = (rSums[bucket] ?: 0L) + r
                gSums[bucket] = (gSums[bucket] ?: 0L) + g
                bSums[bucket] = (bSums[bucket] ?: 0L) + b
            }
            i += step
        }

        if (counts.isEmpty()) return paletteFromSeed(fallbackAccentArgb)

        val clusters = counts.entries
            .sortedByDescending { it.value }
            .take(12)
            .map { (bucket, count) ->
                val r = (rSums[bucket]!! / count).toInt().coerceIn(0, 255)
                val g = (gSums[bucket]!! / count).toInt().coerceIn(0, 255)
                val b = (bSums[bucket]!! / count).toInt().coerceIn(0, 255)
                val argb = 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
                Triple(argb, saturation(r, g, b), count)
            }

        val dominant = clusters.first().first
        // Prefer the most vibrant sufficiently-represented color for accent
        val vibrant = clusters
            .filter { it.second >= 0.25f }
            .maxByOrNull { it.second * (0.4f + it.third.toFloat() / clusters.first().third.coerceAtLeast(1)) }
            ?.first ?: fallbackAccentArgb

        val secondary = clusters
            .firstOrNull { it.first != vibrant && colorDistance(it.first, vibrant) > 65f }
            ?.first ?: blendArgb(vibrant, 0xFFFFFFFFL, 0.28f)

        val bgStart = darkenArgb(dominant, 0.78f)
        val bgEnd = darkenArgb(secondary, 0.88f)
        val onBg = contrastTextColor(bgStart)

        return ExtractedPalette(
            dominantArgb = dominant,
            accentArgb = ensureMinLuminance(vibrant, 0.22f),
            secondaryArgb = ensureMinLuminance(secondary, 0.18f),
            backgroundStartArgb = bgStart,
            backgroundEndArgb = bgEnd,
            onBackgroundArgb = onBg
        )
    }

    fun paletteFromSeed(seedArgb: Long): ExtractedPalette {
        val accent = ensureMinLuminance(seedArgb, 0.22f)
        val bgStart = darkenArgb(seedArgb, 0.84f)
        val bgEnd = 0xFF06070AL
        return ExtractedPalette(
            dominantArgb = seedArgb,
            accentArgb = accent,
            secondaryArgb = blendArgb(accent, 0xFFFFFFFFL, 0.28f),
            backgroundStartArgb = bgStart,
            backgroundEndArgb = bgEnd,
            onBackgroundArgb = contrastTextColor(bgStart)
        )
    }

    /**
     * Returns pure white or dark ink based on WCAG relative luminance contrast.
     */
    fun contrastTextColor(backgroundArgb: Long): Long {
        return if (relativeLuminance(backgroundArgb) > 0.48) 0xFF0B0D12L else 0xFFFFFFFFL
    }

    fun relativeLuminance(argb: Long): Double {
        fun linear(channel: Int): Double {
            val s = channel / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ((argb ushr 16) and 0xFF).toInt()
        val g = ((argb ushr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
    }

    fun blendArgb(fromArgb: Long, toArgb: Long, ratio: Float): Long {
        val t = ratio.coerceIn(0f, 1f)
        val a1 = ((fromArgb ushr 24) and 0xFF).toInt()
        val r1 = ((fromArgb ushr 16) and 0xFF).toInt()
        val g1 = ((fromArgb ushr 8) and 0xFF).toInt()
        val b1 = (fromArgb and 0xFF).toInt()
        val a2 = ((toArgb ushr 24) and 0xFF).toInt()
        val r2 = ((toArgb ushr 16) and 0xFF).toInt()
        val g2 = ((toArgb ushr 8) and 0xFF).toInt()
        val b2 = (toArgb and 0xFF).toInt()

        val a = (a1 + (a2 - a1) * t).roundToInt().coerceIn(0, 255)
        val r = (r1 + (r2 - r1) * t).roundToInt().coerceIn(0, 255)
        val g = (g1 + (g2 - g1) * t).roundToInt().coerceIn(0, 255)
        val b = (b1 + (b2 - b1) * t).roundToInt().coerceIn(0, 255)
        return (a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun darkenArgb(argb: Long, factor: Float): Long = blendArgb(argb, 0xFF000000L, factor)

    private fun ensureMinLuminance(argb: Long, minLum: Float): Long {
        return if (relativeLuminance(argb) < minLum) blendArgb(argb, 0xFFFFFFFFL, 0.35f) else argb
    }

    private fun saturation(r: Int, g: Int, b: Int): Float {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val mx = max(rf, max(gf, bf))
        val mn = min(rf, min(gf, bf))
        return if (mx == 0f) 0f else (mx - mn) / mx
    }

    private fun colorDistance(c1: Long, c2: Long): Float {
        val dr = (((c1 ushr 16) and 0xFF) - ((c2 ushr 16) and 0xFF)).toFloat()
        val dg = (((c1 ushr 8) and 0xFF) - ((c2 ushr 8) and 0xFF)).toFloat()
        val db = ((c1 and 0xFF) - (c2 and 0xFF)).toFloat()
        return abs(dr) + abs(dg) + abs(db)
    }
}
