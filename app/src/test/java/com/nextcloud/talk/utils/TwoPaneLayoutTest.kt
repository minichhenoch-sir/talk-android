/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.utils

import android.app.Application
import android.content.ComponentName
import androidx.test.core.app.ApplicationProvider
import androidx.window.embedding.ActivityRule
import androidx.window.embedding.SplitPairRule
import com.nextcloud.talk.chat.ChatActivity
import com.nextcloud.talk.lock.LockedActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class TwoPaneLayoutTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val rules = TwoPaneLayout.createRules(context)
    private val pairRule = rules.filterIsInstance<SplitPairRule>().single()

    @Test
    fun `a chat opens next to the list, whichever name the list was started with`() {
        val listNames = listOf(
            "com.nextcloud.talk.conversationlist.ConversationsListActivity",
            "com.nextcloud.talk.conversationlist.InternalConversationsListActivity",
            "com.nextcloud.talk.activities.MainActivity"
        ).map { ComponentName(context, it) }

        assertEquals(listNames.toSet(), pairRule.filters.map { it.primaryActivityName }.toSet())
        assertEquals(
            setOf(ComponentName(context, ChatActivity::class.java)),
            pairRule.filters.map { it.secondaryActivityName }.toSet()
        )
    }

    @Test
    fun `only a wide window is split and a chat replaces the one open before`() {
        assertEquals(TwoPaneLayout.MIN_WIDTH_DP, pairRule.minWidthDp)
        assertTrue(pairRule.clearTop)
    }

    @Test
    fun `the app lock covers both panes`() {
        val expanded = rules.filterIsInstance<ActivityRule>().single { it.alwaysExpand }

        assertTrue(expanded.filters.any { it.componentName == ComponentName(context, LockedActivity::class.java) })
    }
}
