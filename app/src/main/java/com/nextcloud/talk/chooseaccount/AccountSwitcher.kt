/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chooseaccount

import android.app.Activity
import com.nextcloud.talk.conversationlist.ConversationsListActivity
import com.nextcloud.talk.data.user.model.User
import com.nextcloud.talk.users.UserManager
import com.nextcloud.talk.utils.bundle.BundleKeys
import java.net.CookieManager
import javax.inject.Inject

/** Switches the default account and shows the conversation list of the new one. */
class AccountSwitcher @Inject constructor(
    private val userManager: UserManager,
    private val accountOrder: AccountOrder,
    private val cookieManager: CookieManager
) {

    /**
     * Switches to [user] and returns true, or returns false if it could not be set as the default account. With a
     * [direction], the avatar of the new account slides in that way.
     */
    suspend fun switchTo(activity: Activity, user: User, direction: AccountSwitchDirection? = null): Boolean {
        val isSwitched = userManager.setUserAsActive(user)
        if (isSwitched) {
            cookieManager.cookieStore.removeAll()
            val intent = ConversationsListActivity.createInPlaceAccountSwitchIntent(activity, user.id!!)
            direction?.let { intent.putExtra(BundleKeys.KEY_ACCOUNT_SWITCH_DIRECTION, it.name) }
            activity.startActivity(intent)
        }
        return isSwitched
    }

    /**
     * Switches from the account [currentUserId] to the one next to it, see [neighbourOf]. Returns false if there is
     * no other account or the switch failed.
     */
    suspend fun switchToNeighbour(activity: Activity, currentUserId: Long, direction: AccountSwitchDirection): Boolean {
        val users = accountOrder.sort(userManager.getUsersNotScheduledForDeletion())
        val user = neighbourOf(users, currentUserId, direction)
        return user != null && switchTo(activity, user, direction)
    }
}

enum class AccountSwitchDirection { NEXT, PREVIOUS }

/**
 * The account next to [currentUserId] among [users], starting over at the end, or null if there is no other one.
 */
internal fun neighbourOf(users: List<User>, currentUserId: Long, direction: AccountSwitchDirection): User? {
    val currentIndex = users.indexOfFirst { it.id == currentUserId }
    if (currentIndex == -1 || users.size < 2) return null
    val step = if (direction == AccountSwitchDirection.NEXT) 1 else -1
    return users[(currentIndex + step).mod(users.size)]
}
