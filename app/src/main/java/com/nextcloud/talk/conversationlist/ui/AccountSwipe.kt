/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.conversationlist.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nextcloud.talk.chooseaccount.AccountSwitchDirection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SWITCH_DISTANCE_DP = 24
private const val MAX_OFFSET_DP = 12
private const val RETURN_DELAY_MILLIS = 500L
private const val MAX_WAIT_FOR_AVATAR_MILLIS = 500L
private const val ENTER_DURATION_MILLIS = 250

/**
 * Switches the account with a vertical swipe: up to the next one, down to the previous one. The content follows the
 * finger a little and returns to its place when it is released, after a switch only once the new list covers it.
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
            var returnJob: Job? = null
            detectVerticalDragGestures(
                onDragStart = {
                    returnJob?.cancel()
                    dragged = 0f
                },
                onDragEnd = {
                    val isSwitch = abs(dragged) >= SWITCH_DISTANCE_DP.dp.toPx()
                    if (isSwitch) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnSwitch(
                            if (dragged < 0) AccountSwitchDirection.NEXT else AccountSwitchDirection.PREVIOUS
                        )
                    }
                    returnJob = coroutineScope.launch {
                        if (isSwitch) delay(RETURN_DELAY_MILLIS)
                        offsetY.animateTo(0f)
                    }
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

/**
 * Slides the avatar of an account in that was switched to in [direction], from below for the next account and from
 * above for the previous one, continuing the swipe. Starts when the avatar [isLoaded], or without it after a short
 * time, and calls [onEntered] at the end. Without a [direction] when it is first shown, nothing moves.
 */
internal fun Modifier.slideInAfterSwitch(
    direction: AccountSwitchDirection?,
    isLoaded: Boolean,
    onEntered: () -> Unit
): Modifier =
    composed {
        val currentIsLoaded by rememberUpdatedState(isLoaded)
        val currentOnEntered by rememberUpdatedState(onEntered)
        val heightFraction = remember {
            Animatable(
                when (direction) {
                    AccountSwitchDirection.NEXT -> 1f
                    AccountSwitchDirection.PREVIOUS -> -1f
                    null -> 0f
                }
            )
        }
        LaunchedEffect(Unit) {
            if (heightFraction.value != 0f) {
                withTimeoutOrNull(MAX_WAIT_FOR_AVATAR_MILLIS) { snapshotFlow { currentIsLoaded }.first { it } }
                heightFraction.animateTo(0f, tween(ENTER_DURATION_MILLIS))
                currentOnEntered()
            }
        }
        graphicsLayer { translationY = heightFraction.value * size.height }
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
