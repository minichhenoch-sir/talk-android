/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.utils

import android.app.Activity
import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class ActivityTransitionsTest {

    @Test
    fun `the close transition of the system is used`() {
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        activity.useCloseTransition()

        val shadow = shadowOf(activity)
        assertEquals("activity_close_enter", nameOf(activity, shadow.pendingTransitionEnterAnimationResourceId))
        assertEquals("activity_close_exit", nameOf(activity, shadow.pendingTransitionExitAnimationResourceId))
    }

    private fun nameOf(activity: Activity, animation: Int) = activity.resources.getResourceEntryName(animation)
}
