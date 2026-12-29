/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chooseaccount

import com.nextcloud.talk.data.user.model.User
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountOrderTest {

    private fun sortedIds(order: List<Long>, vararg ids: Long) =
        ids.map { User(id = it) }.sortedByAccountOrder(order).map { it.id }

    @Test
    fun `without a saved order, the accounts are in the order they were added`() {
        assertEquals(listOf(1L, 2L, 3L), sortedIds(emptyList(), 3, 1, 2))
    }

    @Test
    fun `accounts added later follow the saved order`() {
        assertEquals(listOf(3L, 1L, 4L, 5L), sortedIds(listOf(3, 2, 1), 1, 3, 5, 4))
    }

    @Test
    fun `moved accounts change places while the current one keeps its own`() {
        assertEquals(listOf(4L, 2L, 3L, 1L), listOf(1L, 2L, 3L, 4L).withOrderOf(listOf(4, 3, 1)))
    }

    @Test
    fun `a moved account that was removed meanwhile is left out`() {
        assertEquals(listOf(3L, 2L, 1L), listOf(1L, 2L, 3L).withOrderOf(listOf(9, 3, 1)))
    }
}
