/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chooseaccount

import com.nextcloud.talk.data.user.model.User
import com.nextcloud.talk.utils.preferences.AppPreferences
import javax.inject.Inject

/** The order of the accounts in the account chooser and when switching to the one next to the current one. */
class AccountOrder @Inject constructor(private val appPreferences: AppPreferences) {

    fun sort(users: List<User>): List<User> = users.sortedByAccountOrder(appPreferences.accountOrder)

    /** Saves that the accounts [movedIds] among [users] follow each other in this order, see [withOrderOf]. */
    fun save(users: List<User>, movedIds: List<Long>) {
        appPreferences.accountOrder = sort(users).map { it.id!! }.withOrderOf(movedIds)
    }
}

/** These accounts in the [order] of their internal ids, followed by the others in the order they were added. */
internal fun List<User>.sortedByAccountOrder(order: List<Long>): List<User> =
    sortedWith(compareBy({ user -> order.indexOf(user.id).takeIf { it >= 0 } ?: order.size }, { it.id }))

/** These ids with those of [movedIds] in the order given there. All others, e.g. the current account, stay in place. */
internal fun List<Long>.withOrderOf(movedIds: List<Long>): List<Long> {
    val moved = movedIds.filter { it in this }.iterator()
    return map { if (it in movedIds) moved.next() else it }
}
