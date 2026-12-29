/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chooseaccount

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex

private const val DRAGGED_ALPHA = 0.8f

internal fun <T> MutableList<T>.move(from: Int, to: Int) {
    add(to, removeAt(from))
}

/**
 * Moves the row at [index] of [count] rows of the same height by dragging it after a long press. [onMove] is called
 * with the old and the new index each time it passes another row, and [onDrop] when it is released.
 */
internal fun Modifier.dragToReorder(
    index: Int,
    count: Int,
    onMove: (from: Int, to: Int) -> Unit,
    onDrop: () -> Unit
): Modifier =
    composed {
        val currentIndex by rememberUpdatedState(index)
        val currentCount by rememberUpdatedState(count)
        val currentOnMove by rememberUpdatedState(onMove)
        val currentOnDrop by rememberUpdatedState(onDrop)
        val haptic = LocalHapticFeedback.current
        var isDragged by remember { mutableStateOf(false) }
        var offsetY by remember { mutableFloatStateOf(0f) }

        fun drop() {
            isDragged = false
            offsetY = 0f
            currentOnDrop()
        }

        zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer {
                translationY = offsetY
                alpha = if (isDragged) DRAGGED_ALPHA else 1f
            }
            .pointerInput(Unit) {
                // several events can arrive before the moved rows are composed with their new index
                var position = 0
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        position = currentIndex
                        isDragged = true
                    },
                    onDragEnd = ::drop,
                    onDragCancel = ::drop,
                    onDrag = { change, amount ->
                        change.consume()
                        offsetY += amount.y
                        val step = when {
                            offsetY > size.height / 2 && position < currentCount - 1 -> 1
                            offsetY < -size.height / 2 && position > 0 -> -1
                            else -> 0
                        }
                        if (step != 0) {
                            currentOnMove(position, position + step)
                            position += step
                            offsetY -= step * size.height
                        }
                    }
                )
            }
    }

/** Offers moving the row at [index] of [count] rows to screen readers, which can't use [dragToReorder]. */
internal fun Modifier.moveActions(
    index: Int,
    count: Int,
    moveUpLabel: String,
    moveDownLabel: String,
    onMove: (from: Int, to: Int) -> Unit
): Modifier =
    semantics {
        customActions = listOfNotNull(
            moveAction(moveUpLabel, index, index - 1, onMove).takeIf { index > 0 },
            moveAction(moveDownLabel, index, index + 1, onMove).takeIf { index < count - 1 }
        )
    }

private fun moveAction(label: String, from: Int, to: Int, onMove: (from: Int, to: Int) -> Unit) =
    CustomAccessibilityAction(label) {
        onMove(from, to)
        true
    }
