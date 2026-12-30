package com.auraisland.dynamic.util

import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import com.auraisland.dynamic.engine.DynamicThemeEngine
import com.auraisland.dynamic.model.ExtractedPalette

/**
 * Extracts dominant, vibrant, and contrast-safe colors from Android album artwork Bitmaps.
 * Uses AndroidX Palette first and falls back to [DynamicThemeEngine.extractFromPixels].
 */
object PaletteExtractor {
    private val themeEngine = DynamicThemeEngine()

    fun extract(bitmap: Bitmap?, fallbackAccentArgb: Long = 0xFF1DB954L): ExtractedPalette {
        if (bitmap == null || bitmap.isRecycled) {
            return themeEngine.paletteFromSeed(fallbackAccentArgb)
        }
        return try {
            val scaled = if (bitmap.width > 96 || bitmap.height > 96) {
                Bitmap.createScaledBitmap(bitmap, 64, 64, true)
            } else {
                bitmap
            }
            val palette = Palette.from(scaled).maximumColorCount(16).generate()
            val dominantInt = palette.getDominantColor(fallbackAccentArgb.toInt())
            val vibrantInt = palette.getVibrantColor(
                palette.getLightVibrantColor(
                    palette.getMutedColor(fallbackAccentArgb.toInt())
                )
            )
            val secondaryInt = palette.getLightVibrantColor(
                palette.getDarkVibrantColor(vibrantInt)
            )

            val dominant = dominantInt.toLong() and 0xFFFFFFFFL
            val accent = vibrantInt.toLong() and 0xFFFFFFFFL
            val secondary = secondaryInt.toLong() and 0xFFFFFFFFL
            val bgStart = themeEngine.darkenArgb(dominant, 0.78f)
            val bgEnd = themeEngine.darkenArgb(secondary, 0.88f)
            val onBg = themeEngine.contrastTextColor(bgStart)

            ExtractedPalette(
                dominantArgb = dominant,
                accentArgb = accent,
                secondaryArgb = secondary,
                backgroundStartArgb = bgStart,
                backgroundEndArgb = bgEnd,
                onBackgroundArgb = onBg
            )
        } catch (_: Throwable) {
            val safe = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            val pixels = IntArray(safe.width * safe.height)
            safe.getPixels(pixels, 0, safe.width, 0, 0, safe.width, safe.height)
            themeEngine.extractFromPixels(pixels, fallbackAccentArgb)
        }
    }
}
