/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.conversationlist.ui

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.nextcloud.talk.chooseaccount.AccountSwitchDirection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountSwipeTest {

    private val registerActivity = object : ExternalResource() {
        override fun before() {
            val application = ApplicationProvider.getApplicationContext<Application>()
            shadowOf(application.packageManager)
                .addActivityIfNotPresent(ComponentName(application.packageName, ComponentActivity::class.java.name))
        }
    }
    private val composeRule = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(registerActivity).around(composeRule)

    private val switches = mutableListOf<AccountSwitchDirection>()
    private var clicks = 0

    private val avatar get() = composeRule.onNodeWithTag(AVATAR)

    private fun showAvatar() {
        composeRule.setContent {
            Box(modifier = Modifier.swipeToSwitchAccount { switches += it }) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(AVATAR)
                        .switchAccountAction("Switch account") { switches += it }
                        .clickable { clicks++ }
                )
            }
        }
    }

    private fun swipeAvatarBy(distance: Int) {
        avatar.performTouchInput { swipe(center, center.copy(y = center.y + distance.dp.toPx())) }
        composeRule.waitForIdle()
    }

    @Test
    fun `swiping up switches to the next account and down to the previous one`() {
        showAvatar()

        swipeAvatarBy(-80)
        swipeAvatarBy(80)

        assertEquals(listOf(AccountSwitchDirection.NEXT, AccountSwitchDirection.PREVIOUS), switches)
        assertEquals(0, clicks)
    }

    @Test
    fun `a short swipe switches nothing`() {
        showAvatar()

        swipeAvatarBy(-22)

        assertEquals(emptyList<AccountSwitchDirection>(), switches)
    }

    @Test
    fun `a tap still opens the accounts`() {
        showAvatar()

        avatar.performTouchInput { click() }

        assertEquals(1, clicks)
        assertEquals(emptyList<AccountSwitchDirection>(), switches)
    }

    @Test
    fun `screen readers can switch the account`() {
        showAvatar()

        val action = avatar.fetchSemanticsNode().config[SemanticsActions.CustomActions].single()
        composeRule.runOnIdle { action.action() }

        assertEquals(listOf(AccountSwitchDirection.NEXT), switches)
    }

    private companion object {
        const val AVATAR = "avatar"
    }
}
