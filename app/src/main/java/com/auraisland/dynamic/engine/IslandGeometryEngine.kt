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
            IslandExpansionState.COMPACT -> if (settings.isVerticalPillar) {
                settings.compactHeightDp to settings.compactWidthDp
            } else {
                settings.compactWidthDp to settings.compactHeightDp
            }
            IslandExpansionState.EXPANDED -> settings.expandedWidthDp to settings.expandedHeightDp
            IslandExpansionState.FULL -> settings.fullWidthDp to settings.fullHeightDp
        }

        val minW = if (settings.isVerticalPillar && expansionState == IslandExpansionState.COMPACT) 28f else 48f
        val minH = if (settings.isVerticalPillar && expansionState == IslandExpansionState.COMPACT) 64f else 24f
        val width = (rawWidth * scale).coerceIn(minW, maxAllowedWidth)
        val height = (rawHeight * scale).coerceIn(minH, (screenHeightDp * 0.55f).coerceAtLeast(48f))
        val corner = (settings.cornerRadiusDp * scale).coerceIn(4f, minOf(width, height) / 2f)

        if (settings.freePositionEnabled) {
            val edgeMargin = 4f
            val usableW = (screenWidthDp - width - edgeMargin * 2f).coerceAtLeast(0f)
            val usableH = (screenHeightDp - height - edgeMargin * 2f).coerceAtLeast(0f)
            val maxShiftX = (screenWidthDp - width) / 2f - edgeMargin

            val baseXFromLeft = edgeMargin + usableW * settings.positionXFraction.coerceIn(0f, 1f)
            val centeredOffsetX = (baseXFromLeft + width / 2f - screenWidthDp / 2f + settings.offsetXDp)
                .coerceIn(-maxShiftX.coerceAtLeast(0f), maxShiftX.coerceAtLeast(0f))
            val topMargin = (edgeMargin + usableH * settings.positionYFraction.coerceIn(0f, 1f))
                .coerceIn(0f, (screenHeightDp - height - edgeMargin).coerceAtLeast(0f))

            return IslandLayoutBounds(
                widthDp = width,
                heightDp = height,
                cornerRadiusDp = corner,
                topMarginDp = topMargin,
                horizontalOffsetDp = centeredOffsetX,
                visible = true
            )
        }

        // Classic top-bar mode (adapts to camera cutout when enabled)
        val baseTop = if (settings.adaptToCutout && cutoutTopDp > 0f) {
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
            .coerceIn(0f, (screenHeightDp - height - 4f).coerceAtLeast(0f))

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

    /**
     * Converts current overlay coordinates (relative to top-center) back into
     * normalized 0..1 screen fractions so dragged positions adapt cleanly across
     * screen rotations and expansion sizes.
     */
    fun fractionsFromOffset(
        horizontalOffsetDp: Float,
        topMarginDp: Float,
        pillWidthDp: Float,
        pillHeightDp: Float,
        screenWidthDp: Float,
        screenHeightDp: Float
    ): Pair<Float, Float> {
        val edgeMargin = 4f
        val usableW = (screenWidthDp - pillWidthDp - edgeMargin * 2f).coerceAtLeast(1f)
        val usableH = (screenHeightDp - pillHeightDp - edgeMargin * 2f).coerceAtLeast(1f)
        val leftDp = (screenWidthDp / 2f) + horizontalOffsetDp - (pillWidthDp / 2f)
        val xFrac = ((leftDp - edgeMargin) / usableW).coerceIn(0f, 1f)
        val yFrac = ((topMarginDp - edgeMargin) / usableH).coerceIn(0f, 1f)
        return xFrac to yFrac
    }
}
