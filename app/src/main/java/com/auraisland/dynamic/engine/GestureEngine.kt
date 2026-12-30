package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.GestureType
import com.auraisland.dynamic.model.IslandExpansionState
import kotlin.math.abs

/**
 * Classifies touch swipe vectors and resolves configured gesture actions.
 */
class GestureEngine(
    private val minSwipeThresholdPx: Float = 42f
) {

    fun classifySwipe(deltaX: Float, deltaY: Float): GestureType? {
        val absX = abs(deltaX)
        val absY = abs(deltaY)
        if (absX < minSwipeThresholdPx && absY < minSwipeThresholdPx) return null
        return if (absX > absY) {
            if (deltaX < 0f) GestureType.SWIPE_LEFT else GestureType.SWIPE_RIGHT
        } else {
            if (deltaY < 0f) GestureType.SWIPE_UP else GestureType.SWIPE_DOWN
        }
    }

    fun resolveAction(
        gesture: GestureType,
        bindings: Map<GestureType, GestureAction>
    ): GestureAction = bindings[gesture] ?: GestureAction.NONE

    fun nextExpansionState(
        current: IslandExpansionState,
        action: GestureAction
    ): IslandExpansionState {
        return when (action) {
            GestureAction.EXPAND_TOGGLE -> when (current) {
                IslandExpansionState.HIDDEN -> IslandExpansionState.COMPACT
                IslandExpansionState.COMPACT -> IslandExpansionState.EXPANDED
                IslandExpansionState.EXPANDED -> IslandExpansionState.COMPACT
                IslandExpansionState.FULL -> IslandExpansionState.COMPACT
            }
            GestureAction.OPEN_FULL -> when (current) {
                IslandExpansionState.COMPACT -> IslandExpansionState.EXPANDED
                IslandExpansionState.EXPANDED -> IslandExpansionState.FULL
                IslandExpansionState.FULL -> IslandExpansionState.FULL
                IslandExpansionState.HIDDEN -> IslandExpansionState.EXPANDED
            }
            GestureAction.COLLAPSE -> IslandExpansionState.COMPACT
            else -> current
        }
    }
}
