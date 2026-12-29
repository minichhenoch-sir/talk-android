/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.utils

import android.app.Activity
import androidx.core.content.withStyledAttributes

/**
 * Plays the transition of the system for closing an activity, for going back to a screen that is started instead of
 * returned to, which would look like going forward. Has to be called right after startActivity() and finish().
 */
@Suppress("DEPRECATION")
fun Activity.useCloseTransition() {
    // overrideActivityTransition() only applies to an activity that is opened or closed itself, not to a started one
    withStyledAttributes(
        android.R.style.Animation_Activity,
        intArrayOf(android.R.attr.activityCloseEnterAnimation, android.R.attr.activityCloseExitAnimation)
    ) {
        val enterAnimation = getResourceId(0, 0)
        val exitAnimation = getResourceId(1, 0)
        if (enterAnimation != 0 && exitAnimation != 0) {
            overridePendingTransition(enterAnimation, exitAnimation)
        }
    }
}
