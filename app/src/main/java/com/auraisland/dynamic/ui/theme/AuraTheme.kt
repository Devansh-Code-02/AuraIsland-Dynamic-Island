package com.auraisland.dynamic.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.auraisland.dynamic.model.FontFamilyChoice
import com.auraisland.dynamic.model.ThemeMode

val AuraBgDark = Color(0xFF07080C)
val AuraBgAmoled = Color(0xFF000000)
val AuraSurfaceDark = Color(0xFF12141E)
val AuraSurfaceElevated = Color(0xFF191C2A)
val AuraBorderSubtle = Color(0x1FFFFFFF)
val AuraPrimary = Color(0xFF6C8CFF)
val AuraSecondary = Color(0xFF9B6BFF)
val AuraEmerald = Color(0xFF1DB954)
val AuraAmber = Color(0xFFFFB74D)
val AuraCrimson = Color(0xFFFF453A)
val AuraSky = Color(0xFF38BDF8)

private val DarkColors = darkColorScheme(
    primary = AuraPrimary,
    onPrimary = Color(0xFF080D1F),
    secondary = AuraSecondary,
    onSecondary = Color.White,
    tertiary = AuraEmerald,
    background = AuraBgDark,
    onBackground = Color(0xFFF3F5FA),
    surface = AuraSurfaceDark,
    onSurface = Color(0xFFF3F5FA),
    surfaceVariant = AuraSurfaceElevated,
    onSurfaceVariant = Color(0xFF9BA3B8),
    outline = Color(0xFF282E42)
)

private val AmoledColors = DarkColors.copy(
    background = AuraBgAmoled,
    surface = Color(0xFF0A0B0F),
    surfaceVariant = Color(0xFF13151C)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B5EFF),
    onPrimary = Color.White,
    secondary = Color(0xFF7B4DFF),
    onSecondary = Color.White,
    tertiary = Color(0xFF159944),
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF0F1320),
    surface = Color.White,
    onSurface = Color(0xFF0F1320),
    surfaceVariant = Color(0xFFE9ECF5),
    onSurfaceVariant = Color(0xFF535D75),
    outline = Color(0xFFD5DBE8)
)

val AuraTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    )
)

fun FontFamilyChoice.toComposeFontFamily(): FontFamily = when (this) {
    FontFamilyChoice.SYSTEM -> FontFamily.Default
    FontFamilyChoice.ROUNDED -> FontFamily.SansSerif
    FontFamilyChoice.CLEAN -> FontFamily.SansSerif
    FontFamilyChoice.MONO -> FontFamily.Monospace
}

@Composable
fun AuraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = when {
        themeMode == ThemeMode.AMOLED -> AmoledColors
        themeMode == ThemeMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context).copy(background = AuraBgDark)
            else dynamicLightColorScheme(context)
        }
        useDark -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraTypography,
        content = content
    )
}
