package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.IslandAlignment
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings

/**
 * Computed screen-space geometry (in dp) for the Dynamic Island overlay window.
 */
data class IslandLayoutBounds(
    val widthDp: Float,
    val heightDp: Float,
    val cornerRadiusDp: Float,
    val topMarginDp: Float,
    val horizontalOffsetDp: Float,
    val visible: Boolean
)

/**
 * Adapts Dynamic Island size, corner radius, and punch-hole position cleanly across
 * phones, tablets, portrait/landscape orientations, and camera cutouts without
 * interfering with system buttons.
 */
class IslandGeometryEngine {

    fun computeBounds(
        settings: IslandSettings,
        expansionState: IslandExpansionState,
        screenWidthDp: Float,
        screenHeightDp: Float,
        isLandscape: Boolean,
        cutoutTopDp: Float,
        cutoutCenterOffsetXDp: Float,
        statusBarHeightDp: Float
    ): IslandLayoutBounds {
        if (expansionState == IslandExpansionState.HIDDEN) {
            return IslandLayoutBounds(0f, 0f, 0f, 0f, 0f, visible = false)
        }
        if (isLandscape && !settings.showInLandscape) {
            return IslandLayoutBounds(0f, 0f, 0f, 0f, 0f, visible = false)
        }

        val scale = if (isLandscape) settings.landscapeScale.coerceIn(0.65f, 1.0f) else 1.0f
        val safeMarginDp = 12f
        val maxAllowedWidth = (screenWidthDp - safeMarginDp * 2f).coerceAtLeast(100f)

        val (rawWidth, rawHeight) = when (expansionState) {
            IslandExpansionState.HIDDEN -> 0f to 0f
            IslandExpansionState.COMPACT -> settings.compactWidthDp to settings.compactHeightDp
            IslandExpansionState.EXPANDED -> settings.expandedWidthDp to settings.expandedHeightDp
            IslandExpansionState.FULL -> settings.fullWidthDp to settings.fullHeightDp
        }

        val width = (rawWidth * scale).coerceIn(88f, maxAllowedWidth)
        val height = (rawHeight * scale).coerceIn(28f, (screenHeightDp * 0.45f).coerceAtLeast(48f))
        val corner = (settings.cornerRadiusDp * scale).coerceIn(8f, height / 2f)

        // Position just around/below the camera cutout or status bar when adaptation is enabled
        val baseTop = if (settings.adaptToCutout && cutoutTopDp > 0f) {
            // Vertically center compact pill on punch-hole when tall enough; otherwise sit cleanly below
            if (expansionState == IslandExpansionState.COMPACT && cutoutTopDp <= height + 10f) {
                (cutoutTopDp - height).coerceAtLeast(4f)
            } else {
                (cutoutTopDp + 4f).coerceAtLeast(settings.offsetYDp)
            }
        } else {
            maxOf(settings.offsetYDp, if (settings.adaptToCutout) (statusBarHeightDp - height) / 2f else 0f)
                .coerceAtLeast(2f)
        }

        val topMargin = (baseTop + (if (settings.adaptToCutout && cutoutTopDp > 0f) settings.offsetYDp * 0.35f else 0f))
            .coerceIn(2f, (screenHeightDp - height - 24f).coerceAtLeast(2f))

        val maxHorizontalShift = ((screenWidthDp - width) / 2f - safeMarginDp).coerceAtLeast(0f)
        val alignmentBaseShift = when (settings.alignment) {
            IslandAlignment.CENTER -> if (settings.adaptToCutout) cutoutCenterOffsetXDp else 0f
            IslandAlignment.LEFT -> -maxHorizontalShift
            IslandAlignment.RIGHT -> maxHorizontalShift
        }

        val horizontalOffset = (alignmentBaseShift + settings.offsetXDp)
            .coerceIn(-maxHorizontalShift, maxHorizontalShift)

        return IslandLayoutBounds(
            widthDp = width,
            heightDp = height,
            cornerRadiusDp = corner,
            topMarginDp = topMargin,
            horizontalOffsetDp = horizontalOffset,
            visible = true
        )
    }
}
