package com.auraisland.dynamic.ui.island

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.IslandCommand
import com.auraisland.dynamic.engine.IslandLayoutBounds
import com.auraisland.dynamic.model.AnimationStyle
import com.auraisland.dynamic.model.ExtractedPalette
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings

/**
 * Shared Dynamic Island Composable rendered BOTH in the real Android WindowManager overlay
 * and inside the Live Customization Studio / Preview screens.
 */
@Composable
fun DynamicIslandView(
    activity: IslandActivity?,
    allActivities: List<IslandActivity>,
    palette: ExtractedPalette,
    settings: IslandSettings,
    expansionState: IslandExpansionState,
    bounds: IslandLayoutBounds,
    artwork: Bitmap? = null,
    isInteractive: Boolean = true,
    onGestureAction: (GestureAction) -> Unit = {},
    onCommand: (IslandCommand) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val speed = settings.animationSpeed.coerceIn(0.4f, 2.5f)
    val dpSpec: androidx.compose.animation.core.AnimationSpec<androidx.compose.ui.unit.Dp> = when (settings.animationStyle) {
        AnimationStyle.SPRING_BOUNCY -> spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 380f * speed
        )
        AnimationStyle.SPRING_FLUID -> spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 300f * speed
        )
        AnimationStyle.SNAPPY -> tween((190f / speed).toInt().coerceAtLeast(80), easing = FastOutSlowInEasing)
        AnimationStyle.GENTLE -> tween((420f / speed).toInt().coerceAtLeast(160), easing = FastOutSlowInEasing)
    }

    val width by animateDpAsState(targetValue = bounds.widthDp.dp, animationSpec = dpSpec, label = "islandW")
    val height by animateDpAsState(targetValue = bounds.heightDp.dp, animationSpec = dpSpec, label = "islandH")
    val corner by animateDpAsState(targetValue = bounds.cornerRadiusDp.dp, animationSpec = dpSpec, label = "islandR")

    val bgStart by animateColorAsState(
        targetValue = Color(palette.backgroundStartArgb).copy(alpha = settings.transparency.coerceIn(0.15f, 1f)),
        animationSpec = tween(420),
        label = "bgStart"
    )
    val bgEnd by animateColorAsState(
        targetValue = Color(palette.backgroundEndArgb).copy(alpha = settings.transparency.coerceIn(0.15f, 1f)),
        animationSpec = tween(420),
        label = "bgEnd"
    )
    val accent by animateColorAsState(
        targetValue = Color(palette.accentArgb),
        animationSpec = tween(420),
        label = "accent"
    )

    val appGlowOverride = activity?.let { settings.appThemes[it.packageName]?.customGlowEnabled }
    val glowEnabled = appGlowOverride ?: settings.edgeGlowEnabled
    val borderBrush = if (glowEnabled) {
        Brush.linearGradient(
            listOf(
                accent.copy(alpha = (0.85f * settings.edgeGlowIntensity).coerceIn(0f, 1f)),
                Color(palette.secondaryArgb).copy(alpha = (0.45f * settings.edgeGlowIntensity).coerceIn(0f, 1f)),
                Color(settings.borderColorArgb)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(Color(settings.borderColorArgb), Color(settings.borderColorArgb))
        )
    }

    val shape = RoundedCornerShape(corner)
    val haptics = LocalHapticFeedback.current
    val activeIndex = allActivities.indexOfFirst { it.id == activity?.id }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .padding(6.dp) // Breathing room for glow & shadow inside overlay window
            .then(
                if (glowEnabled) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.34f * settings.edgeGlowIntensity),
                                    Color.Transparent
                                ),
                                radius = size.maxDimension * 0.65f
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                corner.toPx() + 6.dp.toPx(),
                                corner.toPx() + 6.dp.toPx()
                            )
                        )
                    }
                } else Modifier
            )
            .shadow(
                elevation = settings.shadowElevationDp.coerceIn(0f, 28f).dp,
                shape = shape,
                ambientColor = if (glowEnabled) accent else Color.Black,
                spotColor = if (glowEnabled) accent else Color.Black
            )
            .width(width)
            .height(height)
            .clip(shape)
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .then(
                if (settings.borderWidthDp > 0.05f) {
                    Modifier.border(settings.borderWidthDp.dp, borderBrush, shape)
                } else Modifier
            )
            .islandGestures(
                enabled = isInteractive,
                hapticsEnabled = settings.hapticsEnabled,
                hapticFeedback = haptics,
                bindings = settings.gestures,
                onAction = onGestureAction
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Triple(expansionState, activity?.id, (activity as? IslandActivity.Music)?.isPlaying),
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(tween(120)))
            },
            label = "islandState"
        ) { (state, _, _) ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (state) {
                    IslandExpansionState.HIDDEN -> Unit
                    IslandExpansionState.COMPACT -> CompactIslandContent(
                        activity = activity,
                        palette = palette,
                        settings = settings,
                        artwork = artwork,
                        activityCount = allActivities.size
                    )
                    IslandExpansionState.EXPANDED,
                    IslandExpansionState.FULL -> ExpandedIslandContent(
                        activity = activity,
                        palette = palette,
                        settings = settings,
                        expansionState = state,
                        artwork = artwork,
                        activityCount = allActivities.size,
                        activeIndex = activeIndex,
                        onCommand = onCommand
                    )
                }
            }
        }
    }
}
