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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
    isRepositionMode: Boolean = false,
    onDragDelta: (Float, Float) -> Unit = { _, _ -> },
    onDragEnd: () -> Unit = {},
    onFinishReposition: () -> Unit = {},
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
    val glowEnabled = (appGlowOverride ?: settings.edgeGlowEnabled) || isRepositionMode
    val shadowAlphaScale = (settings.shadowElevationDp / 24f).coerceIn(0f, 1f)
    val borderBrush = when {
        isRepositionMode -> Brush.linearGradient(
            listOf(Color(0xFF38BDF8), Color(0xFF6C8CFF), Color(0xFF30D158))
        )
        glowEnabled -> Brush.linearGradient(
            listOf(
                accent.copy(alpha = (0.85f * settings.edgeGlowIntensity).coerceIn(0f, 1f)),
                Color(palette.secondaryArgb).copy(alpha = (0.45f * settings.edgeGlowIntensity).coerceIn(0f, 1f)),
                Color(settings.borderColorArgb)
            )
        )
        else -> Brush.linearGradient(
            listOf(Color(settings.borderColorArgb), Color(settings.borderColorArgb))
        )
    }

    val shape = RoundedCornerShape(corner)
    val haptics = LocalHapticFeedback.current
    val activeIndex = allActivities.indexOfFirst { it.id == activity?.id }.coerceAtLeast(0)
    val gestureModifier = when {
        isRepositionMode -> Modifier
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onFinishReposition() })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    }
                )
            }
        else -> Modifier.islandGestures(
            enabled = isInteractive,
            hapticsEnabled = settings.hapticsEnabled,
            hapticFeedback = haptics,
            bindings = settings.gestures,
            onAction = onGestureAction
        )
    }

    // Soft pill-shaped shadow & glow drawn inside generous transparent padding so
    // WindowManager overlays NEVER clip a native RenderNode shadow into a rectangle.
    Box(
        modifier = modifier
            .padding(10.dp)
            .width(width)
            .height(height)
            .drawBehind {
                val baseRadius = corner.toPx()
                if (shadowAlphaScale > 0.02f) {
                    val layers = 3
                    for (i in 1..layers) {
                        val spread = (i * 2.4f).dp.toPx()
                        val alpha = (0.09f / i) * shadowAlphaScale
                        drawRoundRect(
                            color = Color.Black.copy(alpha = alpha),
                            topLeft = Offset(-spread, -spread + 1.dp.toPx()),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(baseRadius + spread, baseRadius + spread)
                        )
                    }
                }
                if (glowEnabled) {
                    val glowSpread = if (isRepositionMode) 6.dp.toPx() else 5.dp.toPx()
                    val glowColor = if (isRepositionMode) Color(0xFF38BDF8) else accent
                    val glowAlpha = if (isRepositionMode) 0.30f else 0.22f * settings.edgeGlowIntensity
                    drawRoundRect(
                        color = glowColor.copy(alpha = glowAlpha),
                        topLeft = Offset(-glowSpread, -glowSpread),
                        size = Size(size.width + glowSpread * 2f, size.height + glowSpread * 2f),
                        cornerRadius = CornerRadius(baseRadius + glowSpread, baseRadius + glowSpread)
                    )
                }
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .then(
                when {
                    isRepositionMode -> Modifier.border(2.dp, borderBrush, shape)
                    settings.borderWidthDp > 0.05f -> Modifier.border(settings.borderWidthDp.dp, borderBrush, shape)
                    else -> Modifier
                }
            )
            .then(gestureModifier),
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
