package com.example.joyit.feature.player.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.abs

private enum class GesturePhase { Undecided, Tap, LongPress, Horizontal, Vertical, Ignored }

/**
 * All touch handling on the video picture.
 * - tap: show or hide controls (always works, even when locked)
 * - double tap: left side back 10s, right side forward 10s, middle play/pause
 * - long press: hold for temporary 2x, release to restore
 * - vertical drag: left half brightness, right half volume
 * - horizontal drag: seek (committed once, when the finger lifts)
 * Everything except the plain tap only runs while [gesturesEnabled] is true.
 */
@Composable
fun Modifier.playerGestures(
    gesturesEnabled: Boolean,
    onTap: () -> Unit,
    onDoubleTap: (xFraction: Float) -> Unit,
    onLongPressStart: () -> Unit,
    onLongPressEnd: () -> Unit,
    onVerticalDragStart: (isLeftHalf: Boolean) -> Unit,
    onVerticalDrag: (isLeftHalf: Boolean, upwardFraction: Float) -> Unit,
    onHorizontalDragStart: () -> Unit,
    onHorizontalDrag: (totalFraction: Float) -> Unit,
    onHorizontalDragEnd: (committed: Boolean) -> Unit,
    onVerticalDragEnd: () -> Unit = {},
): Modifier {
    val enabled by rememberUpdatedState(gesturesEnabled)
    val tap by rememberUpdatedState(onTap)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val longPressStart by rememberUpdatedState(onLongPressStart)
    val longPressEnd by rememberUpdatedState(onLongPressEnd)
    val verticalStart by rememberUpdatedState(onVerticalDragStart)
    val vertical by rememberUpdatedState(onVerticalDrag)
    val verticalEnd by rememberUpdatedState(onVerticalDragEnd)
    val horizontalStart by rememberUpdatedState(onHorizontalDragStart)
    val horizontal by rememberUpdatedState(onHorizontalDrag)
    val horizontalEnd by rememberUpdatedState(onHorizontalDragEnd)

    return this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val width = size.width.toFloat().coerceAtLeast(1f)
            val height = size.height.toFloat().coerceAtLeast(1f)
            val isLeftHalf = down.position.x < width / 2f
            val slop = viewConfiguration.touchSlop

            var totalX = 0f
            var totalY = 0f
            var phase = GesturePhase.Undecided

            // Decide what this touch is: a tap, a long press, or the start of a drag.
            try {
                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                    while (phase == GesturePhase.Undecided) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || change.isConsumed || event.changes.count { it.pressed } > 1) {
                            phase = GesturePhase.Ignored
                            break
                        }
                        if (change.changedToUpIgnoreConsumed()) {
                            phase = GesturePhase.Tap
                            break
                        }
                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y
                        if (abs(totalX) > slop || abs(totalY) > slop) {
                            phase = if (abs(totalX) > abs(totalY)) GesturePhase.Horizontal else GesturePhase.Vertical
                        }
                    }
                }
            } catch (e: PointerEventTimeoutCancellationException) {
                phase = GesturePhase.LongPress
            }

            when (phase) {
                GesturePhase.Tap -> {
                    if (!enabled) {
                        tap()
                    } else {
                        // A second tap soon after means double tap; otherwise it was a single tap.
                        val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                            awaitFirstDown(requireUnconsumed = false)
                        }
                        if (second == null) {
                            tap()
                        } else {
                            doubleTap(second.position.x / width)
                            waitForUpOrCancellation()
                        }
                    }
                }

                GesturePhase.LongPress -> if (enabled) {
                    longPressStart()
                    try {
                        // Hold until the finger lifts or the gesture is taken away.
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            change.consume()
                        }
                    } finally {
                        longPressEnd()
                    }
                }

                GesturePhase.Horizontal -> if (enabled) {
                    horizontalStart()
                    var committed = false
                    try {
                        horizontal(totalX / width)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                committed = true
                                break
                            }
                            if (change.isConsumed) break
                            totalX += change.positionChange().x
                            change.consume()
                            horizontal(totalX / width)
                        }
                    } finally {
                        horizontalEnd(committed)
                    }
                }

                GesturePhase.Vertical -> if (enabled) {
                    verticalStart(isLeftHalf)
                    try {
                        vertical(isLeftHalf, -totalY / height)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed || change.isConsumed) break
                            val dy = change.positionChange().y
                            change.consume()
                            vertical(isLeftHalf, -dy / height)
                        }
                    } finally {
                        verticalEnd()
                    }
                }

                GesturePhase.Undecided, GesturePhase.Ignored -> Unit
            }
        }
    }
}