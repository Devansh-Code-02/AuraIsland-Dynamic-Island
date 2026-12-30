package com.auraisland.dynamic.ui.island

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import com.auraisland.dynamic.engine.GestureEngine
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.GestureType

/**
 * Connects single tap, double tap, long press, and 4-way swipe gestures directly
 * to [GestureEngine] and user-configured bindings with optional haptic feedback.
 */
fun Modifier.islandGestures(
    enabled: Boolean,
    hapticsEnabled: Boolean,
    hapticFeedback: HapticFeedback,
    bindings: Map<GestureType, GestureAction>,
    gestureEngine: GestureEngine = GestureEngine(),
    onAction: (GestureAction) -> Unit
): Modifier {
    if (!enabled) return this
    return this
        .pointerInput(bindings, hapticsEnabled) {
            detectTapGestures(
                onTap = {
                    val action = gestureEngine.resolveAction(GestureType.SINGLE_TAP, bindings)
                    if (action != GestureAction.NONE) {
                        if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction(action)
                    }
                },
                onDoubleTap = {
                    val action = gestureEngine.resolveAction(GestureType.DOUBLE_TAP, bindings)
                    if (action != GestureAction.NONE) {
                        if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAction(action)
                    }
                },
                onLongPress = {
                    val action = gestureEngine.resolveAction(GestureType.LONG_PRESS, bindings)
                    if (action != GestureAction.NONE) {
                        if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAction(action)
                    }
                }
            )
        }
        .pointerInput(bindings, hapticsEnabled) {
            var totalX = 0f
            var totalY = 0f
            var fired = false
            detectDragGestures(
                onDragStart = {
                    totalX = 0f
                    totalY = 0f
                    fired = false
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    totalX += dragAmount.x
                    totalY += dragAmount.y
                    if (!fired) {
                        val gesture = gestureEngine.classifySwipe(totalX, totalY)
                        if (gesture != null) {
                            fired = true
                            val action = gestureEngine.resolveAction(gesture, bindings)
                            if (action != GestureAction.NONE) {
                                if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAction(action)
                            }
                        }
                    }
                },
                onDragEnd = {
                    totalX = 0f
                    totalY = 0f
                    fired = false
                }
            )
        }
}
