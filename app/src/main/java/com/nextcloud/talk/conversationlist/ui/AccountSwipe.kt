/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.conversationlist.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nextcloud.talk.chooseaccount.AccountSwitchDirection
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SWITCH_DISTANCE_DP = 24
private const val MAX_OFFSET_DP = 12

/**
 * Switches the account with a vertical swipe: up to the next one, down to the previous one. The content follows the
 * finger a little and returns to its place when it is released.
 */
internal fun Modifier.swipeToSwitchAccount(onSwitch: (AccountSwitchDirection) -> Unit): Modifier =
    composed {
        val currentOnSwitch by rememberUpdatedState(onSwitch)
        val coroutineScope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        val offsetY = remember { Animatable(0f) }

        pointerInput(Unit) {
            val maxOffset = MAX_OFFSET_DP.dp.toPx()
            var dragged = 0f
            detectVerticalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = {
                    if (abs(dragged) >= SWITCH_DISTANCE_DP.dp.toPx()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnSwitch(
                            if (dragged < 0) AccountSwitchDirection.NEXT else AccountSwitchDirection.PREVIOUS
                        )
                    }
                    coroutineScope.launch { offsetY.animateTo(0f) }
                },
                onDragCancel = { coroutineScope.launch { offsetY.animateTo(0f) } },
                onVerticalDrag = { change, amount ->
                    change.consume()
                    dragged += amount
                    coroutineScope.launch { offsetY.snapTo(dragged.coerceIn(-maxOffset, maxOffset)) }
                }
            )
        }.offset { IntOffset(0, offsetY.value.roundToInt()) }
    }

/** Offers switching to the next account to screen readers, which can't use [swipeToSwitchAccount]. */
internal fun Modifier.switchAccountAction(label: String, onSwitch: (AccountSwitchDirection) -> Unit): Modifier =
    semantics {
        customActions = listOf(
            CustomAccessibilityAction(label) {
                onSwitch(AccountSwitchDirection.NEXT)
                true
            }
        )
    }
